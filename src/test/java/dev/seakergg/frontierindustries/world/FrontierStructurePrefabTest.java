package dev.seakergg.frontierindustries.world;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class FrontierStructurePrefabTest {
    private static final Path ROOT = Path.of("src/main/resources/Server/WorldgenAlt/Prefabs/FrontierIndustries");

    @Test
    void allFourPrefabsHaveUniqueCoordinatesAndValidBlockNames() throws IOException {
        for (String file : new String[] {
                "Factory_Ruin_Small.prefab.json",
                "Factory_Ruin_Medium.prefab.json",
                "Factory_Ruin_Large.prefab.json",
                "Goblin_Scrap_Dungeon.prefab.json"
        }) {
            JsonObject prefab = read(file);
            assertEquals(8, prefab.get("version").getAsInt(), file);
            assertEquals(8, prefab.get("blockIdVersion").getAsInt(), file);
            JsonArray blocks = prefab.getAsJsonArray("blocks");
            assertTrue(blocks.size() >= 80, file + " should contain a complete structure");
            Set<String> coordinates = new HashSet<>();
            for (var element : blocks) {
                JsonObject block = element.getAsJsonObject();
                String key = block.get("x").getAsInt() + ":"
                        + block.get("y").getAsInt() + ":"
                        + block.get("z").getAsInt();
                assertTrue(coordinates.add(key), file + " contains duplicate coordinate " + key);
                assertFalse(block.get("name").getAsString().isBlank(), file);
            }
        }
    }

    @Test
    void factoryRuinVariantsIncreaseInScaleAndContainFrontierMachinery() throws IOException {
        JsonArray small = read("Factory_Ruin_Small.prefab.json").getAsJsonArray("blocks");
        JsonArray medium = read("Factory_Ruin_Medium.prefab.json").getAsJsonArray("blocks");
        JsonArray large = read("Factory_Ruin_Large.prefab.json").getAsJsonArray("blocks");
        assertTrue(small.size() < medium.size());
        assertTrue(medium.size() < large.size());
        for (JsonArray blocks : new JsonArray[] { small, medium, large }) {
            assertTrue(hasBlock(blocks, "Machine_Gear_Housing"));
            assertTrue(hasBlock(blocks, "Machine_Conveyor_Belt"));
            assertTrue(hasBlock(blocks, "Machine_Millstone"));
        }
    }

    @Test
    void dungeonContainsDistinctCentralAndWorkshopAreas() throws IOException {
        JsonArray blocks = read("Goblin_Scrap_Dungeon.prefab.json").getAsJsonArray("blocks");
        assertTrue(hasBlock(blocks, "Frontier_Crystal_Container"));
        assertTrue(hasBlock(blocks, "Furniture_Goblin_Chest_Small"));
        assertTrue(hasBlock(blocks, "Machine_Gear_Housing"));
        assertTrue(hasBlock(blocks, "Frontier_Workbench"));
        assertTrue(hasBlock(blocks, "Rock_Stone_Brick_Mossy"));
        JsonObject dungeon = read("Goblin_Scrap_Dungeon.prefab.json");
        Set<String> spawnRoles = new HashSet<>();
        for (var entity : dungeon.getAsJsonArray("entities")) {
            spawnRoles.add(entity.getAsJsonObject().getAsJsonObject("Components")
                    .getAsJsonObject("SpawnMarkerComponent").get("SpawnMarker").getAsString());
        }
        assertTrue(spawnRoles.contains("Goblin_Scrapper"));
        assertTrue(spawnRoles.contains("Goblin_Miner"));
        assertTrue(spawnRoles.contains("Frontier_Rezonant_Wisp"));

        JsonObject role = JsonParser.parseString(Files.readString(Path.of(
                "src/main/resources/Server/NPC/Roles/Creature/Mythic/Frontier_Rezonant_Wisp.json")))
                .getAsJsonObject();
        assertEquals("Template_Spirit", role.get("Reference").getAsString());
        assertEquals("Frontier_Rezonant_Wisp",
                role.getAsJsonObject("Modify").get("Appearance").getAsString());
    }

    private static boolean hasBlock(JsonArray blocks, String name) {
        for (var element : blocks) {
            if (name.equals(element.getAsJsonObject().get("name").getAsString())) return true;
        }
        return false;
    }

    private static JsonObject read(String file) throws IOException {
        Path path = ROOT.resolve(file);
        assertTrue(Files.isRegularFile(path), "Missing prefab: " + path);
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }
}