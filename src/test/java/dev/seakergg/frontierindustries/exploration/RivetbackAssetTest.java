package dev.seakergg.frontierindustries.exploration;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class RivetbackAssetTest {
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Path MODEL = RESOURCES.resolve(
            "Common/NPC/Beast/Rivetback/Model/Rivetback.blockymodel");
    private static final Path ANIMATIONS = RESOURCES.resolve(
            "Common/NPC/Beast/Rivetback/Animations/Default");

    @Test
    void creatureModelContainsAllRequiredNodesAndAtlasCoordinates() throws IOException {
        JsonObject model = read(MODEL);
        assertEquals("character", model.get("format").getAsString());
        var roots = model.getAsJsonArray("nodes");
        assertEquals(1, roots.size());
        JsonObject root = roots.get(0).getAsJsonObject();
        assertEquals("RivetbackRoot", root.get("name").getAsString());

        Set<String> names = root.getAsJsonArray("children").asList().stream()
                .map(node -> node.getAsJsonObject().get("name").getAsString())
                .collect(Collectors.toSet());
        assertTrue(names.containsAll(Set.of(
                "Body", "ChestArmor", "HeadPivot", "Muzzle", "JawPivot", "BackRidge",
                "FrontLeftLeg", "FrontRightLeg", "RearLeftLeg", "RearRightLeg", "TailPivot",
                "ShoulderPlateL", "ShoulderPlateR")));

        for (var element : root.getAsJsonArray("children")) {
            JsonObject node = element.getAsJsonObject();
            JsonObject shape = node.getAsJsonObject("shape");
            assertEquals("box", shape.get("type").getAsString(), node.get("name").getAsString());
            JsonObject size = shape.getAsJsonObject("settings").getAsJsonObject("size");
            assertTrue(size.get("x").getAsDouble() > 0);
            assertTrue(size.get("y").getAsDouble() > 0);
            assertTrue(size.get("z").getAsDouble() > 0);
            JsonObject layout = shape.getAsJsonObject("textureLayout");
            for (String face : Set.of("top", "bottom", "front", "back", "left", "right")) {
                double u = layout.getAsJsonObject(face).getAsJsonObject("offset")
                        .get("x").getAsDouble();
                double v = layout.getAsJsonObject(face).getAsJsonObject("offset")
                        .get("y").getAsDouble();
                assertTrue(u >= 0 && u < 64, node.get("name").getAsString() + " UV u");
                assertTrue(v >= 0 && v < 64, node.get("name").getAsString() + " UV v");
            }
        }
    }

    @Test
    void allSixCreatureAnimationsReferenceExistingModelNodes() throws IOException {
        JsonObject model = read(MODEL);
        Set<String> modelNodes = model.getAsJsonArray("nodes").get(0).getAsJsonObject()
                .getAsJsonArray("children").asList().stream()
                .map(node -> node.getAsJsonObject().get("name").getAsString())
                .collect(Collectors.toSet());

        for (String animation : Set.of("Idle", "Walk", "Warning", "Charge", "Recover", "Death")) {
            JsonObject asset = read(ANIMATIONS.resolve(animation + ".blockyanim"));
            assertEquals(1, asset.get("formatVersion").getAsInt(), animation);
            assertTrue(asset.get("duration").getAsInt() > 0, animation);
            JsonObject tracks = asset.getAsJsonObject("nodeAnimations");
            assertFalse(tracks.isEmpty(), animation);
            for (String nodeName : tracks.keySet()) {
                assertTrue(modelNodes.contains(nodeName),
                        animation + " references missing model node " + nodeName);
                JsonObject track = tracks.getAsJsonObject(nodeName);
                assertTrue(track.has("orientation"), animation + ": " + nodeName);
                assertFalse(track.getAsJsonArray("orientation").isEmpty(),
                        animation + ": " + nodeName);
            }
        }
    }

    private static JsonObject read(Path path) throws IOException {
        assertTrue(Files.isRegularFile(path), "Missing Rivetback asset: " + path);
        try (var reader = Files.newBufferedReader(path)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
}
