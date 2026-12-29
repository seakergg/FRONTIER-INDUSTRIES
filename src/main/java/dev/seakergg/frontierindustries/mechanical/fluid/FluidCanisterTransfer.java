package dev.seakergg.frontierindustries.mechanical.fluid;

/** Pure transfer planner shared by the item interaction and unit tests. */
public final class FluidCanisterTransfer {
    public static final double CAPACITY = 100.0;
    private static final double EPSILON = 1.0e-9;

    private FluidCanisterTransfer() {
    }

    /**
     * Plans one transfer without mutating either side. A null result means no valid transfer exists.
     */
    public static Plan plan(
            String canisterFluidId,
            double canisterVolume,
            String storageFluidId,
            double storageVolume,
            double storageCapacity) {
        String canisterFluid = canisterFluidId == null ? "" : canisterFluidId;
        String storedFluid = storageFluidId == null ? "" : storageFluidId;
        if (!Double.isFinite(canisterVolume) || canisterVolume < 0.0
                || canisterVolume > CAPACITY + EPSILON
                || !Double.isFinite(storageVolume) || !Double.isFinite(storageCapacity)
                || storageCapacity <= 0.0 || storageVolume < 0.0
                || storageVolume > storageCapacity + EPSILON) {
            return null;
        }

        if (canisterVolume <= EPSILON) {
            if (storageVolume <= EPSILON || storedFluid.isBlank()) {
                return null;
            }
            double amount = Math.min(CAPACITY, storageVolume);
            return new Plan(Direction.DRAIN_STORAGE, storedFluid, amount, storedFluid, amount);
        }

        if (canisterFluid.isBlank()
                || (storageVolume > EPSILON && !canisterFluid.equals(storedFluid))) {
            return null;
        }

        double amount = Math.min(canisterVolume, Math.max(0.0, storageCapacity - storageVolume));
        if (amount <= EPSILON) {
            return null;
        }
        double remaining = Math.max(0.0, canisterVolume - amount);
        return new Plan(Direction.FILL_STORAGE, canisterFluid, amount,
                remaining > EPSILON ? canisterFluid : "", remaining);
    }

    public enum Direction {
        DRAIN_STORAGE,
        FILL_STORAGE
    }

    public record Plan(
            Direction direction,
            String fluidId,
            double amount,
            String resultingCanisterFluidId,
            double resultingCanisterVolume) {
    }
}
