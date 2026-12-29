# Shaft Topology Core

## Scope

`KineticShaftTopology` resolves machine-to-machine paths through standalone shaft segments and directional couplings. It is independent of Hytale world APIs.

## Connection rules

- Straight shafts transmit only along their declared X, Y, or Z axis.
- Straight shafts use a fixed 1:1 ratio, no direction inversion, and 99% modeled efficiency.
- Couplings may turn a run onto another axis and apply a ratio in (0, 16], direction inversion, and efficiency in (0, 1].
- Ratios multiply along a path; direction inversion composes by XOR; efficiency multiplies across every segment.
- A machine may expose one port per axis (X, Y, Z), allowing up to three independently addressable shaft directions at the same block position.
- A machine ID must always resolve to one world position. Duplicate machine/axis ports are rejected.
- The first deterministic path between a pair of machines is retained; the kinetic adapter later selects a generator-rooted spanning forest to avoid multiple drivers.
- Topology is bounded to 4,096 shaft segments in the domain resolver and 256 visited loaded-world positions in runtime discovery.

## Runtime integration

The loaded-world discovery bridge scans only block positions whose chunk storage is already in memory. It reads `FrontierShaftSegment` components and resolves physical shaft routes without requesting chunk loads. Straight shafts follow their declared axis; couplings permit axis changes.

The runtime now discovers all adjacent shaft axes for a machine instead of selecting only one. The topology layer accepts multiple ports for the same machine at the same position, while still rejecting duplicate axis ports and machine IDs mapped to different positions.

## Verification boundary

Automated tests cover straight runs, multiple machine ports, disconnected axes, axis-changing couplings, ratio/direction/efficiency composition, invalid and duplicate topology, and path breakage. These tests validate domain behavior. They do not prove live Hytale placement orientation, world persistence under server restart, or in-game animation. Those require a running Hytale server test.
