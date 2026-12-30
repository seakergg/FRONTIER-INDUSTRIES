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
                "Catwalk_Span", "Railing_Post_A", "Railing_Post_B")));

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
    void ruinDefinitionUsesExistingIndustrialAtlas() throws IOException {
        JsonObject definition = read(DEFINITION);
        assertEquals("Blocks/FrontierIndustries/Ruin_Factory_Small.blockymodel",
                definition.get("Model").getAsString());
        assertEquals("BlockTextures/FrontierIndustries/Industrial_Atlas.png",
                definition.get("Texture").getAsString());
        assertTrue(Files.isRegularFile(RESOURCES.resolve("Common").resolve(definition.get("Texture").getAsString())));
    }

    private static JsonObject read(Path path) throws IOException {
        assertTrue(Files.isRegularFile(path), "Missing factory ruin asset: " + path);
        try (var reader = Files.newBufferedReader(path)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
}
