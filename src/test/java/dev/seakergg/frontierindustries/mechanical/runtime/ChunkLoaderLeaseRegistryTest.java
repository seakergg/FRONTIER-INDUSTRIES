package dev.seakergg.frontierindustries.mechanical.runtime;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChunkLoaderLeaseRegistryTest {
    @Test
    void acquiresOnlyOneLeaseForTheSameBlock() {
        var registry = new ChunkLoaderLeaseRegistry();
        var position = new ChunkLoaderLeaseRegistry.BlockPosition(4, 70, -9);

        assertTrue(registry.acquire(position, 12L));
        assertFalse(registry.acquire(position, 12L));
        assertEquals(1, registry.size());
    }

    @Test
    void tracksMultipleLoadersInOneColumnIndependently() {
        var registry = new ChunkLoaderLeaseRegistry();
        var first = new ChunkLoaderLeaseRegistry.BlockPosition(1, 50, 1);
        var second = new ChunkLoaderLeaseRegistry.BlockPosition(2, 80, 2);

        assertTrue(registry.acquire(first, 7L));
        assertTrue(registry.acquire(second, 7L));
        assertEquals(7L, registry.release(first).orElseThrow());
        assertEquals(1, registry.size());
        assertEquals(7L, registry.release(second).orElseThrow());
        assertEquals(0, registry.size());
    }

    @Test
    void releaseOfUnknownPositionDoesNotCreateOrChangeLeases() {
        var registry = new ChunkLoaderLeaseRegistry();

        assertTrue(registry.release(new ChunkLoaderLeaseRegistry.BlockPosition(0, 0, 0)).isEmpty());
        assertEquals(0, registry.size());
    }

    @Test
    void drainReturnsEveryLeaseAndClearsTheRegistry() {
        var registry = new ChunkLoaderLeaseRegistry();
        registry.acquire(new ChunkLoaderLeaseRegistry.BlockPosition(0, 20, 0), 3L);
        registry.acquire(new ChunkLoaderLeaseRegistry.BlockPosition(1, 40, 1), 3L);

        assertEquals(2, registry.drain().size());
        assertEquals(0, registry.size());
    }

    @Test
    void rejectsChangingTheColumnForAnExistingBlockLease() {
        var registry = new ChunkLoaderLeaseRegistry();
        var position = new ChunkLoaderLeaseRegistry.BlockPosition(1, 20, 1);
        registry.acquire(position, 3L);

        assertThrows(IllegalStateException.class, () -> registry.acquire(position, 4L));
    }
}
