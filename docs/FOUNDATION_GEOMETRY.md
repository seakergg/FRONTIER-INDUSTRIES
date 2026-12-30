# Foundation Machinery — Geometry Pass

All 24 Module I machines now use machine-specific silhouettes instead of a shared generic frame. Each model is built from original cuboids with named pivots that match its animation clip. Geometry includes distinct frames, housings, drums, blades, vats, pipe fittings, tanks, presses and engine assemblies. Models retain the common 32-unit block coordinate convention and shared material atlas.

| Machine | Primary animated pivot | Geometry signature |
|---|---|---|
| waterwheel | WheelRotor | Machine-specific body and moving assembly |
| hand_crank | CrankRotor | Machine-specific body and moving assembly |
| windmill_shaft | WindRotor | Machine-specific body and moving assembly |
| gear_housing | InputShaft | Machine-specific body and moving assembly |
| mechanical_presser | Flywheel | Machine-specific body and moving assembly |
| conveyor_belt | DriveRoller | Machine-specific body and moving assembly |
| mixer | MixerShaft | Machine-specific body and moving assembly |
| industrial_basin | BasinBody | Machine-specific body and moving assembly |
| millstone | UpperStone | Machine-specific body and moving assembly |
| crushing_wheels | LeftCrusher | Machine-specific body and moving assembly |
| saw | SawDisk | Machine-specific body and moving assembly |
| drill | CutterHeadPivot | Tracked tunnel-boring chassis with an eight-tooth shielded cutter head |
| encased_fan | FanRotor | Machine-specific body and moving assembly |
| deployer_arm | DeployPivot | Machine-specific body and moving assembly |
| robot_arm | ShoulderPivot | Machine-specific body and moving assembly |
| fluid_pipe | PipeRoot | Machine-specific body and moving assembly |
| pump | PumpRotor | Machine-specific body and moving assembly |
| tank | TankLid | Machine-specific body and moving assembly |
| spout | SpoutValve | Machine-specific body and moving assembly |
| funnel | FunnelGate | Machine-specific body and moving assembly |
| tunnel | TunnelGate | Machine-specific body and moving assembly |
| crafting_grid | GridPress | Machine-specific body and moving assembly |
| steam_boiler | PressureValve | Machine-specific body and moving assembly |
| steam_engine | PistonRod | Machine-specific body and moving assembly |

This is a first detailed blockout pass: proportions and silhouette are differentiated, while final in-game fit, UV appearance, animation playback and Blockbench editor compatibility still require Hytale runtime validation.
