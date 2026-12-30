# FRONTIER INDUSTRIES — Complete Machine Park

## Module I — Foundation machinery (24)

| Machine | Pivot | Coordinates | Silhouette |
|---|---|---|---|
| Machine_Waterwheel | WheelRotor | 0,0,0 | Standalone eight-bucket water rotor; no support frame |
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
| Machine_Drill | CutterHeadPivot | 0,12,0 | Tracked tunnel boring machine with shielded multi-tooth cutter head |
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
| Machine_Steam_Boiler | PressureValve | 0,14,0 | Boiler drum with gauge, safety valve, sixteen hoop rivets and four foot mounting bolts |
| Machine_Steam_Engine | PistonRod | -12,0,0 | Horizontal steam cylinder and flywheel with front/rear axle stubs, paired bronze shaft collars and four symmetric hub bolts, fixed split bearing housings with paired pedestals and bolted caps, separate bronze oil-cup bases, reservoirs, caps and sight plugs with a uniquely named animated piston mesh |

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

## Detailed model pass

The first geometry pass adds machine-specific fittings rather than applying one generic decoration set to every machine. The additions include forged mounting plates, bearing caps, shaft collars, inspection latches, frame ribs, fasteners, drain valves, pressure fittings, belt cleats, guarded rotor details, hinge barrels and material-retaining rings.

### Foundation model detail inventory

| Model | Added mechanical detail |
|---|---|
| Waterwheel | Eight-part outer rim, eight spokes, eight bucket paddles, bronze hub, paired bucket side straps and retaining lips; centered 3×3×1 rotor assembly |
| Hand Crank | Bearing collar, hub cap, four mounting fasteners, lengthened oak grip, bronze ferrule and end retainer parented to the rotating crank |
| Windmill Shaft | Hub face plate, hub bolts, four sail-edge reinforcements, eight oak sail spars and four bronze root clamps carried by the rotor |
| Gear Housing | Case ribs, inspection latch, shaft collars and cover bolts |
| Mechanical Presser | Bed rim, foot pads, ram guides and flywheel rivet |
| Conveyor Belt | Frame crossbars, rail rivets and cleats parented to the animated top belt |
| Millstone | Grinding ring, feed collar and four stone fasteners attached to the upper stone |
| Crushing Wheels | Bearing caps attached to their respective crusher pivots, reinforced feet and top bolts |
| Mixer | Four support legs, drain spout, drain valve and rim bolts |
| Saw | Table fasteners, fence clamps, rear blade guard and arbor cap attached to the saw disk |
| Drill | Base fasteners, chuck collar attached to the spindle and table clamps |
| Encased Fan | Duct corner reinforcement, rotor hub cap, protective rotor guard bars, four reinforced blade tips and eight front/rear motor-corner fasteners |
| Robot Arm | Base rim, shoulder and elbow bearing caps, cable conduit, wrist collar and gripper fingers |
| Deployer Arm | Base rim, column bands, pivot cap, wrist collar and deploy jaws |
| Fluid Pipe | End flanges, flange bolts and inspection band |
| Pump | Base rims, cylinder caps, gauge housing, inlet/outlet flanges, paired bronze cylinder bands and four front fasteners | Twin reciprocating piston heads, long piston rods, rod collars and cylinder packing rings; piston assemblies are separate animated pivots |
| Tank | Upper/lower hoops with eight bronze rivets each, four sight-glass fasteners, drain valve, gauge bezel and lid clamps |
| Spout | Mount clamps, bronze stem collar, reinforced outlet flange with four bolts, rotating four-spoke valve wheel and grips, outlet lip |
| Funnel | Four top-rim pieces, neck band, four sloped body braces, six rim fasteners and gate stop latch |
| Tunnel | Roof ribs, paired upper/lower post bands, six bronze frame fasteners, reinforced post feet, gate bearings and floor guides |
| Industrial Basin | Rim fasteners, drain handle/support and outer feet |
| Crafting Grid | Base rims, grid dividers, press guides, four bronze frame bands and four base mounting bolts |
| Steam Boiler | Drum hoops, firebox rim, chimney band, safety lever and gauge fittings |
| Steam Engine | Axle-aligned flywheel, opposed cylinder end caps with eight symmetric face fasteners and paired radial reinforcement bands, top-mounted steam inlet neck and pipe with four-bolt flange, paired bronze union collars with four symmetric fasteners, underside inspection plate, 6-unit eccentric throw, 12-unit connecting rod, bronze crank bearings, moving crosshead shoe with retainers, paired fixed guide rails repositioned to cover the complete 12-unit piston stroke, 18-unit bronze wear strips, end clamps at both rail ends, full-cycle crosshead clearance validation, paired moving wear pads and lubrication cups, individually capped big-end and small-end bearings with symmetric bolt pairs, reinforced connecting-rod web, paired side ribs and four rib fasteners, kinematically verified 12-unit slider-crank stroke, rod angle and coaxial crank-pin/big-end alignment across 33 evenly spaced cycle keyframes |

### Essence model detail inventory

| Model | Added mechanical detail |
|---|---|
| Mechanical Grinder | Bowl rim, feed hinges, grind-wheel hub, foot rivets and bowl drain |
| Flame Enchanter | Pedestal/column collars, focus fasteners, rune plate and containment brace |
| Flame Forge | Reinforced feet, firebox rim, anvil rivets and chimney band |
| Printing Press | Bed rails, guide bolts, feed-roller caps and lamp housing rim |
| Essence Trapdoor | Hatch plate, three hinge barrels, latch plate and latch pin |
| Essence Lantern | Foot/cap bands, cage braces, handle loops and core retainer |

### Precision model corrections

The Robot Arm uses a nested shoulder, upper-arm, elbow and wrist hierarchy. Its parallel gripper has two independent finger pivots, each carrying its own finger and contact pad. The Drill is a tracked tunnel-boring machine with a shielded cutter head, eight rim segments and eight cutting teeth; it is not a column drill. The cutter assembly rotates as one dedicated pivot. The Mechanical Presser flywheel now rotates around its transverse X axle, matching the disc plane; its ram retains a separate guided vertical stroke. The Mixer uses a vertical Y-axis shaft with two crossed paddles, and its rotation track is checked against that axis. The Millstone rotor body has a unique child-node name beneath its animated UpperStone pivot. The paired Crushing Wheels use depth-running Z-axis drums with four radial tooth rails per drum and counter-rotating tracks. The Saw blade is a thin YZ-plane disc and now spins around its X-axis arbor. The Pump rotor's flywheel is a thin XY-plane disc driven around its Z axle. The Encased Fan retains four independent radial blades on its Z-axis rotor; each blade now has a separate reinforced tip cap, and the duct motor housing has fasteners at all four corners on both faces. The Pump now has two separate piston assemblies inside its twin cylinders: each assembly contains a broad piston head, a long guided rod, a collar and a packing ring at the cylinder cap. The pistons travel in opposite phases so one advances while the other returns. Their head and rod surfaces use separate aligned tiles from the existing 768×128 industrial atlas; this is a UV/material separation, not a new atlas image. The Tunnel Drill cutter animation was corrected to continue through 270 degrees before completing a full revolution; the previous final quarter-turn reversed direction.

### Animation hierarchy alignment

Moving fittings are children of the corresponding animated pivot so they follow the actual machine motion instead of remaining visually detached. This includes the windmill sail edges, conveyor cleats, press flywheel rivet, saw arbor cap, drill chuck collar, crusher bearing caps, millstone ring/bolts, steam-engine flywheel details, spout valve wheel, funnel gate latch, trapdoor hinge assembly and lantern core retainer.

The asset test suite checks the named animation pivots and the moving-detail parent relationships. This verifies JSON hierarchy consistency; it does not replace visual inspection in Hytale 0.9.0. Collision bounds, placement orientation, shading, UV appearance and runtime-driven animation still require in-game verification.

## Shared texture rules

Atlas: 768×128 RGBA; six individually shaded 128×128 material tiles, offsets 0, 128, 256, 384, 512, 640. Iron uses panel seams and rivet rhythm; bronze has patinated bands; oak has directional grain; rubber/leather has a woven repeat; essence uses restrained faceted glow; waxed canvas has a woven grid. Sampling is nearest-neighbour with hard pixel boundaries.
- Forged iron: #3B4048 / #23262E / #59616B
- Patina bronze: #9E6B43 / #663E2A / #C99563
- Raw oak: #7A5638 / #4D3222 / #A17750
- Rubber/leather: #2E292B / #1A1619 / #4A4142
- Essence: #2EB8AC / #1A6B70 / #78F0DC
- Waxed canvas: #D4C3A1 / #9C8768 / #F0E5C9

32 model units = one block; target 1 texel per model unit. Nearest-neighbour only. Keep pixel edges hard, bevel bands one pixel wide, and use restrained hue shifts only. Every animated node has a matching case-sensitive named pivot and a paired Blocky animation track. The automated model audit now reads the actual 768×128 industrial atlas and rejects UV tile offsets whose full 128×128 region would extend beyond its pixel bounds, including nested model nodes. Conveyor rollers use a 22×5×5 transverse axle profile; their dedicated parent pivots rotate around local X, while the roller bodies retain unique child-node names. This keeps the roller axis across the belt width and the belt travel direction along local Z.

Vehicle profile JSON is a mod-owned transport configuration schema, not a native Hytale NPC/entity definition. Native vehicle spawning, seats, physics and control still require runtime implementation.


### Waterwheel dimensions

The Waterwheel is authored for a 3×3×1 block envelope (48×48×16 model units). The eight rim segments, spokes and water buckets remain attached to the animated `WheelRotor`; the axle is limited to 16 model units in depth and centered on the block plane. The automated geometry test now transforms every nested box corner through its parent quaternion and verifies the complete assembly remains inside ±24 X/Y and ±8 Z, including the bucket straps and retaining lips. Its block item continues to use the existing industrial atlas and waterwheel animation.
The Steam Engine animation audit also verifies that every animated node name resolves to a unique model node, every keyframe lies inside the declared timeline, channel timestamps are strictly increasing, all numeric deltas are finite, and every orientation quaternion is normalized. This is a structural asset check; in-game motion and collision behavior still require Hytale validation.
The crosshead geometry audit now evaluates all 33 piston positions against the fixed guide rails. It verifies 0.05-unit vertical running clearance on both sides, confirms the shoe remains fully supported across the complete 12-unit stroke with at least 1.5 units of rail-end margin, and rejects animation tracks on the stationary guide rails.
The Steam Engine crosshead audit additionally verifies mirrored front/rear bronze wear pads, symmetric upper/lower retainers, matching retainer dimensions, and inherited motion through the PistonRod parent rather than duplicate child animation tracks. Grease cups and wear hardware are required to remain in the moving crosshead hierarchy.
The Steam Engine connecting-rod audit now verifies that the beam endpoints coincide exactly with the small-end and big-end bearing centers, both bearing caps are centered on their housings, paired fasteners are mirrored, and the 33 sampled connecting-rod orientations remain normalized. All fittings inherit the single ConnectingRodPivot transform so the linkage cannot drift through independent animation tracks.
A full-cycle linkage regression test now evaluates all 33 synchronized samples together: the rotating eccentric pin, sliding piston position, and connecting-rod orientation must close at the same world-space point within 0.00002 model units. It also checks that the connecting rod retains its 12-unit center-to-center length throughout the sampled revolution.
The Steam Engine animation interpolation regression test samples each interval between the 33 synchronized keyframes at 25%, 50%, and 75%. It linearly interpolates piston travel and the shared-axis flywheel/connecting-rod angles, then measures the world-space closure error between the connecting rod and eccentric pin. The accepted maximum is 0.05 model units; the midpoint sample of the current curve peaks at approximately 0.0431 units.
The Steam Engine UV audit now checks six-face material coherence for every box node: all six faces on a single part must reference the same atlas tile. It also pins key structural, moving, and bearing components to their intended industrial atlas rows/columns so later model edits cannot silently swap their material families.
