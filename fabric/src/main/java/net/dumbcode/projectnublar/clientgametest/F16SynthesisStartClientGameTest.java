package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.sequencer.rule.SynthesisBlock;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.ColoredRectangleRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/**
 * F1.6 scene P2: the start animation of D930 ({@code
 * docs/mockups/2026-12-17-synthesis-start-animation-approved.mp4}; the times are those of the
 * plan's timeline, which the video gives), in the 351 px frame with full motion. A Sequencer that
 * can start runs with no chip (a 10 minute run), so the light settles at about 0 %. The pictures
 * are taken about 0.5, 1.0, 1.6, 2.5 and 3.5 s after the click on Begin; each can be up to a tick
 * late.
 *
 * <ul>
 *   <li>{@code f16_p2_0_5s}: the five rings are about half their size and the embryo is smaller
 *       (about 70 %), both still centred; cyan light comes in from both ends of the helix; the area
 *       inside the frame is darker; the "PN" logo is fading; the rings are turning cyan.
 *   <li>{@code f16_p2_1_0s}: the rings are a tenth of their size, a small cyan knot behind the
 *       embryo at 38 %; the whole helix is lit cyan; the dark is at its deepest; no "PN" logo.
 *   <li>{@code f16_p2_1_6s}: a thin, faint cyan ring has widened behind the rings, cut at the
 *       frame's inner edge; the inner rings are larger than the outer ones as they open; the embryo
 *       is nearly full size and still lit; a soft light fades behind it.
 *   <li>{@code f16_p2_2_5s}: the rings are at about full size and cyan; the faint ring is gone; the
 *       "PN" logo is coming back; the light of the helix is going down from the top.
 *   <li>{@code f16_p2_3_5s}: the settled run look: full-size cyan rings, the "PN" logo, no dark,
 *       the embryo at full size with only its bottom row or none lit (about 0 %), "Cancel" on the
 *       button and "Synthesizing 0%" on the chip.
 * </ul>
 *
 * <p>In every picture the bars, the slots, the texts and Begin are drawn over the lights: no light,
 * faint ring or dark lies on a slot, a bar or a button, and no light leaves the frame.
 */
public final class F16SynthesisStartClientGameTest implements FabricClientGameTest {
    private static final Identifier WHITE_RINGS =
            Constants.modLoc("textures/gui/center_rings_white.png");
    private static final Identifier BLUE_RINGS = Constants.modLoc("textures/gui/center_pieces.png");
    private static final int RING_COUNT = 5;
    private static final long NANOS_PER_SECOND = 1_000_000_000L;
    private static final long TICK_NANOS = TimeUnit.MILLISECONDS.toNanos(50);
    private static final int START_TIMEOUT_TICKS = 20;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = Fixture.createWorld(context)) {
            SynthesisScene scene = new SynthesisScene(context, world);
            require(
                    !context.computeOnClient(client -> MotionSettings.reducedMotion()),
                    "The start animation needs full motion; reduced motion is on");
            try (Restore window = scene.scene.window(SynthesisScene.WIDE_WINDOW)) {
                scene.place(machine -> {});
                scene.openSynthesis();
                scene.waitForReason(SynthesisBlock.NONE);
                context.runOnClient(F16SynthesisStartClientGameTest::checkAtRest);

                long start = pressBegin(scene);
                scene.park();
                world.getServer()
                        .waitFor(
                                server ->
                                        ((SequencerBlockEntity)
                                                        server.overworld()
                                                                .getBlockEntity(Fixture.MASTER))
                                                .isSynthesizing(),
                                START_TIMEOUT_TICKS);

                frameAt(scene, start, 0.5, "f16_p2_0_5s", Moment.GATHER);
                frameAt(scene, start, 1.0, "f16_p2_1_0s", Moment.SMALLEST);
                frameAt(scene, start, 1.6, "f16_p2_1_6s", Moment.OPENING);
                frameAt(scene, start, 2.5, "f16_p2_2_5s", Moment.OPEN);
                frameAt(scene, start, 3.5, "f16_p2_3_5s", Moment.SETTLED);
            }
        }
    }

    /** The moments of the pictures, each with the checks that hold over its range of times. */
    private enum Moment {
        GATHER,
        SMALLEST,
        OPENING,
        OPEN,
        SETTLED
    }

    /** Before Begin: the F1.4 rings of the blue sheet, no dark and no start light. */
    private static void checkAtRest(Minecraft client) {
        GuiRenderState state = SynthesisScene.frame(client);
        require(
                SynthesisScene.textureBlits(client, state, WHITE_RINGS).isEmpty()
                        && SynthesisScene.textureBlits(client, state, BLUE_RINGS).size()
                                == RING_COUNT + 1,
                "Before Begin the tab does not draw the still F1.4 rings and the logo");
        require(
                dim(client, state) == null
                        && SynthesisScene.sprites(client, state, "start_ring").isEmpty()
                        && SynthesisScene.sprites(client, state, "start_glow").isEmpty(),
                "Before Begin the tab draws a start light");
    }

    /** Records the press on the client before pressBegin waits for the server and client. */
    private static long pressBegin(SynthesisScene scene) {
        AtomicLong click = new AtomicLong();
        scene.context.runOnClient(client -> {
            SequencerScreen screen = SynthesisScene.screen(client);
            ScreenMouseEvents.beforeMouseClick(screen)
                    .register((current, event) -> {
                        if (SynthesisScene.begin(screen).isMouseOver(event.x(), event.y())) {
                            click.compareAndSet(0, System.nanoTime());
                        }
                    });
        });
        scene.pressBegin();
        require(click.get() != 0, "No click reached Begin");
        return click.get();
    }

    /** Checks the GUI state extracted for the picture, before Fabric ticks to save it. */
    private static void frameAt(
            SynthesisScene scene, long start, double seconds, String name, Moment moment) {
        long target = start + (long) (seconds * NANOS_PER_SECOND);
        while (target - System.nanoTime() > TICK_NANOS) {
            scene.context.waitTick();
        }
        // A whole tick here could overshoot. Only the test thread waits for the remainder.
        try {
            TimeUnit.NANOSECONDS.sleep(target - System.nanoTime());
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted waiting for " + name, interrupted);
        }

        // The first extraction is the screenshot. Run once and report any failure after saving
        // so Minecraft does not turn a failed assertion into a screen rendering crash.
        FutureTask<Void> sample =
                scene.context.computeOnClient(client -> {
                    var task =
                            new FutureTask<Void>(
                                    () -> {
                                        long late = System.nanoTime() - target;
                                        require(
                                                late >= 0 && late <= TICK_NANOS,
                                                name
                                                        + ": expected 0 to "
                                                        + TICK_NANOS
                                                        + " ns late, got "
                                                        + late);
                                        check(client, moment, name);
                                    },
                                    null);
                    ScreenEvents.afterExtract(SynthesisScene.screen(client))
                            .register((screen, graphics, x, y, tick) -> task.run());
                    return task;
                });
        scene.fixture.capture(name);
        require(sample.isDone(), name + ": the Sequencer frame was not extracted");
        if (sample.state() == Future.State.FAILED) {
            throw new IllegalStateException(name + ": frame check failed", sample.exceptionNow());
        }
    }

    private static void check(Minecraft client, Moment moment, String name) {
        SequencerScreen screen = SynthesisScene.screen(client);
        require(
                ((SequencerBlockEntity) screen.getMenu().machine()).isSynthesizing()
                        && SynthesisScene.begin(screen).getMessage().getString().equals("Cancel"),
                name + ": the run is not on, or Begin does not say Cancel");
        GuiRenderState state = client.gameRenderer.gameRenderState().guiRenderState;
        List<BlitRenderState> rings = SynthesisScene.textureBlits(client, state, WHITE_RINGS);
        require(
                rings.size() == RING_COUNT,
                name + ": expected 5 rings of the white sheet, found " + rings.size());
        float[] scales = new float[RING_COUNT];
        for (int ring = 0; ring < RING_COUNT; ring++) {
            scales[ring] = SynthesisScene.scaleOf(rings.get(ring).pose());
        }
        List<BlitRenderState> logo = SynthesisScene.textureBlits(client, state, BLUE_RINGS);
        require(logo.size() == 1, name + ": expected the logo alone on the blue sheet");
        int logoAlpha = ARGB.alpha(logo.getFirst().color());
        ColoredRectangleRenderState dim = dim(client, state);
        List<BlitRenderState> shock = SynthesisScene.sprites(client, state, "start_ring");
        String values =
                " (ring sizes "
                        + Arrays.toString(scales)
                        + ", logo alpha "
                        + logoAlpha
                        + ", dark "
                        + (dim == null ? "none" : ARGB.alpha(dim.col1()))
                        + ")";
        switch (moment) {
            case GATHER ->
                    require(
                            max(scales) <= 0.75F && dim != null && shock.isEmpty(),
                            name + ": the rings do not gather under a dark" + values);
            case SMALLEST ->
                    require(
                            min(scales) <= 0.3F && logoAlpha <= 0x20 && dim != null,
                            name + ": the rings are not at their smallest" + values);
            case OPENING ->
                    require(
                            !shock.isEmpty()
                                    && scales[RING_COUNT - 1] > scales[0] + 0.01F
                                    && max(scales) < 1F,
                            name
                                    + ": no faint ring, or the inner ring does not open first"
                                    + values);
            case OPEN ->
                    require(
                            shock.isEmpty() && min(scales) >= 0.9F && logoAlpha > 0,
                            name + ": the rings did not open, or the faint ring stays" + values);
            case SETTLED -> checkSettled(client, state, rings, scales, logoAlpha, name + values);
        }
        checkLightsUnderControls(client, screen, state, name);
    }

    private static void checkSettled(
            Minecraft client,
            GuiRenderState state,
            List<BlitRenderState> rings,
            float[] scales,
            int logoAlpha,
            String name) {
        int tint = rings.getFirst().color();
        require(
                min(scales) >= 0.99F
                        && logoAlpha >= 0xF0
                        && SynthesisScene.sprites(client, state, "start_glow").isEmpty()
                        && SynthesisScene.sprites(client, state, "start_ring").isEmpty(),
                name + ": the run look did not settle");
        require(
                ARGB.blue(tint) > ARGB.red(tint) + 60 && ARGB.green(tint) > ARGB.red(tint) + 60,
                name + ": the rings of a run are not cyan: " + Integer.toHexString(tint));
    }

    /**
     * Each start light (the dark, the soft light, the faint ring) is cut to the motion area and is
     * drawn before every bar track and the button, so none lies over a control.
     */
    private static void checkLightsUnderControls(
            Minecraft client, SequencerScreen screen, GuiRenderState state, String name) {
        ScreenRectangle area = SynthesisScene.motionArea(screen);
        List<Object> lights = new ArrayList<>();
        lights.addAll(SynthesisScene.sprites(client, state, "start_glow"));
        lights.addAll(SynthesisScene.sprites(client, state, "start_ring"));
        for (Object light : lights) {
            ScreenRectangle cut = ((BlitRenderState) light).scissorArea();
            require(
                    cut != null && SynthesisScene.inside(cut, area),
                    name + ": a start light is not cut to the frame's inside: " + cut);
        }
        ColoredRectangleRenderState dim = dim(client, state);
        if (dim != null) {
            lights.add(dim);
        }
        List<Object> controls = new ArrayList<>();
        controls.addAll(SynthesisScene.sprites(client, state, "tank_track"));
        controls.addAll(SynthesisScene.sprites(client, state, "begin_running"));
        controls.addAll(SynthesisScene.sprites(client, state, "begin_hover"));
        require(controls.size() >= 5, name + ": the bars or the button are not drawn");
        List<Object> order = SynthesisScene.elements(state);
        int lastLight = -1;
        for (Object light : lights) {
            lastLight = Math.max(lastLight, order.indexOf(light));
        }
        int firstControl = order.size();
        for (Object control : controls) {
            firstControl = Math.min(firstControl, order.indexOf(control));
        }
        require(lastLight < firstControl, name + ": a start light is drawn over a control");
    }

    /** The dark of the start animation: a fill of exactly the motion area, or null. */
    private static ColoredRectangleRenderState dim(Minecraft client, GuiRenderState state) {
        ScreenRectangle area = SynthesisScene.motionArea(SynthesisScene.screen(client));
        for (Object element : SynthesisScene.elements(state)) {
            if (element instanceof ColoredRectangleRenderState fill
                    && area.equals(fill.bounds())
                    && ARGB.alpha(fill.col1()) > 0) {
                return fill;
            }
        }
        return null;
    }

    private static float max(float[] values) {
        float max = Float.NEGATIVE_INFINITY;
        for (float value : values) {
            max = Math.max(max, value);
        }
        return max;
    }

    private static float min(float[] values) {
        float min = Float.POSITIVE_INFINITY;
        for (float value : values) {
            min = Math.min(min, value);
        }
        return min;
    }
}
