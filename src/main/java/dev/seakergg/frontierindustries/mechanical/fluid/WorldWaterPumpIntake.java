package dev.seakergg.frontierindustries.mechanical.fluid;

/** Backward-compatible water-specific facade for the generic source-fluid intake planner. */
public final class WorldWaterPumpIntake {
    private WorldWaterPumpIntake() {
    }

    public static Plan plan(
            int fluidId,
            int waterFluidId,
            int currentLevel,
            int maxFluidLevel,
            double freeCapacity,
            double accumulatedFlowCredit) {
        WorldFluidPumpIntake.Plan plan = WorldFluidPumpIntake.plan(
                fluidId, waterFluidId, currentLevel, maxFluidLevel,
                freeCapacity, accumulatedFlowCredit);
        return plan == null ? null : new Plan(
                plan.levelsToTransfer(), plan.remainingLevel(), plan.amount());
    }

    public record Plan(int levelsToTransfer, int remainingLevel, double amount) {
    }
}
