package net.dumbcode.projectnublar.gametest;

import dev.architectury.registry.registries.DeferredRegister;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.gametest.machine.EggPrinterGameTests;
import net.dumbcode.projectnublar.gametest.machine.GeneratorGameTests;
import net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests;
import net.dumbcode.projectnublar.gametest.machine.IncubatorGameTests;
import net.dumbcode.projectnublar.gametest.machine.IncubatorLidAndSaveGameTests;
import net.dumbcode.projectnublar.gametest.machine.IncubatorRunGameTests;
import net.dumbcode.projectnublar.gametest.machine.IncubatorScreenGameTests;
import net.dumbcode.projectnublar.gametest.machine.IncubatorSupplyGameTests;
import net.dumbcode.projectnublar.gametest.machine.LevelingSensorGameTests;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.gametest.machine.MachinePickBlockGameTests;
import net.dumbcode.projectnublar.gametest.machine.MachineScreenFlagGameTests;
import net.dumbcode.projectnublar.gametest.machine.MachineStateGameTests;
import net.dumbcode.projectnublar.gametest.machine.MachineUpgradeTabsAndToolsGameTests;
import net.dumbcode.projectnublar.gametest.machine.ProcessorLookGameTests;
import net.dumbcode.projectnublar.gametest.machine.SequencerDoorGameTests;
import net.dumbcode.projectnublar.gametest.machine.SequencerDyeGameTests;
import net.dumbcode.projectnublar.gametest.machine.SequencerGameTests;
import net.dumbcode.projectnublar.gametest.machine.SequencerLookGameTests;
import net.dumbcode.projectnublar.gametest.machine.SynthesisRunGameTests;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;

import java.util.function.Consumer;

/**
 * Registers every GameTest body as a vanilla test function ({@code projectnublar:<id>}). A test
 * instance file ({@code data/projectnublar/test_instance/<id>.json}, written by the NeoForge
 * {@code ModGameTestProvider}) names the function, its template, its environment and its time
 * limit. The id is the method name in lower case, as on 1.20.1, so
 * {@code /test run projectnublar:<id>} runs one test on both loaders.
 *
 * <p>The functions are registered on every server, not only in a development run: the test instance
 * files ship in the mod's data, and every function they name must exist wherever they load.
 */
public final class GameTestInit {

    /** The mod's test functions, one per GameTest body. */
    public static final DeferredRegister<Consumer<GameTestHelper>> TEST_FUNCTIONS =
            DeferredRegister.create(Constants.MODID, Registries.TEST_FUNCTION);

    static {
        TEST_FUNCTIONS.register("fivegallimimusformoneherdledbythestrongest",
                () -> HerdGameTests::fiveGallimimusFormOneHerdLedByTheStrongest);
        TEST_FUNCTIONS.register("twentygallimimusformoneherdoftwenty",
                () -> HerdGameTests::twentyGallimimusFormOneHerdOfTwenty);
        TEST_FUNCTIONS.register("strongernewcomerleadsatonce",
                () -> HerdGameTests::strongerNewcomerLeadsAtOnce);
        TEST_FUNCTIONS.register("deadmemberleavesitsherd",
                () -> HerdGameTests::deadMemberLeavesItsHerd);
        TEST_FUNCTIONS.register("deadmemberleavesitsherdbesidealeftoverherd",
                () -> HerdGameTests::deadMemberLeavesItsHerdBesideALeftoverHerd);
        TEST_FUNCTIONS.register("twentyformoneherdbesidealeftoverherd",
                () -> HerdGameTests::twentyFormOneHerdBesideALeftoverHerd);
        TEST_FUNCTIONS.register("grazingherdholdshardminimum",
                () -> HerdGameTests::grazingHerdHoldsHardMinimum);
        TEST_FUNCTIONS.register("grazingmembersstayput",
                () -> HerdGameTests::grazingMembersStayPut);
        TEST_FUNCTIONS.register("smallleadermoveskeepgraze",
                () -> HerdGameTests::smallLeaderMovesKeepGraze);
        TEST_FUNCTIONS.register("stackedmembersseparate",
                () -> HerdGameTests::stackedMembersSeparate);
        TEST_FUNCTIONS.register("herdtravelsalongtrail",
                () -> HerdGameTests::herdTravelsAlongTrail);
        TEST_FUNCTIONS.register("herdcrossesforest",
                () -> HerdGameTests::herdCrossesForest);
        TEST_FUNCTIONS.register("herdpassescorridor",
                () -> HerdGameTests::herdPassesCorridor);
        TEST_FUNCTIONS.register("memberneverenterslowgap",
                () -> HerdGameTests::memberNeverEntersLowGap);
        TEST_FUNCTIONS.register("herdskirtswater",
                () -> HerdGameTests::herdSkirtsWater);
        TEST_FUNCTIONS.register("scalefollowsgrowthstage",
                () -> HerdGameTests::scaleFollowsGrowthStage);
        TEST_FUNCTIONS.register("summoneddinosaurtakesspeciesstats",
                () -> HerdGameTests::summonedDinosaurTakesSpeciesStats);
        TEST_FUNCTIONS.register("specieschangereachesalivinganimal",
                () -> HerdGameTests::speciesChangeReachesALivingAnimal);
        TEST_FUNCTIONS.register("aspecieswithnorecordusesthefallback",
                () -> HerdGameTests::aSpeciesWithNoRecordUsesTheFallback);
        TEST_FUNCTIONS.register("spawneggdinosaurstartsatfullhealth",
                () -> HerdGameTests::spawnEggDinosaurStartsAtFullHealth);
        TEST_FUNCTIONS.register("loadeddinosaurkeepsitssavedhealth",
                () -> HerdGameTests::loadedDinosaurKeepsItsSavedHealth);
        TEST_FUNCTIONS.register("summoneddinosaurlivespastdawn",
                () -> HerdGameTests::summonedDinosaurLivesPastDawn);
        TEST_FUNCTIONS.register("summoneddinosaurlivespastdawnafteralateclock",
                () -> HerdGameTests::summonedDinosaurLivesPastDawnAfterALateClock);
        TEST_FUNCTIONS.register("killedbeforeitsfirsttickstaysdead",
                () -> HerdGameTests::killedBeforeItsFirstTickStaysDead);
        TEST_FUNCTIONS.register("eatstopswithoutadiet",
                () -> HerdGameTests::eatStopsWithoutADiet);
        TEST_FUNCTIONS.register("eatleavesfoodoutsideitsdiet",
                () -> HerdGameTests::eatLeavesFoodOutsideItsDiet);
        TEST_FUNCTIONS.register("daycountsurvivessaveandload",
                () -> DinosaurSaveGameTests::dayCountSurvivesSaveAndLoad);
        TEST_FUNCTIONS.register("starveddinosaurstaysdeadaftersaveandload",
                () -> DinosaurSaveGameTests::starvedDinosaurStaysDeadAfterSaveAndLoad);
        TEST_FUNCTIONS.register("needtimesandcountssurvivesaveandload",
                () -> DinosaurSaveGameTests::needTimesAndCountsSurviveSaveAndLoad);
        // The Sequencer on the machine framework (F1.4); the first two moved from MachineGameTests.
        TEST_FUNCTIONS.register("sequencersynthstartswithgeneratoroncore",
                () -> SequencerGameTests::sequencerSynthStartsWithGeneratorOnCore);
        TEST_FUNCTIONS.register("sequencercorereceivesenergy",
                () -> SequencerGameTests::sequencerCoreReceivesEnergy);
        TEST_FUNCTIONS.register("asurvivalplayerbuildsitinthevideoorder",
                () -> SequencerGameTests::aSurvivalPlayerBuildsItInTheVideoOrder);
        TEST_FUNCTIONS.register("themonitorisrefusedbeforethecomputer",
                () -> SequencerGameTests::theMonitorIsRefusedBeforeTheComputer);
        TEST_FUNCTIONS.register("ahalfbuiltsequencerrefusesitemsandenergy",
                () -> SequencerGameTests::aHalfBuiltSequencerRefusesItemsAndEnergy);
        TEST_FUNCTIONS.register("theupdatetagroundtrips",
                () -> SequencerGameTests::theUpdateTagRoundTrips);
        TEST_FUNCTIONS.register("thecreativeitemplacesafullsequencer",
                () -> SequencerGameTests::theCreativeItemPlacesAFullSequencer);
        TEST_FUNCTIONS.register("ageneratoronanycellfillsthesequencer",
                () -> SequencerGameTests::aGeneratorOnAnyCellFillsTheSequencer);
        TEST_FUNCTIONS.register("synthesisdrawsitsenergyforreal",
                () -> SequencerGameTests::synthesisDrawsItsEnergyForReal);
        TEST_FUNCTIONS.register("sequencingandsynthesistogetherdrawthesum",
                () -> SequencerGameTests::sequencingAndSynthesisTogetherDrawTheSum);
        TEST_FUNCTIONS.register("amenuslotaftertheinventorytakesnoshiftclick",
                () -> SequencerGameTests::aMenuSlotAfterTheInventoryTakesNoShiftClick);
        TEST_FUNCTIONS.register("adnatubeneverreachestheemptytubeslot",
                () -> SequencerGameTests::aDnaTubeNeverReachesTheEmptyTubeSlot);
        TEST_FUNCTIONS.register("synthesisneverusesadnatube",
                () -> SequencerGameTests::synthesisNeverUsesADnaTube);
        TEST_FUNCTIONS.register("thechipsetsthesynthesistime",
                () -> SequencerGameTests::theChipSetsTheSynthesisTime);
        TEST_FUNCTIONS.register("anoldsequencerremovesitselfwithnodrop",
                () -> SequencerGameTests::anOldSequencerRemovesItselfWithNoDrop);
        TEST_FUNCTIONS.register("thebasehookbeforethecellcheckchangesnothing",
                () -> SequencerGameTests::theBaseHookBeforeTheCellCheckChangesNothing);
        // The synthesis run: inputs, tanks, Begin, Cancel, faults and old worlds (F1.6 Task 5).
        TEST_FUNCTIONS.register("arunturnsabirdembryointoadinoembryosyringeandtakesoneuse",
                () -> SynthesisRunGameTests
                        ::aRunTurnsABirdEmbryoIntoADinoEmbryoSyringeAndTakesOneUse);
        TEST_FUNCTIONS.register("nothingleavesatankbeforethelasttick",
                () -> SynthesisRunGameTests::nothingLeavesATankBeforeTheLastTick);
        TEST_FUNCTIONS.register("theshownlevelsfallwhiletherungoeson",
                () -> SynthesisRunGameTests::theShownLevelsFallWhileTheRunGoesOn);
        TEST_FUNCTIONS.register("adevchiprunendsaftertenpaidticks",
                () -> SynthesisRunGameTests::aDevChipRunEndsAfterTenPaidTicks);
        TEST_FUNCTIONS.register("eachchiptiersetsitsruntime",
                () -> SynthesisRunGameTests::eachChipTierSetsItsRunTime);
        TEST_FUNCTIONS.register("arunplaysthesynthesisfinishedsoundonce",
                () -> SynthesisRunGameTests::aRunPlaysTheSynthesisFinishedSoundOnce);
        TEST_FUNCTIONS.register("thedonecountrisesonceforeachfinishedrun",
                () -> SynthesisRunGameTests::theDoneCountRisesOnceForEachFinishedRun);
        TEST_FUNCTIONS.register("alatebeginnevercancelsarun",
                () -> SynthesisRunGameTests::aLateBeginNeverCancelsARun);
        TEST_FUNCTIONS.register("beginneedsthedrawofthenexttick",
                () -> SynthesisRunGameTests::beginNeedsTheDrawOfTheNextTick);
        TEST_FUNCTIONS.register("adrawabovethebufferneedsafullbuffer",
                () -> SynthesisRunGameTests::aDrawAboveTheBufferNeedsAFullBuffer);
        TEST_FUNCTIONS.register("anidlemachinelosesitsnopowerreasonwhenthebufferfills",
                () -> SynthesisRunGameTests::anIdleMachineLosesItsNoPowerReasonWhenTheBufferFills);
        TEST_FUNCTIONS.register("cancelatfiftysevenpercenttakes285millibucketsandfourofeach",
                () -> SynthesisRunGameTests
                        ::cancelAtFiftySevenPercentTakes285MilliBucketsAndFourOfEach);
        TEST_FUNCTIONS.register("achipswapbeforecancelchangestheusedshare",
                () -> SynthesisRunGameTests::aChipSwapBeforeCancelChangesTheUsedShare);
        TEST_FUNCTIONS.register("afulloutputslotholdstherunandkeepstheoldresult",
                () -> SynthesisRunGameTests::aFullOutputSlotHoldsTheRunAndKeepsTheOldResult);
        TEST_FUNCTIONS.register("arunwithnopowerkeepsitsticksanditslevels",
                () -> SynthesisRunGameTests::aRunWithNoPowerKeepsItsTicksAndItsLevels);
        TEST_FUNCTIONS.register("aremovedsyringeholdstherunwithnoinput",
                () -> SynthesisRunGameTests::aRemovedSyringeHoldsTheRunWithNoInput);
        TEST_FUNCTIONS.register("aswappedchipkeepstheticksandtherunstilltakesoneuse",
                () -> SynthesisRunGameTests::aSwappedChipKeepsTheTicksAndTheRunStillTakesOneUse);
        TEST_FUNCTIONS.register("aremovedtankkeepsthelevelsandthepriceoftherun",
                () -> SynthesisRunGameTests::aRemovedTankKeepsTheLevelsAndThePriceOfTheRun);
        TEST_FUNCTIONS.register("arunsavedandloadedendsoncewithoneuse",
                () -> SynthesisGameTests::aRunSavedAndLoadedEndsOnceWithOneUse);
        TEST_FUNCTIONS.register("abucketemptieswhenhalfabucketfitsandwaitswhenlessfits",
                () -> SynthesisRunGameTests::aBucketEmptiesWhenHalfABucketFitsAndWaitsWhenLessFits);
        TEST_FUNCTIONS.register("abucketthatwaitedgoesinwhenabiggertankcomes",
                () -> SynthesisRunGameTests::aBucketThatWaitedGoesInWhenABiggerTankComes);
        TEST_FUNCTIONS.register("atakenouttankstopstheintakeatonce",
                () -> SynthesisRunGameTests::aTakenOutTankStopsTheIntakeAtOnce);
        TEST_FUNCTIONS.register("ahoppertakestheemptybucketandneverawaterbucket",
                () -> SynthesisRunGameTests::aHopperTakesTheEmptyBucketAndNeverAWaterBucket);
        TEST_FUNCTIONS.register("astackofwaterbucketslosesnobucket",
                () -> SynthesisRunGameTests::aStackOfWaterBucketsLosesNoBucket);
        TEST_FUNCTIONS.register("aboneblockcountsnineandwaitsuntilninefit",
                () -> SynthesisRunGameTests::aBoneBlockCountsNineAndWaitsUntilNineFit);
        TEST_FUNCTIONS.register("wheatasaplingandleavescountasplantmatter",
                () -> SynthesisRunGameTests::wheatASaplingAndLeavesCountAsPlantMatter);
        TEST_FUNCTIONS.register("eachtanktierholdsitsbucketsanditsmatter",
                () -> SynthesisRunGameTests::eachTankTierHoldsItsBucketsAndItsMatter);
        TEST_FUNCTIONS.register("eachchiptierdrawsitsfeandonlywhiletherungoeson",
                () -> SynthesisRunGameTests::eachChipTierDrawsItsFeAndOnlyWhileTheRunGoesOn);
        TEST_FUNCTIONS.register("bothjobsdrawthesum",
                () -> SynthesisRunGameTests::bothJobsDrawTheSum);
        TEST_FUNCTIONS.register("abrokensequencerdropseverystackwithitscomponents",
                () -> SynthesisRunGameTests::aBrokenSequencerDropsEveryStackWithItsComponents);
        TEST_FUNCTIONS.register("anoldrunwithatesttubewaitsandlosesnothing",
                () -> SynthesisRunGameTests::anOldRunWithATestTubeWaitsAndLosesNothing);
        TEST_FUNCTIONS.register("awaterlevelabovethenewlimitloadsandstays",
                () -> SynthesisRunGameTests::aWaterLevelAboveTheNewLimitLoadsAndStays);
        TEST_FUNCTIONS.register("themenusendstheusesthereasonandthedonecount",
                () -> SynthesisRunGameTests::theMenuSendsTheUsesTheReasonAndTheDoneCount);
        TEST_FUNCTIONS.register("cancelsynthisitsownbutton",
                () -> SynthesisRunGameTests::cancelSynthIsItsOwnButton);
        TEST_FUNCTIONS.register("thesyringecarriesthegenomeofbegin",
                () -> SynthesisGameTests::theSyringeCarriesTheGenomeOfBegin);
        TEST_FUNCTIONS.register("adrivetakenoutorswappedduringarunchangesnothing",
                () -> SynthesisGameTests::aDriveTakenOutOrSwappedDuringARunChangesNothing);
        TEST_FUNCTIONS.register("anoldrunwithnogenometakestheeditdataatitsend",
                () -> SynthesisGameTests::anOldRunWithNoGenomeTakesTheEditDataAtItsEnd);
        TEST_FUNCTIONS.register("arunwithabrokengenometakesandmakesnothing",
                () -> SynthesisGameTests::aRunWithABrokenGenomeTakesAndMakesNothing);
        TEST_FUNCTIONS.register("beginnameseachreasoninitsorder",
                () -> SynthesisGameTests::beginNamesEachReasonInItsOrder);
        TEST_FUNCTIONS.register("beginwithareasonchangesnothing",
                () -> SynthesisGameTests::beginWithAReasonChangesNothing);
        TEST_FUNCTIONS.register("agenomebelowtheclonethresholdcannotstart",
                () -> SynthesisGameTests::aGenomeBelowTheCloneThresholdCannotStart);
        TEST_FUNCTIONS.register("aspeciesthatisnotonthedrivecannotstartatathresholdofzero",
                () -> SynthesisGameTests::aSpeciesThatIsNotOnTheDriveCannotStartAtAThresholdOfZero);
        TEST_FUNCTIONS.register("slotseventakesonlyabirdembryosyringe",
                () -> SynthesisGameTests::slotSevenTakesOnlyABirdEmbryoSyringe);
        TEST_FUNCTIONS.register("anoldtubeintheoutputslotblocksbeginuntilitistaken",
                () -> SynthesisGameTests::anOldTubeInTheOutputSlotBlocksBeginUntilItIsTaken);
        TEST_FUNCTIONS.register("synthesisaloneplaysitsstartitspowerdownanditsfinishedsound",
                () -> SequencerSoundGameTests
                        ::synthesisAlonePlaysItsStartItsPowerDownAndItsFinishedSound);
        // The Sequencer's looks (F1.4 Task 7).
        TEST_FUNCTIONS.register("apoweredsequencerisnotdarkandanunpoweredoneis",
                () -> SequencerLookGameTests::aPoweredSequencerIsNotDarkAndAnUnpoweredOneIs);
        TEST_FUNCTIONS.register("thepartsgooninorder",
                () -> ProcessorGameTests::thePartsGoOnInOrder);
        TEST_FUNCTIONS.register("apartoutoforderisrefused",
                () -> ProcessorGameTests::aPartOutOfOrderIsRefused);
        TEST_FUNCTIONS.register("arunmakesonetube",
                () -> ProcessorGameTests::aRunMakesOneTube);
        TEST_FUNCTIONS.register("eachprocessorstateplaysitsownsoundevent",
                () -> ProcessorGameTests::eachProcessorStatePlaysItsOwnSoundEvent);
        TEST_FUNCTIONS.register("theprocessorprocessesamber",
                () -> ProcessorGameTests::theProcessorProcessesAmber);
        TEST_FUNCTIONS.register("processorambertubehidesitsspecies",
                () -> ProcessorGameTests::anAmberTubeHidesItsSpecies);
        TEST_FUNCTIONS.register("amberwithnooriginstillgivesatube",
                () -> ProcessorGameTests::amberWithNoOriginStillGivesATube);
        TEST_FUNCTIONS.register("originlessamberrollsbothspeciesandyield",
                () -> ProcessorGameTests::originlessAmberRollsBothSpeciesAndYield);
        TEST_FUNCTIONS.register("theinputslottakesamber",
                () -> ProcessorGameTests::theInputSlotTakesAmber);
        TEST_FUNCTIONS.register("thetubekeepsthefossilsbiomegroupandsource",
                () -> ProcessorGameTests::theTubeKeepsTheFossilsBiomeGroupAndSource);
        TEST_FUNCTIONS.register("thetubeslottakesonlyaplaintesttube",
                () -> ProcessorGameTests::theTubeSlotTakesOnlyAPlainTestTube);
        TEST_FUNCTIONS.register("apristineboneonanewironfiltergives35percent",
                () -> ProcessorGameTests::aPristineBoneOnANewIronFilterGives35Percent);
        TEST_FUNCTIONS.register("apristineskullgives52percent",
                () -> ProcessorGameTests::aPristineSkullGives52Percent);
        TEST_FUNCTIONS.register("tworunsofonefossilkindgivewholepercentsthatstack",
                () -> ProcessorGameTests::twoRunsOfOneFossilKindGiveWholePercentsThatStack);
        TEST_FUNCTIONS.register("twopristineneckbonesonanewironfilterstack",
                () -> ProcessorGameTests::twoPristineNeckBonesOnANewIronFilterStack);
        TEST_FUNCTIONS.register("thefiltertakesitsdurabilityfromtheconfig",
                () -> ProcessorGameTests::theFilterTakesItsDurabilityFromTheConfig);
        TEST_FUNCTIONS.register("afilteroveritsconfigdurabilitybreaksafteronerun",
                () -> ProcessorGameTests::aFilterOverItsConfigDurabilityBreaksAfterOneRun);
        TEST_FUNCTIONS.register("thelastrunofafilterbreaksit",
                () -> ProcessorGameTests::theLastRunOfAFilterBreaksIt);
        TEST_FUNCTIONS.register("thedevfilterneverwears",
                () -> ProcessorGameTests::theDevFilterNeverWears);
        TEST_FUNCTIONS.register("eachchiptiersetstheruntime",
                () -> ProcessorGameTests::eachChipTierSetsTheRunTime);
        TEST_FUNCTIONS.register("eachtanktiersetsthecapacity",
                () -> ProcessorGameTests::eachTankTierSetsTheCapacity);
        TEST_FUNCTIONS.register("thetankslottakesanetheritetank",
                () -> ProcessorGameTests::theTankSlotTakesANetheriteTank);
        TEST_FUNCTIONS.register("anupgradeinitsslotequalsarightclick",
                () -> ProcessorGameTests::anUpgradeInItsSlotEqualsARightClick);
        TEST_FUNCTIONS.register("waternevergoesbelowzero",
                () -> ProcessorGameTests::waterNeverGoesBelowZero);
        TEST_FUNCTIONS.register("apoweredprocessorisnotdarkandanunpoweredoneis",
                () -> ProcessorGameTests::aPoweredProcessorIsNotDarkAndAnUnpoweredOneIs);
        TEST_FUNCTIONS.register("theprocessordrawspoweronlywhileitruns",
                () -> ProcessorGameTests::theProcessorDrawsPowerOnlyWhileItRuns);
        TEST_FUNCTIONS.register("nopowerpausestherunandkeepsitsprogress",
                () -> ProcessorGameTests::noPowerPausesTheRunAndKeepsItsProgress);
        TEST_FUNCTIONS.register("nofilterraiseswrongfilter",
                () -> ProcessorGameTests::noFilterRaisesWrongFilter);
        TEST_FUNCTIONS.register("amissingwaterortuberaisesnoinput",
                () -> ProcessorGameTests::aMissingWaterOrTubeRaisesNoInput);
        TEST_FUNCTIONS.register("awaterbucketfillsthetankandcomesbackempty",
                () -> ProcessorGameTests::aWaterBucketFillsTheTankAndComesBackEmpty);
        TEST_FUNCTIONS.register("abucketthatdoesnotfitwaits",
                () -> ProcessorGameTests::aBucketThatDoesNotFitWaits);
        TEST_FUNCTIONS.register("themenusyncswaterandtime",
                () -> ProcessorGameTests::theMenuSyncsWaterAndTime);
        TEST_FUNCTIONS.register("thetankandtheprogresssurvivesaveandload",
                () -> ProcessorGameTests::theTankAndTheProgressSurviveSaveAndLoad);
        TEST_FUNCTIONS.register("theprocessorupdatetagroundtrips",
                () -> ProcessorGameTests::theProcessorUpdateTagRoundTrips);
        TEST_FUNCTIONS.register("adyecoloursaprocessorandopensnoscreen",
                () -> ProcessorGameTests::aDyeColoursAProcessorAndOpensNoScreen);
        TEST_FUNCTIONS.register("theprocessorkeepsitscolouranditswateracrossareload",
                () -> ProcessorGameTests::theProcessorKeepsItsColourAndItsWaterAcrossAReload);
        TEST_FUNCTIONS.register("aprocessorsavedbeforethedyeloadswithitswaterandnocolour",
                () -> ProcessorGameTests::aProcessorSavedBeforeTheDyeLoadsWithItsWaterAndNoColour);
        TEST_FUNCTIONS.register("awetspongeclearstheprocessor",
                () -> ProcessorGameTests::aWetSpongeClearsTheProcessor);
        TEST_FUNCTIONS.register("anunfinishedprocessortakesnodye",
                () -> ProcessorGameTests::anUnfinishedProcessorTakesNoDye);
        TEST_FUNCTIONS.register("anidleprocessorstaysonitsrendererandsendsnothing",
                () -> ProcessorGameTests::anIdleProcessorStaysOnItsRendererAndSendsNothing);
        TEST_FUNCTIONS.register("ageneratoronanycellfillstheprocessor",
                () -> ProcessorGameTests::aGeneratorOnAnyCellFillsTheProcessor);
        TEST_FUNCTIONS.register("ahopperchainrunstenrunswithnoplayer",
                () -> ProcessorAutomationGameTests::aHopperChainRunsTenRunsWithNoPlayer);
        TEST_FUNCTIONS.register("ahopperfeedsafilterandawaterbucket",
                () -> ProcessorAutomationGameTests::aHopperFeedsAFilterAndAWaterBucket);
        TEST_FUNCTIONS.register("bucketwatertransfersonlyonthenexttick",
                () -> ProcessorAutomationGameTests::bucketWaterTransfersOnlyOnTheNextTick);
        TEST_FUNCTIONS.register("awaitingwaterbucketdoesnotleave",
                () -> ProcessorAutomationGameTests::aWaitingWaterBucketDoesNotLeave);
        TEST_FUNCTIONS.register("ahoppercannottakethefossilortheemptytube",
                () -> ProcessorAutomationGameTests::aHopperCannotTakeTheFossilOrTheEmptyTube);
        TEST_FUNCTIONS.register("ahoppercannotfeedanupgradeslot",
                () -> ProcessorAutomationGameTests::aHopperCannotFeedAnUpgradeSlot);
        TEST_FUNCTIONS.register("waterentersthroughanycell",
                () -> ProcessorAutomationGameTests::waterEntersThroughAnyCell);
        TEST_FUNCTIONS.register("onlywaterenters",
                () -> ProcessorAutomationGameTests::onlyWaterEnters);
        TEST_FUNCTIONS.register("anunfinishedprocessortakesnothing",
                () -> ProcessorAutomationGameTests::anUnfinishedProcessorTakesNothing);
        TEST_FUNCTIONS.register("thecreativeitemplacesafullprocessor",
                () -> ProcessorAutomationGameTests::theCreativeItemPlacesAFullProcessor);
        TEST_FUNCTIONS.register("themaxupgradeditemhasadiamondtankachipandfullwater",
                () -> ProcessorAutomationGameTests::theMaxUpgradedItemHasADiamondTankAChipAndFullWater);
        TEST_FUNCTIONS.register("rigfillstheprocessor",
                () -> ProcessorAutomationGameTests::rigFillsTheProcessor);
        TEST_FUNCTIONS.register("arunaddsonebyproduct",
                () -> ProcessorOutputGameTests::aRunAddsOneByproduct);
        TEST_FUNCTIONS.register("byproductsstackinthegrid",
                () -> ProcessorOutputGameTests::byproductsStackInTheGrid);
        TEST_FUNCTIONS.register("afullgridstopstherun",
                () -> ProcessorOutputGameTests::aFullGridStopsTheRun);
        TEST_FUNCTIONS.register("noroomforabyproductstopstherun",
                () -> ProcessorOutputGameTests::noRoomForAByproductStopsTheRun);
        TEST_FUNCTIONS.register("astackabletubestillneedsroomforeverybyproduct",
                () -> ProcessorOutputGameTests::aStackableTubeStillNeedsRoomForEveryByproduct);
        TEST_FUNCTIONS.register("azeroweightbyproductneedsnoroom",
                () -> ProcessorOutputGameTests::aZeroWeightByproductNeedsNoRoom);
        TEST_FUNCTIONS.register("eachbyproductindexproducesitsitem",
                () -> ProcessorOutputGameTests::eachByproductIndexProducesItsItem);
        TEST_FUNCTIONS.register("takinganitemoutstartstherunagain",
                () -> ProcessorOutputGameTests::takingAnItemOutStartsTheRunAgain);
        TEST_FUNCTIONS.register("breakinganypartdropseveryslotonceandtheparts",
                () -> ProcessorOutputGameTests::breakingAnyPartDropsEverySlotOnceAndTheParts);
        // The Sequencer's sequencing run (F1.4 Task 4).
        TEST_FUNCTIONS.register("atubeaddsitspercentandtheemptytubecomesback",
                () -> SequencingGameTests::aTubeAddsItsPercentAndTheEmptyTubeComesBack);
        TEST_FUNCTIONS.register("asyringeaddsitspercentandtheemptysyringecomesback",
                () -> SequencingGameTests::aSyringeAddsItsPercentAndTheEmptySyringeComesBack);
        TEST_FUNCTIONS.register("asecondtubeaddsandneverresets",
                () -> SequencingGameTests::aSecondTubeAddsAndNeverResets);
        TEST_FUNCTIONS.register("twoparrotcoloursgivetwoentries",
                () -> SequencingGameTests::twoParrotColoursGiveTwoEntries);
        TEST_FUNCTIONS.register("adesertfossiltubechangesthebiomeshare",
                () -> SequencingGameTests::aDesertFossilTubeChangesTheBiomeShare);
        TEST_FUNCTIONS.register("anambertubeaddstoitsspeciesandtheentrynamesit",
                () -> SequencingGameTests::anAmberTubeAddsToItsSpeciesAndTheEntryNamesIt);
        TEST_FUNCTIONS.register("aharddrivetakestwentysecondsandanssdten",
                () -> SequencingGameTests::aHardDriveTakesTwentySecondsAndAnSsdTen);
        TEST_FUNCTIONS.register("themeterfallsonlywhileasampleruns",
                () -> SequencingGameTests::theMeterFallsOnlyWhileASampleRuns);
        TEST_FUNCTIONS.register("thedevssddrawslikeanssdandtakestenticks",
                () -> SequencingGameTests::theDevSsdDrawsLikeAnSsdAndTakesTenTicks);
        TEST_FUNCTIONS.register("withnopowerthesamplepausesandkeepsitsprogress",
                () -> SequencingGameTests::withNoPowerTheSamplePausesAndKeepsItsProgress);
        TEST_FUNCTIONS.register("afullleftoverslotholdstherunatitsend",
                () -> SequencingHoldGameTests::aFullLeftoverSlotHoldsTheRunAtItsEnd);
        TEST_FUNCTIONS.register("anotheritemintheleftoverslotholdstherun",
                () -> SequencingHoldGameTests::anotherItemInTheLeftoverSlotHoldsTheRun);
        TEST_FUNCTIONS.register("ahopperthattakestheleftoverletstherunend",
                () -> SequencingHoldGameTests::aHopperThatTakesTheLeftoverLetsTheRunEnd);
        TEST_FUNCTIONS.register("ahopperthatrefillstheleftoverslotneverlosesanitem",
                () -> SequencingHoldGameTests::aHopperThatRefillsTheLeftoverSlotNeverLosesAnItem);
        TEST_FUNCTIONS.register("therunsurvivesasaveandload",
                () -> SequencingHoldGameTests::theRunSurvivesASaveAndLoad);
        TEST_FUNCTIONS.register("aswappeddrivestartstherunagain",
                () -> SequencingGameTests::aSwappedDriveStartsTheRunAgain);
        TEST_FUNCTIONS.register("nodriveornosampleraisesnoinput",
                () -> SequencingGameTests::noDriveOrNoSampleRaisesNoInput);
        TEST_FUNCTIONS.register("thedriveslotholdsonedrive",
                () -> SequencingGameTests::theDriveSlotHoldsOneDrive);
        TEST_FUNCTIONS.register("onlyatubeorsyringewithdnaisasample",
                () -> SequencingGameTests::onlyATubeOrSyringeWithDnaIsASample);
        // The final fixes of F1.4; each loader's entry point registers the pipe test.
        TEST_FUNCTIONS.register("aswapinthelastticknevergetstheotherdna",
                () -> SequencingGameTests::aSwapInTheLastTickNeverGetsTheOtherDna);
        TEST_FUNCTIONS.register("adrivetimeofonehourreachestheclient",
                () -> SequencerMenuGameTests::aDriveTimeOfOneHourReachesTheClient);
        TEST_FUNCTIONS.register("asamplewhoseentryisfullsaysso",
                () -> SequencerMenuGameTests::aSampleWhoseEntryIsFullSaysSo);
        TEST_FUNCTIONS.register("therunthatfillsanentrysayssoforthenexttube",
                () -> SequencerMenuGameTests::theRunThatFillsAnEntrySaysSoForTheNextTube);
        TEST_FUNCTIONS.register("anetheritetankholdsmorethanadiamondone",
                () -> SequencerMenuGameTests::aNetheriteTankHoldsMoreThanADiamondOne);
        TEST_FUNCTIONS.register("withturbothescreenshowsbothrunsuptotheirend",
                () -> SequencerGameTests::withTurboTheScreenShowsBothRunsUpToTheirEnd);
        TEST_FUNCTIONS.register("machinechainsmoke",
                () -> MachineGameTests::machineChainSmoke);
        TEST_FUNCTIONS.register("generatoronpartfillseachmachine",
                () -> MachineGameTests::generatorOnPartFillsEachMachine);
        TEST_FUNCTIONS.register("loadconditionfollowsfeatureswitch",
                () -> MachineGameTests::loadConditionFollowsFeatureSwitch);
        TEST_FUNCTIONS.register("dinosaurdiesonceofthirstandhunger",
                () -> DinosaurNeedGameTests::dinosaurDiesOnceOfThirstAndHunger);
        TEST_FUNCTIONS.register("latedinosaurgetsnoearlierneedticks",
                () -> DinosaurNeedGameTests::lateDinosaurGetsNoEarlierNeedTicks);
        TEST_FUNCTIONS.register("dinosauraliveatdawngetseveryneedtick",
                () -> DinosaurNeedGameTests::dinosaurAliveAtDawnGetsEveryNeedTick);
        TEST_FUNCTIONS.register("severaldueneedtimesgiveonetickeach",
                () -> DinosaurNeedGameTests::severalDueNeedTimesGiveOneTickEach);
        TEST_FUNCTIONS.register("deaddinosaurgetsnodueneedtick",
                () -> DinosaurNeedGameTests::deadDinosaurGetsNoDueNeedTick);
        TEST_FUNCTIONS.register("foodsourcetagsholdtheiranimals",
                () -> DinosaurNeedGameTests::foodSourceTagsHoldTheirAnimals);
        TEST_FUNCTIONS.register("thirstydinosaurstaysthirstyaftersaveandload",
                () -> DinosaurSaveGameTests::thirstyDinosaurStaysThirstyAfterSaveAndLoad);
        // F1.4d A6: a dinosaur drinks water, never lava.
        TEST_FUNCTIONS.register("abrachiosaurusdoesnotdrinkwherewaterturnedtolava",
                () -> DrinkGameTests::aBrachiosaurusDoesNotDrinkWhereWaterTurnedToLava);
        TEST_FUNCTIONS.register("adilophosaurusdoesnotdrinkwherewaterturnedtolava",
                () -> DrinkGameTests::aDilophosaurusDoesNotDrinkWhereWaterTurnedToLava);
        TEST_FUNCTIONS.register("agallimimusdoesnotdrinkwherewaterturnedtolava",
                () -> DrinkGameTests::aGallimimusDoesNotDrinkWhereWaterTurnedToLava);
        TEST_FUNCTIONS.register("atriceratopsdoesnotdrinkwherewaterturnedtolava",
                () -> DrinkGameTests::aTriceratopsDoesNotDrinkWhereWaterTurnedToLava);
        TEST_FUNCTIONS.register("atyrannosaurusdoesnotdrinkwherewaterturnedtolava",
                () -> DrinkGameTests::aTyrannosaurusDoesNotDrinkWhereWaterTurnedToLava);
        TEST_FUNCTIONS.register("avelociraptordoesnotdrinkwherewaterturnedtolava",
                () -> DrinkGameTests::aVelociraptorDoesNotDrinkWhereWaterTurnedToLava);
        TEST_FUNCTIONS.register("abrachiosaurusneverpickslavaasadrinkspot",
                () -> DrinkGameTests::aBrachiosaurusNeverPicksLavaAsADrinkSpot);
        TEST_FUNCTIONS.register("adilophosaurusneverpickslavaasadrinkspot",
                () -> DrinkGameTests::aDilophosaurusNeverPicksLavaAsADrinkSpot);
        TEST_FUNCTIONS.register("agallimimusneverpickslavaasadrinkspot",
                () -> DrinkGameTests::aGallimimusNeverPicksLavaAsADrinkSpot);
        TEST_FUNCTIONS.register("atriceratopsneverpickslavaasadrinkspot",
                () -> DrinkGameTests::aTriceratopsNeverPicksLavaAsADrinkSpot);
        TEST_FUNCTIONS.register("atyrannosaurusneverpickslavaasadrinkspot",
                () -> DrinkGameTests::aTyrannosaurusNeverPicksLavaAsADrinkSpot);
        TEST_FUNCTIONS.register("avelociraptorneverpickslavaasadrinkspot",
                () -> DrinkGameTests::aVelociraptorNeverPicksLavaAsADrinkSpot);
        TEST_FUNCTIONS.register("abrachiosaurusstopsitsdrinkwhenthewaterturnstolava",
                () -> DrinkGameTests::aBrachiosaurusStopsItsDrinkWhenTheWaterTurnsToLava);
        TEST_FUNCTIONS.register("adilophosaurusstopsitsdrinkwhenthewaterturnstolava",
                () -> DrinkGameTests::aDilophosaurusStopsItsDrinkWhenTheWaterTurnsToLava);
        TEST_FUNCTIONS.register("agallimimusstopsitsdrinkwhenthewaterturnstolava",
                () -> DrinkGameTests::aGallimimusStopsItsDrinkWhenTheWaterTurnsToLava);
        TEST_FUNCTIONS.register("atriceratopsstopsitsdrinkwhenthewaterturnstolava",
                () -> DrinkGameTests::aTriceratopsStopsItsDrinkWhenTheWaterTurnsToLava);
        TEST_FUNCTIONS.register("atyrannosaurusstopsitsdrinkwhenthewaterturnstolava",
                () -> DrinkGameTests::aTyrannosaurusStopsItsDrinkWhenTheWaterTurnsToLava);
        TEST_FUNCTIONS.register("avelociraptorstopsitsdrinkwhenthewaterturnstolava",
                () -> DrinkGameTests::aVelociraptorStopsItsDrinkWhenTheWaterTurnsToLava);
        TEST_FUNCTIONS.register("everybiomegroupholdsabiome",
                () -> FossilGameTests::everyBiomeGroupHoldsABiome);
        TEST_FUNCTIONS.register("vanillabiomesresolvetothespecgroups",
                () -> FossilGameTests::vanillaBiomesResolveToTheSpecGroups);
        TEST_FUNCTIONS.register("amberoredropsamberwithitsorigin",
                () -> FossilGameTests::amberOreDropsAmberWithItsOrigin);
        TEST_FUNCTIONS.register("ambertooltiphidesthespecies",
                () -> FossilGameTests::amberTooltipHidesTheSpecies);
        TEST_FUNCTIONS.register("everyspecieshasablockforitspiecesonly",
                () -> FossilGameTests::everySpeciesHasABlockForItsPiecesOnly);
        TEST_FUNCTIONS.register("silktouchdropstheorewithitsstate",
                () -> FossilGameTests::silkTouchDropsTheOreWithItsState);
        TEST_FUNCTIONS.register("aminedoregivesitsfossil",
                () -> FossilGameTests::aMinedOreGivesItsFossil);
        TEST_FUNCTIONS.register("afossiltubeshowsspeciespercentandstate",
                () -> FossilGameTests::aFossilTubeShowsSpeciesPercentAndState);
        TEST_FUNCTIONS.register("anambertubehidesitsspecies",
                () -> FossilGameTests::anAmberTubeHidesItsSpecies);
        TEST_FUNCTIONS.register("fossildropsfollowtoolandquality",
                () -> FossilGameTests::fossilDropsFollowToolAndQuality);
        TEST_FUNCTIONS.register("aspecialpieceyieldsoneandahalftimes",
                () -> FossilGameTests::aSpecialPieceYieldsOneAndAHalfTimes);
        TEST_FUNCTIONS.register("thefossilitemstabholdseveryfossilinfourqualities",
                () -> FossilGameTests::theFossilItemsTabHoldsEveryFossilInFourQualities);
        TEST_FUNCTIONS.register("afossilnamesqualityspeciesandpiece",
                () -> FossilGameTests::aFossilNamesQualitySpeciesAndPiece);
        TEST_FUNCTIONS.register("serverpublishessixfossilspecies",
                () -> FossilGameTests::serverPublishesSixFossilSpecies);
        TEST_FUNCTIONS.register("theserverholdsacardforashippedfile",
                () -> AnimalCardGameTests::theServerHoldsACardForAShippedFile);
        TEST_FUNCTIONS.register("fossiloreamountmatchesthetarget",
                () -> FossilGameTests::fossilOreAmountMatchesTheTarget);
        TEST_FUNCTIONS.register("nofossiloreinanunlistedbiome",
                () -> FossilGameTests::noFossilOreInAnUnlistedBiome);
        TEST_FUNCTIONS.register("aveinholdsonespecies",
                () -> FossilGameTests::aVeinHoldsOneSpecies);
        TEST_FUNCTIONS.register("aveintakesthegroupofitsownheight",
                () -> FossilGameTests::aVeinTakesTheGroupOfItsOwnHeight);
        TEST_FUNCTIONS.register("aveinthatseeksairtouchesairandkeepsitssize",
                () -> FossilGameTests::aVeinThatSeeksAirTouchesAirAndKeepsItsSize);
        TEST_FUNCTIONS.register("aveinseeksaironlyinitsownbiomegroup",
                () -> FossilGameTests::aVeinSeeksAirOnlyInItsOwnBiomeGroup);
        TEST_FUNCTIONS.register("apiecewithoutablockstaysstone",
                () -> FossilGameTests::aPieceWithoutABlockStaysStone);
        TEST_FUNCTIONS.register("veinblocksstaynearthebasequality",
                () -> FossilGameTests::veinBlocksStayNearTheBaseQuality);
        TEST_FUNCTIONS.register("askeletonclusterholdsoneanimal",
                () -> FossilGameTests::aSkeletonClusterHoldsOneAnimal);
        TEST_FUNCTIONS.register("aveinwritesonlyhoststone",
                () -> FossilGameTests::aVeinWritesOnlyHostStone);
        TEST_FUNCTIONS.register("aveinstaysinsideitsspeciesdepthband",
                () -> FossilGameTests::aVeinStaysInsideItsSpeciesDepthBand);
        TEST_FUNCTIONS.register("amberorestoresdepthbandandbiomegroup",
                () -> FossilGameTests::amberOreStoresDepthBandAndBiomeGroup);
        TEST_FUNCTIONS.register("thepouchrefusesotheritems",
                () -> FossilGameTests::thePouchRefusesOtherItems);
        TEST_FUNCTIONS.register("fossilsoftwobiomegroupsstayapart",
                () -> FossilGameTests::fossilsOfTwoBiomeGroupsStayApart);
        TEST_FUNCTIONS.register("thepouchkeepsitscontents",
                () -> FossilGameTests::thePouchKeepsItsContents);
        TEST_FUNCTIONS.register("theopenpouchcannotmove",
                () -> FossilGameTests::theOpenPouchCannotMove);
        TEST_FUNCTIONS.register("afossilclickedonthepouchgoesin",
                () -> FossilGameTests::aFossilClickedOnThePouchGoesIn);
        TEST_FUNCTIONS.register("amberclickedonthepouchgoesin",
                () -> FossilGameTests::amberClickedOnThePouchGoesIn);
        TEST_FUNCTIONS.register("whatdoesnotfitstaysonthecursor",
                () -> FossilGameTests::whatDoesNotFitStaysOnTheCursor);
        TEST_FUNCTIONS.register("anotheritemstaysoutofthepouch",
                () -> FossilGameTests::anotherItemStaysOutOfThePouch);
        TEST_FUNCTIONS.register("arightclickwithafossilputsnothingin",
                () -> FossilGameTests::aRightClickWithAFossilPutsNothingIn);
        TEST_FUNCTIONS.register("arightclicktakesonestackout",
                () -> FossilGameTests::aRightClickTakesOneStackOut);
        TEST_FUNCTIONS.register("arightclickonanemptypouchmovesnothing",
                () -> FossilGameTests::aRightClickOnAnEmptyPouchMovesNothing);
        TEST_FUNCTIONS.register("takeoutandinsertlosenothing",
                () -> FossilGameTests::takeOutAndInsertLoseNothing);
        TEST_FUNCTIONS.register("theopenpouchtakesnoclick",
                () -> FossilGameTests::theOpenPouchTakesNoClick);
        TEST_FUNCTIONS.register("thepouchcollectspickedupfossils",
                () -> FossilGameTests::thePouchCollectsPickedUpFossils);
        TEST_FUNCTIONS.register("apickupdelayisrespected",
                () -> FossilGameTests::aPickupDelayIsRespected);
        TEST_FUNCTIONS.register("otheritemsgototheinventory",
                () -> FossilGameTests::otherItemsGoToTheInventory);
        TEST_FUNCTIONS.register("afullpouchsendstheresttotheinventory",
                () -> FossilGameTests::aFullPouchSendsTheRestToTheInventory);
        TEST_FUNCTIONS.register("apickupwhilethepouchscreenisopenisnotlost",
                () -> FossilGameTests::aPickupWhileThePouchScreenIsOpenIsNotLost);
        TEST_FUNCTIONS.register("thepouchemptiesintotheprocessor",
                () -> FossilGameTests::thePouchEmptiesIntoTheProcessor);
        TEST_FUNCTIONS.register("anunmodifiableslotconsumesbothpouchclicks",
                () -> FossilGameTests::anUnmodifiableSlotConsumesBothPouchClicks);
        TEST_FUNCTIONS.register("partsplaceonlyinorder",
                () -> MachineFrameworkGameTests::partsPlaceOnlyInOrder);
        TEST_FUNCTIONS.register("breakinganypartdropsslotsonceandparts",
                () -> MachineFrameworkGameTests::breakingAnyPartDropsSlotsOnceAndParts);
        TEST_FUNCTIONS.register("creativebreakdropsslotsbutnoparts",
                () -> MachineFrameworkGameTests::creativeBreakDropsSlotsButNoParts);
        TEST_FUNCTIONS.register("orphanpartremovesitself",
                () -> MachineFrameworkGameTests::orphanPartRemovesItself);
        TEST_FUNCTIONS.register("brokenmachinepartsbuildanother",
                () -> MachineFrameworkGameTests::brokenMachinePartsBuildAnother);
        TEST_FUNCTIONS.register("breakingonemachineleavesitsneighbour",
                () -> MachineFrameworkGameTests::breakingOneMachineLeavesItsNeighbour);
        TEST_FUNCTIONS.register("machinegivesnocomparatorsignal",
                () -> MachineFrameworkGameTests::machineGivesNoComparatorSignal);
        TEST_FUNCTIONS.register("asavedpartsvaluebeyondthedefinitionloads",
                () -> MachineFrameworkGameTests::aSavedPartsValueBeyondTheDefinitionLoads);
        TEST_FUNCTIONS.register("asavedslotcountthatdiffersloadsandresizes",
                () -> MachineFrameworkGameTests::aSavedSlotCountThatDiffersLoadsAndResizes);
        TEST_FUNCTIONS.register("apartcelloutsidethefootprintisafullcube",
                () -> MachineFrameworkGameTests::aPartCellOutsideTheFootprintIsAFullCube);
        TEST_FUNCTIONS.register("useonanypartopensthemasterscreen",
                () -> MachineFrameworkGameTests::useOnAnyPartOpensTheMasterScreen);
        TEST_FUNCTIONS.register("unfinishedmachineopensnoscreen",
                () -> MachineFrameworkGameTests::unfinishedMachineOpensNoScreen);
        TEST_FUNCTIONS.register("offhandpartgoesonanunfinishedmachine",
                () -> MachineFrameworkGameTests::offHandPartGoesOnAnUnfinishedMachine);
        TEST_FUNCTIONS.register("screencloseswhenblockbreaksorplayerleaves",
                () -> MachineFrameworkGameTests::screenClosesWhenBlockBreaksOrPlayerLeaves);
        TEST_FUNCTIONS.register("twoplayersonemachine",
                () -> MachineFrameworkGameTests::twoPlayersOneMachine);
        TEST_FUNCTIONS.register("shiftclickmovestotherightslots",
                () -> MachineFrameworkGameTests::shiftClickMovesToTheRightSlots);
        TEST_FUNCTIONS.register("menuslotcountequalsthelayout",
                () -> MachineFrameworkGameTests::menuSlotCountEqualsTheLayout);
        TEST_FUNCTIONS.register("hopperonapartreachesthemaster",
                () -> MachineFrameworkGameTests::hopperOnAPartReachesTheMaster);
        TEST_FUNCTIONS.register("hoppercannotpushintotheoutputorpullthechip",
                () -> MachineFrameworkGameTests::hopperCannotPushIntoTheOutputOrPullTheChip);
        TEST_FUNCTIONS.register("generatoronanypartfillsthemachine",
                () -> MachineFrameworkGameTests::generatorOnAnyPartFillsTheMachine);
        TEST_FUNCTIONS.register("fluidentersthroughapart",
                () -> MachineFrameworkGameTests::fluidEntersThroughAPart);
        TEST_FUNCTIONS.register("apartwithnomasteroffersnothing",
                () -> MachineFrameworkGameTests::aPartWithNoMasterOffersNothing);
        TEST_FUNCTIONS.register("machinedrawspoweronlywhileitworks",
                () -> MachineFrameworkGameTests::machineDrawsPowerOnlyWhileItWorks);
        TEST_FUNCTIONS.register("nopowernoprogress",
                () -> MachineFrameworkGameTests::noPowerNoProgress);
        TEST_FUNCTIONS.register("emptymachinerunsnolookup",
                () -> MachineFrameworkGameTests::emptyMachineRunsNoLookup);
        TEST_FUNCTIONS.register("outputfullstopsthemachine",
                () -> MachineFrameworkGameTests::outputFullStopsTheMachine);
        TEST_FUNCTIONS.register("idlemachinesendsnopacketsandusesthestaticmodel",
                () -> MachineFrameworkGameTests::idleMachineSendsNoPacketsAndUsesTheStaticModel);
        TEST_FUNCTIONS.register("workingmachinesyncsonedgesonly",
                () -> MachineFrameworkGameTests::workingMachineSyncsOnEdgesOnly);
        TEST_FUNCTIONS.register("activelookendssixtyticksafterwork",
                () -> MachineFrameworkGameTests::activeLookEndsSixtyTicksAfterWork);
        TEST_FUNCTIONS.register("updatetagroundtripkeepseveryrenderedfield",
                () -> MachineFrameworkGameTests::updateTagRoundTripKeepsEveryRenderedField);
        TEST_FUNCTIONS.register("menuprogressispermille",
                () -> MachineFrameworkGameTests::menuProgressIsPerMille);
        TEST_FUNCTIONS.register("updatetagholdsnoslots",
                () -> MachineFrameworkGameTests::updateTagHoldsNoSlots);
        TEST_FUNCTIONS.register("goldchipoverironreturnstheironchip",
                () -> MachineUpgradeTabsAndToolsGameTests::goldChipOverIronReturnsTheIronChip);
        TEST_FUNCTIONS.register("slotandrightclickgivethesametierandlook",
                () -> MachineUpgradeTabsAndToolsGameTests::slotAndRightClickGiveTheSameTierAndLook);
        TEST_FUNCTIONS.register("anaddedpartandanupgradeplaytheplacesound",
                () -> MachineUpgradeTabsAndToolsGameTests::anAddedPartAndAnUpgradePlayThePlaceSound);
        TEST_FUNCTIONS.register("afasterchipdrawsmore",
                () -> MachineUpgradeTabsAndToolsGameTests::aFasterChipDrawsMore);
        TEST_FUNCTIONS.register("shiftclickmovesonechiponly",
                () -> MachineUpgradeTabsAndToolsGameTests::shiftClickMovesOneChipOnly);
        TEST_FUNCTIONS.register("upgradeslotrefusesotheritems",
                () -> MachineUpgradeTabsAndToolsGameTests::upgradeSlotRefusesOtherItems);
        TEST_FUNCTIONS.register("takingtheupgradeoutreturnstobasetier",
                () -> MachineUpgradeTabsAndToolsGameTests::takingTheUpgradeOutReturnsToBaseTier);
        TEST_FUNCTIONS.register("afullinventorydropstheoldupgrade",
                () -> MachineUpgradeTabsAndToolsGameTests::aFullInventoryDropsTheOldUpgrade);
        TEST_FUNCTIONS.register("anoutagestopsthemachineafterthegrace",
                () -> MachineFrameworkGameTests::anOutageStopsTheMachineAfterTheGrace);
        TEST_FUNCTIONS.register("halfpowerrunsathalfspeedandsyncsonedges",
                () -> MachineFrameworkGameTests::halfPowerRunsAtHalfSpeedAndSyncsOnEdges);
        TEST_FUNCTIONS.register("powerlosspuffssmokeandgoesdark",
                () -> MachineFrameworkGameTests::powerLossPuffsSmokeAndGoesDark);
        TEST_FUNCTIONS.register("soundsplayonedgesonly",
                () -> MachineFrameworkGameTests::soundsPlayOnEdgesOnly);
        TEST_FUNCTIONS.register("faultbitshowsinthemenu",
                () -> MachineFrameworkGameTests::faultBitShowsInTheMenu);
        TEST_FUNCTIONS.register("atestmachinetaskstartedataprogressfinishesaftertherestofitsrun",
                () -> MachineFrameworkGameTests::aTestMachineTaskStartedAtAProgressFinishesAfterTheRestOfItsRun);
        TEST_FUNCTIONS.register("atestmachinehearseachtaskadvanceonceonapaidtickalsoonthelastone",
                () -> MachineFrameworkGameTests::aTestMachineHearsEachTaskAdvanceOnceOnAPaidTickAlsoOnTheLastOne);
        TEST_FUNCTIONS.register("atestmachinehearsnoadvanceinanunpaidtick",
                () -> MachineFrameworkGameTests::aTestMachineHearsNoAdvanceInAnUnpaidTick);
        TEST_FUNCTIONS.register("atestmachinewithanintermittentsupplyhearsonlythepaidticks",
                () -> MachineFrameworkGameTests::aTestMachineWithAnIntermittentSupplyHearsOnlyThePaidTicks);
        TEST_FUNCTIONS.register("atestmachinethatneedsatickgetsanedgecheckoneachtickandelsenone",
                () -> MachineFrameworkGameTests::aTestMachineThatNeedsATickGetsAnEdgeCheckOnEachTickAndElseNone);
        TEST_FUNCTIONS.register("atestmachineadjustsitslookstateonlyonachange",
                () -> MachineFrameworkGameTests::aTestMachineAdjustsItsLookStateOnlyOnAChange);
        // The Incubator on the machine framework (F1.8 Task 10): the build, the bed and the moves.
        TEST_FUNCTIONS.register("theincubatorpartsgoononlyintheirorder",
                () -> IncubatorGameTests::theIncubatorPartsGoOnOnlyInTheirOrder);
        TEST_FUNCTIONS.register("anunfinishedincubatoropensnoscreenandtakesnothingfromahopper",
                () -> IncubatorGameTests::anUnfinishedIncubatorOpensNoScreenAndTakesNothingFromAHopper);
        TEST_FUNCTIONS.register("thecreativepairplacesafullincubator",
                () -> IncubatorGameTests::theCreativePairPlacesAFullIncubator);
        TEST_FUNCTIONS.register("asurvivalbreakofanycelldropstheincubatorseggsslotsupgradesandallfivepartsonce",
                () -> IncubatorGameTests::aSurvivalBreakOfAnyCellDropsTheIncubatorsEggsSlotsUpgradesAndAllFivePartsOnce);
        TEST_FUNCTIONS.register("breakingoneincubatorleavesitsneighbourwhole",
                () -> IncubatorGameTests::breakingOneIncubatorLeavesItsNeighbourWhole);
        TEST_FUNCTIONS.register("anincubatoregggoestothespotoftheclick",
                () -> IncubatorGameTests::anIncubatorEggGoesToTheSpotOfTheClick);
        TEST_FUNCTIONS.register("atentheggisrefusedbytheincubator",
                () -> IncubatorGameTests::aTenthEggIsRefusedByTheIncubator);
        TEST_FUNCTIONS.register("aneggintheleavesisplaced",
                () -> IncubatorGameTests::anEggInTheLeavesIsPlaced);
        TEST_FUNCTIONS.register("aneggthatcutsanotherisrefused",
                () -> IncubatorGameTests::anEggThatCutsAnotherIsRefused);
        TEST_FUNCTIONS.register("aplaceundertheslotsorthechipisrefused",
                () -> IncubatorGameTests::aPlaceUnderTheSlotsOrTheChipIsRefused);
        TEST_FUNCTIONS.register("arefusedeggleavesthecursorthebedandthegaugeastheywere",
                () -> IncubatorGameTests::aRefusedEggLeavesTheCursorTheBedAndTheGaugeAsTheyWere);
        TEST_FUNCTIONS.register("apacketwithanothermenuidplacesnothing",
                () -> IncubatorGameTests::aPacketWithAnotherMenuIdPlacesNothing);
        TEST_FUNCTIONS.register("aspectatorplacesnothing",
                () -> IncubatorGameTests::aSpectatorPlacesNothing);
        TEST_FUNCTIONS.register("aplayeroutofreachplacesnothing",
                () -> IncubatorGameTests::aPlayerOutOfReachPlacesNothing);
        TEST_FUNCTIONS.register("thesamepackettwiceplacesoneegg",
                () -> IncubatorGameTests::theSamePacketTwicePlacesOneEgg);
        TEST_FUNCTIONS.register("aneggwithnogenomeoranunknownspeciesisnotplaced",
                () -> IncubatorGameTests::anEggWithNoGenomeOrAnUnknownSpeciesIsNotPlaced);
        TEST_FUNCTIONS.register("astackthatisnounincubatedeggisnotplaced",
                () -> IncubatorGameTests::aStackThatIsNoUnincubatedEggIsNotPlaced);
        TEST_FUNCTIONS.register("twoequaleggsarebothsavedandloaded",
                () -> IncubatorGameTests::twoEqualEggsAreBothSavedAndLoaded);
        TEST_FUNCTIONS.register("ahoppertakesnoeggfromtheincubatorandputsnoneon",
                () -> IncubatorGameTests::aHopperTakesNoEggFromTheIncubatorAndPutsNoneOn);
        TEST_FUNCTIONS.register("aremovedeggisgonefromtheupdatetag",
                () -> IncubatorGameTests::aRemovedEggIsGoneFromTheUpdateTag);
        TEST_FUNCTIONS.register("amovedincubatoreggkeepsitsplaceitsprogressitsstallanditsturnwait",
                () -> IncubatorGameTests::aMovedIncubatorEggKeepsItsPlaceItsProgressItsStallAndItsTurnWait);
        TEST_FUNCTIONS.register("amoveontoaspotthatdoesnotfitchangesnothing",
                () -> IncubatorGameTests::aMoveOntoASpotThatDoesNotFitChangesNothing);
        TEST_FUNCTIONS.register("amovemayusetheroomofitsownoldspot",
                () -> IncubatorGameTests::aMoveMayUseTheRoomOfItsOwnOldSpot);
        TEST_FUNCTIONS.register("amoveofanemptyorareadyplaceisrefused",
                () -> IncubatorGameTests::aMoveOfAnEmptyOrAReadyPlaceIsRefused);
        TEST_FUNCTIONS.register("alatedragdoesnotmovetheeggofanotherplayer",
                () -> IncubatorGameTests::aLateDragDoesNotMoveTheEggOfAnotherPlayer);
        TEST_FUNCTIONS.register("anincubatoreggkeepsitsnumberuntilanothereggcomes",
                () -> IncubatorGameTests::anIncubatorEggKeepsItsNumberUntilAnotherEggComes);
        // The percent in the egg, the run times and the run.
        TEST_FUNCTIONS.register("theeggonthebedholdsitswholepercent",
                () -> IncubatorRunGameTests::theEggOnTheBedHoldsItsWholePercent);
        TEST_FUNCTIONS.register("atakenegggoesonfromitspercentwhenputback",
                () -> IncubatorRunGameTests::aTakenEggGoesOnFromItsPercentWhenPutBack);
        TEST_FUNCTIONS.register("ahotbarswapcarriestheeggspercent",
                () -> IncubatorRunGameTests::aHotbarSwapCarriesTheEggsPercent);
        TEST_FUNCTIONS.register("anoffhandswapcarriestheeggspercent",
                () -> IncubatorRunGameTests::anOffhandSwapCarriesTheEggsPercent);
        TEST_FUNCTIONS.register("ashiftclickcarriestheeggspercent",
                () -> IncubatorRunGameTests::aShiftClickCarriesTheEggsPercent);
        TEST_FUNCTIONS.register("ashiftclickintoafullinventoryleavestheegganditstask",
                () -> IncubatorRunGameTests::aShiftClickIntoAFullInventoryLeavesTheEggAndItsTask);
        TEST_FUNCTIONS.register("apickupontoamatchingcursorstackkeepsbothpercents",
                () -> IncubatorRunGameTests::aPickUpOntoAMatchingCursorStackKeepsBothPercents);
        TEST_FUNCTIONS.register("adoubleclickcollectsnoeggwithanotherpercent",
                () -> IncubatorRunGameTests::aDoubleClickCollectsNoEggWithAnotherPercent);
        TEST_FUNCTIONS.register("athrownincubatoreggcarriesitspercent",
                () -> IncubatorRunGameTests::aThrownIncubatorEggCarriesItsPercent);
        TEST_FUNCTIONS.register("abundletakestheincubatorseggwithitspercent",
                () -> IncubatorRunGameTests::aBundleTakesTheIncubatorsEggWithItsPercent);
        TEST_FUNCTIONS.register("abrokenincubatorseggcarriesitspercent",
                () -> IncubatorRunGameTests::aBrokenIncubatorsEggCarriesItsPercent);
        TEST_FUNCTIONS.register("theincubatorruntimesare30and25and20and15minutes",
                () -> IncubatorRunGameTests::theIncubatorRunTimesAre30And25And20And15Minutes);
        TEST_FUNCTIONS.register("anincubatorwithnobulbitemrunsatthebasetime",
                () -> IncubatorRunGameTests::anIncubatorWithNoBulbItemRunsAtTheBaseTime);
        TEST_FUNCTIONS.register("thedevbulbincubatesin200ticks",
                () -> IncubatorRunGameTests::theDevBulbIncubatesIn200Ticks);
        TEST_FUNCTIONS.register("abulbthatgoesinkeepstheeggsshare",
                () -> IncubatorRunGameTests::aBulbThatGoesInKeepsTheEggsShare);
        TEST_FUNCTIONS.register("abulbthatcomesoutkeepstheeggsshare",
                () -> IncubatorRunGameTests::aBulbThatComesOutKeepsTheEggsShare);
        TEST_FUNCTIONS.register("abulbthatgoesinchangesthetimeleftintheegg",
                () -> IncubatorRunGameTests::aBulbThatGoesInChangesTheTimeLeftInTheEgg);
        TEST_FUNCTIONS.register("aneggthatcomeswithanewbulbholdsitsowntime",
                () -> IncubatorRunGameTests::anEggThatComesWithANewBulbHoldsItsOwnTime);
        TEST_FUNCTIONS.register("tenbulbswapswithnotickbetweengivenoprogress",
                () -> IncubatorRunGameTests::tenBulbSwapsWithNoTickBetweenGiveNoProgress);
        TEST_FUNCTIONS.register("bulbswapsgiveanincubatoreggnoprogressalsowithaplacementbetween",
                () -> IncubatorRunGameTests::bulbSwapsGiveAnIncubatorEggNoProgressAlsoWithAPlacementBetween);
        TEST_FUNCTIONS.register("astackinanincubatoreggslotwaitsandistakenoutwhole",
                () -> IncubatorRunGameTests::aStackInAnIncubatorEggSlotWaitsAndIsTakenOutWhole);
        TEST_FUNCTIONS.register("thedevbulbinandoutkeepstheshare",
                () -> IncubatorRunGameTests::theDevBulbInAndOutKeepsTheShare);
        TEST_FUNCTIONS.register("areloadkeepstheshare",
                () -> IncubatorRunGameTests::aReloadKeepsTheShare);
        TEST_FUNCTIONS.register("nineincubatoreggsrunsidebyside",
                () -> IncubatorRunGameTests::nineIncubatorEggsRunSideBySide);
        TEST_FUNCTIONS.register("anincubatorrunlongerthan32767ticksshowsarisingbar",
                () -> IncubatorRunGameTests::anIncubatorRunLongerThan32767TicksShowsARisingBar);
        TEST_FUNCTIONS.register("aprintedeggincubateswitheachcontainertier",
                () -> IncubatorRunGameTests::aPrintedEggIncubatesWithEachContainerTier);
        // The plant matter, the stall, the power and the light.
        TEST_FUNCTIONS.register("theincubatortakesoneplantmatterpertickuptoitslimit",
                () -> IncubatorSupplyGameTests::theIncubatorTakesOnePlantMatterPerTickUpToItsLimit);
        TEST_FUNCTIONS.register("aunitusedduringthefilltakesnosecondleaf",
                () -> IncubatorSupplyGameTests::aUnitUsedDuringTheFillTakesNoSecondLeaf);
        TEST_FUNCTIONS.register("thecontainersetsthelimitto150and200",
                () -> IncubatorSupplyGameTests::theContainerSetsTheLimitTo150And200);
        TEST_FUNCTIONS.register("twelvehundredpaidticksusetwounitswithoneeggandwithnine",
                () -> IncubatorSupplyGameTests::twelveHundredPaidTicksUseTwoUnitsWithOneEggAndWithNine);
        TEST_FUNCTIONS.register("thelastpaidtickofaruncounts",
                () -> IncubatorSupplyGameTests::theLastPaidTickOfARunCounts);
        TEST_FUNCTIONS.register("nounitgoesinthetwentyticksafterapowerloss",
                () -> IncubatorSupplyGameTests::noUnitGoesInTheTwentyTicksAfterAPowerLoss);
        TEST_FUNCTIONS.register("withanintermittentsupplyonlythepaidticksdrain",
                () -> IncubatorSupplyGameTests::withAnIntermittentSupplyOnlyThePaidTicksDrain);
        TEST_FUNCTIONS.register("plantmatterdoesnotfallwithnoegg",
                () -> IncubatorSupplyGameTests::plantMatterDoesNotFallWithNoEgg);
        TEST_FUNCTIONS.register("arefillfromtheslotcomeswhenaunitisusedandtheintakecountrises",
                () -> IncubatorSupplyGameTests::aRefillFromTheSlotComesWhenAUnitIsUsedAndTheIntakeCountRises);
        TEST_FUNCTIONS.register("withnoplantmattertheeggsstallandthefaultisraised",
                () -> IncubatorSupplyGameTests::withNoPlantMatterTheEggsStallAndTheFaultIsRaised);
        TEST_FUNCTIONS.register("thebeddingflagfollowsthegauge",
                () -> IncubatorSupplyGameTests::theBeddingFlagFollowsTheGauge);
        TEST_FUNCTIONS.register("anincubatoreggstalledfor5minutesdiesandonestalledfor4lives",
                () -> IncubatorSupplyGameTests::anIncubatorEggStalledFor5MinutesDiesAndOneStalledFor4Lives);
        TEST_FUNCTIONS.register("astalledeggthatadvancesagainstartsitscountatzero",
                () -> IncubatorSupplyGameTests::aStalledEggThatAdvancesAgainStartsItsCountAtZero);
        TEST_FUNCTIONS.register("theticksofgraceafterapowerlosscountasstalled",
                () -> IncubatorSupplyGameTests::theTicksOfGraceAfterAPowerLossCountAsStalled);
        TEST_FUNCTIONS.register("awaitingincubatorwithnoplantmatterstillcountsitsstall",
                () -> IncubatorSupplyGameTests::aWaitingIncubatorWithNoPlantMatterStillCountsItsStall);
        TEST_FUNCTIONS.register("anincubatorwithnoeggasksfornotick",
                () -> IncubatorSupplyGameTests::anIncubatorWithNoEggAsksForNoTick);
        TEST_FUNCTIONS.register("astallcountsurvivesasaveinthemiddleofthestall",
                () -> IncubatorSupplyGameTests::aStallCountSurvivesASaveInTheMiddleOfTheStall);
        TEST_FUNCTIONS.register("theincubatorpaysitskeyoneachincubatingtick",
                () -> IncubatorSupplyGameTests::theIncubatorPaysItsKeyOnEachIncubatingTick);
        TEST_FUNCTIONS.register("withnopowertheincubationkeepsitsprogress",
                () -> IncubatorSupplyGameTests::withNoPowerTheIncubationKeepsItsProgress);
        TEST_FUNCTIONS.register("theincubatorslightfollowsitspoweranditsbulb",
                () -> IncubatorSupplyGameTests::theIncubatorsLightFollowsItsPowerAndItsBulb);
        TEST_FUNCTIONS.register("ashorterrunintheconfigkeepstheshareofastalledegg",
                () -> IncubatorSupplyGameTests::aShorterRunInTheConfigKeepsTheShareOfAStalledEgg);
        TEST_FUNCTIONS.register("aconfigchangereachesanidleincubator",
                () -> IncubatorSupplyGameTests::aConfigChangeReachesAnIdleIncubator);
        TEST_FUNCTIONS.register("theincubatorslightchangesonlyonachange",
                () -> IncubatorSupplyGameTests::theIncubatorsLightChangesOnlyOnAChange);
        // The upgrades, the dyes, the sync and the menu.
        TEST_FUNCTIONS.register("abulbandacontainergointotheincubatorbyhandandbyslot",
                () -> IncubatorScreenGameTests::aBulbAndAContainerGoIntoTheIncubatorByHandAndBySlot);
        TEST_FUNCTIONS.register("theincubatorsbulbandcontainersurviveareload",
                () -> IncubatorScreenGameTests::theIncubatorsBulbAndContainerSurviveAReload);
        TEST_FUNCTIONS.register("asmallercontainertakesnoplantmatteraway",
                () -> IncubatorScreenGameTests::aSmallerContainerTakesNoPlantMatterAway);
        TEST_FUNCTIONS.register("adyeontheincubatorsdomecoloursonlytheglass",
                () -> IncubatorScreenGameTests::aDyeOnTheIncubatorsDomeColoursOnlyTheGlass);
        TEST_FUNCTIONS.register("adyeonthepedestalcoloursonlythebody",
                () -> IncubatorScreenGameTests::aDyeOnThePedestalColoursOnlyTheBody);
        TEST_FUNCTIONS.register("bothincubatorcolourssurviveareload",
                () -> IncubatorScreenGameTests::bothIncubatorColoursSurviveAReload);
        TEST_FUNCTIONS.register("awetspongeclearstheincubatorsglassandleavesthebody",
                () -> IncubatorScreenGameTests::aWetSpongeClearsTheIncubatorsGlassAndLeavesTheBody);
        TEST_FUNCTIONS.register("adyeneveropenstheincubatorscreen",
                () -> IncubatorScreenGameTests::aDyeNeverOpensTheIncubatorScreen);
        TEST_FUNCTIONS.register("theincubatorsupdatetagroundtripkeepseveryrenderedfield",
                () -> IncubatorScreenGameTests::theIncubatorsUpdateTagRoundTripKeepsEveryRenderedField);
        TEST_FUNCTIONS.register("theincubatorslamptierissyncedwithitsbulb",
                () -> IncubatorScreenGameTests::theIncubatorsLampTierIsSyncedWithItsBulb);
        TEST_FUNCTIONS.register("anincubatorwithnopowerisdarkandpuffssmoke",
                () -> IncubatorScreenGameTests::anIncubatorWithNoPowerIsDarkAndPuffsSmoke);
        TEST_FUNCTIONS.register("anidleincubatorsendsnosync",
                () -> IncubatorScreenGameTests::anIdleIncubatorSendsNoSync);
        TEST_FUNCTIONS.register("anincubatingincubatorsendsnosyncbetweenitsedges",
                () -> IncubatorScreenGameTests::anIncubatingIncubatorSendsNoSyncBetweenItsEdges);
        TEST_FUNCTIONS.register("eachstateofthetableshowsonarealincubator",
                () -> IncubatorScreenGameTests::eachStateOfTheTableShowsOnARealIncubator);
        TEST_FUNCTIONS.register("theincubatorscreencloseswhentheincubatorisbrokenorfaraway",
                () -> IncubatorScreenGameTests::theIncubatorScreenClosesWhenTheIncubatorIsBrokenOrFarAway);
        TEST_FUNCTIONS.register("theincubatormenusendsthegaugethelimitthestateandtheintake",
                () -> IncubatorScreenGameTests::theIncubatorMenuSendsTheGaugeTheLimitTheStateAndTheIntake);
        TEST_FUNCTIONS.register("adeadeggbesideawaitingeggshowsnoplantmatterfirstandeggdiedaftertherefill",
                () -> IncubatorScreenGameTests::aDeadEggBesideAWaitingEggShowsNoPlantMatterFirstAndEggDiedAfterTheRefill);
        TEST_FUNCTIONS.register("anincubatorslotemptiedwithnoupdatemakesnoegg",
                () -> IncubatorRunGameTests::anIncubatorSlotEmptiedWithNoUpdateMakesNoEgg);
        // The Incubator's arm and lid (F1.8 Task 12).
        TEST_FUNCTIONS.register("theincubatorarmturnstheeggthatwaitedlongestfirst",
                () -> IncubatorArmGameTests::theIncubatorArmTurnsTheEggThatWaitedLongestFirst);
        TEST_FUNCTIONS.register("anincubatoreggisdueafteritsintervalofincubatedticks",
                () -> IncubatorArmGameTests::anIncubatorEggIsDueAfterItsIntervalOfIncubatedTicks);
        TEST_FUNCTIONS.register("astalledeggcomesnonearertoitsturn",
                () -> IncubatorArmGameTests::aStalledEggComesNoNearerToItsTurn);
        TEST_FUNCTIONS.register("equalwaitsarepickedbythelevelsrandom",
                () -> IncubatorArmGameTests::equalWaitsArePickedByTheLevelsRandom);
        TEST_FUNCTIONS.register("aneggthatdoesnotincubateisnotdue",
                () -> IncubatorArmGameTests::anEggThatDoesNotIncubateIsNotDue);
        TEST_FUNCTIONS.register("thearmsearchesagain75ticksafterareturnbegan",
                () -> IncubatorArmGameTests::theArmSearchesAgain75TicksAfterAReturnBegan);
        TEST_FUNCTIONS.register("ninedueincubatoreggstakeonechainof1035ticks",
                () -> IncubatorArmGameTests::nineDueIncubatorEggsTakeOneChainOf1035Ticks);
        TEST_FUNCTIONS.register("achainturnseacheggoncealsowithashortinterval",
                () -> IncubatorArmGameTests::aChainTurnsEachEggOnceAlsoWithAShortInterval);
        TEST_FUNCTIONS.register("therollsignflipsinachain",
                () -> IncubatorArmGameTests::theRollSignFlipsInAChain);
        TEST_FUNCTIONS.register("aturnadds180degreestotheeggsspinandsetsitswaittozero",
                () -> IncubatorArmGameTests::aTurnAdds180DegreesToTheEggsSpinAndSetsItsWaitToZero);
        TEST_FUNCTIONS.register("anincubatoreggtakenoutduringitsturnmakesthearmreturnatonce",
                () -> IncubatorArmGameTests::anIncubatorEggTakenOutDuringItsTurnMakesTheArmReturnAtOnce);
        TEST_FUNCTIONS.register("aneggputintotheplaceofatakenegginthesametickgetsnoturn",
                () -> IncubatorArmGameTests::anEggPutIntoThePlaceOfATakenEggInTheSameTickGetsNoTurn);
        TEST_FUNCTIONS.register("amovedeggendsitsturn",
                () -> IncubatorArmGameTests::aMovedEggEndsItsTurn);
        TEST_FUNCTIONS.register("aneggthatdiesduringitsturnmakesthearmreturn",
                () -> IncubatorArmGameTests::anEggThatDiesDuringItsTurnMakesTheArmReturn);
        TEST_FUNCTIONS.register("aturnthatbeganrunsonwithnopower",
                () -> IncubatorArmGameTests::aTurnThatBeganRunsOnWithNoPower);
        TEST_FUNCTIONS.register("theincubatorlidisupforanopenscreenforaturnandfor50ticksofthereturn",
                () -> IncubatorLidAndSaveGameTests::theIncubatorLidIsUpForAnOpenScreenForATurnAndFor50TicksOfTheReturn);
        TEST_FUNCTIONS.register("thelidisfullyupbeforethearmturns",
                () -> IncubatorLidAndSaveGameTests::theLidIsFullyUpBeforeTheArmTurns);
        TEST_FUNCTIONS.register("aturnwiththelidalreadyupstartswithitsturnatonce",
                () -> IncubatorLidAndSaveGameTests::aTurnWithTheLidAlreadyUpStartsWithItsTurnAtOnce);
        TEST_FUNCTIONS.register("thelidgoesdownonlywhenthearmisatrest",
                () -> IncubatorLidAndSaveGameTests::theLidGoesDownOnlyWhenTheArmIsAtRest);
        TEST_FUNCTIONS.register("onesyncgoesoutateachpickandnonebetween",
                () -> IncubatorLidAndSaveGameTests::oneSyncGoesOutAtEachPickAndNoneBetween);
        TEST_FUNCTIONS.register("anincubatoratrestwithnodueeggasksfornotickofthearm",
                () -> IncubatorLidAndSaveGameTests::anIncubatorAtRestWithNoDueEggAsksForNoTickOfTheArm);
        TEST_FUNCTIONS.register("aworldreloadkeepseachincubatoreggsturnwaitandspin",
                () -> IncubatorLidAndSaveGameTests::aWorldReloadKeepsEachIncubatorEggsTurnWaitAndSpin);
        TEST_FUNCTIONS.register("anincubatorreloadedinthemiddleofaturngoesonfromthegametime",
                () -> IncubatorLidAndSaveGameTests::anIncubatorReloadedInTheMiddleOfATurnGoesOnFromTheGameTime);
        TEST_FUNCTIONS.register("areturnwithnopowersurvivesasaveandareload",
                () -> IncubatorLidAndSaveGameTests::aReturnWithNoPowerSurvivesASaveAndAReload);
        TEST_FUNCTIONS.register("areloadedincubatorwithanopenlidplaysnomotion",
                () -> IncubatorLidAndSaveGameTests::aReloadedIncubatorWithAnOpenLidPlaysNoMotion);
        TEST_FUNCTIONS.register("twoclientcopiesofoneincubatorgivethesamearmandlidatthirtyand144framespersecond",
                () -> IncubatorLidAndSaveGameTests::twoClientCopiesOfOneIncubatorGiveTheSameArmAndLidAtThirtyAnd144FramesPerSecond);
        // The Incubator's sounds, and its arm in a copy (F1.8 Task 14).
        TEST_FUNCTIONS.register("eachincubatorstateplaysitsownsoundevent",
                () -> IncubatorGameTests::eachIncubatorStatePlaysItsOwnSoundEvent);
        TEST_FUNCTIONS.register("eachmoveoftheincubatorarmisheardonce",
                () -> IncubatorGameTests::eachMoveOfTheIncubatorArmIsHeardOnce);
        TEST_FUNCTIONS.register("areloadedincubatorwithanopenlidplaysnolidsound",
                () -> IncubatorGameTests::aReloadedIncubatorWithAnOpenLidPlaysNoLidSound);
        TEST_FUNCTIONS.register("areloadedincubationplaysnostartsound",
                () -> IncubatorGameTests::aReloadedIncubationPlaysNoStartSound);
        TEST_FUNCTIONS.register("aturnfromaworldwithalatergametimestartsagain",
                () -> IncubatorGameTests::aTurnFromAWorldWithALaterGameTimeStartsAgain);
        TEST_FUNCTIONS.register("anequaleggafteraremovalwithnoupdategetsnoturn",
                () -> IncubatorRunGameTests::anEqualEggAfterARemovalWithNoUpdateGetsNoTurn);
        TEST_FUNCTIONS.register("tabslinkmachinesofonenetwork",
                () -> MachineUpgradeTabsAndToolsGameTests::tabsLinkMachinesOfOneNetwork);
        TEST_FUNCTIONS.register("alockedmachinetabkeepstheopenmenu",
                () -> MachineUpgradeTabsAndToolsGameTests::aLockedMachineTabKeepsTheOpenMenu);
        TEST_FUNCTIONS.register("creativeitemsplaceafullmachine",
                () -> MachineUpgradeTabsAndToolsGameTests::creativeItemsPlaceAFullMachine);
        // Pick block on a placed machine (F1.4 Task 18c).
        TEST_FUNCTIONS.register("everycellofamachinepicksitsassembleditem",
                () -> MachinePickBlockGameTests::everyCellOfAMachinePicksItsAssembledItem);
        TEST_FUNCTIONS.register("apartcellwithnomasterpicksnothing",
                () -> MachinePickBlockGameTests::aPartCellWithNoMasterPicksNothing);
        TEST_FUNCTIONS.register("apickwithdataplacesanemptymachine",
                () -> MachinePickBlockGameTests::aPickWithDataPlacesAnEmptyMachine);
        TEST_FUNCTIONS.register("turbofinisheseachjobintwentyticks",
                () -> MachineUpgradeTabsAndToolsGameTests::turboFinishesEachJobInTwentyTicks);
        TEST_FUNCTIONS.register("rigfillsthemachine",
                () -> MachineUpgradeTabsAndToolsGameTests::rigFillsTheMachine);
        TEST_FUNCTIONS.register("anentityinthepartsspaceblocksthepart",
                () -> MachineFrameworkGameTests::anEntityInThePartsSpaceBlocksThePart);
        TEST_FUNCTIONS.register("aloadedmachineplaysnoedgeagain",
                () -> MachineStateGameTests::aLoadedMachinePlaysNoEdgeAgain);
        TEST_FUNCTIONS.register("acellgonewhilethemasterwasunloadedbreaksthemachine",
                () -> MachineStateGameTests::aCellGoneWhileTheMasterWasUnloadedBreaksTheMachine);
        TEST_FUNCTIONS.register("areloadwakesanidlemachineonce",
                () -> MachineStateGameTests::aReloadWakesAnIdleMachineOnce);
        TEST_FUNCTIONS.register("abaseonlymachinedoesnowork",
                () -> MachineStateGameTests::aBaseOnlyMachineDoesNoWork);
        TEST_FUNCTIONS.register("abaseonlymachinetakesnoitems",
                () -> MachineStateGameTests::aBaseOnlyMachineTakesNoItems);
        TEST_FUNCTIONS.register("abaseonlymachinetakesnoenergy",
                () -> MachineStateGameTests::aBaseOnlyMachineTakesNoEnergy);
        TEST_FUNCTIONS.register("abaseonlymachinetakesnofluid",
                () -> MachineStateGameTests::aBaseOnlyMachineTakesNoFluid);
        TEST_FUNCTIONS.register("amachinewithnopowerstaysdark",
                () -> MachineStateGameTests::aMachineWithNoPowerStaysDark);
        TEST_FUNCTIONS.register("astalledmachineshowsnopower",
                () -> MachineStateGameTests::aStalledMachineShowsNoPower);
        TEST_FUNCTIONS.register("amachinewithacellabovetheworldisremoved",
                () -> MachineStateGameTests::aMachineWithACellAboveTheWorldIsRemoved);
        TEST_FUNCTIONS.register("thelastpartclearsthehint",
                () -> MachineFrameworkGameTests::theLastPartClearsTheHint);
        TEST_FUNCTIONS.register("farpoststayspoweredwhenthebottomrowiscut",
                () -> FenceGameTests::farPostStaysPoweredWhenTheBottomRowIsCut);
        TEST_FUNCTIONS.register("onlythepoweredtopofapostgiveslight",
                () -> FenceGameTests::onlyThePoweredTopOfAPostGivesLight);
        TEST_FUNCTIONS.register("apoweredpostlightstheairbesideitstop",
                () -> FenceGameTests::aPoweredPostLightsTheAirBesideItsTop);
        TEST_FUNCTIONS.register("amachinerunsfivesecondsonitsowncharge",
                () -> MachineFrameworkGameTests::aMachineRunsFiveSecondsOnItsOwnCharge);
        TEST_FUNCTIONS.register("anyrealfillstartsthefivesecondsagain",
                () -> MachineFrameworkGameTests::anyRealFillStartsTheFiveSecondsAgain);
        TEST_FUNCTIONS.register("asimulatedfilldoesnotcount",
                () -> MachineFrameworkGameTests::aSimulatedFillDoesNotCount);
        TEST_FUNCTIONS.register("afedmachineneverstops",
                () -> MachineFrameworkGameTests::aFedMachineNeverStops);
        TEST_FUNCTIONS.register("anidlemachinecountsnothing",
                () -> MachineFrameworkGameTests::anIdleMachineCountsNothing);
        TEST_FUNCTIONS.register("theunfedcountsurvivessaveandload",
                () -> MachineFrameworkGameTests::theUnfedCountSurvivesSaveAndLoad);
        TEST_FUNCTIONS.register("powerbackstartsthemachineagain",
                () -> MachineFrameworkGameTests::powerBackStartsTheMachineAgain);
        TEST_FUNCTIONS.register("afullbufferneverstopsafedmachine",
                () -> MachineFrameworkGameTests::aFullBufferNeverStopsAFedMachine);
        TEST_FUNCTIONS.register("amachinethatdrawsnothingneverstops",
                () -> MachineFrameworkGameTests::aMachineThatDrawsNothingNeverStops);
        TEST_FUNCTIONS.register("onecoalburnsfor1600ticksat200fepertick",
                () -> GeneratorGameTests::oneCoalBurnsFor1600TicksAt200FePerTick);
        TEST_FUNCTIONS.register("thegeneratorburnswithafullbufferandnoload",
                () -> GeneratorGameTests::theGeneratorBurnsWithAFullBufferAndNoLoad);
        TEST_FUNCTIONS.register("anyfurnacefuelburnsandotheritemsdonot",
                () -> GeneratorGameTests::anyFurnaceFuelBurnsAndOtherItemsDoNot);
        TEST_FUNCTIONS.register("generatorenergyandburntimesurvivesaveandload",
                () -> GeneratorGameTests::generatorEnergyAndBurnTimeSurviveSaveAndLoad);
        TEST_FUNCTIONS.register("theupdatetagholdsnofuelandnoburntime",
                () -> GeneratorGameTests::theUpdateTagHoldsNoFuelAndNoBurnTime);
        TEST_FUNCTIONS.register("aburninggeneratorislitandgiveslight13",
                () -> GeneratorGameTests::aBurningGeneratorIsLitAndGivesLight13);
        TEST_FUNCTIONS.register("anemptygeneratorisnotlitandgivesnolight",
                () -> GeneratorGameTests::anEmptyGeneratorIsNotLitAndGivesNoLight);
        TEST_FUNCTIONS.register("anidlegeneratorsendsnoblockupdate",
                () -> GeneratorGameTests::anIdleGeneratorSendsNoBlockUpdate);
        TEST_FUNCTIONS.register("ageneratorgivesnocomparatorsignal",
                () -> GeneratorGameTests::aGeneratorGivesNoComparatorSignal);
        TEST_FUNCTIONS.register("abrokengeneratordropsitsfuel",
                () -> GeneratorGameTests::aBrokenGeneratorDropsItsFuel);
        TEST_FUNCTIONS.register("anoffgeneratorburnsnothing",
                () -> GeneratorGameTests::anOffGeneratorBurnsNothing);
        TEST_FUNCTIONS.register("sneakuseswitchesthegeneratorandplainuseopensthescreen",
                () -> GeneratorGameTests::sneakUseSwitchesTheGeneratorAndPlainUseOpensTheScreen);
        TEST_FUNCTIONS.register("adyecoloursabasicgeneratorandopensnoscreen",
                () -> GeneratorGameTests::aDyeColoursABasicGeneratorAndOpensNoScreen);
        TEST_FUNCTIONS.register("thesamecolourusesnodyeonabasicgenerator",
                () -> GeneratorGameTests::theSameColourUsesNoDyeOnABasicGenerator);
        TEST_FUNCTIONS.register("acreativeplayerlosesnodyeonabasicgenerator",
                () -> GeneratorGameTests::aCreativePlayerLosesNoDyeOnABasicGenerator);
        TEST_FUNCTIONS.register("anadventureplayercannotdyeabasicgenerator",
                () -> GeneratorGameTests::anAdventurePlayerCannotDyeABasicGenerator);
        TEST_FUNCTIONS.register("abasicgeneratorkeepsitscolouracrossareload",
                () -> GeneratorGameTests::aBasicGeneratorKeepsItsColourAcrossAReload);
        TEST_FUNCTIONS.register("awetspongeclearsabasicgeneratorandstayswet",
                () -> GeneratorGameTests::aWetSpongeClearsABasicGeneratorAndStaysWet);
        TEST_FUNCTIONS.register("thecreativegeneratortakesnodyeandopensitsscreen",
                () -> GeneratorGameTests::theCreativeGeneratorTakesNoDyeAndOpensItsScreen);
        TEST_FUNCTIONS.register("abasicgeneratorscolourreachestheclientintheupdatetag",
                () -> GeneratorGameTests::aBasicGeneratorsColourReachesTheClientInTheUpdateTag);
        TEST_FUNCTIONS.register("aclearedbasicgeneratorcolouralsoclearsintheupdatetag",
                () -> GeneratorGameTests::aClearedBasicGeneratorColourAlsoClearsInTheUpdateTag);
        TEST_FUNCTIONS.register("theswitchsurvivessaveandload",
                () -> GeneratorGameTests::theSwitchSurvivesSaveAndLoad);
        TEST_FUNCTIONS.register("asavewithoutthekeyloadsswitchedon",
                () -> GeneratorGameTests::aSaveWithoutTheKeyLoadsSwitchedOn);
        TEST_FUNCTIONS.register("anoffcreativegeneratormakesnoenergy",
                () -> GeneratorGameTests::anOffCreativeGeneratorMakesNoEnergy);
        TEST_FUNCTIONS.register("aburninggeneratorpuffssmokeevery40ticks",
                () -> GeneratorGameTests::aBurningGeneratorPuffsSmokeEvery40Ticks);
        TEST_FUNCTIONS.register("anemptygeneratorpuffsnosmoke",
                () -> GeneratorGameTests::anEmptyGeneratorPuffsNoSmoke);
        TEST_FUNCTIONS.register("eachgeneratorstateplaysitsownsoundevent",
                () -> GeneratorGameTests::eachGeneratorStatePlaysItsOwnSoundEvent);
        TEST_FUNCTIONS.register("largegeneratorbaseloadsanf111save",
                () -> GeneratorGameTests::largeGeneratorBaseLoadsAnF111Save);
        TEST_FUNCTIONS.register("largegeneratorbasekeepsunknowncompoundkeys",
                () -> GeneratorGameTests::largeGeneratorBaseKeepsUnknownCompoundKeys);
        TEST_FUNCTIONS.register("largegeneratorbasesyncsthelititemtimesandnofuelstack",
                () -> GeneratorGameTests::largeGeneratorBaseSyncsTheLitItemTimesAndNoFuelStack);
        TEST_FUNCTIONS.register("largegeneratorbasesyncswhenthenextsameitemlights",
                () -> GeneratorGameTests::largeGeneratorBaseSyncsWhenTheNextSameItemLights);
        TEST_FUNCTIONS.register("largegeneratorbaseplaysitssoundsatitsblock",
                () -> GeneratorGameTests::largeGeneratorBasePlaysItsSoundsAtItsBlock);
        TEST_FUNCTIONS.register("largegeneratorbasefeedsanewcablewithin20ticks",
                () -> GeneratorGameTests::largeGeneratorBaseFeedsANewCableWithin20Ticks);
        TEST_FUNCTIONS.register("largegeneratorbasesavespastanunencodablefuelstack",
                () -> GeneratorGameTests::largeGeneratorBaseSavesPastAnUnencodableFuelStack);
        // The "screen open" flag and the Sequencer's door (F1.4 Task 5).
        TEST_FUNCTIONS.register("anopenmenusetstheflagandasecondplayerkeepsit",
                () -> MachineScreenFlagGameTests::anOpenMenuSetsTheFlagAndASecondPlayerKeepsIt);
        TEST_FUNCTIONS.register("theflagclearswhenthelastplayerleaves",
                () -> MachineScreenFlagGameTests::theFlagClearsWhenTheLastPlayerLeaves);
        TEST_FUNCTIONS.register("aremovedplayerclosestheflag",
                () -> MachineScreenFlagGameTests::aRemovedPlayerClosesTheFlag);
        TEST_FUNCTIONS.register("theflagsendsonesyncperchange",
                () -> MachineScreenFlagGameTests::theFlagSendsOneSyncPerChange);
        TEST_FUNCTIONS.register("areloadedmachinehasaclosedscreen",
                () -> MachineScreenFlagGameTests::aReloadedMachineHasAClosedScreen);
        TEST_FUNCTIONS.register("thedoorisopententicksafteraplayeropensthescreen",
                () -> SequencerDoorGameTests::theDoorIsOpenTenTicksAfterAPlayerOpensTheScreen);
        TEST_FUNCTIONS.register("acloseinthemiddlestartsfromthecurrentangle",
                () -> SequencerDoorGameTests::aCloseInTheMiddleStartsFromTheCurrentAngle);
        TEST_FUNCTIONS.register("anopensequencerisanimatedandanidleclosedoneisnot",
                () -> SequencerDoorGameTests::anOpenSequencerIsAnimatedAndAnIdleClosedOneIsNot);
        TEST_FUNCTIONS.register("aflipsendsitssyncatonce",
                () -> MachineScreenFlagGameTests::aFlipSendsItsSyncAtOnce);
        // The Sequencer's dye colour (F1.4 Task 8).
        TEST_FUNCTIONS.register("adyesetsthecolourandusesonedye",
                () -> SequencerDyeGameTests::aDyeSetsTheColourAndUsesOneDye);
        TEST_FUNCTIONS.register("thesamecolourusesnothing",
                () -> SequencerDyeGameTests::theSameColourUsesNothing);
        TEST_FUNCTIONS.register("acreativeplayerkeepsthedye",
                () -> SequencerDyeGameTests::aCreativePlayerKeepsTheDye);
        TEST_FUNCTIONS.register("thecoloursurvivesasaveandload",
                () -> SequencerDyeGameTests::theColourSurvivesASaveAndLoad);
        TEST_FUNCTIONS.register("thecolourisintheupdatetag",
                () -> SequencerDyeGameTests::theColourIsInTheUpdateTag);
        TEST_FUNCTIONS.register("ahalfbuiltsequencertakesnodye",
                () -> SequencerDyeGameTests::aHalfBuiltSequencerTakesNoDye);
        TEST_FUNCTIONS.register("alockedsequencertakesnodye",
                () -> SequencerDyeGameTests::aLockedSequencerTakesNoDye);
        TEST_FUNCTIONS.register("anadventureplayertakesnodye",
                () -> SequencerDyeGameTests::anAdventurePlayerTakesNoDye);
        TEST_FUNCTIONS.register("awetspongeclearsthesequencerscolourandstayswet",
                () -> SequencerDyeGameTests::aWetSpongeClearsTheSequencersColourAndStaysWet);
        TEST_FUNCTIONS.register("awetspongeonasequencerwithnocolouropensnoscreen",
                () -> SequencerDyeGameTests::aWetSpongeOnASequencerWithNoColourOpensNoScreen);
        TEST_FUNCTIONS.register("asequencersavedbeforethechangekeepsitscolour",
                () -> SequencerDyeGameTests::aSequencerSavedBeforeTheChangeKeepsItsColour);
        TEST_FUNCTIONS.register("thesequencerstillsavesitscolouratthesaveroot",
                () -> SequencerDyeGameTests::theSequencerStillSavesItsColourAtTheSaveRoot);
        TEST_FUNCTIONS.register("anadventureplayerwithaspongechangesnothing",
                () -> SequencerDyeGameTests::anAdventurePlayerWithASpongeChangesNothing);
        // The Sequencer's sound events (F1.4 Task 10).
        TEST_FUNCTIONS.register("eachsequencerstateplaysitsownevent",
                () -> SequencerSoundGameTests::eachSequencerStatePlaysItsOwnEvent);
        TEST_FUNCTIONS.register("aheldrunplaysthefinishedsoundonlywhenitends",
                () -> SequencerSoundGameTests::aHeldRunPlaysTheFinishedSoundOnlyWhenItEnds);
        TEST_FUNCTIONS.register("thedoorplaysitsownopenandcloseevents",
                () -> SequencerDoorGameTests::theDoorPlaysItsOwnOpenAndCloseEvents);
        // The core stat genes (F1.5 Task 6).
        TEST_FUNCTIONS.register("athirtypercentspeededitchangesthemovementspeedattribute",
                () -> GenomeGameTests::aThirtyPercentSpeedEditChangesTheMovementSpeedAttribute);
        TEST_FUNCTIONS.register("ahealtheditchangesmaximumhealth",
                () -> GenomeGameTests::aHealthEditChangesMaximumHealth);
        TEST_FUNCTIONS.register("asecondrebuildwithanunchangedstampwritesnothing",
                () -> GenomeGameTests::aSecondRebuildWithAnUnchangedStampWritesNothing);
        TEST_FUNCTIONS.register("anuneditedanimalkeepstodaysstatsandsize",
                () -> GenomeGameTests::anUneditedAnimalKeepsTodaysStatsAndSize);
        TEST_FUNCTIONS.register("areloadrebuildsonce", () -> GenomeGameTests::aReloadRebuildsOnce);
        TEST_FUNCTIONS.register("asizeeditscalestheanimal",
                () -> GenomeGameTests::aSizeEditScalesTheAnimal);
        // The need, behaviour, breeding and survival genes (F1.5 Task 7).
        TEST_FUNCTIONS.register("anenergyeditchangesthestaminamaximum",
                () -> GenomeGameTests::anEnergyEditChangesTheStaminaMaximum);
        TEST_FUNCTIONS.register("athirstdonorchangesthethirstfall",
                () -> GenomeGameTests::aThirstDonorChangesTheThirstFall);
        TEST_FUNCTIONS.register("astomachdonorchangesthehungerfall",
                () -> GenomeGameTests::aStomachDonorChangesTheHungerFall);
        TEST_FUNCTIONS.register("aherdsizeeditchangesthegroupcapacity",
                () -> GenomeGameTests::aHerdSizeEditChangesTheGroupCapacity);
        TEST_FUNCTIONS.register("aheateditcutsfiredamage",
                () -> GenomeGameTests::aHeatEditCutsFireDamage);
        TEST_FUNCTIONS.register("animmunityeditshortenspoison",
                () -> GenomeGameTests::anImmunityEditShortensPoison);
        TEST_FUNCTIONS.register("afertilityeditchangesthefertilityattribute",
                () -> GenomeGameTests::aFertilityEditChangesTheFertilityAttribute);
        TEST_FUNCTIONS.register("themaximumjumpeditclearsthelowpostandnotthehighpost",
                () -> GenomeGameTests::theMaximumJumpEditClearsTheLowPostAndNotTheHighPost);
        TEST_FUNCTIONS.register("alargespeciesgainsnojump",
                () -> GenomeGameTests::aLargeSpeciesGainsNoJump);
        TEST_FUNCTIONS.register("thehighestjumplandswithnofalldamage",
                () -> GenomeGameTests::theHighestJumpLandsWithNoFallDamage);
        TEST_FUNCTIONS.register("theaggressionintelligencetrustandoxygeneditsreachtheirattributes",
                () -> GenomeGameTests
                        ::theAggressionIntelligenceTrustAndOxygenEditsReachTheirAttributes);
        // The balance of intelligence, bird DNA and speed (F1.5b Task 10).
        TEST_FUNCTIONS.register("aspeededitkeepshealthandlowersstamina",
                () -> GenomeGameTests::aSpeedEditKeepsHealthAndLowersStamina);
        TEST_FUNCTIONS.register("theeggandtheanimalreadonevalue",
                () -> GenomeGameTests::theEggAndTheAnimalReadOneValue);
        TEST_FUNCTIONS.register("everychickenandparrotvariantcountsathalf",
                () -> GenomeGameTests::everyChickenAndParrotVariantCountsAtHalf);
        // The natural heal and the health regen gene (F1.5b Task 15, D922).
        TEST_FUNCTIONS.register("aregengenehealssooner",
                () -> HealingGameTests::aRegenGeneHealsSooner);
        TEST_FUNCTIONS.register("ananimalwithnoaistillheals",
                () -> HealingGameTests::anAnimalWithNoAiStillHeals);
        // The hatch roll (F1.5 Task 8).
        TEST_FUNCTIONS.register("twoeggsofonegenomehatchanimalswithdifferentvalues",
                () -> GenomeHatchGameTests::twoEggsOfOneGenomeHatchAnimalsWithDifferentValues);
        TEST_FUNCTIONS.register("ahighriskgenomehatchesariskbehaviourattheconfiguredchance",
                () -> GenomeHatchGameTests
                        ::aHighRiskGenomeHatchesARiskBehaviourAtTheConfiguredChance);
        TEST_FUNCTIONS.register("thedebugsticknamestheriskbehaviour",
                () -> GenomeHatchGameTests::theDebugStickNamesTheRiskBehaviour);
        TEST_FUNCTIONS.register("aneggitemcarriesnorolledvalue",
                () -> GenomeHatchGameTests::anEggItemCarriesNoRolledValue);
        // Task 8, fix round 1: a carnivore's pack size reader, and a bred young's own roll.
        TEST_FUNCTIONS.register("apacksizeeditchangesavelociraptorpackcapacity",
                () -> GenomeGameTests::aPackSizeEditChangesAVelociraptorPackCapacity);
        TEST_FUNCTIONS.register("abredyoungrollsitsownvalues",
                () -> GenomeHatchGameTests::aBredYoungRollsItsOwnValues);
        // The colour rules of the hatch (F1.5b Task 20).
        TEST_FUNCTIONS.register("alabclonehasnotwolayersofthesameshade",
                () -> GenomeHatchGameTests::aLabCloneHasNoTwoLayersOfTheSameShade);
        TEST_FUNCTIONS.register("abredyoungneverrunsthefamilydraw",
                () -> GenomeHatchGameTests::aBredYoungNeverRunsTheFamilyDraw);
        TEST_FUNCTIONS.register("abredyoungkeepstwocloseinheritedcolours",
                () -> GenomeHatchGameTests::aBredYoungKeepsTwoCloseInheritedColours);
        TEST_FUNCTIONS.register("ananimalsavedbeforeloadswithitscolours",
                () -> GenomeHatchGameTests::anAnimalSavedBeforeLoadsWithItsColours);
        // Placed eggs (F1.9).
        TEST_FUNCTIONS.register("usinganeggonatopfaceplacesoneeggandtakesoneitem",
                () -> PlacedEggGameTests::usingAnEggOnATopFacePlacesOneEggAndTakesOneItem);
        TEST_FUNCTIONS.register("aneggwithnogenomeisnotplacedandstaysinthehand",
                () -> PlacedEggGameTests::anEggWithNoGenomeIsNotPlacedAndStaysInTheHand);
        TEST_FUNCTIONS.register("aneggonafenceisnotplacedandstaysinthehand",
                () -> PlacedEggGameTests::anEggOnAFenceIsNotPlacedAndStaysInTheHand);
        TEST_FUNCTIONS.register("thehatchtimeistheplacingtimeplustwelvehundredticks",
                () -> PlacedEggGameTests::theHatchTimeIsThePlacingTimePlusTwelveHundredTicks);
        TEST_FUNCTIONS.register("aplacedegghatchesbyitselfatitshatchtickandnotthetickbefore",
                () -> PlacedEggGameTests
                        ::aPlacedEggHatchesByItselfAtItsHatchTickAndNotTheTickBefore);
        TEST_FUNCTIONS.register("apinnedegggivesonebabywithitspinneduuidandnoegg",
                () -> PlacedEggGameTests::aPinnedEggGivesOneBabyWithItsPinnedUuidAndNoEgg);
        TEST_FUNCTIONS.register("completehatchnowhatchesbeforethehatchtime",
                () -> PlacedEggGameTests::completeHatchNowHatchesBeforeTheHatchTime);
        TEST_FUNCTIONS.register("asecondcallafterahatchafailureabreakoraremovedbabyisignored",
                () -> PlacedEggGameTests
                        ::aSecondCallAfterAHatchAFailureABreakOrARemovedBabyIsIgnored);
        TEST_FUNCTIONS.register(
                "ablockedeggstaysandhatchesonehundredticksafterthespaceclearsnotatninetynine",
                () -> PlacedEggGameTests
                    ::aBlockedEggStaysAndHatchesOneHundredTicksAfterTheSpaceClearsNotAtNinetyNine);
        TEST_FUNCTIONS.register("abrachiosauruseggneedsitsrealhatchlingbox",
                () -> PlacedEggGameTests::aBrachiosaurusEggNeedsItsRealHatchlingBox);
        TEST_FUNCTIONS.register("arefusedaddkeepstheeggandtheretrygivesthesameanimal",
                () -> PlacedEggGameTests::aRefusedAddKeepsTheEggAndTheRetryGivesTheSameAnimal);
        TEST_FUNCTIONS.register("apushedeggatachunkbordergivesonebaby",
                () -> PlacedEggGameTests::aPushedEggAtAChunkBorderGivesOneBaby);
        TEST_FUNCTIONS.register("afailingeggturnsbrokencountsontheledgerandgivesnobaby",
                () -> PlacedEggGameTests::aFailingEggTurnsBrokenCountsOnTheLedgerAndGivesNoBaby);
        TEST_FUNCTIONS.register("abrokeneggneverhatches",
                () -> PlacedEggGameTests::aBrokenEggNeverHatches);
        TEST_FUNCTIONS.register("asavedeggloadedpastitshatchtimehatchesonitsfirsttick",
                () -> PlacedEggGameTests::aSavedEggLoadedPastItsHatchTimeHatchesOnItsFirstTick);
        TEST_FUNCTIONS.register("theeggkeepsitsstacktimesandbrokenflagacrosssaveandload",
                () -> PlacedEggGameTests::theEggKeepsItsStackTimesAndBrokenFlagAcrossSaveAndLoad);
        TEST_FUNCTIONS.register("aneggsavedwithoutitshatchtimewaitsafullhatchtime",
                () -> PlacedEggGameTests::anEggSavedWithoutItsHatchTimeWaitsAFullHatchTime);
        TEST_FUNCTIONS.register("aneggsavedwithabadgenomeisinertandgivesitsstackback",
                () -> PlacedEggGameTests::anEggSavedWithABadGenomeIsInertAndGivesItsStackBack);
        TEST_FUNCTIONS.register("adirectplayerhitremovesaneggwithnostack",
                () -> PlacedEggGameTests::aDirectPlayerHitRemovesAnEggWithNoStack);
        TEST_FUNCTIONS.register("adirectplayerhitgivestheeggbackinsurvivalandcreative",
                () -> PlacedEggGameTests::aDirectPlayerHitGivesTheEggBackInSurvivalAndCreative);
        TEST_FUNCTIONS.register("abrokenandreplacedegghatchestheeditedanimal",
                () -> PlacedEggGameTests::aBrokenAndReplacedEggHatchesTheEditedAnimal);
        TEST_FUNCTIONS.register("acreatureattackdestroystheeggwithnodropandnoledgerentry",
                () -> PlacedEggGameTests::aCreatureAttackDestroysTheEggWithNoDropAndNoLedgerEntry);
        TEST_FUNCTIONS.register("aplayersexplosiondestroystheeggwithnodrop",
                () -> PlacedEggGameTests::aPlayersExplosionDestroysTheEggWithNoDrop);
        TEST_FUNCTIONS.register("aplayerhitonabrokenegggivesonecrackedartificialegg",
                () -> PlacedEggGameTests::aPlayerHitOnABrokenEggGivesOneCrackedArtificialEgg);
        TEST_FUNCTIONS.register("awalkingdinosaurpushesaplacedegg",
                () -> PlacedEggGameTests::aWalkingDinosaurPushesAPlacedEgg);
        TEST_FUNCTIONS.register("ahatchaddsonetothedrivesledger",
                () -> PlacedEggGameTests::aHatchAddsOneToTheDrivesLedger);
        TEST_FUNCTIONS.register("twoeggsofonegenomehatchanimalswithdifferentstatsandequalgenes",
                () -> PlacedEggGameTests
                        ::twoEggsOfOneGenomeHatchAnimalsWithDifferentStatsAndEqualGenes);
        TEST_FUNCTIONS.register("placedeggisnobasespecies",
                () -> PlacedEggGameTests::placedEggIsNoBaseSpecies);
        TEST_FUNCTIONS.register("thelookstackisanincubatedeggwithitsmodelanddata",
                () -> PlacedEggGameTests::theLookStackIsAnIncubatedEggWithItsModelAndData);
        TEST_FUNCTIONS.register("theplacedeggfixturegivesonebabywithitsgenomeanditspinneduuidandnoegg",
                () -> SaveFixtureGameTests::thePlacedEggFixtureGivesOneBabyWithItsGenomeAndItsPinnedUuidAndNoEgg);
        TEST_FUNCTIONS.register("theblockedplacedeggfixturekeepsitseggandgivesnobaby",
                () -> SaveFixtureGameTests::theBlockedPlacedEggFixtureKeepsItsEggAndGivesNoBaby);
        TEST_FUNCTIONS.register("afterthehatchasaveandloadofeggandbabystillgivesonebabyandnoegg",
                () -> SaveFixtureGameTests::afterTheHatchASaveAndLoadOfEggAndBabyStillGivesOneBabyAndNoEgg);
        TEST_FUNCTIONS.register("theincubatormidturnfixtureloadswithitsslotsitsturntimeanditsangle",
                () -> SaveFixtureGameTests::theIncubatorMidTurnFixtureLoadsWithItsSlotsItsTurnTimeAndItsAngle);
        TEST_FUNCTIONS.register("thenoroomlinereachesaplayeratsevenblocksandnotatnine",
                () -> PlacedEggGameTests::theNoRoomLineReachesAPlayerAtSevenBlocksAndNotAtNine);
        TEST_FUNCTIONS.register("ablockedeggsendsthelineateachtryandnoneafterthehatch",
                () -> PlacedEggGameTests::aBlockedEggSendsTheLineAtEachTryAndNoneAfterTheHatch);
        TEST_FUNCTIONS.register("ahatchemitsonetraceandafailedorblockedeggnone",
                () -> PlacedEggGameTests::aHatchEmitsOneTraceAndAFailedOrBlockedEggNone);
        TEST_FUNCTIONS.register("ahatchleavesoneshellthatgoesafteritstime",
                () -> EggOpeningGameTests::aHatchLeavesOneShellThatGoesAfterItsTime);
        TEST_FUNCTIONS.register("afailedorblockedeggleavesnoshell",
                () -> EggOpeningGameTests::aFailedOrBlockedEggLeavesNoShell);
        TEST_FUNCTIONS.register("thebabystandsstillduringtheopeningandwalksafter",
                () -> EggOpeningGameTests::theBabyStandsStillDuringTheOpeningAndWalksAfter);
        TEST_FUNCTIONS.register("ashellisnotsavedandcannotbehit",
                () -> EggOpeningGameTests::aShellIsNotSavedAndCannotBeHit);
        TEST_FUNCTIONS.register("ababysavedduringtheopeningloadsasanormalbaby",
                () -> EggOpeningGameTests::aBabySavedDuringTheOpeningLoadsAsANormalBaby);
        TEST_FUNCTIONS.register("theplacedeggtheshellandthebabyshareoneheading",
                () -> EggOpeningGameTests::thePlacedEggTheShellAndTheBabyShareOneHeading);
        // The drive id and the hatch ledger (F1.5 Task 9).
        TEST_FUNCTIONS.register("ahatchreachesitsdrivethenexttimeitisinasequencer",
                () -> HatchLedgerGameTests::aHatchReachesItsDriveTheNextTimeItIsInASequencer);
        TEST_FUNCTIONS.register("adriveintheslotgetsanidonce",
                () -> HatchLedgerGameTests::aDriveInTheSlotGetsAnIdOnce);
        TEST_FUNCTIONS.register("agenomewithnodrivecountsnowhere",
                () -> HatchLedgerGameTests::aGenomeWithNoDriveCountsNowhere);
        TEST_FUNCTIONS.register("arunkeepsitsprogresswhenthedrivetakesitshatches",
                () -> HatchLedgerGameTests::aRunKeepsItsProgressWhenTheDriveTakesItsHatches);
        // The unedited Sequencer rig (F1.5 Task 22).
        TEST_FUNCTIONS.register("therigstillmakesatyrannosaurus",
                () -> GenomeGameTests::theRigStillMakesATyrannosaurus);
        // Right-click draws with an empty syringe (F1.2).
        TEST_FUNCTIONS.register("acowdrawgivesonesyringeofcowdna",
                () -> SyringeGameTests::aCowDrawGivesOneSyringeOfCowDna);
        TEST_FUNCTIONS.register("tendrawsintentickskillatenhpcow",
                () -> SyringeGameTests::tenDrawsInTenTicksKillATenHpCow);
        TEST_FUNCTIONS.register("adamageofzerohurtsnoanimal",
                () -> SyringeGameTests::aDamageOfZeroHurtsNoAnimal);
        TEST_FUNCTIONS.register("asyringeonanondonordoesnothing",
                () -> SyringeGameTests::aSyringeOnANonDonorDoesNothing);
        TEST_FUNCTIONS.register("atraderllamagivesllamadna",
                () -> SyringeGameTests::aTraderLlamaGivesLlamaDna);
        TEST_FUNCTIONS.register("twoparrotcoloursgivesyringesthatdonotstack",
                () -> SyringeGameTests::twoParrotColoursGiveSyringesThatDoNotStack);
        TEST_FUNCTIONS.register("acatdrawkeepsitsbreed",
                () -> SyringeGameTests::aCatDrawKeepsItsBreed);
        TEST_FUNCTIONS.register("aminecartanarmorstandandaplayergivenothing",
                () -> SyringeGameTests::aMinecartAnArmorStandAndAPlayerGiveNothing);
        TEST_FUNCTIONS.register("adinosaurgivesnothing",
                () -> SyringeGameTests::aDinosaurGivesNothing);
        TEST_FUNCTIONS.register("afullinventorydropsthefilledsyringe",
                () -> SyringeGameTests::aFullInventoryDropsTheFilledSyringe);
        TEST_FUNCTIONS.register("atropicalfishdrawkeepsitstwocolours",
                () -> SyringeGameTests::aTropicalFishDrawKeepsItsTwoColours);
        TEST_FUNCTIONS.register("achickeninlovegivesanembryosyringenamedchicken",
                () -> SyringeGameTests::aChickenInLoveGivesAnEmbryoSyringeNamedChicken);
        TEST_FUNCTIONS.register("aturtleinlovegivesanembryosyringenamedturtle",
                () -> SyringeGameTests::aTurtleInLoveGivesAnEmbryoSyringeNamedTurtle);
        TEST_FUNCTIONS.register("achickennotinlovegivesdna",
                () -> SyringeGameTests::aChickenNotInLoveGivesDna);
        TEST_FUNCTIONS.register("aparrotgivesdnaonly",
                () -> SyringeGameTests::aParrotGivesDnaOnly);
        TEST_FUNCTIONS.register("anembryodrawleavestheanimalinloveandunhurt",
                () -> SyringeGameTests::anEmbryoDrawLeavesTheAnimalInLoveAndUnhurt);
        TEST_FUNCTIONS.register("anembryodrawusesonesyringe",
                () -> SyringeGameTests::anEmbryoDrawUsesOneSyringe);
        TEST_FUNCTIONS.register("theeggprinterslotrefusesthebirdembryosyringe",
                () -> SyringeGameTests::theEggPrinterSlotRefusesTheBirdEmbryoSyringe);
        TEST_FUNCTIONS.register("asynthesissyringebecomesaneggwiththesamegenome",
                () -> EggPrinterSyringeGameTests::aSynthesisSyringeBecomesAnEggWithTheSameGenome);
        TEST_FUNCTIONS.register("thesyringeslotrefusesabirdembryoanemptysyringeandadnasyringebyhand",
                () -> EggPrinterSyringeGameTests
                        ::theSyringeSlotRefusesABirdEmbryoAnEmptySyringeAndADnaSyringeByHand);
        TEST_FUNCTIONS.register("ahopperputsinonlyadinoembryosyringe",
                () -> EggPrinterSyringeGameTests::aHopperPutsInOnlyADinoEmbryoSyringe);
        TEST_FUNCTIONS.register("astackofsyringeslosesoneperegg",
                () -> EggPrinterSyringeGameTests::aStackOfSyringesLosesOnePerEgg);
        TEST_FUNCTIONS.register("withnoroomfortheemptysyringetheprintwaits",
                () -> EggPrinterSyringeGameTests::withNoRoomForTheEmptySyringeThePrintWaits);
        TEST_FUNCTIONS.register("abirdsyringethatisintheslotneverprints",
                () -> EggPrinterSyringeGameTests::aBirdSyringeThatIsInTheSlotNeverPrints);
        TEST_FUNCTIONS.register("thedonorsurvivesasaveandload",
                () -> SyringeGameTests::theDonorSurvivesASaveAndLoad);
        TEST_FUNCTIONS.register("asyringedrawnfromacowaddsitsdnaandcomesbackempty",
                () -> SequencingGameTests::aSyringeDrawnFromACowAddsItsDnaAndComesBackEmpty);
        TEST_FUNCTIONS.register("adrawntropicalfishsyringerecordsitscolours",
                () -> SequencingGameTests::aDrawnTropicalFishSyringeRecordsItsColours);
        TEST_FUNCTIONS.register("anidlesequencerthatlosespowerplaysitspowerdownsound",
                () -> SequencerSoundGameTests::anIdleSequencerThatLosesPowerPlaysItsPowerDownSound);
        TEST_FUNCTIONS.register("ajobthatstopsforlackofpowerplaysthepowerdownsoundonce", () ->
                SequencerSoundGameTests::aJobThatStopsForLackOfPowerPlaysThePowerDownSoundOnce);
        TEST_FUNCTIONS.register("amachinewithoutscreensplaysnopowerdownwhenidle",
                () -> SequencerSoundGameTests::aMachineWithoutScreensPlaysNoPowerDownWhenIdle);
        TEST_FUNCTIONS.register("adarksequencerwithchargedoesnotreplaypowerdown",
                () -> SequencerSoundGameTests::aDarkSequencerWithChargeDoesNotReplayPowerDown);
        TEST_FUNCTIONS.register("apoweredsequencerwithheldprogressstaysanimated",
                () -> SequencerLookGameTests::aPoweredSequencerWithHeldProgressStaysAnimated);
        TEST_FUNCTIONS.register("anidlesequencerthatlosespowerisanimatedfortheturnoffthenshowstheunlitmodel",
                () -> SequencerLookGameTests::anIdleSequencerThatLosesPowerIsAnimatedForTheTurnOffThenShowsTheUnlitModel);
        TEST_FUNCTIONS.register("powerbackkeepsthesequenceranimatedforthepowerup",
                () -> SequencerLookGameTests::powerBackKeepsTheSequencerAnimatedForThePowerUp);
        TEST_FUNCTIONS.register("thepowerfliptimeisintheupdatetagandnotinthesave",
                () -> SequencerLookGameTests::thePowerFlipTimeIsInTheUpdateTagAndNotInTheSave);
        TEST_FUNCTIONS.register("asequencerwithheldprogresssendsnoupdatepertick",
                () -> SequencerLookGameTests::aSequencerWithHeldProgressSendsNoUpdatePerTick);
        TEST_FUNCTIONS.register("astoppedjobkeepsitsprogressinitsclock",
                () -> SequencerLookGameTests::aStoppedJobKeepsItsProgressInItsClock);
        TEST_FUNCTIONS.register("thewaterlevelisintheupdatetag",
                () -> ProcessorLookGameTests::theWaterLevelIsInTheUpdateTag);
        TEST_FUNCTIONS.register("thewaterlevelsyncsonlywhenitchanges",
                () -> ProcessorLookGameTests::theWaterLevelSyncsOnlyWhenItChanges);
        TEST_FUNCTIONS.register("aprocessorwithastilltanksendsnoupdatepertick",
                () -> ProcessorLookGameTests::aProcessorWithAStillTankSendsNoUpdatePerTick);
        TEST_FUNCTIONS.register("arunthatuseswaterlowersthesyncedlevel",
                () -> ProcessorLookGameTests::aRunThatUsesWaterLowersTheSyncedLevel);
        TEST_FUNCTIONS.register("thesavedwateramountisunchanged",
                () -> ProcessorLookGameTests::theSavedWaterAmountIsUnchanged);
        TEST_FUNCTIONS.register("theprocessorisdrawnbyitsrendereratidle",
                () -> ProcessorLookGameTests::theProcessorIsDrawnByItsRendererAtIdle);
        TEST_FUNCTIONS.register("afullfishentrytakesonlynewcolours",
                () -> SequencingGameTests::aFullFishEntryTakesOnlyNewColours);
        TEST_FUNCTIONS.register("loadingduringstallgracedoesnotreplaypowerdown",
                () -> SequencerSoundGameTests::loadingDuringStallGraceDoesNotReplayPowerDown);
        TEST_FUNCTIONS.register("aworkingsequencersyncsitspowerflipimmediately",
                () -> SequencerLookGameTests::aWorkingSequencerSyncsItsPowerFlipImmediately);
        TEST_FUNCTIONS.register("aprocessorsyncsitspowerflipimmediately",
                () -> SequencerLookGameTests::aProcessorSyncsItsPowerFlipImmediately);
        TEST_FUNCTIONS.register("everymoditemhasatooltipfamily",
                () -> TooltipGameTests::everyModItemHasATooltipFamily);
        TEST_FUNCTIONS.register("afamilyitemcarriesitstooltipstyle",
                () -> TooltipGameTests::aFamilyItemCarriesItsTooltipStyle);
        TEST_FUNCTIONS.register("therealincubatedandunincubateditemsshowtheirlines",
                () -> TooltipGameTests::theRealIncubatedAndUnincubatedItemsShowTheirLines);
        TEST_FUNCTIONS.register("thelookstackhasanameandnotooltipline",
                () -> TooltipGameTests::theLookStackHasANameAndNoTooltipLine);
        TEST_FUNCTIONS.register("theeggtabholdsonemaleandonefemaleeggofeachofthesixspecies",
                () -> TooltipGameTests::theEggTabHoldsOneMaleAndOneFemaleEggOfEachOfTheSixSpecies);
        TEST_FUNCTIONS.register("thednatabhasnoplacedeggtube",
                () -> TooltipGameTests::theDnaTabHasNoPlacedEggTube);
        TEST_FUNCTIONS.register("eachincubatorupgradeitemshowsitseffectline",
                () -> TooltipGameTests::eachIncubatorUpgradeItemShowsItsEffectLine);
        TEST_FUNCTIONS.register("aveinmovestoacaveatthefarsideofitschunk",
                () -> FossilGameTests::aVeinMovesToACaveAtTheFarSideOfItsChunk);
        TEST_FUNCTIONS.register("aveinwithnocaveinitschunkstaysburied",
                () -> FossilGameTests::aVeinWithNoCaveInItsChunkStaysBuried);
        TEST_FUNCTIONS.register("aveinignoresopenskystoneandtakesthecave",
                () -> FossilGameTests::aVeinIgnoresOpenSkyStoneAndTakesTheCave);
        TEST_FUNCTIONS.register("amovedveinkeepsitsblockcount",
                () -> FossilGameTests::aMovedVeinKeepsItsBlockCount);
        TEST_FUNCTIONS.register("amovedveinnevertakesitsownrolledplaces",
                () -> FossilGameTests::aMovedVeinNeverTakesItsOwnRolledPlaces);
        TEST_FUNCTIONS.register("aplacethespeciescannotuseisnevertaken",
                () -> FossilGameTests::aPlaceTheSpeciesCannotUseIsNeverTaken);
        TEST_FUNCTIONS.register("anamberveinmovestoacaveinitschunk",
                () -> FossilGameTests::anAmberVeinMovesToACaveInItsChunk);
        TEST_FUNCTIONS.register("anamberveinwithnocaveinitschunkstaysburied",
                () -> FossilGameTests::anAmberVeinWithNoCaveInItsChunkStaysBuried);
        TEST_FUNCTIONS.register("anamberveinignoresopenskystone",
                () -> FossilGameTests::anAmberVeinIgnoresOpenSkyStone);
        TEST_FUNCTIONS.register("amovedamberveinnevertakesitsownplaces",
                () -> FossilGameTests::aMovedAmberVeinNeverTakesItsOwnPlaces);
        TEST_FUNCTIONS.register("anamberplacewithnobiomegroupisnevertaken",
                () -> FossilGameTests::anAmberPlaceWithNoBiomeGroupIsNeverTaken);
        TEST_FUNCTIONS.register("anamberveinatthechancezeronevermoves",
                () -> FossilGameTests::anAmberVeinAtTheChanceZeroNeverMoves);
        // No ore in a structure (F1.5b Task 11).
        TEST_FUNCTIONS.register("nooreinadeserttempleoritschamber",
                () -> OreStructureGameTests::noOreInADesertTempleOrItsChamber);
        TEST_FUNCTIONS.register("nofossilinasandstonecolumnunderthepyramid",
                () -> OreStructureGameTests::noFossilInASandstoneColumnUnderThePyramid);
        TEST_FUNCTIONS.register("aveindoesnotmovetostructureair",
                () -> OreStructureGameTests::aVeinDoesNotMoveToStructureAir);
        TEST_FUNCTIONS.register("anunloadedneighbourcountsasastructure",
                () -> OreStructureGameTests::anUnloadedNeighbourCountsAsAStructure);
        TEST_FUNCTIONS.register("areferencetoastartthatisnotheldcountsasastructure",
                () -> OreStructureGameTests::aReferenceToAStartThatIsNotHeldCountsAsAStructure);
        TEST_FUNCTIONS.register("afossilatanunloadedborderreadsnoneighbour",
                () -> OreStructureGameTests::aFossilAtAnUnloadedBorderReadsNoNeighbour);
        TEST_FUNCTIONS.register("aveinatachunkborderischecked",
                () -> OreStructureGameTests::aVeinAtAChunkBorderIsChecked);
        TEST_FUNCTIONS.register("everyfossiloreandamberoreoccludes",
                () -> OreOcclusionGameTests::everyFossilOreAndAmberOreOccludes);
        TEST_FUNCTIONS.register("everyitemhasitsmodelandtexture",
                () -> ItemLookGameTests::everyItemHasItsModelAndTexture);
        TEST_FUNCTIONS.register("thelevelingsensorisinthecreativemenuafterthechips",
                () -> LevelingSensorGameTests::theLevelingSensorIsInTheCreativeMenuAfterTheChips);
        TEST_FUNCTIONS.register("thesensorisanupgradeofitsownkindattierone",
                () -> LevelingSensorGameTests::theSensorIsAnUpgradeOfItsOwnKindAtTierOne);
        TEST_FUNCTIONS.register("noitemisnamedartificialegg",
                () -> LevelingSensorGameTests::noItemIsNamedArtificialEgg);
        TEST_FUNCTIONS.register("thecrackedartificialeggisinthecreativemenu",
                () -> LevelingSensorGameTests::theCrackedArtificialEggIsInTheCreativeMenu);
        TEST_FUNCTIONS.register("asilverfishdrawgivessilverfishdna",
                () -> SyringeGameTests::aSilverfishDrawGivesSilverfishDna);
        TEST_FUNCTIONS.register("arightclickinstallsanetheritetank",
                () -> ProcessorGameTests::aRightClickInstallsANetheriteTank);
        TEST_FUNCTIONS.register("themaxupgradedprocessorholdsanetheritetank",
                () -> ProcessorGameTests::theMaxUpgradedProcessorHoldsANetheriteTank);
        TEST_FUNCTIONS.register("emptyingthefossilslotclearstheprogress",
                () -> ProcessorGameTests::emptyingTheFossilSlotClearsTheProgress);
        TEST_FUNCTIONS.register("takingonefossilofastackkeepstheprogress",
                () -> ProcessorGameTests::takingOneFossilOfAStackKeepsTheProgress);
        TEST_FUNCTIONS.register("anotherfossilclearstheprogress",
                () -> ProcessorGameTests::anotherFossilClearsTheProgress);
        TEST_FUNCTIONS.register("anemptyfossilslotraisesnoinputissue",
                () -> ProcessorGameTests::anEmptyFossilSlotRaisesNoInputIssue);
        TEST_FUNCTIONS.register("synthesiswithadriveneedsnosample",
                () -> SequencingGameTests::synthesisWithADriveNeedsNoSample);
        TEST_FUNCTIONS.register("synthesisthatlosesaninputsaysnoinputuntilitisback",
                () -> SequencerGameTests::synthesisThatLosesAnInputSaysNoInputUntilItIsBack);
        TEST_FUNCTIONS.register("theeggprintertakesonechipofastack",
                () -> MachineGameTests::theEggPrinterTakesOneChipOfAStack);
        TEST_FUNCTIONS.register("asecondchipofthesamekindstaysinthehand",
                () -> MachineGameTests::aSecondChipOfTheSameKindStaysInTheHand);
        TEST_FUNCTIONS.register("anotherchipgivestheoldoneback",
                () -> MachineGameTests::anotherChipGivesTheOldOneBack);
        TEST_FUNCTIONS.register("asecondlevelingsensorstaysinthehand",
                () -> MachineGameTests::aSecondLevelingSensorStaysInTheHand);
        TEST_FUNCTIONS.register("shiftclickmovesplantmatterintotheincubator",
                () -> MachineGameTests::shiftClickMovesPlantMatterIntoTheIncubator);
        TEST_FUNCTIONS.register("shiftclicktakesastackoutoftheincubator",
                () -> MachineGameTests::shiftClickTakesAStackOutOfTheIncubator);
        TEST_FUNCTIONS.register("thefossilslotissyncedforthescreen",
                () -> ProcessorLookGameTests::theFossilSlotIsSyncedForTheScreen);
        TEST_FUNCTIONS.register("acountchangemarksnosync",
                () -> ProcessorLookGameTests::aCountChangeMarksNoSync);
        TEST_FUNCTIONS.register("aloadedprocessorshowsitsfossil",
                () -> ProcessorLookGameTests::aLoadedProcessorShowsItsFossil);
        TEST_FUNCTIONS.register("thesyringetabholdsanembryosyringeofeachembryodonor",
                () -> SyringeGameTests::theSyringeTabHoldsAnEmbryoSyringeOfEachEmbryoDonor);
        // F1.6: the dinosaur-embryo syringe.
        TEST_FUNCTIONS.register("thesyringetabholdsonedinoembryosyringeperspecieswithacleangenome",
                () -> DinoEmbryoSyringeGameTests
                        ::theSyringeTabHoldsOneDinoEmbryoSyringePerSpeciesWithACleanGenome);
        TEST_FUNCTIONS.register("adinoembryosyringehasnoembryocomponentanditsspeciesname",
                () -> DinoEmbryoSyringeGameTests
                        ::aDinoEmbryoSyringeHasNoEmbryoComponentAndItsSpeciesName);
        TEST_FUNCTIONS.register("thetooltipshowsfullspeciesdonorseditsgenderandfailurechance",
                () -> DinoEmbryoSyringeGameTests
                        ::theTooltipShowsFullSpeciesDonorsEditsGenderAndFailureChance);
        TEST_FUNCTIONS.register("asyringewithabrokengenomehastheplainnameandnogenomelines",
                () -> DinoEmbryoSyringeGameTests
                        ::aSyringeWithABrokenGenomeHasThePlainNameAndNoGenomeLines);
        TEST_FUNCTIONS.register("anolderbirdsyringewithnodonorisstillabirdembryo",
                () -> DinoEmbryoSyringeGameTests::anOlderBirdSyringeWithNoDonorIsStillABirdEmbryo);
        TEST_FUNCTIONS.register("adinoembryosyringedrawsnosample",
                () -> DinoEmbryoSyringeGameTests::aDinoEmbryoSyringeDrawsNoSample);
        // F1.4d A9a: the variants of the animals that a syringe draws from.
        TEST_FUNCTIONS.register("awolfdrawrecordsitsvariant",
                () -> SyringeGameTests::aWolfDrawRecordsItsVariant);
        TEST_FUNCTIONS.register("acowdrawrecordsitsvariant",
                () -> SyringeGameTests::aCowDrawRecordsItsVariant);
        TEST_FUNCTIONS.register("apigdrawrecordsitsvariant",
                () -> SyringeGameTests::aPigDrawRecordsItsVariant);
        TEST_FUNCTIONS.register("achickendrawrecordsitsvariant",
                () -> SyringeGameTests::aChickenDrawRecordsItsVariant);
        TEST_FUNCTIONS.register("afrogdrawrecordsitsvariant",
                () -> SyringeGameTests::aFrogDrawRecordsItsVariant);
        TEST_FUNCTIONS.register("anaxolotldrawrecordsitsvariant",
                () -> SyringeGameTests::anAxolotlDrawRecordsItsVariant);
        TEST_FUNCTIONS.register("arabbitdrawrecordsitsvariant",
                () -> SyringeGameTests::aRabbitDrawRecordsItsVariant);
        TEST_FUNCTIONS.register("amooshroomdrawrecordsitsvariant",
                () -> SyringeGameTests::aMooshroomDrawRecordsItsVariant);
        TEST_FUNCTIONS.register("asheepdrawrecordsitsvariant",
                () -> SyringeGameTests::aSheepDrawRecordsItsVariant);
        TEST_FUNCTIONS.register("adyedsheepdrawrecordsnovariant",
                () -> SyringeGameTests::aDyedSheepDrawRecordsNoVariant);
        TEST_FUNCTIONS.register("ahorsedrawrecordsitsvariant",
                () -> SyringeGameTests::aHorseDrawRecordsItsVariant);
        TEST_FUNCTIONS.register("allamadrawrecordsitsvariant",
                () -> SyringeGameTests::aLlamaDrawRecordsItsVariant);
        TEST_FUNCTIONS.register("ahorsedrawrecordscoatandmarking",
                () -> SyringeGameTests::aHorseDrawRecordsCoatAndMarking);
        TEST_FUNCTIONS.register("allamawithacarpetandachestrecordsonlyitscoat",
                () -> SyringeGameTests::aLlamaWithACarpetAndAChestRecordsOnlyItsCoat);
        TEST_FUNCTIONS.register("adonkeywithachestrecordsnovariant",
                () -> SyringeGameTests::aDonkeyWithAChestRecordsNoVariant);
        TEST_FUNCTIONS.register("atraderllamadrawgivesallamasamplewithitscoat",
                () -> SyringeGameTests::aTraderLlamaDrawGivesALlamaSampleWithItsCoat);
        TEST_FUNCTIONS.register("aparrotandacatdrawkeeptheiroldvariantids",
                () -> SyringeGameTests::aParrotAndACatDrawKeepTheirOldVariantIds);
        TEST_FUNCTIONS.register("thetooltipnamesthevariantforaregistryidandforanenumid",
                () -> SyringeGameTests::theTooltipNamesTheVariantForARegistryIdAndForAnEnumId);
        TEST_FUNCTIONS.register("thevariantlistsmatchthegame",
                () -> AnimalVariantsGameTests::theVariantListsMatchTheGame);
        TEST_FUNCTIONS.register("ananimalwearsthevariantthatitisgiven",
                () -> AnimalVariantsGameTests::anAnimalWearsTheVariantThatItIsGiven);
        // F1.4d A9c: the creative samples of every variant.
        TEST_FUNCTIONS.register("anallvarianttubeissequencedontothedrive",
                () -> AllVariantTubeGameTests::anAllVariantTubeIsSequencedOntoTheDrive);
        TEST_FUNCTIONS.register("anallvarianttubestartsitsownrun",
                () -> AllVariantTubeGameTests::anAllVariantTubeStartsItsOwnRun);
        TEST_FUNCTIONS.register("thefishtubeisolatesthecolourgene",
                () -> AllVariantTubeGameTests::theFishTubeIsolatesTheColourGene);
        TEST_FUNCTIONS.register("thetesttubetabhasoneallvarianttubepervariantanimal",
                () -> AllVariantTubeGameTests::theTestTubeTabHasOneAllVariantTubePerVariantAnimal);
        TEST_FUNCTIONS.register("thesyringetabhasonesyringepervariantandhorsecoat",
                () -> AllVariantTubeGameTests::theSyringeTabHasOneSyringePerVariantAndHorseCoat);
        TEST_FUNCTIONS.register("eachpageslotmapstoitsmachineslot",
                () -> SequencerMenuGameTests::eachPageSlotMapsToItsMachineSlot);
        TEST_FUNCTIONS.register("thepartsgooninanyorderafterthebase",
                () -> EggPrinterGameTests::thePartsGoOnInAnyOrderAfterTheBase);
        TEST_FUNCTIONS.register("apartwithnobaseisnotplaced",
                () -> EggPrinterGameTests::aPartWithNoBaseIsNotPlaced);
        TEST_FUNCTIONS.register("anunfinishedprinteropensnoscreenandtakesnothingfromahopper",
                () -> EggPrinterGameTests::anUnfinishedPrinterOpensNoScreenAndTakesNothingFromAHopper);
        TEST_FUNCTIONS.register("thecreativepairplacesafullprinter",
                () -> EggPrinterGameTests::theCreativePairPlacesAFullPrinter);
        TEST_FUNCTIONS.register("asurvivalbreakdropsslotsupgradesgaugeandallfourpartsonce",
                () -> EggPrinterGameTests::aSurvivalBreakDropsSlotsUpgradesGaugeAndAllFourPartsOnce);
        TEST_FUNCTIONS.register("achipandasensorgoinbyhandandbyslot",
                () -> EggPrinterGameTests::aChipAndASensorGoInByHandAndBySlot);
        TEST_FUNCTIONS.register("thesensorandthechipsurviveareload",
                () -> EggPrinterGameTests::theSensorAndTheChipSurviveAReload);
        TEST_FUNCTIONS.register("thesameupgradeagainstaysinthehandandopenstheprocessorscreen",
                () -> EggPrinterGameTests::theSameUpgradeAgainStaysInTheHandAndOpensTheProcessorScreen);
        TEST_FUNCTIONS.register("theprinttimesareteneightsixandfourminutes",
                () -> EggPrinterGameTests::thePrintTimesAreTenEightSixAndFourMinutes);
        TEST_FUNCTIONS.register("thedevchipprintsintenticksononebuffer",
                () -> EggPrinterGameTests::theDevChipPrintsInTenTicksOnOneBuffer);
        TEST_FUNCTIONS.register("aprintmakestheeggofthesyringeandgivestheemptysyringeback",
                () -> EggPrinterGameTests::aPrintMakesTheEggOfTheSyringeAndGivesTheEmptySyringeBack);
        TEST_FUNCTIONS.register("thegaugetakesbonemealatonceandastackprintsfoureggs",
                () -> EggPrinterGameTests::theGaugeTakesBoneMealAtOnceAndAStackPrintsFourEggs);
        TEST_FUNCTIONS.register("aforcedfailuregivesacrackedeggandthesyringeandkeepsthebonemeal",
                () -> EggPrinterGameTests::aForcedFailureGivesACrackedEggAndTheSyringeAndKeepsTheBoneMeal);
        TEST_FUNCTIONS.register("withasensorthesamerollprintstheegg",
                () -> EggPrinterGameTests::withASensorTheSameRollPrintsTheEgg);
        TEST_FUNCTIONS.register("afterthequeuedrollsthelevelsrandomdecidesagain",
                () -> EggPrinterGameTests::afterTheQueuedRollsTheLevelsRandomDecidesAgain);
        TEST_FUNCTIONS.register("twohundredrealprintsbreakastheirrollssay",
                () -> EggPrinterGameTests::twoHundredRealPrintsBreakAsTheirRollsSay);
        TEST_FUNCTIONS.register("atthetickaprintendsthestateisdoneorfailedandtheneedleisoff",
                () -> EggPrinterGameTests::atTheTickAPrintEndsTheStateIsDoneOrFailedAndTheNeedleIsOff);
        TEST_FUNCTIONS.register("takingthesyringeoutsetstheprogresstozero",
                () -> EggPrinterGameTests::takingTheSyringeOutSetsTheProgressToZero);
        TEST_FUNCTIONS.register("anothersyringeinthesameticksetstheprogresstozero",
                () -> EggPrinterGameTests::anotherSyringeInTheSameTickSetsTheProgressToZero);
        TEST_FUNCTIONS.register("apickupwiththenextjobreadyletstheplatformriseintenticks",
                () -> EggPrinterGameTests::aPickupWithTheNextJobReadyLetsThePlatformRiseInTenTicks);
        TEST_FUNCTIONS.register("onesyringemoreofthesamekindkeepstheprogress",
                () -> EggPrinterGameTests::oneSyringeMoreOfTheSameKindKeepsTheProgress);
        TEST_FUNCTIONS.register("ahopperputsinonlybonemealandtherightsyringe",
                () -> EggPrinterGameTests::aHopperPutsInOnlyBoneMealAndTheRightSyringe);
        TEST_FUNCTIONS.register("theprinterpaysitskeyoneachprintingtick",
                () -> EggPrinterGameTests::thePrinterPaysItsKeyOnEachPrintingTick);
        TEST_FUNCTIONS.register("withnopowertheprintkeepsitsprogressandtheneedlestops",
                () -> EggPrinterGameTests::withNoPowerThePrintKeepsItsProgressAndTheNeedleStops);
        TEST_FUNCTIONS.register("thestatefollowsthepowerwithnoslotchange",
                () -> EggPrinterGameTests::theStateFollowsThePowerWithNoSlotChange);
        TEST_FUNCTIONS.register("eachstateofthetableshowsonarealmachine",
                () -> EggPrinterGameTests::eachStateOfTheTableShowsOnARealMachine);
        TEST_FUNCTIONS.register("anemptyprinterraisesnofault",
                () -> EggPrinterGameTests::anEmptyPrinterRaisesNoFault);
        TEST_FUNCTIONS.register("asyringewithnobonemealraisesnoinput",
                () -> EggPrinterGameTests::aSyringeWithNoBoneMealRaisesNoInput);
        TEST_FUNCTIONS.register("abrokeneggshowsprintfailedalsowithasyringewaiting",
                () -> EggPrinterGameTests::aBrokenEggShowsPrintFailedAlsoWithASyringeWaiting);
        TEST_FUNCTIONS.register("afailedprintthrowstheshellofitsspecies",
                () -> EggPrinterGameTests::aFailedPrintThrowsTheShellOfItsSpecies);
        TEST_FUNCTIONS.register("theupdatetagroundtripkeepseveryrenderedfield",
                () -> EggPrinterGameTests::theUpdateTagRoundTripKeepsEveryRenderedField);
        TEST_FUNCTIONS.register("apoweredidleprintershowsitslitidlemodel",
                () -> EggPrinterGameTests::aPoweredIdlePrinterShowsItsLitIdleModel);
        TEST_FUNCTIONS.register("aprinterwithnopowerisdarkandpuffssmoke",
                () -> EggPrinterGameTests::aPrinterWithNoPowerIsDarkAndPuffsSmoke);
        TEST_FUNCTIONS.register("theprinterplaysitspowerdownoneachpowerloss",
                () -> EggPrinterGameTests::thePrinterPlaysItsPowerDownOnEachPowerLoss);
        TEST_FUNCTIONS.register("apowerchangewhileaneggwaitsstillgetsitsticks",
                () -> EggPrinterGameTests::aPowerChangeWhileAnEggWaitsStillGetsItsTicks);
        TEST_FUNCTIONS.register("anidleprintersendsnosync",
                () -> EggPrinterGameTests::anIdlePrinterSendsNoSync);
        TEST_FUNCTIONS.register("aprintingprintersendsnosyncbetweenitsedges",
                () -> EggPrinterGameTests::aPrintingPrinterSendsNoSyncBetweenItsEdges);
        TEST_FUNCTIONS.register("awaitingeggholdstheposewithnotickwork",
                () -> EggPrinterGameTests::aWaitingEggHoldsThePoseWithNoTickWork);
        TEST_FUNCTIONS.register("ascreenthatstaysopenasksfornotick",
                () -> EggPrinterGameTests::aScreenThatStaysOpenAsksForNoTick);
        TEST_FUNCTIONS.register("aslotchangewithnosyringerestartsnothing",
                () -> EggPrinterGameTests::aSlotChangeWithNoSyringeRestartsNothing);
        TEST_FUNCTIONS.register("eachprinterstateplaysitsownsoundevent",
                () -> EggPrinterGameTests::eachPrinterStatePlaysItsOwnSoundEvent);
        TEST_FUNCTIONS.register("areloadedprinterwithawaitingeggplaysnolidsound",
                () -> EggPrinterGameTests::aReloadedPrinterWithAWaitingEggPlaysNoLidSound);
        TEST_FUNCTIONS.register("areloadedprintplaysnostartsound",
                () -> EggPrinterGameTests::aReloadedPrintPlaysNoStartSound);
        TEST_FUNCTIONS.register("thelidstatefollowsthescreenandtheegg",
                () -> EggPrinterGameTests::theLidStateFollowsTheScreenAndTheEgg);
        TEST_FUNCTIONS.register("theplatformstaysdownforaneggandforacrackedegg",
                () -> EggPrinterGameTests::thePlatformStaysDownForAnEggAndForACrackedEgg);
        TEST_FUNCTIONS.register("atakeneggletstheplatformrisefromwhereitis",
                () -> EggPrinterGameTests::aTakenEggLetsThePlatformRiseFromWhereItIs);
        TEST_FUNCTIONS.register("aflipinamovingblendkeepsitsvalue",
                () -> EggPrinterGameTests::aFlipInAMovingBlendKeepsItsValue);
        TEST_FUNCTIONS.register("anunfinishedprintershowsnoghost",
                () -> EggPrinterGameTests::anUnfinishedPrinterShowsNoGhost);
        TEST_FUNCTIONS.register("apausedprintcomesbackpausedafterareload",
                () -> EggPrinterGameTests::aPausedPrintComesBackPausedAfterAReload);
        TEST_FUNCTIONS.register("apoweredprintgoesonafterareload",
                () -> EggPrinterGameTests::aPoweredPrintGoesOnAfterAReload);
        TEST_FUNCTIONS.register("twoclientcopiesgivethesameframesatthirtyand144framespersecond",
                () -> EggPrinterGameTests::twoClientCopiesGiveTheSameFramesAtThirtyAnd144FramesPerSecond);
        TEST_FUNCTIONS.register("adyeonthelidwindowcoloursonlytheglass",
                () -> EggPrinterGameTests::aDyeOnTheLidWindowColoursOnlyTheGlass);
        TEST_FUNCTIONS.register("adyeontheshellcoloursonlythebody",
                () -> EggPrinterGameTests::aDyeOnTheShellColoursOnlyTheBody);
        TEST_FUNCTIONS.register("bothcolourssurviveareload",
                () -> EggPrinterGameTests::bothColoursSurviveAReload);
        TEST_FUNCTIONS.register("awetspongeclearstheglassandleavesthebody",
                () -> EggPrinterGameTests::aWetSpongeClearsTheGlassAndLeavesTheBody);
        TEST_FUNCTIONS.register("awetspongeclearsthebodyandleavestheglass",
                () -> EggPrinterGameTests::aWetSpongeClearsTheBodyAndLeavesTheGlass);
        TEST_FUNCTIONS.register("adyeontheopenlidstillcountstheclosedwindow",
                () -> EggPrinterGameTests::aDyeOnTheOpenLidStillCountsTheClosedWindow);
        TEST_FUNCTIONS.register("adyeneveropenstheprinterscreen",
                () -> EggPrinterGameTests::aDyeNeverOpensThePrinterScreen);
        TEST_FUNCTIONS.register("theprinterscreencloseswhentheprinterisbrokenorfaraway",
                () -> EggPrinterGameTests::thePrinterScreenClosesWhenThePrinterIsBrokenOrFarAway);
        TEST_FUNCTIONS.register("themenusendsthegaugethestateandtheuse",
                () -> EggPrinterGameTests::theMenuSendsTheGaugeTheStateAndTheUse);
        TEST_FUNCTIONS.register("araisedbonemealcostatthelasttickusesnothing",
                () -> EggPrinterGameTests::aRaisedBoneMealCostAtTheLastTickUsesNothing);
        TEST_FUNCTIONS.register("araisedbonemealcostinmidprintkeepstheprogress",
                () -> EggPrinterGameTests::aRaisedBoneMealCostInMidPrintKeepsTheProgress);
        TEST_FUNCTIONS.register("anidleprinterislitbyitsownbasedraw",
                () -> EggPrinterGameTests::anIdlePrinterIsLitByItsOwnBaseDraw);
        TEST_FUNCTIONS.register("afullhopperunderawaitingeggsendsnosync",
                () -> EggPrinterGameTests::aFullHopperUnderAWaitingEggSendsNoSync);
        // F1.5 final review F12: the hatch starts stamina at the edited maximum.
        TEST_FUNCTIONS.register("ahatchlingstartswithfullstaminaatitseditedmaximum",
                () -> GenomeHatchGameTests::aHatchlingStartsWithFullStaminaAtItsEditedMaximum);
        // F1.4d A14: new DNA never makes the stored pick sure, only the player's click.
        TEST_FUNCTIONS.register("astoredpickturnssureonlybyaclickateightypercent",
                () -> GenomeHatchGameTests::aStoredPickTurnsSureOnlyByAClickAtEightyPercent);
        // F1.4d B4: full edit slots keep the stored pick unsure.
        TEST_FUNCTIONS.register(
                "astoredpickstaysunsureateightypercentwhiletwogeneeditsfilltheslots",
                () -> GenomeHatchGameTests
                        ::aStoredPickStaysUnsureAtEightyPercentWhileTwoGeneEditsFillTheSlots);
    }

    private GameTestInit() {
    }

    /** Hands the test functions to the loader's registry; {@code ProjectNublar.init()} calls it. */
    public static void loadClass() {
        TEST_FUNCTIONS.register();
    }
}
