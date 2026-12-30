# Crystal Container

## Implemented foundation

- Registered the Crystal Container as a native Hytale block item.
- Uses Hytale's native `ItemContainerBlock` with a fixed capacity of 36 slots (4 rows × 9 columns).
- Opens through the existing native `Frontier_OpenMachineContainer` interaction, preserving native item-stack handling and container persistence behavior.
- Added a dedicated BlockyModel with a stone shell, raised lid, rim, latch, and restrained side details.

## Verified 0.9.0 recipe format

Hytale 0.9.0-pre.1 defines standalone crafting recipes under `Server/Item/Recipes/*.json`. A recipe input supports `ItemId`, `ResourceTypeId`, or `ItemTag`, plus `Quantity`; recipes also support `Output`, `PrimaryOutput`, `OutputQuantity`, `BenchRequirement`, and `TimeSeconds`.

The Plant Fiber item ID is verified as `Ingredient_Fibre`. The repository's existing native workbench recipes also use `ResourceTypeId: "Rock"` for a generic rock input.

The Crystal Container recipe is not yet registered. The exact vanilla chest ID and the actual item-tag membership used by the vanilla crystal-block family still need confirmation from the matching 0.9.0 server assets. Do not guess these values or create duplicate crystal assets. Once verified, the recipe will use the generic tag inputs rather than enumerate individual crystal colors.

Target recipe:
- 1 vanilla chest
- 10 any stone
- 10 `Ingredient_Fibre`
- 2 any vanilla crystal block
- Output: 1 `Frontier_Crystal_Container`

## Remaining visual work

- Crystal-specific texture variants require verified vanilla crystal texture references and a supported recipe/output-variant mechanism.
- The current model uses the existing industrial atlas as a neutral material source; it does not yet satisfy the requested crystal-colored variants or the black circled five-point star.
- Side runes and tribal details need a dedicated, correctly UV-mapped texture pass.
- Shift-hover content preview is not claimed: no verified 0.9.0 tooltip extension API has been established.

## Required validation

- Verify 36-slot UI layout and native save/reload behavior on a Hytale 0.9.0 server.
- Verify item movement, stacking, container break/replacement behavior, and multiplayer access.
- Complete the recipe after confirming the chest ID and crystal item tags in the actual 0.9.0 server assets.
- Complete per-crystal visual variants and test them in-game.
