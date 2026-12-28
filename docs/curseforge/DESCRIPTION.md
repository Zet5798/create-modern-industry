# Create: Modern Industry

**Pure kinetic engineering at factory scale.** Push **Create** from workshops into **pulsed thermal power** with **Project PACER** and its **`5×5×1` Mega Steam Turbine** (`65,536 SU @ 64 RPM`) — supported by five overhead processing actors, a closed-loop Rankine steam plant, and radial liquid-fuel engines.

**Zero FE power networks · Zero new metallic ore generation** *(only non-ore Overworld Rock Salt Domes)* **· Zero oil content.**

> **A Note on the Visual Style**  
> Yes — the graphics are **intentionally modern**. Rather than mimicking rough cobblestone-and-timber contraptions, *Create: Modern Industry* adopts its own **Foundry 2027** art direction: crisp teal enamel housings, dark recessed steel panels, warm weathered copper, aged brass bearings, and a sleek octagonal cyan-core emblem. The goal is precision contemporary industrial hardware that still honors Create's unmistakable silhouettes, exposed shafts, and readable moving parts — looking right at home when your factory scales up to high-energy thermal reactors and a 12-blade Mega Turbine.

---

## Headliner: Project PACER *(Pulsed Thermal Power)*

Build a variable-size **hollow pulse chamber** (`7×7×7` up to `15×15×15`, odd widths/depths) that superheats circulating **Molten Salt** in discrete, controllable shots and feeds a two-speed steam plant.

- **Containment & Backing:** Assemble `Cavity Liners`, `Armored Viewports`, a roof `Drop Breech`, inward-facing `Spray Nozzles`, a floor `Sump Drain`, a bottom `Blast Valve`, and one outward-facing `PACER Console`. Cover at least `60%` of the flat outer shell with **any of the 16 vanilla concrete blocks** (`1.15×` yield) or **Rock Salt** (`1.35×` yield) from natural Overworld **Rock Salt Domes** — scaling pulses up to `27,000 mB` of `Superheated Molten Salt` with a `High-Yield Fusion Capsule` (`2.5×` multiplier).
- **Native Create Controls & Automation:**
  - Load charges through the roof using a **Chute** + **Mechanical Arm**, **Brass Funnel**, or **Deployer** (`16` standard charges or `8` capsules per magazine).
  - **Wrench-selectable modes** indicated by a live status lamp: **Standby** (amber), **Assisted** (green), and **Manual** (blue).
  - **Standalone & Manual `Drop Breech` Bomb Mechanics:** Load `#modernindustry:pacer_charges` into **any** `Drop Breech` — even without a completed cube or console! Powering an unlinked or incomplete `Drop Breech` with a rising redstone edge opens the hatch, drops a spinning charge straight down, and detonates destructively (`6.0` Standard / `12.0` High-Yield Capsule, breaking normal blocks **and** nearby PACER panels!). In **Manual** mode, **Pulse 1** (below the `Gas Scrubber`) sprays and seals the valve, and **Pulse 2** (rising redstone edge on the **`Drop Breech`**) fires safely — triggering Pulse 2 early or without salt drops a live bomb! *(Formed `Standby`/`Assisted` chambers remain safe unless an operator arms Force-Fire, and servers can toggle `pacer.destructiveFailures`.)*
  - Wire a transmitting **Redstone Link** on the `PACER Console` or `Gas Scrubber` to a **Gearshift** and vertical **Create Fluid Valve** below the `Blast Valve` for synchronized valve closure, release, and reopen cycles.
  - Monitor everything with **Engineer's Goggles**, **Threshold Switches** (`0–4,000 mB` gas pressure), comparators, and **Display Links**.
- **Built-in Onboarding:** Includes **4 dedicated PACER Ponder lessons** (including the full step-by-step **`Operating PACER in Manual mode`** walkthrough), the **JEI `PACER Thermal Loop`** tab, and a lectern-ready **`PACER Operator's Manual`** (`Book` + `Redstone` + `Salt`, 8 translatable pages).
- **Safety & Config:** Destructive failures are **on by default** (dry-firing, breached walls, or unvented overpressure can rupture the shell) — server admins can toggle `pacer.destructiveFailures`, `pacer.generateDomes`, and client screen shake/flash effects (`pacer.shake`, `pacer.flashes`) independently.

---

## Headliner: The `5×5×1` Mega Steam Turbine

Turn your PACER steam header into endgame rotational power with a centerpiece multiblock built for **Mechanical Crafters** and massive shaft halls.

- **`5×5×1` Hollow Ring Architecture:** Frame `16` outer **`Mega Turbine Casings`** around an open **`3×3` interior** with the **`Mega Turbine`** controller centered. Feed **`Steam`** into the top-center casing (`y+2`) and drain **`Spent Steam`** from the bottom-center casing (`y−2`).
- **Modern Mechanical Silhouette:** Features an oversized `3×3` octagonal copper-and-brass shroud with four corner gussets, a **12-blade spinning rotor**, and a thickened kinetic **`Mega Turbine Shaft`** (`0.0 SU` relay block) driving forward out of the bearing.
- **`65,536 SU` at `64 RPM`:** Holds full output while exhaust stays below `75%` full (`80%` above that; halts completely when full so closed-loop condensing matters). Pair a **Threshold Switch** with your exhaust buffer to spin up extra cooling fans, and use a `2:1` gear ratio to link `32 RPM` `Industrial Turbine` banks.
- **Mechanical Crafter-Only Endgame Recipes:**
  - **Mega Turbine Casing (`×8`)** — `3×3` Mechanical Crafter grid
  - **Mega Turbine Shaft (`×2`)** — `3×5` Mechanical Crafter grid
  - **Mega Steam Turbine (`×1`)** — `5×5` Mechanical Crafter grid *(requires `Industrial Turbine`, `Industry Core`, `Mega Turbine Shaft`s, casings, and a `High-Yield Fusion Capsule`)*

> **Piping Tip:** Do not chain two Create `Mechanical Pump`s in series on a single steam line — give the `Mega Steam Turbine` its own dedicated branch off the `Primary Heat Exchanger`'s second steam port.

---

## Five Overhead Create Processing Actors

No magical single-block boxes with hidden inventory grids. All five processing machines mount **2 blocks above** real Create **`Basin`s**, **`Depot`s**, or **`Belt`s**, leaving one clear air block for pistons, dipping chains, electrodes, centrifuge rotors, and gantry grippers to move visibly.

| Machine | What It Does |
|---|---|
| **Hydraulic Press** | Water-presses iron/copper ingots into Create sheets (`1:1`). Oxygen boosts yield to **`2×` sheets** or roasts raw iron/copper/gold/zinc (`1` ingot + `50%` bonus ingot, merging cleanly on Belts/Depots). Forges **`Gear Blank`** over a Basin (`2` iron/copper sheets + Water). |
| **Electrolyzer** | Splits Water or Brine (`Salt`) into **`Hydrogen`**, **`Oxygen`**, **`Chlorine`**, and **`Caustic Solution`**. Hardware-isolated side ports keep `Hydrogen` (`BACK`/`LEFT`) separate from `Oxygen`/`Chlorine` (`FRONT`/`RIGHT`). |
| **Electrorefining Cell** | Lowers a dipping chain hoist holding crushed raw Iron, Copper, Gold, or Zinc directly into Water (`1:1`) or Caustic baths (**`1` guaranteed ingot + configurable `50%` bonus ingot**, plus `Copper Sulfate Solution` from copper). |
| **Centrifuge** | Drops a spinning perforated basket into a Basin to separate Gravel, Soul Sand, Mud, Magma Cream, Rotten Flesh (+ Caustic → Leather), Copper Sulfate, and Caustic Solution. |
| **Precision Assembler** | Screw-driven gripper lifts real Basin components onto a moving jig with Hydrogen for deterministic **`Precision Mechanism`**, **`2× Electron Tube`**, and **`Industrial Component`** crafting. |

---

## Rankine Steam Loop & Radial Fuel Engines

Bridge early-game workshops and late-game PACER megaplants with two scalable kinetic power tiers:

- **Reaction Vat:** Open-topped multiblock cooling/condensing pool (`1×1` up to `25` connected blocks), accelerated by Create `Encased Fan` airflow over Snow/Ice (`2×`) or Packed/Blue Ice (`3×`). Runs `Volatile Electrolyte → Synthetic Fuel` and condenses `Steam`/`Spent Steam → Water` (`1:1`).
- **Fuel Burner:** Liquid-fueled Create `BoilerHeater` placed under a `Basin` or `Fluid Tank` multiblock — **`KINDLED`** on Synthetic Fuel, **`SEETHING`** with Oxygen boost, or **`SMOULDERING`** on emergency gas.
- **Industrial Turbine:** Accepts piped `Steam` or mounts directly onto a heated boiler tank (`4+` tanks, water feed, whistle/engine). Keeping `Spent Steam` drained below `75%` grants a **`+25%` SU bonus** (`2,560 SU` pipe-fed, up to `5,120 SU` mounted by default).
- **Fuel Engine & Engine Cylinders:** Starts at `1,024 SU @ 32 RPM` on Synthetic Fuel. Bolt on opposed pairs of **`Engine Cylinder`s** and inward-facing **`Encased Fan`s** (`32+ RPM`) to scale all the way to **`8,192 SU @ 32 RPM`**. Emergency Hydrogen runs the base hub at `256 SU @ 16 RPM` (strictly below electrolysis cost — zero perpetual motion).
- **Fuel Canister:** Portable `4,000 mB` pressurized tank compatible with Create Spouts, Item Drains, tanks, and right-click refueling/siphoning.

---

## Clean Materials, Fluids & Modpack Support

- **Pure Vanilla & Create Materials:** Uses vanilla ingots and all 16 `minecraft:*_concrete` blocks alongside Create sheets and casings — zero decorative building-block bloat and zero duplicate refined metal tiers.
- **12 Fluids, Every Single One Bucketed:**
  - *6 Placeable Liquids:* `Caustic Solution`, `Copper Sulfate Solution`, `Volatile Electrolyte`, `Synthetic Fuel`, `Molten Salt`, `Superheated Molten Salt`
  - *6 Virtual Gases* *(real bucket items for Create `Smart Fluid Pipe` filters & Spouts, no floating gas blocks)*: `Hydrogen`, `Oxygen`, `Chlorine`, `Steam`, `Spent Steam`, `Vent Gas`
- **Built for Players & Modpack Makers:**
  - **14 Ponder lessons** · **19 advancements** · **Full JEI integration** (chance badges, Blaze heat bars, `Vat Cooling`, `Generator Fuels`, `PACER Thermal Loop`) · **Display Link** sources & comparator outputs
  - Fully **data-driven NeoForge recipe & tag API** (`vat_cooling`, `#modernindustry:turbine_fuels`, `#engine_fuels`, `#gas`, `#pacer_concrete_backing`, `#pacer_charges`, plus per-recipe config toggles and NeoForge load conditions)

---

## At a Glance & Requirements

| Property | Value |
|---|---|
| **Minecraft** | `1.21.1` |
| **Mod Loader** | `NeoForge 21.1.172+` |
| **Required Mod** | **Create `6.0.4–6.0.10+`** *(Ponder & Flywheel included)* |
| **Optional Mod** | **JEI** *(recommended for chance badges, `Vat Cooling` & `PACER Thermal Loop`)* |
| **Environment** | Client & Server |
| **Quick Start** | Hold Ponder (`W`) on **Cavity Liner**, **Gas Scrubber**, **Blast Valve**, or **Mega Steam Turbine**, and craft the **PACER Operator's Manual** (`Book` + `Redstone` + `Salt`). |

---

## Links & License

- **Source Code:** [GitHub — Zet5798/create-modern-industry](https://github.com/Zet5798/create-modern-industry)
- **Bug Reports & Feedback:** [Issue Tracker](https://github.com/Zet5798/create-modern-industry/issues)
- **Documentation:** [PACER Operator Guide](https://github.com/Zet5798/create-modern-industry/blob/main/docs/PACER.md) · [Modpack API](https://github.com/Zet5798/create-modern-industry/blob/main/docs/MODPACK_API.md) · [Balance Notes](https://github.com/Zet5798/create-modern-industry/blob/main/docs/BALANCE.md)
- **License:** [MIT License](https://github.com/Zet5798/create-modern-industry/blob/main/LICENSE)
