package dev.seakergg.frontierindustries.mechanical.runtime;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ConveyorNetworkSnapshotTest {
    @Test
    void buildsDirectedChainFromRotationAndKineticMetadata() {
        var first = new ConveyorRouteGraph.Node(0, 64, 0);
        var second = new ConveyorRouteGraph.Node(1, 64, 0);
        var third = new ConveyorRouteGraph.Node(2, 64, 0);

        var snapshot = ConveyorNetworkSnapshot.build(
                List.of(first, second, third),
                Map.of(
                        first, new ConveyorNetworkSnapshot.BlockDescriptor("conveyor_belt", -1, 1),
                        second, new ConveyorNetworkSnapshot.BlockDescriptor("conveyor_belt", -1, 1),
                        third, new ConveyorNetworkSnapshot.BlockDescriptor("conveyor_belt", -1, 1)));

        assertEquals(List.of(second), snapshot.get(first));
        assertEquals(List.of(third), snapshot.get(second));
        assertEquals(List.of(), snapshot.get(third));
    }

    @Test
    void reversedKineticDirectionBreaksForwardChainAndDoesNotCreateReverseEdge() {
        var first = new ConveyorRouteGraph.Node(0, 64, 0);
        var second = new ConveyorRouteGraph.Node(1, 64, 0);
        var snapshot = ConveyorNetworkSnapshot.build(
                List.of(first, second),
                Map.of(
                        first, new ConveyorNetworkSnapshot.BlockDescriptor("conveyor_belt", -1, 1),
                        second, new ConveyorNetworkSnapshot.BlockDescriptor("conveyor_belt", -1, -1)));

        assertEquals(List.of(), snapshot.get(first));
        assertEquals(List.of(), snapshot.get(second));
    }

    @Test
    void unloadedAndUnsupportedNodesRemainDisconnected() {
        var loaded = new ConveyorRouteGraph.Node(0, 64, 0);
        var unloaded = new ConveyorRouteGraph.Node(1, 64, 0);
        var snapshot = ConveyorNetworkSnapshot.build(
                List.of(loaded),
                Map.of(
                        loaded, new ConveyorNetworkSnapshot.BlockDescriptor("conveyor_belt", -1, 1),
                        unloaded, new ConveyorNetworkSnapshot.BlockDescriptor("conveyor_belt", -1, 1)));

        assertEquals(Set.of(loaded), snapshot.keySet());
        assertEquals(List.of(), snapshot.get(loaded));
    }

    @Test
    void rejectsInvalidInputsAndDescriptors() {
        assertThrows(IllegalArgumentException.class,
                () -> ConveyorNetworkSnapshot.build(null, Map.of()));
        assertThrows(IllegalArgumentException.class,
                () -> ConveyorNetworkSnapshot.build(List.of(), null));
        assertThrows(IllegalArgumentException.class,
                () -> new ConveyorNetworkSnapshot.BlockDescriptor("", -1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new ConveyorNetworkSnapshot.BlockDescriptor("conveyor_belt", -1, 0));
    }

    @Test
    void resultIsDeeplyImmutable() {
        var first = new ConveyorRouteGraph.Node(0, 64, 0);
        var second = new ConveyorRouteGraph.Node(1, 64, 0);
        var snapshot = ConveyorNetworkSnapshot.build(
                List.of(first, second),
                Map.of(
                        first, new ConveyorNetworkSnapshot.BlockDescriptor("conveyor_belt", -1, 1),
                        second, new ConveyorNetworkSnapshot.BlockDescriptor("conveyor_belt", -1, 1)));

        assertThrows(UnsupportedOperationException.class, () -> snapshot.put(first, List.of()));
        assertThrows(UnsupportedOperationException.class, () -> snapshot.get(first).add(second));
    }
}
