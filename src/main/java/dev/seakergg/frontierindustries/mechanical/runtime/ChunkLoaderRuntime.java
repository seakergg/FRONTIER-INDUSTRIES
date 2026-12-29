package dev.seakergg.frontierindustries.mechanical.runtime;

import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.server.core.universe.world.chunk.WorldChunk;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Holds only the containing Hytale chunk column for each active Chunk Loader.
 * It never requests or generates a chunk; the loader must already be in memory.
 */
public final class ChunkLoaderRuntime {
    private final Map<ChunkStore, ChunkLoaderLeaseRegistry> worlds = new WeakHashMap<>();

    public void update(
            ChunkStore worldStore,
            int blockX,
            int blockY,
            int blockZ,
            boolean enabled) {
        if (worldStore == null || worldStore.isDisposed()) {
            return;
        }

        ChunkLoaderLeaseRegistry.BlockPosition position =
                new ChunkLoaderLeaseRegistry.BlockPosition(blockX, blockY, blockZ);
        synchronized (worlds) {
            ChunkLoaderLeaseRegistry leases = worlds.get(worldStore);
            if (!enabled) {
                if (leases != null) {
                    releaseLocked(worldStore, leases, position);
                    if (leases.size() == 0) {
                        worlds.remove(worldStore);
                    }
                }
                return;
            }
            if (leases == null) {
                leases = new ChunkLoaderLeaseRegistry();
                worlds.put(worldStore, leases);
            }

            long chunkIndex = ChunkUtil.indexChunkFromBlock(blockX, blockZ);
            if (!leases.acquire(position, chunkIndex)) {
                return;
            }

            WorldChunk chunk = worldStore.getChunkComponent(
                    chunkIndex, WorldChunk.getComponentType());
            if (chunk == null) {
                leases.release(position);
                if (leases.size() == 0) {
                    worlds.remove(worldStore);
                }
                return;
            }
            chunk.addKeepLoaded();
        }
    }

    public void release(ChunkStore worldStore, int blockX, int blockY, int blockZ) {
        if (worldStore == null || worldStore.isDisposed()) {
            return;
        }
        ChunkLoaderLeaseRegistry.BlockPosition position =
                new ChunkLoaderLeaseRegistry.BlockPosition(blockX, blockY, blockZ);
        synchronized (worlds) {
            ChunkLoaderLeaseRegistry leases = worlds.get(worldStore);
            if (leases != null) {
                releaseLocked(worldStore, leases, position);
                if (leases.size() == 0) {
                    worlds.remove(worldStore);
                }
            }
        }
    }

    public void releaseAll() {
        synchronized (worlds) {
            for (Map.Entry<ChunkStore, ChunkLoaderLeaseRegistry> worldEntry : worlds.entrySet()) {
                ChunkStore worldStore = worldEntry.getKey();
                if (worldStore == null || worldStore.isDisposed()) {
                    continue;
                }
                for (long chunkIndex : worldEntry.getValue().drain().values()) {
                    WorldChunk chunk = worldStore.getChunkComponent(
                            chunkIndex, WorldChunk.getComponentType());
                    if (chunk != null) {
                        chunk.removeKeepLoaded();
                    }
                }
            }
            worlds.clear();
        }
    }

    private static void releaseLocked(
            ChunkStore worldStore,
            ChunkLoaderLeaseRegistry leases,
            ChunkLoaderLeaseRegistry.BlockPosition position) {
        var chunkIndex = leases.release(position);
        if (chunkIndex.isEmpty()) {
            return;
        }
        WorldChunk chunk = worldStore.getChunkComponent(
                chunkIndex.getAsLong(), WorldChunk.getComponentType());
        if (chunk != null) {
            chunk.removeKeepLoaded();
        }
    }
}
