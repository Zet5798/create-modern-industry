# Balance: Recipes, Stress, Yields & Power (v0.2.0 Direction)

Machine review from 2026-12-26 on Minecraft 1.21.1, NeoForge 21.1.172 and Create 6.0.4-73. PACER rates updated for **2.1 Phase 1** (with 2.0.0 historical baseline preserved below). See the [original workshop review](INDUSTRY_REVIEW.md) and [release measurements](diagnostics/pacer-v2-release.txt).

Timing reference: machines accumulate `|speed| / 16 × globalSpeedMultiplier × machineSpeedMultiplier` work units per tick (clamped 512). At **16 RPM**, `processing_time = 100` = `5 s`.

## Overhead Machine Defaults

| Machine | Stress Impact (SU/RPM) | @ 16 RPM | @ 32 RPM | Workspace |
|---|---:|---:|---:|---|
| Hydraulic Press | `12` | `192 SU` | `384 SU` | `Belt` / `Depot` / `Basin` (2 blocks below) |
| Electrolyzer | `32` | `512 SU` | `1024 SU` | `Basin` (2 blocks below) |
| Electrorefining Cell | `24` | `384 SU` | `768 SU` | `Basin` (2 blocks below) |
| Centrifuge | `16` | `256 SU` | `512 SU` | `Basin` (2 blocks below) |
| Precision Assembler | `24` | `384 SU` | `768 SU` | `Basin` (2 blocks below) |

## Power system defaults

| Generator / Heater | Fuel | Speed / Heat | Output | Drain | Notes |
|---|---|---|---|---|---|
| **Fuel Burner** (`BoilerHeater`) | `synthetic_fuel` (`#engine_fuels` liquid) | `KINDLED` (`1`) / `SEETHING` (`2` w/ `O₂`) | Heats a Create Basin or `Fluid Tank` boiler | `1 mB / 8 ticks` (+ `O₂` `1 mB / 4 ticks`) | Registers in `BoilerHeater.REGISTRY`; gas buffer = `PASSIVE` (`0`) |
| **Industrial Turbine** | `steam` (`#turbine_fuels`) or a heated, supplied Create boiler with spare capacity | `32 RPM` (`64 RPM` with at least two allocated heat levels) | `2048 SU` pipe-fed (`+25%` low exhaust pressure = `2560 SU`), mounted maximum `5,120 SU` with bonus at default base | `1 mB / 4 ticks` pipe-fed | Exhaust below 750 mB grants the bonus, including at startup. The configured 16,384 SU ceiling exceeds the default formula’s maximum. |
| **Fuel Engine** | `synthetic_fuel` (or liquid in `#engine_fuels`) | `32 RPM` | `1024 SU` | `1 mB / 4 ticks` (`5 mB/s`) | `4,096,000 SU·ticks` (`200 s`) per `1000 mB` |
| **Fuel Engine** | `hydrogen` (or gas in `#engine_fuels`) | `16 RPM` | `256 SU` | `7 mB / tick` (`140 mB/s`) | 142 full ticks per bucket with 6 mB left |

**Cooling Vat (`Reaction Vat`) multipliers** (Create `Encased Fan` stream): `AIR = 1×` condense, `CHILLED` (`Snow`/`Ice`) = `2×` condense, `FROST` (`Packed`/`Blue Ice`) = `3×` condense. Runs all `modernindustry:vat_cooling` recipes (`Volatile Electrolyte → Synthetic Fuel` and `Steam → Water` and `Spent Steam → Water`).

### Radial Fuel Engine

At the default 32 RPM, liquid power equals 1,024 SU times the number of chambers, plus 512 SU per opposed pair and 512 SU per forced intake. The hub counts as one chamber. Four cylinders and four inward fans reach 8,192 SU before fan costs. Five chambers consume 25 mB/s. The [build guide](WORKSHOP.md) lists intermediate layouts. All gas fuels bypass these bonuses.

The `fuel_engine` settings `opposedPairBonus` and `forcedIntakeBonus` each range from 0 to 1 as a fraction of base liquid SU. Both default to 0.5. `forcedIntakeRpm` defaults to 32 and ranges from 1 to 256. Total output is capped at 65,536 SU. The integer burn counter tracks chamber-ticks across layout changes and saves. A partial charge that cannot fund the next tick stays in the tank.

### Hydrogen and steam accounting

At 16 RPM the default Electrolyzer costs 512 SU. These capacity × time estimates exclude transport and other machines. A single 256 SU engine cannot carry a 512 SU load at 16 RPM.

| Input | Processing cost | Hydrogen | Full doses at 7 mB/tick | Engine return | Remaining gas |
|---|---:|---:|---:|---:|---:|
| Water | 512 × 100 = 51,200 SU·ticks | 1,000 mB | 142 | 36,352 SU·ticks | 6 mB |
| Water and salt | 512 × 160 = 81,920 SU·ticks | 500 mB | 71 | 18,176 SU·ticks | 3 mB |

The engine keeps partial doses for the next refill. Even rounding the water yield up to 143 ticks gives 36,608 SU·ticks, below 51,200. The independent burner uses 2 mB/tick for passive gas heat. These comparisons assume default recipes, speed, stress and engine output.

A mounted turbine needs a Create boiler activated by an engine or whistle. Each level requires four tank blocks, 10 mB/tick water and a heat level. The smallest limit governs. Deduct one level per Create steam engine, then share whole spare levels between outward-facing turbines, up to four levels each. Pipe-fed steam can power an unallocated turbine. Below 750 mB exhaust the 25% bonus applies even on startup.

The [tested Basin loop](FACTORY_TEST.md) starts with 1,000 mB of Water. A single 500 mB charge is enough to recirculate, but leaves the turbine waiting for the next mix. At the tested speeds the turbine supplies 2,560 SU, and its mixer, three pumps and cooling fan together use 1,088 SU. That leaves a theoretical 1,472 SU before other loads if all auxiliaries share its drive. The test powers the drives separately and requires external fuel.

Spent Steam cannot power a turbine. Pump it to a fan-cooled vat to recover water 1:1. Both live and spent steam retain a condensation path with synthetic fuel cooling disabled.

## Key P1 Processing Highlights

- **Hydraulic Press:** `iron/copper ingot + 100 mB water → 1 sheet`, `iron/copper ingot + 100 mB oxygen → 2× create:iron/copper_sheet`, `raw iron/copper/gold/zinc + 150 mB oxygen → 1 ingot + 50% bonus ingot`, `powdered_obsidian + water → sturdy_sheet`, plus `gear_blank` (two iron/copper sheets + `250 mB` water).
- **Electrorefining Hoist:** Iron, Copper, Gold, and Zinc crushed ores (`water` = `1×` ingot + trace byproducts; `caustic_solution` = `1` guaranteed ingot + `50%` bonus ingot + byproducts; iron/copper bonus chances configurable via `electrorefining.ironBonusChance` / `electrorefining.copperBonusChance`).
- **Centrifuge:** `gravel + water → flint + 35% iron_nugget + 15% clay_ball`, `soul_sand + water → quartz + 25% gold_nugget`, `mud → clay_ball + 50% sand`, `magma_cream → slime_ball + blaze_powder`, `rotten_flesh + caustic → leather`, plus copper sulfate & caustic recovery.
- **Precision Assembler:** `golden_sheet + cogwheel + large_cogwheel + 250 mB H₂ → 1× precision_mechanism` (zero RNG scrap!), `polished_rose_quartz + iron_sheet + 200 mB H₂ → 2× electron_tube`, plus `industrial_component`.
- **Create Mixing:** `#minecraft:wool + 100 mB chlorine → white_wool`, `sugar_cane + 150 mB caustic → 2× paper`, `250 mB caustic + 250 mB H₂ + #minecraft:coals (heated) → 500 mB volatile_electrolyte`.

## Data-Driven Extensibility

See [MODPACK_API.md](MODPACK_API.md) for the intended recipe format and the [review](INDUSTRY_REVIEW.md#recipe-and-automation-contracts) for current limits on vats and belt processing.

## PACER 2.1 Phase 1 (Thermal Reservoir & Supercritical Steam)

Ordinary `steam` recipes, Create boilers, and `Industrial Turbine` (`2,048 SU` nominal / `2,560 SU` low exhaust @ `1 mB / 4t`) are **untouched** in 2.1.

### Energy Density & Factory Load Benchmark

| Fluid | Mega Turbine Drain | Rated Output | Specific Energy | Ratio vs `steam` |
|---|---:|---:|---:|---:|
| Ordinary `steam` | `16 mB/t` (`320 mB/s`) | `131,072 SU` @ `64 RPM` | `8,192 SU·t/mB` | `1×` |
| `supercritical_steam` | `8 mB / 5t` (`1.6 mB/t`, `32 mB/s`) | `262,144 SU` @ `64 RPM` | **`163,840 SU·t/mB`** | **`20×`** |

- **Benchmark factory load (`10` Hydraulic Presses @ `256 RPM` + `2,560 SU` aux):**
  - Presses: `10 × 12 SU/RPM × 256 RPM = 30,720 SU`
  - Auxiliaries: `2,560 SU`
  - Total: **`33,280 SU`**
  - Over 1 Minecraft day (`24,000` ticks): `33,280 × 24,000 = 798,720,000 SU·t`
  - Required `supercritical_steam`: `798,720,000 / 163,840 = ` **`4,875 mB/day`** (fits inside a single Create `Fluid Tank` block)

### Single-Charge Yield (`7³` Natural Rock Salt, `d = 16`)

- **Pulse heat formula:** `round(30,000 × sizeScale × backing.multiplier() × (highYield ? 2.5 : 1.0))` where `sizeScale = 1 + (volume - 125) / (2,197 - 125)` (`1.0` at `7³`, `2.0` at `15³`).
- **Backing thermal multipliers:** `NONE = 1.0×`, `CONCRETE = 1.15×`, `ROCK_SALT = 1.35×`, `NATURAL = 1.35×`.
- **Conserved salt loop (`loopMinSalt`):** `batch(backing, false)` (`4,000 mB` `NONE`, `4,600 mB` `CONCRETE`, `5,400 mB` `NATURAL`/`ROCK_SALT`).
- **`7³` Natural Standard charge (`d = 16`):**
  - `pulseHeat = round(30,000 × 1.0 × 1.35 × 1.0) = ` **`40,500` heat-eq** (`maxHeatStore = 4 × 101,250 = 405,000` heat-eq).
  - Depth efficiency at `d = 16` (`min = 8`, `max = 96`, `cap = 1.65`): `1 + (8/88) × 0.65 ≈ 1.0591×` → depth bonus `round(400 × 0.0591) = 24` steam-eq per `100` salt-eq → **`424` steam-eq per `100` salt-eq**.
  - Ideal zero-loss output: `40,500 × 4.24 = 171,720` steam-eq → **`8,586 mB` `supercritical_steam`** (`8,586 × 163,840 = 1,406,730,240 SU·t` = **`1.76 MC days`** at `4,875 mB/day`).
  - With live `10%/day` ambient loss during burn-down, the GameTest (`800 mB/s` salt drain) measured **`8,564 mB` `supercritical_steam`** (`1,403,125,760 SU·t` vs `798,720,000 SU·t` required = **`1.76 MC days`**; `waterIn = 10,564 mB` including the `2,000 mB` exchanger standing buffer). That puts the fast-drain yield at **`8,564–8,586 mB`** (zero-loss ideal = `8,586 mB`); continuous default `200 mB/s` drain takes longer (`~4,050` ticks), losing slightly more heat (~`1.75 MC days` before bank storage).
- **Heat Exchanger throughput (`200 mB/s` salt default, `cyclePeriod = 10` ticks = `2` cycles/s):**
  - Baseline (`d = 8`, `eff = 1.0`): `400 mB` `steam` / `20 mB` `supercritical_steam` per `100 mB` salt (`800 mB/s` / `40 mB/s`).
  - `d = 16` (`eff ≈ 1.059×`): `424 mB` `steam` / `21.2 mB` `supercritical_steam` per `100 mB` salt (`848 mB/s` / `42.4 mB/s`; `scCarry` emits `21, 21, 21, 21, 22 = 106 mB` over `5` cycles).
  - `d = 96` (`eff = 1.65×`): `660 mB` `steam` / `33 mB` `supercritical_steam` per `100 mB` salt (`1,320 mB/s` / `66 mB/s`).
  - Water consumption equals output volume (`1 mB` water → `1 mB` `supercritical_steam` in SC mode, or `1 mB` water → `1 mB` `steam` in legacy mode).

### Ambient Cavern Heat Loss (`24,000` loaded ticks/day)

| Backing | Factor | Default Loss / MC Day | Notes |
|---|---:|---:|---|
| `ROCK_SALT` (lined + ≥60% salt) | `0.8×` | `8% / day` | Best long-term bank retention |
| `NATURAL` (unlined salt shell) | `1.0×` | `10% / day` | Matches `CONCRETE` |
| `CONCRETE` (lined + ≥60% concrete) | `1.0×` | `10% / day` | Standard insulation |
| `NONE` (unbacked liner) | `1.5×` | `15% / day` | Highest bleed |

Decay **pauses completely when cavity or dome chunks are unloaded**. Fractional loss accumulates in `DecayRemainder`.

### Gas Buffer & Mega Turbine (`5×5×1`)

- **Primary & dome gas cap:** `16,000 mB` (`64` standard pulses @ `250 mB` or `32` high-yield @ `500 mB`). Relief valve opens at `90%` (`14,400 mB`) and bleeds down to `75%` (`12,000 mB`). Scrubber recovered tank stays `4,000 mB` (`10 mB/t` @ `32 RPM`, `8 SU/RPM`).
- A single **Mega Steam Turbine** on ordinary or pressurized steam delivers `131,072 SU` @ `64 RPM` under low exhaust (`< 24,000 mB` of `32,000 mB` capacity). It drops to `80%` (`104,857.6 SU`) at `>= 75%` exhaust and halts when full.

## PACER 2.1 Phase 2 (Flash Exchanger, Thermal Accumulator & Compound Mega)

| System | Input / Threshold | Throughput / Capacity | Output / Yield |
|---|---|---:|---|
| `Flash Exchanger` (`1–6` blk, `3×2×1`) | `superheated` (`75%/35%/1%` heat) or `critical` (`1.5×`, no threshold) | `400 mB/s` salt and `32,000 mB` per tank per block | `SUPERCRITICAL_STEAM` (`÷20`), `PRESSURIZED_STEAM` (`÷4`), or `STEAM` (`÷1`) |
| `Thermal Accumulator` (`1–45` blk, `3×3×5`) | `superheated` (`1×`) / `critical` (`1.5×`) on `UP` | `60,000` heat-eq & `32,000 mB` salt / blk, `2%/MC day` loss | `superheated_molten_salt` on demand at up to `200 mB/t` per block shared across `N`/`S`, `cold molten_salt` on `DOWN`, `ThresholdSwitch` `0–100%` |
| `Mega Turbine` (Tier 2 SC, `1–3` rings) | `supercritical_steam` `8 mB / 5t` (`1.6 mB/t`) | `1` ring: `262,144 SU` · `2`: `393,216 SU` · `3`: **`524,288 SU`** @ `64 RPM` | Exhausts `pressurized_steam` |
| `Mega Turbine` (Tier 2 HP, `1` ring) | `pressurized_steam` `4 mB/t` | `131,072 SU` @ `64 RPM` (scales w/ stages) | Exhausts ordinary `steam` |

## PACER 2.1 Phase 3 (Byproducts, Helium-3 & Catalytic Fusion)

### Charge Tier Comparison (`7³` Natural Rock Salt, `cavityHeatPerStandardCharge = 30,000`)

| Charge Tier | Heat Multiplier | `7³` Natural Pulse Heat | Vent Gas | Direct `Helium-3` | Shockwave Radius / Intensity | Residue Sump Drops |
|---|---:|---:|---:|---:|---|---|
| `STANDARD` | `1.0×` | `40,500` | `250 mB` | `0 mB` | `48` / `1.0×` | `2× irradiated_salt`, `50%` `irradiated_ash` |
| `HIGH_YIELD` | `2.5×` | `101,250` | `500 mB` | `25–50 mB` | `96` / `1.35×` | `2× irradiated_salt`, `1× irradiated_ash`, `25%` `fused_salt_crystal` (salt dome) |
| `CATALYTIC` | `3.75×` (`1.5× HY`) | `151,875` | `250 mB` | `0 mB` | `112` / `1.6×` | `2× irradiated_salt`, `1× irradiated_ash`, `25%` `fused_salt_crystal` (salt dome) |

### Phase 3 Processing Recipes (`pacer_enabled`-gated)

| Recipe | Machine | Inputs | Outputs | Time (@ 16 RPM) |
|---|---|---|---|---:|
| `vent_gas_cracking` | Centrifuge | `500 mB vent_gas` + `250 mB water` | `75 mB helium_3` + `250 mB hydrogen` + `50% irradiated_ash` | `120` (`6 s`) |
| `irradiated_salt_washing` | Centrifuge | `1 irradiated_salt` + `500 mB water` | `1 salt` + `20% fused_salt_crystal` + `250 mB heavy_water` | `100` (`5 s`) |
| `heavy_water_electrolysis` | Electrolyzer | `1,000 mB heavy_water` | `1,000 mB hydrogen` + `500 mB oxygen` | `100` (`5 s`) |
| `irradiated_ash_washing` | Electrorefining | `1 irradiated_ash` + `250 mB caustic_solution` | `2 iron_nugget` + `2 copper_nugget` + `50% gold_nugget` + `50% redstone` | `120` (`6 s`) |
| `fused_crystal_sheet` | Hydraulic Press | `1 fused_salt_crystal` + `250 mB molten_salt` | `1 create:sturdy_sheet` + `50% quartz` | `100` (`5 s`) |
| `helium_roast_iron` / `copper` | Hydraulic Press | `1` raw iron/copper + `150 mB helium_3` | `2` iron/copper ingots | `60` (`3 s`) |
| `catalytic_fusion_capsule` | Sequenced Assembly | `1 HY capsule` + `1 fused_salt_crystal` + `250 mB helium_3` + `1 sturdy_sheet` + press | `1 catalytic_fusion_capsule` | `1` loop |

Locked scope: `Precision Assembler`, ordinary `steam`, Create boilers, and `Industrial Turbine` remain unchanged; **no `gunpowder` refund** and **no `Seismic Flywheel`** in 2.1.

## PACER (2.0.0 baseline)

A 7³ lined chamber converts 4,000 mB per standard charge. For a lined chamber, covering at least three fifths of eligible faces with concrete gives 1.15× and Rock Salt gives 1.35×. A natural salt shell uses 1.25× instead, or 5,000 mB at minimum size. A capsule multiplies the batch by 2.5. The size multiplier interpolates from 1 to 2 using the interior bounding volume, from 125 to 2,197 blocks. Round the final product once.

At 20 ticks/s a bank moves 100 mB/s of salt. It boils 200 mB/s of water at baseline, 212 mB/s at 16 rings and up to 330 mB/s at 96 rings with pulse heat. Every extra mB of steam costs one mB of water. Parallel banks share the allowance. The Mega takes up to 160 mB/s and four smaller machines another 20 mB/s.

At full supply and low exhaust the Mega produces 65,536 SU at 64 RPM. At 75% exhaust it loses its 25% bonus, falling to 80% of the cap. A full outlet halts production. Four pipe-fed Industrial Turbines add up to 10,240 SU at 32 RPM. The combined 75,776 SU is gross capacity across the five sources. Pumps, fans, the gas scrubber and speed conversion still need a working drive. Thirty-two smaller turbines with a clear exhaust can outperform a Mega on the same steam supply if the player builds the larger distribution system.

The scrubber consumes 8 SU per RPM and recovers up to 10 mB/t at 32 RPM by default. The console holds 4,000 mB gas. Each standard shot adds 250 mB, each high-yield shot 500. The standard two-pass assembly costs one Sturdy Sheet, two TNT, two Salt and 1,000 mB Hydrogen. A capsule also requires one Industry Core, one Iron Sheet (`#c:plates/iron`) and 500 mB of recovered gas.

### Linked outlet

The [hand-started plant](PACER_SELF_POWERED.md#power-budget-per-plant) uses three 32 RPM Industrial Turbines to run its own equipment. Their drive networks draw 256, 512 and 640 SU, including two fans blowing over Packed Ice and a reserve water pump. This leaves 74,368 SU across all five shafts before factory loads. Two Mechanical Drills used another 384 SU in the test. The 256 SU Hand Crank can start the valve and two pumps but has no spare capacity.

In the [externally driven 1.0.2 plant test](PACER_1.0.2_TEST.md), the Mega Steam Turbine and four Industrial Turbines supplied 75,776 gross SU per plant. The pumps, fans, scrubber and linked valve registered 2,560 SU together at the final sample. Budgeting that amount leaves 73,216 SU for other loads. This is a planning estimate. Creative Motors powered the auxiliaries separately during the test.

The [earlier integration test](CREATE_INTEGRATION_TEST.md) recorded 2,304 SU on its older layout. The current build uses a dedicated pump for the Mega steam branch.
