# Art Style Guide (Create-Harmonized)

## Foundry 2027 · built-in machine art

The nine machines use teal enamel for housings, brass on bearings and moving edges, warm copper on process equipment, ivory markings and dark recessed panels. Keep exposed tools and sockets recognizable with pipes and shafts attached.

[Source artwork](../tools/foundry.cjs) defines the boxes, faces, palette and pixel patterns. After art edits run `node tools/foundry.cjs` with Node 22+ at the project root, then `./gradlew runData --offline --console=plain`. The first step creates 58 RGBA sheets and the model definitions in `FoundryModels.java`. The second generates the Minecraft resources. Normal builds use the checked-in definitions and require no Node installation. The original preview ZIP and interactive study under `docs/foundry/` are historical references.

[Item artwork](../tools/items.cjs) writes the [inventory sheet](foundry/items.png) and 27 individual 16×16 RGBA sprites. Run `node tools/items.cjs` separately. Preserve the open rims on liquids, brass pressure caps on gases and the distinct front symbols at inventory scale. [Cylinder geometry](../tools/cylinder.cjs) is included in the machine artwork pass. Its local +Y axis points towards the outer vent. The Fuel Engine owns the moving piston and rotates it into that same frame.

## PACER connected surfaces

![Raw steel, assembled teal and the braced Mega Turbine frame in Minecraft](diagnostics/pacer-v2/foundry-lineup.png)

Use brushed steel for unassembled walls. Teal enamel and a continuous brass rail signal a formed chamber. Keep fasteners at corners and reflections near the edges so adjoining viewports stay clear. On Mega Turbine casings the brass saddles mark block centers for counting the 16 casings and aligning fittings. Copper braces tie the rails together at the four elbows.

Run `node tools/pacer-ctm.cjs` to rebuild only these sprites. The full PACER sprite pass calls it too. Each 16 × 16 base uses tile zero from its 128 × 128 sheet. The generator checks all 256 neighbor masks, including equivalent masks that must produce identical pixels across 47 reachable tiles. Inspect solid walls, 3 × 3 panes, inside corners and a hollow 5 × 5 rim in the client.

## Palette Anchors (sampled from Create casings)
- **Andesite / Industrial Iron:** `#2b2b2e` (shadow) → `#4f4f4f` (mid) → `#989797` (highlight)
- **Weathered Copper:** `#444140` / `#4a362e` → `#a36248` → `#e08e70`
- **Aged Brass:** `#291a0c` / `#5c421a` → `#ba9442` → `#eed480`
- **Fluid Color Coding (distinct at a glance):**
  - `hydrogen` — pale sky blue (virtual gas + bucket)
  - `oxygen` — bright cyan (virtual gas + bucket)
  - `chlorine` — yellow-green (virtual gas + bucket)
  - `steam` — crisp warm-white vapor (virtual gas + bucket)
  - `spent_steam` — shared steam sprites and a separate blue-gray return bucket
  - `caustic_solution` — pale sage green (placeable liquid + bucket)
  - `copper_sulfate_solution` — deep cobalt blue (placeable liquid + bucket)
  - `volatile_electrolyte` — fiery amber-orange, light 6 (placeable liquid + bucket)
  - `synthetic_fuel` — emerald-teal, light 4 (placeable liquid + bucket)

## Silhouette & Rendering Rules
- Overhead actors (`hydraulic_press`, `electrolyzer`, `electrorefining_cell`, `centrifuge`, `precision_assembler`) use `noOcclusion()`, `OVERHEAD_SHAPE` (`y=4..16`), and sit **2 blocks above** real Create workspaces (`Basin` / `Depot` / `Belt`).
- Rotating shaft stubs use static `shaft_stub.json` referencing `create:block/axis` and `axis_top` directly; animated partials stay strictly inside `[0..16]` bounds (long extensions tile vertically in `IndustrialMachinePartRenderer`).
- Fluid rendering **must** use shared `FluidBoxRenderer` (`IClientFluidTypeExtensions` + `TextureAtlasSprite` + `RenderType.translucent()`) — **never** Catnip `BasicFluidRenderer` / `FluidRenderHelper`.
- Cutout glass (`chamber_glass.png`) and grating (`catwalk_grating.png`) use binary alpha (`0` or `255`).
- `Reaction Vat` uses a multipart floor + 4 conditional exterior walls (`NORTH/SOUTH/EAST/WEST`) with per-tile fluid rendering and live subtle surface ripples while cooling hot inputs into condensed outputs (`Volatile Electrolyte → Synthetic Fuel`, `Steam → Water`).
- `Fuel Burner` uses a 4-state grate/louver model (`NONE` / `PASSIVE` / `KINDLED` / `SEETHING`, light `0/7/12/15`).
- `Industrial Turbine` and `Fuel Engine` use solid brass-framed status bezel partials (`status_bezel_{off,green,amber,blue}`) with zero translucent z-fighting; `Electrolyzer` displays front/rear gas port flanges; `Precision Assembler` adds a brass vial retaining band; `Electrorefining Cell` uses thickened `hoist_chain` and a braced copper/brass cradle.
