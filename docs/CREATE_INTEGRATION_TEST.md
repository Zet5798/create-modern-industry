# Create integration test · 26 December 2026

> **Historical report (pre-1.0.0).** `Refined Iron`/`Refined Copper` items were removed in `1.0.0`, and PACER moved to a surface-dome + borehole design in `2.0.0` (15 Ponder lessons). See [PACER_V2.md](PACER_V2.md) and [pacer-v2-release.txt](diagnostics/pacer-v2-release.txt).

[Plan](CREATE_INTEGRATION_PLAN.md) · [Player guide](PACER.md#build-the-create-controls) · [Recorded results and JAR checksum](diagnostics/create-integration.txt) · [World captures](foundry/integration/station.jpg)

**All nine machines ran together.** The same Minecraft client ran a new PACER plant with a linked valve, loaded two plants from before the update and played all 13 Ponder lessons with shader packs disabled.

![The workshop and power stations in Minecraft](foundry/integration/workshop-67.png)

## Workshop

The test rig supplied the ingredients once, then observed the machine states, inventories and shafts. At peak, five processing heads were working at the same time as the Vat, Burner, Engine and Turbine. The workshop used independent starter drives and inputs. It did not draw power from the test plant.

| Machine | In-world setup | Observed result |
|---|---|---|
| Electrolyzer | Basin with 1,000 mB water | 1,000 mB Hydrogen and 500 mB Oxygen |
| Electrorefining Cell | Crushed Iron and 250 mB water in a Basin | One Refined Iron Ingot |
| Hydraulic Press | Refined Iron Ingot on a Depot, 500 mB water in the press | One Refined Iron Plate on the Depot, 400 mB water left |
| Centrifuge | 500 mB Copper Sulfate Solution in a Basin | One Create Copper Nugget and 250 mB water |
| Precision Assembler | Refined Copper Plate, Gear Blank, Electron Tube and 250 mB Hydrogen in a Basin | One Industrial Component |
| Reaction Vat | Volatile Electrolyte, fan and snow cooling | 1,000 mB Synthetic Fuel |
| Fuel Burner | 1,000 mB Synthetic Fuel and 500 mB Oxygen below a Basin | Seething heat, 950 mB fuel left at the reading |
| Industrial Turbine | 1,500 mB steam, output shaft attached | 32 RPM, nonzero capacity, steam plus exhaust stayed at 1,500 mB |
| Fuel Engine | Four cylinders, Synthetic Fuel and output shaft | 32 RPM under fuel consumption |

## Power plant

[Full plant](foundry/integration/plant-331.png) · [Closer view](foundry/integration/plant-577.png) · [Plant fixture](../src/main/java/com/zet/modernindustry/gametest/PacerPlantGameTests.java)

The 7×7×7 chamber fed a heat exchanger, a Mega Steam Turbine and four Industrial Turbines. A fan-cooled Reaction Vat returned water. A powered scrubber recovered gas. A transmitting Redstone Link on the scrubber and a receiver on the Gearshift reversed a 64 RPM Create Fluid Valve. The linked plant ran in Assisted mode. The manual sequence ran separately in the [chamber tests](../src/main/java/com/zet/modernindustry/gametest/PacerCavityGameTests.java).

| Run | Observation |
|---|---|
| Packaged client, including startup | Two pulses used two of four charges and recovered 500 mB Vent Gas. All 731 consecutive samples retained 6,000 mB salt and 12,000 mB total water and steam. The turbines reached rated capacity in 514 samples. |
| Two older plants, copied from an earlier save | Both resumed after the second release and returned to idle. Each retained two charges, 500 mB recovered gas, 4,000 mB salt and 12,000 mB water and steam. No extra release occurred on load. |
| Four-pulse GameTest | Four reversals, final valve open, zero charges and 1,000 mB recovered gas. The Mega provided 65,536 SU and the four smaller turbines provided 10,240 SU at all 301 steady-state readings, every ten ticks from tick 500 through 3,500. Both fluid totals held throughout that window. |

**75,776 SU is gross generating capacity.** Separate Create Creative Motors powered the pumps, fans, scrubber and valve drive. Those networks registered 2,304 SU at the final reading. The test establishes operation with external drive power. It does not establish a self-starting plant or measure net output on a shared shaft.

## Ponder and client performance

The packaged 0.1.0 JAR ran under Minecraft 1.21.1, NeoForge 21.1.219, Create 6.0.10, Ponder 1.0.82, JEI 19.27.0.340, Sodium 0.8.13 and Iris 1.8.14-beta.1. Iris reported no active shader pack at entry, during measurement and at completion. The temporary client test harness ran in a separate installation and is absent from the JAR.

All 13 item lookups opened the expected scene and reached its end. Playback covered 8,675 scene ticks. The captures cover all 74 keyframes. Accelerated playback checked completion, captions and rendering. Normal-speed reading comfort was outside this check.

| Open Ponder on | Captured keyframes |
|---|---|
| [Nine machines and Engine Cylinder](foundry/integration/scenes.jpg) | 43 across ten lessons. [Workshop close-ups](foundry/integration/workshop-lessons.jpg) |
| [Cavity Liner](foundry/integration/chamber.jpg) | 12, including [roof loading](foundry/integration/story-cavity_liner-6.png) |
| [Gas Scrubber](foundry/integration/controls.jpg) | 13, including the [linked controls](foundry/integration/story-gas_scrubber-11.png) |
| [Mega Steam Turbine](foundry/integration/mega.jpg) | 6, including exhaust monitoring |

At 1280×720 on a Radeon RX 6600 XT with render and simulation distances of five chunks, the client rendered 3,966 frames in 20.70 seconds, averaging **191.6 FPS**. This short moving-camera sample includes the workshop and plant area. The graphics driver logged Flywheel vertex-variable warnings. No rendering failure appeared in the inspected frames and the run logged no errors.

## Repeating the checks

1. Run `./gradlew runData --offline --console=plain`, then `./gradlew build --offline --console=plain` as separate commands. Check the packaged block models, sprites, advancements and Ponder templates. All 91 referenced Create and bundled-library imports resolved against 6.0.10.
2. Run `./gradlew runGameTestServer --offline --console=plain` on the pinned NeoForge 21.1.172 and Create 6.0.4-73 stack. Repeat in a disposable copy with dome generation and all four PACER recipe switches disabled. **121 of 121 required tests passed in each configuration.** These tests prime their own inputs. Disabling crafting does not disable processing a supplied charge.
3. Restore the configuration and run `timeout 50s ./gradlew runServer --offline --console=plain`. The dedicated server reached ready state before the timed stop.
4. For the client check, use a test world with shader packs disabled. Assemble the [linked circuit](PACER.md#build-the-create-controls), prime the plant, supply the workshop as above and compare inventories and shaft speeds. Open each Ponder entry in the table. Use copies for save migration checks.

The [workshop tests](../src/main/java/com/zet/modernindustry/gametest/WorkshopIntegrationGameTests.java) exercise real Deployers, blocked buckets, partial canisters, four Item Drains, pumping, monitoring and Wrench pickup. The chamber tests also cover the Arm and Chute, Funnel, Deployer, pressure sensing, stalled drives, early and held inputs, reloads and cancellation before release.
