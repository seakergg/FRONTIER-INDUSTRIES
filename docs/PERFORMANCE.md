# Performance and compatibility

FRONTIER INDUSTRIES must remain lightweight on both local worlds and dedicated servers. Performance work must preserve gameplay results, item/fluid conservation, machine timing, and vanilla simulation behavior.

## Built-in optimizations

The current runtime already uses bounded, rate-limited work:

- Kinetic network discovery refreshes at most four times per second per connected group and is capped at 256 machine nodes.
- Fluid network discovery refreshes at most four times per second, with caps of 256 fluid nodes, 512 visited positions, and 64 pumps.
- World readers inspect loaded storage only. Network discovery and logistics must never force-load chunks.
- Conveyor, robot-arm, funnel, and tunnel transfers are cadence-limited to four attempts per second per block.
- Machine animation writes are rate-limited and coalesced while an update is pending. Per-world tracking is bounded.
- Fluid-level visual updates are rate-limited, coalesced, and bounded per world.
- Machine processing reuses one stateless engine instance instead of allocating an engine for every processing block tick.
- Recipe lookups are precomputed into immutable machine and ID maps. The machine tick path no longer streams, filters, and allocates a new recipe list on each lookup.

These are bounded-work safeguards, not a measured FPS/TPS guarantee. CI tests verify deterministic logic and asset integrity; only profiling on a live Hytale server can establish real performance gains.

## External optimization mods

### HyFine

- Source: https://github.com/Temxs27/HyFine
- CurseForge: https://www.curseforge.com/hytale/mods/hyfine
- License: MIT (retain the original copyright and license notice if any source is redistributed).
- HyFine adjusts server/world settings, simulation controls, chunk save/unload policies, per-player view distance, and visual effects.

HyFine is **not bundled or shaded into FRONTIER INDUSTRIES**. Its server-wide simulation and chunk policies overlap with machine ticking and the Chunk Loader. In particular, a preset that disables block ticking or changes chunk unloading can change how industrial machines behave. Treat it as a separate optional server mod and verify the chosen preset with the exact Hytale build and mod set.

### Hypertale

- Source: https://github.com/Fox2Code/Hypertale
- License: MIT.
- Hypertale applies server-side bytecode optimizations and provides additional APIs. Its regular mode aims to preserve standard API behavior; its aggressive mode may change API semantics.

FRONTIER INDUSTRIES does not compile against or bundle Hypertale. The mod must continue to work on the standard Hytale API. Do not call Hypertale-only methods unless a future, isolated compatibility adapter is added and tested.

## Compatibility rules

1. Never require an optimization mod for the core gameplay systems.
2. Do not alter global TPS, disable vanilla simulation, or silently change player view distance from this mod.
3. Do not duplicate global optimization work already performed by another plugin.
4. Keep Chunk Loader residency behavior explicit and independent of whether a chunk is actively ticking.
5. Prefer bounded queues, loaded-chunk checks, immutable lookup tables, coalesced world writes, and measured cadence limits.
6. Profile before adding more caches or background threads; avoid retaining world/chunk references beyond their lifecycle.
7. Test with no optimizer, HyFine alone, and Hypertale regular mode separately before documenting compatibility. Aggressive bytecode modes require separate validation.

## Next profiling targets

- Measure machine tick cost with 1, 25, 100, and 250 placed machines.
- Measure kinetic/fluid graph refresh cost and allocation rate for sparse and dense networks.
- Measure item transfer and animation write counts under load.
- Track queue/cache sizes and ensure they return to baseline after world unload.
- Only introduce adaptive throttling when profiling shows a bottleneck and tests prove that processing, fluids, and machine power remain deterministic.
