package net.dumbcode.projectnublar.clientgametest;

import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * The looks of the dinosaurs: every skin set, the pigment looks, the mixed raptors, and the
 * animated preview of the Edit page. One adult after another stands side-on at noon, with its head
 * at the right, on flat ground under a blue sky. Each picture {@code f24_tile_...} is one place of
 * a sheet; look at the sheets.
 *
 * <ul>
 *   <li>{@code f24_looks_sets}: the female at the left and the male at the right of each set. From
 *       the top: Tyrannosaurus; Velociraptor base and Sorna; Dilophosaurus base and JPTG;
 *       Gallimimus base and JW; Triceratops base and Sorna; Brachiosaurus base and Sorna. Every
 *       animal is whole and has a pattern. No part is grey, black all over, see-through or checked
 *       in pink. The Sorna Velociraptor and the Sorna Brachiosaurus have other bodies than those
 *       above them. Each Triceratops has one set of horns, and only the males have yellow tips.
 *   <li>{@code f24_looks_jptg}: the JPTG female at the left, the male at the right: the same
 *       pattern in slightly paler colours.
 *   <li>{@code f24_looks_triceratops_mark}: a Triceratops beside a post of three blocks, one light
 *       between two grey ones. Its highest point is level with the top of the post, or less than a
 *       tenth of a block beside it: the animal breathes.
 *   <li>{@code f24_looks_pigment_tyrannosaurus}, {@code f24_looks_pigment_gallimimus}: the male
 *       with each condition. With {@code _beside} the approved sheet is at the left, and each
 *       animal has the same place in both. The Tyrannosaurus sheet of the game has two more at its
 *       end, an abundant one and a chimera; the first place of the Gallimimus sheet is empty. The
 *       colours are those of the approved sheet, the light differs. The eye of each is easy to
 *       find. The pale animals are white, cream or pink and never blue. The patches of the piebald,
 *       the vitiligo and the chimera need not lie where the older sheet has them. The chimera has
 *       another eye at each side: the one that the picture shows is its right one, and it is light
 *       blue.
 *   <li>{@code f24_looks_patterns}: a male Tyrannosaurus from the side, and its head under each.
 *       First two rows: unchanged, extremities, splashes, rounded spots. Last two rows: mottled,
 *       frosting at a quarter of its spread, frosting at its end, face first. The shapes are those
 *       of {@code docs/mockups/2026-12-21-pigment-patterns-approved.png}. The edges are ragged, go
 *       on across the joints of the body, and there are no single square blocks.
 *   <li>{@code f24_looks_raptors}: eight male Velociraptors. The first four have the Nublar body,
 *       the others the Sorna body. In each four, the first two have their own crest and the last
 *       two the other one; the right one of each pair has quills on its head or neck. No animal has
 *       two crests or a hole where a crest was.
 *   <li>{@code f24_looks_bred_young}: a grown Brachiosaurus with layers of both sets, whole, with
 *       no hole and no layer out of its place.
 *   <li>{@code f24_looks_resting_sorna}: a Sorna Velociraptor that lies on the ground.
 *   <li>{@code f24_looks_preview_female}, {@code f24_looks_preview_male}: the Edit page of the
 *       Sequencer with the female and then the male Tyrannosaurus beside the player, whole and in
 *       the middle of a slow movement. The male has another skin and other bumps on its head.
 * </ul>
 */
public final class LooksClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        // Each fault is in the log once. One of an earlier test would hide it from this one.
        context.runOnClient(_ -> RenderNotices.clear());
        try (LogLines log = LogLines.start();
                TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            StillAnimalScene scene = new StillAnimalScene(context, world);
            LookStudio studio = new LookStudio(scene);
            LookPreviews previews = new LookPreviews(studio);
            try (Restore _ = scene.eggs.processor.window(LookStudio.TILE);
                    Restore _ = scene.noHud()) {
                LookSets sets = new LookSets(studio);
                sets.twoTyrannosaurusDiffer();
                sets.eachSetDrawsItsOwnFiles();
                sets.eightMaleRaptorsHaveOneCrest();
                sets.aBredYoungMixesItsParents();
                sets.aRestingSornaRaptorStaysDown();
                LookPigments pigments = new LookPigments(studio);
                pigments.eachConditionHasItsOwnSkin();
                pigments.eachPatternHasItsOwnSkin();
                pigments.oneEyeOfAChimeraHasAnotherColour();
                pigments.aCarrierLooksNormal();
                previews.aTallerAnimalIsDrawnAndCulledTaller();
                previews.aChangeOfTheSexStartsTheClipAgain();
            }
            previews.thePreviewShowsTheGenome();
            for (String fault :
                    new String[] {
                        "Error while rendering GeckoLib model",
                        "Broken skin set",
                        "Missing pigment table",
                        "Missing skin layer for the drawn model"
                    }) {
                scene.check(log.with(fault).isEmpty(), "In the log: " + log.with(fault));
            }
            scene.report();
        }
    }
}
