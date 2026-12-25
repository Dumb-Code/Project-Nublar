# Check G: Tasks 24, 25, 26, 27, 29, 30, "Coverage", "In-game checklist for the lead"

Checked against 57332ee5. The graph was not there (`graphify query`: no graph.json), so the search went through the files. Vanilla and library facts come from the bytecode of `~/.gradle/caches/fabric-loom/26.2/minecraft-merged.jar` and of the SmartBrainLib 2.0.3 jar (the sources jars were not built yet).

## 1. Corrections

@@ 326
OLD: | `GenomeGameTests`, `DinosaurRoundTripGameTests`, `DinosaurFieldsTest`, `DebugStick` | Yes | Yes | Both sides stay |
NEW: | `GenomeGameTests`, `RoundTripCases`, `DinosaurFieldsTest`, `DebugStick` | Yes | Yes | Both sides stay |

@@ 294
OLD: which is newer than the line of `AGENTS.md` about the hidden desktop; Task 30 does not wait for a change of `AGENTS.md`.
NEW: and `AGENTS.md` (line 9) says the same for a Linux machine with no screen.

@@ 1129
OLD: (17 to 36: it needs the look target and uses it up)
NEW: (17 to 37: it starts only while the memory `LOOK_TARGET` is present, looks there in each tick, and never clears the memory)

@@ 1137
OLD: the stop rule of the look behaviour at 2309: it stops while the animal rests inside its sleep window, drinks or is dead, and no longer for every rest.
NEW: the stop rule of the look behaviour (`Dinosaur.java:2404`): it stops while the animal rests inside its sleep window, drinks or is dead, and no longer for every rest.

@@ 1153
OLD: the save round-trip list (`G/DinosaurRoundTripGameTests.java`)
NEW: the save round-trip list (`G/RoundTripCases.java`: one `note(...)` case per new key; `G/DinosaurRoundTripGameTests.java` only runs over it and does not change)

@@ 1203
OLD: (both of vanilla values only); GameTests in `G/DebugToolGameTests.java`.
NEW: (both of vanilla values only). New GameTests go into the class `G/DebugToolGameTests.java`, which exists (its `KEYS` constant shows how a test names a command's keys with no class of the command package).

@@ 1420
OLD: "Code" = already in the code at `46ebfd02`; the named test proves it.
NEW: "Code" = already in the code at `57332ee5`; the named test proves it.

@@ 1449
OLD: Code (`JumpGameTests`, 24)
NEW: Code (`JumpGameTests`, 27)

Outside my tasks, only if no other letter reports them: line 94, the optional herd tests are at `ModGameTestProvider.java:493` to 501 (was 488 to 496); line 96, `JumpGameTests` has 27 tests (was 24).

## 2. Text the task needs

Task 24. The look behaviour cannot start from the queue: its memory requirement is `hasMemory(LOOK_TARGET)`. The walks to water, feeder and food write that memory with no end (`SetWalkTargetToWaterSource.java:90`, `WalkToNearestFeeder.java:99`, `SetWalkTargetToFoodItem.java:68`), so with the new stop rule a lying animal would look at its last water place.

@@ 1135
OLD: it takes its next look from `Dinosaur`, which holds the queue.
NEW: it takes its next look from `Dinosaur`, which holds the queue. Its memory requirement changes from `hasMemory` to `usesMemory(LOOK_TARGET)`, so it also starts with no look target; a queued look goes before the look target for its 40 ticks and never writes or clears that memory. While the animal is down, only a queued look runs, never an old look target (the walks to water and food leave theirs). `NewcomerLook` registers its listener at `GroupManager.onJoin` in its own static initialiser; the field in `Dinosaur` loads the class. Exact names for Tasks 24 and 25: `public final class NewcomerLook` (one per animal, made with no argument) with `public void queue(Dinosaur newcomer, long gameTime)` and `public @Nullable Dinosaur current(Dinosaur owner, long gameTime)`; `public NewcomerLook newcomerLook()` and `public @Nullable Dinosaur newcomerToLookAt()` on `Dinosaur`.

Task 25. The hook list misses the names of Task 24 and what Task 26 needs in `Dinosaur`.

@@ 1161
OLD: the look queue and the stop rule of the look behaviour of Task 24; the saved keys `herd` and `herd_apart_since` of Task 26.
NEW: the look queue and the stop rule of the look behaviour of Task 24 (`private final NewcomerLook newcomerLook`, `public NewcomerLook newcomerLook()`, `public @Nullable Dinosaur newcomerToLookAt()`, which gives `newcomerLook.current(this, gameTime)`); the saved keys `herd` and `herd_apart_since` of Task 26, with the last line of `onFirstServerTick` (1043): `GroupManager.returnToHerd(this)`, and the dimension change of Task 26: an override of `restoreFrom` that takes both keys out of the copy, and an override of `onRemoval` that calls `GroupManager.leave` for `CHANGED_DIMENSION`. In `DinosaurFieldsTest` a key that no field holds goes into the row `NublarSaveContainer.data`, and the reason of the row `Dinosaur.GROUP_LEADER` ("groups are not saved ...") is written again: the flag comes from the saved herd in the first second.

Task 25. A young has no herd, so the wander of an animal with no group (`Dinosaur.java:2470` to 2473) and `CalfFollow` both write a walk target while it walks to its companion.

@@ 1159
OLD: for at most 200 ticks, then rests.
NEW: for at most 200 ticks, then rests. During that walk neither `CalfFollow` nor the wander of an animal with no group (`SetRandomWalkTarget` in the idle list of `Dinosaur`) writes a walk target. Two young that are linked to each other do not wait for each other: the one that starts second walks to where the first one goes (BD-20 part C, `restDest`).

Task 26.

@@ 1177
OLD: `S/DinoGroup.java` (`id()`). Report the GameTest lines for Task 27, and the two saved keys with their rows of the save round-trip list for Task 25.
NEW: `S/DinoGroup.java` (`id()`), `S/JoinGroup.java` (one word: `canBeGrouped`, 125, is no longer private). Report the GameTest lines for Task 27, and for Task 25 the two saved keys with their rows of the save round-trip list and the hooks in `Dinosaur` (`GroupManager.returnToHerd`, `restoreFrom`, `onRemoval`). The class Javadoc of `GroupManager` (18 to 24: "Nothing is stored on the entity", "Groups are not saved") is written again.

@@ 1181
OLD: A merge keeps the id of the herd that takes the other.
NEW: A merge keeps the id of the herd that takes the other. `GroupManager.returnToHerd(Dinosaur)` puts the animal back at its first server tick. The record of the running server goes before the saved id: a member that was not loaded while its herd was merged or split is in the herd that the record gives, and its key is written again. Only an animal that may be in a herd (`JoinGroup.canBeGrouped`) is put back. The keys change only when the herd changes (join, merge, split, put back, leave), never by a look-up at the save: an animal that is loaded and saved again before its first tick has no herd in the record, and it must keep its key. `leave` takes both keys out. Neither a put-back nor a split calls the listeners of `onJoin`: a member that comes back is no newcomer, so no herd stares at itself after a restart.

@@ 1182
OLD: - **Apart rule** (point 9 of the model). Every 200 ticks per herd, phased by its id, over its loaded members,
NEW: - **Apart rule** (point 9 of the model). `GroupManager` runs it from `LevelWork.everyTick` (it registers in its static initialiser), because `HerdLeading.java` belongs to Task 23 in this group. Every 200 ticks per herd, phased by its id, over its loaded members,

@@ 1191
OLD: `theTwoHerdsAreOneAgainWhenTheyMeet`.
NEW: `theTwoHerdsAreOneAgainWhenTheyMeet`, `aMemberThatWasNotLoadedWhenItsHerdMergedIsInTheMergedHerdWhenItLoads`, `anAnimalSavedAgainBeforeItsFirstTickKeepsItsHerd`, `afterAReloadNoMemberLooksAtAMemberThatCameBack`, `anAnimalThatChangesDimensionHasLeftItsHerdAndItsPlaceIsFree`.

Shared names: "within 1 block of its slot" is read by Task 21 (`G`), Tasks 28 and 29 (`G`) and scenes 3 and 4 of Task 30, and there is no such read. `DinoGroup.slotDistanceOf` (876) is package-private and gives the distance of the slot from the trail head, not of the member from its slot; `trail()` is package-private too. Task 28 is in group 1, so Task 4 (owner of `DinoGroup` there) must add it.

@@ 484
OLD: a line for Task 21: public JourneyState.Phase journeyPhase();
NEW: a line for Task 21: public JourneyState.Phase journeyPhase();   Task 4 makes, Task 19 keeps for bands: public double blocksFromSlot(Dinosaur member);   // from the member's place to its slot now; NaN when it has none. Callers: S, G, the client scenes (slotDistanceOf is another number: how far the slot lies behind the leader)

Task 27. BD-37 as written needs two values that "Shared names" does not have.

@@ 425
OLD: @Nullable BlockPos lastCutCorner();   // Task 27: read-only;
NEW: @Nullable BlockPos lastCutCorner();  int ticksSinceCutCorner();   // Task 27: read-only; the corner is null and the age -1 with none in the last 200 ticks;

@@ 492
OLD: int floorCells(); int version();
NEW: int floorCells(); int cells() (all traversed cells, for the line "floor 1,151 of 1,420 cells"); int version();

@@ 1206
OLD: Every text is a translation key. The Debug Stick and the command
NEW: Every new or changed text is a translation key; the old literal lines of the stick stay. The mod's `followThePath` has its own arrival test and does not call vanilla's: a cut corner is an `advance()` that the arrival test (`isThere`) did not give, only `isPast` or the run straight at prey, and never a jump. `RoutePins` drops a pin in a per-level step (`LevelWork.everyTick`): when the animal's feet are within 1.5 blocks of it, or when the level no longer has the animal; it needs no hook in `Dinosaur`. `debug route` finds its animal as `debug preset` does (`PresetCommand`, the animal in sight), and the `debug` node already asks permission level 2. The Debug Stick and the command

Task 30. A herd merges only into a herd with a stronger leader (`JoinGroup.mergeIntoStronger`, 107 to 122) and only when all fit. If another animal of the scene outranks the founder, 36 animals never become one herd.

@@ 1266
OLD: 12 × 3 = 36. The scene checks the capacity before all else;
NEW: 12 × 3 = 36. The founder must also be the strongest animal of the scene, because a herd joins only a herd with a stronger leader: it gets the Aggression edit as well (50, as the first animal of `GallimimusHerdClientGameTest`, the pattern for a herd scene). Two animals appear first and form the herd, and both get the Social edit, because either of the two can be the one that founds it; the other 34 appear near them after that. The scene checks the capacity before all else;

Two older client tests play what this package changes: `GallimimusHerdClientGameTest` (a herd journey, begun with `LeaderJourney.beginRoam`) and `MotionClientGameTest` (jump, reverse, climb-out, turn, chase). No server test sees their pictures. I propose to run them in the same one run.

@@ 1264
OLD: (`GrowthClientGameTest` and the others of its report).
NEW: (`GrowthClientGameTest` and the others of its report), and the two older ones that play what this package changes: `GallimimusHerdClientGameTest` and `MotionClientGameTest`.

@@ 1264
OLD: Copy the screenshots to `build/playtest/f2.2/round-<n>/`.
NEW: Copy the screenshots from `fabric/build/run/clientGameTest/screenshots/` to `build/playtest/f2.2/round-<n>/` before the next run starts: a run deletes the pictures of the run before.

## 3. Rule differences

**R1. No head turn can be seen (Tasks 24 and 30, scene 5). A player notices. Question for the lead.**
- Plan: line 1127 "turns its head to it once, also a member that lies awake"; line 1274 a picture of "the head turned to the newcomer".
- Code: no dinosaur draws a head turn. `DinosaurRenderer.java:58` to 60: "no bone pass turns the head", and `DinosaurGeoModel` does not turn it. The head may differ from the body by 2° only (`Dinosaur.getMaxHeadYRot`, 2209 to 2211; `getHeadRotSpeed` 2; the clamp in `DinoBodyRotationControl.java:33`). So vanilla's body control turns the whole body after the head: a look of 40 ticks swings the whole animal, at most 2° per tick (worked out from the code, not measured), with still legs. For a lying animal this is new: today the look stops at each rest, and with the new stop rule it would slide round on the ground. The visible head look is a scope item of F2.11 ("Head look", backlog 5892). BD-18 says the same: "the look shows on screen only after the F2.3 head-look layer" and "the head turns, the body stays down".
- Proposal: build all of Task 24 now as server state (the queue, the match, the look point of the look control). `DinoBodyRotationControl.java` joins the files of Task 24: while the animal is down its body yaw does not move. A standing animal turns its body to the newcomer with the step-turn of Task 11, so its legs step. The GameTests read the point that the look control wants, not the picture. Scene 5 loses its head picture and checks the same state in code. New row in "Waits for a later package": "A member turns its head to a newcomer | the look itself, on the server; a standing one turns its body with stepping legs | the drawn head look: F2.11". The other way is a first simple head turn in this package; I advise against it, because F2.11 needs a bend limit per neck joint, else the necks open at the joints.

**R2. An animal that goes through a portal never leaves its herd today. A player or owner can notice it a little.**
- Plan: rests on "a member leaves when it changes dimension" (`GroupManager.java:19`).
- Code: `Dinosaur.remove` (3123 to 3128) asks for `CHANGED_DIMENSION`, but on 26.2 a dimension change calls `Entity.removeAfterChangingDimensions`, which calls `setRemoved` and then `onRemoval`, never `remove`. So the old herd keeps a place for an animal that is gone: a herd of 12 takes only 11. With Task 26 it gets worse: vanilla copies the save, with the key `herd`, into the new animal (`restoreFrom`) before the old one is removed, so the same herd id would live in two dimensions.
- Proposal: a bug fix in Task 26 that keeps the documented rule: the animal leaves its herd, and the copy has no herd key. The text and its GameTest are in part 2 (lines 1161, 1177 and 1191). No question to the lead needed.

**R3. Whose Social gene sets the herd limit after a restart. A server owner can notice it (a herd takes more or fewer newcomers).**
- Plan: the limit is the species value × the Social factor (Task 20, line 1017; Task 26, line 1181), and no text says whose factor.
- Code: the founder's, once, when the herd forms (`JoinGroup.capacity`, 131 to 135). A saved herd has no founder after a restart; the first animal that loads would take its place, and that depends on the load order.
- Proposal: with the live limit of Task 20 the factor is that of the herd's leader at that moment, before and after a restart. Scene 4 of Task 30 fits (its founder is the strongest). `GenomeGameTests` (the group with room for 4) gives all its animals the same gene, so it stays green. Old members always stay, as the plan says.

**R4. For information, no change proposed.** A8 says that a split band joins again when the two herds meet. By line 1181 a merge asks for the capacity, so it does not join a herd that is full by then (new members, or a lowered maximum). A player can notice it. F2.18 owns herds above the maximum.

## 4. Checked and right

- Task 24: all 25 names of the text (8 in the code, 4 from other tasks, 13 new). BD-18 part D is at 2858 to 2871; both keys are in the Config table with 16 and 8; no new name exists yet; the pair `E/ai/behavior/action` to `E` is stored.
- Task 25: all 30 names of the text (10 in the code, 8 from other tasks, 12 new). BD-20 parts A to D, the five keys and their values, the growth limits, the look-ups of `CalfFollow`; no new name exists yet; `CalfFollow`, `CalfDistance` and `Rest` have no second owner in group 5.
- Task 26: all 37 names of the text (10 in the code, 3 from other tasks, 24 new). `GroupManager` 143 to 166, `DinoGroup` 225 to 229 and 1032 to 1052 are exact at HEAD; no new name exists yet; `GroupManager`, `HerdRoster`, `DinoGroup` and `JoinGroup` have no second owner in group 5; the stamp is game time, and `GrowthClock` does not touch it.
- Task 27: all 40 names of the text (19 in the code, 11 from other tasks, 10 new). `DebugStick` 72 to 78, `MachineCommand` 159 to 160, BD-37 blocks M135b, M135c and M87b; the pairs `item` to `S` and `E` are stored; no new name exists yet.
- Task 29: all 19 names of the text (10 in the code, 6 from other tasks, 3 new). `HerdGameTests.herdTravelsAlongTrail` (786), `herdCrossesForest` (815), `stackedMembersSeparate` (747) and the helper `optionalHerdTest` (2564) exist; the eight entries have an owner each (7, 10, 18, 22, 29); `aVelociraptorWithAGroupMateStillHunts` does not exist; no `hasGroup` test is in the hunt.
- Task 30: all 22 names of the text (17 in the code or its libraries, 5 new). The script, the entry list, the two pattern tests, the API version 6.0.2, `SpeciesRecordSwap`, `GeneFactors` 58 to 59, `GenomeEffects` 330 to 331, `GenomeGameTests` 558 to 570 and the approved picture are as said; an edit of +200 % is not cut and has no trade-off; the rules match the run-package skill; no new scene name exists yet.
- Coverage: 39 names. Each class name is in the code or in a task; the counts of `GroundSupportTest` (15) and `JourneyPolicyTest` (49) are right; the task numbers match the task texts. If the lead takes R1, lines 1459 and 1526 need "the drawn head look: F2.11".
- In-game checklist: 20 lines, no test or class name that does not match. It has no line for the newcomer look, which is right as long as the head turn is not drawn.
- Group 5 files: no two of the Tasks 22 to 27 edit the same file.
