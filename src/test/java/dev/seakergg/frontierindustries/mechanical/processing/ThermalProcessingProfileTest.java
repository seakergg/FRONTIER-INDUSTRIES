package dev.seakergg.frontierindustries.mechanical.processing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ThermalProcessingProfileTest {
    @Test
    void exposesFireLavaAndIceFanModes() {
        assertEquals(1.0, ThermalProcessingProfile.FanMode.FIRE.heatMultiplier());
        assertEquals(2.0, ThermalProcessingProfile.FanMode.LAVA.heatMultiplier());
        assertEquals(1.0, ThermalProcessingProfile.FanMode.ICE.coolingMultiplier());
        assertEquals(0.0, ThermalProcessingProfile.FanMode.ICE.heatMultiplier());
    }

    @Test
    void redCrystalSizesScaleOutputWithoutChangingLifetime() {
        assertEquals(1.0, ThermalProcessingProfile.RedCrystalSize.SMALL.outputMultiplier());
        assertEquals(2.0, ThermalProcessingProfile.RedCrystalSize.MEDIUM.outputMultiplier());
        assertEquals(4.0, ThermalProcessingProfile.RedCrystalSize.LARGE.outputMultiplier());
        assertFalse(ThermalProcessingProfile.consumesCrystalDuringOperation());
    }

    @Test
    void calculatesThermalOutputFromModeAndCrystalSize() {
        assertEquals(8.0, ThermalProcessingProfile.calculateThermalOutput(
                ThermalProcessingProfile.FanMode.LAVA,
                ThermalProcessingProfile.RedCrystalSize.MEDIUM, 2.0));
        assertEquals(8.0, ThermalProcessingProfile.calculateThermalOutput(
                ThermalProcessingProfile.FanMode.ICE,
                ThermalProcessingProfile.RedCrystalSize.LARGE, 2.0));
    }

    @Test
    void rejectsMissingProfilesAndInvalidBaseOutput() {
        assertThrows(IllegalArgumentException.class, () ->
                ThermalProcessingProfile.calculateThermalOutput(null,
                        ThermalProcessingProfile.RedCrystalSize.SMALL, 1.0));
        assertThrows(IllegalArgumentException.class, () ->
                ThermalProcessingProfile.calculateThermalOutput(
                        ThermalProcessingProfile.FanMode.FIRE,
                        ThermalProcessingProfile.RedCrystalSize.SMALL, Double.NaN));
        assertThrows(IllegalArgumentException.class, () ->
                ThermalProcessingProfile.calculateThermalOutput(
                        ThermalProcessingProfile.FanMode.FIRE,
                        ThermalProcessingProfile.RedCrystalSize.SMALL, -1.0));
    }
}
