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

class KoboldBreachholdLowerRoomsTest {
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final String ATLAS = "BlockTextures/FrontierIndustries/Industrial_Atlas.png";

    @Test
    void lowerCampAndStoresHaveDistinctLandmarksAndValidAtlasCoordinates() throws IOException {
        validate("Kobold_Breachhold_Lower_Camp", "Frontier_Kobold_Breachhold_Lower_Camp",
                Set.of("Camp_Floor_West", "Camp_Back_Wall", "Cookfire_Stone_Ring",
                        "Kobold_Barricade", "Lookout_Platform", "Hanging_Cage_Frame"), 19);
        validate("Kobold_Breachhold_Lower_Stores", "Frontier_Kobold_Breachhold_Lower_Stores",
                Set.of("Stores_Floor", "Stores_Entry_Lintel", "Rack_Frame_A",
                        "Crate_Stack_Lower", "Barrel_Group", "Collapsed_Rubble"), 22);
    }

    private static void validate(String file, String definition, Set<String> landmarks, int expectedNodes)
            throws IOException {
        Path modelPath = RESOURCES.resolve("Common/Blocks/FrontierIndustries/Ruins/" + file + ".blockymodel");
        Path definitionPath = RESOURCES.resolve("Server/Models/" + definition + ".json");
        JsonObject model = read(modelPath);
        JsonObject server = read(definitionPath);
        assertEquals("prop", model.get("format").getAsString());
        assertEquals("Blocks/FrontierIndustries/Ruins/" + file + ".blockymodel",
                server.get("Model").getAsString());
        assertEquals(ATLAS, server.get("Texture").getAsString());
        assertTrue(Files.isRegularFile(RESOURCES.resolve("Common").resolve(ATLAS)));
        JsonObject root = model.getAsJsonArray("nodes").get(0).getAsJsonObject();
        Set<String> names = new HashSet<>();
        Set<String> ids = new HashSet<>();
        validateNode(root, ids);
        for (var child : root.getAsJsonArray("children")) names.add(child.getAsJsonObject().get("name").getAsString());
        assertTrue(names.containsAll(landmarks));
        assertEquals(expectedNodes, ids.size());
    }

    private static void validateNode(JsonObject node, Set<String> ids) {
        assertTrue(ids.add(node.get("id").getAsString()), "Duplicate node id");
        if (node.has("shape") && node.getAsJsonObject("shape").has("settings")) {
            JsonObject shape = node.getAsJsonObject("shape");
            JsonObject size = shape.getAsJsonObject("settings").getAsJsonObject("size");
            for (String axis : Set.of("x", "y", "z")) {
                assertTrue(Double.isFinite(size.get(axis).getAsDouble()));
                assertTrue(size.get(axis).getAsDouble() > 0);
            }
            for (var face : shape.getAsJsonObject("textureLayout").entrySet()) {
                JsonObject offset = face.getValue().getAsJsonObject().getAsJsonObject("offset");
                double x = offset.get("x").getAsDouble(), y = offset.get("y").getAsDouble();
                assertTrue(x >= 0 && x <= 640 && x % 128 == 0);
                assertEquals(0.0, y);
            }
        }
        if (node.has("children")) for (var child : node.getAsJsonArray("children"))
            validateNode(child.getAsJsonObject(), ids);
    }

    private static JsonObject read(Path path) throws IOException {
        assertTrue(Files.isRegularFile(path), "Missing asset: " + path);
        try (var reader = Files.newBufferedReader(path)) { return JsonParser.parseReader(reader).getAsJsonObject(); }
    }
}
