# Machine Processing Pipeline

## Implemented processing slice

The processing engine is connected to the placed-block runtime for seven machine types: crushing wheels, millstone, mechanical presser, saw, drill, crafting grid, and mixer.

Each recipe machine has two block-entity components:
- `FrontierMachineProcessing`: persists the active recipe, elapsed time, completed batches, and enabled state.
- Hytale's native `ItemContainerBlock`: owns and persists real `ItemStack` values in a four-slot container.

The block's primary interaction opens the native Hytale container UI. Players can insert and remove real item stacks. The machine runtime reads the native container, runs the deterministic recipe engine against an inventory snapshot, and writes the result back through a staged container clone. Failed capacity checks leave the original native inventory untouched.

Processing uses live kinetic RPM, torque, and powered state. A batch consumes its inputs once, pauses when power is unavailable, resumes without losing progress, and inserts outputs only when capacity is available. If output space is full at completion, the completed batch remains pending and is not duplicated.

## Recipe chain

| Recipe | Machine | Inputs | Outputs | Duration | Minimum power |
|---|---|---|---|---:|---:|
| Crushed copper ore | Crushing wheels | 1 `Ore_Copper` | 2 Frontier Crushed Copper Ore | 4 s | 8 RPM / 12 Nm |
| Limestone powder | Crushing wheels | 1 `Rubble_Lime` | 2 Frontier Limestone Powder | 3 s | 8 RPM / 10 Nm |
| Ground wheat | Millstone | 10 `Plant_Crop_Wheat_Item` | 1 `Ingredient_Flour` | 3 s | 6 RPM / 8 Nm |
| Pressed iron plate | Mechanical presser | 2 `Ingredient_Bar_Iron` | 1 Frontier Iron Plate | 5 s | 4 RPM / 30 Nm |
| Cut iron strips | Saw | 1 Frontier Iron Plate | 2 Frontier Metal Strips | 4 s | 8 RPM / 8 Nm |
| Drilled gear blank | Drill | 2 Frontier Metal Strips | 1 Frontier Gear Blank | 5 s | 8 RPM / 10 Nm |
| Assembled gear | Mechanical crafting grid | 1 Frontier Gear Blank + 1 Frontier Iron Plate | 1 Frontier Gear | 6 s | 10 RPM / 20 Nm |
| Mixed mortar | Mixer | 2 Frontier Limestone Powder + 1 unit `Fluid_Water` from its fluid port | 2 Frontier Mortar | 6 s | 8 RPM / 10 Nm |

The seven custom processing materials are original Frontier Industries item assets:
- `Frontier_Crushed_Copper_Ore`
- `Frontier_Iron_Plate`
- `Frontier_Limestone_Powder`
- `Frontier_Mortar`
- `Frontier_Metal_Strip`
- `Frontier_Gear_Blank`\n- `Frontier_Gear`

They currently inherit their base appearance from compatible Hytale material assets and override their names, descriptions, and stack size. Dedicated original item icons and models remain a visual polish task.

## Fluid recipe inputs

The mixer obtains water from its persistent `FrontierFluidStorage` machine port, not from an item stack. The recipe definition declares the required fluid ID and amount. The engine checks the fluid before starting and consumes it once at batch start; the persisted active recipe ID prevents subsequent ticks from consuming it again. Losing kinetic power pauses the batch, and a full output inventory keeps a completed batch pending without consuming additional fluid.

## Item registry validation

At plugin startup, `MachineRecipeCatalog.validateAssets()` checks every recipe input and output with Hytale's loaded `Item.getAssetMap().getAsset(itemId)` registry. A recipe with any unresolved item ID is disabled and the missing IDs are logged; valid recipes remain available. This avoids silently creating invalid output stacks.

The vanilla item keys above are based on the currently indexed Hytale asset names and must still be confirmed on the target 0.8.3 server. The startup validation is the authoritative runtime check.

## Verification boundary

Automated tests cover processing completion, input consumption, power pauses and resume, missing inputs, insufficient power, output-full blocking, disabled machines, invalid tick durations, persisted processing snapshots, native inventory planning, capacity failure, custom item asset references, and container interaction assets.

The build and unit tests do not replace a live Hytale server test. The next verification step is to load the mod, open each machine container, insert real game items, confirm recipe matching and kinetic gating, and verify outputs and saved state after unloading/reloading the chunk. A dedicated progress/recipe display is also still planned.
