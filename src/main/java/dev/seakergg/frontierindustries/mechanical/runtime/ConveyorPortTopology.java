package dev.seakergg.frontierindustries.mechanical.runtime;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Pure directional port matching for conveyor networks.
 *
 * <p>Callers supply only loaded nodes and their resolved port layouts. This class
 * performs no world access and never loads chunks. A directed edge exists only when
 * the source exposes an output toward the target and the target exposes a matching
 * input toward the source.</p>
 */
public final class ConveyorPortTopology {
    private ConveyorPortTopology() {
    }

    public enum Direction {
        EAST(1, 0, 0), WEST(-1, 0, 0),
        UP(0, 1, 0), DOWN(0, -1, 0),
        SOUTH(0, 0, 1), NORTH(0, 0, -1);

        private final int x;
        private final int y;
        private final int z;

        Direction(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public int x() { return x; }
        public int y() { return y; }
        public int z() { return z; }

        public Direction opposite() {
            return switch (this) {
                case EAST -> WEST;
                case WEST -> EAST;
                case UP -> DOWN;
                case DOWN -> UP;
                case SOUTH -> NORTH;
                case NORTH -> SOUTH;
            };
        }
    }

    public record Ports(Set<Direction> inputs, Set<Direction> outputs) {
        public Ports {
            if (inputs == null || outputs == null) {
                throw new IllegalArgumentException("Port sets must not be null.");
            }
            inputs = immutableDirections(inputs);
            outputs = immutableDirections(outputs);
        }

        private static Set<Direction> immutableDirections(Set<Direction> directions) {
            EnumSet<Direction> copy = EnumSet.noneOf(Direction.class);
            for (Direction direction : directions) {
                if (direction == null) {
                    throw new IllegalArgumentException("Port directions must not contain null.");
                }
                copy.add(direction);
            }
            return Collections.unmodifiableSet(copy);
        }

        public static Ports straight(Direction input, Direction output) {
            if (input == null || output == null || input == output) {
                throw new IllegalArgumentException("Straight ports require two distinct directions.");
            }
            return new Ports(Set.of(input), Set.of(output));
        }

        public static Ports splitter(Direction input, Set<Direction> outputs) {
            if (input == null || outputs == null || outputs.isEmpty()
                    || outputs.contains(input)) {
                throw new IllegalArgumentException("Splitter requires at least one valid output.");
            }
            return new Ports(Set.of(input), outputs);
        }
    }

    /**
     * Resolves all directed links among the supplied loaded nodes.
     * A node without a layout is treated as disconnected.
     */
    public static Map<ConveyorRouteGraph.Node, List<ConveyorRouteGraph.Node>> discover(
            Collection<ConveyorRouteGraph.Node> loadedNodes,
            Map<ConveyorRouteGraph.Node, Ports> layouts) {
        if (loadedNodes == null || layouts == null) {
            throw new IllegalArgumentException("Topology inputs must not be null.");
        }

        TreeSet<ConveyorRouteGraph.Node> ordered = new TreeSet<>();
        for (ConveyorRouteGraph.Node node : loadedNodes) {
            if (node != null) ordered.add(node);
        }

        LinkedHashMap<ConveyorRouteGraph.Node, List<ConveyorRouteGraph.Node>> graph =
                new LinkedHashMap<>();
        for (ConveyorRouteGraph.Node source : ordered) {
            Ports sourcePorts = layouts.get(source);
            if (sourcePorts == null || sourcePorts.outputs().isEmpty()) {
                graph.put(source, List.of());
                continue;
            }

            TreeSet<ConveyorRouteGraph.Node> destinations = new TreeSet<>();
            for (Direction direction : sourcePorts.outputs()) {
                ConveyorRouteGraph.Node target = offset(source, direction);
                if (target == null || !ordered.contains(target)) continue;
                Ports targetPorts = layouts.get(target);
                if (targetPorts != null && targetPorts.inputs().contains(direction.opposite())) {
                    destinations.add(target);
                }
            }
            graph.put(source, List.copyOf(destinations));
        }
        return Collections.unmodifiableMap(graph);
    }

    /**
     * Selects one connected splitter output using a caller-owned round-robin cursor.
     * The cursor is not advanced here; callers advance it only after a successful
     * item transfer, preventing blocked destinations from consuming a turn.
     */
    /**
     * Canonicalizes connected outputs by coordinate. Duplicate edges are ignored;
     * null nodes are rejected so a malformed snapshot cannot select an invalid target.
     */
    public static List<ConveyorRouteGraph.Node> orderedOutputs(
            List<ConveyorRouteGraph.Node> connectedOutputs) {
        if (connectedOutputs == null || connectedOutputs.isEmpty()) return List.of();
        TreeSet<ConveyorRouteGraph.Node> ordered = new TreeSet<>();
        for (ConveyorRouteGraph.Node node : connectedOutputs) {
            if (node == null) {
                throw new IllegalArgumentException("Connected splitter outputs must not contain null.");
            }
            ordered.add(node);
        }
        return List.copyOf(ordered);
    }

    public static ConveyorRouteGraph.Node selectOutput(
            List<ConveyorRouteGraph.Node> connectedOutputs, int cursor) {
        List<ConveyorRouteGraph.Node> ordered = orderedOutputs(connectedOutputs);
        if (ordered.isEmpty()) return null;
        return ordered.get(Math.floorMod(cursor, ordered.size()));
    }

    /**
     * Returns the cursor for the next successful transfer. Failed transfers must
     * retain the current cursor supplied to {@link #selectOutput(List, int)}.
     */
    public static int nextCursorAfterSuccessfulTransfer(int cursor, int outputCount) {
        if (outputCount <= 0) return 0;
        return (Math.floorMod(cursor, outputCount) + 1) % outputCount;
    }

    private static ConveyorRouteGraph.Node offset(
            ConveyorRouteGraph.Node node, Direction direction) {
        long x = (long) node.x() + direction.x();
        long y = (long) node.y() + direction.y();
        long z = (long) node.z() + direction.z();
        if (x < Integer.MIN_VALUE || x > Integer.MAX_VALUE
                || y < Integer.MIN_VALUE || y > Integer.MAX_VALUE
                || z < Integer.MIN_VALUE || z > Integer.MAX_VALUE) return null;
        return new ConveyorRouteGraph.Node((int) x, (int) y, (int) z);
    }
}
