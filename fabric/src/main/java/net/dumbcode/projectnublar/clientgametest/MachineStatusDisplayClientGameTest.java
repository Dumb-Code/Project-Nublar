package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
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
 * higher than at 11.5; at 13 no panel is drawn. The five pictures side by side:
 *
 * <ul>
 *   <li>{@code f14c_p11_status_2}: the panel close above the machine, smaller than a full-size
 *       panel would be at this distance.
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
            checkFade(context, fixture.world, range);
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
            ModConfigSpec.IntValue range) {
        context.runOnClient(client -> range.set(FADE_RANGE_BLOCKS));
        PlayerInput input = new PlayerInput(context, world);
        BlockPos master = PROCESSOR_MASTER;
        Sight near = sight(input, master, 2.0, "f14c_p11_status_2");
        Sight full = sight(input, master, 6.0, "f14c_p11_status_6");
        Sight fading = sight(input, master, 10.0, "f14c_p11_status_10");
        Sight faint = sight(input, master, 11.5, "f14c_p11_status_11_5");
        Sight gone = sight(input, master, 13.0, "f14c_p11_status_13");
        require(near.drawn() && full.drawn() && fading.drawn() && faint.drawn(),
                "A panel inside the range was not drawn: " + List.of(near, full, fading, faint));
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
     * panel, reads the submitted frame and saves the picture.
     */
    private static Sight sight(PlayerInput input, BlockPos master, double distance,
            String picture) {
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
                    ? new Sight(false, 0, 0)
                    : new Sight(true, panel.frameAngle(master, eye), panel.frameAlpha());
        });
        ClientGameTestScreenshots.capture(input.context, picture);
        return sight;
    }

    /**
     * What one frame drew of the panel.
     *
     * @param drawn whether a frame was submitted
     * @param angle its height on the screen in radians
     * @param alpha its alpha, 0 to 255
     */
    private record Sight(boolean drawn, double angle, int alpha) {}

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
