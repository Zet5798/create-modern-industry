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
| `modernindustry:turbine_fuels` | `modernindustry:steam` | Pipe fuels for the Industrial Turbine. The intake always rejects `spent_steam`, including broad tag overrides. |
| `modernindustry:engine_fuels` | `modernindustry:synthetic_fuel`, `modernindustry:hydrogen` | Accepted in `Fuel Engine`, `Fuel Burner`, and `Fuel Canister` (liquids run standard/`KINDLED` tier; `modernindustry:gas`-tagged fluids run emergency/`PASSIVE` tier) |
| `modernindustry:gas` | `hydrogen`, `oxygen`, `chlorine`, `steam`, `spent_steam` | Virtual gas fluids with real bucket items (usable in `Smart Fluid Pipe` filters/Spouts); `Electrolyzer` isolates `Hydrogen` (`BACK`/`LEFT`) vs `Oxygen`/`Chlorine` (`FRONT`/`RIGHT`) |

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
- `#modernindustry:pacer_charges`

### Workshop additions

The single-sheet Water recipes are `modernindustry:hydraulic_press/water_iron_sheet` and `modernindustry:hydraulic_press/water_copper_sheet`. Oxygen-assisted recipes include `bulk_iron_sheets`/`bulk_copper_sheets` (2× sheets from ordinary ingots + 100 mB Oxygen) and `oxygen_roast_iron`/`oxygen_roast_copper` (raw ore + 150 mB Oxygen → 1 ingot + 50% bonus ingot). Caustic electrorefining yields 1 guaranteed ingot plus a chance-based bonus ingot (`electrorefining.ironBonusChance` / `electrorefining.copperBonusChance`, default `0.5`). On a Depot or Belt, the press prefers a supported fluid in its own buffer when a neighboring tank also offers another recipe. Multi-ingredient, heated and fluid-output recipes require a Basin.

The directional `modernindustry:engine_cylinder` block uses `facing` for the outward vent. Liquid engine fuels in `#modernindustry:engine_fuels` use the [radial layout multipliers](BALANCE.md#radial-fuel-engine). Tag a gas in `#modernindustry:gas` to use the emergency gas path without these multipliers.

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
