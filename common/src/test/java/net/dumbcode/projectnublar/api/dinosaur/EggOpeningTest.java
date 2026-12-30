package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityDimensions;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Exercises the opening against the shipped model corners, including the raised overlays. */
final class EggOpeningTest {
    /** The size of a hatchling against an adult of its species. */
    static final double HATCHLING_SIZE = 0.08;

    private static final Path MODELS =
            RepositoryFiles.resolve(
                    Path.of("common/src/main/resources/assets/projectnublar/models"));
    private static final float EPSILON = 1.0E-6F;
    private static final int CAP_PIECES = 3;
    private static final float CAP_LIFTED_TICK = 1.02F * 20;
    private static final int IMPACT_TICK = 37;
    // The renderer centres all pieces together on the bottom of the stage two layer.
    private static final float CRACK_OFFSET = 0.02F;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void everyPieceStartsInItsPlace() {
        for (Identifier egg : EggModels.all()) {
            assertEquals(7, EggOpening.pieceCount(egg));
            for (int i = 0; i < EggOpening.pieceCount(egg); i++) {
                assertEquals(
                        Constants.modLoc("egg/" + egg.getPath() + "_piece_" + i),
                        EggOpening.pieceItemModel(egg, i));
                assertEquals(new Matrix4f(), EggOpening.piecePose(egg, i, 0));
            }
        }
    }

    @Test
    void everyPieceLiesStillFromTheEndOfTheOpening() {
        assertEquals(60, EggOpening.OPEN_TICKS);
        assertEquals(160, EggOpening.LIFE_TICKS);
        for (Identifier egg : EggModels.all()) {
            for (int i = 0; i < EggOpening.pieceCount(egg); i++) {
                Matrix4f end = EggOpening.piecePose(egg, i, EggOpening.OPEN_TICKS);
                assertFalse(end.equals(new Matrix4f(), EPSILON));
                for (int t = EggOpening.OPEN_TICKS; t <= EggOpening.LIFE_TICKS; t++) {
                    assertEquals(end, EggOpening.piecePose(egg, i, t));
                }
            }
        }
    }

    @Test
    void noPieceGoesBelowTheGround() throws IOException {
        Vector3f moved = new Vector3f();
        for (Identifier egg : EggModels.all()) {
            for (int i = 0; i < EggOpening.pieceCount(egg); i++) {
                Identifier piece = EggOpening.pieceItemModel(egg, i);
                List<Vector3f> corners = corners(piece);
                for (float t = 0; t <= EggOpening.OPEN_TICKS; t += 0.25F) {
                    Matrix4f pose = EggOpening.piecePose(egg, i, t);
                    float lowest = Float.POSITIVE_INFINITY;
                    for (Vector3f corner : corners) {
                        lowest = Math.min(lowest, pose.transformPosition(corner, moved).y);
                    }
                    assertTrue(lowest >= -EPSILON, piece + " at " + t + " lowest " + lowest);
                    if (t == EggOpening.OPEN_TICKS) {
                        assertEquals(0F, lowest, EPSILON, piece.toString());
                    }
                }
            }
        }
    }

    @Test
    void noPieceLandsMoreThanOneAndAHalfEggWidthsAway() throws IOException {
        for (Identifier egg : EggModels.all()) {
            float radius = 0;
            for (Vector3f point : corners(EggModels.itemModel(egg))) {
                radius = Math.max(radius, Math.abs(point.x));
            }
            for (int i = 0; i < EggOpening.pieceCount(egg); i++) {
                Matrix4f pose = EggOpening.piecePose(egg, i, EggOpening.OPEN_TICKS);
                Identifier piece = EggOpening.pieceItemModel(egg, i);
                double limit = 1.5 * (2 * radius) + EPSILON;
                List<Vector3f> points = corners(piece);
                Vector3f low = new Vector3f(points.getFirst());
                Vector3f high = new Vector3f(low);
                Vector3f moved = new Vector3f();
                for (Vector3f corner : points) {
                    low.min(corner);
                    high.max(corner);
                    pose.transformPosition(corner, moved);
                    // A long upturned lip may project past where the piece actually lands.
                    if (moved.y <= EPSILON) {
                        assertTrue(Math.hypot(moved.x, moved.z) <= limit, piece + " at " + moved);
                    }
                }
                Vector3f pivot = low.add(high).mul(0.5F);
                pose.transformPosition(pivot, moved);
                assertTrue(Math.hypot(moved.x, moved.z) <= limit, piece.toString());
                assertTrue(
                        Math.hypot(moved.x - pivot.x, moved.z - pivot.z) <= limit,
                        piece.toString());
            }
        }
    }

    @Test
    void thePiecesDoNotAllStartAtTheSameTick() {
        for (Identifier egg : EggModels.all()) {
            Set<Integer> starts = new HashSet<>();
            int lastFold = 0;
            for (int i = 0; i < EggOpening.pieceCount(egg); i++) {
                int start = 0;
                while (start < EggOpening.OPEN_TICKS
                        && EggOpening.piecePose(egg, i, start).equals(new Matrix4f(), EPSILON)) {
                    start++;
                }
                assertTrue(start < EggOpening.OPEN_TICKS);
                starts.add(start);
                // The early rocking is about Z. The sides acquire an X tilt in order.
                if (i >= CAP_PIECES) {
                    int fold = 0;
                    while (fold < EggOpening.OPEN_TICKS
                            && Math.abs(EggOpening.piecePose(egg, i, fold).m12()) < EPSILON) {
                        fold++;
                    }
                    assertTrue(fold > lastFold && fold < EggOpening.OPEN_TICKS, egg.toString());
                    lastFold = fold;
                }
            }
            assertTrue(starts.size() > 1, egg.toString());
        }
    }

    @Test
    void theCapStaysTogetherUntilItHitsTheGround() throws IOException {
        for (Identifier egg : EggModels.all()) {
            Set<Matrix4f> landed = new HashSet<>();
            float lowest = Float.POSITIVE_INFINITY;
            for (int i = 0; i < CAP_PIECES; i++) {
                for (int t = 0; t <= IMPACT_TICK; t++) {
                    assertEquals(EggOpening.piecePose(egg, 0, t), EggOpening.piecePose(egg, i, t));
                }
                Matrix4f impact = EggOpening.piecePose(egg, i, IMPACT_TICK);
                for (Vector3f corner : corners(EggOpening.pieceItemModel(egg, i))) {
                    lowest = Math.min(lowest, impact.transformPosition(corner).y);
                }
                landed.add(EggOpening.piecePose(egg, i, EggOpening.OPEN_TICKS));
            }
            assertEquals(0F, lowest, EPSILON, egg.toString());
            assertEquals(CAP_PIECES, landed.size());
        }
    }

    @Test
    void theBrachiosaurusEggIsOneAndAHalfTimesAsLarge() throws IOException {
        var look = SpeciesDataCodecTest.shipped("brachiosaurus").look();
        Identifier egg = look.eggModel().orElseThrow();
        assertEquals(EggModels.ROUND, egg);
        assertEquals(1.5F, look.eggScale());
        assertEquals(0.46875F, EggOpening.width(egg, look.eggScale()), EPSILON);
        assertEquals(0.6F, EggOpening.height(egg, look.eggScale()), EPSILON);

        for (int piece = 0; piece < 7; piece++) {
            var points = corners(EggOpening.pieceItemModel(egg, piece));
            for (int tick : List.of(0, 20, 37, 60)) {
                Matrix4f normal = EggOpening.piecePose(egg, piece, tick);
                Matrix4f large = EggOpening.piecePose(egg, piece, tick, look.eggScale());
                for (Vector3f corner : points) {
                    // Each piece includes the raised cracks as well as the shell.
                    var expected = normal.transformPosition(new Vector3f(corner)).mul(1.5F);
                    var actual = large.transformPosition(new Vector3f(corner));
                    assertEquals(0, actual.distance(expected), EPSILON);
                }
            }
        }
    }

    @Test
    void theHitBoxHoldsTheScaledShellAndIsNeverSmallerThanToday() {
        EntityDimensions base = EntityDimensions.scalable(0.5F, 0.8F);
        for (Identifier model : EggModels.all()) {
            assertEquals(base, EggOpening.hitBox(model, 0.5F, base));
            assertEquals(base, EggOpening.hitBox(model, 1, base));
        }
        assertEquals(base, EggOpening.hitBox(EggModels.ROUND, 1.5F, base));
        EntityDimensions wide = EggOpening.hitBox(EggModels.ROUND, 2, base);
        assertEquals(0.625F, wide.width(), EPSILON);
        assertEquals(0.8F, wide.height(), EPSILON);
        EntityDimensions tall = EggOpening.hitBox(EggModels.TYRANNOSAURUS, 2, base);
        assertEquals(0.5F, tall.width(), EPSILON);
        assertEquals(1.575F, tall.height(), EPSILON);
    }

    @Test
    void twoSpeciesWithOneEggModelAndTwoScalesClimbOutOfTheirOwnShell() {
        EntityDimensions body = EntityDimensions.scalable(2, 1);
        var small = EggOpening.baby(0, EggModels.ROUND, 1, body, 1);
        var large = EggOpening.baby(0, EggModels.ROUND, 1.5F, body, 1);
        assertEquals(0.15625F, small.scale(), EPSILON);
        assertEquals(0.234375F, large.scale(), EPSILON);
        assertEquals(1.5F * small.up(), large.up(), EPSILON);
        var peek = EggOpening.baby(30, EggModels.ROUND, 1, body, 1);
        var higher = EggOpening.baby(30, EggModels.ROUND, 1.5F, body, 1);
        assertEquals(1.5F * peek.up(), higher.up(), EPSILON);
        assertEquals(1.5F * peek.forward(), higher.forward(), EPSILON);
    }

    @Test
    void theBabyHasItsOwnSizeAfterTheHatch() {
        EntityDimensions body = EntityDimensions.scalable(10.352F, 8.219F);
        for (float scale : List.of(0.5F, 1F, 1.5F, 2F)) {
            assertEquals(
                    new EggOpening.BabyPose(1, 0, 0, 0),
                    EggOpening.baby(60, EggModels.ROUND, scale, body, 0.1288F));
        }
    }

    @Test
    void noBoxOfABabyLeavesTheShellBeforeTheCapIsOff() throws IOException {
        checkCorners("triceratops", 2.945F, 2.267F, 1.32F);
        checkCorners("brachiosaurus", 5.176F, 8.219F, 1.51F);
        checkCorners("velociraptor", 5.174F, 3.490F, 0.6F);
        checkCorners("dilophosaurus", 4.915F, 4.248F, 0.84F);
        checkCorners("gallimimus", 2.950F, 3.301F, 1F);
        checkCorners("parasaurolophus", 3.362F, 2.489F, 1.731F);
        checkCorners("tyrannosaurus_rex", 6.194F, 4.023F, 1F);
        checkCorners("tyrannosaurus_rex_male", 6.194F, 4.023F, 4F / 4.14F);
        checkCorners("velociraptor_sorna", 5.174F, 3.515F, 2.1F / 3.515F);
        checkCorners("brachiosaurus_sorna", 5.0285F, 7.768F, 12.43F / 7.768F);
    }

    private static void checkCorners(String file, float reach, float top, float offset)
            throws IOException {
        String name = file.replace("_male", "").replace("_sorna", "");
        SpeciesData species = SpeciesDataCodecTest.shipped(name);
        Identifier egg = species.look().eggModel().orElseThrow();
        float size = species.look().eggScale();
        float hatchling = (float) (offset * HATCHLING_SIZE);
        EntityDimensions base = EntityDimensions.scalable(2 * reach, top);
        EntityDimensions body = EggOpening.hatchlingBounds(Constants.modLoc(file), base);
        List<Vector3f> points = babyCorners(file);
        float rim = Float.POSITIVE_INFINITY;
        for (int piece = 0; piece < CAP_PIECES; piece++) {
            for (Vector3f point : corners(EggOpening.pieceItemModel(egg, piece))) {
                rim = Math.min(rim, point.y);
            }
        }
        JsonArray layers = layers(egg);
        for (int tick = 0; tick <= CAP_LIFTED_TICK; tick++) {
            var pose = EggOpening.baby(tick, egg, size, body, hatchling);
            var baby =
                    new Matrix4f()
                            .translation(0, pose.up(), -pose.forward())
                            .rotateX((float) Math.toRadians(pose.tiltDegrees()))
                            .scale(pose.scale() * hatchling / 16);
            // In the cap's frame its stepped sides stand still, even while it tips away.
            Matrix4f cap = EggOpening.piecePose(egg, 0, tick, size).invert();
            for (Vector3f point : points) {
                Vector3f world = baby.transformPosition(new Vector3f(point));
                Vector3f local = cap.transformPosition(new Vector3f(world));
                if (local.y < rim) {
                    local.set(world).div(size);
                }
                if (!isInside(layers, local)) {
                    throw new AssertionError(
                            file
                                    + " tick "
                                    + tick
                                    + " at "
                                    + world
                                    + " outside shell at "
                                    + local
                                    + " from "
                                    + point);
                }
            }
        }
    }

    /** Reads the boxes of a whole shell. */
    static JsonArray layers(Identifier egg) throws IOException {
        Path shell = MODELS.resolve(EggModels.itemModel(egg).getPath() + ".json");
        return JsonParser.parseString(Files.readString(shell))
                .getAsJsonObject()
                .getAsJsonArray("elements");
    }

    /** Returns whether a point of the upright shell, in blocks, is in one of its boxes. */
    static boolean isInside(JsonArray layers, Vector3f point) {
        for (JsonElement layer : layers) {
            if (inside(layer.getAsJsonObject(), point)) {
                return true;
            }
        }
        return false;
    }

    private static boolean inside(JsonObject box, Vector3f point) {
        for (int axis = 0; axis < 3; axis++) {
            float value = point.get(axis) + (axis == 1 ? 0 : 0.5F);
            if (value < coordinate(box, 0, axis) / 16 - EPSILON
                    || value > coordinate(box, 7, axis) / 16 + EPSILON) {
                return false;
            }
        }
        return true;
    }

    /** Reads the corners of a shipped animal in its rest pose, in pixels from its feet. */
    static List<Vector3f> babyCorners(String file) throws IOException {
        Path path = MODELS.resolveSibling("geckolib/models/entity/" + file + ".geo.json");
        JsonObject geometry =
                JsonParser.parseString(Files.readString(path))
                        .getAsJsonObject()
                        .getAsJsonArray("minecraft:geometry")
                        .get(0)
                        .getAsJsonObject();
        Map<String, Matrix4f> bones = new HashMap<>();
        List<Vector3f> points = new ArrayList<>();
        for (JsonElement entry : geometry.getAsJsonArray("bones")) {
            JsonObject bone = entry.getAsJsonObject();
            Matrix4f pose =
                    bone.has("parent")
                            ? new Matrix4f(bones.get(bone.get("parent").getAsString()))
                            : new Matrix4f();
            rotate(pose, bone);
            bones.put(bone.get("name").getAsString(), pose);
            if (!bone.has("cubes")) {
                continue;
            }
            for (JsonElement element : bone.getAsJsonArray("cubes")) {
                JsonObject cube = element.getAsJsonObject();
                Matrix4f transform = new Matrix4f(pose);
                rotate(transform, cube);
                float puff = cube.has("inflate") ? cube.get("inflate").getAsFloat() : 0;
                for (int i = 0; i < 8; i++) {
                    Vector3f corner = vector(cube, "origin");
                    for (int axis = 0; axis < 3; axis++) {
                        float length = cube.getAsJsonArray("size").get(axis).getAsFloat();
                        float delta = (i & (1 << axis)) == 0 ? -puff : length + puff;
                        corner.setComponent(axis, corner.get(axis) + delta);
                    }
                    corner.x = -corner.x;
                    points.add(transform.transformPosition(corner));
                }
            }
        }
        assertFalse(points.isEmpty(), file);
        return points;
    }

    // GeckoLib mirrors X and reverses the X and Y angles in Bedrock geometry.
    private static void rotate(Matrix4f pose, JsonObject part) {
        if (part.has("rotation")) {
            var pivot = vector(part, "pivot");
            var angles = vector(part, "rotation").mul((float) Math.PI / 180);
            pose.translate(-pivot.x, pivot.y, pivot.z)
                    .rotateZYX(angles.z, -angles.y, -angles.x)
                    .translate(pivot.x, -pivot.y, -pivot.z);
        }
    }

    private static Vector3f vector(JsonObject part, String key) {
        var xyz = part.getAsJsonArray(key);
        return new Vector3f(
                xyz.get(0).getAsFloat(), xyz.get(1).getAsFloat(), xyz.get(2).getAsFloat());
    }

    @Test
    void theWholeHatchlingFitsUntilTheCapLifts() throws IOException {
        // MODEL_REACH (including the tail), MODEL_TOP and ADULT_SCALE_OFFSET from each species.
        checkFit("Velociraptor", EggModels.VELOCIRAPTOR, 5.174F, 3.490F, 0.6F);
        checkFit("Dilophosaurus", EggModels.VELOCIRAPTOR, 4.915F, 4.248F, 0.84F);
        checkFit("Gallimimus", EggModels.NORMAL, 2.950F, 3.301F, 1F);
        checkFit("Parasaurolophus", EggModels.NORMAL, 3.362F, 2.489F, 1.731F);
        checkFit("Triceratops", EggModels.TALL_3, 2.945F, 2.267F, 1.32F);
        checkFit("Brachiosaurus", EggModels.ROUND, 5.176F, 8.219F, 1.51F);
        checkFit("Tyrannosaurus", EggModels.TYRANNOSAURUS, 6.194F, 4.023F, 1F);
    }

    private static void checkFit(
            String species, Identifier egg, float reach, float top, float adultOffset)
            throws IOException {
        EntityDimensions model = EntityDimensions.scalable(2 * reach, top);
        List<Vector3f> shell = corners(EggModels.itemModel(egg));
        Vector3f low = new Vector3f(shell.getFirst());
        Vector3f high = new Vector3f(low);
        for (Vector3f point : shell) {
            low.min(point);
            high.max(point);
        }
        // corners() includes the extra lift for the stage two overlay.
        low.y -= CRACK_OFFSET / 16;
        high.y -= CRACK_OFFSET / 16;
        // The small case also exercises the half-size ceiling.
        for (double size : List.of(0.25, 1.0, 1.5)) {
            float scale = (float) (adultOffset * size * HATCHLING_SIZE);
            float radius = reach * scale;
            float height = top * scale;
            float fit = Math.min(Math.min(high.x, high.z) / radius, high.y / height);
            float start = Math.min(0.5F, fit);
            for (float t = 0; t <= CAP_LIFTED_TICK; t += 0.25F) {
                EggOpening.BabyPose pose = EggOpening.baby(t, egg, 1F, model, scale);
                assertEquals(start, pose.scale(), EPSILON, species);
                assertInside(species, pose, radius, height, low, high);
            }
            for (int t = 0; t <= EggOpening.OPEN_TICKS; t++) {
                float progress = (EggOpening.baby(t).scale() - 0.5F) / 0.5F;
                assertEquals(
                        start + (1 - start) * progress,
                        EggOpening.baby(t, egg, 1F, model, scale).scale(),
                        EPSILON,
                        species);
            }
            assertEquals(
                    new EggOpening.BabyPose(1, 0, 0, 0),
                    EggOpening.baby(EggOpening.OPEN_TICKS, egg, 1F, model, scale));
        }
    }

    private static void assertInside(
            String species,
            EggOpening.BabyPose pose,
            float radius,
            float height,
            Vector3f low,
            Vector3f high) {
        Matrix4f transform =
                new Matrix4f()
                        .translation(0, pose.up(), -pose.forward())
                        .rotateX((float) Math.toRadians(pose.tiltDegrees()))
                        .scale(pose.scale());
        for (int i = 0; i < 8; i++) {
            Vector3f corner =
                    new Vector3f(
                            (i & 1) == 0 ? -radius : radius,
                            (i & 2) == 0 ? 0 : height,
                            (i & 4) == 0 ? -radius : radius);
            transform.transformPosition(corner);
            for (int axis = 0; axis < 3; axis++) {
                float coordinate = corner.get(axis);
                assertTrue(
                        coordinate >= low.get(axis) - EPSILON
                                && coordinate <= high.get(axis) + EPSILON,
                        () -> species + " outside the egg at " + corner + " with " + pose);
            }
        }
    }

    @Test
    void theBabyEndsAtFullSizeWithNoOffset() {
        assertEquals(0.5F, EggOpening.baby(0).scale(), EPSILON);
        assertTrue(EggOpening.baby(20).tiltDegrees() > 0);
        assertTrue(EggOpening.baby(32).forward() > EggOpening.baby(0).forward());
        assertTrue(EggOpening.baby(40).scale() > 0.5F);
        assertTrue(EggOpening.baby(40).scale() < 1F);
        for (int t = EggOpening.OPEN_TICKS; t <= EggOpening.LIFE_TICKS; t++) {
            assertEquals(new EggOpening.BabyPose(1, 0, 0, 0), EggOpening.baby(t));
        }
    }

    /** Reads the corners of a shipped model in blocks, raised as the shell of a cracked egg is. */
    static List<Vector3f> corners(Identifier model) throws IOException {
        Path file = MODELS.resolve(model.getPath() + ".json");
        JsonObject json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        List<Vector3f> points = new ArrayList<>();
        for (JsonElement element : json.getAsJsonArray("elements")) {
            JsonObject box = element.getAsJsonObject();
            assertFalse(box.has("rotation"));
            for (int i = 0; i < 8; i++) {
                points.add(
                        new Vector3f(
                                (coordinate(box, i, 0) - 8) / 16,
                                (coordinate(box, i, 1) + CRACK_OFFSET) / 16,
                                (coordinate(box, i, 2) - 8) / 16));
            }
        }
        assertFalse(points.isEmpty());
        return List.copyOf(points);
    }

    private static float coordinate(JsonObject box, int corner, int axis) {
        String edge = (corner & (1 << axis)) == 0 ? "from" : "to";
        return box.getAsJsonArray(edge).get(axis).getAsFloat();
    }
}
