package dev.seakergg.frontierindustries.mechanical.fluid;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WorldWaterSourceIntakeTest {
    private static final int WATER_ID = 17;

    @Test
    void acceptsOnlyAFullLevelWaterCellForAnEmptyCanister() {
        assertTrue(WorldWaterSourceIntake.canCollect(
                WATER_ID, WATER_ID, 1, 1, "", 0.0));
    }

    @Test
    void rejectsFlowingCellsAndUnrelatedFluids() {
        assertFalse(WorldWaterSourceIntake.canCollect(
                WATER_ID, WATER_ID, 0, 1, "", 0.0));
        assertFalse(WorldWaterSourceIntake.canCollect(
                18, WATER_ID, 1, 1, "", 0.0));
    }

    @Test
    void rejectsNonEmptyOrInvalidCanisters() {
        assertFalse(WorldWaterSourceIntake.canCollect(
                WATER_ID, WATER_ID, 1, 1, "Fluid_Water", 10.0));
        assertFalse(WorldWaterSourceIntake.canCollect(
                WATER_ID, WATER_ID, 1, 1, "", Double.NaN));
        assertFalse(WorldWaterSourceIntake.canCollect(
                WATER_ID, WATER_ID, 1, 1, "", -1.0));
    }

    @Test
    void rejectsInvalidWaterAssetAndFluidLevels() {
        assertFalse(WorldWaterSourceIntake.canCollect(
                WATER_ID, -1, 1, 1, "", 0.0));
        assertFalse(WorldWaterSourceIntake.canCollect(
                WATER_ID, WATER_ID, 0, 0, "", 0.0));
        assertFalse(WorldWaterSourceIntake.canCollect(
                WATER_ID, WATER_ID, 2, 1, "", 0.0));
    }
}
