# Task 17 of F2.2: fence reports and new paths (builder's report)

Status: done. The worktree equals tree18 for the files of this task. tree18 passes 35 of 35 (my 30, the bank test, 3 of Task 13, the always-on one), and the review has no open finding. **Open:** the wide run `re_path` (204 tests of other tasks) was green on tree14s2 and has no log on tree18. Since then `StraightWay`, `PathFollow`, `PathReplan`, `FenceAwareNavigation` and `DoorAim` changed.

**In game (what it is built to do):** cut the wires in front of a raptor that walks round a fence, and it comes through the gap. Switch the power off, and an animal that can jump the fence does it, also when it is on its way round already. Close a way across the route of a herd, and only the members whose own way leads past it pick a new path. The change itself costs no search, so the game does not hitch.

## What changed

| File | Change |
| --- | --- |
| `W/FenceReports.java` (new) | Collects the changed places per level; gives them to its listeners once, at the end of the level's tick. `report`, `listen`, `areWaiting` |
| `P/RouteCorridor.java` (new) | Pure: is a changed block beside the rest of the way? One box per 8 segments. It holds the mark |
| `P/PathReplan.java` (new, allowed by the controller) | The mark, the ask, the waits of 20 and 40 ticks, the wait after a path that was given up, the set of animals that walk |
| `P/PathSearch.java` | The gates of the herd before the gate of the level (hook of Task 20). A refused request keeps its gates and leaves exactly those lines. A request whose walk target is gone leaves its line in the next tick. The lines of "Fix round 2" of Task 14 |
| `P/FenceAwareNavigation.java` | `shouldRecomputePath` marks and answers no; `recomputePath` only marks; `requestReplacement`; `isInProgress` is false while the animal waits after it gave its path up. The lines of "Fix round 2" of Task 14 |
| `P/PathFollow.java`, `P/StraightWay.java` | Calls only: a given-up jump calls `giveUpPath`, a straight way that is no longer free marks the path (two places), or gives it up when the danger lies right before the body. `StraightWay` also looks along a path in doubt (point 12) |
| `P/DoorAim.java` | `isOpenAt`: an open door at a place of the path does not stop the body |
| `L/SearchControl.java` | `requestReplacement()` |
| `Connection` | A wire that is cut or repaired reports its whole run. It keeps its block entity in place of a callback. A wire that is loaded or copied reports nothing |
| `BlockEntityElectricFenceBase` | A new whole wire reports its run. A block that goes with whole wires in it reports their runs |
| `BlockEntityElectricFencePole` | Power on or off goes through every row of the post and reports each run that has power by this post alone. It loads no chunk any more when the other end of a run lies in land that is not loaded (a bug of before) |
| `ElectricFencePostBlock` | A post that is placed or removed reports its blocks |
| `G/ReplanGameTests.java` (new) | 30 GameTests |
| `G/WaterPathGameTests`, `G/PathSearchGameTests`, `G/HerdBudgetGameTests` | One call each: `recomputePath()` is `requestReplacement()` now, because the first one only marks. No check changed. In `PathSearchGameTests` also the scene of the bank test (below) |
| `RouteCorridorTest`, `PathReplanTest` (new) | 11 and 4 unit tests |

Not changed: `BlockEntityElectricFence` (its cuts go through `Connection.setBrokenSilently`, which reports), `BlockConnectableBase` (the same), `WireSpoolRepair`. No unit test was removed. No language, tag, registry or config line.

## Differences from the plan

1. **An animal that gave its jump up keeps the old path object while its search is refused.** The plan says "waits with no path and asks again in each tick". With no path the library ends the walk in the same tick and erases the walk target (`MoveToWalkTarget.shouldKeepRunning`, 2.0.3), so nobody would ask again. Built: the path stays, nobody walks it, `isDone()` and `isInProgress()` are both false, and the animal stands. For the readers of the path: the move control, the speed step, the stamina and the herd steering read `isInProgress()`, so they see an animal that does not walk, and a follower may steer meanwhile. The stuck ladder still counts the wait, and after 60 counted ticks it helps. Test: `aRaptorThatGivesItsJumpUpStandsAndAsksInEachTickUntilItGetsItsNewPath`. Allowed by the controller.
2. **20 ticks between two new plans of one animal** (vanilla's own gap, "more than 20"). The first change is answered at the next tick. Without it a piston clock beside a road would cost one search per animal and tick. A given-up jump passes the gap. Tests: `afterANewPathTheNextOneWaitsTwentyOneTicks` and the one of point 1. Allowed by the controller.
3. **A wire block that a command or an explosion takes reports its runs** (`preRemoveSideEffects`). Tests: `aWireBlockTakenByACommandReportsItsRun`, `wireBlocksTakenByACommandBeforeARaptorThatWalksRoundAFenceLetItThroughWithinFortyTicks`. Allowed by the controller.
4. **The set of walking animals and the mark lie in `PathReplan`**, not in `PathSearch`, which would pass 1,000 lines. Allowed by the controller.
5. **While reports wait, a marked path waits one tick more.** A cut that takes the block with it is told twice: by the game at once, by the report at the end of the tick. An animal that asked in between was marked again and searched a second time 21 ticks later (seen in the first run). It waits once only, so steady reports cannot hold it back.
6. **The new path goes to the goal of the path in use.** Vanilla plans to the goal of its last search, and an animal can have looked for a way elsewhere since then (`PathAsk` with `mustReach`, the leader at water). Test: `aSearchToAnotherPlaceDoesNotChangeTheGoalOfTheNewPath`.
7. **A walk to a new goal takes the place of the new path to the old one** in the line. Test: `aWalkToANewGoalTakesThePlaceOfTheNewPathToTheOldOne`.
8. **A mark inside the 40 ticks is kept** and asked when they are over. The design text says that only a later change starts another search; then a gap that opens in these 40 ticks would never be seen.
9. **A straight way that leads into a danger right before the body** (Task 13, `StraightWay.planAgain`, at most every 5 ticks) gives its path up like a failed jump: it asks past the waits, through all gates, takes also a path that ends before the goal, and stands while the search is refused. Before, a runner whose search was refused ran on along the old path into the lava. Test: `aRunnerStandsBeforeLavaUntilItsSearchRuns`. Ordered by the controller.
10. **A post that runs empty or fills reports a run only when the post at its other end is empty.** Else the power of the run did not change, and some posts of a long fence do this all the time. Test: `aPostThatRunsEmptyBetweenFedPostsReportsNothing`. Ordered by the controller.
11. **The removal of a post loads no chunk any more** (`breakRunForRemovedEndpoint`, an old bug). Wires that lie in land that is not loaded stay whole then, with no post at one end. A command or an explosion at the edge of the loaded land can do it. No test. Ordered by the controller.
12. **On a path in doubt the animal stops before a block that lies right before it.** A path is in doubt when a change marked it and it has no answer yet, or when the last search found no way round. The plan only says that the old path is walked meanwhile. Then the animal ran against a gate that had closed (seen in tree10, `aClosedGateChangesNothingAndStaysClosed`), and a runner whose search was refused went on to the lava when it had seen it a little early (failed once, `t17n`). Built: on such a path, and only there, the animal looks at the blocks from place to place, as far as its body needs to stop, in each tick, and gives the path up as in point 9. Only a block in the box of the body, lava, fire or missing ground stops it: an open gate or door, a stream and honey do not. After a give-up it walks 5 ticks on its new path before it may give up again. Tests: the one above, `aRunnerThatSeesLavaAheadStandsBeforeItUntilItsSearchRuns`, `aPathInDoubtLeadsThroughAnOpenDoubleGateWithNoStop` `aPathInDoubtLeadsATyrannosaurusAcrossAStreamWithNoStop` and the two with a ditch.

## Decided here (asked for by the review of Task 20)

- **A new plan of a fallback path younger than 60 ticks waits until the 60 ticks are over.** The task text says "through every gate of the animal". The member walks on along the old path until then. Test: `aNewPlanOfAFallbackPathWaitsForTheSixtyTicksOfItsMember`. In game a follower on such a path can meet the new fence before it gets its new path; the guard then ends the path as today. If the lead wants it faster, the new plan could skip the fallback gate and pass only the large gate and the level: one line in `PathSearch.gates`.

## Values

8 blocks (`ai.path.invalidate_range_blocks`, plan), 8 segments per box (plan), 40 ticks (plan), more than 20 ticks (vanilla). No new guess. Heights count from floor to floor: a block on the floor beside the way lies at the height of the way, so "8 blocks beside" is exact.

## Costs

| Cost | 12 | 20 | 50 | 100 | Grows |
| --- | --- | --- | --- | --- | --- |
| A changed block with a new shape, box tests (paths of 64 places) | 96 | 160 | 400 | 800 | linear in walking animals; average is far less, because a marked path tests nothing. Worst case 8 more segment tests per animal |
| The corridor of a path | 1 per path at its first change nearby, none before | same | same | same | number of places; 3 + 6/8 numbers per place |
| A report of a run of 15 blocks and 3 rows, box tests | 12 | 20 | 50 | 100 | one box round all places of the tick per animal; 45 times the first line only for the animals whose way passes that box, and each stops at its first hit |
| New paths after one change | at most 1 per animal, and at most 4 per tick and level | same | same | same | linear; the last of 100 has it after 25 ticks |
| A long fence with too little power | a real change of a run can come many times in a minute, and each marks the paths beside it | | | | at most 1 new path per animal in 21 ticks, held by the gates |
| Animals on a path in doubt (point 12), block reads per tick, walk / run (calculated by the reviewer) | | Gallimimus 320 / 700, Tyrannosaurus 1,200 / 3,720, Brachiosaurus 1,680 / 3,420 | | Gallimimus 1,600 / 3,500, Tyrannosaurus 6,000 / 18,600, Brachiosaurus 8,400 / 17,100 | linear in the animals that walk on a path of their own; no search; it ends with the doubt |
| Per tick with no change | one field test per navigation, one map look-up per level | same | same | same | constant |

## A loose scene of Task 14 (`aRefusedBankSearchClosesNoBank`)

The test came and went (failed in `t17h`, passed in `t17j`). `t17e1` shows two banks: its own, and the floor of the arena beside it, 32 blocks away. Arenas stand 5 and 6 blocks apart, and the 8 rays that look for a bank go 32 blocks far and through walls. No code is wrong: a second ask in one tick is refused, runs in the next tick and wastes no search. Changed by order of the controller: the bank is 18 blocks away and the environment sets the radius to 18, so no ray gets to another arena. The question and the counts are the same.

The same can hit three more tests of `SwimEffortGameTests`, not changed: `aTiredSwimmerGetsToABankTwentyFiveBlocksAway` (counts one run; three wrong banks would end the run), and `afterAFailedSearchAThirstySwimmerMayWalkToItsWater` and `inALakeWithNoBankItKeepsItsGoalAndSearchesOncePer200Ticks` (exact counts in a tank with no bank; blocks 1 or 2 high that a test beside them left would be one).

## Runs (Fabric, run by the controller; logs in `/tmp/claude-0/s/710832795560/scratchpad/fast/`)

| Tree | Tests | Result | Log |
| --- | --- | --- | --- |
| tree13 | my 25 | all pass | `t17i` |
| tree13 | 204 of Tasks 6, 7, 13, 14, 16 and 20 (`re_path`) | all pass | `t17j` |
| tree13m1: cut, repaired and removed wires not reported, only the base row of a post reported, no waits, no hold of a given-up path, the open ask stays in the line | my 25 | 16 fail | `t17tree13m1` |
| tree13m2: reports mark nothing, a load reports, the search runs in the block change, no gates of the herd, a range 5 times as wide | my 25 | 12 fail | `t17tree13m2` |
| tree13m3: each blink of a post reported, a straight way before a danger only marks, no stop before a block | my 25 and 4 of Task 13 | exactly the 5 named fail | `t17tree13m3` |
| tree14s2 (tree13, the two power scenes with no generator block, the bank scene of Task 14) | my 25 and the bank test | all pass | `t17p` |
| tree14s2 | `re_path`, 204 | all pass | `t17q` |
| tree14m4: no report and no mark by a block change | the 4 that no copy above had proved | 3 fail; `aPostRemoved...` passed, so its scene was changed | `t17m4` |
| tree16 (on a path in doubt the animal stops before a block) | 5 tests with lava, fire and the gate | all pass, 4 runs | `t17l1` to `t17l4` |
| tree16m4: as tree14m4 | the same 4 | all 4 fail | `t17t16m4` |
| tree16m5: a marked path is not in doubt, and only the way to the next place is looked at | the same 5 as tree16 | the lava farther ahead fails, as it must | `t17t16m5` |
| tree17 (only a block, lava, fire or missing ground stops it) | my 28, the bank test, 3 of Task 13 | all pass | `t17a17` |
| tree17m6: the strict test of the straight way in its place | 7 tests | exactly the gate and the stream fail | `t17m6` |
| tree18 (a hole 1 block wide too): the state of the worktree | my 30, the bank test, 3 of Task 13 | all pass | `t17a18` |
| tree18m7: the look of tree17 | the 2 ditch tests | both fail, "it fell in" | `t17m7` |

Which broken copy turns each test red (m1 to m3 are of tree13 and ran the first 25; m4 to m7 ran only the tests of their fault):

| Test | Red in |
| --- | --- |
| `aTrapdoorTurnedOnTheRouteMarksItAndAFlowerPlacedOnItDoesNot` | m4 |
| `theBlockChangeItselfStartsNoSearch` | m2 |
| `tenChangesInOneTickGiveOneReportPerAnimal` | m1, m2 |
| `afterANewPathTheNextOneWaitsTwentyOneTicks` | m1, m2 |
| `aFailedReplacementKeepsTheOldPathAndAsksNoSecondOneForFortyTicks` | m1, m2 |
| `aSearchToAnotherPlaceDoesNotChangeTheGoalOfTheNewPath` | m1 |
| `aWalkToANewGoalTakesThePlaceOfTheNewPathToTheOldOne` | m1, m2 |
| `aCowStillRecomputesAsInVanilla` | none: it guards vanilla animals, and no line of this task can break it |
| `cutTheWiresInFrontOfARaptorThatWalksRoundAFenceAndItComesThroughWithinFortyTicks` | m1, m2 |
| `aPostRemovedInFrontOfARaptorThatWalksRoundAFenceLetsItThroughWithinFortyTicks` | m4 (tree16m4) |
| `wireBlocksTakenByACommandBeforeARaptorThatWalksRoundAFenceLetItThroughWithinFortyTicks` | m1, m2 |
| `withThePowerOffARaptorAtALowFenceWithATakeOffStepJumpsItWithinFortyTicks` | m2, m4 |
| `withThePowerOffAnIntactFenceThatIsTooHighStaysClosedAndTheRaptorStays` | m4 |
| `aPowerChangeReportsEachWireOfTheRun` | m1 |
| `aWireCutBetweenTwoPolesThatKeepTheirEnergyReportsTheRun` | m1 |
| `aWireBlockTakenByACommandReportsItsRun` | m1 |
| `aFenceThatIsStrungAndAPostThatIsRemovedReportEachOfTheirBlocks` | m1 |
| `aLoadOfAFenceReportsNothing` | m2 |
| `aFencePostThatIsSavedAtItsUnloadLoadsNoChunk` | m1 |
| `aThirtyBlockFenceRowAcrossAHerdRouteGivesOneReplacementPathToEachMemberThatPassesWithinEightBlocksAndNoneToTheOthers` | m2 |
| `aNewPlanOfAFallbackPathWaitsForTheSixtyTicksOfItsMember` | m2 |
| `aWalkThatEndsWhileItsSearchWaitsHoldsNoPlaceOfItsHerd` | m1, m2 |
| `aRaptorThatGivesItsJumpUpStandsAndAsksInEachTickUntilItGetsItsNewPath` | m1 |
| `aPostThatRunsEmptyBetweenFedPostsReportsNothing` | m1, m3 |
| `aRunnerStandsBeforeLavaUntilItsSearchRuns` | m1, m3 |
| `aRunnerThatSeesLavaAheadStandsBeforeItUntilItsSearchRuns` | m5 |
| `aDitchThatOpensBeforeARaptorInDoubtStopsIt` | m7 |
| `aDitchThatOpensFartherAheadOfARaptorInDoubtStopsIt` | m7 |
| `aPathInDoubtLeadsThroughAnOpenDoubleGateWithNoStop` | m6 |
| `aPathInDoubtLeadsATyrannosaurusAcrossAStreamWithNoStop` | m6 |

The two tests with the power off were changed after m1 to m3: their generator was a block near the way, and its removal marked the path itself, so they did not prove the power report.

Unit tests on tree18: `RouteCorridorTest` 11, `PathReplanTest` 4, with `FenceAwareNavigationTest`, `StraightWayTest`, `DoorAimTest` and `PathAskTest` 42 of 42; `ArchitectureTest` 3 of 3, store unchanged.

## For other tasks

- **Task 22:** `FenceReports.listen((level, places) -> ...)` in a static initialiser. The places come at the end of the level's tick, each once, in the order of the reports, also places that are not loaded. A block whose shape changed (a wire block that goes) is told by the game too.
- **F3.1 to F3.3:** call `FenceReports.report(level, pos)` where a wire or its power changes.
- **Backlog, for the owner of fences:** wires that stay whole with no post, after a post went at the edge of the loaded land (point 11), could be cut when their chunk loads. Not in this task's text.

## GameTest lines (for Task 20)

`GameTestInit`:
```java
        // F2.2: a changed block or fence gives the animals whose way it touches a new path.
        TEST_FUNCTIONS.register("atrapdoorturnedontheroutemarksitandaflowerplacedonitdoesnot",
                () -> ReplanGameTests::aTrapdoorTurnedOnTheRouteMarksItAndAFlowerPlacedOnItDoesNot);
        TEST_FUNCTIONS.register("theblockchangeitselfstartsnosearch",
                () -> ReplanGameTests::theBlockChangeItselfStartsNoSearch);
        TEST_FUNCTIONS.register("tenchangesinonetickgiveonereportperanimal",
                () -> ReplanGameTests::tenChangesInOneTickGiveOneReportPerAnimal);
        TEST_FUNCTIONS.register("afteranewpaththenextonewaitstwentyoneticks",
                () -> ReplanGameTests::afterANewPathTheNextOneWaitsTwentyOneTicks);
        TEST_FUNCTIONS.register("afailedreplacementkeepstheoldpathandasksnosecondoneforfortyticks",
                () -> ReplanGameTests::aFailedReplacementKeepsTheOldPathAndAsksNoSecondOneForFortyTicks);
        TEST_FUNCTIONS.register("asearchtoanotherplacedoesnotchangethegoalofthenewpath",
                () -> ReplanGameTests::aSearchToAnotherPlaceDoesNotChangeTheGoalOfTheNewPath);
        TEST_FUNCTIONS.register("awalktoanewgoaltakestheplaceofthenewpathtotheoldone",
                () -> ReplanGameTests::aWalkToANewGoalTakesThePlaceOfTheNewPathToTheOldOne);
        TEST_FUNCTIONS.register("acowstillrecomputesasinvanilla",
                () -> ReplanGameTests::aCowStillRecomputesAsInVanilla);
        TEST_FUNCTIONS.register("cutthewiresinfrontofaraptorthatwalksroundafenceanditcomesthroughwithinfortyticks",
                () -> ReplanGameTests::cutTheWiresInFrontOfARaptorThatWalksRoundAFenceAndItComesThroughWithinFortyTicks);
        TEST_FUNCTIONS.register("apostremovedinfrontofaraptorthatwalksroundafenceletsitthroughwithinfortyticks",
                () -> ReplanGameTests::aPostRemovedInFrontOfARaptorThatWalksRoundAFenceLetsItThroughWithinFortyTicks);
        TEST_FUNCTIONS.register("wireblockstakenbyacommandbeforearaptorthatwalksroundafenceletitthroughwithinfortyticks",
                () -> ReplanGameTests::wireBlocksTakenByACommandBeforeARaptorThatWalksRoundAFenceLetItThroughWithinFortyTicks);
        TEST_FUNCTIONS.register("withthepoweroffaraptoratalowfencewithatakeoffstepjumpsitwithinfortyticks",
                () -> ReplanGameTests::withThePowerOffARaptorAtALowFenceWithATakeOffStepJumpsItWithinFortyTicks);
        TEST_FUNCTIONS.register("withthepoweroffanintactfencethatistoohighstaysclosedandtheraptorstays",
                () -> ReplanGameTests::withThePowerOffAnIntactFenceThatIsTooHighStaysClosedAndTheRaptorStays);
        TEST_FUNCTIONS.register("apowerchangereportseachwireoftherun",
                () -> ReplanGameTests::aPowerChangeReportsEachWireOfTheRun);
        TEST_FUNCTIONS.register("apostthatrunsemptybetweenfedpostsreportsnothing",
                () -> ReplanGameTests::aPostThatRunsEmptyBetweenFedPostsReportsNothing);
        TEST_FUNCTIONS.register("awirecutbetweentwopolesthatkeeptheirenergyreportstherun",
                () -> ReplanGameTests::aWireCutBetweenTwoPolesThatKeepTheirEnergyReportsTheRun);
        TEST_FUNCTIONS.register("awireblocktakenbyacommandreportsitsrun",
                () -> ReplanGameTests::aWireBlockTakenByACommandReportsItsRun);
        TEST_FUNCTIONS.register("afencethatisstrungandapostthatisremovedreporteachoftheirblocks",
                () -> ReplanGameTests::aFenceThatIsStrungAndAPostThatIsRemovedReportEachOfTheirBlocks);
        TEST_FUNCTIONS.register("aloadofafencereportsnothing",
                () -> ReplanGameTests::aLoadOfAFenceReportsNothing);
        TEST_FUNCTIONS.register("afencepostthatissavedatitsunloadloadsnochunk",
                () -> ReplanGameTests::aFencePostThatIsSavedAtItsUnloadLoadsNoChunk);
        TEST_FUNCTIONS.register("athirtyblockfencerowacrossaherdroutegivesonereplacementpathtoeachmemberthatpasseswithineightblocksandnonetotheothers",
                () -> ReplanGameTests::aThirtyBlockFenceRowAcrossAHerdRouteGivesOneReplacementPathToEachMemberThatPassesWithinEightBlocksAndNoneToTheOthers);
        TEST_FUNCTIONS.register("anewplanofafallbackpathwaitsforthesixtyticksofitsmember",
                () -> ReplanGameTests::aNewPlanOfAFallbackPathWaitsForTheSixtyTicksOfItsMember);
        TEST_FUNCTIONS.register("awalkthatendswhileitssearchwaitsholdsnoplaceofitsherd",
                () -> ReplanGameTests::aWalkThatEndsWhileItsSearchWaitsHoldsNoPlaceOfItsHerd);
        TEST_FUNCTIONS.register("araptorthatgivesitsjumpupstandsandasksineachtickuntilitgetsitsnewpath",
                () -> ReplanGameTests::aRaptorThatGivesItsJumpUpStandsAndAsksInEachTickUntilItGetsItsNewPath);
        TEST_FUNCTIONS.register("apathindoubtleadsthroughanopendoublegatewithnostop",
                () -> ReplanGameTests::aPathInDoubtLeadsThroughAnOpenDoubleGateWithNoStop);
        TEST_FUNCTIONS.register("apathindoubtleadsatyrannosaurusacrossastreamwithnostop",
                () -> ReplanGameTests::aPathInDoubtLeadsATyrannosaurusAcrossAStreamWithNoStop);
        TEST_FUNCTIONS.register("aditchthatopensbeforearaptorindoubtstopsit",
                () -> ReplanGameTests::aDitchThatOpensBeforeARaptorInDoubtStopsIt);
        TEST_FUNCTIONS.register("aditchthatopensfartheraheadofaraptorindoubtstopsit",
                () -> ReplanGameTests::aDitchThatOpensFartherAheadOfARaptorInDoubtStopsIt);
        TEST_FUNCTIONS.register("arunnerstandsbeforelavauntilitssearchruns",
                () -> ReplanGameTests::aRunnerStandsBeforeLavaUntilItsSearchRuns);
        TEST_FUNCTIONS.register("arunnerthatseeslavaaheadstandsbeforeituntilitssearchruns",
                () -> ReplanGameTests::aRunnerThatSeesLavaAheadStandsBeforeItUntilItsSearchRuns);
```

`ModGameTestProvider`, `TESTS`:
```java
            // New paths after a change, and the reports of a fence (F2.2), registered by GameTestInit.
            ownGrowthTest("atrapdoorturnedontheroutemarksitandaflowerplacedonitdoesnot", 200),
            ownGrowthTest("theblockchangeitselfstartsnosearch", 200),
            ownGrowthTest("tenchangesinonetickgiveonereportperanimal", 200),
            ownGrowthTest("afteranewpaththenextonewaitstwentyoneticks", 200),
            trackTest("afailedreplacementkeepstheoldpathandasksnosecondoneforfortyticks", 200),
            ownGrowthTest("asearchtoanotherplacedoesnotchangethegoalofthenewpath", 200),
            ownGrowthTest("awalktoanewgoaltakestheplaceofthenewpathtotheoldone", 200),
            ownGrowthTest("acowstillrecomputesasinvanilla", 200),
            ownGrowthTest("cutthewiresinfrontofaraptorthatwalksroundafenceanditcomesthroughwithinfortyticks", 300),
            ownGrowthTest("apostremovedinfrontofaraptorthatwalksroundafenceletsitthroughwithinfortyticks", 300),
            ownGrowthTest("wireblockstakenbyacommandbeforearaptorthatwalksroundafenceletitthroughwithinfortyticks", 300),
            ownGrowthTest("withthepoweroffaraptoratalowfencewithatakeoffstepjumpsitwithinfortyticks", 500),
            ownGrowthTest("withthepoweroffanintactfencethatistoohighstaysclosedandtheraptorstays", 500),
            ownGrowthTest("apowerchangereportseachwireoftherun", 200),
            ownGrowthTest("apostthatrunsemptybetweenfedpostsreportsnothing", 200),
            ownGrowthTest("awirecutbetweentwopolesthatkeeptheirenergyreportstherun", 200),
            ownGrowthTest("awireblocktakenbyacommandreportsitsrun", 200),
            ownGrowthTest("afencethatisstrungandapostthatisremovedreporteachoftheirblocks", 200),
            ownGrowthTest("aloadofafencereportsnothing", 200),
            ownGrowthTest("afencepostthatissavedatitsunloadloadsnochunk", 200),
            trackTest("athirtyblockfencerowacrossaherdroutegivesonereplacementpathtoeachmemberthatpasseswithineightblocksandnonetotheothers", 700),
            trackTest("anewplanofafallbackpathwaitsforthesixtyticksofitsmember", 200),
            trackTest("awalkthatendswhileitssearchwaitsholdsnoplaceofitsherd", 200),
            ownGrowthTest("araptorthatgivesitsjumpupstandsandasksineachtickuntilitgetsitsnewpath", 600),
            ownGrowthTest("apathindoubtleadsthroughanopendoublegatewithnostop", 300),
            ownGrowthTest("apathindoubtleadsatyrannosaurusacrossastreamwithnostop", 300),
            ownGrowthTest("aditchthatopensbeforearaptorindoubtstopsit", 300),
            ownGrowthTest("aditchthatopensfartheraheadofaraptorindoubtstopsit", 300),
            ownGrowthTest("arunnerstandsbeforelavauntilitssearchruns", 300),
            ownGrowthTest("arunnerthatseeslavaaheadstandsbeforeituntilitssearchruns", 300),
```

`ModGameTestProvider`, `SERVER_CONFIG_ENVIRONMENTS`:
```java
                    Map.entry(environment("athirtyblockfencerowacrossaherdroutegivesonereplacementpathtoeachmemberthatpasseswithineightblocksandnonetotheothers"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("araptorthatgivesitsjumpupstandsandasksineachtickuntilitgetsitsnewpath"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("apathindoubtleadsthroughanopendoublegatewithnostop"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("apathindoubtleadsatyrannosaurusacrossastreamwithnostop"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("aditchthatopensbeforearaptorindoubtstopsit"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("aditchthatopensfartheraheadofaraptorindoubtstopsit"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("arunnerstandsbeforelavauntilitssearchruns"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("arunnerthatseeslavaaheadstandsbeforeituntilitssearchruns"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("afteranewpaththenextonewaitstwentyoneticks"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("awalktoanewgoaltakestheplaceofthenewpathtotheoldone"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("tenchangesinonetickgiveonereportperanimal"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
```

`ModGameTestProvider`, for `arefusedbanksearchclosesnobank` (Task 14's test, scene changed here): take its entry out of `SERVER_CONFIG_ENVIRONMENTS`, and in `environmentFor`, before the look into that map:
```java
        if (OWN_BANK_ONLY.equals(key)) {
            return new TestEnvironmentDefinition.AllOf(
                    new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4"),
                    new ServerConfigTestEnvironment("water.bank_search_radius", "18"));
        }
```
with the constant:
```java
    /** Its swimmer looks 18 blocks far for a bank, so it finds none in the arena beside its own. */
    private static final ResourceKey<TestEnvironmentDefinition<?>> OWN_BANK_ONLY =
            environment("arefusedbanksearchclosesnobank");
```
