# Exploration Structures and Hostile Encounters

Status: design specification for the next exploration-content implementation slice. These layouts and encounter profiles are not yet registered world-generation assets or live-spawned entities.

## Design rules

- Structures are rare discoveries, not replacements for vanilla points of interest.
- Keep entrances, major rooms, loot and navigation readable at Hytale scale.
- Generate only in suitable terrain and avoid water, cliffs, protected settlement areas and existing structures.
- Use bounded placement attempts, deterministic per-chunk seeds, a structure spacing radius and chunk-safe placement. Never force-load distant chunks.
- Reuse vanilla blocks, props, containers and the existing vanilla Kobold species where the installed Hytale build exposes them. Do not register a duplicate Kobold species or copy Out of the Breach assets.
- All new Frontier props, blocks, enemy models, textures, animations and names must be original. Use the existing forged-iron, raw-oak and patinated-bronze palette; keep pixel edges crisp.
- Structure loot is server-authoritative, generated once and persisted. Avoid renewable high-value loot exploits.
- Enemy encounters must respect spawn caps, despawn rules, difficulty scaling and multiplayer ownership. No hostile spawn directly on top of a player.

## Factory ruin set

### 1. Small — Abandoned Field Workshop

- Approximate footprint: 13 × 11 blocks; one floor with a partially collapsed roof.
- Placement: forest edge, plains foothills or near a minor road; commonest of the three ruins.
- Silhouette: low timber-and-stone workshop, broken chimney, small water channel and a half-collapsed lean-to.
- Rooms: open work floor, tiny storage alcove, exterior loading pad.
- Details: inactive hand-crank mount, broken shafts, empty shelves, scattered scrap and one readable machine foundation.
- Encounter: usually no guaranteed hostile group; optional small patrol nearby.
- Reward: modest salvage, basic machine components, a chance for a low-tier blueprint fragment. Never spawn a complete advanced machine for free.

### 2. Medium — Derelict Processing Plant

- Approximate footprint: 25 × 19 blocks; two connected wings and a partial upper service level.
- Placement: rocky plains, dry valley or the outskirts of an industrial-looking region.
- Silhouette: central processing hall, two exhaust stacks, loading bay, external tank foundation and a damaged conveyor bridge.
- Rooms: receiving bay, crushing/press hall, boiler room, maintenance corridor, storage cage and roof access.
- Details: broken machine shells that are scenery only until their runtime is implemented; visible shaft routes; blocked conveyor lanes; rusted tanks; collapsed catwalk sections.
- Encounter: a small mixed patrol with clear retreat routes and cover; no unavoidable spawn trap.
- Reward: intermediate components, research notes, a chance for a medium-tier blueprint and a limited amount of Ancient Components.

### 3. Large — Foundry Complex

- Approximate footprint: 39 × 31 blocks; multiple buildings around a central yard, with up to three traversable levels where terrain allows.
- Placement: rare, broad, relatively flat industrial-region sites. Keep generous spacing from other large structures.
- Silhouette: tall foundry hall, twin stacks, freight yard, water/steam utility annex, broken gantry and perimeter wall.
- Areas: raw-material yard, smelting/press hall, engine room, warehouse, administration office, service tunnels and a central courtyard.
- Navigation: two ways into the main yard, readable landmark stacks, loopable routes and at least one safe fallback route. Avoid dead-end combat funnels.
- Encounter: multiple separated groups with escalating pressure near the central hall; optional elite guard in the secured vault wing.
- Reward: rare blueprint pages, research records and a carefully capped Ancient Component cache. The best reward requires exploration of more than one wing.

## Kobold Breachhold dungeon

A dedicated underground/partly buried dungeon built around the existing Hytale Kobold identity seen in the Out of the Breach content direction. This is a new Frontier encounter layout, not a recreation of a specific official dungeon or a copy of official models, textures, dialogue or encounter scripts.

- Approximate footprint: 31 × 27 blocks, with a surface ruin entrance and two underground levels.
- Exterior: scavenged timber palisade, rough stone supports, warning totems, a crude lift frame and smoke vents.
- Level A — Breach camp: outer guard room, sleeping alcoves, food store, lookout ledge and a side passage.
- Level B — Excavation: branching mining tunnels, collapsed shaft, supply cache, a trapped-but-readable floor hazard and a central chamber around a discovered industrial relic.
- Final chamber: a kobold foreman directs the defenders and protects a sealed salvage locker. Provide a side route and enough space to disengage.
- Kobold roles: lookout/scout, close-range raider, sling/ranged harasser and foreman/leader. Reuse vanilla Kobold entities and supported variants; do not make duplicate species definitions.
- Encounter pacing: scouts communicate presence; small groups guard the camp; the leader is encountered deeper in the site. Spawn groups are capped and never all triggered at once.
- Loot: kobold supplies, ordinary salvage and one limited research/blueprint reward. The relic is a discovery object, not a renewable resource generator.

## Original Frontier enemy — Rivetback

A distinct, non-kobold enemy designed for industrial ruins.

- Role: territorial salvage scavenger; medium-sized quadruped with a low, broad silhouette.
- Visual identity: layered charcoal hide, dull forged-metal plates, a warm bronze-coloured dorsal ridge and a small amber eye highlight. Metal pieces are scavenged armour, not exposed machinery.
- Silhouette and rig: four-legged locomotion, stable shoulder/hip pivots, separate head and jaw controls, a restrained dorsal-ridge idle motion. No excessive spikes or noisy surface detail.
- Behaviour: patrols a small salvage territory, investigates nearby sound/activity, gives a clear warning posture, then performs a short charge and retreats briefly after missing. It should not chase across unloaded chunks or into safe settlement zones.
- Combat readability: telegraphed wind-up, consistent hitbox, recovery window and configurable damage/health. Avoid unavoidable chain attacks.
- Drops: a small amount of ordinary salvage and a low chance of a Rivetback Plate used in a utility recipe. No direct currency drop and no repeatable high-value farm.
- Variants: base Rivetback only for the first implementation. Colour/size variants are deferred until the base model, animation and AI are validated.

## Implementation gates

1. Confirm the exact Hytale 0.9.0 structure-template, world-generation, entity-definition and spawn APIs from the installed server/asset schema before adding runtime registrations.
2. Build the three factory ruins and Breachhold as original, modular structure assets; add collision, entrances, loot points and block palette checks.
3. Create and validate Rivetback model, texture, animation and entity definition; keep the species separate from vanilla Kobolds.
4. Add deterministic placement, biome filters, spacing, chunk safety and persistence.
5. Add encounter controllers with bounded groups, server-authoritative state and multiplayer tests.
6. Verify in a real Hytale server before marking any structure or enemy as playable.

## Current status

The content and encounter design is specified here. No world-generation registration, finished structure model, enemy asset, AI controller or live-server spawn is claimed by this document.
