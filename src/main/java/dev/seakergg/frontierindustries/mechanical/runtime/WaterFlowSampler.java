package dev.seakergg.frontierindustries.mechanical.runtime;

import com.hypixel.hytale.server.core.asset.type.fluid.Fluid;
import com.hypixel.hytale.server.core.universe.world.accessor.SectionReader;

/** Reads nearby loaded water cells without forcing chunk loads. */
public final class WaterFlowSampler {
    private static final String WATER_ASSET_ID = "Fluid_Water";

    private WaterFlowSampler() {
    }

    public static double sample(SectionReader reader, int worldX, int worldY, int worldZ) {
        if (reader == null) {
            return 0.0;
        }

        int waterFluidId = Fluid.getAssetMap().getIndexOrDefault(WATER_ASSET_ID, Fluid.UNKNOWN_ID);
        if (waterFluidId == Fluid.UNKNOWN_ID || waterFluidId == Fluid.EMPTY_ID) {
            return 0.0;
        }

        Fluid water = Fluid.getAssetMap().getAsset(waterFluidId);
        if (water == null || water.isUnknown() || water.getMaxFluidLevel() <= 0) {
            return 0.0;
        }

        WaterFlowEstimator.FluidReading west = read(reader, worldX - 1, worldY, worldZ, waterFluidId);
        WaterFlowEstimator.FluidReading east = read(reader, worldX + 1, worldY, worldZ, waterFluidId);
        WaterFlowEstimator.FluidReading north = read(reader, worldX, worldY, worldZ - 1, waterFluidId);
        WaterFlowEstimator.FluidReading south = read(reader, worldX, worldY, worldZ + 1, waterFluidId);

        return WaterFlowEstimator.estimate(
                waterFluidId,
                water.getMaxFluidLevel(),
                west,
                east,
                north,
                south);
    }

    private static WaterFlowEstimator.FluidReading read(
            SectionReader reader, int x, int y, int z, int waterFluidId) {
        if (!reader.hasStorageInMemory(x, y, z)) {
            return WaterFlowEstimator.FluidReading.unloaded();
        }

        int fluidId = reader.getFluidId(x, y, z);
        if (fluidId != waterFluidId) {
            return new WaterFlowEstimator.FluidReading(true, fluidId, 0);
        }

        return new WaterFlowEstimator.FluidReading(
                true,
                fluidId,
                Byte.toUnsignedInt(reader.getFluidLevel(x, y, z)));
    }
}
