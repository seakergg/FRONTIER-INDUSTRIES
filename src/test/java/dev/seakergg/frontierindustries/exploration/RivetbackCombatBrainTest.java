package dev.seakergg.frontierindustries.exploration;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RivetbackCombatBrainTest {
    @Test
    void followsWarningChargeRecoverCycleAndRepeatsWhileTargetRemainsInRange() {
        RivetbackCombatBrain brain = new RivetbackCombatBrain();

        var directive = brain.tick(0.05, true, 4.0, true, false);
        assertEquals(RivetbackCombatBrain.State.WARNING, directive.state());
        assertFalse(directive.performCharge());

        for (int i = 0; i < 3; i++) {
            directive = brain.tick(0.25, true, 4.0, true, false);
        }
        assertEquals(RivetbackCombatBrain.State.CHARGE, directive.state());
        assertTrue(directive.performCharge());

        for (int i = 0; i < 3; i++) {
            directive = brain.tick(0.25, true, 4.0, true, false);
        }
        assertEquals(RivetbackCombatBrain.State.RECOVER, directive.state());
        assertFalse(directive.performCharge());

        for (int i = 0; i < 3; i++) {
            directive = brain.tick(0.25, true, 4.0, true, false);
        }
        assertEquals(RivetbackCombatBrain.State.WARNING, directive.state());
    }

    @Test
    void returnsHomeWhenTargetLeavesLeashAndResumesPatrolAtHome() {
        RivetbackCombatBrain brain = new RivetbackCombatBrain();
        brain.tick(0.05, true, 3.0, true, false);

        var directive = brain.tick(0.05, true, 3.0, false, false);
        assertEquals(RivetbackCombatBrain.State.RETURN_HOME, directive.state());
        assertTrue(directive.returnToHome());
        assertFalse(directive.performCharge());

        directive = brain.tick(0.05, false, Double.NaN, false, true);
        assertEquals(RivetbackCombatBrain.State.PATROL, directive.state());
        assertFalse(directive.returnToHome());
    }

    @Test
    void ignoresInvalidDeltasAndRejectsInvalidSettings() {
        RivetbackCombatBrain brain = new RivetbackCombatBrain();
        var directive = brain.tick(Double.NaN, true, 3.0, true, false);
        assertEquals(0.0, directive.stateElapsedSeconds());

        directive = brain.tick(-2.0, true, 3.0, true, false);
        assertEquals(0.0, directive.stateElapsedSeconds());

        assertThrows(IllegalArgumentException.class,
                () -> new RivetbackCombatBrain(new RivetbackCombatBrain.Settings(
                        0.0, 0.65, 0.55, 0.70)));
    }

    @Test
    void doesNotAcquireTargetsOutsideAggroRadius() {
        RivetbackCombatBrain brain = new RivetbackCombatBrain();
        var directive = brain.tick(0.1, true, 9.01, true, false);
        assertEquals(RivetbackCombatBrain.State.PATROL, directive.state());
        assertFalse(directive.moveToTarget());
    }
}
