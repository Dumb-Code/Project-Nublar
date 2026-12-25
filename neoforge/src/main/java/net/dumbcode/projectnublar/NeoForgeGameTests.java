package net.dumbcode.projectnublar;

import net.dumbcode.projectnublar.gametest.FeatureConditionGameTests;
import net.dumbcode.projectnublar.gametest.GameTestInit;
import net.dumbcode.projectnublar.gametest.gene.GeneTestInit;
import net.dumbcode.projectnublar.gametest.machine.GeneratorGameTests;
import net.dumbcode.projectnublar.gametest.machine.IncubatorRunGameTests;
import net.dumbcode.projectnublar.gametest.machine.MachinePipeGameTests;
import net.dumbcode.projectnublar.gametest.machine.SequencerPipeGameTests;
import net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorBlockGameTests;
import net.dumbcode.projectnublar.gametest.vehicle.VehicleTestInit;

/**
 * Registers the GameTests that need a class of NeoForge. {@link ProjectNublarNeoForge} calls it,
 * and only in a build with the tests in it ({@code TestCode}).
 */
final class NeoForgeGameTests {
    private NeoForgeGameTests() {
        throw new AssertionError("No instances");
    }

    /** Registers the tests of the gene data, the pipes, the config files and the energy bridge. */
    static void register() {
        GeneTestInit.loadClass();
        GameTestInit.TEST_FUNCTIONS.register(
                SequencerPipeGameTests.TEST_ID,
                () ->
                        helper ->
                                SequencerPipeGameTests.aPipeThatOnlyTestsChangesNothing(
                                        helper, NeoForgeItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(
                IncubatorRunGameTests.PIPE_TEST_ID,
                () ->
                        helper ->
                                IncubatorRunGameTests
                                        .aPipeThatOnlyTestsPlantMatterChangesNothingInTheIncubator(
                                                helper, NeoForgeItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(
                IncubatorRunGameTests.PIPE_REFUSAL_ID,
                () ->
                        helper ->
                                IncubatorRunGameTests.aPipePutsNoEggAndNoUpgradeIntoTheIncubator(
                                        helper, NeoForgeItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(
                IncubatorRunGameTests.PIPE_EXTRACT_ID,
                () ->
                        helper ->
                                IncubatorRunGameTests.aPipeTakesNothingOutOfTheIncubator(
                                        helper, NeoForgeItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(
                FeatureConditionGameTests.WRONG_NAME,
                () ->
                        helper ->
                                FeatureConditionGameTests
                                        .aRecipeWithBredingGivesOneLineWithTheRecipeAndTheName(
                                                helper, new NeoForgeConditionProbe()));
        GameTestInit.TEST_FUNCTIONS.register(
                FeatureConditionGameTests.SWITCHED_OFF,
                () ->
                        helper ->
                                FeatureConditionGameTests
                                        .aRecipeWithBreedingSwitchedOffIsNotThereAndGivesNoLine(
                                                helper, new NeoForgeConditionProbe()));
        GameTestInit.TEST_FUNCTIONS.register(
                "abridgethatisoffgivesnothingatasocket",
                () -> NeoForgeAdvancedGeneratorBridgeGameTest::aSocketRefusesAnInsertion);
        GameTestInit.TEST_FUNCTIONS.register(
                "atransferthatistakenbackafterthecorewasreplacedlosesnoenergyandfillsnootherbuffer",
                () ->
                        NeoForgeAdvancedGeneratorBridgeGameTest
                                ::aTransferThatIsTakenBackAfterTheCoreWasReplacedLosesNoEnergyAndFillsNoOtherBuffer);
        GameTestInit.TEST_FUNCTIONS.register(
                "atransferthatistakenbacklosesnoenergy",
                () ->
                        NeoForgeAdvancedGeneratorBridgeGameTest
                                ::aTransferThatIsTakenBackLosesNoEnergy);
        GameTestInit.TEST_FUNCTIONS.register(
                "ananswerkeptatasocketfollowsaremovedandareplacedcore",
                () ->
                        NeoForgeAdvancedGeneratorBridgeGameTest
                                ::anAnswerKeptAtASocketFollowsARemovedAndAReplacedCore);
        GameTestInit.TEST_FUNCTIONS.register(
                "ananswerkeptbeforethelastpartgivesenergyafterit",
                () ->
                        NeoForgeAdvancedGeneratorBridgeGameTest
                                ::anAnswerKeptBeforeTheLastPartGivesEnergyAfterIt);
        GameTestInit.TEST_FUNCTIONS.register(
                "aquestionwithnosidegivesnothingateachofthe16cells",
                () ->
                        NeoForgeAdvancedGeneratorBridgeGameTest
                                ::aQuestionWithNoSideGivesNothingAtEachOfThe16Cells);
        GameTestInit.TEST_FUNCTIONS.register(
                "asocketgivesenergyandnootherofthe40facesdoes",
                () ->
                        NeoForgeAdvancedGeneratorBridgeGameTest
                                ::aSocketGivesEnergyAndNoOtherOfThe40FacesDoes);
        GameTestInit.TEST_FUNCTIONS.register(
                "apipeputsfuelinateachofthe40outsideplaces",
                () ->
                        helper ->
                                AdvancedGeneratorBlockGameTests
                                        .aPipePutsFuelInAtEachOfThe40OutsidePlaces(
                                                helper, NeoForgeItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(
                "anupdatekeepsownersettingsthroughtwoloads",
                () -> NeoForgeConfigMigrationGameTest::anUpdateKeepsOwnerSettingsThroughTwoLoads);
        GameTestInit.TEST_FUNCTIONS.register(
                "areloadwithnochangestartsnothingandcostsonecheck",
                () ->
                        NeoForgeConfigReloadGameTest
                                ::aReloadWithNoChangeStartsNothingAndCostsOneCheck);
        GameTestInit.TEST_FUNCTIONS.register(
                "aprinterthatwaitsforbonemealstartswhenthecommonfilelowerstheneed",
                () ->
                        NeoForgeConfigReloadGameTest
                                ::aPrinterThatWaitsForBoneMealStartsWhenTheCommonFileLowersTheNeed);
        GameTestInit.TEST_FUNCTIONS.register(
                "aprocessorthatwaitsfor250mbstartswhentheneedgoesdownto200",
                () ->
                        NeoForgeConfigReloadGameTest
                                ::aProcessorThatWaitsFor250MbStartsWhenTheNeedGoesDownTo200);
        GameTestInit.TEST_FUNCTIONS.register(
                "apipewithnosidefollowsthesamerule",
                () ->
                        helper ->
                                GeneratorGameTests.aPipeWithNoSideFollowsTheSameRule(
                                        helper, NeoForgeItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(
                "fromaadvancedgeneratorwithcoalandanemptybucketonlythebucketcomesout",
                () ->
                        helper ->
                                GeneratorGameTests
                                        .fromAAdvancedGeneratorWithCoalAndAnEmptyBucketOnlyTheBucketComesOut(
                                                helper, NeoForgeItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(
                "apipeputscoalintobothgeneratorsthrougheachsideandtakesnoneout",
                () ->
                        helper ->
                                GeneratorGameTests
                                        .aPipePutsCoalIntoBothGeneratorsThroughEachSideAndTakesNoneOut(
                                                helper, NeoForgeItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(
                "theincubatortakesplantmatterfromapipeandgivesnothingout",
                () ->
                        helper ->
                                MachinePipeGameTests
                                        .theIncubatorTakesPlantMatterFromAPipeAndGivesNothingOut(
                                                helper, NeoForgeItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(
                "atransferthatistakenbackchangesnothing",
                () ->
                        helper ->
                                MachinePipeGameTests.aTransferThatIsTakenBackChangesNothing(
                                        helper, NeoForgeItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(
                "achipatankupgradeandtheinputofarunstay",
                () ->
                        helper ->
                                MachinePipeGameTests.aChipATankUpgradeAndTheInputOfARunStay(
                                        helper, NeoForgeItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(
                "themachinesowninputsgoinanditsoutputcomesout",
                () ->
                        helper ->
                                MachinePipeGameTests.theMachinesOwnInputsGoInAndItsOutputComesOut(
                                        helper, NeoForgeItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(
                "processorpipewater", () -> NeoForgeProcessorPipeGameTest::checkPipeWater);
        GameTestInit.TEST_FUNCTIONS.register(
                "sequencerpipewater", () -> NeoForgeSequencerPipeGameTest::checkPipeWater);
        GameTestInit.TEST_FUNCTIONS.register(
                "everymixinisapplied", () -> NeoForgeMixinAuditGameTest::everyMixinIsApplied);
    }

    /** Registers the vehicle tests. It comes after the vehicles. */
    static void registerVehicles() {
        VehicleTestInit.testBreakEvent(NeoForgeBreakEvent::listen);
        VehicleTestInit.loadClass();
    }
}
