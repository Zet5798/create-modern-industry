# PACER 2.1 review · bank controls and connected textures

The [initial measurements](diagnostics/pacer-21/measurements.txt) came from the earlier graphics preview. The changes below are in the development build. See the [operator guide](PACER_V2.md) for placement and fluid routing.

## Changes and regression coverage

1. **Keep the Flash Exchanger selection.** A new controller takes the selected mode, owning console and fractional work even if the steam tank is empty. The old westward expansion case switched Pressurized to Supercritical. It now stays Pressurized. On a split, each component keeps the mode, while only one receives the inventory. Different selected modes, different hot fluids or different plant links prevent a merge. [Bank formation](../src/main/java/com/zet/modernindustry/power/pacer/FlashExchangerBlockEntity.java)
2. **Spend heat on demand.** Previously an idle cell transferred all 1,000 heat units into hot fluid in five ticks. A blocked or simulated hot draw now leaves the cold return and heat available. North and south pumps share 200 mB/t per cell. Already heated fluid from a save drains first, without a second heat charge. Two odd-sized critical fills still yield the correct total after a save. [Accumulator](../src/main/java/com/zet/modernindustry/power/pacer/ThermalAccumulatorBlockEntity.java)
3. **Scale salt throughput.** Use integer work credit and recheck all four tanks and the depth bonus before each 100 mB batch. A blocked output cannot accumulate a burst. Goggles and Display Links report actual steam delivered to the buffer over the trailing 20 ticks. See the table below.
4. **Align port capacity and comparators.** Each tube exposes 32,000 mB per tank to Create. Excess left over after shrinking or loading an older save stays in the tank. The signal saturates at 15 and the inlet rejects further fills until it has room. [PowerPort](../src/main/java/com/zet/modernindustry/power/pacer/PowerPort.java)
5. **Show the correct falling charge.** A jade capsule with a bright center and two brass collars identifies a catalytic drop. The client uses separate standard, high-yield and catalytic models. Local drops save the tier and read legacy LocalHigh flags. Linked drops follow the console. Blast behavior is unchanged. [Drop state](../src/main/java/com/zet/modernindustry/power/pacer/PacerPortBlockEntity.java) · [Renderer](../src/main/java/com/zet/modernindustry/client/render/PacerRenderers.java)
6. **Correct operating guidance.** A single ring on Supercritical Steam produces 262,144 SU at 64 RPM using 8 mB per 5 ticks. A default catalytic pulse provides 37.5 percent of capacity before salt heating. Core heat must reach 80 percent to enter tier 4. Goggles show the projected tier before salt draws heat. [Tooltips](../src/main/java/com/zet/modernindustry/datagen/ModTooltips.java)
7. **Pause if the linked console is unavailable.** An unloaded owner no longer bypasses the normal heat threshold. The check leaves the missing chunk unloaded. Standalone operation and the critical-salt exemption still work.
8. **Settle the controls and save migration.** Drain steam and use an empty hand to cycle output. Existing 2.0 hot salt and the depth bonus remain intact. Migration starts the new heat reservoir at zero to avoid duplicate energy. [Version 2 migration test](../src/main/java/com/zet/modernindustry/gametest/PacerThermal21GameTests.java)

## Throughput in the default configuration

Each row measures 20 ticks with critical salt, enough water, Supercritical Steam selected and no depth bonus. The [thermal tests](../src/main/java/com/zet/modernindustry/gametest/PacerPhase2GameTests.java) also cover shrink, conflicting modes, a missing owner, simulated drains and the Threshold Switch. The [capsule tests](../src/main/java/com/zet/modernindustry/gametest/PacerPhase3GameTests.java) cover the projected tier and legacy drops.

| Tubes | Before, mB salt | After, mB salt | Steam produced, mB | Per tank, mB |
|---:|---:|---:|---:|---:|
| 1 | 400 | 400 | 30 | 32,000 |
| 2 | 600 | 800 | 60 | 64,000 |
| 3 | 1,000 | 1,200 | 90 | 96,000 |
| 4 | 2,000 | 1,600 | 120 | 128,000 |
| 5 | 2,000 | 2,000 | 150 | 160,000 |
| 6 | 2,000 | 2,400 | 180 | 192,000 |

## Bank artwork and showcase startup

The [bank artwork](diagnostics/pacer-21/banks.png) joins the outer jacket without hiding any socket. A live bank connects only to matching faces sharing its controller. The Ponder models can join without a running server. The [generator](../tools/thermal-art.cjs) builds nine 128×128 sheets and checks all 256 masks per face against the 47 reachable Create tile indices.

The first live run found a startup dependency in the [showcase](schematics/pacer-showcase.nbt). The primary water pump waited for the Mega Turbine, which needed water to make its first steam. Both the intake and the primary feed now run from the starter shaft. The [schematic audit](../tools/pacer-showcase.cjs) checks all six bootstrap pumps for that dependency.

A cold start with 1,000 mB of fuel in the engine, 64,000 mB of salt and no initial water or steam brought the main turbine to 524,288 SU. At tick 1,800 the engine had stopped, the backup Industrial Turbine was still driving the starter shaft and 1,023 kinetic blocks were turning. The separate auxiliary boiler needs a fuel supply. A finite run does not establish indefinite fuel or salt balance.

## Full assisted replay, Create 6.0.10

The [revised plant](diagnostics/pacer-21/campus.png) started without prefilled water or steam. The [operator guide](PACER_V2.md#start-the-pacer-21-showcase) lists the startup supplies. The two Mega Turbines delivered 524,288 and 131,072 SU simultaneously with two 2,560 SU Industrial Turbines. All three burners reached Seething. The spent-steam condenser peaked at 7 mB/s and the water-return relay held up to 14 mB. The secondary vat made synthetic fuel. At tick 2,100, 1,025 kinetic blocks were turning and none were broken or overstressed.

Three of the eight loaded catalytic capsules fired. The core entered tier 4 and cooled to tier 3. By the last sample the critical feed had stopped as intended, while the primary and pressurized exchangers still supplied steam. The console held 32 mB cold and 2,490 mB hot, below the 5,400 mB local interlock. It requested another 2,878 mB. Salt remained in external tanks and machine buffers. This check did not establish the next automatic pulse or steady-state salt balance. The Heavy Water tank reached 11,000 mB. The sampled Helium-3 tank remained empty, so this run does not demonstrate a net Helium-3 surplus.

[Run log](diagnostics/pacer-21/bank-verification.txt) · [Ponder bundle](diagnostics/pacer-21/ponder-bundle.png) · [Ponder storage](diagnostics/pacer-21/ponder-storage.png)
