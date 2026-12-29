package dev.seakergg.frontierindustries.mechanical.runtime;

import com.hypixel.hytale.server.core.modules.blockanimation.BlockAnimationModule;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.RejectedExecutionException;

/**
 * Applies per-block animation speed overrides from the live kinetic state.
 *
 * Updates are deferred through World.execute so the first animation-section
 * write occurs outside ECS store write processing, as required by Hytale.
 */
public final class MachineAnimationRuntime {
    private static final long MIN_UPDATE_INTERVAL_NANOS = 100_000_000L;
    private static final long FAILED_WRITE_RETRY_NANOS = 250_000_000L;
    private static final long APPLIED_SPEED_REFRESH_NANOS = 5_000_000_000L;
    private static final float SPEED_EPSILON = 0.025f;
    private static final int MAX_TRACKED_BLOCKS_PER_WORLD = 8192;

    /** One full authored clip is one mechanical revolution or work cycle. */
    private static final Map<String, Integer> CLIP_DURATIONS_FRAMES = Map.ofEntries(
            Map.entry("waterwheel", 225),
            Map.entry("hand_crank", 300),
            Map.entry("windmill_shaft", 360),
            Map.entry("gear_housing", 120),
            Map.entry("mechanical_presser", 180),
            Map.entry("conveyor_belt", 120),
            Map.entry("mixer", 180),
            Map.entry("industrial_basin", 240),
            Map.entry("millstone", 180),
            Map.entry("crushing_wheels", 180),
            Map.entry("saw", 120),
            Map.entry("drill", 120),
            Map.entry("encased_fan", 120),
            Map.entry("deployer_arm", 180),
            Map.entry("robot_arm", 180),
            Map.entry("fluid_pipe", 120),
            Map.entry("pump", 150),
            Map.entry("tank", 180),
            Map.entry("spout", 120),
            Map.entry("funnel", 120),
            Map.entry("tunnel", 120),
            Map.entry("crafting_grid", 180),
            Map.entry("steam_boiler", 240),
            Map.entry("steam_engine", 150),
            Map.entry("essence_grinder", 180),
            Map.entry("flame_enchanter", 120),
            Map.entry("flame_forge", 120),
            Map.entry("printing_press", 180),
            Map.entry("essence_trapdoor", 180),
            Map.entry("essence_lantern", 120)
    );

    private final Map<ChunkStore, LinkedHashMap<KineticNetworkRuntime.BlockPosition, AnimationState>> worlds =
            new WeakHashMap<>();

    /**
     * Queues an animation speed update for a placed machine.
     * Call from the machine's world tick; the actual Hytale API write is deferred.
     */
    public void update(
            ChunkStore chunkStore,
            KineticNetworkRuntime.BlockPosition position,
            MachineRuntimeComponent machine) {
        if (chunkStore == null || position == null || machine == null) {
            return;
        }

        boolean generator = isGenerator(machine.getMachineId());
        double rpm = generator
                ? machine.getOutputRpm()
                : machine.getKineticRpm();
        boolean powered = generator
                ? rpm > 0.0 && machine.getOutputTorqueNm() > 0.0
                : machine.isKineticPowered();

        float targetSpeed = calculateSpeed(
                machine.getMachineId(), rpm, powered, machine.isEnabled(), machine.isOverloaded());
        long now = System.nanoTime();
        AnimationState state;

        synchronized (this) {
            LinkedHashMap<KineticNetworkRuntime.BlockPosition, AnimationState> cache =
                    worlds.computeIfAbsent(chunkStore, ignored -> new LinkedHashMap<>(128, 0.75f, true));
            state = cache.computeIfAbsent(position, ignored -> new AnimationState());
            if (!machine.getMachineId().equals(state.machineId)) {
                state.machineId = machine.getMachineId();
                state.pending = false;
                state.hasAppliedSpeed = false;
                state.nextAllowedUpdateNanos = 0L;
            }
            if (state.pending) {
                state.pendingSpeed = targetSpeed;
                return;
            }

            float referenceSpeed = state.hasAppliedSpeed ? state.appliedSpeed : Float.NaN;
            if (Float.isFinite(referenceSpeed)
                    && Math.abs(referenceSpeed - targetSpeed) < SPEED_EPSILON
                    && now - state.lastAppliedNanos < APPLIED_SPEED_REFRESH_NANOS) {
                return;
            }
            if (now < state.nextAllowedUpdateNanos
                    && (!Float.isFinite(referenceSpeed)
                    || Math.abs(referenceSpeed - targetSpeed) < 0.10f)) {
                return;
            }

            state.pending = true;
            state.pendingSpeed = targetSpeed;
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
            AnimationState state) {
        float speed;
        synchronized (this) {
            LinkedHashMap<KineticNetworkRuntime.BlockPosition, AnimationState> cache = worlds.get(chunkStore);
            if (cache == null || cache.get(position) != state || !state.pending) {
                return;
            }
            speed = state.pendingSpeed;
        }

        boolean accepted = false;
        try {
            if (world.isAlive()) {
                BlockAnimationModule animations = BlockAnimationModule.get();
                if (animations.canBlockAnimate(chunkStore, position.x(), position.y(), position.z())) {
                    accepted = animations.setBlockAnimationSpeed(
                            chunkStore, position.x(), position.y(), position.z(), speed);
                }
            }
        } finally {
            synchronized (this) {
                LinkedHashMap<KineticNetworkRuntime.BlockPosition, AnimationState> cache = worlds.get(chunkStore);
                if (cache != null && cache.get(position) == state) {
                    state.pending = false;
                    long now = System.nanoTime();
                    state.nextAllowedUpdateNanos = now
                            + (accepted ? MIN_UPDATE_INTERVAL_NANOS : FAILED_WRITE_RETRY_NANOS);
                    if (accepted) {
                        state.appliedSpeed = speed;
                        state.hasAppliedSpeed = true;
                        state.lastAppliedNanos = now;
                    }
                }
            }
        }
    }

    public static boolean hasAnimationProfile(String machineId) {
        return machineId != null && CLIP_DURATIONS_FRAMES.containsKey(machineId);
    }

    /** Returns the RPM represented by one authored full animation cycle per clip. */
    public static double authoredCycleRpm(String machineId) {
        Integer frames = machineId == null ? null : CLIP_DURATIONS_FRAMES.get(machineId);
        return frames == null ? 0.0 : 3600.0 / frames;
    }

    /**
     * Converts live mechanical RPM to the Hytale animation speed multiplier.
     * The multiplier is bounded below Hytale's documented upper limit of 100.
     */
    public static float calculateSpeed(
            String machineId,
            double rpm,
            boolean powered,
            boolean enabled,
            boolean overloaded) {
        if (!hasAnimationProfile(machineId) || !powered || !enabled || overloaded
                || !Double.isFinite(rpm) || rpm <= 0.0) {
            return 0.0f;
        }
        double baseRpm = authoredCycleRpm(machineId);
        if (baseRpm <= 0.0 || !Double.isFinite(baseRpm)) {
            return 0.0f;
        }
        return (float) Math.max(0.0, Math.min(99.0, rpm / baseRpm));
    }

    private static boolean isGenerator(String machineId) {
        return switch (machineId) {
            case "waterwheel", "hand_crank", "windmill_shaft", "steam_boiler", "steam_engine" -> true;
            default -> false;
        };
    }

    private static final class AnimationState {
        private String machineId = "";
        private boolean pending;
        private float pendingSpeed;
        private boolean hasAppliedSpeed;
        private float appliedSpeed;
        private long lastAppliedNanos;
        private long nextAllowedUpdateNanos;
    }
}
