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
    public boolean advance(
            SectionReader reader,
            int x,
            int y,
            int z,
            ItemContainerBlock beltBlock,
            ComponentType<ChunkStore, ItemContainerBlock> itemContainerComponentType) {
        if (reader == null || beltBlock == null || itemContainerComponentType == null) return false;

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
            return transferOne(reader, inputPosition, itemContainerComponentType, belt, true);
        }
        return transferOne(reader, outputPosition, itemContainerComponentType, belt, false);
    }

    private static boolean transferOne(
            SectionReader reader,
            Position adjacentPosition,
            ComponentType<ChunkStore, ItemContainerBlock> componentType,
            ItemContainer belt,
            boolean pullIntoBelt) {
        if (!reader.hasStorageInMemory(
                adjacentPosition.x(), adjacentPosition.y(), adjacentPosition.z())) {
            return false;
        }

        Holder<ChunkStore> holder = reader.getBlockComponentHolder(
                adjacentPosition.x(), adjacentPosition.y(), adjacentPosition.z());
        if (holder == null) return false;

        ItemContainerBlock adjacentBlock = holder.getComponent(componentType);
        if (adjacentBlock == null) return false;
        ItemContainer adjacent = adjacentBlock.getItemContainer();
        if (adjacent == null) return false;

        ItemContainer source = pullIntoBelt ? adjacent : belt;
        ItemContainer destination = pullIntoBelt ? belt : adjacent;
        for (short slot = 0; slot < source.getCapacity(); slot++) {
            if (source.getItemStack(slot) == null) continue;
            if (source.moveItemStackFromSlot(slot, 1, destination, true, false).succeeded()) {
                return true;
            }
        }
        return false;
    }

    private record Position(int x, int y, int z) {
    }
}
