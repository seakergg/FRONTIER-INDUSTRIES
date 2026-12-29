# Fluid Network Runtime

## Persistent block storage

The server registers the `FrontierFluidStorage` ChunkStore component. It stores:
- node kind: `TANK`, `PIPE`, or `MACHINE_PORT`;
- fluid ID and volume;
- capacity and maximum pressure;
- enabled state.

It is attached to the fluid pipe, tank, mixer, basin, spout, funnel, steam boiler, and steam engine. The component is the persisted source of truth; the runtime reconstructs the connected graph from loaded block entities and writes the resulting volume back to those components.

## Loaded-world discovery

`FluidNetworkRuntime` is invoked from `MachineRuntimeSystem` after the kinetic graph refresh.

- It starts from each ticking machine block and discovers connected fluid nodes and pump bridges.
- It uses `SectionReader.hasStorageInMemory` before reading a block component, so it does not force unloaded chunks to load.
- Passive pipe/tank/machine-port neighbors receive directed links in both directions; pressure decides which direction actually flows.
- A mechanical pump bridges the two fluid nodes on its local X axis. Local -X is the inlet and +X is the outlet; the block rotation transforms that axis into world space.
- Pump flow is gated by the pump block's live kinetic state, minimum RPM, minimum torque, and overload state.
- A connected graph is refreshed at most every 250 ms, capped at 256 fluid nodes and 512 visited block positions.
- Fluid volume is reconstructed from persistent components each refresh, ticked, and written back. Unloaded chunks are not scanned.

The pump model now has visible inlet and outlet collars on the same local X axis used by the runtime.

## Flow rules

Connections are directed and have a maximum flow rate and pressure loss.

- Passive connections flow only when source pressure exceeds target pressure plus line loss.
- Pumped connections require a valid powered kinetic state that meets minimum RPM and torque.
- Pump pressure and efficiency are applied before calculating the available flow.
- Transfers are bounded by source volume, target free capacity, connection flow rate, pump flow rate, and elapsed time.
- Each update calculates transfers from a single start-of-tick snapshot. Fluid received during a tick cannot be forwarded again until the next tick.
- A node cannot contain multiple fluid types. Different incoming fluids cannot enter the same empty node in one update.
- Connections are processed in stable ID order.
- Tick delta is capped at one second to avoid catch-up transfers after server pauses.

The pressure model is intentionally simple: pressure is proportional to the node's fill ratio and its configured maximum pressure. It is a gameplay model, not a real-world fluid engineering simulator.

## Initial machine ratings

| Component | Capacity | Max pressure |
|---|---:|---:|
| Standard pipe | 25 units | 60 |
| Tank | 1,000 units | 40 |
| Mechanical pump | 20 units/s | 50 |
| Pump efficiency | — | 90% |

The mechanical pump requires at least 8 RPM and 10 Nm. These are initial gameplay ratings and will need balancing after server testing.

## Remaining integration

The fluid network now persists and transfers volumes between loaded fluid blocks. The mixer recipe declares one unit of `Fluid_Water` as a typed fluid input and consumes it once at batch start. The active recipe state is persisted, so power pauses and output-full waits do not consume additional fluid. Player-facing tank fill/drain interactions and a fluid-level display are still not implemented.

## Verification boundary

Unit tests cover powered and unpowered pumps, RPM/torque gating, passive pressure flow, pressure loss, capacity clamping, fluid mixing prevention, deterministic multiple-input handling, parallel source limits, mass conservation, invalid definitions, node removal, storage component persistence, and pump port orientation.

A live Hytale 0.8.3 server test is still required to verify placed-block discovery, actual block rotations, chunk save/reload behavior, and player interaction.


## Direct storage transfer API

`FluidStorageComponent` now exposes bounded server-side `fill(fluidId, amount)` and `drain(amount)` operations.

- Filling an empty node assigns its fluid ID.
- Filling a node already containing another fluid is rejected; fluids cannot be mixed.
- Accepted fill volume is clamped to the remaining capacity and the method returns the actual accepted amount.
- Draining is clamped to the current volume and returns the actual drained amount.
- Emptying a node clears its fluid ID, allowing a different fluid to be stored afterward.
- Disabled, invalid, non-finite, zero, or negative transfer requests do not change storage.

These are server-side storage primitives with unit coverage. They do not yet constitute player-facing bucket/canister interactions or a fluid-level UI; those still require an inventory-safe interaction layer.


## Player fluid canister

The reusable `Frontier_Fluid_Canister` item now transfers fluid to and from tanks and industrial basins through the block `Use` interaction.

- The canister holds up to 100 fluid units and stores its fluid ID and volume in item-stack metadata.
- Using an empty canister on a non-empty tank or basin drains up to 100 units into the canister.
- Using an empty canister on a full-level vanilla `Water_Source` or `Lava_Source` cell collects 100 units. Partial/flowing cells are rejected. The canister stores the corresponding item identity (`Fluid_Water` or `Fluid_Lava`), while world reads/writes use the distinct source-fluid asset IDs.
- Using a filled canister on compatible storage transfers as much as the destination can accept.
- A storage block containing a different fluid rejects the transfer; no fluid mixing occurs.
- Partial transfers preserve the remaining canister volume. Fully emptied canisters clear their fluid ID and can be reused.
- The active hotbar stack is updated with a native item-container transaction. Storage changes are committed only after the inventory update succeeds; unexpected transfer mismatches roll the item stack back.
- The interaction reads only already-loaded target block storage and does not force chunk loads.

The current interaction exposes transfer behavior, not a dedicated fluid-level screen. Tank storage now drives a moving sight-glass marker, and the industrial basin drives a liquid-surface height marker. These are world-model visuals; a polished numeric HUD remains separate presentation work.


The canister now has a dedicated original prop model with a forged-metal body, bronze cap/handle details, a turquoise sight-glass panel, and a small stamped label plate. It uses the shared six-material industrial atlas; the item now also has a dedicated transparent 32×32 pixel-art icon with sharp pixel edges.


## Essence fluid identities

The first six non-placeable Frontier essence fluids are defined in FrontierEssenceCatalog and Server/Item/Block/Fluids/. They use DrawType: None, so they are intended for tanks, pipes, recipes, and canister transfer rather than world placement. See docs/STAMINA_AND_ESSENCE.md for the typed IDs and current integration boundary.


## Powered pump intake from world water and lava

A mechanical pump can draw from a vanilla `Water_Source` or `Lava_Source` cell at its local inlet when no Frontier fluid-storage node occupies that inlet. The pump resolves the world-fluid asset through `WorldFluidSourceCatalog` and stores the result under the matching canister/tank identity (`Fluid_Water` or `Fluid_Lava`). The pump must be enabled, powered, and meet the catalog RPM/torque threshold. The outlet must connect directly to an enabled Frontier fluid-storage block with compatible fluid and free capacity.

- Intake follows the pump's rotation-aware local `-X` inlet and `+X` outlet.
- The pump consumes discrete fluid-level steps from loaded water or lava cells and transfers the matching volume into its adjacent outlet storage.
- An outlet containing a different fluid rejects intake; an empty outlet adopts the source fluid identity. Water and lava are never mixed.
- Flow credit accumulates at the catalog pump flow rate, so the pump does not extract a whole cell instantaneously.
- Partial water and lava cells are supported; each successful transfer reduces the source cell's level, and an emptied cell is cleared.
- The fluid section's changed-position tracking is retained and its owning chunk section is marked for saving.
- The runtime never forces unloaded chunks to load. A full or incompatible outlet, missing source cell, or insufficient pump power stops intake.

Vanilla water and lava are both supported as source inputs. A complete horizontal 2×2 pool of full source cells is not depleted by pump intake; ordinary incomplete or flowing source cells are depleted by the transferred amount. Essence fluids remain storage-only and are not treated as world source blocks.

## Powered spout output

The spout maps stored `Fluid_Water` and `Fluid_Lava` to the vanilla `Water_Source` and `Lava_Source` world-fluid assets, then dispenses one stored volume unit into the adjacent loaded world cell every 0.25 seconds while enabled and kinetically powered. Its local +X outlet follows block rotation. Output starts in an empty cell or raises a cell containing the same fluid by one level; it never mixes different fluid IDs or overwrites a full cell. Storage is debited only when the world fluid update succeeds, and the changed chunk section is marked for saving.

The runtime does not force-load chunks. The target section must already be loaded. Output is a discrete one-level transfer, not a continuous stream. Essence fluids remain storage/recipe fluids and are deliberately excluded from world dispensing. Live Hytale 0.8.3 server testing is still required for fluid rendering, rotation conventions, and world-save behavior.


## Infinite 2×2 water and lava sources

A complete horizontal 2×2 square of four full-level vanilla `Water_Source` cells or four full-level vanilla `Lava_Source` cells is treated as an infinite source pool by the Frontier canister and pump intake. Collecting from one of those four cells transfers fluid to storage without clearing the world source cell. Mixed-fluid squares, flowing cells, incomplete squares, and unloaded cells do not qualify. Water and lava are checked independently; the mod does not create source blocks from empty space.

The spout maps stored `Fluid_Water` and `Fluid_Lava` to the corresponding vanilla world source assets. Essence fluids remain excluded from world placement.


## Vanilla wooden bucket and infinite water

The vanilla wooden bucket (Container_Bucket) now has a dedicated pre-interaction safeguard for complete 2×2 water pools. When the player fills it from one of the four full Water_Source cells, the runtime applies the native Filled_Water item state and cancels the vanilla source-removal interaction. This preserves the pool while retaining the game's normal filled-bucket item behavior.

This extension is intentionally limited to the wooden bucket's native water interaction. It does not add lava support to the vanilla wooden bucket, alter ancient decorative buckets, or change ordinary collection from incomplete/flowing water sources. The Frontier canister remains the supported container for both water and lava 2×2 pools. Live Hytale 0.9.0 pre-release verification is still required.
