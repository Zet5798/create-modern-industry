# Create: Modern Industry

A kinetic-first **Create** addon for Minecraft `1.21.1` (NeoForge) that upgrades ordinary Minecraft and Create materials into higher yields, deterministic bulk parts, everyday chemical processing, scalable liquid-fueled steam power, and **Project PACER** pulsed thermal power — with zero FE power networks, zero new metallic ore generation (only non-ore Rock Salt Domes), and zero oil content.

**Mod ID:** `modernindustry`  
**Display name:** `Create: Modern Industry`  
**Version:** `1.0.2` · [Download Latest Release](https://github.com/Zet5798/create-modern-industry/releases/latest)

**Target:** Minecraft `1.21.1` · NeoForge `21.1.172+` · Create `6.0.4–6.0.10+` · Optional: `JEI`

---

## Highlights

1. **Five Overhead Create Processing Actors** *(mounted 2 blocks above real `Basin`s, `Depot`s, or `Belt`s)*
   - **Hydraulic Press** — leave one clear block above a Depot, Belt, or Basin. Water presses iron/copper ingots into Create sheets (`1:1`). Oxygen presses ingots into `2×` sheets or roasts raw ore (`1` ingot + `50%` bonus ingot). Over a Basin, two iron/copper sheets + Water forge a `Gear Blank`. Identical rolled outputs merge cleanly onto one Belt/Depot stack.
   - **Electrorefining Cell** — dips crushed raw Iron, Copper, Gold, and Zinc into Water (`1:1` ingot) or Caustic baths (`1` guaranteed ingot + configurable chance-based bonus ingot, default `50%`; copper also outputs `Copper Sulfate Solution`).
   - **Electrolyzer** — splits Water or Brine (`Salt`) into Hydrogen, Oxygen, Chlorine, and Caustic Solution, isolating `Hydrogen` (`BACK`/`LEFT`) from `Oxygen`/`Chlorine` (`FRONT`/`RIGHT`).
   - **Centrifuge** — separates Gravel, Soul Sand, Mud, Magma Cream, Rotten Flesh (+ Caustic → Leather), Copper Sulfate, and Caustic Solution inside the Basin.
   - **Precision Assembler** — a screw-driven gripper transfers actual Basin components to a lifting jig using Hydrogen to assemble `Precision Mechanism`, `2× Electron Tube`, and `Industrial Component`.

2. **Rankine Steam Plants & Radial Fuel Engines**
   - **Reaction Vat** — open-topped cooling/condensing pool (`1×1` up to `25` connected blocks) cooled by Create `Encased Fan` + Snow/Ice (`Volatile Electrolyte → Synthetic Fuel`, `Steam`/`Spent Steam → Water`).
   - **Fuel Burner** — liquid-fueled Create `BoilerHeater` placed under a `Basin` or `Fluid Tank` multiblock (`KINDLED` on Synthetic Fuel, `SEETHING` with Oxygen boost, `PASSIVE` gas buffer).
   - **Industrial Turbine** — pipe in Steam or mount onto a heated boiler tank (`4+` tanks, water feed, whistle/engine). Draining `Spent Steam` below `75%` grants `+25%` SU.
   - **Fuel Engine & Engine Cylinders** — starts at `1,024 SU` (`32 RPM`) on Synthetic Fuel. Add opposed pairs of `Engine Cylinder`s and inward-facing `Encased Fan`s for up to `8,192 SU` at `32 RPM`. Emergency Hydrogen runs the base engine at `256 SU` / `16 RPM`.
   - **Fuel Canister** — portable `4,000 mB` pressurized tank compatible with Create Spouts, tanks, and right-click refueling/siphoning.

3. **Project PACER (Endgame Pulsed Thermal Power)**
   - Variable-size hollow `7³–15³` pulse chambers using `Cavity Liner`, `Armored Viewport`, `Drop Breech`, `Spray Nozzle`, `Sump Drain`, `Blast Valve`, and `PACER Console` (with `Rock Salt` or any of the 16 vanilla Minecraft concrete blocks as backing for chambers larger than `7³`).
   - Native Create integration: Chutes, Mechanical Arms, Brass Funnels, Deployers, Wrench-selectable `Standby`/`Assisted`/`Manual` modes, Redstone Links + Gearshift + reversible `Create Fluid Valve`, Threshold Switches, and Display Links.
   - **Real Drop Breech bomb hazard:** unlinked or incomplete `Drop Breech` blocks store `#modernindustry:pacer_charges` locally and drop a live destructive bomb (`6.0` Standard / `12.0` Capsule, breaking normal blocks and PACER panels) on a rising redstone edge. In **Manual** mode, Pulse 1 (below scrubber) seals the valve and Pulse 2 (redstone on `Drop Breech`) fires safely — early/unready triggers detonate destructively!
   - Dedicated **`pacer_manual` Ponder lesson** and lectern-compatible **`PACER Operator's Manual`** (`Book` + `Redstone` + `Salt`, updated for `Drop Breech` Pulse 2 and hazard warnings).
   - **`5×5×1` Mega Steam Turbine** — `16` outer casings around an open `3×3` interior with a `3×3` octagonal shroud, 12-blade spinning rotor, thickened kinetic `Mega Turbine Shaft` (`0.0 SU` relay), and up to `65,536 SU` at `64 RPM`. Crafted exclusively in Create **Mechanical Crafters** (`5×5`, `3×5`, `3×3`).
   - Natural non-ore **Rock Salt Domes** in new Overworld terrain (configurable), plus heated salt packing/mixing recipes.

4. **Pure Vanilla & Create Materials**
   - Uses vanilla Minecraft ingots/concrete and Create sheets/casings directly — zero decorative building-block bloat and zero duplicate refined metal tiers.
   - **12 fluids with buckets:** 6 placeable liquids (`caustic_solution`, `copper_sulfate_solution`, `volatile_electrolyte`, `synthetic_fuel`, `molten_salt`, `superheated_molten_salt`) and 6 virtual non-placeable gases (`hydrogen`, `oxygen`, `chlorine`, `steam`, `spent_steam`, `vent_gas`) usable in Create `Smart Fluid Pipe` filters and Spouts.
   - **14 Ponder lessons**, **19 advancements**, JEI categories (chance badges, heat bars, `Vat Cooling`, `Generator Fuels`, `PACER Thermal Loop`), and Display Link sources.

---

## Foundry Visuals & Media

- [Watch the Precision Assembler](docs/foundry/gantry.mp4) · [See the radial Fuel Engine](docs/foundry/radial.mp4) · [Workshop guide](docs/WORKSHOP.md)
- [Build and commission PACER](docs/PACER.md) · [Self-powered plant and schematics](docs/PACER_SELF_POWERED.md) · [Create controls guide](docs/PACER.md#build-the-create-controls) · [1.0.2 plant and Ponder tests](docs/PACER_1.0.2_TEST.md)
- [Original Foundry gallery](docs/foundry/in-game.png) · [Interactive model comparison](docs/foundry/compare.html) · [Factory test report](docs/FACTORY_TEST.md)

## Documentation

- [`docs/PACER.md`](docs/PACER.md) — building, wiring, commissioning, and troubleshooting PACER.
- [`docs/MODPACK_API.md`](docs/MODPACK_API.md) — JSON schemas, chance outputs, `vat_cooling`, config toggles, and public tags.
- [`docs/BALANCE.md`](docs/BALANCE.md) — recipes, stress impacts, SU budgets, yields, and conservation notes.
- [`docs/ART_STYLE.md`](docs/ART_STYLE.md) — Create-harmonized palette, models, and rendering rules.
- [`CHANGELOG.md`](CHANGELOG.md) — full release history.

## Requirements & Installation

1. Install **Minecraft `1.21.1`** and **NeoForge `21.1.172+`**.
2. Install **Create `6.0.4–6.0.10+`**. For Create 6.0.10, use NeoForge 21.1.219 or later. Ponder and Flywheel are bundled with Create.
3. Place `modernindustry-1.0.2.jar` in your `mods/` folder. Remove the previous Modern Industry JAR when updating.
4. Optional: install **JEI** for recipe viewer pages.

## Building from Source

```bash
./gradlew runData
./gradlew build
./gradlew runGameTestServer
```

`libs/ForgeConfigAPIPort-v21.1.3-1.21.1-NeoForge.jar` is included solely for dev-time Ponder runtime resolution because its upstream Maven is unreachable.

## License

Licensed under the [MIT License](LICENSE).
