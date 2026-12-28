# PACER review · v1.0.1 · 28 December 2026

**Resolved in 1.0.2.** All five fixes below are included. See the [1.0.2 verification report](PACER_1.0.2_TEST.md). The reproduction steps below apply to the historical 1.0.1 tag.

**Hold the release for the Manual mode and Drop Breech fixes.** The current build passed all 128 existing tests. Three of eight additional checks failed. The [proposed patch](diagnostics/pacer-1.0.1/proposed.patch) passed all 136 checks in a separate copy. The tagged source at `9e19f4e` and the existing JAR are unchanged.

[Run excerpts](diagnostics/pacer-1.0.1/results.txt) · [Original Ponder captures](diagnostics/pacer-1.0.1/ponder-original.jpg) · [Proposed Ponder captures](diagnostics/pacer-1.0.1/ponder-proposed.jpg)

## Findings

1. **High risk · Another Pulse 2 can release the spare charge during valve hold.** The [release guard](../src/main/java/com/zet/modernindustry/power/pacer/PacerConsoleBlockEntity.java#L361) checks whether the cycle is incomplete. The [heat transfer](../src/main/java/com/zet/modernindustry/power/pacer/PacerConsoleBlockEntity.java#L612) marks it complete just before the hold starts. A fresh edge in Manual mode then runs the early-release path. With two standard charges and 8,000 mB salt, the second edge consumed the spare, cleared the hold and started a live drop. The test recorded zero charges, Manual off, phase IDLE and a falling charge at 25% progress. The proposed guard checks the phase directly. Intentional early release before sealing still works.
2. **High risk · A temporarily unavailable console can make a linked breech act standalone.** When the [owner chunk is unavailable](../src/main/java/com/zet/modernindustry/power/pacer/PacerPortBlockEntity.java#L100), both [insertion](../src/main/java/com/zet/modernindustry/power/pacer/PacerPortBlockEntity.java#L171) and [redstone handling](../src/main/java/com/zet/modernindustry/power/pacer/PacerPortBlockEntity.java#L251) fall back to local operation. A test loaded a saved owner reference pointing into an unloaded chunk. The breech accepted a charge and started a live drop. This reproduces the unavailable-owner state using saved data. A player crossing a real chunk boundary was not part of this test. The patch suspends magazine access and samples the current signal on recovery.
3. **Medium risk · A removed breech can accept an item through a cached handler.** The test retained the top item handler, replaced the breech with air and inserted a charge. The handler returned no remainder, losing the charge. The patch rejects stale access. This test exercises the handler directly. It does not establish that a specific Create transport caches it after removal.
4. **Incorrect Manual lesson.** [Step nine](../src/main/java/com/zet/modernindustry/client/ponder/PacerManualPonderScene.java#L99) activates the same button as Pulse 1. The released scene has no Drop Breech. The patch shows a second button on the hatch, animates release and updates the wiring notes. [Original Pulse 2](diagnostics/pacer-1.0.1/manual-original.png) · [Proposed Pulse 2](diagnostics/pacer-1.0.1/manual-proposed.png)
5. **Turbine lesson can regress during regeneration.** The [shipped turbine lesson](diagnostics/pacer-1.0.1/mega-original.png) contains the correct 16 casings and one heavy shaft. The [template generator](../tools/pacer-ponder.cjs#L125) still builds a five-block-deep housing and four shafts. The proposed generator reproduces the current 5×5×1 ring. Regenerating all four PACER templates reproduced the proposed files byte for byte.

## Verification

| Check | Tagged v1.0.1 | Proposed patch |
|---|---|---|
| Data generation, build and dedicated server startup | Passed | Passed |
| Required Minecraft GameTests | 128/128 existing tests | 136/136 including the eight additions |
| Four extra Mega tests, one for each horizontal facing | 4/4 | 4/4 |
| Reload a falling standalone charge | Passed | Passed |
| Repeated edge in hold, unavailable console, removed handler | 3 failures | 3 passed |
| Shader-free PACER Ponder playback | 4/4 scenes, 37 keyframes | 4/4 scenes, 37 keyframes |
| Linked four-pulse plant | 301/301 full-capacity readings | 301/301 full-capacity readings |

The four orientation checks measured 64 RPM through the Mega Turbine Shaft and a Create shaft, stopped the rotor with an obstruction, then cleared it and checked restart and conservation. The full plant returned 1,000 mB Vent Gas, conserved 6,000 mB salt and 12,000 mB water and steam, and registered four drive reversals. The five turbines supplied 75,776 gross SU. Creative Motors drove the auxiliaries, which registered 2,560 SU separately.

All runs used temporary copies, Minecraft 1.21.1, NeoForge 21.1.172, Create 6.0.4-73 and Ponder 1.0.52. The 91 imports also resolved against Create 6.0.10 and its bundled libraries. That second version received a static check only. A clean rebuild matched the existing JAR entry by entry. The test client used no shader pack. A temporary client helper selected the four lessons and accelerated playback to capture their keyframes. Its initial simulation distance of four was outside Minecraft's supported range, so later runs used five. The helper is excluded from the patch. The proposed contact sheet uses the first Mega caption from the earlier test of the same turbine template because the final capture caught the opening fade. The other 36 captures come from the final run.

## Reproduction

The [patch](diagnostics/pacer-1.0.1/proposed.patch) includes the eight regression tests. The commands below assume a clean v1.0.1 copy and a copy of the patch at its root. To exercise the original gameplay with the eight additional tests, apply just the test changes.

```bash
git apply --include='src/main/java/com/zet/modernindustry/gametest/*' proposed.patch
./gradlew runGameTestServer --offline --console=plain
```

For the corrected run, start in a second clean v1.0.1 copy. Applying the full patch to a fresh export of the tag reproduced the tested source files and resources.

```bash
git apply --check proposed.patch
git apply proposed.patch
./gradlew runData --offline --console=plain
./gradlew build --offline --console=plain
./gradlew runGameTestServer --offline --console=plain
```
