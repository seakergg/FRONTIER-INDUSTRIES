package dev.seakergg.frontierindustries.mechanical.runtime;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class VehicleProfileConsistencyTest {
    private static final Path PROFILES = Path.of("src/main/resources/Server/Entity/VehicleProfiles");

    @Test
    void everyVehicleProfileMatchesItsRuntimeCapacityAndMovementCatalog() throws IOException {
        Map<String, VehicleRuntimeRegistry.Capacity> expected = Map.of(
                "river_launch", new VehicleRuntimeRegistry.Capacity(2, 2),
                "mechanical_barge", new VehicleRuntimeRegistry.Capacity(6, 24),
                "offroad_utility", new VehicleRuntimeRegistry.Capacity(4, 8));

        assertEquals(expected.keySet(), VehicleDynamicsCatalog.profiles().keySet());

        for (var entry : expected.entrySet()) {
            String id = entry.getKey();
            JsonObject profile;
            try (var reader = Files.newBufferedReader(PROFILES.resolve(id + ".json"))) {
                profile = JsonParser.parseReader(reader).getAsJsonObject();
            }

            assertEquals(id, profile.get("Id").getAsString(), id + " profile ID");
            JsonObject capacity = profile.getAsJsonObject("Capacity");
            assertEquals(entry.getValue().occupants(), capacity.get("Passengers").getAsInt(),
                    id + " occupant capacity");
            assertEquals(entry.getValue().cargoSlots(), capacity.get("CargoSlots").getAsInt(),
                    id + " cargo capacity");

            JsonObject movement = profile.getAsJsonObject("Movement");
            assertEquals(VehicleDynamicsCatalog.get(id).maxSpeed(),
                    movement.get("MaxSpeed").getAsDouble(), 1.0e-9, id + " maximum speed");

            assertFalse(profile.get("CombatEnabled").getAsBoolean(),
                    id + " must remain a civilian transport vehicle");
            assertTrue(profile.has("Model"), id + " must reference its model");
            assertTrue(profile.has("Animation"), id + " must reference its animation");
        }
    }

    @Test
    void everyRuntimeVehicleHasAProfile() throws IOException {
        try (var paths = Files.list(PROFILES)) {
            var profileIds = paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".json"))
                    .map(path -> path.getFileName().toString().replaceFirst("\\.json$", ""))
                    .collect(java.util.stream.Collectors.toSet());
            assertTrue(profileIds.containsAll(VehicleDynamicsCatalog.profiles().keySet()),
                    "Every runtime-supported vehicle must have a profile; additional legacy profiles are allowed");
        }
    }
}
