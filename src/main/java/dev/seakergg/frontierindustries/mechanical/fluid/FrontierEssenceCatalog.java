package dev.seakergg.frontierindustries.mechanical.fluid;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Registered Frontier essence fluid identities and their intended gameplay roles. */
public final class FrontierEssenceCatalog {
    private FrontierEssenceCatalog() { }

    public static final List<Essence> ESSENCES = List.of(
            new Essence("Fluid_Stamina_Essence", "Stamina Essence", "#67D65A", Effect.STAMINA),
            new Essence("Fluid_HP_Essence", "Vital Essence", "#E34B56", Effect.HEALTH),
            new Essence("Fluid_Void_Essence", "Void Essence", "#7957C8", Effect.VOID),
            new Essence("Fluid_Life_Essence", "Life Essence", "#56CFA0", Effect.LIFE),
            new Essence("Fluid_Fire_Essence", "Fire Essence", "#F08A38", Effect.FIRE),
            new Essence("Fluid_Ice_Essence", "Ice Essence", "#70DDF2", Effect.ICE)
    );

    private static final Map<String, Essence> BY_ID = ESSENCES.stream()
            .collect(java.util.stream.Collectors.toUnmodifiableMap(Essence::fluidId, value -> value));

    public static Optional<Essence> find(String fluidId) {
        return Optional.ofNullable(BY_ID.get(fluidId));
    }

    public static boolean isEssence(String fluidId) {
        return fluidId != null && BY_ID.containsKey(fluidId);
    }

    public enum Effect { STAMINA, HEALTH, VOID, LIFE, FIRE, ICE }

    public record Essence(String fluidId, String displayName, String color, Effect effect) {
        public Essence {
            if (fluidId == null || fluidId.isBlank() || displayName == null || displayName.isBlank()
                    || color == null || !color.matches("#[0-9A-Fa-f]{6}") || effect == null) {
                throw new IllegalArgumentException("Invalid essence definition.");
            }
        }
    }
}
