# Dependency Audit

Audited: 2026 — against the working source in `../copycatsarches` (a shipped,
compiling mod), plus known Create 6 ecosystem facts.

> ✅ **Verified by real build 2026-12-23:** `./gradlew build` → BUILD
> SUCCESSFUL (Gradle 8.10.2 wrapper, JVM 21.0.13, ModDevGradle 1.0.21,
> NeoForge 21.1.172). All coordinates below were probed against their mavens
> and resolved by Gradle. Remaining human check: `./gradlew runClient`.

## Confirmed from code (high confidence)

| Dependency | Evidence | Implication |
|---|---|---|
| **NeoForge** (not Fabric/Forge) | `net.neoforged.fml.common.Mod`, `RegisterPayloadHandlersEvent`, `PayloadRegistrar`, `net.neoforged.bus.api.IEventBus` | Build with NeoForge MDK; networking via `registrar.playToServer(...)` pattern |
| **Create 6.x API** | `com.simibubi.create.foundation.data.CreateRegistrate`, `com.simibubi.create.foundation.item.ItemDescription`, `KineticStats`, `TooltipModifier` | These foundation classes exist only in Create 6 → MC 1.21.x line |
| **Catnip 0.x** | `net.createmod.catnip.lang.FontHelper` (`STANDARD_CREATE` palette) | Catnip package rename (`createmod.catnip`) is a Create 6 / 1.21 trait |
| **Registrate** | `com.tterrag.registrate.util.entry.BlockEntry` | Standard tterrag Registrate; bundle or depend per Create's transitive setup |
| **Copycats+ (optional)** | `com.copycatsplus.copycats.*` in the arches mod only | NOT a dependency of this mod; used only as a compatibility reference |

## Target version matrix

**User-confirmed 2026 (Phase 0 start): MC 1.21.1 / NeoForge 21.1.x / Create 6.x.**

| Component | Version | Notes |
|---|---|---|
| Minecraft | **1.21.1** ✅ user-confirmed | Set in `gradle.properties` |
| NeoForge | **21.1.172** (pinned, bump within 21.1.x freely) | `gradle.properties`; resolved + compiled ✅ 2026-12-23 |
| Create | **`com.simibubi.create:create-1.21.1:6.0.4-73:slim`** ✅ verified 2026-12-23 | Maven `https://maven.createmod.net`. Bare `6.0.4` does NOT exist — every 6.0.x build carries a `-NN` suffix (6.0.4 line ends at `-73`). Consumed as `:slim` + `transitive = false` per the official Create wiki add-on setup. |
| Catnip | **not a dependency** ✅ re-verified 2026-12-24 | Not in Create 6.0.4-73's POM; the Create slim AND full jars contain **zero** `net/createmod/catnip` entries. The catnip classes ship **inside the Ponder jar** (308 entries in `Ponder-NeoForge-1.21.1-1.0.52.jar`) — Ponder shades Catnip. Compile+runtime are covered by the existing Ponder declarations. Do not add Catnip separately. |
| Registrate | **`com.tterrag.registrate:Registrate:MC1.21-1.3.0+62`** ✅ verified 2026-12-23 | Hosted at `https://maven.ithundxr.dev/snapshots` (maven.tterrag.com only has ≤ MC1.20-1.3.11). Zero POM dependencies. Same version Create 6.0.4-73 embeds jar-in-jar. |
| Flywheel | **`dev.engine-room.flywheel:flywheel-neoforge[-api]-1.21.1:1.0.2`** ✅ verified 2026-12-23 | `flywheel-neoforge-api` compileOnly, `flywheel-neoforge` runtimeOnly. Version matches Create's embedded jar-in-jar. Required by Create's mods.toml (`[1.0.0,2.0)`, CLIENT side). |
| Ponder | **`net.createmod.ponder:Ponder-NeoForge-1.21.1:1.0.52`** ✅ verified 2026-12-23 | Required by Create's mods.toml (`[0.8,)`). Version matches Create's embedded jar-in-jar. (Newer Create versions switch to `ponder-neoforge:<ver>+mc<mc>` coordinates — not applicable to 6.0.4.) |
| JEI | **`mezz.jei:jei-1.21.1-neoforge:19.21.0.247`** ✅ verified 2026-12-23 | `https://maven.blamejared.com` (dvs1.progwml6.com 404s for this artifact). Dev-only: compileOnly + runtimeOnly. Create 6.0.x NeoForge integrates JEI (no EMI). |
| ForgeConfigAPIPort | **vendored `libs/ForgeConfigAPIPort-v21.1.3-1.21.1-NeoForge.jar`** ✅ 2026-12-23 | Ponder-Common 1.0.52 declares it at runtime scope (config-screen bridge). Upstream maven `maven.fuzs.com` unreachable from this network → excluded from Ponder's graph and the exact Modrinth build (v21.1.3-1.21.1-NeoForge) vendored as a `files()` runtimeOnly dep. |

### Why `:slim` + explicit libs

The plain `create-1.21.1-6.0.4-73.jar` embeds Flywheel 1.0.2, Registrate
MC1.21-1.3.0+62 and Ponder 1.0.52 via `META-INF/jarjar` (verified by unzip).
The `:slim` classifier jar contains **no** embedded jars (verified: 0
jarjar entries), so declaring the three libs explicitly avoids duplicate-mod
loading at runtime. This is exactly the setup published on the Create wiki
("Depending on Create", NeoForge 1.21.1), adjusted for 6.0.4-era coordinates.
Create's POM runtime deps (FTB chunks/teams/library, Journeymap + SNAPSHOT
journeymap-api, Vanillin, Curios, Architectury) are optional-integration mods
and are cut by `transitive = false`.

## Maven/repos (wired in `build.gradle` as of Phase 0)

- Create maven: `https://maven.createmod.net` ✅ (Create, Ponder, Flywheel)
- Registrate maven: `https://maven.ithundxr.dev/snapshots` ✅ (tterrag's own
  maven only hosts Registrate ≤ MC1.20-1.3.11 — do not use it for 1.21)
- JEI maven: `https://maven.blamejared.com` ✅ (dev-only)
- Copycats+ maven only if adding compatibility later.
- Create declared `compileOnly` + dev `runtimeOnly` (`:slim`,
  `transitive = false`) in Gradle, and as a required `[6.0.0,)` dependency in
  `neoforge.mods.toml`. ✅ No annotation processor exists for Create — the
  previous `annotationProcessor` line was removed.

## Phase 0 build-verification log

- 2026-12-23: Gradle wrapper generated from the official `v8.10.2` tag
  (jar integrity checked, `./gradlew --version` OK: Gradle 8.10.2 / JVM
  21.0.13.1).
- 2026-12-23: First `./gradlew build` failed on
  `com.simibubi:create-neoforge:6.0.4` — coordinate does not exist. Full
  dependency audit done against maven.createmod.net (see table above).
- 2026-12-23: **`./gradlew build` → BUILD SUCCESSFUL** (22s incremental;
  NeoForge compile of 5364 sources + `:compileJava` all green). Log:
  `/tmp/opencode/build-attempt2.log` (attempt 1: `build-attempt1.log`).
- Still pending (human): `./gradlew runClient` — agent workspace is headless
  (no `$DISPLAY`, no Xvfb), so the client launch must be verified on the
  user's machine.

## Phase 1 verification log

- 2026-12-23: Offline Gradle 8.10.2 `build` reached `compileJava` and failed
  with 12 errors. Missing `ModBlocks` and `ModBlockEntities` plus API/type
  mismatches in the machine classes prevent compilation. Cached Minecraft
  artifacts resolved successfully. No dependency versions were changed.
- `runClient` and in-game acceptance checks remain unverified because the
  current sources do not compile.
- Subsequent offline build after new block and entity registries appeared:
  `compileJava` failed with 2 errors, both missing the `ModernIndustry` import
  in `IndustrialMachineBlockEntity`. No dependency versions changed.
- 2026-12-24: Fixed compile error, then completed Phase 1 (Hydraulic Press,
  plain-Recipe framework, JEI, resources, docs). No dependency versions
  changed. `./gradlew build` -> BUILD SUCCESSFUL (offline after initial
  DevLaunch 1.0.1 download). `./gradlew runGameTestServer` -> 4/4 required
  tests passed.
- 2026-12-24 build config fixes: `processResources` now expands
  `${mod_id}`/`${mod_name}`/`${mod_version}`/`${mod_license}`/`${mod_authors}`
  in `META-INF/neoforge.mods.toml` (dev runs previously failed on literal
  placeholders); `gameTestServer` run sets `type = 'gameTestServer'`
  (ModDevGradle 1.0.21 has no `gameTestServer()` helper).

## Phase 2 verification log

- 2026-12-24: Phase 2A + 2B implemented; no dependency versions changed.
  `./gradlew build` -> BUILD SUCCESSFUL. `./gradlew runGameTestServer` ->
  17/17 required tests passed (4 Phase 1, 9 Phase 2A, 4 Phase 2B); no recipe
  parse errors.
- 2026-12-24 gas transport compat check: gases are NeoForge virtual fluids
  (`CreateRegistrate.virtualFluid`) tagged `modernindustry:gas`; GameTest
  `electrolyzergametests.hydrogenMovesIntoCreateTank` drains hydrogen from the
  Electrolyzer output capability and fills a Create `fluids` tank
  (`create:fluid_tank`) via `Capabilities.FluidHandler.BLOCK`, storing 1000 mB.
  Create tanks/pipes therefore accept our gases as standard fluids; no custom
  transport or pressurized tank is needed.

## Phase 3 verification log

- 2026-12-24: Phase 3 implemented; no dependency versions changed.
  `./gradlew build` -> BUILD SUCCESSFUL. `./gradlew runGameTestServer` ->
  22/22 required tests passed (4 Phase 1, 9 Phase 2A, 4 Phase 2B, 5 Phase 3);
  no recipe parse errors.

## Phase 4 verification log

- 2026-12-24: Phase 4 building set implemented; no dependency versions changed.
  `./gradlew runData` -> BUILD SUCCESSFUL (248 generated files into
  `src/generated/resources`); `./gradlew build` -> BUILD SUCCESSFUL;
  `./gradlew runGameTestServer` -> 24/24 required tests passed (4 Phase 1,
  9 Phase 2A, 4 Phase 2B, 5 Phase 3, 2 Phase 4).

## Phase 5 verification log

- 2026-12-24: Phase 5 balance + compatibility implemented; no dependency
  versions changed. `./gradlew runData` -> BUILD SUCCESSFUL (9 new
  `data/c/tags/item/*` common tag files); `./gradlew build` -> BUILD
  SUCCESSFUL; `./gradlew runGameTestServer` -> 27/27 required tests passed.
  TFMG compatibility skipped: no verifiable TFMG artifact/IDs in workspace
  (recorded in `docs/BALANCE.md`).

## Phase 6 verification log

- 2026-12-24: Phase 6 polish + release implemented; no dependency versions
  changed. `./gradlew runData` -> BUILD SUCCESSFUL (262 generated files,
  including 5 advancements); `./gradlew build` -> BUILD SUCCESSFUL
  (`modernindustry-0.1.0.jar`); `./gradlew runGameTestServer` -> 29/29
  required tests passed; dedicated `./gradlew runServer` started
  (`Done (0.616s)!`, 2832 recipes, 2514 advancements, no client class errors).

## Hard rules for agents

1. **NeoForge-only.** Never add Fabric APIs, `net.fabricmc` imports, or
   multi-loader abstractions (Sinytra/Architectury) without explicit request.
2. **Create API from `com.simibubi.create.foundation.*`.** Prefer Create's
   own abstractions (fluid handlers, kinetic sources, `AllFilterSlots`,
   configurables) over reinventing them.
3. **No FE/energy API.** This mod runs on Create kinetics only.
4. Every version decision gets recorded back into this file with the date
   it was verified.
