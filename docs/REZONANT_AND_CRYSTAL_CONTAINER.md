# Rezonant resource and Crystal Container

## Rezonant resource identity

Rezonant is an original Frontier Industries resource, separate from Zinc. Zinc keeps its own `Ore_Zinc` / `Ore_Zinc_Stone` assets, green-tinted texture, drops and progression. Rezonant uses its own `Ore_Rezonant` / `Ore_Rezonant_Stone` assets, dedicated dark steel-grey texture, drops and progression. Do not reuse Zinc's texture, item IDs, stone-block asset or drop configuration.

The ore texture is a dedicated 32×32 pixel-art asset. It uses a Silver-inspired sparse ore treatment with dark steel/lead-grey stone and restrained blue-grey metallic flecks. It is not a recolored Zinc asset and avoids bright blue, cyan and turquoise. The block uses the shared vanilla large-ore model while retaining its own texture, item identity, particle color and drop table.

## Rezonant drops and processing

A mined Rezonant ore block is configured to drop 1–5 `Frontier_Rezonant_Raw` plus one matching host-material cobble. Automated tests validate the asset fields and dedicated PNG dimensions/identity. Runtime drop distribution still needs an in-game 0.9.0 test.

| Machine | Input | Output | Duration | Minimum power |
|---|---|---|---:|---:|
| Crushing Wheels | 1 Raw Rezonant | 2 Rezonant Powder | 5 s | 10 RPM / 14 Nm |
| Millstone | 2 Raw Rezonant | 3 Rezonant Powder | 7 s | 8 RPM / 10 Nm |

Both recipes use the existing server-authoritative machine processing pipeline. Runtime power pauses, output blocking and save/reload still need in-game validation.

## Copper-independent world generation

Rezonant never replaces Copper, inherits Copper's generation asset, edits Copper's generation entries, or imports Copper's assignment. It uses three independent Rezonant-owned assignment assets and separate host-specific ore blocks.

### Verified vanilla HytaleGenerator structure

The inspected 0.9.0-pre.2 asset snapshot uses the current `Server/HytaleGenerator` graph workflow. A biome's `Props` array contains runtime entries with a `Positions` provider and an `Assignments` reference. Ore placement is implemented through imported `Assignments` assets whose Density Prop contains a host `Pattern`, vertical `Scanner`, output `Material`, 3D `Density` field and `PlacementMask`.

Copper is a branch inside `Assignments/Plains1/Plains1_Iron.json`:
- Root weighted assignment: Iron weight 20, Copper weight 80.
- Copper output: `Ore_Copper_Stone`.
- Scanner: absolute Y=60–120, `BaseHeightName: "Bedrock"`, `RelativeToPosition: false`, `ResultCap: 1`.
- Density: SimplexNoise3D seed `A`, XZ/Y scale 4, lacunarity 2, persistence 0.5, one octave, combined with the vanilla normalized cube/anchor field.
- Prop range: 2×2×2.
- Biome placement uses Mesh2D scale 22 and jitter 0.5.

Zone 2's world structure has Bedrock at Y=30; Zones 1 and 3 have Bedrock at Y=0. All three Rezonant assignments use MinY 31 and MaxY 59 with the same Bedrock base-height reference as the vanilla Copper scanner. The configured Rezonant band is below Copper's 60–120 band without replacing or editing Copper's assignment.

### Implemented zone assignments

Three independent assignment assets are registered under `Server/HytaleGenerator/Assignments/FrontierIndustries`:
- `Frontier_Rezonant_Zone1`: outputs `Ore_Rezonant_Stone`; host pattern accepts `Rock_Stone` and `Rock_Marble`.
- `Frontier_Rezonant_Zone2`: outputs `Ore_Rezonant_Sandstone`; host pattern accepts `Rock_Sandstone`.
- `Frontier_Rezonant_Zone3`: outputs `Ore_Rezonant_Quartzite`; host pattern accepts `Rock_Quartzite`.

Each assignment has its own deterministic density seed, density graph and placement mask. The scanner is `ColumnLinear` with `MinY: 31`, `MaxY: 59`, `BaseHeightName: "Bedrock"` and `RelativeToPosition: false`. The deposit range and density shape follow the vanilla ore structure, while the seed and output material are Frontier-owned.

The assignments are imported by seven biome props:
- Zone 1: `Plains1_Oak`, `Plains1_Gorges`, `Plains1_Deeproot`.
- Zone 2: `Desert1_Rocky`, `Desert1_Stacks`.
- Zone 3: `Taiga1_Mountains`, `Taiga1_Redwood`.

River and shore biomes were intentionally left unchanged because the inspected vanilla snapshot does not attach existing ore assignments there. All pre-existing biome props and vanilla ore references remain. The generator assignments do not import or reference Copper assets, and their scanner intervals do not overlap Copper's interval.

Automated asset tests validate the assignment graphs, host patterns, independent seeds, scanner bounds, placement masks, all seven biome imports and preservation of vanilla ore props. In-game fresh-world sampling is still required to confirm runtime asset resolution and tune Copper-equivalent abundance. Existing chunks will not retroactively receive the ore.

### Source references

- [Plains1 Copper/Iron assignment](https://github.com/ignissak/hytale-assets/blob/00d81895d57e52650e835680f4f51d4428e3a56d/Assets/Server/HytaleGenerator/Assignments/Plains1/Plains1_Iron.json)
- [Plains1 Oak biome placement](https://github.com/ignissak/hytale-assets/blob/00d81895d57e52650e835680f4f51d4428e3a56d/Assets/Server/HytaleGenerator/Biomes/Plains1/Plains1_Oak.json)
- [Zone 1 world structure](https://github.com/ignissak/hytale-assets/blob/00d81895d57e52650e835680f4f51d4428e3a56d/Assets/Server/HytaleGenerator/WorldStructures/Zone1_Plains1.json)
- [Zone 2 world structure](https://github.com/ignissak/hytale-assets/blob/00d81895d57e52650e835680f4f51d4428e3a56d/Assets/Server/HytaleGenerator/WorldStructures/Zone2_Desert1.json)
- [Zone 3 world structure](https://github.com/ignissak/hytale-assets/blob/00d81895d57e52650e835680f4f51d4428e3a56d/Assets/Server/HytaleGenerator/WorldStructures/Zone3_Taiga1.json)
- [Official HytaleGenerator node reference](https://pre-release.docs.hytale.com/hytale-generator/)
- [Official biome schema](https://pre-release.docs.hytale.com/assets/hytalegenerator/biomes/)
- [Official assignment schema](https://pre-release.docs.hytale.com/assets/hytalegenerator/assignments/)

## Original world structures

Four original, block-level prefab layouts are included under `Server/WorldgenAlt/Prefabs/FrontierIndustries`:

- `Factory_Ruin_Small.prefab.json`: compact 9×9 workshop ruin.
- `Factory_Ruin_Medium.prefab.json`: 13×11 production-yard ruin.
- `Factory_Ruin_Large.prefab.json`: 17×13 multi-bay factory ruin.
- `Goblin_Scrap_Dungeon.prefab.json`: 15×11 underground chamber layout with side cells, a central dais, scrap machinery and storage.

The factory variants use existing Frontier Industries machine block IDs and vanilla stone/wood blocks. The dungeon is an original layout and uses vanilla goblin-themed chest furniture only as environmental dressing; it does not reuse the Out of the Breach dungeon layout or NPC assets.

These prefabs are connected through four Frontier-owned HytaleGenerator Prefab assignments. The small factory and dungeon are placed sparsely in Plains1_Oak, the medium factory in Desert1_Rocky, and the large factory in Taiga1_Mountains. Existing biome Props arrays are preserved and Frontier entries are appended. Placement frequency is intentionally low to keep the ruins exploratory landmarks rather than dense clutter. Fresh-world placement and terrain-fit still require in-game validation. Chapter I: Out of the Breach features Goblins rather than Goblins; the mod's Goblin faction and original non-weapon enemy are a separate custom addition and still need their own model, texture, NPC role and spawn integration. No copied Hytale model or texture is included.

## Crystal Container

The native container foundation is a 36-slot (4×9) `ItemContainerBlock` using the native `OpenContainer` root interaction. Its block item points to a dedicated BlockyModel, a dedicated 256×128 pixel-art texture atlas and a 64×64 inventory icon.

The texture atlas has a distinct top tile with the dark circled five-point star and a separate side tile with restrained rune/tribal linework. The model's lid top maps to the emblem tile; its side faces map to the rune tile. Automated tests validate the image dimensions, readability, emblem pixels, model UV tile mapping, item references, 36-slot capacity and native interaction wiring.

### Crafting recipe

Eight standalone recipes now share the same ingredient quantities and output the matching crystal-colour variant:
- 1 `Furniture_Crude_Chest_Small`
- 10 `Rock` resource units (any compatible stone)
- 10 `Ingredient_Fibre` (Plant Fiber)
- 2 of one exact vanilla crystal block: Blue, Cyan, Green, Pink, Purple, Red, White or Yellow
- Output: the corresponding `Frontier_Crystal_Container` colour variant
- Station: `Frontier_Workbench`, category `Frontier`

Each recipe consumes the exact existing vanilla crystal block ID; no duplicate crystal items are registered. Each output item has its own icon and block texture reference while retaining the same 36-slot inventory, model and interaction.

The Gradle build task generates all eight 256×128 block textures and 64×64 icons from the authored pixel-art source. It hue-shifts the material pixels while preserving the dark star and rune pixels. The generated resources are included in the plugin resource set and checked by automated tests.

Shift-hover content preview remains outstanding. The documented native `ItemContainerBlock` schema exposes container capacity, stored items, droplist and empty-window behavior, but no inventory-hover preview property. In-game save/reload and recipe/texture appearance validation also remain outstanding.
