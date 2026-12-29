# Project PACER · Create: Modern Industry
> **Historical design record (26 December 2026).** Kept for context only — references to `Refined Iron Plate`, freestanding chambers, and the original `64,000 mB` reserve predate `1.0.0`/`2.0.0`. For current `2.0.0` mechanics see [PACER.md](PACER.md) and [PACER_V2.md](PACER_V2.md).

Updated 26 December 2026 after the in-game feasibility review. This plan supersedes the earlier proposal. Verification results and any remaining deviations belong in STATUS.md.

Build an endgame kinetic power station around a sealed pulse chamber, a reusable hot salt circuit and the existing steam cycle. All charges, quantities and effects are fictional game mechanics. Keep the project's Minecraft 1.21.1, NeoForge and Create pins. Provide no FE conversion, oil content or new ores. The approved geology exception applies solely to the solid Rock Salt Dome.

## What the player builds

```mermaid
flowchart LR
    Breech[Drop Breech] --> C[Chamber]
    C --> S[Sump Drain] --> V[Blast Valve] --> H[Primary Heat Exchanger]
    H -->|Molten Salt| N[Spray Nozzles] --> C
    H -->|Steam| T[Industrial Turbines and Mega Steam Turbine]
    T -->|Spent Steam| R[Fan-cooled Reaction Vats]
    R -->|Water| H
    C -->|Console| G[Gas Scrubber]
    G -->|Vent Gas| A[Sequenced Assembly] --> Breech
```

Prime the salt and water loops. Power the auxiliaries before starting. Use separate networks or 2:1 gearing for the 32 RPM and 64 RPM outputs. Prime the four smaller receivers as well as the exchanger when they share a header. The chamber stores heat between pulses. The exchanger runs only when it has room for both outputs. A blocked circuit should eventually stop itself, then restart without replacing lost material.

## P1 · Materials, conservation and survival progression

- First close the existing pipe-fed Industrial Turbine loss. One incoming mB must have space for one spent mB. At full exhaust remove generated rotation and capacity, keep the input and restart on drain. Keep direct boiler operation separate. Regression-test the stall, save and restart.
- Supply Rock Salt in existing worlds by packing four Salt. Crushing recovers four. A heated mixer turns either input into 250 mB of Molten Salt. A chilled Reaction Vat can slowly recover superheated salt without producing steam.
- Generate one rare non-ore dome attempt per 56 Overworld chunks on average, centered at Y −48 through 16 with a radius of 8–12. Replace stone or deepslate only inside the writable region. Preserve caves, fluids, ores and constructed masonry. Allow disabling generation. Score placed and naturally generated blocks identically.
- Register placeable Molten Salt and Superheated Molten Salt and virtual Vent Gas. Give each a bucket, real handler, sprites, names and JEI visibility. Only Vent Gas joins the gas tag. Neither it nor Spent Steam may become a PACER turbine fuel.
- Standard Pulse Charge starts with a Sturdy Sheet. Repeat two full passes of deploying TNT, filling 500 mB Hydrogen, deploying Salt and pressing. High-Yield Fusion Capsule starts with the completed standard item. Deploy an Industry Core, fill 500 mB recovered Vent Gas, deploy a Refined Iron Plate and press once. Provide both transitional items. Gate crafting the Mega controller with the recovered-gas tier while preserving compatibility with existing steam.
- Apply NeoForge recipe conditions at reload, including Create-owned recipes. Generate tags, models, loot, crafting, language and creative entries alongside each component. Verify disabled groups on a separate server.

## P2 · Commission one safe circuit

Start with a hollow 7×7×7 **outside** shell. The top and floor centers carry the Drop Breech and Sump Drain. Attach the Blast Valve immediately underneath the only sump outlet. Fit at least two inward nozzles in the highest two interior wall rows and a single outward console on a side face. Fill other positions with Cavity Liner or Armored Viewport. Show the fault and position through goggles. Switch the hull to its assembled appearance only after validation.

- A single server console owns a batch. Persist the phase, countdown, charge, cold reservation, output commitment and valve state. Render the fall from controller time so no independent entity can mint a second pulse. Reject a second owner. Pause across missing chunks and revalidate on return. Do not interpret chunk unload as broken containment.
- Start automatically only when the hot buffer needs heat, a charge is present, all salt fits, the shell seals and there is room for the entire gas yield. Report shortages. Reserve one batch before spraying. Keep external capabilities honest for simulated and committed transfers, including existing pipe connections. No unvalved branch or shared controller may bypass isolation.
- Spray for 20 ticks, isolate for 10, release the charge inside the sealed breech and flash at the center. Hold closed for 45 ticks by default, vent for 20 and wait out any remaining cooldown. The configured 200 ticks is a minimum interval. Never subtract into negative time. Keep a safe stop distinct from an override.
- Require a deliberate, time-limited, one-shot operator arm in standby and a fresh redstone edge above the breech to override. Restored power cannot arm the plant. Destructive failures default on. Model local rupture explicitly because a vanilla explosion alone cannot reliably break 1,200-resistance liner. Bound damage to the affected structure. When disabled, preserve terrain, pipes and casing. Provide separate local shake and flash switches.
- Test live pipes, correct and incorrect ports, sealed valve behavior, normal restart, dry fire, loss of a valve or wall, pressure stall, save boundaries and lost ownership. Use a structure fixture large enough for the plant.

## P3 · Scale the buffers and turbine hall

Accept external width and depth 7, 9, 11, 13 or 15 and any external height 7–15. Let V be the hollow interior volume. Calculate the batch in mB by rounding once at the end.

```text
4000 × (1 + (V − 125) / 2072) × backing × charge
```

Use 1.35 for at least 60% Rock Salt backing, 1.15 for concrete, otherwise 1. Count the blocks immediately outside usable flat wall panels. Use 1 for standard and 2.5 for high yield. Bare 7³ needs 4,000 mB. With salt backing and high yield it needs 13,500 mB. Store cold and hot salt centrally with 64,000 mB each. Reject over-capacity custom settings without burning a charge. Recover 250 or 500 mB of gas per pulse into a 4,000 mB headspace. An adjacent kinetic scrubber draws from the console and exposes its recovered output above.

| Equipment | Design point at 20 ticks/s |
|---|---|
| One exchanger | Every 20 ticks exchange 100 mB hot salt and 200 mB water for 100 mB cold salt and 200 mB steam. Pipe hot at rear, cold below, water on either side and steam at top or front. Add independent modules for more flow. |
| Four existing turbines | 20 mB/s together at 32 RPM. |
| Mega Steam Turbine | Horizontal 5×5×1, center controller surrounded by open 3×3 interior and 16 outer casing blocks (oversized 3×3 octagonal shroud & 12-blade rotor; thickened kinetic Mega Turbine Shaft; all 3 recipes Mechanical Crafter-only). Feed top-center casing (`y+2`) and drain bottom-center casing (`y−2`). At 8 mB/t and 64 RPM cap output at 65,536 SU including the 25% low-exhaust bonus. Scale with available steam. |
| Condensing | Mega and four consume 180 mB/s. Use two independent 64 RPM air fans. A single measured fan returns about 167 mB/s. |

A default pulse supplies 8,000 mB steam equivalent or about 44 seconds at combined demand. The Mega trades fuel efficiency for compact output. Verify the stress network at full and partial supply, blocked exhaust, reassembly and reload. Check the return of both fluids, including material held in buffers.

## P4 · Teach, render and verify

- Use the existing Foundry palette for 16×16 sprites, inventory silhouettes, fluid buckets, assembled surfaces and animated parts. Render the breech, charge, valve, control lights and turbine rotor with the shader-compatible fallback. Keep all client classes isolated. Inspect a contact sheet and actual play.
- Teach chamber assembly, faults, shell backing, force-fire risk, heat exchange, gas recovery, turbine construction and the water return with three focused Ponder stories. Size all three templates for the scene. Check captions and framing during real playback.
- Provide JEI heat and pulse pages, catalysts, five advancements, comparator signals and Display Link status. Keep common config bounds and public tags documented.
- Run offline datagen, a separate build, all GameTests and dedicated-server smoke. Check Create 6.0.10 imports and the actual packaged JAR in a disposable profile. Measure a running plant with shaders disabled and with Iris and Complementary Unbound. Record state, throughput, frame samples, server tick time and limits. Leave installed modpacks and player saves untouched.
