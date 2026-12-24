package net.dumbcode.projectnublar.client;

import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.incubator.IncubatorRenderer;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreen;
import net.dumbcode.projectnublar.client.machine.HoverBoxOverlay;
import net.dumbcode.projectnublar.client.machine.LargeGeneratorRenderer;
import net.dumbcode.projectnublar.client.machine.MachineClientHooks;
import net.dumbcode.projectnublar.client.machine.MachineDyeTint;
import net.dumbcode.projectnublar.client.machine.MachineKeys;
import net.dumbcode.projectnublar.client.model.FossilTextureProperty;
import net.dumbcode.projectnublar.client.model.SkinReload;
import net.dumbcode.projectnublar.client.model.SyringeDonorProperty;
import net.dumbcode.projectnublar.client.model.TestTubeOverlayProperty;
import net.dumbcode.projectnublar.client.particle.DustPuffParticle;
import net.dumbcode.projectnublar.client.printer.EggPrinterRenderer;
import net.dumbcode.projectnublar.client.printer.EggPrinterScreen;
import net.dumbcode.projectnublar.client.processor.ProcessorRenderer;
import net.dumbcode.projectnublar.client.processor.ProcessorScreen;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderState;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderer;
import net.dumbcode.projectnublar.client.sequencer.SequencerRenderer;
import net.dumbcode.projectnublar.client.sequencer.screen.EditView;
import net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen;
import net.dumbcode.projectnublar.gametest.machine.TestMachineInit;
import net.dumbcode.projectnublar.gametest.machine.client.TestMachineRenderer;
import net.dumbcode.projectnublar.gametest.machine.client.TestMachineScreen;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.rule.MachineDyeCache;
import net.dumbcode.projectnublar.network.NublarPayloads;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.FossilBlocks;
import net.dumbcode.projectnublar.registry.MenuTypeInit;
import net.dumbcode.projectnublar.registry.ParticleInit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterSelectItemModelPropertyEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

/**
 * NeoForge client registrations on the <b>mod bus</b>. FML loads this class only on the physical
 * client. It registers renderers, particle providers, menu screens, block tints, item model
 * properties, GUI layers, key mappings, clientbound payload handlers and the reload listener of
 * the dinosaur skins.
 *
 * <p>Client game-bus events belong in {@link NeoForgeClientGameEvents}.
 */
@EventBusSubscriber(modid = Constants.MODID, value = Dist.CLIENT)
public final class NeoForgeClientEvents {

    /**
     * Registers the dust puff provider after the particle engine is created and before the first
     * resource reload binds the sprites.
     *
     * @param event the particle provider registration event
     */
    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ParticleInit.DUST_PUFF.get(), DustPuffParticle.Provider::new);
    }

    /**
     * Tints the bone faces at index 0 towards the host stone colour. Tint strength varies
     * with the ore's block position. The tint alpha stays opaque to preserve the overlay opacity.
     *
     * @param event the block tint registration event
     */
    @SubscribeEvent
    public static void registerBlockTints(RegisterColorHandlersEvent.BlockTintSources event) {
        List<BlockTintSource> tints = List.of(new FossilTintSource());
        FossilBlocks.fossilOres().forEach(block -> event.register(tints, block));
    }

    /**
     * Registers the machine dye tints. The Sequencer and Egg Printer darken without power.
     *
     * @param event the block tint registration event
     */
    @SubscribeEvent
    public static void registerMachineTints(RegisterColorHandlersEvent.BlockTintSources event) {
        MachineDyeTint tint = MachineDyeTint.body(
                MachineDyeCache.client(), SequencerRenderer.UNLIT_SHADE, MachineBlock.POWERED);
        event.register(List.of(tint), BlockInit.SEQUENCER.block().get());
        event.register(EggPrinterRenderer.idleTints(MachineDyeCache.client()),
                BlockInit.EGG_PRINTER.block().get());
        event.register(List.of(MachineDyeTint.body(MachineDyeCache.client(), 1.0F, null)),
                BlockInit.BASIC_GENERATOR.get());
    }

    /**
     * Registers the entity and block entity renderers.
     *
     * @param event the renderer registration event
     */
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        ClientRegistrationHolder.registerEntityRenderers();
        ClientRegistrationHolder.registerBlockEntityRenderers();
        event.registerBlockEntityRenderer(BlockInit.PROCESSOR_MACHINE.masterType().get(),
                ProcessorRenderer::new);
        event.registerBlockEntityRenderer(BlockInit.EGG_PRINTER.masterType().get(),
                EggPrinterRenderer::new);
        event.registerBlockEntityRenderer(BlockInit.INCUBATOR.masterType().get(),
                IncubatorRenderer::new);
        event.registerBlockEntityRenderer(TestMachineInit.MACHINE.masterType().get(),
                TestMachineRenderer::new);
        event.registerBlockEntityRenderer(BlockInit.SEQUENCER.masterType().get(),
                SequencerRenderer::new);
        event.registerBlockEntityRenderer(BlockInit.LARGE_GENERATOR_BLOCK_ENTITY.get(),
                LargeGeneratorRenderer::new);
    }

    /**
     * Registers the renderer that draws the Sequencer edit tab's dinosaur and player into one
     * picture (see {@link GuiEntityGroupRenderer}).
     *
     * @param event the picture-in-picture renderer registration event
     */
    @SubscribeEvent
    public static void registerPictureInPictureRenderers(RegisterPictureInPictureRenderersEvent event) {
        event.register(GuiEntityGroupRenderState.class,
                () -> new GuiEntityGroupRenderer(Minecraft.getInstance().getEntityRenderDispatcher()));
    }

    /**
     * Registers the {@code select} properties for fossil textures, test tube overlays and
     * syringe fills. The donor list lives in {@code items/syringe.json}.
     *
     * @param event the select item model property registration event
     */
    @SubscribeEvent
    public static void registerSelectItemModelProperties(RegisterSelectItemModelPropertyEvent event) {
        event.register(FossilTextureProperty.ID, FossilTextureProperty.TYPE);
        event.register(TestTubeOverlayProperty.ID, TestTubeOverlayProperty.TYPE);
        event.register(SyringeDonorProperty.ID, SyringeDonorProperty.TYPE);
    }

    /**
     * Registers the client handler of every {@link NublarPayloads#CLIENTBOUND} payload, whose type
     * {@code NeoForgeModEvents} registered. NeoForge runs each handler on the client thread.
     *
     * @param event the client payload handler registration event
     */
    @SubscribeEvent
    public static void registerPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        NublarPayloads.CLIENTBOUND.forEach(entry -> registerClientHandler(event, entry));
    }

    /**
     * Registers the handler of one payload. A payload that still waits for the client thread when
     * the player leaves would run after the log-out and bring the old server's data back, so the
     * handler skips a payload whose connection is closed. Vanilla's packet queue does the same for
     * a packet, and so Fabric's receivers do; NeoForge queues a payload as a plain task.
     */
    private static <T extends CustomPacketPayload> void registerClientHandler(
            RegisterClientPayloadHandlersEvent event, NublarPayloads.ClientboundEntry<T> entry) {
        event.register(entry.type(), (payload, context) -> {
            if (context.connection().isConnected()) {
                entry.handler().accept(payload);
            }
        });
    }

    /**
     * Queues the menu screens for the first client tick, before any menu can open (Fabric registers
     * them on {@code CLIENT_STARTED}, the same moment), then registers the colour layers and gene
     * widgets. Each dinosaur's model picks its own gender's base texture, so no texture loads here.
     * Last, it queues the machine framework's client hooks and the Sequencer screen's colour try,
     * edit answer and edit view listeners for the client thread. It also gives the mod list
     * NeoForge's config screen, so its Config button opens the three config files.
     *
     * @param event the client setup event
     */
    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        Minecraft.getInstance().execute(ClientRegistrationHolder::menuScreens);
        CommonClientClass.initClient();
        event.getContainer().registerExtensionPoint(
                IConfigScreenFactory.class, ConfigurationScreen::new);
        event.enqueueWork(MachineClientHooks::register);
        event.enqueueWork(
                () -> NublarPayloads.setColourTrialListener(SequencerScreen::acceptColourTrial));
        event.enqueueWork(
                () -> NublarPayloads.setEditListeners(EditView::answer, EditView::accept));
    }

    /**
     * Registers the screens of the framework machines and of the GameTest-only test machine. The
     * Sequencer screen's package is one that no common class names (no package cycle), so the
     * common menu screen list leaves it out.
     *
     * @param event the menu screen registration event
     */
    @SubscribeEvent
    public static void registerMachineScreens(RegisterMenuScreensEvent event) {
        event.register(MenuTypeInit.PROCESSOR.get(), ProcessorScreen::new);
        event.register(MenuTypeInit.EGG_PRINTER.get(), EggPrinterScreen::new);
        event.register(MenuTypeInit.INCUBATOR.get(), IncubatorScreen::new);
        event.register(TestMachineInit.MENU.get(), TestMachineScreen::new);
        event.register(MenuTypeInit.SEQUENCER.get(), SequencerScreen::new);
    }

    /**
     * Registers the machine hover box ({@link HoverBoxOverlay}) as a HUD layer above the
     * crosshair.
     *
     * @param event the GUI layer registration event
     */
    @SubscribeEvent
    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CROSSHAIR, HoverBoxOverlay.LAYER_ID,
                HoverBoxOverlay::extract);
    }

    /**
     * Registers the machine keys ({@link MachineKeys}) and their "Project Nublar" category.
     *
     * @param event the key mapping registration event
     */
    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(MachineKeys.CATEGORY);
        event.register(MachineKeys.TOGGLE_STATUS_DISPLAY);
    }

    /**
     * Registers the listener that reads the dinosaur skins again when the resource packs load
     * ({@link SkinReload}).
     *
     * @param event the client reload listener registration event
     */
    @SubscribeEvent
    public static void registerReloadListeners(AddClientReloadListenersEvent event) {
        event.addListener(SkinReload.ID, SkinReload.listener());
    }

    private NeoForgeClientEvents() {
    }
}
