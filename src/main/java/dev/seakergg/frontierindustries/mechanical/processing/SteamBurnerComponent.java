package dev.seakergg.frontierindustries.mechanical.processing;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;

import javax.annotation.Nullable;

/** Persistent fuel inventory and active burn progress for a steam boiler. */
public final class SteamBurnerComponent implements Component<ChunkStore> {
    public static final String COMPONENT_ID = "FrontierSteamBurner";
    private static final double EPSILON = 1.0e-9;

    public static final BuilderCodec<SteamBurnerComponent> CODEC =
            BuilderCodec.builder(SteamBurnerComponent.class, SteamBurnerComponent::new)
                    .append(new KeyedCodec<>("FuelId", Codec.STRING),
                            (state, value) -> state.fuelId = value,
                            state -> state.fuelId).add()
                    .append(new KeyedCodec<>("FuelUnits", Codec.DOUBLE),
                            (state, value) -> state.fuelUnits = value,
                            state -> state.fuelUnits).add()
                    .append(new KeyedCodec<>("BurnTimeRemaining", Codec.DOUBLE),
                            (state, value) -> state.burnTimeRemaining = value,
                            state -> state.burnTimeRemaining).add()
                    .append(new KeyedCodec<>("Enabled", Codec.BOOLEAN),
                            (state, value) -> state.enabled = value,
                            state -> state.enabled).add()
                    .build();

    private String fuelId = "";
    private double fuelUnits;
    private double burnTimeRemaining;
    private boolean enabled = true;

    public SteamBurnerComponent() {
    }

    private SteamBurnerComponent(SteamBurnerComponent source) {
        fuelId = source.fuelId;
        fuelUnits = source.fuelUnits;
        burnTimeRemaining = source.burnTimeRemaining;
        enabled = source.enabled;
    }

    public boolean isValid(double fuelCapacity) {
        return fuelId != null
                && Double.isFinite(fuelCapacity) && fuelCapacity > 0.0
                && Double.isFinite(fuelUnits) && fuelUnits >= 0.0
                && fuelUnits <= fuelCapacity
                && Double.isFinite(burnTimeRemaining) && burnTimeRemaining >= 0.0
                && (fuelUnits > EPSILON || (fuelId.isBlank() && burnTimeRemaining <= EPSILON))
                && (fuelUnits <= EPSILON || !fuelId.isBlank());
    }

    public double refuel(
            SteamFuelSystem.BurnerSpec spec,
            SteamFuelSystem.FuelProfile profile,
            int itemCount) {
        SteamFuelSystem.BurnerState next = SteamFuelSystem.refuel(
                spec, state(), profile, itemCount);
        double accepted = next.storedFuelUnits() - fuelUnits;
        apply(next, spec.fuelSlotCapacity());
        return accepted;
    }

    public SteamFuelSystem.BurnTick advance(
            SteamFuelSystem.BurnerSpec spec,
            SteamFuelSystem.FuelProfile profile,
            double deltaSeconds) {
        SteamFuelSystem.BurnTick tick = SteamFuelSystem.advance(
                spec, state(), profile, deltaSeconds, enabled);
        apply(tick.state(), spec.fuelSlotCapacity());
        return tick;
    }

    private SteamFuelSystem.BurnerState state() {
        return new SteamFuelSystem.BurnerState(fuelId, fuelUnits, burnTimeRemaining);
    }

    private void apply(SteamFuelSystem.BurnerState next, double capacity) {
        if (next == null || !Double.isFinite(capacity) || capacity <= 0.0
                || next.storedFuelUnits() > capacity + EPSILON) {
            throw new IllegalArgumentException("Invalid burner state update.");
        }
        fuelId = next.fuelId();
        fuelUnits = next.storedFuelUnits();
        burnTimeRemaining = next.burnTimeRemaining();
    }

    public void copyStateFrom(SteamBurnerComponent source, double fuelCapacity) {
        if (source == null || !source.isValid(fuelCapacity)) {
            throw new IllegalArgumentException("Cannot copy an invalid burner state.");
        }
        fuelId = source.fuelId;
        fuelUnits = source.fuelUnits;
        burnTimeRemaining = source.burnTimeRemaining;
        enabled = source.enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getFuelId() { return fuelId; }
    public double getFuelUnits() { return fuelUnits; }
    public double getBurnTimeRemaining() { return burnTimeRemaining; }
    public boolean isEnabled() { return enabled; }

    @Nullable
    @Override
    public Component<ChunkStore> clone() {
        return new SteamBurnerComponent(this);
    }
}
