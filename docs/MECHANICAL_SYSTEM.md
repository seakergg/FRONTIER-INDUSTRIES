# Mechanical System — Foundation

## Shared kinetic rules

- The server-side graph is deterministic and independent of Hytale event classes.
- Each machine node has one mechanical driver. This avoids ambiguous torque summation and makes the graph a directed acyclic network.
- A connection ratio is **output RPM / input RPM**. Ratios above 1 increase speed and reduce torque; ratios below 1 reduce speed and increase torque.
- Connection efficiency is applied to transmitted torque. Each machine consumes its configured load torque.
- Direction is signed and can be reversed per connection. Overspeed or torque overload stalls that node and stops downstream transmission.
- The graph recalculates as one snapshot per server tick; it does not create one scheduled task per machine.

## Four-machine line

| Machine | Role | Baseline | Model pivot / hierarchy |
|---|---|---|---|
| Waterwheel | Generator | 16 RPM, 256 Nm; limit 24 RPM / 320 Nm | Rotor pivot (0, 0, -4); root → frame/axle/rotor → hub, four spokes, eight paddles |
| Gear Housing | Speed stage | 2:1, 95% efficiency; 5 Nm internal load | Input shaft (-17,0,0), output shaft (17,0,0); housing → shafts → gears |
| Mechanical Press | High-torque load | 1:4 reduction, 90% efficiency; 120 Nm load | Flywheel (-16,9,0), ram (0,4,0); frame → flywheel/crank and ram/head |
| Conveyor Belt | Transport load | 1:1, 95% efficiency; 10 Nm load | Rollers (-18,-1,0) and (18,-1,0); frame → rollers and belt loops |

The intended connection graph is waterwheel → gear housing → mechanical press, with the conveyor branching from the gear housing. The conveyor branch reverses rotation so its drive roller can be oriented for the belt's chosen facing.

## Geometry and silhouette rules

All four models are original blockymodel hierarchies. They share a riveted forged-iron frame, exposed patinated-bronze service parts, raw-oak supports, and dark belt material. Their silhouettes are intentionally distinct:
- Waterwheel: open timber A-frame with a broad eight-paddle rotor.
- Gear housing: compact enclosed rectangular casing with two opposed shaft stubs.
- Press: tall twin-column frame, offset flywheel, visible crank, and vertical ram.
- Conveyor: long low-profile frame with exposed end rollers and a continuous belt loop.
- Industrial Basin: shallow reinforced vat with a wide bronze rim, dark inner well, and drain outlet.

Pivots are at mechanical axes or sliding origins, not at visual mesh centers. Rotating parts remain children of their named pivot nodes. Static supports are siblings and do not inherit rotation.

## Texture specification

- Shared atlas: 512×128 PNG, four 128×128 material tiles.
- Density: **1 texel per model unit** (32 model units = one Hytale block, matching a 32×32 block-face texel grid).
- Material tile X offsets: forged iron 0, patina bronze 128, raw oak 256, rubber/leather 384.
- Use nearest-neighbour sampling; never blur, rescale with interpolation, or add subpixel gradients.
- Keep bevels as one-pixel highlight/shadow bands and use restrained hue shifts rather than noise.
- Palette base/shadow/highlight values are exactly the project palette:
  - Forged iron: #3B4048 / #23262E / #59616B
  - Patina bronze: #9E6B43 / #663E2A / #C99563
  - Raw oak: #7A5638 / #4D3222 / #A17750
  - Rubber/leather: #2E292B / #1A1619 / #4A4142

## Current implementation boundary

The kinetic graph and four asset hierarchies are implemented independently of the Hytale runtime. Actual world placement, water-flow sampling, block inventory transport, press recipes, and animation playback still require the matching Hytale block/entity interaction APIs and in-game validation. No unsupported runtime event class is guessed here.
