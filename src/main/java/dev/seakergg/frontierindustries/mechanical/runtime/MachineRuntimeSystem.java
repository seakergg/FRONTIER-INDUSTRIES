package dev.seakergg.frontierindustries.mechanical.runtime;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.modules.block.BlockModule;
import com.hypixel.hytale.server.core.modules.block.components.ItemContainerBlock;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.accessor.SectionReader;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import dev.seakergg.frontierindustries.mechanical.KineticNetwork;
import dev.seakergg.frontierindustries.mechanical.fluid.FluidNetworkRuntime;
import dev.seakergg.frontierindustries.mechanical.fluid.FluidLevelVisualRuntime;
import dev.seakergg.frontierindustries.mechanical.fluid.FluidStorageComponent;
import dev.seakergg.frontierindustries.mechanical.fluid.SpoutFluidRuntime;
import dev.seakergg.frontierindustries.mechanical.processing.StagedFluidReservoir;
import dev.seakergg.frontierindustries.mechanical.processing.MachineProcessingComponent;
import dev.seakergg.frontierindustries.mechanical.processing.MachineProcessingEngine;
import dev.seakergg.frontierindustries.mechanical.processing.MachineItemContainerAdapter;
import dev.seakergg.frontierindustries.mechanical.processing.MachineRecipeCatalog;
import dev.seakergg.frontierindustries.mechanical.processing.SteamBurnerComponent;
import dev.seakergg.frontierindustries.mechanical.processing.SteamFuelCatalog;
import dev.seakergg.frontierindustries.mechanical.processing.SteamFuelSystem;
import dev.seakergg.frontierindustries.mechanical.processing.SteamPlantComponent;
import dev.seakergg.frontierindustries.mechanical.processing.SteamPlantRuntimeController;

import java.util.Map;
import java.util.HashMap;
import org.joml.Vector3i;

import javax.annotation.Nonnull;

/** Advances persistent machine components attached to placed block entities. */
public final class MachineRuntimeSystem extends EntityTickingSystem<ChunkStore> {
    private final ComponentType<ChunkStore, MachineRuntimeComponent> componentType;
    private final ComponentType<ChunkStore, ShaftSegmentComponent> shaftSegmentComponentType;
    private final ComponentType<ChunkStore, MachineProcessingComponent> processingComponentType;
    private final ComponentType<ChunkStore, FluidStorageComponent> fluidStorageComponentType;
    private final ComponentType<ChunkStore, SteamBurnerComponent> steamBurnerComponentType;
    private final ComponentType<ChunkStore, SteamPlantComponent> steamPlantComponentType;
    private final ComponentType<ChunkStore, ItemContainerBlock> itemContainerComponentType =
            ItemContainerBlock.getComponentType();
    private final ComponentType<ChunkStore, BlockModule.BlockStateInfo> blockStateInfoType;
    private static final MachineItemContainerAdapter ITEM_CONTAINER_ADAPTER =
            new MachineItemContainerAdapter();
    private static final MachineProcessingEngine PROCESSING_ENGINE =
            new MachineProcessingEngine();
    private final Query<ChunkStore> query;
    private final KineticNetworkRuntime kineticNetworkRuntime = new KineticNetworkRuntime();
    private final FluidNetworkRuntime fluidNetworkRuntime = new FluidNetworkRuntime();
    private final FluidLevelVisualRuntime fluidLevelVisualRuntime = new FluidLevelVisualRuntime();
    private final SpoutFluidRuntime spoutFluidRuntime = new SpoutFluidRuntime();
    private final ConveyorTransportRuntime conveyorTransportRuntime = new ConveyorTransportRuntime();
    private final MachineAnimationRuntime machineAnimationRuntime = new MachineAnimationRuntime();
    private final ChunkLoaderRuntime chunkLoaderRuntime;

    public MachineRuntimeSystem(
            ComponentType<ChunkStore, MachineRuntimeComponent> componentType,
            ComponentType<ChunkStore, ShaftSegmentComponent> shaftSegmentComponentType,
            ComponentType<ChunkStore, MachineProcessingComponent> processingComponentType,
            ComponentType<ChunkStore, FluidStorageComponent> fluidStorageComponentType) {
        this(componentType, shaftSegmentComponentType, processingComponentType,
                fluidStorageComponentType, null, null, new ChunkLoaderRuntime());
    }

    public MachineRuntimeSystem(
            ComponentType<ChunkStore, MachineRuntimeComponent> componentType,
            ComponentType<ChunkStore, ShaftSegmentComponent> shaftSegmentComponentType,
            ComponentType<ChunkStore, MachineProcessingComponent> processingComponentType,
            ComponentType<ChunkStore, FluidStorageComponent> fluidStorageComponentType,
            ChunkLoaderRuntime chunkLoaderRuntime) {
        this(componentType, shaftSegmentComponentType, processingComponentType,
                fluidStorageComponentType, null, null, chunkLoaderRuntime);
    }

    public MachineRuntimeSystem(
            ComponentType<ChunkStore, MachineRuntimeComponent> componentType,
            ComponentType<ChunkStore, ShaftSegmentComponent> shaftSegmentComponentType,
            ComponentType<ChunkStore, MachineProcessingComponent> processingComponentType,
            ComponentType<ChunkStore, FluidStorageComponent> fluidStorageComponentType,
            ComponentType<ChunkStore, SteamBurnerComponent> steamBurnerComponentType,
            ComponentType<ChunkStore, SteamPlantComponent> steamPlantComponentType,
            ChunkLoaderRuntime chunkLoaderRuntime) {
        this.componentType = componentType;
        this.shaftSegmentComponentType = shaftSegmentComponentType;
        this.processingComponentType = processingComponentType;
        this.fluidStorageComponentType = fluidStorageComponentType;
        this.steamBurnerComponentType = steamBurnerComponentType;
        this.steamPlantComponentType = steamPlantComponentType;
        this.chunkLoaderRuntime = chunkLoaderRuntime == null
                ? new ChunkLoaderRuntime() : chunkLoaderRuntime;
        this.blockStateInfoType = BlockModule.BlockStateInfo.getComponentType();
        this.query = Query.and(componentType, blockStateInfoType);
    }

    @Override
    public Query<ChunkStore> getQuery() {
        return query;
    }

    @Override
    public boolean isParallel(int chunkCount, int entityCount) {
        return false;
    }

    @Override
    public void tick(float deltaSeconds, int index,
                     @Nonnull ArchetypeChunk<ChunkStore> chunk,
                     @Nonnull Store<ChunkStore> store,
                     @Nonnull CommandBuffer<ChunkStore> commandBuffer) {
        MachineRuntimeComponent machine = chunk.getComponent(index, componentType);
        MachineProcessingComponent processing = chunk.getComponent(index, processingComponentType);
        ItemContainerBlock itemContainerBlock = chunk.getComponent(index, itemContainerComponentType);
        FluidStorageComponent fluidStorage = chunk.getComponent(index, fluidStorageComponentType);
        SteamBurnerComponent steamBurner = steamBurnerComponentType == null
                ? null : chunk.getComponent(index, steamBurnerComponentType);
        SteamPlantComponent steamPlant = steamPlantComponentType == null
                ? null : chunk.getComponent(index, steamPlantComponentType);
        if (machine == null) {
            return;
        }

        BlockModule.BlockStateInfo blockStateInfo = chunk.getComponent(index, blockStateInfoType);
        Vector3i worldPosition = new Vector3i();
        boolean hasWorldPosition = blockStateInfo != null
                && blockStateInfo.fillWorldPos(store, worldPosition);

        if (hasWorldPosition) {
            if ("chunk_loader".equals(machine.getMachineId())) {
                chunkLoaderRuntime.update(
                        store.getExternalData(),
                        worldPosition.x, worldPosition.y, worldPosition.z,
                        machine.isEnabled());
            }
            SectionReader reader = new SectionReader(store.getExternalData());
            if ("steam_engine".equals(machine.getMachineId())
                    && !hasAdjacentSteamBoiler(reader, worldPosition)) {
                machine.applySteamEngineOutput(KineticNetwork.KineticState.stopped());
            }
            if ("waterwheel".equals(machine.getMachineId())
                    && machine.shouldSampleEnvironmentalInput(deltaSeconds)) {
                machine.setEnvironmentalInput(WaterFlowSampler.sample(
                        reader, worldPosition.x, worldPosition.y, worldPosition.z));
            }

            machine.advance(deltaSeconds);
            KineticNetworkRuntime.BlockPosition machinePosition =
                    new KineticNetworkRuntime.BlockPosition(
                            worldPosition.x, worldPosition.y, worldPosition.z);
            kineticNetworkRuntime.refreshIfDue(
                    store.getExternalData(),
                    reader,
                    machinePosition,
                    componentType,
                    shaftSegmentComponentType);
            fluidNetworkRuntime.refreshIfDue(
                    store.getExternalData(),
                    reader,
                    new FluidNetworkRuntime.BlockPosition(
                            worldPosition.x, worldPosition.y, worldPosition.z),
                    fluidStorageComponentType,
                    componentType,
                    deltaSeconds);
            if ("steam_boiler".equals(machine.getMachineId())
                    && steamBurner != null && steamPlant != null && fluidStorage != null
                    && itemContainerBlock != null) {
                advanceSteamBoiler(machine, steamBurner, steamPlant, fluidStorage,
                        itemContainerBlock, reader, worldPosition);
            }
            if ("spout".equals(machine.getMachineId())
                    && fluidStorage != null
                    && machine.shouldTransferPoweredLogistics(deltaSeconds)) {
                spoutFluidRuntime.advance(
                        store,
                        reader,
                        worldPosition.x, worldPosition.y, worldPosition.z,
                        fluidStorage);
            }
            fluidLevelVisualRuntime.update(
                    store.getExternalData(), machinePosition, machine.getMachineId(), fluidStorage);
            machineAnimationRuntime.update(store.getExternalData(), machinePosition, machine);
            if (("conveyor_belt".equals(machine.getMachineId())
                    || "robot_arm".equals(machine.getMachineId())
                    || "deployer_arm".equals(machine.getMachineId()))
                    && itemContainerBlock != null
                    && machine.shouldTransferPoweredLogistics(deltaSeconds)) {
                conveyorTransportRuntime.advance(
                        reader,
                        worldPosition.x, worldPosition.y, worldPosition.z,
                        itemContainerBlock,
                        itemContainerComponentType);
            }
            if (("funnel".equals(machine.getMachineId())
                    || "tunnel".equals(machine.getMachineId()))
                    && itemContainerBlock != null
                    && machine.shouldTransferPassiveLogistics(deltaSeconds)) {
                conveyorTransportRuntime.advance(
                        reader,
                        worldPosition.x, worldPosition.y, worldPosition.z,
                        itemContainerBlock,
                        itemContainerComponentType);
            }
        } else {
            machine.advance(deltaSeconds);
            machine.applyKineticState(null);
        }

        if (processing != null && itemContainerBlock != null) {
            advanceProcessing(machine, processing, itemContainerBlock, fluidStorage, deltaSeconds);
        }
    }

    private static void advanceProcessing(
            MachineRuntimeComponent machine,
            MachineProcessingComponent processing,
            ItemContainerBlock itemContainerBlock,
            FluidStorageComponent fluidStorage,
            float deltaSeconds) {
        var recipes = MachineRecipeCatalog.forMachine(machine.getMachineId());
        if (recipes.isEmpty()) return;

        ItemContainer inventoryContainer = itemContainerBlock.getItemContainer();
        Map<String, Integer> inventory = ITEM_CONTAINER_ADAPTER.read(inventoryContainer);
        MachineProcessingEngine.MachineState state =
                new MachineProcessingEngine.MachineState(
                        processing.snapshot(machine.getMachineId(), inventory),
                        inventoryContainer.getCapacity(),
                        itemId -> {
                            Item item = Item.getAssetMap().getAsset(itemId);
                            return item == null ? 1 : Math.max(1, item.getMaxStack());
                        });

        MachineProcessingEngine.Recipe selected = null;
        String activeRecipeId = state.activeRecipeId();
        if (activeRecipeId != null) {
            for (MachineProcessingEngine.Recipe recipe : recipes) {
                if (MachineRecipeCatalog.isAvailable(recipe) && recipe.id().equals(activeRecipeId)) {
                    selected = recipe;
                    break;
                }
            }
        } else {
            for (MachineProcessingEngine.Recipe recipe : recipes) {
                if (MachineRecipeCatalog.isAvailable(recipe) && state.hasInputs(recipe)) {
                    selected = recipe;
                    break;
                }
            }
        }
        if (selected == null) return;

        KineticNetwork.KineticState power = machine.isEnabled() && machine.isKineticPowered()
                ? new KineticNetwork.KineticState(
                        machine.getKineticRpm(),
                        machine.getKineticDirection(),
                        machine.getKineticTorqueNm(),
                        true,
                        machine.isOverloaded())
                : KineticNetwork.KineticState.stopped();

        StagedFluidReservoir stagedFluid = fluidStorage == null
                ? null : new StagedFluidReservoir(fluidStorage);
        MachineProcessingEngine.Snapshot before = state.snapshot();
        PROCESSING_ENGINE.tick(state, selected, power, deltaSeconds, stagedFluid);
        MachineProcessingEngine.Snapshot updated = state.snapshot();

        if (!updated.inventory().equals(inventory)
                && !ITEM_CONTAINER_ADAPTER.replaceContents(inventoryContainer, updated.inventory())) {
            return;
        }

        if (stagedFluid != null && stagedFluid.hasPendingConsumption() && !stagedFluid.commit()) {
            if (!ITEM_CONTAINER_ADAPTER.replaceContents(inventoryContainer, before.inventory())) {
                throw new IllegalStateException("Failed to roll back machine inventory after fluid commit failure.");
            }
            return;
        }

        processing.apply(updated);
    }

}
