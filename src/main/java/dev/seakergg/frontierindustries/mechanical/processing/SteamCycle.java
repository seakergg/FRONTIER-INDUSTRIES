package dev.seakergg.frontierindustries.mechanical.processing;

/**
 * Deterministic water-to-steam and steam-to-kinetic balance rules.
 *
 * This domain model deliberately contains no Hytale world access. Runtime systems
 * must stage transfers against persistent FluidStorageComponent instances and
 * commit only after the destination accepts the exact amount.
 */
public final class SteamCycle {
    private static final double EPSILON = 1.0e-9;

    private SteamCycle() {
    }

    public record BoilerSpec(
            double waterCapacity,
            double steamCapacity,
            double heatCapacity,
            double heatPerSteamUnit,
            double maxSteamPerSecond) {
        public BoilerSpec {
            requirePositive(waterCapacity, "waterCapacity");
            requirePositive(steamCapacity, "steamCapacity");
            requirePositive(heatCapacity, "heatCapacity");
            requirePositive(heatPerSteamUnit, "heatPerSteamUnit");
            requirePositive(maxSteamPerSecond, "maxSteamPerSecond");
        }
    }

    public record BoilerState(double water, double steam, double storedHeat) {
        public BoilerState {
            requireNonNegative(water, "water");
            requireNonNegative(steam, "steam");
            requireNonNegative(storedHeat, "storedHeat");
        }
    }

    public record BoilerTick(
            BoilerState state,
            double waterAccepted,
            double heatAccepted,
            double steamProduced) {
    }

    public record EngineSpec(
            double maxSteamPerSecond,
            double ratedRpm,
            double ratedTorqueNm,
            double minimumSteamPerSecond) {
        public EngineSpec {
            requirePositive(maxSteamPerSecond, "maxSteamPerSecond");
            requirePositive(ratedRpm, "ratedRpm");
            requirePositive(ratedTorqueNm, "ratedTorqueNm");
            requireNonNegative(minimumSteamPerSecond, "minimumSteamPerSecond");
            if (minimumSteamPerSecond > maxSteamPerSecond) {
                throw new IllegalArgumentException("Minimum steam rate cannot exceed maximum steam rate.");
            }
        }
    }

    public record EngineTick(
            double steamConsumed,
            double rpm,
            double torqueNm,
            boolean powered) {
    }

    /**
     * Accepts water and thermal energy, then converts a bounded amount of water
     * into steam. Conversion is one-to-one by volume and consumes heat explicitly.
     */
    public static BoilerTick advanceBoiler(
            BoilerSpec spec,
            BoilerState state,
            double incomingWater,
            double incomingHeat,
            double deltaSeconds) {
        if (spec == null || state == null) {
            throw new IllegalArgumentException("Boiler spec and state are required.");
        }
        requireNonNegative(incomingWater, "incomingWater");
        requireNonNegative(incomingHeat, "incomingHeat");
        requirePositive(deltaSeconds, "deltaSeconds");
        if (state.water() > spec.waterCapacity() + EPSILON
                || state.steam() > spec.steamCapacity() + EPSILON
                || state.storedHeat() > spec.heatCapacity() + EPSILON) {
            throw new IllegalArgumentException("Boiler state exceeds configured capacity.");
        }

        double waterAccepted = Math.min(incomingWater,
                Math.max(0.0, spec.waterCapacity() - state.water()));
        double heatAccepted = Math.min(incomingHeat,
                Math.max(0.0, spec.heatCapacity() - state.storedHeat()));
        double water = state.water() + waterAccepted;
        double steam = state.steam();
        double heat = state.storedHeat() + heatAccepted;

        double producible = Math.min(water,
                Math.min(Math.max(0.0, spec.steamCapacity() - steam),
                        Math.min(heat / spec.heatPerSteamUnit(),
                                spec.maxSteamPerSecond() * deltaSeconds)));
        double heatUsed = producible * spec.heatPerSteamUnit();
        BoilerState updated = new BoilerState(
                clampZero(water - producible),
                steam + producible,
                clampZero(heat - heatUsed));
        return new BoilerTick(updated, waterAccepted, heatAccepted, producible);
    }

    /**
     * Converts available steam into bounded rotational output. Output scales
     * linearly with the fraction of the rated steam demand actually supplied.
     */
    public static EngineTick advanceEngine(
            EngineSpec spec, double availableSteam, double deltaSeconds) {
        if (spec == null) {
            throw new IllegalArgumentException("Engine spec is required.");
        }
        requireNonNegative(availableSteam, "availableSteam");
        requirePositive(deltaSeconds, "deltaSeconds");

        double ratedDemand = spec.maxSteamPerSecond() * deltaSeconds;
        double consumed = Math.min(availableSteam, ratedDemand);
        double steamRate = consumed / deltaSeconds;
        if (steamRate + EPSILON < spec.minimumSteamPerSecond()) {
            return new EngineTick(0.0, 0.0, 0.0, false);
        }

        double loadFraction = Math.min(1.0, consumed / ratedDemand);
        return new EngineTick(
                consumed,
                spec.ratedRpm() * loadFraction,
                spec.ratedTorqueNm() * loadFraction,
                consumed > EPSILON);
    }

    private static double clampZero(double value) {
        return value <= EPSILON ? 0.0 : value;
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
