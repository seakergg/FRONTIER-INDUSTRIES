package dev.seakergg.frontierindustries.mechanical.fluid;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WorldWaterPumpIntakeTest {
    private static final int WATER_ID = 17;

    @Test
    void transfersOnlyWholeFluidLevelUnitsWithinOutletCapacity() {
        var plan = WorldWaterPumpIntake.plan(
                WATER_ID, WATER_ID, 8, 8, 25.0, 100.0);

        assertNotNull(plan);
        assertEquals(2, plan.levelsToTransfer());
        assertEquals(6, plan.remainingLevel());
        assertEquals(25.0, plan.amount(), 1e-9);
    }

    @Test
    void supportsPartialSourceCellsAndRespectsFlowCredit() {
        var plan = WorldWaterPumpIntake.plan(
                WATER_ID, WATER_ID, 3, 8, 100.0, 25.0);

        assertNotNull(plan);
        assertEquals(2, plan.levelsToTransfer());
        assertEquals(1, plan.remainingLevel());
        assertEquals(25.0, plan.amount(), 1e-9);

        assertNull(WorldWaterPumpIntake.plan(
                WATER_ID, WATER_ID, 8, 8, 100.0, 10.0));
    }

    @Test
    void rejectsWrongFluidsEmptyCellsAndUnavailableCapacity() {
        assertNull(WorldWaterPumpIntake.plan(18, WATER_ID, 8, 8, 100.0, 100.0));
        assertNull(WorldWaterPumpIntake.plan(WATER_ID, WATER_ID, 0, 8, 100.0, 100.0));
        assertNull(WorldWaterPumpIntake.plan(WATER_ID, WATER_ID, 8, 8, 0.0, 100.0));
    }

    @Test
    void rejectsInvalidLevelsAndNonFiniteInputs() {
        assertNull(WorldWaterPumpIntake.plan(WATER_ID, WATER_ID, 9, 8, 100.0, 100.0));
        assertNull(WorldWaterPumpIntake.plan(WATER_ID, WATER_ID, 8, 0, 100.0, 100.0));
        assertNull(WorldWaterPumpIntake.plan(WATER_ID, WATER_ID, 8, 8, Double.NaN, 100.0));
        assertNull(WorldWaterPumpIntake.plan(WATER_ID, WATER_ID, 8, 8, 100.0, Double.NaN));
    }
}
