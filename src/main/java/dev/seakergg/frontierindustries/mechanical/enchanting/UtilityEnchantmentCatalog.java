package dev.seakergg.frontierindustries.mechanical.enchanting;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Canonical definitions and deterministic level scaling for Frontier utility
 * enchantments. This catalog deliberately contains no Hytale item mutation:
 * the 0.9.0 item-component/application hook is kept in a separate adapter.
 */
public final class UtilityEnchantmentCatalog {
    public static final String EFFICIENT_MINING = "frontier:efficient_mining";
    public static final String DURABILITY = "frontier:durability";
    public static final String PROSPECTOR = "frontier:prospector";

    private static final Map<String, Definition> DEFINITIONS = Map.of(
            EFFICIENT_MINING, new Definition(
                    EFFICIENT_MINING, "Efficient Mining", 2,
                    SetKind.MINING_TOOLS, 0.08, 0.16,
                    "Reduces eligible block-break work by 8% per level."),
            DURABILITY, new Definition(
                    DURABILITY, "Durability", 2,
                    SetKind.DURABLE_TOOLS, 0.15, 0.30,
                    "Reduces eligible durability consumption by 15% per level."),
            PROSPECTOR, new Definition(
                    PROSPECTOR, "Prospector", 2,
                    SetKind.MINING_TOOLS, 0.05, 0.10,
                    "Adds a 5% chance per level to reveal an eligible bonus resource.")
    );

    private UtilityEnchantmentCatalog() { }

    public static List<Definition> all() {
        return DEFINITIONS.values().stream()
                .sorted((a, b) -> a.id().compareTo(b.id()))
                .toList();
    }

    public static Optional<Definition> find(String id) {
        if (id == null || id.isBlank()) return Optional.empty();
        return Optional.ofNullable(DEFINITIONS.get(id));
    }

    public static double magnitude(String id, int level) {
        Definition definition = find(id)
                .orElseThrow(() -> new IllegalArgumentException("Unknown enchantment: " + id));
        if (level < 1 || level > definition.maxLevel()) {
            throw new IllegalArgumentException("Level is outside the supported range.");
        }
        return definition.magnitudePerLevel() * level;
    }

    public enum SetKind {
        MINING_TOOLS,
        DURABLE_TOOLS
    }

    public record Definition(
            String id,
            String displayName,
            int maxLevel,
            SetKind applicableSet,
            double magnitudePerLevel,
            double maxMagnitude,
            String description
    ) {
        public Definition {
            if (id == null || id.isBlank()) throw new IllegalArgumentException("id is required");
            if (displayName == null || displayName.isBlank()) {
                throw new IllegalArgumentException("displayName is required");
            }
            if (maxLevel < 1) throw new IllegalArgumentException("maxLevel must be positive");
            Objects.requireNonNull(applicableSet, "applicableSet");
            if (!Double.isFinite(magnitudePerLevel) || magnitudePerLevel <= 0.0) {
                throw new IllegalArgumentException("magnitudePerLevel must be finite and positive");
            }
            if (!Double.isFinite(maxMagnitude) || maxMagnitude <= 0.0
                    || Math.abs(magnitudePerLevel * maxLevel - maxMagnitude) > 1.0e-9) {
                throw new IllegalArgumentException("maxMagnitude must match the maximum level");
            }
            if (description == null || description.isBlank()) {
                throw new IllegalArgumentException("description is required");
            }
        }
    }
}
