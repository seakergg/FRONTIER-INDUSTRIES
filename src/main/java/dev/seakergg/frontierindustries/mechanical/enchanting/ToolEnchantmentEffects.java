package dev.seakergg.frontierindustries.mechanical.enchanting;

import java.util.Objects;

/**
 * Deterministic gameplay modifiers for Frontier mining and durable tools.
 *
 * This class calculates effects only. A server event system must apply these
 * values at the appropriate Hytale 0.9.0 mining/durability hooks.
 */
public final class ToolEnchantmentEffects {
    private ToolEnchantmentEffects() {
    }

    /** Remaining mining work after Efficient Mining has been applied. */
    public static double miningWorkMultiplier(EnchantmentLoadout loadout) {
        requireKind(loadout, EnchantmentLoadout.EquipmentKind.MINING_TOOL);
        return 1.0 - loadout.magnitudeOf(UtilityEnchantmentCatalog.EFFICIENT_MINING);
    }

    /** Remaining durability cost after Durability has been applied. */
    public static double durabilityConsumptionMultiplier(EnchantmentLoadout loadout) {
        requireKind(loadout, EnchantmentLoadout.EquipmentKind.DURABLE_TOOL);
        return 1.0 - loadout.magnitudeOf(UtilityEnchantmentCatalog.DURABILITY);
    }

    /** Chance in [0, 1] to discover an eligible Prospector bonus resource. */
    public static double bonusResourceDiscoveryChance(EnchantmentLoadout loadout) {
        requireKind(loadout, EnchantmentLoadout.EquipmentKind.MINING_TOOL);
        return loadout.magnitudeOf(UtilityEnchantmentCatalog.PROSPECTOR);
    }

    /**
     * Evaluates an externally supplied uniform sample. Keeping randomness
     * outside this class makes the policy deterministic and easy to test.
     */
    public static boolean discoversBonusResource(EnchantmentLoadout loadout, double sample) {
        if (!Double.isFinite(sample) || sample < 0.0 || sample >= 1.0) {
            throw new IllegalArgumentException("sample must be finite and in [0, 1).");
        }
        return sample < bonusResourceDiscoveryChance(loadout);
    }

    private static void requireKind(
            EnchantmentLoadout loadout, EnchantmentLoadout.EquipmentKind expectedKind) {
        Objects.requireNonNull(loadout, "loadout");
        if (loadout.equipmentKind() != expectedKind) {
            throw new IllegalArgumentException(
                    "Expected " + expectedKind + " enchantments but received " + loadout.equipmentKind() + ".");
        }
    }
}
