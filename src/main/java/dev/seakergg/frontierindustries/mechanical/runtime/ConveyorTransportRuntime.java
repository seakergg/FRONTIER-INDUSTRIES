package dev.seakergg.frontierindustries.mechanical.runtime;

import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.modules.block.components.ItemContainerBlock;
import com.hypixel.hytale.server.core.universe.world.accessor.SectionReader;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import org.joml.Vector3i;

/**
 * Moves native item stacks along an oriented conveyor, funnel, or tunnel.
 * Only the two immediately adjacent block containers are inspected; chunks are never loaded.
 */
public final class ConveyorTransportRuntime {
    private static final int MAX_ITEMS_PER_CYCLE = 16;

    public boolean advance(
            SectionReader reader,
            int x,
            int y,
            int z,
            ItemContainerBlock beltBlock,
            ComponentType<ChunkStore, ItemContainerBlock> itemContainerComponentType) {
        return advanceWithLimit(reader, x, y, z, beltBlock, itemContainerComponentType,
                MAX_ITEMS_PER_CYCLE);
    }

    /** Executes exactly one pick/place item transfer for a robot-arm cycle. */
    public boolean advanceRobotArm(
            SectionReader reader,
            int x,
            int y,
            int z,
            ItemContainerBlock armBlock,
            ComponentType<ChunkStore, ItemContainerBlock> itemContainerComponentType) {
        return advanceWithLimit(reader, x, y, z, armBlock, itemContainerComponentType, 1);
    }

    private boolean advanceWithLimit(
            SectionReader reader,
            int x,
            int y,
            int z,
            ItemContainerBlock beltBlock,
            ComponentType<ChunkStore, ItemContainerBlock> itemContainerComponentType,
            int itemLimit) {
        if (reader == null || beltBlock == null || itemContainerComponentType == null
                || itemLimit <= 0) return false;

        ItemContainer belt = beltBlock.getItemContainer();
        if (belt == null || belt.getCapacity() <= 0) return false;

        int rotationIndex = reader.getRotationIndex(x, y, z);
        RotationTuple rotation = rotationIndex >= 0 && rotationIndex < RotationTuple.VALUES.length
                ? RotationTuple.get(rotationIndex) : RotationTuple.NONE;
        Vector3i forward = new Vector3i(1, 0, 0);
        rotation.applyRotationTo(forward);

        Position inputPosition = new Position(
                x - forward.x, y - forward.y, z - forward.z);
        Position outputPosition = new Position(
                x + forward.x, y + forward.y, z + forward.z);

        if (belt.isEmpty()) {
            return transferBatch(reader, inputPosition, itemContainerComponentType, belt, true, itemLimit) > 0;
        }
        return transferBatch(reader, outputPosition, itemContainerComponentType, belt, false, itemLimit) > 0;
    }

    /**
     * Moves a bounded batch of single items. Each native move remains an independent
     * inventory transaction, so a full destination cannot delete or duplicate a stack.
     */
    private static int transferBatch(
            SectionReader reader,
            Position adjacentPosition,
            ComponentType<ChunkStore, ItemContainerBlock> componentType,
            ItemContainer belt,
            boolean pullIntoBelt,
            int itemLimit) {
        if (!reader.hasStorageInMemory(
                adjacentPosition.x(), adjacentPosition.y(), adjacentPosition.z())) {
            return 0;
        }

        Holder<ChunkStore> holder = reader.getBlockComponentHolder(
                adjacentPosition.x(), adjacentPosition.y(), adjacentPosition.z());
        if (holder == null) return 0;

        ItemContainerBlock adjacentBlock = holder.getComponent(componentType);
        if (adjacentBlock == null) return 0;
        ItemContainer adjacent = adjacentBlock.getItemContainer();
        if (adjacent == null) return 0;

        ItemContainer source = pullIntoBelt ? adjacent : belt;
        ItemContainer destination = pullIntoBelt ? belt : adjacent;
        int moved = 0;
        for (short slot = 0; slot < source.getCapacity() && moved < itemLimit; slot++) {
            while (moved < MAX_ITEMS_PER_CYCLE && source.getItemStack(slot) != null) {
                if (!source.moveItemStackFromSlot(slot, 1, destination, true, false).succeeded()) {
                    break;
                }
                moved++;
            }
        }
        return moved;
    }

    private record Position(int x, int y, int z) {
    }
}
