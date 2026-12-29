package dev.seakergg.frontierindustries.mechanical.fluid;

import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import com.hypixel.hytale.server.core.universe.world.accessor.SectionReader;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import dev.seakergg.frontierindustries.mechanical.KineticNetwork;
import dev.seakergg.frontierindustries.mechanical.runtime.MachineRuntimeComponent;
import org.joml.Vector3i;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.TreeSet;
import java.util.WeakHashMap;

/**
 * Discovers loaded fluid nodes and powered pump bridges without forcing chunk loads.
 * The persistent block components remain the source of truth between refreshes.
 */
public final class FluidNetworkRuntime {
    private static final long REFRESH_INTERVAL_NANOS = 250_000_000L;
    private static final int MAX_NETWORK_NODES = 256;
    private static final int MAX_VISITED_POSITIONS = 512;
    private static final int MAX_PUMPS = 64;
    private static final int[][] DIRECTIONS = {
            {1, 0, 0}, {-1, 0, 0},
            {0, 1, 0}, {0, -1, 0},
            {0, 0, 1}, {0, 0, -1}
    };

    private final Map<ChunkStore, Map<BlockPosition, RefreshState>> worldCaches = new WeakHashMap<>();

    public void refreshIfDue(
            ChunkStore worldStore,
            SectionReader reader,
            BlockPosition seed,
            ComponentType<ChunkStore, FluidStorageComponent> fluidComponentType,
            ComponentType<ChunkStore, MachineRuntimeComponent> machineComponentType,
            float deltaSeconds) {
        if (worldStore == null || reader == null || seed == null
                || fluidComponentType == null || machineComponentType == null) {
            return;
        }

        long now = System.nanoTime();
        Map<BlockPosition, RefreshState> cache =
                worldCaches.computeIfAbsent(worldStore, ignored -> new HashMap<>());
        RefreshState previous = cache.get(seed);
        if (previous != null && now - previous.refreshedAtNanos < REFRESH_INTERVAL_NANOS) {
            return;
        }

        Discovery discovery = discover(reader, seed, fluidComponentType, machineComponentType);
        if (previous != null) {
            for (BlockPosition oldPosition : previous.positions) {
                cache.remove(oldPosition, previous);
            }
        }
        if (discovery.nodes().isEmpty()) {
            return;
        }

        FluidNetwork network = new FluidNetwork();
        Map<BlockPosition, String> nodeIds = new HashMap<>();
        Map<String, FluidStorageComponent> componentsById = new LinkedHashMap<>();

        for (Map.Entry<BlockPosition, FluidStorageComponent> entry : discovery.nodes().entrySet()) {
            FluidStorageComponent storage = entry.getValue();
            if (!storage.isEnabled() || !storage.isValid()) continue;

            String nodeId = entry.getKey().toNodeId();
            network.registerNode(nodeId, storage.nodeSpec());
            nodeIds.put(entry.getKey(), nodeId);
            componentsById.put(nodeId, storage);
            if (storage.getVolume() > 0.0) {
                network.fill(nodeId, storage.getFluidId(), storage.getVolume());
            }
        }

        connectAdjacentNodes(network, nodeIds);
        connectPumps(network, reader, discovery.pumps(), nodeIds);

        double elapsedSeconds = previous == null
                ? clamp(deltaSeconds, 0.01, 0.25)
                : clamp((now - previous.refreshedAtNanos) / 1_000_000_000.0, 0.01, 1.0);
        FluidNetwork.TickResult result = network.tick(elapsedSeconds);

        for (Map.Entry<String, FluidStorageComponent> entry : componentsById.entrySet()) {
            FluidNetwork.NodeState state = result.nodes().get(entry.getKey());
            if (state != null) entry.getValue().apply(state);
        }

        Set<BlockPosition> positions = new HashSet<>(discovery.nodes().keySet());
        positions.addAll(discovery.pumps().keySet());
        RefreshState refreshed = new RefreshState(now, Set.copyOf(positions));
        for (BlockPosition position : positions) {
            cache.put(position, refreshed);
        }
    }

    private static Discovery discover(
            SectionReader reader,
            BlockPosition seed,
            ComponentType<ChunkStore, FluidStorageComponent> fluidComponentType,
            ComponentType<ChunkStore, MachineRuntimeComponent> machineComponentType) {
        Map<BlockPosition, FluidStorageComponent> nodes = new LinkedHashMap<>();
        Map<BlockPosition, MachineRuntimeComponent> pumps = new LinkedHashMap<>();
        Map<BlockPosition, Holder<ChunkStore>> pendingHolders = new HashMap<>();
        Queue<BlockPosition> pending = new ArrayDeque<>();
        Set<BlockPosition> visited = new HashSet<>();

        enqueueIfRelevant(reader, seed, fluidComponentType, machineComponentType,
                visited, pendingHolders, pending);

        while (!pending.isEmpty() && visited.size() < MAX_VISITED_POSITIONS
                && nodes.size() < MAX_NETWORK_NODES) {
            BlockPosition position = pending.remove();
            if (!visited.add(position)) continue;
            Holder<ChunkStore> holder = pendingHolders.remove(position);
            if (holder == null) continue;

            FluidStorageComponent storage = holder.getComponent(fluidComponentType);
            if (storage != null) {
                nodes.put(position, storage);
                for (int[] direction : DIRECTIONS) {
                    enqueueIfRelevant(reader,
                            position.offset(direction[0], direction[1], direction[2]),
                            fluidComponentType, machineComponentType,
                            visited, pendingHolders, pending);
                }
                continue;
            }

            MachineRuntimeComponent machine = holder.getComponent(machineComponentType);
            if (machine == null || !machine.isEnabled() || !"pump".equals(machine.getMachineId())
                    || pumps.size() >= MAX_PUMPS) {
                continue;
            }

            pumps.put(position, machine);
            PumpPorts ports = resolvePumpPorts(position, rotationAt(reader, position));
            enqueueIfRelevant(reader, ports.input(), fluidComponentType, machineComponentType,
                    visited, pendingHolders, pending);
            enqueueIfRelevant(reader, ports.output(), fluidComponentType, machineComponentType,
                    visited, pendingHolders, pending);
        }

        return new Discovery(Map.copyOf(nodes), Map.copyOf(pumps));
    }

    private static void enqueueIfRelevant(
            SectionReader reader,
            BlockPosition position,
            ComponentType<ChunkStore, FluidStorageComponent> fluidComponentType,
            ComponentType<ChunkStore, MachineRuntimeComponent> machineComponentType,
            Set<BlockPosition> visited,
            Map<BlockPosition, Holder<ChunkStore>> pendingHolders,
            Queue<BlockPosition> pending) {
        if (visited.contains(position) || pendingHolders.containsKey(position)
                || !reader.hasStorageInMemory(position.x(), position.y(), position.z())) {
            return;
        }

        Holder<ChunkStore> holder =
                reader.getBlockComponentHolder(position.x(), position.y(), position.z());
        if (holder == null) return;

        FluidStorageComponent storage = holder.getComponent(fluidComponentType);
        if (storage != null) {
            if (!storage.isEnabled() || !storage.isValid()) return;
        } else {
            MachineRuntimeComponent machine = holder.getComponent(machineComponentType);
            if (machine == null || !machine.isEnabled() || !"pump".equals(machine.getMachineId())) {
                return;
            }
        }

        pendingHolders.put(position, holder);
        pending.add(position);
    }

    private static void connectAdjacentNodes(
            FluidNetwork network, Map<BlockPosition, String> nodeIds) {
        Set<String> created = new TreeSet<>();
        for (Map.Entry<BlockPosition, String> entry : nodeIds.entrySet()) {
            BlockPosition position = entry.getKey();
            String sourceId = entry.getValue();
            for (int[] direction : DIRECTIONS) {
                BlockPosition neighbour = position.offset(direction[0], direction[1], direction[2]);
                String targetId = nodeIds.get(neighbour);
                if (targetId == null || sourceId.equals(targetId)) continue;

                String connectionId = "passive:" + sourceId + ">" + targetId;
                if (!created.add(connectionId)) continue;
                network.connect(connectionId, sourceId, targetId,
                        FluidNetwork.ConnectionSpec.passive(
                                FluidMachineCatalog.PASSIVE_FLOW_RATE,
                                FluidMachineCatalog.PASSIVE_PRESSURE_LOSS));
            }
        }
    }

    private static void connectPumps(
            FluidNetwork network,
            SectionReader reader,
            Map<BlockPosition, MachineRuntimeComponent> pumps,
            Map<BlockPosition, String> nodeIds) {
        for (Map.Entry<BlockPosition, MachineRuntimeComponent> entry : pumps.entrySet()) {
            BlockPosition position = entry.getKey();
            PumpPorts ports = resolvePumpPorts(position, rotationAt(reader, position));
            String inputId = nodeIds.get(ports.input());
            String outputId = nodeIds.get(ports.output());
            if (inputId == null || outputId == null) continue;

            String connectionId = "pump:" + position.toNodeId();
            network.connect(connectionId, inputId, outputId,
                    FluidMachineCatalog.pumpConnection(
                            FluidMachineCatalog.MECHANICAL_PUMP.maxFlowPerSecond(),
                            FluidMachineCatalog.PUMP_PRESSURE_LOSS));

            MachineRuntimeComponent machine = entry.getValue();
            KineticNetwork.KineticState power = machine.isKineticPowered()
                    ? new KineticNetwork.KineticState(
                            machine.getKineticRpm(),
                            machine.getKineticDirection(),
                            machine.getKineticTorqueNm(),
                            true,
                            machine.isOverloaded())
                    : KineticNetwork.KineticState.stopped();
            network.setPumpPower(connectionId, power);
        }
    }

    private static RotationTuple rotationAt(SectionReader reader, BlockPosition position) {
        int rotationIndex = reader.getRotationIndex(position.x(), position.y(), position.z());
        return rotationIndex >= 0 && rotationIndex < RotationTuple.VALUES.length
                ? RotationTuple.get(rotationIndex) : RotationTuple.NONE;
    }

    static PumpPorts resolvePumpPorts(BlockPosition position, RotationTuple rotation) {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(rotation, "rotation");
        Vector3i outputDirection = new Vector3i(1, 0, 0);
        rotation.applyRotationTo(outputDirection);
        return new PumpPorts(
                position.offset(-outputDirection.x, -outputDirection.y, -outputDirection.z),
                position.offset(outputDirection.x, outputDirection.y, outputDirection.z));
    }

    private static double clamp(double value, double minimum, double maximum) {
        if (!Double.isFinite(value)) return minimum;
        return Math.max(minimum, Math.min(maximum, value));
    }

    private record Discovery(
            Map<BlockPosition, FluidStorageComponent> nodes,
            Map<BlockPosition, MachineRuntimeComponent> pumps) {
    }

    private record RefreshState(long refreshedAtNanos, Set<BlockPosition> positions) {
    }

    record PumpPorts(BlockPosition input, BlockPosition output) {
    }

    public record BlockPosition(int x, int y, int z) {
        public BlockPosition offset(int dx, int dy, int dz) {
            return new BlockPosition(x + dx, y + dy, z + dz);
        }

        String toNodeId() {
            return x + ":" + y + ":" + z;
        }
    }
}
