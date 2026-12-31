package dev.seakergg.frontierindustries.mechanical.runtime;

import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.server.core.universe.world.accessor.SectionReader;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Collections;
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

        LinkedHashMap<ConveyorRouteGraph.Node, ConveyorNetworkSnapshot.BlockDescriptor> descriptors =
                new LinkedHashMap<>();
        LinkedHashSet<ConveyorRouteGraph.Node> visited = new LinkedHashSet<>();
        ArrayDeque<ConveyorRouteGraph.Node> pending = new ArrayDeque<>();
        visited.add(origin);
        pending.add(origin);

        while (!pending.isEmpty() && descriptors.size() < MAX_DISCOVERED_NODES) {
            ConveyorRouteGraph.Node current = pending.removeFirst();
            MachineRuntimeComponent machine = readMachine(reader, current, machineComponentType);
            if (machine == null || !"conveyor_belt".equals(machine.getMachineId())) {
                continue;
            }

            int direction = machine.getKineticDirection();
            if (direction != -1 && direction != 1) direction = 1;
            descriptors.put(current, new ConveyorNetworkSnapshot.BlockDescriptor(
                    machine.getMachineId(),
                    reader.getRotationIndex(current.x(), current.y(), current.z()),
                    direction));

            for (int[] offset : NEIGHBORS) {
                ConveyorRouteGraph.Node neighbor = offset(current, offset);
                if (neighbor == null || !visited.add(neighbor)) continue;
                if (!reader.hasStorageInMemory(neighbor.x(), neighbor.y(), neighbor.z())) continue;
                MachineRuntimeComponent candidate = readMachineLoaded(
                        reader, neighbor, machineComponentType);
                if (candidate == null || !"conveyor_belt".equals(candidate.getMachineId())) continue;
                pending.addLast(neighbor);
            }
        }

        return Collections.unmodifiableMap(new LinkedHashMap<>(descriptors));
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

    private static MachineRuntimeComponent readMachine(
            SectionReader reader,
            ConveyorRouteGraph.Node position,
            ComponentType<ChunkStore, MachineRuntimeComponent> componentType) {
        if (!reader.hasStorageInMemory(position.x(), position.y(), position.z())) return null;
        return readMachineLoaded(reader, position, componentType);
    }

    private static MachineRuntimeComponent readMachineLoaded(
            SectionReader reader,
            ConveyorRouteGraph.Node position,
            ComponentType<ChunkStore, MachineRuntimeComponent> componentType) {
        Holder<ChunkStore> holder = reader.getBlockComponentHolder(
                position.x(), position.y(), position.z());
        return holder == null ? null : holder.getComponent(componentType);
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
}
