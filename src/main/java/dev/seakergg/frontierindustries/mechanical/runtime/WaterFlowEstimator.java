package dev.seakergg.frontierindustries.mechanical.runtime;

/**
 * Conservative estimate of horizontal water flow from opposing fluid-level samples.
 *
 * Hytale exposes fluid IDs and levels through its world readers, but no public
 * per-cell flow-vector API. Equal-level standing water therefore produces no
 * power; only a measured level differential across an opposing pair is accepted.
 */
public final class WaterFlowEstimator {
    private WaterFlowEstimator() {
    }

    public record FluidReading(boolean loaded, int fluidId, int level) {
        public FluidReading {
            level = Math.max(0, level);
        }

        public static FluidReading unloaded() {
            return new FluidReading(false, -1, 0);
        }
    }

    public static double estimate(
            int waterFluidId,
            int maximumFluidLevel,
            FluidReading west,
            FluidReading east,
            FluidReading north,
            FluidReading south) {
        if (waterFluidId < 0 || maximumFluidLevel <= 0
                || west == null || east == null || north == null || south == null) {
            return 0.0;
        }

        int xGradient = opposingWaterGradient(west, east, waterFluidId);
        int zGradient = opposingWaterGradient(north, south, waterFluidId);
        int gradient = Math.max(xGradient, zGradient);

        return Math.max(0.0, Math.min(1.0, gradient / (double) maximumFluidLevel));
    }

    private static int opposingWaterGradient(FluidReading first, FluidReading second, int waterFluidId) {
        if (!first.loaded() || !second.loaded()
                || first.fluidId() != waterFluidId || second.fluidId() != waterFluidId) {
            return 0;
        }
        return Math.abs(first.level() - second.level());
    }
}
