package dev.seakergg.frontierindustries.mechanical.runtime;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VehicleDynamicsCatalogTest {
    @Test
    void allRegisteredCivilianVehiclesHaveMovementProfiles() {
        assertEquals(3, VehicleDynamicsCatalog.profiles().size());
        assertNotNull(VehicleDynamicsCatalog.get("river_launch"));
        assertNotNull(VehicleDynamicsCatalog.get("mechanical_barge"));
        assertNotNull(VehicleDynamicsCatalog.get("offroad_utility"));
    }

    @Test
    void watercraftProfilesRequireWaterAndUseDistinctSpeedLimits() {
        var launch = VehicleDynamicsCatalog.get("river_launch");
        var barge = VehicleDynamicsCatalog.get("mechanical_barge");

        assertEquals(VehicleDynamicsController.Type.WATERCRAFT, launch.type());
        assertEquals(VehicleDynamicsController.Type.WATERCRAFT, barge.type());
        assertEquals(22.0, launch.maxSpeed());
        assertEquals(10.0, barge.maxSpeed());
        assertTrue(launch.maxSpeed() > barge.maxSpeed());
    }

    @Test
    void offroadUtilityUsesGroundContactAndItsRegisteredSpeedLimit() {
        var profile = VehicleDynamicsCatalog.get("offroad_utility");
        assertEquals(VehicleDynamicsController.Type.OFFROAD, profile.type());
        assertEquals(18.0, profile.maxSpeed());
    }

    @Test
    void unknownVehicleIdsAreNotSilentlyAssignedPhysics() {
        assertNull(VehicleDynamicsCatalog.get("unknown_vehicle"));
        assertNull(VehicleDynamicsCatalog.get(null));
        assertNull(VehicleDynamicsCatalog.get(" "));
    }

    @Test
    void catalogCannotBeMutatedByCallers() {
        assertThrows(UnsupportedOperationException.class, () ->
                VehicleDynamicsCatalog.profiles().clear());
    }
}
