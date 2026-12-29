# Shaft Topology Core

## Scope

`KineticShaftTopology` is the server-agnostic topology layer for the next mechanical-network stage. It resolves machine-to-machine paths through standalone shaft segments and directional couplings without loading or querying world chunks.

## Connection rules

- A straight shaft transmits only along its declared X, Y, or Z axis.
- A straight shaft has a fixed 1:1 ratio, no direction inversion, and 99% modeled efficiency.
- A coupling can join shafts on different axes.
- A coupling may apply a fixed ratio in the range (0, 16], direction inversion, and efficiency in the range (0, 1].
- Ratios multiply along the path; direction inversion composes by XOR; efficiency multiplies across every segment.
- A path is resolved deterministically. The first shortest path discovered between a sorted pair of machine ports is retained.
- Duplicate segment positions, duplicate machine IDs, overlapping machine ports, invalid ratios, and invalid efficiencies are rejected.
- Topology is bounded to 4,096 shaft segments per resolver instance.

## Runtime integration boundary

This resolver is intentionally independent of Hytale's world API. `KineticShaftNetworkAdapter` now converts resolved undirected machine links into a deterministic generator-rooted spanning forest for `KineticNetwork`. It reverses transmission ratios when power travels from the lexicographically larger endpoint, composes direction inversion, and prevents downstream branches from receiving multiple drivers. The adapter is covered by domain tests, including branch/cycle handling and disconnected machines. It is not yet called by `KineticNetworkRuntime`: shaft block discovery, persistent orientation, and the block-state orientation contract still need to be implemented. The existing face-adjacent machine network remains the active in-game runtime path.

## Verification

Automated tests cover straight runs, disconnected axes, axis-changing couplings, ratio and direction composition, efficiency accumulation, invalid/duplicate topology, and immediate path breakage after segment removal. These tests validate the deterministic topology model, not live Hytale block placement or animation.


## Physical shaft component assets

The first physical shaft asset pass adds three axis-specific straight shaft blocks (X, Y, Z) and one three-axis coupling hub. Each has an original .blockymodel, a static animation resource, a dedicated item definition, and English localization. The models use the existing industrial atlas and hard-edged forged-metal geometry.

These are currently **placeable visual assets only**. They are not yet registered as persistent shaft block entities, do not store placed orientation in the world, and are not yet discovered by the runtime. The tested KineticShaftTopology and KineticShaftNetworkAdapter remain domain-side foundations until the Hytale block-state/orientation API is integrated and verified.


## Persistent shaft block metadata

The shaft X/Y/Z and three-axis coupling item definitions now create block entities carrying the registered `FrontierShaftSegment` ChunkStore component. The component persists kind, nominal axis, transmission ratio, direction inversion, and modeled efficiency. Straight shafts are constrained to 1:1, non-reversing transmission; the coupling is represented as an axis-changing hub with a neutral 1:1 default profile. Component cloning preserves all persisted fields.

This stage registers and attaches the metadata component and validates the item declarations in automated tests. It does **not** yet discover shaft blocks in the live world or feed them into `KineticShaftTopology`. Placement-facing/orientation behavior and end-to-end network discovery remain separate follow-up work; no live-server behavior is claimed.


## Loaded-world discovery bridge

The runtime now walks only block positions whose chunk storage is already in memory. It reads registered `FrontierShaftSegment` components, builds the server-agnostic `KineticShaftTopology`, resolves machine endpoints, and passes the resulting links through `KineticShaftNetworkAdapter` into the kinetic graph. Straight segments continue only on their declared X/Y/Z axis; a coupling can turn the route onto another axis. Discovery is capped at 256 visited positions and does not request chunk loads.

Current boundary: each machine contributes one deterministic shaft port, chosen from its adjacent shaft blocks. Multiple independently addressable machine ports, shaft placement-facing updates, and live Hytale server validation remain outstanding. If a shaft path is found, the runtime uses that path graph for the discovered machine group; the direct face-adjacency fallback remains for groups without shaft links.
