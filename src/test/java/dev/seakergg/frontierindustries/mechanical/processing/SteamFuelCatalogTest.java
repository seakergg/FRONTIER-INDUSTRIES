package dev.seakergg.frontierindustries.mechanical.processing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SteamFuelCatalogTest {
    @Test
    void stickFuelHasBoundedBurnAndHeatProfile() {
        SteamFuelSystem.FuelProfile profile =
                SteamFuelCatalog.profileFor(SteamFuelCatalog.STICK_FUEL_ID);

        assertNotNull(profile);
        assertEquals(SteamFuelCatalog.STICK_FUEL_ID, profile.fuelId());
        assertEquals(8.0, profile.burnSeconds(), 1.0e-9);
        assertEquals(8.0, profile.heatPerSecond(), 1.0e-9);
        assertSame(profile, SteamFuelCatalog.defaultProfile());
    }

    @Test
    void unknownItemsAreNeverAcceptedAsFuel() {
        assertNull(SteamFuelCatalog.profileFor("Ingredient_Bar_Iron"));
        assertNull(SteamFuelCatalog.profileFor("Unknown_Fuel"));
    }

    @Test
    void boilerAndEngineRatingsStayWithinMachineCatalogLimits() {
        assertEquals(100.0, SteamFuelCatalog.BOILER.waterCapacity(), 1.0e-9);
        assertEquals(8.0, SteamFuelCatalog.PLANT.engine().maxSteamPerSecond(), 1.0e-9);
        assertEquals(96.0, SteamFuelCatalog.PLANT.engine().ratedRpm(), 1.0e-9);
        assertEquals(24.0, SteamFuelCatalog.PLANT.engine().ratedTorqueNm(), 1.0e-9);
        assertTrue(SteamFuelCatalog.BURNER.fuelSlotCapacity() > 0.0);
    }
}
