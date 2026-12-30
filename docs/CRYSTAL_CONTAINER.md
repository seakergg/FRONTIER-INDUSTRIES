# Crystal Container

## Implemented foundation

- Registered the Crystal Container as a native Hytale block item.
- Uses Hytale's native `ItemContainerBlock` with a fixed capacity of 36 slots (4 rows × 9 columns).
- Opens through the native `OpenContainer` root interaction.
- Added a dedicated BlockyModel with a stone shell, raised lid, rim, latch and side details.
- Added a dedicated 256×128 pixel-art texture atlas and a 64×64 inventory icon.
- The lid top maps to the atlas tile containing the black circled five-point star. Side faces map to the separate restrained rune/tribal pattern tile.
- Automated tests validate the item references, image readability/dimensions, emblem pixels, UV tile mapping, 36-slot capacity and root interaction wiring.

## Verified 0.9.0 recipe format

The official Hytale pre-release 0.9.0 recipe reference defines standalone crafting recipes under `Server/Item/Recipes/*.json`. Each input supports `ItemId`, `ResourceTypeId` or `ItemTag`, plus `Quantity`.

The Plant Fiber item ID is verified as `Ingredient_Fibre`. The repository's existing native workbench recipe uses `ResourceTypeId: "Rock"` for a generic rock input.

The Crystal Container recipe is not yet registered. The exact vanilla chest ID and the actual item-tag membership used by the vanilla crystal-block family still need confirmation from the matching 0.9.0 server assets. Do not guess these values or create duplicate crystal assets. Once verified, the recipe will use generic tag/resource inputs rather than enumerate individual crystal colors.

Target recipe:
- 1 vanilla chest
- 10 any stone
- 10 `Ingredient_Fibre`
- 2 any vanilla crystal block
- Output: 1 `Frontier_Crystal_Container`

## Remaining visual and interaction work

- Crystal-specific texture selection based on the exact crystal used in the recipe needs a verified recipe metadata/output-variant mechanism.
- Shift-hover content preview is not claimed: no verified 0.9.0 tooltip extension API has been established.
- The native container save/reload and multiplayer behavior have not been tested in-game.

## Required validation

- Verify 36-slot UI layout and native save/reload behavior on a Hytale 0.9.0 server.
- Verify item movement, stacking, container break/replacement behavior and multiplayer access.
- Complete the recipe after confirming the chest ID and crystal-block item tags in the actual 0.9.0 server assets.
- Complete per-crystal visual variants and test them in-game.
