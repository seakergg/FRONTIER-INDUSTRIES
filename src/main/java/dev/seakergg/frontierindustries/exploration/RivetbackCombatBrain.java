package dev.seakergg.frontierindustries.exploration;

import java.util.Objects;

/**
 * Deterministic combat-state policy for the Rivetback.
 *
 * <p>This class deliberately contains no Hytale entity calls. A server-side NPC
 * system can translate the returned directive into native movement and attack
 * commands without putting timing or state transitions in render/update hooks.</p>
 */
public final class RivetbackCombatBrain {
    public enum State { PATROL, WARNING, CHARGE, RECOVER, RETURN_HOME }

    public record Settings(
            double aggroRadius,
            double warningSeconds,
            double chargeSeconds,
            double recoverSeconds) {
        public Settings {
            if (!Double.isFinite(aggroRadius) || aggroRadius <= 0.0
                    || !Double.isFinite(warningSeconds) || warningSeconds <= 0.0
                    || !Double.isFinite(chargeSeconds) || chargeSeconds <= 0.0
                    || !Double.isFinite(recoverSeconds) || recoverSeconds <= 0.0) {
                throw new IllegalArgumentException("Rivetback timings and aggro radius must be finite and positive");
            }
        }

        public static Settings defaults() {
            return new Settings(9.0, 0.65, 0.55, 0.70);
        }
    }

    public record Directive(State state, boolean moveToTarget, boolean performCharge,
                            boolean returnToHome, double stateElapsedSeconds) { }

    private final Settings settings;
    private State state = State.PATROL;
    private double elapsed;

    public RivetbackCombatBrain() {
        this(Settings.defaults());
    }

    public RivetbackCombatBrain(Settings settings) {
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    /**
     * Advances the brain by a bounded frame delta.
     *
     * @param deltaSeconds elapsed server time
     * @param targetVisible whether a valid target is currently visible
     * @param targetDistance distance to that target; ignored when not visible
     * @param targetWithinLeash whether the target remains inside the configured home leash
     * @param homeReached whether the NPC has returned to its home anchor
     */
    public Directive tick(double deltaSeconds, boolean targetVisible, double targetDistance,
                          boolean targetWithinLeash, boolean homeReached) {
        double delta = Double.isFinite(deltaSeconds) ? Math.max(0.0, Math.min(deltaSeconds, 0.25)) : 0.0;
        boolean targetInRange = targetVisible && Double.isFinite(targetDistance)
                && targetDistance >= 0.0 && targetDistance <= settings.aggroRadius();

        switch (state) {
            case PATROL -> {
                if (targetInRange && targetWithinLeash) transition(State.WARNING);
            }
            case WARNING -> {
                if (!targetInRange || !targetWithinLeash) transition(State.RETURN_HOME);
                else if (advance(delta, settings.warningSeconds())) transition(State.CHARGE);
            }
            case CHARGE -> {
                if (!targetWithinLeash) transition(State.RETURN_HOME);
                else if (advance(delta, settings.chargeSeconds())) transition(State.RECOVER);
            }
            case RECOVER -> {
                if (!targetWithinLeash || !targetVisible) transition(State.RETURN_HOME);
                else if (advance(delta, settings.recoverSeconds())) {
                    if (targetInRange) transition(State.WARNING);
                    else transition(State.PATROL);
                }
            }
            case RETURN_HOME -> {
                if (homeReached) transition(State.PATROL);
            }
        }

        return new Directive(state,
                state == State.WARNING || state == State.CHARGE || state == State.RECOVER,
                state == State.CHARGE,
                state == State.RETURN_HOME,
                elapsed);
    }

    public State state() {
        return state;
    }

    public void reset() {
        state = State.PATROL;
        elapsed = 0.0;
    }

    private boolean advance(double delta, double duration) {
        elapsed += delta;
        return elapsed >= duration;
    }

    private void transition(State next) {
        state = next;
        elapsed = 0.0;
    }
}
