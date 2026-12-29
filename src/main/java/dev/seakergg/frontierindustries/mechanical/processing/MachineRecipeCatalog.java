package dev.seakergg.frontierindustries.mechanical.processing;

import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import dev.seakergg.frontierindustries.mechanical.fluid.FluidStorageComponent;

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
                    "frontier:mixed_mortar", "mixer",
                    Map.of("Frontier_Limestone_Powder", 2),
                    Map.of("Frontier_Mortar", 2),
                    6.0, 8.0, 10.0)
    );

    private static final Map<String, FluidRequirement> FLUID_INPUTS = Map.of(
            "frontier:mixed_mortar", new FluidRequirement("Fluid_Water", 1.0)
    );

    public static FluidRequirement fluidInputFor(MachineProcessingEngine.Recipe recipe) {
        return recipe == null ? null : FLUID_INPUTS.get(recipe.id());
    }

    public static boolean hasRequiredFluid(
            MachineProcessingEngine.Recipe recipe, FluidStorageComponent storage) {
        FluidRequirement requirement = fluidInputFor(recipe);
        return requirement == null || (storage != null
                && storage.hasFluid(requirement.fluidId(), requirement.amount()));
    }

    public record FluidRequirement(String fluidId, double amount) {
        public FluidRequirement {
            if (fluidId == null || fluidId.isBlank()
                    || !Double.isFinite(amount) || amount <= 0.0) {
                throw new IllegalArgumentException("Fluid requirements need a valid ID and positive amount.");
            }
        }
    }

    public static List<MachineProcessingEngine.Recipe> forMachine(String machineId) {
        return RECIPES.stream().filter(recipe -> recipe.machineId().equals(machineId)).toList();
    }

    public static MachineProcessingEngine.Recipe byId(String id) {
        return RECIPES.stream().filter(recipe -> recipe.id().equals(id))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Unknown recipe: " + id));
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
