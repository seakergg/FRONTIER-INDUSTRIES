package dev.seakergg.frontierindustries.mechanical.runtime;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class OffroadUtilityNativeMountAssetTest {
    private static final Path RESOURCES = Path.of("src/main/resources");

    @Test
    void offroadItemSpawnsTheDedicatedNativeMountRole() throws IOException {
        JsonObject item = read("Server/Item/Items/Vehicle_Offroad_Utility.json");
        assertEquals("Frontier_Offroad_UtilityUse",
                item.getAsJsonObject("Interactions").get("Use").getAsString());

        JsonObject use = read("Server/Item/RootInteractions/Frontier_Offroad_UtilityUse.json");
        JsonArray interactions = use.getAsJsonArray("Interactions");
        assertEquals(1, interactions.size());
        JsonObject spawn = interactions.get(0).getAsJsonObject();
        assertEquals("SpawnNPC", spawn.get("Type").getAsString());
        assertEquals("Frontier_Offroad_Utility", spawn.get("EntityId").getAsString());
        assertTrue(spawn.has("SpawnOffset"));
    }

    @Test
    void spawnedRoleUsesTheCustomModelAndGroundMovementMount() throws IOException {
        JsonObject role = read("Server/NPC/Roles/Frontier_Offroad_Utility.json");
        assertEquals("Generic", role.get("Type").getAsString());
        assertEquals("Frontier_Offroad_Utility", role.get("Appearance").getAsString());

        JsonArray controllers = role.getAsJsonArray("MotionControllerList");
        assertTrue(controllers.size() > 0);
        assertEquals("Walk", controllers.get(0).getAsJsonObject().get("Type").getAsString());

        JsonArray instructions = role.getAsJsonObject("InteractionInstruction")
                .getAsJsonArray("Instructions");
        JsonObject mountAction = null;
        for (var instruction : instructions) {
            JsonObject entry = instruction.getAsJsonObject();
            if (!entry.has("Actions")) continue;
            for (var action : entry.getAsJsonArray("Actions")) {
                JsonObject candidate = action.getAsJsonObject();
                if ("Mount".equals(candidate.has("Type") ? candidate.get("Type").getAsString() : "")) {
                    mountAction = candidate;
                }
            }
        }
        assertNotNull(mountAction, "The vehicle role must expose a native mount action.");
        assertEquals("Frontier_Offroad_Utility", mountAction.get("MovementConfig").getAsString());
        assertEquals(-5.0, mountAction.get("AnchorX").getAsDouble(), 0.001);
        assertEquals(17.0, mountAction.get("AnchorY").getAsDouble(), 0.001);
        assertEquals(0.0, mountAction.get("AnchorZ").getAsDouble(), 0.001);

        JsonObject movement = read("Server/Entity/MovementConfig/Frontier_Offroad_Utility.json");
        assertEquals("Disabled", movement.get("Fly").getAsString());
        assertTrue(movement.get("BaseSpeed").getAsDouble() > 0.0);
        assertTrue(movement.get("ForwardRunSpeedMultiplier").getAsDouble() > 0.0);
        assertTrue(movement.get("MaxSlopeAngleDegrees").getAsDouble() > 0.0);
    }

    @Test
    void nativeModelUsesCommonItemModelAndContainsOneDriverAnchor() throws IOException {
        JsonObject modelAsset = read("Server/Models/Frontier_Offroad_Utility.json");
        assertEquals("Items/FrontierIndustries/Vehicle_Offroad_Utility.blockymodel",
                modelAsset.get("Model").getAsString());
        assertEquals("BlockTextures/FrontierIndustries/Industrial_Atlas.png",
                modelAsset.get("Texture").getAsString());
        assertTrue(modelAsset.has("HitBox"));

        Path modelPath = RESOURCES.resolve("Common/Items/FrontierIndustries/Vehicle_Offroad_Utility.blockymodel");
        assertTrue(Files.isRegularFile(modelPath));
        JsonObject model = JsonParser.parseString(Files.readString(modelPath)).getAsJsonObject();
        assertEquals(1, countNamedNodes(model.getAsJsonArray("nodes"), "DriverSeat"));
    }

    private static int countNamedNodes(JsonArray nodes, String name) {
        int count = 0;
        for (var element : nodes) {
            JsonObject node = element.getAsJsonObject();
            if (node.has("name") && name.equals(node.get("name").getAsString())) count++;
            if (node.has("children")) count += countNamedNodes(node.getAsJsonArray("children"), name);
        }
        return count;
    }

    private static JsonObject read(String relativePath) throws IOException {
        Path path = RESOURCES.resolve(relativePath);
        assertTrue(Files.isRegularFile(path), "Missing asset: " + path);
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }
}
