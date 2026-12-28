package net.dumbcode.projectnublar;

import dev.architectury.registry.client.particle.ParticleProviderRegistry;
import fuzs.forgeconfigapiport.fabric.api.v5.ConfigRegistry;
import fuzs.forgeconfigapiport.fabric.api.v5.client.ConfigScreenFactoryRegistry;
import fuzs.forgeconfigapiport.fabric.impl.config.ForgeConfigApiPortConfig;
import java.util.List;
import java.util.function.Function;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard;
import net.dumbcode.projectnublar.api.dinosaur.GrowthClock;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.client.ClientRegistrationHolder;
import net.dumbcode.projectnublar.client.CommonClientClass;
import net.dumbcode.projectnublar.client.FossilTintSource;
import net.dumbcode.projectnublar.client.ghost.MachineGhost;
import net.dumbcode.projectnublar.client.ghost.MachineGhostLayer;
import net.dumbcode.projectnublar.client.incubator.IncubatorRenderer;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreen;
import net.dumbcode.projectnublar.client.machine.HoverBoxOverlay;
import net.dumbcode.projectnublar.client.machine.AdvancedGeneratorRenderer;
import net.dumbcode.projectnublar.client.machine.MachineClientHooks;
import net.dumbcode.projectnublar.client.machine.MachineDyeTint;
import net.dumbcode.projectnublar.client.machine.MachineKeys;
import net.dumbcode.projectnublar.client.machine.WorkLoops;
import net.dumbcode.projectnublar.client.model.FossilTextureProperty;
import net.dumbcode.projectnublar.client.model.SkinReload;
import net.dumbcode.projectnublar.client.model.SyringeDonorProperty;
import net.dumbcode.projectnublar.client.model.TestTubeOverlayProperty;
import net.dumbcode.projectnublar.client.particle.DustPuffParticle;
import net.dumbcode.projectnublar.client.particle.EggShellBitParticle;
import net.dumbcode.projectnublar.client.printer.EggPrinterRenderer;
import net.dumbcode.projectnublar.client.printer.EggPrinterScreen;
import net.dumbcode.projectnublar.client.processor.ProcessorRenderer;
import net.dumbcode.projectnublar.client.processor.ProcessorScreen;
import net.dumbcode.projectnublar.client.recipe.ClientRecipeStore;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderer;
import net.dumbcode.projectnublar.client.sequencer.SequencerRenderer;
import net.dumbcode.projectnublar.client.sequencer.screen.EditView;
import net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen;
import net.dumbcode.projectnublar.client.vehicle.VehicleClientInit;
import net.dumbcode.projectnublar.client.vehicle.VehicleHud;
import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.config.ConfigFiles;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.NublarFeatures;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.gametest.machine.TestMachineInit;
import net.dumbcode.projectnublar.gametest.machine.client.TestMachineRenderer;
import net.dumbcode.projectnublar.gametest.machine.client.TestMachineScreen;
import net.dumbcode.projectnublar.machine.rule.MachineDyeCache;
import net.dumbcode.projectnublar.network.NublarPayloads;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.FossilBlocks;
import net.dumbcode.projectnublar.registry.MenuTypeInit;
import net.dumbcode.projectnublar.registry.ParticleInit;
import net.dumbcode.projectnublar.registry.RecipeInit;
import net.dumbcode.projectnublar.time.ClientClock;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.recipe.v1.sync.ClientRecipeSynchronizedEvent;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.recipe.v1.sync.SynchronizedRecipes;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperties;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;

/**
 * The {@code client} entry point in {@code fabric.mod.json}. Fabric runs it on the physical
 * client after {@code ProjectNublarFabric}. It registers the dust puff provider through
 * Architectury at client startup, alongside the entity and block entity renderers.
 *
 * <p>It also registers screens, colour layers, gene widgets, block tints, item model properties,
 * HUD and key bindings, recipe and payload receivers, the reload listener of the dinosaur skins,
 * and the disconnect hook that clears server data, the growth clock, cached dye colours and the
 * dinosaur skins.
 */
public class ProjectNublarClientFabric implements ClientModInitializer {

    /** Creates the entry point; Fabric Loader calls it before {@link #onInitializeClient()}. */
    public ProjectNublarClientFabric() {
    }

    /**
     * Registers the client side. The menu screens wait for {@code CLIENT_STARTED}, the moment
     * NeoForge registers them too (its first client tick).
     *
     * <p>The client config file is registered here, not in {@code ProjectNublarFabric}: Forge
     * Config API Port opens a client file as soon as it is registered, so a dedicated server
     * would write one.
     */
    @Override
    public void onInitializeClient() {
        ClientRegistrationHolder.registerEntityRenderers();
        ClientRegistrationHolder.registerBlockEntityRenderers();
        VehicleClientInit.registerRenderers();
        ParticleProviderRegistry.register(ParticleInit.DUST_PUFF, DustPuffParticle.Provider::new);
        ParticleProviderRegistry.register(
                ParticleInit.EGG_SHELL_BIT, sprites -> new EggShellBitParticle.Provider());
        VehicleClientInit.registerParticles(ProjectNublarClientFabric::registerSpriteParticle);
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> ClientRegistrationHolder.menuScreens());
        CommonClientClass.initClient();
        registerFossilTint();
        registerMachineTints();
        PictureInPictureRendererRegistry.register(
                context -> new GuiEntityGroupRenderer(context.minecraft().getEntityRenderDispatcher()));
        registerSelectItemModelProperties();
        ClientRecipeSynchronizedEvent.EVENT.register((client, recipes) -> storeRecipes(recipes));
        NublarPayloads.CLIENTBOUND.forEach(ProjectNublarClientFabric::registerClientReceiver);
        NublarPayloads.setColourTrialListener(SequencerScreen::acceptColourTrial);
        NublarPayloads.setEditListeners(EditView::answer, EditView::accept);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> forgetServerData());
        ResourceLoader.get(PackType.CLIENT_RESOURCES)
                .registerReloadListener(SkinReload.ID, SkinReload.listener());
        ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register(
                (client, level) -> SkinReload.levelLeft());
        MachineClientHooks.register();
        ConfigFiles.migrateClient(FabricLoader.getInstance().getConfigDir(),
                ForgeConfigApiPortConfig.getDefaultConfigsDirectory());
        VehicleClientInit.init();
        ConfigRegistry.INSTANCE.register(Constants.MODID, ModConfig.Type.CLIENT,
                NublarConfig.CLIENT_SPEC, NublarConfig.CLIENT_FILE);
        // Forge Config API Port hands this screen to Mod Menu when a player has that mod.
        ConfigScreenFactoryRegistry.INSTANCE.register(Constants.MODID, ConfigurationScreen::new);
        BlockEntityRenderers.register(BlockInit.PROCESSOR_MACHINE.masterType().get(),
                ProcessorRenderer::new);
        BlockEntityRenderers.register(BlockInit.EGG_PRINTER.masterType().get(),
                EggPrinterRenderer::new);
        BlockEntityRenderers.register(BlockInit.INCUBATOR.masterType().get(),
                IncubatorRenderer::new);
        if (TestCode.PRESENT) {
            BlockEntityRenderers.register(TestMachineInit.MACHINE.masterType().get(),
                    TestMachineRenderer::new);
        }
        BlockEntityRenderers.register(BlockInit.SEQUENCER.masterType().get(),
                SequencerRenderer::new);
        BlockEntityRenderers.register(BlockInit.ADVANCED_GENERATOR_BLOCK_ENTITY.get(),
                AdvancedGeneratorRenderer::new);
        ClientLifecycleEvents.CLIENT_STARTED.register(
                client -> {
                    if (TestCode.PRESENT) {
                        MenuScreens.register(TestMachineInit.MENU.get(), TestMachineScreen::new);
                    }
                    MenuScreens.register(MenuTypeInit.PROCESSOR.get(), ProcessorScreen::new);
                    MenuScreens.register(MenuTypeInit.EGG_PRINTER.get(), EggPrinterScreen::new);
                    MenuScreens.register(MenuTypeInit.INCUBATOR.get(), IncubatorScreen::new);
                });
        // The Sequencer screen's package is one that no common class names (no package cycle).
        ClientLifecycleEvents.CLIENT_STARTED.register(
                client -> MenuScreens.register(MenuTypeInit.SEQUENCER.get(), SequencerScreen::new));
        HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR,
                HoverBoxOverlay.LAYER_ID, HoverBoxOverlay::extract);
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,
                VehicleHud.LAYER_ID, VehicleHud::extract);
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            ClientClock.clientTick(minecraft.level, minecraft.isPaused());
            HoverBoxOverlay.clientTick(minecraft);
            MachineGhost.tick(minecraft);
            WorkLoops.clientTick(minecraft);
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(context ->
                MachineGhostLayer.submit(
                        context.poseStack(),
                        context.submitNodeCollector(),
                        context.levelState().cameraRenderState));
        // The controls screen lists only registered categories; the record that vanilla registers
        // equals MachineKeys.CATEGORY, which the key holds.
        KeyMapping.Category.register(MachineKeys.CATEGORY.id());
        KeyMappingHelper.registerKeyMapping(MachineKeys.TOGGLE_STATUS_DISPLAY);
        ClientTickEvents.END_CLIENT_TICK.register(client -> MachineKeys.clientTick());
        KeyMapping.Category.register(VehicleKeys.CATEGORY.id());
        VehicleKeys.ALL.forEach(KeyMappingHelper::registerKeyMapping);
        ClientTickEvents.END_CLIENT_TICK.register(client -> VehicleClientInit.clientTick());
    }

    /** Registers one particle that draws sprites, through Architectury at client startup. */
    private static <T extends ParticleOptions> void registerSpriteParticle(
            ParticleType<T> type, Function<SpriteSet, ParticleProvider<T>> provider) {
        ParticleProviderRegistry.register(type, sprites -> provider.apply(sprites));
    }

    /**
     * Registers the receiver of one clientbound payload, whose type {@code ProjectNublarFabric}
     * registered. Fabric API calls it on the client thread.
     */
    private static <T extends CustomPacketPayload> void registerClientReceiver(
            NublarPayloads.ClientboundEntry<T> entry) {
        ClientPlayNetworking.registerGlobalReceiver(entry.type(),
                (payload, context) -> entry.handler().accept(payload));
    }

    /**
     * Forgets what the server sent when the client leaves it: the recipes, the breeding switch, the
     * species projection, the animal cards, the gene data and the growth clock's skipped ticks, so
     * the next world loads with its own values.
     * It also clears the machines' dye colours ({@link MachineDyeCache#clear}) and the dinosaur
     * skins ({@link SkinReload#serverLeft}). Fabric API can call it on a network thread.
     */
    private static void forgetServerData() {
        ClientRecipeStore.clear();
        NublarFeatures.clearServerValue();
        SpeciesRegistry.clearProjections();
        AnimalCard.clearSynced();
        GeneTable.clearSynced();
        GrowthClock.clearSynced();
        MachineDyeCache.client().clear();
        SkinReload.serverLeft();
    }

    /**
     * Stores the synced recipes of each type in {@link RecipeInit#SYNCED_TYPES}, then logs the
     * number of types at debug level. Fabric API sends only the recipes of the serializers that
     * {@code ProjectNublarFabric} registered for sync, and fires this on the client thread.
     */
    private static void storeRecipes(SynchronizedRecipes recipes) {
        RecipeInit.SYNCED_TYPES.forEach(type -> store(recipes, type.get()));
        Constants.LOG.debug("recipes received: {} types", RecipeInit.SYNCED_TYPES.size());
    }

    /**
     * Stores the synced recipes of one type. {@code getAllOfType} needs the exact recipe type, so
     * the wildcard type is cast; Fabric API files each recipe under its own type.
     */
    @SuppressWarnings("unchecked")
    private static <I extends RecipeInput, T extends Recipe<I>> void store(SynchronizedRecipes recipes, RecipeType<?> type) {
        RecipeType<T> typed = (RecipeType<T>) type;
        ClientRecipeStore.put(typed, List.copyOf(recipes.getAllOfType(typed)));
    }

    /**
     * Registers the {@code select} properties that {@code items/fossil.json} and
     * {@code items/test_tube.json} name: they pick the texture of each fossil and test tube stack.
     * Fabric API has no registry for them; its transitive access widener makes the vanilla
     * {@code ID_MAPPER} public, the same map that NeoForge's registration event fills. This runs
     * before the first resource load, so the item definitions find both properties.
     */
    private static void registerSelectItemModelProperties() {
        SelectItemModelProperties.ID_MAPPER.put(FossilTextureProperty.ID, FossilTextureProperty.TYPE);
        SelectItemModelProperties.ID_MAPPER.put(TestTubeOverlayProperty.ID, TestTubeOverlayProperty.TYPE);
        SelectItemModelProperties.ID_MAPPER.put(SyringeDonorProperty.ID, SyringeDonorProperty.TYPE);
    }

    /**
     * Tints the bone faces at index 0 towards the host stone colour. Tint strength varies
     * with the ore's block position. The tint alpha stays opaque to preserve the overlay opacity.
     */
    private static void registerFossilTint() {
        List<BlockTintSource> tints = List.of(new FossilTintSource());
        FossilBlocks.fossilOres().forEach(block -> BlockColorRegistry.register(tints, block));
    }

    /** Registers the paint of the Basic Generator's dyed frame. */
    private static void registerMachineTints() {
        BlockColorRegistry.register(List.of(MachineDyeTint.body(MachineDyeCache.client())),
                BlockInit.BASIC_GENERATOR.get());
    }
}
