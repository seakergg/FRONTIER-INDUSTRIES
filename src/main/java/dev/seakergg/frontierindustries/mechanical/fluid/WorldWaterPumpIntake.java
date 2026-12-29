package dev.seakergg.frontierindustries.mechanical.fluid;

/** Plans discrete fluid-level extraction from a world-water cell into a powered pump outlet. */
public final class WorldWaterPumpIntake {
    private static final double EPSILON = 1.0e-9;
    private static final double UNITS_PER_SOURCE_CELL = 100.0;

    private WorldWaterPumpIntake() {
    }

    public static Plan plan(
            int fluidId,
            int waterFluidId,
            int currentLevel,
            int maxFluidLevel,
            double freeCapacity,
            double accumulatedFlowCredit) {
        if (fluidId != waterFluidId || waterFluidId < 0
                || maxFluidLevel <= 0 || currentLevel <= 0 || currentLevel > maxFluidLevel
                || !Double.isFinite(freeCapacity) || freeCapacity <= EPSILON
                || !Double.isFinite(accumulatedFlowCredit) || accumulatedFlowCredit <= EPSILON) {
            return null;
        }

        double unitsPerLevel = UNITS_PER_SOURCE_CELL / maxFluidLevel;
        int levelsByCapacity = (int) Math.floor((freeCapacity + EPSILON) / unitsPerLevel);
        int levelsByFlowCredit = (int) Math.floor((accumulatedFlowCredit + EPSILON) / unitsPerLevel);
        int levelsToTransfer = Math.min(currentLevel, Math.min(levelsByCapacity, levelsByFlowCredit));
        if (levelsToTransfer <= 0) {
            return null;
        }

        double amount = levelsToTransfer * unitsPerLevel;
        return new Plan(levelsToTransfer, currentLevel - levelsToTransfer, amount);
    }

    public record Plan(int levelsToTransfer, int remainingLevel, double amount) {
    }
}
