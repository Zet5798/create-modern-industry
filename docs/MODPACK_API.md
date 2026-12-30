# Modpack & Addon Data-Driven API (`modernindustry`)

Every overhead processing actor, the open-topped `Reaction Vat` pool, the `Industrial Turbine`, and the `Fuel Engine` are fully data-driven via standard NeoForge **recipes** and **tags** — zero Java dependency or hardcoding required. Compatible with datapacks, KubeJS datapack scripts, and companion mods.

---

## 1. Machine & Pool Recipe Types

All six recipe types share the same clean JSON schema:

| Recipe Type | Actor / Workspace |
|---|---|
| `modernindustry:hydraulic_press` | 2 blocks above Create `Belt`, `Depot`, or `Basin` (rear pressurized fluid buffer supported) |
| `modernindustry:electrolyzer` | 2 blocks above Create `Basin` (gas outputs tagged `modernindustry:gas` route `UP`) |
| `modernindustry:electrorefining` | 2 blocks above Create `Basin` (dipping hoist; Water/Caustic baths) |
| `modernindustry:centrifuge` | 2 blocks above Create `Basin` (rotating perforated basket) |
| `modernindustry:precision_assembler` | 2 blocks above Create `Basin` (side Hydrogen vial or Basin fluid) |
| `modernindustry:vat_cooling` | Open `Reaction Vat` cooling/condensing pool cooled by Create `Encased Fan` (+ optional Snow/Ice); defaults: `volatile_electrolyte → synthetic_fuel`, `steam → water`, `spent_steam → water` |

### Full JSON Schema (all fields except `type` are optional)

```json
{
  "type": "modernindustry:centrifuge",
  "ingredients": [
    { "item": "minecraft:gravel" }
  ],
  "fluid_ingredients": [
    { "fluid": "minecraft:water", "amount": 250 }
  ],
  "results": [
    { "id": "minecraft:flint", "count": 1 },
    { "id": "minecraft:iron_nugget", "count": 1, "chance": 0.35 }
  ],
  "fluid_results": [
    { "id": "minecraft:water", "amount": 100, "chance": 0.5 }
  ],
  "processing_time": 80,
  "heat_requirement": "none",
  "min_cooling_tier": "none"
}
```

- `chance`: float `0.0`–`1.0` (defaults to `1.0`). Guaranteed outputs always drop; machines reserve space for worst-case outputs so items never void.
- `heat_requirement`: `"none"` (default), `"heated"` (`KINDLED` Blaze Burner below the `Basin`), or `"superheated"` (`SEETHING` Blaze Burner).
- `min_cooling_tier` (`vat_cooling` only): `"none"`, `"air"`, `"chilled"` (Snow/Ice), or `"frost"` (Packed/Blue Ice).
- `processing_time`: work units (`1` unit/tick at `16 RPM`). For `vat_cooling`, `100` = `1.0×` `reaction_vat.baseCondenseRate` (`50` = `2×` faster, `200` = half speed).

---

## 2. Custom `vat_cooling` Example

Add a custom fan-cooled open-pool conversion (e.g., turning another mod's hot brine into cool fuel):

```json
{
  "type": "modernindustry:vat_cooling",
  "fluid_ingredients": [
    { "fluid": "mymod:hot_brine", "amount": 1 }
  ],
  "fluid_results": [
    { "id": "modernindustry:synthetic_fuel", "amount": 1 }
  ],
  "processing_time": 100,
  "min_cooling_tier": "chilled"
}
```

---

## 3. Public Modpack Tags

### Fluid tags (`data/modernindustry/tags/fluid/`)

| Tag | Default Entries | Effect |
|---|---|---|
| `modernindustry:turbine_fuels` | `modernindustry:steam`, `modernindustry:pressurized_steam` | Pipe fuels for the Industrial Turbine. The intake always rejects `spent_steam` and `vent_gas`, including broad tag overrides. **`modernindustry:supercritical_steam` is intentionally excluded** from this tag by default so the `Industrial Turbine` stays on ordinary `steam` (and Phase 2 `pressurized_steam`); only the `Mega Steam Turbine` accepts `supercritical_steam` directly alongside `#modernindustry:turbine_fuels`. |
| `modernindustry:high_pressure_steam` | `modernindustry:pressurized_steam` | High-pressure steam tier introduced in PACER 2.1 Phase 2. |
| `modernindustry:engine_fuels` | `modernindustry:synthetic_fuel`, `modernindustry:hydrogen` | Accepted in `Fuel Engine`, `Fuel Burner`, and `Fuel Canister` (liquids run standard/`KINDLED` tier; `modernindustry:gas`-tagged fluids run emergency/`PASSIVE` tier) |
| `modernindustry:gas` | `vent_gas`, `hydrogen`, `oxygen`, `chlorine`, `steam`, `spent_steam`, `pressurized_steam`, `supercritical_steam`, `helium_3` | Virtual gas fluids with real bucket items (usable in `Smart Fluid Pipe` filters/Spouts); `Electrolyzer` isolates `Hydrogen` (`BACK`/`LEFT`) vs `Oxygen`/`Chlorine` (`FRONT`/`RIGHT`). Note: `modernindustry:heavy_water` is a finite **liquid** (`canConvertToSource(false)`), not a `#modernindustry:gas`. |

### Upgrading steam and gas lines

The Fuel Burner uses Create’s native `blaze` block state for Basin heat. Update custom blockstate files and commands from `heat_level=passive` to `blaze=smouldering`. The `none`, `kindled` and `seething` values use the same new property name. The block entity retains the original saved fuel, oxygen and heat tier and restores the state on its next server tick. The `fading` variant renders as kindled.

Switch Smart Fluid Pipe filters on exhaust lines to the Spent Steam Bucket. Only the turbine's stored exhaust migrates. Existing steam in pipes and other tanks retains its ID. Both gases condense to water in a fan-cooled vat. Disabling synthetic fuel cooling affects only the synthetic fuel recipe.

In `modernindustry-common.toml`, `fuel_engine.hydrogenDrainPerTick` now supports 7–100 mB/tick. NeoForge corrects the former default of 2 to 7. A gas charge smaller than the configured dose waits for the next refill. The independent `fuel_burner.hydrogenDrainPerTick` supports 1–100 with a default of 2. Check both electrolysis recipes when changing speed, stress, engine output or yields.

### Block tags (`data/modernindustry/tags/block/`)

| Tag | Default Entries | Effect on `Reaction Vat` |
|---|---|---|
| `modernindustry:vat_heat_passive` | `magma_block`, `fire`, `soul_fire`, `lava`, `campfire`, `soul_campfire` | `1.5×` heat multiplier (lit campfires only) |
| `modernindustry:vat_heat_kindled` | *(empty hook for modded burners)* | `2.0×` heat multiplier |
| `modernindustry:vat_heat_seething` | *(empty hook for modded super-burners)* | `3.5×` heat multiplier |
| `modernindustry:vat_coolants_chilled` | `snow_block`, `snow`, `powder_snow`, `ice` | `1.5×` power / `2×` condensation rate (airflow passes through) |
| `modernindustry:vat_coolants_frost` | `packed_ice`, `blue_ice` | `2.0×` power / `3×` condensation rate (airflow passes through) |

### Item tags

- `#c:gears` (`modernindustry:gear_blank`)
- `#modernindustry:pacer_concrete_backing` (all 16 vanilla `minecraft:*_concrete` items, copied from the block tag)
- `#modernindustry:pacer_charges` (`modernindustry:standard_pulse_charge`, `modernindustry:high_yield_fusion_capsule`, `modernindustry:catalytic_fusion_capsule`)

### Workshop additions

The single-sheet Water recipes are `modernindustry:hydraulic_press/water_iron_sheet` and `modernindustry:hydraulic_press/water_copper_sheet`. Oxygen-assisted recipes include `bulk_iron_sheets`/`bulk_copper_sheets` (2× sheets from ordinary ingots + 100 mB Oxygen) and `oxygen_roast_iron`/`oxygen_roast_copper` (raw ore + 150 mB Oxygen → 1 ingot + 50% bonus ingot). Caustic electrorefining yields 1 guaranteed ingot plus a chance-based bonus ingot (`electrorefining.ironBonusChance` / `electrorefining.copperBonusChance`, default `0.5`). On a Depot or Belt, the press prefers a supported fluid in its own buffer when a neighboring tank also offers another recipe. Multi-ingredient, heated and fluid-output recipes require a Basin.

The directional `modernindustry:engine_cylinder` block uses `facing` for the outward vent. Liquid engine fuels in `#modernindustry:engine_fuels` use the [radial layout multipliers](BALANCE.md#radial-fuel-engine). Tag a gas in `#modernindustry:gas` to use the emergency gas path without these multipliers.

## PACER 2.1 Phase 1 Contracts

See [PACER_V2.md](PACER_V2.md#pacer-21-phase-1--thermal-reservoir--supercritical-steam) for the full gameplay model.

### `modernindustry:supercritical_steam`

- Virtual gas (`#modernindustry:gas`) with real bucket/filter item `modernindustry:supercritical_steam_bucket` (`density=-600`, `viscosity=40`, `temperature=700`, `lightLevel=8`).
- Excluded from `#modernindustry:turbine_fuels` by default so ordinary `steam`, Create boilers, and `Industrial Turbine` remain unchanged. Note that `IndustrialTurbineBlockEntity.isSteamFuel` only hard-blocks `spent_steam` and `vent_gas`, so custom pack overrides adding `supercritical_steam` to `#modernindustry:turbine_fuels` are not blocked by code — pack authors should keep it out unless intentionally rebalancing the small turbine.
- `MegaTurbineBlockEntity.isMegaFuel` accepts `modernindustry:supercritical_steam` or any fluid accepted by `IndustrialTurbineBlockEntity.isSteamFuel`. Under `supercritical_steam`, it consumes **`8 mB` per `5` ticks** (`1.6 mB/t` = `32 mB/s`, `163,840 SU·t/mB` for one ring). Under ordinary `steam`, it consumes `pacer.megaTurbineTier1DrainPerTick` (`16 mB/t` default).

### New `[pacer]` Config Keys (`config/modernindustry-common.toml`)

All keys below are versioned additions for 2.1 so existing 2.0 TOMLs keep predictable behavior while upgrading:

| Key | Default | Range | Effect |
|---|---:|---|---|
| `cavityHeatPerStandardCharge` | `30000` | `1000–500000` | Heat-eq units injected by one unbacked `7³` Standard charge. |
| `cavityHeatMaxMultiplier` | `4.0` | `1.0–16.0` | Max `heatStore` as a multiple of one High-Yield pulse for that cavity size & backing. |
| `cavityHeatAmbientLossPerDay` | `0.10` | `0.0–0.50` | Base fraction of `heatStore` lost per `24,000` loaded ticks (`0` disables; multiplied by backing factor: `ROCK_SALT=0.8`, `NATURAL`/`CONCRETE=1.0`, `NONE=1.5`). |
| `naturalDomeBonusMultiplier` | `1.35` | `1.0–3.0` | Thermal multiplier for unlined natural `Rock Salt` cavities (supersedes `1.25` from 2.0). |
| `exchangerMaxSaltPerSec` | `200` | `100–800` | Heat Exchanger salt throughput (mB/s); drives `cyclePeriod = clamp(round(20 × 100 / value), 1, 20)`. |
| `exchangerBaseSteamPerHundred` | `400` | `100–1000` | Ordinary steam-eq (mB) per `100` salt-eq before depth bonus (`supercritical_steam` = `1/20th`). |
| `gasCapacityMb` | `16000` | `4000–64000` | Primary `Vent Gas` and dome pressure cap (mB). Relief triggers at `90%` and bleeds to `75%`. |
| `megaTurbineTier1Su` | `131072.0` | `1024.0–262144.0` | Active rated Mega Steam Turbine output (SU @ `64 RPM`). |
| `megaTurbineTier1DrainPerTick` | `16` | `1–128` | Active ordinary `steam` drain per tick at rated Mega output (`128` = `1× 256 RPM` Create pump). |
| `diagnosticSnapshots` | `false` | `true/false` | Opt-in structured `PACER_DIAG` log at each pulse, phase transition, and `IDLE` waiting-reason change (quiet on routine ticks). |

> Legacy 2.0 keys `megaTurbineMaxSu` (`65536.0`) and `megaTurbineSteamDrainPerTick` (`8`) remain defined in `ModConfig` for TOML compatibility, but runtime `ModConfig.megaTurbineMaxSu()` and `megaTurbineSteamDrainPerTick()` now read `megaTurbineTier1Su` and `megaTurbineTier1DrainPerTick`.

### `HeatExchangerBlockEntity.OutputMode` Compat Contract

- NBT string tag `OutputMode` accepts `"SUPERCRITICAL_STEAM"` or `"STEAM"`.
- Newly placed exchangers default to **`SUPERCRITICAL_STEAM`**.
- **Missing `OutputMode` on NBT load defaults to `"STEAM"`**, preserving existing 2.0 worlds and schematics without mid-pipe fluid mismatches.
- Any unknown non-empty value when `OutputMode` is present resolves to `SUPERCRITICAL_STEAM`.
- Empty-hand right-click (`toggleOutputMode`) switches modes **only when the output buffer is empty** (`steam.amount() == 0`) and immediately calls `level.invalidateCapabilities(worldPosition)`.
- Output remainders persist in `ScCarry` (`0..19`).

### `PacerVersion: 3` Console Migration Contract

- Saves written by 2.1 emit `PacerVersion: 3` plus `HeatStore` (long, clamped `0..100_000_000`), `MaxHeatStore` (long), `HeatTier` (`0..4`), `HeatRemainder` (`0..99`), and server-only `DecayRemainder` (double, `0..100_000`).
- Loading `PacerVersion: 2` keeps `bounds`, `Cold`, `Hot`, `Pressure`, `Efficiency`, and `HeatBudget`, ignores any `HeatStore` field (initializes `heatStore = 0`, `heatTier = 0`, `heatRemainder = 0`, `decayRemainder = 0.0`) to prevent double-counting hot salt, and re-emits `PacerVersion: 3` on save.
- Loading `PacerVersion < 2` retains the 2.0 `Standby` recovery contract (`legacyRecovery = true`).
- `ArmoredViewportBlock` and `BoreholeCasingBlock` expose `heat_level` (`0..4`, vanilla light `0/4/8/12/15`). Unassembling or `PacerPanelCleanup` resets `heat_level=0` alongside `assembled=false`.

## PACER 2.1 Phase 2 Contracts

- **Fluids & tags:** `modernindustry:critical_molten_salt` (`BaseFlowingFluid`, `1,500 K`, light `15`, bucket `critical_molten_salt_bucket`, excluded from `#modernindustry:gas` & `#modernindustry:turbine_fuels`) and `modernindustry:pressurized_steam` (virtual gas in `#modernindustry:gas`, `#modernindustry:high_pressure_steam`, and `#modernindustry:turbine_fuels`, bucket `pressurized_steam_bucket`).
- **`WellheadFlangeBlockEntity` 4-tank view:** `getTanks() == 4` — tank `0`: cold `molten_salt`, tank `1`: `superheated_molten_salt` (`outletOpen()`), tank `2`: recovered `vent_gas` from `GasScrubber`, tank `3`: filtered `critical_molten_salt` (`outletOpen() && heatTier() >= 4`, backed by the same `hotSalt` pool so unfiltered `drain(int)` stays strictly `superheated_molten_salt`).
- **`FlashExchanger` (`3×2×1` max) & `ThermalAccumulator` (`3×3×5` max):** schematic/template pastes omitting `"Controller"` automatically set `poolDirty = true` on `read()` and re-form on the first server tick. `FlashExchanger` `OutputMode` supports `"SUPERCRITICAL_STEAM"`, `"PRESSURIZED_STEAM"`, and `"STEAM"`.
- Each Flash Exchanger adds 32,000 mB to each port. Use an empty hand to cycle a drained output. Removing a member can leave excess fluid above the new limit. New fills are refused until there is space. The display reports the last 20 ticks of steam production, stored tank volumes, and explicitly flags unloaded bank controllers or unavailable linked consoles.
- Hot drains on an Accumulator share 200 mB/t of reheating per cell. Simulating a drain reports availability without reserving salt or heat. Already reheated fluid from earlier saves drains first. Controller removal partitions strictly within the owning bank so adjacent banks cannot absorb satellites before donor heat/salt transfers; unloaded chunk checks block silent shrinks during placement merges.
- `PacerConsoleBlock.canDisconnect()` requires `coldSalt == 0`, `hotSalt == 0`, `gas == 0`, and `helium3 == 0` so sneak-wrenching never silently voids stored Helium-3.
- `PacerConsoleBlockEntity` exposes `blockingReasons()` and `projectedTierLabel()` so Goggles and Display Links report all simultaneous interlocks (salt shortage, gas pressure, `heat_full`, and valve reopen) rather than stopping at the first unmet condition.
- **Phase 2 `[pacer]` config keys:** `flashExchangerSaltPerBlockPerSec` (`400`, `100–1600`), `thermalAccumulatorCapacityPerBlock` (`60000`, `10000–500000`), `thermalAccumulatorLossPerDay` (`0.02`, `0.0–0.25`), `megaTurbineTier2Su` (`262144.0`, `1024.0–524288.0`), `megaTurbineStageBonus` (`0.50`, `0.0–1.0`).
- **Recipes:** `flash_exchanger`, `thermal_accumulator`, `vat_cooling/critical_salt_dump`, `vat_cooling/supercritical_steam_vent`, `vat_cooling/pressurized_steam_vent`.

## PACER 2.1 Phase 3 Contracts

- **Fluids & items:** `modernindustry:heavy_water` (finite liquid, `canConvertToSource(false)`, bucket `heavy_water_bucket`), `modernindustry:helium_3` (virtual gas in `#modernindustry:gas`, bucket `helium_3_bucket`), `irradiated_salt`, `irradiated_ash`, `fused_salt_crystal`, `incomplete_catalytic_capsule`, and `catalytic_fusion_capsule` (in `#modernindustry:pacer_charges`).
- **`modernindustry:sump_drain` (`Residue Sump Drain`):** registry ID preserved; extract-only `4×64` `IItemHandler` on `DOWN` and horizontal faces (`UP` returns `null`/absent, insert rejected, extraction disabled during `DETONATING`, persisted in `"Residue"` list NBT with duplicate-slot protection).
- **`GasScrubberBlockEntity` ports:** `UP` accepts/drains **`VENT_GAS` only**; `DOWN` accepts/drains **`HELIUM_3` only** (`4,000 mB` each). Both share the single per-tick recovery budget (`recoverGas` first, remainder to `recoverHelium3`).
- **`ChargeTier` NBT (`PacerConsoleBlockEntity`):** writes `"ChargeTier"` (`STANDARD` / `HIGH_YIELD` / `CATALYTIC`) and `"Helium3Store"` (`0..4,000`); reconciles legacy `"High"` flag on load (`high = chargeTier != STANDARD`).
- **`PacerShockwavePayload` v2:** protocol version `"2"`, payload fields `(BlockPos pos, float intensity, int radius)` with dist-safe listener dispatch (zero client class references in common code).
- **Data-driven Phase 3 recipes (`pacer_enabled`-gated):**
  - `centrifuge/vent_gas_cracking` (`group: "capsule"`)
  - `centrifuge/irradiated_salt_washing` (`group: "standard"`)
  - `electrolyzer/heavy_water_electrolysis` (`group: "standard"`)
  - `electrorefining/irradiated_ash_washing` (`group: "standard"`)
  - `hydraulic_press/fused_crystal_sheet` (`group: "standard"`)
  - `hydraulic_press/helium_roast_iron` & `hydraulic_press/helium_roast_copper` (`group: "capsule"`)
  - `sequenced_assembly/catalytic_fusion_capsule` (`group: "capsule"`)
- **Locked scope:** `Precision Assembler`, ordinary `steam`, Create boilers, and `Industrial Turbine` remain unchanged; no `gunpowder` refund recipe and no `Seismic Flywheel` block are included in 2.1.

## PACER 2.0.0

See the [surface layout and recovery guide](PACER_V2.md) for the new port positions. Back up worlds before upgrading from 1.x.

- `#modernindustry:pacer_dome_shell` and `#modernindustry:pacer_dome_pass_through` define sealing blocks and permitted equipment in the containment wall. Open doors do not seal it. The cavity shell and backing tags are separate. A salt cavity uses `#modernindustry:pacer_salt_backing` for the whole wall around its functional penetrations.
- Under `pacer`, the defaults are `boreholeMinDepth=8`, `boreholeMaxDepth=96`, `depthEfficiencyCap=1.65`, `domeMaxVolume=2048`, `dissolverStressImpact=8`, `dissolverWaterPerBlock=250` and `dissolverSaltYield=4`. Existing world configs keep their explicit values, including the previous vat size limit.
- Each console salt tank holds 128,000 mB. The wellhead's horizontal handler reports cold salt, available hot salt and recovered gas in tanks 0, 1 and 2. Unfiltered drains are hot salt only. A typed Vent Gas drain shares the scrubber's tank. The underside of a legacy console permits recovery until reassembly. Normal operation keeps raw pressure private.
- Legacy active boxes enter Standby and require rebuilding. Only validated v2 geometry can resume a saved v2 pulse. Depth scales exchanger water use and steam yield together. The salt batch stays independent of depth.
- Create Display Links on a PACER Console, linked Wellhead Flange or Gas Scrubber can read the dome pressure and seal, casing count and efficiency. The Pressure Relief Valve reports seal and pressure. A wellhead retains diagnostics for its linked console on failure, while fluid exchange still requires an operational plant.
- A Reaction Vat Display Link reads the pool controller from any connected member. Output is the sum of successful recipe fills in the last 20 ticks, in mB/s. It excludes direct fills, fan capacity and simulated transfers. Rates reset on pool reassembly or save reload. Steam and Spent Steam returning water share one mode. Volatile Electrolyte returning Synthetic Fuel has its own mode. Other recipes use the general cooling label.

## PACER materials and recipe controls

- The block tags `#modernindustry:pacer_cavity_shell`, `#modernindustry:pacer_salt_backing` and `#modernindustry:pacer_concrete_backing` (default: all 16 vanilla `minecraft:*_concrete` blocks) control permissible shell material and the two backing grades. Specialized ports still require their correct block entities. The item tag `#modernindustry:pacer_charges` accepts completed charges. Added items use standard yield. Only `high_yield_fusion_capsule` selects the higher yield.
- Molten Salt and Superheated Molten Salt are liquids. Vent Gas is a virtual gas with a bucket for smart filters. Keep input and return lines separate. The console only exposes gas to a correctly mounted running scrubber. Spent Steam and Vent Gas are excluded from turbine fuel even if added to a custom fuel tag.
- Common configuration under `pacer` controls chamber yield, backing, minimum interval, valve hold, scrubber rate and stress, turbine capacity and drain, destruction, three failure powers and visual cues. Switch off `generateDomes` to suppress new deposits. Pack authors can replace `modernindustry:rock_salt_dome` in the configured and placed feature registries or its NeoForge biome modifier. The feature makes one attempt per 56 chunks on average in Overworld biomes.
- Under `recipes.pacer`, the switches `salt`, `standardCharge`, `highYieldCapsule` and `emergencyCooling` control packing/crushing/mixing, standard assembly, capsule assembly and chilled salt recovery respectively. Reload server data after changing them. The NeoForge condition `{"type":"modernindustry:pacer_enabled","group":"standard"}` also accepts `salt`, `capsule` and `cooling`. These conditions apply to recipes loaded through other serializers, including Create. Disabling a recipe does not remove existing items.

## Create interaction contracts

- The Drop Breech on top of the Flange retains its top item handler. A stock Chute or inserting Funnel can receive a Mechanical Arm delivery. The final reserved item is unavailable for extraction. Keep the existing item stack limits and the `modernindustry:pacer_charges` tag.
- The front close request emits 15 from closing through hold. The scrubber forwards it outward. In Manual mode, Pulse 1 goes below the scrubber. Pulse 2 goes to the Drop Breech after the seal is confirmed. An early Pulse 2 releases a live charge. Repeat edges during the drop, detonation and hold are ignored. The one-shot operator override still reads above the breech. The comparator, pressure Threshold Switch and Display Link have distinct meanings described in the [operator guide](PACER.md#build-the-create-controls).
- A Create Fluid Valve directly under the surface Blast Valve selects the external drive in Assisted. Manual requires it. Reloading a valid v2 plant retains its stored state without replaying held redstone inputs. A legacy box enters Standby for recovery.
- With a USE Deployer, the Press and Assembler check enabled recipe fluid ingredients before accepting a supply. Other supported machines use their normal sided tank limits. Direct oxygen buckets exceed a burner's 500 mB oxygen capacity. Pipe oxygen from an Item Drain. Each generic drain pass takes up to 1,000 mB from a Fuel Canister, preserving the returned stack's custom data.
