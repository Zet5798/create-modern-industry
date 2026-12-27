# Phase 2 — Electrolysis (flagship)

**Goal:** water-tank-integrated electrochemistry: gases, brine chemistry,
and electrorefining into new refined metals. This is the mod's headline
feature — it must feel magical the first time a player sees a water tank
feeding an electrolyzer.

## Prerequisites
Phase 1 accepted; read `phases/phase-1-notes.md`.

## Instructions for the agent
1. **Gases as fluids (`gas/`):** register FluidTypes (or Create fluid
   wrappers) for **Hydrogen**, **Oxygen**, **Chlorine** (thin colored fluids,
   gas-tagged). Caustic Solution + Copper Sulfate Solution as regular fluids.
   Give each a distinct color and a simple flowing/standing texture.
2. **Electrolyzer machine:**
   - Placement rule: its electrode face must face a block containing a fluid
     inventory (Create tank support: validate against Create's fluid block
     API so **vanilla/Create water tanks qualify**). Show a highlight/ghost
     preview of the required tank position (reuse the placement-ghost pattern
     from `../copycatsarches/arch/ArchPlacementState.java` if useful).
   - Inputs: water (drawn from the adjacent tank or its own buffer tank),
     salt (item) for brine recipes.
   - Outputs: gases into its output fluid slot for piping/tanks.
   - Recipes:
     - Water → 1 Hydrogen + 0.5 Oxygen (scaled work values)
     - Water + Salt → Chlorine + Hydrogen + Caustic Solution
3. **Electrorefining Cell:**
   - Input: crushed/raw ore items (accept whatever ore-doubling outputs
     Create/TFMG provide — **[VERIFY]** available inputs at implementation).
   - Output: **Refined Iron Ingot / Refined Copper Ingot** (new items,
     new textures — brushed metal look) + byproduct fluid.
   - Chain hook: refined metals are inputs for Phase 3.
4. **Pressurized tank block:** simple fluid tank variant with gas support
   and a level indicator (4 states), wrench-ejectable contents.
5. **Compat check:** ensure gases can move through Create pipes/pumps if
   Create's fluid API allows; if not, document the limitation and gate
   transport on the pressurized tanks. Record result in DEPENDENCIES.md.
6. Ponder placeholder scenes: at minimum for the Electrolyzer (full scene
   pass is Phase 5, but a basic ponder now is preferred).

## Acceptance criteria
- [ ] Full visible chain works: water tank → Electrolyzer → hydrogen +
      oxygen stored in tanks (colored fluids, transportable as decided).
- [ ] Brine recipe produces chlorine + caustic solution.
- [ ] Electrorefining produces refined copper/iron with byproduct handling.
- [ ] Ghost/placement aid shows where the water tank must go.
- [ ] All recipes in recipe viewer; `build` + `runClient` clean.

## Deliverables
`gas/` FluidTypes, Electrolyzer, Electrorefining Cell, pressurized tank,
refined ingot items, placement ghost support.
