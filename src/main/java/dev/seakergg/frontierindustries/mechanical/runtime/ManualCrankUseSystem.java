package dev.seakergg.frontierindustries.mechanical.runtime;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.ecs.UseBlockEvent;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatValue;
import com.hypixel.hytale.server.core.universe.world.accessor.SectionReader;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3i;

import javax.annotation.Nonnull;

/** Converts a hand-crank interaction into a drive pulse after charging player stamina. */
public final class ManualCrankUseSystem extends EntityEventSystem<EntityStore, UseBlockEvent.Post> {
    private final ComponentType<ChunkStore, MachineRuntimeComponent> machineRuntimeComponentType;
    private final StaminaSettings staminaSettings;
    private final ComponentType<EntityStore, EntityStatMap> statMapType = EntityStatMap.getComponentType();

    public ManualCrankUseSystem(
            ComponentType<ChunkStore, MachineRuntimeComponent> machineRuntimeComponentType,
            StaminaSettings staminaSettings) {
        super(UseBlockEvent.Post.class);
        this.machineRuntimeComponentType = machineRuntimeComponentType;
        this.staminaSettings = staminaSettings;
    }

    @Override
    public void handle(
            int index,
            @Nonnull ArchetypeChunk<EntityStore> chunk,
            @Nonnull Store<EntityStore> store,
            @Nonnull CommandBuffer<EntityStore> commandBuffer,
            @Nonnull UseBlockEvent.Post event) {
        if (event.getInteractionType() != InteractionType.Use
                || event.getChunkGrid() == null || event.getChunkGrid().isDisposed()) {
            return;
        }

        ChunkStore chunkStore = event.getChunkGrid().getStore().getExternalData();
        if (chunkStore == null) return;

        Vector3i target = event.getTargetBlock();
        SectionReader reader = new SectionReader(chunkStore);
        if (!reader.hasStorageInMemory(target.x, target.y, target.z)) return;

        Holder<ChunkStore> holder = reader.getBlockComponentHolder(target.x, target.y, target.z);
        if (holder == null) return;

        MachineRuntimeComponent machine = holder.getComponent(machineRuntimeComponentType);
        if (machine == null || !"hand_crank".equals(machine.getMachineId()) || !machine.isEnabled()) return;

        EntityStatMap stats = chunk.getComponent(index, statMapType);
        if (stats == null) return;
        int staminaIndex = DefaultEntityStatTypes.getStamina();
        EntityStatValue stamina = stats.get(staminaIndex);
        if (stamina == null || !StaminaPolicy.canSpend(
                stamina.get(), stamina.getMin(), staminaSettings.manualCrankCost())) {
            return;
        }

        stats.subtractStatValue(staminaIndex, (float) staminaSettings.manualCrankCost());
        machine.pulseManualInput();
    }

    @Override
    public Query<EntityStore> getQuery() {
        return Query.and(Player.getComponentType(), statMapType);
    }
}
