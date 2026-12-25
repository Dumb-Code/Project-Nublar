# Task 5 report: split of BodyFit

Status: built, not compiled (no Gradle for builders). In game: nothing changes.

## Approach
Move only, by a script that cut the members out of the old file. A count of the words and signs of the old file against the four new ones shows nothing lost but `private` (see "Wider access"). No simpler way was found: the plan fixes the three classes.

## Move map

| Old place | New place |
| --- | --- |
| `BodyFit`: `cells`, `fullSupport`, `touchesHazard`, `touchesHazardInWater`, `touchesBlock`, `isAvoidedByPaths`, `isAvoidedBlock`, `isFenceLike`, `hasGround`, both `isFree`, `hitsOnlyCovers`, `isBrokenCover`, `isHazard`, `isHazardBlock`, and the constant `CELL_TOLERANCE` (only `cells` reads it) | `S/BlockReads` (public) |
| `BodyFit.PathProbe` | `S/PathProbe` |
| `BodyFit.NodeSupport` | `S/NodeSupport` |
| All instance methods, `boxOf`, `pathProbe`, `nodeSupport`, all other constants | stay in `BodyFit` |

`BodyFit` keeps static methods that pass on for each that was public: `cells`, `fullSupport`, `touchesHazard`, `touchesHazardInWater`, `isFenceLike`, both `isFree`, `isBrokenCover`. So no caller and no test changes. `boxClear`, `feetHazard`, `scanColumn` and `shapeTop` call `BlockReads`.

## Wider access (private to package-private, no wider)
- `BodyFit.feetAt`, `BodyFit.boxCellsEmpty` (named by the plan) and the constant `BodyFit.EPSILON`, so that its number stands in one place.
- `BlockReads.hitsOnlyCovers` and `isHazard`: instance methods of `BodyFit` call them.
- The two constructors, and the `PathProbe` fields `box`, `context`, `width`, `readAsAir`: `BodyFit` reads them.

## Comments
Each comment moved with its code. In the new files its lines are broken again at 100 columns (new-file format) and its links to `BodyFit` members name the class. New text: the class comment of `BlockReads`, one-sentence comments on the pass-on methods, one sentence in the class comment of `BodyFit`.

## `P/FenceAwareNodeEvaluator`
The two field types, two imports, four Javadoc links. Nothing else.

## For the controller
- Compile; run `spotlessApply` (new files `BlockReads`, `PathProbe`, `NodeSupport` were laid out by hand).
- No registry, GameTest, language or hook line. No unit test added or removed; `StepRuleTest` still tests the moved code through `BodyFit`.
- No guess values. No cost changes: the same block reads and the same allocations at each herd size.
- No plan or backlog change. Nothing open.
