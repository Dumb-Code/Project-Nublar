package net.dumbcode.projectnublar;

import fuzs.forgeconfigapiport.fabric.api.v5.ConfigRegistry;
import fuzs.forgeconfigapiport.fabric.api.v5.ModConfigEvents;
import fuzs.forgeconfigapiport.fabric.impl.config.ForgeConfigApiPortConfig;
import fuzs.forgeconfigapiport.fabric.impl.handler.ServerLifecycleHandler;
import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.GrowthClock;
import net.dumbcode.projectnublar.block.api.fence.WireSpoolRepair;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.condition.FeatureEnabledCondition;
import net.dumbcode.projectnublar.config.ConfigFiles;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.data.AnimalCardReloadListener;
import net.dumbcode.projectnublar.data.ColourConfigCheck;
import net.dumbcode.projectnublar.data.GeneDataReloadListener;
import net.dumbcode.projectnublar.data.ReloadHooks;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.data.WeightClassReloadListener;
import net.dumbcode.projectnublar.energy.TeamRebornEnergySwitch;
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
import net.dumbcode.projectnublar.item.pouch.FossilPouchItem;
import net.dumbcode.projectnublar.machine.MachineNetworks;
import net.dumbcode.projectnublar.machine.MachineTurbo;
import net.dumbcode.projectnublar.machine.command.MachineCommand;
import net.dumbcode.projectnublar.network.NublarPayloads;
import net.dumbcode.projectnublar.network.c2s.SaveColourPresetPacket;
import net.dumbcode.projectnublar.network.c2s.UpdateEditInfoPacket;
import net.dumbcode.projectnublar.network.colour.EditAnswers;
import net.dumbcode.projectnublar.network.colour.EditViews;
import net.dumbcode.projectnublar.network.colour.SequencerColourButtons;
import net.dumbcode.projectnublar.network.s2c.GrowthClockPayload;
import net.dumbcode.projectnublar.network.s2c.SpeciesSyncPayload;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.IdAliases;
import net.dumbcode.projectnublar.registry.SensorTypesInit;
import net.dumbcode.projectnublar.util.DebugFlags;
import net.dumbcode.projectnublar.world.ChunkLoads;
import net.dumbcode.projectnublar.world.LevelWork;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.PackType;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.fml.config.ModConfig;

/**
 * The Fabric main entry point (the {@code main} entrypoint in {@code fabric.mod.json}). It runs on
 * both sides and registers what NeoForge registers through its events: the config files, the
 * data-load condition type, entity attributes, the fossil veins, the payloads, the species,
 * animal card and gene data sync, the wire-spool repair and the power network tick, the
 * Sequencer's view and answer hooks and the count of the server file's loads, the growth clock's
 * tick and join sync, the hook of each server data load, the reset of the weight classes at each
 * server stop, the vehicles with their packets and the join, leave and damage hooks of their
 * riders, the work queue of each server level, the path budget of the GameTest server and its
 * chunk load hook, plus the Fabric-only Team Reborn Energy switch. The client entry point is
 * {@code ProjectNublarClientFabric}.
 */
public class ProjectNublarFabric implements ModInitializer {

    /**
     * The three fossil forms and amber ore from the generated placed-feature registry.
     * NeoForge adds the same four entries through its biome modifiers.
     */
    private static final List<String> FOSSIL_VEINS = List.of(
            "single_ore_placed",
            "small_cluster_placed",
            "skeleton_cluster_placed",
            "amber_ore_placed");

    /** Creates the entry point; Fabric Loader calls it before {@link #onInitialize()}. */
    public ProjectNublarFabric() {
    }

    @Override
    public void onInitialize() {
        ProjectNublar.init();
        // After the blocks and items, because Fabric API warns about an alias of an unknown id.
        IdAliases.BLOCKS_AND_ITEMS.forEach((oldId, newId) -> {
            BuiltInRegistries.BLOCK.addAlias(oldId, newId);
            BuiltInRegistries.ITEM.addAlias(oldId, newId);
        });
        // The GameTests of the gene data sync; only the loader entry points name them.
        GeneTestInit.loadClass();
        // The Sequencer's pipe GameTest, with this loader's item transfer API.
        GameTestInit.TEST_FUNCTIONS.register(SequencerPipeGameTests.TEST_ID, () -> helper ->
                SequencerPipeGameTests.aPipeThatOnlyTestsChangesNothing(
                        helper, FabricItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(IncubatorRunGameTests.PIPE_TEST_ID, () -> helper ->
                IncubatorRunGameTests.aPipeThatOnlyTestsPlantMatterChangesNothingInTheIncubator(
                        helper, FabricItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(IncubatorRunGameTests.PIPE_REFUSAL_ID, () -> helper ->
                IncubatorRunGameTests.aPipePutsNoEggAndNoUpgradeIntoTheIncubator(
                        helper, FabricItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(IncubatorRunGameTests.PIPE_EXTRACT_ID, () -> helper ->
                IncubatorRunGameTests.aPipeTakesNothingOutOfTheIncubator(
                        helper, FabricItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register(FeatureConditionGameTests.WRONG_NAME, () -> helper ->
                FeatureConditionGameTests.aRecipeWithBredingGivesOneLineWithTheRecipeAndTheName(
                        helper, new FabricConditionProbe()));
        GameTestInit.TEST_FUNCTIONS.register(FeatureConditionGameTests.SWITCHED_OFF, () -> helper ->
                FeatureConditionGameTests.aRecipeWithBreedingSwitchedOffIsNotThereAndGivesNoLine(
                        helper, new FabricConditionProbe()));
        GameTestInit.TEST_FUNCTIONS.register("abridgethatisoffgivesnothingatasocket",
                () -> FabricAdvancedGeneratorBridgeGameTest ::aBridgeThatIsOffGivesNothingAtASocket);
        GameTestInit.TEST_FUNCTIONS.register("atransferthatistakenbackafterthecorewasreplacedlosesnoenergyandfillsnootherbuffer",
                () -> FabricAdvancedGeneratorBridgeGameTest ::aTransferThatIsTakenBackAfterTheCoreWasReplacedLosesNoEnergyAndFillsNoOtherBuffer);
        GameTestInit.TEST_FUNCTIONS.register("atransferthatistakenbacklosesnoenergy",
                () -> FabricAdvancedGeneratorBridgeGameTest ::aTransferThatIsTakenBackLosesNoEnergy);
        GameTestInit.TEST_FUNCTIONS.register("ananswerkeptatasocketfollowsaremovedandareplacedcore",
                () -> FabricAdvancedGeneratorBridgeGameTest ::anAnswerKeptAtASocketFollowsARemovedAndAReplacedCore);
        GameTestInit.TEST_FUNCTIONS.register("ananswerkeptbeforethelastpartgivesenergyafterit",
                () -> FabricAdvancedGeneratorBridgeGameTest ::anAnswerKeptBeforeTheLastPartGivesEnergyAfterIt);
        GameTestInit.TEST_FUNCTIONS.register("aquestionwithnosidegivesnothingateachofthe16cells",
                () -> FabricAdvancedGeneratorBridgeGameTest ::aQuestionWithNoSideGivesNothingAtEachOfThe16Cells);
        GameTestInit.TEST_FUNCTIONS.register("asocketgivesenergyandnootherofthe40facesdoes",
                () -> FabricAdvancedGeneratorBridgeGameTest ::aSocketGivesEnergyAndNoOtherOfThe40FacesDoes);
        GameTestInit.TEST_FUNCTIONS.register("apipeputsfuelinateachofthe40outsideplaces", () -> helper ->
                AdvancedGeneratorBlockGameTests.aPipePutsFuelInAtEachOfThe40OutsidePlaces(
                        helper, FabricItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register("anupdatekeepsownersettingsthroughtwoloads",
                () -> FabricConfigMigrationGameTest::anUpdateKeepsOwnerSettingsThroughTwoLoads);
        GameTestInit.TEST_FUNCTIONS.register("areloadwithnochangestartsnothingandcostsonecheck",
                () -> FabricConfigReloadGameTest::aReloadWithNoChangeStartsNothingAndCostsOneCheck);
        GameTestInit.TEST_FUNCTIONS.register("aprinterthatwaitsforbonemealstartswhenthecommonfilelowerstheneed",
                () -> FabricConfigReloadGameTest::aPrinterThatWaitsForBoneMealStartsWhenTheCommonFileLowersTheNeed);
        GameTestInit.TEST_FUNCTIONS.register("aprocessorthatwaitsfor250mbstartswhentheneedgoesdownto200",
                () -> FabricConfigReloadGameTest::aProcessorThatWaitsFor250MbStartsWhenTheNeedGoesDownTo200);
        GameTestInit.TEST_FUNCTIONS.register("apipewithnosidefollowsthesamerule", () -> helper ->
                GeneratorGameTests.aPipeWithNoSideFollowsTheSameRule(
                        helper, FabricItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register("fromaadvancedgeneratorwithcoalandanemptybucketonlythebucketcomesout", () -> helper ->
                GeneratorGameTests.fromAAdvancedGeneratorWithCoalAndAnEmptyBucketOnlyTheBucketComesOut(
                        helper, FabricItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register("apipeputscoalintobothgeneratorsthrougheachsideandtakesnoneout", () -> helper ->
                GeneratorGameTests.aPipePutsCoalIntoBothGeneratorsThroughEachSideAndTakesNoneOut(
                        helper, FabricItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register("theincubatortakesplantmatterfromapipeandgivesnothingout", () -> helper ->
                MachinePipeGameTests.theIncubatorTakesPlantMatterFromAPipeAndGivesNothingOut(
                        helper, FabricItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register("atransferthatistakenbackchangesnothing", () -> helper ->
                MachinePipeGameTests.aTransferThatIsTakenBackChangesNothing(
                        helper, FabricItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register("achipatankupgradeandtheinputofarunstay", () -> helper ->
                MachinePipeGameTests.aChipATankUpgradeAndTheInputOfARunStay(
                        helper, FabricItemPipe::move));
        GameTestInit.TEST_FUNCTIONS.register("themachinesowninputsgoinanditsoutputcomesout", () -> helper ->
                MachinePipeGameTests.theMachinesOwnInputsGoInAndItsOutputComesOut(
                        helper, FabricItemPipe::move));
        MachineFluidStorage.register();
        MachineItemLookup.register();
        GameTestInit.TEST_FUNCTIONS.register("processorpipewater",
                () -> FabricProcessorPipeGameTest::checkPipeWater);
        GameTestInit.TEST_FUNCTIONS.register("sequencerpipewater",
                () -> FabricSequencerPipeGameTest::checkPipeWater);
        GameTestInit.TEST_FUNCTIONS.register("everymixinisapplied",
                () -> FabricMixinAuditGameTest::everyMixinIsApplied);
        // Lab power's GameTest blocks and functions, the power network hooks and the machines' tab
        // lookup; only the loader entry points name these, so no common block or machine class
        // depends on them.
        PowerTestInit.loadClass();
        PowerNetworkManager.installHooks();
        MachineNetworks.setLookup(
                (level, master) -> PowerNetworkManager.get(level).machinesLinkedTo(level, master));
        // The vehicles and their GameTests; only the loader entry points name these packages.
        VehicleInit.loadClass();
        VehicleTestInit.testBreakEvent(FabricBreakEvent::listen);
        VehicleTestInit.loadClass();
        VehicleHooks.install();
        SequencerMenu.setColourButtons(SequencerColourButtons::press);
        SequencerMenu.setViewSender(EditViews::send);
        UpdateEditInfoPacket.setServerAnswer(EditAnswers::edit);
        SaveColourPresetPacket.setServerAnswer(EditAnswers::preset);
        SensorTypesInit.init();
        // Before the config: Forge Config API Port fires the loading event of the common file
        // inside register. It loads the server file later, when a server starts.
        TeamRebornEnergySwitch.init();
        ColourConfigCheck.listen();
        // After the check above, which can load the species again: the log reads the last load.
        RuleReloads.onChange(NamedVariantLog::log);
        // Each load and reload of the server file counts as a reload of the Sequencer's rules.
        ModConfigEvents.loading(Constants.MODID).register(ProjectNublarFabric::countRules);
        ModConfigEvents.reloading(Constants.MODID).register(ProjectNublarFabric::countRules);
        ConfigFiles.migrateCommonAndServer(FabricLoader.getInstance().getConfigDir(),
                ForgeConfigApiPortConfig.getDefaultConfigsDirectory());
        var migrateSettings = Constants.modLoc("migrate_settings");
        ServerLifecycleEvents.SERVER_STARTING.addPhaseOrdering(migrateSettings,
                ServerLifecycleHandler.BEFORE_PHASE);
        ServerLifecycleEvents.SERVER_STARTING.register(migrateSettings,
                server -> ConfigFiles.migrateWorld(server.getWorldPath(LevelResource.ROOT)));
        ConfigRegistry.INSTANCE.register(Constants.MODID, ModConfig.Type.COMMON,
                NublarConfig.COMMON_SPEC, NublarConfig.COMMON_FILE);
        ConfigRegistry.INSTANCE.register(Constants.MODID, ModConfig.Type.SERVER,
                NublarConfig.SERVER_SPEC, NublarConfig.SERVER_FILE);
        FeatureEnabledCondition.register();
        EntityInit.attributeSuppliers.forEach(
                p -> FabricDefaultAttributeRegistry.register(p.entityTypeSupplier().get(), p.factory().get().build()));
        FOSSIL_VEINS.forEach(vein -> BiomeModifications.addFeature(BiomeSelectors.tag(BiomeTags.IS_OVERWORLD),
                GenerationStep.Decoration.UNDERGROUND_ORES, ResourceKey.create(Registries.PLACED_FEATURE, Constants.modLoc(vein))));
        NublarPayloads.SERVERBOUND.forEach(ProjectNublarFabric::registerServerbound);
        NublarPayloads.CLIENTBOUND.forEach(ProjectNublarFabric::registerClientbound);
        // Fires on the server thread for a joining player and, after /reload, once per player.
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> {
            for (SpeciesSyncPayload payload : SpeciesRegistry.syncPayloads()) {
                Services.NETWORK.sendToPlayer(player, payload);
            }
            Services.NETWORK.sendToPlayer(player, AnimalCardReloadListener.syncPayload());
            Services.NETWORK.sendToPlayer(player, GeneDataReloadListener.syncPayload());
            if (joined) {
                Services.NETWORK.sendToPlayer(player, new GrowthClockPayload(
                        GrowthClock.get(player.level().getServer()).skippedTicks()));
            }
        });
        // Fires after the first data load of a server too, and once more for each /reload.
        CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> {
            if (!client) {
                ReloadHooks.afterDataLoad(registries);
            }
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) ->
                WireSpoolRepair.tryRepair(level, player, hand, hit.getBlockPos(), hit.getDirection(), player.getItemInHand(hand))
                        // FAIL stops the click and, like NeoForge's cancelled event (PASS), consumes nothing and swings nothing.
                        ? InteractionResult.FAIL
                        : InteractionResult.PASS);
        ResourceLoader.get(PackType.SERVER_DATA).addListenerOrdering(
                Constants.modLoc("fossil_sets"), Constants.modLoc("species"));
        ResourceLoader.get(PackType.SERVER_DATA).addListenerOrdering(
                Constants.modLoc("weight_classes"), Constants.modLoc("species"));
        UseBlockCallback.EVENT.register((player, level, hand, hit) ->
                FossilPouchItem.tryEmptyInto(level, player, hand, hit.getBlockPos())
                        ? InteractionResult.SUCCESS : InteractionResult.PASS);
        // LEAVE fires before the player is saved, so the vehicle that he rides stays in the park.
        ServerPlayerEvents.JOIN.register(VehicleHooks::onJoin);
        ServerPlayerEvents.LEAVE.register(VehicleHooks::onLeave);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(
                (victim, source, amount) -> VehicleHooks.allowDamage(victim, source));
        // The machine framework's tester commands, and turbo off at each server start.
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                MachineCommand.register(dispatcher));
        ServerLifecycleEvents.SERVER_STARTING.register(server -> MachineTurbo.set(false));
        // The path budget of the GameTest server; it does nothing on any other server.
        ServerLifecycleEvents.SERVER_STARTED.register(GameTestInit::onServerStarted);
        // A GameTest can listen to the chunk loads; in play nobody does.
        ServerChunkEvents.CHUNK_LOAD.register(
                (level, chunk, isNew) -> ChunkLoads.loaded(level, chunk.getPos()));
        ServerLifecycleEvents.SERVER_STARTING.register(ProjectNublarFabric::calmGameTestWorld);
        // At the stop, not at a start: the next world's data load runs before its server starts.
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> WeightClassReloadListener.forget());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> DebugFlags.forgetServer());
        // The power network manager of each server level runs at the end of the level's tick.
        ServerTickEvents.END_LEVEL_TICK.register(level -> PowerNetworkManager.get(level).tick(level));
        // The growth clock looks at the overworld's day time only; it skips the other levels.
        ServerTickEvents.END_LEVEL_TICK.register(
                level -> GrowthClock.get(level.getServer()).tick(level));
        // Each tick some units of the work queue; at the stop, before the last save, all of them.
        ServerTickEvents.END_LEVEL_TICK.register(LevelWork::endLevelTick);
        ServerLifecycleEvents.SERVER_STOPPING.register(LevelWork::finishAll);
        net.dumbcode.projectnublar.syringe.SyringeDrawRules.install();
    }

    /**
     * Turns natural spawns and the change of weather off in the world of the GameTests, as NeoForge
     * does in its own {@code GameTestServer}. Else a monster of the night can walk into a test.
     */
    private static void calmGameTestWorld(MinecraftServer server) {
        if (server instanceof GameTestServer) {
            server.getGameRules().set(GameRules.SPAWN_MOBS, false, null);
            server.getGameRules().set(GameRules.ADVANCE_WEATHER, false, null);
        }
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
     * Registers one serverbound payload type and its receiver. The handler runs on the server
     * thread with the sending player.
     */
    private static <T extends CustomPacketPayload> void registerServerbound(NublarPayloads.Entry<T> entry) {
        PayloadTypeRegistry.serverboundPlay().register(entry.type(), entry.codec());
        ServerPlayNetworking.registerGlobalReceiver(entry.type(), (payload, context) ->
                context.server().execute(() -> entry.handler().accept(payload, context.player())));
    }

    /**
     * Registers one clientbound payload type. Its receiver is client-only, so
     * {@code ProjectNublarClientFabric} registers that.
     */
    private static <T extends CustomPacketPayload> void registerClientbound(
            NublarPayloads.ClientboundEntry<T> entry) {
        PayloadTypeRegistry.clientboundPlay().register(entry.type(), entry.codec());
    }
}
