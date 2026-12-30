package net.dumbcode.projectnublar.client.renderer;

import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.client.renderer.mask.Occupancy;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The cubes of one bone as plain numbers, in the space of the bone. It draws the same vertices as
 * {@link CuboidGeoBone#render}, in the same order, at a fraction of the cost: GeckoLib turns each
 * cube in every frame and makes an object for each vertex, and a herd has more than a hundred
 * thousand of them.
 *
 * <p>The pivot and the rotation of a cube never change, so they are in the numbers. The six faces
 * of a cube share its eight corners, so each corner goes through the matrix of the bone once.
 *
 * <p>A mesh never changes, so any thread may use {@link #put}. {@link #write} is for the render
 * thread only.
 */
final class CubeMesh {
    private static final int CORNERS = 4;
    private static final int AXES = 3;

    /** The faces and the corners of a closed cube. */
    private static final int SIDES = 6;

    private static final int CUBE_CORNERS = 8;

    /** Stands for a cube that a player can look into. */
    private static final int OPEN = -1;

    /**
     * So far behind a face the camera must be before the face is left out, in blocks. The walk of a
     * player moves his view by up to a tenth of a block, after the vertices are made.
     */
    private static final float BEHIND_BLOCKS = 0.5F;

    // The axes in which a cube has no thickness, as bits.
    private static final int FLAT_X = 1;
    private static final int FLAT_Y = 2;
    private static final int FLAT_Z = 4;

    /** The mesh of a bone that draws nothing. */
    static final CubeMesh EMPTY = new CubeMesh(new Builder(_ -> false));

    /** The points of the bone that is drawn now, in the space of the pose. */
    private static float[] turned = new float[0];

    /** The corners of the cubes: x, y, z. */
    private final float[] points;

    /** For each vertex the place of its point in {@link #points}. */
    private final int[] corners;

    /** For each vertex its u and v. */
    private final float[] uvs;

    /** For each face its normal: x, y, z. */
    private final float[] normals;

    /** For each face the axes in which its cube is flat. */
    private final byte[] flatAxes;

    /** For each face the first face of its cube when the cube is closed, else {@link #OPEN}. */
    private final int[] closedCubes;

    private CubeMesh(Builder builder) {
        this.points = toFloats(builder.points);
        this.corners = builder.corners.stream().mapToInt(Integer::intValue).toArray();
        this.uvs = toFloats(builder.uvs);
        this.normals = toFloats(builder.normals);
        this.flatAxes = new byte[builder.flatAxes.size()];
        for (int i = 0; i < this.flatAxes.length; i++) {
            this.flatAxes[i] = builder.flatAxes.get(i);
        }
        this.closedCubes = builder.closedCubes.stream().mapToInt(Integer::intValue).toArray();
    }

    /**
     * Makes the mesh of a bone.
     *
     * @param bone the bone; its children are not in the mesh
     * @param shows tells which faces are in the mesh
     */
    static CubeMesh of(CuboidGeoBone bone, Predicate<GeoQuad> shows) {
        Builder builder = new Builder(shows);
        for (GeoCube cube : bone.cubes) {
            builder.add(cube);
        }
        return new CubeMesh(builder);
    }

    /**
     * Writes the vertices of the cubes.
     *
     * @param pose the pose of the bone
     * @param buffer takes the vertices
     * @param light the packed light
     * @param overlay the packed overlay
     * @param colour the ARGB colour of each vertex
     */
    void write(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int colour) {
        if (this.corners.length == 0) {
            return;
        }
        if (turned.length < this.points.length) {
            turned = new float[this.points.length];
        }
        if (EntityVertices.canWrite(buffer, this.corners.length)) {
            long block = EntityVertices.begin((BufferBuilder) buffer, this.corners.length);
            put(pose, block, light, overlay, ARGB.toABGR(colour), turned, null, 0);
        } else {
            add(pose, buffer, light, overlay, colour);
        }
    }

    /** Returns how many vertices the cubes have. */
    int vertices() {
        return this.corners.length;
    }

    /** Returns how many faces the cubes have. */
    int faces() {
        return this.flatAxes.length;
    }

    /**
     * Adds the faces of the closed cubes with no hole. Whoever stands outside of such a cube never
     * sees a face of it that points away from him.
     *
     * @param clear the clear texels of the skin
     * @param solid takes the numbers of the faces
     * @param firstFace the number of the first face of this mesh
     */
    void addSolid(Occupancy clear, BitSet solid, int firstFace) {
        for (int face = 0; face < this.closedCubes.length; face++) {
            if (this.closedCubes[face] == face) {
                boolean isSolid = true;
                for (int side = face; side < face + SIDES; side++) {
                    isSolid &= !hasTexelOf(clear, side);
                }
                solid.set(firstFace + face, firstFace + face + SIDES, isSolid);
            }
        }
    }

    private boolean hasTexelOf(Occupancy texels, int face) {
        float left = Float.POSITIVE_INFINITY;
        float top = Float.POSITIVE_INFINITY;
        float right = Float.NEGATIVE_INFINITY;
        float bottom = Float.NEGATIVE_INFINITY;
        for (int vertex = face * CORNERS; vertex < (face + 1) * CORNERS; vertex++) {
            left = Math.min(left, this.uvs[vertex * 2]);
            top = Math.min(top, this.uvs[vertex * 2 + 1]);
            right = Math.max(right, this.uvs[vertex * 2]);
            bottom = Math.max(bottom, this.uvs[vertex * 2 + 1]);
        }
        return texels.anyIn(left, top, right, bottom);
    }

    /** Returns how much room {@link #put} needs for the points. */
    int pointNumbers() {
        return this.points.length;
    }

    /**
     * Writes the vertices of the cubes into a block of memory, as {@link EntityVertices} lays them
     * out.
     *
     * @param pose the pose of the bone
     * @param block the address, with room for {@link #vertices}
     * @param light the packed light
     * @param overlay the packed overlay
     * @param abgr the colour of each vertex ({@link ARGB#toABGR})
     * @param at room for {@link #pointNumbers}; its values do not matter
     * @param solid the faces that are left out while they point away from the camera, which is at
     *     the origin of the pose ({@link #addSolid}); null to write every face
     * @param firstFace the number of the first face of this mesh in {@code solid}
     * @return how many vertices it wrote
     */
    int put(
            PoseStack.Pose pose,
            long block,
            int light,
            int overlay,
            int abgr,
            float[] at,
            @Nullable BitSet solid,
            int firstFace) {
        turn(pose.pose(), at);
        Matrix3f turn = pose.normal();
        long to = block;
        int vertex = 0;
        for (int face = 0; face < this.flatAxes.length; face++) {
            float x = this.normals[face * AXES];
            float y = this.normals[face * AXES + 1];
            float z = this.normals[face * AXES + 2];
            float normalX = turn.m00() * x + turn.m10() * y + turn.m20() * z;
            float normalY = turn.m01() * x + turn.m11() * y + turn.m21() * z;
            float normalZ = turn.m02() * x + turn.m12() * y + turn.m22() * z;
            int end = vertex + CORNERS;
            if (solid != null && solid.get(firstFace + face)) {
                int point = this.corners[vertex];
                float behind =
                        normalX * at[point] + normalY * at[point + 1] + normalZ * at[point + 2];
                if (behind > BEHIND_BLOCKS) {
                    vertex = end;
                    continue;
                }
            }
            int flat = this.flatAxes[face];
            int normal =
                    EntityVertices.packNormal(
                            upright(normalX, flat, FLAT_X),
                            upright(normalY, flat, FLAT_Y),
                            upright(normalZ, flat, FLAT_Z));
            for (; vertex < end; vertex++) {
                int point = this.corners[vertex];
                EntityVertices.put(
                        to,
                        at[point],
                        at[point + 1],
                        at[point + 2],
                        abgr,
                        this.uvs[vertex * 2],
                        this.uvs[vertex * 2 + 1],
                        overlay,
                        light,
                        normal);
                to += EntityVertices.BYTES;
            }
        }
        return (int) ((to - block) / EntityVertices.BYTES);
    }

    /** GeckoLib's {@code RenderUtil.fixInvertedFlatCube}, for one axis of a normal. */
    private static float upright(float part, int flatAxes, int axis) {
        return (flatAxes & axis) == 0 ? part : Math.abs(part);
    }

    /** Adds the vertices one by one, to a buffer that takes no block. */
    private void add(
            PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int colour) {
        float[] at = turned;
        turn(pose.pose(), at);
        Matrix3f turn = pose.normal();
        int vertex = 0;
        for (int face = 0; face < this.flatAxes.length; face++) {
            float x = this.normals[face * AXES];
            float y = this.normals[face * AXES + 1];
            float z = this.normals[face * AXES + 2];
            int flat = this.flatAxes[face];
            float normalX = upright(turn.m00() * x + turn.m10() * y + turn.m20() * z, flat, FLAT_X);
            float normalY = upright(turn.m01() * x + turn.m11() * y + turn.m21() * z, flat, FLAT_Y);
            float normalZ = upright(turn.m02() * x + turn.m12() * y + turn.m22() * z, flat, FLAT_Z);
            int end = vertex + CORNERS;
            for (; vertex < end; vertex++) {
                int point = this.corners[vertex];
                buffer.addVertex(
                        at[point],
                        at[point + 1],
                        at[point + 2],
                        colour,
                        this.uvs[vertex * 2],
                        this.uvs[vertex * 2 + 1],
                        overlay,
                        light,
                        normalX,
                        normalY,
                        normalZ);
            }
        }
    }

    private void turn(Matrix4f pose, float[] to) {
        float[] from = this.points;
        // Read once: the compiler cannot know that the writes leave the matrix alone.
        float m00 = pose.m00();
        float m01 = pose.m01();
        float m02 = pose.m02();
        float m10 = pose.m10();
        float m11 = pose.m11();
        float m12 = pose.m12();
        float m20 = pose.m20();
        float m21 = pose.m21();
        float m22 = pose.m22();
        float m30 = pose.m30();
        float m31 = pose.m31();
        float m32 = pose.m32();
        for (int i = 0; i < from.length; i += AXES) {
            float x = from[i];
            float y = from[i + 1];
            float z = from[i + 2];
            to[i] = m00 * x + m10 * y + m20 * z + m30;
            to[i + 1] = m01 * x + m11 * y + m21 * z + m31;
            to[i + 2] = m02 * x + m12 * y + m22 * z + m32;
        }
    }

    private static float[] toFloats(List<Float> numbers) {
        float[] floats = new float[numbers.size()];
        for (int i = 0; i < floats.length; i++) {
            floats[i] = numbers.get(i);
        }
        return floats;
    }

    /** Collects the numbers of the cubes of one bone. */
    private static final class Builder {
        private final List<Float> points = new ArrayList<>();
        private final List<Integer> corners = new ArrayList<>();
        private final List<Float> uvs = new ArrayList<>();
        private final List<Float> normals = new ArrayList<>();
        private final List<Byte> flatAxes = new ArrayList<>();
        private final List<Integer> closedCubes = new ArrayList<>();
        private final Predicate<GeoQuad> shows;

        private Builder(Predicate<GeoQuad> shows) {
            this.shows = shows;
        }

        private void add(GeoCube cube) {
            PoseStack place = new PoseStack();
            cube.translateToPivotPoint(place);
            cube.rotate(place);
            cube.translateAwayFromPivotPoint(place);
            int flat =
                    (cube.size().x == 0 ? FLAT_X : 0)
                            | (cube.size().y == 0 ? FLAT_Y : 0)
                            | (cube.size().z == 0 ? FLAT_Z : 0);
            List<Vector3f> known = new ArrayList<>();
            int first = this.points.size();
            int firstFace = this.flatAxes.size();
            boolean isOutward = true;
            for (GeoQuad quad : cube.quads()) {
                // GeckoLib leaves out a face that has no texture.
                if (quad == null || !this.shows.test(quad)) {
                    continue;
                }
                isOutward &= pointsOut(quad, cube);
                addNumbers(this.normals, place.last().normal().transform(quad.normalVec()));
                this.flatAxes.add((byte) flat);
                for (GeoVertex vertex : quad.vertices()) {
                    var corner = new Vector3f(vertex.posX(), vertex.posY(), vertex.posZ());
                    int index = known.indexOf(corner);
                    if (index < 0) {
                        index = known.size();
                        known.add(corner);
                        addNumbers(
                                this.points,
                                place.last().pose().transformPosition(new Vector3f(corner)));
                    }
                    this.corners.add(first + index * AXES);
                    this.uvs.add(vertex.texU());
                    this.uvs.add(vertex.texV());
                }
            }
            int faces = this.flatAxes.size() - firstFace;
            boolean isClosed =
                    faces == SIDES && known.size() == CUBE_CORNERS && flat == 0 && isOutward;
            for (int i = 0; i < faces; i++) {
                this.closedCubes.add(isClosed ? firstFace : OPEN);
            }
        }

        /** Whether the normal of a side points away from the middle of its cube. */
        private static boolean pointsOut(GeoQuad quad, GeoCube cube) {
            Vector3f middle = new Vector3f();
            int corners = 0;
            for (GeoQuad side : cube.quads()) {
                if (side != null) {
                    for (GeoVertex vertex : side.vertices()) {
                        middle.add(vertex.posX(), vertex.posY(), vertex.posZ());
                        corners++;
                    }
                }
            }
            middle.div(corners);
            GeoVertex corner = quad.vertices()[0];
            Vector3f out = new Vector3f(corner.posX(), corner.posY(), corner.posZ()).sub(middle);
            return out.dot(quad.normalVec()) > 0;
        }

        private static void addNumbers(List<Float> numbers, Vector3f vector) {
            numbers.add(vector.x);
            numbers.add(vector.y);
            numbers.add(vector.z);
        }
    }
}
