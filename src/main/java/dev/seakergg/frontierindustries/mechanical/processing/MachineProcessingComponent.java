package dev.seakergg.frontierindustries.mechanical.processing;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;

import javax.annotation.Nullable;
import java.util.Map;

/** Persists recipe progress; native Hytale ItemContainerBlock owns the actual item stacks. */
public final class MachineProcessingComponent implements Component<ChunkStore> {
    public static final String COMPONENT_ID = "FrontierMachineProcessing";

    public static final BuilderCodec<MachineProcessingComponent> CODEC =
            BuilderCodec.builder(MachineProcessingComponent.class, MachineProcessingComponent::new)
                    .append(new KeyedCodec<>("ActiveRecipeId", Codec.STRING),
                            (state, value) -> state.activeRecipeId = value,
                            state -> state.activeRecipeId).add()
                    .append(new KeyedCodec<>("ProgressSeconds", Codec.DOUBLE),
                            (state, value) -> state.progressSeconds = value,
                            state -> state.progressSeconds).add()
                    .append(new KeyedCodec<>("CompletedBatches", Codec.LONG),
                            (state, value) -> state.completedBatches = value,
                            state -> state.completedBatches).add()
                    .append(new KeyedCodec<>("Enabled", Codec.BOOLEAN),
                            (state, value) -> state.enabled = value,
                            state -> state.enabled).add()
                    .append(new KeyedCodec<>("ReservedFluidRecipeId", Codec.STRING),
                            (state, value) -> state.reservedFluidRecipeId = value,
                            state -> state.reservedFluidRecipeId).add()
                    .append(new KeyedCodec<>("ReservedFluidId", Codec.STRING),
                            (state, value) -> state.reservedFluidId = value,
                            state -> state.reservedFluidId).add()
                    .append(new KeyedCodec<>("ReservedFluidAmount", Codec.DOUBLE),
                            (state, value) -> state.reservedFluidAmount = value,
                            state -> state.reservedFluidAmount).add()
                    .build();

    private String activeRecipeId = "";
    private double progressSeconds;
    private long completedBatches;
    private boolean enabled = true;
    private String reservedFluidRecipeId = "";
    private String reservedFluidId = "";
    private double reservedFluidAmount;

    public MachineProcessingComponent() {
    }

    private MachineProcessingComponent(MachineProcessingComponent source) {
        activeRecipeId = source.activeRecipeId;
        progressSeconds = source.progressSeconds;
        completedBatches = source.completedBatches;
        enabled = source.enabled;
        reservedFluidRecipeId = source.reservedFluidRecipeId;
        reservedFluidId = source.reservedFluidId;
        reservedFluidAmount = source.reservedFluidAmount;
    }

    public MachineProcessingEngine.Snapshot snapshot(
            String machineId, Map<String, Integer> nativeInventory) {
        return new MachineProcessingEngine.Snapshot(
                machineId,
                nativeInventory == null ? Map.of() : nativeInventory,
                enabled,
                activeRecipeId == null || activeRecipeId.isBlank() ? null : activeRecipeId,
                progressSeconds,
                completedBatches);
    }

    public void apply(MachineProcessingEngine.Snapshot snapshot) {
        if (snapshot == null) throw new IllegalArgumentException("snapshot cannot be null.");
        activeRecipeId = snapshot.activeRecipeId() == null ? "" : snapshot.activeRecipeId();
        progressSeconds = snapshot.progressSeconds();
        completedBatches = snapshot.completedBatches();
        enabled = snapshot.enabled();
    }

    public void reserveFluid(String recipeId, String fluidId, double amount) {
        if (recipeId == null || recipeId.isBlank()
                || fluidId == null || fluidId.isBlank()
                || !Double.isFinite(amount) || amount <= 0.0) {
            throw new IllegalArgumentException("Fluid reservation requires valid IDs and a positive amount.");
        }
        if (reservedFluidAmount > 0.0) {
            if (recipeId.equals(reservedFluidRecipeId)
                    && fluidId.equals(reservedFluidId)
                    && Math.abs(amount - reservedFluidAmount) <= 1.0e-9) {
                return;
            }
            throw new IllegalStateException("A different fluid reservation is already active.");
        }
        reservedFluidRecipeId = recipeId;
        reservedFluidId = fluidId;
        reservedFluidAmount = amount;
    }

    public void clearFluidReservation() {
        reservedFluidRecipeId = "";
        reservedFluidId = "";
        reservedFluidAmount = 0.0;
    }

    public String getReservedFluidRecipeId() {
        return reservedFluidRecipeId == null || reservedFluidRecipeId.isBlank()
                ? null : reservedFluidRecipeId;
    }

    public String getReservedFluidId() {
        return reservedFluidId == null || reservedFluidId.isBlank() ? null : reservedFluidId;
    }

    public double getReservedFluidAmount() { return reservedFluidAmount; }

    public boolean hasFluidReservationFor(String recipeId) {
        return recipeId != null && recipeId.equals(reservedFluidRecipeId)
                && reservedFluidAmount > 0.0;
    }

    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String getActiveRecipeId() {
        return activeRecipeId == null || activeRecipeId.isBlank() ? null : activeRecipeId;
    }
    public double getProgressSeconds() { return progressSeconds; }
    public long getCompletedBatches() { return completedBatches; }
    public boolean isEnabled() { return enabled; }

    @Nullable
    @Override
    public Component<ChunkStore> clone() {
        return new MachineProcessingComponent(this);
    }
}
