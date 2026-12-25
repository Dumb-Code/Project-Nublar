# F2.2 fix pass, part 1: report (2026-12-24)

Patch: `S/fix1/fix1.patch` against `S/g6` (17 files, applies clean with `patch -p1`). Tree: `S/fix1/tree`. No game ran and nothing is committed. **Run the data step first:** the patch holds no generated JSON, and the two new GameTests and the three padded ones need it.

## The repairs

| # | State | What |
| --- | --- | --- |
| 1 | done, not run in game | New `GrazeFollow.feetAt` asks `isPositionEntityTicking` before it reads a block. The leader (`grazeMove`), the followers and the resting members (`RestFollow` calls `GrazeFollow.pickSpot`) all pick through it. Journey targets and legs asked this before. |
| 2 | done, not run in game | The reach stays 40 where `hasChunksAt` says that all of it is loaded. Else it is **31**: 32 blocks are loaded round each place of a chunk that ticks, and vanilla's look reads one block beside. 32 is wrong. For an animal with a home it is **20**, because vanilla moves its place by up to half the reach. |
| 3 | done | The room behind the last slot is 2 blocks (was 1). The number is now in `JourneyPolicy.BLOCKS_BEHIND_LAST_SLOT`; before, `HerdLeading` added it where no unit test saw it. |
| 4 | done | `HoldRing.hasMoved` measures the level distance only. |
| 5 | done | See below: two of the three rules had a test already, the third has one now. |
| 6 | done, small | `GapTurns.isOutBeside`: an animal within 1 block of a place of its path is also past it by the way that led there. The limit of 1 block keeps an animal beside a doorway from counting as through it. |
| 7 | done another way, not run in game | 32 blocks of padding round the three arenas. A radius of 18 cannot protect them, see below. |

**Repair 5.** The three rules are NOTE 4 of the review (line 326). I took each out of g6's code: the order of rule 2 and rule 3, and "rule 3 not within one herd", each turn a test red already. The call in `BodyGuard` had none. `goesStraightOn` is now a static method that also asks for the other herd, with two tests. A unit test still cannot see the call itself in `guard`. `HerdSteering`, `LevelBodies` and `HerdSpacing` are not touched.

**Repair 7.** `aTiredSwimmer...` needs to see a bank 26 blocks away, so with 18 it would find none. In the two tanks the arena to the west begins 9 to 11 blocks from the swimmer, inside 18. Padding moves the neighbours more than 32 blocks away, and the search radius stays as in play. `HerdScaleGameTests` does the same. Price: vanilla clears a larger box for three tests.

## Files
Under `common/src/main/java/net/dumbcode/projectnublar/`: `entity/dinosaur/ai/behavior/need/SoloHuntRoamBehaviour`, `entity/dinosaur/ai/behavior/social/` `BodyGuard`, `GapTurns`, `GrazeFollow`, `HerdLeading`, `HoldRing`, `JourneyPolicy`, `LeaderJourney`; `gametest/` `EdgeOfLandGameTests`, `GameTestInit`, `JourneyWaterGameTests` (Javadoc only).
Tests: `need/SoloHuntRoamBehaviourTest` (new), `social/` `BodyGuardTest`, `GapTurnsTest`, `HoldRingTest`, `JourneyPolicyTest`.
NeoForge: `datagen/ModGameTestProvider`.

## Unit tests
g6: 4,308 ok, 238 failed. With the patch: 4,314 ok, 238 failed, the same 238. Six new tests.

Expected numbers changed in one test, because the rule changed: `JourneyPolicyTest.theLeaderWalksInlandUntilTheWholeHerdHasRoom`. For a column of 20 blocks the leader is far enough at 22 (was 20), and from 6 it has 16 to go (was 14). The parameter is now the bare column; before, the caller had added 1.

| Test | Red when |
| --- | --- |
| `SoloHuntRoamBehaviourTest`, 2 tests | the reach is 32 (both red); the home reach is 31 (one red) |
| `HoldRingTest.anAnimalThatHopsOnTheSpotHasNotMoved` | height counts |
| `JourneyPolicyTest.theLeaderWalksInland...` | the room is 1 block |
| `GapTurnsTest.aLeaderThatComesOutOnTheOuterSideOfATurnIsPastTheEdge` | the new rule is out; the limit of 1 block is out |
| `BodyGuardTest.pastAnAnimalOfAnotherHerd...AndNotPastAMate` | the rule is out; it also lets a body past a mate |
| `BodyGuardTest.aBodyWithNoWayDoesNotWalkOnStraightAhead` | the look for a way is out |

`GapTurnsTest` holds the rule, not its call in `placeAhead`. `ModGameTestProvider` is checked only in part: without Gradle, javac stops at one line that the patch does not touch (`getName` is final without the access transformer).

## GameTests to run
New, both with no red proof yet:
- `aherdthatgrazesattheedgeofthelandpicksnospotthatdoesnottick`. Broken copy: take the `isPositionEntityTicking` lines out of `GrazeFollow.feetAt`. Must say "a graze move of the leader does not tick" or "the spot of ... does not tick".
- `ahunterattheedgeofthelandloadsnochunk`. Broken copy: `reachInLoadedLand` returns `reach`. The watch must name `SoloHuntRoamBehaviour.getTargetPos`.

Changed:
- `atiredswimmergetstoabanktwentyfiveblocksaway`, `afterafailedsearchathirstyswimmermaywalktoitswater`, `inalakewithnobankitkeepsitsgoalandsearchesonceper200ticks`

Touched by the repairs:
- 1: `aherdthatwalkstotheedgeofthelandloadsnochunk`, `grazingherdholdshardminimum`, `grazingmembersstayput`, `smallleadermoveskeepgraze`
- 3: all of `JourneyWaterGameTests`, first `aherdthatarrivesnearthefarbankwalksonuntilallhaveroom`, `wherethebankisnarrowtheleadermakesroomforasinglefile`, `onabankwithnoroomnobodygoesbackintothewaterwhenthejourneyends`. Their limits did not change (14 to 20 and 19 to 26 blocks; expected about 16 and 21.6).
- 4, 5: the ring scene, the crossing scene and the head-on scenes of `HerdBodyGameTests`
- 6: the gap scenes of `GapGameTests`

## Limits that stay
- A spot is checked when it is picked. When the player walks away later, a follower can still walk to an old spot in land that has stopped.
- A lone hunter can still pick a place in loaded land that does not tick and stop there, as each vanilla animal does.
- `hasChunksAt` also says yes for a chunk that is still loading. A read there finishes that load; it loads no land that nobody wanted.
- The later review of Task 18 (its line 380 on) lists more rules with no unit test: standing aside for a mate, its 60 ticks, its end by an urgent journey, mates only. Not in this patch.

## Plan and backlog changes (for the controller)
- Task 21, as built: 2 blocks of land behind the last slot, not 1.
- Task 29, findings 3 and 4: closed when the two new GameTests are green and their broken copies red.
- Task 23, note on `isPast`: closed by calculation and unit test.
- Lists: 2 new GameTests, 6 new unit tests. `graphify update .` after the patch is in the worktree.

# Part 2 (final review C)

Patch: `S/fix2/fix2.patch` against `S/g6v` (26 files, applies clean with `patch -p1`). Tree: `S/fix2/tree`. No game ran and nothing is committed. **Run the data step first** (6 new GameTests, one that is required now) and `spotlessApply` on the changed files.

## What was built

| # | State | What |
| --- | --- | --- |
| S1 | done, not run in game | See below. |
| S2 | done, not run in game | `watch` uses `PresetCommand.dinosaurOf`, which is package-private now. |
| S3 | done | `herdtravelsalongtrail` is required. The helper `optionalHerdTest` and the Javadoc paragraph are gone. The Triceratops test is as it was. |
| L1 | done, not run in game | `PathSearch.searchAside` skips the gate while the game does not run normally. |
| L2 | done, not run in game | `RoomRecords` compares `RuleReloads.count()` once per tick and marks each record stale. A count and no listener, because a reload can come from the thread of the file watcher. A measure that runs at that moment is measured again too. |

**S1, the limit.** New record `HerdReach` (highest jump, and highest climb = "step or jump, the higher one"). `HerdLeading.refreshJumpLimit` takes the lowest of all loaded members and young, once per 20 ticks. The search steps up at most `min(maxUpStep, limit)`. This holds for the legs of the leader and for the fallback paths of its followers, as the jump limit does, and in a pen too. When the limit gets lower, a path in use with a higher step ahead is given up.

**S1, the mark.** `YoungGuard` sees a step up of more than 1 block in one tick. `LeaderTrail.markStep` marks the trail up to behind the edge, because the body rises half its width before the edge, and a young can stand between the two. `YoungGuard.look` then sends an adult back as it does for a jump.

**S1, the direction.** Only a rise has a limit or a mark. A way down is free for all, as with the jump rule. The same bank is a wall on the way back up. So a roaming herd with a young that goes down into a hollow with no ramp finds no roaming way out of it; an urgent trip still leads out, and then an adult goes back for the young.

**S1, more than asked:** a parent with no herd has the same rule for its strolls and its way back. A9 holds for it too, and the code is the same.

## Unit tests
g6v: 4,318 ok, 238 failed. With the patch: 4,324 ok, 238 failed, the same 238. Six new tests. `PathAskTest` changed only in the signature of its fake.

| Test | Red when |
| --- | --- |
| `HerdReachTest` (3) | the young does not lower the climb; the jump does not count as a climb; no look yet reads as an endless jump |
| `LeaderTrailTest.aHighStepMarksTheTrailUpToBehindItsEdge` | the mark ends at the step; a larger ring loses it; a new journey keeps it |
| `YoungGuardTest.aHighStepHoldsWhoeverStandsBeforeItAndCannotClimbIt` | the mark is not read |
| `YoungGuardTest.onlyAStepUpThatIsHigherThanTheLeastOneIsAHighStep` | a step of 1 counts; a lift by something else counts |

## GameTests to run (no red proof yet)

| New test | Broken copy | Must say |
| --- | --- | --- |
| `asearchwithasteplimitgoesdownahighbankandnotupit` | `FenceAwareNodeEvaluator.prepare`: `this.stepUp = this.step` | "a way to" the top |
| `aherdofbrachiosauruswithayoungofthirtypercenttakestherampupatwoblockbank` | the same | "the leader stepped up 2.0 blocks" |
| `onanurgenttripoverabankoftwoblocksanadultcomesbacktotheyoungbelowit` | `HerdLeading.recordTrail`: no `markStep` | "the adult is at ..." at the time limit |
| `watchtakesapartofthebodyforitsanimal` | `watch` tests `instanceof Dinosaur` again | the command fails |
| `theroutecommandworkswhilethegameisfrozen` | no `runsNormally` | "route pin answers" with the budget key |
| `areloadoftherulesmarkstherecordstaleandthepenismeasuredagain` | no call of `followRules` | "the pen reads as before" |

Also: `herdtravelsalongtrail`; the other tests of the young in `JourneyGameTests` (oak fence, urgent trip, leader with no other adult, lone parent); `asearchwithjourneylimits...` and `whenthelimitsofitsgoal...`; all of `RoomGameTests`; the route, watch and preset tests; the Brachiosaurus bank tests.

The most likely trouble is in the two Brachiosaurus scenes: their places and time limits (4,000 ticks) are guesses. If the leader finds no way to the ramp, look at its node cap of 200 first.

## Limits that stay
- A herd member on a walk of its own (food or water while the herd grazes) can still step up a bank and leave its young below. The limit is for journeys and strolls.
- With no way round, a roaming herd with a young does not go up the bank: its journey ends or takes another heading.

## Plan and backlog changes (for the controller)
- Tasks 21 and 31, A9: the rule holds for high steps too. Hand-back: S1 needs no line under "Limits", and S3 none under "Not finished".
- Backlog: L1 and L2 are done, once their GameTests are green.
- Lists: 6 new GameTests, 6 new unit tests, one GameTest from optional to required.

## Part 2, correction of the ramp scene (`S/fix2/fix6.patch` against `S/g6x`, only `JourneyGameTests`)

The scene was green in the broken copy (`bad2ramp`), so it proved nothing. Cause: the ramp began at row 14, and the leader walks in row 12.5. Its body is three columns wide, and one column on the ramp lifts the whole body. So the ramp was only one or two rows aside, and its two steps of 1 cost as much as one step of 2. A small model of the search (my own, not the game code) shows it: with the old place the way takes the ramp or the bank, depending on the row where the leader starts.

Now the ramp begins at row 18. In the model an adult takes the bank from each start row tried, and with the limit it finds the ramp after 36 to 138 of its 200 nodes (8 start rows, from three rows north of its place to four rows south). Before the journey the scene also asks for the leader's own way with no limit and wants one step of 2 in it. So it says itself when the bank is no longer the natural way. Compiled only; both copies must run again.

## Part 2, second correction: the ramp scene and the trip scene (`S/fix2/fix7.patch` against `S/g6x`, with fix6 in it)

The section above is wrong in two points. Its model left out the price of a body that hangs over an edge (8 per place, `NodeSupport`), so "an adult takes the bank from each start row" does not hold. And the check of the leader's own way was red in all copies ("an adult finds no way up on tick 2"). It is gone.

**Likely cause of both red scenes (model, not shown in the game).** With that price a search in open ground looks at its 200 places before it finds a way over a step of 2 blocks. With the ramp at row 14 or 18 the leader then takes the ramp in the model with and without the limit.

**Trip scene.** The logs of the good and the broken copy show the same end places, about where the animals start. They show no tick before that. So the leader did not get over the ridge, and the mark and `YoungGuard` were never tested. The herd area is no cause: its radius is at most 13.4 blocks and the pool is about 17.5 away.

**Repairs (tests only).** The trip scene is in a closed lane (rows 8 to 14), where the model needs 77 places to the pool and 94 back. It is also red now when the trip ends before the adult is back over the ridge. New scene `aHerdOfBrachiosaurusWithAYoungDoesNotStepUpABankOfTwoBlocks`: a lane that ends at the bank, with no ramp. The ramp scene keeps row 18 and has no check of its own way.

Compiled only. Nothing here ran in the game.

### After the run of 15:53 to 16:05

- **Step limit: proven.** The lane scene is green in the good copy and red without the limit ("the leader stepped up 2.0 blocks"). The ramp scene is green in both, so it proves only that the herd arrives.
- **Trip scene: still red in the good copy.** The mark and the guard work, but the second adult stood 3 blocks beside the leader in the lane and could not turn. Now the leader is 7 blocks farther on (`fix7.patch`: ridge x 14 to 16, pool x 28, second adult at x 18.5).
- **A fault in the mod code, `YoungGuard`.** From tick 360 the young stood at the foot of the ridge, and the path of the adult ended on top of it ("does not reach"). A path counts the north-west column of a body. An adult 3 columns wide has no room in the block of a young with a step to its east or south. `fix8.patch` gives the walk a goal with room (`roomBeside`). Unit tests: 4,333 ok and 238 failed as in the base; without the rule only the new test is red too.
- **Open: why the leader of the old trip scene never moved.** It had the walk target to the water, but no path in any of 99 samples. The place limit alone does not explain that, because a search that is cut off gives a part of the way. So "likely cause" above is not confirmed.

### The leader that stood thirsty (`fix9.patch`)

The open point above is answered from the code and the log of `two_old`; the GameTest has not run yet.

- The first search finds a part of the way (199 of 200 places, 12 nodes). The goal is water, so a second search is asked in the same tick. A herd of a large species has one search in a tick (`FallbackBudget.LARGE_PER_TICK`), so the second one is refused and kept for the next tick.
- `SetWalkTargetToWaterSource` gives the animal a new `WalkTarget` in each tick. `PathSearch.isStillWanted` compared that object, so the kept search was dropped, and all began again: a refusal in each tick, and no wait of 40 ticks, because a refusal is no failed path.
- Cure: a kept search lasts as long as the walk goes to the same named goal (`isNeedGoal`). The second search then runs in the next tick, and the leader gets the part of the way.
- The limit of 200 places only starts it. It stays as it is.
- New GameTest `aThirstyLeaderOfALargeSpeciesGoesAPartOfItsWayWhenOneSearchFindsNoMore`.

### Late review, S3 (`fix10.patch` against `S/g6y`)

`YoungGuard.isUnderfoot(Dinosaur, BlockPos)` now says "not free" for a block in land that is not loaded. `roomBeside` and `besideObstacle` read through it, so neither look loads land. A wide adult then gets a goal with its whole body in loaded land, or the block of the young. Unit tests: 4,337 ok, the usual 238 failed. No test holds the call of `isLoaded` itself: the new unit test holds only what `roomBeside` does with such blocks.

### The trip that ended while an adult was on its way back (`fix11.patch` against `S/g6z`)

- Cause: at the end of a journey the herd closes up for 100 ticks at least, and it grazes as soon as each member is at its slot. An adult that just got its order to go back can still stand at its slot, so it counted as arrived. The end of the journey also deleted its order.
- Cure: before the herd grazes, `YoungGuard` looks once more, and the end waits while an adult is on its way, up to 600 ticks from the start of the close-up (`GUARD_WAY_TICKS`, a guess). The adult keeps its order while the herd grazes, until the next journey.
- `JourneyStateTest`: one test said that the order ends with the journey. That rule changed, so the test now says that it ends with the next one.
- New GameTest `afterAnUrgentTripTheAdultStaysWithTheYoungBelowTheBank` (300 ticks after the trip).
- Open, for the lead: nothing brings the herd back to the two. The next journey ends the order.
- Unit tests: 4,342 ok, the usual 238 failed. The GameTests have not run.
