package dev.seakergg.frontierindustries.mechanical.runtime;

import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConveyorPortLayoutResolverTest {
    @Test
    void defaultRotationMapsLocalNegativeXToInputAndPositiveXToOutput() {
        var ports = ConveyorPortLayoutResolver.resolve("conveyor_belt", -1, 1).orElseThrow();

        assertEquals(java.util.Set.of(ConveyorPortTopology.Direction.WEST), ports.inputs());
        assertEquals(java.util.Set.of(ConveyorPortTopology.Direction.EAST), ports.outputs());
    }

    @Test
    void everyNativeRotationProducesOppositeCardinalFaces() {
        for (int rotationIndex = 0; rotationIndex < RotationTuple.VALUES.length; rotationIndex++) {
            var ports = ConveyorPortLayoutResolver.resolve("conveyor_belt", rotationIndex, 1)
                    .orElseThrow();

            assertEquals(1, ports.inputs().size(), "input count at rotation " + rotationIndex);
            assertEquals(1, ports.outputs().size(), "output count at rotation " + rotationIndex);
            var input = ports.inputs().iterator().next();
            var output = ports.outputs().iterator().next();
            assertEquals(input.opposite(), output, "axis mismatch at rotation " + rotationIndex);
        }
    }

    @Test
    void reversedKineticDirectionSwapsInputAndOutput() {
        for (int rotationIndex = 0; rotationIndex < RotationTuple.VALUES.length; rotationIndex++) {
            var forward = ConveyorPortLayoutResolver.resolve("conveyor_belt", rotationIndex, 1)
                    .orElseThrow();
            var reverse = ConveyorPortLayoutResolver.resolve("conveyor_belt", rotationIndex, -1)
                    .orElseThrow();

            assertEquals(forward.inputs(), reverse.outputs());
            assertEquals(forward.outputs(), reverse.inputs());
        }
    }

    @Test
    void unsupportedMachinesAndInvalidDirectionsAreDisconnected() {
        assertTrue(ConveyorPortLayoutResolver.resolve("funnel", -1, 1).isEmpty());
        assertTrue(ConveyorPortLayoutResolver.resolve("conveyor_belt", -1, 0).isEmpty());
        assertTrue(ConveyorPortLayoutResolver.resolve(null, -1, 1).isEmpty());
    }

    @Test
    void invalidRotationUsesTheSameIdentityFallbackAsNativeTransport() {
        var fallback = ConveyorPortLayoutResolver.resolve("conveyor_belt", -1, 1).orElseThrow();
        var invalid = ConveyorPortLayoutResolver.resolve(
                "conveyor_belt", RotationTuple.VALUES.length + 10, 1).orElseThrow();

        assertEquals(fallback, invalid);
    }
}
