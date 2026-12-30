package dev.seakergg.frontierindustries.mechanical.enchanting;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.server.core.inventory.ItemStack;

import java.util.Objects;

/** Native ItemStack metadata adapter for armor-only enchantments. */
public final class ArmorEnchantmentItemMetadata {
    public static final String METADATA_KEY = "FrontierArmorEnchantments";

    private ArmorEnchantmentItemMetadata() {
    }

    /** Returns a new single-item stack with the validated armor enchantments. */
    public static ItemStack write(ItemStack stack, EnchantmentLoadout loadout) {
        Objects.requireNonNull(stack, "stack");
        Objects.requireNonNull(loadout, "loadout");
        if (stack.getQuantity() != 1) {
            throw new IllegalArgumentException("Armor enchantments require a single-item stack.");
        }
        requireArmor(loadout.equipmentKind());
        return stack.withMetadata(
                METADATA_KEY, Codec.BSON_DOCUMENT, ToolEnchantmentMetadataCodec.encode(loadout));
    }

    /** Missing metadata produces an empty armor loadout. */
    public static EnchantmentLoadout read(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        return ToolEnchantmentMetadataCodec.decode(
                stack.getFromMetadataOrNull(METADATA_KEY, Codec.BSON_DOCUMENT),
                EnchantmentLoadout.EquipmentKind.ARMOR);
    }

    private static void requireArmor(EnchantmentLoadout.EquipmentKind kind) {
        if (kind != EnchantmentLoadout.EquipmentKind.ARMOR) {
            throw new IllegalArgumentException("Armor metadata only accepts armor enchantments.");
        }
    }
}
