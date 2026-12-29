# Mechanical System — Shared Foundation

The kinetic graph is a deterministic directed acyclic network. Each driven node has one driver; cycles and multiple drivers are rejected. Output RPM equals input RPM multiplied by the ratio. Torque is divided by ratio, multiplied by transmission efficiency, then reduced by machine load. Overspeed and overload stall the node and its downstream branch.

The machine catalog contains 36 profiles across FOUNDATION (24), ESSENCE (6), and VEHICLES (6). Every profile includes its stable ID, asset ID, module, generator flag, operating limits, baseline output, pivot name, pivot coordinates, and hierarchy.

Models use 32 units per block and a 1 texel/model-unit target. The six-tile atlas is shared across all three modules. All 40 machine, shaft, and vehicle assets have named-pivot looping Blocky animation clips. The clips now include full rotation cycles, conveyor belt motion, reciprocating press and steam-engine pistons, and valve/gate/arm motion. See [Animation System](ANIMATION_SYSTEM.md).

The Hytale runtime includes loaded-world waterwheel sampling, physical shaft discovery, machine-specific transmission profiles, live kinetic animation speed control, player-driven hand-crank input, persistent native machine inventories, eight validated recipe definitions across seven recipe machines, powered rotation-aware conveyor transfer, passive funnel/tunnel item routing, dual item/fluid storage on the Industrial Basin, and a reusable 100-unit fluid canister for tank/basin transfers. The water sampler, block placement, inventory transfer, canister interaction chain, and animation rendering still require live-server validation. Direct world-water intake, fluid-level display, windmill power input, and native vehicle physics remain incomplete.
