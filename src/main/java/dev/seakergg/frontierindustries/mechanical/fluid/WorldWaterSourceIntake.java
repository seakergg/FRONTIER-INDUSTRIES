package dev.seakergg.frontierindustries.mechanical.fluid;

/** Backward-compatible water-specific facade for world-fluid source intake validation. */
public final class WorldWaterSourceIntake {
    private WorldWaterSourceIntake() {
    }

    public static boolean canCollect(
            int fluidId,
            int waterFluidId,
            int fluidLevel,
            int maxFluidLevel,
            String canisterFluidId,
            double canisterVolume) {
        return WorldFluidSourceIntake.canCollect(
                fluidId, waterFluidId, fluidLevel, maxFluidLevel,
                canisterFluidId, canisterVolume);
    }
}
