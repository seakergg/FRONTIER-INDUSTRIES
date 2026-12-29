package dev.seakergg.frontierindustries.mechanical.fluid;

import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class FluidNetworkRuntimeTest {
    @Test void defaultPumpRotationUsesLocalPositiveXAsOutlet() {
        var pump = new FluidNetworkRuntime.BlockPosition(10, 20, 30);
        var ports = FluidNetworkRuntime.resolvePumpPorts(pump, RotationTuple.NONE);

        assertEquals(new FluidNetworkRuntime.BlockPosition(9, 20, 30), ports.input());
        assertEquals(new FluidNetworkRuntime.BlockPosition(11, 20, 30), ports.output());
    }

    @Test void everySupportedPumpRotationKeepsInputAndOutputOpposedAndAdjacent() {
        var pump = new FluidNetworkRuntime.BlockPosition(10, 20, 30);
        Set<FluidNetworkRuntime.BlockPosition> outlets = new HashSet<>();

        for (RotationTuple rotation : RotationTuple.VALUES) {
            var ports = FluidNetworkRuntime.resolvePumpPorts(pump, rotation);

            assertEquals(1, manhattanDistance(pump, ports.output()));
            assertEquals(1, manhattanDistance(pump, ports.input()));
            assertEquals(ports.output().x() + ports.input().x(), pump.x() * 2);
            assertEquals(ports.output().y() + ports.input().y(), pump.y() * 2);
            assertEquals(ports.output().z() + ports.input().z(), pump.z() * 2);
            outlets.add(ports.output());
        }

        assertNotEquals(0, outlets.size());
    }

    private static int manhattanDistance(
            FluidNetworkRuntime.BlockPosition first,
            FluidNetworkRuntime.BlockPosition second) {
        return Math.abs(first.x() - second.x())
                + Math.abs(first.y() - second.y())
                + Math.abs(first.z() - second.z());
    }
}
