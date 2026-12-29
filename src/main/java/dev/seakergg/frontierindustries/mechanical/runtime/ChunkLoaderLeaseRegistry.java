package dev.seakergg.frontierindustries.mechanical.runtime;

import java.util.HashMap;
import java.util.Map;
import java.util.OptionalLong;

/** Tracks one keep-loaded lease per placed Chunk Loader block. */
public final class ChunkLoaderLeaseRegistry {
    private final Map<BlockPosition, Long> leases = new HashMap<>();

    public synchronized boolean acquire(BlockPosition position, long chunkIndex) {
        if (position == null) {
            throw new IllegalArgumentException("Chunk Loader position cannot be null.");
        }
        Long existing = leases.get(position);
        if (existing != null) {
            if (existing.longValue() != chunkIndex) {
                throw new IllegalStateException("A Chunk Loader cannot move between columns while leased.");
            }
            return false;
        }
        leases.put(position, chunkIndex);
        return true;
    }

    public synchronized OptionalLong release(BlockPosition position) {
        if (position == null) {
            return OptionalLong.empty();
        }
        Long chunkIndex = leases.remove(position);
        return chunkIndex == null ? OptionalLong.empty() : OptionalLong.of(chunkIndex);
    }

    public synchronized Map<BlockPosition, Long> drain() {
        Map<BlockPosition, Long> snapshot = Map.copyOf(leases);
        leases.clear();
        return snapshot;
    }

    public synchronized int size() {
        return leases.size();
    }

    public record BlockPosition(int x, int y, int z) {
    }
}
