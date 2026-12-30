package dev.seakergg.frontierindustries.mechanical.enchanting;

import org.bson.BsonDocument;
import org.bson.BsonInt32;
import org.bson.BsonString;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ToolEnchantmentItemMetadataTest {
    @Test
    void roundTripsMiningToolEnchantmentSnapshot() {
        EnchantmentLoadout original = EnchantmentLoadout.empty(
                        EnchantmentLoadout.EquipmentKind.MINING_TOOL)
                .withLevel(UtilityEnchantmentCatalog.EFFICIENT_MINING, 2)
                .withLevel(UtilityEnchantmentCatalog.PROSPECTOR, 1);

        BsonDocument encoded = ToolEnchantmentMetadataCodec.encode(original);
        EnchantmentLoadout restored = ToolEnchantmentMetadataCodec.decode(
                encoded, EnchantmentLoadout.EquipmentKind.MINING_TOOL);

        assertEquals(original.levels(), restored.levels());
        assertEquals(0.16, restored.magnitudeOf(UtilityEnchantmentCatalog.EFFICIENT_MINING), 1.0e-9);
        assertEquals(0.05, restored.magnitudeOf(UtilityEnchantmentCatalog.PROSPECTOR), 1.0e-9);
    }

    @Test
    void roundTripsDurabilityToolEnchantmentSnapshot() {
        EnchantmentLoadout original = EnchantmentLoadout.empty(
                        EnchantmentLoadout.EquipmentKind.DURABLE_TOOL)
                .withLevel(UtilityEnchantmentCatalog.DURABILITY, 2);

        EnchantmentLoadout restored = ToolEnchantmentMetadataCodec.decode(
                ToolEnchantmentMetadataCodec.encode(original),
                EnchantmentLoadout.EquipmentKind.DURABLE_TOOL);

        assertEquals(2, restored.levelOf(UtilityEnchantmentCatalog.DURABILITY));
        assertEquals(0.30, restored.magnitudeOf(UtilityEnchantmentCatalog.DURABILITY), 1.0e-9);
    }

    @Test
    void missingMetadataProducesAnEmptyLoadout() {
        assertTrue(ToolEnchantmentMetadataCodec.decode(
                null, EnchantmentLoadout.EquipmentKind.MINING_TOOL).isEmpty());
    }

    @Test
    void armorProtectionRoundTripsThroughEquipmentMetadataCodec() {
        EnchantmentLoadout original = EnchantmentLoadout.empty(
                        EnchantmentLoadout.EquipmentKind.ARMOR)
                .withLevel(UtilityEnchantmentCatalog.PROTECTION, 4);

        EnchantmentLoadout restored = ToolEnchantmentMetadataCodec.decode(
                ToolEnchantmentMetadataCodec.encode(original),
                EnchantmentLoadout.EquipmentKind.ARMOR);

        assertEquals(4, restored.levelOf(UtilityEnchantmentCatalog.PROTECTION));
        assertEquals(0.16, restored.magnitudeOf(UtilityEnchantmentCatalog.PROTECTION), 1.0e-9);
    }

    @Test
    void rejectsUnsupportedEquipmentKinds() {
        EnchantmentLoadout weapon = EnchantmentLoadout.empty(
                EnchantmentLoadout.EquipmentKind.WEAPON);
        assertThrows(IllegalArgumentException.class,
                () -> ToolEnchantmentMetadataCodec.encode(weapon));
        assertThrows(IllegalArgumentException.class,
                () -> ToolEnchantmentMetadataCodec.decode(
                        new BsonDocument(), EnchantmentLoadout.EquipmentKind.WEAPON));
    }

    @Test
    void rejectsMetadataForDifferentEquipmentKind() {
        BsonDocument encoded = ToolEnchantmentMetadataCodec.encode(
                EnchantmentLoadout.empty(EnchantmentLoadout.EquipmentKind.MINING_TOOL)
                        .withLevel(UtilityEnchantmentCatalog.PROSPECTOR, 1));

        assertThrows(IllegalArgumentException.class, () ->
                ToolEnchantmentMetadataCodec.decode(
                        encoded, EnchantmentLoadout.EquipmentKind.DURABLE_TOOL));
    }

    @Test
    void rejectsUnknownEnchantmentIdsAndInvalidLevels() {
        BsonDocument unknownId = new BsonDocument()
                .append("Version", new BsonInt32(1))
                .append("EquipmentKind", new BsonString("MINING_TOOL"))
                .append("Levels", new BsonDocument("frontier:unknown", new BsonInt32(1)));
        BsonDocument invalidLevel = new BsonDocument()
                .append("Version", new BsonInt32(1))
                .append("EquipmentKind", new BsonString("MINING_TOOL"))
                .append("Levels", new BsonDocument(
                        UtilityEnchantmentCatalog.EFFICIENT_MINING, new BsonInt32(3)));

        assertThrows(IllegalArgumentException.class, () ->
                ToolEnchantmentMetadataCodec.decode(
                        unknownId, EnchantmentLoadout.EquipmentKind.MINING_TOOL));
        assertThrows(IllegalArgumentException.class, () ->
                ToolEnchantmentMetadataCodec.decode(
                        invalidLevel, EnchantmentLoadout.EquipmentKind.MINING_TOOL));
    }

    @Test
    void rejectsUnsupportedSchemaVersionsAndMalformedFields() {
        BsonDocument unsupportedVersion = new BsonDocument()
                .append("Version", new BsonInt32(99))
                .append("EquipmentKind", new BsonString("MINING_TOOL"))
                .append("Levels", new BsonDocument());
        BsonDocument missingLevels = new BsonDocument()
                .append("Version", new BsonInt32(1))
                .append("EquipmentKind", new BsonString("MINING_TOOL"));

        assertThrows(IllegalArgumentException.class, () ->
                ToolEnchantmentMetadataCodec.decode(
                        unsupportedVersion, EnchantmentLoadout.EquipmentKind.MINING_TOOL));
        assertThrows(IllegalArgumentException.class, () ->
                ToolEnchantmentMetadataCodec.decode(
                        missingLevels, EnchantmentLoadout.EquipmentKind.MINING_TOOL));
    }

    @Test
    void rejectsNonIntegerLevelEntries() {
        BsonDocument malformed = new BsonDocument()
                .append("Version", new BsonInt32(1))
                .append("EquipmentKind", new BsonString("MINING_TOOL"))
                .append("Levels", new BsonDocument(
                        UtilityEnchantmentCatalog.EFFICIENT_MINING, new BsonString("two")));

        assertThrows(IllegalArgumentException.class, () ->
                ToolEnchantmentMetadataCodec.decode(
                        malformed, EnchantmentLoadout.EquipmentKind.MINING_TOOL));
    }
}
