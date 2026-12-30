package dev.seakergg.frontierindustries.mechanical;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CrystalContainerVariantAssetTest {
    private static final Path ITEMS = Path.of("src/main/resources/Server/Item/Items");
    private static final Map<String, String> ITEM_IDS = Map.of(
            "Blue", "Frontier_Crystal_Container",
            "Cyan", "Frontier_Crystal_Container_Cyan",
            "Green", "Frontier_Crystal_Container_Green",
            "Pink", "Frontier_Crystal_Container_Pink",
            "Purple", "Frontier_Crystal_Container_Purple",
            "Red", "Frontier_Crystal_Container_Red",
            "White", "Frontier_Crystal_Container_White",
            "Yellow", "Frontier_Crystal_Container_Yellow"
    );

    @Test
    void allEightItemsUseMatchingGeneratedTextureAndIconAssets() throws IOException {
        Set<Long> textureHashes = new HashSet<>();
        Set<Long> iconHashes = new HashSet<>();
        for (var entry : ITEM_IDS.entrySet()) {
            String color = entry.getKey();
            JsonObject item = read(ITEMS.resolve(entry.getValue() + ".json"));
            JsonObject block = item.getAsJsonObject("BlockType");
            assertEquals("Icons/ItemsGenerated/Crystal_Container_" + color + ".png",
                    item.get("Icon").getAsString());
            assertEquals("BlockTextures/FrontierIndustries/Crystal_Container_" + color + ".png",
                    block.getAsJsonArray("CustomModelTexture").get(0).getAsJsonObject()
                            .get("Texture").getAsString());
            JsonObject container = block.getAsJsonObject("BlockEntity")
                    .getAsJsonObject("Components").getAsJsonObject("ItemContainerBlock");
            assertEquals(36, container.get("Capacity").getAsInt());
            assertEquals(36, container.getAsJsonObject("ItemContainer").get("Capacity").getAsInt());

            BufferedImage texture = load("Common/BlockTextures/FrontierIndustries/Crystal_Container_" + color + ".png");
            BufferedImage icon = load("Common/Icons/ItemsGenerated/Crystal_Container_" + color + ".png");
            assertEquals(256, texture.getWidth());
            assertEquals(128, texture.getHeight());
            assertEquals(64, icon.getWidth());
            assertEquals(64, icon.getHeight());
            assertTrue(textureHashes.add(hash(texture)), "Duplicate texture variant: " + color);
            assertTrue(iconHashes.add(hash(icon)), "Duplicate icon variant: " + color);
        }
        assertEquals(8, textureHashes.size());
        assertEquals(8, iconHashes.size());
    }

    private static long hash(BufferedImage image) {
        long hash = 1125899906842597L;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                hash = 31 * hash + image.getRGB(x, y);
            }
        }
        return hash;
    }

    private static BufferedImage load(String resource) throws IOException {
        try (InputStream stream = CrystalContainerVariantAssetTest.class.getClassLoader()
                .getResourceAsStream(resource)) {
            assertNotNull(stream, "Generated texture missing from main resource output: " + resource);
            return ImageIO.read(stream);
        }
    }

    private static JsonObject read(Path path) throws IOException {
        assertTrue(Files.isRegularFile(path), "Missing item asset: " + path);
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }
}