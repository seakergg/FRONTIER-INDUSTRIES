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
    private static final Path RECIPE = Path.of(
            "src/main/resources/Server/Item/Recipes/Frontier_Crystal_Container.json");

    @Test
    void recipeUsesTheRequestedFourIngredientQuantitiesAndOutputsOneContainer() throws IOException {
        JsonObject recipe = read(RECIPE);
        JsonArray inputs = recipe.getAsJsonArray("Input");
        assertEquals(4, inputs.size());

        assertIngredient(inputs, "ItemId", "Furniture_Crude_Chest_Small", 1);
        assertIngredient(inputs, "ResourceTypeId", "Rock", 10);
        assertIngredient(inputs, "ItemId", "Ingredient_Fibre", 10);
        assertIngredient(inputs, "ItemTag", "Family=Crystal", 2);

        JsonObject output = recipe.getAsJsonObject("PrimaryOutput");
        assertEquals("Frontier_Crystal_Container", output.get("ItemId").getAsString());
        assertEquals(1, output.get("Quantity").getAsInt());
    }

    @Test
    void recipeIsAvailableAtTheFrontierWorkbench() throws IOException {
        JsonObject recipe = read(RECIPE);
        JsonArray requirements = recipe.getAsJsonArray("BenchRequirement");
        assertEquals(1, requirements.size());

        JsonObject requirement = requirements.get(0).getAsJsonObject();
        assertEquals("Crafting", requirement.get("Type").getAsString());
        assertEquals("Frontier_Workbench", requirement.get("Id").getAsString());
        assertEquals("Frontier", requirement.getAsJsonArray("Categories").get(0).getAsString());
        assertEquals(0, requirement.get("RequiredTierLevel").getAsInt());
        assertEquals(4.0, recipe.get("TimeSeconds").getAsDouble(), 0.0001);
    }

    @Test
    void recipeDoesNotRegisterDuplicateVanillaCrystalOrChestItems() throws IOException {
        JsonObject recipe = read(RECIPE);
        for (var element : recipe.getAsJsonArray("Input")) {
            JsonObject input = element.getAsJsonObject();
            if (input.has("ItemId")) {
                String id = input.get("ItemId").getAsString();
                assertFalse(id.startsWith("Frontier_Rock_Crystal"),
                        "Use the existing vanilla crystal family, not duplicate mod items");
                assertFalse(id.equals("Frontier_Chest"),
                        "Use the existing vanilla chest item");
            }
        }
        assertTrue(recipe.getAsJsonArray("Input").asList().stream()
                .anyMatch(input -> input.getAsJsonObject().has("ItemTag")
                        && "Family=Crystal".equals(input.getAsJsonObject()
                        .get("ItemTag").getAsString())));
    }

    private static void assertIngredient(JsonArray inputs, String key, String value, int quantity) {
        long matches = inputs.asList().stream()
                .map(element -> element.getAsJsonObject())
                .filter(input -> input.has(key) && value.equals(input.get(key).getAsString())
                        && input.get("Quantity").getAsInt() == quantity)
                .count();
        assertEquals(1, matches, "Expected exactly one ingredient " + key + "=" + value);
    }

    private static JsonObject read(Path path) throws IOException {
        assertTrue(Files.isRegularFile(path), "Missing recipe asset: " + path);
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }
}
