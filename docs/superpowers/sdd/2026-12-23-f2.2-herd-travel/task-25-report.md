# Task 25 report: the companion of a young animal

STATUS: done and reviewed, no open finding. The final tree is `scratchpad/t25/tree5` (base `t19/treeHd`). **Nothing of it is in the worktree yet:** `CalfFollow`, `Rest` and `Companion` call `Dinosaur.companion()`, so all goes in at once after the commit of group 4, with `scratchpad/t25/port.sh <worktree>` (see "The hooks of group 5").

**In game:** a young animal up to half grown has one other young of its species as its companion. The two walk side by side behind their adult, and they lie down side by side at night.

## What changed

- New `S/Companion.java`, one object per animal: the saved link (`companion`, `companion_apart_since`), the pick, the end, the choice of the side, the walk before the sleep. Pure rules in it: `Link.after`, `areYoung`, `Candidate.BEST_FIRST`.
- `S/CalfFollow.java`: a young with a companion walks to the side of the companion in place of the adult, while the adult is within 12 blocks. The goal is a moving point beside the companion, 3 blocks ahead of it while it walks. The young keeps the pace of the companion.
- `S/CalfDistance.java`: `beside(...)` = the hard minimum + 0.5.
- `E/ai/task/Rest.java`: in the sleep window the rest waits for `Companion.isReadyToRest()`.
- `E/Dinosaur.java`: the field `companion`, `companion()`, its tick before the brain, its load after the save container, the guard of the stroll, the guard of the walks to water and food.
- `G/RoundTripCases.java`: two `note(...)` cases. `DinosaurFieldsTest`: the rows of `Companion`, which is in `OWNED`.
- Tests: `CompanionTest` (8), `CompanionGameTests` (12).
- `S/HerdYoung.java`: no change needed.

## Decisions to know

- **The mother comes before the companion (ruling of the controller, after the review).** The plan says "while the young is within 16 blocks of the adult". Built: the walk at the side starts within 10 blocks of the adult and ends at 12, because the follow rule gives the adult up at 16: at 16 both calves were left behind. And a young is at no side of a companion that lies down, or that follows an adult of another herd. 12 is the controller's start value, 10 is mine.
- **Three in a ring cannot stop the server:** a companion that loads again has no old side, a young that eats or sleeps keeps no side, and the search along the links ends after 8 steps.
- **The one that rests second** goes to the place of the first one, also when it moved on meanwhile. The first one goes after a companion that moved, up to 3 times inside the same 200 ticks.
- **More than 8 animals near it:** a pick reads the next 8 entries and links only when it has seen all within 16 blocks (BD-20 part A). So in a crowd the link takes several picks of 200 ticks.
- **Equal growth gap:** first the one that has this young as its companion already, then one of the same herd, then the nearest (BD-20 part A).
- **Of two that have each other**, the one that is nearer to the adult goes first and the other one comes to its side. Else the front calf would turn round and go back (from the code, not seen in a run).
- **The side nearer to the adult:** the first choice is the nearer one. A calf that has a side changes it only when the other one is 1 block nearer. Behind an adult that walks straight ahead both sides are equal, and it would change sides all the time.
- **A side that is not free** (a fence, a drop, the adult, another young there): the other side; with none, the young follows the adult as before.
- **Two young with the same companion** take one side each. A third one follows the adult.
- **The death of a companion** ends the link within a second. The link of a young that is not loaded then ends by the time apart (BD-20 part B).
- **Beyond the task text:** the walks to water and food also wait while a young goes to its companion to sleep. Else a calf with any thirst and water near it would never get there: that walk writes its target in each tick. An animal in its sleep window lies down before it drinks today too, so nothing else changes. One whose bar is empty, or runs empty on the way, still eats or drinks first.
- **A walk before the sleep that another walk replaces** ends, and the young lies down where it is, as today.

## The hooks of group 5: one script

`bash /tmp/claude-0/s/710832795560/scratchpad/t25/port.sh <worktree>` puts the hook lines of Tasks 25, 24, 26 and 23 into `Dinosaur.java`, `RoundTripCases.java` and `DinosaurFieldsTest.java`, and then the six files of this task into the tree. With numbers behind the tree (`25 24`) only those tasks.

- **First the files of Tasks 23, 24 and 26**, then this script: their hooks call `HerdLeading.waitsAtGap`, `NewcomerLook`, `GroupManager.returnToHerd`, `forgetSavedHerd` and `saveHerdSize`.
- **All or nothing:** when one of these is missing, when a line does not fit, or when `CalfFollow`, `CalfDistance` or `Rest` changed since my base, it says what and writes nothing. A second call changes nothing.
- It does not write `GameTestInit` or `ModGameTestProvider` (Task 27).
- The hooks are those of `t24/tree6`, `t26/tree1` and `t23/tree1` as of 07:05 UTC. If one of these tasks changes its hook lines after that, `t25/hooks.py` must change too.
- Tried on a copy of `t19/treeK`: without the other tasks it refuses and the tree stays as it was. With them (`t25/treeK`) all four tasks compile together, and 76 of 76 unit tests pass (`DinosaurFieldsTest`, `ArchitectureTest` with an unchanged store, and the unit tests of the four tasks). No GameTest ran on this joined tree.

## GameTest lines for Task 27 (all twelve have an environment of their own)

```java
GameTestInit:
        // F2.2: the companion of a young animal.
        TEST_FUNCTIONS.register("threeyounggallimimusarelinkedwithin400tickstheclosestinagefirstandthelinkssurviveareload",
                () -> CompanionGameTests::threeYoungGallimimusAreLinkedWithin400TicksTheClosestInAgeFirstAndTheLinksSurviveAReload);
        TEST_FUNCTIONS.register("apickreadsatmosteightentries",
                () -> CompanionGameTests::aPickReadsAtMostEightEntries);
        TEST_FUNCTIONS.register("ayoungwhosecompaniondiesorgrowsuplosesitandpicksanotherone",
                () -> CompanionGameTests::aYoungWhoseCompanionDiesOrGrowsUpLosesItAndPicksAnotherOne);
        TEST_FUNCTIONS.register("twotriceratopscalvesofonemotherwalkathersidesidebyside",
                () -> CompanionGameTests::twoTriceratopsCalvesOfOneMotherWalkAtHerSideSideBySide);
        TEST_FUNCTIONS.register("twoyoungofonecompanionwalkonbothitssides",
                () -> CompanionGameTests::twoYoungOfOneCompanionWalkOnBothItsSides);
        TEST_FUNCTIONS.register("acalfwalkstothesidethatisnearertoitsmother",
                () -> CompanionGameTests::aCalfWalksToTheSideThatIsNearerToItsMother);
        TEST_FUNCTIONS.register("acalfleavesacompanionthatliesdownandstayswithitsmother",
                () -> CompanionGameTests::aCalfLeavesACompanionThatLiesDownAndStaysWithItsMother);
        TEST_FUNCTIONS.register("acalfdoesnotgoalongwiththecompanionofanothermother",
                () -> CompanionGameTests::aCalfDoesNotGoAlongWithTheCompanionOfAnotherMother);
        TEST_FUNCTIONS.register("acompanionthatloadsagainisatnooldside",
                () -> CompanionGameTests::aCompanionThatLoadsAgainIsAtNoOldSide);
        TEST_FUNCTIONS.register("atnighttheyliesidebyside",
                () -> CompanionGameTests::atNightTheyLieSideBySide);
        TEST_FUNCTIONS.register("thecalfthatrestssecondgoestotheplaceofthefirstone",
                () -> CompanionGameTests::theCalfThatRestsSecondGoesToThePlaceOfTheFirstOne);
        TEST_FUNCTIONS.register("anemptybarendsthewalktotherest",
                () -> CompanionGameTests::anEmptyBarEndsTheWalkToTheRest);

CLOCK_ENVIRONMENTS:
                    environment("threeyounggallimimusarelinkedwithin400tickstheclosestinagefirstandthelinkssurviveareload"),
                    environment("apickreadsatmosteightentries"),
                    environment("ayoungwhosecompaniondiesorgrowsuplosesitandpicksanotherone"),
                    environment("twotriceratopscalvesofonemotherwalkathersidesidebyside"),
                    environment("twoyoungofonecompanionwalkonbothitssides"),
                    environment("acalfwalkstothesidethatisnearertoitsmother"),
                    environment("acalfleavesacompanionthatliesdownandstayswithitsmother"),
                    environment("acalfdoesnotgoalongwiththecompanionofanothermother"),
                    environment("acompanionthatloadsagainisatnooldside"),
                    environment("atnighttheyliesidebyside"),
                    environment("thecalfthatrestssecondgoestotheplaceofthefirstone"),
                    environment("anemptybarendsthewalktotherest"),

TESTS:
            // The companion of a young animal (F2.2), registered by GameTestInit.
            ownGrowthTest("threeyounggallimimusarelinkedwithin400tickstheclosestinagefirstandthelinkssurviveareload", 500),
            ownGrowthTest("apickreadsatmosteightentries", 20),
            ownGrowthTest("ayoungwhosecompaniondiesorgrowsuplosesitandpicksanotherone", 20),
            trackTest("twotriceratopscalvesofonemotherwalkathersidesidebyside", 700),
            trackTest("twoyoungofonecompanionwalkonbothitssides", 700),
            ownGrowthTest("acalfwalkstothesidethatisnearertoitsmother", 400),
            trackTest("acalfleavesacompanionthatliesdownandstayswithitsmother", 1500),
            trackTest("acalfdoesnotgoalongwiththecompanionofanothermother", 700),
            ownGrowthTest("acompanionthatloadsagainisatnooldside", 300),
            ownGrowthTest("atnighttheyliesidebyside", 400),
            ownGrowthTest("thecalfthatrestssecondgoestotheplaceofthefirstone", 500),
            ownGrowthTest("anemptybarendsthewalktotherest", 20),
```

## Costs

| Per animal | 12 | 20 | 50 | 100 | Grows |
| --- | --- | --- | --- | --- | --- |
| No companion, any age | one compare per tick; a young also reads 8 entries per 200 ticks | same | same | same | constant |
| A link | one distance and two growth tests per 20 ticks | same | same | same | constant |
| A young that follows an adult and has a link | the goal once or twice per tick (a few sines); per 20 ticks the side: at most 9 to 12 stand tests (cached 20 ticks) and 8 entries | same | same | same | constant |
| Path searches of a young beside its companion | one per 2 blocks that the goal moves, as behind an adult, through the same gate of the level | same | same | same | constant |
| The walk before the sleep | at most 7 searches in 200 ticks | same | same | same | constant |

No entity query, no block scan. Worst case for all: each young picks in one tick only when all ids are equal modulo 200. `nextPickTime` starts at the id, so animals that load together pick spread.

## Guessed values (start values, each a named constant)

The walk at the side within 10 blocks of the adult, until 12. Side margin 1 block, lead 3 blocks, start 2 blocks and stop 1 block from the side, pace 0.6 to 1.15 with a quarter per block, side choice and link check each 20 ticks, rest place reached at 0.75 blocks, 3 tries of the walk, 3 moves after a companion that moved, 8 neighbours, 8 steps along the links. 200 ticks of the walk and the hard minimum + 0.5 are the plan's; for the rest it is the smaller hard minimum beside a lying body (0.5) + 0.5.

## Unit tests

New: `CompanionTest.theLeastGrowthGapWins`, `anEqualGapGoesByTheLinkThenTheHerdThenTheDistance`, `theLinkEndsPastHalfGrown`, `theLinkEndsAfterTheApartTimeInGameTime`, `theSideLiesHalfABlockOutsideTheHardMinimum`, `aRingOfThreeCompanionsEndsTheSearch`, `aRowOfCompanionsLeadsBackOnlyToAnAnimalInIt`, `theNearerSideWinsAndASideThatIsTakenNeedsABlockMore`. Removed: none.

Run with plain javac: `CompanionTest`, `CalfDistanceTest`, `HerdYoungTest`, `DinosaurFieldsTest`: 26 of 26. `ArchitectureTest`: 3 of 3, store unchanged. No new package pair.

## Runs

- tree1 (first version), Fabric: 55 of 57. One failure was a JSON of a test that Task 31 renamed (not mine to run). The other one was a check of `atNightTheyLieSideBySide` that was wrong: a calf may follow its mother until its first tick on the ground, because nobody lies down before it. The check counts from the start of the walk to the rest now.
- Broken copy tree1m (no side, no walk before the sleep, a pick that reads all, the largest gap wins, a dead companion stays): 6 of 6 fail; the two walk tests with "0 of 400" ticks side by side.
- tree2 (the four must-fix), Fabric: 60 of 63. The three red ones were scenes of this task; the code did not change after it.
- Broken tree2m (the rules of before the review): 6 of 6 red, but `aCalfWalksToTheSide...` and `aCompanionThatLoadsAgain...` prove nothing there, because they were red in tree2 too. Broken tree2n (no walk before the sleep): `atNightTheyLieSideBySide` red, "7.0 blocks apart".
- Trace run tree4t (on `t19/treeHd`, scenes as in tree2): the same two scenes red with the same numbers. The causes below are read in it.
- **tree5 (final), Fabric: 63 of 63**, with the older scenes of calves, hatchlings and young of Tasks 31 and F2.1.
- Broken tree5m (the rules of before the review, the sides swapped): 6 of 6 red, each for its own rule. Broken tree5n (no side): both walk tests red with 0 of 400 ticks side by side.
- Not run by this task: NeoForge, and the 12 tests in the full run. Both come with the group.

### Scenes that changed after tree2, with the measured reason

| Test | Change | Reason |
| --- | --- | --- |
| `aCalfWalksToTheSideThatIsNearerToItsMother` | the mother stands 3.8 blocks from the companion, not 4.6 | Trace: the companion walked to its mother, 4.60 to 2.87 blocks in 45 ticks, and faced north then. So its sides were east and west, equally far from her. It starts to walk at 4 blocks; now it stands and faces east |
| `twoYoungOfOneCompanionWalkOnBothItsSides` | the third calf begins 9.5 blocks behind the mother, not 12 | Trace: at 12 it is outside the 10 blocks in which a side begins, so it followed the mother alone until tick 180 to 200. It was in line from tick 346 to the end. The limit of 80 % of 400 ticks is as before |
| `aCompanionThatLoadsAgainIsAtNoOldSide`, `threeYoungGallimimus...` | the save keeps the UUID | `GrowthGameTests.save` takes it out, so another animal came back. The second test now also checks that each young finds its companion after the load |

## Plan and backlog changes

- Backlog "Juvenile companion (D736)": built, with the acceptance line. BD-20 part E (play) and the owner's sleep point and beds of part C are other packages.
