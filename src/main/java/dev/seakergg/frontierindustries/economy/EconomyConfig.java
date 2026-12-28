package dev.seakergg.frontierindustries.economy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;

/** Validated server configuration for economy display, limits, and first-join funds. */
public final class EconomyConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final BigDecimal DEFAULT_STARTING_BALANCE = new BigDecimal("100.00");
    private static final BigDecimal DEFAULT_MAX_TRANSFER = new BigDecimal("1000000.00");
    private static final BigDecimal DEFAULT_MAX_ADMIN_ADJUSTMENT = new BigDecimal("10000000.00");

    private String currencyName;
    private BigDecimal startingBalance;
    private BigDecimal maxTransferAmount;
    private BigDecimal maxAdminAdjustmentAmount;

    private EconomyConfig() {
    }

    public EconomyConfig(String currencyName, BigDecimal maxTransferAmount,
                         BigDecimal maxAdminAdjustmentAmount) {
        this(currencyName, DEFAULT_STARTING_BALANCE, maxTransferAmount, maxAdminAdjustmentAmount);
    }

    public EconomyConfig(String currencyName, BigDecimal startingBalance,
                         BigDecimal maxTransferAmount, BigDecimal maxAdminAdjustmentAmount) {
        this.currencyName = currencyName;
        this.startingBalance = startingBalance;
        this.maxTransferAmount = maxTransferAmount;
        this.maxAdminAdjustmentAmount = maxAdminAdjustmentAmount;
        validate();
    }

    public static EconomyConfig defaults() {
        return new EconomyConfig("credits", DEFAULT_STARTING_BALANCE,
                DEFAULT_MAX_TRANSFER, DEFAULT_MAX_ADMIN_ADJUSTMENT);
    }

    public static EconomyConfig loadOrCreate(Path configFile) {
        Objects.requireNonNull(configFile, "configFile");
        Path file = configFile.toAbsolutePath();
        if (!Files.exists(file)) {
            EconomyConfig defaults = defaults();
            defaults.write(file);
            return defaults;
        }

        try {
            EconomyConfig loaded = GSON.fromJson(
                    Files.readString(file, StandardCharsets.UTF_8), EconomyConfig.class);
            if (loaded == null) {
                throw new EconomyService.EconomyStorageException("Economy config is empty.");
            }
            boolean migrated = loaded.startingBalance == null;
            if (migrated) {
                loaded.startingBalance = DEFAULT_STARTING_BALANCE;
            }
            loaded.validate();
            if (migrated) {
                loaded.write(file);
            }
            return loaded;
        } catch (IOException | JsonParseException | IllegalArgumentException ex) {
            throw new EconomyService.EconomyStorageException(
                    "Could not load economy config: " + ex.getMessage(), ex);
        }
    }

    public String currencyName() {
        return currencyName;
    }

    public BigDecimal startingBalance() {
        return startingBalance;
    }

    public BigDecimal maxTransferAmount() {
        return maxTransferAmount;
    }

    public BigDecimal maxAdminAdjustmentAmount() {
        return maxAdminAdjustmentAmount;
    }

    private void validate() {
        if (currencyName == null || currencyName.isBlank() || currencyName.length() > 24
                || !currencyName.matches("[A-Za-z0-9 _-]+")) {
            throw new IllegalArgumentException("currencyName must contain 1-24 simple characters.");
        }
        startingBalance = nonNegativeAmount(startingBalance, "startingBalance");
        maxTransferAmount = positiveLimit(maxTransferAmount, "maxTransferAmount");
        maxAdminAdjustmentAmount = positiveLimit(
                maxAdminAdjustmentAmount, "maxAdminAdjustmentAmount");
    }

    private static BigDecimal nonNegativeAmount(BigDecimal value, String field) {
        if (value == null || value.stripTrailingZeros().scale() > 2 || value.signum() < 0) {
            throw new IllegalArgumentException(field + " must be non-negative with at most 2 decimals.");
        }
        return value.setScale(2, RoundingMode.UNNECESSARY);
    }

    private static BigDecimal positiveLimit(BigDecimal value, String field) {
        if (value == null || value.stripTrailingZeros().scale() > 2 || value.signum() <= 0) {
            throw new IllegalArgumentException(field + " must be positive with at most 2 decimals.");
        }
        return value.setScale(2, RoundingMode.UNNECESSARY);
    }

    private void write(Path file) {
        Path parent = file.getParent();
        Path temporary = null;
        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }
            temporary = Files.createTempFile(parent, "frontier-economy-config-", ".tmp");
            Files.writeString(temporary, GSON.toJson(this), StandardCharsets.UTF_8);
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new EconomyService.EconomyStorageException(
                    "Could not write economy config: " + ex.getMessage(), ex);
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException ignored) {
                }
            }
        }
    }
}
