# PACER and Create integration review

This review records the pre-implementation findings. See the [revised plan](CREATE_INTEGRATION_PLAN.md) and [completed tests](CREATE_INTEGRATION_TEST.md) for the current build.

**Original recommendation.** Build the first tutorial around a working Create contraption. Keep the seal, charge accounting, heat conversion and failure checks in Modern Industry. Let the player build the transport, timing, power transmission and readouts with familiar Create blocks.

Reviewed the 26 December 2026 draft of `create_integration_plan.md` against Modern Industry 0.1.0, Minecraft 1.21.1 and NeoForge 21.1.172. Line numbers refer to that draft.

## What already works

A disposable copy ran the 110 existing GameTests plus five diagnostic tests on Create 6.0.4-73. **All 115 passed.** The positive and negative observations below describe the current mod. The [API notes](API-NOTES.md#create-interaction-review--26-december-2026) also cover bytecode checks against Create 6.0.10.

| Experiment | Observation |
|---|---|
| Depot → 16 RPM Mechanical Arm → Chute → roof breech | The arm picked up one Standard Pulse Charge. The Depot and arm ended empty, the console counted one charge and the 7×7×7 chamber stayed formed. |
| Simulate and execute insertion through Create's Chute arm point | Exactly one charge reached the console. No custom arm registration was needed. |
| Replace the liner east of the breech with an X-axis shaft | The chamber lost its seal and requested a liner or viewport at that position. |
| Pass a full Synthetic Fuel Canister through Create's generic emptying helper four times | Each pass removed 1,000 mB. The same canister item returned with 3,000, 2,000, 1,000 and finally 0 mB. Simulation left the input untouched. |
| Use NeoForge's container transfer helper on an empty Fuel Burner | The burner took 1,000 mB of fuel, leaving 3,000 in the canister. It rejected a full Oxygen Bucket. |

To reproduce the first result, place a Chute directly on the roof hatch, an upright arm two blocks west of the Chute and a Depot two blocks north of the arm at the same height. Set the Depot as input and the Chute as output. Drive a small vertical-axis cog immediately south of the arm. The test configured the points before applying power and waited for delivery. An earlier check at tick 210 caught the arm still moving.

The two fluid probes exercised the transfer functions. A physical Item Drain recycling line and Deployer refill line still need end-to-end tests. Only the pinned version ran in Minecraft.

## Give the player a buildable layout

**Blocking · lines 52, 67–71, 97–100, 124–130 and 156.** The [validator](../src/main/java/com/zet/modernindustry/power/pacer/CavityValidator.java#L145) fixes the hatch at roof center. Every side neighbor belongs to the seal. A wider item capability cannot free a block space. Putting the Chute on top also takes the position currently sampled for a release edge.

Keep the sealed hatch and load through the top. Let a player rotate a Mechanical Arm or meter a belt into the Chute. If a separate 16 RPM shaft on the hatch is essential, first prototype a raised winch with its own accessible connection above the seal. That changes the physical design. Keep the existing hatch in place for old saves and show a working 7×7×7 build before committing to that change.

**Blocking · lines 18, 53, 139–147 and 175–177.** The [scrubber needs the console front](../src/main/java/com/zet/modernindustry/power/pacer/PacerConsoleBlockEntity.java#L139). The four lateral neighbors are shell and the inside must remain clear. A Link attached directly to the console cannot coexist with the scrubber on a working plant. The sump has the same conflict with the valve below.

Use the [existing scrubber interaction](../src/main/java/com/zet/modernindustry/power/pacer/GasScrubberBlock.java#L54) for accessible controls and extend its [existing PACER Display Source](../src/main/java/com/zet/modernindustry/compat/display/ModDisplaySources.java#L85). For example, prototype a close request on its outward face for a Redstone Link. Leave the top gas pipe and a side shaft free. Keep its existing gas comparator reading. Show another layout for manual controls if the same face is needed twice. Preserve the existing wrench rotation gesture.

## Let Create handle distribution and measurement

**High · lines 68, 86–90, 100–103.** A full 4,000 mB canister can never fit entirely into the [1,000 mB engine](../src/main/java/com/zet/modernindustry/power/FuelEngineBlockEntity.java#L41) or [1,000 mB burner](../src/main/java/com/zet/modernindustry/power/FuelBurnerBlockEntity.java#L41). The burner's oxygen buffer takes only 500 mB. Create's arm sees zero transferable items when the sole destination returns the same canister with a new amount. An empty bucket has a different item ID, but the arm still needs a destination for it.

Teach a belt feeding an Item Drain, then pipes and a Mechanical Pump to the machine. Route partly full canisters through again. Use a Deployer for direct interactions that already work by hand. Verify a real return path with an obstructed output before advertising it. Defer custom fuel arm targets. Test recipe fluids on the Press and Assembler, including water and hydrogen respectively. Keep the current fuel tags.

**Medium · lines 90, 103 and 144–147.** A comparator reports readiness or heat. A Redstone Link transmits power. A Smart Observer detects matching content or flow. Use a Threshold Switch on a tank or implement Create's `ThresholdSwitchObservable` for one read-only quantity such as stored pressure. Avoid exposing the console's gas to pipe extraction. Prove each signal separately, including what happens when the tank is full or the controller unloads.

## Keep the PACER safety rules small and explicit

**Blocking · lines 35, 75–82, 137–144 and 158–160.** The draft lets an ordinary Deployer issue a manual drop and makes a mistimed manual drop destructive. That bypasses the intended operator restriction. Treat each signal as a request. With no power, insufficient salt, excess pressure or an open seal, hold the charge and report the missing condition. Keep deliberate destructive overrides behind the existing [one-shot operator arming](../src/main/java/com/zet/modernindustry/power/pacer/PacerConsoleBlockEntity.java#L227). If dangerous manual play remains a design goal, require explicit operator arming for that risk. A lost seal after release remains a meaningful failure. Reject held or replayed inputs across load, mode changes and power restoration.

The [current start routine](../src/main/java/com/zet/modernindustry/power/pacer/PacerConsoleBlockEntity.java#L369) removes one charge before closing. Reserve the actual stack until release or consume it once at release. Test a stalled winch, cancellation and reload on both sides of that boundary. Keep safe pickup separate from idle detection. [Dismantling](../src/main/java/com/zet/modernindustry/power/pacer/PacerConsoleBlockEntity.java#L460) drops charges but does not recover stored salt or gas. Require drained, disarmed standby or preserve contents. Refuse wrench removal of assembled panels until a safe teardown, including when the controller is unloaded.

**High · lines 30, 114–121, 139 and 144.** Use a Gearshift to reverse rotation and a Clutch to pause. Create's Fluid Valve travels at `abs(RPM) / 320` per tick. The draft's `/ 160` doubles that rate. Use native valves for ordinary flow control. Keep a PACER-specific seal check for blast containment. Create's valve can still be marked disabled while opening. If the console requests closure, keep that signal asserted continuously through [the one-tick DETONATING phase](../src/main/java/com/zet/modernindustry/power/pacer/PacerConsoleBlockEntity.java#L408) and the hold. Notify neighbors on transitions and test with a real Link pair.

**High · lines 29–38, 122, 131 and 149–152.** [The shared saved type](../src/main/java/com/zet/modernindustry/registry/PacerBlockEntities.java#L18) is `modernindustry:pacer_port`. Removing two valid blocks can prevent old entries from loading before `Owner` and `Latch` are read. Preserve compatible IDs or migrate by saved block state. Test an actual old world at idle, during closing and after heat conversion. Check for missing block entities, accidental firing, duplicate heat and lost charges. Bring minimal model, renderer and [Ponder binding](../src/main/java/com/zet/modernindustry/client/ponder/PacerCavityPonderScene.java#L96) changes into the phase that changes the types.

## Keep the three phases, narrow the changes

1. **C1 · Prove the existing routes.** Keep the powered Chute test. Add real Funnel and Deployer cases with blocked destinations, simulation and reload. Test a full Item Drain circuit. Audit all nine machines using a table of supported input, output, wrench and monitoring behavior. Lines 54 and 84–103 name five for refilling. Explicitly cover the Electrolyzer, Electrorefining Cell, Centrifuge and Industrial Turbine with relevant regression checks. Add only missing interactions.
2. **C2 · Build one working control circuit.** Start with a sealed 7×7×7 plant, connected scrubber, visible charge feed, a Link pair and a Gearshift. Give the player one clear signal to act on and an explanation in Goggles when a request is refused. Reuse the current pulse logic for both control modes. Require stall recovery, an old save upgrade and a four-pulse run. Report the 75,776 SU baseline as gross output and measure auxiliary consumption separately.
3. **C3 · Teach the build.** Show the Depot and Chute first, the valve drive second, then optional sensing and manual sequencing. Use the same coordinates and exposed faces as the passing plant. Check all three Ponder stories on a client. Include shader playback and a 6.0.10 runtime check for the changed interactions. An import scan alone cannot exercise them.

The recommendations to defer direct arm targets and reconsider the separate winch change the draft's locked scope. They are proposals for review. The original draft and gameplay files are unchanged.
