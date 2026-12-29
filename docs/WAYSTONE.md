# Waystone

The Frontier Waystone is an original stone-and-void-crystal landmark asset intended to become the mod's player travel anchor.

## Crafting

Craft one Waystone at the Frontier Workbench:

- 20 Rock (any stone resource represented by Hytale's generic `Rock` resource type)
- 5 Hytale's vanilla Void Essence
- 1 Iron Bar
- Craft time: 12 seconds

The recipe references Hytale's existing `Ingredient_Void_Essence` item directly. The mod does not register or duplicate this vanilla item.

## Current implementation boundary

- The Waystone block item, original pedestal/crystal model, and native Workbench recipe are registered as assets.
- The item recipe and model references are covered by automated asset tests.
- Adds a persistent server-side waypoint registry stored in `waystones.json`. It records owner UUID, unique name, world identifier, block coordinates, and creation time.
- Enforces owner-scoped names, duplicate-location prevention, a 32-waystone per-player limit, and owner-only rename/removal.
- Registry writes use temporary-file replacement; automated tests cover restart persistence, ownership, naming, duplicate locations, and limits.
- The registry is a domain/storage layer only. Block placement/break event binding, discovery UI, cross-world runtime validation, safe destination checks, and player teleportation are not implemented yet.
- The block must not be described as a functional teleport destination until the Hytale 0.9.0 interaction and teleport runtime are implemented and tested.
