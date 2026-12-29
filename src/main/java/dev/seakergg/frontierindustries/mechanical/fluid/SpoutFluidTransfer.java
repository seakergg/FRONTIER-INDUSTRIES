package dev.seakergg.frontierindustries.mechanical.fluid;

/** Pure one-level spout output planner; world mutation is handled by the server runtime. */
public final class SpoutFluidTransfer {
    private static final double EPSILON = 1.0e-9;

    private SpoutFluidTransfer() {
    }

    public static Plan plan(
            String storedFluidId,
            double storedVolume,
            boolean targetEmpty,
            String targetFluidId,
            int targetLevel,
            int maxFluidLevel) {
        if (storedFluidId == null || storedFluidId.isBlank()
                || !Double.isFinite(storedVolume) || storedVolume + EPSILON < 1.0
                || targetLevel < 0 || maxFluidLevel <= 0 || targetLevel > maxFluidLevel) {
            return null;
        }
        if (targetEmpty) {
            if (targetLevel != 0) return null;
            return new Plan(storedFluidId, 1);
        }
        if (!storedFluidId.equals(targetFluidId)
                || targetLevel >= maxFluidLevel) {
            return null;
        }
        return new Plan(storedFluidId, targetLevel + 1);
    }

    public record Plan(String fluidId, int resultingLevel) {
    }
}
