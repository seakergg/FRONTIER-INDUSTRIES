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
                    .build();

    private String activeRecipeId = "";
    private double progressSeconds;
    private long completedBatches;
    private boolean enabled = true;

    public MachineProcessingComponent() {
    }

    private MachineProcessingComponent(MachineProcessingComponent source) {
        activeRecipeId = source.activeRecipeId;
        progressSeconds = source.progressSeconds;
        completedBatches = source.completedBatches;
        enabled = source.enabled;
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
