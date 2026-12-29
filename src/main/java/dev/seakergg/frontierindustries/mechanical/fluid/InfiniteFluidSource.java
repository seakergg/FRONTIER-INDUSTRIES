package dev.seakergg.frontierindustries.mechanical.fluid;

import com.hypixel.hytale.server.core.universe.world.accessor.SectionReader;

/** Detects a complete same-fluid 2x2 source pool without loading new chunks. */
public final class InfiniteFluidSource {
    private InfiniteFluidSource() {
    }

    public static boolean isInfiniteSource(
            SectionReader reader,
            int x,
            int y,
            int z,
            int expectedFluidId,
            int maxFluidLevel) {
        if (reader == null || expectedFluidId < 0 || maxFluidLevel <= 0) {
            return false;
        }

        // The target may be any of the four cells in the square.
        for (int originOffsetX = -1; originOffsetX <= 0; originOffsetX++) {
            for (int originOffsetZ = -1; originOffsetZ <= 0; originOffsetZ++) {
                int originX = x + originOffsetX;
                int originZ = z + originOffsetZ;
                Cell northWest = read(reader, originX, y, originZ);
                Cell northEast = read(reader, originX + 1, y, originZ);
                Cell southWest = read(reader, originX, y, originZ + 1);
                Cell southEast = read(reader, originX + 1, y, originZ + 1);
                if (isComplete2x2(expectedFluidId, maxFluidLevel,
                        northWest, northEast, southWest, southEast)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isComplete2x2(
            int expectedFluidId,
            int maxFluidLevel,
            Cell northWest,
            Cell northEast,
            Cell southWest,
            Cell southEast) {
        if (expectedFluidId < 0 || maxFluidLevel <= 0
                || northWest == null || northEast == null
                || southWest == null || southEast == null) {
            return false;
        }
        return northWest.isFullSource(expectedFluidId, maxFluidLevel)
                && northEast.isFullSource(expectedFluidId, maxFluidLevel)
                && southWest.isFullSource(expectedFluidId, maxFluidLevel)
                && southEast.isFullSource(expectedFluidId, maxFluidLevel);
    }

    private static Cell read(SectionReader reader, int x, int y, int z) {
        if (!reader.hasStorageInMemory(x, y, z)) {
            return null;
        }
        return new Cell(reader.getFluidId(x, y, z),
                Byte.toUnsignedInt(reader.getFluidLevel(x, y, z)));
    }

    public record Cell(int fluidId, int level) {
        private boolean isFullSource(int expectedFluidId, int maxFluidLevel) {
            return fluidId == expectedFluidId && level == maxFluidLevel;
        }
    }
}
