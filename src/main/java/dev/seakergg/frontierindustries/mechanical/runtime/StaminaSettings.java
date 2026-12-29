package dev.seakergg.frontierindustries.mechanical.runtime;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;

/** Server-editable stamina costs shared by manual machinery and the jetpack adapter. */
public final class StaminaSettings {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private double manualCrankCost = 8.0;
    private double jetpackActivationCost = 12.0;
    private double jetpackDrainPerSecond = 10.0;
    private double jetpackMinimumStartStamina = 15.0;

    public static StaminaSettings defaults() {
        return new StaminaSettings();
    }

    public static StaminaSettings loadOrCreate(Path path) {
        if (path == null) throw new IllegalArgumentException("path cannot be null");
        Path file = path.toAbsolutePath();
        if (!Files.exists(file)) {
            StaminaSettings defaults = defaults();
            defaults.write(file);
            return defaults;
        }
        try {
            StaminaSettings loaded = GSON.fromJson(
                    Files.readString(file, StandardCharsets.UTF_8), StaminaSettings.class);
            if (loaded == null) throw new IllegalArgumentException("Stamina settings file is empty.");
            loaded.validate();
            return loaded;
        } catch (IOException | JsonParseException | IllegalArgumentException ex) {
            throw new IllegalStateException("Could not load stamina settings: " + ex.getMessage(), ex);
        }
    }

    public double manualCrankCost() { return manualCrankCost; }
    public double jetpackActivationCost() { return jetpackActivationCost; }
    public double jetpackDrainPerSecond() { return jetpackDrainPerSecond; }
    public double jetpackMinimumStartStamina() { return jetpackMinimumStartStamina; }

    private void validate() {
        manualCrankCost = bounded(manualCrankCost, 0.1, 1000.0, "manualCrankCost");
        jetpackActivationCost = bounded(jetpackActivationCost, 0.0, 1000.0, "jetpackActivationCost");
        jetpackDrainPerSecond = bounded(jetpackDrainPerSecond, 0.0, 1000.0, "jetpackDrainPerSecond");
        jetpackMinimumStartStamina = bounded(
                jetpackMinimumStartStamina, 0.0, 1000.0, "jetpackMinimumStartStamina");
    }

    private static double bounded(double value, double min, double max, String field) {
        if (!Double.isFinite(value) || value < min || value > max) {
            throw new IllegalArgumentException(field + " must be between " + min + " and " + max + ".");
        }
        return value;
    }

    private void write(Path file) {
        Path temp = null;
        try {
            Path parent = file.getParent();
            if (parent != null) Files.createDirectories(parent);
            temp = Files.createTempFile(parent, "frontier-stamina-", ".tmp");
            Files.writeString(temp, GSON.toJson(this), StandardCharsets.UTF_8);
            try {
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Could not write stamina settings: " + ex.getMessage(), ex);
        } finally {
            if (temp != null) try { Files.deleteIfExists(temp); } catch (IOException ignored) { }
        }
    }
}
