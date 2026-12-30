package dev.seakergg.frontierindustries.mechanical.processing;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class RezonantProcessingAssetTest {
    private static final Path ITEMS = Path.of("src/main/resources/Server/Item/Items");

    @Test
    void rawRezonantHasCrushingWheelAndMillstoneRecipes() {
        var crushing = MachineRecipeCatalog.byId("frontier:crushed_rezonant");
        assertEquals("crushing_wheels", crushing.machineId());
        assertEquals(1, crushing.inputs().get("Frontier_Rezonant_Raw"));
        assertEquals(2, crushing.outputs().get("Frontier_Rezonant_Powder"));

        var millstone = MachineRecipeCatalog.byId("frontier:crushed_rezonant_millstone");
        assertEquals("millstone", millstone.machineId());
        assertEquals(2, millstone.inputs().get("Frontier_Rezonant_Raw"));
        assertEquals(3, millstone.outputs().get("Frontier_Rezonant_Powder"));
    }

    @Test
    void rezonantMaterialAssetsUseExistingVanillaParents() throws IOException {
        JsonObject raw = read("Frontier_Rezonant_Raw.json");
        JsonObject powder = read("Frontier_Rezonant_Powder.json");
        JsonObject ore = read("Ore_Rezonant.json");

        JsonObject zinc = read("Ore_Zinc.json");

        assertEquals("Ore_Silver", raw.get("Parent").getAsString());
        assertEquals("Rubble_Lime", powder.get("Parent").getAsString());
        assertEquals("Ore_Silver", ore.get("Parent").getAsString());

        // Zinc remains a separate vanilla-iron-derived mod ore with its own icon.
        assertEquals("Ore_Iron", zinc.get("Parent").getAsString());
        assertEquals("server.items.Ore_Zinc.name",
                zinc.getAsJsonObject("TranslationProperties").get("Name").getAsString());
        assertEquals("Icons/ItemsGenerated/Ore_Zinc.png", zinc.get("Icon").getAsString());
        assertEquals("server.items.Ore_Rezonant.name",
                ore.getAsJsonObject("TranslationProperties").get("Name").getAsString());
        assertFalse(ore.has("Icon"),
                "Rezonant must not inherit Zinc's dedicated icon reference.");

        assertEquals(64, ore.get("MaxStack").getAsInt());
        assertEquals(64, raw.get("MaxStack").getAsInt());
        assertEquals(64, powder.get("MaxStack").getAsInt());
    }

    private static JsonObject read(String file) throws IOException {
        Path path = ITEMS.resolve(file);
        assertTrue(Files.isRegularFile(path), "Missing asset: " + path);
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }
}
