# Create: Modern Industry v1.0.0

**Minecraft `1.21.1` · NeoForge `21.1.172+` · Create `6.0.4–6.0.10+` · Java `21` · Optional: `JEI`**

First full public release of **Create: Modern Industry** — a kinetic-first Create addon delivering overhead chemical processing, Rankine steam power, radial fuel engines, and Project PACER pulsed thermal power with zero FE power networks, zero new metallic ores, and zero oil content.

## Requirements

- **Minecraft:** `1.21.1`
- **NeoForge:** `21.1.172+`
- **Create:** `6.0.4–6.0.10+` (Ponder and Flywheel included)
- **JEI:** optional (full category & chance-output support included)

## Highlights

- **5 overhead Create processing actors** (2 blocks above `Basin`, `Depot`, or `Belt`): `Hydraulic Press`, `Electrolyzer`, `Electrorefining Cell`, `Centrifuge`, and `Precision Assembler`.
- **Rankine steam loop & radial fuel engines:** `Fuel Burner` (`BoilerHeater`), `Reaction Vat` open cooling/condensing pool, `Industrial Turbine` (`+25%` SU low-backpressure bonus), `Fuel Engine` + `Engine Cylinder` (up to `8,192 SU` at `32 RPM`), and portable `4,000 mB` `Fuel Canister`.
- **Project PACER:** hollow `7³–15³` pulse chambers, `Rock Salt Domes` in new Overworld terrain, `Heat Exchanger`, `Gas Scrubber`, native Create automation (`Chute`, `Arm`, `Funnel`, `Deployer`, `Redstone Link`, `Gearshift`, `Fluid Valve`, `Threshold Switch`, `Display Link`), **`pacer_manual` Ponder lesson**, lectern-ready **`PACER Operator's Manual`**, and the **`5×5×1` Mega Steam Turbine** (`65,536 SU` at `64 RPM`, 12-blade rotor, octagonal shroud, kinetic `Mega Turbine Shaft`, **Mechanical Crafter-only** recipes).
- **Pure vanilla & Create materials:** no decorative building-block bloat and no duplicate refined metal items. All 16 vanilla `minecraft:*_concrete` blocks work for `cavity_liner` crafting and PACER chamber backing (`#modernindustry:pacer_concrete_backing`).
- **Balanced refining:** `oxygen_roast_iron`/`oxygen_roast_copper` and all four caustic electrorefining recipes yield `1` guaranteed ingot + a chance-based bonus ingot (default `50%`; iron/copper configurable via `electrorefining.ironBonusChance` / `electrorefining.copperBonusChance`). Identical rolled Belt/Depot outputs merge into a single stack.
- **12 fluids (all with buckets):** 6 placeable liquids + 6 virtual gases for `Smart Fluid Pipe` filters and Spouts.
- **14 Ponder lessons**, **19 advancements**, full JEI integration, and a clean release JAR (`gametest` classes and test structure NBTs excluded).

## Upgrade Notes (from local `0.1.0` dev builds)

- Decorative building blocks (`ModBuildingBlocks`), `refined_*_ingot`, and `refined_*_plate` items (and their tags) have been removed. Older dev worlds containing those IDs will drop them on load.
- `Mega Steam Turbine`, `Mega Turbine Casing`, and `Mega Turbine Shaft` are crafted exclusively in Create Mechanical Crafters (`5×5`, `3×3`, `3×5`).
- Turbine exhaust uses `modernindustry:spent_steam` — filter exhaust pipes with the **Spent Steam Bucket**.
- Do not chain two `Mechanical Pump`s in series on a single steam line; give the Mega Steam Turbine its own branch off the Heat Exchanger's second steam port.

## Verification

- `./gradlew runData --offline` — PASS (`228` generated files)
- `./gradlew build --offline` — PASS (`build/libs/modernindustry-1.0.0.jar`, `911K`, SHA-256: `548914dd8119766769f669598c93aced2fa38ddccc3a86b4f522356e8cc6f413`)
- `./gradlew runGameTestServer --offline` — **123/123 required GameTests passed** (including `PACER steady state full load 301/301`, `0 mB` fluid loss, `75,776` gross SU, `4` real reversals)
- `timeout 90s ./gradlew runServer --offline` — **`Done (0.488s)!`** (`2852` recipes, `2516` advancements, zero errors or client-class leaks)
- Create `6.0.10` compatibility check — `Imports: 91 Missing in Create 6.0.10: []`
- Release JAR audit — `logo.png` included, `0` `gametest` classes, `0` test structure NBTs
