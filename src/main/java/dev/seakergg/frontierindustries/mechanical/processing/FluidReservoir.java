package dev.seakergg.frontierindustries.mechanical.processing;

/** Minimal transactional fluid input contract used by machine recipes. */
public interface FluidReservoir {
    boolean hasFluid(String fluidId, double amount);
    boolean consume(String fluidId, double amount);
}
