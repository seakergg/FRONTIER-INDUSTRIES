package dev.seakergg.frontierindustries.mechanical.processing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SteamCycleTest {
    private static final SteamCycle.BoilerSpec BOILER =
            new SteamCycle.BoilerSpec(10.0, 8.0, 20.0, 2.0, 4.0);
    private static final SteamCycle.EngineSpec ENGINE =
            new SteamCycle.EngineSpec(4.0, 120.0, 30.0, 0.5);

    @Test
    void boilerConvertsWaterOnlyWhenHeatAndSteamCapacityAreAvailable() {
        var tick = SteamCycle.advanceBoiler(
                BOILER, new SteamCycle.BoilerState(0.0, 0.0, 0.0),
                5.0, 8.0, 1.0);

        assertEquals(4.0, tick.steamProduced(), 1.0e-9);
        assertEquals(1.0, tick.state().water(), 1.0e-9);
        assertEquals(4.0, tick.state().steam(), 1.0e-9);
        assertEquals(0.0, tick.state().storedHeat(), 1.0e-9);
        assertEquals(5.0, tick.waterAccepted(), 1.0e-9);
        assertEquals(8.0, tick.heatAccepted(), 1.0e-9);
    }

    @Test
    void boilerRespectsAllCapacitiesAndCarriesUnusedInputsForward() {
        var state = new SteamCycle.BoilerState(9.0, 7.0, 19.0);
        var tick = SteamCycle.advanceBoiler(BOILER, state, 5.0, 5.0, 1.0);

        assertEquals(1.0, tick.waterAccepted(), 1.0e-9);
        assertEquals(1.0, tick.heatAccepted(), 1.0e-9);
        assertEquals(1.0, tick.steamProduced(), 1.0e-9);
        assertEquals(9.0, tick.state().water(), 1.0e-9);
        assertEquals(8.0, tick.state().steam(), 1.0e-9);
        assertEquals(18.0, tick.state().storedHeat(), 1.0e-9);
    }

    @Test
    void boilerDoesNotCreateSteamWithoutWaterOrHeat() {
        var noWater = SteamCycle.advanceBoiler(
                BOILER, new SteamCycle.BoilerState(0.0, 0.0, 10.0),
                0.0, 0.0, 1.0);
        var noHeat = SteamCycle.advanceBoiler(
                BOILER, new SteamCycle.BoilerState(5.0, 0.0, 0.0),
                0.0, 0.0, 1.0);

        assertEquals(0.0, noWater.steamProduced(), 1.0e-9);
        assertEquals(0.0, noHeat.steamProduced(), 1.0e-9);
        assertEquals(5.0, noHeat.state().water(), 1.0e-9);
    }

    @Test
    void engineScalesOutputToAvailableSteamAndNeverConsumesMoreThanDemand() {
        var half = SteamCycle.advanceEngine(ENGINE, 2.0, 1.0);
        var full = SteamCycle.advanceEngine(ENGINE, 20.0, 1.0);

        assertTrue(half.powered());
        assertEquals(2.0, half.steamConsumed(), 1.0e-9);
        assertEquals(60.0, half.rpm(), 1.0e-9);
        assertEquals(15.0, half.torqueNm(), 1.0e-9);
        assertEquals(4.0, full.steamConsumed(), 1.0e-9);
        assertEquals(120.0, full.rpm(), 1.0e-9);
        assertEquals(30.0, full.torqueNm(), 1.0e-9);
    }

    @Test
    void engineRemainsStoppedBelowMinimumSteamRate() {
        var tick = SteamCycle.advanceEngine(ENGINE, 0.1, 1.0);

        assertFalse(tick.powered());
        assertEquals(0.0, tick.steamConsumed(), 1.0e-9);
        assertEquals(0.0, tick.rpm(), 1.0e-9);
        assertEquals(0.0, tick.torqueNm(), 1.0e-9);
    }

    @Test
    void rejectsInvalidSpecsInputsAndOverCapacityState() {
        assertThrows(IllegalArgumentException.class,
                () -> new SteamCycle.BoilerSpec(0, 1, 1, 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new SteamCycle.EngineSpec(1, 100, 10, 2));
        assertThrows(IllegalArgumentException.class,
                () -> SteamCycle.advanceEngine(ENGINE, Double.NaN, 1));
        assertThrows(IllegalArgumentException.class,
                () -> SteamCycle.advanceBoiler(BOILER,
                        new SteamCycle.BoilerState(11, 0, 0), 0, 0, 1));
    }
}
