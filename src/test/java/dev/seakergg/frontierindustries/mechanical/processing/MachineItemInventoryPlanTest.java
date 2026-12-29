package dev.seakergg.frontierindustries.mechanical.processing;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MachineItemInventoryPlanTest {
    @Test void aggregatesNativeSlotSnapshotsByItemId() {
        var stacks = List.of(
                new MachineItemInventoryPlan.Stack("frontier:copper_ore", 3),
                new MachineItemInventoryPlan.Stack("frontier:copper_ore", 2),
                new MachineItemInventoryPlan.Stack("frontier:iron_ingot", 1));
        assertEquals(Map.of(
                "frontier:copper_ore", 5,
                "frontier:iron_ingot", 1), MachineItemInventoryPlan.aggregate(stacks));
    }

    @Test void createsStableStackPlanFromRecipeInventory() {
        var stacks = MachineItemInventoryPlan.toStacks(Map.of(
                "frontier:iron_plate", 2,
                "frontier:crushed_ore", 6));
        assertEquals(List.of(
                new MachineItemInventoryPlan.Stack("frontier:crushed_ore", 6),
                new MachineItemInventoryPlan.Stack("frontier:iron_plate", 2)), stacks);
    }

    @Test void calculatesSlotCapacityUsingStackLimits() {
        assertTrue(MachineItemInventoryPlan.fits(Map.of("frontier:ore", 128), 2, 64));
        assertFalse(MachineItemInventoryPlan.fits(Map.of("frontier:ore", 129), 2, 64));
        assertFalse(MachineItemInventoryPlan.fits(Map.of(
                "frontier:ore_a", 1, "frontier:ore_b", 1), 1, 64));
    }

    @Test void rejectsInvalidCountsBeforeAnyContainerMutation() {
        assertThrows(IllegalArgumentException.class,
                () -> MachineItemInventoryPlan.toStacks(Map.of("frontier:bad", 0)));
        assertThrows(IllegalArgumentException.class,
                () -> new MachineItemInventoryPlan.Stack(" ", 1));
    }
}
