package dev.seakergg.frontierindustries.mechanical.fluid;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FrontierEssenceCatalogTest {
    @Test void exposesSixDistinctTypedEssenceFluids() {
        assertEquals(6, FrontierEssenceCatalog.ESSENCES.size());
        assertEquals(6, FrontierEssenceCatalog.ESSENCES.stream()
                .map(FrontierEssenceCatalog.Essence::fluidId).distinct().count());
        assertEquals(FrontierEssenceCatalog.Effect.STAMINA,
                FrontierEssenceCatalog.find("Fluid_Stamina_Essence").orElseThrow().effect());
        assertEquals(FrontierEssenceCatalog.Effect.HEALTH,
                FrontierEssenceCatalog.find("Fluid_HP_Essence").orElseThrow().effect());
        assertEquals(FrontierEssenceCatalog.Effect.VOID,
                FrontierEssenceCatalog.find("Fluid_Void_Essence").orElseThrow().effect());
        assertEquals(FrontierEssenceCatalog.Effect.LIFE,
                FrontierEssenceCatalog.find("Fluid_Life_Essence").orElseThrow().effect());
        assertEquals(FrontierEssenceCatalog.Effect.FIRE,
                FrontierEssenceCatalog.find("Fluid_Fire_Essence").orElseThrow().effect());
        assertEquals(FrontierEssenceCatalog.Effect.ICE,
                FrontierEssenceCatalog.find("Fluid_Ice_Essence").orElseThrow().effect());
    }

    @Test void unknownAndNullFluidIdsAreNotEssences() {
        assertFalse(FrontierEssenceCatalog.isEssence("Fluid_Water"));
        assertFalse(FrontierEssenceCatalog.isEssence(null));
        assertTrue(FrontierEssenceCatalog.find("missing").isEmpty());
    }
}
