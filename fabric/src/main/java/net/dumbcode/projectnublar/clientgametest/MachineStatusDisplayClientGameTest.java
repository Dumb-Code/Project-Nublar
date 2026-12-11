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
 */
public final class MachineStatusDisplayClientGameTest implements FabricClientGameTest {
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
        var master = ProcessorScene.MASTER.east(12);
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
