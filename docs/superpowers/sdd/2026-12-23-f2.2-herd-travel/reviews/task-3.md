# Review of Task 3: split of HerdMoveControl

**Result: no findings.** Nothing to fix.

## Notes (no fix asked)

- NOTE: the parts call vanilla's public `MoveControl.setWait()`, not a new package-private method of the control as the task text says. It does the same (`operation = Operation.WAIT`, read in the 26.2 source; `HerdMoveControl` does not override it). No part names `Operation` or reads `operation`, which is what the rule is for.
- NOTE: the plan's "one new field" for the steering age is not there and not needed: `heading` leaves STOP only in the line after `lastEvaluationTick = now`, so `now - lastEvaluationTick` is the age. The stagger value that is set before the first evaluation never reaches the hook, because the heading is STOP then.
- NOTE: `HerdCounters.steered` is not called in a tick with a matched stand or an easing-in stand, though a heading is kept. This follows the ruling.
- NOTE for the controller: the new files have code lines over 100 columns, so `spotlessApply` must run before the build (the builder says so too).

## How it was checked

- A script compared the body of each old method with the new one (comments and white space left out). All 29 constants have their old value and one place. 41 methods are word for word the same; I read each difference of the others by hand. They are only the calls through a part, `setWait()`, the two hooks and the width reads.
- The files of HEAD with the six files of this task, plus stubs for `Dinosaur.spacingWidth`, `HerdSpacing.spacingBoxWidth` and `HerdCounters.steered`, compile with javac 25 without an error (common with its GameTests, and nublar-gui). No unused import, no new visibility problem; the only new lint line is `this-escape`, which the build switches off.
- The 386 unit tests of the package `social`, unchanged, compile and pass against that build, `MoveOperationTest` too. No GameTest was run.

## Lines of the task

- Files: the five new classes hold the methods that the task names. `HerdMoveControl` keeps the tick order, `setWantedPosition`, `holdInput`, `stopAtHomeEdge`, `isSelfPropelled`, `box()`, `DebugState`, the three constants, `LedgeSwimmer`, its name, and every public and package-private method.
- Order of `tick()`: the same step by step: swim count, operation, home edge, climb, operation again, matched stand off, path, lying, group and bodies, tight ground, unstack count, side step before unstack before follower steering, WAIT while lying, move direction read before `super.tick()`, ghosting, guard direction, guard, make-way, path hold, blocked count, progress. `continueOverride` returns true also in the tick in which an override ends, so follower steering does not start in it, as before.
- Fields across classes:
  - `matchStanding`: off in `startTick`, at the same place, after the early returns.
  - `steering` and `waiting`: dropped by `yieldToPath` before `cancelOverrides`, as before.
  - `heading` and its counts: `resetHeading`, called at the same five places.
  - `walledHeading`: set by the guard through `maskWalkedHeading`, cleared by an evaluation and by `resetHeading`.
  - guard fields (`guardWall`, `wallOnHeading`, `guardBlocker`, `wallBlockedTicks`, `pathHoldTicks`, `ghosting`): cleared by `BodyGuard.clear` with no herd, before the blocked count reads them; `ghostGraceUntil` and `fallbackGoal` are left alone there, as before.
  - `makeWayTicks`, `makeWayBlocker`: `clearMakeWay` at the same two places.
  - `askedTick`, `crowdedTicks`, `unstackTicks`, `sideTicks`: only `CrowdRelief` touches them, as before.
- Hooks: one `steered` call per steering tick with the right age; the graze spacing, the tight threshold (both arguments) and the make-way distance (both animals) read the names of Task 8.
- Comments: the playtest comments moved with their lines. The dropped parameter of `holdPath` was never read.
- No caller, no test file, no archunit-store line and no new package pair.
