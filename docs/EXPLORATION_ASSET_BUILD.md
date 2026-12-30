# Frontier Exploration Asset Build Specification

This document turns the exploration concept into asset-ready dimensions, module names, pivots, palette assignments and placement rules. It does not claim that these assets or runtime systems already exist.

## 1. Shared construction scale

- One Hytale block is the placement unit; modular wall and floor pieces snap to 1-block increments.
- Static structure modules use 16×16×16 block-space pieces where practical. Half-height trims, stairs and beams are separate modules.
- Keep doors and corridors at least 2 blocks wide and 3 blocks clear unless a deliberate crawl passage is marked.
- Keep the existing industrial palette and 32×32 pixel-detail standard. Nearest-neighbour only.
- Structure modules must be assembled from original Frontier geometry and vanilla Hytale blocks. Do not copy official Out of the Breach geometry or textures.

## 2. Factory ruin modular kit

### Shared modules

| Module ID | Nominal size | Construction |
|---|---:|---|
| Ruin_Foundation_Stone | 1×1×1 | cracked dark stone foundation block |
| Ruin_Wall_Stone_A/B | 1×1×3 | two non-repeating stone wall variants |
| Ruin_Wall_Timber | 1×1×3 | oak frame with forged-iron corner plates |
| Ruin_Beam_Horizontal | 1×1×1 | timber or forged-iron lintel |
| Ruin_Catwalk | 1×1×1 | iron grate with visible support beams |
| Ruin_Railing | 1×1×1 | two-post rail; open side remains readable |
| Ruin_Stack_Segment | 1×1×1 | soot-dark brick with a restrained rim |
| Ruin_Machine_Shell | 2×2×2 | scenery-only damaged casing; no fake active runtime |
| Ruin_Crate_Salvage | 1×1×1 | oak crate, bronze corner straps |
| Ruin_Debris_Small/Medium | 1×1×1 | low-profile rubble variants, not path blockers |

### Small workshop layout — 13×11

Coordinate origin is the south-west corner; X increases east and Z increases north.

- Perimeter: low stone foundation, timber wall sections on three sides, open loading side to the south.
- Main workroom: 7×7 clear floor.
- West side: 2×3 storage alcove.
- North-east: 2×2 chimney base and a broken roof section.
- East exterior: 3-block loading pad with one salvage crate.
- Roof: partial only; preserve a clear view of the hand-crank mount and broken shaft.
- Keep one unobstructed 2-block entrance and a second gap where the wall collapsed.

### Medium plant layout — 25×19

- Main hall: 11×9, double-height, with a 3-block-wide central aisle.
- West wing: receiving bay 6×7 and a side exit.
- East wing: boiler/utility room 6×7 with an exterior service door.
- North strip: maintenance corridor 2 blocks wide.
- Upper level: partial catwalk over the west and north edges; never cover the whole hall.
- Two stacks rise above the north-east utility wing.
- Conveyor bridge is broken in the middle; its ends remain visible and traversable.
- Loot room is behind a simple service gate, not hidden behind a destructive block puzzle.

### Large foundry layout — 39×31

- Main foundry hall: 15×13, central landmark visible from the yard.
- West: raw-material yard 9×9, two receiving bays.
- East: warehouse 9×11, divided into small storage aisles.
- North: engine annex 9×7 and twin stack bases.
- South: administration office 7×5 and open freight gate.
- Courtyard: at least 7×7 clear space with two routes around the central hall.
- Service tunnel: optional short loop connecting the engine annex and warehouse; never a single-entry dead end.
- Upper catwalks are broken into separate spans, with stairs/ramps at both ends.

### First implemented structure model

The first static geometry asset is now present at
`Common/Blocks/FrontierIndustries/Ruins/Ruin_Factory_Small.blockymodel`.
It contains a foundation, broken perimeter walls, lintel and beam remnants,
partial roof, chimney, scenery-only machine shell, salvage crates and a short
catwalk with railing posts. Its server model definition reuses the existing
`Industrial_Atlas.png`; it does not introduce a duplicate texture atlas.

This is a renderable prop model asset, not a world-generation prefab. It has
no placement registration, loot container, collision/interaction logic or
automatic spawning. The matching test verifies its node inventory, positive
geometry dimensions and texture reference. The medium and large static ruin models are also implemented; neither is a registered world-generation prefab.

## 3. Kobold Breachhold modular kit

The dungeon uses the existing vanilla Kobold species and supported variants. New Frontier assets are environmental pieces only.

| Module ID | Nominal size | Purpose |
|---|---:|---|
| Breachhold_Palisade | 1×1×2 | rough timber barricade |
| Breachhold_WatchPlatform | 3×3×3 | raised lookout with ladder access |
| Breachhold_TunnelWall | 1×1×3 | irregular mine support |
| Breachhold_TunnelBrace | 1×1×3 | paired timber posts and crossbeam |
| Breachhold_MineCart | 2×1×1 | static prop; no vehicle runtime implied |
| Breachhold_SupplyRack | 2×1×2 | rope, tools and containers |
| Breachhold_RelicCradle | 3×3×2 | original industrial relic display |
| Breachhold_WarningTotem | 1×1×2 | carved wood and dull metal |

Dungeon traversal requirements:
- Surface entrance opens into a 5×5 guard space before the first corridor.
- Main tunnels remain 2 blocks wide and 3 blocks high.
- The collapsed shaft is visually obvious from the approach and has a safe bypass.
- Level B contains a loop: players can reach the central excavation from either the supply passage or the mine-cart tunnel.
- Final chamber is at least 9×9, with clear sightlines and two exits.
- Kobold spawn markers are encounter anchors, not guaranteed simultaneous spawns. Runtime must apply caps and player-distance checks.

## 4. Rivetback model hierarchy

Model ID: Frontier_Rivetback

The first implementation is a single adult form. Dimensions are a modelling target, not a claim about a verified Hytale entity hitbox.

| Node | Parent | Pivot / responsibility |
|---|---|---|
| Root | — | entity origin, ground contact |
| Body | Root | torso mass, centred slightly forward |
| Chest | Body | shoulder armour and front body |
| HeadPivot | Body | head pitch and warning posture |
| JawPivot | HeadPivot | small jaw movement |
| BackRidge | Body | fixed bronze dorsal plates |
| FrontLeftLeg | Body | front-left gait |
| FrontRightLeg | Body | front-right gait |
| RearLeftLeg | Body | rear-left gait |
| RearRightLeg | Body | rear-right gait |
| TailPivot | Body | counterbalance during charge |

### Geometry targets

- Body: broad low quadruped, roughly 1.35 blocks long, 0.9 blocks wide and 0.85 blocks high before dorsal plates.
- Head: blunt wedge silhouette, not a humanoid face; amber eyes are small and readable at normal gameplay distance.
- Legs: four short, thick limbs with clear knee/ankle breaks; feet remain broad enough to read against terrain.
- Armour: 5–7 large charcoal plates, each with a one-pixel forged-iron rim; avoid dense spikes.
- Dorsal ridge: 3–5 muted bronze plates, stepping down toward the tail.
- Tail: short, segmented counterweight; no blade or weapon silhouette.
- Collision target: compact body-aligned volume, no oversized plate hitboxes. Confirm final dimensions against the supported entity collision schema.

### Texture palette

| Material | Shadow | Midtone | Highlight |
|---|---|---|---|
| Hide | #211F20 | #393438 | #55484A |
| Forged plates | #23262E | #3B4048 | #59616B |
| Bronze ridge | #663E2A | #9E6B43 | #C99563 |
| Eye | #5A3B20 | #A66A2D | #D49A4A |

No neon cyan/turquoise. Eye highlights are tiny and must not read as emissive glow unless a separate supported effect is deliberately added.

## 5. Animation clips

Use the repository's existing Blocky animation conventions: format version 1, 60 FPS, explicit duration, sorted keyframes, named pivots, looping clips with holdLastKeyframe false.

- rivetback_idle.blockyanim — 2.0 s loop; subtle body breathing and small head scan. Feet remain planted.
- rivetback_walk.blockyanim — 0.8 s loop; diagonal gait pairs, small body bob, tail counter-swing.
- rivetback_warning.blockyanim — 0.65 s; head lowers, shoulders rise, dorsal ridge shifts slightly. Non-looping.
- rivetback_charge.blockyanim — 0.55 s; short crouch-to-forward burst, head and body aligned. Non-looping.
- rivetback_recover.blockyanim — 0.7 s; body settles, head returns to neutral. Non-looping.

Animation is cosmetic feedback only. Server-side AI owns movement, hit detection, attack cooldowns and damage. Do not let an animation clip apply damage.

## 6. Enemy encounter state contract

1. Idle patrol: stays within a bounded territory and never forces chunk loads.
2. Investigate: approaches a nearby stimulus with a configurable timeout.
3. Warning: plays the warning clip and gives the player a readable response window.
4. Charge: one short, server-authoritative attack attempt with a cooldown.
5. Recover: brief vulnerability window; returns to patrol if target leaves range.
6. Leash return: if the target leaves the territory or a chunk unloads, stop pursuit and return safely.

All transitions must be deterministic and server-authoritative. Apply spawn caps, line-of-sight checks, distance checks and multiplayer-safe target validation. Do not spawn directly on a player or in a protected settlement.

## 7. Asset validation checklist

- [ ] Every node ID is non-empty and unique.
- [ ] All pivots are in model space and child coordinates are transformed relative to their parent pivot.
- [ ] Every animation track targets an existing, case-sensitive node.
- [ ] All shape dimensions are finite and positive.
- [ ] No coplanar decorative surfaces or accidental overlapping faces.
- [ ] Texture dimensions and UVs match the actual model atlas schema.
- [ ] Entity collision is validated separately from visible geometry.
- [ ] Static structure modules have no gaps, unintended floating pieces or blocked required paths.
- [ ] All loot containers are generated once and persisted by the engine's supported structure/loot system.
- [ ] World generation is tested for chunk borders, overlapping structures and existing vanilla points of interest.

## 8. API verification gate

Before producing native structure templates or registering the Rivetback entity, inspect the exact Hytale 0.9.0 pre-release server and asset schemas available to the build. Do not invent structure-template keys, entity component names, spawn APIs, AI hooks or collision fields. If the required native schema is unavailable in the build environment, keep this specification separate from runtime registration and report the missing API explicitly.


### Medium factory ruin model

Implemented `Ruin_Factory_Medium.blockymodel` as a static prop with 34 named geometry nodes. The 25×19-block concept includes a central processing hall, separate receiving and utility wings, twin stacks, boiler shell, conveyor bridge, elevated catwalk, crane frame, salvage pallets and a broken gantry. It reuses the existing Industrial Atlas and has a server model definition plus automated structural tests.

The model is an asset only. It is not yet a registered world-generation prefab and does not provide collision, loot containers, interactable machines or runtime behavior. The native Hytale structure-template/world-generation schema still needs verification before those systems are connected.

### Large foundry model

Implemented `Ruin_Factory_Large.blockymodel` as a static prop with 57 named geometry nodes. The 39×31-block foundry layout includes two furnace bodies and crowns, a casting channel, west receiving bay, east warehouse aisles, twin stacks, a spanning crane with hoist and hook, separated catwalks, a broken conveyor bridge, freight gate and collapsed wall sections. The model uses the existing Industrial Atlas and has a server model definition and automated structural test.

As with the small and medium assets, this is a static model only. World-generation placement, collision, loot persistence, and native interaction behavior are not registered yet.

### Kobold Breachhold environment model

Implemented `Kobold_Breachhold.blockymodel` as a 29-piece static prop kit with a tunnel floor and side walls, paired timber braces, raised watch platform, mine cart, supply rack, relic cradle, warning totem and collapsed rubble. The model definition reuses the existing Industrial Atlas. `KoboldBreachholdModelTest` checks the expected landmarks, unique node IDs, positive geometry and atlas-safe UV offsets.

This asset is an environment model only. It does not register a dungeon prefab, spawn vanilla Kobolds, create loot containers or implement encounter logic. The existing vanilla Kobold species remains the intended encounter species; native dungeon placement and spawn integration stay behind the Hytale schema verification gate.

### Kobold Breachhold upper level

Added `Kobold_Breachhold_UpperLevel.blockymodel`, a 34-piece static upper-floor environment kit. It contains a raised ritual chamber and altar, a barred cell section, paired guard posts, ladder access, storage platform, hanging-chain anchors and a collapsed balcony. A dedicated model definition and automated geometry/UV test accompany the asset.

### Industrial atlas UV correction

The industrial atlas is 768×128 pixels. All four ruin models now use UV tile offsets that fit its actual dimensions: six 128-pixel columns and one 128-pixel row. The factory-ruin test now checks the real atlas height instead of the earlier assumed multi-row layout. This also addresses the repository-wide machine asset test, which validates every BlockyModel under the FrontierIndustries block directory.


### Kobold Breachhold lower-level rooms

Added two separate static lower-level environment models:

- `Kobold_Breachhold_Lower_Camp.blockymodel`: 18 geometry pieces for the Kobold camp, including a stone-ring cookfire, two bedrolls, timber barricade, raised lookout, ladder, hanging cage frame and rubble.
- `Kobold_Breachhold_Lower_Stores.blockymodel`: 21 geometry pieces for the supply room, including a framed entrance, paired storage racks, stacked crates, barrel group, roof supports and a collapsed section.

Both models have matching server model definitions and share the existing 768×128 Industrial Atlas. The new automated test checks landmark nodes, unique IDs, positive dimensions, resource paths and UV bounds. These remain static props: they do not yet create native Kobold spawns, loot containers, collision or world-generation placement.


### Breachhold lower main hall

Added `Kobold_Breachhold_Lower_MainHall.blockymodel` with 26 modular geometry pieces: a reinforced chamber shell, four support pillars, central dais and altar, paired guard barricades, torch brackets, roof beams, collapsed rubble and a relic-chest plinth. The matching server model definition reuses the existing Industrial Atlas. Its dedicated automated test checks the named landmarks, unique node IDs, positive box dimensions and atlas-safe UV tile alignment. This remains a static prop model; encounter scripting, native collision, loot containers and world-generation placement are not registered yet.

### Factory ruin atlas regression fix

The latest CI run showed that the small factory ruin still contained legacy UV offsets at 32, 64, 80 and 96 pixels. Reassigned its 19 box nodes to valid 128-pixel atlas tile origins (six horizontal tiles, one row), matching the actual 768×128 Industrial Atlas and the repository-wide model UV test.


### Breachhold level connector

Added `Kobold_Breachhold_Stair_Connector.blockymodel`, a reusable stair assembly with nine individually modelled treads, paired side stringers, lower and upper approach landings, a retaining beam and guard posts (15 geometry pieces). The stair rises in consistent 8-pixel increments and is intended to connect the lower excavation/camp area to the raised upper level. Its server model definition and automated test validate all nine treads, both landings, unique node IDs, positive geometry and atlas tile alignment. It is still a static prop: actual floor height, collision, navmesh and in-world placement need validation in the target Hytale build.


### Dedicated factory ruin block palette

Added six placeable cube-block definitions with separate 32×32 pixel-art PNG textures:
- `Ruin_Stone_Brick`: weathered masonry for foundations, chimneys and load-bearing walls.
- `Ruin_Dark_Stone`: darker foundation and lower-wall stone.
- `Ruin_Reinforced_Metal`: forged-steel plates with rivet accents for frames and machine housings.
- `Ruin_Rusted_Metal`: aged iron plating for exposed roofs, tanks and damaged machinery.
- `Ruin_Oak_Beam`: aged oak supports for braces, catwalks and roof remnants.
- `Ruin_Industrial_Grate`: dark iron grid for catwalks, drains and service floors.

Each block has a server item/block definition, localized English name and description, a dedicated texture and automated asset validation. The blocks inherit the vanilla cobblestone baseline rather than redefining vanilla IDs. The factory ruin models remain static props; actual world-generation placement and replacing matching model surfaces with these block IDs require native prefab integration.


### Shared factory ruin material atlas

Added `Common/BlockTextures/FrontierIndustries/Ruins/Ruin_Atlas.png` (768×128). Its six 128×128 tiles are nearest-neighbour pixel-art material treatments for stone brick, dark foundation stone, reinforced forged metal, rusted metal, aged oak and industrial grate. The small, medium and large factory prop models now assign each box's faces to the tile selected by its named construction part, and all three server model definitions point to the dedicated atlas. The palette test now decodes each PNG and checks that all six atlas tiles contain material shading.


### Medium factory interior detail pass

Expanded the medium processing-plant prop with eight additional named interior pieces: a two-part operator console, a horizontal utility pipe and riser, a receiving-area storage rack with shelf, and a salvage workbench with a separate forged-metal top. Each piece uses the dedicated six-material ruin atlas and remains a static visual prop; the console and workbench are not interactable machines. The factory model test now asserts all eight landmarks and the increased geometry count.


### Large foundry furnace and casting detail pass

Expanded the large foundry model with eight static geometry pieces: paired furnace-mouth frames and feed pipes, two raised casting-channel rails, a pouring trough, and a valve-control console. Material faces use the dedicated ruin atlas (forged metal, rusted metal and industrial grate tiles). The large-foundry model test now asserts each new landmark and requires at least 58 named child pieces. These are scenery props only; no furnace, valve or casting interaction is implied.


### Large foundry warehouse and crane detail pass

Added eight static details to the large foundry: two lower warehouse crate stacks, two upper crates, a crane trolley, pulley housing, hook crossbar and a warehouse column brace. The new pieces reuse the dedicated material atlas and are included in the large-foundry geometry test, which now requires at least 66 named child pieces. The crane remains a static visual assembly; it has no movement or lifting interaction.


### Small workshop interior detail pass

Expanded the small abandoned workshop with eight static details: a two-part salvage workbench, tool rack and paired tool handles, a power conduit, a valve assembly and a floor grate. The pieces use the dedicated six-material ruin atlas. The small-factory model test now asserts each new landmark and requires at least 27 child pieces. These are non-interactive scenery props; the workbench and valve are not functional machines.


### Foundation machine kinetic transmission pass

Expanded the live kinetic runtime with explicit transmission ratios and efficiencies for the mixer, millstone, crushing wheels, saw, drill, encased fan, pump, deployer arm and robot arm. Existing gearbox, presser and reversing conveyor behavior remains explicit. Reduction stages trade speed for torque; speed-up stages trade torque for speed. Added runtime-level tests for each profile and a connected generator → gearbox → millstone graph, verifying both machines receive the expected RPM and torque progression. These are server-side kinetic calculations; the model animations remain presentation-only and do not determine machine power.


### Coupled steam plant control pass

Added a deterministic plant controller that coordinates the existing boiler and engine balance models. Water and heat inputs are rate-limited; the boiler converts only available water and heat into stored steam; the engine consumes only steam actually present after production. Surplus steam persists between ticks, and sub-minimum supply is retained rather than silently discarded. Tests cover same-tick boiler-to-engine transfer, stored steam across ticks, minimum operating threshold, input rate limits and invalid state rejection.

This pass establishes the tested server-independent control layer. Native world integration still requires a persistent boiler heat state and verified Hytale fluid transfer/interaction wiring; the current static boiler and engine assets are not yet represented as a fully connected in-world steam network.


### Steam boiler fuel and heat-source pass

Added a deterministic burner model with configurable fuel profiles, whole-item slot capacity, fractional burn persistence and a capped thermal output. Fuel identifiers are supplied by the game adapter rather than guessed, so no unverified vanilla item IDs are introduced. The burner supports continuous multi-item burn across long ticks, pauses without consuming fuel when disabled, and rejects mixed fuel types. Tests cover refuelling, slot limits, partial burn carry-over, multi-item elapsed time, output caps and invalid states. The burner model is not yet attached to a native Hytale inventory interaction or a persisted in-world boiler component; that integration remains separate from this verified domain layer.


### Persistent steam burner component integration

Added and registered `SteamBurnerComponent` in the Hytale chunk-store component registry. It persists fuel ID, fractional fuel units, remaining burn time and enabled state through the existing BuilderCodec pattern. The component delegates fuel calculations to `SteamFuelSystem`, preserving partial burn across ticks and clone/save boundaries. Component tests verify persisted state copying, disabled behavior and validation. The boiler's world interaction and heat-to-fluid network connection are still pending; registration alone does not attach the component to every boiler block.
