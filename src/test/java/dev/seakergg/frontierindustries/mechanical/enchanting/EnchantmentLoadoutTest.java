package dev.seakergg.frontierindustries.mechanical.enchanting;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class EnchantmentLoadoutTest {
    @Test
    void createsEmptyLoadoutsForEachEquipmentKind() {
        for (var kind : EnchantmentLoadout.EquipmentKind.values()) {
            var loadout = EnchantmentLoadout.empty(kind);
            assertEquals(kind, loadout.equipmentKind());
            assertTrue(loadout.isEmpty());
            assertTrue(loadout.levels().isEmpty());
        }
    }

    @Test
    void allowsAllThreeCombatEnchantmentsOnOneWeapon() {
        var loadout = EnchantmentLoadout.empty(EnchantmentLoadout.EquipmentKind.WEAPON)
                .withLevel(UtilityEnchantmentCatalog.SHARPNESS, 5)
                .withLevel(UtilityEnchantmentCatalog.FIRE_ASPECT, 2)
                .withLevel(UtilityEnchantmentCatalog.LOOTING, 3);

        assertEquals(5, loadout.levelOf(UtilityEnchantmentCatalog.SHARPNESS));
        assertEquals(2, loadout.levelOf(UtilityEnchantmentCatalog.FIRE_ASPECT));
        assertEquals(3, loadout.levelOf(UtilityEnchantmentCatalog.LOOTING));
        assertEquals(2.5, loadout.magnitudeOf(UtilityEnchantmentCatalog.SHARPNESS), 1.0e-9);
        assertEquals(8.0, loadout.magnitudeOf(UtilityEnchantmentCatalog.FIRE_ASPECT), 1.0e-9);
        assertEquals(0.30, loadout.magnitudeOf(UtilityEnchantmentCatalog.LOOTING), 1.0e-9);
    }

    @Test
    void rejectsEnchantmentsForTheWrongEquipmentKind() {
        var weapon = EnchantmentLoadout.empty(EnchantmentLoadout.EquipmentKind.WEAPON);
        var miningTool = EnchantmentLoadout.empty(EnchantmentLoadout.EquipmentKind.MINING_TOOL);
        var durableTool = EnchantmentLoadout.empty(EnchantmentLoadout.EquipmentKind.DURABLE_TOOL);

        assertThrows(IllegalArgumentException.class,
                () -> weapon.withLevel(UtilityEnchantmentCatalog.EFFICIENT_MINING, 1));
        assertThrows(IllegalArgumentException.class,
                () -> miningTool.withLevel(UtilityEnchantmentCatalog.SHARPNESS, 1));
        assertThrows(IllegalArgumentException.class,
                () -> durableTool.withLevel(UtilityEnchantmentCatalog.PROSPECTOR, 1));
    }

    @Test
    void rejectsUnknownIdsAndOutOfRangeLevels() {
        var weapon = EnchantmentLoadout.empty(EnchantmentLoadout.EquipmentKind.WEAPON);
        assertThrows(IllegalArgumentException.class,
                () -> weapon.withLevel("frontier:unknown", 1));
        assertThrows(IllegalArgumentException.class,
                () -> weapon.withLevel(UtilityEnchantmentCatalog.SHARPNESS, 0));
        assertThrows(IllegalArgumentException.class,
                () -> weapon.withLevel(UtilityEnchantmentCatalog.SHARPNESS, 6));
        assertThrows(IllegalArgumentException.class,
                () -> weapon.withLevel(UtilityEnchantmentCatalog.FIRE_ASPECT, 3));
        assertThrows(IllegalArgumentException.class,
                () -> weapon.withLevel(UtilityEnchantmentCatalog.LOOTING, 4));
    }

    @Test
    void updatesAreImmutableAndReplaceExistingLevels() {
        var original = EnchantmentLoadout.empty(EnchantmentLoadout.EquipmentKind.WEAPON);
        var levelOne = original.withLevel(UtilityEnchantmentCatalog.SHARPNESS, 1);
        var levelThree = levelOne.withLevel(UtilityEnchantmentCatalog.SHARPNESS, 3);

        assertTrue(original.isEmpty());
        assertEquals(1, levelOne.levelOf(UtilityEnchantmentCatalog.SHARPNESS));
        assertEquals(3, levelThree.levelOf(UtilityEnchantmentCatalog.SHARPNESS));
        assertNotSame(levelOne, levelThree);
    }

    @Test
    void removalIsSafeAndPreservesOtherEnchantments() {
        var loadout = EnchantmentLoadout.empty(EnchantmentLoadout.EquipmentKind.WEAPON)
                .withLevel(UtilityEnchantmentCatalog.SHARPNESS, 3)
                .withLevel(UtilityEnchantmentCatalog.LOOTING, 2);

        var updated = loadout.without(UtilityEnchantmentCatalog.SHARPNESS);
        assertEquals(0, updated.levelOf(UtilityEnchantmentCatalog.SHARPNESS));
        assertEquals(2, updated.levelOf(UtilityEnchantmentCatalog.LOOTING));
        assertEquals(3, loadout.levelOf(UtilityEnchantmentCatalog.SHARPNESS));
        assertSame(updated, updated.without("frontier:missing"));
    }

    @Test
    void constructorRejectsInvalidPersistedSnapshots() {
        assertThrows(IllegalArgumentException.class, () ->
                EnchantmentLoadout.fromSnapshot(EnchantmentLoadout.EquipmentKind.WEAPON,
                        Map.of(UtilityEnchantmentCatalog.SHARPNESS, 0)));
        assertThrows(IllegalArgumentException.class, () ->
                EnchantmentLoadout.fromSnapshot(EnchantmentLoadout.EquipmentKind.WEAPON,
                        Map.of("frontier:missing", 1)));
        assertThrows(IllegalArgumentException.class, () ->
                EnchantmentLoadout.fromSnapshot(EnchantmentLoadout.EquipmentKind.WEAPON,
                        Map.of(UtilityEnchantmentCatalog.EFFICIENT_MINING, 1)));
    }

    @Test
    void exposesAnImmutableSnapshot() {
        var loadout = EnchantmentLoadout.empty(EnchantmentLoadout.EquipmentKind.WEAPON)
                .withLevel(UtilityEnchantmentCatalog.SHARPNESS, 2);
        assertThrows(UnsupportedOperationException.class,
                () -> loadout.levels().put(UtilityEnchantmentCatalog.LOOTING, 1));
    }

    @Test
    void missingEnchantmentsHaveZeroMagnitude() {
        var loadout = EnchantmentLoadout.empty(EnchantmentLoadout.EquipmentKind.WEAPON);
        assertEquals(0.0, loadout.magnitudeOf(UtilityEnchantmentCatalog.SHARPNESS));
    }
}
