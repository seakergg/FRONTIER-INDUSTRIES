package dev.seakergg.frontierindustries.mechanical.processing;

/**
 * Balanced, server-independent rules for thermal fan processing and reusable
 * red-crystal boiler catalysts. Runtime adapters must validate the matching
 * fluid/item assets before enabling a recipe.
 */
public final class ThermalProcessingProfile {
    private ThermalProcessingProfile() {
    }

    public enum FanMode {
        FIRE(1.0, 0.0),
        LAVA(2.0, 0.0),
        ICE(0.0, 1.0);

        private final double heatMultiplier;
        private final double coolingMultiplier;

        FanMode(double heatMultiplier, double coolingMultiplier) {
            this.heatMultiplier = heatMultiplier;
            this.coolingMultiplier = coolingMultiplier;
        }

        public double heatMultiplier() {
            return heatMultiplier;
        }

        public double coolingMultiplier() {
            return coolingMultiplier;
        }
    }

    /**
     * Crystal size scales the boiler's supported heat output, not its lifetime.
     * A valid crystal is a permanent catalyst and is never consumed per tick.
     */
    public enum RedCrystalSize {
        SMALL(1.0),
        MEDIUM(2.0),
        LARGE(4.0);

        private final double outputMultiplier;

        RedCrystalSize(double outputMultiplier) {
            this.outputMultiplier = outputMultiplier;
        }

        public double outputMultiplier() {
            return outputMultiplier;
        }
    }

    public static double calculateThermalOutput(
            FanMode mode, RedCrystalSize crystalSize, double baseOutput) {
        if (mode == null || crystalSize == null) {
            throw new IllegalArgumentException("Thermal mode and crystal size are required.");
        }
        if (!Double.isFinite(baseOutput) || baseOutput < 0.0) {
            throw new IllegalArgumentException("Base output must be finite and non-negative.");
        }
        return baseOutput * crystalSize.outputMultiplier()
                * Math.max(mode.heatMultiplier(), mode.coolingMultiplier());
    }

    public static boolean consumesCrystalDuringOperation() {
        return false;
    }
}
