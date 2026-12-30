package dev.seakergg.frontierindustries.mechanical;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class ItemAssetUniquenessTest {
    private static final Path ITEMS = Path.of("src/main/resources/Server/Item/Items");

    @Test
    void essenceFluidAssetsAreUniqueAndDoNotRedefineVanillaFluids() {
        Path fluids = Path.of("src/main/resources/Server/Item/Block/Fluids");
        for (String id : List.of(
                "Fluid_Fire_Essence",
                "Fluid_HP_Essence",
                "Fluid_Ice_Essence",
                "Fluid_Life_Essence",
                "Fluid_Stamina_Essence",
                "Fluid_Void_Essence"
        )) {
            assertTrue(Files.isRegularFile(fluids.resolve(id + ".json")),
                    "Missing custom essence fluid asset: " + id);
        }

        for (String vanillaId : List.of("Fluid_Water", "Fluid_Lava", "Lava_Source")) {
            assertFalse(Files.exists(fluids.resolve(vanillaId + ".json")),
                    "Vanilla fluid must not be redefined by the mod: " + vanillaId);
        }
    }

    @Test
    void modOwnedItemIdsAreUniqueAndVanillaAssetsAreNotRedefined() throws IOException {
        List<Path> itemFiles;
        try (Stream<Path> paths = Files.walk(ITEMS)) {
            itemFiles = paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".json"))
                    .sorted()
                    .toList();
        }

        List<String> itemIds = itemFiles.stream()
                .map(path -> {
                    String filename = path.getFileName().toString();
                    return filename.substring(0, filename.length() - ".json".length());
                })
                .toList();

        Set<String> uniqueIds = itemIds.stream().collect(Collectors.toUnmodifiableSet());
        assertEquals(itemIds.size(), uniqueIds.size(),
                "Two item assets must never register the same basename ID.");
        assertEquals(63, itemIds.size(),
                "Update the item asset audit when adding or removing an item definition.");

        for (String vanillaId : List.of(
                "Rock_Crystal_Red_Small",
                "Rock_Crystal_Red_Medium",
                "Rock_Crystal_Red_Large",
                "Ore_Cobalt",
                "Ore_Cobalt_Stone",
                "Fluid_Lava",
                "Fluid_Water"
        )) {
            assertFalse(uniqueIds.contains(vanillaId),
                    "Vanilla asset must be referenced, not redefined: " + vanillaId);
        }

        assertTrue(uniqueIds.contains("Ore_Zinc"));
        assertTrue(uniqueIds.contains("Ore_Zinc_Stone"));
        assertTrue(uniqueIds.contains("Frontier_Fluid_Canister"));
        assertTrue(uniqueIds.contains("Frontier_Workbench"));
        assertTrue(uniqueIds.contains("Frontier_Rivetback_Plate"));
        for (String id : List.of("Ruin_Stone_Brick", "Ruin_Dark_Stone", "Ruin_Reinforced_Metal",
                "Ruin_Rusted_Metal", "Ruin_Oak_Beam", "Ruin_Industrial_Grate")) {
            assertTrue(uniqueIds.contains(id), "Missing factory ruin building block: " + id);
        }
    }
}
