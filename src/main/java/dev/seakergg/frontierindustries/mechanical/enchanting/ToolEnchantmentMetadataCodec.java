package dev.seakergg.frontierindustries.mechanical.enchanting;

import org.bson.BsonDocument;
import org.bson.BsonInt32;
import org.bson.BsonString;
import org.bson.BsonValue;

import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Pure BSON serializer for Frontier tool enchantment snapshots.
 *
 * Kept independent of ItemStack so schema validation can be unit-tested
 * without bootstrapping Hytale's server item registry.
 */
public final class ToolEnchantmentMetadataCodec {
    public static final int SCHEMA_VERSION = 1;

    private ToolEnchantmentMetadataCodec() {
    }

    public static BsonDocument encode(EnchantmentLoadout loadout) {
        Objects.requireNonNull(loadout, "loadout");
        requireSupportedKind(loadout.equipmentKind());

        BsonDocument levels = new BsonDocument();
        for (Map.Entry<String, Integer> entry : loadout.levels().entrySet()) {
            levels.put(entry.getKey(), new BsonInt32(entry.getValue()));
        }
        return new BsonDocument()
                .append("Version", new BsonInt32(SCHEMA_VERSION))
                .append("EquipmentKind", new BsonString(loadout.equipmentKind().name()))
                .append("Levels", levels);
    }

    public static EnchantmentLoadout decode(
            BsonDocument payload, EnchantmentLoadout.EquipmentKind expectedKind) {
        Objects.requireNonNull(expectedKind, "expectedKind");
        requireSupportedKind(expectedKind);
        if (payload == null) {
            return EnchantmentLoadout.empty(expectedKind);
        }

        BsonValue version = payload.get("Version");
        if (version == null || !version.isInt32()
                || version.asInt32().getValue() != SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported or malformed tool-enchantment metadata version.");
        }

        BsonValue equipmentKind = payload.get("EquipmentKind");
        if (equipmentKind == null || !equipmentKind.isString()
                || !expectedKind.name().equals(equipmentKind.asString().getValue())) {
            throw new IllegalArgumentException(
                    "Tool-enchantment metadata does not match the expected equipment kind.");
        }

        BsonValue storedLevelsValue = payload.get("Levels");
        if (storedLevelsValue == null || !storedLevelsValue.isDocument()) {
            throw new IllegalArgumentException("Tool-enchantment metadata has no valid level map.");
        }

        BsonDocument storedLevels = storedLevelsValue.asDocument();
        TreeMap<String, Integer> levels = new TreeMap<>();
        for (Map.Entry<String, BsonValue> entry : storedLevels.entrySet()) {
            if (entry.getKey() == null || entry.getKey().isBlank()
                    || entry.getValue() == null || !entry.getValue().isInt32()) {
                throw new IllegalArgumentException(
                        "Tool-enchantment metadata contains an invalid level entry.");
            }
            levels.put(entry.getKey(), entry.getValue().asInt32().getValue());
        }
        return EnchantmentLoadout.fromSnapshot(expectedKind, levels);
    }

    private static void requireSupportedKind(EnchantmentLoadout.EquipmentKind kind) {
        if (kind != EnchantmentLoadout.EquipmentKind.MINING_TOOL
                && kind != EnchantmentLoadout.EquipmentKind.DURABLE_TOOL
                && kind != EnchantmentLoadout.EquipmentKind.ARMOR) {
            throw new IllegalArgumentException(
                    "Only mining tools, durable tools and armor are supported by this metadata codec.");
        }
    }
}
