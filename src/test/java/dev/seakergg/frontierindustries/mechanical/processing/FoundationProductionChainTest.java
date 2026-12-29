package dev.seakergg.frontierindustries.mechanical.processing;

import dev.seakergg.frontierindustries.mechanical.KineticNetwork;
import dev.seakergg.frontierindustries.mechanical.KineticShaftNetworkAdapter;
import dev.seakergg.frontierindustries.mechanical.KineticShaftTopology;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class FoundationProductionChainTest {
    private final MachineProcessingEngine engine = new MachineProcessingEngine();

    @Test
    void sawCutsPressedIronPlateIntoTwoMetalStrips() {
        var recipe = MachineRecipeCatalog.byId("frontier:cut_iron_strips");
        var machine = new MachineProcessingEngine.MachineState("saw", 4, 64);
        machine.inventory().addItems("Frontier_Iron_Plate", 1);

        var powered = powerFor("saw", 12.0, 40.0);
        var first = engine.tick(machine, recipe, powered, 1.0);
        assertEquals(MachineProcessingEngine.Status.PROCESSING, first.status());
        assertEquals(0, machine.inventory().count("Frontier_Iron_Plate"));
        assertEquals(0, machine.inventory().count("Frontier_Metal_Strip"));

        var result = engine.tick(machine, recipe, powered, 1.0);
        result = engine.tick(machine, recipe, powered, 1.0);
        result = engine.tick(machine, recipe, powered, 1.0);
        assertEquals(MachineProcessingEngine.Status.COMPLETED, result.status());
        assertEquals(2, machine.inventory().count("Frontier_Metal_Strip"));
        assertEquals(1, machine.completedBatches());
    }

    @Test
    void drillTurnsTwoMetalStripsIntoOneGearBlank() {
        var recipe = MachineRecipeCatalog.byId("frontier:drilled_gear_blank");
        var machine = new MachineProcessingEngine.MachineState("drill", 4, 64);
        machine.inventory().addItems("Frontier_Metal_Strip", 2);

        var powered = powerFor("drill", 12.0, 40.0);
        var result = engine.tick(machine, recipe, powered, 1.0);
        assertEquals(MachineProcessingEngine.Status.PROCESSING, result.status());
        for (int i = 0; i < 4; i++) {
            result = engine.tick(machine, recipe, powered, 1.0);
        }

        assertEquals(MachineProcessingEngine.Status.COMPLETED, result.status());
        assertEquals(0, machine.inventory().count("Frontier_Metal_Strip"));
        assertEquals(1, machine.inventory().count("Frontier_Gear_Blank"));
    }

    @Test
    void craftingGridAssemblesDrilledBlankAndPlateIntoFinishedGear() {
        var recipe = MachineRecipeCatalog.byId("frontier:assembled_gear");
        var machine = new MachineProcessingEngine.MachineState("crafting_grid", 4, 64);
        machine.inventory().addItems("Frontier_Gear_Blank", 1);
        machine.inventory().addItems("Frontier_Iron_Plate", 1);

        var powered = powerFor("crafting_grid", 16.0, 60.0);
        MachineProcessingEngine.TickResult result = null;
        for (int i = 0; i < 6; i++) {
            result = engine.tick(machine, recipe, powered, 1.0);
        }

        assertNotNull(result);
        assertEquals(MachineProcessingEngine.Status.COMPLETED, result.status());
        assertEquals(0, machine.inventory().count("Frontier_Gear_Blank"));
        assertEquals(0, machine.inventory().count("Frontier_Iron_Plate"));
        assertEquals(1, machine.inventory().count("Frontier_Gear"));
    }

    @Test
    void productionLineTransfersPowerThroughShaftsAndGearHousing() {
        KineticNetwork network = new KineticNetwork();
        network.registerNode("wheel", new KineticNetwork.NodeSpec(true, 96, 640, 0));
        network.registerNode("gearbox", new KineticNetwork.NodeSpec(false, 64, 300, 5));
        network.registerNode("saw", new KineticNetwork.NodeSpec(false, 64, 300, 8));
        network.registerNode("drill", new KineticNetwork.NodeSpec(false, 64, 300, 8));
        network.setGeneratorOutput("wheel", 16, 256, 1);

        int connections = KineticShaftNetworkAdapter.connectFromGenerators(
                network,
                List.of(
                        link("gearbox", "wheel"),
                        link("gearbox", "saw"),
                        link("saw", "drill")),
                Set.of("wheel"),
                Map.of("gearbox",
                        new KineticShaftNetworkAdapter.TransmissionProfile(2, false, 0.95)));

        assertEquals(3, connections);
        var states = network.tick();
        assertTrue(states.get("saw").powered());
        assertTrue(states.get("drill").powered());
        assertTrue(states.get("saw").rpm() >= 8.0);
        assertTrue(states.get("drill").torqueNm() >= 10.0);
    }

    @Test
    void recipesAreBoundToTheirOwnMachinesAndUseRegisteredFrontierItems() {
        var saw = MachineRecipeCatalog.byId("frontier:cut_iron_strips");
        var drill = MachineRecipeCatalog.byId("frontier:drilled_gear_blank");

        assertEquals("saw", saw.machineId());
        assertEquals(Map.of("Frontier_Iron_Plate", 1), saw.inputs());
        assertEquals(Map.of("Frontier_Metal_Strip", 2), saw.outputs());
        assertEquals("drill", drill.machineId());
        assertEquals(Map.of("Frontier_Metal_Strip", 2), drill.inputs());
        assertEquals(Map.of("Frontier_Gear_Blank", 1), drill.outputs());
    }

    private static KineticNetwork.KineticState powerFor(String machine, double rpm, double torque) {
        assertTrue(machine.equals("saw") || machine.equals("drill") || machine.equals("crafting_grid"));
        return new KineticNetwork.KineticState(rpm, 1, torque, true, false);
    }

    private static KineticShaftTopology.ShaftLink link(String a, String b) {
        String first = a.compareTo(b) < 0 ? a : b;
        String second = a.compareTo(b) < 0 ? b : a;
        return new KineticShaftTopology.ShaftLink(first, second, 1.0, false, 0.99, 1);
    }
}
