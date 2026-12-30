package dev.seakergg.frontierindustries.mechanical.enchanting;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ArmorEnchantmentEffectsTest {
    @Test
    void protectionReducesEligibleIncomingDamageByFourPercentPerLevel() {
        EnchantmentLoadout armor = EnchantmentLoadout.empty(
                        EnchantmentLoadout.EquipmentKind.ARMOR)
                .withLevel(UtilityEnchantmentCatalog.PROTECTION, 3);

        assertEquals(0.88, ArmorEnchantmentEffects.incomingDamageMultiplier(armor), 1.0e-9);
    }

    @Test
    void protectionFourCapsAtSixteenPercentReduction() {
        EnchantmentLoadout armor = EnchantmentLoadout.empty(
                        EnchantmentLoadout.EquipmentKind.ARMOR)
                .withLevel(UtilityEnchantmentCatalog.PROTECTION, 4);

        assertEquals(0.84, ArmorEnchantmentEffects.incomingDamageMultiplier(armor), 1.0e-9);
    }

    @Test
    void unenchantedArmorDoesNotModifyDamage() {
        assertEquals(1.0, ArmorEnchantmentEffects.incomingDamageMultiplier(
                EnchantmentLoadout.empty(EnchantmentLoadout.EquipmentKind.ARMOR)), 1.0e-9);
    }

    @Test
    void rejectsNonArmorLoadouts() {
        assertThrows(IllegalArgumentException.class, () ->
                ArmorEnchantmentEffects.incomingDamageMultiplier(
                        EnchantmentLoadout.empty(EnchantmentLoadout.EquipmentKind.MINING_TOOL)));
    }

    @Test
    void protectionCannotBeAppliedToTools() {
        assertThrows(IllegalArgumentException.class, () ->
                EnchantmentLoadout.empty(EnchantmentLoadout.EquipmentKind.MINING_TOOL)
                        .withLevel(UtilityEnchantmentCatalog.PROTECTION, 1));
    }
}
