package dev.seakergg.frontierindustries.mechanical.fluid;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SpoutFluidTransferTest {
    @Test
    void startsOutputInAnEmptyWorldCell() {
        SpoutFluidTransfer.Plan plan = SpoutFluidTransfer.plan(
                "Fluid_Water", 4.0, true, "", 0, 8);
        assertNotNull(plan);
        assertEquals("Fluid_Water", plan.fluidId());
        assertEquals(1, plan.resultingLevel());
    }

    @Test
    void raisesAnAdjacentMatchingFluidByOneLevel() {
        SpoutFluidTransfer.Plan plan = SpoutFluidTransfer.plan(
                "Fluid_Water", 4.0, false, "Fluid_Water", 3, 8);
        assertNotNull(plan);
        assertEquals(4, plan.resultingLevel());
    }

    @Test
    void refusesToMixDifferentFluids() {
        assertNull(SpoutFluidTransfer.plan(
                "Fluid_Water", 4.0, false, "Fluid_Lava", 2, 8));
    }

    @Test
    void refusesToOverfillAFullCell() {
        assertNull(SpoutFluidTransfer.plan(
                "Fluid_Water", 4.0, false, "Fluid_Water", 8, 8));
    }

    @Test
    void refusesToDispenseWithoutAFullVolumeUnit() {
        assertNull(SpoutFluidTransfer.plan(
                "Fluid_Water", 0.99, true, "", 0, 8));
    }

    @Test
    void rejectsInvalidLevelsAndFluidCapacity() {
        assertNull(SpoutFluidTransfer.plan("Fluid_Water", 1.0, true, "", -1, 8));
        assertNull(SpoutFluidTransfer.plan("Fluid_Water", 1.0, true, "", 0, 0));
        assertNull(SpoutFluidTransfer.plan(" ", 1.0, true, "", 0, 8));
    }
}
