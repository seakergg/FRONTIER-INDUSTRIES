package dev.seakergg.frontierindustries.mechanical.fluid;

import com.hypixel.hytale.server.core.asset.type.fluid.Fluid;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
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

/**
 * Preserves a complete 2x2 water source when the vanilla wooden bucket is filled.
 * The native item state is used so the filled bucket retains its normal vanilla behavior.
 */
public final class WoodenBucketInfiniteSourceSystem
        extends EntityEventSystem<EntityStore, UseBlockEvent.Pre> {
    public static final String EMPTY_BUCKET_ITEM_ID = "Container_Bucket";
    public static final String FILLED_WATER_STATE = "Filled_Water";
    public static final String FILLED_WATER_ITEM_ID = "Container_Bucket_Water";
    private static final String WATER_SOURCE_ID = "Water_Source";

    private final com.hypixel.hytale.component.ComponentType<EntityStore, InventoryComponent.Hotbar>
            hotbarComponentType = InventoryComponent.Hotbar.getComponentType();

    public WoodenBucketInfiniteSourceSystem() {
        super(UseBlockEvent.Pre.class);
    }

    @Override
    public void handle(
            int index,
            @Nonnull ArchetypeChunk<EntityStore> chunk,
            @Nonnull Store<EntityStore> store,
            @Nonnull CommandBuffer<EntityStore> commandBuffer,
            @Nonnull UseBlockEvent.Pre event) {
        if (event.getChunkGrid() == null || event.getChunkGrid().isDisposed()) {
            return;
        }

        InventoryComponent.Hotbar hotbar = chunk.getComponent(index, hotbarComponentType);
        if (hotbar == null) {
            return;
        }

        byte activeSlot = hotbar.getActiveSlot();
        ItemStack held = hotbar.getActiveItem();
        if (activeSlot < 0 || held == null || !EMPTY_BUCKET_ITEM_ID.equals(held.getItemId())) {
            return;
        }

        var worldStore = event.getChunkGrid().getStore();
        ChunkStore chunkStore = worldStore.getExternalData();
        if (chunkStore == null) {
            return;
        }

        Vector3i target = event.getTargetBlock();
        if (target == null) {
            return;
        }
        SectionReader reader = new SectionReader(chunkStore);
        if (!reader.hasStorageInMemory(target.x, target.y, target.z)) {
            return;
        }

        int worldFluidId = reader.getFluidId(target.x, target.y, target.z);
        Fluid worldFluid = Fluid.getAssetMap().getAsset(worldFluidId);
        if (worldFluid == null || worldFluid.isUnknown()
                || !WATER_SOURCE_ID.equals(worldFluid.getId())
                || worldFluid.getMaxFluidLevel() <= 0) {
            return;
        }

        int fluidLevel = Byte.toUnsignedInt(reader.getFluidLevel(target.x, target.y, target.z));
        if (fluidLevel != worldFluid.getMaxFluidLevel()
                || !InfiniteFluidSource.isInfiniteSource(
                        reader, target.x, target.y, target.z,
                        worldFluidId, worldFluid.getMaxFluidLevel())) {
            return;
        }

        ItemStack filledBucket = held.withState(FILLED_WATER_STATE);
        if (filledBucket == null || !FILLED_WATER_ITEM_ID.equals(filledBucket.getItemId())) {
            return;
        }

        ItemStackSlotTransaction transaction = hotbar.getInventory()
                .setItemStackForSlot((short) activeSlot, filledBucket);
        if (!transaction.succeeded()) {
            return;
        }

        // Cancel only after the inventory transition succeeds. The four source cells remain untouched.
        event.setCancelled(true);
    }

    @Override
    public Query<EntityStore> getQuery() {
        return Player.getComponentType();
    }
}
