# Create: Modern Industry 1.0.1

**Minecraft 1.21.1 · NeoForge 21.1.172+ · Create 6.0.4–6.0.10+ · Java 21 · Optional: JEI**

First CurseForge launch release — upgrades **Drop Breech** bomb deployment and **PACER Manual mode** on top of the full `1.0.0` feature set (**Project PACER**, **`5×5×1` Mega Steam Turbine**, 5 overhead Create processing actors, Rankine steam loop, radial Fuel Engine, 12 bucketed fluids, 14 Ponder lessons, 19 advancements, and modern *Foundry 2027* art).

## New in 1.0.1

- **Standalone `Drop Breech` Bomb Mechanics:** Load `#modernindustry:pacer_charges` into *any* `Drop Breech` — no complete cube or `PACER Console` required. On a rising redstone edge, it drops a live spinning charge straight down and detonates destructively (`6.0` Standard / `12.0` High-Yield Capsule), overriding PACER shell/port resistance from `1200F` → `6F` so nearby blocks, walls, and even the `Drop Breech` itself can break. Stored charges transfer automatically into a console once linked; breaking an unlinked breech drops its charges. Respects `pacer.destructiveFailures` and TNT protection events; ignores held/post-reload signals.
- **PACER Manual Mode Pulse 2 on `Drop Breech`:** Pulse 1 (below the `Gas Scrubber`) sprays and seals the `Fluid Valve`. **Pulse 2** is now a rising redstone edge on the **`Drop Breech`** — firing safely when sealed and ready, or dropping a live destructive bomb if triggered early, unsealed, or without salt. Formed `Standby` / `Assisted` chambers remain safe under the existing op-only armed override.
- **Updated `PACER Operator's Manual` & Ponder:** All 8 pages of the lectern-ready book (`Book` + `Redstone` + `Salt`) plus `pacer_manual` / `pacer_cavity` Ponder captions now match `v1.0.1` (`Poured Concrete` → `vanilla concrete`).
- **Release Polish:** Embedded `512×512` `logo.png` and removed the empty `data/modernindustry/structure/` JAR directory entry.

## Upgrade Notes

- In **Manual** mode, wire **Pulse 2** to the **`Drop Breech`** instead of pulsing the scrubber button a second time.
- Filter turbine exhaust pipes with the **Spent Steam Bucket**, and give the `5×5×1` Mega Steam Turbine its own dedicated steam branch (do not chain two `Mechanical Pump`s in series).

## Verification

- `128/128` required GameTests passed (`11.73 s`)
- Dedicated server startup passed (`Done (0.404s)!`, `2,852` recipes, `2,516` advancements, zero client-class leaks)
- Create `6.0.10` compatibility check: `Imports: 91 Missing in Create 6.0.10: []`
- Clean JAR: `modernindustry-1.0.1.jar` (`1.2M`, SHA-256 `9aacd5f766cc4c6da721891890ace19ed95f0bc147b69ce8afb4a43f3cc7802c`, `512×512` `logo.png`, `0` `gametest`/`structure`/`.cache` entries)
