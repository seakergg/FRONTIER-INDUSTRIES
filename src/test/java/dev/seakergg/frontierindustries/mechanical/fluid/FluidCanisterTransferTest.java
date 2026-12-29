package dev.seakergg.frontierindustries.mechanical.fluid;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FluidCanisterTransferTest {
    @Test
    void emptyCanisterDrainsAtMostItsCapacityFromStorage() {
        FluidCanisterTransfer.Plan plan = FluidCanisterTransfer.plan(
                "", 0.0, "Fluid_Water", 250.0, 1000.0);

        assertNotNull(plan);
        assertEquals(FluidCanisterTransfer.Direction.DRAIN_STORAGE, plan.direction());
        assertEquals("Fluid_Water", plan.fluidId());
        assertEquals(100.0, plan.amount(), 1e-9);
        assertEquals("Fluid_Water", plan.resultingCanisterFluidId());
        assertEquals(100.0, plan.resultingCanisterVolume(), 1e-9);
    }

    @Test
    void partiallyFilledCanisterTransfersOnlyAvailableStorageCapacity() {
        FluidCanisterTransfer.Plan plan = FluidCanisterTransfer.plan(
                "Fluid_Water", 100.0, "Fluid_Water", 90.0, 100.0);

        assertNotNull(plan);
        assertEquals(FluidCanisterTransfer.Direction.FILL_STORAGE, plan.direction());
        assertEquals(10.0, plan.amount(), 1e-9);
        assertEquals("Fluid_Water", plan.resultingCanisterFluidId());
        assertEquals(90.0, plan.resultingCanisterVolume(), 1e-9);
    }

    @Test
    void fullyTransferredCanisterReturnsToEmptyState() {
        FluidCanisterTransfer.Plan plan = FluidCanisterTransfer.plan(
                "Fluid_Water", 75.0, "", 0.0, 100.0);

        assertNotNull(plan);
        assertEquals(75.0, plan.amount(), 1e-9);
        assertEquals("", plan.resultingCanisterFluidId());
        assertEquals(0.0, plan.resultingCanisterVolume(), 1e-9);
    }

    @Test
    void rejectsFluidMixingAndUnavailableCapacity() {
        assertNull(FluidCanisterTransfer.plan(
                "Fluid_Lava", 20.0, "Fluid_Water", 10.0, 100.0));
        assertNull(FluidCanisterTransfer.plan(
                "Fluid_Water", 20.0, "Fluid_Water", 100.0, 100.0));
        assertNull(FluidCanisterTransfer.plan(
                "", 0.0, "", 0.0, 100.0));
    }

    @Test
    void rejectsInvalidCanisterAndStorageState() {
        assertNull(FluidCanisterTransfer.plan(
                "Fluid_Water", Double.NaN, "", 0.0, 100.0));
        assertNull(FluidCanisterTransfer.plan(
                "Fluid_Water", 101.0, "", 0.0, 100.0));
        assertNull(FluidCanisterTransfer.plan(
                "", 20.0, "", 0.0, 100.0));
        assertNull(FluidCanisterTransfer.plan(
                "", 0.0, "Fluid_Water", 101.0, 100.0));
    }
}
