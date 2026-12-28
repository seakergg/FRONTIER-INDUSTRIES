# Mechanical System — Shared Foundation

The kinetic graph is a deterministic directed acyclic network. Each driven node has one driver; cycles and multiple drivers are rejected. Output RPM equals input RPM multiplied by the ratio. Torque is divided by ratio, multiplied by transmission efficiency, then reduced by machine load. Overspeed and overload stall the node and its downstream branch.

The machine catalog contains 36 profiles across FOUNDATION (24), ESSENCE (6), and VEHICLES (6). Every profile includes its stable ID, asset ID, module, generator flag, operating limits, baseline output, pivot name, pivot coordinates, and hierarchy.

Models use 32 units per block and a 1 texel/model-unit target. The six-tile atlas is shared across all three modules. Rotors, rollers, shafts, pistons, valves, gates, arms and propellers use named pivots with paired Blocky animation clips.

Environmental wind/water sampling, live block states, item/fluid transfer, recipe execution and native vehicle physics still require verified Hytale runtime integration and in-game validation.
