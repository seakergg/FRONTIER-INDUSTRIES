package dev.seakergg.frontierindustries.mechanical.runtime;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * Deterministic, bounded route planner for a snapshot of already-known conveyor connections.
 *
 * <p>This class deliberately does not inspect the world or load chunks. The caller must
 * provide only currently loaded conveyor nodes and their directed outgoing connections.
 * Native block-port discovery and live network lifecycle remain the responsibility of
 * the server integration layer.</p>
 */
public final class ConveyorRouteGraph {
    private static final Comparator<Node> NODE_ORDER = Comparator.naturalOrder();

    private ConveyorRouteGraph() {
    }

    /**
     * Builds an immutable adjacency snapshot containing only nodes confirmed as loaded.
     * Connections to unloaded or unknown nodes are discarded, so route planning cannot
     * accidentally treat an unloaded chunk as traversable.
     *
     * @param loadedNodes nodes the caller has already confirmed are loaded conveyors
     * @param discoveredConnections directed connections discovered without loading chunks
     */
    public static Map<Node, List<Node>> loadedSnapshot(
            Collection<Node> loadedNodes,
            Map<Node, ? extends Collection<Node>> discoveredConnections) {
        if (loadedNodes == null || discoveredConnections == null) {
            throw new IllegalArgumentException("Snapshot inputs must not be null.");
        }

        TreeSet<Node> orderedLoaded = new TreeSet<>();
        for (Node node : loadedNodes) {
            if (node == null) {
                throw new IllegalArgumentException("Loaded conveyor nodes must not contain null.");
            }
            orderedLoaded.add(node);
        }

        LinkedHashMap<Node, List<Node>> snapshot = new LinkedHashMap<>();
        for (Node source : orderedLoaded) {
            Collection<Node> discovered = discoveredConnections.get(source);
            if (discovered == null || discovered.isEmpty()) {
                snapshot.put(source, List.of());
                continue;
            }

            TreeSet<Node> destinations = new TreeSet<>();
            for (Node destination : discovered) {
                if (destination != null && orderedLoaded.contains(destination)) {
                    destinations.add(destination);
                }
            }
            snapshot.put(source, List.copyOf(destinations));
        }
        return Collections.unmodifiableMap(snapshot);
    }

    /**
     * Finds the shortest directed route from {@code start} to any endpoint.
     * Equal-length choices are resolved lexicographically by block coordinates.
     *
     * @param start starting conveyor node
     * @param endpoints acceptable inventory/output nodes
     * @param connections directed adjacency snapshot; absent nodes have no outgoing edges
     * @param maxVisitedNodes maximum number of distinct nodes admitted to the search
     */
    public static Optional<Route> findRoute(
            Node start,
            Set<Node> endpoints,
            Map<Node, ? extends Collection<Node>> connections,
            int maxVisitedNodes) {
        if (start == null || endpoints == null || connections == null) {
            throw new IllegalArgumentException("Route inputs must not be null.");
        }
        if (maxVisitedNodes < 1) {
            throw new IllegalArgumentException("The route search limit must be positive.");
        }
        for (Node endpoint : endpoints) {
            if (endpoint == null) {
                throw new IllegalArgumentException("Route endpoints must not contain null.");
            }
        }
        if (endpoints.isEmpty()) return Optional.empty();
        if (endpoints.contains(start)) return Optional.of(new Route(List.of(start)));

        ArrayDeque<Node> pending = new ArrayDeque<>();
        Map<Node, Node> previous = new HashMap<>();
        pending.addLast(start);
        previous.put(start, null);

        while (!pending.isEmpty()) {
            Node current = pending.removeFirst();
            Collection<Node> outgoing = connections.get(current);
            if (outgoing == null || outgoing.isEmpty()) continue;

            TreeSet<Node> ordered = new TreeSet<>(NODE_ORDER);
            for (Node candidate : outgoing) {
                if (candidate != null) ordered.add(candidate);
            }

            for (Node next : ordered) {
                if (previous.containsKey(next) || previous.size() >= maxVisitedNodes) continue;
                previous.put(next, current);
                if (endpoints.contains(next)) {
                    return Optional.of(reconstruct(next, previous));
                }
                pending.addLast(next);
            }
        }
        return Optional.empty();
    }

    private static Route reconstruct(Node target, Map<Node, Node> previous) {
        ArrayList<Node> reversed = new ArrayList<>();
        Node cursor = target;
        while (cursor != null) {
            reversed.add(cursor);
            cursor = previous.get(cursor);
        }
        ArrayList<Node> path = new ArrayList<>(reversed.size());
        for (int index = reversed.size() - 1; index >= 0; index--) {
            path.add(reversed.get(index));
        }
        return new Route(path);
    }

    public record Node(int x, int y, int z) implements Comparable<Node> {
        @Override
        public int compareTo(Node other) {
            int byX = Integer.compare(x, other.x);
            if (byX != 0) return byX;
            int byY = Integer.compare(y, other.y);
            return byY != 0 ? byY : Integer.compare(z, other.z);
        }
    }

    public record Route(List<Node> nodes) {
        public Route {
            if (nodes == null || nodes.isEmpty()) {
                throw new IllegalArgumentException("A route must contain at least its start node.");
            }
            nodes = List.copyOf(nodes);
        }

        public Node start() {
            return nodes.getFirst();
        }

        public Node target() {
            return nodes.getLast();
        }

        public int edgeCount() {
            return nodes.size() - 1;
        }
    }
}
