# Machine Runtime Foundation

## Scope

A persistent `FrontierMachineRuntime` component is attached to the waterwheel block entity and advanced by a `ChunkStore` `EntityTickingSystem`.

The component persists:
- machine profile ID and enabled state;
- normalized environmental source strength;
- powered runtime ticks and seconds;
- current output RPM and torque;
- overload state.

The transient environmental-sampling accumulator is intentionally not persisted.

## Waterwheel environmental sampling

The runtime system resolves the placed block's world position through `BlockModule.BlockStateInfo.fillWorldPos(...)`. It reads the associated world's `ChunkStore` through the system's `Store.getExternalData()` and samples four horizontal neighbouring cells using Hytale's `SectionReader`.

- The sampler recognizes the base-game `Fluid_Water` asset.
- It reads only cells whose storage is already in memory; it never forces chunk loads.
- It reads the fluid ID and fluid level from the four cardinal neighbours.
- The estimator accepts only an opposing pair of loaded water cells and converts their level difference into a normalized 0.0–1.0 input.
- The world is sampled at most four times per second per machine.
- Equal-level standing water and unloaded neighbours produce zero input.

**Important limitation:** the documented Hytale fluid reader exposes fluid IDs and levels, while the public `FluidTicker` API documents fluid simulation/ticking but no direct per-cell velocity vector. The current estimator is therefore a conservative fluid-level-gradient proxy, not a measurement of exact water velocity. Its threshold and output curve require live-server calibration. If Hytale later exposes a stable flow-direction/velocity API, replace the proxy with that data.

## Power integrity

`SourceStrength` defaults to 0.0. The waterwheel therefore produces no kinetic output until the sampler detects a qualifying loaded water-level gradient. No player-set source strength or unconditional generator output is used.

Invalid time deltas do not advance the runtime. Disabled machines and machines without a valid source stop producing output. Overload state is retained when output is cut due to an overload condition.

## Hytale integration

- Component ID: `FrontierMachineRuntime`
- Store: `ChunkStore`
- System: `MachineRuntimeSystem`
- World reader: `SectionReader`
- Fluid asset: `Fluid_Water`
- Registered modules: `Hytale:BlockModule` and `Hytale:EntityModule`
- Attached asset: `Server/Item/Items/Machine_Waterwheel.json`

The component codec and clone implementation preserve per-block state. The system only advances block entities carrying both the custom component and Hytale's `BlockStateInfo`.

## Verification boundary

Automated tests cover:
- idle output and proportional output for a supplied environmental input;
- disabling, input validation, clone-state preservation, and invalid tick deltas;
- sampling cadence;
- level-gradient normalization;
- standing-water rejection, unrelated-fluid rejection, and unloaded-cell safety.

CI verifies compilation, tests, and plugin packaging. It does **not** establish live-server block placement, real river behavior, chunk-edge behavior, visual wheel animation, or kinetic-network integration. Those require an actual Hytale server test.
