package net.dumbcode.projectnublar.client.renderer.mask;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.loading.definition.geometry.Geometry;
import com.geckolib.util.RenderUtil;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.core.Direction;
import org.joml.Vector3f;

/** The shipped animal models as GeckoLib bakes them in their rest pose, and their layer files. */
final class ShippedSurface {
    static final int SKIN = 1024;
    static final int GRID = 4;

    private static final String ASSETS = "/assets/projectnublar/";
    private static final float UNITS_PER_BLOCK = 16;

    /** The order of the sides of a cube in a model file; GeckoLib bakes them in another one. */
    private static final List<Direction> SIDES =
            List.of(
                    Direction.NORTH,
                    Direction.EAST,
                    Direction.SOUTH,
                    Direction.WEST,
                    Direction.UP,
                    Direction.DOWN);

    private ShippedSurface() {
        throw new AssertionError("No ShippedSurface instances");
    }

    /** The surface of a model as the game draws it. */
    static ModelSurface of(String name) throws IOException {
        return surface(name, read(name));
    }

    /**
     * The surface as {@code tools/pigment/surface.py} reads the model. The tool leaves out the
     * {@code mirror} key of a bone and of a cube, which GeckoLib obeys: such a cube has its texture
     * turned round.
     */
    static ModelSurface asTheToolReadsIt(String name) throws IOException {
        JsonObject file = read(name);
        JsonArray models = file.getAsJsonArray("minecraft:geometry");
        for (JsonElement bone : models.get(0).getAsJsonObject().getAsJsonArray("bones")) {
            bone.getAsJsonObject().remove("mirror");
            JsonArray cubes = bone.getAsJsonObject().getAsJsonArray("cubes");
            if (cubes != null) {
                cubes.forEach(cube -> cube.getAsJsonObject().remove("mirror"));
            }
        }
        return surface(name, file);
    }

    private static ModelSurface surface(String name, JsonObject file) {
        List<ModelSurface.Face> faces = new ArrayList<>();
        Map<String, String> parents = new HashMap<>();
        BakedGeoModel model =
                Geometry.GSON
                        .fromJson(file, Geometry.class)
                        .bake(Constants.modLoc("entity/" + name));
        for (GeoBone bone : model.topLevelBones()) {
            addBone(bone, new PoseStack(), faces, parents);
        }
        return ModelSurface.of(faces, parents, SKIN, GRID);
    }

    /** Reads a layer file, for example {@code tyrannosaurus_rex/male/eyes}. */
    static int[] layer(String file) throws IOException {
        String path = ASSETS + "textures/entity/" + file + ".png";
        try (var stream = ShippedSurface.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            BufferedImage image = ImageIO.read(stream);
            return image.getRGB(0, 0, SKIN, SKIN, null, 0, SKIN);
        }
    }

    private static JsonObject read(String name) throws IOException {
        String path = ASSETS + "geckolib/models/entity/" + name + ".geo.json";
        try (var stream = ShippedSurface.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject();
        }
    }

    private static void addBone(
            GeoBone bone,
            PoseStack poses,
            List<ModelSurface.Face> faces,
            Map<String, String> parents) {
        poses.pushPose();
        RenderUtil.prepMatrixForBone(poses, bone);
        if (bone instanceof CuboidGeoBone cuboid) {
            for (GeoCube cube : cuboid.cubes) {
                poses.pushPose();
                cube.translateToPivotPoint(poses);
                cube.rotate(poses);
                cube.translateAwayFromPivotPoint(poses);
                Arrays.stream(cube.quads())
                        .filter(Objects::nonNull)
                        .sorted(Comparator.comparingInt(quad -> SIDES.indexOf(quad.direction())))
                        .forEach(quad -> faces.add(face(bone.name(), quad.vertices(), poses)));
                poses.popPose();
            }
        }
        for (GeoBone child : bone.children()) {
            parents.put(child.name(), bone.name());
            addBone(child, poses, faces, parents);
        }
        poses.popPose();
    }

    /** GeckoLib's second corner has the first column; the others follow the texture box from it. */
    private static ModelSurface.Face face(String bone, GeoVertex[] vertices, PoseStack poses) {
        GeoVertex start = vertices[1];
        GeoVertex across = vertices[0];
        GeoVertex down = vertices[2];
        float[] corners = new float[12];
        int next = 0;
        for (GeoVertex vertex : List.of(start, across, vertices[3], down)) {
            Vector3f place = new Vector3f(vertex.posX(), vertex.posY(), vertex.posZ());
            poses.last().pose().transformPosition(place).mul(UNITS_PER_BLOCK);
            corners[next++] = place.x;
            corners[next++] = place.y;
            corners[next++] = place.z;
        }
        return new ModelSurface.Face(
                bone,
                corners,
                Math.round(start.texU() * SKIN),
                Math.round(start.texV() * SKIN),
                Math.round(across.texU() * SKIN),
                Math.round(down.texV() * SKIN));
    }
}
