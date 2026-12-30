package dev.seakergg.frontierindustries.mechanical.runtime;

import java.util.Map;

/** Validated movement tuning for the registered non-combat transport vehicles. */
public final class VehicleDynamicsCatalog {
    private static final Map<String, VehicleDynamicsController.Profile> PROFILES = Map.of(
            "river_launch", new VehicleDynamicsController.Profile(
                    VehicleDynamicsController.Type.WATERCRAFT, 22.0, 5.0, 9.0, 1.2, 0.9, 0.8, 120.0),
            "mechanical_barge", new VehicleDynamicsController.Profile(
                    VehicleDynamicsController.Type.WATERCRAFT, 10.0, 2.0, 5.0, 0.8, 0.45, 0.5, 240.0),
            "offroad_utility", new VehicleDynamicsController.Profile(
                    VehicleDynamicsController.Type.OFFROAD, 18.0, 4.0, 8.0, 1.5, 1.1, 0.7, 180.0)
    );

    private VehicleDynamicsCatalog() { }

    public static VehicleDynamicsController.Profile get(String vehicleId) {
        if (vehicleId == null || vehicleId.isBlank()) return null;
        return PROFILES.get(vehicleId);
    }

    public static Map<String, VehicleDynamicsController.Profile> profiles() {
        return PROFILES;
    }
}
