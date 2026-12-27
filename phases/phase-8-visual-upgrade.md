# Phase 8: Visual upgrade

## Prerequisites
- Review `STATUS.md`, `HUMAN_QA.md`, and `docs/POST_RELEASE.md` (especially
  `KNOWN-ART-01`); any visual findings from Phase 7 are inputs to this phase.
- This phase is **visual-only**: block/item/fluid/recipe IDs, block entity NBT,
  config keys and gameplay balance must not change. Dependency versions stay
  unchanged.
- All existing GameTests (29) must stay green throughout. If the phase is run
  before v0.1.0 is tagged, treat it as part of the next release rather than
  rewriting the 0.1.0 release notes.

## Goal
Replace placeholder art and `cube_all` machine blocks with a coherent
industrial visual identity, readable processing feedback on every machine, and
Ponder scenes that actually demonstrate the machines — without changing
gameplay or save compatibility.

## Art direction (do first)
Write `docs/ART_STYLE.md` with the palette, rules and a texture inventory
table (current file -> status -> replacement):
- Palette: dark/mid/light/highlight steel greys, brass accent, hazard
  yellow + charcoal, concrete grey with shaded tints for red/yellow/blue/green
  painted concrete, off-white salt. Fluid hues: hydrogen pale blue, oxygen
  cyan, chlorine yellow-green, caustic solution seafoam, copper sulfate blue.
- Style: 16x16 pixel art, top-left light source, 2-4 tone shading per material,
  tileable block textures, clear silhouettes; no flat 1-3 colour fills (current
  `hydraulic_press` has 3 colours, `electrolyzer` 5, `gear_blank` 4).
- Inventory: 26 block textures (5 machines, 4 painted concretes, corrugated
  steel, poured concrete, hazard trim, I-beam end/side, catwalk grating,
  industrial casing, 5 lamp colours x off/on), 7 item textures + new
  `industry_core`, 5 fluid still/flow pairs. Mark every entry replaced or
  explicitly accepted; no leftover placeholder.

## Tasks
1. **Texture pass — machines and building set.** Replace all machine casing
   textures and add per-face textures needed by the new models (side, top,
   front/control panel, shaft collar). Rework corrugated steel, poured
   concrete, 4 painted concretes, hazard trim, steel I-beam end/side, catwalk
   grating (keep transparent cutout pixels), industrial casing. Rework 5 lamp
   off/on pairs: "on" must read clearly brighter than "off"; only add emissive
   render types if the pinned NeoForge/Create APIs support it cleanly, else
   achieve the look through texture contrast.
2. **Machine models + facing.**
   - Replace all five `cube_all` machine models with orientation-aware
     multi-texture models: shaft collar on both axis ends, casing sides,
     distinct front panel/controls.
   - Add horizontal `facing` to Hydraulic Press, Electrorefining Cell,
     Centrifuge and Precision Assembler (default: player horizontal facing on
     placement; preserve existing `axis` placement preference and wrench axis
     rotation). Electrolyzer already has `HORIZONTAL_FACING` for its electrode
     face — keep its placement/snap semantics and map that face to the model.
   - Generate machine blockstates/models through `ModBlockStateProvider` (or
     keep static files in `src/main/resources`; do not leave duplicate
     manual/generated paths). Remove or replace the now-misleading
     `horizontalAxisBlockProvider` calls in `ModBlocks` if datagen owns them.
   - Compatibility: old worlds load added `facing` as default state; no NBT,
     item, block or recipe IDs change. Fallback after two failed attempts:
     axis-symmetric multi-texture models without adding `facing`; record it.
3. **Machine animation renderers (client-only).**
   - Add partial models + block entity renderers for processing feedback:
     Hydraulic Press head moves with progress; Electrolyzer bubbles/electrode
     glow; Electrorefining Cell electrode activity; Centrifuge drum rotates;
     Precision Assembler arm/head moves.
   - Verify renderer/partial-model APIs against the pinned Create 6.0.4-73 /
     Flywheel 1.0.2 jars (`javap`/unzip) **before coding** and record findings
     in `docs/API-NOTES.md`.
   - All renderer classes live under `com.zet.modernindustry.client` and are
     registered from a client-only event; dedicated server must never load
     them. Drive animations from existing synced state (`getSpeed()`,
     progress/processing); idle or stalled (0 RPM/overstress) shows the rest
     pose.
   - Fallback after two failed attempts: static multi-part models only;
     document in `STATUS.md`/`docs/API-NOTES.md`.
4. **Items and fluids.**
   - Replace 7 item textures; give `industry_core` its own texture and item
     model (`modernindustry:item/industry_core`) instead of borrowing
     `minecraft:item/copper_ingot`. Refined iron vs copper ingots/plates must
     be clearly distinguishable; gear blank, industrial component and salt
     must read at GUI size.
   - Rework 5 fluid still/flow pairs for distinct, readable hues and flow.
     Do not change fluid IDs, gas density/tags or virtual-fluid setup.
5. **Ponder scene pass.** Replace the 5 placeholder scenes (currently 3 text
   pages each) with scripted scenes: kinetic source + machine, item/fluid
   input, processing highlight/animation, output; 3-5 text pages each with
   matching lang keys in `ModLanguageProvider`, updated schematics if the
   layout changes. Verify each scene instruction API against the pinned Ponder
   1.0.52 jar first and add to `docs/API-NOTES.md`; fallback if an API is
   unavailable: keep verified show/text instructions with clearer structure
   and highlights.
6. **UI, JEI and advancement visuals.** Creative tab icon uses the new
   `industry_core`; verify JEI category icons/backgrounds and advancement
   icons/background render cleanly with the new art (change only visuals; no
   trigger, recipe or category registration changes).
7. **Automated checks.** Add `Phase8GameTests`:
   - Classpath asset integrity: every generated blockstate/model JSON
     registered for our blocks exists, parses, and references existing
     textures/models; every expected texture PNG decodes with expected
     dimensions; no leftover missing references.
   - If `facing` was added: placement sets facing, blockstate round-trips and
     existing wrench/axis behaviour still passes.
   - Existing 29 GameTests, recipe IDs/counts and advancement count unchanged.
8. **Docs/verification.** Update `docs/ART_STYLE.md`, `docs/API-NOTES.md`,
   `STATUS.md`, `HUMAN_QA.md` (visual checks below), and an `Unreleased` entry
   in `CHANGELOG.md`. Do not bump `mod_version` unless the user approves a
   release.

## Cut / out of scope
- No new machines, items, recipes, fluids or gameplay/balance changes.
- No custom shaders/post-processing, no resource-pack framework, and no
  dependency version changes (Create/Flywheel/Ponder/NeoForge stay pinned).
- Emissive/glow rendering only if supported by the pinned APIs without new
  dependencies; otherwise painted brightness only.
- Full final-texture Ponder storyboards are limited to the five machines; no
  new Ponder topics for building blocks.

## Acceptance
- [x] [AGENT] `./gradlew runData`, `./gradlew build`, and
  `./gradlew runGameTestServer` pass: existing 29 tests plus new Phase 8
  asset/state tests pass; recipe and advancement counts unchanged.
- [x] [AGENT] Dedicated `./gradlew runServer` starts cleanly with no
  client-class loading errors.
- [x] [AGENT] Every texture in the `docs/ART_STYLE.md` inventory is replaced
  or explicitly accepted; all 5 machines use non-`cube_all`,
  orientation-aware models; `industry_core` has its own model/texture; docs
  updated and dependency versions unchanged.
- [ ] [HUMAN] runClient: no missing-texture/purple-black models or items;
  machine fronts/shafts orient correctly when placed, piped and wrenched;
  animations play only while processing and stop at 0 RPM/overstress.
- [ ] [HUMAN] runClient: blocks/items/lamps/fluids read well and tile; lamps
  visibly switch lit/unlit; all 5 Ponder scenes open and show input ->
  processing -> output without script errors; take new factory hall
  screenshots.
