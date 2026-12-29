# Thermal Processing and Reusable Red Crystal Fuel

## Encased Fan modes

| Mode | Verified fluid | Behavior | Multiplier |
|---|---|---|---:|
| Fire | `Fluid_Fire_Essence` | Heating | 1× |
| Lava | Not verified for Hytale 0.9.0 | High-temperature heating | 2× |
| Ice | `Fluid_Ice_Essence` | Cooling | 1× |

The domain profile exposes heating as a positive thermal effect and cooling as
a negative effect. Fire and Ice Essence IDs are present in this repository.
Lava is deliberately unavailable until its exact 0.9.0 fluid identifier is
confirmed; it is not aliased to Fire Essence.

## Red crystal boiler catalysts

| Size | Item ID | Boiler output multiplier | Consumed during operation |
|---|---|---:|---|
| Small | `Frontier_Red_Crystal_Small` | 1× | No |
| Medium | `Frontier_Red_Crystal_Medium` | 2× | No |
| Large | `Frontier_Red_Crystal_Large` | 4× | No |

The crystal is a permanent catalyst. Size scales supported output, not
operating lifetime. Water, valid heat, pressure limits and a connected steam
consumer remain necessary; the boiler cannot create steam from nothing.

## Implementation boundary

The deterministic profile and unit tests are implemented. The three crystal
item assets, their recipes, fan fluid intake/processing, and Boiler-to-Engine
steam transfer are not yet runtime-enabled. Their IDs are defined here as
stable design identifiers but must not be registered or consumed until matching
item assets and exact Hytale 0.9.0 APIs are added and validated.
