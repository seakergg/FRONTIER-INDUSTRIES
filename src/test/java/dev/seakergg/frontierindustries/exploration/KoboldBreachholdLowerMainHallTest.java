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

class KoboldBreachholdLowerMainHallTest {
    private static final Path RESOURCES = Path.of("src/main/resources");

    @Test
    void lowerMainHallHasDistinctCombatAndRitualLandmarks() throws IOException {
        Path modelPath = RESOURCES.resolve(
                "Common/Blocks/FrontierIndustries/Ruins/Kobold_Breachhold_Lower_MainHall.blockymodel");
        Path definitionPath = RESOURCES.resolve(
                "Server/Models/Frontier_Kobold_Breachhold_Lower_MainHall.json");
        JsonObject model = read(modelPath);
        JsonObject definition = read(definitionPath);
        assertEquals("prop", model.get("format").getAsString());
        assertEquals("Blocks/FrontierIndustries/Ruins/Kobold_Breachhold_Lower_MainHall.blockymodel",
                definition.get("Model").getAsString());
        assertEquals("BlockTextures/FrontierIndustries/Industrial_Atlas.png",
                definition.get("Texture").getAsString());
        assertTrue(Files.isRegularFile(RESOURCES.resolve("Common")
                .resolve(definition.get("Texture").getAsString())));

        JsonObject root = model.getAsJsonArray("nodes").get(0).getAsJsonObject();
        Set<String> names = new HashSet<>(), ids = new HashSet<>();
        validate(root, ids, modelPath);
        for (var child : root.getAsJsonArray("children"))
            names.add(child.getAsJsonObject().get("name").getAsString());
        assertTrue(names.containsAll(Set.of("MainHall_Floor_Center", "Central_Dais_Base",
                "Ritual_Altar", "Guard_Barricade_West", "Pillar_North_West",
                "Torch_Bracket_East", "Relic_Chest_Plinth", "Collapsed_Roof_Rubble")));
        assertEquals(27, ids.size(), "Root plus 26 distinct geometry pieces expected");
    }

    private static void validate(JsonObject node, Set<String> ids, Path modelPath) {
        assertTrue(ids.add(node.get("id").getAsString()), modelPath + " has duplicate node IDs");
        if (node.has("shape") && node.get("shape").isJsonObject()) {
            JsonObject shape = node.getAsJsonObject("shape");
            if ("box".equals(shape.has("type") ? shape.get("type").getAsString() : "")) {
                JsonObject size = shape.getAsJsonObject("settings").getAsJsonObject("size");
                for (String axis : Set.of("x", "y", "z"))
                    assertTrue(size.get(axis).getAsDouble() > 0, modelPath + " has invalid " + axis);
                for (var face : shape.getAsJsonObject("textureLayout").entrySet()) {
                    JsonObject offset = face.getValue().getAsJsonObject().getAsJsonObject("offset");
                    double x = offset.get("x").getAsDouble(), y = offset.get("y").getAsDouble();
                    assertTrue(x >= 0 && x <= 640 && x % 128 == 0);
                    assertEquals(0.0, y);
                }
            }
        }
        if (node.has("children")) for (var child : node.getAsJsonArray("children"))
            validate(child.getAsJsonObject(), ids, modelPath);
    }

    private static JsonObject read(Path path) throws IOException {
        assertTrue(Files.isRegularFile(path), "Missing asset: " + path);
        try (var reader = Files.newBufferedReader(path)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
}
