package dev.seakergg.frontierindustries.mechanical.processing;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** Pure-Java inventory planning helpers shared by the Hytale adapter and unit tests. */
public final class MachineItemInventoryPlan {
    private MachineItemInventoryPlan() {
    }

    public static Map<String, Integer> aggregate(Iterable<Stack> stacks) {
        Objects.requireNonNull(stacks, "stacks");
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Stack stack : stacks) {
            if (stack == null || stack.quantity() <= 0) continue;
            counts.merge(stack.itemId(), stack.quantity(), Math::addExact);
        }
        return Map.copyOf(counts);
    }

    public static List<Stack> toStacks(Map<String, Integer> source) {
        Map<String, Integer> validated = new TreeMap<>(validate(source));
        List<Stack> stacks = new ArrayList<>(validated.size());
        validated.forEach((itemId, quantity) -> stacks.add(new Stack(itemId, quantity)));
        return List.copyOf(stacks);
    }

    public static Map<String, Integer> validate(Map<String, Integer> source) {
        Objects.requireNonNull(source, "inventory");
        Map<String, Integer> validated = new TreeMap<>();
        source.forEach((itemId, quantity) -> {
            if (itemId == null || itemId.isBlank()) {
                throw new IllegalArgumentException("Item IDs must not be blank.");
            }
            if (quantity == null || quantity <= 0) {
                throw new IllegalArgumentException("Item quantities must be positive.");
            }
            validated.merge(itemId, quantity, Math::addExact);
        });
        return Map.copyOf(validated);
    }

    public static boolean fits(Map<String, Integer> inventory, int slots, int maxStackSize) {
        if (slots <= 0 || maxStackSize <= 0) return false;
        Map<String, Integer> validated = validate(inventory);
        long requiredSlots = validated.values().stream()
                .mapToLong(quantity -> (quantity + (long) maxStackSize - 1L) / maxStackSize)
                .sum();
        return requiredSlots <= slots;
    }

    public record Stack(String itemId, int quantity) {
        public Stack {
            if (itemId == null || itemId.isBlank()) {
                throw new IllegalArgumentException("Item IDs must not be blank.");
            }
            if (quantity <= 0) {
                throw new IllegalArgumentException("Stack quantity must be positive.");
            }
        }
    }
}
