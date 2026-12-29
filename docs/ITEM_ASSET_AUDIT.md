# Item Asset Audit

Audit scope: all 52 JSON files currently present directly in
`src/main/resources/Server/Item/Items/` on the development branch.
The goal is to reuse vanilla assets wherever they already provide the same
resource or function, and keep mod-owned IDs only for genuinely new content.

## Confirmed vanilla assets to reuse

| Vanilla ID | Use in FRONTIER INDUSTRIES | Decision |
|---|---|---|
| `Rock_Crystal_Red_Small` | Small permanent boiler catalyst | Reference vanilla item; do not define a mod copy |
| `Rock_Crystal_Red_Medium` | Medium permanent boiler catalyst | Reference vanilla item; do not define a mod copy |
| `Rock_Crystal_Red_Large` | Large permanent boiler catalyst | Reference vanilla item; do not define a mod copy |
| `Ore_Cobalt` | Advanced mechanical material | Use vanilla ore; no custom Cobalt ore or block |
| `Ore_Copper` | Copper input for processing | Reuse as recipe input and parent for the distinct crushed intermediate |
| `Ore_Iron` / `Ore_Iron_Stone` | Zinc item/block inheritance | Reuse as behavior templates; keep the Zinc IDs and drops distinct |
| `Ingredient_Bar_Iron` | Iron input for plate processing | Reuse as recipe input and item parent |
| `Rubble_Lime` | Limestone processing base | Reuse as parent/input where appropriate |
| `Fluid_Water` | Fluid processing input | Reuse vanilla water |
| `Fluid_Water` → `Water_Source` | Water canister, pump, and spout | The vanilla placeable item is `Fluid_Water`; its interaction places the world source `Water_Source`. Runtime fluid lookup uses the world-fluid key, while storage metadata uses the item ID |
| `Fluid_Lava` → `Lava_Source` | Lava canister and spout | The vanilla placeable item is `Fluid_Lava`; its interaction places the world source `Lava_Source`. Runtime fluid lookup uses the world-fluid key, while storage metadata uses the item ID |

The three red crystal sizes and Cobalt are not mod-owned assets. Do not add
JSON definitions, custom textures, custom recipes, or replacement IDs for
them. The crystals are reusable catalysts; their intended 1×/2×/4× output
multipliers do not consume the vanilla crystal.

## Mod-owned essence fluid assets (6)

These are custom essence-specific fluids under
`Server/Item/Block/Fluids/`, not replacements for vanilla Water or Lava:

- `Fluid_Fire_Essence`
- `Fluid_HP_Essence`
- `Fluid_Ice_Essence`
- `Fluid_Life_Essence`
- `Fluid_Stamina_Essence`
- `Fluid_Void_Essence`

The names are distinct from the vanilla `Fluid_Water` and `Fluid_Lava`
items. The Fire/Ice Essence fluids are mod-specific thermal media; vanilla
Lava remains the world-fluid source `Lava_Source`.

## Mod-owned item IDs reviewed

### Foundation machines and mechanical components (29)

- `Machine_Basin`
- `Machine_Chunk_Loader`
- `Machine_Conveyor_Belt`
- `Machine_Crafting_Grid`
- `Machine_Crushing_Wheels`
- `Machine_Deployer_Arm`
- `Machine_Drill`
- `Machine_Encased_Fan`
- `Machine_Fluid_Pipe`
- `Machine_Funnel`
- `Machine_Gear_Housing`
- `Machine_Hand_Crank`
- `Machine_Mechanical_Presser`
- `Machine_Millstone`
- `Machine_Mixer`
- `Machine_Pump`
- `Machine_Robot_Arm`
- `Machine_Saw`
- `Machine_Shaft_Coupling`
- `Machine_Shaft_X`
- `Machine_Shaft_Y`
- `Machine_Shaft_Z`
- `Machine_Spout`
- `Machine_Steam_Boiler`
- `Machine_Steam_Engine`
- `Machine_Tank`
- `Machine_Tunnel`
- `Machine_Waterwheel`
- `Machine_Windmill_Shaft`

The X/Y/Z shafts and coupling are transmission components, not duplicate
machines. Basin and mixer have separate storage/processing responsibilities;
funnel and tunnel have separate item-routing roles; boiler and engine have
separate heat-to-steam and steam-to-rotation roles.

### Essence machines (6)

- `Essence_Flame_Enchanter`
- `Essence_Flame_Forge`
- `Essence_Lantern`
- `Essence_Mechanical_Grinder`
- `Essence_Printing_Press`
- `Essence_Trapdoor`

These are mod-specific processing/utility blocks, not copies of vanilla item
IDs. Their actual gameplay behavior remains subject to the feature-status
notes in the README.

### Mod-specific materials and workstation (9)

- `Frontier_Crushed_Copper_Ore`
- `Frontier_Fluid_Canister`
- `Frontier_Gear`
- `Frontier_Gear_Blank`
- `Frontier_Iron_Plate`
- `Frontier_Limestone_Powder`
- `Frontier_Metal_Strip`
- `Frontier_Mortar`
- `Frontier_Workbench`

These are distinct processing states or a dedicated Frontier recipe station.
The Frontier Workbench must remain limited to Frontier recipes/research; it
must not replace the vanilla Builder's Workbench or duplicate all vanilla
crafting. The fluid canister is a portable mod fluid-storage tool, not a
second water/lava fluid source item.

### Custom Zinc ore pair (2)

- `Ore_Zinc`
- `Ore_Zinc_Stone`

These have unique IDs and a dedicated Zinc texture/drop. Their inheritance
from vanilla Iron assets is a template relationship, not an item-ID duplicate.
Cobalt is excluded from custom ore content because vanilla already supplies it.

### Civilian vehicles (6)

- `Vehicle_Airship`
- `Vehicle_Biplane`
- `Vehicle_Pedal_Glider`
- `Vehicle_Quadrotor`
- `Vehicle_Sky_Freighter`
- `Vehicle_Water_Cargo_Aircraft`

These are six separate planned vehicle identities. Their item definitions
currently provide inventory entries; that alone does not mean vehicle
movement or controls are implemented.

## Visual inheritance issues to fix

The following seven intermediate items have unique IDs but inherit a parent
that may also supply their icon/visual identity:

- `Frontier_Crushed_Copper_Ore` → `Ore_Copper`
- `Frontier_Iron_Plate` → `Ingredient_Bar_Iron`
- `Frontier_Limestone_Powder` → `Rubble_Lime`
- `Frontier_Mortar` → `Rubble_Lime`
- `Frontier_Metal_Strip` → `Frontier_Iron_Plate`
- `Frontier_Gear_Blank` → `Frontier_Iron_Plate`
- `Frontier_Gear` → `Frontier_Gear_Blank`

These are not duplicate IDs, but they must receive distinct, readable icons
before the production chain is considered visually complete. Keep inherited
stack/interaction defaults where useful; override only the icon/model fields
that need a unique visual.

## Current audit result

- 52 mod-owned item definitions reviewed.
- No repeated item IDs were found in the current item file set.
- No mod-owned red crystal definitions are required or permitted.
- No mod-owned Cobalt ore definition is required or permitted.
- Vanilla Cobalt and red crystal IDs are reused by reference.
- Seven intermediate material visuals need dedicated icons.
- The custom Zinc pair remains valid as a distinct resource, subject to
  installed 0.9.0 asset validation.
- Before release, run the item registry validation against the exact
  Hytale 0.9.0-pre.2 `Assets.zip`; public item indexes are useful cross-checks,
  but the installed game assets remain authoritative.
