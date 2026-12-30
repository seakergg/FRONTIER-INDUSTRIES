package dev.seakergg.frontierindustries.mechanical.processing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SteamBurnerComponentTest {
    private static final SteamFuelSystem.BurnerSpec SPEC =
            new SteamFuelSystem.BurnerSpec(3.0, 4.0);
    private static final SteamFuelSystem.FuelProfile FUEL =
            new SteamFuelSystem.FuelProfile("test:coal", 10.0, 5.0);

    @Test
    void componentPersistsFuelAndPartialBurnStateAcrossClone() {
        var burner = new SteamBurnerComponent();
        assertEquals(2.0, burner.refuel(SPEC, FUEL, 2), 1.0e-9);
        burner.advance(SPEC, FUEL, 4.0);

        var copy = (SteamBurnerComponent) burner.clone();
        assertNotNull(copy);
        assertTrue(copy.isValid(SPEC.fuelSlotCapacity()));
        assertEquals("test:coal", copy.getFuelId());
        assertEquals(1.6, copy.getFuelUnits(), 1.0e-9);
        assertEquals(6.0, copy.getBurnTimeRemaining(), 1.0e-9);
    }

    @Test
    void disabledComponentRetainsFuelWithoutGeneratingHeat() {
        var burner = new SteamBurnerComponent();
        burner.refuel(SPEC, FUEL, 1);
        burner.setEnabled(false);

        var tick = burner.advance(SPEC, FUEL, 3.0);
        assertEquals(0.0, tick.heatGenerated(), 1.0e-9);
        assertEquals(1.0, burner.getFuelUnits(), 1.0e-9);
        assertEquals(0.0, burner.getBurnTimeRemaining(), 1.0e-9);
    }

    @Test
    void componentRejectsInvalidPersistedState() {
        var burner = new SteamBurnerComponent();
        assertTrue(burner.isValid(SPEC.fuelSlotCapacity()));
        assertFalse(burner.isValid(0.0));
    }
}
