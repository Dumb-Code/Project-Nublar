# Task 18 report

## GameTest lines for Task 20

Functions in `GameTestInit`: `HerdBodyGameTests::<name>` for the first ten, `MovementBoxGameTests::aGallimimusHerdHasTheDistancesOfItsMovementBox` for the last one.

```
trackTest("twoherdssenttoonespotstepasideandnomemberwalksthroughamemberoftheotherherd", 2600),
trackTest("twoherdsthatmeetheadonbothgettotheotherside", 2600),
trackTest("twotriceratopsherdsthatmeetheadonbothgettotheotherside", 2600),
new TestEntry("twobrachiosaurusherdswhosewayscrossbothgettotheirgoals", HerdScenes.FIELD, 3600,
        environment("twobrachiosaurusherdswhosewayscrossbothgettotheirgoals"), true, true),
trackTest("theleaderofeachoftwomixedherdsstillgathersonlyitsownmembers", 1400),
trackTest("afileofbrachiosauruskeepsitstrunksapart", 2600),
trackTest("afollowerwadesthroughwateroneblockdeeptoitsslot", 900),
trackTest("aherdtriceratopsthatissteeredpastfiredoesnottouchit", 900),
ownGrowthTest("aherdpathtoagoalabovethegroundpassesthroughmates", 200),
ownGrowthTest("threemembersononeblockseparatewithinonehundredticks", 200),
ownGrowthTest("agallimimusherdhasthedistancesofitsmovementbox", 600),
```

- `twobrachiosaurusherdsthatmeetheadonbothgettotheotherside` goes from both lists: the crossing scene replaces it. It runs on `herd_field` (112 x 112), because the track is too narrow for two ways at 45 degrees.
- `agallimimusherdkeepsitsdistancesofbeforethemovementbox` goes: its entry, its function and its environment key (`ModGameTestProvider`, near line 447) get the new name `agallimimusherdhasthedistancesofitsmovementbox`.
- `stackedmembersseparate` goes with its method in `HerdGameTests` (Task 19); `threemembersononeblockseparatewithinonehundredticks` holds its rule.

## Map of the old callers of `HerdBodies`

| Caller | Before | Now |
| --- | --- | --- |
| `DinoGroup.bodies()` and its field | one herd as circles | the same field: the herd's part of the snapshot, filled by `LevelBodies.partOf`. No line changes |
| `GroupManager.bodiesOf` | filled the arrays | `return LevelBodies.of(level).partOf(group);` (Task 20, in the worktree) |
| new: `GroupManager.forEachLoaded` | | gives the loaded members of all herds to `LevelBodies.of` (Task 20, in the worktree) |
| `HerdLeading.followersByDistance`, `gather` | `count`, `id`, `x`, `z` of one herd | the same four calls on the part of one herd. No line changes |
| `HerdMoveControl.walk` | own index and the herd's bodies | `LevelBodies.of(level)` and `bodyOf(own id)` |
| `HerdSteering` (masks, speed matching, graze danger) | `crowder`, `nearestAhead`, `freeTo`, `anyWithin`, `predictedMoving` | the same questions on `LevelBodies` |
| `BodyGuard.guard` | `blockerAt` | `LevelBodies.blockerAt` |
| `CrowdRelief` (unstack, make way) | `crowdedBy`, `inside`, `indexOf`, `outranks` | `LevelBodies.crowdedBy`, `inside`, `bodyOf`; `HerdSpacing.yields` |
| `HerdDebugVisuals.herd` | `count`, `id` of one herd | the same calls. The file needs no change |
| `GroundSpeed`, `GroundSpeedTest`, `JourneyPolicyTest`, `ContextSteeringTest`, `CrowdRelief` | `WALKING_SPEED`, `PREDICT_TICKS`, `answersMakeWay` | stay in `HerdBodies` with their names |

## What is built

- **Snapshot** (`LevelBodies`): one `Body` per loaded herd member and tick, 8-block cells, arrays and maps kept, speeds from the snapshot before, weak level keys, no entity and no level in a value. `forEachNear`: the cells of the radius, then the real distance (the radius itself counts), no other filter. A search with more cells than bodies looks at all bodies, so an animal that was teleported does not make a search of a million cells.
- **Six questions** (`crowder`, `blockerAt`, `nearestAhead`, `anyWithin`, `crowdedBy`, `inside`): each searches the grid as `forEachNear` does and gives the number of bodies that it compared (all in the cells, not only those within the radius) to `HerdCounters.bodyTests`.
- **Radii.** Masks: the reaches of the two trunks, the gap, and 10 ticks of travel of both. Guard: the reaches, the gap and its look ahead. Unstack: the reaches and the gap. Guard and unstack test a place and not 10 ticks, so 10 ticks of travel would only add bodies that cannot matter.
- **Trunk capsule** (`HerdSpacing.Trunk`): from the chest to the hip, the round ends inside. A mask turns the trunk to the heading that it tests; the guard and the unstack take the way that the body faces. The closest approach in 10 ticks is exact, not sampled.
- **Chest rule** (`HerdSpacing.freeBehind`): the free distance is counted so that 1 block of it is left in the member's own slot (`DinoGroup.pitchOf`, Task 19): from the tail tip with the open pitch, from the trunk with the tight one. `matchedSpeed` and `speedFactor` did not change.
- **Between herds:** masks, guard, unstack and make-way see every herd. `HerdSpacing.yields`: rank in one herd; else the lighter, then the higher entity id.
- **View:** `nearestAhead` leaves out what `MateView.sees` does not see. Masks and guard hold all round.
- **Spine danger:** 0.5 when the nose end or the tail tip would be in a block, for the heading in use and the 4 deep headings: 10 cell reads.
- **Water:** `BodyFit.Footing` (DRY, WADE, SWIM) with one stand cache each. Masks, guard and side room ask WADE, or SWIM after `HerdMoveControl.setSwimAllowed(true)`. Spots, graze moves, journey targets and the stuck ladder ask DRY, as before.
- **Less garbage:** one `CollisionContext` per steering evaluation (`BodyFit.startBatch`), one list for all unstack ticks.
- **Spacing width:** `ClearanceBox` and `spacingBoxWidth` are gone.

## Rules that the plan does not name (please check)

1. **The guard counts how the mate ahead moves on.** With the tight pitch of 2.8 a slot is only 0.17 blocks past the hard minimum in open ground (urgent trip), and the guard looks 0.6 ahead. Against a mate that "stands" it would hold each follower at each tick, and each row would fall back. Now a walking body to which the walker yields moves on in the look ahead, by the rule of the masks. The guard holds only when the walker's own step alone comes too near as well, so a faster body from behind holds nobody (review, finding 1). The value 0.6 did not change.
2. **A step aside while a path is in progress**, only for a walker of another herd. Two leaders that meet head-on both walk a path, and a path wins over a side step in one herd: they would hold each other until both walks end. The path stays, and the animal goes on along it.
3. **A herd fallback path that an animal of another herd holds for 60 ticks ends** (`BodyGuard.OTHER_HERD_HOLD_TICKS`, one ask and one side step). Mates of the own herd still do not hold it.
4. **A body wholly above or below another one is not in its way** (`HerdSpacing.meetInHeight`), in the six questions only. Else a herd in a cave would hold a herd on the ground above it, now that herds see each other.
5. **Bodies on one spot** part in directions 137.5 degrees apart by entity id. With one direction for all, the third animal walked beside the second one.
6. The guard now tests the ground for a body that wades, too, not only out of water.
7. **An unstack that finds no open heading for 10 ticks tries the sides and the way back** (`HerdSpacing.wayOut`, `CrowdRelief.WAY_OUT_STUCK_TICKS`), and up to 22 ticks in which it still turns in open ground do not count against its 40 ticks (22: the re-review; without a limit it could turn for ever. Only a unit test holds the limit, no scene). Measured in the grazing herd of 20: a Gallimimus between two mates stood 0.60 under the hard minimum for 856 ticks, because the ways beside "straight away" score under standing still in a crowd (cosine 0, turn cost 0.16, mate near 0.3; the limit is -0.3).
8. **`onFallbackPath` compares x and z of the goal only** (Task 20's finding, confirmed in `GroundPathNavigation.findSurfacePosition`), with a GameTest.

9. **The guard takes back a turn on a path that swings the trunk into a mate** (`BodyGuard.holdTurn`, `LevelBodies.turnBlocker`), when that mate blocks the way to which the body turns. Before, a body that was held on its path went on turning into the animal beside it. The look is not one of the six counted questions. By ruling it does not hold a turn on the spot in tight ground or before an edge: a held turn could trap the animal there. So there a chest can still swing into a mate, as before this task.
10. **Fire and lava are asked for at the exact place** (`BodyFit.isBurningAt`), in the last look and in the guard. The stand test rounds to a quarter block, so a Triceratops could walk up to 0.12 blocks into them.
11. **A follower in single file keeps the tight gap** (`HerdMoveControl.setInFile`, Task 19's lines). It counts for the gaps only and not in `HerdSpacing.tightGroundOf`: `BendBrake` reads that one and must agree with `TurnGate`, which goes by the real ground.
12. **Between two herds a heading is closed when the turn to it brings the trunk too near**, at its end or on the way there (`HerdSpacing.turnCrowds`: poses each 10 degrees on the short side, under the minimum and nearer than now). The masks looked only at the walk after the turn. Measured in twelve runs of the head-on scene: 11 times the end of the turn was under, and 20 times the end was clear and the trunk swept through the other animal, up to 0.75 deep. An animal that is under already may turn away, not deeper. Inside one herd the heading stays open: two that walk abreast have to turn together.
    - A half turn has no short side, so both sides are tested (`HALF_TURN_DEGREES` 179).
    - A side step that found no heading tries the other side of the walker's line next, within 60 ticks (`CrowdRelief.stepsAcross`). A long animal can often turn to one side only.
    - On a path, a turn whose end is too near to an animal of another herd is held before it begins, also when the way ahead is free (`LevelBodies.turnBlocker`). The animal waits and asks the other one to step aside. In run8 a leader came back to its way after a side step and stood 0.042 under beside a Triceratops.
    - For a walker of another herd the side step ends when the trunk of the animal is off the line, not its middle (`HerdSpacing.clearOfOtherHerd`: half the width of the walker, the longer of chest and hip reach of the asked one, the gap). Before, two leaders of a long species held each other until the 600 ticks: the one that had stepped aside held its turn back to its way, its chest still held the other one, and the next ask found its middle clear. Two unit tests and the crossing scene `twoBrachiosaurusHerdsWhoseWaysCross...` hold it. A head-on scene does not: with the old measure the program is stuck in 0 of 120 (Brachiosaurus) and 6 of 120 (Triceratops) head-on, and in 120 of 120 at 45 degrees.
    - A leader that an animal of another herd holds walks on straight ahead when that step is free and its way is at most 45 degrees off (`LevelBodies.mayGoStraightOn`, `BodyGuard.goesStraightOn`). It turns when it is past. In run10 two leaders stood until their journeys ended in the lane between two followers of the other herd: each turn brought the trunk too near, and only straight ahead was open. Three unit cases have the logged places.
    - A turn that takes the body away from an animal under the minimum is not held by somebody else (`turnBlocker`). In run11 a mate stopped such a turn 0.04 under.
    - A turn on a path that swings the trunk through an animal of another herd (a pose under 0) is held before it begins. In run12b a Brachiosaurus leader turned by at least 140 degrees through another one, 0.289 deep. This goes before the line above.
    - The head-on GameTest does not prove the look at the turn by its colour. With only the end of a turn tested (broken8a) six copies stayed green, with 9 steered turns up to 0.44 under the minimum in the log; with the rule on, 12 copies had none. The unit tests hold the rule.
    - The rules between two herds keep `HerdSpacing.OTHER_HERD_MARGIN` (0.05, a guess) over the minimum, because pairs passed at the exact minimum and a small push put them 0.002 to 0.011 under for over 20 ticks. The GameTest measures the exact minimum.
    - The steering looks as far ahead as the guard (`HerdSteering.crowderOn`, found by Task 19). A walker under 0.06 blocks per tick kept a heading that the guard refused in each tick: it stood there and did not wait.
13. **A follower asks an animal of another herd to make way after 10 ticks, not after 20.** The plan has both numbers ("make-way after 10 and 20 ticks", Global constraints, "Numbers") and says that the tuned values move unchanged. The code of before says which is which: 10 for the leader, 20 for a follower, because a follower queues behind stop-and-go mates. The numbers stay; new is that a follower uses the 10 for an animal of another herd, behind which it does not queue. The plan has no word on that case.

## Values that are a guess

- `CrowdRelief.WAY_OUT_STUCK_TICKS` 10 (four ways in the 40 ticks).
- `OTHER_HERD_HOLD_TICKS` 60 (equal to `MAKE_WAY_COOLDOWN_TICKS`).
- Heights of the two spine points: the nose at the eye height, the tail tip at the middle of the rear trunk box. The species files have no height for them.
- The spine danger counts once, also with both ends in blocks: with twice 0.5 and the far-blocked 0.5 the only way out of a narrow place would score under "stand still".

## Points of the review

- The laid row step counts only while the herd travels (`LevelBodies.freeTo`). While it grazes, the ground of the two decides, as before the first journey.
- A leader gets up only a resting animal of its own herd (ruling a).
- The last look before a step (`HerdSteering.isOpenAtGuard`) with `BodyFit.hasRoomExactly` in place of `canStandExactly` came with Task 10, fix round 4. My first text here said that `canStand` asks for hazards at the same place. That was wrong: it rounds. Rule 10 closes it for fire and lava.
- Objects per tick: one `Body` and one `Trunk` for each herd member in the snapshot; a second `Body` for a member that moved (its speed comes from the snapshot before); one `Trunk` for each question that turns the walker to a heading; one for each body in reach of the guard. The old loops made none. Nobody measured what the compiler removes; the time per evaluation below has them in it.

## Unit tests

New after the review: `LevelBodiesTest.aFasterBodyThatComesFromBehindDoesNotHoldTheGuard` (3 speeds), `theRowStepOfAJourneyCountsOnlyWhileTheHerdTravels`, `aTurnThatSwingsTheTrunkIntoAMateOnThatWayIsBlocked`, `aHeadingWhoseTurnSwingsTheTrunkIntoAnotherHerdIsMasked`, `aTurnThatSweepsTheTrunkPastAnotherHerdIsMaskedAlsoWhenItsEndIsClear`, `aHalfTurnIsMaskedForABodyOnEitherSide`, `onAPathATurnThatEndsTooNearToAnotherHerdIsHeldAlsoWhenTheWayIsFree`, `aSideStepWithNoHeadingTriesTheOtherSideNext` (HerdBodiesTest), `aBodyThatIsTooNearToAnotherHerdMayTurnAwayButNotDeeper`, `ofTwoLeadersThatMeetTheOneThatStandsAskewIsStillAskedAside` (two Triceratops, two Brachiosaurus), `TrunkGapTest.aTurnThatComesTooNearOnlyAtAPoseInItsMiddleIsSeen`, `LevelBodiesTest.inALaneBetweenTwoAnimalsOfAnotherHerdABodyGoesStraightOn`, `aBodyThatAHairHoldsOnItsWayGoesStraightOn`, `aTurnThatLeavesAnAnimalThatIsTooNearIsNotHeldByAMate`, `aTurnOnAPathNeverSwingsThroughAnAnimalOfAnotherHerd`, `aSpeciesWithNoSpineIsAskedAsideByItsHalfWidth`, `anAnimalKeepsALittleMoreThanTheLeastGapFromAnotherHerd`, `aSlowWalkerDoesNotKeepAHeadingThatTheGuardRefuses` (SteeringShiftTest); `HerdBodiesTest.anUnstackHasFortyTicksAndAtMostTwentyTwoMoreForItsTurn`, `aFollowerAsksAnAnimalOfAnotherHerdAsSoonAsALeaderDoes`; `HerdSpacingTest.theWaysOutAreStraightAwayBothSidesAndBack`.

Removed with the rule: the eight of `ClearanceBoxTest`; `ContextSteeringTest.nearestHeadingRoundsYaw`.

| Old test | Successor |
| --- | --- |
| `HerdSpacingTest`: `headingStraightAtAStandingBodyCrowds`, `passingWideDoesNotCrowd`, `steppingAwayWhenAlreadyTooCloseIsAllowed`, `standingStillNeverCrowds`, `stepCrowdsOnlyWhenGettingCloser` | `TrunkGapTest`, same names |
| `HerdBodiesTest.beginEmptiesTheSnapshot`, `growsPastItsFirstSize`, `growsAfterAPreviousSnapshotToo` | `HerdBodiesTest.theHerdKeepsItsPartForTheTickAndGetsANewOneInTheNextTick`, `thePartGrowsWithTheHerd`; `LevelBodiesTest.oneHundredBodiesInOneCellAreAllGiven` |
| `outranksByRankThenId` | `HerdBodiesTest.aHerdsPartHoldsOnlyItsOwnMembersInRankOrder`; `TrunkGapTest.betweenTwoHerdsTheLighterBodyYieldsThenTheHigherEntityId` |
| `standingMemberAheadMasksTheWalker`, `crowderIsTheNearestMemberThatMasksTheMove` | `LevelBodiesTest.theCrowderIsTheNearestBodyThatMasksTheMove` |
| `velocityIsTheMoveSinceThePreviousSnapshot`, `memberNewToTheSnapshotHasNoVelocity`, `velocityIsPerTickAcrossASkippedSnapshot` | `LevelBodiesTest.theSpeedIsTheMoveSinceTheSnapshotBeforePerTick` |
| `lowerRankWalkerCountsAsStanding`, `predictedSpeedFollowsTheMaskRule` | `LevelBodiesTest.onlyAWalkingBodyThatGoesFirstMovesOnInThePrediction` |
| `movingAwayFromAStackedMemberIsAllowed` | `TrunkGapTest.steppingAwayWhenAlreadyTooCloseIsAllowed` |
| `tightGroundOfEitherMemberLowersTheirMinimum` | `LevelBodiesTest.tightGroundOfEitherBodyLowersTheGap` |
| `blockerAtFindsTheMemberAhead` | `LevelBodiesTest.theGuardFindsTheBodyAhead`, `onAFallbackPathOnlyABodyOfAnotherHerdStopsTheGuard` |
| `freeToMeasuresToTheMemberAhead`, `nearestAheadFindsTheMemberThatLimitsTheFreeDistance` | `LevelBodiesTest.theNearestAheadIsTheBodyThatLimitsTheWay`; `TrunkGapTest.inOpenGroundAFollowerIsFreeToTheTailTipAndInTightGroundToTheTrunk` |
| `anyWithinSeesMembersInsideTheSpacing` | `LevelBodiesTest.anyWithinSeesABodyInsideTheSpacing` |
| `crowdedByFindsTheHigherRankInside`, `crowdedByIgnoresMembersOutsideTheMinimum` | `LevelBodiesTest.theOneThatYieldsIsCrowdedAndTheOtherStaysPut` |
| `insideListsOnlyCloseMembers` | `LevelBodiesTest.insideListsOnlyTheBodiesThatAreTooNear` |
| `wantsToMoveIsCarriedPerMember` | none: `wantsToMove` is a plain component of the record `Body` now |

Changed old GameTest `aHerdOfThreeTriceratopsKeepsItsFormationOnAJourneyOf40Blocks`:

- `SLOT_DISTANCE` 6.29 is the plan's slot: 5.88 behind the leader (chest reach 2.0 + tail reach 3.88) and 2.225 beside its way (half of the lane gap of 4.45); sqrt(5.88^2 + 2.225^2) = 6.29.
- The followers start 6 behind and 3 beside the leader, before 4 and 2. A trunk is 3.35 long (chest 2.0, hip 1.35) and 1.45 wide. At the old places the two followers are 4 apart, so two that face each other touch chest to chest (gap 0.00, wanted 1.0): the scene failed at tick 22, before the journey. At the new places the least gap in any direction is 2.0. All checks of the scene stay as they were.

Changed numbers: `CalfDistanceTest` (Gallimimus 3, 3, 3, 3; Triceratops 3, 3, 4, 4; the two `MODE_OFF` rows gone), `ContextSteeringTest.maxWaitOutlastsAGrazingHerdMateCrossingTheWalkersPath` (4.43 blocks, about 89 ticks), `SpeciesSpeedGameTests.SLOT_DISTANCE` 6.29, `MovementBoxGameTests` (one test, see the lists).

## How the costs grow

Body tests per question of one member (bodies in the cells that it reads), adult Gallimimus three abreast, counted with `HerdCounters`. An evaluation asks up to 36 questions, the guard one per tick, the unstack one.

| Herd | 12 | 20 | 50 | 100 |
| --- | --- | --- | --- | --- |
| Open pitch 4.18, evaluation: mean (worst) | 8 (9) | 10 (13) | 13 (16) | 14 (16) |
| Tight pitch 2.8, evaluation: mean (worst) | 9 (9) | 13 (15) | 18 (24) | 20 (25) |
| Crowded, 1.2 blocks apart: mean (worst) | 11 (11) | 18 (19) | 35 (42) | 44 (57) |
| Before (all herd members) | 11 | 19 | 49 | 99 |

- One steering evaluation took 12 to 41 microseconds in a formation on this loaded machine, and up to 99 in the crowd of 100. The evaluations grow with the bands (10 per band and tick).
- The snapshot is linear: one `Body` and one `Trunk` per herd member and tick, one or two look-ups in the maps.
- The look at the whole turn runs only between two herds: up to 18 poses for each heading and each animal of another herd within reach. The review measured it on this loaded machine: 1.0 to 2.2 ms more per tick for two dense mixed herds of 50 (all 50 evaluations in one tick), 0.1 ms at the open pitch. In one herd it costs nothing. It reads no block and counts no body test.
- The look for fire and lava reads the cells under the box, with no cache: once per tick in the guard of a walking animal and once per evaluation, 1 to 4 block reads for a Gallimimus and up to 16 for a Brachiosaurus.
- The longest trunk, the longest tail and the highest speed of the whole level set the radii. One Brachiosaurus herd in the level makes the searches of all herds wider (about 17 in place of 12 blocks ahead).

## Lines in files of other tasks

| File (owner) | Line | State |
| --- | --- | --- |
| `GroupManager` (20) | `forEachLoaded`, `bodiesOf` | in the worktree |
| `HerdGameTests` (19) | `checkSpacing` asks `HerdSpacing.spareGapOf(a, b) < 0D`; `stackedMembersSeparate` goes | in the worktree |
| `DinoGroupTest` (19) | none: it names no body and no circle | |
| `StuckLadder` (16) | `waitsBehindMate`: `this.guard.blocker() != null` | in the worktree, set by me with the controller's word |
| `CalfFollow` (31) | `bodyWidth`: `dinosaur.spacingWidth()` | in the worktree, set by me with the controller's word |
| `HerdMoveControl` (16, then 18) | `fallbackGoal()`, `fallbackRequested` public, `setSwimAllowed(boolean)` | in the worktree |
| `GameTestInit`, `ModGameTestProvider` (20) | the lists at the top | for Task 20 |

## The GameTests of this task

- `threeMembers...`: the herd area is too small for a second graze spot, so nobody walks off to graze. Before that, the three parted in 67 ticks with the unstack off.
- One direction for all out of a stack is not caught by a GameTest: they parted in 51 and 64 ticks, with the rule in 36 and 38. The unit test `threeBodiesOnOneSpotPartInThreeDirections` holds the rule.
- `theLeaderOfEachOfTwoMixedHerds...`: the slow ticks of the Triceratops leader count only while its own two followers are within 11 blocks (slot 6.29 and 5 blocks of margin). The leader of the held herd must wait for 100 ticks.
- **The rule of that test is held by Task 19 now:** `HerdLeading.gather` skips every animal with no slot in the leader's band (`DinoGroup.inLeadersBand`, unit test in `BandTest`). A herd's part with all herds in it does no harm there any more: the scene stayed green with that fault (broken4, broken5).
- `aHerdTriceratopsThatIsSteeredPastFire...`: the walker has no behaviours of its own.

- `threeMembers...` was green in three runs of its own (t18x1 to t18x3) and in each full run since.
- `twoHerdsThatMeetHeadOn...` is an extra scene. The plan does not name it.

Runs of the final rules (worktree since 08:16 UTC, run9p; the runs with log lines are run9plog):

| Run | Result |
| --- | --- |
| t18r9, all required scenes and copies | 51 of 52. Head-on 6 of 6. One-spot copy 2 red: Gallimimus 34.10 15.44 yaw 10, Triceratops 34.79 12.89 yaw -35, 0.062 under for over 20 ticks, tick 636 |
| t18p1, t18p2: three one-spot and six head-on copies each, a line per tick | 9 of 9 and 9 of 9, not one tick under the minimum. Least room over it: 0.049 and 0.028 (head-on), 0.117 and 0.081 (one spot) |

Runs since then (copies green; "head-on" is Gallimimus and Triceratops):

| Run | Rules | Head-on | One spot | Two Triceratops herds | Two Brachiosaurus herds, head-on | The same, crossing at 45 degrees |
| --- | --- | --- | --- | --- | --- | --- |
| t18s1 | run10 | 6 of 6 | 3 of 3 | 2 of 3 | the scene was wrong | |
| t18slog | run10, log lines | 12 of 12 | 3 of 3 | 1 of 3 | the scene was wrong | |
| t18u1 | run10, right scene | | | 2 of 3 | 1 of 3 | |
| t18v1 | run12b: straight on | 6 of 6 | 3 of 3 | 3 of 3 | 2 of 3 | |
| t18w1 | run12c, in the worktree | 6 of 6 | 3 of 3 | 3 of 3 | 1 of 3 | 3 of 3 |
| t18w2 | the same again | 6 of 6 | 3 of 3 | 3 of 3 | 1 of 3 | 3 of 3 |
| t18wold | run12c with the old measure for a side step | | | | | 0 of 3 |

The crossing scene holds the measure: in t18wold the two leaders held each other for 550 ticks or more in each copy, and 5 of 6 journeys ended with NO_PROGRESS, 18 to 24 blocks short. In t18w1 all 6 arrived, with holds of about 100 ticks at most.

**The review of run12c found no must-fix.** Its notes on the code are in the second patch for group 5.

- **The red one-spot copy** (first seen in t18d): cause found and cured, see "The last patches of group 6".

## `aGrazingBrachiosaurusWalksAtItsFloorOrStands`: measures less than before

**Starts and stops are left out of the measure now.** The full check of group 4 had one red copy (0.01825 blocks per tick, bound 0.0183), and 3 of 32 copies were red in g4gl. Patch: `/tmp/claude-0/s/710832795560/scratchpad/t18/glide3.patch`, only `SpeciesSpeedGameTests`. The controller puts it into group 4 once the two broken copies are red.

- **Cause:** in all three red copies of g4gl the steering stopped the animal for 10 to 12 ticks and let it go on. In two of them an unstack paused after its time, in one the animal stood behind a slower mate. A Brachiosaurus stops over 20 ticks and starts over 30, so its speed fell to 0.0106 or 0.0139 and climbed again. The old measure left out 10 ticks at each end of a walk, from the time before Task 12.
- **The plan allows it** (Task 12): "The walk floor holds for the wanted speed, as today. The stepped speed may be under it during a start or a stop." So the game did not change (ruling of the controller).
- **The measure now:** a tick in which the speed is still under the wanted one, or in which the animal wants to stand, breaks the span. Every other tick is judged; the bound stays 0.0183. New: in each tick the wanted speed is at the floor or 0.
- **The other two scenes with the same measure** (`aSlowWaitingLeaderMovesAtItsFloor`, `aSlowFollowerOnAFallbackPathMovesAtItsFloor`) wait for one steady span of 0.0265 or more. They ask the same as before.
- **Result:** t18g3, 32 of 32 copies green, slowest judged span 0.0210, and the other two scenes green.
- A cure in the game (an animal comes to rest before it goes on) was built and dropped: by estimate it would slow the unstack of a Brachiosaurus from 1.2 to 0.7 blocks per 50 ticks.
- The first two animals start 0.45 blocks apart by their trunks, 0.55 under the minimum. In 17 of 32 copies two trunks got into each other later: 28 times, 15 of them with one of the two on a herd fallback path. The other 13 are not traced.

## Limits between two herds

- **A turn on a path that only sweeps past.** When its start and its end are clear and no pose is under 0, it goes through. It can be under the minimum of 1.0 for the time of the turn (0.69 for 11 ticks in run8). When a pose is under 0, it is held before it begins. If its way is more than 45 degrees off, the leader stands then and asks the other one aside; if that one cannot go, the journey ends or takes its next heading after 600 ticks (Task 21).
- **Two herds of Triceratops with three followers each can still hold each other.** In the program of the reviewer 5 of 120 starts head-on, 6 of 120 at 45 degrees and 0 at 90 (2,400 ticks). The number depends on the starts: with starts that are almost exactly head-on it is 16 of 120 (run10: 17). The program has no fallback paths, so the shares are too high. If the guard stops at 1.0 in place of 1.05, it is 2, 3 and 1, with more short dips under 0.99 (36 of 840 runs in place of 21, over seven set-ups). It is not built: it is the next step if that scene gets red.
- **Two herds of Brachiosaurus head-on on a track 24 blocks wide** (3 and 3 animals, 36 apart). **Replaced, not fixed:** the crossing scene took its place in the lists. With the final rules 4 of 6 copies are red over two runs (t18w1, t18w2): three about 0.05 under the minimum for too long, and in one a journey ended 18 blocks short. No trunks overlap. The reviewer accepts it as a limit for a narrow place; Task 21 ends such a hold after 600 ticks.
    - t18w1, copy 1: one herd arrived, the journey of the other ended 18.0 blocks short. Its leader stood at 31.5, 20.3 near the south wall, at yaw -30, from tick 1,800 to the end. Its way led about 140 degrees off, and a follower of the other herd stood 4.5 blocks beside it and found no heading. The turn to that way ends too near to that follower, so it is held; the rules of run10 hold it as well. "Straight on" does not apply over 45 degrees.
    - t18w1, copy 2: 0.055 under the minimum, more than 20 ticks in a row, up to tick 1,380. The leader walked past a standing animal at yaw -82, and its middle moved along yaw -86. The gap shrank by 0.003 per tick. The guard tests the step along the way, and that was free. What moved it sideways is not known; a push by another body would look like this.
- **The other side after a side step with no heading** looks for room up to 5.5 blocks only. With 12 the program gives the same numbers in four set-ups.
- **The leader is held longer.** Longest hold of the Gallimimus leader in the head-on scene, mean of six copies (highest): 57 ticks (128) before the look at the turn (meet2), 107 (169) and 108 (177) in the two runs of run8. The look at the turn is not the cause: with only the end tested (broken8a) it is 133 (164). With the 0.05 off (broken8b) it is 84 (114). Single copies spread from 13 to 177, so six copies do not say how much of it comes from the 0.05 and how much from the look-ahead of 0.6 or the newer files. The journeys take little longer: the Gallimimus arrived after 834 ticks on average before (five journeys), and after 864 in the second run of run8 (six).
- **The 0.05 is a guess that the logs support.** With it off, the six copies of broken8b were under the minimum in 19 ticks, down to 0.051 and at most 6 ticks in a row. With it on, the second run of run8 had none, with a least gap of 0.036 over the minimum. 0.02 would cover the slip of that run (0.014), but not the 0.051.
- **The far side of a turn is not built, and the runs do not ask for it.** In t18p1 and t18p2 113 side steps were asked, and 3 ended with no heading. Holds of the Gallimimus leader there: 104 (172) and 119 (166). 74 of the side steps ran their full 40 ticks.
- **An animal that never leaves** (asleep, or closed in) can hold a leader at the start of a turn. Task 21 ends such a journey after 600 ticks at one place (1,200 in group 5).

Two leaders whose paths meet, by the program of the reviewer on the real classes (400 starts, open ground, two animals, no members). Share that is not past each other after 600 ticks, over how far ahead on its path the animal aims (1.5 to 12 blocks):

| Pair | Paths | Rule of run8 | run9p | run10 |
| --- | --- | --- | --- | --- |
| Triceratops, Triceratops | opposite, up to 20 degrees off | 0 to 0.3 % | 11 to 100 % | 0 % |
| Brachiosaurus, Brachiosaurus | same | 0.5 to 1.3 % | 47 to 100 % | 0 % |
| Triceratops, Brachiosaurus | same | 0 to 0.3 % | 15 to 100 % | 0 % |
| Gallimimus, Triceratops | same | 0 % | 0 % | 0 % |
| Triceratops, Triceratops | opposite, up to 90 degrees off | 17 to 20 % | 61 to 82 % | 0 % |
| Brachiosaurus, Brachiosaurus | same | 25 to 27 % | 75 to 89 % | 0.8 to 1 % |
| Triceratops, Brachiosaurus | same | 18 to 28 % | 70 to 91 % | 0 % |
| Gallimimus, Triceratops | same | 8 % | 8 % | 0 % |

## The three optional herd scenes, as they were before group 6

**Now:** the turn rule of group 6 and Task 19 cured most of this. `herdtravelsalongtrail` is what is left, see "Open: the trail scene" near the end.

`grazingherdholdshardminimum`, `herdtravelsalongtrail` and `herdcrossesforest` are red. A pair under the minimum for over 20 ticks, from the logs of two runs with the rules of run4 (39 such times, 32 of them in the grazing scene):

| How the one came in | Times | Which rule lets it |
| --- | --- | --- |
| A fallback path ended in a standing mate: the pair is 0.43 to 1.67 under at the first tick that counts, when the ghost grace ends | 21 | A path passes through mates (P8b), and nobody asks whether a mate holds its goal. Task 19 has it |
| A turn past a mate, or to a heading beside it | 13 | The mask of one herd counts no turn (rule 12 is for two herds only). The unstack then turns the animal back halfway |
| A move or a push, 0.04 to 0.77 under | 5 | Vanilla pushing, and the last step of a walk |

Why the unstack does not part them within 20 ticks: it waits 10 ticks, a turn takes up to 19, and the way out is up to 1.6 blocks at 0.028 blocks per tick. In a dense crowd each heading leads nearer to another mate, or scores under standing still.

Tried in run6 and taken out again, not proved: the crowded count waits for a turn, and an unstack that the guard holds tries the next way out. The code is in `/tmp/claude-0/s/710832795560/scratchpad/t18/tree`.

Not built, and asked for by the controller as a change of its own for Task 29: the look at the turn inside one herd (`HerdSpacing.wouldCrowd` measures from the trunk already turned). A proposal from my side: count it only for a mate that stands, so that two that walk abreast can still turn together. By `diag-graze/report.md` it takes away 13 of 14 turns alone, and 3 more after the two changes of the graze goals; it leaves a closed-in animal fewer open ways.

## Group 5: a patch of its own

Patches, one after the other, on the joint tree of group 5 (`g5b`), all in `/tmp/claude-0/s/710832795560/scratchpad/t18/`: `g5n.patch`, `g5c.patch` and `g5d.patch` are in that tree; `g5g.patch` (contains `g5d2.patch`) is in it too; `g5f.patch` (the ring rule) is for group 6. None is in the worktree. The GameTest lines for it, all `HerdBodyGameTests::<name>`:

```
(group 5) trackTest "amemberonitswaytowatergetspastitsgrazingleader", 900
(group 5) trackTest "amatethatsteppedasidestandsuntilitsleaderhaspassed", 1500
(group 5) trackTest "agrazingleaderthatstepsoutofitsareastartsnojourney", 400
(group 5) trackTest "apathoftheladderforasteeredmemberisaherdpath", 600
(g5f.patch) trackTest "aringoffourthatholdeachotheropens", 1200
```

Runs of its scenes: t18h (with the patch) 24 of 24 green. t18hb (rules out) red in 4 of 4 of the water scene, 4 of 4 of the path scene and 1 of 4 of the mate scene. t18i 12 of 14 green, both reds in the mate scene, which led to `g5g.patch`. t18ib (rules out) red in 8 of 8 of the mate scene and 4 of 4 of the step scene. t18R 12 of 12 green with `g5g.patch`.

- **A step of the leader is no drag** (`HerdLeading.graze`, file of Task 21, with the controller's word; must-fix of the review). A leader that stepped aside near the edge of its area counted as dragged, and the herd started an urgent journey (0.6 to 5.6 % of the asks in the reviewer's program). Now a leader that moves itself and is not on a lead is not dragged, its roll-out included.

- **A path that nobody owned** (`StuckLadder.askPath`, file of Task 16). The ladder starts a path for a follower that is only steered. It had no walk target and was no fallback path, so a mate held the body on it and no rule ended it. Such a path is a herd fallback path now. The four-journeys scene was red in 2 of 36 runs before and in 0 of 48 with this change.
- **A grazing leader steps aside** for a member that walks a path of its own, to water or to food (`HerdSpacing.leaderGoesFirst`). On a journey, on a walk of its own, and before a member that is only steered, the leader still goes first. If the leader has no room beside it, the member waits: a limit.
- **A mate is asked aside until its trunk is off the line**, not its middle (`HerdSpacing.clearOfLine`, the measure of the two herds without the 0.05).
- **An asked mate stands until the asker has passed** (`CrowdRelief.standsAside`, `HerdSpacing.hasPassed`), at most 60 ticks (`LET_PASS_MAX_TICKS`, a guess). Before, it went back into the way at once (seen by Task 19). It ended also when the asker wanted to go nowhere, and between two walks it wants nothing for a moment: in t18Rb 14 of 17 waits ended like that, one after 2 ticks (the red copy). `g5g.patch` takes that condition out; then all 12 waits ran their full 60 ticks and the scene was green in 12 of 12 (t18R). A path of its own or an urgent journey ends the wait. A graze walk of a leader is a path too, so it ends the wait as well: a gap. Between two herds nobody waits: in the program that gave new stuck starts (0 to 1 and 0 to 2 of 120 in two of eight set-ups).
- **A walker whose turn is held asks for more room** (`HerdSpacing.clearOfTurn`: the longest reach of both), between two herds only. A Brachiosaurus leader beside an awake Gallimimus was held for good in 2 of 1,500 starts, each ask refused as clear. With the wider measure for every ask the meeting of two herds got worse (stuck 15 of 960 starts in place of 12), so it counts for a held turn only.
- **The rule for a turn that leaves a too-near animal** acts between two herds only now. Inside one herd it was not wanted.
- **The water scene** sets the walk target of the member again when it is gone. The library ends each walk after 150 to 249 ticks. With one target 5 of 12 copies were red, all with the member already past its leader. With the leader never asked (t18g5b) the old form of the scene was red in 6 of 6, five of them behind the leader.
- Unit tests: `aMateHasPassedWhenItsHipIsPastTheTrunkOfTheOneThatStandsAside`, `nobodyStandsAsideForAMateThatGoesAnotherWayOrNowhere`, `aWalkerWhoseTurnIsHeldNeedsRoomForItsChest`, `aTurnThatLeavesOneAnimalIsStillHeldBeforeItSwingsThroughAnother`, `insideOneHerdATurnMaySwingPastAMateAndIsHeldAlsoWhenItLeavesOne`, `aMemberOnAHerdPathIsNotHeldByTheLeaderThatItHolds`, `aMateThatStandsAskewIsAskedAsideAlsoWhereItsMiddleIsClear`, `aLeaderThatOnlyGrazesIsAskedByAMemberOnItsOwnPath`; `theLeaderIsNeverAskedToMakeWay` has the name `aLeaderThatGoesFirstIsNeverAskedToMakeWay`.
- **Proposal, not built: a way round a standing body.** Vanilla has no such search. `SearchControl.searchAvoiding` makes 9 cells dear, but a member needs 1.8 blocks beside a Gallimimus leader and stood 1.6 beside it, so the cells need a radius: about 15 lines in `SearchControl`, `PathSearch`, `FenceAwareNavigation` and `FenceAwareNodeEvaluator` (Task 17), and about 40 in `BodyGuard`, without tests.

## The crossing of two Brachiosaurus herds, and rings

**What ends a journey short.** Task 18's own limit: a held leader that gets no nearer for a time gives up (`JourneyPolicy.HELD_LEADER_TICKS`). With 600 ticks, 4 of 24 copies on `g5b` were red, 2 with `g5c` and 2 without it, so `g5c` is not the cause. In the 20 green copies the longest such time was 366 ticks, in the red ones 628 to 746. Group 4 had none in 18 copies; chance alone gives that in about 1 of 10 cases.

**The limit is 1,200 now** (the controller's word, in `g5b`). What the runs show: 12 of 12 green with 600 (t18L6), 11 of 12 with 1,200 (t18L12). In these 24 copies one hold opened after more than 600 ticks (819), the others opened before, and one did not open in 1,326 ticks. So the higher limit has one case for it, and the runs do not show a better rate.

**What holds them is a ring:** each animal stands behind the next one, and the last behind the first. Nobody counts as stuck, because a wait behind an animal is no fault. Known rings: 32 and 34 of the crossing, which hold each other, with 35 behind 34 and 33 behind 35; and four Triceratops at a gap (t23c1, 1,700 ticks). At the gap no turn is free, so the new path and the free way of the ladder cannot help. Each of the four can go straight back 4 blocks.

**`g5f.patch`, the rule for a ring** (`HoldRing`, new; `ReverseMove.Trigger.RING`; one call in `HerdMoveControl`): an animal that has not moved for 100 ticks follows its holders. When they lead back, the one of the ring with the fewest tries, then the lowest id, goes back with Task 11's reverse. It keeps the least gap behind it. While one walks back the ring counts as open, so only one goes at a time, and an animal on a lead is never the choice (the two must-fixes of the review).

**In the game:** `aRingOfFourThatHoldEachOtherOpens` is green in 6 of 6 with the rule (t18V, and t18W after the review), and red in 4 of 4 without it: no animal had moved after 1,202 ticks (t18Vb). The first two forms of the scene were wrong: the animals were set down without their body yaw and turned back to 0.

**What the scene does not test:** the four stand as two rings of two (the log of t18W). A ring of three or more is held only by the unit tests and by the program.

| Program | Without | With |
| --- | --- | --- |
| Gap ring, closed after 1,500 ticks | 96 of 120 | 0 of 120 |
| The scene of the test (steered only) | 60 of 60 | 0 of 60 |
| Six meetings of two herds, stuck | 5 of 1,440 | 4 of 1,440 |
| Same meetings, runs with a gap under 0.99 | 61 | 59 |

- The rings of the crossing and of the small pen open by themselves in the program, so there it shows only that the rule does no harm. The 4 stuck runs on the 24-wide track stay stuck.
- Nobody has room behind (a full pen): the rule does nothing, and it does not go on to the ladder. Each of the ring tries in turn, one try per 20 ticks. The herd path after a long wait comes as before.
- A ring of more than 8 animals is not seen.
- Cost: who holds whom is known. The search for the ring took about 0.6 microseconds per tick for 100 held animals, measured with a plain map in place of the lookup by id; and one distance per animal and tick.
- `movement.reverse.max_blocks = 0` turns it off with all other reverses.
- Values that are a guess: 100 ticks still, half a block, a look every 20 ticks, at most 8 animals.

**Pairs of one herd that stay too near** (`turn.patch`, on the group 6 tree with `g5f.patch` in it). A heading is closed when the turn to it swings the trunk into a mate (`LevelBodies.mateInTurn`, asked by `HerdSteering.crowderOn`), as between two herds. It does not hold for an animal that makes room: in a side step, an unstack or the step back in single file (`HerdSteering.makesRoom`). With the rule in a side step, asked mates found no way out and the leader stayed stuck in 41 of 80 starts in place of 5. The step back was the must-fix of the review: in the reviewer's program 50 to 69 % of the mates in front of it had no way after 160 ticks.

| Program, runs with a pair too near for over 20 ticks | Now | With the rule |
| --- | --- | --- |
| Small pen, 8 Gallimimus | 73 of 80 | 44 of 80 |
| Grazing, 12 Gallimimus | 45 of 80 | 2 of 80 |
| Grazing, 6 Triceratops | 69 of 80 | 8 of 80 |
| Grazing, 5 Brachiosaurus | 78 of 80 | 40 of 80 |
| Start of a journey, 20 Gallimimus | 21 of 80 | 8 of 80 |
| Start of a journey, 12 Triceratops | 49 of 80 | 22 of 80 |
| Journey with bends, 20 Gallimimus | 26 of 60 | 7 of 60 |
| Journey with bends, 12 Triceratops | 59 of 60 | 21 of 60 |
| Journey with bends, 8 Brachiosaurus | 60 of 60 | 50 of 60 |

The program behind this table left one thing out: a mate that closes only the turn is asked to step aside, as in the real code. With it (24 runs each) the pairs fall as before for Gallimimus and Triceratops, and less for grazing Brachiosaurus: 17 of 24 runs have such a pair, 23 of 24 without the rule, 1.9 pairs a run in place of 8.3.

**In the game** (38 copies with the rule, 38 without; the rule is the only difference):

| Scene | Without (t18Toff) | With (t18Ton) |
| --- | --- | --- |
| `herdtravelsalongtrail`, red | 6 of 12 (4 a pair too near, 2 not together in time) | 0 of 12 |
| Small pen, copies with a pair over 20 ticks | 6 of 8, longest 355 ticks | 2 of 8, longest 91 |
| Three Brachiosaurus, the same | 2 of 12, deepest 2.80 blocks | 1 of 12, deepest 0.55 |
| `grazingherdholdshardminimum`, red | 0 of 6 | 0 of 6 |
| The leader's journey in the trail scene, median | 595 ticks | 647 ticks |

- In the program the leader comes as far as before, the herd follows as close, and as many graze spots are reached.
- Unit tests: `aHeadingWhoseTurnSwingsTheTrunkIntoAMateIsClosedUnlessTheAnimalMakesRoom` is red without the rule, without each of the two exceptions, and when a step back does not end with the next `steerTo`. Three more in `LevelBodiesTest`. No unit test holds that `TravelFollow` calls `stepBackTo`.
- The run above was before the exception for the step back. The wide set of herd scenes runs with the last form.
- Tried for the note of the review (a mate that closes only the turn can refuse to step aside, `CrowdRelief`): to ask it for the whole width of the turn gives no gain in the program, so it stays as it is.
- The price: animals stand longer (grazing Brachiosaurus 129 in place of 13 of 2,400 ticks each) and take more herd paths (1.4 a run in place of none).
- Cost: 1 to 7 microseconds more per evaluation in my measure. The reviewer measured 2 more for Gallimimus and about 30 for the long species, so about 1 ms per tick for 100 of those at 31 evaluations.
- Tried and of no use for these pairs: a step back in an unstack, and the ring rule.

**For the backlog: a step back after failed side steps** (between two herds, after 3 side steps with no heading). It does not help in the program. An earlier count of mine (12 to 4 of 840) came from a version in which all species walked at one pace, and does not hold.

| Set-up, 240 runs each | Stuck without / with | Runs with a gap under 0.99 without / with |
| --- | --- | --- |
| Brachiosaurus, crossing | 0 / 0 | 3 / 19 |
| Brachiosaurus, head-on, 24-wide track | 4 / 4 | 40 / 42 |
| Triceratops, head-on | 0 / 0 | 9 / 9 |
| Triceratops, 45 degrees | 1 / 0 | 10 / 10 |
| Gallimimus and Triceratops, 45 degrees | 0 / 0 | 0 / 0 |
| Triceratops and Brachiosaurus, 45 degrees | 0 / 0 | 0 / 0 |

**A pile of 100 on 5 x 5 blocks** (Task 29) comes apart slowly, on the old base as on `g5b`, and the time varies much from run to run. No rule of this task is the cause. `g5e.patch` (the turn rule inside one herd again) is not used.

## The last patches of group 6

**A turn on the spot goes into another herd** (`onspot.patch`, `BodyGuard.guard`). The one-spot scene was red in 4 of 146 copies. In the logged one (t18spotc, 354 and 357) a Triceratops turned where it stood. It had no forward input, and for such an animal the guard ended before it looked at the turn. The turn went on for 108 degrees, until its chest was 0.33 too near to a Gallimimus, and there the guard held it. Now the guard looks at a turn on the spot too, but only for animals of another herd.
- `aturnonthespotstopsbeforeananimalofanotherherd`: 4 of 4 red without the cure (t18onspot_broken), 4 of 4 green with it (t18onspot_run). In the same run 60 of 60 one-spot copies were green.

**Known limit: a mate on a herd path pushes a standing animal into another herd.** One of 6 copies of the two crossing Brachiosaurus herds was red (t18onspot_run, 563 and 566, tick 1176, 0.77 too near). 566 stood with no free way and slid 1.8 blocks west, while its mate 565 walked west behind it on a herd path. On such a path an animal passes through its mates, and vanilla moves the one that stands. That 565 did it is read from its place and the pulses; no log line says it. Before, 3 of 82 copies were red with "too near", without such lines.

**A mate that is asked in a corridor stood for nobody** (`crowd.patch`, `CrowdRelief`; cause found by the builder of Task 29). In a corridor 2 wide the asked mate stepped forward, then stood for up to 60 ticks until the asker had passed, which nobody can do there, and the file behind it stood too. Now it stands aside only where a mate can pass after the step (`HerdSpacing.roomToPass`, the room on both sides together). So it holds also for a gap or a lane in a pen without a file.
- Task 29's poke: last crossing after 3,077, 3,120 and 2,648 ticks without the cure, 2,655, 2,681 and 2,693 with it (t18pokeC). That run had two more changes in the file, see below. What goes in has only the room question.
- `amateaskedasidewherenobodycanpasswalksonatonce`: red with the old file (t18scene4_old, tick 25), green with the new one (t18scene4). It asks the rule itself, through the read-only `HerdMoveControl.letsMatePass()`. Three earlier forms measured how long the mate stands. Two were green with the old file too, because the step ended as "no room" there. The third was red with the new file as well, in 2 of 8 copies: the mate stood in its place by order of the test.
- Limit: the room is measured with the width of the asked animal for both. A half-grown Brachiosaurus in a corridor 4 wide says that an adult can pass it, and it cannot (note of the review).
- **Not taken in:** two changes of Task 19's builder (a side step that stands behind another animal ends at once; after a step that ran out of time the same mate may ask again at once). Their builder measured 5 of 110 orders of the leader over 100 ticks with them and 3 of 224 without. The first one has two logs behind it (t19s14_1 copy x7, t18spotc 354 behind 358). For the backlog.

**The stuck ladder of wide followers and four small points** (`fix4.patch`, findings A1 to A5 of the final review A).
- A1: a steering point lies at most 3 blocks ahead, and the ladder counted it as "arrived" within the width and 2 blocks. So no rung ever began for a steered Triceratops, Tyrannosaurus or Brachiosaurus. It counts from 2 blocks on now, for every width (`StuckLadder.isSteeringOn`).
- **SHOULD 1 of the review** (in `crowd2.patch`): with A1 alone the ladder began for a Brachiosaurus that nothing holds, 9 % at the set-off and 33 % behind a leader that stops and goes, in the reviewer's program. So a turn that is not over counts as a wait now (`StuckLadder.waitsForItsTurn`), and the window is longer for a slow animal: 79 ticks for a Triceratops, 85 for a Brachiosaurus, 60 for the others (`StuckDetector.windowTicks`).
- **Proof in the game:** `asteeredtriceratopsthatblocksholdgoesupthestuckladder` is red in 4 of 4 with the old measure (t18a1old) and green in 4 of 4 with A1 and SHOULD 1 (t18a1urg).
- **Where A1 matters in play:** on an urgent trip, to water or food. On a roaming journey a member in a closed place counts as cut off after about a second (Task 22) and grazes there, so the ladder rests. The first form of the scene was a roaming journey, and it was red with the cure too.
- In the big run g6X (all scenes, before SHOULD 1) 5 steered Triceratops followers started the ladder that only A1 lets start, with the point 2.98 to 3.27 blocks away: 283, 662, 764, 934 and 1421, in `twoherdsthatmeetheadonbothgettotheotherside`, `atriceratopsherdgoesbeforeagallimimusherd`, `aleaderwhosewalktoaneedendswhileitwaitsgoesonwhenitsturncomes`, `whenthefirstherdisheldinthegapfor200tickstheorderchanges` and `twotriceratopsherdsthatmeetheadonbothgettotheotherside`. No Brachiosaurus and no Tyrannosaurus. Each went to the first rung only (a new path), and all five scenes were green. I did not find out what held them.
- A2: an animal that got on before its new path came drops the ask (`StuckDetector.hasGotOn`).
- A3: the ladder takes only its own request out of the line (`SearchControl.withdrawRequestTo`).
- A4: an animal is not "held by an animal" while a move operation runs. The other half of the proposal is left out: the wait of the turn gate for a mate behind lasts up to 200 ticks, longer than a walk can, and the second walk end at one place would end the journey.
- A5: `HerdMoveControl.cadence` is deleted.
- Not covered by a unit test: A4, and that `TravelFollow` calls `stepBackTo` (the guard and the follower need a living animal).

## Open: the trail scene (`herdtravelsalongtrail`)

**12 of 68 copies are red with the code of g6x:** 4 of 20 (t18logx), 4 of 24 (t18trlog), 4 of 24 (t18trlog2). In 8 of them a pair was too near for over 20 ticks, in the other 4 the herd was not together at tick 1,703. The tree with the first form of the turn rule was green in 24 of 24 (t18Ton, t18turn_on2).

With `crowd2.patch` in it (t18final1_run) 1 of 7 copies was red, a pair too near at tick 257. That run was stopped from outside at 16:04, before it was through; so was the bisect run trailV (1 of 5 red). So the scene stays optional.

**That does not show that a later change is at fault.** The copies are not independent: copy 23 of t18trlog and copy 5 of t18trlog2 have the same tick (201) and the same two places. The start runs into a few fixed courses, and any change of the code leads to others.

| Cause, from the logs with a line per tick | Copies |
| --- | --- |
| A mate on a herd path pushes a standing animal into the next one. Proved in t18trlog2 copy 14: 248 is on the path and touches 251, which slides 0.5 blocks into 255 | 14; 22 of t18trlog looks the same |
| A herd path ends in a mate, 1.03 too near. The code looks for mates at the goal, and the path ends up to 2 blocks before it | 23 of t18trlog, 5 of t18trlog2 |
| A small one, 0.12 too near: one stops, and the other walks past it | 17 of t18trlog |

- **For the backlog, the second cause:** ask for a free place also 2 blocks before the goal, in `TravelFollow.askPathFrom` and at the fallback goal (file of Task 21). Not built: the proof needs many copies.
- **For the backlog, the first cause:** what a herd path does to the mates that it passes. Without the push the walker stands before the mate, or the two bodies overlap. That is a question of looks for the lead.
- After the arrival the ladder took about 5 Gallimimus per copy for stuck (230 in 48 copies), with no block near. With SHOULD 1 there were still 20 in 5 complete copies (t18final1_run), so it does not stop that. The cause is open.

## Not run

- `StuckGameTests` with the longer window of `crowd2.patch`: the scenes compile, none of them has run.
- The full set of scenes with `crowd2.patch`. The big run g6X was before it.
- neoforge was not compiled with any of my last patches. `onspot.patch`, `crowd.patch` and `fix4.patch` each add a line to `ModGameTestProvider`; `crowd2.patch` adds none.
- Without a game proof: A2, A3 and A4 of `fix4.patch`.

## For the plan (the controller edits it)

- Inside one herd too: a heading is closed when the turn to it swings the trunk into a mate, but not for an animal that makes room (rule 12).
- The guard looks at a turn on the spot, for animals of another herd.
- A mate stands aside only where another one can pass after its step.
- Task 16, detector: a steering point counts from 2 blocks on, a walk target from the width and 2 blocks on.

- Make-way: a follower asks an animal of another herd after 10 ticks (rule 13).
- Between two herds: the look at the whole turn, the 0.05 over the minimum, the other side after a side step with no heading, straight on past an animal that holds a leader, and no turn through another animal (rule 12).
- With group 5: a grazing leader steps aside for a member on its own path ("leader first" holds in all other cases), and an asked mate stands until the asker has passed.
- With `g5f.patch`: a ring of animals that hold each other opens, one goes back (new rule).
- `HELD_LEADER_TICKS` 1,200 in place of 600.
- The limits of the last sections, for the playtest list: two herds that meet, a Brachiosaurus herd and one of another species. No scene runs such a pair.
