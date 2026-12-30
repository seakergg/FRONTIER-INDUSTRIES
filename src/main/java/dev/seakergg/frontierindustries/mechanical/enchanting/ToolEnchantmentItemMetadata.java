package dev.seakergg.frontierindustries.mechanical.enchanting;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import org.bson.BsonDocument;
import org.bson.BsonInt32;
import org.bson.BsonString;

import java.util.Map;
import java.util.Objects;

/**
 * Reads and writes Frontier tool enchantments in native ItemStack metadata.
 *
 * Only mining and durable tools are handled here. This adapter deliberately
 * rejects other equipment kinds; it does not implement combat-item behavior.
 */
public final class ToolEnchantmentItemMetadata {
    public static final String METADATA_KEY = "FrontierToolEnchantments";
    private static final int SCHEMA_VERSION = 1;

    private ToolEnchantmentItemMetadata() {
    }

    /**
     * Returns a new single-item stack with a validated tool-enchantment snapshot.
     * The input stack is never mutated.
     */
    public static ItemStack write(ItemStack stack, EnchantmentLoadout loadout) {
        Objects.requireNonNull(stack, "stack");
        Objects.requireNonNull(loadout, "loadout");
        if (stack.getQuantity() != 1) {
            throw new IllegalArgumentException("Tool enchantments require a single-item stack.");
        }
        requireToolKind(loadout.equipmentKind());

        BsonDocument levels = new BsonDocument();
        for (Map.Entry<String, Integer> entry : loadout.levels().entrySet()) {
            levels.put(entry.getKey(), new BsonInt32(entry.getValue()));
        }

        BsonDocument payload = new BsonDocument()
                .append("Version", new BsonInt32(SCHEMA_VERSION))
                .append("EquipmentKind", new BsonString(loadout.equipmentKind().name()))
                .append("Levels", levels);
        return stack.withMetadata(METADATA_KEY, Codec.BSON_DOCUMENT, payload);
    }

    /**
     * Restores tool enchantments from native item metadata.
     * Missing metadata is treated as an unenchanted item; malformed or
     * incompatible metadata is rejected rather than silently discarded.
     */
    public static EnchantmentLoadout read(
            ItemStack stack, EnchantmentLoadout.EquipmentKind expectedKind) {
        Objects.requireNonNull(stack, "stack");
        Objects.requireNonNull(expectedKind, "expectedKind");
        requireToolKind(expectedKind);

        BsonDocument payload = stack.getFromMetadataOrNull(METADATA_KEY, Codec.BSON_DOCUMENT);
        if (payload == null) {
            return EnchantmentLoadout.empty(expectedKind);
        }

        if (!payload.containsKey("Version") || !payload.get("Version").isInt32()
                || payload.getInt32("Version").getValue() != SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported or malformed tool-enchantment metadata version.");
        }
        if (!payload.containsKey("EquipmentKind") || !payload.get("EquipmentKind").isString()
                || !expectedKind.name().equals(payload.getString("EquipmentKind").getValue())) {
            throw new IllegalArgumentException("Tool-enchantment metadata does not match the expected equipment kind.");
        }
        if (!payload.containsKey("Levels") || !payload.get("Levels").isDocument()) {
            throw new IllegalArgumentException("Tool-enchantment metadata has no valid level map.");
        }

        BsonDocument storedLevels = payload.getDocument("Levels");
        java.util.TreeMap<String, Integer> levels = new java.util.TreeMap<>();
        for (Map.Entry<String, org.bson.BsonValue> entry : storedLevels.entrySet()) {
            if (entry.getKey() == null || entry.getKey().isBlank()
                    || entry.getValue() == null || !entry.getValue().isInt32()) {
                throw new IllegalArgumentException("Tool-enchantment metadata contains an invalid level entry.");
            }
            levels.put(entry.getKey(), entry.getValue().asInt32().getValue());
        }
        return EnchantmentLoadout.fromSnapshot(expectedKind, levels);
    }

    private static void requireToolKind(EnchantmentLoadout.EquipmentKind kind) {
        if (kind != EnchantmentLoadout.EquipmentKind.MINING_TOOL
                && kind != EnchantmentLoadout.EquipmentKind.DURABLE_TOOL) {
            throw new IllegalArgumentException("Only mining and durable tools are supported by this metadata adapter.");
        }
    }
}
