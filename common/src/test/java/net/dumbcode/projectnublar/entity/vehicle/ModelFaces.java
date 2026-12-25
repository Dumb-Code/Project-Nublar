package net.dumbcode.projectnublar.entity.vehicle;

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
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec2;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * An exported vehicle model with its texture, for a test that measures it. GeckoLib bakes the
 * model, so each face is where the game draws it at rest, and it shows the pixels that the game
 * shows. The places are in the vehicle's own frame at the size of the game, as {@link VehicleSpec}
 * counts them.
 */
final class ModelFaces {
    private static final String ASSETS = "/assets/projectnublar/";

    /** The truck's entity stands this far ahead of the origin of its model file, in blocks. */
    private static final double TRUCK_PLACE_FORWARD = 3.16;

    private final BufferedImage texture;
    private final double scale;
    private final double placeForward;
    private final List<Face> faces = new ArrayList<>();

    private ModelFaces(BufferedImage texture, VehicleSpec spec, double placeForward) {
        this.texture = texture;
        this.scale = spec.scale();
        this.placeForward = placeForward;
    }

    /**
     * One side of a cube, with the turns of its cube and its bones in it.
     *
     * @param bone the name of the bone that holds the cube
     * @param cube the index of the cube in its bone
     * @param side GeckoLib's name for the side; a turned cube can point it elsewhere
     * @param corners the four corners, round the face
     * @param uv the place of each corner on the texture, in pixels of the image
     */
    record Face(
            String bone, int cube, Direction side, List<VehicleSpec.Point> corners, List<Vec2> uv) {
        /**
         * Returns the way out of the cube, as a step of 1 block. GeckoLib lists the corners against
         * the clock for a viewer outside.
         */
        VehicleSpec.Point normal() {
            Vector3f along = way(corners.get(0), corners.get(1));
            Vector3f out = along.cross(way(corners.get(1), corners.get(2))).normalize();
            return new VehicleSpec.Point(out.x, out.y, out.z);
        }

        private static Vector3f way(VehicleSpec.Point from, VehicleSpec.Point to) {
            return new Vector3f(
                    (float) (to.forward() - from.forward()),
                    (float) (to.left() - from.left()),
                    (float) (to.up() - from.up()));
        }
    }

    /**
     * Reads and bakes a model.
     *
     * @param name the name of the model file and its texture, such as {@code jeep_open}
     * @throws IOException if a file cannot be read
     */
    static ModelFaces of(String name) throws IOException {
        boolean truck = name.startsWith("truck");
        ModelFaces model =
                new ModelFaces(
                        image(name),
                        truck ? VehicleSpec.TRUCK : VehicleSpec.JEEP,
                        truck ? TRUCK_PLACE_FORWARD : 0.0);
        for (GeoBone root : bake(name).topLevelBones()) {
            model.addBone(root, new PoseStack());
        }
        return model;
    }

    /**
     * Reads a texture or a mask of a vehicle.
     *
     * @param name the name of the file with no ending, such as {@code jeep_open_lamps_tail}
     * @throws IOException if the file cannot be read
     */
    static BufferedImage image(String name) throws IOException {
        try (InputStream file = open("textures/entity/vehicle/" + name + ".png")) {
            return ImageIO.read(file);
        }
    }

    /** Returns every face that the game draws. A flat cube has two. */
    List<Face> faces() {
        return List.copyOf(faces);
    }

    /**
     * Returns the colour of a pixel of the texture.
     *
     * @param u the column, from 0
     * @param v the row, from 0
     */
    int argb(int u, int v) {
        return texture.getRGB(u, v);
    }

    /**
     * Returns where a place on the texture lies on the vehicle.
     *
     * @param face the face that shows it
     * @param u the place in pixels from the left edge of the image
     * @param v the place in pixels from its upper edge
     */
    VehicleSpec.Point at(Face face, double u, double v) {
        Vec2 start = face.uv().get(0);
        Vec2 along = face.uv().get(1);
        Vec2 across = face.uv().get(3);
        double alongU = along.x - start.x;
        double alongV = along.y - start.y;
        double acrossU = across.x - start.x;
        double acrossV = across.y - start.y;

        // Start + a x along + b x across is the place on the texture, so it is that on the face.
        double area = alongU * acrossV - alongV * acrossU;
        double a = ((u - start.x) * acrossV - (v - start.y) * acrossU) / area;
        double b = ((v - start.y) * alongU - (u - start.x) * alongV) / area;

        VehicleSpec.Point corner = face.corners().get(0);
        VehicleSpec.Point next = face.corners().get(1);
        VehicleSpec.Point last = face.corners().get(3);
        return new VehicleSpec.Point(
                on(corner.forward(), next.forward(), last.forward(), a, b),
                on(corner.left(), next.left(), last.left(), a, b),
                on(corner.up(), next.up(), last.up(), a, b));
    }

    private static double on(double corner, double next, double last, double a, double b) {
        return corner + a * (next - corner) + b * (last - corner);
    }

    // ---- Baking ----

    private void addBone(GeoBone bone, PoseStack poses) {
        poses.pushPose();
        RenderUtil.prepMatrixForBone(poses, bone);
        if (bone instanceof CuboidGeoBone cuboids) {
            for (int cube = 0; cube < cuboids.cubes.length; cube++) {
                addCube(bone.name(), cube, cuboids.cubes[cube], poses);
            }
        }
        for (GeoBone child : bone.children()) {
            addBone(child, poses);
        }
        poses.popPose();
    }

    private void addCube(String bone, int index, GeoCube cube, PoseStack poses) {
        poses.pushPose();
        cube.translateToPivotPoint(poses);
        cube.rotate(poses);
        cube.translateAwayFromPivotPoint(poses);
        Matrix4f pose = poses.last().pose();
        for (GeoQuad quad : cube.quads()) {
            if (quad != null) {
                List<VehicleSpec.Point> corners = new ArrayList<>();
                List<Vec2> uv = new ArrayList<>();
                for (GeoVertex vertex : quad.vertices()) {
                    corners.add(inFrame(pose, vertex));
                    uv.add(inPixels(vertex));
                }
                faces.add(
                        new Face(
                                bone,
                                index,
                                quad.direction(),
                                List.copyOf(corners),
                                List.copyOf(uv)));
            }
        }
        poses.popPose();
    }

    /** GeckoLib's x goes to the right and its z to the rear, in blocks of the file. */
    private VehicleSpec.Point inFrame(Matrix4f pose, GeoVertex vertex) {
        Vector3f place =
                pose.transformPosition(vertex.posX(), vertex.posY(), vertex.posZ(), new Vector3f());
        return new VehicleSpec.Point(
                -place.z * scale - placeForward, -place.x * scale, place.y * scale);
    }

    /** The baked place is a share of the image. The size in the model file can be another one. */
    private Vec2 inPixels(GeoVertex vertex) {
        return new Vec2(vertex.texU() * texture.getWidth(), vertex.texV() * texture.getHeight());
    }

    private static BakedGeoModel bake(String name) throws IOException {
        try (InputStream file = open("geckolib/models/entity/vehicle/" + name + ".geo.json")) {
            return Geometry.GSON
                    .fromJson(
                            JsonParser.parseReader(
                                    new InputStreamReader(file, StandardCharsets.UTF_8)),
                            Geometry.class)
                    .bake(Constants.modLoc("entity/vehicle/" + name));
        }
    }

    private static InputStream open(String path) {
        return Objects.requireNonNull(
                ModelFaces.class.getResourceAsStream(ASSETS + path), ASSETS + path);
    }
}
