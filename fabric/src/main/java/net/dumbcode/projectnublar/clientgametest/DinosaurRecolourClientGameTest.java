package net.dumbcode.projectnublar.clientgametest;

import java.nio.file.Path;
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
 *   <li>Unedited, it must match {@code f15_raptor_unedited.png}, which the renderer from before the
 *       recolour drew: an animal with no colour draws as before.
 *   <li>The hatch's rolled colour goes onto its base layer. The pixels of the raptor must change,
 *       the changed pixels must carry the rolled hue, and the raptor must keep its light and dark
 *       detail: the spread of its lightness stays near the unedited one. The rolled hue is near the
 *       texture's own brown, so the hue alone cannot tell the recolour from the renderer before it,
 *       which multiplied the texture by the colour and so shrinks that spread about 5 times.
 *   <li>The raptor is removed, so the last picture shows which pixels are the raptor's.
 * </ol>
 */
public final class DinosaurRecolourClientGameTest implements FabricClientGameTest {
    private static final String UNEDITED = "f15_raptor_unedited";
    private static final String ROLLED = "f15_raptor_rolled_colour";
    private static final String EMPTY = "f15_raptor_removed";

    /**
     * HSL 19 degrees, 37 %, 20 %: a dark brown inside the female Velociraptor's base palette
     * ({@code velociraptor.json}). A raptor with no gender data is female.
     */
    private static final int ROLLED_RGB = 0x462C20;

    private static final float ROLLED_HUE_DEGREES = 19F;
    private static final float HUE_TOLERANCE_DEGREES = 10F;

    /** The share of the raptor's pixels that the rolled colour must change. */
    private static final double MIN_CHANGED_SHARE = 0.8;

    /** The share of the changed pixels with a hue that must carry the rolled hue. */
    private static final double MIN_ON_HUE_SHARE = 0.9;

    /**
     * The share of the unedited lightness spread that the rolled raptor keeps at least. The
     * recolour measured 0.141 to 0.148; the unedited picture multiplied by this dark brown gives
     * 0.029, about a fifth.
     */
    private static final double MIN_DETAIL_SHARE = 0.6;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientGameTestSelection.shouldRun(getClass())) {
            photograph(context);
        }
        ClientGameTestScreenshots.reportMismatches(context);
    }

    private static void photograph(ClientGameTestContext context) {
        try (TestSingleplayerContext world =
                context.worldBuilder()
                        .adjustSettings(ClientGameTestScreenshots::configureWorld)
                        .create()) {
            UUID raptor = RaptorRecolourScene.frozenRaptor(context, world, UNEDITED);
            Path unedited =
                    ClientGameTestScreenshots.captureAndCompare(
                            context, UNEDITED, RaptorRecolourScene.RAPTOR, List.of());
            RaptorRecolourScene.colour(context, world, raptor, ROLLED_RGB);
            Path rolled = ClientGameTestScreenshots.capture(context, ROLLED);
            RaptorRecolourScene.remove(context, world, raptor);
            Path empty = ClientGameTestScreenshots.capture(context, EMPTY);

            RaptorRecolourScene.Counts counts =
                    RaptorRecolourScene.compare(
                            unedited, rolled, empty, ROLLED_HUE_DEGREES, HUE_TOLERANCE_DEGREES);
            if (!counts.shows(MIN_CHANGED_SHARE, MIN_ON_HUE_SHARE)
                    || !counts.keepsDetail(MIN_DETAIL_SHARE)) {
                throw new IllegalStateException("The rolled colour does not show: " + counts);
            }
            Constants.LOG.info("Rolled colour check: {}", counts);
        }
    }
}
