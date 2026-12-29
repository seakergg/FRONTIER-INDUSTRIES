package dev.seakergg.frontierindustries.mechanical.fluid;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FluidStorageComponentTest {
    @Test void defaultsToValidEmptyPipeStorage() {
        var component = new FluidStorageComponent();
        assertTrue(component.isValid());
        assertEquals("PIPE", component.getKind());
        assertEquals("", component.getFluidId());
        assertEquals(0.0, component.getVolume(), 1e-9);
        assertEquals(25.0, component.getCapacity(), 1e-9);
        assertEquals(60.0, component.getMaxPressure(), 1e-9);
        assertEquals(FluidNetwork.NodeKind.PIPE, component.nodeSpec().kind());
    }

    @Test void appliesPersistedFluidNetworkState() {
        var component = new FluidStorageComponent();
        component.apply(new FluidNetwork.NodeState(
                "pipe", FluidNetwork.NodeKind.PIPE, "Fluid_Water",
                12.5, 25.0, 30.0, 0.5));

        assertEquals("Fluid_Water", component.getFluidId());
        assertEquals(12.5, component.getVolume(), 1e-9);
        assertTrue(component.isValid());
    }

    @Test void cloneRetainsStateWithoutSharingEnabledFlag() {
        var original = new FluidStorageComponent();
        original.apply(new FluidNetwork.NodeState(
                "pipe", FluidNetwork.NodeKind.PIPE, "Fluid_Water",
                5.0, 25.0, 12.0, 0.2));

        var clone = (FluidStorageComponent) original.clone();
        clone.setEnabled(false);

        assertTrue(original.isEnabled());
        assertFalse(clone.isEnabled());
        assertEquals("Fluid_Water", clone.getFluidId());
        assertEquals(5.0, clone.getVolume(), 1e-9);
    }

    @Test void consumesOnlyMatchingFluidAndPreservesRemainingVolume() {
        var component = new FluidStorageComponent();
        component.apply(new FluidNetwork.NodeState(
                "mixer", FluidNetwork.NodeKind.MACHINE_PORT, "Fluid_Water",
                2.5, 25.0, 4.0, 0.1));

        assertTrue(component.hasFluid("Fluid_Water", 1.0));
        assertFalse(component.hasFluid("Fluid_Milk", 1.0));
        assertTrue(component.consume("Fluid_Water", 1.0));
        assertEquals(1.5, component.getVolume(), 1e-9);
        assertEquals("Fluid_Water", component.getFluidId());
        assertFalse(component.consume("Fluid_Water", 2.0));
        assertEquals(1.5, component.getVolume(), 1e-9);
    }

    @Test void clearsFluidIdWhenStorageIsFullyConsumed() {
        var component = new FluidStorageComponent();
        component.apply(new FluidNetwork.NodeState(
                "mixer", FluidNetwork.NodeKind.PIPE, "Fluid_Water",
                1.0, 25.0, 2.4, 0.04));

        assertTrue(component.consume("Fluid_Water", 1.0));
        assertEquals(0.0, component.getVolume(), 1e-9);
        assertEquals("", component.getFluidId());
    }


    @Test void disabledFluidPortCannotSatisfyOrConsumeRecipeInput() {
        var component = new FluidStorageComponent();
        component.apply(new FluidNetwork.NodeState(
                "mixer", FluidNetwork.NodeKind.MACHINE_PORT, "Fluid_Water",
                2.0, 25.0, 4.0, 0.08));
        component.setEnabled(false);

        assertFalse(component.hasFluid("Fluid_Water", 1.0));
        assertFalse(component.consume("Fluid_Water", 1.0));
        assertEquals(2.0, component.getVolume(), 1e-9);
    }



    @Test void fillsEmptyStorageAndClampsToRemainingCapacity() {
        var component = new FluidStorageComponent();

        assertEquals(10.0, component.fill("Fluid_Water", 10.0), 1e-9);
        assertEquals(15.0, component.fill("Fluid_Water", 20.0), 1e-9);
        assertEquals(25.0, component.getVolume(), 1e-9);
        assertEquals("Fluid_Water", component.getFluidId());
        assertEquals(0.0, component.fill("Fluid_Water", 1.0), 1e-9);
    }

    @Test void refusesToMixDifferentFluidsUntilStorageIsEmpty() {
        var component = new FluidStorageComponent();
        assertEquals(5.0, component.fill("Fluid_Water", 5.0), 1e-9);

        assertEquals(0.0, component.fill("Fluid_Lava", 2.0), 1e-9);
        assertEquals("Fluid_Water", component.getFluidId());
        assertEquals(5.0, component.getVolume(), 1e-9);

        assertEquals(5.0, component.drain(10.0), 1e-9);
        assertEquals("", component.getFluidId());
        assertEquals(2.0, component.fill("Fluid_Lava", 2.0), 1e-9);
        assertEquals("Fluid_Lava", component.getFluidId());
    }

    @Test void drainsOnlyAvailableVolumeAndClearsFluidIdentityWhenEmpty() {
        var component = new FluidStorageComponent();
        assertEquals(8.0, component.fill("Fluid_Water", 8.0), 1e-9);

        assertEquals(3.0, component.drain(3.0), 1e-9);
        assertEquals(5.0, component.getVolume(), 1e-9);
        assertEquals("Fluid_Water", component.getFluidId());

        assertEquals(5.0, component.drain(100.0), 1e-9);
        assertEquals(0.0, component.getVolume(), 1e-9);
        assertEquals("", component.getFluidId());
        assertEquals(0.0, component.drain(1.0), 1e-9);
    }

    @Test void disabledStorageAndInvalidTransferAmountsCannotChangeVolume() {
        var component = new FluidStorageComponent();
        assertEquals(4.0, component.fill("Fluid_Water", 4.0), 1e-9);
        component.setEnabled(false);

        assertEquals(0.0, component.fill("Fluid_Water", 1.0), 1e-9);
        assertEquals(0.0, component.drain(1.0), 1e-9);
        assertEquals(0.0, component.fill("Fluid_Water", Double.NaN), 1e-9);
        assertEquals(0.0, component.drain(Double.POSITIVE_INFINITY), 1e-9);
        assertEquals(4.0, component.getVolume(), 1e-9);
    }

    @Test void rejectsNetworkStateWithChangedCapacity() {
        var component = new FluidStorageComponent();
        assertThrows(IllegalArgumentException.class, () -> component.apply(
                new FluidNetwork.NodeState(
                        "pipe", FluidNetwork.NodeKind.PIPE, "Fluid_Water",
                        5.0, 50.0, 12.0, 0.1)));
    }

    @Test void rejectsInvalidNetworkSnapshotsWithoutMutatingExistingStorage() {
        var component = new FluidStorageComponent();
        component.fill("Fluid_Water", 4.0);

        assertThrows(IllegalArgumentException.class, () -> component.apply(
                new FluidNetwork.NodeState("pipe", FluidNetwork.NodeKind.PIPE,
                        "Fluid_Water", Double.NaN, 25.0, 0.0, 0.0)));
        assertThrows(IllegalArgumentException.class, () -> component.apply(
                new FluidNetwork.NodeState("pipe", FluidNetwork.NodeKind.TANK,
                        "Fluid_Water", 5.0, 25.0, 12.0, 0.2)));
        assertThrows(IllegalArgumentException.class, () -> component.apply(
                new FluidNetwork.NodeState("pipe", FluidNetwork.NodeKind.PIPE,
                        "", 5.0, 25.0, 12.0, 0.2)));
        assertThrows(IllegalArgumentException.class, () -> component.apply(
                new FluidNetwork.NodeState("pipe", FluidNetwork.NodeKind.PIPE,
                        "Fluid_Water", 5.0, 25.0, 12.0, 0.9)));

        assertEquals(4.0, component.getVolume(), 1e-9);
        assertEquals("Fluid_Water", component.getFluidId());
        assertTrue(component.isValid());
    }
}
