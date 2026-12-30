package dev.seakergg.frontierindustries.mechanical.processing;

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
