package dev.seakergg.frontierindustries.mechanical;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CrystalContainerRecipeAssetTest {
    private static final Path RECIPES = Path.of("src/main/resources/Server/Item/Recipes");
    private static final Map<String, String> CRYSTALS = Map.of(
            "Blue", "Rock_Crystal_Blue_Block",
            "Cyan", "Rock_Crystal_Cyan_Block",
            "Green", "Rock_Crystal_Green_Block",
            "Pink", "Rock_Crystal_Pink_Block",
            "Purple", "Rock_Crystal_Purple_Block",
            "Red", "Rock_Crystal_Red_Block",
            "White", "Rock_Crystal_White_Block",
            "Yellow", "Rock_Crystal_Yellow_Block"
    );

    @Test
    void everyVanillaCrystalCraftsItsMatchingContainerVariant() throws IOException {
        assertEquals(8, CRYSTALS.size());
        for (var entry : CRYSTALS.entrySet()) {
            String color = entry.getKey();
            String itemId = color.equals("Blue") ? "Frontier_Crystal_Container"
                    : "Frontier_Crystal_Container_" + color;
            String recipeFile = color.equals("Blue") ? "Frontier_Crystal_Container.json"
                    : "Frontier_Crystal_Container_" + color + ".json";
            JsonObject recipe = read(recipeFile);
            JsonArray inputs = recipe.getAsJsonArray("Input");
            assertEquals(4, inputs.size(), color);
            assertIngredient(inputs, "ItemId", "Furniture_Crude_Chest_Small", 1);
            assertIngredient(inputs, "ResourceTypeId", "Rock", 10);
            assertIngredient(inputs, "ItemId", "Ingredient_Fibre", 10);
            assertIngredient(inputs, "ItemId", entry.getValue(), 2);
            assertTrue(inputs.asList().stream().noneMatch(input -> input.getAsJsonObject().has("ItemTag")),
                    color + " recipe must consume the exact crystal variant");
            JsonObject output = recipe.getAsJsonObject("PrimaryOutput");
            assertEquals(itemId, output.get("ItemId").getAsString(), color);
            assertEquals(1, output.get("Quantity").getAsInt(), color);
        }
    }

    @Test
    void allColourRecipesUseTheFrontierWorkbench() throws IOException {
        for (String color : CRYSTALS.keySet()) {
            String recipeFile = color.equals("Blue") ? "Frontier_Crystal_Container.json"
                    : "Frontier_Crystal_Container_" + color + ".json";
            JsonObject recipe = read(recipeFile);
            JsonObject requirement = recipe.getAsJsonArray("BenchRequirement").get(0).getAsJsonObject();
            assertEquals("Crafting", requirement.get("Type").getAsString());
            assertEquals("Frontier_Workbench", requirement.get("Id").getAsString());
            assertEquals("Frontier", requirement.getAsJsonArray("Categories").get(0).getAsString());
            assertEquals(0, requirement.get("RequiredTierLevel").getAsInt());
            assertEquals(4.0, recipe.get("TimeSeconds").getAsDouble(), 0.0001);
        }
    }

    private static void assertIngredient(JsonArray inputs, String key, String value, int quantity) {
        long matches = inputs.asList().stream()
                .map(element -> element.getAsJsonObject())
                .filter(input -> input.has(key) && value.equals(input.get(key).getAsString())
                        && input.get("Quantity").getAsInt() == quantity)
                .count();
        assertEquals(1, matches, "Expected exactly one ingredient " + key + "=" + value);
    }

    private static JsonObject read(String file) throws IOException {
        Path path = RECIPES.resolve(file);
        assertTrue(Files.isRegularFile(path), "Missing recipe asset: " + path);
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }
}