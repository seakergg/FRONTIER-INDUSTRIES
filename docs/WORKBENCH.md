# Frontier Workbench

The **Frontier Workbench** is the mod's basic crafting station. It is separate from the Mechanical Crafting Grid, which remains an automated production machine.

## Visual identity

- Dedicated original `Workbench.blockymodel` with a timber work surface, sturdy legs, metal corner braces, a rear tool board, and a small bench vice.
- Uses the industrial atlas and shared forged-iron, bronze, and raw-oak palette.
- Keeps a readable Hytale-scale silhouette, crisp pixel edges, consistent texel density, and a clean model hierarchy.
- Does not reuse the vanilla crafting-table model or texture.

## Native crafting integration

The Workbench uses Hytale's native `CraftingBench` block configuration:

- Bench ID: `Frontier_Workbench`
- Bench category: `Frontier`
- Page: `SimpleCrafting`
- Primary interaction: `Frontier_OpenWorkbench`
- The Workbench itself is craftable at the vanilla `Fieldcraft` bench using 6 Wood Trunks, 4 Rock resources, and 2 Iron Bars.
- The Frontier category currently contains 16 machine and component recipes.

Recipes are declared in the corresponding item assets using Hytale's `Recipe` / `BenchRequirement` schema. This keeps recipe discovery and inventory transactions in the native server crafting system instead of introducing a parallel custom inventory implementation.

## Recipe catalog

| Output | Inputs | Craft time |
|---|---|---:|
| Shaft Segment X | 1 Iron Plate, 2 Metal Strips | 2 s |
| Shaft Segment Y | 1 Shaft X, 1 Iron Plate, 1 Metal Strip | 2.5 s |
| Shaft Segment Z | 1 Shaft X, 1 Iron Plate, 1 Metal Strip | 2.5 s |
| Shaft Coupling | 2 Iron Plates, 1 Gear Blank | 3 s |
| Gear Housing | 4 Iron Plates, 2 Mechanical Gears, 2 Iron Bars | 5 s |
| Hand Crank | 4 Wood Trunks, 3 Iron Bars | 4 s |
| Waterwheel | 6 Wood Trunks, 4 Iron Bars, 2 Rock | 8 s |
| Windmill Shaft | 6 Wood Trunks, 3 Iron Bars | 7 s |
| Industrial Basin | 2 Iron Plates, 4 Rock | 5 s |
| Millstone | 4 Iron Plates, 2 Mechanical Gears, 1 Shaft X, 4 Rock | 7 s |
| Mechanical Presser | 4 Iron Plates, 2 Mechanical Gears, 1 Shaft X, 2 Iron Bars | 8 s |
| Conveyor Belt | 2 Iron Plates, 1 Shaft X, 2 Metal Strips | 4 s |
| Crushing Wheels | 4 Iron Plates, 2 Mechanical Gears, 2 Shaft X, 1 Gear Housing | 9 s |
| Mechanical Saw | 3 Iron Plates, 1 Mechanical Gear, 1 Shaft X, 2 Metal Strips | 6 s |
| Mechanical Drill | 4 Iron Plates, 2 Mechanical Gears, 1 Shaft X, 2 Metal Strips | 8 s |
| Mixer | 3 Iron Plates, 2 Mechanical Gears, 1 Shaft Y, 1 Industrial Basin | 7 s |

All 16 machine/component recipes require the `Frontier_Workbench` crafting bench and `Frontier` category.

## Starter progression

The Hand Crank and Waterwheel recipes intentionally use only vanilla gathering resources and Iron Bars. Neither requires a Frontier processed component or another machine. This avoids a progression deadlock where the player would need an already-powered production chain to craft the first power source.

The next production steps can then use the starter power source to operate the Mechanical Presser, Saw, Drill, and Mechanical Crafting Grid production chain. Advanced machine assemblies consume those processed components.

## Remaining progression work

- Add research/blueprint unlock requirements after the research system exists.
- Add further Workbench tiers and upgrade materials only when those materials are registered.
- Review recipe balance after live testing and actual resource acquisition rates are measured.
- Live-test opening the bench, recipe visibility, crafting, inventory capacity, and multiplayer behavior on Hytale 0.9.0 pre-release.

The current implementation uses the built-in Simple Crafting page; it is not a custom Frontier UI. Recipe and interaction asset validation is automated in `WorkbenchCraftingAssetTest`.
