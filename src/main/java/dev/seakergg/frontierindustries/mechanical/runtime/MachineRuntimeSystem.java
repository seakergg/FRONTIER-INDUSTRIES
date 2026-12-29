package dev.seakergg.frontierindustries.mechanical.runtime;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.modules.block.BlockModule;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.accessor.SectionReader;
import org.joml.Vector3i;

import javax.annotation.Nonnull;

/** Advances persistent machine components attached to placed block entities. */
public final class MachineRuntimeSystem extends EntityTickingSystem<ChunkStore> {
    private final ComponentType<ChunkStore, MachineRuntimeComponent> componentType;
    private final ComponentType<ChunkStore, ShaftSegmentComponent> shaftSegmentComponentType;
    private final ComponentType<ChunkStore, BlockModule.BlockStateInfo> blockStateInfoType;
    private final Query<ChunkStore> query;
    private final KineticNetworkRuntime kineticNetworkRuntime = new KineticNetworkRuntime();

    public MachineRuntimeSystem(
            ComponentType<ChunkStore, MachineRuntimeComponent> componentType,
            ComponentType<ChunkStore, ShaftSegmentComponent> shaftSegmentComponentType) {
        this.componentType = componentType;
        this.shaftSegmentComponentType = shaftSegmentComponentType;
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
        if (machine == null) {
            return;
        }

        BlockModule.BlockStateInfo blockStateInfo = chunk.getComponent(index, blockStateInfoType);
        Vector3i worldPosition = new Vector3i();
        boolean hasWorldPosition = blockStateInfo != null
                && blockStateInfo.fillWorldPos(store, worldPosition);

        if (hasWorldPosition) {
            SectionReader reader = new SectionReader(store.getExternalData());
            if ("waterwheel".equals(machine.getMachineId())
                    && machine.shouldSampleEnvironmentalInput(deltaSeconds)) {
                machine.setEnvironmentalInput(WaterFlowSampler.sample(
                        reader, worldPosition.x, worldPosition.y, worldPosition.z));
            }

            machine.advance(deltaSeconds);
            kineticNetworkRuntime.refreshIfDue(
                    store.getExternalData(),
                    reader,
                    new KineticNetworkRuntime.BlockPosition(
                            worldPosition.x, worldPosition.y, worldPosition.z),
                    componentType,
                    shaftSegmentComponentType);
        } else {
            machine.advance(deltaSeconds);
            machine.applyKineticState(null);
        }
    }
}
