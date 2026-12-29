package dev.seakergg.frontierindustries.mechanical.fluid;

/** Validates collection of one finite, full-level vanilla water source cell. */
public final class WorldWaterSourceIntake {
    private static final double EPSILON = 1.0e-9;

    private WorldWaterSourceIntake() {
    }

    public static boolean canCollect(
            int fluidId,
            int waterFluidId,
            int fluidLevel,
            int maxFluidLevel,
            String canisterFluidId,
            double canisterVolume) {
        String currentFluid = canisterFluidId == null ? "" : canisterFluidId;
        return fluidId == waterFluidId
                && waterFluidId >= 0
                && maxFluidLevel > 0
                && fluidLevel == maxFluidLevel
                && currentFluid.isBlank()
                && Double.isFinite(canisterVolume)
                && canisterVolume <= EPSILON
                && canisterVolume >= 0.0;
    }
}
