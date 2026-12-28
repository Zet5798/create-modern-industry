# Balance: Recipes, Stress, Yields & Power (v0.2.0 Direction)

Reviewed 2026-12-26 on build `0.1.0` with Minecraft 1.21.1, NeoForge 21.1.172 and Create 6.0.4-73. The [original review](INDUSTRY_REVIEW.md#five-reproducible-failures) documents the previous behavior.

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

## PACER

A bare 7³ chamber converts 4,000 mB per standard charge. Multiply by 1.15 for concrete or 1.35 for Rock Salt and by 2.5 for a capsule. The size multiplier interpolates from 1 to 2 with hollow volume, from 125 to 2,197 blocks. Round the final product once. A salt-backed minimum shell needs 13,500 mB for a capsule. The maximum default batch is 27,000 mB. The two 64,000 mB reservoirs are independent. High custom values that exceed storage block automatic firing.

At 20 ticks/s one exchanger moves 100 mB/s of salt and 200 mB/s of water. Its four isolated buffers each hold 8,000 mB. Additional modules have their own ports and tanks. The Mega takes up to 160 mB/s, four smaller machines another 20 mB/s. A nominal 8,000 mB of steam equivalent lasts 44.4 seconds at that demand. Actual cadence depends on buffered heat, return flow and priming. The 200-tick default minimum interval does not force unneeded pulses.

At full supply and low exhaust the Mega produces 65,536 SU at 64 RPM. At 75% exhaust it loses its 25% bonus, falling to 80% of the cap. A full outlet halts production. Four pipe-fed Industrial Turbines add up to 10,240 SU at 32 RPM. The combined 75,776 SU is gross capacity across the five sources. Pumps, fans, the gas scrubber and speed conversion still need a working drive. Thirty-two smaller turbines with a clear exhaust can outperform a Mega on the same steam supply if the player builds the larger distribution system.

The scrubber consumes 8 SU per RPM and recovers up to 10 mB/t at 32 RPM by default. The console holds 4,000 mB gas. Each standard shot adds 250 mB, each high-yield shot 500. The standard two-pass assembly costs one Sturdy Sheet, two TNT, two Salt and 1,000 mB Hydrogen. A capsule also requires one Industry Core, one Iron Sheet (`#c:plates/iron`) and 500 mB of recovered gas.

### Linked outlet

The [hand-started plant](PACER_SELF_POWERED.md#power-budget-per-plant) uses three 32 RPM Industrial Turbines to run its own equipment. Their drive networks draw 256, 512 and 640 SU, including two fans blowing over Packed Ice and a reserve water pump. This leaves 74,368 SU across all five shafts before factory loads. Two Mechanical Drills used another 384 SU in the test. The 256 SU Hand Crank can start the valve and two pumps but has no spare capacity.

In the [externally driven 1.0.2 plant test](PACER_1.0.2_TEST.md), the Mega Steam Turbine and four Industrial Turbines supplied 75,776 gross SU per plant. The pumps, fans, scrubber and linked valve registered 2,560 SU together at the final sample. Budgeting that amount leaves 73,216 SU for other loads. This is a planning estimate. Creative Motors powered the auxiliaries separately during the test.

The [earlier integration test](CREATE_INTEGRATION_TEST.md) recorded 2,304 SU on its older layout. The current build uses a dedicated pump for the Mega steam branch.
