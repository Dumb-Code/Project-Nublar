// Data table: no file length reminder.
package net.dumbcode.projectnublar.gametest.vehicle;

import com.mojang.serialization.MapCodec;
import dev.architectury.registry.registries.DeferredRegister;
import java.util.Locale;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;

/**
 * Registers the GameTest functions of the vehicles and their environment type with registers of its
 * own. The NeoForge and Fabric entry points call {@link #loadClass}, not {@code
 * ProjectNublar.init}, so no class of the mod's other packages names this package.
 *
 * <p><b>To add a test</b>, write one line here, {@code test("aJeepDoesThis",
 * VehicleXyzGameTests::aJeepDoesThis)}, and one line in {@code ModGameTestProvider.VEHICLE_TESTS}
 * with the same method name. Both lines make the id with {@link #id}, so nobody writes the prefix
 * by hand, and the data run stops when one of the two lines is missing.
 */
public final class VehicleTestInit {
    /** What every test id of this package starts with, so that a run can choose these tests. */
    public static final String ID_PREFIX = "vehicle_";

    /** The test functions of the vehicles, one per GameTest body. Add one with {@link #test}. */
    public static final DeferredRegister<Consumer<GameTestHelper>> TEST_FUNCTIONS =
            DeferredRegister.create(Constants.MODID, Registries.TEST_FUNCTION);

    private static final DeferredRegister<MapCodec<? extends TestEnvironmentDefinition<?>>>
            ENVIRONMENT_TYPES =
                    DeferredRegister.create(
                            Constants.MODID, Registries.TEST_ENVIRONMENT_DEFINITION_TYPE);

    static {
        ENVIRONMENT_TYPES.register("slow_vehicles", () -> SlowVehiclesEnvironment.CODEC);

        // The types, the sections, the save and the rig (Task 4).
        test(
                "aSummonedJeepHasEightSectionsAndATruckFourteenEachIndexOnce",
                VehicleBaseGameTests::aSummonedJeepHasEightSectionsAndATruckFourteenEachIndexOnce);
        test(
                "theSectionsGoWhenTheVehicleIsRemoved",
                VehicleBaseGameTests::theSectionsGoWhenTheVehicleIsRemoved);
        test(
                "aTruckAcrossTwoChunksLosesAndGetsBackItsSectionsThroughAnUnloadAndAReload",
                VehicleBaseGameTests
                        ::aTruckAcrossTwoChunksLosesAndGetsBackItsSectionsThroughAnUnloadAndAReload);
        test(
                "theTailGoesTooWhenOnlyTheChunkOfTheVehicleUnloads",
                VehicleBaseGameTests::theTailGoesTooWhenOnlyTheChunkOfTheVehicleUnloads);
        test(
                "aPlayerWhoComesAfterADriveGetsEachSectionAtItsPlaceNow",
                VehicleBaseGameTests::aPlayerWhoComesAfterADriveGetsEachSectionAtItsPlaceNow);
        test(
                "aTeleportTakesTheSectionsAlongInTheSameTick",
                VehicleBaseGameTests::aTeleportTakesTheSectionsAlongInTheSameTick);
        test(
                "theRigFailsWhenTheServerDropsEveryMove",
                VehicleBaseGameTests::theRigFailsWhenTheServerDropsEveryMove);
        test(
                "aHalfBuiltTruckKeepsItsSectionsToo",
                VehicleBaseGameTests::aHalfBuiltTruckKeepsItsSectionsToo);
        test(
                "aVehicleKeepsPartsPartOrderVariationAndDyeThroughASave",
                VehicleBaseGameTests::aVehicleKeepsPartsPartOrderVariationAndDyeThroughASave);
        test(
                "aVehicleWithABrokenSaveLoadsWithStartValues",
                VehicleBaseGameTests::aVehicleWithABrokenSaveLoadsWithStartValues);
        test(
                "aVehicleNeverLeavesWithItsOnlyRider",
                VehicleBaseGameTests::aVehicleNeverLeavesWithItsOnlyRider);
        test(
                "aRiderWithNoSeatGetsHisSavedSeatElseTheFirstFreeOne",
                VehicleBaseGameTests::aRiderWithNoSeatGetsHisSavedSeatElseTheFirstFreeOne);
        test(
                "aCowDoesNotBoardAndDoesNotShoveAVehicle",
                VehicleBaseGameTests::aCowDoesNotBoardAndDoesNotShoveAVehicle);
        test(
                "aTruckKilledByCommandDropsEachStackOnce",
                VehicleBaseGameTests::aTruckKilledByCommandDropsEachStackOnce);
        test(
                "fireCactusAndAnArrowDoNotHarmAVehicle",
                VehicleBaseGameTests::fireCactusAndAnArrowDoNotHarmAVehicle);
        test(
                "anArrowFliesThroughAVehicleAndItsSections",
                VehicleBaseGameTests::anArrowFliesThroughAVehicleAndItsSections);
        test(
                "aBlockCannotBePlacedInsideTheCabOrTheTailButAboveTheOpenDeck",
                VehicleBaseGameTests::aBlockCannotBePlacedInsideTheCabOrTheTailButAboveTheOpenDeck);
        test(
                "aWarmedHandlingCacheFollowsTheSlowEnvironmentAndIsBackAfterIt",
                VehicleBaseGameTests
                        ::aWarmedHandlingCacheFollowsTheSlowEnvironmentAndIsBackAfterIt);
        test(
                "aReloadOfTheConfigReachesTheKeptValuesOfBothVehicles",
                VehicleBaseGameTests::aReloadOfTheConfigReachesTheKeptValuesOfBothVehicles);
        test(
                "theRigsConnectedDriverGetsAMoveAccepted",
                VehicleBaseGameTests::theRigsConnectedDriverGetsAMoveAccepted);
        test(
                "aConnectedDriverPressesThePlateThatHeDrivesOver",
                VehicleBaseGameTests::aConnectedDriverPressesThePlateThatHeDrivesOver);
        test(
                "aPlayerNearAVehicleGetsItWithItsSections",
                VehicleBaseGameTests::aPlayerNearAVehicleGetsItWithItsSections);
        test(
                "anActionOfASpectatorOrOfAPlayerOutsideDoesNothing",
                VehicleBaseGameTests::anActionOfASpectatorOrOfAPlayerOutsideDoesNothing);

        // Building and taking back (Task 5).
        test(
                "aJeepIsBuiltFromBodyFourWheelsAndSeats",
                VehicleBuildGameTests::aJeepIsBuiltFromBodyFourWheelsAndSeats);
        test(
                "aPlacedJeepBodyStandsAheadOfThePlayerWithItsNoseAway",
                VehicleBuildGameTests::aPlacedJeepBodyStandsAheadOfThePlayerWithItsNoseAway);
        test(
                "aPlacedTruckChassisStandsAheadOfThePlayerAndHeIsInNoSection",
                VehicleBuildGameTests::aPlacedTruckChassisStandsAheadOfThePlayerAndHeIsInNoSection);
        test(
                "aClickOnASlabSetsTheHeightAndTheGameEventStaysAtTheClick",
                VehicleBuildGameTests::aClickOnASlabSetsTheHeightAndTheGameEventStaysAtTheClick);
        test(
                "aTruckIsBuiltFromChassisSixWheelsCabDeckAndSeatsWithWheelsCabAndDeckInAnyOrder",
                VehicleBuildGameTests
                        ::aTruckIsBuiltFromChassisSixWheelsCabDeckAndSeatsWithWheelsCabAndDeckInAnyOrder);
        test(
                "truckSeatsBeforeTheCabDoNothingAndNameTheCab",
                VehicleBuildGameTests::truckSeatsBeforeTheCabDoNothingAndNameTheCab);
        test("aCabOnAJeepDoesNothing", VehicleBuildGameTests::aCabOnAJeepDoesNothing);
        test(
                "aFifthWheelOnAJeepDoesNothingAndStaysInTheHand",
                VehicleBuildGameTests::aFifthWheelOnAJeepDoesNothingAndStaysInTheHand);
        test("seatsBeforeTheWheelsDoNothing", VehicleBuildGameTests::seatsBeforeTheWheelsDoNothing);
        test(
                "aBodyDoesNotPlaceWhereAWallStandsAtTheTruckTail",
                VehicleBuildGameTests::aBodyDoesNotPlaceWhereAWallStandsAtTheTruckTail);
        test("aCabDoesNotGoOnUnderALowBeam", VehicleBuildGameTests::aCabDoesNotGoOnUnderALowBeam);
        test(
                "aRearWheelClickedThroughASectionGoesOnAtTheRear",
                VehicleBuildGameTests::aRearWheelClickedThroughASectionGoesOnAtTheRear);
        test(
                "aPlaceBesideTheClickedSectionPutsNoWheelOn",
                VehicleBuildGameTests::aPlaceBesideTheClickedSectionPutsNoWheelOn);
        test(
                "aHalfBuiltJeepTakesNoDyeAndNoRider",
                VehicleBuildGameTests::aHalfBuiltJeepTakesNoDyeAndNoRider);
        // The doors are parts of their own (F1.15 V13).
        test("aJeepDrivesWithNoDoor", VehicleBuildGameTests::aJeepDrivesWithNoDoor);
        test(
                "aDoorGoesOnTheClickedSideAndTheSecondOnTheOther",
                VehicleBuildGameTests::aDoorGoesOnTheClickedSideAndTheSecondOnTheOther);
        test("aThirdDoorSaysNoPlace", VehicleBuildGameTests::aThirdDoorSaysNoPlace);
        test(
                "aTruckDoorBeforeTheCabNamesTheCab",
                VehicleBuildGameTests::aTruckDoorBeforeTheCabNamesTheCab);
        test(
                "theWrenchTakesADoorOffAndGivesItsOwnItem",
                VehicleBuildGameTests::theWrenchTakesADoorOffAndGivesItsOwnItem);
        test("aJeepDoorOnATruckDoesNothing", VehicleBuildGameTests::aJeepDoorOnATruckDoesNothing);
        // The finished vehicles of the creative tab (F1.15 V18).
        test(
                "eachFinishedItemPlacesACompleteVehicleOfItsVariation",
                VehicleCreativeGameTests::eachFinishedItemPlacesACompleteVehicleOfItsVariation);
        test(
                "theSoftTopJeepDoesNotPlaceUnderACeilingThatTheOpenJeepFits",
                VehicleCreativeGameTests
                        ::theSoftTopJeepDoesNotPlaceUnderACeilingThatTheOpenJeepFits);
        test(
                "aFinishedVehicleSurvivesAReload",
                VehicleCreativeGameTests::aFinishedVehicleSurvivesAReload);
        test(
                "theWrenchTakesAFinishedVehicleApartIntoItsParts",
                VehicleCreativeGameTests::theWrenchTakesAFinishedVehicleApartIntoItsParts);
        test(
                "threeWrenchClicksGoThroughTheVariationsAndBack",
                VehicleBuildGameTests::threeWrenchClicksGoThroughTheVariationsAndBack);
        test("theVariationStaysAfterAReload", VehicleBuildGameTests::theVariationStaysAfterAReload);
        test(
                "aSoftTopDoesNotCloseUnderACeilingOfTwoBlocks",
                VehicleBuildGameTests::aSoftTopDoesNotCloseUnderACeilingOfTwoBlocks);
        test(
                "theWrenchChangesNothingOnATruck",
                VehicleBuildGameTests::theWrenchChangesNothingOnATruck);
        test(
                "wheelsFittedInTheOrderFourOneThreeTwoComeOffInTheOrderTwoThreeOneFourAlsoAfterAReload",
                VehicleBuildGameTests
                        ::wheelsFittedInTheOrderFourOneThreeTwoComeOffInTheOrderTwoThreeOneFourAlsoAfterAReload);
        test(
                "theCabComesOffOnlyAfterTheSeatsAndTheGoodsDropBeforeTheDeck",
                VehicleBuildGameTests::theCabComesOffOnlyAfterTheSeatsAndTheGoodsDropBeforeTheDeck);
        test(
                "theWrenchTakesTheBodyOffLastWithItsNameAndTheVehicleIsGone",
                VehicleBuildGameTests::theWrenchTakesTheBodyOffLastWithItsNameAndTheVehicleIsGone);
        test(
                "theWrenchTakesNothingOffAVehicleWithARiderAndSaysSo",
                VehicleBuildGameTests::theWrenchTakesNothingOffAVehicleWithARiderAndSaysSo);
        test(
                "theWrenchGivesThePartAlsoWithEntityDropsOff",
                VehicleBuildGameTests::theWrenchGivesThePartAlsoWithEntityDropsOff);
        test(
                "aDiscDropsOnceWithTheFirstPartThatComesOff",
                VehicleBuildGameTests::aDiscDropsOnceWithTheFirstPartThatComesOff);
        test(
                "fiveHitsBreakAParkedJeepIntoItsSixPartsEachOnce",
                VehicleHitGameTests::fiveHitsBreakAParkedJeepIntoItsSixPartsEachOnce);
        test(
                "aFifthHitThreeSecondsLateDoesNotBreakIt",
                VehicleHitGameTests::aFifthHitThreeSecondsLateDoesNotBreakIt);
        test(
                "oneSwingThroughTwoSectionsCountsOnce",
                VehicleHitGameTests::oneSwingThroughTwoSectionsCountsOnce);
        test("fiveHitsDropBothDoorsOnce", VehicleHitGameTests::fiveHitsDropBothDoorsOnce);
        test("hitsOfTwoPlayersCountTogether", VehicleHitGameTests::hitsOfTwoPlayersCountTogether);
        test(
                "aCreativeHitDropsTheGoodsAndTheDiscOfATruckAndNoPart",
                VehicleHitGameTests::aCreativeHitDropsTheGoodsAndTheDiscOfATruckAndNoPart);
        test(
                "aTruckDropsItsGoodsBeforeItsParts",
                VehicleHitGameTests::aTruckDropsItsGoodsBeforeItsParts);
        test(
                "fiveHitsGiveTheGoodsAlwaysAndThePartsOnlyWithEntityDropsOn",
                VehicleHitGameTests::fiveHitsGiveTheGoodsAlwaysAndThePartsOnlyWithEntityDropsOn);
        test(
                "killDropsTheGoodsAndNoPartWithEntityDropsOnAndOff",
                VehicleHitGameTests::killDropsTheGoodsAndNoPartWithEntityDropsOnAndOff);
        test("aVehicleWithARiderDoesNotBreak", VehicleHitGameTests::aVehicleWithARiderDoesNotBreak);
        test(
                "aRollingJeepWithNobodyInItIsNotTakenApart",
                VehicleHitGameTests::aRollingJeepWithNobodyInItIsNotTakenApart);
        test(
                "aFallingOrSlidingJeepWithNobodyInItIsNotTakenApart",
                VehicleHitGameTests::aFallingOrSlidingJeepWithNobodyInItIsNotTakenApart);
        test(
                "noExplosionArrowOrMobBreaksAVehicle",
                VehicleHitGameTests::noExplosionArrowOrMobBreaksAVehicle);
        test(
                "redDyeColoursTheBodyAndCostsOneDye",
                VehicleBuildGameTests::redDyeColoursTheBodyAndCostsOneDye);
        test("theSameDyeAgainCostsNothing", VehicleBuildGameTests::theSameDyeAgainCostsNothing);
        test(
                "aBodyDyeAndAStripeDyeHoldTogetherThroughAReload",
                VehicleBuildGameTests::aBodyDyeAndAStripeDyeHoldTogetherThroughAReload);
        test(
                "aDyeColoursTheCamouflageOfATruckAlsoWithSneak",
                VehicleBuildGameTests::aDyeColoursTheCamouflageOfATruckAlsoWithSneak);
        test(
                "aWetSpongeClearsTheColourAndStaysWet",
                VehicleBuildGameTests::aWetSpongeClearsTheColourAndStaysWet);
        test(
                "aPlayerWhoMayNotBuildCannotDyeAVehicle",
                VehicleBuildGameTests::aPlayerWhoMayNotBuildCannotDyeAVehicle);
        test(
                "aPlayerWithAStickInHisHandBoards",
                VehicleBuildGameTests::aPlayerWithAStickInHisHandBoards);

        // The mover (Task 6).
        test(
                "aWallAtTheNoseTheMiddleAndTheTailStopsTheTruckStraightAndAtASlant",
                VehicleMoverGameTests
                        ::aWallAtTheNoseTheMiddleAndTheTailStopsTheTruckStraightAndAtASlant);
        test(
                "aPostAtOneCornerStopsATruckAtFortyFiveDegrees",
                VehicleMoverGameTests::aPostAtOneCornerStopsATruckAtFortyFiveDegrees);
        test(
                "anEndRodUnderTheMiddleStopsATruckAtFortyFiveDegrees",
                VehicleMoverGameTests::anEndRodUnderTheMiddleStopsATruckAtFortyFiveDegrees);
        test(
                "aLowBeamOverTheMiddleStopsTheCabAndLetsTheDeckPass",
                VehicleMoverGameTests::aLowBeamOverTheMiddleStopsTheCabAndLetsTheDeckPass);
        test(
                "theJeepStopsWithItsTailAtAWallAndNotInIt",
                VehicleMoverGameTests::theJeepStopsWithItsTailAtAWallAndNotInIt);
        test(
                "aLedgeUnderOnlyTheFrontLiftsTheWholeVehicle",
                VehicleMoverGameTests::aLedgeUnderOnlyTheFrontLiftsTheWholeVehicle);
        test(
                "aCeilingOneBlockAboveTheJeepStopsItsStepUp",
                VehicleMoverGameTests::aCeilingOneBlockAboveTheJeepStopsItsStepUp);
        test(
                "aLowCeilingOverOnlyTheRearStopsTheStepUp",
                VehicleMoverGameTests::aLowCeilingOverOnlyTheRearStopsTheStepUp);
        test("aTwoBlockWallIsNotClimbed", VehicleMoverGameTests::aTwoBlockWallIsNotClimbed);
        test("aTurnIntoAWallIsNotTaken", VehicleMoverGameTests::aTurnIntoAWallIsNotTaken);
        test(
                "aBodyFitsBesideAWallAndNotInIt",
                VehicleMoverGameTests::aBodyFitsBesideAWallAndNotInIt);
        test(
                "aTruckWithOnlyItsEndsOnBlocksStands",
                VehicleMoverGameTests::aTruckWithOnlyItsEndsOnBlocksStands);
        test(
                "aJeepThatComesDownOnAPillarUnderItsMiddleStandsOnIt",
                VehicleMoverGameTests::aJeepThatComesDownOnAPillarUnderItsMiddleStandsOnIt);
        test(
                "aTruckAndAJeepDriveFromAPathThroughALowDoor",
                VehicleMoverGameTests::aTruckAndAJeepDriveFromAPathThroughALowDoor);
        test(
                "aVehicleWaitsBeforeAPlaceThatIsNotLoaded",
                VehicleMoverGameTests::aVehicleWaitsBeforeAPlaceThatIsNotLoaded);
        test(
                "twoVehiclesThatMeetAtASlantStayApartAndCanDriveAway",
                VehicleMoverGameTests::twoVehiclesThatMeetAtASlantStayApartAndCanDriveAway);
        test(
                "aJeepWithNoRoomToTurnShiftsByAFifthOfABlockAndIntoNoWall",
                VehicleMoverGameTests::aJeepWithNoRoomToTurnShiftsByAFifthOfABlockAndIntoNoWall);

        // The server's guard (Task 6).
        test(
                "anHonestJeepAtTopSpeedIsNeverSetBack",
                VehicleGuardGameTests::anHonestJeepAtTopSpeedIsNeverSetBack);
        test(
                "anHonestBoostedJeepWithFourLatePacketsInOneTickIsNeverSetBack",
                VehicleGuardGameTests
                        ::anHonestBoostedJeepWithFourLatePacketsInOneTickIsNeverSetBack);
        test(
                "anHonestDriftAndItsReleaseOnTheTruckAreNeverSetBack",
                VehicleGuardGameTests::anHonestDriftAndItsReleaseOnTheTruckAreNeverSetBack);
        test(
                "anHonestJeepUpALedgeDownALedgeAndOffAThreeBlockCliffIsNeverSetBack",
                VehicleGuardGameTests
                        ::anHonestJeepUpALedgeDownALedgeAndOffAThreeBlockCliffIsNeverSetBack);
        test(
                "withARoadSpeedFactorOfOnePointTwoAnHonestJeepIsNeverSetBack",
                VehicleGuardGameTests::withARoadSpeedFactorOfOnePointTwoAnHonestJeepIsNeverSetBack);
        test(
                "aMoveOfTwentyBlocksAfterStandingStillIsSetBack",
                VehicleGuardGameTests::aMoveOfTwentyBlocksAfterStandingStillIsSetBack);
        test(
                "drivingAboveTheGuardSpeedIsSetBackWithinTwentyTicks",
                VehicleGuardGameTests::drivingAboveTheGuardSpeedIsSetBackWithinTwentyTicks);
        test(
                "aRefusedPacketGivesNoAllowanceBack",
                VehicleGuardGameTests::aRefusedPacketGivesNoAllowanceBack);
        test(
                "aTurnBeyondTheTurnAllowanceIsSetBack",
                VehicleGuardGameTests::aTurnBeyondTheTurnAllowanceIsSetBack);
        test(
                "aPoseWithItsTailATenthOfABlockInAWallIsSetBack",
                VehicleGuardGameTests::aPoseWithItsTailATenthOfABlockInAWallIsSetBack);
        test(
                "aMoveThroughAWallIsSetBackAlthoughBothEndsAreFree",
                VehicleGuardGameTests::aMoveThroughAWallIsSetBackAlthoughBothEndsAreFree);
        test(
                "aPoseInsideAnotherVehicleIsSetBack",
                VehicleGuardGameTests::aPoseInsideAnotherVehicleIsSetBack);
        test(
                "aJeepThatABlockWasPutIntoDrivesOutOfIt",
                VehicleGuardGameTests::aJeepThatABlockWasPutIntoDrivesOutOfIt);
        test(
                "aClimbInTheAirNeverPassesSevenAndAHalfBlocksAboveTheLastStandingPlace",
                VehicleGuardGameTests
                        ::aClimbInTheAirNeverPassesSevenAndAHalfBlocksAboveTheLastStandingPlace);
        test(
                "hoveringIsSetBackOnceTheCeilingHasFallenBelowIt",
                VehicleGuardGameTests::hoveringIsSetBackOnceTheCeilingHasFallenBelowIt);
        test(
                "aFalseOnGroundInThePacketChangesNothing",
                VehicleGuardGameTests::aFalseOnGroundInThePacketChangesNothing);
        test(
                "aPassengersMovePacketChangesNothing",
                VehicleGuardGameTests::aPassengersMovePacketChangesNothing);
        test(
                "theFirstPacketsAfterASeatChangeChangeNothing",
                VehicleGuardGameTests::theFirstPacketsAfterASeatChangeChangeNothing);
        test(
                "anInfiniteYawNeverReachesTheGuard",
                VehicleGuardGameTests::anInfiniteYawNeverReachesTheGuard);
        test("anInfinitePlaceIsRefused", VehicleGuardGameTests::anInfinitePlaceIsRefused);
        test(
                "aValidMoveAfterARefusedOneIsCommitted",
                VehicleGuardGameTests::aValidMoveAfterARefusedOneIsCommitted);
        test(
                "aRefusalSendsTheServersPlaceAndYawToTheDriver",
                VehicleGuardGameTests::aRefusalSendsTheServersPlaceAndYawToTheDriver);
        test(
                "twoConnectedJeepsThatDriveAtEachOtherInOneTickEndApart",
                VehicleGuardGameTests::twoConnectedJeepsThatDriveAtEachOtherInOneTickEndApart);
        test(
                "anHonestJeepWithTenLatePacketsInOneTickIsNeverSetBack",
                VehicleGuardGameTests::anHonestJeepWithTenLatePacketsInOneTickIsNeverSetBack);
        test(
                "anHonestJeepOverTheSideOfARaisedRoadIsNeverSetBackAndDoesNotShake",
                VehicleGuardGameTests
                        ::anHonestJeepOverTheSideOfARaisedRoadIsNeverSetBackAndDoesNotShake);
        test(
                "aJeepThatSinksInWaterIsNeverSetBack",
                VehicleGuardGameTests::aJeepThatSinksInWaterIsNeverSetBack);
        test(
                "aDriverWhoLeavesTheWheelAfterABurstLeavesNoCarAboveTheGuardSpeed",
                VehicleGuardGameTests
                        ::aDriverWhoLeavesTheWheelAfterABurstLeavesNoCarAboveTheGuardSpeed);
        test(
                "aChangeOfSeatsGivesNoNewAllowance",
                VehicleGuardGameTests::aChangeOfSeatsGivesNoNewAllowance);
        test(
                "theWayThatAJeepRollsWithNobodyAtTheWheelIsPaid",
                VehicleGuardGameTests::theWayThatAJeepRollsWithNobodyAtTheWheelIsPaid);
        test("aTeleportIsNoWayThatAJeepPays", VehicleGuardGameTests::aTeleportIsNoWayThatAJeepPays);
        test(
                "afterTwentyMovesInOneTickTheRestIsLeftUnread",
                VehicleGuardGameTests::afterTwentyMovesInOneTickTheRestIsLeftUnread);
        test(
                "aDriverWhoWasSilentForASecondLeavesAJeepThatStays",
                VehicleGuardGameTests::aDriverWhoWasSilentForASecondLeavesAJeepThatStays);
        test(
                "aMoveOverTheWorldBorderIsSetBack",
                VehicleGuardGameTests::aMoveOverTheWorldBorderIsSetBack);
        test(
                "aDriverWhoSendsFewMovesFliesNoLongerThanAnother",
                VehicleGuardGameTests::aDriverWhoSendsFewMovesFliesNoLongerThanAnother);
        test(
                "aJeepWhoseDriverGoesSilentInTheAirComesDown",
                VehicleGuardGameTests::aJeepWhoseDriverGoesSilentInTheAirComesDown);
        test(
                "afterARefusalInTheAirAJeepComesDownAndDoesNotGlide",
                VehicleGuardGameTests::afterARefusalInTheAirAJeepComesDownAndDoesNotGlide);
        test(
                "changesOfSeatsInTheAirHoldNoJeepUp",
                VehicleGuardGameTests::changesOfSeatsInTheAirHoldNoJeepUp);
        test("aBoatIsStillMovedByVanilla", VehicleGuardGameTests::aBoatIsStillMovedByVanilla);
        test(
                "aLowerTopSpeedInTheConfigSetsNoDrivingJeepBack",
                VehicleGuardGameTests::aLowerTopSpeedInTheConfigSetsNoDrivingJeepBack);
        test(
                "onTheBottomOfFastDeepWaterTheGuardTakesMoreWayThanOnTheRoad",
                VehicleGuardGameTests::onTheBottomOfFastDeepWaterTheGuardTakesMoreWayThanOnTheRoad);
        test(
                "aTruckThatTurnsThroughAPostInOneMoveIsSetBack",
                VehicleGuardGameTests::aTruckThatTurnsThroughAPostInOneMoveIsSetBack);
        test(
                "tenLateMovesInOneTickPressThePlateOnTheWay",
                VehicleGuardGameTests::tenLateMovesInOneTickPressThePlateOnTheWay);
        test(
                "tenLateMovesInOneTickEnterThePortalOnTheWay",
                VehicleGuardGameTests::tenLateMovesInOneTickEnterThePortalOnTheWay);
        test(
                "aNewDriverOfARollingJeepKeepsItsSpeedAndHitsNobodyBehindIt",
                VehicleGuardGameTests::aNewDriverOfARollingJeepKeepsItsSpeedAndHitsNobodyBehindIt);
        test(
                "aFalseFlightPoseOfAStandingTruckPutsNoRiderIntoTheRoad",
                VehicleGuardGameTests::aFalseFlightPoseOfAStandingTruckPutsNoRiderIntoTheRoad);
        test(
                "aFallOverTheSideStaysOneWhenTheDriverLeavesTheWheel",
                VehicleGuardGameTests::aFallOverTheSideStaysOneWhenTheDriverLeavesTheWheel);

        // Driving, the seats and the state that others see (Task 18).
        test(
                "aJeepWithNoGasDoesNotTurnOnTheSpot",
                VehicleDriveGameTests::aJeepWithNoGasDoesNotTurnOnTheSpot);
        test(
                "aJeepReachesItsTopSpeedAndKeepsItInAFullTurn",
                VehicleDriveGameTests::aJeepReachesItsTopSpeedAndKeepsItInAFullTurn);
        test(
                "brakingStopsTheJeepAndThenItReverses",
                VehicleDriveGameTests::brakingStopsTheJeepAndThenItReverses);
        test(
                "afterAChangedTopSpeedAndAReloadTheJeepReachesTheNewSpeed",
                VehicleDriveGameTests::afterAChangedTopSpeedAndAReloadTheJeepReachesTheNewSpeed);
        test(
                "aStoppedJeepStaysWhileSpaceGasAndSteeringAreHeld",
                VehicleDriveGameTests::aStoppedJeepStaysWhileSpaceGasAndSteeringAreHeld);
        test(
                "anHonestDriverOnIceIsNeverSetBack",
                VehicleDriveGameTests::anHonestDriverOnIceIsNeverSetBack);
        test(
                "aJeepClimbsAOneBlockLedgeAndNotATwoBlockWall",
                VehicleDriveGameTests::aJeepClimbsAOneBlockLedgeAndNotATwoBlockWall);
        test(
                "theTruckPassesAFiveBlockOpening",
                VehicleDriveGameTests::theTruckPassesAFiveBlockOpening);
        test(
                "aJeepSlidesAlongAWallAndKeepsSpeed",
                VehicleDriveGameTests::aJeepSlidesAlongAWallAndKeepsSpeed);
        test(
                "aJeepDrivenOffALedgeFallsAndLands",
                VehicleDriveGameTests::aJeepDrivenOffALedgeFallsAndLands);
        test(
                "aParkedJeepFallsWhenItsGroundIsDugAway",
                VehicleDriveGameTests::aParkedJeepFallsWhenItsGroundIsDugAway);
        test(
                "afterADriftOfFortyTicksTheBoostLastsFortyTicksAndPassesTopSpeed",
                VehicleDriveGameTests
                        ::afterADriftOfFortyTicksTheBoostLastsFortyTicksAndPassesTopSpeed);
        test(
                "aDriftThatHitsABlockHeadOnEndsWithNoBoost",
                VehicleDriveGameTests::aDriftThatHitsABlockHeadOnEndsWithNoBoost);
        test(
                "aJeepThirtyTicksBehindAnotherIsFasterThanTopSpeedAndTwentyNineTicksIsNot",
                VehicleDriveGameTests
                        ::aJeepThirtyTicksBehindAnotherIsFasterThanTopSpeedAndTwentyNineTicksIsNot);
        test(
                "fortyOneTicksAfterItPullsOutTheSlipstreamIsGone",
                VehicleDriveGameTests::fortyOneTicksAfterItPullsOutTheSlipstreamIsGone);
        test(
                "aJeepSixBlocksBehindATruckAndATruckBehindAJeepGetTheSlipstream",
                VehicleDriveGameTests
                        ::aJeepSixBlocksBehindATruckAndATruckBehindAJeepGetTheSlipstream);
        test(
                "aLeaderOnABridgeAboveGivesNoSlipstream",
                VehicleDriveGameTests::aLeaderOnABridgeAboveGivesNoSlipstream);
        test(
                "aJeepStopsAtALiveFenceIsNotThrownBackAndStaysWhole",
                VehicleDriveGameTests::aJeepStopsAtALiveFenceIsNotThrownBackAndStaysWhole);
        test(
                "aJeepDoesNotClimbTheWiresOfASixWireFence",
                VehicleDriveGameTests::aJeepDoesNotClimbTheWiresOfASixWireFence);
        test(
                "fourPlayersSitOnFourSeatsAndTheFifthStaysOutside",
                VehicleDriveGameTests::fourPlayersSitOnFourSeatsAndTheFifthStaysOutside);
        test(
                "theSeatKeyGoesRoundAllFourSeats",
                VehicleDriveGameTests::theSeatKeyGoesRoundAllFourSeats);
        test(
                "aJeepSavedWithARiderOnSeatTwoSeatsHimRearLeft",
                VehicleDriveGameTests::aJeepSavedWithARiderOnSeatTwoSeatsHimRearLeft);
        test("theTruckSeatsTwo", VehicleDriveGameTests::theTruckSeatsTwo);
        test(
                "twoRidersWhoAskForOneSeatAtOnceGetOneSeat",
                VehicleDriveGameTests::twoRidersWhoAskForOneSeatAtOnceGetOneSeat);
        test(
                "aPassengerInAJeepWithNoDriverMovesBehindTheWheel",
                VehicleDriveGameTests::aPassengerInAJeepWithNoDriverMovesBehindTheWheel);
        test(
                "withAllSeatsTakenNothingChanges",
                VehicleDriveGameTests::withAllSeatsTakenNothingChanges);
        test(
                "theOldDriverStaysUntilTheNewOneIsIn",
                VehicleDriveGameTests::theOldDriverStaysUntilTheNewOneIsIn);
        test(
                "ridersLookStraightBackAlsoInATurnAndSitForward",
                VehicleDriveGameTests::ridersLookStraightBackAlsoInATurnAndSitForward);
        test(
                "aDriverWhoGetsOutDoesNotTripAWireFarBehindHim",
                VehicleDriveGameTests::aDriverWhoGetsOutDoesNotTripAWireFarBehindHim);
        test(
                "anEmptyJeepRollsOnAndStopsAfterTheDriverGetsOut",
                VehicleDriveGameTests::anEmptyJeepRollsOnAndStopsAfterTheDriverGetsOut);
        test(
                "aPassengerWhoMovesBehindTheWheelAtSpeedKeepsTheSpeed",
                VehicleDriveGameTests::aPassengerWhoMovesBehindTheWheelAtSpeedKeepsTheSpeed);
        test(
                "aMockDrivenJeepPublishesGasDriftChargeAndBurnoutBits",
                VehicleDriveGameTests::aMockDrivenJeepPublishesGasDriftChargeAndBurnoutBits);
        test(
                "theDriversStateReachesAnObserverAsBitsAndRoll",
                VehicleStateGameTests::theDriversStateReachesAnObserverAsBitsAndRoll);
        test(
                "aStatePacketOfAPassengerOrFromOutsideChangesNothing",
                VehicleStateGameTests::aStatePacketOfAPassengerOrFromOutsideChangesNothing);
        test("aRollOfNinetyDegreesIsClamped", VehicleStateGameTests::aRollOfNinetyDegreesIsClamped);
        test(
                "nineStatePacketsInOneTickEndWithTheLastOne",
                VehicleStateGameTests::nineStatePacketsInOneTickEndWithTheLastOne);
        test(
                "aBadLandingInTheStateReachesAnObserverAsItsEvent",
                VehicleStateGameTests::aBadLandingInTheStateReachesAnObserverAsItsEvent);
        test(
                "nineLandingsInOneTickReachAnObserverAsTheFirstOne",
                VehicleStateGameTests::nineLandingsInOneTickReachAnObserverAsTheFirstOne);
        test(
                "gettingInAndOutMovesTheDoorOfTheSeatsSide",
                VehicleStateGameTests::gettingInAndOutMovesTheDoorOfTheSeatsSide);
        test(
                "eachRearRiderOfAJeepGetsOutOnHisOwnSide",
                VehicleStateGameTests::eachRearRiderOfAJeepGetsOutOnHisOwnSide);
        test(
                "theStateDoesNotChangeTheLightsBit",
                VehicleStateGameTests::theStateDoesNotChangeTheLightsBit);
        test(
                "aConnectedDriverWhoGetsOutAtSpeedLeavesAJeepThatRollsOnTheSameWay",
                VehicleStateGameTests
                        ::aConnectedDriverWhoGetsOutAtSpeedLeavesAJeepThatRollsOnTheSameWay);
        test(
                "aParkedJeepSendsNoNublarPayloadAndNoChangedPlaceInAHundredTicks",
                VehicleStateGameTests
                        ::aParkedJeepSendsNoNublarPayloadAndNoChangedPlaceInAHundredTicks);

        // How far down the sections reach (Task 18).
        test(
                "aLookAtARearWheelPlaceOfATruckPutsTheWheelThere",
                VehicleSectionGameTests::aLookAtARearWheelPlaceOfATruckPutsTheWheelThere);
        test(
                "aLookAtAMiddleWheelPlaceOfATruckPutsTheWheelThere",
                VehicleSectionGameTests::aLookAtAMiddleWheelPlaceOfATruckPutsTheWheelThere);
        test(
                "aLookAtAWheelPlaceOfAJeepPutsTheWheelThere",
                VehicleSectionGameTests::aLookAtAWheelPlaceOfAJeepPutsTheWheelThere);
        test(
                "theSectionsReachTheGroundWhileAWheelIsMissing",
                VehicleSectionGameTests::theSectionsReachTheGroundWhileAWheelIsMissing);
        test(
                "aChickenHasRoomUnderAFinishedTruckAndNotWithAWheelMissing",
                VehicleSectionGameTests::aChickenHasRoomUnderAFinishedTruckAndNotWithAWheelMissing);
        test("aPartHasTheNameOfItsOwner", VehicleSectionGameTests::aPartHasTheNameOfItsOwner);

        // Getting out, leaving the game, closed roof, falls and the parked car's dot (Task 9).
        test(
                "theDriverGetsOutLeftAndThePassengerRightAlsoAtFullSpeed",
                VehicleRiderGameTests::theDriverGetsOutLeftAndThePassengerRightAlsoAtFullSpeed);
        test(
                "atEachYawARiderStandsClearOfTheTruck",
                VehicleRiderGameTests::atEachYawARiderStandsClearOfTheTruck);
        test(
                "betweenTwoWallsARiderGetsOutBehindTheTail",
                VehicleRiderGameTests::betweenTwoWallsARiderGetsOutBehindTheTail);
        test(
                "aPlayerWhoLeavesAloneLeavesOneJeepInTheSavedChunkAndNoVehicleInHisSavedPlayerData",
                VehicleRiderGameTests
                        ::aPlayerWhoLeavesAloneLeavesOneJeepInTheSavedChunkAndNoVehicleInHisSavedPlayerData);
        test(
                "oneOfTwoRidersLeavesAndTheJeepKeepsTheOther",
                VehicleRiderGameTests::oneOfTwoRidersLeavesAndTheJeepKeepsTheOther);
        test(
                "twoRidersWhoLeaveInOneTickBothComeBackToTheirSeats",
                VehicleRiderGameTests::twoRidersWhoLeaveInOneTickBothComeBackToTheirSeats);
        test(
                "aPlayerWhoComesBackSitsInHisSeat",
                VehicleRiderGameTests::aPlayerWhoComesBackSitsInHisSeat);
        test(
                "aJeepThatLoadsLaterSeatsHimWithinFortyTicksAndNotAfterThat",
                VehicleRiderGameTests::aJeepThatLoadsLaterSeatsHimWithinFortyTicksAndNotAfterThat);
        test(
                "withHisSeatTakenHeStaysBesideTheJeep",
                VehicleRiderGameTests::withHisSeatTakenHeStaysBesideTheJeep);
        test(
                "aPlayerWhomACrashSavedInHisSeatSitsThereAgainOrStandsBesideTheTruck",
                VehicleRiderGameTests
                        ::aPlayerWhomACrashSavedInHisSeatSitsThereAgainOrStandsBesideTheTruck);
        test(
                "aPlayerWhoLeavesOnTheRoofStandsOnTheGround",
                VehicleRiderGameTests::aPlayerWhoLeavesOnTheRoofStandsOnTheGround);
        test(
                "aConnectedDriverWhoLeavesTheGameAtSpeedLeavesAJeepThatStopsAtOnceAndSeatsHimAgain",
                VehicleRiderGameTests
                        ::aConnectedDriverWhoLeavesTheGameAtSpeedLeavesAJeepThatStopsAtOnceAndSeatsHimAgain);
        test(
                "aDriverWhoDiesAtSpeedLeavesAJeepThatRollsOnAtOnceAndComesToRest",
                VehicleRiderGameTests
                        ::aDriverWhoDiesAtSpeedLeavesAJeepThatRollsOnAtOnceAndComesToRest);
        test(
                "aTyrannosaurusHurtsTheDriverOfBothOpenJeeps",
                VehicleRiderGameTests::aTyrannosaurusHurtsTheDriverOfBothOpenJeeps);
        test(
                "aTyrannosaurusDoesNotHurtTheDriverUnderTheSoftTopOrInTheTruck",
                VehicleRiderGameTests
                        ::aTyrannosaurusDoesNotHurtTheDriverUnderTheSoftTopOrInTheTruck);
        test(
                "aZombieWithASpearDoesNotHurtARiderUnderTheSoftTop",
                VehicleRiderGameTests::aZombieWithASpearDoesNotHurtARiderUnderTheSoftTop);
        test(
                "aRiderIsPunchedFromTheNextSeatAndNotFromOutsideTheSoftTop",
                VehicleRiderGameTests::aRiderIsPunchedFromTheNextSeatAndNotFromOutsideTheSoftTop);
        test(
                "aShotArrowFliesThroughTheCabAndHurtsTheRider",
                VehicleRiderGameTests::aShotArrowFliesThroughTheCabAndHurtsTheRider);
        test(
                "aSeatedDriverAndPassengerShootATargetOutside",
                VehicleRiderGameTests::aSeatedDriverAndPassengerShootATargetOutside);
        test(
                "aRealCreeperExplosionHurtsARiderUnderTheSoftTop",
                VehicleRiderGameTests::aRealCreeperExplosionHurtsARiderUnderTheSoftTop);
        test(
                "aFallOfNineBlocksHurtsNobodyAndOneOfTwentyGivesHalf",
                VehicleRiderGameTests::aFallOfNineBlocksHurtsNobodyAndOneOfTwentyGivesHalf);
        test(
                "theCameraModifierGoesWhenHeGetsOutDiesOrLogsInAgainAndAnotherModifierStays",
                VehicleRiderGameTests
                        ::theCameraModifierGoesWhenHeGetsOutDiesOrLogsInAgainAndAnotherModifierStays);
        test(
                "gettingOutSendsOneWaypointToThatPlayerOnly",
                VehicleRiderGameTests::gettingOutSendsOneWaypointToThatPlayerOnly);
        test("gettingInRemovesTheWaypoint", VehicleRiderGameTests::gettingInRemovesTheWaypoint);
        test(
                "theDotComesBackWithItsOwnerAndGoesWithAPartOrTheJeep",
                VehicleRiderGameTests::theDotComesBackWithItsOwnerAndGoesWithAPartOrTheJeep);
        test(
                "aPassengerKeepsHisSavedSeatWhenFifteenDriversHaveLeftTheGame",
                VehicleRiderGuardGameTests
                        ::aPassengerKeepsHisSavedSeatWhenFifteenDriversHaveLeftTheGame);
        test(
                "aSpearDoesNotThrowARiderOutThroughAClosedRoof",
                VehicleRiderGuardGameTests::aSpearDoesNotThrowARiderOutThroughAClosedRoof);
        test(
                "inAPortalEachRiderGetsOutBesideTheJeep",
                VehicleRiderGuardGameTests::inAPortalEachRiderGetsOutBesideTheJeep);
        test(
                "theDotGoesAtOnceWhenItsOwnerGoesToAnotherLevel",
                VehicleRiderGuardGameTests::theDotGoesAtOnceWhenItsOwnerGoesToAnotherLevel);

        // Players on the deck and on a roof, the goods and the items (Task 9).
        test(
                "twoConnectedPlayersStayOnTheDeckOfAMovingTruckAndAreNotCountedAsFlying",
                VehicleDeckGameTests
                        ::twoConnectedPlayersStayOnTheDeckOfAMovingTruckAndAreNotCountedAsFlying);
        test(
                "deckRidersWhoSeeTheTruckLateAreNotSetBackWhenItClimbs",
                VehicleDeckGameTests::deckRidersWhoSeeTheTruckLateAreNotSetBackWhenItClimbs);
        test(
                "aPlayerRidesOnTheSoftTopOfAMovingJeep",
                VehicleDeckGameTests::aPlayerRidesOnTheSoftTopOfAMovingJeep);
        test(
                "aLowGateStopsADeckRiderAndTheTruckDrivesOn",
                VehicleDeckGameTests::aLowGateStopsADeckRiderAndTheTruckDrivesOn);
        test(
                "aTiltOfThirtyFiveDegreesThrowsADeckRiderOff",
                VehicleDeckGameTests::aTiltOfThirtyFiveDegreesThrowsADeckRiderOff);
        test(
                "whoFallsBehindADrivingTruckIsNotOnItsDeck",
                VehicleDeckGameTests::whoFallsBehindADrivingTruckIsNotOnItsDeck);
        test(
                "twentySevenStacksAreThereAfterAReload",
                VehicleDeckGameTests::twentySevenStacksAreThereAfterAReload);
        test(
                "aSneakClickAlongTheTruckOpensItsGoodsOnce",
                VehicleDeckGameTests::aSneakClickAlongTheTruckOpensItsGoodsOnce);
        test("bothCabSeatsOpenTheGoods", VehicleDeckGameTests::bothCabSeatsOpenTheGoods);
        test(
                "aJeepIsNoCustomInventoryScreen",
                VehicleDeckGameTests::aJeepIsNoCustomInventoryScreen);
        test(
                "aHopperUnderTheCabTakesTheGoods",
                VehicleDeckGameTests::aHopperUnderTheCabTakesTheGoods);
        test(
                "theDriverPicksUpAnItemAtTheSeatAndNoneAtTheExactNoseOrTailAtZeroAndAtFortyFiveDegrees",
                VehicleDeckGameTests
                        ::theDriverPicksUpAnItemAtTheSeatAndNoneAtTheExactNoseOrTailAtZeroAndAtFortyFiveDegrees);

        // Solid cars, bumps and animals that push (Task 8).
        test(
                "aPlayerCannotWalkThroughAParkedJeep",
                VehicleContactGameTests::aPlayerCannotWalkThroughAParkedJeep);
        test(
                "aPlayerWalksOverTheHoodAndStandsOnTheTruckDeck",
                VehicleContactGameTests::aPlayerWalksOverTheHoodAndStandsOnTheTruckDeck);
        test(
                "aChickenWalksUnderTheTruckDeck",
                VehicleContactGameTests::aChickenWalksUnderTheTruckDeck);
        test(
                "aChickenUnderTheDeckWalksOutWhenTheTruckLosesAWheel",
                VehicleContactGameTests::aChickenUnderTheDeckWalksOutWhenTheTruckLosesAWheel);
        test(
                "aPlayerWhoPlacesAChassisWalksOutOfIt",
                VehicleContactGameTests::aPlayerWhoPlacesAChassisWalksOutOfIt);
        test(
                "aJeepWithARiderOfFullResistanceStillTurnsAndDrives",
                VehicleContactGameTests::aJeepWithARiderOfFullResistanceStillTurnsAndDrives);
        test(
                "twoJeepsThatMeetStopAndStayApart",
                VehicleContactGameTests::twoJeepsThatMeetStopAndStayApart);
        test(
                "twoConnectedDriversWhoMeetStopWithNoSetBack",
                VehicleContactGameTests::twoConnectedDriversWhoMeetStopWithNoSetBack);
        test(
                "twoConnectedDriversWhoMeetAtASlantDoNotDriveIntoEachOther",
                VehicleContactGameTests::twoConnectedDriversWhoMeetAtASlantDoNotDriveIntoEachOther);
        test(
                "aDrivenJeepPushesAParkedOneSlowlyAndAWallStopsBoth",
                VehicleContactGameTests::aDrivenJeepPushesAParkedOneSlowlyAndAWallStopsBoth);
        test(
                "anAdultTriceratopsPushesAParkedJeepAndNotTheTruck",
                VehicleContactGameTests::anAdultTriceratopsPushesAParkedJeepAndNotTheTruck);
        test(
                "anAdultBrachiosaurusPushesBoth",
                VehicleContactGameTests::anAdultBrachiosaurusPushesBoth);
        test(
                "anAdultTyrannosaurusPushesTheTruckSlower",
                VehicleContactGameTests::anAdultTyrannosaurusPushesTheTruckSlower);
        test(
                "aCowThatWalksAgainstAParkedJeepShovesItALittle",
                VehicleContactGameTests::aCowThatWalksAgainstAParkedJeepShovesItALittle);
        test(
                "aHeavyAnimalPushesWithItsHeadAndACowOnlyWithItsBody",
                VehicleContactGameTests::aHeavyAnimalPushesWithItsHeadAndACowOnlyWithItsBody);
        // Hits and pushes of a moving vehicle (Task 8).
        test(
                "anAdultTriceratopsStopsAJeepAndAFastJeepHurtsItOnce",
                VehicleRunOverGameTests::anAdultTriceratopsStopsAJeepAndAFastJeepHurtsItOnce);
        test(
                "aSlowJeepPushesACowAsideWithNoDamage",
                VehicleRunOverGameTests::aSlowJeepPushesACowAsideWithNoDamage);
        test(
                "aPlayerInTheWayOfASlowJeepIsPushedAlongAndAside",
                VehicleRunOverGameTests::aPlayerInTheWayOfASlowJeepIsPushedAlongAndAside);
        test(
                "aFastJeepHurtsACowOncePerContact",
                VehicleRunOverGameTests::aFastJeepHurtsACowOncePerContact);
        test(
                "fourLatePacketsAcrossACowHitItOnce",
                VehicleRunOverGameTests::fourLatePacketsAcrossACowHitItOnce);
        test(
                "aCowOnTheWayOfARefusedMoveIsNotHit",
                VehicleRunOverGameTests::aCowOnTheWayOfARefusedMoveIsNotHit);
        test(
                "aTargetWithResistancePointSixFiveMovesAboutAThirdAsFar",
                VehicleRunOverGameTests::aTargetWithResistancePointSixFiveMovesAboutAThirdAsFar);
        test(
                "aCowRunOverByADriverGivesExperienceAndHisKill",
                VehicleRunOverGameTests::aCowRunOverByADriverGivesExperienceAndHisKill);
        test(
                "aCowHitAtASetReverseSpeedAboveTheThresholdTakesOneHit",
                VehicleRunOverGameTests::aCowHitAtASetReverseSpeedAboveTheThresholdTakesOneHit);
        test(
                "aJeepThatFallsOntoACowAtNoRoadSpeedDoesNotHurtIt",
                VehicleRunOverGameTests::aJeepThatFallsOntoACowAtNoRoadSpeedDoesNotHurtIt);
        test(
                "aRollingJeepWithNobodyInItGivesNoKill",
                VehicleRunOverGameTests::aRollingJeepWithNobodyInItGivesNoKill);
        test(
                "aCowThatSurvivesAFastHitPanics",
                VehicleRunOverGameTests::aCowThatSurvivesAFastHitPanics);
        test(
                "aCowThatASlowJeepPushesDoesNotPanic",
                VehicleRunOverGameTests::aCowThatASlowJeepPushesDoesNotPanic);
        test(
                "aCowOnTheDeckIsNotHitByItsOwnTruck",
                VehicleRunOverGameTests::aCowOnTheDeckIsNotHitByItsOwnTruck);
        test(
                "aChangedKnockbackResistanceOfATrackedAnimalReachesTheClient",
                VehicleRunOverGameTests
                        ::aChangedKnockbackResistanceOfATrackedAnimalReachesTheClient);

        // Through a portal (Task 20).
        test(
                "aJeepThatChangesLevelKeepsItsPartsDyeDiscAndSeats",
                VehiclePortalGameTests::aJeepThatChangesLevelKeepsItsPartsDyeDiscAndSeats);
        test(
                "aTruckThatChangesLevelKeepsItsGoodsAndDropsNothing",
                VehiclePortalGameTests::aTruckThatChangesLevelKeepsItsGoodsAndDropsNothing);
        test(
                "afterTheTripThereIsOneVehicleWithItsSections",
                VehiclePortalGameTests::afterTheTripThereIsOneVehicleWithItsSections);
        test(
                "theExitPlaceIsFreeForTheWholeTruckBesideAWall",
                VehiclePortalGameTests::theExitPlaceIsFreeForTheWholeTruckBesideAWall);
        test(
                "aJeepComesOutWithGroundUnderEachWheel",
                VehiclePortalGameTests::aJeepComesOutWithGroundUnderEachWheel);
        test("aJeepDoesNotComeOutInLava", VehiclePortalGameTests::aJeepDoesNotComeOutInLava);
        test(
                "withNoFreePlaceTheJeepStaysWithItsRiders",
                VehiclePortalGameTests::withNoFreePlaceTheJeepStaysWithItsRiders);
        test(
                "aJeepParkedAtAnUnloadedExitIsNotDrivenInto",
                VehiclePortalGameTests::aJeepParkedAtAnUnloadedExitIsNotDrivenInto);
        test(
                "theDriversClientDrivesOnAfterTheTrip",
                VehiclePortalGameTests::theDriversClientDrivesOnAfterTheTrip);
        test(
                "aTripInsideOneLevelStopsTheCarAndKeepsTheRider",
                VehiclePortalGameTests::aTripInsideOneLevelStopsTheCarAndKeepsTheRider);
        test(
                "aCommandToAnotherLevelTakesItsOwnPlaceAndKeepsTheSeats",
                VehiclePortalGameTests::aCommandToAnotherLevelTakesItsOwnPlaceAndKeepsTheSeats);
        test(
                "aPortalInFrontOfTheNoseDoesNothingUntilTheSeatsReachIt",
                VehiclePortalGameTests::aPortalInFrontOfTheNoseDoesNothingUntilTheSeatsReachIt);
        test(
                "aJeepThatGoesThroughAndBackIsHomeWithBothRiders",
                VehiclePortalGameTests::aJeepThatGoesThroughAndBackIsHomeWithBothRiders);
        test(
                "anEmptyJeepThatRollsIntoAPortalGoesThroughAndStandsThere",
                VehiclePortalGameTests::anEmptyJeepThatRollsIntoAPortalGoesThroughAndStandsThere);
        test(
                "aJeepComesOutInShallowWaterAndNotOverALake",
                VehiclePortalGameTests::aJeepComesOutInShallowWaterAndNotOverALake);
        test(
                "aJeepComesOutWithRoomForTheHeadOnEachSeat",
                VehiclePortalGameTests::aJeepComesOutWithRoomForTheHeadOnEachSeat);
        test(
                "aTruckComesOutTurnedWhereOnlyATurnedPlaceIsFree",
                VehiclePortalGameTests::aTruckComesOutTurnedWhereOnlyATurnedPlaceIsFree);
        test(
                "aJeepDoesNotComeOutOnTheRoofOfTheNether",
                VehiclePortalGameTests::aJeepDoesNotComeOutOnTheRoofOfTheNether);
        test(
                "twoJeepsThatGoInOneTickComeOutSideBySide",
                VehiclePortalGameTests::twoJeepsThatGoInOneTickComeOutSideBySide);
        test(
                "aRiderWhoIsLeftBehindHasHisOwnViewAndNoSeat",
                VehiclePortalGameTests::aRiderWhoIsLeftBehindHasHisOwnViewAndNoSeat);
        test(
                "aTeleportThatFailsLeavesTheSeatsWorking",
                VehiclePortalGameTests::aTeleportThatFailsLeavesTheSeatsWorking);
        test(
                "aCopyBehindThePortalStopsTheTripWithNoText",
                VehiclePortalGameTests::aCopyBehindThePortalStopsTheTripWithNoText);
        test(
                "aVehicleThatTheNewLevelRefusesLeavesNoBody",
                VehiclePortalGameTests::aVehicleThatTheNewLevelRefusesLeavesNoBody);

        // Kinds of ground, water, leaves, ramps, falls and landings (Task 10).
        test("sandIsSlowerThanStone", VehicleTerrainGameTests::sandIsSlowerThanStone);
        test("iceKeepsTheSpeedAndTurnsWide", VehicleTerrainGameTests::iceKeepsTheSpeedAndTurnsWide);
        test("shallowWaterHalvesTheSpeed", VehicleTerrainGameTests::shallowWaterHalvesTheSpeed);
        test(
                "theKindOfGroundIsThatOfTheBlockUnderTheRearPoint",
                VehicleTerrainGameTests::theKindOfGroundIsThatOfTheBlockUnderTheRearPoint);
        test(
                "onMixedGroundTheRowUnderTheRearPointOfEachVehicleCounts",
                VehicleTerrainGameTests::onMixedGroundTheRowUnderTheRearPointOfEachVehicleCounts);
        test(
                "aConnectedJeepAtSpeedBreaksNaturalLeavesAndVinesAndStopsAtTheLog",
                VehicleTerrainGameTests
                        ::aConnectedJeepAtSpeedBreaksNaturalLeavesAndVinesAndStopsAtTheLog);
        test(
                "leavesCostAConnectedJeepSomeSpeed",
                VehicleTerrainGameTests::leavesCostAConnectedJeepSomeSpeed);
        test(
                "aConnectedJeepLeavesPlayerPlacedLeaves",
                VehicleTerrainGameTests::aConnectedJeepLeavesPlayerPlacedLeaves);
        test(
                "aConnectedJeepBreaksNothingWhereItsDriverMayNotBuild",
                VehicleTerrainGameTests::aConnectedJeepBreaksNothingWhereItsDriverMayNotBuild);
        test(
                "aSlowConnectedJeepBreaksNoLeaf",
                VehicleTerrainGameTests::aSlowConnectedJeepBreaksNoLeaf);
        test(
                "aConnectedJeepBreaksNoLeavesBehindAWallOfLogs",
                VehicleTerrainGameTests::aConnectedJeepBreaksNoLeavesBehindAWallOfLogs);
        test(
                "leavesBehindAWallDoNotSlowAConnectedJeep",
                VehicleTerrainGameTests::leavesBehindAWallDoNotSlowAConnectedJeep);
        test(
                "atFullTopSpeedOverATwoBlockRampTheJeepIsInTheAirForTenTicksOrMore",
                VehicleTerrainGameTests
                        ::atFullTopSpeedOverATwoBlockRampTheJeepIsInTheAirForTenTicksOrMore);
        test(
                "overTheTopOfAHillItDoesNotJump",
                VehicleTerrainGameTests::overTheTopOfAHillItDoesNotJump);
        test(
                "atFullTopSpeedDownASlopeOfOneInTwoItIsNeverInTheAirAndCanDrift",
                VehicleTerrainGameTests
                        ::atFullTopSpeedDownASlopeOfOneInTwoItIsNeverInTheAirAndCanDrift);
        test(
                "aOneBlockStepDownAtTopSpeedIsNoFlight",
                VehicleTerrainGameTests::aOneBlockStepDownAtTopSpeedIsNoFlight);
        test(
                "overACliffOfThreeBlocksItIsInTheAir",
                VehicleTerrainGameTests::overACliffOfThreeBlocksItIsInTheAir);
        test(
                "noKeySpinsOrRollsTheVehicleInTheAir",
                VehicleTerrainGameTests::noKeySpinsOrRollsTheVehicleInTheAir);
        test(
                "aNoseFirstLandingHalvesTheSpeedAndHurtsNobody",
                VehicleTerrainGameTests::aNoseFirstLandingHalvesTheSpeedAndHurtsNobody);
        test(
                "aJeepAndATruckThatLeaveARampOverTheSideStandOnTheirWheelsAndStopWhenTheDriverBrakes",
                VehicleTerrainGameTests
                        ::aJeepAndATruckThatLeaveARampOverTheSideStandOnTheirWheelsAndStopWhenTheDriverBrakes);
        test(
                "theFootBrakeWorksFromTheFirstTickAfterALandingBesideTheRamp",
                VehicleTerrainGameTests
                        ::theFootBrakeWorksFromTheFirstTickAfterALandingBesideTheRamp);
        test(
                "aConnectedHonestJeepOverTheRampAndBackToTheGroundIsNeverSetBack",
                VehicleTerrainGameTests
                        ::aConnectedHonestJeepOverTheRampAndBackToTheGroundIsNeverSetBack);
        test(
                "aConnectedHonestJeepUpAndDownAOneInTwoSlopeIsNeverSetBack",
                VehicleTerrainGameTests::aConnectedHonestJeepUpAndDownAOneInTwoSlopeIsNeverSetBack);
        test(
                "anObserverOfAConnectedJumpGetsTheAirBitThePitchDownUpAndBackToZeroAndTheLandingEvent",
                VehicleTerrainGameTests
                        ::anObserverOfAConnectedJumpGetsTheAirBitThePitchDownUpAndBackToZeroAndTheLandingEvent);
        test(
                "aBadLandingOfAMockDrivenJeepSendsTheBadLandingEvent",
                VehicleTerrainGameTests::aBadLandingOfAMockDrivenJeepSendsTheBadLandingEvent);
        test(
                "aJeepWithAClaimedSpeedRollsOnWithNoMoreThanItsTopSpeed",
                VehicleTerrainGameTests::aJeepWithAClaimedSpeedRollsOnWithNoMoreThanItsTopSpeed);
        test(
                "aTruckComesFreeOfAWallAndNeverJumpsToTheSide",
                VehicleTerrainGameTests::aTruckComesFreeOfAWallAndNeverJumpsToTheSide);
        // Over the side edge of a ramp (Task 10).
        test(
                "aJeepOverTheSideEdgeOfAnyRampHasNoJolt",
                VehicleEdgeGameTests::aJeepOverTheSideEdgeOfAnyRampHasNoJolt);
        test(
                "aTruckOverTheSideEdgeOfAnyRampHasNoJolt",
                VehicleEdgeGameTests::aTruckOverTheSideEdgeOfAnyRampHasNoJolt);
        test(
                "aVehicleParkedHalfOverTheEdgeIsStillAndDrivesOffToBothSides",
                VehicleEdgeGameTests::aVehicleParkedHalfOverTheEdgeIsStillAndDrivesOffToBothSides);
        test(
                "aConnectedHonestJeepOverTheSideOfARampIsNeverSetBack",
                VehicleEdgeGameTests::aConnectedHonestJeepOverTheSideOfARampIsNeverSetBack);
        test(
                "aConnectedHonestTruckOverTheSideOfARampIsNeverSetBack",
                VehicleEdgeGameTests::aConnectedHonestTruckOverTheSideOfARampIsNeverSetBack);

        // Round 1 of Task 8: contacts, pushes and hits.
        test(
                "aPlayerBehindTheCabStaysOnTheDeckWhenTheTruckReversesInATurn",
                VehicleContactGameTests
                        ::aPlayerBehindTheCabStaysOnTheDeckWhenTheTruckReversesInATurn);
        test(
                "aDriverWhoseMovesComeLatePushesWithNoStopUntilHeBrakes",
                VehicleContactGameTests::aDriverWhoseMovesComeLatePushesWithNoStopUntilHeBrakes);
        test(
                "aParkedJeepHalfABlockAheadIsNotPushed",
                VehicleContactGameTests::aParkedJeepHalfABlockAheadIsNotPushed);
        test(
                "aPushedJeepTakesACowAlongAndDoesNotRunItOver",
                VehicleContactGameTests::aPushedJeepTakesACowAlongAndDoesNotRunItOver);
        test(
                "aHeavyAnimalDoesNotPushAParkedJeepThroughAFence",
                VehicleContactGameTests::aHeavyAnimalDoesNotPushAParkedJeepThroughAFence);
        test(
                "aFastJeepAtASlantHitsOnlyWhoIsNearItsVisibleSide",
                VehicleRunOverGameTests::aFastJeepAtASlantHitsOnlyWhoIsNearItsVisibleSide);
        test(
                "aFastJeepHurtsAPlayerOnceAndThrowsHim",
                VehicleRunOverGameTests::aFastJeepHurtsAPlayerOnceAndThrowsHim);
        test(
                "withPvpOffNoJeepHurtsOrThrowsAPlayer",
                VehicleRunOverGameTests::withPvpOffNoJeepHurtsOrThrowsAPlayer);
        test(
                "aCreativePlayerIsNotThrownAndAFlyingOneIsNotEvenPushed",
                VehicleRunOverGameTests::aCreativePlayerIsNotThrownAndAFlyingOneIsNotEvenPushed);
        test(
                "withNoDamageInTheConfigAJeepThrowsOnlyWhomItMayHurt",
                VehicleRunOverGameTests::withNoDamageInTheConfigAJeepThrowsOnlyWhomItMayHurt);
        test(
                "aPassengerWhoGetsOutIsNotHitByTheTailOfTheTruck",
                VehicleRunOverGameTests::aPassengerWhoGetsOutIsNotHitByTheTailOfTheTruck);

        // Where a vehicle stands for somebody who sees it (Task 9).
        test(
                "aWatcherHasTheExactPlaceAndYawOfATruckThatHasRolledOut",
                VehicleExactPoseGameTests::aWatcherHasTheExactPlaceAndYawOfATruckThatHasRolledOut);
        test(
                "aWatcherHasTheExactPlaceAndYawOfAJeepThatItsDriverHasParked",
                VehicleExactPoseGameTests
                        ::aWatcherHasTheExactPlaceAndYawOfAJeepThatItsDriverHasParked);
        test(
                "aNewWatcherOfAParkedTruckGetsItsExactYawOnceAndThenNothing",
                VehicleExactPoseGameTests
                        ::aNewWatcherOfAParkedTruckGetsItsExactYawOnceAndThenNothing);

        // The four colours and a dye from the seat (Task 22A).
        test(
                "aRiderWhoUsesADyeFromHisSeatColoursTheSeatsOfAJeepAndOfATruck",
                VehiclePaintGameTests
                        ::aRiderWhoUsesADyeFromHisSeatColoursTheSeatsOfAJeepAndOfATruck);
        test(
                "aRidersDyeCostsOneDyeAndTheSameDyeAgainCostsNothing",
                VehiclePaintGameTests::aRidersDyeCostsOneDyeAndTheSameDyeAgainCostsNothing);
        test(
                "aRiderWhoUsesBreadFromHisSeatStillEatsIt",
                VehiclePaintGameTests::aRiderWhoUsesBreadFromHisSeatStillEatsIt);
        test(
                "aRidersWetSpongeClearsOnlyTheSeats",
                VehiclePaintGameTests::aRidersWetSpongeClearsOnlyTheSeats);
        test(
                "aRidersWetSpongeOnTheRoadClearsTheSeatsAndIsNotPlaced",
                VehiclePaintGameTests::aRidersWetSpongeOnTheRoadClearsTheSeatsAndIsNotPlaced);
        test(
                "aRidersDyeOnTheRoadColoursTheSeatsAndHisDrySpongeIsPlaced",
                VehiclePaintGameTests::aRidersDyeOnTheRoadColoursTheSeatsAndHisDrySpongeIsPlaced);
        test(
                "aRiderWithAWetSpongeStillPullsALever",
                VehiclePaintGameTests::aRiderWithAWetSpongeStillPullsALever);
        test(
                "aRiderWhoMayNotBuildCannotDyeTheSeats",
                VehiclePaintGameTests::aRiderWhoMayNotBuildCannotDyeTheSeats);
        test(
                "aBodyDyeAfterANumberColourKeepsTheNumberColour",
                VehiclePaintGameTests::aBodyDyeAfterANumberColourKeepsTheNumberColour);
        test(
                "fourColoursHoldTogetherThroughAReload",
                VehiclePaintGameTests::fourColoursHoldTogetherThroughAReload);
        test(
                "aSaveWithTwoColoursLoadsWithNoNumberAndNoSeatColour",
                VehiclePaintGameTests::aSaveWithTwoColoursLoadsWithNoNumberAndNoSeatColour);
        test(
                "theSeatsPartComesOffAndGoesOnAgainWithItsColour",
                VehiclePaintGameTests::theSeatsPartComesOffAndGoesOnAgainWithItsColour);
        // The colours on the items of the parts (F1.15 V15).
        test(
                "aPaintedJeepTakenApartByTheWrenchKeepsEachColourOnItsItem",
                VehiclePaintGameTests::aPaintedJeepTakenApartByTheWrenchKeepsEachColourOnItsItem);
        test("theSameAfterFiveHits", VehiclePaintGameTests::theSameAfterFiveHits);
        test(
                "thePartsBuiltAgainGiveTheSameFourColours",
                VehiclePaintGameTests::thePartsBuiltAgainGiveTheSameFourColours);
        test(
                "plainSeatsOnAVehicleClearTheSeatColour",
                VehiclePaintGameTests::plainSeatsOnAVehicleClearTheSeatColour);
        test("twoPlainWheelsStillStack", VehiclePaintGameTests::twoPlainWheelsStillStack);
        test(
                "aPaintedTruckKeepsItsColourOnTheChassis",
                VehiclePaintGameTests::aPaintedTruckKeepsItsColourOnTheChassis);
        test("aCustomNameStaysOnTheBodyItem", VehiclePaintGameTests::aCustomNameStaysOnTheBodyItem);
        // The wheels, the soft top and the doors (F1.15 V17).
        test(
                "everyZoneOfTheTableShowsTogetherAndSurvivesAReload",
                VehiclePaintGameTests::everyZoneOfTheTableShowsTogetherAndSurvivesAReload);
        test(
                "aDyeOnATruckWheelColoursTheBody",
                VehiclePaintGameTests::aDyeOnATruckWheelColoursTheBody);
        test(
                "aWetSpongeOnAWheelClearsTheWheelsOnly",
                VehiclePaintGameTests::aWetSpongeOnAWheelClearsTheWheelsOnly);
        test(
                "aRedWheelTakenOffIsARedWheelItem",
                VehiclePaintGameTests::aRedWheelTakenOffIsARedWheelItem);
        test(
                "aLaterWheelOrDoorTakesTheColourOfTheFirstOne",
                VehiclePaintGameTests::aLaterWheelOrDoorTakesTheColourOfTheFirstOne);

        // A dye click from outside (Task 22B).
        test(
                "aDyeAimedAtTheTwentyOneColoursOnlyTheNumber",
                DyeAimGameTests::aDyeAimedAtTheTwentyOneColoursOnlyTheNumber);
        test(
                "aDyeAimedAtTheHoodNumberFromAboveColoursOnlyTheNumber",
                DyeAimGameTests::aDyeAimedAtTheHoodNumberFromAboveColoursOnlyTheNumber);
        test("aDyeOnTheDoorColoursTheDoors", DyeAimGameTests::aDyeOnTheDoorColoursTheDoors);
        test(
                "aDyeOnTheRightSideNeverColoursTheNumberThroughTheCar",
                DyeAimGameTests::aDyeOnTheRightSideNeverColoursTheNumberThroughTheCar);
        test(
                "sneakAndADyeOnTheNumberStillColoursTheStripes",
                DyeAimGameTests::sneakAndADyeOnTheNumberStillColoursTheStripes);
        test(
                "onAStepTheNumberIsFoundOnTheTiltedBody",
                DyeAimGameTests::onAStepTheNumberIsFoundOnTheTiltedBody);
        test(
                "aDyeAimedOverTheDoorAtABackrestColoursOnlyTheSeats",
                DyeAimGameTests::aDyeAimedOverTheDoorAtABackrestColoursOnlyTheSeats);
        test(
                "aDyeAtASoftTopJeepFromOutsideNeverColoursTheSeats",
                DyeAimGameTests::aDyeAtASoftTopJeepFromOutsideNeverColoursTheSeats);
        test(
                "aDyeOnATruckColoursItsDoorsOrItsCamouflage",
                DyeAimGameTests::aDyeOnATruckColoursItsDoorsOrItsCamouflage);
        test(
                "aWetSpongeAimedAtTheNumberClearsOnlyTheNumber",
                DyeAimGameTests::aWetSpongeAimedAtTheNumberClearsOnlyTheNumber);
        test(
                "aClickBeforeTheTurnReachesTheServerColoursWhatIsClicked",
                DyeAimGameTests::aClickBeforeTheTurnReachesTheServerColoursWhatIsClicked);
        test(
                "aDyeOrASpongeAtTheTopOfABackrestIsForTheSeats",
                DyeAimGameTests::aDyeOrASpongeAtTheTopOfABackrestIsForTheSeats);
        test(
                "theTopOfABackrestIsNotReachedUnderTheSoftTopOrBehindABlock",
                DyeAimGameTests::theTopOfABackrestIsNotReachedUnderTheSoftTopOrBehindABlock);
        // The stripes, the wheels, the soft top and the doors take a dye too (F1.15 V17).
        test(
                "aDyeOnTheStripeColoursTheStripesWithNoSneak",
                DyeAimGameTests::aDyeOnTheStripeColoursTheStripesWithNoSneak);
        test(
                "aDyeOnTheHoodOrTheTailColoursTheBody",
                DyeAimGameTests::aDyeOnTheHoodOrTheTailColoursTheBody);
        test("aDyeOnAWheelColoursTheWheels", DyeAimGameTests::aDyeOnAWheelColoursTheWheels);
        test("aDyeOnTheCanvasColoursTheSoftTop", DyeAimGameTests::aDyeOnTheCanvasColoursTheSoftTop);
        test("sneakIsStillTheStripes", DyeAimGameTests::sneakIsStillTheStripes);
        test(
                "aDyeThroughTheOpeningOfADoorThatIsOffColoursTheSeats",
                DyeAimGameTests::aDyeThroughTheOpeningOfADoorThatIsOffColoursTheSeats);

        // The horn and the crashes (Task 12).
        test(
                "theHornPlaysOnceForTwoPressesInsideTenTicks",
                VehicleSoundGameTests::theHornPlaysOnceForTwoPressesInsideTenTicks);
        test(
                "aChangedClientThatPressesInEachTickSoundsFourHornsInFortyTicks",
                VehicleSoundGameTests
                        ::aChangedClientThatPressesInEachTickSoundsFourHornsInFortyTicks);
        test("aSculkSensorHearsTheHorn", VehicleSoundGameTests::aSculkSensorHearsTheHorn);
        // A horn that sounds while its key is held (F1.15 V16a).
        test(
                "aPressAndAReleaseInOneTickStillSoundTheHornOnce",
                VehicleSoundGameTests::aPressAndAReleaseInOneTickStillSoundTheHornOnce);
        test(
                "aHeldHornSendsOneSoundPacketAndNoMoreInFortyTicks",
                VehicleSoundGameTests::aHeldHornSendsOneSoundPacketAndNoMoreInFortyTicks);
        test(
                "theHornEndsWhenTheDriversChangeInOneTick",
                VehicleSoundGameTests::theHornEndsWhenTheDriversChangeInOneTick);
        test(
                "tenSecondsOfHornLeaveNoBitAfterRelease",
                VehicleSoundGameTests::tenSecondsOfHornLeaveNoBitAfterRelease);
        test(
                "theHornEndsWhenTheDriverGetsOut",
                VehicleSoundGameTests::theHornEndsWhenTheDriverGetsOut);
        test(
                "aDriverWhoLeavesTheGameWithTheHornHeldLeavesNoHorn",
                VehicleSoundGameTests::aDriverWhoLeavesTheGameWithTheHornHeldLeavesNoHorn);
        test("aPassengersHornOffIsRefused", VehicleSoundGameTests::aPassengersHornOffIsRefused);
        test(
                "aCrashAtTopSpeedIsLouderThanASlowBumpAndNoneIsAboveOne",
                VehicleSoundGameTests::aCrashAtTopSpeedIsLouderThanASlowBumpAndNoneIsAboveOne);
        test(
                "aScrapeOfFortyTicksGivesAtLeastTwoCrashSoundsAndNoTwoLessThanTenTicksApart",
                VehicleSoundGameTests
                        ::aScrapeOfFortyTicksGivesAtLeastTwoCrashSoundsAndNoTwoLessThanTenTicksApart);
        test(
                "hardBrakingAloneGivesNoCrashSound",
                VehicleSoundGameTests::hardBrakingAloneGivesNoCrashSound);
        test(
                "aDeadStopInTheOpenGivesNoCrashSound",
                VehicleSoundGameTests::aDeadStopInTheOpenGivesNoCrashSound);
        test(
                "aJeepThatHitsAParkedOneGivesOneCrashSound",
                VehicleSoundGameTests::aJeepThatHitsAParkedOneGivesOneCrashSound);
        test(
                "aHitOnACarThatDrivesAwayIsHeard",
                VehicleSoundGameTests::aHitOnACarThatDrivesAwayIsHeard);
        test(
                "aJeepThatFollowsCloselyAndBrakesGivesNoCrashSound",
                VehicleSoundGameTests::aJeepThatFollowsCloselyAndBrakesGivesNoCrashSound);
        test(
                "theThudOfABlowOnTheRoofComesTenTicksAfterACrash",
                VehicleSoundGameTests::theThudOfABlowOnTheRoofComesTenTicksAfterACrash);

        // Riders on a slope (Task 11).
        test(
                "ridersOnASlopeSitInTheJeepAndNotAboveIt",
                VehicleSeatGameTests::ridersOnASlopeSitInTheJeepAndNotAboveIt);
        test(
                "upASlopeTheDriverRisesEvenlyWithNoHopAtASlab",
                VehicleSeatGameTests::upASlopeTheDriverRisesEvenlyWithNoHopAtASlab);
        test(
                "gettingInOnASideWithNoDoorSendsNoDoorEvent",
                VehicleSeatGameTests::gettingInOnASideWithNoDoorSendsNoDoorEvent);
        // Animals and a parked vehicle under their feet (F1.15 V20).
        test(
                "aCowWalksStraightAcrossAParkedVehicle",
                VehicleWalkOnGameTests::aCowWalksStraightAcrossAParkedVehicle);
        test(
                "aChickenWalksStraightAcrossAParkedVehicle",
                VehicleWalkOnGameTests::aChickenWalksStraightAcrossAParkedVehicle);
        test(
                "aGallimimusWalksStraightAcrossAParkedVehicle",
                VehicleWalkOnGameTests::aGallimimusWalksStraightAcrossAParkedVehicle);
        test(
                "aCowComesOntoAParkedVehicleToAPlayer",
                VehicleWalkOnGameTests::aCowComesOntoAParkedVehicleToAPlayer);
        test(
                "aChickenComesOntoAParkedVehicleToAPlayer",
                VehicleWalkOnGameTests::aChickenComesOntoAParkedVehicleToAPlayer);
        test(
                "aGallimimusComesOntoAParkedVehicleToAPlayer",
                VehicleWalkOnGameTests::aGallimimusComesOntoAParkedVehicleToAPlayer);
        test("fromFlatGroundNoAnimalGetsUp", VehicleWalkOnGameTests::fromFlatGroundNoAnimalGetsUp);
        test(
                "aTriceratopsStillShovesAParkedJeep",
                VehicleWalkOnGameTests::aTriceratopsStillShovesAParkedJeep);

        // Paths past and over a parked vehicle (F2.2 W18).
        test("aPathLeadsRoundAParkedJeep", VehiclePathGameTests::aPathLeadsRoundAParkedJeep);
        test(
                "aHeavyAnimalWalksRoundAParkedJeep",
                VehiclePathGameTests::aHeavyAnimalWalksRoundAParkedJeep);
        test(
                "aParasaurolophusWalksRoundAParkedJeep",
                VehiclePathGameTests::aParasaurolophusWalksRoundAParkedJeep);
        test(
                "aJeepPutInTheWayStopsItAndItFindsAnotherWayOrRefuses",
                VehiclePathGameTests::aJeepPutInTheWayStopsItAndItFindsAnotherWayOrRefuses);
        test(
                "aTruckThatDrivesIntoTheWayStopsItAndItFindsAnotherWayOrRefuses",
                VehiclePathGameTests
                        ::aTruckThatDrivesIntoTheWayStopsItAndItFindsAnotherWayOrRefuses);
        test(
                "aFarGoalIsNoReasonToShoveATruck",
                VehiclePathGameTests::aFarGoalIsNoReasonToShoveATruck);
        test(
                "aPathLeadsAHeavyAnimalRoundAParkedJeep",
                VehiclePathGameTests::aPathLeadsAHeavyAnimalRoundAParkedJeep);
        test(
                "anAdultTriceratopsShovesItsWayOutOfAPenThatAJeepCloses",
                VehiclePathGameTests::anAdultTriceratopsShovesItsWayOutOfAPenThatAJeepCloses);
        test(
                "aPathLeadsAHeavyAnimalThroughTheGateWithNoJeep",
                VehiclePathGameTests::aPathLeadsAHeavyAnimalThroughTheGateWithNoJeep);
        test(
                "aStepUpAtAJeepIsAWayForWhoShovesIt",
                VehiclePathGameTests::aStepUpAtAJeepIsAWayForWhoShovesIt);
        test(
                "aStepDownAtAJeepIsAWayForWhoShovesIt",
                VehiclePathGameTests::aStepDownAtAJeepIsAWayForWhoShovesIt);
        test("aPathLeadsASwimmerRoundAJeep", VehiclePathGameTests::aPathLeadsASwimmerRoundAJeep);
        test(
                "aJeepWithAPlayerInItClosesAPenForAll",
                VehiclePathGameTests::aJeepWithAPlayerInItClosesAPenForAll);
        test("tenParkedVehiclesAreAllSeen", VehiclePathGameTests::tenParkedVehiclesAreAllSeen);
        test(
                "aTruckThatRollsIsNoWallAndNoFloor",
                VehiclePathGameTests::aTruckThatRollsIsNoWallAndNoFloor);
        test(
                "aJeepOnATruckThatRollsDoesNotStand",
                VehiclePathGameTests::aJeepOnATruckThatRollsDoesNotStand);
        test(
                "aPenThatOnlyAJeepClosesGivesNoWay",
                VehiclePathGameTests::aPenThatOnlyAJeepClosesGivesNoWay);
        test(
                "aCowFindsItsWayOverAParkedVehicle",
                VehiclePathGameTests::aCowFindsItsWayOverAParkedVehicle);
        test(
                "aChickenFindsItsWayOverAParkedVehicle",
                VehiclePathGameTests::aChickenFindsItsWayOverAParkedVehicle);
        test(
                "aGallimimusFindsItsWayOverAParkedVehicle",
                VehiclePathGameTests::aGallimimusFindsItsWayOverAParkedVehicle);
        test(
                "aCowWalksOverAParkedVehicleUpToAPlayer",
                VehiclePathGameTests::aCowWalksOverAParkedVehicleUpToAPlayer);
        test(
                "aChickenWalksOverAParkedVehicleUpToAPlayer",
                VehiclePathGameTests::aChickenWalksOverAParkedVehicleUpToAPlayer);
        test(
                "aGallimimusWalksOverAParkedVehicleUpToAPlayer",
                VehiclePathGameTests::aGallimimusWalksOverAParkedVehicleUpToAPlayer);
        test(
                "aPathFromTheDeckDoesNotLeadDownThroughTheCab",
                VehiclePathGameTests::aPathFromTheDeckDoesNotLeadDownThroughTheCab);

        // A click on a vehicle as it is drawn, on a slope and on a wheel (F1.15 V3).
        test(
                "aClickOnTheDrawnDoorOfAJeepOnASlope",
                VehicleAimGameTests::aClickOnTheDrawnDoorOfAJeepOnASlope);
        test(
                "withTheCorrectedAimThePlayerSitsBehindTheWheel",
                VehicleAimGameTests::withTheCorrectedAimThePlayerSitsBehindTheWheel);
        test(
                "aSectionThatTheServerDoesNotReachIsNoTarget",
                VehicleAimGameTests::aSectionThatTheServerDoesNotReachIsNoTarget);
        test("aBlockBeforeTheDoorWins", VehicleAimGameTests::aBlockBeforeTheDoorWins);
        test("aCowBeforeTheDoorWins", VehicleAimGameTests::aCowBeforeTheDoorWins);
        test(
                "theSameClickThroughABlockDoesNothing",
                VehicleAimGameTests::theSameClickThroughABlockDoesNothing);
        test(
                "aPlaceOneBlockBesideTheShapeIsRefused",
                VehicleAimGameTests::aPlaceOneBlockBesideTheShapeIsRefused);
        test(
                "aLookDoesNotMoveTheWheelsOfAParkedVehicle",
                VehicleAimGameTests::aLookDoesNotMoveTheWheelsOfAParkedVehicle);
        test(
                "theWrenchOnTheLowerHalfOfEachWheelTakesTheLastPartOff",
                VehicleAimGameTests::theWrenchOnTheLowerHalfOfEachWheelTakesTheLastPartOff);
        test(
                "aDyeOnTheLowerHalfOfAWheelColoursTheVehicle",
                VehicleAimGameTests::aDyeOnTheLowerHalfOfAWheelColoursTheVehicle);
        test(
                "anEmptyHandOnTheLowerHalfOfAWheelGetsIn",
                VehicleAimGameTests::anEmptyHandOnTheLowerHalfOfAWheelGetsIn);

        // Fix round 1 of Task 9: getting out, leaving in a jump, and the deck on slopes.
        test(
                "atEachYawARiderStandsClearOfTheJeep",
                VehicleRiderGameTests::atEachYawARiderStandsClearOfTheJeep);
        test(
                "onABridgeTheDriverGetsOutOnTheSideWithGround",
                VehicleRiderGameTests::onABridgeTheDriverGetsOutOnTheSideWithGround);
        test(
                "theDriverDoesNotGetOutIntoLava",
                VehicleRiderGameTests::theDriverDoesNotGetOutIntoLava);
        test(
                "theDriverDoesNotGetOutThroughARowOfBars",
                VehicleRiderGameTests::theDriverDoesNotGetOutThroughARowOfBars);
        test(
                "aPlayerWhoLeavesInAJumpOnTheRoofStandsOnTheGround",
                VehicleRiderGameTests::aPlayerWhoLeavesInAJumpOnTheRoofStandsOnTheGround);
        test(
                "aDeckRiderStaysOnTheDeckUpAndDownARampAndOverAKerb",
                VehicleDeckGameTests::aDeckRiderStaysOnTheDeckUpAndDownARampAndOverAKerb);
        test(
                "aDeckRiderStaysOnTheTailEdgeAtFullSpeed",
                VehicleDeckGameTests::aDeckRiderStaysOnTheTailEdgeAtFullSpeed);
        test(
                "aDeckRiderIsNotHurtByTheWayDownOfTheTruck",
                VehicleDeckGameTests::aDeckRiderIsNotHurtByTheWayDownOfTheTruck);
        test(
                "aWatcherGetsThePlaceOfADeckRiderAndThatHeHasLeftIt",
                VehicleDeckPlaceGameTests::aWatcherGetsThePlaceOfADeckRiderAndThatHeHasLeftIt);
        test(
                "ofManyPlacesInOneTickOnlyTheLastGoesOn",
                VehicleDeckPlaceGameTests::ofManyPlacesInOneTickOnlyTheLastGoesOn);
        test(
                "aFalsePlaceOnTheDeckIsDropped",
                VehicleDeckPlaceGameTests::aFalsePlaceOnTheDeckIsDropped);
        test(
                "aPlaceInsideTheDeckOfADrivingTruckIsDropped",
                VehicleDeckPlaceGameTests::aPlaceInsideTheDeckOfADrivingTruckIsDropped);
        // The animals and dinosaurs that ride along (F1.15 V19).
        test("aCowOnTheDeckRidesAlong", VehicleDeckAnimalGameTests::aCowOnTheDeckRidesAlong);
        test(
                "aChickenOnTheHoodOfAJeepRidesAlong",
                VehicleDeckAnimalGameTests::aChickenOnTheHoodOfAJeepRidesAlong);
        test(
                "aGallimimusOnTheDeckRidesAlong",
                VehicleDeckAnimalGameTests::aGallimimusOnTheDeckRidesAlong);
        test(
                "aTriceratopsOnTheDeckDoesNotStopItsTruckAtAStep",
                VehicleDeckAnimalGameTests::aTriceratopsOnTheDeckDoesNotStopItsTruckAtAStep);
        test(
                "aCowThatJumpsOnTheDeckComesDownOnIt",
                VehicleDeckAnimalGameTests::aCowThatJumpsOnTheDeckComesDownOnIt);
        test(
                "aLowGateStopsTheCowAndTheTruckDrivesOn",
                VehicleDeckAnimalGameTests::aLowGateStopsTheCowAndTheTruckDrivesOn);
        test(
                "aTiltOfThirtyFiveDegreesThrowsTheCowOff",
                VehicleDeckAnimalGameTests::aTiltOfThirtyFiveDegreesThrowsTheCowOff);
        test("aDroppedItemStaysBehind", VehicleDeckAnimalGameTests::aDroppedItemStaysBehind);
        test(
                "aZombieAndAVillagerStayBehind",
                VehicleDeckAnimalGameTests::aZombieAndAVillagerStayBehind);
        test(
                "aCowThatSteppedOnInThisTickIsCarriedFromTheNext",
                VehicleDeckAnimalGameTests::aCowThatSteppedOnInThisTickIsCarriedFromTheNext);
        test(
                "aParkedTruckSearchesNothing",
                VehicleDeckAnimalGameTests::aParkedTruckSearchesNothing);
        test(
                "aWatcherGetsThePlaceOfACowOnTheDeckAndThatItHasLeftIt",
                VehicleDeckAnimalGameTests::aWatcherGetsThePlaceOfACowOnTheDeckAndThatItHasLeftIt);
        test(
                "aSleepingGallimimusTurnsWithTheTruck",
                VehicleDeckAnimalGameTests::aSleepingGallimimusTurnsWithTheTruck);
        test(
                "aCowOverTwoTrucksGoesWithTheFirst",
                VehicleDeckAnimalGameTests::aCowOverTwoTrucksGoesWithTheFirst);
        test(
                "aCowOnTheEdgeOfADockStaysThere",
                VehicleDeckAnimalGameTests::aCowOnTheEdgeOfADockStaysThere);
        test(
                "aCowThatStepsOffOntoADockStaysThere",
                VehicleDeckAnimalGameTests::aCowThatStepsOffOntoADockStaysThere);
        test(
                "aCowThatIsLoadedBeforeItsTruckStaysOnTheDeck",
                VehicleDeckAnimalGameTests::aCowThatIsLoadedBeforeItsTruckStaysOnTheDeck);
        test(
                "theTruckDoesNotRunOverTheCowThatItCarries",
                VehicleDeckAnimalGameTests::theTruckDoesNotRunOverTheCowThatItCarries);
        // The lights (Task 14).
        test(
                "theLightsGoOnAtNightWithADriverAndOffWithNone",
                VehicleLightGameTests::theLightsGoOnAtNightWithADriverAndOffWithNone);
        test(
                "theKeyHoldsTheLightsOffUntilTheDriverGetsOut",
                VehicleLightGameTests::theKeyHoldsTheLightsOffUntilTheDriverGetsOut);
        test("brakingSetsTheBrakeBit", VehicleLightGameTests::brakingSetsTheBrakeBit);
        test(
                "noLightBlockEverExistsOnTheServer",
                VehicleLightGameTests::noLightBlockEverExistsOnTheServer);
        test(
                "aSavedVehicleKeepsItsLightsAndTheHandOnTheSwitch",
                VehicleLightGameTests::aSavedVehicleKeepsItsLightsAndTheHandOnTheSwitch);
        test(
                "aNewDriverInTheSameTickGetsLightsThatWorkByThemselves",
                VehicleLightGameTests::aNewDriverInTheSameTickGetsLightsThatWorkByThemselves);
        test(
                "theLightKeyOfOneVehicleChangesNoBitOfAnother",
                VehicleLightGameTests::theLightKeyOfOneVehicleChangesNoBitOfAnother);

        // Leaves, lily pads, water and cars with no wheel on the ground (Task 10, round 1).
        test(
                "aConnectedTruckAtSixBlocksPerSecondOnGrassGetsThroughThirtyBlocksOfLeaves",
                VehicleNatureGameTests
                        ::aConnectedTruckAtSixBlocksPerSecondOnGrassGetsThroughThirtyBlocksOfLeaves);
        test(
                "aConnectedJeepBreaksThirtyTwoLeavesInATickAndTheyDropWhatLeavesDrop",
                VehicleNatureGameTests
                        ::aConnectedJeepBreaksThirtyTwoLeavesInATickAndTheyDropWhatLeavesDrop);
        test(
                "aConnectedJeepSinksThroughLilyPadsAndBreaksThoseThatItGoesThrough",
                VehicleNatureGameTests
                        ::aConnectedJeepSinksThroughLilyPadsAndBreaksThoseThatItGoesThrough);
        test(
                "aConnectedJeepSinksThroughLilyPadsThatItsDriverMayNotBreak",
                VehicleNatureGameTests::aConnectedJeepSinksThroughLilyPadsThatItsDriverMayNotBreak);
        test(
                "waterBreaksTheFallOfBothKindsOfDrivers",
                VehicleNatureGameTests::waterBreaksTheFallOfBothKindsOfDrivers);
        test(
                "aChangeOfSeatsInAFallDoesNotSaveTheDriver",
                VehicleNatureGameTests::aChangeOfSeatsInAFallDoesNotSaveTheDriver);
        test(
                "aJeepOverATrenchStaysThereAndDrivesOutWithTheGas",
                VehicleEdgeGameTests::aJeepOverATrenchStaysThereAndDrivesOutWithTheGas);
        test(
                "aSlowCarKeepsToItsLineOnABridgeWithGaps",
                VehicleEdgeGameTests::aSlowCarKeepsToItsLineOnABridgeWithGaps);
        test(
                "aJeepDrivesOnToTheDeckOfATruckAndParksThere",
                VehicleEdgeGameTests::aJeepDrivesOnToTheDeckOfATruckAndParksThere);
        test(
                "aDriverWhoGetsOutInASlideLeavesACarThatComesToRest",
                VehicleEdgeGameTests::aDriverWhoGetsOutInASlideLeavesACarThatComesToRest);
        test(
                "aCarThatRollsBackAtADiagonalSideSlidesOffAndDoesNotShake",
                VehicleEdgeGameTests::aCarThatRollsBackAtADiagonalSideSlidesOffAndDoesNotShake);
        test(
                "aCarWaitsWhereTheWorldIsNotLoaded",
                VehicleEdgeGameTests::aCarWaitsWhereTheWorldIsNotLoaded);
        test(
                "nobodyCanStopACarThatHasNoWheelOnTheGround",
                VehicleEdgeGameTests::nobodyCanStopACarThatHasNoWheelOnTheGround);
        test(
                "aParkedJeepOnAPillarUnderItsBellySlidesOffIt",
                VehicleEdgeGameTests::aParkedJeepOnAPillarUnderItsBellySlidesOffIt);
        test(
                "aConnectedTruckThatBrakesWithItsLastAxleOverTheEdgeIsDownInFortyTicks",
                VehicleEdgeGameTests
                        ::aConnectedTruckThatBrakesWithItsLastAxleOverTheEdgeIsDownInFortyTicks);

        // The winch, the car radio and the soft top key (Task 16).
        test("theTruckHasNoWinch", VehicleWinchGameTests::theTruckHasNoWinch);
        test(
                "theCableLetsGoWhenTheLogIsBroken",
                VehicleWinchGameTests::theCableLetsGoWhenTheLogIsBroken);
        test(
                "aCableOnAMovingVehicleFollowsItAndLetsGoWhenItIsRemoved",
                VehicleWinchGameTests::aCableOnAMovingVehicleFollowsItAndLetsGoWhenItIsRemoved);
        test(
                "theWinchPullsAJeepToALogAndStopsBeforeIt",
                VehicleWinchGameTests::theWinchPullsAJeepToALogAndStopsBeforeIt);
        test(
                "theWinchPullsAJeepOutOfATwoBlockHoleToAPost",
                VehicleWinchGameTests::theWinchPullsAJeepOutOfATwoBlockHoleToAPost);
        test(
                "theWinchPullsAJeepOutOfATwoBlockHoleToALowTreeTrunk",
                VehicleWinchGameTests::theWinchPullsAJeepOutOfATwoBlockHoleToALowTreeTrunk);
        test(
                "aConnectedHonestWinchLiftIsNeverSetBackAndARiseWithNoWinchIs",
                VehicleWinchGameTests
                        ::aConnectedHonestWinchLiftIsNeverSetBackAndARiseWithNoWinchIs);
        test(
                "anHonestDriverWhoseAnchorBreaksInTheLiftIsNotSetBack",
                VehicleWinchGameTests::anHonestDriverWhoseAnchorBreaksInTheLiftIsNotSetBack);
        test(
                "anHonestDriverWhoLetsTheGasGoInTheLiftIsNotSetBack",
                VehicleWinchGameTests::anHonestDriverWhoLetsTheGasGoInTheLiftIsNotSetBack);
        test(
                "aChangedClientOnACableNeitherFliesNorHoversAway",
                VehicleWinchGameTests::aChangedClientOnACableNeitherFliesNorHoversAway);
        test(
                "aDiscGoesInAndASecondDiscOfTheSameKindStartsTheSongAgain",
                VehicleExtrasGameTests::aDiscGoesInAndASecondDiscOfTheSameKindStartsTheSongAgain);
        test(
                "atTheEndOfTheSongTheRadioBitGoesOffAndTheDiscStays",
                VehicleExtrasGameTests::atTheEndOfTheSongTheRadioBitGoesOffAndTheDiscStays);
        test(
                "aPlayerWhoStartsToTrackDuringTheSongGetsTheBitOn",
                VehicleExtrasGameTests::aPlayerWhoStartsToTrackDuringTheSongGetsTheBitOn);
        test(
                "aPlayerWhoStartsToTrackAfterTheEndGetsTheBitOff",
                VehicleExtrasGameTests::aPlayerWhoStartsToTrackAfterTheEndGetsTheBitOff);
        test(
                "sneakAndAnEmptyHandOnTheCabTakeTheDiscOut",
                VehicleExtrasGameTests::sneakAndAnEmptyHandOnTheCabTakeTheDiscOut);
        test(
                "sneakAndAnEmptyHandOnTheDeckOpenTheStorageAndTheDiscStays",
                VehicleExtrasGameTests::sneakAndAnEmptyHandOnTheDeckOpenTheStorageAndTheDiscStays);
        test(
                "onTheCabWithNoDiscTheStorageOpens",
                VehicleExtrasGameTests::onTheCabWithNoDiscTheStorageOpens);
        test(
                "aDiscInTheHandGoesInFromTheDeck",
                VehicleExtrasGameTests::aDiscInTheHandGoesInFromTheDeck);
        test(
                "sneakWithAWrenchOnTheDeckStillTakesAPartOff",
                VehicleExtrasGameTests::sneakWithAWrenchOnTheDeckStillTakesAPartOff);
        test("aBrokenJeepDropsItsDisc", VehicleExtrasGameTests::aBrokenJeepDropsItsDisc);
        test(
                "afterAReloadTheDiscIsInAndTheRadioIsOff",
                VehicleExtrasGameTests::afterAReloadTheDiscIsInAndTheRadioIsOff);
        test(
                "aPortalInsideOneLevelStopsTheMusicAndLetsTheHookGo",
                VehicleExtrasGameTests::aPortalInsideOneLevelStopsTheMusicAndLetsTheHookGo);
        test(
                "theRoofKeyClosesAnOpenJeepAndOpensItToTheOpenFormAgain",
                VehicleExtrasGameTests::theRoofKeyClosesAnOpenJeepAndOpensItToTheOpenFormAgain);
        test(
                "theRoofStaysOpenUnderALowCeiling",
                VehicleExtrasGameTests::theRoofStaysOpenUnderALowCeiling);
        test(
                "theRoofKeyDoesNothingOnATruck",
                VehicleExtrasGameTests::theRoofKeyDoesNothingOnATruck);
        test("aClosedSoftTopStopsABite", VehicleExtrasGameTests::aClosedSoftTopStopsABite);
        test("aCableThatIsTooLongLetsGo", VehicleWinchGameTests::aCableThatIsTooLongLetsGo);
        test(
                "aPassengerWithTheRoofKeyDoesNotKeepTheWinchFromTheDriver",
                VehicleWinchGameTests::aPassengerWithTheRoofKeyDoesNotKeepTheWinchFromTheDriver);
        test(
                "aTrunkInTheThirdRowBehindTheEdgeBringsTheJeepOut",
                VehicleWinchGameTests::aTrunkInTheThirdRowBehindTheEdgeBringsTheJeepOut);
        test(
                "aFenceAtTheEdgeAloneHoldsTheJeepUntilTheGasGoes",
                VehicleWinchGameTests::aFenceAtTheEdgeAloneHoldsTheJeepUntilTheGasGoes);
        test(
                "aJeepOnItsCableDoesNotRiseOverAVehicleAtTheEdge",
                VehicleWinchGameTests::aJeepOnItsCableDoesNotRiseOverAVehicleAtTheEdge);
        test(
                "anHonestDriverWhoseGameStandsStillThenIsNotSetBack",
                VehicleWinchGameTests::anHonestDriverWhoseGameStandsStillThenIsNotSetBack);
        test(
                "aFastJeepWithALooseCableDoesNotCountAsHanging",
                VehicleWinchGameTests::aFastJeepWithALooseCableDoesNotCountAsHanging);
        test(
                "aJeepThatIsOutDoesNotClimbTheTreeToItsHook",
                VehicleWinchGameTests::aJeepThatIsOutDoesNotClimbTheTreeToItsHook);
        test("aLogOnAPillarIsNoBankToClimb", VehicleWinchGameTests::aLogOnAPillarIsNoBankToClimb);
        test(
                "theOldFormOfTheRoofStaysAfterAReload",
                VehicleExtrasGameTests::theOldFormOfTheRoofStaysAfterAReload);

        // The hook of the winch in the hand of a player (F1.15 V5a).
        test(
                "anEmptyHandOnTheBumperTakesTheHook",
                VehicleHookGameTests::anEmptyHandOnTheBumperTakesTheHook);
        test(
                "theSideOfTheNoseCountsWhenAWallIsAtTheBumper",
                VehicleHookGameTests::theSideOfTheNoseCountsWhenAWallIsAtTheBumper);
        test("aRollingJeepGivesNoHook", VehicleHookGameTests::aRollingJeepGivesNoHook);
        test("twoPlayersAndOneHook", VehicleHookGameTests::twoPlayersAndOneHook);
        test("aPlayerHoldsOneHookOnly", VehicleHookGameTests::aPlayerHoldsOneHookOnly);
        test("theHookGoesOnAnyBlock", VehicleHookGameTests::theHookGoesOnAnyBlock);
        test("airAndWaterTakeNoHook", VehicleHookGameTests::airAndWaterTakeNoHook);
        test("theHookSitsAtTheClickedPoint", VehicleHookGameTests::theHookSitsAtTheClickedPoint);
        test(
                "at24BlocksItHoldsAndAt25ItSaysTooFar",
                VehicleHookGameTests::at24BlocksItHoldsAndAt25ItSaysTooFar);
        test(
                "theHookStaysWhenTheDriverGetsOutAndAnotherGetsIn",
                VehicleHookGameTests::theHookStaysWhenTheDriverGetsOutAndAnotherGetsIn);
        test(
                "theHookStaysBehindTheCarAndTwoBlocksFromIt",
                VehicleHookGameTests::theHookStaysBehindTheCarAndTwoBlocksFromIt);
        test(
                "aBrokenBlockLetsTheHookComeLoose",
                VehicleHookGameTests::aBrokenBlockLetsTheHookComeLoose);
        test(
                "aJeepThatIsRemovedLetsItsHookComeLoose",
                VehicleHookGameTests::aJeepThatIsRemovedLetsItsHookComeLoose);
        test("theBlocksChunkUnloads", VehicleHookGameTests::theBlocksChunkUnloads);
        test("aPortalBringsTheHookBack", VehicleHookGameTests::aPortalBringsTheHookBack);
        test("theHolderDies", VehicleHookGameTests::theHolderDies);
        test("theHolderBecomesASpectator", VehicleHookGameTests::theHolderBecomesASpectator);
        test("theHolderLeavesTheGame", VehicleHookGameTests::theHolderLeavesTheGame);
        test("theHolderGetsIntoAVehicle", VehicleHookGameTests::theHolderGetsIntoAVehicle);
        test(
                "theHolderWalksPastTheEndOfTheCable",
                VehicleHookGameTests::theHolderWalksPastTheEndOfTheCable);
        test(
                "onASlopeTheDrawnBumperGivesTheHook",
                VehicleAimGameTests::onASlopeTheDrawnBumperGivesTheHook);

        // The hook on a vehicle, and how it comes off (F1.15 V5b).
        test(
                "theHookGoesBackOnAJeepWithAPartOffAndWithSneak",
                VehicleHookGameTests::theHookGoesBackOnAJeepWithAPartOffAndWithSneak);
        test(
                "aHookOnAVehicleTakesItsNearerEnd",
                VehicleHookGameTests::aHookOnAVehicleTakesItsNearerEnd);
        test("aJeepTakesNotItsOwnHook", VehicleHookGameTests::aJeepTakesNotItsOwnHook);
        test(
                "aJeepWhoseOwnHookIsOutTakesNoHook",
                VehicleHookGameTests::aJeepWhoseOwnHookIsOutTakesNoHook);
        test(
                "anEmptyHandOnTheHookedBlockTakesItOff",
                VehicleHookGameTests::anEmptyHandOnTheHookedBlockTakesItOff);
        test(
                "theWinchKeyInTheSeatTakesItOff",
                VehicleHookGameTests::theWinchKeyInTheSeatTakesItOff);
        test(
                "aPistonThatComesBackKeepsTheHook",
                VehicleHookGameTests::aPistonThatComesBackKeepsTheHook);
        test(
                "aHookedVehicleThatIsGoneLetsTheHookComeLoose",
                VehicleHookGameTests::aHookedVehicleThatIsGoneLetsTheHookComeLoose);

        // The winch reels: gas, motor and the end of the cable (F1.15 V7a).
        test(
                "aCarriedHookComesBeforeAWrenchAndAPart",
                VehicleHookGameTests::aCarriedHookComesBeforeAWrenchAndAPart);
        test(
                "gasInTheSeatPullsTheJeepToAHookOnAnyBlock",
                VehicleReelGameTests::gasInTheSeatPullsTheJeepToAHookOnAnyBlock);
        test(
                "aClickOnTheBumperPullsTheEmptyJeepAndASecondClickStopsIt",
                VehicleReelGameTests::aClickOnTheBumperPullsTheEmptyJeepAndASecondClickStopsIt);
        test(
                "theMotorStopsTwoBlocksFromTheHook",
                VehicleReelGameTests::theMotorStopsTwoBlocksFromTheHook);
        test("theMotorDoesNotReelAVehicleIn", VehicleReelGameTests::theMotorDoesNotReelAVehicleIn);
        test(
                "theJeepCannotDriveFartherThanItsCable",
                VehicleReelGameTests::theJeepCannotDriveFartherThanItsCable);
        test(
                "aHookOnAVehicleDoesNotHoldTheJeepAt24Blocks",
                VehicleReelGameTests::aHookOnAVehicleDoesNotHoldTheJeepAt24Blocks);
        test(
                "theWinchPullBitIsOnOnlyWhileTheCarReels",
                VehicleWinchGameTests::theWinchPullBitIsOnOnlyWhileTheCarReels);
        test(
                "theWinchBitIsOffAfterTheArrival",
                VehicleSoundGameTests::theWinchBitIsOffAfterTheArrival);

        // The winch lifts the Jeep as high as its hook (F1.15 V7b).
        test(
                "theWinchPullsAJeepOutOfAHoleFiveDeepToAHookAtTheEdge",
                VehicleWinchGameTests::theWinchPullsAJeepOutOfAHoleFiveDeepToAHookAtTheEdge);
        test(
                "aHookOnTheTopFaceOfTheBankBringsTheJeepOnToIt",
                VehicleWinchGameTests::aHookOnTheTopFaceOfTheBankBringsTheJeepOnToIt);
        test(
                "anHonestDriverInALiftOfFiveBlocksIsNeverSetBack",
                VehicleWinchGameTests::anHonestDriverInALiftOfFiveBlocksIsNeverSetBack);
        test(
                "aChangedClientThatRisesAboveItsHookIsSetBack",
                VehicleWinchGameTests::aChangedClientThatRisesAboveItsHookIsSetBack);

        // A hook on the ground of the bank (F1.15 V7b).
        test(
                "aHookOnTheGroundBringsAJeepOutOfAHoleFourDeep",
                VehicleWinchGameTests::aHookOnTheGroundBringsAJeepOutOfAHoleFourDeep);

        // What a click for a hook does, and the end of the cable (F1.15 V7, V15).
        test(
                "theLineUnderTheCrosshairSaysWhatTheClickDoes",
                VehicleHookGameTests::theLineUnderTheCrosshairSaysWhatTheClickDoes);
        test("aClickForAHookPutsNoPartOn", VehicleHookGameTests::aClickForAHookPutsNoPartOn);
        test(
                "aPushTakesNoJeepPastTheEndOfItsCable",
                VehicleReelGameTests::aPushTakesNoJeepPastTheEndOfItsCable);
        test(
                "theLiftGoesOnWhenADriverGetsInAndOut",
                VehicleReelGameTests::theLiftGoesOnWhenADriverGetsInAndOut);
        test(
                "theMotorStopsBeforeAHookOnABridge",
                VehicleReelGameTests::theMotorStopsBeforeAHookOnABridge);

        // A Jeep drags another vehicle (F1.15 V9).
        test(
                "aJeepDragsAnEmptyTruckTwentyBlocks",
                VehicleTowGameTests::aJeepDragsAnEmptyTruckTwentyBlocks);
        test(
                "aJeepDragsATruckWithItsDriverAndHeIsNeverSetBack",
                VehicleTowGameTests::aJeepDragsATruckWithItsDriverAndHeIsNeverSetBack);
        test("aDraggedJeepComesTailFirst", VehicleTowGameTests::aDraggedJeepComesTailFirst);
        test(
                "aTruckAgainstAWallHoldsTheJeepAtTheEndOfTheCable",
                VehicleTowGameTests::aTruckAgainstAWallHoldsTheJeepAtTheEndOfTheCable);
        test(
                "theJeepIsSlowWhileTheCableIsTight",
                VehicleTowGameTests::theJeepIsSlowWhileTheCableIsTight);
        test(
                "aSecondJeepCannotHookATowedTruck",
                VehicleTowGameTests::aSecondJeepCannotHookATowedTruck);
        test("twoJeepsCannotTowEachOther", VehicleTowGameTests::twoJeepsCannotTowEachOther);
        test("takingTheHookOffClearsBothEnds", VehicleTowGameTests::takingTheHookOffClearsBothEnds);
        test(
                "removingTheTruckBringsTheHookBack",
                VehicleTowGameTests::removingTheTruckBringsTheHookBack);
        test(
                "aChangedClientInADraggedTruckThatDrivesAwayIsSetBack",
                VehicleTowGameTests::aChangedClientInADraggedTruckThatDrivesAwayIsSetBack);
        test(
                "aDraggedTruckComesOutOfAHoleThreeDeep",
                VehicleTowGameTests::aDraggedTruckComesOutOfAHoleThreeDeep);
        test(
                "aTruckWithItsDriverIsDraggedOverADropOfThreeBlocksAndIsNeverSetBack",
                VehicleTowGameTests
                        ::aTruckWithItsDriverIsDraggedOverADropOfThreeBlocksAndIsNeverSetBack);
        test(
                "theSameDropAtTwiceTheTowSpeedIsSetBack",
                VehicleTowGameTests::theSameDropAtTwiceTheTowSpeedIsSetBack);

        // Water two deep slows a vehicle, and water three deep stalls it (F1.15 V11).
        test(
                "inWaterTwoDeepTheJeepCrawlsAndDrivesOut",
                VehicleWaterGameTests::inWaterTwoDeepTheJeepCrawlsAndDrivesOut);
        test(
                "inWaterTwoDeepOverMudTheEngineRuns",
                VehicleWaterGameTests::inWaterTwoDeepOverMudTheEngineRuns);
        test("inWaterThreeDeepTheJeepStalls", VehicleWaterGameTests::inWaterThreeDeepTheJeepStalls);
        test(
                "inWaterThreeDeepTheTruckStalls",
                VehicleWaterGameTests::inWaterThreeDeepTheTruckStalls);
        test("inWaterSixDeepTheJeepStalls", VehicleWaterGameTests::inWaterSixDeepTheJeepStalls);
        test(
                "inThreeBlocksOfWaterOverSlabsTheJeepStalls",
                VehicleWaterGameTests::inThreeBlocksOfWaterOverSlabsTheJeepStalls);
        test("aStalledJeepRollsOutAndStops", VehicleWaterGameTests::aStalledJeepRollsOutAndStops);
        test(
                "aFloodedParkedJeepStallsWhenItsDriverGivesGas",
                VehicleWaterGameTests::aFloodedParkedJeepStallsWhenItsDriverGivesGas);
        test(
                "whenTheWaterGoesTheEngineRunsAgain",
                VehicleWaterGameTests::whenTheWaterGoesTheEngineRunsAgain);
        test("theHornWorksInAStall", VehicleWaterGameTests::theHornWorksInAStall);
        test(
                "atAShoreAJeepWithItsBoxHalfOverTheBankWadesAsToday",
                VehicleWaterGameTests::atAShoreAJeepWithItsBoxHalfOverTheBankWadesAsToday);
        test(
                "aJeepWithItsPlaceOverTheBankAndItsSideOverWaterThreeDeepIsNotStalled",
                VehicleWaterGameTests
                        ::aJeepWithItsPlaceOverTheBankAndItsSideOverWaterThreeDeepIsNotStalled);
        test(
                "aJeepWithItsPlaceOverWaterThreeDeepAndItsNoseOnTheBankIsStalled",
                VehicleWaterGameTests
                        ::aJeepWithItsPlaceOverWaterThreeDeepAndItsNoseOnTheBankIsStalled);
        test(
                "theDepthIsReadOncePerTickHoweverOftenItIsAsked",
                VehicleWaterGameTests::theDepthIsReadOncePerTickHoweverOftenItIsAsked);
        test(
                "aJeepOnItsWinchComesOutOfWaterFourDeep",
                VehicleWaterGameTests::aJeepOnItsWinchComesOutOfWaterFourDeep);
        test("aFastJeepAndADeepRiver", VehicleWaterGameTests::aFastJeepAndADeepRiver);
        test(
                "aStalledEmptyJeepIsNotPushedByAJeepOrABrachiosaurus",
                VehicleContactGameTests::aStalledEmptyJeepIsNotPushedByAJeepOrABrachiosaurus);
        test(
                "anEmptyJeepInWaterTwoDeepIsPushedAsBefore",
                VehicleContactGameTests::anEmptyJeepInWaterTwoDeepIsPushedAsBefore);
        test(
                "aChangedClientThatDrivesInAStallIsSetBack",
                VehicleGuardGameTests::aChangedClientThatDrivesInAStallIsSetBack);
        test(
                "anHonestStalledCarOnACableIsNeverSetBack",
                VehicleGuardGameTests::anHonestStalledCarOnACableIsNeverSetBack);
        test(
                "aStalledJeepThatSlidesOffALedgeUnderWaterIsNeverSetBack",
                VehicleGuardGameTests::aStalledJeepThatSlidesOffALedgeUnderWaterIsNeverSetBack);
        test(
                "aDraggedTruckComesOutOfWaterThreeDeepWithAndWithoutItsDriver",
                VehicleTowGameTests::aDraggedTruckComesOutOfWaterThreeDeepWithAndWithoutItsDriver);

        // A Jeep that is fixed on the flatbed of the truck (F1.15 V21a).
        test(
                "aJeepDrivesOnToTheDeckFromADockOneBlockHigh",
                VehicleLashGameTests::aJeepDrivesOnToTheDeckFromADockOneBlockHigh);
        test(
                "aTruckThatIsSetTenBlocksOnAndTurnedHasItsJeepOnItsDeckInTheNextTick",
                VehicleLashGameTests
                        ::aTruckThatIsSetTenBlocksOnAndTurnedHasItsJeepOnItsDeckInTheNextTick);
        test(
                "aJeepWithItsHookOutIsNotLashedUntilTheHookIsBack",
                VehicleLashGameTests::aJeepWithItsHookOutIsNotLashedUntilTheHookIsBack);
        test("aTowedJeepIsNotLashed", VehicleLashGameTests::aTowedJeepIsNotLashed);
        test("aLashedJeepTakesNoHook", VehicleLashGameTests::aLashedJeepTakesNoHook);
        test(
                "aLashedJeepsDriverIsNeverSetBack",
                VehicleLashGameTests::aLashedJeepsDriverIsNeverSetBack);
        test("gasInTheJeepFreesIt", VehicleLashGameTests::gasInTheJeepFreesIt);
        test(
                "aTruckThatIsBrokenSetsTheJeepDown",
                VehicleLashGameTests::aTruckThatIsBrokenSetsTheJeepDown);
        test(
                "theDeckDoesNotComeOffUnderAJeep",
                VehicleLashGameTests::theDeckDoesNotComeOffUnderAJeep);
        test(
                "aSaveAndALoadKeepTheLoadWhicheverOfTheTwoLoadsFirst",
                VehicleLashGameTests::aSaveAndALoadKeepTheLoadWhicheverOfTheTwoLoadsFirst);

        // The truck drives with it (F1.15 V21b).
        test(
                "aParkedJeepRidesAlongThroughATurnAndABrake",
                VehicleLashGameTests::aParkedJeepRidesAlongThroughATurnAndABrake);
        test(
                "itsDriverRidesAlongAndIsNeverSetBack",
                VehicleLashGameTests::itsDriverRidesAlongAndIsNeverSetBack);
        test(
                "animalsOnTheDeckAndOnTheLashedJeepRideAlong",
                VehicleLashGameTests::animalsOnTheDeckAndOnTheLashedJeepRideAlong);
        test(
                "aLoadedTruckStopsAtAGateFourBlocksHighAndPassesOneOfFive",
                VehicleLashGameTests::aLoadedTruckStopsAtAGateFourBlocksHighAndPassesOneOfFive);
        test(
                "aLoadedTruckClimbsALedgeOfOneBlock",
                VehicleLashGameTests::aLoadedTruckClimbsALedgeOfOneBlock);
        test(
                "anHonestTruckDriverWithALoadIsNeverSetBack",
                VehicleLashGameTests::anHonestTruckDriverWithALoadIsNeverSetBack);
        test(
                "aLoadedTruckThatIsSentThroughALowGateIsSetBack",
                VehicleLashGameTests::aLoadedTruckThatIsSentThroughALowGateIsSetBack);
    }

    private VehicleTestInit() {
        throw new AssertionError("No instances");
    }

    /**
     * Hands the test functions and the environment type to the loader's registries; the NeoForge
     * and Fabric entry points call it once, after {@code VehicleInit.loadClass()}.
     */
    public static void loadClass() {
        ENVIRONMENT_TYPES.register();
        TEST_FUNCTIONS.register();
    }

    /**
     * Returns the test id of a GameTest method: the prefix, then the name in lower case.
     *
     * @param methodName the name of the method, as it stands in the code
     */
    public static String id(String methodName) {
        return ID_PREFIX + methodName.toLowerCase(Locale.ROOT);
    }

    /**
     * Registers the test of a cancelled block break. Each loader's entry point calls it once with
     * its own event, before {@link #loadClass}.
     *
     * @param event the event of the loader that asks before a player breaks a block
     */
    public static void testBreakEvent(VehicleTerrainGameTests.BreakEvent event) {
        test(
                "aBreakThatAnotherModCancelsKeepsTheLeaf",
                helper ->
                        VehicleTerrainGameTests.aBreakThatAnotherModCancelsKeepsTheLeaf(
                                helper, event));
    }

    private static void test(String methodName, Consumer<GameTestHelper> body) {
        TEST_FUNCTIONS.register(id(methodName), () -> body);
    }
}
