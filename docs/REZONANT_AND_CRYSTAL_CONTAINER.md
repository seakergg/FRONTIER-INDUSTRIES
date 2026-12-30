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

Rezonant must never replace Copper, inherit Copper's generation asset, edit Copper's generation entries, or share Copper's placement mask. It must use independent Rezonant-owned assignment assets and preserve every vanilla Copper asset unchanged.

### Confirmed 0.9.0-pre.2 HytaleGenerator structure

The inspected vanilla asset snapshot uses the current `Server/HytaleGenerator` graph workflow. A biome's `Props` array contains runtime entries with a `Positions` provider and an `Assignments` reference. Ore placement is implemented through imported `Assignments` assets whose `Density` Prop contains:
- a `Pattern` describing valid host blocks;
- a `Scanner` describing the vertical search interval;
- a `Material` provider selecting the ore block material;
- a 3D `Density` field controlling the deposit shape;
- a `PlacementMask` controlling placement and replacement.

This is the actual vanilla ore pattern to follow. Do not invent a separate Prop Distribution/Block Mask chain where the matching vanilla assignment uses the nested `Density.Prop` structure above. The HytaleGenerator node reference remains the schema authority for the node categories.

### Verified Copper baseline

The matching 0.9.0-pre.2 asset snapshot contains the Copper branch inside `Assignments/Plains1/Plains1_Iron.json`; it is not a standalone Copper assignment:
- The root is a `Weighted` assignment. The Iron branch has weight 20 and the Copper branch has weight 80.
- The Copper branch outputs `Ore_Copper_Stone`.
- Its `ColumnLinear` scanner uses absolute `MinY: 60`, `MaxY: 120`, `BaseHeightName: "Bedrock"`, `RelativeToPosition: false`, and `ResultCap: 1`.
- The Copper density graph uses a `SimplexNoise3D` node with seed `A`, `ScaleXZ: 4`, `ScaleY: 4`, `Lacunarity: 2`, `Persistence: 0.5`, and `Octaves: 1`, combined with the vanilla normalized cube/anchor density branch.
- The density Prop range is 2×2×2.
- `Biomes/Plains1/Plains1_Oak.json` imports `Plains1_Iron` through a `Mesh2D` position generator with `ScaleX/Y/Z: 22`, `Jitter: 0.5`, and position seed `Iron`.

The inspected `Desert1_Iron` and `Taiga1_Iron` assignments output only their respective Iron host variants; they do not contain the Copper branch. Zone 2 and Zone 3 have their own ore assignments, including Thorium in Zone 2 and Cobalt in Zone 3. Their material substrates and vertical bands must be respected when adding Rezonant.

Reference snapshot (commit-pinned):
- [Plains1 Copper/Iron assignment](https://github.com/ignissak/hytale-assets/blob/00d81895d57e52650e835680f4f51d4428e3a56d/Assets/Server/HytaleGenerator/Assignments/Plains1/Plains1_Iron.json)
- [Plains1 Oak biome placement reference](https://github.com/ignissak/hytale-assets/blob/00d81895d57e52650e835680f4f51d4428e3a56d/Assets/Server/HytaleGenerator/Biomes/Plains1/Plains1_Oak.json)
- [Zone 1 world structure](https://github.com/ignissak/hytale-assets/blob/00d81895d57e52650e835680f4f51d4428e3a56d/Assets/Server/HytaleGenerator/WorldStructures/Zone1_Plains1.json)
- [Zone 2 world structure](https://github.com/ignissak/hytale-assets/blob/00d81895d57e52650e835680f4f51d4428e3a56d/Assets/Server/HytaleGenerator/WorldStructures/Zone2_Desert1.json)
- [Zone 3 world structure](https://github.com/ignissak/hytale-assets/blob/00d81895d57e52650e835680f4f51d4428e3a56d/Assets/Server/HytaleGenerator/WorldStructures/Zone3_Taiga1.json)

### Zone-specific host block assets

The block assets now include substrate-correct Rezonant variants for the three intended zone families:
- Zone 1 stone: `Ore_Rezonant_Stone`, using the vanilla stone-host parent and `Rock_Stone.png`.
- Zone 2 sandstone: `Ore_Rezonant_Sandstone`, using the vanilla `Ore_Iron_Sandstone` parent and `Rock_Sandstone.png`.
- Zone 3 quartzite: `Ore_Rezonant_Quartzite`, using the vanilla stone-host parent with `Rock_Quartzite.png` as its host texture.

All three variants use the same dedicated Rezonant ore texture and icon, preserve the 1–5 raw Rezonant drop, and return the matching host-material cobble. This prevents a future zone assignment from placing a stone-textured ore block into sandstone or quartzite. These are item/block assets only: they are not yet connected to biome Props or world generation.

### Rezonant implementation plan

The first candidate for a Copper-independent vertical band is absolute Y 31–59: it sits directly below the verified Copper interval (60–120) and above Zone 2's Bedrock content field at Y 30. This is a candidate only, not a committed worldgen value; it must still be checked against all Zone 1–3 ore assignments and fresh-world sampling before release.

Rezonant's placement should use its own deterministic seed, its own `Density.Prop`, and independent `PlacementMask`. To target Copper-like abundance, start from the verified Copper placement scale (22), jitter (0.5), 2×2×2 range and density shape, but do not reuse Copper's seed, assignment, output material or mask. Tune the final density by comparing generated Rezonant block counts with Copper in fresh test worlds.

Zone substrate variants are required:
- Zone 1: a stone-host Rezonant block for the verified `Rock_Stone` / `Rock_Marble` host set.
- Zone 2: a sandstone-host variant; do not place a stone-host ore block into sandstone.
- Zone 3: a quartzite-host variant; do not place a stone-host ore block into quartzite.

Connect the Rezonant assignment through the intended biome `Props` entries in `Zone1_Plains1`, `Zone2_Desert1` and `Zone3_Taiga1`. The current world-structure assets list the biome IDs available in each zone. Preserve all existing biome props and all Copper/Iron/Thorium/Cobalt assignment references when adding the Rezonant entry.

Typed WorldGen V1 assets under `Server/WorldGen` are a separate system. Do not use static V1 layers as a shortcut for the HytaleGenerator ore-deposit assignment.

Official schema references:
- [HytaleGenerator node reference](https://pre-release.docs.hytale.com/hytale-generator/)
- [Biome asset schema](https://pre-release.docs.hytale.com/assets/hytalegenerator/biomes/)
- [Assignment node schema](https://pre-release.docs.hytale.com/assets/hytalegenerator/assignments/)
- [Density Prop schema](https://pre-release.docs.hytale.com/assets/hytalegenerator/props/)
- [World Structure schema](https://pre-release.docs.hytale.com/assets/hytalegenerator/worldstructures/)

### Validation requirements

Worldgen is not implemented yet. Before calling it complete:
- Add Rezonant-owned assignment assets and zone-specific host variants.
- Connect the assignment only to the intended Zone 1, 2 and 3 biome props.
- Prove all imported asset references resolve and every biome retains its existing props.
- Prove the Rezonant scanner interval does not overlap Copper's 60–120 interval.
- Prove no Rezonant block mask or assignment references `Ore_Copper_Stone` or any Copper-owned asset.
- Generate fresh worlds and sample block counts per zone; existing chunks will not retroactively receive the ore.
- Compare Rezonant abundance to Copper only after the same sample size and world-generation conditions are used.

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
