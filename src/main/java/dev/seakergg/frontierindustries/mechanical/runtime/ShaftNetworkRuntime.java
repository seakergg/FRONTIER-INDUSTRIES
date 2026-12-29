package dev.seakergg.frontierindustries.mechanical.runtime;

import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.server.core.universe.world.accessor.SectionReader;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import dev.seakergg.frontierindustries.mechanical.KineticShaftTopology;
import dev.seakergg.frontierindustries.mechanical.KineticMachineCatalog;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

/**
 * Discovers loaded shaft segments and machine endpoints without forcing chunk loads.
 * A machine currently exposes one deterministic shaft port; multi-port machine
 * couplers and placement-facing metadata are intentionally a later extension.
 */
final class ShaftNetworkRuntime {
    private static final int MAX_DISCOVERED_BLOCKS = 256;
    private static final Set<String> MACHINE_IDS = KineticMachineCatalog.MACHINES.stream()
            .map(KineticMachineCatalog.MachineProfile::id)
            .collect(java.util.stream.Collectors.toUnmodifiableSet());
    private static final int[][] DIRECTIONS = {
            {1, 0, 0}, {-1, 0, 0}, {0, 1, 0},
            {0, -1, 0}, {0, 0, 1}, {0, 0, -1}
    };

    Discovery discover(
            SectionReader reader,
            KineticNetworkRuntime.BlockPosition seed,
            ComponentType<ChunkStore, MachineRuntimeComponent> machineType,
            ComponentType<ChunkStore, ShaftSegmentComponent> shaftType) {
        Map<KineticNetworkRuntime.BlockPosition, MachineRuntimeComponent> machines = new LinkedHashMap<>();
        Map<KineticNetworkRuntime.BlockPosition, ShaftSegmentComponent> segments = new LinkedHashMap<>();
        Map<KineticNetworkRuntime.BlockPosition, KineticShaftTopology.Axis> ports = new LinkedHashMap<>();
        Queue<KineticNetworkRuntime.BlockPosition> pending = new ArrayDeque<>();
        Set<KineticNetworkRuntime.BlockPosition> visited = new HashSet<>();
        pending.add(seed);

        while (!pending.isEmpty() && visited.size() < MAX_DISCOVERED_BLOCKS) {
            KineticNetworkRuntime.BlockPosition position = pending.remove();
            if (!visited.add(position)
                    || !reader.hasStorageInMemory(position.x(), position.y(), position.z())) {
                continue;
            }

            Holder<ChunkStore> holder =
                    reader.getBlockComponentHolder(position.x(), position.y(), position.z());
            if (holder == null) {
                continue;
            }

            MachineRuntimeComponent machine = holder.getComponent(machineType);
            ShaftSegmentComponent segment = holder.getComponent(shaftType);

            if (machine != null && MACHINE_IDS.contains(machine.getMachineId())) {
                machines.put(position, machine);
                // One stable port per machine until machine-side port metadata exists.
                List<Neighbour> shaftNeighbours = neighbours(position).stream()
                        .filter(neighbour -> hasShaft(reader, neighbour.position(), shaftType))
                        .sorted(Comparator.comparing(Neighbour::position, BlockPositionOrder.INSTANCE))
                        .toList();
                if (!shaftNeighbours.isEmpty()) {
                    Neighbour selected = shaftNeighbours.get(0);
                    ports.putIfAbsent(position, axisOf(selected.dx(), selected.dy(), selected.dz()));
                    pending.add(selected.position());
                }
                continue;
            }

            if (segment == null || !segment.isValid()) {
                continue;
            }
            segments.put(position, segment);
            KineticShaftTopology.Axis segmentAxis = parseAxis(segment.getAxis());
            for (Neighbour neighbour : neighbours(position)) {
                if (!segment.isCoupling() && axisOf(neighbour.dx(), neighbour.dy(), neighbour.dz()) != segmentAxis) {
                    continue;
                }
                if (!reader.hasStorageInMemory(
                        neighbour.position().x(), neighbour.position().y(), neighbour.position().z())) {
                    continue;
                }
                Holder<ChunkStore> neighbourHolder = reader.getBlockComponentHolder(
                        neighbour.position().x(), neighbour.position().y(), neighbour.position().z());
                if (neighbourHolder == null) {
                    continue;
                }
                MachineRuntimeComponent endpoint = neighbourHolder.getComponent(machineType);
                if (endpoint != null && MACHINE_IDS.contains(endpoint.getMachineId())) {
                    machines.put(neighbour.position(), endpoint);
                    ports.putIfAbsent(neighbour.position(),
                            axisOf(neighbour.dx(), neighbour.dy(), neighbour.dz()));
                } else if (neighbourHolder.getComponent(shaftType) != null) {
                    pending.add(neighbour.position());
                }
            }
        }

        if (segments.isEmpty() || ports.size() < 2) {
            return new Discovery(Map.copyOf(machines), List.of());
        }

        KineticShaftTopology topology = new KineticShaftTopology();
        for (Map.Entry<KineticNetworkRuntime.BlockPosition, ShaftSegmentComponent> entry : segments.entrySet()) {
            KineticNetworkRuntime.BlockPosition position = entry.getKey();
            ShaftSegmentComponent segment = entry.getValue();
            KineticShaftTopology.BlockPosition topologyPosition =
                    new KineticShaftTopology.BlockPosition(position.x(), position.y(), position.z());
            if (segment.isCoupling()) {
                topology.addCoupling(topologyPosition, parseAxis(segment.getAxis()),
                        segment.getRatio(), segment.isReverse(), segment.getEfficiency());
            } else {
                topology.addShaft(topologyPosition, parseAxis(segment.getAxis()));
            }
        }

        List<KineticShaftTopology.MachinePort> machinePorts = ports.entrySet().stream()
                .map(entry -> new KineticShaftTopology.MachinePort(
                        entry.getKey().toNodeId(),
                        new KineticShaftTopology.BlockPosition(
                                entry.getKey().x(), entry.getKey().y(), entry.getKey().z()),
                        entry.getValue()))
                .toList();
        return new Discovery(Map.copyOf(machines), topology.resolve(machinePorts));
    }

    private static boolean hasShaft(
            SectionReader reader,
            KineticNetworkRuntime.BlockPosition position,
            ComponentType<ChunkStore, ShaftSegmentComponent> shaftType) {
        if (!reader.hasStorageInMemory(position.x(), position.y(), position.z())) {
            return false;
        }
        Holder<ChunkStore> holder = reader.getBlockComponentHolder(position.x(), position.y(), position.z());
        ShaftSegmentComponent segment = holder == null ? null : holder.getComponent(shaftType);
        return segment != null && segment.isValid();
    }

    private static List<Neighbour> neighbours(KineticNetworkRuntime.BlockPosition origin) {
        List<Neighbour> result = new ArrayList<>(6);
        for (int[] direction : DIRECTIONS) {
            result.add(new Neighbour(
                    origin.offset(direction[0], direction[1], direction[2]),
                    direction[0], direction[1], direction[2]));
        }
        return result;
    }

    private static KineticShaftTopology.Axis axisOf(int dx, int dy, int dz) {
        if (dx != 0) return KineticShaftTopology.Axis.X;
        if (dy != 0) return KineticShaftTopology.Axis.Y;
        return KineticShaftTopology.Axis.Z;
    }

    private static KineticShaftTopology.Axis parseAxis(String axis) {
        return switch (axis) {
            case "X" -> KineticShaftTopology.Axis.X;
            case "Y" -> KineticShaftTopology.Axis.Y;
            case "Z" -> KineticShaftTopology.Axis.Z;
            default -> throw new IllegalArgumentException("Invalid persisted shaft axis: " + axis);
        };
    }

    record Discovery(
            Map<KineticNetworkRuntime.BlockPosition, MachineRuntimeComponent> machines,
            List<KineticShaftTopology.ShaftLink> links) {
    }

    private record Neighbour(
            KineticNetworkRuntime.BlockPosition position, int dx, int dy, int dz) {
    }

    private enum BlockPositionOrder implements Comparator<KineticNetworkRuntime.BlockPosition> {
        INSTANCE;

        @Override
        public int compare(KineticNetworkRuntime.BlockPosition left,
                           KineticNetworkRuntime.BlockPosition right) {
            int x = Integer.compare(left.x(), right.x());
            if (x != 0) return x;
            int y = Integer.compare(left.y(), right.y());
            return y != 0 ? y : Integer.compare(left.z(), right.z());
        }
    }
}
