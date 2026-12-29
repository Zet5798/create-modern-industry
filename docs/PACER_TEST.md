# PACER commissioning report · 26 December 2026

> **Historical report (pre-1.0.0).** Covers the original freestanding chamber and `3×3×5` turbine build. For `2.0.0` surface-plant tests and captures see [PACER_V2.md](PACER_V2.md) and [pacer-v2-release.txt](diagnostics/pacer-v2-release.txt).

This report covers the original installation. See the [Create integration run](CREATE_INTEGRATION_TEST.md) for the linked valve, all nine machines and updated Ponder scenes with shader packs off.

[Build the plant](PACER.md) · [Shader capture](foundry/pacer/station.jpg) · [Same camera without shaders](foundry/pacer/station-plain.jpg) · [Turbine hall](foundry/pacer/turbines.jpg)

![The running PACER test installation under Complementary Unbound](foundry/pacer/station.jpg)

## In-world circuit

The reproducible [plant fixture](../src/main/java/com/zet/modernindustry/gametest/PacerPlantGameTests.java) builds a sealed 7³ chamber and directly attached valve, two inward spray nozzles, one powered scrubber, one exchanger, a 3×3×5 Mega, four Industrial Turbines and a six-block Reaction Vat with two 64 RPM fans. Creative Motors drive the auxiliaries so the test measures gross shaft capacity independently of a player's transmission. After priming, Create pumps and pipes handle every transfer. Test code samples the real tanks and stress sources.

Two issues surfaced only during integrated testing.

1. Four empty small receivers can hold a combined 8,000 mB. The initial 4,000 mB water-only start filled the nearest receivers and starved the far bearing. The commissioning run primes each small receiver with 2,000 mB of steam in addition to the 4,000 mB of water at the exchanger.
2. Direct NeoForge capability tests accepted fluid at the upper casing while a real Create pipe could not see the inlet. Create checks for a block entity first. A non-ticking fitting now exposes the bearing's shared tanks. Both ports have an explicit Create discovery assertion.

The minimum fill test follows 4,000 mB salt and 12,000 mB combined water, steam and spent steam. A second pulse completed and 500 mB of Vent Gas reached the scrubber. At full flow the small bank gave 10,240 SU at 32 RPM and the Mega gave 65,536 SU at 64 RPM. The total is 75,776 SU per installation before the cost of the auxiliaries. The charge is consumed. The two circulating fluids are conserved.

The extended test starts with 6,000 mB of salt and the same 12,000 mB secondary inventory. With one additional half-batch circulating, all 301 ten-tick samples from ticks 500 through 3,500 gave full output. Four standard charges produced 1,000 mB of gas. At the final sample all 6,000 mB had returned cold and all 12,000 mB on the steam side remained in the plant. The 2,512 mB still held in the Mega inlet illustrates why total production and instantaneous demand are different.

## Graphics and tick cost

Two copies of the plant ran together, pulsing simultaneously. The same 1280×720 camera, five-chunk view and simulation distances, VSync off and 200 FPS limit were used in both cases. Each sample covers 500 integrated-server ticks, about 25 seconds at steady state. The benchmark build predates the subsequent unload-only cosmetic cleanup, JEI refresh work and extra long-duration GameTest. Those changes are covered separately.

| Mode | Frames | Mean FPS | Mean tick | 95th percentile | Slowest tick |
|---|---:|---:|---:|---:|---:|
| [Shaders off](diagnostics/pacer-normal.txt) | 4,299 | 172.0 | 2.53 ms | 4.52 ms | 11.35 ms |
| [Complementary Unbound High](diagnostics/pacer-high.txt) | 3,954 | 158.2 | 2.93 ms | 6.01 ms | 19.45 ms |

Each run logged 707 ticks at full output for both plants during the 851-tick startup and operation check. There were zero mismatched inventory totals. The connection's rolling inbound packet reading at the end of each sample was about 258 without shaders and 266 with them. Those readings include integrated-world traffic. They do not measure network bandwidth.

The hardware renderer reported an AMD Radeon RX 6600 XT with Mesa 26.2.4. The client used Minecraft 1.21.1, NeoForge 21.1.219, Create 6.0.10, Ponder 1.0.82, Sodium 0.8.13 and Iris 1.8.14-beta.1. Iris confirmed Complementary Unbound r5.9.3 with Euphoria Patches 1.10.5, profile High. Flywheel switched off indirect rendering. The ordinary renderers remained visible. The logs contained shader compiler warnings including uninitialized variables and optional shader menu entries. No fatal shader compilation or missing PACER model error appeared. Numbers apply to this isolated workload on this GPU.

## Ponder playback

The client opened each real item with Ponder, stepped through the instructions at accelerated speed, captured each keyframe and checked completion both with and without shaders. The three scenes cover 2,922 ticks and 22 keyframes per run. [View the contact sheet](foundry/pacer/ponder.jpg).

| Item | Scene | Ticks | Keyframes |
|---|---|---:|---:|
| Cavity Liner | [Building a sealed PACER chamber](foundry/pacer/drop.jpg) | 1,282 | 10 |
| Gas Scrubber | [Two circuits and a gas return](foundry/pacer/return.jpg) | 949 | 7 |
| Mega Steam Turbine | [Assembling the Mega Steam Turbine](foundry/pacer/rotor.jpg) | 691 | 5 |

The shots show the sealed shell, cutaway drop, exchanger branches, gas outlet and open rotor stages. The test did not assess reading comfort at normal speed. [Hardware previews](foundry/pacer/hardware.png) · [55 new 16×16 sprites](foundry/pacer/sprites.png)

## Verification scope

On the pinned NeoForge 21.1.172 and Create 6.0.4-73 server, both the default run and the run with all four PACER recipe groups and dome generation disabled passed 110 required GameTests. There were 2,891 loaded recipes by default and 2,884 in the disabled run. The seven affected recipes cover packing, crushing, two mixing recipes, two sequences and Vat cooling. The disabled run still makes the registered items available to automated tests.

The [commissioning samples](diagnostics/pacer-plant.txt) come from the default GameTest run. A separate seeded feature placement checks the minimum deposit radius and preservation of voids, masonry and ore. No test establishes the observed frequency of natural domes across an entire world. The boundary test exercises an unavailable chunk and the cleanup test replays saved deferred positions. Neither adds a permanent chunk ticket.

The build uses Gradle datagen and a separate build invocation. The project has no standalone JUnit sources. Coverage comes from Minecraft GameTests, packaged asset checks and the client runs. The Create 6.0.10 compatibility scan resolved all 75 referenced third-party classes. No launcher profile or player save was modified.

## JEI and live resource reload

The packaged client with Create 6.0.10 and JEI 19.27.0.340 opened the [enabled thermal loop](foundry/pacer/jei.png). The integrated server then changed all four PACER recipe switches and reloaded its data while the client remained connected. The client recipe manager went from 2,926 to 2,919 entries. All seven targeted keys disappeared. JEI rebuilt its runtime and displayed [only the exchanger](foundry/pacer/jei-disabled.png) in the thermal loop. Create's assembly, crushing and mixing views and the Vat category removed the switched entries while keeping unrelated recipes. [Lookup results](diagnostics/pacer-jei.txt)

## Dedicated Overworld

The initial disposable flat preset omitted the layers key. Minecraft logged a preset error and continued. Two further dedicated-server starts on a normal Overworld reached the ready state without errors and saved all dimensions. The first 49 full chunks had no Rock Salt. Expanding the spawn radius to nine on seed `305147673` produced 441 full chunks plus partially generated neighbors. A [scan of the saved chunk palettes and block states](diagnostics/pacer-worldgen.txt) counted 22,723 natural Rock Salt blocks across 31 chunks including the neighboring generation area. Seven connected groups contained more than 1,500 blocks each. The largest spanned X 36–60, Y −42 to −18 and Z 49–73. This checks natural placement across chunk borders on one seed.

[Raw plant samples](diagnostics/pacer-plant.txt) · [Operator guide](PACER.md)
