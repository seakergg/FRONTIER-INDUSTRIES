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

This resolver is intentionally independent of Hytale's world API. It does not yet discover shaft block entities, persist their orientation, or inject the returned links into the live `KineticNetworkRuntime`. Those steps require dedicated shaft/coupling block definitions and confirmation of their block-state orientation contract. The existing face-adjacent machine network remains the active runtime path until that integration is completed.

## Verification

Automated tests cover straight runs, disconnected axes, axis-changing couplings, ratio and direction composition, efficiency accumulation, invalid/duplicate topology, and immediate path breakage after segment removal. These tests validate the deterministic topology model, not live Hytale block placement or animation.
