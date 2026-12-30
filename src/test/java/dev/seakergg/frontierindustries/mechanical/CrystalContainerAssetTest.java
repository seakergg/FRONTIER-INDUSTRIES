package dev.seakergg.frontierindustries.mechanical;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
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
