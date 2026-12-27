# PACER operator guide

Build a pulse-powered plant that turns one heat source into two separate shaft speeds. Use **Cavity Liner**, **Gas Scrubber** and **Mega Steam Turbine** in Ponder to open the three lessons directly. In JEI, look up the **PACER Thermal Loop** for the material balance.

[See the linked plant and workshop](CREATE_INTEGRATION_TEST.md) · [Original plant benchmark](PACER_TEST.md)

## Build the first chamber

1. Set a Blast Valve facing straight down below the center of the floor. Put the Sump Drain immediately above it. Leave room under the valve for a pipe.
2. Build a hollow 7×7×7 outside shell. That takes 218 wall positions. Reserve five of them for one drain, one breech, two nozzles and one console. Use Cavity Liner or Armored Viewport in the other 213 positions. Nothing goes inside the 5×5×5 void.
3. Put the Drop Breech at the roof center. Stand outside facing the chamber to install the console on a side wall and the nozzles on either of the top two wall rows below the roof. Keep them away from edges. The console faces you and the nozzles point inside.
4. Look through Engineer's Goggles to check the seal. If a location is missing, fix it before loading. Leave the outside unbacked for the first 4,000 mB batch. For sustained operation, start with 6,000 mB in the loop. The extra 2,000 mB keeps the exchanger supplied during the next drop and valve hold.
5. For later builds, use odd widths and depths from 7 to 15 and any height from 7 to 15. Cover at least 60% of the flat liner and window panels with Rock Salt or any Minecraft concrete block directly outside. Check the console again. More heat per charge needs more salt up front.

## Supply and return

| Connection | Direction and purpose |
|---|---|
| Spray Nozzle | Pump cold Molten Salt into the outside face of either nozzle. Both reach the same 64-bucket buffer. |
| Drop Breech | Insert a charge from the top or by hand. Keep the redstone input above it unpowered during normal operation. |
| Blast Valve | Pump hot salt out below. The outlet closes for the drop and hold. Never branch before this valve. |
| Primary Heat Exchanger | Pipe hot salt into its back and water into either side. Pump cooled salt from the bottom back to a nozzle. Take steam from the front or top. |
| Gas Scrubber | Mount its intake directly against the console. Supply rotation from a side and draw Vent Gas from the top. The scrubber relays console interaction. |
| Industrial Turbine | Use any non-shaft face for steam or spent steam. Keep separate feed and exhaust runs. A full exhaust stops pipe-fed generation. |
| Mega Steam Turbine | Build a `5×5×1` frame of 16 casings around an open `3×3` interior with the controller centered. Attach a kinetic `Mega Turbine Shaft` (or Create shaft) to the front. Supply steam through the top-center casing (`y+2`) and drain spent steam below (`y−2`). Take 64 RPM from the front. Craft the turbine (`5×5`), shaft (`3×5`), and casings (`3×3`) exclusively in Create Mechanical Crafters. |
| Reaction Vat | Pump in Spent Steam. Blow air across the pool using two independent fans at 64 RPM. Pump the water back to the exchanger. |

Start the pumps, cooling fans and scrubber from a separate kinetic source. Power from a stationary turbine cannot start its own feed pump. Keep the 32 RPM turbine bank on a separate line from the Mega or use 2:1 gearing. Connect a Display Link for remote readings.

## First pulse

- Pack four Salt into Rock Salt or mine a dome in new Overworld terrain. Mix 16 Rock Salt in heated batches to make 4,000 mB of Molten Salt, or 24 for the sustained setup. A chilled Vat can cool surplus hot salt at the cost of the steam output.
- Sequence a Sturdy Sheet through a Deployer with TNT, a Spout with 500 mB Hydrogen, a Salt Deployer and a press. Repeat the whole sequence twice in total. Feed one Standard Pulse Charge to the breech.
- Prime the steam side as well as the salt side. Four empty small turbines can retain up to 8,000 mB of steam in their inlets. For a shared header, fill their receivers with ordinary boiler steam and put another 4,000 mB of water in the exchanger. Open the returns before engaging the chamber.
- Right-click the console or attached scrubber with an empty hand to start Assisted operation. A falling charge, closed valve and rising heat show the shot. Salt turns hot once, then becomes available as the valve reopens. The console waits for the cooled salt and enough room for the next shot.
- Recover 500 mB Vent Gas from two standard shots. A second assembly sequence upgrades a standard charge with an Industry Core, that gas, a Refined Iron Plate and a final press. Use one capsule to craft the Mega controller. A capsule used as fuel heats 2.5 times as much salt and recovers 500 mB of gas.

## Build the Create controls

**Load from the roof.** Place a Chute directly on the Drop Breech. Set a Depot as a Mechanical Arm input and the Chute as its output. Drive a small cog beside the arm. For a belt line, attach an inserting Brass Funnel to the side of the Chute. Keep all four roof panels around the breech intact. One magazine holds 16 standard charges or eight high-yield capsules. Empty-handed players can unload it. An empty Deployer leaves it alone.

**Choose a mode.** Right-click the console with a Wrench, or wrench the outward face of its attached scrubber. Do this before mounting a Link if access is tight. The lamp on a sealed chamber shows amber for Standby, green for Assisted and blue for Manual. Empty-hand use starts Assisted from Standby and stops an active mode. Stopping before an ordinary release cancels the request and retains the charge. Once the hatch releases, let the pulse finish.

**Add a reversible outlet.** Assisted works with the original Blast Valve and plain pipe. To build the linked version, follow these steps.

1. Fit a Create Fluid Valve immediately under the Blast Valve. Its pipe runs vertically. Leave room below it for the hot line to turn toward the exchanger.
2. Connect its shaft through a Gearshift. Run it forward and check for positive RPM and an open valve in Goggles. The test plant uses 64 RPM. A Clutch pauses the drive.
3. Put a transmitting Redstone Link on the outer face of the scrubber or the exposed console. Place its partner against the Gearshift and wrench that Link into receiver mode. Pick the same frequency pair on both. Give separate plants distinct pairs.
4. In Assisted the Link requests closure after spraying. The Gearshift reverses the drive. The signal stays high through the drop, flash and hold, then clears to reopen the line. A blocked drive waits with the charge still in the magazine.

**Time it yourself.** Select Manual, fit the valve drive and put a button on the underside of the scrubber. Give one pulse to start spraying. Wait for the sealed message in Goggles, then give a second pulse to release. A held button, an early pulse or reloading a powered input cannot substitute for a fresh release. The line must reopen before the next cycle. Both modes use the same salt, gas and pressure checks. For a dedicated step-by-step walkthrough, open **Operating PACER in Manual mode** in Ponder on the console, scrubber or blast valve, or craft a lectern-ready **PACER Operator's Manual** (`Book` + `Redstone` + `Salt`).

**Read the plant.** Mount a Display Link on a free scrubber face to see gas recovery and console diagnostics. A Threshold Switch against the exposed console reads pressure from 0 to 4,000 mB. The scrubber's comparator reads recovered gas. A Smart Observer on a pipe detects matching flow.

**Shut down for pickup.** Stop the charge feed and divert cooled salt into a separate Create Fluid Tank. The spray nozzles only accept salt. Use Goggles to check the batch size and supply only the shortfall for the last ordinary pulse. Keep the exchanger, cooling and gas recovery running until the chamber empties. Enter Standby, wait for the hold to finish and unload any spare charges from the breech. Drain the scrubber before removing it. Shift-wrench the empty console before removing assembled panels.

## If it stops

| Symptom | First check |
|---|---|
| No pulse after loading | Read the exact salt shortfall, gas pressure and phase in goggles. The cooldown is a minimum wait. |
| Waiting for the valve | Check the pipe axis, Link frequency, receiver mode, drive direction and stress. Resume forward rotation after the hold. |
| Hot line stops | Inspect both exchanger outputs. The exchanger waits if either output is full. |
| Small turbines spin but the Mega stays dry | Check total water inventory, that the inner `3×3` around the controller is open air, that steam enters the top-center casing (`y+2`), and do not chain two `Mechanical Pump`s in series on one steam line (give the Mega its own branch off the exchanger's second steam port). |
| Exhaust full | Check pump direction and cooling air. A stalled turbine resumes when exhaust can leave. |
| Gas pressure holds | Clear the scrubber output and verify the shaft is turning. |
| Chamber chunk missing | Load the entire shell and its adjacent connections. The controller pauses until it can inspect them safely. |

**Destructive failures are on by default.** Switch to standby and wait for the active cycle to finish before breaking a wall, outlet or breech. Operators can arm one override by crouch-clicking the idle console with an empty hand. A new signal above the breech within ten seconds forces the shot. Dry, breached or overpressured operation can rupture the wall or sump. Servers can set `pacer.destructiveFailures = false` in `modernindustry-common.toml`. Clients can disable `pacer.shake` and `pacer.flashes` independently.

[Balance](BALANCE.md) · [Data and configuration](MODPACK_API.md) · [Create controls](CREATE_INTEGRATION_PLAN.md)
