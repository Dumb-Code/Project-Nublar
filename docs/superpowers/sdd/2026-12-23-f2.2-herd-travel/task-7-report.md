# Task 7 report: test tools, chunk-load watch, herd scenes, feeder scan

State: DONE. Nothing was compiled or run (no Gradle, no javac for builders). Checked by reading twice, by an import check, and by a script that compares the ids of `GameTestInit` and `ModGameTestProvider` with the method names.

## What changed

- `W/ChunkLoads.java`, `W/package-info.java` (new): the hook of the loaders. One field test per chunk load while nobody listens.
- `G/ChunkLoadWatch.java` (new): `arm(helper)` records, `guard(helper)` also fails the test in the tick of the load, `assertNoLoads()`, `modLoads()`, `otherLoads()`. Area: the arena and 512 blocks round it (fix round 1), or a reach that the test gives. It ends by itself with its test.
- `G/WalkVerdict.java` (new): `of(helper, solids)`, `watch(animal)`, `check(animal)`, `ticksChecked()`; since fix round 1 also `walkedBlocks(animal)`, `allowOneLongStep(animal)`, `longSteps(animal)`.
- `G/HerdScenes.java` (new): `swapCapacity`, `hatch`, `grid`, `herdOf`, `assertOneHerd`, the arena name `FIELD`, and the environment type that puts the species records back.
- `G/MoveMetrics.java` (new): `start`, `tick`, `reachedGoal`, `line`, `log`, and one reader per number.
- `G/TestToolGameTests.java` (new): nine tests, and six more in fix round 1.
- `NearestFeederSensor`: the loaded-area test of the water sensor.
- `GameTestInit.onServerStarted`: sets `ai.path_budget_per_tick` to 1,000 on a `GameTestServer` only, through `ServerConfigTestEnvironment.setup` itself, so in memory and with no save.
- Fabric `ProjectNublarFabric` and NeoForge `NeoForgeGameEvents`: the two hooks each.
- `HerdGameTests`, `GenomeGameTests`: the herds of 20 come from a swapped record. `HerdGameTests.hatch` has an overload with a `Vec3`; `HerdGameTests.herdOf` calls `HerdScenes.herdOf` and then sets scale 1, as before.
- Removed: `herdSkirtsWater`, `SHORE`, `SHORE_GOAL`, `SHORE_TICKS`, its Javadoc lines, its entry, its two generated files, `herd_shore.nbt` and its lines in `make_templates.py`. README and provider: seven optional tests, not eight.

## Checked in the sources of the loaders

- **Server started.** Fabric: `MinecraftServerMixin.afterSetupServer` in `runServer`, before `buildServerStatus`, so after `initServer` and before the first tick. NeoForge: `ServerLifecycleHooks.handleServerStarted` at the same place. Both `GameTestServer` runs go through `runServer`.
- **Config before it.** Fabric: Forge Config API Port loads the server file at SERVER_STARTING. NeoForge: `handleServerAboutToStart`, first line of `GameTestServer.initServer`. Closing the config at the server's end saves nothing on either loader (read in the bytecode of `ConfigTracker`).
- **Chunk load.** Both loaders fire inside `ChunkStatusTasks.full`, on the server thread, inside the `managedBlock` of the caller that asked for the chunk. So the caller is still in the stack.

## Not as the plan words it, or more than it names

1. **An environment type more: `projectnublar:species_records`** (nested in `HerdScenes`, registered in `GameTestInit`). Reason: `runBeforeTestEnd` runs one tick before the time limit only, so a herd test that passes or fails earlier would leave its swapped record to the next tests. The old way (a wrapper round each step) does not fit tests that run in `onEachTick`. `swapCapacity` fails the test when its key is not in the new set `SPECIES_RECORD_ENVIRONMENTS`, so nobody can forget it.
2. **An arena more: `herd_field.nbt`** (112 x 112, flat, open), written by the new `field()` of `make_templates.py`. No arena of today holds the herd area of 50 (radius 42.5). I ran only this one function, not `main()`: gzip writes the time, so every arena would change.
3. **The two tests in two batches** are `inAnEnvironmentWithTheValueFourTheBudgetReadsFour` and `afterAnEnvironmentWithTheValueFourTheBudgetReadsOneThousandAgain`. The batches have no fixed order (vanilla groups them in a hash map by identity), so "after" cannot lean on the other batch. The second test reads 1,000, takes one such environment through its setup and teardown itself, and reads 1,000 again.
4. **One test more**, for `MoveMetrics`: `theMoveMetricsReadAScriptedWalk`.
5. **The optional herd tests.** The plan says both "the herd tests that need a herd of 20 take it from a swapped record" and "the other seven optional herd tests stay untouched". Their method bodies are untouched. The swap sits in the shared `hatchTwenty`, so the six of them with 20 animals can still form their herd when Tasks 10, 18, 22 and 29 come to them. The three required ones (`twentyGallimimus...`, `twentyFormOneHerd...`, `herdPassesCorridor`) and the genome test begin with `SpeciesRecordSwap.require(helper)`.

## GameTest lines added

- Own: nine, and six more in fix round 1.
- Task 6 (its report): `awalkcountsitssearches` 400, `thenavigationtellshowitslastsearchended` 40.
- Task 28 (its report): `aherdoftwelvewalksthestrip`, `aherdoftwentywalksthestrip`, through the helper `scaleScene`, with the set `SCALE_SCENE_ENVIRONMENTS` (records, budget 4, growth clock) and a `padding` value on `TestEntry`.
- Task 8 (its report): the 17 tests of `MovementBoxGameTests` with the limits of its table, 13 in the shared growth environment and four with one of their own. `agallimimusherdkeepsitsdistancesofbeforethemovementbox` is in `CLOCK_ENVIRONMENTS` too. Its points for `HerdGameTests` are done: see "Lines of Task 8".

## For the controller

- `runData` writes the new instance and environment files and the `.cache` list, which still names the two removed files.
- `updateProtectedFiles`: removed are `herd_shore.nbt` and the two `herdskirtswater.json`; new are the five classes in `G`, `herd_field.nbt` and the generated files. No unit test was added or removed.
- `spotlessApply` on the new files.
- `ArchitectureTest`: `G` names no class of `E/ai/sensor` (not a stored pair). The feeder test takes the sensor from `Dinosaur.getSensors` by its `SensorType`.
- **Later tasks:** a test that swaps a record adds its key to `SPECIES_RECORD_ENVIRONMENTS`. One that also needs the budget 4 goes into `SCALE_SCENE_ENVIRONMENTS`: `environmentFor` gives one environment per key.

## The rule of the removed test

`herdSkirtsWater` had two parts, and each has a named successor:
- A herd that travels beside water does not swim through it and arrives: `JourneyGameTests.aHerdTakesTheDryWayRoundAPond` (Task 21).
- "No member ever in water" for shallow water is gone on purpose, because wading is wanted; the channel of `herd_shore` was one block deep. The new rule is held by `aFollowerWadesThroughWaterOneBlockDeepToItsSlot` (Task 18).

For the hand-back: until Task 21 no test holds the first rule. Nothing is lost by that: the removed test failed in both baseline runs. No unit test was removed.

## Values that are a guess

The 512 blocks of the watch (314 of the farthest journey target, 106 of the farthest lane of Task 28, and room). The 1 block of the longest step in `WalkVerdict`. In `MoveMetrics`: a heading change from 30 degrees (one step of the 12 headings), stuck after 40 ticks with less than 0.5 blocks (the values of `ProgressMonitor`), standing under 0.01 blocks per tick. The 0.001 blocks that a body may lie in a box. The time limits 40, 200, 400 and 1,200.

## Cost

- In play: one field test per chunk load, constant for any herd.
- Feeder scan, per animal and 20 ticks: 9 to 16 chunk look-ups more. At the edge of the loaded land one look-up per block of the box too (68,921), as the water sensor. Linear in the animals: at 12, 20, 50 and 100 it is 12, 20, 50 and 100 times that. Worst case: all of a herd that loaded together scan in one tick.
- `MoveMetrics.tick`, test code: 66, 190, 1,225 and 4,950 pairs per tick for 12, 20, 50 and 100.

## Findings

- A chunk that has a ticket but is not finished counts as loaded for `isLoaded` and `hasChunksAt` (both ask the ticket level). A read there finishes the load inside the mod's call, and the watch blames that line. In play this costs a short wait at the edge while land loads; it loads no land that was not wanted. The water sensor has the same. For Task 29: build the scene, let its land settle, then arm the watch.

## Fix round 1

Each finding was checked in the code first; both are right. Changed: `ChunkLoadWatch`, `WalkVerdict`, `TestToolGameTests`, `GameTestInit`, `ModGameTestProvider`. Not compiled, not run.

1. **ChunkLoadWatch, far loads: fixed.** `arm(helper, reachBlocks)` and `guard(helper, reachBlocks)`; the default `REACH_BLOCKS` is 512 (it was 64).
   - **Whose load it is.** A stack holds classes and no animal, so nothing in a load shows its test. The watch knows it because its test runs alone: all tests of one environment run at the same time, two environments never do. `arm` now reads the environment of its own test block and counts the tests of the registry that have the same one. With more than one it fails the test. So a neighbour can never be blamed: a test with neighbours gets no watch. The game's own loads have no line of the mod and only count, as before.
   - This also turns note 4 of the review from a Javadoc rule into a check. All tests that arm a watch today (Tasks 6, 7, 28) have an environment of their own.
   - Limits: copies of one and the same test in one batch (a repeat count on the command line) count as one test. An animal that an earlier test left in a chunk that ticks now is not told apart either.
   - **Task 29 needs no change of this class.** The northern lane of the five herds begins 106 blocks from its arena; 106 + 314 lies inside 512. The line of the plan at Task 29 that puts `ChunkLoadWatch.java` into its files can go, and so can the lines in section "Fix round 1", point 4, of the report of Task 28.
2. **WalkVerdict: fixed.** `check` also fails for an animal that is dead or gone, and for a step over `MAX_STEP_BLOCKS` (1 block to the side or down; up to the step height, at least 1, for a rise). `walkedBlocks(animal)` gives the walk since the first check. `allowOneLongStep(animal)` lets one such step pass, and `longSteps(animal)` shows that it came; the body must be free after it, and it does not count as walked. For Task 16: a snap of less than 1 block counts as a step.
   - **Real speeds.** Run: 0.43 (Gallimimus, 8.6 blocks per second), 0.56 with a speed gene of 30 %. Jump over a fence: the way of about 3 blocks in 4 ticks, 0.75 to the side; 0.58 up; 0.79 down with a landing 3 blocks lower. Climb out of water: 0.75 up, 0.2 to the side. Fall of 6 blocks, the most that a hunter goes down: 0.85. A fall of about 9 blocks or more goes over the limit. I worked these out from `JumpEdge`, `ClimbOut` and vanilla's fall; the new test runs a real jump and a real fall.
   - **A rise** is measured apart, because an animal steps up its whole step height in one tick (2.5 for an adult Brachiosaurus).
   - **The end of a test** discards its animals, and a watch can still run in that tick. So a watch gives a discarded animal one tick before it fails.
   - A test that moves its animal with `setPos` makes a new verdict after that. The first verdict test does so now.
3. **Successors of `herdskirtswater`:** named above, in "The rule of the removed test".

New tests, each fails without its rule: `aLoadAtTheDistanceOfAJourneyTargetIsCaught` (314 blocks away; a watch with a reach of 64 does not hear of it), `aTestThatSharesItsEnvironmentGetsNoChunkLoadWatch`, `theWalkVerdictFailsForAStepThatNoAnimalTakes`, `theWalkVerdictFailsForADeadAndForARemovedAnimal`, `theEndOfATestIsNoLossOfAWatchedAnimal` (written anew in fix round 2), `aJumpOverAFenceAndAFallOfSixBlocksPassTheWalkVerdict`. The load of the game itself is held by the ticket in `theChunkLoadWatchCatchesAPlainBlockReadPastTheEdgeAndNamesItsLine`.

## Lines of Task 8

- `GameTestInit` and `ModGameTestProvider`: 17 each, made by a script from the table of its report and compared with the method names of `MovementBoxGameTests`.
- **Each test that arms a watch has an environment of its own**, checked by a script over all callers of `ChunkLoadWatch.arm` and `guard`: four of Task 8, two of Task 6, two of Task 28, three of Task 7. The one exception is `aTestThatSharesItsEnvironmentGetsNoChunkLoadWatch`, which asks for the refusal.
- `HerdGameTests.scaleFollowsGrowthStage`: `correctedBaseBox()` in both modes; its Javadoc and that of `checkUnscaled` say so.
- `HerdGameTests.memberNeverEntersLowGap`: the Javadoc says that the hitbox (2.39) fits both gaps and that only the clearance box (3.0, worked out again from `ClearanceBox.of`) forbids them. The Javadocs of the two gap heights say the same. The assertion is as it was.

Two more places had the old sizes (`make_templates.py`, two Javadocs of `HerdGameTests`): done in fix round 3.

## Fix round 2

Both points were checked in the code first; both are right. Changed: `WalkVerdict`, `TestToolGameTests`, and one time limit in `ModGameTestProvider` (40 to 20). Not compiled, not run.

1. **The grace of a watch: fixed.** The body of the watch is now `WalkVerdict.tick(animal)`, and `watch` calls it on every tick. `theEndOfATestIsNoLossOfAWatchedAnimal` discards the animal and calls `tick` twice: the first one must pass, the second one must fail. It fails with no grace, and with a grace that never ends. The 20 watches are gone, so nothing in it is random. That `watch` runs on every tick is held by `theWalkVerdictFailsForABodyInsideAFixtureBlock`; no test shows that it goes through `tick` and not straight to `check`.
2. **The Javadoc of the step limit: fixed.** The class says "a full block". The constant says that a body as narrow as a Velociraptor (0.67) could cross a fence (0.25) in one step of 0.92 blocks, unseen.

## Fix round 3

`aDinosaurAtTheEdgeOfTheLoadedLandScansForFeedersAndLoadsNoChunk` failed on both loaders on tick 0 ("the animal knows the feeder null"). **The test was wrong, the sensor is right.** Found by reading the code and the two logs; not compiled, not run.

- **Cause.** The test placed its feeder with `helper.relativePos(feeder)`. Vanilla's `relativePos` turns by 180 degrees also for a test that is not turned (`Rotation.NONE.getRotated(CLOCKWISE_180)`), so it gives a place mirrored at the origin of the test. The feeder went about 100 blocks from the animal, and the scan of 20 blocks found none where the test looked. `WaterPathGameTests.relative` has a comment on the same trap.
- **What was not the cause.** The sensor does scan in that tick: a new `ExtendedSensor` has `nextTickTime` 0 (decompiled, both loaders). The chunk of the wanted place counts as loaded. The memory stays: nothing runs between the scan and the check, and `SmartBrain` makes the slot by itself.
- **Fix.** The new helper `TestToolGameTests.relative` takes the way through `relativeVec`, which is right for a test that is not turned.
- **A second fault of the same test, not seen yet.** It ran on tick 0, when chunks at the edge can still be on their way. Such a chunk counts as loaded, a read ends its load inside the sensor, and the watch would blame it (see "Findings"). The test now waits until no chunk within 2 chunks of the edge is still loading.

Other callers of `relativePos` (not changed, files of other tasks): `GenomeGameTests.besideTheHerd`, `SpeciesSpeedGameTests` (two), `EditCheckGameTests.playerAt`, `LandPathGameTests.end` (a message only). Each gets a mirrored place. The genome test still proves its rule: its extra animal stands 10 blocks from the herd and not on it, inside the join reach of 26. I did not follow the others to the end.

**The two open points**
- `make_templates.py`: the hitbox is 2.39 (0.8 wide), the clearance box 1.0 x 3.0, and both low gaps must now lie between the two heights. I ran `low_gaps()` of the old and the new script in memory: the same blocks. A hitbox of 2.6 or 2.9 stops the script. No arena file was written; `herd_lowgap.nbt` has the same checksum as before.
- `HerdGameTests`, class Javadoc and `ARENA_AREA_SCALE`: the herd's distances count the 1.2-wide body box in both size modes, so R is 11.2 for 20.
