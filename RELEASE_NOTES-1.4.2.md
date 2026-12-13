# Modular Machinery: Community Edition More Extensions 1.4.2

MMCE More Extensions 1.4.2 is a stability release for the experimental Long V2 recipe requirements and the classic `appeng.*` custom AE2 buses.

The project was formerly known as MMCE GUI Edit / MMCEGE. Existing technical identifiers remain unchanged:

- Mod id: `mmceguiext`
- Config path: `config/mmceguiext/`
- Java packages and public API
- CraftTweaker namespace: `mods.mmceguiext`
- Runtime command prefix: `mmcege:`

## Controller and hatch compatibility

- Includes both fixes from 1.4.2-beta.1. Destroyed custom hatches drop their serialized contents in one block item, and the crafting-context Mixin uses a private instance helper for Cleanroom.
- Mixed output buses now load definitions that contain `capacity_card` components, including sparse indexes.
- Existing callers can still access the original `GasInventory` signature. The new long-backed inventory imports nested legacy `GasTank` data and exposes full amounts to the GUI.

## Long V2 stability

- Keeps the explicit experimental requirement types `mmceguiext:fluid_long` and `mmceguiext:gas_long`.
- Keeps `experimental.enableLongFluidGasRequirements=false` as the default.
- Covers ordinary start/finish requirements only. Long per-tick requirements are not included.
- Preserves full `long` precision when no MMCE `RecipeModifier` changes the amount.
- Rejects modified amounts above the exact integer range of `double` instead of continuing with a rounded result.
- Calculates available parallelism with division-based bounds, avoiding intermediate multiplication overflow.
- Uses the same amount model for simulation, start checks, real input consumption, output-space checks, and final output.
- Verifies real transfers and does not treat partial extraction or insertion as success.
- Uses native long handlers directly and bounded chunks for Forge/Mekanism int handlers.
- Keeps full Long values in JEI tooltips while retaining compatible `FluidStack` / `GasStack` icons.

## Classic AE2 custom-bus stability

- Targets the classic `appeng.*` API path only.
- Keeps AE2S native custom-bus support postponed.
- Uses long logical capacities for mixed-bus fluid and gas storage.
- Preserves AE fluid stack long quantities.
- Stores gas quantities in MMCEME-owned long storage while exposing a bounded Mekanism compatibility view.
- Writes long capacities and gas quantities to NBT and migrates legacy int/GasInventory data.
- Preserves stored overflow when capacity cards are removed, capacity is lowered, or the AE network is unavailable.
- Improves proxy lifecycle, reconnect, chunk unload, drop/settings NBT, capacity-card, and safe-removal behavior.
- Reports AE network access failures once per state transition and clears the diagnostic state after recovery.

## Upgrade notes

- Replace `Modular-Machinery-Community-Edition-More-Extensions-1.4.1.jar` with `Modular-Machinery-Community-Edition-More-Extensions-1.4.2.jar`.
- Back up worlds before testing Long V2 or custom AE buses.
- Fully restart after changing the experimental Long option or custom-bus JSON.
