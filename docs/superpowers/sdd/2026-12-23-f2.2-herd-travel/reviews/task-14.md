# Review of Task 14 of F2.2: searching a path

Judged: the frozen tree `/tmp/claude-0/s/710832795560/scratchpad/t14/treeC`; line numbers are its. It compiles with `jc.sh`. The six unit test classes of the report: 31 of 31 pass. I ran no GameTest.

"Read" = seen in the code. "Run" = I ran it with the real classes, outside the game. "Likely" = my explanation.

## MUST FIX

**1. Animals with two askers in one tick can block each other's searches, while all 4 places of the tick stay free.** `PathSearch` 286, 340 to 360 (`dropOpenRequestsForOthers`).
- Read: a request for another goal takes the animal out of the line, and it starts again at the end. Two behaviours of one animal can both ask in each tick, and then it never gets on in the line. The first 4 of the line hold all places of the tick, but when their turn comes they leave the line too.
- Read, the pairs: `ChaseWalk` (82) asks in each tick while its walk is refused. `ClimbOutOfWater` (85 to 91) asks in each tick after its first refusal, in each swimmer with no path. `SeekBank.search` asks in each tick and keeps the walk target, as the task says, so `ChaseWalk` goes on asking.
- Run (real `SearchAdmission`, the drop rule of `PathSearch` copied, all places taken in the first tick): 4 such animals are served in the next tick. 5, 6 and 12 of them get no search in 600 ticks. One such animal among 4 to 12 others that ask in every tick gets none in 600 ticks either.
- In the game it ends when a behaviour gives up: `SeekBank` after 200 ticks, `ClimbOutOfWater` after 600. Until then these swimmers find no way out. It needs 5 such animals at once, or a level where others ask all the time. I did not measure how often that comes.
- Line not met: "when many animals want a path in one tick they get it over the next ticks". The rule "a new request never takes the place of an old one" is built as written; the task did not think of two askers.
- Proposal: when the request that waits has asked in this same tick, the second one reads REFUSED and leaves the line alone. Run with that rule: 5, 12 and 50 such animals are all served, the last at tick 2, 3 and 13. An animal that really changes its goal still starts at the end.
- GameTest to add: six swimmers with `ChaseWalk` and `ClimbOutOfWater` and a refused walk target, budget 4; each has a path within 10 ticks.

**2. The price of the avoided cells is a wall in open ground, and the test scene was made smaller until it passes.** `FenceAwareNodeEvaluator.priceOf`; `PathSearchGameTests.withItsOnlyRouteThroughTheAvoidedCellsTheSearchStillFindsIt` (1270 to 1278).
- Read: a way through a gap pays 16 three times (before, in and behind it), so 48. The search looks at all nearer places first, and it ends at 200.
- Run (real `TollPathFinder`, flat map, 8 neighbours): a fence line with one gap in a field of 60 x 60, goal 12 or 24 blocks away: found at once with no price, not found with it, and also not with 560 places. The first scene of the test (22 x 22): not found with 200, found with 560. The new scene (11 x 10): found.
- In the game: the stuck ladder asks this search. It gets a path that ends before the gap, and `StuckLadder.askPath` walks it with no `canReach` test, so the animal gives up a good route.
- Lines not met: "A cost is never a wall", "with its only route through the avoided cells the search still finds it". The report names it under "Known limits", but it narrows the task, so the controller or the lead must decide.
- Proposal: pay 16 once per crossing. Run: the 22 x 22 scene and the field with 12 blocks are found with 200 places, the field with 24 blocks is not. So also: when the search with the price does not reach the goal, keep the path in use, or search once more with no price. Then put the first scene of the test back.

**3. A refused search takes the path away from an animal on a lead.** `FenceAwareNavigation` has no `moveTo` of its own.
- Read: vanilla's lead calls `getNavigation().moveTo(x, y, z, speed)` in each tick (`Entity` 561, `Leashable` 167, `PathfinderMob.closeRangeLeashBehaviour`). `PathNavigation.moveTo(Path)` sets `path = null` for a null path (186 to 190). So when the player goes a block on and the search is refused, the animal stops until it is served: up to 13 ticks with 50 animals in the line.
- Line not met: "A refusal is not a failure, at each caller". The list of the task does not name this caller.
- Proposal: override `moveTo(@Nullable Path, double)`: with a null path and `lastResult()` REFUSED keep the path in use and return false. No test covers it. GameTest: an animal on a lead, the holder walks, the places of the tick are taken.

**4. No unit test holds the reset of the step prices in the real evaluator.** `FenceAwareNodeEvaluator` 704.
- Run: I removed `this.steps.charges.takeBack()` at the start of `getNeighbors`. All 31 unit tests still pass. The report says that the fault "prices left on nodes" turns a test red; that holds for `Charges` only.
- Read: the mazes of `CornerCostTest` call `takeBack` themselves, and `aNodeThatPaidACornerCostStillServesAsTheSideOfADiagonalStepOfAWideBodyAndAsAJumpLanding` never touches the evaluator. I found no GameTest of the task that would see it: the corner tests use a Velociraptor, which is narrower than a block, and vanilla's side rule starts above 1 block. I did not run the GameTests on this fault.
- With the fault a wide body loses diagonal steps beside each place that paid a price.
- Proposal: a test through the real evaluator with a wide body, or move the call into a place that the unit test uses.

## NOTE

- **Askers that go away hold their places for 20 ticks.** Run: 8 animals wait and stop asking; the next asker gets a search at tick 21. For that second no dinosaur of the level gets a path. This is the rule of the task. Read: only the stuck ladder calls `withdrawRequest`; a dead or unloaded animal, or one whose walk target is cleared, does not. A call there would close it.
- **One tick off the ground costs the place.** `createPath` drops the open request before vanilla tests whether the animal can plan (286). `ChaseWalk` then asks for its detour (99 to 114), which is another goal, so the place and the kept second try are lost.
- **Journey limits and a goal in the air.** `PathSearch.run` (480) compares the limits with the goal after vanilla moved it down to the ground. A goal 2 or more blocks above the ground gets no limits, with no message. The callers of Tasks 19 and 21 must give a place on the ground.
- **Journey limits and a kept second try.** The first result that is kept was searched before the new limits. When the second try fails, it is given back even if it breaks them.
- **A refused ask does read blocks.** The report says none. `goalInLeaves` and `wouldSwimAtOneOf` read columns before the gate, for each goal. Small, but it grows with the animals that wait.
- **More fire on the way.** The opened hazard stays open for the whole path at 16 per place, so an animal that starts in a fire may also cross a second one later. The task allows it.
- **`LedgeSearch` in treeC also holds goals inland of a ledge.** That is not in the text of Task 14 and I did not judge it. Do not commit it as part of this task by accident.
- `BodyFit`'s own box test is not in `SearchCount.blockReads` (the report names it).

## Checked, no finding

- Cache: every answer depends only on its place, or has the feet and the rise in its key. It is emptied at the start and the end, also after an error. One per thread, no search runs inside another, questions from outside a search go past it, and a new level starts empty.
- Gates, the 20 tick rule, `admitNoQueue`, `withdraw`; the throttle; the kept second try with its goal, walk target and prey; `recomputePath` keeps the path and its owed plan.
- `ChaseWalk`, `LedgeSearch` (its refusal part), `ClimbOutOfWater`, `SeekBank` after a refusal: no goal lost, no bank or ledge closed, no cannot-reach time written.
- Node cap of 200 on land and 560 at swim water, as the lead decided.
- Start cell: beside a wall, a fence or a wire, half over an edge, on a slab. It does not cross a straight fence or wall.
- Hazard prices are put back after the search, also after an error.
- Corner cost: in the score only, each step its own, no price in a straight lane where the body fits; about two block reads per sharp turn.
- Every test that the task names exists and is registered, and each new GameTest arms `ChunkLoadWatch`. The other changed F2.1 test (`WaterFenceGameTests`) was allowed by the controller. The archunit store is unchanged.
- Not checked: the Tyrannosaurus that swims to a player in a boat (open in the report, cause unknown), and any GameTest result of treeC.

# Re-review (fix round 2, treeF against treeC, changed lines only)

No MUST FIX. treeF compiles with `jc.sh`, and its six unit test classes pass (33 of 33). I ran no GameTest and did not wait for the game runs.

1. **Two askers: closed.** A second goal in the same tick reads REFUSED and leaves the line alone (`PathSearch.waitsForOther`). It is the rule that I ran before: 50 such animals are all served by tick 13. The open request is now dropped only when a new search would run, so one tick off the ground costs no place (my note).
2. **Avoided cells: closed, as the controller ruled.** Run with the real `TollPathFinder` and `entersAvoided`, flat map, cap 200: with one gap the way is found from 6 blocks before it (179 places) and from right before it (89); with a second gap 4 blocks aside both take that one. With 12 blocks before and 12 behind it is not found, and `searchAvoiding` then gives the path in use back when that goes to the same goal. The builder's addition is right: an animal that stands beside the cell pays on its first step. The test has its open field back.
   - 179 of 199 places is close to the cap: a goal some blocks farther is not found, and the animal keeps its path.
3. **Lead: closed.** `moveTo` with no path after a refusal keeps the path in use. `createPath` sets the result new for each request, so no old refusal is read there.
4. **Price reset: closed by the new GameTest with a Triceratops.** Run on the flat map with vanilla's side rule: 7.66 blocks as built, 9.24 without the reset, as the test says. The unit tests still do not see this fault; the GameTest must do it.
5. **Start of a swimmer:** `swimStart` is line for line that of F2.1 again.
6. **`noSwimmerPasses...`:** asks again only after a refusal, for 20 ticks at most, then checks "no way" once for each animal. The check is not weaker.
7. **Task 21:** `LedgeSearch` and `ClimbOutOfWater` are the files of treeA. No inland goal is in treeF.

Still open from the notes of the first review: askers that go away hold their places for 20 ticks; journey limits for a goal in the air; a kept first result against new limits; the report still says that a refused ask reads no block.
