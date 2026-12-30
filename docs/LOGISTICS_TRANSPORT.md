# Foundation Logistics Transport

## Implemented directional transport

The Foundation logistics blocks now share one bounded, server-authoritative item-transfer path:

- `Machine_Conveyor_Belt`: powered linear transport; it only moves while receiving kinetic power.
- `Machine_Robot_Arm`: powered pick-and-place transfer using the same bounded one-slot buffer and adjacent input/output contract; batch throughput is capped at 16 items per cycle.
- `Machine_Funnel`: passive directional insertion/extraction buffer; its existing fluid port remains available.
- `Machine_Tunnel`: passive directional transfer buffer for adjacent logistics containers.

Each block has a one-slot native `ItemContainerBlock` buffer and opens through `Frontier_OpenMachineContainer`. Direction is local +X transformed by the placed block rotation.

## Transfer cycle

Every eligible block attempts a bounded batch of up to 16 single-item transfers per 0.25 seconds (up to 64 items/second when inventory capacity permits):

1. If its buffer is empty, it pulls up to 16 items from the adjacent container behind it.
2. If its buffer contains an item, it pushes up to 16 items into the adjacent container in front of it.
3. The native Hytale `ItemContainer.moveItemStackFromSlot` transaction performs the move, preserving item stack metadata.
4. If the destination is full or missing, the source item remains in place.
5. Only loaded adjacent block storage is inspected; no chunk is force-loaded.

Conveyors and robot arms require enabled, non-overloaded kinetic power. Funnels and tunnels are passive and do not require a shaft connection.

## Current limits

- Transport is discrete and transaction-based, capped at 16 items per 0.25-second interval; it is not continuous item rendering. If the destination fills during a batch, earlier successful moves remain committed and later items stay in the source.
- The current route is strictly linear: one rear input and one front output. The robot arm currently uses this deterministic adjacent-block route; selectable reach, filters, and multi-target placement are not implemented.
- Filtering, split lanes, junctions, vertical lifts, and multi-output routing are not implemented.
- Each block has a one-slot buffer, intentionally keeping storage bounded.
- Live Hytale server testing is still required for rotation conventions, container interactions, and multi-block route behavior.

## Deployer arm — first runtime slice

The Deployer Arm now has a native one-slot item buffer and uses the same bounded,
rotation-aware powered logistics cadence as the conveyor and robot arm. When its
buffer is empty it pulls one item from the adjacent rear container; when occupied
it attempts to move that item into the adjacent front container. It does not force
chunk loads and pauses when it has no valid kinetic power.

This is a logistics hand-off foundation, not yet world-block placement or item-use
automation. Those actions require a separately verified Hytale server interaction
API and will be added without bypassing normal item-use rules.
