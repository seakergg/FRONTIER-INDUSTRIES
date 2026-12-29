# Machine Processing Pipeline

## Implemented processing slice

The processing engine is connected to the placed-block runtime for four machine types: crushing wheels, millstone, mechanical presser, and mixer.

Each recipe machine has two block-entity components:
- `FrontierMachineProcessing`: persists the active recipe, elapsed time, completed batches, and enabled state.
- Hytale's native `ItemContainerBlock`: owns and persists real `ItemStack` values in a four-slot container.

The block's primary interaction opens the native Hytale container UI. Players can insert and remove real item stacks. The machine runtime reads the native container, runs the deterministic recipe engine against an inventory snapshot, and writes the result back through a staged container clone. Failed capacity checks leave the original native inventory untouched.

Processing uses live kinetic RPM, torque, and powered state. A batch consumes its inputs once, pauses when power is unavailable, resumes without losing progress, and inserts outputs only when capacity is available. If output space is full at completion, the completed batch remains pending and is not duplicated. The mixer draws 10 units of `Fluid_Water` from its persistent `FrontierFluidStorage` port when a batch starts; the water is not represented as an item in the mixer inventory. A batch cannot start without the required fluid, and the volume is not consumed again on subsequent processing ticks.

## Recipe chain

| Recipe | Machine | Inputs | Outputs | Duration | Minimum power |
|---|---|---|---|---:|---:|
| Crushed copper ore | Crushing wheels | 1 `Ore_Copper` | 2 Frontier Crushed Copper Ore | 4 s | 8 RPM / 12 Nm |
| Limestone powder | Crushing wheels | 1 `Rubble_Lime` | 2 Frontier Limestone Powder | 3 s | 8 RPM / 10 Nm |
| Ground wheat | Millstone | 10 `Plant_Crop_Wheat_Item` | 1 `Ingredient_Flour` | 3 s | 6 RPM / 8 Nm |
| Pressed iron plate | Mechanical presser | 2 `Ingredient_Bar_Iron` | 1 Frontier Iron Plate | 5 s | 4 RPM / 30 Nm |
| Mixed mortar | Mixer | 2 Frontier Limestone Powder + 10 units of network water | 2 Frontier Mortar | 6 s | 8 RPM / 10 Nm |

The four custom processing materials are original Frontier Industries item assets:
- `Frontier_Crushed_Copper_Ore`
- `Frontier_Iron_Plate`
- `Frontier_Limestone_Powder`
- `Frontier_Mortar`

They currently inherit their base appearance from compatible Hytale material assets and override their names, descriptions, and stack size. Dedicated original item icons and models remain a visual polish task.

## Item registry validation

At plugin startup, `MachineRecipeCatalog.validateAssets()` checks every recipe input and output with Hytale's loaded `Item.getAssetMap().getAsset(itemId)` registry. A recipe with any unresolved item ID is disabled and the missing IDs are logged; valid recipes remain available. This avoids silently creating invalid output stacks.

The vanilla item keys above are based on the currently indexed Hytale asset names and must still be confirmed on the target 0.8.3 server. The startup validation is the authoritative runtime check.

## Verification boundary

Automated tests cover processing completion, input consumption, power pauses and resume, missing inputs, insufficient power, output-full blocking, disabled machines, invalid tick durations, persisted processing snapshots, native inventory planning, capacity failure, custom item asset references, and container interaction assets.

The build and unit tests do not replace a live Hytale server test. The next verification step is to load the mod, open each machine container, insert real game items, confirm recipe matching and kinetic gating, and verify outputs and saved state after unloading/reloading the chunk. A dedicated progress/recipe display is also still planned.
