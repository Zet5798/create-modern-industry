# Project PACER design review

**Decision · Revise before implementation.** Keep the two fluid loops, overhead drop, working valves, expandable turbine bank and optional Mega Turbine. Start with a small playable plant that can stop, restart and survive a save. Put world generation and the Mega Turbine behind that demonstration.

Reviewed 26 December 2026 against Modern Industry 0.1.0, Minecraft 1.21.1, NeoForge 21.1.172 and Create 6.0.4-73. Plan references below use the 299-line `pacer_implementation_plan.md` supplied for review, SHA-256 `d4dd80994d48848006011d172c7a235bf49d83fe5d991444750769e0358008e1`. This evaluates the proposed Minecraft mechanics. PACER has no implementation in this build.

**Before P1** agree on three decisions. Should a full turbine vent or stop? Is the Mega a compact alternative or a more efficient one? Does the dome bonus reward a location or the material players build with? My recommendation is to stop sealed turbines, make the Mega the compact option and reward the backing players can actually see.

## What the game actually did

A disposable project copy ran all **85 existing GameTests plus three diagnostic tests**. All 88 completed successfully. The diagnostic tests logged current behavior, including two results that contradict the plan. No changes were made to production code, generated data, saves or the installed modpack.

| Test | Observation | Implication |
|---|---|---|
| Give a pipe-fed Industrial Turbine 2,000 mB of steam, leave the exhaust disconnected | At tick 200 it held 1,950 live and 50 spent, producing 2,560 SU. At tick 3,200 it held 1,200 and 800, producing 2,048 SU. At tick 4,040 it held 990 and 1,000, still producing 2,048 SU. | **10 mB went missing** after the exhaust filled. A lossless PACER circuit cannot rely on this behavior. |
| Fill a Reaction Vat with 3,000 mB of Spent Steam. Measure 60 settled ticks at each fan speed with ordinary air | One 32 RPM fan returned 250 mB of water, one 64 RPM fan returned 500 mB. The inventory total stayed at 3,000 mB. | The tested rates are 83.3 and 166.7 mB/s. One 64 RPM fan has very little spare capacity for the proposed Mega alone. |
| Use a 7×7×7 obsidian shell as a proxy for the proposed 1,200 resistance liner. Apply the plan's default dry-fire event at the center using Minecraft TNT interaction | The glass control inside broke. **All 218 shell blocks remained.** | The standard explosion does not satisfy the planned wall-break test. This is a material proxy, not a PACER failure test. |

The [turbine tick](../src/main/java/com/zet/modernindustry/power/IndustrialTurbineBlockEntity.java#L163) drains the input before testing exhaust space. [Power calculation](../src/main/java/com/zet/modernindustry/power/IndustrialTurbineBlockEntity.java#L250) removes the bonus at 75% but still permits operation at 100%. The [vat cooling logic](../src/main/java/com/zet/modernindustry/power/ReactionVatBlockEntity.java#L260) and [Spent Steam recipe](../src/main/resources/data/modernindustry/recipe/vat_cooling/spent_steam_condensation.json) explain the measured return rates.

<details>
<summary>Observed server output from the isolated verification run</summary>

```text
PACER CHECK tick=200 live=1950 spent=50 missing=0 SU=2560.0 rpm=32
PACER CHECK tick=3200 live=1200 spent=800 missing=0 SU=2048.0 rpm=32
PACER CHECK tick=4040 live=990 spent=1000 missing=10 SU=2048.0 rpm=32
PACER CHECK 32 rpm single fan air water in 60t=250
PACER CHECK 64 rpm single fan air water in 60t=500
PACER CHECK vanilla resistance proxy shell remaining=218/218 glass control broken=true
All 88 required tests passed :)
```

The test copy used default configuration and a disposable GameTest world. The material proxy used a 9³ test template with an empty interior except for the glass control one block east of center. The vat used a motor-driven fan two blocks east of the vat, facing west. The two samples covered ticks 45–105 and 155–215, with a speed change between them.

</details>

**First fix.** For a sealed pipe-fed circuit, reserve space for each matching unit of exhaust before consuming steam. On saturation, suspend production and remove shaft capacity. Resume without losing or duplicating the pending charge. Decide separately whether legacy open-cycle turbines may vent intentionally. Keep boiler-mounted behavior separate. Add a regression that checks the total before saturation, while blocked, after reload and after clearing the outlet.

## Size the plant around demand

Plan lines 110–117, 181–185 and 213–238. The following figures assume a unit volume multiplier, no backing bonus, the proposed 2:1 steam-to-hot-salt ratio, full supply, and 20 ticks per second. They are calculated requirements, not measured PACER output.

A standard pulse converts 4,000 mB of salt and can boil 8,000 mB of water. At the proposed 200-tick minimum interval that is **800 mB/s**. The existing pipe-fed turbines consume 1 mB every four ticks. The proposed Mega consumes 8 mB per tick.

| Consumers | Steam demand | Steam per 200 ticks | Time served by one standard pulse |
|---|---:|---:|---:|
| Four Industrial Turbines | 20 mB/s | 200 mB | 400 s |
| Sixteen Industrial Turbines | 80 mB/s | 800 mB | 100 s |
| Mega alone | 160 mB/s | 1,600 mB | 50 s |
| Mega and four | 180 mB/s | 1,800 mB | 44.4 s |
| Mega and sixteen | 240 mB/s | 2,400 mB | 33.3 s |

- **Treat 200 ticks as a minimum interval.** Fire on demand when the hot buffer is low, a full new batch fits and both returns can operate. With the Mega and four turbines, a fixed ten-second schedule would create 6,200 mB of surplus steam equivalent per cycle. Store hot salt and meter the exchanger instead of forcing all steam into pipes.
- **Specify throughput.** For a first prototype, try one exchanger operation of 100 mB hot salt plus 200 mB water every 20 ticks, producing 100 mB cooled salt and 200 mB steam. One module covers the Mega and four. Two cover the Mega and sixteen. Require both output tanks to accept the operation before consuming either input. Throttle idle modules. Test two distinct 64 RPM air fans and actual pump delivery at maximum combined demand.
- **Bound the batch.** Two 4,000 mB nozzles can supply 8,000 mB. A high-yield pulse wants 10,000 mB or 13,500 mB with full salt backing, before size scaling. Specify integer rounding, accessible cold storage, sump capacity, gas space and the volume formula. Show the exact shortfall before accepting a charge. Never discard an oversized batch.
- **Resolve the Mega's niche.** At 8 mB/t, 32 small turbines consume the same flow and produce 65,536 SU without their bonus or 81,920 SU with it. A hard-capped 65,536 SU Mega trades efficiency for one compact 64 RPM output. Define whether the cap includes the bonus. Test partial flow and cap enforcement. Pipe-fed small units turn at 32 RPM, so use separate networks or 2:1 gearing. The existing [heated water recipe](../src/main/resources/data/modernindustry/recipe/steam.json) already supplies compatible steam. If this is endgame progression, gate the Mega's construction or commissioning and preserve steam compatibility.

## Rules the controller needs before coding

| Plan lines | Risk | Recommended contract and acceptance test |
|---|---|---|
| 153–193 | Both the console and falling entity appear to own the pulse. Reload, a missing entity or two consoles could charge or pay out twice. | One server console owns a unique structure and cycle ID. Reserve charge, cold salt and output space together. Persist phase, remaining ticks, reservations and a completion marker. The falling charge is visual. Save and reload at each transition, including just before and just after the output commit. Reject a second owner. |
| 114–115, 156–166 | The active stages add up to 114–122 ticks with the default valve hold. The permitted 40-tick cycle is shorter. The hatch is sealed before release. | Make the interval a lower bound with nonnegative remaining cooldown. Distinguish the sealed outer hatch from the inner release gate. Suspend on any unloaded required chunk, including a valve path. Revalidate on resume. An unloaded position must never count as a breach. |
| 147–150, 168, 186–193 | Finding one valve within eight blocks does not prove that every route is isolated. An open branch, shared valve or cached pipe connection can bypass it. | For the first version, require the valve directly on the only sump outlet. Define its axis, permitted flow, owner and closed acknowledgment. Require physical closure before release. Test a real pump, removal, reversal, shared outlets, a bypass tee and unload. If later supporting eight-block runs, validate every reachable route with a bounded search. |
| 17–19, 161, 181–185, 215–223 | The diagram produces Vent Gas at the exchanger, the sequence produces it at the cavity and the scrubber exposes the same fluid it receives. No quantity or disposal path is specified. | Generate gas once in the console. Give the scrubber a defined rate and a separate recovered output. Specify gas produced per tier, capacity, pressure limit and a legal sink when nobody crafts capsules. Prevent direct extraction from skipping the scrubber. Give hot salt in, cold salt out, water in and steam out distinct faces. Use directional wrappers and test simple pumps. |
| 36, 106–109, 172, 191–204 | Any redstone edge can force a destructive event. Reload, a neighboring comparator or an operator trying to stop the plant could trigger one. A safe save/load guarantee needs explicit handling. | Retain the requested destructive preset as a deliberate server choice. Require explicit one-shot arming for override, a dedicated input, a new rising edge and server permissions. Standby and restored power must never force-fire. If block damage is enabled, model bounded damage to owned liner blocks explicitly and respect protections. With it disabled, verify zero terrain changes, including direct pipe damage. Provide independent client controls for flashes and shake. |

### Cavity and progression

- **Define the dimensions** in lines 53 and 139–170 as outside measurements or clear interior. For a first version use odd external widths and depths so the center ports have one position. Require exactly one console, breech and sump. Define valid nozzle rows, facing, corner rules, backing exclusions, and how to clear stale assembled states. Cache ownership and validate on relevant changes and before firing. A 15³ bounding box has 3,375 positions. Avoid per-liner scans, bulk state rewrites each tick and forced chunk loads.
- **Decide what the dome rewards.** Lines 51, 71, 80, 99–100 and 169 mix geological origin and placed-block scoring. A player can craft and place Rock Salt. Counting block IDs rewards construction anywhere. A location bonus needs independent provenance that survives edits. Under a centered spherical radius-10 model with all 1,178 shell blocks eligible, only 678 have an outward neighbor inside the sphere, or 57.6%. That misses 60% even before ports. This is a geometry example, not a prediction of generated terrain. Define the denominator and test the largest supported build.
- **Keep the worldgen decision narrow.** The current [project rule](../AGENTS.md#hard-rules-mandatory) says no new ore generation. The plan describes a non-ore deposit. If recorded, scope the exception to that exact feature. Do not silently relax the rule to permit other nonmetallic ores. The existing [salt recipe](../src/main/resources/data/modernindustry/recipe/salt.json) supports a worldgen-free prototype and old worlds. Choose one backing-tag scheme and define how generation handles existing structures, caves and chunk borders.
- **Make better fuel worth automating.** A two-loop standard charge repeats each deploy/fill step twice. Count both passes in JEI and balance calculations. Define an actual gas yield and scrubber rate before pricing an Industry Core for 2.5× output. The current [core recipe](../src/main/resources/data/modernindustry/recipe/sequenced_assembly/industry_core.json) has its own production chain. Show the player the next limiting resource and estimated time to the next pulse on the console.

## Integration and phase gates

The proposed virtual gas follows the right [existing bucket pattern](../src/main/java/com/zet/modernindustry/registry/ModFluids.java#L149). Include it in the explicit item capability list and in the gas tag. Keep it out of the turbine fuel tag. Continue to reject Spent Steam explicitly, even with a permissive datapack.

The pinned NeoForge JAR contains the proposed registry provider and biome modifier. The inspected Create 6.0.4 and 6.0.10 JARs both expose the kinetic update methods and use dedicated valve pipe behavior. See [API notes](API-NOTES.md#pacer-feasibility-checks--2026-12-26). Those checks establish available APIs. They do not prove a new valve, world feature or network packet works.

1. **P1 · Establish conservation.** Add a saturation regression for the current Industrial Turbine. Register the fluids, buckets and first recipes. Start with crafted Rock Salt. Add the worldgen provider to [server datagen](../src/main/java/com/zet/modernindustry/datagen/ModernIndustryDataGen.java#L31) when ready. Keep P2 shell tags out of P1 until their blocks exist. Move basic models, translations, loot, tabs and required registration into the phase introducing each block. Leaving them to P4 conflicts with the [existing asset suite](../src/main/java/com/zet/modernindustry/gametest/Phase8GameTests.java).
2. **P2 · Prove one safe playable loop.** Build a fixed 7³ cavity, one direct outlet valve, one basic exchanger and four existing turbines. Include gas handling sufficient for repeated pulses. Wire block entities, capabilities and client renderers into the actual [registration entry point](../src/main/java/com/zet/modernindustry/ModernIndustry.java#L49). Automate full-output, partial-unload, repeated-redstone, lost-controller and reload cases. Count every mB across tanks, transfer buffers and reservations.
3. **P3 · Scale.** Add the large shell, optional geology, recovered-gas tier and Mega Turbine. Verify real shaft capacity under load, starvation, blocked output and recovery. Test a shared drive cold start as well as independently powered auxiliaries. An undersized or unloaded return line should stop the cycle without deleting fluid.
4. **P4 · Playback and performance.** Use correctly sized templates for the new GameTests and Ponder scenes. The existing empty GameTest template is only 5³. Check all six new sprite references, both bucket paths, JEI, camera settings, packet isolation, render bounds and late-join synchronization. Repeat the [factory benchmark](FACTORY_TEST.md#assembly-workshop-retest) with and without shaders. Measure server tick cost, client frames and traffic during simultaneous pulses.

**Recipe toggles need their own test.** [ModRecipeTypes](../src/main/java/com/zet/modernindustry/registry/ModRecipeTypes.java#L33) only owns Modern Industry recipe types. The proposed Create mixing, crushing and sequenced assembly recipes will bypass its local filtering. Use appropriate load conditions or pack overrides for those recipes. Verify disabled recipes after resource reload in both automation and JEI. [NeoForge data load conditions](https://docs.neoforged.net/docs/1.21.1/resources/server/conditions/)

**Valve integration needs both checks.** Implement real Create pipe transport behavior or an explicitly buffered endpoint. If an exposed capability appears, disappears or changes identity, invalidate its cache. A continuously exposed wrapper must still enforce the current gate on simulation and execution. [NeoForge block capabilities](https://docs.neoforged.net/docs/1.21.1/inventories/capabilities/)
