package dev.seakergg.frontierindustries.mechanical.processing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ThermalProcessingProfileTest {
    @Test
    void exposesFireLavaAndIceFanModes() {
        assertEquals("Fluid_Fire_Essence", ThermalProcessingProfile.FanMode.FIRE.fluidId());
        assertEquals("Fluid_Ice_Essence", ThermalProcessingProfile.FanMode.ICE.fluidId());
        assertTrue(ThermalProcessingProfile.FanMode.FIRE.hasVerifiedFluidAsset());
        assertTrue(ThermalProcessingProfile.FanMode.ICE.hasVerifiedFluidAsset());
        assertTrue(ThermalProcessingProfile.FanMode.LAVA.hasVerifiedFluidAsset());
        assertEquals("Lava_Source", ThermalProcessingProfile.FanMode.LAVA.fluidId());
        assertEquals(1.0, ThermalProcessingProfile.FanMode.FIRE.heatMultiplier());
        assertEquals(2.0, ThermalProcessingProfile.FanMode.LAVA.heatMultiplier());
        assertEquals(1.0, ThermalProcessingProfile.FanMode.ICE.coolingMultiplier());
    }

    @Test
    void representsHeatingAndCoolingWithOppositeSigns() {
        assertEquals(3.0, ThermalProcessingProfile.FanMode.FIRE.signedThermalEffect(3.0));
        assertEquals(6.0, ThermalProcessingProfile.FanMode.LAVA.signedThermalEffect(3.0));
        assertEquals(-3.0, ThermalProcessingProfile.FanMode.ICE.signedThermalEffect(3.0));
        assertThrows(IllegalArgumentException.class,
                () -> ThermalProcessingProfile.FanMode.ICE.signedThermalEffect(Double.NaN));
    }

    @Test
    void redCrystalSizesHaveStableIdsAndScaleOutputWithoutChangingLifetime() {
        assertEquals("Rock_Crystal_Red_Small",
                ThermalProcessingProfile.RedCrystalSize.SMALL.itemId());
        assertEquals("Rock_Crystal_Red_Medium",
                ThermalProcessingProfile.RedCrystalSize.MEDIUM.itemId());
        assertEquals("Rock_Crystal_Red_Large",
                ThermalProcessingProfile.RedCrystalSize.LARGE.itemId());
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
