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
        return volume <= 1.0e-9 || !fluidId.isBlank();
    }

    public FluidNetwork.NodeSpec nodeSpec() {
        if (!isValid()) throw new IllegalStateException("Invalid fluid storage component.");
        return new FluidNetwork.NodeSpec(
                FluidNetwork.NodeKind.valueOf(kind), capacity, maxPressure);
    }

    public void apply(FluidNetwork.NodeState state) {
        if (state == null) throw new IllegalArgumentException("Fluid node state cannot be null.");
        if (Math.abs(state.capacity() - capacity) > 1.0e-6) {
            throw new IllegalArgumentException("Fluid node capacity changed during runtime.");
        }
        fluidId = state.fluidId() == null ? "" : state.fluidId();
        volume = state.volume();
    }

    @Override
    public boolean hasFluid(String expectedFluidId, double amount) {
        if (expectedFluidId == null || expectedFluidId.isBlank()
                || !Double.isFinite(amount) || amount <= 0.0) {
            return false;
        }
        return enabled && isValid()
                && expectedFluidId.equals(fluidId) && volume + 1.0e-9 >= amount;
    }

    /**
     * Converts the complete stored batch to another fluid without changing its volume.
     * This is used by in-game processing machines that transform one fluid into another.
     */
    public double convertContents(String expectedFluidId, String outputFluidId) {
        if (!enabled || !isValid() || expectedFluidId == null || expectedFluidId.isBlank()
                || outputFluidId == null || outputFluidId.isBlank()
                || expectedFluidId.equals(outputFluidId)
                || volume <= 1.0e-9 || !expectedFluidId.equals(fluidId)) {
            return 0.0;
        }
        fluidId = outputFluidId;
        return volume;
    }

    /**
     * Adds a compatible fluid amount and returns the volume accepted.
     * Mixing different fluid IDs is rejected; overfilling is clamped to capacity.
     */
    public double fill(String incomingFluidId, double amount) {
        if (!enabled || !isValid() || incomingFluidId == null || incomingFluidId.isBlank()
                || !Double.isFinite(amount) || amount <= 0.0) {
            return 0.0;
        }
        if (volume > 1.0e-9 && !incomingFluidId.equals(fluidId)) {
            return 0.0;
        }

        double accepted = Math.min(amount, Math.max(0.0, capacity - volume));
        if (accepted <= 1.0e-9) {
            return 0.0;
        }
        if (volume <= 1.0e-9) {
            fluidId = incomingFluidId;
            volume = 0.0;
        }
        volume = Math.min(capacity, volume + accepted);
        return accepted;
    }

    /**
     * Removes fluid from this port and returns the actual drained volume.
     * Empty storage clears its fluid ID so it can accept a different fluid later.
     */
    public double drain(double amount) {
        if (!enabled || !isValid() || !Double.isFinite(amount) || amount <= 0.0) {
            return 0.0;
        }
        double drained = Math.min(amount, volume);
        if (drained <= 1.0e-9) {
            return 0.0;
        }
        volume = Math.max(0.0, volume - drained);
        if (volume <= 1.0e-9) {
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
        if (volume <= 1.0e-9) {
            volume = 0.0;
            fluidId = "";
        }
        return true;
    }

    private boolean isEnabledForTransfer() {
        return enabled && isValid();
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
