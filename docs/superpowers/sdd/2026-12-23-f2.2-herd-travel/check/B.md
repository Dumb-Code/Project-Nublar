# Check B: Tasks 6, 7 and 8, "Package pairs", "Shared names"

Code: HEAD 57332ee5. Vanilla: `common/build/moddev/artifacts/vanilla-26.2-1-sources.jar`. Fabric: the lifecycle events jar 4.1.4. `graphify-out/` holds no graph in this worktree (`graphify query` answers "graph file not found"), so all searches ran on the files. `OLD` of each block occurs exactly once in the plan, and no two blocks overlap (tested by script). Blocks of part 1 and 2 on the lines 76 to 95 may double a block of another report: apply one.

## 1. Corrections

@@ 76
OLD: `Dinosaur.getDefaultDimensions` (`E/Dinosaur.java:836`)
NEW: `Dinosaur.getDefaultDimensions` (`E/Dinosaur.java:865`)

@@ 76
OLD: (`E/DinosaurPart.java`, `Dinosaur.hurtFromPart`, 1933; the Tyrannosaurus head uses it)
NEW: (`E/DinosaurPart.java`, `E/PartEntity.java` `interact` 240 and `hurtServer` 251). Nothing makes a part today: `Dinosaur.resetParts` (696) has no caller, so the head part of `TyrannosaurusRexEntity` (76 to 82) never exists in play. `Dinosaur.hurtFromPart` (2028) has no caller either and loses the attacker

@@ 76
OLD: from `Dinosaur.adultBox()` (690), the box that this package lowers
NEW: from `Dinosaur.adultBox()` (715), the box that this package lowers

@@ 79
OLD: (`P/FenceAwareNavigation.java:340` to 368)
NEW: (`P/FenceAwareNavigation.java:351` to 379)

@@ 79
OLD: `runStraight` (553)
NEW: `runStraight` (564)

@@ 79
OLD: `turnSpeed` (588)
NEW: `turnSpeed` (599)

@@ 80
OLD: `FenceAwareNavigation.java:174` to 177)
NEW: `FenceAwareNavigation.java:183` to 186)

@@ 82
OLD: (`E/WaterNodes.java:355`, 529,
NEW: (`E/WaterNodes.java:385`, 606,

@@ 82
OLD: the footprint columns of a swim node (126) and of the ledge search (`S/LedgeSearch.java:222`)
NEW: the footprint columns of a swim node (134) and of the ledge search (`S/LedgeSearch.java:226`)

@@ 82
OLD: the headroom test of the climb-out (`S/ClimbOut.java:134`, 247)
NEW: the headroom test of the climb-out (`S/ClimbOut.java:146`; 258 tests the ground under the body)

@@ 82
OLD: the ledge limit (`ClimbOut.java:88`)
NEW: the ledge limit (`ClimbOut.java:91`)

@@ 93
OLD: Fabric `ServerTickEvents.END_LEVEL_TICK` (`FB/ProjectNublarFabric.java:182`)
NEW: Fabric `ServerTickEvents.END_LEVEL_TICK` (`FB/ProjectNublarFabric.java:193`)

@@ 94
OLD: (`NF/datagen/ModGameTestProvider.java:488` to 496)
NEW: (`NF/datagen/ModGameTestProvider.java:493` to 501, without 499)

@@ 94
OLD: (`LandPathGameTests.findPath`, 879 to 885, is the main helper)
NEW: (`LandPathGameTests.findPath`, 945 to 952, is the main helper)

@@ 94
OLD: (`JumpGameTests.java:794` to 824)
NEW: (`JumpGameTests.java:903` to 937)

@@ 94
OLD: (`NF/datagen/ModGameTestProvider.java:450` to 471)
NEW: (`NF/datagen/ModGameTestProvider.java:454` to 475)

@@ 94
OLD: (`FB/ProjectNublarFabric.java:178`,
NEW: (`FB/ProjectNublarFabric.java:189`,

@@ 94
OLD: (`ProjectNublarFabric.java:101`, `ProjectNublarNeoForge.java:79`)
NEW: (`ProjectNublarFabric.java:102`, `ProjectNublarNeoForge.java:82`)

@@ 95
OLD: (89 to 94, `PackageCycleCondition.java:38` to 57)
NEW: (88 to 95, `PackageCycleCondition.java:38` to 61)

@@ 95
OLD: and 46 packages of the mod lie on such a circle (259 pairs in the store)
NEW: and 45 packages of the mod lie on such a circle (235 pairs in the store)

@@ 641
OLD: `G/GenomeGameTests.java` (435 to 482)
NEW: `G/GenomeGameTests.java` (435 to 481)

@@ 664
OLD: `Dinosaur.adultBox()` (690) and `getDefaultDimensions` (836)
NEW: `Dinosaur.adultBox()` (715) and `getDefaultDimensions` (865)

@@ 668
OLD: `E/WaterNodes.java` (`Body.of`, 126 to 128)
NEW: `E/WaterNodes.java` (`Body.of`, 134 to 136, and `Body.heightOf`, 156)

@@ 668
OLD: `S/ClimbOut.java` (134, 247)
NEW: `S/ClimbOut.java` (146)

@@ 673
OLD: (`E/BodyRoom.java:26` to 31; called from `GrowthPass.java:334`, 357 to 358)
NEW: (`E/BodyRoom.java:34` to 40; called from `GrowthPass.java:364`, 374, 389 to 390 and `J/machine/command/DebugSpawnCommand.java:165` to 166)

@@ 674
OLD: from the committed height and the base height (375, 385 to 393). Neither changes. Where `BodyMass` reads the height of an adult box for `heightBlocks`, it reads `adultBodyBox()`.
NEW: from the committed height and the base height (407, 417 to 426). Neither changes. `BodyMass.heightBlocks` reads the committed height and no box either (28 to 30), so `E/BodyMass.java` needs no change.

@@ 675
OLD: `HerdSpacing` (75, 83, 155)
NEW: `HerdSpacing` (76, 85, 155)

@@ 675
OLD: (`HerdMoveControl.java:1459`; 3.45
NEW: (`HerdMoveControl.java:1460`; 3.45

@@ 681
OLD: sets the step from `getBbHeight()` (385 to 393)
NEW: sets the step from `getBbHeight()` (424 to 425)

@@ 668
OLD: `E/GrowthPass.java`, `E/BodyRoom.java`, `E/BodyMass.java`, `E/CarcassEntity.java` (196, 197)
NEW: `E/GrowthPass.java`, `E/BodyRoom.java`, `E/CarcassEntity.java` (196, 197)

## 2. Text the task needs

New package pair `A` -> `E` (not stored) if the default is built inside `SpeciesData`: the movement box lies in the species classes of `E`. Also `SpeciesData.body()` exists and is `Optional<Body>` (`SpeciesData.java:69`, 1145); the values in use are in `bodyProfile()` (71). Task 1 (group 1) and Task 8 rest on this line.
@@ 351
OLD: BodySpine body().spine();                       // a species with none: built from its movement box (one trunk square, no reach)
NEW: Optional<BodySpine> bodyProfile().spine();      // empty for a species with none: Dinosaur.bodySpine() then builds it from the movement box (BodySpine.ofBox(width, height): one trunk square, no reach), because a class of A may not name a class of E

As written, two allowed calls (`L` names `W`, `W` names `L`) would close a circle and fail `packagesCloseNoNewDependencyCycle`. No task needs `L` -> `W` today.
@@ 308
OLD: a class there names vanilla and library classes and classes of `L` and `W` only
NEW: a class of `L` names vanilla and library classes only, and a class of `W` names those and classes of `L` (never the other way: `L` -> `W` and `W` -> `L` together are a circle of two new pairs)

F2.1's last fix added `needWalk` and `walkTarget()` (`FenceAwareNavigation.java:117`, 160 to 168, 253 to 256). It must move with the search side.
@@ 617
OLD: `PathSearch.java` (the search side: `createPath`, `searchAgain`, the retry near water, the goal tolerance)
NEW: `PathSearch.java` (the search side: `createPath`, `searchAgain`, the retry near water with `FailedRetry`, the state of the need walk (`needGoal`, `needWalk`, `walkTarget`, `isNeedGoal`: the second search belongs to the `WalkTarget` object of that walk), `markPlaces`, `regionAround`, `isNearWater`, the goal tolerance; the navigation keeps the call of `super.createPath` and the fields that vanilla makes protected, and gives them to the two classes through package-private methods)

The plan names no side for the jump and the swimmer part (about 120 lines); Tasks 13 and 17 look for them in `PathFollow`.
@@ 617
OLD: `turnSpeed`, `rollsIntoDanger`, the `DoorAim` and `TurnBrake` calls)
NEW: `turnSpeed`, `rollsIntoDanger`, the jump (`isLandingAt` to `giveUpJump`, 381 to 466, and `isFallingToTakeOff`), the body of `doStuckDetection` and of `getTempMobPos`, `swimRow`, the `DoorAim` and `TurnBrake` calls)

Both tests stand in `required-tests.txt` (3223, 3224, 3250).
@@ 619
OLD: - Modify: `P/FenceAwareNavigation.java`: the overrides stay and pass on, and it implements `SearchControl`. Report the GameTest lines for Task 7.
NEW: - Modify: `P/FenceAwareNavigation.java`: the overrides stay and pass on, and it implements `SearchControl`. `FenceAwareNavigationTest` (two tests) and `StepRuleTest.theGoalToleranceIsHalfTheCells` call `FenceAwareNavigation.reachRange` and `swimReachRange`: these two static methods stay there and pass on to `PathSearch`, so no unit test file changes. The class name in the Javadoc of `EatFromMeatFeeder` and in `DinosaurFieldsTest` stays right. Report the GameTest lines for Task 7.

See rule difference R1.
@@ 623
OLD: `lastResult()`, which reads PATH when the newest request gave a path and FAILED when it gave none.
NEW: `lastResult()`, which reads PATH when the newest request gave a path and FAILED when it gave none. Vanilla's finder gives a path for every search that runs: an animal that is walled in gets a path that ends at its own cell, with `canReach()` false, so it reads PATH. No path comes back only when no search runs: no target, below the world, or the body can plan no path now (`canUpdatePath`: it is in the air).

Without it `unreachable` has no meaning (vanilla never ends a search with nothing) and the path in use would count as a search.
@@ 624
OLD: is called at every exit of every search that a dinosaur makes: found, partial, unreachable, and from Task 14 on refused.
NEW: is called once for each run of the path finder: FOUND when the path reaches, UNREACHABLE when it does not and holds only the start cell, PARTIAL when it does not and leads on, and from Task 14 on REFUSED. A request that runs no search counts nothing: the path in use given back, an animal in the air, a climb or a jump (`createPath`, 173 and 184).

See R1: the test as written fails on correct code.
@@ 628
OLD: (PATH for the free goal, FAILED for an animal that is walled in)
NEW: (PATH that reaches for the free goal, PATH with `canReach()` false for an animal that is walled in, FAILED for an animal in the air)

`docs/java-best-practices.md` asks for a `package-info.java` in a new package.
@@ 640
OLD: `HerdScenes.java`, `MoveMetrics.java`, `TestToolGameTests.java`. Create `W/ChunkLoads.java`.
NEW: `HerdScenes.java`, `MoveMetrics.java`, `TestToolGameTests.java`. Create `W/ChunkLoads.java` and `W/package-info.java` (the package `J/world` is new).

The README names all eight optional tests and what each does; Task 7 removes one.
@@ 641
OLD: - Modify: `E/ai/sensor/NearestFeederSensor.java`, `G/HerdGameTests.java`,
NEW: - Modify: `README.md` (line 36: the list and the count of the optional herd tests), `E/ai/sensor/NearestFeederSensor.java` (52 to 65), `G/HerdGameTests.java`,

`herdSkirtsWater` is the only user of that arena. The controller's `:common:updateProtectedFiles` takes the three files off `protected-files.txt` (415, 1694, 2375).
@@ 650
OLD: - Old tests: remove `herdskirtswater` (its rule
NEW: - Old tests: remove `herdskirtswater` with its method, `SHORE`, `SHORE_GOAL`, `SHORE_TICKS`, its lines in the class Javadocs of `HerdGameTests` and `ModGameTestProvider` (74 to 82: seven tests, not eight), its two generated files and the arena `herd_shore.nbt` with its line in `tools/gametest-templates/make_templates.py` (350) when no new test uses that arena (its rule

Today `twentygallimimusformoneherdoftwenty` and `aherdsizeeditchangesthegroupcapacity` also run in a normal world.
@@ 650
OLD: The herd tests and the genome test that need a herd of 20 take it from a swapped record, so their numbers stay.
NEW: The herd tests and the genome test that need a herd of 20 take it from a swapped record, so their numbers stay; each then begins with `SpeciesRecordSwap.require(helper)`, so it runs on the GameTest server only, and the Javadoc list of the guarded tests in `HerdGameTests` (99 to 103) names it.

See the two rules added below.
@@ 668
OLD: `J/registry/EntityInit.java` (the `sized()` values of the six types; the part type gets no saving)
NEW: `T/data/SpeciesPagesTest.java` and `docs/species/*.md` (see "Species pages"), `E/FoodWay.java`, `E/ai/task/Eat.java`, `E/ai/behavior/need/EatCarcass.java`, `S/ReverseMove.java` (see "Reach"), `J/registry/EntityInit.java` (the `sized()` values of the six types; the part type gets `noSave()`, as `EGG_SHELL` has it)

`BodyPush` (55) reads the box only of a body that is no dinosaur (a cow, a player); a dinosaur's mass comes from `BodyMass`. Nothing to change there.
@@ 668
OLD: `E/BodyPush.java` and `E/ai/task/EatFromMeatFeeder.java` (one size read each)
NEW: `E/ai/task/EatFromMeatFeeder.java` (70 and 80)

All four read `getBbHeight()` or `getBbWidth()` of a client animal.
@@ 668
OLD: the client GameTests `FB/clientgametest/StillAnimalScene.java` and `FB/clientgametest/GrowthClientGameTest.java`,
NEW: the client GameTests `FB/clientgametest/StillAnimalScene.java` and `FB/clientgametest/GrowthClientGameTest.java`, and as far as their size reads ask for it `AnimalScene` (335 to 364), `CullingClientGameTest` (90), `GallimimusHerdClientGameTest` (281: the crown stands on the box height) and `RaisedToAdultClientGameTest` (92 to 95),

See R4 (name tag) and R6 (size mode off).
@@ 671
OLD: `correctedBaseBox()` gives the movement box with the eye height 0.85 × the F2.1 height. Both size modes give the same box.
NEW: `correctedBaseBox()` gives the movement box with the eye height 0.85 × the F2.1 height, and with vanilla's name tag attachment at the F2.1 height (`EntityDimensions.withAttachments`), so a name tag stays above the head. `BOX_WIDTH` and `BOX_HEIGHT` keep the F2.1 numbers, because `SpeciesPagesTest` reads them by name; the movement box gets two constants of its own. `adultBodyBox()` is not abstract: by default it is `correctedBaseBox()`, and the six species override it, because ten test animals in `G` override `correctedBaseBox()` alone (`RecordingRaptor`, `TestSwimmer` and the ones in `ValidTargetGameTests`, `TargetGameTests`, `ClimbOutGameTests`, `WaterGameTests`, `WaterPathGameTests`, `LivingSwimmerGameTests`, `CarcassChoiceGameTests`, `GrowthGameTests`). Both size modes give the same box: with the mode off the F2.1 box was the `sized()` value, so there the body box, the carcass, the experience and the room to grow change to those of the mode on. No species class names a class of `A` or, for `herbivore` and `omnivore`, of `registry`: these pairs are not stored.

Three F2.1 rules that the task text does not name, and one required unit test that fails without it (`required-tests.txt`, 2648).
@@ 672
OLD: Search `J` for `getBbWidth`, `getBbHeight`, `getBoundingBox`, `getDimensions` and `adultBox` and list each reader with its choice in the report.
NEW: Search `J` for `getBbWidth`, `getBbHeight`, `getBoundingBox`, `getDimensions` and `adultBox` and list each reader with its choice in the report. `WaterNodes.Body.heightOf` (156) takes the body box height for an animal with no size yet. `Dinosaur.shouldRenderAtSqrDistance` (1546) takes the mean side of the body box, else a Velociraptor vanishes at 61 blocks and not at 73. `Dinosaur.getPickRadius` (1527) keeps `getBbWidth()`: vanilla adds it to the entity's own box. `Dinosaur.getFluidInteractionBox` (881) stays as it is: with the movement box it serves the size mode on too, and it is what makes a Velociraptor, a Dilophosaurus and a Brachiosaurus drown at their eyes. **Reach.** Eating keeps its distances: `EatFromMeatFeeder` (70, 80), `Eat.inReach` (65), `EatCarcass` (289, 304) and `FoodWay` (53) measure from the body box at the animal's place, so a Brachiosaurus still eats from a feeder that stands higher than its torso. `JoinGroup` (71) and `ReverseMove.entersAnimal` (300 to 303) compare animals with animals and read the body box too. **Species pages.** `SpeciesPagesTest.theFenceRowsFollowD536` (157 to 166) expects a step of 3.5 from `BOX_HEIGHT` for the Brachiosaurus: it takes the movement box height and the species value and expects 2.5. `docs/species/brachiosaurus.md` says 2.5 in line 7 and in its fence row; the source cells of the six pages and of the template name `adultBodyBox` for the hitbox row and the movement box for the fence row. The hitbox row keeps its numbers: it is the size that a player hits.

Above a size ratio of 1.15 (body 1.375 wide) a boat refuses a Gallimimus today; its movement box of 0.92 would let the boat take it.
@@ 676
OLD: so the answer of today stays for every size: a Gallimimus of size 1.2
NEW: so the answer of today stays for every size. Vanilla's own test in `AbstractBoat.tick` (292) also lets a boat pick an animal up, on land and in water: `Dinosaur` overrides `canRide` and refuses a boat that is not wider than its body box, so a boat takes no larger Gallimimus than today. A Gallimimus of size 1.2

"Keeps its numbers" is false for the mode off, and these two water tests cannot pass with their arenas of today.
@@ 677
OLD: reads `bodyBox()` and keeps its numbers. An assertion about collision reads the box and takes the numbers of the table. No test is removed.
NEW: reads `bodyBox()` and keeps its numbers. An assertion with the size mode off takes the numbers of the mode on (`GrowthGameTests` 268 to 281 and 352 to 371, the "switch off" half of `scalefollowsgrowthstage` in `HerdGameTests` 1014 to 1018, and `BabyGameTests.theSameWithScaleModeOff`). In `WaterGameTests` two fixtures change with the box: `theEyesAreAtOneHeightInBothSizeModes` (849 to 869) tests the roof with a Brachiosaurus and no longer with a Tyrannosaurus, whose eyes (3.40) are inside the new box (3.81), and `walksUnder` (886 to 920) puts its ceiling 6 blocks high or more, because the Brachiosaurus with the mode off is 5.74 high and not 3. An assertion about collision reads the box and takes the numbers of the table. No test is removed.

See R2 and R3. For the Gallimimus this is each click and each hit, because its parts stand 0.2 blocks outside of its box on every side; for the others the faces are level and the first entity of the list wins.
@@ 679
OLD: Correct `PartEntity` for this; write no second part class. The Tyrannosaurus head part stays.
NEW: Correct `PartEntity` for this; write no second part class. What `PartEntity` lacks today: (1) A use: vanilla asks an item's `interactLivingEntity` only for a living entity (`Player.java:835` to 850), so with `parent.interact` alone the syringe, the Debug Stick, a lead and a name tag do nothing on a part; the part passes the whole click on (`player.interactOn(parent, hand, location)`). (2) A melee hit: the part overrides `skipAttackInteraction`, calls `player.attack(parent)` and answers true, else a critical hit, the knockback of a sprint and the enchantments of the weapon are lost. (3) An arrow: `AbstractArrow.onHitEntity` gives knockback and the effect of a tipped arrow only to a living entity, so the part passes them on. (4) The client must know the animal of a part (`getParent` finds it on the server only, 192 to 200): sync its entity id, so size, place and the answer to a click are right there; an answer of PASS makes the client use the item in the air as well. (5) Its `tick` sends the speed of the part in each tick (`markHurt`, 146) and a part that nobody owns goes after 20 ticks: drop the first, keep the second. Do not use `Dinosaur.hurtFromPart` (2028): it has no caller and loses the attacker. A dead, removed or unloaded animal takes its parts with it in `Dinosaur.remove`, as `TyrannosaurusRexEntity.remove` (158 to 162) does. The parts of the body are made on a way of their own and not by `resetParts`: the Tyrannosaurus head part (76 to 82) is made by nobody today and stays so, else a hit at its head would count 1.5 ×.

See R5: a rule difference with a proposal; the lead may choose the plan's text instead.
@@ 680
OLD: - **Suffocation:** `isInWall()` is false when the eyes are above the top of the movement box.
NEW: - **Suffocation:** keep the rule that F2.1 has now (`Dinosaur.isInWall`, 917 to 927): with the eyes above the top of the box, vanilla's test runs at the eye height of the box, 0.85 × `getBbHeight()`. So a roof that only the neck or the head is in does no harm, and an animal that is buried in sand or stone still suffocates. Take that height from `getBbHeight()`: `super.getDefaultDimensions` (923) does not hold the `SCALE` attribute, so with the size mode on it is the height of an adult.

## 3. Rule differences

**R1. "Walled in" does not read FAILED (Tasks 6, 14).** Plan: `theNavigationTellsHowItsLastSearchEnded` expects FAILED for a walled-in animal. Code: vanilla's finder always gives a path to the nearest cell (`PathFinder.findPath`: the start node itself is the least result), and `createPath` gives none only with no target, below the world, or while `canUpdatePath()` is false (`PathNavigation.java:140` to 151). F2.1's own tests hold this (`WaterPathGameTests.assertNoWay`, 515: "path != null && !path.canReach()"). Proposal: the text of part 2; and in Task 14 "a search has failed" in the throttle means "its path does not reach", not `lastResult() == FAILED`, else a boxed-in animal is never throttled. Noticed by a player or server owner: no.

**R2. The Tyrannosaurus head part is not live.** Plan: "the Tyrannosaurus head uses it", "the pattern", "stays". Code: `resetParts` has no caller (`Dinosaur.java:692` to 696, 936: "nothing creates parts before B26/B27"), so no part exists in play and `updateParts` runs on null. Proposal: leave it unmade; build the body parts on a way of their own. Noticed: only if a builder wakes it by accident (a hit at the head would count 1.5 ×).

**R3. A part drops what is not plain damage.** Plan: "each passes a hit and a use to its animal". Code: `PartEntity.interact` (240) calls only `parent.interact`; the syringe and the Debug Stick work through `interactLivingEntity` (`SyringeItem.java:118`, `DebugStick.java:57`), which vanilla never calls for a part. Melee loses critical hits, sprint knockback and weapon effects; an arrow loses knockback and potion effects. On a Gallimimus the part is always hit first. Proposal: the five points in part 2. Noticed: yes, by every player who uses a syringe, a lead or a name tag, if it is not built. With the proposal: no, so no question is needed.

**R4. The name tag drops into the body.** Plan's list "as before" does not name it. Vanilla puts a name tag at the top of the box (`EntityAttachment.NAME_TAG`, fallback "at height"). With the movement box the tag of a Brachiosaurus falls from 12.43 to 5.74 blocks, the one of a Velociraptor from 2.1 to 1.53. Proposal: keep it at the F2.1 height (part 2). Noticed: yes, if it is not built. The flames on a burning animal and the hearts and potion particles also follow the box and get lower on the Brachiosaurus; the plan has no line for this and I propose none.

**R5. Suffocation: the plan takes a rule of F2.1 away.** Plan: `isInWall()` is false when the eyes are above the box. Code: F2.1 now tests the eye height of the box in this case (`Dinosaur.java:912` to 927), and `WaterGameTests.theEyesAreAtOneHeightInBothSizeModes` (864 to 866) asserts both halves: a roof above the box is no wall, a stone in the box is one. With the plan's rule a Velociraptor, a Dilophosaurus and a Brachiosaurus (eyes above their new box) could never suffocate, also when buried in sand. Both GameTests of Task 8 (`aBrachiosaurusWithItsHeadInARoof...`, `aGallimimusWithItsEyesInStoneStillDoes`) pass with F2.1's rule. Proposal: keep F2.1's rule. Noticed: yes (burying a raptor in sand or gravel harms it today).

**R6. Size mode off.** The server owner's switch `size.use_scale_attribute = false` gives the `sized()` boxes today: 1 × 3, 0.6 × 0.6, 1 × 1, 2 × 3, 2 × 3, 1.2 × 2.6 (`EntityInit.java:50` to 74), and with them the hits, the carcass size, the experience and the width of the room to grow. The plan gives both modes one movement box and one body box, so in this mode those values change (an adult Brachiosaurus is hit up to 12.43 blocks and not 3). It is plan text ("Both size modes give the same box"), but "In game: ... as before" is not true for this mode. Proposal: build as written, and say it in the hand-back. Noticed: yes, by a server owner who has the switch off.

**R7. Boats on land.** A Gallimimus above size 1.15 would be taken by a boat with the new box; today a boat refuses it. Proposal: `canRide` (part 2). Noticed: hardly.

No difference touches a decision D1100 to D1114. A test that must be kept and changes: `SpeciesPagesTest.theFenceRowsFollowD536` (3.5 to 2.5, by the ruling on the Brachiosaurus step), `MassRulesTest.theStepHeightFollowsTheBox` (the value 3.5 for 12.43 stays right for the formula; the method gets the species value and the size ratio beside the height).

## Package pairs

- **Stored pairs of the text: 51 checked, all 51 in the store** (`49e7ef4c...`, 235 lines, now shrunk by 24 pairs of the Incubator package; none of the 24 is in the text). **Pairs called not stored: all of them (32 checked, with the near ones below) are not in the store.** `L` (`E/ai`) and `W` (`J/world`, does not exist yet) are in no stored pair. `J/machine/command` is in no stored pair; besides the loaders only `G/gene` classes and one unit test name it, and `G/gene` is named only by the loaders, so it stays off the circle.
- Not stored and near the work, not in the text: `A` -> `E`; `E/herbivore` and `E/omnivore` -> `A` or `registry` (only `carnivore` -> `registry` is stored); `E/ai/sensor` -> `util` or `S`; `E/ai/task` -> `P`; `G` -> `E/ai/sensor`.
- **New pairs that a task would create as written:**
  - Task 1: `A` -> `E`, when the default spine is "built from its movement box" inside `SpeciesData` (correction in part 2).
  - Any task that lets `L` name `W` while `W` names `L`: `L` -> `W` and `W` -> `L` (correction in part 2). No task text does so now.
  - All other tasks (2 to 31): none, when each uses the way of the table. The places where a builder can slip: Task 8 (a species class that reads `A` or `registry`), Task 14 (`P` that touches the type `BodySpine`, also as the result of `animal.bodySpine()`: a call counts), Task 21 (`Dinosaur` that names `DinosaurFeederBlockEntity`: `E` -> `block/entity`; line 31 of `Dinosaur.java` has a dead import of it, which makes no pair), Task 24 (`DinosaurLookAtTarget` -> `S`), Task 27 (`G` -> the command package).
- `ArchitectureTest` rewrites a store that shrinks. A task that removes the last use of a stored pair changes that file; that is allowed, a new line is not.

## Shared names

The 44 classes and about 70 member names of the section searched in `common`, `fabric` and `neoforge`: none of the new classes, methods, enums, saved keys (`companion`, `companion_apart_since`, `herd`, `herd_apart_since`) and block tags exists. Near names, no conflict for the compiler:
- `S/Band`: `api/fossil/Band` exists (14 files use the name). No class imports both; `S` -> `api/fossil` is not a stored pair, so an auto-import of the wrong one fails the cycle rule.
- `S/HerdRoster`: `DinoGroup.Roster` exists and is another thing (the loaded members of one tick).
- `BodySpine body().spine()`: `SpeciesData.body()` exists with the type `Optional<Body>` (part 2).
- `DinoGroup.bodies()` (910), `DinoGroup.capacity()` (162), `HerdBodies.indexOf(UUID)` (113), `HerdNeeds.mayLeaveForNeeds` (109), `NublarConfig.species()`, `BodyMass.sizeRatio` and `E/NublarSaveContainer` exist as the section says.

## 4. Checked and right

- Task 6: about 35 references. Every search of a dinosaur goes through `FenceAwareNavigation.createPath` (`LedgeSearch` 100, `SeekBank` 226, SmartBrainLib's walk behaviour, vanilla's `recomputePath`), and the one call past vanilla is `searchAgain` (313). The three new classes of `L`, the unit test and the GameTest class do not exist yet.
- Task 7: about 45 references. Seven of the eight optional tests stay, `herdpassescorridor` is required already. Fabric's `SERVER_STARTED` fires in `MinecraftServer.runServer` after `initServer`, which `GameTestServer` uses, and its tests start in the first `tickServer`, so the budget is set before the first batch; `ServerConfigTestEnvironment` puts back the value that it found (1,000). Fabric's `ServerChunkEvents.CHUNK_LOAD` gives (level, chunk, isNew). NeoForge's two events could not be read (its jar was not in the cache). The feeder sensor lines 52 to 57 and the water sensor lines 53 to 62 are right.
- Task 8: about 180 references (names and line numbers). The six F2.1 boxes, the eye heights, the 16 GameTest classes, the numbers 10, 223, 7.21, 3.45 and the `Body` table (`StillAnimalScene` 299 to 305) are right; the vanilla lines (`ProjectileUtil` 104, `Entity.isInWall` 2235, `AbstractBoat` 626 to 628) too. The calf rule `isTooNear` reads only the middles and heights of the two boxes, so `spacingBoxWidth` is enough for it.
- Group 1, files: Tasks 6, 7 and 8 share no file with each other or with Tasks 1 to 5 and 28 outside the owner table. `docs/species/gallimimus.md` ("Group size" row, tested by `SpeciesPagesTest`) belongs to Task 1, which sets `group_size_max` to 12 and does not list the page.
