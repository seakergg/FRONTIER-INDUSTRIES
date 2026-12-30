# Steam System

## Scope

This document describes the server-independent balance layer for the Foundation Steam Boiler and Steam Engine. It does not claim that either machine is fully connected to Hytale's world runtime.

## Boiler conversion

`SteamCycle.advanceBoiler` accepts bounded water and thermal-energy inputs, then converts water to steam at a one-to-one volume ratio. Conversion is limited by:

- remaining water,
- remaining steam capacity,
- stored thermal energy and heat-per-steam-unit,
- configured maximum steam production per second.

Unconsumed water and heat remain in the returned state. Steam cannot be produced without both water and heat. All values are finite, non-negative, and capacity checked.

## Engine conversion

`SteamCycle.advanceEngine` consumes no more than its rated steam demand for the supplied time step. RPM and torque scale linearly with the fraction of rated steam demand available. Below the configured minimum steam rate, the engine remains stopped and consumes no steam.

## Runtime integration still required

- Bind the boiler to verified Hytale water storage and a supported, validated heat-input source.
- Stage water consumption and steam output so failed destination writes cannot delete or duplicate fluid.
- Persist boiler thermal energy and steam inventory across chunk unloads and restarts.
- Connect the engine's steam input to its persistent storage and expose its output as a kinetic generator to the shaft network.
- Add machine status and configuration feedback.
- Verify placement, save/load, multiplayer behavior, and machine operation on a live Hytale 0.9.0 server.

This slice is domain logic with automated tests, not a live-server feature claim.

## Fuel and pressure protection

The deterministic fuel model tracks burn duration and heat output, while `SteamBurnerComponent` persists the active fuel and remaining burn state. The server adapter must apply the generated heat to the boiler's persistent thermal state; the model does not access world inventories directly.

Steam pipes use the existing `FluidNetwork` graph and the fluid ID `Fluid_Steam`. The graph already enforces node capacity, flow-rate limits, pressure gradients, pressure losses and pump requirements.

`SteamPressureSafetySystem` adds per-node working-pressure limits and relief valves. Call `apply(network, profiles, deltaSeconds)` immediately after the fluid graph tick. Each profile defines:

- maximum working pressure;
- relief-valve opening pressure, which must not exceed the working pressure;
- maximum vent volume per second.

Venting is rate-limited and conserves the network's remaining fluid volume. The result reports whether pressure remains above the pipe's working limit. It does not destroy pipes or silently discard contents. The adapter should use that status to warn or stop the connected machine.

These additions remain server-independent domain logic. Native Hytale pipe interactions, persistent fluid transfer and vent visuals still require target-version runtime validation.

## Fluid-network water intake and kinetic output

`SteamPlantNetworkAdapter.advanceFromWaterNode(...)` connects a named water node in the existing `FluidNetwork` to the deterministic boiler/engine controller.

- It accepts only the configured water fluid ID; other fluids are left untouched.
- The boiler's configured intake rate and remaining capacity limit the accepted amount.
- The fluid source is drained by exactly the amount accepted by the boiler.
- The returned plant state contains the updated water, steam and heat inventory.
- The returned kinetic state represents the engine output and can be published to a registered kinetic generator after the caller persists the new plant state.

The adapter is a deterministic integration boundary, not a complete native Hytale machine lifecycle. The server runtime still needs to serialize the fluid and plant updates on its world thread and persist both states together. The adapter intentionally does not write to the kinetic graph itself; the runtime owns generator registration and publication.

## Kinetic graph publication

After the caller has accepted the `NetworkTick` and persisted the returned plant state, `SteamPlantNetworkAdapter.publishToKineticNetwork(...)` publishes the engine RPM, torque and rotation direction to a registered kinetic generator node. When the plant is not powered, the adapter clears the generator output instead of leaving the previous tick's RPM active.

The kinetic graph then propagates the output through connected shafts, gearboxes and processing machines using their configured ratios, direction changes and efficiencies. This remains an explicit two-stage server operation: persist the successful plant tick, then publish its output on the world thread.

## Persistent machine-runtime handoff

The server-side boiler tick can publish its `NetworkTick` to the `MachineRuntimeComponent` belonging to the `steam_engine` block through `SteamPlantNetworkAdapter.publishToMachineComponent(...)`. The adapter validates the machine identity and updates the same generator output fields read by `KineticNetworkRuntime`.

This keeps the steam simulation independent from world discovery while allowing the existing bounded kinetic refresh to distribute power to connected machines. Disabled engines and non-powered ticks clear the saved generator output; invalid ratings are marked overloaded and stopped. The server tick owner must invoke this handoff after a successful plant-state update.

## Persistent boiler state

Each boiler can now hold a registered `SteamPlantComponent` containing water, steam and stored heat. The component validates all three values against the configured `BoilerSpec`, supports safe clone/persistence, and rejects invalid state updates before mutation.

`SteamPlantNetworkAdapter.advanceAndCommit(...)` reads the persisted state, advances the coupled water/heat/steam/engine simulation, drains only the water accepted by the boiler, and commits the returned boiler state. A disabled plant retains its stored contents, draws no water and returns stopped kinetic output. The plugin registers the component with the ChunkStore registry.

The server tick owner still has to call this adapter with the real world fluid network and publish the returned kinetic output to the matching machine component. Registration and tested state transitions do not by themselves establish that world-tick binding.

## Transactional plant runtime coordinator

`SteamPlantRuntimeController.advance(...)` coordinates a persistent burner, boiler and water tank in one deterministic operation:

1. Clone the burner and boiler components and advance the staged burner.
2. Build a temporary fluid graph from the current tank snapshot.
3. Advance the plant using only matching water and generated heat.
4. Drain the exact water amount accepted by the boiler.
5. Commit the staged burner and boiler state only after the tank drain succeeds.

This prevents fuel and boiler state from being committed when validation fails before the water transfer. A disabled boiler neither burns fuel nor draws water. A disabled or mismatched water tank cannot supply water; generated heat may still be stored in an enabled boiler.

The coordinator returns the engine's kinetic output for the caller to publish through the existing machine-component or kinetic-network adapter. It is not yet a registered Hytale tick system: automatic discovery of the paired burner, boiler and tank blocks, fuel insertion from native inventories, and world-tick publication remain separate integration work.

## Generator direction persistence

Steam-engine output now persists its signed rotation direction alongside RPM and torque. The kinetic graph runtime reads this value when it registers a generator, so reverse-driven steam engines no longer silently become forward-rotating after a graph refresh. Invalid directions are rejected and stop the generator; clone/persistence tests cover the reverse direction.

## Boiler block persistence

The placed `Machine_Steam_Boiler` block now declares both `FrontierSteamPlant` and `FrontierSteamBurner` in its BlockEntity components, initialized with empty, enabled state. Its two-slot native item container is exposed through the existing machine-container interaction. This makes the persisted state components part of the actual boiler block asset rather than registration-only types.

The container is currently an inventory surface; automatic fuel-item recognition and insertion into `SteamBurnerComponent` still require the fuel-item catalog and runtime inventory adapter. The boiler-to-engine and boiler-to-tank world adjacency tick is also not yet bound.

## Native machine-tick integration

The plugin now passes the registered burner and plant component types into `MachineRuntimeSystem`. During the server-owned machine tick, a placed boiler:

1. Reads its own persistent fluid port, which is part of the existing fluid network.
2. Stages its inventory, burner, plant and fluid storage before changing persistent state.
3. Recognizes `Ingredient_Stick` as a supported starter fuel; unknown item IDs are never consumed as fuel.
4. Runs the transactional burner/boiler controller using the actual tick delta.
5. Commits inventory, water, burner and plant state only after the staged simulation succeeds.
6. Publishes the resulting RPM and torque to one directly adjacent steam engine.

A steam engine no longer overwrites externally supplied steam power with its idle generator state. It clears stale output when no adjacent boiler remains. The first implementation intentionally uses direct boiler-to-engine adjacency; multi-block steam pipe routing and automatic tank-to-boiler topology are not yet part of this pairing rule.

The boiler uses a 100-unit water/steam capacity, 8-unit-per-second conversion and engine demand, 96 RPM rated speed, and 24 Nm rated torque. One stick burns for eight seconds at a capped heat rate of eight units per second. These are starter balance values and are covered by catalog tests.

When no steam engine is directly adjacent, the boiler still accepts water and burns supported fuel, but generated steam is retained in the persistent plant component instead of being consumed by a nonexistent engine. Once a neighboring engine is present, the next successful boiler tick can supply it. This prevents steam loss in incomplete or staged factory layouts.
