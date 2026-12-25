package net.dumbcode.projectnublar.client.model;

import com.geckolib.cache.GeckoLibResources;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.dumbcode.projectnublar.client.renderer.mask.ModelSurface;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;

/**
 * The cube faces of the loaded animal models as plain numbers, so that code can tell which bone a
 * texel of a skin lies on, and where on the animal.
 *
 * <p>A surface is made when it is first asked for and kept until the resource packs load again.
 * Thread-safe: a skin can be laid off the render thread.
 */
public final class ModelSurfaces {
    /** The width and the height of the skin of every dinosaur of the mod, in texels. */
    static final int SKIN_SIZE = 1024;

    /** The texture blocks across a skin: 4 x 4 texels each on a skin of the mod. */
    private static final int BLOCKS_ACROSS = 256;

    /** The unit of the geo file, in which a surface has its points. */
    private static final float UNITS_PER_BLOCK = 16;

    /** The sides of a cube in the order of a surface; GeckoLib bakes them in another one. */
    private static final List<Direction> SIDES =
            List.of(
                    Direction.NORTH,
                    Direction.EAST,
                    Direction.SOUTH,
                    Direction.WEST,
                    Direction.UP,
                    Direction.DOWN);

    /** The vertices of a quad in the order that runs clockwise, seen from outside the cube. */
    private static final int[] CLOCKWISE = {1, 0, 3, 2};

    private static final Map<Key, Made> surfaces = new ConcurrentHashMap<>();

    private ModelSurfaces() {
        throw new AssertionError("No ModelSurfaces instances");
    }

    /**
     * Returns the surface of a loaded model, for a skin of the size that the mod's skins have.
     *
     * @param model the name of the model, such as {@code projectnublar:velociraptor}
     * @return the surface: the same object until the resource packs load again
     */
    public static ModelSurface of(Identifier model) {
        return of(model, SKIN_SIZE);
    }

    /**
     * Returns the surface of a loaded model for a skin of another size: a resource pack can have
     * finer skins.
     *
     * @param model the name of the model
     * @param skinSize the width and the height of the skin in texels
     * @return the surface: the same object until the resource packs load again
     */
    public static ModelSurface of(Identifier model, int skinSize) {
        return of(model, GeckoLibResources.getBakedModels().getModel(fileOf(model)), skinSize);
    }

    /**
     * Returns the surface of a model: the kept one while GeckoLib has the same model loaded.
     *
     * @param model the name of the model
     * @param baked the model that GeckoLib has under this name now
     * @param skinSize the width and the height of the skin in texels
     */
    static ModelSurface of(Identifier model, BakedGeoModel baked, int skinSize) {
        Key key = new Key(model, skinSize);
        Made made = surfaces.get(key);
        if (made == null || made.from != baked) {
            made = new Made(baked, make(baked, skinSize));
            surfaces.put(key, made);
        }
        return made.surface;
    }

    /** Forgets every surface. Call it after GeckoLib loaded its models again. */
    public static void reload() {
        surfaces.clear();
    }

    /** The name that GeckoLib keeps the model of an animal under. */
    private static Identifier fileOf(Identifier model) {
        return model.withPrefix("entity/");
    }

    /**
     * Makes the surface of a model in its rest pose.
     *
     * @param model the model as GeckoLib baked it
     * @param skinSize the width and the height of the skin in texels
     */
    static ModelSurface make(BakedGeoModel model, int skinSize) {
        List<ModelSurface.Face> faces = new ArrayList<>();
        Map<String, String> parentOfBone = new HashMap<>();
        PoseStack poses = new PoseStack();
        for (GeoBone bone : model.topLevelBones()) {
            addBone(bone, poses, skinSize, faces, parentOfBone);
        }
        int grid = skinSize % BLOCKS_ACROSS == 0 ? skinSize / BLOCKS_ACROSS : 1;
        return ModelSurface.of(faces, parentOfBone, skinSize, grid);
    }

    private static void addBone(
            GeoBone bone,
            PoseStack poses,
            int skinSize,
            List<ModelSurface.Face> faces,
            Map<String, String> parentOfBone) {
        poses.pushPose();
        restPose(poses, bone);
        if (bone instanceof CuboidGeoBone cuboid) {
            for (GeoCube cube : cuboid.cubes) {
                addCube(bone.name(), cube, poses, skinSize, faces);
            }
        }
        for (GeoBone child : bone.children()) {
            parentOfBone.put(child.name(), bone.name());
            addBone(child, poses, skinSize, faces, parentOfBone);
        }
        poses.popPose();
    }

    /**
     * Turns the stack as the bone stands in the model file. GeckoLib's own method also takes the
     * pose of the animal that it draws at this moment, which another thread must not read.
     */
    private static void restPose(PoseStack poses, GeoBone bone) {
        bone.translateToPivotPoint(poses);
        RenderUtil.optionalRotateZYX(poses, bone.baseRotZ(), bone.baseRotY(), bone.baseRotX());
        bone.translateAwayFromPivotPoint(poses);
    }

    private static void addCube(
            String bone,
            GeoCube cube,
            PoseStack poses,
            int skinSize,
            List<ModelSurface.Face> faces) {
        poses.pushPose();
        cube.translateToPivotPoint(poses);
        cube.rotate(poses);
        cube.translateAwayFromPivotPoint(poses);
        for (Direction side : SIDES) {
            for (GeoQuad quad : cube.quads()) {
                if (quad != null && quad.direction() == side) {
                    faces.add(face(bone, quad.vertices(), poses, skinSize));
                }
            }
        }
        poses.popPose();
    }

    /**
     * The first two corners of a face lie on one row of the texture. A face whose texture is turned
     * by a quarter starts one corner later for that.
     */
    private static ModelSurface.Face face(
            String bone, GeoVertex[] vertices, PoseStack poses, int skinSize) {
        int count = CLOCKWISE.length;
        boolean isOnOneRow = vertices[CLOCKWISE[0]].texV() == vertices[CLOCKWISE[1]].texV();
        int first = isOnOneRow ? 0 : 1;

        float[] corners = new float[3 * count];
        Vector3f place = new Vector3f();
        for (int i = 0; i < count; i++) {
            GeoVertex vertex = vertices[CLOCKWISE[(first + i) % count]];
            place.set(vertex.posX(), vertex.posY(), vertex.posZ());
            poses.last().pose().transformPosition(place).mul(UNITS_PER_BLOCK);
            corners[3 * i] = place.x;
            corners[3 * i + 1] = place.y;
            corners[3 * i + 2] = place.z;
        }

        GeoVertex start = vertices[CLOCKWISE[first]];
        GeoVertex end = vertices[CLOCKWISE[first + 2]];
        return new ModelSurface.Face(
                bone,
                corners,
                Math.round(start.texU() * skinSize),
                Math.round(start.texV() * skinSize),
                Math.round(end.texU() * skinSize),
                Math.round(end.texV() * skinSize));
    }

    /**
     * One surface that was asked for.
     *
     * @param model the name of the model
     * @param skinSize the size of the skin in texels
     */
    private record Key(Identifier model, int skinSize) {}

    /**
     * A surface with the model that it is of: GeckoLib makes other models at each reload.
     *
     * @param from the baked model
     * @param surface its surface
     */
    private record Made(BakedGeoModel from, ModelSurface surface) {}
}
