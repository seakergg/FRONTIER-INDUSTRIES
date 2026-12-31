package dev.seakergg.frontierindustries.mechanical.runtime;

import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import org.joml.Vector3i;

import java.util.Optional;

/**
 * Resolves the native block rotation and kinetic direction into a conveyor's
 * world-space input/output faces.
 *
 * <p>The conveyor's authored local axis is X: local -X receives items and
 * local +X emits them. A reversed kinetic network swaps those faces.</p>
 */
public final class ConveyorPortLayoutResolver {
    private ConveyorPortLayoutResolver() {
    }

    public static Optional<ConveyorPortTopology.Ports> resolve(
            String machineId, int rotationIndex, int kineticDirection) {
        if (!"conveyor_belt".equals(machineId)
                || (kineticDirection != -1 && kineticDirection != 1)) {
            return Optional.empty();
        }

        RotationTuple rotation = rotationIndex >= 0 && rotationIndex < RotationTuple.VALUES.length
                ? RotationTuple.get(rotationIndex) : RotationTuple.NONE;
        Vector3i input = new Vector3i(-1, 0, 0);
        Vector3i output = new Vector3i(1, 0, 0);
        rotation.applyRotationTo(input);
        rotation.applyRotationTo(output);
        if (kineticDirection < 0) {
            input.negate();
            output.negate();
        }

        ConveyorPortTopology.Direction inputFace = directionOf(input);
        ConveyorPortTopology.Direction outputFace = directionOf(output);
        if (inputFace == null || outputFace == null || inputFace == outputFace) {
            return Optional.empty();
        }
        return Optional.of(ConveyorPortTopology.Ports.straight(inputFace, outputFace));
    }

    private static ConveyorPortTopology.Direction directionOf(Vector3i vector) {
        if (vector.x == 1 && vector.y == 0 && vector.z == 0) {
            return ConveyorPortTopology.Direction.EAST;
        }
        if (vector.x == -1 && vector.y == 0 && vector.z == 0) {
            return ConveyorPortTopology.Direction.WEST;
        }
        if (vector.x == 0 && vector.y == 1 && vector.z == 0) {
            return ConveyorPortTopology.Direction.UP;
        }
        if (vector.x == 0 && vector.y == -1 && vector.z == 0) {
            return ConveyorPortTopology.Direction.DOWN;
        }
        if (vector.x == 0 && vector.y == 0 && vector.z == 1) {
            return ConveyorPortTopology.Direction.SOUTH;
        }
        if (vector.x == 0 && vector.y == 0 && vector.z == -1) {
            return ConveyorPortTopology.Direction.NORTH;
        }
        return null;
    }
}
