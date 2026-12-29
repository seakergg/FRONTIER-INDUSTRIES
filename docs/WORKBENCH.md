# Frontier Workbench

The **Frontier Workbench** is the mod's own basic crafting station. It is separate from the existing Mechanical Crafting Grid, which is intended for automated production.

## Visual identity

- Dedicated original `Workbench.blockymodel` with a timber work surface, sturdy legs, metal corner braces, a rear tool board, and a small bench vice.
- Use the existing industrial atlas and shared forged-iron, bronze, and raw-oak palette.
- Keep the silhouette readable and the model aligned to Hytale block proportions.
- Use the same crisp pixel edges and consistent texel density as the rest of the mod.
- Do not reuse the vanilla crafting-table model or texture.

## Intended gameplay

The Workbench is the first mod-specific crafting station and unlocks the industrial progression:

- Craft and assemble early mechanical components.
- Prepare machine frames, shafts, gear blanks, and simple fittings.
- Craft basic machine items once their recipes are unlocked.
- Provide a dedicated recipe category for Frontier Industries.
- Display required ingredients, output, and progression requirements.
- Keep crafting server-authoritative and validate ingredients before consuming them.

The Workbench must not duplicate every vanilla crafting recipe. Vanilla crafting remains available through the base game.

## Planned interaction

1. Player interacts with the placed Workbench.
2. A dedicated Workbench UI opens.
3. The UI lists only unlocked Frontier Industries recipes.
4. Selecting a recipe displays ingredients, output, and any research/technology requirement.
5. Crafting is committed server-side after validating inventory and unlock state.
6. Invalid, stale, or repeated requests cannot duplicate outputs or consume ingredients twice.

## Recipe progression

- Primitive: basic brackets, shafts, handles, and machine frames.
- Mechanical: gear blanks, bearings, bronze fittings, and machine components.
- Industrial: reinforced parts and steam-system components.
- Advanced and later: only recipes explicitly assigned to the Workbench; specialist Essence machinery uses its own stations.

## Implementation status

The dedicated model/item asset is being added. The interactive recipe UI, recipe service, inventory transaction handling, research gates, and live-server behavior remain unimplemented until their Hytale APIs are verified.
