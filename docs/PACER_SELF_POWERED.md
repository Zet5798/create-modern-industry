# PACER on its own turbine power

[Brick schematic](schematics/pacer-brick.nbt) · [Paper schematic](schematics/pacer-paper.nbt) · [Operator guide](PACER.md) · [Run log](diagnostics/self-powered/results.txt)

![Operating PACER plant with its mechanical drives, four Industrial Turbines and one Mega Steam Turbine](diagnostics/self-powered/plant-1900.png)

The plant can run its pumps, fans, scrubber and valve from its own turbines. Starting cold takes a **Create Hand Crank**. At rest the turbine bank has no steam, the feed pump has no rotation and the Fluid Valve cannot open. Once the first Industrial Turbine starts generating, remove the crank. The plant still consumes pulse charges. Manual mode still needs two separate signals per cycle.

## Build and start

The two files contain the same 456-block layout with different Redstone Link frequencies. Both support either mode. Place the desired file in the instance's `schematics` folder for Create. Use a clear **20 × 15 × 10** space, with access on all sides. The front is north in the unrotated layout. The coordinates below count from **(0, 0, 0)** at the lower northwest corner, in east, up, south order.

1. Check both Redstone Links. The link on the scrubber transmits, and the one on the Gearshift receives. Pair Rock Salt with Brick or Paper. Use a unique pair per nearby plant. Check the console for an assembled shell and keep the Drop Breech unpowered.
2. Check the **encased elbow at (10, 1, 4)** under the water tank. Only its west and south faces connect. A bare pipe here left all 4,000 mB of cooled salt in the exchanger and stopped the next pulse in both test plants. Keep the two Packed Ice blocks under the fan paths for adequate cooling at 32 RPM.
3. Start with **8 buckets of water in the exchanger, 4 in the reserve tank and 6 of Molten Salt in the chamber**. No boiler steam is needed. See [filling an empty build](#filling-an-empty-build).
4. Insert standard charges into the roof hatch. The test used ten. Select Assisted with an empty hand from Standby, or use a Wrench to select Manual.
5. Turn the [north-facing crank](diagnostics/self-powered/plant-302.png) at **(12, 6, 0)** in the direction that gives the valve **+32 RPM**. Keep turning through the first pulse and steam delivery. The starter consumes its entire 256 SU budget. Leave other loads off that line during startup.
6. In Assisted, the console handles the cycle. In Manual, give a short signal **under the scrubber** at (3, 6, 2) when ready. Wait for Goggles to show **Sealed · Power Drop Breech to release**, then pulse the **roof hatch** from (3, 11, 6) once. A premature hatch signal can drop a live charge. The schematics leave the signal positions open. Use a second operator or remote controls while cranking.
7. Once the first turbine supplies its own rotation, [remove the crank](diagnostics/self-powered/plant-345.png). Check for continued pump rotation. The small receivers fill before the Mega settles at full power. Keep the charge supply and Vent Gas outlet clear for longer runs.

### Filling an empty build

Keep the chamber in Standby while filling. These directions use temporary hand drives on Create pumps.

- **Water.** Put 8 buckets in the reserve tank. Temporarily replace the shaft at (10, 3, 4) with a north-facing Hand Crank on the pump cog. Turn until the water has reached the exchanger. Restore the shaft and put another 4 buckets in the tank.
- **Molten Salt.** Save the orientation of the return elbow at (7, 9, 6). Temporarily replace it with a west-facing Mechanical Pump feeding the nozzle. Put a tank containing 6 buckets of Molten Salt directly east of the pump. Put a small cog above the pump with its axis east–west and a crank on its east face. Pump all the salt into the chamber. Remove the temporary equipment and restore the elbow with its north and west connections.

## Power budget per plant

The four small turbines face north. The first is the one closest to the chamber. The drills let the test check the factory outputs under load.

| Shaft | RPM | Capacity | Measured demand | Equipment |
|---|---:|---:|---:|---|
| Industrial 1 | 32 | 2,560 SU | 256 SU | Hot salt pump, bank steam pump and reversible valve |
| Industrial 2 | 32 | 2,560 SU | 512 SU | Both exhaust pumps, both fans and condensate return |
| Industrial 3 | 32 | 2,560 SU | 640 SU | Scrubber, cooled salt return, reserve pump and Mega steam feed |
| Industrial 4 | 32 | 2,560 SU | 128 SU | Mechanical Drill |
| Mega | 64 | 65,536 SU | 256 SU | Mechanical Drill |
| **Total** | | **75,776 SU** | **1,792 SU** | **1,408 SU to run the plant and 384 SU for the drills** |

The separate shafts have **74,368 SU of combined spare capacity** before the drills, or **73,984 SU** with them running. If you leave the first three lines dedicated to plant services, the two factory outlets alone provide 68,096 SU before their drills. Use 2:1 gearing to match the shaft speeds before combining outputs. Check the rotation direction as well.

## Verification

28 December 2026 · Minecraft 1.21.1 · Modern Industry 1.0.2 · NeoForge 21.1.219 · Create 6.0.10 · Flywheel 1.0.6 · No shader loader or pack

A temporary helper ran the [two plants together](diagnostics/self-powered/plant-2100.png) in the client at 20 ticks per second. It filled the cold inputs once and simulated the crank turns and Manual redstone signals. Create handled rotation, stress, valve reversal and pumping. No Creative Motors or external steam sources were present. The same [plant tests](../src/main/java/com/zet/modernindustry/gametest/PacerSelfPoweredGameTests.java) exercise both modes on the GameTest server.

The crank started at tick 50. Manual took over at tick 319 and Assisted at tick 320. Each Gearshift briefly disconnects its valve output during reversal. The checks allow up to two consecutive stopped ticks during closing or reopening and keep checking both starter pumps. During each drop the valve must be reversing.

The helper placed [stone in front of both drills](diagnostics/self-powered/plant-3505.png) at tick 3,500. Both blocks were gone on each plant by tick 3,550. [The same view after drilling](diagnostics/self-powered/plant-3610.png) shows the loaded output shafts.

| In-game measurement | Assisted | Manual |
|---|---:|---:|
| Successful cycles and valve reversals | 10 | 10 |
| Hand Crank removed, tick | 320 | 319 |
| First tick at full capacity | 593 | 592 |
| Full capacity over all monitored ticks | 6,727 / 7,970 | 6,728 / 7,970 |
| Full capacity from tick 4,000 through 8,000 | 4,001 / 4,001 | 4,001 / 4,001 |
| Final Vent Gas recovered | 2,500 mB | 2,500 mB |
| Water and steam total | 12,000 mB | 12,000 mB |
| Salt total | 6,000 mB | 6,000 mB |
| Charges remaining | 0 | 0 |

The Mega's first bursts of output were intermittent while the cold receivers filled. Both process loops stayed powered. From tick 600 the test checked the three service networks every tick. From tick 4,000 it also checked both drill networks. Each network had exactly one generating source, its assigned turbine. Neither plant lost fluid in the 7,970 checks from ticks 31 through 8,000.

[All 35 in-game captures](diagnostics/self-powered/plant.jpg) · [Return pipework](diagnostics/self-powered/plant-3800.png) · [Measurements and checksums](diagnostics/self-powered/results.txt)

### Reloading the schematics

The files contain the blocks and the Link settings. They carry no fuel, fluids, active shaft speeds, saved controller positions or test helpers. The shell assembles after placement. Each file was read again through Create 6.0.10's schematic loader, then placed at its original orientation in a separate server test. The tests used Create's placement settings and Minecraft's structure placement, without testing Schematicannon material delivery or rotated copies.

The reload tests started from empty machinery. Temporary Hand Cranks ran the water and salt pumps described above. After filling from the tanks, the test restored the shaft and elbow, loaded ten charges and ran the same checks. Both the Brick layout in Assisted mode and the Paper layout in Manual mode completed all ten cycles and held full output for the last 4,001 ticks.

The 138 permanent GameTests passed with both Create 6.0.4-73 and 6.0.10. The two additional schematic replays brought the 6.0.10 run to 140 passing tests. Data generation and the build passed. The 1.0.2 JAR matches the copy used in the client. A development warning about a missing JetBrains annotation did not interrupt the run.
