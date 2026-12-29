# Machine Runtime and Kinetic Network

## Persistent machine components

All 24 Foundation and 6 Essence machine block definitions attach the registered `FrontierMachineRuntime` component. Each definition stores its own catalog profile ID. The six civilian vehicles remain entity/craft profiles and are not treated as stationary block machines.

The component persists machine ID, enabled state, environmental input, lifetime powered ticks/seconds, generator output RPM/torque, and overload state. The hand crank's short manual-input pulse is transient and not persisted. The live kinetic RPM, torque, direction, and powered flag are recalculated and intentionally not persisted.

## Waterwheel environmental sampling

The runtime system resolves the placed block's world position through `BlockModule.BlockStateInfo.fillWorldPos(...)`. It reads the associated world's `ChunkStore` through `Store.getExternalData()` and samples four horizontal neighbouring cells using Hytale's `SectionReader`.

- The sampler recognizes the base-game `Fluid_Water` asset.
- It reads only cells whose storage is already in memory; it never forces chunk loads.
- It reads the fluid ID and fluid level from the four cardinal neighbours.
- The estimator accepts only an opposing pair of loaded water cells and converts their level difference into a normalized 0.0–1.0 input.
- The world is sampled at most four times per second per waterwheel.
- Equal-level standing water and unloaded neighbours produce zero input.

**Important limitation:** Hytale's documented public fluid reader exposes fluid IDs and levels, while the public API does not expose a direct per-cell velocity vector. This is a conservative fluid-level-gradient proxy, not exact water-speed measurement. Its threshold and output curve require live-server calibration.

## Kinetic network runtime bridge

The runtime bridge discovers machine block entities that touch face-to-face in the six cardinal block directions. It reads only already-loaded positions and is bounded to 256 machine nodes per connected group.

- Networks are scoped to the world's `ChunkStore`.
- A connected group is recalculated at most four times per second.
- Active generators seed a deterministic breadth-first traversal.
- Non-generator machines receive at most one incoming mechanical driver.
- A disabled machine is not traversed, so it interrupts the mechanical chain.
- Unpowered or disconnected machine nodes receive a stopped state.
- Machine-internal transmission profiles are applied when power enters a machine node, regardless of whether the connection is direct contact or a physical shaft route: gear housing 2:1 at 95% efficiency, mechanical press 1:4 at 90%, conveyor 1:1 with direction inversion at 95%. Straight shaft segments and couplings add their own ratio, direction, and efficiency independently.

**Current connection model:** machines can connect by direct face adjacency or through discovered physical shaft segments. Straight shafts transmit along their declared axis; couplings can turn the route between axes. Multi-port machine endpoints are discovered across supported faces, and the shaft adapter creates a deterministic spanning forest so branches do not give a machine duplicate drivers. Configurable gear trains and clutches remain future work. Conveyors transfer one item at a time between immediately adjacent native containers; continuous multi-block belt routing and filtering remain future work. Funnels and tunnels provide passive adjacent-container transfer.

## Power integrity

`SourceStrength` defaults to 0.0. The waterwheel therefore produces no kinetic output until the sampler detects a qualifying loaded water-level gradient. No player-set source strength or unconditional generator output is used.

Invalid time deltas do not advance the runtime. Disabled machines and machines without a valid source stop producing output. The kinetic graph applies speed, torque, load, efficiency, and direction constraints.


## Persistent fluid network runtime

The plugin registers `FrontierFluidStorage` as a ChunkStore component. It is attached to fluid pipes, tanks, mixer/basin ports, spouts, funnels, and the steam boiler/engine ports. Fluid ID, volume, capacity, pressure rating, and enabled state are persisted with each block entity.

`FluidNetworkRuntime` runs after the kinetic graph refresh in the same machine tick system.

- It discovers connected fluid nodes and pump bridges using `SectionReader`.
- It checks `hasStorageInMemory` before reading a block component and never forces unloaded chunks to load.
- Passive fluid ports connect in both directions; the pressure model determines the actual flow direction.
- The pump bridges the two adjacent fluid nodes along its local X axis: local -X is inlet and +X is outlet. The block rotation transforms those ports into world coordinates.
- Pump transfer uses the pump block's current kinetic RPM, torque, powered, and overload state.
- A connected fluid graph refreshes at most every 250 ms, with a 256-node and 512-position discovery bound.
- The runtime rebuilds the graph from persistent block components, advances it, then writes updated fluid volumes back to those components.

The pump model includes visible inlet/outlet collars aligned with the runtime axis. Disabling a machine clears its transient kinetic state immediately; transient network overload also clears when the kinetic graph recovers.

The mixer recipe now declares and consumes one unit of water from its persistent fluid port when a batch starts. A staged reservoir delays the actual fluid mutation until the native item-container update succeeds; the persisted active recipe ID prevents repeat consumption during later ticks.

**Current limitation:** the 100-unit `Frontier_Fluid_Canister` transfers fluid between existing tanks and basin/machine ports, and can collect a full-level vanilla `Fluid_Water` source cell. Partial/flowing source cells are rejected. Tank and basin fluid levels now drive their model animation phase without advancing the mechanical animation loop; a numeric HUD is not yet integrated.


## Verification boundary

Automated tests cover:
- idle output and proportional generator output;
- disabling, input validation, clone-state preservation, and invalid tick deltas;
- water sampling cadence and gradient normalization;
- standing-water rejection, unrelated-fluid rejection, and unloaded-cell safety;
- machine item/model/animation references;
- runtime component profile IDs for all 30 stationary machines.

CI compilation and tests do not establish live-server block placement, real river behavior, chunk-edge behavior, visual machine animation, or actual in-game mechanical coupling. Those require an Hytale server test.


### Foundation first-test chain

The first supported mechanical test route is waterwheel → straight shaft segments → gear housing → straight shaft segments → millstone. The gear housing's 2:1 internal ratio is applied at the machine endpoint, not only in the direct-contact fallback. The press's 1:4 ratio and conveyor direction inversion use the same target-machine transmission profile path. A controlled in-game test is documented in [First Foundation machine test](FIRST_MACHINE_TEST.md).

### Physical shaft discovery

The machine tick now passes the registered shaft component type into the kinetic runtime. For each refresh, the runtime discovers loaded shaft blocks and adjacent machine endpoints, resolves the physical path topology, and adapts those links into directed kinetic connections. It never forces unloaded chunk storage into memory. Shaft discovery currently has a 256-position bound and supports multiple deterministic shaft ports per machine. Direct face-adjacent machine transmission remains the fallback when no physical shaft route is found. This integration is build/test validated only; live server behavior still requires an in-game Hytale test.


## Live machine animation synchronization

`MachineAnimationRuntime` applies Hytale per-block animation speed overrides to the 30 stationary Foundation and Essence machine types.

- Generator blocks use their current generated output RPM; consumers use the RPM delivered by the kinetic graph.
- Each clip's authored full-cycle RPM is derived from its frame duration at 60 FPS (`3600 / durationFrames`).
- The playback multiplier follows live RPM relative to that authored cycle rate.
- Unpowered, disabled, and overloaded machines are paused at speed 0.
- Hytale's `BlockAnimationModule` is called through `World.execute` so the write runs on the world thread outside ECS store write processing.
- The runtime checks that the block supports animation, does not force chunk loads, retries unavailable writes, and bounds its per-world cache.

The current implementation controls playback speed only. It does not yet reverse visual direction, synchronize standalone shafts or vehicles, or trigger passive gates and fluid visuals from individual transfer events.


## Manual hand-crank input

The hand crank is now a player-driven generator rather than an environmental generator.

- Its block exposes a dedicated primary interaction.
- The `UseBlockEvent.Post` event handler resolves the target block's registered `FrontierMachineRuntime` component from the already-loaded chunk section.
- A successful interaction adds a 0.45-second manual-drive pulse. Repeated interactions extend the pulse up to a 1.5-second cap.
- The hand crank produces its catalog-rated 12 RPM and 48 Nm only while that transient input remains active.
- Disabling the machine clears the pulse immediately.
- The pulse timer is transient and is not persisted across restarts.

The event system is attached to the player entity store; block component access remains in the target world's chunk store. The handler never loads an unloaded section.

## Windmill input boundary

The windmill shaft is still not an active generator. The public weather API exposes weather state and visual weather assets, but the verified API surface used here does not provide a wind-speed or wind-direction measurement suitable for a physically grounded rotor input. It remains at zero output until a supported wind/environment measurement is identified. No constant or fabricated wind power is applied.


### Powered pump world-water intake

The fluid runtime supports a rotation-aware pump inlet connected directly to loaded vanilla `Fluid_Water` cells when no Frontier fluid-storage node occupies the inlet. It transfers discrete fluid-level steps into the adjacent outlet storage at the pump catalog flow rate, subject to kinetic power, outlet compatibility, and free capacity. Source fluid is reduced or cleared in the loaded `FluidSection`, and the owning `ChunkSection` is marked for saving. Unloaded chunks are never forced into memory. The initial implementation is water-only.