package dev.seakergg.frontierindustries.mechanical.runtime;

import org.joml.Vector3i;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConveyorTransportRuntimeTest {
    @Test
    void poweredDirectionReversesTheFallbackTransportAxis() {
        Vector3i forward = ConveyorTransportRuntime.resolveForward(
                -1, 1);
        Vector3i reverse = ConveyorTransportRuntime.resolveForward(
                -1, -1);

        assertEquals(new Vector3i(1, 0, 0), forward);
        assertEquals(new Vector3i(-1, 0, 0), reverse);
    }

    @Test
    void invalidKineticDirectionIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> ConveyorTransportRuntime.resolveForward(0, 0));
    }
}
