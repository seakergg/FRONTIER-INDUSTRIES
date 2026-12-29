# Ore and resource progression

This document defines the original resource layer for FRONTIER INDUSTRIES. It is part of the canonical README scope.

## Ore texture workflow

For the mod's ore family, use the vanilla Hytale **Silver ore texture as the visual template**:

1. Obtain the actual Silver ore texture from a legally accessible Hytale asset source in the local development environment.
2. Duplicate it as a new mod-owned PNG for each custom ore.
3. Recolor only the ore inclusions and their hue-shifted highlights/shadows. Preserve the original rock pixels, pixel boundaries, texture dimensions, UV layout, and texel density.
4. Do not blur, resize, smooth, add noise, or redraw the stone field.
5. Keep each variant visually readable at normal gameplay distance and consistent with Hytale's pixel-art style.
6. Keep the recolored files in this mod's own resource namespace. Do not ship an unmodified vanilla Silver texture as a copied asset.

The repository currently has a Zinc ore texture, but does not yet contain a verified Silver source texture. Therefore the exact Silver-based recolor pass remains pending until the source texture is available. Do not pretend that the current Zinc texture is a Silver recolor.

## Planned ore family

| Ore | Tier | Primary role | Design direction |
|---|---|---|---|
| Zinc | Mechanical | Brass-like alloys, machine fittings, corrosion-control recipes | Existing mod ore; refine texture to match the Silver-template workflow |
| Nickel | Industrial | Durable alloy components, machine bearings, fluid fittings | Cool pale metal inclusions |
| Aetherium | Ancient Tech | Essence conductors, advanced machine cores, research components | Turquoise/teal inclusions with restrained glow accents |
| Volcanic Iron | Industrial / regional | Heat-resistant parts, boiler and forge upgrades | Dark iron with ember-orange inclusions |

Vanilla ores Iron, Copper, Silver, Gold, and Cobalt must be reused as base-game resources instead of duplicated under new mod IDs. Cobalt is the vanilla `Ore_Cobalt` asset and is removed from the custom ore list. Confirm IDs against the installed Hytale 0.9.0 Assets.zip before wiring recipes. The current item-by-item decision log is in [Item asset audit](ITEM_ASSET_AUDIT.md).

## Ore content requirements

Every custom ore requires:
- A mineable stone-ore block and a corresponding inventory item.
- A dedicated texture recolored from the Silver template using the workflow above.
- Correct parent/material behavior, gathering rules, drops, stack size, sounds, and localization.
- A defined world-generation region, depth/rareness profile, and exploration purpose.
- A processing path with at least one meaningful use in a machine recipe.
- Tests that validate item/block IDs, texture paths, drop references, and recipe references.

Ancient Components are not a normal ore vein. They are rare exploration/ruin loot and should remain separate from mined ores.

## Generation and balance

- Keep ore distribution biome- and depth-aware; do not make all ores available everywhere.
- Rare resources must be limited and tied to exploration or progression.
- Avoid excessive world-generation density and expensive per-chunk scans.
- Do not implement generation until the target Hytale world-generation API and supported asset schema are verified.
