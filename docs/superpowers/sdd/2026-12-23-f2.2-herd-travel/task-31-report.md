# Task 31 report: young up to half grown follow an adult and belong to its herd

STATUS: done after fix round 1; compiled with javac 25 on HEAD a231f6c9 plus my files; unit tests 69 of 69 (`HerdYoungTest`, `GroupManagerTest`, `DinoGroupTest`, `CalfDistanceTest`), `ArchitectureTest` 3 of 3. GameTests of the task and of the F2.1 tests near it: green on Fabric (below). Re-review: no finding. The run of all tests on both loaders comes with the group.

## GameTest lines for Task 14 (names are fixed)

Renamed (three places): `thefirstpassofalabhatchlingkeepsitsherd` becomes `thefirstpassofalabhatchlingkeepsitsadult`:
- `GameTestInit`: `TEST_FUNCTIONS.register("thefirstpassofalabhatchlingkeepsitsadult", () -> LabHatchlingGameTests::theFirstPassOfALabHatchlingKeepsItsAdult);`
- `ModGameTestProvider.CLOCK_ENVIRONMENTS`: `environment("thefirstpassofalabhatchlingkeepsitsadult"),`
- `ModGameTestProvider.TESTS`: `ownGrowthTest("thefirstpassofalabhatchlingkeepsitsadult", 160),` (was 120 ticks)

New. All twelve have an environment of their own in `CLOCK_ENVIRONMENTS`. `trackTest` = the long arena.

```java
GameTestInit, after theHatchPointSurvivesSaveAndLoad:
        TEST_FUNCTIONS.register("ayoungoffortypercenthasnoslotandfollowsanadultoftheherd",
                () -> HerdYoungGameTests::aYoungOfFortyPercentHasNoSlotAndFollowsAnAdultOfTheHerd);
        TEST_FUNCTIONS.register("itdoesnotcountforthecapacity",
                () -> HerdYoungGameTests::itDoesNotCountForTheCapacity);
        TEST_FUNCTIONS.register("whenitgrowspasthalfitjoinstheherdofitsadult",
                () -> HerdYoungGameTests::whenItGrowsPastHalfItJoinsTheHerdOfItsAdult);
        TEST_FUNCTIONS.register("ababybelowaquarterstillfollowsitsparentasbefore",
                () -> HerdYoungGameTests::aBabyBelowAQuarterStillFollowsItsParentAsBefore);
        TEST_FUNCTIONS.register("ayoungchangestoitsparentwhenthatisinreach",
                () -> HerdYoungGameTests::aYoungChangesToItsParentWhenThatIsInReach);
        TEST_FUNCTIONS.register("aparentbehindawallwinsoverastrangerinsight",
                () -> HerdYoungGameTests::aParentBehindAWallWinsOverAStrangerInSight);
        TEST_FUNCTIONS.register("alabhatchlingfollowsthenearestadultofitsspecies",
                () -> HerdYoungGameTests::aLabHatchlingFollowsTheNearestAdultOfItsSpecies);
        TEST_FUNCTIONS.register("ayoungtakesnoadultbehindawallorfiveblocksabove",
                () -> HerdYoungGameTests::aYoungTakesNoAdultBehindAWallOrFiveBlocksAbove);
        TEST_FUNCTIONS.register("ayoungtwentyblocksbehindisstillayoungoftheherd",
                () -> HerdYoungGameTests::aYoungTwentyBlocksBehindIsStillAYoungOfTheHerd);
        TEST_FUNCTIONS.register("ayoungleavesitsherdwithitsadult",
                () -> HerdYoungGameTests::aYoungLeavesItsHerdWithItsAdult);
        TEST_FUNCTIONS.register("ananimalthatgoestoanotherdimensionleavesitsherdanditsbond",
                () -> HerdYoungGameTests::anAnimalThatGoesToAnotherDimensionLeavesItsHerdAndItsBond);
        TEST_FUNCTIONS.register("amemberthatfallstohalfleavestheherdandfollowsanadult",
                () -> HerdYoungGameTests::aMemberThatFallsToHalfLeavesTheHerdAndFollowsAnAdult);

CLOCK_ENVIRONMENTS:
                    environment("ayoungoffortypercenthasnoslotandfollowsanadultoftheherd"),
                    environment("itdoesnotcountforthecapacity"),
                    environment("whenitgrowspasthalfitjoinstheherdofitsadult"),
                    environment("ababybelowaquarterstillfollowsitsparentasbefore"),
                    environment("ayoungchangestoitsparentwhenthatisinreach"),
                    environment("aparentbehindawallwinsoverastrangerinsight"),
                    environment("alabhatchlingfollowsthenearestadultofitsspecies"),
                    environment("ayoungtakesnoadultbehindawallorfiveblocksabove"),
                    environment("ayoungtwentyblocksbehindisstillayoungoftheherd"),
                    environment("ayoungleavesitsherdwithitsadult"),
                    environment("ananimalthatgoestoanotherdimensionleavesitsherdanditsbond"),
                    environment("amemberthatfallstohalfleavestheherdandfollowsanadult"),

TESTS:
            trackTest("ayoungoffortypercenthasnoslotandfollowsanadultoftheherd", 1300),
            ownGrowthTest("itdoesnotcountforthecapacity", 40),
            ownGrowthTest("whenitgrowspasthalfitjoinstheherdofitsadult", 200),
            ownGrowthTest("ababybelowaquarterstillfollowsitsparentasbefore", 400),
            trackTest("ayoungchangestoitsparentwhenthatisinreach", 300),
            ownGrowthTest("aparentbehindawallwinsoverastrangerinsight", 240),
            ownGrowthTest("alabhatchlingfollowsthenearestadultofitsspecies", 400),
            ownGrowthTest("ayoungtakesnoadultbehindawallorfiveblocksabove", 340),
            trackTest("ayoungtwentyblocksbehindisstillayoungoftheherd", 300),
            trackTest("ayoungleavesitsherdwithitsadult", 240),
            ownGrowthTest("ananimalthatgoestoanotherdimensionleavesitsherdanditsbond", 120),
            ownGrowthTest("amemberthatfallstohalfleavestheherdandfollowsanadult", 200),
```

## What a player sees

- An animal up to half grown is never a member of a herd. It follows an adult: its parent within 16 blocks and 4 blocks of height, seen or not, else the nearest adult of its species that it sees in the same reach. A lab hatchling does so too (before: nobody).
- It keeps that adult while it is within 16 blocks, also out of sight, so it does not swap to each adult that passes nearer. It changes only to its parent when that comes into reach.
- More than 16 blocks behind, its walk ends, but it still belongs to the herd. It goes on when the adult comes back. Another adult that it sees within 16 blocks takes the place of the lost one.
- Past half grown it joins a herd in the same tick, first the herd of its adult when a member of it is in the join reach (24 blocks and two body widths) and it has room.
- A member that a tool makes half grown or younger leaves its herd at its next brain tick.

## What changed

- New `S/HerdYoung.java`: one instance per level (weak level keys, as `GroupManager`), ids only: young -> adult and adult -> its young. `herdOf` (public), `forEachYoung(herd, visitor)`, `forEachYoungOf(adult, visitor)` with the exact names; inside the package also `adultOf`, `take`, `leaveAdult`, `forget`.
- `S/CalfFollow.java`: the choice of the adult; a young keeps its adult by the bond in `HerdYoung`. The rule and the field `lastParent` of F2.1 stay for an animal between half and three quarters grown with no herd. The way to rest of group 2 (`rollBlocks`, `tooNear`) is unchanged. `CalfDistance` is unchanged.
- `S/JoinGroup.java`: `canBeGrouped` asks `isYoung()` in place of `isDinoBaby()`; the herd of its adult is tried first. Its start ends the bond of the animal (it is past half grown there).
- `S/GroupManager.java` (not in the task's list, allowed by the controller): `leave` also calls `HerdYoung.forget`, after the group part and outside its `if`, so it also runs for an animal with no herd. It ends both sides: the bond of the animal to its adult, and the bond of each young to this animal.
- `E/Dinosaur.java` (allowed by the controller, these lines only): `GroupManager.leave` is called in `onRemoval`, server side, for a removal that destroys or a change of dimension; the override of `remove` is gone. Vanilla calls `setRemoved` and not `remove` for a change of dimension (`Entity.removeAfterChangingDimensions`), so before an animal that took a portal kept its place in the herd. `leave` works on ids only, so it does not matter that the level has let the entity go; `level()` is still the old level. After `die` the second call finds nothing to do.
- `S/HerdRoster.java`: Javadoc only. The roster holds no list of young: `HerdYoung` goes through the members and asks for their young at the call, so a join, a merge or a change of herd needs no upkeep. A second list there could differ from the first.
- `E/LabHatchling.java`: comments only. The check that finds no adult already calls `GroupManager.leave(animal)`, which now ends the bond too. A second line beside it would do nothing. The animal there is young, so no young follows it, except after a tool made an adult young again; then the bonds to it end rightly.
- Tests: `BabyGameTests.aCalfInTheHerdOfItsParentDoesNotFollowByItself` and the three herd animals of `LabHatchlingGameTests.aLabHatchlingBesideAHerdOfYoungJoinsNoGroupAndDoesNotFollowIt` take 0.6. `theFirstPassOfALabHatchlingKeepsItsHerd` is `...KeepsItsAdult`: the herd now walks off 20 blocks instead of being discarded, because a discard ends the bond by itself and would not prove the lab check. Six helpers of `BabyGameTests` are package-private now (`follows`, `assertFollows`, `assertDoesNotFollow`, `assertWalked`, `assertDistance`, `placeRing` with a block).
- Search for other F2.1 GameTests with a young of 0.25 to 0.5 in a herd: none beside the three. `Meal`, `TurnGameTests` (0.5 in a lane), `ReverseGameTests` (0.3) and the growth tests have no adult of the species beside a living young.

## Answers to the controller's cautions

- `forget` runs for an animal with no herd: yes, it is outside the group part.
- Server stop: `BY_LEVEL` has weak level keys and its values hold ids only, so a stopped level goes with its bonds, exactly as in `GroupManager`. `forEachYoung` finds the level of a herd by the identity of the `DinoGroup`, so an old level that is not collected yet never answers for a herd of the new one, also with the same UUIDs.
- Package cycle: no new pair (`S` -> `E`, `E` -> `S`, `G` -> `S`). `ArchitectureTest` run with plain javac: 3 of 3, store unchanged.
- Not saved: after a restart each young takes an adult again within a second. A young more than 16 blocks behind at the restart belongs to no herd until it sees one. The plan asks no saved key for it.

## Points for later tasks

- `forEachYoung` and `forEachYoungOf` give loaded young only. A young that is not loaded keeps its bond. The visitor must not kill, remove or rebind an animal (Task 21).
- An animal past half grown is left out at once. Its entry ends in its own next brain tick: `JoinGroup.start` reads it for "first the herd of its adult" and ends it. For one that joins no herd (tame, a species with no herds) `CalfFollow` ends it. That adds two map look-ups per start of `JoinGroup` (every 40 or 200 ticks), and none per tick for a member or an adult.
- Task 26 plans an override of `onRemoval` that leaves the herd at a change of dimension: it is there now.
- The bodies of young of 0.25 to 0.5 are in no herd snapshot any more, as babies before: herd members do not hold a distance to them, and vanilla pushes them apart. Task 18 ("every herd animal in the grid") must say whether young are in `LevelBodies`.
- Task 25: `CalfDistance.search` is now used only for an animal between half and three quarters grown.
- FOR THE LEAD, not in the plan: the nearest adult can stand behind a fence that the young sees through. Then the young tries that way every 40 ticks and stays with that adult while it is within 16 blocks, although another adult is on its own side. A way out would be: with no way, take the next adult. I did not build it.
- A tame young follows adults by the same rule and counts as of their herd (taming is not in this package).

## GameTest runs (Fabric, by the controller, on HEAD a231f6c9 plus only my files)

- Run 1, all 1,805: no older required test fails; two of my new ones failed.
  - `aYoungLeavesItsHerdWithItsAdult`: the code was wrong, and older than F2.2. A calf walked on for up to 60 ticks to an adult that was taken out of the world (the library tests only for death), and it could take a dead or removed adult from its memory, which is up to 20 ticks old. Fixed with `isAlive` in the pick and in `shouldKeepRunning`.
  - `aMemberThatFallsToHalfLeavesTheHerdAndFollowsAnAdult`: the fixture was wrong. An animal of 0.5 is above half one tick later, because it grows. It takes 0.4 now.
- Run 2, on the repaired tree: `ayoung*`, the renamed first-pass test and the calf filters pass (27 of 27).
- Fix round 1 (tree3): 43 of 43 pass.
- The same with four faults put in (tree3m), to prove the tests: 5 run, exactly the 4 expected fail: `thefirstpass...` "it lost its adult", `whenitgrows...` "it kept its bond", `aparentbehind...` "the baby walks to its parent" (it walks to the stranger), `ananimalthatgoes...` "its bond is there after the trip". The last one fails in tick 1, which shows that the adult's half failed too: a sequence goes on after a failed step and shows only the last message.

## Fix round 1 (review `reviews/task-31.md`)

1. Change of dimension: see `Dinosaur.java` above. Test `anAnimalThatGoesToAnotherDimensionLeavesItsHerdAndItsBond`: the adult goes to the Nether and comes back, then the young does. A place or a bond that the trip did not end would show at the return.
2. `theFirstPassOfALabHatchlingKeepsItsAdult`: the young has no AI from the hatch on, so it cannot take its adult again in the tick in which a fault would end the bond.
3. A parent in reach needs no sight: it comes from the memory of all living entities near (`NEAREST_LIVING_ENTITIES`), no new scan. Test `aParentBehindAWallWinsOverAStrangerInSight`.
4. The bond ends past half grown (see "Points for later tasks"). `whenItGrowsPastHalfItJoinsTheHerdOfItsAdult` proves it: made young again, it is of no herd.
5. Open for Task 21, from the review: no test drives the static `forEachYoung` and `forEachYoungOf` yet, because they are package-private with no caller. `HerdYoungTest` drives the part by id.

## Costs (n = animals of the herd, y = its young)

| | 12 | 20 | 50 | 100 | Grows |
| --- | --- | --- | --- | --- | --- |
| A young that has an adult in reach, no family | about 5 map look-ups per tick | same | same | same | constant per young |
| A young with a family (bred), or with no adult in reach | one look through its nearby memory per tick, cheap tests only; it ends at the first match (the parent, for a bred one) | | | | nearby animals; worst case, all young lost: y x n tests per tick (as babies in F2.1), 50 x 100 = 5,000 type tests |
| `forEachYoung` per call | n + 2y look-ups | | | up to about 200 | linear |
| An adult | one division per tick, as before | | | | constant |
| `JoinGroup` | one more pass over the animals in reach, only for one that had an adult, once per 40 ticks | | | | linear |

No entity query and no block read is added.

## Unit tests

New (for `updateRequiredTests`): `HerdYoungTest.aYoungBelongsToTheHerdOfItsAdultAndToNoneWithNoAdult`, `aYoungThatTakesAnotherAdultBelongsToTheHerdOfThatOne`, `theRosterForgetsAYoungThatLostItsAdult`, `theRosterForgetsAYoungThatIsGoneOrGrown`. Removed: none.

## Guessed values

None new: 16 blocks, 4 blocks and 40 ticks are F2.1's.

## Plan and backlog changes

- `HerdRoster.java` and `LabHatchling.java` have only comment changes, `GroupManager.java` one line (see above).
