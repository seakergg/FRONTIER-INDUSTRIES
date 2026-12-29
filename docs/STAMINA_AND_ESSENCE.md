# Player Stamina and Essence Fluids

## Manual crank stamina cost

The hand crank spends 1 point of the player's native Hytale Stamina stat on each successful Use interaction. The crank receives no drive pulse when the player is below the configured cost or the machine is disabled. The stat minimum is respected.

The plugin creates stamina-config.json in its data directory:

```json
{
  "manualCrankCost": 1.0,
  "jetpackActivationCost": 1.0,
  "jetpackDrainPerSecond": 2.0,
  "jetpackMinimumStartStamina": 3.0
}
```

All values are validated at startup. Invalid values stop plugin startup rather than silently accepting invalid settings.

## Jetpack stamina policy

JetpackStaminaController provides a shared stat-map adapter:
- beginFlight checks the configured minimum and charges the activation cost once;
- tickFlight charges stamina proportional to active thrust time;
- the caller must stop thrust when tickFlight returns false;
- long server pauses are capped to one second of drain per tick.

The controller is a stamina integration point only. The jetpack synchronized flight input/physics runtime is not merged into this branch and must be implemented and tested separately before flight can be called functional.

## Essence fluids

The first asset/catalog pass adds six typed, non-placeable fluid assets. They can be stored and transferred by the existing generic fluid storage and canister pipeline without inheriting water's world-flow behavior.

| Fluid ID | Intended role | Display tint |
|---|---|---|
| Fluid_Stamina_Essence | Stamina restoration | #67D65A |
| Fluid_HP_Essence | Health restoration | #E34B56 |
| Fluid_Void_Essence | Void-aligned crafting | #7957C8 |
| Fluid_Life_Essence | Life-aligned crafting | #56CFA0 |
| Fluid_Fire_Essence | Fire-aligned crafting | #F08A38 |
| Fluid_Ice_Essence | Ice-aligned crafting | #70DDF2 |

The assets use DrawType: None and a non-demoting ticker: these are machine/container fluids, not free-flowing world liquids. The catalog defines stable IDs and typed effects for later recipes and consumable interactions.

## Current implementation boundary

- Manual crank stamina consumption is wired to the native Hytale Stamina stat.
- Jetpack activation and per-second stamina policy are implemented as a reusable controller, but no flight runtime is connected yet.
- Essence fluid assets and typed catalog entries are present.
- Essence storage/transfer uses the existing fluid container system.
- Drinking/using essence to restore player stats, void/life/fire/ice status effects, and essence production recipes are not implemented yet.
- Live server testing remains necessary for interaction timing, stat synchronization, fluid asset loading, and container transfer.