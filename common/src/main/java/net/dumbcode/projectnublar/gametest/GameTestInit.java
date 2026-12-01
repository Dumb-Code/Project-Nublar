package net.dumbcode.projectnublar.gametest;

import dev.architectury.registry.registries.DeferredRegister;
import net.dumbcode.projectnublar.Constants;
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
        TEST_FUNCTIONS.register("sequencersynthstartswithgeneratoroncore",
                () -> MachineGameTests::sequencerSynthStartsWithGeneratorOnCore);
        TEST_FUNCTIONS.register("sequencercorereceivesenergy",
                () -> MachineGameTests::sequencerCoreReceivesEnergy);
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
        TEST_FUNCTIONS.register("thirstydinosaurstaysthirstyaftersaveandload",
                () -> DinosaurSaveGameTests::thirstyDinosaurStaysThirstyAfterSaveAndLoad);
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
        TEST_FUNCTIONS.register("fossiloreamountmatchesthetarget",
                () -> FossilGameTests::fossilOreAmountMatchesTheTarget);
        TEST_FUNCTIONS.register("nofossiloreinanunlistedbiome",
                () -> FossilGameTests::noFossilOreInAnUnlistedBiome);
        TEST_FUNCTIONS.register("aveinholdsonespecies",
                () -> FossilGameTests::aVeinHoldsOneSpecies);
        TEST_FUNCTIONS.register("apiecewithoutablockstaysstone",
                () -> FossilGameTests::aPieceWithoutABlockStaysStone);
        TEST_FUNCTIONS.register("veinblocksstaynearthebasequality",
                () -> FossilGameTests::veinBlocksStayNearTheBaseQuality);
        TEST_FUNCTIONS.register("askeletonclusterholdsoneanimal",
                () -> FossilGameTests::aSkeletonClusterHoldsOneAnimal);
        TEST_FUNCTIONS.register("aveinwritesonlyhoststone",
                () -> FossilGameTests::aVeinWritesOnlyHostStone);
        TEST_FUNCTIONS.register("acellwithnovalidspeciesplacesnothing",
                () -> FossilGameTests::aCellWithNoValidSpeciesPlacesNothing);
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
    }

    private GameTestInit() {
    }

    /** Hands the test functions to the loader's registry; {@code ProjectNublar.init()} calls it. */
    public static void loadClass() {
        TEST_FUNCTIONS.register();
    }
}
