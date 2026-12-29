# Create: Modern Industry roadmap

**2.0.0 · Foundry 2027 · 28 December 2026**

## Integrated in the current build

- **[Project PACER 2.0.0](docs/PACER_V2.md).** Locate natural Rock Salt Domes (`Y 0–40`, radius `12–15`) with the Salt Dome Probe, excavate a rounded or lined cavity with the Cavity Dissolver, link a `8–96` ring windowed Borehole Casing column to a surface Wellhead Flange, seal an arched Containment Dome with a Pressure Relief Valve, and power a **`5×5×1` Mega Steam Turbine** (`65,536 SU @ 64 RPM`) plus connected Reaction Vat condensers (up to `64` vats). Includes [Brick and Paper cold-start schematics](docs/PACER_SELF_POWERED.md), **18 Ponder lessons**, Create-style **`Hold [Shift]` + `KineticStats` tooltips**, and a **12-page Operator's Manual**.

- **[Create controls](docs/CREATE_INTEGRATION_PLAN.md).** Load the Drop Breech through a Chute. Use a Gearshift, two Redstone Links and a Fluid Valve for Manual timing. Unlinked or early Breech pulses drop live destructive charges. [Build guide](docs/PACER.md) · [Historical 13-lesson integration test](docs/CREATE_INTEGRATION_TEST.md).

- **[Radial engine and assembly workshop](docs/WORKSHOP.md).** Pair Engine Cylinders around the output axis and drive Encased Fans into the vents. A dedicated Ponder scene shows the build. The Precision Assembler now lifts each ingredient from the Basin and joins it on a moving jig.
- **Depot pressing.** Collect a finished ingot before the next operation. Ordinary iron and copper have single-sheet Water recipes. Goggles explain a blocked workspace and missing or insufficient fluid.
- **[Inventory art](docs/foundry/items.png).** Nineteen redrawn sprites include nine marked buckets. Valves distinguish gases from open liquids.
- **Foundry by default.** All nine machines use the new geometry, mechanical parts and 16×16 art. Disable the old preview pack to see the current files. [Compare designs](docs/foundry/compare.html) · [Edit the artwork](docs/ART_STYLE.md)
- **Material preservation.** Presses verify real drainability and recover failed transfers. Incompatible vat pools retain their walls and contents. Overfull survivors can be drained after a split.
- **Steam power.** Boilers need real heat, size and water supply. Turbines share spare capacity. Pump Spent Steam into a fan-cooled vat to recover water. Use a Spent Steam filter on exhaust lines. The turbine tutorial shows the new layout.
- **Hydrogen balance.** A compact engine consumes complete 7 mB charges by default. The separate burner setting is 2 mB/tick. Both electrolysis recipes are covered by [regression tests](src/main/java/com/zet/modernindustry/gametest/ReviewGameTests.java). [Balance and migration](docs/BALANCE.md)

![All nine machines in Minecraft without a resource pack](docs/foundry/in-game.png)

## Factory validation

The [workshop retest](docs/FACTORY_TEST.md#assembly-workshop-retest) averaged 63.15 FPS with Complementary Unbound on High at 1280×720. The server held 20 TPS. Workpiece models beyond 24 blocks are hidden outside spyglass use.

The [225-machine run](docs/FACTORY_TEST.md) covers 32 of each overhead processor, 16 steam circuits and a 25-block vat. The Fuel Burner has its own Ponder lesson. The steam tests stop and restart cooling, account for the original water and verify uninterrupted rotation after startup with a one-bucket charge. The test drives are separate, so the recorded stress budget is an estimate of headroom on a shared shaft.

## Proposed follow-up work (post-2.0.0)

| Order | Player outcome | Acceptance check |
|---|---|---|
| 1 · Test shared power | A player can recreate the tutorial plant and diagnose stalls. | **Done for PACER** (`PacerSelfPoweredGameTests` + `pacer-brick`/`pacer-paper` unrotated replays in [pacer-v2-release.txt](docs/diagnostics/pacer-v2-release.txt)). Remaining: non-PACER Industrial Turbine starter tutorial shared-transmission test, plus survival `Schematicannon` and rotated/mirrored schematic placements. |
| 2 · Keep factories smooth | Dozens of new machines can run together. | Extend the fixed camera benchmark to a moving camera at longer render distances. Compare all facings and inventory models with more shader packs (Complementary, Photon, BSL). |
| 3 · Align automation and guides | Basin filters, belt jobs, tooltips, JEI and Ponder agree. | **Done for PACER + tooltips in 2.0.0** (18 Ponder lessons, `Hold [Shift]` + `KineticStats` across 27 blocks + 7 items, 12-page manual, JEI catalysts). Remaining: fresh GUI-scale/caption sweep across the 8 other machine Ponder scenes. |
| 4 · Reward full automation | A finished Industry Core line makes factory expansion easier. | Trial an optional bulk machine craft using industrial casings. Preserve starter recipes. Reconcile release notes and QA before tagging. |

Keep existing IDs and saves compatible, retain the pinned dependencies and stay with NeoForge and Create kinetics. No FE, new ores or oil content.

## Earlier milestones

The [original review](docs/INDUSTRY_REVIEW.md) and [phase plans](phases/) preserve the pre-integration findings and original scope. Phases 0–6 established the framework, machines, materials, balance, integration and presentation. [Phase 7](phases/phase-7-post-release.md) covers maintenance after a release. [Phase 8](phases/phase-8-visual-upgrade.md) introduced multi-part models, facing and processing animations. See [STATUS.md](STATUS.md) for current verification.
