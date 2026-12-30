package dev.seakergg.frontierindustries.mechanical;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class RezonantHostVariantAssetTest {
    private static final Path ITEMS = Path.of("src/main/resources/Server/Item/Items");
    private static final Path LANGUAGE = Path.of("src/main/resources/Server/Languages/en-US/items.lang");

    @Test
    void zoneTwoRezonantUsesSandstoneHostAndMatchingCobbleDrop() throws IOException {
        assertHostVariant(
                "Ore_Rezonant_Sandstone.json",
                "Ore_Iron_Sandstone",
                "BlockTextures/Rock_Sandstone.png",
                "Rock_Sandstone_Cobble"
        );
    }

    @Test
    void zoneThreeRezonantUsesQuartziteHostAndMatchingCobbleDrop() throws IOException {
        assertHostVariant(
                "Ore_Rezonant_Quartzite.json",
                "Ore_Iron_Stone",
                "BlockTextures/Rock_Quartzite.png",
                "Rock_Quartzite_Cobble"
        );
    }

    @Test
    void bothZoneVariantsHaveEnglishTranslations() throws IOException {
        String language = Files.readString(LANGUAGE);
        assertTrue(language.contains("server.items.Ore_Rezonant_Sandstone.name = Rezonant Ore"));
        assertTrue(language.contains("server.items.Ore_Rezonant_Quartzite.name = Rezonant Ore"));
    }

    private static void assertHostVariant(
            String file,
            String expectedParent,
            String expectedHostTexture,
            String expectedCobble
    ) throws IOException {
        Path path = ITEMS.resolve(file);
        assertTrue(Files.isRegularFile(path), "Missing host variant: " + path);
        JsonObject item = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        assertEquals(expectedParent, item.get("Parent").getAsString());

        JsonObject block = item.getAsJsonObject("BlockType");
        assertEquals("Resources/Ores/Ore_Large.blockymodel",
                block.get("CustomModel").getAsString());
        assertEquals("Resources/Ores/Ore_Textures/Rezonant.png",
                block.getAsJsonArray("CustomModelTexture").get(0).getAsJsonObject()
                        .get("Texture").getAsString());
        assertEquals(expectedHostTexture,
                block.getAsJsonArray("Textures").get(0).getAsJsonObject()
                        .get("All").getAsString());
        assertEquals("#46515C", block.get("ParticleColor").getAsString());

        JsonObject dropContainer = block.getAsJsonObject("Gathering")
                .getAsJsonObject("Breaking").getAsJsonObject("DropList")
                .getAsJsonObject("Container");
        var drops = dropContainer.getAsJsonArray("Containers");
        assertEquals(2, drops.size());

        JsonObject raw = drops.get(0).getAsJsonObject().getAsJsonObject("Item");
        assertEquals("Frontier_Rezonant_Raw", raw.get("ItemId").getAsString());
        assertEquals(1, raw.get("QuantityMin").getAsInt());
        assertEquals(5, raw.get("QuantityMax").getAsInt());

        JsonObject cobble = drops.get(1).getAsJsonObject().getAsJsonObject("Item");
        assertEquals(expectedCobble, cobble.get("ItemId").getAsString());
        assertEquals(1, cobble.get("QuantityMin").getAsInt());
        assertEquals(1, cobble.get("QuantityMax").getAsInt());
    }
}