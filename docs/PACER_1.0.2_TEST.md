# Modern Industry 1.0.2 · Plant and Ponder verification

28 December 2026 · [Player guide](PACER.md#build-the-create-controls) · [Test log and JAR checksum](diagnostics/pacer-1.0.2/results.txt) · [Original findings](PACER_1.0.1_REVIEW.md)

![Two operating PACER plants in the 1.0.2 client, showing the five turbines and chamber of the nearer plant](diagnostics/pacer-1.0.2/plant-1490.png)

For the later test without Creative Motors or stored steam, see the [self-powered build and schematics](PACER_SELF_POWERED.md).

## Test setup

The packaged `modernindustry-1.0.2.jar` ran in Minecraft 1.21.1 on NeoForge 21.1.219 with Create 6.0.10, Ponder 1.0.82 and Flywheel 1.0.6. The test installation had no shader loader, shader pack or JEI. The 1280×720 client ran on a Radeon RX 6600 XT with render and simulation distances of five chunks. The client and the 6.0.10 GameTest server loaded the same JAR as the project build.

A temporary helper built [two plants in one world](diagnostics/pacer-1.0.2/plant-1625.png) and measured them at the normal 20 tick/s setting. It used the [plant fixture](../src/main/java/com/zet/modernindustry/gametest/PacerPlantGameTests.java) with a different Link frequency pair for each plant. Each installation had a sealed 7×7×7 chamber, two spray nozzles, a powered scrubber, a reversible Fluid Valve, a Gearshift, two Redstone Links, a heat exchanger, a 5×5×1 Mega Steam Turbine, four Industrial Turbines and a six-block Reaction Vat with two cooling fans. See the [cooling and return pipes](diagnostics/pacer-1.0.2/plant-946.png).

Each installation received four standard charges, 6,000 mB salt, 8,000 mB steam in the four smaller receivers and 4,000 mB water in the exchanger. Create pumps and pipes handled all subsequent transfers. Creative Motors drove the auxiliaries separately. The reported SU represents gross capacity across five turbine sources per plant.

## Controls under load

The first plant ran in Assisted mode. For the second, the helper used a Wrench on the scrubber to select Manual and supplied a fresh redstone signal beneath the scrubber for each spray. It waited for the sealed status before powering the Drop Breech. It deliberately injected another rising edge on the breech during every hold.

| Manual cycle | Spray tick | Release tick | Extra pulse in hold | Charges left |
|---|---:|---:|---:|---:|
| 1 | 50 | 81 | 100 | 3 |
| 2 | 591 | 622 | 641 | 2 |
| 3 | 1,391 | 1,422 | 1,441 | 1 |
| 4 | 2,191 | 2,222 | 2,241 | 0 |

The first client run reported three apparent charge discrepancies. The helper had counted a newly placed redstone block as a release before the breech could sample it. It only started comparing counts after the first hold. In the repeat run the helper checked the count on every tick before placing new inputs. The log shows the next tick for each release and extra pulse. Counts after release and after the matching hold pulse were 3/3, 2/2, 1/1 and 0/0. Both runs used the same mod JAR. All 26 plant snapshots and commands matched between runs. The plant views and keyframe sheets come from the first run.

## Plant results

Both plants completed four cycles and returned to idle. The Manual plant stayed in Manual mode. Each extra signal arrived during the valve hold. The next charge stayed in the magazine until the next requested release.

| Measurement per plant | Assisted | Manual |
|---|---:|---:|
| Valve reversals | 4 | 4 |
| Ticks dropping without reverse drive | 0 | 0 |
| Full output samples | 301/301 | 301/301 |
| Readings with a change in total salt or water and steam | 0/3,466 | 0/3,466 |
| Vent Gas in the scrubber | 1,000 mB | 1,000 mB |
| Gross turbine capacity | 75,776 SU | 75,776 SU |
| Separate auxiliary demand at the last reading | 2,560 SU | 2,560 SU |

The test checked inventories every server tick from 35 through 3,500. Each plant retained 6,000 mB salt and 12,000 mB water and steam. Every ten ticks from 500 through 3,500, the Mega supplied 65,536 SU and the four smaller turbines supplied 10,240 SU combined. The test did not measure net output on a common shaft or demonstrate a self-starting plant.

[21 in-game views of both plants](diagnostics/pacer-1.0.2/plants.jpg)

## Ponder playback

The client opened all 14 registered lessons through the Ponder interface. Each reached its final tick. The captures cover all 80 keyframes. The four PACER lessons account for 37 frames, and the ten workshop lessons account for 43. Both complete passes used accelerated playback. This checks scene completion and rendering. Reading comfort at normal speed was outside the test.

The [Manual release step](diagnostics/pacer-1.0.2/pacer_manual-9.png) points to a separate button on the Drop Breech. The first button is still below the Gas Scrubber. The [Mega shaft step](diagnostics/pacer-1.0.2/pacer_mega-4.png) shows the one-block-deep casing ring, clear rotor and single heavy shaft at the front. I found no missing models, broken translations or clipped captions in the captured steps at 1280×720 and GUI scale 2.

A separate replay ran the changed steps at normal speed and captured a frame every two ticks. The [release sequence](diagnostics/pacer-1.0.2/manual-sequence.jpg) shows the button pulse, then a single [falling charge](diagnostics/pacer-1.0.2/manual-drop.png) rotating beneath the hatch. The [shaft sequence](diagnostics/pacer-1.0.2/shaft-sequence.jpg) shows the shaft turning in front of the bearing.

[PACER frames](diagnostics/pacer-1.0.2/pacer.jpg) · [Workshop frames](diagnostics/pacer-1.0.2/workshop.jpg)

## Regression checks

The [extra chamber tests](../src/main/java/com/zet/modernindustry/gametest/PacerCavityGameTests.java#L816) and [four orientation tests](../src/main/java/com/zet/modernindustry/gametest/PacerPowerLoopGameTests.java#L312) exercise repeated release signals, an unavailable owner, delivery through a stale handler, an in-flight save and reload, plus turbine obstruction and recovery in each horizontal direction. The unavailable-owner test loads a saved reference to an unloaded chunk. The stale-handler test calls the item handler directly.

| Environment | Result |
|---|---|
| NeoForge 21.1.172, Create 6.0.4-73, Ponder 1.0.52 | 136/136 required GameTests passed. Dedicated server reached ready state. |
| NeoForge 21.1.219, Create 6.0.10, Ponder 1.0.82 | 136/136 required GameTests passed against the packaged mod. |
| Four-pulse plant GameTest on both stacks | 301/301 full-capacity readings, four reversals, 1,000 mB Vent Gas recovered and 2,560 SU of auxiliary demand. |
| Packaging | Embedded version 1.0.2, 14 Ponder structures, valid JSON and no test classes or test structures. All four PACER templates regenerated byte for byte. |

Data generation and the release build used the repository's pinned dependencies. For 6.0.10 the helper project used the matching cached NeoForge 21.1.219 toolchain. The test helper and transient worlds stayed outside the distributed JAR. The temporary world was a copy of a test save. NeoForge reported the changed mod versions when opening it. Mixin logged a missing JetBrains annotation at startup. Neither warning interrupted the run.
