package dev.seakergg.frontierindustries.economy;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
class EconomyServiceTest {
    private final EconomyService economy = new EconomyService();
    @Test void transferMovesFundsAndRecordsLedgerEntry() {
        UUID alice = UUID.randomUUID(), bob = UUID.randomUUID();
        economy.deposit(alice, new BigDecimal("125.50"), "starter reward");
        economy.transfer(alice, bob, new BigDecimal("25.25"), "player trade");
        assertEquals(new BigDecimal("100.25"), economy.balanceOf(alice));
        assertEquals(new BigDecimal("25.25"), economy.balanceOf(bob));
        assertEquals(2, economy.history().size());
    }
    @Test void failedTransferDoesNotChangeBalances() {
        UUID alice = UUID.randomUUID(), bob = UUID.randomUUID();
        economy.deposit(alice, new BigDecimal("10.00"), "test");
        assertThrows(EconomyService.InsufficientFundsException.class,
            () -> economy.transfer(alice, bob, new BigDecimal("10.01"), "too much"));
        assertEquals(new BigDecimal("10.00"), economy.balanceOf(alice));
        assertEquals(new BigDecimal("0.00"), economy.balanceOf(bob));
        assertEquals(1, economy.history().size());
    }
    @Test void rejectsZeroAndExcessPrecision() {
        UUID player = UUID.randomUUID();
        assertThrows(IllegalArgumentException.class,
            () -> economy.deposit(player, new BigDecimal("0.00"), "zero"));
        assertThrows(IllegalArgumentException.class,
            () -> economy.deposit(player, new BigDecimal("1.001"), "precision"));
    }
}
