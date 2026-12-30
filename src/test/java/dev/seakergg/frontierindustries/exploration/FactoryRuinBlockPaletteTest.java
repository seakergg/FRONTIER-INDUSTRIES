package dev.seakergg.frontierindustries.exploration;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;

import static org.junit.jupiter.api.Assertions.*;

class FactoryRuinBlockPaletteTest {
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final List<String> BLOCKS = List.of(
            "Ruin_Stone_Brick", "Ruin_Dark_Stone", "Ruin_Reinforced_Metal",
            "Ruin_Rusted_Metal", "Ruin_Oak_Beam", "Ruin_Industrial_Grate");

    @Test
    void allFactoryRuinBuildingBlocksHaveCubeDefinitionsAndDedicatedTextures() throws IOException {
        for (String id : BLOCKS) {
            Path itemPath = RESOURCES.resolve("Server/Item/Items/" + id + ".json");
            Path texturePath = RESOURCES.resolve(
                    "Common/BlockTextures/FrontierIndustries/Ruins/" + id + ".png");
            assertTrue(Files.isRegularFile(itemPath), "Missing block item " + id);
            assertTrue(Files.isRegularFile(texturePath), "Missing block texture " + id);

            JsonObject item;
            try (var reader = Files.newBufferedReader(itemPath)) {
                item = JsonParser.parseReader(reader).getAsJsonObject();
            }
            assertEquals("Rock_Stone_Cobble", item.get("Parent").getAsString());
            JsonObject block = item.getAsJsonObject("BlockType");
            assertEquals("Solid", block.get("Material").getAsString());
            assertEquals("Cube", block.get("DrawType").getAsString());
            assertEquals("Stone", block.get("BlockSoundSetId").getAsString());
            assertEquals("Stone", block.get("BlockParticleSetId").getAsString());
            assertEquals("BlockTextures/FrontierIndustries/Ruins/" + id + ".png",
                    block.getAsJsonArray("Textures").get(0).getAsJsonObject().get("All").getAsString());

            byte[] png = Files.readAllBytes(texturePath);
            assertTrue(png.length > 64);
            assertArrayEquals(new byte[]{(byte) 137, 80, 78, 71, 13, 10, 26, 10},
                    java.util.Arrays.copyOf(png, 8), "Invalid PNG signature: " + id);
            assertEquals(32, readInt(png, 16), "Unexpected texture width: " + id);
            assertEquals(32, readInt(png, 20), "Unexpected texture height: " + id);
            var image = ImageIO.read(texturePath.toFile());
            assertNotNull(image, "Texture must decode as a PNG image: " + id);
            assertEquals(32, image.getWidth());
            assertEquals(32, image.getHeight());
            Set<Integer> colours = new HashSet<>();
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    colours.add(image.getRGB(x, y));
                }
            }
            assertTrue(colours.size() >= 8,
                    "Texture must contain readable material shading, not a flat fill: " + id);
        }
    }

    @Test
    void sharedFactoryRuinAtlasContainsSixMaterialTiles() throws IOException {
        Path atlasPath = RESOURCES.resolve(
                "Common/BlockTextures/FrontierIndustries/Ruins/Ruin_Atlas.png");
        assertTrue(Files.isRegularFile(atlasPath), "Missing shared factory ruin atlas");
        var atlas = ImageIO.read(atlasPath.toFile());
        assertNotNull(atlas, "Factory ruin atlas must decode as PNG");
        assertEquals(768, atlas.getWidth());
        assertEquals(128, atlas.getHeight());
        for (int tile = 0; tile < 6; tile++) {
            Set<Integer> colours = new HashSet<>();
            for (int y = 0; y < atlas.getHeight(); y += 4) {
                for (int x = tile * 128; x < (tile + 1) * 128; x += 4) {
                    colours.add(atlas.getRGB(x, y));
                }
            }
            assertTrue(colours.size() >= 8, "Material tile " + tile + " must have pixel detail");
        }
    }

    private static int readInt(byte[] bytes, int offset) {
        return ((bytes[offset] & 255) << 24) | ((bytes[offset + 1] & 255) << 16)
                | ((bytes[offset + 2] & 255) << 8) | (bytes[offset + 3] & 255);
    }
}
