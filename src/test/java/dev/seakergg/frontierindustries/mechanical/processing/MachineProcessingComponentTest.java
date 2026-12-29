package dev.seakergg.frontierindustries.mechanical.processing;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MachineProcessingComponentTest {
    @Test void insertedAndExtractedItemsPersistAcrossSnapshots() {
        var component = new MachineProcessingComponent();
        component.insertItems("mechanical_presser", "hytale:iron_ingot", 3);
        assertEquals(3, component.getInventory("mechanical_presser").get("hytale:iron_ingot"));

        component.extractItems("mechanical_presser", "hytale:iron_ingot", 1);
        var restored = new MachineProcessingComponent();
        restored.apply(component.snapshot("mechanical_presser"));

        assertEquals(2, restored.getInventory("mechanical_presser").get("hytale:iron_ingot"));
    }

    @Test void snapshotPreservesActiveRecipeProgressAndCompletedBatches() {
        var component = new MachineProcessingComponent();
        component.apply(new MachineProcessingEngine.Snapshot(
                "mechanical_presser",
                Map.of("hytale:iron_ingot", 4),
                true,
                "frontier:pressed_iron_plate",
                3.25,
                7));

        var snapshot = component.snapshot("mechanical_presser");
        assertEquals("frontier:pressed_iron_plate", snapshot.activeRecipeId());
        assertEquals(3.25, snapshot.progressSeconds());
        assertEquals(7, snapshot.completedBatches());
        assertEquals(4, snapshot.inventory().get("hytale:iron_ingot"));
    }

    @Test void capacityAndMissingItemChecksDoNotPartiallyMutateInventory() {
        var component = new MachineProcessingComponent();
        component.insertItems("mechanical_presser", "frontier:item_a", 64);
        component.insertItems("mechanical_presser", "frontier:item_b", 64);
        component.insertItems("mechanical_presser", "frontier:item_c", 64);
        component.insertItems("mechanical_presser", "frontier:item_d", 64);

        assertThrows(IllegalStateException.class,
                () -> component.insertItems("mechanical_presser", "frontier:item_e", 1));
        assertThrows(IllegalStateException.class,
                () -> component.extractItems("mechanical_presser", "frontier:item_a", 65));
        assertEquals(64, component.getInventory("mechanical_presser").get("frontier:item_a"));
        assertFalse(component.getInventory("mechanical_presser").containsKey("frontier:item_e"));
    }

    @Test void cloneKeepsInventoryAndProcessingStateIndependent() {
        var original = new MachineProcessingComponent();
        original.insertItems("millstone", "hytale:wheat", 5);
        var clone = (MachineProcessingComponent) original.clone();
        clone.extractItems("millstone", "hytale:wheat", 2);

        assertEquals(5, original.getInventory("millstone").get("hytale:wheat"));
        assertEquals(3, clone.getInventory("millstone").get("hytale:wheat"));
    }
}
