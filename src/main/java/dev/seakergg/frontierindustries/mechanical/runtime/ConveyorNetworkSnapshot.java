package dev.seakergg.frontierindustries.mechanical.runtime;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Composes native block rotation metadata into a deterministic, loaded-only
 * conveyor network snapshot. World discovery remains the caller's responsibility.
 */
public final class ConveyorNetworkSnapshot {
    private ConveyorNetworkSnapshot() {
    }

    /**
     * Builds directed conveyor links from the supplied, already-loaded block metadata.
     * Missing or unsupported block descriptors are treated as disconnected nodes.
     */
    public static Map<ConveyorRouteGraph.Node, List<ConveyorRouteGraph.Node>> build(
            Collection<ConveyorRouteGraph.Node> loadedNodes,
            Map<ConveyorRouteGraph.Node, BlockDescriptor> descriptors) {
        if (loadedNodes == null || descriptors == null) {
            throw new IllegalArgumentException("Network snapshot inputs must not be null.");
        }

        LinkedHashMap<ConveyorRouteGraph.Node, ConveyorPortTopology.Ports> layouts =
                new LinkedHashMap<>();
        for (ConveyorRouteGraph.Node node : loadedNodes) {
            if (node == null) {
                throw new IllegalArgumentException("Loaded conveyor nodes must not contain null.");
            }
            BlockDescriptor descriptor = descriptors.get(node);
            if (descriptor == null) continue;
            ConveyorPortLayoutResolver.resolve(
                    descriptor.machineId(), descriptor.rotationIndex(), descriptor.kineticDirection())
                    .ifPresent(ports -> layouts.put(node, ports));
        }

        Map<ConveyorRouteGraph.Node, List<ConveyorRouteGraph.Node>> discovered =
                ConveyorPortTopology.discover(loadedNodes, layouts);
        return ConveyorRouteGraph.loadedSnapshot(loadedNodes, discovered);
    }

    /** Immutable native metadata captured by the world-discovery caller. */
    public record BlockDescriptor(String machineId, int rotationIndex, int kineticDirection) {
        public BlockDescriptor {
            if (machineId == null || machineId.isBlank()) {
                throw new IllegalArgumentException("Machine id must not be blank.");
            }
            if (kineticDirection != -1 && kineticDirection != 1) {
                throw new IllegalArgumentException("Kinetic direction must be -1 or 1.");
            }
        }
    }
}
