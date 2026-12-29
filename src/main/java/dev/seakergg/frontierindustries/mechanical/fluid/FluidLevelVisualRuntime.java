package dev.seakergg.frontierindustries.mechanical.fluid;

import com.hypixel.hytale.server.core.modules.blockanimation.BlockAnimationModule;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import dev.seakergg.frontierindustries.mechanical.runtime.KineticNetworkRuntime;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.RejectedExecutionException;

/** Holds fluid-level animation clips at the phase matching each storage component's volume. */
public final class FluidLevelVisualRuntime {
    private static final long MIN_UPDATE_INTERVAL_NANOS = 100_000_000L;
    private static final long FAILED_WRITE_RETRY_NANOS = 250_000_000L;
    private static final long APPLIED_PHASE_REFRESH_NANOS = 5_000_000_000L;
    private static final float PHASE_EPSILON = 0.5f;
    private static final int MAX_TRACKED_BLOCKS_PER_WORLD = 4096;

    private static final Map<String, Integer> CLIP_DURATIONS_FRAMES = Map.of(
            "tank", 100,
            "industrial_basin", 100
    );

    private final Map<ChunkStore, LinkedHashMap<KineticNetworkRuntime.BlockPosition, VisualState>> worlds =
            new WeakHashMap<>();

    public void update(
            ChunkStore chunkStore,
            KineticNetworkRuntime.BlockPosition position,
            String machineId,
            FluidStorageComponent storage) {
        if (chunkStore == null || position == null || !hasProfile(machineId)) {
            return;
        }

        double volume = storage == null || !storage.isEnabled() ? 0.0 : storage.getVolume();
        double capacity = storage == null ? 0.0 : storage.getCapacity();
        float targetPhase = phaseForVolume(machineId, volume, capacity);
        long now = System.nanoTime();
        VisualState state;

        synchronized (this) {
            LinkedHashMap<KineticNetworkRuntime.BlockPosition, VisualState> cache =
                    worlds.computeIfAbsent(chunkStore, ignored -> new LinkedHashMap<>(64, 0.75f, true));
            state = cache.computeIfAbsent(position, ignored -> new VisualState());
            if (!machineId.equals(state.machineId)) {
                state.machineId = machineId;
                state.pending = false;
                state.hasAppliedPhase = false;
                state.nextAllowedUpdateNanos = 0L;
            }
            if (state.pending) {
                state.pendingPhase = targetPhase;
                return;
            }

            if (state.hasAppliedPhase
                    && Math.abs(state.appliedPhase - targetPhase) < PHASE_EPSILON
                    && now - state.lastAppliedNanos < APPLIED_PHASE_REFRESH_NANOS) {
                return;
            }
            if (now < state.nextAllowedUpdateNanos
                    && (!state.hasAppliedPhase
                    || Math.abs(state.appliedPhase - targetPhase) < 2.0f)) {
                return;
            }

            state.pending = true;
            state.pendingPhase = targetPhase;
            state.nextAllowedUpdateNanos = now + MIN_UPDATE_INTERVAL_NANOS;
            while (cache.size() > MAX_TRACKED_BLOCKS_PER_WORLD) {
                KineticNetworkRuntime.BlockPosition eldest = cache.keySet().iterator().next();
                cache.remove(eldest);
            }
        }

        World world = chunkStore.getWorld();
        try {
            world.execute(() -> applyPending(chunkStore, world, position, state));
        } catch (RejectedExecutionException exception) {
            synchronized (this) {
                state.pending = false;
                state.nextAllowedUpdateNanos = System.nanoTime() + FAILED_WRITE_RETRY_NANOS;
            }
        }
    }

    private void applyPending(
            ChunkStore chunkStore,
            World world,
            KineticNetworkRuntime.BlockPosition position,
            VisualState state) {
        float phase;
        synchronized (this) {
            LinkedHashMap<KineticNetworkRuntime.BlockPosition, VisualState> cache = worlds.get(chunkStore);
            if (cache == null || cache.get(position) != state || !state.pending) {
                return;
            }
            phase = state.pendingPhase;
        }

        boolean accepted = false;
        try {
            if (world.isAlive()) {
                BlockAnimationModule animations = BlockAnimationModule.get();
                if (animations.canBlockAnimate(chunkStore, position.x(), position.y(), position.z())) {
                    boolean paused = animations.setBlockAnimationSpeed(
                            chunkStore, position.x(), position.y(), position.z(), 0.0f);
                    boolean positioned = animations.setBlockAnimationPhase(
                            chunkStore, position.x(), position.y(), position.z(), phase);
                    accepted = paused && positioned;
                }
            }
        } finally {
            synchronized (this) {
                LinkedHashMap<KineticNetworkRuntime.BlockPosition, VisualState> cache = worlds.get(chunkStore);
                if (cache != null && cache.get(position) == state) {
                    state.pending = false;
                    long now = System.nanoTime();
                    state.nextAllowedUpdateNanos = now
                            + (accepted ? MIN_UPDATE_INTERVAL_NANOS : FAILED_WRITE_RETRY_NANOS);
                    if (accepted) {
                        state.appliedPhase = phase;
                        state.hasAppliedPhase = true;
                        state.lastAppliedNanos = now;
                    }
                }
            }
        }
    }

    public static boolean hasProfile(String machineId) {
        return machineId != null && CLIP_DURATIONS_FRAMES.containsKey(machineId);
    }

    public static int durationFrames(String machineId) {
        return machineId == null ? 0 : CLIP_DURATIONS_FRAMES.getOrDefault(machineId, 0);
    }

    /** Returns the clip frame matching the storage fill fraction, clamped before the loop boundary. */
    public static float phaseForVolume(String machineId, double volume, double capacity) {
        int duration = durationFrames(machineId);
        if (duration <= 0 || !Double.isFinite(volume) || !Double.isFinite(capacity)
                || capacity <= 0.0 || volume <= 0.0) {
            return 0.0f;
        }
        double fraction = Math.max(0.0, Math.min(1.0, volume / capacity));
        return (float) Math.min(duration - 1.0, fraction * duration);
    }

    private static final class VisualState {
        private String machineId = "";
        private boolean pending;
        private float pendingPhase;
        private boolean hasAppliedPhase;
        private float appliedPhase;
        private long lastAppliedNanos;
        private long nextAllowedUpdateNanos;
    }
}
