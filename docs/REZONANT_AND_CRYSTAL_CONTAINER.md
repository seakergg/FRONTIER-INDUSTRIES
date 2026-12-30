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

### Confirmed 0.9.0-pre.2 generator architecture

The current HytaleGenerator documentation describes a graph-based world generator with separate stages for world structure, biome terrain, material providers, props, prop distributions, block masks and assignments. A World Structure selects which biomes can appear; each biome controls its terrain, Material Provider and local Props. The current generator is not the old legacy JSON worldgen format.

For a localized ore deposit, the documented building blocks are:
- A `Density` Prop, which generates content from a 3D Density field and a Material Provider, bounded by its configured reach.
- A Prop Distribution, which determines the positions at which the Prop is evaluated.
- A Block Mask, which explicitly controls which source materials may replace which existing destination materials.
- A verified Biome Prop / assignment connection so the generator actually evaluates the deposit in the intended biome.
- A verified World Structure / biome membership route so the deposit is present only in the requested world regions.

Typed WorldGen V1 assets under `Server/WorldGen` are a separate system. Static V1 layers define vertical block strata; they are not a substitute for a registered HytaleGenerator ore-deposit graph. Do not mix the V1 layer schema with HytaleGenerator V2 graph assets.

Official schema references:
- [HytaleGenerator node reference](https://pre-release.docs.hytale.com/hytale-generator/)
- [Biome authoring and world-structure membership](https://pre-release.docs.hytale.com/creating-content/world-generation/how-to-edit-and-create-biomes/)
- [Density Prop schema](https://pre-release.docs.hytale.com/hytale-generator/prop/)
- [Block Mask behavior](https://pre-release.docs.hytale.com/hytale-generator/block-mask/)
- [World Structure schema](https://pre-release.docs.hytale.com/hytale-generator/world-structure/)

### Implementation requirements and remaining verification

The official node documentation confirms the necessary node categories, but it does not provide the exact vanilla Copper deposit graph or all of its native references. The matching installed Hytale 0.9.0 server assets are still required to verify:
- the actual Copper Density graph, distribution and seed;
- the biome Prop graph and exact world-structure membership for zones 1, 2 and 3;
- the vanilla stone BlockSet / Material selectors that Copper can replace;
- the valid asset serialization for the required density and prop distribution nodes.

Do not infer those values from Copper's block item parent or use a third-party ore-generation framework as a substitute for native world generation.

Implementation must:
- Add Rezonant-owned Density, Prop, Prop Distribution, Block Mask and any required supporting assets.
- Connect only through verified zone 1, 2 and 3 biome/world-structure assignments.
- Use independent Rezonant seeds, density fields and replacement masks.
- Keep the Rezonant Y band non-overlapping with Copper in each target zone.
- Never edit, override, replace, inherit or share Copper's placement graph or mask.
- Tune frequency toward Copper-like abundance only after comparing the actual vanilla distributions.
- Add reference-integrity tests for every asset edge and validate with fresh-world generation and block-count sampling in all three zones.

No world-generation implementation or in-game generation validation is claimed yet.

## Crystal Container

The native container foundation is a 36-slot (4×9) `ItemContainerBlock` using the native `OpenContainer` root interaction. Its block item points to a dedicated BlockyModel, a dedicated 256×128 pixel-art texture atlas and a 64×64 inventory icon.

The texture atlas now has a distinct top tile with the requested black circled five-point star and a separate side tile with restrained rune/tribal linework. The model's lid top maps to the emblem tile; its side faces map to the rune tile. Automated tests validate the image dimensions, image readability, dark emblem pixels, model UV tile mapping, item references, 36-slot capacity and native OpenContainer interaction wiring.

### Crafting recipe

The standalone recipe is registered at `Server/Item/Recipes/Frontier_Crystal_Container.json`:
- 1 `Furniture_Crude_Chest_Small` (the vanilla Crude Chest)
- 10 `Rock` resource units (any compatible stone)
- 10 `Ingredient_Fibre` (Plant Fiber)
- 2 items matching `Family=Crystal` (any vanilla crystal block)
- Output: 1 `Frontier_Crystal_Container`
- Station: `Frontier_Workbench`, category `Frontier`

The crystal family selector is based on the verified vanilla crystal block assets: Blue, Cyan, Green, Pink, Purple, Red, White and Yellow all declare `Tags.Family = ["Crystal"]`. The recipe uses this shared family tag rather than creating duplicate crystal items or hardcoding a single crystal color. The standalone recipe uses the documented Hytale 0.9.0-pre.2 `Input`, `PrimaryOutput`, `BenchRequirement` and `TimeSeconds` fields.

Crystal-specific texture selection based on the exact crystal used in the recipe still needs a verified metadata/variant mechanism. Shift-hover content preview and in-game persistence validation are also outstanding. The presence of a native 36-slot container component is not a substitute for in-game save/reload testing.
