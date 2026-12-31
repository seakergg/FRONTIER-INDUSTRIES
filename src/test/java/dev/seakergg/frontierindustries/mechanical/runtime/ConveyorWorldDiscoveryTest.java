package dev.seakergg.frontierindustries.mechanical.runtime;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ConveyorWorldDiscoveryTest {
    private static final ConveyorNetworkSnapshot.BlockDescriptor BELT =
            new ConveyorNetworkSnapshot.BlockDescriptor("conveyor_belt", 0, 1);

    @Test
    void discoversOnlyConnectedLoadedConveyorsInStableBreadthFirstOrder() {
        ConveyorRouteGraph.Node origin = node(0, 0, 0);
        ConveyorRouteGraph.Node east = node(1, 0, 0);
        ConveyorRouteGraph.Node west = node(-1, 0, 0);
        ConveyorRouteGraph.Node above = node(0, 1, 0);
        ConveyorRouteGraph.Node south = node(0, 0, 1);
        ConveyorRouteGraph.Node isolated = node(20, 0, 0);
        FakeAccess access = new FakeAccess(
                Set.of(origin, east, west, above, south, isolated),
                Set.of(origin, east, west, above, south, isolated));

        Map<ConveyorRouteGraph.Node, ConveyorNetworkSnapshot.BlockDescriptor> result =
                ConveyorWorldDiscovery.discoverLoaded(origin, access);

        assertEquals(List.of(origin, east, west, above, south), new ArrayList<>(result.keySet()));
        assertFalse(result.containsKey(isolated));
        assertEquals(5, access.reads.size());
        assertTrue(access.reads.containsAll(result.keySet()));
        assertThrows(UnsupportedOperationException.class, () -> result.put(isolated, BELT));
    }

    @Test
    void ignoresUnloadedAndNonConveyorNeighborsWithoutReadingUnloadedStorage() {
        ConveyorRouteGraph.Node origin = node(0, 0, 0);
        ConveyorRouteGraph.Node loadedNonConveyor = node(1, 0, 0);
        ConveyorRouteGraph.Node unloaded = node(-1, 0, 0);
        ConveyorRouteGraph.Node beyondGap = node(-2, 0, 0);
        FakeAccess access = new FakeAccess(
                Set.of(origin, loadedNonConveyor, beyondGap),
                Set.of(origin, loadedNonConveyor, beyondGap));
        access.nonConveyors.add(loadedNonConveyor);

        Map<ConveyorRouteGraph.Node, ConveyorNetworkSnapshot.BlockDescriptor> result =
                ConveyorWorldDiscovery.discoverLoaded(origin, access);

        assertEquals(Map.of(origin, BELT), result);
        assertFalse(access.reads.contains(unloaded));
        assertFalse(result.containsKey(beyondGap));
    }

    @Test
    void discoveryStopsAtTheHardNodeLimit() {
        ConveyorRouteGraph.Node origin = node(0, 0, 0);
        Set<ConveyorRouteGraph.Node> line = new HashSet<>();
        for (int x = -300; x <= 300; x++) line.add(node(x, 0, 0));
        FakeAccess access = new FakeAccess(line, line);

        Map<ConveyorRouteGraph.Node, ConveyorNetworkSnapshot.BlockDescriptor> result =
                ConveyorWorldDiscovery.discoverLoaded(origin, access);

        assertEquals(ConveyorWorldDiscovery.MAX_DISCOVERED_NODES, result.size());
        assertTrue(result.containsKey(origin));
        assertTrue(result.keySet().stream().allMatch(line::contains));
    }

    @Test
    void discoveredWorldComponentBuildsDirectedSnapshotAndRespectsReversedBelts() {
        ConveyorRouteGraph.Node first = node(0, 0, 0);
        ConveyorRouteGraph.Node second = node(1, 0, 0);
        ConveyorRouteGraph.Node third = node(2, 0, 0);
        Map<ConveyorRouteGraph.Node, ConveyorNetworkSnapshot.BlockDescriptor> descriptors = Map.of(
                first, new ConveyorNetworkSnapshot.BlockDescriptor("conveyor_belt", -1, 1),
                second, new ConveyorNetworkSnapshot.BlockDescriptor("conveyor_belt", -1, 1),
                third, new ConveyorNetworkSnapshot.BlockDescriptor("conveyor_belt", -1, -1));
        FakeAccess access = new FakeAccess(
                Set.of(first, second, third), Set.of(first, second, third)) {
            @Override
            public ConveyorNetworkSnapshot.BlockDescriptor read(ConveyorRouteGraph.Node position) {
                if (!isLoaded(position)) {
                    throw new AssertionError("Attempted to read an unloaded position.");
                }
                reads.add(position);
                return descriptors.get(position);
            }
        };

        Map<ConveyorRouteGraph.Node, ConveyorNetworkSnapshot.BlockDescriptor> discovered =
                ConveyorWorldDiscovery.discoverLoaded(first, access);
        Map<ConveyorRouteGraph.Node, List<ConveyorRouteGraph.Node>> snapshot =
                ConveyorNetworkSnapshot.build(discovered.keySet(), discovered);

        assertEquals(List.of(second), snapshot.get(first));
        assertEquals(List.of(), snapshot.get(second));
        assertEquals(List.of(), snapshot.get(third));
        assertEquals(3, discovered.size());
    }

    @Test
    void rejectsNullInputsAndReturnsEmptyForUnloadedOrigin() {
        ConveyorRouteGraph.Node origin = node(0, 0, 0);
        FakeAccess empty = new FakeAccess(Set.of(), Set.of());

        assertThrows(IllegalArgumentException.class,
                () -> ConveyorWorldDiscovery.discoverLoaded(null, empty));
        assertThrows(IllegalArgumentException.class,
                () -> ConveyorWorldDiscovery.discoverLoaded(origin, null));
        assertTrue(ConveyorWorldDiscovery.discoverLoaded(origin, empty).isEmpty());
        assertTrue(empty.reads.isEmpty());
    }

    @Test
    void doesNotOverflowCoordinatesAtIntegerBoundaries() {
        ConveyorRouteGraph.Node origin = node(Integer.MAX_VALUE, 0, 0);
        FakeAccess access = new FakeAccess(Set.of(origin), Set.of(origin));

        Map<ConveyorRouteGraph.Node, ConveyorNetworkSnapshot.BlockDescriptor> result =
                ConveyorWorldDiscovery.discoverLoaded(origin, access);

        assertEquals(Map.of(origin, BELT), result);
    }

    private static ConveyorRouteGraph.Node node(int x, int y, int z) {
        return new ConveyorRouteGraph.Node(x, y, z);
    }

    private static final class FakeAccess implements ConveyorWorldDiscovery.LoadedBlockAccess {
        private final Set<ConveyorRouteGraph.Node> loaded;
        private final Set<ConveyorRouteGraph.Node> conveyors;
        private final Set<ConveyorRouteGraph.Node> nonConveyors = new HashSet<>();
        private final List<ConveyorRouteGraph.Node> reads = new ArrayList<>();

        private FakeAccess(Set<ConveyorRouteGraph.Node> loaded,
                           Set<ConveyorRouteGraph.Node> conveyors) {
            this.loaded = Set.copyOf(loaded);
            this.conveyors = Set.copyOf(conveyors);
        }

        @Override
        public boolean isLoaded(ConveyorRouteGraph.Node position) {
            return loaded.contains(position);
        }

        @Override
        public ConveyorNetworkSnapshot.BlockDescriptor read(ConveyorRouteGraph.Node position) {
            if (!isLoaded(position)) throw new AssertionError("Attempted to read an unloaded position.");
            reads.add(position);
            return conveyors.contains(position) && !nonConveyors.contains(position) ? BELT : null;
        }
    }
}
