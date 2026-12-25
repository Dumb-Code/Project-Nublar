# Task 16: stuck, the detector and the ladder (report)

Status: done after two fix rounds (see their sections). The first version ran in all 1,806 GameTests on Fabric: three required ones failed. Fix round 1 ran in a choice of 36 tests: the two fence tests failed. Fix round 2 ran in a choice of 23 tests on Fabric (2026-12-24, 05:11 UTC): all pass. **All GameTests together have not run with fix round 2, and NeoForge has not run at all.** Re-review 2 has no new MUST FIX.

## What changed

In game: an animal that blocks hold for 3 seconds asks a path round the place that held it, then walks to the end of the longest free way, then is set on the nearest free spot. Then it waits 10 seconds and starts again.

| File | What |
| --- | --- |
| `S/StuckDetector.java` (new) | The two counts, the 60 ticks, the needed way. Pure |
| `S/StuckLadder.java` (new) | What the animal does now (tries, rests, waits, swims), the three rungs, the wait of 200 ticks |
| `S/SnapRung.java` (new) | Finds the spot of the last rung. Reads each block in that tick |
| `S/HerdMoveControl.java` | Step 8 of the tick; rung 2 gives the point of step 3; `stuckRung()` and the enum `StuckRung` (public, for GameTests); the last wanted pace; `setDown` |
| `StuckDetectorTest`, `StuckLadderTest`, `SnapRungTest` (new) | 33 unit tests |
| `G/StuckGameTests.java` (new) | 19 GameTests |

No unit test was removed. No language, tag or config line is needed.

## GameTest lines for Task 14

Class `G/StuckGameTests`. All in the arena, each with an environment of its own (`ownGrowthTest`), because each watches chunk loads. No other registry line.

`GameTestInit`, comment `// F2.2: the stuck detector and its ladder.`

```java
        TEST_FUNCTIONS.register("ananimalheldforsixtyticksstartstheladder",
                () -> StuckGameTests::anAnimalHeldForSixtyTicksStartsTheLadder);
        TEST_FUNCTIONS.register("amemberwaitingbehindamatedoesnot",
                () -> StuckGameTests::aMemberWaitingBehindAMateDoesNot);
        TEST_FUNCTIONS.register("atriceratopsthatdrinksforthewholeclipwithawalktargettenblocksawayneverstartstheladder",
                () -> StuckGameTests::aTriceratopsThatDrinksForTheWholeClipWithAWalkTargetTenBlocksAwayNeverStartsTheLadder);
        TEST_FUNCTIONS.register("thesameanimalbehindablockitcannotpassstartsitatsixtycountedticks",
                () -> StuckGameTests::theSameAnimalBehindABlockItCannotPassStartsItAtSixtyCountedTicks);
        TEST_FUNCTIONS.register("astuckvelociraptorwithtwoequallanesnevertakesthecactuslane",
                () -> StuckGameTests::aStuckVelociraptorWithTwoEqualLanesNeverTakesTheCactusLane);
        TEST_FUNCTIONS.register("overtenepisodesitdoesnottakethesamelaneeverytime",
                () -> StuckGameTests::overTenEpisodesItDoesNotTakeTheSameLaneEveryTime);
        TEST_FUNCTIONS.register("astuckanimalreachesthesnaprungandcontinues",
                () -> StuckGameTests::aStuckAnimalReachesTheSnapRungAndContinues);
        TEST_FUNCTIONS.register("astuckraptorwithfreespotsonlyoutsideitsfencestaysinside",
                () -> StuckGameTests::aStuckRaptorWithFreeSpotsOnlyOutsideItsFenceStaysInside);
        TEST_FUNCTIONS.register("withonefreespotinsideitgoesthere",
                () -> StuckGameTests::withOneFreeSpotInsideItGoesThere);
        TEST_FUNCTIONS.register("ananimalthatstepturnsisnotstuck",
                () -> StuckGameTests::anAnimalThatStepTurnsIsNotStuck);
        TEST_FUNCTIONS.register("atriceratopsatitsslowestwalkisnotstuck",
                () -> StuckGameTests::aTriceratopsAtItsSlowestWalkIsNotStuck);
        // New in fix round 2:
        TEST_FUNCTIONS.register("aleadendstherunofastuckanimal",
                () -> StuckGameTests::aLeadEndsTheRunOfAStuckAnimal);
        TEST_FUNCTIONS.register("anewgoalendstherunofastuckanimal",
                () -> StuckGameTests::aNewGoalEndsTheRunOfAStuckAnimal);
        TEST_FUNCTIONS.register("arunbehindamateendsintime",
                () -> StuckGameTests::aRunBehindAMateEndsInTime);
        // New in fix round 1:
        TEST_FUNCTIONS.register("nosnapsetsasmallraptoroutsidealowsecurityfence",
                () -> StuckGameTests::noSnapSetsASmallRaptorOutsideALowSecurityFence);
        TEST_FUNCTIONS.register("nosnapsetsasmallraptoroutsideahighsecurityfence",
                () -> StuckGameTests::noSnapSetsASmallRaptorOutsideAHighSecurityFence);
        TEST_FUNCTIONS.register("atriceratopsthatstoppedbeforeitstargetstartsnoladder",
                () -> StuckGameTests::aTriceratopsThatStoppedBeforeItsTargetStartsNoLadder);
        TEST_FUNCTIONS.register("ananimalonaleadisnotstuck",
                () -> StuckGameTests::anAnimalOnALeadIsNotStuck);
        TEST_FUNCTIONS.register("awideanimalbetweentwofencesissetonthemiddleofablock",
                () -> StuckGameTests::aWideAnimalBetweenTwoFencesIsSetOnTheMiddleOfABlock);
```

`ModGameTestProvider`:

```java
            // The stuck detector and its ladder (F2.2), registered by GameTestInit. Each watches chunk loads.
            ownGrowthTest("ananimalheldforsixtyticksstartstheladder", 800),
            ownGrowthTest("amemberwaitingbehindamatedoesnot", 700),
            ownGrowthTest("atriceratopsthatdrinksforthewholeclipwithawalktargettenblocksawayneverstartstheladder", 400),
            ownGrowthTest("thesameanimalbehindablockitcannotpassstartsitatsixtycountedticks", 300),
            ownGrowthTest("astuckvelociraptorwithtwoequallanesnevertakesthecactuslane", 1200),
            ownGrowthTest("overtenepisodesitdoesnottakethesamelaneeverytime", 2600),
            ownGrowthTest("astuckanimalreachesthesnaprungandcontinues", 900),
            ownGrowthTest("astuckraptorwithfreespotsonlyoutsideitsfencestaysinside", 1200),
            ownGrowthTest("withonefreespotinsideitgoesthere", 1200),
            ownGrowthTest("ananimalthatstepturnsisnotstuck", 500),
            ownGrowthTest("atriceratopsatitsslowestwalkisnotstuck", 900),
            // New in fix round 2:
            ownGrowthTest("aleadendstherunofastuckanimal", 400),
            ownGrowthTest("anewgoalendstherunofastuckanimal", 400),
            ownGrowthTest("arunbehindamateendsintime", 500),
            // New in fix round 1:
            ownGrowthTest("nosnapsetsasmallraptoroutsidealowsecurityfence", 900),
            ownGrowthTest("nosnapsetsasmallraptoroutsideahighsecurityfence", 900),
            ownGrowthTest("atriceratopsthatstoppedbeforeitstargetstartsnoladder", 1800),
            ownGrowthTest("ananimalonaleadisnotstuck", 500),
            ownGrowthTest("awideanimalbetweentwofencesissetonthemiddleofablock", 900),
```

## Differences from the plan

1. **The needed way (agreed with the controller).** The plan asks 2 blocks in 60 ticks for each animal. A Triceratops and a Brachiosaurus that graze walk at the floor of 0.0279 blocks per tick, so they make 1.67 blocks: each graze walk would have started the ladder. Now the needed way is 2 blocks (`PROGRESS_BLOCKS`), at most half (`PACE_SHARE`) of what the wanted pace gives in the window, and never less than half of what the walk floor gives (0.84). A walk of 0.067 blocks per tick or more keeps the 2 blocks. The 60 ticks do not change. The pace is the last one above 0 that a path, the steering or rung 2 asked for, before the turn and the bend brake lower it. The rungs count with the same detector, so they have the same needed way. Tests: `aTriceratopsAndABrachiosaurusThatGrazeAreNotStuck`, `...ThatAreHeldWhileTheyGrazeAreStuckAtSixty`, GameTest `aTriceratopsAtItsSlowestWalkIsNotStuck`.
2. **What counts as trying (agreed).** The distance to a target counts over the ground. A path whose end is within 1 block, across and up or down, counts as finished. So a hunter at the foot of a pillar is not stuck.
3. **The cell that rung 1 avoids** is the next place of the path that the animal did not get to, or the next cell on the line to its goal. With its own cell each way out pays the same toll of 16, so the toll would change no path.
4. **A new path after rungs 2 and 3 (added).** The animal then stands elsewhere, and its old path would lead it straight back. When it still has a path in use, it asks the way to the same goal again, also round the held cell. One more search for each of these rungs. In the 60 ticks of rung 2 the path and the walk target stay, as the plan says.
5. **Rung 2 turns on the spot first** (it tells the turn gate that a danger is ahead), because only the straight line to the end of the run is tested. In a lane with no room to turn it backs out, as on a path.
6. **A run ends before a hazard;** it is not left out as a whole. A lane with a cactus on its 4th block has 3 steps, so it loses against an equal lane with none. It can still win when each other way is shorter, and the animal then stops before the cactus.
7. **The snap refuses more than the plan names** (a fence is stricter since fix round 1, see there):
   - a spot behind or over any solid block that is higher than a step up to the spot, for example a wall of full blocks. The key goes up to 4 blocks, and with such a reach a raptor would get out of a stone pen;
   - a spot in fire, on a cactus or in another block that paths avoid, and in water for an animal on land;
   - a spot outside the home of a lone lab hatchling;
   - the spot on which the animal stands already (within 0.1 blocks), else the snap would change nothing for ever.
8. **A passenger and an animal on a lead are never stuck** (the lead: ruled by the controller). The snap would take the one off its seat, and the other is held by no block.
9. **Episode logs.** For a herd member they show while the debug visuals of its herd are on, as the other `[herd debug]` lines. An animal with no herd has no such switch: its lines are at the debug level. The line for `ProgressMonitor` is written where the herd path is granted (`HerdMoveControl.fallbackRequested`), so it also comes for a far member that joins by a path.

## Values that are guesses

`PACE_SHARE` 0.5; `PATH_END_BLOCKS` 1; `RUN_END_BLOCKS` 0.5 (the walk of rung 2 ends there); `SAME_SPOT_BLOCKS` 0.1. All others are the plan's.

From the fix rounds: `NEW_GOAL_BLOCKS` 8 (a goal this far from the old one ends a run) is a guess; `MAX_RUN_TICKS` 120 is the controller's number; `REST_TICKS` 40 is one more than the longest pause of the library.

## Cost

- Each animal, every second tick: one look at its path and its walk target, no block read. Linear: 6, 10, 25 and 50 looks per tick for 12, 20, 50 and 100 animals, on average and at worst about double, because the looks are spread only by the tick in which an animal came.
- An animal that stays stuck: one step per 60 counted ticks. Rung 1: one path search, through the budget. Rung 2: at most 64 stand tests (cached 20 ticks in the herd). Rung 3: at most 9 columns of 5 or 6 blocks, and for each free top the blocks of the way to it; for a Brachiosaurus some 200 blocks for each top (an estimate, not measured).
- Worst case: all 100 stuck in the same tick. The searches wait for the budget (4 per tick, so 25 ticks); 100 times rung 2 is 6,400 stand tests in one tick. I did not spread that; it needs a herd that is held all at once.

## Fix round 1 (review round 1 and the first GameTest run)

**MUST FIX**
1. **Fences.** A fence, a wall, a closed gate, a post or a wire counts as a barrier from the bottom of its block up to the top of the way, with the thickness of its shape. So no snap goes under a wire, through a fence or over one, at each size and reach. A cut wire and an open gate have no shape and do not count. That is a little stricter than "its height and one block above".
2. **Arrived or resting.** The ladder keeps no goal any more. Each rung begins only while the animal has a walk target, a path or a steering point that it has not reached, and the new path goes to the goal of that tick. An animal has arrived when its goal is near, or when its last walk ended there (the library's own rule, or a path that reached its goal and was walked to its end); then both counts are 0. With no goal for 40 ticks (`REST_TICKS`, one more than the longest pause of the library between two walks) it rests, with the same effect. A stuck animal whose walk pauses keeps its rung for that time.
3. **A fence beside the body** is no hazard for the snap. The top of a fence stays refused, because the barrier of point 1 stands there.
4. **A lead** holds the animal like a seat does.

**The three failed GameTests**
- `abrachiosauruscalfstopsbesideitsparent`: finding 2, by my reading; the run must show it.
- `amemberwaitingbehindamatedoesnot`: a fault of the test. I took the open ends of the corridor for the cause and closed them. That was never proven, and the test failed again later with the same message: see "The scene with the mate".
- `atriceratopsatitsslowestwalkisnotstuck`: a fault of the test. The path of a wide body ends up to 1 block before its goal; the animal had arrived at x 15.7. The test asks for 1 block less.
- `stackedmembersseparate` (optional): an animal that steps away from its mates did count as one that tries. Now it waits (`overriding`). Whether that was the cause is open.

**Notes of the review:** the wait of 200 ticks after the last rung now holds also after a calm window, and no rung begins for a swimmer. On rung 2 a herd member does not pass through mates any more (`HerdMoveControl`). Not changed: rung 2 is not spread over ticks, and the log of a lone animal is at the debug level.

**Limit:** a held animal whose walks pause for more than 40 ticks begins at the first rung again. The library's own pause is shorter; a need walk that waits for a new scan can be longer.

**New tests:** GameTests `noSnapSetsASmallRaptorOutsideALowSecurityFence` and `...AHighSecurityFence` (posts and wires, power off and on, a hatchling and a small one), `aTriceratopsThatStoppedBeforeItsTargetStartsNoLadder`, `anAnimalOnALeadIsNotStuck`, `aWideAnimalBetweenTwoFencesIsSetOnTheMiddleOfABlock` (Triceratops and Tyrannosaurus). Unit tests in `SnapRungTest`: `aHighSpotBehindAFenceIsRefusedToo`, `aTopBesideTheMiddleOfItsBlockIsNotTaken`, `aSmallBodyIsNotSetOutUnderAThinFence`, `aSpotOverAFenceIsRefusedAtALongReach`, `theTopOfAFenceIsNotTaken`.

## Fix round 2 (re-review 1 and the second GameTest run)

- **A. No rung leads an animal through a fence.** Rung 2 tested only the end of each step, so it stepped over a wire. Now each step is refused when a fence, a wall, a closed gate, a post or a wire lies between its two places, by the same rule as the snap (`SnapRung.crossesFence`). The first rung had the same hole: the path search closes the cell of a wire, but not the cell where the animal stands, so from there a path leaves on both sides. The ladder now drops a path that crosses an electric fence. It keeps paths that jump a vanilla fence, because the plan allows those jumps.
- **B. A run ends** after 60 counted ticks, after 120 real ticks at the latest (`MAX_RUN_TICKS`), and at once with a lead, a seat, a swim, an act on purpose or a new goal. A goal counts as new when it lies 8 blocks or more from the one at the start of the run (`NEW_GOAL_BLOCKS`, **a guess**): prey and a place in the herd move all the time, and each small move would end the run.
- **C. The two electric fence tests** now look at both animals in every tick. Without power nothing holds them. With power the wire pushes them, so both are held until both have had the last rung.
- **D. `aTriceratopsThatStoppedBeforeItsTargetStartsNoLadder`** has 15 walks, each 2 ticks longer than the last, so some end just before the 2 blocks that set the counts to 0. It fails on the first version (tick 486).

**An animal that stands under a wire** gets no path, no run and no snap from the ladder, because nothing tells on which side it belongs. **An animal with all needs at zero** gets no new path through an electric fence from the ladder; its own path to break the fence stays.

**Cost:** one check of the new path per episode, over all its places. Not measured.

**New tests:** GameTests `aLeadEndsTheRunOfAStuckAnimal`, `aNewGoalEndsTheRunOfAStuckAnimal`, `aRunBehindAMateEndsInTime`; unit tests `aMoveUnderAThinFenceCrossesIt`, `eachStepBeginsWhereTheLastOneEnded`. No test of its own: a seat and a swim that end a run.

**Line of Task 18:** in the worktree `waitsBehindMate` reads `this.guard.blocker() != null`. The tree for group 3 (`t16/tree4` in the scratch folder) keeps `>= 0`. All my other files are the same in both.

## Checked

- Fix round 2 compiles with javac 25 (main and tests) on the group 3 tree of the controller, with `HerdMoveControl` as it was after fix round 1 (it belongs to Task 18 now). The 33 unit tests pass there.
- **Mutation check of the unit tests:** 12 rules of round 1 broken one at a time in scratch copies, each caught. For the fence rule: no fence test, and the plain shape, each caught. A barrier of 1.5 blocks was caught in round 1 and not run again. A run that forgets the last step: caught.
- `ArchitectureTest` passed with an unchanged store after fix round 1. **Not run again** since `StuckLadder` names `registry.BlockInit`; the package named that class before (`BlockReads`), so it is no new pair.
- `MoveOperationTest` and `TurnGateTest` passed with the first version.
- google-java-format changes nothing in the new files. `HerdMoveControl` keeps its older layout.
- Not run by me: GameTests, Checkstyle, a server.

## GameTest runs of fix round 2 (the controller, Fabric)

- **Fixed tree:** the 19 tests of this task, both hunters at the pillar, the Brachiosaurus calf and `stackedmembersseparate` pass.
- **Broken tree** (`StuckLadder` and `SnapRung` of the first version): the 8 tests of the two fix rounds fail, as they must. The two electric fence tests fail there on tick 84, on the path of the first rung. So in the game they prove the path. The run under a wire and the snap under a wire are proved by the unit tests, and the snap also by the broken version of round 1 (set at x 14.5).

## A hole of the electric fence that needs no ladder

5 probe tests in the broken tree, with a Velociraptor hatchling, its ladder off, and its goal 5 blocks outside. They are in no tree that is committed.

| Where it starts | Fence | Result |
| --- | --- | --- |
| In the block of the wire, inner side | low security, no power | walks out under the wire within 6 ticks |
| The same | high security, no power | the same |
| The same | low security, with power | the same; the test made it invulnerable |
| In the middle of a pen 5 blocks wide | low and high security, no power | stays inside for 300 ticks; it comes to 1.45 blocks from the wire |

So a path never leads into the block of a wire, but an animal that is in it already gets a path out on either side: when the block where the animal stands and those under the corners of its body are all closed, vanilla's search starts in that block all the same (`WalkNodeEvaluator.getStart`). How an animal gets into that block in play (a push, a birth, a fence set around it) was not tested. The hole looks older than this package: before F2.2 (8d4a28ec) the wire was closed in the same way and the start came from the same vanilla method. That is read in the code; the probes ran only on the code of this package.

## The scene with the mate (group 3, 2026-12-24)

`amemberwaitingbehindamatedoesnot` failed in the run of the whole group 3 ("was NONE on tick 702") and passed alone. **The ladder is right, the scene was wrong.** The dominance of both animals is rolled, so either can lead. When the mate leads and goes away, the walker becomes the leader, and `HerdLeading.settleLeaderChange` drops the walk target and the path of a new leader one tick later. The scene had set the goal in the tick before that. So the animal stood with no goal, and then it is not stuck.

Proof (Fabric, 4 tests with the leader fixed): the old scene fails when the mate leads, with the same message on the same tick, and passes when the walker leads. The new scene passes in both cases.

Fix: the scene sets the goal 2 ticks after the mate is gone. No line of the mod changes. The file is `t16/g3fix/common/src/main/java/net/dumbcode/projectnublar/gametest/StuckGameTests.java` in the scratch folder; **the worktree does not have it yet**.

## Open

- For the lead: the hole above. This task does not change the path search.
- The whole GameTest suite and NeoForge.
- The test of D has little margin (note of re-review 2): only a few of its 15 walks can show the old fault. It did fail on the first version.
