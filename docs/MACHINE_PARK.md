# FRONTIER INDUSTRIES — Complete Machine Park

## Module I — Foundation machinery (24)

| Machine | Pivot | Coordinates | Silhouette |
|---|---|---|---|
| Machine_Waterwheel | WheelRotor | 0,0,-4 | A-frame water power rotor |
| Machine_Hand_Crank | CrankRotor | -10,0,0 | Wall-mounted manual crank |
| Machine_Windmill_Shaft | WindRotor | 0,0,0 | Four-sail wind rotor |
| Machine_Gear_Housing | InputShaft | -17,0,0 | Enclosed opposed-shaft gearbox |
| Machine_Mechanical_Presser | Flywheel | -16,9,0 | Twin-column press and ram |
| Machine_Conveyor_Belt | DriveRoller | -18,-1,0 | Low conveyor with rubber belt loop |
| Machine_Mixer | MixerShaft | 0,12,0 | Vat mixer with twin paddles |
| Machine_Basin | BasinBody | 0,-3,0 | Open processing vat with drain |
| Machine_Millstone | UpperStone | 0,5,0 | Paired millstones and feed hopper |
| Machine_Crushing_Wheels | LeftCrusher | -7,0,0 | Twin toothed crusher drums |
| Machine_Saw | SawDisk | 0,3,0 | Guarded vertical circular saw |
| Machine_Drill | DrillSpindle | 0,12,0 | Column drill and feed lever |
| Machine_Encased_Fan | FanRotor | 0,0,0 | Ducted fan with recessed rotor |
| Machine_Deployer_Arm | DeployPivot | 0,8,0 | Articulated tool placement arm |
| Machine_Robot_Arm | ShoulderPivot | -8,8,0 | Three-joint workshop arm |
| Machine_Fluid_Pipe | PipeRoot | 0,0,0 | Pipe section with bronze collars |
| Machine_Pump | PumpRotor | 0,0,0 | Twin-cylinder reciprocating pump |
| Machine_Tank | TankLid | 0,13,0 | Riveted cylindrical tank |
| Machine_Spout | SpoutValve | 0,0,0 | Filling nozzle with lever valve |
| Machine_Funnel | FunnelGate | 0,-8,0 | Tapered hopper with sliding gate |
| Machine_Tunnel | TunnelGate | 0,0,0 | Framed logistics tunnel |
| Machine_Crafting_Grid | GridPress | 0,6,0 | Nine-cell assembly table |
| Machine_Steam_Boiler | PressureValve | 0,14,0 | Boiler drum with gauge and safety valve |
| Machine_Steam_Engine | PistonRod | -12,0,0 | Horizontal steam cylinder and flywheel |

## Module II — Essence industry (6)

| Machine | Pivot | Coordinates | Silhouette |
|---|---|---|---|
| Essence_Mechanical_Grinder | GrindWheel | 0,8,0 | Essence grinding wheel and bowl |
| Essence_Flame_Enchanter | FlameCore | 0,8,0 | Contained essence flame and focus ring |
| Essence_Flame_Forge | ForgeCore | 0,0,0 | Essence furnace and anvil |
| Essence_Printing_Press | PrintRam | 0,12,0 | Essence-lit flatbed printing press |
| Essence_Trapdoor | HatchPivot | 0,0,0 | Hinged hatch with essence inset |
| Essence_Lantern | LanternCore | 0,0,0 | Bronze cage lantern with essence core |

## Module III — Air and water transport (6)

| Vehicle | Pivot | Coordinates | Silhouette |
|---|---|---|---|
| Vehicle_Biplane | Propeller | 0,0,18 | Timber and canvas two-wing scout aircraft |
| Vehicle_Airship | PropellerPair | 0,8,0 | Gas envelope airship with gondola and twin props |
| Vehicle_Pedal_Glider | PedalCrank | 0,-4,0 | Pedal-powered open-frame glider |
| Vehicle_Quadrotor | RotorFrontLeft | -12,5,-12 | Four guarded lift rotors and cabin |
| Vehicle_Water_Cargo_Aircraft | Propeller | 0,0,20 | High-wing cargo plane with floats |
| Vehicle_Sky_Freighter | PropellerLeft | -20,0,0 | Non-combat cargo airship with large gondola |

The requested air warship concept is represented as a non-combat sky freighter. It has no weapon mounts or combat systems.

## Shared texture rules

Atlas: 768×128 RGBA; six individually shaded 128×128 material tiles, offsets 0, 128, 256, 384, 512, 640. Iron uses panel seams and rivet rhythm; bronze has patinated bands; oak has directional grain; rubber/leather has a woven repeat; essence uses restrained faceted glow; waxed canvas has a woven grid. Sampling is nearest-neighbour with hard pixel boundaries.
- Forged iron: #3B4048 / #23262E / #59616B
- Patina bronze: #9E6B43 / #663E2A / #C99563
- Raw oak: #7A5638 / #4D3222 / #A17750
- Rubber/leather: #2E292B / #1A1619 / #4A4142
- Essence: #2EB8AC / #1A6B70 / #78F0DC
- Waxed canvas: #D4C3A1 / #9C8768 / #F0E5C9

32 model units = one block; target 1 texel per model unit. Nearest-neighbour only. Keep pixel edges hard, bevel bands one pixel wide, and use restrained hue shifts only. Every animated node has a matching case-sensitive named pivot and a paired Blocky animation track.

Vehicle profile JSON is a mod-owned transport configuration schema, not a native Hytale NPC/entity definition. Native vehicle spawning, seats, physics and control still require runtime implementation.
