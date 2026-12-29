# Start a self-powered PACER plant

[Brick schematic](schematics/pacer-brick.nbt) · [Paper schematic](schematics/pacer-paper.nbt) · [Surface layout](PACER_V2.md) · [Create controls](PACER.md#build-the-create-controls)

![Surface dome on the right, turbine hall and condenser on the left](curseforge/media/01-pacer-surface.png)

Each schematic contains **1,369 blocks in a 21 × 34 × 12 volume**. Both have a 7-block Rock Salt chamber, 16 casing rings, an arched containment dome, a six-vat condenser, four Industrial Turbines and one Mega Steam Turbine. The screenshot includes a viewing platform and an extra gantry around the hall. The files start with empty tanks and magazines, a Hand Crank and no Creative Motors. The only saved machine data is the Redstone Link pairing. Either plant can run in either mode.

## Build and start

1. Place an NBT file in your instance's `schematics` folder. Load it at a Create Schematic Table. Allow room to work on every side. **Excavate the interior and shaft first.** The files omit air and cannot clear existing terrain for you. The floor is 19 blocks above the bottom of the selection. Leave the two Mechanical Drills clear of anything valuable.
2. With the build unrotated, measure **east, up, south** from the lowest northwest corner (0, 0, 0). The Sump Drain is at (4, 0, 6), the Flange at (4, 22, 6) and the Console directly north. Inspect the chamber, dome seal and shaft with Goggles. If you remove a pane for access, replace it before filling or firing.
3. Check both Redstone Links. The one at (4, 22, 3) on the Scrubber transmits. The one at (3, 21, 6) on the Gearshift receives. Pair Rock Salt with Brick or Paper. Use a distinct pair on every nearby plant. Keep the Breech unpowered.
4. [Fill the plant](#filling-an-empty-build) in Standby. Only load charges after the dome seals. The test used **ten standard charges** in the Breech at (4, 23, 6). No stored steam is needed.
5. For Assisted, use an empty hand on the Console from Standby. For Manual, use a Wrench to select blue. Turn the north-facing crank at (13, 25, 1) so the Fluid Valve reads **+32 RPM** when open. Keep turning through the first pulse and steam delivery. The starter needs the entire 256 SU budget.
6. Assisted handles the sequence. In Manual, pulse (4, 21, 4) **below the Scrubber** when ready. Wait for **Sealed · Power Drop Breech to release** in Goggles. Then pulse (4, 24, 6) **above the Breech** once. Early power can release a live charge. The schematics leave both inputs open. Use remote controls or a second operator while cranking.
7. Once the first Industrial Turbine drives the starter line, remove the crank. Check that the pumps keep turning. Allow time for the small turbines to fill before the Mega reaches full speed. Keep supplying charges and extracting Vent Gas. The turbines power the plant's machinery, while each pulse consumes a new charge.

### Filling an empty build

Keep the controls in Standby. These steps reproduce the pump and crank sequence used to commission the exported files.

1. **Water.** Temporarily replace the shaft at (11, 22, 5) with a north-facing Hand Crank. Fill the reserve tank below it at (11, 21, 5) with eight buckets of water. Turn the crank until the exchanger at (11, 21, 7) holds 8,000 mB. Restore the shaft and leave four more buckets of water in the reserve tank. Keep the encased pipe at (11, 20, 5) connected only west and south.
2. **Molten Salt.** Put a temporary east-facing Mechanical Pump at (3, 22, 6), pointing into the Flange. Put a Fluid Tank immediately west at (2, 22, 6). Place a small cogwheel with an east–west axis above the pump and a west-facing Hand Crank above the tank, attached to the cog. Transfer six buckets of Molten Salt into the Flange.
3. Remove the temporary salt equipment, leaving the permanent return line east of the Flange intact. Confirm **6,000 mB of salt and 12,000 mB of water** across the plant. Check the two Packed Ice blocks in the fan paths and the unobstructed shaft above the relief valve.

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

The [2.0.0 verification record](diagnostics/pacer-v2-release.txt) includes two extra Create 6.0.10 tests that loaded the actual files through Create, placed them without rotation, pumped in the fluids and started the drives by hand. Brick ran in Assisted and Paper in Manual. Both finished ten cycles with ten valve reversals, 2,500 mB of recovered gas, the original water and salt totals, and both factory drills under load. This checks template placement and startup. A survival Schematicannon materials run was outside this test.

The [plant tests](../src/main/java/com/zet/modernindustry/gametest/PacerSelfPoweredGameTests.java) exercise the underlying drive networks on both supported test stacks. The service and factory lines have different speeds. Combined capacity is a sum across the networks.
