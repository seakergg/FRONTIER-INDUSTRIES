package dev.seakergg.frontierindustries;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Guards the mod manifest and localized assets against current pre-release loader requirements. */
class HytalePreReleaseCompatibilityTest {
    private static final Path RESOURCES = Path.of("src/main/resources");

    @Test
    void manifestDeclaresCurrentHytalePackIdentityAndVersionRange() throws IOException {
        JsonObject manifest = read(RESOURCES.resolve("manifest.json"));

        assertEquals("SeakR", manifest.get("Group").getAsString(),
                "Update 9+ requires a non-empty Group in the pack manifest");
        assertEquals("FrontierIndustries", manifest.get("Name").getAsString());
        assertEquals("0.9.0", manifest.get("Version").getAsString());
        assertEquals(">=0.9.0-pre <0.10.0", manifest.get("ServerVersion").getAsString());
        assertTrue(manifest.get("IncludesAssetPack").getAsBoolean());
        assertFalse(manifest.get("Main").getAsString().isBlank());
    }

    @Test
    void crystalContainerAndRezonantAssetsHaveEnglishNamesAndDescriptions() throws IOException {
        Path itemDirectory = RESOURCES.resolve("Server/Item/Items");
        Path languageFile = RESOURCES.resolve("Server/Languages/en-US/items.lang");
        List<String> translations = Files.readAllLines(languageFile);

        for (String itemId : List.of(
                "Frontier_Crystal_Container",
                "Frontier_Rezonant_Raw",
                "Frontier_Rezonant_Powder",
                "Ore_Rezonant",
                "Ore_Rezonant_Stone")) {
            JsonObject item = read(itemDirectory.resolve(itemId + ".json"));
            JsonObject properties = item.getAsJsonObject("TranslationProperties");
            assertNotNull(properties, itemId + " must declare translation properties");

            for (String property : List.of("Name", "Description")) {
                String key = properties.get(property).getAsString();
                assertTrue(translations.stream().anyMatch(line -> line.startsWith(key + " = ")),
                        "Missing en-US " + property + " translation for " + itemId + ": " + key);
            }
        }
    }

    private static JsonObject read(Path path) throws IOException {
        assertTrue(Files.isRegularFile(path), "Missing asset: " + path);
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }
}
