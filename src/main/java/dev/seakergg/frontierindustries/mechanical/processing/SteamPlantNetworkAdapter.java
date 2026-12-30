package dev.seakergg.frontierindustries.mechanical.processing;

import dev.seakergg.frontierindustries.mechanical.KineticNetwork;
import dev.seakergg.frontierindustries.mechanical.fluid.FluidNetwork;
import dev.seakergg.frontierindustries.mechanical.runtime.MachineRuntimeComponent;

import java.util.Objects;

/**
 * Stages water intake from the fluid graph and advances a steam plant.
 * The caller persists the returned plant state and publishes the returned
 * kinetic output to its generator node after this method succeeds.
 */
public final class SteamPlantNetworkAdapter {
    private static final double EPSILON = 1.0e-8;

    private SteamPlantNetworkAdapter() {
    }

    public record NetworkTick(
            SteamPlantController.PlantState state,
            double waterTransferred,
            double heatAccepted,
            double steamProduced,
            double steamConsumed,
            KineticNetwork.KineticState kineticOutput) {
        public NetworkTick {
            Objects.requireNonNull(state, "state");
            Objects.requireNonNull(kineticOutput, "kineticOutput");
        }
    }

    /**
     * Draws water from a named fluid node. The plant is advanced using only
     * the observed matching fluid. The source is drained by the exact amount
     * accepted by the boiler, preventing over-consumption.
     */
    public static NetworkTick advanceFromWaterNode(
            FluidNetwork fluidNetwork,
            String waterNodeId,
            String waterFluidId,
            SteamPlantController.PlantSpec plantSpec,
            SteamPlantController.PlantState plantState,
            double incomingHeat,
            double deltaSeconds) {
        return advanceFromWaterNode(fluidNetwork, waterNodeId, waterFluidId,
                plantSpec, plantState, incomingHeat, deltaSeconds, true);
    }

    public static NetworkTick advanceFromWaterNode(
            FluidNetwork fluidNetwork,
            String waterNodeId,
            String waterFluidId,
            SteamPlantController.PlantSpec plantSpec,
            SteamPlantController.PlantState plantState,
            double incomingHeat,
            double deltaSeconds,
            boolean engineConnected) {
        Objects.requireNonNull(fluidNetwork, "fluidNetwork");
        requireId(waterNodeId, "waterNodeId");
        requireId(waterFluidId, "waterFluidId");
        Objects.requireNonNull(plantSpec, "plantSpec");
        Objects.requireNonNull(plantState, "plantState");
        requireNonNegative(incomingHeat, "incomingHeat");
        requirePositive(deltaSeconds, "deltaSeconds");

        FluidNetwork.NodeState source = fluidNetwork.snapshot().get(waterNodeId);
        if (source == null) {
            throw new IllegalArgumentException("Unknown water source node: " + waterNodeId);
        }
        double availableWater = waterFluidId.equals(source.fluidId()) ? source.volume() : 0.0;

        SteamPlantController.PlantTick plantTick = SteamPlantController.advance(
                plantSpec, plantState, availableWater, incomingHeat, deltaSeconds, engineConnected);

        double drained = 0.0;
        if (plantTick.waterAccepted() > EPSILON) {
            drained = fluidNetwork.drain(waterNodeId, waterFluidId, plantTick.waterAccepted());
            if (Math.abs(drained - plantTick.waterAccepted()) > EPSILON) {
                throw new IllegalStateException(
                        "Water source changed during plant tick; state must not be committed.");
            }
        }

        KineticNetwork.KineticState output = plantTick.enginePowered()
                ? new KineticNetwork.KineticState(
                        plantTick.rpm(), 1, plantTick.torqueNm(), true, false)
                : KineticNetwork.KineticState.stopped();

        return new NetworkTick(
                plantTick.state(),
                drained,
                plantTick.heatAccepted(),
                plantTick.steamProduced(),
                plantTick.steamConsumed(),
                output);
    }

    /**
     * Advances and commits a persistent plant component. Disabled plants retain
     * their stored contents and do not draw water or generate kinetic output.
     */
    public static NetworkTick advanceAndCommit(
            FluidNetwork fluidNetwork,
            String waterNodeId,
            String waterFluidId,
            SteamPlantController.PlantSpec plantSpec,
            SteamPlantComponent plant,
            double incomingHeat,
            double deltaSeconds) {
        return advanceAndCommit(fluidNetwork, waterNodeId, waterFluidId,
                plantSpec, plant, incomingHeat, deltaSeconds, true);
    }

    public static NetworkTick advanceAndCommit(
            FluidNetwork fluidNetwork,
            String waterNodeId,
            String waterFluidId,
            SteamPlantController.PlantSpec plantSpec,
            SteamPlantComponent plant,
            double incomingHeat,
            double deltaSeconds,
            boolean engineConnected) {
        Objects.requireNonNull(plant, "plant");
        SteamPlantController.PlantState current = plant.toPlantState(plantSpec.boiler());
        if (!plant.isEnabled()) {
            return new NetworkTick(
                    current, 0.0, 0.0, 0.0, 0.0,
                    KineticNetwork.KineticState.stopped());
        }
        NetworkTick tick = advanceFromWaterNode(
                fluidNetwork, waterNodeId, waterFluidId,
                plantSpec, current, incomingHeat, deltaSeconds, engineConnected);
        plant.apply(tick.state(), plantSpec.boiler());
        return tick;
    }

    /**
     * Publishes the result of a completed plant tick to a registered kinetic
     * generator. A non-powered plant explicitly clears its previous output.
     */
    public static void publishToKineticNetwork(
            NetworkTick tick,
            KineticNetwork kineticNetwork,
            String generatorNodeId) {
        Objects.requireNonNull(tick, "tick");
        Objects.requireNonNull(kineticNetwork, "kineticNetwork");
        requireId(generatorNodeId, "generatorNodeId");
        KineticNetwork.KineticState output = tick.kineticOutput();
        if (output.powered()) {
            kineticNetwork.setGeneratorOutput(
                    generatorNodeId, output.rpm(), output.torqueNm(),
                    output.direction());
        } else {
            kineticNetwork.clearGeneratorOutput(generatorNodeId);
        }
    }

    /**
     * Stores steam-engine output in its persistent machine component. The
     * regular kinetic runtime then discovers it as a generator on refresh.
     */
    public static void publishToMachineComponent(
            NetworkTick tick,
            MachineRuntimeComponent machine) {
        Objects.requireNonNull(tick, "tick");
        Objects.requireNonNull(machine, "machine");
        machine.applySteamEngineOutput(tick.kineticOutput());
    }

    private static String requireId(String value, String name) {
        Objects.requireNonNull(value, name);
        String id = value.trim();
        if (id.isEmpty()) throw new IllegalArgumentException(name + " cannot be blank.");
        return id;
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
