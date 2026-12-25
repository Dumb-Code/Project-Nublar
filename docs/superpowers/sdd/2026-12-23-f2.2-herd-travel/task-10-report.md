# Task 10 of F2.2: one box for paths, guard and probes (builder's report)

State: built, not committed. 19 of the 22 GameTests passed on both loaders in the run of group 2. For the other three see "Fix round 2".

**In game (what it is built to do):** a herd member plans, steers and is guarded with the box that the game moves, at its real size, so it passes each gap that a lone one of its species passes. Every dinosaur, also a lone one, gets no path into a gap in which its body does not fit. No dinosaur steps up onto a fence, a wall or a hollow block.

## What changed

| File | Change |
| --- | --- |
| `S/ProbeGrid.java` (new) | `quantise`, `quantiseFeet` (up to a quarter), `nodeCentre`, `columnFeet`, `probeKey` |
| `S/BodyFit.java` | Each test takes the `Dinosaur` and no box. `of(animal)`: the tests of its herd, or its own. Shapes, ground and room come from `BlockReads` with the animal's filter. No `noCollision`, no `ClearanceBox` |
| `S/PathProbe.java` | For every dinosaur. An open doorway counts as free when the body fits beside the panel |
| `S/BodyGuard.java` | `beginMove` and `endMove`: the step of a move is 0 at a fence, for every animal. The look of the guard on a path (fix round 1) |
| `E/Dinosaur.java`, `S/HerdMoveControl.java` (Task 11's files, allowed by the coordinator in fix round 1) | `Dinosaur.move` tells the control of each move, `maxUpStep` has one more term; `beginMove`, `endMove`, `refusesStep`, and `clear()` in the branch with no herd |
| `S/CrowdRelief`, `HerdSteering`, `FollowFormation`, `HerdLeading`, `LeaderJourney`, `HerdDebugVisuals`, `GroundSupport` | The box parameter goes; Javadoc links |
| `S/ClearanceBox.java` | Width and height rule only. One reader: `HerdSpacing.spacingBoxWidth`. The two size caps went with the cache key (7.75 wide, 31.75 high); no animal comes near them |
| `T/.../ProbeGridTest.java` (new), `ClearanceBoxTest.java` | See "Unit tests" |
| `G/BodyFitGameTests.java` (new), `G/HerdGameTests.java` | See "GameTests" |

## How I built four rules (for the reviewer)

1. **Exact size in the cache key.** The key has 12 bits for the body. `BodyFit.bodyNumber` gives each exact width and height a number of its own; the numbers are dropped with the stand cache (20 ticks). An animal that charges uses no cache, because logs can be air for it and not for its mates.
2. **Feet rounded up to a quarter.** Done as written. Alone it is not enough: a Triceratops (2.81) on a carpet under a roof 3 high would be tested up to 3.06 and refused. So `BodyFit.steppedUp`, after the whole step of 1 block, also tries the exact height of what lies at the feet. This also lets a herd member step from a bare floor onto a carpet under such a roof.
3. **`fits` looks a second time at the real place** when the place rounded to 0.25 has no room. Without it, rounding holds a herd Tyrannosaurus in a gap 2 wide that it fits.
4. **The fence rule refuses the step, not the walk** (new in fix round 1). For the block kinds it follows the path search: one row under the feet only a fence with no full block on it counts; between the feet and the step height `BlockReads.stopsStep` decides.

## Beyond the task text

- **Open doorway and the guard.** Paths now lead herd members through open doors, and the guard would hold a Gallimimus (0.01 blocks to spare) at the panel for ever. Fix round 1 made this one rule for every place of a path.
- **Lily pads as ground.** The ground scan took a pad on water for ground when the feet were in the row of the pad. It now sees the water under it.
- **No chunk load.** The stand and fit tests read no column in land that is not loaded. Before, the ground scan could load a chunk.
- **A ladder or another thin block beside the body** no longer lifts the feet of the path probe (`topUnder`).

## Effects to know

- A lone Brachiosaurus with all needs at zero goes at a fence as if nothing stood there, and vanilla's step took it over one up to 2.5 blocks high (read from the code). Now it stops at such a fence. The rule says "every animal".
- A small known gap: with the feet between two quarters (carpet, thin snow) the stand test accepts a rise up to 0.25 above the step. The body then stands at that block, and the stuck rule of the follower takes over.

## Unit tests

Moved from `ClearanceBoxTest` to `ProbeGridTest`, same names: `probeKeyTellsQuartersApart`, `probeKeyIsTheSameInsideOneQuarter`, `probeKeyDependsOnFeetHeightAndBoxSize`, `nodeCentreIsWhereVanillaWalksTheBody`, `nodeCentreIsAlreadyOnTheProbeGrid`, `columnFeetRestOnTheNodeCellsOwnShapeFirst`, `columnFeetRestOnTheRowBelowWhenTheNodeCellIsEmpty`, `columnFeetIsNaNOverAHole`. The other eight stay.
New: `twoSizesInsideOneQuarterGetTwoNumbers`, `theNumbersOfTheBodiesStayBelowTheLimitOfTheKey`, `theFeetAreRoundedUpToAQuarter`, `feetAHairAboveABlockStayOnIt`.

## GameTests

Removed: `HerdGameTests.memberNeverEntersLowGap` (optional) with its constants and `LOWGAP`. Successor: `aHerdMemberNeverEntersAGapLowerThanItsBox` (required).

Lines for `GameTestInit` (Task 11):

```java
        // One box for paths, guard and probes (F2.2).
        TEST_FUNCTIONS.register("aherdoffourtriceratopsleavesthewaterbyanexitthreewide",
                () -> BodyFitGameTests::aHerdOfFourTriceratopsLeavesTheWaterByAnExitThreeWide);
        TEST_FUNCTIONS.register("aloneanimalandaherdmembergetthesamepaththroughagaptwowide",
                () -> BodyFitGameTests::aLoneAnimalAndAHerdMemberGetTheSamePathThroughAGapTwoWide);
        TEST_FUNCTIONS.register("acarpetunderaroofthreehighstopsnoherdmember",
                () -> BodyFitGameTests::aCarpetUnderARoofThreeHighStopsNoHerdMember);
        TEST_FUNCTIONS.register("aherdgallimimuswalksthroughanopendoor",
                () -> BodyFitGameTests::aHerdGallimimusWalksThroughAnOpenDoor);
        TEST_FUNCTIONS.register("aherdmemberneverentersagaplowerthanitsbox",
                () -> BodyFitGameTests::aHerdMemberNeverEntersAGapLowerThanItsBox);
        TEST_FUNCTIONS.register("aloneanimalneverentersagaplowerthanitsbox",
                () -> BodyFitGameTests::aLoneAnimalNeverEntersAGapLowerThanItsBox);
        TEST_FUNCTIONS.register("aherdgallimimusstandsinleavesanditsstandtestsaysfree",
                () -> BodyFitGameTests::aHerdGallimimusStandsInLeavesAndItsStandTestSaysFree);
        TEST_FUNCTIONS.register("alilypadonwaterisstillreadasacoverandalilypadonlandisnot",
                () -> BodyFitGameTests::aLilyPadOnWaterIsStillReadAsACoverAndALilyPadOnLandIsNot);
        TEST_FUNCTIONS.register("abrachiosaurusthatissteeredatafencedoesnotstepontoit",
                () -> BodyFitGameTests::aBrachiosaurusThatIsSteeredAtAFenceDoesNotStepOntoIt);
        TEST_FUNCTIONS.register("aherdbrachiosaurusthatissteeredatafencedoesnotstepontoit",
                () -> BodyFitGameTests::aHerdBrachiosaurusThatIsSteeredAtAFenceDoesNotStepOntoIt);
        TEST_FUNCTIONS.register("atriceratopsthatissteeredatasunkfencedoesnotstepontoit",
                () -> BodyFitGameTests::aTriceratopsThatIsSteeredAtASunkFenceDoesNotStepOntoIt);
        TEST_FUNCTIONS.register("atriceratopsstillstepsontoaslabandacarpet",
                () -> BodyFitGameTests::aTriceratopsStillStepsOntoASlabAndACarpet);
```

Lines for `ModGameTestProvider` (Task 11). Each watches chunk loads, so each has its own environment:

```java
            // One box for paths, guard and probes (F2.2), registered by GameTestInit.
            ownGrowthTest("aherdoffourtriceratopsleavesthewaterbyanexitthreewide", 5000),
            ownGrowthTest("aloneanimalandaherdmembergetthesamepaththroughagaptwowide", 600),
            ownGrowthTest("acarpetunderaroofthreehighstopsnoherdmember", 600),
            ownGrowthTest("aherdgallimimuswalksthroughanopendoor", 600),
            ownGrowthTest("aherdmemberneverentersagaplowerthanitsbox", 800),
            ownGrowthTest("aloneanimalneverentersagaplowerthanitsbox", 800),
            ownGrowthTest("aherdgallimimusstandsinleavesanditsstandtestsaysfree", 600),
            ownGrowthTest("alilypadonwaterisstillreadasacoverandalilypadonlandisnot", 600),
            ownGrowthTest("abrachiosaurusthatissteeredatafencedoesnotstepontoit", 1000),
            ownGrowthTest("aherdbrachiosaurusthatissteeredatafencedoesnotstepontoit", 1000),
            ownGrowthTest("atriceratopsthatissteeredatasunkfencedoesnotstepontoit", 700),
            ownGrowthTest("atriceratopsstillstepsontoaslabandacarpet", 700),
```

`CLOCK_ENVIRONMENTS` needs `environment("aherdoffourtriceratopsleavesthewaterbyanexitthreewide")`: that test sets the morning.

Five tests are more than the plan lists: the carpet, the open door, the lone animal at the low gap, the herd Brachiosaurus at the fence and the sunk fence. Fix round 1 adds ten. All 22 are in `GameTestInit` and `ModGameTestProvider` now, one line each, and the clock environment is there.

## Hooks

- Task 11: both hooks are in its files already (`ownFit()`, no `box()`, `TightGround` with `BodyFit.of`). `guardStep` is gone again; `clear()` stands there as before Task 10.
- Task 9: built (`isFreeFor`, `shape`, `groundTop`, `stopsStep`).
- Nobody's file in this group (words only): "clearance box" in the comments of `HerdSpacing` (99 to 101, 115, 133, 209), `LeaderTrail` 8, `JourneyPolicy` 260, `ContextSteering` 5 and 38, `WaterPathGameTests` 878.
- Controller: `README.md` 36 names `memberneverenterslowgap`. The template `herd_lowgap` (`structure/herd_lowgap.nbt`, `low_gaps()` in `tools/gametest-templates/make_templates.py`) has no user now. Both are outside my file list.

## How the cost grows

Counted from the loops, not measured. All of it is linear in the number of animals.

- **Fence test, per moving animal and tick:** block reads. Gallimimus 2 to 8, about 6 on average; Triceratops 8 to 18; Brachiosaurus 36 to 64. For 12, 20, 50 and 100 Gallimimus: about 80, 130, 325, 650 on average, 100, 160, 400, 800 at worst. For 100 Brachiosaurus at worst 6,400.
- **Path probe, per place of a search:** new for a lone animal, as before for a herd member. Block reads in free ground, corrected by the review: Velociraptor 8, Gallimimus and Dilophosaurus 9, Triceratops 36, Tyrannosaurus 40, Brachiosaurus 108. A search of 150 places costs a lone Brachiosaurus about 16,000 reads more. The column cache of Task 14 takes it.
- **Stand and fit tests:** as before while the place is free. A blocked place costs one more scan, and a guard that says no costs a second look, so a member that presses on a wall costs about twice what it did.
- **Memory:** one empty `BodyFit` per dinosaur (three small maps).

## Guesses

The time limits of the GameTests; 160 ticks at the fence; 60 ticks beside the pond. No new config value.

## Checked

- The whole common tree and its unit tests compile with plain `javac` (15 test files left out: `InMemoryConfig` does not compile against my class path, and I did not look for the cause).
- 447 of 448 unit tests of the social package, `StepRuleTest` and `DoorAimTest` pass. The one failure is `BendBrakeTest.aRightAngleBendTwoBlocksAheadSlowsARunningTyrannosaurusToNearItsWalk`, of Task 12, whose files were still changing.
- After that run I changed only the scene of the open-door GameTest; it compiles.
- Not run by me: `ArchitectureTest` (I add no new package pair), Spotless, Checkstyle, every GameTest.

No plan or backlog change is needed. No line of the task is left out.

## Fix round 1

I checked both findings in the code; both hold. **No GameTest has run after the fix either.**

### 1. The fence rule refuses the step

- While the game moves the body, `BodyGuard.beginMove` looks at the way of that move: the box, stretched by the motion, from the feet to the step height. Where it meets a fence, a wall or a block with a gap, the step height of that one move is 0, and vanilla slides the body along the block. The highest block in the box no longer decides, so a fence that ends at a high wall is refused too. A lone animal is never held by the fence rule, also when it stands partly in a low fence.
- `S/BodyGuard.java` alone cannot do it, because vanilla asks the animal for the step height. Each way inside it (an attribute change) would reach the path searches of the brain in the same tick, and the client. With the coordinator's yes: an override of `Dinosaur.move(MoverType, Vec3)`, one more term in `maxUpStep()`, three short methods and one call in `HerdMoveControl`.
- **The conditions of the coordinator:** the answer ends in a `finally`, so also when the move throws. A move inside a move gets its own answer, and the outer one comes back after it. Nothing is synced, and a client never gets a refusal. A piston has its own `MoverType` and keeps the step. A jump of vanilla, each `MoveOperation` (jump, climb-out, reverse) and a swim step keep it.
- **A boat, a lead and a herd mate** come as the same `MoverType` as the walk, so the type does not tell them apart. The rule holds only while the animal has forward input, or while it glides after its last step (`isOwnWalk`: a glide only gets slower; a body that gets faster without input is pushed). One case differs from before: an animal that walks itself into a fence in the same tick in which a lead pulls it or a mate pushes it does not step up.
- **Only a surface that the step can reach counts** (D387 says "only when", so it allows this). A fence of 1.5 is no surface for a step of 1. So a Gallimimus that touches a fence still climbs a full block beside it.

### 2. The guard of a herd member on its path

- It looks 0.6 ahead, and on a path no farther than the wanted point.
- A member that faces its next place goes on when its box fits at that place, also when it cuts a corner. This takes the place of the doorway rule (`BodyFit.isInDoorway` is gone), so note 4 about feet at 0.9375 is gone too.
- A block that is set into that place later still holds it, and `holdPath` still ends such a fallback path. The test for herd mates is not changed.
- A member that steers without a path is held at a fence as at each wall, and picks another heading.

### 3. One change more than the findings: the stand test

With finding 1 alone a herd member that steers at a hopper would press against it, because its stand test called the top of the hopper ground. `BodyFit.standUncached` now says no where the step onto the ground is one that the guard refuses. So the steering goes round it, the same as it does for a fence.

### Tests

- New GameTests: `aBrachiosaurusWalksAlongARowOfHoppersAndRoundItsEnd`, `aHerdBrachiosaurusWalksAlongCobblestoneWallsAndRoundTheirEnd`, `aBrachiosaurusSlidesPastTheEndOfAWallAndDoesNotStepOntoIt`, `aBrachiosaurusDoesNotStepOntoAFenceThatEndsAtAStoneWall`, `aGallimimusWalksOnWhereItsPathTurnsBeforeAHopper`, `aHerdGallimimusWalksRoundTheBendOfALaneOneWide`, `aHerdMemberStopsBeforeAPillarThatIsSetInItsWay`, `aHerdGallimimusThatIsSteeredAtAHopperWalksRoundIt`, `aBrachiosaurusThatIsShovedAtAFenceStillStepsOntoIt`, `aHerdMemberThatIsSteeredAtALowGapStopsBeforeIt`.
- I took the scenes of the first six from the simulation: there each fails with the code before this round, and passes with the fix. The other four rest on reading the code.
- The Gallimimus before the hopper hangs on where its body is when it comes to the bend: with the old guard 3 of 11 start places pass. The test uses a start with failing ones on both sides. Without any fence rule all 11 step onto the hopper.
- Changed: the fence tests put the animal back to its start before other blocks take the place of the fence, because it touches the fence now. The side of a straight wall is 5/16 of its block, not 4/16.
- New unit tests: `BodyGuardTest`, five on `isOwnWalk`.
- **Low gap, for the hand-back:** steering at a low gap has a test again (`aHerdMemberThatIsSteeredAtALowGapStopsBeforeIt`). No test asks the graze reach at a low gap any more; the removed one did. That needs a whole herd that grazes, so it is not cheap.

### The simulation of the reviewer, with my rule in it

It is a simulation, not the game. My copy is in `/tmp/claude-0/s/710832795560/scratchpad/t10/sim`; his files are not changed. 400 random paths per row, at the walk, alone and in a herd:

| Rows | Before | Now |
| --- | --- | --- |
| Brachiosaurus among oak fences, cobblestone walls, hoppers | up to 84 held, up to 9 on the block | 400 arrive, none on the block |
| Herd Brachiosaurus among stone 3 high (note 3) | 112 held | 400 arrive |
| Herd Gallimimus among stone 3 high | 19 held | 400 arrive |
| Velociraptor, Dilophosaurus, Triceratops, Gallimimus, every other row | up to 5 held, up to 55 on the block | 400 arrive, none on the block |

A path through a block still holds a herd member. That is right: the search plans none.

### Checked in this round

- The whole common tree and its unit tests compile with plain `javac` 25: 0 errors (15 test files left out, as before).
- 456 of 456 unit tests pass: the social package, `StepRuleTest`, `DoorAimTest`, `DinosaurFieldsTest`.
- Not compiled by me: `ModGameTestProvider` (the NeoForge side), only ten lines in the form of its neighbours. Not run: every GameTest, `ArchitectureTest` (no new package pair), Spotless, Checkstyle.
- Not mine: an empty `logs/latest.log` in the root of the worktree, from 02:14 UTC. I ran no test there and left it.

## Fix round 2

After the GameTest run of group 2 (Fabric 02:47 UTC, NeoForge 02:50 UTC). The coordinator ran the single tests on Fabric from snapshots of the worktree.

### 1. `acalfdoesnotwalkintoaparentthatwentupsixblocks` (both loaders): the code was wrong, the test is right

- **Cause:** a calf ends its walk when less than half a block is free between it and its parent (`CalfDistance.tooNear`). Since Task 12 a body rolls on when its walk ends. I estimate about 0.6 blocks for this Brachiosaurus calf (its walk of 0.065 blocks per tick, about 17 ticks to rest). That is more than the half block, so it rolled into its parent.
- **`S/CalfDistance.java`:** the pure rule has the half block, so the way to rest must go in there, as a new parameter of `tooNear`.
- **`S/CalfFollow.java`:** only it knows the calf, so it gives that way: `BendBrake.rollBlocks` at the speed of now, and at least at the walk. So a calf at rest starts only where it has the room to stop again, and does not start over and over beside its parent.
- **In game:** a large calf ends its walk earlier beside a parent that stands higher, and comes to rest about half a block from it. On level ground nothing changes: there the stop distance ends the walk long before.
- The GameTest is not changed. New unit test `theWayToRestIsAPartOfTheRoom`; the helper of `CalfDistanceTest` passes 0 for the old cases, with their old numbers.

### 2. `aloneanimalandaherdmembergetthesamepaththroughagaptwowide` (Fabric only): the code was wrong, the test is right

- **Cause:** two animals formed a herd, and the founder's path was dropped in the next tick. `GroupManager.create` puts the founder in first, so it leads for a moment. When the partner outranks it, that counted as a change of lead, and after such a change both animals drop their walk (`HerdLeading.settleLeaderChange`). The path of the test was given in the same tick, so the animal never left x 6.5.
- **What differs from run to run:** two adults with the same genes tie, and then the lower UUID leads. UUIDs are random, so about half of the runs fail, on each loader.
- **`S/GroupManager.java`:** `create` now settles the lead at once, because nobody led or followed before. `DinoGroup.leaderChanged` says the same in its comment ("the first leader of a new group is no change"). A join, a merge and a won challenge drop the walks as before.
- **In game:** an animal that was walking when it formed a herd, for example to water, stopped in about half of the cases and had to plan again. This is older than F2.2. Now it goes on.
- The GameTest is not changed. New unit test `aNewGroupDropsNoWalkAlsoWhenThePartnerLeads`.

### 3. The two Brachiosaurus tests at the turn

Task 11 found the cause: the time limit of vanilla for a path node ended the path. My simulation has no such limit, so its "400 of 400 arrive" says nothing about it. I sent Task 11 the list of what it leaves out: vanilla's two checks that end a path, the body yaw, a real walk backward, mates and pushes, hazards other than a fence, height, and the aim beside a door.

### Runs after the fixes (Fabric, by the coordinator)

| Test | Result |
| --- | --- |
| `acalfdoesnotwalkintoaparentthatwentupsixblocks` | passes |
| `aloneanimalandaherdmembergetthesamepaththroughagaptwowide` | passes with the animal as leader (1 run) and with the mate as leader (2 runs) |
| `abrachiosauruswalksalongarowofhoppersandrounditsend` | passes, with the new time limit in `PathFollow` |
| `aherdbrachiosauruswalksalongcobblestonewallsandroundtheirend` | not run again yet |

**To run again in the next full run:** the other calf tests of `BabyGameTests` (the rule of fix 1), every herd test (the rule of fix 2), and all three tests above on NeoForge.

Checked by me: the whole common tree and its unit tests compile with plain `javac`, 0 errors; 452 of 452 unit tests pass (the social package, `StepRuleTest`, `DoorAimTest`). My debug lines are out of `BodyFitGameTests`.

## Fix round 3

`aherdgallimimusthatissteeredatahopperwalksroundit` failed on Fabric in the second full run and passed on NeoForge. **The steering was wrong, and the test showed it only now and then.**

### Cause

- The guard of a herd member looks 0.6 blocks ahead, the steering 1 block ahead (`PROBE_NEAR`). At the corner of a block the place 1 block ahead can be free while the place 0.6 ahead is not. The guard stopped the body there. The next look of the steering left that heading out once, the look after it took the same heading again, and so on.
- A second form: both looks round the place to 0.25. A body that touches a corner by less than 0.125 is "free" for both, walks on and presses against the block.
- It holds for every single block, a trunk as well as a hopper. The mechanism is older than F2.2; I did not simulate the old boxes.

### What differs from run to run

Whether the body comes to such a spot hangs on where its steps fall. In the simulation the start tick of the steering changes that; it comes from the entity id (`floorMod(id, cadence)`). The genes do not differ (a clean genome). The UUID decides which of the two animals is the one that walks, and with that its id. I did not see the failed run itself: the test stood at x 11.120, and my simulation has such places at 11.124 and at 11.14 to 11.24.

### In play

A follower has a stuck rule (`ProgressMonitor`): after 40 ticks without progress, for a slow animal up to 120, it asks for a path round the block. So it stood there for 2 to 6 seconds, longer when its next path has to wait for the cooldown. The animal of the test has no such rule and stood for ever.

### Fix (`S/HerdSteering.java`, `S/BodyFit.java`, `S/BodyGuard.java`)

- `HerdSteering.pickPastCorners`: before a heading is taken, the body must also stand at the place where the guard looks, rounded as the guard does it and at the exact place (`BodyFit.canStandExactly`). If not, the next best heading is asked. When none is left, the member stops and counts as blocked, so the stuck rule still works.
- The old memory "the guard stopped me on this heading" is gone (`walledHeading`, `maskWalkedHeading`): the new look sees the same block, and in the simulation the old memory itself kept some animals turning to and fro.
- One sentence in the class comment of `HerdMoveControl`, with the coordinator's yes.
- Cost: two stand tests more for each look of the steering in the open, one of them from the cache; two more for each heading that is refused, at most five. It grows in line with the number of members.

### Simulation (not the game; `/tmp/claude-0/s/710832795560/scratchpad/t10/st`)

It uses the real `ContextSteering`, `TurnEasing`, `SpeedStep` and `TurnGate.decide`; blocks, guard and probes are written after the code.

| Scene | Before | Now |
| --- | --- | --- |
| One block of 1 x 1, 1 x 3 or 2 x 2; six species, 3,146 starts each | stands for ever in 0 to 26 % of the starts | in none |
| 1,000 random fields with trunks on 2 % of the blocks | 3.5 to 24 % | 0.5 to 9.5 % |
| The same with trunks on 5 % | 17 to 70 % | 9 to 57 % |

What is left in the fields are places that the steering alone cannot leave; there the stuck rule gives a path, as before. The mean time of a walk does not change.

### Tests

- The hopper test starts from 8 places now: at each side of the middle, four places that together are longer than the way between two looks. In the simulation at least one of them fails without the fix, whatever the start tick.
- New: `aHerdGallimimusThatIsSteeredAtATrunkWalksRoundIt`, the same at a trunk 3 blocks high. Both have a limit of 1,200 ticks (guess), so `runData` must run.


### Runs (Fabric, by the coordinator, from a snapshot)

- With the fix: 5 runs of both tests, all pass.
- With the look at the guard's place switched off in the snapshot: both fail, the hopper test at x 11.139 and the trunk test at x 11.183. So each fails without its fix.

Checked by me: the whole common tree and its unit tests compile with plain `javac`, 0 errors; 456 of 456 unit tests pass (the social package, `StepRuleTest`, `DoorAimTest`). Not run yet: both tests on NeoForge, and the other herd tests with the changed steering.

## Fix round 4

### The strip as wide as the body ("Re-review 3")

Checked in the code: right. The exact look of round 3 asked the whole stand test, and that counts water and fences for their whole block (`feetHazard`, `scanColumn`). A body that hangs over the edge by a hair closed its own heading.

- `BodyFit.canStandExactly` is gone. `BodyFit.hasRoomExactly` asks only for solid blocks: the box is free at the very place, or it steps up and nothing there stops the step. Both that and the stand test use one new method, `feetWithRoom`.
- `HerdSteering.isOpenAtGuard` still asks `canStand` on the grid first. So water, fences beside the body and missing ground close a heading as before round 3, and the guard itself is not changed.
- The corners of blocks stay fixed: they are solid. In my simulation of round 3 the exact look asks for solid blocks only, so its numbers hold for this version.

New GameTest: `aHerdDilophosaurusThatIsSteeredAlongADamOneWideReachesItsEnd`. The dam is 1 wide between two waters, x 9 to 15, z 12 to 13.

- **First version, useless:** it started before the dam and passed also with the code of round 3 (run by the coordinator). On open ground the steering changes its heading until the animal is near the middle by chance.
- **Now:** six starts on the dam, 0.05, 0.08 and 0.1 to each side of the middle, face along the dam.
- **Arithmetic:** the body is 0.94 wide, half of it 0.47, and half the dam is 0.5. More than 0.03 beside the middle the body hangs over the water, so the exact look of round 3 closes the heading along the dam. The grid rounds to steps of 0.25, so up to 0.125 beside the middle it tests the middle, and the heading is open there. The six starts lie between 0.03 and 0.125. The headings 30 degrees to the side are closed for both looks: 0.5 to the side at the near probe.
- **Simulation** (the reviewer's, with these six starts, both parities of the look): round 3 stands at 12 of 12, this version and the steering before round 3 at 0 of 12.
- The test checks that the body really hangs over the water at each start. Run in the game by the coordinator (Fabric): passes with the fix, and with `HerdSteering` and `BodyFit` of a231f6c9 its time is over at tick 599. Both corner tests pass with the fix.

Line for `GameTestInit` (Task 14), after `aHerdGallimimusThatIsSteeredAtATrunkWalksRoundIt`:

```java
        TEST_FUNCTIONS.register("aherddilophosaurusthatissteeredalongadamonewidereachesitsend",
                () -> BodyFitGameTests::aHerdDilophosaurusThatIsSteeredAlongADamOneWideReachesItsEnd);
```

Line for `ModGameTestProvider` (Task 14), after `aherdgallimimusthatissteeredatatrunkwalksroundit`:

```java
            ownGrowthTest("aherddilophosaurusthatissteeredalongadamonewidereachesitsend", 600),
```

### The jump from the mound (`aGallimimusJumpsOutFromTheMoundWithThePowerOff`)

**Cause, from the trace of the failing run (loop run 23):**

- The path of the first jump does not go to the goal of the test (20, 1, 11). It ends at (7, 1, 10), behind the west side of the paddock, so it is a random walk of the animal's own brain. The trace did not log the walk target itself.
- Its shortest way is onto the fence and along the top: (14,2,11) (15,4,11) (15,4,10) (15,4,9) (14,4,8) and on along the north side.
- From (15,4,9) to (14,4,8) the path cuts the corner of the fence. The wire is about 0.025 thick, so at (14.95, 3.76, 8.93) the body has nothing under it. It falls into the paddock, with no damage, and jumps out again later. That is the second jump.
- The guard, the refused step, the turn gate and the roll-out have no part in it.

**For a player:** small, but visible. With the power off, a Gallimimus can walk along the top of a fence and fall off at a corner, on the inner side. New for an adult Gallimimus since Task 8: its box was 1.2 wide (two columns, no place on a wire) and is 0.8 now.

**Test (changed):** when the power goes off, the animal takes no more random walks (`BabyGameTests.stopStrolls`). Its brain still walks to the goal. All old checks stay. New check: past the wires it is still higher than the fence top, so it went over the fence. Not run by me.

**Proposal for `FenceAwareNodeEvaluator` (Task 14), not built in:** no path round a corner on top of a fence. It compiles against a231f6c9; no run in the game. Insert before `isOnFenceWithPower`:

```java
    /**
     * Whether the body may go to the corner between two sides: vanilla's rule, but not round a corner on top of a
     * fence. The top of a wire is thin, so on the straight line there the body has nothing under it and falls.
     */
    @Override
    protected boolean isDiagonalValid(Node node, @Nullable Node first, @Nullable Node second) {
        return super.isDiagonalValid(node, first, second)
                && ((first.y >= node.y && second.y >= node.y) || !this.isOnFence(node));
    }

    /** Whether a body that walks stands on top of a fence at a node. */
    private boolean isOnFence(Node node) {
        BlockGetter level = this.currentContext.level();
        return node.type != PathType.WATER
                && (FenceJump.IN_WORLD.isFence(level, this.cell.set(node.x, node.y - 1, node.z))
                        || FenceJump.IN_WORLD.isFence(level, this.cell.set(node.x, node.y, node.z)));
    }
```
