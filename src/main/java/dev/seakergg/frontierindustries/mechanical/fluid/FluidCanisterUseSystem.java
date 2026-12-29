package dev.seakergg.frontierindustries.mechanical.fluid;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.ecs.UseBlockEvent;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.transaction.ItemStackSlotTransaction;
import com.hypixel.hytale.server.core.universe.world.accessor.SectionReader;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3i;

import javax.annotation.Nonnull;

/** Handles inventory-safe transfers between the Frontier canister and fluid block storage. */
public final class FluidCanisterUseSystem extends EntityEventSystem<EntityStore, UseBlockEvent.Post> {
    public static final String CANISTER_ITEM_ID = "Frontier_Fluid_Canister";
    public static final String FLUID_ID_METADATA = "FrontierFluidId";
    public static final String FLUID_VOLUME_METADATA = "FrontierFluidVolume";
    public static final double CANISTER_CAPACITY = 100.0;
    private static final double EPSILON = 1.0e-9;

    private final ComponentType<ChunkStore, FluidStorageComponent> fluidStorageComponentType;
    private final ComponentType<EntityStore, InventoryComponent.Hotbar> hotbarComponentType =
            InventoryComponent.Hotbar.getComponentType();

    public FluidCanisterUseSystem(
            ComponentType<ChunkStore, FluidStorageComponent> fluidStorageComponentType) {
        super(UseBlockEvent.Post.class);
        this.fluidStorageComponentType = fluidStorageComponentType;
    }

    @Override
    public void handle(
            int index,
            @Nonnull ArchetypeChunk<EntityStore> chunk,
            @Nonnull Store<EntityStore> store,
            @Nonnull CommandBuffer<EntityStore> commandBuffer,
            @Nonnull UseBlockEvent.Post event) {
        if (event.getInteractionType() != InteractionType.Use
                || event.getChunkGrid() == null
                || event.getChunkGrid().isDisposed()) {
            return;
        }

        InventoryComponent.Hotbar hotbar = chunk.getComponent(index, hotbarComponentType);
        if (hotbar == null) {
            return;
        }
        byte activeSlot = hotbar.getActiveSlot();
        ItemStack held = hotbar.getActiveItem();
        if (activeSlot < 0 || held == null || !CANISTER_ITEM_ID.equals(held.getItemId())) {
            return;
        }

        String canisterFluidId = held.getFromMetadataOrNull(FLUID_ID_METADATA, Codec.STRING);
        Double storedVolumeValue = held.getFromMetadataOrNull(FLUID_VOLUME_METADATA, Codec.DOUBLE);
        String fluidId = canisterFluidId == null ? "" : canisterFluidId;
        double canisterVolume = storedVolumeValue == null ? 0.0 : storedVolumeValue;
        if (!Double.isFinite(canisterVolume) || canisterVolume < 0.0
                || canisterVolume > CANISTER_CAPACITY + EPSILON
                || (canisterVolume > EPSILON && fluidId.isBlank())) {
            return;
        }

        ChunkStore chunkStore = event.getChunkGrid().getStore().getExternalData();
        if (chunkStore == null) {
            return;
        }

        Vector3i target = event.getTargetBlock();
        SectionReader reader = new SectionReader(chunkStore);
        if (!reader.hasStorageInMemory(target.x, target.y, target.z)) {
            return;
        }
        Holder<ChunkStore> holder =
                reader.getBlockComponentHolder(target.x, target.y, target.z);
        FluidStorageComponent storage = holder == null
                ? null : holder.getComponent(fluidStorageComponentType);
        if (storage == null || !storage.isEnabled() || !storage.isValid()) {
            return;
        }

        if (canisterVolume <= EPSILON) {
            drainStorageIntoCanister(hotbar, activeSlot, held, storage);
        } else {
            fillStorageFromCanister(hotbar, activeSlot, held, storage, fluidId, canisterVolume);
        }
    }

    private static void drainStorageIntoCanister(
            InventoryComponent.Hotbar hotbar,
            byte activeSlot,
            ItemStack originalStack,
            FluidStorageComponent storage) {
        if (storage.getVolume() <= EPSILON || storage.getFluidId().isBlank()) {
            return;
        }

        double transferAmount = Math.min(CANISTER_CAPACITY, storage.getVolume());
        String transferredFluidId = storage.getFluidId();
        ItemStack updatedStack = withFluidState(
                originalStack, transferredFluidId, transferAmount);
        if (!replaceHeldStack(hotbar, activeSlot, updatedStack)) {
            return;
        }

        double drained = storage.drain(transferAmount);
        if (Math.abs(drained - transferAmount) > EPSILON) {
            restoreHeldStack(hotbar, activeSlot, originalStack);
        }
    }

    private static void fillStorageFromCanister(
            InventoryComponent.Hotbar hotbar,
            byte activeSlot,
            ItemStack originalStack,
            FluidStorageComponent storage,
            String fluidId,
            double canisterVolume) {
        if (storage.getVolume() > EPSILON && !fluidId.equals(storage.getFluidId())) {
            return;
        }

        double transferAmount = Math.min(
                canisterVolume, Math.max(0.0, storage.getCapacity() - storage.getVolume()));
        if (transferAmount <= EPSILON) {
            return;
        }

        double remainingVolume = Math.max(0.0, canisterVolume - transferAmount);
        String remainingFluidId = remainingVolume > EPSILON ? fluidId : "";
        ItemStack updatedStack = withFluidState(
                originalStack, remainingFluidId, remainingVolume);
        if (!replaceHeldStack(hotbar, activeSlot, updatedStack)) {
            return;
        }

        double filled = storage.fill(fluidId, transferAmount);
        if (Math.abs(filled - transferAmount) > EPSILON) {
            restoreHeldStack(hotbar, activeSlot, originalStack);
        }
    }

    private static ItemStack withFluidState(ItemStack source, String fluidId, double volume) {
        return source.withMetadata(FLUID_ID_METADATA, Codec.STRING, fluidId)
                .withMetadata(FLUID_VOLUME_METADATA, Codec.DOUBLE, volume);
    }

    private static boolean replaceHeldStack(
            InventoryComponent.Hotbar hotbar, byte activeSlot, ItemStack replacement) {
        ItemStackSlotTransaction transaction = hotbar.getInventory()
                .setItemStackForSlot((short) activeSlot, replacement);
        return transaction.succeeded();
    }

    private static void restoreHeldStack(
            InventoryComponent.Hotbar hotbar, byte activeSlot, ItemStack original) {
        ItemStackSlotTransaction rollback = hotbar.getInventory()
                .setItemStackForSlot((short) activeSlot, original);
        if (!rollback.succeeded()) {
            throw new IllegalStateException("Could not roll back fluid canister inventory update.");
        }
    }

    @Override
    public Query<EntityStore> getQuery() {
        return Player.getComponentType();
    }
}
