# Changelog

All notable changes to Create: Modern Industry.

## [2.1.0] - 2026-12-30

### Added
- **Thermal Reservoir & Glowing Cavity Walls:** decoupled pulse detonation heat (`heatStore` / `maxHeatStore`) from the conserved molten salt carrier loop, with glowing `heat_level` (`0–4`) on `Armored Viewport` and `Borehole Casing` (light levels `0/4/8/12/15`, hysteresis, reset on unform/break/cleanup) and chunk-load-aware ambient heat loss (`10%` per Minecraft day, paused when cavity/dome chunks unload).
- **High-Pressure Steam Ladder & Multiblock Thermal Banks:**
  - `Flash Exchanger` (`modernindustry:flash_exchanger`): multiblock tube bank (up to `6` tubes, `32,000 mB` per tank per tube) running in `PRESSURIZED_STEAM` or `SUPERCRITICAL_STEAM` mode with `Critical Molten Salt` (`1.5×` rate) support via `Wellhead Flange` tank `3`.
  - `Thermal Accumulator` (`modernindustry:thermal_accumulator`): multiblock thermal battery (`2×2×3`+) storing excess heat and hot/cold salt with `Threshold Switch` comparator output.
  - **Five new fluids with buckets** (`17` total: `8` liquids + `9` virtual gases): `critical_molten_salt`, `pressurized_steam`, `supercritical_steam`, `heavy_water` (finite liquid), and `helium_3` (virtual gas).
- **Phase 3 Byproducts & Catalytic Fusion:**
  - Renamed `Sump Drain` display text to **Residue Sump Drain** (same ID `modernindustry:sump_drain`) with an extract-only `4×64` buffer yielding `irradiated_salt`, `irradiated_ash`, and `fused_salt_crystal`.
  - Dedicated `DOWN`-only `Helium-3` tank (`4,000 mB`) on `Gas Scrubber` (`UP` stays strictly `Vent Gas`).
  - **`Catalytic Fusion Capsule`** (`3.75×` `STANDARD` heat, `250 mB` vent gas), **Shockwave v2** (double-wave flash, ceiling dust, delayed rumble, protocol `2`), and **8 new Phase 3 recipes** (`vent_gas_cracking`, `irradiated_salt_washing`, `heavy_water_electrolysis`, `irradiated_ash_washing`, `fused_crystal_sheet`, `helium_roast_iron`/`copper`, `catalytic_fusion_capsule`).
- **Three New Ponder Lessons & Connected Bank Art:** `flash_exchanger`, `thermal_accumulator`, and `pacer_byproducts` (**`21` Ponder scenes total**), nine connected panel sheets for Exchangers/Accumulators, updated `Heat Exchanger` & `Mega Steam Turbine` (`131,072 SU` @ `64 RPM` on `supercritical_steam`, up to `524,288 SU` on 3-stage stacks), and an upgraded `pacer-showcase.nbt` campus (`55×42×54`, zero Creative Motors, automated `ColdSaltTank` priority return).
- **Opt-In Diagnostic Snapshots:** `pacer.diagnosticSnapshots` (default `false`) logs `PACER_DIAG` on pulses, phase transitions, and waiting-reason changes while keeping routine ticks quiet.

### Changed
- Raised primary & dome gas cap from `4,000` to `16,000 mB` (relief at `90%` → `75%`; scrubber recovered tank stays `4,000 mB`).
- Console `blockingReasons()` and `projectedTierLabel()` now report **all simultaneous blockers** (salt shortage, heat headroom, gas cap, valve reopen) in Goggles and Display Links.
- Expanded `Wellhead Flange` to `4` fluid tank slots (virtual filtered tank `3` exposes `critical_molten_salt` at `heatTier >= 4` from the shared hot pool).
- Updated `PACER Operator's Manual` pages `8`/`10`/`11`/`12`, `ModTooltips`, `ModDisplaySources`, JEI (`PacerCategory` includes `Catalytic Fusion Capsule`), and modpack docs.
- `PacerVersion: 3` migration preserves `bounds`, `cold`, `hot`, `pressure`, and `HeatBudget` from `v2.0` saves (`HeatStore` resets to `0` to avoid double-counting).

### Fixed
- **Critical `Thermal Accumulator` data-loss fix:** `onRemovedFromPool()` now partitions strictly by `controllerPos` with a `visited` set and single `donor` so adjacent banks never swallow satellites before heat/salt transfers.
- Preserved `OutputMode` across reloads (`HeatExchanger` / `FlashExchanger`), prevented `PowerPort.read()` from wiping valid steam buffers, fixed unloaded-chunk controller guards, `reverseTravel` persistence, combined `cold+hot` salt capacity clamping, and `MegaTurbineBlockEntity.comparator()` scaling on Tier-1 steam.
- Auto-formed `FlashExchanger` and `ThermalAccumulator` multiblocks on tick 1 after schematic/template pastes missing `"Controller"`.
- Fixed `PacerConsoleBlock.canDisconnect()` to require `helium3() == 0`, fixed unlinked `CATALYTIC` drop blast power in `PacerPortBlockEntity`, fixed 3 blocked `y=26` overhead gaps and `irradiated_ash` extraction in `pacer-showcase.nbt`, and reconciled `tools/foundry.cjs` + `tools/pacer.cjs` with `FoundryModels.java`.

## [2.0.0] - 2026-12-28

### Upgrade notice

- Back up existing worlds. Freestanding 1.x PACER chambers enter Standby. [Recover their charges and fluids](docs/PACER_V2.md#recover-a-102-plant) before rebuilding. Replace the old schematics and craft a fresh manual.

### Added

- Salt Dome Probe, water-fed Cavity Dissolver, windowed Borehole Casings, Wellhead Flange and Pressure Relief Valve.
- Rock Salt cavities, a sealed surface plant with a stepped or flat roof, and a depth bonus for 8–96 casing rings.
- Moving drill, visible charge descent, relief plume, leak marker and condenser mist. Goggles and Display Links report pressure, depth, seal and measured vat output.
- Native Create **Hold `[Shift]` for Summary** + `KineticStats` hover tooltips across all 27 blocks and 7 key items (including the crafted `PACER Operator's Manual`).
- Three dedicated PACER component Ponder mini-scenes (`cavity_dissolver`, `drop_breech`, `pressure_relief_valve`) plus the dome overview, for **18 lessons overall**. Upgraded all five PACER overviews, `reaction_vat` (dual Fuel + Spent Steam modes), and `industrial_turbine` (closed return pipe). The [Brick and Paper schematics](docs/PACER_SELF_POWERED.md) include a hand starter, independent Link pairs and a six-vat condenser.

### Changed

- Surface controls replace the freestanding chamber. The Breech sits on the Flange, cooled salt returns to a horizontal Flange face and hot salt exits below the surface Blast Valve.
- Cavity Liners and Armored Viewports share a brushed steel finish before assembly and a continuous teal and brass border after assembly. The Mega Turbine has a connected copper frame with braced corners and visible casing centers.
- The Scrubber recovers primary gas before dome gas. Parallel heat exchangers share pulse heat. Additional steam consumes the corresponding water.
- Connected Reaction Vats now support up to 64 members. Updated all four existing PACER lessons and expanded the lectern-compatible Operator’s Manual from eight to twelve pages.

### Fixed

- Restored the Borehole Casing wrench hint and Cavity Dissolver empty-hand controls under Ctrl.
- The Dissolver lesson now shows eight casings and a Funnel for Salt. The cavity cutaway follows the mining geometry, the linked Breech has supports, and the Reaction Vat shows condensed water. Tall PACER lessons scale down on small screens.

- A blocked mining target stops the Dissolver. Removed rigs reject old fluid and item handles. The probe can find salt between its previous sample points.
- The dome scan recognizes piped-in exchangers. Relief damage can reach glazing behind a flush valve. Wellhead diagnostics remain readable when a leak closes the ports.
- Vat instruments report actual recent cooling, including zero when blocked. Corrected the displayed cooling multipliers.
- Added regression coverage for recovery, missing casings, dome leaks, deep drops, mining interruptions, fluid conservation and manual-page and Ponder resources.

## [1.0.2] - 2026-12-28

### Fixed
- Manual PACER ignores extra Drop Breech pulses during the drop, detonation and valve hold. A second signal during the hold can no longer spend the next charge or interrupt the seal.
- A linked breech waits while its console chunk is unavailable. It resumes without replaying a held signal.
- A removed breech rejects deliveries through previously opened item handlers, so the sender keeps the charge.
- The Manual Ponder lesson now shows the two separate inputs and the falling charge. Shorter captions leave more room for the controls.
- Regenerating the Mega Steam Turbine lesson preserves the 5×5×1 casing ring and single front shaft.

### Added
- Eight Minecraft regression tests cover repeated pulses, missing or removed blocks, saving mid-drop and all four horizontal turbine orientations.
- Two additional GameTests cover cold starts and sustained turbine power in Assisted and Manual modes. The [build guide](docs/PACER_SELF_POWERED.md) includes two empty Create schematics.

## [1.0.1] - 2026-12-28

CurseForge launch release adding standalone/improperly-set-up `Drop Breech` bomb deployment & destruction, `Manual` mode Pulse 2 on the `Drop Breech`, updated `PACER Operator's Manual` & Ponder captions, and embedded icon/JAR polish.

### Added
- **Standalone `Drop Breech` Bomb Mechanics:** Any `Drop Breech` — even without a completed cube or mounted `PACER Console` — stores `#modernindustry:pacer_charges` (`16` standard / `8` capsules) in a local magazine (auto-transferring into a console when linked later, dropping contents if broken). On a rising redstone edge, it drops a live spinning charge straight down and detonates destructively (`6.0` Standard / `12.0` High-Yield Capsule), overriding PACER block resistance from `1200F` → `6F` so nearby walls, ports, and even the `Drop Breech` itself can be destroyed. Honors `pacer.destructiveFailures` and TNT protection events; ignores held/post-reload signals.
- **GameTests:** Added `pacerStandaloneDropBreechDestroysBlocks`, `pacerStandaloneDropBreechRespectsConfig`, `pacerStandaloneBreechTransfersToConsole`, `pacerManualEarlyBreechPulseDetonates`, and `pacerStandaloneBreechBreaksOnRemove` (`128/128` total).

### Changed
- **PACER Manual Mode Pulse 2:** Pulse 1 remains on the button below the `Gas Scrubber` (sprays + seals the `Fluid Valve`), while Pulse 2 moves to a rising redstone edge on the **`Drop Breech`**. Triggering Pulse 2 early, unsealed, without salt, or on an unformed chamber cancels to `Standby` and drops a live destructive bomb. Formed `Standby` / `Assisted` chambers stay safe under the existing op-only armed override.
- **Operator's Manual, Ponder & Docs:** Updated all 8 pages of the lectern-ready **`PACER Operator's Manual`**, `pacer_manual` Ponder captions, `pacer_cavity` caption (`Poured Concrete` → `vanilla concrete`), `docs/PACER.md`, and `README.md`.
- **Release Polish:** Upgraded embedded `src/main/resources/logo.png` (`256×256` → `512×512`) and set `includeEmptyDirs = false` on `tasks.jar` (dropping the empty `data/modernindustry/structure/` directory entry).

## [1.0.0] - 2026-12-27

First full public release for Minecraft `1.21.1` / NeoForge `21.1.172+` / Create `6.0.4–6.0.10+`. Includes all milestones below plus these final changes:

### Added
- **PACER Manual Mode Ponder & Operator's Manual:** dedicated `pacer_manual` Ponder lesson (`pacer_console`, `gas_scrubber`, `blast_valve`) and lectern-compatible `PACER Operator's Manual` (`Book` + `Redstone` + `Salt`, 8 translatable pages).
- **Mega Steam Turbine `5×5×1` Overhaul:** upgraded to a `5×5×1` hollow ring (`16` outer casings, open `3×3` interior, `y+2` steam inlet, `y−2` exhaust drain) with an oversized `3×3` copper/brass octagonal shroud, 12-blade spinning rotor, thickened kinetic `Mega Turbine Shaft` (`0.0 SU` relay), and exclusive Create **Mechanical Crafter** recipes (`5×5` turbine, `3×5` shaft ×2, `3×3` casing ×8).
- **Release Polish:** mod `logo.png`, `neoforge.mods.toml` repository/issue URLs and updated description, GitHub Actions build CI, and clean release JAR excluding `gametest` classes and test structure NBTs.

### Changed
- **Vanilla & Create Material Simplification:** removed all 33 non-machine building blocks (`corrugated_steel*`, `poured_concrete*`, painted concrete families, `hazard_trim`, `steel_i_beam`, `catwalk_grating`, `industrial_casing`, and 5 `*_indicator_lamp` blocks) and all 4 refined metal items (`refined_{iron,copper}_{ingot,plate}`). Recipes now use `c:plates/iron`, `c:plates/copper`, `create:brass_casing` (`pacer_console`), `create:copper_casing` (`gas_scrubber`), and all 16 vanilla `minecraft:*_concrete` blocks (`#modernindustry:pacer_concrete_backing`).
- **Balanced Refining & Chance Outputs:** deleted redundant `refined_*_plate` recipes, converted `oxygen_refined_*` to `oxygen_roast_iron`/`oxygen_roast_copper` (raw ore + Oxygen → `1` ingot + `50%` bonus ingot), updated `bulk_*_sheets` to accept vanilla ingots, and changed all four caustic electrorefining recipes to **1 guaranteed ingot + 1 chance-based bonus ingot** (default `50%`; iron/copper tunable via `electrorefining.ironBonusChance` / `electrorefining.copperBonusChance` and displayed in JEI).
- **Advancements & Ponder:** removed `obtain_hazard_trim`, replaced `first_refined_ingot` with `electrorefining`, and updated Ponder scenes/captions for `Industrial Turbine`, `Hydraulic Press`, `Electrorefining Cell`, and `Precision Assembler` (14 Ponder lessons, 19 advancements, 12 fluids).

### Fixed
- Merged identical rolled output stacks on Belts/Depots in `HydraulicPressBlockEntity` so bonus ingots stay with the held stack instead of splitting into `processingOutputBuffer`.
- Kept `electrolyzer_bubbles` sprite intact via dedicated `electrolyzer_bubble.png` texture.

## Unreleased — Create integration (2026-12-26)

### Added
- Wrench-selectable Standby, Assisted and Manual modes. A linked Gearshift and Create Fluid Valve can coordinate the hot line. Existing installations retain Assisted operation without the optional drive.
- Pressure sensing through a Threshold Switch, extended scrubber Display Link readings and mode lamps on the console and scrubber.
- Three revised PACER Ponder lessons show roof loading, the reversible outlet, manual pulses and exhaust monitoring.

### Fixed
- Deployers retain blocked supplies and partial canisters. Empty returns cannot siphon workshop buffers or unload a breech.
- An ordinary release now pays for the charge at the hatch. A stall or pre-release cancellation preserves it. A held signal after reload cannot issue a manual command.
- Wrench pickup protects assembled panels, active ports and loaded consoles, scrubbers and burners.

## Unreleased — Project PACER (2026-12-26)

### Added
- [PACER](docs/PACER.md) brings a buildable pulse chamber, salt and water circuits, a kinetic gas scrubber and a 64 RPM Mega Steam Turbine. A sealed shaft hall can deliver 65,536 SU. New Overworld terrain can contain Rock Salt Domes. Existing factories can compress Salt.
- Three Ponder lessons, five advancements, JEI thermal cycle pages, Display Link readings, 55 Foundry sprites and automated [commissioning tests](docs/PACER_TEST.md).
- Servers can disable destructive failures and dome generation independently. Operators must arm a one-shot override before applying the signal above the breech.

### Fixed
- Pipe-fed Industrial Turbines stop at full exhaust, retain the input and restart after drainage. Boiler operation remains independent.
- Reaction Vat recipe visibility now respects each recipe's own switch. Disabling synthetic fuel no longer hides unrelated cooling recipes.

## Unreleased — Radial fuel engines and assembly workshop (2026-12-26)

### Added
- Craftable Engine Cylinders with moving pistons, balanced pairs, fan intakes and a Ponder build guide. Goggles and Display Links show the live layout and output.
- Single-sheet Water recipes for plain iron and copper, with separate recipe toggles.

### Changed
- Precision Assemblers show each component, gripper travel, riveting and delivery in the world, Ponder and JEI. Beyond 24 blocks the component icons are hidden unless viewed through a spyglass.
- Redrew all 19 standalone item icons including nine buckets. Gas buckets have pressure valves and each fluid has a distinct mark.

### Fixed
- Empty Depots register as valid workspaces. Finished outputs wait for collection even after reload. Goggles report blocked access and missing, incorrect or insufficient fluids. A full press buffer can be recovered with an empty bucket.

## Unreleased — Foundry 2027 and factory reliability (2026-12-26)

### Added
- A dedicated Fuel Burner Ponder lesson brings the total to nine. The lesson shows how to charge a heated Basin and keep Water out of the Steam pipe.
- Steam circuit GameTests cover a cooling interruption, material conservation, a second boil and continuous rotation with a buffered supply.

### Changed
- All five overhead machines and the turbine, engine, burner and vat ship with Foundry geometry and 16×16 pixel art. The block atlas includes the fluid sprites. The old preview pack can be disabled.
- The turbine Ponder scene shows a four-tank plant with a whistle, water feed, exhaust pump and condenser.
- The engine requires a full gas dose. The default and minimum rose to 7 mB/tick. The burner's separate setting defaults to 2 mB/tick.

### Fixed
- Fuel Burners now heat Create Basins as well as tank boilers. Existing fueled burners restore their heat from saved contents.
- Ponder templates include the overhead machinery, mixer and boiler at their actual heights. The turbine exhaust caption no longer shows a formatting error. The press and hoist move through their work curves, and the vat shows a connected pool.
- Rendering a fueled engine no longer reuses a finished solid buffer after drawing translucent fuel.
- Presses reserve extractable fluid before consuming items. Short drains roll back and rejected refunds survive reloads.
- Incompatible, full or oversized vat pools stay separated. A shrinking pool keeps excess available for extraction.
- Cold, dry and undersized boilers produce no turbine power. Multiple attachments share one budget.
- Turbine exhaust migrates to Spent Steam, a new gas with a bucket and a 1:1 condensation recipe. Update exhaust filters to match. Existing live steam in pipes and intake tanks is unchanged.
- Both electrolysis routes now cost more to run at default settings than the engine can recover from their hydrogen.

## Unreleased — Rankine Steam Power Plant, Buckets, Belt/Depot Fixes & Visual Polish (2026-12-26)

`mod_version` stays `0.1.0` pending final release sign-off.

### Added
- **Two-Stage Rankine Steam Power Plant:** new **`Fuel Burner`** (`modernindustry:fuel_burner`, Create `BoilerHeater.REGISTRY` heater: `NONE`/`PASSIVE`/`KINDLED`/`SEETHING` w/ Oxygen boost, 4-state glowing grate/louver model, comparator, `DisplaySource`, crafting recipe, advancement), new virtual **`Steam`** gas + bucket (`modernindustry:steam`), `create:mixing` Steam recipe, and `vat_cooling/steam_condensation` (`Steam → Water`).
- **Buckets for All 8 Fluids:** converted `caustic_solution` and `copper_sulfate_solution` to placeable `BaseFlowingFluid` liquids with blocks + buckets; added non-placeable virtual gas buckets (`hydrogen_bucket`, `oxygen_bucket`, `chlorine_bucket`, `steam_bucket`) with `FluidBucketWrapper` capabilities for Create `Smart Fluid Pipe` filters and Spouts.
- **Advancements & Skills:** expanded `ModAdvancements` to **15 nodes** (`fuel_burner`, `steam_bucket`); rewrote `AGENTS.md` and added `.agents/skills/{create-machine,mod-verify}/SKILL.md`, trimming `HUMAN_QA.md` to strictly subjective/shader/audio checks.

### Changed
- **Hydraulic Press Belt/Depot Fix:** added `beltIdleTicks` stale-state recovery (`BELT_STALE_TICKS = 4`), adjacent tank fluid intake on any non-`DOWN` face (`NORTH/SOUTH/EAST/WEST/UP`), goggle diagnostics (`tooltip.press.{no_fluid,wrong_fluid,no_recipe}`), and chance output rolling on Belts/Depots.
- **Reaction Vat & Industrial Turbine Refactor:** `Reaction Vat` is now a pure open cooling/condensing pool (`inputTank` + `outputTank`, backward-compatible `FuelTank` NBT read). `Industrial Turbine` runs on piped `Steam` (`#modernindustry:turbine_fuels`) OR mounts directly on an active heated Create `Fluid Tank` boiler with `+25%` closed-loop exhaust bonus when drained below 75%.
- **Electrolyzer Port Isolation:** Tank 0 (`Hydrogen`) is exposed on `BACK`/`LEFT`; Tank 1 (`Oxygen`/`Chlorine`) is exposed on `FRONT`/`RIGHT`; `UP` exposes both; `DOWN` exposes none.
- **Visual Polish:** replaced flickering translucent status cubes on `Industrial Turbine` and `Fuel Engine` with solid brass-framed bezel partials (`status_bezel_{off,green,amber,blue}`); added `Electrolyzer` gas port flanges, `Precision Assembler` brass vial retaining band, and thickened `hoist_chain` + braced `electrorefining_cell_electrodes` cradle.

### Fixed
- Fixed `CreateRegistrate.virtualFluid` factory argument order (`sourceFactory` first, `flowingFactory` second, verified via `javap -c`), ensuring virtual gases resolve to true source fluids across recipes, tags, tanks, and buckets.
- Guarded `IndustrialTurbineBlockEntity.refreshPower()` stress-capacity notification with `hasNetwork() && getOrCreateNetwork() != null`.

## Unreleased — Contraption Overhaul, Liquid-Fueled Power & P1–P6 Roadmap (2026-12-25–2026-12-26)

`mod_version` stays `0.1.0` until final in-client QA sign-off and `v0.2.0` release tag.

### Added
- **Liquid-Fueled Kinetic Power (non-oil):** placeable `volatile_electrolyte` & `synthetic_fuel` fluids + buckets; open-topped multiblock **`Reaction Vat`** pool (horizontal auto-connect, `Blaze Burner` heat + Create `Encased Fan`/Snow/Ice cooling + live surface ripples); **`Industrial Turbine`** (dynamic SU/RPM + top status pip); compact **`Fuel Engine`** (Synthetic Fuel + emergency Hydrogen buffer, sight glass + rear flywheel + top status pip); portable `4000 mB` **`Fuel Canister`** (DataComponents + `FluidHandler.ITEM`, Spout/refuel/siphon).
- **Everyday Vanilla & Create Processing (P1):** 19 recipes across all 5 machines + Create Mixing (bulk `2×` sheets w/ O₂, `1.5×` raw gold/zinc O₂ roast, sturdy sheet, gold/zinc electrorefining, gravel/soul sand/mud/magma cream/leather centrifuge separations, deterministic `Precision Mechanism` + `2× Electron Tube`, chlorine wool bleaching, caustic `2× paper`).
- **Open Modpack Platform (P2):** optional `chance` item/fluid outputs, `heat_requirement`, `min_cooling_tier`, data-driven `modernindustry:vat_cooling` recipe type, public fluid/block tags (`#turbine_fuels`, `#engine_fuels`, `#gas`, `#vat_heat_*`, `#vat_coolants_*`), and `docs/MODPACK_API.md`.
- **Automation, JEI, Ponder & Advancements (P3–P6):** Create `DisplaySource` integration (`Display Link` → `Display Board`, localized `display_source.*` keys), comparator outputs (`0–15`), turbine/engine audio loops, 13-node advancement tree, JEI chance borders/tooltips/heat bars + live `Vat Cooling` + `Generator Fuels` tab, 8 scripted Ponder scenes.

### Changed
- Refactored all 5 machines into **overhead Create contraption actors** mounted 2 blocks above real `Basin`s (and `Belt`/`Depot` for Hydraulic Press) with zero hidden item slots, dipping chain hoist on Electrorefining, and rotating Create-matched shaft stubs.
- Replaced Catnip `BasicFluidRenderer` with self-contained NeoForge `IClientFluidTypeExtensions` `FluidBoxRenderer` for full Create `6.0.4`–`6.0.10+` / Ponder `1.0.52`–`1.0.82` compatibility.
- Updated `docs/BALANCE.md` and `docs/ART_STYLE.md`.

## Unreleased — Phase 8 visual upgrade (2026-12-24)

Visual-only pass; block/item/fluid/recipe IDs, block entity NBT, config keys, gameplay balance, recipe/advancement counts and dependency versions are unchanged. `mod_version` stays `0.1.0` until a release is approved.

- **Art**: replaced/added all 55 inventory textures (37 block incl. machine front/side/top + `shaft_collar` + 5 lamp off/on pairs, 8 item incl. Industry Core's own texture, 10 fluid still/flow) with 16×16 industrial palette art documented in `docs/ART_STYLE.md`; lamps read lit/unlit through painted contrast (no emissive render types); Industry Core now has its own item model/texture instead of borrowing `minecraft:item/copper_ingot`.
- **Machines**: added default-north horizontal `facing` (player-facing on placement) to all five machines while preserving Create axis placement preference and wrench axis rotation; Electrolyzer keeps its electrode-face snap alias. Replaced `cube_all` models with generated multi-texture casing + brass shaft-collar models (`<machine>_a` X-axis / `<machine>_b` Z-axis) and 8 axis/facing blockstate variants; machine blockstates/models/item models are owned by `ModBlockStateProvider` (manual copies removed).
- **Animations**: added 5 client-only partial models + `SafeBlockEntityRenderer` renderers under `com.zet.modernindustry.client.render` (press head moves with progress; electrolyzer bubbles/glow; refining electrodes pulse; centrifuge drum rotates; assembler arm/head slides), registered under `Dist.CLIENT`, driven by synced progress/speed/overstress and resting when idle/stalled.
- **Ponder**: upgraded all five scenes to scripted `CreateSceneBuilder` scenes showing kinetic source, input, processing highlight/particles and output, with 4 text pages each (`text_1..4` lang keys updated); schematics unchanged.
- **Checks**: added `Phase8GameTests` for asset/model/texture integrity, facing placement/wrench/snap behaviour and unchanged recipe/advancement counts; all 34 GameTests pass. Verified in a live dev client (`runClient`): machine/item/building/lamp textures, wrench axis rotation, active/rest animations on all five machines, all five Ponder scenes, JEI category and advancement tab render correctly.

## Unreleased — Phase 7 post-release triage

- Reviewed available crash logs and `HUMAN_QA.md`: no release-blocking or high-impact reproducible issues found; historical dev `mods.toml` placeholder crash was already fixed in Phase 1.
- Recorded known issues/blockers with reproduction and owner in `docs/POST_RELEASE.md`: pending v0.1.0 HUMAN sign-off/tag, TFMG optional integration deferred (IDs unverified), First Gas advancement proxy, placeholder art/Ponder, copper yield balance pending survival pass, no consumers yet for Oxygen/Chlorine/Caustic Solution.
- No code, data, recipe, item, saved-state or config changes; dependency versions unchanged. No 0.1.1 patch release cut until v0.1.0 is released and human/player issues are triaged.

## 0.1.0 — 2026-12-24 (first release)

### Added

- **Machine framework (Phase 1)**
  - Kinetic machines with horizontal X/Z shaft axis on placement, wrench rotation, configurable item slots and any number of input/output fluid tanks.
  - Speed-scaled processing, 0 RPM/overstress stall, output-full protection, saved/synced progress, inventories and fluids, and Create goggle tooltips.
  - Plain `Recipe<RecipeInput>` base with own `MapCodec`/`StreamCodec`.
- **Hydraulic Press (Phase 1 + 3)**
  - Item (+ optional fluid) → item press with 1–2 item inputs.
  - Recipes: iron/copper ingot → Create iron/copper sheet; refined iron/copper ingot → Refined Iron/Copper Plate; 2 plates → Gear Blank.
- **Gases + Electrolyzer (Phase 2A)**
  - Virtual fluids: Hydrogen, Oxygen, Chlorine (gas-tagged, lighter than air), Caustic Solution, Copper Sulfate Solution.
  - Salt item + Create heated mixing recipe (1000 mB water → salt).
  - Electrolyzer: horizontal shaft + electrode face snapping to adjacent fluid-capability tanks; drains water from Create/vanilla tanks; 1 salt slot; two gas output tanks + one liquid output tank; goggle warnings for no tank/water.
  - Recipes: 1000 water → 1000 hydrogen + 500 oxygen; 1000 water + salt → 500 chlorine + 500 hydrogen + 500 caustic solution.
- **Electrorefining (Phase 2B)**
  - Electrorefining Cell with water input tank and byproduct output tank.
  - Crushed raw iron/copper + water → Refined Iron/Copper Ingots (default yield 2, configurable); copper also gives Copper Sulfate Solution (configurable amount).
- **Modern processing (Phase 3)**
  - Centrifuge: 500 mB Copper Sulfate Solution → 1 `create:copper_nugget` + 250 mB water.
  - Precision Assembler: fixed input slots (plate tag, gear tag, `create:electron_tube`) + 250 mB hydrogen → Industrial Component.
  - Items: Refined Iron Plate, Refined Copper Plate, Gear Blank, Industrial Component.
- **Building set (Phase 4)**
  - Corrugated Steel, Poured Concrete and Red/Yellow/Blue/Green Painted Concrete, each as block + stairs + slab + wall.
  - Hazard Trim, Steel I-Beam (pillar), Catwalk Grating, Industrial Casing (decorative only).
  - Redstone Indicator Lamps in 5 colours (red, green, blue, yellow, white) with light level 15 when powered.
  - Datagen via `./gradlew runData` (models, blockstates, loot, tags, recipes, lang).
- **Balance + compatibility (Phase 5)**
  - `docs/BALANCE.md` recipe/stress/resource-loop audit.
  - Common `c:` tags for refined ingots/plates and `c:gears` for gear blank; recipes consume `c:` tags.
  - Per-machine stress/time config, 11 recipe toggles, defensive config clamping.
  - JEI categories for Hydraulic Press, Electrolyzer, Electrorefining, Centrifuge and Precision Assembler.
- **Polish + release (Phase 6)**
  - Ponder scenes for all five machines (Hydraulic Press, Electrolyzer, Electrorefining Cell, Centrifuge, Precision Assembler).
  - Periodic machine processing sounds (different vanilla sound per machine) with `machine.soundVolume` config.
  - Advancements: root, First Gas, Refined Metal, Industrial Component, Hazard Trim (vanilla triggers only).
  - MIT license, release notes, changelog, end-user README.

### Known limitations / notes

- Textures are simple 16×16 placeholders; sounds use existing vanilla sound events (no custom audio assets yet).
- Ponder scenes are basic placeholder scenes (3 text pages each); a full scene pass is deferred.
- "First Gas" advancement uses obtaining an Electrolyzer as its vanilla-trigger proxy because virtual gases have no bucket/item form.
- TFMG integration is intentionally skipped in 0.1.0: TFMG IDs could not be verified against the pinned toolchain; no unverified recipes were added.
- Caustic Solution, Chlorine and Oxygen currently have no downstream consumers.
- Industrial Component is used by Industrial Casing and all five indicator lamps; its use in Phase 4 building recipes is included in this release.
- Config paths are stable; bad values are clamped at runtime.
