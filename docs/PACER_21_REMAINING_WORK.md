# PACER 2.1 remaining work

**30 December 2026 · Local development preview · Testing paused**

The goal is a Create-powered plant that a player can start, diagnose, maintain and rebuild in survival. Finish the source, artwork and guidance review first. Start the verification section only when testing resumes. Keep the release decision separate.

## Where we left off

| Area | Recorded evidence | Still open |
|---|---|---|
| Bank logic and art | [Eight fixes](PACER_21_REVIEW.md), five Exchanger and four Accumulator connected sheets, catalytic drop model and virtual bank preview are implemented. | Check the latest assets in the world and Ponder, including reloads and split banks. |
| Startup | The [showcase](schematics/pacer-showcase.nbt) now starts both water pumps from the starter drive. The backup Industrial Turbine took over in a separate cold start. | Establish how long the main plant and auxiliary boiler can each run with declared supplies. |
| Assisted operation | At tick 2,100 both Megas and both Industrial Turbines generated power. Three of eight catalytic capsules had fired. All 1,025 rotating blocks were intact and within stress limits. | Fourth pulse, salt return, sustained load, Manual operation and Helium-3 production. |
| Verification | Earlier build, 183 required GameTests and dedicated startup passed. Two earlier Ponder runs completed 21 scenes and 116 keyframes. | The final playback after the virtual bank change was interrupted at 12/21. The remaining scenes have no final result. |

Use the [recorded run](diagnostics/pacer-21/bank-verification.txt) as the comparison point. The preview still identifies itself as **2.0.0**. Keep the JAR checksum with every new report so results from different builds stay distinguishable.

## 1. Review and prepare changes before testing

### P0 · Find out what prevents the next assisted pulse

At the last sample the console held 32 mB cold plus 2,490 mB hot salt. It needed **2,878 mB more locally** to reach 5,400 mB. Salt elsewhere in the plant does not satisfy this interlock. This observation alone cannot establish a leak.

There was also insufficient heat headroom. With the recorded settings, a 151,875-unit catalytic pulse fits into a 405,000-unit store only at or below **253,125**. The sample was 306,718. Restoring salt alone would still leave the console waiting.

- [x] Compare `ready()` and `status()` in [PacerConsoleBlockEntity](../src/main/java/com/zet/modernindustry/power/pacer/PacerConsoleBlockEntity.java). Account for formation, idle state, valid charge, local salt, heat headroom, gas capacity and relief valve. Show the player what must change next, including simultaneous salt and heat limits.
- [x] Prepare an opt-in diagnostic snapshot at each pulse and state change. Record local cold/hot salt, heat, charge count, gas, valve, tier, active outputs, per-bank inventory and the reason for waiting. Keep routine tick logs quiet.
- [x] Trace the [showcase plumbing](../tools/pacer-showcase.cjs) from the wellhead through both Exchangers, storage and return. Count each controller once. The filtered critical outlet shares the hot pool. Track transfers in flight separately and exclude simulated drains and work credits from physical salt.
- [x] Identify where a return can stall when tier 4 ends. Prepare a priority return using Create pumps, filters or a Threshold Switch if the routing can strand salt. Preserve the interlocks. Only adjust balance after measuring the cause.

**Decision for the later run** — If total salt stays constant and the console stays short, locate the buffer or blocked route. If total salt changes, isolate the first unmatched transfer. If both limits clear, record the next unmet condition or the fourth pulse.

### P0 · Separate Helium-3 production from consumption

A sampled tank reading of zero is inconclusive. The prior run used catalytic capsules. The direct scrubber trace comes from **High-Yield** charges. Catalytic Vent Gas can instead feed the centrifuge.

- [x] Map the two paths separately in the [operator guide](PACER_V2.md). Use the original schematic coordinates below before rotation.
- [x] Trace the scrubber bottom outlet near `(25,20,11)` to its collection tank. Document which charge tiers produce each gas and residue.
- [x] Trace Centrifuge 1 at `(40,27,40)`, basin `(40,25,40)`, filtered tank `(43,25,40)` and press feed pump `(44,27,40)`. Record completed batches, tank changes, press usage and any blocked coproduct.
- [x] Reconcile the recipe, JEI and Ponder. One successful batch consumes 500 mB Vent Gas and 250 mB water and yields 75 mB Helium-3 and 250 mB hydrogen, with a chance of irradiated ash. Check hydrogen storage, ash removal, residue collection and the Sump Drain. Review recycling paths for unintended refunds.

### P1 · Make the banks reliable through construction and reloads

- [x] Review [Flash Exchanger](../src/main/java/com/zet/modernindustry/power/pacer/FlashExchangerBlockEntity.java), [Thermal Accumulator](../src/main/java/com/zet/modernindustry/power/pacer/ThermalAccumulatorBlockEntity.java) and [PowerPort](../src/main/java/com/zet/modernindustry/power/pacer/PowerPort.java) together. Compare how they find members at unloaded chunk boundaries, replace controllers and invalidate cached pipe connections.
- [x] Preserve mode, owner, fractional work and fluids exactly once across expansion, split, merge and controller removal. Reject incompatible banks. Keep excess inventory after shrink and block fills until capacity returns.
- [x] Review shared extraction limits, simulated draws, legacy hot salt, threshold switching and unloaded owners. Keep the critical-salt exemption explicit. Cover the 2.0 save migration and document the recovery path for older worlds.
- [x] Align translated Goggles and Display Link text with console conditions. Distinguish current heat, projected tier, measured steam per second and stored volume. Show when the linked console is unavailable.

### P1 · Improve the build instructions and Foundry 2027 visuals

- [x] Trace the actual console and scrubber interactions before editing manual pages 10–12. Remove stale 2.0 wording in the manual tooltip. Keep 12 pages, at most 260 visible characters per page, no literal percent signs in book or tooltip strings and no visible formatting underscores in headers.
- [x] Align the guide, Shift tooltips, JEI, Ponder and [modpack contracts](MODPACK_API.md) on drained empty-hand mode changes, port directions, starter supplies, Manual timing, thermal storage, gas routing and maintenance. Explain how to restart after a full tank or loss of starter fuel.
- [x] Reconcile `tools/foundry.cjs`, `tools/pacer.cjs` and `FoundryModels.java` so regeneration preserves the Mega shroud and intended rotor models. Keep thermal art independently reproducible through [thermal-art.cjs](../tools/thermal-art.cjs). Change providers and generators at their source.
- [x] Follow the [art guide](ART_STYLE.md). Keep brass edges continuous, sockets readable, heat states distinct and all three capsule silhouettes identifiable in flight. Review shockwave radius, tint, plume, hum and the shake/flash settings against the intended effect.

## 2. Verification queue — deferred until testing resumes

Use a fresh isolated world, Minecraft 1.21.1, NeoForge 21.1.219, **Create 6.0.10**, Ponder 1.0.82 and **no shaders** for client work. Keep the pinned development dependencies unchanged. Use no Creative Motors or hidden fluid sources. Record any replenishment, including fuel, charges and consumables.

### A. Build and automated regression checks

- [ ] On Java 21 with the pinned NeoForge 21.1.172 and Create 6.0.4-73, run the following in order, one Gradle process at a time.

```sh
./gradlew runData --offline --console=plain
./gradlew build --offline --console=plain
./gradlew runGameTestServer --offline --console=plain
timeout 50s ./gradlew runServer --offline --console=plain
```

- [ ] Require all current mandatory GameTests to pass. Confirm the dedicated server reaches `Done` and inspect startup errors. Run the Create 6.0.10 / Ponder 1.0.82 import check. Inspect packaged assets, translations, scene files, JAR integrity and checksum.
- [ ] Regenerate art in a scratch copy. Compare repeated outputs, inspect the contact sheet and confirm the shroud, rotor and nine connected sheets survive. Check all 256 masks per face against the 47 reachable tiles.
- [ ] Repeat the [bank rate table](PACER_21_REVIEW.md#throughput-in-the-default-configuration) for 1–6 tubes. Expect 400–2,400 mB salt per 20 ticks at defaults and 32,000 mB per tank per tube. Include config extremes, blocked output, comparator saturation and recovery.
- [ ] Use simultaneous north/south pumps. Confirm the shared 200 mB/t per cell limit and zero heat expenditure on simulation. Repeat split, rejoin, save, reload, missing-owner and migration cases. Preserve legacy hot salt and depth without creating extra heat.

### B. Full plant scenarios

| Run | Setup and action | Evidence required |
|---|---|---|
| Cold start | Prime only the engine with 1,000 mB synthetic fuel. Use 64,000 mB salt, empty water and steam buffers and no shared reserve. | All six bootstrap pumps have drive. The main Mega starts and the backup keeps the starter circuit turning after fuel runs out. Record auxiliary boiler status separately. |
| Assisted endurance | Repeat the [documented start](PACER_V2.md#start-the-pacer-21-showcase) with 1,000 mB engine fuel, 12,000 mB shared fuel, 96,000 mB salt, 8,000 mB caustic solution and eight catalytic capsules. Target 24,000 loaded ticks. | Capture the fourth automatic pulse, or the exact cause and duration of the wait. Account for salt and heat, tier changes, condenser return, fuel burn and remaining charges. Separate supply exhaustion from a stalled loop. |
| Manual | Repeat under the same load. Trigger spray, wait for the seal, trigger the drop and observe reopening. Try an early second pulse, held signal and restart between steps. | One charge per valid cycle, clear early-input feedback, no duplicate drop or stuck seal. Record recovery steps. |
| Gas and byproducts | Isolate the press, run High-Yield and catalytic cases separately, then reconnect consumption. Fill hydrogen storage and block ash output in separate trials. | Measure production and consumption independently. Confirm correct backpressure, recovery and no lost or duplicated inputs. |
| Disruption | Interrupt water, block steam return, fill storage, unload the console chunk and restart the server. Restore each condition separately. | Safe pause and predictable restart. No forced chunk loading, phantom production, duplicated inventory or permanent stress failure. |
| Survival build | Place the showcase at another offset, rotated and mirrored. Repeat with a Schematicannon. Smoke-check the brick and paper layouts. | Banks form, ports route correctly, dome seals and all networks start. Document required rerouting for fixed north/south Accumulator ports. |

Record generated and used SU **per kinetic network**, RPM, stalled shafts and broken blocks. Compare the earlier simultaneous outputs of 524,288 and 131,072 SU from the Megas and 2,560 SU from each Industrial Turbine. Report the duration actually observed and any external supplies required.

### C. Ponder, graphics and performance

- [ ] Play all 21 lessons to completion on the final candidate. Capture scene names, completed keyframes, timings and screenshots. Review Flash Exchanger, Thermal Accumulator, byproducts, cavity, dome, power, Manual and Mega at normal speed and at two GUI scales.
- [ ] Inspect connected faces in Ponder and in-world across corners, mismatched facing, separate controllers, occluded faces, chunk borders and reloads. Confirm outlines and captions point to visible parts. Reload during each capsule tier’s descent.
- [ ] Run all nine production machines under shared load. Include Hydraulic Press processing on both a Depot and a belt, Precision Assembler motion, turbine exhaust, vat condensation and fluid filters.
- [ ] Compare idle and running campus performance at identical render distance and camera positions. Record FPS, frame-time spikes, TPS and server milliseconds per tick while stationary, moving and viewing the banks up close. Investigate sustained ticks above 50 ms and repeat affected scenarios after fixes.

## 3. Release decision

- [ ] Save logs, inventory snapshots, screenshots, environment versions, world setup and artifact checksum under [diagnostics](diagnostics/pacer-21/). Mark each scenario passed, failed, blocked or unrun. Link fixes to the repeat run that confirms them.
- [ ] Resolve unexplained stalls, resource loss or duplication, unsafe Manual behavior and incomplete final playback before calling the plant ready. Document any measured operating limits and required supplies.
- [ ] Update [STATUS](../STATUS.md), [roadmap](../ROADMAP.md), README, changelog, release notes, CurseForge description and gallery from the verified candidate. Decide the release version before packaging. Keep tagging and publishing separate until authorized.

**Later ideas** — Seismic Flywheel, optional bulk Industry Core recipes and shader-specific tuning can wait until the core plant is reliable. Keep the current work focused on Create kinetics, pipes, controls and Ponder.
