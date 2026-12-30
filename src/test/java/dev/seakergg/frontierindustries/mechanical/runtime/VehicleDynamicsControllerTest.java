package dev.seakergg.frontierindustries.mechanical.runtime;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VehicleDynamicsControllerTest {
    private static final VehicleDynamicsController CONTROLLER = new VehicleDynamicsController();
    private static final VehicleDynamicsController.Profile RIVER_LAUNCH =
            new VehicleDynamicsController.Profile(VehicleDynamicsController.Type.WATERCRAFT,
                    22, 5.0, 9.0, 1.2, 0.9, 0.8, 120);
    private static final VehicleDynamicsController.Profile BARGE =
            new VehicleDynamicsController.Profile(VehicleDynamicsController.Type.WATERCRAFT,
                    10, 2.0, 5.0, 0.8, 0.45, 0.5, 240);
    private static final VehicleDynamicsController.Profile OFFROAD =
            new VehicleDynamicsController.Profile(VehicleDynamicsController.Type.OFFROAD,
                    18, 4.0, 8.0, 1.5, 1.1, 0.7, 180);
    private static final VehicleDynamicsController.Drive POWER =
            new VehicleDynamicsController.Drive(180, 300, true);

    @Test
    void watercraftCannotMoveWithoutWaterContact() {
        var next = CONTROLLER.step(RIVER_LAUNCH, VehicleDynamicsController.State.stopped(),
                new VehicleDynamicsController.Input(1, 0, false),
                new VehicleDynamicsController.Environment(false, false), POWER, 0.1);
        assertEquals(0.0, next.speed(), 1e-9);
        assertFalse(next.afloat());
    }

    @Test
    void watercraftAcceleratesOnlyWhenAfloatAndPowered() {
        var next = CONTROLLER.step(RIVER_LAUNCH, VehicleDynamicsController.State.stopped(),
                new VehicleDynamicsController.Input(1, 0, false),
                new VehicleDynamicsController.Environment(true, false), POWER, 0.1);
        assertTrue(next.afloat());
        assertTrue(next.speed() > 0.0);
        assertTrue(next.speed() <= RIVER_LAUNCH.maxSpeed());
    }

    @Test
    void insufficientKineticTorqueLimitsAcceleration() {
        var lowPower = new VehicleDynamicsController.Drive(80, 60, true);
        var next = CONTROLLER.step(RIVER_LAUNCH, VehicleDynamicsController.State.stopped(),
                new VehicleDynamicsController.Input(1, 0, false),
                new VehicleDynamicsController.Environment(true, false), lowPower, 0.1);
        assertEquals(0.25, next.speed(), 1e-9);
    }

    @Test
    void noKineticPowerMeansNoThrottleAcceleration() {
        var next = CONTROLLER.step(OFFROAD, VehicleDynamicsController.State.stopped(),
                new VehicleDynamicsController.Input(1, 0, false),
                new VehicleDynamicsController.Environment(false, true),
                VehicleDynamicsController.Drive.unpowered(), 0.1);
        assertEquals(0.0, next.speed(), 1e-9);
    }

    @Test
    void kineticDriveAtZeroRpmCannotProduceVehicleMotion() {
        var stationaryDrive = new VehicleDynamicsController.Drive(0, 300, true);
        var next = CONTROLLER.step(OFFROAD, VehicleDynamicsController.State.stopped(),
                new VehicleDynamicsController.Input(1, 0, false),
                new VehicleDynamicsController.Environment(false, true), stationaryDrive, 0.1);
        assertEquals(0.0, next.speed(), 1e-9);
    }

    @Test
    void offroadVehicleUsesGroundContactInsteadOfWaterContact() {
        var next = CONTROLLER.step(OFFROAD, VehicleDynamicsController.State.stopped(),
                new VehicleDynamicsController.Input(1, 0, false),
                new VehicleDynamicsController.Environment(false, true), POWER, 0.1);
        assertTrue(next.speed() > 0.0);
        assertFalse(next.afloat());
    }

    @Test
    void brakeReducesSpeedWithoutReversing() {
        var moving = new VehicleDynamicsController.State(0, 0, 0, 3, false, 4);
        var next = CONTROLLER.step(OFFROAD, moving,
                new VehicleDynamicsController.Input(1, 1, true),
                new VehicleDynamicsController.Environment(false, true), POWER, 0.1);
        assertEquals(2.2, next.speed(), 1e-9);
    }

    @Test
    void steeringChangesHeadingOnlyAboveMinimumSpeed() {
        var stopped = CONTROLLER.step(OFFROAD, VehicleDynamicsController.State.stopped(),
                new VehicleDynamicsController.Input(0, 1, false),
                new VehicleDynamicsController.Environment(false, true), POWER, 0.1);
        assertEquals(0.0, stopped.headingRadians(), 1e-9);

        var moving = new VehicleDynamicsController.State(0, 0, 0, 5, false, 1);
        var turned = CONTROLLER.step(OFFROAD, moving,
                new VehicleDynamicsController.Input(0, 1, false),
                new VehicleDynamicsController.Environment(false, true), POWER, 0.1);
        assertTrue(turned.headingRadians() > 0.0);
    }

    @Test
    void invalidDeltaDoesNotChangeState() {
        var state = new VehicleDynamicsController.State(2, 3, 0.4, 4, true, 9);
        assertSame(state, CONTROLLER.step(BARGE, state,
                VehicleDynamicsController.Input.neutral(),
                new VehicleDynamicsController.Environment(true, false), POWER, Double.NaN));
    }

    @Test
    void simulationDeltaIsCappedForStableServerTicks() {
        var oneTick = CONTROLLER.step(BARGE, VehicleDynamicsController.State.stopped(),
                new VehicleDynamicsController.Input(1, 0, false),
                new VehicleDynamicsController.Environment(true, false), POWER, 5.0);
        assertEquals(0.2, oneTick.speed(), 1e-9);
    }

    @Test
    void negativeThrottleDrivesInReverse() {
        var next = CONTROLLER.step(OFFROAD, VehicleDynamicsController.State.stopped(),
                new VehicleDynamicsController.Input(-1, 0, false),
                new VehicleDynamicsController.Environment(false, true), POWER, 0.1);
        assertEquals(-0.4, next.speed(), 1e-9);
        assertTrue(next.z() < 0.0);
    }

    @Test
    void brakingReducesReverseSpeedWithoutChangingDirection() {
        var reversing = new VehicleDynamicsController.State(0, 0, 0, -3, false, 4);
        var next = CONTROLLER.step(OFFROAD, reversing,
                new VehicleDynamicsController.Input(-1, 0, true),
                new VehicleDynamicsController.Environment(false, true), POWER, 0.1);
        assertEquals(-2.2, next.speed(), 1e-9);
    }

    @Test
    void steeringDirectionIsReversedWhenBackingUp() {
        var reversing = new VehicleDynamicsController.State(0, 0, 0, -5, false, 1);
        var next = CONTROLLER.step(OFFROAD, reversing,
                new VehicleDynamicsController.Input(0, 1, false),
                new VehicleDynamicsController.Environment(false, true), POWER, 0.1);
        assertTrue(next.headingRadians() > 2.0 * Math.PI - 0.2);
    }

    @Test
    void profileRejectsInvalidPhysicsValues() {
        assertThrows(IllegalArgumentException.class, () ->
                new VehicleDynamicsController.Profile(VehicleDynamicsController.Type.OFFROAD,
                        0, 1, 1, 1, 1, 0, 1));
    }
}
