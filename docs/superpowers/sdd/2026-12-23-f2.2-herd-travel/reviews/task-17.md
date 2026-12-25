# Review of Task 17 (fence reports and new paths)

Tree: `/tmp/claude-0/s/710832795560/scratchpad/t17/tree10` (frozen), compared with `g3gate` (path files; its search files are those of `t14/treeF`) and HEAD (fence blocks). The review began on tree8. Against tree8, tree10 changes only `PathReplan.leave`, `recomputePathNow`, the final files of group 3 and one test scene. `RouteCorridorTest` 10 of 10 and `PathReplanTest` 4 of 4 pass on the classes of tree8; the code that they test is the same in tree10. I ran no GameTest; I read the controller's runs `t17b` to `t17e` (tree7 and tree8) and `t17g` (tree10, the tests of this class).

## Findings

### 1. MUST FIX: a post that blinks reports runs whose power does not change, so animals near the fence search again and again

`BlockEntityElectricFencePole.announcePowerChange(Connection)`, 314 to 321 (called from 213).

- A run has power when either of its two posts has energy (`FencePowerService.computePowered`, 26 to 28). The code reports both runs of a post at each on or off of that post, also when the post at the other end still has energy. Then the power of the run did not change.
- Unmet line: "A report is made at each place where a wire or its power **really** changes."
- It is a steady cost. A post uses 10 FE per tick and passes energy on only above 300, in portions of 300. So in a longer fence some posts fall to 0 for a moment and fill again, for ever.
- **Simulated, not seen in the game**, with the rules of `tickEnergy` and `distributePowerToConnectedPoles`: a ring of posts, one Basic Generator (200 FE per tick) at one post, 2,100 ticks.

| Posts | Order in which the posts tick | Run reports | With a real change |
| --- | --- | --- | --- |
| 4, 6 | all four tried | 0 | 0 |
| 8 | along the ring | 192 | 0 |
| 10 | along the ring | 536 | 0 |
| 12 | along the ring | 716 | 220 |
| 12 | one of two mixed orders | 572 | 198 |

  The other orders that I tried gave 0, so it depends on the order in which the posts tick.
- Effect: each animal whose way leads past such a run is marked again and again, and asks a new path for nothing, at most once in 21 ticks. At that limit 20 such animals make about 1 search per tick of the 4 of the level, and 100 use all 4. The cost table of the report has only "one change".
- Smallest fix: keep the loop that clears the power caches, and call `reportRun` only when the base post at the other end has no energy (`FencePowerService.getBasePole`; an end that is not loaded counts as none, so nothing loads). Two posts that go off in one tick still report: the second one sees the first one empty.
- Test to add: one post goes off while the post at the other end has energy, then no report. If the controller reads "the power of a pole on or off" as every blink, this becomes a line for the hand-back, and the steady cost goes into the report.

### 2. MUST FIX: a runner whose search is refused runs on into the danger (the new line, `PathReplan.leave`)

`PathReplan.leave` (239), `isWaiting`, `FenceAwareNavigation.tick`. Found by reading.

- `StraightWay.isNearFree` fails when the danger lies inside the way that the body needs to come to rest. So the animal must brake in that same tick.
- When a gate refuses the search, `leave` leaves the old path in use, and `isWaiting()` is false for it. The navigation walks on along the old path, through the danger. Nothing else stops a body on a path: `SpeedStep.mayRollOn` tests hazards only for a body that rolls out, and `PathFollow.rollsIntoDanger` only in a turn.
- In game: more than 4 searches in one tick, such as 5 hunters that run side by side when lava comes before them. One of them runs into it. The comment of `StraightWay.planAgain` names this harm ("a runner is in the lava by then").
- The same gap is in `g3gate`, so it is not new, but the line is in this task's class now.
- Smallest fix: while the search for a `dangerous` path is refused, the animal stands, as with a jump that was given up. It then rolls out and `mayRollOn` stops it at the hazard.
- Test to add: `lavaThatComesRightInFrontOfARunnerStopsIt` with a crowd that takes the places of the next ticks (value 4).

### 3. MUST FIX: the test of the given-up jump is still red, by its scene, and no broken copy has a result

`aRaptorThatGivesItsJumpUpStandsAndAsksInEachTickUntilItGetsItsNewPath`, run `t17g` on tree10: "Expected the paths to be 3: was 2 on tick 60". The other 22 tests pass.
- Cause, read from the code: the crowd holds 14 x 4 = 56 askers, but it asks for only 13 different ticks. `thenExecuteFor` runs its first step in the same tick as the `thenExecute` before it, so two calls ask for the same next tick. 52 askers get a place. The last 4 stay in the line before the raptor and hold the places of the level for 20 ticks. The test takes them out (`crowd.leave()`) only in the tick in which it counts the paths.
- Fix in the scene: `new Crowd(helper, crowdTicks - 1)`, or `crowd.leave()` in a step of its own right after the `thenExecuteFor`. The checks can stay as they are.
- The checks before that line passed: the raptor stands, asks once in each tick, and asks inside the 21 ticks. Not shown yet: it gets its path in the first free tick and takes the opening.
- To close: this test green, and tree10m1 and tree10m2 red in the tests that the builder names. No broken copy changes `leave`; one that keeps the waits of 20 and 40 ticks there should turn the fire or the lava test of `PathWalkGameTests` red.

### 4. NOTE: the cost of a report is places x walking animals, with work per place that is needed once

`PathReplan.hears` (133) calls `noteChange` for each place. That reads the config key and makes the place of the feet (158) before any box test, also for an animal far away. Measured on the compiled classes (warm, on this busy machine):
- box tests of 2,000 places for 100 animals far away, paths of 64 places: 14 to 24 ms, so 0.07 to 0.12 microseconds per pair. By that rate a post with two High Security runs (256 places) costs 2 to 3 ms at 100 animals and about 0.5 ms at 20.
- the removal of such a post reads its runs 256 times, because each cut block reports the whole run: 0.6 to 1.2 ms.

One change makes no hitch. An explosion, or a park that goes off in one tick, adds up. Cheap ways: read the key and the feet once in `hears`, and test one box round the whole path first.

### 5. NOTE: a unit test checks a method that the game never calls

`RouteCorridor.clearMark` (95) has one caller, `RouteCorridorTest.twoChangesAreAnsweredByOneNewPath`. The game takes a mark away with `PathReplan.forgetCorridor`. So this test proves nothing of "two edits in one tick give one replacement"; the GameTest `tenChangesInOneTickGiveOneReportPerAnimal` does. Remove the method and the test, or use the method.

### 6. NOTE: one difference from the text needs the controller's word

The text says "while it is refused the animal waits with no path". Built: the old path object stays, and `isInProgress` and `isDone` are both false. The report says that the controller allowed it; my dispatch does not list it. The reason is right: `MoveToWalkTarget.shouldKeepRunning` (2.0.3, byte code) ends the walk when `isDone()` is true.

### 7. NOTE: the removal of a post can still load the chunk of the far end

`ElectricFencePostBlock.breakRunForRemovedEndpoint` (405 to 407) reads block entities along the run with no `isLoaded`. It is an old bug, but it lies in the lines that the task lists (404 to 414); the report puts it on the backlog. A run is at most 15 blocks long, and a chunk that ticks has its neighbours loaded. So only a command or an explosion in a chunk at the edge of the loaded land can do it. A skip alone would leave whole wires with no post, so it needs a decision.

### 8. NOTE: edits outside the file list, all named in the report

`PathSearchGameTests`, `HerdBudgetGameTests` and `StraightWay`: `recomputePath` only marks now, so the calls had to change. No check is weaker.

## The question on the new line: can it run each tick for an animal that stands before a danger?

No search each tick. `StraightWay.planAgain` calls it at most every 5 ticks per animal (`nextPlanTime`, which a new path does not reset), and only in the tick in which a straight way is dropped. After the drop the next place is not that of a straight way, so `check` returns at once until a new straight way is chosen, and that choice reads the blocks anew. An animal that stands before a danger that stays chooses none, so it does not ask again.
- A refused ask does repeat in each tick, until one search ran. It spends no place of a gate.
- The worst case is a block that comes and goes right before a moving body, or a body that is pushed aside again and again: one search in 5 ticks per animal, in place of one in 21. 20 such animals fill the 4 places of the level. The gates hold it.
- A path that ends before the goal is taken, and the animal walks to its end. With no path at all the walk ends there. `followThePath` handles both. The fire and the lava test of `PathWalkGameTests` have a new plan some ticks before the danger, so they do test that the wait of 20 ticks is passed.

## Not findings of this task (failures of `t17e` on tree8)

- The three gate tests: tree8 had no `aligned_passages` tag file. tree10 has it.
- `arefusedbanksearchclosesnobank`: tree8 had a `SeekBank` without the `searchTime` guard of `treeF`. tree10 has the one of `g3gate`.
- `adoorthatclosestwoblocksaheaddropstheaim` is a known one of Task 13. `adinosaurofwholenumberwidthadvancesthrougheverynode` failed with the same message in Task 14's run `t14h`.

## Checked: server cost, memory, chunk loads, unload

- **Many animals.** A change runs no search. A marked path tests no box. Ordinary new paths: at most one per animal in 21 ticks, through the herd gates and the gate of the level. An ended walk leaves its line in the next tick. A tick with no change allocates nothing; the corridor is made once per path, at the first change.
- **Memory.** `WAITING` holds positions under a weak level. `WALKERS` holds the level and each `PathReplan` weakly. So neither a level nor an animal stays. `Connection.owner` is the block entity that the old callback held too.
- **Chunk load.** The listener reads no block: the places of a path are numbers, and vanilla's place of the feet reads blocks only with `canFloat`, which nothing in the mod sets. `reportRun` only computes positions. `announcePowerChange` reads the other end only when it is loaded; before, it loaded it.
- **Change in the tick of an unload.** Only positions wait, so the chunk can go. The animals of an unloaded chunk are removed in `entityManager.tick`, before the reports are handed out, and `hears` drops them. An unload calls no `preRemoveSideEffects`, so it reports nothing. A load reports nothing (`silentlySetBroken`, `loadData`).

## Checked: lines of the task

- Reports: a wire strung, cut, broken or repaired (`setBrokenSilently`, `addConnection`), a post placed or removed, the power of a post through every row, the whole run each time, each place once per tick, a player's change one tick later. `FenceReports` names no class of the mod. Open: finding 1.
- Replan: the range from `TravelKeys`, boxes of 8 segments, both ways of marking, `shouldRecomputePath` always false, `recomputePath` only marks, the ask at the next tick on the ground, the refused ask stays, the old path is walked meanwhile, 40 ticks only after a failure, the second try near water, no vanilla recompute outside the gates.
- Own replans: the given-up jump (finding 3), the straight way, `WaterPathGameTests` with the counts of that test unchanged.
- Hook of Task 20: the herd gates, then the gate of the level. The lines are left at the gates that refused.
- The 11 tests of Step 1 and `aFencePostThatIsSavedAtItsUnloadLoadsNoChunk` exist with their names. The report has the GameTest lines of all 23 tests.
- Packages: by the imports, no new pair; I did not run `ArchitectureTest`.

# Re-review (tree13 against tree10, changed lines only)

`RouteCorridorTest` 11 of 11 and `PathReplanTest` 4 of 4 pass on the compiled classes of tree13. The GameTest runs of tree13 (`t17i`, `t17j`, `t17tree13m1` to `m3`) had no result when I wrote this, so the points below are read from the code.

## The three MUST FIX

1. **Closed in the code.** `announcePowerChange` clears the caches as before and reports a run only when `isFedByOtherEnd` says no. The other end is the base post, an end that is not loaded counts as empty and nothing loads. Two posts that go off in one tick report the run between them once. `aPostThatRunsEmptyBetweenFedPostsReportsNothing` has both cases, and m3 breaks the rule.
2. **Closed in the code.** `leave` is gone. `StraightWay.planAgain` gives the path up, so `isWaiting` is true while the search is refused, the body rolls out, and `SpeedStep.mayRollOn` ends that at the hazard. `aRunnerStandsBeforeLavaUntilItsSearchRuns` takes all places for 20 ticks (80 askers, 20 different ticks: the count is right), and m3 breaks the rule.
3. **Closed in the scene.** `crowd.leave()` runs one tick before the search that the test counts, so the raptor is first in the line. No check is weaker.

Also closed: finding 4 (one box round all places, the key and the feet read once per report; `mayPass` can never say no to a block that marks), finding 5 (the game uses `clearMark` now), findings 6 and 7 (rulings of the controller; `breakRunForRemovedEndpoint` skips land that is not loaded).

## Difference 12: the stop before the block

No MUST FIX.
- It works only on the path that stayed after a search that found no way (`keptPath`). A new path or a stop ends it. The new path is never the kept one, so it cannot repeat in each tick: at most one more search per failed one, and those are 40 ticks apart.
- It skips steps, water and the landing of a jump. Before a jump it tests only the way to the take-off place, so a jump is not lost.
- NOTE: each tick on such a path reads the block columns that the body needs to come to rest. The cost table does not name it. It is small and ends with the path.
- NOTE: the test uses the exact box where the body stands. A body that is pushed beside its lane at a corner, or that lines up with an open door, can read as stopped although the path is open. It then swaps a whole path for one that ends before the goal, and the walk ends early. That needs a search that failed and a push at the same time, so it is rare. No test has it.

## Open

- NOTE: a second danger within 5 ticks of the first only marks the path (`now < nextPlanTime`), so the animal goes on for up to 5 ticks. The line is Task 13's and did not change.
- `arefusedbanksearchclosesnobank` failed on tree10 (`t17h`: REFUSED 3, PARTIAL 1), with the `SeekBank` of HEAD. It passed in `g3c`, `t14i` and `t14j`. So my earlier line, that only the old `SeekBank` causes it, does not hold for this run. I found no line of Task 17 that does it. The trees also have Task 21's `LedgeSearch`: a ledge search that fails in the same tick would make the bank search refused and give this count. Not proved; the controller's two runs of this test decide.
- Close the task when `t17i` and `t17j` are green, but for that test, and m1 to m3 are red in the tests that the builder names.

# Re-review 2 (tree16 against tree13, changed lines only)

Runs that I read: `t17i` and `t17j` (tree13) all green, m1 to m3 of tree13 red in the named tests, `t17l1` and `t17l2` (tree16) green. The other runs of tree16 had no result yet. I started no game.

## 1. MUST FIX: on a path in doubt the animal also stops before harmless things that the path search lets it pass

`StraightWay.isPathFreeNear` (new) asks `isBoxFree`, which reads the columns of the straight way (`readColumn`). That test was made for a short cut that may be left out, so it closes more than the path search does. Read in the code; the two water cases and the drop of 2 also run on the real `BlockReads` with a small Java program:

| Before the animal | Path search | `readColumn` |
| --- | --- | --- |
| An **open** fence gate | passes it (`GateNode`) | CLOSED: `isHazardBlock` holds each block of the tag FENCE_GATES, open or not |
| A stream 1 deep, for a body 2 blocks wide whose next place lies half over it | wades (price 1) | CLOSED: water counts as a hazard |
| Flowing water on flat ground | wades | CLOSED |
| Honey, or a rim with a drop of 2 beside it, for a wide body | passes at a price | CLOSED |
| An open door beside whose panel the body lines up | passes it (`DoorNode`) | the box in the middle of the place touches the panel |

`look` leaves gates, doors and water out (`lastLevelPlace`); the new loop does not. tree13 had this gap only on a path with no way round. Now each marked path that waits for its answer has it: a second change within 21 ticks (the other half of a double gate), a refused search, the 60 ticks of a fallback path.

**For ever?** After one change, no: the animal gives the path up, takes whatever the search gives, and that path is not in doubt. It costs one more search, past the 20 ticks, and a stand while a gate refuses. While changes **go on** near its way (a piston clock, mates that break leaves), nearly yes:
- `nextPlanTime` counts from the give-up, not from the new path. When the gate lets the animal wait 5 ticks or more, the look is on again as soon as the new path is there.
- The next change marks that path, the same open gate or stream still lies before the body, and it gives up again. So it goes about one tick far for each wait: up to 25 ticks in a full level, up to 60 on a fallback path (a follower may steer meanwhile). With a free gate it walks 5 ticks for each search.

Smallest fix: in this look stop only for what the search would refuse too. That is a block in the box of the body (`BlockReads.isFreeFor`), lava or fire, and no ground at all. Water that it wades in, a priced place, and an open gate or door count as free. Second line: start `nextPlanTime` again when the new path comes.
Tests to add: a path in doubt through an open double gate, and a Tyrannosaurus on one across a stream 1 deep: both cross with no stop, and with no search more than the change asks for.

## 2. NOTE: the cost for a herd whose paths are all in doubt

Calculated from the code for a straight path on level ground, with the reads per column of Task 13's report (17 for the Brachiosaurus is my estimate). Per tick, only animals that walk on a path of their own; a follower that steers pays nothing.

| Species | Reads of one, walk / run | 20 animals | 100 animals |
| --- | --- | --- | --- |
| Gallimimus | 36 / 72 | 720 / 1,440 | 3,600 / 7,200 |
| Tyrannosaurus | 132 / 396 | 2,640 / 7,920 | 13,200 / 39,600 |
| Brachiosaurus | 204 / 408 | 4,080 / 8,160 | 20,400 / 40,800 |

- That is once more what the straight way costs already, up to 3 times for a runner. It grows in line and allocates no search, so it makes no hitch at 20 animals.
- The columns are read with no memory, and on a straight way `isNearFree` reads the same ones a second time in the same tick. When the look found the way free, that second read can go.
- The row in the cost table has no numbers.

## The other changes

- `isInDoubt` is right for its rule: a marked path, or the one that stayed after a failed search. A new path is never in doubt.
- The power scenes with no generator block are better: the block that went marked the path itself. `comesThrough` asks for a new path within 3 ticks: stronger. `standsBeforeLava`: `isOnFire` in place of `isInLava`, and one search that finds no way, of either kind: not weaker. The second lava scene covers the red run.
- The bank scene: the same question and counts, with a reason that the log shows. The report has the lines for its environment.
- My earlier guess about `arefusedbanksearchclosesnobank` (a ledge search) was wrong: it was the floor of the arena beside it.
- Still to come: m4 and m5 of tree16. m5 takes out both halves of the new rule at once, which is enough for the second lava scene. In the report `POST16`, `LAVA16`, `RUN16_LINES` and `STATE_LINE` are still open.

# Re-review 3 (tree17 against tree16, changed lines only)

`t17l1` to `t17l4` (tree16) are green. The runs of tree17 had no result yet, so the points below are read from the code. I started no game.

## The MUST FIX of Re-review 2: closed in the code

- `isPassable` stops for a block in the body's box, for lava, for fire, and where nothing lies under the whole box. An open gate, a stream, flowing water, honey and a rim beside the body are free, and `isAtOpenDoor` leaves out the two parts of the way at a door that is open and that the body fits through. A body that touches lava or a block already goes on. It loads no chunk.
- `begin` starts the 5 ticks again when the new path comes, also after a long wait. So while changes go on the animal walks 5 ticks for each search and no longer 1.
- Both new tests keep every search refused until the animal is across, and ask for no stop, the same path and one search after it. tree17m6 puts the old column test back, so it should turn both red.

## 1. MUST FIX (one condition): on a path in doubt a straight way is no longer checked for a hole

`StraightWay.check`: `if (!isInDoubt && !this.isNearFree(way))`, with the comment "the same blocks were read right before".

- That held in tree16, where both looks used the same test. **It was my own advice in Re-review 2, note 2, and it is wrong now**: `isPassable` lets more pass than `isNearFree`. It asks only for some ground anywhere under the box of a step, and that box is at least half a block longer than the body.
- So a hole that is new on the straight way of an animal in doubt is seen late or not at all. For a Velociraptor the box of a step is 1.17 blocks long: a hole 1 block wide never leaves it without ground, and the body (0.67) falls in. The same for a crater under a part of a wide body. The whole way is still checked every 5 ticks, but from columns that can be 20 ticks old.
- In tree13 and tree16 the animal dropped the way and gave the path up at once. A straight way never leads through a gate, a door or water, so there the strict test makes no false stop: what it finds is a change.
- Fix: `if (!this.isNearFree(way))` again, in doubt or not. The second read costs what the table of Re-review 2 says, only on a straight way in doubt.
- Test to add: a path in doubt with all searches refused, then the ground 1 block wide and 3 deep goes before a Velociraptor on its straight way: it does not fall in.

## 2. NOTE: a dry dip one block deep reads as missing ground

`isPassable` looks for ground from one block under the feet on, so a floor one step lower is none. `look` takes a straight way over such a dip (`fullSupport` allows one step). On a path in doubt the animal then stops before a dip that is 2 blocks long or more, and asks once more. Read one row lower. With water in the dip it is right already.

# Re-review 4 (tree18 against tree17, changed lines only)

No findings. Runs that I read: `t17a17` (tree17) 33 of 33, and `t17m6` red in exactly the gate and the stream test. tree18 had no run result yet, so the points below are read from the code. I started no game.

- **The MUST FIX of Re-review 3 is closed.** `check` asks `isNearFree` on every straight way again, in doubt or not. So a hole, honey or water that is new there drops the way at once.
- **The note is closed.** `hasGround` asks at each place of the path that lies inside the stopping way. A floor at most one step lower and water count as ground, and one block column is enough, so a dry dip, a stream and a rim do not stop the animal. It loads no chunk.
- **A hole 1 block wide with no straight way:** the animal sees it when the place over the hole comes within the stopping way, at least 0.5 blocks. The body then rolls out, and `SpeedStep.mayRollOn` ends that at the edge. A place farther away is asked in a later tick, before the body must stop.
- **No new stop before something harmless found.** The look still ends at a step, a jump and water, and the path that comes after a give-up is not in doubt.
- **The tests.** Both keep all searches refused, ask in each tick that the raptor has not fallen, and then that it stands. tree18m7 is the look of tree17, so it must turn them red. The lava test only moved its count into `firstFreeColumn`.

Cost of the look in doubt, calculated for level ground, block reads per tick, walk / run:

| Species | 20 animals | 100 animals |
| --- | --- | --- |
| Velociraptor | 120 / 420 | 600 / 2,100 |
| Gallimimus | 320 / 700 | 1,600 / 3,500 |
| Tyrannosaurus | 1,200 / 3,720 | 6,000 / 18,600 |
| Brachiosaurus | 1,680 / 3,420 | 8,400 / 17,100 |

That is about half of tree16. It comes on top of the check of a straight way, which each animal on one pays anyway. The ground costs about 3 reads for each place inside the stopping way. It grows in line with the animals that walk on a path of their own, and a follower that steers pays nothing.

To close the task: tree18 green, tree18m7 red in the two ditch tests.
