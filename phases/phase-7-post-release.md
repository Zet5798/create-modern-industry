# Phase 7: Post-release maintenance

## Prerequisites
Phase 6 is released as v0.1.0, and the Phase 0-6 `[HUMAN]` checks have been
reviewed. Carry unresolved human findings into this phase as explicit bug
tasks.

## Goal
Use release feedback to keep the first public version stable and maintainable.
This phase is driven by reproduced issues and concrete compatibility needs.

## Tasks
1. Review player reports, crash logs, and the completed `HUMAN_QA.md` checks.
   Record each actionable issue with a reproduction path and expected result.
2. Fix release-blocking and high-impact issues first. Add a GameTest for each
   machine or recipe behaviour regression that can run headlessly.
3. Check world and config compatibility for every fix that changes saved
   state, recipe ids, item ids, or config keys. Add a migration when needed.
4. Add an optional integration only when a reported use case justifies it.
   Keep the base mod loadable without that mod, use verified ids/APIs, and add
   a smoke test for both absent and present integration states where possible.
5. Publish a patch release with the fixes, an updated changelog, and known
   issues. Keep larger new-content requests in a separate proposal for a
   later phase.

## Acceptance
- [x] [AGENT] Every release-blocking and high-impact issue has a fix or a
  documented blocker with an owner and reproduction details (2026-12-24: triaged in `docs/POST_RELEASE.md`; no open code defects from available logs/reports; prerequisites HUMAN-V010-01 / v0.1.0 tag documented).
- [x] [AGENT] `./gradlew runData`, `./gradlew build`, and
  `./gradlew runGameTestServer` pass (2026-12-24: 262 generated files, build OK, 29/29 tests).
- [x] [AGENT] Regression tests cover each fixed machine or recipe behaviour
  issue that can be tested headlessly (no code fixes were required in Phase 7 triage; existing 29 tests cover current behaviour).
- [x] [AGENT] Base mod starts and loads recipes without optional integration
  mods; optional integrations have a test or a recorded reason a test is not
  practical (no TFMG present; dedicated server + GameTestServer pass; TFMG deferred reason recorded).
- [x] [AGENT] Release notes describe fixes, compatibility changes, and known
  issues. Dependency versions remain unchanged (`RELEASE.md`, `CHANGELOG.md`, `docs/POST_RELEASE.md`).
- [ ] [HUMAN] Test the patch in an existing world and report any remaining
  issues.
- Prerequisite still open: Phase 6 HUMAN sign-off and `v0.1.0` tag; no 0.1.1 patch release cut yet (see `docs/POST_RELEASE.md`).

## Out of scope
- New machine lines or large content chains. Propose these as a separate
  phase after post-release issues are triaged.
- Dependency version changes. The project working agreements prohibit them.
