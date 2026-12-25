# Brief of Task 14 of F2.2, Herd travel (Project Nublar)

You are the builder of ONE task. Worktree: /home/user/Project-Nublar/.claude/worktrees/f2.2 (branch m1/f2.2). Work only there. Other builders of the same group work in the same worktree at the same time, on other files: never touch a file that your task does not list, and expect that a name of another task does not exist yet (write against "Shared names").

First read, in this order: `AGENTS.md`, `CLAUDE.md`, `docs/java-best-practices.md`. Then this brief to its end. The plan itself is `docs/superpowers/plans/2026-12-23-f2.2-herd-travel.md` (read other parts of it when your task points there).

- Run `graphify query "<question>"` before your first code search; confirm its answers in the files.
- Vanilla sources: `common/build/moddev/artifacts/vanilla-26.2-1-sources.jar` (unzip single files into your scratch folder /tmp/claude-0/s/710832795560/scratchpad/t14/). NeoForge, GeckoLib and SmartBrainLib jars lie under ~/.gradle/caches. Check a member there before you use it. There is no minecraft-modding MCP server here.
- No Gradle, no commit, no `git stash`, no `git checkout` or `git restore` of any file, no push. The controller compiles after the group and sends you each failure. So read your own code twice for compile errors, imports and unused imports.
- Tests first, then the code. A test must fail when its feature is broken.
- A line of the task that you cannot build as written: stop and report NEEDS_CONTEXT with a proposal. Never drop or narrow it in silence.
- Report to `.superpowers/sdd/2026-12-23-f2.2-herd-travel/task-14-report.md` as "Global constraints", point "Report", says. Your last message: at most 15 lines: done or NEEDS_CONTEXT, the files, and what the owner of a shared file must add.

# State of the code after groups 1 and 2 (the controller; newer than the line numbers of the plan)

- All file:line values of the plan are from before group 1. Find the code by its name. `HerdMoveControl` is split into `BodyOperations`, `HerdSteering`, `CrowdRelief`, `TightGround`, `BodyGuard`; `DinoGroup` into `HerdRoster`, `JourneyState`, `GrazeSpots`, `Band`; `BodyFit` into `BlockReads`, `PathProbe`, `NodeSupport`; `FenceAwareNavigation` into `PathSearch`, `PathFollow`. The old classes keep their public and package-private methods and pass the calls on.
- Boxes: `getBbWidth()`, `getBbHeight()`, `getBoundingBox()` are the low movement box now. `Dinosaur.bodyBox()`, `adultBodyBox()`, `bodyBoxInWorld()` are the F2.1 box (hits, clicks, carcass, experience, room, roof tests in water, eating reach). `Dinosaur.bodySpine()` gives reaches and trunk.
- Hits and clicks on the parts go to the animal through `BodyHits`, `PartEntity`, `DinosaurPart`. `DinosaurRenderer` is never edited by F2.2 (the lead).
- SmartBrainLib ticks the brain AFTER `customServerAiStep` (so after `HerdLeading.tick` and the navigation), read in the byte code of 2.0.3.
- GameTests: `ChunkLoadWatch.guard(helper)` needs an environment of its own per test (`ownGrowthTest`), else it fails the test at once. `WalkVerdict` fails for a dead or gone animal and for a step above 1 block in a tick (`allowOneLongStep`, `walkedBlocks`). `HerdScenes`, `MoveMetrics`, `SearchCount` (each `enable(true)` needs one `enable(false)`) exist. Swapped species records need the environment type `projectnublar:species_records` and a key in `SPECIES_RECORD_ENVIRONMENTS`. Never take a place from `GameTestHelper.relativePos`: vanilla mirrors it; use `relativeVec` or the spawn place. The test arenas have a barrier roof unless the entry asks for an open sky.
- You cannot run Gradle, but you may compile your files with plain `javac` 25 (/usr/lib/jvm/temurin-25/bin/javac) into your scratch folder, with the class path of `common/build/classes` and the jars under ~/.gradle/caches. Reviewers do this too. Never write class files into the worktree.
- The builder's and the reviewer's reports of group 1 are in the ledger folder (`task-<n>-report.md`, `reviews/`), if you need why something is as it is.
- Group 2 is in: `BlockFilter` (`Dinosaur.blockFilter()`, a leaf reads as air for an animal that passes it), `LeafShapes` (sight: leaves never stop a dinosaur, each leaf block costs 3 blocks of FOLLOW_RANGE), one box for all block tests (`ProbeGrid`, `ClearanceBox` only for spacing now), `TurnCircle`, `TurnRoom`, `TurnGate`, `TurnIntent`, `SpeedStep`, `BendBrake`, `BodyGuard.` refuses only the step onto a fence (`Dinosaur.move`, `maxUpStep`).
- The tick order of `HerdMoveControl` is as Task 11 of the plan names it. `HerdMoveControl.turnsOnPurpose()` is true while an animal turns on the spot or backs out: `PathFollow.easeStuckDetection` stops the path clock then, and restarts it at each place.
- A walk of the library ends after 150 to 249 ticks (`MoveToWalkTarget`), whatever the path does. A slow animal that backs or turns can run into it.
- A simulation that leaves out vanilla's path time limit, the library's walk limit or the 0-39 tick pause between walks gives wrong answers: this cost group 2 a full round.
- The controller can run single GameTests on Fabric from a copy of the tree in under a minute. Ask by message with the filter (`name*`) and what you want to see; temporary log lines are fine (marked, taken out before you report).

# The task (word for word from the plan)

### Task 14: Searching a path: one admission, node cap, column cache, start cell, hazard escape, corner cost (xhigh, group 3; owner of `PathSearch.java`, `FenceAwareNavigation.java`, `FenceAwareNodeEvaluator.java`, `GameTestInit`, `ModGameTestProvider`)

**In game:** the game hitches less when a Brachiosaurus sets off, and when many animals want a path in one tick they get it over the next ticks, with no animal giving up its goal. An animal in a cactus patch walks out. A long animal prefers the corner where its neck and tail have room, and still takes a tight route when it is the only one.

**Reuses:** `PathNavigation.setMaxVisitedNodesMultiplier` and `resetMaxVisitedNodesMultiplier`, `WalkNodeEvaluator.getStart` (53) and `canStartAt` (110), `E/WaterNodes.java` (`view`, the per-search cache of path types; `swimFeet` and `readFeet`, 534 to 569: the feet of a swimmer stand at its line or on the highest ground under the whole footprint; kept for one search in `feetHeights`), `P/TollPathFinder.java` (`distance`, 46 to 51: vanilla calls it once for each step), `S/PathProbe.java`, `S/NodeSupport.java`, `L/SearchCount.java`, `L/SearchControl.java`, `E/ai/behavior/action/ChaseWalk.java` (the one walk behaviour), `E/PathCosts.java`, `P/JumpEdge.java` (`riseLimit`, 151), `Dinosaur.bodySpine()`.

**Files:**
- Create: `P/SearchCache.java`, `W/SearchAdmission.java`, `S/CornerCost.java`, unit tests `SearchCacheTest`, `StartCellTest`, `CornerCostTest`, `SearchAdmissionTest`.
- Modify: `P/PathSearch.java`, `P/FenceAwareNavigation.java` (it passes the new members of `SearchControl` on), `L/SearchControl.java`, `L/SearchCount.java`, `P/FenceAwareNodeEvaluator.java`, `P/TollPathFinder.java`, `S/PathProbe.java`, `S/NodeSupport.java`, `E/WaterNodes.java`, `E/PathCosts.java`, `S/LedgeSearch.java`, `E/ai/behavior/need/SeekBank.java`, `E/ai/behavior/need/ClimbOutOfWater.java`, `E/ai/behavior/action/ChaseWalk.java`, `G/PathSearchGameTests.java`, `G/WaterPathGameTests.java` and `G/ClimbOutGameTests.java` (one test each, see "F2.1 tests"), `G/GameTestInit.java`, `NF/datagen/ModGameTestProvider.java`.

**Rules to build:**
- **One place for every search.** Each search of a dinosaur passes `PathSearch.admit` right before the path finder runs: the walk of a leader, a herd fallback path, a need walk, a hunt, the second try near water (`searchAgain`), a ledge or bank search, and later a replacement path, a rung of the stuck ladder and the route command. A request for which the navigation gives its path in use back runs no search, passes no gate and reads PATH.
- **Gates.** `SearchAdmission.admitAll(asker, gameTime, gates)` asks the gates in their order. In this task the only gate is the level's, with `ai.path_budget_per_tick` places per tick (4; read through `E/TravelKeys` at each ask); Task 20 puts the gates of the herd before it. When each gate has a place for the asker, one place of each is spent and the search runs in this tick. Else no place is spent, and the asker waits in the line of the first gate that had no place: there it is served before each later asker. At every gate it leaves the line only when its last ask is more than 20 ticks old (`gameTime − lastAsk > 20`); a gap of exactly 20 ticks keeps the place. So a search that one gate holds back uses up no place of another gate. Two more calls: `admitNoQueue` answers as `admitAll` but puts a refused asker into no line (Task 27), and `withdraw` takes an asker out of each line, with the time of its last grant kept and no other asker moved. A place in a line belongs to one request: `SearchControl.withdrawRequest` withdraws the open request of an animal, and `PathSearch` does the same by itself when the animal asks for another goal than the one that waits, so a new request never takes the place of an old one. `SearchAdmission` lies in `W` and names no class of the mod.
- **Three ends.** `SearchControl.lastResult()` reads PATH, REFUSED or FAILED for the newest request of the animal. A request for which vanilla runs no search because the animal cannot plan now (in the air, below the world, a goal in a chunk that is not loaded, `PathNavigation.java:141` to 151, or in a jump or a climb-out, `isInAir`) passes no gate, counts as no failed search and reads as in Task 6: PATH when it gave a path, else FAILED. The place for the gates is so the call of the path finder itself: each search, the second try too, goes through `TollPathFinder.findPath`. F2.13 adds the order between kinds of walks and the tickets.
- **A refused second try is kept.** The first search ran and gave a path that does not reach; only `searchAgain` was refused. Vanilla has set its remembered target to the new goal by then (`PathNavigation.java:165` to 167, private fields), so its test "the path in use has this target" (153) would give the old route back for the new goal at the next request. So `PathSearch` keeps the pending second try with its goal and the first result, and the request reads REFUSED with no path. The next request for that goal resumes the second try first: before vanilla's reuse test, and with no new first search, so a herd of a large species does not spend its one search per tick on the first search again. When the second try has run, the request gives the better of the two results. A request for another goal drops the pending try. The try also belongs to its walk, as every second search of F2.1 does: for food and water to the `WalkTarget` object that `needWalkGoal` noted, for a hunt to its prey. When the animal has another walk target or none, the try is dropped, also when the next request has the same goal block (`WaterPathGameTests.aHerdWalkToTheGoalOfANeedWalkThatEndedDoesNotRetry` stays green). The wait of 40 ticks begins when the second try has run and failed, not when it was refused. While it waits, the route in use keeps its own target for the readers of the mod (`getTargetPos`) and its stuck timeout.
- **A refusal is not a failure, at each caller.** Each caller reads `SearchControl.of(animal).lastResult()` right after its request. The navigation is a caller too: `recomputePath` (a changed block near the path, a straight run that got blocked, a jump that was given up). Vanilla's takes the path in use away, then searches, then forgets that it owed a plan; with no path the walk behaviour ends and clears the walk target. So on REFUSED the navigation puts the path that it had back and keeps the plan as owed (`hasDelayedRecomputation`), and asks again in the next tick, with no wait of 20 ticks.
  - `ChaseWalk` overrides `protected boolean attemptNewPath(Dinosaur animal, WalkTarget target, boolean targetReached)`. It makes the request itself into a local value, as the library does (`MoveToWalkTarget.java:272` to 275), and reads the result before any other step. On REFUSED it answers false and changes nothing: not `this.path`, not the cannot-reach memory, and it picks no random place. The library then keeps the walk target (its start condition, 170 to 180, only answers false) and the path in use (223 to 243), and the next tick asks again. The call for a hunter near the end of its path (`ChaseWalk.planOn`, 84 to 94) keeps the old path too. On PATH and FAILED the library's steps follow as today (283 to 298), and the rule of the present override stays: when the memory held a time before the request and holds one after it, the earlier time goes back in (`ChaseWalk.java:60` to 71). A REFUSED touches neither. `PreyGameTests.aHunterWithNoWayToItsPreyGivesUpTenSecondsAfterItsFirstPath` and `aHunterThatGetsAWayToItsPreyInTimeHuntsOn` hold it and stay green. A call of `super.attemptNewPath` with a check after it is too late.
  - `LedgeSearch.findPath` (99 to 121): on REFUSED it ends this call with no path, puts no ledge into `failedLedges`, does not `forget`, and keeps its ledges, its count and a busy way that it already found. The next tick goes on with the same ledges.
  - `ClimbOutOfWater.tick` (77 to 89) asks once per 100 ticks: after REFUSED it asks again in each next tick, until the result is another one; only the first ask waits for its search tick (79).
  - `SeekBank.findWay` and `findWayToFarBank` (206 to 211, 225 to 235): on REFUSED no bank is closed, the far-bank search does not run in place of a refused ledge search, and the next tick asks again. That needs a state "the search goes on" in `SeekBank`: today `start` (112 to 126) searches once, a null way ends the behaviour at its next check (`shouldKeepRunning`, 129) with its cooldown, and `tick` puts the next ask 20 ticks away (146). While the search goes on the behaviour runs, keeps the walk target that the animal has, sets no `nextWalkTime` and counts no new search in `countSearch`. The tests of `SwimEffortGameTests` keep their counts (they count starts).
- **Throttle.** After a search of an animal has failed in a tick, a search of that animal for another goal in the same tick reads REFUSED. A search has failed here when it gives no path or a path that does not reach (`Path.canReach()`), though `lastResult()` reads PATH for the second: vanilla nearly always gives a partial path, also to a boxed-in animal. "Another goal", here, for the place in the line and for the kept second try, is F2.1's rule (`FailedRetry.isFor`, `FenceAwareNavigation.java:136`): a place at most 1 block away on each axis is the same goal, and so is the same prey wherever it goes; a request with several goals is the same when its set is the same. A second try for the same goal stays allowed. The bank search tests its next candidate in the next tick after a failed one, and the far-bank search that follows a failed ledge search begins in the next tick too. The ledge search ends at a failed search, as today (`LedgeSearch.java:101` to 103); it goes on in the same tick only after a path that reaches a ledge with a bad exit. So a boxed-in animal fails at most one new search per tick.
- **F2.1 tests.** The GameTest server runs with a budget of 1,000 ("Global constraints", "Tests"), so the F2.1 tests that ask paths from test code stay as they are, the 100 searches in one tick of `JumpGameTests` (907 to 937) too. Two tests contradict the throttle by themselves and change:
  - `WaterPathGameTests.afterASecondSearchThatFailsTheNextOneForTheGoalWaits40Ticks` (452 to 493) keeps its counts for the wait of 40 ticks. Its last step, "another goal does not wait", asks another goal in the tick of a failed search: that ask moves to the next tick, and a new test holds the throttle.
  - `ClimbOutGameTests.oneSearchRunsAtMostSixPathTests` (229 to 255) asks a second ledge search in the tick in which its first one failed. If the second ask is for other ledges, it moves to the next tick; its counts stay.
  No F2.1 test contradicts the rule of one search per herd of a large species: one test asks a path from test code for a Brachiosaurus with a herd (`ClimbOutGameTests.aHerdMemberBrachiosaurusGoesUpATwoBlockBank`, 667 to 694), and it is the only search of that herd in its tick: both animals have no behaviours (`LandPathGameTests.walker`, 921).
- **Tests of this task that are about refusal** run in a `server_config` environment of their own with the value 4, and fill the places of their tick with askers of their own.
- **Node cap.** Before each search: multiplier = `min(1, cap ÷ (max(follow range, 16) × 16))`, 0.357 for the cap 200. The cap comes through `PathCosts.nodeCap`, because a class of `P` may not read species data. `searchAgain` takes the same cap. The cap is a parameter, so the longer search of F2.13 can pass 4 × the cap.
- **Column cache.** For one search, cleared at its start and its end, for every dinosaur: per footprint column the path types over the body height, the fence test, `isStepFree`, `isOverStep`, `NodeSupport.grounded`, `feetAt` and `boxCellsEmpty`, and the two tests that F2.1's last fixes added, `isStepOntoFence` and `hasRoomToRise`. `isStepFree`, `isStepOntoFence` and `hasRoomToRise` depend on the height of the feet at the node before (`fromFeet`), and the last one on that node too: their key holds it, or the cache holds what they read of each block. `SearchCount.compareCache` computes each answer again with no cache and fails on a difference; `SearchCount.blockReads` counts the block reads of a search. Both are for tests only. The answers are the same with the cache on and off also for a swimmer in shallow water, whose feet `WaterNodes.swimFeet` sets on the highest ground under the footprint (534 to 569).
- **Start cell (D387).** The search of a wide animal starts at the cell that its footprint covers. If the body does not fit there, at the nearest of the 3 × 3 cells round it at the same height; else at vanilla's start.
- **Hazard escape (D387).** A search that starts inside cactus, powder snow or fire may use nodes of that block type at a cost of at least 8, where the body fits.
- **Corner cost.** For a species whose nose or tail reach is above 2 blocks at its size: a step that turns the heading by more than 45° pays 4 for each of the two end cells (nose end, tail tip, after the turn) that is solid through the filter. `CornerCost.stepCost` computes it, because it reads the spine; the numbers are one pure method inside it, which the unit test calls. It is the cost of a step, not of a node, and it must not count as walked length: vanilla refuses a node beyond the path length, so a cost in the length could cut the only route after three tight turns. The way: vanilla calls `TollPathFinder.distance` once for each step, before it reads the `costMalus` of the next node (`PathFinder.java:104` to 107). `distance` gives back the plain distance (with the bank toll, as today) and sets the `costMalus` of the next node to the evaluator's own value for that node plus the cost of this step. It keeps the evaluator's value of each changed node and puts every one of them back at two places: at the start of each `getNeighbors` of the evaluator, so before the next neighbours are read, and when the search ends, on every way out. Else a changed cost would be read as the node's own: vanilla refuses a diagonal step of a wide body when a side node has a cost above 0 (`WalkNodeEvaluator.java:173`), and the mod's evaluator reads and keeps node costs for a jump landing (`FenceAwareNodeEvaluator.java:451`, 466). So the cost is in the score and never in the walked length, two steps into one node pay each its own cost, and a cost never turns into a wall. The bank toll stays as it is, with its two tolls in the length limit. A cost is never a wall.
- **`searchAvoiding`** is one search with a toll of 16 for a step onto the named cell or one of its 8 neighbours. The toll goes the way of the corner cost: into the score, never into the length.
- **Journey limits.** `setJourneyLimits(goal, rise, swimAllowed)` holds for every search to that goal: the first, the second try, a replacement path, a rung of the ladder. A search to another goal runs with no limits and leaves them in place. They end with `clearJourneyLimits`. When limits are set again for the goal of the path in use and the rest of that path has a jump above the new rise, or a swim with swimming now off, the navigation gives that path up in the same tick, and an open request or a replacement to that goal runs with the new limits. `jumpRiseBlocks()` gives the `riseLimit` of `JumpEdge.Jumper.of(animal)`, and 0 when that is null (a species that never jumps, a rider, a small one). `JumpEdge.riseLimit` alone gives a rise above 0 for each species.

**Steps:**
- [ ] **Step 1: tests.** `SearchAdmissionTest`: `fourAskersAreAdmittedInATickAndTheFifthIsServedFirstInTheNext`, `anAskerThatIsSilentForTwentyOneTicksLosesItsPlace`, `withTwoGatesAPlaceIsSpentOnlyWhenBothHaveOne`, `anAskerThatTheFirstGateHoldsBackTakesNoPlaceOfTheSecond`, `aGapOfExactlyTwentyTicksKeepsThePlace`, `aRefusedAskWithNoQueueStandsInNoLineAndDelaysNoOtherAsker`, `aWithdrawnAskerDelaysNoOtherAskerAndKeepsItsTimeBetweenGrants`, `aNewGoalOfAnAnimalThatWaitsStartsAtTheEndOfTheLine`. `SearchCacheTest`: `theCacheGivesTheAnswerOfTheUncachedTest`, `theCacheIsEmptyAfterTheSearch`. `StartCellTest`: `aWideBodyStartsAtTheCellItCovers`, `aBlockedStartCellGivesTheNearestOfTheNine`. `CornerCostTest`: `aTurnWithASolidNoseCellCostsFourAndWithBothEightAndAStraightStepNothing`, `theCornerCostIsInTheScoreAndNotInTheWalkedLength`, `theAvoidanceTollIsInTheScoreAndNotInTheWalkedLength`, `twoStepsIntoOneNodePayEachItsOwnCost`, `aNodeThatPaidACornerCostHasItsOwnCostAgainWhenTheNextNeighboursAreRead`, `afterASearchNoNodeHoldsAChangedCost`, `aNodeThatPaidACornerCostStillServesAsTheSideOfADiagonalStepOfAWideBodyAndAsAJumpLanding`. GameTests in `PathSearchGameTests`, each with `ChunkLoadWatch` armed: `tenLoneAnimalsThatAllWantAPathInOneTickSearchFourPerTickAndAllWalkWithinFiveTicks`, `aRefusedNeedWalkKeepsItsGoalAndWritesNoCannotReachTime`, `aHunterNearTheEndOfItsPathKeepsThatPathWhileItsNextSearchIsRefused`, `aRefusedSecondTryNearWaterRunsInALaterTick`, `aHunterOnOneRouteWhoseSecondTryForANewGoalIsRefusedNeverGetsTheOldRouteAsThePathToTheNewGoal`, `aRefusedLedgeSearchMarksNoLedgeFailedAndGoesOnInTheNextTick`, `aSwimmerWhoseClimbOutSearchIsRefusedAsksAgainInTheNextTick`, `aRefusedBankSearchClosesNoBank`, `aChangedGoalInTheTickOfAFailedSearchIsRefusedAndRunsInTheNextTick`, `aBrachiosaurusSearchVisitsNoMoreNodesThanItsCap`, `eachSpeciesStillFindsATwentyFourBlockLeg`, `aBoxedInAnimalFailsAtMostOneNewSearchPerTick`, `aSecondTryForTheSameTargetIsNotThrottled`, `anAdultTyrannosaurusBesideAWallAndAnAdultBrachiosaurusInADoorwayThreeWideEachFindAPathOnTheFirstSearch`, `aGallimimusStandingInACactusPatchWalksOutOfIt` (also powder snow and fire), `withTheCompareSwitchOnTheColumnCacheMatchesInTheCorridor`, `aSwimmerInShallowWaterGetsTheSameNodesWithTheCacheOnAndOff`, `aLoneAdultBrachiosaurusWalksAFixedRouteWithTheCacheOnAndOffOnTheSamePathWithFewerThanTwentyThousandBlockReads`, `aBlockPlacedOnTheRouteBetweenTwoSearchesChangesTheSecondPath`, `withTwoRoutesTheLeaderTakesTheRoomierTurn`, `withOneRouteItTakesTheTightTurnAndArrives`, `aWindingOnlyRouteWithThreeTightTurnsThatFitsTheSearchRangeIsStillFound`, `withItsOnlyRouteThroughTheAvoidedCellsTheSearchStillFindsIt`, `aSearchWithJourneyLimitsPlansNoJumpAndNoSwimToThatGoalAndBothToAnotherGoal`, `whenTheLimitsOfItsGoalGetLowerAPathInUseWithAJumpAheadIsGivenUpAndOneWithNoneStays`, `noSearchRunsBelowTheWorldFloor`. Write the measured node and read counts of a Brachiosaurus search into the report.
- [ ] **Step 2:** write the classes and the changes.

**Covers:** scope "Before each path search, set the node multiplier", "A second new search in the same tick ...", "A per-search column cache", "A wide animal's path starts at the cell ...", "An animal whose search starts inside cactus ...", "No path search runs below the world floor" (vanilla does it; the test), "Corner clearance as a soft path cost" (the search half), "An adult Brachiosaurus stays in open ground" (cells and cost); audit 877; acceptance "The herd and need-walk tests count every path search attempt ... A request that the budget refuses stays queued ... reported apart" (need walks, lone animals, the ledge and bank searches; Task 20 the herd), and the lines of the same names as the rules.

# Fixed sections of the plan (word for word)

**Paths:** `J` = `common/src/main/java/net/dumbcode/projectnublar`, `T` = `common/src/test/java/net/dumbcode/projectnublar`, `R` = `common/src/main/resources`, `NF` = `neoforge/src/main/java/net/dumbcode/projectnublar`, `FB` = `fabric/src/main/java/net/dumbcode/projectnublar`, `E` = `J/entity/dinosaur`, `A` = `J/api/dinosaur`, `P` = `E/ai/util`, `S` = `E/ai/behavior/social`, `G` = `J/gametest`, `SP` = `R/data/projectnublar/species`, `L` = `E/ai` and `W` = `J/world` (the two leaf packages of "Global constraints", point "Packages"). BD = `reports/Book of Dragons and FAUNA Engine designs.md`.

## The herd model

One mechanism per job. Herd size is a variable: 20 is a test number, never a cap. Each cost below is stated for 6 to 12, 20, 50 and 100 animals.

**1. The social herd.** A herd is the animals of one species that live together. It has one leader (the strongest, as today), one herd area, one journey at a time and one room record per body size. It owns no movement. An animal saves the id of its herd, so a herd is the same herd after a restart, and the rule of point 9 can count days. A member that comes back from unloaded land or after a restart is in its herd again, also when the herd is over its capacity; the capacity limits only new members. A young animal up to half grown is no member: it follows an adult and belongs to that adult's herd (Task 31).

**2. Bands.** A band is the unit that moves: at most `band_size` animals, one lead animal, one wedge. A herd at or below its species limit (`band_limit`) is one band whose lead animal is the herd leader, and it looks and moves as a herd does today. Above the limit the travel order is cut into bands of `band_size`, in order of distance from the leader. Start values (A13): Gallimimus limit 24, band 12; Triceratops limit 6, band 6; Brachiosaurus limit 5, band 5. A species with no limit never makes bands.

**3. The trail.** The leader records one point for each block that it walks. Every band walks this one route (the approved picture `docs/mockups/2026-12-23-herd-bands-top-view.png`, part B). The trail holds the length of the whole column plus 16 blocks, and at least 128. Each point keeps its side room, measured once, and a mark when the leader jumped or swam there.

**4. Slots.** A slot is a place on the trail: an arc (how far behind a reference) and a lane (how far beside the route). The reference of a band member is the place of its band's lead animal on the trail. The reference of a band's lead animal is the last row of the band ahead, plus the band gap. The first band's reference is the leader. So each band keeps its wedge when it falls behind, and a late band catches up as one body.
- Rows hold 1, 2, 3, 3, … animals: a wedge at most 3 abreast. The lane count of a row follows the side room on the trail there: 3, 2 or 1. In a gap the rows become single file.
- The row step (pitch) and the lane gap are two values. Open ground: pitch by the chest rule (point 6), lane gap = personal space + 2. Tight ground: pitch = the larger of personal space + 1 and trunk length + 1.1 (so a slot lies past the least distance and the masks do not hold an animal there), lane gap = personal space + 1. Each member uses its own size, so a young one beside adults does not pull the adults together.
- **Formation rule (A7, A13).** On a relaxed (roaming) journey in open ground, the bands of a herd above its limit walk with the band gap between them. In a gap, a corridor or a forest (side room for fewer than 3 lanes at the band's place on the trail) and on an urgent trip, the band gap is zero and the pitch is the tight one: the herd is one formation, and it is a short one. Behind the narrow place the gap comes back by itself.
- A member that is not in the order (it joined or loaded after the order was made) is added at the end in the same tick. A member whose slot is not on the trail (behind the tail, or far off) follows the mates that it sees ahead (point 7) until its place is on the trail again.

**5. Steering.** Each follower steers to a point 3 blocks ahead of its own place on the trail, moved sideways by its lane. `ContextSteering` picks among 12 headings as today: interest toward the point, masks for blocks, drops and bodies, a danger for a neck or tail end that would turn into a block. The guard stops a body in the tick in which it would enter a block or a mate. A path is the fallback: to a fixed trail point in the member's own lane, inside the herd's budget. The follower asks the path itself and steers on until it holds the path; only then the walk takes over.

**6. Bodies and spacing.** One snapshot per level and tick holds every herd animal in a grid of 8-block cells: place, speed, heading, size and herd. Two rules use it, a hard one and a soft one.
- **Hard minimum (never closer).** A body is a capsule: its trunk from chest to hip, as wide as its torso and legs. The gap between two capsules is at least 1.0 block in open ground and 0.5 in tight ground and beside a resting body. Side by side this gives today's rule (width + 1 and width + 0.5; Gallimimus 1.8 and 1.3 with the 0.80 box). In line it keeps two long trunks apart, which a circle does not: two Brachiosaurus stay 6.55 blocks apart, not 3.4. Masks and the guard hold it, also between herds.
- **Chest rule (where an animal aims).** In open ground the pitch of a row is the tail reach of the animal ahead plus the chest reach of the follower, and a follower that closes on a body ahead of it slows so that its chest stays behind that tail tip. So bodies and tails do not overlap in normal travel, and a neck may reach over the tail ahead. Neck, head and tail are not in the hard rule: they do not collide.
- A member passes through a mate only on a herd fallback path, and only through a mate of its own herd.
- A question "who is within r blocks" reads the grid cells that r covers and then tests the real distance to r and nothing else, so no body near a cell edge is missed and a standing body 16 or 32 blocks away is found.

**7. The mates that an animal sees.** An animal reacts to the bodies ahead of it and beside it (120° to each side of its heading), not to those behind it. It slows for and waits behind a body that it sees; the body behind does the waiting for the body in front. A member with no slot steers to the weighted mean of the offsets of the mates that it sees, each offset taken from its own place. With no mate in view there is no such pull. All of it uses offsets and relative speeds only, so a herd moves the same at any place in the world.

**8. Journeys.** One state for the herd's journey: none, calling, walking, waiting, paused, settling. The rules that a player knows stay: every 2 to 5 minutes, 156 to 314 blocks, legs of 24 blocks, 75 % stamina to start, a slow walk of at most 200 ticks for stragglers, rest pauses, urgent trips. Changed to the decided text: no roaming journey of a day-active herd from sunset (12,000) to morning; a member and the leader leave for food or water only below 25 %; a pack of hunters makes a roaming journey only when its home area lacks food or water, and ends it where it finds what was missing (A15); at the end the herd stays in travel until its members stand at their slots (D478): only a member at its slot has arrived, and a member that is late keeps walking to its slot. New: no jump on a roaming leg that a young animal of the herd cannot make (A9). A dry way first: a way counts as dry only when it reaches the leg point. With no dry way the whole herd swims behind the leader, and the leader walks on only when every loaded band and its young are on the far bank (A10). If they are not there after 1,200 ticks, the journey ends on the far bank: the herd settles there, and the late animals come on by the normal catch-up. The leader never walks on without them. Inside a closed pen the target lies in the pen. A roaming journey never leaves a pen by a jump: no leg of a roaming journey has a jump unless the ground of the herd is measured and reads open, and while it is not measured the herd makes only short moves. An urgent trip keeps the jumps of F2.1.
- The leader waits for its own band. The later bands follow the route at their own pace.
- Path searches of a journey: one per leg, by the leader only (one more per heading that has no dry way). A band lead needs none: it is a follower on the trail.

**9. A part that stays apart.** Every 200 ticks the loaded members of a herd are grouped by distance (a chain of gaps of at most 32 blocks). Each member can carry a saved time stamp "apart since". A group in which every member has a stamp stays apart, whoever leads the loaded animals at that time. The main body is chosen only among the groups that hold a member with no stamp: with one such group, that group; with two or more, the one that holds the leader, and if the leader stands in none of them, the one with the most members, then the one that holds the lowest member id. The stamps of the main body go. Each member of the other such groups gets the stamp of this game time. When every animal of a group has been apart for 3 Minecraft days (72,000 ticks of game time, so days in unloaded land count), the group becomes its own herd with its strongest animal as leader (A8). It joins again by the merge rule when the two meet. F4.5 uses the same stamp for an animal that was moved in a cage.

**10. Grazing.** As today: a herd area of 6 × the graze squares, a spot for 30 to 90 s, a short move at a 50 % chance, a return into the area at 1.2. Reserved spots lie in a grid, so a pick reads only the cells near it. Inside a closed pen a spot must lie in the pen.

**11. Budgets.**

| Cost per tick | 6 to 12 | 20 | 50 | 100 | Grows |
| --- | --- | --- | --- | --- | --- |
| Bands (Gallimimus) | 1 | 1 | 5 | 9 | n ÷ band size |
| Steering evaluations, at most 10 per band; a member is due every 2 ticks | 6 | 10 | 25 | 50 | linear; the same heading rate at every size |
| Body tests per member in a formation (the bodies in the cells that its reach covers) | 11 at most | about 12 | about 12 | about 12 | constant per member while the herd keeps its spacing; total linear (today about 6 n²: 860, 2,400, 15,000, 60,000). A herd that stands crowded in a few cells costs more; the scene "crowded start" of 100 measures it (Tasks 28, 29) |
| Trail points | 128 | 128 | 154 | 294 | the single-file column, (n − 1) × the tight pitch 2.8, + 16, and at least 128; a follower searches 12 points round its last place |
| Herd fallback paths granted | 2 | 2 | 2 | 2 | constant per herd; the last of n stuck members waits n ÷ 2 ticks |
| Searches of any kind by the members of one herd of a species 2 blocks wide or more (the Brachiosaurus) | 1 | 1 | 1 | 1 | constant per herd: leader leg, fallback, need walk, replacement and second try together |
| Leader path searches | 1 per leg | 1 | 1 | 1 | constant; up to 5 for a leg at water with no dry way straight on |
| Path searches of all dinosaurs of a level | at most `ai.path_budget_per_tick` (4) per tick | | | | constant per level; a refused search waits with its goal and spends no place |
| Order, rank and slot look-ups | index maps | | | | constant per member |
| Apart check, once per 200 ticks | n grid reads | | | | linear |
| Pen fill | at most 1,024 cells per tick per level, one record per herd and body size | | | | constant per level |

No pass line on milliseconds is added: the three lines of the acceptance (Load A, Load B, herd AI for 20) stay, and the scale scenes measure all four sizes (Tasks 28, 29).

## The body: boxes, trunk and reach

Measured on 2026-12-23 from the six model files in the rest pose, with bone and cube rotations, at today's render scales (1.0, 0.6, 0.84, 1.0, 1.32, 1.61). The script is not in the repository; Task 1 writes the values into the species files. The Tyrannosaurus has two models; the male one is larger and gives the values. All values are for an adult at size ratio 1, in blocks, and scale with the animal.

| Species | Body box (F2.1, unchanged) | Movement box (width × height) | Eye height (kept) | Step | Footprint cells per node |
| --- | --- | --- | --- | --- | --- |
| Tyrannosaurus | 1.56 × 4.0 | 1.56 × 3.81 | 3.40 | 1.0 | 2 × 4 × 2 |
| Velociraptor | 0.67 × 2.1 | 0.67 × 1.53 | 1.785 | 1.0 | 1 × 2 × 1 |
| Dilophosaurus | 0.94 × 3.01 | 0.94 × 2.43 | 2.56 | 1.0 | 1 × 3 × 1 |
| Gallimimus | 1.2 × 2.6 | 0.80 × 2.39 | 2.21 | 1.0 | 1 × 3 × 1 |
| Triceratops | 1.45 × 3.0 | 1.45 × 2.81 | 2.55 | 1.0 | 2 × 3 × 2 |
| Brachiosaurus | 2.37 × 12.43 | 2.37 × 5.74 | 10.57 | 2.5 (species value) | 3 × 6 × 3 = 54 |

- **Movement box:** what collides with blocks and what a path is planned for: the torso and legs. The widths are F2.1's for five species (measured again: 1.58, 0.67, 0.92, 1.45, 2.35) and the lead's 0.80 for the Gallimimus (measured 0.77). The heights are the top of the torso.
- **Body box:** the F2.1 box. It stays the size that a player hits and clicks (A5), and the carcass stages and the death experience keep reading it, so neither changes. Until Task 18, the spacing between herd animals reads its width too (`Dinosaur.spacingWidth()`, and `HerdSpacing.spacingBoxWidth` for the two reads of the old clearance width), so no herd distance changes with the movement box; from Task 18 on spacing reads the movement box width (0.80 for the Gallimimus). Parts that pass each hit and use to the animal fill the whole F2.1 box, its sides too, stacked in pieces of at most 4 blocks of height (Task 8). They are never saved. F2.6 replaces them with real hit parts.
- **Eye height:** 0.85 × the body box height, as today, set by hand. So wading, drowning and sight lines do not change. An animal whose eyes are above its movement box is tested at 0.85 × the height of that box (F2.1's rule): a roof at its neck or head does no harm, and one that its torso stands in suffocates it.
- **Water.** Swimming stays as F2.1 has it. Wade depth, waterline and exit depth read the animal's own height, not a box. The roof test of a swim node and the headroom test of the climb-out keep the body box height (7.21 blocks above the water for an adult Brachiosaurus). Footprint columns in water follow the movement box. The lower step of the Brachiosaurus (2.5, was 3.5) changes the highest bank that the ledge search and the bank search accept; it takes nothing from what F2.1 can do, because the climb-out lifts at most 5.25 blocks: an adult still needs a beach, and one under about 12.2 blocks still climbs a bank level with the water.
- **Shadow.** The shadow reads no box, so it does not change.
- **Step:** `max(1, ceil(height ÷ 2) ÷ 2)` on the movement box height gives 1.0 for five species and 1.5 for the Brachiosaurus. The Brachiosaurus keeps 2.5 as a species value (ruling), so it climbs a 2-block bank. Its belly is 1.7 blocks above the ground: the look is a playtest line.

| Species | Nose reach | Chest reach | Hip reach | Tail reach | Half width | Trunk boxes: side, centre ahead (+) or behind (−), bottom to top | Clear width of a full turn | Chest-rule pitch | Turning circle at the run |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Tyrannosaurus | 4.09 | 2.01 | 1.02 | 6.71 | 0.78 | 1.51 at +1.25 and −0.26, 1.80 to 3.81 | 4.0 | 8.72 | 5 |
| Velociraptor | 1.51 | 0.71 | 0.43 | 3.10 | 0.335 | 0.57 at +0.43 and −0.15, 0.67 to 1.53 | 1.4 | 3.81 | 2 |
| Dilophosaurus | 3.24 | 1.72 | 0.42 | 4.13 | 0.47 | 1.07 at +1.18 and +0.12, 1.22 to 2.43 | 3.4 | 5.85 | 2.5 |
| Gallimimus | 2.20 | 1.23 | 0.40 | 2.95 | 0.40 | 0.81 at +0.82 and +0.01, 1.32 to 2.39 | 2.5 | 4.18 | 2.5 |
| Triceratops | 3.46 | 2.00 | 1.35 | 3.88 | 0.725 | 1.67 at +1.17 and −0.51, 0.90 to 2.81 | 4.0 | 5.88 | 4 |
| Brachiosaurus | 3.45 | 3.08 | 2.47 | 7.51 | 1.185 | 2.77 at +1.69 and −1.09, 1.72 to 5.74 | 6.2 | 10.59 | 6 |

- **Reach** is measured from the animal's origin along its heading: nose and chest ahead, hip and tail behind. This table is "the shared spine definition" of the Produces list; F2.6 and F2.9 read the same data.
- **Trunk:** the torso as two square boxes, as the layout page has them (a square stays a square when the body turns). "Room to turn" means: at each angle of the turn, in steps of at most 15°, no trunk box that is free now would touch a block. The movement box does not count, because it never turns. Neck, head and tail do not count.
- **Clear width** = 2 × the larger of (centre + side ÷ 2) of the two boxes. It replaces the reference list of the scope (9.5, 6, 3.4, 2.4, 2, 1.4), which was measured at older render scales.
- **Turning circle:** the lead's values (A1, A12, the audit answer 878), start values for playtest. An adult Brachiosaurus is 11 blocks long from nose to tail tip and its U-turn at the run takes about 6.5 s.

**Acceptance numbers restated for today's sizes, with the same meaning:**

| Acceptance line | Was | Now |
| --- | --- | --- |
| "An adult Brachiosaurus in a 4-wide doorway finds a path on the first search" | 3.68 wide, 4 cells | 2.37 wide: a doorway 3 wide and 6 high. A 2-wide doorway gives no path |
| "An adult Brachiosaurus (movement box 3.68 × 8.87) stays in open ground" | 144 cells per node | 2.37 × 5.74, 54 cells per node. It passes a gap 3 wide and 6 high, and a trunk still stops it |
| "An adult Brachiosaurus needs 12.3 blocks, its movement box only 8.87" | | 12.43 for its whole body (`BodyRoom`, which reads the body box), 5.74 for its movement box. The roof tests stay at 10 (error) and 13 (works) |
| "An adult Triceratops turns round in a dead end 0.5 blocks wider than its clear width and backs out of one 0.5 narrower" | clear width 6 | clear width 4.0: it turns in a dead end 5 wide and backs out of one 3 wide. A half-size one (clear width 2.0) turns in the one 3 wide |
| "A 2-block bank" for the Brachiosaurus | step 2.5 by the formula | step 2.5 by the species value |
| "Two herds of six Triceratops walk through a 4-wide gap" | 2.19 wide: a 4-wide gap is one lane | 1.45 wide: a gap 2 wide is one lane. The test uses 2 |
| "A 20-animal herd passes a 2-wide corridor", "a Gallimimus under a 3-high canopy" | | Unchanged: the Gallimimus box was not rescaled |
| "about 16,000 look-ups in place of about 236,000" (audit 877) | counted with a box 12.43 high | Task 14 counts again; the pass line stays "less than 20,000 block reads on the fixed 24-block route with the cache on" |

## Global constraints (they hold for every task)

- **The brief of a builder** is its task text, plus "Paths", "The herd model", "The body: boxes, trunk and reach", "Global constraints" and "Shared names", each word for word. The owner of a shared file builds the hook lines that its own task text lists.
- **`AGENTS.md` and `CLAUDE.md`** bind every agent. Read `AGENTS.md` first: it is not loaded for a subagent. The controller alone works in `.claude/worktrees/`, edits plan documents and `tools/plan-tracker/`.
- **Java.** Read `docs/java-best-practices.md` before you write or review Java, and apply it to all new and changed code. Every subagent brief names this file and the graph rule below. Only the controller runs `./gradlew spotlessApply`.
- **Approach first.** Before new code, check in the 26.2 sources (minecraft-modding MCP server with `allowDecompile: true`, or the sources jar) and in the mod how the same job is done, and prefer that. Never answer "how does vanilla do it" from memory. The answers of the MCP server are hints: the compiler decides. "How vanilla and the mod do it today" names the mechanisms to reuse. If a simpler or shared way exists, say so in the report before you build.
- **Graph.** Before a code search or a source read for a code question, run `graphify query "<question>"`. Confirm its answers in the files of this worktree. After code changes the controller runs `graphify update .`.
- **Navigation stays the mod's own.** No code from SmartBrainLib's `SmoothGroundNavigation` (its shortcut test is inverted and it knows no fences). No code from the sweep navigation of Fossils and Archeology Revival or of Mowzie's Mobs. No second pathfinder, no flow field, no crowd solver.
- **No new dependency.** Research never ends in a new library. fastutil comes with the game and may be used.
- **Java 25.** Every Gradle call runs on a JDK 25: set `JAVA_HOME` to it (on the lead's Windows PC that is `C:\Users\kgumm\.gradle\jdks\eclipse_adoptium-25-amd64-windows.2`) and check that `java -version` prints 25. An older default JDK fails. The package is built on Linux or on Windows: no step may need one of the two.
- **Scope.** Edit only the files that your task lists. Never edit `docs/plan/`, `tools/plan-tracker/`, `.claude/`, the root `CLAUDE.md`, the asset repository or a `*.geo.json` or `*.animation.json` file. Any action that the task does not name (a download, an install, a new tool, a changed value, a workaround): stop and report NEEDS_CONTEXT.
- **No Gradle, no commit for builders.** The builders of a group share one worktree. A builder runs no Gradle task, makes no generated file and does not commit. Per group the controller runs one bundled build: the agent gate (`python tools/agent-gate/hook.py check --dir <worktree>`), `:neoforge:runData`, both loader builds, the unit tests, the server GameTests of both loaders and one dedicated server start. It sends each failure back to its task, and commits.
- **The Minecraft client.** No builder starts a client. No agent ever starts one on the lead's Windows PC, also not on a hidden desktop, and never `runClient` or `:fabric:runClientGameTest` directly. The one client run of this package is Task 30: the Fabric client GameTests of its five scenes, on Claude 2's Linux machine, through `tools/client-gametest/run_on_xvfb.sh <TestName,...>`, with `ALSOFT_DRIVERS=null` when there is no sound device. That is the rule of the run-package skill of `m1/fossil-to-egg` (lead, 2026-12-23), and `AGENTS.md` (line 9) says the same for a Linux machine with no screen. No client run during a build, for a task, for a fix or to confirm a tool. The NeoForge client, sound, motion and feel are the lead's to check.
- **Tests.** Write the tests first. A test must fail when its feature is broken. Expected numbers are written in the test, never computed by the code under test. A GameTest "walked" proves the route by the animal's position, never by the planned path, and its verdict never calls `BodyFit`, `BlockReads` or the node evaluator. Each new GameTest method needs a function in `GameTestInit` and an entry in `ModGameTestProvider`; the owner of the group writes them from the reports. Common GameTests run on both loaders. Time limits follow the real ground speed of the species. **The path budget in tests.** The GameTest server runs with `ai.path_budget_per_tick` at 1,000 (Task 7), so the many tests of one level do not share 4 places, and a test that asks a path from test code gets it in that tick. The admission code is the same in every case and is never turned off: only the number differs. A test that is about load or about a refused search runs in a `server_config` environment of its own with the value 4: the admission tests of Task 14, `ReplanGameTests`, `HerdTravelGameTests`, `HerdBudgetGameTests`, the refusal tests of Tasks 21 and 27, and the scale scenes of Tasks 28 and 29. Its task names that environment in its GameTest lines.
- **No chunk load.** Each GameTest of travel, of a path search or of sight arms `ChunkLoadWatch` (Task 7) and fails when the mod loads a chunk. The watch cannot tell which animal caused a load, so `arm` and `guard` refuse a test that shares its environment: such a test gets an environment key of its own (as `ownGrowthTest` gives it). `WalkVerdict` fails for a dead or gone animal and for a step above 1 block in one tick; a test that expects the snap calls `allowOneLongStep`, and a test that proves a walk asks `walkedBlocks` for a least distance.
- **Counters stay.** The read points of `SearchCount` (Task 6) and `HerdCounters` (Task 28) survive every later rewrite of the class that holds them.
- **Never run a test that is known to fail.** Never run or report a GameTest with `"required": false`. Each of the eight optional herd tests ends this package required and green, or removed with its rule held by a named new test (Tasks 7 and 29). No test is left failing or optional.
- **Unit tests in `required-tests.txt`.** A test that goes away or changes its name must be named in the task text. A builder that needs to remove another one stops and reports. The builder lists in its report, for each removed test, the new test that holds its rule or the reason why the rule is gone. The controller runs `:common:updateRequiredTests` and `:common:updateProtectedFiles`.
- **Test names.** A method name has no `_` (Checkstyle refuses it). Write a number in words.
- **Tests and shared state.** GameTests with one environment key run at the same time in one world. A test that changes species records calls `SpeciesRecordSwap.require(helper)` first, uses `SpeciesRegistry.replace`, puts the old records back at its end and has a key of its own. A test that needs a server config value uses the environment type `server_config` under its own key. A test never moves the world's clock to make an animal grow: it calls `setGrowthFraction` on its own animal. A herd test builds its arena so that no block of a neighbour test lies inside its herd area.
- **One heavy run at a time.** Before a GameTest run, look for a Java process with `runGameTest` or `runClientGameTest` in its command line; wait for it, 60 minutes at most. Every wait has a time limit. Search nothing outside the project folders. Stop each background task when its purpose is done.
- **EULA.** The lead accepted the Minecraft EULA for local run folders: write `eula=true` where a server needs it.
- **Git.** Commit locally only. No push, no merge, no pull request without the lead's go given now. Never `git stash`. Never delete a branch. No reset. Never run git in the main checkout: it is shared and holds other sessions' files.
- **Never in silence.** A line that cannot be built as written goes to the lead as a question with a proposal. It is never ruled out, narrowed or left out without a word. The hand-back names every unfinished line first.
- **Bugs and leftovers.** An obvious bug in the code of your task is fixed in your task. A finding outside this package is checked against the code and written into the report for the owning package's backlog section.
- **Art and clips.** No agent makes a clip or draws art. Write no code, test or step for a clip, sound or sprite that does not exist: only `turn_left` and `turn_right` of the Tyrannosaurus and the Velociraptor exist as turn clips, and each is one held pose with no steps. Never judge art that an artist made.
- **Packages.** New classes go into the package that their task names. `ArchitectureTest` must pass with its stored state unchanged; never re-freeze the store. Its cycle rule fails on each new pair "package X names a class of package Y" between two packages of the mod's dependency circle, and nearly all packages lie on it. A call counts; a constant that the compiler copies does not. So a class names a class of another package of the mod only when "Technical choices", point "Package pairs", allows the pair. `L` (`E/ai`) and `W` (`J/world`) are leaf packages: a class of `L` names vanilla and library classes only, and a class of `W` names those and classes of `L` (never the other way: `L` -> `W` and `W` -> `L` together are a circle of two new pairs) (no `Dinosaur`, no config, no `Constants.LOG`), so every package may name it. No production class names a class of a `gametest` package. A builder that needs a pair that the list does not have stops and reports. No client class in a common server path.
- **Performance.** No block scan and no allocation per tick that the task does not name. The herd size of 20 is a test value: say in the report how each cost grows with the number of animals at 12, 20, 50 and 100, as an average and as the worst case. A check that is phased by the entity id is spread only on average. The target is a typical player's PC, never the lead's PC.
- **Numbers.** Every number of this plan is a start value for the playtest and a config or data value, or one named constant. A real-world speed is a reference only. The tuned herd values move unchanged, each with its comment: guard 0.6 ahead, velocity factor 0.2, turn limit 45°, path trust 15°, path hold 20 ticks, ghost grace 20 ticks, unstack after 10 ticks, make-way after 10 and 20 ticks for at most 40 with 60 between, yield limit 160 ticks, speed matching 0.033 and 7.5, hysteresis 0.05.
- **Text.** Every text that a player sees is a translation key. Write texts and comments in STE style, with the in-game effect first.
- **Not in this package:** taming, riding, other-mod compatibility, a migration of old test worlds, licence questions, a judgement of artist art, a multiplayer check.
- **Report.** Write `.superpowers/sdd/2026-12-23-f2.2-herd-travel/task-<n>-report.md`: what changed, each registry, GameTest, language or hook line for the group's owner, each removed unit test with its successor, each value that is a guess, how each cost grows, each plan or backlog change that the work needs, anything left open.
- **Plan status (controller).** In the same turn as each task commit: tick the task's steps in this file; update the milestone Status cell in `docs/project-plan.md`; update `tools/plan-tracker/status.json` and run `python tools/plan-tracker/build_tasks.py <out>`; commit the doc change. A subagent never edits `docs/plan/` or `tools/plan-tracker/`: it lists the changes in its report. A claude.ai page that the controller cannot edit goes into the hand-back by its title, for Claude 1.
- **Lead.** Messages to the lead are a few short lines, with the in-game effect first. A playtest line names only what a person must judge, never a multiplayer or other-mod check. No test jars for this package alone unless the lead asks; then raise `version` in `gradle.properties` first.
- **Beside F2.4 (Appearance).** F2.4 may run in another worktree at the same time. By D795 a skin set may have its own height, walk and run speed and turn rate, and two skin sets have their own model. Only F2.4 edits the renderer, the layers, textures, models, `SpeciesProjection`, `DinoData`, `CloneRoll`, `BodyMass.profile` and `GenomeEffects`. Files that both touch, and the rule:

| File | F2.2 | F2.4 | Rule |
| --- | --- | --- | --- |
| `SpeciesData`, `SpeciesValidation`, the six species files, `docs/species-data-reference.md` | The blocks `body`, `movement`, `group` (Task 1) | `variants`, `look`, `eyeshine`, `growth.gender_size_weights` | Each edits its own blocks. Neither adds a key to a block of the other |
| `GrowthPass` | Task 8: the step from the movement box | The adult height of the skin set | F2.4 changes only where the adult height comes from |
| `Dinosaur` | Tasks 8, 11, 15, 21, 25: boxes, turning, hooks, need wiring, saved keys | Turn rate and run speed of the skin set, controllers, render fields | Each puts its logic in its own classes and one-line calls here. A merge keeps both sides |
| Turning, speed and size | Tasks 11 and 12 read them through one place each: `Dinosaur.maxTurnDegrees()`, `Dinosaur.turnRadiusBlocks()`, `Dinosaur.walkBlocksPerTick()`, `Dinosaur.runBlocksPerTick()`, `Dinosaur.bodySpine()`, `Dinosaur.bodyBox()`, `BodyMass.heightBlocks` | One accessor for the profile of a skin set | The package that merges second points these seven readers at the profile, one line each |
| `CarcassEntity` | Two lines: the body box (Task 8) | The look of the carcass | Both sides stay |
| The six species classes, `EntityInit` | Task 8: the movement box, the part type | Scale and bounds per model | The package that merges second checks box, trunk, `BodySpine` and bounds for the two Sorna models. F2.2 has one `BodySpine` per species |
| `GenomeGameTests`, `RoundTripCases`, `DinosaurFieldsTest`, `DebugStick` | Yes | Yes | Both sides stay |
| `GameTestInit`, `ModGameTestProvider`, `ModLangProvider`, the tag provider, `fabric.mod.json`, `NeoForgeGameEvents`, `ProjectNublarFabric` | Yes | Yes | Lists: both sides stay |
| `NublarConfig`, `docs/config-reference.md` | Keys in `SpeciesCoreConfig` (Task 2) | New client sections and the server sections `pigment`, `look` | Own classes, own sections |
| `common/src/test/required-tests.txt`, the protected files list | Yes | Yes, also removals | The package that merges second runs the two update tasks |
| The model and animation files | Read only | Yes | F2.2 never writes them |

  If there is a choice, groups 1 and 2 of F2.2 merge before F2.4.

## Shared names (exact; two or more tasks use them)

A name that a class of another package calls is public and is written here with `public`. A name with no `public` is called only inside its own package. For each class the comment names its package, its task and its callers.

```java
// A/BodySpine.java - Task 1. Sizes of an adult at size ratio 1, in blocks; a reader multiplies by BodyMass.sizeRatio.
// Callers: classes of E and S. A class of P never names a class of A: it asks Dinosaur or a class of S.
public record BodySpine(double noseReach, double chestReach, double hipReach, double tailReach, double halfWidth,
                        TrunkBox front, TrunkBox rear) {
    public record TrunkBox(double ahead, double side, double bottom, double top) {}  // a square; ahead < 0 lies behind the origin
    public double clearWidth();      // 2 x the larger of |ahead| + side / 2
    public double trunkLength();     // chestReach + hipReach
    public double chestRulePitch(BodySpine ahead);   public static BodySpine ofBox(double width, double height);   // ahead.tailReach + this.chestReach; ofBox: the spine of a species with none: both trunk boxes are one square of the box width round the origin, from 0 to the box height, half width = width / 2, all four reaches 0
}
// A/LeafRule.java - Task 1
public record LeafRule(Mode mode, double breakFromGrowth) { public enum Mode { PASS, BREAK, SOLID } }
// A/SpeciesData.java - Task 1 (new public accessors; every key is optional in a pack file). Callers: classes of E and S
Optional<BodySpine> spine() of the record Body;  // SpeciesData.body() is an Optional<Body>, and a class of A does not know the box of the species class: Dinosaur.bodySpine() (Task 8) takes BodySpine.ofBox of the movement box when the file has no body block or no spine
double movement().turnRadiusBlocks();           // at the run; 0 = no limit
Optional<Double> movement().adultStepHeightBlocks();   // Optional<Double>, as every optional key of these records: a record accessor has the type of its codec field
LeafRule movement().leaves();                   // default PASS, 0
boolean movement().breaksLogsOnCharge();        // default false
int movement().pathNodeCap();                   // default 200
boolean group().roamsFreely();                  // default true; false = a roaming journey only when the home area lacks food or water (A15)
Optional<Integer> group().bandLimit();  int group().bandSize();  double group().bandGapBlocks();   // no limit = never bands, and then nobody reads the other two; a limit with no size: the size is the limit; no gap key: 12
Optional<Double> group().pitchOpenBlocks();  Optional<Double> group().pitchTightBlocks();

// J/config/SpeciesCoreConfig.java - Task 2: one public accessor per key, named as the key in camel case, on the instance that NublarConfig.species() gives. Callers: classes of E
// E/TravelKeys.java - Task 2: the one place where a class of S or P reads a key of this package. Each method passes on to NublarConfig.species()
public static int pathBudgetPerTick();  public static double pathInvalidateRangeBlocks();  public static int pathGateLookaheadNodes();
public static double pathGateAlignBlocks();  public static double pathGateLateralBlocks();
public static double stuckSnapReachBlocks();  public static int roomFillCellsPerTick();  public static int roomRefillGapTicks();
public static double newcomerRadius();  public static int newcomerScanMax();
public static double companionPickRadius();  public static double companionTogetherRadius();
public static int companionPickCandidates();  public static int companionPickIntervalTicks();  public static int companionApartTicks();

// E/Dinosaur.java - every name is public. Callers: classes of S, P, G and the behaviour packages
public EntityDimensions bodyBox();              // Task 8: the F2.1 box at this animal's size; hits, clicks, carcass, death experience
public EntityDimensions adultBodyBox();         // Task 8: the F2.1 box of an adult at size ratio 1, the same in both size modes; BodyRoom multiplies it by the ratio that it tests
public double spacingWidth();                   // Task 8: the one width for spacing between animals, the herd radius, the join reach: the body box width. Task 18 (hook in Task 21): the movement box width
public boolean isCharging();                    // Task 8: false in play; E/ChargeFlag.setForTest(Dinosaur, boolean) sets it (public, for G)
public BlockFilter blockFilter();               // Task 11 hook for Task 9: cached; rebuilt on a growth step, a data reload, a run or charge change
public TurnIntent getTurnIntent();              // Task 11: E/TurnIntent { NONE, LEFT, RIGHT }, synced by TURNING_LEFT_STATE and TURNING_RIGHT_STATE
public boolean isStandingOnPurpose();           // Task 15 hook for Task 16
public BodySpine bodySpine();                   // Task 8: the species' spine, or BodySpine.ofBox of the adult movement box when its file has none; the one reader of trunk and reach
public double turnRadiusBlocks();               // Task 11: the species' turning circle at the run; the one reader
public double walkBlocksPerTick();  public double runBlocksPerTick();   // Task 11: the animal's own walk and run ground speed; the one reader for circle, step and brake
public boolean hasWaterInReach();               // Task 21: its water memory holds a place (water within 20 blocks)
public boolean hasFoodInReach();                // Task 21: a possible prey among the animals that it sees, a feeder of its feeder memory that holds its food, or a carcass with meat within 20 blocks (one entity query)
public boolean reachIsLoaded();                 // Task 21: the land within 20 blocks is all loaded (one test, no block read); when it is not, nothing counts as missing

// E/BlockFilter.java - Task 9. It lies in E, so that classes of S and P may name it
public interface BlockFilter { Pass of(BlockState state); enum Pass { PASS, BREAK, SOLID }
    default boolean readsAsAir(BlockState state) { return of(state) != Pass.SOLID; }
    BlockFilter VANILLA = state -> Pass.SOLID; }
// S/BlockReads.java - Task 5 moves the static block tests here; Task 9 gives each a BlockFilter parameter. Callers: classes of S, P and E
public static VoxelShape shape(BlockGetter level, BlockPos pos, BlockState state, BlockFilter filter);   // the one reader of a collision shape for herd, path and IK code
public static double groundTop(BlockGetter level, BlockPos pos, BlockFilter filter);                      // Task 9: the one ground finder
// E/LeafShapes.java - Task 9: the common entry of the two loader mixins on LeavesBlock
public static @Nullable VoxelShape shapeFor(BlockState state, CollisionContext context);          // null = vanilla's shape
// E/PathCosts.java - Task 14: the species' node cap for the search code of P
public static int nodeCap(Dinosaur animal);

// S/TurnCircle.java - Task 11 (pure). Dinosaur.setYRot calls the first
public static double allowedTurnDegrees(double groundSpeed, double walkSpeed, double runSpeed, double radiusBlocks, double topRateDegrees);
static double radiusBlocks(double groundSpeed, double allowedTurnDegrees);   // 57.3 x speed / degrees
// S/TurnRoom.java - Task 11 (pure on a block view). Callers: S
static boolean hasRoom(BlockGetter level, BlockFilter filter, BodySpine spine, double sizeRatio, Vec3 feet, float yawNow, float yawWanted);
// S/TurnGate.java - Task 11. Callers: S
enum Verdict { WALK, WALK_SLOWER, STEP_TURN, REVERSE }   // STEP_TURN and REVERSE are "on purpose" for the stuck detector
// S/SpeedStep.java - Task 12: one per animal, held by the move control; it keeps the speed at which a braking began. Callers: S
double next(double wanted, int accelerationTicks, int brakingTicks);   // the ground speed of this tick
void stoppedByGuard(double realSpeed);  boolean isMoving();  void setExempt(boolean exempt);
// S/BendBrake.java - Task 12 (pure). PathFollow calls it
public static double speedLimit(Path path, Vec3 feet, double brakingDistance, DoubleUnaryOperator radiusAtSpeed, double walkSpeed, double runSpeed);   public static double rollBlocks(double groundSpeed, int brakingTicks);
// S/CornerCost.java - Task 14 (pure). The node evaluator calls it, because a class of P may not read BodySpine
public static float stepCost(Dinosaur animal, BlockGetter level, @Nullable Node before, Node from, Node to);   // 0, 4 or 8

// L/SearchResult.java - Task 6: the three ends of a search request
public enum SearchResult { PATH, REFUSED, FAILED }   // PATH: a path came back, whole or partial (Path.canReach() says which). REFUSED: no search ran; the request is still open
// L/SearchControl.java - Task 6. FenceAwareNavigation implements it and passes each call on to PathSearch or PathFollow.
// It is the only way in which a class outside P talks to the search: the walk behaviour, the ledge and bank searches, herd code, the Debug Stick, the route command, GameTests
public interface SearchControl {
    static @Nullable SearchControl of(Mob animal);                        // Task 6: the animal's navigation; null when it is not the mod's
    SearchResult lastResult();                                            // Task 6: of the newest request (PATH or FAILED). Task 14 adds REFUSED
    void setJourneyLimits(BlockPos goal, double jumpRiseBlocks, boolean swimAllowed);   // Task 14, for Tasks 19, 21, 22: for every search to this goal; a rise of 0 = no jump. Set again with lower limits, it gives up a path in use to that goal whose rest breaks them
    void clearJourneyLimits();                                            // Task 14, for Task 21
    double jumpRiseBlocks();                                              // Task 14, for Task 21: the highest rise that this animal jumps now; 0 = it has no jump
    @Nullable Path searchAvoiding(BlockPos target, BlockPos blocked);     // Task 14, for Task 16
    void withdrawRequest();                                               // Task 14: the open request of this animal leaves every line (a cancelled ask, a walk that was given up)
    boolean requestReplacement();                                         // Task 17: one new path to the same goal
    RouteReport inspect(BlockPos target);  @Nullable BlockPos lastCutCorner();  int ticksSinceCutCorner();   // Task 27: read-only; the corner is null and the age -1 with none in the last 200 ticks; L/RouteReport is a record of vanilla values
}
// L/SearchCount.java - Task 6 (test-only switch; one flag test per search while off). Callers: P, S, the behaviour packages, G
public enum Outcome { FOUND, PARTIAL, UNREACHABLE, REFUSED }      // REFUSED: by a gate or by the throttle; never a failure
public static void enable(boolean on);  public static void record(Mob mob, long gameTime, Outcome outcome);
public record Search(UUID animal, long gameTime, Outcome outcome) {}  public static List<Search> searches();   // the read side; each enable(true) needs one enable(false)
public static void compareCache(boolean on);  public static long blockReads();   // Task 14: the two test switches of the column cache
// P/PathSearch.java, P/PathFollow.java - Task 6 moves the search side and the walk side here. Callers: classes of P only

// W/SearchAdmission.java - Task 14: one gate = so many searches per tick, first asked first served. Callers: P, S, the route command, G
public SearchAdmission(int perTick, int ticksBetweenGrantsOfOneAsker);
public static SearchAdmission of(ServerLevel level, int perTick);                      // the gate of a level; the caller gives the value of ai.path_budget_per_tick in this tick
public static boolean admitAll(UUID asker, long gameTime, SearchAdmission... gates);   // true: one place of each gate is spent, now. false: none is spent, and the asker waits in the line of the first gate that had no place
public static boolean admitNoQueue(UUID asker, long gameTime, SearchAdmission... gates);   // as admitAll, but a refused asker is put into no line (the inspect search of the route command)
public static void withdraw(UUID asker, SearchAdmission... gates);   // takes the asker out of each line; the time of its last grant stays, and no other asker moves. Two more public methods of one gate: void restartWait(UUID asker, long gameTime) starts its time between two grants again, with or without a grant before (the guard ended its fallback path: HerdMoveControl.holdPath, FallbackBudget.holdEnded today); void forget(UUID asker) drops the asker and that time (it left the herd: DinoGroup.remove)
// W/LevelWork.java - Task 15: one queue per level, 8 units per tick, run to its end before the last save
public static LevelWork of(ServerLevel level);  public void add(Unit unit);  public int waiting();
public static void everyTick(Consumer<ServerLevel> step);    // a class registers its per-level step in its own static initialiser; no loader edit
// W/FenceReports.java - Task 17: block and wire changes that no block update tells
public static void report(ServerLevel level, BlockPos pos);
public static void listen(BiConsumer<ServerLevel, Collection<BlockPos>> listener);   // called once per tick and level with the positions since the last call
// W/ChunkLoads.java - Task 7: the loaders tell each chunk load; it does nothing while nobody listens
public static void loaded(ServerLevel level, ChunkPos pos);  public static void listen(@Nullable BiConsumer<ServerLevel, ChunkPos> listener);

// S/LevelBodies.java - Task 18: the snapshot of one level and tick, with the grid. Callers: S, G
public static LevelBodies of(ServerLevel level);
public void forEachNear(double x, double z, double radius, Consumer<Body> visitor);   // the cells that the radius covers, then the real distance to the radius; no other filter
public record Body(int entityId, UUID id, DinoGroup herd, double x, double y, double z, double vx, double vz, float yaw, double sizeRatio, BodySpine spine, double massKg, boolean resting, boolean tight, boolean wantsToMove, boolean onFallbackPath) {}   // id: rank, slot and band look-ups go by UUID; tight and wantsToMove: the answers of the body's own move control, as GroupManager.bodiesOf reads them today (118 to 121). The hard minimum and HerdSpacing.asksToMakeWay need both
// S/HerdBodies.java - Task 18: one herd's part of the snapshot; DinoGroup.bodies() still gives it, with the methods that today's callers use (count, index, rank order)
// S/HerdSpacing.java - Task 18. Callers: S, G
public static double trunkGap(Body a, Body b);                  // blocks between the two trunk capsules; below 0 = overlap
public static double chestBehindTail(Body follower, Body ahead);       // blocks from the follower's chest to the tail tip ahead; below 0 = overlap
static double spacingBoxWidth(Dinosaur animal);                 // Task 8, until Task 18: the width of the clearance box of the body box (ClearanceBox.of with bodyBox()); 1.25 for a Gallimimus
static boolean yields(Body walker, Body other);                 // own herd: rank; other herd: the lighter yields, then the higher entity id
// S/LeaderTrail.java - Task 19. Callers: S
public enum Mark { NONE, JUMP, SWIM }   Mark markAt(double arc);  double jumpRiseAt(double arc);  int capacity();
// S/Band.java - Task 4 makes it (one band = the whole herd); Task 19 gives it its rules
// S/MateView.java - Task 19 (pure). Callers: S
static boolean sees(double headingX, double headingZ, double offsetX, double offsetZ);             // 120 degrees to each side
static boolean meanOffset(double[] offsetsXZ, double[] weights, int count, double[] out);          // false when the weights sum to 0
// S/PathAsk.java - Task 19: how herd code asks a path itself and hands it to the walk behaviour. One per asker (a follower, a leader). Callers: S
enum State { IDLE, PENDING, TAKEN, FAILED }
State ask(Dinosaur animal, BlockPos goal, float speed, int closeEnough, boolean mustReach);   // at most one request per tick. PENDING: refused, nothing changed, ask again. TAKEN: the navigation has the path and the walk target is written
void cancel();  State state();
// S/HerdSteering.java - Task 18: void setSwimAllowed(boolean allowed);   // for Task 21: the trail ahead is marked SWIM
// S/FallbackBudget.java - Task 20: the two gates of one herd. PathSearch calls it
public static SearchAdmission[] gatesOf(Dinosaur animal, BlockPos goal);   // the herd gates that a search of this animal to this goal must pass, in the order of asking; empty for an animal with no herd
// S/HerdNeeds.java - Task 21. The brain lists of Dinosaur call it
public enum Need { WATER, FOOD }   public static boolean mayLeaveFor(Dinosaur animal, Need need);
// S/HerdYoung.java - Task 31. Callers: S, G
public static @Nullable DinoGroup herdOf(Dinosaur young);  static void forEachYoung(DinoGroup herd, Consumer<Dinosaur> visitor);  static void forEachYoungOf(Dinosaur adult, Consumer<Dinosaur> visitor);   // the second one also for an adult with no herd (Task 21, D1094)
// S/HerdCounters.java - Task 28: the read points of the herd code. Each call tests one field and returns while no sink is set. The collector is G/HerdCounterLog
public interface Sink { void steered(Dinosaur member, int headingAgeTicks);  void bodyTests(int count);  void herdTick(long nanos); }
public static void listen(@Nullable Sink sink);
static void steered(Dinosaur member, int headingAgeTicks);   // once in each tick in which a member steers by a heading: 0 when the heading is of this tick
static void bodyTests(int count);   // one body test = one other body that a member is compared with in one of the six questions crowder, blocker ahead, nearest ahead, any within, crowded by, inside
static void herdTick(long nanos);
// S/HerdRoster.java - Task 4 makes it; Task 20: int version();  int indexOf(UUID member);
// S/GroupManager.java - Task 20: static void onJoin(JoinListener listener)
// S/DinoGroup.java - Task 26: public UUID id();   // the one herd id; Dinosaur saves it. Code at run time passes the DinoGroup itself
// S/DinoGroup.java - Task 19, a line for Task 21: public JourneyState.Phase journeyPhase();   Task 4 makes, Task 19 keeps for bands: public double blocksFromSlot(Dinosaur member);   // from the member's place to its slot now; NaN when it has none. Callers: S, G, the client scenes (slotDistanceOf is another number: how far the slot lies behind the leader)
// S/LeaderJourney.java - Task 21: static double roamJumpLimit(DinoGroup herd);   // the jump limit of every roaming search of the herd: the leader's legs and the followers' fallback paths. Task 22: 0 unless the pen record reads open and is not stale
// S/JourneyState.java - Task 4 makes it; Task 21: public enum Phase { NONE, CALLING, WALKING, WAITING, PAUSED, GATHERING, SETTLING }

// S/RoomRecords.java - Task 22 (BD-25 parts B to D). Callers: S, the Debug Stick, G
public static @Nullable RoomRecord peek(Dinosaur animal);     // cached only; starts no fill
public static @Nullable RoomRecord recordFor(Dinosaur animal); // may queue one fill
public static void onChange(Consumer<RoomRecord> listener);   // for F2.17
// S/RoomRecord.java (public): Result result() (COMPLETE, OPEN, UNKNOWN); boolean contains(BlockPos cell); LongSet boundary(); int floorCells(); int cells() (all traversed cells, for the line "floor 1,151 of 1,420 cells"); int version(); boolean stale(); long measuredAt()
// S/GapTurns.java - Task 23. Callers: S
static boolean mayEnter(ServerLevel level, DinoGroup herd, BlockPos gap);
```

Saved keys, all in the `projectnublar` compound through `E/NublarSaveContainer`: `companion` and `companion_apart_since` (Task 25), `herd`, `herd_apart_since` and `herd_social_factor` (Task 26). New synced data: none; the two turn flags exist.

---

## From "Technical choices"

- **Package pairs (`ArchitectureTest`, the frozen cycle rule).** The test fails on each pair "X names a class of Y" between two packages of the dependency circle that its store (`common/src/test/archunit-store/49e7ef4c-20c0-47e3-84c7-d6896686f686`) does not hold. The new code uses only these stored pairs: `E` → `A`, `config`, `S`, `P`, `E/ai/behavior/action`, `E/ai/behavior/need`, `E/ai/task`, `E/ai/sensor`, `E/animation`, `registry`, `util`. `S` → `A`, `E`, `E/animation`, `registry`, `util`, the root package. `P` → `E`, `S`, `registry`, `util`. `E/ai/behavior/action` → `E`. `E/ai/behavior/need` → `E`. `E/ai/task` → `E`, `S`, `A`. `E/animation` → `E`, `S`. `E/ai/sensor` → `E`, `block/entity`. `G` → `E`, `S`, `A`, `config`, `data`, `item`, `block`, `block/entity`, `registry`, `util`, the root package. `item` → `E`, `S`, `A`. `registry` → `E`. The three block packages of the fence name each other. Every package may name `L` and `W`: they name no class of the mod, so they lie on no circle. The command package is named only by the loaders, so it may name `E`, `L` and `W`. Pairs that the store does not hold, and that no task writes: `P` → `A` or `config`; `S` → `P`, `config` or a block package; `E` → `block/api/fence`, `block/entity` or `G`; a behaviour package → `S` or `P`; `G` → `P`, a behaviour package, `E/animation`, `block/api/fence` or the command package; `item` → `P`; a package under `G` that names `E`. How each need is met:

| Need | Way |
| --- | --- |
| A class outside `P` asks a search or reads its end: the walk behaviour, the ledge and bank searches, the leader, the follower, the stuck ladder, the Debug Stick, the route command, a GameTest | `L/SearchControl`, which the navigation implements, as `L/NeedWalkNavigation` does it today. Ends as `L/SearchResult`, counts in `L/SearchCount`, pins and reports as `L/RoutePins` and `L/RouteReport` |
| A class of `S` or `P` reads a config key | `E/TravelKeys`; the pattern is `E/ReverseLimits` |
| A class of `P` reads species data: the node cap, the nose and tail reach | `E/PathCosts.nodeCap`; `S/CornerCost` |
| `BlockFilter` for classes of `S`, `P` and `E` | It lies in `E` |
| The path walk tells the turn gate "before an edge or a hazard" | `PathFollow` gives it to the move control with the wanted position (`P` → `S`) |
| The fence classes report; the navigation and the pen records listen; a GameTest reads | `W/FenceReports` |
| The admission, the work queue, the chunk-load hook | `W/SearchAdmission`, `W/LevelWork`, `W/ChunkLoads` |
| The pen records need `Dinosaur` and `BodyFit`, and `S`, the Debug Stick and GameTests read them | They lie in `S` |
| The herd counters | The hook is `S/HerdCounters`; the collector `G/HerdCounterLog` listens |
| Test tools | They lie in `G` itself |
| The look at a newcomer in `E/ai/behavior/action/DinosaurLookAtTarget` | It reads the queue through `Dinosaur` |
| A GameTest runs the route command | By its command text |
| A new class of `E`, `P`, `L` or `W` writes a log line | Its own logger, as `E/NamedVariantLog` has it; `Constants.LOG` would be a pair with the root package |

