package net.dumbcode.projectnublar.gametest.vehicle;

import com.mojang.serialization.MapCodec;

import dev.architectury.registry.registries.DeferredRegister;

import net.dumbcode.projectnublar.Constants;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;

import java.util.Locale;
import java.util.function.Consumer;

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
                "aHalfBuiltJeepTakesNoDyeAndNoRider",
                VehicleBuildGameTests::aHalfBuiltJeepTakesNoDyeAndNoRider);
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
        test("hitsOfTwoPlayersCountTogether", VehicleHitGameTests::hitsOfTwoPlayersCountTogether);
        test(
                "aCreativeHitRemovesALoadedTruckWithNoItemAtAll",
                VehicleHitGameTests::aCreativeHitRemovesALoadedTruckWithNoItemAtAll);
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
                "aMoveOfTwelveBlocksAfterStandingStillIsSetBack",
                VehicleGuardGameTests::aMoveOfTwelveBlocksAfterStandingStillIsSetBack);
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
                "aDriftOfFortyTicksAndAReleaseGiveMoreThanTopSpeedForFortyTicks",
                VehicleDriveGameTests
                        ::aDriftOfFortyTicksAndAReleaseGiveMoreThanTopSpeedForFortyTicks);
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
                "aJeepStopsAtALiveFenceIsNotThrownBackAndStaysWhole",
                VehicleDriveGameTests::aJeepStopsAtALiveFenceIsNotThrownBackAndStaysWhole);
        test(
                "aJeepDoesNotClimbTheWiresOfASixWireFence",
                VehicleDriveGameTests::aJeepDoesNotClimbTheWiresOfASixWireFence);
        test(
                "threePlayersSitOnThreeSeatsAndTheFourthStaysOutside",
                VehicleDriveGameTests::threePlayersSitOnThreeSeatsAndTheFourthStaysOutside);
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
                "gettingInAndOutMovesTheDoorOfTheSeatsSide",
                VehicleStateGameTests::gettingInAndOutMovesTheDoorOfTheSeatsSide);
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

    private static void test(String methodName, Consumer<GameTestHelper> body) {
        TEST_FUNCTIONS.register(id(methodName), () -> body);
    }
}
