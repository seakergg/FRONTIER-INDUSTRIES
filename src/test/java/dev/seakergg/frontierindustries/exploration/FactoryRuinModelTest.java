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

class FactoryRuinModelTest {
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Path MODEL = RESOURCES.resolve(
            "Common/Blocks/FrontierIndustries/Ruins/Ruin_Factory_Small.blockymodel");
    private static final Path DEFINITION = RESOURCES.resolve(
            "Server/Models/Frontier_Ruin_Factory_Small.json");

    @Test
    void smallFactoryRuinHasCompleteStaticModularGeometry() throws IOException {
        JsonObject model = read(MODEL);
        assertEquals("prop", model.get("format").getAsString());
        var roots = model.getAsJsonArray("nodes");
        assertEquals(1, roots.size());
        JsonObject root = roots.get(0).getAsJsonObject();
        assertEquals("RuinRoot", root.get("name").getAsString());

        Set<String> names = root.getAsJsonArray("children").asList().stream()
                .map(node -> node.getAsJsonObject().get("name").getAsString())
                .collect(Collectors.toSet());
        assertTrue(names.containsAll(Set.of(
                "Foundation_West", "Foundation_East", "Foundation_South", "Foundation_North",
                "Wall_West_South", "Wall_West_North", "Wall_East", "Wall_North_Remnant",
                "Lintel_South", "Beam_North", "Roof_Remnant_West", "Chimney_Base",
                "Chimney_Cap", "Machine_Shell", "Salvage_Crate_A", "Salvage_Crate_B",
                "Catwalk_Span", "Railing_Post_A", "Railing_Post_B",
                "Workshop_Workbench_Base", "Workshop_Workbench_Top", "Workshop_Tool_Rack",
                "Workshop_Tool_Handle_A", "Workshop_Tool_Handle_B", "Workshop_Power_Conduit",
                "Workshop_Valve_Assembly", "Workshop_Floor_Grate")));
        assertTrue(names.size() >= 27, "Small workshop must contain detailed salvage and utility fixtures");

        for (var element : root.getAsJsonArray("children")) {
            JsonObject node = element.getAsJsonObject();
            JsonObject shape = node.getAsJsonObject("shape");
            assertEquals("box", shape.get("type").getAsString(), node.get("name").getAsString());
            JsonObject size = shape.getAsJsonObject("settings").getAsJsonObject("size");
            assertTrue(size.get("x").getAsDouble() > 0);
            assertTrue(size.get("y").getAsDouble() > 0);
            assertTrue(size.get("z").getAsDouble() > 0);
        }
    }

    @Test
    void ruinDefinitionUsesDedicatedFactoryMaterialAtlas() throws IOException {
        JsonObject definition = read(DEFINITION);
        assertEquals("Blocks/FrontierIndustries/Ruins/Ruin_Factory_Small.blockymodel",
                definition.get("Model").getAsString());
        assertEquals("BlockTextures/FrontierIndustries/Ruins/Ruin_Atlas.png",
                definition.get("Texture").getAsString());
        assertTrue(Files.isRegularFile(RESOURCES.resolve("Common").resolve(definition.get("Texture").getAsString())));
    }

    @Test
    void mediumFactoryRuinHasExpandedIndustrialHallAndDistinctWings() throws IOException {
        Path mediumModel = RESOURCES.resolve(
                "Common/Blocks/FrontierIndustries/Ruins/Ruin_Factory_Medium.blockymodel");
        Path mediumDefinition = RESOURCES.resolve("Server/Models/Frontier_Ruin_Factory_Medium.json");
        JsonObject model = read(mediumModel);
        assertEquals("prop", model.get("format").getAsString());
        JsonObject root = model.getAsJsonArray("nodes").get(0).getAsJsonObject();
        Set<String> names = root.getAsJsonArray("children").asList().stream()
                .map(node -> node.getAsJsonObject().get("name").getAsString())
                .collect(Collectors.toSet());
        assertTrue(names.containsAll(Set.of(
                "Hall_West_Wall", "Hall_East_Wall", "Receiving_Wing_West",
                "Utility_Wing_East", "Stack_A_Base", "Stack_B_Base",
                "Boiler_Shell", "Conveyor_Bridge", "Catwalk_Main",
                "Crane_Pillar", "Crane_Arm", "Broken_Gantry")));
        assertTrue(names.containsAll(Set.of(
                "Control_Console_Base", "Control_Console_Panel", "Utility_Pipe_Run",
                "Utility_Pipe_Riser", "Receiving_Storage_Rack", "Storage_Rack_Shelf",
                "Salvage_Workbench", "Workbench_Metal_Top")),
                "Medium ruin must contain readable interior machinery and salvage details");
        assertTrue(names.size() >= 38, "Medium ruin must have detailed modular geometry");
        JsonObject definition = read(mediumDefinition);
        assertEquals("Blocks/FrontierIndustries/Ruins/Ruin_Factory_Medium.blockymodel",
                definition.get("Model").getAsString());
        assertEquals("BlockTextures/FrontierIndustries/Ruins/Ruin_Atlas.png",
                definition.get("Texture").getAsString());
    }

    @Test
    void largeFoundryHasDistinctFurnacesCastingLineAndCraneStructure() throws IOException {
        Path largeModel = RESOURCES.resolve(
                "Common/Blocks/FrontierIndustries/Ruins/Ruin_Factory_Large.blockymodel");
        Path largeDefinition = RESOURCES.resolve("Server/Models/Frontier_Ruin_Factory_Large.json");
        JsonObject model = read(largeModel);
        assertEquals("prop", model.get("format").getAsString());
        JsonObject root = model.getAsJsonArray("nodes").get(0).getAsJsonObject();
        Set<String> names = root.getAsJsonArray("children").asList().stream()
                .map(node -> node.getAsJsonObject().get("name").getAsString())
                .collect(Collectors.toSet());
        assertTrue(names.containsAll(Set.of(
                "Furnace_A_Body", "Furnace_B_Body", "Casting_Channel_Main",
                "West_Receiving_Bay", "East_Warehouse_Wall", "Stack_A_Base",
                "Stack_B_Base", "Crane_Bridge", "Crane_Hook", "Catwalk_West",
                "Broken_Conveyor_Bridge", "Freight_Gate_Lintel",
                "Furnace_A_Mouth_Frame", "Furnace_B_Mouth_Frame",
                "Furnace_A_Feed_Pipe", "Furnace_B_Feed_Pipe",
                "Casting_Channel_West_Rail", "Casting_Channel_East_Rail",
                "Pouring_Trough", "Foundry_Valve_Console",
                "Warehouse_Crate_Stack_A", "Warehouse_Crate_Stack_B",
                "Warehouse_Upper_Crate_A", "Warehouse_Upper_Crate_B",
                "Crane_Trolley", "Crane_Pulley_Housing",
                "Crane_Hook_Crossbar", "Warehouse_Column_Brace")));
        assertTrue(names.size() >= 66, "Large foundry must have detailed industrial geometry");
        JsonObject definition = read(largeDefinition);
        assertEquals("Blocks/FrontierIndustries/Ruins/Ruin_Factory_Large.blockymodel",
                definition.get("Model").getAsString());
        assertEquals("BlockTextures/FrontierIndustries/Ruins/Ruin_Atlas.png",
                definition.get("Texture").getAsString());
    }

    @Test
    void allThreeRuinModelsHaveUniqueIdsPositiveGeometryAndAtlasSafeUvs() throws IOException {
        for (String modelName : Set.of(
                "Ruin_Factory_Small.blockymodel",
                "Ruin_Factory_Medium.blockymodel",
                "Ruin_Factory_Large.blockymodel")) {
            Path modelPath = RESOURCES.resolve(
                    "Common/Blocks/FrontierIndustries/Ruins").resolve(modelName);
            JsonObject model = read(modelPath);
            Set<String> ids = new java.util.HashSet<>();
            for (var element : model.getAsJsonArray("nodes")) {
                validateRuinNode(element.getAsJsonObject(), ids, modelPath);
            }
            assertFalse(ids.isEmpty(), modelName + " must contain model nodes");
        }
    }

    private static void validateRuinNode(JsonObject node, Set<String> ids, Path modelPath) {
        String id = node.get("id").getAsString();
        assertTrue(ids.add(id), modelPath + " has duplicate node id " + id);
        if (node.has("shape") && node.get("shape").isJsonObject()) {
            JsonObject shape = node.getAsJsonObject("shape");
            if (shape.has("settings") && shape.getAsJsonObject("settings").has("size")) {
                JsonObject size = shape.getAsJsonObject("settings").getAsJsonObject("size");
                for (String axis : Set.of("x", "y", "z")) {
                    double value = size.get(axis).getAsDouble();
                    assertTrue(Double.isFinite(value) && value > 0,
                            modelPath + " node " + node.get("name") + " has invalid " + axis);
                }
            }
            if (shape.has("textureLayout")) {
                for (var face : shape.getAsJsonObject("textureLayout").entrySet()) {
                    JsonObject offset = face.getValue().getAsJsonObject().getAsJsonObject("offset");
                    double x = offset.get("x").getAsDouble();
                    double y = offset.get("y").getAsDouble();
                    assertTrue(x >= 0 && x <= 640 && x % 128 == 0,
                            modelPath + " has out-of-atlas X UV " + x);
                    assertTrue(y == 0.0,
                            modelPath + " has out-of-atlas Y UV " + y);
                }
            }
        }
        if (node.has("children")) {
            for (var child : node.getAsJsonArray("children")) {
                validateRuinNode(child.getAsJsonObject(), ids, modelPath);
            }
        }
    }

    private static JsonObject read(Path path) throws IOException {
        assertTrue(Files.isRegularFile(path), "Missing factory ruin asset: " + path);
        try (var reader = Files.newBufferedReader(path)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
}
