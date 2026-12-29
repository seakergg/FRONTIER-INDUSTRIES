# Machine Animation System

## Asset coverage

All 40 machine, shaft, and vehicle assets have a matching `.blockyanim` clip. Clips use named nodes from their `.blockymodel` hierarchy and are validated by `MachineAssetReferenceTest`.

The animation clips use `formatVersion: 1`, explicit durations, sorted keyframes, and `holdLastKeyframe: false` for looping motion. Hytale block animation clips run at 60 frames per second; a non-holding clip loops after its duration.

## Mechanical motion

The current animation pass replaces the earlier single-quarter-turn placeholders with continuous motion cycles:

- Waterwheel, hand crank, wind rotor, shafts, gearbox, millstone, crushing wheels, saw, drill, fan, pump, mixer, and vehicle propellers use full rotation cycles.
- Conveyor rollers rotate while the belt surface scrolls its UV offset.
- The mechanical presser and crafting grid use reciprocating ram motion.
- The steam engine animates its flywheel and piston rod.
- The boiler animates its pressure and safety valves.
- Deployer and robot arms, gates, valves, and Essence components use bounded pivot, slide, or pulse motion.

## Live kinetic animation synchronization

The runtime synchronizes stationary Foundation and Essence machine animations with their live state. Kinetic machines follow RPM; the tank and industrial basin use a paused animation phase derived from stored fluid volume.

- One full authored clip is treated as one mechanical revolution or work cycle.
- Authored cycle rate is calculated from the clip duration: `3600 / durationFrames` RPM at 60 animation frames per second.
- The playback multiplier is `liveRPM / authoredCycleRPM`, clamped below Hytale's documented maximum of 100.
- Unpowered, disabled, and overloaded machines receive a speed override of 0, pausing their visual motion.
- Powered machines receive a multiplier derived from their current kinetic RPM, so their animation accelerates and slows with the network.
- Tank sight-glass level and basin liquid-surface height are driven by `FluidLevelVisualRuntime`; their animation speed is held at zero and the phase is set from `volume / capacity`.
- Generator blocks use their generated output RPM; consumers use the RPM delivered by the kinetic graph.
- Updates are sent only when the speed meaningfully changes, with a five-second refresh to recover from block replacement or a lost override.

The runtime uses Hytale's `BlockAnimationModule` and checks `canBlockAnimate` before applying an override. The actual write is deferred through `World.execute`, keeping the first animation-section write outside ECS store write processing and on the world thread. It does not force chunk loads; the API rejects writes to unloaded sections and the runtime retries later.

## Current limitations

- Vehicle and standalone shaft animations are still asset-side loops; they are not yet driven by vehicle or shaft runtime state.
- Reverse kinetic direction currently changes the network state but does not yet reverse the visual animation direction. Playback speed remains non-negative.
- Passive logistics gates and fluid-only visuals are not yet triggered by individual item/fluid transfer events.
- Machine processing progress does not yet drive a separate partial-cycle animation phase.

## Validation

Automated tests cover:

- all 40 animation files, loop flags, non-empty tracks, keyframe ordering, clip bounds, and model-node references;
- timing profiles for kinetic machine types and phase profiles for fluid-level machines;
- authored cycle-rate calculations;
- proportional playback speed at different RPM values;
- stopping on unpowered, disabled, and overloaded states;
- invalid RPM and speed-limit handling.

CI compilation and unit tests do not establish live Hytale rendering or network replication. A live-server visual check is still required.
