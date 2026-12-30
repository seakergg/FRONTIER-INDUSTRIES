package dev.seakergg.frontierindustries.mechanical.runtime;

import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.server.core.universe.world.accessor.SectionReader;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import dev.seakergg.frontierindustries.mechanical.KineticMachineCatalog;
import dev.seakergg.frontierindustries.mechanical.KineticShaftNetworkAdapter;
import dev.seakergg.frontierindustries.mechanical.KineticShaftTopology;
import dev.seakergg.frontierindustries.mechanical.KineticNetwork;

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
import java.util.WeakHashMap;

/**
 * Builds a bounded kinetic graph from face-adjacent machine block entities.
 * Graphs are scoped to a world's ChunkStore and refreshed at most four times
 * per second per connected machine group.
 */
public final class KineticNetworkRuntime {
    private static final long REFRESH_INTERVAL_NANOS = 250_000_000L;
    private static final int MAX_NETWORK_NODES = 256;
    private static final int[][] DIRECTIONS = {
            {1, 0, 0}, {-1, 0, 0},
            {0, 1, 0}, {0, -1, 0},
            {0, 0, 1}, {0, 0, -1}
    };

    private static final Map<String, KineticMachineCatalog.MachineProfile> PROFILES =
            KineticMachineCatalog.MACHINES.stream().collect(java.util.stream.Collectors.toUnmodifiableMap(
                    KineticMachineCatalog.MachineProfile::id, profile -> profile));

    private final Map<ChunkStore, Map<BlockPosition, RefreshState>> worldCaches = new WeakHashMap<>();

    public void refreshIfDue(
            ChunkStore worldStore,
            SectionReader reader,
            BlockPosition seed,
            ComponentType<ChunkStore, MachineRuntimeComponent> componentType,
            ComponentType<ChunkStore, ShaftSegmentComponent> shaftComponentType) {
        if (worldStore == null || reader == null || seed == null
                || componentType == null || shaftComponentType == null) {
            return;
        }

        long now = System.nanoTime();
        Map<BlockPosition, RefreshState> cache =
                worldCaches.computeIfAbsent(worldStore, ignored -> new HashMap<>());
        RefreshState previous = cache.get(seed);
        if (previous != null && now - previous.refreshedAtNanos < REFRESH_INTERVAL_NANOS) {
            return;
        }

        Map<BlockPosition, MachineRuntimeComponent> machines =
                discoverConnectedMachines(reader, seed, componentType);
        ShaftNetworkRuntime.Discovery shaftDiscovery = new ShaftNetworkRuntime().discover(
                reader, seed, componentType, shaftComponentType);
        machines.putAll(shaftDiscovery.machines());
        if (previous != null) {
            for (BlockPosition oldPosition : previous.positions) {
                cache.remove(oldPosition, previous);
            }
        }
        if (machines.isEmpty()) {
            return;
        }

        KineticNetwork network = new KineticNetwork();
        Map<String, MachineRuntimeComponent> componentsByNodeId = new LinkedHashMap<>();
        Map<String, KineticShaftNetworkAdapter.TransmissionProfile> machineTransmissions =
                new HashMap<>();
        Map<BlockPosition, String> nodeIds = new HashMap<>();

        for (Map.Entry<BlockPosition, MachineRuntimeComponent> entry : machines.entrySet()) {
            MachineRuntimeComponent machine = entry.getValue();
            KineticMachineCatalog.MachineProfile profile = PROFILES.get(machine.getMachineId());
            if (profile == null) {
                continue;
            }

            String nodeId = entry.getKey().toNodeId();
            network.registerNode(nodeId, profile.nodeSpec());
            nodeIds.put(entry.getKey(), nodeId);
            componentsByNodeId.put(nodeId, machine);
            machineTransmissions.put(nodeId, transmissionFor(machine.getMachineId()));

            if (profile.generator() && machine.isEnabled()
                    && machine.getOutputRpm() > 0.0 && machine.getOutputTorqueNm() > 0.0) {
                network.setGeneratorOutput(
                        nodeId,
                        machine.getOutputRpm(),
                        machine.getOutputTorqueNm(),
                        machine.getOutputDirection());
            }
        }

        Set<String> activeGenerators = new HashSet<>();
        for (Map.Entry<BlockPosition, MachineRuntimeComponent> entry : machines.entrySet()) {
            KineticMachineCatalog.MachineProfile profile = PROFILES.get(entry.getValue().getMachineId());
            if (profile != null && profile.generator() && entry.getValue().isEnabled()
                    && entry.getValue().getOutputRpm() > 0.0
                    && entry.getValue().getOutputTorqueNm() > 0.0) {
                activeGenerators.add(nodeIds.get(entry.getKey()));
            }
        }
        Map<String, KineticShaftTopology.ShaftLink> combinedLinks = new LinkedHashMap<>();
        for (KineticShaftTopology.ShaftLink link : collectDirectAdjacencyLinks(machines, nodeIds)) {
            combinedLinks.put(link.machineA() + "->" + link.machineB(), link);
        }
        // Physical shafts take precedence over a direct-contact approximation for the same pair.
        for (KineticShaftTopology.ShaftLink link : shaftDiscovery.links()) {
            combinedLinks.put(link.machineA() + "->" + link.machineB(), link);
        }
        KineticShaftNetworkAdapter.connectFromGenerators(
                network, List.copyOf(combinedLinks.values()), activeGenerators, machineTransmissions);

        Map<String, KineticNetwork.KineticState> states = network.tick();
        for (Map.Entry<String, MachineRuntimeComponent> entry : componentsByNodeId.entrySet()) {
            entry.getValue().applyKineticState(
                    states.getOrDefault(entry.getKey(), KineticNetwork.KineticState.stopped()));
        }

        Set<BlockPosition> positions = Set.copyOf(machines.keySet());
        RefreshState refreshed = new RefreshState(now, positions);
        for (BlockPosition position : positions) {
            cache.put(position, refreshed);
        }
    }

    private static Map<BlockPosition, MachineRuntimeComponent> discoverConnectedMachines(
            SectionReader reader,
            BlockPosition seed,
            ComponentType<ChunkStore, MachineRuntimeComponent> componentType) {
        Map<BlockPosition, MachineRuntimeComponent> discovered = new LinkedHashMap<>();
        Queue<BlockPosition> pending = new ArrayDeque<>();
        pending.add(seed);

        while (!pending.isEmpty() && discovered.size() < MAX_NETWORK_NODES) {
            BlockPosition position = pending.remove();
            if (discovered.containsKey(position)
                    || !reader.hasStorageInMemory(position.x, position.y, position.z)) {
                continue;
            }

            Holder<ChunkStore> holder =
                    reader.getBlockComponentHolder(position.x, position.y, position.z);
            if (holder == null) {
                continue;
            }

            MachineRuntimeComponent machine = holder.getComponent(componentType);
            if (machine == null || !PROFILES.containsKey(machine.getMachineId())) {
                continue;
            }

            discovered.put(position, machine);
            if (!machine.isEnabled()) {
                continue;
            }

            for (int[] direction : DIRECTIONS) {
                pending.add(position.offset(direction[0], direction[1], direction[2]));
            }
        }
        return discovered;
    }

    private static List<KineticShaftTopology.ShaftLink> collectDirectAdjacencyLinks(
            Map<BlockPosition, MachineRuntimeComponent> machines,
            Map<BlockPosition, String> nodeIds) {
        List<BlockPosition> roots = machines.entrySet().stream()
                .filter(entry -> {
                    KineticMachineCatalog.MachineProfile profile = PROFILES.get(entry.getValue().getMachineId());
                    MachineRuntimeComponent machine = entry.getValue();
                    return profile.generator() && machine.isEnabled()
                            && machine.getOutputRpm() > 0.0 && machine.getOutputTorqueNm() > 0.0;
                })
                .map(Map.Entry::getKey)
                .sorted(BlockPosition.ORDER)
                .toList();

        Set<BlockPosition> claimed = new HashSet<>(roots);
        List<KineticShaftTopology.ShaftLink> links = new ArrayList<>();
        for (BlockPosition root : roots) {
            Queue<BlockPosition> pending = new ArrayDeque<>();
            pending.add(root);
            while (!pending.isEmpty()) {
                BlockPosition current = pending.remove();
                for (BlockPosition neighbour : adjacent(current, machines.keySet())) {
                    if (claimed.contains(neighbour)) continue;
                    MachineRuntimeComponent target = machines.get(neighbour);
                    KineticMachineCatalog.MachineProfile targetProfile = PROFILES.get(target.getMachineId());
                    if (targetProfile.generator() || !target.isEnabled()) continue;

                    String sourceId = nodeIds.get(current);
                    String targetId = nodeIds.get(neighbour);
                    boolean canonicalDirection = sourceId.compareTo(targetId) < 0;
                    String machineA = canonicalDirection ? sourceId : targetId;
                    String machineB = canonicalDirection ? targetId : sourceId;
                    links.add(new KineticShaftTopology.ShaftLink(
                            machineA, machineB, 1.0, false, 1.0, 0));
                    claimed.add(neighbour);
                    pending.add(neighbour);
                }
            }
        }
        return List.copyOf(links);
    }

    private static List<BlockPosition> adjacent(
            BlockPosition origin, Set<BlockPosition> candidates) {
        List<BlockPosition> result = new ArrayList<>(6);
        for (int[] direction : DIRECTIONS) {
            BlockPosition neighbour = origin.offset(direction[0], direction[1], direction[2]);
            if (candidates.contains(neighbour)) {
                result.add(neighbour);
            }
        }
        result.sort(BlockPosition.ORDER);
        return result;
    }

    static KineticShaftNetworkAdapter.TransmissionProfile transmissionFor(String machineId) {
        if (machineId == null || machineId.isBlank()) {
            throw new IllegalArgumentException("Machine ID cannot be blank.");
        }
        return switch (machineId) {
            case "gear_housing" -> new KineticShaftNetworkAdapter.TransmissionProfile(2.0, false, 0.95);
            case "mechanical_presser" -> new KineticShaftNetworkAdapter.TransmissionProfile(0.25, false, 0.90);
            case "conveyor_belt" -> new KineticShaftNetworkAdapter.TransmissionProfile(1.0, true, 0.95);
            case "mixer" -> new KineticShaftNetworkAdapter.TransmissionProfile(0.75, false, 0.94);
            case "millstone" -> new KineticShaftNetworkAdapter.TransmissionProfile(0.50, false, 0.93);
            case "crushing_wheels" -> new KineticShaftNetworkAdapter.TransmissionProfile(0.50, false, 0.92);
            case "saw" -> new KineticShaftNetworkAdapter.TransmissionProfile(1.50, false, 0.92);
            case "drill" -> new KineticShaftNetworkAdapter.TransmissionProfile(1.25, false, 0.90);
            case "encased_fan" -> new KineticShaftNetworkAdapter.TransmissionProfile(1.50, false, 0.93);
            case "pump" -> new KineticShaftNetworkAdapter.TransmissionProfile(0.75, false, 0.92);
            case "deployer_arm" -> new KineticShaftNetworkAdapter.TransmissionProfile(0.50, false, 0.90);
            case "robot_arm" -> new KineticShaftNetworkAdapter.TransmissionProfile(0.50, false, 0.90);
            default -> new KineticShaftNetworkAdapter.TransmissionProfile(1.0, false, 0.95);
        };
    }

    public record BlockPosition(int x, int y, int z) {
        private static final Comparator<BlockPosition> ORDER =
                Comparator.comparingInt(BlockPosition::x)
                        .thenComparingInt(BlockPosition::y)
                        .thenComparingInt(BlockPosition::z);

        public BlockPosition offset(int dx, int dy, int dz) {
            return new BlockPosition(x + dx, y + dy, z + dz);
        }

        String toNodeId() {
            return x + ":" + y + ":" + z;
        }
    }


    private record RefreshState(long refreshedAtNanos, Set<BlockPosition> positions) {
    }
}
