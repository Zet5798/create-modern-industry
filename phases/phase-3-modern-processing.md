# Phase 3: Centrifuge + Precision Assembler
## Tasks
1. Press recipes: refined ingot → plate; 2 plates → gear blank.
2. Centrifuge: one fluid → up to 2 outputs. First recipe: copper sulfate solution → copper nugget + water.
3. Precision Assembler: fixed slots (plate, gear blank, `create:electron_tube`) + 250 mB hydrogen → Industrial Component. Not a crafting grid.
4. Industrial Component is the key ingredient of the Phase 4 lamp and machine casing.

## Cut
Industrial Mixer upgrade, 9:1 compaction, "mixed fluid" handling (Create has no such format).

## Acceptance
- [x] [AGENT] GameTest per recipe; no item without a source and a use (lamp/casing use may arrive in Phase 4) — 2026-12-24: 5 Phase 3 tests (3 press, 1 centrifuge, 1 assembler); Industrial Component use deferred to Phase 4 per note
- [ ] [HUMAN] play the full chain once, crushed ore to component
