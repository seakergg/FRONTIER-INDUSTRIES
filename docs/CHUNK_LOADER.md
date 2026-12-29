# Chunk Loader

## Recipe specification

The intended Frontier Workbench recipe is:

| Ingredient | Quantity |
|---|---:|
| Void Essence | 5 |
| Cobalt | 1 |
| Thorium | 1 |
| Shadoweave Scrap | 2 |
| Any stone block | 10 |
| Life Essence | 1 |
| Fire Essence | 1 |
| Ice Essence | 1 |

The recipe remains a specification until the mod's Workbench crafting UI and recipe registration are implemented. Cobalt, Thorium, and Shadoweave Scrap must exist as registered materials before the recipe can be enabled.

## Block asset

The block asset is `Machine_Chunk_Loader`. It has an original compact iron-and-essence housing, a pulsing core animation, and the shared Frontier Industries atlas.

## Runtime behavior

The first runtime implementation targets only the column containing the placed loader:

- An enabled loader acquires one reference-counted keep-loaded lease on its already-loaded `WorldChunk`.
- Repeated machine ticks do not increment the reference count again.
- Disabling the loader, breaking it as a player, or shutting down the plugin releases its lease.
- Multiple loaders in the same column hold independent leases; removing one does not release the others.
- The runtime uses the 0.9.0 `WorldChunk.addKeepLoaded()` / `removeKeepLoaded()` lifecycle and a loaded-only chunk lookup. It never requests, generates, or force-loads a column.
- No neighboring columns are held.

## Important boundaries

Keep-loaded means column residency only. It does **not** promise background machine ticking, and the 0.9 chunk API allows sections to unload independently of their column. The first implementation therefore does not claim that every machine in the column continues processing without players nearby.

The block must be live-tested on the Hytale 0.9.0 pre-release server for placement, break, disable, restart, and multiple-loader reference-count behavior. The recipe is still not craftable until Workbench recipe execution and the missing material assets are implemented.
