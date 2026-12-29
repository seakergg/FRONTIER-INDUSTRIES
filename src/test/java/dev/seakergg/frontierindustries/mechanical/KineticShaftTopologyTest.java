package dev.seakergg.frontierindustries.mechanical;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class KineticShaftTopologyTest {
    @Test
    void resolvesStraightRunBetweenTwoMachines() {
        KineticShaftTopology topology = new KineticShaftTopology();
        topology.addShaft(pos(1, 0, 0), KineticShaftTopology.Axis.X);
        topology.addShaft(pos(2, 0, 0), KineticShaftTopology.Axis.X);
        var links = topology.resolve(List.of(
                port("press", 0, 0, 0, KineticShaftTopology.Axis.X),
                port("waterwheel", 3, 0, 0, KineticShaftTopology.Axis.X)));
        assertEquals(1, links.size());
        assertEquals("press", links.getFirst().machineA());
        assertEquals("waterwheel", links.getFirst().machineB());
        assertEquals(1.0, links.getFirst().ratio(), 0.000001);
        assertEquals(0.99 * 0.99, links.getFirst().efficiency(), 0.000001);
        assertEquals(2, links.getFirst().segmentCount());
    }

    @Test
    void supportsSeveralPortsOnOneMachineAndConnectsBothAxes() {
        KineticShaftTopology topology = new KineticShaftTopology();
        topology.addShaft(pos(1, 0, 0), KineticShaftTopology.Axis.X);
        topology.addShaft(pos(2, 1, 0), KineticShaftTopology.Axis.Y);
        var links = topology.resolve(List.of(
                port("a_engine", 0, 0, 0, KineticShaftTopology.Axis.X),
                port("b_machine", 2, 0, 0, KineticShaftTopology.Axis.X),
                port("b_machine", 2, 0, 0, KineticShaftTopology.Axis.Y),
                port("c_machine", 2, 2, 0, KineticShaftTopology.Axis.Y)));
        assertEquals(2, links.size());
        assertEquals("a_engine", links.get(0).machineA());
        assertEquals("b_machine", links.get(0).machineB());
        assertEquals("b_machine", links.get(1).machineA());
        assertEquals("c_machine", links.get(1).machineB());
    }

    @Test
    void disconnectedAxisDoesNotTransmitWithoutCoupling() {
        KineticShaftTopology topology = new KineticShaftTopology();
        topology.addShaft(pos(1, 0, 0), KineticShaftTopology.Axis.X);
        topology.addShaft(pos(1, 1, 0), KineticShaftTopology.Axis.Y);
        var links = topology.resolve(List.of(
                port("engine", 0, 0, 0, KineticShaftTopology.Axis.X),
                port("machine", 1, 2, 0, KineticShaftTopology.Axis.Y)));
        assertTrue(links.isEmpty());
    }

    @Test
    void parallelSideBySideShaftsDoNotAccidentallyConnect() {
        KineticShaftTopology topology = new KineticShaftTopology();
        topology.addShaft(pos(1, 0, 0), KineticShaftTopology.Axis.X);
        topology.addShaft(pos(1, 1, 0), KineticShaftTopology.Axis.X);
        var links = topology.resolve(List.of(
                port("engine", 0, 0, 0, KineticShaftTopology.Axis.X),
                port("machine", 1, 2, 0, KineticShaftTopology.Axis.X)));
        assertTrue(links.isEmpty());
    }

    @Test
    void couplingTurnsShaftAndAppliesRatioDirectionAndEfficiency() {
        KineticShaftTopology topology = new KineticShaftTopology();
        topology.addShaft(pos(1, 0, 0), KineticShaftTopology.Axis.X);
        topology.addCoupling(pos(2, 0, 0), KineticShaftTopology.Axis.X, 2.0, true, 0.9);
        topology.addShaft(pos(2, 1, 0), KineticShaftTopology.Axis.Y);
        var links = topology.resolve(List.of(
                port("engine", 0, 0, 0, KineticShaftTopology.Axis.X),
                port("mill", 2, 2, 0, KineticShaftTopology.Axis.Y)));
        assertEquals(1, links.size());
        var link = links.getFirst();
        assertEquals(2.0, link.ratio(), 0.000001);
        assertTrue(link.reverse());
        assertEquals(0.99 * 0.9 * 0.99, link.efficiency(), 0.000001);
        assertEquals(3, link.segmentCount());
    }

    @Test
    void multipleCouplingsComposeDirectionAndRatioDeterministically() {
        KineticShaftTopology topology = new KineticShaftTopology();
        topology.addCoupling(pos(1, 0, 0), KineticShaftTopology.Axis.X, 2.0, true, 0.9);
        topology.addCoupling(pos(2, 0, 0), KineticShaftTopology.Axis.X, 0.5, true, 0.8);
        var links = topology.resolve(List.of(
                port("a", 0, 0, 0, KineticShaftTopology.Axis.X),
                port("b", 3, 0, 0, KineticShaftTopology.Axis.X)));
        assertEquals(1, links.size());
        assertEquals(1.0, links.getFirst().ratio(), 0.000001);
        assertFalse(links.getFirst().reverse());
        assertEquals(0.72, links.getFirst().efficiency(), 0.000001);
    }

    @Test
    void rejectsDuplicateSegmentsDuplicatePortsAndInvalidTransmissionValues() {
        KineticShaftTopology topology = new KineticShaftTopology();
        topology.addShaft(pos(1, 0, 0), KineticShaftTopology.Axis.X);
        assertThrows(IllegalArgumentException.class,
                () -> topology.addShaft(pos(1, 0, 0), KineticShaftTopology.Axis.X));
        assertThrows(IllegalArgumentException.class,
                () -> topology.addCoupling(pos(2, 0, 0), KineticShaftTopology.Axis.X, 0, false, 1));
        assertThrows(IllegalArgumentException.class,
                () -> topology.addCoupling(pos(2, 0, 0), KineticShaftTopology.Axis.X, 1, false, 1.1));
        assertThrows(IllegalArgumentException.class,
                () -> topology.addCoupling(pos(3, 0, 0), KineticShaftTopology.Axis.X, 17, false, 1));
        assertThrows(IllegalArgumentException.class, () -> topology.resolve(List.of(
                port("same", 0, 0, 0, KineticShaftTopology.Axis.X),
                port("same", 0, 0, 0, KineticShaftTopology.Axis.X))));
        assertThrows(IllegalArgumentException.class, () -> topology.resolve(List.of(
                port("same", 0, 0, 0, KineticShaftTopology.Axis.X),
                port("same", 1, 0, 0, KineticShaftTopology.Axis.Y))));
    }

    @Test
    void skipsPathsWhoseCombinedRatioExceedsRuntimeLimit() {
        KineticShaftTopology topology = new KineticShaftTopology();
        topology.addCoupling(pos(1, 0, 0), KineticShaftTopology.Axis.X, 8.0, false, 0.9);
        topology.addCoupling(pos(2, 0, 0), KineticShaftTopology.Axis.X, 4.0, false, 0.9);
        var links = topology.resolve(List.of(
                port("a", 0, 0, 0, KineticShaftTopology.Axis.X),
                port("b", 3, 0, 0, KineticShaftTopology.Axis.X)));
        assertTrue(links.isEmpty());
    }

    @Test
    void removingSegmentBreaksTransmissionImmediately() {
        KineticShaftTopology topology = new KineticShaftTopology();
        var shaft = pos(1, 0, 0);
        topology.addShaft(shaft, KineticShaftTopology.Axis.X);
        assertEquals(1, topology.resolve(List.of(
                port("a", 0, 0, 0, KineticShaftTopology.Axis.X),
                port("b", 2, 0, 0, KineticShaftTopology.Axis.X))).size());
        topology.removeSegment(shaft);
        assertTrue(topology.resolve(List.of(
                port("a", 0, 0, 0, KineticShaftTopology.Axis.X),
                port("b", 2, 0, 0, KineticShaftTopology.Axis.X))).isEmpty());
    }

    private static KineticShaftTopology.BlockPosition pos(int x, int y, int z) {
        return new KineticShaftTopology.BlockPosition(x, y, z);
    }
    private static KineticShaftTopology.MachinePort port(
            String id, int x, int y, int z, KineticShaftTopology.Axis axis) {
        return new KineticShaftTopology.MachinePort(id, pos(x, y, z), axis);
    }
}