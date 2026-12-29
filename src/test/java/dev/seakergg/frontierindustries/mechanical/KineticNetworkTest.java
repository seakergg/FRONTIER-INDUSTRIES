package dev.seakergg.frontierindustries.mechanical;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class KineticNetworkTest {
    @Test void waterwheelDrivesGearboxPressAndConveyorAsOneNetwork() {
        KineticNetwork network = new KineticNetwork();
        network.registerNode("wheel", profile("waterwheel").nodeSpec());
        network.registerNode("gearbox", profile("gear_housing").nodeSpec());
        network.registerNode("press", profile("mechanical_presser").nodeSpec());
        network.registerNode("belt", profile("conveyor_belt").nodeSpec());
        network.setGeneratorOutput("wheel", 16, 256, 1);
        network.connect("wheel", "gearbox", 2.0, false, 0.95);
        network.connect("gearbox", "press", 0.25, false, 0.90);
        network.connect("gearbox", "belt", 1.0, true, 0.95);
        var state = network.tick();
        assertEquals(16, state.get("wheel").rpm(), 0.0001);
        assertEquals(32, state.get("gearbox").rpm(), 0.0001);
        assertEquals(8, state.get("press").rpm(), 0.0001);
        assertEquals(-32, state.get("belt").signedRpm(), 0.0001);
        assertTrue(state.get("press").powered());
        assertTrue(state.get("belt").powered());
        assertEquals(299.76, state.get("press").torqueNm(), 0.01);
    }

    private static KineticMachineCatalog.MachineProfile profile(String id) {
        return KineticMachineCatalog.MACHINES.stream()
                .filter(machine -> machine.id().equals(id))
                .findFirst()
                .orElseThrow();
    }

    @Test void rejectsCyclesAndSecondDriver() {
        KineticNetwork network = new KineticNetwork();
        var spec = new KineticNetwork.NodeSpec(false, 64, 300, 0);
        network.registerNode("a", new KineticNetwork.NodeSpec(true, 64, 300, 0));
        network.registerNode("b", spec);
        network.registerNode("c", spec);
        network.setGeneratorOutput("a", 12, 100, 1);
        network.connect("a", "b", 1, false, 1);
        assertThrows(IllegalStateException.class, () -> network.connect("a", "b", 1, false, 1));
        network.connect("b", "c", 1, false, 1);
        assertThrows(IllegalArgumentException.class, () -> network.connect("c", "a", 1, false, 1));
    }

    @Test void overloadStopsMachineAndDownstreamPower() {
        KineticNetwork network = new KineticNetwork();
        network.registerNode("wheel", new KineticNetwork.NodeSpec(true, 24, 320, 0));
        network.registerNode("press", new KineticNetwork.NodeSpec(false, 16, 20, 1));
        network.registerNode("belt", new KineticNetwork.NodeSpec(false, 64, 300, 0));
        network.setGeneratorOutput("wheel", 12, 100, 1);
        network.connect("wheel", "press", 0.25, false, 1);
        network.connect("press", "belt", 1, false, 1);
        var state = network.tick();
        assertTrue(state.get("press").overloaded());
        assertFalse(state.get("press").powered());
        assertFalse(state.get("belt").powered());
    }

    @Test void disconnectedNodeHasNoStaleKineticState() {
        KineticNetwork network = new KineticNetwork();
        network.registerNode("wheel", new KineticNetwork.NodeSpec(true, 24, 320, 0));
        network.registerNode("idle", new KineticNetwork.NodeSpec(false, 24, 320, 0));
        network.setGeneratorOutput("wheel", 12, 100, 1);
        assertFalse(network.tick().get("idle").powered());
    }

    @Test void validatesProfilesAndNodeRatings() {
        assertEquals(36, KineticMachineCatalog.MACHINES.size());
        assertEquals(24, KineticMachineCatalog.inModule(KineticMachineCatalog.Module.FOUNDATION).size());
        assertEquals(6, KineticMachineCatalog.inModule(KineticMachineCatalog.Module.ESSENCE).size());
        assertEquals(6, KineticMachineCatalog.inModule(KineticMachineCatalog.Module.VEHICLES).size());
        assertTrue(KineticMachineCatalog.MACHINES.stream().allMatch(m -> !m.pivot().isBlank() && !m.pivotCoordinates().isBlank()));
        assertThrows(IllegalArgumentException.class, () -> new KineticNetwork.NodeSpec(false, 0, 10, 0));
    }
}
