# Task 21 report: journeys

STATUS: done. All but the last patch is in the worktree since 2026-12-24 09:52 UTC. The last one (`t21/p28b.patch`) is in the group tree `asmI`. All runs named here are read, and the reviews of w27 and p28 have no must-fix. Open: the whole check of `asmI`.

**In game:** a herd closes up behind its leader at the end of a journey, and a late member still walks to its place. A day-active herd sets off no more after sunset. A member leaves a journey for water only when it is very thirsty, and for food only when it is very hungry. A raptor pack stays at home while it has prey or other food and water in reach. A herd with a young goes round a fence that the young cannot jump. A herd takes the dry way round a pond; with none it swims behind its leader, who walks up the far bank until all have room, and waits there for up to a minute. An animal that climbed out of the water walks on from the edge.

## What changed

- `S/JourneyState.java`: one `Phase` (`NONE`, `CALLING`, `WALKING`, `WAITING`, `PAUSED`, `GATHERING`, `SETTLING`) in place of the flags. The class and `Phase` are public, the members stay package-private, so `DinoGroup` needs two new reads only (`journey()`, `journeyPhase()`, built by Task 19).
- `S/JourneyPolicy.java` (pure): the night rule, the two looks of a pack, the arrival at a slot, the end of the close-up, how far inland the leader waits, a leg from a given heading on.
- `S/HerdLeading.java`: the tick of a journey in small steps (trail with JUMP and SWIM marks, close-up, need walk, end of a pack journey, water, pause, legs).
- `S/LeaderJourney.java`: the check of a pack, and `LegSearch`, the search for one leg over several ticks with `PathAsk`. One per animal, a field of `Dinosaur`.
- `S/HerdNeeds.java`: `mayLeaveFor(animal, need)` in place of `mayLeaveForNeeds`.
- `S/YoungGuard.java` (new): the adult that stays with a held young, and the lone parent.
- `S/LedgeSearch.java`: the goals lie 2, else 1.5, else 1 body length behind the ledge, else on it. Still one path search for the set.
- `E/Dinosaur.java`: the seven need conditions, the start condition of the hunt roam, the strolls of a parent, `hasWaterInReach`, `hasFoodInReach`, `reachIsLoaded`, two fields. `SetHunting.knowsFeederWithFood` and `EatCarcass.isMeatInRange` are public static now.
- GameTests: `G/JourneyGameTests.java` (26), `G/JourneyWaterGameTests.java` (17: deep water, refused legs, the plateau) and `G/JourneyScenes.java` (the herds, the obstacles and the checks). The brief names the first file only; in one file it had 1,875 lines.
- `ClimbOutOfWater.java` and `ClimbOutGameTests.java` needed no change of mine: the path goes inland by itself, and no test there names the ledge as the end of the way.

## Decisions to know

- **Inland rule (approved by the lead):** the leader walks at least 2 body lengths inland and on until the last slot of the herd lies on land, in the rows for which the ground there has room. One method: `HerdLeading.blocksToWalkInland`. A pack ends no journey while its leader swims: it looks again on the other side.
- **The lone parent keeps no list of young** (agreed with the controller): the bond of `HerdYoung` (Task 31) lasts beyond 16 blocks. `aLoneParentThatJumpedAFenceToDrinkComesBackToItsYoung` proves it at more than 16 blocks.
- **Ruling c), a parent that leads:** when the parent of a held young is the leader, the nearest other adult goes, because the leader would pull the whole herd back. With no other adult in the herd the rule of the lone parent (D1094) holds for the leader: after its journey it goes back to its young before it wanders again (`YoungGuard.tickLeader`; `LeaderJourney` starts nothing until then).
- **Ruling a):** a late member goes on to its slot until it is there, or the stuck ladder has it on its last rung for 60 ticks. One that eats or drinks on its way goes on afterwards. It never gives up by time.
- **Ruling b):** a member whose slot lies behind the start of the trail has arrived when it is no farther from the head of the trail than its slot is, plus 1 block. Until then it walks to the start of the trail.
- **The end of a journey near the far bank:** the leader walks on, away from the water, until the herd has room; where the land is too short, it tries half the way again and again and waits at the far end. The journey then ends at that place, and the ranks stay closed until the next journey.
- **Land between two waters** (ruling of the controller, review W1): with the herd still in the water behind it the leader takes dry legs only. It also drops the rest of a swimming leg when it comes on land. When no dry leg leads on, it makes what room there is, waits there for the herd with the same time limit, and only then swims on (`JourneyState.makesRoom`).
- **A bank with no room** (review W2): a member whose slot lies in the water or behind it goes to the far bank at the end of a journey and has arrived when it is out of the water there (`HerdLeading.shoreFor`). The same place counts while the leader waits (review X1), else the last ones would stand at their slots on the near bank and never cross. Nobody goes back into the river for its slot, and a late one from the near bank swims across.
- **Slots at the end of a journey:** each band goes to its own slots, also when its lead animal is late. The layout stops when the herd begins to graze, so before this fix the slots of a late band stayed where its lead animal swam just then.
- **A swimmer near the place where its leader came out asks for its path onto the bank at once** (`HerdLeading.wayOut`). The steering alone presses it against the bank: only a path starts the climb. It asks through the fallback gate of the herd (2 per tick, 60 ticks between two of one member).
- **`ClimbOutOfWater` in `Dinosaur`:** a new start condition and stop condition: not while the animal swims with its herd (`HerdLeading.swimsWithHerd`), else it would go back to the near bank. After 600 swim ticks, or in water where the leader did not swim, it has the animal again, and the follower asks for no path then: one asker per animal.
- **Two herds that meet** (ruling of the controller): a walk end after a tick in which another animal held the leader does not count as an end with no progress. The leader asks for a new leg. It gets 600 ticks for that from the first hold, and they start anew only when it is at least 0.5 blocks nearer to its target (review Y1: one that is pushed to and fro must end its journey too). The plan gives no time for this, so 600 is a guess (`HELD_LEADER_TICKS`); the longest hold that Task 18 measured is 165 ticks. The look is `HerdMoveControl.isHeldByAnimal` (Task 18).
- **A graze move starts no trip.** `HerdLeading.graze` took each walk of the leader to a place outside the herd area for the walk of a need. The leader's own graze move has its spot inside, but the walk goes to the middle of its block, and at the edge that can lie outside. So a herd with no need set off on an urgent trip now and then (`JourneyPolicy.leadsOutOfArea`).
- The end of a drag closes up too. A pause ends the leg; after it the leader asks a new one to the same target.
- A leader that already swims asks with swimming at once. A known near target has one heading, then the swim search.
- A climb-out path that does not come to its goal counts when it goes over an exit and ends on land.
- Public only for GameTests: `LeaderJourney.makeJourneyDue` and `beginRoamForMissing`, `HerdLeading.lastJourneyEnd` (the text of the log line).

## Values that are guesses

`FIRST_LOOK_KEPT_TICKS` 200 (the first look of a pack is forgotten then), `LAST_RUNG_LOOKS` 12 (60 ticks on the last rung of the stuck ladder end the way of a late member), the window in which a follower may swim (3 blocks behind to 8 ahead of its place on the trail), `LOST_SWIMMER_TICKS` 600 (a swimmer looks for a bank of its own after that), `SHORTEST_LEG` 2 blocks (the leader takes no shorter leg to make room), `HELD_LEADER_TICKS` 600, `EDGE_BLOCKS` 0.9 (a slot nearer than this to the place where the leader came on land is no place to stand). The plan gives 100, 400, 1,200, 40, 1.0 and 1/1.5/2.

## Costs

| Cost | 12 | 20 | 50 | 100 | Grows |
| --- | --- | --- | --- | --- | --- |
| Trail and layout of the leader, per tick | 1 point | 1 | 1 | 1 | constant (the layout is Task 19's) |
| Look for held young, once per 20 ticks, only when the trail has a jump | 12 trail searches | 20 | 50 | 100 | linear in members and young; one compare per tick without a jump |
| Jump limit of a roaming journey, once per 20 ticks | 12 look-ups | 20 | 50 | 100 | linear, average = worst case |
| Close-up, once per 5 ticks for at most 400 ticks | 12 distances | 20 | 50 | 100 | linear |
| Room behind the water, once per 5 ticks until the leader waits | 12 slots | 20 | 50 | 100 | linear; each slot reads the side room of about 5 trail points |
| Wait at the water, once per 5 ticks for at most 1,200 ticks | 12 trail searches | 20 | 50 | 100 | linear; each reads the whole trail (128, 128, 154, 294 points) |
| Path searches of a leg | 1; at most 6 with no dry way, one per tick | same | same | same | constant per herd |
| Check of a pack | 1 entity query per look, 2 looks per 2 to 5 minutes | packs only | | | constant per pack |
| Young of a lone parent | 1 compare per tick, a look per 20 ticks after a jump | | | | per lone adult |

## Lines in files of Task 19 (`TravelFollow`, `TravelOrder`, `DinoGroup`)

Task 19 has put them in:
- `TravelFollow.tick`: first `leaveWater` (new method, `Aim.BANK`): a swimmer goes to `HerdLeading.wayOut` and asks for the path at once; its progress is measured, so one that gets nowhere does not hold its band.
- `TravelFollow.askPathOnTrail`: no ask while `HerdLeading.leavesWaterAlone(animal)`.
- `TravelFollow.walkWithNoSlot`: while the member closes up and has not arrived (`HerdLeading.hasArrived`), it walks to the start of the trail.
- `TravelFollow.tick`, after `leaveWater`: a member that has no slot on the far bank walks to `HerdLeading.shoreFor` (`JourneyState.goesAshore`).
- `TravelOrder.columnBlocks()` and `DinoGroup.columnBlocks()`: the length of the herd as it will stand behind the leader. It lays all rows once more (`settledRows`), by the ground at their slots, and only on a call: once per 5 ticks while the leader has water behind it. The target arcs do not give it, because the slots of a late band lie behind its lead animal.
- `DinoGroup.refreshLayout`: while the herd settles, no lead animal of a band counts as walking along (`AtTheirSlots`), so each band has its own slots.
- `DinoGroup.journey()`, `journeyPhase()`, `journey.forget(member)` in `remove`, `closesRanks()` in the formation rule.

## GameTests beyond the list of the plan

`aHungryPackWithNoPreyStartsARoamingJourneyWhenOneIsDue` (D1117), `aSwimmerWithNoWayOutBehindItsLeaderGoesToAnotherBank`, `aHerdThatArrivesNearTheFarBankWalksOnUntilAllHaveRoom`, `aMemberFarBehindTheStartOfAShortWayComesToTheHerdBeforeItGrazes` (ruling b), `aLeaderWithNoOtherAdultGoesBackToItsYoungAfterItsTrip` (ruling c), `aPackThatFindsACarcassBehindARiverGathersThereBeforeItsJourneyEnds`, `whereTheBankIsNarrowTheLeaderMakesRoomForASingleFile`, `onTheLandBetweenTwoWatersTheLeaderWaitsForAllBeforeItSwimsOn` (review W1), `onABankWithNoRoomNobodyGoesBackIntoTheWaterWhenTheJourneyEnds` (review W2).

## Unit tests

New: `JourneyStateTest`, `YoungGuardTest`, six tests in `HerdNeedsTest`, the pack, night and inland tests in `JourneyPolicyTest`. `aRoamingJourneyStartsOnlyInTheDayWithThreeQuartersStamina` is written again for the night rule. None is removed. No expected value of `DinoGroupTest` changes by this task. Results: see "Runs".

## GameTest lines (for Task 20)

43 tests in two classes. `aherdtakesthedrywayroundapond` has the key `water.swim_cost`, not the path budget.

`GameTestInit`:
```java
        // F2.2: the journeys of a herd.
        TEST_FUNCTIONS.register("agallimimusherdstartsnoroamingjourneyfromsunsettomorning",
                () -> JourneyGameTests::aGallimimusHerdStartsNoRoamingJourneyFromSunsetToMorning);
        TEST_FUNCTIONS.register("ahungryfollowerdoesnotleaveajourneyforwaterandathirstyonedoesnotleaveforfood",
                () -> JourneyGameTests::aHungryFollowerDoesNotLeaveAJourneyForWaterAndAThirstyOneDoesNotLeaveForFood);
        TEST_FUNCTIONS.register("athirstyfollowerthatpassesafeederdoesnotstoptoeat",
                () -> JourneyGameTests::aThirstyFollowerThatPassesAFeederDoesNotStopToEat);
        TEST_FUNCTIONS.register("athirstyfollowerdrinksandthenwalksbacktoitsslot",
                () -> JourneyGameTests::aThirstyFollowerDrinksAndThenWalksBackToItsSlot);
        TEST_FUNCTIONS.register("theleaderofaroamingjourneyhasthesameruleandaleaderonitsownneedwalkgoeson",
                () -> JourneyGameTests::theLeaderOfARoamingJourneyHasTheSameRuleAndALeaderOnItsOwnNeedWalkGoesOn);
        TEST_FUNCTIONS.register("onanurgenttriptowatertheleaderpassesafeederwithitshungeratthirtypercentandeatsthereattwenty",
                () -> JourneyGameTests::onAnUrgentTripToWaterTheLeaderPassesAFeederWithItsHungerAtThirtyPercentAndEatsThereAtTwenty);
        TEST_FUNCTIONS.register("adraggedleaderwithitsthirstatthirtypercentstartsnowalktowaterandattwentypercentitdoesandtheherdfollowsthatwalk",
                () -> JourneyGameTests::aDraggedLeaderWithItsThirstAtThirtyPercentStartsNoWalkToWaterAndAtTwentyPercentItDoesAndTheHerdFollowsThatWalk);
        TEST_FUNCTIONS.register("aleashedleaderwithitsthirstattwentypercenttakesnoneedwalk",
                () -> JourneyGameTests::aLeashedLeaderWithItsThirstAtTwentyPercentTakesNoNeedWalk);
        TEST_FUNCTIONS.register("afterajourneyeverymemberofafiveanimalgallimimusherdstandswithinoneblockofitsslot",
                () -> JourneyGameTests::afterAJourneyEveryMemberOfAFiveAnimalGallimimusHerdStandsWithinOneBlockOfItsSlot);
        TEST_FUNCTIONS.register("amemberfarbehindthestartofashortwaycomestotheherdbeforeitgrazes",
                () -> JourneyGameTests::aMemberFarBehindTheStartOfAShortWayComesToTheHerdBeforeItGrazes);
        TEST_FUNCTIONS.register("arearmemberthatisheldandfreedlatestillreachesitsslotandthelognamesthecloseup",
                () -> JourneyGameTests::aRearMemberThatIsHeldAndFreedLateStillReachesItsSlotAndTheLogNamesTheCloseUp);
        TEST_FUNCTIONS.register("aleaderheldbyamemberthatnevermovestakesanotherheadingandgoeson",
                () -> JourneyGameTests::aLeaderHeldByAMemberThatNeverMovesTakesAnotherHeadingAndGoesOn);
        TEST_FUNCTIONS.register("afedraptorpackwithpreyandwaterinreachstartsnojourneyoverthelongestintervalanditsleaderstillmovesinitsarea",
                () -> JourneyGameTests::aFedRaptorPackWithPreyAndWaterInReachStartsNoJourneyOverTheLongestIntervalAndItsLeaderStillMovesInItsArea);
        TEST_FUNCTIONS.register("araptorpackwithnowaterinreachstartsajourneythoughnoanimalisthirsty",
                () -> JourneyGameTests::aRaptorPackWithNoWaterInReachStartsAJourneyThoughNoAnimalIsThirsty);
        TEST_FUNCTIONS.register("araptorpackwithnopreynocarcassandnofeederfoodinreachstartsajourneythoughnoanimalishungry",
                () -> JourneyGameTests::aRaptorPackWithNoPreyNoCarcassAndNoFeederFoodInReachStartsAJourneyThoughNoAnimalIsHungry);
        TEST_FUNCTIONS.register("afeederthatholdsonlyplantsisnofoodforaraptorpack",
                () -> JourneyGameTests::aFeederThatHoldsOnlyPlantsIsNoFoodForARaptorPack);
        TEST_FUNCTIONS.register("apackjourneyforwaterendswhenwatercomesintoreachandthepacksettlesthere",
                () -> JourneyGameTests::aPackJourneyForWaterEndsWhenWaterComesIntoReachAndThePackSettlesThere);
        TEST_FUNCTIONS.register("apackleaderonaroamingjourneystartsnohuntroamandahuntoftheleaderendsthejourney",
                () -> JourneyGameTests::aPackLeaderOnARoamingJourneyStartsNoHuntRoamAndAHuntOfTheLeaderEndsTheJourney);
        TEST_FUNCTIONS.register("ahungrypackwithnopreystartsaroamingjourneywhenoneisdue",
                () -> JourneyGameTests::aHungryPackWithNoPreyStartsARoamingJourneyWhenOneIsDue);
        TEST_FUNCTIONS.register("apackattheedgeoftheloadedlandstartsnojourneyforwhatitcannotknow",
                () -> JourneyGameTests::aPackAtTheEdgeOfTheLoadedLandStartsNoJourneyForWhatItCannotKnow);
        TEST_FUNCTIONS.register("alonegallimimuswithayoungwandersroundanoakfenceandnotoverit",
                () -> JourneyGameTests::aLoneGallimimusWithAYoungWandersRoundAnOakFenceAndNotOverIt);
        TEST_FUNCTIONS.register("aloneparentthatjumpedafencetodrinkcomesbacktoitsyoung",
                () -> JourneyGameTests::aLoneParentThatJumpedAFenceToDrinkComesBackToItsYoung);
        TEST_FUNCTIONS.register("aherdwithayoungoffortypercentgoesroundanoakfenceandallarrive",
                () -> JourneyGameTests::aHerdWithAYoungOfFortyPercentGoesRoundAnOakFenceAndAllArrive);
        TEST_FUNCTIONS.register("onanurgenttriptheadultsjumpandoneadultstayswithorcomesbacktotheyoung",
                () -> JourneyGameTests::onAnUrgentTripTheAdultsJumpAndOneAdultStaysWithOrComesBackToTheYoung);
        TEST_FUNCTIONS.register("aleaderwithnootheradultgoesbacktoitsyoungafteritstrip",
                () -> JourneyGameTests::aLeaderWithNoOtherAdultGoesBackToItsYoungAfterItsTrip);
        TEST_FUNCTIONS.register("aleadergoesbackoverthefencetoayoungthatleansonittoo",
                () -> JourneyGameTests::aLeaderGoesBackOverTheFenceToAYoungThatLeansOnItToo);
        TEST_FUNCTIONS.register("aherdtakesthedrywayroundapond",
                () -> JourneyWaterGameTests::aHerdTakesTheDryWayRoundAPond);
        TEST_FUNCTIONS.register("apaththatendsatthewaterisnodrywayandtheleadertriesthenextheading",
                () -> JourneyWaterGameTests::aPathThatEndsAtTheWaterIsNoDryWayAndTheLeaderTriesTheNextHeading);
        TEST_FUNCTIONS.register("alegsearchthatisrefusedkeepsitsheadingandisaskedagain",
                () -> JourneyWaterGameTests::aLegSearchThatIsRefusedKeepsItsHeadingAndIsAskedAgain);
        TEST_FUNCTIONS.register("afirstlegthatisrefusedfortenticksafterthecalldoesnotendthejourney",
                () -> JourneyWaterGameTests::aFirstLegThatIsRefusedForTenTicksAfterTheCallDoesNotEndTheJourney);
        TEST_FUNCTIONS.register("alegthatisrefusedfortenticksbetweentwolegscountsnopathend",
                () -> JourneyWaterGameTests::aLegThatIsRefusedForTenTicksBetweenTwoLegsCountsNoPathEnd);
        TEST_FUNCTIONS.register("aleaderthatleavesaroaminglegforwaterfindsitswaywithnojourneylimits",
                () -> JourneyWaterGameTests::aLeaderThatLeavesARoamingLegForWaterFindsItsWayWithNoJourneyLimits);
        TEST_FUNCTIONS.register("withnodrywayaherdofthreebandsswimsbehindtheleaderandtheleaderwalksononlywheneverybandandyoungisacross",
                () -> JourneyWaterGameTests::withNoDryWayAHerdOfThreeBandsSwimsBehindTheLeaderAndTheLeaderWalksOnOnlyWhenEveryBandAndYoungIsAcross);
        TEST_FUNCTIONS.register("aherdthatarrivesnearthefarbankwalksonuntilallhaveroom",
                () -> JourneyWaterGameTests::aHerdThatArrivesNearTheFarBankWalksOnUntilAllHaveRoom);
        TEST_FUNCTIONS.register("wherethebankisnarrowtheleadermakesroomforasinglefile",
                () -> JourneyWaterGameTests::whereTheBankIsNarrowTheLeaderMakesRoomForASingleFile);
        TEST_FUNCTIONS.register("onthelandbetweentwowaterstheleaderwaitsforallbeforeitswimson",
                () -> JourneyWaterGameTests::onTheLandBetweenTwoWatersTheLeaderWaitsForAllBeforeItSwimsOn);
        TEST_FUNCTIONS.register("aleaderwhosewalkendsasitclimbsoutwaitsonthelandbetweentwowaterstoo",
                () -> JourneyWaterGameTests::aLeaderWhoseWalkEndsAsItClimbsOutWaitsOnTheLandBetweenTwoWatersToo);
        TEST_FUNCTIONS.register("onabankwithnoroomnobodygoesbackintothewaterwhenthejourneyends",
                () -> JourneyWaterGameTests::onABankWithNoRoomNobodyGoesBackIntoTheWaterWhenTheJourneyEnds);
        TEST_FUNCTIONS.register("whentherearbandisheldbeyondthegathertimethejourneyendsonthefarbankandtheleadertakesnofurtherleg",
                () -> JourneyWaterGameTests::whenTheRearBandIsHeldBeyondTheGatherTimeTheJourneyEndsOnTheFarBankAndTheLeaderTakesNoFurtherLeg);
        TEST_FUNCTIONS.register("apackthatfindsacarcassbehindarivergatherstherebeforeitsjourneyends",
                () -> JourneyWaterGameTests::aPackThatFindsACarcassBehindARiverGathersThereBeforeItsJourneyEnds);
        TEST_FUNCTIONS.register("aswimmerwithnowayoutbehinditsleadergoestoanotherbank",
                () -> JourneyWaterGameTests::aSwimmerWithNoWayOutBehindItsLeaderGoesToAnotherBank);
        TEST_FUNCTIONS.register("ananimalthatclimbedoutstandsabodylengthfromtheedgewithinonehundredticks",
                () -> JourneyWaterGameTests::anAnimalThatClimbedOutStandsABodyLengthFromTheEdgeWithinOneHundredTicks);
        TEST_FUNCTIONS.register("aherdonaplateaukeepseverymemberontopandeachlegpointwithineightblocksofheight",
                () -> JourneyWaterGameTests::aHerdOnAPlateauKeepsEveryMemberOnTopAndEachLegPointWithinEightBlocksOfHeight);
```

`ModGameTestProvider`, `TESTS`:
```java
            // The journeys of a herd (F2.2), registered by GameTestInit.
            new TestEntry("agallimimusherdstartsnoroamingjourneyfromsunsettomorning", HerdScenes.FIELD, 1200, environment("agallimimusherdstartsnoroamingjourneyfromsunsettomorning"), true, true),
            trackTest("ahungryfollowerdoesnotleaveajourneyforwaterandathirstyonedoesnotleaveforfood", 2000),
            trackTest("athirstyfollowerthatpassesafeederdoesnotstoptoeat", 1000),
            trackTest("athirstyfollowerdrinksandthenwalksbacktoitsslot", 2000),
            trackTest("theleaderofaroamingjourneyhasthesameruleandaleaderonitsownneedwalkgoeson", 2400),
            trackTest("onanurgenttriptowatertheleaderpassesafeederwithitshungeratthirtypercentandeatsthereattwenty", 2400),
            trackTest("adraggedleaderwithitsthirstatthirtypercentstartsnowalktowaterandattwentypercentitdoesandtheherdfollowsthatwalk", 2400),
            trackTest("aleashedleaderwithitsthirstattwentypercenttakesnoneedwalk", 1200),
            trackTest("afterajourneyeverymemberofafiveanimalgallimimusherdstandswithinoneblockofitsslot", 2400),
            trackTest("amemberfarbehindthestartofashortwaycomestotheherdbeforeitgrazes", 2400),
            trackTest("arearmemberthatisheldandfreedlatestillreachesitsslotandthelognamesthecloseup", 3000),
            trackTest("aleaderheldbyamemberthatnevermovestakesanotherheadingandgoeson", 2400),
            new TestEntry("afedraptorpackwithpreyandwaterinreachstartsnojourneyoverthelongestintervalanditsleaderstillmovesinitsarea", HerdScenes.FIELD, 6400, environment("afedraptorpackwithpreyandwaterinreachstartsnojourneyoverthelongestintervalanditsleaderstillmovesinitsarea"), true, true),
            new TestEntry("araptorpackwithnowaterinreachstartsajourneythoughnoanimalisthirsty", HerdScenes.FIELD, 600, environment("araptorpackwithnowaterinreachstartsajourneythoughnoanimalisthirsty"), true, true),
            new TestEntry("araptorpackwithnopreynocarcassandnofeederfoodinreachstartsajourneythoughnoanimalishungry", HerdScenes.FIELD, 600, environment("araptorpackwithnopreynocarcassandnofeederfoodinreachstartsajourneythoughnoanimalishungry"), true, true),
            new TestEntry("afeederthatholdsonlyplantsisnofoodforaraptorpack", HerdScenes.FIELD, 1200, environment("afeederthatholdsonlyplantsisnofoodforaraptorpack"), true, true),
            new TestEntry("apackjourneyforwaterendswhenwatercomesintoreachandthepacksettlesthere", HerdScenes.FIELD, 3000, environment("apackjourneyforwaterendswhenwatercomesintoreachandthepacksettlesthere"), true, true),
            new TestEntry("apackleaderonaroamingjourneystartsnohuntroamandahuntoftheleaderendsthejourney", HerdScenes.FIELD, 2400, environment("apackleaderonaroamingjourneystartsnohuntroamandahuntoftheleaderendsthejourney"), true, true),
            new TestEntry("ahungrypackwithnopreystartsaroamingjourneywhenoneisdue", HerdScenes.FIELD, 1200, environment("ahungrypackwithnopreystartsaroamingjourneywhenoneisdue"), true, true),
            new TestEntry("apackattheedgeoftheloadedlandstartsnojourneyforwhatitcannotknow", HerdScenes.FIELD, 400, environment("apackattheedgeoftheloadedlandstartsnojourneyforwhatitcannotknow"), true, true),
            ownGrowthTest("alonegallimimuswithayoungwandersroundanoakfenceandnotoverit", 6000),
            trackTest("aloneparentthatjumpedafencetodrinkcomesbacktoitsyoung", 3000),
            trackTest("aherdwithayoungoffortypercentgoesroundanoakfenceandallarrive", 2400),
            trackTest("onanurgenttriptheadultsjumpandoneadultstayswithorcomesbacktotheyoung", 2400),
            trackTest("aleaderwithnootheradultgoesbacktoitsyoungafteritstrip", 3000),
            trackTest("aleadergoesbackoverthefencetoayoungthatleansonittoo", 3000),
            trackTest("aherdtakesthedrywayroundapond", 2400),
            new TestEntry("apaththatendsatthewaterisnodrywayandtheleadertriesthenextheading", HerdScenes.FIELD, 1200, environment("apaththatendsatthewaterisnodrywayandtheleadertriesthenextheading"), true, true),
            trackTest("alegsearchthatisrefusedkeepsitsheadingandisaskedagain", 800),
            trackTest("afirstlegthatisrefusedfortenticksafterthecalldoesnotendthejourney", 2400),
            trackTest("alegthatisrefusedfortenticksbetweentwolegscountsnopathend", 2400),
            trackTest("aleaderthatleavesaroaminglegforwaterfindsitswaywithnojourneylimits", 2400),
            trackTest("withnodrywayaherdofthreebandsswimsbehindtheleaderandtheleaderwalksononlywheneverybandandyoungisacross", 5000),
            trackTest("aherdthatarrivesnearthefarbankwalksonuntilallhaveroom", 4000),
            trackTest("wherethebankisnarrowtheleadermakesroomforasinglefile", 6000),
            trackTest("onthelandbetweentwowaterstheleaderwaitsforallbeforeitswimson", 5000),
            trackTest("aleaderwhosewalkendsasitclimbsoutwaitsonthelandbetweentwowaterstoo", 5000),
            trackTest("onabankwithnoroomnobodygoesbackintothewaterwhenthejourneyends", 4000),
            trackTest("whentherearbandisheldbeyondthegathertimethejourneyendsonthefarbankandtheleadertakesnofurtherleg", 6000),
            trackTest("apackthatfindsacarcassbehindarivergatherstherebeforeitsjourneyends", 4000),
            trackTest("aswimmerwithnowayoutbehinditsleadergoestoanotherbank", 2400),
            ownGrowthTest("ananimalthatclimbedoutstandsabodylengthfromtheedgewithinonehundredticks", 1200),
            new TestEntry("aherdonaplateaukeepseverymemberontopandeachlegpointwithineightblocksofheight", HerdScenes.FIELD, 3400, environment("aherdonaplateaukeepseverymemberontopandeachlegpointwithineightblocksofheight"), true, true),
```

`CLOCK_ENVIRONMENTS` (they set the day time forward):
```java
                    environment("agallimimusherdstartsnoroamingjourneyfromsunsettomorning"),
                    environment("afedraptorpackwithpreyandwaterinreachstartsnojourneyoverthelongestintervalanditsleaderstillmovesinitsarea"),
                    environment("araptorpackwithnowaterinreachstartsajourneythoughnoanimalisthirsty"),
                    environment("araptorpackwithnopreynocarcassandnofeederfoodinreachstartsajourneythoughnoanimalishungry"),
                    environment("afeederthatholdsonlyplantsisnofoodforaraptorpack"),
                    environment("apackjourneyforwaterendswhenwatercomesintoreachandthepacksettlesthere"),
                    environment("apackleaderonaroamingjourneystartsnohuntroamandahuntoftheleaderendsthejourney"),
                    environment("ahungrypackwithnopreystartsaroamingjourneywhenoneisdue"),
                    environment("apackattheedgeoftheloadedlandstartsnojourneyforwhatitcannotknow"),
                    environment("apackthatfindsacarcassbehindarivergatherstherebeforeitsjourneyends"),
```

`SERVER_CONFIG_ENVIRONMENTS`:
```java
                    Map.entry(environment("aherdtakesthedrywayroundapond"),
                            new ServerConfigTestEnvironment("water.swim_cost", "0.01")),
                    Map.entry(environment("alegsearchthatisrefusedkeepsitsheadingandisaskedagain"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("afirstlegthatisrefusedfortenticksafterthecalldoesnotendthejourney"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("alegthatisrefusedfortenticksbetweentwolegscountsnopathend"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
```

`SPECIES_RECORD_ENVIRONMENTS`:
```java
                    environment("withnodrywayaherdofthreebandsswimsbehindtheleaderandtheleaderwalksononlywheneverybandandyoungisacross"),
                    environment("aherdthatarrivesnearthefarbankwalksonuntilallhaveroom"),
                    environment("wherethebankisnarrowtheleadermakesroomforasinglefile"),
                    environment("onthelandbetweentwowaterstheleaderwaitsforallbeforeitswimson"),
                    environment("aleaderwhosewalkendsasitclimbsoutwaitsonthelandbetweentwowaterstoo"),
                    environment("onabankwithnoroomnobodygoesbackintothewaterwhenthejourneyends"),
                    environment("whentherearbandisheldbeyondthegathertimethejourneyendsonthefarbankandtheleadertakesnofurtherleg"),
```

## Which fault turns each test red

Each fault is a small change of the production code in a copy of the tree (`t21/mut.py <tree> <A to O>` in the scratch folder). "Runs" says how the tests end with the final code.

| Test | Fault | Tree and result |
| --- | --- | --- |
| `aGallimimusHerdStartsNoRoamingJourneyFromSunsetToMorning` | sunset does not count | nA red |
| `aHungryFollowerDoesNotLeaveAJourneyForWaterAndAThirstyOneDoesNotLeaveForFood` | both needs below 70 % let it go; nobody leaves for a need of its own | nA red, nE2 red |
| `aThirstyFollowerThatPassesAFeederDoesNotStopToEat` | both needs below 70 % let it go | nA red |
| `aThirstyFollowerDrinksAndThenWalksBackToItsSlot` | nobody leaves for a need of its own | nE2 red |
| `theLeaderOfARoamingJourneyHasTheSameRuleAndALeaderOnItsOwnNeedWalkGoesOn` | both needs below 70 % let it go | nA red |
| `onAnUrgentTripToWaterTheLeaderPassesAFeederWithItsHungerAtThirtyPercentAndEatsThereAtTwenty` | both needs below 70 % let it go | nA red |
| `aDraggedLeaderWithItsThirstAtThirtyPercentStartsNoWalkToWaterAndAtTwentyPercentItDoesAndTheHerdFollowsThatWalk` | both needs below 70 % let it go; nobody leaves for a need of its own | nA red, nE2 red |
| `aLeashedLeaderWithItsThirstAtTwentyPercentTakesNoNeedWalk` | a leashed leader keeps the walk of its need | pG2 red |
| `afterAJourneyEveryMemberOfAFiveAnimalGallimimusHerdStandsWithinOneBlockOfItsSlot` | each member counts as arrived | nA red |
| `aMemberFarBehindTheStartOfAShortWayComesToTheHerdBeforeItGrazes` | each member counts as arrived | nA red |
| `aRearMemberThatIsHeldAndFreedLateStillReachesItsSlotAndTheLogNamesTheCloseUp` | each member counts as arrived | nA red |
| `aLeaderHeldByAMemberThatNeverMovesTakesAnotherHeadingAndGoesOn` | a held leader takes the same heading again | nP5 red |
| `aFedRaptorPackWithPreyAndWaterInReachStartsNoJourneyOverTheLongestIntervalAndItsLeaderStillMovesInItsArea` | a pack always misses something | nA red |
| `aRaptorPackWithNoWaterInReachStartsAJourneyThoughNoAnimalIsThirsty` | a pack never misses anything | nB red |
| `aRaptorPackWithNoPreyNoCarcassAndNoFeederFoodInReachStartsAJourneyThoughNoAnimalIsHungry` | a pack never misses anything | nB red |
| `aFeederThatHoldsOnlyPlantsIsNoFoodForARaptorPack` | a pack always, and never, misses something | nA red, nB red |
| `aPackJourneyForWaterEndsWhenWaterComesIntoReachAndThePackSettlesThere` | what was missing is never found | nC red |
| `aPackLeaderOnARoamingJourneyStartsNoHuntRoamAndAHuntOfTheLeaderEndsTheJourney` | the leader roams for prey on its journey, and a hunt does not end it | nC red |
| `aHungryPackWithNoPreyStartsARoamingJourneyWhenOneIsDue` | the hunt roam comes before the check | nC red |
| `aPackAtTheEdgeOfTheLoadedLandStartsNoJourneyForWhatItCannotKnow` | land that is not loaded counts as missing | pA red |
| `aLoneGallimimusWithAYoungWandersRoundAnOakFenceAndNotOverIt` | its strolls have no jump limit | nB red |
| `aLoneParentThatJumpedAFenceToDrinkComesBackToItsYoung` | no way back for a lone parent | nB red |
| `aHerdWithAYoungOfFortyPercentGoesRoundAnOakFenceAndAllArrive` | no jump limit on a leg | nA red |
| `onAnUrgentTripTheAdultsJumpAndOneAdultStaysWithOrComesBackToTheYoung` | no adult is named for a held young | pG2 red |
| `aLeaderWithNoOtherAdultGoesBackToItsYoungAfterItsTrip` | no way back for a leader | nB red |
| `aLeaderGoesBackOverTheFenceToAYoungThatLeansOnItToo` | the way back leads to the block of the young, also when that is a fence | g4p2 red |
| `aHerdTakesTheDryWayRoundAPond` | a leg may swim at once | pG2 red |
| `aPathThatEndsAtTheWaterIsNoDryWayAndTheLeaderTriesTheNextHeading` | a leg may swim at once, and a part of the way is enough | nB red |
| `aLegSearchThatIsRefusedKeepsItsHeadingAndIsAskedAgain` | a refused search counts as no way | nA red |
| `aFirstLegThatIsRefusedForTenTicksAfterTheCallDoesNotEndTheJourney` | a refused search counts as no way | nA red |
| `aLegThatIsRefusedForTenTicksBetweenTwoLegsCountsNoPathEnd` | a refused search counts as no way | nA red |
| `aLeaderThatLeavesARoamingLegForWaterFindsItsWayWithNoJourneyLimits` | the limits of a leg hold for every walk | nB red |
| `withNoDryWayAHerdOfThreeBandsSwimsBehindTheLeaderAndTheLeaderWalksOnOnlyWhenEveryBandAndYoungIsAcross` | the leader waits 2 body lengths from the water, whatever room the herd needs; it does not wait at all | nD red, nA red |
| `aHerdThatArrivesNearTheFarBankWalksOnUntilAllHaveRoom` | no walk to make room; only 2 body lengths | nC red, nD red |
| `whereTheBankIsNarrowTheLeaderMakesRoomForASingleFile` | the room is measured where a late band walks, not at its slots | nJ red |
| `onTheLandBetweenTwoWatersTheLeaderWaitsForAllBeforeItSwimsOn` | with water behind it the leader takes a leg that may swim; while it waits each member goes to its slot | nL red, nN red |
| `aLeaderWhoseWalkEndsAsItClimbsOutWaitsOnTheLandBetweenTwoWatersToo` | an open search is not made dry at the landing | nQ red |
| `onABankWithNoRoomNobodyGoesBackIntoTheWaterWhenTheJourneyEnds` | each member goes to its slot, also into the water; it does so while the leader waits; a slot at the edge counts as land | nM red, nN red, nO red |
| `whenTheRearBandIsHeldBeyondTheGatherTimeTheJourneyEndsOnTheFarBankAndTheLeaderTakesNoFurtherLeg` | the wait has no end; a late member that drinks is late no more; a late band has its slots behind its lead animal at the end | nC red, nH red, nK red |
| `aPackThatFindsACarcassBehindARiverGathersThereBeforeItsJourneyEnds` | the check at a leg ends the journey at once | pF red |
| `aSwimmerWithNoWayOutBehindItsLeaderGoesToAnotherBank` | a lost swimmer never looks for a bank of its own | nC red |
| `anAnimalThatClimbedOutStandsABodyLengthFromTheEdgeWithinOneHundredTicks` | the goal of the climb-out is the ledge | nA red |
| `aHerdOnAPlateauKeepsEveryMemberOnTopAndEachLegPointWithinEightBlocksOfHeight` | no height limit for the point of a leg, and a part of the way is enough | nB red |

## Runs

- Unit tests: `JourneyPolicyTest`, `HerdNeedsTest`, `JourneyStateTest`, `YoungGuardTest`, `DinoGroupTest`, `HerdYoungTest`, `TravelOrderTest`, `DinosaurFieldsTest`: 271 of 271 on the tree w29 (asmH, fix12 and p28b), with `BandTest`, `LeaderTrailTest`, `MateViewTest` and `TrunkGapTest`. `ArchitectureTest`: 3 of 3 on w29, the store unchanged.
- GameTests on Fabric, tree w5 (run t21g): 65 of 65: my 36 of that time, all climb-out tests and `aherdofvelociraptorsgoesoveranoakfence`, which did not change.
- Tree w9 (run t21k): 64 of 66. The two red ones were bounds of my tests that were too tight, and they are changed:
  - `aPackJourneyForWater...` settled after 10.7 blocks, and the test asked for more than 12. The reach of 20 blocks holds along each axis, so on a slanted way water is in reach after 10 blocks.
  - `aPackThatFinds...` gathered 8.3 blocks from the river, and the test asked for 9 (2 body lengths are 9.2). The trail has one point per block, so the measured way can be up to a block shorter. The three runs of nD show the same (9.3 to 10.0 for 10.3).
- Tree w11 (runs t21m1 and t21m2): 35 of 37 and 36 of 37. The test of the held rear band failed in both, and the fed raptor pack in the first.
  - The rear band: a real bug, which a player would see. The run t21d2 of the tree w12d (the same code, with a trace) shows it: a late band had its slots behind its lead animal, wherever that was, and the layout stops when the herd begins to graze. The lead animal swam at that moment, so the last slot lay in the river at x 27.9. The member swam over it, counted as arrived and was late no more. In t21m1 one was still in the river after 3,500 ticks; I think that its slot lay on the wrong bank. Fixed: at the end of a journey each band has its own slots, and a swimmer has not arrived. The same reading showed that a narrow bank makes the herd longer than the leader thought. Fixed too, with the test `whereTheBankIsNarrow...`.
  - A late member that ate or drank on its way lost its slot too (found by reading, proven by the fault tree nH). Fixed.
  - The fed pack: a real bug, found with the message of the joint run (asm3n): an urgent trip to the middle of a block 9.618 blocks from the centre, where the area has a radius of 9.605. That is the leader's own graze move. The cause is read from the numbers of the message and the code, not from a trace. Fixed.
- The fault tree nC showed one more real bug: after a slanted jump a young farther along the fence counted as one on the other side, so a leader with no other adult stayed outside the fence. Fixed in `YoungGuard`, with the unit test `aYoungFartherAlongTheFenceIsStillBehindASlantedJump`.
- Tree w13 (run t21o1): 37 of 37.
- Tree w14: the five river tests are green (run t21p1), and so are all 38 tests of that time (run t21q1). Its fault trees nJ and nK are red as wanted.
- The cause, from the traced red run w17d1: once all are across, a member with no place on the bank still walks toward the one common goal, the place of the leader. The crowd is in the way, so its own steering takes it round, back over the edge, and the water was open for it. It went back 1.2 blocks in 18 ticks. No side step, no unstack and no push took part. In the green run nOd1 the unstack took one back 0.8 blocks as well. Fixed in w18 for all of these moves.
- Tree w18: the bank green in x1, x2 and x3, the 7 water tests green in y1 and y2; of all 40 only `onTheLandBetween...` red (yall), 39 green.
- That red one: traced on the tree w20, strip1 green, strip3 red with the same end. Cause and change: see "New since the tree w20".
- Tree w19: the 7 water tests green (z0), the bank green in z1, z2 and z3.
- Tree w21: the strip green in b1, b2 and b3; the 8 water tests green in a1; in a2 the narrow bank red. That was the question of the test and not the turn (n1 to n4, traced): see "Open". Corrected in w24.
- The new test of the held leader was red on w21, w22, w23 and the fault trees nP2 and nP3, first because of its scene and then because of its first question; w23h shows by its trace that the turn works. With the question corrected: w25 green 4 of 4 (f1), the fault tree nP5 red with SETTLING on tick 932.
- The narrow bank on w24: 4 of 4 green (e1).
- The land between two waters: red in c1 (w22) and in one of ten copies of w23d (d2) with a message that hid the first one. Cause and cure: see "New since the tree w25". The fault tree nQ is red on tick 943 with "one is still in the first river, at x 26.3" (the leader is over both rivers and that one is not); c1 failed at about the same tick. Tree w27: the new scene green (climbw27), the scene without it 5 of 5 green (g1).
- Tree w27, five more copies of that scene: green (g2), so 10 of 10 with the cure. All water tests with five copies of it: 11 of 11 green (gw).
- `aLeaderWithNoOtherAdult...` on Task 19's fix10: red once in g4x1 and in 2 of 24 traced copies (g4y2). Cause and cure: see "New since the tree w27".
- With p28 on asmH and fix12: the old scene 8 of 8 and the new one 6 of 6 green (g4p1); without the cure the new one 2 of 2 red, with the leader outside the fence (g4p2).
- p28b (the two notes of its review) has only its unit tests so far; its GameTests are in the whole check of `asmI`, which was not over when this was written.


## Differences from the plan

1. After the water the leader walks on until the last slot of the herd lies on land, at least 2 body lengths (the plan says 2 body lengths). Approved by the lead on 2026-12-24.
2. A journey whose target lies near the far bank does not end at the target: the leader makes room for the herd first. The plan has no line for this.
3. The lone parent keeps no list of its young; the bond of Task 31 does that. Agreed with the controller.
4. A late member that eats or drinks on its way stays late until it is at its slot. One on the last rung of the stuck ladder for 60 ticks gives up. Both are rulings of the controller.
5. The leader of a herd is not named as the adult that goes back to a young, also when it is the parent (ruling c).
6. `ClimbOutOfWater` has a start and a stop condition in `Dinosaur` that the plan does not name.
7. A follower asks for its path out of the water at once, not when it is stuck (30 lines in Task 19's `TravelFollow`).
8. In Task 19's files, agreed with Task 19 (`t21/tf2.py`): `TravelOrder.columnBlocks` lays the rows as the herd will stand, `DinoGroup.refreshLayout` gives each band its own slots at the end of a journey, and `BandTest` has two tests for them.
9. On land between two waters the leader waits for the herd before it swims on, also where that land is too short for all. On a bank with no room the members stand where they came out, and not at their slots. Rulings of the controller after the reviews of w14 and w15.
10. A herd whose journey ends with deep water still on its trail stays one short column until the next journey, so that no slot lies in the water. A swimmer never counts as arrived.
11. A leader that another animal holds does not end its journey for 600 ticks without getting nearer to its target (ruling of the controller, review Y1).
12. Two more files in `G`: `JourneyWaterGameTests` and `JourneyScenes`. 11 more GameTests than the plan lists.
13. A leader that another animal held until its walk ended begins the next leg with the next of its five headings (ruling of the controller).

## Plan and backlog changes

- The steps of Task 21 can be ticked.
- "Young at a fence (A9)" and "Close up (D478)" in the plan text need points 4 and 5 above.
- For the playtest: a Gallimimus swims 0.02 blocks per tick, so 6 blocks of water take about 300 ticks for each band. By my estimate (not run) a herd of 100 in nine bands does not cross a wide river inside the 1,200 ticks: then the journey ends on the far bank and the bands come on, as decided.

- Backlog, outside this task: `SoloHuntRoamBehaviour.getTargetPos` (line 109) loads chunks near the end of the loaded land, because vanilla's search for a random place reads blocks up to 40 blocks away. `ChunkLoadWatch` reported it in the fault tree nC, where the leader roamed for prey.

## New since the tree w27 (`t21/p28b.patch` on asmH and `t19/fix12.patch`)

- Fault, from the traced red copies x5 and x7 of g4y2: a small young leaned so far into the fence that its middle lay in the block of the fence (x 13.02 and 13.03). The way back of its adult led to that block, so the adult jumped onto the fence and stopped there. It took the young for one on its own side and forgot it. A third copy (x13) had the same and was green by chance; the other 21 did not.
- Now the way back ends in the nearest free block beside the obstacle, on the side where the young stands (`YoungGuard.blockOf`, `besideObstacle`). The look for a young behind the jump asks the same block.
- New GameTest `aLeaderGoesBackOverTheFenceToAYoungThatLeansOnItToo`: the scene sets the young into that block. Two unit tests.
- When the young moves during the walk: the goal is a free block each time a path is planned, and a new path is planned only after the young moved more than 2 blocks, so the walk does not end on the fence.
- Slab: one under the young is no obstacle, because it is not higher than its feet (unit test).
- Wall and closed gate: the same as a fence, 1.5 blocks high. An open gate has no shape, so it is no obstacle (read in vanilla's code; the reviewer ran the real shapes).
- Closed door and open trapdoor: they stand at the edge of their block, so the side is told by the middle of the shape and not of the block (review P1, unit test).
- Two fences in a corner: the goal is the block across the corner when both neighbours are fences (unit test).
- Limit: with no free block round the young, or with no room for the adult in it, the way back leads to the block of the young as before.

## New since the tree w25 (`t21/p26.py`, `t21/p27.py`)

- Fault: in about 1 of 10 runs the leader did not wait on the land between two rivers and swam on without its herd. Its walk ended while it climbed out, so it opened the search for the next leg before it stood on land. At the landing only a leg that already swims was replaced, not an open search.
- Now an open search is made a dry one too (`LegSearch.mayLeadIntoWater`).
- New GameTest `aLeaderWhoseWalkEndsAsItClimbsOutWaitsOnTheLandBetweenTwoWatersToo`: the scene ends the walk in that moment. One unit test.
- `JourneyScenes`: the check on every tick stops with the animals. Vanilla runs a failed test one tick more, and there the check overwrote the first message with a null pointer.

## New since the tree w20 (`t21/p21.py`)

- Cause, from the traced red run strip3: after the wait on the land between two waters a mate beside the leader held it for 950 ticks. The mate was asked to make way and had no room to step (two mates on one side, the water on the other). After each walk end the leader took the same way again, until `HELD_LEADER_TICKS` were over.
- A walk that ends while another animal holds the leader turns the next leg: `JourneyState.turn`, `JourneyPolicy.nextTurn`, `LegSearch.beginWith`. The order is 0, +20, -20, +40, -40 degrees, dry ways first as before.
- It goes straight on again after progress on a turned heading, after a free walk, and within 2 body lengths of its target (`mayTurn`).
- A turned leg is never the last one, so it does not move the target.
- Limit: it does not get past an animal head-on, or out of a lane where the turn itself is held.
- New GameTest `aLeaderHeldByAMemberThatNeverMovesTakesAnotherHeadingAndGoesOn`; five unit tests.

## New since the tree w18 (notes V1 and U2; `t21/p19.py`, `t21/p20.py`)

- `JourneyState.isAcross` asks the same middle.
- `JourneyState.waterMiddle`: the middle between the first and the last tick of the last swim of the leader, at its exact place (`HerdLeading.placeAhead`). `mayEnterWater` and `isOnLeadersSide` ask which side of it an animal is on. Before, the side hung on `shoreArc`, which lies up to a block before the real bank, so a deep stream of one block was closed on the near bank too.
- `leaderSwims` has a second argument, the exact place.
- Unit test `alsoInANarrowStreamTheNearBankIsOpenAndTheFarBankIsClosed`: 1, 2 and 3 blocks, both banks, 20 places of the trail points; red with the rule of w18.

## New since the tree w17 (`t21/p18.py`)

- `HerdLeading.shoreFor`: when all are across, a member with no place on the bank stands where it is. Before, all of them pressed toward the place of the leader.
- `HerdLeading.mayEnterWater` with `hasWaterAhead`, asked in `TravelFollow.tick` in place of `maySwim`: the steering, the unstack and the side step of a member on land do not take it back into the water that its leader has behind it.
- `JourneyState.turnIntoDrag` forgets `shoreArc` (Z1). `pathEnded` forgets the last hold when the leader got on without one (Z4).
- Unit tests: `aLeaderOnALeadNotesNoShore`, `onTheLeadersBankNoWaterIsAhead`, `aShortHoldLongAfterAnotherOneDoesNotEndAJourneyThatGetsOn`.
- `onABankWithNoRoom...`: one member may be late, not two (Z3).

## New since the tree w16

All in `S/` but the last one:
- `JourneyState`: `pathEnded` and the new `goesOnAfterHold`, with the fields `heldSince` and `heldDistance` in place of `placeTick` (review Y1). New: `shoreArc`, the place where the leader came out of the last deep water. It stays when the journey goes on, and is NaN while the leader swims and from the start of the next journey on.
- `HerdLeading`: `shoreFor` takes the place from the new `shoreBehind`. A slot nearer than 0.9 blocks (`EDGE_BLOCKS`) to `shoreArc` has no place on the bank. Without a `shoreArc` (an urgent trip) the swim marks of the trail tell it, as in w16. `hasArrived`: such a member must be out of all water (new `isOnLeadersSide`). `graze` asks `JourneyPolicy.leadsOutOfArea`.
- `JourneyPolicy.leadsOutOfArea`: new. The graze move of the leader never counts as a walk out of the area.
- Unit tests: `aLeaderThatIsPushedToAndFroEndsItsJourneyToo`, `aHeldLeaderThatGetsNearerToItsTargetGoesOn`, `aSlotInTheWaterOrAtItsEdgeHasNoPlaceOnTheBank`, `aGrazeMoveToTheEdgeOfTheAreaTakesNobodyAlong`.
- `G/JourneyWaterGameTests`, `onABankWithNoRoom...`: a member may be late at the end, because a slot lies on that bank and the crowd can keep one from it. The fault of W2 gives at least five. Still asked in each tick from the end of the wait until 200 ticks after the journey: every animal on the far bank and out of the water. The message gives the distance to the slot.

## Open

- NeoForge: no run of these tests alone; the joint gate has them.
- The time of 600 ticks for a held leader and the 0.9 blocks at the edge of a bank are guesses.
- Limit (review V2): when the time for the wait runs out on a bank with no room, those that swim over later stop at the edge where they come out, in the way of the next one. The close-up bounds it (400 ticks); then the ones that are out graze.
- Limit (review U1): the side of the water is read from the nearest place on the way of the leader. Where the leader crosses at a slant, an animal 2 blocks or more beside that way can be taken for one on the other side, at streams of 1 or 2 blocks. On the near bank it waits for a path then.
- Note (review T2): a free walk end starts the 600 ticks of a held leader anew. With the 200 places per search of now no run of the reviewer went on for ever; with 400 places 30 of 1,536 corridor runs did. Whoever raises `path_node_cap` for a species must count the holds instead (the reviewer names 10).
- Limit (measured in t21n2): the leader makes room for the file as it is when it stops. The file can grow by a place while the last ones come between walls; then the last one stands on land, one place too near to the others, and counts as arrived.
- Note (review R2, read from the code, seen in no run): when the leader stands on the edge of a bank and still counts as swimming, and its one swimming search finds no path at all, the journey ends there with no wait for the herd. The members come over as late ones.
- The worktree itself has neither p28b nor the list lines of all 43 tests; the group tree `asmI` has p28b.
