package dev.seakergg.frontierindustries.player;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.protocol.FlyMode;
import com.hypixel.hytale.protocol.MovementSettings;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.movement.MovementManager;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.transaction.ItemStackSlotTransaction;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Enables synchronized Hytale flight only while the chest jetpack is equipped
 * and has fuel. Fuel is stored on the armor ItemStack and persisted periodically.
 */
public final class JetpackRuntimeSystem extends EntityTickingSystem<EntityStore> {
    public static final String JETPACK_ITEM_ID = "Equipment_Jetpack";
    public static final String FUEL_METADATA = "FrontierJetpackFuel";
    public static final double FUEL_CAPACITY = 100.0;
    private static final double FUEL_PER_SECOND = 10.0;
    private static final double EPSILON = 1.0e-6;
    private static final double FUEL_SAVE_INTERVAL_SECONDS = 0.25;
    private static final float HORIZONTAL_FLY_SPEED = 5.0f;
    private static final float VERTICAL_FLY_SPEED = 8.0f;

    private static final ComponentType<EntityStore, InventoryComponent.Armor> ARMOR_TYPE =
            InventoryComponent.Armor.getComponentType();
    private static final ComponentType<EntityStore, MovementManager> MOVEMENT_MANAGER_TYPE =
            MovementManager.getComponentType();
    private static final ComponentType<EntityStore, MovementStatesComponent> MOVEMENT_STATES_TYPE =
            MovementStatesComponent.getComponentType();
    private static final ComponentType<EntityStore, PlayerRef> PLAYER_REF_TYPE =
            PlayerRef.getComponentType();

    private final Query<EntityStore> query = Query.and(
            Player.getComponentType(), ARMOR_TYPE, MOVEMENT_MANAGER_TYPE,
            MOVEMENT_STATES_TYPE, PLAYER_REF_TYPE);
    private final Map<PlayerRef, RuntimeState> runtimeStates =
            Collections.synchronizedMap(new WeakHashMap<>());

    @Override
    public Query<EntityStore> getQuery() {
        return query;
    }

    @Override
    public boolean isParallel(int chunkCount, int entityCount) {
        return false;
    }

    @Override
    public void tick(
            float deltaSeconds,
            int index,
            @Nonnull ArchetypeChunk<EntityStore> chunk,
            @Nonnull Store<EntityStore> store,
            @Nonnull CommandBuffer<EntityStore> commandBuffer) {
        InventoryComponent.Armor armor = chunk.getComponent(index, ARMOR_TYPE);
        MovementManager movementManager = chunk.getComponent(index, MOVEMENT_MANAGER_TYPE);
        MovementStatesComponent movementStates = chunk.getComponent(index, MOVEMENT_STATES_TYPE);
        PlayerRef playerRef = chunk.getComponent(index, PLAYER_REF_TYPE);
        if (armor == null || movementManager == null || movementStates == null || playerRef == null) {
            return;
        }

        var armorInventory = armor.getInventory();
        short jetpackSlot = findJetpackSlot(armorInventory);
        if (jetpackSlot < 0) {
            runtimeStates.remove(playerRef);
            applyFlightSettings(movementManager, playerRef, false);
            return;
        }

        ItemStack equippedStack = armorInventory.getItemStack(jetpackSlot);
        if (equippedStack == null) {
            runtimeStates.remove(playerRef);
            applyFlightSettings(movementManager, playerRef, false);
            return;
        }

        double storedFuel = readFuel(equippedStack);
        RuntimeState state = runtimeStates.get(playerRef);
        if (state == null || state.slot != jetpackSlot
                || Math.abs(storedFuel - state.lastPersistedFuel) > EPSILON) {
            state = new RuntimeState(
                    new JetpackController(FUEL_CAPACITY, FUEL_PER_SECOND, VERTICAL_FLY_SPEED, storedFuel),
                    jetpackSlot,
                    storedFuel);
            runtimeStates.put(playerRef, state);
        }

        MovementSettings defaults = movementManager.getDefaultSettings();
        boolean jetpackOwnsFlight = defaults.fly == FlyMode.Disabled;
        boolean flightAvailable = jetpackOwnsFlight && state.controller.fuel() > EPSILON;
        applyFlightSettings(movementManager, playerRef, flightAvailable);

        boolean thrustHeld = jetpackOwnsFlight && movementStates.getMovementStates().flying;
        JetpackController.TickResult result =
                state.controller.tick(jetpackOwnsFlight, thrustHeld, deltaSeconds);

        if (Double.isFinite(deltaSeconds) && deltaSeconds > 0.0) {
            state.persistAccumulator += Math.min(deltaSeconds, 0.25);
        }

        double currentFuel = result.fuel();
        boolean mustPersist = state.persistAccumulator >= FUEL_SAVE_INTERVAL_SECONDS
                || result.status() == JetpackController.Status.EMPTY
                || currentFuel <= EPSILON;
        if (mustPersist && Math.abs(currentFuel - state.lastPersistedFuel) > EPSILON) {
            ItemStack updatedStack = equippedStack.withMetadata(FUEL_METADATA, Codec.DOUBLE, currentFuel);
            ItemStackSlotTransaction transaction =
                    armorInventory.setItemStackForSlot(jetpackSlot, updatedStack);
            if (transaction.succeeded()) {
                state.lastPersistedFuel = currentFuel;
                state.persistAccumulator = 0.0;
            }
        }

        if (currentFuel <= EPSILON) {
            applyFlightSettings(movementManager, playerRef, false);
        }
    }

    private static short findJetpackSlot(com.hypixel.hytale.server.core.inventory.container.ItemContainer armor) {
        for (short slot = 0; slot < armor.getCapacity(); slot++) {
            ItemStack itemStack = armor.getItemStack(slot);
            if (itemStack != null && JETPACK_ITEM_ID.equals(itemStack.getItemId())) {
                return slot;
            }
        }
        return -1;
    }

    private static double readFuel(ItemStack itemStack) {
        Double storedFuel = itemStack.getFromMetadataOrNull(FUEL_METADATA, Codec.DOUBLE);
        if (storedFuel == null) {
            return FUEL_CAPACITY;
        }
        if (!Double.isFinite(storedFuel) || storedFuel < 0.0 || storedFuel > FUEL_CAPACITY) {
            return 0.0;
        }
        return storedFuel;
    }

    private static void applyFlightSettings(
            MovementManager manager, PlayerRef playerRef, boolean enabled) {
        MovementSettings defaults = manager.getDefaultSettings();
        if (defaults.fly != FlyMode.Disabled) {
            return;
        }

        MovementSettings settings = manager.getSettings();
        FlyMode desiredFly = enabled ? FlyMode.Allowed : FlyMode.Disabled;
        float desiredHorizontal = enabled ? HORIZONTAL_FLY_SPEED : defaults.horizontalFlySpeed;
        float desiredVertical = enabled ? VERTICAL_FLY_SPEED : defaults.verticalFlySpeed;
        if (settings.fly == desiredFly
                && Math.abs(settings.horizontalFlySpeed - desiredHorizontal) < 0.001f
                && Math.abs(settings.verticalFlySpeed - desiredVertical) < 0.001f) {
            return;
        }

        settings.fly = desiredFly;
        settings.horizontalFlySpeed = desiredHorizontal;
        settings.verticalFlySpeed = desiredVertical;
        manager.update(playerRef.getPacketHandler());
    }

    private static final class RuntimeState {
        private final JetpackController controller;
        private final short slot;
        private double persistAccumulator;
        private double lastPersistedFuel;

        private RuntimeState(JetpackController controller, short slot, double initialFuel) {
            this.controller = controller;
            this.slot = slot;
            this.lastPersistedFuel = initialFuel;
        }
    }
}
