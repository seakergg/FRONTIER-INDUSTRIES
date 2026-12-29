package dev.seakergg.frontierindustries.mechanical.processing;

/**
 * Balanced, server-independent rules for thermal fan processing and reusable
 * red-crystal boiler catalysts. Runtime adapters must validate fluid/item assets
 * before enabling a mode or accepting a catalyst.
 */
public final class ThermalProcessingProfile {
    private ThermalProcessingProfile() {
    }

    public enum FanMode {
        FIRE("Fluid_Fire_Essence", 1.0, 0.0),
        LAVA(null, 2.0, 0.0),
        ICE("Fluid_Ice_Essence", 0.0, 1.0);

        private final String fluidId;
        private final double heatMultiplier;
        private final double coolingMultiplier;

        FanMode(String fluidId, double heatMultiplier, double coolingMultiplier) {
            this.fluidId = fluidId;
            this.heatMultiplier = heatMultiplier;
            this.coolingMultiplier = coolingMultiplier;
        }

        /**
         * Null means the Hytale 0.9.0 lava fluid identifier is not yet verified.
         * Never substitute Fire Essence for lava.
         */
        public String fluidId() {
            return fluidId;
        }

        public boolean hasVerifiedFluidAsset() {
            return fluidId != null;
        }

        public double heatMultiplier() {
            return heatMultiplier;
        }

        public double coolingMultiplier() {
            return coolingMultiplier;
        }

        /** Positive values heat; negative values cool. */
        public double signedThermalEffect(double baseEffect) {
            if (!Double.isFinite(baseEffect) || baseEffect < 0.0) {
                throw new IllegalArgumentException("Base effect must be finite and non-negative.");
            }
            return baseEffect * (heatMultiplier - coolingMultiplier);
        }
    }

    /**
     * Crystal size scales the boiler's supported heat output, not its lifetime.
     * A valid crystal is a permanent catalyst and is never consumed per tick.
     */
    public enum RedCrystalSize {
        SMALL("Frontier_Red_Crystal_Small", 1.0),
        MEDIUM("Frontier_Red_Crystal_Medium", 2.0),
        LARGE("Frontier_Red_Crystal_Large", 4.0);

        private final String itemId;
        private final double outputMultiplier;

        RedCrystalSize(String itemId, double outputMultiplier) {
            this.itemId = itemId;
            this.outputMultiplier = outputMultiplier;
        }

        public String itemId() {
            return itemId;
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
