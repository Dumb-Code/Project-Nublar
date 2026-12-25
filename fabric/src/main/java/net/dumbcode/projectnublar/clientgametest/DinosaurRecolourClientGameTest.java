package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.RaptorRecolourScene.Setup.NORTH;
import static net.dumbcode.projectnublar.clientgametest.RaptorRecolourScene.Setup.SOUTH;

import java.nio.file.Path;
import java.util.BitSet;
import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * A hatched clone shows its rolled natural colour (F1.5 Task 8c, D587), in the scene of {@link
 * RaptorRecolourScene}: one Velociraptor side-on in a frozen world.
 *
 * <ol>
 *   <li>{@code f15_raptor_unedited} matches the golden image of the female's natural coat.
 *   <li>{@code f15_raptor_rolled_colour} shows the six colour layers in dark brown with their
 *       surface shading intact. Eyes and other fixed details keep their original colours.
 *   <li>{@code f15_raptor_far_hue} shows the same six layers in blue (HSL 200 degrees, 50%, 40%).
 *       At least 80% of its changed pixels must carry the blue, with surface shading still visible.
 *   <li>The raptor is removed. The unedited and removed pictures must still give the outline in
 *       {@code f15_raptor_silhouette.png}, from which both recolour tests take the raptor's body
 *       pixels ({@link RaptorRecolourScene#body}).
 * </ol>
 *
 * <p>In each picture the raptor is one pass: its finished skin, with its colours in the texture,
 * and vanilla's render type. The scene checks this before it takes a picture.
 *
 * <p>After each of the first three, two close-ups ({@link RaptorRecolourScene#closeUps}): {@code
 * _head}, where the eyes and teeth keep their own colours in every picture, and {@code _flank},
 * where the body layers retain their surface shading. The same pictures with a shader pack are in
 * {@code DinosaurRecolourIrisClientGameTest}.
 *
 * <p>For {@code f15_raptor_south_unedited}, the camera and the raptor both turn 180 degrees ({@link
 * RaptorRecolourScene.Setup#SOUTH}). The camera now looks north. The same flank still faces the
 * camera with the head on the right. Against {@code f15_raptor_south_removed}, the outline must
 * still match {@code f15_raptor_silhouette.png}.
 */
public final class DinosaurRecolourClientGameTest implements FabricClientGameTest {
    private static final String UNEDITED = "f15_raptor_unedited";
    private static final String ROLLED = "f15_raptor_rolled_colour";
    private static final String FAR_HUE = "f15_raptor_far_hue";
    private static final String SOUTH_UNEDITED = "f15_raptor_south_unedited";
    private static final String SOUTH_EMPTY = "f15_raptor_south_removed";
    private static final String EMPTY = "f15_raptor_removed";

    /**
     * Approximate HSL 19 degrees, 37%, 20%. A fixed dark-brown fixture colour applied uniformly to
     * the female's colour layers to isolate the renderer from the hatch palette roll.
     */
    private static final int ROLLED_RGB = 0x462C20;

    private static final float ROLLED_HUE_DEGREES = 19F;

    /** HSL 200 degrees, 50 %, 40 %: a blue far from the texture's own brown. */
    private static final int FAR_RGB = 0x337799;

    private static final float FAR_HUE_DEGREES = 200F;

    /** The share of the far blue's changed pixels that must carry the blue. */
    private static final double MIN_FAR_ON_HUE_OF_CHANGED = 0.8;

    /** The share of the body that must be bright enough to measure a change. */
    private static final double MIN_MEASURABLE_SHARE = 0.25;

    private static final float HUE_TOLERANCE_DEGREES = 10F;

    /**
     * A brown near the painted colours can leave many measurable pixels close to their original.
     */
    private static final double MIN_ROLLED_CHANGED_SHARE = 0.3;

    /** The far hue must change most lit pixels even with the unpainted eyes, mouth and claws. */
    private static final double MIN_FAR_CHANGED_SHARE = 0.7;

    /** The share of the changed pixels with a hue that must carry the rolled hue. */
    private static final double MIN_ON_HUE_SHARE = 0.9;

    /**
     * Minimum remaining lightness spread. D935 separates the painted regions, so giving every
     * region one target also removes some of the lightness contrast between regions.
     */
    private static final double MIN_DETAIL_SHARE = 0.35;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientGameTestSelection.shouldRun(getClass())) {
            // The templates are older than the shadows of the dinosaurs and show none.
            boolean before =
                    context.computeOnClient(client -> client.options.entityShadows().get());
            context.runOnClient(client -> client.options.entityShadows().set(false));
            try {
                photograph(context);
            } finally {
                context.runOnClient(client -> client.options.entityShadows().set(before));
            }
        }
        ClientGameTestScreenshots.reportMismatches(context);
    }

    private static void photograph(ClientGameTestContext context) {
        try (TestSingleplayerContext world =
                context.worldBuilder()
                        .adjustSettings(ClientGameTestScreenshots::configureWorld)
                        .create()) {
            UUID raptor = RaptorRecolourScene.frozenRaptor(context, world, NORTH, UNEDITED);
            Path unedited =
                    ClientGameTestScreenshots.captureAndCompare(
                            context, UNEDITED, RaptorRecolourScene.RAPTOR, List.of());
            RaptorRecolourScene.closeUps(context, world, NORTH, UNEDITED);
            RaptorRecolourScene.colour(context, world, raptor, ROLLED_RGB);
            Path rolled = ClientGameTestScreenshots.capture(context, ROLLED);
            RaptorRecolourScene.closeUps(context, world, NORTH, ROLLED);
            RaptorRecolourScene.colour(context, world, raptor, FAR_RGB);
            Path far = ClientGameTestScreenshots.capture(context, FAR_HUE);
            RaptorRecolourScene.closeUps(context, world, NORTH, FAR_HUE);
            RaptorRecolourScene.remove(context, world, raptor);
            Path empty = ClientGameTestScreenshots.capture(context, EMPTY);

            checkSouthSilhouette(context, world);
            RaptorRecolourScene.requireSilhouette(unedited, empty);
            BitSet body = RaptorRecolourScene.body();
            RaptorRecolourScene.requireDrawn(body, unedited, empty);
            RaptorRecolourScene.Counts counts =
                    RaptorRecolourScene.compare(
                            body, unedited, rolled, ROLLED_HUE_DEGREES, HUE_TOLERANCE_DEGREES);
            RaptorRecolourScene.Counts farCounts =
                    RaptorRecolourScene.compare(
                            body, unedited, far, FAR_HUE_DEGREES, HUE_TOLERANCE_DEGREES);
            Constants.LOG.info("Rolled colour check: {}; far hue check: {}", counts, farCounts);
            if (!counts.bright(MIN_MEASURABLE_SHARE)) {
                throw new IllegalStateException("The scene is too dark to judge: " + counts);
            }
            if (!counts.shows(MIN_ROLLED_CHANGED_SHARE, MIN_ON_HUE_SHARE)
                    || !counts.keepsDetail(MIN_DETAIL_SHARE)) {
                throw new IllegalStateException("The rolled colour does not show: " + counts);
            }
            if (!farCounts.shows(MIN_FAR_CHANGED_SHARE, MIN_ON_HUE_SHARE)
                    || !farCounts.carriesHue(MIN_FAR_ON_HUE_OF_CHANGED)
                    || !farCounts.keepsDetail(MIN_DETAIL_SHARE)) {
                throw new IllegalStateException("The far blue does not show: " + farCounts);
            }
        }
    }

    /**
     * Photographs the scene from the south ({@link RaptorRecolourScene.Setup#SOUTH}), which the
     * Iris test uses under a pack whose noon sun leans south, and checks that the silhouette
     * template is the raptor's outline there too.
     */
    private static void checkSouthSilhouette(
            ClientGameTestContext context, TestSingleplayerContext world) {
        UUID raptor = RaptorRecolourScene.frozenRaptor(context, world, SOUTH, SOUTH_UNEDITED);
        Path unedited = ClientGameTestScreenshots.capture(context, SOUTH_UNEDITED);
        RaptorRecolourScene.remove(context, world, raptor);
        Path empty = ClientGameTestScreenshots.capture(context, SOUTH_EMPTY);
        RaptorRecolourScene.requireSilhouette(unedited, empty);
    }
}
