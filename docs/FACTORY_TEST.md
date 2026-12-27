# Foundry 2027 factory test

26 December 2026 · Minecraft 1.21.1 · Modern Industry 0.1.0

[Compare the same camera with and without shaders](foundry/factory.html) · [Shaders off](foundry/factory-off.png) · [High](foundry/factory-high.png) · [Ponder scenes](foundry/ponder.jpg)

![The running factory with Complementary Unbound on High](foundry/factory-high.png)

## Assembly workshop retest

The [workshop update](WORKSHOP.md) adds moving workpieces to all 32 assemblers in this scene. The rows below use the original 225-machine setup on Create 6.0.10 with Complementary Unbound and Euphoria Patches on High. Each row covers a 400-tick window after 300 warm-up ticks at the same camera. The radial cylinder test uses a separate rig. The 16 fuel engines in this steam benchmark remain standalone.

| Build | Average FPS | Frame p95 / p99 | Server mean / p95 | Slowest server tick | TPS |
|---|---:|---:|---:|---:|---:|
| [Full workpiece models](foundry/workshop-factory.csv) | 57.36 | 21.02 / 28.20 ms | 3.19 / 5.08 ms | 25.83 ms | 20.0 |
| [Same build, second run](foundry/workshop-repeat.csv) | 55.29 | 21.41 / 27.11 ms | 3.22 / 4.96 ms | 13.40 ms | 20.0 |
| [Workshop build, 24-block item range](foundry/workshop-final.csv) | 63.15 | 21.27 / 26.74 ms | 3.19 / 5.22 ms | 25.45 ms | 20.0 |

The optimized JAR averaged 63.15 FPS over 1,262 frame intervals, about 12% above the mean of the two unoptimized runs. One frame took 50.95 ms. The previous artwork averaged 71.25 FPS with this shader profile, so the new machinery still costs frame time. All three current runs sustained 20 TPS, with no server tick above 50 ms during the measurement.

To isolate the cost of the new animation, a disposable renderer alternated between four ten-second windows in the same world. Normal rendering averaged 57.13 FPS, hiding workpiece models gave 64.85 FPS, hiding the whole mechanism gave 76.66 FPS, and restoring normal rendering gave 61.60 FPS. This is a diagnostic comparison. Frame rate varies between windows and machines.

The shipping renderer retains moving parts at all distances. Beyond 24 blocks it skips only the small workpiece models. The spyglass, Ponder and JEI retain the full view. The camera, pumps and processing setup did not change. The earlier factory numbers below predate this artwork.

At tick 2,650 all 160 heads had produced output. The 32 assemblers had made 2,816 Industrial Components. All 16 circuits retained the original 1,000 mB per circuit and the turbines kept turning after warm-up. The [updated Ponder sheet](foundry/workshop-ponder.jpg) includes the tenth lesson for Engine Cylinders.

![Aisles of working overhead heads with the new assembly gantry](foundry/workshop-floor.jpg)

## Original factory layout

The factory contains **225 operating machines** across all nine types. Each connected vat counts once. The same layout contains 313 Modern Industry blocks when vat members are counted separately.

| Equipment | Count | Evidence |
|---|---:|---|
| Hydraulic Press | 32 | Refined iron plates from refined ingots and water |
| Electrolyzer | 32 | Both hydrogen and oxygen collected from water |
| Electrorefining Cell | 32 | Refined ingots from crushed raw iron and water |
| Centrifuge | 32 | Flint and chance outputs from gravel and water |
| Precision Assembler | 32 | Industrial components from plates, gear blanks, electron tubes and hydrogen |
| Fuel Burner | 16 | Kindled under Create Basins, consuming Synthetic Fuel |
| Fuel Engine | 16 | Each powered an Encased Fan at 32 RPM |
| Industrial Turbine | 16 | Live steam from a heated Mixer, with shaft output and pumped exhaust |
| Reaction Vat | 17 pools | Sixteen five-block condensers and one 25-block cooling pool |

All 160 heads had completed work by tick 100. At tick 2,650 the factory had delivered 5,632 plates, 2,816 refined ingots, 2,816 industrial components and 5,088,000 mB of gases in each final run. The centrifuges yielded 6,345 items without shaders and 6,352 on High, including random byproducts.

The client harness supplied raw ingredients and collected finished products every five ticks. Creative Motors drove the overhead machines, mixers and pumps at 64 RPM. The steam circuits used real Create pipes, filters and kinetic drives, with no water added after startup. The measured workload includes the harness. It excludes long-distance transport, chunk loading during travel, multiplayer latency and unrelated modpack content.

## How to build the recirculating loop

The footprint below shows the Basin layer, viewed from above. North is up. Adjacent V blocks form a single connected vat.

```text
        shaft
          ↑
 B  S  →  T
 ↑  E     ↓
 W  F     V
 V  V  V  V
```

1. **B** is a Basin above a Fuel Burner. Fill the burner with Synthetic Fuel. Position a powered Mechanical Mixer two blocks above the Basin. Set the Basin filter to a Steam Bucket and add **1,000 mB of Water**.
2. **S** is a Smart Fluid Pipe filtered to Steam. A Mechanical Pump pushes east toward **T**, the north-facing Industrial Turbine. The shaft side cannot accept fluid.
3. Pump Spent Steam south from the turbine into **V**. Face the Fuel Engine **E** and the Encased Fan **F** south so the fan blows across the pool.
4. **W** is a Water-filtered Smart Fluid Pipe. Pump north into the Basin. Each arrow between blocks is a pump. Drive its cogwheel with the matching axis.

The water is recirculated. The engine and burner need fuel. The mixer and three pumps each drew 256 SU. The fan consumed 64 SU. A turbine supplied 2,560 SU with low backpressure. Subtracting these loads gives **1,472 SU** of theoretical headroom. The fixture used separate drives, so this figure does not demonstrate a self-starting plant on a common shaft.

## What failed and how it was fixed

- The Fuel Burner registered heat for Create tank boilers only. Basins now read native Create heat and the saved fuel restores that state on load.
- One 500 mB batch did circulate, but all 16 turbines were waiting for the Mixer at tick 2,100. Starting with two batches kept every shaft turning from tick 250 through tick 2,650. At tick 2,100 the loops held 8,128 mB of water and 7,872 mB of steam in total. By tick 2,200 steam had risen to 15,472 mB, confirming a new boil from condensate.
- The [GameTests](../src/main/java/com/zet/modernindustry/gametest/SteamCircuitGameTests.java) exercise both setups. The single-charge test stops the fan at tick 350, checks for retained exhaust at tick 600, restores cooling, accounts for all 500 mB at tick 1,800 and checks a second batch at tick 2,650. The buffered test checks shaft rotation and turbine power every tick after startup.
- The separate 5×5 pool started with 83,500 mB of Volatile Electrolyte. At tick 2,650 it contained 80,225 mB of input and 3,275 mB of Synthetic Fuel. No volume was lost.

## Performance

| Earlier Foundry build | Average FPS | Frame p95 / p99 | Server mean / p95 | Slowest server tick | TPS |
|---|---:|---:|---:|---:|---:|
| Shaders off | 168.63 | 8.71 / 11.81 ms | 2.87 / 5.44 ms | 15.86 ms | 20.0 |
| Complementary Unbound + Euphoria, High | 71.25 | 18.30 / 23.05 ms | 2.96 / 4.94 ms | 16.14 ms | 20.0 |

The final samples contain 3,368 and 1,424 frame intervals respectively. No measured server tick exceeded the 50 ms budget. Shader rendering more than doubled mean frame time, from 5.93 ms to 14.04 ms. A preliminary High run before the last Ponder revisions averaged 73.67 FPS.

The benchmark used an Intel Core i7-4790, Radeon RX 6600 XT, Mesa 26.2.4 and a 1280×720 hardware-rendered window on an isolated display. Render and simulation distance were both five chunks. VSync was disabled. The camera, layout, time of day and settings were held constant between runs. The shader profile used Minecraft 1.21.1, NeoForge 21.1.219, Create 6.0.10, Ponder 1.0.82, Iris 1.8.14-beta.1 and Sodium 0.8.13. The mod itself was built against NeoForge 21.1.172 and Create 6.0.4-73. The installed Sodium version needs the newer test runtime.

The first 300 ticks warmed up the scene. The next 400 normal ticks covered approximately 20 seconds. FPS comes from elapsed time between rendered frames. Tick costs come from the integrated server’s tick history. The 95th percentile is the time that 95 percent of samples met or beat. Camera changes, screenshots, Ponder playback and the accelerated portion after tick 970 were outside the timing window.

Iris reported Complementary Unbound r5.9.3 with Euphoria Patches 1.10.5 on High, and its API confirmed the shader pack was active. Flywheel switched from its indirect backend to off with the pack enabled. The ordinary renderers still drew the moving parts. Logs included shader compiler warnings about uninitialized variables and optional pack entries. The fixed camera test found no shader compilation failure, OpenGL error, missing mod model or crash. Performance is specific to this workload and hardware.

[Recorded counters by tick](foundry/factory.csv) include total collected items and gas volumes. Values are cumulative for each output type. Basin and turbine readings omit fluid currently in the Mixer output, vat or exhaust. The balance check includes those reservoirs. Chance outputs from gravel can differ across runs.

The builds used local dependencies. To repeat the two server-side circuit tests, run the full `./gradlew runGameTestServer --offline --console=plain` task in a disposable development world with default settings. Look for the two tests in the `steamCircuit` batch. The visual benchmark used a separate development client harness.

## Original Ponder playback

Three replays covered the pinned Create 6.0.4-73 with Ponder 1.0.52, plus Create 6.0.10 with Ponder 1.0.82 both with shaders disabled and on High. Each replay covered 3,722 scene ticks across 37 keyframes. The client opened each registered item through Ponder, stepped through the instructions, captured every keyframe and checked the scene ID, target block entity and finished flag. All nine scripts reached their last tick. The screen captures showed that the original templates clipped overhead blocks. Rebuilt templates include the full height of each scene. The turbine’s percentage signs also caused an on-screen formatting error. The corrected lesson uses plain text and places its captions beside the assembly.

![A keyframe from each of the nine lessons](foundry/ponder.jpg)

Playback was accelerated. These checks cover loading, rendering, caption content and completion. Normal-speed reading comfort, other shader packs and a complete modpack launch remain outside the test.
