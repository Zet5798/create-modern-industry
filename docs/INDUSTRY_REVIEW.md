# Modern Industry · gameplay and art review

**26 December 2026 · Build 0.1.0 · Minecraft 1.21.1 · NeoForge 21.1.172 · Create 6.0.4-73**

Keep the overhead machines. They let a player see a workpiece move through a factory and reuse the Basin, Depot, belts and shafts they already know. The most valuable next release would make that line reliable, make the controls legible across a room and give the finished production chain a practical reward.

**Historical review, prior to integration.** All five failures are now covered by [production GameTests](../src/main/java/com/zet/modernindustry/gametest/ReviewGameTests.java). Foundry is the default look. See [the updated roadmap](../ROADMAP.md) and [current balance](BALANCE.md) for what changed. The rest of this report records the original observations.

**Original release recommendation — fix the five failures below first.** The current 47 tests pass. Five additional checks in an isolated copy each failed a separate assertion. The visual preview is independent of these issues.

[Roadmap](../ROADMAP.md) · [Interactive comparison](foundry/compare.html) · [Additional GameTests](diagnostics/ReviewGameTests.java) *(prototype preview pack removed — Foundry models are built in)*

## Five reproducible failures

The [additional tests](diagnostics/ReviewGameTests.java) exercise the existing code. They sit outside the build because they intentionally expose open defects. For a repeat run on the original pre-fix snapshot only, put that file in `src/main/java/com/zet/modernindustry/gametest/` in a disposable copy and run `./gradlew runGameTestServer --offline --console=plain`. The unmodified suite ran separately first. The extended run completed 52 tests, with only these five failing.

| Priority | What the check did | Observed result |
|---|---|---|
| P0 · Press | Put two refined plates in a powered press’s Basin. Store 500 mB of water in a neighboring press that allows input only. | After 160 ticks, zero plates, zero gear blanks, all 500 mB still in the neighbor. |
| P0 · Vat | Bridge two single vats with a third. One contained 1,000 mB steam, the other 1,500 mB volatile electrolyte. | The merged vat retained only 1,000 mB. The combined capacity was ample. |
| P0 · Turbine | Put a whistle on an empty, unheated Create tank and mount a turbine. | At 40 ticks it produced 1,280 SU and 10 mB of exhaust with heat and water limits both zero. |
| P0 · Exhaust | Start with 100 mB of steam. After 40 ticks, drain the exhaust on one face and offer it to another. | All 10 mB were accepted. The tank was back at 100 mB with 2,560 SU and the bonus active. The test used the actual face handlers, without a pump network. |
| P1 · Hydrogen | Read the loaded water electrolysis recipe and default settings. Compare processing cost at 16 RPM with the engine’s rated return. | 51,200 SU·ticks in, 128,000 out, plus oxygen. This is a 2.5× gross return. Transport losses, capacity limits and a complete self-running network were outside this calculation. |

### Protect ingredients first

1. **Press.** [The Basin path](../src/main/java/com/zet/modernindustry/machine/IndustrialMachineBlockEntity.java#L465) counts visible tank contents, removes items, then asks for the fluid. [The press](../src/main/java/com/zet/modernindustry/machine/hydraulicpress/HydraulicPressBlockEntity.java#L136) includes adjacent handlers, even when they expose a readable input tank that refuses extraction. Build a single plan of input slots, exact fluid stacks and destinations. Simulate drains, reserve each amount once and revalidate at completion. Stage actual drains in a recoverable buffer before reducing items. Retain any remainder if an external handler changes its answer. Reuse this logic for Basin, Depot and belt processing. Test partial drains, repeated fluid requirements, component-bearing fluids and full outputs.
2. **Vat.** [The merge function](../src/main/java/com/zet/modernindustry/power/ReactionVatBlockEntity.java#L421) returns the first stack on a mismatch. Pool assignment then empties the remaining members. Preflight both input and output tanks with component equality and capacity checks. Leave a separating wall when two pools cannot combine. Make a removal that shrinks capacity visibly account for excess. Test both placement orders, incompatible outputs, a full pool split, the 25-block limit and a chunk reload. Invalidate cached fluid capabilities when a controller changes.

### Give steam a reason to pass through the condenser

3. **Boiler.** [The turbine](../src/main/java/com/zet/modernindustry/power/IndustrialTurbineBlockEntity.java#L201) clamps zero heat, size and water limits up to one. Create’s `isActive()` means it found a recognized attachment. The turbine alone does not count as a Create steam engine or whistle. Keep zero valid, require real heat and supply, and budget all attachments against one controller. Test whistle-only, dry, undersized, multiple turbines and a mixed installation with a Create steam engine. If shared allocation cannot be enforced, keep pipe-fed operation as the documented path until it can.
4. **Exhaust.** [Both tanks](../src/main/java/com/zet/modernindustry/power/IndustrialTurbineBlockEntity.java#L63) currently accept live steam. Give exhaust a distinct spent-steam identity, keep it out of the turbine fuel tag and convert it to water in the vat. Migrate old exhaust tank contents without changing live steam in pipes. An empty exhaust tank currently earns the bonus immediately. A low-backpressure bonus can be tied to recent successful extraction. A genuine recovery bonus needs evidence of condensation or returned water. Prefer testing a recovered-water bonus against simple disposal. Include simulated drains, full exhaust and reloads.
5. **Hydrogen.** The original [engine test](../src/main/java/com/zet/modernindustry/gametest/PowerGameTests.java#L291) compares only the 500 mB brine yield. Keep the 1,000 mB water yield useful for assembly. Trial 7 mB/tick in the emergency engine with its own setting, since the burner shares the current drain value. That gives at most 36,608 SU·ticks per bucket at 256 SU. A 5 mB/tick drain merely breaks even. Test both routes from the loaded recipes and include partial-tick refills. See [the calculation](BALANCE.md#hydrogen-and-steam-accounting).

## Recipe and automation contracts

These are source review findings. They were not part of the five extra runtime checks.

- **Make filters matter.** [Salt](../src/main/resources/data/modernindustry/recipe/salt.json) and [steam](../src/main/resources/data/modernindustry/recipe/steam.json) both use heated water with no item ingredient. At a bucket of water both quantities are available. Demonstrate the salt output filter and test a continuous supply. The addon's [Basin matcher](../src/main/java/com/zet/modernindustry/machine/IndustrialMachineBlockEntity.java#L484) skips the Basin output filter and resolves equal scores by iteration order. Respect the filter and define a stable tie-break, especially for refined iron or copper with both water and oxygen present.
- **Scope the recipe schema.** The [vat](../src/main/java/com/zet/modernindustry/power/ReactionVatBlockEntity.java#L264) reads only the first fluid pair, always emits the result and gates every conversion on the synthetic fuel switch. [The config](../src/main/java/com/zet/modernindustry/ModConfig.java#L375) looks for `reaction_vat/synthetic_fuel_cooling` while the file is `vat_cooling/synthetic_fuel`. Fix the key and scope the switch to its own recipe. Either implement multiple results and chance or reject unsupported fields with a recipe ID and explanation. Prove steam still condenses with fuel disabled and JEI agrees.
- **Make belt behavior explicit.** [The belt matcher](../src/main/java/com/zet/modernindustry/machine/hydraulicpress/HydraulicPressBlockEntity.java#L310) accepts one item input and item results, but does not check heat or emit fluid results. Route those recipes to a Basin. Reset work when the held recipe changes. Sync the diagnostic reason to the client so goggles can distinguish a locked tank from low pressure.
- **Measure large factories.** A 25-block vat can check up to 900 candidate positions per scan before early exits. It also scans on successful fluid transfers. Cache the environmental result between changes, coalesce display updates, and measure 1, 10 and 25 connected sections. Cache sorted candidate recipes per reload, then revalidate current contents. Use a profiler before setting an optimization target.

## Foundry · a proposed visual direction

The old art loses detail before it reaches the screen. The five generated overhead bodies contain 40 boxes. All 40 apply one material to every side via the same [box helper](../src/main/java/com/zet/modernindustry/datagen/ModBlockStateProvider.java#L124). The ten `*_front` and `*_side` sprites for these five machines have no generated model texture bindings. Three front sprites are byte-for-byte copies of the base texture. The electrolyzer even assigns its body to generic copper. Adding more pixels to unused art would have little effect.

The preview keeps 16×16 textures. Teal enamel ties the machines together. Graphite marks recesses and gaps, copper follows fluid paths, brass picks out moving edges and bearings, and ivory marks a face that the player should read. At 12 blocks, the ring, bridge, columns or paired tanks should identify the process. At four blocks, the player should see the port and moving tool. Within reach, a dial, scale or indicator should help diagnose the line.

![Foundry study of all nine machines](foundry/machines.png)

[Open the comparison](foundry/compare.html) locally to rotate the two versions together, pose the moving parts and compare burner states. The images use the actual model geometry with simplified shaft materials and lighting. They omit world fluids, pipes, items and effects. The sliders inspect geometry rather than simulating game timing.

| Machine | In the optional pack | Follow-up that needs code or gameplay testing |
|---|---|---|
| Turbine | Open octagonal guard, eight brass and copper vanes, side sockets | Give live steam and exhaust different fittings. Show backpressure on a moving gauge. Test with a shaft hiding the hub. |
| Press | Twin load-bearing columns, analog dial, contrasting die | Drive the painted needle from available fluid. Match tool contact, impact sound and result timing on Belt, Depot and Basin. |
| Electrolyzer | Twin columns, single shared top socket, one rear mark and two front marks | Tie the windows to tank levels. Teach which sides deliver H₂ and O₂ or Cl₂ and which are occupied by shafts. The colored inlays are static. |
| Refining hoist | Copper cheeks, winding drum, segmented chain and open cradle | Keep a constant link pitch as the hoist extends. Stop sway on stalls and use the exact matched stack for tag inputs. |
| Centrifuge | Vented round casing and rimmed basket | Preserve rotor phase when speed changes. Read the spin through a fixed opening instead of snapping to zero. |
| Assembler | Walnut bridge, graduated brass rail and sliding tool | Index the carriage to assembly steps. A failed operation should hold a believable position. |
| Engine | Open sight glass, tie rods, rear flywheel and separate lamp | Tie a connecting rod to the crank. Use the existing fuel level and sync changes before adding a second readout. |
| Burner | Recessed grate with four heat levels, supports and side sockets | Demonstrate oxygen boost in a working boiler. Match the markings to the faces the handler actually accepts. |
| Vat | Banded walls, continuous lip and grate floor | Eliminate internal transparent faces. Use common wave heights at shared edges so a pool reads as one surface. |

### How to use the preview

*(Historical note: the standalone prototype ZIP was removed before v1.0.0 because all Foundry models and textures are now built directly into the mod.)* The pack contained 27 model overrides, 48 new 16×16 texture sheets and a block atlas entry list. It contains no executable code, recipes or world data. It does not change hitboxes, timings, fluid directions or balance. The pack is a prototype for review, separate from the release JAR.

The first development client run warned that caustic solution, copper sulfate solution, synthetic fuel and volatile electrolyte were missing from the block atlas. The PNG files exist. The preview registers all eight still and eight flow sprites by exact name. Carry the atlas fix into the base mod independently of any art decision.

The 27 affected files go from 119 to 349 boxes in total, including mutually exclusive states. The turbine housing rises from 6 to 49. Keep static details in baked geometry. Profile identical 32-machine rows before adopting this art, especially the moving basket and flywheel. Cull concealed faces and check texture bleed at distance. Compare a shaft-connected model with the inventory icon, which omits moving parts. Test each horizontal facing, wrench flips, bright and dim light, output stalls and connected vat corners.

### Motion, teaching and code style

- **One motion curve per tool.** The [press in the world](../src/main/java/com/zet/modernindustry/client/render/HydraulicPressRenderer.java#L26) hits at 72% of its cycle. [JEI](../src/main/java/com/zet/modernindustry/compat/jei/AnimatedMachineDrawable.java#L52) runs a separate real-time loop and [Ponder](../src/main/java/com/zet/modernindustry/client/ponder/HydraulicPressPonderScene.java#L75) sets the preview to 65% and holds it. Share a normalized pose function and supply progress from each context. Interpolate between ticks, preserve state on pauses, and drive contact effects once.
- **Teach a working plant.** [The turbine scene](../src/main/java/com/zet/modernindustry/client/ponder/IndustrialTurbinePonderScene.java#L65) injects steam and forces speed beside a single tank. It never plumbs a return. Show the pipe-fed example first, then the validated boiler layout. Stop the fan, let exhaust accumulate and restart the fan so the player sees the consequence. The eighth registered scene covers the engine. There is no separate Fuel Burner storyboard despite the QA reference.
- **Keep one source for machine facts.** Share a fuel calculation between simulation, goggles, JEI and tests. The default burner uses 8 ticks per mB, boosted oxygen uses 4 and the turbine uses 4. The old balance table said 10, 5 and 10. Remove stale vat heat claims, retired port strings, unused calculations and `return shown || true` while keeping saved config aliases readable. Generate/check a short recipe and advancement inventory at release time.
- **Give the whole factory a purpose.** Keep oxygen for sheets, hydrogen for predictable assembly, caustic for higher yield and chlorine for finishing. One brine batch yields the 500 mB chlorine used by both loops of [one Industry Core](../src/main/resources/data/modernindustry/recipe/sequenced_assembly/industry_core.json). Its current direct rewards are eight casings or eight lamps per craft. Trial a repeat order using industrial casings to build multiple machines at a small material discount. Compare it with the original recipes, preserve the starter crafts and avoid making the first assembler depend on its own output.
- **Extend the look to the factory hall after the machines.** Model the I-beam web and flanges, recess lamp lenses and put hazard stripes only at working edges. Keep long concrete surfaces quiet. Review a complete hall with a belt, shaft line, stairs, lamps and a 2×2 pool before committing to a building-set pass.

## Verification scope

- **Build and logic.** In disposable copies, offline data generation, build and all 47 existing GameTests passed on the pinned versions for the original and the model prototype. The separate 52-test run reproduced the five failures above on current game logic. The Create 6.0.10 and Ponder 1.0.82 import scan resolved all 70 references. Runtime testing used 6.0.4-73.
- **Art.** Inspected the pixel art and model contact sheets, checked face UV bounds and opened the comparison at desktop and mobile widths. A development client loaded the final ZIP. It resolved all 16 named fluid sprites and found Foundry textures on the baked geometry of all 68 block states across the nine machines and all 13 overridden moving or indicator models.
- **Still open.** The client check ran after resource loading. It did not measure a running factory, check in-world motion under shaders or validate a full steam or hydrogen network. The additional tests, graphics and reports are outside the production source tree. No release or installation was performed.
