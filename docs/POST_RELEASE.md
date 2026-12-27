# Phase 7: Post-release triage (0.1.x)

Date: 2026-12-24
Status: **agent-side triage complete; full Phase 7 release blocked on Phase 6 HUMAN sign-off / v0.1.0 tag**

## Prerequisite check

| Prerequisite (from `phases/phase-7-post-release.md`) | State |
|---|---|
| Phase 6 released as v0.1.0 | **Not complete** — build produces `modernindustry-0.1.0.jar`, but the workspace is not a git repository and no `v0.1.0` tag exists; `RELEASE.md` release checklist waits on HUMAN checks. |
| Phase 0-6 `[HUMAN]` checks reviewed | **Not complete** — every item in `HUMAN_QA.md` is still unchecked; no human findings have been reported. |
| Player reports / crash logs available | No player reports supplied. Only one historical dev crash report exists (see below), already fixed. |

Because the phase is explicitly driven by reviewed HUMAN findings and player reports, no speculative content or version changes are made here. The agent-side triage below records every known open item with reproduction details, expected result, owner and status so Phase 7 can resume immediately once v0.1.0 is signed off.

## Crash log review

- `run/crash-reports/crash-2026-12-24_03.18.16-fml.txt` — **Already fixed (historical dev-only failure).**
  - Failure: `Invalid bare key: '${mod_id}'` while loading `build/classes/java/main` as a mod file in `runGameTestServer`.
  - Root cause: `processResources` did not expand `${...}` placeholders in `src/main/resources/META-INF/neoforge.mods.toml`.
  - Fix (Phase 1): `processResources` expansion in `build.gradle`; verified every subsequent `runGameTestServer`, `runData`, and dedicated `runServer` start loads `modernindustry 0.1.0` cleanly.
  - Reproduction: `./gradlew runGameTestServer` (on current sources) → starts with 0.1.0 loaded; no crash.
  - Expected: no mod-loading crash; current behavior matches.
- `run/logs/latest.log` — dedicated server start at 2026-12-24 04:03; no ERROR/FATAL/exception entries related to Modern Industry; `Done (0.616s)!`, 2832 recipes, 2514 advancements.

## Issue triage

| ID | Severity | Status | Reproduction / path | Expected result | Owner / next action |
|---|---|---|---|---|---|
| HUMAN-V010-01 | Release prerequisite | Open / blocked on human | Run every item in `HUMAN_QA.md` (Phase 0–6) in a client with a display; especially Ponder scenes, sounds, advancements, JEI pages, survival pass, screenshots. | All human checks pass; any failures reported as reproducible bug tasks; then tag `v0.1.0` in the real git repo. | User / maintainer. Cannot be automated headless. |
| COMPAT-TFMG-01 | Low (optional integration) | Deferred / recorded | Launch with TFMG installed or absent; no TFMG artifact/IDs are available in this workspace to verify recipes. | Base mod starts and loads recipes without TFMG (verified). If TFMG is pinned/verified later, add optional data-only recipes guarded by `neoforge:conditions` → `neoforge:mod_loaded` (`tfmg`), plus smoke tests with TFMG absent/present. | Maintainer, when TFMG artifact and IDs are verified. |
| KNOWN-ADV-01 | Low (documented limitation) | Accepted for 0.1.0 | `modernindustry:first_gas` triggers via `minecraft:inventory_changed` on obtaining the Electrolyzer. Virtual gases have no bucket/item form, and this phase restricts advancements to vanilla triggers. | Advancement unlocks when the Electrolyzer is obtained; expected behavior matches. If custom triggers become allowed later, replace with a gas-produced trigger. | Maintainer; content decision later. |
| KNOWN-ART-01 | Low (polish) | Addressed in Phase 8 (unreleased visual pass); human visual check pending | View textures and all 5 Ponder scenes in client; Phase 8 replaced placeholder 16×16 textures with the `docs/ART_STYLE.md` palette, added orientation-aware models/animations and scripted 4-page Ponder scenes. | Textures tile acceptably and scenes explain each machine; confirm in runClient (`HUMAN_QA.md` Phase 8 items). | User during HUMAN sign-off. |
| KNOWN-BAL-01 | Medium (balance feedback needed) | Open / pending survival pass | Full survival chain: crushed raw copper → 2 refined copper ingots + 500 mB sulfate → centrifuge → 1 nugget + 250 mB water (2.111 ingots total, water-neutral). | Human reports whether this feels too cheap; config `electrorefining.copperIngotYield` already allows lowering to 1 without code changes. | User during survival playthrough; change default only if justified. |
| KNOWN-CONTENT-01 | Low (content gap) | Out of scope for maintenance patch | Producing Oxygen, Chlorine or Caustic Solution from the Electrolyzer has no consumer recipe yet. | No loops/crashes; expected until a later content proposal adds downstream chemistry. | Maintainer; propose in a separate future phase (large content is out of Phase 7 scope). |
| KNOWN-TEST-01 | Low (test coverage note) | Accepted / human covered | Ponder rendering, sound audibility/volume, advancement toast UI cannot be verified headlessly (client classes are not loadable in GameTestServer). | Server-side logic is covered by GameTests (`Phase5GameTests`, `Phase6GameTests`); visual/audio checks are in `HUMAN_QA.md`. | User during HUMAN sign-off. |
| KNOWN-BUILD-01 | Info (dev-only) | Resolved / informational | `run/eula.txt` and `run/server.properties` are local dev smoke-test artifacts; `run/` is gitignored. `.cache` under `src/generated/resources` is excluded from jars and gitignored. | No release artifact includes dev run data; current jar excludes `.cache` and `run/`. | None. |

No release-blocking or high-impact reproducible defect was found in the available logs/reports or agent-side source audit. Consequently **no code fix or regression test change was needed in this triage pass**; the existing 29 GameTests and dedicated server smoke check cover current machine/recipe behaviour.

## World and config compatibility check (task 3)

- No saved-state, block entity NBT, recipe id, item id, or config key changes were made in Phase 7 triage. Config paths and defaults are identical to 0.1.0 (`config/modernindustry-common.toml`); no migration is needed.
- Base mod loads without optional integrations: verified again with `runGameTestServer` (no TFMG present) and dedicated server start (no TFMG present, 2832 recipes loaded, no client classes loaded).
- Dependency versions unchanged (see `DEPENDENCIES.md`).

## Patch release decision (task 5)

- No 0.1.1 patch release is cut yet because: (1) v0.1.0 is not yet released/tagged (Phase 6 HUMAN checks pending), and (2) there are no reproduced player/HUMAN issues to fix.
- `CHANGELOG.md` / `RELEASE.md` contain the Phase 7 triage/known-issues notes. The next patch release should bump `mod_version` to `0.1.1`, list actual fixes from HUMAN/player reports, and keep dependency versions pinned.

## Agent verification (current tree)

- `./gradlew runData` — passes (262 generated files).
- `./gradlew build` — passes (`modernindustry-0.1.0.jar`).
- `./gradlew runGameTestServer` — 29/29 tests pass, no recipe loading errors, no TFMG.
- Dedicated `./gradlew runServer` — re-run 2026-12-24 04:07: `Done (0.412s)!`, 2832 recipes / 2514 advancements loaded, no client classes server-side (`/tmp/opencode/p7_runserver.log`).
