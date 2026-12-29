package dev.seakergg.frontierindustries.mechanical.processing;

/** Fluid input contract used by recipe execution. Runtime adapters may stage consumption. */
public interface FluidReservoir {
    boolean hasFluid(String fluidId, double amount);
    boolean consume(String fluidId, double amount);
}
