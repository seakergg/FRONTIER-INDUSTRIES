# Foundation Logistics Transport

## Implemented directional transport

The Foundation logistics blocks now share one bounded, server-authoritative item-transfer path:

- `Machine_Conveyor_Belt`: powered linear transport; it only moves while receiving kinetic power.
- `Machine_Robot_Arm`: powered pick-and-place transfer using the same bounded one-slot buffer and adjacent input/output contract.
- `Machine_Funnel`: passive directional insertion/extraction buffer; its existing fluid port remains available.
- `Machine_Tunnel`: passive directional transfer buffer for adjacent logistics containers.

Each block has a one-slot native `ItemContainerBlock` buffer and opens through `Frontier_OpenMachineContainer`. Direction is local +X transformed by the placed block rotation.

## Transfer cycle

Every eligible block attempts one transfer per 0.25 seconds:

1. If its buffer is empty, it pulls one item from the adjacent container behind it.
2. If its buffer contains an item, it pushes one item into the adjacent container in front of it.
3. The native Hytale `ItemContainer.moveItemStackFromSlot` transaction performs the move, preserving item stack metadata.
4. If the destination is full or missing, the source item remains in place.
5. Only loaded adjacent block storage is inspected; no chunk is force-loaded.

Conveyors and robot arms require enabled, non-overloaded kinetic power. Funnels and tunnels are passive and do not require a shaft connection.

## Current limits

- Transport is discrete, one item per 0.25-second interval, not continuous item rendering.
- The current route is strictly linear: one rear input and one front output. The robot arm currently uses this deterministic adjacent-block route; selectable reach, filters, and multi-target placement are not implemented.
- Filtering, split lanes, junctions, vertical lifts, and multi-output routing are not implemented.
- Each block has a one-slot buffer, intentionally keeping storage bounded.
- Live Hytale server testing is still required for rotation conventions, container interactions, and multi-block route behavior.