package dev.seakergg.frontierindustries.mechanical.runtime;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StaminaPolicyTest {
    @Test void crankRequiresEnoughStaminaAboveTheStatMinimum() {
        assertTrue(StaminaPolicy.canSpend(10, 0, 1));
        assertTrue(StaminaPolicy.canSpend(1, 0, 1));
        assertFalse(StaminaPolicy.canSpend(0.99, 0, 1));
        assertFalse(StaminaPolicy.canSpend(3, 3, 1));
    }

    @Test void rejectsInvalidSpendInputs() {
        assertFalse(StaminaPolicy.canSpend(Double.NaN, 0, 1));
        assertFalse(StaminaPolicy.canSpend(10, 0, Double.POSITIVE_INFINITY));
        assertFalse(StaminaPolicy.canSpend(10, 0, -1));
    }

    @Test void jetpackDrainIsTimeBasedAndCappedAgainstLongServerPauses() {
        assertEquals(1.0, StaminaPolicy.jetpackDrain(0.5, 2), 1e-9);
        assertEquals(2.0, StaminaPolicy.jetpackDrain(3.0, 2), 1e-9);
        assertEquals(0.0, StaminaPolicy.jetpackDrain(Float.NaN, 10), 1e-9);
        assertEquals(0.0, StaminaPolicy.jetpackDrain(1, -1), 1e-9);
    }
}
