# Create: Modern Industry 2.0.0

Minecraft 1.21.1 · NeoForge · Requires Create · JEI optional

![Cold-start PACER installation](docs/curseforge/media/01-pacer-surface.png)

## Before upgrading

**Back up your world.** An existing 1.x chamber will enter Standby. Stop the charge feed, take stored charges from the old Console with an empty hand and drain fluids before dismantling it. Use empty buckets for whole buckets and pump from below for the rest. [Recovery and rebuild guide](docs/PACER_V2.md#recover-a-102-plant)

Install a single copy of `modernindustry-2.0.0.jar` on both client and server. Use NeoForge 21.1.219 or later for Create 6.0.10. Replace old schematic copies and craft a fresh Operator’s Manual from a Book, Redstone and Salt.

## Building the new plant

- Find Rock Salt with the Probe. Run a Cavity Dissolver with rotation and water, or dig a lined cavity. Fit 8–96 casing rings and wrench a window open to see the drop.
- Build a sealed surface room around the controls and a Primary Heat Exchanger. The Flange takes cooled salt. The Blast Valve feeds the hot line. Use the Relief Valve, Scrubber and Create instruments to manage gas.
- Send steam to the turbines and cool the exhaust in connected Reaction Vats. At 16 rings a bank can boil 212 mB of water per 100 mB of hot salt. At 96 rings it can boil 330 mB.
- Run in Assisted or wire the two Manual inputs. **Wait for the seal before activating the Breech.** An early pulse or an unlinked Breech can drop a live charge.
- Hold W on the Wellhead Flange for the new dome lesson. All eight PACER lessons and the 12-page book cover the surface design.

[Build guide](docs/PACER.md) · [Tested startup sequence](docs/PACER_SELF_POWERED.md) · [Brick](docs/schematics/pacer-brick.nbt) · [Paper](docs/schematics/pacer-paper.nbt) · [Full change history](CHANGELOG.md)

## Local release checks

| Check | Result |
|---|---|
| Offline data generation and build | Passed on Java 21. The JAR excludes test classes, test structures and data caches. |
| Create 6.0.4-73 · NeoForge 21.1.172 | 158 of 158 GameTests passed (including dome volume/overflow feedback, nozzle wall marker, and Heat Exchanger dry-port hints). Dedicated server reached `Done (0.566s)!` (`2857` recipes, `2521` advancements, zero errors). |
| Create 6.0.10 · NeoForge 21.1.219 | All 102 imports resolved. Earlier packaged client check matched all 256 connected texture cases and loaded all 34 tooltip descriptions. |
| Client with shaders off | All 18 Ponder scenes finished. Captured 103 keyframes and verified that the three component lessons open first. |

**Earlier T10 checkpoint** · The previous build passed 155 packaged tests on Create 6.0.10 including two schematic replays. Both unrotated schematics started with empty tanks. After pump filling and a hand start, each ran ten pulses without Creative Motors and delivered 75,776 SU gross across the five turbines. Each retained 12,000 mB of water and 6,000 mB of salt and recovered 2,500 mB of Vent Gas. The replay used Create’s template loader in a clear test area. It did not run a survival Schematicannon.

[Current verification](docs/diagnostics/foundry-review.txt) · [Earlier T10 record](docs/diagnostics/pacer-v2-release.txt) · [CurseForge kit](docs/curseforge/PUBLISH_CHECKLIST.md)

The SHA-256 checksum for `build/libs/modernindustry-2.0.0.jar` is `a323beffa9bb3b7f5f44460108f6af828109f3854a525888d6d5099c76aa95b3`.
