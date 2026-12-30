package dev.seakergg.frontierindustries.mechanical.enchanting;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UtilityEnchantmentCatalogTest {
    @Test
    void exposesThePlannedEnchantmentCatalog() {
        assertEquals(7, UtilityEnchantmentCatalog.all().size());
        assertTrue(UtilityEnchantmentCatalog.find(UtilityEnchantmentCatalog.EFFICIENT_MINING).isPresent());
        assertTrue(UtilityEnchantmentCatalog.find(UtilityEnchantmentCatalog.DURABILITY).isPresent());
        assertTrue(UtilityEnchantmentCatalog.find(UtilityEnchantmentCatalog.PROSPECTOR).isPresent());
        assertTrue(UtilityEnchantmentCatalog.find(UtilityEnchantmentCatalog.SHARPNESS).isPresent());
        assertTrue(UtilityEnchantmentCatalog.find(UtilityEnchantmentCatalog.FIRE_ASPECT).isPresent());
        assertTrue(UtilityEnchantmentCatalog.find(UtilityEnchantmentCatalog.LOOTING).isPresent());
        assertTrue(UtilityEnchantmentCatalog.find(UtilityEnchantmentCatalog.PROTECTION).isPresent());
        assertTrue(UtilityEnchantmentCatalog.find("frontier:missing").isEmpty());
    }

    @Test
    void appliesExpectedLevelScaling() {
        assertEquals(0.08, UtilityEnchantmentCatalog.magnitude(
                UtilityEnchantmentCatalog.EFFICIENT_MINING, 1), 1.0e-9);
        assertEquals(0.16, UtilityEnchantmentCatalog.magnitude(
                UtilityEnchantmentCatalog.EFFICIENT_MINING, 2), 1.0e-9);
        assertEquals(0.30, UtilityEnchantmentCatalog.magnitude(
                UtilityEnchantmentCatalog.DURABILITY, 2), 1.0e-9);
        assertEquals(0.10, UtilityEnchantmentCatalog.magnitude(
                UtilityEnchantmentCatalog.PROSPECTOR, 2), 1.0e-9);
        assertEquals(2.5, UtilityEnchantmentCatalog.magnitude(
                UtilityEnchantmentCatalog.SHARPNESS, 5), 1.0e-9);
        assertEquals(8.0, UtilityEnchantmentCatalog.magnitude(
                UtilityEnchantmentCatalog.FIRE_ASPECT, 2), 1.0e-9);
        assertEquals(0.30, UtilityEnchantmentCatalog.magnitude(
                UtilityEnchantmentCatalog.LOOTING, 3), 1.0e-9);
        assertEquals(0.16, UtilityEnchantmentCatalog.magnitude(
                UtilityEnchantmentCatalog.PROTECTION, 4), 1.0e-9);
    }

    @Test
    void combatEnchantmentsAreRestrictedToWeapons() {
        for (String id : new String[] {
                UtilityEnchantmentCatalog.SHARPNESS,
                UtilityEnchantmentCatalog.FIRE_ASPECT,
                UtilityEnchantmentCatalog.LOOTING
        }) {
            var definition = UtilityEnchantmentCatalog.find(id).orElseThrow();
            assertEquals(UtilityEnchantmentCatalog.SetKind.WEAPONS, definition.applicableSet());
        }
        assertEquals(5, UtilityEnchantmentCatalog.find(
                UtilityEnchantmentCatalog.SHARPNESS).orElseThrow().maxLevel());
        assertEquals(2, UtilityEnchantmentCatalog.find(
                UtilityEnchantmentCatalog.FIRE_ASPECT).orElseThrow().maxLevel());
        assertEquals(3, UtilityEnchantmentCatalog.find(
                UtilityEnchantmentCatalog.LOOTING).orElseThrow().maxLevel());
    }

    @Test
    void rejectsUnknownIdsAndUnsupportedLevels() {
        assertThrows(IllegalArgumentException.class,
                () -> UtilityEnchantmentCatalog.magnitude("frontier:missing", 1));
        assertThrows(IllegalArgumentException.class,
                () -> UtilityEnchantmentCatalog.magnitude(
                        UtilityEnchantmentCatalog.DURABILITY, 0));
        assertThrows(IllegalArgumentException.class,
                () -> UtilityEnchantmentCatalog.magnitude(
                        UtilityEnchantmentCatalog.DURABILITY, 3));
        assertThrows(IllegalArgumentException.class,
                () -> UtilityEnchantmentCatalog.magnitude(
                        UtilityEnchantmentCatalog.SHARPNESS, 6));
    }

    @Test
    void definitionsAreInternallyConsistent() {
        for (var definition : UtilityEnchantmentCatalog.all()) {
            assertEquals(definition.maxMagnitude(),
                    UtilityEnchantmentCatalog.magnitude(definition.id(), definition.maxLevel()),
                    1.0e-9);
            assertTrue(definition.description().length() > 10);
        }
    }
}
