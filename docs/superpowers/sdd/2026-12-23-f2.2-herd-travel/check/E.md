# Check E: Tasks 31, 17, 18, 19 and 20 against the merged code (HEAD 57332ee5)

Limits of this check:
- `graphify query` gives an error: neither the worktree nor the main checkout has a `graphify-out/graph.json`, and git tracks none. All answers here come from the files. The builders need `graphify update .` first, or the graph rule of their brief fails.
- The Minecraft and SmartBrainLib source jars were not in the cache yet. I read the bytecode of 26.2 (`PathNavigation`, `ServerLevel`) and of SmartBrainLib 2.0.3 (`FollowEntity`, `FollowParent`, `MoveToWalkTarget`). So what the methods do is checked; the vanilla LINE numbers (1119, 403, 101, 153) are not.
- Nothing was built or run. Where this report says that a test must fail or a herd falls back, that is worked out from the code and the numbers of the plan.
- The reference counts in part 4 are estimates from my notes, not a tally.

## 1. Corrections

@@ 947
OLD: (868 to 901 before the split: its own index and the bodies it reads)
NEW: (869 to 902 before the split: its own index and the bodies it reads)

@@ 953
OLD: `HerdMoveControl` (868 to 901), `HerdDebugVisuals` (139), `HerdNeeds`, `HerdGameTests`, `SpeciesSpeedGameTests`.
NEW: `HerdMoveControl` (869 to 902), `HerdDebugVisuals` (139). `HerdNeeds`, `HerdGameTests` and `SpeciesSpeedGameTests` name the class in Javadoc only. Three static members have readers outside the herd loop and stay in `HerdBodies` with their names: `WALKING_SPEED` (`GroundSpeed.java:73`, `GroundSpeedTest`, `JourneyPolicyTest`), `PREDICT_TICKS` (`ContextSteeringTest`) and `answersMakeWay` (`HerdMoveControl.java:799`).

@@ 963
OLD: a read of the fallback goal (the field at 262) for `FallbackBudget`
NEW: a read of the fallback goal (the field at 263 before the split) for `FallbackBudget`

@@ 1014
OLD: - **`ProgressMonitor`** counts by game time, so a member that ticks with gaps is judged by the time that passed.
NEW: - **`ProgressMonitor`** counts by game time in the code already (`update`, 50 to 61: every caller gives the game time), so a member that ticks with gaps is judged by the time that passed. No rule changes; a new test `aMemberThatTicksWithGapsIsJudgedByTheTimeThatPassed` holds it, and the eight tests of `ProgressMonitorTest` stay.

@@ 1285
OLD: (65 to 73: today only below a quarter, and never for an animal with a group; 106 to 120, 151 to 159: the choice of the adult)
NEW: (65 to 74: today each animal up to three quarters grown that has no group, so in play mostly a baby below a quarter; 107 to 121, 151 to 159: the choice of the parent, only an adult of its own family, `Dinosaur.isFamily`)

@@ 1285
OLD: `S/JoinGroup.java` (`canBeGrouped`, 125 to 128)
NEW: `S/JoinGroup.java` (`canBeGrouped`, 125 to 129; `Dinosaur.isYoung()`, 1459, is the test "at most half grown")

@@ 1296
OLD: - A young member of an older save leaves its herd at its first tick and follows an adult; no other migration.
NEW: - No old save holds a young member: herds are not saved before Task 26. A member whose growth falls to half or less (by a tool or a test) leaves its herd at the next start test of `CalfFollow` and follows an adult. No migration.

Text outside my tasks that my tasks rest on (another checker may give the same lines; apply each once):

@@ 853
OLD: every ask from test code for a Brachiosaurus is for an animal with no herd.
NEW: one test asks a path from test code for a Brachiosaurus with a herd (`ClimbOutGameTests.aHerdMemberBrachiosaurusGoesUpATwoBlockBank`, 667 to 694), and it is the only search of that herd in its tick: both animals have no behaviours (`LandPathGameTests.walker`, 921).

@@ 87
OLD: (`G/JumpGameTests.java:539` to 570)
NEW: (`G/JumpGameTests.java:651` to 689)

@@ 87
OLD: (`G/JumpGameTests.java:228` to 244, 745 to 786)
NEW: (`G/JumpGameTests.java:231` to 247, 857 to 902)

@@ 89
OLD: `HerdMoveControl` 868 to 901, `HerdDebugVisuals` 139
NEW: `HerdMoveControl` 869 to 902, `HerdDebugVisuals` 139

@@ 89
OLD: (`Dinosaur.java:3021` to 3026)
NEW: (`Dinosaur.java:3122` to 3128)

@@ 95
OLD: (259 pairs in the store)
NEW: (235 pairs in the store)

Note on the last one: 24 pairs left the store with F1.8 (most of them `platform.services`, `block/api/multiblock` and `client.screen` pairs). No pair that "Technical choices", point "Package pairs", allows is among them.

## 2. Text the task needs

### Shared names

@@ 451
OLD: public record Body(int entityId, DinoGroup herd,
NEW: public record Body(int entityId, UUID id, DinoGroup herd,

@@ 451
OLD: boolean resting, boolean onFallbackPath) {}
NEW: boolean resting, boolean tight, boolean wantsToMove, boolean onFallbackPath) {}   // id: rank, slot and band look-ups go by UUID; tight and wantsToMove: the answers of the body's own move control, as GroupManager.bodiesOf reads them today (118 to 121). The hard minimum and HerdSpacing.asksToMakeWay need both

@@ 438
OLD: the time of its last grant stays, and no other asker moves
NEW: the time of its last grant stays, and no other asker moves. Two more public methods of one gate: void restartWait(UUID asker, long gameTime) starts its time between two grants again, with or without a grant before (the guard ended its fallback path: HerdMoveControl.holdPath, FallbackBudget.holdEnded today); void forget(UUID asker) drops the asker and that time (it left the herd: DinoGroup.remove)

@@ 474
OLD: static void forEachYoung(DinoGroup herd, Consumer<Dinosaur> visitor);
NEW: static void forEachYoung(DinoGroup herd, Consumer<Dinosaur> visitor);   static void forEachYoungOf(Dinosaur adult, Consumer<Dinosaur> visitor);   // the second one also for an adult with no herd (Task 21, D1094)

Why: without `restartWait` and `forget`, `FallbackBudgetTest.aHeldPathRestartsTheCooldown` and `forgottenMemberLosesItsCooldown` cannot keep their names, as Task 20 asks. `SearchAdmission` is made in Task 14; no task of group 4 owns the file.

### Task 31

@@ 1289
OLD: and each F2.1 GameTest that puts a young of 0.25 to 0.5 into a herd (list them in the report first;
NEW: `E/LabHatchling.java` (193: beside `GroupManager.leave`, the check that finds no adult ends the bond to an adult), and each F2.1 GameTest that puts a young of 0.25 to 0.5 into a herd. There are three, all with a growth of 0.4: `BabyGameTests.aCalfInTheHerdOfItsParentDoesNotFollowByItself` (156 to 174) and the three herd animals of `LabHatchlingGameTests.aLabHatchlingBesideAHerdOfYoungJoinsNoGroupAndDoesNotFollowIt` (158 to 162) take 0.6 and keep their checks; `LabHatchlingGameTests.theFirstPassOfALabHatchlingKeepsItsHerd` (363 to 381) becomes `theFirstPassOfALabHatchlingKeepsItsAdult` with the same steps on `HerdYoung.herdOf`. (Search again and list any other in the report first;

@@ 1293
OLD: The roster keeps the young of its herd, set when `CalfFollow` takes or loses its adult, so `forEachYoung` reads no entity list.
NEW: The bond goes from the young to its adult, set when `CalfFollow` takes or loses its adult (`lastParent`, 48 and 107 to 114; not the library's `followingEntity`, which each `stop` clears), and `herdOf` reads the herd of that adult at the call, so a join, a merge or a change of herd of the adult takes its young along. `forEachYoung` goes through the young of the members and reads no entity list. It leaves out and drops a young that is dead, gone or more than half grown. `forEachYoungOf` gives the young of one adult, also of one with no herd. Keep ids, not entities, in any static or herd field.

@@ 1295
OLD: - A young that grows past 0.5 joins a herd by the normal rule, first the herd of its adult.
NEW: - A young that grows past 0.5 joins a herd by the normal rule, first the herd of its adult. An animal between half and three quarters grown with no herd still follows its parent, as today.

### Task 17

@@ 924
OLD: and `Connection` (113, 177 to 196); find each with the graph.
NEW: and `Connection` (113, 177 to 196); find each with the graph. `WireSpoolRepair` (90) and the block's own cuts and repairs go through `Connection.setBroken`, so it needs no line of its own. Also `G/WaterPathGameTests.java` (one test, see "Own replans").

@@ 927
OLD: A change of power reports each wire position along the run that the pole feeds, because the power of a wire comes from its whole run.
NEW: A change of power reports each wire position along the run that the pole feeds, because the power of a wire comes from its whole run. Go through every row of the column, as `distributePowerToConnectedPoles` does (222 to 231): each column block holds the wires of its own row, and `invalidateConnectedPowerCaches` (294 to 307) walks the row of the base block only. A load of a block entity is no change: `loadData` calls `onConnectionChanged` (`BlockEntityElectricFence.java:82`) and must report nothing.

@@ 928
OLD: Vanilla's own recompute never runs for a dinosaur.
NEW: Vanilla's own recompute never runs for a dinosaur. The 40 ticks hold only after a replacement that failed. While the animal is in the air (a jump or a climb-out, `isInAir`, 215 to 219) a dirty path stays dirty, and the ask waits until it lands. A replacement of a walk to food or water has the second try near water, as a first search has. **Own replans.** `recomputePath` has callers in the mod that are no block change. A jump that is given up (`giveUpJump`, 459 to 466; `walkToTakeOff`, 419) keeps its F2.1 rule: the old path is taken away first, the new one is asked in the same tick with no jump from that place, past the 40 ticks, and while it is refused the animal waits with no path and asks again in each tick; else it would try the refused jump again on the old path (`JumpGameTests.anAnimalWaitsAHundredTicksAfterAJumpThatFailed` stays). A straight run that is no longer free (`runStraight`, 573 to 577) marks the path. `WaterPathGameTests.aHerdWalkToTheGoalOfANeedWalkThatEndedDoesNotRetry` calls `recomputePath()` itself and counts the second search in the same tick (591, 592), on an animal whose navigation does not tick: it calls `requestReplacement()` in place of it and keeps its counts.

### Task 18

@@ 950
OLD: Its arrays and maps are kept between ticks.
NEW: Its arrays and maps are kept between ticks. The speed of a body is its move since the last snapshot, per tick, as `HerdBodies.add` has it today (73 to 110), never `x - xo`. The bodies come from the members that `GroupManager` holds (hook for Task 20). The map from level to snapshot has weak keys, and no value holds a level or an entity (the rule at `GroupManager.java:31` to 35).

@@ 952
OLD: List each expected number of a unit test or GameTest that changes with it,
NEW: `CalfDistanceTest`: the rows become 3, 3, 3, 3 for the Gallimimus and 3, 3, 4, 4 for the Triceratops (its drawn body of 2.24 counted before), the other four species keep theirs, and the two rows `..._MODE_OFF` go, because both size modes give one box since Task 8. List each other expected number of a unit test or GameTest that changes with it,

@@ 954
OLD: Masks, the guard and the unstack use it.
NEW: Masks, the guard and the unstack use it. The plain distance of two bodies side by side (`hardMinimum`, half of both widths plus the gap) stays for the three readers that measure beside a line and have no second body: the side step out of a line (`HerdMoveControl.java:1521`, `FollowFormation.java:406`) and the room to pass a standing body (`FollowFormation.java:565`, `HerdSpacing.roomToPass`). `hardMinimumOf`, which GameTests read (`HerdGameTests.java:1113`, 1191), becomes `public static double spareGapOf(Dinosaur a, Dinosaur b)`: the trunk gap of two animals where they stand now, less the gap that the two must keep; below 0 = under the hard minimum. A GameTest runs after the tick, when the snapshot is one move old, so it reads the animals.

@@ 960
OLD: - **Unit tests that change:** all 22 tests of `HerdBodiesTest` are replaced; the tests of `HerdSpacingTest` whose name holds `hardMinimum` or `wouldCrowd` are replaced by `TrunkGapTest`; the make-way tests stay.
NEW: - **Unit tests that change:** 21 of the 22 tests of `HerdBodiesTest` are replaced; `onlyTheLeaderGetsARestingMemberUpAndNeverDuringTheSitDown` stays (its rule and `answersMakeWay` do not change). `TrunkGapTest` replaces five tests of `HerdSpacingTest`: `headingStraightAtAStandingBodyCrowds`, `passingWideDoesNotCrowd`, `steppingAwayWhenAlreadyTooCloseIsAllowed`, `standingStillNeverCrowds` and `stepCrowdsOnlyWhenGettingCloser` (`wouldCrowd` and `stepCrowds` on points), each with a capsule test of the same rule. The other 19 stay, the make-way tests among them, and also those of `hardMinimum`, because the side by side distance stays. In `ContextSteeringTest` the five tests that call `yielding` (156 to 214) ask `yieldHeading` for a heading or `STOP` in place of it and keep their names, `headingsFollowMinecraftYaw` loses its line with `yawOf`, and `nearestHeadingRoundsYaw` goes with its method.

@@ 959
OLD: Water that the animal can wade is ground for steering, by the test of the path search.
NEW: Water that the animal can wade is ground for steering, by the test of the path search (`WaterProbe.probe` with `WaterMotion.classify`, as `WaterNodes.wouldSwimAt` has it, 182 to 192). This holds for the masks, the guard and the side room. The stand cache serves all herd places (`BodyFit.groundBelow`, 593 to 609), so give it the answer per question: a graze spot, a rest spot and a graze move of the leader stay on dry ground, as today, because an animal in water does not lie down (`HerdNeeds.sleepsNow`, 76 to 82).

@@ 963
OLD: Task 20 (`GroupManager.java`: the herd's part is filled from `LevelBodies`)
NEW: Task 20 (`GroupManager.java`: the herd's part is filled from `LevelBodies`, and the manager gives the loaded members of all its groups for the snapshot)

### Task 19

@@ 985
OLD: Each tick the order is compared with the loaded roster by its version.
NEW: Each tick the order is compared with the loaded roster by its version. A load or an unload changes no member set, so the version counts it too (Task 20).

@@ 987
OLD: asks the path itself with `PathAsk.ask`, once per tick, with no walk target.
NEW: asks the path itself with `PathAsk.ask`, once per tick, with no walk target. It names the goal again right before each ask: the move control forgets the goal in each tick with no path and no walk target (`onFallbackPath`, 1313 to 1325), and `FallbackBudget.gatesOf` would then take the ask for another kind of search.

@@ 990
OLD: The tests of `DinoGroupTest` about the travel order, the layout or the steering cap move to `BandTest`.
NEW: Three tests of `DinoGroupTest` move to `BandTest` with their names: `layoutGivesEachFollowerItsOwnTarget`, `slotDistanceComesFromTheLatestLayout` and `tenEvaluationsPerTickAtMost` (10 per band). `joinDuringTravelMarksTheOrderDirty` becomes `BandTest.aMemberThatJoinsDuringTravelIsAtTheEndOfTheOrderInThatTick`. `leaveDropsSpotAndOrderPlace` and `rankIsLeaderThenTravelOrder` stay.

@@ 991
OLD: it has an arena of its own, so copies do not mix their herds.
NEW: it has an arena of its own, so copies do not mix their herds. **Hooks.** For Task 21 (`HerdLeading.java`): `travel` (154) gives `LeaderTrail.record` the mark of the point (JUMP with its rise, SWIM), and the measure of the first point (159) asks the trail for the index before, not `LeaderTrail.CAPACITY`, which is no fixed size any more. For Task 18: `SpeciesSpeedGameTests.SLOT_DISTANCE` (see Step 1), and `ContextSteering` reads `TravelOrder.TIGHT_MARGIN` (52, 59), which stays.

@@ 994
OLD: The F2.1 test `aHerdOfThreeTriceratopsKeepsItsFormationOnAJourneyOf40Blocks` stays green.
NEW: The F2.1 test `aHerdOfThreeTriceratopsKeepsItsFormationOnAJourneyOf40Blocks` stays with one new number: its slot distance is 6.29 (pitch 5.88, lane gap 4.45), not 4.98, which was measured with one spacing of 4.45 for both; with the old number it must fail. Its constant lies in `SpeciesSpeedGameTests.java`, which Task 18 owns in this group.

@@ 1036
OLD: `S/HerdLeading.java` (also the hooks of Tasks 18 and 20)
NEW: `S/HerdLeading.java` (also the hooks of Tasks 18, 19 and 20)

### Task 20

@@ 1015
OLD: A join and a merge of a new member read the species record × the Social factor at that moment.
NEW: A join and a merge of a new member read the species record × the Social factor at that moment. The factor is the one of the founder, as today: the roster keeps it from the start of the herd, because the founder can be dead or away; the maximum comes from the species record of the animal that asks. A herd made with a fixed number (`new DinoGroup(int)` and `GroupManager.create` in `DinoGroupTest`, `GroupManagerTest`) keeps that number, so those tests do not change.

@@ 1016
OLD: One roster per herd and tick, no new one per `leaderOf` call.
NEW: One roster per herd and tick, no new one per `leaderOf` call. A roster that lives longer than one call may not hold its level: `GroupManager` and `DinoGroup` lie in a map with the level as a weak key (31 to 35), and a level in a value would never be freed (hold it weakly). `HerdRoster.version()` rises with each join, each leave and each change of the loaded members.

@@ 1018
OLD: the other five keep their names.
NEW: the other five keep their names; `aHeldPathRestartsTheCooldown` and `forgottenMemberLosesItsCooldown` ask `SearchAdmission.restartWait` and `forget` (Task 14). `holdPath` (1354) and `DinoGroup.remove` (205) still call them.

@@ 1023
OLD: wait for their animals and name no tick of a search: they stay; if one fails, report it.
NEW: wait for their animals and name no tick of a search: they stay; if one fails, report it. The same holds for `ClimbOutGameTests.aHerdMemberBrachiosaurusGoesUpATwoBlockBank` (667), which asks one path from test code for a member of a herd of two.

## 3. Rule differences

**R1. Which adult a young follows (Task 31, line 1292). A player notices it: yes.**
The plan: "its parent, else an adult within 16 blocks, as a baby does today". The code: a baby follows only an adult of its own family (`CalfFollow.java:119`, 152; `Dinosaur.isFamily`, 3229), in a box of 8 blocks and more and at most 4 blocks up or down. A family comes only from mating (`SetMateFromNearbyDinosaurs.java:64`), so an animal from a lab egg follows nobody today. So "else an adult" is new, for babies too: a lab hatchling beside any adult of its species walks along with it, also away from its hatch place. If only the family rule were built, a lab young between 25 and 50 % would stand alone, because it also leaves the herd.
Proposal: build the plan's rule (it is in "The herd model", point 1) for every young up to half grown: a loaded parent first, else the nearest adult of its species that it sees within 16 blocks and 4 blocks of height; it changes back to its parent when that is in reach. Take out "as a baby does today". Tell the lead that hatchlings change too. `LabHatchlingGameTests` and `BabyGameTests` do not contradict it.

**R2. A young that falls 16 blocks behind is no young of the herd any more (Tasks 31 and 21). A player notices it: yes.**
The plan: the bond ends when `CalfFollow` loses its adult. The code: it loses it at more than 16 blocks (`GIVE_UP_BLOCKS`, 39, 116 to 125). On an urgent trip the adults walk away faster than a small young. Then the herd has no young left to hold, and the answers A9 (an adult comes back) and A10 (the herd waits for all young) do nothing in the very case for which they are made.
Proposal: the walk still ends at 16 blocks (F2.1 tests that), but the bond stays until the adult or the young is dead or gone, the young takes another adult or its parent, it is past half grown, or the lab hatchling's check finds no adult. The wait at a river has its limit of 1,200 ticks in any case.

**R3. The tight row distance is not larger than the least distance (Tasks 18 and 19; "The herd model", points 4 and 6). A player notices it: yes.**
The plan: tight pitch = the larger of personal space + 1 and trunk length + 0.5; least gap in line 0.5 in tight ground and 1.0 in open ground; an urgent trip has the tight pitch in open ground too. The numbers in blocks (pitch, least in tight ground, least in open ground): Triceratops 3.85, 3.85, 4.35; Brachiosaurus 6.05, 6.05, 6.55; Tyrannosaurus 3.56, 3.53, 4.03; Dilophosaurus 2.94, 2.64, 3.14. So on an urgent trip these four can never stand at their slots, and in a gap the slots of the first three lie on the limit where the masks stop an animal. Today the tight slot lies 1.5 blocks past the least distance of tight ground and 1.0 past the open one (`TravelOrder.java:28`, 29: "so neighbours are not on the mask limit").
Proposal: tight pitch = the larger of personal space + 1 and trunk length + 1.1: Triceratops 4.45, Brachiosaurus 6.65, Tyrannosaurus 4.13, Dilophosaurus 3.24; Gallimimus 2.8 and Velociraptor 2.67 stay, so the lengths of the scale scenes stay. The test name `theTightPitchOfABrachiosaurusIsItsTrunkLengthPlusAHalf` changes with it.

**R4. A follower that settles one block behind the tail cannot hold its slot (Task 18, line 955, against Task 19). A player notices it: yes.**
The plan: speed matching and the free-distance factor measure to the tail tip ahead and settle 1 block behind it. The slots lie nearer: in open ground the chest is at the tail tip (pitch 4.18 for the Gallimimus, settle distance 5.18), in tight ground 1.38 ahead of it (pitch 2.8). So each row falls back by 1 block in the open and by 2.4 blocks in a corridor: a file of 20 Gallimimus gets 98 blocks long and not 53, and the scale scenes fail. Today the settle distance is the tight slot itself (`ContextSteering.java:45` to 59), and `ContextSteeringTest.tightTravelSlotLiesOutsideTheSlowDownZone` (134) holds that rule.
Proposal: in open ground with the open pitch the follower settles with its chest at the tail tip (0 blocks behind). With the tight pitch (gap, corridor, forest, urgent trip) it settles at the tight pitch and measures from the trunk. The test stays, once for each pitch.

**R5. The smaller Gallimimus width also makes its herd area smaller (Task 18, line 952). A player could notice it: a little.**
The area comes from the same width (`HerdArea.radius`, 41): radius 12.7 in place of 14.4 for 5 animals, 24.5 in place of 27.4 for 20. The backlog names 14.4 and 27.4 as decided. The plan names the other new distances and not this one. Also a Triceratops calf stands 1 block nearer to its mother, because the drawn width goes out of the rule.
Proposal: accept both as results of the 0.80 box and of `ClearanceBox` going, name them in the plan and tell the lead. `HerdGameTests.java:112` to 113 already gives about 10.0 for the 0.8 box at scale 1.

**R6. The size of a herd after a restart (Task 20 with Task 26). A server owner could notice it: a little.**
The maximum is the species number × the Social factor of the founder (`JoinGroup.java:132` to 140). Task 26 saves the id of the herd and not the founder or the factor. Today the herds form anew after a restart, so each has a founder.
Proposal: after a restart the factor of the leader counts. Or Task 26 saves the factor beside the id; the plan names all saved keys, so that is one key more.

**Seen, no difference to the plan:** an animal between 25 and 50 % keeps its distance as a herd member today. After Task 31 it is in no snapshot (`LevelBodies` holds only animals with a herd), so adults and young part only by vanilla's push, as with babies today. I propose a playtest line, no code.

Behaviour that the text of section 2 keeps as F2.1 has it (no question for the lead): the jump that is given up (Task 17), dry graze and rest spots (Task 18), the 60 ticks after a held path (Task 20).

## 4. Checked and right

- Task 31: about 35 references (estimate). `CalfFollow`, `JoinGroup`, the growth limits (`GrowthCurve.YOUNG_MAX` 0.5, `ADULT_ABOVE` 0.75), "`HerdGameTests` has none", the start and stop of the library's follow behaviour, three new class names free, no file shared with another task of group 3.
- Task 17: about 60 references (estimate). All seven fence classes are unchanged since `46ebfd02` and each line fits; `sendBlockUpdated` compares the two collision shapes and then asks each mob; `recomputePath` takes the old path away and searches at once; the path in use comes back for the same target; four new class names free.
- Task 18: about 70 references (estimate). The six comparison passes, all callers of `HerdBodies`, the eight tests of `ClearanceBoxTest` by name, 22 tests in `HerdBodiesTest`, `CalfFollow` 170 to 174, `CalfDistanceTest` 109 to 114, `HerdDebugVisuals` 139, the numbers 1.8, 1.3, 3.8, 2.6, 2.63 and 6.55; `yielding`, `nearestHeading`, `yawOf` and `HerdBodies.wouldCrowd` have no reader outside tests.
- Task 19: about 60 references (estimate). `FollowFormation` 46, 143 to 161 and 668 to 680, the trail of 128, the order and layout rules, `ringBufferKeepsTheNewest128`, the corridor of 3, `stackedMembersSeparate` still optional, the pitches 4.18 and 2.8; seven new class names free.
- Task 20: about 45 references (estimate). The six tests of `FallbackBudgetTest`, `JoinGroup` 132 to 140, `HerdLeading` 396 to 403, the tests at 242 and 279 of `SpeciesSpeedGameTests`, the two places a tick and the 60 ticks; `HerdBudgetGameTests` free.
- Owner table: no file of my four tasks of group 4 is edited by two of them, with the two hooks added above (`SpeciesSpeedGameTests` in Task 18, `HerdLeading` in Task 21) and `WaterPathGameTests` in Task 17, which nobody else has in group 4.
