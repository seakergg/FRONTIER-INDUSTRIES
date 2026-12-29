# Machine Animation System

## Asset coverage

All 40 machine, shaft, and vehicle assets have a matching `.blockyanim` clip. Clips use named nodes from their `.blockymodel` hierarchy and are validated by `MachineAssetReferenceTest`.

The animation clips use `formatVersion: 1`, explicit durations, sorted keyframes, and `holdLastKeyframe: false` for looping motion. Hytale block animation clips run at 60 frames per second; a non-holding clip loops after its duration.

## Mechanical motion

The current animation pass replaces the earlier single-quarter-turn placeholders with continuous motion cycles:

- Waterwheel, hand crank, wind rotor, shafts, gearbox, millstone, crushing wheels, saw, drill, fan, pump, mixer, and vehicle propellers use full rotation cycles.
- Conveyor rollers rotate while the belt surface scrolls its UV offset.
- The mechanical presser and crafting grid use reciprocating ram motion.
- The steam engine animates its flywheel and piston rod.
- The boiler animates its pressure and safety valves.
- Deployer and robot arms, gates, valves, and Essence components use bounded pivot, slide, or pulse motion.

## Runtime boundary

These are asset-side looping clips referenced by the block definitions. They are not yet synchronized to live kinetic power, recipe progress, weather, fluid volume, or player input. A machine may therefore show its visual loop while idle. The next animation-runtime milestone is a server-authoritative running/idle state that selects the correct block animation without forcing chunk loads.

## Validation

The automated asset test checks:

- all 40 animation files exist;
- each clip has a positive duration and loops;
- each animated node has at least two motion keyframes;
- keyframes are ordered and remain within the clip duration;
- every animated node name resolves to the corresponding model hierarchy.