# Task 14: searching a path (report)

Status: done, with fix round 2. Final tree: `/tmp/claude-0/s/710832795560/scratchpad/t14/treeI`.

## What changed

In game: when many animals want a path in one tick, 4 of them get it in that tick and the others in the next ticks, and none gives up its goal. A search on land looks at 200 places at most, so the game hitches less when a Brachiosaurus sets off. A wide animal beside a wall or in a doorway finds its way at the first search. An animal in cactus, powder snow or fire walks out. A long animal takes the corner with room for its neck and tail, and a tight one when there is no other.

| File | What |
| --- | --- |
| `W/SearchAdmission.java` (new) | The gate: places per tick, one line of waiting askers, several gates in one ask, asks with no line |
| `P/SearchCache.java` (new) | What one search knows of its blocks and columns; the count of block reads; the compare switch |
| `S/CornerCost.java` (new) | The price of a step whose nose or tail end lies in a block |
| `P/PathSearch.java` | All searches of a request run where vanilla calls its path finder. Admission, throttle, kept second try, node cap, journey limits |
| `P/FenceAwareNavigation.java` | Passes the new `SearchControl` members on; a refused new plan after a block change keeps the path |
| `P/FenceAwareNodeEvaluator.java` | The cache in each test, the start cell, the hazard escape, the step prices, the cap on land, no corner on top of a fence |
| `P/TollPathFinder.java` | Prices of steps that count in the score and not in the length |
| `S/PathProbe.java`, `S/NodeSupport.java`, `E/WaterNodes.java`, `E/PathCosts.java` | The parts that the cache and the limits need |
| `L/SearchControl.java`, `L/SearchCount.java` | The new members of "Shared names", and what the tests read |
| `S/LedgeSearch.java`, `need/SeekBank.java`, `need/ClimbOutOfWater.java`, `action/ChaseWalk.java` | A refusal is not a failure |
| `A/SpeciesData.java` (Javadoc), `docs/species-data-reference.md` | The text of `path_node_cap` (allowed by the controller) |
| `SearchAdmissionTest`, `SearchCacheTest`, `StartCellTest`, `CornerCostTest` (new) | Unit tests |
| `G/PathSearchGameTests.java` | 36 new GameTests |
| `G/WaterPathGameTests.java`, `G/ClimbOutGameTests.java`, `G/WaterFenceGameTests.java` | See "Old tests changed" |
| `G/GameTestInit.java`, `ModGameTestProvider.java` | The lines of Tasks 10, 13, 14, 15, 16 and 31 |

No unit test was removed. No language, tag or config line is needed.

## Differences from the plan

1. **The node cap holds on land only (the lead decided it, 2026-12-24).** A search that comes to water in which the animal swims looks at 560 places, or at `path_node_cap` when that is higher. Cause: at the swim price of 8 a search over 13 to 21 blocks of water needs about 230 to 380 places (my simulation). The multiplier of the plan gives the number for land; the evaluator ends the search there, because only it knows when a search comes to deep water. Tests: `aSearchOnLandBesideAShallowPondStopsAtTwoHundredPlaces`, `aSearchThatComesToDeepWaterLooksAtMoreThanTwoHundredPlaces`.
2. **No path round a corner on top of a fence** (asked for by the controller). Test: `aGallimimusOnAFenceGoesOverTheCornerPostAndNotAcrossTheCorner`.
3. **The second try runs inside the call of the path finder.** So vanilla notes a goal only for a path that the request gives. After a refused second try the goal and the stuck clock are those of the path in use, with no extra code.
4. **A new plan after a block change waits** while a request for another goal stands in the line. Else it would take that place.
5. **Swimmers keep the start of F2.1.** I first gave them the new start cell too. That broke the still boat (see "Fix round 2"), and the plan names only vanilla's start on land.
6. **More members for tests:** `SearchCount.bypassCache`, `visitedNodes`, `isOn`, `noteWork`; `SearchControl.isRefused(Mob)`.
7. **`BodyFit`'s shared fit test is not in the count of block reads.**
8. GameTests that the plan does not name: powder snow, fire, `aRefusedPlanAfterABlockChangeKeepsThePathAndRunsInTheNextTick`, the two of point 1, the one of point 2 and the four of fix round 2.

## Old tests changed

All four asked for a way to another goal in a tick in which a search of the animal had failed. The throttle of the plan refuses that. The first two are named by the plan, the controller allowed the other two. Each check is as before.

- `WaterPathGameTests.afterASecondSearchThatFailsTheNextOneForTheGoalWaits40Ticks`: the last ask comes one tick later.
- `ClimbOutGameTests.oneSearchRunsAtMostSixPathTests`: the second ask comes one tick later, and the animal has no behaviours from the first ask on.
- `WaterFenceGameTests.aSwimmerInTheCellOfTheWirePlansNoWayThroughIt`: the three walks start one tick later.
- `WaterFenceGameTests.noSwimmerPassesALowSecurityFenceAtTheBank` (and the one for the High Security fence, which shares the scene): the animals keep their behaviours, so a search of their own can fail in the tick of the test. It depends on the entity id. The test asks until the search is not refused, for 20 ticks at most, and then checks "no way to the bank" once.

## What the cap of 200 places means on land

**Correction.** I first told the controller that an animal finds a way round a wall up to 19 blocks wide now and 29 to 35 before. That was wrong: my simulation left out a rule of vanilla. A step into a place writes its walked length anew, also when it comes by a worse way, and a place beyond the length limit (43 blocks: 35 and the toll for two banks) is refused. With that rule the simulation gives the same number of places as the game in the one scene that I could compare (109).

With it, on flat open land (goals 12 and 24 blocks away):

- **Round a wall and to a gap aside, 200 and 560 places give the same reach:** a wall up to 20 or 14 blocks wide, a gap up to 10 or 7 blocks aside. The length limit ends these searches, as in F2.1. The cap takes nothing away here.
- **Only a price in the only way makes the cap count.** With 16 in the only gap of a long wall (the avoided cells of the stuck ladder) the goal may be 12 blocks away, with 560 places 38. With 8 (a tight corner for the neck and the tail, or an edge) it is 30 against 38. With 4 there is no difference.
- Measured in the game: a Brachiosaurus that a test makes 3.0004 blocks wide needs 201 places up a path of slabs with two edges of 8. The real one is 2.37 wide; a body 3 columns wide needs 14.

**The corner price does not flood open land.** Only a turn of more than 45 degrees pays, and the way round a wall has none. In a scene of Task 17 (a lane 4 blocks wide, a fence to row 15) the game finds no way with the price and none without it, after 109 places each time and with no cap. The length limit ends it; F2.1 has the same rule. Without the limit the simulation finds the way in 77 places.

## Values that are guesses

- The price of a place in the hazard that the animal stands in: 16 (the plan: at least 8).
- The ends of the body for the corner price lie at the middle height of the front and the rear trunk box.
- The first step of a path pays no corner price, because the search does not know the heading before it.
- A refused second try and a refused round of ledges are kept for 20 ticks.
- An avoided cell counts also one block higher and lower.
- 560 places in water: the number of F2.1 for an animal that sees 35 blocks.

## How the costs grow

| | 12 animals | 20 | 50 | 100 |
| --- | --- | --- | --- | --- |
| Searches per tick, all dinosaurs of a level | at most 4 | 4 | 4 | 4 |
| Ticks until the last of them has its path, when all ask in one tick | 3 | 5 | 13 | 25 |

- A refused ask costs one walk over the line up to the first 4 askers, and vanilla's list of chunks for the search (no block reads). So 100 animals that wait cost 96 such lists per tick at worst.
- The cache lives for one search and is one per thread. It does not grow with the herd.

## Hooks for later tasks

- Task 20 puts the gates of the herd before the level's gate in `PathSearch.gates()`.
- Task 17: `SearchControl.setJourneyLimits`, `clearJourneyLimits`, `jumpRiseBlocks`; the closest place for a rule about limits is `PathSearch.run`.

## Fix round 2 (after the review)

1. **Two behaviours that ask in each tick.** When the animal asked for a way to one goal in this tick already and waits for it, a request for another goal in the same tick reads REFUSED and the line stays as it is. A goal that really changes starts at the end of the line in the next tick. The open request is dropped only when a new search would run, so one tick in the air costs no place any more. Test: `fiveAnimalsThatEachAskForTwoWaysInEachTickAllGetAPath`.
2. **The price of the avoided cells is paid once for each crossing.** Added to the ruling: an animal that stands in the rim at the start pays on its first step when that step stays inside. The stuck ladder names the cell right beside the animal, so with "from outside only" the straight way over that cell would cost nothing (my simulation: 7 blocks straight on, and no way round). When the new way does not reach the goal, the animal keeps the path in use. Tests: `withItsOnlyRouteThroughTheAvoidedCellsTheSearchStillFindsIt` (open field of 110 x 110, a wall with gaps, one animal 6 blocks before it and one right before the gap), `anAnimalKeepsItsPathWhenTheWayRoundDoesNotReachItsGoal` (24 blocks), and in `CornerCostTest` `aWayThroughTheAvoidedCellsPaysOnce`, `anAnimalThatIsHeldBesideTheAvoidedCellPaysToGoOverIt`.
3. **An animal on a lead** keeps its path when a search is refused (`FenceAwareNavigation.moveTo`). Test: `anAnimalOnALeadKeepsItsPathWhileItsNextSearchIsRefused`.
4. **The reset of the step prices in the evaluator.** Test through the real evaluator with a Triceratops: `aWideAnimalStillTakesSlantedStepsBesideAPlaceThatPaidAPrice`.

5. **The still boat** (`WaterGameTests.anAdultTyrannosaurusSwimsToAPlayerInAStillBoat`) was a fault of my search: 12 repeats without my files all arrived at tick 193 to 199, with them 7 of 13 runs failed. The hunter floats beside the bank. With the new start cell the first step of a stroll to the bank was done at once, so the animal kicked itself out of the water one tick before its hunt began. The start of F2.1 for swimmers is back.

`LedgeSearch.java` in the tree of this round holds only the lines of Task 14; the goals inland are Task 21's.

### For the owner of the two lists (Task 20)

`GameTestInit`, four new lines:

```java
        TEST_FUNCTIONS.register("fiveanimalsthateachaskfortwowaysineachtickallgetapath",
                () -> PathSearchGameTests::fiveAnimalsThatEachAskForTwoWaysInEachTickAllGetAPath);
        TEST_FUNCTIONS.register("ananimalonaleadkeepsitspathwhileitsnextsearchisrefused",
                () -> PathSearchGameTests::anAnimalOnALeadKeepsItsPathWhileItsNextSearchIsRefused);
        TEST_FUNCTIONS.register("ananimalkeepsitspathwhenthewayrounddoesnotreachitsgoal",
                () -> PathSearchGameTests::anAnimalKeepsItsPathWhenTheWayRoundDoesNotReachItsGoal);
        TEST_FUNCTIONS.register("awideanimalstilltakesslantedstepsbesideaplacethatpaidaprice",
                () -> PathSearchGameTests::aWideAnimalStillTakesSlantedStepsBesideAPlaceThatPaidAPrice);
```

`ModGameTestProvider`, in the environments with a changed config value:

```java
                    Map.entry(environment("fiveanimalsthateachaskfortwowaysineachtickallgetapath"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("ananimalonaleadkeepsitspathwhileitsnextsearchisrefused"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
```

and the tests. The first entry takes the place of the old one of the same name, because the test needs the field now:

```java
            new TestEntry("withitsonlyroutethroughtheavoidedcellsthesearchstillfindsit", HerdScenes.FIELD, 40,
                    environment("withitsonlyroutethroughtheavoidedcellsthesearchstillfindsit"), true, true),
            new TestEntry("ananimalkeepsitspathwhenthewayrounddoesnotreachitsgoal", HerdScenes.FIELD, 40,
                    environment("ananimalkeepsitspathwhenthewayrounddoesnotreachitsgoal"), true, true),
            ownGrowthTest("fiveanimalsthateachaskfortwowaysineachtickallgetapath", 40),
            ownGrowthTest("ananimalonaleadkeepsitspathwhileitsnextsearchisrefused", 100),
            ownGrowthTest("awideanimalstilltakesslantedstepsbesideaplacethatpaidaprice", 40),
```

### Fix round 2, for Task 17

The exact changes of the three files that Task 17 owns now, against tree C.

`E/ai/util/PathSearch.java`:

```diff
@@ -204,10 +204,14 @@
         private final float maxPathLength;
 
+        /** The second search with which this request goes on, or null for a new search. */
+        private final @Nullable KeptRetry kept;
+
         private boolean isRefused;
 
-        private Request(Goal goal, BlockPos start, float maxPathLength) {
+        private Request(Goal goal, BlockPos start, float maxPathLength, @Nullable KeptRetry kept) {
             this.goal = goal;
             this.start = start;
             this.maxPathLength = maxPathLength;
+            this.kept = kept;
         }
     }
@@ -284,7 +288,6 @@
         }
         Goal goal = this.goalOf(targets);
-        this.dropOpenRequestsForOthers(goal);
         BlockPos start = above ? this.mob.blockPosition().above() : this.mob.blockPosition();
-        Request now = new Request(goal, start, maxPathLength);
+        Request now = new Request(goal, start, maxPathLength, this.keptRetryFor(goal));
         this.request = now;
         try {
@@ -295,5 +298,5 @@
                 this.lastResult = found == null ? SearchResult.FAILED : SearchResult.PATH;
             }
-            if (found != null) {
+            if (found != null && !this.waitsForOther(goal, this.level.getGameTime())) {
                 this.leaveLine();
             }
@@ -318,5 +321,5 @@
         this.finder.setToll(toll);
         // A kept second search and a way round a cell are new ways to the goal of the path in use.
-        boolean mayGiveBack = this.keptRetry == null && this.avoided == null;
+        boolean mayGiveBack = this.request.kept == null && this.avoided == null;
         return this.navigation.searchAsVanilla(
                 targets,
@@ -337,4 +340,10 @@
     }
 
+    /** The refused second search of the walk to a goal, or null for none. */
+    private @Nullable KeptRetry keptRetryFor(Goal goal) {
+        KeptRetry kept = this.keptRetry;
+        return kept != null && kept.goal().isSameAs(goal) && this.isStillWanted(kept) ? kept : null;
+    }
+
     /** A new request never takes the place of an old one: that one ends. */
     private void dropOpenRequestsForOthers(Goal goal) {
@@ -342,8 +351,5 @@
             this.leaveLine();
         }
-        KeptRetry kept = this.keptRetry;
-        if (kept != null && !(kept.goal().isSameAs(goal) && this.isStillWanted(kept))) {
-            this.keptRetry = null;
-        }
+        this.keptRetry = this.keptRetryFor(goal);
     }
 
@@ -395,8 +401,9 @@
     private boolean admit(Request now) {
         long gameTime = this.level.getGameTime();
-        if (this.isThrottled(now.goal, gameTime)) {
+        if (this.isThrottled(now.goal, gameTime) || this.waitsForOther(now.goal, gameTime)) {
             this.refuse(now, gameTime);
             return false;
         }
+        this.dropOpenRequestsForOthers(now.goal);
         if (!SearchAdmission.admitAll(this.mob.getUUID(), gameTime, this.gates())) {
             this.waiting = now.goal;
@@ -424,4 +431,15 @@
     }
 
+    /**
+     * Whether the animal asked for a way to another goal in this tick already, and waits for it.
+     * Two behaviours can each ask in every tick. If the second one took the place of the first, the
+     * animal would start at the end of the line each time, and it would never get a way.
+     */
+    private boolean waitsForOther(Goal goal, long gameTime) {
+        return this.waiting != null
+                && this.waitingAskTime == gameTime
+                && !this.waiting.isSameAs(goal);
+    }
+
     /** The gates that a search of this animal passes, in the order of asking. */
     private SearchAdmission[] gates() {
@@ -444,5 +462,5 @@
             float visitedShare) {
         Request now = this.request;
-        KeptRetry kept = this.keptRetry;
+        KeptRetry kept = now.kept;
         if (kept != null) {
             Path way =
```

`E/ai/util/FenceAwareNavigation.java`:

```diff
@@ -103,10 +103,25 @@
     @Override
     public @Nullable Path searchAvoiding(BlockPos target, BlockPos blocked) {
+        Path inUse = this.path;
+        Path found;
         this.search.avoid(blocked);
         try {
-            return this.createPath(target, 0);
+            found = this.createPath(target, 0);
         } finally {
             this.search.avoid(null);
         }
+        boolean isOldBetter = found != null && !found.canReach() && inUse != null && !inUse.isDone()
+                && inUse.getTarget().distChessboard(found.getTarget()) <= 1;
+        return isOldBetter ? inUse : found;
+    }
+
+    /**
+     * Vanilla takes the path in use away when it gets no new one. A lead asks for a way in each tick, so an animal on
+     * a lead stood still whenever its search was refused. After a refusal it keeps its path.
+     */
+    @Override
+    public boolean moveTo(@Nullable Path newPath, double speedModifier) {
+        boolean isRefused = newPath == null && this.lastResult() == SearchResult.REFUSED;
+        return !isRefused && super.moveTo(newPath, speedModifier);
     }
```

`E/ai/SearchControl.java`:

```diff
@@ -53,10 +53,12 @@
     /**
      * Searches a new way to a place that goes round one cell, also when the animal walks to that
-     * place already. A step onto the cell or beside it costs 16 more, so the search still takes the
-     * only way there is.
+     * place already. A way over the cell or beside it costs 16 more, once for each time that it
+     * comes there, so the search still takes the only way there is. When the new way does not reach
+     * the place, the animal keeps the path that it walks to it.
      *
      * @param target the goal
      * @param blocked the cell, as a place of a path
-     * @return the path, or null when there is none now ({@link #lastResult} says why)
+     * @return the new path or the one in use, or null when there is none now ({@link #lastResult}
+     *     says why)
      */
     @Nullable
```

## Runs

- Unit tests by plain java: `SearchAdmissionTest`, `SearchCacheTest`, `StartCellTest`, `CornerCostTest`, `TollPathFinderTest`, `FenceAwareNavigationTest`: 33 of 33 green. `ArchitectureTest` 3 of 3 with the store unchanged. Both on tree I.
- Faults put into the code one at a time for the unit tests: nine, each turns at least one test red. One was not seen at first, so I added `aSilentAskerThatComesBackBeforeTheOthersAlsoStartsAtTheEnd`.
- Fabric, tree F (my 36 GameTests, all swim, water, river, bank, ledge and path tests, 12 repeats of the still boat): 242 of 243 passed. The one that failed, `aSwimmerWhoseClimbOutSearchIsRefusedAsksAgainInTheNextTick`, was a fault of the scene: by its entity id the swimmer could search before the crowd had taken the places. Changed in tree I.
- Fabric, tree I (the tests about a refused search and their neighbours, that one among them): 18 of 18 passed. Tree I differs from tree F only in `PathSearchGameTests`.
- Fabric, tree G (tree F with one fault for each point of the review): the five tests of fix round 2 all failed, as they must.

## Measured

- A search of an adult Brachiosaurus over 24 blocks round a wall: 41 places, 6,557 block reads with the cache and 33,357 without it, on the same path.

## Open

- **For the backlog: a way that is there is not found because of vanilla's walked length** (see "What the cap ..."). A route of about 30 blocks out of a lane fails at a limit of 43. F2.1 has it too. A fix would be to keep the walked length of the best way in `TollPathFinder`; I did not try it.

- **A hunter that climbs out of the water takes an older path for the way to its prey.** While the animal kicks itself onto a bank or jumps, a request gives the path in use back, also for another goal, and reads PATH (the rule of Task 6). `ChaseWalk` then walks that path to its end, 50 to 90 ticks in the trace, before it asks again. F2.1 has the same code; I did not change it. A fix would be a few lines in `ChaseWalk.attemptNewPath`: when the answer is the path in use and it leads elsewhere, answer false and ask again in the next tick.
