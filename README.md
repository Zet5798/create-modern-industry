# Create: Modern Industry

Turn Create's shafts, pumps and belts into a working factory. Press sheets, automate precision parts, build a radial engine, or drill a salt cavity and power a turbine hall with Project PACER.

**2.1.0** · Minecraft 1.21.1 · NeoForge 21.1.172+ · Create required · JEI optional · Mod ID `modernindustry`

![PACER surface dome and turbine hall in Minecraft](docs/curseforge/media/01-pacer-surface.png)

[Start a plant](docs/PACER.md) · [Brick and Paper schematics](docs/PACER_SELF_POWERED.md) · [Release notes](RELEASE.md) · [GitHub releases](https://github.com/Zet5798/create-modern-industry/releases)

**Upgrading from 1.x?** Back up the world first. Old freestanding chambers enter Standby. [Recover the contents](docs/PACER_V2.md#recover-a-102-plant) and rebuild the controls above a cased borehole.

---

## Highlights

1. **Five Overhead Create Processing Actors** *(mounted 2 blocks above real `Basin`s, `Depot`s, or `Belt`s)*
   - **Hydraulic Press** — leave one clear block above a Depot, Belt, or Basin. Water presses iron/copper ingots into Create sheets (`1:1`). Oxygen presses ingots into `2×` sheets or roasts raw ore (`1` ingot + `50%` bonus ingot). Over a Basin, two iron/copper sheets + Water forge a `Gear Blank`. Identical rolled outputs merge cleanly onto one Belt/Depot stack.
   - **Electrorefining Cell** — dips crushed raw Iron, Copper, Gold, and Zinc into Water (`1:1` ingot) or Caustic baths (`1` guaranteed ingot + configurable chance-based bonus ingot, default `50%`; copper also outputs `Copper Sulfate Solution`).
   - **Electrolyzer** — splits Water or Brine (`Salt`) into Hydrogen, Oxygen, Chlorine, and Caustic Solution, isolating `Hydrogen` (`BACK`/`LEFT`) from `Oxygen`/`Chlorine` (`FRONT`/`RIGHT`).
   - **Centrifuge** — separates Gravel, Soul Sand, Mud, Magma Cream, Rotten Flesh (+ Caustic → Leather), Copper Sulfate, and Caustic Solution inside the Basin.
   - **Precision Assembler** — a screw-driven gripper transfers actual Basin components to a lifting jig using Hydrogen to assemble `Precision Mechanism`, `2× Electron Tube`, and `Industrial Component`.

2. **Rankine Steam Plants & Radial Fuel Engines**
   - **Reaction Vat** — open-topped cooling/condensing pool (`1×1` up to `64` connected blocks) cooled by Create `Encased Fan` + Snow/Ice (`Volatile Electrolyte → Synthetic Fuel`, `Steam`/`Spent Steam → Water`).
   - **Fuel Burner** — liquid-fueled Create `BoilerHeater` placed under a `Basin` or `Fluid Tank` multiblock (`KINDLED` on Synthetic Fuel, `SEETHING` with Oxygen boost, `PASSIVE` gas buffer).
   - **Industrial Turbine** — pipe in Steam or mount onto a heated boiler tank (`4+` tanks, water feed, whistle/engine). Draining `Spent Steam` below `75%` grants `+25%` SU.
   - **Fuel Engine & Engine Cylinders** — starts at `1,024 SU` (`32 RPM`) on Synthetic Fuel. Add opposed pairs of `Engine Cylinder`s and inward-facing `Encased Fan`s for up to `8,192 SU` at `32 RPM`. Emergency Hydrogen runs the base engine at `256 SU` / `16 RPM`.
   - **Fuel Canister** — portable `4,000 mB` pressurized tank compatible with Create Spouts, tanks, and right-click refueling/siphoning.

3. **Project PACER**
   - Locate Rock Salt with a Salt Dome Probe. Drive the Cavity Dissolver with rotation and water, collect Salt, and fit an 8–96 ring borehole with optional windows. Alternatively, build a lined chamber.
   - Put the Drop Breech on a Wellhead Flange. Enclose the controls and a Primary Heat Exchanger under a sealed roof. Trace leaks with Goggles and watch pressure on Create Display Links.
   - Use Assisted mode or wire Manual mode with Redstone Links and a Gearshift. Pulse below the Scrubber, wait for the seal, then pulse the Breech. **Early power or an unlinked Breech can release a live charge.**
   - Send steam, `Pressurized Steam`, or `Supercritical Steam` (via `Heat Exchanger`, `Flash Exchanger`, and `Thermal Accumulator` multiblock banks) to a 5×5×1 Mega Steam Turbine (`131,072 SU` @ `64 RPM` per stage on supercritical steam). Condense exhaust and recover `Helium-3`, `Heavy Water`, `Irradiated Salt`/`Ash`, and `Fused Salt Crystals` to craft **Catalytic Fusion Capsules**.
   - Hold W for eleven PACER lessons (21 total) or craft the lectern-compatible, 12-page Operator's Manual with a Book, Redstone and Salt.

4. **Pure Vanilla & Create Materials**
   - Uses vanilla Minecraft ingots/concrete and Create sheets/casings directly — zero decorative building-block bloat and zero duplicate refined metal tiers.
   - **17 fluids with buckets:** 8 placeable liquids (`caustic_solution`, `copper_sulfate_solution`, `volatile_electrolyte`, `synthetic_fuel`, `molten_salt`, `superheated_molten_salt`, `critical_molten_salt`, `heavy_water`) and 9 virtual non-placeable gases (`hydrogen`, `oxygen`, `chlorine`, `steam`, `spent_steam`, `pressurized_steam`, `supercritical_steam`, `vent_gas`, `helium_3`) usable in Create `Smart Fluid Pipe` filters and Spouts.
   - [Connected PACER textures](docs/diagnostics/pacer-v2/foundry-lineup.png) distinguish raw steel from assembled teal and brass. Clear windows let you see inside the chamber. Copper braces tie the Mega Turbine ring together.
   - **21 Ponder lessons** (including 11 PACER lessons with standalone scenes for `Cavity Dissolver`, `Drop Breech`, `Pressure Relief Valve`, `Flash Exchanger`, `Thermal Accumulator`, and `PACER Byproducts`), native Create **Hold `[Shift]` for Summary** + `KineticStats` hover tooltips, **19 advancements**, JEI categories (chance badges, heat bars, `Vat Cooling`, `Generator Fuels`, `PACER Thermal Loop`), and Display Link sources.

---

## Foundry Visuals & Media

- [Watch the Precision Assembler](docs/foundry/gantry.mp4) · [See the radial Fuel Engine](docs/foundry/radial.mp4) · [Workshop guide](docs/WORKSHOP.md)
- [Build and commission PACER](docs/PACER.md) · [Self-powered plant and schematics](docs/PACER_SELF_POWERED.md) · [Create controls guide](docs/PACER.md#build-the-create-controls) · [2.0.0 verification](docs/diagnostics/pacer-v2-release.txt)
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
3. Place `modernindustry-2.1.0.jar` in your `mods/` folder. Remove the previous Modern Industry JAR when updating.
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
