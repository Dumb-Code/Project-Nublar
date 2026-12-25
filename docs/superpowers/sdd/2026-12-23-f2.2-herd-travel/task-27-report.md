# Task 27 report: debug lines and the route command

STATUS: built and reviewed, all GameTests green on Fabric. NOT in the worktree yet: it waits for the commit of group 4 (see "What is left for the merge").

**In game:** nothing in survival. The Debug Stick shows where a path really ends beside the place that was asked for, the last corner that the body cut (for 200 ticks), how the ground of the animal was measured, and after a sneak-use both spacings of the animal in blocks and the one in use. An operator runs `/projectnublar debug route pin <x y z>`, `again` and `clear`: the command asks one way for the animal, says what it found and whether it is the route of the last time. The animal walks on as before.

## What changed

| File | Change |
| --- | --- |
| `J/machine/command/DebugRouteCommand.java` (new) | The command. It registers the step that drops pins (`LevelWork.everyTick(RoutePins::tick)`) |
| `L/RoutePins.java` (new) | The pins: 16 per level, the oldest goes; a pin goes when it is within 1.5 blocks of the ground under the body or when the level has no such animal any more |
| `L/RouteReport.java` (new) | What an ask found, and the comparison of two (24 places kept, a 64-bit number over all) |
| `P/CutCorner.java` (new) | The last cut corner and its age |
| `L/SearchControl.java` | `inspect`, `lastCutCorner`, `ticksSinceCutCorner` |
| `P/PathSearch.java` | `inspect`, `searchAside`; `run` is split into `run` (counts, notes a failure) and `find` (the search alone); `rangeOf` and `swimShare` are taken out of longer methods, no change for a walk |
| `P/PathFollow.java` | 4 places: the field, one call per tick of a walk, one call before the path advances, one accessor. The two lines with the reach stand higher up now |
| `P/FenceAwareNavigation.java` | Passes the three on |
| `P/FenceAwareNodeEvaluator.java` | `visitedNodes()` |
| `S/HerdDebugVisuals.java` | Public; `spacingOf` with the records `Spacing` and `SpacingInUse` |
| `S/TravelOrder.java`, `S/DinoGroup.java` | How open each row is (`formOf`, `opennessOf`), `layAgain`; `sizeOf` takes the animal and not its id, the old code moved |
| `J/item/DebugStick.java` | The path line, the corner line, the room line, the spacing message; the info lines are texts now and no strings, the old words stay |
| `J/machine/command/PresetCommand.java`, `MachineCommand.java` | `watchedOrInSight` takes the look; the new node |
| `NF/datagen/ModLangProvider.java` | 28 keys. `en_us.json` comes from `runData` |
| `G/DebugToolGameTests.java` | The 8 tests of the task and one for wide animals |
| `T/.../RouteReportTest.java` (new), `TravelOrderTest` | 9 unit tests, and 1 more |
| `T/.../CutCornerTest.java` (new) | 6 unit tests, "never a jump" among them |
| `T/.../PathAskTest.java` | The stand-in for `SearchControl` gets the three new methods |

No unit test was removed. New classes for `required-tests.txt`: `RouteReportTest`, `CutCornerTest`. The code needs `RoomRecords` and `RoomRecord` of Task 22, so it goes in with it or after it. `ArchitectureTest` 3 of 3, its store unchanged.

## Differences from the plan (1 to 5 told to the controller before the build, with a yes)

1. **`PresetCommand` changed.** The task says "as `debug preset` does": the watched animal first, then the one in sight. The scope says 32 blocks; preset has the reach of a player. So both share the code and each gives its own look.
2. **`FenceAwareNodeEvaluator` has one accessor**, for "places looked at / cap" in the answer (block M135b).
3. **`TravelOrder` and `DinoGroup` have 35 new lines.** On a journey the row decides whether the spacing is open or tight, and nothing kept that. After the switch the slots of this tick are laid again, else the message names the spacing of the tick before.
4. **`CutCorner` is a class of its own**, so `PathFollow` stays small.
5. **What counts as a cut corner.** The run straight at prey is gone: since Task 13 every animal walks a straight way (`StraightWay`). Read literally, each walk over open ground would say "cut corner". So a place that a straight way leaves out counts only when the path bends there and the way passes it outside the arrival reach. It counts from the tick in which the body is level with it, so a walk that ends before its corner cuts none. `isPast` counts as the plan says.
6. **`RoutePins` does not register its step itself**: a class of `L` may not name a class of `W`. The command does it.
7. **One message for the spacing.** The line above the hotbar holds the two spacings and "in use", and "tight everywhere (comparing)" is the old text of the switch. A fourth state, "from tight to open", is shown while a band opens.
8. **A pin goes by the distance to the ground under the body**, not to its middle (review, finding 4). The middle of a wide animal that comes from the east or the south stands up to 2.9 blocks from its pin, and the pin stayed. For a narrow animal the distance grows by half its width.
9. **The old path line** said "ends at" and named the target. That is what M135c repairs, so this one line changed and is a translation key now.

## To know

- An ask runs one search. A walk to food or water near water searches twice (D384); the command does not. An ask to the goal of a journey keeps the limits of that journey, as the walk has them.
- An ask is not in `SearchCount`: that counts what animals do.
- Two asks while the animal walks start at two places, so they differ. Compare with an animal that stands.
- **For the lead:** many walks over open ground will read "Cut corner" (review, finding 5). A way that is neither straight nor exactly diagonal has a bend, and the straight way leaves it out. That is no fault of the animal.
- A corner that lies farther along than the end of its straight way is not shown: the body is never level with it.
- **Backlog, older than this task:** the sneak-use does not ask who the player is. A survival player with a Debug Stick can switch the spacing of all herds.
- `DebugToolGameTests` has 1411 lines: over 1,000, so the build warns. The task names this class for the tests.
- The labels "cap reached" and "unavailable" are tested with a result that the test sets, not with a pen of more than 16,384 cells.

## GameTest lines

`GameTestInit`:
```java
        // F2.2: the lines of the Debug Stick on spacing, path and ground, and the route command.
        TEST_FUNCTIONS.register("thespacingmessagenamesbothspacingsandtheoneinuse",
                () -> DebugToolGameTests::theSpacingMessageNamesBothSpacingsAndTheOneInUse);
        TEST_FUNCTIONS.register("thepathlineshowstherealendbesidetheaskedtarget",
                () -> DebugToolGameTests::thePathLineShowsTheRealEndBesideTheAskedTarget);
        TEST_FUNCTIONS.register("acutcornerisshownfor200ticks",
                () -> DebugToolGameTests::aCutCornerIsShownFor200Ticks);
        TEST_FUNCTIONS.register("theroomlinereadsenclosedwithitsfloorcells",
                () -> DebugToolGameTests::theRoomLineReadsEnclosedWithItsFloorCells);
        TEST_FUNCTIONS.register("beforethefirstfilltwentyclicksqueuenofill",
                () -> DebugToolGameTests::beforeTheFirstFillTwentyClicksQueueNoFill);
        TEST_FUNCTIONS.register("theroutecommandcomparestwoasksandchangesnopath",
                () -> DebugToolGameTests::theRouteCommandComparesTwoAsksAndChangesNoPath);
        TEST_FUNCTIONS.register("awideanimalthatcomesfromtheeastorthesouthdropsitspin",
                () -> DebugToolGameTests::aWideAnimalThatComesFromTheEastOrTheSouthDropsItsPin);
        TEST_FUNCTIONS.register("aseventeenthpindropstheoldest",
                () -> DebugToolGameTests::aSeventeenthPinDropsTheOldest);
        TEST_FUNCTIONS.register("withafullbudgetthecommandsayssoandqueuesnothing",
                () -> DebugToolGameTests::withAFullBudgetTheCommandSaysSoAndQueuesNothing);
```

`ModGameTestProvider`, `TESTS`:
```java
            // The Debug Stick on spacing, path and ground, and the route command (F2.2).
            trackTest("thespacingmessagenamesbothspacingsandtheoneinuse", 1200),
            ownGrowthTest("thepathlineshowstherealendbesidetheaskedtarget", 100),
            ownGrowthTest("acutcornerisshownfor200ticks", 1200),
            ownGrowthTest("theroomlinereadsenclosedwithitsfloorcells", 300),
            ownGrowthTest("beforethefirstfilltwentyclicksqueuenofill", 60),
            trackTest("theroutecommandcomparestwoasksandchangesnopath", 500),
            ownGrowthTest("awideanimalthatcomesfromtheeastorthesouthdropsitspin", 600),
            ownGrowthTest("aseventeenthpindropstheoldest", 60),
            ownGrowthTest("withafullbudgetthecommandsayssoandqueuesnothing", 100),
```

`SERVER_CONFIG_ENVIRONMENTS`:
```java
                    Map.entry(environment("withafullbudgetthecommandsayssoandqueuesnothing"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
```

The lists of the whole group 5: `scratchpad/t27/lists5/merge5.py <base GameTestInit> <base ModGameTestProvider> <out folder> [task=report]...` reads the reports of Tasks 22 to 26 and these lines, and `check5.py <the same three> [task=tree]...` checks the result by itself. Result on `t20/lists4`: `lists5/out`, 78 new tests at 07:50 UTC (22: 26, 23: 7, 24: 9, 25: 12, 26: 15, 27: 9), 3 changed entries of Task 22 (the graze tests become required and move to the field). No test is lost, listed twice or in two environments. The 12 tests of Task 25 ran with an empty environment; the list gives them the clock environment that its report asks for. The merge reads the reports anew each time.

**Missing in the lists of group 4** (`t20/lists4`; for its commit): `aPostThatRunsEmptyBetweenFedPostsReportsNothing`, `aRunnerStandsBeforeLavaUntilItsSearchRuns` (`ReplanGameTests`), `aPackThatFindsACarcassBehindARiverGathersThereBeforeItsJourneyEnds`, `whereTheBankIsNarrowTheLeaderMakesRoomForASingleFile` (`JourneyWaterGameTests`), `aHerdTriceratopsThatIsSteeredPastFireDoesNotTouchIt` (`HerdBodyGameTests`).

## Runs

**The final code** (`scratchpad/t27/work`) put on `t22/run2` (group 4 of 07:05 and Task 22) with `apply.sh`: it compiles, 100 of 100 unit tests of the 8 classes near it are green (`RouteReportTest`, `CutCornerTest`, `PathAskTest`, `TravelOrderTest`, `BandTest`, `RoomRulesTest`, `StraightWayTest`, `FenceAwareNavigationTest`), `ArchitectureTest` 3 of 3 with the store unchanged. `ModLangProvider` compiled against NeoForge on the first version; `runData` has not run.

GameTests on Fabric, each tree a start of its own. **NeoForge has not run.**

| Tree (`scratchpad/t27`) | What is broken in it | Result |
| --- | --- | --- |
| `run1` | nothing: the first version, 8 tests and 9 old ones of the class | 17 of 17 green |
| `run1B` | 8 changes, one per test | 8 of 8 red, each for its own reason |
| `run1C` | | crashed the server: a null in my test (repaired, review finding 3). Its result counts for nothing |
| `run2` (log `fast/t27b`) | nothing: after the review, on `t19/treeK` with the Room files of `t22/run2` | 20 of 20 green, the 9 tests of this task among them |
| `run2B` | the asked target as the end; no note at `isPast`; no new layout after the switch; another number of floor cells; a click that asks for a measure; the search counted as one of the animal; 17 pins; the pin by the middle of the body; an ask that waits in line | all 9 red |
| `run2C` | the corner noted at once; a pin made anew stays the oldest; `lastResult` not put back; no budget; the version fixed; the row form of the band | the 6 named ones red; path line, twenty clicks and wide animal green |
| `run2D` | the reach of a player; no corner of a straight way; no line for changed ground | the 4 named ones red, 5 green |
| `run2E` | "differs later" named as a node; 180 ticks; the refusal not told; pins never dropped | the 4 named ones red, 5 green |

**Changed after `run2`, and in no game run:** `CutCorner.walkOn` returns early and computes with plain numbers (note of the re-review; the unit tests hold it), and `PathAskTest`, whose stand-in for `SearchControl` lacked the three new methods. Without that the unit tests of the merged tree do not compile; my own compile had not shown it, because it left out the tests that I did not change.

## What is left for the merge

**Nothing of this task is in the worktree yet**, because group 4 is not committed. In this order, after Tasks 22, 23, 24, 26 and the port script of Task 25:
1. `scratchpad/t27/apply.sh <worktree>` is a dry run, the same with `write` writes. It merges 3-way, so of `TravelOrder`, `DinoGroup` and every other shared file it takes my lines only. All or nothing: with one conflict it writes nothing. It touches no Room file and no list, and it stops when Task 22 is not in. The dry run had no conflict on `t22/run2`; `DinoGroup` also fits with the one of `t26/run6`.
2. `python3 scratchpad/t27/lists5/merge5.py <committed GameTestInit> <committed ModGameTestProvider> <out folder>`, then `check5.py` with the same three and the newest trees (`22=t22/run3 ...`). It reads the reports of Tasks 22 to 26 anew, so it takes the names of that moment.
3. `runData` for `en_us.json` (28 keys). Until then the stick and the command show raw keys.
4. The 9 tests once more on both loaders.


## Costs

| Cost | 12 | 20 | 50 | 100 | Grows |
| --- | --- | --- | --- | --- | --- |
| Each tick, no pin: one look-up per level | 1 | 1 | 1 | 1 | no |
| Each tick with pins, at worst: look-ups and distances | 12 | 16 | 16 | 16 | at most 16 pins per level |
| Each tick of a walk, for the cut corner: a look at two numbers, and one dot product while a straight way has places that the body has not passed; no new object | 12 | 20 | 50 | 100 | linear; each place that the body passes makes at most 10 small objects, once |
| A click: one hash read for the room, no measure | 1 | 1 | 1 | 1 | no |
| A sneak-use on a herd that travels: one layout more in that tick | 12 | 20 | 50 | 100 | linear, once per use |
| An ask: one search from the path budget | 1 | 1 | 1 | 1 | no |

Counted from the loops, not measured.

## Values

From the plan: 200 ticks, 24 places, 16 pins, 1.5 blocks, 32 blocks. No guess of mine.

## Plan and backlog changes for the controller

- Task text: "or the run straight at prey" is now "or a place that a straight way leaves out, when the path bends there outside the arrival reach".
- `Files` of the task: add the files of differences 1 to 4.
