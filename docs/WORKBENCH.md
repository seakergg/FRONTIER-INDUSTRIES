# Frontier Workbench

The **Frontier Workbench** is the mod's basic crafting station. It is separate from the Mechanical Crafting Grid, which remains an automated production machine.

## Visual identity

- Dedicated original `Workbench.blockymodel` with a timber work surface, sturdy legs, metal corner braces, a rear tool board, and a small bench vice.
- Uses the industrial atlas and shared forged-iron, bronze, and raw-oak palette.
- Keeps a readable Hytale-scale silhouette, crisp pixel edges, consistent texel density, and a clean model hierarchy.
- Does not reuse the vanilla crafting-table model or texture.

## Native crafting integration

The Workbench now uses Hytale's native `CraftingBench` block configuration:

- Bench ID: `Frontier_Workbench`
- Bench category: `Frontier`
- Page: `SimpleCrafting`
- Primary interaction: `Frontier_OpenWorkbench`
- The Workbench itself is craftable at the vanilla `Fieldcraft` bench using 6 Wood Trunks, 4 Rock resources, and 2 Iron Bars.
- The initial Frontier category contains recipes for a shaft segment, shaft coupling, gear housing, and hand crank.

Recipes are declared in the corresponding item assets using Hytale's `Recipe` / `BenchRequirement` schema. This keeps recipe discovery and inventory transactions in the native server crafting system instead of introducing a parallel custom inventory implementation.

## Initial recipes

| Output | Inputs | Craft time |
|---|---|---:|
| Shaft Segment X | 1 Iron Plate, 2 Metal Strips | 2 s |
| Shaft Coupling | 2 Iron Plates, 1 Gear Blank | 3 s |
| Gear Housing | 4 Iron Plates, 2 Mechanical Gears, 2 Iron Bars | 5 s |
| Hand Crank | 1 Shaft Segment X, 1 Mechanical Gear, 2 Metal Strips | 4 s |

All four recipes require the `Frontier_Workbench` crafting bench and `Frontier` category.

## Remaining progression work

- Add the remaining basic machine assembly recipes and balanced material costs.
- Add research/blueprint unlock requirements after the research system exists.
- Add further Workbench tiers and upgrade materials only when those materials are registered.
- Live-test opening the bench, recipe visibility, crafting, inventory capacity, and multiplayer behavior on Hytale 0.9.0 pre-release.

The current implementation uses the built-in Simple Crafting page; it is not a custom Frontier UI. Recipe and interaction asset validation is automated in `WorkbenchCraftingAssetTest`.
