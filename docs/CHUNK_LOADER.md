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

The recipe is intentionally recorded as a specification until the mod's Workbench crafting UI and recipe registration are implemented. The three non-vanilla materials (Cobalt, Thorium, and Shadoweave Scrap) must be added as Frontier Industries materials before the recipe can be enabled.

## Block asset

The initial block asset is `Machine_Chunk_Loader`. It has an original compact iron-and-essence housing, a pulsing core animation, and the shared Frontier Industries atlas.

## Runtime scope

The block is currently an asset prototype. It does not yet hold chunks loaded. The runtime implementation must use the Hytale 0.8 chunk-column keep-loaded lifecycle, release its keep-loaded reference when the block is disabled or removed, and avoid force-loading arbitrary neighboring chunks. Keep-loaded and ticking are separate Hytale behaviors; the first implementation should therefore promise only residency, not background machine ticking.

The first functional target is the containing chunk only. A wider radius should be considered only after the single-chunk lifecycle is tested on a live server.
