package dev.seakergg.frontierindustries.mechanical.processing;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MachineProcessingComponentTest {
    @Test void storesRecipeProgressWhileNativeContainerOwnsInventory() {
        var component = new MachineProcessingComponent();
        Map<String, Integer> nativeInventory = Map.of("hytale:iron_ingot", 4);
        component.apply(new MachineProcessingEngine.Snapshot(
                "mechanical_presser", nativeInventory, true,
                "frontier:pressed_iron_plate", 3.25, 7));

        var snapshot = component.snapshot("mechanical_presser", nativeInventory);
        assertEquals("frontier:pressed_iron_plate", snapshot.activeRecipeId());
        assertEquals(3.25, snapshot.progressSeconds());
        assertEquals(7, snapshot.completedBatches());
        assertEquals(nativeInventory, snapshot.inventory());
    }

    @Test void disabledStateAndProgressSurviveCloneIndependently() {
        var original = new MachineProcessingComponent();
        original.apply(new MachineProcessingEngine.Snapshot(
                "millstone", Map.of(), true, "frontier:ground_wheat", 1.5, 2));

        var clone = (MachineProcessingComponent) original.clone();
        clone.setEnabled(false);

        assertTrue(original.isEnabled());
        assertFalse(clone.isEnabled());
        assertEquals("frontier:ground_wheat", clone.getActiveRecipeId());
        assertEquals(1.5, clone.getProgressSeconds());
        assertEquals(2, clone.getCompletedBatches());
    }

    @Test void fluidReservationPersistsAcrossCloneAndCanBeCleared() {
        var original = new MachineProcessingComponent();
        original.reserveFluid("frontier:mixed_mortar", "Fluid_Water", 1.0);

        var clone = (MachineProcessingComponent) original.clone();
        assertTrue(clone.hasFluidReservationFor("frontier:mixed_mortar"));
        assertEquals("Fluid_Water", clone.getReservedFluidId());
        assertEquals(1.0, clone.getReservedFluidAmount(), 1e-9);

        clone.clearFluidReservation();
        assertTrue(original.hasFluidReservationFor("frontier:mixed_mortar"));
        assertFalse(clone.hasFluidReservationFor("frontier:mixed_mortar"));
        assertEquals(0.0, clone.getReservedFluidAmount(), 1e-9);
    }


    @Test void rejectsInvalidOrConflictingFluidReservations() {
        var component = new MachineProcessingComponent();
        assertThrows(IllegalArgumentException.class,
                () -> component.reserveFluid("frontier:mixed_mortar", "Fluid_Water", 0.0));
        component.reserveFluid("frontier:mixed_mortar", "Fluid_Water", 1.0);
        assertThrows(IllegalStateException.class,
                () -> component.reserveFluid("frontier:mixed_mortar", "Fluid_Water", 2.0));
    }


    @Test void emptyActiveRecipeIsRepresentedAsNullInEngineSnapshot() {
        var component = new MachineProcessingComponent();
        var snapshot = component.snapshot("mixer", Map.of());
        assertNull(snapshot.activeRecipeId());
        assertEquals(0.0, snapshot.progressSeconds());
        assertEquals(0, snapshot.completedBatches());
        assertTrue(snapshot.enabled());
    }
}
