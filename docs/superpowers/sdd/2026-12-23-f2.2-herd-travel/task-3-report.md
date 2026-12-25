# Task 3 report: split of HerdMoveControl

## Move map (written before the move)

Everything lies in `entity/dinosaur/ai/behavior/social`. "+ constants" = the tuned numbers that only these methods use.

| From `HerdMoveControl` | To |
| --- | --- |
| `request`, `isOpen`, `end`, `moveOperation`, `chooseOperationMotion`, `takeOperationMotion`, `afterOperationMove`, `climbOnPath`, `findPathToLedge` (the ledge search belongs to the kick) + `KICK_WAIT_TICKS` | `BodyOperations` |
| `steerTo`, `stopSteering`, `resetHeading`, `isSteering`, `isWaiting`, `blockedTicks`, `yieldTimedOut`, `wantsToMove`, `heading`, `lastTargetX/Z`, `cadence`, `walkFloor`, `maskedSpeed`, `moveToward`, `evaluate`, the count after the guard at the end of `tick` (now `settleBlockedTicks`) + `ARRIVED`, `PROBE_*`, `DEEP_PROBES`, `EVALUATE_EVERY_TICKS`, `WANTED_AHEAD` | `HerdSteering` |
| `overriding`, `endUnstack`, `endSideStep`, `cancelOverrides`, `standingIdle`, `sideStepping`, `requestSideStep`, `requestSideStepOutOf`, `askToMakeWay`, `updateUnstack`, `unstack`, `continueSideStep`, `makeWay` + `UNSTACK_*`, `SIDE_STEP_*`, `MAKE_WAY_*`, `LEADER_BLOCKED_TICKS` | `CrowdRelief` |
| `refreshTightGround`, `tightGround` + `TIGHT_REFRESH_DISTANCE` | `TightGround` |
| `guardDirection`, `guard`, `stepsUp`, `isFenceAhead`, `onFallbackPath`, `holdPath`, `fallbackRequested`, `ghosting`, `ghostExempt`, `wallBlockedTicks`, `guardWallTick/X/Y/Z` + `GUARD_PATH_TRUST_DEGREES`, `MOVE_DIRECTION_EPSILON`, `PATH_HOLD_TICKS`, `GHOST_GRACE_TICKS` | `BodyGuard` |
| `tick`, `setWantedPosition`, `holdInput`, `stopAtHomeEdge`, `isSelfPropelled`, `lyingDown`, `swims`, `swimTicks`, `box`, `debugState` and `DebugState`, `markProgress`, `lastProgressTick` + `GUARD_AHEAD`, `GUARD_TURN_LIMIT_DEGREES`, `GUARD_VELOCITY_FACTOR`, `BOX_REFRESH_TICKS` | stays |

Each public or package-private method of before stays on `HerdMoveControl` and passes the call on.

## What changed

- New in `S`: `BodyOperations`, `HerdSteering`, `CrowdRelief`, `TightGround`, `BodyGuard`. Changed: `HerdMoveControl` (1,532 lines before, about 520 now). No caller and no test file changed.
- The code was moved by a script that copies each member with its comment. Only names changed: `this.mob` is `this.dinosaur` (the same animal), and links in the comments point to the new classes. A second script compared the words of all comments and the value of each constant with the old file: only "Public for GameTests" moved from the parts to the public method of the control, no value changed.
- The parts set the vanilla wait state with vanilla's own public `setWait()`, which does what `operation = Operation.WAIT` did. The plan asks for a package-private method of the control; a second method with the same body would give nothing. No part reads `operation`.
- `HerdBodies` as a parameter of `holdPath` is gone: it was never read.
- `HerdMoveControl.cadence` and `requestSideStep` stay as the plan says (every method stays), but nothing outside the parts calls them.

## Hooks built

- Task 28: `HerdCounters.steered(member, age)` at the end of `HerdSteering.moveToward`, where the member gets its point to walk to. No new field: only an evaluation gives a heading, so game time minus `lastEvaluationTick` is the age (0 in the tick of the evaluation).
  - **For the reader of the baseline:** an evaluation that ends in a stand (no open heading, or matched behind a slower mate) makes no call, because the plan says that a member that waits adds nothing. So "evaluations per tick", counted as calls with age 0, leaves these out and is too low in a jam. If the table must hold all evaluations, it needs one more counter call at `tryEvaluate`.
- Task 8: `Dinosaur.spacingWidth()` for the graze spacing, the tight threshold and both widths of the make-way distance; `HerdSpacing.spacingBoxWidth(dinosaur)` for the second argument of the tight threshold.

## Needed from other tasks before it compiles

- Task 8: `public double Dinosaur.spacingWidth()`, `static double HerdSpacing.spacingBoxWidth(Dinosaur)`.
- Task 28: `static void HerdCounters.steered(Dinosaur, int)`.
- Task 5 keeps `BodyFit.isFenceLike`, `STEP_HEIGHT`, `fits`, `canStand`, `standY`, `sideRoom`, `boxOf`.

## Comments in files of other tasks that name the old place (text only)

| File | Says | Now |
| --- | --- | --- |
| `FallbackBudget` 58 | `HerdMoveControl.PATH_HOLD_TICKS` | `BodyGuard.PATH_HOLD_TICKS` |
| `GroundSupport` 25 | `HerdMoveControl.guard` | `BodyGuard.guard` |
| `HerdSpacing` 142 | `HerdMoveControl.makeWay` | `CrowdRelief.makeWay` |
| `ContextSteering` 282 | `HerdMoveControl.holdPath` | `BodyGuard.holdPath` |

## Other points

- GameTest, registry, language lines: none. Removed unit tests: none. Guessed values: none.
- Cost: as before for every herd size; the hook adds one static call per steering member and tick.
- Not checked: no compile and no test ran (builders run neither). `spotlessApply` must run on the five new files: long code lines are still as they were in the old file.
