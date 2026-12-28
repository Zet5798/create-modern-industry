# Create: Modern Industry 1.0.2

Minecraft 1.21.1 · NeoForge · Create required · JEI optional

### Fixed
- Manual PACER ignores extra Drop Breech pulses during the drop, detonation and valve hold. A second signal during the hold can no longer spend the next charge or interrupt the seal.
- A linked breech waits while its console chunk is unavailable. It resumes without replaying a held signal.
- A removed breech rejects deliveries through previously opened item handlers, so the sender keeps the charge.
- The Manual Ponder lesson now shows the two separate inputs and the falling charge. Shorter captions leave more room for the controls.
- Regenerating the Mega Steam Turbine lesson preserves the 5×5×1 casing ring and single front shaft.

### Added
- Eight Minecraft regression tests cover repeated pulses, missing or removed blocks, saving mid-drop and all four horizontal turbine orientations.
- Two additional tests cover cold starts and sustained operation on turbine power.

### Updating a plant

Keep the existing 1.0.1 wiring. Pulse the button under the Gas Scrubber to spray. Wait until Goggles show **Sealed · Power Drop Breech to release**, then pulse the Drop Breech once. The valve reopens after the hold. A pulse before the seal is ready or on a standalone breech can still release a live charge.

Use NeoForge 21.1.219 or newer with Create 6.0.10. Replace the old Modern Industry JAR with `modernindustry-1.0.2.jar`.

## Verification

- [Self-powered build and schematics](docs/PACER_SELF_POWERED.md) · [Earlier plant tests and Ponder captures](docs/PACER_1.0.2_TEST.md)
- Verified with Create 6.0.4-73 on NeoForge 21.1.172 and Create 6.0.10 on NeoForge 21.1.219.
- All 138 required GameTests passed on each stack. Two extra schematic reload tests passed on Create 6.0.10. The dedicated server reached ready state on the pinned build.
- With shaders off on Create 6.0.10, the Assisted and Manual plants each completed ten cycles without Creative Motors or stored steam. Each reached 75,776 gross SU and used 1,408 SU for its own equipment. A Hand Crank supplied startup power.
- All 14 Ponder scenes finished in the client. The report includes all 80 keyframes.
- The release JAR excludes all test classes, test structures and data generation caches.

The SHA-256 checksum for `build/libs/modernindustry-1.0.2.jar` is `9caf411bf0fc75e21d8936b141eeff100f47e5846cfcfefd4ec7f019b5cb7f8f`.
