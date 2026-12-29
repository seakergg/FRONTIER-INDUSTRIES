package dev.seakergg.frontierindustries.mechanical.processing;

import com.hypixel.hytale.server.core.asset.type.item.config.Item;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Initial production chain plus runtime validation against Hytale's loaded item registry. */
public final class MachineRecipeCatalog {
    private static volatile Set<String> availableRecipeIds = Set.of();
    private static volatile boolean assetsValidated;

    private MachineRecipeCatalog() {
    }

    public static final List<MachineProcessingEngine.Recipe> RECIPES = List.of(
            new MachineProcessingEngine.Recipe(
                    "frontier:crushed_copper_ore", "crushing_wheels",
                    Map.of("frontier:copper_ore", 1),
                    Map.of("frontier:crushed_copper_ore", 2),
                    4.0, 8.0, 12.0),
            new MachineProcessingEngine.Recipe(
                    "frontier:ground_wheat", "millstone",
                    Map.of("hytale:wheat", 2),
                    Map.of("frontier:flour", 1),
                    3.0, 6.0, 8.0),
            new MachineProcessingEngine.Recipe(
                    "frontier:pressed_iron_plate", "mechanical_presser",
                    Map.of("hytale:iron_ingot", 2),
                    Map.of("frontier:iron_plate", 1),
                    5.0, 4.0, 30.0),
            new MachineProcessingEngine.Recipe(
                    "frontier:mixed_mortar", "mixer",
                    Map.of("frontier:limestone_powder", 2, "hytale:water_bucket", 1),
                    Map.of("frontier:mortar", 2),
                    6.0, 8.0, 10.0)
    );

    public static List<MachineProcessingEngine.Recipe> forMachine(String machineId) {
        return RECIPES.stream().filter(recipe -> recipe.machineId().equals(machineId)).toList();
    }

    public static MachineProcessingEngine.Recipe byId(String id) {
        return RECIPES.stream().filter(recipe -> recipe.id().equals(id))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Unknown recipe: " + id));
    }

    /**
     * Resolve every recipe input/output against the live Hytale item registry.
     * Missing IDs disable only the affected recipes instead of allowing invalid ItemStacks.
     */
    public static synchronized ValidationReport validateAssets() {
        Set<String> available = new HashSet<>();
        Set<String> missing = new TreeSet<>();
        var itemMap = Item.getAssetMap();

        for (MachineProcessingEngine.Recipe recipe : RECIPES) {
            Set<String> itemIds = new HashSet<>(recipe.inputs().keySet());
            itemIds.addAll(recipe.outputs().keySet());
            boolean valid = true;
            for (String itemId : itemIds) {
                if (itemMap.getAsset(itemId) == null) {
                    missing.add(itemId);
                    valid = false;
                }
            }
            if (valid) available.add(recipe.id());
        }

        availableRecipeIds = Set.copyOf(available);
        assetsValidated = true;
        return new ValidationReport(availableRecipeIds, Set.copyOf(missing));
    }

    public static boolean isAvailable(MachineProcessingEngine.Recipe recipe) {
        return assetsValidated && recipe != null && availableRecipeIds.contains(recipe.id());
    }

    public record ValidationReport(Set<String> availableRecipeIds, Set<String> missingItemIds) {
        public ValidationReport {
            availableRecipeIds = Set.copyOf(availableRecipeIds);
            missingItemIds = Set.copyOf(missingItemIds);
        }

        public boolean allRecipesAvailable() {
            return missingItemIds.isEmpty() && availableRecipeIds.size() == RECIPES.size();
        }
    }
}
