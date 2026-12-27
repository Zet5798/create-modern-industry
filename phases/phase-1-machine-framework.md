# Phase 1: Machine framework + Hydraulic Press
The press is the first real machine (no throwaway Test Press).

## Tasks, in order
1. Get the existing code compiling. Keep what works; do not rewrite it.
2. `IndustrialMachineBlock` / `IndustrialMachineBlockEntity` on the kinetic classes. Horizontal shaft axis set on placement; wrench rotates.
3. Components: item slots, **any number of fluid tanks** (input/output, set per machine), progress saved and synced.
4. Behaviour: progress scales with |speed|; stops at 0 RPM or overstress; does not consume inputs if outputs are full.
5. Recipe base (see API-NOTES) and one JEI category base.
6. Hydraulic Press: item (+ optional fluid) → item. Two test recipes (vanilla iron ingot → iron pressure plate, copper likewise).
7. Write `docs/FRAMEWORK.md`: how to add a machine, with class and method names.

## Acceptance
- [x] [AGENT] build passes (2026-12-24, re-verified with Phase 2 changes)
- [x] [AGENT] GameTests: processes under rotation; idle without; output-full keeps input; state survives save/load (2026-12-24: 4/4 passed)
- [ ] [HUMAN] animation, goggles values, overstress stall, JEI page

## Fallbacks
- Animated renderer fails twice → static model.
- GameTest needs a structure template: commit one empty template. If it fails twice, mark tests `[HUMAN]`.
