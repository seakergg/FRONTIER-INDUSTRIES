package dev.seakergg.frontierindustries.mechanical.enchanting;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import java.util.Objects;

/**
 * Reads and writes Frontier tool enchantments in native ItemStack metadata.
 *
 * Only mining and durable tools are handled here. This adapter deliberately
 * rejects other equipment kinds; it does not implement combat-item behavior.
 */
public final class ToolEnchantmentItemMetadata {
    public static final String METADATA_KEY = "FrontierToolEnchantments";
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

        return stack.withMetadata(
                METADATA_KEY, Codec.BSON_DOCUMENT, ToolEnchantmentMetadataCodec.encode(loadout));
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

        return ToolEnchantmentMetadataCodec.decode(
                stack.getFromMetadataOrNull(METADATA_KEY, Codec.BSON_DOCUMENT), expectedKind);
    }

    private static void requireToolKind(EnchantmentLoadout.EquipmentKind kind) {
        if (kind != EnchantmentLoadout.EquipmentKind.MINING_TOOL
                && kind != EnchantmentLoadout.EquipmentKind.DURABLE_TOOL) {
            throw new IllegalArgumentException("Only mining and durable tools are supported by this metadata adapter.");
        }
    }
}
