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
- The Frontier category now contains 29 machine and component recipes.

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
| Encased Fan | 2 Iron Plates, 1 Gear, 1 Shaft X, 2 Metal Strips | 6 s |
| Deployer Arm | 2 Iron Plates, 1 Gear, 1 Shaft X, 2 Metal Strips | 7 s |
| Robot Arm | 3 Iron Plates, 2 Gears, 2 Shaft X, 2 Metal Strips | 9 s |
| Fluid Pipe | 2 Iron Plates, 1 Metal Strip, 1 Iron Bar | 3 s |
| Mechanical Pump | 2 Iron Plates, 2 Gears, 1 Shaft X, 1 Metal Strip | 7 s |
| Storage Tank | 4 Iron Plates, 4 Iron Bars, 6 Rock | 7 s |
| Spout | 1 Iron Plate, 1 Metal Strip, 1 Gear | 4 s |
| Funnel | 2 Iron Plates, 2 Metal Strips, 1 Gear | 4 s |
| Tunnel | 2 Iron Plates, 2 Metal Strips, 1 Shaft X | 5 s |
| Mechanical Crafting Grid | 4 Iron Plates, 2 Gears, 1 Shaft X, 2 Metal Strips | 8 s |
| Steam Boiler | 6 Iron Plates, 4 Iron Bars, 2 Gears, 1 Tank | 10 s |
| Steam Engine | 4 Iron Plates, 2 Gears, 1 Shaft X, 2 Metal Strips, 1 Steam Boiler | 10 s |
| Chunk Loader | 4 Iron Plates, 4 Gears, 2 Shaft X, 4 Metal Strips | 12 s |

All 29 machine/component recipes require the `Frontier_Workbench` crafting bench and `Frontier` category.

## Tier 2 — Essence Enchanting

The Frontier Workbench has a native Tier 2 upgrade path. The upgrade consumes 12 Copper Bars, 8 Iron Bars and 2 vanilla Void Essence over 12 seconds. Tier 2 grants one additional input slot, one additional output slot and a 15% crafting-time reduction.

Tier 2 adds the **Essence Enchanting** category. Its first three progression components are:

| Component | Inputs | Time |
|---|---|---:|
| Essence Enchanting Focus | 2 vanilla Void Essence, 1 Frontier Gear | 6 s |
| Runic Inscription Plate | 1 Frontier Iron Plate, 2 Frontier Metal Strips, 1 Frontier Gear Blank | 5 s |
| Essence Binding Seal | 1 Essence Enchanting Focus, 1 Runic Inscription Plate, 1 vanilla Void Essence | 8 s |

All three recipes require Frontier_Workbench, category Frontier_Enchanting, and RequiredTierLevel 2. The recipes use the existing vanilla Ingredient_Void_Essence; no duplicate essence item is registered.

### Enchantment catalog

The server-side `UtilityEnchantmentCatalog` defines seven enchantments with stable IDs, eligible equipment sets, level caps and deterministic magnitudes.

| Enchantment | Max level | Effect per level | Eligible set |
|---|---:|---|---|
| Efficient Mining | II | 8% less eligible block-break work | Mining tools |
| Durability | II | 15% less eligible durability consumption | Durable tools |
| Prospector | II | 5% eligible bonus-resource discovery chance | Mining tools |
| Sharpness | V | +0.5 melee damage | Weapons |
| Fire Aspect | II | +4 seconds burn duration on eligible melee hits | Weapons |
| Looting | III | +10% eligible bonus-drop chance on player melee kills | Weapons |
| Protection | IV | 4% less eligible incoming damage per level | Armor |

The three combat enchantments are restricted to the weapon equipment set. Their level limits are Sharpness V, Fire Aspect II and Looting III. These are Frontier's own documented balancing values; Looting is implemented as an explicit bonus-drop chance parameter rather than claiming exact vanilla drop-table parity.

### Runtime implementation boundary

The catalog and its level/eligibility validation are implemented and covered by automated tests. The immutable `EnchantmentLoadout` domain model validates enchantment IDs, equipment kinds and level caps, supports safe add/replace/remove operations, and exposes a stable-ID keyed immutable snapshot. `ToolEnchantmentItemMetadata` writes and restores mining-tool and durable-tool loadouts through the native `ItemStack.withMetadata` / `getFromMetadataOrNull` API. `ArmorEnchantmentItemMetadata` stores armor loadouts under its own metadata key, while `ArmorEnchantmentEffects` calculates the remaining eligible incoming-damage multiplier for Protection. Its BSON serialization and schema validation are isolated in the pure `ToolEnchantmentMetadataCodec`, so unit tests do not need to initialize Hytale's server item registry. The codec rejects unsupported equipment kinds, mismatched equipment metadata, unknown enchantment IDs, invalid levels, malformed BSON fields and unknown schema versions. The tool and armor adapters persist their respective enchantment data, but do not yet validate the actual Hytale item asset category. `ToolEnchantmentEffects` now provides deterministic policy calculations for Efficient Mining, Durability and Prospector: remaining work/cost multipliers and an externally sampled bonus-resource chance. Its tests cover configured magnitudes, empty loadouts, equipment-kind mismatches and invalid random samples. These are effect calculations only; they are not yet connected to Hytale's live block-break, item durability or resource-drop event flow. Protection IV reduces eligible incoming damage by 16% in the deterministic policy calculation. None of the four utility enchantments is connected to live Hytale gameplay events yet; item-category validation and runtime hooks remain separate work. No third-party enchantment dependency or unverified API is introduced.

## Starter progression

The Hand Crank and Waterwheel recipes intentionally use only vanilla gathering resources and Iron Bars. Neither requires a Frontier processed component or another machine. This avoids a progression deadlock where the player would need an already-powered production chain to craft the first power source.

The next production steps can then use the starter power source to operate the Mechanical Presser, Saw, Drill, and Mechanical Crafting Grid production chain. Advanced machine assemblies consume those processed components.

## Remaining progression work

- Add research/blueprint unlock requirements after the research system exists.
- Add further Workbench tiers and upgrade materials only when those materials are registered.
- Review recipe balance after live testing and actual resource acquisition rates are measured.
- Implement the missing runtime behavior for the Encased Fan, Deployer Arm, steam boiler/engine, and remaining utility machines; a registered crafting recipe does not imply a complete machine simulation.
- Integrate verified mining, durability, bonus-resource and armor-damage hooks for the utility enchantments; validate actual item asset categories.
- Live-test opening the bench, recipe visibility, crafting, inventory capacity, and multiplayer behavior on Hytale 0.9.0 pre-release.

The current implementation uses the built-in Simple Crafting page; it is not a custom Frontier UI. Recipe and interaction asset validation is automated in `WorkbenchCraftingAssetTest`.
