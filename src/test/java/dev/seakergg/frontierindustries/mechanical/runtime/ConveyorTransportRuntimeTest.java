package dev.seakergg.frontierindustries.mechanical.runtime;

import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import org.joml.Vector3i;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConveyorTransportRuntimeTest {
    @Test
    void poweredDirectionReversesTheFallbackTransportAxis() {
        Vector3i forward = ConveyorTransportRuntime.resolveForward(-1, 1);
        Vector3i reverse = ConveyorTransportRuntime.resolveForward(-1, -1);

        assertEquals(new Vector3i(1, 0, 0), forward);
        assertEquals(new Vector3i(-1, 0, 0), reverse);
    }

    @Test
    void everyBlockRotationProducesAnAxisAndItsExactReverse() {
        for (int rotationIndex = 0; rotationIndex < RotationTuple.VALUES.length; rotationIndex++) {
            Vector3i forward = ConveyorTransportRuntime.resolveForward(rotationIndex, 1);
            Vector3i reverse = ConveyorTransportRuntime.resolveForward(rotationIndex, -1);

            assertEquals(1, Math.abs(forward.x) + Math.abs(forward.y) + Math.abs(forward.z),
                    "Rotation " + rotationIndex + " must resolve to one cardinal axis.");
            assertEquals(-forward.x, reverse.x, "X reverse mismatch for rotation " + rotationIndex);
            assertEquals(-forward.y, reverse.y, "Y reverse mismatch for rotation " + rotationIndex);
            assertEquals(-forward.z, reverse.z, "Z reverse mismatch for rotation " + rotationIndex);
        }
    }

    @Test
    void deployerPickupFilterDoesNotRestrictBufferedOutput() {
        java.util.function.Predicate<String> whitelist =
                itemId -> "minecraft:iron_ingot".equals(itemId);

        assertTrue(ConveyorTransportRuntime.shouldTransferItem(
                true, whitelist, "minecraft:iron_ingot"));
        assertFalse(ConveyorTransportRuntime.shouldTransferItem(
                true, whitelist, "minecraft:stone"));
        assertTrue(ConveyorTransportRuntime.shouldTransferItem(
                false, whitelist, "minecraft:stone"));
        assertTrue(ConveyorTransportRuntime.shouldTransferItem(
                false, itemId -> false, "minecraft:iron_ingot"));
        assertFalse(ConveyorTransportRuntime.shouldTransferItem(
                true, null, "minecraft:iron_ingot"));
        assertFalse(ConveyorTransportRuntime.shouldTransferItem(
                true, whitelist, null));
    }

    @Test
    void deployerArmRejectsMissingWorldInputsAndInvalidDriveDirection() {
        ConveyorTransportRuntime transport = new ConveyorTransportRuntime();

        assertFalse(transport.advanceDeployerArm(null, 0, 0, 0, null, null, 1));
        assertFalse(transport.advanceDeployerArm(null, 0, 0, 0, null, null, 0));
        assertFalse(transport.advanceDeployerArm(null, 0, 0, 0, null, null, -1));
    }

    @Test
    void robotArmOffsetsResolveToConfiguredPickupAndDropBlocks() {
        Vector3i forward = ConveyorTransportRuntime.resolveForward(-1, 1);

        assertEquals(new Vector3i(7, 64, 10),
                ConveyorTransportRuntime.resolveOffsetPosition(10, 64, 10, forward, -3));
        assertEquals(new Vector3i(15, 64, 10),
                ConveyorTransportRuntime.resolveOffsetPosition(10, 64, 10, forward, 5));
    }

    @Test
    void robotArmOffsetsFollowReversedKineticDirection() {
        Vector3i reverse = ConveyorTransportRuntime.resolveForward(-1, -1);

        assertEquals(new Vector3i(13, 64, 10),
                ConveyorTransportRuntime.resolveOffsetPosition(10, 64, 10, reverse, -3));
        assertEquals(new Vector3i(5, 64, 10),
                ConveyorTransportRuntime.resolveOffsetPosition(10, 64, 10, reverse, 5));
    }

    @Test
    void robotArmOffsetResolutionRejectsInvalidReach() {
        assertThrows(IllegalArgumentException.class,
                () -> ConveyorTransportRuntime.resolveOffsetPosition(
                        0, 0, 0, new Vector3i(1, 0, 0), 0));
        assertThrows(IllegalArgumentException.class,
                () -> ConveyorTransportRuntime.resolveOffsetPosition(
                        0, 0, 0, new Vector3i(1, 0, 0), 9));
        assertThrows(IllegalArgumentException.class,
                () -> ConveyorTransportRuntime.resolveOffsetPosition(
                        0, 0, 0, new Vector3i(1, 0, 0), Integer.MIN_VALUE));
        assertThrows(IllegalArgumentException.class,
                () -> ConveyorTransportRuntime.resolveOffsetPosition(
                        0, 0, 0, new Vector3i(1, 0, 0), Integer.MAX_VALUE));
        assertThrows(IllegalArgumentException.class,
                () -> ConveyorTransportRuntime.resolveOffsetPosition(
                        0, 0, 0, new Vector3i(1, 1, 0), 1));
    }

    @Test
    void passiveRouteOffsetsAcceptDistinctBoundedEndpointsOnly() {
        assertTrue(ConveyorTransportRuntime.isValidRouteOffsets(-1, 1));
        assertTrue(ConveyorTransportRuntime.isValidRouteOffsets(8, -8));
        assertFalse(ConveyorTransportRuntime.isValidRouteOffsets(0, 1));
        assertFalse(ConveyorTransportRuntime.isValidRouteOffsets(-1, 0));
        assertFalse(ConveyorTransportRuntime.isValidRouteOffsets(-1, -1));
        assertFalse(ConveyorTransportRuntime.isValidRouteOffsets(-9, 1));
        assertFalse(ConveyorTransportRuntime.isValidRouteOffsets(1, 9));
    }

    @Test
    void prioritizedPassiveRoutesRequireDistinctBoundedEndpoints() {
        assertTrue(ConveyorTransportRuntime.isValidRouteOffsets(-1, -3, 1, 4));
        assertTrue(ConveyorTransportRuntime.isValidRouteOffsets(-1, 0, 1, 0));
        assertFalse(ConveyorTransportRuntime.isValidRouteOffsets(-1, -1, 1, 4));
        assertFalse(ConveyorTransportRuntime.isValidRouteOffsets(-1, -3, 1, 1));
        assertFalse(ConveyorTransportRuntime.isValidRouteOffsets(-1, 1, 1, 4));
        assertFalse(ConveyorTransportRuntime.isValidRouteOffsets(-1, -3, 1, -3));
        assertFalse(ConveyorTransportRuntime.isValidRouteOffsets(-9, 0, 1, 0));
        assertFalse(ConveyorTransportRuntime.isValidRouteOffsets(0, -3, 1, 4));
        assertFalse(ConveyorTransportRuntime.isValidRouteOffsets(-1, -3, 0, 4));
        assertFalse(ConveyorTransportRuntime.isValidRouteOffsets(-1, 0, 9, 0));
    }

    @Test
    void outputRoutePreferenceRotatesWithoutDisablingPrimaryFallback() {
        assertEquals(3, ConveyorTransportRuntime.getPreferredOutputOffset(3, 7, false));
        assertEquals(7, ConveyorTransportRuntime.getPreferredOutputOffset(3, 7, true));
        assertEquals(3, ConveyorTransportRuntime.getPreferredOutputOffset(3, 0, true));
        assertEquals(7, ConveyorTransportRuntime.getPreferredOutputOffset(0, 7, false));
    }

    @Test
    void adjacentLogisticsPositionRejectsWorldCoordinateOverflow() {
        assertThrows(IllegalArgumentException.class,
                () -> ConveyorTransportRuntime.resolveAdjacentPosition(
                        Integer.MAX_VALUE, 64, 0, new Vector3i(1, 0, 0), 1));
        assertThrows(IllegalArgumentException.class,
                () -> ConveyorTransportRuntime.resolveAdjacentPosition(
                        Integer.MIN_VALUE, 64, 0, new Vector3i(-1, 0, 0), 1));
        assertEquals(9, ConveyorTransportRuntime.resolveAdjacentPosition(
                10, 64, 0, new Vector3i(1, 0, 0), -1).x);
    }

    @Test
    void robotArmOffsetResolutionRejectsWorldCoordinateOverflow() {
        assertThrows(IllegalArgumentException.class,
                () -> ConveyorTransportRuntime.resolveOffsetPosition(
                        Integer.MAX_VALUE, 64, 0, new Vector3i(1, 0, 0), 1));
        assertThrows(IllegalArgumentException.class,
                () -> ConveyorTransportRuntime.resolveOffsetPosition(
                        Integer.MIN_VALUE, 64, 0, new Vector3i(-1, 0, 0), 1));
        assertThrows(IllegalArgumentException.class,
                () -> ConveyorTransportRuntime.resolveOffsetPosition(
                        0, Integer.MAX_VALUE, 0, new Vector3i(0, 1, 0), 8));
        assertThrows(IllegalArgumentException.class,
                () -> ConveyorTransportRuntime.resolveOffsetPosition(
                        0, Integer.MIN_VALUE, 0, new Vector3i(0, -1, 0), 8));
    }

    @Test
    void robotArmRejectsIntegerOverflowOffsetsBeforeAccessingWorldState() {
        ConveyorTransportRuntime transport = new ConveyorTransportRuntime();

        assertFalse(transport.advanceRobotArm(null, 0, 0, 0, null, null,
                1, Integer.MIN_VALUE, 1));
        assertFalse(transport.advanceRobotArm(null, 0, 0, 0, null, null,
                1, 1, Integer.MAX_VALUE));
    }

    @Test
    void invalidKineticDirectionIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> ConveyorTransportRuntime.resolveForward(0, 0));
    }

    @Test
    void invalidRotationIndexUsesTheDocumentedDefaultAxis() {
        assertEquals(new Vector3i(1, 0, 0),
                ConveyorTransportRuntime.resolveForward(-1, 1));
        assertEquals(new Vector3i(1, 0, 0),
                ConveyorTransportRuntime.resolveForward(RotationTuple.VALUES.length, 1));
    }
}
