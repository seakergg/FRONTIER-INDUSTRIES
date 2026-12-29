package dev.seakergg.frontierindustries.mechanical.fluid;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.server.core.asset.type.fluid.Fluid;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.component.Ref;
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
import com.hypixel.hytale.server.core.universe.world.chunk.section.ChunkSection;
import com.hypixel.hytale.server.core.universe.world.chunk.section.FluidSection;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3i;

import javax.annotation.Nonnull;

/** Handles inventory-safe transfers between the Frontier canister and fluid block storage. */
public final class FluidCanisterUseSystem extends EntityEventSystem<EntityStore, UseBlockEvent.Post> {
    public static final String CANISTER_ITEM_ID = "Frontier_Fluid_Canister";
    public static final String FLUID_ID_METADATA = "FrontierFluidId";
    public static final String FLUID_VOLUME_METADATA = "FrontierFluidVolume";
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
        var worldStore = event.getChunkGrid().getStore();
        var chunkStore = worldStore.getExternalData();
        if (chunkStore == null) return;

        Vector3i target = event.getTargetBlock();
        SectionReader reader = new SectionReader(chunkStore);
        if (!reader.hasStorageInMemory(target.x, target.y, target.z)) {
            return;
        }
        Holder<ChunkStore> holder =
                reader.getBlockComponentHolder(target.x, target.y, target.z);
        FluidStorageComponent storage = holder == null
                ? null : holder.getComponent(fluidStorageComponentType);

        if (storage != null) {
            if (!storage.isEnabled() || !storage.isValid()) {
                return;
            }
            FluidCanisterTransfer.Plan plan = FluidCanisterTransfer.plan(
                    fluidId, canisterVolume,
                    storage.getFluidId(), storage.getVolume(), storage.getCapacity());
            if (plan == null) {
                return;
            }

            ItemStack updatedStack = withFluidState(
                    held, plan.resultingCanisterFluidId(), plan.resultingCanisterVolume());
            if (!replaceHeldStack(hotbar, activeSlot, updatedStack)) {
                return;
            }

            double transferred = plan.direction() == FluidCanisterTransfer.Direction.DRAIN_STORAGE
                    ? storage.drain(plan.amount())
                    : storage.fill(plan.fluidId(), plan.amount());
            if (Math.abs(transferred - plan.amount()) > EPSILON) {
                restoreHeldStack(hotbar, activeSlot, held);
            }
            return;
        }

        collectWorldFluidSource(worldStore, reader, target, hotbar, activeSlot, held, fluidId, canisterVolume);
    }

    private static void collectWorldFluidSource(
            Store<ChunkStore> worldStore,
            SectionReader reader,
            Vector3i target,
            InventoryComponent.Hotbar hotbar,
            byte activeSlot,
            ItemStack originalStack,
            String canisterFluidId,
            double canisterVolume) {
        int worldFluidId = reader.getFluidId(target.x, target.y, target.z);
        String worldFluidKey = Fluid.getAssetMap().getAsset(worldFluidId) == null
                ? "" : Fluid.getAssetMap().getAsset(worldFluidId).getId();
        WorldFluidSourceCatalog.Source source =
                WorldFluidSourceCatalog.findByWorldFluidId(worldFluidKey).orElse(null);
        if (source == null) {
            return;
        }

        int sourceFluidId = Fluid.getAssetMap().getIndexOrDefault(
                source.worldFluidId(), Fluid.UNKNOWN_ID);
        if (sourceFluidId == Fluid.UNKNOWN_ID || sourceFluidId == Fluid.EMPTY_ID) {
            return;
        }
        Fluid sourceFluid = Fluid.getAssetMap().getAsset(sourceFluidId);
        if (sourceFluid == null || sourceFluid.isUnknown() || sourceFluid.getMaxFluidLevel() <= 0) {
            return;
        }

        int worldFluidLevel = Byte.toUnsignedInt(reader.getFluidLevel(target.x, target.y, target.z));
        if (!WorldFluidSourceIntake.canCollect(
                worldFluidId, sourceFluidId, worldFluidLevel, sourceFluid.getMaxFluidLevel(),
                canisterFluidId, canisterVolume)) {
            return;
        }

        Ref<ChunkStore> sectionRef = reader.sectionAt(target.x, target.y, target.z);
        if (sectionRef == null) {
            return;
        }
        FluidSection fluidSection = worldStore.getComponent(sectionRef, FluidSection.getComponentType());
        ChunkSection chunkSection = worldStore.getComponent(sectionRef, ChunkSection.getComponentType());
        if (fluidSection == null || !fluidSection.isLoaded() || chunkSection == null) {
            return;
        }

        int localX = Math.floorMod(target.x, ChunkUtil.SIZE);
        int localY = Math.floorMod(target.y, ChunkUtil.SIZE);
        int localZ = Math.floorMod(target.z, ChunkUtil.SIZE);
        int fluidIndex = ChunkUtil.indexBlock(localX, localY, localZ);
        if (fluidSection.getFluidId(fluidIndex) != sourceFluidId
                || Byte.toUnsignedInt(fluidSection.getFluidLevel(fluidIndex)) != worldFluidLevel) {
            return;
        }

        ItemStack filledCanister = withFluidState(
                originalStack, source.storageFluidId(), FluidCanisterTransfer.CAPACITY);
        if (!replaceHeldStack(hotbar, activeSlot, filledCanister)) {
            return;
        }

        if (fluidSection.getFluidId(fluidIndex) != worldFluidId
                || Byte.toUnsignedInt(fluidSection.getFluidLevel(fluidIndex)) != worldFluidLevel) {
            restoreHeldStack(hotbar, activeSlot, originalStack);
            return;
        }

        boolean infiniteSource = InfiniteFluidSource.isInfiniteSource(
                reader, target.x, target.y, target.z, worldFluidId, sourceFluid.getMaxFluidLevel());
        if (infiniteSource) {
            return;
        }

        if (!fluidSection.setFluid(fluidIndex, Fluid.EMPTY_ID, (byte) 0)) {
            restoreHeldStack(hotbar, activeSlot, originalStack);
            return;
        }
        chunkSection.markNeedsSaving();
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
