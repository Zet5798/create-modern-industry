# Create integration · C1–C3

**Implemented and tested on 26 December 2026.** [Workshop connections](WORKSHOP.md#connect-the-nine-machines) · [Operator guide](PACER.md#build-the-create-controls) · [Test results and shader-free captures](CREATE_INTEGRATION_TEST.md) · [Compatibility notes](MODPACK_API.md)

[The 1.0.2 follow-up](PACER_1.0.2_TEST.md) covers the separate Manual release button, the Mega rotor lesson and both operating modes with Create 6.0.10.

Revised 26 December 2026 after the [in-game design review](CREATE_INTEGRATION_REVIEW.md). This revision supersedes the proposed blanket conversion of the roof and floor ports. Modern Industry owns the recipe, charge, containment and heat balance. Players supply transport, signals and drive hardware with Create. Existing plant layouts remain playable.

## C1 · Let players use familiar tools

- Feed the existing roof breech from above. Start with a Chute. Add a Depot and a Mechanical Arm or meter a belt with a Funnel. A Deployer can use the normal loaded-hand interaction. A spent Deployer must leave the magazine alone. Preserve the existing charge tag and each item's stack limit.
- Use Create's Item Drain, return route, pumps and exposed tank faces. An engine or burner accepts 1,000 mB of fuel, while the oxygen buffer holds 500 mB. Send oxygen through a pipe. Test real containers and backpressure. Keep partial canisters intact.
- Use the Wrench for disassembly and configuration. Guard live controls, assembled liners, stored contents and unresolved owners. Keep the existing block and block entity IDs.
- Cover the Press, Electrolyzer, Electrorefining Cell, Centrifuge, Assembler, Vat, Burner, Engine and Turbine with their own valid recipes, media and Create workspaces. Reuse existing monitoring and provide a scalar Threshold Switch reading where a tank alone cannot express the quantity.

## C2 · A player-built control circuit

- Keep the existing Blast Valve as the pressure barrier. For the advanced build, put a **Create Fluid Valve** in the vertical hot pipe immediately below. Drive the shaft through a Gearshift. A Clutch pauses travel. Rotation and the enabled state come from Create. Use the existing port type for old worlds.
- The front of a bare console or the outward face of its attached scrubber transmits a close request. A pair of Redstone Links can reverse the Gearshift. Assert the request continuously from closing through the final hold tick. Preserve the gas pipe above the scrubber, side shaft and existing comparator. Extend the existing Display Link and Goggles diagnostics.
- The Wrench selects **Standby**, **Assisted** and **Manual**. An empty hand toggles assisted operation. In Assisted, the existing cycle coordinates spray, release and hold. An installed external valve must respond. In version 1.0.1, pulse below the scrubber to spray, then power the Drop Breech only after the seal is confirmed. An early breech pulse drops a live charge. Require a fitted valve, a confirmed seal and sufficient salt and capacity. Wait for forward reopening after hold.
- Ignore held signals and repeated edges during the drop, flash and hold. Allow cancellation before release without losing the item. Never grant a Deployer operator privileges. Retain the existing session-only operator override and the real consequences of a breach after release. Preserve saves made before the new modes, including already consumed charges.
- Test blocked and reversed drives, reload, stale input, recovery, conservation and the working four-pulse plant. Measure gross output separately from auxiliary loads.

## C3 · Show the complete build

Teach the roof loader, valve circuit and optional monitoring in Ponder. Show state on the existing Foundry controls. Keep the first build small. Test the nine machines and plant in Minecraft, play all lessons with shaders disabled and check captions and rendered frames. Check the packaged resources, supported Create APIs, disabled configuration and dedicated server startup. Record observed results separately from these targets.
