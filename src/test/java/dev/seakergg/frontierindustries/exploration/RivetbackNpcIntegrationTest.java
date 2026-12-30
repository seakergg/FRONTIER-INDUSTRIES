package dev.seakergg.frontierindustries.exploration;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RivetbackNpcIntegrationTest {
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Path COMMON = RESOURCES.resolve("Common");
    private static final Path SERVER = RESOURCES.resolve("Server");

    @Test
    void serverModelReferencesCharacterModelTextureAndAllRequiredAnimationSets() throws IOException {
        JsonObject serverModel = read(SERVER.resolve("Models/Rivetback.json"));
        assertEquals("NPC/Beast/Rivetback/Model/Rivetback.blockymodel",
                serverModel.get("Model").getAsString());
        assertEquals("NPC/Beast/Rivetback/Model/Rivetback.png",
                serverModel.get("Texture").getAsString());

        Path modelPath = COMMON.resolve(serverModel.get("Model").getAsString());
        Path texturePath = COMMON.resolve(serverModel.get("Texture").getAsString());
        assertTrue(Files.isRegularFile(modelPath));
        assertTrue(Files.isRegularFile(texturePath));
        assertTrue(Files.size(texturePath) > 256, "Rivetback texture atlas must contain the pixel-art atlas");
        var image = javax.imageio.ImageIO.read(texturePath.toFile());
        assertNotNull(image, "Rivetback texture must be decodable");
        assertEquals(64, image.getWidth());
        assertEquals(64, image.getHeight());

        byte[] signature = Files.readAllBytes(texturePath);
        assertArrayEquals(new byte[] {(byte)0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a},
                java.util.Arrays.copyOf(signature, 8), "Rivetback texture must be a valid PNG");

        JsonObject model = read(modelPath);
        assertEquals("character", model.get("format").getAsString());
        Set<String> requiredSets = Set.of("Idle", "Walk", "Walk_Backward", "Run",
                "Attack", "Death", "Crouch", "Crouch_Walk", "Crouch_Walk_Backward");
        JsonObject sets = serverModel.getAsJsonObject("AnimationSets");
        assertTrue(sets.keySet().containsAll(requiredSets));
        for (String setName : requiredSets) {
            var animations = sets.getAsJsonObject(setName).getAsJsonArray("Animations");
            assertFalse(animations.isEmpty(), setName);
            for (var entry : animations) {
                String relative = entry.getAsJsonObject().get("Animation").getAsString();
                assertTrue(Files.isRegularFile(COMMON.resolve(relative)), relative);
            }
        }
    }

    @Test
    void hostileRoleUsesTheCustomAppearanceAndHasAnExistingDropTable() throws IOException {
        JsonObject role = read(SERVER.resolve("NPC/Roles/Frontier_Rivetback.json"));
        assertEquals("Variant", role.get("Type").getAsString());
        assertEquals("Template_Predator", role.get("Reference").getAsString());
        JsonObject modify = role.getAsJsonObject("Modify");
        assertEquals("Rivetback", modify.get("Appearance").getAsString());
        assertEquals("Drop_Rivetback", modify.get("DropList").getAsString());
        Path dropPath = SERVER.resolve("Drops/Drop_Rivetback.json");
        assertTrue(Files.isRegularFile(dropPath));
        JsonObject drop = read(dropPath);
        JsonObject root = drop.getAsJsonObject("Container");
        assertEquals("Multiple", root.get("Type").getAsString());
        var containers = root.getAsJsonArray("Containers");
        assertEquals(2, containers.size());
        assertEquals("Single", containers.get(0).getAsJsonObject().get("Type").getAsString());
        assertEquals("Ingredient_Bone",
                containers.get(0).getAsJsonObject().getAsJsonObject("Item").get("ItemId").getAsString());
        JsonObject rareChoice = containers.get(1).getAsJsonObject();
        assertEquals("Choice", rareChoice.get("Type").getAsString());
        var rareEntries = rareChoice.getAsJsonArray("Containers");
        assertEquals(2, rareEntries.size());
        assertEquals("Frontier_Rivetback_Plate",
                rareEntries.get(0).getAsJsonObject().getAsJsonObject("Item").get("ItemId").getAsString());
        assertEquals("Empty", rareEntries.get(1).getAsJsonObject().get("Type").getAsString());
        Path plateItem = SERVER.resolve("Item/Items/Frontier_Rivetback_Plate.json");
        assertTrue(Files.isRegularFile(plateItem));
        JsonObject plate = read(plateItem);
        assertEquals("Frontier_Iron_Plate", plate.get("Parent").getAsString());
        assertEquals("server.items.Frontier_Rivetback_Plate.name",
                plate.getAsJsonObject("TranslationProperties").get("Name").getAsString());
        JsonObject boneDrop = containers.get(0).getAsJsonObject().getAsJsonObject("Item");
        assertEquals(1, boneDrop.get("QuantityMin").getAsInt());
        assertEquals(2, boneDrop.get("QuantityMax").getAsInt());
        assertEquals(35, rareEntries.get(0).getAsJsonObject().get("Weight").getAsInt());
        assertEquals(65, rareEntries.get(1).getAsJsonObject().get("Weight").getAsInt());
        Path languagePath = SERVER.resolve("Languages/en-US/server.lang");
        assertTrue(Files.isRegularFile(languagePath));
        String language = Files.readString(languagePath);
        assertTrue(language.contains("items.Frontier_Rivetback_Plate.name = Rivetback Plate"));
        assertTrue(language.contains("items.Frontier_Rivetback_Plate.description ="));
    }

    private static JsonObject read(Path path) throws IOException {
        assertTrue(Files.isRegularFile(path), "Missing Rivetback NPC asset: " + path);
        try (var reader = Files.newBufferedReader(path)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
}
