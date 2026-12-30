package dev.seakergg.frontierindustries.mechanical.processing;

/**
 * Deterministic coupled boiler/engine controller.
 *
 * The controller owns no world or inventory references. A server adapter supplies
 * accepted water and heat inputs, persists the returned state, and publishes the
 * engine output only after the tick completes.
 */
public final class SteamPlantController {
    private static final double EPSILON = 1.0e-9;

    private SteamPlantController() {
    }

    public record PlantSpec(
            SteamCycle.BoilerSpec boiler,
            SteamCycle.EngineSpec engine,
            double maximumWaterInputPerSecond,
            double maximumHeatInputPerSecond) {
        public PlantSpec {
            if (boiler == null || engine == null) {
                throw new IllegalArgumentException("Boiler and engine specs are required.");
            }
            requirePositive(maximumWaterInputPerSecond, "maximumWaterInputPerSecond");
            requirePositive(maximumHeatInputPerSecond, "maximumHeatInputPerSecond");
        }
    }

    public record PlantState(SteamCycle.BoilerState boiler) {
        public PlantState {
            if (boiler == null) throw new IllegalArgumentException("Boiler state is required.");
        }
    }

    public record PlantTick(
            PlantState state,
            double waterAccepted,
            double heatAccepted,
            double steamProduced,
            double steamConsumed,
            double rpm,
            double torqueNm,
            boolean enginePowered) {
    }

    /**
     * Advances a complete plant tick. Inputs are rate-limited before reaching the
     * boiler; the engine can consume only steam actually present after production.
     * Unused steam remains stored for later ticks.
     */
    public static PlantTick advance(
            PlantSpec spec,
            PlantState state,
            double incomingWater,
            double incomingHeat,
            double deltaSeconds) {
        return advance(spec, state, incomingWater, incomingHeat, deltaSeconds, true);
    }

    /** Keeps generated steam in storage when no adjacent steam engine is connected. */
    public static PlantTick advance(
            PlantSpec spec,
            PlantState state,
            double incomingWater,
            double incomingHeat,
            double deltaSeconds,
            boolean engineConnected) {
        if (spec == null || state == null) {
            throw new IllegalArgumentException("Plant spec and state are required.");
        }
        requireNonNegative(incomingWater, "incomingWater");
        requireNonNegative(incomingHeat, "incomingHeat");
        requirePositive(deltaSeconds, "deltaSeconds");

        double acceptedWaterInput = Math.min(
                incomingWater, spec.maximumWaterInputPerSecond() * deltaSeconds);
        double acceptedHeatInput = Math.min(
                incomingHeat, spec.maximumHeatInputPerSecond() * deltaSeconds);

        SteamCycle.BoilerTick boilerTick = SteamCycle.advanceBoiler(
                spec.boiler(), state.boiler(),
                acceptedWaterInput, acceptedHeatInput, deltaSeconds);
        SteamCycle.EngineTick engineTick = engineConnected
                ? SteamCycle.advanceEngine(spec.engine(), boilerTick.state().steam(), deltaSeconds)
                : new SteamCycle.EngineTick(0.0, 0.0, 0.0, false);

        double remainingSteam = Math.max(
                0.0, boilerTick.state().steam() - engineTick.steamConsumed());
        SteamCycle.BoilerState nextBoiler = new SteamCycle.BoilerState(
                boilerTick.state().water(),
                remainingSteam,
                boilerTick.state().storedHeat());

        return new PlantTick(
                new PlantState(nextBoiler),
                boilerTick.waterAccepted(),
                boilerTick.heatAccepted(),
                boilerTick.steamProduced(),
                engineTick.steamConsumed(),
                engineTick.rpm(),
                engineTick.torqueNm(),
                engineTick.powered());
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
