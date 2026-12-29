# Create: Modern Industry

Build a factory that runs on Create shafts. Start with a water-fed press over a Depot. Turn brine into chemicals, automate Precision Mechanisms and use the same pumps and belts to run a steam plant.

**Minecraft 1.21.1 · NeoForge · Requires Create · JEI optional**

## Project PACER in 2.0.0

A PACER plant starts underground. Find Rock Salt with the Salt Dome Probe or pack your own. Drive a Cavity Dissolver with rotation and water, and collect Salt as it cuts the chamber. Wrench a Borehole Casing to open a window and watch the charge fall.

At the surface, fit a Wellhead Flange and Drop Breech. Build a sealed room around the controls and a Primary Heat Exchanger. A stepped glass arch works. Engineer’s Goggles and Display Links show the seal, gas pressure and depth. A red marker points to a leak.

Each pulse heats Molten Salt. Pump it through the exchanger, send steam to the turbines and cool Spent Steam in a Reaction Vat. Return the water and cooled salt to use them again. A deeper borehole boils more water per batch, up to 330 mB per 100 mB of hot salt at 96 rings with default settings.

- **Assisted** handles the sequence when the plant is ready.
- **Manual** uses a Fluid Valve, Gearshift and paired Redstone Links. Pulse below the Scrubber, wait for the seal, then pulse the Drop Breech. Powering the Breech early or while unlinked can drop a live charge.
- **Mega Steam Turbine** uses 16 casings around a 5 × 5 frame. Feed steam at the top, drain the exhaust below and take up to 65,536 SU at 64 RPM from the front shaft. Keep the exhaust below three quarters for full power.

The Brick and Paper starter schematics include a cold-start plant with a Hand Crank. After startup, its turbines drive the pumps, fans, Scrubber and valve. Keep supplying charges and collecting Vent Gas.

**Updating from 1.x** — Back up your world first. Old freestanding chambers enter Standby. Drain stored charges and fluids from the old Console (linked in the footer below) and rebuild the controls above a cased shaft.

## Visual style

Create: Modern Industry uses the **Foundry 2027** art direction — an intentionally **modern industrial** look (machined steel, teal enamel, armored glass, brass collars, and crisp 16 × 16 atlas silhouettes) rather than classic retro wood-and-copper Create machinery. The custom visuals stay lightweight, readable at distance, and work with or without shaders.

## Nine machines for the factory floor

Mount each overhead machine two blocks above its work surface, leaving one clear block. All five work over Basins. The press also works over Depots and Belts.

| Machine | What you can automate |
|---|---|
| Hydraulic Press | Press ingots into sheets with water. Use oxygen for double sheets or ore roasting. |
| Electrolyzer | Split water or brine and route hydrogen separately from oxygen and chlorine. |
| Electrorefining Cell | Refine crushed iron, copper, gold or zinc in water or caustic solution. |
| Centrifuge | Separate materials in a Basin, recover copper and turn rotten flesh into leather. |
| Precision Assembler | Watch a gripper load a moving jig to make Precision Mechanisms, Electron Tubes and Industrial Components. |
| Reaction Vat | Build a connected pool of up to 64 vats. Blow air across it to condense steam or cool electrolyte into fuel. A Display Link reports actual throughput. |
| Fuel Burner | Heat a Basin or boiler with Synthetic Fuel and supply oxygen for a boost. |
| Industrial Turbine | Take steam from a boiler or a pipe and turn it into shaft power. |
| Fuel Engine | Run a radial engine on Synthetic Fuel or hydrogen. Add opposed cylinders and fan intakes for more liquid-fuel power. |

## Getting started

Hold **W** on a machine to open Ponder. There are **18 lessons**, including eight on PACER (with dedicated mini-scenes for the **Cavity Dissolver**, **Drop Breech**, and **Pressure Relief Valve**). Hold **Shift** for summaries and kinetic stats where applicable. Hold **Ctrl** on the Borehole Casing or Cavity Dissolver for controls. Start with the Salt Dome Probe, then the Wellhead Flange. Craft a **12-page Operator’s Manual** from a Book, Redstone and Salt and put it on a lectern.

The addon uses vanilla and Create metals, 12 fluids with bucket items, 19 advancements and configurable recipes. It adds Rock Salt deposits in new terrain. Power stays in Create’s kinetic networks.

Install on both client and server. Tested with Create 6.0.4-73 on NeoForge 21.1.172 and Create 6.0.10 on NeoForge 21.1.219. JEI adds recipe, cooling and fuel references.

[Operator guide](https://github.com/Zet5798/create-modern-industry/blob/main/docs/PACER.md) · [Starter schematics](https://github.com/Zet5798/create-modern-industry/blob/main/docs/PACER_SELF_POWERED.md) · [1.x recovery guide](https://github.com/Zet5798/create-modern-industry/blob/main/docs/PACER_V2.md#recover-a-102-plant) · [Modpack API](https://github.com/Zet5798/create-modern-industry/blob/main/docs/MODPACK_API.md) · [Source](https://github.com/Zet5798/create-modern-industry) · [Report a bug](https://github.com/Zet5798/create-modern-industry/issues) · [MIT License](https://github.com/Zet5798/create-modern-industry/blob/main/LICENSE)
