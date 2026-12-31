# Implementation Gap Register

Last audited: 2026-12-30  
Branch: `main`  
Status: engineering audit of repository contents and documented implementation. A passing Gradle build proves compilation and automated tests only; it does not prove that a feature works in a live Hytale world.

## 1. Machine logic — highest priority

### Kinetic power
- [ ] Implement a real wind input for the Windmill Shaft. It currently has a model and animation but deliberately produces no power because no verified wind-speed/direction API has been integrated.
- [ ] Validate the waterwheel gradient sampler against real rivers, waterfalls, flow direction, chunk borders, and varying water levels. It is a proxy, not a velocity measurement.
- [ ] Replace or constrain direct face-adjacency power links with explicit compatible machine ports. The current fallback can approximate a mechanical connection where two machine blocks touch.
- [ ] Complete live testing of shaft axes, couplings, endpoint orientation, branch selection, network split/merge, and machine removal.
- [ ] Add player-visible diagnostics for disconnected networks, insufficient RPM/torque, overload, overspeed, disabled machines, and invalid connections.
- [ ] Add configurable gear trains, clutches, and safe direction controls.
- [ ] Verify kinetic state recalculation and persistence after chunk unload/reload, server restart, block replacement, and simultaneous edits.
- [ ] Add stress tests for large networks, the 256-node discovery limit, multiple generators, conflicting drivers, and cycles.

### Processing machines
- [ ] Expand the current eight-recipe catalog into complete production chains for all supported Foundation machines and Rezonant/ore processing.
- [ ] Implement machine-specific recipes and behavior for Encased Fan; fan currently has no airflow processing.
- [ ] Implement actual Deployer Arm item-use and block-placement behavior; current behavior is a powered container relay.
- [ ] Add a player-facing Robot Arm configuration UI, target selection, and configurable transfer rules; persisted pickup/drop offsets (1–8 blocks) and 32-entry whitelist/blacklist pickup filters are now supported by the runtime.
- [ ] Add Mechanical Crafting Grid recipe selection and a broader recipe catalog; currently only the initial gear assembly is implemented.
- [ ] Add processing state/status feedback and configuration UI (idle, running, missing input, missing fluid, insufficient power, blocked output, disabled, overloaded).
- [ ] Define and test behavior when a saved active recipe is removed, disabled, or changed by a later mod version. An active recipe ID absent from the available catalog currently cannot resume automatically.
- [ ] Verify native inventory slot semantics, item max-stack lookup, transaction rollback, and output insertion under real Hytale inventories.
- [ ] Add by-products, recipe filters, multiple input/output slots, and server-configurable processing rates.
- [ ] Add machine-specific interaction, sound, particles, and completion feedback only after functional behavior is stable.

### Item logistics
- [ ] Replace one-item adjacent-container transfers with stack-aware throughput and explicit route topology.
- [ ] Integrate `ConveyorRouteGraph` and `ConveyorPortTopology` with native world discovery, runtime graph invalidation, endpoint discovery, and graph-based item transfer. The bounded planner, immutable loaded-only snapshot builder, directional port matcher, corner links, multi-output splitter topology, strict null-free loaded-node snapshots and endpoint validation, and caller-owned success-gated round-robin output selection are implemented and unit-tested. `ConveyorPortLayoutResolver` maps the verified `RotationTuple` API and live kinetic direction to cardinal conveyor input/output faces; `ConveyorNetworkSnapshot` composes captured descriptors into a deterministic immutable directed graph. `ConveyorWorldDiscovery` now provides explicit bounded (256-node) breadth-first discovery from an origin conveyor, reads only already-resident block positions, captures native rotation/kinetic direction, rejects coordinate overflow, and composes an immutable directed snapshot. It is not yet invoked by the server tick and has no graph cache, block-change/chunk lifecycle invalidation, or graph-based item transfer. Discovery now marks every neighboring coordinate visited before checking residency/type, preventing repeated checks of loaded non-conveyor positions reached from multiple belts; already-resident neighbor holders are read only once per discovery visit. Splitter cursor persistence in `MachineRuntimeComponent`, coordinate-canonicalized output selection, duplicate-edge normalization, null-node rejection, success-gated cursor advancement, destination-aware transfer-result validation, and cursor reset when the output snapshot is null or empty are implemented and unit-tested, but are not yet connected to graph-based world transfer.
- [ ] Add player-facing filters and route-selection controls to Funnels and Tunnels; persisted filters and successful-transfer round-robin output arbitration are implemented; persisted 32-entry whitelist/blacklist filters, independent insertion/extraction toggles, and two bounded endpoints per side (1–8 blocks) with persisted round-robin output fairness are now supported by the runtime.
- [ ] Add Robot Arm player-facing pickup/drop and filter configuration; add Deployer item-use targets.
- [ ] Handle blocked outputs, full inventories, invalid containers, chunk boundaries, unloaded targets, and machine removal without item loss or duplication. Robot Arm offset and adjacent logistics endpoint coordinate overflow are now explicitly rejected; full world-boundary/live-server coverage remains pending.
- [ ] Verify concurrent transfers and item conservation on a multiplayer server.
- [ ] Add visible transport state and configuration controls.

### Fluids and steam
- [ ] Complete pressure, flow-rate, backflow, and directional-valve behavior for all pipe networks.
- [ ] Connect every supported fluid machine port to the common network; validate mixer/basin, tank, pump, spout, boiler, and machine-to-machine paths.
- [ ] Replace direct boiler-to-engine adjacency with a validated steam-pipe route.
- [ ] Validate steam state persistence and safe recovery through chunk unload/reload, server restart, block break, and network split/merge.
- [ ] Test transactional item/fuel/water consumption against native inventory and fluid storage under failure.
- [ ] Add partial/flowing water source handling where the Hytale API permits it; the canister's current world-water collection is restricted to full-level source cells.
- [ ] Add pressure/status UI, fluid amount readout, and safe shutdown/overpressure feedback.
- [ ] Calibrate flow and steam conversion on a live server; automated domain tests do not establish in-game balance.

### Animation and interaction
- [ ] Verify all 30 stationary machines in-game: animation targets, pivots, speed, clipping, and idle/running/blocked states.
- [ ] Reverse visual rotation where mechanical direction is reversed; current animation runtime controls playback speed only.
- [ ] Synchronize standalone shafts, moving logistics parts, vehicles, and fluid transfer visuals with actual state.
- [ ] Add machine configuration/status UI and interaction controls.
- [ ] Confirm world-thread scheduling, cache cleanup, and retry behavior during chunk unload and server shutdown.

## 2. Resources and progression
- [ ] Complete the requested Rezonant resource chain: distinct ore generation that does not replace Copper, Copper-like frequency/height, 1–5 raw drops, powder processing, recipes, and progression integration.
- [ ] Implement the remaining planned custom ores: Nickel, Aetherium, and Volcanic Iron, each with block/item/texture/drop/biome/depth/recipe/localization/tests.
- [ ] Rebuild custom ore textures from the verified vanilla Silver template, preserving stone pixels, dimensions, UVs, and crisp pixel edges. The verified source texture is not currently in the repository.
- [ ] Verify Zinc texture and ore registration against the actual installed Hytale asset set.
- [ ] Add world-generation registrations only after exact target-version Hytale APIs and asset schemas are verified.
- [ ] Add ore-specific processing chains and balance their availability against exploration.
- [ ] Keep vanilla Copper, Silver, Cobalt, Void Essence, and other existing resources vanilla-owned; do not register duplicates.
- [ ] Implement research points, discoveries, blueprint fragments, unlock prerequisites, persistence, and multiplayer-safe unlock ownership.
- [ ] Connect Essence Grinder/Dismantler, Flame Enchanter, Flame Forge, and Essence Printing Press to actual recipes and progression. Their models/items alone are not functional machines.
- [ ] Reuse the vanilla Void Essence item in recipes; never add a duplicate Frontier Void Essence.

## 3. Exploration and world content
- [ ] Convert the Abandoned Field Workshop, Derelict Processing Plant, Foundry Complex, and Kobold Breachhold designs into validated Hytale structure assets and world-generation registrations.
- [ ] Implement deterministic placement, biome filters, spacing, terrain checks, chunk-safe placement, collision, and structure persistence.
- [ ] Finish structure block palettes, interiors, loot containers, blueprint rewards, and non-renewable loot rules.
- [ ] Wire Rivetback model/texture/animation and combat policy into the native NPC definition, spawn system, navigation, damage, loot, and despawn lifecycle.
- [ ] Reuse vanilla Kobold entities and supported variants; do not create a duplicate Kobold species.
- [ ] Add multiplayer encounter caps, safe spawn distances, settlement exclusion, and chunk-boundary behavior.
- [ ] Verify every structure and NPC in a live Hytale server; current design documents and isolated asset tests do not prove world spawning.

## 4. Vehicles and transport
- [ ] Implement vehicle spawning, ownership, controls, movement, collision, passenger handling, cargo, fuel/energy, persistence, and multiplayer synchronization.
- [ ] Connect vehicle movement and animation to actual physics/state rather than static model assets.
- [ ] Validate biplane, airship, pedal glider, quadrotor, watercraft, and off-road vehicle in-game.
- [ ] Add the requested jetpack as a complete balanced item/utility feature with verified Hytale movement hooks, fuel/energy rules, cooldowns, effects, and multiplayer synchronization.
- [ ] Add safe dismount/recovery and cleanup when vehicles or their chunks unload.

## 5. Storage, workbench, and quality-of-life
- [ ] Complete Frontier Workbench research/blueprint gates, recipe balance, and live multiplayer crafting verification.
- [ ] Add the requested simple shulker-style storage box: recipe of 1 chest + 10 any stone + 10 plant fiber + 2 any crystal block; 4×9 slots; validate persistence, nested-storage prevention, item conservation, and multiplayer access.
- [ ] Add machine/vehicle inventory access permissions and protection against unauthorized extraction.
- [ ] Verify all registered item definitions, recipes, icons, block models, animations, texture references, localization, and case-sensitive paths against the target Hytale version.
- [ ] Complete localization and player-facing help/tooltips for every item, machine, recipe, resource, and interaction.

## 6. Economy and settlements
- [ ] Complete auction house listings, expiry, fees, search, purchase transactions, and offline seller handling.
- [ ] Implement player-owned shops, buy/sell orders, stock, pricing, and access permissions.
- [ ] Implement jobs/rewards for gathering, exploration, manufacturing, and trading.
- [ ] Add wealth leaderboard and configurable taxes, fees, currency sinks, transfer limits, and anti-inflation safeguards.
- [ ] Add settlement ownership, shared warehouses, machine permissions, route permissions, and team access.
- [ ] Test concurrent transactions, duplicate requests, disconnects, persistence, exploit resistance, and multiplayer permissions.
- [ ] Add player-facing economy and settlement interfaces; current balances/transfers/commands do not constitute the full planned economy.

## 7. Build, release, and compatibility
- [ ] Verify the latest CI runs after the kinetic processing overload guard and its regression test.
- [ ] Resolve any CI failures before starting the next large runtime slice.
- [ ] Run the complete mod on the target Hytale pre-release server and record exact tested game/API version.
- [ ] Validate install, load, world join, block placement/break, restart, and clean uninstall.
- [ ] Complete CurseForge upload using the configured project ID and GitHub Actions secret; successful workflow upload must be confirmed before claiming submission.
- [ ] Confirm CurseForge moderation and public listing; a successful API upload is not equivalent to public release.
- [ ] Add release artifacts, changelog, versioning, compatibility notes, and reproducible build instructions.
- [ ] Select and add a project license; the README currently states that no license has been selected.
- [ ] Add automated dependency/API compatibility checks and document unsupported Hytale versions.

## 8. Explicitly deferred or not yet implemented
- Sheep breeding and reusable animal breeding framework (deferred until the machine/assets pass is complete).
- Advanced aircraft variants and additional civilian vehicles beyond the current catalog.
- Full research UI and technology tree.
- Full settlement construction and shared factory management.
- Complete economy UI and server administration/configuration screens.
- Full machine sound/particle/visual polish.
- Final balance pass and live performance profiling.

## 9. Verification rules
- **Implemented in code** means source and tests exist.
- **Build-verified** means the relevant GitHub Actions build completed successfully.
- **Asset-verified** means automated references/geometry checks pass; it does not prove visual correctness in-game.
- **Live-server verified** means the feature was exercised on the stated Hytale server version.
- **Released** means the package was uploaded, accepted by CurseForge moderation, and is publicly visible.

Do not upgrade a status beyond the evidence available.
