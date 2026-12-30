package dev.seakergg.frontierindustries.mechanical.processing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SteamPlantComponentTest {
    private static final SteamCycle.BoilerSpec SPEC =
            new SteamCycle.BoilerSpec(100.0, 80.0, 200.0, 2.0, 12.0);

    @Test
    void plantStateSurvivesCloneAndCanResumeFromPersistedState() {
        var plant = new SteamPlantComponent();
        var state = new SteamPlantController.PlantState(
                new SteamCycle.BoilerState(12.0, 18.0, 24.0));
        plant.apply(state, SPEC);

        var copy = (SteamPlantComponent) plant.clone();
        assertNotNull(copy);
        assertTrue(copy.isValid(SPEC));
        assertEquals(12.0, copy.getWater(), 1.0e-9);
        assertEquals(18.0, copy.getSteam(), 1.0e-9);
        assertEquals(24.0, copy.getStoredHeat(), 1.0e-9);

        var restored = copy.toPlantState(SPEC);
        assertEquals(12.0, restored.boiler().water(), 1.0e-9);
        assertEquals(18.0, restored.boiler().steam(), 1.0e-9);
        assertEquals(24.0, restored.boiler().storedHeat(), 1.0e-9);
    }

    @Test
    void rejectsStateBeyondConfiguredBoilerCapacityWithoutMutation() {
        var plant = new SteamPlantComponent();
        plant.apply(new SteamPlantController.PlantState(
                new SteamCycle.BoilerState(5.0, 6.0, 7.0)), SPEC);

        assertThrows(IllegalArgumentException.class, () -> plant.apply(
                new SteamPlantController.PlantState(
                        new SteamCycle.BoilerState(5.0, 81.0, 7.0)), SPEC));
        assertEquals(5.0, plant.getWater(), 1.0e-9);
        assertEquals(6.0, plant.getSteam(), 1.0e-9);
        assertEquals(7.0, plant.getStoredHeat(), 1.0e-9);
    }

    @Test
    void disabledFlagPersistsAcrossClone() {
        var plant = new SteamPlantComponent();
        plant.setEnabled(false);
        var copy = (SteamPlantComponent) plant.clone();
        assertNotNull(copy);
        assertFalse(copy.isEnabled());
    }
}
