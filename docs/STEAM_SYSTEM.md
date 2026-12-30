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
