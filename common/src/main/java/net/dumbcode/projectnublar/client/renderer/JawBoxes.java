package net.dumbcode.projectnublar.client.renderer;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The boxes of the skull or of the lower jaw, in the rest pose. They tell where the lip is at each
 * place along the mouth, so that a cheek skin can hang from it ({@link CheekSkin}).
 *
 * <p>All numbers are in units of the model file. A place in the mouth has three of them: {@code
 * side} from the middle of the head to the cheek, {@code forward} from the joint of the jaw to the
 * snout, and {@code away} from the line of the closed lips into the bone.
 *
 * <p>Used once for each cheek of a model, when the model is drawn first.
 */
final class JawBoxes {
    static final float UNITS_PER_BLOCK = 16;

    private static final int CORNERS = 8;

    /** Boxes whose sides differ by less than this are one flat side. */
    private static final float FLAT = 0.03F;

    /** So far a point must be inside a box to count as in it. */
    private static final float INSIDE = 0.05F;

    private static final float SAME_DIRECTION = 1.0E-6F;
    private static final float TOUCH = 1.0E-4F;

    // The search for the lip: from the line of the lips into the bone.
    private static final int SEARCH_STEPS = 13;
    private static final int NEAR_STEPS = 7;
    private static final float SEARCH_STEP = 0.1F;
    private static final int HALVINGS = 9;
    private static final float BEFORE_LIP = 0.35F;
    private static final float PAST_EDGE = 0.015F;

    /** The search for the surface of the lip above an edge that lies in it. */
    private static final float DEPTH_STEP = 0.01F;

    private static final float MOST_DEPTH = 0.5F;

    private static final float FINE_STEP = 0.02F;
    private static final int FINE_STEPS = 83;

    /** How far the edge of a skin runs into the lip that covers it. */
    private static final float COVERED = 0.1F;

    /** An edge that would run so far past the lip has missed it. */
    private static final float TOO_DEEP = 0.2F;

    /** How far the edge of an outer skin stays before the lip. */
    private static final float BEFORE = 0.035F;

    private final List<Box> boxes = new ArrayList<>();
    private final Mouth mouth;

    /** 1 for the skull and -1 for the lower jaw: the bone lies above or below the lips. */
    private final int up;

    private final Vector3f start = new Vector3f();
    private final Vector3f direction = new Vector3f();

    /**
     * Collects boxes.
     *
     * @param mouth where the mouth is
     * @param up 1 for the skull and -1 for the lower jaw
     * @param tree the top bone of the boxes
     * @param takes the bones to use; a bone that it refuses hides none of the bones below it
     * @param without a bone whose tree is left out, or null
     */
    JawBoxes(
            Mouth mouth, int up, GeoBone tree, Predicate<String> takes, @Nullable GeoBone without) {
        this.mouth = mouth;
        this.up = up;
        addTree(tree, takes, without);
    }

    private void addTree(GeoBone bone, Predicate<String> takes, @Nullable GeoBone without) {
        if (bone == without) {
            return;
        }
        if (bone instanceof CuboidGeoBone cuboid && takes.test(bone.name())) {
            Matrix4f toSkull = this.mouth.toSkull(bone);
            for (GeoCube cube : cuboid.cubes) {
                this.boxes.add(Box.of(cube, toSkull));
            }
        }
        for (GeoBone child : bone.children()) {
            addTree(child, takes, without);
        }
    }

    /** Returns the farthest place before the joint that a box reaches. */
    float length() {
        float length = 0;
        for (Box box : this.boxes) {
            for (Vector3f corner : box.cornersInSkull()) {
                length = Math.max(length, this.mouth.forwardOf(corner));
            }
        }
        return length;
    }

    /**
     * Finds the lip at a place along the mouth.
     *
     * @param forward the place
     * @param before the lip at the place just behind it, or null at the joint. The lip can bend
     *     away from the line of the closed mouth, and the search then goes after it
     * @return the lip, or null when there is no bone
     */
    @Nullable
    Lip lipAt(float forward, @Nullable Lip before) {
        Lip lip = search(forward, 0);
        if (lip == null && before != null) {
            lip = search(forward, before.away - BEFORE_LIP);
            return lip == null ? before : lip;
        }
        return lip;
    }

    private @Nullable Lip search(float forward, float from) {
        float[] sides = new float[SEARCH_STEPS];
        float widest = 0;
        for (int i = 0; i < SEARCH_STEPS; i++) {
            sides[i] = sideAt(forward, awayAt(from, i));
            if (i < NEAR_STEPS || widest == 0) {
                widest = Math.max(widest, sides[i]);
            }
        }
        if (widest == 0) {
            return null;
        }
        int first = 0;
        while (sides[first] < widest - FLAT) {
            first++;
        }
        float low = first == 0 ? from - 0.3F : awayAt(from, first - 1);
        float high = awayAt(from, first);
        for (int i = 0; i < HALVINGS; i++) {
            float half = (low + high) / 2;
            if (sideAt(forward, half) >= widest - FLAT) {
                high = half;
            } else {
                low = half;
            }
        }
        return new Lip(sideAt(forward, high), high + PAST_EDGE);
    }

    private static float awayAt(float from, int step) {
        return from + SEARCH_STEP / 2 + step * SEARCH_STEP;
    }

    /** Returns how far the outermost box reaches to the side at a place, or 0 for no box. */
    private float sideAt(float forward, float away) {
        float side = 0;
        for (Box box : this.boxes) {
            this.mouth.place(this.start, 0, forward, away * this.up);
            this.mouth.place(this.direction, 1, forward, away * this.up);
            box.fromSkull.transformPosition(this.start);
            box.fromSkull.transformPosition(this.direction).sub(this.start);
            side = Math.max(side, box.exit(this.start, this.direction));
        }
        return side;
    }

    /**
     * Returns how far into the bone the edge of a skin runs.
     *
     * @param side how far to the side the edge is
     * @param forward its place along the mouth
     * @param lip the lip there
     * @param lips how the edge meets the lip
     */
    float edgeAt(float side, float forward, Lip lip, CheekPoints.Lips lips) {
        for (int i = 0; i < FINE_STEPS; i++) {
            float away = lip.away - BEFORE_LIP + i * FINE_STEP;
            if (isInside(side, forward, away)) {
                boolean isThick = isInside(side, forward, away + COVERED);
                if (isThick) {
                    away += lips == CheekPoints.Lips.COVER ? COVERED : -BEFORE;
                }
                // Behind the slanted end of a box, only a thin part of the bone is found.
                return away > lip.away + TOO_DEEP ? lip.away + COVERED : away;
            }
        }
        return lip.away;
    }

    /**
     * Returns how deep an edge lies in the lip that covers it, or 0 for one that lies free.
     *
     * @param side how far to the side the edge is
     * @param forward its place along the mouth
     * @param away how far into the bone it runs ({@link #edgeAt})
     */
    float depthOf(float side, float forward, float away) {
        float depth = 0;
        while (depth < MOST_DEPTH && isInside(side, forward, away - depth, 0)) {
            depth += DEPTH_STEP;
        }
        return depth;
    }

    private boolean isInside(float side, float forward, float away) {
        return isInside(side, forward, away, INSIDE);
    }

    private boolean isInside(float side, float forward, float away, float margin) {
        for (Box box : this.boxes) {
            this.mouth.place(this.start, side, forward, away * this.up);
            if (box.holds(box.fromSkull.transformPosition(this.start), margin)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The lip at one place along the mouth.
     *
     * @param side how far to the side its outer face is
     * @param away how far from the line of the closed lips the bone begins
     */
    record Lip(float side, float away) {}

    /**
     * Where a cheek box ends.
     *
     * @param side how far to the side its face is
     * @param top how far before the joint its front crosses the line of the closed lips
     * @param bottom how far before the joint the lower corner of its front is
     */
    record BoxEnd(float side, float top, float bottom) {}

    /** The place and the direction of a mouth, in the space of the skull bone. */
    static final class Mouth {
        private final Matrix4f skullFromModel;
        private final Vector3f joint;
        private final int cheekSide;
        private final int forwardY;
        private final int forwardZ;

        /**
         * Finds the mouth of a head.
         *
         * @param skull the bone that holds the upper lip
         * @param jaw the lower jaw, which turns round its pivot
         * @param cheekSide 1 or -1: the side of the head that x of the cheek has
         */
        Mouth(GeoBone skull, GeoBone jaw, int cheekSide) {
            this.skullFromModel = rest(skull).invertAffine();
            this.joint =
                    toSkull(jaw)
                            .transformPosition(
                                    new Vector3f(jaw.pivotX(), jaw.pivotY(), jaw.pivotZ()));
            this.cheekSide = cheekSide;
            Vector3f tip = tipOf(jaw).sub(this.joint);
            // A head can be built with its mouth up in the file, as that of the Brachiosaurus.
            boolean isUpright = Math.abs(tip.y) > Math.abs(tip.z);
            this.forwardY = isUpright ? (int) Math.signum(tip.y) : 0;
            this.forwardZ = isUpright ? 0 : (int) Math.signum(tip.z);
        }

        /**
         * The middle of the box of the jaw that is farthest from the joint. The bones below the jaw
         * with other names do not count: the dewlap of the Gallimimus hangs from its jaw.
         */
        private Vector3f tipOf(GeoBone jaw) {
            var boxes = new ArrayList<Box>();
            collect(jaw, boxes);
            var tip = new Vector3f(this.joint);
            for (Box box : boxes) {
                Vector3f middle = new Vector3f(box.low).add(box.high).mul(0.5F);
                box.fromSkull.invertAffine(new Matrix4f()).transformPosition(middle);
                if (middle.distanceSquared(this.joint) > tip.distanceSquared(this.joint)) {
                    tip = middle;
                }
            }
            return tip;
        }

        private void collect(GeoBone bone, List<Box> boxes) {
            if (bone instanceof CuboidGeoBone cuboid && CheekSkin.isJaw(bone)) {
                for (GeoCube cube : cuboid.cubes) {
                    boxes.add(Box.of(cube, toSkull(bone)));
                }
            }
            for (GeoBone child : bone.children()) {
                collect(child, boxes);
            }
        }

        /** Returns the matrix from the space of a bone to that of the skull, in the rest pose. */
        Matrix4f toSkull(GeoBone bone) {
            return new Matrix4f(this.skullFromModel).mul(rest(bone));
        }

        /** Sets a vector to a place in the mouth; {@code up} is away from the lower jaw. */
        Vector3f place(Vector3f to, float side, float forward, float up) {
            return to.set(
                    side * this.cheekSide,
                    this.joint.y + this.forwardY * forward - this.forwardZ * up,
                    this.joint.z + this.forwardZ * forward + this.forwardY * up);
        }

        /** Returns where the first box of a bone ends. */
        BoxEnd endOf(CuboidGeoBone bone) {
            List<Vector3f> corners = Box.of(bone.cubes[0], toSkull(bone)).cornersInSkull();
            corners.sort(Comparator.comparing(this::upOf));
            int half = corners.size() / 2;
            Comparator<Vector3f> byForward = Comparator.comparing(this::forwardOf);
            Vector3f bottom = Collections.max(corners.subList(0, half), byForward);
            Vector3f top = Collections.max(corners.subList(half, corners.size()), byForward);
            float bottomUp = upOf(bottom) - upOf(this.joint);
            float part = Math.clamp(-bottomUp / (upOf(top) - upOf(bottom)), 0F, 1F);
            float side = Float.NEGATIVE_INFINITY;
            for (Vector3f corner : corners) {
                side = Math.max(side, corner.x * this.cheekSide);
            }
            return new BoxEnd(
                    side, forwardOf(new Vector3f(bottom).lerp(top, part)), forwardOf(bottom));
        }

        private float upOf(Vector3f at) {
            return at.dot(up());
        }

        private float forwardOf(Vector3f at) {
            return (at.y - this.joint.y) * this.forwardY + (at.z - this.joint.z) * this.forwardZ;
        }

        /** Returns the direction from the lower lip to the upper one. */
        Vector3f up() {
            return new Vector3f(0, -this.forwardZ, this.forwardY);
        }

        /** Returns the direction from the middle of the head to the cheek. */
        Vector3f outward() {
            return new Vector3f(this.cheekSide, 0, 0);
        }

        /** The matrix of a bone in the rest pose of the model, in units of the model file. */
        private static Matrix4f rest(GeoBone bone) {
            Matrix4f rest = bone.parent() == null ? new Matrix4f() : rest(bone.parent());
            return rest.translate(bone.pivotX(), bone.pivotY(), bone.pivotZ())
                    .rotateZYX(bone.baseRotZ(), bone.baseRotY(), bone.baseRotX())
                    .translate(-bone.pivotX(), -bone.pivotY(), -bone.pivotZ());
        }
    }

    /**
     * One box, in the space where its sides are straight.
     *
     * @param low its lowest corner
     * @param high its highest corner
     * @param fromSkull the matrix from the space of the skull bone to that of the box
     */
    private record Box(Vector3f low, Vector3f high, Matrix4f fromSkull) {
        private static Box of(GeoCube cube, Matrix4f toSkull) {
            var low = new Vector3f(Float.POSITIVE_INFINITY);
            var high = new Vector3f(Float.NEGATIVE_INFINITY);
            for (GeoQuad quad : cube.quads()) {
                if (quad != null) {
                    for (GeoVertex vertex : quad.vertices()) {
                        var corner = new Vector3f(vertex.posX(), vertex.posY(), vertex.posZ());
                        low.min(corner.mul(UNITS_PER_BLOCK));
                        high.max(corner);
                    }
                }
            }
            PoseStack turn = new PoseStack();
            turn.scale(UNITS_PER_BLOCK, UNITS_PER_BLOCK, UNITS_PER_BLOCK);
            cube.translateToPivotPoint(turn);
            cube.rotate(turn);
            cube.translateAwayFromPivotPoint(turn);
            turn.scale(1 / UNITS_PER_BLOCK, 1 / UNITS_PER_BLOCK, 1 / UNITS_PER_BLOCK);
            Matrix4f place = new Matrix4f(toSkull).mul(turn.last().pose());
            return new Box(low, high, place.invertAffine());
        }

        private List<Vector3f> cornersInSkull() {
            Matrix4f toSkull = this.fromSkull.invertAffine(new Matrix4f());
            List<Vector3f> corners = new ArrayList<>();
            for (int i = 0; i < CORNERS; i++) {
                var corner =
                        new Vector3f(
                                (i & 1) == 0 ? this.low.x : this.high.x,
                                (i & 2) == 0 ? this.low.y : this.high.y,
                                (i & 4) == 0 ? this.low.z : this.high.z);
                corners.add(toSkull.transformPosition(corner));
            }
            return corners;
        }

        private boolean holds(Vector3f at, float margin) {
            for (int axis = 0; axis < 3; axis++) {
                if (at.get(axis) <= this.low.get(axis) + margin
                        || at.get(axis) >= this.high.get(axis) - margin) {
                    return false;
                }
            }
            return true;
        }

        /** Returns how many times {@code direction} a line runs until it leaves the box, or 0. */
        private float exit(Vector3f start, Vector3f direction) {
            float enter = Float.NEGATIVE_INFINITY;
            float leave = Float.POSITIVE_INFINITY;
            for (int axis = 0; axis < 3; axis++) {
                float at = start.get(axis);
                float step = direction.get(axis);
                float low = this.low.get(axis);
                float high = this.high.get(axis);
                if (Math.abs(step) < SAME_DIRECTION) {
                    if (at < low - TOUCH || at > high + TOUCH) {
                        return 0;
                    }
                    continue;
                }
                float one = (low - at) / step;
                float other = (high - at) / step;
                enter = Math.max(enter, Math.min(one, other));
                leave = Math.min(leave, Math.max(one, other));
            }
            return leave > enter ? Math.max(0, leave) : 0;
        }
    }
}
