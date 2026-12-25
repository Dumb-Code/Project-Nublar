# Task 9 report: one block filter, and the leaf rule in the shape of a leaf block

Status: built, not yet seen in a game. What it is made to do: dinosaurs walk through leaves, plan their way through them, do not hop in low leaves, and see through leaves but less far (fix round 1). Pigs, cows and zombies behave as before.

Checked without Gradle: the whole common tree of the worktree compiles with javac 25 against vanilla (with a scratch copy of `GameTestInit` that holds my lines); my common files, the NeoForge mixin and `ModTagProvider` also compile against the NeoForge-patched jar, the Fabric mixin against vanilla. `BlockFilterTest` (15 tests), `WaterNodesTest`, `WaterProbeTest`, `StepRuleTest`, `JumpEdgeTest` pass (93). Of 1,634 unit tests of `entity` and `api`, run with my change alone, 3 failed (`DinoActivityTest`, `SpeciesPalettesTest`, `BiomeGroupTest`): my scratch run has no test resources and no `settings.gradle` above it, and the same 3 fail there without my change. `ArchitectureTest` passes with an unchanged copy of the store. **Not run: every GameTest, and the mixin inside a real game.**

## What changed

- `E/BlockFilter.java`: the filter. `BlockFilter.OfAnimal` keeps it for one animal and makes it again on a data reload, a change of run or charge, `forget()` (growth step), and every 20 ticks for the game rule. Six shared filter objects, so no allocation. A breaker passes leaves outside the tag `dinosaur_breakable_leaves` (`PASS`, not `BREAK`).
- `E/LeafShapes.java`: `shapeFor` for the mixins, `isNeedlessHop` for `setJumping`, `hasLineOfSight`, and the switch and the count for tests.
- `LeavesBlockMixin` on both loaders, the two JSON files, both `package-info.java` of the mixins.
- `S/BlockReads.java`: `shape`, `groundTop` (ONE cell, NaN for none), `isFullBlock`, `isFreeFor` (vanilla's block sweep `BlockCollisions` with the filter, plus the entity and border tests; never `noCollision`), and a filter argument for `fullSupport`, `touchesHazard`, `touchesHazardInWater`. `stopsStep`, `hasGap`, `areApart` moved here from the evaluator, because Task 10 (`BodyGuard`) needs them and `S` may not name `P`. `hitsOnlyCovers` is gone: nobody calls it.
- Readers with the filter: `NodeSupport`, `FenceAwareNodeEvaluator` (also a new override of vanilla's `getFloorLevel`, which took a leaf for a floor), `JumpEdge` (`Jumper.filter`), `WaterNodes`, `WaterProbe`, `ReverseMove`, `LedgeSearch`, `SwimEffort`, `SwimTravel`, `FoodWay`.
- `ThinCover.mayBreakBlocks`: the one read of `mob_griefing` for covers and for the filter.
- Tags `charge_breakable` and `dinosaur_breakable_leaves` in `TagInit` and `ModTagProvider`.

## To know (a reviewer or the lead may ask)

1. **`BlockReads.shapeOfState` still reads the shape with no context, for `WaterProbe` only**, after it asked the filter. The task text says "never through the reader with no context". With a context an electric wire over the water has a shape, so it is a roof for the probe, and `WaterMotion` (the case `ROOFED`) lowers a swimmer under a roof: it would dive below the wire and leave its pen (F2.1: `noSwimmerPassesALowSecurityFenceAtTheBank`, `noSwimmerLeavesAPen...`). So the leaf rule holds there and F2.1 stays as it is.
2. **The hop rule reads "the ground ahead does not rise" as "not higher than the animal steps"** (`getWantedY() - getY() <= maxUpStep()`). Such a rise needs no jump, and the height of a wanted place is rounded, so a test for exactly level ground would hop again.
3. (Gone with fix round 1: an animal whose eyes are inside a leaf block was blind.)
4. **Leaves shield a dinosaur no more from an explosion**: vanilla measures the shield with the animal as context (`ServerExplosion.getSeenPercent`). Other animals are shielded as before. F2.6 owns blasts.
5. `JumpEdge.topOf` has no form without a filter: only the evaluator and `JumpEdge` call it. All forms that other files call are kept.
6. Readers that took the cached shape before (`fullSupport`, `isStepBelow`, `getFloorLevel`, `LedgeSearch`, `SwimEffort`) now also see the shape of a wire. In each of them a fence or hazard test closes a wire anyway.

**Client.** `LivingEntity.aiStep` calls `travel` only when `canSimulateMovement()` and `isEffectiveAi()`. On a client `canSimulateMovement()` is `isLocalClientAuthoritative()`, true only with a local player as the controlling passenger. No dinosaur has one, and `Dinosaur` overrides none of these. So a client never collides a dinosaur with leaves and needs no synced value. If a client asks all the same, its fallback record gives PASS.

## Hooks of Task 11 (all are in the worktree already)

`Dinosaur`: `blockFilter()`, `forget()` in `onGrowthStep`, `setJumping`, `hasLineOfSight`. `PathFollow`: the filter in `isStraightWayFree`, `rollsIntoDanger`, and `body.filter()` for `JumpEdge.isWayFree` in `startJump`. `HerdMoveControl`: after `super.tick()` an operation JUMPING with `LeafShapes.isNeedlessHop` goes back to WAIT; without it an animal in leaves turns only in every second tick. `DinosaurFieldsTest` needs the field `blockFilter` (not saved).

## Lines for `GameTestInit` (in; the six of fix round 1 replace the line of `aDinosaurDoesNotSeeThroughLeaves`)

```java
TEST_FUNCTIONS.register("agallimimuswalksthroughaleafwallandfindsapaththroughit",
        () -> LeafGameTests::aGallimimusWalksThroughALeafWallAndFindsAPathThroughIt);
TEST_FUNCTIONS.register("apigdoesneither",
        () -> LeafGameTests::aPigDoesNeither);
TEST_FUNCTIONS.register("agallimimuswalksunderathreehighcanopy",
        () -> LeafGameTests::aGallimimusWalksUnderAThreeHighCanopy);
TEST_FUNCTIONS.register("agallimimuswalkstenblocksthroughfloorlevelleavesanditsheightneverrises",
        () -> LeafGameTests::aGallimimusWalksTenBlocksThroughFloorLevelLeavesAndItsHeightNeverRises);
TEST_FUNCTIONS.register("thesameanimalstillclimbsafullblock",
        () -> LeafGameTests::theSameAnimalStillClimbsAFullBlock);
TEST_FUNCTIONS.register("apigstilljumpsataleafblock",
        () -> LeafGameTests::aPigStillJumpsAtALeafBlock);
TEST_FUNCTIONS.register("agallimimusjumpsafenceunderleaves",
        () -> LeafGameTests::aGallimimusJumpsAFenceUnderLeaves);
TEST_FUNCTIONS.register("aspecieswiththesolidmodeisstoppedbyleaves",
        () -> LeafGameTests::aSpeciesWithTheSolidModeIsStoppedByLeaves);
TEST_FUNCTIONS.register("withmobgriefingoffabreakerstillpassesleaves",
        () -> LeafGameTests::withMobGriefingOffABreakerStillPassesLeaves);
TEST_FUNCTIONS.register("magmaunderleavesisahazardforananimalthatgoesthroughthem",
        () -> LeafGameTests::magmaUnderLeavesIsAHazardForAnAnimalThatGoesThroughThem);
TEST_FUNCTIONS.register("withtheruleonandoffacowandazombiegetthesamepathnodesandbotharrive",
        () -> LeafGameTests::withTheRuleOnAndOffACowAndAZombieGetTheSamePathNodesAndBothArrive);
TEST_FUNCTIONS.register("anexplosionbesideleavesrunsnodinosaurbranch",
        () -> LeafGameTests::anExplosionBesideLeavesRunsNoDinosaurBranch);
TEST_FUNCTIONS.register("adinosaurseesthroughleavesandazombiedoesnot",
        () -> LeafGameTests::aDinosaurSeesThroughLeavesAndAZombieDoesNot);
TEST_FUNCTIONS.register("leavesthatuseupthesightrangehidetheprey",
        () -> LeafGameTests::leavesThatUseUpTheSightRangeHideThePrey);
TEST_FUNCTIONS.register("astonebehindleaveshidestheprey",
        () -> LeafGameTests::aStoneBehindLeavesHidesThePrey);
TEST_FUNCTIONS.register("ahungryvelociraptorhuntsacowbehindabush",
        () -> LeafGameTests::aHungryVelociraptorHuntsACowBehindABush);
TEST_FUNCTIONS.register("atyrannosaurusunderanoakbitesaplayertwoblocksaway",
        () -> LeafGameTests::aTyrannosaurusUnderAnOakBitesAPlayerTwoBlocksAway);
TEST_FUNCTIONS.register("avelociraptorreachesacowinlowleaves",
        () -> LeafGameTests::aVelociraptorReachesACowInLowLeaves);
TEST_FUNCTIONS.register("agallimimuseatsatafeederbehindaleaf",
        () -> LeafGameTests::aGallimimusEatsAtAFeederBehindALeaf);
```

## Lines for `ModGameTestProvider` (in; the same six)

```java
// The leaf rule (F2.2), registered by GameTestInit.
ownGrowthTest("agallimimuswalksthroughaleafwallandfindsapaththroughit", 400),
ownGrowthTest("apigdoesneither", 200),
ownGrowthTest("agallimimuswalksunderathreehighcanopy", 400),
ownGrowthTest("agallimimuswalkstenblocksthroughfloorlevelleavesanditsheightneverrises", 400),
ownGrowthTest("thesameanimalstillclimbsafullblock", 400),
ownGrowthTest("apigstilljumpsataleafblock", 400),
ownGrowthTest("agallimimusjumpsafenceunderleaves", 400),
ownGrowthTest("aspecieswiththesolidmodeisstoppedbyleaves", 200),
ownGrowthTest("withmobgriefingoffabreakerstillpassesleaves", 400),
growthTest("magmaunderleavesisahazardforananimalthatgoesthroughthem", 20),
ownGrowthTest("withtheruleonandoffacowandazombiegetthesamepathnodesandbotharrive", 1000),
ownGrowthTest("anexplosionbesideleavesrunsnodinosaurbranch", 40),
ownGrowthTest("adinosaurseesthroughleavesandazombiedoesnot", 40),
ownGrowthTest("leavesthatuseupthesightrangehidetheprey", 40),
ownGrowthTest("astonebehindleaveshidestheprey", 40),
ownGrowthTest("ahungryvelociraptorhuntsacowbehindabush", 600),
ownGrowthTest("atyrannosaurusunderanoakbitesaplayertwoblocksaway", 300),
ownGrowthTest("avelociraptorreachesacowinlowleaves", 600),
ownGrowthTest("agallimimuseatsatafeederbehindaleaf", 600),
```

Six keys in three sets, or the tests fail:
- `SPECIES_RECORD_ENVIRONMENTS`: `environment("aspecieswiththesolidmodeisstoppedbyleaves")`
- `NO_GRIEFING_ENVIRONMENTS`: `environment("withmobgriefingoffabreakerstillpassesleaves")`
- `CLOCK_ENVIRONMENTS`: `environment("agallimimuseatsatafeederbehindaleaf")`, `environment("ahungryvelociraptorhuntsacowbehindabush")`, `environment("atyrannosaurusunderanoakbitesaplayertwoblocksaway")`, `environment("avelociraptorreachesacowinlowleaves")`

Two tests are more than the task lists: the fence under leaves (the rule for `JumpEdge` had no test) and the magma under leaves (the rule for `touchesHazard`; a unit test cannot ask it, because it reads the mod's fence blocks).

## For the controller

- `:neoforge:runData` writes `tags/block/charge_breakable.json`, `tags/block/dinosaur_breakable_leaves.json`, the test instances and environments.
- New unit test class `BlockFilterTest`. No unit test removed. The files that the format check covers went through google-java-format 2.0.0 (AOSP) in my scratch folder; `spotlessApply` still has the last word.
- No language line, no config key, no saved key, no synced data.

## Guesses

`RULE_TICKS` = 20 is the "once per second" of the task. The time limits of the GameTests above, and 120 ticks for an animal that goes straight at a wall of leaves. No other new number.

## Cost

- **Leaf block:** two type tests for each other animal. For a dinosaur one look at its kept filter. No other block pays.
- **`blockFilter()`:** a few field reads and one compare; for the three breakers also `isRunning()` (one attribute read). Made again at most twice per tick for a running breaker (its run shows only after its move), and once per 20 ticks for the others. Linear: 12, 20, 50 and 100 animals cost 12, 20, 50 and 100 times one animal, average and worst case, and nothing depends on the herd.
- **A path search:** the same number of block reads as before in `typeOf`, one type test more per read. The room tests of the search make one block sweep where a hit made two before.

## Changes for the plan and the backlog

- The effect 4 above as a note for F2.6.
- Nothing else open.

After the hand-back (words only, asked by the builder of Task 10): the class Javadoc and the comment of the field `probe` in `FenceAwareNodeEvaluator`, and the Javadoc of `WaterNodes.Body.of`, now say that the box test runs for every dinosaur with its own movement box. Both files compile with plain javac; no code line changed.

## Fix round 1 (reviews/task-9.md, and the lead's answer on sight)

The whole common tree of the worktree compiles in my scratch folder, with the real `GameTestInit`. `LeafShapes`, the navigation, the evaluator, `LeafGameTests` and `ModGameTestProvider` compile against the NeoForge-patched jar. 97 unit tests of the same six classes pass; 4 of them are new, in `BlockFilterTest`, for the look. `ArchitectureTest` passes, store unchanged. **No GameTest was run.**

1. **Finding 1, right, fixed.** `FenceAwareNodeEvaluator.addJumpsTo` gives `this.filter` to `JumpEdge.isWayFree`. The test is `aGallimimusJumpsAFenceUnderLeaves`.
2. **Finding 3, right, fixed.** `FenceAwareNavigation.createPath(BlockPos, int)` keeps a goal whose block reads as air for the animal. A goal in a solid block UNDER leaves goes up to the first leaf and not over it: the same vanilla method lifts it too, for example prey on a slab or a dirt path in leaves. Test: `aVelociraptorReachesACowInLowLeaves`.
   - Other callers in vanilla: `createPath(Entity, int)`, `createPath(x, y, z, int)`, `moveTo` and `recomputePath` all come through this method, so they are fixed with it. `createPath(Set, int)`, `createPath(Stream, int)` and `createPath(BlockPos, int, int)` move no goal.
   - Not changed: a goal in the AIR over leaves stays on top of them, as in vanilla. So a player who stands on a tree counts as out of reach. `LandRandomPos`, which only `SoloHuntRoamBehaviour` uses in the mod, can give such a place on top of a bush: no path gets there, and the walk ends at the nearest place.
   - The Javadoc link to `TurnBrake` does not stand in this file any more.
3. **Finding 2, by the lead's answer.** `LeafShapes.Look`: no leaf block stops the look of a dinosaur, of any species. Each one on the line takes `LEAF_SIGHT_BLOCKS` = 3 blocks (a guess) from its `FOLLOW_RANGE`; the distance is measured from eye to eye. A line with no leaf has no such limit. All other blocks are asked with the animal, as before F2.2; my first version asked with no animal.
   - **A difference from the words of the order:** the leaves are counted in the same walk along the line, and not in a second walk after it. A second walk would double the cost of each free look, the most common one. The count ends at the first other block or when the range is used up.
   - **Cost of one look:** vanilla's walk (one block read per block that the line crosses), one type test more per block, one attribute read, and no allocation per block. A look at leaves goes on now where it ended at the first one before.
   - **How often:** at most once per target and tick (`Sensing` keeps the answer). A hunter with a target: one per tick. An animal that looks for prey: once per scan (20 ticks) for each animal in its range that its rule allows. As before.
4. **Finding 4 (note).** The hop rule leaves out waterlogged leaves: the move control may stay in JUMPING there, so an animal that wades through them can turn only in every second tick. By the review no hop shows. Not changed.

**Tests that held the old sight rule:** only `aDinosaurDoesNotSeeThroughLeaves`. It is now `aDinosaurSeesThroughLeavesAndAZombieDoesNot`. Its check that the body fits into the leaves went out: the walks through leaves have it.

**Lines put in by me, by the controller's word:** six in `GameTestInit`, six and three keys of `CLOCK_ENVIRONMENTS` in `ModGameTestProvider` (the old line is out), and the Javadoc of `Dinosaur.hasLineOfSight`. `:neoforge:runData` must run again: one test instance goes, six come.

**For the plan:** the name of the renamed test and the five new ones (Step 1), and `P/FenceAwareNavigation.java` in the file list of Task 9.

## Fix round 2 (two GameTests that failed in the run of group 2)

Both faults were in the tests; only `LeafGameTests.java` changed. The common tree compiles in my scratch folder. **The two tests have not run again.**

1. `withTheRuleOnAndOffACowAndAZombieGetTheSamePathNodesAndBothArrive`: the fixture, not the leaf rule. The goal of the zombie was the closed door. A closed door is solid for vanilla (`isSolid()` asked with the real block: true for both halves), so `GroundPathNavigation` moves the goal on top of the door, 3 steps from the nearest place, and the zombie had a reach of 1. The leaf rule gives a zombie vanilla's shape: `shapeFor` returns null for each asker that is no dinosaur. The goal is now the block before the door, with a reach of 0. The run ended here, so the later checks of this test have never run.
2. `aVelociraptorReachesACowInLowLeaves`: vanilla's `relativePos` gave x and z with the wrong sign. The test compares places in the world now. The height in the message, 1, was the right one, so the goal stays in the leaves as built. The hunt after this check has never run.
