package net.dumbcode.projectnublar.client.renderer.mask;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class PatchMaskTest {
    private static final int STEPS = 16;

    /** Each pattern with the ends of the seed count and coverage that it is rolled at. */
    private static final List<Range> PATTERNS =
            List.of(
                    new Range(PatchKind.EXTREMITIES, 3, 7, 0.50, 0.75),
                    new Range(PatchKind.SPLASHES, 12, 30, 0.12, 0.30),
                    new Range(PatchKind.ROUNDED_SPOTS, 10, 25, 0.60, 0.80),
                    new Range(PatchKind.MOTTLED, 40, 100, 0.45, 0.70),
                    new Range(PatchKind.FROSTING, 100, 255, 0.20, 0.45),
                    new Range(PatchKind.FACE_FIRST, 5, 12, 0.08, 0.25));

    private static final ModelSurface ANIMAL = BoxAnimal.surface();
    private static final Occupancy EYES = BoxAnimal.eyes(ANIMAL);

    private record Range(
            PatchKind kind, int fewest, int most, double leastCoverage, double mostCoverage) {}

    @Test
    void twoSeedsNeverGiveTheSameLayout() {
        for (Range range : PATTERNS) {
            Set<List<Integer>> layouts = new HashSet<>();
            for (long seed = 0; seed < 1000; seed++) {
                PatchMask mask = mask(range.kind, seed, range.fewest, range.leastCoverage);
                List<Integer> layout = Arrays.stream(strengths(ANIMAL, mask)).boxed().toList();
                assertTrue(layouts.add(layout), range.kind + " repeats a layout at seed " + seed);
            }
        }
    }

    @Test
    void oneSeedAlwaysGivesTheSameLayout() {
        for (PatchKind kind : PatchKind.values()) {
            assertArrayEquals(
                    strengths(ANIMAL, mask(kind, 5, 8, 0.4)),
                    strengths(BoxAnimal.surface(), mask(kind, 5, 8, 0.4)));
        }
    }

    @Test
    void theCoverageIsWithinTwoPointsOfTheRolledValue() throws IOException {
        for (Range range : PATTERNS) {
            for (long seed = 0; seed < 20; seed++) {
                assertCoverage(ANIMAL, EYES, range, seed);
            }
        }
        for (String model : List.of("tyrannosaurus_rex_male", "gallimimus", "brachiosaurus")) {
            ModelSurface surface = ShippedSurface.of(model);
            Occupancy eyes = shippedEyes(model);
            for (Range range : PATTERNS) {
                assertCoverage(surface, eyes, range, 11);
            }
        }
    }

    @Test
    void everyEdgeLiesOnTheBlockGrid() {
        for (PatchKind kind : PatchKind.values()) {
            PatchMask mask = mask(kind, 3, 9, 0.4);
            for (int v = 0; v < BoxAnimal.SKIN; v++) {
                for (int u = 0; u < BoxAnimal.SKIN; u++) {
                    int corner = v / 4 * 4 * BoxAnimal.SKIN + u / 4 * 4;
                    assertEquals(mask.strengthAt(corner), mask.strengthAt(v * BoxAnimal.SKIN + u));
                }
            }
        }
    }

    @Test
    void aPatchCrossesACubeJoin() {
        // The left side and the top meet at the edge x = -6, y = 24 of the body, and at the edge
        // x = -4, y = 26 of the head, where a face first patch lies.
        for (Range range : PATTERNS) {
            if (range.kind == PatchKind.FACE_FIRST) {
                assertCrosses(range, "head", new int[] {4, 26, -34, -24});
            } else {
                assertCrosses(range, "body", new int[] {6, 24, -15, 16});
            }
        }
    }

    /** {@code edge}: how far left and how high the edge is, and its two ends on z, in units. */
    private static void assertCrosses(Range range, String bone, int[] edge) {
        int all = 0;
        int same = 0;
        int joined = 0;
        for (long seed = 0; seed < 40; seed++) {
            // At its highest coverage the frosting touches every block, so half have the lowest.
            double coverage = seed % 2 == 0 ? range.leastCoverage : range.mostCoverage;
            PatchMask mask = mask(range.kind, seed, range.most, coverage);
            for (int z = edge[2]; z < edge[3]; z++) {
                int below = edge[1] * 16 - 8;
                int inward = 8 - edge[0] * 16;
                int side = strengthNear(mask, bone, -edge[0] * 16, below, z * 16 + 8);
                int top = strengthNear(mask, bone, inward, edge[1] * 16, z * 16 + 8);
                all++;
                same += (side > 0) == (top > 0) ? 1 : 0;
                joined += side > 0 && top > 0 ? 1 : 0;
            }
        }
        String found = "%s: %d joined, %d the same, of %d".formatted(range.kind, joined, same, all);
        assertTrue(same > all * 8 / 10, found);
        assertTrue(joined > 0 && joined < all, found);
    }

    @Test
    void aLaterVitiligoStepHoldsEveryBlockOfAnEarlierOne() {
        for (PatchKind kind : List.of(PatchKind.FROSTING, PatchKind.FACE_FIRST)) {
            PatchMask mask = mask(kind, 21, 9, 0.24);
            int[] before = strengths(ANIMAL, mask.atStep(0, STEPS));
            assertEquals(0, Arrays.stream(before).max().orElseThrow());
            for (int step = 1; step <= STEPS; step++) {
                int[] now = strengths(ANIMAL, mask.atStep(step, STEPS));
                int grown = 0;
                for (int i = 0; i < now.length; i++) {
                    if (before[i] > 0) {
                        assertTrue(now[i] >= before[i], kind + " fades at step " + step);
                    } else if (now[i] > 0) {
                        grown++;
                    }
                }
                assertTrue(grown > 0, kind + " does not spread at step " + step);
                before = now;
            }
            assertArrayEquals(strengths(ANIMAL, mask), before);
        }
        PatchMask mask = mask(PatchKind.FROSTING, 21, 9, 0.24);
        assertThrows(IllegalArgumentException.class, () -> mask.atStep(17, STEPS));
    }

    @Test
    void theTwoHalvesOfANoseToTailSplitAreMirrorSides() {
        int[] second = strengths(ANIMAL, mask(PatchKind.SPLIT_LENGTH, 8, 0, 0));
        Map<String, Integer> byPlace = new HashMap<>();
        for (int i = 0; i < ANIMAL.size(); i++) {
            byPlace.merge(place(i, 1), second[i], Math::max);
        }
        for (int i = 0; i < ANIMAL.size(); i++) {
            assertNotEquals(0, ANIMAL.point(0, i));
            // Two faces can touch at one place, so the test asks the place and not the block.
            int mirror = byPlace.get(place(i, -1));
            assertEquals(255, second[i] + mirror, "at " + place(i, 1));
        }
    }

    @Test
    void theAngleOfASlantedSplitTurnsItFromLengthToAcross() {
        int[] length = strengths(ANIMAL, mask(PatchKind.SPLIT_LENGTH, 8, 0, 0));
        int[] across = strengths(ANIMAL, mask(PatchKind.SPLIT_ACROSS, 8, 0, 0));
        assertArrayEquals(length, slanted(0));
        assertArrayEquals(across, slanted(90));
        assertFalse(Arrays.equals(length, slanted(45)));
        assertFalse(Arrays.equals(across, slanted(45)));

        // Across: all of the snout is one half and all of the tail tip the other.
        int[] snout = strengthsOf(across, "snout1");
        int[] tail = strengthsOf(across, "tail3");
        assertEquals(1, Arrays.stream(snout).distinct().count());
        assertEquals(1, Arrays.stream(tail).distinct().count());
        assertEquals(255, snout[0] + tail[0]);
    }

    @Test
    void aPatchworkGivesLargeCubesToBothHalves() {
        for (long seed = 0; seed < 50; seed++) {
            PatchMask mask = mask(PatchKind.PATCHWORK, seed, 0, 0);
            double second = coverage(ANIMAL, mask);
            assertTrue(second > 0.35 && second < 0.75, "the second half is " + second);
            // The body is 88 units long, so a cube is 8.75 units wide (140 steps),
            // counted from the box's corner.
            int[] strengths = strengths(ANIMAL, mask);
            Map<List<Integer>, Integer> cubes = new HashMap<>();
            for (int i = 0; i < strengths.length; i++) {
                List<Integer> cube =
                        List.of(
                                (ANIMAL.point(0, i) + 8 * 16) / 140,
                                ANIMAL.point(1, i) / 140,
                                (ANIMAL.point(2, i) + 42 * 16) / 140);
                assertEquals(strengths[i], cubes.computeIfAbsent(cube, _ -> strengths(mask, cube)));
            }
        }
    }

    @Test
    void faceFirstRingsBothEyesOfAModelWithNoEyeBone() throws IOException {
        for (long seed = 0; seed < 20; seed++) {
            PatchMask mask = mask(PatchKind.FACE_FIRST, seed, 5, 0.08);
            for (int side : new int[] {-1, 1}) {
                // The eye is one block, and the test animal a small one: its ring is a block wide.
                for (int[] step : new int[][] {{0, 0}, {-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
                    int y = (23 + step[0]) * 16 + 8;
                    int z = (-32 + step[1]) * 16 + 8;
                    assertEquals(255, strengthNear(mask, "head", side * 4 * 16, y, z));
                }
            }
        }

        // The real eyes of the Tyrannosaurus, which are painted on two bones named newcube.
        ModelSurface rex = ShippedSurface.of("tyrannosaurus_rex_male");
        Occupancy eyes = shippedEyes("tyrannosaurus_rex_male");
        PatchMask mask = PatchMask.of(rex, eyes, PatchKind.FACE_FIRST, 4, 5, 0.08, 0);
        int left = 0;
        int right = 0;
        for (int texel = 0; texel < 1024 * 1024; texel++) {
            if (eyes.contains(texel)) {
                int block = texel / 1024 / 4 * 256 + texel % 1024 / 4;
                for (int near : new int[] {block, block - 1, block + 1, block - 256, block + 256}) {
                    int i = rex.find(near);
                    if (i >= 0 && rex.boneOf(i).startsWith("newcube")) {
                        assertEquals(255, mask.strengthAt(near / 256 * 4096 + near % 256 * 4));
                        left += rex.point(0, i) < 0 ? 1 : 0;
                        right += rex.point(0, i) > 0 ? 1 : 0;
                    }
                }
            }
        }
        assertTrue(left > 50 && right > 50, left + " left and " + right + " right");
    }

    @Test
    void faceFirstSpreadsFromTheFaceBackward() {
        int head = 0;
        int rear = 0;
        for (long seed = 0; seed < 20; seed++) {
            int[] white = strengths(ANIMAL, mask(PatchKind.FACE_FIRST, seed, 8, 0.12));
            head += share(white, i -> ANIMAL.point(2, i) < -24 * 16, 255, 255);
            rear += share(white, i -> ANIMAL.point(2, i) > 0, 255, 255);
        }
        assertTrue(head > 20 * 50, "the head is white to " + head / 20 + " %");
        assertEquals(0, rear);
    }

    @Test
    void extremitiesAreWhiteOnFeetBellyFaceAndTailTip() {
        int feet = 0;
        int belly = 0;
        int face = 0;
        int tailTip = 0;
        int back = 0;
        for (long seed = 0; seed < 50; seed++) {
            int[] white = strengths(ANIMAL, mask(PatchKind.EXTREMITIES, seed, 5, 0.6));
            feet += share(white, i -> ANIMAL.boneOf(i).startsWith("foot"), 255, 255);
            belly += share(white, i -> isUnder(i, "chest", 9), 255, 255);
            face += share(white, i -> ANIMAL.boneOf(i).equals("snout1"), 255, 255);
            tailTip += share(white, i -> ANIMAL.point(2, i) > 42 * 16, 255, 255);
            back += share(white, i -> isTop(i, "body", 23), 255, 255);
        }
        assertAtLeast(90, feet / 50);
        assertAtLeast(90, belly / 50);
        assertAtLeast(90, face / 50);
        assertAtLeast(90, tailTip / 50);
        assertTrue(back / 50 < 30, "the back is white to " + back / 50 + " %");
    }

    @Test
    void roundedSpotsKeepTheLowerLegsDark() {
        int feet = 0;
        int rest = 0;
        for (long seed = 0; seed < 50; seed++) {
            int[] white = strengths(ANIMAL, mask(PatchKind.ROUNDED_SPOTS, seed, 15, 0.7));
            feet += share(white, i -> ANIMAL.boneOf(i).startsWith("foot"), 0, 0);
            rest += share(white, i -> !ANIMAL.boneOf(i).startsWith("foot"), 0, 0);
        }
        assertAtLeast(80, feet / 50);
        assertTrue(rest / 50 < 30, "the rest is dark to " + rest / 50 + " %");
    }

    @Test
    void mottledKeepsDarkOnChestAndTailTop() {
        int chest = 0;
        int rear = 0;
        int tailTop = 0;
        int tailBelow = 0;
        for (long seed = 0; seed < 100; seed++) {
            int[] white = strengths(ANIMAL, mask(PatchKind.MOTTLED, seed, 60, 0.55));
            chest += share(white, i -> isFlank(i) && ANIMAL.point(2, i) < -8 * 16, 0, 0);
            rear += share(white, i -> isFlank(i) && ANIMAL.point(2, i) > 8 * 16, 0, 0);
            tailTop += share(white, i -> isTop(i, "tail1", 22), 0, 0);
            tailBelow += share(white, i -> isUnder(i, "tail1", 16), 0, 0);
        }
        assertTrue(chest > rear + 1000, chest + " against " + rear);
        assertTrue(tailTop > tailBelow + 2000, tailTop + " against " + tailBelow);
    }

    @Test
    void splashesHaveSolidCoresWithAHalfPaleRing() {
        int[] white = strengths(ANIMAL, mask(PatchKind.SPLASHES, 6, 14, 0.25));
        assertArrayEquals(
                new int[] {0, 64, 102, 128, 255},
                Arrays.stream(white).distinct().sorted().toArray());
        // Of the touched blocks 14 in 100 are full: a small core in a wide pale ring.
        long touched = Arrays.stream(white).filter(strength -> strength > 0).count();
        long full = Arrays.stream(white).filter(strength -> strength == 255).count();
        assertEquals(0.14, (double) full / touched, 0.01);
        // Hardly a core touches the bare coat.
        int beside = 0;
        int bare = 0;
        for (int i = 0; i < white.length; i++) {
            for (int j = 0; white[i] == 255 && j < white.length; j++) {
                if (distanceSquared(i, j) <= 16 * 16) {
                    beside++;
                    bare += white[j] == 0 ? 1 : 0;
                }
            }
        }
        assertTrue(bare * 20 < beside, bare + " bare of " + beside);
    }

    @Test
    void frostingIsAWideLightFieldWithFullClustersOnHeadAndNeck() {
        int front = 0;
        int rest = 0;
        for (long seed = 0; seed < 50; seed++) {
            int[] white = strengths(ANIMAL, mask(PatchKind.FROSTING, seed, 177, 0.32));
            for (int strength : white) {
                assertTrue(Set.of(0, 51, 77, 102, 128, 191, 255).contains(strength));
            }
            int field = share(white, _ -> true, 51, 128);
            assertTrue(field > 50, "the light field covers only " + field + " %");
            front += share(white, i -> ANIMAL.point(2, i) < -16 * 16, 255, 255);
            rest += share(white, i -> ANIMAL.point(2, i) > -16 * 16, 255, 255);
        }
        assertTrue(front > 2 * rest, front + " on head and neck, " + rest + " on the rest");
    }

    @Test
    void aModelWithNoNamedBoneStillHasEveryPattern() {
        List<ModelSurface.Face> faces =
                ANIMAL.faces().stream()
                        .map(face ->
                                new ModelSurface.Face(
                                        "part",
                                        face.corners(),
                                        face.u0(),
                                        face.v0(),
                                        face.u1(),
                                        face.v1()))
                        .toList();
        ModelSurface plain = ModelSurface.of(faces, Map.of(), BoxAnimal.SKIN, BoxAnimal.GRID);
        for (Range range : PATTERNS) {
            assertCoverage(plain, EYES, range, 2);
        }
    }

    @Test
    void aModelWithNoFaceHasAnEmptyMask() {
        ModelSurface empty = ModelSurface.of(List.of(), Map.of(), BoxAnimal.SKIN, BoxAnimal.GRID);
        for (PatchKind kind : PatchKind.values()) {
            PatchMask mask = PatchMask.of(empty, EYES, kind, 1, 5, 0.5, 30);
            assertEquals(0, mask.strengthAt(0));
        }
    }

    @Test
    void fullGrowthAddsHalfTheAreaOfEachPattern() throws IOException {
        SparseLayer stripes = stripes();
        for (long seed = 0; seed < 10; seed++) {
            SparseLayer grown = grown(ANIMAL, stripes, 1.0, seed);
            assertEquals(1.5, (double) grown.size() / stripes.size(), 0.01);
        }
        assertEquals(1.1, (double) grown(ANIMAL, stripes, 0.2, 1).size() / stripes.size(), 0.01);

        ModelSurface rex = ShippedSurface.of("tyrannosaurus_rex_male");
        for (String name : List.of("pattern", "back", "yellow")) {
            SparseLayer layer =
                    SparseLayer.of(
                            ShippedSurface.layer("tyrannosaurus_rex/male/" + name), 1024, 1024);
            long before = texelsOn(rex, layer);
            long after = texelsOn(rex, grown(rex, layer, 1.0, 3));
            assertEquals(1.5, (double) after / before, 0.01, name);
        }
    }

    @Test
    void grownStripesKeepTheirPaintAndGrowBesideIt() {
        SparseLayer stripes = stripes();
        SparseLayer grown = grown(ANIMAL, stripes, 0.5, 9);
        Map<Integer, Integer> colours = new HashMap<>();
        for (int i = 0; i < grown.size(); i++) {
            colours.put(grown.index(i), grown.argb(i));
        }
        for (int i = 0; i < stripes.size(); i++) {
            assertEquals(stripes.argb(i), colours.get(stripes.index(i)));
        }

        // The stripes are three units wide and eight apart: new paint lies within three units of
        // one
        // and has the colour of that one.
        for (int i = 0; i < ANIMAL.size(); i++) {
            Integer colour = colours.get(texel(ANIMAL, i));
            if (colour != null) {
                int unit = Math.floorDiv(ANIMAL.point(2, i), 16);
                int past = Math.floorMod(unit, 8);
                assertTrue(past <= 5 || past == 7, "paint at " + past + " past a stripe");
                int stripe = Math.floorDiv(past == 7 ? unit + 1 : unit, 8);
                int beside = past == 5 ? stripe + 1 : stripe;
                assertTrue(
                        colour == stripeColour(stripe) || colour == stripeColour(beside),
                        "the paint of a far stripe at " + place(i, 1));
            }
        }
        assertSame(stripes, grown(ANIMAL, stripes, 0, 9));
    }

    @Test
    void aPatternThatFillsTheBodyStopsAtItsEdges() {
        int[] argb = new int[BoxAnimal.SKIN * BoxAnimal.SKIN];
        for (int i = 0; i < ANIMAL.size(); i++) {
            if (i % 10 != 0) {
                BoxAnimal.fill(argb, ANIMAL.block(i), 0xFF102030);
            }
        }
        SparseLayer layer = SparseLayer.of(argb, BoxAnimal.SKIN, BoxAnimal.SKIN);
        assertEquals(ANIMAL.size() * 16, grown(ANIMAL, layer, 1.0, 1).size());

        SparseLayer blank = SparseLayer.of(new int[argb.length], BoxAnimal.SKIN, BoxAnimal.SKIN);
        assertEquals(0, grown(ANIMAL, blank, 1.0, 1).size());
    }

    /** The left arm lies on the side of the body, so the stripes beside it reach it first. */
    @Test
    void noPaintGrowsOntoABoneThatTheLookDoesNotDraw() {
        Occupancy arm = Occupancy.ofBones(ANIMAL, Set.of("bicepLeft"));
        SparseLayer stripes = stripes().without(arm);
        Occupancy look = drawn(ANIMAL, bone -> !bone.equals("bicepLeft"));

        for (long seed = 0; seed < 10; seed++) {
            SparseLayer onEveryBone = grown(ANIMAL, stripes, 1.0, seed);
            assertTrue(texelsIn(arm, onEveryBone) > 0, "an arm that the look draws has stripes");

            SparseLayer grown = PatchMask.grown(ANIMAL, stripes, look, 1.0, seed);
            assertEquals(0, texelsIn(arm, grown));
            assertEquals(1.5, (double) grown.size() / stripes.size(), 0.01, "it grows elsewhere");
        }
    }

    /**
     * Two approved skins. The male Tyrannosaurus draws every bone, and the bones that the
     * Triceratops leaves out, its other horns, are too far from its pattern.
     */
    @Test
    void thePatternsOfTheTyrannosaurusAndTheTriceratopsGrowAsWithEveryBoneDrawn()
            throws IOException {
        assertGrowsAsWithEveryBone(
                "tyrannosaurus_rex_male",
                "tyrannosaurus_rex/male/",
                "base yellow back belly pattern feet mouth teeth eyes nostrils claws");
        assertGrowsAsWithEveryBone(
                "triceratops",
                "triceratops/male/",
                "base midtone darkercolor pattern head brown spots toes mouth eyesockets nostrils"
                        + " eyes horn1");
    }

    /** {@code layers}: the names of the layers that the look draws. */
    private static void assertGrowsAsWithEveryBone(String model, String folder, String layers)
            throws IOException {
        ModelSurface surface = ShippedSurface.of(model);
        int size = ShippedSurface.SKIN;
        int[] painted = new int[size * size];
        for (String name : layers.split(" ")) {
            int[] layer = ShippedSurface.layer(folder + name);
            Arrays.setAll(painted, texel -> painted[texel] | layer[texel]);
        }
        Occupancy look = Occupancy.of(painted, size, size);
        SparseLayer pattern = SparseLayer.of(ShippedSurface.layer(folder + "pattern"), size, size);

        for (long seed : new long[] {3, 21}) {
            assertArrayEquals(
                    argbOf(grown(surface, pattern, 1.0, seed)),
                    argbOf(PatchMask.grown(surface, pattern, look, 1.0, seed)),
                    model + " at seed " + seed);
        }
    }

    @Test
    void badNumbersAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> mask(PatchKind.SPLASHES, 1, 0, 0.2));
        assertThrows(IllegalArgumentException.class, () -> mask(PatchKind.SPLASHES, 1, 5, 1.2));
        assertThrows(IllegalArgumentException.class, () -> grown(ANIMAL, stripes(), -0.1, 1));
        Occupancy smaller = Occupancy.of(new int[16], 4, 4);
        assertThrows(
                IllegalArgumentException.class,
                () -> PatchMask.grown(ANIMAL, stripes(), smaller, 1, 1));
    }

    /** The grown layer of a look that draws every bone of the model. */
    private static SparseLayer grown(
            ModelSurface surface, SparseLayer pattern, double growth, long seed) {
        return PatchMask.grown(surface, pattern, drawn(surface, _ -> true), growth, seed);
    }

    /** A look that paints every texel of some bones. */
    private static Occupancy drawn(ModelSurface surface, Predicate<String> bones) {
        return Occupancy.onFaces(surface, surface.textureSize(), surface.textureSize(), bones);
    }

    private static PatchMask mask(PatchKind kind, long seed, int seeds, double coverage) {
        return PatchMask.of(ANIMAL, EYES, kind, seed, seeds, coverage, 30);
    }

    private static int[] slanted(double angle) {
        return strengths(
                ANIMAL, PatchMask.of(ANIMAL, EYES, PatchKind.SPLIT_SLANTED, 8, 0, 0, angle));
    }

    private static void assertCoverage(
            ModelSurface surface, Occupancy eyes, Range range, long seed) {
        for (double coverage : new double[] {range.leastCoverage, range.mostCoverage}) {
            for (int seeds : new int[] {range.fewest, range.most}) {
                PatchMask mask = PatchMask.of(surface, eyes, range.kind, seed, seeds, coverage, 0);
                assertEquals(
                        coverage,
                        range.kind == PatchKind.FROSTING
                                ? meanStrength(surface, mask)
                                : coverage(surface, mask),
                        0.02,
                        range.kind + " of " + seeds + " at seed " + seed);
            }
        }
    }

    /** The share of the blocks of the body that the mask touches, as 0 to 1. */
    private static double coverage(ModelSurface surface, PatchMask mask) {
        return Arrays.stream(strengths(surface, mask)).map(Integer::signum).average().orElse(0);
    }

    /** The mean strength over the blocks of the body, as 0 to 1. */
    private static double meanStrength(ModelSurface surface, PatchMask mask) {
        return Arrays.stream(strengths(surface, mask)).average().orElse(0) / 255;
    }

    private static void assertAtLeast(int least, int percent) {
        assertTrue(percent >= least, percent + " %, not " + least);
    }

    private static int[] strengths(ModelSurface surface, PatchMask mask) {
        int[] strengths = new int[surface.size()];
        Arrays.setAll(strengths, i -> mask.strengthAt(texel(surface, i)));
        return strengths;
    }

    /** The strength of the first block of the test animal in a cube of its patchwork. */
    private static int strengths(PatchMask mask, List<Integer> cube) {
        for (int i = 0; i < ANIMAL.size(); i++) {
            if ((ANIMAL.point(0, i) + 8 * 16) / 140 == cube.get(0)
                    && ANIMAL.point(1, i) / 140 == cube.get(1)
                    && (ANIMAL.point(2, i) + 42 * 16) / 140 == cube.get(2)) {
                return mask.strengthAt(texel(ANIMAL, i));
            }
        }
        throw new AssertionError("no block in cube " + cube);
    }

    private static int[] strengthsOf(int[] strengths, String bone) {
        int[] found = new int[strengths.length];
        int count = 0;
        for (int i = 0; i < strengths.length; i++) {
            if (ANIMAL.boneOf(i).equals(bone)) {
                found[count++] = strengths[i];
            }
        }
        return Arrays.copyOf(found, count);
    }

    /** How much of some blocks has a strength from {@code low} to {@code high}, in percent. */
    private static int share(int[] strengths, IntPredicate blocks, int low, int high) {
        int all = 0;
        int found = 0;
        for (int i = 0; i < strengths.length; i++) {
            if (blocks.test(i)) {
                all++;
                found += strengths[i] >= low && strengths[i] <= high ? 1 : 0;
            }
        }
        return found * 100 / all;
    }

    private static boolean isTop(int i, String bone, int aboveUnits) {
        return ANIMAL.boneOf(i).equals(bone) && ANIMAL.point(1, i) > aboveUnits * 16;
    }

    /** Whether a block is on the lowest side of a bone, which looks down. */
    private static boolean isUnder(int i, String bone, int lowestUnits) {
        return ANIMAL.boneOf(i).equals(bone) && ANIMAL.point(1, i) == lowestUnits * 16;
    }

    /** Whether a block is on the left or the right side of the body box. */
    private static boolean isFlank(int i) {
        return ANIMAL.boneOf(i).equals("body") && Math.abs(ANIMAL.point(0, i)) == 6 * 16;
    }

    private static int strengthNear(PatchMask mask, String bone, int x, int y, int z) {
        for (int i = 0; i < ANIMAL.size(); i++) {
            if (ANIMAL.boneOf(i).equals(bone)
                    && ANIMAL.point(0, i) == x
                    && ANIMAL.point(1, i) == y
                    && ANIMAL.point(2, i) == z) {
                return mask.strengthAt(texel(ANIMAL, i));
            }
        }
        throw new AssertionError("no block of %s at %d %d %d".formatted(bone, x, y, z));
    }

    private static int texel(ModelSurface surface, int i) {
        int columns = surface.textureSize() / surface.grid();
        int block = surface.block(i);
        return block / columns * surface.grid() * surface.textureSize()
                + block % columns * surface.grid();
    }

    private static String place(int i, int side) {
        return side * ANIMAL.point(0, i) + " " + ANIMAL.point(1, i) + " " + ANIMAL.point(2, i);
    }

    private static long distanceSquared(int i, int j) {
        long sum = 0;
        for (int axis = 0; axis < 3; axis++) {
            long apart = ANIMAL.point(axis, i) - ANIMAL.point(axis, j);
            sum += apart * apart;
        }
        return sum;
    }

    /** Rings round the whole animal, three units wide in every eight, each in its own colour. */
    private static SparseLayer stripes() {
        int[] argb = new int[BoxAnimal.SKIN * BoxAnimal.SKIN];
        for (int i = 0; i < ANIMAL.size(); i++) {
            int unit = Math.floorDiv(ANIMAL.point(2, i), 16);
            if (Math.floorMod(unit, 8) < 3) {
                BoxAnimal.fill(argb, ANIMAL.block(i), stripeColour(Math.floorDiv(unit, 8)));
            }
        }
        return SparseLayer.of(argb, BoxAnimal.SKIN, BoxAnimal.SKIN);
    }

    private static int stripeColour(int stripe) {
        return 0xFF000040 + (stripe + 20) * 0x040000;
    }

    private static long texelsOn(ModelSurface surface, SparseLayer layer) {
        long count = 0;
        for (int i = 0; i < layer.size(); i++) {
            count += surface.covers(layer.index(i)) ? 1 : 0;
        }
        return count;
    }

    private static long texelsIn(Occupancy texels, SparseLayer layer) {
        long count = 0;
        for (int i = 0; i < layer.size(); i++) {
            count += texels.contains(layer.index(i)) ? 1 : 0;
        }
        return count;
    }

    private static int[] argbOf(SparseLayer layer) {
        int[] argb = new int[layer.width() * layer.height()];
        for (int i = 0; i < layer.size(); i++) {
            argb[layer.index(i)] = layer.argb(i);
        }
        return argb;
    }

    private static Occupancy shippedEyes(String model) throws IOException {
        String file =
                switch (model) {
                    case "tyrannosaurus_rex_male" -> "tyrannosaurus_rex/male/eyes";
                    case "gallimimus" -> "gallimimus/shared/eyes";
                    default -> "brachiosaurus/female/eyes";
                };
        return Occupancy.of(ShippedSurface.layer(file), 1024, 1024);
    }
}
