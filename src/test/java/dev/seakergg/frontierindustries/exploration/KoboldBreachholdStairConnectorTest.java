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

class KoboldBreachholdStairConnectorTest {
    private static final Path RESOURCES = Path.of("src/main/resources");

    @Test
    void connectorHasNineReadableTreadsAndTwoLandings() throws IOException {
        Path modelPath = RESOURCES.resolve(
                "Common/Blocks/FrontierIndustries/Ruins/Kobold_Breachhold_Stair_Connector.blockymodel");
        Path definitionPath = RESOURCES.resolve(
                "Server/Models/Frontier_Kobold_Breachhold_Stair_Connector.json");
        JsonObject model = read(modelPath), definition = read(definitionPath);
        assertEquals("prop", model.get("format").getAsString());
        assertEquals("Blocks/FrontierIndustries/Ruins/Kobold_Breachhold_Stair_Connector.blockymodel",
                definition.get("Model").getAsString());
        assertEquals("BlockTextures/FrontierIndustries/Industrial_Atlas.png",
                definition.get("Texture").getAsString());
        assertTrue(Files.isRegularFile(RESOURCES.resolve("Common")
                .resolve(definition.get("Texture").getAsString())));

        JsonObject root = model.getAsJsonArray("nodes").get(0).getAsJsonObject();
        Set<String> names = new HashSet<>(), ids = new HashSet<>();
        validate(root, ids);
        for (var child : root.getAsJsonArray("children"))
            names.add(child.getAsJsonObject().get("name").getAsString());
        for (int i = 1; i <= 9; i++)
            assertTrue(names.contains("Stair_Tread_" + String.format("%02d", i)));
        assertTrue(names.containsAll(Set.of("Stair_Stringer_West", "Stair_Stringer_East",
                "Lower_Approach_Landing", "Upper_Approach_Landing",
                "Upper_Landing_Retaining_Beam", "West_Guard_Post", "East_Guard_Post")));
        assertEquals(16, ids.size(), "Root plus 15 connector pieces expected");
    }

    private static void validate(JsonObject node, Set<String> ids) {
        assertTrue(ids.add(node.get("id").getAsString()), "Duplicate node id");
        if (node.has("shape") && node.getAsJsonObject("shape").has("settings")) {
            JsonObject shape = node.getAsJsonObject("shape");
            JsonObject size = shape.getAsJsonObject("settings").getAsJsonObject("size");
            for (String axis : Set.of("x", "y", "z"))
                assertTrue(Double.isFinite(size.get(axis).getAsDouble())
                        && size.get(axis).getAsDouble() > 0);
            for (var face : shape.getAsJsonObject("textureLayout").entrySet()) {
                JsonObject offset = face.getValue().getAsJsonObject().getAsJsonObject("offset");
                double x = offset.get("x").getAsDouble(), y = offset.get("y").getAsDouble();
                assertTrue(x >= 0 && x <= 640 && x % 128 == 0);
                assertEquals(0.0, y);
            }
        }
        if (node.has("children")) for (var child : node.getAsJsonArray("children"))
            validate(child.getAsJsonObject(), ids);
    }

    private static JsonObject read(Path path) throws IOException {
        assertTrue(Files.isRegularFile(path), "Missing asset: " + path);
        try (var reader = Files.newBufferedReader(path)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
}
