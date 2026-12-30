# Foundation Logistics Transport

## Implemented directional transport

The Foundation logistics blocks now share one bounded, server-authoritative item-transfer path:

- `Machine_Conveyor_Belt`: powered linear transport; it only moves while receiving kinetic power.
- `Machine_Robot_Arm`: powered single-item pick-and-place; performs one transfer per shaft revolution, with cycle timing derived from live RPM and the same one-slot buffer and adjacent input/output contract.
- `Machine_Funnel`: passive directional insertion/extraction buffer; its existing fluid port remains available.
- `Machine_Tunnel`: passive directional transfer buffer for adjacent logistics containers.

Each block has a one-slot native `ItemContainerBlock` buffer and opens through `Frontier_OpenMachineContainer`. The placed block rotation defines local +X; powered conveyors, Deployer Arms, and Robot Arms also invert that direction when the kinetic network runs in reverse. Passive Funnels and Tunnels retain their placed direction.

## Transfer cycle

Conveyors and Deployer Arms attempt a bounded batch of up to 16 single-item transfers per 0.25 seconds. The Robot Arm instead performs one single-item transfer per shaft revolution (20 RPM = one cycle every 3 seconds):

1. If its buffer is empty, it pulls items from the adjacent input side (up to 16 per batch on conveyors/deployer arms; one on the robot arm).
2. If its buffer contains an item, it pushes items into the adjacent output side (same per-machine limit).
3. Reversing the kinetic direction swaps the powered machine's input and output sides without changing the block's stored rotation.
3. The native Hytale `ItemContainer.moveItemStackFromSlot` transaction performs the move, preserving item stack metadata.
4. If the destination is full or missing, the source item remains in place.
5. Only loaded adjacent block storage is inspected; no chunk is force-loaded.

Conveyors and robot arms require enabled, non-overloaded kinetic power. Funnels and tunnels are passive and do not require a shaft connection.

## Current limits

- Transport is discrete and transaction-based. Conveyors and Deployer Arms are capped at 16 items per 0.25-second interval; the Robot Arm is capped at one item per shaft revolution. It is not continuous item rendering. If the destination fills during a batch, earlier successful moves remain committed and later items stay in the source.
- The current route is strictly linear: one input and one output on opposite sides. Powered transport reverses those sides with shaft direction; the robot arm still uses this deterministic adjacent-block route. Selectable reach, filters, and multi-target placement are not implemented.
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
