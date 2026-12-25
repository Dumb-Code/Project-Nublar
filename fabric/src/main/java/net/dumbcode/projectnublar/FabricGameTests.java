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
 * Registers the GameTests that need a class of Fabric. {@link ProjectNublarFabric} calls it, and
 * only in a build with the tests in it ({@code TestCode}).
 */
final class FabricGameTests {
    private FabricGameTests() {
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
                                        helper, FabricItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(
                IncubatorRunGameTests.PIPE_TEST_ID,
                () ->
                        helper ->
                                IncubatorRunGameTests
                                        .aPipeThatOnlyTestsPlantMatterChangesNothingInTheIncubator(
                                                helper, FabricItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(
                IncubatorRunGameTests.PIPE_REFUSAL_ID,
                () ->
                        helper ->
                                IncubatorRunGameTests.aPipePutsNoEggAndNoUpgradeIntoTheIncubator(
                                        helper, FabricItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(
                IncubatorRunGameTests.PIPE_EXTRACT_ID,
                () ->
                        helper ->
                                IncubatorRunGameTests.aPipeTakesNothingOutOfTheIncubator(
                                        helper, FabricItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(
                FeatureConditionGameTests.WRONG_NAME,
                () ->
                        helper ->
                                FeatureConditionGameTests
                                        .aRecipeWithBredingGivesOneLineWithTheRecipeAndTheName(
                                                helper, new FabricConditionProbe()));
        GameTestInit.TEST_FUNCTIONS.register(
                FeatureConditionGameTests.SWITCHED_OFF,
                () ->
                        helper ->
                                FeatureConditionGameTests
                                        .aRecipeWithBreedingSwitchedOffIsNotThereAndGivesNoLine(
                                                helper, new FabricConditionProbe()));
        GameTestInit.TEST_FUNCTIONS.register(
                "abridgethatisoffgivesnothingatasocket",
                () -> FabricAdvancedGeneratorBridgeGameTest::aBridgeThatIsOffGivesNothingAtASocket);
        GameTestInit.TEST_FUNCTIONS.register(
                "atransferthatistakenbackafterthecorewasreplacedlosesnoenergyandfillsnootherbuffer",
                () ->
                        FabricAdvancedGeneratorBridgeGameTest
                                ::aTransferThatIsTakenBackAfterTheCoreWasReplacedLosesNoEnergyAndFillsNoOtherBuffer);
        GameTestInit.TEST_FUNCTIONS.register(
                "atransferthatistakenbacklosesnoenergy",
                () -> FabricAdvancedGeneratorBridgeGameTest::aTransferThatIsTakenBackLosesNoEnergy);
        GameTestInit.TEST_FUNCTIONS.register(
                "ananswerkeptatasocketfollowsaremovedandareplacedcore",
                () ->
                        FabricAdvancedGeneratorBridgeGameTest
                                ::anAnswerKeptAtASocketFollowsARemovedAndAReplacedCore);
        GameTestInit.TEST_FUNCTIONS.register(
                "ananswerkeptbeforethelastpartgivesenergyafterit",
                () ->
                        FabricAdvancedGeneratorBridgeGameTest
                                ::anAnswerKeptBeforeTheLastPartGivesEnergyAfterIt);
        GameTestInit.TEST_FUNCTIONS.register(
                "aquestionwithnosidegivesnothingateachofthe16cells",
                () ->
                        FabricAdvancedGeneratorBridgeGameTest
                                ::aQuestionWithNoSideGivesNothingAtEachOfThe16Cells);
        GameTestInit.TEST_FUNCTIONS.register(
                "asocketgivesenergyandnootherofthe40facesdoes",
                () ->
                        FabricAdvancedGeneratorBridgeGameTest
                                ::aSocketGivesEnergyAndNoOtherOfThe40FacesDoes);
        GameTestInit.TEST_FUNCTIONS.register(
                "apipeputsfuelinateachofthe40outsideplaces",
                () ->
                        helper ->
                                AdvancedGeneratorBlockGameTests
                                        .aPipePutsFuelInAtEachOfThe40OutsidePlaces(
                                                helper, FabricItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(
                "anupdatekeepsownersettingsthroughtwoloads",
                () -> FabricConfigMigrationGameTest::anUpdateKeepsOwnerSettingsThroughTwoLoads);
        GameTestInit.TEST_FUNCTIONS.register(
                "areloadwithnochangestartsnothingandcostsonecheck",
                () -> FabricConfigReloadGameTest::aReloadWithNoChangeStartsNothingAndCostsOneCheck);
        GameTestInit.TEST_FUNCTIONS.register(
                "aprinterthatwaitsforbonemealstartswhenthecommonfilelowerstheneed",
                () ->
                        FabricConfigReloadGameTest
                                ::aPrinterThatWaitsForBoneMealStartsWhenTheCommonFileLowersTheNeed);
        GameTestInit.TEST_FUNCTIONS.register(
                "aprocessorthatwaitsfor250mbstartswhentheneedgoesdownto200",
                () ->
                        FabricConfigReloadGameTest
                                ::aProcessorThatWaitsFor250MbStartsWhenTheNeedGoesDownTo200);
        GameTestInit.TEST_FUNCTIONS.register(
                "apipewithnosidefollowsthesamerule",
                () ->
                        helper ->
                                GeneratorGameTests.aPipeWithNoSideFollowsTheSameRule(
                                        helper, FabricItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(
                "fromaadvancedgeneratorwithcoalandanemptybucketonlythebucketcomesout",
                () ->
                        helper ->
                                GeneratorGameTests
                                        .fromAAdvancedGeneratorWithCoalAndAnEmptyBucketOnlyTheBucketComesOut(
                                                helper, FabricItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(
                "apipeputscoalintobothgeneratorsthrougheachsideandtakesnoneout",
                () ->
                        helper ->
                                GeneratorGameTests
                                        .aPipePutsCoalIntoBothGeneratorsThroughEachSideAndTakesNoneOut(
                                                helper, FabricItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(
                "theincubatortakesplantmatterfromapipeandgivesnothingout",
                () ->
                        helper ->
                                MachinePipeGameTests
                                        .theIncubatorTakesPlantMatterFromAPipeAndGivesNothingOut(
                                                helper, FabricItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(
                "atransferthatistakenbackchangesnothing",
                () ->
                        helper ->
                                MachinePipeGameTests.aTransferThatIsTakenBackChangesNothing(
                                        helper, FabricItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(
                "achipatankupgradeandtheinputofarunstay",
                () ->
                        helper ->
                                MachinePipeGameTests.aChipATankUpgradeAndTheInputOfARunStay(
                                        helper, FabricItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(
                "themachinesowninputsgoinanditsoutputcomesout",
                () ->
                        helper ->
                                MachinePipeGameTests.theMachinesOwnInputsGoInAndItsOutputComesOut(
                                        helper, FabricItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(
                "processorpipewater", () -> FabricProcessorPipeGameTest::checkPipeWater);
        GameTestInit.TEST_FUNCTIONS.register(
                "sequencerpipewater", () -> FabricSequencerPipeGameTest::checkPipeWater);
        GameTestInit.TEST_FUNCTIONS.register(
                "everymixinisapplied", () -> FabricMixinAuditGameTest::everyMixinIsApplied);
    }

    /** Registers the vehicle tests. It comes after the vehicles. */
    static void registerVehicles() {
        VehicleTestInit.testBreakEvent(FabricBreakEvent::listen);
        VehicleTestInit.loadClass();
    }
}
