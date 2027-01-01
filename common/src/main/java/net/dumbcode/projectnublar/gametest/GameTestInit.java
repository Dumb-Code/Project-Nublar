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
import net.dumbcode.projectnublar.gametest.machine.MachineAwayGameTests;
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
import net.dumbcode.projectnublar.gametest.machine.ServerConfigTestEnvironment;
import net.dumbcode.projectnublar.gametest.machine.SynthesisRunGameTests;
import net.dumbcode.projectnublar.gametest.machine.TestMachineInit;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;

import java.util.function.Consumer;
import net.dumbcode.projectnublar.gametest.machine.DyedItemGameTests;
import net.dumbcode.projectnublar.gametest.machine.DyedLookGameTests;
import net.dumbcode.projectnublar.gametest.machine.LabSpeedGameTests;
import net.dumbcode.projectnublar.gametest.machine.MachineClickGameTests;
import net.dumbcode.projectnublar.gametest.machine.MachineDropGameTests;
import net.dumbcode.projectnublar.gametest.machine.MachineKitGameTests;
import net.dumbcode.projectnublar.gametest.machine.SolidBlockGameTests;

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

    private static final String PATH_BUDGET_KEY = "ai.path_budget_per_tick";
    /** The path searches of all dinosaurs of one level in one tick on the GameTest server. */
    private static final String TEST_PATH_BUDGET = "1000";

    private static final String SLEEP_OFFSET_KEY = "sleep.offset_max_ticks";
    /** Every dinosaur of the GameTest server sleeps by the clock itself. */
    private static final String TEST_SLEEP_OFFSET = "0";

    /** The mod's test functions, one per GameTest body. */
    public static final DeferredRegister<Consumer<GameTestHelper>> TEST_FUNCTIONS =
            DeferredRegister.create(Constants.MODID, Registries.TEST_FUNCTION);

    static {
        TEST_FUNCTIONS.register("scalefollowsgrowthstage",
                () -> GrowthGameTests::scaleFollowsGrowthStage);
        TEST_FUNCTIONS.register("summoneddinosaurtakesspeciesstats",
                () -> HealingGameTests::summonedDinosaurTakesSpeciesStats);
        TEST_FUNCTIONS.register("specieschangereachesalivinganimal",
                () -> HealingGameTests::speciesChangeReachesALivingAnimal);
        TEST_FUNCTIONS.register("aspecieswithnorecordusesthefallback",
                () -> HealingGameTests::aSpeciesWithNoRecordUsesTheFallback);
        TEST_FUNCTIONS.register("spawneggdinosaurstartsatfullhealth",
                () -> HealingGameTests::spawnEggDinosaurStartsAtFullHealth);
        TEST_FUNCTIONS.register("loadeddinosaurkeepsitssavedhealth",
                () -> HealingGameTests::loadedDinosaurKeepsItsSavedHealth);
        TEST_FUNCTIONS.register("summoneddinosaurlivespastdawn",
                () -> DinosaurNeedGameTests::summonedDinosaurLivesPastDawn);
        TEST_FUNCTIONS.register("summoneddinosaurlivespastdawnafteralateclock",
                () -> DinosaurNeedGameTests::summonedDinosaurLivesPastDawnAfterALateClock);
        TEST_FUNCTIONS.register("killedbeforeitsfirsttickstaysdead",
                () -> HealingGameTests::killedBeforeItsFirstTickStaysDead);
        TEST_FUNCTIONS.register("eatstopswithoutadiet",
                () -> DinosaurNeedGameTests::eatStopsWithoutADiet);
        TEST_FUNCTIONS.register("eatleavesfoodoutsideitsdiet",
                () -> DinosaurNeedGameTests::eatLeavesFoodOutsideItsDiet);
        TEST_FUNCTIONS.register("daycountsurvivessaveandload",
                () -> DinosaurSaveGameTests::dayCountSurvivesSaveAndLoad);
        TEST_FUNCTIONS.register("starveddinosaurstaysdeadaftersaveandload",
                () -> DinosaurSaveGameTests::starvedDinosaurStaysDeadAfterSaveAndLoad);
        TEST_FUNCTIONS.register("needtimessurvivesaveandload",
                () -> DinosaurSaveGameTests::needTimesSurviveSaveAndLoad);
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
        // F1.15 D10b: an empty bar costs health in steps.
        TEST_FUNCTIONS.register("noanimaldieswithfoodinitsbar",
                () -> DinosaurNeedGameTests::noAnimalDiesWithFoodInItsBar);
        TEST_FUNCTIONS.register("olddaycountsareignored",
                () -> DinosaurNeedGameTests::oldDayCountsAreIgnored);
        TEST_FUNCTIONS.register("thirstyfollowsthebar",
                () -> DinosaurNeedGameTests::thirstyFollowsTheBar);
        TEST_FUNCTIONS.register("hungercostsonehealtheacheightyticks",
                () -> DinosaurNeedGameTests::hungerCostsOneHealthEachEightyTicks);
        TEST_FUNCTIONS.register("thirstcostsoneeachfortyticks",
                () -> DinosaurNeedGameTests::thirstCostsOneEachFortyTicks);
        TEST_FUNCTIONS.register("bothemptybarscostboth",
                () -> DinosaurNeedGameTests::bothEmptyBarsCostBoth);
        TEST_FUNCTIONS.register("howlongastarvinganimallives",
                () -> DinosaurNeedGameTests::howLongAStarvingAnimalLives);
        TEST_FUNCTIONS.register("foodbeforetheendsavesit",
                () -> DinosaurNeedGameTests::foodBeforeTheEndSavesIt);
        TEST_FUNCTIONS.register("astarvinganimaldiesoncewithonemessage",
                () -> DinosaurNeedGameTests::aStarvingAnimalDiesOnceWithOneMessage);
        TEST_FUNCTIONS.register("astarvinganimaldrinksandeatsuntilitisfull",
                () -> DinosaurNeedGameTests::aStarvingAnimalDrinksAndEatsUntilItIsFull);
        TEST_FUNCTIONS.register("latedinosaurgetsnoearlierneedticks",
                () -> DinosaurNeedGameTests::lateDinosaurGetsNoEarlierNeedTicks);
        TEST_FUNCTIONS.register("anewanimaltakesnostepinitsfirsttick",
                () -> DinosaurNeedGameTests::aNewAnimalTakesNoStepInItsFirstTick);
        TEST_FUNCTIONS.register("dinosauraliveatdawngetseveryneedtick",
                () -> DinosaurNeedGameTests::dinosaurAliveAtDawnGetsEveryNeedTick);
        TEST_FUNCTIONS.register("severaldueneedtimesgiveonestep",
                () -> DinosaurNeedGameTests::severalDueNeedTimesGiveOneStep);
        TEST_FUNCTIONS.register("ahatchlingthatmisseditsthirsttimeslives",
                () -> DinosaurNeedGameTests::aHatchlingThatMissedItsThirstTimesLives);
        TEST_FUNCTIONS.register("deaddinosaurgetsnodueneedtick",
                () -> DinosaurNeedGameTests::deadDinosaurGetsNoDueNeedTick);
        TEST_FUNCTIONS.register("foodsourcetagsholdtheiranimals",
                () -> DinosaurNeedGameTests::foodSourceTagsHoldTheirAnimals);
        TEST_FUNCTIONS.register("thirstydinosaurstaysthirstyaftersaveandload",
                () -> DinosaurSaveGameTests::thirstyDinosaurStaysThirstyAfterSaveAndLoad);
        TEST_FUNCTIONS.register("everywayofspawningstartsfull",
                () -> DinosaurNeedGameTests::everyWayOfSpawningStartsFull);
        TEST_FUNCTIONS.register("fedfromatenthitfillstoitsmaximumandnotabove",
                () -> DinosaurNeedGameTests::fedFromATenthItFillsToItsMaximumAndNotAbove);
        TEST_FUNCTIONS.register("sipandgrazecountnomealandnodrink",
                () -> DinosaurNeedGameTests::sipAndGrazeCountNoMealAndNoDrink);
        TEST_FUNCTIONS.register("anemptybardoesnotkillatthenextstep",
                () -> DinosaurNeedGameTests::anEmptyBarDoesNotKillAtTheNextStep);
        TEST_FUNCTIONS.register("alivinganimalkeepsitsshareofanewmaximum",
                () -> DinosaurNeedGameTests::aLivingAnimalKeepsItsShareOfANewMaximum);
        TEST_FUNCTIONS.register("asavebeforethefirsttickkeepsfullbars",
                () -> DinosaurSaveGameTests::aSaveBeforeTheFirstTickKeepsFullBars);
        TEST_FUNCTIONS.register("anoldsavekeepsitsshare",
                () -> DinosaurSaveGameTests::anOldSaveKeepsItsShare);
        TEST_FUNCTIONS.register("asaveoftodayroundtrips",
                () -> DinosaurSaveGameTests::aSaveOfTodayRoundTrips);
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
        TEST_FUNCTIONS.register("aparasaurolophusdoesnotdrinkwherewaterturnedtolava",
                () -> DrinkGameTests::aParasaurolophusDoesNotDrinkWhereWaterTurnedToLava);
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
        TEST_FUNCTIONS.register("aparasaurolophusneverpickslavaasadrinkspot",
                () -> DrinkGameTests::aParasaurolophusNeverPicksLavaAsADrinkSpot);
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
        TEST_FUNCTIONS.register("aparasaurolophusstopsitsdrinkwhenthewaterturnstolava",
                () -> DrinkGameTests::aParasaurolophusStopsItsDrinkWhenTheWaterTurnsToLava);
        TEST_FUNCTIONS.register("everybiomegroupholdsabiome",
                () -> FossilGameTests::everyBiomeGroupHoldsABiome);
        TEST_FUNCTIONS.register("vanillabiomesresolvetothespecgroups",
                () -> FossilGameTests::vanillaBiomesResolveToTheSpecGroups);
        TEST_FUNCTIONS.register(
                "thedebugsticknamestheskinsetthecopiesandthelook",
                () -> GenomeHatchGameTests::theDebugStickNamesTheSkinSetTheCopiesAndTheLook);
        TEST_FUNCTIONS.register("thefivepigmenttagsholdtheirvanillabiomes",
                () -> FossilGameTests::theFivePigmentTagsHoldTheirVanillaBiomes);
        TEST_FUNCTIONS.register(
                "aminedlushcavesfossilandamberremembertheirbiomeandamovedoredoesnot",
                () -> FossilGameTests
                        ::aMinedLushCavesFossilAndAmberRememberTheirBiomeAndAMovedOreDoesNot);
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
        TEST_FUNCTIONS.register("therefusedclickandthehoverboxnamethesamepart",
                () -> MachineFrameworkGameTests::theRefusedClickAndTheHoverBoxNameTheSamePart);
        TEST_FUNCTIONS.register("ablockedplacementnamesnopart",
                () -> MachineFrameworkGameTests::aBlockedPlacementNamesNoPart);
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
        TEST_FUNCTIONS.register("theincubatoranswersbywhatliesintheplace",
                () -> IncubatorGameTests::theIncubatorAnswersByWhatLiesInThePlace);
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
        TEST_FUNCTIONS.register("areadycreativeeggisstillplain",
                () -> IncubatorLidAndSaveGameTests::aReadyCreativeEggIsStillPlain);
        TEST_FUNCTIONS.register("adeadcreativeeggisstillplain",
                () -> IncubatorLidAndSaveGameTests::aDeadCreativeEggIsStillPlain);
        TEST_FUNCTIONS.register("twoclientcopiesofoneincubatorgivethesamearmandlidatthirtyand144framespersecond",
                () -> IncubatorLidAndSaveGameTests::twoClientCopiesOfOneIncubatorGiveTheSameArmAndLidAtThirtyAnd144FramesPerSecond);
        // F1.15 E7: the faces and the directions of the eggs on the bed.
        TEST_FUNCTIONS.register("anewegggetsaquarterturnspin",
                () -> IncubatorArmGameTests::aNewEggGetsAQuarterTurnSpin);
        TEST_FUNCTIONS.register("aturnchangesthedirectionandtheface",
                () -> IncubatorArmGameTests::aTurnChangesTheDirectionAndTheFace);
        TEST_FUNCTIONS.register("afullbedturnsinplaceandstillchangestheface",
                () -> IncubatorArmGameTests::aFullBedTurnsInPlaceAndStillChangesTheFace);
        TEST_FUNCTIONS.register("noeggisplacedonthetargetofaturn",
                () -> IncubatorArmGameTests::noEggIsPlacedOnTheTargetOfATurn);
        TEST_FUNCTIONS.register("noeggisplacedintothepathofaturn",
                () -> IncubatorArmGameTests::noEggIsPlacedIntoThePathOfATurn);
        TEST_FUNCTIONS.register("aneggthatgetsreadyinmidturnsettlesataspotthatfits",
                () -> IncubatorArmGameTests::anEggThatGetsReadyInMidTurnSettlesAtASpotThatFits);
        TEST_FUNCTIONS.register("twoincubatorswiththesamequeuedrollsturnalike",
                () -> IncubatorArmGameTests::twoIncubatorsWithTheSameQueuedRollsTurnAlike);
        TEST_FUNCTIONS.register("aloadinmidturngivesthesamepose",
                () -> IncubatorLidAndSaveGameTests::aLoadInMidTurnGivesTheSamePose);
        TEST_FUNCTIONS.register("theupdatetaginmidturngivesthesamepose",
                () -> IncubatorLidAndSaveGameTests::theUpdateTagInMidTurnGivesTheSamePose);
        // F1.15 L2a: a machine keeps a clock and can wait.
        TEST_FUNCTIONS.register("didtickissetonlybyatick",
                () -> MachineAwayGameTests::didTickIsSetOnlyByATick);
        TEST_FUNCTIONS.register("asavereadintoaplacedmachinebringsnoclock",
                () -> MachineAwayGameTests::aSaveReadIntoAPlacedMachineBringsNoClock);
        TEST_FUNCTIONS.register("asavewithnoclockstayswithnoclock",
                () -> MachineAwayGameTests::aSaveWithNoClockStaysWithNoClock);
        TEST_FUNCTIONS.register("theupdatetagholdsnoclock",
                () -> MachineAwayGameTests::theUpdateTagHoldsNoClock);
        TEST_FUNCTIONS.register("aheldmachinedoesnoworkandkeepsitscharge",
                () -> MachineAwayGameTests::aHeldMachineDoesNoWorkAndKeepsItsCharge);
        TEST_FUNCTIONS.register("aheldincubatorcountsnostall",
                () -> MachineAwayGameTests::aHeldIncubatorCountsNoStall);
        TEST_FUNCTIONS.register("aclockthatisraisedmovesthearmwithit",
                () -> MachineAwayGameTests::aClockThatIsRaisedMovesTheArmWithIt);
        TEST_FUNCTIONS.register("asaverightafterafillkeepsthedarkcount",
                () -> MachineAwayGameTests::aSaveRightAfterAFillKeepsTheDarkCount);
        TEST_FUNCTIONS.register("asavebeforethestopkeepstheunpaidticks",
                () -> MachineAwayGameTests::aSaveBeforeTheStopKeepsTheUnpaidTicks);
        // F1.15 L2b: a machine replays the ticks of its wait in silence.
        TEST_FUNCTIONS.register("aneggtakeninthewaitsendsthearmbackfromwhereitstood",
                () -> MachineAwayGameTests::anEggTakenInTheWaitSendsTheArmBackFromWhereItStood);
        TEST_FUNCTIONS.register("awaitdropsthesmokethatwasstilltocome",
                () -> MachineAwayGameTests::aWaitDropsTheSmokeThatWasStillToCome);
        TEST_FUNCTIONS.register("replayedticksequalliveticks",
                () -> MachineAwayGameTests::replayedTicksEqualLiveTicks);
        TEST_FUNCTIONS.register("astalledeggdiesinareplayasinalivelab",
                () -> MachineAwayGameTests::aStalledEggDiesInAReplayAsInALiveLab);
        TEST_FUNCTIONS.register("areplayissilent",
                () -> MachineAwayGameTests::aReplayIsSilent);
        TEST_FUNCTIONS.register("areplayplaysnoarmsound",
                () -> MachineAwayGameTests::aReplayPlaysNoArmSound);
        TEST_FUNCTIONS.register("afailedprintinareplaybreakstheegginsilence",
                () -> MachineAwayGameTests::aFailedPrintInAReplayBreaksTheEggInSilence);
        TEST_FUNCTIONS.register("areplaytakesnohatchnews",
                () -> HatchLedgerGameTests::aReplayTakesNoHatchNews);
        TEST_FUNCTIONS.register("asynthesisthatendsinareplayswitchesoff",
                () -> MachineAwayGameTests::aSynthesisThatEndsInAReplaySwitchesOff);
        TEST_FUNCTIONS.register("amachinefedfromoutsidedoesnothinginareplay",
                () -> MachineAwayGameTests::aMachineFedFromOutsideDoesNothingInAReplay);
        TEST_FUNCTIONS.register("amachineatrestsaysso",
                () -> MachineAwayGameTests::aMachineAtRestSaysSo);
        TEST_FUNCTIONS.register("areplaystillseesachangedprintercost",
                () -> MachineAwayGameTests::aReplayStillSeesAChangedPrinterCost);
        TEST_FUNCTIONS.register("amachinewithamissingcellchunkisnotready",
                () -> MachineAwayGameTests::aMachineWithAMissingCellChunkIsNotReady);
        // F1.15 L2c: what a client sees of the wait and of the replay.
        TEST_FUNCTIONS.register("thewaitstopsthebaroftheclient",
                () -> MachineAwayGameTests::theWaitStopsTheBarOfTheClient);
        TEST_FUNCTIONS.register("aslotchangeinthewaitstillshows",
                () -> MachineAwayGameTests::aSlotChangeInTheWaitStillShows);
        TEST_FUNCTIONS.register("aloadedmachineshowsitsjobinthewait",
                () -> MachineAwayGameTests::aLoadedMachineShowsItsJobInTheWait);
        TEST_FUNCTIONS.register("aheldincubatorholdsitsarmandlid",
                () -> MachineAwayGameTests::aHeldIncubatorHoldsItsArmAndLid);
        TEST_FUNCTIONS.register("anopenscreengetsnoburstafterareplay",
                () -> MachineAwayGameTests::anOpenScreenGetsNoBurstAfterAReplay);
        TEST_FUNCTIONS.register("anopenscreenmovesthelidsandthedoorinthewait",
                () -> MachineAwayGameTests::anOpenScreenMovesTheLidsAndTheDoorInTheWait);
        // The Incubator's sounds, and its arm in a copy (F1.8 Task 14).
        TEST_FUNCTIONS.register("eachincubatorstateplaysitsownsoundevent",
                () -> IncubatorGameTests::eachIncubatorStatePlaysItsOwnSoundEvent);
        TEST_FUNCTIONS.register("eachmoveoftheincubatorarmisheardonce",
                () -> IncubatorGameTests::eachMoveOfTheIncubatorArmIsHeardOnce);
        TEST_FUNCTIONS.register("eachphasesoundsonceatitsfirsttick",
                () -> IncubatorArmGameTests::eachPhaseSoundsOnceAtItsFirstTick);
        TEST_FUNCTIONS.register("aturnthatstartswiththelidupplaysnopastsound",
                () -> IncubatorArmGameTests::aTurnThatStartsWithTheLidUpPlaysNoPastSound);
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
        TEST_FUNCTIONS.register("advancedgeneratorbaseloadsanf111save",
                () -> GeneratorGameTests::advancedGeneratorBaseLoadsAnF111Save);
        TEST_FUNCTIONS.register("advancedgeneratorbasekeepsunknowncompoundkeys",
                () -> GeneratorGameTests::advancedGeneratorBaseKeepsUnknownCompoundKeys);
        TEST_FUNCTIONS.register("advancedgeneratorbasesyncsthelititemtimesandnofuelstack",
                () -> GeneratorGameTests::advancedGeneratorBaseSyncsTheLitItemTimesAndNoFuelStack);
        TEST_FUNCTIONS.register("advancedgeneratorbasesyncswhenthenextsameitemlights",
                () -> GeneratorGameTests::advancedGeneratorBaseSyncsWhenTheNextSameItemLights);
        TEST_FUNCTIONS.register("advancedgeneratorbaseplaysitssoundsatitsblock",
                () -> GeneratorGameTests::advancedGeneratorBasePlaysItsSoundsAtItsBlock);
        TEST_FUNCTIONS.register("advancedgeneratorbasefeedsanewcablewithin20ticks",
                () -> GeneratorGameTests::advancedGeneratorBaseFeedsANewCableWithin20Ticks);
        TEST_FUNCTIONS.register("advancedgeneratorbasesavespastanunencodablefuelstack",
                () -> GeneratorGameTests::advancedGeneratorBaseSavesPastAnUnencodableFuelStack);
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
        TEST_FUNCTIONS.register("aconfigreloadrebuildseachanimalonceatitsnextread",
                () -> GenomeGameTests::aConfigReloadRebuildsEachAnimalOnceAtItsNextRead);
        TEST_FUNCTIONS.register("asizeeditscalestheanimal",
                () -> GenomeGameTests::aSizeEditScalesTheAnimal);
        // The need, behaviour, breeding and survival genes (F1.5 Task 7).
        TEST_FUNCTIONS.register("anenergyeditchangesthestaminamaximum",
                () -> GenomeGameTests::anEnergyEditChangesTheStaminaMaximum);
        TEST_FUNCTIONS.register("athirstdonorchangesthethirstfall",
                () -> GenomeGameTests::aThirstDonorChangesTheThirstFall);
        TEST_FUNCTIONS.register("astomachdonorchangesthehungerfall",
                () -> GenomeGameTests::aStomachDonorChangesTheHungerFall);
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
        TEST_FUNCTIONS.register("wheatdoesnothingforahurttameanimal",
                () -> HealingGameTests::wheatDoesNothingForAHurtTameAnimal);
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
        // Task 8, fix round 1: a bred young's own roll.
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
        // The rolled look in the save (F2.4).
        TEST_FUNCTIONS.register("ahatchedtriceratopskeepsitshornsoversaveandload",
                () -> GenomeHatchGameTests::aHatchedTriceratopsKeepsItsHornsOverSaveAndLoad);
        TEST_FUNCTIONS.register("colourseditedsurvivessaveandload",
                () -> GenomeHatchGameTests::coloursEditedSurvivesSaveAndLoad);
        // The pigment genes and the look of a bred young (F2.4).
        TEST_FUNCTIONS.register("aclonekeepsitscopiesanditslookoversaveandload",
                () -> PigmentGameTests::aCloneKeepsItsCopiesAndItsLookOverSaveAndLoad);
        TEST_FUNCTIONS.register("beginwritesthepullofthedriveintotheegg",
                () -> PigmentGameTests::beginWritesThePullOfTheDriveIntoTheEgg);
        TEST_FUNCTIONS.register("twobreedinganimalsoftwosetsgetayoungwithcopiesandlayersofboth",
                () -> PigmentGameTests::twoBreedingAnimalsOfTwoSetsGetAYoungWithCopiesAndLayersOfBoth);
        TEST_FUNCTIONS.register(
                "apigmentpickandatippickhatchaspickedandsurvivesaveandload",
                () -> PigmentGameTests::aPigmentPickAndATipPickHatchAsPickedAndSurviveSaveAndLoad);
        // Vitiligo and chimeras (F2.4).
        TEST_FUNCTIONS.register("anadultwithastartedvitiligokeepsitoversaveandload",
                () -> VitiligoGameTests::anAdultWithAStartedVitiligoKeepsItOverSaveAndLoad);
        TEST_FUNCTIONS.register("anadultthatmissedtodaydoesnotrollagainaftersaveandload",
                () -> VitiligoGameTests::anAdultThatMissedTodayDoesNotRollAgainAfterSaveAndLoad);
        TEST_FUNCTIONS.register("achimerakeepsitssecondhalfanditseyeoversaveandload",
                () -> VitiligoGameTests::aChimeraKeepsItsSecondHalfAndItsEyeOverSaveAndLoad);
        TEST_FUNCTIONS.register("theclientcomputesthesamestepastheserver",
                () -> VitiligoGameTests::theClientComputesTheSameStepAsTheServer);
        TEST_FUNCTIONS.register("acarcasskeepsthevitiligostepofthedeath",
                () -> VitiligoGameTests::aCarcassKeepsTheVitiligoStepOfTheDeath);
        TEST_FUNCTIONS.register("aheldanimalcountsitsadultdaysbyitsage",
                () -> VitiligoGameTests::aHeldAnimalCountsItsAdultDaysByItsAge);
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
        TEST_FUNCTIONS.register("acreativeegghasnostamponthebedthegroundandinitsshell",
                () -> EggOpeningGameTests::aCreativeEggHasNoStampOnTheBedTheGroundAndInItsShell);
        TEST_FUNCTIONS.register("aprintedeggkeepsitsstampinallthree",
                () -> EggOpeningGameTests::aPrintedEggKeepsItsStampInAllThree);
        TEST_FUNCTIONS.register("anoldplacedeggkeepsitsstamp",
                () -> PlacedEggGameTests::anOldPlacedEggKeepsItsStamp);
        // F1.15 E4: the push of a placed egg.
        TEST_FUNCTIONS.register("agallimimuspassrecordsitspush",
                () -> EggPushGameTests::aGallimimusPassRecordsItsPush);
        // F1.15 E5: an egg lies on its side, and an animal pushes it.
        TEST_FUNCTIONS.register("acentredgallimimusmovesalyingeggatleastthreetenths",
                () -> EggPushGameTests::aCentredGallimimusMovesALyingEggAtLeastThreeTenths);
        TEST_FUNCTIONS.register("aglancingpassmovesitless",
                () -> EggPushGameTests::aGlancingPassMovesItLess);
        TEST_FUNCTIONS.register("onetouchonstonesendsitatmostoneblock",
                () -> EggPushGameTests::oneTouchOnStoneSendsItAtMostOneBlock);
        TEST_FUNCTIONS.register("oniceonetouchsendsitfarther",
                () -> EggPushGameTests::onIceOneTouchSendsItFarther);
        TEST_FUNCTIONS.register("ananimalthatkeepspushingcarriestheeggalong",
                () -> EggPushGameTests::anAnimalThatKeepsPushingCarriesTheEggAlong);
        TEST_FUNCTIONS.register("theeggdoesnotpushtheanimalaside",
                () -> EggPushGameTests::theEggDoesNotPushTheAnimalAside);
        TEST_FUNCTIONS.register("alosingeggmakesnosoundatitsplacing",
                () -> PlacedEggGameTests::aLosingEggMakesNoSoundAtItsPlacing);
        TEST_FUNCTIONS.register("adestroyedlosingegggivesnodropandnosecondcount",
                () -> PlacedEggGameTests::aDestroyedLosingEggGivesNoDropAndNoSecondCount);
        TEST_FUNCTIONS.register("anormalclickgivesaneggthatlies",
                () -> PlacedEggGameTests::aNormalClickGivesAnEggThatLies);
        TEST_FUNCTIONS.register("asneakclickgivesaneggthatstands",
                () -> PlacedEggGameTests::aSneakClickGivesAnEggThatStands);
        TEST_FUNCTIONS.register("astandingeggstartsonthetopofaslabandapath",
                () -> PlacedEggGameTests::aStandingEggStartsOnTheTopOfASlabAndAPath);
        TEST_FUNCTIONS.register("astandingeggtipswhenananimaltouchesit",
                () -> PlacedEggGameTests::aStandingEggTipsWhenAnAnimalTouchesIt);
        TEST_FUNCTIONS.register("astandingeggtipswhenitfalls",
                () -> PlacedEggGameTests::aStandingEggTipsWhenItFalls);
        TEST_FUNCTIONS.register("astandingegginanarrowgapstaysstanding",
                () -> PlacedEggGameTests::aStandingEggInANarrowGapStaysStanding);
        TEST_FUNCTIONS.register("aneggthatispushedinitsfirstticktipsonlyintoafreeplace",
                () -> PlacedEggGameTests::anEggThatIsPushedInItsFirstTickTipsOnlyIntoAFreePlace);
        TEST_FUNCTIONS.register("aneggisnotplacedwhereitcannotlie",
                () -> PlacedEggGameTests::anEggIsNotPlacedWhereItCannotLie);
        TEST_FUNCTIONS.register("saveandloadkeeplyingtiptimeyawandroll",
                () -> PlacedEggGameTests::saveAndLoadKeepLyingTipTimeYawAndRoll);
        TEST_FUNCTIONS.register("anoldplacedeggloadsstanding",
                () -> PlacedEggGameTests::anOldPlacedEggLoadsStanding);
        TEST_FUNCTIONS.register("aneggatrestmovesonlyineachfourthtick",
                () -> PlacedEggGameTests::anEggAtRestMovesOnlyInEachFourthTick);
        TEST_FUNCTIONS.register("alyingeggfallsoffanedge",
                () -> PlacedEggGameTests::aLyingEggFallsOffAnEdge);
        TEST_FUNCTIONS.register("alyingeggfallsoffastepofhalfablock",
                () -> PlacedEggGameTests::aLyingEggFallsOffAStepOfHalfABlock);
        // F1.15 E6: a lying egg opens where it lies.
        TEST_FUNCTIONS.register("ashellthatistrackedlateshowsthesameopening",
                () -> EggOpeningGameTests::aShellThatIsTrackedLateShowsTheSameOpening);
        TEST_FUNCTIONS.register("alyingegghatchesonebabythroughitsend",
                () -> EggOpeningGameTests::aLyingEggHatchesOneBabyThroughItsEnd);
        TEST_FUNCTIONS.register("alyingegghatchesonebabyoveritsrim",
                () -> EggOpeningGameTests::aLyingEggHatchesOneBabyOverItsRim);
        TEST_FUNCTIONS.register("thewayisthesameafterareload",
                () -> EggOpeningGameTests::theWayIsTheSameAfterAReload);
        TEST_FUNCTIONS.register("alyingegghatchesatawall",
                () -> EggOpeningGameTests::aLyingEggHatchesAtAWall);
        TEST_FUNCTIONS.register("alyingegghatchesinaholeofoneblock",
                () -> EggOpeningGameTests::aLyingEggHatchesInAHoleOfOneBlock);
        TEST_FUNCTIONS.register("ababystaysonitssideofafenceandapane",
                () -> EggOpeningGameTests::aBabyStaysOnItsSideOfAFenceAndAPane);
        TEST_FUNCTIONS.register("ababystopsatanedgeandatalowerstep",
                () -> EggOpeningGameTests::aBabyStopsAtAnEdgeAndAtALowerStep);
        TEST_FUNCTIONS.register("ababystopsatacarpet",
                () -> EggOpeningGameTests::aBabyStopsAtACarpet);
        TEST_FUNCTIONS.register("astandingeggopensasbefore",
                () -> EggOpeningGameTests::aStandingEggOpensAsBefore);
        TEST_FUNCTIONS.register("asaveinmidcrawlloadsababyontheground",
                () -> EggOpeningGameTests::aSaveInMidCrawlLoadsABabyOnTheGround);
        TEST_FUNCTIONS.register("alyingeggstillhatchesonebaby",
                () -> PlacedEggGameTests::aLyingEggStillHatchesOneBaby);
        TEST_FUNCTIONS.register("usegivesafullgrownfemaleofthelook",
                () -> SpawnEggGameTests::useGivesAFullGrownFemaleOfTheLook);
        TEST_FUNCTIONS.register("sneakandusegivesamale",
                () -> SpawnEggGameTests::sneakAndUseGivesAMale);
        TEST_FUNCTIONS.register("theadulthasitssizebeforeitsfirsttick",
                () -> SpawnEggGameTests::theAdultHasItsSizeBeforeItsFirstTick);
        TEST_FUNCTIONS.register("afemaledilophosaurusisexactlyonetenthlarger",
                () -> SpawnEggGameTests::aFemaleDilophosaurusIsExactlyOneTenthLarger);
        TEST_FUNCTIONS.register("twofemalesfromoneegghavethesamesize",
                () -> SpawnEggGameTests::twoFemalesFromOneEggHaveTheSameSize);
        TEST_FUNCTIONS.register("useonanadultgivesafemalehatchlingoftheeggslook",
                () -> SpawnEggGameTests::useOnAnAdultGivesAFemaleHatchlingOfTheEggsLook);
        TEST_FUNCTIONS.register("sneakanduseonanadultgivesamalehatchling",
                () -> SpawnEggGameTests::sneakAndUseOnAnAdultGivesAMaleHatchling);
        TEST_FUNCTIONS.register("aspawnertakesoneeggandkeepsthestacksmark",
                () -> SpawnEggGameTests::aSpawnerTakesOneEggAndKeepsTheStacksMark);
        TEST_FUNCTIONS.register("adispensergivesafemale",
                () -> SpawnEggGameTests::aDispenserGivesAFemale);
        TEST_FUNCTIONS.register("oneeggisusedinsurvivalandnoneincreative",
                () -> SpawnEggGameTests::oneEggIsUsedInSurvivalAndNoneInCreative);
        TEST_FUNCTIONS.register("afailedusekeepsthestackasitwas",
                () -> SpawnEggGameTests::aFailedUseKeepsTheStackAsItWas);
        TEST_FUNCTIONS.register("sneakanduseonwatergivesamale",
                () -> SpawnEggGameTests::sneakAndUseOnWaterGivesAMale);
        TEST_FUNCTIONS.register("afteramaletherestofthestackstackswithafreshegg",
                () -> SpawnEggGameTests::afterAMaleTheRestOfTheStackStacksWithAFreshEgg);
        TEST_FUNCTIONS.register("pickblockgivestheeggoftheanimalslook",
                () -> SpawnEggGameTests::pickBlockGivesTheEggOfTheAnimalsLook);
        TEST_FUNCTIONS.register("theelevenspawneggsstandaftertheeggsofthetab",
                () -> SpawnEggGameTests::theElevenSpawnEggsStandAfterTheEggsOfTheTab);
        TEST_FUNCTIONS.register("acrackedeggstackstosixtyfour",
                () -> PlacedEggGameTests::aCrackedEggStacksToSixtyFour);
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
        // F2.1: the growth clock and the hook of each data load. The type is registered here and
        // not in TestMachineInit, because its package may not name this one (a new package cycle).
        TestMachineInit.ENVIRONMENT_TYPES.register("growth_clock",
                () -> GrowthClockTestEnvironment.CODEC);
        TestMachineInit.ENVIRONMENT_TYPES.register("species_records",
                () -> SpeciesRecordsEnvironment.CODEC);
        TestMachineInit.ENVIRONMENT_TYPES.register("world_state",
                () -> WorldStateTestEnvironment.CODEC);
        TEST_FUNCTIONS.register("timeaddmovestheclockbyitsticksandsendsonepacket",
                () -> GrowthClockGameTests::timeAddMovesTheClockByItsTicksAndSendsOnePacket);
        TEST_FUNCTIONS.register("withnojumpnopacketgoesoutin200ticks",
                () -> GrowthClockGameTests::withNoJumpNoPacketGoesOutIn200Ticks);
        TEST_FUNCTIONS.register("abackwardtimesetaddsnothing",
                () -> GrowthClockGameTests::aBackwardTimeSetAddsNothing);
        TEST_FUNCTIONS.register("thenetherreadstheoverworldclock",
                () -> GrowthClockGameTests::theNetherReadsTheOverworldClock);
        TEST_FUNCTIONS.register("thedataloadhookranfortheserverstart",
                () -> GrowthClockGameTests::theDataLoadHookRanForTheServerStart);
        // F2.1: the fresh bone item.
        TEST_FUNCTIONS.register("afreshboneofatyrannosaurusskullhasitsnameandthesourceremains",
                () -> RemainsItemGameTests
                        ::aFreshBoneOfATyrannosaurusSkullHasItsNameAndTheSourceRemains);
        TEST_FUNCTIONS.register("afreshbonehasnoquality",
                () -> RemainsItemGameTests::aFreshBoneHasNoQuality);
        TEST_FUNCTIONS.register("thefreshbonemodelhasacaseforeverypieceofeveryshippedset",
                () -> RemainsItemGameTests
                        ::theFreshBoneModelHasACaseForEveryPieceOfEveryShippedSet);
        TEST_FUNCTIONS.register("thefreshboneisinthecreativetab",
                () -> RemainsItemGameTests::theFreshBoneIsInTheCreativeTab);
        // F2.1: the smooth growth of the animals.
        TEST_FUNCTIONS.register("eachsummonedspecieshasthestatsofitsfile",
                () -> GrowthGameTests::eachSummonedSpeciesHasTheStatsOfItsFile);
        TEST_FUNCTIONS.register("aspeedgenestillchangesthemovementattribute",
                () -> GrowthGameTests::aSpeedGeneStillChangesTheMovementAttribute);
        TEST_FUNCTIONS.register("ahatchedvelociraptorstartsatfractionzero",
                () -> GrowthGameTests::aHatchedVelociraptorStartsAtFractionZero);
        TEST_FUNCTIONS.register("eachhatchlingboxiseightpercentofitsadultbox",
                () -> GrowthGameTests::eachHatchlingBoxIsEightPercentOfItsAdultBox);
        TEST_FUNCTIONS.register("ahatchlingwithasizefactorofonehalfisstillright",
                () -> GrowthGameTests::aHatchlingWithASizeFactorOfOneHalfIsStillRight);
        TEST_FUNCTIONS.register("aninfantvelociraptoristhirtytwopercent",
                () -> GrowthGameTests::anInfantVelociraptorIsThirtyTwoPercent);
        TEST_FUNCTIONS.register("atyrannosaurusisfullsizeafter45days",
                () -> GrowthGameTests::aTyrannosaurusIsFullSizeAfter45Days);
        TEST_FUNCTIONS.register("thehitboxgrowswiththemodel",
                () -> GrowthGameTests::theHitboxGrowsWithTheModel);
        TEST_FUNCTIONS.register("thelaststepreachestheadultvalues",
                () -> GrowthGameTests::theLastStepReachesTheAdultValues);
        TEST_FUNCTIONS.register("anewbornshealthrisesinitsfirstpass",
                () -> GrowthGameTests::aNewbornsHealthRisesInItsFirstPass);
        TEST_FUNCTIONS.register("agrowinganimalsendsnothinginsideonestep",
                () -> GrowthGameTests::aGrowingAnimalSendsNothingInsideOneStep);
        TEST_FUNCTIONS.register("thesizechangesonlybysteps",
                () -> GrowthGameTests::theSizeChangesOnlyBySteps);
        TEST_FUNCTIONS.register("achangedsizegenechangesthebodyatthenextpass",
                () -> GrowthGameTests::aChangedSizeGeneChangesTheBodyAtTheNextPass);
        TEST_FUNCTIONS.register("thegallimimusboxislowerthanitsheight",
                () -> GrowthGameTests::theGallimimusBoxIsLowerThanItsHeight);
        TEST_FUNCTIONS.register("aspeedgeneofthirtypercentmovesthirtypercentfaster",
                () -> GrowthGameTests::aSpeedGeneOfThirtyPercentMovesThirtyPercentFaster);
        TEST_FUNCTIONS.register("aspecieswithnowalkspeedkeepsthebaseattribute",
                () -> GrowthGameTests::aSpeciesWithNoWalkSpeedKeepsTheBaseAttribute);
        TEST_FUNCTIONS.register("anightssleepgrowsababyvelociraptor",
                () -> GrowthGameTests::aNightsSleepGrowsABabyVelociraptor);
        TEST_FUNCTIONS.register("adinosaurthatdrinkseachdaylivespastdaythree",
                () -> GrowthGameTests::aDinosaurThatDrinksEachDayLivesPastDayThree);
        TEST_FUNCTIONS.register("withgrowthofftheanimalkeepsitssizeforatimeshift",
                () -> GrowthGameTests::withGrowthOffTheAnimalKeepsItsSizeForATimeShift);
        TEST_FUNCTIONS.register("growsonfromitwhengrowthgoesonagain",
                () -> GrowthGameTests::growsOnFromItWhenGrowthGoesOnAgain);
        TEST_FUNCTIONS.register("vanillasageholdstheticksuntiladult",
                () -> GrowthGameTests::vanillasAgeHoldsTheTicksUntilAdult);
        TEST_FUNCTIONS.register("withgrowthoffvanillasagestandsstill",
                () -> GrowthGameTests::withGrowthOffVanillasAgeStandsStill);
        TEST_FUNCTIONS.register("afrozenageissavedandloaded",
                () -> GrowthGameTests::aFrozenAgeIsSavedAndLoaded);
        TEST_FUNCTIONS.register("afrozenanimaltakesanewgrowthfraction",
                () -> GrowthGameTests::aFrozenAnimalTakesANewGrowthFraction);
        TEST_FUNCTIONS.register("anadultkeepsitsbreedingcooldown",
                () -> GrowthGameTests::anAdultKeepsItsBreedingCooldown);
        TEST_FUNCTIONS.register("agoldendandeliondoesnothing",
                () -> GrowthGameTests::aGoldenDandelionDoesNothing);
        TEST_FUNCTIONS.register("ahatchlingeatsanddrinksatonceafterthehatch",
                () -> GrowthGameTests::aHatchlingEatsAndDrinksAtOnceAfterTheHatch);
        TEST_FUNCTIONS.register("afedyounganimalkeepsitsgrowth",
                () -> GrowthGameTests::aFedYoungAnimalKeepsItsGrowth);
        TEST_FUNCTIONS.register("thefourstageflagsloadfromtheirownkeys",
                () -> GrowthGameTests::theFourStageFlagsLoadFromTheirOwnKeys);
        TEST_FUNCTIONS.register("anidleadultrunsnogrowthstepin1200ticks",
                () -> GrowthGameTests::anIdleAdultRunsNoGrowthStepIn1200Ticks);
        TEST_FUNCTIONS.register("areloadrunsonestepperanimalwithin8ticks",
                () -> GrowthGameTests::aReloadRunsOneStepPerAnimalWithin8Ticks);
        TEST_FUNCTIONS.register("agrowthstepraiseshealthbytheriseofthemaximum",
                () -> GrowthGameTests::aGrowthStepRaisesHealthByTheRiseOfTheMaximum);
        TEST_FUNCTIONS.register("areloadthatchangesmaxhealthkeepsthewound",
                () -> GrowthGameTests::aReloadThatChangesMaxHealthKeepsTheWound);
        TEST_FUNCTIONS.register("neverkillsandneverheals",
                () -> GrowthGameTests::neverKillsAndNeverHeals);
        TEST_FUNCTIONS.register("ananimalsavedat30of35loadsat15whenitsrecordfellto20",
                () -> GrowthGameTests::anAnimalSavedAt30Of35LoadsAt15WhenItsRecordFellTo20);
        TEST_FUNCTIONS.register("ananimalsavedat30of35loadsat45whenitsrecordroseto50",
                () -> GrowthGameTests::anAnimalSavedAt30Of35LoadsAt45WhenItsRecordRoseTo50);
        TEST_FUNCTIONS.register("asummonwithhealth30andnoattributeskeeps30",
                () -> GrowthGameTests::aSummonWithHealth30AndNoAttributesKeeps30);
        TEST_FUNCTIONS.register("anestedhealthwrappermovesthewoundonce",
                () -> GrowthGameTests::aNestedHealthWrapperMovesTheWoundOnce);
        TEST_FUNCTIONS.register(
                "atriceratopsunderalowrooffillstheroomandgrowsinstepswhentheroofgoes",
                () -> GrowthGameTests
                        ::aTriceratopsUnderALowRoofFillsTheRoomAndGrowsInStepsWhenTheRoofGoes);
        TEST_FUNCTIONS.register("atriceratopsheldatinfantsizeisfullsizeafter34passes",
                () -> GrowthGameTests::aTriceratopsHeldAtInfantSizeIsFullSizeAfter34Passes);
        TEST_FUNCTIONS.register("underaceilingoneblockhigheritstopsthere",
                () -> GrowthGameTests::underACeilingOneBlockHigherItStopsThere);
        TEST_FUNCTIONS.register("agallimimusunderathreeblockroofkeepsitsheadfree",
                () -> GrowthGameTests::aGallimimusUnderAThreeBlockRoofKeepsItsHeadFree);
        TEST_FUNCTIONS.register("thestandingheightofeachadult",
                () -> GrowthGameTests::theStandingHeightOfEachAdult);
        TEST_FUNCTIONS.register("abrachiosaurusbesideacliffmovesclearandgrows",
                () -> GrowthGameTests::aBrachiosaurusBesideACliffMovesClearAndGrows);
        TEST_FUNCTIONS.register("abrachiosaurusinapitfillsthepitandstops",
                () -> GrowthGameTests::aBrachiosaurusInAPitFillsThePitAndStops);
        TEST_FUNCTIONS.register("apassengerbesideawallnevergrowsintoit",
                () -> GrowthGameTests::aPassengerBesideAWallNeverGrowsIntoIt);
        TEST_FUNCTIONS.register("aheldsizesurvivessaveandload",
                () -> GrowthGameTests::aHeldSizeSurvivesSaveAndLoad);
        TEST_FUNCTIONS.register("afreedanimalgrowsbackinsmallstepsafteraload",
                () -> GrowthGameTests::aFreedAnimalGrowsBackInSmallStepsAfterALoad);
        TEST_FUNCTIONS.register("adeadanimaldoesnotgrowataload",
                () -> GrowthGameTests::aDeadAnimalDoesNotGrowAtALoad);
        TEST_FUNCTIONS.register("ananimalthatgetssmallerneverwaits",
                () -> GrowthGameTests::anAnimalThatGetsSmallerNeverWaits);
        TEST_FUNCTIONS.register("ananimalwhosesizemaynotchangekeepsitssizeinfreespace",
                () -> GrowthGameTests::anAnimalWhoseSizeMayNotChangeKeepsItsSizeInFreeSpace);
        TEST_FUNCTIONS.register("aheldanimalsearchesforaplaceonceper100ticks",
                () -> GrowthGameTests::aHeldAnimalSearchesForAPlaceOncePer100Ticks);
        TEST_FUNCTIONS.register(
                "apreparedadultbrachiosaurushasitsrealboxbeforeitisintheworld",
                () -> GrowthGameTests
                        ::aPreparedAdultBrachiosaurusHasItsRealBoxBeforeItIsInTheWorld);
        TEST_FUNCTIONS.register("abredyounghasitssizebeforeitjoins",
                () -> GrowthGameTests::aBredYoungHasItsSizeBeforeItJoins);
        TEST_FUNCTIONS.register("ahatchedyounghasitssizebeforeitjoins",
                () -> GrowthGameTests::aHatchedYoungHasItsSizeBeforeItJoins);
        TEST_FUNCTIONS.register("asummonedanimalandaspawnegghavetheirsizebeforethefirsttick",
                () -> GrowthGameTests::aSummonedAnimalAndASpawnEggHaveTheirSizeBeforeTheFirstTick);
        TEST_FUNCTIONS.register("aloadedhatchlinghasitssizebeforeitsfirsttick",
                () -> GrowthGameTests::aLoadedHatchlingHasItsSizeBeforeItsFirstTick);
        TEST_FUNCTIONS.register(
                "anadultbrachiosaurussummonedunderathreeblockroofhasafiniteheight",
                () -> GrowthGameTests
                        ::anAdultBrachiosaurusSummonedUnderAThreeBlockRoofHasAFiniteHeight);
        TEST_FUNCTIONS.register("growthsendsnogenome",
                () -> GrowthGameTests::growthSendsNoGenome);
        TEST_FUNCTIONS.register("avelociraptorhatchlingisdrawnfrom48blocks",
                () -> GrowthGameTests::aVelociraptorHatchlingIsDrawnFrom48Blocks);
        TEST_FUNCTIONS.register("alinebesideahatchlingpicksit",
                () -> GrowthGameTests::aLineBesideAHatchlingPicksIt);
        TEST_FUNCTIONS.register("ananimalthatisawayagesonlywhilegrowthison",
                () -> GrowthGameTests::anAnimalThatIsAwayAgesOnlyWhileGrowthIsOn);
        TEST_FUNCTIONS.register("adeadanimalkeepsitsageuntilitlivesagain",
                () -> GrowthGameTests::aDeadAnimalKeepsItsAgeUntilItLivesAgain);
        TEST_FUNCTIONS.register("ayoungtriceratopsnevergrowsintoaboat",
                () -> GrowthGameTests::aYoungTriceratopsNeverGrowsIntoABoat);
        // F2.1: what a new growth block of a species file does to a living animal.
        TEST_FUNCTIONS.register("anadultstaysadultwhenitsgrowthtimedoubles",
                () -> GrowthReloadGameTests::anAdultStaysAdultWhenItsGrowthTimeDoubles);
        TEST_FUNCTIONS.register("ahalfgrownanimalkeepsitsfractionwhenitsgrowthtimedoubles",
                () -> GrowthReloadGameTests::aHalfGrownAnimalKeepsItsFractionWhenItsGrowthTimeDoubles);
        TEST_FUNCTIONS.register("ahalfgrownanimalkeepsitsfractionwhenitsgrowthtimehalves",
                () -> GrowthReloadGameTests::aHalfGrownAnimalKeepsItsFractionWhenItsGrowthTimeHalves);
        TEST_FUNCTIONS.register("afrozenanimalkeepsitsfractionwhenitsgrowthtimedoubles",
                () -> GrowthReloadGameTests::aFrozenAnimalKeepsItsFractionWhenItsGrowthTimeDoubles);
        TEST_FUNCTIONS.register("afullygrownanimalkeepsitsadultdayswhenitsgrowthtimechanges",
                () -> GrowthReloadGameTests::aFullyGrownAnimalKeepsItsAdultDaysWhenItsGrowthTimeChanges);
        TEST_FUNCTIONS.register("asavewiththeoldgrowthtimeloadswiththesamefraction",
                () -> GrowthReloadGameTests::aSaveWithTheOldGrowthTimeLoadsWithTheSameFraction);
        TEST_FUNCTIONS.register("anoldsavewithnogrowthtimetakesthetimeoftoday",
                () -> GrowthReloadGameTests::anOldSaveWithNoGrowthTimeTakesTheTimeOfToday);
        TEST_FUNCTIONS.register("anewbaseheightchangestheratioofananimalwhoseheightstays",
                () -> GrowthReloadGameTests::aNewBaseHeightChangesTheRatioOfAnAnimalWhoseHeightStays);
        TEST_FUNCTIONS.register("alowerbaseheightnevergrowsaheldanimalintoitsroof",
                () -> GrowthReloadGameTests::aLowerBaseHeightNeverGrowsAHeldAnimalIntoItsRoof);
        TEST_FUNCTIONS.register("aheldanimalloadsbelowitsroofafteralowerbaseheight",
                () -> GrowthReloadGameTests::aHeldAnimalLoadsBelowItsRoofAfterALowerBaseHeight);
        TEST_FUNCTIONS.register("anoldsavewithnobaseheightkeepsitsheight",
                () -> GrowthReloadGameTests::anOldSaveWithNoBaseHeightKeepsItsHeight);
        // F2.1: the own ground speed of each species.
        TEST_FUNCTIONS.register("eachadultwalksatitsownspeed",
                () -> SpeciesSpeedGameTests::eachAdultWalksAtItsOwnSpeed);
        TEST_FUNCTIONS.register("anadultmovesatitsstrollpace",
                () -> SpeciesSpeedGameTests::anAdultMovesAtItsStrollPace);
        TEST_FUNCTIONS.register("nostrollisslowerthantodayswalk",
                () -> SpeciesSpeedGameTests::noStrollIsSlowerThanTodaysWalk);
        TEST_FUNCTIONS.register("ahuntrunsattherunoftoday",
                () -> SpeciesSpeedGameTests::aHuntRunsAtTheRunOfToday);
        TEST_FUNCTIONS.register("apathwalkofaslowanimalgetsitsfloor",
                () -> SpeciesSpeedGameTests::aPathWalkOfASlowAnimalGetsItsFloor);
        TEST_FUNCTIONS.register("astoponapathisnotliftedtothefloor",
                () -> SpeciesSpeedGameTests::aStopOnAPathIsNotLiftedToTheFloor);
        TEST_FUNCTIONS.register("aslowbrachiosaurusonawalkmovesatitsfloor",
                () -> SpeciesSpeedGameTests::aSlowBrachiosaurusOnAWalkMovesAtItsFloor);
        TEST_FUNCTIONS.register("abrachiosaurusonalongwalkisnevercalledstuck",
                () -> SpeciesSpeedGameTests::aBrachiosaurusOnALongWalkIsNeverCalledStuck);
        // F2.1: the body mass and the knockback.
        TEST_FUNCTIONS.register("anadultvelociraptormoveslessthan45percentofitshatchling",
                () -> KnockbackGameTests::anAdultVelociraptorMovesLessThan45PercentOfItsHatchling);
        TEST_FUNCTIONS.register("ahatchlingmovesasfarasapig",
                () -> KnockbackGameTests::aHatchlingMovesAsFarAsAPig);
        TEST_FUNCTIONS.register("aknockbackstillmovesitasfarasbefore",
                () -> KnockbackGameTests::aKnockbackStillMovesItAsFarAsBefore);
        TEST_FUNCTIONS.register("anadulttriceratopsbarelymoves",
                () -> KnockbackGameTests::anAdultTriceratopsBarelyMoves);
        TEST_FUNCTIONS.register("ablastandawindchargepushbythesameshare",
                () -> KnockbackGameTests::aBlastAndAWindChargePushByTheSameShare);
        TEST_FUNCTIONS.register("themassisthesameinbothsizemodes",
                () -> KnockbackGameTests::theMassIsTheSameInBothSizeModes);
        TEST_FUNCTIONS.register("anewclassmasschangesananimalwithnooverridewithin8ticks",
                () -> KnockbackGameTests::aNewClassMassChangesAnAnimalWithNoOverrideWithin8Ticks);
        TEST_FUNCTIONS.register("abrachiosaurushatchlinghasalittleresistance",
                () -> KnockbackGameTests::aBrachiosaurusHatchlingHasALittleResistance);
        // F2.1: the entity types and the species tracking range. "everymixinisapplied" has no line
        // here: each loader registers its own function.
        TEST_FUNCTIONS.register("everydinosaurtypeisacreatureandisallowedonpeaceful",
                () -> EntitySetupGameTests::everyDinosaurTypeIsACreatureAndIsAllowedOnPeaceful);
        TEST_FUNCTIONS.register("everydinosaurneedsnoplayerneartostay",
                () -> EntitySetupGameTests::everyDinosaurNeedsNoPlayerNearToStay);
        TEST_FUNCTIONS.register("everyspeciesistrackedfromtenchunks",
                () -> EntitySetupGameTests::everySpeciesIsTrackedFromTenChunks);
        TEST_FUNCTIONS.register("apackcanchangethetrackedrange",
                () -> EntitySetupGameTests::aPackCanChangeTheTrackedRange);
        // F2.1: the meat of the animals.
        TEST_FUNCTIONS.register("rawmeatsmeltstocookedmeatofthesamespecies",
                () -> MeatItemGameTests::rawMeatSmeltsToCookedMeatOfTheSameSpecies);
        TEST_FUNCTIONS.register("rawmeatfeedsthreeandcookedmeateight",
                () -> MeatItemGameTests::rawMeatFeedsThreeAndCookedMeatEight);
        TEST_FUNCTIONS.register("themeatsareinthethreetagsandthecreativetab",
                () -> MeatItemGameTests::theMeatsAreInTheThreeTagsAndTheCreativeTab);
        // F2.1: the body rules of a dinosaur.
        TEST_FUNCTIONS.register("avelociraptorhatchlingturnsat20andanadultat10",
                () -> BodyRuleGameTests::aVelociraptorHatchlingTurnsAt20AndAnAdultAt10);
        TEST_FUNCTIONS.register("acalmhalfturntakesahatchling14ticksandanadult28",
                () -> BodyRuleGameTests::aCalmHalfTurnTakesAHatchling14TicksAndAnAdult28);
        TEST_FUNCTIONS.register("avelociraptorwithagilityplus30finishesa120degreeturninfewerticksthanonewithminus30",
                () -> BodyRuleGameTests::aVelociraptorWithAgilityPlus30FinishesA120DegreeTurnInFewerTicksThanOneWithMinus30);
        TEST_FUNCTIONS.register("twouneditedanimalswithoppositedrawsturnatthesamerate",
                () -> BodyRuleGameTests::twoUneditedAnimalsWithOppositeDrawsTurnAtTheSameRate);
        TEST_FUNCTIONS.register("theturnratefollowsachangedspreadinthesametick",
                () -> BodyRuleGameTests::theTurnRateFollowsAChangedSpreadInTheSameTick);
        TEST_FUNCTIONS.register("awalkinganimalneverturnsfasterthanitstopturn",
                () -> BodyRuleGameTests::aWalkingAnimalNeverTurnsFasterThanItsTopTurn);
        TEST_FUNCTIONS.register("eachspeciesatfiveageswalksthroughberrybushesunhurtandatitsopengroundspeed",
                () -> BodyRuleGameTests::eachSpeciesAtFiveAgesWalksThroughBerryBushesUnhurtAndAtItsOpenGroundSpeed);
        TEST_FUNCTIONS.register("apigonthesamepathishurtandslower",
                () -> BodyRuleGameTests::aPigOnTheSamePathIsHurtAndSlower);
        TEST_FUNCTIONS.register("cactusfireandlavastillhurteachspecies",
                () -> BodyRuleGameTests::cactusFireAndLavaStillHurtEachSpecies);
        TEST_FUNCTIONS.register("afallintoabushstillresetsthefalldistance",
                () -> BodyRuleGameTests::aFallIntoABushStillResetsTheFallDistance);
        TEST_FUNCTIONS.register("ahatchlingvoicehasvolume0point2andanadult1point0",
                () -> BodyRuleGameTests::aHatchlingVoiceHasVolume0Point2AndAnAdult1Point0);
        TEST_FUNCTIONS.register("ahalfgrownanimalhasavoicebetweenyoungandadult",
                () -> BodyRuleGameTests::aHalfGrownAnimalHasAVoiceBetweenYoungAndAdult);
        TEST_FUNCTIONS.register("ahatchlingroarisafifthasloudasanadultroar",
                () -> BodyRuleGameTests::aHatchlingRoarIsAFifthAsLoudAsAnAdultRoar);
        TEST_FUNCTIONS.register("ahatchlingstephaspitchtwoandanadultstepone",
                () -> BodyRuleGameTests::aHatchlingStepHasPitchTwoAndAnAdultStepOne);
        TEST_FUNCTIONS.register("isatenthasloud",
                () -> BodyRuleGameTests::isATenthAsLoud);
        TEST_FUNCTIONS.register("thetwelveneedaccessorsaregone",
                () -> BodyRuleGameTests::theTwelveNeedAccessorsAreGone);
        TEST_FUNCTIONS.register("theneedvaluessaveandloadundertheiroldkeys",
                () -> BodyRuleGameTests::theNeedValuesSaveAndLoadUnderTheirOldKeys);
        TEST_FUNCTIONS.register("thestatusbyteschangeonlywhenthestatuschanges",
                () -> BodyRuleGameTests::theStatusBytesChangeOnlyWhenTheStatusChanges);
        TEST_FUNCTIONS.register("ahungryvelociraptorignoresanarmourstandandtakesthepig",
                () -> BodyRuleGameTests::aHungryVelociraptorIgnoresAnArmourStandAndTakesThePig);
        TEST_FUNCTIONS.register("ahunterthatfallsbelowthepreysthreatgivesup",
                () -> BodyRuleGameTests::aHunterThatFallsBelowThePreysThreatGivesUp);
        TEST_FUNCTIONS.register("astarvingwoundedhunterhuntson",
                () -> BodyRuleGameTests::aStarvingWoundedHunterHuntsOn);
        TEST_FUNCTIONS.register("eachadulthunterrunstoitspreyatitsrunspeed",
                () -> BodyRuleGameTests::eachAdultHunterRunsToItsPreyAtItsRunSpeed);
        TEST_FUNCTIONS.register("atyrannosaurusofeighttenthsgrownrunsslower",
                () -> BodyRuleGameTests::aTyrannosaurusOfEightTenthsGrownRunsSlower);
        TEST_FUNCTIONS.register("avelociraptorwithafastgenerunsfaster",
                () -> BodyRuleGameTests::aVelociraptorWithAFastGeneRunsFaster);
        TEST_FUNCTIONS.register("aspecieswithnorunspeedrunswiththeoldmodifier",
                () -> BodyRuleGameTests::aSpeciesWithNoRunSpeedRunsWithTheOldModifier);
        TEST_FUNCTIONS.register("afightoftwotyrannosaurusalsorunsattherunmodifier",
                () -> BodyRuleGameTests::aFightOfTwoTyrannosaurusAlsoRunsAtTheRunModifier);
        TEST_FUNCTIONS.register("ahunterswalktoitsfeederkeepsthemodifierofitsbehaviour",
                () -> BodyRuleGameTests::aHuntersWalkToItsFeederKeepsTheModifierOfItsBehaviour);
        TEST_FUNCTIONS.register("thebitelandsonpreythatwalksaway",
                () -> BodyRuleGameTests::theBiteLandsOnPreyThatWalksAway);
        TEST_FUNCTIONS.register("ineverytickthebodyiswheretheposeis",
                () -> OwnStepGameTests::inEveryTickTheBodyIsWhereThePoseIs);
        TEST_FUNCTIONS.register("ineveryticktheturnisatmostthecontrolledwayovertheradius",
                () -> OwnStepGameTests::inEveryTickTheTurnIsAtMostTheControlledWayOverTheRadius);
        TEST_FUNCTIONS.register("ablockedstepandapushintoawallgivenoyawandnospeed",
                () -> OwnStepGameTests::aBlockedStepAndAPushIntoAWallGiveNoYawAndNoSpeed);
        TEST_FUNCTIONS.register("nothingfromoutsideturnsabodythatstands",
                () -> OwnStepGameTests::nothingFromOutsideTurnsABodyThatStands);
        TEST_FUNCTIONS.register("apushandateleportofawalkergivenoyawofitsown",
                () -> OwnStepGameTests::aPushAndATeleportOfAWalkerGiveNoYawOfItsOwn);
        TEST_FUNCTIONS.register("abodythatnothingleadsrollsintonobody",
                () -> OwnStepGameTests::aBodyThatNothingLeadsRollsIntoNobody);
        TEST_FUNCTIONS.register("astepbackwardisnosprint",
                () -> OwnStepGameTests::aStepBackwardIsNoSprint);
        TEST_FUNCTIONS.register("adirectrequestiswalkedbytheplannerwithnopath",
                () -> OwnStepGameTests::aDirectRequestIsWalkedByThePlannerWithNoPath);
        TEST_FUNCTIONS.register("aswimmerturnsonitscircle",
                () -> WaterGameTests::aSwimmerTurnsOnItsCircle);
        TEST_FUNCTIONS.register("inasmallpoolitkeepsitsfacing",
                () -> WaterGameTests::inASmallPoolItKeepsItsFacing);
        TEST_FUNCTIONS.register("afirstplacebehinditgivesnostepbackwherethecirclehasroom",
                () -> CurveStopGameTests::aFirstPlaceBehindItGivesNoStepBackWhereTheCircleHasRoom);
        TEST_FUNCTIONS.register("afenceacrossthecurvestopsitbeforethefence",
                () -> CurveStopGameTests::aFenceAcrossTheCurveStopsItBeforeTheFence);
        TEST_FUNCTIONS.register("thefloortakenawaystopsitbeforetheedge",
                () -> CurveStopGameTests::theFloorTakenAwayStopsItBeforeTheEdge);
        TEST_FUNCTIONS.register("pushedoffitscurveittakesnostepintothewall",
                () -> CurveStopGameTests::pushedOffItsCurveItTakesNoStepIntoTheWall);
        TEST_FUNCTIONS.register("abitedoesnotturnthehunter",
                () -> BodyRuleGameTests::aBiteDoesNotTurnTheHunter);
        TEST_FUNCTIONS.register("ahitdoesnotturntheanimal",
                () -> BodyRuleGameTests::aHitDoesNotTurnTheAnimal);
        TEST_FUNCTIONS.register("alookataplayerdoesnotturnthebody",
                () -> BodyRuleGameTests::aLookAtAPlayerDoesNotTurnTheBody);
        TEST_FUNCTIONS.register("thebitestartsandstopsthechaseattodaysreach",
                () -> BodyRuleGameTests::theBiteStartsAndStopsTheChaseAtTodaysReach);
        TEST_FUNCTIONS.register("abiteonaskippingbrainlandsonce",
                () -> BodyRuleGameTests::aBiteOnASkippingBrainLandsOnce);
        TEST_FUNCTIONS.register("abiteatpreythatleftitsreachinthedelaydoesnodamage",
                () -> BodyRuleGameTests::aBiteAtPreyThatLeftItsReachInTheDelayDoesNoDamage);
        TEST_FUNCTIONS.register("afencebreakonaskippingbrainbreaksonce",
                () -> BodyRuleGameTests::aFenceBreakOnASkippingBrainBreaksOnce);
        TEST_FUNCTIONS.register("acutroarleavesnoposeandnomemory",
                () -> BodyRuleGameTests::aCutRoarLeavesNoPoseAndNoMemory);
        TEST_FUNCTIONS.register("aplayerkillofeachadultgivesitsexperience",
                () -> BodyRuleGameTests::aPlayerKillOfEachAdultGivesItsExperience);
        TEST_FUNCTIONS.register("akillbyfalldamagewithnoplayerhitgivesnone",
                () -> BodyRuleGameTests::aKillByFallDamageWithNoPlayerHitGivesNone);
        TEST_FUNCTIONS.register("anewborngivesnone",
                () -> BodyRuleGameTests::aNewbornGivesNone);
        TEST_FUNCTIONS.register("arestingdinosaurisneverinvanillassleepingpose",
                () -> BodyRuleGameTests::aRestingDinosaurIsNeverInVanillasSleepingPose);
        TEST_FUNCTIONS.register("adeadanimalbecomesacarcassattheendofitsdeathclip",
                () -> BodyRuleGameTests::aDeadAnimalBecomesACarcassAtTheEndOfItsDeathClip);
        TEST_FUNCTIONS.register("adinosaurthatdiedonfireismarkedcooked",
                () -> BodyRuleGameTests::aDinosaurThatDiedOnFireIsMarkedCooked);
        TEST_FUNCTIONS.register("onekilledwithfireaspect",
                () -> BodyRuleGameTests::oneKilledWithFireAspect);
        TEST_FUNCTIONS.register("onekilledwithaplainswordisnot",
                () -> BodyRuleGameTests::oneKilledWithAPlainSwordIsNot);
        TEST_FUNCTIONS.register("asavebetweenafireaspectkillandthecarcasskeepstheflag",
                () -> BodyRuleGameTests::aSaveBetweenAFireAspectKillAndTheCarcassKeepsTheFlag);
        TEST_FUNCTIONS.register("avelociraptorkilledfiveticksbeforeitsbitedoesnodamage",
                () -> BodyRuleGameTests::aVelociraptorKilledFiveTicksBeforeItsBiteDoesNoDamage);
        TEST_FUNCTIONS.register("adyinganimalhasnopathandnorunningbehaviourinthenexttick",
                () -> BodyRuleGameTests::aDyingAnimalHasNoPathAndNoRunningBehaviourInTheNextTick);
        TEST_FUNCTIONS.register("adyinganimaldropsapaththatnobehaviourstarted",
                () -> BodyRuleGameTests::aDyingAnimalDropsAPathThatNoBehaviourStarted);
        TEST_FUNCTIONS.register("adinosaurstickdoesnotpushasleepingvillager",
                () -> BodyRuleGameTests::aDinosaursTickDoesNotPushASleepingVillager);
        TEST_FUNCTIONS.register("arestendsexactlyatthemaximumofthestamina",
                () -> BodyRuleGameTests::aRestEndsExactlyAtTheMaximumOfTheStamina);
        // F1.15 D4: an act lasts as long as its clip.
        TEST_FUNCTIONS.register("theliedownlastsaslongasitsclip",
                () -> ClipLengthGameTests::theLieDownLastsAsLongAsItsClip);
        TEST_FUNCTIONS.register("amodelwithnolengthkeepstodaystime",
                () -> ClipLengthGameTests::aModelWithNoLengthKeepsTodaysTime);
        TEST_FUNCTIONS.register("thevariantreachesaclientwithitsmeal",
                () -> ClipLengthGameTests::theVariantReachesAClientWithItsMeal);
        // F2.1: the prey lists and the clade tags.
        TEST_FUNCTIONS.register("ahungrytyrannosaurushuntsatriceratopsandnotavelociraptor",
                () -> PreyGameTests::aHungryTyrannosaurusHuntsATriceratopsAndNotAVelociraptor);
        TEST_FUNCTIONS.register("astarvingtyrannosaurushuntsavelociraptor",
                () -> PreyGameTests::aStarvingTyrannosaurusHuntsAVelociraptor);
        TEST_FUNCTIONS.register("ahungrytyrannosaurusdoesnothuntatyrannosaurus",
                () -> PreyGameTests::aHungryTyrannosaurusDoesNotHuntATyrannosaurus);
        TEST_FUNCTIONS.register("atestpackcladeinneverattacksisneverhuntedalsobyastarvinghunter",
                () -> PreyGameTests::aTestPackCladeInNeverAttacksIsNeverHuntedAlsoByAStarvingHunter);
        TEST_FUNCTIONS.register("twoadulttyrannosaurusstillfightovertheirplace",
                () -> PreyGameTests::twoAdultTyrannosaurusStillFightOverTheirPlace);
        TEST_FUNCTIONS.register("atestpackcladekeepsahungrytyrannosaurusoffapigandanabsentmodentryloadswithnoerror",
                () -> PreyGameTests::aTestPackCladeKeepsAHungryTyrannosaurusOffAPigAndAnAbsentModEntryLoadsWithNoError);
        TEST_FUNCTIONS.register("apigintwocladetagshasnocladeandlogsonewarning",
                () -> PreyGameTests::aPigInTwoCladeTagsHasNoCladeAndLogsOneWarning);
        TEST_FUNCTIONS.register("apigthatentersanavoidedcladeduringahuntisdroppedwithin20ticks",
                () -> PreyGameTests::aPigThatEntersAnAvoidedCladeDuringAHuntIsDroppedWithin20Ticks);
        TEST_FUNCTIONS.register("ahungrytyrannosaurusstillhuntsacowandasurvivalplayer",
                () -> PreyGameTests::aHungryTyrannosaurusStillHuntsACowAndASurvivalPlayer);
        TEST_FUNCTIONS.register("afeederwithonlywheatdoesnotstopahunt",
                () -> PreyGameTests::aFeederWithOnlyWheatDoesNotStopAHunt);
        TEST_FUNCTIONS.register("afeederwithmeatstillstopsahunt",
                () -> PreyGameTests::aFeederWithMeatStillStopsAHunt);
        // F2.3: a carnivore whose diet holds no meat.
        TEST_FUNCTIONS.register("acarnivoreclasswithaplantdietstartsnohunt",
                () -> PreyGameTests::aCarnivoreClassWithAPlantDietStartsNoHunt);
        TEST_FUNCTIONS.register("adietthatlosesitsmeatatareloadendsthehuntingflag",
                () -> PreyGameTests::aDietThatLosesItsMeatAtAReloadEndsTheHuntingFlag);
        TEST_FUNCTIONS.register("achasethatcannotsucceedendswhenthestaminaisempty",
                () -> PreyGameTests::aChaseThatCannotSucceedEndsWhenTheStaminaIsEmpty);
        TEST_FUNCTIONS.register("ahunterthatgaveupstartsnohuntuntilitsrestends",
                () -> PreyGameTests::aHunterThatGaveUpStartsNoHuntUntilItsRestEnds);
        TEST_FUNCTIONS.register("astarvinghuntergivesupatthesametickandhuntsagainwhenitisnolongertired",
                () -> PreyGameTests::aStarvingHunterGivesUpAtTheSameTickAndHuntsAgainWhenItIsNoLongerTired);
        TEST_FUNCTIONS.register("astarvinganimalthatisnottiredstillgetsupatonce",
                () -> PreyGameTests::aStarvingAnimalThatIsNotTiredStillGetsUpAtOnce);
        TEST_FUNCTIONS.register("thefightoftwotyrannosaurusdoesnotendatanemptybar",
                () -> PreyGameTests::theFightOfTwoTyrannosaurusDoesNotEndAtAnEmptyBar);
        // F1.15 D10c: a starving animal breaks no fence.
        TEST_FUNCTIONS.register("astarvinghunterleavespreybehindafence",
                () -> PreyGameTests::aStarvingHunterLeavesPreyBehindAFence);
        TEST_FUNCTIONS.register("astarvinghunterleavesatrustedplayerbehindafence",
                () -> PreyGameTests::aStarvingHunterLeavesATrustedPlayerBehindAFence);
        TEST_FUNCTIONS.register("afedhuntersparesatrustedplayer",
                () -> PreyGameTests::aFedHunterSparesATrustedPlayer);
        TEST_FUNCTIONS.register("astarvingweakhuntersparesatrustedplayer",
                () -> PreyGameTests::aStarvingWeakHunterSparesATrustedPlayer);
        TEST_FUNCTIONS.register("astarvingstronghuntertakesatrustedplayerintheopen",
                () -> PreyGameTests::aStarvingStrongHunterTakesATrustedPlayerInTheOpen);
        TEST_FUNCTIONS.register("astarvinganimaldoesnotbreakafence",
                () -> FenceGameTests::aStarvingAnimalDoesNotBreakAFence);
        TEST_FUNCTIONS.register("allneedsatzerogivenopaththroughafence",
                () -> FenceGameTests::allNeedsAtZeroGiveNoPathThroughAFence);
        // F1.15: a hunter with no way to its prey.
        TEST_FUNCTIONS.register("ahunterwithnowaytoitspreygivesuptensecondsafteritsfirstpath",
                () -> PreyGameTests::aHunterWithNoWayToItsPreyGivesUpTenSecondsAfterItsFirstPath);
        TEST_FUNCTIONS.register("ahunterthatgetsawaytoitspreyintimehuntson",
                () -> PreyGameTests::aHunterThatGetsAWayToItsPreyInTimeHuntsOn);
        // F2.1: babies follow a parent.
        TEST_FUNCTIONS.register("ababyfollowsitsparentandstopsthreeblocksaway",
                () -> BabyGameTests::aBabyFollowsItsParentAndStopsThreeBlocksAway);
        TEST_FUNCTIONS.register("ahatchlingdoesnotloseaparentthatwalksfaster",
                () -> BabyGameTests::aHatchlingDoesNotLoseAParentThatWalksFaster);
        TEST_FUNCTIONS.register("ahungrycalfleavesitsstandingparentforafeeder",
                () -> BabyGameTests::aHungryCalfLeavesItsStandingParentForAFeeder);
        TEST_FUNCTIONS.register("ahungrycalfleavesitsstandingparentforacarcass",
                () -> BabyGameTests::aHungryCalfLeavesItsStandingParentForACarcass);
        TEST_FUNCTIONS.register("acalfwithnowaytoitsparenttriesonlynowandthen",
                () -> BabyGameTests::aCalfWithNoWayToItsParentTriesOnlyNowAndThen);
        TEST_FUNCTIONS.register("ababystopsfollowingbeyondsixteenblocks",
                () -> BabyGameTests::aBabyStopsFollowingBeyondSixteenBlocks);
        TEST_FUNCTIONS.register("ababydoesnotfollowaparenttenblocksabove",
                () -> BabyGameTests::aBabyDoesNotFollowAParentTenBlocksAbove);
        TEST_FUNCTIONS.register("abrachiosauruscalfstopsbesideitsparent",
                () -> BabyGameTests::aBrachiosaurusCalfStopsBesideItsParent);
        TEST_FUNCTIONS.register("thesamewithscalemodeoff",
                () -> BabyGameTests::theSameWithScaleModeOff);
        TEST_FUNCTIONS.register("acalfbelowitsparentonastairstopsbesideit",
                () -> BabyGameTests::aCalfBelowItsParentOnAStairStopsBesideIt);
        TEST_FUNCTIONS.register("acalfdoesnotwalkintoaparentthatwentupsixblocks",
                () -> BabyGameTests::aCalfDoesNotWalkIntoAParentThatWentUpSixBlocks);
        TEST_FUNCTIONS.register("twocalvesofoneparentpart",
                () -> BabyGameTests::twoCalvesOfOneParentPart);
        TEST_FUNCTIONS.register("ayoungcarnivoregetsnohuntingmemory",
                () -> BabyGameTests::aYoungCarnivoreGetsNoHuntingMemory);
        TEST_FUNCTIONS.register("ahungryherbivoredoesnotroamonahunt",
                () -> BabyGameTests::aHungryHerbivoreDoesNotRoamOnAHunt);
        TEST_FUNCTIONS.register("ahatchlinggetshungryasfastasanadult",
                () -> BabyGameTests::aHatchlingGetsHungryAsFastAsAnAdult);
        TEST_FUNCTIONS.register("ahungryyoungcarnivorebesideapigdoesnotattackitandeatsfromameatfeeder",
                () -> BabyGameTests::aHungryYoungCarnivoreBesideAPigDoesNotAttackItAndEatsFromAMeatFeeder);
        TEST_FUNCTIONS.register("ahungryyoungcarnivoreeatsfromacarcass",
                () -> BabyGameTests::aHungryYoungCarnivoreEatsFromACarcass);
        TEST_FUNCTIONS.register("ayounganimalstarvesatthesamedayasanadult",
                () -> BabyGameTests::aYoungAnimalStarvesAtTheSameDayAsAnAdult);
        TEST_FUNCTIONS.register("aplacedeggisdrawnfrom48blocks",
                () -> BabyGameTests::aPlacedEggIsDrawnFrom48Blocks);
        TEST_FUNCTIONS.register("asummonedparentgetsayoungofitsowntype",
                () -> BabyGameTests::aSummonedParentGetsAYoungOfItsOwnType);
        // F2.1: a lab hatchling has a home.
        TEST_FUNCTIONS.register("alabhatchlingwithnoadultstayswithineightblocksofitshatchpoint",
                () -> LabHatchlingGameTests::aLabHatchlingWithNoAdultStaysWithinEightBlocksOfItsHatchPoint);
        TEST_FUNCTIONS.register("alabhatchlingeatsinsideitshomewhenanearerfeederisoutside",
                () -> LabHatchlingGameTests::aLabHatchlingEatsInsideItsHomeWhenANearerFeederIsOutside);
        TEST_FUNCTIONS.register("alabhatchlingdrinksinsideitshomewhennearerwaterisoutside",
                () -> LabHatchlingGameTests::aLabHatchlingDrinksInsideItsHomeWhenNearerWaterIsOutside);
        TEST_FUNCTIONS.register("aroutethatleavestheeightblocksstopsattheedge",
                () -> LabHatchlingGameTests::aRouteThatLeavesTheEightBlocksStopsAtTheEdge);
        TEST_FUNCTIONS.register("alabhatchlingcountsasalonefromitsfirsttickandafteraload",
                () -> LabHatchlingGameTests::aLabHatchlingCountsAsAloneFromItsFirstTickAndAfterALoad);
        TEST_FUNCTIONS.register("alabhatchlingwithanadultofitsspeciesnearwalkstothefeeder",
                () -> LabHatchlingGameTests::aLabHatchlingWithAnAdultOfItsSpeciesNearWalksToTheFeeder);
        TEST_FUNCTIONS.register("alabhatchlingpasttheyoungbandisfreeandnotalone",
                () -> LabHatchlingGameTests::aLabHatchlingPastTheYoungBandIsFreeAndNotAlone);
        TEST_FUNCTIONS.register("alabhatchlingpushedtwelveblocksoutwalksbackinside",
                () -> LabHatchlingGameTests::aLabHatchlingPushedTwelveBlocksOutWalksBackInside);
        TEST_FUNCTIONS.register("alabhatchlingbehindawallwalksroundittoitshome",
                () -> LabHatchlingGameTests::aLabHatchlingBehindAWallWalksRoundItToItsHome);
        TEST_FUNCTIONS.register("alabhatchlingwithnowayhometriesagainlater",
                () -> LabHatchlingGameTests::aLabHatchlingWithNoWayHomeTriesAgainLater);
        TEST_FUNCTIONS.register("alabhatchlingremembersnowayhomethroughanotherwalk",
                () -> LabHatchlingGameTests::aLabHatchlingRemembersNoWayHomeThroughAnotherWalk);
        TEST_FUNCTIONS.register("athirstylabhatchlingbehindawallwalksroundittothewater",
                () -> LabHatchlingGameTests::aThirstyLabHatchlingBehindAWallWalksRoundItToTheWater);
        TEST_FUNCTIONS.register("thefirstpassofalabhatchlingkeepsitsadult",
                () -> LabHatchlingGameTests::theFirstPassOfALabHatchlingKeepsItsAdult);
        TEST_FUNCTIONS.register("alabhatchlinginanotherdimensionisnotalone",
                () -> LabHatchlingGameTests::aLabHatchlingInAnotherDimensionIsNotAlone);
        TEST_FUNCTIONS.register("thehatchpointsurvivessaveandload",
                () -> LabHatchlingGameTests::theHatchPointSurvivesSaveAndLoad);
        // F2.2: a young and the adult that it follows.
        TEST_FUNCTIONS.register("ababybelowaquarterstillfollowsitsparentasbefore",
                () -> YoungFollowGameTests::aBabyBelowAQuarterStillFollowsItsParentAsBefore);
        TEST_FUNCTIONS.register("ayoungchangestoitsparentwhenthatisinreach",
                () -> YoungFollowGameTests::aYoungChangesToItsParentWhenThatIsInReach);
        TEST_FUNCTIONS.register("aparentbehindawallwinsoverastrangerinsight",
                () -> YoungFollowGameTests::aParentBehindAWallWinsOverAStrangerInSight);
        TEST_FUNCTIONS.register("alabhatchlingfollowsthenearestadultofitsspecies",
                () -> YoungFollowGameTests::aLabHatchlingFollowsTheNearestAdultOfItsSpecies);
        TEST_FUNCTIONS.register("ayoungtakesnoadultbehindawallorfiveblocksabove",
                () -> YoungFollowGameTests::aYoungTakesNoAdultBehindAWallOrFiveBlocksAbove);
        TEST_FUNCTIONS.register("ayoungtwentyblocksbehindkeepsitsadult",
                () -> YoungFollowGameTests::aYoungTwentyBlocksBehindKeepsItsAdult);
        TEST_FUNCTIONS.register("ayoungtakesanotheradultwhenitsownisoutofreach",
                () -> YoungFollowGameTests::aYoungTakesAnotherAdultWhenItsOwnIsOutOfReach);
        TEST_FUNCTIONS.register("thebondofayoungendswhenitismorethanhalfgrown",
                () -> YoungFollowGameTests::theBondOfAYoungEndsWhenItIsMoreThanHalfGrown);
        TEST_FUNCTIONS.register("alonegallimimuswithayoungwandersroundanoakfenceandnotoverit",
                () -> YoungFollowGameTests::aLoneGallimimusWithAYoungWandersRoundAnOakFenceAndNotOverIt);
        TEST_FUNCTIONS.register("agallimimusjumpsafencetodrinkandgoesbacktoitsyoung",
                () -> YoungFollowGameTests::aGallimimusJumpsAFenceToDrinkAndGoesBackToItsYoung);
        TEST_FUNCTIONS.register("ayoungwaitswhileitsparentcomesbacktoitoverafence",
                () -> YoungFollowGameTests::aYoungWaitsWhileItsParentComesBackToItOverAFence);
        TEST_FUNCTIONS.register("anadultwithnowaybacktoitsyoungtriesagainlater",
                () -> YoungFollowGameTests::anAdultWithNoWayBackToItsYoungTriesAgainLater);
        TEST_FUNCTIONS.register("aloneparentthatjumpedafencetodrinkcomesbacktoayoungthatleansonit",
                () -> YoungFollowGameTests::aLoneParentThatJumpedAFenceToDrinkComesBackToAYoungThatLeansOnIt);
        TEST_FUNCTIONS.register("alonebrachiosaurusthatsteppedoverabanktodrinkcomesbacktoitsyoungbelowit",
                () -> YoungFollowGameTests::aLoneBrachiosaurusThatSteppedOverABankToDrinkComesBackToItsYoungBelowIt);
        // F2.2: animals that live on their own.
        TEST_FUNCTIONS.register("eachspecieslivesadayalone",
                () -> LoneAnimalGameTests::eachSpeciesLivesADayAlone);
        TEST_FUNCTIONS.register("ayoungstillfollowsanadult",
                () -> LoneAnimalGameTests::aYoungStillFollowsAnAdult);
        TEST_FUNCTIONS.register("alonehunterstillhunts",
                () -> LoneAnimalGameTests::aLoneHunterStillHunts);
        TEST_FUNCTIONS.register("ahungryraptornolongersharesitstarget",
                () -> LoneAnimalGameTests::aHungryRaptorNoLongerSharesItsTarget);
        TEST_FUNCTIONS.register("thebondofayoungendswhenoneofthetwochangesdimension",
                () -> LoneAnimalGameTests::theBondOfAYoungEndsWhenOneOfTheTwoChangesDimension);
        // F2.1: the Debug Stick and the operator commands spawn, watch and preset.
        TEST_FUNCTIONS.register("thestickshowsneedandactivitytoitsholderonly",
                () -> DebugToolGameTests::theStickShowsNeedAndActivityToItsHolderOnly);
        TEST_FUNCTIONS.register("asurvivalplayerwithnopermissiongetsnothing",
                () -> DebugToolGameTests::aSurvivalPlayerWithNoPermissionGetsNothing);
        TEST_FUNCTIONS.register("athirstyrestinganimalshowsthirstandrest",
                () -> DebugToolGameTests::aThirstyRestingAnimalShowsThirstAndRest);
        TEST_FUNCTIONS.register("eachladderactivityhasexactlyoneconstantandreadsback",
                () -> DebugToolGameTests::eachLadderActivityHasExactlyOneConstantAndReadsBack);
        TEST_FUNCTIONS.register("spawnmakesoneadultwiththegenesofthetag",
                () -> DebugToolGameTests::spawnMakesOneAdultWithTheGenesOfTheTag);
        TEST_FUNCTIONS.register("spawnwithgrowthoffisstillanadult",
                () -> DebugToolGameTests::spawnWithGrowthOffIsStillAnAdult);
        TEST_FUNCTIONS.register("eachbadtaggivesnoentityandnamesitsfield",
                () -> DebugToolGameTests::eachBadTagGivesNoEntityAndNamesItsField);
        TEST_FUNCTIONS.register("apigmentconditionunderthewronggeneisrefused",
                () -> DebugToolGameTests::aPigmentConditionUnderTheWrongGeneIsRefused);
        TEST_FUNCTIONS.register("apigmentconditionunderitsowngenespawns",
                () -> DebugToolGameTests::aPigmentConditionUnderItsOwnGeneSpawns);
        TEST_FUNCTIONS.register("thedatamergelinemakesananimalhungry",
                () -> DebugToolGameTests::theDataMergeLineMakesAnAnimalHungry);
        TEST_FUNCTIONS.register("spawnunderalowroofgivesanerrorandnoentity",
                () -> DebugToolGameTests::spawnUnderALowRoofGivesAnErrorAndNoEntity);
        TEST_FUNCTIONS.register("spawnunderaroofoffourteenblocksstands",
                () -> DebugToolGameTests::spawnUnderARoofOfFourteenBlocksStands);
        TEST_FUNCTIONS.register("atyrannosauruswithasizegeneofplus20needsitsrealheight",
                () -> DebugToolGameTests::aTyrannosaurusWithASizeGeneOfPlus20NeedsItsRealHeight);
        TEST_FUNCTIONS.register("aspawnedfemaledilophosaurusistenpercenttaller",
                () -> DebugToolGameTests::aSpawnedFemaleDilophosaurusIsTenPercentTaller);
        TEST_FUNCTIONS.register("theotherspeciesareequal",
                () -> DebugToolGameTests::theOtherSpeciesAreEqual);
        TEST_FUNCTIONS.register("thesizestaysafterareloadandaftergrowth",
                () -> DebugToolGameTests::theSizeStaysAfterAReloadAndAfterGrowth);
        TEST_FUNCTIONS.register("theroomtestusestherealsize",
                () -> DebugToolGameTests::theRoomTestUsesTheRealSize);
        TEST_FUNCTIONS.register("alosingeggliesstillforgood",
                () -> PlacedEggGameTests::aLosingEggLiesStillForGood);
        TEST_FUNCTIONS.register("alosingeggisdecidedinthetickofitsplacing",
                () -> PlacedEggGameTests::aLosingEggIsDecidedInTheTickOfItsPlacing);
        TEST_FUNCTIONS.register("ahitonalosingegggivesonecrackedegg",
                () -> PlacedEggGameTests::aHitOnALosingEggGivesOneCrackedEgg);
        TEST_FUNCTIONS.register("alosingeggcountsonceonitsdrive",
                () -> PlacedEggGameTests::aLosingEggCountsOnceOnItsDrive);
        TEST_FUNCTIONS.register("awinnerthatispickedupissuretohatch",
                () -> PlacedEggGameTests::aWinnerThatIsPickedUpIsSureToHatch);
        TEST_FUNCTIONS.register("acreativeeggwithafailingidhatches",
                () -> PlacedEggGameTests::aCreativeEggWithAFailingIdHatches);
        TEST_FUNCTIONS.register("anoldbrokeneggloadsbrokenandisnotcountedagain",
                () -> PlacedEggGameTests::anOldBrokenEggLoadsBrokenAndIsNotCountedAgain);
        TEST_FUNCTIONS.register("anoldeggwithnooutcomedecidesatitsfirsttick",
                () -> PlacedEggGameTests::anOldEggWithNoOutcomeDecidesAtItsFirstTick);
        TEST_FUNCTIONS.register("aneggwithnospeciesrecordwaitsandthendecides",
                () -> PlacedEggGameTests::anEggWithNoSpeciesRecordWaitsAndThenDecides);
        TEST_FUNCTIONS.register("awinnerhatchesthesamebabyasbefore",
                () -> PlacedEggGameTests::aWinnerHatchesTheSameBabyAsBefore);
        TEST_FUNCTIONS.register("asureeggignoresafailingriskroll",
                () -> IncubatorRunGameTests::aSureEggIgnoresAFailingRiskRoll);
        TEST_FUNCTIONS.register("asureeggdiesafterfiveminuteswithnopower",
                () -> IncubatorRunGameTests::aSureEggDiesAfterFiveMinutesWithNoPower);
        TEST_FUNCTIONS.register("aneggfromthetabgoesonthebed",
                () -> IncubatorGameTests::anEggFromTheTabGoesOnTheBed);
        TEST_FUNCTIONS.register("presetreadsthewatchedanimalfirst",
                () -> DebugToolGameTests::presetReadsTheWatchedAnimalFirst);
        TEST_FUNCTIONS.register("andtheanimalinsightwithnowatch",
                () -> DebugToolGameTests::andTheAnimalInSightWithNoWatch);
        TEST_FUNCTIONS.register("watchclearandtheremovaloftheanimalendthewatch",
                () -> DebugToolGameTests::watchClearAndTheRemovalOfTheAnimalEndTheWatch);
        TEST_FUNCTIONS.register("watchtakesapartofthebodyforitsanimal",
                () -> DebugToolGameTests::watchTakesAPartOfTheBodyForItsAnimal);
        // F2.1: the attack target of the animals.
        TEST_FUNCTIONS.register("everyvanillalivingtypehasitspreykind",
                () -> TargetGameTests::everyVanillaLivingTypeHasItsPreyKind);
        TEST_FUNCTIONS.register("novanillaanimalistoostrongforavelociraptor",
                () -> TargetGameTests::noVanillaAnimalIsTooStrongForAVelociraptor);
        TEST_FUNCTIONS.register("aplayerinfulldiamondarmourwithadiamondswordistoostrongforavelociraptorthatdoesnotstarve",
                () -> TargetGameTests::aPlayerInFullDiamondArmourWithADiamondSwordIsTooStrongForAVelociraptorThatDoesNotStarve);
        TEST_FUNCTIONS.register("aplayerinfulldiamondarmourwithadiamondswordishuntedbyastarvingone",
                () -> TargetGameTests::aPlayerInFullDiamondArmourWithADiamondSwordIsHuntedByAStarvingOne);
        TEST_FUNCTIONS.register("anirongolemisneverhuntedbyatyrannosaurus",
                () -> TargetGameTests::anIronGolemIsNeverHuntedByATyrannosaurus);
        TEST_FUNCTIONS.register("ahungryvelociraptorhuntsapig",
                () -> TargetGameTests::aHungryVelociraptorHuntsAPig);
        TEST_FUNCTIONS.register("ahungryvelociraptorhuntsacow",
                () -> TargetGameTests::aHungryVelociraptorHuntsACow);
        TEST_FUNCTIONS.register("ahungryvelociraptorhuntsasheep",
                () -> TargetGameTests::aHungryVelociraptorHuntsASheep);
        TEST_FUNCTIONS.register("ahungryvelociraptorhuntsarabbit",
                () -> TargetGameTests::aHungryVelociraptorHuntsARabbit);
        TEST_FUNCTIONS.register("ahungryvelociraptorhuntsavillager",
                () -> TargetGameTests::aHungryVelociraptorHuntsAVillager);
        TEST_FUNCTIONS.register("ahungrydilophosaurushuntsapig",
                () -> TargetGameTests::aHungryDilophosaurusHuntsAPig);
        TEST_FUNCTIONS.register("ahungrydilophosaurushuntsachicken",
                () -> TargetGameTests::aHungryDilophosaurusHuntsAChicken);
        TEST_FUNCTIONS.register("ahungrydilophosaurushuntsagoat",
                () -> TargetGameTests::aHungryDilophosaurusHuntsAGoat);
        TEST_FUNCTIONS.register("ahungrydilophosaurushuntsavillager",
                () -> TargetGameTests::aHungryDilophosaurusHuntsAVillager);
        TEST_FUNCTIONS.register("ahungrytyrannosaurushuntsahorse",
                () -> TargetGameTests::aHungryTyrannosaurusHuntsAHorse);
        TEST_FUNCTIONS.register("ahungryvelociraptornexttoazombieasnowgolemandanarmourstandgetsnoattacktarget",
                () -> TargetGameTests::aHungryVelociraptorNextToAZombieASnowGolemAndAnArmourStandGetsNoAttackTarget);
        TEST_FUNCTIONS.register("ahungryherbivorenexttoapiggetsnoattacktarget",
                () -> TargetGameTests::aHungryHerbivoreNextToAPigGetsNoAttackTarget);
        TEST_FUNCTIONS.register("ayoungofeachspecieshitbyasurvivalplayernevertargetstheplayer",
                () -> TargetGameTests::aYoungOfEachSpeciesHitByASurvivalPlayerNeverTargetsThePlayer);
        TEST_FUNCTIONS.register("ahungryyoungcarnivorenexttoaplayergetsnoattacktarget",
                () -> TargetGameTests::aHungryYoungCarnivoreNextToAPlayerGetsNoAttackTarget);
        TEST_FUNCTIONS.register("ahungryadultvelociraptordoesnothuntavelociraptoralsowhenitstarves",
                () -> TargetGameTests::aHungryAdultVelociraptorDoesNotHuntAVelociraptorAlsoWhenItStarves);
        TEST_FUNCTIONS.register("astarvingtyrannosaurushuntsanothertyrannosaurusandnotitsfamily",
                () -> TargetGameTests::aStarvingTyrannosaurusHuntsAnotherTyrannosaurusAndNotItsFamily);
        TEST_FUNCTIONS.register("ahungrysummonedtyrannosaurushuntsasummonedtriceratops",
                () -> TargetGameTests::aHungrySummonedTyrannosaurusHuntsASummonedTriceratops);
        TEST_FUNCTIONS.register("ahungryhatchedvelociraptordoesnothuntasummonedvelociraptor",
                () -> TargetGameTests::aHungryHatchedVelociraptorDoesNotHuntASummonedVelociraptor);
        TEST_FUNCTIONS.register("abitelandsonatargetthatmovesawayatsprintspeed",
                () -> TargetGameTests::aBiteLandsOnATargetThatMovesAwayAtSprintSpeed);
        TEST_FUNCTIONS.register("avelociraptorcatchesarunnerwithaleadofsixblocks",
                () -> TargetGameTests::aVelociraptorCatchesARunnerWithALeadOfSixBlocks);
        TEST_FUNCTIONS.register("astartedbitelandsonatargethalfablockbeyonditsreach",
                () -> TargetGameTests::aStartedBiteLandsOnATargetHalfABlockBeyondItsReach);
        TEST_FUNCTIONS.register("astartedbitemissesatargettwoblocksbeyonditsreach",
                () -> TargetGameTests::aStartedBiteMissesATargetTwoBlocksBeyondItsReach);
        TEST_FUNCTIONS.register("abitestilltakestwentyticks",
                () -> TargetGameTests::aBiteStillTakesTwentyTicks);
        TEST_FUNCTIONS.register("ahunterasksforthefencelast",
                () -> TargetGameTests::aHunterAsksForTheFenceLast);
        TEST_FUNCTIONS.register("ahunterjudgeseachscanonce",
                () -> TargetGameTests::aHunterJudgesEachScanOnce);
        TEST_FUNCTIONS.register("apostbetweenhunterandpreyisseenateachdistance",
                () -> TargetGameTests::aPostBetweenHunterAndPreyIsSeenAtEachDistance);
        TEST_FUNCTIONS.register("anenclosurelineintolandthatisnotloadedloadsnochunk",
                () -> TargetGameTests::anEnclosureLineIntoLandThatIsNotLoadedLoadsNoChunk);
        TEST_FUNCTIONS.register("ahunterthatlosesitspreyatafenceendsitsattackpose",
                () -> TargetGameTests::aHunterThatLosesItsPreyAtAFenceEndsItsAttackPose);
        TEST_FUNCTIONS.register("ahuntthatdoesnotstartleavesnowishtobreakafence",
                () -> TargetGameTests::aHuntThatDoesNotStartLeavesNoWishToBreakAFence);
        // F2.13, built early: the search for water and feeders.
        TEST_FUNCTIONS.register("thesearchfindstheblockofaplainscan",
                () -> NearestBlockGameTests::theSearchFindsTheBlockOfAPlainScan);
        TEST_FUNCTIONS.register("oftwoequallynearblockstheplainscansfirstonewins",
                () -> NearestBlockGameTests::ofTwoEquallyNearBlocksThePlainScansFirstOneWins);
        TEST_FUNCTIONS.register("ablockoutsidetheboxisnotfound",
                () -> NearestBlockGameTests::aBlockOutsideTheBoxIsNotFound);
        TEST_FUNCTIONS.register("thesearchloadsnolandandstaysintheworld",
                () -> NearestBlockGameTests::theSearchLoadsNoLandAndStaysInTheWorld);
        TEST_FUNCTIONS.register("afedanimalforgetsthefencesafteronescan",
                () -> NearestBlockGameTests::aFedAnimalForgetsTheFencesAfterOneScan);
        TEST_FUNCTIONS.register("ahungryhunterknowsitsfeederinitsfirsttick",
                () -> NearestBlockGameTests::aHungryHunterKnowsItsFeederInItsFirstTick);
        TEST_FUNCTIONS.register("eachanimalkeepsatickofitsowntoscan",
                () -> NearestBlockGameTests::eachAnimalKeepsATickOfItsOwnToScan);
        // F2.1: the one test for an attack target.
        TEST_FUNCTIONS.register("atargetcountsbelow35blocksfromfeettofeet",
                () -> ValidTargetGameTests::aTargetCountsBelow35BlocksFromFeetToFeet);
        TEST_FUNCTIONS.register("atargetinanotherworlddoesnotcount",
                () -> ValidTargetGameTests::aTargetInAnotherWorldDoesNotCount);
        TEST_FUNCTIONS.register("adeadaremovedandacreativetargetdonotcount",
                () -> ValidTargetGameTests::aDeadARemovedAndACreativeTargetDoNotCount);
        TEST_FUNCTIONS.register("avelociraptorkeepsatarget1blockinsideitsrangeanddropsit1blockoutside",
                () -> ValidTargetGameTests::aVelociraptorKeepsATarget1BlockInsideItsRangeAndDropsIt1BlockOutside);
        TEST_FUNCTIONS.register("avelociraptordropsatargetthatdies",
                () -> ValidTargetGameTests::aVelociraptorDropsATargetThatDies);
        TEST_FUNCTIONS.register("avelociraptordropsatargetthatleavestheworld",
                () -> ValidTargetGameTests::aVelociraptorDropsATargetThatLeavesTheWorld);
        TEST_FUNCTIONS.register("avelociraptordropsaplayerwhogoestocreative",
                () -> ValidTargetGameTests::aVelociraptorDropsAPlayerWhoGoesToCreative);
        TEST_FUNCTIONS.register("preythatrunsoutoftherangeisletgo",
                () -> ValidTargetGameTests::preyThatRunsOutOfTheRangeIsLetGo);
        TEST_FUNCTIONS.register("therangeholdsforafighttoo",
                () -> ValidTargetGameTests::theRangeHoldsForAFightToo);
        TEST_FUNCTIONS.register("ahungryvelociraptorleavesacreativeplayeralone",
                () -> ValidTargetGameTests::aHungryVelociraptorLeavesACreativePlayerAlone);
        TEST_FUNCTIONS.register("ahuntstartsat34blocksandnotat36",
                () -> ValidTargetGameTests::aHuntStartsAt34BlocksAndNotAt36);
        TEST_FUNCTIONS.register("aspeciesrulethatallowseverythingkeepsnolosttarget",
                () -> ValidTargetGameTests::aSpeciesRuleThatAllowsEverythingKeepsNoLostTarget);
        TEST_FUNCTIONS.register("onpeacefulahuntergoesafteraplayerasonnormal",
                () -> ValidTargetGameTests::onPeacefulAHunterGoesAfterAPlayerAsOnNormal);
        // F2.1: the path search on land and the drop limits.
        TEST_FUNCTIONS.register("atriceratopshatchlingwalksontoabottomslabandupaoneblockrise",
                () -> LandPathGameTests::aTriceratopsHatchlingWalksOntoABottomSlabAndUpAOneBlockRise);
        TEST_FUNCTIONS.register("atriceratopshatchlingfindsnopathupablockwithacarpetortwosnowlayers",
                () -> LandPathGameTests::aTriceratopsHatchlingFindsNoPathUpABlockWithACarpetOrTwoSnowLayers);
        TEST_FUNCTIONS.register("anadultbrachiosaurusreachesfoodonatwoandahalfblockbank",
                () -> LandPathGameTests::anAdultBrachiosaurusReachesFoodOnATwoAndAHalfBlockBank);
        TEST_FUNCTIONS.register("ananimalwithastepoftwoandahalfreachesatwoandahalfblockbank",
                () -> LandPathGameTests::anAnimalWithAStepOfTwoAndAHalfReachesATwoAndAHalfBlockBank);
        TEST_FUNCTIONS.register("ananimalwithastepoftwoandahalfdoesnotreachfoodonathreeblockbank",
                () -> LandPathGameTests::anAnimalWithAStepOfTwoAndAHalfDoesNotReachFoodOnAThreeBlockBank);
        TEST_FUNCTIONS.register("acolumnunderanoverhanggivesnorise",
                () -> LandPathGameTests::aColumnUnderAnOverhangGivesNoRise);
        TEST_FUNCTIONS.register("atyrannosaurusfindsnopathoveraoneblockrisetoppedbyanoakfence",
                () -> LandPathGameTests::aTyrannosaurusFindsNoPathOverAOneBlockRiseToppedByAnOakFence);
        TEST_FUNCTIONS.register("astepontoablockwithagapisnottaken",
                () -> LandPathGameTests::aStepOntoABlockWithAGapIsNotTaken);
        TEST_FUNCTIONS.register("anoakfenceastonewallaclosedgateandanelectricpostarefencelikeandstoneisnot",
                () -> LandPathGameTests::anOakFenceAStoneWallAClosedGateAndAnElectricPostAreFenceLikeAndStoneIsNot);
        TEST_FUNCTIONS.register("anadulttyrannosaurusdoesnotpaththroughaonewidegap",
                () -> LandPathGameTests::anAdultTyrannosaurusDoesNotPathThroughAOneWideGap);
        TEST_FUNCTIONS.register("anadultbrachiosaurusreachesafeederinaonewidealcove",
                () -> LandPathGameTests::anAdultBrachiosaurusReachesAFeederInAOneWideAlcove);
        TEST_FUNCTIONS.register("avelociraptorhatchlingwalksthroughanopendoorwithnooverlapwiththepanel",
                () -> LandPathGameTests::aVelociraptorHatchlingWalksThroughAnOpenDoorWithNoOverlapWithThePanel);
        TEST_FUNCTIONS.register("avelociraptordoesnotcatchonthedoorpanel",
                () -> LandPathGameTests::aVelociraptorDoesNotCatchOnTheDoorPanel);
        TEST_FUNCTIONS.register("adoorthatclosestwoblocksaheadstopsthewalkbeforeit",
                () -> LandPathGameTests::aDoorThatClosesTwoBlocksAheadStopsTheWalkBeforeIt);
        TEST_FUNCTIONS.register("acloseddoorgivesnopath",
                () -> LandPathGameTests::aClosedDoorGivesNoPath);
        TEST_FUNCTIONS.register("ahuntergoesdownasixblockedge",
                () -> LandPathGameTests::aHunterGoesDownASixBlockEdge);
        TEST_FUNCTIONS.register("ahunterstaysonasevenblockedge",
                () -> LandPathGameTests::aHunterStaysOnASevenBlockEdge);
        TEST_FUNCTIONS.register("avelociraptordoesnoteatthroughawallorafence",
                () -> FeederReachGameTests::aVelociraptorDoesNotEatThroughAWallOrAFence);
        TEST_FUNCTIONS.register("abrachiosaurusdoesnoteatthroughawallorafence",
                () -> FeederReachGameTests::aBrachiosaurusDoesNotEatThroughAWallOrAFence);
        TEST_FUNCTIONS.register("theeatingreachfollowsthecolumnsofthebody",
                () -> FeederReachGameTests::theEatingReachFollowsTheColumnsOfTheBody);
        TEST_FUNCTIONS.register("ahunterstaysontheedgewhileitspreyrunsalongit",
                () -> LandPathGameTests::aHunterStaysOnTheEdgeWhileItsPreyRunsAlongIt);
        TEST_FUNCTIONS.register("ahuntercatchespreythatfleesataslant",
                () -> PathTurnGameTests::aHunterCatchesPreyThatFleesAtASlant);
        TEST_FUNCTIONS.register("nospeciescirclesaplaceofitspathroundtheendofawall",
                () -> PathTurnGameTests::noSpeciesCirclesAPlaceOfItsPathRoundTheEndOfAWall);
        TEST_FUNCTIONS.register("ahunterrunsroundlava", () -> HuntWayGameTests::aHunterRunsRoundLava);
        TEST_FUNCTIONS.register("ahunterrunsroundfire", () -> HuntWayGameTests::aHunterRunsRoundFire);
        TEST_FUNCTIONS.register("ahunterturnsawayfromflowinglava",
                () -> HuntWayGameTests::aHunterTurnsAwayFromFlowingLava);
        TEST_FUNCTIONS.register("ahunterthrownoffitswayrunsroundthecornerofafire",
                () -> HuntWayGameTests::aHunterThrownOffItsWayRunsRoundTheCornerOfAFire);
        TEST_FUNCTIONS.register("ahunterdoesnotrunbackbeforepreyonastep",
                () -> HuntWayGameTests::aHunterDoesNotRunBackBeforePreyOnAStep);
        TEST_FUNCTIONS.register("ahunterclimbsawindingstairtoitsprey",
                () -> HuntWayGameTests::aHunterClimbsAWindingStairToItsPrey);
        TEST_FUNCTIONS.register("astraightrunendsbeforeeachblockthatapathgoesround",
                () -> HuntWayGameTests::aStraightRunEndsBeforeEachBlockThatAPathGoesRound);
        TEST_FUNCTIONS.register("ananimalthatanotherholdsbackeatsinreach",
                () -> FeederReachGameTests::anAnimalThatAnotherHoldsBackEatsInReach);
        TEST_FUNCTIONS.register("acalmanimalstaysonafourblockedge",
                () -> LandPathGameTests::aCalmAnimalStaysOnAFourBlockEdge);
        TEST_FUNCTIONS.register("acalmanimalgoesdownthreeblocksunhurt",
                () -> LandPathGameTests::aCalmAnimalGoesDownThreeBlocksUnhurt);
        TEST_FUNCTIONS.register("thedroplimitfollowsthehealthofthehunter",
                () -> LandPathGameTests::theDropLimitFollowsTheHealthOfTheHunter);
        TEST_FUNCTIONS.register("awoundedhunterplansnopathoverafourblockedge",
                () -> LandPathGameTests::aWoundedHunterPlansNoPathOverAFourBlockEdge);
        // F2.1: the push by weight.
        TEST_FUNCTIONS.register("onepushgivesachicken0point05andthetriceratopsnothing",
                () -> PushGameTests::onePushGivesAChicken0Point05AndTheTriceratopsNothing);
        TEST_FUNCTIONS.register("onepushgivestwooverlappedgallimimusvanillasvalue",
                () -> PushGameTests::onePushGivesTwoOverlappedGallimimusVanillasValue);
        TEST_FUNCTIONS.register("azombiemovesanadultvelociraptorlessthanathirdasfarasitismoved",
                () -> PushGameTests::aZombieMovesAnAdultVelociraptorLessThanAThirdAsFarAsItIsMoved);
        TEST_FUNCTIONS.register("tenchickensagainstanadulttriceratopsmoveitlessthan0point05blocksin100ticks",
                () -> PushGameTests::tenChickensAgainstAnAdultTriceratopsMoveItLessThan0Point05BlocksIn100Ticks);
        TEST_FUNCTIONS.register("twoadultgallimimusthatoverlappart",
                () -> PushGameTests::twoAdultGallimimusThatOverlapPart);
        TEST_FUNCTIONS.register("ahatchlingamongadultsmovesanddoesnotmovethem",
                () -> PushGameTests::aHatchlingAmongAdultsMovesAndDoesNotMoveThem);
        TEST_FUNCTIONS.register("ahatchlinginitseggisnotpushed",
                () -> PushGameTests::aHatchlingInItsEggIsNotPushed);
        TEST_FUNCTIONS.register("aplacedeggisstillpushed",
                () -> PushGameTests::aPlacedEggIsStillPushed);
        TEST_FUNCTIONS.register("aboatthathitsatriceratopsisstoppedasbyacow",
                () -> PushGameTests::aBoatThatHitsATriceratopsIsStoppedAsByACow);
        // F2.1: young animals reach the water.
        TEST_FUNCTIONS.register("younganimalsdrinkafterastraightwalk",
                () -> BabyGameTests::youngAnimalsDrinkAfterAStraightWalk);
        TEST_FUNCTIONS.register("anadulttyrannosaurusoffthelinewalkstothewateranddrinks",
                () -> BabyGameTests::anAdultTyrannosaurusOffTheLineWalksToTheWaterAndDrinks);
        TEST_FUNCTIONS.register("agallimimusstaysontheedgeabovedeepwater",
                () -> BabyGameTests::aGallimimusStaysOnTheEdgeAboveDeepWater);
        TEST_FUNCTIONS.register("athirstyanimalwithnowaytoitswatertriesonlynowandthen",
                () -> BabyGameTests::aThirstyAnimalWithNoWayToItsWaterTriesOnlyNowAndThen);
        TEST_FUNCTIONS.register("arestingcarcasshasnospeedandfallswhenitsblockgoes",
                () -> CarcassGameTests::aRestingCarcassHasNoSpeedAndFallsWhenItsBlockGoes);
        TEST_FUNCTIONS.register("ahungryvelociraptoreatsacarcassbeforeithuntsapig",
                () -> CarcassChoiceGameTests::aHungryVelociraptorEatsACarcassBeforeItHuntsAPig);
        TEST_FUNCTIONS.register("avelociraptoreatsafreecarcasswhentheneareronesarefencedin",
                () -> CarcassChoiceGameTests
                        ::aVelociraptorEatsAFreeCarcassWhenTheNearerOnesAreFencedIn);
        TEST_FUNCTIONS.register("astarvingtiredvelociraptoreatsfirstandliesdownafter",
                () -> CarcassChoiceGameTests::aStarvingTiredVelociraptorEatsFirstAndLiesDownAfter);
        TEST_FUNCTIONS.register("avelociraptoreatsnocarcassthroughawallorafence",
                () -> CarcassChoiceGameTests::aVelociraptorEatsNoCarcassThroughAWallOrAFence);
        TEST_FUNCTIONS.register("avelociraptorwalksroundawalltoacarcass",
                () -> CarcassChoiceGameTests::aVelociraptorWalksRoundAWallToACarcass);
        TEST_FUNCTIONS.register("fortyvelociraptorsdonotlookforacarcassinonetick",
                () -> CarcassChoiceGameTests::fortyVelociraptorsDoNotLookForACarcassInOneTick);
        TEST_FUNCTIONS.register("atiredhungryswimmergoestothebankbeforeacarcass",
                () -> CarcassChoiceGameTests::aTiredHungrySwimmerGoesToTheBankBeforeACarcass);
        TEST_FUNCTIONS.register("amealendswhenthediethasnomeatanymore",
                () -> CarcassChoiceGameTests::aMealEndsWhenTheDietHasNoMeatAnyMore);
        TEST_FUNCTIONS.register("atyrannosauruseatsatanopenfeederontwosides",
                () -> LandPathGameTests::aTyrannosaurusEatsAtAnOpenFeederOnTwoSides);
        TEST_FUNCTIONS.register("atriceratopseatsatanopenfeederontwosides",
                () -> LandPathGameTests::aTriceratopsEatsAtAnOpenFeederOnTwoSides);
        TEST_FUNCTIONS.register("abrachiosauruseatsatanopenfeederontwosides",
                () -> LandPathGameTests::aBrachiosaurusEatsAtAnOpenFeederOnTwoSides);
        TEST_FUNCTIONS.register("atriceratopseatsanitemafterastraightwalk",
                () -> LandPathGameTests::aTriceratopsEatsAnItemAfterAStraightWalk);
        TEST_FUNCTIONS.register("abrachiosaurusdoesnotgoupabankwithabeamcloseoveritsback",
                () -> LandPathGameTests::aBrachiosaurusDoesNotGoUpABankWithABeamCloseOverItsBack);
        TEST_FUNCTIONS.register("atriceratopshatchlingdoesnotstepontoasunkfence",
                () -> LandPathGameTests::aTriceratopsHatchlingDoesNotStepOntoASunkFence);
        // F2.1: the carcass of a dead dinosaur.
        TEST_FUNCTIONS.register("akilledtriceratopsleavesonecarcassafteritsdeathclip",
                () -> CarcassGameTests::aKilledTriceratopsLeavesOneCarcassAfterItsDeathClip);
        TEST_FUNCTIONS.register("acarcassgoesafter24000ticks",
                () -> CarcassGameTests::aCarcassGoesAfter24000Ticks);
        TEST_FUNCTIONS.register("thecarcassispickable",
                () -> CarcassGameTests::theCarcassIsPickable);
        TEST_FUNCTIONS.register("anewborncarcassisdrawnfrom48blocks",
                () -> CarcassGameTests::aNewbornCarcassIsDrawnFrom48Blocks);
        TEST_FUNCTIONS.register("ausetakesonestageandasecondusewithintentickstakesnone",
                () -> CarcassGameTests::aUseTakesOneStageAndASecondUseWithinTenTicksTakesNone);
        TEST_FUNCTIONS.register("ausedropsoneortworawmeatofthespecies",
                () -> CarcassGameTests::aUseDropsOneOrTwoRawMeatOfTheSpecies);
        TEST_FUNCTIONS.register("ausewithlootingthreedropsfourorfive",
                () -> CarcassGameTests::aUseWithLootingThreeDropsFourOrFive);
        TEST_FUNCTIONS.register("anadventureplayergetsnothingandthecarcasskeepsitspool",
                () -> CarcassGameTests::anAdventurePlayerGetsNothingAndTheCarcassKeepsItsPool);
        TEST_FUNCTIONS.register("asurvivalplayerwithanemptyhandharvests",
                () -> CarcassGameTests::aSurvivalPlayerWithAnEmptyHandHarvests);
        TEST_FUNCTIONS.register("anoffhandusedoesnothing",
                () -> CarcassGameTests::anOffHandUseDoesNothing);
        TEST_FUNCTIONS.register("apacktablecanaskforthetool",
                () -> CarcassGameTests::aPackTableCanAskForTheTool);
        TEST_FUNCTIONS.register("thecarcassofananimalthatdiedonfiregivescookedmeat",
                () -> CarcassGameTests::theCarcassOfAnAnimalThatDiedOnFireGivesCookedMeat);
        TEST_FUNCTIONS.register("ofonekilledwithfireaspecttoo",
                () -> CarcassGameTests::ofOneKilledWithFireAspectToo);
        TEST_FUNCTIONS.register("acarcasssetonfiregivescookedmeatfromthenon",
                () -> CarcassGameTests::aCarcassSetOnFireGivesCookedMeatFromThenOn);
        TEST_FUNCTIONS.register(
                "thelaststageofatyrannosaurusdropsfreshbonesofitssetonestackpertickthengoes",
                () -> CarcassGameTests
                        ::theLastStageOfATyrannosaurusDropsFreshBonesOfItsSetOneStackPerTickThenGoes);
        TEST_FUNCTIONS.register("asaveafterthefirstboneloadswiththesamelistanddropstherest",
                () -> CarcassGameTests::aSaveAfterTheFirstBoneLoadsWithTheSameListAndDropsTheRest);
        TEST_FUNCTIONS.register("acarcassofahalfgrownanimalleavesmeatandnobones",
                () -> CarcassGameTests::aCarcassOfAHalfGrownAnimalLeavesMeatAndNoBones);
        TEST_FUNCTIONS.register("anewborncarcasshasonestageandthengoes",
                () -> CarcassGameTests::aNewbornCarcassHasOneStageAndThenGoes);
        TEST_FUNCTIONS.register("withaminimumgrowthofzeroanewborncarcassleavesbones",
                () -> CarcassGameTests::withAMinimumGrowthOfZeroANewbornCarcassLeavesBones);
        TEST_FUNCTIONS.register("akilledvelociraptordropsnoteeth",
                () -> CarcassGameTests::aKilledVelociraptorDropsNoTeeth);
        TEST_FUNCTIONS.register("abiteshrinksthepoolbyoneshareandfeedsthebiter",
                () -> CarcassGameTests::aBiteShrinksThePoolByOneShareAndFeedsTheBiter);
        TEST_FUNCTIONS.register("ahungryvelociraptorwalkstoacarcassandeats",
                () -> CarcassGameTests::aHungryVelociraptorWalksToACarcassAndEats);
        TEST_FUNCTIONS.register(
                "alonehatchlingeatsthecarcassinsideitshomeandnottheneareroneoutside",
                () -> CarcassGameTests
                        ::aLoneHatchlingEatsTheCarcassInsideItsHomeAndNotTheNearerOneOutside);
        TEST_FUNCTIONS.register("ahungrytriceratopsignoresit",
                () -> CarcassGameTests::aHungryTriceratopsIgnoresIt);
        TEST_FUNCTIONS.register("acarcasssurvivessaveandload",
                () -> CarcassGameTests::aCarcassSurvivesSaveAndLoad);
        TEST_FUNCTIONS.register("adarkenedcarcasshasdarkerlayercolours",
                () -> CarcassGameTests::aDarkenedCarcassHasDarkerLayerColours);
        TEST_FUNCTIONS.register("acarcasskeepsthepigmentgenesandtheskinsetoversaveandload",
                () -> CarcassGameTests::aCarcassKeepsThePigmentGenesAndTheSkinSetOverSaveAndLoad);
        TEST_FUNCTIONS.register("nobloworblastusesupacarcass",
                () -> CarcassGameTests::noBlowOrBlastUsesUpACarcass);
        TEST_FUNCTIONS.register("aburningcarcasslosesnomeat",
                () -> CarcassGameTests::aBurningCarcassLosesNoMeat);
        TEST_FUNCTIONS.register("akilledcarcassgoeswithnodrops",
                () -> CarcassGameTests::aKilledCarcassGoesWithNoDrops);
        TEST_FUNCTIONS.register("acarcasshastheageandthetimeofthedeath",
                () -> CarcassGameTests::aCarcassHasTheAgeAndTheTimeOfTheDeath);
        TEST_FUNCTIONS.register(
                "anadulttriceratopswalksthroughaonedeepriveratninetenthsofitslandspeed",
                () -> WaterGameTests
                        ::anAdultTriceratopsWalksThroughAOneDeepRiverAtNineTenthsOfItsLandSpeed);
        TEST_FUNCTIONS.register("atriceratopshatchlingswimsinitwithnobobbing",
                () -> WaterGameTests::aTriceratopsHatchlingSwimsInItWithNoBobbing);
        TEST_FUNCTIONS.register("fromrestthefeetneverriseabovetheline",
                () -> WaterGameTests::fromRestTheFeetNeverRiseAboveTheLine);
        TEST_FUNCTIONS.register("aswimmermovesonceatick",
                () -> WaterGameTests::aSwimmerMovesOnceATick);
        TEST_FUNCTIONS.register("agallimimuswithwaterline0point35settlesat0point35ofitsheight",
                () -> WaterGameTests::aGallimimusWithWaterline0Point35SettlesAt0Point35OfItsHeight);
        TEST_FUNCTIONS.register("agallimimusonaraggedbankchangesmodeexactlytwice",
                () -> WaterGameTests::aGallimimusOnARaggedBankChangesModeExactlyTwice);
        TEST_FUNCTIONS.register("aswimmingvelociraptorstepsupaledgeunderthesurface",
                () -> WaterGameTests::aSwimmingVelociraptorStepsUpALedgeUnderTheSurface);
        TEST_FUNCTIONS.register("asmallswimmerdoesnotstepoutontothebank",
                () -> WaterGameTests::aSmallSwimmerDoesNotStepOutOntoTheBank);
        TEST_FUNCTIONS.register("aswimmerwithitsfeetonthegrounddoesnothopatthebank",
                () -> WaterGameTests::aSwimmerWithItsFeetOnTheGroundDoesNotHopAtTheBank);
        TEST_FUNCTIONS.register("aswimmerfarunderthesurfacestepsupaledge",
                () -> WaterGameTests::aSwimmerFarUnderTheSurfaceStepsUpALedge);
        TEST_FUNCTIONS.register("thecurrentdoesnotpushawader",
                () -> WaterGameTests::theCurrentDoesNotPushAWader);
        TEST_FUNCTIONS.register("thewadingspeedgoesattheendofthewade",
                () -> WaterGameTests::theWadingSpeedGoesAtTheEndOfTheWade);
        TEST_FUNCTIONS.register("aswimmerwithajumpinputineachtickstaysatitsline",
                () -> WaterGameTests::aSwimmerWithAJumpInputInEachTickStaysAtItsLine);
        TEST_FUNCTIONS.register("aswimmerloadedbetweenitsdepthsstillswimsandagroundedonewades",
                () -> WaterGameTests::aSwimmerLoadedBetweenItsDepthsStillSwimsAndAGroundedOneWades);
        TEST_FUNCTIONS.register("aloadedswimmerhasitsswimflagbeforeitsfirsttick",
                () -> WaterGameTests::aLoadedSwimmerHasItsSwimFlagBeforeItsFirstTick);
        TEST_FUNCTIONS.register("aloadedswimmerwhosewaterisgonehasnoswimflagafteritsfirsttick",
                () -> WaterGameTests::aLoadedSwimmerWhoseWaterIsGoneHasNoSwimFlagAfterItsFirstTick);
        TEST_FUNCTIONS.register("ahatchlingwithnoheightrunsvanillawatermovementforonetickthenswims",
                () -> WaterGameTests
                        ::aHatchlingWithNoHeightRunsVanillaWaterMovementForOneTickThenSwims);
        TEST_FUNCTIONS.register("apushof0point4returnstothelinewithin60ticksandneverbelowit",
                () -> WaterGameTests::aPushOf0Point4ReturnsToTheLineWithin60TicksAndNeverBelowIt);
        TEST_FUNCTIONS.register(
                "astoneblockabovetheswimmerstopsitwithnoupwardmotionafterthefirsttick",
                () -> WaterGameTests
                        ::aStoneBlockAboveTheSwimmerStopsItWithNoUpwardMotionAfterTheFirstTick);
        TEST_FUNCTIONS.register("ahatchlingtwentyblocksunderthesurfacerisestoitsline",
                () -> WaterGameTests::aHatchlingTwentyBlocksUnderTheSurfaceRisesToItsLine);
        TEST_FUNCTIONS.register("anadultbrachiosauruswadesinsixdeepwaterwithitseyesdry",
                () -> WaterGameTests::anAdultBrachiosaurusWadesInSixDeepWaterWithItsEyesDry);
        TEST_FUNCTIONS.register("aswimmerwhosepondisdrainedfallsandwalks",
                () -> WaterGameTests::aSwimmerWhosePondIsDrainedFallsAndWalks);
        TEST_FUNCTIONS.register("athirstyanimalinwaterdrinkswhereitstands",
                () -> WaterGameTests::aThirstyAnimalInWaterDrinksWhereItStands);
        TEST_FUNCTIONS.register("theswimflagiswrittenoncepermodechange",
                () -> WaterGameTests::theSwimFlagIsWrittenOncePerModeChange);
        TEST_FUNCTIONS.register("onehundredswimmersprobeatmostnineblockseachpertick",
                () -> WaterGameTests::oneHundredSwimmersProbeAtMostNineBlocksEachPerTick);
        TEST_FUNCTIONS.register("aprobeofanunloadedcolumnloadsnochunk",
                () -> WaterGameTests::aProbeOfAnUnloadedColumnLoadsNoChunk);
        TEST_FUNCTIONS.register("atriceratopswadesthroughapondfulloflilypads",
                () -> WaterGameTests::aTriceratopsWadesThroughAPondFullOfLilyPads);
        TEST_FUNCTIONS.register("abrachiosaurusdoesnotclimbonlilypads",
                () -> WaterGameTests::aBrachiosaurusDoesNotClimbOnLilyPads);
        TEST_FUNCTIONS.register("abrachiosaurusinsixdeepwaterbreaksthelilypadsoveritsback",
                () -> WaterGameTests::aBrachiosaurusInSixDeepWaterBreaksTheLilyPadsOverItsBack);
        TEST_FUNCTIONS.register("atyrannosaurusswimsatitslineunderlilypads",
                () -> WaterGameTests::aTyrannosaurusSwimsAtItsLineUnderLilyPads);
        TEST_FUNCTIONS.register("astoneslaboverthewaterisstillaroof",
                () -> WaterGameTests::aStoneSlabOverTheWaterIsStillARoof);
        TEST_FUNCTIONS.register("withmobgriefingoffeverylilypadstays",
                () -> WaterGameTests::withMobGriefingOffEveryLilyPadStays);
        TEST_FUNCTIONS.register("avelociraptorinaboatkeepsthemodeland",
                () -> WaterGameTests::aVelociraptorInABoatKeepsTheModeLand);
        TEST_FUNCTIONS.register("anadulttyrannosaurusswimstoaplayerinastillboat",
                () -> WaterGameTests::anAdultTyrannosaurusSwimsToAPlayerInAStillBoat);
        TEST_FUNCTIONS.register("aswimmingtyrannosauruspassesanemptyboat",
                () -> WaterGameTests::aSwimmingTyrannosaurusPassesAnEmptyBoat);
        TEST_FUNCTIONS.register("awadingtyrannosauruspassesanemptyboat",
                () -> WaterGameTests::aWadingTyrannosaurusPassesAnEmptyBoat);
        TEST_FUNCTIONS.register("achestboatandaraftdriftasidetoo",
                () -> WaterGameTests::aChestBoatAndARaftDriftAsideToo);
        TEST_FUNCTIONS.register("aboatwithapigisswumthroughandstays",
                () -> WaterGameTests::aBoatWithAPigIsSwumThroughAndStays);
        TEST_FUNCTIONS.register("aboatwithaplayerisswumthroughandstays",
                () -> WaterGameTests::aBoatWithAPlayerIsSwumThroughAndStays);
        TEST_FUNCTIONS.register("aswimmingdilophosaurusisstoppedbyafullboat",
                () -> WaterGameTests::aSwimmingDilophosaurusIsStoppedByAFullBoat);
        TEST_FUNCTIONS.register("atyrannosaurusonlanddoesnotgothroughaboat",
                () -> WaterGameTests::aTyrannosaurusOnLandDoesNotGoThroughABoat);
        TEST_FUNCTIONS.register("aboatstillstopsavelociraptorandatyrannosaurusonland",
                () -> WaterGameTests::aBoatStillStopsAVelociraptorAndATyrannosaurusOnLand);
        TEST_FUNCTIONS.register("aboatatthebankdoesnotstoptheclimbout",
                () -> WaterGameTests::aBoatAtTheBankDoesNotStopTheClimbOut);
        TEST_FUNCTIONS.register("thesixadultsfloatwithdryeyesinbothsizemodes",
                () -> WaterGameTests::theSixAdultsFloatWithDryEyesInBothSizeModes);
        TEST_FUNCTIONS.register("theeyesareatoneheightinbothsizemodes",
                () -> WaterGameTests::theEyesAreAtOneHeightInBothSizeModes);
        TEST_FUNCTIONS.register("abrachiosaurusunderalakewalksasonland",
                () -> WaterGameTests::aBrachiosaurusUnderALakeWalksAsOnLand);
        TEST_FUNCTIONS.register("abrachiosaurusunderalavalakewalksasonland",
                () -> WaterGameTests::aBrachiosaurusUnderALavaLakeWalksAsOnLand);
        TEST_FUNCTIONS.register("ababytyrannosauruswalksroundathreedeeppond",
                () -> WaterPathGameTests::aBabyTyrannosaurusWalksRoundAThreeDeepPond);
        TEST_FUNCTIONS.register("anadulttriceratopscrossesaonedeepriveranddoesnottakethethirtyblockdetour",
                () -> WaterPathGameTests::anAdultTriceratopsCrossesAOneDeepRiverAndDoesNotTakeTheThirtyBlockDetour);
        TEST_FUNCTIONS.register("onecrossingbeatsthesandbarroutethatisfourcheaperwithnotoll",
                () -> WaterPathGameTests::oneCrossingBeatsTheSandBarRouteThatIsFourCheaperWithNoToll);
        TEST_FUNCTIONS.register("withatollofzerotheislandroutewins",
                () -> WaterPathGameTests::withATollOfZeroTheIslandRouteWins);
        TEST_FUNCTIONS.register("areloadthatmakesdeepwatercostlymovestheroutetoland",
                () -> WaterPathGameTests::aReloadThatMakesDeepWaterCostlyMovesTheRouteToLand);
        TEST_FUNCTIONS.register("onehundredidleanimalsrebuildnopricesin1200ticksandatmostonehundredafterareload",
                () -> WaterPathGameTests::oneHundredIdleAnimalsRebuildNoPricesIn1200TicksAndAtMostOneHundredAfterAReload);
        TEST_FUNCTIONS.register("ahungryanimalretriesonceandreachesthespotbesideitsfeeder",
                () -> WaterPathGameTests::aHungryAnimalRetriesOnceAndReachesTheSpotBesideItsFeeder);
        TEST_FUNCTIONS.register("athirstyanimalretriesonthewaytoitswater",
                () -> WaterPathGameTests::aThirstyAnimalRetriesOnTheWayToItsWater);
        TEST_FUNCTIONS.register("ahunterretriesonthewaytoitsprey",
                () -> WaterPathGameTests::aHunterRetriesOnTheWayToItsPrey);
        TEST_FUNCTIONS.register("aretrythatdoesnotreachthegoalkeepsthefirstresult",
                () -> WaterPathGameTests::aRetryThatDoesNotReachTheGoalKeepsTheFirstResult);
        TEST_FUNCTIONS.register("awanderwalkdoesnotretry",
                () -> WaterPathGameTests::aWanderWalkDoesNotRetry);
        TEST_FUNCTIONS.register("aswimmingtriceratopsgoesroundabridgeoneabovethewaterandunderonefiveabove",
                () -> WaterPathGameTests::aSwimmingTriceratopsGoesRoundABridgeOneAboveTheWaterAndUnderOneFiveAbove);
        TEST_FUNCTIONS.register("astreamhalfwaydoesnotshortenthewalk",
                () -> WaterPathGameTests::aStreamHalfWayDoesNotShortenTheWalk);
        TEST_FUNCTIONS.register("aswimmerfindsapaththroughapondfulloflilypads",
                () -> WaterPathGameTests::aSwimmerFindsAPathThroughAPondFullOfLilyPads);
        TEST_FUNCTIONS.register("agallimimuswadesthroughlilypadsandisnotstopped",
                () -> WaterPathGameTests::aGallimimusWadesThroughLilyPadsAndIsNotStopped);
        TEST_FUNCTIONS.register("withmobgriefingoffthepathgoesoverthelilypads",
                () -> WaterPathGameTests::withMobGriefingOffThePathGoesOverTheLilyPads);
        TEST_FUNCTIONS.register("ahuntertargetspreyintheshallowsandnotpreyunderwater",
                () -> WaterPathGameTests::aHunterTargetsPreyInTheShallowsAndNotPreyUnderWater);
        TEST_FUNCTIONS.register("apathwaitswhileitsanimalclimbsoutofthewater",
                () -> WaterPathGameTests::aPathWaitsWhileItsAnimalClimbsOutOfTheWater);
        TEST_FUNCTIONS.register("agallimimusandatyrannosauruskeeptheirpathonalongswimatrunspeed",
                () -> WaterPathGameTests::aGallimimusAndATyrannosaurusKeepTheirPathOnALongSwimAtRunSpeed);
        TEST_FUNCTIONS.register("avelociraptorkeepsitspathonalongswimatwalkspeed",
                () -> WaterPathGameTests::aVelociraptorKeepsItsPathOnALongSwimAtWalkSpeed);
        TEST_FUNCTIONS.register("aswimmerbeforeawallthatitspathdoesnotknowisstuck",
                () -> WaterPathGameTests::aSwimmerBeforeAWallThatItsPathDoesNotKnowIsStuck);
        TEST_FUNCTIONS.register("atriceratopsfindsitswayoutofdeepwater",
                () -> WaterPathGameTests::aTriceratopsFindsItsWayOutOfDeepWater);
        TEST_FUNCTIONS.register("acalfthatfollowsitsparentpaysthewaterpriceandthetoll",
                () -> WaterPathGameTests::aCalfThatFollowsItsParentPaysTheWaterPriceAndTheToll);
        TEST_FUNCTIONS.register("afollowrunleavesthewaterpriceofacalfasitis",
                () -> WaterPathGameTests::aFollowRunLeavesTheWaterPriceOfACalfAsItIs);
        TEST_FUNCTIONS.register("awadeplaceandashorehavethetypeoftherule",
                () -> WaterPathGameTests::aWadePlaceAndAShoreHaveTheTypeOfTheRule);
        TEST_FUNCTIONS.register("afterasecondsearchthatfailsthenextoneforthegoalwaits40ticks",
                () -> WaterPathGameTests::afterASecondSearchThatFailsTheNextOneForTheGoalWaits40Ticks);
        TEST_FUNCTIONS.register("ablockchangeduringtheclimbdoesnottakethepathaway",
                () -> WaterPathGameTests::aBlockChangeDuringTheClimbDoesNotTakeThePathAway);
        TEST_FUNCTIONS.register("anadulttyrannosaurusswimsoverabottomofthreeandfourblocks",
                () -> WaterPathGameTests::anAdultTyrannosaurusSwimsOverABottomOfThreeAndFourBlocks);
        TEST_FUNCTIONS.register("aherdwalktothegoalofaneedwalkthatendeddoesnotretry",
                () -> WaterPathGameTests::aHerdWalkToTheGoalOfANeedWalkThatEndedDoesNotRetry);
        TEST_FUNCTIONS.register("agallimimusgetsontoashelfonedeepfromwaterthreedeep",
                () -> WaterPathGameTests::aGallimimusGetsOntoAShelfOneDeepFromWaterThreeDeep);
        TEST_FUNCTIONS.register("adilophosaurusgetsontoashelfonedeepfromwaterthreedeep",
                () -> WaterPathGameTests::aDilophosaurusGetsOntoAShelfOneDeepFromWaterThreeDeep);
        TEST_FUNCTIONS.register("atyrannosaurusgetsontoashelfonedeepfromwaterthreedeep",
                () -> WaterPathGameTests::aTyrannosaurusGetsOntoAShelfOneDeepFromWaterThreeDeep);
        TEST_FUNCTIONS.register("atyrannosaurusgetsontoashelftwodeepfromwaterfourdeep",
                () -> WaterPathGameTests::aTyrannosaurusGetsOntoAShelfTwoDeepFromWaterFourDeep);
        TEST_FUNCTIONS.register("atyrannosaurusstepsontoashelftwodeepfromwaterthreedeep",
                () -> WaterPathGameTests::aTyrannosaurusStepsOntoAShelfTwoDeepFromWaterThreeDeep);
        TEST_FUNCTIONS.register("agallimimusgetsontoashelfunderalowbridge",
                () -> WaterPathGameTests::aGallimimusGetsOntoAShelfUnderALowBridge);
        TEST_FUNCTIONS.register("agallimimusandatriceratopsgointowaterunderalowdeck",
                () -> WaterPathGameTests::aGallimimusAndATriceratopsGoIntoWaterUnderALowDeck);
        TEST_FUNCTIONS.register("noswimmerleavesapenwithafencewithnopower",
                () -> WaterFenceGameTests::noSwimmerLeavesAPenWithAFenceWithNoPower);
        TEST_FUNCTIONS.register("noswimmerleavesapenwithafencewithpower",
                () -> WaterFenceGameTests::noSwimmerLeavesAPenWithAFenceWithPower);
        TEST_FUNCTIONS.register("allneedsatzerogivenopaththroughafenceinwater",
                () -> WaterFenceGameTests::allNeedsAtZeroGiveNoPathThroughAFenceInWater);
        TEST_FUNCTIONS.register("aswimmergoesthroughanopengateinafenceandnotthroughaclosedone",
                () -> WaterFenceGameTests::aSwimmerGoesThroughAnOpenGateInAFenceAndNotThroughAClosedOne);
        TEST_FUNCTIONS.register("aswimmergoesthroughanopendoorinafenceandnotthroughaclosedone",
                () -> WaterFenceGameTests::aSwimmerGoesThroughAnOpenDoorInAFenceAndNotThroughAClosedOne);
        TEST_FUNCTIONS.register("noswimmerpassesalowsecurityfenceatthebank",
                () -> WaterFenceGameTests::noSwimmerPassesALowSecurityFenceAtTheBank);
        TEST_FUNCTIONS.register("noswimmerpassesahighsecurityfenceatthebank",
                () -> WaterFenceGameTests::noSwimmerPassesAHighSecurityFenceAtTheBank);
        TEST_FUNCTIONS.register("bothswimmersleavethroughagapinthefenceatthebank",
                () -> WaterFenceGameTests::bothSwimmersLeaveThroughAGapInTheFenceAtTheBank);
        TEST_FUNCTIONS.register("aswimmerinthecellofthewireplansnowaythroughit",
                () -> WaterFenceGameTests::aSwimmerInTheCellOfTheWirePlansNoWayThroughIt);
        TEST_FUNCTIONS.register("anadulttyrannosaurusinathreedeeppondclimbsoutwithin600ticks",
                () -> ClimbOutGameTests
                        ::anAdultTyrannosaurusInAThreeDeepPondClimbsOutWithin600Ticks);
        TEST_FUNCTIONS.register("anadulttyrannosaurusinafourdeeppondclimbsoutwithalongrise",
                () -> ClimbOutGameTests::anAdultTyrannosaurusInAFourDeepPondClimbsOutWithALongRise);
        TEST_FUNCTIONS.register("itstandsonthebankwithintenticksofthekickandneveroverlapsit",
                () -> ClimbOutGameTests
                        ::itStandsOnTheBankWithinTenTicksOfTheKickAndNeverOverlapsIt);
        TEST_FUNCTIONS.register("abanktwoblocksabovethewaterblockisnotclimbed",
                () -> ClimbOutGameTests::aBankTwoBlocksAboveTheWaterBlockIsNotClimbed);
        TEST_FUNCTIONS.register("astoneblockovertheledgegivesnokickandnooperation",
                () -> ClimbOutGameTests::aStoneBlockOverTheLedgeGivesNoKickAndNoOperation);
        TEST_FUNCTIONS.register("apondwithnoledgestopsthesearchafter600ticks",
                () -> ClimbOutGameTests::aPondWithNoLedgeStopsTheSearchAfter600Ticks);
        TEST_FUNCTIONS.register("onesearchrunsatmostsixpathtests",
                () -> ClimbOutGameTests::oneSearchRunsAtMostSixPathTests);
        TEST_FUNCTIONS.register("alilypadisnoledge",
                () -> ClimbOutGameTests::aLilyPadIsNoLedge);
        TEST_FUNCTIONS.register("asaveduringaclimbloadswithnooperation",
                () -> ClimbOutGameTests::aSaveDuringAClimbLoadsWithNoOperation);
        TEST_FUNCTIONS.register("ahunterclimbsoutafterpreyonthebank",
                () -> ClimbOutGameTests::aHunterClimbsOutAfterPreyOnTheBank);
        TEST_FUNCTIONS.register("ananimalwithapathoverthebankclimbsoutwithoutthesearch",
                () -> ClimbOutGameTests::anAnimalWithAPathOverTheBankClimbsOutWithoutTheSearch);
        TEST_FUNCTIONS.register("atyrannosauruscrossesariverbetweenbanksononepath",
                () -> ClimbOutGameTests::aTyrannosaurusCrossesARiverBetweenBanksOnOnePath);
        TEST_FUNCTIONS.register("avelociraptorwithapathoverthebankclimbsout",
                () -> ClimbOutGameTests::aVelociraptorWithAPathOverTheBankClimbsOut);
        TEST_FUNCTIONS.register("aswimmerbesideahighbankclimbsoutatthelowplace",
                () -> ClimbOutGameTests::aSwimmerBesideAHighBankClimbsOutAtTheLowPlace);
        TEST_FUNCTIONS.register("aswimmergoesroundawalltothenearestledge",
                () -> ClimbOutGameTests::aSwimmerGoesRoundAWallToTheNearestLedge);
        TEST_FUNCTIONS.register("sixbadledgesdonothideagoodone",
                () -> ClimbOutGameTests::sixBadLedgesDoNotHideAGoodOne);
        TEST_FUNCTIONS.register("aledgethatrefusesthekickisnottakenagain",
                () -> ClimbOutGameTests::aLedgeThatRefusesTheKickIsNotTakenAgain);
        TEST_FUNCTIONS.register("anotheranimalontheledgedoesnotkeepaswimmerinthewater",
                () -> ClimbOutGameTests::anotherAnimalOnTheLedgeDoesNotKeepASwimmerInTheWater);
        TEST_FUNCTIONS.register("atriceratopsonapathalongahighbankclimbsout",
                () -> ClimbOutGameTests::aTriceratopsOnAPathAlongAHighBankClimbsOut);
        TEST_FUNCTIONS.register("awalkthatgetsnowhereleadstoanotherledge",
                () -> ClimbOutGameTests::aWalkThatGetsNowhereLeadsToAnotherLedge);
        TEST_FUNCTIONS.register("ledgesthatallfailedaretriedagain",
                () -> ClimbOutGameTests::ledgesThatAllFailedAreTriedAgain);
        TEST_FUNCTIONS.register("aswimmerthatwaitsbesidetheonlyexitgetsthatwayagain",
                () -> ClimbOutGameTests::aSwimmerThatWaitsBesideTheOnlyExitGetsThatWayAgain);
        TEST_FUNCTIONS.register("aheavyanimalonthenearexitleavestheotherexit",
                () -> ClimbOutGameTests::aHeavyAnimalOnTheNearExitLeavesTheOtherExit);
        TEST_FUNCTIONS.register("fourtriceratopsclimboutatonelowplace",
                () -> ClimbOutGameTests::fourTriceratopsClimbOutAtOneLowPlace);
        TEST_FUNCTIONS.register("atyrannosaurusclimbsoutoverarimunderwater",
                () -> ClimbOutGameTests::aTyrannosaurusClimbsOutOverARimUnderWater);
        TEST_FUNCTIONS.register("theplayerwhoplacedtheegggetsitwhentheanimalisadult",
                () -> RaisedToAdultGameTests::thePlayerWhoPlacedTheEggGetsItWhenTheAnimalIsAdult);
        TEST_FUNCTIONS.register("aplayerinanotherdimensiongetsittoo",
                () -> RaisedToAdultGameTests::aPlayerInAnotherDimensionGetsItToo);
        TEST_FUNCTIONS.register("aplayerwhowasawaygetsitwhenheisback",
                () -> RaisedToAdultGameTests::aPlayerWhoWasAwayGetsItWhenHeIsBack);
        TEST_FUNCTIONS.register("aplayerwhojustloggedingetsthetoast",
                () -> RaisedToAdultGameTests::aPlayerWhoJustLoggedInGetsTheToast);
        TEST_FUNCTIONS.register("thenotegoesafterthegrant",
                () -> RaisedToAdultGameTests::theNoteGoesAfterTheGrant);
        TEST_FUNCTIONS.register("anotherplayerneargetsnothing",
                () -> RaisedToAdultGameTests::anotherPlayerNearGetsNothing);
        TEST_FUNCTIONS.register("ananimalwithnoplacerhasnonote",
                () -> RaisedToAdultGameTests::anAnimalWithNoPlacerHasNoNote);
        TEST_FUNCTIONS.register("theeggkeepsitsplacerinasave",
                () -> RaisedToAdultGameTests::theEggKeepsItsPlacerInASave);
        TEST_FUNCTIONS.register("aneggplacedagainbelongstothelastplacer",
                () -> RaisedToAdultGameTests::anEggPlacedAgainBelongsToTheLastPlacer);
        TEST_FUNCTIONS.register("adeadanimalgivesnothing",
                () -> RaisedToAdultGameTests::aDeadAnimalGivesNothing);
        TEST_FUNCTIONS.register("everysavedfieldcomesbackasitwasset",
                () -> DinosaurRoundTripGameTests::everySavedFieldComesBackAsItWasSet);
        TEST_FUNCTIONS.register("everyabsentformgivesthedefault",
                () -> DinosaurRoundTripGameTests::everyAbsentFormGivesTheDefault);
        TEST_FUNCTIONS.register("nosavedkeypathismissingfromthelist",
                () -> DinosaurRoundTripGameTests::noSavedKeyPathIsMissingFromTheList);
        TEST_FUNCTIONS.register("thesavecontainerismadeonce",
                () -> DinosaurRoundTripGameTests::theSaveContainerIsMadeOnce);
        // F1.15 D5: whole rounds of the drink clip, and a pause between two strolls.
        TEST_FUNCTIONS.register("thedrinkflagisonforblendplusclip",
                () -> DrinkGameTests::theDrinkFlagIsOnForBlendPlusClip);
        TEST_FUNCTIONS.register("thebarrisesattheroundendandnotbefore",
                () -> DrinkGameTests::theBarRisesAtTheRoundEndAndNotBefore);
        TEST_FUNCTIONS.register("averythirstyanimaldrinksasecondround",
                () -> DrinkGameTests::aVeryThirstyAnimalDrinksASecondRound);
        TEST_FUNCTIONS.register("astoppeddrinkkeepswhatitdrank",
                () -> DrinkGameTests::aStoppedDrinkKeepsWhatItDrank);
        TEST_FUNCTIONS.register("adrinkwhosewatergoespaysnothing",
                () -> DrinkGameTests::aDrinkWhoseWaterGoesPaysNothing);
        TEST_FUNCTIONS.register("itstaysatthewater",
                () -> DrinkGameTests::itStaysAtTheWater);
        TEST_FUNCTIONS.register("itdoesnotgobackward",
                () -> DrinkGameTests::itDoesNotGoBackward);
        TEST_FUNCTIONS.register("itdoesnotturnbacktoitswater",
                () -> DrinkGameTests::itDoesNotTurnBackToItsWater);
        TEST_FUNCTIONS.register("awadinganimaldrinkswhereitstands",
                () -> DrinkGameTests::aWadingAnimalDrinksWhereItStands);
        TEST_FUNCTIONS.register("theclipstartsonastandingbody",
                () -> DrinkGameTests::theClipStartsOnAStandingBody);
        TEST_FUNCTIONS.register("ananimalthatistakenawayfromitswaterdrinksnomore",
                () -> DrinkGameTests::anAnimalThatIsTakenAwayFromItsWaterDrinksNoMore);
        TEST_FUNCTIONS.register("adrinkonabrainofevery20thtickfillsthebarasfastasoneverytick",
                () -> DrinkGameTests::aDrinkOnABrainOfEvery20thTickFillsTheBarAsFastAsOnEveryTick);
        TEST_FUNCTIONS.register("atiredthirstyswimmerdoesnotdrinkbeforeitisonitsfirstbank",
                () -> SwimEffortGameTests::aTiredThirstySwimmerDoesNotDrinkBeforeItIsOnItsFirstBank);
        TEST_FUNCTIONS.register("aloneanimalstandsbetweentwostrolls",
                () -> LingerGameTests::aLoneAnimalStandsBetweenTwoStrolls);
        // F2.2 W17: what an animal can do where it stands.
        TEST_FUNCTIONS.register("behindawall",
                () -> ActReachGameTests::behindAWall);
        TEST_FUNCTIONS.register("behindaclosedgate",
                () -> ActReachGameTests::behindAClosedGate);
        TEST_FUNCTIONS.register("throughanopengate",
                () -> ActReachGameTests::throughAnOpenGate);
        TEST_FUNCTIONS.register("themouthgoesoveraslabandtowaterunderalilypad",
                () -> ActReachGameTests::theMouthGoesOverASlabAndToWaterUnderALilyPad);
        TEST_FUNCTIONS.register("whattheheadtouchesisnotwalkedto",
                () -> ActReachGameTests::whatTheHeadTouchesIsNotWalkedTo);
        TEST_FUNCTIONS.register("foodmovedawaybetweenthestartandthebitefeedsnobody",
                () -> ActReachGameTests::foodMovedAwayBetweenTheStartAndTheBiteFeedsNobody);
        TEST_FUNCTIONS.register("besideit",
                () -> ActReachGameTests::besideIt);
        TEST_FUNCTIONS.register("behindit",
                () -> ActReachGameTests::behindIt);
        TEST_FUNCTIONS.register("besideitatapondandbeforeawall",
                () -> ActReachGameTests::besideItAtAPondAndBeforeAWall);
        TEST_FUNCTIONS.register("behinditatapondandbeforeawall",
                () -> ActReachGameTests::behindItAtAPondAndBeforeAWall);
        TEST_FUNCTIONS.register("astepoutsideitsreachitcomestoitsfood",
                () -> ActReachGameTests::aStepOutsideItsReachItComesToItsFood);
        TEST_FUNCTIONS.register("ahunterthatcannotturntoitspreyletsitgo",
                () -> ActReachGameTests::aHunterThatCannotTurnToItsPreyLetsItGo);
        TEST_FUNCTIONS.register("anactoneandahalfblocksbesideitisreachedwithnocircle",
                () -> ActReachGameTests::anActOneAndAHalfBlocksBesideItIsReachedWithNoCircle);
        TEST_FUNCTIONS.register("withwaterononesideandafeederontheotheritgetsboth",
                () -> ActReachGameTests::withWaterOnOneSideAndAFeederOnTheOtherItGetsBoth);
        TEST_FUNCTIONS.register("withafeederononesideandacarcassontheotheriteats",
                () -> ActReachGameTests::withAFeederOnOneSideAndACarcassOnTheOtherItEats);
        TEST_FUNCTIONS.register("apushduringitsmealcostsnomeal",
                () -> ActReachGameTests::aPushDuringItsMealCostsNoMeal);
        TEST_FUNCTIONS.register("atiredhungryanimalwithfoodbehinditeatsfirst",
                () -> ActReachGameTests::aTiredHungryAnimalWithFoodBehindItEatsFirst);
        TEST_FUNCTIONS.register("itliesdownonlyafteritstopped",
                () -> ActReachGameTests::itLiesDownOnlyAfterItStopped);
        TEST_FUNCTIONS.register("astoppeddrinkpaysnothinginatickinwhichitcannotact",
                () -> DrinkGameTests::aStoppedDrinkPaysNothingInATickInWhichItCannotAct);
        TEST_FUNCTIONS.register("abiteatpreythatsteppedbehinditmisses",
                () -> TargetGameTests::aBiteAtPreyThatSteppedBehindItMisses);
        // F1.15 D6b: a meal lasts whole rounds of the eat clip.
        TEST_FUNCTIONS.register("afeedermealtakesonepieceeachthreeseconds",
                () -> MealGameTests::aFeederMealTakesOnePieceEachThreeSeconds);
        TEST_FUNCTIONS.register("theeatflagisonforwholerounds",
                () -> MealGameTests::theEatFlagIsOnForWholeRounds);
        TEST_FUNCTIONS.register("amealofthreepiecestakesthree",
                () -> MealGameTests::aMealOfThreePiecesTakesThree);
        TEST_FUNCTIONS.register("thelastpiecedoesnotcuttheclip",
                () -> MealGameTests::theLastPieceDoesNotCutTheClip);
        TEST_FUNCTIONS.register("thegallimimuseatswheatwithnoclip",
                () -> MealGameTests::theGallimimusEatsWheatWithNoClip);
        TEST_FUNCTIONS.register("atakensteakfeedsnobody",
                () -> MealGameTests::aTakenSteakFeedsNobody);
        TEST_FUNCTIONS.register("abrokenfeederfeedsnobody",
                () -> MealGameTests::aBrokenFeederFeedsNobody);
        TEST_FUNCTIONS.register("ananimalpushedoutofreachstopseating",
                () -> MealGameTests::anAnimalPushedOutOfReachStopsEating);
        TEST_FUNCTIONS.register("ahitstopsamealandthenextonebeginsanew",
                () -> MealGameTests::aHitStopsAMealAndTheNextOneBeginsAnew);
        TEST_FUNCTIONS.register("athirstyanimalendsitsmealbeforeitwalksoff",
                () -> MealGameTests::aThirstyAnimalEndsItsMealBeforeItWalksOff);
        TEST_FUNCTIONS.register("itstaysandleavesforward",
                () -> MealGameTests::itStaysAndLeavesForward);
        TEST_FUNCTIONS.register("aswimmerthatgetstiredinitsmealkeepsitandgoestothebank",
                () -> LivingSwimmerGameTests::aSwimmerThatGetsTiredInItsMealKeepsItAndGoesToTheBank);
        TEST_FUNCTIONS.register("aswimmerthatgetstiredinitsdrinkkeepsitandgoestothebank",
                () -> LivingSwimmerGameTests::aSwimmerThatGetsTiredInItsDrinkKeepsItAndGoesToTheBank);
        TEST_FUNCTIONS.register("ananimalthatothersholdbackeatsfromtheground",
                () -> MealGameTests::anAnimalThatOthersHoldBackEatsFromTheGround);
        TEST_FUNCTIONS.register("alongstayafteramealandadrinkkeepstheanimalthere",
                () -> MealGameTests::aLongStayAfterAMealAndADrinkKeepsTheAnimalThere);
        TEST_FUNCTIONS.register("amealonabrainofevery7thtickgivesthehungerofamealoneverytick",
                () -> MealGameTests::aMealOnABrainOfEvery7thTickGivesTheHungerOfAMealOnEveryTick);
        TEST_FUNCTIONS.register("amealthatiscutbeforeitsfirstbitegivesnothing",
                () -> MealGameTests::aMealThatIsCutBeforeItsFirstBiteGivesNothing);
        TEST_FUNCTIONS.register("alatebraintickatafeederwithonepiecelandsonebiteandnotasecond",
                () -> MealGameTests::aLateBrainTickAtAFeederWithOnePieceLandsOneBiteAndNotASecond);
        TEST_FUNCTIONS.register("agrazerwhosebrainmisses130tickslandsbothbitesattwoplantsandoneatone",
                () -> MealGameTests::aGrazerWhoseBrainMisses130TicksLandsBothBitesAtTwoPlantsAndOneAtOne);
        TEST_FUNCTIONS.register("agrazerthatgetsfullafterabiteeatsnofurtherplant",
                () -> MealGameTests::aGrazerThatGetsFullAfterABiteEatsNoFurtherPlant);
        // F1.15 D6c: a meal from a carcass ends with its clip.
        TEST_FUNCTIONS.register("afullanimalfinishesitsround",
                () -> CarcassGameTests::aFullAnimalFinishesItsRound);
        TEST_FUNCTIONS.register("anemptycarcassdoesnotcuttheclip",
                () -> CarcassGameTests::anEmptyCarcassDoesNotCutTheClip);
        TEST_FUNCTIONS.register("alostcarcassstopsthemealatonce",
                () -> CarcassGameTests::aLostCarcassStopsTheMealAtOnce);
        TEST_FUNCTIONS.register("thevariantissetbeforetheflag",
                () -> CarcassGameTests::theVariantIsSetBeforeTheFlag);
        TEST_FUNCTIONS.register("afullanimalstopswhenitscarcassispushedaway",
                () -> CarcassGameTests::aFullAnimalStopsWhenItsCarcassIsPushedAway);
        TEST_FUNCTIONS.register("ahitstopsacarcassmealanditbeginsanew",
                () -> CarcassGameTests::aHitStopsACarcassMealAndItBeginsAnew);
        TEST_FUNCTIONS.register("awadereatsfromacarcassuntilitseeksabank",
                () -> CarcassGameTests::aWaderEatsFromACarcassUntilItSeeksABank);
        TEST_FUNCTIONS.register("ahithuntergoesbacktoitscarcassandnottoapig",
                () -> CarcassChoiceGameTests::aHitHunterGoesBackToItsCarcassAndNotToAPig);
        TEST_FUNCTIONS.register("ahittiredhuntergoesbacktoitscarcassbeforeitrests",
                () -> CarcassChoiceGameTests::aHitTiredHunterGoesBackToItsCarcassBeforeItRests);
        // F1.15 D11, fix round: hunts, sleeps and two needs at once.
        TEST_FUNCTIONS.register("ahungryraptoreatsatitsfeederafteritssleep",
                () -> FailedGoalGameTests::aHungryRaptorEatsAtItsFeederAfterItsSleep);
        TEST_FUNCTIONS.register("athirstyhuntergivesuppreythatitcannotgetto",
                () -> FailedGoalGameTests::aThirstyHunterGivesUpPreyThatItCannotGetTo);
        TEST_FUNCTIONS.register("ahuntertakesotherpreythantheonewithnoway",
                () -> FailedGoalGameTests::aHunterTakesOtherPreyThanTheOneWithNoWay);
        TEST_FUNCTIONS.register("preywithnowaythathitsitshunterisfought",
                () -> FailedGoalGameTests::preyWithNoWayThatHitsItsHunterIsFought);
        TEST_FUNCTIONS.register("athirstyanimalwithpennedmeatdrinksatthefreepond",
                () -> FailedGoalGameTests::aThirstyAnimalWithPennedMeatDrinksAtTheFreePond);
        // F1.15 D11: food and water that an animal cannot reach.
        TEST_FUNCTIONS.register("ahungrytyrannosauruschasesandbitesaplayerfifteenblocksaway",
                () -> PreyGameTests::aHungryTyrannosaurusChasesAndBitesAPlayerFifteenBlocksAway);
        TEST_FUNCTIONS.register("ahuntergoestoafeederfilledlater",
                () -> FailedGoalGameTests::aHunterGoesToAFeederFilledLater);
        TEST_FUNCTIONS.register("afightgoesonbesideafeeder",
                () -> FailedGoalGameTests::aFightGoesOnBesideAFeeder);
        TEST_FUNCTIONS.register("awheatfeederdoesnothideameatfeeder",
                () -> FailedGoalGameTests::aWheatFeederDoesNotHideAMeatFeeder);
        TEST_FUNCTIONS.register("anopenfeederwinsoverashutone",
                () -> FailedGoalGameTests::anOpenFeederWinsOverAShutOne);
        TEST_FUNCTIONS.register("afeederbehindafencedoesnotstopthehunt",
                () -> FailedGoalGameTests::aFeederBehindAFenceDoesNotStopTheHunt);
        TEST_FUNCTIONS.register("meatbehindafencedoesnotstopthehunt",
                () -> FailedGoalGameTests::meatBehindAFenceDoesNotStopTheHunt);
        TEST_FUNCTIONS.register("twofeedersonbothsidesofafence",
                () -> FailedGoalGameTests::twoFeedersOnBothSidesOfAFence);
        TEST_FUNCTIONS.register("waterunderthegrounddoesnotholdathirstyanimal",
                () -> FailedGoalGameTests::waterUnderTheGroundDoesNotHoldAThirstyAnimal);
        TEST_FUNCTIONS.register("thenextwaterisfound",
                () -> FailedGoalGameTests::theNextWaterIsFound);
        TEST_FUNCTIONS.register("twopondsonbothsidesofafence",
                () -> FailedGoalGameTests::twoPondsOnBothSidesOfAFence);
        TEST_FUNCTIONS.register("afailedgoalistriedagainlater",
                () -> FailedGoalGameTests::aFailedGoalIsTriedAgainLater);
        TEST_FUNCTIONS.register("alongwalkfailsnogoal",
                () -> FailedGoalGameTests::aLongWalkFailsNoGoal);
        TEST_FUNCTIONS.register("arefusedsearchfailsnogoal",
                () -> FailedGoalGameTests::aRefusedSearchFailsNoGoal);
        // F1.15 D12: plant eaters eat plants.
        TEST_FUNCTIONS.register("ahungrytriceratopseatsthegrass",
                () -> GrazeGameTests::aHungryTriceratopsEatsTheGrass);
        TEST_FUNCTIONS.register("withgriefingofftheplantstays",
                () -> GrazeGameTests::withGriefingOffThePlantStays);
        TEST_FUNCTIONS.register("agrassblockturnstodirt",
                () -> GrazeGameTests::aGrassBlockTurnsToDirt);
        TEST_FUNCTIONS.register("abrachiosauruseatsleavesinitsreach",
                () -> GrazeGameTests::aBrachiosaurusEatsLeavesInItsReach);
        TEST_FUNCTIONS.register("abrachiosaurusonbaregrasseatsgrassafterfivescans",
                () -> GrazeGameTests::aBrachiosaurusOnBareGrassEatsGrassAfterFiveScans);
        TEST_FUNCTIONS.register("abrachiosaurusinapenbesideaforesteatsitsgrass",
                () -> GrazeGameTests::aBrachiosaurusInAPenBesideAForestEatsItsGrass);
        TEST_FUNCTIONS.register("amealofoneplantendswithitsround",
                () -> GrazeGameTests::aMealOfOnePlantEndsWithItsRound);
        TEST_FUNCTIONS.register("agallimimuseatswithnoclip",
                () -> GrazeGameTests::aGallimimusEatsWithNoClip);
        TEST_FUNCTIONS.register("atyrannosaurusnevereatsaplant",
                () -> GrazeGameTests::aTyrannosaurusNeverEatsAPlant);
        TEST_FUNCTIONS.register("standingongrassfeedsslowly",
                () -> GrazeGameTests::standingOnGrassFeedsSlowly);
        TEST_FUNCTIONS.register("standingonstonefeedsnothing",
                () -> GrazeGameTests::standingOnStoneFeedsNothing);
        TEST_FUNCTIONS.register("aplantbehindafenceisleftafteronetry",
                () -> GrazeGameTests::aPlantBehindAFenceIsLeftAfterOneTry);
        TEST_FUNCTIONS.register("athirstyanimaldrinksthoughplantsstandbehindafence",
                () -> GrazeGameTests::aThirstyAnimalDrinksThoughPlantsStandBehindAFence);
        TEST_FUNCTIONS.register("aplantthatisoutofreachattheendofthewalkisleft",
                () -> GrazeGameTests::aPlantThatIsOutOfReachAtTheEndOfTheWalkIsLeft);
        TEST_FUNCTIONS.register("aplantthatamateateisforgotten",
                () -> GrazeGameTests::aPlantThatAMateAteIsForgotten);
        TEST_FUNCTIONS.register("wheatonthegroundcomesfirst",
                () -> GrazeGameTests::wheatOnTheGroundComesFirst);
        TEST_FUNCTIONS.register("ahundredhungrygallimimusstayinsidetheallowance",
                () -> GrazeGameTests::aHundredHungryGallimimusStayInsideTheAllowance);
        // The way out backward (F2.2).
        TEST_FUNCTIONS.register("abrachiosaurusinopengroundturnsroundononecurve",
                () -> BackOutGameTests::aBrachiosaurusInOpenGroundTurnsRoundOnOneCurve);
        TEST_FUNCTIONS.register("apostinsidetheturnmakesitbackout",
                () -> BackOutGameTests::aPostInsideTheTurnMakesItBackOut);
        TEST_FUNCTIONS.register("inapenofonebodylengthitstandsandsaysnoway",
                () -> BackOutGameTests::inAPenOfOneBodyLengthItStandsAndSaysNoWay);
        TEST_FUNCTIONS.register("anawardinsidethewaybackstartsnosecondone",
                () -> BackOutGameTests::anAwardInsideTheWayBackStartsNoSecondOne);
        TEST_FUNCTIONS.register("onesignchangebackwardandoneforwardatmostperturn",
                () -> BackOutGameTests::oneSignChangeBackwardAndOneForwardAtMostPerTurn);
        TEST_FUNCTIONS.register("notickstandsbetweenbackwardandforward",
                () -> BackOutGameTests::noTickStandsBetweenBackwardAndForward);
        TEST_FUNCTIONS.register("theyawturnswhileatrunkboxisstillinside",
                () -> BackOutGameTests::theYawTurnsWhileATrunkBoxIsStillInside);
        TEST_FUNCTIONS.register("ananimalbehinditatawallmakesitwaitandsayso",
                () -> BackOutGameTests::anAnimalBehindItAtAWallMakesItWaitAndSaySo);
        TEST_FUNCTIONS.register("awaybackatawallthatisheldusesnotryofthenextorder",
                () -> BackOutGameTests::aWayBackAtAWallThatIsHeldUsesNoTryOfTheNextOrder);
        TEST_FUNCTIONS.register("aneworderonitswaybackstartsnosecondone",
                () -> BackOutGameTests::aNewOrderOnItsWayBackStartsNoSecondOne);
        TEST_FUNCTIONS.register("adeadendwithabend",
                () -> BackOutGameTests::aDeadEndWithABend);
        TEST_FUNCTIONS.register("ahalfsizeoneturnsroundwherehalffits",
                () -> BackOutGameTests::aHalfSizeOneTurnsRoundWhereHalfFits);
        TEST_FUNCTIONS.register("throughalanetoonarrowtoturninitwalkson",
                () -> BackOutGameTests::throughALaneTooNarrowToTurnInItWalksOn);
        TEST_FUNCTIONS.register("facingawallwithroombehinditbacksout",
                () -> BackOutGameTests::facingAWallWithRoomBehindItBacksOut);
        TEST_FUNCTIONS.register("whodiesonitswaybackgoesbacknomore",
                () -> BackOutGameTests::whoDiesOnItsWayBackGoesBackNoMore);
        TEST_FUNCTIONS.register("itdoesnotenteradeadendthatitcannotleave",
                () -> BackOutGameTests::itDoesNotEnterADeadEndThatItCannotLeave);
        TEST_FUNCTIONS.register("neighboursatitssidesdonotholdit",
                () -> BackOutGameTests::neighboursAtItsSidesDoNotHoldIt);
        TEST_FUNCTIONS.register("aboatbehinditendsitswayback",
                () -> BackOutGameTests::aBoatBehindItEndsItsWayBack);
        TEST_FUNCTIONS.register("ananimalbehinditmakesitwaitandsayso",
                () -> BackOutGameTests::anAnimalBehindItMakesItWaitAndSaySo);
        TEST_FUNCTIONS.register("itgoesbacktonoattackerbuttoitstarget",
                () -> BackOutGameTests::itGoesBackToNoAttackerButToItsTarget);
        TEST_FUNCTIONS.register("afteritswayoutitgoesthelongwayround",
                () -> BackOutGameTests::afterItsWayOutItGoesTheLongWayRound);
        TEST_FUNCTIONS.register("adeadendwithastepandaford",
                () -> BackOutGameTests::aDeadEndWithAStepAndAFord);
        TEST_FUNCTIONS.register("whatclosesthelanebehinditstopsit",
                () -> BackOutGameTests::whatClosesTheLaneBehindItStopsIt);
        TEST_FUNCTIONS.register("ablockedwaybackendsinanotherwayornoway",
                () -> BackOutGameTests::aBlockedWayBackEndsInAnotherWayOrNoWay);
        TEST_FUNCTIONS.register("anadulttriceratopsturnsroundinadeadendwhereitscircleandtrunkfit",
                () -> BackOutGameTests::anAdultTriceratopsTurnsRoundInADeadEndWhereItsCircleAndTrunkFit);
        TEST_FUNCTIONS.register("itbacksoutofone3andone5wide",
                () -> BackOutGameTests::itBacksOutOfOne3AndOne5Wide);
        TEST_FUNCTIONS.register("adeadendfortyblockslong",
                () -> BackOutGameTests::aDeadEndFortyBlocksLong);
        TEST_FUNCTIONS.register("itbacksoutofadeadendonce",
                () -> BackOutGameTests::itBacksOutOfADeadEndOnce);
        TEST_FUNCTIONS.register("ahuntingvelociraptorswimsatonepointfiveafterexactlysixticks",
                () -> SwimEffortGameTests::aHuntingVelociraptorSwimsAtOnePointFiveAfterExactlySixTicks);
        TEST_FUNCTIONS.register("whenthehuntendsitisbackatonepointzerowithinfourticks",
                () -> SwimEffortGameTests::whenTheHuntEndsItIsBackAtOnePointZeroWithinFourTicks);
        TEST_FUNCTIONS.register("aswimmerbrakesinfourticksalsowhentheconfiggoestoonepointzero",
                () -> SwimEffortGameTests::aSwimmerBrakesInFourTicksAlsoWhenTheConfigGoesToOnePointZero);
        TEST_FUNCTIONS.register("ahatchlingreachesonepointfiveintwoticks",
                () -> SwimEffortGameTests::aHatchlingReachesOnePointFiveInTwoTicks);
        TEST_FUNCTIONS.register("ahunterbelowathirdofitsstaminakeepsonepointzero",
                () -> SwimEffortGameTests::aHunterBelowAThirdOfItsStaminaKeepsOnePointZero);
        TEST_FUNCTIONS.register("ahunterthatswimsbackwarddoesnotsprint",
                () -> SwimEffortGameTests::aHunterThatSwimsBackwardDoesNotSprint);
        TEST_FUNCTIONS.register("acalmgallimimushashalfitsstaminaafter1200ticksandacalmvelociraptortoo",
                () -> SwimEffortGameTests::aCalmGallimimusHasHalfItsStaminaAfter1200TicksAndACalmVelociraptorToo);
        TEST_FUNCTIONS.register("asprintingswimmerhashalfafter600ticks",
                () -> SwimEffortGameTests::aSprintingSwimmerHasHalfAfter600Ticks);
        TEST_FUNCTIONS.register("withashareofzeropointtwofiveacalmswimmerlosesaquarterin1200ticks",
                () -> SwimEffortGameTests::withAShareOfZeroPointTwoFiveACalmSwimmerLosesAQuarterIn1200Ticks);
        TEST_FUNCTIONS.register("withasprintfactorofonepointzerothefactorstaysandthedrainisthesprintdrain",
                () -> SwimEffortGameTests::withASprintFactorOfOnePointZeroTheFactorStaysAndTheDrainIsTheSprintDrain);
        TEST_FUNCTIONS.register("atriceratopshatchlingthatfloatsstillfor200tickslosesatwelfthofitsstamina",
                () -> SwimEffortGameTests::aTriceratopsHatchlingThatFloatsStillFor200TicksLosesATwelfthOfItsStamina);
        TEST_FUNCTIONS.register("anadulttriceratopsinwateroneblocktooshallowtoswimlosesnone",
                () -> SwimEffortGameTests::anAdultTriceratopsInWaterOneBlockTooShallowToSwimLosesNone);
        TEST_FUNCTIONS.register("aswimmergetsnostaminabackanddoesnotstarttorest",
                () -> SwimEffortGameTests::aSwimmerGetsNoStaminaBackAndDoesNotStartToRest);
        TEST_FUNCTIONS.register("ananimalthatrestswhenthewaterrisesstopsitsrestanddrains",
                () -> SwimEffortGameTests::anAnimalThatRestsWhenTheWaterRisesStopsItsRestAndDrains);
        TEST_FUNCTIONS.register("ananimalthatfightsinplaceinthewaterdoesnotsprintanddoesnotseekthebank",
                () -> SwimEffortGameTests::anAnimalThatFightsInPlaceInTheWaterDoesNotSprintAndDoesNotSeekTheBank);
        TEST_FUNCTIONS.register("ahunterbetweentwopathsdoesnotseekthebank",
                () -> SwimEffortGameTests::aHunterBetweenTwoPathsDoesNotSeekTheBank);
        TEST_FUNCTIONS.register("ahuntingswimmerbelowathirddoesnotseekthebank",
                () -> SwimEffortGameTests::aHuntingSwimmerBelowAThirdDoesNotSeekTheBank);
        TEST_FUNCTIONS.register("atiredthirstyswimmergoestothebankbeforeitswater",
                () -> SwimEffortGameTests::aTiredThirstySwimmerGoesToTheBankBeforeItsWater);
        TEST_FUNCTIONS.register("atiredgallimimusswimstothenearestbanktenblocksawaynottothefarone",
                () -> SwimEffortGameTests::aTiredGallimimusSwimsToTheNearestBankTenBlocksAwayNotToTheFarOne);
        TEST_FUNCTIONS.register("atiredswimmergetstoabanktwentyfiveblocksaway",
                () -> SwimEffortGameTests::aTiredSwimmerGetsToABankTwentyFiveBlocksAway);
        TEST_FUNCTIONS.register("itclimbsoutanddoesnotswimagainuntiltwothirds",
                () -> SwimEffortGameTests::itClimbsOutAndDoesNotSwimAgainUntilTwoThirds);
        TEST_FUNCTIONS.register("theflagclearsonlandattwothirds",
                () -> SwimEffortGameTests::theFlagClearsOnLandAtTwoThirds);
        TEST_FUNCTIONS.register("abanksearchendsinthetickinwhichafightstarts",
                () -> SwimEffortGameTests::aBankSearchEndsInTheTickInWhichAFightStarts);
        TEST_FUNCTIONS.register("afterafailedsearchathirstyswimmermaywalktoitswater",
                () -> SwimEffortGameTests::afterAFailedSearchAThirstySwimmerMayWalkToItsWater);
        TEST_FUNCTIONS.register("abanksearchgoesonwhenitswalkendsintheclimb",
                () -> SwimEffortGameTests::aBankSearchGoesOnWhenItsWalkEndsInTheClimb);
        TEST_FUNCTIONS.register("thebanksearchendsonarrival",
                () -> SwimEffortGameTests::theBankSearchEndsOnArrival);
        TEST_FUNCTIONS.register("inalakewithnobankitkeepsitsgoalandsearchesonceper200ticks",
                () -> SwimEffortGameTests::inALakeWithNoBankItKeepsItsGoalAndSearchesOncePer200Ticks);
        TEST_FUNCTIONS.register("twentytiredswimmerswiththesameidphasestartatmosttwosearchesinonetick",
                () -> SwimEffortGameTests::twentyTiredSwimmersWithTheSameIdPhaseStartAtMostTwoSearchesInOneTick);
        TEST_FUNCTIONS.register("thetiredflagsurvivessaveandload",
                () -> SwimEffortGameTests::theTiredFlagSurvivesSaveAndLoad);
        TEST_FUNCTIONS.register("onanunevenbankatiredswimmergetsoutattheonlylowplace",
                () -> SwimEffortGameTests::onAnUnevenBankATiredSwimmerGetsOutAtTheOnlyLowPlace);
        TEST_FUNCTIONS.register("fourtiredswimmersgetoutatthesameexit",
                () -> SwimEffortGameTests::fourTiredSwimmersGetOutAtTheSameExit);
        TEST_FUNCTIONS.register("atiredswimmergoestotheopenbanknottotheonebehindanelectricfence",
                () -> SwimEffortGameTests::aTiredSwimmerGoesToTheOpenBankNotToTheOneBehindAnElectricFence);
        TEST_FUNCTIONS.register("atiredswimmergoesonwiththewayofitsclimbout",
                () -> SwimEffortGameTests::aTiredSwimmerGoesOnWithTheWayOfItsClimbOut);
        TEST_FUNCTIONS.register("atiredcalfgoestothebanknottoitsparent",
                () -> SwimEffortGameTests::aTiredCalfGoesToTheBankNotToItsParent);
        TEST_FUNCTIONS.register("ashelfinthewaterisabankanddrygroundbehindthewallisnone",
                () -> SwimEffortGameTests::aShelfInTheWaterIsABankAndDryGroundBehindTheWallIsNone);
        TEST_FUNCTIONS.register("abankinachunkthatdoesnottickisnotfoundandnochunkloads",
                () -> SwimEffortGameTests::aBankInAChunkThatDoesNotTickIsNotFoundAndNoChunkLoads);
        TEST_FUNCTIONS.register("avelociraptorinachaseswimsoneandahalftimesasfastasacalmone",
                () -> LivingSwimmerGameTests::aVelociraptorInAChaseSwimsOneAndAHalfTimesAsFastAsACalmOne);
        TEST_FUNCTIONS.register("atyrannosaurusinachaseswimsoneandahalftimesasfastasacalmone",
                () -> LivingSwimmerGameTests::aTyrannosaurusInAChaseSwimsOneAndAHalfTimesAsFastAsACalmOne);
        TEST_FUNCTIONS.register("adilophosaurusinachaseswimsoneandahalftimesasfastasacalmone",
                () -> LivingSwimmerGameTests::aDilophosaurusInAChaseSwimsOneAndAHalfTimesAsFastAsACalmOne);
        TEST_FUNCTIONS.register("ahungryhunterwithnopreygoestothebankwhenitsstaminaisempty",
                () -> LivingSwimmerGameTests::aHungryHunterWithNoPreyGoesToTheBankWhenItsStaminaIsEmpty);
        TEST_FUNCTIONS.register("astarvinganimalthatistiredfromaswimrestsandthengoestoitsfood",
                () -> LivingSwimmerGameTests::aStarvingAnimalThatIsTiredFromASwimRestsAndThenGoesToItsFood);
        TEST_FUNCTIONS.register("ahungryanimalwithhalfitsstaminarestsonuntilitmayswim",
                () -> LivingSwimmerGameTests::aHungryAnimalWithHalfItsStaminaRestsOnUntilItMaySwim);
        TEST_FUNCTIONS.register("anadultvelociraptorreachesfoodonatwoblockledgewithnoramp",
                () -> JumpGameTests::anAdultVelociraptorReachesFoodOnATwoBlockLedgeWithNoRamp);
        TEST_FUNCTIONS.register("ajumpwaitsuntilitslandingisfree",
                () -> JumpGameTests::aJumpWaitsUntilItsLandingIsFree);
        TEST_FUNCTIONS.register("nobodyjumpsintoadeadendthatitcannotleave",
                () -> JumpGameTests::nobodyJumpsIntoADeadEndThatItCannotLeave);
        TEST_FUNCTIONS.register("aledgeunderalowroofgivesnolaunch",
                () -> JumpGameTests::aLedgeUnderALowRoofGivesNoLaunch);
        TEST_FUNCTIONS.register("theflightfollowstheplanboxeswithinahundredthofablock",
                () -> JumpGameTests::theFlightFollowsThePlanBoxesWithinAHundredthOfABlock);
        TEST_FUNCTIONS.register("ajumpwhosewalkhasendedendsinastand",
                () -> JumpGameTests::aJumpWhoseWalkHasEndedEndsInAStand);
        TEST_FUNCTIONS.register("agallimimushatchlingdoesnotjumpatwoblockrise",
                () -> JumpGameTests::aGallimimusHatchlingDoesNotJumpATwoBlockRise);
        TEST_FUNCTIONS.register("atmostonejumppertenticks",
                () -> JumpGameTests::atMostOneJumpPerTenTicks);
        TEST_FUNCTIONS.register("alongjumpgapintheconfigholdsthenextjump",
                () -> JumpGameTests::aLongJumpGapInTheConfigHoldsTheNextJump);
        TEST_FUNCTIONS.register("anadultvelociraptorandanadultgallimimusjumpanoakfencetoreachfood",
                () -> JumpGameTests::anAdultVelociraptorAndAnAdultGallimimusJumpAnOakFenceToReachFood);
        TEST_FUNCTIONS.register("agallimimusatsizeratiosevententhsdoesnotjumpanoakfence",
                () -> JumpGameTests::aGallimimusAtSizeRatioSevenTenthsDoesNotJumpAnOakFence);
        TEST_FUNCTIONS.register("fouranimalsjumpatonenarrowplaceonunevenground",
                () -> JumpGameTests::fourAnimalsJumpAtOneNarrowPlaceOnUnevenGround);
        TEST_FUNCTIONS.register("ajumpthatlandsinwaterendsitsoperationinthattick",
                () -> JumpGameTests::aJumpThatLandsInWaterEndsItsOperationInThatTick);
        TEST_FUNCTIONS.register("agallimimusjumpsoutfromthemoundwiththepoweron",
                () -> JumpGameTests::aGallimimusJumpsOutFromTheMoundWithThePowerOn);
        TEST_FUNCTIONS.register("onlevelgrounditmakesnojumpatalowsecurityfence",
                () -> JumpGameTests::onLevelGroundItMakesNoJumpAtALowSecurityFence);
        TEST_FUNCTIONS.register("onehundredgallimimusplantheirjumpsoverroughground",
                () -> JumpGameTests::oneHundredGallimimusPlanTheirJumpsOverRoughGround);
        TEST_FUNCTIONS.register("avelociraptorthatstepsdowntoitstakeoffplacejumpsfromthere",
                () -> JumpGameTests::aVelociraptorThatStepsDownToItsTakeOffPlaceJumpsFromThere);
        TEST_FUNCTIONS.register("avelociraptorjumpsfromthetopofasteppedslope",
                () -> JumpGameTests::aVelociraptorJumpsFromTheTopOfASteppedSlope);
        TEST_FUNCTIONS.register("ajumpendswhenthebodyispushedoffitsplan",
                () -> JumpGameTests::aJumpEndsWhenTheBodyIsPushedOffItsPlan);
        TEST_FUNCTIONS.register("ananimalwaitsahundredticksafterajumpthatfailed",
                () -> JumpGameTests::anAnimalWaitsAHundredTicksAfterAJumpThatFailed);
        TEST_FUNCTIONS.register("avelociraptormakesnojumpoutofacobweb",
                () -> JumpGameTests::aVelociraptorMakesNoJumpOutOfACobweb);
        TEST_FUNCTIONS.register("ahuntermakesnojumpdownfourblocks",
                () -> JumpGameTests::aHunterMakesNoJumpDownFourBlocks);
        TEST_FUNCTIONS.register("ananimalplansapathinthetickafteritsjump",
                () -> JumpGameTests::anAnimalPlansAPathInTheTickAfterItsJump);
        TEST_FUNCTIONS.register("avelociraptorjumpsontoawallandwalksalongittoitsgoal",
                () -> JumpGameTests::aVelociraptorJumpsOntoAWallAndWalksAlongItToItsGoal);
        TEST_FUNCTIONS.register("ajumpendsinthetickinwhichthebodyrisesintowater",
                () -> JumpGameTests::aJumpEndsInTheTickInWhichTheBodyRisesIntoWater);
        TEST_FUNCTIONS.register("ajumpbesidewatergoeson",
                () -> JumpGameTests::aJumpBesideWaterGoesOn);
        // F2.2: the one jump rule with the jump gene.
        TEST_FUNCTIONS.register("acalmonejumpsafenceinitsrise",
                () -> JumpRuleGameTests::aCalmOneJumpsAFenceInItsRise);
        TEST_FUNCTIONS.register("athreeblockfenceholdsit",
                () -> JumpRuleGameTests::aThreeBlockFenceHoldsIt);
        TEST_FUNCTIONS.register("withtheplusthirtygeneitclearsthepoweredthreeblockfence",
                () -> JumpRuleGameTests::withThePlusThirtyGeneItClearsThePoweredThreeBlockFence);
        TEST_FUNCTIONS.register("therollofthehatchchangesnojump",
                () -> JumpRuleGameTests::theRollOfTheHatchChangesNoJump);
        TEST_FUNCTIONS.register("ayoungwiththegenejumpsitsshare",
                () -> JumpRuleGameTests::aYoungWithTheGeneJumpsItsShare);
        TEST_FUNCTIONS.register("thehighestgenedoesnotcleareightblocks",
                () -> JumpRuleGameTests::theHighestGeneDoesNotClearEightBlocks);
        TEST_FUNCTIONS.register("powerthatgoesonduringthewalkstopsajumpontothefence",
                () -> JumpRuleGameTests::powerThatGoesOnDuringTheWalkStopsAJumpOntoTheFence);
        TEST_FUNCTIONS.register("ablockedlandinggivesnojump",
                () -> JumpRuleGameTests::aBlockedLandingGivesNoJump);
        TEST_FUNCTIONS.register("alowroofgivesnojump",
                () -> JumpRuleGameTests::aLowRoofGivesNoJump);
        TEST_FUNCTIONS.register("hungerchangesnojumplimit",
                () -> JumpRuleGameTests::hungerChangesNoJumpLimit);
        TEST_FUNCTIONS.register("thesearchthetakeoffandthestuckstepsagree",
                () -> JumpRuleGameTests::theSearchTheTakeOffAndTheStuckStepsAgree);
        TEST_FUNCTIONS.register("everyitemblockanimalandtabofthemodhasanenglishline",
                () -> LanguageGameTests::everyItemBlockAnimalAndTabOfTheModHasAnEnglishLine);
        TEST_FUNCTIONS.register("eachlabblockhasthemachinevalues",
                () -> SolidBlockGameTests::eachLabBlockHasTheMachineValues);
        TEST_FUNCTIONS.register("eachcablehasthecablevalues",
                () -> SolidBlockGameTests::eachCableHasTheCableValues);
        TEST_FUNCTIONS.register("fencepostsandwiresstillhavezero",
                () -> SolidBlockGameTests::fencePostsAndWiresStillHaveZero);
        TEST_FUNCTIONS.register("everyblockofthemodhasitsexpectedmapcolour",
                () -> SolidBlockGameTests::everyBlockOfTheModHasItsExpectedMapColour);
        TEST_FUNCTIONS.register("everystateofthelabblocksisclosedforlandpaths",
                () -> SolidBlockGameTests::everyStateOfTheLabBlocksIsClosedForLandPaths);
        TEST_FUNCTIONS.register("oneattacktickleavesasequencerstanding",
                () -> SolidBlockGameTests::oneAttackTickLeavesASequencerStanding);
        TEST_FUNCTIONS.register("apickaxebreaksasequencerfasterthanahandandbothdropeverypart",
                () -> SolidBlockGameTests::aPickaxeBreaksASequencerFasterThanAHandAndBothDropEveryPart);
        TEST_FUNCTIONS.register("abucketofwaterdoesnotreplaceacable",
                () -> SolidBlockGameTests::aBucketOfWaterDoesNotReplaceACable);
        TEST_FUNCTIONS.register("avillagerreachesabedbehindasequenceracablerowandanincubator",
                () -> SolidBlockGameTests::aVillagerReachesABedBehindASequencerACableRowAndAnIncubator);
        TEST_FUNCTIONS.register("theclimbposeofapartialtickistheposeofitsoneclockread",
                () -> EggOpeningGameTests::theClimbPoseOfAPartialTickIsThePoseOfItsOneClockRead);
        TEST_FUNCTIONS.register("abiomeonlyiniscavegivestheforestgroupunderaforest",
                () -> FossilGameTests::aBiomeOnlyInIsCaveGivesTheForestGroupUnderAForest);
        TEST_FUNCTIONS.register("abiomeonlyiniscavegivesnoneunderajungle",
                () -> FossilGameTests::aBiomeOnlyInIsCaveGivesNoneUnderAJungle);
        TEST_FUNCTIONS.register("foreveryvanillabiomethenewrulegivesthegroupoftheoldrule",
                () -> FossilGameTests::forEveryVanillaBiomeTheNewRuleGivesTheGroupOfTheOldRule);
        TEST_FUNCTIONS.register("lushcavesstillgivethecavegroup",
                () -> FossilGameTests::lushCavesStillGiveTheCaveGroup);
        TEST_FUNCTIONS.register("thedeepdarkgivesnogroup",
                () -> FossilGameTests::theDeepDarkGivesNoGroup);
        TEST_FUNCTIONS.register("anamberblockinamodcavestoresthegroupofthelandabove",
                () -> FossilGameTests::anAmberBlockInAModCaveStoresTheGroupOfTheLandAbove);
        TEST_FUNCTIONS.register("aprocessorsavewithoneslotmoredropsthatitematitsfirsttick",
                () -> MachineFrameworkGameTests::aProcessorSaveWithOneSlotMoreDropsThatItemAtItsFirstTick);
        TEST_FUNCTIONS.register("asecondsaveandloaddropsnothingmore",
                () -> MachineFrameworkGameTests::aSecondSaveAndLoadDropsNothingMore);
        TEST_FUNCTIONS.register("aloadandsavewithnotickkeepsthelostitem",
                () -> MachineFrameworkGameTests::aLoadAndSaveWithNoTickKeepsTheLostItem);
        TEST_FUNCTIONS.register("amachinebrokenbeforeitsfirsttickdropsthelostitem",
                () -> MachineFrameworkGameTests::aMachineBrokenBeforeItsFirstTickDropsTheLostItem);
        TEST_FUNCTIONS.register("asaveoftodayloadsandsaveswitheverykey",
                () -> MachineFrameworkGameTests::aSaveOfTodayLoadsAndSavesWithEveryKey);
        TEST_FUNCTIONS.register("anunknownaddedkeysurvivesaloadandasave",
                () -> MachineFrameworkGameTests::anUnknownAddedKeySurvivesALoadAndASave);
        TEST_FUNCTIONS.register("everytaskoftheothermachineshasabar",
                () -> MachineFrameworkGameTests::everyTaskOfTheOtherMachinesHasABar);
        TEST_FUNCTIONS.register("agoldchipreplacesanironchipinasequencerandtheironchipisintheinventory",
                () -> MachineClickGameTests::aGoldChipReplacesAnIronChipInASequencerAndTheIronChipIsInTheInventory);
        TEST_FUNCTIONS.register("thesamewithafullinventory",
                () -> MachineClickGameTests::theSameWithAFullInventory);
        TEST_FUNCTIONS.register("agoldchipfromastackof2inafullinventorymovesnothing",
                () -> MachineClickGameTests::aGoldChipFromAStackOf2InAFullInventoryMovesNothing);
        TEST_FUNCTIONS.register("anequalchipdoesnothing",
                () -> MachineClickGameTests::anEqualChipDoesNothing);
        TEST_FUNCTIONS.register("oneclickswapsonce",
                () -> MachineClickGameTests::oneClickSwapsOnce);
        TEST_FUNCTIONS.register("foreverymachinescreeneverykindofclickoneveryslotkeepseveryitem",
                () -> MachineClickGameTests::forEveryMachineScreenEveryKindOfClickOnEverySlotKeepsEveryItem);
        TEST_FUNCTIONS.register("acreativecloneaddsexactlytheclonedstack",
                () -> MachineClickGameTests::aCreativeCloneAddsExactlyTheClonedStack);
        TEST_FUNCTIONS.register("afossilblockinamodcavestoresthegroupofthelandabove",
                () -> FossilGameTests::aFossilBlockInAModCaveStoresTheGroupOfTheLandAbove);
        TEST_FUNCTIONS.register("ahopperunderabasicgeneratorwithcoaltakesnothing",
                () -> GeneratorGameTests::aHopperUnderABasicGeneratorWithCoalTakesNothing);
        TEST_FUNCTIONS.register("afteralavabucketburnedthehoppertakestheemptybucket",
                () -> GeneratorGameTests::afterALavaBucketBurnedTheHopperTakesTheEmptyBucket);
        TEST_FUNCTIONS.register("asurvivalbreakofeachcellgiveseverypartandeveryslotonce",
                () -> MachineDropGameTests::aSurvivalBreakOfEachCellGivesEveryPartAndEverySlotOnce);
        TEST_FUNCTIONS.register("anexplosionoverseveralcellsgiveseverypartandeveryslotonce",
                () -> MachineDropGameTests::anExplosionOverSeveralCellsGivesEveryPartAndEverySlotOnce);
        TEST_FUNCTIONS.register("aquestionforthedropsthenaremovalgiveseverypartandeveryslotonce",
                () -> MachineDropGameTests::aQuestionForTheDropsThenARemovalGivesEveryPartAndEverySlotOnce);
        TEST_FUNCTIONS.register("aquestionforthedropsalonechangesnothing",
                () -> MachineDropGameTests::aQuestionForTheDropsAloneChangesNothing);
        TEST_FUNCTIONS.register("amachineacrossachunkbordergiveseverypartonce",
                () -> MachineDropGameTests::aMachineAcrossAChunkBorderGivesEveryPartOnce);
        TEST_FUNCTIONS.register("aprocessorat25percentwithadiamondchipendsafter75percentofthediamondtime",
                () -> ProcessorGameTests::aProcessorAt25PercentWithADiamondChipEndsAfter75PercentOfTheDiamondTime);
        TEST_FUNCTIONS.register("ahundredchipswapsandasavegivenomoreprogressthantheticksthatpassed",
                () -> ProcessorGameTests::aHundredChipSwapsAndASaveGiveNoMoreProgressThanTheTicksThatPassed);
        TEST_FUNCTIONS.register("synthesisat25percentneeds75percentofthenewtime",
                () -> SynthesisRunGameTests::synthesisAt25PercentNeeds75PercentOfTheNewTime);
        TEST_FUNCTIONS.register("ahundredsynthesischipswapsandasavekeeponlypaidwork",
                () -> SynthesisRunGameTests::aHundredSynthesisChipSwapsAndASaveKeepOnlyPaidWork);
        TEST_FUNCTIONS.register("achangeddrivestillrestartssequencing",
                () -> SynthesisRunGameTests::aChangedDriveStillRestartsSequencing);
        TEST_FUNCTIONS.register("aprintat25percentneeds75percentofthenewtime",
                () -> EggPrinterGameTests::aPrintAt25PercentNeeds75PercentOfTheNewTime);
        TEST_FUNCTIONS.register("ahundredprinterchipswapsandasavekeeponlypaidwork",
                () -> EggPrinterGameTests::aHundredPrinterChipSwapsAndASaveKeepOnlyPaidWork);
        TEST_FUNCTIONS.register("aneggat25percentneeds75percentofthenewtime",
                () -> IncubatorRunGameTests::anEggAt25PercentNeeds75PercentOfTheNewTime);
        TEST_FUNCTIONS.register("ahundredbulbswapsandasavekeeponlypaidwork",
                () -> IncubatorRunGameTests::aHundredBulbSwapsAndASaveKeepOnlyPaidWork);
        TEST_FUNCTIONS.register("manyswapswithasaveandaloadathalfatickgivenoprogressandlosenone",
                () -> IncubatorRunGameTests::manySwapsWithASaveAndALoadAtHalfATickGiveNoProgressAndLoseNone);
        TEST_FUNCTIONS.register("aredbodycomesbackafterabreakandarebuild",
                () -> DyedItemGameTests::aRedBodyComesBackAfterABreakAndARebuild);
        TEST_FUNCTIONS.register("ablueglasscomesbackwithitsglasspart",
                () -> DyedItemGameTests::aBlueGlassComesBackWithItsGlassPart);
        TEST_FUNCTIONS.register("abasewitharedbodyandalidfromablueglassmachinegiveredandblue",
                () -> DyedItemGameTests::aBaseWithARedBodyAndALidFromABlueGlassMachineGiveRedAndBlue);
        TEST_FUNCTIONS.register("aplainmachinegivesabasewithnocomponent",
                () -> DyedItemGameTests::aPlainMachineGivesABaseWithNoComponent);
        TEST_FUNCTIONS.register("adyedbasedoesnotstackwithaplainone",
                () -> DyedItemGameTests::aDyedBaseDoesNotStackWithAPlainOne);
        TEST_FUNCTIONS.register("aglasspartwithonlyaglasscolourhasglassdyeandthebasehasnone",
                () -> DyedItemGameTests::aGlassPartWithOnlyAGlassColourHasGlassDyeAndTheBaseHasNone);
        TEST_FUNCTIONS.register("abreakatapartcellandanexplosionkeepthecolours",
                () -> DyedItemGameTests::aBreakAtAPartCellAndAnExplosionKeepTheColours);
        TEST_FUNCTIONS.register("acreativemachineitemandpickblockareplain",
                () -> DyedItemGameTests::aCreativeMachineItemAndPickBlockArePlain);
        TEST_FUNCTIONS.register("thecontentsstilldroponce",
                () -> DyedItemGameTests::theContentsStillDropOnce);
        TEST_FUNCTIONS.register("apaintedpartdropswithitscolour",
                () -> DyedItemGameTests::aPaintedPartDropsWithItsColour);
        TEST_FUNCTIONS.register("apartplacedagaingivesitscolourback",
                () -> DyedItemGameTests::aPartPlacedAgainGivesItsColourBack);
        TEST_FUNCTIONS.register("aredarmbaseonablueincubatorstaysred",
                () -> DyedItemGameTests::aRedArmBaseOnABlueIncubatorStaysRed);
        TEST_FUNCTIONS.register("anunpaintedpartisplainandstacks",
                () -> DyedItemGameTests::anUnpaintedPartIsPlainAndStacks);
        TEST_FUNCTIONS.register("thebodyandthelidcarrybodyandglassapart",
                () -> DyedItemGameTests::theBodyAndTheLidCarryBodyAndGlassApart);
        TEST_FUNCTIONS.register("adyeclickpaintseverypart",
                () -> DyedItemGameTests::aDyeClickPaintsEveryPart);
        TEST_FUNCTIONS.register("abasicgeneratornamednorthfencekeepsitsdyeanditsname",
                () -> GeneratorGameTests::aBasicGeneratorNamedNorthFenceKeepsItsDyeAndItsName);
        TEST_FUNCTIONS.register("aplainbasicgeneratorgivesaplainitem",
                () -> GeneratorGameTests::aPlainBasicGeneratorGivesAPlainItem);
        TEST_FUNCTIONS.register("eachmachineendsaruninitstimedividedbythefactor",
                () -> LabSpeedGameTests::eachMachineEndsARunInItsTimeDividedByTheFactor);
        TEST_FUNCTIONS.register("eachmachineusesthesameenergyperrun",
                () -> LabSpeedGameTests::eachMachineUsesTheSameEnergyPerRun);
        TEST_FUNCTIONS.register("theincubatorusesthesameplantmatterperrun",
                () -> LabSpeedGameTests::theIncubatorUsesTheSamePlantMatterPerRun);
        TEST_FUNCTIONS.register("withtoolittlepoweramachineslowsdownasbefore",
                () -> LabSpeedGameTests::withTooLittlePowerAMachineSlowsDownAsBefore);
        TEST_FUNCTIONS.register("asequenceratfactor10paysitswholedraw",
                () -> LabSpeedGameTests::aSequencerAtFactor10PaysItsWholeDraw);
        TEST_FUNCTIONS.register("aprocessorrunof48000ticksshowsitstimeleft",
                () -> LabSpeedGameTests::aProcessorRunOf48000TicksShowsItsTimeLeft);
        TEST_FUNCTIONS.register("theprocessorsticksleftholdthefactor",
                () -> LabSpeedGameTests::theProcessorsTicksLeftHoldTheFactor);
        TEST_FUNCTIONS.register("energyabovealoweredbufferstaysthroughasaveandaload",
                () -> LabSpeedGameTests::energyAboveALoweredBufferStaysThroughASaveAndALoad);
        TEST_FUNCTIONS.register("atthetopplantmatterrateandfactor10eachticktakes10units",
                () -> LabSpeedGameTests::atTheTopPlantMatterRateAndFactor10EachTickTakes10Units);
        TEST_FUNCTIONS.register("asavewithonlytheolddrainkeyloadsitsshare",
                () -> IncubatorSupplyGameTests::aSaveWithOnlyTheOldDrainKeyLoadsItsShare);
        TEST_FUNCTIONS.register("adestroyedpouchwith3stacksdropsexactlythese3stacksonceandnopouch",
                () -> FossilGameTests::aDestroyedPouchWith3StacksDropsExactlyThese3StacksOnceAndNoPouch);
        TEST_FUNCTIONS.register("amoveduringaturnsendstheshownangleandaremovaldoesnot",
                () -> IncubatorArmGameTests::aMoveDuringATurnSendsTheShownAngleAndARemovalDoesNot);
        TEST_FUNCTIONS.register("thekitholdseveryupgradethatamachinetakes",
                () -> MachineKitGameTests::theKitHoldsEveryUpgradeThatAMachineTakes);
        TEST_FUNCTIONS.register("thekitholdstheironthegoldandthediamondfilter",
                () -> MachineKitGameTests::theKitHoldsTheIronTheGoldAndTheDiamondFilter);
        TEST_FUNCTIONS.register("thekitholdsnodevitem",
                () -> MachineKitGameTests::theKitHoldsNoDevItem);
        TEST_FUNCTIONS.register("thekitholdsnopartofthetestmachine",
                () -> MachineKitGameTests::theKitHoldsNoPartOfTheTestMachine);
        TEST_FUNCTIONS.register("everynublarblockwithablockentityisintherelocationtag",
                () -> RelocationTagGameTests::everyNublarBlockWithABlockEntityIsInTheRelocationTag);
        TEST_FUNCTIONS.register("everydinosaurisinthecapturingtag",
                () -> RelocationTagGameTests::everyDinosaurIsInTheCapturingTag);
        TEST_FUNCTIONS.register("onlytheownergetsthedeathmessage",
                () -> DeathMessageGameTests::onlyTheOwnerGetsTheDeathMessage);
        TEST_FUNCTIONS.register("withthegameruleoffnobodygetsone",
                () -> DeathMessageGameTests::withTheGameRuleOffNobodyGetsOne);
        TEST_FUNCTIONS.register("ananimalwithnoownersendsnomessage",
                () -> DeathMessageGameTests::anAnimalWithNoOwnerSendsNoMessage);
        TEST_FUNCTIONS.register("bothoresareinthecommonoretag",
                () -> RelocationTagGameTests::bothOresAreInTheCommonOreTag);
        TEST_FUNCTIONS.register("adyedsequencerandeggprinterkeeptheirrendereratrest",
                () -> DyedLookGameTests::aDyedSequencerAndEggPrinterKeepTheirRendererAtRest);
        TEST_FUNCTIONS.register("amachinewithnodyegoestoitsidlemodel",
                () -> DyedLookGameTests::aMachineWithNoDyeGoesToItsIdleModel);
        TEST_FUNCTIONS.register("awetspongebringstheidlemodelback",
                () -> DyedLookGameTests::aWetSpongeBringsTheIdleModelBack);
        TEST_FUNCTIONS.register("abasicgeneratorsetsandclearsdyedwithitsdye",
                () -> DyedLookGameTests::aBasicGeneratorSetsAndClearsDyedWithItsDye);
        TEST_FUNCTIONS.register("adyedbasicgeneratoritemplacesadyedblock",
                () -> DyedLookGameTests::aDyedBasicGeneratorItemPlacesADyedBlock);
        TEST_FUNCTIONS.register("theplatformblendstartsagainwhenaprintends",
                () -> EggPrinterGameTests::thePlatformBlendStartsAgainWhenAPrintEnds);
        TEST_FUNCTIONS.register("apausedprintkeepsitsneedleflag",
                () -> EggPrinterGameTests::aPausedPrintKeepsItsNeedleFlag);
        TEST_FUNCTIONS.register("thehitboxissetbeforethecheckoftheplaceandafterasync",
                () -> PlacedEggGameTests::theHitBoxIsSetBeforeTheCheckOfThePlaceAndAfterASync);
        TEST_FUNCTIONS.register("amalerexclimbsoutusingthemalebounds",
                () -> PlacedEggGameTests::aMaleRexClimbsOutUsingTheMaleBounds);
        TEST_FUNCTIONS.register("abrokenplacedeggsendsbitswiththetintofitsspecies",
                () -> PlacedEggGameTests::aBrokenPlacedEggSendsBitsWithTheTintOfItsSpecies);
        TEST_FUNCTIONS.register("twospecieswithoneeggmodelsendtwotints",
                () -> PlacedEggGameTests::twoSpeciesWithOneEggModelSendTwoTints);
        TEST_FUNCTIONS.register("abrokenprintsendsbitswiththetintofitsspecies",
                () -> EggPrinterGameTests::aBrokenPrintSendsBitsWithTheTintOfItsSpecies);
        // The test tools of F2.2 and the feeder scan at the edge of the loaded land.
        // F2.2: the measuring test of the walk, and the cost of 100 walking animals.
        TEST_FUNCTIONS.register("eachbodywalksfortyblocksstraight",
                () -> WalkMeasureGameTests::eachBodyWalksFortyBlocksStraight);
        TEST_FUNCTIONS.register("eachbodywalksthroughitspassingcorners",
                () -> WalkMeasureGameTests::eachBodyWalksThroughItsPassingCorners);
        TEST_FUNCTIONS.register("eachbodystandsbeforeacornerthatisnarrowerthanitsbox",
                () -> WalkMeasureGameTests::eachBodyStandsBeforeACornerThatIsNarrowerThanItsBox);
        TEST_FUNCTIONS.register("eachbodycomestoacornerthatitcannotturnin",
                () -> WalkMeasureGameTests::eachBodyComesToACornerThatItCannotTurnIn);
        TEST_FUNCTIONS.register("eachbodywalksfivebends",
                () -> WalkMeasureGameTests::eachBodyWalksFiveBends);
        TEST_FUNCTIONS.register("eachbodywalkstoagoalbehindandbesideit",
                () -> WalkMeasureGameTests::eachBodyWalksToAGoalBehindAndBesideIt);
        TEST_FUNCTIONS.register("eachbodyturnsroundinopenground",
                () -> WalkMeasureGameTests::eachBodyTurnsRoundInOpenGround);
        TEST_FUNCTIONS.register("eachbodywalksthroughalanethatistoonarrowtoturnin",
                () -> WalkMeasureGameTests::eachBodyWalksThroughALaneThatIsTooNarrowToTurnIn);
        TEST_FUNCTIONS.register("eachspecieswalksthroughawoodwithnostop",
                () -> WalkMeasureGameTests::eachSpeciesWalksThroughAWoodWithNoStop);
        TEST_FUNCTIONS.register("eachspecieswalksoverahillwithnostop",
                () -> WalkMeasureGameTests::eachSpeciesWalksOverAHillWithNoStop);
        TEST_FUNCTIONS.register("eachspecieswalksupanddownstairswithnostop",
                () -> WalkMeasureGameTests::eachSpeciesWalksUpAndDownStairsWithNoStop);
        TEST_FUNCTIONS.register("eachspecieswalksoverslabswithnostop",
                () -> WalkMeasureGameTests::eachSpeciesWalksOverSlabsWithNoStop);
        TEST_FUNCTIONS.register("amadeupbodywalkseveryscene",
                () -> WalkMeasureGameTests::aMadeUpBodyWalksEveryScene);
        TEST_FUNCTIONS.register("onehundredadultsoffivespecieswalktheirjourneys",
                () -> WalkCostGameTests::oneHundredAdultsOfFiveSpeciesWalkTheirJourneys);
        TEST_FUNCTIONS.register("onehundredgallimimuswalktheirjourneys",
                () -> WalkCostGameTests::oneHundredGallimimusWalkTheirJourneys);
        TEST_FUNCTIONS.register("twentygallimimusstrollinonepaddock",
                () -> WalkCostGameTests::twentyGallimimusStrollInOnePaddock);
        TEST_FUNCTIONS.register("fiftygallimimusstrollinonepaddock",
                () -> WalkCostGameTests::fiftyGallimimusStrollInOnePaddock);
        TEST_FUNCTIONS.register("onehundredgallimimusstrollinonepaddock",
                () -> WalkCostGameTests::oneHundredGallimimusStrollInOnePaddock);
        TEST_FUNCTIONS.register("onehundredfortygallimimuswalkaboutinaclearing",
                () -> WalkCostGameTests::oneHundredFortyGallimimusWalkAboutInAClearing);
        TEST_FUNCTIONS.register("braincostcalmgallimimus20",
                () -> BrainCostGameTests::brainCostCalmGallimimus20);
        TEST_FUNCTIONS.register("braincostcalmgallimimus50",
                () -> BrainCostGameTests::brainCostCalmGallimimus50);
        TEST_FUNCTIONS.register("braincostcalmgallimimus100",
                () -> BrainCostGameTests::brainCostCalmGallimimus100);
        TEST_FUNCTIONS.register("braincostcalmtriceratops20",
                () -> BrainCostGameTests::brainCostCalmTriceratops20);
        TEST_FUNCTIONS.register("braincostcalmtriceratops50",
                () -> BrainCostGameTests::brainCostCalmTriceratops50);
        TEST_FUNCTIONS.register("braincostcalmtriceratops100",
                () -> BrainCostGameTests::brainCostCalmTriceratops100);
        TEST_FUNCTIONS.register("braincosthungrythirstyvelociraptors20",
                () -> BrainCostGameTests::brainCostHungryThirstyVelociraptors20);
        TEST_FUNCTIONS.register("braincosthungrythirstyvelociraptors50",
                () -> BrainCostGameTests::brainCostHungryThirstyVelociraptors50);
        TEST_FUNCTIONS.register("braincosthungrythirstyvelociraptors100",
                () -> BrainCostGameTests::brainCostHungryThirstyVelociraptors100);
        TEST_FUNCTIONS.register("braincostnighttyrannosaurus20",
                () -> BrainCostGameTests::brainCostNightTyrannosaurus20);
        TEST_FUNCTIONS.register("braincostnighttyrannosaurus50",
                () -> BrainCostGameTests::brainCostNightTyrannosaurus50);
        TEST_FUNCTIONS.register("braincostnighttyrannosaurus100",
                () -> BrainCostGameTests::brainCostNightTyrannosaurus100);
        TEST_FUNCTIONS.register("braincostsearchingtriceratops20",
                () -> BrainCostGameTests::brainCostSearchingTriceratops20);
        TEST_FUNCTIONS.register("braincostsearchingtriceratops50",
                () -> BrainCostGameTests::brainCostSearchingTriceratops50);
        TEST_FUNCTIONS.register("braincostsearchingtriceratops100",
                () -> BrainCostGameTests::brainCostSearchingTriceratops100);
        TEST_FUNCTIONS.register("thegametestserverrunswithapathbudgetofonethousand",
                () -> TestToolGameTests::theGameTestServerRunsWithAPathBudgetOfOneThousand);
        TEST_FUNCTIONS.register("inanenvironmentwiththevaluefourthebudgetreadsfour",
                () -> TestToolGameTests::inAnEnvironmentWithTheValueFourTheBudgetReadsFour);
        TEST_FUNCTIONS.register("afteranenvironmentwiththevaluefourthebudgetreadsonethousandagain",
                () -> TestToolGameTests::afterAnEnvironmentWithTheValueFourTheBudgetReadsOneThousandAgain);
        TEST_FUNCTIONS.register("thewalkverdictfailsforabodyinsideafixtureblock",
                () -> TestToolGameTests::theWalkVerdictFailsForABodyInsideAFixtureBlock);
        TEST_FUNCTIONS.register("thewalkverdictfailsforastepthatnoanimaltakes",
                () -> TestToolGameTests::theWalkVerdictFailsForAStepThatNoAnimalTakes);
        TEST_FUNCTIONS.register("thewalkverdictfailsforadeadandforaremovedanimal",
                () -> TestToolGameTests::theWalkVerdictFailsForADeadAndForARemovedAnimal);
        TEST_FUNCTIONS.register("theendofatestisnolossofawatchedanimal",
                () -> TestToolGameTests::theEndOfATestIsNoLossOfAWatchedAnimal);
        TEST_FUNCTIONS.register("ajumpoverafenceandafallofsixblockspassthewalkverdict",
                () -> TestToolGameTests::aJumpOverAFenceAndAFallOfSixBlocksPassTheWalkVerdict);
        TEST_FUNCTIONS.register("aloadatthedistanceofajourneytargetiscaught",
                () -> TestToolGameTests::aLoadAtTheDistanceOfAJourneyTargetIsCaught);
        TEST_FUNCTIONS.register("atestthatsharesitsenvironmentgetsnochunkloadwatch",
                () -> TestToolGameTests::aTestThatSharesItsEnvironmentGetsNoChunkLoadWatch);
        TEST_FUNCTIONS.register("thechunkloadwatchcatchesaplainblockreadpasttheedgeandnamesitsline",
                () -> TestToolGameTests::theChunkLoadWatchCatchesAPlainBlockReadPastTheEdgeAndNamesItsLine);
        TEST_FUNCTIONS.register("adinosaurattheedgeoftheloadedlandscansforfeedersandloadsnochunk",
                () -> TestToolGameTests::aDinosaurAtTheEdgeOfTheLoadedLandScansForFeedersAndLoadsNoChunk);
        TEST_FUNCTIONS.register("afeederinloadedlandisstillfound",
                () -> TestToolGameTests::aFeederInLoadedLandIsStillFound);
        TEST_FUNCTIONS.register("themovemetricsreadascriptedwalk",
                () -> TestToolGameTests::theMoveMetricsReadAScriptedWalk);
        // F2.2: how a path search runs and ends.
        TEST_FUNCTIONS.register("awalkcountsitssearches",
                () -> PathSearchGameTests::aWalkCountsItsSearches);
        TEST_FUNCTIONS.register("thenavigationtellshowitslastsearchended",
                () -> PathSearchGameTests::theNavigationTellsHowItsLastSearchEnded);
        TEST_FUNCTIONS.register("tenloneanimalsthatallwantapathinoneticksearchfourpertickandallwalkwithinfiveticks",
                () -> PathSearchGameTests::tenLoneAnimalsThatAllWantAPathInOneTickSearchFourPerTickAndAllWalkWithinFiveTicks);
        TEST_FUNCTIONS.register("arefusedneedwalkkeepsitsgoalandwritesnocannotreachtime",
                () -> PathSearchGameTests::aRefusedNeedWalkKeepsItsGoalAndWritesNoCannotReachTime);
        TEST_FUNCTIONS.register("fiveanimalsthateachaskfortwowaysineachtickallgetapath",
                () -> PathSearchGameTests::fiveAnimalsThatEachAskForTwoWaysInEachTickAllGetAPath);
        TEST_FUNCTIONS.register("awalkthatendswhileitssearchwaitsholdsnoplaceintheline",
                () -> PathSearchGameTests::aWalkThatEndsWhileItsSearchWaitsHoldsNoPlaceInTheLine);
        TEST_FUNCTIONS.register("ananimalthatunloadswhileitssearchwaitsholdsnoplaceintheline",
                () -> PathSearchGameTests::anAnimalThatUnloadsWhileItsSearchWaitsHoldsNoPlaceInTheLine);
        TEST_FUNCTIONS.register("ananimalthatdieswhileitssearchwaitsholdsnoplaceintheline",
                () -> PathSearchGameTests::anAnimalThatDiesWhileItsSearchWaitsHoldsNoPlaceInTheLine);
        TEST_FUNCTIONS.register("ananimalonaleadkeepsitspathwhileitsnextsearchisrefused",
                () -> PathSearchGameTests::anAnimalOnALeadKeepsItsPathWhileItsNextSearchIsRefused);
        TEST_FUNCTIONS.register("ahunterneartheendofitspathkeepsthatpathwhileitsnextsearchisrefused",
                () -> PathSearchGameTests::aHunterNearTheEndOfItsPathKeepsThatPathWhileItsNextSearchIsRefused);
        TEST_FUNCTIONS.register("arefusedsecondtrynearwaterrunsinalatertick",
                () -> PathSearchGameTests::aRefusedSecondTryNearWaterRunsInALaterTick);
        TEST_FUNCTIONS.register("ahunterononeroutewhosesecondtryforanewgoalisrefusednevergetstheoldrouteasthepathtothenewgoal",
                () -> PathSearchGameTests::aHunterOnOneRouteWhoseSecondTryForANewGoalIsRefusedNeverGetsTheOldRouteAsThePathToTheNewGoal);
        TEST_FUNCTIONS.register("ahunterwhosepreygoeselsewherewhileitssecondtrywaitsgetsnowaytotheoldplace",
                () -> PathSearchGameTests::aHunterWhosePreyGoesElsewhereWhileItsSecondTryWaitsGetsNoWayToTheOldPlace);
        TEST_FUNCTIONS.register("arefusedledgesearchmarksnoledgefailedandgoesoninthenexttick",
                () -> PathSearchGameTests::aRefusedLedgeSearchMarksNoLedgeFailedAndGoesOnInTheNextTick);
        TEST_FUNCTIONS.register("aswimmerwhoseclimboutsearchisrefusedasksagaininthenexttick",
                () -> PathSearchGameTests::aSwimmerWhoseClimbOutSearchIsRefusedAsksAgainInTheNextTick);
        TEST_FUNCTIONS.register("arefusedbanksearchclosesnobank",
                () -> PathSearchGameTests::aRefusedBankSearchClosesNoBank);
        TEST_FUNCTIONS.register("arefusedplanafterablockchangekeepsthepathandrunsinthenexttick",
                () -> PathSearchGameTests::aRefusedPlanAfterABlockChangeKeepsThePathAndRunsInTheNextTick);
        TEST_FUNCTIONS.register("achangedgoalinthetickofafailedsearchisrefusedandrunsinthenexttick",
                () -> PathSearchGameTests::aChangedGoalInTheTickOfAFailedSearchIsRefusedAndRunsInTheNextTick);
        TEST_FUNCTIONS.register("aboxedinanimalfailsatmostonenewsearchpertick",
                () -> PathSearchGameTests::aBoxedInAnimalFailsAtMostOneNewSearchPerTick);
        TEST_FUNCTIONS.register("asecondtryforthesametargetisnotthrottled",
                () -> PathSearchGameTests::aSecondTryForTheSameTargetIsNotThrottled);
        TEST_FUNCTIONS.register("abrachiosaurussearchvisitsnomorenodesthanitscap",
                () -> PathSearchGameTests::aBrachiosaurusSearchVisitsNoMoreNodesThanItsCap);
        TEST_FUNCTIONS.register("asearchonlandbesideashallowpondstopsattwohundredplaces",
                () -> PathSearchGameTests::aSearchOnLandBesideAShallowPondStopsAtTwoHundredPlaces);
        TEST_FUNCTIONS.register("asearchthatcomestodeepwaterlooksatmorethantwohundredplaces",
                () -> PathSearchGameTests::aSearchThatComesToDeepWaterLooksAtMoreThanTwoHundredPlaces);
        TEST_FUNCTIONS.register("eachspeciesstillfindsatwentyfourblockleg",
                () -> PathSearchGameTests::eachSpeciesStillFindsATwentyFourBlockLeg);
        TEST_FUNCTIONS.register("anadulttyrannosaurusbesideawallandanadultbrachiosaurusinadoorwaythreewideeachfindapathonthefirstsearch",
                () -> PathSearchGameTests::anAdultTyrannosaurusBesideAWallAndAnAdultBrachiosaurusInADoorwayThreeWideEachFindAPathOnTheFirstSearch);
        TEST_FUNCTIONS.register("agallimimusstandinginacactuspatchwalksoutofit",
                () -> PathSearchGameTests::aGallimimusStandingInACactusPatchWalksOutOfIt);
        TEST_FUNCTIONS.register("agallimimusstandinginpowdersnowwalksoutofit",
                () -> PathSearchGameTests::aGallimimusStandingInPowderSnowWalksOutOfIt);
        TEST_FUNCTIONS.register("agallimimusstandinginafirewalksoutofit",
                () -> PathSearchGameTests::aGallimimusStandingInAFireWalksOutOfIt);
        TEST_FUNCTIONS.register("awayoutofapatchleadsintonootherhazard",
                () -> PathSearchGameTests::aWayOutOfAPatchLeadsIntoNoOtherHazard);
        TEST_FUNCTIONS.register("withthecompareswitchonthecolumncachematchesinthecorridor",
                () -> PathSearchGameTests::withTheCompareSwitchOnTheColumnCacheMatchesInTheCorridor);
        TEST_FUNCTIONS.register("aswimmerinshallowwatergetsthesamenodeswiththecacheonandoff",
                () -> PathSearchGameTests::aSwimmerInShallowWaterGetsTheSameNodesWithTheCacheOnAndOff);
        TEST_FUNCTIONS.register("aloneadultbrachiosauruswalksafixedroutewiththecacheonandoffonthesamepathwithfewerthantwentythousandblockreads",
                () -> PathSearchGameTests::aLoneAdultBrachiosaurusWalksAFixedRouteWithTheCacheOnAndOffOnTheSamePathWithFewerThanTwentyThousandBlockReads);
        TEST_FUNCTIONS.register("ablockplacedontheroutebetweentwosearcheschangesthesecondpath",
                () -> PathSearchGameTests::aBlockPlacedOnTheRouteBetweenTwoSearchesChangesTheSecondPath);
        TEST_FUNCTIONS.register("withtworoutestheleadertakestheroomierturn",
                () -> PathSearchGameTests::withTwoRoutesTheLeaderTakesTheRoomierTurn);
        TEST_FUNCTIONS.register("withonerouteittakesthetightturnandarrives",
                () -> PathSearchGameTests::withOneRouteItTakesTheTightTurnAndArrives);
        TEST_FUNCTIONS.register("awindingonlyroutewiththreetightturnsthatfitsthesearchrangeisstillfound",
                () -> PathSearchGameTests::aWindingOnlyRouteWithThreeTightTurnsThatFitsTheSearchRangeIsStillFound);
        TEST_FUNCTIONS.register("withitsonlyroutethroughtheavoidedcellsthesearchstillfindsit",
                () -> PathSearchGameTests::withItsOnlyRouteThroughTheAvoidedCellsTheSearchStillFindsIt);
        TEST_FUNCTIONS.register("ananimalkeepsitspathwhenthewayrounddoesnotreachitsgoal",
                () -> PathSearchGameTests::anAnimalKeepsItsPathWhenTheWayRoundDoesNotReachItsGoal);
        TEST_FUNCTIONS.register("awideanimalstilltakesslantedstepsbesideaplacethatpaidaprice",
                () -> PathSearchGameTests::aWideAnimalStillTakesSlantedStepsBesideAPlaceThatPaidAPrice);
        TEST_FUNCTIONS.register("asearchwithjourneylimitsplansnojumpandnoswimtothatgoalandbothtoanothergoal",
                () -> PathSearchGameTests::aSearchWithJourneyLimitsPlansNoJumpAndNoSwimToThatGoalAndBothToAnotherGoal);
        TEST_FUNCTIONS.register("asearchwithasteplimitgoesdownahighbankandnotupit",
                () -> PathSearchGameTests::aSearchWithAStepLimitGoesDownAHighBankAndNotUpIt);
        TEST_FUNCTIONS.register("whenthelimitsofitsgoalgetlowerapathinusewithajumpaheadisgivenupandonewithnonestays",
                () -> PathSearchGameTests::whenTheLimitsOfItsGoalGetLowerAPathInUseWithAJumpAheadIsGivenUpAndOneWithNoneStays);
        TEST_FUNCTIONS.register("agallimimusonafencestaysontopuptothecornerpost",
                () -> PathSearchGameTests::aGallimimusOnAFenceStaysOnTopUpToTheCornerPost);
        TEST_FUNCTIONS.register("nosearchrunsbelowtheworldfloor",
                () -> PathSearchGameTests::noSearchRunsBelowTheWorldFloor);
        TEST_FUNCTIONS.register("asearchtoagoalwiththenodenumberofitsstartdoesnotendatthestart",
                () -> PathSearchGameTests::aSearchToAGoalWithTheNodeNumberOfItsStartDoesNotEndAtTheStart);
        // F2.2: gates, doors, take-offs, the edge of the water and gaps are entered lined up.
        TEST_FUNCTIONS.register("agaterightafterabendispassedinthemiddle",
                () -> PassPointGameTests::aGateRightAfterABendIsPassedInTheMiddle);
        TEST_FUNCTIONS.register("adoorrightafterabend",
                () -> PassPointGameTests::aDoorRightAfterABend);
        TEST_FUNCTIONS.register("atakeoffrightafterabend",
                () -> PassPointGameTests::aTakeOffRightAfterABend);
        TEST_FUNCTIONS.register("thewatersedgerightafterabend",
                () -> PassPointGameTests::theWatersEdgeRightAfterABend);
        TEST_FUNCTIONS.register("agatethatitcannotlineupwithisnotentered",
                () -> PassPointGameTests::aGateThatItCannotLineUpWithIsNotEntered);
        TEST_FUNCTIONS.register("agatethatclosesstopsitbeforethegate",
                () -> PassPointGameTests::aGateThatClosesStopsItBeforeTheGate);
        TEST_FUNCTIONS.register("apathtakenupagaindoesnotskipthegate",
                () -> PassPointGameTests::aPathTakenUpAgainDoesNotSkipTheGate);
        TEST_FUNCTIONS.register("inthetickofthelaunchitfacesitsflightandnotickoftheflightturnsit",
                () -> PassPointGameTests::inTheTickOfTheLaunchItFacesItsFlightAndNoTickOfTheFlightTurnsIt);
        TEST_FUNCTIONS.register("atakeoffthatitcannotlineupwithstaysopenfromthefront",
                () -> PassPointGameTests::aTakeOffThatItCannotLineUpWithStaysOpenFromTheFront);
        TEST_FUNCTIONS.register("twofailedtakeoffseachopenaftertheirown100ticks",
                () -> PassPointGameTests::twoFailedTakeOffsEachOpenAfterTheirOwn100Ticks);
        TEST_FUNCTIONS.register("aninthfailedtakeoffdoesnotreopenthefirst",
                () -> PassPointGameTests::aNinthFailedTakeOffDoesNotReopenTheFirst);
        TEST_FUNCTIONS.register("agapthreewideinalongwallispassedfromaslantwithatmostonewayback",
                () -> PassPointGameTests::aGapThreeWideInALongWallIsPassedFromASlantWithAtMostOneWayBack);
        TEST_FUNCTIONS.register("abrachiosaurusonaleadcomesthroughanopengateofitswidth",
                () -> PassPointGameTests::aBrachiosaurusOnALeadComesThroughAnOpenGateOfItsWidth);
        TEST_FUNCTIONS.register("agapthreewideispassedfromastartthatfacesawayoralongthewall",
                () -> PassPointGameTests::aGapThreeWideIsPassedFromAStartThatFacesAwayOrAlongTheWall);
        TEST_FUNCTIONS.register("atriceratopsfromafarpassesagapaswideasitselfwithatmostonewayback",
                () -> PassPointGameTests::aTriceratopsFromAfarPassesAGapAsWideAsItselfWithAtMostOneWayBack);
        TEST_FUNCTIONS.register("aswimmerclimbsoutwithnoturnintheclimb",
                () -> ClimbOutGameTests::aSwimmerClimbsOutWithNoTurnInTheClimb);
        // F2.2: how an animal walks along its path: the straight way, the first tick, open gates.
        TEST_FUNCTIONS.register("adinosaurofwholenumberwidthadvancesthrougheverynode",
                () -> PathWalkGameTests::aDinosaurOfWholeNumberWidthAdvancesThroughEveryNode);
        TEST_FUNCTIONS.register("abodydoesnotslidepasttheendofawallintoaberrybush",
                () -> PathWalkGameTests::aBodyDoesNotSlidePastTheEndOfAWallIntoABerryBush);
        TEST_FUNCTIONS.register("withitsfirstpointbehinditananimalmakesnomoveawayfromthegoalinthefirsttenticks",
                () -> PathWalkGameTests::withItsFirstPointBehindItAnAnimalMakesNoMoveAwayFromTheGoalInTheFirstTenTicks);
        TEST_FUNCTIONS.register("onopengroundatriceratopswalksastraightlinetoalaternode",
                () -> PathWalkGameTests::onOpenGroundATriceratopsWalksAStraightLineToALaterNode);
        TEST_FUNCTIONS.register("theshortcutdoesnotcutacornerintoatrunk",
                () -> PathWalkGameTests::theShortcutDoesNotCutACornerIntoATrunk);
        TEST_FUNCTIONS.register("theshortcutisrefusedacrossafencearimandlava",
                () -> PathWalkGameTests::theShortcutIsRefusedAcrossAFenceARimAndLava);
        TEST_FUNCTIONS.register("ananimalwithawidecurveturnsoffbeforeawallanddoesnottouchit",
                () -> PathWalkGameTests::anAnimalWithAWideCurveTurnsOffBeforeAWallAndDoesNotTouchIt);
        TEST_FUNCTIONS.register("abrachiosaurusbesidealongwalldoesnotwalkbackwardtoagoalbehindit",
                () -> PathWalkGameTests::aBrachiosaurusBesideALongWallDoesNotWalkBackwardToAGoalBehindIt);
        TEST_FUNCTIONS.register("apaththatendsatthefootofastependsforananimalthatstandsonthestep",
                () -> PathTurnGameTests::aPathThatEndsAtTheFootOfAStepEndsForAnAnimalThatStandsOnTheStep);
        TEST_FUNCTIONS.register("apaththatendsatthefootofaledgeendsonthegroundthere",
                () -> PathTurnGameTests::aPathThatEndsAtTheFootOfALedgeEndsOnTheGroundThere);
        TEST_FUNCTIONS.register("abrachiosauruswithnopreycirclesnoplaceroundtheendofawall",
                () -> PathTurnGameTests::aBrachiosaurusWithNoPreyCirclesNoPlaceRoundTheEndOfAWall);
        TEST_FUNCTIONS.register("abrachiosaurusthatturnsattheendofawallcomestoitsgoalbesideit",
                () -> PathWalkGameTests::aBrachiosaurusThatTurnsAtTheEndOfAWallComesToItsGoalBesideIt);
        TEST_FUNCTIONS.register("agallimimusaimssquarethroughanopengatefromthreeblocksbefore",
                () -> PathWalkGameTests::aGallimimusAimsSquareThroughAnOpenGateFromThreeBlocksBefore);
        TEST_FUNCTIONS.register("aclosedgatechangesnothingandstaysclosed",
                () -> PathWalkGameTests::aClosedGateChangesNothingAndStaysClosed);
        TEST_FUNCTIONS.register("theaimendsoneblockpastthegate",
                () -> PathWalkGameTests::theAimEndsOneBlockPastTheGate);
        TEST_FUNCTIONS.register("awalkthatendsinanopendoublegateendsthere",
                () -> PathWalkGameTests::aWalkThatEndsInAnOpenDoubleGateEndsThere);
        TEST_FUNCTIONS.register("awalkthatendsinanopendoubledoorendsthere",
                () -> PathWalkGameTests::aWalkThatEndsInAnOpenDoubleDoorEndsThere);
        TEST_FUNCTIONS.register("afireinalanestopsananimalthattakesnostraightway",
                () -> PathWalkGameTests::aFireInALaneStopsAnAnimalThatTakesNoStraightWay);
        TEST_FUNCTIONS.register("afireonastepupstopsananimal",
                () -> PathWalkGameTests::aFireOnAStepUpStopsAnAnimal);
        TEST_FUNCTIONS.register("afirebelowastepdownstopsananimal",
                () -> PathWalkGameTests::aFireBelowAStepDownStopsAnAnimal);
        TEST_FUNCTIONS.register("arunneronrailsthatlosesitsgoaldoesnotrollintoafire",
                () -> PathWalkGameTests::aRunnerOnRailsThatLosesItsGoalDoesNotRollIntoAFire);
        TEST_FUNCTIONS.register("thefirstaimonanewpathleadspastablockthatjustcame",
                () -> PathWalkGameTests::theFirstAimOnANewPathLeadsPastABlockThatJustCame);
        TEST_FUNCTIONS.register("atriceratopsclimbsaslabpathoneslabatatimeanddoesnotstall",
                () -> PathWalkGameTests::aTriceratopsClimbsASlabPathOneSlabAtATimeAndDoesNotStall);
        // The leaves and logs that a body breaks (F2.2).
        TEST_FUNCTIONS.register(
                "arunningtyrannosaurusbreakstheleavesitsbodytouchesontwentyblocksofwoodwiththedropsofvanilla",
                () -> LeafBreakGameTests::aRunningTyrannosaurusBreaksTheLeavesItsBodyTouchesOnTwentyBlocksOfWoodWithTheDropsOfVanilla);
        TEST_FUNCTIONS.register("nostackisoveritslimit",
                () -> LeafBreakGameTests::noStackIsOverItsLimit);
        TEST_FUNCTIONS.register("notickbreaksmorethaneightleavesinthelevel",
                () -> LeafBreakGameTests::noTickBreaksMoreThanEightLeavesInTheLevel);
        TEST_FUNCTIONS.register("notickhasmorethanonebreaksoundforoneanimal",
                () -> LeafBreakGameTests::noTickHasMoreThanOneBreakSoundForOneAnimal);
        TEST_FUNCTIONS.register("awalkingtyrannosaurusbreaksnone",
                () -> LeafBreakGameTests::aWalkingTyrannosaurusBreaksNone);
        TEST_FUNCTIONS.register("awalkerbreaksnoleafandasprinterdoes",
                () -> LeafBreakGameTests::aWalkerBreaksNoLeafAndASprinterDoes);
        TEST_FUNCTIONS.register("ayoungonebelowitsgrowthvaluepassesandbreaksnone",
                () -> LeafBreakGameTests::aYoungOneBelowItsGrowthValuePassesAndBreaksNone);
        TEST_FUNCTIONS.register("onaclimbtheleavesastephigherbreaktoo",
                () -> LeafBreakGameTests::onAClimbTheLeavesAStepHigherBreakToo);
        TEST_FUNCTIONS.register("withmobgriefingoffnothingbreaksandalogstayssolid",
                () -> LeafBreakGameTests::withMobGriefingOffNothingBreaksAndALogStaysSolid);
        TEST_FUNCTIONS.register(
                "achargingtriceratopsthatcomesatawholelogfromthreeblocksawaybreaksitandpassesandacalmoneisstopped",
                () -> LeafBreakGameTests::aChargingTriceratopsThatComesAtAWholeLogFromThreeBlocksAwayBreaksItAndPassesAndACalmOneIsStopped);
        TEST_FUNCTIONS.register("aslantedchargetakesonlythelogsinitsway",
                () -> LeafBreakGameTests::aSlantedChargeTakesOnlyTheLogsInItsWay);
        TEST_FUNCTIONS.register("aleafthatwaitsstayswhenmobgriefinggoesoff",
                () -> LeafBreakGameTests::aLeafThatWaitsStaysWhenMobGriefingGoesOff);
        TEST_FUNCTIONS.register("achargebreaksnologfromthetickinwhichmobgriefinggoesoff",
                () -> LeafBreakGameTests::aChargeBreaksNoLogFromTheTickInWhichMobGriefingGoesOff);
        TEST_FUNCTIONS.register("onehundredleafdropswaitthestopsteprunsandtheworldholdsthesameitems",
                () -> LeafBreakGameTests::oneHundredLeafDropsWaitTheStopStepRunsAndTheWorldHoldsTheSameItems);
        TEST_FUNCTIONS.register("withnostopstepthesamedropsaremissing",
                () -> LeafBreakGameTests::withNoStopStepTheSameDropsAreMissing);
        // F2.2: the stuck detector and its ladder.
        TEST_FUNCTIONS.register("ananimalheldforahundredticksstartstheladder",
                () -> StuckGameTests::anAnimalHeldForAHundredTicksStartsTheLadder);
        TEST_FUNCTIONS.register("atriceratopsthatdrinksforthewholeclipwithawalktargettenblocksawayneverstartstheladder",
                () -> StuckGameTests::aTriceratopsThatDrinksForTheWholeClipWithAWalkTargetTenBlocksAwayNeverStartsTheLadder);
        TEST_FUNCTIONS.register("thesameanimalbehindablockitcannotpassstartsitatahundredticks",
                () -> StuckGameTests::theSameAnimalBehindABlockItCannotPassStartsItAtAHundredTicks);
        TEST_FUNCTIONS.register("astuckvelociraptorwithtwoequallanesnevertakesthecactuslane",
                () -> StuckGameTests::aStuckVelociraptorWithTwoEqualLanesNeverTakesTheCactusLane);
        TEST_FUNCTIONS.register("withalaneaheaditneverrunsback",
                () -> StuckGameTests::withALaneAheadItNeverRunsBack);
        TEST_FUNCTIONS.register("astuckanimalreachesthesnaprungandcontinues",
                () -> StuckGameTests::aStuckAnimalReachesTheSnapRungAndContinues);
        TEST_FUNCTIONS.register("asnapsetsnoanimalintoanotherone",
                () -> StuckGameTests::aSnapSetsNoAnimalIntoAnotherOne);
        TEST_FUNCTIONS.register("astuckraptorwithfreespotsonlyoutsideitsfencestaysinside",
                () -> StuckGameTests::aStuckRaptorWithFreeSpotsOnlyOutsideItsFenceStaysInside);
        TEST_FUNCTIONS.register("withonefreespotinsideitgoesthere",
                () -> StuckGameTests::withOneFreeSpotInsideItGoesThere);
        TEST_FUNCTIONS.register("atriceratopsatitsslowestwalkisnotstuck",
                () -> StuckGameTests::aTriceratopsAtItsSlowestWalkIsNotStuck);
        // F2.2: the movement box and the body box of an animal.
        TEST_FUNCTIONS.register("eachadulthastheboxandeyeheightofthetableinbothsizemodes",
                () -> MovementBoxGameTests::eachAdultHasTheBoxAndEyeHeightOfTheTableInBothSizeModes);
        TEST_FUNCTIONS.register("anadultbrachiosauruswalksthroughagapthreewideandthirteenhigh",
                () -> MovementBoxGameTests::anAdultBrachiosaurusWalksThroughAGapThreeWideAndThirteenHigh);
        TEST_FUNCTIONS.register("andfindsnopaththroughagaptwowide",
                () -> MovementBoxGameTests::andFindsNoPathThroughAGapTwoWide);
        TEST_FUNCTIONS.register("anadultbrachiosaurusclimbsatwoblockbank",
                () -> MovementBoxGameTests::anAdultBrachiosaurusClimbsATwoBlockBank);
        TEST_FUNCTIONS.register("anarrowateachpartofabrachiosaurushurtsit",
                () -> MovementBoxGameTests::anArrowAtEachPartOfABrachiosaurusHurtsIt);
        TEST_FUNCTIONS.register("anarrowatthesideofagallimimusoutsideitsmovementboxhurtsit",
                () -> MovementBoxGameTests::anArrowAtTheSideOfAGallimimusOutsideItsMovementBoxHurtsIt);
        TEST_FUNCTIONS.register("auseattheheadpartreachestheanimal",
                () -> MovementBoxGameTests::aUseAtTheHeadPartReachesTheAnimal);
        TEST_FUNCTIONS.register("ahitattheheadpartisahitattheanimal",
                () -> MovementBoxGameTests::aHitAtTheHeadPartIsAHitAtTheAnimal);
        TEST_FUNCTIONS.register("ahalfgrownbrachiosaurushaspartsofitsownsizeandaftergrowthofthenewsize",
                () -> MovementBoxGameTests::aHalfGrownBrachiosaurusHasPartsOfItsOwnSizeAndAfterGrowthOfTheNewSize);
        TEST_FUNCTIONS.register("aftersaveandloadtheanimalhasitspartsonceandnopartisinthesave",
                () -> MovementBoxGameTests::afterSaveAndLoadTheAnimalHasItsPartsOnceAndNoPartIsInTheSave);
        TEST_FUNCTIONS.register("abrachiosauruswithitsheadinarooftakesnosuffocationdamage",
                () -> MovementBoxGameTests::aBrachiosaurusWithItsHeadInARoofTakesNoSuffocationDamage);
        TEST_FUNCTIONS.register("agallimimuswithitseyesinstonestilldoes",
                () -> MovementBoxGameTests::aGallimimusWithItsEyesInStoneStillDoes);
        TEST_FUNCTIONS.register("agrowingtriceratopsbesideafenceneveroverlapsit",
                () -> MovementBoxGameTests::aGrowingTriceratopsBesideAFenceNeverOverlapsIt);
        TEST_FUNCTIONS.register("agallimimusunderaroofbetweenitsboxtopanditsheadstopsgrowingbeforeitsheadtouches",
                () -> MovementBoxGameTests::aGallimimusUnderARoofBetweenItsBoxTopAndItsHeadStopsGrowingBeforeItsHeadTouches);
        TEST_FUNCTIONS.register("ahalfgrownbrachiosaurusunderaroofstopsgrowingatthesizewhosebodyboxfitsunderit",
                () -> MovementBoxGameTests::aHalfGrownBrachiosaurusUnderARoofStopsGrowingAtTheSizeWhoseBodyBoxFitsUnderIt);
        TEST_FUNCTIONS.register("agallimimushasthedistancesofitsmovementbox",
                () -> MovementBoxGameTests::aGallimimusHasTheDistancesOfItsMovementBox);
        TEST_FUNCTIONS.register("aswimminggallimimusofsizeonepointtwogoesthroughaboatandoneofsizeonedoesnot",
                () -> MovementBoxGameTests::aSwimmingGallimimusOfSizeOnePointTwoGoesThroughABoatAndOneOfSizeOneDoesNot);
        TEST_FUNCTIONS.register("ananimalwhosechunkunloadstakesitspartswithit",
                () -> MovementBoxGameTests::anAnimalWhoseChunkUnloadsTakesItsPartsWithIt);
        TEST_FUNCTIONS.register("agallimimusthattouchesawallstepsasideandgrows",
                () -> MovementBoxGameTests::aGallimimusThatTouchesAWallStepsAsideAndGrows);
        TEST_FUNCTIONS.register("aboatonlandtakesnogallimimuswithawiderbody",
                () -> MovementBoxGameTests::aBoatOnLandTakesNoGallimimusWithAWiderBody);
        // F2.2: weapons, potions and searches at the body box of an animal.
        TEST_FUNCTIONS.register("apiercingbolthurtstwoanimalsinalineandnotthethird",
                () -> BodyHitGameTests::aPiercingBoltHurtsTwoAnimalsInALineAndNotTheThird);
        TEST_FUNCTIONS.register("anarrowthatdoesnodamagefallsinfrontoftheanimal",
                () -> BodyHitGameTests::anArrowThatDoesNoDamageFallsInFrontOfTheAnimal);
        TEST_FUNCTIONS.register("awitherskullandashulkerbulletataneckgivetheireffects",
                () -> BodyHitGameTests::aWitherSkullAndAShulkerBulletAtANeckGiveTheirEffects);
        TEST_FUNCTIONS.register("asplashpotionthatbreaksataneckworksinfull",
                () -> BodyHitGameTests::aSplashPotionThatBreaksAtANeckWorksInFull);
        TEST_FUNCTIONS.register("thepartsofananimalstaywithitinamovingminecart",
                () -> BodyHitGameTests::thePartsOfAnAnimalStayWithItInAMovingMinecart);
        TEST_FUNCTIONS.register("anarrowpassesavelociraptorintheboatofitsshooter",
                () -> BodyHitGameTests::anArrowPassesAVelociraptorInTheBoatOfItsShooter);
        TEST_FUNCTIONS.register("alingeringpotionthatbreaksataneckreachestheanimal",
                () -> BodyHitGameTests::aLingeringPotionThatBreaksAtANeckReachesTheAnimal);
        TEST_FUNCTIONS.register("alingeringpotionreachesaneckwhosefeetareinalowersection",
                () -> BodyHitGameTests::aLingeringPotionReachesANeckWhoseFeetAreInALowerSection);
        TEST_FUNCTIONS.register("asplashpotionreachesaneckwhosefeetareinalowersection",
                () -> BodyHitGameTests::aSplashPotionReachesANeckWhoseFeetAreInALowerSection);
        TEST_FUNCTIONS.register("afishinghookataneckholdstheanimal",
                () -> BodyHitGameTests::aFishingHookAtANeckHoldsTheAnimal);
        TEST_FUNCTIONS.register("aspearchargeatapartpushestheanimalandwearsthespearonce",
                () -> BodyHitGameTests::aSpearChargeAtAPartPushesTheAnimalAndWearsTheSpearOnce);
        TEST_FUNCTIONS.register("aspearheldagainstarunningvelociraptorhurtsitatitshead",
                () -> BodyHitGameTests::aSpearHeldAgainstARunningVelociraptorHurtsItAtItsHead);
        TEST_FUNCTIONS.register("aspectatorwhoclicksapartlooksthroughtheanimal",
                () -> BodyHitGameTests::aSpectatorWhoClicksAPartLooksThroughTheAnimal);
        TEST_FUNCTIONS.register("aspearjabcountsoncefortheanimalanditspart",
                () -> BodyHitGameTests::aSpearJabCountsOnceForTheAnimalAndItsPart);
        TEST_FUNCTIONS.register("aspinwithriptideintoaneckhitsonceandbouncesoff",
                () -> BodyHitGameTests::aSpinWithRiptideIntoANeckHitsOnceAndBouncesOff);
        TEST_FUNCTIONS.register("azombiereachesthebodyandnotonlythemovementbox",
                () -> BodyHitGameTests::aZombieReachesTheBodyAndNotOnlyTheMovementBox);
        TEST_FUNCTIONS.register("alabhatchlingseesanadultfromitsbodybox",
                () -> BodyHitGameTests::aLabHatchlingSeesAnAdultFromItsBodyBox);
        TEST_FUNCTIONS.register("ahungryvelociraptorwithmeatinreachofitsbodystartsnohunt",
                () -> BodyHitGameTests::aHungryVelociraptorWithMeatInReachOfItsBodyStartsNoHunt);
        // F2.2: the leaf rule.
        TEST_FUNCTIONS.register("agallimimuswalksthroughaleafwallandfindsapaththroughit",
                () -> LeafGameTests::aGallimimusWalksThroughALeafWallAndFindsAPathThroughIt);
        TEST_FUNCTIONS.register("apigdoesneither",
                () -> LeafGameTests::aPigDoesNeither);
        TEST_FUNCTIONS.register("agallimimuswalksunderathreehighcanopy",
                () -> LeafGameTests::aGallimimusWalksUnderAThreeHighCanopy);
        TEST_FUNCTIONS.register("underasolidroofitneedsfour",
                () -> LeafGameTests::underASolidRoofItNeedsFour);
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
        TEST_FUNCTIONS.register("alookoverlandthatisnotloadedloadsnochunk",
                () -> LeafGameTests::aLookOverLandThatIsNotLoadedLoadsNoChunk);
        TEST_FUNCTIONS.register("alookpastacornerthatisnotloadedseesthepig",
                () -> LeafGameTests::aLookPastACornerThatIsNotLoadedSeesThePig);
        TEST_FUNCTIONS.register("ahungryvelociraptorhuntsacowbehindabush",
                () -> LeafGameTests::aHungryVelociraptorHuntsACowBehindABush);
        TEST_FUNCTIONS.register("atyrannosaurusunderanoakbitesaplayertwoblocksaway",
                () -> LeafGameTests::aTyrannosaurusUnderAnOakBitesAPlayerTwoBlocksAway);
        TEST_FUNCTIONS.register("avelociraptorreachesacowinlowleaves",
                () -> LeafGameTests::aVelociraptorReachesACowInLowLeaves);
        TEST_FUNCTIONS.register("agallimimuseatsatafeederbehindaleaf",
                () -> LeafGameTests::aGallimimusEatsAtAFeederBehindALeaf);
        // F2.2: one box for paths, guard and probes.
        TEST_FUNCTIONS.register("fourtriceratopsleavethewaterbyanexitthreewide",
                () -> BodyFitGameTests::fourTriceratopsLeaveTheWaterByAnExitThreeWide);
        TEST_FUNCTIONS.register("acarpetunderarooffourhighstopsnotriceratops",
                () -> BodyFitGameTests::aCarpetUnderARoofFourHighStopsNoTriceratops);
        TEST_FUNCTIONS.register("agallimimuswalksthroughanopendoor",
                () -> BodyFitGameTests::aGallimimusWalksThroughAnOpenDoor);
        TEST_FUNCTIONS.register("aloneanimalneverentersagaplowerthanitsbox",
                () -> BodyFitGameTests::aLoneAnimalNeverEntersAGapLowerThanItsBox);
        TEST_FUNCTIONS.register("alilypadonwaterisacoverandalilypadonlandisnot",
                () -> BodyFitGameTests::aLilyPadOnWaterIsACoverAndALilyPadOnLandIsNot);
        TEST_FUNCTIONS.register("abrachiosaurusthatissteeredatafencedoesnotstepontoit",
                () -> BodyFitGameTests::aBrachiosaurusThatIsSteeredAtAFenceDoesNotStepOntoIt);
        TEST_FUNCTIONS.register("atriceratopsthatissteeredatasunkfencedoesnotstepontoit",
                () -> BodyFitGameTests::aTriceratopsThatIsSteeredAtASunkFenceDoesNotStepOntoIt);
        TEST_FUNCTIONS.register("atriceratopsdoesnotstepontoasunkfenceunderleaves",
                () -> BodyFitGameTests::aTriceratopsDoesNotStepOntoASunkFenceUnderLeaves);
        TEST_FUNCTIONS.register("atriceratopsstillstepsontoaslabandacarpet",
                () -> BodyFitGameTests::aTriceratopsStillStepsOntoASlabAndACarpet);
        TEST_FUNCTIONS.register("agallimimuswalksroundthebendofalanethreewide",
                () -> BodyFitGameTests::aGallimimusWalksRoundTheBendOfALaneThreeWide);
        TEST_FUNCTIONS.register("agallimimuswalksonwhereitspathturnsbeforeahopper",
                () -> BodyFitGameTests::aGallimimusWalksOnWhereItsPathTurnsBeforeAHopper);
        TEST_FUNCTIONS.register("abrachiosaurusdoesnotstepontoafencethatendsatastonewall",
                () -> BodyFitGameTests::aBrachiosaurusDoesNotStepOntoAFenceThatEndsAtAStoneWall);
        TEST_FUNCTIONS.register("adilophosaurusbesideitslaneslidesintoitandwalksout",
                () -> BodyFitGameTests::aDilophosaurusBesideItsLaneSlidesIntoItAndWalksOut);
        TEST_FUNCTIONS.register("abrachiosauruswalksalongarowofhoppersandrounditsend",
                () -> BodyFitGameTests::aBrachiosaurusWalksAlongARowOfHoppersAndRoundItsEnd);
        TEST_FUNCTIONS.register("abrachiosauruswalksalongcobblestonewallsandroundtheirend",
                () -> BodyFitGameTests::aBrachiosaurusWalksAlongCobblestoneWallsAndRoundTheirEnd);
        TEST_FUNCTIONS.register("agallimimusgoesroundapillarthatissetonitsstraightwaytoajump",
                () -> PathWalkGameTests::aGallimimusGoesRoundAPillarThatIsSetOnItsStraightWayToAJump);
        TEST_FUNCTIONS.register("aleadendstherunofastuckanimal",
                () -> StuckGameTests::aLeadEndsTheRunOfAStuckAnimal);
        TEST_FUNCTIONS.register("ananimalonaleadisnotstuck",
                () -> StuckGameTests::anAnimalOnALeadIsNotStuck);
        TEST_FUNCTIONS.register("ananimalwithariderisnotstuck",
                () -> StuckGameTests::anAnimalWithARiderIsNotStuck);
        TEST_FUNCTIONS.register("awalkwithnowalktargetgoesonafteritsfreerun",
                () -> StuckGameTests::aWalkWithNoWalkTargetGoesOnAfterItsFreeRun);
        TEST_FUNCTIONS.register("astopendstherunofawalkwithnowalktarget",
                () -> StuckGameTests::aStopEndsTheRunOfAWalkWithNoWalkTarget);
        TEST_FUNCTIONS.register("anewpaththatendsnonearerusesatryatonce",
                () -> StuckGameTests::aNewPathThatEndsNoNearerUsesATryAtOnce);
        TEST_FUNCTIONS.register("anewgoalendstherunofastuckanimal",
                () -> StuckGameTests::aNewGoalEndsTheRunOfAStuckAnimal);
        // W12: each order ends (F2.2).
        TEST_FUNCTIONS.register("ananimalheldfast",
                () -> StuckGameTests::anAnimalHeldFast);
        TEST_FUNCTIONS.register("withpartialpathsthatcomenonearer",
                () -> StuckGameTests::withPartialPathsThatComeNoNearer);
        TEST_FUNCTIONS.register("withthesamegoalaskedagaineachtime",
                () -> StuckGameTests::withTheSameGoalAskedAgainEachTime);
        TEST_FUNCTIONS.register("onethatismovedaboutbutcomesnonearer",
                () -> StuckGameTests::oneThatIsMovedAboutButComesNoNearer);
        TEST_FUNCTIONS.register("repeatedcheckedturnsendinnoway",
                () -> StuckGameTests::repeatedCheckedTurnsEndInNoWay);
        TEST_FUNCTIONS.register("atriceratopsthatdrinksusesnotryandonebehindablockdoes",
                () -> StuckGameTests::aTriceratopsThatDrinksUsesNoTryAndOneBehindABlockDoes);
        TEST_FUNCTIONS.register("apushtowardthegoalearnsnoprogress",
                () -> StuckGameTests::aPushTowardTheGoalEarnsNoProgress);
        TEST_FUNCTIONS.register("ashorterreplacementwithnomoveearnsnone",
                () -> StuckGameTests::aShorterReplacementWithNoMoveEarnsNone);
        TEST_FUNCTIONS.register("agoalthatnothingcanreachendsinnoway",
                () -> PathSearchGameTests::aGoalThatNothingCanReachEndsInNoWay);
        TEST_FUNCTIONS.register("withnofirstpathatall",
                () -> PathSearchGameTests::withNoFirstPathAtAll);
        TEST_FUNCTIONS.register("afirstsearchthatfindsnothingstillendstheorder",
                () -> PathSearchGameTests::aFirstSearchThatFindsNothingStillEndsTheOrder);
        TEST_FUNCTIONS.register("apartialresultmarksnofailedgoal",
                () -> PathSearchGameTests::aPartialResultMarksNoFailedGoal);
        TEST_FUNCTIONS.register("arefusedsearchusesnotry",
                () -> PathSearchGameTests::aRefusedSearchUsesNoTry);
        TEST_FUNCTIONS.register("aremovedtargetwithdrawsitsrequest",
                () -> PathSearchGameTests::aRemovedTargetWithdrawsItsRequest);
        TEST_FUNCTIONS.register("acornerwithnowayisnotofferedtwiceandthewidewayistaken",
                () -> PathSearchGameTests::aCornerWithNoWayIsNotOfferedTwiceAndTheWideWayIsTaken);
        TEST_FUNCTIONS.register("onlynowaymarksitskindandtarget",
                () -> FailedGoalGameTests::onlyNoWayMarksItsKindAndTarget);
        TEST_FUNCTIONS.register("aftereachinterventionitfindsanotherwayorhasnoway",
                () -> WalkMeasureGameTests::afterEachInterventionItFindsAnotherWayOrHasNoWay);
        TEST_FUNCTIONS.register("amomentinitswaycostsalongcurvenothing",
                () -> ActReachGameTests::aMomentInItsWayCostsALongCurveNothing);
        TEST_FUNCTIONS.register("withnowayrounditsfooditstepsasidenext",
                () -> ActReachGameTests::withNoWayRoundItsFoodItStepsAsideNext);
        TEST_FUNCTIONS.register("withamateatitsfoodittriesallplacesroundit",
                () -> ActReachGameTests::withAMateAtItsFoodItTriesAllPlacesRoundIt);
        TEST_FUNCTIONS.register("noanimalatalongfenceissetanywhere",
                () -> StuckGameTests::noAnimalAtALongFenceIsSetAnywhere);
        TEST_FUNCTIONS.register("arunstraightbackstopsbeforethelavabesideandbehinditslane",
                () -> StuckGameTests::aRunStraightBackStopsBeforeTheLavaBesideAndBehindItsLane);
        TEST_FUNCTIONS.register("aduckedtyrannosaurusrunsstraightbackunderitslowroof",
                () -> StuckGameTests::aDuckedTyrannosaurusRunsStraightBackUnderItsLowRoof);
        TEST_FUNCTIONS.register("arunleadsoutoftheberrypatchinwhichitstands",
                () -> StuckGameTests::aRunLeadsOutOfTheBerryPatchInWhichItStands);
        TEST_FUNCTIONS.register("awayoutthatnevermovedleavesitsrunstraightback",
                () -> StuckGameTests::aWayOutThatNeverMovedLeavesItsRunStraightBack);
        TEST_FUNCTIONS.register("afterawayoutbackwardthereisnorunstraightback",
                () -> StuckGameTests::afterAWayOutBackwardThereIsNoRunStraightBack);
        TEST_FUNCTIONS.register("ananimalbehindanotheroneissetnowhere",
                () -> StuckGameTests::anAnimalBehindAnotherOneIsSetNowhere);
        TEST_FUNCTIONS.register("agoalthatgoestoandfroearnsnoprogress",
                () -> StuckGameTests::aGoalThatGoesToAndFroEarnsNoProgress);
        TEST_FUNCTIONS.register("acalmonethatdoesnotgetonuprightducksatlast",
                () -> DuckGameTests::aCalmOneThatDoesNotGetOnUprightDucksAtLast);
        TEST_FUNCTIONS.register("arunnergoesroundafirethatcomesrightinfrontofit",
                () -> PathWalkGameTests::aRunnerGoesRoundAFireThatComesRightInFrontOfIt);
        TEST_FUNCTIONS.register("arunnerthatmustturnrightbeforeawalldoesnottouchit",
                () -> PathWalkGameTests::aRunnerThatMustTurnRightBeforeAWallDoesNotTouchIt);
        TEST_FUNCTIONS.register("arunningvelociraptorkeepsitsspeedupastair",
                () -> PathWalkGameTests::aRunningVelociraptorKeepsItsSpeedUpAStair);
        TEST_FUNCTIONS.register("atriceratopsthatstoppedbeforeitstargetstartsnoladder",
                () -> StuckGameTests::aTriceratopsThatStoppedBeforeItsTargetStartsNoLadder);
        TEST_FUNCTIONS.register("attheedgeoftheloadedlandaleafandalogstayandnochunkloads",
                () -> LeafBreakGameTests::atTheEdgeOfTheLoadedLandALeafAndALogStayAndNoChunkLoads);
        TEST_FUNCTIONS.register("awideanimalbetweentwofencesissetonthemiddleofablock",
                () -> StuckGameTests::aWideAnimalBetweenTwoFencesIsSetOnTheMiddleOfABlock);
        TEST_FUNCTIONS.register("lavathatcomesrightinfrontofarunnerstopsit",
                () -> PathWalkGameTests::lavaThatComesRightInFrontOfARunnerStopsIt);
        TEST_FUNCTIONS.register("nosnapsetsasmallraptoroutsideahighsecurityfence",
                () -> StuckGameTests::noSnapSetsASmallRaptorOutsideAHighSecurityFence);
        TEST_FUNCTIONS.register("nosnapsetsasmallraptoroutsidealowsecurityfence",
                () -> StuckGameTests::noSnapSetsASmallRaptorOutsideALowSecurityFence);
        TEST_FUNCTIONS.register("abrachiosaurusthatisshovedatafencestillstepsontoit",
                () -> BodyFitGameTests::aBrachiosaurusThatIsShovedAtAFenceStillStepsOntoIt);
        // F2.2: the turns of an animal.
        TEST_FUNCTIONS.register("atriceratopsthatpausesinalanethreewidebacksoutbeforeitturns",
                () -> TurnGameTests::aTriceratopsThatPausesInALaneThreeWideBacksOutBeforeItTurns);
        TEST_FUNCTIONS.register("atriceratopsthatateattheendofalanethreewidebacksoutbeforeitturns",
                () -> TurnGameTests::aTriceratopsThatAteAtTheEndOfALaneThreeWideBacksOutBeforeItTurns);
        TEST_FUNCTIONS.register("atriceratopswithawallrightbehinditturnswithnoshuffle",
                () -> TurnGameTests::aTriceratopsWithAWallRightBehindItTurnsWithNoShuffle);
        TEST_FUNCTIONS.register("quartercircleatarun",
                () -> TurnGameTests::quarterCircleAtARun);
        TEST_FUNCTIONS.register("atwalkingpacenospeciesspinsonthespot",
                () -> TurnGameTests::atWalkingPaceNoSpeciesSpinsOnTheSpot);
        // F2.2: how an animal gathers speed, brakes and slows down before a bend.
        TEST_FUNCTIONS.register("abrachiosaurusreachesitswalkspeedafteraboutthirtyticksandagallimimusafteraboutfour",
                () -> SpeedGameTests::aBrachiosaurusReachesItsWalkSpeedAfterAboutThirtyTicksAndAGallimimusAfterAboutFour);
        TEST_FUNCTIONS.register("eachspeciesbrakestorestintwothirdsofitsstarttime",
                () -> SpeedGameTests::eachSpeciesBrakesToRestInTwoThirdsOfItsStartTime);
        TEST_FUNCTIONS.register("soulsandandhoneyslowtheownstepasinvanilla",
                () -> SpeedGameTests::soulSandAndHoneySlowTheOwnStepAsInVanilla);
        TEST_FUNCTIONS.register("whenitsgoalisreachednospeciesstopsinonetick",
                () -> SpeedGameTests::whenItsGoalIsReachedNoSpeciesStopsInOneTick);
        TEST_FUNCTIONS.register("nospeciesstartsinonetick",
                () -> SpeedGameTests::noSpeciesStartsInOneTick);
        TEST_FUNCTIONS.register("arunningtyrannosaurusslowsbeforeacornernevertouchesthewallandisatitsrunagainafterit",
                () -> SpeedGameTests::aRunningTyrannosaurusSlowsBeforeACornerNeverTouchesTheWallAndIsAtItsRunAgainAfterIt);
        TEST_FUNCTIONS.register("atyrannosaurusrunsroundthecornerofalaneandnevertouchesthewall",
                () -> SpeedGameTests::aTyrannosaurusRunsRoundTheCornerOfALaneAndNeverTouchesTheWall);
        TEST_FUNCTIONS.register("arunninggallimimusturnsbackthroughanarrowlane",
                () -> SpeedGameTests::aRunningGallimimusTurnsBackThroughANarrowLane);
        TEST_FUNCTIONS.register("ahunterturnsatapencorneranddoesnottouchthefence",
                () -> SpeedGameTests::aHunterTurnsAtAPenCornerAndDoesNotTouchTheFence);
        TEST_FUNCTIONS.register("ahunterturnsatacornerofstoneanddoesnottouchthewall",
                () -> SpeedGameTests::aHunterTurnsAtACornerOfStoneAndDoesNotTouchTheWall);
        TEST_FUNCTIONS.register("arunningtriceratopsreachesagoalinonecurveanddoesnotcircleit",
                () -> SpeedGameTests::aRunningTriceratopsReachesAGoalInOneCurveAndDoesNotCircleIt);
        TEST_FUNCTIONS.register("atiredgallimimusfallsbacktoawalk",
                () -> SpeedGameTests::aTiredGallimimusFallsBackToAWalk);
        TEST_FUNCTIONS.register("abriskwalkdrainsasawalk",
                () -> SpeedGameTests::aBriskWalkDrainsAsAWalk);
        TEST_FUNCTIONS.register("ahunterbesidepreythatitcannotbitedowntires",
                () -> SpeedGameTests::aHunterBesidePreyThatItCannotBiteDownTires);
        TEST_FUNCTIONS.register("aslowedtiredgallimimusstillwalks",
                () -> SpeedGameTests::aSlowedTiredGallimimusStillWalks);
        TEST_FUNCTIONS.register("ahunterstartsitschasefromthewaythatitsbodyfaces",
                () -> SpeedGameTests::aHunterStartsItsChaseFromTheWayThatItsBodyFaces);
        TEST_FUNCTIONS.register("ahunterrunsafterthepreybesideitinthewaythatitsbodyfaces",
                () -> SpeedGameTests::aHunterRunsAfterThePreyBesideItInTheWayThatItsBodyFaces);
        TEST_FUNCTIONS.register("ahuntingtyrannosauruspassesathreehighopening",
                () -> DuckGameTests::aHuntingTyrannosaurusPassesAThreeHighOpening);
        TEST_FUNCTIONS.register("acalmonetakestheotherway",
                () -> DuckGameTests::aCalmOneTakesTheOtherWay);
        TEST_FUNCTIONS.register("acalmoneduckswhenthereisnootherway",
                () -> DuckGameTests::aCalmOneDucksWhenThereIsNoOtherWay);
        TEST_FUNCTIONS.register("anopeningtwohighgivesnoway",
                () -> DuckGameTests::anOpeningTwoHighGivesNoWay);
        TEST_FUNCTIONS.register("avelociraptordoesnotduck",
                () -> DuckGameTests::aVelociraptorDoesNotDuck);
        TEST_FUNCTIONS.register("anuprightpathisnotreusedforthelowbody",
                () -> DuckGameTests::anUprightPathIsNotReusedForTheLowBody);
        TEST_FUNCTIONS.register("itstandsuponlyunderfourblocks",
                () -> DuckGameTests::itStandsUpOnlyUnderFourBlocks);
        TEST_FUNCTIONS.register("stoppedundertheroofitstayslow",
                () -> DuckGameTests::stoppedUnderTheRoofItStaysLow);
        TEST_FUNCTIONS.register("acancelledorderundertheroofstayslow",
                () -> DuckGameTests::aCancelledOrderUnderTheRoofStaysLow);
        TEST_FUNCTIONS.register("pushedunderalowroofitstaysdown",
                () -> DuckGameTests::pushedUnderALowRoofItStaysDown);
        TEST_FUNCTIONS.register("ahuntergoesbackwardunderalowbeam",
                () -> DuckGameTests::aHunterGoesBackwardUnderALowBeam);
        TEST_FUNCTIONS.register("ahunterturnsoutofawidepassageintotheopeningbesideit",
                () -> DuckGameTests::aHunterTurnsOutOfAWidePassageIntoTheOpeningBesideIt);
        TEST_FUNCTIONS.register("ahunterroundsalongwallandgoesontoitsgoal",
                () -> DuckGameTests::aHunterRoundsALongWallAndGoesOnToItsGoal);
        TEST_FUNCTIONS.register("acalmonelooksforanuprightwaybehindeachroof",
                () -> DuckGameTests::aCalmOneLooksForAnUprightWayBehindEachRoof);
        TEST_FUNCTIONS.register("acalmonefindsitswaylowandthroughajeep",
                () -> DuckGameTests::aCalmOneFindsItsWayLowAndThroughAJeep);
        TEST_FUNCTIONS.register("acalmonefindsthatwaywithonesearchinaticktoo",
                () -> DuckGameTests::aCalmOneFindsThatWayWithOneSearchInATickToo);
        TEST_FUNCTIONS.register("acalmonegivesitslowpathupbehindtheroof",
                () -> DuckGameTests::aCalmOneGivesItsLowPathUpBehindTheRoof);
        TEST_FUNCTIONS.register("ahunterdoesnotduckbesideawall",
                () -> DuckGameTests::aHunterDoesNotDuckBesideAWall);
        TEST_FUNCTIONS.register("ahunterdoesnotduckbetweentrunks",
                () -> DuckGameTests::aHunterDoesNotDuckBetweenTrunks);
        TEST_FUNCTIONS.register("savedandloadedundertheroofitislowbeforeitmoves",
                () -> DuckGameTests::savedAndLoadedUnderTheRoofItIsLowBeforeItMoves);
        TEST_FUNCTIONS.register("afterarestartundertheroofitisstilllow",
                () -> DuckGameTests::afterARestartUnderTheRoofItIsStillLow);
        TEST_FUNCTIONS.register("eachspecieswalksthroughawoodunderitscanopy",
                () -> FitWalkGameTests::eachSpeciesWalksThroughAWoodUnderItsCanopy);
        TEST_FUNCTIONS.register("abranchthreeblockshighletsonlythevelociraptorandthedilophosaurusthrough",
                () -> FitWalkGameTests::aBranchThreeBlocksHighLetsOnlyTheVelociraptorAndTheDilophosaurusThrough);
        TEST_FUNCTIONS.register("eachspeciesuptotwowidewalksthroughacorridortwowideandthebrachiosaurusstaysout",
                () -> FitWalkGameTests::eachSpeciesUpToTwoWideWalksThroughACorridorTwoWideAndTheBrachiosaurusStaysOut);
        TEST_FUNCTIONS.register("eachspecieswalksthroughadoorwaythreewideandthirteenhigh",
                () -> FitWalkGameTests::eachSpeciesWalksThroughADoorwayThreeWideAndThirteenHigh);
        TEST_FUNCTIONS.register("thebrachiosaurusfindsnopaththroughadoorwaysixhigh",
                () -> FitWalkGameTests::theBrachiosaurusFindsNoPathThroughADoorwaySixHigh);
        TEST_FUNCTIONS.register("aroofputoverthepathstopsitanditfindsanotherwayorrefuses",
                () -> FitWalkGameTests::aRoofPutOverThePathStopsItAndItFindsAnotherWayOrRefuses);
        TEST_FUNCTIONS.register("ananimalunderalowroofthatsomebodyputoveritwalksout",
                () -> FitWalkGameTests::anAnimalUnderALowRoofThatSomebodyPutOverItWalksOut);
        TEST_FUNCTIONS.register("eachspecieswalksupapathofslabs",
                () -> FitWalkGameTests::eachSpeciesWalksUpAPathOfSlabs);
        TEST_FUNCTIONS.register("nospeciesentersagapnarrowerthanitsbodyandeachwalksthroughawiderone",
                () -> FitWalkGameTests::noSpeciesEntersAGapNarrowerThanItsBodyAndEachWalksThroughAWiderOne);
        TEST_FUNCTIONS.register("itpassesagapofitsownwidth",
                () -> GapGameTests::itPassesAGapOfItsOwnWidth);
        TEST_FUNCTIONS.register("itcomestoeveryplaceofitspath",
                () -> GapGameTests::itComesToEveryPlaceOfItsPath);
        TEST_FUNCTIONS.register("anarrowergapgivesnopath",
                () -> GapGameTests::aNarrowerGapGivesNoPath);
        TEST_FUNCTIONS.register("whatthesearchcrossesthestepcrosses",
                () -> GapGameTests::whatTheSearchCrossesTheStepCrosses);
        TEST_FUNCTIONS.register("thesweptbodyisfreewherethesearchleads",
                () -> GapGameTests::theSweptBodyIsFreeWhereTheSearchLeads);
        TEST_FUNCTIONS.register("agallimimusthatwalkstotheedgeofthelandloadsnochunk",
                () -> EdgeOfLandGameTests::aGallimimusThatWalksToTheEdgeOfTheLandLoadsNoChunk);
        TEST_FUNCTIONS.register("ahunterattheedgeofthelandloadsnochunk",
                () -> EdgeOfLandGameTests::aHunterAtTheEdgeOfTheLandLoadsNoChunk);
        TEST_FUNCTIONS.register("ahardpushattheedgeofthelandloadsnochunk",
                () -> EdgeOfLandGameTests::aHardPushAtTheEdgeOfTheLandLoadsNoChunk);
        TEST_FUNCTIONS.register("alowersteplimitforapathtotheedgeofthelandloadsnochunk",
                () -> EdgeOfLandGameTests::aLowerStepLimitForAPathToTheEdgeOfTheLandLoadsNoChunk);
        TEST_FUNCTIONS.register("asetwithelevententhsoftheheightiselevententhsastallwithscalemodeonandoff",
                () -> SkinSetGameTests::aSetWithElevenTenthsOfTheHeightIsElevenTenthsAsTallWithScaleModeOnAndOff);
        TEST_FUNCTIONS.register("ananimalwithadroppedidhasthespeciesprofileandkeepsitsid",
                () -> SkinSetGameTests::anAnimalWithADroppedIdHasTheSpeciesProfileAndKeepsItsId);
        TEST_FUNCTIONS.register("afemaledilophosaurusistenpercenttallerthanamale",
                () -> SkinSetGameTests::aFemaleDilophosaurusIsTenPercentTallerThanAMale);
        TEST_FUNCTIONS.register("amaletyrannosaurusisastallasitsspecies",
                () -> SkinSetGameTests::aMaleTyrannosaurusIsAsTallAsItsSpecies);
        TEST_FUNCTIONS.register("asetwithitsownmodelneedstheroomofthatmodel",
                () -> SkinSetGameTests::aSetWithItsOwnModelNeedsTheRoomOfThatModel);
        TEST_FUNCTIONS.register("asetwithitsownrunspeedrunsatit",
                () -> SkinSetGameTests::aSetWithItsOwnRunSpeedRunsAtIt);
        TEST_FUNCTIONS.register("asetwithitsownturnrateturnsatitonbothsides",
                () -> SkinSetGameTests::aSetWithItsOwnTurnRateTurnsAtItOnBothSides);
        TEST_FUNCTIONS.register("aoneshotontheserverlastsaslongastheclipofthemodel",
                () -> SkinSetGameTests::aOneShotOnTheServerLastsAsLongAsTheClipOfTheModel);
        TEST_FUNCTIONS.register("asetwithitsownmodelplaysonlytheclipsofitsfile",
                () -> SkinSetGameTests::aSetWithItsOwnModelPlaysOnlyTheClipsOfItsFile);
        TEST_FUNCTIONS.register(
                "eachbetasetislistedwithitsrowsforbothsexes",
                () -> SkinSetGameTests::eachBetaSetIsListedWithItsRowsForBothSexes);
        TEST_FUNCTIONS.register(
                "asornavelociraptorhasitsownmodelfiles",
                () -> SkinSetGameTests::aSornaVelociraptorHasItsOwnModelFiles);
        TEST_FUNCTIONS.register(
                "anotherbaseheightleavesbothraptorsintheirhitbox",
                () -> SkinSetGameTests::anotherBaseHeightLeavesBothRaptorsInTheirHitbox);
        TEST_FUNCTIONS.register(
                "ananimalgetsupforaslongastheclipofitsmodel",
                () -> SkinSetGameTests::anAnimalGetsUpForAsLongAsTheClipOfItsModel);
        TEST_FUNCTIONS.register(
                "themalesornasethasthequillrowandthefemalehasnot",
                () -> SkinSetGameTests::theMaleSornaSetHasTheQuillRowAndTheFemaleHasNot);
        TEST_FUNCTIONS.register(
                "eachoftheeightmaleraptorlookspassesthelayercheck",
                () -> SkinSetGameTests::eachOfTheEightMaleRaptorLooksPassesTheLayerCheck);
    }

    private GameTestInit() {
    }

    /**
     * Hands the test functions to the loader's registry. The entry point of each loader calls it, and
     * not {@code ProjectNublar.init()}: common code that knew the tests would put each package that a
     * test uses on a package cycle.
     */
    public static void loadClass() {
        TEST_FUNCTIONS.register(
                "astackofplantmatterpaysfor32ticksatdoublespeed",
                () -> LabSpeedGameTests::aStackOfPlantMatterPaysFor32TicksAtDoubleSpeed);
        TEST_FUNCTIONS.register();
        // F2.2: the measured ground round an animal.
        TEST_FUNCTIONS.register("apenhalfoutsidetheloadedareareadsunknownandnochunkloads",
                () -> RoomGameTests::aPenHalfOutsideTheLoadedAreaReadsUnknownAndNoChunkLoads);
        TEST_FUNCTIONS.register("whentherestloadsanewfillwaitswithintwentyticksandthepenreadsclosedwithintwohundredforty",
                () -> RoomGameTests::whenTheRestLoadsANewFillWaitsWithinTwentyTicksAndThePenReadsClosedWithinTwoHundredForty);
        TEST_FUNCTIONS.register("awirestrungacrossapengapmakesthepenreadclosedafteritsnextfill",
                () -> RoomGameTests::aWireStrungAcrossAPenGapMakesThePenReadClosedAfterItsNextFill);
        TEST_FUNCTIONS.register("anopengateisawayoutofapenandaclosedoneisnot",
                () -> RoomGameTests::anOpenGateIsAWayOutOfAPenAndAClosedOneIsNot);
        TEST_FUNCTIONS.register("deepwaterinapeniscrossedbutisnofloor",
                () -> RoomGameTests::deepWaterInAPenIsCrossedButIsNoFloor);
        TEST_FUNCTIONS.register("acloseddoorclosesapenalsoforasmallanimal",
                () -> RoomGameTests::aClosedDoorClosesAPenAlsoForASmallAnimal);
        TEST_FUNCTIONS.register("apenthatendsattheworldborderreadsclosed",
                () -> RoomGameTests::aPenThatEndsAtTheWorldBorderReadsClosed);
        TEST_FUNCTIONS.register("withthepoweroffanintactfencestillclosesthepen",
                () -> RoomGameTests::withThePowerOffAnIntactFenceStillClosesThePen);
        TEST_FUNCTIONS.register("apowerchangemarkstherecordstaleandtherefillreadsclosedagain",
                () -> RoomGameTests::aPowerChangeMarksTheRecordStaleAndTheRefillReadsClosedAgain);
        TEST_FUNCTIONS.register("areloadoftherulesmarkstherecordstaleandthepenismeasuredagain",
                () -> RoomGameTests::aReloadOfTheRulesMarksTheRecordStaleAndThePenIsMeasuredAgain);
        TEST_FUNCTIONS.register("apenismeasuredwiththenewstepafterareload",
                () -> RoomGameTests::aPenIsMeasuredWithTheNewStepAfterAReload);
        TEST_FUNCTIONS.register("ablocksetinthepenwallmarkstherecordstaleandonerefillrunspertwohundredticks",
                () -> RoomGameTests::aBlockSetInThePenWallMarksTheRecordStaleAndOneRefillRunsPerTwoHundredTicks);
        TEST_FUNCTIONS.register("asecondpartofapenismeasuredwhilethefirstpartwaitsforitsnewmeasure",
                () -> RoomGameTests::aSecondPartOfAPenIsMeasuredWhileTheFirstPartWaitsForItsNewMeasure);
        TEST_FUNCTIONS.register("ablockthatmovesallthetimecausesonemeasurepertwohundredticks",
                () -> RoomGameTests::aBlockThatMovesAllTheTimeCausesOneMeasurePerTwoHundredTicks);
        TEST_FUNCTIONS.register("ameasurethatrunsdoesnotreplacethegroundthatatestsets",
                () -> RoomGameTests::aMeasureThatRunsDoesNotReplaceTheGroundThatATestSets);
        TEST_FUNCTIONS.register("notickfillsmorethanonethousandtwentyfourcells",
                () -> RoomGameTests::noTickFillsMoreThanOneThousandTwentyFourCells);
        TEST_FUNCTIONS.register("apenismeasuredagainwhenitsanimalgrowsintoahigherstep",
                () -> RoomGameTests::aPenIsMeasuredAgainWhenItsAnimalGrowsIntoAHigherStep);
        TEST_FUNCTIONS.register("ananimalintheairdoesnotkeepitsmatefromameasure",
                () -> RoomGameTests::anAnimalInTheAirDoesNotKeepItsMateFromAMeasure);
        TEST_FUNCTIONS.register("thebeginsofmanymeasurescountforthelimitofatick",
                () -> RoomGameTests::theBeginsOfManyMeasuresCountForTheLimitOfATick);
        // F2.2: two animals that back out of a lane, and where a swimmer stops after its climb.
        TEST_FUNCTIONS.register("thefrontoneoftwothatbackoutofalanewaitsfortheonebehinditanddoesnotturninthelane",
                () -> LaneReverseGameTests::theFrontOneOfTwoThatBackOutOfALaneWaitsForTheOneBehindItAndDoesNotTurnInTheLane);
        TEST_FUNCTIONS.register("ananimalthatclimbedoutstandsabodylengthfromtheedgewithinonehundredticks",
                () -> ClimbOutGameTests::anAnimalThatClimbedOutStandsABodyLengthFromTheEdgeWithinOneHundredTicks);
        // F2.2: animals that meet each other or a player.
        TEST_FUNCTIONS.register("withnowaybacktheonethatwaitsendsitswaitintime",
                () -> PassageGameTests::withNoWayBackTheOneThatWaitsEndsItsWaitInTime);
        TEST_FUNCTIONS.register("athirdonebehinddoesnotjamitforever",
                () -> PassageGameTests::aThirdOneBehindDoesNotJamItForEver);
        TEST_FUNCTIONS.register("theonethatwaitsusesnotrybeforetheend",
                () -> PassageGameTests::theOneThatWaitsUsesNoTryBeforeTheEnd);
        TEST_FUNCTIONS.register("awaitatoneplaceendsalthoughtheotheronestepson",
                () -> PassageGameTests::aWaitAtOnePlaceEndsAlthoughTheOtherOneStepsOn);
        TEST_FUNCTIONS.register("amatebesideitswaymakesnowait",
                () -> PassageGameTests::aMateBesideItsWayMakesNoWait);
        TEST_FUNCTIONS.register("itwaitsaslongastheonebeforeitgoesoutbackward",
                () -> PassageGameTests::itWaitsAsLongAsTheOneBeforeItGoesOutBackward);
        TEST_FUNCTIONS.register("awaitforanotheronehasitsowntime",
                () -> PassageGameTests::aWaitForAnotherOneHasItsOwnTime);
        TEST_FUNCTIONS.register("itwalkspastonethatridesacow",
                () -> PassageGameTests::itWalksPastOneThatRidesACow);
        TEST_FUNCTIONS.register("beforethefenceitisnotatitsgoalbehindit",
                () -> JumpGameTests::beforeTheFenceItIsNotAtItsGoalBehindIt);
        TEST_FUNCTIONS.register("awaitwhoseendfindsthewayfreeusesnotry",
                () -> PassageGameTests::aWaitWhoseEndFindsTheWayFreeUsesNoTry);
        TEST_FUNCTIONS.register("whostandsbehindonethatwaitsusesnotrywithit",
                () -> PassageGameTests::whoStandsBehindOneThatWaitsUsesNoTryWithIt);
        TEST_FUNCTIONS.register("aqueueofsixcomesthroughagapforone",
                () -> PassageGameTests::aQueueOfSixComesThroughAGapForOne);
        TEST_FUNCTIONS.register("awaybackthatfailsusesnotryofthenextorder",
                () -> PassageGameTests::aWayBackThatFailsUsesNoTryOfTheNextOrder);
        TEST_FUNCTIONS.register("aplayerwhostandsinthelaneendsthewaitintimetoo",
                () -> PassageGameTests::aPlayerWhoStandsInTheLaneEndsTheWaitInTimeToo);
        TEST_FUNCTIONS.register("awallsetbeforeitslowsitinitsnexttick",
                () -> PassageGameTests::aWallSetBeforeItSlowsItInItsNextTick);
        TEST_FUNCTIONS.register("amatethatstepsbeforeitslowsitinitsnexttick",
                () -> PassageGameTests::aMateThatStepsBeforeItSlowsItInItsNextTick);
        TEST_FUNCTIONS.register("anothergapistakenatoncewhenamatestandsinone",
                () -> PassageGameTests::anotherGapIsTakenAtOnceWhenAMateStandsInOne);
        TEST_FUNCTIONS.register("sameneedandweightissettledbytheid",
                () -> PassageGameTests::sameNeedAndWeightIsSettledByTheId);
        TEST_FUNCTIONS.register("whenneithergetsonfor100ticksbothseekanotherwayorend",
                () -> PassageGameTests::whenNeitherGetsOnFor100TicksBothSeekAnotherWayOrEnd);
        TEST_FUNCTIONS.register("twoheadoninalaneforone",
                () -> PassageGameTests::twoHeadOnInALaneForOne);
        TEST_FUNCTIONS.register("bothinsideonebacksout",
                () -> PassageGameTests::bothInsideOneBacksOut);
        TEST_FUNCTIONS.register("awaybackofmorethan100ticksisnottimedoutwhileitgetson",
                () -> PassageGameTests::aWayBackOfMoreThan100TicksIsNotTimedOutWhileItGetsOn);
        TEST_FUNCTIONS.register("anawardinsidethewaybackpermitsnosecondone",
                () -> PassageGameTests::anAwardInsideTheWayBackPermitsNoSecondOne);
        TEST_FUNCTIONS.register("twoheadonwherebothfitpasswithnostepback",
                () -> PassageGameTests::twoHeadOnWhereBothFitPassWithNoStepBack);
        TEST_FUNCTIONS.register("twoinopengroundstandsidebysidewithnotrunkintheother",
                () -> PassageGameTests::twoInOpenGroundStandSideBySideWithNoTrunkInTheOther);
        TEST_FUNCTIONS.register("arowofthreethatrestisgoneround",
                () -> PassageGameTests::aRowOfThreeThatRestIsGoneRound);
        TEST_FUNCTIONS.register("sonearitsgoalitgoesnowayround",
                () -> PassageGameTests::soNearItsGoalItGoesNoWayRound);
        TEST_FUNCTIONS.register("thenextwalkknowsnothingoftheonethatitwentround",
                () -> PassageGameTests::theNextWalkKnowsNothingOfTheOneThatItWentRound);
        TEST_FUNCTIONS.register("thosewhogothesamewaywalksidebysidewithnostop",
                () -> PassageGameTests::thoseWhoGoTheSameWayWalkSideBySideWithNoStop);
        TEST_FUNCTIONS.register("twocrowdscomethrougheachother",
                () -> PassageGameTests::twoCrowdsComeThroughEachOther);
        TEST_FUNCTIONS.register("twovelociraptorsswapplacesthroughoneopening",
                () -> PassageGameTests::twoVelociraptorsSwapPlacesThroughOneOpening);
        TEST_FUNCTIONS.register("astrolltoaplacethatanotheroneleavesgoesontoit",
                () -> PassageGameTests::aStrollToAPlaceThatAnotherOneLeavesGoesOnToIt);
        TEST_FUNCTIONS.register("astrolltoatakenplaceendsbeforeit",
                () -> PassageGameTests::aStrollToATakenPlaceEndsBeforeIt);
        TEST_FUNCTIONS.register("amealbehindastandinganimalisnoarrival",
                () -> PassageGameTests::aMealBehindAStandingAnimalIsNoArrival);
        // F2.2: the Debug Stick on path and ground, and the route command.
        TEST_FUNCTIONS.register("thepathlineshowstherealendbesidetheaskedtarget",
                () -> DebugToolGameTests::thePathLineShowsTheRealEndBesideTheAskedTarget);
        TEST_FUNCTIONS.register("acutcornerisshownfor200ticks",
                () -> DebugToolGameTests::aCutCornerIsShownFor200Ticks);
        TEST_FUNCTIONS.register("theroomlinereadsenclosedwithitsfloorcells",
                () -> DebugToolGameTests::theRoomLineReadsEnclosedWithItsFloorCells);
        TEST_FUNCTIONS.register("beforethefirstfilltwentyclicksqueueonefill",
                () -> DebugToolGameTests::beforeTheFirstFillTwentyClicksQueueOneFill);
        TEST_FUNCTIONS.register("theroutecommandcomparestwoasksandchangesnopath",
                () -> DebugToolGameTests::theRouteCommandComparesTwoAsksAndChangesNoPath);
        TEST_FUNCTIONS.register("theroutecommandtakestheanimalinsightandnotthewatchedone",
                () -> DebugToolGameTests::theRouteCommandTakesTheAnimalInSightAndNotTheWatchedOne);
        TEST_FUNCTIONS.register("anaskforapinonlandthatisnotloadedkeepsthelastroute",
                () -> DebugToolGameTests::anAskForAPinOnLandThatIsNotLoadedKeepsTheLastRoute);
        TEST_FUNCTIONS.register("theroutecommandnamesthelimitofasearchthatswims",
                () -> DebugToolGameTests::theRouteCommandNamesTheLimitOfASearchThatSwims);
        TEST_FUNCTIONS.register("awideanimalthatcomesfromtheeastorthesouthdropsitspin",
                () -> DebugToolGameTests::aWideAnimalThatComesFromTheEastOrTheSouthDropsItsPin);
        TEST_FUNCTIONS.register("aseventeenthpindropstheoldest",
                () -> DebugToolGameTests::aSeventeenthPinDropsTheOldest);
        TEST_FUNCTIONS.register("withafullbudgetthecommandsayssoandqueuesnothing",
                () -> DebugToolGameTests::withAFullBudgetTheCommandSaysSoAndQueuesNothing);
        TEST_FUNCTIONS.register("theroutecommandworkswhilethegameisfrozen",
                () -> DebugToolGameTests::theRouteCommandWorksWhileTheGameIsFrozen);
        // F2.2: a changed block or fence gives the animals whose way it touches a new path.
        TEST_FUNCTIONS.register("atrapdoorturnedontheroutemarksitandaflowerplacedonitdoesnot",
                () -> ReplanGameTests::aTrapdoorTurnedOnTheRouteMarksItAndAFlowerPlacedOnItDoesNot);
        TEST_FUNCTIONS.register("theblockchangeitselfstartsnosearch",
                () -> ReplanGameTests::theBlockChangeItselfStartsNoSearch);
        TEST_FUNCTIONS.register("tenchangesinonetickgiveonereportperanimal",
                () -> ReplanGameTests::tenChangesInOneTickGiveOneReportPerAnimal);
        TEST_FUNCTIONS.register("afteranewpaththenextonewaitstwentyoneticks",
                () -> ReplanGameTests::afterANewPathTheNextOneWaitsTwentyOneTicks);
        TEST_FUNCTIONS.register("afailedreplacementkeepstheoldpathandasksnosecondoneforfortyticks",
                () -> ReplanGameTests::aFailedReplacementKeepsTheOldPathAndAsksNoSecondOneForFortyTicks);
        TEST_FUNCTIONS.register("asearchtoanotherplacedoesnotchangethegoalofthenewpath",
                () -> ReplanGameTests::aSearchToAnotherPlaceDoesNotChangeTheGoalOfTheNewPath);
        TEST_FUNCTIONS.register("asecondlookatanotherplacegivesnopathtotheoldgoal",
                () -> ReplanGameTests::aSecondLookAtAnotherPlaceGivesNoPathToTheOldGoal);
        TEST_FUNCTIONS.register("acutwiretakesthepowerofitswholeruninthesametick",
                () -> ReplanGameTests::aCutWireTakesThePowerOfItsWholeRunInTheSameTick);
        TEST_FUNCTIONS.register("awalktoanewgoaltakestheplaceofthenewpathtotheoldone",
                () -> ReplanGameTests::aWalkToANewGoalTakesThePlaceOfTheNewPathToTheOldOne);
        TEST_FUNCTIONS.register("acowstillrecomputesasinvanilla",
                () -> ReplanGameTests::aCowStillRecomputesAsInVanilla);
        TEST_FUNCTIONS.register("cutthewiresinfrontofaraptorthatwalksroundafenceanditcomesthroughwithinfortyticks",
                () -> ReplanGameTests::cutTheWiresInFrontOfARaptorThatWalksRoundAFenceAndItComesThroughWithinFortyTicks);
        TEST_FUNCTIONS.register("apostremovedinfrontofaraptorthatwalksroundafenceletsitthroughwithinfortyticks",
                () -> ReplanGameTests::aPostRemovedInFrontOfARaptorThatWalksRoundAFenceLetsItThroughWithinFortyTicks);
        TEST_FUNCTIONS.register("wireblockstakenbyacommandbeforearaptorthatwalksroundafenceletitthroughwithinfortyticks",
                () -> ReplanGameTests::wireBlocksTakenByACommandBeforeARaptorThatWalksRoundAFenceLetItThroughWithinFortyTicks);
        TEST_FUNCTIONS.register("withthepoweronaraptoratalowfencewithatakeoffstepjumpsitanddoesnotgoround",
                () -> ReplanGameTests::withThePowerOnARaptorAtALowFenceWithATakeOffStepJumpsItAndDoesNotGoRound);
        TEST_FUNCTIONS.register("withthepoweroffanintactfencethatistoohighstaysclosedandtheraptorstays",
                () -> ReplanGameTests::withThePowerOffAnIntactFenceThatIsTooHighStaysClosedAndTheRaptorStays);
        TEST_FUNCTIONS.register("apowerchangereportseachwireoftherun",
                () -> ReplanGameTests::aPowerChangeReportsEachWireOfTheRun);
        TEST_FUNCTIONS.register("apostthatrunsemptybetweenfedpostsreportsnothing",
                () -> ReplanGameTests::aPostThatRunsEmptyBetweenFedPostsReportsNothing);
        TEST_FUNCTIONS.register("awirecutbetweentwopolesthatkeeptheirenergyreportstherun",
                () -> ReplanGameTests::aWireCutBetweenTwoPolesThatKeepTheirEnergyReportsTheRun);
        TEST_FUNCTIONS.register("awireblocktakenbyacommandreportsitsrun",
                () -> ReplanGameTests::aWireBlockTakenByACommandReportsItsRun);
        TEST_FUNCTIONS.register("afencethatisstrungandapostthatisremovedreporteachoftheirblocks",
                () -> ReplanGameTests::aFenceThatIsStrungAndAPostThatIsRemovedReportEachOfTheirBlocks);
        TEST_FUNCTIONS.register("aloadofafencereportsnothing",
                () -> ReplanGameTests::aLoadOfAFenceReportsNothing);
        TEST_FUNCTIONS.register("afencepostthatissavedatitsunloadloadsnochunk",
                () -> ReplanGameTests::aFencePostThatIsSavedAtItsUnloadLoadsNoChunk);
        TEST_FUNCTIONS.register("sixroutesandafencerowreplaceonlytheroutesnearit",
                () -> ReplanGameTests::sixRoutesAndAFenceRowReplaceOnlyTheRoutesNearIt);
        TEST_FUNCTIONS.register("araptorthatgivesitsjumpupstandsandasksineachtickuntilitgetsitsnewpath",
                () -> ReplanGameTests::aRaptorThatGivesItsJumpUpStandsAndAsksInEachTickUntilItGetsItsNewPath);
        TEST_FUNCTIONS.register("apathindoubtleadsthroughanopendoublegatewithnostop",
                () -> ReplanGameTests::aPathInDoubtLeadsThroughAnOpenDoubleGateWithNoStop);
        TEST_FUNCTIONS.register("apathindoubtleadsatyrannosaurusacrossastreamwithnostop",
                () -> ReplanGameTests::aPathInDoubtLeadsATyrannosaurusAcrossAStreamWithNoStop);
        TEST_FUNCTIONS.register("aditchthatopensbeforearaptorindoubtstopsit",
                () -> ReplanGameTests::aDitchThatOpensBeforeARaptorInDoubtStopsIt);
        TEST_FUNCTIONS.register("aditchthatopensfartheraheadofaraptorindoubtstopsit",
                () -> ReplanGameTests::aDitchThatOpensFartherAheadOfARaptorInDoubtStopsIt);
        TEST_FUNCTIONS.register("arunnerstandsbeforelavauntilitssearchruns",
                () -> ReplanGameTests::aRunnerStandsBeforeLavaUntilItsSearchRuns);
        TEST_FUNCTIONS.register("arunnerthatseeslavaaheadstandsbeforeituntilitssearchruns",
                () -> ReplanGameTests::aRunnerThatSeesLavaAheadStandsBeforeItUntilItsSearchRuns);
        // F2.2: one step sound for each foot that lands.
        TEST_FUNCTIONS.register("onesoundperlandingatastroll",
                () -> StepSoundGameTests::oneSoundPerLandingAtAStroll);
        TEST_FUNCTIONS.register("thesameonthewayback",
                () -> StepSoundGameTests::theSameOnTheWayBack);
        TEST_FUNCTIONS.register("nosoundwhileitstands",
                () -> StepSoundGameTests::noSoundWhileItStands);
        TEST_FUNCTIONS.register("apushedbodymakesnone",
                () -> StepSoundGameTests::aPushedBodyMakesNone);
        TEST_FUNCTIONS.register("thestepeventforasculksensorstillfires",
                () -> StepSoundGameTests::theStepEventForASculkSensorStillFires);
        TEST_FUNCTIONS.register("astopandaresumegiveonesoundpercontact",
                () -> StepSoundGameTests::aStopAndAResumeGiveOneSoundPerContact);
        TEST_FUNCTIONS.register("achangeofdirectioncountseachcontactonce",
                () -> StepSoundGameTests::aChangeOfDirectionCountsEachContactOnce);
        TEST_FUNCTIONS.register("ateleportmakesnone",
                () -> StepSoundGameTests::aTeleportMakesNone);
        TEST_FUNCTIONS.register("thestepstateiswrittenonachangeandnotpertick",
                () -> StepSoundGameTests::theStepStateIsWrittenOnAChangeAndNotPerTick);
        TEST_FUNCTIONS.register("awalkafteradrinkbeginsatthestartphase",
                () -> StepSoundGameTests::aWalkAfterADrinkBeginsAtTheStartPhase);
        // F2.3 L2: every stop checks what it owns.
        TEST_FUNCTIONS.register("theendofadrinkkeepsawalkthatanotherbehaviourset",
                () -> DrinkGameTests::theEndOfADrinkKeepsAWalkThatAnotherBehaviourSet);
        TEST_FUNCTIONS.register("alookatwaterendswithitswalkandalookofanotheratthesameblockstays",
                () -> DrinkGameTests::aLookAtWaterEndsWithItsWalkAndALookOfAnotherAtTheSameBlockStays);
        TEST_FUNCTIONS.register("adrinkthatstopsafteritsclipbegangivesitspartialsiponce",
                () -> DrinkGameTests::aDrinkThatStopsAfterItsClipBeganGivesItsPartialSipOnce);
        TEST_FUNCTIONS.register("adrinkthatstopsbeforeitsclipgivesnothing",
                () -> DrinkGameTests::aDrinkThatStopsBeforeItsClipGivesNothing);
        TEST_FUNCTIONS.register("amealthatendskeepsthewalkofanother",
                () -> MealGameTests::aMealThatEndsKeepsTheWalkOfAnother);
        TEST_FUNCTIONS.register("afeederwalkdoesnoteraseanotherwalktothesameblock",
                () -> MealGameTests::aFeederWalkDoesNotEraseAnotherWalkToTheSameBlock);
        TEST_FUNCTIONS.register("thestopofarunthatwasreleasedleavesanewerwalksourceandvariantalone",
                () -> MealGameTests::theStopOfARunThatWasReleasedLeavesANewerWalkSourceAndVariantAlone);
        TEST_FUNCTIONS.register("waterthatdriesdoesnoteraseastrolltothesameblock",
                () -> WaterGameTests::waterThatDriesDoesNotEraseAStrollToTheSameBlock);
        TEST_FUNCTIONS.register("itdoeserasethewalktothatwater",
                () -> WaterGameTests::itDoesEraseTheWalkToThatWater);
        TEST_FUNCTIONS.register("thestopofabiteleavesaroarposethatanotherbehaviourset",
                () -> TargetGameTests::theStopOfABiteLeavesARoarPoseThatAnotherBehaviourSet);
        TEST_FUNCTIONS.register("theattackwalkownswhatitwroteanderasesnowalkofanother",
                () -> TargetGameTests::theAttackWalkOwnsWhatItWroteAndErasesNoWalkOfAnother);
        TEST_FUNCTIONS.register("thebiteownsitsattackposefromitsstartanditsstopleavesaposethatthefencebreaktook",
                () -> TargetGameTests::theBiteOwnsItsAttackPoseFromItsStartAndItsStopLeavesAPoseThatTheFenceBreakTook);
        TEST_FUNCTIONS.register("thestockstrollownsitswalktargetwiththekindstroll",
                () -> LoneAnimalGameTests::theStockStrollOwnsItsWalkTargetWithTheKindStroll);
        TEST_FUNCTIONS.register("thewaybacktoitsyoungisownedandthestopofadrinkleavesit",
                () -> BabyGameTests::theWayBackToItsYoungIsOwnedAndTheStopOfADrinkLeavesIt);
        // F2.3 L3: an interruption lets go before the next step.
        TEST_FUNCTIONS.register("afightthatstartsinastrolldropsthestepofthattick",
                () -> BodyRuleGameTests::aFightThatStartsInAStrollDropsTheStepOfThatTick);
        TEST_FUNCTIONS.register("anewwalkthatwassetbeforethereleasesurvives",
                () -> BodyRuleGameTests::aNewWalkThatWasSetBeforeTheReleaseSurvives);
        TEST_FUNCTIONS.register("awalkwhosetargetitswritersetagaininthetickoftheswitchendswithitsorderanditsstep",
                () -> BodyRuleGameTests::aWalkWhoseTargetItsWriterSetAgainInTheTickOfTheSwitchEndsWithItsOrderAndItsStep);
        TEST_FUNCTIONS.register("awalkthatwaserasedinthetickoftheswitchstilllosesitsorderanditsstep",
                () -> BodyRuleGameTests::aWalkThatWasErasedInTheTickOfTheSwitchStillLosesItsOrderAndItsStep);
        TEST_FUNCTIONS.register("areplacementtoanothergoalinthetickoftheswitchkeepsitswalkandtheoldstepisdropped",
                () -> BodyRuleGameTests::aReplacementToAnotherGoalInTheTickOfTheSwitchKeepsItsWalkAndTheOldStepIsDropped);
        TEST_FUNCTIONS.register("areplacementwhosesearchisrefusedinthetickoftheswitchkeepsitsplaceintheline",
                () -> BodyRuleGameTests::aReplacementWhoseSearchIsRefusedInTheTickOfTheSwitchKeepsItsPlaceInTheLine);
        TEST_FUNCTIONS.register("areplacementthathastakenoverisnottouched",
                () -> BodyRuleGameTests::aReplacementThatHasTakenOverIsNotTouched);
        TEST_FUNCTIONS.register("areplacementatthesameblockinthetickoftheswitchkeepsitsorderitspathanditsstep",
                () -> BodyRuleGameTests::aReplacementAtTheSameBlockInTheTickOfTheSwitchKeepsItsOrderItsPathAndItsStep);
        TEST_FUNCTIONS.register("thechasewalkthatstartsinticknplus1isstillthereinnplus2andtheanimalrunsonit",
                () -> TargetGameTests::theChaseWalkThatStartsInTickNPlus1IsStillThereInNPlus2AndTheAnimalRunsOnIt);
        TEST_FUNCTIONS.register("anewwalktothesameblockastheoldonesurvivestoo",
                () -> TargetGameTests::aNewWalkToTheSameBlockAsTheOldOneSurvivesToo);
        TEST_FUNCTIONS.register("afightthatstartsinamealleavesnoeatingposeandgivesnobiteafterit",
                () -> TargetGameTests::aFightThatStartsInAMealLeavesNoEatingPoseAndGivesNoBiteAfterIt);
        TEST_FUNCTIONS.register("ahuntthatstartsinadrinkleavesnodrinkposeandnowalktothewaterbeforethenextmove",
                () -> DrinkGameTests::aHuntThatStartsInADrinkLeavesNoDrinkPoseAndNoWalkToTheWaterBeforeTheNextMove);
        TEST_FUNCTIONS.register("alonetriceratopsonitsownwalktargetlosesitinthesametick",
                () -> LoneAnimalGameTests::aLoneTriceratopsOnItsOwnWalkTargetLosesItInTheSameTick);
        TEST_FUNCTIONS.register("getsanewonewithin200ticks",
                () -> LoneAnimalGameTests::getsANewOneWithin200Ticks);
        TEST_FUNCTIONS.register("anormalstrollthatarrivesstillpausesasbefore",
                () -> LoneAnimalGameTests::aNormalStrollThatArrivesStillPausesAsBefore);
        TEST_FUNCTIONS.register("atargetthatanotherbehavioursetstays",
                () -> LoneAnimalGameTests::aTargetThatAnotherBehaviourSetStays);
        TEST_FUNCTIONS.register("aheldplaceofamealstays",
                () -> LoneAnimalGameTests::aHeldPlaceOfAMealStays);
        TEST_FUNCTIONS.register("atargetsetafterthecorepassiserasedinthatticktoo",
                () -> LoneAnimalGameTests::aTargetSetAfterTheCorePassIsErasedInThatTickToo);
        TEST_FUNCTIONS.register("ahuntthatendstakesitsrequestforapathalonginthattick",
                () -> BodyRuleGameTests::aHuntThatEndsTakesItsRequestForAPathAlongInThatTick);
        TEST_FUNCTIONS.register("awaderthatstartstodrinkbeforeablockedgedoesnotwalkon",
                () -> DrinkGameTests::aWaderThatStartsToDrinkBeforeABlockEdgeDoesNotWalkOn);
        // F2.3 L4: the ladder of ten rungs.
        TEST_FUNCTIONS.register("oftworungsthatareduethehigheroneruns",
                () -> LadderGameTests::ofTwoRungsThatAreDueTheHigherOneRuns);
        TEST_FUNCTIONS.register("corerunsbesideeachoftheninerungs",
                () -> LadderGameTests::coreRunsBesideEachOfTheNineRungs);
        TEST_FUNCTIONS.register("arungwithnobehaviourisneveractiveandthenextoneruns",
                () -> LadderGameTests::aRungWithNoBehaviourIsNeverActiveAndTheNextOneRuns);
        TEST_FUNCTIONS.register("atestavoidthatcutsarealfightleavesnoattackposeandkeepsitsownwalk",
                () -> LadderGameTests::aTestAvoidThatCutsARealFightLeavesNoAttackPoseAndKeepsItsOwnWalk);
        TEST_FUNCTIONS.register("astandinforthenoisecheckintheidlegrouprunsonlywhennohigherrungisdue",
                () -> LadderGameTests::aStandInForTheNoiseCheckInTheIdleGroupRunsOnlyWhenNoHigherRungIsDue);
        TEST_FUNCTIONS.register("agallimimusbrainholdsnohuntbehaviourandavelociraptorbraindoes",
                () -> LadderGameTests::aGallimimusBrainHoldsNoHuntBehaviourAndAVelociraptorBrainDoes);
        TEST_FUNCTIONS.register("theactivitybyteistherungofthebrain",
                () -> LadderGameTests::theActivityByteIsTheRungOfTheBrain);
        // F2.3 L5: the feed rung, and an animal always gets up.
        TEST_FUNCTIONS.register("athirstyanimalthatknowswaterisinfeedandonethatknowsnoneisinidle",
                () -> LadderGameTests::aThirstyAnimalThatKnowsWaterIsInFeedAndOneThatKnowsNoneIsInIdle);
        TEST_FUNCTIONS.register("ahungryanimalthatonlyknowswaterisnotinfeed",
                () -> LadderGameTests::aHungryAnimalThatOnlyKnowsWaterIsNotInFeed);
        TEST_FUNCTIONS.register("athirstyonethatonlyknowsafeederisnotinfeed",
                () -> LadderGameTests::aThirstyOneThatOnlyKnowsAFeederIsNotInFeed);
        TEST_FUNCTIONS.register("adrinkfromwaterinreachstartswithnosourcememory",
                () -> LadderGameTests::aDrinkFromWaterInReachStartsWithNoSourceMemory);
        TEST_FUNCTIONS.register("asourcefoundbyascandecidesthepickofthattick",
                () -> LadderGameTests::aSourceFoundByAScanDecidesThePickOfThatTick);
        TEST_FUNCTIONS.register("onefoundinthetickafterthepickwaitsonetick",
                () -> LadderGameTests::oneFoundInTheTickAfterThePickWaitsOneTick);
        TEST_FUNCTIONS.register("acarcassfoundbyitssearchstartsfeedandiseaten",
                () -> LadderGameTests::aCarcassFoundByItsSearchStartsFeedAndIsEaten);
        TEST_FUNCTIONS.register("aplantfoundbyitsscanstartsfeedandiseatenwithitsfood",
                () -> GrazeGameTests::aPlantFoundByItsScanStartsFeedAndIsEatenWithItsFood);
        TEST_FUNCTIONS.register("eachsearchrunsonceperperiodwhoeverasks",
                () -> LadderGameTests::eachSearchRunsOncePerPeriodWhoeverAsks);
        TEST_FUNCTIONS.register("aplantscanthatfindsnoroominthereadbudgetisowedandrunsinthefirsttickwithroom",
                () -> GrazeGameTests::aPlantScanThatFindsNoRoomInTheReadBudgetIsOwedAndRunsInTheFirstTickWithRoom);
        TEST_FUNCTIONS.register("ashutfeedernearbydoesnothideaplantorafartheropenfeeder",
                () -> GrazeGameTests::aShutFeederNearByDoesNotHideAPlantOrAFartherOpenFeeder);
        TEST_FUNCTIONS.register("ashutfeederstartsnowalk",
                () -> LadderGameTests::aShutFeederStartsNoWalk);
        TEST_FUNCTIONS.register("anitemthatanotheranimaleatsendsitswalkanditslookwhilefeedgoesonforthefeeder",
                () -> LadderGameTests::anItemThatAnotherAnimalEatsEndsItsWalkAndItsLookWhileFeedGoesOnForTheFeeder);
        TEST_FUNCTIONS.register("asourcememorythatiserasedendsthewalkandthelookalthoughthesettercannotstart",
                () -> LadderGameTests::aSourceMemoryThatIsErasedEndsTheWalkAndTheLookAlthoughTheSetterCannotStart);
        TEST_FUNCTIONS.register("waterthatdriesinarealscanleavesnolookatitwhilefeedgoesonforthefeeder",
                () -> LadderGameTests::waterThatDriesInARealScanLeavesNoLookAtItWhileFeedGoesOnForTheFeeder);
        TEST_FUNCTIONS.register("ananimalinfeedforanitemdoesnoteatfromashutfeederinitsreach",
                () -> LadderGameTests::anAnimalInFeedForAnItemDoesNotEatFromAShutFeederInItsReach);
        TEST_FUNCTIONS.register("alidthatshutsduringamealendsthemeal",
                () -> LadderGameTests::aLidThatShutsDuringAMealEndsTheMeal);
        TEST_FUNCTIONS.register("waterthatdriesinthetickinwhichafightstartsleavesnosteptowardit",
                () -> LadderGameTests::waterThatDriesInTheTickInWhichAFightStartsLeavesNoStepTowardIt);
        TEST_FUNCTIONS.register("afightthatstartsonthewalktowaterendsthatwalkwithitsorderanditsstep",
                () -> LadderGameTests::aFightThatStartsOnTheWalkToWaterEndsThatWalkWithItsOrderAndItsStep);
        TEST_FUNCTIONS.register("arealfightthatcutsarealfeedwalkleavesnowalktothefeederandthechasegoeson",
                () -> LadderGameTests::aRealFightThatCutsARealFeedWalkLeavesNoWalkToTheFeederAndTheChaseGoesOn);
        TEST_FUNCTIONS.register("ananimalthatwalkstoitsfeederandeatsshowsthebytefeed",
                () -> LadderGameTests::anAnimalThatWalksToItsFeederAndEatsShowsTheByteFeed);
        TEST_FUNCTIONS.register("ahungryanimalgoesfromitsmouthfultoastockedfeederwithoutabreak",
                () -> LadderGameTests::aHungryAnimalGoesFromItsMouthfulToAStockedFeederWithoutABreak);
        TEST_FUNCTIONS.register("alyinghungryplanteaterstillfindsaplant",
                () -> GrazeGameTests::aLyingHungryPlantEaterStillFindsAPlant);
        TEST_FUNCTIONS.register("asleeperat60percenthungerbesideitsfeedersleepson",
                () -> LadderGameTests::aSleeperAt60PercentHungerBesideItsFeederSleepsOn);
        TEST_FUNCTIONS.register("wakesgetsupandeatsbelow25percent",
                () -> LadderGameTests::wakesGetsUpAndEatsBelow25Percent);
        TEST_FUNCTIONS.register("asleeperthatisurgentandwornoutrestsonuntilitsstaminaisattheline",
                () -> LadderGameTests::aSleeperThatIsUrgentAndWornOutRestsOnUntilItsStaminaIsAtTheLine);
        TEST_FUNCTIONS.register("astandingtiredurgentanimalthatknowswatergoesanddrinks",
                () -> LadderGameTests::aStandingTiredUrgentAnimalThatKnowsWaterGoesAndDrinks);
        TEST_FUNCTIONS.register("ananimalcutwhileitliesdowngetsuponceandhasnosittingmemoryleft",
                () -> LadderGameTests::anAnimalCutWhileItLiesDownGetsUpOnceAndHasNoSittingMemoryLeft);
        TEST_FUNCTIONS.register("cutinthemiddleofitsrest",
                () -> LadderGameTests::cutInTheMiddleOfItsRest);
        TEST_FUNCTIONS.register("aswimmerinfeedwithnopathclimbsout",
                () -> ClimbOutGameTests::aSwimmerInFeedWithNoPathClimbsOut);
        TEST_FUNCTIONS.register("asleeperat40percenthungergetsupwhentheconfigcallsthaturgent",
                () -> LadderGameTests::aSleeperAt40PercentHungerGetsUpWhenTheConfigCallsThatUrgent);
        TEST_FUNCTIONS.register("awalktoaplantgoesonwhentheotherplantsareeaten",
                () -> GrazeGameTests::aWalkToAPlantGoesOnWhenTheOtherPlantsAreEaten);
        TEST_FUNCTIONS.register("ayoungthatfindsnowaytoitsplantgoesbacktoitsadult",
                () -> GrazeGameTests::aYoungThatFindsNoWayToItsPlantGoesBackToItsAdult);
        TEST_FUNCTIONS.register("grassbelowafenceorawallisnofood",
                () -> GrazeGameTests::grassBelowAFenceOrAWallIsNoFood);
        TEST_FUNCTIONS.register("alookandthemouthagreeaboutwhatstandsonagrassblock",
                () -> GrazeGameTests::aLookAndTheMouthAgreeAboutWhatStandsOnAGrassBlock);
        TEST_FUNCTIONS.register("ahungryanimalsearchesfornocarcassinafight",
                () -> LadderGameTests::aHungryAnimalSearchesForNoCarcassInAFight);
        TEST_FUNCTIONS.register("ananimalthatridesfeedsonlyfromwhatitreaches",
                () -> LadderGameTests::anAnimalThatRidesFeedsOnlyFromWhatItReaches);
        // F2.3 L6: the hunt rung and the rest rung.
        TEST_FUNCTIONS.register("ahungryhunterthatisthirstyandknowswaterdrinksfirst",
                () -> HuntRungGameTests::aHungryHunterThatIsThirstyAndKnowsWaterDrinksFirst);
        TEST_FUNCTIONS.register("ahungryhunterbesideacarcasseatsitandstartsnohunt",
                () -> HuntRungGameTests::aHungryHunterBesideACarcassEatsItAndStartsNoHunt);
        TEST_FUNCTIONS.register("atiredhungryhunterrestsfirst",
                () -> RestGameTests::aTiredHungryHunterRestsFirst);
        TEST_FUNCTIONS.register("ahunterwithastockedfeederitcanreachisinfeedandnotinhunt",
                () -> HuntRungGameTests::aHunterWithAStockedFeederItCanReachIsInFeedAndNotInHunt);
        TEST_FUNCTIONS.register("withafeederitcouldnotreachithunts",
                () -> HuntRungGameTests::withAFeederItCouldNotReachItHunts);
        TEST_FUNCTIONS.register("atbedtimeahungrycarnivorewithnofoodliesdown",
                () -> RestGameTests::atBedtimeAHungryCarnivoreWithNoFoodLiesDown);
        TEST_FUNCTIONS.register("asleeperthatgetshungrywhileitliesgetsupforpreyat10blocksandchasesit",
                () -> HuntRungGameTests::aSleeperThatGetsHungryWhileItLiesGetsUpForPreyAt10BlocksAndChasesIt);
        TEST_FUNCTIONS.register("doesnotgetupforpreyat16blocks",
                () -> HuntRungGameTests::doesNotGetUpForPreyAt16Blocks);
        TEST_FUNCTIONS.register("twelveanimalsthatarenopreybetweenthemdonothidetheprey",
                () -> HuntRungGameTests::twelveAnimalsThatAreNoPreyBetweenThemDoNotHideThePrey);
        TEST_FUNCTIONS.register("abetterpreyat20blocksisnottakeninthesleephours",
                () -> HuntRungGameTests::aBetterPreyAt20BlocksIsNotTakenInTheSleepHours);
        TEST_FUNCTIONS.register("afailedpreyat8blocksisnoreasontogetup",
                () -> HuntRungGameTests::aFailedPreyAt8BlocksIsNoReasonToGetUp);
        TEST_FUNCTIONS.register("preythatleavesduringthegetupsendsitbacktorestwithnowalk",
                () -> HuntRungGameTests::preyThatLeavesDuringTheGetUpSendsItBackToRestWithNoWalk);
        TEST_FUNCTIONS.register("below25percentitroamsinitssleephours",
                () -> HuntRungGameTests::below25PercentItRoamsInItsSleepHours);
        TEST_FUNCTIONS.register("atbedtimeahungryanimalwithaknownfeedereatsfirstandthenliesdown",
                () -> RestGameTests::atBedtimeAHungryAnimalWithAKnownFeederEatsFirstAndThenLiesDown);
        TEST_FUNCTIONS.register("ananimalbelow25percentdoesnotliedowninitswindowandawornoutonedoes",
                () -> RestGameTests::anAnimalBelow25PercentDoesNotLieDownInItsWindowAndAWornOutOneDoes);
        TEST_FUNCTIONS.register("awornouturgentanimalthatknowsnosourcereststothelineandthenwalks",
                () -> RestGameTests::aWornOutUrgentAnimalThatKnowsNoSourceRestsToTheLineAndThenWalks);
        TEST_FUNCTIONS.register("alatchedtiredmemorydoesnotsendarecoveredurgentanimalbacktorest",
                () -> RestGameTests::aLatchedTiredMemoryDoesNotSendARecoveredUrgentAnimalBackToRest);
        TEST_FUNCTIONS.register("theclosepreyispickedinthetickofthescanandonlytestedagainbetweentwoscans",
                () -> HuntRungGameTests::theClosePreyIsPickedInTheTickOfTheScanAndOnlyTestedAgainBetweenTwoScans);
        TEST_FUNCTIONS.register("asleeperthateatsordrinksstartsnohuntforpreyat8blocks",
                () -> HuntRungGameTests::aSleeperThatEatsOrDrinksStartsNoHuntForPreyAt8Blocks);
        TEST_FUNCTIONS.register("aspeciesthatlosesitsmeatatareloadloseshuntduehuntinganditskeptprey",
                () -> HuntRungGameTests::aSpeciesThatLosesItsMeatAtAReloadLosesHuntDueHuntingAndItsKeptPrey);
        TEST_FUNCTIONS.register("atestavoidandarealfighteachendarealrest",
                () -> RestGameTests::aTestAvoidAndARealFightEachEndARealRest);
        TEST_FUNCTIONS.register("abrainthatrunseverysecondtickstillliesdown",
                () -> RestGameTests::aBrainThatRunsEverySecondTickStillLiesDown);
        TEST_FUNCTIONS.register("asleeperthatkillsapigeatsitbeforeitliesdownagain",
                () -> HuntRungGameTests::aSleeperThatKillsAPigEatsItBeforeItLiesDownAgain);
        TEST_FUNCTIONS.register("asleeperthatkillsayoungdinosaureatsitbeforeitliesdownagain",
                () -> HuntRungGameTests::aSleeperThatKillsAYoungDinosaurEatsItBeforeItLiesDownAgain);
        TEST_FUNCTIONS.register("asleeperwhosepreyleavesnothingliesdownwithin50ticks",
                () -> HuntRungGameTests::aSleeperWhosePreyLeavesNothingLiesDownWithin50Ticks);
        TEST_FUNCTIONS.register("ameateaterthatistiredfromaswimrestsandtheneatsthemeatthatitsees",
                () -> LivingSwimmerGameTests::aMeatEaterThatIsTiredFromASwimRestsAndThenEatsTheMeatThatItSees);
        TEST_FUNCTIONS.register("twoadultswithoffsetsminus400andplus400liedown800ticksapart",
                () -> SleepHoursGameTests::twoAdultsWithOffsetsMinus400AndPlus400LieDown800TicksApart);
        TEST_FUNCTIONS.register("theoffsetisinasavethatismadebeforethefirsttickandcomesbackequal",
                () -> SleepHoursGameTests::theOffsetIsInASaveThatIsMadeBeforeTheFirstTickAndComesBackEqual);
        TEST_FUNCTIONS.register("onthegametestservereverynewanimalhastheoffset0",
                () -> SleepHoursGameTests::onTheGameTestServerEveryNewAnimalHasTheOffset0);
        TEST_FUNCTIONS.register("ababynapsatmiddayandanadultbesideitdoesnot",
                () -> SleepHoursGameTests::aBabyNapsAtMiddayAndAnAdultBesideItDoesNot);
        TEST_FUNCTIONS.register("anocturnaleditofplus25percentgoestobedandgetsupanhourlater",
                () -> SleepHoursGameTests::aNocturnalEditOfPlus25PercentGoesToBedAndGetsUpAnHourLater);
        TEST_FUNCTIONS.register("aflippedtriceratopsisawakeat18000anditsnextdrinktimeliesinitsnewday",
                () -> SleepHoursGameTests::aFlippedTriceratopsIsAwakeAt18000AndItsNextDrinkTimeLiesInItsNewDay);
        TEST_FUNCTIONS.register("areloadthatchangesthesleepwindowsofaspeciesisreadatthenextgaterefresh",
                () -> SleepHoursGameTests::aReloadThatChangesTheSleepWindowsOfASpeciesIsReadAtTheNextGateRefresh);
        TEST_FUNCTIONS.register("abandchangewritesthebyteonceandnotickwritesitagain",
                () -> NeedBandGameTests::aBandChangeWritesTheByteOnceAndNoTickWritesItAgain);
        TEST_FUNCTIONS.register("abarexactlyonalinehasthebandabove",
                () -> NeedBandGameTests::aBarExactlyOnALineHasTheBandAbove);
        TEST_FUNCTIONS.register("thebandcomesbackaftersaveandloadwithnobarchange",
                () -> NeedBandGameTests::theBandComesBackAfterSaveAndLoadWithNoBarChange);
        TEST_FUNCTIONS.register("achangedmaximumkeepstheshareandtheband",
                () -> NeedBandGameTests::aChangedMaximumKeepsTheShareAndTheBand);
        TEST_FUNCTIONS.register("amaximumthatacommanddoublesmovesthebandofitsneed",
                () -> NeedBandGameTests::aMaximumThatACommandDoublesMovesTheBandOfItsNeed);
        TEST_FUNCTIONS.register("areloadthatmovesalinechangesthebandwithnobarchange",
                () -> NeedBandGameTests::aReloadThatMovesALineChangesTheBandWithNoBarChange);
        TEST_FUNCTIONS.register("hungerstillendsamealat90percentandadrinkwhenfull",
                () -> NeedBandGameTests::hungerStillEndsAMealAt90PercentAndADrinkWhenFull);
        TEST_FUNCTIONS.register("ananimalwhoserealfeedendsbecausearealfightstartsshowsbothnamesthecauseandthetime",
                () -> DebugStickGameTests::anAnimalWhoseRealFeedEndsBecauseARealFightStartsShowsBothNamesTheCauseAndTheTime);
        TEST_FUNCTIONS.register("arungthatendsbyitselfshowsitsgatethatwentaway",
                () -> DebugStickGameTests::aRungThatEndsByItselfShowsItsGateThatWentAway);
        TEST_FUNCTIONS.register("afallbacktoarungthatwasdueallthetimeshowsthegatethatwentaway",
                () -> DebugStickGameTests::aFallBackToARungThatWasDueAllTheTimeShowsTheGateThatWentAway);
        TEST_FUNCTIONS.register("asleeperthatgetsupforclosepreyshowsthatprey",
                () -> DebugStickGameTests::aSleeperThatGetsUpForClosePreyShowsThatPrey);
        TEST_FUNCTIONS.register("ananimalthatistiredfromaswimshowsthatitsfeedisover",
                () -> DebugStickGameTests::anAnimalThatIsTiredFromASwimShowsThatItsFeedIsOver);
        TEST_FUNCTIONS.register("asneakuseshowsoneeffectandthenextusethenext",
                () -> DebugStickGameTests::aSneakUseShowsOneEffectAndTheNextUseTheNext);
    }

    /**
     * Sets two values of the server config on the GameTest server, in memory and with no save to
     * the file. On every other server this does nothing.
     *
     * <p>The path budget ({@code ai.path_budget_per_tick}) is {@value #TEST_PATH_BUDGET}. The tests
     * of a batch run in one level at the same time, so with the 4 searches per tick of a normal world
     * they would wait for each other.
     *
     * <p>The sleep offset ({@code sleep.offset_max_ticks}) is {@value #TEST_SLEEP_OFFSET}, so that
     * an animal of a test goes to bed at the start of its sleep window, however it was spawned.
     *
     * <p>A test about one of the two has the value of a normal world back from an environment of its
     * own ({@link ServerConfigTestEnvironment}).
     *
     * <p>The entry point of each loader calls it when a server has started: after its server config
     * is loaded, and before its first tick, in which the tests begin.
     */
    public static void onServerStarted(MinecraftServer server) {
        if (SpeciesRecordSwap.allowedOn(server.getClass())) {
            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, TEST_PATH_BUDGET)
                    .setup(server.overworld());
            new ServerConfigTestEnvironment(SLEEP_OFFSET_KEY, TEST_SLEEP_OFFSET)
                    .setup(server.overworld());
        }
    }
}
