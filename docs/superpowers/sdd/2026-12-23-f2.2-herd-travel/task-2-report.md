# Task 2 report: config keys of F2.2

State: done, not compiled (the controller builds).

## What changed
- `E/TravelKeys.java` (new): the 15 public static methods of "Shared names"; each passes on to `NublarConfig.species()`.
- `J/config/SpeciesCoreConfig.java`: 17 keys in four new groups (`attention`, `companion`, `ai`, `room`), with the defaults and ranges of the plan (D1118), and one public accessor per key.
- `T/config/SpeciesCoreConfigTest.java`: two new tests, `everyKeyOfF22HasItsDefaultBeforeTheFileLoads` and `aValueOutsideItsRangeTakesTheNearestLimit`. The new keys are also in `theLoadedValuesReachTheirGetters` (own value per key, read on the config and through `TravelKeys`), `everyKeyWithARangeHasTheRangeOfThePlan`, and the shared default check.
- `docs/config-reference.md`: 17 rows ("F2.2", section 11.10) and the notes per key group.

## Accessor names on `SpeciesCoreConfig`
Same names as in `TravelKeys`. The two keys with no `TravelKeys` method are `roomSharePerAdult()` and `roomHerdCapFactor()`: "Shared names" lists none, because their reader comes with F2.17. The key comments and the page say so.

## For the group's owner
No registry, GameTest, language or hook line. `:common:updateRequiredTests` gets the two new test names. No unit test was removed.

## Checks
No Gradle and no compile was run, so the tests have not run yet. `ModConfigSpec.Range.correct` in the NeoForge 26.2.0.93 sources was read: it sets a number outside its range to the nearest limit. `spotlessApply` still has to run.

## Guesses
None: all defaults and ranges come from the plan. The section reference 11.10 (herds) of the new page rows is my choice.

## Cost at 12, 20, 50 and 100 animals
Each getter is one config read with no allocation in this code. The cost grows with the calls of the readers (Tasks 13, 14, 16, 17, 22, 24, 25).

## Plan or backlog changes
None. For information: the design report block G172b gives narrower gate ranges (1 to 8, 1 to 8, 0.25 to 3); D1118 is newer and was built.

## Open
Nothing.
