package dev.seakergg.frontierindustries.mechanical.processing;

import dev.seakergg.frontierindustries.mechanical.KineticNetwork;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.ToIntFunction;

/**
 * Server-agnostic, deterministic single-machine processing engine.
 * Inventory mutations and recipe state are owned by one machine instance.
 */
public final class MachineProcessingEngine {
    public TickResult tick(MachineState machine, Recipe recipe,
                           KineticNetwork.KineticState power, double deltaSeconds) {
        return tick(machine, recipe, power, deltaSeconds, null);
    }

    public TickResult tick(MachineState machine, Recipe recipe,
                           KineticNetwork.KineticState power, double deltaSeconds,
                           FluidReservoir fluidReservoir) {
        Objects.requireNonNull(machine, "machine");
        Objects.requireNonNull(recipe, "recipe");
        if (!Double.isFinite(deltaSeconds) || deltaSeconds <= 0.0) {
            return result(machine, Status.INVALID_DELTA);
        }
        if (!machine.enabled) return result(machine, Status.DISABLED);
        if (!machine.machineId.equals(recipe.machineId())) return result(machine, Status.MACHINE_MISMATCH);
        if (!hasPower(power, recipe)) return result(machine, Status.WAITING_FOR_POWER);

        if (machine.activeRecipeId == null) {
            if (!machine.inventory.contains(recipe.inputs())) return result(machine, Status.MISSING_INPUT);
            if (!machine.inventory.canFit(recipe.outputs())) return result(machine, Status.OUTPUT_BLOCKED);
            if (recipe.fluidInputId() != null) {
                if (fluidReservoir == null
                        || !fluidReservoir.hasFluid(recipe.fluidInputId(), recipe.fluidInputAmount())) {
                    return result(machine, Status.MISSING_FLUID);
                }
                if (!fluidReservoir.consume(recipe.fluidInputId(), recipe.fluidInputAmount())) {
                    return result(machine, Status.MISSING_FLUID);
                }
            }
            machine.inventory.remove(recipe.inputs());
            machine.activeRecipeId = recipe.id();
            machine.progressSeconds = 0.0;
        } else if (!machine.activeRecipeId.equals(recipe.id())) {
            return result(machine, Status.BUSY_WITH_OTHER_RECIPE);
        }

        machine.progressSeconds = Math.min(recipe.processingSeconds(),
                machine.progressSeconds + Math.min(deltaSeconds, 1.0));
        if (machine.progressSeconds + 1.0e-9 < recipe.processingSeconds()) {
            return result(machine, Status.PROCESSING);
        }
        if (!machine.inventory.canFit(recipe.outputs())) {
            machine.progressSeconds = recipe.processingSeconds();
            return result(machine, Status.OUTPUT_BLOCKED);
        }

        machine.inventory.add(recipe.outputs());
        machine.activeRecipeId = null;
        machine.progressSeconds = 0.0;
        machine.completedBatches++;
        return result(machine, Status.COMPLETED);
    }

    private static boolean hasPower(KineticNetwork.KineticState power, Recipe recipe) {
        return power != null && power.powered() && !power.overloaded()
                && Double.isFinite(power.rpm()) && power.rpm() > 0.0
                && Double.isFinite(power.torqueNm()) && power.torqueNm() > 0.0
                && (power.direction() == -1 || power.direction() == 1)
                && power.rpm() + 1.0e-9 >= recipe.minimumRpm()
                && power.torqueNm() + 1.0e-9 >= recipe.minimumTorqueNm();
    }

    private static TickResult result(MachineState machine, Status status) {
        return new TickResult(status, machine.progressSeconds, machine.completedBatches,
                machine.activeRecipeId);
    }

    public enum Status {
        INVALID_DELTA, DISABLED, MACHINE_MISMATCH, WAITING_FOR_POWER, MISSING_INPUT, MISSING_FLUID,
        OUTPUT_BLOCKED, BUSY_WITH_OTHER_RECIPE, PROCESSING, COMPLETED
    }

    public record Recipe(String id, String machineId, Map<String, Integer> inputs,
                         Map<String, Integer> outputs, double processingSeconds,
                         double minimumRpm, double minimumTorqueNm,
                         String fluidInputId, double fluidInputAmount) {
        public Recipe(String id, String machineId, Map<String, Integer> inputs,
                      Map<String, Integer> outputs, double processingSeconds,
                      double minimumRpm, double minimumTorqueNm) {
            this(id, machineId, inputs, outputs, processingSeconds,
                    minimumRpm, minimumTorqueNm, null, 0.0);
        }

        public Recipe {
            id = requireText(id, "id");
            machineId = requireText(machineId, "machineId");
            inputs = validateItems(inputs, "inputs");
            outputs = validateItems(outputs, "outputs");
            if (inputs.isEmpty() || outputs.isEmpty()) {
                throw new IllegalArgumentException("Recipes require at least one input and output.");
            }
            if (!Double.isFinite(processingSeconds) || processingSeconds <= 0.0) {
                throw new IllegalArgumentException("processingSeconds must be finite and positive.");
            }
            if (!Double.isFinite(minimumRpm) || minimumRpm <= 0.0
                    || !Double.isFinite(minimumTorqueNm) || minimumTorqueNm <= 0.0) {
                throw new IllegalArgumentException("Recipe power requirements must be finite and positive.");
            }
            if (fluidInputId == null) {
                if (fluidInputAmount != 0.0) {
                    throw new IllegalArgumentException("Fluid amount requires a fluid input ID.");
                }
            } else {
                fluidInputId = requireText(fluidInputId, "fluidInputId");
                if (!Double.isFinite(fluidInputAmount) || fluidInputAmount <= 0.0) {
                    throw new IllegalArgumentException("Fluid input amount must be finite and positive.");
                }
            }
        }
    }

    public static final class MachineState {
        private final String machineId;
        private final Inventory inventory;
        private boolean enabled = true;
        private String activeRecipeId;
        private double progressSeconds;
        private long completedBatches;

        public MachineState(String machineId, int inventorySlots, int maxStackSize) {
            this(machineId, inventorySlots, ignored -> maxStackSize);
        }

        public MachineState(String machineId, int inventorySlots,
                            ToIntFunction<String> maxStackSizeForItem) {
            this.machineId = requireText(machineId, "machineId");
            this.inventory = new Inventory(inventorySlots, maxStackSizeForItem);
        }

        public MachineState(Snapshot snapshot, int inventorySlots, int maxStackSize) {
            this(snapshot, inventorySlots, ignored -> maxStackSize);
        }

        public MachineState(Snapshot snapshot, int inventorySlots,
                            ToIntFunction<String> maxStackSizeForItem) {
            this(snapshot.machineId(), inventorySlots, maxStackSizeForItem);
            this.inventory.load(snapshot.inventory());
            this.enabled = snapshot.enabled();
            this.activeRecipeId = snapshot.activeRecipeId();
            this.progressSeconds = snapshot.progressSeconds();
            this.completedBatches = snapshot.completedBatches();
        }

        public Snapshot snapshot() {
            return new Snapshot(machineId, inventory.snapshot(), enabled,
                    activeRecipeId, progressSeconds, completedBatches);
        }

        public boolean hasInputs(Recipe recipe) {
            return recipe != null && machineId.equals(recipe.machineId())
                    && inventory.contains(recipe.inputs());
        }

        public void removeItems(String itemId, int amount) {
            inventory.removeItems(itemId, amount);
        }

        public String machineId() { return machineId; }
        public Inventory inventory() { return inventory; }
        public boolean enabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String activeRecipeId() { return activeRecipeId; }
        public double progressSeconds() { return progressSeconds; }
        public long completedBatches() { return completedBatches; }
    }

    /** Slot-limited inventory. Item counts are aggregated, but capacity is stack-based. */
    public static final class Inventory {
        private final int slots;
        private final ToIntFunction<String> maxStackSizeForItem;
        private final Map<String, Integer> items = new LinkedHashMap<>();

        private Inventory(int slots, ToIntFunction<String> maxStackSizeForItem) {
            if (slots <= 0) {
                throw new IllegalArgumentException("Inventory slots must be positive.");
            }
            this.slots = slots;
            this.maxStackSizeForItem = Objects.requireNonNull(maxStackSizeForItem, "maxStackSizeForItem");
        }

        public synchronized void addItems(String itemId, int amount) {
            String id = requireText(itemId, "itemId");
            if (amount <= 0) throw new IllegalArgumentException("Item amount must be positive.");
            Map<String, Integer> addition = Map.of(id, amount);
            if (!canFit(addition)) throw new IllegalStateException("Inventory has insufficient free space.");
            add(addition);
        }

        public synchronized int count(String itemId) {
            return items.getOrDefault(requireText(itemId, "itemId"), 0);
        }

        public synchronized Map<String, Integer> snapshot() {
            return Map.copyOf(items);
        }

        private synchronized void load(Map<String, Integer> source) {
            Objects.requireNonNull(source, "inventory");
            Map<String, Integer> validated = validateItems(source, "inventory");
            if (!canFit(validated)) {
                throw new IllegalArgumentException("Persisted machine inventory exceeds slot capacity.");
            }
            items.clear();
            items.putAll(validated);
        }

        private synchronized boolean contains(Map<String, Integer> required) {
            return required.entrySet().stream()
                    .allMatch(entry -> items.getOrDefault(entry.getKey(), 0) >= entry.getValue());
        }

        private synchronized boolean canFit(Map<String, Integer> additions) {
            Map<String, Integer> combined = new LinkedHashMap<>(items);
            additions.forEach((id, amount) -> combined.merge(id, amount, Math::addExact));
            long requiredSlots = combined.entrySet().stream().mapToLong(entry -> {
                int stackLimit = maxStackSizeForItem.applyAsInt(entry.getKey());
                if (stackLimit <= 0) {
                    throw new IllegalStateException("Invalid max stack size for item " + entry.getKey());
                }
                return (entry.getValue() + (long) stackLimit - 1L) / stackLimit;
            }).sum();
            return requiredSlots <= slots;
        }

        public synchronized void removeItems(String itemId, int amount) {
            String id = requireText(itemId, "itemId");
            if (amount <= 0) throw new IllegalArgumentException("Item amount must be positive.");
            remove(Map.of(id, amount));
        }

        private synchronized void remove(Map<String, Integer> removals) {
            if (!contains(removals)) throw new IllegalStateException("Inventory does not contain the requested items.");
            removals.forEach((id, amount) -> {
                int remaining = items.get(id) - amount;
                if (remaining == 0) items.remove(id);
                else items.put(id, remaining);
            });
        }

        private synchronized void add(Map<String, Integer> additions) {
            if (!canFit(additions)) throw new IllegalStateException("Inventory changed before output insertion.");
            additions.forEach((id, amount) -> items.merge(id, amount, Math::addExact));
        }
    }

    public record Snapshot(String machineId, Map<String, Integer> inventory,
                           boolean enabled, String activeRecipeId,
                           double progressSeconds, long completedBatches) {
        public Snapshot {
            machineId = requireText(machineId, "machineId");
            inventory = Map.copyOf(validateItems(inventory, "inventory"));
            if (activeRecipeId != null && activeRecipeId.isBlank()) activeRecipeId = null;
            if (!Double.isFinite(progressSeconds) || progressSeconds < 0.0) {
                throw new IllegalArgumentException("progressSeconds must be finite and non-negative.");
            }
            if (completedBatches < 0) {
                throw new IllegalArgumentException("completedBatches cannot be negative.");
            }
        }
    }

    public record TickResult(Status status, double progressSeconds,
                             long completedBatches, String activeRecipeId) {
        public double progressFraction(double recipeDurationSeconds) {
            if (!Double.isFinite(recipeDurationSeconds) || recipeDurationSeconds <= 0.0) return 0.0;
            return Math.max(0.0, Math.min(1.0, progressSeconds / recipeDurationSeconds));
        }
    }

    private static Map<String, Integer> validateItems(Map<String, Integer> source, String field) {
        Objects.requireNonNull(source, field);
        Map<String, Integer> copy = new LinkedHashMap<>();
        source.forEach((id, amount) -> {
            String key = requireText(id, field + " item ID");
            if (amount == null || amount <= 0) {
                throw new IllegalArgumentException(field + " amounts must be positive.");
            }
            copy.merge(key, amount, Math::addExact);
        });
        return Map.copyOf(copy);
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field);
        String trimmed = value.trim();
        if (trimmed.isEmpty()) throw new IllegalArgumentException(field + " cannot be blank.");
        return trimmed;
    }
}
