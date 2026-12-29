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

    @Test void rejectsNetworkStateWithChangedCapacity() {
        var component = new FluidStorageComponent();
        assertThrows(IllegalArgumentException.class, () -> component.apply(
                new FluidNetwork.NodeState(
                        "pipe", FluidNetwork.NodeKind.PIPE, "Fluid_Water",
                        5.0, 50.0, 12.0, 0.1)));
    }
    @Test void consumesOnlyMatchingFluidAndClearsIdentityWhenEmpty() {
        var component = new FluidStorageComponent();
        component.apply(new FluidNetwork.NodeState(
                "tank", FluidNetwork.NodeKind.TANK, "Fluid_Water",
                12.0, 25.0, 20.0, 0.48));

        assertFalse(component.consume("Fluid_Lava", 2.0));
        assertFalse(component.consume("Fluid_Water", 13.0));
        assertTrue(component.consume("Fluid_Water", 10.0));
        assertEquals(2.0, component.getVolume(), 1e-9);
        assertTrue(component.consume("Fluid_Water", 2.0));
        assertEquals(0.0, component.getVolume(), 1e-9);
        assertEquals("", component.getFluidId());
    }

    @Test void disabledStorageCannotSupplyRecipeFluid() {
        var component = new FluidStorageComponent();
        component.apply(new FluidNetwork.NodeState(
                "tank", FluidNetwork.NodeKind.TANK, "Fluid_Water",
                20.0, 25.0, 20.0, 0.8));
        component.setEnabled(false);
        assertFalse(component.hasFluid("Fluid_Water", 1.0));
        assertFalse(component.consume("Fluid_Water", 1.0));
        assertEquals(20.0, component.getVolume(), 1e-9);
    }

}
