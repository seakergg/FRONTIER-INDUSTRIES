# Crystal Container

## Implemented foundation

- Registered the Crystal Container as a native Hytale block item.
- Uses Hytale's native `ItemContainerBlock` with a fixed capacity of 36 slots (4 rows × 9 columns).
- Opens through the existing native `Frontier_OpenMachineContainer` interaction, preserving native item-stack handling and container persistence.
- Added a dedicated BlockyModel with a stone shell, raised lid, rim, latch, and restrained side details.

## Remaining integration

- The crafting recipe is intentionally not registered until the exact Hytale 0.9.0 vanilla item IDs for a chest, plant fiber, and the supported crystal-block family are verified. Guessing those IDs could make the recipe unavailable or shadow vanilla content.
- Crystal-specific texture variants require verified vanilla crystal texture references and a supported recipe/output-variant mechanism. The current model uses the existing industrial atlas only as a temporary neutral material source; it does not yet satisfy the requested crystal-colored variants or the black circled five-point star.
- Shift-hover content preview is not claimed: the current asset uses the native container page, and no verified 0.9.0 tooltip extension API has been established.

## Required validation

- Verify 36-slot UI layout and native save/reload behavior on a Hytale 0.9.0 server.
- Verify item movement, stacking, container break/replacement behavior, and multiplayer access.
- Complete the recipe and per-crystal visual variants after confirming vanilla IDs and supported item metadata.
