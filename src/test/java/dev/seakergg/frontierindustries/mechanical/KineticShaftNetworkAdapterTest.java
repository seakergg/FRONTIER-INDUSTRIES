package dev.seakergg.frontierindustries.mechanical;

import org.junit.jupiter.api.Test;
import dev.seakergg.frontierindustries.mechanical.processing.MachineProcessingEngine;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class KineticShaftNetworkAdapterTest {
    @Test
    void connectsGeneratorToMachinesUsingResolvedShaftRatios() {
        KineticNetwork network = network("wheel", "gearbox", "press");
        network.setGeneratorOutput("wheel", 16.0, 256.0, 1);

        int connected = KineticShaftNetworkAdapter.connectFromGenerators(
                network,
                List.of(
                        link("gearbox", "wheel", 0.5, false, 0.95),
                        link("gearbox", "press", 0.25, true, 0.90)),
                Set.of("wheel"));

        assertEquals(2, connected);
        var states = network.tick();
        assertTrue(states.get("wheel").powered());
        assertTrue(states.get("gearbox").powered());
        assertEquals(32.0, states.get("gearbox").rpm(), 0.000001);
        assertEquals(8.0, states.get("press").rpm(), 0.000001);
        assertEquals(-1, states.get("press").direction());
    }

    @Test
    void invertsRatioWhenGeneratorIsOnMachineBEnd() {
        KineticNetwork network = network("machine-a", "machine-b");
        network.setGeneratorOutput("machine-b", 20.0, 200.0, 1);

        int connected = KineticShaftNetworkAdapter.connectFromGenerators(
                network,
                List.of(link("machine-a", "machine-b", 4.0, true, 0.8)),
                Set.of("machine-b"));

        assertEquals(1, connected);
        var state = network.tick().get("machine-a");
        assertTrue(state.powered());
        assertEquals(5.0, state.rpm(), 0.000001);
        assertEquals(-1, state.direction());
    }

    @Test
    void createsDeterministicSpanningForestForBranchesAndCycles() {
        KineticNetwork network = network("generator", "branch-a", "branch-b", "shared");
        network.setGeneratorOutput("generator", 12.0, 300.0, 1);

        int connected = KineticShaftNetworkAdapter.connectFromGenerators(
                network,
                List.of(
                        link("branch-a", "shared", 1.0, false, 0.9),
                        link("branch-b", "shared", 1.0, false, 0.9),
                        link("branch-a", "generator", 1.0, false, 0.9),
                        link("branch-b", "generator", 1.0, false, 0.9)),
                Set.of("generator"));

        assertEquals(3, connected);
        var states = network.tick();
        assertTrue(states.get("branch-a").powered());
        assertTrue(states.get("branch-b").powered());
        assertTrue(states.get("shared").powered());
    }

    @Test
    void leavesDisconnectedMachinesStopped() {
        KineticNetwork network = network("generator", "connected", "isolated");
        network.setGeneratorOutput("generator", 10.0, 100.0, 1);

        int connected = KineticShaftNetworkAdapter.connectFromGenerators(
                network,
                List.of(link("connected", "generator", 1.0, false, 0.95)),
                Set.of("generator"));

        assertEquals(1, connected);
        var states = network.tick();
        assertTrue(states.get("connected").powered());
        assertFalse(states.get("isolated").powered());
    }

    @Test
    void rejectsReverseRatioOutsideRuntimeLimit() {
        KineticNetwork network = network("generator", "machine");
        assertThrows(IllegalArgumentException.class,
                () -> KineticShaftNetworkAdapter.connectFromGenerators(
                        network,
                        List.of(link("generator", "machine", 0.01, false, 1.0)),
                        Set.of("machine")));
    }

    @Test
    void physicalShaftPathAppliesGearHousingRatioAndRunsMillstoneRecipe() {
        KineticNetwork network = new KineticNetwork();
        network.registerNode("wheel", new KineticNetwork.NodeSpec(true, 96.0, 640.0, 0.0));
        network.registerNode("gearbox", new KineticNetwork.NodeSpec(false, 64.0, 300.0, 5.0));
        network.registerNode("millstone", new KineticNetwork.NodeSpec(false, 64.0, 300.0, 8.0));
        network.setGeneratorOutput("wheel", 16.0, 256.0, 1);

        int connected = KineticShaftNetworkAdapter.connectFromGenerators(
                network,
                List.of(
                        link("gearbox", "wheel", 1.0, false, 0.99),
                        link("gearbox", "millstone", 1.0, false, 0.99)),
                Set.of("wheel"),
                java.util.Map.of(
                        "gearbox", new KineticShaftNetworkAdapter.TransmissionProfile(2.0, false, 0.95)));

        assertEquals(2, connected);
        var states = network.tick();
        assertTrue(states.get("gearbox").powered());
        assertTrue(states.get("millstone").powered());
        assertEquals(32.0, states.get("gearbox").rpm(), 1e-6);
        assertEquals(32.0, states.get("millstone").rpm(), 1e-6);
        assertTrue(states.get("millstone").torqueNm() >= 8.0);

        var recipe = new MachineProcessingEngine.Recipe(
                "frontier:ground_wheat", "millstone",
                java.util.Map.of("Plant_Crop_Wheat_Item", 10),
                java.util.Map.of("Ingredient_Flour", 1),
                3.0, 6.0, 8.0);
        var millstone = new MachineProcessingEngine.MachineState("millstone", 4, 64);
        millstone.inventory().addItems("Plant_Crop_Wheat_Item", 10);
        var engine = new MachineProcessingEngine();

        var result = engine.tick(millstone, recipe, states.get("millstone"), 1.0);
        assertEquals(MachineProcessingEngine.Status.PROCESSING, result.status());
        assertEquals(1.0, result.progressSeconds(), 1e-9);

        result = engine.tick(millstone, recipe, states.get("millstone"), 1.0);
        assertEquals(MachineProcessingEngine.Status.PROCESSING, result.status());
        assertEquals(2.0, result.progressSeconds(), 1e-9);

        result = engine.tick(millstone, recipe, states.get("millstone"), 1.0);
        assertEquals(MachineProcessingEngine.Status.COMPLETED, result.status());
        assertEquals(0, millstone.inventory().count("Plant_Crop_Wheat_Item"));
        assertEquals(1, millstone.inventory().count("Ingredient_Flour"));
    }

    private static KineticNetwork network(String... ids) {
        KineticNetwork network = new KineticNetwork();
        for (String id : ids) {
            network.registerNode(id, new KineticNetwork.NodeSpec(
                    id.equals("generator") || id.equals("wheel") || id.equals("machine-b"),
                    128.0,
                    2_000.0,
                    0.0));
        }
        return network;
    }

    private static KineticShaftTopology.ShaftLink link(
            String a, String b, double ratio, boolean reverse, double efficiency) {
        return new KineticShaftTopology.ShaftLink(a, b, ratio, reverse, efficiency, 1);
    }
}
