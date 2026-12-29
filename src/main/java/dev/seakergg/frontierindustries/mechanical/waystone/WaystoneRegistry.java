package dev.seakergg.frontierindustries.mechanical.waystone;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.*;

/**
 * Persistent, server-independent registry for player-owned Waystone anchors.
 * Teleportation and Hytale world/entity integration are deliberately handled
 * by a separate runtime layer.
 */
public final class WaystoneRegistry {
    public static final int MAX_WAYSTONES_PER_PLAYER = 32;
    public static final int MAX_NAME_LENGTH = 32;
    private static final int SCHEMA_VERSION = 1;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path storageFile;
    private final Map<UUID, Waypoint> waypoints = new HashMap<>();

    public WaystoneRegistry(Path storageFile) {
        this.storageFile = Objects.requireNonNull(storageFile, "storageFile").toAbsolutePath();
        load();
    }

    public synchronized Waypoint register(UUID ownerId, String name, String worldId,
                                          int x, int y, int z) {
        Objects.requireNonNull(ownerId, "ownerId");
        String normalizedName = validateName(name);
        String normalizedWorld = validateWorldId(worldId);
        long ownedCount = waypoints.values().stream()
                .filter(point -> point.ownerId().equals(ownerId)).count();
        if (ownedCount >= MAX_WAYSTONES_PER_PLAYER) {
            throw new WaystoneLimitException();
        }
        ensureUniqueName(ownerId, normalizedName, null);
        boolean duplicateLocation = waypoints.values().stream().anyMatch(point ->
                point.ownerId().equals(ownerId)
                        && point.worldId().equals(normalizedWorld)
                        && point.x() == x && point.y() == y && point.z() == z);
        if (duplicateLocation) {
            throw new IllegalArgumentException("A Waystone is already registered at this location.");
        }

        Waypoint waypoint = new Waypoint(UUID.randomUUID(), ownerId, normalizedName,
                normalizedWorld, x, y, z, Instant.now());
        Map<UUID, Waypoint> updated = new HashMap<>(waypoints);
        updated.put(waypoint.id(), waypoint);
        persist(updated);
        waypoints.put(waypoint.id(), waypoint);
        return waypoint;
    }

    public synchronized Waypoint rename(UUID ownerId, UUID waypointId, String newName) {
        Objects.requireNonNull(ownerId, "ownerId");
        Objects.requireNonNull(waypointId, "waypointId");
        Waypoint current = requireOwned(ownerId, waypointId);
        String normalizedName = validateName(newName);
        ensureUniqueName(ownerId, normalizedName, waypointId);
        Waypoint renamed = new Waypoint(current.id(), current.ownerId(), normalizedName,
                current.worldId(), current.x(), current.y(), current.z(), current.createdAt());
        Map<UUID, Waypoint> updated = new HashMap<>(waypoints);
        updated.put(waypointId, renamed);
        persist(updated);
        waypoints.put(waypointId, renamed);
        return renamed;
    }

    public synchronized boolean remove(UUID ownerId, UUID waypointId) {
        Objects.requireNonNull(ownerId, "ownerId");
        Objects.requireNonNull(waypointId, "waypointId");
        Waypoint current = waypoints.get(waypointId);
        if (current == null) return false;
        if (!current.ownerId().equals(ownerId)) {
            throw new WaystoneAccessException();
        }
        Map<UUID, Waypoint> updated = new HashMap<>(waypoints);
        updated.remove(waypointId);
        persist(updated);
        waypoints.remove(waypointId);
        return true;
    }

    public synchronized Optional<Waypoint> find(UUID waypointId) {
        return Optional.ofNullable(waypoints.get(Objects.requireNonNull(waypointId)));
    }

    public synchronized List<Waypoint> listOwned(UUID ownerId) {
        Objects.requireNonNull(ownerId, "ownerId");
        return waypoints.values().stream()
                .filter(point -> point.ownerId().equals(ownerId))
                .sorted(Comparator.comparing(Waypoint::name, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(Waypoint::id))
                .toList();
    }

    private Waypoint requireOwned(UUID ownerId, UUID waypointId) {
        Waypoint waypoint = waypoints.get(waypointId);
        if (waypoint == null) throw new NoSuchElementException("Waystone destination does not exist.");
        if (!waypoint.ownerId().equals(ownerId)) throw new WaystoneAccessException();
        return waypoint;
    }

    private void ensureUniqueName(UUID ownerId, String name, UUID ignoredId) {
        boolean exists = waypoints.values().stream().anyMatch(point ->
                point.ownerId().equals(ownerId)
                        && !point.id().equals(ignoredId)
                        && point.name().equalsIgnoreCase(name));
        if (exists) throw new IllegalArgumentException("You already have a Waystone with that name.");
    }

    private static String validateName(String name) {
        if (name == null) throw new IllegalArgumentException("Waystone name is required.");
        String value = name.strip();
        if (value.isEmpty() || value.length() > MAX_NAME_LENGTH
                || value.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Waystone name must contain 1-32 printable characters.");
        }
        return value;
    }

    private static String validateWorldId(String worldId) {
        if (worldId == null || worldId.isBlank() || worldId.length() > 128
                || worldId.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("A valid world identifier is required.");
        }
        return worldId.strip();
    }

    private void load() {
        if (!Files.exists(storageFile)) return;
        try {
            StorageSnapshot snapshot = GSON.fromJson(
                    Files.readString(storageFile, StandardCharsets.UTF_8), StorageSnapshot.class);
            if (snapshot == null || snapshot.schemaVersion != SCHEMA_VERSION || snapshot.waypoints == null) {
                throw new WaystoneStorageException("Unsupported or invalid Waystone storage file.");
            }
            Map<UUID, Waypoint> loaded = new HashMap<>();
            Set<String> ownerNames = new HashSet<>();
            Set<String> ownerLocations = new HashSet<>();
            Map<UUID, Integer> ownerCounts = new HashMap<>();
            for (WaypointData data : snapshot.waypoints) {
                Waypoint point = data.toWaypoint();
                if (loaded.putIfAbsent(point.id(), point) != null) {
                    throw new WaystoneStorageException("Duplicate Waystone identifier.");
                }
                String nameKey = point.ownerId() + ":" + point.name().toLowerCase(Locale.ROOT);
                String locationKey = point.ownerId() + ":" + point.worldId() + ":"
                        + point.x() + ":" + point.y() + ":" + point.z();
                if (!ownerNames.add(nameKey) || !ownerLocations.add(locationKey)) {
                    throw new WaystoneStorageException("Duplicate Waystone name or location.");
                }
                int count = ownerCounts.merge(point.ownerId(), 1, Integer::sum);
                if (count > MAX_WAYSTONES_PER_PLAYER) {
                    throw new WaystoneStorageException("Stored player Waystone limit exceeded.");
                }
            }
            waypoints.putAll(loaded);
        } catch (IOException | JsonParseException | IllegalArgumentException ex) {
            if (ex instanceof WaystoneStorageException storageException) throw storageException;
            throw new WaystoneStorageException("Could not load Waystone storage: " + ex.getMessage(), ex);
        }
    }

    private void persist(Map<UUID, Waypoint> updated) {
        Path parent = storageFile.getParent();
        Path temporary = null;
        try {
            if (parent != null) Files.createDirectories(parent);
            StorageSnapshot snapshot = new StorageSnapshot();
            snapshot.schemaVersion = SCHEMA_VERSION;
            snapshot.waypoints = updated.values().stream()
                    .sorted(Comparator.comparing(Waypoint::id))
                    .map(WaypointData::from).toList();
            byte[] bytes = GSON.toJson(snapshot).getBytes(StandardCharsets.UTF_8);
            temporary = Files.createTempFile(parent, "frontier-waystones-", ".tmp");
            Files.write(temporary, bytes);
            try {
                Files.move(temporary, storageFile, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, storageFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new WaystoneStorageException("Could not save Waystone data: " + ex.getMessage(), ex);
        } finally {
            if (temporary != null) {
                try { Files.deleteIfExists(temporary); } catch (IOException ignored) { }
            }
        }
    }

    public record Waypoint(UUID id, UUID ownerId, String name, String worldId,
                           int x, int y, int z, Instant createdAt) {}

    private static final class StorageSnapshot {
        int schemaVersion;
        List<WaypointData> waypoints;
    }

    private static final class WaypointData {
        String id;
        String ownerId;
        String name;
        String worldId;
        int x;
        int y;
        int z;
        String createdAt;

        static WaypointData from(Waypoint point) {
            WaypointData data = new WaypointData();
            data.id = point.id().toString();
            data.ownerId = point.ownerId().toString();
            data.name = point.name();
            data.worldId = point.worldId();
            data.x = point.x();
            data.y = point.y();
            data.z = point.z();
            data.createdAt = point.createdAt().toString();
            return data;
        }

        Waypoint toWaypoint() {
            UUID parsedId = UUID.fromString(id);
            UUID parsedOwner = UUID.fromString(ownerId);
            String parsedName = validateName(name);
            String parsedWorld = validateWorldId(worldId);
            Instant timestamp = Instant.parse(createdAt);
            return new Waypoint(parsedId, parsedOwner, parsedName, parsedWorld,
                    x, y, z, timestamp);
        }
    }

    public static final class WaystoneLimitException extends IllegalStateException {
        public WaystoneLimitException() { super("You can register at most 32 Waystones."); }
    }

    public static final class WaystoneAccessException extends SecurityException {
        public WaystoneAccessException() { super("You do not own this Waystone."); }
    }

    public static final class WaystoneStorageException extends IllegalStateException {
        public WaystoneStorageException(String message) { super(message); }
        public WaystoneStorageException(String message, Throwable cause) { super(message, cause); }
    }
}
