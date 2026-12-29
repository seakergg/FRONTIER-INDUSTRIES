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

The fluid network now persists and transfers volumes between loaded fluid blocks. The mixer recipe still consumes the current `Fluid_Water` item entry; the next processing integration step is to make the mixer consume water volume from its `MACHINE_PORT` node instead of requiring a water item in its item container. Player-facing tank fill/drain interactions and a fluid-level display are also not implemented yet.

## Verification boundary

Unit tests cover powered and unpowered pumps, RPM/torque gating, passive pressure flow, pressure loss, capacity clamping, fluid mixing prevention, deterministic multiple-input handling, parallel source limits, mass conservation, invalid definitions, node removal, storage component persistence, and pump port orientation.

A live Hytale 0.8.3 server test is still required to verify placed-block discovery, actual block rotations, chunk save/reload behavior, and player interaction.
