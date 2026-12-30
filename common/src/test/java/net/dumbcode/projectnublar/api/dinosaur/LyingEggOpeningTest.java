package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.EggOpening.BabyPose;
import net.dumbcode.projectnublar.api.dinosaur.LyingEgg.Opening;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityDimensions;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Exercises both openings of a lying egg against the shipped shells and hatchlings, with the egg on
 * each side and on an edge.
 */
final class LyingEggOpeningTest {
    /** The cracks reach this far out of the shell, a little more where it lies on an edge. */
    private static final float CRACK_BLOCKS = 0.03F / 16;

    private static final float SCALE = 1.5F;
    private static final int PIECES = 7;
    private static final int CAP_PIECES = 3;

    /** The four sides, and an edge near each of them. */
    private static final List<Float> ROLLS = List.of(0F, 90F, 180F, -90F, 37F, 60F, 150F, -470F);

    /** An egg on its edge lies on its side from this tick on: 8 ticks for the fall, then a rock. */
    private static final int FLAT_TICK = 14;

    /** In tick 39 of the page, its frame "Exit": the middle of each piece of a Velociraptor egg. */
    private static final int EXIT_TICK = 39;

    private static final float[][] PAGE_THROUGH_END = {
        {0.385F, 0.250F, -0.288F},
        {0.399F, 0.094F, -0.272F},
        {0.284F, 0.163F, -0.272F},
        {-0.350F, 0.148F, 0.202F},
        {-0.194F, 0.118F, 0.174F},
        {0.196F, 0.239F, 0.151F},
        {0.152F, 0.094F, 0.151F}
    };

    private static final float[][] PAGE_OVER_RIM = {
        {-0.396F, 0.098F, -0.215F},
        {0.396F, 0.098F, -0.200F},
        {0.000F, 0.078F, -0.200F},
        {-0.350F, 0.148F, 0.202F},
        {-0.194F, 0.118F, 0.174F},
        {0.196F, 0.239F, 0.151F},
        {0.152F, 0.094F, 0.151F}
    };

    /** The hatchling of the longest egg goes this far in a tick at most. */
    private static final float MOST_TICK_BLOCKS = 0.08F;

    /** The page turns the whole cap about another point, a third of a pixel beside its middle. */
    private static final float PAGE_TOLERANCE = 0.02F;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** At the hatch nothing jumps, and on each side the shell is in the box of the lying egg. */
    @Test
    void everyPieceStartsAtItsPlaceInTheLyingBox() throws IOException {
        EntityDimensions standing = EntityDimensions.scalable(0.5F, 0.8F);
        for (Identifier model : EggModels.all()) {
            EntityDimensions box = LyingEgg.box(model, SCALE, true, standing);
            for (LyingEggOpening opening : openings()) {
                Matrix4f shell = LyingEgg.pose(model, SCALE, 90, opening.rollDegrees(), 0);
                for (int piece = 0; piece < PIECES; piece++) {
                    Matrix4f start = opening.piecePose(model, piece, 0, SCALE);
                    String name = opening + ", piece " + piece + " of " + model;
                    assertTrue(start.equals(shell, 1.0E-3F), name);
                    if (opening.rollDegrees() % 90 == 0) {
                        assertInBox(start, model, piece, box, name);
                    }
                }
            }
        }
    }

    private static void assertInBox(
            Matrix4f pose, Identifier model, int piece, EntityDimensions box, String name)
            throws IOException {
        float side = box.width() / 2 + SCALE * CRACK_BLOCKS;
        float top = box.height() + SCALE * CRACK_BLOCKS;
        for (Vector3f corner : moved(pose, corners(model, piece))) {
            assertTrue(
                    Math.abs(corner.x) <= side
                            && Math.abs(corner.z) <= side
                            && corner.y >= -SCALE * CRACK_BLOCKS
                            && corner.y <= top,
                    name + " at " + corner);
        }
    }

    /** The whole hatchling is in the closed shell, and at the end it is free of it. */
    @Test
    void theHatchlingStartsInTheShellAndEndsOnTheGroundAheadOfIt() throws IOException {
        for (Look look : looks()) {
            Identifier egg = look.egg();
            float eggScale = look.eggScale();
            JsonArray layers = EggOpeningTest.layers(egg);
            List<Vector3f> body = EggOpeningTest.babyCorners(look.file());
            for (LyingEggOpening opening : openings()) {
                String name = look.file() + ", " + opening;
                Matrix4f shell = LyingEgg.pose(egg, eggScale, 90, opening.rollDegrees(), 0);
                Matrix4f toShell = shell.invert();
                for (Vector3f corner : moved(look.place(opening, 0), body)) {
                    Vector3f inShell = toShell.transformPosition(new Vector3f(corner));
                    assertTrue(
                            EggOpeningTest.isInside(layers, inShell),
                            name + " starts at " + corner + ", in the shell " + inShell);
                }

                float lowest = Float.POSITIVE_INFINITY;
                float topEnd = -EggOpening.height(egg, eggScale) / 2;
                for (Vector3f corner : moved(look.place(opening, LyingEgg.OPEN_TICKS), body)) {
                    lowest = Math.min(lowest, corner.y);
                    assertTrue(corner.z < topEnd, name + " ends at " + corner);
                }
                // The soles of some models are a little below their feet.
                assertEquals(0, lowest, 3.0E-3F, name);
            }
        }
    }

    /** It only ever grows and walks ahead, and stands still at its place from the last tick on. */
    @Test
    void theHatchlingWalksToItsPlaceWithNoStepBack() throws IOException {
        for (Look look : looks()) {
            for (LyingEggOpening opening : openings()) {
                float size = 0;
                double walked = 0;
                for (int tick = 0; tick < LyingEgg.OPEN_TICKS; tick++) {
                    BabyPose pose = look.pose(opening, tick);
                    double way = opening.crawled(tick, look.egg(), look.eggScale());
                    assertTrue(pose.scale() >= size && way >= walked, look + " at tick " + tick);
                    assertTrue(pose.up() >= 0 && pose.tiltDegrees() == 0, look + " " + pose);
                    size = pose.scale();
                    walked = way;
                }
                assertEquals(0, opening.crawled(20, look.egg(), look.eggScale()));
                assertTrue(walked > 0.3 && size > 0.99, look + " walked " + walked);
                BabyPose last = look.pose(opening, LyingEgg.OPEN_TICKS - 0.01F);
                assertEquals(0, last.forward(), 1.0E-3F, look.toString());
                assertEquals(new BabyPose(1, 0, 0, 0), look.pose(opening, 60));
            }
        }
    }

    /** It starts in the shell too, walks no farther than its way and is on its feet at the end. */
    @Test
    void aHatchlingWithAShortWayWaitsAtItsEndWithNoJump() throws IOException {
        for (Look look : looks()) {
            for (LyingEggOpening opening : openings()) {
                float free = look.exit(opening);
                for (float exit : List.of(0F, free / 3, free * 2 / 3)) {
                    String name = look.file() + ", " + opening + ", way " + exit;
                    BabyPose last = look.pose(opening, 0, exit);
                    float start = free + look.pose(opening, 0).forward();
                    assertEquals(start, exit + last.forward(), 0.03F, name);
                    for (int tick = 1; tick < LyingEgg.OPEN_TICKS; tick++) {
                        BabyPose pose = look.pose(opening, tick, exit);
                        assertTrue(pose.forward() <= 0, name + " goes to " + pose.forward());
                        assertNear(last, pose, name + " at tick " + tick);
                        last = pose;
                    }
                    assertNear(last, new BabyPose(1, 0, 0, 0), name + " at the end");
                    assertEquals(0, last.forward(), name);
                }
            }
        }
    }

    private static void assertNear(BabyPose before, BabyPose after, String name) {
        assertEquals(before.forward(), after.forward(), MOST_TICK_BLOCKS, name);
        assertEquals(before.up(), after.up(), MOST_TICK_BLOCKS, name);
        assertEquals(before.scale(), after.scale(), MOST_TICK_BLOCKS, name);
    }

    @Test
    void noPieceGoesIntoTheGroundOrStaysInTheAir() throws IOException {
        for (Identifier model : EggModels.all()) {
            for (int piece = 0; piece < PIECES; piece++) {
                List<Vector3f> corners = corners(model, piece);
                for (LyingEggOpening opening : openings()) {
                    String name = opening + ", piece " + piece + " of " + model;
                    for (int tick = 0; tick <= LyingEgg.OPEN_TICKS; tick++) {
                        float lowest = lowest(opening.piecePose(model, piece, tick, 1), corners);
                        assertTrue(lowest >= -CRACK_BLOCKS, name + " at " + tick + ": " + lowest);
                    }

                    Matrix4f end = opening.piecePose(model, piece, LyingEgg.OPEN_TICKS, 1);
                    assertEquals(end, opening.piecePose(model, piece, 160, 1), name);
                    // The whole cap rests on one of its parts.
                    if (opening.way() == Opening.OVER_RIM || piece >= CAP_PIECES) {
                        assertEquals(0, lowest(end, corners), CRACK_BLOCKS, name);
                    }
                }
            }
        }
    }

    private static float lowest(Matrix4f pose, List<Vector3f> corners) {
        float lowest = Float.POSITIVE_INFINITY;
        Vector3f moved = new Vector3f();
        for (Vector3f corner : corners) {
            lowest = Math.min(lowest, pose.transformPosition(corner, moved).y);
        }
        return lowest;
    }

    /** The cap rolls away in one piece, or its parts go to both sides and leave the rim. */
    @Test
    void theCapStaysWholeOnlyWhenTheEggOpensThroughItsEnd() {
        for (Identifier model : EggModels.all()) {
            for (float roll : ROLLS) {
                var throughEnd = new LyingEggOpening(Opening.THROUGH_END, roll);
                var overRim = new LyingEggOpening(Opening.OVER_RIM, roll);
                Matrix4f cap = throughEnd.piecePose(model, 0, 60, 1);
                boolean hasLeft = false;
                boolean hasRight = false;
                for (int piece = 0; piece < CAP_PIECES; piece++) {
                    assertEquals(cap, throughEnd.piecePose(model, piece, 60, 1));
                    float before = middle(overRim, model, piece, 0).x;
                    float after = middle(overRim, model, piece, 60).x;
                    hasLeft |= after < before - 0.1F;
                    hasRight |= after > before + 0.1F;
                }
                // With the half of the cap on top, that half goes to the right alone.
                boolean hasLid = roll == 180 || roll == 150;
                assertEquals(!hasLid, hasLeft, "a part to the left of " + overRim);
                assertTrue(hasRight, "no part to the right of " + overRim);
            }
        }
    }

    /** It falls to the nearest side, and from there on it opens as an egg that lay on that side. */
    @Test
    void anEggOnItsEdgeOpensLikeOneOnItsSide() {
        for (Opening way : Opening.values()) {
            for (float side : List.of(-90F, 0F, 90F, 180F)) {
                var flat = new LyingEggOpening(way, side);
                for (float edge : List.of(-44F, 30F)) {
                    var tilted = new LyingEggOpening(way, side + edge);
                    for (int piece = 0; piece < PIECES; piece++) {
                        Matrix4f first = tilted.piecePose(EggModels.TALL_3, piece, 0, 1);
                        assertFalse(
                                first.equals(flat.piecePose(EggModels.TALL_3, piece, 0, 1), 0.1F));
                        for (int tick = FLAT_TICK; tick <= LyingEgg.OPEN_TICKS; tick++) {
                            Matrix4f expected = flat.piecePose(EggModels.TALL_3, piece, tick, 1);
                            Matrix4f actual = tilted.piecePose(EggModels.TALL_3, piece, tick, 1);
                            assertTrue(expected.equals(actual, 1.0E-5F), tilted + " at " + tick);
                        }
                    }
                }
            }
        }
    }

    /** The numbers come from the page's own code. */
    @Test
    void thePiecesAreWhereThePageHasThemInItsFrameExit() throws IOException {
        assertPage(new LyingEggOpening(Opening.THROUGH_END, 0), PAGE_THROUGH_END);
        assertPage(new LyingEggOpening(Opening.OVER_RIM, 0), PAGE_OVER_RIM);
        // The page knows the length of the baby. The game takes a mean, so it starts smaller.
        Look raptor = Look.of("velociraptor", 5.174F, 3.490F, 0.6F);
        var throughEnd = new LyingEggOpening(Opening.THROUGH_END, 0);
        assertEquals(0.725F, raptor.pose(throughEnd, EXIT_TICK).scale(), 0.02F);
        var overRim = new LyingEggOpening(Opening.OVER_RIM, 0);
        assertEquals(0.801F, raptor.pose(overRim, EXIT_TICK).scale(), 0.001F);
    }

    private static void assertPage(LyingEggOpening opening, float[][] middles) {
        for (int piece = 0; piece < PIECES; piece++) {
            Vector3f middle = middle(opening, EggModels.VELOCIRAPTOR, piece, EXIT_TICK);
            Vector3f expected = new Vector3f(middles[piece]);
            assertEquals(
                    0,
                    middle.distance(expected),
                    PAGE_TOLERANCE,
                    opening + ", piece " + piece + " at " + middle);
        }
    }

    private static List<LyingEggOpening> openings() {
        List<LyingEggOpening> openings = new ArrayList<>();
        for (Opening way : Opening.values()) {
            for (float roll : ROLLS) {
                openings.add(new LyingEggOpening(way, roll));
            }
        }
        return openings;
    }

    private static Vector3f middle(
            LyingEggOpening opening, Identifier model, int piece, float ticks) {
        var centre = EggOpening.shell(model).pieces().get(piece).center();
        return opening.piecePose(model, piece, ticks, 1)
                .transformPosition(
                        new Vector3f(
                                (float) centre.x() / 16,
                                (float) centre.y() / 16,
                                (float) centre.z() / 16));
    }

    private static List<Vector3f> corners(Identifier model, int piece) throws IOException {
        return EggOpeningTest.corners(EggOpening.pieceItemModel(model, piece));
    }

    private static List<Vector3f> moved(Matrix4f pose, List<Vector3f> corners) {
        List<Vector3f> moved = new ArrayList<>(corners.size());
        for (Vector3f corner : corners) {
            moved.add(pose.transformPosition(new Vector3f(corner)));
        }
        return moved;
    }

    /** Returns the models of all hatchlings. */
    private static List<Look> looks() throws IOException {
        // MODEL_REACH, MODEL_TOP and ADULT_SCALE_OFFSET of each species.
        return List.of(
                Look.of("triceratops", 2.945F, 2.267F, 1.32F),
                Look.of("brachiosaurus", 5.176F, 8.219F, 1.51F),
                Look.of("velociraptor", 5.174F, 3.490F, 0.6F),
                Look.of("dilophosaurus", 4.915F, 4.248F, 0.84F),
                Look.of("gallimimus", 2.950F, 3.301F, 1F),
                Look.of("parasaurolophus", 3.362F, 2.489F, 1.731F),
                Look.of("tyrannosaurus_rex", 6.194F, 4.023F, 1F),
                Look.of("tyrannosaurus_rex_male", 6.194F, 4.023F, 4F / 4.14F),
                Look.of("velociraptor_sorna", 5.174F, 3.515F, 2.1F / 3.515F),
                Look.of("brachiosaurus_sorna", 5.0285F, 7.768F, 12.43F / 7.768F));
    }

    /**
     * One model of a hatchling and its shell.
     *
     * @param file the name of the model file
     * @param bounds the turning diameter and the height of the model, in blocks
     * @param scale the size of the hatchling against the model
     * @param egg the model of the shell
     * @param eggScale the size of the shell against its model
     */
    private record Look(
            String file, EntityDimensions bounds, float scale, Identifier egg, float eggScale) {
        static Look of(String file, float reach, float top, float adultOffset) throws IOException {
            String species = file.replace("_male", "").replace("_sorna", "");
            SpeciesData.Look shipped = SpeciesDataCodecTest.shipped(species).look();
            EntityDimensions base = EntityDimensions.scalable(2 * reach, top);
            return new Look(
                    file,
                    EggOpening.hatchlingBounds(Constants.modLoc(file), base),
                    (float) (adultOffset * EggOpeningTest.HATCHLING_SIZE),
                    shipped.eggModel().orElseThrow(),
                    shipped.eggScale());
        }

        /** Returns how far ahead of the egg the hatchling stands when its way was free. */
        float exit(LyingEggOpening opening) {
            return opening.exitBlocks(egg, eggScale, bounds, scale);
        }

        BabyPose pose(LyingEggOpening opening, float ticks) {
            return pose(opening, ticks, exit(opening));
        }

        BabyPose pose(LyingEggOpening opening, float ticks, float exit) {
            return opening.baby(ticks, egg, eggScale, bounds, scale, exit);
        }

        /** Returns where the pixels of the hatchling are, in blocks from the lying egg. */
        Matrix4f place(LyingEggOpening opening, float ticks) {
            BabyPose pose = pose(opening, ticks);
            float ahead = exit(opening) + pose.forward();
            return new Matrix4f()
                    .translation(0, pose.up(), -ahead)
                    .scale(pose.scale() * scale / 16);
        }
    }
}
