# Machine Runtime Foundation

## Scope

The first runtime slice attaches a persistent FrontierMachineRuntime component to the waterwheel block entity and advances it through a ChunkStore EntityTickingSystem.

The component persists:
- machine profile ID and enabled state;
- normalized environmental source strength;
- powered runtime ticks and seconds;
- current output RPM and torque;
- overload state.

## Power integrity

SourceStrength defaults to 0.0. The machine therefore produces no kinetic output until a world-environment sampler supplies a measured value from 0.0 to 1.0. This prevents a placed waterwheel from generating power merely because it exists or is enabled.

The current slice provides the persistent state contract and runtime calculation only. It does not yet sample water flow, detect nearby fluid blocks, rotate the model in-game, or connect the output to the kinetic graph. Those are separate integration steps and are not represented as completed behavior.

## Hytale integration

- Component ID: FrontierMachineRuntime
- Store: ChunkStore
- System: MachineRuntimeSystem
- Registered modules: Hytale:BlockModule and Hytale:EntityModule
- Attached asset: Server/Item/Items/Machine_Waterwheel.json

The component codec and clone implementation preserve its per-block state. The system only advances block entities carrying both the custom component and Hytale's BlockStateInfo.

## Verification boundary

Unit tests cover idle output, proportional output for a supplied environmental input, disabling, input validation, and clone-state preservation. CI compilation/tests do not establish live-server placement, chunk persistence, world-fluid sampling, animation playback, or kinetic-network integration.
