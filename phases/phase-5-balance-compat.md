# Phase 5: Balance + compatibility (new)
## Tasks
1. Table in `docs/BALANCE.md`: every recipe's inputs, outputs, time, stress.
2. Check for loops that create free resources (especially water, salt, copper).
3. Use common `c:` tags for ingots, plates and gears.
4. TFMG: only optional, data-only recipes with a mod-loaded condition. If TFMG ids cannot be verified, skip and record it.
5. Config: stress and time per machine, recipe toggles; test bad values clamp.

## Acceptance
- [x] [AGENT] mod starts in GameTest server without TFMG; no recipe loading errors (2026-12-24: build + runData pass; 27/27 GameTests pass; 2832 recipes loaded, no errors)
- [ ] [HUMAN] one survival playthrough; list what feels too cheap or slow
