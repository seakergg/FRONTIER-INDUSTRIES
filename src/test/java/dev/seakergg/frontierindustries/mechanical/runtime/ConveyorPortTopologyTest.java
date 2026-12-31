package dev.seakergg.frontierindustries.mechanical.runtime;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ConveyorPortTopologyTest {
    private static ConveyorRouteGraph.Node node(int x, int y, int z) {
        return new ConveyorRouteGraph.Node(x, y, z);
    }

    @Test
    void matchesStraightPortsOnlyWhenBothEndsFaceEachOther() {
        var a = node(0, 0, 0);
        var b = node(1, 0, 0);
        var c = node(2, 0, 0);

        var graph = ConveyorPortTopology.discover(List.of(a, b, c), Map.of(
                a, new ConveyorPortTopology.Ports(Set.of(ConveyorPortTopology.Direction.WEST),
                        Set.of(ConveyorPortTopology.Direction.EAST)),
                b, new ConveyorPortTopology.Ports(Set.of(ConveyorPortTopology.Direction.WEST),
                        Set.of(ConveyorPortTopology.Direction.EAST)),
                c, new ConveyorPortTopology.Ports(Set.of(ConveyorPortTopology.Direction.WEST),
                        Set.of())
        ));

        assertEquals(List.of(b), graph.get(a));
        assertEquals(List.of(c), graph.get(b));
        assertEquals(List.of(), graph.get(c));
    }

    @Test
    void connectsCornersAndRejectsMismatchedPorts() {
        var corner = node(0, 0, 0);
        var north = node(0, 0, -1);
        var east = node(1, 0, 0);
        var graph = ConveyorPortTopology.discover(List.of(corner, north, east), Map.of(
                corner, new ConveyorPortTopology.Ports(Set.of(ConveyorPortTopology.Direction.NORTH),
                        Set.of(ConveyorPortTopology.Direction.EAST)),
                north, new ConveyorPortTopology.Ports(Set.of(),
                        Set.of(ConveyorPortTopology.Direction.SOUTH)),
                east, new ConveyorPortTopology.Ports(Set.of(ConveyorPortTopology.Direction.WEST),
                        Set.of())
        ));

        assertEquals(List.of(east), graph.get(corner));
        assertEquals(List.of(corner), graph.get(north));
    }

    @Test
    void splitterCanExposeMultipleOutputsInStableOrder() {
        var splitter = node(0, 0, 0);
        var east = node(1, 0, 0);
        var south = node(0, 0, 1);
        var graph = ConveyorPortTopology.discover(List.of(splitter, south, east), Map.of(
                splitter, ConveyorPortTopology.Ports.splitter(
                        ConveyorPortTopology.Direction.WEST,
                        Set.of(ConveyorPortTopology.Direction.SOUTH,
                                ConveyorPortTopology.Direction.EAST)),
                east, new ConveyorPortTopology.Ports(Set.of(ConveyorPortTopology.Direction.WEST),
                        Set.of()),
                south, new ConveyorPortTopology.Ports(Set.of(ConveyorPortTopology.Direction.NORTH),
                        Set.of())
        ));

        assertEquals(List.of(south, east), graph.get(splitter));
    }

    @Test
    void splitterRoundRobinAdvancesOnlyWhenCallerConfirmsTransfer() {
        var east = node(1, 0, 0);
        var south = node(0, 0, 1);
        var outputs = List.of(east, south);

        assertEquals(south, ConveyorPortTopology.selectOutput(outputs, 0));
        // A blocked transfer keeps the caller's cursor at zero.
        assertEquals(south, ConveyorPortTopology.selectOutput(outputs, 0));
        int cursor = ConveyorPortTopology.nextCursorAfterSuccessfulTransfer(0, outputs.size());
        assertEquals(east, ConveyorPortTopology.selectOutput(outputs, cursor));
        cursor = ConveyorPortTopology.nextCursorAfterSuccessfulTransfer(cursor, outputs.size());
        assertEquals(south, ConveyorPortTopology.selectOutput(outputs, cursor));
        assertEquals(List.of(south, east),
                ConveyorPortTopology.orderedOutputs(List.of(east, south, east)));
        assertThrows(IllegalArgumentException.class,
                () -> ConveyorPortTopology.selectOutput(java.util.Arrays.asList(east, null), 0));
        assertEquals(0, ConveyorPortTopology.nextCursorAfterSuccessfulTransfer(17, 0));
        assertEquals(0, ConveyorPortTopology.nextCursorAfterSuccessfulTransfer(-1, 2));
    }

    @Test
    void unloadedAndOverflowingTargetsAreIgnored() {
        var source = node(Integer.MAX_VALUE, 0, 0);
        var loaded = node(0, 0, 0);
        var graph = ConveyorPortTopology.discover(List.of(source, loaded), Map.of(
                source, new ConveyorPortTopology.Ports(Set.of(),
                        Set.of(ConveyorPortTopology.Direction.EAST)),
                loaded, new ConveyorPortTopology.Ports(Set.of(),
                        Set.of(ConveyorPortTopology.Direction.WEST))
        ));

        assertEquals(List.of(), graph.get(source));
        assertEquals(List.of(), graph.get(loaded));
    }

    @Test
    void portLayoutsAreImmutableAndRejectInvalidInput() {
        var ports = new ConveyorPortTopology.Ports(
                Set.of(ConveyorPortTopology.Direction.WEST),
                Set.of(ConveyorPortTopology.Direction.EAST));
        assertThrows(UnsupportedOperationException.class,
                () -> ports.inputs().add(ConveyorPortTopology.Direction.NORTH));
        assertThrows(IllegalArgumentException.class,
                () -> ConveyorPortTopology.Ports.straight(
                        ConveyorPortTopology.Direction.EAST,
                        ConveyorPortTopology.Direction.EAST));
        assertThrows(IllegalArgumentException.class,
                () -> ConveyorPortTopology.discover(null, Map.of()));
        assertThrows(IllegalArgumentException.class,
                () -> ConveyorPortTopology.discover(java.util.Arrays.asList(node(0, 0, 0), null),
                        Map.of()));
    }
}
