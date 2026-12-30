package dev.seakergg.frontierindustries.mechanical.processing;

import dev.seakergg.frontierindustries.mechanical.fluid.FluidStorageComponent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SteamPlantRuntimeControllerTest {
    private static final SteamCycle.BoilerSpec BOILER =
            new SteamCycle.BoilerSpec(100.0, 100.0, 100.0, 1.0, 20.0);
    private static final SteamFuelSystem.BurnerSpec BURNER_SPEC =
            new SteamFuelSystem.BurnerSpec(8.0, 5.0);
    private static final SteamFuelSystem.FuelProfile FUEL =
            new SteamFuelSystem.FuelProfile("test:coal", 10.0, 5.0);
    private static final SteamPlantController.PlantSpec PLANT_SPEC =
            new SteamPlantController.PlantSpec(
                    BOILER,
                    new SteamCycle.EngineSpec(10.0, 120.0, 30.0, 1.0),
                    15.0,
                    20.0);

    private static FluidStorageComponent waterSource(String fluidId, double volume) {
        var source = new FluidStorageComponent();
        if (volume > 0.0) source.fill(fluidId, volume);
        return source;
    }

    private static SteamBurnerComponent loadedBurner() {
        var burner = new SteamBurnerComponent();
        burner.refuel(BURNER_SPEC, FUEL, 2);
        return burner;
    }

    @Test
    void burnsFuelTransfersWaterAndPublishesSteamEngineOutputInOneTick() {
        var tank = waterSource("Fluid_Water", 30.0);
        var plant = new SteamPlantComponent();
        var burner = loadedBurner();

        var tick = SteamPlantRuntimeController.advance(
                tank, "Fluid_Water", plant, BOILER, burner,
                BURNER_SPEC, FUEL, PLANT_SPEC, 1.0);

        assertEquals(15.0, tick.plantTick().waterTransferred(), 1.0e-9);
        assertEquals(10.0, tank.getVolume(), 1.0e-9);
        assertEquals(10.0, plant.getWater(), 1.0e-9);
        assertEquals(0.0, plant.getSteam(), 1.0e-9);
        assertEquals(0.0, plant.getStoredHeat(), 1.0e-9);
        assertEquals(0.1, tick.fuelConsumed(), 1.0e-9);
        assertEquals(5.0, tick.heatGenerated(), 1.0e-9);
        assertTrue(tick.kineticOutput().powered());
        assertEquals(60.0, tick.kineticOutput().rpm(), 1.0e-9);
        assertEquals(15.0, tick.kineticOutput().torqueNm(), 1.0e-9);
        assertEquals(1.9, burner.getFuelUnits(), 1.0e-9);
    }

    @Test
    void wrongFluidDoesNotTransferButGeneratedHeatIsStored() {
        var tank = waterSource("Fluid_Lava", 30.0);
        var plant = new SteamPlantComponent();
        var burner = loadedBurner();

        var tick = SteamPlantRuntimeController.advance(
                tank, "Fluid_Water", plant, BOILER, burner,
                BURNER_SPEC, FUEL, PLANT_SPEC, 1.0);

        assertEquals(0.0, tick.plantTick().waterTransferred(), 1.0e-9);
        assertEquals(25.0, tank.getVolume(), 1.0e-9);
        assertEquals("Fluid_Lava", tank.getFluidId());
        assertEquals(5.0, plant.getStoredHeat(), 1.0e-9);
        assertFalse(tick.kineticOutput().powered());
    }

    @Test
    void disabledPlantDoesNotBurnFuelOrDrainWater() {
        var tank = waterSource("Fluid_Water", 30.0);
        var plant = new SteamPlantComponent();
        plant.setEnabled(false);
        var burner = loadedBurner();

        var tick = SteamPlantRuntimeController.advance(
                tank, "Fluid_Water", plant, BOILER, burner,
                BURNER_SPEC, FUEL, PLANT_SPEC, 1.0);

        assertEquals(25.0, tank.getVolume(), 1.0e-9);
        assertEquals(2.0, burner.getFuelUnits(), 1.0e-9);
        assertEquals(0.0, burner.getBurnTimeRemaining(), 1.0e-9);
        assertEquals(0.0, plant.getStoredHeat(), 1.0e-9);
        assertFalse(tick.kineticOutput().powered());
    }

    @Test
    void disabledWaterTankKeepsItsContentsWhileFuelHeatCanAccumulate() {
        var tank = waterSource("Fluid_Water", 30.0);
        tank.setEnabled(false);
        var plant = new SteamPlantComponent();
        var burner = loadedBurner();

        var tick = SteamPlantRuntimeController.advance(
                tank, "Fluid_Water", plant, BOILER, burner,
                BURNER_SPEC, FUEL, PLANT_SPEC, 1.0);

        assertEquals(25.0, tank.getVolume(), 1.0e-9);
        assertEquals(0.0, tick.plantTick().waterTransferred(), 1.0e-9);
        assertEquals(5.0, plant.getStoredHeat(), 1.0e-9);
        assertEquals(1.9, burner.getFuelUnits(), 1.0e-9);
    }

    @Test
    void retainsProducedSteamUntilAnAdjacentEngineIsConnected() {
        var tank = waterSource("Fluid_Water", 30.0);
        var plant = new SteamPlantComponent();
        var burner = loadedBurner();

        var tick = SteamPlantRuntimeController.advance(
                tank, "Fluid_Water", plant, BOILER, burner,
                BURNER_SPEC, FUEL, PLANT_SPEC, 1.0, false);

        assertEquals(5.0, plant.getSteam(), 1.0e-9);
        assertEquals(0.0, tick.plantTick().steamConsumed(), 1.0e-9);
        assertFalse(tick.kineticOutput().powered());
        assertEquals(25.0, tank.getVolume(), 1.0e-9);
    }

    @Test
    void rejectsMismatchedBoilerSpecBeforeChangingPersistentState() {
        var tank = waterSource("Fluid_Water", 30.0);
        var plant = new SteamPlantComponent();
        var burner = loadedBurner();
        var differentBoiler = new SteamCycle.BoilerSpec(90.0, 100.0, 100.0, 1.0, 20.0);

        assertThrows(IllegalArgumentException.class, () ->
                SteamPlantRuntimeController.advance(
                        tank, "Fluid_Water", plant, differentBoiler, burner,
                        BURNER_SPEC, FUEL, PLANT_SPEC, 1.0));
        assertEquals(25.0, tank.getVolume(), 1.0e-9);
        assertEquals(2.0, burner.getFuelUnits(), 1.0e-9);
        assertEquals(0.0, plant.getStoredHeat(), 1.0e-9);
    }
}
