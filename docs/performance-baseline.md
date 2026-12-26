# Performance baseline

Check every fps gate and tick-time gate of the [engineering backlog](plan/engineering-backlog.md) with the setup on this page.

## Target player PCs

The mod must run well on the PCs that players use. A developer's own PC is never the target, because most developer PCs are faster than most players' PCs (lead, 2026-10-25, D284).

The targets are the two tiers that Mojang published for Java Edition on 2026-07-21 ([Minecraft: Java Edition system requirements](https://www.minecraft.net/en-us/article/minecraft-java-edition-system-requirements)):

| Tier | CPU | RAM | GPU | Vanilla target |
| --- | --- | --- | --- | --- |
| Minimum PC | 4 cores | 8 GB (12 GB with integrated graphics) | Vulkan 1.3, 2 GB VRAM | 1080p, 30 fps, Fast preset |
| Recommended PC | "A stronger modern processor" | 16 GB | 6 GB VRAM | 1080p, 60 fps, Fancy preset |

Every speed gate holds on both tiers. For example, 20 Gallimimus on screen keep at least 30 fps on the minimum PC with Fast graphics, and at least 60 fps on the recommended PC with Fancy graphics.

**Dev runs.** The dev runs use Java 25 (`java_version=25` in `gradle.properties`). `gradle.properties` also sets `org.gradle.jvmargs=-Xmx3G`. This flag sets the heap of the Gradle process. The run tasks in `neoforge/build.gradle` and `fabric/build.gradle` add no `-Xmx` flag. The NeoForge runs use the folders `neoforge/runs/client`, `neoforge/runs/server`, `neoforge/runs/data` and `neoforge/runs/gameTestServer`. The Fabric runs use `fabric/runs/client` and `fabric/runs/server`. The Fabric GameTest run `runGameTest` uses `fabric/build/run/gameTest`, the folder that Loom sets.

## Fixed client settings

| Setting | Value |
| --- | --- |
| Window size | 1920 × 1080 |
| Graphics | Fast for a minimum-PC gate. Fancy for a recommended-PC gate. |
| Render distance | 12 chunks |
| Simulation distance | 12 chunks |
| Shaders | None |
| Optimization mods | None |
| Fullscreen | Off |
| V-Sync | Off |
| Max framerate | Unlimited |

## Test world

| Item | Value |
| --- | --- |
| Game mode | Creative |
| World type | Superflat |
| Structures | The GameTest structures `herd_arena` and `herd_track`, from `common/src/main/resources/data/projectnublar/structure/` |
| Time | Locked at time of day 1000 (morning): `/time set 1000`, then `/gamerule advance_time false` |
| Weather | Clear: `/weather clear`, then `/gamerule advance_weather false` |

To place a structure, use `/place template projectnublar:herd_arena` or `/place template projectnublar:herd_track`.

## How a gate is checked

A developer checks a gate on their own PC by comparing with vanilla (lead, 2026-10-25, D284):

1. Measure the test world with the content that the gate names, for example 20 Gallimimus or one paddock of 20 animals.
2. Measure the same world on the same PC with the same settings, without that content.
3. The gate passes when the difference stays inside the allowed difference.

The package that owns a gate states its allowed difference in its task plan. The lead reviews it there.

| Value | Reading | Result |
| --- | --- | --- |
| fps | The fps value on the F3 screen. Take three readings, one minute apart. | The median of the three readings |
| Server tick time (ms gates) | The F3 line that starts with `Integrated server @`, in single player (lead, 2026-10-25, D285). On 1.20.1, the line was `Integrated server @ N ms ticks`. On 26.2, the line is `Integrated server @ N/T ms, X tx, Y rx` (`net/minecraft/client/gui/components/debug/DebugEntryTps.java:48` in the 26.2 sources). N is the smoothed server tick time in ms, with one decimal. T is the target time of one tick: 50.0 ms at 20 ticks per second. On every tick, the game sets N to 80 % of the old value plus 20 % of the new tick time (`net/minecraft/server/MinecraftServer.java:1012`). 1.20.1 used the same rule. The default F3 profile shows the line (`DebugScreenEntries.java:85-104`). In a frozen or sprinting game, the line adds ` (frozen)`, ` (frozen - stepping)` or ` (sprinting)` after `ms`, and T shows `-` while the game sprints (`DebugEntryTps.java:29-45`). Read the line only at normal speed. A developer checks the line once in a 26.2 client (M0.P2 Task 24). Take three readings, one minute apart. | The median of the three readings. Use this row for the gates set in ms, except the gates named under the table. |
| Server tick rate (ticks-per-second gates) | Run `/debug start`. After 60 seconds, run `/debug stop`. | The ticks per second that `/debug stop` reports. Use this row only for the "20 ticks per second" gates. |

The single-player F3 reading cannot test these gates. The reasons in the list are for the 1.20.1 line, which showed whole milliseconds. The 26.2 line shows steps of 0.1 ms. On 26.2, the reasons for lines 3964, 4456 and 5931 and for the 5 ms peak of line 4457 still hold. The reasons for the 1 ms average of line 4457 and the 2 ms increment of lines 6801 and 6012 do not hold. These three gates stay on the list until the package that owns each gate checks it against the 0.1 ms step.

- Backlog line 3964: under 0.1 ms. The F3 line shows whole milliseconds.
- Backlog line 4457: herd AI under 1 ms on average. The F3 line shows whole milliseconds.
- Backlog line 4457: herd AI under 5 ms in any tick. The F3 value is an average, so it cannot show the peak of one tick.
- Backlog line 6801: the machine increment of 2 ms, which is too close to the 1 ms step of the F3 line.
- Backlog line 6012: the lab machines meet the machine gate of F1.10 (D282). That gate is the 2 ms increment of line 6801.
- Backlog lines 4456 and 5931: Load B, 9 to 15 ms. Load B has 3 players (line 5930), and BH.1 profiles it on a dedicated server (line 5927).

The package that owns one of these gates sets its method in its task plan. The same rule applies to a gate on a dedicated server.

Proposal, lead decides (D323): one method for the peak gates. Vanilla `/tick query` gives the P50, P95 and P99 tick times. Check the command on 26.2 first.

## Gates that cite this file

The line numbers are for `docs/plan/engineering-backlog.md` on 2026-10-25. Edits to the backlog can move them.

**Paddock tick, 25 ms:**

| Line | Package | Gate |
| --- | --- | --- |
| 107 | Global constraints | "Server gates for one paddock use half the tick budget: under 25 ms." |
| 147 | Risk 6 (F2.9) | "20 animals in one paddock keep the server tick under 25 ms on the reference setup." |
| 2785 | M2 exit gate | "20 animals in one paddock keep the server tick under 25 ms." |
| 3200 | F2.3 | "20 animals in one paddock keep the server tick under 25 ms on the reference setup" |
| 3787 | F2.9 | "This package's own gate is one paddock under 25 ms." |
| 4080 | F2.9 | "20 animals in one paddock keep the server tick under 25 ms on the reference setup." |

**Gallimimus on screen, 30 fps on the minimum PC and 60 fps on the recommended PC:**

| Line | Package | Gate |
| --- | --- | --- |
| 152 | Risk 8 (F2.4) | "20 Gallimimus on screen keep at least 30 fps on the minimum PC (Fast) and 60 fps on the recommended PC (Fancy)." |
| 2785 | M2 exit gate | "20 Gallimimus on screen keep at least 30 fps on the minimum PC (Fast) and 60 fps on the recommended PC (Fancy)" |
| 3452 | F2.4 | "20 Gallimimus on screen keep at least 30 fps on the minimum PC (Fast) and 60 fps on the recommended PC (Fancy)." |
| 3459 | F2.4 | "20 Gallimimus on screen keep at least 30 fps on the minimum PC (Fast) and 60 fps on the recommended PC (Fancy)." |
| 3579 | F2.4 | "20 baked Gallimimus in view keep at least 30 fps on the minimum PC (Fast) and 60 fps on the recommended PC (Fancy)." |

**Other fps and tick-time gates:**

| Line | Package | Gate |
| --- | --- | --- |
| 3577 | F2.4 | "A Dilophosaurus herd of 10 keeps client FPS above a baseline recorded in the PR." |
| 3761 | F2.7 | "within 10 % of the F2.4 baseline frame time" |
| 3964 | F2.10 | Shared block scan: "under 1,000 reads, under 0.1 ms, no aligned spike" |
| 4454 to 4457 | F2.2 | Load A "2 to 3 ms". Load B "9 to 15 ms plus repath spikes". Herd AI "under 1 ms on average, under 5 ms in any tick". |
| 5916 | BH.1 | "A park of 100 dinosaurs keeps 20 ticks per second" |
| 5931 | BH.1 | Load B "Target: 9 to 15 ms plus repath spikes." |
| 6012 | BH.1 | "The four lab machines at work meet the machine gate of F1.10" |
| 6801 | D282 | The lab machines grow the server tick by "less than 2 ms", and the client keeps "at least 90 % of its frame rate" |
| 1382 | F1.4 (D311) | "The fps with the Sequencer screen open stays at 95 % or more of the fps with a chest screen open." Playtests tune this start value. Measure the same view twice: once with the machine screen open, once with a chest screen open. This line number is from 2026-10-30. |

## Baseline on a computer with no graphics card (F2.4, 2026-12-24)

The lead asked for these numbers as a baseline for low-end computers. They pass or fail no gate.

**The computer:** 4 cores of an Intel Xeon server processor, 15 GB of memory, no graphics card. Linux, Fabric. The processor draws every pixel itself (software drawing). The settings are those of "Fixed client settings", but the crowds ran in a window of 1280 × 720. Nothing else ran on the computer.

**The test:** `CrowdCostClientGameTest`, 300 frames for each line, once in the version before F2.4 (`270ae678`, one pass for each colour layer) and twice in F2.4 (`b6eaf7aa`, one finished skin for each animal). Frame times are medians. fps is the pictures in a second of the game itself; the Javadoc of `FramePerformance` has the formula. "Dinosaurs" is the work of the game's own drawing thread for the animals, without the drawing of the pixels.

| View | Frame before | Frame with F2.4 | fps before | fps with F2.4 | Dinosaurs before | Dinosaurs with F2.4 |
| --- | --- | --- | --- | --- | --- | --- |
| Fast, no animal | 36.8 ms | 33.7 and 34.2 ms | 27.1 | 29.7 and 29.5 | | |
| Fast, 20 Gallimimus and 10 Dilophosaurus | 283.7 ms | 56.0 and 54.9 ms | 3.5 | 17.7 and 18.0 | 24.2 ms | 1.8 and 1.9 ms |
| Fancy, no animal | 69.5 ms | 70.2 and 70.2 ms | 14.2 | 14.1 and 14.1 | | |
| Fancy, 20 Gallimimus and 10 Dilophosaurus | 326.5 ms | 89.4 and 92.0 ms | 3.0 | 10.9 and 10.7 | 25.2 ms | 1.8 and 1.9 ms |
| 1280 × 720, no animal | 31.8 ms | 32.1 and 33.1 ms | 31.4 | 30.9 and 29.9 | | |
| 1280 × 720, 100 Gallimimus | 457.1 ms | 58.4 and 58.6 ms | 2.1 | 17.0 and 16.9 | 65.9 ms | 4.5 and 4.8 ms |
| 1280 × 720, 140 Gallimimus with edited colours | 588.1 ms | 83.3 and 80.1 ms | 1.7 | 11.8 and 12.3 | 92.2 ms | 6.3 and 6.7 ms |

**The cost of new skins** (`BakeCacheClientGameTest` at `cfff7905`, one run, 1280 × 720, render distance 5 chunks):

| Stage | Frame | Skin work in a frame | Skins kept | Memory of their textures |
| --- | --- | --- | --- | --- |
| No animal | 19.4 ms | none | 7 | 28 MB |
| 100 Gallimimus appear | 62.3 ms, longest 99.1 ms | 10.3 ms, longest 20.2 ms | 37 | 148 MB |
| The same 100, their skins made in 2.3 s | 49.5 ms | none | 37 | 148 MB |
| 24 Triceratops in front of them | 66.7 ms | none | 58 | 232 MB |
| 140 Gallimimus with edited colours appear | 69.9 ms, longest 100.9 ms | 9.8 ms, longest 13.3 ms | 154 | 616 MB |
| The same 140, their skins made in 9.7 s | 73.1 ms | none | 154 | 616 MB |
| A colour dragged in the Sequencer, 40 Gallimimus behind it | 57.8 ms, longest 82.4 ms | 12.8 ms, longest 26.2 ms | 26 shown, 155 kept | 620 MB |

A frame makes at most one skin. A skin is 1024 × 1024 pixels at most and takes 4 MB. With the start values the game keeps up to 32 skins of natural colours and up to 128 with edited ones, so a very large crowd of edited animals can fill about 600 MB. The minimum PC has 2 GB of graphics memory. A player lowers the two limits with `render.bake_cache_size` and `render.bake_edited_ceiling`.

**What the numbers show**

- The work for the animals fell to between a thirteenth and a fourteenth. It is work of the processor, so a slow PC gains from it as well.
- 30 dinosaurs take 1.8 ms of a frame. A frame at 30 fps has 33.3 ms.
- To see whether a later change makes the game slower, run the same test on the same kind of computer and compare with this table.

**What they do not show**

- No fps of a player's PC. A graphics card draws the pixels much faster than this processor; here even the empty view stays just below 30 fps on Fast at 1920 × 1080. So the 30 and 60 fps gates stay open.
- The two versions do not draw the same picture: before, each of the 100 animals had its own colours; now 32 have, and the others share the skin of their species. The male Dilophosaurus has new art with three layers fewer.
- The line "mipmaps" in the log is the option only: the block textures did not follow it.

**The check on a low-end PC** (open)

1. Use a PC near the minimum tier, not a developer's PC. Close other programs.
2. Install Java 25 and run in the repository folder: `gradlew.bat :fabric:runClientGameTest --no-daemon -PclientGameTests=CrowdCostClientGameTest`. On a PC that somebody works at, start it through `tools/client-gametest/run_on_hidden_desktop.py`, so that the game does not take the mouse.
3. Read the lines that start with "Performance:". The gate asks for at least 30 fps in the Fast line, and on the recommended PC at least 60 fps in the Fancy line. The test has 10 Dilophosaurus more than the gate asks.
4. Add the numbers here as a row of their own, with the PC's processor, memory and graphics card.

## Frame rate on a PC with a graphics card (F2.4, 2026-12-24)

The lead's target of 2026-12-24: more than 100 fps at 1440p on Fancy, and as much more as possible.

**The computer:** AMD Ryzen 5 5600X, 16 GB of Java heap, NVIDIA GeForce RTX 3070 Ti, Windows 11, Fabric, no optimization mod, no shader pack. V-Sync off, no frame limit. It is faster than the recommended PC above, so these numbers do not pass the gates for players' PCs.

**Flat world** (`CrowdCostClientGameTest`). The 1440p columns give both runs with the final drawing code:

| View | Before F2.4, 1080p Fancy or 720p | 1440p, Fancy, 12 chunks | 1440p, every setting at its most, 32 chunks |
| --- | --- | --- | --- |
| 20 Gallimimus and 10 Dilophosaurus | 24.7 fps (1080p) | 445 and 449 fps | 251 and 253 fps |
| 100 Gallimimus | 9.5 fps (720p) | 171 and 262 fps | 202 and 206 fps |
| 140 Gallimimus with edited colours | 6.4 fps (720p) | 142 and 153 fps | 136 and 144 fps |

**Regular world** (`CrowdRegularWorldClientGameTest`): seed "nublar", hills, trees, water, caves and mobs. The herds stand and walk in a clearing at the start of the world, and the camera sees the land up to the horizon. 2560 x 1440:

| View | Fancy, 16 chunks | Every setting at its most, 32 chunks |
| --- | --- | --- |
| No dinosaurs, view of the herds | 318 to 559 fps | 123 to 152 fps |
| 20 Gallimimus and 10 Dilophosaurus, standing | 213 to 348 fps | 86 to 121 fps |
| 100 Gallimimus, standing | 201 to 225 fps | 82 to 101 fps |
| 100 Gallimimus, walking | 168 and 182 fps | 68 fps |
| 140 Gallimimus with edited colours, standing | 128 to 146 fps | 57 and 70 fps |
| 140 Gallimimus with edited colours, walking | 111 and 123 fps | 55 fps |

The numbers are the lowest and the highest of four runs, or of the runs that reached the view. Most of the lowest ones are from the last run, in which a flight recording ran in the first half.

**The server while they walk.** A tick may take 50 ms. Before the new water and feeder search (`NearestBlock`, `SensorSpread`), each animal read 68,921 blocks for water and the same blocks again for a feeder, and animals that woke together searched in the same tick. Regular world, 1440p:

| Walking | Tick at 95 %, before | Tick now: median / 95 % / longest | Over 50 ms, of 600 ticks | Ticks in a second | Fps now |
| --- | --- | --- | --- | --- | --- |
| 100 Gallimimus, Fancy (12 chunks of simulation) | 450 ms | 11 / 16 / 35 ms | 0 | 20 | 142 |
| 140 Gallimimus, Fancy | 638 ms | 17 / 22 / 149 ms | 2 | 20 | 71 |
| 100 Gallimimus, every setting at its most (32 chunks) | 431 ms | 45 / 55 / 566 ms | 100 | 20 | 53 |
| 140 Gallimimus, every setting at its most | 589 ms | 37 / 49 / 70 ms | 20 | 20 | 54 |

With every setting at its most, the regular world with no dinosaur takes 39 ms at the median and 49 ms at 95 %. Flat world (`CrowdFlatWorldClientGameTest`), 1440p:

| Walking | Tick now: median / 95 % / longest | Over 50 ms, of 600 ticks | Ticks in a second | Fps now |
| --- | --- | --- | --- | --- |
| 100 Gallimimus, Fancy | 7 / 10 / 20 ms | 0 | 20 | 161 |
| 140 Gallimimus, Fancy | 9 / 13 / 27 ms | 0 | 20 | 93 |
| 100 Gallimimus, every setting at its most | 18 / 27 / 91 ms | 3 | 20 | 101 |
| 140 Gallimimus, every setting at its most | 14 / 26 / 34 ms | 0 | 20 | 96 |

- "Before" covers the last 100 ticks of a walk, "now" all 600.
- The fps are of one run. A flight recording ran in the regular world, and other work ran on the PC in a part of the flat run. The run before the new search had 111 to 123 fps for 140 walking animals on Fancy, with 75 % of them on their way at most.
- An action of a player waits 72 ms or less in 95 % of the ticks on Fancy, and 112 ms with every setting at its most. This is worked out from the tick lengths (`ServerPace`).
- The two block searches take 0.4 % of the time of the server now, before 64 %. The rest of the brain takes 14 %, collisions 19 %, all chunk ticks 28 %.
- The tick in which a whole herd wakes takes 20 to 123 ms. The recording shows path searches there: all animals ask for a path at once. The path budget of F2.13 spreads them.
- The tick of 566 ms is an autosave of the world, with slow writes to the disk. The tick of 149 ms has a pause of the Java memory clean-up in it and a PC at 82 to 99 % load; the rest of it is not explained.
- The dearest search possible, which reads all 68,921 blocks, takes 0.8 ms.
- 140 animals in one view are a stress test. In a park they stand in several paddocks, and most are out of view.

"Every setting at its most" is the Fabulous preset with each slider of the video settings at its end: 32 chunks of render and of simulation distance, entity distance 500 %, clouds to 128 chunks, biome blend 15 x 15, anisotropic filter.

**What the numbers show**

- Most of the gain is the one skin for each look: before, each colour layer was a pass of its own.
- The rest came from the drawing itself. GeckoLib turned each cube in each frame and made an object for each vertex. `CubeMesh` keeps the cubes as numbers and `EntityVertices` writes them as one block: the work for 140 animals fell from 8.0 ms to 2.7 ms in a frame.
- With every setting at its most, the land of the regular world alone takes 6 to 8 ms of a frame. Each animal with colours of its own needs a draw of its own, so 140 of them cost most there.
- One run differs from the next by up to a half. Compare medians of several runs before you say that a change made the game slower.

## Herds on a journey (F2.2, 2026-12-24)

One herd walks past the camera on a journey, with all others of the world as they are: `HerdTravelCostClientGameTest`, on the PC of the section above, 2560 x 1440, one run on a hidden desktop. Frame and tick times are median / 95 % / longest, in ms. 12 is the largest natural herd, and 36 walk in three bands. A stage begins when at least 80 % of the herd walk; "walking" is at its start and at its end.

| World and settings | Herd | Walking | Fps | Frame | Server tick | Over 50 ms |
| --- | --- | --- | --- | --- | --- | --- |
| Flat, Fancy, 16 chunks | none | - | 1,032 | 0.9 / 1.1 / 18.3 | 1.0 / 1.3 / 2.1 | 0 |
|  | 12 | 10, 12 | 916 | 1.0 / 1.5 / 17.8 | 2.3 / 3.4 / 6.0 | 0 |
|  | 36 | 30, 35 | 620 | 1.6 / 2.1 / 5.5 | 3.7 / 4.8 / 6.9 | 0 |
| Flat, every setting at its most, 32 chunks | none | - | 236 | 4.2 / 5.3 / 26.4 | 5.4 / 6.6 / 8.4 | 0 |
|  | 12 | 11, 12 | 233 | 4.3 / 5.2 / 10.0 | 6.5 / 7.4 / 11.7 | 0 |
|  | 36 | 33, 36 | 241 | 4.1 / 5.2 / 9.5 | 8.3 / 9.8 / 12.3 | 0 |
| Regular, Fancy, 16 chunks | none | - | 274 | 3.6 / 4.6 / 17.4 | 4.7 / 5.3 / 18.2 | 0 |
|  | 12 | 11, 12 | 278 | 3.6 / 4.6 / 9.0 | 5.4 / 6.5 / 10.0 | 0 |
|  | 36 | 33, 34 | 271 | 3.6 / 5.2 / 9.6 | 7.7 / 9.9 / 13.8 | 0 |
| Regular, every setting at its most, 32 chunks | none | - | 132 | 7.4 / 11.0 / 28.9 | 22.9 / 29.1 / 42.0 | 0 |
|  | 12 | 10, 12 | 144 | 6.0 / 10.7 / 14.5 | 26.4 / 32.7 / 79.3 | 1 |
|  | 36 | 29, 36 | 131 | 7.3 / 11.0 / 16.1 | 25.9 / 31.7 / 36.6 | 0 |

- The target of 100 fps is met in each view, and the server keeps 20 ticks in a second. The latency of the player was 0 ms.
- In the regular world 36 walking animals cost about 1 % of the fps on Fancy, and no more than the difference between two views with every setting at its most.
- The fps are worked out from the frame times, as in the sections above. Nothing was shown on a monitor, so a window that is seen can be slower.
- The one tick over 50 ms falls on an autosave of the world, by the time of `level.dat_old`. An earlier run of the same day had a tick of 433 ms in the same view, also with an autosave in it.
- With every setting at its most, 5 % of the frames of the regular world take 11 ms or more, also with no animal in view.

## Vehicles on a PC with a graphics card (F4.3, 2026-12-24)

Eight vehicles, four trucks and four Jeeps, each with a driver, seen from behind the player's Jeep. Same PC as above, 2560 x 1440, regular world, every setting at its most. The floor is 100 fps. `VehiclePerformanceClientGameTest` runs all views; start it with `-PclientGameTests=VehiclePerformanceClientGameTest -PclientGameTestRegular=true`.

| View | Before | After | Slowest 1 % of frames, after | Server tick, longest, after |
| --- | --- | --- | --- | --- |
| Empty road | 124 fps | 163 fps | 9.8 ms | 29 ms |
| 8 vehicles stand | 89 fps | 154 fps | 10.5 ms | 32 ms |
| 8 vehicles drive by day | 93 fps | 132 fps | 14.1 ms | 35 ms |
| 8 vehicles drive at night, all lights on | 63 fps | 128 fps | 14.2 ms | 31 ms |
| The same by day past 30 walking dinosaurs | 84 fps | 118 fps | 14.3 ms | 136 ms |
| The same at night past 30 walking dinosaurs | 59 fps | 101 fps | 17.8 ms | 158 ms |

One run each. The runs are not equal: in the first one other work ran on the PC from the night views on, and the cars drove faster and apart from each other. The empty road shows how much of the gain is the PC and not the change: about 2 ms of a frame.

- Each pass over a vehicle (body, up to four dyes, up to three lamps) went through GeckoLib's own drawing, and each dye and lamp pass drew the whole model again. Now all of them go through `CubeMesh`, as the dinosaurs do, and a dye or lamp pass draws only the faces that its texture paints: 7 of about 1,290 for the headlights of a Jeep.
- One kind of light at a time was off in four more night drives, at 105 to 134 fps. No light stands out: the differences are as large as those between two equal runs.
- The long server ticks come from the searches of the walking dinosaurs (F2.13, above). With vehicles alone no tick of these views took more than 37 ms.

## 100 Gallimimus and 100 Brachiosaurus in one view (2026-12-25)

One herd of 100 animals in the regular world, on the PC of the sections above (RTX 3070 Ti, Ryzen 5 5600X), Fabric, every setting at its most, on a hidden desktop. `CrowdProfileClientGameTest` runs all views. Both runs use the same test code; only the drawing code differs. "Fps" is the mean of about 1,500 frames, and of about 3,000 while the herd walks. Frame times are median / 95 % / 99 %, in ms.

| View, 2560 x 1440 | Before | After | Frame, before | Frame, after |
| --- | --- | --- | --- | --- |
| No dinosaurs, start of the run | 140 fps | 141 fps | 7.4 / 9.2 / 10.7 | 7.4 / 9.1 / 10.2 |
| 100 Gallimimus stand | 107 fps | 112 fps | 8.8 / 12.5 / 13.7 | 8.3 / 11.9 / 14.2 |
| 100 Gallimimus walk | 91 fps | 107 fps | 10.3 / 14.6 / 16.3 | 8.8 / 12.7 / 14.3 |
| 100 Brachiosaurus stand | 99 fps | 114 fps | 9.6 / 13.2 / 14.7 | 8.1 / 11.9 / 13.5 |
| 100 Brachiosaurus walk | 93 fps | 109 fps | 10.1 / 13.8 / 15.4 | 8.6 / 12.3 / 13.8 |

- The mean is over the floor of 100 fps in all four views now. Not each frame is: the slowest 5 % take 12 to 13 ms, which is 79 to 84 fps. With no animal in view, the slowest 5 % take 9 ms.
- This is one complete run of each version. A second run of the new code stopped early, because the limit of the user's mouse cursor changed on the PC. Before that it had 115 fps for the Gallimimus that stand and 109 fps for those that walk. The old code has no second run.
- Runs differ by about 5 %, so do not read the 5 fps of the standing Gallimimus alone as a proof. An earlier test drew the old and the new way by turns in one run, with a prototype of the change: 103 to 115 fps standing and 95 to 115 fps walking for the Gallimimus, 90 to 105 and 94 to 115 fps for the Brachiosaurus.
- The server keeps 20 ticks in a second. The median tick takes 24 to 32 ms. One tick of the last walk took 362 ms; its cause was not looked into.

**The cause.** The processor sets the limit, not the graphics card: at 1280 x 720 the old code was no faster (105 and 98 fps, standing). One thread draws the frame. With no dinosaur in view it needs about 7.4 ms, and 100 animals added 1.8 to 3.1 ms to it for their poses and vertices. Now they add 0.9 to 1.4 ms.

**The change**

- Other threads work out the pose and the vertices of each animal (`PosedBody`). The drawing thread copies the finished block.
- A dinosaur leaves out the sides of its boxes that face away from the player, where the skin of that box has no see-through pixel (`CubeMesh`, `SkinHoles`).
- Quality, detail, animation and view distance are the same. `HiddenSidesClientGameTest` compares pictures with and without the hidden sides: 22 of 24 views are the same in each pixel, and the other two differ in 2 and 5 of 3.7 million pixels.

**Limits**

- Not checked: NeoForge in the game, a shader pack, and a processor with four cores, which has fewer threads for the poses.
- The work that is left is mostly that of the game: the land, the mobs and the chunks take about 7.4 of the 8 to 9 ms.
- Code that poses a dinosaur runs on other threads now. It may read only the data tickets of the render state, never the entity or the level. GeckoLib's bone position listeners do not run for a `PosedBody`. This matters for F2.9, F2.11 and F2.14.
