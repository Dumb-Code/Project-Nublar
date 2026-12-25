# F2.2 fix pass, part 3: the herd findings B1 to B6

S = `/tmp/claude-0/s/710832795560/scratchpad`. Patch: `/tmp/claude-0/s/710832795560/scratchpad/fix3/fix3.patch` (against `S/g6v`, 22 files, 44 hunks; applied to a fresh copy of `S/g6v` it gives `S/fix3/tree` exactly). Tree: `S/fix3/tree`. Broken trees: `S/fix3/badB1`, `S/fix3/badB2`.

**State: all six findings are right and cured. Unit tests are green. The three new GameTests compile but have not run in a game, so B1, B2, B3 (first half) and B4 are not proven in play yet.** `ModGameTestProvider.java` (neoforge) was only parsed, not compiled: `jc.sh` compiles `common` only.

## Per finding

- **B1 done.** `Companion.isAtRestPlace` counts the goal block as arrived; `endRestWalk` clears the walk target when it is a `RestTracker`. It runs at every end of the rest walk, also when the link to the companion ended on the way.
- **B2 done.** `mayLeaveFor`, `needsAllowRest` and `sleepsNow` in `HerdNeeds` take the herd of the adult for a young. `travels`, which goes to the client, answers as before.
  - One addition that the review did not name: in a rest pause of the journey a member gets its sign to lie down at its rest spot, and a young has none. With the plain fix a young would stand awake all night beside a leader that sleeps in a journey pause. So a young may sleep in its window while the leader rests (`sleepsWithLeader`).
  - Side effect to know: a young that was left far behind keeps the bond to its adult, so these stricter limits hold for it too while its old herd walks.
- **B3 done.** `GrazeFollow.isInPen` asks `peek` first; `MOST_OF_A_HERD` is 12. A member with a spot now asks for a measure at its next pick of a spot, not once per second.
- **B4 done.** `dropEndedWalk` at the start of `closeUp` and of `graze`. No new test: both need a live leader, which no unit test has, and the brief asked for no GameTest.
- **B5 done.** `compareAgain` in `DinoGroup.becomeDrag`.
- **B6 done.** At a join, all cells of the removed gap point to the joined one. `gapWith`, `gapAt` and `Place` are package-private now, for the test.

## Unit tests

- `S/g6v`: 4318 ok, 238 failed. `S/fix3/tree`: 4323 ok, 238 failed, the same 238 names.
- Red proof: one tree with all cures taken out (`S/fix3/mut`): 4318 ok, 243 failed. The five more are exactly the new tests:

| Finding | Test | Red with |
| --- | --- | --- |
| B1 | `CompanionTest.aYoungInTheBlockOfItsPlaceHasArrived` | "the far corner" |
| B2 | `HerdNeedsTest.aYoungSleepsOnAJourneyWhileTheLeaderRests` | expected true, was false. It covers only the addition; the herd look-up needs a live animal, so only the GameTests cover it |
| B3 | `RoomRecordsTest.aHerdKeepsTheGroundOfSixBodySizesInTwoPartsOfItsPen` (new file) | "record 0" is stale. It covers the number 12, not `isInPen` |
| B5 | `BandTest.aMemberThatWasCutOffGetsASlotWhenTheJourneyBecomesADrag` | "the last of the order", expected 3 |
| B6 | `GapTurnsTest.afterTwoGapsBecomeOneEachOfTheirCellsBelongsToIt` | "x 4.5" belongs to the old gap |

After that run only one comment, one assert form and the target check of the B1 GameTest changed; the fixed tree was compiled and run again (the numbers above), the tree `mut` was not.

## GameTests to run (none has run)

- On `S/fix3/tree`, all green: `ayoungthatsleptintheblockofitsplacewalksagaininthemorning|atiredyoungoffortypercentgoesonwithitsherdonajourney|athirstyyoungoffortypercentdoesnotleaveajourneyforwater`
- On `S/fix3/badB1`: `ayoungthatsleptintheblockofitsplacewalksagaininthemorning`. Expected red: "it sleeps with the walk target of its way to the rest". ("the scene is wrong" is a fault of the test, not the proof.)
- On `S/fix3/badB2`: `atiredyoungoffortypercentgoesonwithitsherdonajourney|athirstyyoungoffortypercentdoesnotleaveajourneyforwater`. Expected red: "it lies down on the journey" and "it walks to the water" (or "it drinks").
- Neighbours on `S/fix3/tree`: `atnighttheyliesidebyside|thecalfthatrestssecondgoestotheplaceofthefirstone|anemptybarendsthewalktotherest|ayoungoffortypercenthasnoslotandfollowsanadultoftheherd|ayoungtwentyblocksbehindisstillayoungoftheherd|aherdwithayoungoffortypercentgoesroundanoakfenceandallarrive|onanurgenttriptheadultsjumpandoneadultstayswithorcomesbacktotheyoung|aleashedleaderwithitsthirstattwentypercenttakesnoneedwalk|everymemberofafencedherdfindsagrazespotinthepen|asecondpartofapenismeasuredwhilethefirstpartwaitsforitsnewmeasure`

Each new GameTest has an environment of its own, is registered in `GameTestInit` and `ModGameTestProvider`, and has its two JSON files written by hand (limit 1200 ticks each).

## For the lead: a young that stays behind on open ground

Not built. After B2 a calf still lies down below 20 % stamina. By reading: about 380 ticks for sitting down (69), the rest (about 240, from the review) and getting up (69). A herd at 0.13 blocks per tick is about 50 blocks away by then, and a calf follows only within 16.

1. **Smallest clean way: an adult goes back, through `YoungGuard`.** `look` also counts a young as held when it lies down or is more than about 12 blocks from its adult, without a jump on the trail. `nameGuards` and `sendTo` stay as they are. Cost: the early return for a trail with no jump goes, so each travelling herd looks at its young once per 20 ticks, and one adult is out of the line for about 20 seconds. Open point: the two must also catch up. The guard has to walk at the pace of the calf until it is near the herd, which is new code, and it needs a GameTest.
2. **The leader slows down.** `HerdLeading.gather` would count the young too. Few lines, but the slow walk is limited to 200 ticks per journey, less than one rest, so it does not close the hole alone. A longer wait changes a rule that the player sees.
3. **Prevention, cheap, goes with 1 or 2:** the leader starts no roaming journey while a young of the herd has less than 75 % stamina, the rule it has for itself. One loop over the young per try. It does not help on a long journey.

My advice: 3 and 1.

## Files

- Main, in `common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/`: `Companion`, `DinoGroup`, `GapTurns`, `GrazeFollow`, `HerdLeading` (`closeUp`, `graze`), `HerdNeeds`, `RoomRecords` (the constant and the constructor).
- GameTests, in `common/src/main/java/net/dumbcode/projectnublar/gametest/`: `CompanionGameTests`, `HerdYoungGameTests`, `GameTestInit`; and `neoforge/src/main/java/net/dumbcode/projectnublar/datagen/ModGameTestProvider.java`.
- Six JSON files in `common/src/generated/resources/data/projectnublar/test_environment/` and `test_instance/`.
- Unit tests: `BandTest`, `CompanionTest`, `GapTurnsTest`, `HerdNeedsTest`, `RoomRecordsTest` (new).

The likely places where another patch touches the same lines: `RoomRecords` line 41 and 66, `GrazeFollow.isInPen`, and the lists in `GameTestInit` and `ModGameTestProvider`. The unit run on `S/g6v` wrote log files into its `common/logs`; nothing else there changed.

## Plan changes for the controller

- Task 21, needs on a journey: the limits (need below 25 %, rest below 20 % stamina or while the leader rests) hold for the young of the herd too.
- Task 22, room records: a herd keeps 12 records, not 4.
- Task 25, companions: the walk to the rest ends in the goal block, and its walk target goes with it.
- A new question for the lead: "What does the herd do when a young stays behind on open ground?", with the three ways above.
- After the patch is in: `graphify update .`, and the new GameTests in the counts.

# Addition: fix5, the two SHOULDs of `reviews/fix2-fix3.md`

Patch: `/tmp/claude-0/s/710832795560/scratchpad/fix3/fix5.patch`, against a snapshot of `g6x` (`S/fix3/base5`), because `g6x` changed while I worked. Tree `S/fix3/tree5`, broken copies `S/fix3/badS1` and `S/fix3/badS2`. No game has run.

- **SHOULD 1.** `HerdNeeds.herdOf`: a young has the herd of its adult only while that adult is loaded and within the 16 blocks of `CalfFollow`. No unit test: it needs live animals. The GameTest `athirstyyoungoffortypercentdoesnotleaveajourneyforwater` got a last step that puts the young far from the herd. Red without the cure (`badS1`): "it keeps the rules of the journey without its adult".
- **SHOULD 2.** `RoomFills.rulesChanged` holds the start of every measure for `GrowthCurve.PASS_TICKS`. That is in the queue and not in `followRules`, because a measure that waited already before the reload has the same fault. New GameTest `apenismeasuredwiththenewstepafterareload`: a reload gives the step 3, right after a growth pass. Red without the cure (`badS2`): the check "a way to" the top of the 2-high stone, true expected.
- **Notes 7 and 8** done.
- The new GameTest uses the environment that puts species records back; it is in `SPECIES_RECORD_ENVIRONMENTS`, with two JSON files by hand.
