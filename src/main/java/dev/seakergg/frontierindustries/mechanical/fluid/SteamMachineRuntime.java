package dev.seakergg.frontierindustries.mechanical.fluid;

/** Abstract, game-balanced steam conversion and consumption rules for Foundation machines. */
public final class SteamMachineRuntime {
    public static final String WATER_FLUID_ID = "Fluid_Water";
    public static final String STEAM_FLUID_ID = "Fluid_Steam";
    public static final double ENGINE_RATED_RPM = 24.0;
    public static final double ENGINE_STEAM_CONSUMPTION_PER_SECOND = 2.5;

    private SteamMachineRuntime() {
    }

    /** Steam fullness is the normalized source strength for the in-game steam engine. */
    public static double engineSourceStrength(String fluidId, double volume, double capacity) {
        if (!STEAM_FLUID_ID.equals(fluidId)
                || !Double.isFinite(volume) || !Double.isFinite(capacity)
                || volume <= 0.0 || capacity <= 0.0) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, volume / capacity));
    }

    /** Returns the bounded amount of game-steam consumed during one server tick. */
    public static double engineSteamConsumption(double outputRpm, double deltaSeconds) {
        if (!Double.isFinite(outputRpm) || !Double.isFinite(deltaSeconds)
                || outputRpm <= 0.0 || deltaSeconds <= 0.0) {
            return 0.0;
        }
        double throttle = Math.max(0.0, Math.min(1.0, outputRpm / ENGINE_RATED_RPM));
        double accountedDelta = Math.min(deltaSeconds, 0.25);
        return ENGINE_STEAM_CONSUMPTION_PER_SECOND * throttle * accountedDelta;
    }

    public static boolean boilerMayConvert(
            boolean enabled, boolean powered, boolean overloaded,
            String fluidId, double volume) {
        return enabled && powered && !overloaded
                && WATER_FLUID_ID.equals(fluidId)
                && Double.isFinite(volume) && volume > 0.0;
    }
}
