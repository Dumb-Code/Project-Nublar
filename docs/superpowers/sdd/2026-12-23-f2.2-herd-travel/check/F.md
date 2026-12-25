# Check F: Tasks 21, 22 and 23

Checked at HEAD 57332ee5. The graph did not exist yet when I began, so the search was by text; when it was there I asked it for the callers of `pickSpot` and `startJourney`, and its answers agree. Vanilla: the 26.2 sources jar of `common/build/moddev/artifacts` and the bytecode of the Fabric merged jar. SmartBrainLib 2.0.3: bytecode. Nothing was built or run.

Each OLD was tested by script: it stands exactly once in the plan. Entries of one line do not overlap. Entries on lines 84, 87, 90, 91 ("How vanilla and the mod do it today") can be in the report of another checker too; apply each once.

## 1. Corrections

```
@@ 90
OLD: `HerdNeeds.mayLeaveForNeeds`), and the leader at any need.
NEW: `HerdNeeds.mayLeaveForNeeds`), and the leader at any need; no unit test calls that method.
```

```
@@ 91
OLD: clears it when there is none (`Dinosaur.java:2275`,
NEW: clears it when there is none (`Dinosaur.java:2370`,
```

```
@@ 91
OLD: not empty within 20 blocks (2278); "holds its food"
NEW: not empty within 20 blocks (2373); "holds its food"
```

```
@@ 91
OLD: (`E/ai/behavior/need/SoloHuntingBehaviour.java:74` to 79, with `Dinosaur.isHuntTarget`, 2052)
NEW: (`E/ai/behavior/need/SoloHuntingBehaviour.java:74` to 80 and 92 to 103, with `Dinosaur.isHuntTarget`, 2147)
```

```
@@ 91
OLD: (`E/ai/behavior/need/EatCarcass.java:260` to 268)
NEW: (`E/ai/behavior/need/EatCarcass.java:288` to 296)
```

```
@@ 91
OLD: (`SoloHuntRoamBehaviour`, `Dinosaur.java:2367`; it needs
NEW: (`SoloHuntRoamBehaviour`, `Dinosaur.java:2462`; it needs
```

```
@@ 84
OLD: (`Dinosaur.mayWalkForNeeds`, 2325)
NEW: (`Dinosaur.mayWalkForNeeds`, 2420)
```

```
@@ 87
OLD: (`G/JumpGameTests.java:539` to 570)
NEW: (`G/JumpGameTests.java:651` to 688)
```

```
@@ 87
OLD: (`G/JumpGameTests.java:228` to 244, 745 to 786)
NEW: (`G/JumpGameTests.java:231` to 245, 858 to 899)
```

```
@@ 1032
OLD: (the three walk starts at 2313 to 2316 through `mayWalkForNeeds`, 2325; the starts of `Drink`, `EatFromMeatFeeder`, `Eat` and `EatCarcass` at 2337, 2340, 2343 and 2350)
NEW: (the three walk starts at 2408 to 2411 through `mayWalkForNeeds`, 2420; the starts of `Drink`, `EatFromMeatFeeder`, `Eat` and `EatCarcass` at 2432, 2435, 2438 and 2444 to 2445)
```

```
@@ 1032
OLD: `DinoGroup.startDrag` (298 to 314) and `adoptTarget`
NEW: `DinoGroup.startDrag` (304 to 315) and `adoptTarget` (385 to 391)
```

```
@@ 1032
OLD: (`findPath`; 39 and 245 to 248: six rows up, inside the lift limit)
NEW: (`findPath`, 93 to 122; 39 and 249 to 266: six rows up, inside the lift limit)
```

```
@@ 1032
OLD: `S/ClimbOut.java` (32 to 54, 162 to 173:
NEW: `S/ClimbOut.java` (34 to 57, 171 to 189:
```

```
@@ 1055
OLD: in the brain list of `Dinosaur` (2367).
NEW: in the brain list of `Dinosaur` (2462).
```

```
@@ 1093
OLD: `aHerdOfVelociraptorsGoesOverAnOakFence` (745 to 786)
NEW: `aHerdOfVelociraptorsGoesOverAnOakFence` (858 to 899)
```

```
@@ 1064
OLD: the tests of `JourneyPolicyTest` for `restHours` and `roamMayStart`; the tests of `HerdNeedsTest` for `mayLeaveForNeeds` (the 40 % limit, one answer for both needs) are written again for `mayLeaveFor`: list each old name with its successor.
NEW: in `JourneyPolicyTest`, `aRoamingJourneyStartsOnlyInTheDayWithThreeQuartersStamina` (479) is written again for the new night rule and keeps its name and its stamina lines; `restHoursAreTheSpeciesSleepWindow` (462) stays as it is, because `restHours` keeps its answer. `HerdNeedsTest` has no test of `mayLeaveForNeeds` today, so none goes: its three tests of `isCritical` (11 to 26) stay, and the tests of `mayLeaveFor` are new. They run on a pure overload that takes the levels and the state of the journey, because no unit test can build a `Dinosaur`.
```

```
@@ 1078
OLD: `S/HerdArea.java` (`pickSpot`), `S/GrazeSpots.java`, the mixin pair pattern.
NEW: `S/HerdArea.java` (`pickSpot`, 95 to 118, with the test `usable` that its caller gives), `S/GrazeSpots.java`, the mixin pair pattern (`EntityTypeTrackingMixin` in both loaders).
```

## 2. Text the task needs

```
@@ 1081
OLD: (at the tail of `ServerLevel.updatePOIOnBlockStateChange`; first one map read by chunk,
NEW: (`@At("HEAD")` of `ServerLevel.updatePOIOnBlockStateChange`, which `Level.setBlock` calls after the change, 264. Never `@At("TAIL")`: the class file of the game returns early when the POI type did not change, so on Fabric a tail injection would miss nearly every block change; the decompiled source does not show that return. First one map read by chunk,
```
Why: Bytecode of the Fabric jar: `ifeq 23; return` at offset 22, a second `return` at 55. A tail injection takes only the last one. The NeoForge dev jar is compiled again and has one `return`, so the fault would show on Fabric only.

```
@@ 1086
OLD: A block change at a cell or beside one, or a fence report there (`FenceReports.listen`), marks the record stale
NEW: A block change at a cell or beside one whose collision shape or fluid differs before and after it, or a fence report there (`FenceReports.listen`), marks the record stale
```
Why: BD-25 part B has this filter; the sentence of the plan reads as if every change counts. Grass that spreads, a crop that grows or a lamp that switches would else keep a planted pen stale, and a stale pen gives only near targets.

```
@@ 1085
OLD: The fill goes where the body can walk, step, drop and wade. It takes no jump:
NEW: The fill goes where the body can walk, step, drop and wade; it crosses deep water by swimming, and deep water is no floor. A journey target or a graze spot is always a floor cell. It takes no jump:
```
Why: The unit test `aFordIsFloorAndDeepWaterIsCrossedButNoFloor` and BD-25 ask for it; the rule text left it out.

```
@@ 1086
OLD: - **Records.** One per group, body size
NEW: - **Records.** They lie in `RoomRecords`, by the `DinoGroup` or by the lone animal, not in a field of `DinoGroup` or of `Dinosaur` (Tasks 26 and 25 have these two files in this group). `RoomRecords` drops the records of a herd or an animal that is gone. The record of a herd is the one that holds the feet of its leader; a leader that walked out of it has no result until the next fill ends: the running journey keeps its target, and its limit is 0 until then. `AreaWatch` is public, because the mixins call it. One per group, body size
```
Why: BD-25 puts the records into group fields; the owner table gives those files to other tasks. An open-ground journey (156 to 314 blocks) always leaves a record of 16,384 cells (about 90 blocks).

```
@@ 1082
OLD: - Modify: `S/HerdArea.java`, `S/GrazeSpots.java`, `S/LeaderJourney.java` (`journeyTarget`, 171 to 179, and the jump limit of a leg), the two mixin JSON files,
NEW: - Modify: `S/HerdArea.java`, `S/GrazeSpots.java`, `S/GrazeFollow.java` (the spot picks of the followers, today `FollowFormation.pickSpot`, 625 to 660: the test `usable` asks the record), `S/LeaderJourney.java` (`journeyTarget`, 171 to 185, the graze moves of the leader, 211 to 233, and the jump limit of a leg), the two mixin JSON files,
```
Why: `HerdArea.pickSpot` only calls the test that its caller gives. The caller is `FollowFormation` today and `GrazeFollow` after Task 19.

```
@@ 1050
OLD: Water: `Dinosaur.hasWaterInReach()`. Food:
NEW: Water: `Dinosaur.hasWaterInReach()`. A memory that is empty because it was just used is no missing thing: `Drink.stop` (118) clears the water memory, `EatFromMeatFeeder` (141, 150) and `WalkToNearestFeeder` (142) clear the feeder memory, and a loaded animal has none until its first scan; each sensor scans every 20 ticks. So a thing counts as missing only when a second look, 40 ticks after the first, does not find it either; until then the check has no answer and the journey stays due. Food:
```
Why: Else a pack whose journey fell due during a drink sets off from its own water hole in the tick after the drink.

```
@@ 1045
OLD: The leader of an urgent journey that its own need walk started: yes for the need of that walk, at any level; for the other need only below 25 %. The journey keeps its need: WATER when the leader's walk target is its water place, FOOD when it is its feeder or its food.
NEW: The leader of an urgent journey that its own need walk started: yes for the need of that walk, at any level; for the other need only below 25 %. The journey keeps its need: WATER when the leader's walk target is its water place, FOOD when it is its feeder (the walk goes to a block beside it, as `CalfFollow.isWalkingForNeed` tests it, 135 to 149), food on the ground or a carcass (an `EntityTracker`). A hunt roam and the chase of a prey out of the herd area start an urgent journey too (`HerdLeading.graze`, 471 to 480): they count as FOOD.
```
Why: With no need for a hunt, a pack leader at 50 % hunger that finds a carcass on its hunt roam, or that has killed its prey, may not eat it.

```
@@ 1060
OLD: - **Journey limits, from set to clear.**
NEW: - **Journey limits, from set to clear.** While the leader walks to a need, eats or drinks, it asks no leg and counts no path end: today a leg is only a walk target, which `ChaseWalk` does not follow during a drink (`Dinosaur.java:2405`), but `PathAsk` gives the path to the navigation at once and would pull the leader from its water. When the need is met, it asks the next leg to the same target.
```
Why: In `HerdLeading.travel` (221 to 230) the walk of the leader has ended while it drinks, so the next leg is set in that tick.

```
@@ 1040
OLD: - **Night.** A species with the activity window "diurnal" starts no roaming journey from day time 12,000 to 24,000.
NEW: - **Night.** A species with the activity window "diurnal" starts no roaming journey from day time 12,000 to 24,000. This is a new input of `roamMayStart` only: `JourneyPolicy.restHours` keeps the sleep window, because the pause (`HerdLeading.java:263`) and the rest of the followers (`FollowFormation.java:369`) read it.
```
Why: A changed `restHours` would make the herd lie down at 12,000.

```
@@ 1059
OLD: On a calm walk (its wander, `SetRandomWalkTarget` in `Dinosaur`) its searches have the jump limit of its lowest young,
NEW: On a calm walk (its wander, `SetRandomWalkTarget` in `Dinosaur`, 2471) its searches have the jump limit of its lowest young (set from the position that `isValidPositionIf` or `speedModifier` gets: `whenStarting` runs before the target is written),
```
Why: Bytecode of SmartBrainLib 2.0.3: `ExtendedBehaviour.start` calls the start callback before `start(entity)`, and only that writes the walk target.

```
@@ 1059
OLD: `YoungGuard` holds the rule for both cases.
NEW: `YoungGuard` holds the rule for both cases. It notes the young of the adult when a walk with a jump begins and keeps them itself until they are with an adult again: `CalfFollow` drops an adult that is more than 16 blocks away (39, 123 to 125), so after a longer walk the link of `HerdYoung` is gone. One GameTest walks the parent more than 16 blocks from the fence.
```
Why: Without the note the parent never comes back after a walk of more than 16 blocks. `CalfFollow.java` belongs to Task 18 in this group, so the note cannot lie there.

```
@@ 1293
OLD: The roster keeps the young of its herd, set when `CalfFollow` takes or loses its adult, so `forEachYoung` reads no entity list.
NEW: The roster keeps the young of its herd, set when `CalfFollow` takes or loses its adult, so `forEachYoung` reads no entity list. `HerdYoung.forEachYoungOf(adult)` gives the young that follow one adult, also an adult with no herd (Task 21 needs it for D1094).
```
Why: The shared names have only a list per herd, and a parent with no herd has none.

```
@@ 474
OLD: static void forEachYoung(DinoGroup herd, Consumer<Dinosaur> visitor);
NEW: static void forEachYoung(DinoGroup herd, Consumer<Dinosaur> visitor);  static void forEachYoungOf(Dinosaur adult, Consumer<Dinosaur> visitor);
```
Why: See the entry before.

```
@@ 1063
OLD: and at the ledge only when none fits. The lift itself (`ClimbOut`) does not change.
NEW: and at the ledge only when none fits. The lift itself (`ClimbOut`) does not change. The search has one set of up to six goals (`LedgeSearch.findPath`, 93 to 122): it keeps for each goal the ledge that it belongs to, so that `failedLedges` and the set of the tries still go by ledge, and it stays one path search for the set. `findExit` (160) reads the nodes and needs no change.
```
Why: `ledges.remove(path.getTarget())` and `failedLedges.add(path.getTarget())` take the goal for the ledge. `aLedgeThatRefusesTheKickIsNotTakenAgain`, `aWalkThatGetsNowhereLeadsToAnotherLedge` and `oneSearchRunsAtMostSixPathTests` hold these rules and stay.

```
@@ 1116
OLD: The leader of the other herd stops 3 blocks outside, and no member of it enters.
NEW: The leader of the other herd stops 3 blocks outside, and no member of it enters. A leader that waits there is handled before the tests of `HerdLeading.travel`, as a pending leg is (Task 21): no path end, no arrival, no straggler wait, and the leg is asked again when its turn comes. It stands on purpose for the stuck detector: one line in `Dinosaur.isStandingOnPurpose()` for Task 25, named in the report.
```
Why: A walk runs 150 to 249 ticks. A second walk end in one place ends the journey as NO_PROGRESS (`HerdLeading.java:223` to 243, `DinoGroup.java:463` to 472), and a passage of six animals takes longer. At 60 counted ticks Task 16 would start the ladder and send the leader round or into the gap.

```
@@ 1161
OLD: and the stop rule of the look behaviour of Task 24; the saved keys
NEW: and the stop rule of the look behaviour of Task 24; the line of Task 23 in `isStandingOnPurpose()`; the saved keys
```
Why: The hook of the entry before.

## 3. Rule differences

**R1. A hungry pack never gets to the check of A15 (Task 21, "Packs"). A player would notice it.**
- Plan: when food or water is missing, the leader may start a roaming journey, "also when no animal is hungry". The one new condition at the hunt roam is "none while a roaming journey runs" (1055).
- Code: the brain takes the first behaviour of a list that can start (`Dinosaur.java:2427`). `SoloHuntRoamBehaviour` (2462) stands before `LeaderJourney` (2469). Both need "no walk target", and the hunt roam starts each time when the leader has the hunting memory (`SoloHuntRoamBehaviour.java:25` to 26, 82 to 86). The leader gets that memory below 75 % hunger and keeps it up to 90 % (`DinoNeedsUtils.java:46`, 52; `Dinosaur.java:2547`). So with no prey in sight a hungry leader walks from one random place to the next, up to 40 blocks each, and `LeaderJourney` never runs. Only a pack whose leader is not hungry sets off by A15.
- Proposal: the start condition of the hunt roam of a pack leader is false while a roaming journey runs **and** while its next journey is due, so the check gets its turn every 2 to 5 minutes. Between two checks it roams as today. Add a GameTest: a hungry pack with no prey starts a roaming journey when one is due.

**R2. In open country a herd more than about 80 blocks from the player would make only short moves (Task 22, "Runner", "Journey targets", "Jumps"). A player and a server owner would notice it.**
- Plan: a fill stops with "unknown" at the first column that does not tick; "unknown" gives only targets within 24 blocks and no jump. "Open" needs 16,384 filled cells.
- Computed, not measured: on flat ground a fill of 16,384 cells over 4-neighbours is a diamond that reaches about 90 blocks along each axis. With a simulation distance of 10 the land ticks for about 168 blocks from the player, so a herd more than about 78 blocks away meets the edge first and reads "unknown" for ever. With a distance of 6 the herd must be within about 14 blocks. With 5 or less, no herd in open country ever reads "open". Today such a herd makes journeys of 156 to 314 blocks; only its first leg point has to tick (`LeaderJourney.java:152` to 185).
- Proposal: a column that does not tick is not entered and is noted, and the fill goes on. 16,384 cells reached = open. No cell left, with such a column noted = unknown. No cell left and none noted = closed. A pen half outside the loaded area still reads unknown and no chunk loads, so audit 845, its tests and the ruling hold. Open country then reads "open" from a simulation distance of 4 on.
- This departs from BD-25 part B, step "UNKNOWN", so it needs a ruling.

**R3. "An urgent trip for a need ends a roaming journey as today" (1055) is not what the code does. A player would notice a change.**
- Code: only a grazing herd starts an urgent trip (`HerdLeading.java:76` to 80, 471 to 480). When the leader of a roaming journey walks to water, the kind stays ROAM. When its walk ends, `HerdLeading.java:221` to 230 sets the next leg to the same target: the herd goes on with its journey.
- Lines 274 ("It ends a roaming journey, as every urgent trip does") and 1397 ("an urgent trip ... ends it") say the same as line 1055.
- Proposal: keep the behaviour of today. The leader drinks below 25 %, then the journey goes on to its target. A pack journey for water ends there by its "Early end". New text for 1055: "A need walk of the leader below 25 % does not end the roaming journey: after it the leader asks the next leg to the same target, as today." The herd water trip of F2.13 can still end one: that is its rule, not today's.

**R4. No GameTest arena can read "open", so two F2.1 tests cannot pass as Task 22 changes them. No player would notice it.**
- Plan (1093): the two herd tests of `JumpGameTests` wait until the record reads open, "in open ground"; else stop and report.
- Code: vanilla closes each test arena with barrier blocks on four sides, below and above (`TestInstanceBlockEntity.java:366` to 401, `GameTestInfo.java:75`; `openSky` takes only the roof away). The arena of these tests is 64 × 24 (`trackTest`, `ModGameTestProvider.java:2300`), so a fill ends with at most 1,536 cells, and with the fence as an edge at x 24 it reads **closed**. The stop condition is met for sure.
- The same holds for `whenTheLastGapOfAnOakFencePenIsClosedDuringARoamingLegTheLeaderGivesUpItsPathWithAJumpAndNoMemberJumpsOut`, which needs a leg with a jump first. And after Task 22 the tests of A9 in `JourneyGameTests` (`aHerdWithAYoungOfFortyPercentGoesRoundAnOakFence`) are green without A9: the limit is 0 there because of the arena.
- Proposal: a test entry `RoomRecords.setForTest(Dinosaur leader, Result)`, public for `G`, that puts a result for the herd of the leader, as `ChargeFlag.setForTest` does for the charge (Task 8). The two F2.1 tests, the last-gap test and the A9 test set "open" with it. `RoomRulesTest.atTheCapTheResultIsOpen` proves the real way to "open" on its fake level. Add `G/JourneyGameTests.java` to the files of Task 22. The only other way is an arena of 16,384 cells on the herd's side of the fence, for example 130 × 128, one per test.

**R5. "Body length" has no definition (Task 21, "Deep water" and "Walk on from the edge"). A player would notice the distance.**
- The plan uses "long" for nose to tail tip (213: "An adult Brachiosaurus is 11 blocks long"). `BodySpine` has only `trunkLength()` (chest to hip). For a Tyrannosaurus the two are 10.8 and 3.0 blocks, so "2 body lengths inland" is 21.6 or 6.1 blocks.
- `anAnimalThatClimbedOutStandsABodyLengthFromTheEdgeWithinOneHundredTicks` cannot run on the bank of `ClimbOutGameTests`, which is 8 blocks wide, with the first meaning. The other climb-out tests would fall back to the ledge there and stay as they are.
- Proposal: nose reach + tail reach at the animal's size, the plan's own use of the word, with the new test in the 64-block arena. The controller writes the choice into both rules; it stays a value of the playtest list.

**R6. A closed pen of more than 16,384 blocks (about 128 × 128) reads "open". A server owner with a large oak-fence paddock would notice it.**
- By the plan's cap such a herd takes targets outside its fence and may jump it, against the ruling "A roaming journey never leaves a pen by a jump". BD-25 names it as a known limit for its line "Needs more room" only.
- Proposal: no change of the cap; the hand-back and the playtest list name the limit. If R2 goes to the lead, put this beside it.

## 4. Checked and right

- **Task 21:** about 95 references. Unchanged and right: `HerdLeading.java` (188 to 192, 196 to 198, 206 to 211, 220 to 243, 373 to 378), `LeaderJourney.java` (80 to 91, 196 to 207), `HerdNeeds.java` (109 to 116), `DinoGroup.java` (463 to 471), `SetHunting.java` (53 to 57), `ClimbOutOfWater.java` (85 to 88), `ClimbOutGameTests` (119), the seven places that ask for a need, the 49 tests of `JourneyPolicyTest`, `Path.canReach()`. The package pairs `E` to `S`, `E/ai/task` and `E/ai/behavior/need` are in the store. No new class, method or test name exists yet. The files of group 4 do not overlap outside the owner table, except the two points in part 2 (`HerdYoung`, `CalfFollow`). The F2.1 fixes do no part of this task: the kick onto a shelf under water runs only on a path that exists, and `LedgeSearch.findPath` still looks for dry ground only. `FoodWay` decides only whether a bite reaches the food; the pack check does not need it. `WaterPathGameTests.aWanderWalkAndAHerdWalkDoNotRetry` (523) and `SpeciesSpeedGameTests.aSlowWaitingLeaderMovesAtItsFloor` (242) begin a roaming journey by hand; nothing in the task contradicts them, and both must stay green.
- **Task 22:** about 45 references. `ServerLevel.isPositionEntityTicking`, `updatePOIOnBlockStateChange` (called by `Level.setBlock` on each state change), `BodyFit.standY`, `HerdArea.pickSpot`, the three optional graze tests, both mixin JSON files and the mixin twin exist; no `Room*`, `AreaWatch` or `ServerLevelBlockChangeMixin` exists.
- **Task 23:** about 20 references. `BodyFit.sideRoom`, the leader's straggler wait and the owner order of `HerdLeading` and `HerdSteering` are right; `GapTurns` and `GapGameTests` do not exist yet. A 2-wide gap is one lane for a Triceratops 1.45 wide.
