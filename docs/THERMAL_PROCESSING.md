# Thermal Processing and Reusable Red Crystal Fuel

## Design rules

The thermal foundation defines three Encased Fan processing modes:

| Mode | Thermal behavior | Intended use |
|---|---|---|
| Fire | Standard heat | Basic heat-sensitive processing |
| Lava | High heat | Advanced high-temperature processing |
| Ice | Cooling | Cooling and temperature-sensitive processing |

The runtime must only enable a mode when its real Hytale fluid/input source is
present and validated. Existing Frontier essence IDs include `Fluid_Fire_Essence`
and `Fluid_Ice_Essence`. A lava fluid ID has not yet been verified in the
repository or against the Hytale 0.9.0 registry; no guessed ID is registered.

## Red crystal fuel

Red crystal is designed as a reusable boiler catalyst, not a consumable fuel.
Its size controls output capacity:

| Crystal size | Output multiplier | Consumed during operation |
|---|---:|---|
| Small | 1× | No |
| Medium | 2× | No |
| Large | 4× | No |

This means the crystal provides effectively unlimited operating lifetime. It
does not mean the boiler can create steam without water, valid heat input, or
a connected steam consumer. Those input and pressure constraints remain
mandatory.

## Implementation boundary

`ThermalProcessingProfile` implements and tests the deterministic mode and
size calculations without depending on unstable Hytale runtime APIs. This is
the domain foundation only: fan world-fluid intake, fan recipe execution,
crystal item assets/recipes, and boiler integration are not yet enabled.
They must be connected only after verifying the exact 0.9.0 item/fluid IDs,
block interactions, and storage transaction APIs. In particular, lava is not
silently aliased to Fire Essence.
