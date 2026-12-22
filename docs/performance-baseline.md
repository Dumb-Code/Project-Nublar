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
- Backlog lines 4456 and 5931: Load B, 9 to 15 ms. Load B has 3 players (line 5930), and BH.10 profiles it on a dedicated server (line 5927).

The package that owns one of these gates sets its method in its task plan. The same rule applies to a gate on a dedicated server.

Proposal, lead decides (D323): one method for the peak gates. Vanilla `/tick query` gives the P50, P95 and P99 tick times. Check the command on 26.2 first.

## Gates that cite this file

The line numbers are for `docs/plan/engineering-backlog.md` on 2026-10-25. Edits to the backlog can move them.

**Paddock tick, 25 ms:**

| Line | Package | Gate |
| --- | --- | --- |
| 107 | Global constraints | "Server gates for one paddock use half the tick budget: under 25 ms." |
| 147 | Risk 6 (F2.20) | "20 animals in one paddock keep the server tick under 25 ms on the reference setup." |
| 2785 | M2 exit gate | "20 animals in one paddock keep the server tick under 25 ms." |
| 3200 | F2.11 | "20 animals in one paddock keep the server tick under 25 ms on the reference setup" |
| 3787 | F2.20 | "This package's own gate is one paddock under 25 ms." |
| 4080 | F2.20 | "20 animals in one paddock keep the server tick under 25 ms on the reference setup." |

**Gallimimus on screen, 30 fps on the minimum PC and 60 fps on the recommended PC:**

| Line | Package | Gate |
| --- | --- | --- |
| 152 | Risk 8 (F2.12) | "20 Gallimimus on screen keep at least 30 fps on the minimum PC (Fast) and 60 fps on the recommended PC (Fancy)." |
| 2785 | M2 exit gate | "20 Gallimimus on screen keep at least 30 fps on the minimum PC (Fast) and 60 fps on the recommended PC (Fancy)" |
| 3452 | F2.12 | "20 Gallimimus on screen keep at least 30 fps on the minimum PC (Fast) and 60 fps on the recommended PC (Fancy)." |
| 3459 | F2.12 | "20 Gallimimus on screen keep at least 30 fps on the minimum PC (Fast) and 60 fps on the recommended PC (Fancy)." |
| 3579 | F2.12 | "20 baked Gallimimus in view keep at least 30 fps on the minimum PC (Fast) and 60 fps on the recommended PC (Fancy)." |

**Other fps and tick-time gates:**

| Line | Package | Gate |
| --- | --- | --- |
| 3577 | F2.12 | "A Dilophosaurus herd of 10 keeps client FPS above a baseline recorded in the PR." |
| 3761 | F2.15 | "within 10 % of the F2.12 baseline frame time" |
| 3964 | F2.21 | Shared block scan: "under 1,000 reads, under 0.1 ms, no aligned spike" |
| 4454 to 4457 | F2.10 | Load A "2 to 3 ms". Load B "9 to 15 ms plus repath spikes". Herd AI "under 1 ms on average, under 5 ms in any tick". |
| 5916 | BH.10 | "A park of 100 dinosaurs keeps 20 ticks per second" |
| 5931 | BH.10 | Load B "Target: 9 to 15 ms plus repath spikes." |
| 6012 | BH.10 | "The four lab machines at work meet the machine gate of F1.10" |
| 6801 | D282 | The lab machines grow the server tick by "less than 2 ms", and the client keeps "at least 90 % of its frame rate" |
| 1382 | F1.4 (D311) | "The fps with the Sequencer screen open stays at 95 % or more of the fps with a chest screen open." Playtests tune this start value. Measure the same view twice: once with the machine screen open, once with a chest screen open. This line number is from 2026-10-30. |
