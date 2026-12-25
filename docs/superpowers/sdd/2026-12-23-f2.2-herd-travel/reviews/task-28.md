# Review of Task 28 (herd counters, collector, scale scenes), round 1

Reviewed: the uncommitted diff of `HerdTimings.java`, `HerdBodies.java`, `make_templates.py`, and the new files `HerdCounters.java`, `HerdCounterLog.java`, `HerdScaleGameTests.java`, `herd_strip.nbt`. Short names: `S` = entity/dinosaur/ai/behavior/social, `G` = gametest.

## Findings

### 1. MUST FIX: the GRAZING phase measures a second journey, not grazing
`G/HerdScaleGameTests.java` 565 to 571 (`measure` sets `journeyEnd` and stops looking at the herd state), 417 to 428 (`phase`), 375 to 378 (`grazed`). No scene pins the herd or checks its state after the journey.

Task: the herd "makes one roaming journey to the target and then grazes for 600 ticks"; phase "GRAZING from the end of the journey".

How it fails:
- While the herd forms, its leader sets `nextJourneyTick` to now + 2,400 to 6,000 (`LeaderJourney.schedule`, `JourneyPolicy.nextJourney`).
- `beginRoam`, `startJourney` and `endJourney` do not touch that tick. It stays from before the scene's own journey.
- The journey on the strip takes at least about 5,440 ticks (465 blocks / 0.088 + call + settling). So the tick is past in at least 83 % of the runs when the journey ends, and it is past in every run before the 600 graze ticks are over.
- The leader is then in GRAZE with full stamina (the scene fills the bars), in the morning, so `LeaderJourney.start` begins a new roaming journey. A first leg to the west is usable on the strip: about 98 % per try (10 headings, 5 leg points each), and a failed try comes again after 200 ticks.
- `measure` returns early once `journeyEnd` is set, so nothing sees that the herd is in TRAVEL again.

Result: the row GRAZING of the baseline of 12 and 20 (evaluations, body tests, herd time, searches) holds travel numbers from a random tick on. The `MoveMetrics` line (path / straight line, heading changes, stuck episodes) runs on over the second journey too. The five herds have the same fault in part of the runs.

Fix: in the tick in which `journeyEnd` is set, call `this.herd.pinGraze(true)`. It is public for this use, `HerdGameTests` does it, and the brain ticks before `HerdLeading.tick`, so no new journey can start in between. Also fail, or print, when the state is not GRAZE in a graze tick.

### 2. MUST FIX: "column formed" counts members that walk through each other on fallback paths
`G/HerdScaleGameTests.java` 593 to 607.

Task: "Column formed: each member inside the corridor walks in one lane".

A member with `ghostExempt()` (on a fallback path, and 20 ticks after it) is left out of `inLane`, but it still counts in `inside`, and `columnFormed` asks `inside >= columnSize && oneLane`. If all 20 members go through the corridor on fallback paths, stacked, then `inLane` is empty, `isOneLane` is true, "ticks side by side" is 0 and "column formed" has a tick. With the pass lines on, 40 ghosts and 5 steering members pass the line of the 100. The old code gives such paths to stuck members in a corridor, so the baseline can show a column that never was. The table has no number that shows it. The report names the exclusion only under "Values that are a guess".

Fix: ask `counted >= this.columnSize` in line 605 (the members that are judged, not all that are inside). Write the most members inside on a fallback path, or the ticks with one, as one more column, so that "ticks side by side: 0" can be read.

### 3. NOTE: a scene of 12 or 20 is green when no member reached the corridor
`silentReadPoints` (`G/HerdCounterLog.java` 211 to 234) looks at the whole run. If the journey ends at once (no path, two walk ends in one place), the graze ticks alone feed all four counters. The scene passes with a JOURNEY row of a few ticks and an empty CORRIDOR row. The task allows a member that did not cross, so this is no unmet line. But such a run is no baseline: the controller must read "Most inside the corridor" and "Crossed" before it files the table, or the scene fails when the phase CORRIDOR has 0 ticks.

### 4. NOTE: a scene that fails in `finish` writes its tables twice
A GameTest whose step failed runs its each-tick steps once more in the next tick (`GameTestInfo.tick`: `finish()`, then `tickInternal()`). `Scene.tick` then files one more tick with zeros and writes both tables again. Only the first table is right. It happens only after a chunk load, a silent counter or a failed pass line.

### 5. NOTE for Task 29: the chunk-load watch does not cover the northern lane of the five herds
`ChunkLoadWatch` covers the 24 x 24 arena and 64 blocks round it. The first lane lies at z -106 to -91 (`LANE_NORTH_ROWS`), outside it. A chunk that the mod loads there is not found. The scene is not registered in group 1.

## Checked, no finding

- **Compile.** All of `common/src/main/java` with `nublar-gui` compiled by plain `javac` 25 in scratch: no error and no lint warning in a file of this task. The 84 errors left are in 12 other files; they come from old library versions on my classpath.
- **Hook.** Three static calls, one field test each. No herd class names `G`. `sink` is null in play. `HerdTimings` and `HerdBodies` give the same results as before; the added cost is a few integer operations per pass or record. No allocation.
- **`HerdTimings`.** Adds up per game tick and gives the sum once, at the first call of a later tick. `TickTimer` and its test are unchanged. The collector files the sum under the phase of its own tick and drops the sum from before the start.
- **Body tests.** One call per run of each of the six passes, at every exit. `comparedUpTo` is right for self inside, outside and before the hit, and for an empty snapshot. `wouldCrowd` runs through `crowder` and counts once.
- **`steered`.** One call per tick at most: an override and the follower's steering exclude each other. The age is from the last evaluation. (Ruled: no call when the member does not steer.)
- **Searches.** The GameTest tick runs after the level tick with the same game time, so each search meets its phase. Only the scene's animals count.
- **Listener.** Removed on success, on a failed step and before the time limit; the scene always ends before the time limit (11,900).
- **Strip.** `herd_strip.nbt` read block by block: 478 x 6 x 16, grass floor, stone at x 48 to 187 except z 7 and 8. It equals `strip()`. The diff of the script changes no other arena. Vanilla forces the 62 chunks of the template and waits for them. Padding 32 and 64 are above the herd radii 27.4 and 61.3, and 128 is the most that `TestData` takes.
- **Start.** Grid inside the 48 blocks of approach for 12 to 100. The front animal (aggression 50) leads after every join and merge. No roaming journey can start in the 2,000 forming ticks (the least wait is 2,400). The goal has a height, so there are no 24-block legs. The clock runs from 1,000 to 10,800 at most, outside the sleep window.
- **Slots restored** reads the last TRAVEL tick, NaN counts as "no slot". **Last crossing**, **stood**, the most inside, the trail capacity and the crowded start (with `max_entity_cramming` 0) are built as written.
- **GameTest lines.** The ids, `STRIP`, `STRIP_MAX_TICKS`, `SMALL_PADDING` and the three-part environment in Task 7's files agree with the report.
- **Package pairs.** `G` -> `S`, `E/ai`, `registry`, `util`, root; `S` -> `E`: all allowed. No test removed, no archunit store line, no edit outside the file list.

## Verdict
Two MUST FIX, both in `HerdScaleGameTests.java`. Fix finding 1 before the baseline of 12 and 20 is recorded: after it, the old code cannot be measured again.

# Re-review 1 (after fix round 1)

Read again: `HerdScaleGameTests.java`. No open finding.

- **Finding 1: closed. The fix that I asked for was wrong; the builder's is right.** I wrote that the brain ticks before `HerdLeading.tick`. It is the other way round. `MobMixin.sbl$InjectMobBrainTick` of SmartBrainLib 2.0.3 (read in its byte code) wraps the call in `Mob.serverAiStep`: it first calls `customServerAiStep`, in which `HerdLeading.tick` runs, and then ticks the brain. The comment in `Dinosaur.customServerAiStep` says the same. So the next journey can start in the tick in which the first one ends, before the scene looks. A pin at `journeyEnd` would come too late. It must be on before the journey ends (line 578).
- **The early pin does not change the measured journey.** `grazePinned` has these readers: `DinoGroup.startJourney` (already passed), `LeaderJourney` 68 and 80 (reached only in GRAZE), `HerdLeading.graze` 460 and 471 (only in GRAZE), and the text of the Debug Stick. `HerdLeading.travel`, `FollowFormation` and the steering do not read it. In GRAZE it stops journeys, drags and need trips only; the graze moves, the spots and the recentring (which runs before line 471) stay.
- **Finding 2: closed.** "Column formed" asks for `columnSize` members in one lane in one tick, with no member of a fallback path among them. The table shows all, in one lane, and on fallback paths.
- **Findings 3 and 4: closed.** A strip scene fails when no member reached the corridor during the journey. A member that did not cross still passes, as the task says. The travel ticks after the journey are counted and must be 0. Both rules run after the tables are written. `over` stops the second run of a failed scene.
- **Finding 5** is handed to Task 29 with the lines that it needs. `ChunkLoadWatch.java` is not in the file list of Task 29: the controller adds it, or the line gets lost.
- Compiled again with plain `javac` 25: no error and no warning in a file of this task. No GameTest was run.
