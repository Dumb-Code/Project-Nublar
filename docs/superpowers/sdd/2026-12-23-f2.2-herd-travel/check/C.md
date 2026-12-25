# Check C: Tasks 9, 10, 11 and 12 against HEAD (57332ee5)

How it was checked: the files at HEAD, `git diff 46ebfd02 HEAD`, and the bytecode of Minecraft 26.2 (`~/.gradle/caches/fabric-loom/minecraftMaven/.../minecraft-merged-deobf-26.2.jar`, read with `javap`). Two limits:
- `graphify query` could not run: `graphify-out/graph.json` does not exist in the worktree or in the main checkout. I searched with grep.
- The vanilla sources jar was not there yet. I confirmed the vanilla members and what they do, but not the vanilla LINE numbers that the plan gives (`MoveControl` 100, `LivingEntity` 3313, `BlockBehaviour` 313, 665, 669).

## 1. Corrections

Lines of my own tasks.

@@ 696
OLD: (`typeOf`, 266)
NEW: (`typeOf`, 287)

@@ 696
OLD: `Dinosaur.setJumping` (1266)
NEW: `Dinosaur.setJumping` (1354)

@@ 700
OLD: `P/FenceAwareNodeEvaluator.java` (673, 737, 779)
NEW: `P/FenceAwareNodeEvaluator.java` (645, 659 to 661, 695, 742, 759, 801)

@@ 700
OLD: `P/JumpEdge.java` (422, 576)
NEW: `P/JumpEdge.java` (282, 316, 433, 584, 587)

@@ 700
OLD: `S/ReverseMove.java` (354)
NEW: `S/ReverseMove.java` (359, 378)

@@ 700
OLD: `S/LedgeSearch.java` (263)
NEW: `S/LedgeSearch.java` (279, 280)

@@ 700
OLD: `E/WaterProbe.java` (112)
NEW: `E/WaterProbe.java` (117, 135)

@@ 731
OLD: `BodyFit.boxClear` (500 to 505) and the instance methods
NEW: `BodyFit.boxClear` (518 to 524) and the instance methods

@@ 737
OLD: (was `ClearanceBox`, 1457 before the split)
NEW: (was `ClearanceBox`, 1458 before the split)

@@ 749
OLD: `Dinosaur.setYRot` (2147) with `TurnEasing.yawStep` and `maxTurnDegrees()` (2172)
NEW: `Dinosaur.setYRot` (2242) with `TurnEasing.yawStep` and `maxTurnDegrees()` (2267)

Shared lines that my tasks rest on. Another checker can report the same ones.

@@ 77
OLD: `HerdMoveControl` (766, 1100, 1457)
NEW: `HerdMoveControl` (767, 1101, 1458)

@@ 77
OLD: `BodyFit.boxClear` (500 to 505) asks vanilla's
NEW: `BodyFit.boxClear` (518 to 524) asks vanilla's

@@ 77
OLD: (`P/FenceAwareNodeEvaluator.java:111`, 113)
NEW: (`P/FenceAwareNodeEvaluator.java:114`, 116)

@@ 79
OLD: (`P/FenceAwareNavigation.java:340` to 368)
NEW: (`P/FenceAwareNavigation.java:351` to 379)

@@ 79
OLD: `runStraight` (553)
NEW: `runStraight` (564)

@@ 79
OLD: `turnSpeed` (588)
NEW: `turnSpeed` (599)

@@ 81
OLD: `Dinosaur.setYRot` (2147) eases each turn
NEW: `Dinosaur.setYRot` (2242) eases each turn

@@ 81
OLD: `maxTurnDegrees()` (2172; 10° for an adult
NEW: `maxTurnDegrees()` (2267; 10° for an adult

@@ 81
OLD: `TURNING_RIGHT_STATE` (340, 341) have no writer
NEW: `TURNING_RIGHT_STATE` (349, 350) have no writer

## 2. Text the task needs

Task 9: two files are missing from the list. `TagInit` holds each tag key of the mod. `SwimTravel.updateMode` calls `WaterProbe.probe`, which gets a filter.

@@ 700
OLD: `E/ThinCover.java`, the two mixin JSON files, the block tag provider
NEW: `E/ThinCover.java`, `E/SwimTravel.java` (94: it calls `WaterProbe.probe`), `J/registry/TagInit.java` (the two tag keys), the two mixin JSON files, the block tag provider

Task 9: readers that the last F2.1 fixes added, and cached shapes that no filter reaches.

@@ 705
OLD: `LedgeSearch`, `SwimEffort`, `WaterProbe`. A leaf that the animal passes
NEW: `LedgeSearch`, `SwimEffort`, `WaterProbe` (its floor and its roof: if only one of them has the filter, a leaf under water is ground for the probe, `WaterNodes.isFenceTop` finds no shape there, and the swim node closes). F2.1's last fixes added more readers: `touchesHazardInWater`, and in the evaluator `hasRoomToRise` (645, it calls `noCollision`) and `isStepOntoFence` (659 to 661). `isCollisionShapeFullBlock` is a cached shape with no filter: ask the filter first in the evaluator (661) and in `JumpEdge` (282, 316, 584), else a leaf closes a jump that the animal can make. A leaf that the animal passes

Task 9: other owners call the static methods whose parameters change, so the build would break inside the group.

@@ 705
OLD: One `CollisionContext` serves one batch of probes.
NEW: One `CollisionContext` serves one batch of probes. Keep the form with no filter of each static method (it uses `BlockFilter.VANILLA`): `BodyFit.java` (Task 10), `PathFollow.java` (Task 11), `StepRuleTest`, `ReverseGameTests` and `HuntWayGameTests` call it, and none of them is in the files of this task. The same for `WaterProbe.probe`, which `WaterProbeTest` and `WaterGameTests` call.

Task 9: without this hook the leaves beside a cliff count as ground, and a running animal goes over the edge onto them and falls through.

@@ 711
OLD: **Hooks for Task 11 (`Dinosaur.java`):** `blockFilter()`
NEW: **Hooks for Task 11:** in `PathFollow.java`, `isStraightWayFree` and `rollsIntoDanger` give the animal's filter to `fullSupport` and `touchesHazard`. In `Dinosaur.java`: `blockFilter()`

@@ 765
OLD: For Task 10: remove `box()`; `TightGround` measures with the animal's own box.
NEW: In `PathFollow`, `isStraightWayFree` and `rollsIntoDanger` read with the animal's filter (Task 9). For Task 10: remove `box()`; `TightGround` measures with the animal's own box; the fence test of the guard and the tight-ground measure run for a lone animal too.

Task 10: a lone animal has no herd cache; the cache key holds the size in quarters only (`ClearanceBox.probeKey`, 12 bits), so two real sizes would share an answer; the feet height is rounded to the nearest quarter, so on a carpet the box lies 0.06 inside the carpet, and the second try one step up asks for a whole block more of room.

@@ 730
OLD: use the animal's own movement box at its real size, not rounded up.
NEW: use the animal's own movement box at its real size, not rounded up. A lone animal has no `DinoGroup.fit()`: its move control holds a `BodyFit` of its own. The cache key tells two exact sizes apart (today it holds quarters of a block). The height of the feet is rounded up to a quarter, not to the nearest one, so a carpet or a layer of snow under the feet does not refuse a place under a low roof.

Task 10: as written, this rule breaks a F2.1 guarantee. Today only a herd member has the probe. An adult Velociraptor (0.67 wide) in the middle of a door's block overlaps the open panel by 0.02 blocks, so the probe would give "blocked" and a lone raptor would find no way through an open door. `DoorAim` (F2.1) walks it beside the panel. A player would notice it.

@@ 730
OLD: - Every dinosaur has the path probe, with a herd or alone.
NEW: - Every dinosaur has the path probe, with a herd or alone. The panel of an open door does not refuse a node when the free part of the opening is as wide as the body: `DoorAim` walks the body beside the panel, and `LandPathGameTests.aVelociraptorDoesNotCatchOnTheDoorPanel` stays green. The probe lies in `S`, so it reads the door itself and does not name `DoorAim`.

Task 10: `noCollision` also finds boats and the world border.

@@ 731
OLD: stays a rule of its own, for water only.
NEW: stays a rule of its own, for water only. The new test keeps the two other parts of `noCollision`, as `hitsOnlyCovers` has them (`noEntityCollision`, `noBorderCollision`): a boat and the world border stop a herd member today.

Task 10: today's `isFenceAhead` (`HerdMoveControl.java:1293` to 1304) asks each CELL from one row under the feet up, and only a body with a step above 1 block uses it. For every animal, that would hold a raptor that walks along the top of a wall, and an animal that walks close beside an oak fence.

@@ 732
OLD: - The guard's fence test runs for every animal.
NEW: - The guard's fence test runs for every animal. It counts a block whose shape meets the box ahead and whose top lies above the feet, as the evaluator's `isStepOntoFence` does, and not each cell from one row under the feet as `isFenceAhead` does today: an animal that walks beside a fence or along the top of a wall goes on (`JumpGameTests.aVelociraptorJumpsOntoAWallAndWalksAlongItToItsGoal` stays green).

@@ 737
OLD: the second argument of the threshold stays `HerdSpacing.spacingBoxWidth`.
NEW: the second argument of the threshold stays `HerdSpacing.spacingBoxWidth`. `HerdMoveControl.tick` runs the guard and the tight-ground measure only for a herd member (872, 895 before the split): it now calls the fence test of the guard and the measure for a lone animal too.

Task 11: files. `GroundSpeed` is package-private, and `Dinosaur` must compute two ground speeds with it. The class Javadoc of `FenceAwareNavigation` (60) links to `TurnBrake`, which Task 12 deletes.

@@ 753
OLD: `S/HerdMoveControl.java`, `S/TightGround.java`, `P/PathFollow.java`, `E/animation/DinoAnimator.java`
NEW: `S/HerdMoveControl.java`, `S/TightGround.java`, `S/GroundSpeed.java` (the class and `groundSpeed` get public: `Dinosaur` calls it), `P/PathFollow.java`, `P/FenceAwareNavigation.java` (only a Javadoc link to `TurnBrake` that Task 6 left there), `E/animation/DinoAnimator.java`

Task 11: the order leaves out a step of F2.1.

@@ 756
OLD: 2. the home edge of a lab hatchling; 3. the intent:
NEW: 2. the home edge of a lab hatchling, then `climbOnPath` and the kick that it starts (a swimmer onto a ledge or a shelf); 3. the intent:

Task 11: the stand test takes every fluid for a hazard (`BodyFit.isHazard`), so ground in water always reads tight. As written, a swimmer would stop at each bend of more than 15°. "The body", point "Water", says that swimming stays as F2.1 has it.

@@ 759
OLD: A follower in open ground has the soft rule only, so it keeps its slot.
NEW: A follower in open ground has the soft rule only, so it keeps its slot. A swimmer has the soft rule only: the stand test finds no ground in water, so a swimmer always reads tight. The same for an animal that wades, until Task 18 makes such water ground for the stand test.

Task 11: today an animal that must stop at an edge stops in one tick, and `rollsIntoDanger` looks ahead only as far as the body coasts after that. With `SpeedStep` a running Tyrannosaurus needs 13 ticks and about 2 blocks, so with today's look-ahead it runs over the edge.

@@ 760
OLD: and `TurnGate` reads it there: a class of `S` may not name a class of `P`.
NEW: and `TurnGate` reads it there: a class of `S` may not name a class of `P`. With `SpeedStep` a body needs its braking ticks to stop, so `rollsIntoDanger` looks ahead by `BendBrake.rollBlocks` at the real speed (Task 12), not by the roll after one tick. `LandPathGameTests.aHunterStaysOnTheEdgeWhileItsPreyRunsAlongIt` stays green.

Task 11: a standing animal also turns its drawn body with no change of its yaw. Vanilla's `BodyRotationControl.clientTick` turns the body after the head when the mob does not move, and `DinoBodyRotationControl` eases that. With the rule as written the legs stay still there.

@@ 761
OLD: No yaw change above 1° per tick happens with no intent while the animal stands.
NEW: No yaw change above 1° per tick happens with no intent while the animal stands. The body yaw counts too: the body of a standing animal turns after its head (`DinoBodyRotationControl`) with no change of the yaw.

@@ 763
OLD: `maxTurnDegrees()` stays the only place for the top rate.
NEW: The walk is `GroundSpeed.groundSpeed(1, attribute)` and the run is `GroundSpeed.groundSpeed(runModifier(), attribute)`, with the value of `MOVEMENT_SPEED` in use. `maxTurnDegrees()` stays the only place for the top rate.

Task 12: a stop beside a cliff, lava or the home of a hatchling. The home edge is tested only while a point is wanted (`HerdMoveControl.java:843`), and a lone animal has no guard.

@@ 788
OLD: So no animal stops in one tick at the end of a walk.
NEW: So no animal stops in one tick at the end of a walk. The roll-out ends at once where the next step would leave the ground or touch a hazard (`BlockReads.fullSupport`, `touchesHazard`), where it would leave the home of a lone lab hatchling (`LabHatchling.blocksMove`), and when the animal sits or lies down.

@@ 792
OLD: - A running `MoveOperation` is exempt, and one flag exempts
NEW: - A swimmer is exempt: `GroundSpeed` does not hold in water, and F2.1's swim step has its own ramp (`SwimEffort.nextFactor`). A running `MoveOperation` is exempt, and one flag exempts

Task 12: `TurnBrake.rollBlocks` has a caller that stays (`rollsIntoDanger`), and `aFasterBodyRollsFarther` is its test.

@@ 796
OLD: `BendBrakeTest` holds each rule under the same name.
NEW: `BendBrakeTest` holds each rule under the same name. `rollBlocks` moves to `BendBrake`, because `PathFollow.rollsIntoDanger` calls it. It now gives the braking distance, `speed × braking ticks ÷ 2`, plus the move of one tick, so the numbers of `aFasterBodyRollsFarther` change.

@@ 408
OLD: DoubleUnaryOperator radiusAtSpeed, double walkSpeed, double runSpeed);
NEW: DoubleUnaryOperator radiusAtSpeed, double walkSpeed, double runSpeed);   public static double rollBlocks(double groundSpeed, int brakingTicks);

Task 12: two tests that must stay bound the smoothing factor. 0.42 × factor must stay below the run threshold of 0.152, so the factor is at most 0.36. Such an average is 44 % behind on the third tick of a 6-tick start, so the factor alone cannot reach 15 %.

@@ 794
OLD: The gait pick and its hysteresis stay. No test of `MovementGaitTest` goes
NEW: The gait pick and its hysteresis stay. So keep `SMOOTHING` for the pick (`capIsAboveEveryRealStep` and `aTeleportCountsAsOneFastStep` allow at most 0.36) and give the leg rate a faster value of its own. The hold stays above the 5 blend ticks (`MovementGait.java:50` to 58). No test of `MovementGaitTest` goes

## 3. Rule differences

**R1. The turn clips have no steps (Task 11, lines 749, 753 and 761; also 278, 307, 1270 and 1570). A player would notice it.**
- Plan: the Tyrannosaurus and the Velociraptor play `turn_left` and `turn_right` while they turn on the spot, so no species turns with still legs.
- Files: each of these clips is ONE held pose: `"loop": "hold_on_last_frame"`, no `animation_length`, one vector per bone, no key over time (`tyrannosaurus_rex`, `tyrannosaurus_rex_male`, `velociraptor.animation.json`). `docs/plan/art-list.md` says the same at 297 ("hold one body pose with no leg steps", "Needs conversion") and at 516 ("one pose each"). In both Tyrannosaurus clips 9 of the 19 bones, with all the leg bones, are not in the model.
- Effect: as written, these two species lean and then turn with still legs. That is what D346 and the acceptance forbid. The code test (a turn clip plays) would pass, so only a person would see it.
- Proposal: all six species step with the walk clip at a slow pace. The two poses stay unused until the artist has made steps. Then lines 278, 307, 749, 753, 761, 1270 and 1570 change, and `DinoAnimator` needs no new `AnimationChoice`. This needs the lead's answer: backlog line 4454 says "its turn clip where it has one".

**R2. A large animal cannot back out of a dead end in one go (Task 11). A player would notice it, and a server owner too: the config key changes its meaning.**
- Plan: with more than 120° left and no room, the animal starts the F2.1 reverse; "else it walks slower through the turn". The test wants a Triceratops to back out of a dead end 3 wide.
- Code: one reverse takes at most 60 ticks at a third of the walk (`ReverseMove.java:50`, `movement.reverse.max_ticks`). For a Triceratops that is about 1.1 blocks. The next one may start only 100 ticks later (`Dinosaur.java:1412`, `movement.reverse.cooldown_ticks`).
- Effect: after 1.1 blocks the reverse is refused, the gate falls to "walks slower through the turn", and the animal turns round inside the lane that is too narrow.
- Proposal: a reverse of the trigger `TIGHT_TURN` goes on with no cooldown while the same turn has no room. The key then holds only between a tight-turn reverse that ended with room and the next one, and for the departure from food. If the lead wants the cooldown kept, the animal waits in the lane, and an 8-block dead end takes about a minute.

**R3. A leaf block between an animal and its food (Task 9). A player would notice it.**
- Plan: leaves never stop a dinosaur (A6). `FoodWay` is not among the readers.
- Code: `FoodWay` (new in F2.1's last fixes, `E/FoodWay.java:65` to 68) holds food back behind each full block by the cached shape, so also behind a leaf. An animal that is near enough to eat, with a leaf between its body and the food, does not start its meal, though a leaf no longer stops it.
- Proposal: `FoodWay` asks the animal's block filter first, so a leaf that the animal passes lets the food through, as a glass pane or a slab does today. Add `E/FoodWay.java` to the files of Task 9, and the test `aGallimimusEatsAtAFeederBehindALeaf`. For a species with the solid mode nothing changes.

Not a rule difference, but close to one: the open door (Task 10), swimmers at the turn gate and the longer look before an edge (Tasks 11, 12). The plan is silent there, and a player would notice each one if it were built as written. The texts of part 2 keep what F2.1 guarantees.

Contradictions between steps or with D1100 to D1114: none found except the three above.

## 4. Checked and right

The counts are of distinct names, lines and statements that I looked up, rounded.

- **Task 9:** about 55 references. Right: `LeavesBlock` has no `getCollisionShape` override, `getCollisionShape(BlockState, BlockGetter, BlockPos, CollisionContext)` is protected, `hasLineOfSight(Entity, Block, Fluid, double)`, a `ClipContext` constructor that takes a `CollisionContext`, `MOB_GRIEFING`, `canSimulateMovement` in `aiStep`, the jump test with no context, the mixin pair and both JSON files, `SwimEffort` 235 and 244. No new name exists yet.
- **Task 10:** about 50 references. Right: `FollowFormation` 563 and 640, `HerdLeading` 492, `LeaderJourney` 172, 197 and 217, `HerdDebugVisuals` 223, the 8 tests of `ClearanceBoxTest` that move and the 8 that stay, the gap of 2.8125, `memberNeverEntersLowGap` and its optional entry. `LOWGAP` and `tools/gametest-templates/make_templates.py` still name the old test's structure; it can stay.
- **Task 11:** about 45 references. Right: the two flags have no writer, `Trigger.TIGHT_TURN` has no caller outside tests, `tryStart` takes a null block, the start values 3.7°, 1.4° and 10° follow from the species files, both tests of `PathTurnGameTests` exist.
- **Task 12:** about 45 references. Right: `BodyMass` 72 and 82, `MovementGait` 37 to 70 and 180 to 219, `DinoAnimator` 214 to 217, the six names of `TurnBrakeTest`, the class ticks and the two thirds.
- **Owner table of group 2:** no file is edited by two tasks, with one exception that part 2 settles: the parameters of `BlockReads` (Task 9) change under the callers of Tasks 10 and 11.
