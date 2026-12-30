package dev.seakergg.frontierindustries.mechanical.enchanting;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ToolEnchantmentEffectsTest {
    @Test
    void efficientMiningReducesRemainingWorkByItsConfiguredMagnitude() {
        EnchantmentLoadout loadout = EnchantmentLoadout.empty(
                        EnchantmentLoadout.EquipmentKind.MINING_TOOL)
                .withLevel(UtilityEnchantmentCatalog.EFFICIENT_MINING, 2);

        assertEquals(0.84, ToolEnchantmentEffects.miningWorkMultiplier(loadout), 1.0e-9);
    }

    @Test
    void durabilityEnchantmentReducesRemainingDurabilityCost() {
        EnchantmentLoadout loadout = EnchantmentLoadout.empty(
                        EnchantmentLoadout.EquipmentKind.DURABLE_TOOL)
                .withLevel(UtilityEnchantmentCatalog.DURABILITY, 2);

        assertEquals(0.70, ToolEnchantmentEffects.durabilityConsumptionMultiplier(loadout), 1.0e-9);
    }

    @Test
    void prospectorChanceUsesConfiguredPerLevelMagnitude() {
        EnchantmentLoadout loadout = EnchantmentLoadout.empty(
                        EnchantmentLoadout.EquipmentKind.MINING_TOOL)
                .withLevel(UtilityEnchantmentCatalog.PROSPECTOR, 2);

        assertEquals(0.10, ToolEnchantmentEffects.bonusResourceDiscoveryChance(loadout), 1.0e-9);
        assertTrue(ToolEnchantmentEffects.discoversBonusResource(loadout, 0.099));
        assertFalse(ToolEnchantmentEffects.discoversBonusResource(loadout, 0.10));
    }

    @Test
    void emptyLoadoutsHaveNoGameplayModifier() {
        assertEquals(1.0, ToolEnchantmentEffects.miningWorkMultiplier(
                EnchantmentLoadout.empty(EnchantmentLoadout.EquipmentKind.MINING_TOOL)), 1.0e-9);
        assertEquals(1.0, ToolEnchantmentEffects.durabilityConsumptionMultiplier(
                EnchantmentLoadout.empty(EnchantmentLoadout.EquipmentKind.DURABLE_TOOL)), 1.0e-9);
        assertEquals(0.0, ToolEnchantmentEffects.bonusResourceDiscoveryChance(
                EnchantmentLoadout.empty(EnchantmentLoadout.EquipmentKind.MINING_TOOL)), 1.0e-9);
    }

    @Test
    void rejectsWrongEquipmentKindsAndInvalidRandomSamples() {
        EnchantmentLoadout mining = EnchantmentLoadout.empty(
                EnchantmentLoadout.EquipmentKind.MINING_TOOL);
        EnchantmentLoadout durable = EnchantmentLoadout.empty(
                EnchantmentLoadout.EquipmentKind.DURABLE_TOOL);

        assertThrows(IllegalArgumentException.class,
                () -> ToolEnchantmentEffects.miningWorkMultiplier(durable));
        assertThrows(IllegalArgumentException.class,
                () -> ToolEnchantmentEffects.durabilityConsumptionMultiplier(mining));
        assertThrows(IllegalArgumentException.class,
                () -> ToolEnchantmentEffects.discoversBonusResource(mining, -0.01));
        assertThrows(IllegalArgumentException.class,
                () -> ToolEnchantmentEffects.discoversBonusResource(mining, 1.0));
        assertThrows(IllegalArgumentException.class,
                () -> ToolEnchantmentEffects.discoversBonusResource(mining, Double.NaN));
    }
}
