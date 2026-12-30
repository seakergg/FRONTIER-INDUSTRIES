# Rezonant resource and Crystal Container

## Rezonant resource identity

Rezonant is an original Frontier Industries resource, separate from Zinc. Zinc keeps its own `Ore_Zinc` / `Ore_Zinc_Stone` assets, green-tinted texture, drops and progression. Rezonant uses its own `Ore_Rezonant` / `Ore_Rezonant_Stone` assets, dedicated dark steel-grey texture, drops and progression. Do not reuse Zinc's texture, item IDs, stone-block asset or drop configuration.

The ore texture is a dedicated 32×32 pixel-art asset. It uses a Silver-inspired sparse ore treatment with dark steel/lead-grey stone and restrained blue-grey metallic flecks. It is not a recolored Zinc asset and avoids bright blue, cyan and turquoise. The block uses the shared vanilla large-ore model while retaining its own texture, item identity, particle color and drop table.

## Rezonant drops and processing

A mined Rezonant ore block is configured to drop 1–5 `Frontier_Rezonant_Raw` using the native inclusive `QuantityMin` / `QuantityMax` item quantity fields, plus one `Rock_Stone_Cobble`. Automated tests validate the asset fields and dedicated PNG dimensions/identity. Runtime drop distribution still needs an in-game 0.9.0 test.

| Machine | Input | Output | Duration | Minimum power |
|---|---|---|---:|---:|
| Crushing Wheels | 1 Raw Rezonant | 2 Rezonant Powder | 5 s | 10 RPM / 14 Nm |
| Millstone | 2 Raw Rezonant | 3 Rezonant Powder | 7 s | 8 RPM / 10 Nm |

Both recipes use the existing server-authoritative machine processing pipeline. Runtime power pauses, output blocking and save/reload still need in-game validation.

## Copper-independent world generation

Rezonant must never replace Copper, inherit Copper's generation asset, edit Copper's generation entries, or share Copper's placement mask. It must use independent Rezonant-owned worldgen assets and preserve Copper unchanged.

The official Hytale pre-release 0.9.0-pre.2 asset reference confirms two separate generator systems:
- Typed WorldGen V1 assets such as `Server/WorldGen/Layers/*.json`. A static layer has ordered block entries and absolute `Min` / `Max` Y bounds. This is a vertical layer/strata mechanism, not by itself a Copper-equivalent ore-vein placement system.
- HytaleGenerator assets such as `Server/HytaleGenerator/Props/*.json`, `PropDistributions/*.json`, `Assignments/*.json` and `Density/*.json`. A `Density` prop has a density input, material selector and 3D bounds. A `VerticalBound` prop distribution can wrap another distribution with a `RangeY` interval. An `Assigned` distribution can connect a prop distribution to an assignment graph.

This establishes the likely typed asset route for independent Rezonant placement, but not the complete native registration chain. The installed 0.9.0 server assets are still needed to verify the world-structure/biome assignment keys, material selector representation, stone replacement constraints and the native Copper density/noise values. Do not invent these references or ship disconnected generator assets that never enter the world pipeline.

Implementation requirements:
- Add Rezonant-owned HytaleGenerator prop, density, prop-distribution and assignment assets.
- Connect only to verified zone 1, 2 and 3 world structures / biome assignments.
- Use Rezonant-owned seeds and masks.
- Never edit, override, replace, or inherit Copper placement.
- Use non-overlapping vertical bands relative to Copper in each supported zone.
- Tune total frequency toward Copper-like abundance only after comparing the actual vanilla distributions.
- Verify with fresh-world generation and block-count sampling in all three zones.

No world-generation implementation or in-game generation validation is claimed yet.

## Crystal Container

The native container foundation is a 36-slot (4×9) `ItemContainerBlock` using the native `OpenContainer` root interaction. Its block item points to a dedicated BlockyModel, a dedicated 256×128 pixel-art texture atlas and a 64×64 inventory icon.

The texture atlas now has a distinct top tile with the requested black circled five-point star and a separate side tile with restrained rune/tribal linework. The model's lid top maps to the emblem tile; its side faces map to the rune tile. Automated tests validate the image dimensions, image readability, dark emblem pixels, model UV tile mapping, item references, 36-slot capacity and native OpenContainer interaction wiring.

The requested recipe is 1 chest, 10 any stone, 10 Plant Fiber and 2 any crystal block. Hytale 0.9.0 standalone recipes live in `Server/Item/Recipes/*.json` and support `ItemId`, `ResourceTypeId` and `ItemTag` inputs. Plant Fiber is confirmed as `Ingredient_Fibre`; `Rock` is already used by the repository as a generic resource input. The exact vanilla chest ID and actual crystal-block item tags still require confirmation from the matching server assets, so the recipe is not registered with guessed identifiers.

Crystal-specific texture selection based on the exact crystal used in the recipe still needs a verified metadata/variant mechanism. Shift-hover content preview and in-game persistence validation are also outstanding. The presence of a native 36-slot container component is not a substitute for in-game save/reload testing.
