package dev.seakergg.frontierindustries.exploration;

import com.google.gson.JsonArray;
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
            "Common/Blocks/FrontierIndustries/Rivetback.blockymodel");
    private static final Path ANIMATIONS = RESOURCES.resolve(
            "Common/Blocks/Animations/FrontierIndustries");

    @Test
    void creatureModelContainsAllAnimationPivotNodesAndValidBoxShapes() throws IOException {
        JsonObject model = read(MODEL);
        assertEquals("prop", model.get("format").getAsString());
        JsonArray roots = model.getAsJsonArray("nodes");
        assertEquals(1, roots.size());
        JsonObject root = roots.get(0).getAsJsonObject();
        assertEquals("RivetbackRoot", root.get("name").getAsString());

        Set<String> names = root.getAsJsonArray("children").asList().stream()
                .map(node -> node.getAsJsonObject().get("name").getAsString())
                .collect(Collectors.toSet());
        assertTrue(names.containsAll(Set.of(
                "Body", "ChestArmor", "HeadPivot", "Muzzle", "BackRidge",
                "FrontLeftLeg", "FrontRightLeg", "RearLeftLeg", "RearRightLeg", "TailPivot",
                "ShoulderPlateL", "ShoulderPlateR")));

        for (var element : root.getAsJsonArray("children")) {
            JsonObject node = element.getAsJsonObject();
            JsonObject shape = node.getAsJsonObject("shape");
            assertEquals("box", shape.get("type").getAsString(), node.get("name").getAsString());
            JsonObject size = shape.getAsJsonObject("settings").getAsJsonObject("size");
            assertTrue(size.get("x").getAsInt() > 0);
            assertTrue(size.get("y").getAsInt() > 0);
            assertTrue(size.get("z").getAsInt() > 0);
        }
    }

    @Test
    void allFiveCreatureAnimationsReferenceExistingModelNodes() throws IOException {
        JsonObject model = read(MODEL);
        Set<String> modelNodes = model.getAsJsonArray("nodes").get(0).getAsJsonObject()
                .getAsJsonArray("children").asList().stream()
                .map(node -> node.getAsJsonObject().get("name").getAsString())
                .collect(Collectors.toSet());

        for (String animation : Set.of("idle", "walk", "warning", "charge", "recover")) {
            JsonObject asset = read(ANIMATIONS.resolve("rivetback_" + animation + ".blockyanim"));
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
