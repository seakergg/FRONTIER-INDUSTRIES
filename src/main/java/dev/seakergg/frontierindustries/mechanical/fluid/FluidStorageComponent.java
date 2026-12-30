package dev.seakergg.frontierindustries.mechanical.fluid;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import dev.seakergg.frontierindustries.mechanical.processing.FluidReservoir;

import javax.annotation.Nullable;

/** Persistent fluid volume attached to tanks, pipes, and machine fluid ports. */
public final class FluidStorageComponent implements Component<ChunkStore>, FluidReservoir {
    public static final String COMPONENT_ID = "FrontierFluidStorage";
    private static final double EPSILON = 1.0e-9;
    private static final double STATE_TOLERANCE = 1.0e-6;

    public static final BuilderCodec<FluidStorageComponent> CODEC =
            BuilderCodec.builder(FluidStorageComponent.class, FluidStorageComponent::new)
                    .append(new KeyedCodec<>("Kind", Codec.STRING),
                            (state, value) -> state.kind = value,
                            state -> state.kind).add()
                    .append(new KeyedCodec<>("FluidId", Codec.STRING),
                            (state, value) -> state.fluidId = value,
                            state -> state.fluidId).add()
                    .append(new KeyedCodec<>("Volume", Codec.DOUBLE),
                            (state, value) -> state.volume = value,
                            state -> state.volume).add()
                    .append(new KeyedCodec<>("Capacity", Codec.DOUBLE),
                            (state, value) -> state.capacity = value,
                            state -> state.capacity).add()
                    .append(new KeyedCodec<>("MaxPressure", Codec.DOUBLE),
                            (state, value) -> state.maxPressure = value,
                            state -> state.maxPressure).add()
                    .append(new KeyedCodec<>("Enabled", Codec.BOOLEAN),
                            (state, value) -> state.enabled = value,
                            state -> state.enabled).add()
                    .build();

    private String kind = "PIPE";
    private String fluidId = "";
    private double volume;
    private double capacity = FluidMachineCatalog.STANDARD_PIPE_CAPACITY;
    private double maxPressure = FluidMachineCatalog.STANDARD_PIPE_MAX_PRESSURE;
    private boolean enabled = true;

    public FluidStorageComponent() {
    }

    private FluidStorageComponent(FluidStorageComponent source) {
        kind = source.kind;
        fluidId = source.fluidId;
        volume = source.volume;
        capacity = source.capacity;
        maxPressure = source.maxPressure;
        enabled = source.enabled;
    }

    public boolean isValid() {
        if (kind == null || fluidId == null
                || !Double.isFinite(capacity) || capacity <= 0.0
                || !Double.isFinite(maxPressure) || maxPressure < 0.0
                || !Double.isFinite(volume) || volume < 0.0 || volume > capacity) {
            return false;
        }
        try {
            FluidNetwork.NodeKind.valueOf(kind);
        } catch (IllegalArgumentException ex) {
            return false;
        }
        return volume <= EPSILON || !fluidId.isBlank();
    }

    public FluidNetwork.NodeSpec nodeSpec() {
        if (!isValid()) throw new IllegalStateException("Invalid fluid storage component.");
        return new FluidNetwork.NodeSpec(
                FluidNetwork.NodeKind.valueOf(kind), capacity, maxPressure);
    }

    /**
     * Applies a network snapshot only when every persisted storage invariant matches.
     * Validation is completed before mutation so rejected snapshots cannot corrupt state.
     */
    public void apply(FluidNetwork.NodeState state) {
        if (state == null) throw new IllegalArgumentException("Fluid node state cannot be null.");
        if (!Double.isFinite(state.capacity()) || state.capacity() <= 0.0
                || Math.abs(state.capacity() - capacity) > STATE_TOLERANCE) {
            throw new IllegalArgumentException("Fluid node capacity changed during runtime.");
        }
        if (state.kind() == null || !state.kind().name().equals(kind)) {
            throw new IllegalArgumentException("Fluid node kind changed during runtime.");
        }
        if (!Double.isFinite(state.volume()) || state.volume() < 0.0
                || state.volume() > capacity + STATE_TOLERANCE) {
            throw new IllegalArgumentException("Fluid node volume is outside storage capacity.");
        }

        String nextFluidId = state.fluidId();
        if (state.volume() > EPSILON) {
            if (nextFluidId == null || nextFluidId.isBlank()) {
                throw new IllegalArgumentException("Non-empty fluid storage requires a fluid ID.");
            }
        } else {
            if (nextFluidId != null && !nextFluidId.isBlank()) {
                throw new IllegalArgumentException("Empty fluid storage cannot retain a fluid ID.");
            }
            nextFluidId = "";
        }

        double expectedRatio = state.volume() / capacity;
        double expectedPressure = maxPressure * expectedRatio;
        if (!Double.isFinite(state.fillRatio()) || state.fillRatio() < -STATE_TOLERANCE
                || state.fillRatio() > 1.0 + STATE_TOLERANCE
                || Math.abs(state.fillRatio() - expectedRatio) > STATE_TOLERANCE
                || !Double.isFinite(state.pressure()) || state.pressure() < 0.0
                || state.pressure() > maxPressure + STATE_TOLERANCE
                || Math.abs(state.pressure() - expectedPressure) > STATE_TOLERANCE) {
            throw new IllegalArgumentException("Fluid node pressure snapshot is inconsistent.");
        }

        fluidId = nextFluidId;
        volume = Math.min(capacity, state.volume());
    }

    @Override
    public boolean hasFluid(String expectedFluidId, double amount) {
        if (expectedFluidId == null || expectedFluidId.isBlank()
                || !Double.isFinite(amount) || amount <= 0.0) {
            return false;
        }
        return enabled && isValid()
                && expectedFluidId.equals(fluidId) && volume + EPSILON >= amount;
    }

    /** Adds compatible fluid and returns the accepted volume, clamped to capacity. */
    public double fill(String incomingFluidId, double amount) {
        if (!enabled || !isValid() || incomingFluidId == null || incomingFluidId.isBlank()
                || !Double.isFinite(amount) || amount <= 0.0) {
            return 0.0;
        }
        if (volume > EPSILON && !incomingFluidId.equals(fluidId)) {
            return 0.0;
        }

        double accepted = Math.min(amount, Math.max(0.0, capacity - volume));
        if (accepted <= EPSILON) return 0.0;
        if (volume <= EPSILON) {
            fluidId = incomingFluidId;
            volume = 0.0;
        }
        volume = Math.min(capacity, volume + accepted);
        return accepted;
    }

    /** Removes fluid and clears its identity when the storage becomes empty. */
    public double drain(double amount) {
        if (!enabled || !isValid() || !Double.isFinite(amount) || amount <= 0.0) {
            return 0.0;
        }
        double drained = Math.min(amount, volume);
        if (drained <= EPSILON) return 0.0;
        volume = Math.max(0.0, volume - drained);
        if (volume <= EPSILON) {
            volume = 0.0;
            fluidId = "";
        }
        return drained;
    }

    /** Consumes a reserved recipe amount without changing the configured node capacity. */
    @Override
    public boolean consume(String expectedFluidId, double amount) {
        if (!isEnabledForTransfer() || !hasFluid(expectedFluidId, amount)) return false;
        volume = Math.max(0.0, volume - amount);
        if (volume <= EPSILON) {
            volume = 0.0;
            fluidId = "";
        }
        return true;
    }

    private boolean isEnabledForTransfer() {
        return enabled && isValid();
    }

    /** Copies a validated staged storage snapshot after a multi-component tick succeeds. */
    public void copyStateFrom(FluidStorageComponent source) {
        if (source == null || !source.isValid()
                || !kind.equals(source.kind)
                || Math.abs(capacity - source.capacity) > STATE_TOLERANCE
                || Math.abs(maxPressure - source.maxPressure) > STATE_TOLERANCE) {
            throw new IllegalArgumentException("Cannot commit an incompatible fluid storage snapshot.");
        }
        fluidId = source.fluidId;
        volume = source.volume;
        enabled = source.enabled;
    }

    public String getKind() { return kind; }
    public String getFluidId() { return fluidId; }
    public double getVolume() { return volume; }
    public double getCapacity() { return capacity; }
    public double getMaxPressure() { return maxPressure; }
    public boolean isEnabled() { return enabled; }

    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    @Nullable
    @Override
    public Component<ChunkStore> clone() {
        return new FluidStorageComponent(this);
    }
}
