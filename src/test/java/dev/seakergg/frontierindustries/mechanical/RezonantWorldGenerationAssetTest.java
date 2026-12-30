package dev.seakergg.frontierindustries.mechanical;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RezonantWorldGenerationAssetTest {
    private static final Path GENERATOR = Path.of("src/main/resources/Server/HytaleGenerator");
    private static final Path ASSIGNMENTS = GENERATOR.resolve("Assignments/FrontierIndustries");

    @Test
    void allThreeAssignmentsUseIndependentCopperSafeOreGraphs() throws IOException {
        assertAssignment("Frontier_Rezonant_Zone1", "Ore_Rezonant_Stone", Set.of("Rock_Stone", "Rock_Marble"));
        assertAssignment("Frontier_Rezonant_Zone2", "Ore_Rezonant_Sandstone", Set.of("Rock_Sandstone"));
        assertAssignment("Frontier_Rezonant_Zone3", "Ore_Rezonant_Quartzite", Set.of("Rock_Quartzite"));
    }

    @Test
    void allSevenTargetBiomesImportRezonantAndKeepVanillaOreProps() throws IOException {
        assertBiome("Biomes/Plains1/Plains1_Oak.json", "Frontier_Rezonant_Zone1", "Plains1_Iron");
        assertBiome("Biomes/Plains1/Plains1_Gorges.json", "Frontier_Rezonant_Zone1", "Plains1_Iron");
        assertBiome("Biomes/Plains1/Plains1_Deeproot.json", "Frontier_Rezonant_Zone1", "Plains1_Iron");
        assertBiome("Biomes/Desert1/Desert1_Rocky.json", "Frontier_Rezonant_Zone2", "Desert1_Iron");
        assertBiome("Biomes/Desert1/Desert1_Stacks.json", "Frontier_Rezonant_Zone2", "Desert1_Iron", "Desert1_Thorium");
        assertBiome("Biomes/Taiga1/Taiga1_Mountains.json", "Frontier_Rezonant_Zone3", "Taiga1_Iron", "Taiga1_Cobalt", "Taiga1_Gold");
        assertBiome("Biomes/Taiga1/Taiga1_Redwood.json", "Frontier_Rezonant_Zone3", "Taiga1_Iron", "Taiga1_Cobalt");
    }

    private static void assertAssignment(String name, String output, Set<String> hosts) throws IOException {
        Path path = ASSIGNMENTS.resolve(name + ".json");
        assertTrue(Files.isRegularFile(path), "Missing assignment: " + path);
        String raw = Files.readString(path);
        JsonObject assignment = JsonParser.parseString(raw).getAsJsonObject();
        assertEquals("Constant", assignment.get("Type").getAsString());
        assertEquals(name, assignment.get("ExportAs").getAsString());
        JsonObject prop = assignment.getAsJsonObject("Prop");
        JsonObject scanner = prop.getAsJsonObject("Scanner");
        assertEquals("ColumnLinear", scanner.get("Type").getAsString());
        assertEquals(31, scanner.get("MinY").getAsInt());
        assertEquals(59, scanner.get("MaxY").getAsInt());
        assertEquals("Bedrock", scanner.get("BaseHeightName").getAsString());
        assertFalse(scanner.get("RelativeToPosition").getAsBoolean());
        assertEquals(output, prop.getAsJsonObject("Material").getAsJsonObject("Solid")
                .getAsJsonObject("Material").get("Solid").getAsString());

        JsonArray materials = prop.getAsJsonObject("Pattern").getAsJsonObject("Ceiling")
                .getAsJsonObject("BlockSet").getAsJsonArray("Materials");
        Set<String> actualHosts = new HashSet<>();
        for (JsonElement element : materials) actualHosts.add(element.getAsJsonObject().get("Solid").getAsString());
        assertEquals(hosts, actualHosts);
        assertNotNull(prop.getAsJsonObject("PlacementMask"));
        JsonObject noise = prop.getAsJsonObject("Density").getAsJsonArray("Inputs")
                .get(0).getAsJsonObject().getAsJsonArray("Inputs").get(0).getAsJsonObject();
        assertEquals("SimplexNoise3D", noise.get("Type").getAsString());
        assertEquals(name, noise.get("Seed").getAsString());
        assertFalse(raw.contains("Ore_Copper"));
    }

    private static void assertBiome(String relativePath, String assignmentName, String... retainedOreAssignments)
            throws IOException {
        Path path = GENERATOR.resolve(relativePath);
        assertTrue(Files.isRegularFile(path), "Missing biome: " + path);
        JsonObject biome = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        JsonArray props = biome.getAsJsonArray("Props");
        assertNotNull(props);
        int imported = 0;
        Set<String> names = new HashSet<>();
        for (JsonElement element : props) {
            JsonObject prop = element.getAsJsonObject();
            JsonObject assignments = prop.getAsJsonObject("Assignments");
            if (assignments == null) continue;
            String name = assignments.has("Name") ? assignments.get("Name").getAsString() : "";
            names.add(name);
            if (assignmentName.equals(name)) {
                imported++;
                JsonObject generator = prop.getAsJsonObject("Positions").getAsJsonObject("PointGenerator");
                assertEquals("Mesh", generator.get("Type").getAsString());
                assertEquals(22, generator.get("ScaleX").getAsInt());
                assertEquals(22, generator.get("ScaleY").getAsInt());
                assertEquals(22, generator.get("ScaleZ").getAsInt());
                assertEquals(0.5, generator.get("Jitter").getAsDouble(), 0.0001);
            }
        }
        assertEquals(1, imported, "Biome must import its Rezonant assignment exactly once");
        for (String retained : retainedOreAssignments) {
            assertTrue(names.contains(retained), "Vanilla ore prop was lost: " + retained);
        }
        Set<String> nodeIds = new HashSet<>();
        collectNodeIds(biome, nodeIds);
        assertEquals(countNodeIds(biome), nodeIds.size(), "Biome contains duplicate node IDs");
    }

    private static int countNodeIds(JsonElement element) {
        if (element == null || !element.isJsonObject() && !element.isJsonArray()) return 0;
        if (element.isJsonArray()) {
            int count = 0;
            for (JsonElement child : element.getAsJsonArray()) count += countNodeIds(child);
            return count;
        }
        JsonObject object = element.getAsJsonObject();
        int count = object.has("$NodeId") ? 1 : 0;
        for (var entry : object.entrySet()) count += countNodeIds(entry.getValue());
        return count;
    }

    private static void collectNodeIds(JsonElement element, Set<String> ids) {
        if (element == null || !element.isJsonObject() && !element.isJsonArray()) return;
        if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) collectNodeIds(child, ids);
            return;
        }
        JsonObject object = element.getAsJsonObject();
        if (object.has("$NodeId")) ids.add(object.get("$NodeId").getAsString());
        for (var entry : object.entrySet()) collectNodeIds(entry.getValue(), ids);
    }
}