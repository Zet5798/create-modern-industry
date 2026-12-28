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

### Updating a plant

Keep the existing 1.0.1 wiring. Pulse the button under the Gas Scrubber to spray. Wait until Goggles show **Sealed · Power Drop Breech to release**, then pulse the Drop Breech once. The valve reopens after the hold. A pulse before the seal is ready or on a standalone breech can still release a live charge.

Use NeoForge 21.1.219 or newer with Create 6.0.10. Replace the old Modern Industry JAR with `modernindustry-1.0.2.jar`.
