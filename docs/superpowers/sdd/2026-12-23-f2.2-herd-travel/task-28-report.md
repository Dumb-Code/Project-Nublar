# Report of Task 28: herd counters and scale scenes

State: written, not compiled and not run (builders run no Gradle). In play nothing changes.

## What changed
- `S/HerdCounters.java` (new): the hook. `listen`, the three calls `steered`, `bodyTests`, `herdTick`, the interface `Sink`. One more public method: `trailCapacity(DinoGroup)`, because `G` cannot read the package-private trail.
- `S/HerdTimings.java`: `record` adds the pieces of a tick and gives the sum to `HerdCounters.herdTick` at the first call of a later tick. `TickTimer` and its test did not change.
- `S/HerdBodies.java`: one `HerdCounters.bodyTests` call per run of each of the six passes. The two passes that stop early (`blockerAt`, `anyWithin`) have a call at each exit and count the bodies up to the hit. `crowdedBy` counts each other member, because its rank test compares it.
- `G/HerdCounterLog.java` (new): the collector, per phase JOURNEY, CORRIDOR, GRAZING.
- `G/HerdScaleGameTests.java` (new): the scenes of 12 and 20 (measure only), and 50, 100, the crowded start, the five herds (pass lines on, not registered).
- `tools/gametest-templates/make_templates.py`: `strip()` below `low_gaps()`, its call last. `herd_strip.nbt` (new, 50 kB) comes from this one function. `main()` was not run (gzip writes the time, so every arena would change).

## Lines for other owners
- **Task 3** (`HerdSteering.java`): the one hook line is already in, at the end of `moveToward`: `HerdCounters.steered(this.dinosaur, (int) (now - this.lastEvaluationTick));`. Tasks 4 and 5 need no count line: all six passes lie in `HerdBodies`.
- **Task 7**, `GameTestInit`: `aherdoftwelvewalksthestrip` -> `HerdScaleGameTests::aHerdOfTwelveWalksTheStrip`; `aherdoftwentywalksthestrip` -> `HerdScaleGameTests::aHerdOfTwentyWalksTheStrip`.
- **Task 7**, `ModGameTestProvider`: for each of the two ids `new TestEntry(id, HerdScaleGameTests.STRIP, HerdScaleGameTests.STRIP_MAX_TICKS, environment(id), true, true, HerdScaleGameTests.SMALL_PADDING)`. The environment of each key is an `AllOf` of three: the species records environment, `new ServerConfigTestEnvironment("ai.path_budget_per_tick", "4")`, `new GrowthClockTestEnvironment()`. The scene fails at once without the first one.
- **Task 19**: when the trail gets a capacity of its own, `HerdCounters.trailCapacity` must return `herd.trail().capacity()`. Today it returns `LeaderTrail.CAPACITY`.
- **Task 29**: 50 and 100 and the crowded start: template `STRIP`, `STRIP_MAX_TICKS`, `LARGE_PADDING`. Five herds: template `HerdGameTests.ARENA`, `LANES_MAX_TICKS`, `LANES_PADDING`. All open sky, same three-part environment. The crowded start also needs `max_entity_cramming` 0 in its environment (vanilla hurts animals in such a crowd; the scene asserts it). For 12 and 20: change `PassLines.OFF` to `ON`; then the enum can go.
- **Controller**: `updateProtectedFiles` for the new files (GameTests, `herd_strip.nbt`). No unit test was added or removed: my file list names none.

## How to read the run
`grep "\[herd scale\]"` in the log gives the tables: one row per phase, one row of results per herd, one line of `MoveMetrics`. All ticks count from the start of the journey. The herd time belongs to the phase of its own tick; the last tick has none.
A scene of 12 or 20 passes with any numbers of a real run. It fails only when no herd forms, the journey does not start, no member reaches the corridor, the herd travels again in its graze phase, a counter gives no number in the whole run (so a lost hook shows), or the mod loaded a chunk. All but the first two are asked after the tables are written.

## Limits of the numbers
- "Steering evaluations" are the `steered` calls with the age 0, as the plan says. An evaluation that ends in a stop or a stand makes no call, so it is not counted. The real number of evaluations can be higher, at most 10 per herd and tick.
- `REFUSED` does not exist before Task 14: the longest wait is 0 in the baseline.
- "Slots restored" is the first tick since which all followers stand within 1.0 block without a break until the end of TRAVEL.

## Choices that the plan does not name
- **The need bars are filled every 100 ticks.** A walk drains 1.5 stamina per second; a Gallimimus gets tired after about 1,600 ticks and the journey takes about 5,300. The leader would lie down on the way, the journey would pause and the herd would leave its column.
- **The leader is the front animal in the middle** (aggression gene 50, the others 0), so runs can be compared.
- **The ground of the five herds is built by the scene**, in the padding round `herd_arena`, and its chunks are forced; the runner releases them. My file list names one arena only.
- **The strip has no edge walls of its own**: the framework puts barriers round each template, so all 16 rows are free. The padding of 32 (64, 128) keeps blocks of neighbour tests out of the herd area. Vanilla clears the padded box before the test: about 3 million blocks at 32.

## Values that are a guess
`FORM_TICKS` 2,000; `SIDE_BY_SIDE_BLOCKS` 1.0 (closer than this along the corridor = two abreast; animals on a fallback path are left out); `STOOD_BLOCKS` 1.0; `AT_GOAL_BLOCKS` 6; `START_STEP` 2.4; `LEADER_AGGRESSION` 50. Journey limits: 9,200 on the strip and 2,500 in a lane, from 0.088 blocks per tick x 1.3 (sums in the Javadoc).

## Cost
In play: one field test per call; the calls grow with the members that steer, so linear in n; no allocation. While a scene listens: a few additions per call. Per tick of a scene, outside the herd timer: linear reads of n animals, the slot look-up (index in the travel order, about n² / 2: 72, 200, 1,250, 5,000 steps at 12, 20, 50, 100) and the pair test of `MoveMetrics` (66, 190, 1,225, 4,950 pairs).

## Open
- Nothing is compiled. `HerdScaleGameTests` and `HerdCounterLog` use names of Tasks 4, 6 and 7 (`blocksFromSlot`, `SearchCount`, `HerdScenes`, `MoveMetrics`, `ChunkLoadWatch`), read in their files on 2026-12-23.
- No plan or backlog change is needed.

## Fix round 1
Each finding was checked in the code first. Only `G/HerdScaleGameTests.java` changed. Not compiled.
1. **Second journey in GRAZING: right, fixed, but the pin sits earlier than asked.** The review says that the brain ticks before `HerdLeading.tick`. It is the other way round: SmartBrainLib's `MobMixin` wraps `customServerAiStep`, calls it and then ticks the brain (read in its jar; the comments in `Dinosaur` say the same). So in the tick in which `HerdLeading` ends the journey, the leader's brain can start the next one before the scene runs. The scene would never see GRAZE, and a pin in the tick that sets `journeyEnd` would come too late. `startJourney` of the scene therefore pins the herd right after `beginRoam`.
   - What the pin changes: its flag has four readers. `DinoGroup.startJourney` and `LeaderJourney` start no journey; `HerdLeading.graze` starts no drag and no need trip; the debug text. The journey that runs does not read it. Graze moves, spots, recentring and the herd area stay the same. A drag or a need trip has no cause in these scenes (nobody drags the leader, the bars are full).
   - The scene counts the ticks in TRAVEL after the end of the journey and fails when there is one.
2. **Column of ghosts: right, fixed.** "Column formed" now asks for `columnSize` members in one lane, without the members that may walk through their mates (on a fallback path, or up to 20 ticks after it). The table column reads "Most inside the corridor: all, in one lane, on fallback paths".
3. **Empty run and double tables: right, fixed.** A scene on the strip fails when no member reached the corridor. After a pass or a fail the scene does nothing more, so the tables come once.
4. **For Task 29: the chunk-load watch misses the northern lane of the five herds.** The watch covers 64 blocks round the arena, so z -64 to 88. The first lane lies at z -106 to -91; the other four are covered. The lines that it needs:
   - `ChunkLoadWatch` (Task 7's file, not in the file list of Task 29): the constructor takes `int reachBlocks` and sets `this.area = helper.getBounds().inflate(reachBlocks);`. `arm(GameTestHelper helper)` returns `arm(helper, REACH_BLOCKS)`. A new `static ChunkLoadWatch arm(GameTestHelper helper, int reachBlocks)` holds today's body of `arm`.
   - `HerdScaleGameTests.Scene.run`: `int reach = this.herds.size() == 1 ? ChunkLoadWatch.REACH_BLOCKS : LANES_PADDING + ChunkLoadWatch.REACH_BLOCKS;` and `this.chunkLoads = ChunkLoadWatch.arm(this.helper, reach);`.
