# Create: Modern Industry 2.1.0

Minecraft 1.21.1 · NeoForge 21.1.172+ · Create 6.0.4–6.0.10+ · JEI optional

![Cold-start PACER installation](docs/curseforge/media/01-pacer-surface.png)

**PACER 2.1** introduces a decoupled thermal reservoir with glowing cavity walls, **Flash Exchanger** & **Thermal Accumulator** multiblock banks, the high-pressure steam ladder (`Pressurized Steam` / `Supercritical Steam`), **Phase 3 byproducts** (`Heavy Water`, `Helium-3`, `Irradiated Salt`/`Ash`, `Fused Salt Crystal`, **Catalytic Fusion Capsules**), Shockwave v2, 3 new Ponder lessons (**21 total**), and critical bank/interlock/diagnostic fixes.

## Before upgrading

**Back up your world.**
- Existing `2.0` PACER plants migrate automatically to `PacerVersion: 3` (preserving `bounds`, `cold`, `hot`, `pressure`, and `HeatBudget`; `HeatStore` starts at `0` to avoid double-counting).
- Existing `1.x` freestanding chambers still enter `Standby` — see the [recovery guide](docs/PACER_V2.md#recover-a-102-plant).
- Install a single copy of `modernindustry-2.1.0.jar` on both client and server. Use NeoForge `21.1.219+` for Create `6.0.10`.
- Craft a fresh **PACER Operator's Manual** (`Book` + `Redstone` + `Salt`) for the updated pages.

## Highlights

- **Thermal Reservoir & Glowing Walls:** detonation heat (`heatStore` / `maxHeatStore`) is decoupled from the molten salt carrier loop, with glowing `heat_level` (`0–4`) on `Armored Viewport` and `Borehole Casing` and chunk-load-aware ambient loss.
- **Multiblock Thermal Banks:** `Flash Exchanger` (`PRESSURIZED_STEAM` / `SUPERCRITICAL_STEAM`, up to `6` tubes, `Critical Molten Salt` support via `Wellhead Flange` tank `3`) and `Thermal Accumulator` (thermal battery with `Threshold Switch` comparator).
- **Byproducts & Catalytic Fusion:** **Residue Sump Drain** (`4×64` extract-only residue buffer), `Gas Scrubber` `DOWN`-only `Helium-3` port (`4,000 mB`), **`Catalytic Fusion Capsule`** (`3.75×` `STANDARD` heat, `250 mB` vent gas), **Shockwave v2**, and **8 new recipes** (`vent_gas_cracking`, `irradiated_salt_washing`, `heavy_water_electrolysis`, `irradiated_ash_washing`, `fused_crystal_sheet`, `helium_roast_iron`/`copper`, `catalytic_fusion_capsule`).
- **17 Fluids (all with buckets):** 8 placeable liquids + 9 virtual gases (`+critical_molten_salt`, `heavy_water`, `pressurized_steam`, `supercritical_steam`, `helium_3`).
- **Power Scaling:** `16,000 mB` primary/dome gas cap; `5×5×1` `Mega Steam Turbine` rated at **`131,072 SU` @ `64 RPM`** per stage on `supercritical_steam` (3-stage stacks reach `524,288 SU`).
- **Diagnostics & Reliability:** simultaneous `blockingReasons()` + `projectedTierLabel()` in Goggles & Display Links, opt-in `pacer.diagnosticSnapshots`, critical `ThermalAccumulator.onRemovedFromPool()` adjacent-bank data-loss fix, `OutputMode` reload preservation, schematic auto-form without `"Controller"`, and upgraded `pacer-showcase.nbt` (`55×42×54`, zero Creative Motors).
- **21 Ponder lessons**, **19 advancements**, connected Exchanger/Accumulator/panel art, and updated [docs/PACER_V2.md](docs/PACER_V2.md) / [docs/MODPACK_API.md](docs/MODPACK_API.md) / [docs/BALANCE.md](docs/BALANCE.md).

[Full change history](CHANGELOG.md) · [Operator guide](docs/PACER_V2.md) · [Modpack API](docs/MODPACK_API.md) · [Showcase schematic](docs/schematics/pacer-showcase.nbt)

## Release Verification

| Check | Result |
|---|---|
| `./gradlew runData --offline` | PASS (`written: 1`, `removed stale: 0`, `297` generated files) |
| `./gradlew build --offline` | PASS (`build/libs/modernindustry-2.1.0.jar`, `1.4M`, `974` entries) |
| `./gradlew runGameTestServer --offline` | **183/183 required tests passed** (`1.237 min`; `PACER steady state full load 301/301`, `SU=131072+10240`, `reversals=4`, `sc=8564 mB`) |
| `timeout 90s ./gradlew runServer --offline` | **`Done (0.786s)!`** (`2870` recipes, `2523` advancements, zero errors or client-class leaks) |
| Create `6.0.10` / Ponder `1.0.82` import check | `Imports: 102 Missing in Create 6.0.10: []` |
| Release JAR audit | `version = "2.1.0"`, `logo.png` present, `21` Ponder NBTs, `0` `gametest` / `structure` / `.cache` entries |

The SHA-256 checksum for `build/libs/modernindustry-2.1.0.jar` is `79db55d6356f3867bf7b9756bc8d90f1abf6c4ec4718d6970c409cc276883f91`.

*(Live `runClient` shader-free playback of all 21 Ponder scenes and sustained multi-pulse plant runs from Section 2B of [docs/PACER_21_REMAINING_WORK.md](docs/PACER_21_REMAINING_WORK.md) were not re-run in this release pass.)*
