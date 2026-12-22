package net.dumbcode.projectnublar.client;

import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.SequencerDyeCache;
import net.dumbcode.projectnublar.client.machine.HoverBoxOverlay;
import net.dumbcode.projectnublar.client.machine.MachineClientHooks;
import net.dumbcode.projectnublar.client.machine.MachineKeys;
import net.dumbcode.projectnublar.client.model.FossilTextureProperty;
import net.dumbcode.projectnublar.client.model.SyringeDonorProperty;
import net.dumbcode.projectnublar.client.model.TestTubeOverlayProperty;
import net.dumbcode.projectnublar.client.processor.ProcessorRenderer;
import net.dumbcode.projectnublar.client.processor.ProcessorScreen;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderState;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderer;
import net.dumbcode.projectnublar.client.sequencer.SequencerDyeTint;
import net.dumbcode.projectnublar.client.sequencer.SequencerRenderer;
import net.dumbcode.projectnublar.client.sequencer.screen.EditView;
import net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen;
import net.dumbcode.projectnublar.gametest.machine.TestMachineInit;
import net.dumbcode.projectnublar.gametest.machine.client.TestMachineRenderer;
import net.dumbcode.projectnublar.gametest.machine.client.TestMachineScreen;
import net.dumbcode.projectnublar.network.NublarPayloads;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.FossilBlocks;
import net.dumbcode.projectnublar.registry.MenuTypeInit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterSelectItemModelPropertyEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

/**
 * NeoForge client events of the <b>mod bus</b>: renderers, menu screens, the fossil block tint,
 * the Sequencer's picture-in-picture renderer, the item model properties of the fossil and the
 * test tube, and the client handlers of the clientbound payloads. FML loads this class on the
 * physical client only ({@code value = Dist.CLIENT}), so it is the one place on NeoForge that
 * names client classes.
 * It also registers the Sequencer's dye tint.
 *
 * <p>Only mod-bus events go here; client game-bus events need a class of their own.
 */
@EventBusSubscriber(modid = Constants.MODID, value = Dist.CLIENT)
public final class NeoForgeClientEvents {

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
     * Registers the Sequencer master block's tint: the dye colour of its idle block models' dye
     * faces, read from the client's dye cache.
     *
     * @param event the block tint registration event
     */
    @SubscribeEvent
    public static void registerSequencerDyeTint(RegisterColorHandlersEvent.BlockTintSources event) {
        event.register(List.of(new SequencerDyeTint(SequencerDyeCache.client())),
                BlockInit.SEQUENCER.block().get());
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
        event.registerBlockEntityRenderer(TestMachineInit.MACHINE.masterType().get(),
                TestMachineRenderer::new);
        event.registerBlockEntityRenderer(BlockInit.SEQUENCER.masterType().get(),
                SequencerRenderer::new);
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
     * edit answer and edit view listeners for the client thread.
     *
     * @param event the client setup event
     */
    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        Minecraft.getInstance().execute(ClientRegistrationHolder::menuScreens);
        CommonClientClass.initClient();
        event.enqueueWork(MachineClientHooks::register);
        event.enqueueWork(
                () -> NublarPayloads.setColourTrialListener(SequencerScreen::acceptColourTrial));
        event.enqueueWork(
                () -> NublarPayloads.setEditListeners(EditView::answer, EditView::accept));
    }

    /**
     * Registers the screens of the Processor, of the GameTest-only test machine's menu and of the
     * Sequencer. The Sequencer screen's package is one that no common class names (no package
     * cycle), so the common menu screen list leaves it out.
     *
     * @param event the menu screen registration event
     */
    @SubscribeEvent
    public static void registerMachineScreens(RegisterMenuScreensEvent event) {
        event.register(MenuTypeInit.PROCESSOR.get(), ProcessorScreen::new);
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

    private NeoForgeClientEvents() {
    }
}
