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

class KoboldBreachholdModelTest {
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Path MODEL = RESOURCES.resolve(
            "Common/Blocks/FrontierIndustries/Ruins/Kobold_Breachhold.blockymodel");
    private static final Path DEFINITION = RESOURCES.resolve(
            "Server/Models/Frontier_Kobold_Breachhold.json");

    @Test
    void breachholdHasDistinctDungeonLandmarksAndTraversalPieces() throws IOException {
        JsonObject model = read(MODEL);
        assertEquals("prop", model.get("format").getAsString());
        JsonObject root = model.getAsJsonArray("nodes").get(0).getAsJsonObject();
        assertEquals("BreachholdRoot", root.get("name").getAsString());
        Set<String> names = new HashSet<>();
        for (var item : root.getAsJsonArray("children")) {
            JsonObject node = item.getAsJsonObject();
            names.add(node.get("name").getAsString());
            assertEquals("box", node.getAsJsonObject("shape").get("type").getAsString());
        }
        assertTrue(names.containsAll(Set.of(
                "Tunnel_Floor_Main", "Tunnel_Wall_West", "Tunnel_Wall_East",
                "Brace_Crossbeam_A", "Watch_Platform_Deck", "Mine_Cart_Body",
                "Supply_Rack_Frame", "Relic_Cradle_Base", "Warning_Totem_Post",
                "Collapsed_Rubble_A")));
        assertTrue(names.size() >= 25, "Breachhold needs a detailed modular environment kit");
    }

    @Test
    void breachholdModelUsesExistingIndustrialAtlas() throws IOException {
        JsonObject definition = read(DEFINITION);
        assertEquals("Blocks/FrontierIndustries/Ruins/Kobold_Breachhold.blockymodel",
                definition.get("Model").getAsString());
        assertEquals("BlockTextures/FrontierIndustries/Industrial_Atlas.png",
                definition.get("Texture").getAsString());
        assertTrue(Files.isRegularFile(RESOURCES.resolve("Common").resolve(
                definition.get("Texture").getAsString())));
    }

    @Test
    void breachholdGeometryHasUniqueIdsPositiveDimensionsAndValidAtlasOffsets() throws IOException {
        JsonObject model = read(MODEL);
        Set<String> ids = new HashSet<>();
        for (var item : model.getAsJsonArray("nodes")) {
            validate(item.getAsJsonObject(), ids);
        }
        assertEquals(1, model.getAsJsonArray("nodes").size());
        assertTrue(ids.size() >= 26);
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
                assertTrue(y >= 0 && y <= 384 && y % 128 == 0);
            }
        }
        if (node.has("children")) {
            for (var child : node.getAsJsonArray("children")) {
                validate(child.getAsJsonObject(), ids);
            }
        }
    }

    private static JsonObject read(Path path) throws IOException {
        assertTrue(Files.isRegularFile(path), "Missing Breachhold asset: " + path);
        try (var reader = Files.newBufferedReader(path)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
}
