package dev.seakergg.frontierindustries.mechanical.enchanting;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Immutable, validated enchantment selection for one equipment item.
 *
 * This is the domain model used by the future item-component adapter. It does
 * not itself read or mutate Hytale inventory stacks.
 */
public final class EnchantmentLoadout {
    public enum EquipmentKind {
        MINING_TOOL(UtilityEnchantmentCatalog.SetKind.MINING_TOOLS),
        DURABLE_TOOL(UtilityEnchantmentCatalog.SetKind.DURABLE_TOOLS),
        WEAPON(UtilityEnchantmentCatalog.SetKind.WEAPONS),\n        ARMOR(UtilityEnchantmentCatalog.SetKind.ARMOR);

        private final UtilityEnchantmentCatalog.SetKind catalogSet;

        EquipmentKind(UtilityEnchantmentCatalog.SetKind catalogSet) {
            this.catalogSet = catalogSet;
        }

        public UtilityEnchantmentCatalog.SetKind catalogSet() {
            return catalogSet;
        }
    }

    private final EquipmentKind equipmentKind;
    private final Map<String, Integer> levels;

    private EnchantmentLoadout(EquipmentKind equipmentKind, Map<String, Integer> levels) {
        this.equipmentKind = Objects.requireNonNull(equipmentKind, "equipmentKind");
        Objects.requireNonNull(levels, "levels");

        TreeMap<String, Integer> validated = new TreeMap<>();
        for (Map.Entry<String, Integer> entry : levels.entrySet()) {
            String id = entry.getKey();
            Integer level = entry.getValue();
            UtilityEnchantmentCatalog.Definition definition = UtilityEnchantmentCatalog.find(id)
                    .orElseThrow(() -> new IllegalArgumentException("Unknown enchantment: " + id));
            if (level == null || level < 1 || level > definition.maxLevel()) {
                throw new IllegalArgumentException("Invalid level for enchantment: " + id);
            }
            if (definition.applicableSet() != equipmentKind.catalogSet()) {
                throw new IllegalArgumentException(
                        definition.displayName() + " cannot be applied to " + equipmentKind + ".");
            }
            validated.put(id, level);
        }
        this.levels = Collections.unmodifiableMap(validated);
    }

    public static EnchantmentLoadout empty(EquipmentKind equipmentKind) {
        return new EnchantmentLoadout(equipmentKind, Map.of());
    }

    /** Restores a validated snapshot produced by a persistence adapter. */
    public static EnchantmentLoadout fromSnapshot(EquipmentKind equipmentKind, Map<String, Integer> levels) {
        return new EnchantmentLoadout(equipmentKind, levels);
    }

    /** Returns a new loadout with the requested enchantment level. */
    public EnchantmentLoadout withLevel(String enchantmentId, int level) {
        UtilityEnchantmentCatalog.Definition definition = UtilityEnchantmentCatalog.find(enchantmentId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown enchantment: " + enchantmentId));
        if (level < 1 || level > definition.maxLevel()) {
            throw new IllegalArgumentException("Level is outside the supported range.");
        }
        if (definition.applicableSet() != equipmentKind.catalogSet()) {
            throw new IllegalArgumentException(
                    definition.displayName() + " cannot be applied to " + equipmentKind + ".");
        }
        TreeMap<String, Integer> updated = new TreeMap<>(levels);
        updated.put(enchantmentId, level);
        return new EnchantmentLoadout(equipmentKind, updated);
    }

    /** Returns a new loadout without the requested enchantment. */
    public EnchantmentLoadout without(String enchantmentId) {
        if (enchantmentId == null || enchantmentId.isBlank() || !levels.containsKey(enchantmentId)) {
            return this;
        }
        TreeMap<String, Integer> updated = new TreeMap<>(levels);
        updated.remove(enchantmentId);
        return new EnchantmentLoadout(equipmentKind, updated);
    }

    public int levelOf(String enchantmentId) {
        return levels.getOrDefault(enchantmentId, 0);
    }

    public double magnitudeOf(String enchantmentId) {
        int level = levelOf(enchantmentId);
        return level == 0 ? 0.0 : UtilityEnchantmentCatalog.magnitude(enchantmentId, level);
    }

    public EquipmentKind equipmentKind() {
        return equipmentKind;
    }

    /** Immutable, stable-ID keyed snapshot suitable for a persistence adapter. */
    public Map<String, Integer> levels() {
        return levels;
    }

    public boolean isEmpty() {
        return levels.isEmpty();
    }
}
