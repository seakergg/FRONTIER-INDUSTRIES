package dev.seakergg.frontierindustries.mechanical.fluid;

/** Shared ratings for the Foundation fluid transport machines. */
public final class FluidMachineCatalog {
    private FluidMachineCatalog() {
    }

    public static final double STANDARD_PIPE_CAPACITY = 25.0;
    public static final double STANDARD_PIPE_MAX_PRESSURE = 60.0;
    public static final double TANK_CAPACITY = 1_000.0;
    public static final double TANK_MAX_PRESSURE = 40.0;
    public static final double PASSIVE_FLOW_RATE = 12.0;
    public static final double PASSIVE_PRESSURE_LOSS = 1.0;
    public static final double PUMP_PRESSURE_LOSS = 1.0;

    public static final FluidNetwork.PumpSpec MECHANICAL_PUMP =
            new FluidNetwork.PumpSpec(20.0, 50.0, 8.0, 10.0, 0.90);

    public static FluidNetwork.NodeSpec pipeNode() {
        return new FluidNetwork.NodeSpec(
                FluidNetwork.NodeKind.PIPE,
                STANDARD_PIPE_CAPACITY,
                STANDARD_PIPE_MAX_PRESSURE);
    }

    public static FluidNetwork.NodeSpec tankNode() {
        return new FluidNetwork.NodeSpec(
                FluidNetwork.NodeKind.TANK,
                TANK_CAPACITY,
                TANK_MAX_PRESSURE);
    }

    public static FluidNetwork.ConnectionSpec pumpConnection(double lineFlowRate, double pressureLoss) {
        return FluidNetwork.ConnectionSpec.pumped(lineFlowRate, pressureLoss, MECHANICAL_PUMP);
    }
}
