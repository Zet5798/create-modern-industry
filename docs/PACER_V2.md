# PACER v2 · Surface plant and borehole

[Operator guide](PACER.md) · [Hand-started schematics](PACER_SELF_POWERED.md) · [2.0.0 verification](diagnostics/pacer-v2-release.txt)

Back up your world before upgrading. Existing 1.x chambers need [recovery and rebuilding](#recover-a-102-plant). Hold W on the Wellhead Flange to see the new surface lesson.

## Build from the bottom up

1. Use the Salt Dome Probe or pack four Salt into Rock Salt. The probe looks for the nearest Rock Salt block in loaded chunks up to six chunks away, between Y −48 and 56. The reading gives its bearing, horizontal distance and Y level. Check the surrounding deposit before laying out the shaft.
2. Run a straight column of **8–96 Borehole Casings** down from just below the Wellhead Flange. Count the last ring in the ceiling of the cavity. Right-click a casing with a Create wrench to toggle its viewing window, including while assembled.
3. For a first build, dig a **7×7×7** cavity measured outside. Leave a hollow 5×5×5 space. Use Rock Salt throughout, or build a lined box with Cavity Liner and Armored Viewports. Keep the two shell types separate. The largest outside dimensions are 15×15×15.
4. Put the **Sump Drain** in the floor center directly under the shaft. Fit inward-facing Spray Nozzles in the first two side rows below the ceiling. Use at least one for natural salt or two for a lined box. Only the casing, sump and nozzles belong in the underground shell.
5. For solution mining, install a Cavity Dissolver **in place of** the wellhead. Cycle size with an empty hand. Supply rotation, water and a way to extract Salt. Each block costs 250 mB of water and yields four Salt by default. A non-salt obstruction anywhere in the target stops the cut. For a rounded 7-block cavity, fit a nozzle two blocks east of the shaft and one below the ceiling, facing west. Drain the rig before wrench pickup and swap in the Wellhead Flange.

## Connect the surface controls

The diagram shows one orientation. Rotate the whole row together. The ceiling of the underground chamber is 16 rings below the flange in the full-plant tests.

```text
                          NORTH
                    Gas Scrubber          ← shaft on either side
                    PACER Console        ← faces north
cold salt return →  Wellhead Flange      ← Drop Breech on top
                    Blast Valve          ← hot salt outlet below
                          SOUTH

Below the Blast Valve
    Create Fluid Valve on a vertical pipe
    Gearshift driven by a reversible shaft
    hot salt pipe to the back of the exchanger
```

- Face the scrubber into the console. Use its top outlet for recovered Vent Gas. A filtered gas request at the horizontal wellhead ports draws from the same recovered inventory. An unfiltered wellhead drain draws only hot salt. No underground pump chain is needed.
- Enclose the equipment and at least one Primary Heat Exchanger with a floor, walls and roof. Use glass, concrete, approved masonry, casings or liner. A stepped roof works. Keep doors closed. Tagged Create pipes, pumps, shafts and gears may penetrate the shell. The default limit is 2,048 traversed cells. Use Engineer's Goggles to locate a failed check.
- Put a Pressure Relief Valve inside the dome. At 3,600 mB of primary gas it bleeds down to 3,000 mB. The powered scrubber clears the primary circuit first and then draws down dome gas. A damaged dome under relief pressure or a burst above 4,000 mB can break the vent and nearby dome glazing. Keep the turbine hall outside.
- Pipe hot salt into the back of the exchanger, water into a side and cold salt out the bottom. Route steam from the top or front to the turbine hall. Return spent steam through the fan-cooled Reaction Vat and pump condensed water back to the exchanger.
- At minimum depth each bank consumes 100 mB hot salt and 200 mB water per second. At 16 rings, a paid pulse supports **212 mB water → 212 mB steam** per 100 mB salt. The default cap is 330 mB at 96 rings. Every bank returns 100 mB cold salt. Parallel banks share the same pulse heat allowance, and a standalone bank keeps its base rate.

## Read the plant

| Instrument | What to look for |
|---|---|
| Wellhead or Console | Attach a Create Display Link or wear Engineer's Goggles to see the dome seal, pressure, ring count and steam multiplier. A leak disables the wellhead ports. Follow the coordinates and the red dust marker to the missing block. |
| Pressure Relief Valve | The brass cap lifts during a vent. The valve hisses and releases a purple plume for about a second. Check the valve's pressure reading to see what the scrubber still has to clear. |
| Borehole window | Watch the charge accelerate toward the chamber through a windowed casing. A deep shaft can carry the charge beyond the normal viewing distance of the breech. |
| Cavity Dissolver | The shaft drives the drill. Check the Goggles for progress if it spins without cutting. A full Salt slot, a dry tank or an obstruction stops excavation. |
| Reaction Vat | A Display Link on any member reads output across the whole pool over the past second. White mist marks steam returning to water. Larger pools and colder airflow produce more mist. A blocked pool settles to idle and zero output even with its fans running. |

## Start and operate

For the minimum natural salt chamber, start with 6,000 mB cold salt for a 5,000 mB pulse. The tested plant carries 12,000 mB of water. Load standard charges through the top of the Drop Breech. Use a Hand Crank to turn the first feed pumps and valve until the Industrial Turbine takes over. The plant still needs fresh charges and space for Vent Gas.

**Assisted** starts a pulse when ready. A Create Fluid Valve under the Blast Valve is optional in Assisted and required in Manual. Use the close signal from the scrubber to reverse the valve through a Redstone Link and Gearshift.

**Manual** takes two rising edges. Pulse below the scrubber to spray, then wait for the release prompt before pulsing the Drop Breech. An early release is destructive. Extra edges during descent, detonation or valve hold are ignored.

## Recover a 1.0.2 plant

An old console enters Standby with an invalid structure. Take its remaining charges with an empty hand. Use empty buckets for whole buckets of stored fluid or pump from underneath for partial amounts. Drain all three reservoirs before sneak-wrenching the console. This recovery route closes once the new plant forms. Rebuild around a surface flange before reusing the machinery.

## Test fixtures

- [Three-part validation and recovery](../src/main/java/com/zet/modernindustry/gametest/PacerV2GameTests.java) covers the rounded and box cavities, broken shaft, roof leak, relief, mining and legacy inventory.
- [Surface layout](../src/main/java/com/zet/modernindustry/gametest/PacerPlantGameTests.java) includes the arched enclosure, lined cavity, exchanger and turbines. The hot outlet has a vertical Create Fluid Valve in the drive variant.
- [Self-powered variant](../src/main/java/com/zet/modernindustry/gametest/PacerSelfPoweredGameTests.java) uses natural Rock Salt, a hand crank, four Industrial Turbines and one Mega Steam Turbine. The test only finishes once ten pulses have settled, the valve has reopened and the powered scrubber has collected 2,500 mB.

## T8 and T9 verification · 28 December 2026

The [test log](diagnostics/pacer-v2-t89.txt) records both headless runs. Minecraft 1.21.1 passed all 153 required tests on Create 6.0.4-73 with NeoForge 21.1.172 and on the packaged JAR with Create 6.0.10, Ponder 1.0.82 and NeoForge 21.1.219. The isolated 6.0.10 launcher logged the same missing JetBrains annotation warning as the 1.0.2 harness. No GameTest failed.

| Mode | Crank removed at tick | Ten cycles settled at tick | Consecutive ticks at rated power |
|---|---:|---:|---:|
| Manual | 325 | 10,617 | 6,618 |
| Assisted | 326 | 10,624 | 6,625 |

Both versions returned the same measurements. Each plant held **75,776 SU gross across the two shaft speeds**, with a 65,536 SU Mega Steam Turbine and four 2,560 SU Industrial Turbines. The rigs drove their own pumps, fans, scrubber and valve plus two drills. Both drills broke their test blocks. The tests checked the 12,000 mB water and 6,000 mB salt totals every tick after commissioning and verified 2,500 mB of recovered gas at completion. The lined plant separately held full load for all 301 samples of its four-pulse run.

The 96-ring plant completed a 100-block drop across a console reload. Its exchanger waited at 329 mB of water, then produced 330 mB of steam once the final 1 mB arrived. The Dissolver resumed after a save with a full Salt slot and finished a 57-block cavity for 14,250 mB of water and 228 Salt. The pool tests cover a 64-block reservoir, a 65th vat staying separate, a blocked output and a recipe switch.

### Shader-free client check

The packaged mod ran in a separate Minecraft 1.21.1 world with Create 6.0.10. The observation camera was 81 blocks from the breech. The charge remained visible through the casing window during descent. After the pulse, the render bounds shrank back to the breech. A simulated gas load opened the real relief valve, transferring 600 mB to the dome. A Create motor drove the separate Dissolver demonstration, and three powered fans cooled the nine-vat reservoir. The motorless energy measurements above come from the two hand-started GameTests.

[Drill](diagnostics/pacer-v2/dissolver.png) · [Condenser](diagnostics/pacer-v2/condenser.png) · [Dome leak](diagnostics/pacer-v2/leak.png) · [Valve](diagnostics/pacer-v2/relief.png) · [Charge in descent](diagnostics/pacer-v2/drop.png)

The [release gallery](curseforge/PUBLISH_CHECKLIST.md#gallery) shows the arched dome, the descending charge, the mining rig, the cavity, the condenser and the turbine hall.
