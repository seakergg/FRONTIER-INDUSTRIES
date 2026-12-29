# Fluid Network Core

## Scope

The fluid network is a deterministic Java domain engine for the Foundation fluid machines. It models tanks, pipes, machine ports, passive pressure flow, and mechanically powered pumps. It is independent of Hytale world APIs so its conservation and capacity rules can be tested without loading a server.

## Nodes

Every node has:
- a unique ID and kind (`TANK`, `PIPE`, or `MACHINE_PORT`);
- a finite storage capacity;
- a maximum pressure rating;
- at most one fluid type at a time;
- a current volume and fill ratio.

Filling a node clamps to free capacity. A different fluid cannot be added to a non-empty node. Draining the wrong fluid returns zero rather than silently mixing or replacing contents.

## Connections and flow

Connections are directed and have a maximum flow rate and pressure loss.

- Passive connections flow only when source pressure exceeds target pressure plus line loss.
- Pumped connections require a valid powered kinetic state that meets minimum RPM and torque.
- Pump pressure and efficiency are applied before calculating the available flow.
- The effective transfer is bounded by source volume, target free capacity, connection flow rate, pump flow rate, and the tick duration.
- The network calculates every transfer from a single start-of-tick snapshot. Fluid received during a tick cannot be forwarded again until the next tick.
- Incoming fluids are tracked per target during the tick; different fluids cannot enter the same empty node in one update.
- Connections are processed in stable ID order for deterministic results.
- Tick delta is capped at one second to avoid large catch-up transfers after server pauses.

The pressure model is intentionally simple: pressure is proportional to the node's fill ratio and its configured maximum pressure. It is a gameplay model, not a real-world fluid engineering simulator.

## Initial machine ratings

| Component | Capacity | Max pressure |
|---|---:|---:|
| Standard pipe | 25 units | 60 |
| Tank | 1,000 units | 40 |
| Mechanical pump | 20 units/s | 50 |
| Pump efficiency | — | 90% |

The mechanical pump requires at least 8 RPM and 10 Nm. These are initial gameplay ratings and will need balancing after the in-game network adapter is connected.

## Verification boundary

Unit tests cover powered and unpowered pumps, RPM/torque gating, passive pressure flow, pressure loss, capacity clamping, fluid mixing prevention, deterministic multiple-input handling, parallel source limits, mass conservation, invalid definitions, and node removal.

This PR contains the domain core only. It does not yet discover placed pipe/tank/pump blocks, persist fluid volumes in Hytale block entities, or connect fluid output to machine recipes. Those are the next runtime integration tasks.
