package dev.seakergg.frontierindustries.mechanical.runtime;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class VehicleRuntimeRegistryTest {
    @Test
    void firstOccupantBecomesDriverAndNextOccupantsBecomePassengers() {
        var registry = new VehicleRuntimeRegistry();
        UUID vehicle = UUID.randomUUID();
        UUID driver = UUID.randomUUID();
        UUID passenger = UUID.randomUUID();

        registry.register(vehicle, "river_launch");
        assertTrue(registry.board(vehicle, driver));
        assertTrue(registry.board(vehicle, passenger));

        var state = registry.snapshot(vehicle).orElseThrow();
        assertEquals(driver, state.driver());
        assertEquals(java.util.List.of(passenger), state.passengers());
        assertEquals(vehicle, registry.vehicleOf(passenger).orElseThrow());
    }

    @Test
    void vehicleOccupancyCannotExceedConfiguredCapacity() {
        var registry = new VehicleRuntimeRegistry();
        UUID vehicle = UUID.randomUUID();
        registry.register(vehicle, "river_launch");

        assertTrue(registry.board(vehicle, UUID.randomUUID()));
        assertTrue(registry.board(vehicle, UUID.randomUUID()));
        assertFalse(registry.board(vehicle, UUID.randomUUID()));
    }

    @Test
    void onePlayerCannotOccupyTwoVehiclesAtOnce() {
        var registry = new VehicleRuntimeRegistry();
        UUID player = UUID.randomUUID();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        registry.register(first, "offroad_utility");
        registry.register(second, "mechanical_barge");

        assertTrue(registry.board(first, player));
        assertFalse(registry.board(second, player));
    }

    @Test
    void leavingDriverPromotesFirstPassenger() {
        var registry = new VehicleRuntimeRegistry();
        UUID vehicle = UUID.randomUUID();
        UUID driver = UUID.randomUUID();
        UUID passenger = UUID.randomUUID();
        registry.register(vehicle, "river_launch");
        registry.board(vehicle, driver);
        registry.board(vehicle, passenger);

        assertTrue(registry.leave(vehicle, driver));
        var state = registry.snapshot(vehicle).orElseThrow();
        assertEquals(passenger, state.driver());
        assertTrue(state.passengers().isEmpty());
        assertEquals(vehicle, registry.vehicleOf(passenger).orElseThrow());
        assertTrue(registry.vehicleOf(driver).isEmpty());
    }

    @Test
    void vehicleStopsWhenItsLastDriverLeaves() {
        var registry = new VehicleRuntimeRegistry();
        UUID vehicle = UUID.randomUUID();
        UUID driver = UUID.randomUUID();
        registry.register(vehicle, "offroad_utility");
        registry.board(vehicle, driver);
        var moving = new VehicleDynamicsController.State(4, 7, 1.2, 8, false, 12);
        assertTrue(registry.updateMotion(vehicle, driver, moving));

        assertTrue(registry.leave(vehicle, driver));
        var stopped = registry.snapshot(vehicle).orElseThrow().motion();
        assertEquals(4, stopped.x());
        assertEquals(7, stopped.z());
        assertEquals(1.2, stopped.headingRadians());
        assertEquals(0, stopped.speed());
        assertEquals(12, stopped.simulationTicks());
    }

    @Test
    void cargoCannotExceedSlotCapacityAndCanBeRemoved() {
        var registry = new VehicleRuntimeRegistry();
        UUID vehicle = UUID.randomUUID();
        registry.register(vehicle, "river_launch");

        assertTrue(registry.storeCargo(vehicle, new VehicleRuntimeRegistry.Cargo("frontier:gear", 4)));
        assertTrue(registry.storeCargo(vehicle, new VehicleRuntimeRegistry.Cargo("frontier:plate", 2)));
        assertFalse(registry.storeCargo(vehicle, new VehicleRuntimeRegistry.Cargo("frontier:mortar", 1)));
        assertEquals("frontier:gear", registry.takeCargo(vehicle, 0).orElseThrow().itemId());
        assertTrue(registry.storeCargo(vehicle, new VehicleRuntimeRegistry.Cargo("frontier:mortar", 1)));
    }

    @Test
    void onlyCurrentDriverCanUpdateVehicleMotion() {
        var registry = new VehicleRuntimeRegistry();
        UUID vehicle = UUID.randomUUID();
        UUID driver = UUID.randomUUID();
        UUID passenger = UUID.randomUUID();
        UUID outsider = UUID.randomUUID();
        registry.register(vehicle, "offroad_utility");
        var moving = new VehicleDynamicsController.State(1, 2, 0.5, 3, false, 1);

        assertFalse(registry.updateMotion(vehicle, driver, moving));
        registry.board(vehicle, driver);
        registry.board(vehicle, passenger);
        assertFalse(registry.updateMotion(vehicle, passenger, moving));
        assertFalse(registry.updateMotion(vehicle, outsider, moving));
        assertTrue(registry.updateMotion(vehicle, driver, moving));
        assertEquals(moving, registry.snapshot(vehicle).orElseThrow().motion());

        registry.leave(vehicle, driver);
        assertFalse(registry.updateMotion(vehicle, driver,
                new VehicleDynamicsController.State(2, 3, 0.7, 4, false, 2)));
        assertTrue(registry.updateMotion(vehicle, passenger,
                new VehicleDynamicsController.State(2, 3, 0.7, 4, false, 2)));
    }

    @Test
    void unregisterReleasesAllOccupantsAndCargoState() {
        var registry = new VehicleRuntimeRegistry();
        UUID vehicle = UUID.randomUUID();
        UUID driver = UUID.randomUUID();
        UUID passenger = UUID.randomUUID();
        registry.register(vehicle, "mechanical_barge");
        registry.board(vehicle, driver);
        registry.board(vehicle, passenger);
        registry.storeCargo(vehicle, new VehicleRuntimeRegistry.Cargo("frontier:gear", 1));

        assertTrue(registry.unregister(vehicle));
        assertTrue(registry.vehicleOf(driver).isEmpty());
        assertTrue(registry.vehicleOf(passenger).isEmpty());
        assertTrue(registry.snapshot(vehicle).isEmpty());
        assertFalse(registry.unregister(vehicle));
    }

    @Test
    void unknownVehicleCannotBeRegistered() {
        var registry = new VehicleRuntimeRegistry();
        assertThrows(IllegalArgumentException.class,
                () -> registry.register(UUID.randomUUID(), "unknown_vehicle"));
        assertThrows(IllegalArgumentException.class,
                () -> registry.register(UUID.randomUUID(), ""));
        assertThrows(IllegalArgumentException.class,
                () -> registry.register(UUID.randomUUID(), null));
    }

    @Test
    void snapshotsAreImmutable() {
        var registry = new VehicleRuntimeRegistry();
        UUID vehicle = UUID.randomUUID();
        registry.register(vehicle, "river_launch");
        var snapshot = registry.snapshot(vehicle).orElseThrow();
        assertThrows(UnsupportedOperationException.class, () -> snapshot.passengers().clear());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.cargo().clear());
    }
    @Test
    void simulationTickRunsOnlyForCurrentDriverAndStoresCalculatedMotion() {
        var registry = new VehicleRuntimeRegistry();
        UUID vehicle = UUID.randomUUID();
        UUID driver = UUID.randomUUID();
        UUID passenger = UUID.randomUUID();
        registry.register(vehicle, "offroad_utility");
        registry.board(vehicle, driver);
        registry.board(vehicle, passenger);

        var input = new VehicleDynamicsController.Input(1.0, 0.0, false);
        var environment = new VehicleDynamicsController.Environment(false, true);
        var drive = new VehicleDynamicsController.Drive(180.0, 300.0, true);

        assertTrue(registry.simulate(vehicle, passenger, input, environment, drive, 0.1).isEmpty());
        var state = registry.simulate(vehicle, driver, input, environment, drive, 0.1).orElseThrow();
        assertEquals(0.4, state.speed(), 1.0e-9);
        assertEquals(state, registry.snapshot(vehicle).orElseThrow().motion());
    }

    @Test
    void simulationTickCannotMoveVehicleWithoutRequiredEnvironmentOrDrivePower() {
        var registry = new VehicleRuntimeRegistry();
        UUID vehicle = UUID.randomUUID();
        UUID driver = UUID.randomUUID();
        registry.register(vehicle, "river_launch");
        registry.board(vehicle, driver);

        var input = new VehicleDynamicsController.Input(1.0, 0.0, false);
        var drive = new VehicleDynamicsController.Drive(0.0, 300.0, true);
        var state = registry.simulate(vehicle, driver, input,
                new VehicleDynamicsController.Environment(false, false), drive, 0.1).orElseThrow();

        assertEquals(0.0, state.speed(), 1.0e-9);
        assertFalse(state.afloat());
    }

    @Test
    void promotedPassengerCanSimulateAndFormerDriverCannot() {
        var registry = new VehicleRuntimeRegistry();
        UUID vehicle = UUID.randomUUID();
        UUID formerDriver = UUID.randomUUID();
        UUID promotedDriver = UUID.randomUUID();
        registry.register(vehicle, "mechanical_barge");
        registry.board(vehicle, formerDriver);
        registry.board(vehicle, promotedDriver);
        assertTrue(registry.leave(vehicle, formerDriver));

        var input = new VehicleDynamicsController.Input(1.0, 0.0, false);
        var environment = new VehicleDynamicsController.Environment(true, false);
        var drive = new VehicleDynamicsController.Drive(240.0, 400.0, true);

        assertTrue(registry.simulate(vehicle, formerDriver, input, environment, drive, 0.1).isEmpty());
        var state = registry.simulate(vehicle, promotedDriver, input, environment, drive, 0.1).orElseThrow();
        assertTrue(state.speed() > 0.0);
        assertEquals(state, registry.snapshot(vehicle).orElseThrow().motion());
    }

    @Test
    void simulationRejectsNullVehicleInputsAndUnknownEntity() {
        var registry = new VehicleRuntimeRegistry();
        UUID vehicle = UUID.randomUUID();
        UUID driver = UUID.randomUUID();
        registry.register(vehicle, "offroad_utility");
        registry.board(vehicle, driver);

        assertThrows(IllegalArgumentException.class, () -> registry.simulate(
                UUID.randomUUID(), driver, VehicleDynamicsController.Input.neutral(),
                new VehicleDynamicsController.Environment(false, true),
                VehicleDynamicsController.Drive.unpowered(), 0.05));
        assertThrows(NullPointerException.class, () -> registry.simulate(
                vehicle, driver, null, new VehicleDynamicsController.Environment(false, true),
                VehicleDynamicsController.Drive.unpowered(), 0.05));
    }

    @Test
    void removingCargoDoesNotShiftOtherCargoSlots() {
        var registry = new VehicleRuntimeRegistry();
        UUID vehicle = UUID.randomUUID();
        registry.register(vehicle, "mechanical_barge");
        var first = new VehicleRuntimeRegistry.Cargo("frontier:gear", 4);
        var second = new VehicleRuntimeRegistry.Cargo("frontier:plate", 2);
        var replacement = new VehicleRuntimeRegistry.Cargo("frontier:mortar", 1);

        assertTrue(registry.storeCargo(vehicle, first));
        assertTrue(registry.storeCargo(vehicle, second));
        assertEquals(first, registry.takeCargo(vehicle, 0).orElseThrow());

        var afterRemoval = registry.snapshot(vehicle).orElseThrow().cargo();
        assertTrue(afterRemoval.get(0).isEmpty());
        assertEquals(second, afterRemoval.get(1).orElseThrow());

        assertTrue(registry.storeCargo(vehicle, replacement));
        var afterInsert = registry.snapshot(vehicle).orElseThrow().cargo();
        assertEquals(replacement, afterInsert.get(0).orElseThrow());
        assertEquals(second, afterInsert.get(1).orElseThrow());
    }

    @Test
    void cargoSnapshotPreservesEveryConfiguredSlotIncludingEmptySlots() {
        var registry = new VehicleRuntimeRegistry();
        UUID vehicle = UUID.randomUUID();
        registry.register(vehicle, "river_launch");

        var slots = registry.snapshot(vehicle).orElseThrow().cargo();
        assertEquals(2, slots.size());
        assertTrue(slots.stream().allMatch(java.util.Optional::isEmpty));
        assertThrows(UnsupportedOperationException.class, () -> slots.set(0, java.util.Optional.empty()));
    }

    @Test
    void exactCargoSlotOperationsDoNotOverwriteOrCompactSlots() {
        var registry = new VehicleRuntimeRegistry();
        UUID vehicle = UUID.randomUUID();
        registry.register(vehicle, "mechanical_barge");
        var cargoA = new VehicleRuntimeRegistry.Cargo("frontier:gear", 3);
        var cargoB = new VehicleRuntimeRegistry.Cargo("frontier:plate", 5);
        var cargoC = new VehicleRuntimeRegistry.Cargo("frontier:shaft", 2);

        assertEquals(24, registry.cargoSlotCount(vehicle));
        assertTrue(registry.storeCargo(vehicle, 7, cargoA));
        assertTrue(registry.storeCargo(vehicle, 19, cargoB));
        assertFalse(registry.storeCargo(vehicle, 7, cargoC));
        assertFalse(registry.storeCargo(vehicle, 24, cargoC));
        assertFalse(registry.storeCargo(vehicle, -1, cargoC));

        assertEquals(cargoA, registry.snapshot(vehicle).orElseThrow().cargo().get(7).orElseThrow());
        assertEquals(cargoB, registry.snapshot(vehicle).orElseThrow().cargo().get(19).orElseThrow());
        assertEquals(cargoA, registry.takeCargo(vehicle, 7).orElseThrow());
        assertTrue(registry.storeCargo(vehicle, 7, cargoC));
        var slots = registry.snapshot(vehicle).orElseThrow().cargo();
        assertEquals(cargoC, slots.get(7).orElseThrow());
        assertEquals(cargoB, slots.get(19).orElseThrow());
    }

    @Test
    void registryRejectsNullIdentityArgumentsConsistently() {
        var registry = new VehicleRuntimeRegistry();
        UUID vehicle = UUID.randomUUID();
        UUID player = UUID.randomUUID();
        registry.register(vehicle, "river_launch");

        assertThrows(NullPointerException.class, () -> registry.unregister(null));
        assertThrows(NullPointerException.class, () -> registry.leave(vehicle, null));
        assertThrows(NullPointerException.class, () -> registry.snapshot(null));
        assertThrows(NullPointerException.class, () -> registry.vehicleOf(null));
        assertThrows(NullPointerException.class, () -> registry.leave(null, player));
    }

    @Test
    void cargoRejectsInvalidItemIdentifiersAndQuantities() {
        assertThrows(IllegalArgumentException.class,
                () -> new VehicleRuntimeRegistry.Cargo("", 1));
        assertThrows(IllegalArgumentException.class,
                () -> new VehicleRuntimeRegistry.Cargo("frontier:gear", 0));
        assertThrows(IllegalArgumentException.class,
                () -> new VehicleRuntimeRegistry.Cargo("frontier:gear", -1));
        assertThrows(IllegalArgumentException.class,
                () -> new VehicleRuntimeRegistry.Cargo(null, 1));
    }

}
