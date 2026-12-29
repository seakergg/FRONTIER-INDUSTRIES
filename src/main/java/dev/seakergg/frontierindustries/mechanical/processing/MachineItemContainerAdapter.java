package dev.seakergg.frontierindustries.mechanical.processing;

import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Bridges the deterministic recipe engine to Hytale's persistent native block inventory. */
public final class MachineItemContainerAdapter {
    public Map<String, Integer> read(ItemContainer container) {
        Objects.requireNonNull(container, "container");
        List<MachineItemInventoryPlan.Stack> stacks = new ArrayList<>();
        for (short slot = 0; slot < container.getCapacity(); slot++) {
            ItemStack stack = container.getItemStack(slot);
            if (stack == null || stack.getQuantity() <= 0) continue;
            stacks.add(new MachineItemInventoryPlan.Stack(stack.getItemId(), stack.getQuantity()));
        }
        return MachineItemInventoryPlan.aggregate(stacks);
    }

    /**
     * Replaces the native contents only after the target inventory fits in a staged clone.
     * Machine recipes do not transform item metadata, so output stacks are recreated by item ID.
     */
    public boolean replaceContents(ItemContainer container, Map<String, Integer> desired) {
        Objects.requireNonNull(container, "container");
        Map<String, Integer> validated = MachineItemInventoryPlan.validate(desired);
        List<ItemStack> stacks = MachineItemInventoryPlan.toStacks(validated).stream()
                .map(stack -> new ItemStack(stack.itemId(), stack.quantity()))
                .toList();

        ItemContainer staged = container.clone();
        staged.clear();
        if (!staged.canAddItemStacks(stacks, false, false)) return false;
        staged.addItemStacks(stacks, true, false, false);
        if (!read(staged).equals(validated)) return false;

        container.clear();
        container.addItemStacks(stacks, true, false, false);
        return read(container).equals(validated);
    }
}
