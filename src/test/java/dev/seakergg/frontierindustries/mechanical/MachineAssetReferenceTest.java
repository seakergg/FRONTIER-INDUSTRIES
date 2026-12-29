package dev.seakergg.frontierindustries.mechanical;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class MachineAssetReferenceTest {
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Path COMMON = RESOURCES.resolve("Common");

    @Test
    void allMachineItemsResolveModelsAnimationsTexturesAndIcons() throws IOException {
        Path itemsDirectory = RESOURCES.resolve("Server/Item/Items");
        List<Path> items;
        try (Stream<Path> paths = Files.list(itemsDirectory)) {
            items = paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().matches("(Machine|Essence|Vehicle)_.*\\.json"))
                    .sorted()
                    .toList();
        }

        assertEquals(36, items.size(), "The three modules must expose all 36 machine/craft items");

        for (Path itemPath : items) {
            JsonObject item = readJson(itemPath);
            String icon = requiredString(item, "Icon", itemPath);
            assertResourceExists(COMMON, icon, itemPath + " icon");

            if (!item.has("BlockType")) {
                continue;
            }

            JsonObject block = item.getAsJsonObject("BlockType");
            String modelPath = requiredString(block, "CustomModel", itemPath);
            String animationPath = requiredString(block, "CustomModelAnimation", itemPath);
            assertResourceExists(COMMON, modelPath, itemPath + " model");
            assertResourceExists(COMMON, animationPath, itemPath + " animation");

            JsonArray textures = block.getAsJsonArray("CustomModelTexture");
            assertNotNull(textures, itemPath + " must declare a model texture");
            assertFalse(textures.isEmpty(), itemPath + " must declare a model texture");
            assertResourceExists(COMMON, requiredString(textures.get(0).getAsJsonObject(), "Texture", itemPath),
                    itemPath + " texture");

            assertAnimationPivotsExist(modelPath, animationPath);
        }
    }


    @Test
    void frontierWorkbenchItemResolvesItsDedicatedModelAndAtlas() throws IOException {
        Path itemPath = RESOURCES.resolve("Server/Item/Items/Frontier_Workbench.json");
        JsonObject item = readJson(itemPath);
        JsonObject block = item.getAsJsonObject("BlockType");
        assertEquals("Blocks/FrontierIndustries/Workbench.blockymodel",
                requiredString(block, "CustomModel", itemPath));
        assertResourceExists(COMMON, requiredString(block, "CustomModel", itemPath), "Frontier Workbench model");
        JsonArray textures = block.getAsJsonArray("CustomModelTexture");
        assertNotNull(textures);
        assertResourceExists(COMMON,
                requiredString(textures.get(0).getAsJsonObject(), "Texture", itemPath),
                "Frontier Workbench atlas");
        JsonObject model = readJson(COMMON.resolve("Blocks/FrontierIndustries/Workbench.blockymodel"));
        assertTrue(model.has("nodes"));
        assertTrue(containsNamedNode(model.get("nodes"), "OakWorkbenchTop"));
        assertTrue(containsNamedNode(model.get("nodes"), "ViceJaw"));
    }

    @Test
    void waterwheelDeclaresTheRegisteredPersistentRuntimeComponent() throws IOException {
        JsonObject item = readJson(RESOURCES.resolve("Server/Item/Items/Machine_Waterwheel.json"));
        JsonObject blockEntity = item.getAsJsonObject("BlockType").getAsJsonObject("BlockEntity");
        assertNotNull(blockEntity, "Waterwheel must create a block entity");
        JsonObject components = blockEntity.getAsJsonObject("Components");
        assertTrue(components.has("FrontierMachineRuntime"));
        JsonObject runtime = components.getAsJsonObject("FrontierMachineRuntime");
        assertEquals("waterwheel", runtime.get("MachineId").getAsString());
        assertEquals(0.0, runtime.get("SourceStrength").getAsDouble(), 0.0001,
                "A waterwheel must not generate power before environmental flow is sampled");
    }

    @Test
    void everyVehicleProfileResolvesItsModelAndAnimation() throws IOException {
        Path directory = RESOURCES.resolve("Server/Entity/VehicleProfiles");
        List<Path> profiles;
        try (Stream<Path> paths = Files.list(directory)) {
            profiles = paths.filter(path -> path.getFileName().toString().endsWith(".json"))
                    .sorted()
                    .toList();
        }

        assertEquals(6, profiles.size(), "All six transport craft need a profile");
        for (Path profilePath : profiles) {
            JsonObject profile = readJson(profilePath);
            String model = requiredString(profile, "Model", profilePath);
            String animation = requiredString(profile, "Animation", profilePath);
            assertResourceExists(COMMON, model, profilePath + " model");
            assertResourceExists(COMMON, animation, profilePath + " animation");
            assertAnimationPivotsExist(model, animation);
        }
    }

    @Test
    void sharedAtlasAndModuleIconsHaveExpectedPixelDimensions() throws IOException {
        assertImageSize(COMMON.resolve("BlockTextures/FrontierIndustries/Industrial_Atlas.png"), 768, 128);
        assertImageSize(COMMON.resolve("Icons/ItemsGenerated/Foundation_Machine.png"), 64, 64);
        assertImageSize(COMMON.resolve("Icons/ItemsGenerated/Essence_Machine.png"), 64, 64);
        assertImageSize(COMMON.resolve("Icons/ItemsGenerated/Vehicle_Craft.png"), 64, 64);
    }

    private static void assertAnimationPivotsExist(String modelPath, String animationPath) throws IOException {
        JsonObject model = readJson(COMMON.resolve(modelPath));
        JsonObject animation = readJson(COMMON.resolve(animationPath));
        assertTrue(model.has("nodes"), modelPath + " must contain a node hierarchy");
        JsonObject tracks = animation.getAsJsonObject("nodeAnimations");
        assertNotNull(tracks, animationPath + " must contain node animation tracks");
        for (Map.Entry<String, JsonElement> track : tracks.entrySet()) {
            assertTrue(containsNamedNode(model.get("nodes"), track.getKey()),
                    animationPath + " references missing model pivot " + track.getKey() + " in " + modelPath);
        }
    }

    private static boolean containsNamedNode(JsonElement element, String name) {
        if (element == null || element.isJsonNull()) {
            return false;
        }
        if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) {
                if (containsNamedNode(child, name)) {
                    return true;
                }
            }
        } else if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            if (object.has("name") && name.equals(object.get("name").getAsString())) {
                return true;
            }
            for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
                if (containsNamedNode(entry.getValue(), name)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static JsonObject readJson(Path path) throws IOException {
        assertTrue(Files.isRegularFile(path), "Missing JSON file: " + path);
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }

    private static String requiredString(JsonObject object, String key, Path source) {
        assertTrue(object.has(key) && object.get(key).isJsonPrimitive(),
                source + " is missing required string property " + key);
        String value = object.get(key).getAsString();
        assertFalse(value.isBlank(), source + " has an empty " + key);
        return value;
    }

    private static void assertResourceExists(Path root, String relativePath, String description) {
        Path resolved = root.resolve(relativePath).normalize();
        assertTrue(resolved.startsWith(root.normalize()), description + " path escapes its resource root");
        assertTrue(Files.isRegularFile(resolved), description + " does not exist: " + relativePath);
    }

    private static void assertImageSize(Path path, int width, int height) throws IOException {
        assertTrue(Files.isRegularFile(path), "Missing image: " + path);
        BufferedImage image = ImageIO.read(path.toFile());
        assertNotNull(image, "Unreadable PNG: " + path);
        assertEquals(width, image.getWidth(), path + " width");
        assertEquals(height, image.getHeight(), path + " height");
    }
}
