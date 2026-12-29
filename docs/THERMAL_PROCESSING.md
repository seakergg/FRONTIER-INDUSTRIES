# Thermal Processing and Reusable Red Crystal Fuel

## Encased Fan modes

| Mode | Verified fluid | Behavior | Multiplier |
|---|---|---|---:|
| Fire | `Fluid_Fire_Essence` | Heating | 1× |
| Lava | `Fluid_Lava` item places `Lava_Source` | High-temperature heating | 2× |
| Ice | `Fluid_Ice_Essence` | Cooling | 1× |

The domain profile exposes heating as a positive thermal effect and cooling as
a negative effect. Fire and Ice Essence IDs are present in this repository.
The vanilla lava item is `Fluid_Lava`; its placement interaction targets the
world-fluid key `Lava_Source`. The fan profile uses that world-fluid key, not
the item ID. Lava is never aliased to Fire Essence.

## Red crystal boiler catalysts

| Size | Item ID | Boiler output multiplier | Consumed during operation |
|---|---|---:|---|
| Small | `Rock_Crystal_Red_Small` | 1× | No |
| Medium | `Rock_Crystal_Red_Medium` | 2× | No |
| Large | `Rock_Crystal_Red_Large` | 4× | No |

The crystal is a permanent catalyst. Size scales supported output, not
operating lifetime. Water, valid heat, pressure limits and a connected steam
consumer remain necessary; the boiler cannot create steam from nothing.

## Implementation boundary

The deterministic profile and unit tests are implemented. The three crystal
items are vanilla Hytale assets and must be referenced, not re-created or
registered by this mod. Fan fluid intake/processing and Boiler-to-Engine steam
transfer are not yet runtime-enabled. Validate these vanilla IDs against the
Hytale 0.9.0 runtime registry before enabling catalyst processing.
