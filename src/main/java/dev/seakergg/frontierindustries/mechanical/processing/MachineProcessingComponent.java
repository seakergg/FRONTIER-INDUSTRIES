package dev.seakergg.frontierindustries.mechanical.processing;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;

import javax.annotation.Nullable;
import java.lang.reflect.Type;
import java.util.Map;

/** Persisted recipe progress and item counts for a placed machine block. */
public final class MachineProcessingComponent implements Component<ChunkStore> {
    public static final String COMPONENT_ID = "FrontierMachineProcessing";
    private static final Gson GSON = new Gson();
    private static final Type INVENTORY_TYPE = new TypeToken<Map<String, Integer>>() { }.getType();

    public static final BuilderCodec<MachineProcessingComponent> CODEC =
            BuilderCodec.builder(MachineProcessingComponent.class, MachineProcessingComponent::new)
                    .append(new KeyedCodec<>("InventoryJson", Codec.STRING),
                            (state, value) -> state.inventoryJson = value,
                            state -> state.inventoryJson).add()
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

    private String inventoryJson = "{}";
    private String activeRecipeId = "";
    private double progressSeconds;
    private long completedBatches;
    private boolean enabled = true;

    public MachineProcessingComponent() {
    }

    private MachineProcessingComponent(MachineProcessingComponent source) {
        inventoryJson = source.inventoryJson;
        activeRecipeId = source.activeRecipeId;
        progressSeconds = source.progressSeconds;
        completedBatches = source.completedBatches;
        enabled = source.enabled;
    }

    public MachineProcessingEngine.Snapshot snapshot(String machineId) {
        Map<String, Integer> inventory;
        try {
            inventory = GSON.fromJson(inventoryJson, INVENTORY_TYPE);
        } catch (JsonParseException | IllegalStateException exception) {
            throw new IllegalStateException("Invalid persisted machine inventory JSON.", exception);
        }
        if (inventory == null) inventory = Map.of();
        return new MachineProcessingEngine.Snapshot(
                machineId, inventory, enabled,
                activeRecipeId == null || activeRecipeId.isBlank() ? null : activeRecipeId,
                progressSeconds, completedBatches);
    }

    public void apply(MachineProcessingEngine.Snapshot snapshot) {
        if (snapshot == null) throw new IllegalArgumentException("snapshot cannot be null.");
        inventoryJson = GSON.toJson(snapshot.inventory());
        activeRecipeId = snapshot.activeRecipeId() == null ? "" : snapshot.activeRecipeId();
        progressSeconds = snapshot.progressSeconds();
        completedBatches = snapshot.completedBatches();
        enabled = snapshot.enabled();
    }

    public synchronized void insertItems(String machineId, String itemId, int amount) {
        MachineProcessingEngine.MachineState state =
                new MachineProcessingEngine.MachineState(snapshot(machineId), 4, 64);
        state.inventory().addItems(itemId, amount);
        apply(state.snapshot());
    }

    public synchronized void extractItems(String machineId, String itemId, int amount) {
        MachineProcessingEngine.MachineState state =
                new MachineProcessingEngine.MachineState(snapshot(machineId), 4, 64);
        state.removeItems(itemId, amount);
        apply(state.snapshot());
    }

    public synchronized Map<String, Integer> getInventory(String machineId) {
        return snapshot(machineId).inventory();
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getActiveRecipeId() {
        return activeRecipeId == null || activeRecipeId.isBlank() ? null : activeRecipeId;
    }

    public double getProgressSeconds() { return progressSeconds; }
    public long getCompletedBatches() { return completedBatches; }
    public boolean isEnabled() { return enabled; }
    public String getInventoryJson() { return inventoryJson; }

    @Nullable
    @Override
    public Component<ChunkStore> clone() {
        return new MachineProcessingComponent(this);
    }
}
