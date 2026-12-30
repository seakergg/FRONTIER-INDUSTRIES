package dev.seakergg.frontierindustries.mechanical.runtime;

import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import org.joml.Vector3i;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConveyorTransportRuntimeTest {
    @Test
    void poweredDirectionReversesTheRotatedTransportAxis() {
        Vector3i forward = ConveyorTransportRuntime.resolveForward(
                RotationTuple.VALUES.length, 1);
        Vector3i reverse = ConveyorTransportRuntime.resolveForward(
                RotationTuple.VALUES.length, -1);

        assertEquals(new Vector3i(1, 0, 0), forward);
        assertEquals(new Vector3i(-1, 0, 0), reverse);
    }

    @Test
    void invalidKineticDirectionIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> ConveyorTransportRuntime.resolveForward(0, 0));
    }
}
