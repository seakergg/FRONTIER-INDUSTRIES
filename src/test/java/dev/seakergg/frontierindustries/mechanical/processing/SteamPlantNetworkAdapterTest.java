package dev.seakergg.frontierindustries.mechanical.processing;

import dev.seakergg.frontierindustries.mechanical.KineticNetwork;
import dev.seakergg.frontierindustries.mechanical.fluid.FluidNetwork;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SteamPlantNetworkAdapterTest {
    private static SteamPlantController.PlantSpec spec() {
        return new SteamPlantController.PlantSpec(
                new SteamCycle.BoilerSpec(100.0, 100.0, 100.0, 1.0, 20.0),
                new SteamCycle.EngineSpec(10.0, 120.0, 30.0, 1.0),
                15.0,
                20.0);
    }

    private static FluidNetwork waterNetwork(String fluidId, double amount) {
        var network = new FluidNetwork();
        network.registerNode("water-source", new FluidNetwork.NodeSpec(
                FluidNetwork.NodeKind.TANK, 100.0, 40.0));
        network.fill("water-source", fluidId, amount);
        return network;
    }

    @Test
    void transfersOnlyAcceptedWaterAndReturnsEngineKineticOutput() {
        var network = waterNetwork("Fluid_Water", 30.0);
        var tick = SteamPlantNetworkAdapter.advanceFromWaterNode(
                network, "water-source", "Fluid_Water",
                spec(), new SteamPlantController.PlantState(
                        new SteamCycle.BoilerState(0.0, 0.0, 0.0)),
                10.0, 1.0);

        assertEquals(15.0, tick.waterTransferred(), 1.0e-9);
        assertEquals(15.0, network.snapshot().get("water-source").volume(), 1.0e-9);
        assertEquals(5.0, tick.state().boiler().water(), 1.0e-9);
        assertEquals(10.0, tick.steamProduced(), 1.0e-9);
        assertEquals(10.0, tick.steamConsumed(), 1.0e-9);
        assertTrue(tick.kineticOutput().powered());
        assertEquals(120.0, tick.kineticOutput().rpm(), 1.0e-9);
        assertEquals(30.0, tick.kineticOutput().torqueNm(), 1.0e-9);
    }

    @Test
    void doesNotConsumeAFluidOfTheWrongType() {
        var network = waterNetwork("Fluid_Lava", 30.0);
        var tick = SteamPlantNetworkAdapter.advanceFromWaterNode(
                network, "water-source", "Fluid_Water",
                spec(), new SteamPlantController.PlantState(
                        new SteamCycle.BoilerState(0.0, 0.0, 0.0)),
                10.0, 1.0);

        assertEquals(0.0, tick.waterTransferred(), 1.0e-9);
        assertEquals(30.0, network.snapshot().get("water-source").volume(), 1.0e-9);
        assertFalse(tick.kineticOutput().powered());
        assertEquals(0.0, tick.steamProduced(), 1.0e-9);
    }

    @Test
    void publishesSteamEngineOutputToConnectedKineticMachines() {
        var water = waterNetwork("Fluid_Water", 30.0);
        var tick = SteamPlantNetworkAdapter.advanceFromWaterNode(
                water, "water-source", "Fluid_Water", spec(),
                new SteamPlantController.PlantState(
                        new SteamCycle.BoilerState(0.0, 0.0, 0.0)),
                10.0, 1.0);

        var kinetic = new KineticNetwork();
        kinetic.registerNode("steam-engine", new KineticNetwork.NodeSpec(
                true, 200.0, 50.0, 0.0));
        kinetic.registerNode("millstone", new KineticNetwork.NodeSpec(
                false, 200.0, 80.0, 0.0));
        kinetic.connect("steam-engine", "millstone", 0.5, false, 0.9);

        SteamPlantNetworkAdapter.publishToKineticNetwork(tick, kinetic, "steam-engine");
        var states = kinetic.tick();

        assertTrue(states.get("steam-engine").powered());
        assertTrue(states.get("millstone").powered());
        assertEquals(120.0, states.get("steam-engine").rpm(), 1.0e-9);
        assertEquals(60.0, states.get("millstone").rpm(), 1.0e-9);
        assertEquals(54.0, states.get("millstone").torqueNm(), 1.0e-9);
    }

    @Test
    void stoppedSteamPlantClearsPreviousGeneratorOutput() {
        var water = waterNetwork("Fluid_Water", 30.0);
        var poweredTick = SteamPlantNetworkAdapter.advanceFromWaterNode(
                water, "water-source", "Fluid_Water", spec(),
                new SteamPlantController.PlantState(
                        new SteamCycle.BoilerState(0.0, 0.0, 0.0)),
                10.0, 1.0);

        var kinetic = new KineticNetwork();
        kinetic.registerNode("steam-engine", new KineticNetwork.NodeSpec(
                true, 200.0, 50.0, 0.0));
        SteamPlantNetworkAdapter.publishToKineticNetwork(poweredTick, kinetic, "steam-engine");
        assertTrue(kinetic.tick().get("steam-engine").powered());

        var stoppedTick = new SteamPlantNetworkAdapter.NetworkTick(
                new SteamPlantController.PlantState(
                        new SteamCycle.BoilerState(0.0, 0.0, 0.0)),
                0.0, 0.0, 0.0, 0.0,
                KineticNetwork.KineticState.stopped());
        SteamPlantNetworkAdapter.publishToKineticNetwork(stoppedTick, kinetic, "steam-engine");

        assertFalse(kinetic.tick().get("steam-engine").powered());
    }

    @Test
    void advanceAndCommitPersistsBoilerStateAndConsumesExactWater() {
        var water = waterNetwork("Fluid_Water", 30.0);
        var plant = new SteamPlantComponent();

        var tick = SteamPlantNetworkAdapter.advanceAndCommit(
                water, "water-source", "Fluid_Water", spec(), plant, 10.0, 1.0);

        assertEquals(15.0, tick.waterTransferred(), 1.0e-9);
        assertEquals(5.0, plant.getWater(), 1.0e-9);
        assertEquals(0.0, plant.getSteam(), 1.0e-9);
        assertEquals(0.0, plant.getStoredHeat(), 1.0e-9);
        assertTrue(tick.kineticOutput().powered());
    }

    @Test
    void disabledPersistentPlantDoesNotConsumeWaterOrChangeStoredContents() {
        var water = waterNetwork("Fluid_Water", 30.0);
        var plant = new SteamPlantComponent();
        plant.apply(new SteamPlantController.PlantState(
                new SteamCycle.BoilerState(4.0, 7.0, 9.0)),
                spec().boiler());
        plant.setEnabled(false);

        var tick = SteamPlantNetworkAdapter.advanceAndCommit(
                water, "water-source", "Fluid_Water", spec(), plant, 10.0, 1.0);

        assertEquals(0.0, tick.waterTransferred(), 1.0e-9);
        assertEquals(30.0, water.snapshot().get("water-source").volume(), 1.0e-9);
        assertEquals(4.0, plant.getWater(), 1.0e-9);
        assertEquals(7.0, plant.getSteam(), 1.0e-9);
        assertEquals(9.0, plant.getStoredHeat(), 1.0e-9);
        assertFalse(tick.kineticOutput().powered());
    }

    @Test
    void rejectsUnknownSourceNode() {
        var network = waterNetwork("Fluid_Water", 30.0);
        assertThrows(IllegalArgumentException.class,
                () -> SteamPlantNetworkAdapter.advanceFromWaterNode(
                        network, "missing", "Fluid_Water",
                        spec(), new SteamPlantController.PlantState(
                                new SteamCycle.BoilerState(0.0, 0.0, 0.0)),
                        10.0, 1.0));
    }
}
