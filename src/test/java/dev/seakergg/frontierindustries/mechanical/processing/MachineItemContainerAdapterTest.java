package dev.seakergg.frontierindustries.mechanical.processing;

import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.SimpleItemContainer;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MachineItemContainerAdapterTest {
    private final MachineItemContainerAdapter adapter = new MachineItemContainerAdapter();

    @Test void readsNativeStacksAsAggregatedItemCounts() {
        var container = new SimpleItemContainer((short) 4);
        container.addItemStack(new ItemStack("frontier:copper_ore", 3));
        container.addItemStack(new ItemStack("frontier:copper_ore", 2));
        container.addItemStack(new ItemStack("frontier:iron_ingot", 1));

        assertEquals(Map.of(
                "frontier:copper_ore", 5,
                "frontier:iron_ingot", 1), adapter.read(container));
    }

    @Test void replacesNativeInventoryWithRecipeEngineResult() {
        var container = new SimpleItemContainer((short) 4);
        container.addItemStack(new ItemStack("frontier:copper_ore", 3));

        assertTrue(adapter.replaceContents(container, Map.of(
                "frontier:crushed_copper_ore", 6,
                "frontier:iron_ingot", 2)));
        assertEquals(Map.of(
                "frontier:crushed_copper_ore", 6,
                "frontier:iron_ingot", 2), adapter.read(container));
    }

    @Test void capacityFailureLeavesOriginalNativeInventoryUnchanged() {
        var container = new SimpleItemContainer((short) 2);
        container.addItemStack(new ItemStack("frontier:ore_a", 1));

        assertFalse(adapter.replaceContents(container, Map.of(
                "frontier:item_a", 1,
                "frontier:item_b", 1,
                "frontier:item_c", 1)));
        assertEquals(Map.of("frontier:ore_a", 1), adapter.read(container));
    }

    @Test void rejectsInvalidDesiredInventoryBeforeChangingContainer() {
        var container = new SimpleItemContainer((short) 2);
        container.addItemStack(new ItemStack("frontier:ore", 2));

        assertThrows(IllegalArgumentException.class,
                () -> adapter.replaceContents(container, Map.of("frontier:bad", 0)));
        assertEquals(Map.of("frontier:ore", 2), adapter.read(container));
    }
}
