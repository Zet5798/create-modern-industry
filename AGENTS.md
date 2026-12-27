# AGENTS.md — Create: Modern Industry

## Read First (in order)
1. `STATUS.md` — current state and recent verification output
2. `docs/API-NOTES.md` — verified Create `6.0.4–6.0.10` / NeoForge `21.1.172` APIs (do not re-research)
3. `docs/MODPACK_API.md` — data-driven recipe, `vat_cooling`, and public tag contracts
4. `DEPENDENCIES.md` — pinned versions and hard rules

If an older doc conflicts with this file, this file wins.

## Repo Skills (read before editing matching areas)
- `.agents/skills/create-machine/SKILL.md` — adding/modifying overhead Create actors, `BoilerHeater` blocks, fluids/buckets, and `FluidBoxRenderer` renderers.
- `.agents/skills/mod-verify/SKILL.md` — mandatory headless verification pipeline and Create `6.0.10` compatibility check.

## Hard Rules (mandatory)
- **Never change dependency versions** in `build.gradle` / `gradle.properties`. If a dep seems broken, record under `BLOCKED` and stop.
- **NeoForge only, Create kinetics only:** no Fabric, no FE/energy API, no new ore generation (only the approved non-ore Rock Salt Dome geological feature), no oil content.
- **Create `6.0.4–6.0.10+` compatibility:** never depend on Catnip fluid helpers (`BasicFluidRenderer` / `FluidRenderHelper`). Always use `FluidBoxRenderer` (`IClientFluidTypeExtensions`).
- **API checks:** check `docs/API-NOTES.md` first, then `javap` from your Java 21 JDK (`$JAVA_HOME/bin/javap`) on the pinned jars. Never guess. Record newly verified APIs in `docs/API-NOTES.md`.
- **Two-attempt cap:** two failed attempts with the same root cause → use a fallback or log `BLOCKED` in `STATUS.md` and stop.
- **Never hand-edit `src/generated/resources`:** always run `./gradlew runData --offline`.
- **Never copy built jars into `.minecraft/versions/.../mods/`** unless the user explicitly asks.
- **Package layout:** `com.zet.modernindustry` (`machine/`, `power/`, `compat/`, `client/`, `datagen/`, `registry/`, `gametest/`). Log through `ModernIndustry.LOGGER`.

## Definition of Done (every block, item, fluid, machine)
1. Registered through `CreateRegistrate` (never `CStress.setImpact/setCapacity`; use `BlockStressValues.IMPACTS/CAPACITIES`).
2. `en_us` translation in `ModLanguageProvider`, model/blockstate in `ModBlockStateProvider`, crisp 16×16 texture (visually inspected via contact sheet when adding/editing art).
3. Loot table, `mineable/pickaxe` tag, crafting/processing recipe, creative tab entry, JEI entry, and config values with clamping.
4. Every fluid has a real bucket item (placeable liquid block or virtual gas container item usable in Create `Smart Fluid Pipe` filters).
5. Automated GameTests covering core behavior, edge cases, NBT save/load, and Create integration (Belts/Depots/Basins/pipes/boilers as applicable).

## Verification Policy (Automated First — Minimal Human QA)
Agents own verification. **Do not offload testable checks to `HUMAN_QA.md`.**
- Run the full pipeline in `.agents/skills/mod-verify/SKILL.md`:
  - `./gradlew runData --offline`
  - `./gradlew build --offline`
  - `./gradlew runGameTestServer --offline`
  - `timeout 50s ./gradlew runServer --offline` (when server/common code changed)
  - Create `6.0.10` / Ponder `1.0.82` import check script
  - PNG / contact-sheet inspection for any new/modified textures
- Only add an item to `HUMAN_QA.md` if it is **100% impossible to verify automatically** (subjective shader-pack look/feel, audio comfort, or third-party modpack launcher quirks).
- Never report as passed anything you did not actually run.

## End of Session
Update `STATUS.md`, then report: **PHASE / DONE / BLOCKED (exact error) / NEEDS HUMAN (only if strictly necessary) / next task**.
