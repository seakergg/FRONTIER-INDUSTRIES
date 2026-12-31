# Foundation Logistics Transport

## Implemented directional transport

The Foundation logistics blocks share one bounded, server-authoritative item-transfer path:

- `Machine_Conveyor_Belt`: powered linear transport; moves only while receiving valid kinetic power.
- `Machine_Deployer_Arm`: powered one-slot logistics hand-off; currently transfers items between adjacent containers and does not yet place blocks or invoke item use.
- `Machine_Robot_Arm`: powered single-item pick-and-place; performs one transfer per shaft revolution using live RPM and a one-slot buffer.
- `Machine_Funnel`: passive directional insertion/extraction buffer; its existing fluid port remains available.
- `Machine_Tunnel`: passive directional transfer buffer for adjacent logistics containers.

Each block has a one-slot native `ItemContainerBlock` buffer and opens through `Frontier_OpenMachineContainer`. The placed block rotation defines local +X. Powered conveyors, Deployer Arms, and Robot Arms also invert that direction when the kinetic network runs in reverse. Passive Funnels and Tunnels retain their placed direction.

## Transfer cycle

Conveyors and Deployer Arms attempt a bounded batch of up to 16 single-item transfers per 0.25 seconds. The Robot Arm performs one single-item transfer per shaft revolution (20 RPM = one cycle every 3 seconds):

1. If the buffer is empty, the machine pulls from its input side. Conveyors and Deployer Arms may move up to 16 items per cycle; the Robot Arm moves one.
2. If the buffer contains an item, the machine pushes toward its output side using the same per-machine limit.
3. Reversing kinetic direction swaps the powered machine's input and output sides without changing the block's stored rotation.
4. The native Hytale `ItemContainer.moveItemStackFromSlot` transaction performs each move, preserving item stack metadata.
5. If the destination is full or missing, the source item remains in place.
6. Only already-loaded adjacent block storage is inspected; no chunk is force-loaded.

Conveyors, Deployer Arms, and Robot Arms require enabled, non-overloaded kinetic power. Funnels and Tunnels are passive and do not require a shaft connection.

## Route graph foundation

`ConveyorRouteGraph` provides a deterministic, bounded breadth-first planner over a caller-supplied snapshot of directed conveyor connections. It chooses the shortest reachable endpoint, resolves equal-length branches by coordinate order, prevents cycles/duplicate visits, and enforces a maximum visited-node budget. Its `loadedSnapshot` builder now creates an immutable, coordinate-sorted adjacency snapshot from caller-confirmed loaded nodes, drops edges to unloaded/unknown nodes, deduplicates connections, and rejects null entries in the loaded-node snapshot. The planner remains world-agnostic: it does not inspect blocks or force-load chunks. `ConveyorPortTopology` now resolves directed adjacency from caller-supplied input/output port layouts. It supports straight segments, corners, and multi-output splitter layouts, requires matching opposing ports, ignores unloaded neighbors and coordinate overflow, rejects null entries in the loaded-node snapshot, and returns an immutable deterministic graph. The topology layer also exposes a caller-owned round-robin splitter selector. Its cursor advances only when the caller confirms a successful transfer, so a blocked output does not consume its turn. The splitter cursor can now be stored in `MachineRuntimeComponent` and is included in its codec and clone state. The component canonicalizes connected outputs by coordinate (ignoring duplicate edges and rejecting null nodes) before selecting from its persisted cursor. A list-based transfer-result overload uses that same canonical unique output set when advancing the cursor, preventing duplicate graph edges from desynchronizing selection and advancement. A destination-aware overload additionally verifies that the reported successful destination still matches the output selected by the current cursor; stale or mismatched destinations and failed transfers cannot consume a turn. A null or empty output snapshot resets the cursor to zero, preventing stale round-robin state from surviving removal of every connected output. Machine-owned selection, clone behavior, duplicate normalization, and destination validation are unit-tested. `ConveyorPortLayoutResolver` now converts the native `RotationTuple` index and current kinetic direction into cardinal input/output faces for `conveyor_belt`; it uses the same invalid-rotation identity fallback as the existing transport runtime. Rotation coverage and direction reversal have automated tests. `ConveyorNetworkSnapshot` now composes those descriptors across a caller-supplied loaded-node set, producing a deterministic immutable directed graph in one operation; tests cover a connected chain, reversed-direction disconnection, unloaded nodes, invalid descriptors, and deep immutability. This remains a mapping layer only: native loaded-world discovery, runtime graph invalidation, and graph-based item transfer are still not wired into the Hytale server tick.

## Current limits

- Transport is discrete and transaction-based. Conveyors and Deployer Arms are capped at 16 items per 0.25-second interval; the Robot Arm is capped at one item per shaft revolution. This is inventory transfer, not continuous item rendering.
- The current route is strictly linear: one input and one output on the same oriented axis. Powered transport reverses the axis with shaft direction. The Robot Arm supports independently configured pickup/drop offsets from 1 to 8 blocks on either side; defaults remain one block behind and one block ahead. Its persisted pickup filter supports up to 32 item IDs in whitelist or blacklist mode. The filter is applied only when picking items into the arm buffer; existing buffered items can still be delivered after a filter change.
- Robot Arm pickup/drop offsets and whitelist/blacklist item filters are persisted and configurable through the runtime component. Funnel and Tunnel now also support persisted 32-entry whitelist/blacklist pickup filters. A player-facing configuration UI, in-world filter editing, and filter presets are not implemented. Multi-target placement is not implemented.
- Funnel/Tunnel filters apply only when picking items into their one-slot buffer; already buffered items can still be delivered after a filter change. Each device now also has independently persisted insertion and extraction toggles; disabling insertion prevents pickup, while disabling extraction preserves buffered items until re-enabled. Input and output endpoints can each have up to two ordered targets along the facing axis (defaults: -1/+1). Primary endpoints are mandatory; secondary offsets are optional (zero disables them). Offsets are bounded to 1–8 blocks and all configured endpoints must be distinct. The first usable input is selected. Output preference rotates only after a successful buffered extraction, so both outputs receive service when both are available; if the preferred output is missing or cannot accept items, the other output is tried immediately. The round-robin preference persists across saves and reloads. This is dual-endpoint routing, not a general graph: splitters, arbitrary junctions, vertical lifts, and more than two endpoints per side are not implemented. Configuration still requires runtime code.
- Each block has a one-slot buffer, intentionally keeping storage bounded.
- Automated world-block placement and item-use actions are not implemented for the Deployer Arm. They require a separately verified Hytale server interaction API and must respect normal item-use rules.
- Robot Arm targets and adjacent Funnel/Tunnel/conveyor endpoints use widened coordinate arithmetic; positions outside the signed world-coordinate range are rejected without wraparound or escaping the server tick.
- Live Hytale server testing is still required for rotation conventions, container interactions, and multi-block route behavior.

