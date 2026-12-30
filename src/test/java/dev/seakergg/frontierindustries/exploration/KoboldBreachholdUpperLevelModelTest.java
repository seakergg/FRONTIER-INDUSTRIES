package dev.seakergg.frontierindustries.exploration;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class KoboldBreachholdUpperLevelModelTest {
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Path MODEL = RESOURCES.resolve(
            "Common/Blocks/FrontierIndustries/Ruins/Kobold_Breachhold_UpperLevel.blockymodel");
    private static final Path DEFINITION = RESOURCES.resolve(
            "Server/Models/Frontier_Kobold_Breachhold_UpperLevel.json");

    @Test
    void upperLevelContainsDistinctDungeonRoomsAndTraversalFeatures() throws IOException {
        JsonObject model = read(MODEL);
        assertEquals("prop", model.get("format").getAsString());
        JsonObject root = model.getAsJsonArray("nodes").get(0).getAsJsonObject();
        assertEquals("BreachholdUpperLevelRoot", root.get("name").getAsString());
        Set<String> names = new HashSet<>();
        for (var item : root.getAsJsonArray("children")) {
            JsonObject node = item.getAsJsonObject();
            names.add(node.get("name").getAsString());
            assertEquals("box", node.getAsJsonObject("shape").get("type").getAsString());
        }
        assertTrue(names.containsAll(Set.of(
                "Upper_Floor_West", "Ritual_Chamber_Platform", "Ritual_Altar_Base",
                "Cell_Block_West", "Cell_Door_Lintel", "Cell_Bars_A",
                "Guard_Post_West", "Ladder_Side_A", "Storage_Chest_Platform",
                "Collapsed_Balcony")));
        assertTrue(names.size() >= 30);
    }

    @Test
    void upperLevelUsesExistingIndustrialAtlasAndValidGeometry() throws IOException {
        JsonObject definition = read(DEFINITION);
        assertEquals("Blocks/FrontierIndustries/Ruins/Kobold_Breachhold_UpperLevel.blockymodel",
                definition.get("Model").getAsString());
        assertEquals("BlockTextures/FrontierIndustries/Industrial_Atlas.png",
                definition.get("Texture").getAsString());
        assertTrue(Files.isRegularFile(RESOURCES.resolve("Common").resolve(
                definition.get("Texture").getAsString())));

        JsonObject model = read(MODEL);
        Set<String> ids = new HashSet<>();
        for (var node : model.getAsJsonArray("nodes")) validate(node.getAsJsonObject(), ids);
        assertEquals(35, ids.size());
    }

    private static void validate(JsonObject node, Set<String> ids) {
        assertTrue(ids.add(node.get("id").getAsString()), "Duplicate node id");
        if (node.has("shape") && node.getAsJsonObject("shape").has("settings")) {
            JsonObject size = node.getAsJsonObject("shape").getAsJsonObject("settings")
                    .getAsJsonObject("size");
            for (String axis : Set.of("x", "y", "z")) {
                assertTrue(Double.isFinite(size.get(axis).getAsDouble()));
                assertTrue(size.get(axis).getAsDouble() > 0);
            }
            JsonObject layout = node.getAsJsonObject("shape").getAsJsonObject("textureLayout");
            for (var face : layout.entrySet()) {
                JsonObject offset = face.getValue().getAsJsonObject().getAsJsonObject("offset");
                double x = offset.get("x").getAsDouble();
                double y = offset.get("y").getAsDouble();
                assertTrue(x >= 0 && x <= 640 && x % 128 == 0);
                assertEquals(0.0, y);
            }
        }
        if (node.has("children")) {
            for (var child : node.getAsJsonArray("children")) validate(child.getAsJsonObject(), ids);
        }
    }

    private static JsonObject read(Path path) throws IOException {
        assertTrue(Files.isRegularFile(path), "Missing upper level asset: " + path);
        try (var reader = Files.newBufferedReader(path)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
}
