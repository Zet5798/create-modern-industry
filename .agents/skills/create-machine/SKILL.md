---
name: create-machine
description: How to add or modify Create: Modern Industry overhead contraption actors, BoilerHeater power blocks, fluids/buckets, and Create 6.0.4–6.0.10+ compatible renderers.
---

# Create: Modern Industry — Machine & Power Authoring Skill

## Overhead Contraption Actors
- Extend `IndustrialMachineBlock<T>` (strictly orthogonal `FACING` + `HORIZONTAL_AXIS`, `OVERHEAD_SHAPE = y 4..16`, `noOcclusion()`, comparator output `0–15`).
- Extend `IndustrialMachineBlockEntity` (`Basin` inspected at `worldPosition.below(2)` — 1 open air block gap).
- For `Belt` / `Depot` actors (like `HydraulicPressBlockEntity`), attach Create `BeltProcessingBehaviour`, expire `beltModeActive` after idle ticks without callbacks, accept fluid on all non-`DOWN` faces + adjacent tanks, and record diagnostic reasons for Engineer's Goggles.
- On multi-output machines (like `ElectrolyzerBlockEntity`), expose dedicated per-face fluid capabilities so simple pumps never mix outputs (`UP` / `BACK` can stay combined for `Smart Fluid Pipe` filtering).

## Realistic Power & `BoilerHeater`
- Register generators via `BlockStressValues.CAPACITIES.register(...)` (never `CStress`).
- Extend `GeneratingKineticBlockEntity`; update `this.lastCapacityProvided` in `calculateAddedStressCapacity()`; call `updateGeneratedRotation()` on speed changes and `notifyStressCapacityChange(cap)` on capacity-only changes.
- Register combustion heaters via Create's verified `com.simibubi.create.api.boiler.BoilerHeater.REGISTRY` (present in both `6.0.4` and `6.0.10`).
- Every new fluid must have a real bucket item:
  - Liquids: `REGISTRATE.standardFluid(name).source(BaseFlowingFluid.Source::new).block()...bucket()...`
  - Gases: `VirtualFluid` (no floating world gas block) + registered `BucketItem` wrapping `entry.getSource()` so Create `Smart Fluid Pipe` filters, Spouts, and tanks work cleanly.

## Recipes & Modpack Extensibility
- Plain `Recipe<RecipeInput>` via `AbstractIndustrialRecipe` + `IndustrialRecipeSerializer` (never extend Create `ProcessingRecipe`).
- Support optional `chance` (0..1), `heat_requirement` (`none`/`heated`/`superheated`), and `min_cooling_tier`.
- Use public tags (`#modernindustry:turbine_fuels`, `#engine_fuels`, `#gas`, `#vat_heat_*`, `#vat_coolants_*`).

## Rendering & Assets (Create `6.0.4–6.0.10+`)
- Render all fluids exclusively through `FluidBoxRenderer.renderFluid(...)` (`IClientFluidTypeExtensions`). Never import Catnip `BasicFluidRenderer` or `FluidRenderHelper`.
- Use `ModPartialModels` + `KineticBlockEntityRenderer` for rotating shafts/rotors/flywheels. Keep partial elements inside `[0..16]` bounds; tile vertical extensions via `renderVerticalSpan`.
- Status indicators must use **solid brass-framed lamp bezel partials**, never floating translucent fluid cubes.
- Always expand `getRenderBoundingBox` on overhead actors to reach 2 blocks below.
- Generate blockstates/models/lang/tags via `runData`; add PNGs matching `docs/ART_STYLE.md` and inspect a contact sheet with `read_file`.
