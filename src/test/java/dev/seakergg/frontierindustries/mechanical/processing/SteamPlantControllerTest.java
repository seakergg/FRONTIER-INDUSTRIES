package dev.seakergg.frontierindustries.mechanical.processing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SteamPlantControllerTest {
    private static final SteamPlantController.PlantSpec PLANT =
            new SteamPlantController.PlantSpec(
                    new SteamCycle.BoilerSpec(12.0, 10.0, 24.0, 2.0, 4.0),
                    new SteamCycle.EngineSpec(4.0, 120.0, 30.0, 0.5),
                    8.0, 16.0);

    @Test
    void boilerFeedsEngineInSameTickAndConsumesOnlyProducedSteam() {
        var tick = SteamPlantController.advance(
                PLANT, new SteamPlantController.PlantState(
                        new SteamCycle.BoilerState(0, 0, 0)),
                4.0, 8.0, 1.0);

        assertEquals(4.0, tick.steamProduced(), 1.0e-9);
        assertEquals(4.0, tick.steamConsumed(), 1.0e-9);
        assertEquals(120.0, tick.rpm(), 1.0e-9);
        assertEquals(30.0, tick.torqueNm(), 1.0e-9);
        assertTrue(tick.enginePowered());
        assertEquals(0.0, tick.state().boiler().steam(), 1.0e-9);
        assertEquals(0.0, tick.state().boiler().water(), 1.0e-9);
    }

    @Test
    void surplusSteamIsStoredAndUsedByLaterTicks() {
        var first = SteamPlantController.advance(
                PLANT, new SteamPlantController.PlantState(
                        new SteamCycle.BoilerState(0, 5, 0)),
                0, 0, 1.0);
        assertEquals(4.0, first.steamConsumed(), 1.0e-9);
        assertEquals(1.0, first.state().boiler().steam(), 1.0e-9);

        var second = SteamPlantController.advance(
                PLANT, first.state(), 0, 0, 1.0);
        assertEquals(1.0, second.steamConsumed(), 1.0e-9);
        assertEquals(0.0, second.state().boiler().steam(), 1.0e-9);
    }

    @Test
    void lowSteamRemainsStoredUntilMinimumEngineRateIsMet() {
        var tick = SteamPlantController.advance(
                PLANT, new SteamPlantController.PlantState(
                        new SteamCycle.BoilerState(0, 0.25, 0)),
                0, 0, 1.0);

        assertFalse(tick.enginePowered());
        assertEquals(0.0, tick.steamConsumed(), 1.0e-9);
        assertEquals(0.25, tick.state().boiler().steam(), 1.0e-9);
    }

    @Test
    void incomingWaterAndHeatAreRateLimitedBeforeBoilerCapacityChecks() {
        var tick = SteamPlantController.advance(
                PLANT, new SteamPlantController.PlantState(
                        new SteamCycle.BoilerState(0, 0, 0)),
                100, 100, 0.5);

        assertEquals(4.0, tick.waterAccepted(), 1.0e-9);
        assertEquals(8.0, tick.heatAccepted(), 1.0e-9);
        assertEquals(2.0, tick.steamProduced(), 1.0e-9);
        assertEquals(2.0, tick.steamConsumed(), 1.0e-9);
        assertEquals(120.0, tick.rpm(), 1.0e-9);
        assertEquals(30.0, tick.torqueNm(), 1.0e-9);
    }

    @Test
    void rejectsInvalidInputsAndSpecs() {
        assertThrows(IllegalArgumentException.class,
                () -> new SteamPlantController.PlantSpec(
                        null, PLANT.engine(), 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> SteamPlantController.advance(PLANT,
                        new SteamPlantController.PlantState(
                                new SteamCycle.BoilerState(0, 0, 0)),
                        Double.NaN, 0, 1));
        assertThrows(IllegalArgumentException.class,
                () -> SteamPlantController.advance(PLANT,
                        new SteamPlantController.PlantState(
                                new SteamCycle.BoilerState(0, 0, 0)),
                        0, 0, 0));
    }
}
