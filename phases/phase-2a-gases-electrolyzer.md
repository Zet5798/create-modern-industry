# Phase 2A: Gases + Electrolyzer
## Tasks
1. Virtual fluids: Hydrogen, Oxygen, Chlorine (lighter than air), Caustic Solution.
2. Electrolyzer. Electrode face must touch a block with a fluid capability holding water; it drains water from it.
3. Tanks: two gas outputs and one liquid output.
4. Recipes (mB): 1000 water → 1000 hydrogen + 500 oxygen; 1000 water + 1 salt → 500 chlorine + 500 hydrogen + 500 caustic solution.
5. Salt item: from boiling water in a heated basin (Create mixing recipe).
6. If no valid tank: say so in the goggle tooltip.

## Decided
- No custom pressurized tank: Create tanks and pipes are used.
- Placement ghost is optional; the tooltip is the fallback.

## Acceptance
- [x] [AGENT] GameTests: both recipes; no tank means no progress; full output blocks; hydrogen moves into a Create tank (2026-12-24: passed; 9 Phase 2A tests incl. empty tank + goggle warning keys)
- [ ] [HUMAN] gas colours and rendering in tanks and pipes
