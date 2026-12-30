package dev.seakergg.frontierindustries.mechanical.enchanting;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import org.bson.BsonDocument;
import org.bson.BsonInt32;
import org.bson.BsonString;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ToolEnchantmentItemMetadataTest {
    @Test
    void roundTripsMiningToolEnchantmentsThroughNativeItemStackMetadata() {
        ItemStack original = new ItemStack("hytale:iron_pickaxe", 1);
        EnchantmentLoadout loadout = EnchantmentLoadout.empty(
                        EnchantmentLoadout.EquipmentKind.MINING_TOOL)
                .withLevel(UtilityEnchantmentCatalog.EFFICIENT_MINING, 2)
                .withLevel(UtilityEnchantmentCatalog.PROSPECTOR, 1);

        ItemStack enchanted = ToolEnchantmentItemMetadata.write(original, loadout);
        EnchantmentLoadout restored = ToolEnchantmentItemMetadata.read(
                enchanted, EnchantmentLoadout.EquipmentKind.MINING_TOOL);

        assertNotSame(original, enchanted);
        assertEquals(1, enchanted.getQuantity());
        assertEquals(2, restored.levelOf(UtilityEnchantmentCatalog.EFFICIENT_MINING));
        assertEquals(1, restored.levelOf(UtilityEnchantmentCatalog.PROSPECTOR));
        assertEquals(0.16, restored.magnitudeOf(UtilityEnchantmentCatalog.EFFICIENT_MINING), 1.0e-9);
    }

    @Test
    void roundTripsDurabilityToolEnchantment() {
        ItemStack original = new ItemStack("hytale:iron_axe", 1);
        EnchantmentLoadout loadout = EnchantmentLoadout.empty(
                        EnchantmentLoadout.EquipmentKind.DURABLE_TOOL)
                .withLevel(UtilityEnchantmentCatalog.DURABILITY, 2);

        ItemStack enchanted = ToolEnchantmentItemMetadata.write(original, loadout);
        EnchantmentLoadout restored = ToolEnchantmentItemMetadata.read(
                enchanted, EnchantmentLoadout.EquipmentKind.DURABLE_TOOL);

        assertEquals(2, restored.levelOf(UtilityEnchantmentCatalog.DURABILITY));
        assertEquals(0.30, restored.magnitudeOf(UtilityEnchantmentCatalog.DURABILITY), 1.0e-9);
    }

    @Test
    void missingMetadataProducesAnEmptyLoadout() {
        EnchantmentLoadout restored = ToolEnchantmentItemMetadata.read(
                new ItemStack("hytale:stone_pickaxe", 1),
                EnchantmentLoadout.EquipmentKind.MINING_TOOL);
        assertTrue(restored.isEmpty());
    }

    @Test
    void rejectsStackedItemsAndUnsupportedEquipmentKinds() {
        EnchantmentLoadout mining = EnchantmentLoadout.empty(
                EnchantmentLoadout.EquipmentKind.MINING_TOOL)
                .withLevel(UtilityEnchantmentCatalog.EFFICIENT_MINING, 1);

        assertThrows(IllegalArgumentException.class,
                () -> ToolEnchantmentItemMetadata.write(new ItemStack("hytale:iron_pickaxe", 2), mining));
        assertThrows(IllegalArgumentException.class,
                () -> ToolEnchantmentItemMetadata.read(new ItemStack("hytale:iron_sword", 1),
                        EnchantmentLoadout.EquipmentKind.WEAPON));
        assertThrows(IllegalArgumentException.class,
                () -> ToolEnchantmentItemMetadata.write(new ItemStack("hytale:iron_sword", 1),
                        EnchantmentLoadout.empty(EnchantmentLoadout.EquipmentKind.WEAPON)));
    }

    @Test
    void rejectsMetadataForDifferentEquipmentKind() {
        ItemStack enchanted = ToolEnchantmentItemMetadata.write(
                new ItemStack("hytale:iron_pickaxe", 1),
                EnchantmentLoadout.empty(EnchantmentLoadout.EquipmentKind.MINING_TOOL)
                        .withLevel(UtilityEnchantmentCatalog.PROSPECTOR, 1));

        assertThrows(IllegalArgumentException.class, () ->
                ToolEnchantmentItemMetadata.read(enchanted,
                        EnchantmentLoadout.EquipmentKind.DURABLE_TOOL));
    }

    @Test
    void rejectsUnknownEnchantmentIdsAndInvalidLevelsInStoredMetadata() {
        BsonDocument unknownId = new BsonDocument()
                .append("Version", new BsonInt32(1))
                .append("EquipmentKind", new BsonString("MINING_TOOL"))
                .append("Levels", new BsonDocument("frontier:unknown", new BsonInt32(1)));
        BsonDocument invalidLevel = new BsonDocument()
                .append("Version", new BsonInt32(1))
                .append("EquipmentKind", new BsonString("MINING_TOOL"))
                .append("Levels", new BsonDocument(
                        UtilityEnchantmentCatalog.EFFICIENT_MINING, new BsonInt32(3)));

        ItemStack unknownStack = new ItemStack("hytale:iron_pickaxe", 1)
                .withMetadata(ToolEnchantmentItemMetadata.METADATA_KEY, Codec.BSON_DOCUMENT, unknownId);
        ItemStack invalidStack = new ItemStack("hytale:iron_pickaxe", 1)
                .withMetadata(ToolEnchantmentItemMetadata.METADATA_KEY, Codec.BSON_DOCUMENT, invalidLevel);

        assertThrows(IllegalArgumentException.class, () ->
                ToolEnchantmentItemMetadata.read(unknownStack,
                        EnchantmentLoadout.EquipmentKind.MINING_TOOL));
        assertThrows(IllegalArgumentException.class, () ->
                ToolEnchantmentItemMetadata.read(invalidStack,
                        EnchantmentLoadout.EquipmentKind.MINING_TOOL));
    }

    @Test
    void rejectsUnsupportedMetadataVersions() {
        BsonDocument payload = new BsonDocument()
                .append("Version", new BsonInt32(99))
                .append("EquipmentKind", new BsonString("MINING_TOOL"))
                .append("Levels", new BsonDocument());
        ItemStack stack = new ItemStack("hytale:iron_pickaxe", 1)
                .withMetadata(ToolEnchantmentItemMetadata.METADATA_KEY, Codec.BSON_DOCUMENT, payload);

        assertThrows(IllegalArgumentException.class, () ->
                ToolEnchantmentItemMetadata.read(stack,
                        EnchantmentLoadout.EquipmentKind.MINING_TOOL));
    }
}
