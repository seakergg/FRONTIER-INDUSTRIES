package dev.seakergg.frontierindustries.mechanical;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WorkbenchCraftingAssetTest {
    private static final Path ITEMS = Path.of("src/main/resources/Server/Item/Items");
    private static final Path ROOT_INTERACTIONS =
            Path.of("src/main/resources/Server/Item/RootInteractions");

    @Test
    void pluginManifestMatchesTheCurrentPreReleaseTarget() throws IOException {
        JsonObject manifest = read(Path.of("src/main/resources/manifest.json"));
        assertEquals("0.9.0", manifest.get("Version").getAsString());
        assertEquals(">=0.9.0-pre <0.10.0", manifest.get("ServerVersion").getAsString());
        assertEquals("SeakR", manifest.get("Group").getAsString());
    }

    @Test
    void frontierWorkbenchIsAConfiguredNativeCraftingBench() throws IOException {
        JsonObject item = read(ITEMS.resolve("Frontier_Workbench.json"));
        JsonObject recipe = item.getAsJsonObject("Recipe");
        JsonObject block = item.getAsJsonObject("BlockType");
        JsonObject bench = block.getAsJsonObject("Bench");

        assertEquals("Crafting", bench.get("Type").getAsString());
        assertEquals("Frontier_Workbench", bench.get("Id").getAsString());
        assertEquals("Frontier", bench.getAsJsonArray("Categories")
                .get(0).getAsJsonObject().get("Id").getAsString());

        JsonObject requirement = recipe.getAsJsonArray("BenchRequirement")
                .get(0).getAsJsonObject();
        assertEquals("Fieldcraft", requirement.get("Id").getAsString());
        assertEquals("Crafting", requirement.get("Type").getAsString());
        assertEquals("Wood_Trunk", recipe.getAsJsonArray("Input")
                .get(0).getAsJsonObject().get("ResourceTypeId").getAsString());
        assertEquals("Rock", recipe.getAsJsonArray("Input")
                .get(1).getAsJsonObject().get("ResourceTypeId").getAsString());

        JsonObject interactions = block.getAsJsonObject("Interactions");
        assertEquals("Frontier_OpenWorkbench", interactions.get("Primary").getAsString());
        JsonObject root = read(ROOT_INTERACTIONS.resolve("Frontier_OpenWorkbench.json"));
        JsonArray steps = root.getAsJsonArray("Interactions");
        assertEquals(1, steps.size());
        assertEquals("OpenBenchPage", steps.get(0).getAsJsonObject().get("Type").getAsString());
        assertEquals("SimpleCrafting", steps.get(0).getAsJsonObject().get("Page").getAsString());
    }

    @Test
    void starterMechanicalPartsHaveRecipesBoundToTheFrontierWorkbench() throws IOException {
        for (String itemId : List.of(
                "Machine_Shaft_X",
                "Machine_Shaft_Coupling",
                "Machine_Gear_Housing",
                "Machine_Hand_Crank",
                "Machine_Shaft_Y",
                "Machine_Shaft_Z",
                "Machine_Millstone",
                "Machine_Mechanical_Presser",
                "Machine_Conveyor_Belt",
                "Machine_Crushing_Wheels",
                "Machine_Saw",
                "Machine_Drill",
                "Machine_Mixer",
                "Machine_Basin",
                "Machine_Waterwheel",
                "Machine_Windmill_Shaft",
                "Machine_Encased_Fan",
                "Machine_Deployer_Arm",
                "Machine_Robot_Arm",
                "Machine_Fluid_Pipe",
                "Machine_Pump",
                "Machine_Tank",
                "Machine_Spout",
                "Machine_Funnel",
                "Machine_Tunnel",
                "Machine_Crafting_Grid",
                "Machine_Steam_Boiler",
                "Machine_Steam_Engine",
                "Machine_Chunk_Loader")) {
            JsonObject item = read(ITEMS.resolve(itemId + ".json"));
            JsonObject recipe = item.getAsJsonObject("Recipe");
            assertNotNull(recipe, itemId + " must expose a native crafting recipe");
            assertTrue(recipe.get("TimeSeconds").getAsDouble() > 0.0, itemId);
            assertTrue(recipe.getAsJsonArray("Input").size() >= 2, itemId);
            assertEquals(1, recipe.get("OutputQuantity").getAsInt(), itemId);
            assertEquals(1, recipe.getAsJsonArray("BenchRequirement").size(), itemId);

            for (var inputElement : recipe.getAsJsonArray("Input")) {
                JsonObject input = inputElement.getAsJsonObject();
                assertTrue(input.get("Quantity").getAsInt() > 0, itemId);
                assertTrue(input.has("ItemId") || input.has("ResourceTypeId"), itemId);
            }

            JsonObject requirement = recipe.getAsJsonArray("BenchRequirement")
                    .get(0).getAsJsonObject();
            assertEquals("Crafting", requirement.get("Type").getAsString(), itemId);
            assertEquals("Frontier_Workbench", requirement.get("Id").getAsString(), itemId);
            assertEquals("Frontier",
                    requirement.getAsJsonArray("Categories").get(0).getAsString(), itemId);

            for (var inputElement : recipe.getAsJsonArray("Input")) {
                JsonObject input = inputElement.getAsJsonObject();
                if (input.has("ItemId")) {
                    String inputId = input.get("ItemId").getAsString();
                    if (inputId.startsWith("Frontier_") || inputId.startsWith("Machine_")) {
                        assertTrue(Files.isRegularFile(ITEMS.resolve(inputId + ".json")),
                                itemId + " references missing mod item " + inputId);
                    }
                }
            }
        }
    }


    @Test
    void frontierWorkbenchHasARealTierTwoUpgradeForEnchanting() throws IOException {
        JsonObject item = read(ITEMS.resolve("Frontier_Workbench.json"));
        JsonObject bench = item.getAsJsonObject("BlockType").getAsJsonObject("Bench");
        JsonArray tiers = bench.getAsJsonArray("TierLevels");
        assertNotNull(tiers, "Frontier Workbench must define its upgrade tiers");
        assertEquals(1, tiers.size(), "One upgrade entry advances the base bench to Tier 2");

        JsonObject tierTwo = tiers.get(0).getAsJsonObject();
        assertTrue(tierTwo.get("CraftingTimeReductionModifier").getAsDouble() > 0.0);
        JsonObject upgrade = tierTwo.getAsJsonObject("UpgradeRequirement");
        assertTrue(upgrade.get("TimeSeconds").getAsDouble() > 0.0);
        JsonArray materials = upgrade.getAsJsonArray("Material");
        assertTrue(materials.size() >= 3);
        assertTrue(materials.toString().contains("Ingredient_Void_Essence"),
                "Tier 2 upgrade must reuse vanilla Void Essence");

        boolean enchantingCategory = false;
        for (var category : bench.getAsJsonArray("Categories")) {
            if ("Frontier_Enchanting".equals(
                    category.getAsJsonObject().get("Id").getAsString())) {
                enchantingCategory = true;
                break;
            }
        }
        assertTrue(enchantingCategory, "Tier 2 workbench must expose the Essence Enchanting tab");

        for (String itemId : List.of(
                "Frontier_Enchanting_Focus",
                "Frontier_Enchanting_Inscription",
                "Frontier_Enchanting_Seal")) {
            JsonObject recipe = read(ITEMS.resolve(itemId + ".json")).getAsJsonObject("Recipe");
            assertEquals("Frontier_Workbench",
                    recipe.getAsJsonArray("BenchRequirement").get(0)
                            .getAsJsonObject().get("Id").getAsString(), itemId);
            assertEquals(2, recipe.getAsJsonArray("BenchRequirement").get(0)
                    .getAsJsonObject().get("RequiredTierLevel").getAsInt(), itemId);
            assertEquals("Frontier_Enchanting",
                    recipe.getAsJsonArray("BenchRequirement").get(0)
                            .getAsJsonObject().getAsJsonArray("Categories").get(0).getAsString(),
                    itemId);
        }
    }

    @Test
    void starterPowerSourcesDoNotRequireTheirOwnOutputToBeCrafted() throws IOException {
        for (String itemId : List.of("Machine_Hand_Crank", "Machine_Waterwheel")) {
            JsonObject recipe = read(ITEMS.resolve(itemId + ".json")).getAsJsonObject("Recipe");
            assertNotNull(recipe, itemId);
            for (var inputElement : recipe.getAsJsonArray("Input")) {
                JsonObject input = inputElement.getAsJsonObject();
                if (input.has("ItemId")) {
                    String inputId = input.get("ItemId").getAsString();
                    assertFalse(inputId.startsWith("Machine_"), itemId
                            + " must not require another machine to craft its starter power source");
                    assertFalse(inputId.startsWith("Frontier_"), itemId
                            + " must not require a processed Frontier component to craft its starter power source");
                }
            }
        }
    }

    private static JsonObject read(Path path) throws IOException {
        assertTrue(Files.isRegularFile(path), "Missing asset: " + path);
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }
}
