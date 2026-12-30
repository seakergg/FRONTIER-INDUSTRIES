package dev.seakergg.frontierindustries.mechanical.runtime;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VehicleNativeAssetIntegrationTest {
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Path ITEMS = RESOURCES.resolve("Server/Item/Items");
    private static final Path ROOT_INTERACTIONS = RESOURCES.resolve("Server/Item/RootInteractions");
    private static final Path MODELS = RESOURCES.resolve("Server/Models");
    private static final Path COMMON_ITEMS = RESOURCES.resolve("Common/Items/FrontierIndustries");

    @Test
    void civilianWatercraftItemsSpawnNativeBoatsAndExposeMountInteractions() throws IOException {
        assertWatercraft("Vehicle_River_Launch", "Frontier_River_LaunchUse",
                "Frontier_River_Launch", "Frontier_River_LaunchMount",
                List.of("DriverSeat", "PassengerSeat"));
        assertWatercraft("Vehicle_Mechanical_Barge", "Frontier_Mechanical_BargeUse",
                "Frontier_Mechanical_Barge", "Frontier_Mechanical_BargeMount",
                List.of("DriverSeat", "PassengerSeatA", "PassengerSeatB",
                        "PassengerSeatC", "PassengerSeatD", "PassengerSeatE"));
    }

    private static void assertWatercraft(
            String itemId,
            String useInteractionId,
            String modelId,
            String mountInteractionId,
            List<String> expectedSeats) throws IOException {
        JsonObject item = read(ITEMS.resolve(itemId + ".json"));
        assertEquals(useInteractionId,
                item.getAsJsonObject("Interactions").get("Use").getAsString(), itemId);
        assertEquals("Items/FrontierIndustries/" + itemId + ".blockymodel",
                item.get("Model").getAsString(), itemId);
        assertTrue(Files.isRegularFile(COMMON_ITEMS.resolve(itemId + ".blockymodel")));
        assertTrue(Files.isRegularFile(COMMON_ITEMS.resolve("Industrial_Atlas.png")));

        JsonObject spawnRoot = read(ROOT_INTERACTIONS.resolve(useInteractionId + ".json"));
        JsonArray spawnSteps = spawnRoot.getAsJsonArray("Interactions");
        assertEquals(1, spawnSteps.size(), itemId);
        JsonObject spawn = spawnSteps.get(0).getAsJsonObject();
        assertEquals("SpawnBoat", spawn.get("Type").getAsString(), itemId);
        assertEquals(modelId, spawn.get("Model").getAsString(), itemId);
        assertEquals(mountInteractionId,
                spawn.getAsJsonObject("ModelInteractions").get("Primary").getAsString(), itemId);

        JsonObject mountRoot = read(ROOT_INTERACTIONS.resolve(mountInteractionId + ".json"));
        JsonArray mountSteps = mountRoot.getAsJsonArray("Interactions");
        assertEquals(1, mountSteps.size(), itemId);
        JsonObject mount = mountSteps.get(0).getAsJsonObject();
        assertEquals("Mount", mount.get("Type").getAsString(), itemId);
        assertEquals("Boat", mount.get("MovementControllerType").getAsString(), itemId);
        JsonArray anchors = mount.getAsJsonArray("AnchorNodeNames");
        assertEquals(expectedSeats.size(), anchors.size(), itemId);
        List<String> anchorNames = new ArrayList<>();
        anchors.forEach(anchor -> anchorNames.add(anchor.getAsString()));
        assertEquals(expectedSeats, anchorNames, itemId);

        JsonObject modelAsset = read(MODELS.resolve(modelId + ".json"));
        assertEquals("Items/FrontierIndustries/" + itemId + ".blockymodel",
                modelAsset.get("Model").getAsString(), itemId);
        assertEquals("BlockTextures/FrontierIndustries/Industrial_Atlas.png",
                modelAsset.get("Texture").getAsString(), itemId);
        assertTrue(modelAsset.has("HitBox"), itemId + " needs a boat hull hitbox");

        JsonObject blockyModel = read(COMMON_ITEMS.resolve(itemId + ".blockymodel"));
        for (String anchor : expectedSeats) {
            assertEquals(1, countNamedNodes(blockyModel.getAsJsonArray("nodes"), anchor),
                    itemId + " must contain exactly one mount anchor " + anchor);
        }
    }

    private static int countNamedNodes(JsonElement element, String name) {
        if (element == null || element.isJsonNull()) {
            return 0;
        }
        if (element.isJsonArray()) {
            int count = 0;
            for (JsonElement child : element.getAsJsonArray()) {
                count += countNamedNodes(child, name);
            }
            return count;
        }
        if (!element.isJsonObject()) {
            return 0;
        }
        JsonObject object = element.getAsJsonObject();
        int count = object.has("name") && name.equals(object.get("name").getAsString()) ? 1 : 0;
        if (object.has("children")) {
            count += countNamedNodes(object.get("children"), name);
        }
        return count;
    }

    private static JsonObject read(Path path) throws IOException {
        assertTrue(Files.isRegularFile(path), "Missing vehicle asset: " + path);
        try (var reader = Files.newBufferedReader(path)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
}
