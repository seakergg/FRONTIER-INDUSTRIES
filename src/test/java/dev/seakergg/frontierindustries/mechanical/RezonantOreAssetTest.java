package dev.seakergg.frontierindustries.mechanical;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class RezonantOreAssetTest {
    private static final Path ITEMS = Path.of("src/main/resources/Server/Item/Items");

    @Test
    void rezonantOreHasItsOwnSilverInspiredButIndependentBlockAsset() throws IOException {
        JsonObject ore = read("Ore_Rezonant_Stone.json");
        JsonObject block = ore.getAsJsonObject("BlockType");
        assertEquals("Ore_Iron_Stone", ore.get("Parent").getAsString());
        assertEquals("Resources/Ores/Ore_Large.blockymodel", block.get("CustomModel").getAsString());
        assertEquals("Resources/Ores/Ore_Textures/Rezonant.png",
                block.getAsJsonArray("CustomModelTexture").get(0).getAsJsonObject()
                        .get("Texture").getAsString());
        assertNotEquals("Resources/Ores/Ore_Textures/Zinc.png",
                block.getAsJsonArray("CustomModelTexture").get(0).getAsJsonObject()
                        .get("Texture").getAsString());
        assertNotEquals("Ore_Copper_Stone", ore.get("Parent").getAsString());
    }

    @Test
    void minedRezonantStoneDropsOneToFiveRawRezonantAndStoneCobble() throws IOException {
        JsonObject block = read("Ore_Rezonant_Stone.json").getAsJsonObject("BlockType");
        JsonObject drops = block.getAsJsonObject("Gathering").getAsJsonObject("Breaking")
                .getAsJsonObject("DropList").getAsJsonObject("Container");
        assertEquals("Multiple", drops.get("Type").getAsString());
        var entries = drops.getAsJsonArray("Containers");
        assertEquals(2, entries.size());

        JsonObject raw = entries.get(0).getAsJsonObject().getAsJsonObject("Item");
        assertEquals("Frontier_Rezonant_Raw", raw.get("ItemId").getAsString());
        assertEquals(1, raw.get("QuantityMin").getAsInt());
        assertEquals(5, raw.get("QuantityMax").getAsInt());

        JsonObject cobble = entries.get(1).getAsJsonObject().getAsJsonObject("Item");
        assertEquals("Rock_Stone_Cobble", cobble.get("ItemId").getAsString());
    }

    @Test
    void rezonantTextureAndIconAreDedicatedAssets() {
        assertTrue(Files.isRegularFile(Path.of(
                "src/main/resources/Common/Resources/Ores/Ore_Textures/Rezonant.png")));
        assertTrue(Files.isRegularFile(Path.of(
                "src/main/resources/Common/Icons/ItemsGenerated/Ore_Rezonant.png")));
    }

    private static JsonObject read(String file) throws IOException {
        Path path = ITEMS.resolve(file);
        assertTrue(Files.isRegularFile(path), "Missing asset: " + path);
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }
}
