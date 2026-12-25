# Review of Task 7: test tools, chunk-load watch, herd scenes, feeder scan, path budget (round 1)

Reviewed: the uncommitted diff and the new files of the task. Short names as in the brief (`G` = gametest, `W` = world, `S` = behavior/social).

Verdict: two MUST FIX, both small and both in the test tools. Every rule line of the task is built. No compile error in a file of this task.

## Findings

### 1. MUST FIX: `ChunkLoadWatch` does not see a load farther than 64 blocks from the arena
`G/ChunkLoadWatch.java` 29 (`REACH_BLOCKS = 64`), 53 (`area`), 117 (`covers`), and the comment at 28 ("More than the farthest block that an animal inside the arena looks at").

Unmet line: "No chunk load. Each GameTest of travel ... fails when the mod loads a chunk" (Global constraints).

How it fails. An animal ticks only in an entity-ticking chunk, and all land within two chunks (32 blocks) of such a chunk is loaded. So a load in play comes from a read far from the animal, and those are the reads that the watch does not cover:
- The journey target lies 156 to 314 blocks away (`JourneyPolicy.java` 120, 122). Today `BodyFit.surfaceStandY` tests the chunk first. If a rewrite (Tasks 19, 21, 22) reads the ground at the target with no test, the land loads and every travel test with an armed watch stays green. The load is not even counted in `otherLoads`: it is dropped.
- The pen fill of Task 22 (up to 16,384 cells) can go past 64 blocks.
- A scene whose ground lies outside its arena: the northern lane of the five herds of Task 28 (z -106 to -91; the area ends at z -64). Task 28's report, fix round point 4, asks this file for a reach parameter. It is not there, and Task 29 may not edit this file.

Fix: `arm(helper, reachBlocks)` and `guard(helper, reachBlocks)`, and a default reach above 314 blocks. Correct the comment. Each test that arms the watch has an environment of its own already, so a wider area blames no neighbour.

### 2. MUST FIX (asked by the dispatch; the rule line of the task itself is met): `WalkVerdict` passes for an animal that did not walk
`G/WalkVerdict.java` 53 to 77. It tests one thing: does the box of this tick overlap a solid. So it passes when the animal:
- stands at its start for the whole test (no path, refused search, no AI);
- is dead or removed: `getBoundingBox()` keeps its last value, and `ticksChecked()` goes on counting;
- is moved over or through a wall in one tick. The snap of Task 16 does that (1.5 blocks by default, up to 4 by config). The box is free before and after it, so the wall is never seen.

The first two are caught when the test also asks for the arrival. The third is not: animal at the goal, verdict green, wall crossed. The task says "the later tasks can prove a walk by the body", and the Global constraints say that a "walked" test proves the route by the animal's position. `ticksChecked()` proves only that the check ran.

Fix, in `check(animal)`: fail when the animal is not alive; keep its last place and fail when it moved more than about 1 block in one tick ("it was moved, it did not walk"; the value is a guess, a run is under 0.5). Give the walked blocks per animal (`walkedBlocks(animal)`), so that a test can ask for them. Add the three cases to `theWalkVerdictFailsForABodyInsideAFixtureBlock` or to a second test. That test moves its raptor with `setPos` between two checks: use a new verdict there.

### 3. NOTE: the removed rule has no named successor in the report
Global constraints: an optional herd test is "removed with its rule held by a named new test". The report says only "Task 21 tests the journeys at water". The names in the plan are:
- `JourneyGameTests.aHerdTakesTheDryWayRoundAPond` (Task 21): a herd that travels beside water does not swim through it, and arrives.
- `aFollowerWadesThroughWaterOneBlockDeepToItsSlot` (Task 18): the old rule for shallow water is gone on purpose. The channel of `herd_shore` was one block deep.
For the hand-back: until Task 21 no test holds the first rule. Nothing is lost by that: the removed test failed in both baseline runs.

### 4. NOTE: only the Javadoc keeps a watch out of a shared batch
In a shared batch, an animal of a neighbour test that loads land inside the area is blamed on this test (`ChunkLoadWatch.hear`). All tests that arm it today have an environment of their own (two of Task 7, two of Task 6, two of Task 28). With a wider reach (finding 1) this matters more: later tasks must use `ownGrowthTest` or `trackTest`, never `growthTest`.

### 5. NOTE: loads that only count, by the rule of the task
A load through a chunk ticket that the mod adds has no mod line in its stack, so it lands in `otherLoads` and fails nothing. The same for a direct block read in a mixin body. A load below the status FULL sends no event on either loader. The mod does none of the three today (no ticket, no forced chunk and no chunk future outside `gametest`; no mixin reads a block).

### 6. For the controller, not Task 7: NeoForge does not compile now
`Dinosaur.java` 2425 (Task 8): `protected AABB getHitbox()`. NeoForge makes `LivingEntity.getHitbox()` public, so javac refuses the weaker access. Common and Fabric accept it. It must be `public`.

## The questions of the dispatch

- **The path budget never reaches a real server.** `onServerStarted` asks `SpeciesRecordSwap.allowedOn(server.getClass())`: `GameTestServer` or a subclass only. A dedicated, an integrated and a Fabric client GameTest server are none. `ConfigValue.set` writes the loaded config and the cache, no file. The unload at the server's end saves nothing (`ConfigTracker.unloadConfig`, decompiled), and no code of the mod saves the server file. 1,000 is inside the range of the key (1 to 1,000).
- **The event comes on both GameTest servers, after the config.** NeoForge: `handleServerAboutToStart` in `initServer` loads the config, `handleServerStarted` follows in `runServer`. Fabric: the port loads the config at SERVER_STARTING, SERVER_STARTED follows. Tests start in the first tick after it.
- **The watch sees a blocking read on both loaders.** Both events fire inside `ChunkStatusTasks.full`, on the server thread, also for a chunk that comes back from the unload queue. The caller waits in `managedBlock`, so its frames are in the stack. The frames of the hook lie above the first `net.minecraft` frame and are dropped.
- **An ended watch blames nobody.** After its test ends, no step reads it, and it goes at the next load. A running one is one tick behind at most.
- **`projectnublar:species_records` is needed.** `runBeforeTestEnd` runs only at the time limit minus 1 (vanilla), so a herd test that passes or fails before would leave its record to later batches. The teardown runs at the end of each batch. It hides no fault: it changes nothing during the test, and `swapCapacity` fails when the environment is missing.
- **`herd_field` is needed.** No arena of today holds a radius of 42.5. The file is 112 x 6 x 112, grass floor only, the same data version as the others. It hides nothing: the test asserts a radius above 30, which the old scale 1 (17) does not reach.
- **`herdskirtswater` may go:** the task names it. Method, constants, Javadoc lines, entry, two generated files, arena and script lines are gone; nothing else uses the arena. `.cache` and `protected-files.txt` still name them: `runData` and `updateProtectedFiles`, as the report says.

## Lines of the task that were checked

- **Compile**, plain `javac` 25 in scratch, no Gradle. Common with `nublar-gui`: no error. NeoForge: one error, finding 6. Fabric: the only errors come from access wideners and injected methods that plain javac does not apply; none is on a new line. Error Prone with the build's settings on the files of this task: no error. No unused import. No GameTest was run.
- **Feeder sensor:** the same box test and block test as the water sensor. In loaded land the result is the same.
- **Hooks:** one call per event in each loader, one field test while nobody listens. `ChunkLoads` names no class of the mod.
- **Herds of 20:** all callers of `hatchTwenty` (the six optional tests and `herdPassesCorridor`), `twentyGallimimus...`, `twentyFormOneHerd...` and the genome test swap the record and have the environment. No other GameTest needs more than 12 Gallimimus. The three required tests and the genome test begin with `SpeciesRecordSwap.require`. No environment that a moved test had before is lost (all were empty).
- **Tests:** each named test is there. The budget test is two tests in two batches; vanilla gives batches no fixed order, so the second one runs its own setup and teardown: right. The edge test fails without the sensor change (two asserts) and proves that the scan ran. The read test asks for the chunk and the line. The numbers of the metrics test (1.1716, 7 less the width, 1, 1) are right.
- **Lines of Tasks 6 and 28:** ids, functions, limits (400, 40, `STRIP_MAX_TICKS`), arena, padding and the three-part environment agree with their reports. The size lines of Task 8 are open by order of work.
- **Limits:** no archunit store line, no new package pair (`G` to `gametest.machine` is stored), no unit test removed, no edit outside the file list. The guesses are in the report.

# Re-review 1 (after fix round 1)

Verdict: both MUST FIX of round 1 are closed in the code. One new MUST FIX, small: half of a new rule has no test. Plain `javac` 25: no error in common and none in NeoForge (finding 6 of round 1 is gone too). No GameTest was run.

## Findings of round 1

1. **Closed.** The default reach is 512, and `arm` and `guard` take a reach. `aLoadAtTheDistanceOfAJourneyTargetIsCaught` fails with the old reach of 64. The northern lane of Task 28 plus a journey target lies inside 512.
2. **Closed for a dead animal, a removed animal and a step through a full block.** `walkedBlocks` is there. The open half is finding 7.
3. **Closed:** the report names the successors.

## New

### 7. MUST FIX: no test notices when a watch never fails for an animal that is gone
`WalkVerdict.java`, `watch` and `mayBeTheEndOfTheTest`; `TestToolGameTests.theEndOfATestIsNoLossOfAWatchedAnimal` and `theWalkVerdictFailsForADeadAndForARemovedAnimal`.

A watch gives a discarded animal one tick, then it must fail. The test of the removed animal calls `check` and not the watch, and the other test ends in the tick of the discard. So if `mayBeTheEndOfTheTest` answers true for every discarded animal, all tests stay green, and a walk whose animal vanishes passes again. That is finding 2 of round 1.

The same change makes the test with 1 miss in 21 runs certain. The random part is only the order inside vanilla's map, so do not go through it: move the body of the watch's lambda into a package-private method, for example `tick(animal)`, and let `watch` call it. The test then needs one verdict and no loop: discard the animal; the first `tick` passes; the second `tick` fails. It fails in each run without the grace, and in each run with a grace that never ends. The 20 watches can go.

### 8. NOTE: a thin wall and a narrow body
The class Javadoc says that an animal "cannot come through a wall between two ticks". That holds for a full block. A body of 0.67 (Velociraptor) or less is free on both sides of a fence (0.25 thick) after a move of 0.92, which is under the limit of 1. Nothing in the plan makes such a move: a snap ends in the middle of a block, 1.46 or more from a body that touches the fence. Say "a full block" in the Javadoc.

## The questions of the dispatch

- **`arm` refuses a shared environment: right.** It finds the test block at the corner of the padded arena (vanilla's offset 0, 1, 1), also with the padding of Task 28, and counts the tests with the same environment holder. All tests that arm a watch have their own: `awalkcountsitssearches`, `thenavigationtellshowitslastsearchended`, `aherdoftwelvewalksthestrip`, `aherdoftwentywalksthestrip`, and three of Task 7.
- **Task 8** calls `guard` in four tests of `MovementBoxGameTests`. Its report asks an environment of its own for each of the four. The lines are not in the provider yet; a `growthTest` there would fail at once.
- **The step limit of 1 block holds for F2.1.** Calculated here from the code: run 0.43, with the speed gene 0.56. Jump: at least 4 ticks to the side for each height up to 2 blocks, so at most 0.65 for a way of 2 blocks and a take-off 0.6 away; 0.58 up; 0.80 down. Fall of 6 blocks: 0.84 to 0.85; the first step over 1 comes after about 8.6 blocks. The step height is measured apart, so the Brachiosaurus on its 2-block bank passes.
- **Push by a mate:** at most 0.05 per push and axis, and each of the two bodies pushes once per tick: about 0.22 as a steady speed from one mate. With a run that is 0.65. Only several mates that all push a running animal the same way would come near the limit.
- **Knockback:** a normal hit (0.4) stays under it. A blast, or a sprint hit with Knockback II (1.5), goes over it and the verdict says "it was moved, it did not walk". That is the right answer for a walk; no planned walk test has one.
- **A teleport before the watch starts** is no step: the first check only notes the place. A move by the test after it fails, as the Javadoc says.
- **New tests:** the wall, snap, fall and rise steps, the dead animal, the far load, the shared environment, and the real jump and fall each fail without their rule.

# Re-review 2 (after fix rounds 2 and 3, with the lines of Task 8)

Verdict: no findings. Read in the code and in the vanilla sources; nothing was compiled or run by me this time.

- **Finding 7 is closed.** `watch` calls `tick`. `theEndOfATestIsNoLossOfAWatchedAnimal` discards the animal and calls `tick` twice: the first must pass, the second must fail. It fails with no grace and with a grace that never ends, in every run. Finding 8 (Javadoc) is closed too.
- **The feeder test at the edge.**
  - The cause is right: `GameTestHelper.relativePos` turns by 180 degrees also in a test that is not turned, so the feeder went to a mirrored place. `relativeVec` gives the true place.
  - The feeder is in the scan: 4 blocks from the animal, on the same ground, radius 20. The test asks for exactly this place.
  - The edge is outside the loaded land: the animal stands 3 blocks before the first chunk that is not loaded, the test asserts that this chunk is not loaded, and the scan reaches 17 blocks into it.
  - With the sensor's chunk test taken away, the scan reads a block there, the chunk loads inside that call, and two asserts fail in the same step: `assertNoLoads` and "the scan loaded the land past the edge". The feeder is found in both cases, so the test cannot fail or pass for the wrong reason.
  - The new wait covers every chunk of the scan box (2 chunks round the edge chunk), so a chunk that is still on its way is not blamed on the sensor. The limit of 400 ticks also covers the 300 ticks of the ticket that the watch test can leave behind.
- **The 17 entries of Task 8.** 17 methods, 17 functions, 17 entries: each id is its method name in lower case, none is missing or double. Each time limit is above the sum of the waits of its method (the tightest: 60 of 80, 260 of 320 and 260 of 350 ticks). The four tests that call `guard` have an environment of their own. The herd test sets the day time and is in `CLOCK_ENVIRONMENTS`. No other test of the 17 changes the clock, a record or a config value beyond its own tick.
- **Size lines.** `scaleFollowsGrowthStage` reads `correctedBaseBox()` in both modes, as the plan asks. `memberNeverEntersLowGap` changed in its Javadoc only. `herd_lowgap.nbt` is unchanged.
