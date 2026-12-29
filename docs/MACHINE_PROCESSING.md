# Machine Processing Pipeline

## Implemented processing slice

The processing engine is connected to the placed-block runtime for the four machines that currently have recipes: crushing wheels, millstone, mechanical presser, and mixer.

Each recipe machine has two block-entity components:
- `FrontierMachineProcessing`: persists the active recipe, elapsed time, completed batches, and enabled state.
- Hytale's native `ItemContainerBlock`: owns and persists real `ItemStack` values in a four-slot container.

The block's primary interaction opens the native Hytale container UI. Players can insert and remove real item stacks. The machine runtime reads the native container, runs the deterministic recipe engine against a validated inventory snapshot, and writes the result back through a staged container clone. Failed capacity checks leave the original native inventory untouched.

Processing uses the live kinetic RPM, torque, and powered state. A batch consumes its inputs once, pauses when power is unavailable, resumes without losing progress, and inserts outputs only when capacity is available. If output space is full at completion, the completed batch remains pending and is not duplicated.

## Native inventory adapter

`MachineItemContainerAdapter`:
- reads item IDs and quantities from native Hytale container slots;
- aggregates stacks into the recipe engine's deterministic count map;
- stages a complete replacement on a cloned container;
- validates capacity before changing the live container;
- commits only when the staged result exactly matches the target item counts.

Recipe processing currently uses item ID and quantity only. Item metadata is not transformed by the processing engine, so recipes should use ordinary stackable materials.

## Initial recipes

| Recipe | Machine | Inputs | Outputs | Duration | Minimum power |
|---|---|---|---|---:|---:|
| Crushed copper ore | Crushing wheels | 1 copper ore | 2 crushed copper ore | 4 s | 8 RPM / 12 Nm |
| Ground wheat | Millstone | 2 wheat | 1 flour | 3 s | 6 RPM / 8 Nm |
| Pressed iron plate | Mechanical presser | 2 iron ingots | 1 iron plate | 5 s | 4 RPM / 30 Nm |
| Mixed mortar | Mixer | 2 limestone powder + 1 water bucket | 2 mortar | 6 s | 8 RPM / 10 Nm |

The recipe item IDs are currently domain IDs. They still need to be reconciled with the final Hytale item asset registry, and the corresponding custom input/output item assets must be present before these production chains can be considered content-complete.

## Verification boundary

Automated tests cover processing completion, input consumption, power pauses and resume, missing inputs, insufficient power, output-full blocking, disabled machines, invalid tick durations, persisted processing snapshots, native container read/write, capacity failure, and asset interaction/component references.

The build and unit tests do not replace a live Hytale server test. The next verification step is to load the mod, open each machine container, insert real game items, confirm recipe matching and kinetic gating, and verify outputs and saved state after unloading/reloading the chunk. A dedicated progress/recipe display is also still planned.
