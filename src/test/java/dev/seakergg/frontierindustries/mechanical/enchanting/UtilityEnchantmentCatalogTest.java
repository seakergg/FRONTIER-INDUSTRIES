package dev.seakergg.frontierindustries.mechanical.enchanting;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UtilityEnchantmentCatalogTest {
    @Test
    void exposesOnlyTheThreePlannedUtilityEnchantments() {
        assertEquals(3, UtilityEnchantmentCatalog.all().size());
        assertTrue(UtilityEnchantmentCatalog.find(UtilityEnchantmentCatalog.EFFICIENT_MINING).isPresent());
        assertTrue(UtilityEnchantmentCatalog.find(UtilityEnchantmentCatalog.DURABILITY).isPresent());
        assertTrue(UtilityEnchantmentCatalog.find(UtilityEnchantmentCatalog.PROSPECTOR).isPresent());
        assertTrue(UtilityEnchantmentCatalog.find("frontier:sharpness").isEmpty());
    }

    @Test
    void appliesLinearLevelScalingWithinTheDeclaredMaximum() {
        assertEquals(0.08, UtilityEnchantmentCatalog.magnitude(
                UtilityEnchantmentCatalog.EFFICIENT_MINING, 1), 1.0e-9);
        assertEquals(0.16, UtilityEnchantmentCatalog.magnitude(
                UtilityEnchantmentCatalog.EFFICIENT_MINING, 2), 1.0e-9);
        assertEquals(0.30, UtilityEnchantmentCatalog.magnitude(
                UtilityEnchantmentCatalog.DURABILITY, 2), 1.0e-9);
        assertEquals(0.10, UtilityEnchantmentCatalog.magnitude(
                UtilityEnchantmentCatalog.PROSPECTOR, 2), 1.0e-9);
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
