package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.client.machine.MachineKeys;
import net.dumbcode.projectnublar.client.machine.MachineSprites;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.client.TestMachineRenderer;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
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
 * panel, in a window of 854 x 480. In each frame the code reads the panel as the renderer submits
 * it: the height of a small letter on the screen and the frame's alpha. At 2, 6 and 10 blocks the
 * letter has the same height, at least 6 pixels, and at 11.5 it is smaller (F1.14 P53); at 10 the
 * alpha is lower than at 6 and higher than at 11.5; at 13 no panel is drawn; at 6 the alpha is
 * 255. Each picture is also read:
 * the test saves the same view with the status display off ({@code <picture>_bare}, for the code
 * only) and counts the pixels that differ from it in a colour of the frame's texture blended over
 * it at the frame's alpha; the machine's screens hold still (reduced motion) for these pictures.
 * At 2, 6 and 10 blocks there are at least {@value #FRAME_PIXELS}; at 13 there are none. The five
 * pictures side by side:
 *
 * <ul>
 *   <li>{@code f14c_p11_status_2}: the panel close above the machine, at full strength.
 *   <li>{@code f14c_p11_status_6}: the panel at the same size on the screen and full strength.
 *   <li>{@code f14c_p11_status_10}: the panel at the same size, a little see-through, its text
 *       still readable.
 *   <li>{@code f14c_p11_status_11_5}: the panel faint, almost gone.
 *   <li>{@code f14c_p11_status_13}: the machine with no panel.
 * </ul>
 *
 * <p>F1.14 P53: at 2, 6 and 10 blocks the working Processor loses its power. For {@value
 * #SMOKE_TICKS} ticks from the first smoke on, no puff may lie over the bar on the screen.
 * {@code f114_status_smoke_2}, {@code _6} and {@code _10}: the dark smoke right of the panel, and
 * the whole bar with nothing over it. From about 8 blocks on the smoke can begin under the right
 * end of the text.
 *
 * <p>F1.15 E10: the panel of an Incubator has the power dot and no row while the bed is empty.
 * {@code f115_e10_incubator_panel}: from six blocks, three rows: "Egg 1 100 %" with a full bar,
 * "Egg 2 died" in red with an empty bar, and "Egg 3" with its percent and a part of its bar.
 */
public final class MachineStatusDisplayClientGameTest implements FabricClientGameTest {
    private static final BlockPos PROCESSOR_MASTER = ProcessorScene.MASTER.east(12);
    /** Out of the panel's range from every place where the Processor's pictures are taken. */
    private static final BlockPos INCUBATOR_MASTER = PROCESSOR_MASTER.east(20);
    /** The pane x of three eggs that fit beside each other. */
    private static final int[] EGG_PX = {IncubatorFixtures.MID_PX, 100, 16};
    /** The share of its incubation that the third egg has behind it. */
    private static final double THIRD_EGG_SHARE = 0.4;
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

    /** The window of the size and smoke checks, for which the letter height is a promise. */
    private static final WindowSize SMALL_WINDOW = new WindowSize(854, 480, 2);
    private static final double LETTER_PIXELS = 6;
    private static final double LETTER_SLACK = 0.1;
    private static final String SMOKE = "LargeSmokeParticle";
    private static final int SMOKE_TICKS = 25;
    private static final int SMOKE_TIMEOUT_TICKS = 40;
    private static final int POWER_TIMEOUT_TICKS = 80;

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
            checkIncubatorPanel(context, fixture.world);
            ProcessorScene scene = new ProcessorScene(context, fixture.world);
            try (ProcessorScene.Restore _ = scene.window(SMALL_WINDOW)) {
                checkFade(context, fixture.world, range, enabled);
                for (int distance : new int[] {2, 6, 10}) {
                    checkSmoke(scene, distance);
                }
            }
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
            PanelProbe draws = new PanelProbe();
            var camera = client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
            dispatcher.submit(state, new PoseStack(), draws, camera);
            require(draws.has(MachineSprites.STATUS_PANEL_TEXTURE)
                            && draws.lines.stream().anyMatch(
                                    line -> line.matches("Extracting DNA [1-9][0-9]? %")),
                    "The Processor's status panel reads " + draws.lines);
        });
        scene.capture("f14b_p09_extracting_dna");
    }

    /** The rows of a bed with a ready egg, a dead egg and one that incubates (F1.15 E10). */
    private static void checkIncubatorPanel(ClientGameTestContext context,
            TestSingleplayerContext world) {
        ProcessorScene scene = new ProcessorScene(context, world);
        PlayerInput input = new PlayerInput(context, world);
        BlockPos master = INCUBATOR_MASTER;
        world.getServer().runOnServer(server ->
                IncubatorFixtures.place(server.overworld(), master));
        Fixture.waitForMachine(context, master, IncubatorFixtures.block());
        scene.power(master);
        stand(input, master, 6.0);
        context.waitFor(client -> incubator(client.level, master).isPowered());
        context.waitTicks(2);
        context.runOnClient(client -> {
            PanelProbe empty = PanelProbe.of(client, master);
            require(empty.has(MachineSprites.POWER_ON_TEXTURE) && empty.lines.isEmpty()
                            && empty.track.isEmpty(),
                    "The panel of an empty Incubator reads " + empty.lines);
        });

        world.getServer().runOnServer(server -> {
            var machine = incubator(server.overworld(), master);
            machine.setItem(IncubatorMachine.SLOT_PLANT_MATTER,
                    new ItemStack(Items.OAK_LEAVES, 16));
            machine.queueRolls(new float[] {1, -1});
            putEgg(input, machine, 0, 0);
            putEgg(input, machine, 1, 0);
        });
        context.waitFor(client -> incubator(client.level, master).isActive());
        world.getServer().runOnServer(server ->
                require(incubator(server.overworld(), master).finishRunsNow() == 2,
                        "Two eggs must incubate"));
        context.waitFor(client -> incubator(client.level, master).eggKind(0) == EggKind.READY
                && incubator(client.level, master).eggKind(1) == EggKind.DEAD);
        world.getServer().runOnServer(server ->
                putEgg(input, incubator(server.overworld(), master), 2, THIRD_EGG_SHARE));
        context.waitFor(client ->
                incubator(client.level, master).eggKind(2) == EggKind.INCUBATING);
        context.waitTicks(2);
        context.runOnClient(client -> {
            List<String> lines = PanelProbe.of(client, master).lines;
            require(lines.size() == 3 && lines.get(0).equals("Egg 1 100 %")
                            && lines.get(1).equals("Egg 2 died")
                            && lines.get(2).matches("Egg 3 (39|4[0-9]) %"),
                    "The Incubator's panel reads " + lines);
        });
        scene.capture("f115_e10_incubator_panel");
    }

    private static IncubatorBlockEntity incubator(BlockGetter level, BlockPos master) {
        require(level.getBlockEntity(master) instanceof IncubatorBlockEntity,
                "No Incubator at " + master);
        return (IncubatorBlockEntity) level.getBlockEntity(master);
    }

    /** Puts an egg on the bed from the player's cursor. Server thread only. */
    private static void putEgg(PlayerInput input, IncubatorBlockEntity machine, int place,
            double share) {
        ItemStack egg = IncubatorMachine.unincubatedEgg(EntityInit.GALLIMIMUS.get());
        DinoData genome = DinoData.fromStack(egg);
        genome.setIncubationProgress(share);
        genome.saveTo(egg);
        input.player().containerMenu.setCarried(egg);
        require(machine.placeEgg(input.player(), EGG_PX[place], IncubatorFixtures.MID_PY),
                "No egg placed as egg " + (place + 1));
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
        // Reduced motion alone still lets the Processor advance between the two pictures.
        // Hold the same work tick so only the panel changes, even outside its range.
        ProcessorScene scene = new ProcessorScene(context, world);
        try (ProcessorScene.Restore _ = scene.reducedMotion();
                ProcessorScene.Restore _ = scene.frozenTicks()) {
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
        for (Sight seen : List.of(near, full, fading)) {
            require(seen.letterPixels() >= LETTER_PIXELS - LETTER_SLACK
                            && Math.abs(seen.letterPixels() - full.letterPixels()) < LETTER_SLACK,
                    "A small letter must be as tall at 2, 6 and 10 blocks, and at least "
                            + LETTER_PIXELS + " pixels: " + List.of(near, full, fading));
        }
        require(faint.letterPixels() < fading.letterPixels() - LETTER_SLACK,
                "At 11.5 blocks the letter must be smaller than at 10: " + List.of(fading, faint));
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
        stand(input, master, distance);
        Sight sight = input.context.computeOnClient(client -> {
            PanelProbe panel = PanelProbe.of(client, master);
            return panel.frame.isEmpty()
                    ? new Sight(false, 0, 0, 0)
                    : new Sight(true, letterPixels(client, master, panel), panel.frameAlpha(), 0);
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
        return new Sight(sight.drawn(), sight.letterPixels(), sight.alpha(),
                framePixels(shown, bare, view.frameColours(), alpha));
    }

    /** Stands with the eyes {@code distance} blocks north of the master, looking at the panel. */
    private static void stand(PlayerInput input, BlockPos master, double distance) {
        Vec3 centre = Vec3.atCenterOf(master);
        double eyeHeight = input.context.computeOnClient(client ->
                (double) client.player.getEyeHeight());
        double rise = master.getY() + eyeHeight - centre.y;
        double across = Math.sqrt(distance * distance - rise * rise);
        input.stand(new Vec3(centre.x, master.getY(), centre.z - across),
                new Vec3(centre.x - 0.5, master.getY() + PANEL_LOOK_HEIGHT, centre.z + 0.5));
        input.world.getConnection().waitForChunksRender();
        input.context.waitTicks(2);
        input.context.runOnClient(client -> {
            double actual = client.player.getEyePosition().distanceTo(centre);
            require(Math.abs(actual - distance) < DISTANCE_SLACK,
                    "The eye is " + actual + " blocks from the master, not " + distance);
        });
    }

    private static double letterPixels(Minecraft client, BlockPos master, PanelProbe panel) {
        PanelProbe.Letter letter = panel.letters.getFirst();
        Vec3 corner = Vec3.atLowerCornerOf(master);
        ScreenBox seen = ScreenBox.of(client,
                List.of(corner.add(letter.top()), corner.add(letter.bottom())));
        return seen.bottom() - seen.top();
    }

    /** The smoke of a power loss beside the panel, seen from this many blocks (F1.14 P53). */
    private static void checkSmoke(ProcessorScene scene, int distance) {
        ClientGameTestContext context = scene.context;
        ScreenFrames frames = new ScreenFrames(scene, PROCESSOR_MASTER, client -> {});
        stand(new PlayerInput(context, scene.world), PROCESSOR_MASTER, distance);
        context.waitFor(client -> {
            var machine = ProcessorScene.machine(client.level, PROCESSOR_MASTER);
            return machine.isActive() && machine.isPowered();
        }, POWER_TIMEOUT_TICKS);
        context.runOnClient(client -> {
            client.particleEngine.clearParticles();
            require(!PanelProbe.of(client, PROCESSOR_MASTER).track.isEmpty(),
                    "The panel has no bar " + distance + " blocks away");
        });

        frames.cutPower();
        context.waitFor(client -> !DrawnPuff.living(client, SMOKE).isEmpty(), SMOKE_TIMEOUT_TICKS);
        for (int tick = 0; tick < SMOKE_TICKS; tick++) {
            int age = tick;
            context.runOnClient(client -> requireBarClear(client, distance, age));
            if (tick == SMOKE_TICKS / 2) {
                scene.capture("f114_status_smoke_" + distance);
            }
            context.waitTick();
        }

        frames.returnPower();
        context.waitFor(client ->
                !ProcessorScene.machine(client.level, PROCESSOR_MASTER).isDark(),
                POWER_TIMEOUT_TICKS);
        // The puff of the power back comes within these ticks. The next distance clears it.
        context.waitTicks(SMOKE_TICKS);
    }

    private static void requireBarClear(Minecraft client, int distance, int tick) {
        List<DrawnPuff> puffs = DrawnPuff.all(client, SMOKE, VehicleRun.END_OF_TICK);
        require(!puffs.isEmpty(), "The smoke was gone after " + tick + " ticks");
        Vec3 corner = Vec3.atLowerCornerOf(PROCESSOR_MASTER);
        ScreenBox bar = ScreenBox.of(client, PanelProbe.of(client, PROCESSOR_MASTER).track.stream()
                .map(vertex -> corner.add(vertex.position())).toList());
        var turn = client.gameRenderer.mainCamera().rotation();
        for (DrawnPuff puff : puffs) {
            float half = (float) puff.width() / 2;
            ScreenBox smoke = ScreenBox.of(client, List.of(
                    puff.place().add(new Vec3(new Vector3f(half, half, 0).rotate(turn))),
                    puff.place().add(new Vec3(new Vector3f(-half, -half, 0).rotate(turn)))));
            require(!smoke.touches(bar), distance + " blocks away, tick " + tick
                    + ": the smoke at " + smoke + " lies over the bar at " + bar);
        }
    }

    /** The box that points of the world cover on the screen, in pixels of the window. */
    private record ScreenBox(double left, double top, double right, double bottom) {
        static ScreenBox of(Minecraft client, List<Vec3> points) {
            var camera = client.gameRenderer.mainCamera();
            Matrix4f view = camera.getViewRotationProjectionMatrix(new Matrix4f());
            double left = Double.MAX_VALUE;
            double top = Double.MAX_VALUE;
            double right = -Double.MAX_VALUE;
            double bottom = -Double.MAX_VALUE;
            for (Vec3 point : points) {
                Vec3 ray = point.subtract(camera.position());
                Vector4f clip = new Vector4f((float) ray.x, (float) ray.y, (float) ray.z, 1F)
                        .mul(view);
                require(clip.w > 0, point + " lies behind the camera");
                double x = (clip.x / clip.w + 1) / 2 * client.getWindow().getWidth();
                double y = (1 - clip.y / clip.w) / 2 * client.getWindow().getHeight();
                left = Math.min(left, x);
                top = Math.min(top, y);
                right = Math.max(right, x);
                bottom = Math.max(bottom, y);
            }
            return new ScreenBox(left, top, right, bottom);
        }

        boolean touches(ScreenBox other) {
            return this.left < other.right && other.left < this.right
                    && this.top < other.bottom && other.top < this.bottom;
        }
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
     * @param letterPixels the height of a small letter on the screen
     * @param alpha its alpha, 0 to 255
     * @param framePixels the picture's pixels in the frame's colours
     */
    private record Sight(boolean drawn, double letterPixels, int alpha, int framePixels) {}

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
        // The next frame moves the camera, whose matrices the panel uses.
        fixture.context.waitTicks(2);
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
        PanelProbe draws = extract(client);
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
        PanelProbe draws = extract(client);
        require(!draws.has(MachineSprites.STATUS_PANEL_TEXTURE)
                        && !draws.has(MachineSprites.POWER_ON_TEXTURE)
                        && !draws.has(MachineSprites.POWER_OFF_TEXTURE) && draws.lines.isEmpty(),
                "The renderer submitted a status panel out of range or switched off");
    }

    private static PanelProbe extract(Minecraft client) {
        var machine = Fixture.machine(client.level, Fixture.MASTER);
        var renderer = client.getBlockEntityRenderDispatcher().getRenderer(machine);
        require(renderer instanceof TestMachineRenderer, "The fixture renderer is missing");
        TestMachineRenderer testRenderer = (TestMachineRenderer) renderer;
        CameraRenderState camera =
                client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
        PanelProbe draws = new PanelProbe();
        if (testRenderer.shouldRender(machine, camera.pos)) {
            var state = testRenderer.createRenderState();
            testRenderer.extractRenderState(machine, state, 0F, camera.pos, null);
            testRenderer.submit(state, new PoseStack(), draws, camera);
        }
        return draws;
    }
}
