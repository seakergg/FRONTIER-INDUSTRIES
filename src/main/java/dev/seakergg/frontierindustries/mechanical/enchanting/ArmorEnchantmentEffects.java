package dev.seakergg.frontierindustries.mechanical.enchanting;

import java.util.Objects;

/** Deterministic defensive modifiers for enchanted armor. */
public final class ArmorEnchantmentEffects {
    private ArmorEnchantmentEffects() {
    }

    /** Remaining eligible incoming damage after Protection is applied. */
    public static double incomingDamageMultiplier(EnchantmentLoadout loadout) {
        Objects.requireNonNull(loadout, "loadout");
        if (loadout.equipmentKind() != EnchantmentLoadout.EquipmentKind.ARMOR) {
            throw new IllegalArgumentException("Protection requires an armor enchantment loadout.");
        }
        return 1.0 - loadout.magnitudeOf(UtilityEnchantmentCatalog.PROTECTION);
    }
}
