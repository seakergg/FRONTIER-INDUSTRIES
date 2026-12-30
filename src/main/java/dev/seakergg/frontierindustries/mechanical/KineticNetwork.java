package dev.seakergg.frontierindustries.mechanical;

import java.util.*;

/** Deterministic, server-agnostic kinetic graph. Ratios are output RPM / input RPM. */
public final class KineticNetwork {
    private static final double MAX_RATIO = 16.0;
    private static final double EPSILON = 1.0e-9;
    private final Map<String, Node> nodes = new LinkedHashMap<>();
    private final Map<String, List<Connection>> outputs = new HashMap<>();
    private final Map<String, String> inputSources = new HashMap<>();
    private final Map<String, GeneratorInput> generators = new HashMap<>();
    private Map<String, KineticState> lastSnapshot = Map.of();

    public synchronized void registerNode(String id, NodeSpec spec) {
        String key = requireId(id);
        Objects.requireNonNull(spec, "spec");
        if (nodes.putIfAbsent(key, new Node(key, spec)) != null) {
            throw new IllegalArgumentException("Kinetic node already exists: " + key);
        }
        outputs.put(key, new ArrayList<>());
        lastSnapshot = Map.of();
    }

    public synchronized void setGeneratorOutput(String id, double rpm, double torqueNm, int direction) {
        Node node = requireNode(id);
        if (!node.spec.generator()) throw new IllegalArgumentException("Node is not a generator: " + id);
        requirePositiveFinite(rpm, "rpm");
        requirePositiveFinite(torqueNm, "torqueNm");
        if (direction != -1 && direction != 1) throw new IllegalArgumentException("Direction must be -1 or 1.");
        generators.put(node.id, new GeneratorInput(rpm, torqueNm, direction));
        lastSnapshot = Map.of();
    }

    /** Stops a generator without removing its node or downstream connections. */
    public synchronized void clearGeneratorOutput(String id) {
        Node node = requireNode(id);
        if (!node.spec.generator()) {
            throw new IllegalArgumentException("Node is not a generator: " + id);
        }
        generators.remove(node.id);
        lastSnapshot = Map.of();
    }

    public synchronized void connect(String inputId, String outputId,
                                     double ratio, boolean reverse, double efficiency) {
        Node input = requireNode(inputId);
        Node output = requireNode(outputId);
        if (input.id.equals(output.id)) throw new IllegalArgumentException("A node cannot drive itself.");
        if (output.spec.generator()) throw new IllegalArgumentException("A generator cannot be driven by another node.");
        requirePositiveFinite(ratio, "ratio");
        if (ratio > MAX_RATIO) throw new IllegalArgumentException("Ratio exceeds " + MAX_RATIO + ".");
        requirePositiveFinite(efficiency, "efficiency");
        if (efficiency > 1.0) throw new IllegalArgumentException("Efficiency cannot exceed 1.0.");
        if (inputSources.containsKey(output.id)) {
            throw new IllegalStateException("Output node already has a mechanical driver: " + output.id);
        }
        if (isReachable(output.id, input.id)) throw new IllegalArgumentException("Connection would create a kinetic loop.");
        outputs.get(input.id).add(new Connection(output.id, ratio, reverse, efficiency));
        inputSources.put(output.id, input.id);
        lastSnapshot = Map.of();
    }

    public synchronized void removeNode(String id) {
        String key = requireId(id);
        if (!nodes.containsKey(key)) return;
        nodes.remove(key);
        generators.remove(key);
        outputs.remove(key);
        inputSources.remove(key);
        for (List<Connection> connections : outputs.values()) {
            connections.removeIf(connection -> connection.outputId().equals(key));
        }
        inputSources.entrySet().removeIf(entry -> entry.getValue().equals(key));
        lastSnapshot = Map.of();
    }

    /** Recalculates the graph. Disconnected nodes always receive a stopped state. */
    public synchronized Map<String, KineticState> tick() {
        Map<String, KineticState> states = new LinkedHashMap<>();
        Deque<String> queue = new ArrayDeque<>();
        for (Map.Entry<String, GeneratorInput> entry : generators.entrySet()) {
            Node node = nodes.get(entry.getKey());
            if (node == null) continue;
            GeneratorInput input = entry.getValue();
            states.put(node.id, calculate(node, input.rpm(), input.direction(), input.torqueNm(), 1.0));
            queue.addLast(node.id);
        }
        while (!queue.isEmpty()) {
            String inputId = queue.removeFirst();
            KineticState inputState = states.get(inputId);
            if (inputState == null || !inputState.powered()) continue;
            for (Connection connection : outputs.getOrDefault(inputId, List.of())) {
                Node outputNode = nodes.get(connection.outputId());
                if (outputNode == null) continue;
                int direction = inputState.direction() * (connection.reverse() ? -1 : 1);
                double rpm = inputState.rpm() * connection.ratio();
                double torque = inputState.torqueNm() / connection.ratio();
                states.put(outputNode.id, calculate(outputNode, rpm, direction, torque, connection.efficiency()));
                queue.addLast(outputNode.id);
            }
        }
        for (Node node : nodes.values()) states.putIfAbsent(node.id, KineticState.stopped());
        lastSnapshot = Collections.unmodifiableMap(new LinkedHashMap<>(states));
        return lastSnapshot;
    }

    public synchronized Map<String, KineticState> snapshot() { return lastSnapshot; }

    private KineticState calculate(Node node, double rpm, int direction, double incomingTorque, double efficiency) {
        double effectiveTorque = incomingTorque * efficiency;
        if (rpm > node.spec.maxRpm() + EPSILON
                || effectiveTorque > node.spec.maxTorqueNm() + EPSILON) {
            return new KineticState(0, 0, 0, false, true);
        }
        double outputTorque = effectiveTorque - node.spec.loadTorqueNm();
        if (outputTorque <= EPSILON) return KineticState.stopped();
        return new KineticState(rpm, direction, outputTorque, true, false);
    }

    private boolean isReachable(String start, String target) {
        Deque<String> pending = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();
        pending.add(start);
        while (!pending.isEmpty()) {
            String current = pending.removeFirst();
            if (!visited.add(current)) continue;
            if (current.equals(target)) return true;
            for (Connection connection : outputs.getOrDefault(current, List.of())) pending.addLast(connection.outputId());
        }
        return false;
    }

    private Node requireNode(String id) {
        Node node = nodes.get(requireId(id));
        if (node == null) throw new IllegalArgumentException("Unknown kinetic node: " + id);
        return node;
    }

    private static String requireId(String id) {
        Objects.requireNonNull(id, "id");
        String value = id.trim();
        if (value.isEmpty()) throw new IllegalArgumentException("Node ID cannot be blank.");
        return value;
    }

    private static void requirePositiveFinite(double value, String name) {
        if (!Double.isFinite(value) || value <= 0) throw new IllegalArgumentException(name + " must be finite and positive.");
    }

    public record NodeSpec(boolean generator, double maxRpm, double maxTorqueNm, double loadTorqueNm) {
        public NodeSpec {
            requirePositiveFinite(maxRpm, "maxRpm");
            requirePositiveFinite(maxTorqueNm, "maxTorqueNm");
            if (!Double.isFinite(loadTorqueNm) || loadTorqueNm < 0) {
                throw new IllegalArgumentException("loadTorqueNm must be finite and non-negative.");
            }
        }
    }

    public record KineticState(double rpm, int direction, double torqueNm, boolean powered, boolean overloaded) {
        public static KineticState stopped() { return new KineticState(0, 0, 0, false, false); }
        public double signedRpm() { return rpm * direction; }
    }

    private record Node(String id, NodeSpec spec) {}
    private record Connection(String outputId, double ratio, boolean reverse, double efficiency) {}
    private record GeneratorInput(double rpm, double torqueNm, int direction) {}
}
