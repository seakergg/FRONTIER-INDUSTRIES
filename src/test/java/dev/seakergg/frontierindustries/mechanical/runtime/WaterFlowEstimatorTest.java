package dev.seakergg.frontierindustries.mechanical.runtime;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WaterFlowEstimatorTest {
    private static final int WATER = 7;
    private static final int MAX_LEVEL = 8;

    @Test
    void equalLevelStandingWaterProducesNoPower() {
        assertEquals(0.0, estimate(
                water(8), water(8), water(8), water(8)), 0.0001);
    }

    @Test
    void opposingWaterLevelGradientProducesNormalizedPower() {
        assertEquals(0.5, estimate(
                water(8), water(4), water(8), water(8)), 0.0001);
    }

    @Test
    void unrelatedFluidDoesNotCountAsWater() {
        assertEquals(0.0, estimate(
                new WaterFlowEstimator.FluidReading(true, 9, 8),
                water(2), water(8), water(8)), 0.0001);
    }

    @Test
    void unloadedNeighbourDoesNotCreateArtificialFlow() {
        assertEquals(0.0, estimate(
                WaterFlowEstimator.FluidReading.unloaded(),
                water(8), water(8), water(8)), 0.0001);
    }

    @Test
    void estimateIsClampedToRatedMaximum() {
        assertEquals(1.0, estimate(
                water(255), water(1), water(8), water(8)), 0.0001);
    }

    private static double estimate(
            WaterFlowEstimator.FluidReading west,
            WaterFlowEstimator.FluidReading east,
            WaterFlowEstimator.FluidReading north,
            WaterFlowEstimator.FluidReading south) {
        return WaterFlowEstimator.estimate(WATER, MAX_LEVEL, west, east, north, south);
    }

    private static WaterFlowEstimator.FluidReading water(int level) {
        return new WaterFlowEstimator.FluidReading(true, WATER, level);
    }
}
