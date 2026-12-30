# PACER v2 · Surface plant and borehole

[Operator guide](PACER.md) · [Hand-started schematics](PACER_SELF_POWERED.md) · [2.0.0 verification](diagnostics/pacer-v2-release.txt)

Back up your world before upgrading. Existing 1.x chambers need [recovery and rebuilding](#recover-a-102-plant). Hold W on the Wellhead Flange to see the new surface lesson.

## Start the PACER 2.1 showcase

Use the [updated showcase schematic](schematics/pacer-showcase.nbt). The following coordinates are relative to its lower corner before rotation. Machine settings and piping are included. The test quantities below are starting supplies, not minimum requirements.

1. Wait for the dome and shaft to form. Check the Console at (25,25,12) and leave the water pool intact. The starter drive powers the intake and the feed to the primary exchanger.
2. Fill the shared Synthetic Fuel tank at (13,25,37) with 12 buckets for the auxiliary burners. Add 8 buckets of Caustic Solution at (48,25,40) for refining. The engine at (16,25,31) needs its own first bucket of Synthetic Fuel to start the pumps.
3. Feed 96 buckets of Molten Salt through a spray nozzle or the wellhead cold inlet. Load eight Catalytic Fusion Capsules into the Drop Breech at (25,26,13). Use an empty hand on the Console to switch from Standby to Assisted.
4. Watch the front of the three-ring turbine. The first steam drives the main shaft. After the third pulse, the filtered Critical Salt path can feed the six-tube bank. If the Console reports a full thermal bank, allow time for heat draw before the next pulse.
5. The single-ring turbine exhausts ordinary Steam. The Industrial Turbine on the starter shaft uses it and sends Spent Steam to the large Reaction Vat. The filtered return below that vat carries water back to the central tank.

Use the [bank review](PACER_21_REVIEW.md) and [test log](diagnostics/pacer-21/bank-verification.txt) to compare your readings. A copy already placed in a world retains its original shafts. The updated layout moves the intake pump at (9,25,14) and the water feed at (15,25,17) to the 64 RPM starter drive, clears the `y=26` overhead gap above every Basin and Depot (fixing clips at `(10,26,26)`, `(40,26,40)`, and `(46,26,40)`), extracts `irradiated_ash` beneath Centrifuge #1 at `(40,24,40)` → barrel `(40,23,40)`, and adds an inverted `Threshold Switch` at `(28,21,14)` (`16,000–32,000 mB`) paired via `Redstone Link` `(27,21,14)` → `(30,20,12)` to a `Clutch` at `(30,20,13)` so `ColdSaltTank` prioritizes returning cold salt to the Spray Nozzles before feeding `ThermalAccumulator.WEST`.

### Salt inventory & why an assisted pulse waits

The Console counts **only local salt** (`cold + hot >= loopMinSalt()`, `5,400 mB` on `7³` natural Rock Salt) and **local thermal headroom** (`heatStore + pulseHeat() <= maxHeatStore()`). External tanks and banks do not satisfy the interlock — and the Wellhead `critical_molten_salt` tank (`tank 3`) is a filtered view of the same `hotSalt` pool, not extra salt.

In the showcase, external salt buffers total **`1,016,000 mB`** (`HotSaltTank` `64,000`, `ColdSaltTank` `64,000`, `12`-block `ThermalAccumulator` `384,000`, `6`-tube `FlashExchanger` `192,000` hot + `192,000` cold, `1`-block HP `FlashExchanger` `32,000` hot + `32,000` cold, `HeatExchanger` `16,000` hot + `16,000` cold, and three `8,000 mB` relay tanks: `AccHotRelay`, `ColdDropRelay1`, `ColdDropRelay2`). With `96,000 mB` loaded, salt can easily sit downstream during tier 4 while a `151,875` catalytic pulse simultaneously exceeds the `253,125` headroom inside a `405,000` store. Goggles and Display Links now list **all simultaneous blockers** (e.g., both missing salt and `heat_full`), and setting `pacer.diagnosticSnapshots = true` emits a single `PACER_DIAG` line per pulse, phase change, or waiting-reason change.

### Two separate Helium-3 paths (showcase coordinates)

Do not conflate direct scrubber Helium-3 with Vent Gas cracking. Coordinates below are relative to the lower corner of `pacer-showcase.nbt` before rotation:

| Path | Source & Charge Tiers | Route in Showcase | Yield & Bottlenecks |
|---|---|---|---|
| **A. Direct discovery drop** | **`HIGH_YIELD` capsules only** (`STANDARD` = `0`, `CATALYTIC` = `0`) | `Gas Scrubber` `(25,25,11)` `DOWN` → pump `(25,24,11)` → `He3ScrubTank` `(25,20..22,11)` (`24,000 mB`) | `25–50 mB` `helium_3` per `HIGH_YIELD` shot (isolated from `UP` `VENT_GAS` line). Note: `CATALYTIC` shots leave `0 mB` direct Helium-3 here. |
| **B. Vent Gas cracking** | All tiers (`STANDARD` `250`, `HIGH_YIELD` `500`, `CATALYTIC` `250 mB` `vent_gas`) | `Gas Scrubber` `UP` → `VentGasTank` `(25,34..35,11)` → `Centrifuge #1` `(40,27,40)` over `Basin` `(40,25,40)` → `helium_3` `Smart Fluid Pipe` `(41,25,40)` → `He3Tank` `(43,25..27,40)` → press feed pump `(44,27,40)` → `Hydraulic Press` `(50,27,42)` | Per batch: `500 mB vent_gas + 250 mB water → 75 mB helium_3 + 250 mB hydrogen + 50% irradiated_ash`. **Coproduct & demand limits:** `H2Tank_E` `(40,25..27,37)` holds `24,000 mB` (`96` batches before backpressure unless drained), `irradiated_ash` drains via hopper `(40,24,40)` → barrel `(40,23,40)`, and each `helium_roast_iron` press cycle consumes **`150 mB helium_3` (`2×` one cracking batch)** — draining `He3Tank` whenever the `raw_iron` barrel runs continuously. |

Residue drops collect independently beneath the chamber via `Residue Sump Drain` `(25,3,13)` → hopper `(25,2,13)` → barrel `(25,1,13)` (`STANDARD`: `2× irradiated_salt + 50% irradiated_ash`; `HIGH_YIELD`/`CATALYTIC`: `2× irradiated_salt + 1× irradiated_ash + 25% fused_salt_crystal` on salt domes).

### Maintenance & restarting after stalls

- **Full tank or gas backpressure:** Drain `VentGasTank`, `H2Tank_E`, `HeavyWaterTank`, or the turbine exhaust tank (`< 75%` for full Mega output), then clear any blocked coproduct hopper/barrel. Once space opens, exchangers and machines resume automatically without resetting the plant.
- **Loss of starter fuel:** Prime the `Fuel Engine` `(16,25,31)` with `1,000 mB` `Synthetic Fuel` (or temporary `Hand Crank` on the starter shaft) so both water pumps (`(9,25,14)` and `(15,25,17)`) restart before the main Mega Turbine catches. If `SynFuelTank` `(13,25..27,37)` runs dry, top it up with `Synthetic Fuel` to reignite all three `Fuel Burner`s.
- **Mode changes & reloads:** Drain a `Heat Exchanger` or `Flash Exchanger` output buffer before clicking with an empty hand to cycle steam mode. Wrench the **Console or Scrubber front** to cycle `Standby` / `Assisted` / `Manual`. Sneak-wrenching a Console also requires `helium3Store == 0`.
- **Unloaded chunks:** `Flash Exchanger` pauses non-critical salt when its linked console chunk is unloaded (leaving the chunk unloaded); critical salt stays exempt. Both bank tooltips and Display Links report unloaded controllers explicitly.
- **Rotating/rebuilding the showcase:** `Thermal Accumulator` ports are fixed on world axes (`EAST`/`WEST` cold loop in, `NORTH`/`SOUTH` reheated hot out, `UP` charge, `DOWN` cold return). Reroute horizontal accumulator pipes if placing the schematic rotated by 90°/270°.

## PACER 2.1 Phase 1 · Thermal Reservoir & Supercritical Steam

PACER 2.1 decouples **detonation heat** from the **molten salt carrier loop** and introduces **`modernindustry:supercritical_steam`** (`20×` energy density over ordinary `steam`) while leaving ordinary `steam`, Create boilers, and the `Industrial Turbine` untouched.

### Cavity Thermal Reservoir (`PacerConsoleBlockEntity`)

- **Stored heat:** Each `7³–15³` cavity stores thermal charge atomically in the `PACER Console` (`heatStore` / `maxHeatStore`, heat-eq units). A detonation injects `pulseHeat` into `heatStore` instead of requiring one-shot salt volume equal to total pulse energy; the molten salt loop (`cold` / `hot`, `128,000 mB` each) stays conserved and continuously re-heats (`reheatSalt`, up to `max(40, exchangerMaxSaltPerSec × 4 / 20)` mB/t = `40 mB/t` at default `200 mB/s`).
- **Default capacities & bonuses:** `cavityHeatPerStandardCharge = 30,000`, `highYieldPulseMultiplier = 2.5`, `cavityHeatMaxMultiplier = 4.0`. Natural unlined `Rock Salt` cavities now share the **`1.35×`** `naturalDomeBonusMultiplier` (up from `1.25×` in 2.0). Minimum conserved salt loop (`loopMinSalt`) stays `batch(backing, false)` (`5,400 mB` for `7³ NATURAL`/`ROCK_SALT`, `4,600 mB` for `CONCRETE`, `4,000 mB` for unbacked `NONE`).
- **Thermal interlock & readout:** A pulse is blocked if `heatStore + pulseHeat > maxHeatStore` (`heat_full` status). Console Goggles and Create Display Links report `Core <K> K · <pct>% · ~<m>m <s>s` (`300 K` empty to `1,600 K` full; estimated runtime assumes default Mega drain at `64 RPM`). The console comparator emits `15` when ready, else scales `1–14` from `heatStore / maxHeatStore` (falling back to `hot / 128,000` if `heatStore == 0`).
- **Ambient heat loss:** Defaults to **`10%/MC day` (`24,000` ticks)** scaled by backing (`ROCK_SALT`: `0.8×` = `8%/day`, `NATURAL`/`CONCRETE`: `1.0×` = `10%/day`, unbacked `NONE`: `1.5×` = `15%/day`). Decay accumulates in `DecayRemainder` and **pauses completely whenever cavity or dome chunks are unloaded** (`bounds.loaded()` / `dome.loaded()`). Set `cavityHeatAmbientLossPerDay = 0.0` to disable loss.
- **Glowing `HEAT_LEVEL` walls:** `Armored Viewport` and `Borehole Casing` carry blockstate property `heat_level` (`0..4`), emitting real vanilla block light **`0 / 4 / 8 / 12 / 15`** with zero extra BlockEntities. Hysteresis thresholds prevent flicker: step up at `5% / 25% / 50% / 80%`, step down at `3% / 23% / 48% / 78%`. Dismantling, unforming, or deferred `PacerPanelCleanup` resets both `assembled=false` and `heat_level=0`.
- **Fractional remainder preservation:** Sub-100 mB salt reheats carry depth-bonus heat in `HeatRemainder` (`0..99`), and `Heat Exchanger` carries sub-20 `steamEq` fractions in `ScCarry` (`0..19`) so slow or partial cycles never lose yield to integer truncation.

### `supercritical_steam` & Locked `Heat Exchanger` `OutputMode`

- **New virtual gas:** `modernindustry:supercritical_steam` (with `supercritical_steam_bucket` for filters/Spouts/Create `Fluid Tank`s, `density=-600`, `viscosity=40`, `temperature=700`, `lightLevel=8`). Added to `#modernindustry:gas`, **excluded from `#modernindustry:turbine_fuels`**, and distinct from `modernindustry:steam`.
- **Locked single-fluid `OutputMode`:** Right-click a `Heat Exchanger` with an **empty hand** to toggle between `SUPERCRITICAL_STEAM` (**default on newly placed exchangers**) and `STEAM` (legacy `1×` mode). Toggling is **refused while the output buffer holds any fluid** (`steam.amount() > 0`) so Create's single-fluid pipes never mix mid-run. Capabilities invalidate on switch.
- **2.1 Exchange rate:** Default `exchangerMaxSaltPerSec = 200` (`cyclePeriod = 10` ticks) and `exchangerBaseSteamPerHundred = 400` ordinary steam-eq per `100 mB` hot salt before depth bonus (`400–660` steam-eq across `8–96` rings). In `SUPERCRITICAL_STEAM` mode, both water input and gas output are `1/20th` (`20–33 mB` per `100 mB` salt, `1 mB` water → `1 mB` `supercritical_steam`).
- **Display & JEI:** `Heat Exchanger` goggles show the active mode (`SC steam` vs `steam`) and `Display Link` labels the active output fluid. JEI's PACER category now reflects the `40,500` / `101,250` heat-eq Natural pulses and `100` hot salt + `20` water → `100` cold salt + `20` `supercritical_steam`.

### Gas capacity and turbine ratings

- **Primary & dome gas capacity:** Raised from `4,000 mB` to **`16,000 mB`** (`pacer.gasCapacityMb`, range `4,000–64,000`). The `Pressure Relief Valve` bleeds at `90%` (**`14,400 mB`** default) down to `75%` (**`12,000 mB`** default) and bursts if unsealed or dome pressure exceeds the cap. The `Gas Scrubber`'s internal recovered tank remains `4,000 mB`.
- One Mega Turbine ring at 64 RPM delivers 262,144 SU on Supercritical Steam (8 mB every 5 ticks). Pressurized Steam at 4 mB/t or ordinary Steam at 16 mB/t gives 131,072 SU. See the [compound stages](#pacer-21-phase-2--flash-exchanger-thermal-accumulator--compound-mega-turbine) below for exhaust routing.

### `PacerVersion: 3` Migration (2.0 → 2.1)

- Consoles now write **`PacerVersion: 3`** with `HeatStore`, `MaxHeatStore`, `HeatTier`, `HeatRemainder`, and `DecayRemainder` (server-side only).
- Loading a **`PacerVersion: 2`** console preserves `bounds`, `cold`, `hot`, `pressure`, and `HeatBudget`, and sets `HeatStore = 0` (ignoring any stray `HeatStore` tag) so existing hot salt is never double-counted; re-saving emits `PacerVersion: 3`.
- Loading an existing **`Heat Exchanger`** save or schematic without an `OutputMode` NBT key defaults to **`STEAM`** (not `SUPERCRITICAL_STEAM`) so existing 2.0 pipe networks never jam on mismatched fluids.
- **Legacy recovery & migration (`PacerVersion < 2` and `v2 → v3`):** Loading a `1.x` box enters `Standby` recovery (empty-hand take charges, drain cold/hot/gas below before sneak-wrenching; closes once v2 forms). Loading a `PacerVersion: 2` console keeps `bounds`, `cold`, `hot`, `pressure`, and `HeatBudget`, and sets `HeatStore = 0` to prevent double-counting hot salt. Drain `helium3Store` via the scrubber bottom port before sneak-wrenching a 2.1 console.

## PACER 2.1 Phase 2 · Flash Exchanger, Thermal Accumulator & Compound Mega Turbine

Phase 2 expands extraction and storage while keeping ordinary `steam`, Create boilers, and `Industrial Turbine` pipes safe from mid-run fluid changes.

- **New fluids:** `modernindustry:critical_molten_salt` (`BaseFlowingFluid`, `1,500 K`, light `15`, real block + bucket; extracted strictly through a filtered **`Smart Fluid Pipe`** on the `Wellhead Flange`'s virtual tank `3` while `heatTier == 4`, leaving unfiltered `drain(int)` strictly `superheated_molten_salt`) and `modernindustry:pressurized_steam` (`VirtualFluid`, `580 K`, light `4`, `4×` ordinary `steam` density, bucket, in `#modernindustry:high_pressure_steam` and `#modernindustry:turbine_fuels`).
- **Flash Exchanger** — Build up to six tubes within a 3×2×1 envelope. Face their steam ports the same way for a continuous jacket. Each tube adds 32,000 mB per tank and 400 mB/s of salt throughput by default. Feed hot salt from the rear and water from either side. Collect steam above or in front and return cold salt below.
- **Mode selection** — Drain the steam buffer and right-click with an empty hand. Supercritical requires 75 percent heat, Pressurized requires 35 and Steam requires 1. Linked tubes pause if the console is unavailable. Critical salt gives 1.5× yield and bypasses the heat check. Independent tubes can operate outside a plant. When expanding, a drained bank keeps its selected mode. Banks with conflicting selections stay separate. Excess from a smaller bank remains in storage and blocks further fills until it clears.
- **Thermal Accumulator** — Stack up to 3×3×5 cells. Each adds 60,000 heat units and 32,000 mB of carrier capacity. Charge above with superheated (1×) or critical (1.5×) salt. Drain cold salt below or feed more from east or west. North and south outlets reheat carrier only when a consumer draws it, sharing a 200 mB/t budget per block. Idle heat decays at the configured rate (2 percent per Minecraft day by default). A Threshold Switch reads the remaining heat percentage.
- **3-tier compound `Mega Steam Turbine` (`mega_turbine` + `1–3` rings):** accepts `supercritical_steam` (`8 mB / 5t` @ **`262,144 SU`** → exhausts `pressurized_steam`), `pressurized_steam` (`4 mB/t` @ `131,072 SU` → exhausts ordinary `steam`), or ordinary `steam` (`16 mB/t` @ `131,072 SU` → exhausts `spent_steam`). Optional `1–2` extra rear `mega_turbine_shaft` + `5×5×1` casing rings add `+50%` SU per stage (up to **`524,288 SU @ 64 RPM`** on a 3-stage ring).
- **Emergency `vat_cooling` dumps & Ponder:** `critical_salt_dump`, `supercritical_steam_vent`, `pressurized_steam_vent`, plus new Ponder scenes (`flash_exchanger`, `thermal_accumulator`).

## PACER 2.1 Phase 3 · Byproducts, Helium-3 & Catalytic Fusion

Phase 3 closes the byproduct and late-game fuel loop without altering the `Precision Assembler`, ordinary `steam`, Create boilers, or the `Industrial Turbine`, and without adding a `gunpowder` refund or `Seismic Flywheel` (deferred).

- **New fluids & items:** finite liquid `modernindustry:heavy_water` (`canConvertToSource(false)`, block + bucket), virtual gas `modernindustry:helium_3` (`#modernindustry:gas`, bucket), `irradiated_salt`, `irradiated_ash`, `fused_salt_crystal`, `incomplete_catalytic_capsule`, and `catalytic_fusion_capsule` (`stacksTo(8)`, in `#modernindustry:pacer_charges`).
- **Residue Sump Drain (`modernindustry:sump_drain`):** keeps its registry ID with updated display name **Residue Sump Drain**. Exposes an extract-only `4×64` `IItemHandler` on `DOWN` and all horizontal faces (`UP` absent, inserts rejected, extraction locked during `DETONATING`, persisted under `"Residue"` NBT, drops on break, overflow safely voided). Each successful detonation atomically deposits `2× irradiated_salt`, `1× irradiated_ash` (`50%` on Standard, `100%` on High-Yield/Catalytic), and `1× fused_salt_crystal` (`25%` on `NATURAL`/`ROCK_SALT` for High-Yield/Catalytic).
- **Isolated `Helium-3` recovery & `Gas Scrubber` ports:** `UP` stays strictly `VENT_GAS`-only; **`DOWN` is a dedicated `helium_3`-only `PowerPort` (`4,000 mB`)** sharing the scrubber's per-tick recovery budget (`recoverGas` served first, remaining budget pulls `helium_3`). `HIGH_YIELD` detonations deposit `25–50 mB` of `helium_3` into the console (`helium3Store`), which players can also crack from `vent_gas` in the `Centrifuge`.
- **3-tier `ChargeTier` & Shockwave v2:** `STANDARD` (`1.0×` heat, `250 mB` gas, `48`-block shockwave), `HIGH_YIELD` (`2.5×` heat, `500 mB` gas, `25–50 mB` `helium_3`, `96`-block shockwave), and `CATALYTIC` (`3.75×` heat = `1.5× HIGH_YIELD`, `250 mB` gas, `112`-block shockwave). `PacerShockwavePayload` protocol `"2"` adds double-wave flashes, ceiling dust motes, and a delayed deep rumble (skipping audio when volume is `0`), honoring `pacerShake` and `pacerFlashes`. The jade jacket identifies a catalytic capsule in flight. One catalytic pulse adds 37.5 percent of capacity before salt reheating at default settings. Tier 4 starts at 80 percent on heating. The console shows the projected tier through Goggles.
- **Byproduct processing chain (`8` `pacer_enabled`-gated recipes):** wash `irradiated_salt` in a `Centrifuge` → `salt` + `20% fused_salt_crystal` + `heavy_water`; crack `vent_gas` + `water` → `helium_3` + `H2` + `50% irradiated_ash`; electrolyze `heavy_water` → `H2` + `O2`; electrorefine `irradiated_ash` + `caustic_solution` → nuggets + `50% redstone`; press `fused_salt_crystal` + `molten_salt` → `sturdy_sheet` + `50% quartz`; roast raw iron/copper with `helium_3` → `2` ingots; assemble `catalytic_fusion_capsule` via `create:sequenced_assembly`. See the 11th Ponder/manual chapter (`pacer_byproducts`).

> The sections below preserve the original **PACER 2.0.0** build walkthrough and verification record; where numeric rates differ (e.g., `1.25×` natural salt, `4,000 mB` gas cap, `100 mB/s` exchanger, `65,536 SU` Mega), the **PACER 2.1 Phase 1** section above supersedes them.

## Build from the bottom up

1. Use the Salt Dome Probe or pack four Salt into Rock Salt. The probe looks for the nearest Rock Salt block in loaded chunks up to six chunks away, between Y −48 and 56. The reading gives its bearing, horizontal distance and Y level. Check the surrounding deposit before laying out the shaft.
2. Run a straight column of **8–96 Borehole Casings** down from just below the Wellhead Flange. Count the last ring in the ceiling of the cavity. Right-click a casing with a Create wrench to toggle its viewing window, including while assembled.
3. For a first build, dig a **7×7×7** cavity measured outside. Leave a hollow 5×5×5 space. Use Rock Salt throughout, or build a lined box with Cavity Liner and Armored Viewports. Keep the two shell types separate. The largest outside dimensions are 15×15×15.
4. Put the **Sump Drain** in the floor center directly under the shaft. Fit inward-facing Spray Nozzles in the first two side rows below the ceiling. Use at least one for natural salt or two for a lined box. Only the casing, sump and nozzles belong in the underground shell.
5. For solution mining, install a Cavity Dissolver **in place of** the wellhead. Cycle size with an empty hand. Supply rotation, water and a way to extract Salt. Each block costs 250 mB of water and yields four Salt by default. A non-salt obstruction anywhere in the target stops the cut. For a rounded 7-block cavity, fit a nozzle two blocks east of the shaft and one below the ceiling, facing west. Drain the rig before wrench pickup and swap in the Wellhead Flange.

## Connect the surface controls

The diagram shows one orientation. Rotate the whole row together. The ceiling of the underground chamber is 16 rings below the flange in the full-plant tests.

```text
                          NORTH
                    Gas Scrubber          ← shaft on either side
                    PACER Console        ← faces north
cold salt return →  Wellhead Flange      ← Drop Breech on top
                    Blast Valve          ← hot salt outlet below
                          SOUTH

Below the Blast Valve
    Create Fluid Valve on a vertical pipe
    Gearshift driven by a reversible shaft
    hot salt pipe to the back of the exchanger
```

- Face the scrubber into the console. Use its top outlet for recovered Vent Gas. A filtered gas request at the horizontal wellhead ports draws from the same recovered inventory. An unfiltered wellhead drain draws only hot salt. No underground pump chain is needed.
- Enclose the equipment and at least one Primary Heat Exchanger with a floor, walls and roof. Use glass, concrete, approved masonry, casings or liner. A stepped roof works. Keep doors closed. Tagged Create pipes, pumps, shafts and gears may penetrate the shell. The default limit is 2,048 traversed cells. Use Engineer's Goggles to locate a failed check.
- Put a Pressure Relief Valve inside the dome. At 3,600 mB of primary gas it bleeds down to 3,000 mB. The powered scrubber clears the primary circuit first and then draws down dome gas. A damaged dome under relief pressure or a burst above 4,000 mB can break the vent and nearby dome glazing. Keep the turbine hall outside.
- Pipe hot salt into the back of the exchanger, water into a side and cold salt out the bottom. Route steam from the top or front to the turbine hall. Return spent steam through the fan-cooled Reaction Vat and pump condensed water back to the exchanger.
- At minimum depth each bank consumes 100 mB hot salt and 200 mB water per second. At 16 rings, a paid pulse supports **212 mB water → 212 mB steam** per 100 mB salt. The default cap is 330 mB at 96 rings. Every bank returns 100 mB cold salt. Parallel banks share the same pulse heat allowance, and a standalone bank keeps its base rate.

## Read the plant

| Instrument | What to look for |
|---|---|
| Wellhead or Console | Attach a Create Display Link or wear Engineer's Goggles to see the dome seal, pressure, ring count and steam multiplier. A leak disables the wellhead ports. Follow the coordinates and the red dust marker to the missing block. |
| Pressure Relief Valve | The brass cap lifts during a vent. The valve hisses and releases a purple plume for about a second. Check the valve's pressure reading to see what the scrubber still has to clear. |
| Borehole window | Watch the charge accelerate toward the chamber through a windowed casing. A deep shaft can carry the charge beyond the normal viewing distance of the breech. |
| Cavity Dissolver | The shaft drives the drill. Check the Goggles for progress if it spins without cutting. A full Salt slot, a dry tank or an obstruction stops excavation. |
| Reaction Vat | A Display Link on any member reads output across the whole pool over the past second. White mist marks steam returning to water. Larger pools and colder airflow produce more mist. A blocked pool settles to idle and zero output even with its fans running. |

## Start and operate

For the minimum natural salt chamber, start with 6,000 mB cold salt for a 5,000 mB pulse. The tested plant carries 12,000 mB of water. Load standard charges through the top of the Drop Breech. Use a Hand Crank to turn the first feed pumps and valve until the Industrial Turbine takes over. The plant still needs fresh charges and space for Vent Gas.

**Assisted** starts a pulse when ready. A Create Fluid Valve under the Blast Valve is optional in Assisted and required in Manual. Use the close signal from the scrubber to reverse the valve through a Redstone Link and Gearshift.

**Manual** takes two rising edges. Pulse below the scrubber to spray, then wait for the release prompt before pulsing the Drop Breech. An early release is destructive. Extra edges during descent, detonation or valve hold are ignored.

## Recover a 1.0.2 plant

An old console enters Standby with an invalid structure. Take its remaining charges with an empty hand. Use empty buckets for whole buckets of stored fluid or pump from underneath for partial amounts. Drain all three reservoirs before sneak-wrenching the console. This recovery route closes once the new plant forms. Rebuild around a surface flange before reusing the machinery.

## Test fixtures

- [Three-part validation and recovery](../src/main/java/com/zet/modernindustry/gametest/PacerV2GameTests.java) covers the rounded and box cavities, broken shaft, roof leak, relief, mining and legacy inventory.
- [Surface layout](../src/main/java/com/zet/modernindustry/gametest/PacerPlantGameTests.java) includes the arched enclosure, lined cavity, exchanger and turbines. The hot outlet has a vertical Create Fluid Valve in the drive variant.
- [Self-powered variant](../src/main/java/com/zet/modernindustry/gametest/PacerSelfPoweredGameTests.java) uses natural Rock Salt, a hand crank, four Industrial Turbines and one Mega Steam Turbine. The test only finishes once ten pulses have settled, the valve has reopened and the powered scrubber has collected 2,500 mB.

## T8 and T9 verification · 28 December 2026

The [test log](diagnostics/pacer-v2-t89.txt) records both headless runs. Minecraft 1.21.1 passed all 153 required tests on Create 6.0.4-73 with NeoForge 21.1.172 and on the packaged JAR with Create 6.0.10, Ponder 1.0.82 and NeoForge 21.1.219. The isolated 6.0.10 launcher logged the same missing JetBrains annotation warning as the 1.0.2 harness. No GameTest failed.

| Mode | Crank removed at tick | Ten cycles settled at tick | Consecutive ticks at rated power |
|---|---:|---:|---:|
| Manual | 325 | 10,617 | 6,618 |
| Assisted | 326 | 10,624 | 6,625 |

Both versions returned the same measurements. Each plant held **75,776 SU gross across the two shaft speeds**, with a 65,536 SU Mega Steam Turbine and four 2,560 SU Industrial Turbines. The rigs drove their own pumps, fans, scrubber and valve plus two drills. Both drills broke their test blocks. The tests checked the 12,000 mB water and 6,000 mB salt totals every tick after commissioning and verified 2,500 mB of recovered gas at completion. The lined plant separately held full load for all 301 samples of its four-pulse run.

The 96-ring plant completed a 100-block drop across a console reload. Its exchanger waited at 329 mB of water, then produced 330 mB of steam once the final 1 mB arrived. The Dissolver resumed after a save with a full Salt slot and finished a 57-block cavity for 14,250 mB of water and 228 Salt. The pool tests cover a 64-block reservoir, a 65th vat staying separate, a blocked output and a recipe switch.

### Shader-free client check

The packaged mod ran in a separate Minecraft 1.21.1 world with Create 6.0.10. The observation camera was 81 blocks from the breech. The charge remained visible through the casing window during descent. After the pulse, the render bounds shrank back to the breech. A simulated gas load opened the real relief valve, transferring 600 mB to the dome. A Create motor drove the separate Dissolver demonstration, and three powered fans cooled the nine-vat reservoir. The motorless energy measurements above come from the two hand-started GameTests.

[Drill](diagnostics/pacer-v2/dissolver.png) · [Condenser](diagnostics/pacer-v2/condenser.png) · [Dome leak](diagnostics/pacer-v2/leak.png) · [Valve](diagnostics/pacer-v2/relief.png) · [Charge in descent](diagnostics/pacer-v2/drop.png)

The [release gallery](curseforge/PUBLISH_CHECKLIST.md#gallery) shows the arched dome, the descending charge, the mining rig, the cavity, the condenser and the turbine hall.
