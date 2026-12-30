package net.dumbcode.projectnublar.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The cheek skin of one animal in one frame ({@link CheekSkin}). The sheet has three rows of
 * corners: along the upper lip, along the lower lip, and one in the middle that bends its open
 * edge.
 *
 * <p>Where the lips touch, both edges lie on one line, so a closed mouth draws nothing. The paint
 * hangs from the lower lip at its true size, and a mouth that opens shows more of it. Only a skin
 * that is larger than its paint stretches it. The whole sheet has one normal on each side, so it
 * has no light or dark fold.
 *
 * <p>It belongs to a {@link PosedBody}, on one thread at a time, and makes no object in a frame.
 */
final class CheekPose {
    /** The vertices of one part of the sheet: two halves with two sides of four corners. */
    private static final int VERTICES_PER_PART = 16;

    private static final int ROWS = 3;
    private static final int AXES = 3;

    /** The numbers of a corner: its place in the view, and u and v for both sides. */
    private static final int NUMBERS = 7;

    // The rows, from the upper lip to the lower one.
    private static final int TOP = 0;
    private static final int MIDDLE = 1;
    private static final int BOTTOM = 2;

    /** Lips that are less far apart touch, in units of the model file. */
    private static final float TOUCHING = 0.02F;

    /** The most that the open edge is moved back or forward, as a part of its height. */
    private static final float MOST_MOVED = 0.3F;

    /** Where the lips are so far apart, the bulge is as large as it gets. */
    private static final float FULL_BULGE = 1.5F;

    private final CheekSkin skin;
    private final Matrix4f skullFromJaw = new Matrix4f();
    private final Matrix4f jawPlace = new Matrix4f();
    private final Vector3f[] sheet;

    /** For each row and corner its {@link #NUMBERS}. */
    private final float[] numbers;

    private final Vector3f normal = new Vector3f();
    private final Vector3f along = new Vector3f();
    private final Vector3f upright = new Vector3f();
    private final Vector3f move = new Vector3f();
    private final Vector3f scratch = new Vector3f();

    /** For each corner whether the lips touch there. */
    private final boolean[] isShut;

    /** How many vertices the open parts of the sheet have. */
    private int vertices;

    private boolean isTurned;

    /** Creates the room for the sheet of one animal. */
    CheekPose(CheekSkin skin) {
        this.skin = skin;
        this.sheet = new Vector3f[ROWS * skin.corners()];
        for (int i = 0; i < this.sheet.length; i++) {
            this.sheet[i] = new Vector3f();
        }
        this.numbers = new float[this.sheet.length * NUMBERS];
        this.isShut = new boolean[skin.corners()];
    }

    /** Returns the most vertices that a skin draws. */
    static int mostVertices(CheekSkin skin) {
        return (skin.corners() - 1) * VERTICES_PER_PART;
    }

    /** Draws nothing until the next {@link #pose}. */
    void clear() {
        this.vertices = 0;
    }

    /**
     * Stretches the skin between the lips.
     *
     * @param skull the pose of the bone with the upper lip
     * @param jaw the pose of the bone with the lower lip
     */
    void pose(PoseStack.Pose skull, PoseStack.Pose jaw) {
        // The boxes of a bone are in blocks and the skin in units, which are the same in both.
        if (!(Math.abs(skull.pose().determinantAffine()) > 0)) {
            // An animal of no size has no inverse, and nothing to see.
            clear();
            return;
        }
        skull.pose().invertAffine(this.skullFromJaw).mul(this.jawPlace.set(jaw.pose()));
        this.skullFromJaw.m30(this.skullFromJaw.m30() * JawBoxes.UNITS_PER_BLOCK);
        this.skullFromJaw.m31(this.skullFromJaw.m31() * JawBoxes.UNITS_PER_BLOCK);
        this.skullFromJaw.m32(this.skullFromJaw.m32() * JawBoxes.UNITS_PER_BLOCK);
        placeEdges();
        this.vertices = 0;
        for (int part = 0; part < this.skin.corners() - 1; part++) {
            this.vertices += isOpen(part) ? VERTICES_PER_PART : 0;
        }
        if (this.vertices > 0) {
            placeMiddle();
            findNormal(skull);
            lay(skull);
        }
    }

    /** Whether the lips are apart at one end or the other of a part of the sheet. */
    private boolean isOpen(int part) {
        return !this.skin.isSeam(part) && (!this.isShut[part] || !this.isShut[part + 1]);
    }

    /** Places the edges on the lips. */
    private void placeEdges() {
        for (int i = 0; i < this.skin.corners(); i++) {
            Vector3f top = this.skin.top(i, at(TOP, i));
            Vector3f bottom = this.skin.bottom(i, at(BOTTOM, i));
            this.skullFromJaw.transformPosition(bottom);
            this.isShut[i] =
                    top.sub(bottom, this.scratch).dot(this.skin.up())
                            <= this.skin.coveredAt(i) + TOUCHING;
            if (this.isShut[i]) {
                top.lerp(bottom, 0.5F);
                bottom.set(top);
            }
        }
    }

    private void placeMiddle() {
        int last = this.skin.corners() - 1;
        Vector3f joint = at(MIDDLE, 0);
        Vector3f end = at(MIDDLE, last);
        at(TOP, 0).lerp(at(BOTTOM, 0), 0.5F, joint);
        at(TOP, last).lerp(at(BOTTOM, last), 0.5F, end);
        float height = at(TOP, last).distance(at(BOTTOM, last));
        float most = MOST_MOVED * height;
        float forward = Math.clamp(this.skin.middle().forward(), -most, most);
        end.sub(joint, this.move);
        if (this.move.lengthSquared() > 0) {
            this.move.normalize(forward);
        }
        end.add(this.move);
        for (int i = 1; i < last; i++) {
            joint.lerp(end, this.skin.partOf(i), at(MIDDLE, i));
        }
        for (int i = 0; i <= last; i++) {
            float apart = at(TOP, i).distance(at(BOTTOM, i));
            float bulge = -this.skin.middle().in() * Math.min(1, apart / FULL_BULGE);
            at(MIDDLE, i).fma(bulge, this.skin.outward());
        }
    }

    /** Finds the one normal of the sheet, and the directions of its paint. */
    private void findNormal(PoseStack.Pose skull) {
        int last = this.skin.corners() - 1;
        Vector3f joint = at(TOP, 0);
        Vector3f top = at(TOP, last);
        Vector3f bottom = at(BOTTOM, last);
        top.sub(joint, this.along);
        bottom.sub(joint, this.upright);
        this.along.cross(this.upright, this.normal);
        this.isTurned = this.normal.dot(this.skin.outward()) < 0;
        if (this.isTurned) {
            this.normal.negate();
        }
        skull.normal().transform(this.normal);
        unit(this.normal);

        joint.sub(bottom, this.along);
        unit(this.along);
        top.sub(bottom, this.upright);
        this.upright.fma(-this.upright.dot(this.along), this.along);
        unit(this.upright);
    }

    private static void unit(Vector3f vector) {
        if (vector.lengthSquared() > 0) {
            vector.normalize();
        }
    }

    /** Lays the paint on the sheet, and moves the corners to where the animal is in the view. */
    private void lay(PoseStack.Pose skull) {
        for (int i = 0; i < this.sheet.length; i++) {
            this.sheet[i].div(JawBoxes.UNITS_PER_BLOCK, this.scratch);
            skull.pose().transformPosition(this.scratch);
            int to = i * NUMBERS;
            this.numbers[to] = this.scratch.x;
            this.numbers[to + 1] = this.scratch.y;
            this.numbers[to + 2] = this.scratch.z;
        }
        List<CheekSkin.Paint> paints = this.skin.paints();
        for (int i = 0; i < paints.size(); i++) {
            lay(paints.get(i));
        }
    }

    private void lay(CheekSkin.Paint paint) {
        int end = this.skin.corners() - 1;
        Vector3f bottom = at(BOTTOM, end);
        float height = Math.max(reach(at(TOP, end), bottom, this.upright), paint.height());
        float front =
                Math.min(
                        reach(at(TOP, paint.last()), bottom, this.along),
                        reach(at(BOTTOM, paint.last()), bottom, this.along));
        float rear =
                Math.max(
                        reach(at(TOP, paint.first()), bottom, this.along),
                        reach(at(BOTTOM, paint.first()), bottom, this.along));
        float length = Math.max(paint.length(), rear - front);
        CheekSkin.Tile outer = paint.outer();
        CheekSkin.Tile inner = paint.inner();
        for (int row = 0; row < ROWS; row++) {
            for (int i = paint.first(); i <= paint.last(); i++) {
                Vector3f corner = at(row, i);
                float back =
                        Math.clamp((reach(corner, bottom, this.along) - front) / length, 0F, 1F);
                float down = Math.clamp(1 - reach(corner, bottom, this.upright) / height, 0F, 1F);
                int to = (row * this.skin.corners() + i) * NUMBERS + AXES;
                this.numbers[to] = between(outer.frontU(), outer.backU(), back);
                this.numbers[to + 1] = between(outer.topV(), outer.bottomV(), down);
                this.numbers[to + 2] = between(inner.frontU(), inner.backU(), back);
                this.numbers[to + 3] = between(inner.topV(), inner.bottomV(), down);
            }
        }
    }

    private float reach(Vector3f corner, Vector3f from, Vector3f direction) {
        return corner.sub(from, this.scratch).dot(direction);
    }

    private static float between(float from, float to, float share) {
        return from + (to - from) * share;
    }

    private Vector3f at(int row, int corner) {
        return this.sheet[row * this.skin.corners() + corner];
    }

    /**
     * Writes the sheet into a block of memory, as {@link EntityVertices} lays it out.
     *
     * @param block the address, with room for {@link #mostVertices}
     * @param light the packed light
     * @param overlay the packed overlay
     * @param abgr the colour of each vertex
     * @return how many vertices it wrote
     */
    int put(long block, int light, int overlay, int abgr) {
        int outward = EntityVertices.packNormal(this.normal.x, this.normal.y, this.normal.z);
        int inward = EntityVertices.packNormal(-this.normal.x, -this.normal.y, -this.normal.z);
        int most = this.vertices == 0 ? 0 : mostVertices(this.skin);
        long to = block;
        for (int i = 0; i < most; i++) {
            if (!isOpen(i / VERTICES_PER_PART)) {
                continue;
            }
            int corner = cornerOf(i) * NUMBERS;
            int paint = corner + (isOuter(i) ? AXES : AXES + 2);
            EntityVertices.put(
                    to,
                    this.numbers[corner],
                    this.numbers[corner + 1],
                    this.numbers[corner + 2],
                    abgr,
                    this.numbers[paint],
                    this.numbers[paint + 1],
                    overlay,
                    light,
                    isOuter(i) ? outward : inward);
            to += EntityVertices.BYTES;
        }
        return this.vertices;
    }

    /** Adds the vertices one by one, to a buffer that takes no block. */
    void write(VertexConsumer buffer, int light, int overlay, int colour) {
        int most = this.vertices == 0 ? 0 : mostVertices(this.skin);
        for (int i = 0; i < most; i++) {
            if (!isOpen(i / VERTICES_PER_PART)) {
                continue;
            }
            int corner = cornerOf(i) * NUMBERS;
            int paint = corner + (isOuter(i) ? AXES : AXES + 2);
            float side = isOuter(i) ? 1 : -1;
            buffer.addVertex(
                    this.numbers[corner],
                    this.numbers[corner + 1],
                    this.numbers[corner + 2],
                    colour,
                    this.numbers[paint],
                    this.numbers[paint + 1],
                    overlay,
                    light,
                    side * this.normal.x,
                    side * this.normal.y,
                    side * this.normal.z);
        }
    }

    /** Of the 16 vertices of a part, the first 8 are on the outer side. */
    private static boolean isOuter(int vertex) {
        return vertex % VERTICES_PER_PART < VERTICES_PER_PART / 2;
    }

    /**
     * Returns the corner of the sheet that a vertex has. Each half of a part is one quad: two
     * corners of its upper row, then two of its lower row on the way back. The other side has the
     * same corners the other way round. So both sides are cut along the same diagonal.
     */
    private int cornerOf(int vertex) {
        int part = vertex / VERTICES_PER_PART;
        int half = vertex / 4 % 2;
        int step = vertex % 4;
        if (isOuter(vertex) == this.isTurned) {
            step = (4 - step) % 4;
        }
        int row = (half == 0 ? TOP : MIDDLE) + step / 2;
        int corner = part + (step == 1 || step == 2 ? 1 : 0);
        return row * this.skin.corners() + corner;
    }
}
