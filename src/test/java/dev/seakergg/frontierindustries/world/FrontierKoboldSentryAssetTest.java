package dev.seakergg.frontierindustries.world;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FrontierKoboldSentryAssetTest {
    private static final Path ROOT = Path.of("src/main/resources");

    @Test
    void customModelDefinitionAndPixelTextureAreConnected() throws IOException {
        JsonObject modelDefinition = read("Server/Models/FrontierIndustries/Kobold_Sentry.json");
        assertEquals("NPC/FrontierIndustries/Kobold_Sentry/Model.blockymodel",
                modelDefinition.get("Model").getAsString());
        assertEquals("NPC/FrontierIndustries/Kobold_Sentry/Texture.png",
                modelDefinition.get("Texture").getAsString());

        JsonObject model = read("Common/NPC/FrontierIndustries/Kobold_Sentry/Model.blockymodel");
        String serialized = model.toString();
        for (String node : new String[]{"Origin", "Pelvis", "Belly", "Chest", "Head",
                "L-Ear", "R-Ear", "L-Arm", "R-Arm", "L-Thigh", "R-Thigh", "Tail"}) {
            assertTrue(serialized.contains("\"name\":\"" + node + "\""), "Missing model node " + node);
        }

        BufferedImage texture = ImageIO.read(ROOT.resolve(
                "Common/NPC/FrontierIndustries/Kobold_Sentry/Texture.png").toFile());
        assertNotNull(texture);
        assertEquals(64, texture.getWidth());
        assertEquals(64, texture.getHeight());
    }

    @Test
    void hostileRoleUsesTheCustomAppearanceAndDungeonBeacon() throws IOException {
        JsonObject role = read("Server/NPC/Roles/Frontier_Kobold_Sentry.json");
        assertEquals("Frontier_Kobold_Sentry", role.get("Appearance").getAsString());
        assertEquals("Hostile", role.get("DefaultPlayerAttitude").getAsString());
        assertEquals(55, role.get("MaxHealth").getAsInt());

        JsonObject beacon = read("Server/NPC/Spawn/Beacons/Frontier_Kobold_Dungeon.json");
        assertEquals("Frontier_Kobold_Sentry",
                beacon.getAsJsonArray("NPCs").get(0).getAsJsonObject().get("Id").getAsString());
    }

    @Test
    void dungeonPrefabContainsThreeLinkedKoboldSpawnMarkers() throws IOException {
        JsonObject prefab = read("Server/Prefabs/FrontierIndustries/Kobold_Scrap_Dungeon.prefab.json");
        var entities = prefab.getAsJsonArray("entities");
        assertEquals(3, entities.size());
        for (var element : entities) {
            JsonObject components = element.getAsJsonObject().getAsJsonObject("Components");
            assertEquals("Frontier_Kobold_Dungeon",
                    components.getAsJsonObject("SpawnMarkerComponent").get("SpawnMarker").getAsString());
            assertTrue(components.has("HiddenFromAdventurePlayer"));
        }
    }

    @Test
    void dungeonPlacementAndTranslationAreRegistered() throws IOException {
        JsonObject assignment = read(
                "Server/HytaleGenerator/Assignments/FrontierIndustries/Frontier_Kobold_Scrap_Dungeon.json");
        assertEquals("Frontier_Kobold_Scrap_Dungeon", assignment.get("ExportAs").getAsString());
        assertEquals("FrontierIndustries/Kobold_Scrap_Dungeon.prefab.json",
                assignment.getAsJsonObject("Prop").getAsJsonArray("WeightedPrefabPaths")
                        .get(0).getAsJsonObject().get("Path").getAsString());

        String language = Files.readString(ROOT.resolve("Server/Languages/en-US/items.lang"));
        assertTrue(language.contains(
                "server.npcRoles.Frontier_Kobold_Sentry.name = Kobold Sentry"));
    }

    private static JsonObject read(String relative) throws IOException {
        Path path = ROOT.resolve(relative);
        assertTrue(Files.isRegularFile(path), "Missing asset: " + path);
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }
}