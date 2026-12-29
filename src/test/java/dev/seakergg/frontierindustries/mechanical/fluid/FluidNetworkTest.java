package dev.seakergg.frontierindustries.mechanical.fluid;

import dev.seakergg.frontierindustries.mechanical.KineticNetwork;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FluidNetworkTest {
    private static FluidNetwork.NodeSpec tank(double capacity, double pressure) {
        return new FluidNetwork.NodeSpec(FluidNetwork.NodeKind.TANK, capacity, pressure);
    }

    private static FluidNetwork.PumpSpec pump() {
        return new FluidNetwork.PumpSpec(20.0, 50.0, 8.0, 10.0, 0.9);
    }

    private static KineticNetwork.KineticState powered(double rpm, double torque) {
        return new KineticNetwork.KineticState(rpm, 1, torque, true, false);
    }

    @Test void poweredPumpTransfersFluidWithinFlowAndCapacityLimits() {
        var network = new FluidNetwork();
        network.registerNode("source", tank(100, 40));
        network.registerNode("pipe", new FluidNetwork.NodeSpec(FluidNetwork.NodeKind.PIPE, 10, 60));
        network.fill("source", "Fluid_Water", 100);
        network.connect("pump-a", "source", "pipe",
                FluidNetwork.ConnectionSpec.pumped(30, 2, pump()));
        network.setPumpPower("pump-a", powered(16, 40));

        var result = network.tick(1.0);
        assertEquals(10.0, result.transferredVolume(), 1e-9);
        assertEquals(90.0, result.nodes().get("source").volume(), 1e-9);
        assertEquals(10.0, result.nodes().get("pipe").volume(), 1e-9);
        assertEquals("Fluid_Water", result.nodes().get("pipe").fluidId());
    }

    @Test void unpoweredPumpDoesNotMoveFluid() {
        var network = new FluidNetwork();
        network.registerNode("source", tank(100, 40));
        network.registerNode("target", tank(100, 40));
        network.fill("source", "Fluid_Water", 100);
        network.connect("pump-a", "source", "target",
                FluidNetwork.ConnectionSpec.pumped(20, 0, pump()));

        var result = network.tick(1.0);
        assertEquals(0.0, result.transferredVolume(), 1e-9);
        assertEquals(100.0, result.nodes().get("source").volume(), 1e-9);
        assertEquals(0.0, result.nodes().get("target").volume(), 1e-9);
    }

    @Test void passiveFlowUsesPressureGradientAndFlowRateLimit() {
        var network = new FluidNetwork();
        network.registerNode("full", tank(100, 40));
        network.registerNode("empty", tank(100, 40));
        network.fill("full", "Fluid_Water", 100);
        network.connect("pipe-a", "full", "empty",
                FluidNetwork.ConnectionSpec.passive(5.0, 0.0));

        var result = network.tick(1.0);
        assertEquals(5.0, result.transferredVolume(), 1e-9);
        assertEquals(95.0, result.nodes().get("full").volume(), 1e-9);
        assertEquals(5.0, result.nodes().get("empty").volume(), 1e-9);
    }

    @Test void pressureLossCanStopPassiveFlow() {
        var network = new FluidNetwork();
        network.registerNode("source", tank(100, 10));
        network.registerNode("target", tank(100, 10));
        network.fill("source", "Fluid_Water", 50);
        network.connect("pipe-a", "source", "target",
                FluidNetwork.ConnectionSpec.passive(20.0, 6.0));

        assertEquals(0.0, network.tick(1.0).transferredVolume(), 1e-9);
    }

    @Test void refusesToMixDifferentFluidsInOneNode() {
        var network = new FluidNetwork();
        network.registerNode("tank", tank(100, 20));
        network.fill("tank", "Fluid_Water", 20);

        assertThrows(IllegalStateException.class,
                () -> network.fill("tank", "Fluid_Milk", 1));
        assertEquals(20.0, network.snapshot().get("tank").volume(), 1e-9);
        assertEquals("Fluid_Water", network.snapshot().get("tank").fluidId());
    }

    @Test void differentIncomingFluidsCannotMixDuringSameTick() {
        var network = new FluidNetwork();
        network.registerNode("water-source", tank(100, 40));
        network.registerNode("milk-source", tank(100, 40));
        network.registerNode("target", tank(100, 40));
        network.fill("water-source", "Fluid_Water", 100);
        network.fill("milk-source", "Fluid_Milk", 100);
        network.connect("a-water", "water-source", "target",
                FluidNetwork.ConnectionSpec.passive(10, 0));
        network.connect("b-milk", "milk-source", "target",
                FluidNetwork.ConnectionSpec.passive(10, 0));

        var result = network.tick(1.0);
        assertEquals(10.0, result.nodes().get("target").volume(), 1e-9);
        assertEquals("Fluid_Water", result.nodes().get("target").fluidId());
        assertEquals(10.0, result.transferredVolume(), 1e-9);
    }

    @Test void conservesMassAcrossMultiEdgeNetworkAndCapsLargeTickDelta() {
        var network = new FluidNetwork();
        network.registerNode("tank-a", tank(100, 50));
        network.registerNode("pipe", new FluidNetwork.NodeSpec(FluidNetwork.NodeKind.PIPE, 50, 50));
        network.registerNode("tank-b", tank(100, 50));
        network.fill("tank-a", "Fluid_Water", 100);
        network.connect("a-pipe", "tank-a", "pipe",
                FluidNetwork.ConnectionSpec.passive(10, 0));
        network.connect("pipe-b", "pipe", "tank-b",
                FluidNetwork.ConnectionSpec.passive(10, 0));

        var result = network.tick(30.0);
        double total = result.nodes().values().stream().mapToDouble(FluidNetwork.NodeState::volume).sum();
        assertEquals(100.0, total, 1e-9);
        assertEquals(10.0, result.transferredVolume(), 1e-9);
        assertEquals(10.0, result.nodes().get("pipe").volume(), 1e-9);
        assertEquals(0.0, result.nodes().get("tank-b").volume(), 1e-9);
    }

    @Test void pumpRequiresMinimumRpmAndTorque() {
        var network = new FluidNetwork();
        network.registerNode("source", tank(100, 40));
        network.registerNode("target", tank(100, 40));
        network.fill("source", "Fluid_Water", 100);
        network.connect("pump-a", "source", "target",
                FluidNetwork.ConnectionSpec.pumped(20, 0, pump()));
        network.setPumpPower("pump-a", powered(4, 100));

        assertEquals(0.0, network.tick(1.0).transferredVolume());
    }

    @Test void fillNeverExceedsTankCapacity() {
        var network = new FluidNetwork();
        network.registerNode("tank", tank(10, 20));
        assertEquals(10.0, network.fill("tank", "Fluid_Water", 25), 1e-9);
        assertEquals(0.0, network.fill("tank", "Fluid_Water", 5), 1e-9);
        assertEquals(10.0, network.snapshot().get("tank").volume(), 1e-9);
    }

    @Test void pumpRejectsNonFiniteKineticState() {
        var network = new FluidNetwork();
        network.registerNode("source", tank(100, 40));
        network.registerNode("target", tank(100, 40));
        network.connect("pump-a", "source", "target",
                FluidNetwork.ConnectionSpec.pumped(20, 0, pump()));
        assertThrows(IllegalArgumentException.class, () -> network.setPumpPower(
                "pump-a", new KineticNetwork.KineticState(Double.NaN, 1, 10, true, false)));
    }

    @Test void parallelPumpsCannotDrainMoreThanTheSourceContains() {
        var network = new FluidNetwork();
        network.registerNode("source", tank(100, 40));
        network.registerNode("target-a", tank(100, 40));
        network.registerNode("target-b", tank(100, 40));
        network.fill("source", "Fluid_Water", 5);
        var pump = new FluidNetwork.PumpSpec(20, 50, 8, 10, 1.0);
        network.connect("pump-a", "source", "target-a",
                FluidNetwork.ConnectionSpec.pumped(20, 0, pump));
        network.connect("pump-b", "source", "target-b",
                FluidNetwork.ConnectionSpec.pumped(20, 0, pump));
        network.setPumpPower("pump-a", powered(16, 40));
        network.setPumpPower("pump-b", powered(16, 40));

        var result = network.tick(1.0);
        assertEquals(5.0, result.transferredVolume(), 1e-9);
        assertEquals(0.0, result.nodes().get("source").volume(), 1e-9);
        assertEquals(5.0, result.nodes().get("target-a").volume()
                + result.nodes().get("target-b").volume(), 1e-9);
    }


    @Test void drainingAndRemovingNodesPreservesValidNetworkState() {
        var network = new FluidNetwork();
        network.registerNode("source", tank(100, 40));
        network.registerNode("target", tank(100, 40));
        network.fill("source", "Fluid_Water", 25);
        assertEquals(10.0, network.drain("source", "Fluid_Water", 10), 1e-9);
        assertEquals(0.0, network.drain("source", "Fluid_Milk", 5), 1e-9);
        network.connect("pipe-a", "source", "target",
                FluidNetwork.ConnectionSpec.passive(5, 0));
        network.removeNode("target");

        assertEquals(15.0, network.snapshot().get("source").volume(), 1e-9);
        assertEquals(0.0, network.tick(1.0).transferredVolume(), 1e-9);
    }

    @Test void rejectsInvalidNetworkDefinitionsAndTickDurations() {
        var network = new FluidNetwork();
        assertThrows(IllegalArgumentException.class,
                () -> network.registerNode("bad", new FluidNetwork.NodeSpec(
                        FluidNetwork.NodeKind.TANK, 0, 10)));
        network.registerNode("tank", tank(10, 10));
        assertThrows(IllegalArgumentException.class, () -> network.tick(Double.NaN));
        assertThrows(IllegalArgumentException.class,
                () -> network.fill("tank", "Fluid_Water", Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class,
                () -> network.connect("bad", "tank", "missing",
                        FluidNetwork.ConnectionSpec.passive(1, 0)));
    }

    @Test void simultaneousInputsCannotOverfillPartiallyFilledTarget() {
        var network = new FluidNetwork();
        network.registerNode("source-a", tank(100, 40));
        network.registerNode("source-b", tank(100, 40));
        network.registerNode("target", tank(10, 40));
        network.fill("source-a", "Fluid_Water", 100);
        network.fill("source-b", "Fluid_Water", 100);
        network.fill("target", "Fluid_Water", 8);
        network.connect("a", "source-a", "target",
                FluidNetwork.ConnectionSpec.passive(10, 0));
        network.connect("b", "source-b", "target",
                FluidNetwork.ConnectionSpec.passive(10, 0));

        var result = network.tick(1.0);

        assertEquals(10.0, result.nodes().get("target").volume(), 1e-9);
        assertEquals(2.0, result.transferredVolume(), 1e-9);
        assertEquals(198.0, result.nodes().get("source-a").volume()
                + result.nodes().get("source-b").volume(), 1e-9);
    }

    @Test void transfersUseStartOfTickSnapshotRatherThanCascadingThroughMultipleEdges() {
        var network = new FluidNetwork();
        network.registerNode("source", tank(100, 50));
        network.registerNode("middle", tank(100, 50));
        network.registerNode("sink", tank(100, 50));
        network.fill("source", "Fluid_Water", 100);
        network.connect("source-middle", "source", "middle",
                FluidNetwork.ConnectionSpec.passive(20, 0));
        network.connect("middle-sink", "middle", "sink",
                FluidNetwork.ConnectionSpec.passive(20, 0));

        var result = network.tick(1.0);

        assertEquals(20.0, result.transferredVolume(), 1e-9);
        assertEquals(80.0, result.nodes().get("source").volume(), 1e-9);
        assertEquals(20.0, result.nodes().get("middle").volume(), 1e-9);
        assertEquals(0.0, result.nodes().get("sink").volume(), 1e-9);
    }

    @Test void tickResultSnapshotCannotMutateNetworkState() {
        var network = new FluidNetwork();
        network.registerNode("tank", tank(10, 20));
        network.fill("tank", "Fluid_Water", 4.0);

        var result = network.tick(0.25);

        assertThrows(UnsupportedOperationException.class,
                () -> result.nodes().clear());
        assertEquals(4.0, network.snapshot().get("tank").volume(), 1e-9);
    }

    @Test void duplicateAndSelfConnectionsAreRejectedWithoutChangingExistingGraph() {
        var network = new FluidNetwork();
        network.registerNode("source", tank(10, 20));
        network.registerNode("target", tank(10, 20));
        network.connect("pipe", "source", "target",
                FluidNetwork.ConnectionSpec.passive(2, 0));

        assertThrows(IllegalArgumentException.class, () -> network.connect(
                "pipe", "source", "target", FluidNetwork.ConnectionSpec.passive(2, 0)));
        assertThrows(IllegalArgumentException.class, () -> network.connect(
                "self", "source", "source", FluidNetwork.ConnectionSpec.passive(2, 0)));
        assertEquals(2, network.tick(1.0).nodes().size());
        assertEquals(0.0, network.tick(1.0).transferredVolume(), 1e-9);
    }

}
