# First Foundation Machine Test

This is the first controlled in-game test plan for the Foundation mechanical runtime. It is intentionally limited to the currently implemented vertical slice; it is not a claim that all 24 Foundation machines are complete.

## 1. Build and install

Use Java 25 and Gradle 9.3.1:

```bash
gradle --no-daemon clean build
```

Copy the plugin JAR from `build/libs/` into the Hytale server's plugin directory and start the server.

On startup, check the plugin log for:

- `FRONTIER INDUSTRIES machine runtime system started.`
- `Machine recipes available: 8/8`

If fewer than eight recipes are available, the warning immediately above the count lists the unresolved Hytale item IDs. Those recipes are disabled individually; do not treat them as working until the IDs are corrected against the server's actual item registry.

## 2. First test: waterwheel → shaft → gear housing → millstone

### Blocks

- `Machine_Waterwheel`
- `Machine_Shaft_X` (or Y/Z to match the physical route)
- `Machine_Gear_Housing`
- `Machine_Millstone`

Use straight shafts along one axis. A coupling is only needed when the route changes axis. The shaft ends must touch the machine's block faces. Do not leave a one-block gap. The gear housing's 2:1 ratio is applied by the runtime when power enters the gearbox node; the downstream shaft run carries the gearbox's resulting RPM and torque.

### Power source

Place the waterwheel at the edge of a flowing water area. The current sampler reads four horizontal neighbouring cells at the waterwheel's block height. It only accepts an opposing pair of loaded `Fluid_Water` cells with different fluid levels.

- Equal-level standing water is intentionally not accepted as power.
- Unloaded neighbouring chunks are ignored; the plugin does not load them.
- This is a conservative level-gradient estimate, not a direct water-velocity measurement.
- If the server's river produces no qualifying level difference, the wheel will remain stopped. This is a known calibration dependency, not a reason to set a fake generator strength.

### Millstone recipe

Open the millstone's native block inventory using its primary interaction. Insert:

| Input | Amount | Output |
|---|---:|---|
| `Plant_Crop_Wheat_Item` | 10 | `Ingredient_Flour` ×1 |

The current recipe requires at least 6 RPM and 8 Nm and takes 3 seconds of powered processing. The item container is native Hytale storage; recipe progress is stored on the machine block entity.

Expected checks:

1. The wheel's output is zero when no qualifying water gradient is present.
2. With a qualifying gradient, the shaft route transfers power to the gear housing and millstone.
3. The millstone consumes exactly 10 wheat when a batch starts.
4. After 3 seconds of valid power, one flour is inserted.
5. Removing power pauses an active batch; it must not consume the input again.
6. A full output inventory must not duplicate or discard the completed output.

## 3. Other currently implemented Foundation recipes

| Machine | Input | Output | Minimum power | Time |
|---|---|---|---:|---:|
| Crushing wheels | `Ore_Copper` ×1 | `Frontier_Crushed_Copper_Ore` ×2 | 8 RPM / 12 Nm | 4 s |
| Crushing wheels | `Rubble_Lime` ×1 | `Frontier_Limestone_Powder` ×2 | 8 RPM / 10 Nm | 3 s |
| Mechanical presser | `Ingredient_Bar_Iron` ×2 | `Frontier_Iron_Plate` ×1 | 4 RPM / 30 Nm | 5 s |
| Mixer | Limestone powder ×2 + 1 unit network water | Frontier Mortar ×2 | 8 RPM / 10 Nm | 6 s |
| Saw | `Frontier_Iron_Plate` ×1 | `Frontier_Metal_Strip` ×2 | 8 RPM / 8 Nm | 4 s |
| Drill | `Frontier_Metal_Strip` ×2 | `Frontier_Gear_Blank` ×1 | 8 RPM / 10 Nm | 5 s |
| Crafting grid | `Frontier_Gear_Blank` ×1 + `Frontier_Iron_Plate` ×1 | `Frontier_Gear` ×1 | 10 RPM / 20 Nm | 6 s |

The mixer is not part of the first test because player-facing tank fill/drain interactions are not implemented yet. Its fluid-port recipe integration is automated-test covered, but it is not yet possible to fill the port through a supported player interaction.


The saw and drill now have native four-slot containers and the same persistent recipe-progress component as the millstone and presser. They can be tested as a powered production line: presser → saw → drill → crafting grid. The crafting grid assembles the drilled blank and an iron plate into a finished Frontier Gear. Their output item assets inherit the existing Frontier iron-plate material appearance.

The Industrial Basin now exposes both a four-slot native item inventory and its 100-unit fluid storage port, so solid ingredients and network fluid can be held by the same block.

## 4. Current limits to record during testing

- Waterwheel input needs live-server calibration against actual river layouts.
- Kinetic network and shaft discovery are bounded and only inspect loaded chunk storage.
- The current machine runtime recalculates networks at up to 4 Hz.
- Powered conveyors move one item per transfer interval between adjacent native block inventories along their rotated local +X axis. They only inspect already-loaded neighbouring block storage; each belt has a one-slot buffer.
- Funnels and tunnels use the same bounded one-slot directional buffer passively, without kinetic power. Filtering and branch routing are not implemented.
- All 40 machine, shaft, and vehicle assets now have looping motion clips; these clips are asset-defined and are not yet synchronized to powered/idle state. See [Animation System](ANIMATION_SYSTEM.md).
- Hand crank and windmill environmental input are not yet connected to a player/world input source.
- Tank fill/drain interactions and a fluid-level display are not yet implemented.
- Vehicle controls, advanced machine automation, and the remaining production recipes are outside this first test.

## 5. Report template

When testing on a live server, record:

- Hytale server build:
- Plugin JAR commit:
- Startup recipe count:
- Waterwheel location/layout:
- Whether the wheel starts:
- Shaft axis and number of segments:
- Whether the gear housing and millstone receive power:
- Millstone input/output counts:
- Behavior after power is removed:
- Any server log errors:

Do not mark the first test as passed until the above behavior has been observed on a running Hytale server.
