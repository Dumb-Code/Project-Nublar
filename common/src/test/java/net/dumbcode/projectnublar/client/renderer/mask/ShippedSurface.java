package net.dumbcode.projectnublar.client.renderer.mask;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.loading.definition.geometry.Geometry;
import com.geckolib.util.RenderUtil;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.Constants;
import org.joml.Vector3f;

/** The shipped animal models as GeckoLib bakes them in their rest pose, and their layer files. */
final class ShippedSurface {
    static final int SKIN = 1024;
    static final int GRID = 4;

    private static final String ASSETS = "/assets/projectnublar/";
    private static final float UNITS_PER_BLOCK = 16;

    private ShippedSurface() {
        throw new AssertionError("No ShippedSurface instances");
    }

    static ModelSurface of(String name) throws IOException {
        List<ModelSurface.Face> faces = new ArrayList<>();
        Map<String, String> parents = new HashMap<>();
        for (GeoBone bone : bake(name).topLevelBones()) {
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

    private static BakedGeoModel bake(String name) throws IOException {
        String path = ASSETS + "geckolib/models/entity/" + name + ".geo.json";
        try (var stream = ShippedSurface.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            var file =
                    JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            return Geometry.GSON
                    .fromJson(file, Geometry.class)
                    .bake(Constants.modLoc("entity/" + name));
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
                for (GeoQuad quad : cube.quads()) {
                    if (quad != null) {
                        faces.add(face(bone.name(), quad.vertices(), poses));
                    }
                }
                poses.popPose();
            }
        }
        for (GeoBone child : bone.children()) {
            parents.put(child.name(), bone.name());
            addBone(child, poses, faces, parents);
        }
        poses.popPose();
    }

    /** Puts the corners in the order of the texture box, whichever corner GeckoLib has first. */
    private static ModelSurface.Face face(String bone, GeoVertex[] vertices, PoseStack poses) {
        GeoVertex start = vertices[0];
        GeoVertex end = vertices[2];
        float[][] box = {
            {start.texU(), start.texV()},
            {end.texU(), start.texV()},
            {end.texU(), end.texV()},
            {start.texU(), end.texV()}
        };
        float[] corners = new float[12];
        for (int corner = 0; corner < 4; corner++) {
            for (GeoVertex vertex : vertices) {
                if (vertex.texU() == box[corner][0] && vertex.texV() == box[corner][1]) {
                    Vector3f place =
                            poses.last()
                                    .pose()
                                    .transformPosition(
                                            new Vector3f(
                                                    vertex.posX(), vertex.posY(), vertex.posZ()))
                                    .mul(UNITS_PER_BLOCK);
                    corners[3 * corner] = place.x;
                    corners[3 * corner + 1] = place.y;
                    corners[3 * corner + 2] = place.z;
                }
            }
        }
        return new ModelSurface.Face(
                bone,
                corners,
                Math.round(start.texU() * SKIN),
                Math.round(start.texV() * SKIN),
                Math.round(end.texU() * SKIN),
                Math.round(end.texV() * SKIN));
    }
}
