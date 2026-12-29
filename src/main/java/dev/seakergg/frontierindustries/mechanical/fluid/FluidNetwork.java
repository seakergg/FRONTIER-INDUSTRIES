package dev.seakergg.frontierindustries.mechanical.fluid;

import dev.seakergg.frontierindustries.mechanical.KineticNetwork;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Deterministic, server-agnostic fluid graph.
 * Connections are directed; pump pressure and passive pressure gradients move fluid.
 */
public final class FluidNetwork {
    private static final double EPSILON = 1.0e-9;
    private static final double MAX_TICK_SECONDS = 1.0;

    private final Map<String, Node> nodes = new LinkedHashMap<>();
    private final Map<String, Connection> connections = new TreeMap<>();

    public synchronized void registerNode(String id, NodeSpec spec) {
        String key = requireId(id);
        Objects.requireNonNull(spec, "spec");
        if (nodes.putIfAbsent(key, new Node(key, spec)) != null) {
            throw new IllegalArgumentException("Fluid node already exists: " + key);
        }
    }

    public synchronized void removeNode(String id) {
        String key = requireId(id);
        if (nodes.remove(key) == null) return;
        connections.values().removeIf(connection ->
                connection.sourceId().equals(key) || connection.targetId().equals(key));
    }

    public synchronized double fill(String nodeId, String fluidId, double amount) {
        Node node = requireNode(nodeId);
        String fluid = requireId(fluidId);
        requirePositiveFinite(amount, "amount");
        if (node.fluidId != null && !node.fluidId.equals(fluid)) {
            throw new IllegalStateException("Cannot mix " + fluid + " with " + node.fluidId
                    + " in node " + node.id);
        }
        double accepted = Math.min(amount, Math.max(0.0, node.spec.capacity() - node.volume));
        if (accepted > EPSILON) {
            node.fluidId = fluid;
            node.volume += accepted;
        }
        return accepted;
    }

    public synchronized double drain(String nodeId, String fluidId, double amount) {
        Node node = requireNode(nodeId);
        String fluid = requireId(fluidId);
        requirePositiveFinite(amount, "amount");
        if (node.fluidId == null || !node.fluidId.equals(fluid)) return 0.0;
        double drained = Math.min(amount, node.volume);
        node.volume = Math.max(0.0, node.volume - drained);
        if (node.volume <= EPSILON) {
            node.volume = 0.0;
            node.fluidId = null;
        }
        return drained;
    }

    public synchronized void connect(String connectionId, String sourceId, String targetId,
                                     ConnectionSpec spec) {
        String key = requireId(connectionId);
        Node source = requireNode(sourceId);
        Node target = requireNode(targetId);
        Objects.requireNonNull(spec, "spec");
        if (source.id.equals(target.id)) {
            throw new IllegalArgumentException("A fluid node cannot connect to itself.");
        }
        if (connections.containsKey(key)) {
            throw new IllegalArgumentException("Fluid connection already exists: " + key);
        }
        connections.put(key, new Connection(key, source.id, target.id, spec));
    }

    public synchronized void setPumpPower(String connectionId, KineticNetwork.KineticState power) {
        Connection connection = requireConnection(connectionId);
        if (connection.spec.pump() == null) {
            throw new IllegalStateException("Connection has no pump: " + connectionId);
        }
        Objects.requireNonNull(power, "power");
        if (!Double.isFinite(power.rpm()) || power.rpm() < 0.0
                || !Double.isFinite(power.torqueNm()) || power.torqueNm() < 0.0) {
            throw new IllegalArgumentException("Pump kinetic input must have finite non-negative RPM and torque.");
        }
        connection.pumpPower = power.powered() && !power.overloaded()
                ? power : KineticNetwork.KineticState.stopped();
    }

    /** Applies all transfers from a single start-of-tick snapshot, conserving total fluid volume. */
    public synchronized TickResult tick(double deltaSeconds) {
        if (!Double.isFinite(deltaSeconds) || deltaSeconds <= 0.0) {
            throw new IllegalArgumentException("deltaSeconds must be finite and positive.");
        }
        double dt = Math.min(deltaSeconds, MAX_TICK_SECONDS);

        Map<String, Double> initialVolumes = new HashMap<>();
        Map<String, String> initialFluids = new HashMap<>();
        Map<String, Double> plannedOut = new HashMap<>();
        Map<String, Double> plannedIn = new HashMap<>();
        Map<String, String> incomingFluid = new HashMap<>();

        for (Node node : nodes.values()) {
            initialVolumes.put(node.id, node.volume);
            initialFluids.put(node.id, node.fluidId);
            plannedOut.put(node.id, 0.0);
            plannedIn.put(node.id, 0.0);
        }

        double totalTransferred = 0.0;
        for (Connection connection : connections.values()) {
            Node source = nodes.get(connection.sourceId());
            Node target = nodes.get(connection.targetId());
            if (source == null || target == null) continue;

            String fluid = initialFluids.get(source.id);
            double sourceInitial = initialVolumes.get(source.id);
            if (fluid == null || sourceInitial <= EPSILON) continue;

            String targetInitialFluid = initialFluids.get(target.id);
            if (targetInitialFluid != null && !targetInitialFluid.equals(fluid)) continue;
            String plannedTargetFluid = incomingFluid.get(target.id);
            if (plannedTargetFluid != null && !plannedTargetFluid.equals(fluid)) continue;

            double sourcePressure = pressure(source.spec, sourceInitial);
            double targetPressure = pressure(target.spec, initialVolumes.get(target.id));
            double pressureFactor;
            double flowRate = connection.spec.maxFlowPerSecond();

            PumpSpec pump = connection.spec.pump();
            if (pump == null) {
                double pressureDifference = sourcePressure - targetPressure - connection.spec.pressureLoss();
                if (pressureDifference <= EPSILON) continue;
                pressureFactor = clamp(pressureDifference / Math.max(sourcePressure, EPSILON), 0.0, 1.0);
            } else {
                KineticNetwork.KineticState power = connection.pumpPower;
                if (power == null || !power.powered()
                        || power.rpm() + EPSILON < pump.minimumRpm()
                        || power.torqueNm() + EPSILON < pump.minimumTorqueNm()) {
                    continue;
                }
                double effectivePressure = pump.maxPressure() * pump.efficiency();
                double pressureDifference = sourcePressure + effectivePressure
                        - targetPressure - connection.spec.pressureLoss();
                if (pressureDifference <= EPSILON) continue;
                pressureFactor = clamp(pressureDifference / Math.max(effectivePressure, EPSILON), 0.0, 1.0);
                flowRate = Math.min(flowRate, pump.maxFlowPerSecond());
            }

            double sourceAvailable = Math.max(0.0, sourceInitial - plannedOut.get(source.id));
            double targetFree = Math.max(0.0, target.spec.capacity() - initialVolumes.get(target.id)
                    + plannedOut.get(target.id) - plannedIn.get(target.id));
            double transfer = Math.min(Math.min(sourceAvailable, targetFree),
                    flowRate * dt * pressureFactor);
            if (transfer <= EPSILON) continue;

            plannedOut.merge(source.id, transfer, Double::sum);
            plannedIn.merge(target.id, transfer, Double::sum);
            incomingFluid.putIfAbsent(target.id, fluid);
            totalTransferred += transfer;
        }

        for (Node node : nodes.values()) {
            double finalVolume = initialVolumes.get(node.id)
                    - plannedOut.get(node.id) + plannedIn.get(node.id);
            node.volume = Math.max(0.0, Math.min(node.spec.capacity(), finalVolume));
            if (node.volume <= EPSILON) {
                node.volume = 0.0;
                node.fluidId = null;
            } else if (initialVolumes.get(node.id) <= EPSILON) {
                node.fluidId = incomingFluid.get(node.id);
            } else {
                node.fluidId = initialFluids.get(node.id);
            }
        }

        return new TickResult(snapshotInternal(), totalTransferred);
    }

    public synchronized Map<String, NodeState> snapshot() {
        return snapshotInternal();
    }

    private Map<String, NodeState> snapshotInternal() {
        Map<String, NodeState> result = new LinkedHashMap<>();
        for (Node node : nodes.values()) {
            double ratio = node.volume / node.spec.capacity();
            result.put(node.id, new NodeState(node.id, node.spec.kind(), node.fluidId,
                    node.volume, node.spec.capacity(), pressure(node.spec, node.volume), ratio));
        }
        return Collections.unmodifiableMap(result);
    }

    private Connection requireConnection(String id) {
        Connection connection = connections.get(requireId(id));
        if (connection == null) throw new IllegalArgumentException("Unknown fluid connection: " + id);
        return connection;
    }

    private Node requireNode(String id) {
        Node node = nodes.get(requireId(id));
        if (node == null) throw new IllegalArgumentException("Unknown fluid node: " + id);
        return node;
    }

    private static double pressure(NodeSpec spec, double volume) {
        return spec.maxPressure() * clamp(volume / spec.capacity(), 0.0, 1.0);
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    private static String requireId(String id) {
        Objects.requireNonNull(id, "id");
        String value = id.trim();
        if (value.isEmpty()) throw new IllegalArgumentException("ID cannot be blank.");
        return value;
    }

    private static void requirePositiveFinite(double value, String name) {
        if (!Double.isFinite(value) || value <= 0.0) {
            throw new IllegalArgumentException(name + " must be finite and positive.");
        }
    }

    public enum NodeKind { TANK, PIPE, MACHINE_PORT }

    public record NodeSpec(NodeKind kind, double capacity, double maxPressure) {
        public NodeSpec {
            Objects.requireNonNull(kind, "kind");
            requirePositiveFinite(capacity, "capacity");
            if (!Double.isFinite(maxPressure) || maxPressure < 0.0) {
                throw new IllegalArgumentException("maxPressure must be finite and non-negative.");
            }
        }
    }

    public record PumpSpec(double maxFlowPerSecond, double maxPressure,
                           double minimumRpm, double minimumTorqueNm, double efficiency) {
        public PumpSpec {
            requirePositiveFinite(maxFlowPerSecond, "maxFlowPerSecond");
            requirePositiveFinite(maxPressure, "maxPressure");
            requirePositiveFinite(minimumRpm, "minimumRpm");
            requirePositiveFinite(minimumTorqueNm, "minimumTorqueNm");
            requirePositiveFinite(efficiency, "efficiency");
            if (efficiency > 1.0) throw new IllegalArgumentException("Pump efficiency cannot exceed 1.0.");
        }
    }

    public record ConnectionSpec(double maxFlowPerSecond, double pressureLoss, PumpSpec pump) {
        public ConnectionSpec {
            requirePositiveFinite(maxFlowPerSecond, "maxFlowPerSecond");
            if (!Double.isFinite(pressureLoss) || pressureLoss < 0.0) {
                throw new IllegalArgumentException("pressureLoss must be finite and non-negative.");
            }
        }

        public static ConnectionSpec passive(double maxFlowPerSecond, double pressureLoss) {
            return new ConnectionSpec(maxFlowPerSecond, pressureLoss, null);
        }

        public static ConnectionSpec pumped(double maxFlowPerSecond, double pressureLoss, PumpSpec pump) {
            return new ConnectionSpec(maxFlowPerSecond, pressureLoss, Objects.requireNonNull(pump, "pump"));
        }
    }

    public record NodeState(String id, NodeKind kind, String fluidId,
                            double volume, double capacity, double pressure, double fillRatio) {
    }

    public record TickResult(Map<String, NodeState> nodes, double transferredVolume) {
        public TickResult {
            nodes = Map.copyOf(nodes);
        }
    }

    private static final class Node {
        private final String id;
        private final NodeSpec spec;
        private String fluidId;
        private double volume;

        private Node(String id, NodeSpec spec) {
            this.id = id;
            this.spec = spec;
        }
    }

    private static final class Connection {
        private final String id;
        private final String sourceId;
        private final String targetId;
        private final ConnectionSpec spec;
        private KineticNetwork.KineticState pumpPower = KineticNetwork.KineticState.stopped();

        private Connection(String id, String sourceId, String targetId, ConnectionSpec spec) {
            this.id = id;
            this.sourceId = sourceId;
            this.targetId = targetId;
            this.spec = spec;
        }

        private String id() { return id; }
        private String sourceId() { return sourceId; }
        private String targetId() { return targetId; }
    }
}
