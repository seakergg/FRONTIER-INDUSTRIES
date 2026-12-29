package dev.seakergg.frontierindustries.mechanical;

import dev.seakergg.frontierindustries.mechanical.waystone.WaystoneRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class WaystoneRegistryTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void persistsWaystonesAcrossRegistryRestarts() {
        Path file = temporaryDirectory.resolve("waystones.json");
        UUID owner = UUID.randomUUID();
        WaystoneRegistry first = new WaystoneRegistry(file);
        WaystoneRegistry.Waypoint created = first.register(owner, "Home", "overworld", 12, 64, -8);

        WaystoneRegistry restarted = new WaystoneRegistry(file);

        assertEquals(created, restarted.find(created.id()).orElseThrow());
        assertEquals(1, restarted.listOwned(owner).size());
    }

    @Test
    void enforcesOwnerScopedNamesAndLocations() {
        WaystoneRegistry registry = new WaystoneRegistry(temporaryDirectory.resolve("waystones.json"));
        UUID owner = UUID.randomUUID();
        UUID other = UUID.randomUUID();

        registry.register(owner, "Home", "overworld", 1, 2, 3);
        assertThrows(IllegalArgumentException.class,
                () -> registry.register(owner, "home", "nether", 4, 5, 6));
        assertThrows(IllegalArgumentException.class,
                () -> registry.register(owner, "Mine", "overworld", 1, 2, 3));
        assertDoesNotThrow(() -> registry.register(other, "Home", "overworld", 1, 2, 3));
    }

    @Test
    void renameAndRemoveRequireOwnership() {
        WaystoneRegistry registry = new WaystoneRegistry(temporaryDirectory.resolve("waystones.json"));
        UUID owner = UUID.randomUUID();
        UUID stranger = UUID.randomUUID();
        WaystoneRegistry.Waypoint point = registry.register(owner, "Old", "overworld", 0, 64, 0);

        assertThrows(WaystoneRegistry.WaystoneAccessException.class,
                () -> registry.rename(stranger, point.id(), "Stolen"));
        assertThrows(WaystoneRegistry.WaystoneAccessException.class,
                () -> registry.remove(stranger, point.id()));
        assertEquals("New", registry.rename(owner, point.id(), "New").name());
        assertTrue(registry.remove(owner, point.id()));
        assertFalse(registry.remove(owner, point.id()));
    }

    @Test
    void enforcesPerPlayerLimit() {
        WaystoneRegistry registry = new WaystoneRegistry(temporaryDirectory.resolve("waystones.json"));
        UUID owner = UUID.randomUUID();
        for (int i = 0; i < WaystoneRegistry.MAX_WAYSTONES_PER_PLAYER; i++) {
            registry.register(owner, "Point " + i, "world", i, 64, 0);
        }
        assertThrows(WaystoneRegistry.WaystoneLimitException.class,
                () -> registry.register(owner, "One too many", "world", 99, 64, 0));
    }

    @Test
    void rejectsBlankAndControlCharacterNames() {
        WaystoneRegistry registry = new WaystoneRegistry(temporaryDirectory.resolve("waystones.json"));
        UUID owner = UUID.randomUUID();
        assertThrows(IllegalArgumentException.class,
                () -> registry.register(owner, "  ", "world", 0, 0, 0));
        assertThrows(IllegalArgumentException.class,
                () -> registry.register(owner, "bad\nname", "world", 0, 0, 0));
    }
}
