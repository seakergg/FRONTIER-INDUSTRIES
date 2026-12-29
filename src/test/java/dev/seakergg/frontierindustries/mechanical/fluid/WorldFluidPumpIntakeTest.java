package dev.seakergg.frontierindustries.mechanical.fluid;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WorldFluidPumpIntakeTest {
    @Test
    void plansWaterAndLavaIntakeUsingTheirOwnFluidIds() {
        var water = WorldFluidPumpIntake.plan(17, 17, 1, 1, 100.0, 100.0);
        var lava = WorldFluidPumpIntake.plan(18, 18, 1, 1, 100.0, 100.0);

        assertNotNull(water);
        assertEquals(100.0, water.amount(), 1.0e-9);
        assertEquals(0, water.remainingLevel());
        assertNotNull(lava);
        assertEquals(100.0, lava.amount(), 1.0e-9);
        assertEquals(0, lava.remainingLevel());
    }

    @Test
    void rejectsFluidIdentityMismatchAndInvalidSourceLevels() {
        assertNull(WorldFluidPumpIntake.plan(18, 17, 1, 1, 100.0, 100.0));
        assertNull(WorldFluidPumpIntake.plan(17, 17, 0, 1, 100.0, 100.0));
        assertNull(WorldFluidPumpIntake.plan(17, 17, 2, 1, 100.0, 100.0));
    }

    @Test
    void respectsCapacityAndAccumulatedFlowCreditForEitherFluid() {
        var plan = WorldFluidPumpIntake.plan(18, 18, 1, 1, 40.0, 60.0);

        assertNotNull(plan);
        assertEquals(0, plan.levelsToTransfer());
        assertNull(WorldFluidPumpIntake.plan(18, 18, 1, 1, 100.0, 40.0));
    }
}
