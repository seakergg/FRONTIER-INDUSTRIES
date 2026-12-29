package dev.seakergg.frontierindustries.mechanical.fluid;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WorldFluidSourceCatalogTest {
    @Test
    void mapsVanillaWaterItemToWorldSource() {
        var source = WorldFluidSourceCatalog.findByStorageFluidId("Fluid_Water").orElseThrow();
        assertEquals("Water_Source", source.worldFluidId());
        assertEquals("Fluid_Water", source.storageFluidId());
    }

    @Test
    void mapsVanillaLavaItemToWorldSource() {
        var source = WorldFluidSourceCatalog.findByStorageFluidId("Fluid_Lava").orElseThrow();
        assertEquals("Lava_Source", source.worldFluidId());
        assertEquals("Fluid_Lava", source.storageFluidId());
    }

    @Test
    void rejectsUnknownFluidIds() {
        assertTrue(WorldFluidSourceCatalog.findByStorageFluidId("Fluid_Fire_Essence").isEmpty());
        assertTrue(WorldFluidSourceCatalog.findByWorldFluidId("Fluid_Lava").isEmpty());
    }
}
