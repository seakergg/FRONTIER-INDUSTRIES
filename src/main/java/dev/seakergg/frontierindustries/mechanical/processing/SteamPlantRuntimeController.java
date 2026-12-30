package dev.seakergg.frontierindustries.mechanical.processing;

import dev.seakergg.frontierindustries.mechanical.KineticNetwork;
import dev.seakergg.frontierindustries.mechanical.fluid.FluidNetwork;
import dev.seakergg.frontierindustries.mechanical.fluid.FluidStorageComponent;

import java.util.Objects;

/**
 * Transactional coordinator for persistent burner, boiler and water-tank state.
 *
 * It stages burner and boiler changes on copies, calculates the water transfer
 * against a temporary fluid graph, then commits the exact tank drain and both
 * staged component states. The server tick owner supplies the configured fuel
 * and plant profiles and remains responsible for publishing kinetic output.
 */
public final class SteamPlantRuntimeController {
    private static final double EPSILON = 1.0e-8;

    private SteamPlantRuntimeController() {
    }

    public record RuntimeTick(
            SteamPlantNetworkAdapter.NetworkTick plantTick,
            double fuelConsumed,
            double heatGenerated) {
        public RuntimeTick {
            Objects.requireNonNull(plantTick, "plantTick");
            if (!Double.isFinite(fuelConsumed) || fuelConsumed < 0.0
                    || !Double.isFinite(heatGenerated) || heatGenerated < 0.0) {
                throw new IllegalArgumentException("Fuel and heat results must be finite and non-negative.");
            }
        }

        public KineticNetwork.KineticState kineticOutput() {
            return plantTick.kineticOutput();
        }
    }

    public static RuntimeTick advance(
            FluidStorageComponent waterSource,
            String waterFluidId,
            SteamPlantComponent plant,
            SteamCycle.BoilerSpec boilerSpec,
            SteamBurnerComponent burner,
            SteamFuelSystem.BurnerSpec burnerSpec,
            SteamFuelSystem.FuelProfile fuelProfile,
            SteamPlantController.PlantSpec plantSpec,
            double deltaSeconds) {
        return advance(waterSource, waterFluidId, plant, boilerSpec, burner,
                burnerSpec, fuelProfile, plantSpec, deltaSeconds, true);
    }

    public static RuntimeTick advance(
            FluidStorageComponent waterSource,
            String waterFluidId,
            SteamPlantComponent plant,
            SteamCycle.BoilerSpec boilerSpec,
            SteamBurnerComponent burner,
            SteamFuelSystem.BurnerSpec burnerSpec,
            SteamFuelSystem.FuelProfile fuelProfile,
            SteamPlantController.PlantSpec plantSpec,
            double deltaSeconds,
            boolean engineConnected) {
        Objects.requireNonNull(waterSource, "waterSource");
        Objects.requireNonNull(plant, "plant");
        Objects.requireNonNull(boilerSpec, "boilerSpec");
        Objects.requireNonNull(burner, "burner");
        Objects.requireNonNull(burnerSpec, "burnerSpec");
        Objects.requireNonNull(fuelProfile, "fuelProfile");
        Objects.requireNonNull(plantSpec, "plantSpec");
        if (waterFluidId == null || waterFluidId.isBlank()) {
            throw new IllegalArgumentException("Water fluid ID cannot be blank.");
        }
        if (!Double.isFinite(deltaSeconds) || deltaSeconds <= 0.0) {
            throw new IllegalArgumentException("deltaSeconds must be finite and positive.");
        }
        if (plantSpec.boiler() != boilerSpec) {
            if (!plantSpec.boiler().equals(boilerSpec)) {
                throw new IllegalArgumentException("Plant and runtime boiler specifications must match.");
            }
        }

        SteamPlantComponent stagedPlant = (SteamPlantComponent) plant.clone();
        SteamBurnerComponent stagedBurner = (SteamBurnerComponent) burner.clone();
        double heatGenerated = 0.0;
        double fuelConsumed = 0.0;

        if (stagedPlant.isEnabled()) {
            SteamFuelSystem.BurnTick burn = stagedBurner.advance(
                    burnerSpec, fuelProfile, deltaSeconds);
            heatGenerated = burn.heatGenerated();
            fuelConsumed = burn.fuelConsumed();
        }

        FluidNetwork waterNetwork = new FluidNetwork();
        waterNetwork.registerNode("steam-water-input", waterSource.nodeSpec());
        if (waterSource.isEnabled() && waterSource.getVolume() > EPSILON) {
            waterNetwork.fill(
                    "steam-water-input", waterSource.getFluidId(), waterSource.getVolume());
        }

        SteamPlantNetworkAdapter.NetworkTick plantTick =
                SteamPlantNetworkAdapter.advanceAndCommit(
                        waterNetwork,
                        "steam-water-input",
                        waterFluidId,
                        plantSpec,
                        stagedPlant,
                        heatGenerated,
                        deltaSeconds,
                        engineConnected);

        if (plantTick.waterTransferred() > EPSILON) {
            double drained = waterSource.drain(plantTick.waterTransferred());
            if (Math.abs(drained - plantTick.waterTransferred()) > EPSILON) {
                throw new IllegalStateException(
                        "Water tank changed during steam tick; staged boiler and burner state was not committed.");
            }
        }

        plant.copyStateFrom(stagedPlant, boilerSpec);
        burner.copyStateFrom(stagedBurner, burnerSpec.fuelSlotCapacity());
        return new RuntimeTick(plantTick, fuelConsumed, heatGenerated);
    }
}
