package dev.seakergg.frontierindustries.mechanical.processing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StagedFluidReservoirTest {
    private static final class Reservoir implements FluidReservoir {
        private double volume;
        private boolean allowCommit = true;

        private Reservoir(double volume) {
            this.volume = volume;
        }

        @Override
        public boolean hasFluid(String fluidId, double amount) {
            return "Fluid_Water".equals(fluidId)
                    && Double.isFinite(amount) && amount > 0.0
                    && volume + 1.0e-9 >= amount;
        }

        @Override
        public boolean consume(String fluidId, double amount) {
            if (!allowCommit || !hasFluid(fluidId, amount)) return false;
            volume -= amount;
            return true;
        }
    }

    @Test void stagesConsumptionUntilCommitAndCommitIsIdempotent() {
        var backing = new Reservoir(10.0);
        var staged = new StagedFluidReservoir(backing);

        assertTrue(staged.hasFluid("Fluid_Water", 2.0));
        assertTrue(staged.consume("Fluid_Water", 2.0));
        assertEquals(10.0, backing.volume, 1e-9);
        assertEquals(2.0, staged.pendingAmount(), 1e-9);
        assertTrue(staged.hasPendingConsumption());

        assertTrue(staged.commit());
        assertEquals(8.0, backing.volume, 1e-9);
        assertFalse(staged.hasPendingConsumption());
        assertTrue(staged.commit());
        assertEquals(8.0, backing.volume, 1e-9);
    }

    @Test void preventsMixedFluidAndOverReservation() {
        var backing = new Reservoir(1.5);
        var staged = new StagedFluidReservoir(backing);

        assertTrue(staged.consume("Fluid_Water", 1.0));
        assertFalse(staged.hasFluid("Fluid_Milk", 0.1));
        assertFalse(staged.consume("Fluid_Milk", 0.1));
        assertFalse(staged.hasFluid("Fluid_Water", 0.6));
        assertEquals(1.5, backing.volume, 1e-9);
        assertEquals(1.0, staged.pendingAmount(), 1e-9);
    }

    @Test void failedCommitDoesNotPretendTheFluidWasConsumed() {
        var backing = new Reservoir(2.0);
        backing.allowCommit = false;
        var staged = new StagedFluidReservoir(backing);

        assertTrue(staged.consume("Fluid_Water", 1.0));
        assertFalse(staged.commit());
        assertTrue(staged.hasPendingConsumption());
        assertEquals(2.0, backing.volume, 1e-9);
    }
}
