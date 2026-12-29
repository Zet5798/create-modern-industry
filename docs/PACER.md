# PACER operator guide

Start with the [illustrated plant and cold-start instructions](PACER_SELF_POWERED.md) or [build a plant from scratch](PACER_V2.md). Recover a [1.x chamber](PACER_V2.md#recover-a-102-plant) before reusing its controls.

## Build the first chamber

1. Choose a 7 × 7 × 7 outer shell. Use all Rock Salt or a lined box. Keep the 5 × 5 × 5 interior clear. The alternative rounded cut uses a powered Cavity Dissolver in solid Rock Salt.
2. Center a Sump Drain in the floor. Aim the nozzles inward in the first two rows below the ceiling. Natural salt needs one or more, and a lined chamber needs at least two. The [mining guide](PACER_V2.md#build-from-the-bottom-up) gives the rounded cut's nozzle position.
3. Run 8–96 straight Borehole Casings from the ceiling ring up to the surface. Set the Wellhead Flange on the top casing and the Drop Breech above it. Keep the full drop path clear.
4. Build the [surface row](PACER_V2.md#connect-the-surface-controls) and enclose it with a floor, walls and roof. Include a Primary Heat Exchanger and Pressure Relief Valve inside. Keep the turbine hall outside. Check for leaks with Goggles before loading.

## Supply and return

| Connection | Direction and purpose |
|---|---|
| Wellhead Flange | Feed Molten Salt to a horizontal face. The underground nozzles spray from the shared supply. |
| Drop Breech | Insert `#modernindustry:pacer_charges` from the top or by hand. In Manual mode this is the second input. An unlinked Breech stores charges locally. A rising edge can drop one and damage blocks, including PACER panels. |
| Blast Valve | Pump hot salt out below. The outlet closes for the drop and hold. Never branch before this valve. |
| Primary Heat Exchanger | Pipe hot salt into its back and water into either side. Pump cooled salt from the bottom back to the Flange. Take steam from the front or top. |
| Gas Scrubber | Mount its intake directly against the console. Supply rotation from a side and draw Vent Gas from the top. The scrubber relays console interaction. |
| Industrial Turbine | Use any non-shaft face for steam or spent steam. Keep separate feed and exhaust runs. A full exhaust stops pipe-fed generation. |
| Mega Steam Turbine | Build a `5×5×1` frame of 16 casings around an open `3×3` interior with the controller centered. Attach a kinetic `Mega Turbine Shaft` (or Create shaft) to the front. Supply steam through the top-center casing (`y+2`) and drain spent steam below (`y−2`). Take 64 RPM from the front. Craft the turbine (`5×5`), shaft (`3×5`), and casings (`3×3`) exclusively in Create Mechanical Crafters. |
| Reaction Vat | Pump in Spent Steam. Use two fans at 64 RPM with ordinary air, or run both at 32 RPM over Packed Ice. Pump the water back to the exchanger. |

For a [self-powered plant](PACER_SELF_POWERED.md), start only the reversible valve, hot salt pump and small turbine feed pump with a Hand Crank. Let the turbine bank take over and drive the other equipment. A stationary turbine needs help starting its feed pump. Keep the 32 RPM turbine bank on a separate line from the Mega or use 2:1 gearing. Connect a Display Link for remote readings.

## First pulse

With a 7-block natural chamber, supply six buckets of Molten Salt at the Flange, eight buckets of water at the exchanger and four in reserve. Make room for Vent Gas and spent steam. Load one standard charge only after the seal check. Select Assisted and start the feed pumps. At 16 rings the exchanger can boil 212 mB of water per 100 mB of hot salt. Check for cold salt returning to the Flange and water returning from the vats before adding charges.

## Build the Create controls

**Load from above.** Place a Chute directly on the Drop Breech. Set a Depot as a Mechanical Arm input and the Chute as its output. Drive a small cog beside the arm. For a belt line, attach an inserting Brass Funnel to the side of the Chute. Keep the dome sealed around the feed. One magazine holds 16 standard charges or eight high-yield capsules. Empty-handed players can unload it. An empty Deployer leaves it alone.

**Choose a mode.** Right-click the console with a Wrench, or wrench the outward face of its attached scrubber. Do this before mounting a Link if access is tight. The lamp on a sealed chamber shows amber for Standby, green for Assisted and blue for Manual. Empty-hand use starts Assisted from Standby and stops an active mode. Stopping before an ordinary release cancels the request and retains the charge. Once the hatch releases, let the pulse finish.

**Add a reversible outlet.** Assisted works with the surface Blast Valve and plain pipe. To build the linked version, follow these steps.

1. Fit a Create Fluid Valve immediately under the Blast Valve. Its pipe runs vertically. Leave room below it for the hot line to turn toward the exchanger.
2. Connect its shaft through a Gearshift. Run it forward and check for positive RPM and an open valve in Goggles. The hand-started plant uses 32 RPM. A Clutch pauses the drive.
3. Put a transmitting Redstone Link on the outer face of the scrubber or the exposed console. Place its partner against the Gearshift and wrench that Link into receiver mode. Pick the same frequency pair on both. Give separate plants distinct pairs.
4. In Assisted the Link requests closure after spraying. The Gearshift reverses the drive. The signal stays high through the drop, flash and hold, then clears to reopen the line. A blocked drive waits with the charge still in the magazine.

### Manual mode

Select Manual and check the drive before loading a charge.

1. Pulse **below the Scrubber** to spray. The Redstone Links should reverse the Gearshift. At −32 RPM, expect at least ten ticks of reverse travel.
2. Wait for **Sealed · Power Drop Breech to release** in Goggles. Pulse the **Drop Breech** once. To cancel before release, use an empty hand on the controls.

**Powering a loaded Breech too early or while unlinked can drop a live charge.** Extra inputs during descent, detonation and hold are ignored. Wait until the line reopens before starting another cycle. If the Console chunk unloads, the linked Breech pauses access and waits for a new signal after loading.

### Monitoring and shutdown

**Read the plant.** Mount a Display Link on a free scrubber face to see gas recovery and console diagnostics. A Threshold Switch against the exposed console reads pressure from 0 to 4,000 mB. The scrubber's comparator reads recovered gas. A Smart Observer on a pipe detects matching flow.

**Shut down for pickup.** Stop the charge feed and divert cooled salt into a separate Create Fluid Tank. Use Goggles to check the batch size and supply only the shortfall for the last ordinary pulse. Keep the exchanger, cooling and gas recovery running until the chamber empties. Enter Standby, wait for the hold to finish and unload any spare charges from the Breech. Drain the scrubber before removing it. Shift-wrench the empty console before removing assembled panels.

## If it stops

| Reading or symptom | What to check |
|---|---|
| Invalid cavity or riser | Verify the floor drain, nozzle orientation, shell material and uninterrupted centerline. Count the ceiling casing. |
| Dome open | Find the red marker or read the coordinates in Goggles. Check the floor, penetrations, doors and roof. The Flange retains diagnostics while its fluid ports are disabled. |
| Waiting for salt | Follow the cold return from the exchanger bottom to a horizontal Flange face. Verify that the valve reopened after the hold. |
| Waiting for seal | Check the Gearshift receiver and the matching frequency on the transmitter. Verify negative RPM during closure. Never use the release input to clear a wait. |
| Gas pressure climbing | Check the Scrubber's shaft and overhead gas outlet. The Relief Valve moves gas into the dome. The Scrubber must clear both stores. |
| Steam bank stalled | Check water, spent steam and the condenser's measured output. A full exhaust stops generation. Restart a stopped feed line with the crank. |

## In-game references

Hold **W** on the Salt Dome Probe to start with the cavity. The Cavity Dissolver, Drop Breech and Pressure Relief Valve each open their own lesson first. Use **Shift** for summaries and **Ctrl** for controls where available. Craft a fresh Operator's Manual from a Book, Redstone and Salt for all 12 pages. It fits on a lectern.

[Compare raw steel, assembled teal and the braced Mega Turbine frame](diagnostics/pacer-v2/foundry-lineup.png). The copper behind the windows is a backdrop for checking glass visibility.

| Ponder lesson | What the cutaway shows |
|---|---|
| [Mining a PACER cavity](diagnostics/pacer-v2/ponder-cavity.png) | The Dissolver opens a rounded chamber, leaving room for the floor drain and inward nozzle. |
| [Solution Mining with the Cavity Dissolver](diagnostics/pacer-v2/ponder-dissolver.png) | Supply water and rotation above eight casings. A Funnel takes Salt out of the side. |
| [Drop Breech Safety and Charges](diagnostics/pacer-v2/ponder-breech.png) | An unlinked pulse drops a live charge. Check the Flange connection before loading. |
| [Managing Pressure with the Relief Valve](diagnostics/pacer-v2/ponder-relief.png) | Primary gas vents into the sealed room. Keep the Scrubber running. |
| [Sealing the surface plant](diagnostics/pacer-v2/ponder-dome.png) | A stepped arch seals the service room. A missing pane triggers a leak marker. |
| [Closing the salt and steam loops](diagnostics/pacer-v2/ponder-power.png) | The pump bank sends steam to turbines and returns condensed water to the exchanger. |
| [Running the surface plant in Manual mode](diagnostics/pacer-v2/ponder-manual.png) | Paired Links reverse the Gearshift before the release signal. |
| [Building the Mega Turbine Hall](diagnostics/pacer-v2/ponder-mega.png) | The outer ring provides the steam inlet and exhaust around the central output shaft. |
