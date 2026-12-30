package dev.seakergg.frontierindustries.mechanical.runtime;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

/**
 * Server-authoritative logical state for civilian transport vehicles.
 *
 * The registry owns occupancy, cargo slot reservations and the last simulated
 * motion state. A Hytale 0.9.0 entity adapter must call it from the server
 * thread and mirror snapshots to native entities; this class does not pretend
 * to spawn or move Hytale entities by itself.
 */
public final class VehicleRuntimeRegistry {
    private static final VehicleDynamicsController DYNAMICS = new VehicleDynamicsController();
    public record Capacity(int occupants, int cargoSlots) {
        public Capacity {
            if (occupants < 1 || cargoSlots < 0) {
                throw new IllegalArgumentException("Invalid vehicle capacity.");
            }
        }
    }

    public record Cargo(String itemId, int quantity) {
        public Cargo {
            if (itemId == null || itemId.isBlank() || quantity < 1) {
                throw new IllegalArgumentException("Cargo needs an item ID and positive quantity.");
            }
        }
    }

    public record Snapshot(UUID entityId, String vehicleId, UUID driver,
                           List<UUID> passengers, List<Optional<Cargo>> cargo,
                           VehicleDynamicsController.State motion) {
        public Snapshot {
            passengers = List.copyOf(passengers);
            cargo = Collections.unmodifiableList(new ArrayList<>(cargo));
        }
    }

    private static final Map<String, Capacity> CAPACITIES = Map.of(
            "river_launch", new Capacity(2, 2),
            "mechanical_barge", new Capacity(6, 24),
            "offroad_utility", new Capacity(4, 8)
    );

    private static final class Entry {
        private final UUID entityId;
        private final String vehicleId;
        private UUID driver;
        private final List<UUID> passengers = new ArrayList<>();
        private final List<Optional<Cargo>> cargo = new ArrayList<>();
        private VehicleDynamicsController.State motion = VehicleDynamicsController.State.stopped();

        private Entry(UUID entityId, String vehicleId) {
            this.entityId = entityId;
            this.vehicleId = vehicleId;
            for (int slot = 0; slot < CAPACITIES.get(vehicleId).cargoSlots(); slot++) {
                cargo.add(Optional.empty());
            }
        }
    }

    private final Map<UUID, Entry> vehicles = new HashMap<>();
    private final Map<UUID, UUID> occupiedBy = new HashMap<>();

    public synchronized Snapshot register(UUID entityId, String vehicleId) {
        Objects.requireNonNull(entityId, "entityId");
        if (vehicleId == null || vehicleId.isBlank() || !CAPACITIES.containsKey(vehicleId)) {
            throw new IllegalArgumentException("Unknown civilian vehicle: " + vehicleId);
        }
        if (vehicles.containsKey(entityId)) {
            throw new IllegalStateException("Vehicle entity is already registered.");
        }
        Entry entry = new Entry(entityId, vehicleId);
        vehicles.put(entityId, entry);
        return snapshot(entry);
    }

    public synchronized boolean unregister(UUID entityId) {
        Objects.requireNonNull(entityId, "entityId");
        Entry entry = vehicles.remove(entityId);
        if (entry == null) return false;
        if (entry.driver != null) occupiedBy.remove(entry.driver);
        for (UUID passenger : entry.passengers) occupiedBy.remove(passenger);
        return true;
    }

    /** Assigns the first occupant as driver; subsequent occupants are passengers. */
    public synchronized boolean board(UUID entityId, UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        Entry entry = requireVehicle(entityId);
        Capacity capacity = CAPACITIES.get(entry.vehicleId);
        if (occupiedBy.containsKey(playerId)
                || entry.passengers.size() + (entry.driver == null ? 0 : 1) >= capacity.occupants()) {
            return false;
        }
        if (entry.driver == null) entry.driver = playerId;
        else entry.passengers.add(playerId);
        occupiedBy.put(playerId, entityId);
        return true;
    }

    public synchronized boolean leave(UUID entityId, UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        Entry entry = requireVehicle(entityId);
        if (playerId.equals(entry.driver)) {
            if (!entry.passengers.isEmpty()) {
                UUID promoted = entry.passengers.remove(0);
                entry.driver = promoted;
            } else {
                entry.driver = null;
                entry.motion = new VehicleDynamicsController.State(
                        entry.motion.x(), entry.motion.z(), entry.motion.headingRadians(),
                        0.0, entry.motion.afloat(), entry.motion.simulationTicks());
            }
            occupiedBy.remove(playerId);
            return true;
        }
        boolean removed = entry.passengers.remove(playerId);
        if (removed) occupiedBy.remove(playerId);
        return removed;
    }

    public synchronized boolean storeCargo(UUID entityId, Cargo cargo) {
        Objects.requireNonNull(cargo, "cargo");
        Entry entry = requireVehicle(entityId);
        for (int slot = 0; slot < entry.cargo.size(); slot++) {
            if (entry.cargo.get(slot).isEmpty()) {
                entry.cargo.set(slot, Optional.of(cargo));
                return true;
            }
        }
        return false;
    }

    /** Stores cargo in one exact slot without shifting or replacing existing contents. */
    public synchronized boolean storeCargo(UUID entityId, int slot, Cargo cargo) {
        Objects.requireNonNull(cargo, "cargo");
        Entry entry = requireVehicle(entityId);
        if (slot < 0 || slot >= entry.cargo.size() || entry.cargo.get(slot).isPresent()) {
            return false;
        }
        entry.cargo.set(slot, Optional.of(cargo));
        return true;
    }

    /** Returns the fixed number of indexed cargo slots for a registered vehicle. */
    public synchronized int cargoSlotCount(UUID entityId) {
        return requireVehicle(entityId).cargo.size();
    }

    public synchronized Optional<Cargo> takeCargo(UUID entityId, int slot) {
        Entry entry = requireVehicle(entityId);
        if (slot < 0 || slot >= entry.cargo.size()) return Optional.empty();
        Optional<Cargo> cargo = entry.cargo.get(slot);
        entry.cargo.set(slot, Optional.empty());
        return cargo;
    }

    /**
     * Applies motion only when the caller is still the vehicle's current driver.
     * The native adapter must authenticate the player before calling this method.
     */
    public synchronized boolean updateMotion(UUID entityId, UUID driverId,
                                             VehicleDynamicsController.State state) {
        Objects.requireNonNull(driverId, "driverId");
        Objects.requireNonNull(state, "state");
        Entry entry = requireVehicle(entityId);
        if (!driverId.equals(entry.driver)) return false;
        entry.motion = state;
        return true;
    }


    /**
     * Advances one server-authoritative simulation tick for the authenticated driver.
     * Returns empty when the caller is not the current driver. The caller must
     * obtain input and environment data from trusted server-side Hytale state.
     */
    public synchronized Optional<VehicleDynamicsController.State> simulate(
            UUID entityId, UUID driverId, VehicleDynamicsController.Input input,
            VehicleDynamicsController.Environment environment,
            VehicleDynamicsController.Drive drive, double deltaSeconds) {
        Objects.requireNonNull(driverId, "driverId");
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(environment, "environment");
        Objects.requireNonNull(drive, "drive");
        Entry entry = requireVehicle(entityId);
        if (!driverId.equals(entry.driver)) return Optional.empty();
        VehicleDynamicsController.Profile profile = VehicleDynamicsCatalog.get(entry.vehicleId);
        if (profile == null) {
            throw new IllegalStateException("Registered vehicle has no dynamics profile: " + entry.vehicleId);
        }
        entry.motion = DYNAMICS.step(
                profile, entry.motion, input, environment, drive, deltaSeconds);
        return Optional.of(entry.motion);
    }

    public synchronized Optional<Snapshot> snapshot(UUID entityId) {
        Objects.requireNonNull(entityId, "entityId");
        Entry entry = vehicles.get(entityId);
        return entry == null ? Optional.empty() : Optional.of(snapshot(entry));
    }

    public synchronized Optional<UUID> vehicleOf(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        return Optional.ofNullable(occupiedBy.get(playerId));
    }

    public static Capacity capacityOf(String vehicleId) {
        Capacity capacity = CAPACITIES.get(vehicleId);
        if (capacity == null) throw new IllegalArgumentException("Unknown civilian vehicle: " + vehicleId);
        return capacity;
    }

    private Entry requireVehicle(UUID entityId) {
        Entry entry = vehicles.get(Objects.requireNonNull(entityId, "entityId"));
        if (entry == null) throw new IllegalArgumentException("Vehicle entity is not registered.");
        return entry;
    }

    private static Snapshot snapshot(Entry entry) {
        return new Snapshot(entry.entityId, entry.vehicleId, entry.driver,
                entry.passengers, entry.cargo, entry.motion);
    }
}
