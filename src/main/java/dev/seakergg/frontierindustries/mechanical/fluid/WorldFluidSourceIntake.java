package dev.seakergg.frontierindustries.mechanical.fluid;

/** Validates collection of one full-level vanilla world-fluid source into an empty canister. */
public final class WorldFluidSourceIntake {
    private static final double EPSILON = 1.0e-9;

    private WorldFluidSourceIntake() {
    }

    public static boolean canCollect(
            int fluidId,
            int expectedFluidId,
            int fluidLevel,
            int maxFluidLevel,
            String canisterFluidId,
            double canisterVolume) {
        String currentFluid = canisterFluidId == null ? "" : canisterFluidId;
        return fluidId == expectedFluidId
                && expectedFluidId >= 0
                && maxFluidLevel > 0
                && fluidLevel == maxFluidLevel
                && currentFluid.isBlank()
                && Double.isFinite(canisterVolume)
                && canisterVolume <= EPSILON
                && canisterVolume >= 0.0;
    }
}
