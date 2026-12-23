package net.dumbcode.projectnublar.client.incubator;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.loading.definition.geometry.Geometry;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.util.RenderUtil;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

/**
 * The Incubator's model file, baked and posed by GeckoLib's own code. A point goes in as the file
 * has it and comes out where GeckoLib draws it, as numbers of the file again.
 */
final class BakedIncubator {
    static final int CORNERS = 8;
    private static final String MODEL =
            "/assets/projectnublar/geckolib/models/block/incubator.geo.json";
    private static final float PIXELS_PER_BLOCK = 16;

    final BakedGeoModel model;
    private final JsonArray bones;
    private final Map<String, BoneSnapshot> snapshots = new HashMap<>();

    BakedIncubator() throws IOException {
        JsonObject file = read(MODEL);
        bones =
                file.getAsJsonArray("minecraft:geometry")
                        .get(0)
                        .getAsJsonObject()
                        .getAsJsonArray("bones");
        model =
                Geometry.GSON
                        .fromJson(file, Geometry.class)
                        .bake(Constants.modLoc("block/incubator"));
    }

    static JsonObject read(String path) throws IOException {
        try (var stream = BakedIncubator.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject();
        }
    }

    /** Returns the snapshots that a renderer turns; each bone keeps its own one. */
    BoneSnapshots snapshots() {
        return name ->
                model.getBone(name)
                        .map(bone ->
                                snapshots.computeIfAbsent(name, _ -> BoneSnapshot.create(bone)));
    }

    /** Returns where a point of a bone is drawn in the pose of the snapshots. */
    double[] drawn(String bone, double[] point) {
        Deque<GeoBone> chain = new ArrayDeque<>();
        for (GeoBone next = model.getBone(bone).orElseThrow(); next != null; next = next.parent()) {
            chain.push(next);
        }

        PoseStack poses = new PoseStack();
        for (GeoBone next : chain) {
            next.frameSnapshot = snapshots.get(next.name());
            RenderUtil.prepMatrixForBone(poses, next);
            next.frameSnapshot = null;
        }
        return toFile(poses, toRender(point));
    }

    /** Returns a point of the file in blocks, as GeckoLib bakes it: x is mirrored. */
    static Vector3f toRender(double[] point) {
        return new Vector3f((float) -point[0], (float) point[1], (float) point[2])
                .div(PIXELS_PER_BLOCK);
    }

    /** Returns where a point of a pose is drawn, as numbers of the file. */
    static double[] toFile(PoseStack poses, Vector3f point) {
        return toFile(poses.last().pose(), point);
    }

    /** As the other one, for a pose that was kept. */
    static double[] toFile(Matrix4fc pose, Vector3f point) {
        Vector3f drawn = pose.transformPosition(point);
        return new double[] {
            -drawn.x * PIXELS_PER_BLOCK, drawn.y * PIXELS_PER_BLOCK, drawn.z * PIXELS_PER_BLOCK
        };
    }

    double[] pivot(String bone) {
        return numbers(bone(bone), "pivot");
    }

    List<JsonObject> cubes(String bone) {
        return bone(bone).getAsJsonArray("cubes").asList().stream()
                .map(JsonElement::getAsJsonObject)
                .toList();
    }

    /**
     * Returns a corner of a cube that the file does not turn: bit 0 is the far end on x, bit 1 on y
     * and bit 2 on z.
     */
    static double[] corner(JsonObject cube, int corner) {
        double[] point = numbers(cube, "origin");
        double[] size = numbers(cube, "size");
        for (int axis = 0; axis < point.length; axis++) {
            point[axis] += ((corner >> axis) & 1) * size[axis];
        }
        return point;
    }

    static double[] numbers(JsonObject object, String key) {
        return object.getAsJsonArray(key).asList().stream()
                .mapToDouble(JsonElement::getAsDouble)
                .toArray();
    }

    private JsonObject bone(String name) {
        for (JsonElement bone : bones) {
            if (bone.getAsJsonObject().get("name").getAsString().equals(name)) {
                return bone.getAsJsonObject();
            }
        }
        throw new AssertionError("no bone " + name);
    }
}
