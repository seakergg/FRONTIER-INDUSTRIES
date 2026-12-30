package dev.seakergg.frontierindustries.mechanical.runtime;

/**
 * Deterministic server-authoritative motion model for civilian vehicles.
 *
 * This class deliberately contains no Hytale entity or physics calls. It is the
 * validated movement core that the 0.9.0 entity adapter can drive once the
 * native vehicle/seat API is confirmed.
 */
public final class VehicleDynamicsController {
    private static final double MAX_DELTA_SECONDS = 0.10;
    private static final double EPSILON = 1.0e-6;

    public enum Type { WATERCRAFT, OFFROAD }

    public record Profile(Type type, double maxSpeed, double acceleration,
                          double braking, double drag, double steeringRate,
                          double minimumSteeringSpeed, double torqueRequired) {
        public Profile {
            if (type == null || !positive(maxSpeed) || !positive(acceleration)
                    || !positive(braking) || !positive(drag)
                    || !positive(steeringRate) || !nonNegative(minimumSteeringSpeed)
                    || !positive(torqueRequired) || minimumSteeringSpeed > maxSpeed) {
                throw new IllegalArgumentException("Invalid vehicle dynamics profile.");
            }
        }
    }

    public record Input(double throttle, double steering, boolean brake) {
        public Input {
            if (!Double.isFinite(throttle) || !Double.isFinite(steering)
                    || throttle < -1.0 || throttle > 1.0
                    || steering < -1.0 || steering > 1.0) {
                throw new IllegalArgumentException("Vehicle controls must be normalized to [-1, 1].");
            }
        }

        public static Input neutral() { return new Input(0.0, 0.0, false); }
    }

    public record Environment(boolean inWater, boolean grounded) { }

    public record Drive(double rpm, double torqueNm, boolean powered) {
        public Drive {
            if (!Double.isFinite(rpm) || !Double.isFinite(torqueNm)
                    || rpm < 0.0 || torqueNm < 0.0) {
                throw new IllegalArgumentException("Drive values must be finite and non-negative.");
            }
        }

        public static Drive unpowered() { return new Drive(0.0, 0.0, false); }
    }

    public record State(double x, double z, double headingRadians, double speed,
                        boolean afloat, long simulationTicks) {
        public State {
            if (!Double.isFinite(x) || !Double.isFinite(z)
                    || !Double.isFinite(headingRadians) || !Double.isFinite(speed)
                    || simulationTicks < 0) {
                throw new IllegalArgumentException("Invalid vehicle state.");
            }
        }

        public static State stopped() { return new State(0, 0, 0, 0, false, 0); }
    }

    public State step(Profile profile, State previous, Input input,
                      Environment environment, Drive drive, double deltaSeconds) {
        if (profile == null || previous == null || input == null
                || environment == null || drive == null) {
            throw new IllegalArgumentException("Vehicle simulation arguments cannot be null.");
        }
        if (!Double.isFinite(deltaSeconds) || deltaSeconds <= 0.0) return previous;

        double dt = Math.min(deltaSeconds, MAX_DELTA_SECONDS);
        boolean supported = profile.type() == Type.WATERCRAFT
                ? environment.inWater() : environment.grounded();
        boolean afloat = profile.type() == Type.WATERCRAFT && environment.inWater();

        double speed = previous.speed();
        if (!supported) {
            speed = approachZeroSigned(speed, profile.drag() * dt * 3.0);
            return new State(previous.x(), previous.z(), previous.headingRadians(),
                    speed, false, previous.simulationTicks() + 1);
        }

        double availableTorque = drive.powered() && drive.rpm() > 0.0 ? drive.torqueNm() : 0.0;
        double powerFactor = Math.min(1.0, availableTorque / profile.torqueRequired());
        double requestedAcceleration = input.throttle() * profile.acceleration() * powerFactor;

        if (input.brake()) {
            speed = approachZeroSigned(speed, profile.braking() * dt);
        } else if (Math.abs(requestedAcceleration) > EPSILON) {
            speed = clamp(speed + requestedAcceleration * dt, -profile.maxSpeed(), profile.maxSpeed());
        } else {
            speed = approachZeroSigned(speed, profile.drag() * dt);
        }

        double steeringAuthority = Math.abs(speed) <= profile.minimumSteeringSpeed()
                ? 0.0 : Math.min(1.0, Math.abs(speed) / Math.max(profile.minimumSteeringSpeed(), 0.1));
        double travelDirection = Math.signum(speed);
        double heading = normalizeAngle(previous.headingRadians()
                + input.steering() * profile.steeringRate() * steeringAuthority * travelDirection * dt);

        double x = previous.x() + Math.sin(heading) * speed * dt;
        double z = previous.z() + Math.cos(heading) * speed * dt;
        return new State(x, z, heading, speed, afloat, previous.simulationTicks() + 1);
    }

    private static double approachZeroSigned(double value, double amount) {
        if (value > 0.0) return Math.max(0.0, value - amount);
        if (value < 0.0) return Math.min(0.0, value + amount);
        return 0.0;
    }

    private static double normalizeAngle(double angle) {
        double full = Math.PI * 2.0;
        return ((angle % full) + full) % full;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static boolean positive(double value) {
        return Double.isFinite(value) && value > 0.0;
    }

    private static boolean nonNegative(double value) {
        return Double.isFinite(value) && value >= 0.0;
    }
}
