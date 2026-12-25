# Review of Task 8: the movement box on the animal (round 1)

Reviewed: the uncommitted diff and the new files of the task. Short names as in the brief (`E`, `S`, `G`, `J`, `P`). Vanilla lines are from `vanilla-26.2-1-sources.jar`.

Verdict: three MUST FIX. The two boxes, the step, the carcass, the water, the save and the life of the parts are built as written. No compile error.

What I ran, in my scratch folder, with plain `javac` and JUnit (no Gradle, no GameTest):
- `common` against vanilla: 0 errors. `common` + `neoforge` against the patched NeoForge classes: 0 errors. The unit tests compile.
- `fabric`: no error in the five changed client tests. My class path has no class tweakers, so other files of `fabric` were not judged.
- `MassRulesTest`, `SpeciesPagesTest`, `DinosaurFieldsTest`, `ShippedSpeciesFilesTest`: 57 of 57 pass. The cycle rule of `ArchitectureTest` passes with the stored state unchanged: no new package pair.

## Findings

### 1. MUST FIX: a piercing arrow counts one dinosaur as two or more targets
`E/Dinosaur.java` 3461 to 3481, `E/PartEntity.java` 331 to 345. The report has it as a known limit.

In game: a crossbow bolt with Piercing I went through a dinosaur and hit the next one in F2.1. Now it stops after the first. Piercing IV reaches about half as many.

How it fails: the box of the animal and the part round it are two entities, and a flank shot meets both. Vanilla puts each id into `piercingIgnoreEntityIds` before it asks for the damage, and discards the arrow when the set holds `pierce level + 1` ids (`AbstractArrow.java` 438). `isPiercedBy` answers true for the second box, so it stops the bounce and the second damage, but the place is spent. This is every flank shot at every species, not only the neck. A5: "today's box stays the size that is hit and clicked, all of it".

It can be built. Vanilla asks `entity.deflection(projectile)` before `onHit` (`Projectile.java` 233). When the animal and its parts answer an own deflection that does nothing for an arrow that hit this animal before, `onHitEntity` does not run and no place is spent. The arrow then ends its move of this tick there and flies on in the next one (`AbstractArrow.java` 294). It needs a test: one Piercing I bolt through two animals in a line hurts both.

### 2. MUST FIX (build it, or ask the lead): hits at the old box that lost their effect
A5 has no exception, and the task says "Each passes a hit and a use to its animal". The plan says that such a line goes to the lead as a question. The report has these lines under "Known limits" only.

- **Splash potion at the neck: unmet.** `ThrownSplashPotion.java` 46 to 47 looks for living entities 2 blocks above and below the break. The box of a Brachiosaurus ends at 5.74, so a potion that breaks on its neck above about 7.7 blocks does nothing. In F2.1 it had its full effect. A lingering potion is the same (its cloud lies at the neck); the report does not name it.
- **Charge of a spear at a part: unmet in part.** The damage comes through. The knockback, the wear of the spear and the speed of the animal in the damage do not (`PartEntity.java` 302 returns false, and vanilla goes on with the part). It is the flank of a Gallimimus and each neck. All numbers are public: the record `KineticWeapon` with its conditions, and `getMotion`. So the part can do the stab at its animal, as it does for the jab.
- **Wither skull and shulker bullet: unmet.** Vanilla gives Wither and Levitation only to a `LivingEntity` (`WitherSkull.java` 76, `ShulkerBullet.java` 291). A part lies round each Gallimimus, so a skull that hits one never gives Wither. `PartEntity.hurtServer` gives the arrow effects already; these two are the same step.
- **Riptide spin into a neck: unmet, and not in the report.** `LivingEntity.checkAutoSpinAttack` (3229) hits a `LivingEntity` only.

The other lines of "Known limits":

| Limit | Unmet line of A5? |
| --- | --- |
| A piercing arrow counts the box and the parts | Yes: finding 1 |
| The full-attack mark at the crosshair and the F3 target name the part | No: no hit and no click is lost. A player can see it (the mark never comes at a Gallimimus), so the lead must hear it |
| Flames, hearts and potion particles follow the movement box | No: the task does not name them. Visible on a Brachiosaurus, so the lead must hear it |
| A Gallimimus of size 1.15 to 1.72 is not pushed by a boat in the boat's own tick | No: the two boat rules hold (it goes through in the water, and no boat picks it up). The animal's own tick still pushes the boat |
| Custom name and crown | Decided by the lead (F2.4) |

### 3. MUST FIX (three lines, or a ruling): three readers have the movement box, and the rule says the body box
Unmet line: "Only collision, land paths and the step read the movement box. Every other reader of a size keeps the body box." The report lists them as "left alone".
- `E/ai/sensor/NearbyDinosaurSensor.java` 74
- `E/ai/behavior/need/SoloHuntingBehaviour.java` 112
- `E/LabHatchling.java` 184

The effect: a Gallimimus looks 0.2 blocks less far to each side, and a Brachiosaurus 6.7 blocks less high. Small, but the same search in `EatCarcass` 289 was changed. `bodyBoxInWorld()` fits in each place. The files are not in the task's list, so the controller must allow them.

### 4. NOTE (ruling): a Gallimimus that touches a wall stops growing until it moves away
`E/GrowthPass.java` 389 to 403. The rule is built as written (`BodyRoom` takes `adultBodyBox()`), but the plan's conclusion "no guarantee of growth ... gets weaker" does not hold for this species. Its movement box touches the wall, so its body box is up to 0.2 blocks inside the wall. The room test fails, and `findPlace` looks only as far as the growth of this step (about 0.02 blocks), so it finds nothing. In F2.1 the same animal stepped aside and grew. It catches up when it walks away, so play hardly shows it. `aGrowingTriceratopsBesideAFenceNeverOverlapsIt` cannot see it: the two boxes of a Triceratops have one width. A fix: add the overhang (body width minus movement width) to `wider`, and test it with a Gallimimus.

### 5. NOTE (Task 3's file): one sentence on tight ground does not hold exactly
"No tight-ground answer changes, also not for the Gallimimus". The threshold is 3.45 as before, but `S/TightGround.java` 72 measures the side room with the clearance box of the movement box (1.0 wide, was 1.25). So a Gallimimus that stands 4.0 to 4.125 blocks from the farther wall now reads open and read tight in F2.1. All other places read the same. Task 18 changes it anyway.

### 6. NOTE: rules with no test
Removing one of these breaks no test:
- `canRide` (`Dinosaur.java` 1490): the two boats of the test are full of pigs, so no boat tries to take an animal.
- `getHitbox` (2425): the reach of a zombie or a wolf at the body.
- The spear code of `PartEntity` (298 to 325).
- A chunk unload. The save test calls `discard()`, which goes through `remove`; the builder moved the clean-up to `onRemoval` because an unload does not. `setRemoved(UNLOADED_TO_CHUNK)` on the animal would show it.

### 7. NOTE: smaller points
- A spectator who clicks a Gallimimus or a neck gets the camera of the invisible part, which never turns. `followBody` could copy the two angles of the animal.
- An arrow that does no damage (the half second after a hit) meets two boxes, so vanilla turns it round twice: it drops inside the animal and not in front of it. A trident plays its hit sound twice. The deflection of finding 1 can end both.
- `GallimimusEntity.java` 12: "the same as the `sized()` value of the entity type" is wrong now (0.80).
- `aSwimmingGallimimus...` moves an animal and arms no `ChunkLoadWatch` ("Each GameTest of travel"). The test steers it by hand and asks no path, so I see no risk.
- `HerdDebugVisuals` 231 keeps `getBbWidth()` though the task lists it. The builder is right: the line finds the middle of a path node, which is a fit against blocks. The plan text needs the correction.

## What I checked and found right

- **Boxes:** all twelve sizes, the eye heights and the name tag against the table, the same in both size modes. `adultBodyBox()` has a default, so the ten test animals keep their boxes. `bodyBox()` allocates only when the size changes.
- **Readers:** each hit of the search names in `J`, `fabric` and `neoforge` (about 150 lines). Right besides finding 3: `BodyRoom`, `CarcassEntity`, `FoodWay`, `Eat`, `EatFromMeatFeeder`, `EatCarcass`, `PlacedEggEntity`, `WaterNodes`, `ClimbOut`, `SwimTravel`, `ReverseMove`, `JoinGroup`, `CalfFollow`, each herd width, bite reach, experience, draw distance. The card preview reads the model bounds and the culling box holds the model, so neither changes. No renderer changed; the shadow reads no box.
- **Parts:** they fill the body box with no gap, at most 4 blocks high, so vanilla's search finds them over a section border. The size and the place are right on the client. I followed these cases in the vanilla code: chunk unload (`setRemoved`, then `onRemoval`), the save (`getEncodeId` gives null with `noSave`), a change of dimension, death, `/kill`, a growth step up and down, a second viewer who gets the part before the animal. None leaves a part behind or makes two sets.
- **Queries:** a part is no `LivingEntity`, not pushable, blocks no building, presses no plate, stops no piston and takes no blast. The one query of the mod for all entities (`ReverseMove`) asks for living ones.
- **Hits and uses that come through:** arrow with damage, knockback, enchantments, tipped and spectral effect, fire; trident; snowball, fireball; sword with critical hit, sprint knockback, sweep and wear; jab of a spear once; click with an item, a lead, a name tag, the syringe on both loaders; pick block; fishing rod; the reach of other mobs.
- **Water, suffocation, step:** `isInWall` and `getFluidInteractionBox` as the task has them. The step is 2.5 at size 1, 1.0 at 0.5, and it follows a reload.
- **Tests of the task:** all 16 names are there, and one more. Each fails when its feature is gone; the old section search would miss the arrow at the upper parts. The changed old tests keep their numbers through `bodyBox()`. No test was removed or weakened. The two fixtures of `JumpGameTests` prove the same rules.
- **Files:** nothing outside the list besides the files that the controller allowed.

# Re-review 1 (after fix round 1)

I read the code against the vanilla and the patched NeoForge sources. I ran no GameTest: the controller runs them. The controller's compile of both loaders succeeded.

Verdict: MUST FIX 1 and 3 and the growth note are closed. MUST FIX 2 is closed except for one case of the spear. Three small MUST FIX are left, one or two lines each.

## Findings

### 8. MUST FIX: a spear that is held against a running animal does nothing at a part
`E/PartEntity.java`, `charge` and the missing `getKnownSpeed`. Rest of finding 2.

`charge` works the strength out rightly, but vanilla comes to it only through its own test with the part (`KineticWeapon.java` 124 to 134). A part never runs `baseTick`, so its known speed is always 0. The damage of a spear needs a relative speed of 4.6 blocks per second. In F2.1 a player who stands with the spear up and lets a Velociraptor run into it (7.5 blocks per second) hurts it. Now the player aims at the head (eyes at 1.785, movement box up to 1.53, spear margin 0.125) and meets the part alone. The relative speed is 0 - 0, vanilla calls no stab, and nothing happens.

Fix: `PartEntity.getKnownSpeed()` gives the parent's. The present test cannot see it: its spear needs no speed. Test: the player stands, a real iron spear, the animal has a known speed toward the player.

### 9. MUST FIX (by the ruling "A5 all of it, no known limits"): a spectator's click on a part
"Still open" 7. A click on a Gallimimus or on a neck puts the camera in a part that never turns. In F2.1 the camera was the animal. `BodyHits.tick` already goes through the players of the level: when `player.getCamera()` is a part of this animal, `player.setCamera(animal)`. If the controller leaves it out, the lead must hear of it.

### 10. MUST FIX (I missed it in round 1): a Brachiosaurus that wades 5.74 to 6.84 blocks deep no longer breaks lily pads
`E/SwimTravel.java`, `breakCovers`: `box.maxY <= coverY` returns, because the movement box ends under the surface. Unmet line: "its wading and swimming ... are as before".

The neck goes through the pads. And at a rise of the floor the animal stops: the step lifts the box against the pad over it (room 0.26 blocks), so it cannot go up. The new view in `WaterNodes` calls that way free (`hasRoomToRise`), so the path leads there. In F2.1 the box broke the pads. No other species wades deeper than its movement box is high. A swimming Brachiosaurus floats 5.22 deep, so it still breaks them.

Fix: that compare takes the top of the body box (`box.minY + bodyBox().height()`). Such water with pads is rare in a world, so the harm is small.

## What the controller asked

- **Hand-over of projectiles: right on both loaders.** Both access lines name the same method, and nothing in vanilla or NeoForge overrides it. NeoForge sends its impact event for the part, once.
  - *Place of the hit:* each vanilla projectile with an effect at a place (potions, fireballs, skulls, wind charges, pearls) has moved to the hit before it asks the entity. So `projectile.position()` is the hit, and a splash at a neck has distance 0.
  - *A projectile that already hit the box:* an arrow gets `TAKEN` at the part in the same tick, so there is no second damage and no second turn. All others meet only the nearest box.
  - *Two animals in a line:* the box and the part spend one id. The arrow goes 0.05 blocks into the part, and from inside a box vanilla finds no hit. The next animal gets the second hit, and the third ends the bolt.
  - *Trident:* it meets one box only, and after a hit `dealtDamage` stops each further search, so a returning trident meets nothing. The two sounds are gone.
  - *Double damage:* none found, also not for a jab (both orders), a charge (10 ticks) and a spin (one bounce, the damage of a second hit is 0).
  - `withBodyBox` puts the movement box back in `finally`, also when the hit kills or throws.
- **Lingering cloud:** the cloud's own list keeps each body to one effect, and its radius stays the same after the second look.
- **`WaterNodes`:** another block than a cover gives the same answer as before: the view asks vanilla first, and only a box in which nothing but broken covers lies becomes free. With `mob_griefing` off, and in a search that met no water, nothing changes. For wide species the answer changes only for covers, as the real move does it, except in the case of finding 10.
- **Boat test: it tests the rule now.** It fails when `pushesPast` counts the movement box (the large animal stays before its boat), when the smaller one enters its boat (checked in each tick), and when the smaller one never comes to it (nearest gap under 0.2). The new land test fails without `canRide`, and the smaller animal in the other boat proves that the boats do take animals.
- **Growth:** the search goes farther by exactly the overhang. The test needs a step of 0.471 blocks; without the fix the search reaches 0.408.
- **OPEN 2: no, a player cannot see it.** The item sensor looks 20 blocks up from the movement box: 25.7 blocks over the feet of a Brachiosaurus. It eats at most 15.4 blocks over its feet, so it still sees all food in its reach. Of the readers of the living-entity sensor that are in play, the startle counts 6 blocks from the feet, `ThreatDisplay` asks only whether the memory is there, and the hunt belongs to species whose two boxes differ by at most 0.6 blocks in height. `StartTurfWar` and `SetMateFromNearbyDinosaurs` are not wired.

## "Still open" against A5

| Point | Breaks A5? |
| --- | --- |
| 1 splash beside a neck | Accepted by the controller |
| 2 sensor with no test, 3 two library sensors | No |
| 4 evoker fangs, lightning, blast | Fangs: by the letter yes, 0.2 blocks at the flank of a Gallimimus. Lightning and blast: no, they do not aim at the box. But the report says too little: the damage of a blast behind cover changes too, not only its push. Vanilla measures the cover on the box (`ServerExplosion.getSeenPercent`), and the neck over a wall no longer counts. For the hand-back |
| 5 a mob's spear at a part gives no push | By the letter yes. "It normally meets the movement box too" does not hold for a Velociraptor: a mob aims at its eyes (1.785), over the box (1.53). Rare: a mob with a spear that fights a Velociraptor. For the hand-back, or a ruling |
| 6 the hook hangs lower | No: it holds and pulls the animal |
| 7 a spectator's click | Yes: finding 9 |

# Re-review 2 (after fix round 2)

By reading the changed lines against both sources. I ran nothing. **No findings: 8, 9 and 10 are closed.**

- **8, spear:** `PartEntity.getKnownSpeed` gives the parent's speed, which is what vanilla's test before the stab reads. The test aims at 1.9 blocks, over the movement box with the spear's margin (1.655), so it meets the part alone. Without the fix the relative speed is 0 and the damage 0.
- **9, spectator:** the camera goes to the animal in the animal's next tick. It stays in the same level, as vanilla's own click does. Without the fix the test's camera stays in the part.
- **10, lily pads:** the compare takes the body box again, so all species have the answer of F2.1. The rows that break still follow the movement box. The test has 6 blocks of water before a rise: without the fix the animal never passes x 12.
- **Fishing hook on NeoForge:** confirmed, `FishingHook.checkCollision` (patched, 270) calls `onHit` itself, and it is the only projectile that does. The hand-over is right on both loaders: the animal answers NONE, so `onHit` runs once and the hook holds the animal. On Fabric the hook never holds a part, so the branch does nothing. With no hook it is one null compare per player, with no new object. The one gap is named in the report: a rod that is reeled in inside the one tick before the hand-over does not pull. Nobody can see that. The test fails on NeoForge without the hand-over, and it checks the pull too.
