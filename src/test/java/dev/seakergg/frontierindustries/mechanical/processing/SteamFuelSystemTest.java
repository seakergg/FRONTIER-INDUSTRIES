package dev.seakergg.frontierindustries.mechanical.processing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SteamFuelSystemTest {
    private static final SteamFuelSystem.BurnerSpec BURNER =
            new SteamFuelSystem.BurnerSpec(3.0, 4.0);
    private static final SteamFuelSystem.FuelProfile COAL =
            new SteamFuelSystem.FuelProfile("test:coal", 10.0, 5.0);
    private static final SteamFuelSystem.FuelProfile CHARCOAL =
            new SteamFuelSystem.FuelProfile("test:charcoal", 8.0, 2.0);

    @Test
    void refuelRespectsCapacityAndRejectsMixedFuelTypes() {
        var loaded = SteamFuelSystem.refuel(
                BURNER, SteamFuelSystem.BurnerState.empty(), COAL, 3);
        assertEquals("test:coal", loaded.fuelId());
        assertEquals(3.0, loaded.storedFuelUnits(), 1.0e-9);

        var filled = SteamFuelSystem.refuel(BURNER, loaded, COAL, 5);
        assertEquals(4.0, filled.storedFuelUnits(), 1.0e-9);
        assertThrows(IllegalArgumentException.class,
                () -> SteamFuelSystem.refuel(BURNER, filled, CHARCOAL, 1));
    }

    @Test
    void fuelBurnProducesHeatAndPersistsPartialBurnAcrossTicks() {
        var loaded = SteamFuelSystem.refuel(
                BURNER, SteamFuelSystem.BurnerState.empty(), COAL, 2);
        var first = SteamFuelSystem.advance(BURNER, loaded, COAL, 4.0, true);

        assertEquals(0.4, first.fuelConsumed(), 1.0e-9);
        assertEquals(12.0, first.heatGenerated(), 1.0e-9);
        assertEquals(1.6, first.state().storedFuelUnits(), 1.0e-9);
        assertEquals(6.0, first.state().burnTimeRemaining(), 1.0e-9);

        var second = SteamFuelSystem.advance(BURNER, first.state(), COAL, 2.0, true);
        assertEquals(0.2, second.fuelConsumed(), 1.0e-9);
        assertEquals(6.0, second.heatGenerated(), 1.0e-9);
        assertEquals(1.4, second.state().storedFuelUnits(), 1.0e-9);
        assertEquals(4.0, second.state().burnTimeRemaining(), 1.0e-9);
    }

    @Test
    void burnCanCrossMultipleFuelItemsWithoutLosingElapsedTime() {
        var loaded = SteamFuelSystem.refuel(
                BURNER, SteamFuelSystem.BurnerState.empty(), COAL, 3);
        var tick = SteamFuelSystem.advance(BURNER, loaded, COAL, 15.0, true);

        assertEquals(1.5, tick.fuelConsumed(), 1.0e-9);
        assertEquals(45.0, tick.heatGenerated(), 1.0e-9);
        assertEquals(1.5, tick.state().storedFuelUnits(), 1.0e-9);
        assertEquals(5.0, tick.state().burnTimeRemaining(), 1.0e-9);
    }

    @Test
    void burnerOutputIsCappedAndDisabledBurnerDoesNotConsumeFuel() {
        var loaded = SteamFuelSystem.refuel(
                BURNER, SteamFuelSystem.BurnerState.empty(), COAL, 1);
        var disabled = SteamFuelSystem.advance(BURNER, loaded, COAL, 5.0, false);
        assertEquals(0.0, disabled.fuelConsumed(), 1.0e-9);
        assertEquals(0.0, disabled.heatGenerated(), 1.0e-9);
        assertEquals(loaded, disabled.state());

        var enabled = SteamFuelSystem.advance(BURNER, loaded, COAL, 5.0, true);
        assertEquals(15.0, enabled.heatGenerated(), 1.0e-9);
    }

    @Test
    void emptyBurnerStopsAndInvalidStateIsRejected() {
        var tick = SteamFuelSystem.advance(
                BURNER, SteamFuelSystem.BurnerState.empty(), COAL, 10.0, true);
        assertEquals(0.0, tick.fuelConsumed(), 1.0e-9);
        assertEquals(0.0, tick.heatGenerated(), 1.0e-9);

        assertThrows(IllegalArgumentException.class,
                () -> new SteamFuelSystem.FuelProfile("", 10, 4));
        assertThrows(IllegalArgumentException.class,
                () -> SteamFuelSystem.refuel(
                        BURNER, SteamFuelSystem.BurnerState.empty(), COAL, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new SteamFuelSystem.BurnerState("", 1, 0));
    }
}
