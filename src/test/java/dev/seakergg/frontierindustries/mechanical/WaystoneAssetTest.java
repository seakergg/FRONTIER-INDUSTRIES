package dev.seakergg.frontierindustries.mechanical;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class WaystoneAssetTest {
    private static final Path ITEMS = Path.of("src/main/resources/Server/Item/Items");

    @Test
    void waystoneHasTheRequestedFrontierWorkbenchRecipe() throws IOException {
        JsonObject item = read(ITEMS.resolve("Frontier_Waystone.json"));
        JsonObject block = item.getAsJsonObject("BlockType");
        assertEquals("Blocks/FrontierIndustries/Waystone.blockymodel",
                block.get("CustomModel").getAsString());

        JsonObject recipe = item.getAsJsonObject("Recipe");
        assertEquals(12.0, recipe.get("TimeSeconds").getAsDouble());
        assertEquals(1, recipe.get("OutputQuantity").getAsInt());
        JsonObject inputs = new JsonObject();
        recipe.getAsJsonArray("Input").forEach(element -> {
            JsonObject input = element.getAsJsonObject();
            String key = input.has("ResourceTypeId")
                    ? input.get("ResourceTypeId").getAsString()
                    : input.get("ItemId").getAsString();
            inputs.addProperty(key, input.get("Quantity").getAsInt());
        });
        assertEquals(20, inputs.get("Rock").getAsInt());
        assertEquals(5, inputs.get("Frontier_Void_Essence").getAsInt());
        assertEquals(1, inputs.get("Ingredient_Bar_Iron").getAsInt());

        JsonObject requirement = recipe.getAsJsonArray("BenchRequirement")
                .get(0).getAsJsonObject();
        assertEquals("Frontier_Workbench", requirement.get("Id").getAsString());
        assertEquals("Frontier", requirement.getAsJsonArray("Categories").get(0).getAsString());
        assertTrue(Files.isRegularFile(ITEMS.resolve("Frontier_Void_Essence.json")));
    }

    private static JsonObject read(Path path) throws IOException {
        assertTrue(Files.isRegularFile(path), "Missing asset: " + path);
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }
}