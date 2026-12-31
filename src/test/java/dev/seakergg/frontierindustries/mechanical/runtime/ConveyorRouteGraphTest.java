package dev.seakergg.frontierindustries.mechanical.runtime;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ConveyorRouteGraphTest {
    private static ConveyorRouteGraph.Node node(int x, int y, int z) {
        return new ConveyorRouteGraph.Node(x, y, z);
    }

    @Test
    void loadedSnapshotDropsUnloadedNodesAndSortsUniqueConnections() {
        var start = node(0, 0, 0);
        var east = node(1, 0, 0);
        var north = node(0, 0, 1);
        var unloaded = node(2, 0, 0);

        var snapshot = ConveyorRouteGraph.loadedSnapshot(
                List.of(north, start, east),
                Map.of(
                        start, List.of(unloaded, north, east, east),
                        east, List.of(start, unloaded),
                        north, List.of(start)
                ));

        assertEquals(List.of(north, east), snapshot.get(start));
        assertEquals(List.of(start), snapshot.get(east));
        assertEquals(List.of(start), snapshot.get(north));
        assertFalse(snapshot.containsKey(unloaded));
        assertThrows(UnsupportedOperationException.class,
                () -> snapshot.put(unloaded, List.of()));
        assertThrows(UnsupportedOperationException.class,
                () -> snapshot.get(start).add(unloaded));
        assertThrows(IllegalArgumentException.class,
                () -> ConveyorRouteGraph.loadedSnapshot(
                        java.util.Arrays.asList(start, null), Map.of()));
        assertThrows(IllegalArgumentException.class,
                () -> ConveyorRouteGraph.findRoute(start,
                        new java.util.HashSet<>(java.util.Arrays.asList(east, null)),
                        Map.of(), 8));
    }

    @Test
    void findsShortestDirectedRouteToAnyOutput() {
        var start = node(0, 64, 0);
        var near = node(1, 64, 0);
        var far = node(0, 64, 1);
        var output = node(2, 64, 0);

        var route = ConveyorRouteGraph.findRoute(start, Set.of(output), Map.of(
                start, List.of(far, near),
                near, List.of(output),
                far, List.of(node(0, 64, 2))
        ), 16).orElseThrow();

        assertEquals(List.of(start, near, output), route.nodes());
        assertEquals(2, route.edgeCount());
        assertEquals(output, route.target());
    }

    @Test
    void resolvesEqualLengthBranchesByCoordinateOrder() {
        var start = node(0, 0, 0);
        var lower = node(-1, 0, 0);
        var higher = node(1, 0, 0);
        var output = node(0, 0, 1);

        var route = ConveyorRouteGraph.findRoute(start, Set.of(output), Map.of(
                start, List.of(higher, lower),
                lower, List.of(output),
                higher, List.of(output)
        ), 8).orElseThrow();

        assertEquals(List.of(start, lower, output), route.nodes());
    }

    @Test
    void cyclesAndDuplicateEdgesDoNotRepeatNodes() {
        var start = node(0, 0, 0);
        var middle = node(1, 0, 0);
        var loop = node(1, 0, 1);
        var output = node(2, 0, 0);

        var route = ConveyorRouteGraph.findRoute(start, Set.of(output), Map.of(
                start, List.of(middle, middle),
                middle, List.of(start, loop, output),
                loop, List.of(middle, start)
        ), 8).orElseThrow();

        assertEquals(List.of(start, middle, output), route.nodes());
        assertEquals(route.nodes().size(), Set.copyOf(route.nodes()).size());
    }

    @Test
    void doesNotTraverseBeyondTheConfiguredNodeBudget() {
        var start = node(0, 0, 0);
        var first = node(1, 0, 0);
        var output = node(2, 0, 0);

        assertTrue(ConveyorRouteGraph.findRoute(start, Set.of(output), Map.of(
                start, List.of(first),
                first, List.of(output)
        ), 2).isEmpty());
        assertTrue(ConveyorRouteGraph.findRoute(start, Set.of(output), Map.of(
                start, List.of(first),
                first, List.of(output)
        ), 3).isPresent());
    }

    @Test
    void rejectsInvalidBudgetAndHandlesStartAsAnEndpoint() {
        var start = node(0, 0, 0);
        assertThrows(IllegalArgumentException.class,
                () -> ConveyorRouteGraph.findRoute(start, Set.of(), Map.of(), 0));
        assertEquals(List.of(start), ConveyorRouteGraph.findRoute(
                start, Set.of(start), Map.of(), 1).orElseThrow().nodes());
    }

    @Test
    void missingOrUnloadedConnectionsAreDeadEnds() {
        var start = node(0, 0, 0);
        var unloaded = node(1, 0, 0);
        var output = node(2, 0, 0);

        assertTrue(ConveyorRouteGraph.findRoute(start, Set.of(output), Map.of(
                start, List.of(unloaded)
        ), 8).isEmpty());
    }
}
