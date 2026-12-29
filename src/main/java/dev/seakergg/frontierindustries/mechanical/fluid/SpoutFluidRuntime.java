package dev.seakergg.frontierindustries.mechanical.fluid;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.server.core.asset.type.fluid.Fluid;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import com.hypixel.hytale.server.core.universe.world.accessor.SectionReader;
import com.hypixel.hytale.server.core.universe.world.chunk.section.ChunkSection;
import com.hypixel.hytale.server.core.universe.world.chunk.section.FluidSection;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import org.joml.Vector3i;

/** Dispenses one fluid level into the adjacent loaded world cell on each powered cycle. */
public final class SpoutFluidRuntime {
    private static final double DISPENSE_VOLUME = 1.0;

    public boolean advance(
            Store<ChunkStore> worldStore,
            SectionReader reader,
            int x,
            int y,
            int z,
            FluidStorageComponent storage) {
        if (worldStore == null || reader == null || storage == null
                || !storage.isEnabled() || !storage.isValid()
                || storage.getFluidId().endsWith("_Essence")
                || storage.getVolume() + 1.0e-9 < DISPENSE_VOLUME) {
            return false;
        }

        WorldFluidSourceCatalog.Source source = WorldFluidSourceCatalog
                .findByStorageFluidId(storage.getFluidId()).orElse(null);
        if (source == null) {
            return false;
        }
        int fluidAssetId = Fluid.getAssetMap().getIndexOrDefault(
                source.worldFluidId(), Fluid.UNKNOWN_ID);
        if (fluidAssetId == Fluid.UNKNOWN_ID || fluidAssetId == Fluid.EMPTY_ID) {
            return false;
        }
        Fluid fluid = Fluid.getAssetMap().getAsset(fluidAssetId);
        if (fluid == null || fluid.isUnknown() || fluid.getMaxFluidLevel() <= 0) {
            return false;
        }

        int rotationIndex = reader.getRotationIndex(x, y, z);
        RotationTuple rotation = rotationIndex >= 0 && rotationIndex < RotationTuple.VALUES.length
                ? RotationTuple.get(rotationIndex) : RotationTuple.NONE;
        Vector3i output = new Vector3i(1, 0, 0);
        rotation.applyRotationTo(output);
        int targetX = x + output.x;
        int targetY = y + output.y;
        int targetZ = z + output.z;

        if (!reader.hasStorageInMemory(targetX, targetY, targetZ)) {
            return false;
        }

        int currentFluidId = reader.getFluidId(targetX, targetY, targetZ);
        int currentLevel = Byte.toUnsignedInt(reader.getFluidLevel(targetX, targetY, targetZ));
        boolean targetEmpty = currentFluidId == Fluid.EMPTY_ID;
        SpoutFluidTransfer.Plan plan = SpoutFluidTransfer.plan(
                storage.getFluidId(),
                storage.getVolume(),
                targetEmpty,
                currentFluidId == fluidAssetId,
                currentLevel,
                fluid.getMaxFluidLevel());
        if (plan == null) {
            return false;
        }

        Ref<ChunkStore> sectionRef = reader.sectionAt(targetX, targetY, targetZ);
        if (sectionRef == null) {
            return false;
        }
        FluidSection fluidSection = worldStore.getComponent(
                sectionRef, FluidSection.getComponentType());
        ChunkSection chunkSection = worldStore.getComponent(
                sectionRef, ChunkSection.getComponentType());
        if (fluidSection == null || !fluidSection.isLoaded() || chunkSection == null) {
            return false;
        }

        int localX = Math.floorMod(targetX, ChunkUtil.SIZE);
        int localY = Math.floorMod(targetY, ChunkUtil.SIZE);
        int localZ = Math.floorMod(targetZ, ChunkUtil.SIZE);
        int fluidIndex = ChunkUtil.indexBlock(localX, localY, localZ);
        if (fluidSection.getFluidId(fluidIndex) != currentFluidId
                || Byte.toUnsignedInt(fluidSection.getFluidLevel(fluidIndex)) != currentLevel) {
            return false;
        }

        double drained = storage.drain(DISPENSE_VOLUME);
        if (Math.abs(drained - DISPENSE_VOLUME) > 1.0e-9) {
            if (drained > 0.0) {
                storage.fill(plan.fluidId(), drained);
            }
            return false;
        }

        if (!fluidSection.setFluid(
                fluidIndex, fluidAssetId, (byte) plan.resultingLevel())) {
            storage.fill(plan.fluidId(), drained);
            return false;
        }
        chunkSection.markNeedsSaving();
        return true;
    }
}
