package dev.seakergg.frontierindustries.mechanical.fluid;

import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FluidNetworkRuntimeTest {
    @Test void defaultPumpRotationUsesLocalPositiveXAsOutlet() {
        var pump = new FluidNetworkRuntime.BlockPosition(10, 20, 30);
        var ports = FluidNetworkRuntime.resolvePumpPorts(pump, RotationTuple.NONE);

        assertEquals(new FluidNetworkRuntime.BlockPosition(9, 20, 30), ports.input());
        assertEquals(new FluidNetworkRuntime.BlockPosition(11, 20, 30), ports.output());
    }
}
