package dev.seakergg.frontierindustries.player;

/** Fuel accounting and thrust state for the in-game Frontier jetpack. */
public final class JetpackController {
    private final double capacity;
    private final double fuelPerSecond;
    private final double thrustAcceleration;
    private double fuel;

    public JetpackController(double capacity, double fuelPerSecond, double thrustAcceleration) {
        this(capacity, fuelPerSecond, thrustAcceleration, capacity);
    }

    public JetpackController(
            double capacity, double fuelPerSecond, double thrustAcceleration, double initialFuel) {
        if (!positiveFinite(capacity) || !positiveFinite(fuelPerSecond)
                || !positiveFinite(thrustAcceleration)
                || !Double.isFinite(initialFuel) || initialFuel < 0.0 || initialFuel > capacity) {
            throw new IllegalArgumentException("Jetpack parameters and initial fuel must be finite and in range.");
        }
        this.capacity = capacity;
        this.fuelPerSecond = fuelPerSecond;
        this.thrustAcceleration = thrustAcceleration;
        this.fuel = initialFuel;
    }

    public synchronized TickResult tick(boolean equipped, boolean thrustHeld, double deltaSeconds) {
        if (!Double.isFinite(deltaSeconds) || deltaSeconds <= 0.0) {
            return result(Status.INVALID_DELTA, 0.0);
        }
        if (!equipped) return result(Status.NOT_EQUIPPED, 0.0);
        if (!thrustHeld) return result(Status.IDLE, 0.0);
        if (fuel <= 0.0) return result(Status.EMPTY, 0.0);

        double accountedDelta = Math.min(deltaSeconds, 0.25);
        double requestedFuel = fuelPerSecond * accountedDelta;
        double consumed = Math.min(fuel, requestedFuel);
        fuel = Math.max(0.0, fuel - consumed);
        double throttle = requestedFuel <= 0.0 ? 0.0 : consumed / requestedFuel;
        return result(fuel <= 1.0e-9 ? Status.EMPTY : Status.THRUSTING,
                thrustAcceleration * throttle);
    }

    public synchronized double refuel(double amount) {
        if (!Double.isFinite(amount) || amount <= 0.0) {
            throw new IllegalArgumentException("Refuel amount must be finite and positive.");
        }
        double accepted = Math.min(amount, capacity - fuel);
        fuel += accepted;
        return accepted;
    }

    public synchronized double fuel() {
        return fuel;
    }

    public double capacity() {
        return capacity;
    }

    private TickResult result(Status status, double acceleration) {
        return new TickResult(status, fuel, capacity, acceleration);
    }

    private static boolean positiveFinite(double value) {
        return Double.isFinite(value) && value > 0.0;
    }

    public enum Status {
        INVALID_DELTA,
        NOT_EQUIPPED,
        IDLE,
        THRUSTING,
        EMPTY
    }

    public record TickResult(Status status, double fuel, double capacity, double verticalAcceleration) {
        public double fuelFraction() {
            return capacity <= 0.0 ? 0.0 : Math.max(0.0, Math.min(1.0, fuel / capacity));
        }
    }
}
