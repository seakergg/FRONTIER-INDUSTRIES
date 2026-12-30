package dev.seakergg.frontierindustries.mechanical.processing;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;

import javax.annotation.Nullable;

/** Persistent boiler water, steam and stored thermal energy for one steam plant. */
public final class SteamPlantComponent implements Component<ChunkStore> {
    public static final String COMPONENT_ID = "FrontierSteamPlant";
    private static final double EPSILON = 1.0e-9;

    public static final BuilderCodec<SteamPlantComponent> CODEC =
            BuilderCodec.builder(SteamPlantComponent.class, SteamPlantComponent::new)
                    .append(new KeyedCodec<>("Water", Codec.DOUBLE),
                            (state, value) -> state.water = value,
                            state -> state.water).add()
                    .append(new KeyedCodec<>("Steam", Codec.DOUBLE),
                            (state, value) -> state.steam = value,
                            state -> state.steam).add()
                    .append(new KeyedCodec<>("StoredHeat", Codec.DOUBLE),
                            (state, value) -> state.storedHeat = value,
                            state -> state.storedHeat).add()
                    .append(new KeyedCodec<>("Enabled", Codec.BOOLEAN),
                            (state, value) -> state.enabled = value,
                            state -> state.enabled).add()
                    .build();

    private double water;
    private double steam;
    private double storedHeat;
    private boolean enabled = true;

    public SteamPlantComponent() {
    }

    private SteamPlantComponent(SteamPlantComponent source) {
        water = source.water;
        steam = source.steam;
        storedHeat = source.storedHeat;
        enabled = source.enabled;
    }

    public boolean isValid(SteamCycle.BoilerSpec spec) {
        return spec != null
                && Double.isFinite(water) && water >= 0.0 && water <= spec.waterCapacity() + EPSILON
                && Double.isFinite(steam) && steam >= 0.0 && steam <= spec.steamCapacity() + EPSILON
                && Double.isFinite(storedHeat) && storedHeat >= 0.0
                && storedHeat <= spec.heatCapacity() + EPSILON;
    }

    public SteamPlantController.PlantState toPlantState(SteamCycle.BoilerSpec spec) {
        if (!isValid(spec)) {
            throw new IllegalStateException("Steam plant state is invalid for the configured boiler.");
        }
        return new SteamPlantController.PlantState(
                new SteamCycle.BoilerState(water, steam, storedHeat));
    }

    /** Validates all capacity constraints before committing a completed plant tick. */
    public void apply(SteamPlantController.PlantState state, SteamCycle.BoilerSpec spec) {
        if (state == null || spec == null) {
            throw new IllegalArgumentException("Plant state and boiler spec are required.");
        }
        SteamCycle.BoilerState next = state.boiler();
        if (next.water() > spec.waterCapacity() + EPSILON
                || next.steam() > spec.steamCapacity() + EPSILON
                || next.storedHeat() > spec.heatCapacity() + EPSILON) {
            throw new IllegalArgumentException("Plant tick exceeds configured boiler capacity.");
        }
        water = Math.min(spec.waterCapacity(), next.water());
        steam = Math.min(spec.steamCapacity(), next.steam());
        storedHeat = Math.min(spec.heatCapacity(), next.storedHeat());
    }

    public void copyStateFrom(SteamPlantComponent source, SteamCycle.BoilerSpec spec) {
        if (source == null || !source.isValid(spec)) {
            throw new IllegalArgumentException("Cannot copy an invalid steam plant state.");
        }
        water = source.water;
        steam = source.steam;
        storedHeat = source.storedHeat;
        enabled = source.enabled;
    }

    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public boolean isEnabled() { return enabled; }
    public double getWater() { return water; }
    public double getSteam() { return steam; }
    public double getStoredHeat() { return storedHeat; }

    @Nullable
    @Override
    public Component<ChunkStore> clone() {
        return new SteamPlantComponent(this);
    }
}
