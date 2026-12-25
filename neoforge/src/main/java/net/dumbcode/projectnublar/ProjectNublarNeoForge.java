package net.dumbcode.projectnublar;

import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.condition.FeatureEnabledCondition;
import net.dumbcode.projectnublar.config.ConfigFiles;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.data.ColourConfigCheck;
import net.dumbcode.projectnublar.datagen.AnimalCardProvider;
import net.dumbcode.projectnublar.datagen.GeneDataProvider;
import net.dumbcode.projectnublar.datagen.ModAdvancements;
import net.dumbcode.projectnublar.datagen.ModFossilOverlayProvider;
import net.dumbcode.projectnublar.datagen.ModGameTestProvider;
import net.dumbcode.projectnublar.datagen.ModLangProvider;
import net.dumbcode.projectnublar.datagen.ModLootTableProvider;
import net.dumbcode.projectnublar.datagen.ModModelProvider;
import net.dumbcode.projectnublar.datagen.ModRecipeProvider;
import net.dumbcode.projectnublar.datagen.ModSoundProvider;
import net.dumbcode.projectnublar.datagen.ModTagProvider;
import net.dumbcode.projectnublar.datagen.ModWorldGenProvider;
import net.dumbcode.projectnublar.entity.dinosaur.NamedVariantLog;
import net.dumbcode.projectnublar.entity.vehicle.VehicleHooks;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.gametest.FeatureConditionGameTests;
import net.dumbcode.projectnublar.gametest.GameTestInit;
import net.dumbcode.projectnublar.gametest.gene.GeneTestInit;
import net.dumbcode.projectnublar.gametest.machine.GeneratorGameTests;
import net.dumbcode.projectnublar.gametest.machine.IncubatorRunGameTests;
import net.dumbcode.projectnublar.gametest.machine.MachinePipeGameTests;
import net.dumbcode.projectnublar.gametest.machine.SequencerPipeGameTests;
import net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorBlockGameTests;
import net.dumbcode.projectnublar.gametest.power.PowerTestInit;
import net.dumbcode.projectnublar.gametest.vehicle.VehicleTestInit;
import net.dumbcode.projectnublar.machine.MachineNetworks;
import net.dumbcode.projectnublar.network.c2s.SaveColourPresetPacket;
import net.dumbcode.projectnublar.network.c2s.UpdateEditInfoPacket;
import net.dumbcode.projectnublar.network.colour.EditAnswers;
import net.dumbcode.projectnublar.network.colour.EditViews;
import net.dumbcode.projectnublar.network.colour.SequencerColourButtons;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.registry.IdAliases;
import net.dumbcode.projectnublar.registry.SensorTypesInit;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.loading.FMLConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * The NeoForge entry point. FML constructs it once; the event listeners live in
 * {@code NeoForgeModEvents}, {@code NeoForgeGameEvents}, {@code NeoForgeClientEvents},
 * and {@code NeoForgeClientGameEvents}, which FML finds by their {@code @EventBusSubscriber}
 * annotation. Only four
 * things are added to the mod bus here: the data generation listener, the deferred register of
 * the load condition type ({@code FeatureEnabledCondition}), the listener that adds the old ids
 * of renamed blocks and items ({@link IdAliases}) and the item lookup of the machines
 * ({@link MachineItemLookup}).
 */
@Mod(Constants.MODID)
public class ProjectNublarNeoForge {

    /**
     * Runs the common initialisation (Architectury's deferred registers attach to the mod bus by
     * themselves), registers the GameTests of the gene data sync ({@link GeneTestInit}),
     * the Sequencer's pipe GameTest with this loader's item transfer API and lab
     * power's GameTest blocks and test functions ({@link PowerTestInit}), installs the power
     * network hooks ({@link PowerNetworkManager#installHooks}), sets the power networks as the
     * machines' tab lookup ({@link PowerNetworkManager#machinesLinkedTo}), registers SmartBrainLib's
     * sensor types, the data-load condition type and the common and server config files, and adds
     * the listeners of the id aliases, of the data generation and of the server file's loads
     * ({@link #countRules}). It sets the Sequencer menu's view hook and the answer hooks of the
     * Edit tab's packets ({@link EditViews}, {@link EditAnswers}). It registers the vehicles
     * ({@link VehicleInit}), their GameTests ({@link VehicleTestInit}) and the handlers of their
     * packets ({@link VehicleHooks#install}). The power network and the vehicle classes are named
     * only in the loader entry points, so no common block or machine class depends on them.
     *
     * <p>It also registers the client config file ({@code NublarConfig.CLIENT_SPEC}), which only
     * the physical client loads.
     *
     * @param modBus    this mod's event bus; it fires {@link GatherDataEvent.Client} and the
     *                  registry events, so the data generation listener, the condition type's
     *                  deferred register and the id alias listener attach to it
     * @param container this mod's container, which owns the config files
     */
    public ProjectNublarNeoForge(IEventBus modBus, ModContainer container) {
        ProjectNublar.init();
        GeneTestInit.loadClass();
        GameTestInit.TEST_FUNCTIONS.register(SequencerPipeGameTests.TEST_ID, () -> helper ->
                SequencerPipeGameTests.aPipeThatOnlyTestsChangesNothing(
                        helper, NeoForgeItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(IncubatorRunGameTests.PIPE_TEST_ID, () -> helper ->
                IncubatorRunGameTests.aPipeThatOnlyTestsPlantMatterChangesNothingInTheIncubator(
                        helper, NeoForgeItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(IncubatorRunGameTests.PIPE_REFUSAL_ID, () -> helper ->
                IncubatorRunGameTests.aPipePutsNoEggAndNoUpgradeIntoTheIncubator(
                        helper, NeoForgeItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(IncubatorRunGameTests.PIPE_EXTRACT_ID, () -> helper ->
                IncubatorRunGameTests.aPipeTakesNothingOutOfTheIncubator(
                        helper, NeoForgeItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(FeatureConditionGameTests.WRONG_NAME, () -> helper ->
                FeatureConditionGameTests.aRecipeWithBredingGivesOneLineWithTheRecipeAndTheName(
                        helper, new NeoForgeConditionProbe()));
        GameTestInit.TEST_FUNCTIONS.register(FeatureConditionGameTests.SWITCHED_OFF, () -> helper ->
                FeatureConditionGameTests.aRecipeWithBreedingSwitchedOffIsNotThereAndGivesNoLine(
                        helper, new NeoForgeConditionProbe()));
        GameTestInit.TEST_FUNCTIONS.register("abridgethatisoffgivesnothingatasocket",
                () -> NeoForgeAdvancedGeneratorBridgeGameTest ::aSocketRefusesAnInsertion);
        GameTestInit.TEST_FUNCTIONS.register("atransferthatistakenbackafterthecorewasreplacedlosesnoenergyandfillsnootherbuffer",
                () -> NeoForgeAdvancedGeneratorBridgeGameTest ::aTransferThatIsTakenBackAfterTheCoreWasReplacedLosesNoEnergyAndFillsNoOtherBuffer);
        GameTestInit.TEST_FUNCTIONS.register("atransferthatistakenbacklosesnoenergy",
                () -> NeoForgeAdvancedGeneratorBridgeGameTest ::aTransferThatIsTakenBackLosesNoEnergy);
        GameTestInit.TEST_FUNCTIONS.register("ananswerkeptatasocketfollowsaremovedandareplacedcore",
                () -> NeoForgeAdvancedGeneratorBridgeGameTest ::anAnswerKeptAtASocketFollowsARemovedAndAReplacedCore);
        GameTestInit.TEST_FUNCTIONS.register("ananswerkeptbeforethelastpartgivesenergyafterit",
                () -> NeoForgeAdvancedGeneratorBridgeGameTest ::anAnswerKeptBeforeTheLastPartGivesEnergyAfterIt);
        GameTestInit.TEST_FUNCTIONS.register("aquestionwithnosidegivesnothingateachofthe16cells",
                () -> NeoForgeAdvancedGeneratorBridgeGameTest ::aQuestionWithNoSideGivesNothingAtEachOfThe16Cells);
        GameTestInit.TEST_FUNCTIONS.register("asocketgivesenergyandnootherofthe40facesdoes",
                () -> NeoForgeAdvancedGeneratorBridgeGameTest ::aSocketGivesEnergyAndNoOtherOfThe40FacesDoes);
        GameTestInit.TEST_FUNCTIONS.register("apipeputsfuelinateachofthe40outsideplaces", () -> helper ->
                AdvancedGeneratorBlockGameTests.aPipePutsFuelInAtEachOfThe40OutsidePlaces(
                        helper, NeoForgeItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register("anupdatekeepsownersettingsthroughtwoloads",
                () -> NeoForgeConfigMigrationGameTest::anUpdateKeepsOwnerSettingsThroughTwoLoads);
        GameTestInit.TEST_FUNCTIONS.register("areloadwithnochangestartsnothingandcostsonecheck",
                () -> NeoForgeConfigReloadGameTest::aReloadWithNoChangeStartsNothingAndCostsOneCheck);
        GameTestInit.TEST_FUNCTIONS.register("aprinterthatwaitsforbonemealstartswhenthecommonfilelowerstheneed",
                () -> NeoForgeConfigReloadGameTest::aPrinterThatWaitsForBoneMealStartsWhenTheCommonFileLowersTheNeed);
        GameTestInit.TEST_FUNCTIONS.register("aprocessorthatwaitsfor250mbstartswhentheneedgoesdownto200",
                () -> NeoForgeConfigReloadGameTest::aProcessorThatWaitsFor250MbStartsWhenTheNeedGoesDownTo200);
        GameTestInit.TEST_FUNCTIONS.register("apipewithnosidefollowsthesamerule", () -> helper ->
                GeneratorGameTests.aPipeWithNoSideFollowsTheSameRule(
                        helper, NeoForgeItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register("fromaadvancedgeneratorwithcoalandanemptybucketonlythebucketcomesout", () -> helper ->
                GeneratorGameTests.fromAAdvancedGeneratorWithCoalAndAnEmptyBucketOnlyTheBucketComesOut(
                        helper, NeoForgeItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register("apipeputscoalintobothgeneratorsthrougheachsideandtakesnoneout", () -> helper ->
                GeneratorGameTests.aPipePutsCoalIntoBothGeneratorsThroughEachSideAndTakesNoneOut(
                        helper, NeoForgeItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register("theincubatortakesplantmatterfromapipeandgivesnothingout", () -> helper ->
                MachinePipeGameTests.theIncubatorTakesPlantMatterFromAPipeAndGivesNothingOut(
                        helper, NeoForgeItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register("atransferthatistakenbackchangesnothing", () -> helper ->
                MachinePipeGameTests.aTransferThatIsTakenBackChangesNothing(
                        helper, NeoForgeItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register("achipatankupgradeandtheinputofarunstay", () -> helper ->
                MachinePipeGameTests.aChipATankUpgradeAndTheInputOfARunStay(
                        helper, NeoForgeItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register("themachinesowninputsgoinanditsoutputcomesout", () -> helper ->
                MachinePipeGameTests.theMachinesOwnInputsGoInAndItsOutputComesOut(
                        helper, NeoForgeItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register("processorpipewater",
                () -> NeoForgeProcessorPipeGameTest::checkPipeWater);
        GameTestInit.TEST_FUNCTIONS.register("sequencerpipewater",
                () -> NeoForgeSequencerPipeGameTest::checkPipeWater);
        GameTestInit.TEST_FUNCTIONS.register("everymixinisapplied",
                () -> NeoForgeMixinAuditGameTest::everyMixinIsApplied);
        PowerTestInit.loadClass();
        PowerNetworkManager.installHooks();
        MachineNetworks.setLookup(
                (level, master) -> PowerNetworkManager.get(level).machinesLinkedTo(level, master));
        VehicleInit.loadClass();
        VehicleTestInit.testBreakEvent(NeoForgeBreakEvent::listen);
        VehicleTestInit.loadClass();
        VehicleHooks.install();
        SequencerMenu.setColourButtons(SequencerColourButtons::press);
        SequencerMenu.setViewSender(EditViews::send);
        UpdateEditInfoPacket.setServerAnswer(EditAnswers::edit);
        SaveColourPresetPacket.setServerAnswer(EditAnswers::preset);
        SensorTypesInit.init();
        FeatureEnabledCondition.register(modBus);
        var defaults = FMLPaths.GAMEDIR.get().resolve(FMLConfig.defaultConfigPath());
        ConfigFiles.migrateCommonAndServer(FMLPaths.CONFIGDIR.get(), defaults);
        if (FMLEnvironment.getDist().isClient()) {
            ConfigFiles.migrateClient(FMLPaths.CONFIGDIR.get(), defaults);
        }
        container.registerConfig(ModConfig.Type.COMMON, NublarConfig.COMMON_SPEC,
                NublarConfig.COMMON_FILE);
        container.registerConfig(ModConfig.Type.SERVER, NublarConfig.SERVER_SPEC,
                NublarConfig.SERVER_FILE);
        container.registerConfig(ModConfig.Type.CLIENT, NublarConfig.CLIENT_SPEC,
                NublarConfig.CLIENT_FILE);
        ColourConfigCheck.listen();
        // After the check above, which can load the species again: the log reads the last load.
        RuleReloads.onChange(NamedVariantLog::log);
        modBus.addListener(ModConfigEvent.Loading.class, event -> countRules(event.getConfig()));
        modBus.addListener(ModConfigEvent.Reloading.class, event -> countRules(event.getConfig()));
        modBus.addListener(RegisterEvent.class, ProjectNublarNeoForge::addIdAliases);
        modBus.addListener(RegisterCapabilitiesEvent.class, MachineItemLookup::register);
        modBus.addListener(GatherDataEvent.Client.class, ProjectNublarNeoForge::gatherData);
        net.dumbcode.projectnublar.syringe.SyringeDrawRules.install();
    }

    /**
     * Wakes machines once per load or reload of the server or common file. Only the server
     * file holds species settings. Log invalid values there before the listeners run.
     */
    private static void countRules(ModConfig config) {
        if (config.getSpec() == NublarConfig.SERVER_SPEC) {
            NublarConfig.species().logWrongValues();
        } else if (config.getSpec() != NublarConfig.COMMON_SPEC) {
            return;
        }
        RuleReloads.changed();
    }

    /**
     * Adds the {@link IdAliases} to the block registry and to the item registry. It runs in the
     * registry event, as NeoForge's own deferred register adds its aliases: the mod constructors
     * run on several threads, and a registry's alias map is not thread-safe.
     */
    private static void addIdAliases(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.BLOCK)
                || event.getRegistryKey().equals(Registries.ITEM)) {
            IdAliases.BLOCKS_AND_ITEMS.forEach(event.getRegistry()::addAlias);
        }
    }

    /**
     * Adds every data provider, the client ones (models, language, sounds) and the data ones
     * (recipes, loot tables, advancements, tags, world gen, gene data, GameTest instances and
     * environments).
     *
     * <p>There is no {@link GatherDataEvent.Server} listener: the mod's one data run ({@code data}
     * in {@code neoforge/build.gradle}, a {@code clientData()} run with {@code --all}) posts only
     * {@link GatherDataEvent.Client} (NeoForge's patched {@code net.minecraft.client.data.Main} hands
     * {@code GatherDataEvent.Client::new} to {@code DatagenModLoader}; only the {@code serverData()}
     * main posts {@code Server}). NeoForge registers its own data providers on {@code Client} the
     * same way ({@code ClientNeoForgeMod.onGatherData}: "a single clientData run").
     *
     * <p>The providers are named only inside this body, so a dedicated server never loads them.
     */
    private static void gatherData(GatherDataEvent.Client event) {
        event.createProvider(ModRecipeProvider.Runner::new);
        event.createProvider(ModLootTableProvider::new);
        event.createProvider(ModAdvancements::provider);
        event.createProvider(ModSoundProvider::new);
        event.createProvider(ModWorldGenProvider::new);
        event.createProvider(ModTagProvider.BlockTag::new);
        event.createProvider(ModTagProvider.BiomeTag::new);
        event.createProvider(ModTagProvider.ItemTag::new);
        event.createProvider(ModTagProvider.EntityTypeTag::new);
        event.createProvider(ModTagProvider.DamageTypeTag::new);
        event.createProvider(ModModelProvider::new);
        event.createProvider(ModFossilOverlayProvider::new);
        event.createProvider(ModLangProvider::new);
        event.createProvider(GeneDataProvider::new);
        event.createProvider(AnimalCardProvider::new);
        event.createProvider(ModGameTestProvider::new);
    }
}
