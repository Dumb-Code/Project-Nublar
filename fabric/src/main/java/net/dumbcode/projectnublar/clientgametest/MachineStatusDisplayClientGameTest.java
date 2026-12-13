package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.client.machine.MachineKeys;
import net.dumbcode.projectnublar.client.machine.MachineSprites;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.client.TestMachineRenderer;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.lwjgl.glfw.GLFW;

/**
 * P7. The floating panel's range, power icons, task progress and key toggle.
 * <p>
 * {@code f110_p07_powered}: from six blocks, the small Nublar panel has a powered icon and a
 * partially filled bar.
 * {@code f110_p07_unpowered}: at the same distance, a slashed power icon and “No power”.
 * {@code f110_p07_far}: from twelve blocks, the machine has no floating panel.
 * {@code f110_p07_disabled}: back at six blocks, the panel is hidden by the status-display key.
 * {@code f14b_p09_extracting_dna}: above the working Processor, the panel reads "Extracting DNA"
 * with a whole percent and a nearly empty progress bar at the start of extraction.
 *
 * <p>F1.4c P11 (Task 16): with the range at 12 blocks, the camera stands 2, 6, 10, 11.5 and 13
 * blocks from the working Processor's master (the distance that the panel uses) and looks at the
 * panel. In each frame the code reads the panel's frame as the renderer submits it: its height on
 * the screen (the angle between its top and bottom corner, seen from the eye) and its alpha. At 2
 * blocks the frame is less tall on the screen than at 6; at 10 its alpha is lower than at 6 and
 * higher than at 11.5; at 13 no panel is drawn; at 6 the alpha is 255. Each picture is also read:
 * the test saves the same view with the status display off ({@code <picture>_bare}, for the code
 * only) and counts the pixels that differ from it in a colour of the frame's texture blended over
 * it at the frame's alpha; the machine's screens hold still (reduced motion) for these pictures.
 * At 2, 6 and 10 blocks there are at least {@value #FRAME_PIXELS}; at 13 there are none. The five
 * pictures side by side:
 *
 * <ul>
 *   <li>{@code f14c_p11_status_2}: the panel close above the machine, less tall than in {@code
 *       f14c_p11_status_6}.
 *   <li>{@code f14c_p11_status_6}: the panel at full size and full strength.
 *   <li>{@code f14c_p11_status_10}: the panel a little see-through, its text still readable.
 *   <li>{@code f14c_p11_status_11_5}: the panel faint, almost gone.
 *   <li>{@code f14c_p11_status_13}: the machine with no panel.
 * </ul>
 */
public final class MachineStatusDisplayClientGameTest implements FabricClientGameTest {
    private static final BlockPos PROCESSOR_MASTER = ProcessorScene.MASTER.east(12);
    /** The default range of the panel, which the fade check needs. */
    private static final int FADE_RANGE_BLOCKS = 12;
    /** The height above the master at which the camera looks for the panel. */
    private static final double PANEL_LOOK_HEIGHT = 3.5;
    private static final double DISTANCE_SLACK = 0.05;
    /** The most that a channel of a frame pixel may differ from the blend the test works out. */
    private static final int FRAME_SLACK = 16;
    /**
     * The least frame-coloured pixels of a drawn panel. A first value: the controller sets it from
     * the first passed run.
     */
    private static final int FRAME_PIXELS = 40;
    private static final int OPAQUE = 255;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = Fixture.createWorld(context)) {
            Fixture fixture = new Fixture(context, world);
            fixture.assemble();
            configureAndExercise(fixture);
        }
    }

    private static void configureAndExercise(Fixture fixture) {
        ClientGameTestContext context = fixture.context;
        ModConfigSpec.BooleanValue enabled = context.computeOnClient(
                client -> MachineHoverBoxClientGameTest.configValue("status_display", "enabled"));
        ModConfigSpec.IntValue range = context.computeOnClient(
                client -> MachineHoverBoxClientGameTest.configValue("status_display", "range"));
        boolean before = context.computeOnClient(client -> enabled.get());
        int oldRange = context.computeOnClient(client -> range.get());
        var key = MachineKeys.TOGGLE_STATUS_DISPLAY;
        var oldKey = context.computeOnClient(client -> InputConstants.getKey(key.saveString()));
        try {
            context.runOnClient(client -> {
                enabled.set(true);
                range.set(8);
                key.setKey(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_F8));
                KeyMapping.resetMapping();
            });
            exercisePanel(fixture);
            // F8 saves to disk, and the file watcher reloads that value asynchronously.
            checkProcessorPanel(context, fixture.world);
            checkFade(context, fixture.world, range, enabled);
            checkToggleOff(fixture);
        } finally {
            context.runOnClient(client -> {
                key.setKey(oldKey);
                KeyMapping.resetMapping();
                range.set(oldRange);
                enabled.set(before);
                enabled.save();
            });
        }
    }

    private static void checkProcessorPanel(ClientGameTestContext context,
                                            TestSingleplayerContext world) {
        ProcessorScene scene = new ProcessorScene(context, world);
        var master = PROCESSOR_MASTER;
        scene.place(master);
        scene.power(master);
        scene.scene.view(17.5, -60, -4.6, 16.0, -57.7, 1.0);
        world.getServer().runOnServer(server -> {
            var machine = ProcessorScene.machine(server.overworld(), master);
            machine.setItem(ProcessorBlockEntity.SLOT_FILTER,
                    new ItemStack(ItemInit.IRON_FILTER.get()));
            machine.setItem(ProcessorBlockEntity.SLOT_TEST_TUBE,
                    new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
            machine.setItem(ProcessorBlockEntity.SLOT_INPUT,
                    ProcessorScene.fossil(EntityInit.TYRANNOSAURUS_REX.getId(), Quality.COMMON));
            machine.getFluidTank().fill(0, Fluids.WATER, 1000, false);
        });
        context.waitFor(client ->
                client.level.getBlockEntity(master) instanceof ProcessorBlockEntity machine
                        && machine.isActive()
                        && machine.progressFraction(0, client.level.getGameTime(), 0F) >= 0.01F,
                160);
        context.runOnClient(client -> {
            require(NublarConfig.statusDisplayEnabled(),
                    "The status display must be enabled for the Processor check");
            ProcessorScene.requireInView(client, master);
            var machine = ProcessorScene.machine(client.level, master);
            var dispatcher = client.getBlockEntityRenderDispatcher();
            var state = dispatcher.tryExtractRenderState(machine, 0F, null, true);
            require(state != null, "The working Processor did not extract a render state");
            PanelDraw draws = new PanelDraw();
            var camera = client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
            dispatcher.submit(state, new PoseStack(), draws, camera);
            require(draws.has(MachineSprites.STATUS_PANEL_TEXTURE)
                            && draws.lines.stream().anyMatch(
                                    line -> line.matches("Extracting DNA [1-9][0-9]? %")),
                    "The Processor's status panel reads " + draws.lines);
        });
        scene.capture("f14b_p09_extracting_dna");
    }

    /** The panel's size and fade by distance, on the working Processor (F1.4c P11). */
    private static void checkFade(ClientGameTestContext context, TestSingleplayerContext world,
            ModConfigSpec.IntValue range, ModConfigSpec.BooleanValue enabled) {
        context.runOnClient(client -> range.set(FADE_RANGE_BLOCKS));
        PlayerInput input = new PlayerInput(context, world);
        View view = new View(input, PROCESSOR_MASTER, enabled, context.computeOnClient(client ->
                Pictures.textureColours(client, MachineSprites.STATUS_PANEL_TEXTURE)));
        Sight near;
        Sight full;
        Sight fading;
        Sight faint;
        Sight gone;
        // The screens hold still, so the bare pictures differ from the others only by the panel.
        try (ProcessorScene.Restore _ = new ProcessorScene(context, world).reducedMotion()) {
            near = sight(view, 2.0, "f14c_p11_status_2");
            full = sight(view, 6.0, "f14c_p11_status_6");
            fading = sight(view, 10.0, "f14c_p11_status_10");
            faint = sight(view, 11.5, "f14c_p11_status_11_5");
            gone = sight(view, 13.0, "f14c_p11_status_13");
        }
        require(near.drawn() && full.drawn() && fading.drawn() && faint.drawn(),
                "A panel inside the range was not drawn: " + List.of(near, full, fading, faint));
        require(full.alpha() == OPAQUE, "At 6 blocks the frame's alpha is " + full.alpha());
        for (Sight seen : List.of(near, full, fading)) {
            require(seen.framePixels() >= FRAME_PIXELS,
                    "The picture shows " + seen.framePixels() + " pixels of the frame's colours: "
                            + seen);
        }
        require(gone.framePixels() == 0,
                "13 blocks away the picture shows " + gone.framePixels()
                        + " pixels of the frame's colours");
        require(near.angle() < full.angle(),
                "At 2 blocks the panel is " + near.angle() + " rad tall on the screen, not less"
                        + " than the " + full.angle() + " rad at 6 blocks");
        require(fading.alpha() < full.alpha() && fading.alpha() > faint.alpha(),
                "The frame's alpha at 6, 10 and 11.5 blocks is " + full.alpha() + ", "
                        + fading.alpha() + " and " + faint.alpha());
        require(!gone.drawn(), "A panel was drawn 13 blocks away, past the range");
    }

    /**
     * Stands the camera {@code distance} blocks north of the master's centre, looking at the
     * panel, reads the submitted frame and saves the picture. Then it saves the same view with the
     * status display off ({@code <picture>_bare}) and counts the pixels of the picture that differ
     * from the bare one and have a frame colour blended over it at the frame's alpha.
     */
    private static Sight sight(View view, double distance, String picture) {
        PlayerInput input = view.input();
        BlockPos master = view.master();
        Vec3 centre = Vec3.atCenterOf(master);
        double eyeHeight = input.context.computeOnClient(client ->
                (double) client.player.getEyeHeight());
        double eyeY = master.getY() + eyeHeight;
        double rise = eyeY - centre.y;
        double across = Math.sqrt(distance * distance - rise * rise);
        Vec3 feet = new Vec3(centre.x, master.getY(), centre.z - across);
        input.stand(feet, new Vec3(centre.x - 0.5, master.getY() + PANEL_LOOK_HEIGHT,
                centre.z + 0.5));
        input.world.getConnection().waitForChunksRender();
        input.context.waitTicks(2);
        Sight sight = input.context.computeOnClient(client -> {
            Vec3 eye = client.player.getEyePosition();
            double actual = eye.distanceTo(centre);
            require(Math.abs(actual - distance) < DISTANCE_SLACK,
                    picture + ": the eye is " + actual + " blocks from the master");
            PanelProbe panel = PanelProbe.of(client, master);
            return panel.frame.isEmpty()
                    ? new Sight(false, 0, 0, 0)
                    : new Sight(true, panel.frameAngle(master, eye), panel.frameAlpha(), 0);
        });
        BufferedImage shown =
                Pictures.read(ClientGameTestScreenshots.capture(input.context, picture));
        input.context.runOnClient(client -> view.enabled().set(false));
        input.context.waitTicks(2);
        BufferedImage bare =
                Pictures.read(ClientGameTestScreenshots.capture(input.context, picture + "_bare"));
        input.context.runOnClient(client -> view.enabled().set(true));
        // With no frame, the full-strength frame colours are what must not show.
        int alpha = sight.drawn() ? sight.alpha() : OPAQUE;
        return new Sight(sight.drawn(), sight.angle(), sight.alpha(),
                framePixels(shown, bare, view.frameColours(), alpha));
    }

    /**
     * Counts the pixels of {@code shown} that differ from {@code bare} and equal a frame colour
     * blended over the bare pixel at {@code alpha}, 0 to 255.
     */
    private static int framePixels(BufferedImage shown, BufferedImage bare, Set<Integer> colours,
            int alpha) {
        int count = 0;
        for (int y = 0; y < shown.getHeight(); y++) {
            for (int x = 0; x < shown.getWidth(); x++) {
                int seen = shown.getRGB(x, y) & 0xFF_FF_FF;
                int behind = bare.getRGB(x, y) & 0xFF_FF_FF;
                if (Pictures.differs(seen, behind, Pictures.CHANGE)
                        && hasFrameColour(seen, behind, colours, alpha)) {
                    count++;
                }
            }
        }
        return count;
    }

    private static boolean hasFrameColour(int seen, int behind, Set<Integer> colours, int alpha) {
        for (int colour : colours) {
            int blend = ARGB.srgbLerp(alpha / (float) OPAQUE, behind, colour);
            if (!Pictures.differs(seen, blend, FRAME_SLACK)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The fixed parts of the fade's views.
     *
     * @param input the player whose camera moves
     * @param master the working Processor's master
     * @param enabled the status display setting, switched off for the bare pictures
     * @param frameColours the opaque colours of the panel's frame texture
     */
    private record View(PlayerInput input, BlockPos master, ModConfigSpec.BooleanValue enabled,
            Set<Integer> frameColours) {}

    /**
     * What one frame drew of the panel.
     *
     * @param drawn whether a frame was submitted
     * @param angle its height on the screen in radians
     * @param alpha its alpha, 0 to 255
     * @param framePixels the picture's pixels in the frame's colours
     */
    private record Sight(boolean drawn, double angle, int alpha, int framePixels) {}

    private static void exercisePanel(Fixture fixture) {
        view(fixture, 6);
        fixture.change(machine -> {
            machine.setItem(TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE));
            machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        });
        fixture.context.waitFor(client -> {
            if (!(client.level.getBlockEntity(Fixture.MASTER)
                    instanceof TestMachineBlockEntity machine)) {
                return false;
            }
            float progress = machine.progressFraction(0, client.level.getGameTime(), 0F);
            return machine.isPowered() && progress > 0.05F && progress < 0.9F;
        });
        fixture.context.runOnClient(client -> checkPanel(client, true));
        fixture.capture("f110_p07_powered");

        fixture.change(machine -> machine.getEnergyStorage().setEnergy(0));
        fixture.context.waitFor(client ->
                client.level.getBlockEntity(Fixture.MASTER) instanceof TestMachineBlockEntity machine
                        && machine.isDark());
        awaitPanel(fixture, false);
        fixture.capture("f110_p07_unpowered");

        view(fixture, 12);
        fixture.context.runOnClient(MachineStatusDisplayClientGameTest::checkHidden);
        fixture.capture("f110_p07_far");
    }

    private static void checkToggleOff(Fixture fixture) {
        view(fixture, 6);
        awaitPanel(fixture, false);
        fixture.context.getInput().pressKey(GLFW.GLFW_KEY_F8);
        fixture.context.waitFor(client -> !NublarConfig.statusDisplayEnabled());
        fixture.context.runOnClient(MachineStatusDisplayClientGameTest::checkHidden);
        fixture.capture("f110_p07_disabled");
    }

    private static void view(Fixture fixture, int blocks) {
        fixture.view(4.5, -60, 0.5 - blocks, 1.55);
        fixture.context.runOnClient(client -> {
            double distance = client.player.getEyePosition()
                    .distanceTo(Vec3.atCenterOf(Fixture.MASTER));
            require(Math.abs(distance - blocks) < 0.25, "Unexpected camera distance " + distance);
        });
    }

    private static void checkPanel(Minecraft client, boolean powered) {
        String problem = panelProblem(client, powered);
        require(problem == null, "The submitted panel is wrong: " + problem);
    }

    /**
     * Waits up to 10 client ticks for the panel to show the wanted power state, because the
     * panel rebuilds its lines once per game tick after a sync, then checks it.
     */
    private static void awaitPanel(Fixture fixture, boolean powered) {
        for (int tick = 0; tick < 10; tick++) {
            if (fixture.context.computeOnClient(client -> panelProblem(client, powered)) == null) {
                break;
            }
            fixture.context.waitTick();
        }
        fixture.context.runOnClient(client -> checkPanel(client, powered));
    }

    /** Returns null when the panel is right, else the first missing part. */
    private static String panelProblem(Minecraft client, boolean powered) {
        PanelDraw draws = extract(client);
        Identifier dot = powered
                ? MachineSprites.POWER_ON_TEXTURE : MachineSprites.POWER_OFF_TEXTURE;
        Identifier other = powered
                ? MachineSprites.POWER_OFF_TEXTURE : MachineSprites.POWER_ON_TEXTURE;
        String noPower = Component.translatable(MachineIssue.NO_POWER.translationKey()).getString();
        if (!draws.has(MachineSprites.STATUS_PANEL_TEXTURE)) {
            return "no frame";
        }
        if (!draws.has(MachineSprites.PANEL_BAR_TRACK_TEXTURE)
                || !draws.has(MachineSprites.PANEL_BAR_FILL_TEXTURE)) {
            return "no progress bar";
        }
        if (!draws.has(dot) || draws.has(other)) {
            return "wrong power icon (powered=" + powered + ")";
        }
        if (draws.lines.stream().noneMatch(line -> line.matches("Make stone [1-9][0-9]? %"))) {
            return "no 'Make stone N %' line in " + draws.lines;
        }
        if (draws.lines.contains(noPower) == powered) {
            return "fault line wrong (powered=" + powered + ") in " + draws.lines;
        }
        return null;
    }

    private static void checkHidden(Minecraft client) {
        PanelDraw draws = extract(client);
        require(!draws.has(MachineSprites.STATUS_PANEL_TEXTURE)
                        && !draws.has(MachineSprites.POWER_ON_TEXTURE)
                        && !draws.has(MachineSprites.POWER_OFF_TEXTURE) && draws.lines.isEmpty(),
                "The renderer submitted a status panel out of range or switched off");
    }

    private static PanelDraw extract(Minecraft client) {
        var machine = Fixture.machine(client.level, Fixture.MASTER);
        var renderer = client.getBlockEntityRenderDispatcher().getRenderer(machine);
        require(renderer instanceof TestMachineRenderer, "The fixture renderer is missing");
        TestMachineRenderer testRenderer = (TestMachineRenderer) renderer;
        CameraRenderState camera = new CameraRenderState();
        camera.pos = client.player.getEyePosition();
        PanelDraw draws = new PanelDraw();
        if (testRenderer.shouldRender(machine, camera.pos)) {
            var state = testRenderer.createRenderState();
            testRenderer.extractRenderState(machine, state, 0F, camera.pos, null);
            testRenderer.submit(state, new PoseStack(), draws, camera);
        }
        return draws;
    }

    /** Captures panel submissions on the client thread. Model submissions use vanilla storage. */
    private static final class PanelDraw extends SubmitNodeStorage {
        private final List<RenderType> types = new ArrayList<>();
        private final List<String> lines = new ArrayList<>();

        @Override
        public void submitCustomGeometry(PoseStack pose, RenderType type,
                CustomGeometryRenderer renderer) {
            this.types.add(type);
        }

        @Override
        public void submitText(PoseStack pose, float x, float y, FormattedCharSequence text,
                boolean shadow, Font.DisplayMode mode, int light, int color, int background,
                int outlineColor) {
            this.lines.add(GuiProbe.string(text));
        }

        private boolean has(Identifier texture) {
            return this.types.contains(RenderTypes.text(texture));
        }
    }
}
