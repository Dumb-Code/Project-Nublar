# Task 6 report: split of FenceAwareNavigation, search counter, search entry

State: DONE. Nothing was compiled or run (no Gradle, no javac for builders). Checked by reading twice, by an import check, and by a comparison of the old class with the three new ones, statement by statement.

## What changed

- `P/PathSearch.java` (new): the search side, moved. It also holds the two counter points and the result of the newest request.
- `P/PathFollow.java` (new): the walk side, moved.
- `P/FenceAwareNavigation.java` (623 to 245 lines): the overrides stay and pass on; it implements `SearchControl`; `reachRange` and `swimReachRange` stay and pass on to `PathSearch`. It gives vanilla's search and vanilla's protected fields to the two classes through package-private methods. The list of changes in its Javadoc moved to the class that does each one.
- `L/SearchResult.java`, `L/SearchControl.java` (`of`, `lastResult`), `L/SearchCount.java` (new).
- `T/entity/dinosaur/ai/SearchCountTest.java`, `G/PathSearchGameTests.java` (new).

## The move: what is not letter for letter the old code

- A method that read `this.path` more than once now takes the path as a parameter or a local value.
- `followThePath` keeps the reach in a local value and writes vanilla's `maxDistanceToWaypoint` once, not twice.
- The part of `tick` that aims at the next place while the body falls to its take-off place is `PathFollow.aimAtNextPlace`; the part after `super.tick()` is `PathFollow.steer`.
- `isInAir` and `recomputePath` stay in the navigation: both sides use the first, and the second is an override.

## New: not a move

- The navigation overrides `createPath(BlockPos, int)` too: it calls `PathSearch.beginRequest`, then vanilla. Reason: `GroundPathNavigation.createPath` gives null for a goal in a chunk that is not loaded, before it comes to the 5-parameter method. Without this `lastResult()` would keep the result of the request before. The task text names three cases with no path; this is a fourth, and it reads FAILED.
- **For Task 14:** set REFUSED in the 5-parameter `createPath`. `beginRequest` runs before it, so it does not overwrite REFUSED.
- `lastResult()` is FAILED before the first request.

## SearchCount: the read side (Shared names has none)

- `public record Search(UUID animal, long gameTime, Outcome outcome)`; `public static List<Search> searches()`: a copy, in the order of the runs.
- Each `enable(true)` needs one `enable(false)`; the last one empties the list, so read before it. Reason: tests of one environment run at the same time, and a plain switch would stop the count of a neighbour test.
- A test that fails leaves the count on. That costs memory only.
- Task 28 asked for the names and has them. Until Task 14 nothing records REFUSED, so its "longest wait" is 0 in the baseline.

## Each place that asks a path for a dinosaur

The path finder of a dinosaur has two callers: vanilla's `PathNavigation.createPath`, reached only through `FenceAwareNavigation.searchAsVanilla`, and `PathSearch.searchAgain`. Each has one counter point.

| Who asks | Through | Counter point |
| --- | --- | --- |
| The walk behaviour (`ChaseWalk`, the library's `MoveToWalkTarget`: need walks, hunts, journeys, herd fallback paths, wandering), its random place after a failed path too | `createPath(BlockPos, int)`, `createPath(double, double, double, int)` | `PathSearch.findPath` |
| Ledge search (`LedgeSearch.findPath`) | `createPath(Set, int)` | `PathSearch.findPath` |
| Bank search (`SeekBank.findWayToFarBank`) | `createPath(Set, int)` | `PathSearch.findPath` |
| A new plan (`recomputePath`: a changed block, a blocked straight run, a jump given up) | `createPath(BlockPos, int)` | `PathSearch.findPath` |
| Vanilla's leash walk (`PathfinderMob`, 65) | `moveTo(double, double, double, double)` | `PathSearch.findPath` |
| The second search near water | the path finder itself | `PathSearch.searchAgain` |

No place asks the path finder past the navigation. These run no search and count nothing: the path in use given back, a climb or a jump, an animal in the air, a goal in a chunk that is not loaded, no goal, below the world.

## Lines for Task 7

`GameTestInit`:

```java
// F2.2: how a path search runs and ends.
TEST_FUNCTIONS.register("awalkcountsitssearches",
        () -> PathSearchGameTests::aWalkCountsItsSearches);
TEST_FUNCTIONS.register("thenavigationtellshowitslastsearchended",
        () -> PathSearchGameTests::theNavigationTellsHowItsLastSearchEnded);
```

`ModGameTestProvider`:

```java
// How a path search runs and ends (F2.2), registered by GameTestInit. Each watches chunk loads.
ownGrowthTest("awalkcountsitssearches", 400),
ownGrowthTest("thenavigationtellshowitslastsearchended", 40),
```

Both tests call `ChunkLoadWatch.guard(helper)`, as Task 7 named it to me. That file was not in the worktree yet when I finished, so this call is unchecked.

## Unit tests

- New, for `required-tests.txt`: `SearchCountTest.whileOffNothingIsCounted`, `whileOnEachSearchIsCountedPerTickAndOutcome`, and one more than the plan names, `theCountGoesOnUntilTheLastTestTurnsItOff`.
- Removed: none. `FenceAwareNavigationTest` and `StepRuleTest` are unchanged.
- A unit test cannot make an animal, so `SearchCountTest` counts through the package-private `add`. The way from a real animal through `record` is held by the GameTests.

## Cost

- Per animal: two more small objects. Per tick: no new allocation, no block read, no search.
- Per search with the count off: one flag test, and before it the reads of the game time and of the path's end for the arguments. It grows with the searches, not with the herd: the same per search at 12, 20, 50 and 100 animals, average and worst case.
- With the count on: one record per search until the test ends.

## Guesses

Only test numbers: the time limits 400 and 40, the arrival tolerance of 2.5 blocks.

## Plan changes that the work needs

- "Shared names", `SearchCount`: add `Search`, `searches()` and the rule that each `enable(true)` needs one `enable(false)`.
- Task 6 and Task 14, "no path": add the goal in a chunk that is not loaded.
- Task 11: `FenceAwareNavigation` has no Javadoc link to `TurnBrake` any more. The links are in `PathFollow` (class Javadoc and `turnSpeed`), so Task 11 need not edit `FenceAwareNavigation`, and Task 12 changes them when it deletes `TurnBrake`.
- Task 14: `FailedRetry.isFor` is in `PathSearch` now, not at `FenceAwareNavigation.java:136`.

## Open

- The build and the tests. Nothing else.
