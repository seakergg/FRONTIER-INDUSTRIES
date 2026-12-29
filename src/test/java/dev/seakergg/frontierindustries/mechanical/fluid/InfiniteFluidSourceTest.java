package dev.seakergg.frontierindustries.mechanical.fluid;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InfiniteFluidSourceTest {
    private static final int WATER_SOURCE_ID = 17;
    private static final int LAVA_SOURCE_ID = 18;

    @Test
    void acceptsCompleteTwoByTwoWaterSource() {
        assertTrue(InfiniteFluidSource.isComplete2x2(
                WATER_SOURCE_ID, 1,
                new InfiniteFluidSource.Cell(WATER_SOURCE_ID, 1),
                new InfiniteFluidSource.Cell(WATER_SOURCE_ID, 1),
                new InfiniteFluidSource.Cell(WATER_SOURCE_ID, 1),
                new InfiniteFluidSource.Cell(WATER_SOURCE_ID, 1)));
    }

    @Test
    void acceptsCompleteTwoByTwoLavaSource() {
        assertTrue(InfiniteFluidSource.isComplete2x2(
                LAVA_SOURCE_ID, 1,
                new InfiniteFluidSource.Cell(LAVA_SOURCE_ID, 1),
                new InfiniteFluidSource.Cell(LAVA_SOURCE_ID, 1),
                new InfiniteFluidSource.Cell(LAVA_SOURCE_ID, 1),
                new InfiniteFluidSource.Cell(LAVA_SOURCE_ID, 1)));
    }

    @Test
    void rejectsThreeSourcesAndOneEmptyCell() {
        assertFalse(InfiniteFluidSource.isComplete2x2(
                WATER_SOURCE_ID, 1,
                new InfiniteFluidSource.Cell(WATER_SOURCE_ID, 1),
                new InfiniteFluidSource.Cell(WATER_SOURCE_ID, 1),
                new InfiniteFluidSource.Cell(WATER_SOURCE_ID, 1),
                new InfiniteFluidSource.Cell(0, 0)));
    }

    @Test
    void rejectsMixedFluidsAndFlowingLevels() {
        assertFalse(InfiniteFluidSource.isComplete2x2(
                WATER_SOURCE_ID, 1,
                new InfiniteFluidSource.Cell(WATER_SOURCE_ID, 1),
                new InfiniteFluidSource.Cell(WATER_SOURCE_ID, 1),
                new InfiniteFluidSource.Cell(WATER_SOURCE_ID, 1),
                new InfiniteFluidSource.Cell(LAVA_SOURCE_ID, 1)));
        assertFalse(InfiniteFluidSource.isComplete2x2(
                WATER_SOURCE_ID, 1,
                new InfiniteFluidSource.Cell(WATER_SOURCE_ID, 1),
                new InfiniteFluidSource.Cell(WATER_SOURCE_ID, 1),
                new InfiniteFluidSource.Cell(WATER_SOURCE_ID, 0),
                new InfiniteFluidSource.Cell(WATER_SOURCE_ID, 1)));
    }

    @Test
    void rejectsInvalidInputsAndMissingCells() {
        assertFalse(InfiniteFluidSource.isComplete2x2(
                -1, 1,
                new InfiniteFluidSource.Cell(WATER_SOURCE_ID, 1),
                new InfiniteFluidSource.Cell(WATER_SOURCE_ID, 1),
                new InfiniteFluidSource.Cell(WATER_SOURCE_ID, 1),
                new InfiniteFluidSource.Cell(WATER_SOURCE_ID, 1)));
        assertFalse(InfiniteFluidSource.isComplete2x2(
                WATER_SOURCE_ID, 1,
                new InfiniteFluidSource.Cell(WATER_SOURCE_ID, 1),
                new InfiniteFluidSource.Cell(WATER_SOURCE_ID, 1),
                null,
                new InfiniteFluidSource.Cell(WATER_SOURCE_ID, 1)));
    }
}
