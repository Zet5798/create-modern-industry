# STATUS (single source of truth)

## v2.0.0 · PACER showcase campus v2 (verified live) · 29 December 2026

- **Upgraded [`tools/pacer-showcase.cjs`](tools/pacer-showcase.cjs) → [`docs/schematics/pacer-showcase.nbt`](docs/schematics/pacer-showcase.nbt) (`45×38×50`, `4,379` blocks, `104` palette states, `15,907` B, `0` leftover NBT bytes, bbox `x=2..42, z=2..47` with zero shafts outside the `brass_casing` rim, zero Creative Motors, all `17/17` `PacerBlocks` present).**
- **Layout:** Spacious `17×15×9` framed-glass Containment Dome (`1,307/2,048` air) over `7×7×7` `Rock Salt` cavity (`87.7%` backing, North/West viewing cutouts) + `16`-ring windowed borehole (`eff=1.059×`) + cutaway well; West Wing with Stage 0 `Cavity Dissolver` diorama, recessed `2×2` infinite Water pool, `Brine Electrolyzer` (stocked `1,728` Salt Barrel) & `Water Electrolyzer`, `SEETHING` `Volatile Electrolyte` Mixer (stocked `1,728` Coal Barrel) → `Vat #2` → `SynFuelTank` auto-feeding the `Fuel Engine` and all `3` `Fuel Burner`s; East Wing with recessed `2×2` infinite Water pool, `SEETHING` `2×2×2` Create Steam Boiler (`h=2`) + `Steam Whistle` + `Ind #1`, and `SEETHING` `Steam` Mixer → `AuxSteamTank`; Center South with unobstructed `Mega Steam Turbine`, `Ind #0`, auto-fueled `Fuel Engine` (`2` opposed cylinders), and `4×3` `Vat #1` condenser (`4` fans over `Packed Ice`, `FROST`). All `5` multi-fluid Basin/Vat drains use Create `Smart Fluid Pipe`s with bucket `Filter` NBT.
- **Static audits passed:** `Pipe audit: issues=0`, `Pump range audit: over16=0 (46 pumps)`, `Kinetic starter: 1,024/2,560 SU (40.0%)`, `Kinetic main: 16,512/65,536 SU (25.2%)`, `706` connected, `fanWarnings=0`, `valve=+64`, `gs=+64`, `scrubber=-64`, `ind0=+32`, `Dome audit OK (1,307/2,048)`, `Mega ring audit: OK (1/1)`, `Cavity audit OK (87.7%)`.
- **Live NeoForge GameTest verified (temporary `TempPacerShowcaseTest.java` deleted afterward):** `runGameTestServer --offline` passed **`159/159`** (`BUILD SUCCESSFUL in 2m 27s`). Run #1 caught `Ind #0` breaking on opposite spin parity (`-32` vs `+32`) and unfiltered Basin/Vat pumps draining input fluids; fixed with an explicit `encased_chain_drive` link (`ind0=+32`) and `5` `Smart Fluid Pipe`s. Run #2 (`2,400` ticks): `broken=0` across `711` kinetics, `barrels=1728/1728`, `8/8` capsules fired, `valve` `+64/-64`, `scrub=4,000/4,000 mB` (`0` dome leak), `mega=65,536 SU (64 rpm)`, `ind0=2,560 SU (32 rpm)`, `ind1=2,560 SU (64 rpm)`, `eng=3,584 SU (971 mB SYNTHETIC at t=2400)`, `seething=[true,true,true]`, `W=28,664` pure water, `Cl2=8,000`, `H2#2=24,000`, `Syn=500` (`modernindustry:synthetic_fuel`), `AuxS=24,000` (`modernindustry:steam`), both Vats `FROST`.
- **Needs human (subjective photography only):** CurseForge framing and shader-pack look/feel checklist in [`HUMAN_QA.md`](HUMAN_QA.md). `pacer-max.nbt` / `tools/pacer-max.cjs` left untouched pending user preference.

## v2.0.0 · PACER feedback & Ponder polish · 29 December 2026

- **Containment dome feedback (`ContainmentDome`, `PacerConsoleBlockEntity`):** tracks exact interior `airVolume` and scanned `spanX × spanY × spanZ` footprint, anchors `dome_too_large` at the `Wellhead Flange` instead of the arbitrary BFS frontier voxel, suppresses red dust particles on `dome_too_large` (keeping dust for real `dome_leak` wall gaps and open doors), syncs `DomeAir`/`DomeLimit`/`DomeSpan*` in NBT, reports dynamic limit + footprint + `~cbrt(limit)³` on overflow, and displays `%s/%s air` on sealed dome labels (Goggles and Display Links).
- **Nozzle wall marker (`CavityValidator`):** points `nozzles` at an actual unoccupied wall cell 1 block below the ceiling ring (`2` blocks out for rounded Dissolver spheres, side wall for lined boxes) instead of the empty drop shaft `bounds.throat().below()`. Updated `modernindustry.pacer.nozzles`.
- **Post-pulse & Heat Exchanger hints (`HeatExchangerBlockEntity`, `ModLanguageProvider`):** updated `modernindustry.pacer.demand` to point from under the `Blast Valve` to the `Primary Heat Exchanger`; added `modernindustry.pacer.hx.ports` on Heat Exchanger goggles when hot salt or water is below one batch.
- **Ponder (`PacerStories`, `ModernIndustryPonderPlugin`):** added `"no pipe needed"` notes to `pacer_cavity` (`Spray Nozzle`) and `pacer_dome` (`Pressure Relief Valve`), added the `2,048` air block (`~12³`) cap to `pacer_dome`, added `cavity_liner`/`armored_viewport` to `pacer_dome`, and moved `pacer_power` first on `heat_exchanger` (caption counts unchanged: 8/10/9).
- **Tests (`PacerV2GameTests`):** added `nozzleMarkerPointsAtValidWall`, `domeVolumeAndTooLargeFeedback` (`configToggle`), and `exchangerPortsHintWhenDry`.
- **Verification:** `./gradlew runData --offline` PASS (`written: 1`, `removed stale: 0`), `./gradlew build --offline` PASS (`build/libs/modernindustry-2.0.0.jar`, `1,323,711` B, SHA-256 `a323beffa9bb3b7f5f44460108f6af828109f3854a525888d6d5099c76aa95b3`), `./gradlew runGameTestServer --offline` **158/158 required tests passed** (`1.302 min`), `timeout 50s ./gradlew runServer --offline` **`Done (0.566s)!`** (`2857` recipes, `2521` advancements, zero errors/`RuntimeDistCleaner`/`NoClassDefFoundError`), Create `6.0.10` check **`Imports: 102 Missing in Create 6.0.10: []`**. Jar stays local (not copied into `.minecraft`).

## v2.0.0 · Foundry and Ponder review · 29 December 2026

**Local changes on `v2.0`** · [Minecraft comparison](docs/diagnostics/pacer-v2/foundry-lineup.png) · [Eight PACER lessons](docs/PACER.md#in-game-references) · [Verification](docs/diagnostics/foundry-review.txt)

- The liner and viewport share continuous steel or brass edging. Copper corner braces tie the Mega Turbine rails together. Matching glass hides internal faces and respects Create's blocking checks. The five connected sheets reproduce exactly from the item generator.
- The Dissolver shows eight casings and a Funnel feeding a Hopper. Both mining lessons use the validator's rounded cut. Fixed the lined walls and nozzles, the floating Breech support, the valve rupture sequence and the vat's water transition. Small windows now fit the taller deposits.
- Restored the two missing Ctrl hints by numbering controls independently of Shift descriptions. New GameTests check tooltip sequences and internal faces. The resource test now checks all eight PACER templates and 59 captions.
- Java 21 offline data generation, build, 155/155 pinned GameTests and dedicated startup passed. The Create 6.0.10 client matched 256/256 tile indices and loaded 34/34 descriptions. All 102 imports resolved.
- The packaged client played all 18 lessons through 103 keyframes at 1280 × 720, then repeated the eight PACER lessons at 854 × 480 with shaders off. See `build/release/ponder-2.0.0.zip` and `build/release/foundry-comparison.html`.
- **Next** · Local review only. Merge, tag and publication remain pending. The separate packaged schematic replays below refer to the earlier checkpoint.

## v2.0.0 · T10 complete · 28 December 2026

**Local release checkpoint on `v2.0`** · [Release notes](RELEASE.md) · [Test record](docs/diagnostics/pacer-v2-release.txt) · [CurseForge kit](docs/curseforge/PUBLISH_CHECKLIST.md)

- Updated the four PACER lessons and added `pacer_dome`. The client played all 15 lessons through 86 keyframes on Create 6.0.10 with shaders off. [Five PACER frames](docs/PACER.md#in-game-references) show the rounded cut, dome, controls and closed loops. The visual pass moved captions clear of the pipework and brought the starter crank into view.
- Expanded the manual to 12 pages and regenerated the vanilla book recipe. English pages have 147–190 visible characters, no percent signs and 9–12 lines at the client's 114-pixel book width. The lectern and save/load checks passed.
- Replaced both [schematics](docs/PACER_SELF_POWERED.md). A trial placement caught a relief-valve support blocking the reversible drive. The exported valve now sits on the floor clear of the shafts. Each 21 × 34 × 12 file contains 1,369 blocks, retains only Link settings and starts empty.
- Regenerated data and built offline. The pinned development run passed 153/153. The packaged JAR on Create 6.0.10 passed 155/155 including both schematic replays. The dedicated server reached ready state. All 92 imports resolved. The package checks covered JSON, models, textures, game resources and test exclusions.
- The unrotated files loaded through Create. Brick ran Assisted and Paper ran Manual. Both completed ten cycles from hand-cranked pumps, conserved 12,000 mB water and 6,000 mB salt, and recovered 2,500 mB gas at 75,776 gross SU. Placement used an empty test area. A survival Schematicannon materials run and rotated or mirrored placements were outside this check.
- Updated the operating, migration, balance and release guides and replaced the preview banner with the six-shot Minecraft gallery. The previous PACER artwork is archived separately.
- **Doc polish (`v2.0`):** restored the intentionally modern *Foundry 2027* visual-style callout in [DESCRIPTION.md](docs/curseforge/DESCRIPTION.md), moved inline `github.com` links to the footers of `DESCRIPTION.md` and [CHANGELOG_2.0.0.md](docs/curseforge/CHANGELOG_2.0.0.md), refreshed [ROADMAP.md](ROADMAP.md) to `2.0.0`, and added historical banners to `PACER_PLAN.md`, `PACER_TEST.md`, and `CREATE_INTEGRATION_TEST.md`.
- **Shift tooltips & Ponder clarity overhaul (`v2.0`):** hooked Create's `ItemDescription.Modifier` + `KineticStats` into `ModernIndustry.REGISTRATE` (plus `pacer_manual` client tooltip hook in `ModernIndustryClient`), added `ModTooltips.java` (`27` blocks + `7` key items, `0` missing / `0` pair errors / `0` `%` / `0` `_` in headers), deduplicated `FuelCanisterItem`, added 3 standalone component Ponder scenes (`cavity_dissolver`, `drop_breech`, `pressure_relief_valve` — **18 scenes total**, component-first), and upgraded all 5 PACER overviews + `reaction_vat` + `industrial_turbine`. Caught & fixed `%` `Format error:` in tooltips, `_` in `Drop Breech` condition header, `MANUAL_KEY + ".tooltip"`, `cavity_dissolver` framing, `pacer_power` caption offset, and explicit `FluidPipeBlock` connections on the `industrial_turbine` return loop. Rebuilt `modernindustry-2.0.0.jar` (`1,309,397` bytes, SHA-256 `742c887385255c771c752431c4ff9e272415433db87bc8a80ae8f7ad774c3191`).
- **Connected textures overhaul for `Cavity Liner` & `Armored Viewport` (`v2.0`):** added standalone `tools/pacer-ctm.cjs` (exact Create `AllCTTypes.OMNIDIRECTIONAL` bytecode formula + unit assertions, generating `4` × `128×128` `47`-tile sheets + `16×16` base sprites), client-only `PacerConnectedTextures` (`DualStateBehaviour` keeping raw/assembled states separate), `ArmoredViewportBlock` (`skipRendering` matching `ASSEMBLED` state to eliminate double interior panes), removed `.noOcclusion()` on opaque `Cavity Liner` (`panelSolid()` `minecraft:solid` for true neighbor AO/shadows), and delegated `tools/pacer-sprites.cjs` to `pacer-ctm.cjs`. Live shaders-off `runClient` audit caught and fixed an inverted `missing === 2` diagonal flag in `omniIndex` (tiles `9/10/17/18` vs `12/13/20/21`), softened liner grain, and confirmed clean `5×5` raw/assembled walls, `3×3` merged viewports, `L-shape` concave corner, standalone `1×1`s, and touching raw/assembled glass frames. Verified `runData` (`written: 0`), `build` (`modernindustry-2.0.0.jar`, `1,318,346` B, SHA-256 `7e1ec026a30a6c8a0986a7b9dee8e86376c971d9767cb46430616b3a2e0cd725`), `runGameTestServer` (**153/153**), `runServer` (`Done (0.647s)!`, `2857` recipes, `2521` advancements, `0` errors), Create `6.0.10` check (`101` imports, `0` missing), and JAR integrity (`4` × `128×128` CTM sheets, `512×512` `logo.png`, `18` Ponder `.nbt`s, `0` bad entries).

### T8 and T9 · Surface plant and borehole

**T8 and T9 complete on local branch `v2.0`** · [Build guide and migration](docs/PACER_V2.md) · [Verification log](docs/diagnostics/pacer-v2-t89.txt)

- Added the spinning Dissolver, full-depth charge rendering, pressure-driven poppet and plume, red leak marker and tiered condenser mist. Goggles and Create Display Links show the dome state and measured output. The wellhead keeps reporting failures while its fluid ports are disabled.
- Fixed missed salt between probe samples, glazing hidden behind a flush valve, incorrect cooling multipliers in the labels and inaccurate vat throughput. A blocked condenser stops reporting production even when its fans keep turning.
- Added eight GameTests and expanded existing fixtures. Both Create 6.0.4-73 and the packaged JAR on Create 6.0.10 passed 153/153. The two motorless plants each completed ten cycles with 12,000 mB water, 6,000 mB salt and 2,500 mB recovered gas. Both sustained 75,776 SU gross under load.
- Offline data generation, build, dedicated server startup, 93 imports, texture and JAR checks passed. The shader-free 6.0.10 client showed a live drop through 96 rings, 600 mB of relief gas and 1,500 mB/s from a nine-vat pool. See the [client captures](docs/PACER_V2.md#shader-free-client-check).

### T7 review on local branch `v2.0`

- T6 validates a straight cased shaft, salt or reinforced underground cavity, and bounded box or vaulted dome. The lower ring is part of the ceiling. The validator shares its rounded geometry with the Dissolver. A pipe on every face of a heat exchanger no longer hides it from the dome scan.
- T7 connects the wellhead manifold, Drop Breech, console, scrubber, surface Blast Valve and relief valve. The depth bonus boils extra water per salt batch. The scrubber can recover dome gas. Old boxes enter Standby with hand extraction for charges and a drain-only connection below the console.
- Fixed mining past obstructions and guarded removed Dissolver inventory and fluid handlers. New coverage includes blocked mining, reloads, a missing casing, a broken dome, relief containment, legacy recovery, real Create piping, and a 16-ring hand-started plant in both modes.
- The motorless tests use a natural salt shell, four Industrial Turbines and one Mega Steam Turbine. A 5,000 mB pulse takes longer to circulate than the old lined chamber's 4,000 mB. The tests now require an idle console after ten cycles, ten reversals, a reopened valve, full gas recovery, continuous rated output from tick 4,000 and exact water and salt totals. A hard timeout still catches stalls.
- [Headless verification](docs/diagnostics/pacer-v2-core.txt) · Data generation, build and the 50-second dedicated server check passed. All 145 required tests passed on Create 6.0.4-73 / NeoForge 21.1.172 and again with the packaged JAR on Create 6.0.10 / NeoForge 21.1.219 / Ponder 1.0.82. Manual settled at tick 10,617 and Assisted at 10,624. Both reached 75,776 SU gross and retained 12,000 mB water and 6,000 mB salt. All 92 imports resolved. JAR audit found a 512×512 logo and no GameTest, structure or cache entries.

### Earlier work on the same branch

- **Done (`T1`–`T5`, uncommitted on `v2.0` from `f391b01`):**
  - `T1`: bumped `mod_version=2.0.0` (pins untouched), raised `REACTION_VAT_MAX_POOL_BLOCKS` default `25 → 64`, added clamped `pacer` config knobs (`boreholeMinDepth=8`, `boreholeMaxDepth=96`, `depthEfficiencyCap=1.65`, `domeMaxVolume=2048`, `dissolverStressImpact=8.0`, `dissolverWaterPerBlock=250`, `dissolverSaltYield=4`), added `PACER_DOME_SHELL` / `PACER_DOME_PASS_THROUGH` block tags, raised `SALT_CAPACITY` `64_000 → 128_000`, introduced the wellhead link for T7.
  - `T2`: `Rock Salt Dome` worldgen `radius 12–15` at `Y = 0..40` (fits inside `3×3` write window) + `SaltDomeProbeItem` (loaded-chunks-only scan, cooldown `40` ticks).
  - `T3`/`T5`: registered `BoreholeCasingBlock`, `WellheadFlangeBlock` + `WellheadFlangeBlockEntity`, `CavityDissolverBlock` + `CavityDissolverBlockEntity` (solution mining), and `PressureReliefValveBlock` + `PressureReliefValveBlockEntity` with recipes, loot, pickaxe tags, creative tab, capabilities, and `en_us` entries. Fixed `(Fluid)` casts, `AllBlocks.BRASS_CASING`, `AllPaletteBlocks.FRAMED_GLASS`, and missing `canDisconnect` overrides.
  - `T4`: isolated standalone `tools/pacer-v2.cjs` → `PacerV2Models.java` + `pacer_v2_00..17.png` (restored `FoundryModels.java` and `mill_00..93.png` from `HEAD` after discovering custom `[-16..32]` `5×5×1` Mega Turbine edits lived directly in `FoundryModels.java`), added `salt_dome_probe` sprite in `tools/pacer-sprites.cjs` (`items.cjs` count `26 → 27`, deleted 4 stray `refined_*` PNGs), wired `PacerModels.java`, `ModBlockStateProvider.java`, `ModPartialModels.java`. Fixed flush-wall z-fighting on solid `Borehole Casing` / `Wellhead Flange`, pulled `Cavity Dissolver` gauge forward, and centered/pink-tinted `salt_dome_probe`.
- **Earlier checks** `node tools/pacer-v2.cjs` (`10 v2 models 18 pacer_v2 sheets 173 UV islands`), `node tools/items.cjs` (`27` sprites), `./gradlew runData --offline` PASS (`total files: 262`, `removed stale: 0`), `./gradlew compileJava --offline` PASS (only 2 pre-existing JEI `getBackground()` deprecation warnings), visual contact-sheet audit (`t4_contact_sheet.png`).

## v1.0.2 · Self-powered PACER · 28 December 2026

[Build, startup and schematics](docs/PACER_SELF_POWERED.md) · [Client and server measurements](docs/diagnostics/self-powered/results.txt) · [In-game captures](docs/diagnostics/self-powered/plant.jpg)

- Fixed the cold-start layout. The salt elbow under the water tank needs a casing. A bare elbow stalled both plants after one pulse. Three Industrial Turbines now drive the valve, pumps, fans and scrubber. Packed Ice cools the two fan paths at 32 RPM.
- Ran Assisted and Manual together in the Create 6.0.10 client with shaders off. No Creative Motors or stored steam. Each started with a 256 SU Hand Crank and took over after roughly 13.5 seconds of cranking. Both finished ten cycles with the crank removed, conserved fluid totals and held 75,776 gross SU for all 4,001 final ticks. Service loads drew 1,408 SU per plant. Two drills on each plant broke stone and drew another 384 SU.
- Added two permanent GameTests and two empty schematics with independent Link frequencies. All 140 checks passed on Create 6.0.10, including two extra tests that loaded the files via Create and filled the empty plants with hand-driven pumps. All 92 imports resolved. The pinned Create 6.0.4-73 build, data generation and 138/138 permanent GameTests passed. The JAR checksum matches the in-game copy.
- The fix is in the build layout, tests and guide. The packaged gameplay code and installed profiles are unchanged.

## v1.0.2 · PACER fixes and Create 6.0.10 client verification · 28 December 2026

[Release notes](RELEASE.md) · [Plant tests and Ponder captures](docs/PACER_1.0.2_TEST.md) · [Run excerpts](docs/diagnostics/pacer-1.0.2/results.txt)

- Manual mode ignores extra Drop Breech pulses through the end of the valve hold. A linked breech waits when its console chunk is unavailable. A cached handler returns any charge delivered after removal.
- Manual Ponder shows a separate release button on the Drop Breech. The Mega template generator preserves the 5×5×1 casing ring and single heavy shaft. Regeneration reproduced all four PACER templates byte for byte.
- Added eight regression tests. Data generation, build and dedicated server startup passed on the pinned stack. All 136 required GameTests passed with Create 6.0.4-73 on NeoForge 21.1.172 and with the packaged JAR on Create 6.0.10 and NeoForge 21.1.219. All 91 Create imports resolved.
- In the shader-free 6.0.10 client, an Assisted plant and a Manual plant ran together. Each completed four cycles, recovered 1,000 mB Vent Gas, conserved fluid totals and sustained 75,776 gross SU for all 301 power readings. Separately driven auxiliaries used 2,560 SU per plant. All 14 Ponder scenes finished twice with 80 keyframes per run. A separate normal-speed check confirmed the falling charge and rotating shaft.
- Built `build/libs/modernindustry-1.0.2.jar` locally. SHA-256 `9caf411bf0fc75e21d8936b141eeff100f47e5846cfcfefd4ec7f019b5cb7f8f`. Dependency pins and installed profiles are unchanged.

## PACER regression review · v1.0.1 · 28 December 2026

[Findings, test matrix and reproduction](docs/PACER_1.0.1_REVIEW.md) · [Proposed patch](docs/diagnostics/pacer-1.0.1/proposed.patch) · [Run excerpts](docs/diagnostics/pacer-1.0.1/results.txt)

**Historical findings resolved in v1.0.2.** The 128 original GameTests passed. On the tagged build, three additional tests failed. Another rising edge during Manual valve hold spent a spare charge and started a live drop. A saved owner in an unloaded chunk let the breech act standalone. A cached handler accepted an item after removal. The Manual Ponder lesson points at the scrubber for Pulse 2. The shipped Mega lesson has the correct ring, but its generator still builds the old housing.

**Original v1.0.1 patch trial.** All 136 GameTests passed in a disposable copy with the patch. Data generation, build and server startup succeeded. Both versions drove the 5×5×1 Mega at 64 RPM in all four horizontal orientations, recovered after an obstruction and held 75,776 gross SU for 301 of 301 samples on the linked plant. Runtime testing used Create 6.0.4-73. All 91 imports resolved against 6.0.10. The review did not apply the patch to project source, replace a local JAR or modify an installed profile.

## v1.0.1 — Standalone Drop Breech detonation, Manual Pulse 2 & CurseForge polish · 2026-12-28

- **Standalone `Drop Breech` (`PacerPortBlock`, `PacerPortBlockEntity`, `PacerChamber`, `PacerRenderers`):** stores `#modernindustry:pacer_charges` locally (`16` standard / `8` capsule) with zero cube or console required; transfers stored charges seamlessly into a console on `link()`, drops contents on break (`onRemove`), shows standalone goggle status, ignores held/post-reload redstone (`sampleSignal = true`), and on a rising redstone edge drops a live spinning charge straight down (`findImpact`, max `64` blocks) that detonates destructively (`6.0` Standard / `12.0` High-Yield Capsule, overriding PACER block resistance `1200F → 6F` so walls, ports, and even the `Drop Breech` itself break; bedrock/obsidian untouched; honors `pacer.destructiveFailures` and `ExplosionInteraction.TNT`).
- **Manual Mode Pulse 2 (`PacerConsoleBlockEntity`):** Pulse 1 stays below the `Gas Scrubber` (sprays + seals `Fluid Valve`); Pulse 2 moves to a rising redstone edge on the `Drop Breech`. Fires safely when sealed & ready, or cancels to `Standby` and drops a live destructive bomb if triggered early, unsealed, without salt, or on an unformed chamber. Redundant pulses during `DROPPING`/`DETONATING`/`HOLDING_VALVES` are ignored; formed `Standby`/`Assisted` chambers stay safe under existing op-armed Force-Fire rules.
- **Operator's Manual, Ponder & Release Polish:** updated all 8 pages of `book.modernindustry.pacer_manual.page_1..8` (`186–212/260` visible chars, zero `%`), `PacerStories.MANUAL`, `PacerStories.CAVITY` (`Poured Concrete` → `vanilla concrete`), bumped `mod_version` to `1.0.1` (dependency pins unchanged), upgraded embedded `src/main/resources/logo.png` to `512×512` RGBA, added `includeEmptyDirs = false` on `tasks.jar`, and updated `docs/PACER.md`, `README.md`, `RELEASE.md`, `CHANGELOG.md`, and `docs/curseforge/*` (`CHANGELOG_1.0.1.md`, `DESCRIPTION.md`, `PUBLISH_CHECKLIST.md`).
- **GameTests (`PacerCavityGameTests`):** updated `pacerManualEdgesAndReload` and added `pacerStandaloneDropBreechDestroysBlocks`, `pacerStandaloneDropBreechRespectsConfig` (`batch = "configToggle"`), `pacerStandaloneBreechTransfersToConsole`, `pacerManualEarlyBreechPulseDetonates`, and `pacerStandaloneBreechBreaksOnRemove`.
- **Verification:** `./gradlew runData --offline` PASS, `./gradlew build --offline` PASS (`build/libs/modernindustry-1.0.1.jar`, `1.2M`, SHA-256 `9aacd5f766cc4c6da721891890ace19ed95f0bc147b69ce8afb4a43f3cc7802c`), `./gradlew runGameTestServer --offline` **128/128 required tests passed** (`11.73 s`; `PACER steady state full load 301/301`, `salt=6000`, `water=12000`, `gas=1000`, `SU=65536+10240`, `reversals=4`, `auxiliaries=2560 SU`), `timeout 90s ./gradlew runServer --offline` **`Done (0.404s)!`** (`2852` recipes, `2516` advancements, zero errors/`RuntimeDistCleaner`/`NoClassDefFoundError`), Create `6.0.10` check **`Imports: 91 Missing in Create 6.0.10: []`**.
- **JAR Audit:** `512×512` RGBA `logo.png` present, `0` `gametest` entries, `0` `structure/` entries, `0` `.cache` entries, `pacer_manual.json` and `en_us.json` present.

## CurseForge v1.0.0 release prep · 2026-12-28

- **Option A (tagged `v1.0.0` JAR kept untouched):** `build/libs/modernindustry-1.0.0.jar` (`911K`, SHA-256 `548914dd8119766769f669598c93aced2fa38ddccc3a86b4f522356e8cc6f413`) unchanged — zero edits under `src/`, `build.gradle`, or `gradle.properties`.
- **CurseForge copy & checklist (`docs/curseforge/`):** created `DESCRIPTION.md` (Project PACER + `5×5×1` Mega Steam Turbine headliners, 5 overhead machines, Rankine/radial power, 12 fluids, explicit modern *Foundry 2027* visual-style callout, all external links placed strictly at the bottom), `CHANGELOG_1.0.0.md`, and `PUBLISH_CHECKLIST.md` (`133`-char summary, categories, relations `create` Required / `jei` Optional, gallery captions).
- **CurseForge media (`docs/curseforge/media/`):** generated `avatar-512.png` (`512×512` RGBA PNG from `src/main/resources/logo.png`, meeting CurseForge's `400×400` min) and captured **8 fresh `v1.0.0` in-game screenshots** (`01-hero-pacer-mega.jpg` through `08-manual-ponder.jpg`, `854×480` native, zero removed blocks, real `5×5×1` Mega Steam Turbine + `pacer_mega`/`pacer_manual` Ponder scenes) using an isolated scratch `runClient` harness outside the repo.
- **Stale doc cleanup:** updated `docs/PACER.md` (`four` lessons, `Iron Sheet`), `docs/BALANCE.md` (`oxygen_roast_*`, caustic `1 + 50%` bonus, `Iron Sheet`), and `docs/WORKSHOP.md` (Engine Cylinder, Hydraulic Press, Precision Assembler, 12-fluid bucket note).
- **Deferred to `v1.0.1`:** `PacerStories.CAVITY` (`Poured Concrete` → `vanilla concrete`) + embedded `src/main/resources/logo.png` (`256→512`) + `includeEmptyDirs = false` on `tasks.jar`.

## v1.0.0 public GitHub release prep · 2026-12-27

- Bumped `mod_version` to `1.0.0` (dependency pins unchanged).
- Updated `src/main/resources/META-INF/neoforge.mods.toml` (`displayURL`, `issueTrackerURL`, `logoFile = "logo.png"`, accurate description).
- Generated and centered `src/main/resources/logo.png` (`256×256` RGBA PNG, visually inspected).
- Excluded `com/zet/modernindustry/gametest/**` and the 4 test structure `.nbt` files from `tasks.jar` in `build.gradle` (kept in `src/` for `runGameTestServer`).
- Added `.github/workflows/build.yml` (Java 21, `./gradlew build --no-daemon`, artifact upload), added `build.log` to `.gitignore`, deleted `build.log` and `docs/foundry/modernindustry-foundry-preview.zip`, scrubbed local paths from `AGENTS.md` and `.agents/skills/mod-verify/SKILL.md`, and updated `docs/INDUSTRY_REVIEW.md`, `README.md`, `RELEASE.md`, and `CHANGELOG.md`.
- **Verification:** `./gradlew build --offline` PASS (`build/libs/modernindustry-1.0.0.jar`, `911K`, SHA-256 `548914dd8119766769f669598c93aced2fa38ddccc3a86b4f522356e8cc6f413`), `./gradlew runGameTestServer --offline` **123/123 required tests passed** (`16.40 s`; `PACER steady state full load 301/301`, `salt=6000`, `water=12000`, `gas=1000`, `SU=65536+10240`, `reversals=4`, `auxiliaries=2560 SU`), `timeout 90s ./gradlew runServer --offline` **`Done (0.488s)!`** (`2852` recipes, `2516` advancements, zero errors/`RuntimeDistCleaner`/`NoClassDefFoundError`), Create `6.0.10` check `Imports: 91 Missing in Create 6.0.10: []`.
- **Release JAR audit:** `logo.png` included, `0` `gametest` entries, `0` test `.nbt` structure files, `0` `.cache` entries, `0` local `/home/...` references in tracked files.

## Non-machine block & refined metal removal · 2026-12-27

- **Removed all 33 `ModBuildingBlocks`** (`corrugated_steel*`, `poured_concrete*`, `{red,yellow,blue,green}_painted_concrete*`, `hazard_trim`, `steel_i_beam`, `catwalk_grating`, `industrial_casing`, and all 5 `*_indicator_lamp` blocks) — deleted `ModBuildingBlocks.java`, `Phase4GameTests.java`, and 21 block PNGs (copied `white_indicator_lamp_on.png` → `electrolyzer_bubble.png` for `electrolyzer_bubbles`).
- **Removed all 4 refined metal items** (`refined_iron_ingot`, `refined_copper_ingot`, `refined_iron_plate`, `refined_copper_plate`), 4 item textures, 4 item models, and 5 obsolete tags (`c:ingots/refined_*`, `c:plates/refined_*`, `modernindustry:refined_plates`).
- **Vanilla & Create replacements:**
  - `#modernindustry:pacer_concrete_backing` (block + copied item tag) now lists all 16 vanilla `minecraft:*_concrete` blocks; `cavity_liner` accepts the item tag and all 16 colors work as PACER backing.
  - Crafting, `sequenced_assembly`, and `mechanical_crafting` recipes now use `c:plates/iron` / `c:plates/copper` (Create sheets), `create:brass_casing` (`pacer_console`), and `create:copper_casing` (`gas_scrubber`).
  - `hydraulic_press/gear_blank` and `precision_assembler/industrial_component` accept either `c:plates/iron` or `c:plates/copper`; `bulk_*_sheets` take `c:ingots/iron` / `c:ingots/copper`.
  - Deleted `refined_*_plate.json` and replaced `oxygen_refined_*.json` with `oxygen_roast_iron.json` / `oxygen_roast_copper.json` (raw ore + `150 mB` Oxygen → `1` ingot + `50%` bonus ingot, matching gold/zinc).
  - Replaced `electrorefining/*refined*.json` with `iron_ingot`, `copper_ingot`, `caustic_iron_ingot`, `caustic_copper_ingot`, and updated `caustic_gold_ingot` / `caustic_zinc_ingot` so all four caustic recipes grant **1 guaranteed ingot + 1 chance-based bonus ingot** (default `50%`; iron/copper configurable via `electrorefining.ironBonusChance` / `electrorefining.copperBonusChance` `0.0–1.0` in `ModConfig`, reflected in JEI via `ElectrorefiningCellBlockEntity.configuredItemChances`).
  - Added `HydraulicPressBlockEntity` Belt/Depot output merging so identical rolled stacks (e.g., guaranteed + bonus ingot) appear as a single stack instead of spilling the bonus into `processingOutputBuffer`.
  - Updated `ModAdvancements` (removed `obtain_hazard_trim`, replaced `first_refined_ingot` with `electrorefining`), `ModLanguageProvider`, `IndustrialTurbine`/`PrecisionAssembler`/`HydraulicPress`/`ElectrorefiningCell` Ponder scenes, `docs/PACER.md`, `docs/MODPACK_API.md`, and affected GameTests.
- **Sidedness / compat:** `Imports: 91 Missing in Create 6.0.10: []`. Zero dependency, mixin, or pixel-art edits.
- **Verification:** `./gradlew runData --offline` PASS (`removed stale: 265, written: 22`), `./gradlew build --offline` PASS (`build/libs/modernindustry-0.1.0.jar`, `972K`, SHA-256 `ee5ee8cbb1414b63e19b685f60a3d945cd2269011920b8082f46db63927782f5`), `./gradlew runGameTestServer --offline` **123/123 required tests passed** (`14.70 s`; `PACER steady state full load 301/301`, `salt=6000`, `water=12000`, `gas=1000`, `SU=65536+10240`, `reversals=4`, `auxiliaries=2560 SU`), `timeout 90s ./gradlew runServer --offline` **`Done (0.468s)!`** (`2852` recipes, `2516` advancements, zero `RuntimeDistCleaner`/`NoClassDefFoundError`/`modernindustry` errors or exceptions).
- **JAR audit:** `0` banned filenames, `0` banned JSON references, `electrolyzer_bubble.png` present, `16` vanilla concrete entries in both block and item `pacer_concrete_backing` tags (run prior to the `HydraulicPressBlockEntity` output-merge and `Phase8GameTests`/`DepotPressGameTests` edits).
- **Not run this turn:** live `runClient` visual playback of updated Ponder scenes (`Industrial Turbine`, `Hydraulic Press`, `Electrorefining Cell`, `Precision Assembler`) and JEI layout (`50%` bonus badges). Jar stays local (not copied into `.minecraft`).

## Mega Steam Turbine 5×5×1 overhaul & Mechanical Crafter recipes · 2026-12-27

- Upgraded `MegaTurbineBlockEntity` / `MegaTurbineBlock` / `PacerPower` from `3×3×1` to a **`5×5×1` hollow ring**: 16 outer `Mega Turbine Casings` (`|side| == 2 || |height| == 2`), open `3×3` interior (8 required air blocks), centered `Mega Turbine` controller, Steam inlet at `y+2` and Spent Steam drain at `y−2`.
- Rebuilt visuals via `FoundryModels` / `PacerModels` / `ModPartialModels` / `PacerRenderers`: static oversized `3×3` copper/brass octagonal shroud (`mega_turbine_shroud`, 32 elements in `[-16, 32]`) with 4 corner gussets, heavy central hub, **12-blade spinning rotor** (4-blade spoke partial rendered 3× at `0°/30°/60°`), and manifold offsets `±2`. Existing `mega_turbine_casing.png` retained (no PNG edits).
- Converted `MegaTurbineShaftBlock` into a kinetic **`RotatedPillarKineticBlock` + `IBE<MegaTurbineShaftBlockEntity>`** (`0.0 SU` impact relay, `10×10` core + `14×14` flanged collars, `EntityBlock` spinning BER via `PacerRenderers.MegaShaft` registered in `ModernIndustryClient`).
- Replaced vanilla Crafting Table recipes for `mega_turbine`, `mega_turbine_shaft`, and `mega_turbine_casing` with Create **`Mechanical Crafter`-only** `create:mechanical_crafting` JSONs (`5×5` ×1, `3×5` ×2, `3×3` ×8).
- Updated `PacerStories`, `ModLanguageProvider`, `PacerMegaPonderScene` + `pacer_mega.nbt` (`[9, 9, 5]`, 68 blocks), `docs/PACER.md` (also noting not to chain two `Mechanical Pump`s in series on one steam line and removing the stale 4-shaft troubleshooting line), `docs/PACER_PLAN.md`, `PacerFoundationGameTests`, `PacerPowerLoopGameTests` (added `megaRecipesAreCrafterOnly`), and `PacerPlantGameTests` (moved Mega to `(18, 12, 7)` with a dedicated `EAST` steam branch and `ENCASED_FLUID_PIPE` isolation at `(12, 3, 7)`, `(12, 3, 8)`, and `(12, 8, 7)` to avoid auto-connecting into `Reaction Vat`, water return, or the `T13..16` steam header).
- **Sidedness / compat:** `Imports: 94 Missing in Create 6.0.10: []`. Zero dependency, mixin, config, or PNG texture changes.
- **Verification:** `./gradlew runData --offline` PASS (prior to test-only pipe edits: `removed stale: 6, written: 7`), `./gradlew build --offline` PASS (`build/libs/modernindustry-0.1.0.jar`, `1.1M`, SHA-256 `6a3071a9acdf8fb0f22f388b3e054e1089af8ceaa763e7bcb33f08cb5c1a57f6`), `./gradlew runGameTestServer --offline` **124/124 required tests passed** (`16.31 s`; `PACER steady state full load 301/301`, `salt=6000`, `water=12000`, `gas=1000`, `SU=65536+10240`, `reversals=4`, `auxiliaries=2560 SU`), `timeout 90s ./gradlew runServer --offline` **`Done (0.781s)!`** (`2892` recipes, `2555` advancements, zero `RuntimeDistCleaner`/`NoClassDefFoundError`/`modernindustry` errors or exceptions; earlier 50s run timed out during start-region prep right after `Loaded 2555 advancements`).
- **JAR audit:** Verified `build/libs/modernindustry-0.1.0.jar` contains only the 3 `data/modernindustry/recipe/mechanical_crafting/mega_turbine*.json` recipes plus `mega_turbine_shroud.json`, `mega_turbine_rotor.json`, `mega_turbine_shaft.json`, `mega_turbine_shaft_empty.json`, `pacer_mega.nbt`, and `en_us.json`.
- **Not run this turn:** live `runClient` visual inspection of the new `3×3` shroud, 12-blade rotor, thickened kinetic shaft, `pacer_mega` Ponder playback, and JEI Mechanical Crafting layout; disabled-recipes GameTest pass was not re-run for `5×5×1`. Jar stays local (not copied into `.minecraft`).

## PACER Manual Mode Ponder & Operator's Manual · 2026-12-27

- Added dedicated **`pacer_manual` Ponder scene** (`PacerManualPonderScene`, `PacerStories.MANUAL`, `assets/modernindustry/ponder/pacer_manual.nbt` — `61` blocks / `12` states generated selectively via `node tools/pacer-ponder.cjs pacer_manual`, leaving `pacer_cavity.nbt`, `pacer_power.nbt`, and `pacer_mega.nbt` untouched). Registered on `pacer_console`, `gas_scrubber`, and `blast_valve` under `REDSTONE` + `FLUIDS`.
- Trimmed `PacerStories.POWER` / `PacerPowerPonderScene` from 13 captions to 9 (bridging cleanly to `pacer_manual` without duplicating the two-pulse animation).
- Added lectern-compatible **`PACER Operator's Manual`** (`PacerManual.createStack()`, vanilla `minecraft:written_book` with `DataComponents.ITEM_NAME`, `ENCHANTMENT_GLINT_OVERRIDE = false`, and resolved `WRITTEN_BOOK_CONTENT` containing 8 translatable pages — zero mixins, native vanilla `LecternBlockEntity.hasBook()` support). Added to `ModCreativeTabs.MAIN_TAB`, added shapeless recipe `modernindustry:pacer_manual` (`Book + Redstone + Salt`, unlocked by `pacer_console`), added translations in `ModLanguageProvider`, and referenced both in `docs/PACER.md`.
- Added `PacerManualGameTests` (`manualBookLecternAndNbt` + `manualBookRecipeAndAssets`).
- **Sidedness / compat:** `Imports: 91 Missing in Create 6.0.10: []`. Zero dependency, mixin, config, or PNG texture changes.
- **Verification:** `./gradlew runData --offline` PASS (`written: 3`: `en_us.json`, `recipe/pacer_manual.json`, `advancement/recipes/misc/pacer_manual.json`), `./gradlew build --offline` PASS (`build/libs/modernindustry-0.1.0.jar`, SHA-256 `7850b7380ac2b2927eb9355182255f72f8eb817241853955d6a9842d8109efe0`), `./gradlew runGameTestServer --offline` **123/123 required tests passed** (`17.43 s`), `timeout 50s ./gradlew runServer --offline` **`Done (0.854s)!`** (`2892` recipes, `2558` advancements, zero client-class/modernindustry errors).
- **Not run this turn:** live `runClient` visual playback of `pacer_manual` and parchment page wrapping (optional visual polish check). Jar stays local (not copied into `.minecraft`).

## Mega Steam Turbine 3×3×1 conversion · 2026-12-27

- Converted `MegaTurbineBlockEntity` from a `3×3×5` tunnel (`STAGES = 4`, 4 internal `mega_turbine_shaft` blocks, 40 casings) to a single **`3×3×1` ring** (controller + 8 `mega_turbine_casing` blocks, zero required rear shafts). `mega_turbine_shaft` stays registered, craftable, and tagged for optional attachment/world compatibility.
- Updated `PacerRenderers.MegaTurbine` (bounding box `inflate(0, 1, 0)`, removed rear stage 1–4 rotor loop and unused `nearRotor`/`Minecraft` import), `PacerMegaPonderScene` + `pacer_mega.nbt` (`99 -> 63` blocks, byte-exact NBT round-trip verified), `PacerStories`, `ModLanguageProvider`, `docs/PACER.md`, `docs/PACER_PLAN.md`, `PacerPowerLoopGameTests`, and `PacerPlantGameTests` (also removed unused `MegaTurbineShaftBlock` import).
- **Sidedness / compat:** `Imports: 91 Missing in Create 6.0.10: []`. Zero dependency, mixin, recipe, texture, or config changes.
- **Verification:** `./gradlew runData --offline` PASS (1 file written: `en_us.json`), `./gradlew build --offline` PASS (`build/libs/modernindustry-0.1.0.jar`, `1.1M`, SHA-256 `c0f1b3c71cbfa4049e8d9aec91141e78a94072e22dac06d99da11d6f7cad555c`), `./gradlew runGameTestServer --offline` **121/121 required tests passed** (`15.46 s`; `PACER steady state full load 301/301`, `salt=6000`, `water=12000`, `gas=1000`, `SU=65536+10240`, `reversals=4`, `auxiliaries=2304 SU`), `timeout 50s ./gradlew runServer --offline` **`Done (0.636s)!`** (`2891` recipes, `2557` advancements, zero client-class/modernindustry errors).
- **Not re-run this turn:** live `runClient` visual/Ponder playback capture (no new/modified PNG textures). Jar stays local (not copied into `.minecraft`).

## Create integration · C1–C3 complete · 26 December 2026

[Revised plan](docs/CREATE_INTEGRATION_PLAN.md) · [Build the Create controls](docs/PACER.md#build-the-create-controls) · [Test report and captures](docs/CREATE_INTEGRATION_TEST.md) · [Recorded results](docs/diagnostics/create-integration.txt)

- **C1** covers roof loading with a Chute, Arm, Funnel or Deployer, protected Wrench pickup and workshop refuelling. Repeated Deployer use preserves return containers and blocked supplies. The supported routes keep Create in charge of distribution.
- **C2** keeps the existing port IDs and pipe-only Assisted plants. Wrench-selectable Manual uses a reversible Create Fluid Valve, two distinct inputs under the scrubber and a confirmed seal before release. Both modes share the charge, heat and pressure checks.
- **C3** updates the three PACER Ponder lessons, lamps, Goggles and Display Link readings. A Threshold Switch reads pressure on the bare console.

### Verification

Data generation, build and dedicated server startup succeeded. On Create 6.0.4-73, all 121 required GameTests passed under defaults and again with Rock Salt Domes and the four PACER recipes disabled. The linked plant reversed four times and supplied 75,776 gross SU for 301 of 301 steady-state readings. Separately powered auxiliaries registered 2,304 SU. All 91 Create and bundled-library imports resolved on 6.0.10.

The packaged 0.1.0 development JAR ran on Create 6.0.10 with shader packs off. All nine machines worked simultaneously. The new plant conserved 6,000 mB salt and 12,000 mB water and steam throughout 731 samples. Two pre-update plants resumed safely. All 13 Ponder lessons finished and 74 keyframes were inspected. The graphics driver logged Flywheel compiler warnings with no visible fault in the captured frames.

The project plan above supersedes the earlier draft. No changes were made to the original external draft, dependency versions or installed player profiles.

## Create integration · C1–C3 plan review · 26 December 2026

[Review and proposed scope](docs/CREATE_INTEGRATION_REVIEW.md) · [API checks](docs/API-NOTES.md#create-interaction-review--26-december-2026)

**Review complete.** The current 7×7×7 chamber accepted a charge from a Depot via a 16 RPM Mechanical Arm and a Chute. A shaft replacing the liner beside the breech broke the seal. A temporary copy passed 110 existing GameTests plus five diagnostic tests on Create 6.0.4-73. Create 6.0.10 was checked by bytecode inspection only.

The review identified control layout, manual release safeguards, container returns and save migration as prerequisites. The integrated build above addresses them. Review diagnostics stayed in the disposable project.

## Project PACER · P1–P4 · 26 December 2026

[Build the plant](docs/PACER.md) · [Approved plan](docs/PACER_PLAN.md) · [Commissioning report](docs/PACER_TEST.md) · [Shader capture](docs/foundry/pacer/station.jpg) · [Ponder](docs/foundry/pacer/ponder.jpg) · [JEI](docs/foundry/pacer/jei.png)

The local 0.1.0 development JAR adds 13 blocks, four charge items including the two transitional items, three fluids and buckets, five advancements and three Ponder stories. P1 covers materials, non-ore Rock Salt deposits and turbine conservation. P2 covers the interlocked shell and pulse controls. P3 adds heat exchange, gas recovery and the horizontal 3×3×5 turbine. P4 integrates Foundry art, rendering, tutorials and status displays. Only the single non-ore Rock Salt Dome is approved for world generation.

### Sidedness and compatibility

No client or JEI imports in the changed common classes. The position-only pulse packet hands effects to the client subscriber. The project still builds on NeoForge 21.1.172 and Create 6.0.4-73. All 75 third-party imports checked against Create 6.0.10 and its embedded libraries resolved. The 6.0.10 client ran with and without shaders and loaded without JEI. A separate JEI 19.27.0.340 check confirmed that all seven controlled recipes disappeared after a live reload. The exchanger remained visible.

### Operation and persistence

A single console reserves the charge and salt and commits outputs once. Armed overrides never survive reload. A loaded shell with a missing wall is distinct from a missing chunk. Removing a console defers any unloaded panel cleanup until the relevant dimension and chunk are available. The sealed Industrial Turbine stops with a full exhaust. The Mega's non-ticking casing fittings let real Create pumps discover its two manifolds.

The four-pulse run held 75,776 gross SU for all 301 measured points, conserved 6,000 mB salt and 12,000 mB water and steam, and recovered 1,000 mB Vent Gas. Creative Motors drove the auxiliaries. Two simultaneous plants with 4,000 mB salt each ran at 158.2 FPS with Complementary Unbound High and 172.0 FPS without shaders at 1280×720. All three new Ponder lessons completed in both modes. The graphics runs preceded the last unload-only panel cleanup and recipe-view changes.

### Assets, configuration and verification

No mixins or dependency changes. All 55 new RGBA sprites were inspected. The package check covered model references, loot, crafting, language, sprites, templates and advancements. Destructive failures default on. The server can disable damage and dome generation independently. The offline data and build tasks passed. The project has no standalone JUnit sources. All 110 required GameTests passed under defaults and again with all four PACER recipe groups and dome generation switched off.

A disposable flat preset logged a missing layers setting. Normal Overworld startup and restart reached the ready state without errors. Saved terrain contained 22,723 Rock Salt blocks in 31 chunks including partially generated neighbors. The [report](docs/PACER_TEST.md) records the seed and generation scope.

**Blocked** · None. **Human checks** · None required for these checks. **Next** · Optional survival balance review of charge costs and auxiliary gearing. The build remains local. No installed modpack, dependency pin or existing player save was changed.

## PACER feasibility review · historical baseline · 2026-12-26

[Decision, test observations and revised phases](docs/PACER_PLAN_REVIEW.md). Review only. The supplied plan, mod source, generated resources, dependencies, project rules and JAR were left intact.

- The existing 85 GameTests and three temporary diagnostics ran successfully in an isolated copy. The diagnostics recorded a 10 mB loss after turbine exhaust saturation, 250 and 500 mB of water over 60 ticks with one air fan at 32 and 64 RPM, and an intact 218-block obsidian proxy after the proposed dry-fire event. The PACER blocks themselves do not exist yet.
- **Decision** · Revise the plan before implementation. Define the sealed exhaust behavior, pressure ownership, demand-based firing, commissioning rules and recovery on partial unload. The first implementation check is a regression for a blocked turbine and its restart. No action is needed to complete this review.

## Assembly workshop and radial fuel power · 2026-12-26

[Workshop and build guide](docs/WORKSHOP.md) · [Assembly cycle](docs/foundry/gantry.mp4) · [Pistons](docs/foundry/radial.mp4) · [Item art](docs/foundry/items.png) · [Ponder](docs/foundry/workshop-ponder.jpg) · [JEI](docs/foundry/workshop-jei.png)

This local build keeps the nine machines and adds a passive Engine Cylinder. The Precision Assembler uses the Basin's actual ingredient choices. The Hydraulic Press accepts ordinary iron and copper with Water, leaves finished outputs for collection on a Depot, and reports blocked, missing and insufficient inputs. A full pressure tank can be emptied with a bucket. The [balance notes](docs/BALANCE.md#radial-fuel-engine) document opposed pairs, direct fan intakes, and how the liquid fuel charge scales.

### Sidedness and compatibility

- Client mechanics and Ponder stay in the client tree. JEI integration stays in its compatibility package. The assembled JAR loaded with Create 6.0.10, Ponder 1.0.82, Iris and Sodium without JEI. All 73 checked third-party imports resolved. JEI 19.21.0.247 displayed the animated Precision Assembler and Generator Fuels pages on the pinned Create 6.0.4 client.
- The 6.0.10 client used Complementary Unbound r5.9.3 with Euphoria Patches 1.10.5 on High. Iris confirmed shaders active. Flywheel switched off its indirect backend. The fallback drew the engine, fan-fed pistons, moving jig and held ingredients. Both clips show real gameplay at 20 captured frames per second.

### Ticking and persistence

- Each engine scans four radial positions and checks only loaded chunks. Neighbor updates mark the layout for refresh. A staggered ten-tick poll catches changes to intake speed and flow. A cylinder has no ticker. Same-speed changes update Create’s stress capacity in place. Four fans and four cylinders delivered 8,192 SU on the actual network. Removing one cylinder and a different fan reduced that to 5,632 SU.
- The engine saves fractional fuel work, rechecks attachments after load and excludes hydrogen from all boosts. The press stores a description of the completed Depot stack for reload and releases it on collection. The assembler sends up to three display samples to clients and leaves ownership with the Basin. No additional inventory or per-frame network traffic was added.

### Assets, configuration and mixins

- Foundry generates 34 models on 58 texture sheets. The separate item generator owns all 19 standalone item icons including nine buckets. All 19 distinct 16×16 RGBA sprites resolve through their packaged models. The engine extension has six orientations, a recipe, loot, pickaxe tag, creative entry, goggle and Display Link output, JEI catalyst and Ponder lesson.
- New paired and fan bonuses are each bounded to 0–1, the minimum intake speed to 1–256 RPM and the total liquid output to 65,536 SU. The two Water recipes have independent enable switches. No mixins, dependencies, version or loader settings changed.
- Compared work against the pre-change project snapshot with `git diff --no-index` because this workspace has no accessible Git history. Generated resources came from datagen. All 599 checked asset and data files matched the built JAR. The packaged client resolved 75 machine and cylinder block states, 19 Foundry partials and 16 distinct fluid sprites.

### Verification

- Offline compilation, datagen and a separate build passed. The Gradle test task has no standalone JUnit sources. All 85 required GameTests passed in each of two runs. Create is required in this project, so the extra `-Penable_create_runtime=true` invocation uses the same dependencies. The final optimized source also passed a fresh 85-test run. The thirteen new tests cover seven Depot cases, two assembler cases and four engine cases.
- Each of ten Ponder lessons opened and finished with the correct target on the pinned client and on the shader profile. All 43 captions match the resources. After the final zoom and mount changes the shader client replayed all ten scenes. The pinned client replayed the four affected lessons and opened the JEI pages.
- [Final factory retest](docs/FACTORY_TEST.md#assembly-workshop-retest) on the RX 6600 XT with High shaders at 1280×720 averaged 63.15 FPS and 20 TPS. Mean server tick cost was 3.19 ms. At tick 2,650 all 160 heads had produced output, all 16 steam circuits balanced to 1,000 mB each and all 16 turbines were spinning. The lighting profile uses Flywheel's fallback renderer. The auxiliary drives use separate sources, so these runs do not establish self-starting power.
- Two runs with all item samples visible averaged 57.36 and 55.29 FPS. The final client skips the small item models beyond 24 blocks except through a spyglass. Moving shafts and tools remain visible. Ponder and JEI use full detail. This is faster than the first two runs and still below the earlier 71.25 FPS shader result. All ten scenes replayed again after the optimization.
- Dedicated server startup reached `Done (0.492s)` with 2,872 recipes, 2,540 advancements and no classloading errors. The isolated smoke test stopped at the scheduled 50-second timeout.

**Local JAR** · [modernindustry-0.1.0.jar](build/libs/modernindustry-0.1.0.jar) · SHA-256 `31040f0dd42ff681188a72406186b490d57d24be150b4b7f07a021e0568f7f80`

**Blocked** · None. **Needs human** · None. **Next check** · Test a single shared drive starting its own intake fans and factory auxiliaries from cold, including an intentional overload.

## Steam circuit, performance and Ponder · 2026-12-26

[Factory report](docs/FACTORY_TEST.md) · [Shader comparison](docs/foundry/factory.html) · [Ponder screenshots](docs/foundry/ponder.jpg) · [Recorded counters](docs/foundry/factory.csv)

The final local build ran **225 machines of nine types** on an RX 6600 XT. All 160 overhead machines produced output. Sixteen turbines stayed powered from tick 250 through tick 2,650 using one bucket of water each. Sixteen engines ran the fans. The separate 25-block vat converted 3,275 mB without loss. The harness supplied ingredients and shaft power to the processors, pumps and mixers. Neither the harness nor its worlds ship in the mod.

At 1280×720 the measured 400-tick windows averaged 168.63 FPS with shaders disabled and 71.25 FPS with Complementary Unbound r5.9.3 + Euphoria Patches 1.10.5 on High. Both held 20 TPS. Iris switched Flywheel to its non-accelerated fallback. The shader profile used NeoForge 21.1.219, Create 6.0.10, Ponder 1.0.82, Iris 1.8.14-beta.1 and Sodium 0.8.13. No dependency pins, user installations, version numbers or releases changed.

### Sidedness and compatibility

PASS. Client scene code stays under `client/ponder`. No shader or optional integration imports entered common code. All 73 third-party imports checked against Create 6.0.10 and its embedded libraries resolved.

### Ticking and persistence

PASS. The burner exposes the native Create heat property. Restoring legacy fuel and heat reasserts the block state on the server. Both steam tests use real pumps and filters. One tests interrupted cooling and conserved volume, the other checks power on every tick after startup. A single 500 mB batch briefly pauses during reboiling. The lesson recommends two batches.

### Assets, configuration and mixins

PASS. No mixin or configuration changes. Generated states cover all five native heat values with four burner models. All 69 machine states, 13 partial models and 16 distinct fluid sprites loaded. Fixed upper-layer clipping, vat pool walls, press and hoist movement, generator display modes and a turbine caption formatting error. The Fuel Burner has its own lesson. All nine scripts and 37 keyframes have matching templates and English captions in the JAR.

### Verification

- Offline compilation, datagen and a subsequent resource processing and build passed. The Gradle test task has no standalone sources. All 72 required GameTests passed in each configuration. Create is mandatory in both. The temporary dedicated server reached `Done (0.485s)!` on loopback.
- All nine scenes completed all 37 keyframes on the pinned development client and on the 6.0.10 profile both with and without shaders. The two benchmark runs each sampled 400 normal ticks. Later ticks were accelerated to verify the second boil. The deployment JAR matches the tested file.
- No blocking issues or required manual steps. The next roadmap check is a cold start with all auxiliary loads on the same mechanical network.

**Local JAR** · `build/libs/modernindustry-0.1.0.jar`

**SHA-256** · `f51e76c8e02d1a5de0261395f2f26939f0fecb2c10ffd75932809006b00bfa6e`

---

## Foundry 2027 and factory reliability · 2026-12-26

**Complete in the local build.** [In-game screenshot](docs/foundry/in-game.png) · [Roadmap](ROADMAP.md) · [Upgrade notes](docs/MODPACK_API.md#upgrading-steam-and-gas-lines) · [Original findings](docs/INDUSTRY_REVIEW.md)

- All nine machines use the built-in Foundry art. Data generation owns 27 revised models with 48 native texture sheets. The one change from the original study brings the rear press glass inside the block. The archive includes the fluid atlas entries. Users with the old preview enabled should turn it off.
- The press checks extractability, shares reservations between ports and saves rejected refunds. Vats reject incompatible merges, keep excess drainable after splits and defer tank transfers when no survivor is loaded.
- Boilers require heat, size and water. Create engines get first use of the shared heat budget. Exhaust migrates to Spent Steam, kept separate from live steam. Active exhaust filters need the new bucket. Both steam types condense to water.
- The Fuel Engine needs a full 7 mB gas dose by default. A copied config with the previous 2 mB setting upgraded to 7, and the burner's separate setting stayed at 2. At 16 RPM both recipes cost more to run than the engine can recover.
- The development world exposed a crash when the fuel gauge switched buffers before the status bezel rendered. Drawing translucent fuel last fixed it. The same nine-machine scene then loaded, rendered and shut down successfully.

### Verification

| Check | Result |
|---|---|
| Offline compile, data generation, resource processing and build | Passed on Java 21, NeoForge 21.1.172 and Create 6.0.4-73. The Gradle test task has no standalone JUnit sources. |
| In-world GameTests | 70/70 passed in each invocation, including the five previously failing cases and 18 additional checks. Both the normal task and the requested runtime flag use this addon's required Create stack. |
| Dedicated server | Reached `Done (0.506s)!` on loopback. Loaded 2,869 recipes and 2,539 advancements across the installation. |
| Compatibility | All 70 imports resolved against Create 6.0.10 and Ponder 1.0.82. This was an import check only. |
| Development client without the preview | All 68 machine states and 13 partial models resolved to Foundry art. All 16 fluid sprites loaded. Spent Steam shares steam sprites. Verified running power blocks and the nine-machine lineup in a temporary world. |
| Distribution | `build/libs/modernindustry-0.1.0.jar` remains a local build. No dependency, version, user installation or release changes. |

The full GameTest runs preceded the last client-only render-order fix. The final source was rebuilt, checked in the client and used for dedicated-server startup. The handoff test simulates an unloaded survivor by restoring its previous block data and verifies both saved tanks and a single successful claim. Dense-factory frame times and shader-pack appearance were outside this check.

### Sidedness & Compat Isolation

PASS

### Tick & Persistence

PASS

### Mixin, Config & Assets

PASS

The audit compared changed files against a pre-edit snapshot. This workspace has no usable Git metadata. The server check used the target project's required Create dependency. No new mixins or access transformers were introduced. The client test harness is excluded from the build.

## Earlier work

## Realistic Rankine Power Plant, All-Fluid Buckets, Belt/Depot Fix & Polish (2026-12-26) — agent work complete
- **Hydraulic Press Belt/Depot Fix:** added stale-state expiry (`BELT_STALE_TICKS = 4`), fluid intake from local cylinder + adjacent tanks on `NORTH/SOUTH/EAST/WEST/UP`, goggle diagnostic warnings (`tooltip.press.{no_fluid,wrong_fluid,no_recipe}`), and chance-output rolling on Belts/Depots.
- **Two-Stage Rankine Steam Power Plant:**
  - `Reaction Vat` refactored into a pure open cooling/condensing pool (`inputTank` + `outputTank`, backward-compatible `FuelTank` NBT read, comparator reads `getOutputAmount()`), running all `vat_cooling` recipes (`Volatile Electrolyte → Synthetic Fuel` + new `Steam → Water`).
  - New **`Fuel Burner`** (`modernindustry:fuel_burner`) registered in Create's `BoilerHeater.REGISTRY` (`NONE`/`PASSIVE`/`KINDLED`/`SEETHING` w/ Oxygen boost, light `0/7/12/15`, 4-state glowing grate/louver model, comparator `0–15`, `DisplaySource`, crafting recipe, advancement).
  - New virtual **`Steam`** gas (`modernindustry:steam`) + `create:mixing` recipe + `vat_cooling/steam_condensation` recipe.
  - `Industrial Turbine` driven by piped `Steam` (`#modernindustry:turbine_fuels`) OR mounted directly on an active heated Create `Fluid Tank` boiler, with `+25%` closed-loop exhaust bonus while exhaust tank `< 75%` full; guarded `notifyStressCapacityChange` with `hasNetwork() && getOrCreateNetwork() != null`.
- **All 8 Fluids Have Buckets + Electrolyzer Side-Port Isolation:**
  - Converted `caustic_solution` and `copper_sulfate_solution` to placeable `BaseFlowingFluid` liquids with blocks + buckets.
  - Added non-placeable virtual gas buckets (`hydrogen_bucket`, `oxygen_bucket`, `chlorine_bucket`, `steam_bucket`) with `FluidBucketWrapper` capabilities for Create `Smart Fluid Pipe` filters and Spouts.
  - Fixed `CreateRegistrate.virtualFluid` factory order (`sourceFactory` first, `flowingFactory` second, verified via `javap -c` on `VirtualFluidBuilder` and recorded in `docs/API-NOTES.md`).
  - `Electrolyzer` Tank 0 (`Hydrogen`) isolated on `BACK`/`LEFT`; Tank 1 (`Oxygen`/`Chlorine`) isolated on `FRONT`/`RIGHT`; `UP` exposes both; `DOWN` exposes none.
- **Visual Polish:** 16 new PNGs visually verified via contact sheet; solid brass-framed status bezel partials (`status_bezel_{off,green,amber,blue}`) on Turbine & Fuel Engine; `Electrolyzer` gas port flanges; `Precision Assembler` brass vial retaining band; thickened `hoist_chain` & braced `electrorefining_cell_electrodes` cradle.
- **Ponder, Advancements, Docs, Rules & Skills:** rewrote `AGENTS.md` + added `.agents/skills/{create-machine,mod-verify}/SKILL.md` + trimmed `HUMAN_QA.md` to 3 subjective shader/audio/launcher checks; updated `IndustrialTurbinePonderScene`, `ReactionVatPonderScene`, `HydraulicPressPonderScene`; expanded `ModAdvancements` to **15 nodes** (`fuel_burner`, `steam_bucket`); updated `docs/BALANCE.md`, `docs/MODPACK_API.md`, `docs/ART_STYLE.md`, `CHANGELOG.md`, `README.md`, and `RELEASE.md`.
- **Verification:**
  - `./gradlew runData --offline` -> PASS (regenerated `modernindustry:hydrogen/oxygen/chlorine/steam` true source fluid tags)
  - `./gradlew build --offline` -> PASS (`build/libs/modernindustry-0.1.0.jar`, `604K`, 2 pre-existing JEI `getBackground()` deprecation warnings)
  - `./gradlew runGameTestServer --offline` -> **All 47/47 required tests passed** (`2.188 s`), incl. real moving `Belt`, adjacent tank intake, diagnostic keys + mid-press recovery, `Electrolyzer` side-port isolation, `Fuel Burner` `BoilerHeater` scaling, `Reaction Vat` dual cooling (`Volatile → Synthetic` + `Steam → Water`), `Industrial Turbine` closed-loop bonus, all 8 fluid buckets + `FluidUtil.getFilledBucket`, 4-state `Fuel Burner` textures, `status_bezel_*` partials, and 15-node advancements.
  - `timeout 50s ./gradlew runServer --offline` -> `Done (0.430s)!`, `2868` recipes / `2539` advancements loaded, zero `RuntimeDistCleaner` / `NoClassDefFoundError` / `modernindustry` errors.
  - Create `6.0.10` / Ponder `1.0.82` import check -> `Imports: 70 Missing in Create 6.0.10: []`.
  - Jar was **not** copied into `.minecraft/versions/.../mods/`. `mod_version` stays `0.1.0`.

## Master Roadmap P1–P6 Execution (2026-12-26) — agent work complete
- Locked approved defaults: refined ingots act as high-efficiency multipliers (not `#c:ingots/iron|copper` aliases); both deterministic Create crafting/ore yields and Fuel Canister/Display Link automation shipped; data-driven NeoForge JSON + public tags API (`docs/MODPACK_API.md`); strictly non-oil synthetic fuel chain.
- **P1 (Real Purpose):** added 19 practical vanilla/Create recipes across all 5 machines + Create Mixing (bulk 2× iron/copper sheets w/ Oxygen, 1.5× raw gold/zinc Oxygen roast, Sturdy Sheet w/ water, Gold/Zinc Electrorefining w/ water/caustic, Gravel/Soul Sand/Mud/Magma Cream/Leather Centrifuge separations, deterministic `Precision Mechanism` + 2× `Electron Tube` in Precision Assembler, Chlorine wool bleaching, Caustic 2× Paper).
- **P2 (Open Modpack Platform):** upgraded `AbstractIndustrialRecipe` + `IndustrialRecipeSerializer` with backward-compatible optional `chance` (items + fluids), `heat_requirement` (`none`/`heated`/`superheated`), and `min_cooling_tier`. Added `ModRecipeTypes.VAT_COOLING` (`vat_cooling/synthetic_fuel.json`), `ModFluidTagsProvider` (`#modernindustry:turbine_fuels`, `#engine_fuels`, `#gas`; deleted duplicate manual `gas.json`), and block tags (`#vat_heat_passive/kindled/seething`, `#vat_coolants_chilled/frost`). `ReactionVat`, `IndustrialTurbine`, `FuelEngine`, and `ReactionVatRenderer` are now tag/recipe-driven with zero hardcoded fluid locks. Wrote [docs/MODPACK_API.md](docs/MODPACK_API.md).
- **P3 (Automation & Juice):** registered Create `DisplaySource`s (`ModDisplaySources`: Reaction Vat, Industrial Turbine, Fuel Engine, overhead actors), comparator outputs (`0–15`) on all actors/vat/engine/turbine, portable `4000 mB` `Fuel Canister` (`DataComponents.CUSTOM_DATA` + `Capabilities.FluidHandler.ITEM`, Spout/tank/refuel/siphon, recipe + texture), subtle turbine/engine audio loops, and expanded `ModAdvancements` to a **13-node** tree.
- **P4 (Visuals):** live wave ripple on active `Reaction Vat` surface, glowing top status pip on `Industrial Turbine`, crisp `fuel_canister.png` texture, refreshed [docs/ART_STYLE.md](docs/ART_STYLE.md).
- **P5/P6 (JEI, Ponder, Docs, Verification):** JEI `AbstractIndustrialCategory` now renders Create chance slot frames + `% chance` tooltips + Blaze Burner heat bars; `VatCoolingCategory` reads live `ModRecipeTypes.VAT_COOLING` recipes; added dedicated `GeneratorFuelsCategory` listing `#modernindustry:turbine_fuels` and `#engine_fuels` (incl. custom modpack fuels); added `modernindustry.display_source.*` lang keys; added glowing top status pip on `FuelEngineRenderer`; upgraded `IndustrialTurbinePonderScene` (lit indicator lamp + Display Link/comparator hint) and `FuelEnginePonderScene` (`Fuel Canister` refuel); refreshed [docs/BALANCE.md](docs/BALANCE.md), [README.md](README.md), [CHANGELOG.md](CHANGELOG.md), and [RELEASE.md](RELEASE.md); added `RoadmapGameTests`.
- Verification: `runData` PASS, `build` PASS (`build/libs/modernindustry-0.1.0.jar`), `runGameTestServer` **42/42 required tests passed** (`2.775 s`), Create `6.0.10` / Ponder `1.0.82` import check PASS (64 imports, `Missing: []`). Previous run's dedicated `runServer` passed (`Done (0.405s)!`, 2865 recipes / 2536 advancements, zero client-class errors). `mod_version` stays `0.1.0` pending HUMAN sign-off.

## Liquid-Fueled Kinetic Power System (2026-12-25) — agent work complete
- Added 2 real placeable fluids + buckets (`standardFluid` via `CreateRegistrate`): **Volatile Electrolyte** (fiery amber-orange, light 6) and **Synthetic Fuel** (emerald-teal, light 4).
- Added non-oil fuel chain: `250 mB caustic_solution` + `250 mB hydrogen` + `1 #minecraft:coals` in a heated Create `Basin` (`Blaze Burner`) → `500 mB volatile_electrolyte` (`create:mixing`, `160` ticks).
- Added **`Reaction Vat`** (`modernindustry:reaction_vat`): open-topped multiblock pool connecting horizontally in any shape (`1×1`, `2×1`, `2×2`, `3×3`, up to configurable `25` blocks) with conditional `NORTH/SOUTH/EAST/WEST` exterior walls, shared dual tanks (`4000 mB`/block for Volatile Electrolyte + Synthetic Fuel), fluid preservation on merge/split, `Blaze Burner` / passive heat detection underneath (`NONE`/`PASSIVE`/`KINDLED`/`SEETHING`), and real Create `Encased Fan` air/Snow/Ice cooling detection (`AIR`/`CHILLED`/`FROST`, allowing airflow through snow/ice chilling baffles and over snow/ice floors) condensing Volatile Electrolyte 1:1 into Synthetic Fuel.
- Added **`Industrial Turbine`** (`modernindustry:industrial_turbine`): big factory kinetic generator bolted onto any exterior wall of a `Reaction Vat`; dynamically scales SU & RPM via `GeneratingKineticBlockEntity` (`1024 SU @ 32 RPM` cold 1×1 up to `4096 SU @ 64 RPM` kindled+frost per tile, capped `16,384 SU`/turbine, multi-turbine pools divide fairly).
- Added **`Fuel Engine`** (`modernindustry:fuel_engine`): compact standalone generator (`1024 SU @ 32 RPM` on Synthetic Fuel, `1 mB / 4 ticks` = 200s/bucket; emergency `Hydrogen` buffer `256 SU @ 16 RPM` at `2 mB/tick`, verified strictly below brine electrolysis cost — zero perpetual motion).
- Extracted shared NeoForge `IClientFluidTypeExtensions` `FluidBoxRenderer` (zero Catnip fluid-helper dependency; Create `6.0.4`–`6.0.10+` compatible). Added Create-harmonized textures, multipart/orthogonal models, `turbine_rotor` & `fuel_engine_flywheel` partials, 3 client renderers, `VatCoolingCategory` JEI category, 3 Ponder scenes (`reaction_vat`, `industrial_turbine`, `fuel_engine`), loot tables, pickaxe tags, crafting recipes, config sections + clamping, and `PowerGameTests`.
- Verification: `runData` PASS (329 cached files, 27 written), `build` PASS (`build/libs/modernindustry-0.1.0.jar`, 488K), `runGameTestServer` **39/39 required tests passed** (`1.959 s`), dedicated `runServer` PASS (`Done (0.448s)!`, 2845 recipes / 2527 advancements, zero client-class errors), Create `6.0.10` / Ponder `1.0.82` import check PASS (60 imports, `Missing: []`). Human `runClient` checks added to `HUMAN_QA.md`.

## True Create Contraption Overhaul (2026-12-25) — agent work complete
- Refactored all 5 machines from self-contained blocks into **overhead Create contraption actors** mounted **2 blocks above** real Create workspaces (1 open air block in between, zero hidden item slots on any machine):
  - **Hydraulic Press:** uses Create's `BeltProcessingBehaviour` over `Belt`/`Depot` (refined plates + Oxygen dry refining in place) AND `Basin` (2× `#modernindustry:refined_plates` + Water → `gear_blank`); keeps only a 1000 mB rear glass pressure cylinder (Water/Oxygen) and plunges a continuous piston + hazard ram down onto the workspace.
  - **Electrorefining Cell (Dipping Hoist):** zero slots, zero tanks; lowers an animated iron chain + copper cage cradle holding the actual crushed raw ore right down into the `Basin` fluid (Water 1× / Caustic 2× + double copper sulfate), swaps to the gleaming refined ingot at 70%, and hoists it back up.
  - **Electrolyzer:** zero slots, zero water tank; twin copper/iron electrode rods extend straight down into the `Basin` below, bubbling water/brine; gases route `UP` into 2 overhead brass manifold tanks (4000 mB each), caustic stays in the `Basin` output tank.
  - **Centrifuge:** zero slots, zero tanks; lowers a tall central spindle + perforated 4-blade brass/iron rotor basket into the `Basin`, spinning proportionally to `|speed|` to separate copper nuggets/salt + water.
  - **Precision Assembler:** zero slots; brass rail carriage glides overhead while telescoping a welding piston straight into the `Basin` below (hydrogen accepted from either its 1000 mB side glass vial OR the Basin).
- Expanded `getRenderBoundingBox` to reach 2 blocks below so extended pistons/chains/electrodes/rotors never frustum-cull. Kept self-contained NeoForge `IClientFluidTypeExtensions` fluid rendering (Create `6.0.4`–`6.0.10+` compatible; zero Catnip fluid helper dependency).
- Rebuilt all 5 Ponder scenes (`y=1` Basin/Depot, `y=2` open air, `y=3` actor, `y=4` pipe) and updated `ModLanguageProvider`.
- Verification: `runData` PASS, `build` PASS (`build/libs/modernindustry-0.1.0.jar`), `runGameTestServer` **33/33 required tests passed** (testing real Create `Depot` and `Basin` integration). Human `runClient` checks updated in `HUMAN_QA.md`.

## Create-Native Redesign (R0–R6, 2026-12-25) — superseded by Contraption Overhaul above
- Approved decisions: breaking ID/layout changes allowed; Hydraulic Press reframed as fluid-powered heavy forging press (plain iron/copper sheet duplicates removed); `industry_core` promoted to Create `sequenced_assembly` intermediate; compact real consumers added for Oxygen, Chlorine, and Caustic Solution (no new ore gen/oil); building set shifted to muted Create-aligned industrial palette. Dependency versions unchanged (`mod_version` stays `0.1.0`).
- **R0 (API audit + foundation fixes):** verified pinned Create 6.0.4-73 / Flywheel 1.0.2 / Ponder 1.0.52 APIs (`KineticBlockEntityRenderer`, `BasicFluidRenderer`, `AllGuiTextures`, `AnimatedKinetics`, `GuiGameElement`, `FluidTankBlockEntity` NBT, `SequencedAssemblyItem`) into `docs/API-NOTES.md`. Synced `CanProgress` and replaced per-tick `sendData()` with change + 20-tick periodic sync + client-side interpolation. Unified simulation, sound and renderer behind `isActivelyProcessing()` (includes `getWorkRate() > 0`) and `MachineStatus`. Added `setPonderPreview` / `clearPonderPreview` hooks so Ponder animations play live.
- **R1 (Ports, wrench, goggles):** enforced strictly orthogonal `FACING` and `HORIZONTAL_AXIS` (`IndustrialMachineBlock`). Electrolyzer viewing chamber faces outward while its rear port (`getWaterPortDirection`) snaps to adjacent fluid tanks; `UP` exposes gas tanks 0/1 and `DOWN` exposes liquid tank 2. Centrifuge routes `UP`/rear to input tank and `DOWN` to output tanks. Wrench top/bottom rotates whole machine 90° CW; wrench side flips `FACING` 180° keeping shaft axis intact. Upgraded goggles with status, progress %, named item slots (`Plate`/`Gear`/`Electron Tube`/`Salt`) and labeled tank roles.
- **R2 (Machine roles, chemistry & Create tiers):** moved all 5 machine crafting recipes into `ModRecipeProvider` using Andesite/Copper/Brass casings + Create parts (removed `redstone_block` and deleted duplicate manual JSONs). Hydraulic Press now requires pressurized Water (refined plates, 2x `#modernindustry:refined_plates` -> gear blank) or Oxygen (iron/copper ingot -> refined ingot). Electrorefining gives 1x base with Water and config-scaled 2x + double copper sulfate with Caustic Solution. Centrifuge adds Caustic Solution -> Salt + Water recovery. Precision Assembler gates slot 0 on `modernindustry:refined_plates`. Added `incomplete_industry_core` (`SequencedAssemblyItem`) and `sequenced_assembly/industry_core` (250 mB Chlorine filling + refined copper plate deploy + press -> `industry_core`), consumed by `industrial_casing` and bulk 8x indicator lamp recipes.
- **R3 (3D silhouettes, real shafts & world-lit renderers):** added `noOcclusion()` to all 5 machines; replaced `_a/_b` solid cubes + exterior decals with single orthogonal multi-element models in `ModBlockStateProvider` (cutout glass chambers, open press gantry, busbar refining arch, louvered centrifuge drum, brass 3-pad assembler bench + hydrogen vial). Added `shaft_stub.json` in `src/main/resources` referencing `create:block/axis`/`axis_top` directly; `IndustrialMachinePartRenderer` renders real rotating Create-matched shafts via `KineticBlockEntityRenderer`, real world light (`LevelRenderer.getLightColor`, no `FULLBRIGHT`/`disableDiffuse()` hack), internal fluids via `BasicFluidRenderer.renderFluidBox`, and live flat items on pads/baths/anvils.
- **R4 (Create-cohesive textures):** regenerated 41 block, 9 item, and 10 fluid textures anchored to Create's sampled casing tones (verified in contact sheets + 3×3 tiling previews): added `machine_iron`, `machine_copper`, `machine_brass`, binary-alpha `chamber_glass`; removed per-tile borders from concretes for seamless tiling; cleaned corrugated steel, hazard trim, I-beam, catwalk grating, industrial casing, lamps; removed stray ingot pixels; turned plates into tilted Create-style sheets; gave `gear_blank`, `industrial_component`, `industry_core`, and `incomplete_industry_core` distinct silhouettes; switched fluids to smooth semi-translucent textures.
- **R5 (JEI & Ponder):** upgraded JEI categories (`AbstractIndustrialCategory` + `AnimatedMachineDrawable`) with `AllGuiTextures.JEI_SLOT`/`JEI_ARROW`/`JEI_SHADOW`, live 3D animated machine previews, processing time @ 16 RPM, and SU/RPM labels. Rebuilt all 5 Ponder scenes with orthogonal motor/tank placement, filled `FluidTankBlockEntity` tanks, live `setPonderPreview` animations, and updated `ModLanguageProvider` keys.
- **R6 (Verification):**
  - `./gradlew runData --offline` -> BUILD SUCCESSFUL.
  - `./gradlew build --offline` -> BUILD SUCCESSFUL (`build/libs/modernindustry-0.1.0.jar`, 387K).
  - `./gradlew runGameTestServer --offline` -> **37/37 required tests passed** (isolated `configPause` and `configToggle` batches so parallel tests never collide on global `ModConfig`).
  - Dedicated `./gradlew runServer --offline` -> `Done (0.736s)!`, 2841 recipes / 2524 advancements loaded, zero `RuntimeDistCleaner` / `NoClassDefFoundError` errors.
  - **2026-12-25 Create 6.0.10 crash fix:** live modpack (`create-1.21.1-6.0.10.jar` / Ponder `1.0.82`) crashed with `NoClassDefFoundError: net/createmod/catnip/render/BasicFluidRenderer` (in Ponder and in-world Electrorefining Cell rendering). Replaced `BasicFluidRenderer` in `IndustrialMachinePartRenderer.renderFluid` with self-contained NeoForge `IClientFluidTypeExtensions` rendering (no Catnip fluid helper dependency); checked all remaining Create/Catnip/Flywheel/Registrate imports against `6.0.10` jar (all present). Re-ran `./gradlew build --offline` (PASS) and `./gradlew runGameTestServer --offline` (37/37 PASS).
  - Live `runClient` visual sign-off items added to `HUMAN_QA.md`.

## Independent verification follow-up (pre-redesign, 2026-12-24)
- Re-ran `runData` (287 files), `build`, and `runGameTestServer` successfully.
  All 34 required GameTests passed.
- Source review found a possible visual mismatch when a partly processed
  machine is paused by blocked outputs or a zero speed multiplier. The renderer
  checks shaft speed and saved progress, but does not check whether work can
  advance. The sound loop also does not check for a zero work rate. This was
  identified from source and has not been reproduced in the client.
- Client visual sign-off remains in `HUMAN_QA.md`. No dependency versions or
  gameplay code were changed during this verification.

## Verification re-run (2026-12-24, Phase 8 agent work complete)
- `./gradlew build` -> BUILD SUCCESSFUL (`build/libs/modernindustry-0.1.0.jar`).
- `./gradlew runData` -> BUILD SUCCESSFUL (38 blockstates, 90 block models, 38 generated item models + 8 manual item models, 38 advancements incl. 33 recipe advancements, 50 recipes; 287 generated files; `.cache` removed).
- `./gradlew runGameTestServer` -> BUILD SUCCESSFUL, all 34 required tests passed (29 existing + 5 Phase 8: asset integrity, 55-texture inventory, facing states/placement/wrench, electrolyzer tank snap, recipe/advancement counts).
- `./gradlew runServer` (dedicated) -> reached `Done (0.437s)!`, 2832 recipes / 2514 advancements loaded, no `RuntimeDistCleaner`/client class errors or modernindustry exceptions.
- **Live client run (user-authorized 2026-12-24, X11/OpenGL desktop, 1600×900):** launched `./gradlew runClient`, created a creative test world and visually verified: creative tab icon + all item/machine/building/lamp textures, no missing/purple-black assets; building-set tiling and lamp lit/unlit contrast; machine fronts/shaft collars across orientations and wrench top-face axis swap; JEI Hydraulic Press category (new machine icon, blank background, arrow, processing time, 3 pages); advancement tab icon/tree; all 5 Ponder scenes opened/played with localized titles, 4 text pages and no script errors; in-world processing/rest animations for Press head, Electrolyzer bubbles (moved above top, cyan-tinted lamp texture), Electrorefining electrodes, Centrifuge rotor and Assembler arm. Found and fixed partial models rendering black (`light=0` in BER path → white color + `disableDiffuse()` + fullbright fallback) and front partials hidden behind collars (`z=17.6`). Screenshots saved to `/tmp/opencode/phase8-screenshots/`.
- Remaining client-only visual checks for human sign-off: virtual fluid still/flow rendering inside tanks/pipes, mid-progress 0 RPM/overstress stall pose, and general sign-off; release tag `v0.1.0` pending HUMAN checks. `mod_version` stays `0.1.0` (not bumped).

| Phase | State |
|---|---|
| 0 Foundation | build passed 2026-12-23 (mods.toml placeholder expansion fixed 2026-12-24); [HUMAN] runClient pending |
| 1 Machine framework | agent-complete 2026-12-24: build passes, 4/4 GameTests pass; [HUMAN] checks pending |
| 2A Gases + Electrolyzer | agent-complete 2026-12-24: build passes, GameTests pass; [HUMAN] checks pending |
| 2B Electrorefining | agent-complete 2026-12-24: build passes, GameTests pass; [HUMAN] checks pending |
| 3 Modern processing | agent-complete 2026-12-24: build passes, 5/5 Phase 3 GameTests pass; [HUMAN] checks pending |
| 4 Building set | agent-complete 2026-12-24: runData + build pass, 2/2 Phase 4 GameTests pass; [HUMAN] checks pending |
| 5 Balance + compat | agent-complete 2026-12-24: build + runData pass, 3/3 Phase 5 GameTests pass; [HUMAN] survival pass pending |
| 6 Polish + release | agent-complete 2026-12-24: runData + build + 29/29 GameTests + dedicated server start pass; [HUMAN] checks & tag v0.1.0 pending |
| 7 Post-release maintenance | agent-side triage complete 2026-12-24 (`docs/POST_RELEASE.md`); full release blocked on Phase 6 HUMAN sign-off / v0.1.0 tag |
| 8 Visual upgrade | agent-complete 2026-12-24: all 55 textures replaced/added, facing + 2-model machine blockstates/models, 5 client-only partial-model renderers, 5 scripted Ponder scenes (4 text pages), 34/34 GameTests + dedicated server start pass; live runClient spot-check passed (models/textures/animations/Ponder/JEI/advancements; screenshots in `/tmp/opencode/phase8-screenshots/`); [HUMAN] fluid-in-tank + stall visuals and final sign-off pending |

## Phase 8 summary (2026-12-24)
- Visual-only: block/item/fluid/recipe IDs, BE NBT, config keys, recipe/advancement counts and gameplay balance unchanged; dependency versions unchanged; `mod_version` stays `0.1.0`.
- Textures (`docs/ART_STYLE.md`): deterministic 16×16 generator replaced/added all 55 inventory files (37 block incl. 5×front/side/top + `shaft_collar` + 5 lamp off/on pairs, 8 item incl. own `industry_core`, 10 fluid still/flow). Lamps use painted on/off contrast (no emissive render types).
- Facing + models: `IndustrialMachineBlock` now defines default-north `FACING` and sets it opposite player horizontal direction on placement; `ElectrolyzerBlock` keeps its `HORIZONTAL_FACING` alias (same property) and electrode snap semantics. `ModBlocks` lost the misleading `horizontalAxisBlockProvider` calls/import; `ModBlockStateProvider` is the single owner of 5 machine blockstates (8 axis/facing variants), 10 multi-texture models with shaft collars on both axis ends, 5 machine item models and 5 partial models. Manual machine blockstates/models/item models removed; `industry_core` manual model now uses `modernindustry:item/industry_core`.
- Renderers: `com.zet.modernindustry.client.render` adds `ModPartialModels`, `IndustrialMachinePartRenderer` (extends Create `SafeBlockEntityRenderer`) and 5 concrete renderers registered via `EntityRenderersEvent.RegisterRenderers` under `Dist.CLIENT`; animations driven by synced `getWorkProgress()`/`getSpeed()`/`isOverStressed()`, rest pose when idle/0 RPM/overstressed. Front partials extend to `z=17.6` (in front of shaft collars); Electrolyzer bubbles sit above the top casing using `white_indicator_lamp_on` tinted cyan; base renderer applies white color + `disableDiffuse()` and a fullbright fallback when the BER light parameter is 0 (found in live client run).
- Ponder: all 5 scenes upgraded to scripted `CreateSceneBuilder` scenes (motor + machine, item/fluid input, speed/rotation/particle processing highlight, item output) with 4 text pages each; lang keys `text_1..4` updated in `ModLanguageProvider`; schematics kept unchanged (no layout change needed).
- Tests: `Phase8GameTests` (5 tests) validate every blockstate/item/partial model reference and texture, 55-texture decode/dimensions/colour counts/lamp brightness/catwalk cutout, 8-state round-trip + placement/wrench/shaft-axis preference/electrolyzer tank snap, and unchanged 50 recipes / 5 gameplay advancements (38 total incl. recipe advancements); existing 29 tests stay green.
- Verification: `./gradlew runData` (287 files), `./gradlew build`, `./gradlew runGameTestServer` (34/34), dedicated `./gradlew runServer` (`Done (0.447s)!`, 2832 recipes / 2514 advancements, no client class loading). No fallback needed.

## Phase 7 summary (2026-12-24, agent-side triage)
- Prerequisite check: Phase 6 HUMAN checks all unchecked and `v0.1.0` tag not created (workspace not a git repo); no player reports supplied. Phase 7 full release remains blocked on those, so no speculative version/code changes made.
- Reviewed `run/crash-reports/crash-2026-12-24_03.18.16-fml.txt`: historical dev failure (`${mod_id}` not expanded in `neoforge.mods.toml`), already fixed in Phase 1; current servers load cleanly.
- Created `docs/POST_RELEASE.md`: crash log review, issue triage table with severity/status/reproduction/expected/owner for all open items (HUMAN-V010-01, COMPAT-TFMG-01, KNOWN-ADV-01, KNOWN-ART-01, KNOWN-BAL-01, KNOWN-CONTENT-01, KNOWN-TEST-01), compatibility/migration check (no saved-state/config changes → no migration), patch release decision, verification.
- No code fixes/regression test changes needed this pass; existing 29 GameTests cover machine/recipe behaviour. Updated `CHANGELOG.md` (Unreleased triage section), `RELEASE.md` (known issues / post-release status), `phases/phase-7-post-release.md` agent checkboxes, `HUMAN_QA.md`.
- Verification: `runData` 262 generated files, `build` passes (`modernindustry-0.1.0.jar`), `runGameTestServer` 29/29 tests pass, dedicated `runServer` re-run reached `Done (0.412s)!` with 2832 recipes / 2514 advancements, no TFMG / no client class errors; dependency versions unchanged.

## Phase 6 summary (2026-12-24)
- Ponder scenes for all five machines: existing Electrolyzer + Electrorefining Cell plus new Hydraulic Press, Centrifuge and Precision Assembler scenes (schematics in `assets/modernindustry/ponder/*.nbt`, lang keys `modernindustry.ponder.*`).
- Machine sounds: `IndustrialMachineBlockEntity` plays periodic server-side sounds while processing (level `playSound`), with per-machine vanilla SoundEvents (press PISTON_EXTEND, electrolyzer BUBBLE_COLUMN_UPWARDS_AMBIENT, electrorefining BUBBLE_COLUMN_BUBBLE_POP, centrifuge GRINDSTONE_USE, assembler SMITHING_TABLE_USE) and config `machine.soundVolume` (default 0.5, range 0–2, clamped via `ModConfig.clampSoundVolume`).
- Advancements via new datagen `ModAdvancements` (NeoForge `AdvancementProvider`): root (tick trigger), `first_gas` (Electrolyzer proxy, since virtual gases have no item/bucket), `first_refined_ingot` (either refined ingot), `first_component`, `obtain_hazard_trim`; vanilla triggers only; lang keys in `ModLanguageProvider`.
- Release artifacts: `LICENSE` (MIT), `CHANGELOG.md`, `RELEASE.md`, updated `README.md`; `gradle.properties` stays version `0.1.0`; jar `build/libs/modernindustry-0.1.0.jar`.
- GameTests (`Phase6GameTests`): all 5 advancements present in `ServerAdvancementManager`; `machine.soundVolume` bad values clamp + default value check.
- Dedicated server start verified (`./gradlew runServer` log `/tmp/opencode/runserver.log`): `Done (0.616s)!`, 2832 recipes / 2514 advancements, no `RuntimeDistCleaner`/client class errors; `run/eula.txt` used only for local dev smoke test (run/ gitignored).
- Verification: `./gradlew runData` -> BUILD SUCCESSFUL (262 generated files); `./gradlew build` -> BUILD SUCCESSFUL; `./gradlew runGameTestServer` -> 29/29 tests passed; dedicated server starts.

## Phase 5 summary (2026-12-24)
- `docs/BALANCE.md`: complete tables for all 12 machine/station recipes (inputs, outputs, time, stress) and all 38 crafting recipes, plus per-machine defaults, resource-loop audit, common tags, TFMG record and config surface.
- Resource loop audit: no free infinite loop found; water is neutral in the copper sulfate -> centrifuge loop (250 in / 250 out), salt/iron/gases are water/heat sinks, copper totals 2.111 ingots per crushed raw copper (flagged for human survival pass; config `copperIngotYield` can lower).
- Common `c:` tags wired via datagen `ModItemTagsProvider`: refined ingots in `c:ingots` + `c:ingots/refined_iron|copper`; refined plates in `c:plates`, `c:plates/iron|copper`, `c:plates/refined_iron|copper`; gear_blank in `c:gears`. Press recipes use `c:ingots/iron|copper|refined_iron|refined_copper` and `c:plates`; Precision Assembler uses `c:plates` + `c:gears`; old `modernindustry:plates` tag/file removed.
- TFMG compatibility skipped and recorded (no TFMG artifact/IDs verifiable in workspace; no unverified recipes added; future data-only recipes must use `neoforge:mod_loaded` condition for `tfmg`).
- Config: per-machine stress + time (`speedMultiplier`) existing paths preserved; added 11 recipe toggles under `recipes.*`; all runtime consumers clamped via `ModConfig.clamp*` / `effectiveSpeedMultiplier` / `effectiveStressImpact`; disabled recipes skipped by machine lookup and filtered from JEI; `ModConfig.isRecipeEnabled` wired in `ModRecipeTypes.find`, Electrolyzer selector and JEI plugin.
- GameTests (`Phase5GameTests`): common c: tags populated; bad config values clamp; recipe toggle disables and re-enables the Hydraulic Press copper sheet recipe.
- Verification: `./gradlew runData` -> BUILD SUCCESSFUL; `./gradlew build` -> BUILD SUCCESSFUL; `./gradlew runGameTestServer` -> 27/27 required tests passed; no recipe loading errors; starts without TFMG.

## Phase 4 summary (2026-12-24)
- Building set registered through one helper (`ModBuildingBlocks.family`) using CreateRegistrate:
  - Families (block + stairs + slab + wall): Corrugated Steel, Poured Concrete, Red/Yellow/Blue/Green Painted Concrete (6 families = 24 blocks).
  - Singles: Hazard Trim, Steel I-Beam (RotatedPillarBlock), Catwalk Grating, Industrial Casing (decorative only; does not reskin machines).
  - Redstone indicator lamps in 5 colours: Red/Green/Blue/Yellow/White Indicator Lamp (`RedstoneLampBlock`, light level 15 when lit, off/on textures).
- Datagen entry point added (`ModernIndustryDataGen` on mod bus; `runData` writes `src/generated/resources`): `ModBlockStateProvider`, `ModLanguageProvider`, `ModBlockTagsProvider`, `ModItemTagsProvider`, `ModLootTableProvider` + `ModBlockLoot`, `ModRecipeProvider`.
- Disabled Registrate's automatic datagen provider via `ModernIndustryRegistrate` subclass so our providers are the single source of generated output.
- Generated: 33 blockstates, 33 item models (+ block models/stair/slab/wall/pillar/lamp models), 33 recipes (all blocks; stairs/slabs/walls from base; dyes + Industrial Component used in lamps/casing), 33 loot tables (proper double-slab table), `mineable/pickaxe` + stairs/slabs/walls block tags + copied item shape tags, complete `en_us.json` lang (moved from manual `src/main/resources`; manual `mineable/pickaxe.json` removed to avoid collision).
- Textures: 16x16 placeholder PNGs for all new blocks/lamps (off/on) generated into `src/main/resources/assets/modernindustry/textures/block`.
- GameTests (`Phase4GameTests`): indicator lamp responds to redstone (LIT true/false), all 33 Phase4 blocks have loaded recipes + pickaxe tag.
- Note: generated `.cache` ignored in `.gitignore`; earlier manual resources remain for Phases 1-3 (no path collisions).
- Verification: `./gradlew runData` -> BUILD SUCCESSFUL; `./gradlew build` -> BUILD SUCCESSFUL; `./gradlew runGameTestServer` -> 24/24 tests passed.

## Phase 3 summary (2026-12-24)
- Items: Refined Iron Plate, Refined Copper Plate, Gear Blank, Industrial Component (models, placeholder textures, lang, creative tab).
- Hydraulic Press now has 2 input slots; recipes: refined iron/copper ingot -> refined iron/copper plate; 2 plates (tag `modernindustry:plates`, any mix including a stack of 2) -> gear blank.
- Framework: `isInputSlotValid(slot, stack)` filter hook (used by Precision Assembler fixed role slots), count-aware item ingredient matching/consumption (supports duplicate ingredients / stack counts), `ModRecipeTypes.find` falls back to `getAllRecipesFor` + `matches` because `RecipeManager#getRecipeFor` short-circuits on empty item input (needed for fluid-only machines).
- Centrifuge: 1 input fluid tank, 2 item output slots, 2 fluid output tanks; recipe 500 mB copper sulfate solution -> 1 `create:copper_nugget` + 250 mB water; config stress/speed; JEI category.
- Precision Assembler: fixed slots slot0 = plate tag, slot1 = gear blank, slot2 = `create:electron_tube`; 1 hydrogen input tank; recipe + 250 mB hydrogen -> 1 Industrial Component; config stress/speed; JEI category.
- Resources: blockstates/models/textures for both blocks, item models/textures for 4 items, loot tables, pickaxe tags, crafting recipes, item tag `modernindustry:plates`, 5 new processing recipes.
- GameTests: `ModernProcessingGameTests` — refined iron plate, refined copper plate, gear blank from 2 plates, centrifuge copper sulfate separation, precision assembler industrial component (also validates fixed slot rejection and routing).
- Verification: `./gradlew build` -> BUILD SUCCESSFUL; `./gradlew runGameTestServer` -> 22/22 required tests passed.
- Industrial Component has no consumer recipe yet; Phase 3 notes its use (lamp/machine casing) arrives in Phase 4.

## Phase 2 summary (2026-12-24)
- Fluids (`ModFluids`, virtual fluids with still/flow textures): hydrogen (pale blue), oxygen (cyan), chlorine (yellow-green) density <= 0 and `modernindustry:gas`-tagged; caustic solution and copper sulfate solution regular non-gas virtual fluids. Lang entries for all.
- Salt item + Create heated mixing recipe (`data/modernindustry/recipe/salt.json`: 1000 mB water, heated -> 1 salt); model/texture/lang/creative tab.
- Electrolyzer (`block`, `BE`, `ElectrolyzerRecipe`): horizontal shaft axis + `facing` electrode face; placement snaps face to adjacent fluid capability; drains water from adjacent tank through `Capabilities.FluidHandler.BLOCK`; 1 salt input slot; 3 output tanks (2 gas + 1 liquid) with gas/liquid output filter hook; recipe priority picks brine when salt is present; goggle warnings for no tank / no water; config stress/speed.
- Electrolyzer recipes: 1000 water -> 1000 hydrogen + 500 oxygen (100 work); 1000 water + 1 salt -> 500 chlorine + 500 hydrogen + 500 caustic solution (160 work). JEI category/plugin wired.
- Electrorefining Cell (`block`, `BE`, `ElectrorefiningRecipe`): 1 item input (crushed raw ore), 1 water input tank, 1 item output, 1 byproduct output tank; config-driven yields (default 2 refined ingots vs 1 from smelting) and copper sulfate amount (500 mB); recipes for `create:crushed_raw_iron` -> refined iron ingot, `create:crushed_raw_copper` -> refined copper ingot + copper sulfate solution; JEI category/plugin wired.
- Refined Iron/Copper Ingot items with brushed-metal placeholder textures, models, lang, creative tab.
- Framework additions: `isOutputTankAllowed` (per-tank recipe output filter), `getEffectiveItemResults`/`getEffectiveFluidResults` hooks (config-driven yields), `getOutputTank(int)` accessor; recipe serializer makes `ingredients`/`results` optional (empty) for fluid-only recipes.
- Create tank/pipe compatibility: GameTest verifies hydrogen drains from electrolyzer output capability into a Create FluidTank capability; gases are normal NeoForge fluids (virtual), so Create pipes/pumps/tanks work without custom transport.
- Ponder placeholder scenes added for Electrolyzer and Electrorefining Cell (2026-12-24 follow-up): `ModernIndustryPonderPlugin` registered in client setup (`ModernIndustryClient`), scenes in `client/ponder/`, schematics `assets/modernindustry/ponder/{electrolyzer,electrorefining_cell}.nbt`, lang keys `modernindustry.ponder.*`. Full scene pass deferred to Phase 5/6. Placement ghost is optional per Phase 2A and replaced by placement snap + goggle tooltip.
- Electrolyzer goggle warning keys (`tooltip.electrolyzer.no_tank` / `no_water`) extracted into `getTankWarningKey()` and covered by GameTests (headless, no client tooltip classes).
- Electrorefining JEI category now displays the configured yields/byproduct amounts (shared `configuredItemResults` / `configuredFluidResults`) instead of base recipe counts.
- Verification: `./gradlew build` -> BUILD SUCCESSFUL; `./gradlew runGameTestServer` -> 17/17 required tests passed (4 Phase 1, 9 Phase 2A, 4 Phase 2B).

## Phase 1 summary (2026-12-24)
- Fixed compile error; existing recipe stack was removed because it extended Create's `ProcessingRecipe` (forbidden by API-NOTES).
- Framework: `IndustrialMachineBlock` now extends `HorizontalAxisKineticBlock`; `IndustrialMachineBlockEntity` supports configurable item slots and any number of input/output fluid tanks, speed-scaled progress, 0 RPM/overstress stall, output-full protection, NBT save/sync of progress and inventories, goggles.
- Recipe base is a plain `Recipe<RecipeInput>` with own `MapCodec`/`StreamCodec` using NeoForge `SizedFluidIngredient`.
- Hydraulic Press replaces the throwaway Test Press: block/BE/recipe, placeholder model+texture, lang, loot table, pickaxe tag, crafting recipe, 2 press recipes, config values, JEI category base + Hydraulic Press category/plugin.
- Test recipes: iron ingot -> `create:iron_sheet`, copper ingot -> `create:copper_sheet` (vanilla 1.21.1 has no iron/copper pressure plate items).
- Added `docs/FRAMEWORK.md`; added 4 GameTests + `data/modernindustry/structure/empty.nbt`.
- Build fix found while running GameTests: `neoforge.mods.toml` `${...}` placeholders are now expanded in `processResources`, and the `gameTestServer` run has `type = 'gameTestServer'`.

## Blocked

No remaining blocker for the five fixes or Foundry integration. Release sign-off is separate.

## Next task

Exercise a fully piped plant with a fan-cooled return line, measure performance at factory scale and check the remaining [subjective visual and audio items](HUMAN_QA.md).
