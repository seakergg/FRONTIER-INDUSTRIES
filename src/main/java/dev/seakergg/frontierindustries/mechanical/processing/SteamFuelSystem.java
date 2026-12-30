package dev.seakergg.frontierindustries.mechanical.processing;

/**
 * Deterministic fuel burn model for steam boilers.
 *
 * Fuel identifiers are supplied by the asset/runtime adapter so this class does
 * not assume unverified vanilla item IDs. One fuel unit represents one item.
 */
public final class SteamFuelSystem {
    private static final double EPSILON = 1.0e-9;

    private SteamFuelSystem() {
    }

    public record FuelProfile(String fuelId, double burnSeconds, double heatPerSecond) {
        public FuelProfile {
            if (fuelId == null || fuelId.isBlank()) {
                throw new IllegalArgumentException("Fuel ID cannot be blank.");
            }
            requirePositive(burnSeconds, "burnSeconds");
            requirePositive(heatPerSecond, "heatPerSecond");
        }
    }

    public record BurnerSpec(double maximumHeatOutputPerSecond, double fuelSlotCapacity) {
        public BurnerSpec {
            requirePositive(maximumHeatOutputPerSecond, "maximumHeatOutputPerSecond");
            requirePositive(fuelSlotCapacity, "fuelSlotCapacity");
            if (fuelSlotCapacity != Math.floor(fuelSlotCapacity)) {
                throw new IllegalArgumentException("Fuel slot capacity must be a whole number.");
            }
        }
    }

    public record BurnerState(String fuelId, double storedFuelUnits, double burnTimeRemaining) {
        public BurnerState {
            if (fuelId == null) throw new IllegalArgumentException("Fuel ID cannot be null.");
            requireNonNegative(storedFuelUnits, "storedFuelUnits");
            requireNonNegative(burnTimeRemaining, "burnTimeRemaining");
            if (storedFuelUnits <= EPSILON && burnTimeRemaining > EPSILON) {
                throw new IllegalArgumentException("Burn time requires a loaded fuel profile.");
            }
            if (storedFuelUnits > EPSILON && fuelId.isBlank()) {
                throw new IllegalArgumentException("Stored fuel requires a fuel ID.");
            }
        }

        public static BurnerState empty() {
            return new BurnerState("", 0.0, 0.0);
        }
    }

    public record BurnTick(BurnerState state, double fuelConsumed, double heatGenerated) {
    }

    /** Adds whole fuel items, rejecting incompatible fuel and respecting slot capacity. */
    public static BurnerState refuel(
            BurnerSpec spec, BurnerState state, FuelProfile profile, int itemCount) {
        validateState(spec, state);
        if (profile == null) throw new IllegalArgumentException("Fuel profile is required.");
        if (itemCount <= 0) throw new IllegalArgumentException("Item count must be positive.");
        if (!state.fuelId().isBlank() && !state.fuelId().equals(profile.fuelId())) {
            throw new IllegalArgumentException("Burner already contains a different fuel type.");
        }
        double accepted = Math.min(itemCount,
                Math.max(0.0, spec.fuelSlotCapacity() - state.storedFuelUnits()));
        if (accepted <= EPSILON) return state;
        return new BurnerState(profile.fuelId(), state.storedFuelUnits() + accepted,
                state.burnTimeRemaining());
    }

    /**
     * Burns only while enabled and caps heat output to the burner rating.
     * Fractional fuel consumption is retained in state to avoid tick-rate loss.
     */
    public static BurnTick advance(
            BurnerSpec spec, BurnerState state, FuelProfile profile,
            double deltaSeconds, boolean enabled) {
        validateState(spec, state);
        requirePositive(deltaSeconds, "deltaSeconds");
        if (profile == null) throw new IllegalArgumentException("Fuel profile is required.");
        if (!state.fuelId().isBlank() && !state.fuelId().equals(profile.fuelId())) {
            throw new IllegalArgumentException("Loaded fuel profile does not match burner state.");
        }
        if (!enabled || state.storedFuelUnits() <= EPSILON) {
            return new BurnTick(state, 0.0, 0.0);
        }

        double secondsRemaining = deltaSeconds;
        double storedFuel = state.storedFuelUnits();
        double remainingBurn = state.burnTimeRemaining();
        double fuelConsumed = 0.0;
        double heatGenerated = 0.0;
        double heatRate = Math.min(profile.heatPerSecond(),
                spec.maximumHeatOutputPerSecond());

        while (secondsRemaining > EPSILON && storedFuel > EPSILON) {
            if (remainingBurn <= EPSILON) remainingBurn = profile.burnSeconds();
            double activeSeconds = Math.min(secondsRemaining, remainingBurn);
            double consumed = Math.min(storedFuel, activeSeconds / profile.burnSeconds());
            double actualSeconds = consumed * profile.burnSeconds();
            fuelConsumed += consumed;
            storedFuel = Math.max(0.0, storedFuel - consumed);
            heatGenerated += heatRate * actualSeconds;
            secondsRemaining -= actualSeconds;
            remainingBurn = Math.max(0.0, remainingBurn - actualSeconds);
            if (consumed + EPSILON < activeSeconds / profile.burnSeconds()) {
                remainingBurn = 0.0;
                break;
            }
        }

        if (storedFuel <= EPSILON) {
            storedFuel = 0.0;
            remainingBurn = 0.0;
        }
        String nextFuelId = storedFuel <= EPSILON ? "" : profile.fuelId();

        return new BurnTick(
                new BurnerState(nextFuelId, storedFuel, remainingBurn),
                fuelConsumed,
                heatGenerated);
    }

    private static void validateState(BurnerSpec spec, BurnerState state) {
        if (spec == null || state == null) {
            throw new IllegalArgumentException("Burner spec and state are required.");
        }
        if (state.storedFuelUnits() > spec.fuelSlotCapacity() + EPSILON) {
            throw new IllegalArgumentException("Burner fuel exceeds slot capacity.");
        }
    }

    private static void requirePositive(double value, String name) {
        if (!Double.isFinite(value) || value <= 0.0) {
            throw new IllegalArgumentException(name + " must be finite and positive.");
        }
    }

    private static void requireNonNegative(double value, String name) {
        if (!Double.isFinite(value) || value < 0.0) {
            throw new IllegalArgumentException(name + " must be finite and non-negative.");
        }
    }
}
