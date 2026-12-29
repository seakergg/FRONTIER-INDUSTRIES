package dev.seakergg.frontierindustries.mechanical.runtime;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.modules.block.BlockModule;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;

import javax.annotation.Nonnull;

/** Advances persistent machine components attached to placed block entities. */
public final class MachineRuntimeSystem extends EntityTickingSystem<ChunkStore> {
    private final ComponentType<ChunkStore, MachineRuntimeComponent> componentType;
    private final Query<ChunkStore> query;

    public MachineRuntimeSystem(ComponentType<ChunkStore, MachineRuntimeComponent> componentType) {
        this.componentType = componentType;
        this.query = Query.and(componentType, BlockModule.BlockStateInfo.getComponentType());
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
        if (machine != null) {
            machine.advance(deltaSeconds);
        }
    }
}
