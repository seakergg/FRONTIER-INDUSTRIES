# Machine Processing Pipeline

## Implemented processing slice

The processing engine is a deterministic Java subsystem connected to the placed-block runtime for the four machines that currently have recipes: crushing wheels, millstone, mechanical presser, and mixer.

Each of those block entities now carries a persisted `FrontierMachineProcessing` component. It stores:
- item-ID/count inventory data;
- active recipe ID;
- elapsed processing time;
- completed batch count;
- enabled state.

The machine runtime system supplies the latest kinetic RPM, torque, and powered state to the engine. A batch consumes its inputs once, pauses when power is unavailable, resumes without losing progress, and inserts outputs only when capacity is available. If output space is full at completion, the completed batch remains pending and is not duplicated.

## Inventory boundary

The component exposes bounded `insertItems` and `extractItems` operations for a future player interaction/UI adapter. Inventory data is currently persisted as item-ID/count pairs inside the block entity. It is not yet backed by Hytale's native player `ItemStack`/container transfer API, and there is no player-facing machine inventory or recipe screen in this slice. Therefore the engine and persistence are implemented, but ordinary players cannot yet insert or retrieve materials through an in-game UI.

## Initial recipes

| Recipe | Machine | Inputs | Outputs | Duration | Minimum power |
|---|---|---|---|---:|---:|
| Crushed copper ore | Crushing wheels | 1 copper ore | 2 crushed copper ore | 4 s | 8 RPM / 12 Nm |
| Ground wheat | Millstone | 2 wheat | 1 flour | 3 s | 6 RPM / 8 Nm |
| Pressed iron plate | Mechanical presser | 2 iron ingots | 1 iron plate | 5 s | 4 RPM / 30 Nm |
| Mixed mortar | Mixer | 2 limestone powder + 1 water bucket | 2 mortar | 6 s | 8 RPM / 10 Nm |

The item identifiers are recipe-domain IDs at this stage. They must be reconciled with the final Hytale asset registry and native item transfer layer before player-facing crafting is enabled.

## Verification boundary

Automated tests cover processing completion, input consumption, power pauses and resume, missing inputs, insufficient power, output-full blocking, disabled machines, invalid tick durations, persisted snapshots, inventory capacity, extraction, cloning, and asset component references.

This has not yet been validated on a live Hytale server. In particular, native player-to-machine item transfer, recipe selection UI, and end-to-end in-game production chains remain to be integrated and tested.
