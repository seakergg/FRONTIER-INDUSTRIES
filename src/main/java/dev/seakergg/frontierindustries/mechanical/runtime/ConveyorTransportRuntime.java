package dev.seakergg.frontierindustries.mechanical.runtime;

import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import com.hypixel.hytale.server.core.inventory.ItemStack;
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
        return advance(reader, x, y, z, beltBlock, itemContainerComponentType, 1);
    }

    /** Powered transport follows the live kinetic direction as well as block rotation. */
    public boolean advance(
            SectionReader reader,
            int x,
            int y,
            int z,
            ItemContainerBlock beltBlock,
            ComponentType<ChunkStore, ItemContainerBlock> itemContainerComponentType,
            int kineticDirection) {
        return advance(reader, x, y, z, beltBlock, itemContainerComponentType,
                kineticDirection, itemId -> true);
    }

    /** Passive Funnel/Tunnel transport filters only items picked into its buffer. */
    public boolean advance(
            SectionReader reader,
            int x,
            int y,
            int z,
            ItemContainerBlock beltBlock,
            ComponentType<ChunkStore, ItemContainerBlock> itemContainerComponentType,
            int kineticDirection,
            java.util.function.Predicate<String> pickupFilter) {
        return advance(reader, x, y, z, beltBlock, itemContainerComponentType,
                kineticDirection, pickupFilter, true, true);
    }

    /** Passive transfer can independently allow insertion into and extraction from its buffer. */
    public boolean advance(
            SectionReader reader,
            int x,
            int y,
            int z,
            ItemContainerBlock beltBlock,
            ComponentType<ChunkStore, ItemContainerBlock> itemContainerComponentType,
            int kineticDirection,
            java.util.function.Predicate<String> pickupFilter,
            boolean insertionEnabled,
            boolean extractionEnabled) {
        return advance(reader, x, y, z, beltBlock, itemContainerComponentType,
                kineticDirection, pickupFilter, insertionEnabled, extractionEnabled, -1, 1);
    }

    /** Passive logistics can target bounded endpoints on either side of the block. */
    public boolean advance(
            SectionReader reader,
            int x,
            int y,
            int z,
            ItemContainerBlock beltBlock,
            ComponentType<ChunkStore, ItemContainerBlock> itemContainerComponentType,
            int kineticDirection,
            java.util.function.Predicate<String> pickupFilter,
            boolean insertionEnabled,
            boolean extractionEnabled,
            int inputOffset,
            int outputOffset) {
        return advance(reader, x, y, z, beltBlock, itemContainerComponentType,
                kineticDirection, pickupFilter, insertionEnabled, extractionEnabled,
                inputOffset, 0, outputOffset, 0);
    }

    /** Two ordered input and output endpoints provide deterministic passive routing. */
    public boolean advance(
            SectionReader reader,
            int x,
            int y,
            int z,
            ItemContainerBlock beltBlock,
            ComponentType<ChunkStore, ItemContainerBlock> itemContainerComponentType,
            int kineticDirection,
            java.util.function.Predicate<String> pickupFilter,
            boolean insertionEnabled,
            boolean extractionEnabled,
            int inputOffset,
            int secondaryInputOffset,
            int outputOffset,
            int secondaryOutputOffset) {
        return advance(reader, x, y, z, beltBlock, itemContainerComponentType,
                kineticDirection, pickupFilter, insertionEnabled, extractionEnabled,
                inputOffset, secondaryInputOffset, outputOffset, secondaryOutputOffset, false);
    }

    /** Uses persisted round-robin output preference to avoid starving a secondary route. */
    public boolean advance(
            SectionReader reader,
            int x,
            int y,
            int z,
            ItemContainerBlock beltBlock,
            ComponentType<ChunkStore, ItemContainerBlock> itemContainerComponentType,
            int kineticDirection,
            java.util.function.Predicate<String> pickupFilter,
            boolean insertionEnabled,
            boolean extractionEnabled,
            int inputOffset,
            int secondaryInputOffset,
            int outputOffset,
            int secondaryOutputOffset,
            boolean preferSecondaryOutput) {
        if (pickupFilter == null || !isValidRouteOffsets(
                inputOffset, secondaryInputOffset, outputOffset, secondaryOutputOffset)) return false;
        return advanceWithLimit(reader, x, y, z, beltBlock, itemContainerComponentType,
                MAX_ITEMS_PER_CYCLE, kineticDirection, pickupFilter,
                insertionEnabled, extractionEnabled,
                inputOffset, secondaryInputOffset, outputOffset, secondaryOutputOffset,
                preferSecondaryOutput);
    }

    static boolean isValidRouteOffsets(int inputOffset, int outputOffset) {
        return isValidRouteOffsets(inputOffset, 0, outputOffset, 0);
    }

    static boolean isValidRouteOffsets(
            int inputOffset, int secondaryInputOffset,
            int outputOffset, int secondaryOutputOffset) {
        return inputOffset != 0 && outputOffset != 0
                && isValidRouteOffset(inputOffset) && isValidRouteOffset(outputOffset)
                && isValidRouteOffset(secondaryInputOffset) && isValidRouteOffset(secondaryOutputOffset)
                && inputOffset != outputOffset
                && (secondaryInputOffset == 0 || secondaryInputOffset != inputOffset)
                && (secondaryOutputOffset == 0 || secondaryOutputOffset != outputOffset)
                && (secondaryInputOffset == 0 || secondaryInputOffset != outputOffset)
                && (secondaryOutputOffset == 0 || secondaryOutputOffset != inputOffset)
                && (secondaryInputOffset == 0 || secondaryOutputOffset == 0
                    || secondaryInputOffset != secondaryOutputOffset);
    }

    private static boolean isValidRouteOffset(int offset) {
        return offset == 0 || (offset >= -8 && offset <= 8);
    }

    /**
     * Executes one item per powered deployer cycle. Unlike a conveyor, a deployer
     * is a precision machine and must not drain a full buffer in one tick.
     */
    public boolean advanceDeployerArm(
            SectionReader reader,
            int x,
            int y,
            int z,
            ItemContainerBlock deployerBlock,
            ComponentType<ChunkStore, ItemContainerBlock> itemContainerComponentType,
            int kineticDirection) {
        return advanceDeployerArm(reader, x, y, z, deployerBlock,
                itemContainerComponentType, kineticDirection, -1, 1);
    }

    /** Performs one bounded pickup or drop at the configured Deployer endpoints. */
    public boolean advanceDeployerArm(
            SectionReader reader,
            int x,
            int y,
            int z,
            ItemContainerBlock deployerBlock,
            ComponentType<ChunkStore, ItemContainerBlock> itemContainerComponentType,
            int kineticDirection,
            int pickupOffset,
            int dropOffset) {
        return advanceDeployerArm(reader, x, y, z, deployerBlock, itemContainerComponentType,
                kineticDirection, pickupOffset, dropOffset, itemId -> true);
    }

    /** Applies the configured filter to pickup only; buffered output is never filtered. */
    public boolean advanceDeployerArm(
            SectionReader reader,
            int x,
            int y,
            int z,
            ItemContainerBlock deployerBlock,
            ComponentType<ChunkStore, ItemContainerBlock> itemContainerComponentType,
            int kineticDirection,
            int pickupOffset,
            int dropOffset,
            java.util.function.Predicate<String> pickupFilter) {
        if (reader == null || deployerBlock == null || itemContainerComponentType == null
                || pickupFilter == null || (kineticDirection != -1 && kineticDirection != 1)
                || pickupOffset == 0 || dropOffset == 0 || pickupOffset == dropOffset
                || pickupOffset < -8 || pickupOffset > 8
                || dropOffset < -8 || dropOffset > 8) return false;
        ItemContainer buffer = deployerBlock.getItemContainer();
        if (buffer == null || buffer.getCapacity() <= 0) return false;
        Vector3i forward = resolveForward(reader.getRotationIndex(x, y, z), kineticDirection);
        final Vector3i target;
        try {
            target = resolveOffsetPosition(x, y, z, forward,
                    buffer.isEmpty() ? pickupOffset : dropOffset);
        } catch (IllegalArgumentException invalidPosition) {
            return false;
        }
        return transferBatch(reader, new Position(target.x, target.y, target.z),
                itemContainerComponentType, buffer, buffer.isEmpty(), 1,
                buffer.isEmpty() ? pickupFilter : itemId -> true) > 0;
    }

    /** Executes exactly one pick/place item transfer for a robot-arm cycle. */
    public boolean advanceRobotArm(
            SectionReader reader,
            int x,
            int y,
            int z,
            ItemContainerBlock armBlock,
            ComponentType<ChunkStore, ItemContainerBlock> itemContainerComponentType) {
        return advanceRobotArm(reader, x, y, z, armBlock, itemContainerComponentType, 1);
    }

    /** Robot-arm pickup/drop sides reverse when the connected shaft reverses. */
    public boolean advanceRobotArm(
            SectionReader reader,
            int x,
            int y,
            int z,
            ItemContainerBlock armBlock,
            ComponentType<ChunkStore, ItemContainerBlock> itemContainerComponentType,
            int kineticDirection) {
        return advanceRobotArm(reader, x, y, z, armBlock, itemContainerComponentType,
                kineticDirection, -1, 1);
    }

    /**
     * Executes one transfer between explicitly configured positions along the arm's
     * oriented axis. Positions are bounded to eight blocks and never load chunks.
     */
    public boolean advanceRobotArm(
            SectionReader reader,
            int x,
            int y,
            int z,
            ItemContainerBlock armBlock,
            ComponentType<ChunkStore, ItemContainerBlock> itemContainerComponentType,
            int kineticDirection,
            int pickupOffset,
            int dropOffset) {
        return advanceRobotArm(reader, x, y, z, armBlock, itemContainerComponentType,
                kineticDirection, pickupOffset, dropOffset, itemId -> true);
    }

    public boolean advanceRobotArm(
            SectionReader reader,
            int x,
            int y,
            int z,
            ItemContainerBlock armBlock,
            ComponentType<ChunkStore, ItemContainerBlock> itemContainerComponentType,
            int kineticDirection,
            int pickupOffset,
            int dropOffset,
            java.util.function.Predicate<String> pickupFilter) {
        if (reader == null || armBlock == null || itemContainerComponentType == null
                || (kineticDirection != -1 && kineticDirection != 1) || pickupFilter == null
                || pickupOffset == 0 || dropOffset == 0 || pickupOffset == dropOffset
                || pickupOffset < -8 || pickupOffset > 8
                || dropOffset < -8 || dropOffset > 8) {
            return false;
        }
        ItemContainer arm = armBlock.getItemContainer();
        if (arm == null || arm.getCapacity() <= 0) return false;

        Vector3i forward = resolveForward(reader.getRotationIndex(x, y, z), kineticDirection);
        int offset = arm.isEmpty() ? pickupOffset : dropOffset;
        final Vector3i targetOffset;
        try {
            targetOffset = resolveOffsetPosition(x, y, z, forward, offset);
        } catch (IllegalArgumentException invalidTarget) {
            return false;
        }
        Position target = new Position(targetOffset.x, targetOffset.y, targetOffset.z);
        if (arm.isEmpty()) {
            return transferBatch(reader, target, itemContainerComponentType, arm, true, 1,
                    pickupFilter) > 0;
        }
        return transferBatch(reader, target, itemContainerComponentType, arm, false, 1) > 0;
    }

    private boolean advanceWithLimit(
            SectionReader reader,
            int x,
            int y,
            int z,
            ItemContainerBlock beltBlock,
            ComponentType<ChunkStore, ItemContainerBlock> itemContainerComponentType,
            int itemLimit,
            int kineticDirection,
            java.util.function.Predicate<String> pickupFilter) {
        return advanceWithLimit(reader, x, y, z, beltBlock, itemContainerComponentType,
                itemLimit, kineticDirection, pickupFilter, true, true);
    }

    private boolean advanceWithLimit(
            SectionReader reader,
            int x,
            int y,
            int z,
            ItemContainerBlock beltBlock,
            ComponentType<ChunkStore, ItemContainerBlock> itemContainerComponentType,
            int itemLimit,
            int kineticDirection,
            java.util.function.Predicate<String> pickupFilter,
            boolean insertionEnabled,
            boolean extractionEnabled) {
        return advanceWithLimit(reader, x, y, z, beltBlock, itemContainerComponentType,
                itemLimit, kineticDirection, pickupFilter, insertionEnabled, extractionEnabled, -1, 1);
    }

    private boolean advanceWithLimit(
            SectionReader reader,
            int x,
            int y,
            int z,
            ItemContainerBlock beltBlock,
            ComponentType<ChunkStore, ItemContainerBlock> itemContainerComponentType,
            int itemLimit,
            int kineticDirection,
            java.util.function.Predicate<String> pickupFilter,
            boolean insertionEnabled,
            boolean extractionEnabled,
            int inputOffset,
            int outputOffset) {
        return advanceWithLimit(reader, x, y, z, beltBlock, itemContainerComponentType,
                itemLimit, kineticDirection, pickupFilter, insertionEnabled, extractionEnabled,
                inputOffset, 0, outputOffset, 0);
    }

    private boolean advanceWithLimit(
            SectionReader reader,
            int x,
            int y,
            int z,
            ItemContainerBlock beltBlock,
            ComponentType<ChunkStore, ItemContainerBlock> itemContainerComponentType,
            int itemLimit,
            int kineticDirection,
            java.util.function.Predicate<String> pickupFilter,
            boolean insertionEnabled,
            boolean extractionEnabled,
            int inputOffset,
            int secondaryInputOffset,
            int outputOffset,
            int secondaryOutputOffset) {
        return advanceWithLimit(reader, x, y, z, beltBlock, itemContainerComponentType,
                itemLimit, kineticDirection, pickupFilter, insertionEnabled, extractionEnabled,
                inputOffset, secondaryInputOffset, outputOffset, secondaryOutputOffset, false);
    }

    private boolean advanceWithLimit(
            SectionReader reader,
            int x,
            int y,
            int z,
            ItemContainerBlock beltBlock,
            ComponentType<ChunkStore, ItemContainerBlock> itemContainerComponentType,
            int itemLimit,
            int kineticDirection,
            java.util.function.Predicate<String> pickupFilter,
            boolean insertionEnabled,
            boolean extractionEnabled,
            int inputOffset,
            int secondaryInputOffset,
            int outputOffset,
            int secondaryOutputOffset,
            boolean preferSecondaryOutput) {
        if (reader == null || beltBlock == null || itemContainerComponentType == null
                || !isValidRouteOffsets(inputOffset, secondaryInputOffset, outputOffset, secondaryOutputOffset)
                || itemLimit <= 0 || (kineticDirection != -1 && kineticDirection != 1)
                || pickupFilter == null) return false;

        ItemContainer belt = beltBlock.getItemContainer();
        if (belt == null || belt.getCapacity() <= 0) return false;

        int rotationIndex = reader.getRotationIndex(x, y, z);
        Vector3i forward = resolveForward(rotationIndex, kineticDirection);

        if (belt.isEmpty()) {
            if (!insertionEnabled) return false;
            if (tryTransferAtOffset(reader, x, y, z, forward, inputOffset,
                    itemContainerComponentType, belt, true, itemLimit, pickupFilter)) return true;
            return secondaryInputOffset != 0 && tryTransferAtOffset(reader, x, y, z, forward,
                    secondaryInputOffset, itemContainerComponentType, belt, true, itemLimit, pickupFilter);
        }
        if (!extractionEnabled) return false;
        int firstOutput = getPreferredOutputOffset(outputOffset, secondaryOutputOffset,
                preferSecondaryOutput);
        int secondOutput = firstOutput == outputOffset ? secondaryOutputOffset : outputOffset;
        if (tryTransferAtOffset(reader, x, y, z, forward, firstOutput,
                itemContainerComponentType, belt, false, itemLimit, itemId -> true)) return true;
        return secondOutput != 0 && tryTransferAtOffset(reader, x, y, z, forward,
                secondOutput, itemContainerComponentType, belt, false, itemLimit, itemId -> true);
    }

    static int getPreferredOutputOffset(int primary, int secondary, boolean preferSecondary) {
        if (primary == 0) return secondary;
        if (preferSecondary && secondary != 0) return secondary;
        return primary;
    }

    private static boolean tryTransferAtOffset(
            SectionReader reader,
            int x,
            int y,
            int z,
            Vector3i forward,
            int offset,
            ComponentType<ChunkStore, ItemContainerBlock> componentType,
            ItemContainer buffer,
            boolean pullIntoBuffer,
            int itemLimit,
            java.util.function.Predicate<String> pickupFilter) {
        final Vector3i target;
        try {
            target = resolveOffsetPosition(x, y, z, forward, offset);
        } catch (IllegalArgumentException invalidPosition) {
            return false;
        }
        return transferBatch(reader, new Position(target.x, target.y, target.z),
                componentType, buffer, pullIntoBuffer, itemLimit, pickupFilter) > 0;
    }

    /**
     * Moves a bounded batch of single items. Each native move remains an independent
     * inventory transaction, so a full destination cannot delete or duplicate a stack.
     */
    /** Pickup filters must never block items already buffered for output. */
    static boolean shouldTransferItem(
            boolean pullingIntoBuffer,
            java.util.function.Predicate<String> pickupFilter,
            String itemId) {
        return !pullingIntoBuffer
                || (pickupFilter != null && itemId != null && pickupFilter.test(itemId));
    }

    static Vector3i resolveForward(int rotationIndex, int kineticDirection) {
        if (kineticDirection != -1 && kineticDirection != 1) {
            throw new IllegalArgumentException("Kinetic direction must be -1 or 1.");
        }
        RotationTuple rotation = rotationIndex >= 0 && rotationIndex < RotationTuple.VALUES.length
                ? RotationTuple.get(rotationIndex) : RotationTuple.NONE;
        Vector3i forward = new Vector3i(1, 0, 0);
        rotation.applyRotationTo(forward);
        if (kineticDirection < 0) forward.negate();
        return forward;
    }

    static Vector3i resolveAdjacentPosition(
            int x, int y, int z, Vector3i forward, int offset) {
        if (forward == null || Math.abs(forward.x) + Math.abs(forward.y)
                + Math.abs(forward.z) != 1 || (offset != -1 && offset != 1)) {
            throw new IllegalArgumentException("A cardinal axis and a one-block offset are required.");
        }
        long targetX = (long) x + (long) forward.x * offset;
        long targetY = (long) y + (long) forward.y * offset;
        long targetZ = (long) z + (long) forward.z * offset;
        if (targetX < Integer.MIN_VALUE || targetX > Integer.MAX_VALUE
                || targetY < Integer.MIN_VALUE || targetY > Integer.MAX_VALUE
                || targetZ < Integer.MIN_VALUE || targetZ > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Adjacent logistics position exceeds world coordinate bounds.");
        }
        return new Vector3i((int) targetX, (int) targetY, (int) targetZ);
    }

    static Vector3i resolveOffsetPosition(
            int x, int y, int z, Vector3i forward, int offset) {
        if (forward == null || Math.abs(forward.x) + Math.abs(forward.y)
                + Math.abs(forward.z) != 1 || offset == 0 || (offset < -8 || offset > 8)) {
            throw new IllegalArgumentException("A cardinal axis and a non-zero offset within eight blocks are required.");
        }
        long targetX = (long) x + (long) forward.x * offset;
        long targetY = (long) y + (long) forward.y * offset;
        long targetZ = (long) z + (long) forward.z * offset;
        if (targetX < Integer.MIN_VALUE || targetX > Integer.MAX_VALUE
                || targetY < Integer.MIN_VALUE || targetY > Integer.MAX_VALUE
                || targetZ < Integer.MIN_VALUE || targetZ > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Robot Arm target position exceeds world coordinate bounds.");
        }
        return new Vector3i((int) targetX, (int) targetY, (int) targetZ);
    }

    private static int transferBatch(
            SectionReader reader,
            Position adjacentPosition,
            ComponentType<ChunkStore, ItemContainerBlock> componentType,
            ItemContainer belt,
            boolean pullIntoBelt,
            int itemLimit) {
        return transferBatch(reader, adjacentPosition, componentType, belt, pullIntoBelt,
                itemLimit, itemId -> true);
    }

    private static int transferBatch(
            SectionReader reader,
            Position adjacentPosition,
            ComponentType<ChunkStore, ItemContainerBlock> componentType,
            ItemContainer belt,
            boolean pullIntoBelt,
            int itemLimit,
            java.util.function.Predicate<String> pickupFilter) {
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
            while (moved < itemLimit && source.getItemStack(slot) != null) {
                ItemStack stack = source.getItemStack(slot);
                if (!shouldTransferItem(pullIntoBelt, pickupFilter, stack.getItemId())) break;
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
