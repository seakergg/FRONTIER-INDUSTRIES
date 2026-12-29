# Conveyor Item Transport

## Runtime behavior

A placed `Machine_Conveyor_Belt` has:
- the normal persistent `FrontierMachineRuntime` block component;
- a native one-slot `ItemContainerBlock` buffer;
- the primary `Frontier_OpenMachineContainer` interaction so a player can insert or remove items.

When the belt is enabled, not overloaded, and receiving kinetic power, it attempts one transfer every 0.25 seconds.

1. If its buffer is empty, it tries to pull one item from the adjacent container behind the belt.
2. If its buffer contains an item, it tries to push one item into the adjacent container in front of the belt.
3. Direction is the block's local +X axis transformed by the placed block's Hytale rotation.
4. Transfers use Hytale's native `ItemContainer.moveItemStackFromSlot` transaction, preserving the original stack data rather than rebuilding stacks from item IDs.
5. The transfer only examines the two adjacent block positions and skips positions without loaded chunk storage.

## Placement

- The belt must receive kinetic power through the existing shaft/direct-contact network.
- The belt's input container must touch its rear face.
- Its output container must touch its front face.
- A belt can connect to another belt or to another block that exposes `ItemContainerBlock`.
- The one-slot belt buffer is intentionally small; it behaves as a moving transport segment, not a storage chest.

## Current limits

- Transfer is discrete, one item per 0.25-second interval, not continuous visual item movement.
- No item filtering, split-lane routing, vertical belt lift, or automatic junction selection yet.
- A blocked output leaves the item safely in the belt buffer.
- A disconnected or unpowered belt does not transfer items.
- Live Hytale server testing is still required to verify rotation conventions and native container behavior with real placed chests and machines.