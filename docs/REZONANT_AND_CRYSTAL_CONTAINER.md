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

The Hytale 0.9.0 worldgen migration uses typed assets. Legacy WorldGen V1 JSON does not load unchanged. The typed asset families include Worlds, Zones, Biomes, Layers, Noises, PrefabPatterns, Covers and ClimateMasks. Biome layer memberships are declared by the layer asset's `Biomes` list; biome assets retain `Layers.Default` and `Layers.Environment`, rather than the retired `Layers.Static` / `Layers.Dynamic` arrays.

The correct implementation path is therefore to inspect the installed 0.9.0 server assets, identify the exact zone 1, 2 and 3 biome keys and their current ore-generation mechanism, then add Rezonant-owned placement assets/memberships without modifying vanilla Copper assets. The layer schema alone does not establish a safe ore-placement configuration or the exact native density/noise values.

Acceptance criteria:
- Generate in zones 1, 2 and 3 only.
- Use Rezonant-owned placement assets and a separate seed/mask.
- Never edit, override, replace, or inherit Copper placement.
- Use non-overlapping vertical bands relative to Copper in each supported zone.
- Tune total frequency toward Copper-like abundance only after comparing the actual vanilla distributions.
- Verify with fresh-world generation and block-count sampling in all three zones.

No world-generation implementation or in-game generation validation is claimed yet.

## Crystal Container

The native container foundation is a 36-slot (4×9) `ItemContainerBlock` using the existing native open-container interaction. The requested recipe is 1 chest, 10 any stone, 10 Plant Fiber and 2 any crystal block.

Hytale 0.9.0 standalone recipes live in `Server/Item/Recipes/*.json` and support `ItemId`, `ResourceTypeId` and `ItemTag` inputs. Plant Fiber is confirmed as `Ingredient_Fibre`; `Rock` is already used by the repository as a generic resource input. The exact vanilla chest ID and actual crystal-block item tags still require confirmation from the matching server assets, so the recipe is not registered with guessed identifiers.

Crystal-specific textures, black circled five-point star, side runes, Shift-hover preview and in-game persistence validation remain outstanding.
