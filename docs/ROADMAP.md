# Roadmap

## 0.1.0 — Foundation
- [x] Hytale Java / Gradle scaffold, manifest and CI
- [x] Persistent economy MVP

## 0.5.0 — Industrial machine park
- [x] Shared deterministic kinetic graph and machine profile catalog
- [x] Server-agnostic straight-shaft and axis-changing coupling topology resolver
- [x] Module I: Foundation machines
- [x] Module II: Essence-industry machines
- [x] Module III: original non-combat transport vehicles
- [x] Shared material atlas, named pivots, Blocky animation clips, item and vehicle profile JSON
- [x] Frontier Workbench model and item definition
- [ ] Finish native runtime integration and live Hytale 0.9.0 validation for all machines
- [ ] Complete remaining machine interactions, recipes, logistics, fluid/steam integration and state-driven animations
- [ ] Complete vehicle spawning, seats, steering, flight physics and cargo

## 0.6.0 — Exploration, ores, and research
- [ ] Complete the custom resource asset sets using vanilla Hytale assets as the compatibility baseline
- [ ] Mineable ore blocks, inventory items, drops, and processing recipes
- [ ] Biome/depth-aware ore generation and regional resource balance
- [ ] Three factory ruins (small/medium/large), Kobold Breachhold dungeon, Rivetback enemy, blueprints, Ancient Components, and research stations — design specified in [Exploration Structures and Hostile Encounters](EXPLORATION_STRUCTURES.md); runtime and assets pending
- [ ] Technology-tier unlocks and Essence progression

## 0.7.0 — Settlements and multiplayer
- [ ] Industrial plots, shared factories, permissions and logistics
- [ ] Persistent machine networks and cross-chunk behavior
- [ ] Shared warehouses and settlement production

## 0.8.0 — Complete asset quality pass (priority before new gameplay systems)
This phase is the current asset-first priority. Do not start the deferred animal-breeding feature until the mod's existing models, textures, animations, and related assets have been reviewed and brought to the required quality level.

- [ ] Audit every mod BlockyModel for valid structure, stable unique node IDs, correct pivots, clean geometry, and consistent scale
- [ ] Audit every Blocky animation for valid targets, matching model node names, correct pivots, keyframe timing, loop behavior, and smooth machine motion
- [ ] Finish and review all PNG textures, atlases, item icons, and block textures for correct UVs, dimensions, transparency, palette consistency, and crisp pixel edges
- [ ] Ensure every registered mod block and item has its complete required model, texture, icon, animation, and asset references
- [ ] Check that no mod asset duplicates an existing vanilla Hytale item, block, resource, or visual asset where the vanilla asset should be reused
- [ ] Validate all asset references automatically and resolve missing, orphaned, or mismatched files
- [ ] Review visual consistency across the full machine park, vehicles, ores, tools, equipment, and utility blocks
- [ ] Run asset tests and a complete Java 27 / Gradle build; then perform an in-game visual review on Hytale 0.9.0

## 0.9.0 — Deferred gameplay systems
These systems are scheduled after the asset-quality phase above. They must not displace completion of the existing mod assets.

- [ ] Add Minecraft-style animal breeding as a server-authoritative, reusable system:
  - Adult animals only; both parents must be the same supported species
  - Each parent must separately accept its species-appropriate food (for example, Wheat for sheep)
  - Two eligible animals enter a temporary ready-to-breed state and produce one baby animal
  - Apply a configurable breeding cooldown and baby growth period
  - Persist breeding state safely and handle unloaded entities/chunks without forced loading
  - Start with sheep and lambs, then extend through data-driven species/food/baby mappings
  - Use native Hytale entity, interaction, and spawn APIs verified for the target 0.9.0 pre-release; do not assume Minecraft APIs exist in Hytale
- [ ] Complete remaining machine runtime gaps and live multiplayer validation
- [ ] Complete research, progression, and settlement integrations

## 1.0.0 — Release candidate
- [ ] Compatibility matrix, profiling, guides, automated asset/runtime checks and release packaging

## Development order
1. Finish and quality-check the existing mod models, Blocky animations, PNG textures, icons, and all related asset references.
2. Resolve missing or duplicated assets and verify vanilla asset reuse before adding new content.
3. Validate the complete asset pack with automated tests and an in-game visual pass on Hytale 0.9.0.
4. Only after the asset pass, implement deferred gameplay features such as Minecraft-style animal breeding.
5. Finish runtime integration, persistence, multiplayer validation, profiling, and release packaging.
