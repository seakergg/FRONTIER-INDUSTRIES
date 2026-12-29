package dev.seakergg.frontierindustries.mechanical.runtime;

import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatValue;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;

/**
 * Stamina gate for a synchronized jetpack flight controller.
 * The flight controller must call beginFlight once and tickFlight while thrust is active.
 */
public final class JetpackStaminaController {
    private JetpackStaminaController() { }

    public static boolean beginFlight(EntityStatMap stats, StaminaSettings settings) {
        if (stats == null || settings == null) return false;
        int index = DefaultEntityStatTypes.getStamina();
        EntityStatValue value = stats.get(index);
        if (value == null) return false;
        double required = Math.max(settings.jetpackMinimumStartStamina(),
                settings.jetpackActivationCost());
        if (!StaminaPolicy.canSpend(value.get(), value.getMin(), required)) return false;
        if (settings.jetpackActivationCost() > 0.0) {
            stats.subtractStatValue(index, (float) settings.jetpackActivationCost());
        }
        return true;
    }

    /** Returns false when thrust must stop because stamina is exhausted. */
    public static boolean tickFlight(EntityStatMap stats, StaminaSettings settings, float deltaSeconds) {
        if (stats == null || settings == null) return false;
        double drain = StaminaPolicy.jetpackDrain(deltaSeconds, settings.jetpackDrainPerSecond());
        if (drain <= 0.0) return true;
        int index = DefaultEntityStatTypes.getStamina();
        EntityStatValue value = stats.get(index);
        if (value == null || !StaminaPolicy.canSpend(value.get(), value.getMin(), drain)) return false;
        stats.subtractStatValue(index, (float) drain);
        return true;
    }
}
