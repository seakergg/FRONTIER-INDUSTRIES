package dev.seakergg.frontierindustries.player;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JetpackControllerTest {
    @Test
    void consumesFuelOnlyWhileEquippedAndFlightIsActive() {
        var jetpack = new JetpackController(100, 10, 8);
        assertEquals(JetpackController.Status.NOT_EQUIPPED,
                jetpack.tick(false, true, 1).status());
        assertEquals(JetpackController.Status.IDLE,
                jetpack.tick(true, false, 1).status());
        assertEquals(100, jetpack.fuel());

        var thrust = jetpack.tick(true, true, 0.25);
        assertEquals(JetpackController.Status.THRUSTING, thrust.status());
        assertEquals(8, thrust.verticalAcceleration());
        assertEquals(97.5, thrust.fuel(), 1e-9);
    }

    @Test
    void restoresFuelFromTheEquippedItemMetadata() {
        var jetpack = new JetpackController(100, 10, 8, 37.5);
        assertEquals(37.5, jetpack.fuel(), 1e-9);
        assertEquals(62.5, jetpack.refuel(100), 1e-9);
        assertEquals(38.5, jetpack.fuel(), 1e-9);
    }

    @Test
    void capsLargeDeltaToPreventFuelDrainAfterServerPause() {
        var jetpack = new JetpackController(100, 10, 8);
        jetpack.tick(true, true, 30);
        assertEquals(97.5, jetpack.fuel(), 1e-9);
    }

    @Test
    void emptiesWithoutNegativeFuelAndStopsThrust() {
        var jetpack = new JetpackController(1, 10, 8);
        var last = jetpack.tick(true, true, 0.25);
        assertEquals(JetpackController.Status.EMPTY, last.status());
        assertEquals(0.0, last.fuel());
        assertEquals(0.0, jetpack.tick(true, true, 0.25).verticalAcceleration());
    }

    @Test
    void refuelsOnlyUpToCapacity() {
        var jetpack = new JetpackController(100, 10, 8);
        jetpack.tick(true, true, 0.25);
        assertEquals(2.5, jetpack.refuel(10), 1e-9);
        assertEquals(100.0, jetpack.fuel(), 1e-9);
    }

    @Test
    void rejectsInvalidConfigurationFuelAndRefuelAmount() {
        assertThrows(IllegalArgumentException.class, () -> new JetpackController(0, 10, 8));
        assertThrows(IllegalArgumentException.class, () -> new JetpackController(100, 10, 8, 101));
        var jetpack = new JetpackController(100, 10, 8);
        assertThrows(IllegalArgumentException.class, () -> jetpack.refuel(Double.NaN));
        assertEquals(JetpackController.Status.INVALID_DELTA,
                jetpack.tick(true, true, Double.NaN).status());
        assertEquals(100, jetpack.fuel());
    }
}
