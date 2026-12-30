# FRONTIER INDUSTRIES

A Hytale industrial-automation expansion built around mechanical power, production chains, exploration, rare resources, research, settlements, transport, and a player-driven economy.

**Version:** 0.9.0  
**Status:** Early development / pre-release

> This README is the canonical project scope and development checklist. Future implementation work must follow it. Update status whenever a system changes. A model, item definition, or design document alone does not mean a feature works in-game.

## 1. Design goals

FRONTIER INDUSTRIES takes broad conceptual inspiration from mechanical factory-building games, including Create's rotational power, connected machinery, logistics, and production-line concepts. It is an independent Hytale project.

- All code, models, textures, animations, names, recipes, sounds, and interfaces must be original.
- Do not copy Create source assets, models, textures, sounds, branding, or distinctive UI.
- Preserve Hytale's visual language, proportions, block readability, and performance expectations.
- Machines must form useful production chains, not exist only as decorative blocks.
- Automation must support exploration, not replace it. Advanced production requires discoveries, regional materials, and blueprints.
- Server-authoritative state, safe persistence, multiplayer correctness, and configurable balancing are mandatory.
- Never claim live-game functionality until it has been verified on a real Hytale server.

## 2. Core gameplay pillars

1. **Mechanical automation:** rotational power, shafts, gears, machines, item transport, fluids, and production lines.
2. **Exploration:** biome-specific resources, ruins, expeditions, discoveries, and machine blueprints.
3. **Essence industry:** rare essence processing, specialized machinery, and advanced crafting.
4. **Transport:** player-operated and cargo-oriented civilian vehicles.
5. **Research:** technology tiers, unlockable recipes, and discoveries.
6. **Settlements:** workshops, factories, warehouses, logistics hubs, and shared infrastructure.
7. **Multiplayer economy:** player balances, trading, shops, auctions, jobs, and server-configurable economic controls.

## 3. Complete machine and vehicle scope

### Module A — Foundation machinery

| Machine | Intended gameplay role |
|---|---|
| Waterwheel | Converts suitable flowing water into rotational power |
| Hand crank | Provides low-output manual mechanical power |
| Windmill shaft | Transfers power from wind-driven assemblies |
| Gear housing | Changes rotational speed, torque, and direction |
| Mechanical press | Applies mechanical force to process items |
| Conveyor belt | Moves item stacks along a defined route |
| Mixer | Combines ingredients in a processing vessel |
| Industrial basin | Holds ingredients and processing fluids |
| Millstone | Grinds suitable raw materials |
| Crushing wheels | Performs heavier crushing and material preparation |
| Mechanical saw | Cuts logs and other supported materials |
| Mechanical drill | Extracts or processes supported blocks under controlled rules |
| Encased fan | Uses directed airflow for supported processing recipes |
| Deployer arm | Places or uses supported items as part of automation |
| Robot arm | Transfers items between defined interaction points |
| Fluid pipe | Connects fluid-capable machines and storage |
| Pump | Moves fluids through a connected pipe network |
| Fluid tank | Stores and exposes measurable fluid capacity |
| Spout | Outputs fluids into compatible targets |
| Funnel | Inserts or extracts items at machine interfaces |
| Tunnel | Routes items between conveyor or logistics segments |
| Mechanical crafting grid | Provides an interface for automated crafting |
| Steam boiler | Produces usable steam from supported fuel and water inputs |
| Steam engine | Converts steam supply into rotational power |

The mixer and industrial basin are separate functional parts, making 24 Foundation entries.

### Module B — Essence industry

| Machine | Intended gameplay role |
|---|---|
| Essence grinder / dismantler | Processes eligible items into essence-related materials |
| Flame enchanter | Applies supported essence-based item enhancements |
| Flame forge | Produces advanced components using heat and essence |
| Essence printing press | Manufactures patterns, plates, or research components |
| Essence trapdoor | Provides a specialized transport or access component |
| Essence lantern | Provides configurable illumination and an essence-powered utility function |

Essence machinery must use earned or discovered resources. It must not create unlimited currency or unrestricted rare materials.

### Module C — Civilian transport

All vehicles are designed for travel, exploration, and logistics. They are not combat platforms.

| Vehicle | Intended gameplay role |
|---|---|
| Biplane | Small fixed-wing exploration aircraft |
| Airship | Large, slow aerial transport |
| Pedal glider | Low-tech personal gliding craft |
| Quadrotor | Compact powered aerial utility craft |
| Water cargo aircraft | Civilian transport for routes involving water |
| Sky freighter | Large non-combat aerial cargo carrier |

Vehicle work includes controls, movement, collision handling, passenger rules, storage, fuel or energy balancing, persistence, and multiplayer synchronization. No weapon systems or combat equipment are part of this project.

## 4. Required gameplay systems

These are project requirements, not claims that all systems are already implemented.

### 4.1 Rotational power and kinetic networks

- Connect machines through compatible shafts, gear housings, and transmission components.
- Track RPM, torque, direction, load, and efficiency.
- Support gear ratios, direction changes, branching, and valid network topology.
- Detect disconnected networks, conflicting drivers, cycles, overload, and overspeed.
- Provide readable machine status and failure feedback.
- Make generators respond to actual world inputs such as water flow or wind.
- Persist machine configuration and runtime state across chunk unloads and server restarts.
- Keep calculations deterministic and efficient; avoid per-frame world scans.

### 4.2 Item logistics

**Implemented first slice:** powered conveyor, robot-arm, and deployer-arm item hand-offs plus passive funnel/tunnel transfer use bounded native inventories. Robot Arm pickup/drop offsets (1–8 blocks) and a 32-entry whitelist/blacklist pickup filter are persisted in its runtime component. The deployer is currently a powered item relay; world-block placement and item-use automation are not implemented. See [Logistics transport](docs/LOGISTICS_TRANSPORT.md) for placement rules and current limits.

- Move items on conveyors and through tunnels, funnels, and robot/deployer interfaces.
- Support insertion, extraction, filtering, routing, and machine input/output rules.
- Prevent item duplication, loss, deadlocks, and unbounded entity creation.
- Define behavior at chunk borders, unloaded chunks, and blocked routes.
- Make transport throughput and processing speed configurable and testable.

### 4.3 Fluids and steam

- Define fluid identity, quantity, capacity, and transfer rules.
- Connect pipes, pumps, tanks, spouts, basins, boilers, and compatible machines.
- Support direction, flow limits, pressure or equivalent transfer constraints, and backflow rules where appropriate.
- Persist fluid contents and avoid duplication or deletion during chunk transitions.
- Make steam generation depend on valid inputs and balanced conversion rules.
- Use only verified Hytale APIs; do not invent world-fluid or block-access methods.

### 4.4 Processing and production chains

**Implemented first slice:** the mechanical crafting grid assembles a drilled gear blank and iron plate into a finished Frontier Gear. See [Machine processing](docs/MACHINE_PROCESSING.md) for the current recipe list.

- Implement recipes for grinding, crushing, pressing, sawing, mixing, drilling, fan processing, forging, printing, and automated crafting.
- Support multiple input/output slots, processing duration, power demand, and fluid requirements.
- Define by-products and failure behavior explicitly.
- Allow several machines to form multi-stage production lines.
- Make recipes data-driven and server-configurable.

### 4.5 Machine animation and interaction

- Animate meaningful moving parts: wheels, shafts, press rams, rollers, gears, fans, arms, rotors, and vehicle components.
- Keep animation pivots aligned with model hierarchy and actual machine state.
- Provide idle, running, blocked, disabled, and overloaded states.
- Add interaction screens for configuration, inventory, filters, status, and safe controls.
- Avoid excessive particles, unnecessary ticking, and expensive synchronization.

### 4.6 Vehicles and moving structures

- Implement spawning, ownership/access rules, controls, movement, collision, passengers, cargo, and persistence.
- Synchronize movement and state correctly in multiplayer.
- Build against documented Hytale APIs and stable supported entry points.
- Bounded chunk-grid/entity capabilities may be relevant to moving structures, but unstable or development-only APIs must not be production requirements.
- Vehicle designs remain civilian transport and logistics craft.

### 4.7 Exploration, resources, and blueprints

- Add biome-specific rare resources and materials.
- Add ruins, expedition rewards, discoveries, and machine blueprints.
- Gate advanced recipes behind exploration and research.
- Avoid making automation the only viable progression path.
- Keep rare resource generation controlled and server-configurable.

### 4.8 Essence progression and research

- Implement earned research progression, unlock prerequisites, technology tiers, and recipe availability.
- Connect Essence machines to actual input/output recipes and progression.
- Provide clear unlock feedback and prevent duplicate or invalid unlock state.

### 4.9 Settlements and multiplayer infrastructure

- Support shared factories, warehouses, transport routes, and settlement infrastructure.
- Define permissions for machine use, configuration, storage, and ownership.
- Ensure machine state is server-authoritative.
- Handle chunk loading/unloading, player disconnects, server restarts, and concurrent access.
- Protect against item duplication, economic exploits, and unauthorized machine access.

### 4.10 Economy

The economy takes broad inspiration from player-driven survival-server economies while remaining original and configurable:

- Player balances and auditable transaction history.
- Player-to-player transfers.
- Auction house with listing fees, limits, and expiration.
- Player-owned shops and buy/sell orders.
- Selling interfaces for eligible resources and crafted goods.
- Jobs and progression rewards for mining, exploration, manufacturing, and trading.
- Wealth leaderboard.
- Configurable taxes, fees, currency sinks, transfer limits, and anti-inflation controls.

The economy is a gameplay trading system, not real-money wagering or gambling. Avoid unlimited currency creation and pay-to-win dependencies.

### 4.11 Ore and resource progression

The mod must expand beyond the existing Zinc ore. Planned custom ores are Zinc, Nickel, Aetherium, and Volcanic Iron. Vanilla Iron, Copper, Silver, Gold, and Cobalt must be reused where available rather than duplicated. Cobalt is already a vanilla resource (`Ore_Cobalt`), so FRONTIER INDUSTRIES will not register a second Cobalt ore. Ancient Components remain rare ruin/exploration loot, not a normal ore vein.

**Texture rule:** use the vanilla Hytale Silver ore texture as the visual template. Duplicate it for each custom ore and recolor only the ore inclusions with hue-shifted shadows/highlights. Preserve the rock pixels, dimensions, UV layout, pixel boundaries, and texel density. No blur, resize, smoothing, or noise. The repository currently has a Zinc texture but not a verified Silver source texture; therefore the Silver-based recolor pass is explicitly pending until that source is available. Do not claim existing textures already follow this workflow.

Every custom ore needs a mineable stone block, inventory item, unique recolored PNG, gathering/drop rules, localization, biome/depth distribution, and at least one meaningful recipe. See [Ore and resource progression](docs/RESOURCES_AND_ORES.md). The complete vanilla-versus-mod item review is tracked in [Item asset audit](docs/ITEM_ASSET_AUDIT.md).

### 4.13 Current Foundation machine implementation gaps

The 24-machine Foundation catalogue and native Workbench recipes are present, but implementation is uneven:

- **Encased Fan:** model/animation and recipe exist; airflow-based processing and world interaction are not implemented.
- **Deployer Arm:** currently performs powered item relay between adjacent containers; actual item use and block placement are not implemented.
- **Robot Arm:** performs bounded powered container-to-container transfer with persisted pickup/drop offsets and whitelist/blacklist pickup filtering; player-facing configuration UI and multi-target routing are not implemented.
- **Fluid Pipe / Tank / Pump / Spout:** network, storage, water intake, canister interaction and discrete spout transfer foundations exist; full pressure/backflow, all machine-to-machine transfer paths, and live persistence behavior need validation.
- **Funnel / Tunnel / Conveyor:** basic adjacent-container transfer exists with persisted 32-entry pickup filters and independently configurable insertion/extraction modes; player-facing configuration, route selection, multi-slot throughput, and robust blocked-route behavior remain.
- **Mechanical Crafting Grid:** one gear assembly recipe is implemented; recipe selection/configuration and a broader production catalogue remain.
- **Steam Boiler / Steam Engine:** assets and recipes exist; a deterministic, tested water-to-steam and steam-to-kinetic balance model is implemented. Hytale storage binding, persistent steam state, kinetic generator integration, and live-server verification remain incomplete. See [Steam System](docs/STEAM_SYSTEM.md).
- **Chunk Loader:** holds its containing column resident only; it does not guarantee section ticking or continuous processing.
- **Gear Housing, Mechanical Presser, Millstone, Crushing Wheels, Saw, Drill and Mixer:** processing/runtime coverage is partial and needs more recipes, live input/output verification, and machine-specific failure feedback.
- **All machines:** live Hytale 0.9.0 testing, multiplayer access controls, robust chunk unload/reload persistence, and full status/configuration UI remain incomplete.

### 4.12 Frontier Workbench

Add a dedicated **Frontier Workbench** as the basic mod-specific crafting station. It is separate from the Mechanical Crafting Grid, which remains an automated production machine. The Workbench has its own model and item, timber/forged-iron/bronze visual identity, and uses Hytale's native CraftingBench and SimpleCrafting systems.

The native bench definition, open interaction, station recipe, and 29 machine/component recipes are implemented as item assets. This includes the remaining Foundation utilities (fan, deployer/robot arms, pipe, pump, tank, spout, funnel, tunnel), the mechanical crafting grid, steam boiler/engine, and Chunk Loader. Starter Hand Crank and Waterwheel recipes use vanilla gathering resources and Iron Bars so the first power source does not depend on an already-powered production chain. Research gates, a custom UI, recipe balance validation, and live server verification remain pending. A registered recipe does not imply the corresponding machine's runtime behavior is complete; see the remaining gaps below and [Frontier Workbench](docs/WORKBENCH.md). See [Frontier Workbench](docs/WORKBENCH.md).

## 5. Technology progression

1. **Primitive** — hand-powered tools, basic transport, simple workshops.
2. **Mechanical** — water and wind power, shafts, gears, presses, conveyors, and basic processing.
3. **Industrial** — steam, advanced processing, fluid infrastructure, and larger factories.
4. **Advanced** — efficient automation, specialized machines, and complex logistics.
5. **Ancient Tech** — discoveries and rare materials from exploration, ruins, and Essence systems.
6. **Master Engineer** — endgame factory integration, advanced transport, and high-complexity production.

Higher tiers should unlock new production options, not simply inflate output values.

## 6. Example factory structures

These are buildable layout targets for the mod's structure system or player-built factories. They are schematic top-down plans, not finished in-game structures. Dimensions are approximate and may be adapted to Hytale block scale.

### Structure 1 — Riverside Mechanical Workshop

**Footprint:** approximately 15 × 11 blocks  
**Purpose:** beginner-to-intermediate factory demonstrating water power, mechanical transmission, and a compact processing chain.

Legend: W = waterwheel, S = shaft line, G = gear housing, P = press, M = millstone, C = conveyor, B = basin/mixer, I = input, O = output, # = wall.

~~~text
#################
# I...C...M....O#
#     C         #
# W-S-G---S-P  #
#     |         #
#     +---S-B   #
#         C     #
#         C...O #
#               #
#  Workshop     #
#################
~~~

**Functional flow**
1. The waterwheel supplies the workshop's primary rotational input.
2. Shafts carry power into a gear housing.
3. The gear housing branches power to the millstone and mechanical press.
4. Input items enter on the conveyor and are routed to the selected machine.
5. The basin/mixer provides a second processing route for recipes requiring combined ingredients.
6. Finished products leave through a marked output point.

Required features: safe access to the water source, service space around moving machines, visible shaft routing, accessible input/output points, and a maintenance aisle. The waterwheel only runs when the world sampler confirms a valid water source.

### Structure 2 — Industrial Steam and Logistics Foundry

**Footprint:** approximately 23 × 17 blocks  
**Purpose:** mid-to-late progression factory combining steam generation, bulk processing, item routing, fluid storage, and finished-goods handling.

Legend: T = tank, B = boiler, E = steam engine, G = gear housing, D = drill, X = crushing wheels, P = press, F = fan, C = conveyor, H = funnel/tunnel, O = output, # = wall.

~~~text
#########################
# RAW INPUT      STORAGE#
# C-C-C-C-C-C-C-C-H     #
#       |         |     #
#      D/X        |     #
#       |         v     #
# C-C-C-C-C-C-C  PROCESS#
#       |          |    #
#       v          v    #
#      P/F       MIXING#
#       |          |    #
#       +----C-----+    #
#            |          #
# T---B---E--G---SPLIT  #
#            |          #
#       POWER NETWORK   #
#                       #
# FINISHING       O O   #
#########################
~~~

**Functional flow**
1. Raw materials enter through the receiving conveyor and are routed to drilling or crushing.
2. Prepared materials are directed to pressing, fan processing, or mixing.
3. A tank and boiler supply the steam engine according to supported fluid and fuel rules.
4. The engine drives the gear housing and the factory's mechanical network.
5. Conveyors and funnels/tunnels route processed materials to finishing and storage.
6. Finished goods move to the output and warehouse area.

Required features: separated raw-material and finished-goods routes, accessible boiler/tank maintenance, safe machine clearance, visible power distribution, and room for expansion. The boiler and steam engine must not generate power without valid inputs.

### 6.1 Exploration structures and enemies

The planned exploration set now includes three distinct factory ruins (small Abandoned Field Workshop, medium Derelict Processing Plant, and large Foundry Complex), a two-level Kobold Breachhold dungeon inspired by the vanilla Kobold direction in Out of the Breach, and one original Frontier enemy: the Rivetback salvage scavenger. Reuse vanilla Kobold entities where supported; never duplicate them or copy official assets. The complete layouts, encounter pacing, visual rules, loot limits and implementation gates are specified in [Exploration Structures and Hostile Encounters](docs/EXPLORATION_STRUCTURES.md).

These are design specifications, not finished in-game structures or live enemy spawns. Runtime work is gated on verifying the exact Hytale structure/world-generation/entity APIs and completing the current asset-quality priority.

## 7. Asset and visual standards

- Original Hytale-native .blockymodel, .blockyanim, item/entity definitions, and PNG textures.
- Shared base texture standard: 32×32 pixel detail with consistent texel density; larger atlases may combine multiple material tiles.
- Pixel edges must remain crisp; no blur, resampling halos, noisy gradients, or inconsistent pixel scale.
- Use clean silhouettes, readable machine functions, accurate pivots, and a consistent animation hierarchy.
- Maintain coherent UV layouts and material separation.
- Shared material palette:
  - Forged iron: #3B4048 / #23262E / #59616B
  - Patina bronze: #9E6B43 / #663E2A / #C99563
  - Raw oak: #7A5638 / #4D3222 / #A17750
  - Rubber/leather: #2E292B / #1A1619 / #4A4142
  - Essence: #2EB8AC / #1A6B70 / #78F0DC
  - Waxed canvas: #D4C3A1 / #9C8768 / #F0E5C9
- Use hue-shifted shading and restrained highlights consistent with Hytale's visual style.
- Do not reuse Create models, textures, sounds, or other protected assets.

## 8. Current implementation status

**Modelled does not mean functional in-game.**

| Area | Current status |
|---|---|
| Project scaffold, Java/Gradle build, CI | Implemented |
| Economy balances, transfers, persistence, commands, first-join initialization | Implemented with automated tests; live server behavior not yet verified |
| Kinetic network domain core | Implemented with automated tests; runtime bridge connects face-adjacent machine block entities; shaft/coupling path resolver added but not yet connected to live blocks |
| Foundation machine models and item references | Assets implemented and reference-checked; runtime integration incomplete |
| Essence machine models | Assets implemented; processing behavior incomplete |
| Civilian vehicle models and rotor animation tracks | Assets implemented; vehicle runtime and controls incomplete |
| Persistent machine runtime components | Attached to all 24 Foundation and 6 Essence machine blocks; build and automated tests pass on the latest verified commits |
| Frontier Workbench | Native CraftingBench, SimpleCrafting interaction, craftable station recipe, and 29 machine/component recipes implemented; research gates and live-server verification pending |
| Expanded custom ore family | Design defined; item/block definitions and recolored textures pending |
| Silver-template ore recolor workflow | Defined; verified Silver source texture not yet available |
| Waterwheel fluid sampling | Implemented as a conservative opposing-fluid-level gradient estimate; live-world calibration pending |
| Kinetic network integration with Hytale block entities | First runtime slice implemented: face-adjacent machines, bounded graph discovery, 4 Hz refresh; live-server verification pending |
| Item transport and routing | First slice implemented: powered conveyor/deployer transfer, Robot Arm pick-and-place with configurable offsets and pickup filters, passive funnel/tunnel transfer; adjacent-container routing only, live-server verification pending |
| Fluid network | First runtime slice implemented: persistent storage, powered pump intake, spout output, canister transfer, 2×2 infinite water-source handling for the Frontier canister, and 2×2 infinite water preservation for the vanilla wooden bucket; live-server verification pending |
| Processing recipes and complete production chains | Initial 8-recipe chain plus tested steam-cycle domain model; live-server verification pending |
| Machine state animations and configuration UI | Animation runtime is rate-limited; configuration UI remains incomplete |
| Vehicle movement, cargo, and multiplayer sync | Not implemented |
| Chunk Loader | Single-column keep-loaded runtime with reference-counted leases and break/disable/shutdown cleanup; Workbench recipe registered; live-server verification pending |
| Built-in performance safeguards | Bounded/rate-limited network discovery, logistics, animation writes, cached recipe lookups; live profiling pending |\n| Exploration resources, ruins, and blueprints | Design scope; implementation incomplete |
| Research and technology unlocks | Design scope; implementation incomplete |
| Settlement logistics and permissions | Design scope; implementation incomplete |
| Auction house, shops, jobs, and leaderboard | Design scope; implementation incomplete |

## 9. Mandatory development order

Work in this order unless a documented technical dependency requires a change. Each milestone must compile, pass automated tests, and update this README.

1. **Complete the existing asset-quality pass:** audit every BlockyModel, BlockyAnim, PNG texture, atlas, item icon, UV layout, pivot, node hierarchy, animation target, and asset reference. Fix missing, malformed, visually inconsistent, or case-colliding assets before adding new gameplay systems.
2. **Verify vanilla asset reuse:** compare registered mod items, blocks, resources, and visual assets against Hytale's existing content. Reuse vanilla assets where appropriate; never create duplicate vanilla resources.
3. **Validate the complete asset pack:** run automated model, animation, texture, and reference checks, then perform an in-game visual review on Hytale 0.9.0. Preserve crisp pixel edges and consistent texel density.
4. **Stabilize the runtime foundation:** fix CI, persistent machine components, safe ticking, and block-entity attachment.
5. **Connect and validate placed machines:** complete kinetic networks, shafts/couplings, item logistics, processing, fluids, steam, and machine-specific interactions with conservation and persistence tests.
6. **Complete the Frontier Workbench:** add research/blueprint gates, review recipe balance, and verify multiplayer crafting.
7. **Add custom ore content:** Silver-template recolors, ore blocks/items, biome/depth distribution, drops, and recipes.
8. **Implement Essence production and research:** recipes, unlock requirements, and progression tiers.
9. **Implement civilian vehicles:** movement, controls, cargo, persistence, and multiplayer synchronization using stable Hytale APIs.
10. **Implement exploration and structures:** regional resources, ruins, blueprints, and the two factory structure archetypes above.
11. **Implement Minecraft-style animal breeding:** only after the existing model, texture, animation, and asset-reference work is complete. Start with sheep: each adult sheep separately accepts Wheat, two eligible sheep produce one lamb, and breeding cooldowns and lamb growth are persisted. Build this as a reusable, server-authoritative species/food mapping for later animal support, using verified Hytale 0.9.0 entity APIs.
12. **Complete settlements and multiplayer permissions:** shared factories, warehouses, ownership, and access rules.
13. **Expand the economy:** auction house, shops, jobs, leaderboard, taxes, and anti-inflation balancing.
14. **Balance, optimize, and release:** performance profiling, compatibility checks, server tests, documentation, and release packaging.

Do not start deferred animal breeding or add decorative asset volume while existing required assets remain incomplete. Asset completeness and quality take priority.

## 10. Engineering rules

- Check current official Hytale documentation and actual dependency signatures before using an API.
- Do not invent class names, methods, package names, or event behavior.
- Prefer stable supported APIs; isolate experimental APIs behind clear adapters.
- Keep domain logic testable independently of Hytale runtime integration.
- Use server-authoritative state and validate all inputs at system boundaries.
- Persist state safely and handle corrupt or outdated data with explicit migration behavior.
- Avoid expensive per-block scans, unnecessary ticking, unbounded collections, and excessive network updates.
- Add automated tests for calculations, persistence, topology, item conservation, fluid conservation, recipes, and invalid states.
- Test live behavior on a Hytale server before marking runtime features complete.
- Preserve existing APIs and working features; make focused changes.
- Create a backup branch from latest main before each new development cycle, then use a feature branch and merge only after required CI checks pass.
- Keep documentation in English.
- Use version 0.9.0 for the current pre-release development series; reserve 1.0.0 for the first stable release.

## 11. Build

Requires Java 27 and the configured Hytale Gradle tooling.

~~~bash
gradle --no-daemon clean build
~~~

The packaged plugin JAR is written to build/libs/.

## 12. Documentation

- [Roadmap](docs/ROADMAP.md)
- [Complete implementation gap register](docs/IMPLEMENTATION_GAPS.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Economy design](docs/ECONOMY.md)
- [Compatibility](docs/COMPATIBILITY.md)
- [Essence geometry](docs/ESSENCE_GEOMETRY.md)
- [Vehicle geometry](docs/VEHICLE_GEOMETRY.md)
- [Machine runtime](docs/MACHINE_RUNTIME.md)
- [First Foundation machine test](docs/FIRST_MACHINE_TEST.md)\n- [Shaft topology](docs/SHAFT_TOPOLOGY.md)
- [Ore and resource progression](docs/RESOURCES_AND_ORES.md)
- [Frontier Workbench](docs/WORKBENCH.md)\n- [Steam System](docs/STEAM_SYSTEM.md)\n- [Performance and optimizer compatibility](docs/PERFORMANCE.md)\n- [Chunk Loader](docs/CHUNK_LOADER.md)
- [Exploration structure and encounter design](docs/EXPLORATION_STRUCTURES.md)
- [Exploration asset build specification](docs/EXPLORATION_ASSET_BUILD.md)
- [CurseForge publishing](docs/PUBLISHING.md)

## 13. License

No project license has been selected yet. All rights remain with the project owner until a license is added.
