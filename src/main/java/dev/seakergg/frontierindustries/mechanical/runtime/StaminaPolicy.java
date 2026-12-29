package dev.seakergg.frontierindustries.mechanical.runtime;

/** Pure stamina rules used by player interactions and the jetpack runtime adapter. */
public final class StaminaPolicy {
    private StaminaPolicy() { }

    public static boolean canSpend(double current, double minimum, double cost) {
        return Double.isFinite(current) && Double.isFinite(minimum) && Double.isFinite(cost)
                && cost >= 0.0 && current >= minimum && current - minimum + 1.0e-6 >= cost;
    }

    public static double jetpackDrain(double deltaSeconds, double drainPerSecond) {
        if (!Double.isFinite(deltaSeconds) || !Double.isFinite(drainPerSecond)
                || deltaSeconds <= 0.0 || drainPerSecond < 0.0) return 0.0;
        return Math.min(1.0, deltaSeconds) * drainPerSecond;
    }
}
