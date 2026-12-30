package dev.seakergg.frontierindustries.mechanical.fluid;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Steam-specific pressure protection applied after a FluidNetwork transfer tick.
 *
 * The safety layer never destroys a pipe or silently deletes fluid. Rated
 * pressure violations are reported to the caller; configured relief valves
 * vent only the amount required to return toward their opening pressure.
 */
public final class SteamPressureSafetySystem {
    public static final String STEAM_FLUID_ID = "Fluid_Steam";
    private static final double EPSILON = 1.0e-9;

    private SteamPressureSafetySystem() {
    }

    public record PipeProfile(
            double maximumWorkingPressure,
            double reliefOpeningPressure,
            double reliefRatePerSecond) {
        public PipeProfile {
            requirePositive(maximumWorkingPressure, "maximumWorkingPressure");
            requirePositive(reliefOpeningPressure, "reliefOpeningPressure");
            requirePositive(reliefRatePerSecond, "reliefRatePerSecond");
            if (reliefOpeningPressure > maximumWorkingPressure) {
                throw new IllegalArgumentException(
                        "Relief valve must open at or below the pipe working pressure.");
            }
        }
    }

    public record PipeState(
            String nodeId,
            double pressureBefore,
            double pressureAfter,
            double ventedVolume,
            boolean reliefActive,
            boolean overPressure) {
    }

    public record SafetyTick(Map<String, PipeState> pipes, double totalVentedVolume) {
        public SafetyTick {
            pipes = Map.copyOf(pipes);
        }
    }

    /**
     * Applies relief valves to steam-filled nodes. Nodes without a profile are
     * untouched. The caller should run this immediately after FluidNetwork.tick.
     */
    public static SafetyTick apply(
            FluidNetwork network,
            Map<String, PipeProfile> profiles,
            double deltaSeconds) {
        Objects.requireNonNull(network, "network");
        Objects.requireNonNull(profiles, "profiles");
        requirePositive(deltaSeconds, "deltaSeconds");

        Map<String, PipeState> results = new LinkedHashMap<>();
        double totalVented = 0.0;
        for (Map.Entry<String, PipeProfile> entry : profiles.entrySet()) {
            String nodeId = requireId(entry.getKey());
            PipeProfile profile = Objects.requireNonNull(entry.getValue(), "pipe profile");
            FluidNetwork.NodeState node = network.snapshot().get(nodeId);
            if (node == null) {
                throw new IllegalArgumentException("Unknown steam pipe node: " + nodeId);
            }
            if (!STEAM_FLUID_ID.equals(node.fluidId()) || node.volume() <= EPSILON) {
                results.put(nodeId, new PipeState(nodeId, node.pressure(), node.pressure(),
                        0.0, false, false));
                continue;
            }

            double pressureBefore = node.pressure();
            double vented = 0.0;
            boolean reliefActive = pressureBefore > profile.reliefOpeningPressure() + EPSILON;
            if (reliefActive) {
                double targetVolume = node.volume()
                        * profile.reliefOpeningPressure() / pressureBefore;
                double requiredVent = Math.max(0.0, node.volume() - targetVolume);
                vented = Math.min(requiredVent, profile.reliefRatePerSecond() * deltaSeconds);
                if (vented > EPSILON) {
                    network.drain(nodeId, STEAM_FLUID_ID, vented);
                } else {
                    vented = 0.0;
                }
            }

            FluidNetwork.NodeState after = network.snapshot().get(nodeId);
            boolean overPressure = after.pressure()
                    > profile.maximumWorkingPressure() + EPSILON;
            results.put(nodeId, new PipeState(nodeId, pressureBefore, after.pressure(),
                    vented, reliefActive, overPressure));
            totalVented += vented;
        }
        return new SafetyTick(results, totalVented);
    }

    private static String requireId(String id) {
        Objects.requireNonNull(id, "id");
        String value = id.trim();
        if (value.isEmpty()) throw new IllegalArgumentException("Node ID cannot be blank.");
        return value;
    }

    private static void requirePositive(double value, String name) {
        if (!Double.isFinite(value) || value <= 0.0) {
            throw new IllegalArgumentException(name + " must be finite and positive.");
        }
    }
}
