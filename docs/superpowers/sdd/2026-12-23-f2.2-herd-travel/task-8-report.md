# Task 8: the movement box on the animal

**Status: fix round 1 is run by the coordinator:** all 1,729 required GameTests pass on Fabric, and all but one of 1,730 on NeoForge. Nothing of fix round 2 is compiled or run. I ran no Gradle, no compiler, no unit test and no GameTest (not allowed for a builder). I checked by reading, by text search, and by comparing the overrides of `Dinosaur`, `PartEntity` and `DinosaurPart` with the NeoForge-patched sources of 26.2.0.93 (access levels only). One clash was reported by the reviewer and is fixed: `Dinosaur.getHitbox()` is public.

## What changed

- **Two boxes.** `correctedBaseBox()` is the movement box (1.56 x 3.81, 0.67 x 1.53, 0.94 x 2.43, 0.80 x 2.39, 1.45 x 2.81, 2.37 x 5.74), with the eyes and the name tag at the F2.1 heights. `adultBodyBox()` is the F2.1 box. New on `Dinosaur`: `bodyBox()`, `bodyBoxInWorld()`, `spacingWidth()`, `bodySpine()`, `isCharging()` (set by `ChargeFlag.setForTest`). `adultBox()` is gone. Both size modes give the same boxes. `EntityInit.sized()` holds the movement boxes.
- **Step.** `MassRules.speciesStepHeight`; `GrowthPass.writeStepHeight`, also after a reload. Brachiosaurus 2.5, the others 1.0.
- **Hits (A5).** `DinosaurPart` slices fill the body box (adult Brachiosaurus 4, others 1). `PartEntity` passes on clicks and melee hits; projectiles, spins and clouds go through `BodyHits` (fix round 1). Not saved, no collision, no push, not drawn.
- **Body box readers.** Carcass, death experience, bite reach, reach of other mobs, draw distance, room to grow, eating reach, herd distances, joining, reverse against animals, calf distance, boats, roof test of a swim node, headroom of the climb-out.
- **With the coordinator's yes:** `PlacedEggEntity` (the room test takes `bodyBoxInWorld()`), `PresetCommand` (a part counts as its animal), `G/JumpGameTests` (two fixtures, below).

## Where I differ from the brief

1. `HerdDebugVisuals` 231 keeps `getBbWidth()`. The brief lists the file for `spacingWidth()`, but this line finds the middle of a path node; with 1.2 the dots of a Gallimimus lie half a block off its path.
2. The parts go in `Dinosaur.onRemoval`, not in `remove`: vanilla does not call `remove` when a chunk unloads.
3. The part type has `updateInterval(Integer.MAX_VALUE)`: the client puts each part at its animal, so no position packets.
4. `PartEntity.shouldRenderAtSqrDistance` is false. Else each part counts as a drawn entity in every frame, and `CullingClientGameTest.requireOneLess` fails. Result: F3 + B shows only the movement box, not the parts.
5. `Dinosaur.getHitbox` is overridden, so a zombie or a wolf still reaches the body.
6. `CalfFollow.isTooNear` compares body boxes, not only widths: with the parent on a ledge the heights count.
7. One GameTest more than the list: `aHitAtTheHeadPartIsAHitAtTheAnimal` (point 2 of A5 had none).

## For the owner of `GameTestInit` and `ModGameTestProvider` (Task 7)

`MovementBoxGameTests`; the key is the method name in lower case. The time limits are estimates.

| Method | Entry |
|---|---|
| eachAdultHasTheBoxAndEyeHeightOfTheTableInBothSizeModes | growthTest 20 |
| anAdultBrachiosaurusWalksThroughAGapThreeWideAndSixHigh | ownGrowthTest 400 |
| andFindsNoPathThroughAGapTwoWide | ownGrowthTest 200 |
| anAdultBrachiosaurusClimbsATwoBlockBank | ownGrowthTest 400 |
| anArrowAtEachPartOfABrachiosaurusHurtsIt | growthTest 60 |
| anArrowAtTheSideOfAGallimimusOutsideItsMovementBoxHurtsIt | growthTest 40 |
| aUseAtTheHeadPartReachesTheAnimal | growthTest 20 |
| aHitAtTheHeadPartIsAHitAtTheAnimal | growthTest 20 |
| aHalfGrownBrachiosaurusHasPartsOfItsOwnSizeAndAfterGrowthOfTheNewSize | growthTest 20 |
| afterSaveAndLoadTheAnimalHasItsPartsOnceAndNoPartIsInTheSave | growthTest 40 |
| aBrachiosaurusWithItsHeadInARoofTakesNoSuffocationDamage | growthTest 80 |
| aGallimimusWithItsEyesInStoneStillDoes | growthTest 60 |
| aGrowingTriceratopsBesideAFenceNeverOverlapsIt | growthTest 500 |
| aGallimimusUnderARoofBetweenItsBoxTopAndItsHeadStopsGrowingBeforeItsHeadTouches | growthTest 350 |
| aHalfGrownBrachiosaurusUnderARoofStopsGrowingAtTheSizeWhoseBodyBoxFitsUnderIt | growthTest 350 |
| aGallimimusHerdKeepsItsDistancesOfBeforeTheMovementBox | ownGrowthTest 600, and its key in CLOCK_ENVIRONMENTS (it sets the day time) |
| aSwimmingGallimimusOfSizeOnePointTwoGoesThroughABoatAndOneOfSizeOneDoesNot | growthTest 320 |

`HerdGameTests` (not my file):
- `scaleFollowsGrowthStage`: `checkUnscaled` compares with `animal.getType().getDimensions()`, which is the movement box now. Take `animal.correctedBaseBox()` in both modes, and correct the Javadoc (the box with the switch off is the same one).
- `memberNeverEntersLowGap`: the Javadoc says that the hitbox is 2.6 high and that the slab gap (2.5) is lower than it. It is 2.39 now, so collision no longer keeps a body out of the slab gap; only the clearance box (still 3.0) does. The assertion can stay.

`MoveMetrics.leastGap` (153) counts hitbox widths, so a gap between two Gallimimus reads 0.4 larger than between their bodies.

## Existing tests that changed

No test was removed, in unit tests or GameTests.
- Standing sizes read `bodyBox()` and keep their numbers.
- `LandPathGameTests`: step 2.5; the beam test has its beam at rows 9 and 10 (was 15 and 16) and now clears the upper one after a pass.
- `WaterGameTests`: eyes test with a Brachiosaurus; ceiling 6 high; lily pads 2 above the floor (3 is over the new step, so the test would prove nothing); the far-under-water Gallimimus starts at 11.599 (narrower box); the Dilophosaurus push test has a slab over one side at 0.228 blocks (a full block was out of reach of the lower box). `aStoneSlabOverTheWaterIsStillARoof` stays at 4 blocks: the float height reads the animal's height.
- The two comments of Task 1's review say 2.5. The 2-block bank of `ClimbOutGameTests` is still under the step.
- `JumpGameTests`, two fixtures, because the Velociraptor box is 1.53 high and was 2.1:
  - `aLedgeUnderALowRoofGivesNoLaunch`: roof `FLOOR_Y + 3`. The peak is 2.25 + 1.53 = 3.78. If the search ignores the roof, the animal launches and the count of 0 fails.
  - `aJumpEndsInTheTickInWhichTheBodyRisesIntoWater`: water `FLOOR_Y + 2`. If water does not end the jump, it is still jumping and at 1.48, not 1.075.
- Some helpers of `BabyGameTests`, `GrowthGameTests` and `WaterGameTests` are package-private now.

Unit tests: `MassRulesTest` has two new tests, `SpeciesPagesTest` expects 2.5, `DinosaurFieldsTest` has seven new rows.

## Readers of a size in J

- **Body box:** `Dinosaur` (experience, bite reach of itself and to a dinosaur, draw distance, `getHitbox`), `BodyRoom`, `CarcassEntity` (194), `FoodWay` (the animal), `Eat`, `EatFromMeatFeeder`, `EatCarcass`, `PlacedEggEntity` (room), `WaterNodes` (boxHeight, heightOf), `SwimTravel.isTooWideFor`, `ClimbOut` (headroom), `ReverseMove.entersAnimal`, `JoinGroup`, `CalfFollow`, `HerdSpacing`, `GroupManager`, `FollowFormation`, `HerdLeading`, `LeaderJourney`, `ChallengeGroupLeader`, `HerdDebugVisuals` (209).
- **Movement box, meets blocks or water:** `PathFollow`, `PathSearch`, `PathProbe`, `FenceAwareNodeEvaluator`, `JumpEdge`, `JumpFlight`, `LedgeSearch`, `BodyFit`, `ClimbOut` (reach, ground), `ReverseMove` (191, 257), `SwimTravel` (covers), `SwimEffort`, `WaterNodes` (columns, width), `BlockConnectableBase`, `GrowthPass` (step), `HerdDebugVisuals` (231), `Dinosaur` (`isInWall`, `getFluidInteractionBox`, `getPickRadius`).
- **Body box since fix round 1:** `NearbyDinosaurSensor` 74, `SoloHuntingBehaviour` 112, `LabHatchling` 184.
- **Left alone:** `CardModel` 239 and `EditPreview` (preview size); `BodyPush` (other mobs only); own boxes of carcass, egg and part; `StructureGuard`, `LargeGeneratorItem` (no animal). `DinosaurRenderer.getShadowRadius` reads no box.

## Client GameTests (FB), edited and not run

- `StillAnimalScene`: `awaitHeight` keeps `getBbHeight()`, the table has the movement heights. `GrowthClientGameTest`: 220 and 375 the same; `awaitStill` reads the body box, because the roof stops the body; the size mode "off" numbers are gone; the descriptions of the pictures are corrected.
- Body box: `AnimalScene` 335 to 364, `CullingClientGameTest` 90, `GallimimusHerdClientGameTest` 281 (it covers the crown now and after F2.4).
- Unchanged: `RaisedToAdultClientGameTest` (both sides read the same box), `AnimalScene.isHitboxInView`, `MotionClientGameTest` 379, `PlacedEggOpeningClientGameTest` 268 and 276, `ClientGameTestScreenshots` 129. `PlayerInput.useOnEntity` and `SyringeScene.use` wait until the crosshair is on the entity itself; they are used on no living dinosaur today, and on one they can time out, because the crosshair can meet the part.

## For F2.4 (`DinosaurRenderer`, not touched, no workaround elsewhere)

Until then a custom name does not show when the crosshair meets a part (always on a Gallimimus), and the crown stands on the movement box (5.74 instead of 12.43 on a Brachiosaurus). Both are decided in the renderer; I know no clean way to keep them without it. The lines are not compiled.

```java
    /** The crosshair can meet a part of the body first: aiming at it is aiming at the animal. */
    @Override
    public boolean shouldShowName(Dinosaur animal, double distanceToCameraSq) {
        if (super.shouldShowName(animal, distanceToCameraSq)) {
            return true;
        }
        Minecraft client = Minecraft.getInstance();
        return animal.hasCustomName()
                && this.entityRenderDispatcher.crosshairPickEntity instanceof DinosaurPart part
                && part.getParent() == animal
                && !client.gui.hud.isHidden()
                && client.player != null
                && !animal.isInvisibleTo(client.player);
    }
```
(It skips the name rules of teams, which GeckoLib tests after its crosshair test.)

```java
    private static final DataTicket<Float> BODY_HEIGHT = DataTicket.create("projectnublar_dinosaur_body_height", Float.class);
    // in addRenderData:
    renderState.addGeckolibData(BODY_HEIGHT, animatable.bodyBox().height());
    // line 406, instead of renderState.boundingBoxHeight:
    poseStack.translate(0.0F, renderState.getGeckolibData(BODY_HEIGHT) + CROWN_GAP + CROWN_SIZE / 2F, 0.0F);
```

## Costs

- **Parts:** one more entity for each animal, four for an adult Brachiosaurus: 12, 20, 50 and 100 more at 12, 20, 50 and 100 animals (48, 80, 200, 400 for Brachiosaurus). Linear, average = worst case. Each tick: one place compare and, when the animal moved, one `setPos` per part on each side. No position packets, no frame time, nothing saved. A new viewer gets one add packet and one data packet per part. Not measured.
- **`spacingBoxWidth`:** one small `ClearanceBox` per call until Task 18. **Calf rule:** some small objects per tick for each calf that follows. **`JoinGroup`, `ReverseMove`:** one box more for each animal found.

## Guesses

`HerdSpacing.BODY_BESIDE_HITBOX` 0.5 (a search margin; the need is 0.2 for an adult Gallimimus, 0.34 at size 1.72). The time limits in the table above.

## Known limits

- (The two lines about arrows, potions, spears, skulls and bullets are built now: see "Fix round 1".)
- The full-attack mark at the crosshair and the F3 target name the part.
- Flames, hearts and potion particles follow the movement box, so they are lower on a Brachiosaurus.
- A Gallimimus of size 1.15 to 1.72 is not pushed by a boat in the boat's own tick.

## Open

- Everything above needs the compile, the unit tests, the GameTests on both loaders and the client scenes of Task 30.
- Plan text to correct: deviations 1 to 4, and the two files and `JumpGameTests` that were added to the list of Task 8.

## Fix round 1

**Compiled and run by the coordinator after the hand-back** (see the status). I checked by reading the code against the vanilla and the NeoForge-patched sources. The generated files need a new datagen run for the 15 new tests and the changed entry.

### Still open

1. **(Accepted by the coordinator.) A splash potion that breaks beside a neck, not on it** (on a wall or a tower next to it), reaches an animal only within its reach of the movement box: 4 blocks to the side, 2 up and down. In F2.1 the neck counted. Vanilla asks nobody there, so it needs a mixin in `ThrownSplashPotion`, or a game event listener on each dinosaur that looks at each landing projectile. I built neither. My proposal: accept it, or the listener. A potion that breaks **on** the neck, and any cloud that lies at the neck, work in full.
2. **`NearbyDinosaurSensor` has no test.** No code in the mod makes this sensor, so the changed line does nothing in play, and a GameTest that made it would add the package pair `gametest` to `ai.sensor`, which `ArchitectureTest` refuses.
3. **Two sensors of SmartBrainLib** (`NearestItemSensor`, `NearbyLivingEntitySensor`) read the entity's own box in library code, so they now look from the movement box. For a Brachiosaurus that is 6.7 blocks less up. Nobody named them; I changed nothing.
4. **Evoker fangs, lightning and blasts** find the animal by its movement box. Not built, by the coordinator's word: for the hand-back.
   - Fangs beside a Gallimimus miss a strip of 0.2 blocks at each flank.
   - A blast measures on that box how much of the animal is behind cover, so both its **damage** and its push change there: a neck over a wall no longer counts.
5. **A mob** that hits only a part with a spear does damage with no push. Not built, by the coordinator's word: for the hand-back. A mob aims at the eyes. For a **Velociraptor** they are at 1.785, over its movement box of 1.53, so there a mob's spear normally meets the part alone. For the other species but the Brachiosaurus and the Dilophosaurus the eyes are inside the box.
6. The hook of a fishing rod holds the animal itself now, so it hangs at 0.8 of the movement box (4.6 blocks on a Brachiosaurus, F2.1: 9.9). The pull is the one of F2.1.
7. A spectator who clicks a part: built in fix round 2.

### The three failed GameTests

| Test | Cause | Change |
|---|---|---|
| `summoneddinosaurtakesspeciesstats` | Suffocation. Vanilla's barrier roof is 4 blocks over the floor, and the rule of the plan looks 0.85 x 5.74 = 4.88 blocks up | The coordinator's ruling: the rule and the test stay, the entry has an open sky |
| `aherdmemberwadesthroughlilypadsandisnotstopped` | Code bug, also in F2.1 for animals narrower than a block: vanilla's `tryJumpOn` tests the room over such a body itself, and there each lily pad is a wall. The Gallimimus is 0.8 wide now | `WaterNodes.view` gives vanilla a view of the blocks in which a cover on water stops no body. Used only by a search that met water |
| `aSwimmingGallimimus...` (the boat test) | My test read the last gap, and vanilla's boat pushes back an animal that comes within 0.2 blocks | The test reads the nearest gap of the swim, as the Dilophosaurus test does. The rule of F2.1 is the same: it comes to the boat and never into it |

### The findings of the review

- **One way for all projectiles.** A part answers `deflection(projectile)`: it hands the projectile to its animal with vanilla's `Projectile.hitTargetOrDeflectSelf`. So vanilla does the whole hit at the animal: arrow, trident, wither skull, shulker bullet, potion, hook, and projectiles of other mods. During that call the animal has its body box, so a potion that breaks at a neck has its F2.1 strength. It needs one line in `projectnublar.accesswidener` and one in `accesstransformer.cfg` (allowed). The copies of vanilla's arrow code in `PartEntity` are gone.
- **1, piercing arrow.** `Dinosaur.deflection` lets each arrow hit the animal once. A piercing arrow spends one hit per animal, waits one tick at its side and flies on. An arrow that does no damage turns round once.
- **2, potions.** Splash: above. Lingering: vanilla's cloud looks for living entities only, so in each fifth tick of a cloud that lies in the body box and not in the movement box, the animal lets the cloud look once more with its body box. The cloud keeps its own list, so nobody gets it twice.
- **2, spear.** The charge is worked out again from the public values of the spear and done at the animal: damage, push, wear, once in 10 ticks. The jab counts once in both orders of box and part (before, only when the box came first).
- **2, riptide.** Once a tick the server looks whether a spinning player met the body box outside the movement box. The spin hits once and the player bounces off.
- **3, readers.** The three lines read `bodyBoxInWorld()`.
- **4, growth.** `GrowthPass.findPlace` searches farther by the difference of the two widths, so a Gallimimus at a wall steps aside and grows. The others have one width and change nothing.
- The comment in `GallimimusEntity` is corrected.

### New tests (all required)

Each is written to fail without its fix. In `MovementBoxGameTests`:

| Method | Entry |
|---|---|
| anAnimalWhoseChunkUnloadsTakesItsPartsWithIt | growthTest 20 |
| aGallimimusThatTouchesAWallStepsAsideAndGrows | growthTest 40 |
| aBoatOnLandTakesNoGallimimusWithAWiderBody | growthTest 20 |

In the new `BodyHitGameTests`:

| Method | Entry |
|---|---|
| aPiercingBoltHurtsTwoAnimalsInALineAndNotTheThird | growthTest 40 |
| anArrowThatDoesNoDamageFallsInFrontOfTheAnimal | growthTest 40 |
| aWitherSkullAndAShulkerBulletAtANeckGiveTheirEffects | growthTest 40 |
| aSplashPotionThatBreaksAtANeckWorksInFull | growthTest 20 |
| aLingeringPotionThatBreaksAtANeckReachesTheAnimal | growthTest 60 |
| aFishingHookAtANeckHoldsTheAnimal | growthTest 20 |
| aSpearChargeAtAPartPushesTheAnimalAndWearsTheSpearOnce | growthTest 20 |
| aSpearJabCountsOnceForTheAnimalAndItsPart | growthTest 20 |
| aSpinWithRiptideIntoANeckHitsOnceAndBouncesOff | growthTest 20 |
| aZombieReachesTheBodyAndNotOnlyTheMovementBox | growthTest 20 |
| aLabHatchlingSeesAnAdultFromItsBodyBox | growthTest 80 |
| aHungryVelociraptorWithMeatInReachOfItsBodyStartsNoHunt | ownGrowthTest 120, in CLOCK_ENVIRONMENTS |

They are in `GameTestInit` and `ModGameTestProvider`. The fishing hook test is new because the hook goes another way now.

### Files of this round

- New: `E/BodyHits.java`, `G/BodyHitGameTests.java`.
- Changed: `E/Dinosaur`, `E/DinosaurPart`, `E/PartEntity`, `E/WaterNodes`, `E/GrowthPass`, `E/LabHatchling`, `E/ai/sensor/NearbyDinosaurSensor`, `E/ai/behavior/need/SoloHuntingBehaviour`, `E/omnivore/GallimimusEntity` (comment), `G/MovementBoxGameTests`, `G/GameTestInit`, `ModGameTestProvider`, the two access files, `DinosaurFieldsTest` (one row changed).

### Costs of this round

Per animal and server tick: one compare per player in the world, and every fifth tick one look for clouds in the body box (a new, mostly empty list). At 12, 20, 50 and 100 animals that is 2.4, 4, 10 and 20 looks per tick on average. When all animals came in the same tick, all looks fall into one tick: 100 at 100 animals. Not measured.

## Fix round 2

**Not compiled and not run.** It needs a datagen run for three new tests.

### The NeoForge failure

NeoForge replaces one line in vanilla's `FishingHook.checkCollision`: the hook calls `onHit` itself and not `hitTargetOrDeflectSelf`, so it never asks the part. I compared every class of `net.minecraft.world.entity.projectile` in the patched sources of 26.2.0.93 with vanilla. **The hook is the only one.** Arrows, tridents, thrown items, potions, fireballs, skulls, wind charges, shulker bullets, llama spit and rockets still go through `hitTargetOrDeflectSelf`; NeoForge only puts its impact event before it.

Fix: `BodyHits.tick` looks at the hook of each player. When it holds a part of the animal, it gets the animal, by the same vanilla method. So on NeoForge the hook holds the part for at most one tick, and a rod that is pulled in exactly in that tick does not pull. The test now also reels in and checks the pull. Its player has to be in the level for the look, so it is a server player.

### The three findings

| Finding | Fix | Test (growthTest) |
|---|---|---|
| 8, a spear held against a running animal | `PartEntity.getKnownSpeed` gives the parent's | `aSpearHeldAgainstARunningVelociraptorHurtsItAtItsHead` 20: the player stands, the animal comes with 7.5 blocks per second, the spear has the speeds of a real iron one. Only its 12 ticks of wait are taken out |
| 9, a spectator's click | `BodyHits.tick` gives his camera the animal | `aSpectatorWhoClicksAPartLooksThroughTheAnimal` 20: also that another animal leaves the camera alone. The test player only keeps his camera; vanilla's own move of the player is not in the test |
| 10, lily pads over a wading Brachiosaurus | `SwimTravel.breakCovers` compares with the top of the body box | `aBrachiosaurusInSixDeepWaterBreaksTheLilyPadsOverItsBack` 500, in `WaterGameTests`: 6 blocks deep, with a rise of one block that it cannot step up while the pads are there |

### Files of this round

`E/BodyHits`, `E/PartEntity`, `E/SwimTravel`, `G/BodyHitGameTests`, `G/WaterGameTests`, `G/GameTestInit`, `ModGameTestProvider`.

Cost: three compares per player and animal in each tick instead of one.
