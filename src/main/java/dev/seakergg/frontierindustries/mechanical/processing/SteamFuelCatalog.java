package dev.seakergg.frontierindustries.mechanical.processing;

import java.util.Map;

/** Explicitly supported Hytale fuel items and their balanced burner profiles. */
public final class SteamFuelCatalog {
    public static final String WATER_FLUID_ID = "Fluid_Water";
    public static final String STICK_FUEL_ID = "Ingredient_Stick";

    public static final SteamFuelSystem.BurnerSpec BURNER =
            new SteamFuelSystem.BurnerSpec(8.0, 16.0);

    public static final SteamCycle.BoilerSpec BOILER =
            new SteamCycle.BoilerSpec(100.0, 100.0, 256.0, 1.0, 8.0);

    public static final SteamPlantController.PlantSpec PLANT =
            new SteamPlantController.PlantSpec(
                    BOILER,
                    new SteamCycle.EngineSpec(8.0, 96.0, 24.0, 0.5),
                    8.0,
                    8.0);

    private static final Map<String, SteamFuelSystem.FuelProfile> FUELS = Map.of(
            STICK_FUEL_ID, new SteamFuelSystem.FuelProfile(STICK_FUEL_ID, 8.0, 8.0)
    );

    private SteamFuelCatalog() {
    }

    public static SteamFuelSystem.FuelProfile profileFor(String itemId) {
        return itemId == null ? null : FUELS.get(itemId);
    }

    public static Map<String, SteamFuelSystem.FuelProfile> profiles() {
        return FUELS;
    }

    public static SteamFuelSystem.FuelProfile defaultProfile() {
        return FUELS.get(STICK_FUEL_ID);
    }
}
