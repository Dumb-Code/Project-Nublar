package net.dumbcode.projectnublar.clientgametest;

import java.nio.file.Path;
import java.util.BitSet;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.renderer.IrisHook;
import net.dumbcode.projectnublar.client.renderer.RecolourMode;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Clones show their rolled colours under Iris with a shader pack (F1.5 Task 8c, lead 2026-12-11:
 * "make sure that we don't fallback and that the clones show the right skin"), in the scene of
 * {@link RaptorRecolourScene}, from the side that the pack's noon sun lights ({@link #litSide}). It
 * is not in {@code fabric.mod.json}: only the local switch {@code NUBLAR_IRIS_DIR} registers it
 * ({@code fabric/build.gradle}), through a small local mod that the run loads with Iris, Sodium and
 * the pack that {@code NUBLAR_IRIS_PACK} names. So the normal client tests never run or count it,
 * and a selection that names it without the switch fails as an unknown test. With the switch and no
 * selection, it runs alone: with the pack on, the other tests' pictures differ.
 *
 * <p>The hook must have handed both recolour pipelines to Iris and the pack must be in use: the
 * mode is {@link RecolourMode#PACK_TINT} before and after the pictures, never the fallback.
 *
 * <p>The pictures, all under the pack's own light, which can tint the raptor with the sky (under
 * BSL at noon the unedited raptor's pixels had a median hue near 170 degrees, though its texture is
 * brown):
 *
 * <ol>
 *   <li>{@code f15_iris_raptor_unedited}: the raptor in its own brown with its dark stripes and
 *       pale belly.
 *   <li>{@code f15_iris_raptor_rolled_colour}: the same raptor in the fixed dark brown of the
 *       vanilla test (HSL 19 degrees, 37 %, 20 %): darker across its painted layers, with surface
 *       shading still visible. The pack's sky light dominates the hue of so dark a brown, so this
 *       picture is checked for a change and a darker lightness with the detail kept, not for its
 *       hue.
 *   <li>{@code f15_iris_raptor_far_hue}: the same raptor in a blue (HSL 200 degrees, 50 %, 40 %), a
 *       hue far from its own brown: blue across its painted layers, with surface shading still
 *       visible. At least 80 % of its changed pixels must carry the blue. A plain multiply of the
 *       texture by the colour fails this check (45 % on the hue under BSL); the mask and tint pass
 *       it.
 *   <li>{@code f15_iris_raptor_removed}: no raptor; the scene without it.
 * </ol>
 *
 * <p>The checks count only the raptor's body pixels ({@link RaptorRecolourScene#body}): the pack's
 * cast shadow on the grass and its edge light are not the raptor and do not change with its colour.
 * The log names how many pixels differ outside the body. The share of changed pixels and the hue
 * checks count only the body pixels bright enough to measure a change (brightest channel 32 of 255
 * or more in the unedited picture); a pack that leaves under a quarter of the body that bright
 * fails as too dark to judge.
 *
 * <p>After each of the first three, two close-ups ({@link RaptorRecolourScene#closeUps}): {@code
 * _head}, where the eyes and teeth keep their own colours in every picture, and {@code _flank},
 * where the body layers retain their surface shading.
 *
 * <p>F1.14 P2, in a world of its own: {@code f114_iris_p2_egg_printer}, {@code _sequencer}, {@code
 * _generator} and {@code _orange_glass} are the four pictures of {@link MachineIdlePictures} under
 * the pack's light. The three undyed machines have their painted colours, with no purple, white or
 * black patch, and the orange panes show the ghost egg behind them.
 */
public final class DinosaurRecolourIrisClientGameTest implements FabricClientGameTest {
    /** The pack's file name, which {@code fabric/build.gradle} sets with the switch. */
    private static final String PACK_PROPERTY = "nublar.clientgametest.iris";

    private static final String UNEDITED = "f15_iris_raptor_unedited";
    private static final String ROLLED = "f15_iris_raptor_rolled_colour";
    private static final String FAR_HUE = "f15_iris_raptor_far_hue";
    private static final String EMPTY = "f15_iris_raptor_removed";

    /** The vanilla test's fixed dark brown, applied to all colour layers. */
    private static final int ROLLED_RGB = 0x462C20;

    private static final float ROLLED_HUE_DEGREES = 19F;

    /** The share of the measurable pixels that the dark rolled brown must change under the pack. */
    private static final double MIN_ROLLED_CHANGED_SHARE = 0.3;

    /**
     * The share of the body that must be bright enough to measure a change; a darker scene fails as
     * too dark to judge, never passes unseen.
     */
    private static final double MIN_MEASURABLE_SHARE = 0.25;

    /** How much darker, in HSL lightness (0 to 1), the dark rolled brown must draw at least. */
    private static final double MIN_ROLLED_DARKENING = 0.03;

    // One tint across six layers reduces contrast between them even when surface shading remains.
    // Round 1 under BSL 10.1.9 measured lightness spread of 0.161 before tint, 0.049 for blue
    // (30.4%) and 0.039 for brown (24.2%). Allow just over two percentage points of variation.
    private static final double MIN_DETAIL_SHARE = 0.28;
    private static final double MIN_ROLLED_DETAIL_SHARE = 0.22;

    /** HSL 200 degrees, 50 %, 40 %. */
    private static final int FAR_RGB = 0x337799;

    private static final float FAR_HUE_DEGREES = 200F;

    /** The pack's sky light shifts a hue more than the vanilla light does. */
    private static final float HUE_TOLERANCE_DEGREES = 15F;

    private static final double MIN_FAR_CHANGED_SHARE = 0.7;
    private static final double MIN_ON_HUE_SHARE = 0.9;

    /** The share of the far blue's changed pixels that must carry the blue. */
    private static final double MIN_FAR_ON_HUE_OF_CHANGED = 0.8;

    /** Iris compiles the pack when the world first draws: up to a minute. */
    private static final int PACK_LOAD_TICKS = 1200;

    private static final WindowSize MACHINE_WINDOW = new WindowSize(1280, 960, 2);

    private static final String IRIS_API = "net.irisshaders.iris.api.v0.IrisApi";

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        String pack = System.getProperty(PACK_PROPERTY, "");
        if (pack.isBlank()) {
            throw new IllegalStateException(
                    "DinosaurRecolourIrisClientGameTest runs only through NUBLAR_IRIS_DIR, which"
                            + " also names its shader pack");
        }
        try (TestSingleplayerContext world =
                context.worldBuilder()
                        .adjustSettings(ClientGameTestScreenshots::configureWorld)
                        .create()) {
            context.waitFor(client -> IrisHook.mode() != RecolourMode.RECOLOUR, PACK_LOAD_TICKS);
            requirePackMode(context, pack);
            float tilt = context.computeOnClient(client -> sunPathRotation());
            RaptorRecolourScene.Setup setup = litSide(tilt);
            Constants.LOG.info(
                    "{} tilts the sun's path by {} degrees: from the {}", pack, tilt, setup);
            photograph(context, world, setup);
            requirePackMode(context, pack);
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            EggPrinterScene scene = new EggPrinterScene(context, world);
            try (Restore _ = scene.studio(MACHINE_WINDOW)) {
                new MachineIdlePictures(scene).take("f114_iris_p2");
                requirePackMode(context, pack);
            }
        }
    }

    private static void requirePackMode(ClientGameTestContext context, String pack) {
        RecolourMode mode = context.computeOnClient(client -> IrisHook.mode());
        if (mode != RecolourMode.PACK_TINT) {
            throw new IllegalStateException(
                    "With Iris and "
                            + pack
                            + " the recolour mode is "
                            + mode
                            + ", not PACK_TINT: the hook failed and took the fallback");
        }
    }

    /**
     * Returns the side of the raptor that the pack's noon sun lights. A pack tilts the sun's path
     * by its sun path rotation t; in Iris's {@code CelestialUniforms} the noon sun then stands at
     * {@code (0, cos t, -sin t)}. Below zero it leans south, above zero north; at zero it is
     * overhead and both flanks get the same light. From the north at noon, MakeUp (-25 degrees)
     * left three quarters of the flank too dark to measure.
     */
    private static RaptorRecolourScene.Setup litSide(float sunPathRotation) {
        return sunPathRotation < 0F
                ? RaptorRecolourScene.Setup.SOUTH
                : RaptorRecolourScene.Setup.NORTH;
    }

    /** Reads the pack's sun path rotation from Iris, which is not on the compile classpath. */
    private static float sunPathRotation() {
        try {
            Class<?> api = Class.forName(IRIS_API);
            Object instance = api.getMethod("getInstance").invoke(null);
            return (Float) api.getMethod("getSunPathRotation").invoke(instance);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Iris has no sun path rotation to read", e);
        }
    }

    private static void photograph(
            ClientGameTestContext context,
            TestSingleplayerContext world,
            RaptorRecolourScene.Setup setup) {
        UUID raptor = RaptorRecolourScene.frozenRaptor(context, world, setup, UNEDITED);
        Path unedited = ClientGameTestScreenshots.capture(context, UNEDITED);
        RaptorRecolourScene.closeUps(context, world, setup, UNEDITED);
        RaptorRecolourScene.colour(context, world, raptor, ROLLED_RGB);
        Path rolled = ClientGameTestScreenshots.capture(context, ROLLED);
        RaptorRecolourScene.closeUps(context, world, setup, ROLLED);
        RaptorRecolourScene.colour(context, world, raptor, FAR_RGB);
        Path far = ClientGameTestScreenshots.capture(context, FAR_HUE);
        RaptorRecolourScene.closeUps(context, world, setup, FAR_HUE);
        RaptorRecolourScene.remove(context, world, raptor);
        Path empty = ClientGameTestScreenshots.capture(context, EMPTY);

        BitSet body = RaptorRecolourScene.body();
        RaptorRecolourScene.requireDrawn(body, unedited, empty);
        RaptorRecolourScene.Counts rolledCounts =
                RaptorRecolourScene.compare(
                        body, unedited, rolled, ROLLED_HUE_DEGREES, HUE_TOLERANCE_DEGREES);
        RaptorRecolourScene.Counts farCounts =
                RaptorRecolourScene.compare(
                        body, unedited, far, FAR_HUE_DEGREES, HUE_TOLERANCE_DEGREES);
        Constants.LOG.info(
                "Iris rolled colour check: {}; far hue check: {}; {} pixels differ outside the"
                        + " body (the pack's cast shadow and edge light)",
                rolledCounts,
                farCounts,
                RaptorRecolourScene.outsideBody(body, unedited, empty));
        if (!rolledCounts.bright(MIN_MEASURABLE_SHARE)) {
            throw new IllegalStateException(
                    "Under the pack the scene is too dark to judge: only "
                            + rolledCounts.measurable()
                            + " of "
                            + rolledCounts.raptorPixels()
                            + " body pixels are bright enough to measure a change");
        }
        boolean rolledShows =
                rolledCounts.changed() >= rolledCounts.measurable() * MIN_ROLLED_CHANGED_SHARE
                        && rolledCounts.lightnessAfter()
                                <= rolledCounts.lightnessBefore() - MIN_ROLLED_DARKENING
                        && rolledCounts.keepsDetail(MIN_ROLLED_DETAIL_SHARE);
        boolean farShows =
                farCounts.shows(MIN_FAR_CHANGED_SHARE, MIN_ON_HUE_SHARE)
                        && farCounts.carriesHue(MIN_FAR_ON_HUE_OF_CHANGED)
                        && farCounts.keepsDetail(MIN_DETAIL_SHARE);
        if (!rolledShows || !farShows) {
            throw new IllegalStateException(
                    "Under the pack the colours do not show: rolled "
                            + rolledCounts
                            + "; far hue "
                            + farCounts);
        }
    }
}
