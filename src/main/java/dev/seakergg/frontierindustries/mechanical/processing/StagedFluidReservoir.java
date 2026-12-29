package dev.seakergg.frontierindustries.mechanical.processing;

import java.util.Objects;

/**
 * Stages fluid consumption so a caller can commit it only after related inventory changes succeed.
 */
public final class StagedFluidReservoir implements FluidReservoir {
    private final FluidReservoir backing;
    private String reservedFluidId;
    private double reservedAmount;
    private boolean committed;

    public StagedFluidReservoir(FluidReservoir backing) {
        this.backing = Objects.requireNonNull(backing, "backing");
    }

    @Override
    public boolean hasFluid(String fluidId, double amount) {
        if (committed || fluidId == null || fluidId.isBlank()
                || !Double.isFinite(amount) || amount <= 0.0
                || (reservedFluidId != null && !reservedFluidId.equals(fluidId))) {
            return false;
        }
        return backing.hasFluid(fluidId, reservedAmount + amount);
    }

    @Override
    public boolean consume(String fluidId, double amount) {
        if (!hasFluid(fluidId, amount)) return false;
        reservedFluidId = fluidId;
        reservedAmount += amount;
        return true;
    }

    public boolean hasPendingConsumption() {
        return !committed && reservedFluidId != null && reservedAmount > 0.0;
    }

    /** Commits once; a successful second call is idempotent and cannot double-consume. */
    public boolean commit() {
        if (committed || !hasPendingConsumption()) return true;
        if (!backing.consume(reservedFluidId, reservedAmount)) return false;
        committed = true;
        reservedFluidId = null;
        reservedAmount = 0.0;
        return true;
    }

    public double pendingAmount() {
        return committed ? 0.0 : reservedAmount;
    }

    public String pendingFluidId() {
        return committed ? null : reservedFluidId;
    }
}
