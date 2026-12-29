package dev.seakergg.frontierindustries.mechanical.runtime;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.ecs.BreakBlockEvent;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;

/** Releases a column lease when a player breaks its Chunk Loader block. */
public final class ChunkLoaderBreakSystem extends EntityEventSystem<EntityStore, BreakBlockEvent> {
    private static final String CHUNK_LOADER_BLOCK_ID = "Machine_Chunk_Loader";

    private final ChunkLoaderRuntime runtime;

    public ChunkLoaderBreakSystem(ChunkLoaderRuntime runtime) {
        super(BreakBlockEvent.class);
        this.runtime = runtime;
    }

    @Override
    public void handle(
            int index,
            @Nonnull ArchetypeChunk<EntityStore> chunk,
            @Nonnull Store<EntityStore> store,
            @Nonnull CommandBuffer<EntityStore> commandBuffer,
            @Nonnull BreakBlockEvent event) {
        if (!event.getChunkGrid().isMainChunkGrid()
                || event.getBlockType() == null
                || !CHUNK_LOADER_BLOCK_ID.equals(event.getBlockType().getId())) {
            return;
        }

        var target = event.getTargetBlock();
        if (target == null) {
            return;
        }
        ChunkStore worldStore = event.getChunkGrid().getStore().getExternalData();
        if (worldStore != null) {
            runtime.release(worldStore, target.x, target.y, target.z);
        }
    }

    @Override
    public Query<EntityStore> getQuery() {
        return Player.getComponentType();
    }
}
