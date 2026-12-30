package dev.seakergg.frontierindustries.mechanical;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class CrystalContainerAssetTest {
    private static final Path ITEMS = Path.of("src/main/resources/Server/Item/Items");
    private static final Path MODELS = Path.of("src/main/resources/Common/Blocks/FrontierIndustries");

    @Test
    void crystalContainerUsesNativePersistentThirtySixSlotContainer() throws IOException {
        JsonObject item = read(ITEMS.resolve("Frontier_Crystal_Container.json"));
        JsonObject block = item.getAsJsonObject("BlockType");
        assertEquals("Blocks/FrontierIndustries/Crystal_Container.blockymodel",
                block.get("CustomModel").getAsString());
        assertEquals("Frontier_OpenMachineContainer",
                block.getAsJsonObject("Interactions").get("Primary").getAsString());

        JsonObject openInteraction = read(Path.of(
                "src/main/resources/Server/Item/RootInteractions/Frontier_OpenMachineContainer.json"));
        assertEquals("OpenContainer",
                openInteraction.getAsJsonArray("Interactions").get(0).getAsJsonObject()
                        .get("Type").getAsString());

        JsonObject container = block.getAsJsonObject("BlockEntity")
                .getAsJsonObject("Components").getAsJsonObject("ItemContainerBlock");
        assertEquals(36, container.get("Capacity").getAsInt());
        assertEquals("Simple", container.getAsJsonObject("ItemContainer")
                .get("Id").getAsString());
        assertEquals(36, container.getAsJsonObject("ItemContainer")
                .get("Capacity").getAsInt());
        assertTrue(container.get("StayOpenWhenEmpty").getAsBoolean());
    }

    @Test
    void crystalContainerUsesDedicatedPixelArtTextureAndInventoryIcon() throws IOException {
        JsonObject item = read(ITEMS.resolve("Frontier_Crystal_Container.json"));
        JsonObject block = item.getAsJsonObject("BlockType");
        assertEquals("Icons/ItemsGenerated/Crystal_Container.png",
                item.get("Icon").getAsString());
        assertEquals("BlockTextures/FrontierIndustries/Crystal_Container.png",
                block.getAsJsonArray("CustomModelTexture").get(0).getAsJsonObject()
                        .get("Texture").getAsString());

        Path texturePath = Path.of(
                "src/main/resources/Common/BlockTextures/FrontierIndustries/Crystal_Container.png");
        Path iconPath = Path.of(
                "src/main/resources/Common/Icons/ItemsGenerated/Crystal_Container.png");
        assertTrue(Files.isRegularFile(texturePath));
        assertTrue(Files.isRegularFile(iconPath));

        BufferedImage texture = ImageIO.read(texturePath.toFile());
        BufferedImage icon = ImageIO.read(iconPath.toFile());
        assertNotNull(texture, "Crystal Container texture must be a readable PNG");
        assertNotNull(icon, "Crystal Container icon must be a readable PNG");
        assertEquals(256, texture.getWidth());
        assertEquals(128, texture.getHeight());
        assertEquals(64, icon.getWidth());
        assertEquals(64, icon.getHeight());

        long darkTopPixels = 0;
        for (int y = 35; y < 94; y++) {
            for (int x = 35; x < 94; x++) {
                int rgb = texture.getRGB(x, y) & 0x00FFFFFF;
                if (rgb == 0x00070A0C || rgb == 0x000A0C0F) {
                    darkTopPixels++;
                }
            }
        }
        assertTrue(darkTopPixels > 60,
                "Top medallion must contain a clearly visible dark circular/star emblem");
    }

    @Test
    void crystalContainerModelMapsLidTopAndSideRunesToSeparateTextureTiles() throws IOException {
        JsonObject model = read(MODELS.resolve("Crystal_Container.blockymodel"));
        var children = model.getAsJsonArray("nodes").get(0).getAsJsonObject()
                .getAsJsonArray("children");
        JsonObject lid = null;
        for (var element : children) {
            JsonObject node = element.getAsJsonObject();
            if ("CrystalLid".equals(node.get("name").getAsString())) {
                lid = node;
                break;
            }
        }
        assertNotNull(lid);
        JsonObject layout = lid.getAsJsonObject("shape").getAsJsonObject("textureLayout");
        assertEquals(0, layout.getAsJsonObject("top").getAsJsonObject("offset")
                .get("x").getAsInt());
        for (String face : java.util.List.of("front", "back", "left", "right")) {
            assertEquals(128, layout.getAsJsonObject(face).getAsJsonObject("offset")
                    .get("x").getAsInt(), face);
        }
    }

    @Test
    void crystalContainerModelHasUniqueNamedGeometryNodes() throws IOException {
        JsonObject model = read(MODELS.resolve("Crystal_Container.blockymodel"));
        var nodes = model.getAsJsonArray("nodes");
        assertEquals(1, nodes.size());
        var children = nodes.get(0).getAsJsonObject().getAsJsonArray("children");
        assertTrue(children.size() >= 5);
        assertEquals(children.size(), java.util.stream.StreamSupport.stream(
                children.spliterator(), false)
                .map(element -> element.getAsJsonObject().get("id").getAsString())
                .distinct().count());
    }

    private static JsonObject read(Path path) throws IOException {
        assertTrue(Files.isRegularFile(path), "Missing asset: " + path);
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }
}
