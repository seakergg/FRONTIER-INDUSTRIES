package dev.seakergg.frontierindustries.mechanical.runtime;

import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.server.core.universe.world.accessor.SectionReader;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * Discovers a bounded conveyor component using only block positions already resident
 * in the supplied SectionReader. It never requests or loads a chunk.
 *
 * <p>The result is a point-in-time topology snapshot. Callers must not retain it
 * across world edits or chunk lifecycle changes without an explicit invalidation policy.</p>
 */
public final class ConveyorWorldDiscovery {
    public static final int MAX_DISCOVERED_NODES = 256;
    private static final int[][] NEIGHBORS = {
            {1, 0, 0}, {-1, 0, 0},
            {0, 1, 0}, {0, -1, 0},
            {0, 0, 1}, {0, 0, -1}
    };

    private ConveyorWorldDiscovery() {
    }

    /**
     * Captures a connected candidate set around the supplied conveyor.
     * Port compatibility is applied by ConveyorNetworkSnapshot after discovery.
     */
    public static Map<ConveyorRouteGraph.Node, ConveyorNetworkSnapshot.BlockDescriptor> discover(
            SectionReader reader,
            ConveyorRouteGraph.Node origin,
            ComponentType<ChunkStore, MachineRuntimeComponent> machineComponentType) {
        if (reader == null || origin == null || machineComponentType == null) {
            throw new IllegalArgumentException("World discovery inputs must not be null.");
        }

        return discoverLoaded(origin, new LoadedBlockAccess() {
            @Override
            public boolean isLoaded(ConveyorRouteGraph.Node position) {
                return reader.hasStorageInMemory(position.x(), position.y(), position.z());
            }

            @Override
            public ConveyorNetworkSnapshot.BlockDescriptor read(ConveyorRouteGraph.Node position) {
                Holder<ChunkStore> holder = reader.getBlockComponentHolder(
                        position.x(), position.y(), position.z());
                MachineRuntimeComponent machine = holder == null
                        ? null : holder.getComponent(machineComponentType);
                if (machine == null || !"conveyor_belt".equals(machine.getMachineId())) {
                    return null;
                }
                int direction = machine.getKineticDirection();
                if (direction != -1 && direction != 1) direction = 1;
                return new ConveyorNetworkSnapshot.BlockDescriptor(
                        machine.getMachineId(),
                        reader.getRotationIndex(position.x(), position.y(), position.z()),
                        direction);
            }
        });
    }

    /**
     * Deterministic breadth-first discovery over an abstract loaded-world view.
     * Package visibility keeps the test seam internal to this runtime package.
     */
    static Map<ConveyorRouteGraph.Node, ConveyorNetworkSnapshot.BlockDescriptor> discoverLoaded(
            ConveyorRouteGraph.Node origin,
            LoadedBlockAccess access) {
        if (origin == null || access == null) {
            throw new IllegalArgumentException("Discovery origin and access must not be null.");
        }

        LinkedHashMap<ConveyorRouteGraph.Node, ConveyorNetworkSnapshot.BlockDescriptor> descriptors =
                new LinkedHashMap<>();
        LinkedHashSet<ConveyorRouteGraph.Node> visited = new LinkedHashSet<>();
        ArrayDeque<ConveyorRouteGraph.Node> pending = new ArrayDeque<>();

        visited.add(origin);
        if (!access.isLoaded(origin)) return Collections.unmodifiableMap(descriptors);
        ConveyorNetworkSnapshot.BlockDescriptor originDescriptor = access.read(origin);
        if (!isConveyor(originDescriptor)) return Collections.unmodifiableMap(descriptors);
        descriptors.put(origin, originDescriptor);
        pending.addLast(origin);

        while (!pending.isEmpty() && descriptors.size() < MAX_DISCOVERED_NODES) {
            ConveyorRouteGraph.Node current = pending.removeFirst();
            for (int[] neighborOffset : NEIGHBORS) {
                if (descriptors.size() >= MAX_DISCOVERED_NODES) break;
                ConveyorRouteGraph.Node neighbor = offset(current, neighborOffset);
                if (neighbor == null || !visited.add(neighbor)) continue;
                if (!access.isLoaded(neighbor)) continue;

                ConveyorNetworkSnapshot.BlockDescriptor descriptor = access.read(neighbor);
                if (!isConveyor(descriptor)) continue;
                descriptors.put(neighbor, descriptor);
                pending.addLast(neighbor);
            }
        }

        return Collections.unmodifiableMap(new LinkedHashMap<>(descriptors));
    }

    private static boolean isConveyor(ConveyorNetworkSnapshot.BlockDescriptor descriptor) {
        return descriptor != null && "conveyor_belt".equals(descriptor.machineId());
    }

    /** Builds a directed graph snapshot from the discovered, already-loaded component. */
    public static Map<ConveyorRouteGraph.Node, List<ConveyorRouteGraph.Node>> discoverSnapshot(
            SectionReader reader,
            ConveyorRouteGraph.Node origin,
            ComponentType<ChunkStore, MachineRuntimeComponent> machineComponentType) {
        Map<ConveyorRouteGraph.Node, ConveyorNetworkSnapshot.BlockDescriptor> descriptors =
                discover(reader, origin, machineComponentType);
        return ConveyorNetworkSnapshot.build(descriptors.keySet(), descriptors);
    }

    private static ConveyorRouteGraph.Node offset(
            ConveyorRouteGraph.Node node, int[] direction) {
        long x = (long) node.x() + direction[0];
        long y = (long) node.y() + direction[1];
        long z = (long) node.z() + direction[2];
        if (x < Integer.MIN_VALUE || x > Integer.MAX_VALUE
                || y < Integer.MIN_VALUE || y > Integer.MAX_VALUE
                || z < Integer.MIN_VALUE || z > Integer.MAX_VALUE) return null;
        return new ConveyorRouteGraph.Node((int) x, (int) y, (int) z);
    }

    interface LoadedBlockAccess {
        boolean isLoaded(ConveyorRouteGraph.Node position);
        ConveyorNetworkSnapshot.BlockDescriptor read(ConveyorRouteGraph.Node position);
    }
}
