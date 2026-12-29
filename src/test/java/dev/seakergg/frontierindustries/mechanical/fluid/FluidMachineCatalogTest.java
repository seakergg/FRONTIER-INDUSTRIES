package dev.seakergg.frontierindustries.mechanical.fluid;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FluidMachineCatalogTest {
    @Test void exposesConsistentPipeTankAndPumpRatings() {
        var pipe = FluidMachineCatalog.pipeNode();
        var tank = FluidMachineCatalog.tankNode();
        var pump = FluidMachineCatalog.MECHANICAL_PUMP;

        assertEquals(FluidNetwork.NodeKind.PIPE, pipe.kind());
        assertEquals(25.0, pipe.capacity(), 1e-9);
        assertEquals(60.0, pipe.maxPressure(), 1e-9);
        assertEquals(FluidNetwork.NodeKind.TANK, tank.kind());
        assertEquals(1_000.0, tank.capacity(), 1e-9);
        assertEquals(20.0, pump.maxFlowPerSecond(), 1e-9);
        assertEquals(8.0, pump.minimumRpm(), 1e-9);
        assertEquals(10.0, pump.minimumTorqueNm(), 1e-9);
    }

    @Test void createsPumpConnectionWithConfiguredPumpProfile() {
        var connection = FluidMachineCatalog.pumpConnection(12.0, 3.0);
        assertEquals(12.0, connection.maxFlowPerSecond(), 1e-9);
        assertEquals(3.0, connection.pressureLoss(), 1e-9);
        assertEquals(FluidMachineCatalog.MECHANICAL_PUMP, connection.pump());
    }
}
