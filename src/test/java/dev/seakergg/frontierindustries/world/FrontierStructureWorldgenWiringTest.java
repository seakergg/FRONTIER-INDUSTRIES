package dev.seakergg.frontierindustries.world;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FrontierStructureWorldgenWiringTest {
    private static final Path ROOT = Path.of("src/main/resources");

    @Test
    void allStructuresHavePrefabAssignmentsAndBiomeMemberships() throws IOException {
        assertAssignment("Frontier_Factory_Ruin_Small", "Factory_Ruin_Small.prefab.json");
        assertAssignment("Frontier_Factory_Ruin_Medium", "Factory_Ruin_Medium.prefab.json");
        assertAssignment("Frontier_Factory_Ruin_Large", "Factory_Ruin_Large.prefab.json");
        assertAssignment("Frontier_Kobold_Scrap_Dungeon", "Kobold_Scrap_Dungeon.prefab.json");

        assertBiome("Plains1/Plains1_Oak.json", "Frontier_Factory_Ruin_Small");
        assertBiome("Plains1/Plains1_Oak.json", "Frontier_Kobold_Scrap_Dungeon");
        assertBiome("Desert1/Desert1_Rocky.json", "Frontier_Factory_Ruin_Medium");
        assertBiome("Taiga1/Taiga1_Mountains.json", "Frontier_Factory_Ruin_Large");
        assertBiome("Taiga1/Taiga1_Mountains.json", "Frontier_Rezonant_Zone3");
    }

    private static void assertAssignment(String name, String prefabFile) throws IOException {
        Path path = ROOT.resolve("Server/HytaleGenerator/Assignments/FrontierIndustries/" + name + ".json");
        JsonObject assignment = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        assertEquals(name, assignment.get("ExportAs").getAsString());
        JsonObject prefab = assignment.getAsJsonObject("Prop");
        assertEquals("Prefab", prefab.get("Type").getAsString());
        assertEquals("FrontierIndustries/" + prefabFile,
                prefab.getAsJsonArray("WeightedPrefabPaths").get(0).getAsJsonObject()
                        .get("Path").getAsString());
    }

    private static void assertBiome(String relativePath, String assignmentName) throws IOException {
        Path path = ROOT.resolve("Server/HytaleGenerator/Biomes/" + relativePath);
        JsonObject biome = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        boolean found = false;
        for (var element : biome.getAsJsonArray("Props")) {
            JsonObject entry = element.getAsJsonObject();
            JsonObject imported = entry.has("Assignments") && entry.get("Assignments").isJsonObject()
                    ? entry.getAsJsonObject("Assignments")
                    : null;
            if (imported != null && imported.has("Name")
                    && assignmentName.equals(imported.get("Name").getAsString())) {
                found = true;
                break;
            }
        }
        assertTrue(found, relativePath + " must import " + assignmentName);
    }
}