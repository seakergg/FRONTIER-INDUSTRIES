package dev.seakergg.frontierindustries.mechanical.fluid;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SteamMachineRuntimeTest {
    @Test
    void steamEngineSourceStrengthTracksStoredSteamFraction() {
        assertEquals(0.0, SteamMachineRuntime.engineSourceStrength("Fluid_Water", 25, 25), 1e-9);
        assertEquals(0.0, SteamMachineRuntime.engineSourceStrength("Fluid_Steam", 0, 25), 1e-9);
        assertEquals(0.5, SteamMachineRuntime.engineSourceStrength("Fluid_Steam", 12.5, 25), 1e-9);
        assertEquals(1.0, SteamMachineRuntime.engineSourceStrength("Fluid_Steam", 50, 25), 1e-9);
        assertEquals(0.0, SteamMachineRuntime.engineSourceStrength("Fluid_Steam", Double.NaN, 25), 1e-9);
    }

    @Test
    void steamEngineConsumptionScalesWithOutputAndCapsLongTicks() {
        assertEquals(0.625,
                SteamMachineRuntime.engineSteamConsumption(24, 0.25), 1e-9);
        assertEquals(0.3125,
                SteamMachineRuntime.engineSteamConsumption(12, 0.25), 1e-9);
        assertEquals(0.625,
                SteamMachineRuntime.engineSteamConsumption(24, 5.0), 1e-9);
        assertEquals(0.0,
                SteamMachineRuntime.engineSteamConsumption(Double.NaN, 0.25), 1e-9);
    }

    @Test
    void boilerConversionRequiresEnabledPoweredWaterStorage() {
        assertTrue(SteamMachineRuntime.boilerMayConvert(
                true, true, false, "Fluid_Water", 10.0));
        assertFalse(SteamMachineRuntime.boilerMayConvert(
                false, true, false, "Fluid_Water", 10.0));
        assertFalse(SteamMachineRuntime.boilerMayConvert(
                true, false, false, "Fluid_Water", 10.0));
        assertFalse(SteamMachineRuntime.boilerMayConvert(
                true, true, true, "Fluid_Water", 10.0));
        assertFalse(SteamMachineRuntime.boilerMayConvert(
                true, true, false, "Fluid_Steam", 10.0));
        assertFalse(SteamMachineRuntime.boilerMayConvert(
                true, true, false, "Fluid_Water", 0.0));
    }
}
