package dev.seakergg.frontierindustries.economy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class EconomyServiceTest {
    @TempDir Path tempDir;

    @Test void transferMovesFundsAndRecordsLedgerEntry() {
        EconomyService economy = new EconomyService();
        UUID alice = UUID.randomUUID(), bob = UUID.randomUUID();
        economy.deposit(alice, new BigDecimal("125.50"), "starter reward");
        economy.transfer(alice, bob, new BigDecimal("25.25"), "player trade");
        assertEquals(new BigDecimal("100.25"), economy.balanceOf(alice));
        assertEquals(new BigDecimal("25.25"), economy.balanceOf(bob));
        assertEquals(2, economy.history().size());
    }

    @Test void failedTransferDoesNotChangeBalances() {
        EconomyService economy = new EconomyService();
        UUID alice = UUID.randomUUID(), bob = UUID.randomUUID();
        economy.deposit(alice, new BigDecimal("10.00"), "test");
        assertThrows(EconomyService.InsufficientFundsException.class,
            () -> economy.transfer(alice, bob, new BigDecimal("10.01"), "too much"));
        assertEquals(new BigDecimal("10.00"), economy.balanceOf(alice));
        assertEquals(new BigDecimal("0.00"), economy.balanceOf(bob));
        assertEquals(1, economy.history().size());
    }

    @Test void rejectsZeroAndExcessPrecision() {
        EconomyService economy = new EconomyService();
        UUID player = UUID.randomUUID();
        assertThrows(IllegalArgumentException.class,
            () -> economy.deposit(player, new BigDecimal("0.00"), "zero"));
        assertThrows(IllegalArgumentException.class,
            () -> economy.deposit(player, new BigDecimal("1.001"), "precision"));
    }

    @Test void balancesAndLedgerSurviveServiceRestart() {
        Path file = tempDir.resolve("data/economy.json");
        UUID alice = UUID.randomUUID(), bob = UUID.randomUUID();
        EconomyService firstRun = new EconomyService(file);
        firstRun.deposit(alice, new BigDecimal("200.00"), "admin grant");
        firstRun.transfer(alice, bob, new BigDecimal("42.50"), "trade");

        EconomyService afterRestart = new EconomyService(file);
        assertEquals(new BigDecimal("157.50"), afterRestart.balanceOf(alice));
        assertEquals(new BigDecimal("42.50"), afterRestart.balanceOf(bob));
        assertEquals(2, afterRestart.history().size());
        assertEquals(3L, afterRestart.deposit(bob, new BigDecimal("1.00"), "next").id());
    }

    @Test void firstJoinStartingBalanceIsGrantedOnlyOnceAndPersists() {
        Path file = tempDir.resolve("first-join/economy.json");
        UUID player = UUID.randomUUID();

        EconomyService firstRun = new EconomyService(file);
        assertTrue(firstRun.initializePlayer(player, new BigDecimal("100.00"), "first join"));
        assertFalse(firstRun.initializePlayer(player, new BigDecimal("100.00"), "reconnect"));
        assertEquals(new BigDecimal("100.00"), firstRun.balanceOf(player));
        assertEquals(1, firstRun.history().size());

        EconomyService afterRestart = new EconomyService(file);
        assertFalse(afterRestart.initializePlayer(player, new BigDecimal("100.00"), "restart reconnect"));
        assertEquals(new BigDecimal("100.00"), afterRestart.balanceOf(player));
        assertEquals(1, afterRestart.history().size());
    }

    @Test void zeroStartingBalanceStillPersistsFirstJoinMarker() {
        Path file = tempDir.resolve("zero-start/economy.json");
        UUID player = UUID.randomUUID();

        EconomyService firstRun = new EconomyService(file);
        assertTrue(firstRun.initializePlayer(player, BigDecimal.ZERO, "zero starting balance"));
        assertFalse(firstRun.initializePlayer(player, BigDecimal.ZERO, "same session"));
        assertTrue(firstRun.history().isEmpty());

        EconomyService afterRestart = new EconomyService(file);
        assertFalse(afterRestart.initializePlayer(player, BigDecimal.ZERO, "reconnect"));
        assertEquals(new BigDecimal("0.00"), afterRestart.balanceOf(player));
    }

    @Test void schemaOneWalletsAreMigratedAsAlreadyInitialized() throws Exception {
        Path file = tempDir.resolve("legacy-economy.json");
        UUID existingPlayer = UUID.randomUUID();
        Files.writeString(file, """
                {
                  "schemaVersion": 1,
                  "nextTransactionId": 1,
                  "balances": {"%s": "75.00"},
                  "transactions": []
                }
                """.formatted(existingPlayer));

        EconomyService economy = new EconomyService(file);
        assertFalse(economy.initializePlayer(existingPlayer, new BigDecimal("100.00"), "migration"));
        assertEquals(new BigDecimal("75.00"), economy.balanceOf(existingPlayer));
    }

    @Test void refusesToSilentlyResetCorruptStorage() throws Exception {
        Path file = tempDir.resolve("economy.json");
        Files.writeString(file, "{ definitely-not-json");
        assertThrows(EconomyService.EconomyStorageException.class, () -> new EconomyService(file));
    }

    @Test void createsAndReloadsDefaultEconomyConfig() {
        Path file = tempDir.resolve("config/economy-config.json");
        EconomyConfig first = EconomyConfig.loadOrCreate(file);
        EconomyConfig second = EconomyConfig.loadOrCreate(file);

        assertTrue(Files.exists(file));
        assertEquals("credits", first.currencyName());
        assertEquals(first.currencyName(), second.currencyName());
        assertEquals(new BigDecimal("100.00"), second.startingBalance());
        assertEquals(new BigDecimal("1000000.00"), second.maxTransferAmount());
        assertEquals(new BigDecimal("10000000.00"), second.maxAdminAdjustmentAmount());
    }

    @Test void migratesExistingConfigWithoutStartingBalance() throws Exception {
        Path file = tempDir.resolve("legacy-config.json");
        Files.writeString(file, """
                {
                  "currencyName": "credits",
                  "maxTransferAmount": 1000.00,
                  "maxAdminAdjustmentAmount": 5000.00
                }
                """);

        EconomyConfig config = EconomyConfig.loadOrCreate(file);
        assertEquals(new BigDecimal("100.00"), config.startingBalance());
        assertTrue(Files.readString(file).contains("\"startingBalance\""));
    }

    @Test void rejectsInvalidEconomyConfig() throws Exception {
        Path file = tempDir.resolve("economy-config.json");
        Files.writeString(file, """
                {
                  "currencyName": "credits",
                  "maxTransferAmount": 0,
                  "maxAdminAdjustmentAmount": 100
                }
                """);

        assertThrows(EconomyService.EconomyStorageException.class, () -> EconomyConfig.loadOrCreate(file));
    }

    @Test void economyConfigRejectsUnsafeCurrencyLabelsAndPrecision() {
        assertThrows(IllegalArgumentException.class, () ->
                new EconomyConfig("credits§c", new BigDecimal("100.00"), new BigDecimal("1000.00")));
        assertThrows(IllegalArgumentException.class, () ->
                new EconomyConfig("credits", new BigDecimal("10.001"), new BigDecimal("1000.00")));
        assertThrows(IllegalArgumentException.class, () ->
                new EconomyConfig("credits", new BigDecimal("-1.00"),
                        new BigDecimal("10.00"), new BigDecimal("1000.00")));
    }
}
