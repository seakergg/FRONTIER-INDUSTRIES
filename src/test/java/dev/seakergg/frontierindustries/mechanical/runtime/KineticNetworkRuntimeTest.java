package dev.seakergg.frontierindustries.mechanical.runtime;

import dev.seakergg.frontierindustries.mechanical.KineticMachineCatalog;
import dev.seakergg.frontierindustries.mechanical.KineticNetwork;
import dev.seakergg.frontierindustries.mechanical.KineticShaftNetworkAdapter;
import dev.seakergg.frontierindustries.mechanical.KineticShaftTopology;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class KineticNetworkRuntimeTest {
    @Test
    void foundationMachinesHaveExplicitBalancedTransmissionProfiles() {
        assertProfile("gear_housing", 2.0, false, 0.95);
        assertProfile("mechanical_presser", 0.25, false, 0.90);
        assertProfile("conveyor_belt", 1.0, true, 0.95);
        assertProfile("mixer", 0.75, false, 0.94);
        assertProfile("millstone", 0.50, false, 0.93);
        assertProfile("crushing_wheels", 0.50, false, 0.92);
        assertProfile("saw", 1.50, false, 0.92);
        assertProfile("drill", 1.25, false, 0.90);
        assertProfile("encased_fan", 1.50, false, 0.93);
        assertProfile("pump", 0.75, false, 0.92);
        assertProfile("deployer_arm", 0.50, false, 0.90);
        assertProfile("robot_arm", 0.50, false, 0.90);
        assertThrows(IllegalArgumentException.class, () -> KineticNetworkRuntime.transmissionFor(" "));
    }

    @Test
    void gearboxAndMillstoneApplyTheirRatiosAcrossARealKineticGraph() {
        KineticNetwork network = new KineticNetwork();
        network.registerNode("generator", new KineticMachineCatalog.MachineProfile(
                "test_generator", "test", KineticMachineCatalog.Module.FOUNDATION,
                true, 96, 640, 0, 0, 0, "Rotor", "0,0,0", "Root > Rotor").nodeSpec());
        network.registerNode("gearbox", new KineticMachineCatalog.MachineProfile(
                "gear_housing", "Machine_Gear_Housing", KineticMachineCatalog.Module.FOUNDATION,
                false, 64, 300, 5, 0, 0, "InputShaft", "0,0,0", "Root > InputShaft").nodeSpec());
        network.registerNode("millstone", new KineticMachineCatalog.MachineProfile(
                "millstone", "Machine_Millstone", KineticMachineCatalog.Module.FOUNDATION,
                false, 64, 300, 8, 0, 0, "UpperStone", "0,0,0", "Root > UpperStone").nodeSpec());
        network.setGeneratorOutput("generator", 16.0, 120.0, 1);

        var links = List.of(
                new KineticShaftTopology.ShaftLink("generator", "gearbox", 1.0, false, 1.0, 1),
                new KineticShaftTopology.ShaftLink("gearbox", "millstone", 1.0, false, 1.0, 1));
        Map<String, KineticShaftNetworkAdapter.TransmissionProfile> profiles = Map.of(
                "gearbox", KineticNetworkRuntime.transmissionFor("gear_housing"),
                "millstone", KineticNetworkRuntime.transmissionFor("millstone"));

        assertEquals(2, KineticShaftNetworkAdapter.connectFromGenerators(
                network, links, Set.of("generator"), profiles));
        var states = network.tick();
        assertTrue(states.get("gearbox").powered());
        assertTrue(states.get("millstone").powered());
        assertEquals(32.0, states.get("gearbox").rpm(), 1.0e-9);
        assertEquals(16.0, states.get("millstone").rpm(), 1.0e-9);
        assertTrue(states.get("millstone").torqueNm() > states.get("gearbox").torqueNm());
    }

    @Test
    void steamEngineOutputFeedsThePersistentGeneratorFields() {
        MachineRuntimeComponent machine = new MachineRuntimeComponent("steam_engine");
        machine.applySteamEngineOutput(new KineticNetwork.KineticState(
                24.0, 1, 280.0, true, false));

        assertEquals(24.0, machine.getOutputRpm(), 1.0e-9);
        assertEquals(280.0, machine.getOutputTorqueNm(), 1.0e-9);

        machine.setEnabled(false);
        machine.applySteamEngineOutput(new KineticNetwork.KineticState(
                24.0, 1, 280.0, true, false));
        assertEquals(0.0, machine.getOutputRpm(), 1.0e-9);
        assertEquals(0.0, machine.getOutputTorqueNm(), 1.0e-9);
    }

    @Test
    void steamOutputRejectsNonSteamGeneratorMachines() {
        MachineRuntimeComponent machine = new MachineRuntimeComponent("waterwheel");
        assertThrows(IllegalStateException.class,
                () -> machine.applySteamEngineOutput(KineticNetwork.KineticState.stopped()));
    }

    private static void assertProfile(
            String machineId, double ratio, boolean reverse, double efficiency) {
        var actual = KineticNetworkRuntime.transmissionFor(machineId);
        assertEquals(ratio, actual.ratio(), 1.0e-9, machineId);
        assertEquals(reverse, actual.reverse(), machineId);
        assertEquals(efficiency, actual.efficiency(), 1.0e-9, machineId);
    }
}
