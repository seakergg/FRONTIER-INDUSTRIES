package dev.seakergg.frontierindustries.mechanical.processing;

import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** Bridges the deterministic recipe engine to Hytale's persistent native block inventory. */
public final class MachineItemContainerAdapter {
    public Map<String, Integer> read(ItemContainer container) {
        Objects.requireNonNull(container, "container");
        Map<String, Integer> items = new LinkedHashMap<>();
        for (short slot = 0; slot < container.getCapacity(); slot++) {
            ItemStack stack = container.getItemStack(slot);
            if (stack == null || stack.getQuantity() <= 0) continue;
            items.merge(stack.getItemId(), stack.getQuantity(), Math::addExact);
        }
        return Map.copyOf(items);
    }

    /**
     * Replaces the native contents only after the target inventory fits in a staged clone.
     * Machine recipes do not transform item metadata, so output stacks are recreated by item ID.
     */
    public boolean replaceContents(ItemContainer container, Map<String, Integer> desired) {
        Objects.requireNonNull(container, "container");
        Map<String, Integer> validated = validate(desired);
        List<ItemStack> stacks = toStacks(validated);

        ItemContainer staged = container.clone();
        staged.clear();
        if (!staged.canAddItemStacks(stacks, false, false)) return false;
        staged.addItemStacks(stacks, true, false, false);
        if (!read(staged).equals(validated)) return false;

        container.clear();
        container.addItemStacks(stacks, true, false, false);
        return read(container).equals(validated);
    }

    private static List<ItemStack> toStacks(Map<String, Integer> items) {
        List<ItemStack> stacks = new ArrayList<>(items.size());
        items.forEach((itemId, amount) -> stacks.add(new ItemStack(itemId, amount)));
        return List.copyOf(stacks);
    }

    private static Map<String, Integer> validate(Map<String, Integer> source) {
        Objects.requireNonNull(source, "desired");
        Map<String, Integer> validated = new TreeMap<>();
        source.forEach((itemId, amount) -> {
            if (itemId == null || itemId.isBlank()) {
                throw new IllegalArgumentException("Item IDs must not be blank.");
            }
            if (amount == null || amount <= 0) {
                throw new IllegalArgumentException("Item amounts must be positive.");
            }
            validated.merge(itemId, amount, Math::addExact);
        });
        return Map.copyOf(validated);
    }
}
