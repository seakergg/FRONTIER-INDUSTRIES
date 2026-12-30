package dev.seakergg.frontierindustries.mechanical.processing;

import com.hypixel.hytale.server.core.asset.type.item.config.Item;

import java.util.HashMap;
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
                    "frontier:crushed_rezonant", "crushing_wheels",
                    Map.of("Frontier_Rezonant_Raw", 1),
                    Map.of("Frontier_Rezonant_Powder", 2),
                    5.0, 10.0, 14.0),
            new MachineProcessingEngine.Recipe(
                    "frontier:crushed_rezonant_millstone", "millstone",
                    Map.of("Frontier_Rezonant_Raw", 2),
                    Map.of("Frontier_Rezonant_Powder", 3),
                    7.0, 8.0, 10.0),
            new MachineProcessingEngine.Recipe(
                    "frontier:crushed_copper_ore", "crushing_wheels",
                    Map.of("Ore_Copper", 1),
                    Map.of("Frontier_Crushed_Copper_Ore", 2),
                    4.0, 8.0, 12.0),
            new MachineProcessingEngine.Recipe(
                    "frontier:ground_limestone", "crushing_wheels",
                    Map.of("Rubble_Lime", 1),
                    Map.of("Frontier_Limestone_Powder", 2),
                    3.0, 8.0, 10.0),
            new MachineProcessingEngine.Recipe(
                    "frontier:ground_wheat", "millstone",
                    Map.of("Plant_Crop_Wheat_Item", 10),
                    Map.of("Ingredient_Flour", 1),
                    3.0, 6.0, 8.0),
            new MachineProcessingEngine.Recipe(
                    "frontier:pressed_iron_plate", "mechanical_presser",
                    Map.of("Ingredient_Bar_Iron", 2),
                    Map.of("Frontier_Iron_Plate", 1),
                    5.0, 4.0, 30.0),
            new MachineProcessingEngine.Recipe(
                    "frontier:cut_iron_strips", "saw",
                    Map.of("Frontier_Iron_Plate", 1),
                    Map.of("Frontier_Metal_Strip", 2),
                    4.0, 8.0, 8.0),
            new MachineProcessingEngine.Recipe(
                    "frontier:drilled_gear_blank", "drill",
                    Map.of("Frontier_Metal_Strip", 2),
                    Map.of("Frontier_Gear_Blank", 1),
                    5.0, 8.0, 10.0),
            new MachineProcessingEngine.Recipe(
                    "frontier:assembled_gear", "crafting_grid",
                    Map.of("Frontier_Gear_Blank", 1, "Frontier_Iron_Plate", 1),
                    Map.of("Frontier_Gear", 1),
                    6.0, 10.0, 20.0),
            new MachineProcessingEngine.Recipe(
                    "frontier:mixed_mortar", "mixer",
                    Map.of("Frontier_Limestone_Powder", 2),
                    Map.of("Frontier_Mortar", 2),
                    6.0, 8.0, 10.0, "Fluid_Water", 1.0)
    );

    private static final Map<String, List<MachineProcessingEngine.Recipe>> RECIPES_BY_MACHINE;
    private static final Map<String, MachineProcessingEngine.Recipe> RECIPES_BY_ID;

    static {
        Map<String, List<MachineProcessingEngine.Recipe>> byMachine = new HashMap<>();
        Map<String, MachineProcessingEngine.Recipe> byId = new HashMap<>();
        for (MachineProcessingEngine.Recipe recipe : RECIPES) {
            byMachine.computeIfAbsent(recipe.machineId(), ignored -> new java.util.ArrayList<>()).add(recipe);
            byId.put(recipe.id(), recipe);
        }
        byMachine.replaceAll((machineId, recipes) -> List.copyOf(recipes));
        RECIPES_BY_MACHINE = Map.copyOf(byMachine);
        RECIPES_BY_ID = Map.copyOf(byId);
    }

    /** Returns a precomputed immutable list; this method allocates nothing on the machine tick path. */
    public static List<MachineProcessingEngine.Recipe> forMachine(String machineId) {
        return machineId == null ? List.of() : RECIPES_BY_MACHINE.getOrDefault(machineId, List.of());
    }

    /** Returns a precomputed recipe without scanning or allocating a stream. */
    public static MachineProcessingEngine.Recipe byId(String id) {
        MachineProcessingEngine.Recipe recipe = id == null ? null : RECIPES_BY_ID.get(id);
        if (recipe == null) {
            throw new IllegalArgumentException("Unknown recipe: " + id);
        }
        return recipe;
    }

    /** Resolve recipe item IDs against the loaded Hytale registry; unresolved recipes stay disabled. */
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
