package net.dumbcode.projectnublar.api.dinosaur;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityDimensions;
import org.joml.Matrix4f;

/**
 * The printed egg's opening, measured from the bottom centre of the stage two model. Thread-safe.
 * Poses depend on elapsed ticks, the shipped shape and the hatchling's drawn size.
 */
public final class EggOpening {
    /** Duration of the climb in game ticks. */
    public static final int OPEN_TICKS = 60;

    /** Lifetime in game ticks including the five seconds on the ground. */
    public static final int LIFE_TICKS = 160;

    private static final int TICKS_PER_SECOND = 20;

    /** The pixels of a model in one block. */
    static final int UNITS = 16;

    private static final double CAP_LIFTED = 1.02;
    private static final double PEEK_START = 1.23;
    static final double MAX_START_SCALE = 0.5;
    // Leave most of the free space above the horns while the cap turns.
    private static final double SPACE_BELOW_FEET = 0.125;
    private static final Identifier MALE_REX = Constants.modLoc("tyrannosaurus_rex_male");
    // The male mesh reaches 107.44 pixels back and 66.24 up, beyond the base model's box.
    private static final EntityDimensions MALE_REX_BOUNDS =
            EntityDimensions.scalable(2 * 6.72F, 4.15F);
    private static final double IMPACT = 1.85;
    private static final double CAP_TWIST = 0.28;
    private static final double CAP_SLIP = 1.93;
    static final BabyPose STANDING = new BabyPose(1, 0, 0, 0);

    // Same order as PIECES in build_egg_assets.py. Distances here are in egg radii.
    private static final List<Fragment> FRAGMENTS =
            List.of(
                    new Fragment(0.39, 2.35, -1.56, -1.22, 0.30, -0.72),
                    new Fragment(0.44, 1.79, 2.29, 1.34, -0.12, 0.48),
                    new Fragment(0.27, 2.86, 0.32, -0.04, 0.09, 0.18));

    // Front left, front right, back left, back right. The last corner only partly folds.
    private static final List<Corner> CORNERS =
            List.of(
                    new Corner(1.42, 0.64, -0.85, -0.86, 1.56, -0.22),
                    new Corner(1.78, 0.61, 0.13, -1.03, 1.55, 0.11),
                    new Corner(2.09, 0.57, -0.52, 0.99, 1.57, 0.18),
                    new Corner(2.28, 0.43, 0.38, 0.76, 1.02, -0.18));

    private EggOpening() {
        throw new AssertionError("No EggOpening instances");
    }

    /**
     * Returns the number of separate item models in one opening.
     *
     * @throws IllegalArgumentException if the model is unknown
     */
    public static int pieceCount(Identifier eggModel) {
        if (!EggModels.all().contains(Objects.requireNonNull(eggModel))) {
            throw new IllegalArgumentException("Unknown egg model " + eggModel);
        }
        return FRAGMENTS.size() + CORNERS.size();
    }

    /**
     * Returns the zero-based piece's item definition.
     *
     * @throws IllegalArgumentException if the model is unknown
     * @throws IndexOutOfBoundsException if the piece is outside the model
     */
    public static Identifier pieceItemModel(Identifier eggModel, int piece) {
        Objects.checkIndex(piece, pieceCount(eggModel));
        return EggModels.itemModel(eggModel).withSuffix("_piece_" + piece);
    }

    /**
     * Returns the width of the shell in blocks without its crack layer.
     *
     * @throws IllegalArgumentException if the model is unknown
     */
    static float width(Identifier eggModel, float scale) {
        return (float) (2 * shell(eggModel).radius() * scale / UNITS);
    }

    /**
     * Returns the measured shell and its pieces.
     *
     * @throws IllegalArgumentException if the model is unknown
     */
    static Shell shell(Identifier eggModel) {
        Shell shell = Shapes.MODELS.get(eggModel);
        if (shell == null) {
            throw new IllegalArgumentException("Unknown egg model " + eggModel);
        }
        return shell;
    }

    /** Returns the height of the shell in blocks without its crack layer. */
    static float height(Identifier eggModel, float scale) {
        return EggModels.heightPx(eggModel) * scale / UNITS;
    }

    /**
     * Returns the height in unscaled blocks at which the middle of the whole shell rests in this
     * rotation.
     *
     * @throws IllegalArgumentException if the model is unknown
     */
    static double restHeight(Identifier eggModel, Matrix4f rotation) {
        return shell(eggModel).whole().restHeight(rotation) / UNITS;
    }

    /**
     * Stands the whole shell on the ground in this rotation, in unscaled blocks from the bottom
     * centre of the upright shell. Changes and returns the matrix.
     *
     * @param x where the middle of the shell is, in unscaled blocks
     * @throws IllegalArgumentException if the model is unknown
     */
    static Matrix4f rest(Identifier eggModel, Matrix4f rotation, double x) {
        Mesh whole = shell(eggModel).whole();
        return whole.place(rotation, x * UNITS, whole.restHeight(rotation), 0);
    }

    /**
     * Expands only the sides of the registered box that the shell would cross.
     *
     * @throws IllegalArgumentException if the model is unknown
     */
    public static EntityDimensions hitBox(Identifier eggModel, float scale, EntityDimensions base) {
        float width = Math.max(base.width(), width(eggModel, scale));
        float height = Math.max(base.height(), height(eggModel, scale));
        return width == base.width() && height == base.height()
                ? base
                : EntityDimensions.scalable(width, height);
    }

    /**
     * Scales both the piece and its travel about the bottom centre of the egg.
     *
     * @throws IllegalArgumentException if the model is unknown or time is not finite
     * @throws IndexOutOfBoundsException if the piece is outside the model
     */
    public static Matrix4f piecePose(Identifier eggModel, int piece, float ticks, float scale) {
        Matrix4f pose = piecePose(eggModel, piece, ticks);
        return scale == 1F ? pose : pose.scaleLocal(scale, scale, scale);
    }

    /**
     * Moves a piece from the intact shell in blocks, with the front opening toward negative Z. The
     * returned matrix belongs to the caller. Time clamps at both ends.
     *
     * @throws IllegalArgumentException if the model is unknown or time is not finite
     * @throws IndexOutOfBoundsException if the piece is outside the model
     */
    public static Matrix4f piecePose(Identifier eggModel, int piece, float ticks) {
        Objects.checkIndex(piece, pieceCount(eggModel));
        double time = seconds(ticks);
        if (time == 0) {
            return new Matrix4f();
        }
        Shell shell = Shapes.MODELS.get(eggModel);
        if (piece < FRAGMENTS.size()) {
            if (time <= IMPACT) {
                return cap(shell.cap(), shell.radius(), time);
            }
            return FRAGMENTS.get(piece).land(shell, piece, time);
        }
        return CORNERS.get(piece - FRAGMENTS.size()).fall(shell.pieces().get(piece), time);
    }

    private static Matrix4f cap(Mesh cap, double radius, double time) {
        double gap = 0.57 * ramp(time, 0, 0.24) - 0.185 * ramp(time, 0.29, 0.46);
        double pry = ramp(time, 0.66, CAP_LIFTED);
        double slip = ramp(time, 1.2, 1.66);
        double fall = settle(time, 1.26, 0.59);
        double lean = (gap + pry * 0.46) * 0.18 + 0.39 * pry + 0.14 * slip;
        double turn = mix(lean, Math.PI / 2, fall);
        double roll = rock(time) * (1 - pry) - turn;
        double tilt = -0.11 * pry * (1 - slip);
        Matrix4f pose = rotation(roll, CAP_TWIST * slip, tilt);
        double x = Math.sin(turn) * (cap.halfHeight() + 0.2) + radius * (0.18 * pry + 0.81 * slip);
        double z = 0.28 * pry + (CAP_SLIP - 0.28) * slip;
        double drop = Math.clamp((time - 1.18) / 0.67, 0, 1);
        double raised = cap.center().y() + gap + 0.14 * pry - 0.87 * pry * pry;
        double rest = cap.restHeight(pose);
        double clearance = Math.max(0, raised - rest) * (1 - drop * drop);
        return cap.place(pose, x, rest + clearance, z);
    }

    private record Fragment(
            double duration, double x, double z, double twist, double tilt, double yaw) {
        Matrix4f land(Shell shell, int piece, double time) {
            // Each fragment starts at its own centre in the single rigid cap. Only the
            // lowest fragment is already on the ground when the cap first makes contact.
            double fall = settle(time, IMPACT, duration);
            double slide = ramp(time, IMPACT, IMPACT + duration);
            Matrix4f pose =
                    rotation(-Math.PI / 2, mix(CAP_TWIST, twist, fall), tilt * fall)
                            .rotateLocalY((float) (yaw * slide));
            Mesh mesh = shell.pieces().get(piece);
            Point contact = shell.contacts().get(piece);
            return mesh.place(
                    pose,
                    mix(contact.x(), x * shell.radius(), slide),
                    mesh.restHeight(pose) + contact.y() * (1 - fall),
                    mix(contact.z(), z * shell.radius(), slide));
        }
    }

    private record Corner(
            double start, double duration, double dx, double dz, double angle, double spin) {
        Matrix4f fall(Mesh mesh, double time) {
            double strain = ramp(time, start - 0.38, start);
            double fall = settle(time, start, duration);
            double lean = mix(0.15 * strain, angle, fall);
            double sway = rock(time) * ramp(time, 0.08, 0.24);
            if (sway == 0 && lean == 0) {
                return new Matrix4f();
            }
            double roll = sway * (1 - strain) - lean * dx;
            Matrix4f pose = rotation(roll, spin * fall, lean * dz);
            double reach = (mesh.halfHeight() * 0.9 + 0.35) * Math.sin(lean);
            Point center = mesh.center();
            double x = center.x() + dx * reach - Math.sin(sway) * center.y();
            return mesh.place(pose, x, mesh.restHeight(pose), center.z() + dz * reach);
        }
    }

    private static Matrix4f rotation(double roll, double twist, double tilt) {
        return new Matrix4f().rotationZYX((float) roll, (float) twist, (float) tilt);
    }

    /**
     * Returns the time in seconds, from 0 to the end of the opening.
     *
     * @throws IllegalArgumentException if the ticks are not finite
     */
    static double seconds(float ticks) {
        if (!Float.isFinite(ticks)) {
            throw new IllegalArgumentException("Invalid opening tick " + ticks);
        }
        return Math.clamp((double) ticks, 0, OPEN_TICKS) / TICKS_PER_SECOND;
    }

    static double mix(double start, double end, double fraction) {
        return start + (end - start) * fraction;
    }

    /** Returns a smooth rise from 0 at the start to 1 at the end. */
    static double ramp(double time, double start, double end) {
        double t = Math.clamp((time - start) / (end - start), 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** Returns a smooth rise from 0 to 1 at the peak and the way back to 0 at the end. */
    static double pulse(double time, double start, double peak, double end) {
        return ramp(time, start, peak) * (1 - ramp(time, peak, end));
    }

    /**
     * Returns the share of a fall at this time: it speeds up to 1 and then bounces back twice, the
     * second time less.
     */
    static double settle(double time, double start, double duration) {
        double q = Math.max(0, (time - start) / duration);
        if (q < 1) {
            return q * q * (1.7 - 0.7 * q);
        }
        double u = time - start - duration;
        return 1 - 0.061 * pulse(u, 0, 0.084, 0.176) - 0.017 * pulse(u, 0.176, 0.227, 0.287);
    }

    /** Returns how hard the baby pushes, from 0 to 1, over its four pushes. */
    static double push(double time) {
        return 0.8 * pulse(time, 0.01, 0.24, 0.46)
                + pulse(time, 0.64, 0.91, 1.2)
                + 0.68 * pulse(time, 1.39, 1.59, 1.87)
                + 0.48 * pulse(time, 2.03, 2.22, 2.52);
    }

    /** Returns the angle in radians by which the pushes rock the shell. */
    static double rock(double time) {
        double knock =
                3.4 * push(time)
                        - 1.25 * pulse(time, 0.35, 0.51, 0.61)
                        - 0.94 * pulse(time, 1.19, 1.29, 1.4);
        return Math.toRadians(knock) * (1 - ramp(time, 1, 2.1));
    }

    /**
     * A whole-body climb relative to the baby's standing pose.
     *
     * @param scale fraction of the hatchling's normal size
     * @param forward displacement in blocks along its heading
     * @param up displacement in blocks above its feet
     * @param tiltDegrees positive when the snout lifts
     */
    public record BabyPose(float scale, float forward, float up, float tiltDegrees) {}

    /**
     * Returns the reference climb curve for a baby that can start at half size.
     *
     * @throws IllegalArgumentException if time is not finite
     */
    public static BabyPose baby(float ticks) {
        return climb(seconds(ticks), MAX_START_SCALE, 0, 1, 1);
    }

    /**
     * Returns the box of the mesh that hatches. The tail of the male Tyrannosaurus is longer than
     * its species' box.
     *
     * @param model the name of the model files that the hatchling draws
     * @param base the bounds that the hatchling gives for this model
     */
    public static EntityDimensions hatchlingBounds(Identifier model, EntityDimensions base) {
        return MALE_REX.equals(model) ? MALE_REX_BOUNDS : base;
    }

    /**
     * Fits a hatchling to a shell of the original size.
     *
     * @throws IllegalArgumentException for an unknown egg model, nonfinite time or invalid scale
     */
    public static BabyPose baby(
            float ticks, Identifier eggModel, EntityDimensions model, float hatchlingScale) {
        return baby(ticks, eggModel, 1F, model, hatchlingScale);
    }

    /**
     * Fits the whole drawn hatchling inside the shell before it climbs over the first gap.
     *
     * @param ticks elapsed game ticks including the partial tick
     * @param eggModel the shell's resolved model
     * @param eggScale the shell's scale in the world
     * @param model the unscaled model's turning diameter and height in blocks
     * @param hatchlingScale normal render scale including growth, size edits and clone variation
     * @throws IllegalArgumentException for an unknown egg model, nonfinite time or invalid scale
     */
    public static BabyPose baby(
            float ticks,
            Identifier eggModel,
            float eggScale,
            EntityDimensions model,
            float hatchlingScale) {
        double time = seconds(ticks);
        requireScales(eggScale, hatchlingScale);
        double width = width(eggModel, eggScale);
        double height = height(eggModel, eggScale);
        double babyHeight = model.height() * hatchlingScale;
        double fit = Math.min(width / (model.width() * hatchlingScale), height / babyHeight);
        double start = Math.min(MAX_START_SCALE, fit);
        double feet = (height - babyHeight * start) * SPACE_BELOW_FEET;
        return climb(time, start, feet, ramp(time, CAP_LIFTED, PEEK_START), eggScale);
    }

    /**
     * Checks the scales of a shell and its hatchling.
     *
     * @throws IllegalArgumentException if one is not finite and above 0
     */
    static void requireScales(float eggScale, float hatchlingScale) {
        if (!(eggScale > 0) || !Float.isFinite(eggScale)) {
            throw new IllegalArgumentException("Invalid egg scale " + eggScale);
        }
        if (!(hatchlingScale > 0) || !Float.isFinite(hatchlingScale)) {
            throw new IllegalArgumentException("Invalid hatchling scale " + hatchlingScale);
        }
    }

    private static BabyPose climb(
            double time, double start, double feet, double release, double eggScale) {
        if (time >= (double) OPEN_TICKS / TICKS_PER_SECOND) {
            return STANDING;
        }
        double press = pulse(time, 0.17, 0.34, 0.58);
        double reach = ramp(time, 0.7, 1.12);
        double peek = ramp(time, PEEK_START, 1.73);
        double transfer = ramp(time, PEEK_START, 1.88);
        double climb = ramp(time, 1.59, 2.78);
        double grow = ramp(time, 1.47, 2.78);
        double brace = pulse(time, 2.31, 2.7, 3);
        double scale = mix(start, 1, 0.49 * ramp(time, 1.12, 1.81) + 0.51 * grow);
        double angle = 0.35 - 0.19 * reach + 0.14 * peek - 0.30 * climb + 0.14 * brace;
        // The shared pose has no species-specific muzzle pivot. Transfer the nose's
        // travel to the feet as they clear the rim, then return to the entity origin.
        double nose = -1.4 + 0.37 * press + 0.93 * reach + 0.97 * peek;
        double forward = mix(nose, 0.64, transfer) * (1 - climb);
        double up =
                (0.18 * press + 1.11 * reach + 0.8 * peek) * (1 - transfer)
                        + 0.55 * pulse(time, 1.59, 2.12, 2.78);
        return new BabyPose(
                (float) scale,
                (float) (release * forward * eggScale / UNITS),
                (float) mix(feet, up * eggScale / UNITS, release),
                (float) Math.toDegrees(release * angle));
    }

    // Like DinoAnimationLengths, read the mod's own classpath once. The client and server
    // need no model baker. Stack creation needs no geometry.
    private static final class Shapes {
        private static final Map<Identifier, Shell> MODELS = load();

        private Shapes() {
            throw new AssertionError("No Shapes instances");
        }

        private static Map<Identifier, Shell> load() {
            Map<Identifier, Shell> shells = new HashMap<>();
            for (Identifier model : EggModels.all()) {
                shells.put(model, Shell.read(model));
            }
            return Map.copyOf(shells);
        }
    }

    /** The meshes of a shell. Its cap is the first pieces together. Lengths are in pixels. */
    record Shell(Mesh whole, List<Mesh> pieces, Mesh cap, double radius, List<Point> contacts) {
        static Shell read(Identifier model) {
            int count = pieceCount(model);
            List<Mesh> pieces = new ArrayList<>(count);
            Set<Point> crown = new HashSet<>();
            for (int i = 0; i < count; i++) {
                Mesh piece = Mesh.read(pieceItemModel(model, i));
                pieces.add(piece);
                if (i < FRAGMENTS.size()) {
                    crown.addAll(piece.points());
                }
            }
            Mesh cap = Mesh.of(crown);
            double radius = cap.radius();
            Matrix4f impact = EggOpening.cap(cap, radius, IMPACT);
            List<Point> contacts = new ArrayList<>(FRAGMENTS.size());
            for (int i = 0; i < FRAGMENTS.size(); i++) {
                Mesh piece = pieces.get(i);
                Point center = piece.center().moved(impact);
                double gap = Math.max(0, center.y() - piece.restHeight(impact));
                contacts.add(new Point(center.x(), gap, center.z()));
            }
            // Without its cracks the shell has few corners. The pose of a lying egg reads each one.
            Mesh whole = Mesh.read(EggModels.itemModel(model));
            return new Shell(whole, List.copyOf(pieces), cap, radius, List.copyOf(contacts));
        }
    }

    /** A point in pixels from the bottom centre of the upright shell. */
    record Point(double x, double y, double z) {
        /** Returns where the pose, whose offset is in blocks, takes this point. */
        Point moved(Matrix4f pose) {
            return new Point(
                    pose.m00() * x + pose.m10() * y + pose.m20() * z + UNITS * pose.m30(),
                    pose.m01() * x + pose.m11() * y + pose.m21() * z + UNITS * pose.m31(),
                    pose.m02() * x + pose.m12() * y + pose.m22() * z + UNITS * pose.m32());
        }
    }

    /** The corners of a piece in pixels, with the middle about which it turns. */
    record Mesh(List<Point> points, Point center, double halfHeight, double radius) {
        // The outer stage two layer expands each side of the base boxes by 0.02 units.
        private static final double CRACK_OFFSET = 0.02;

        static Mesh read(Identifier id) {
            String path = "/assets/projectnublar/models/" + id.getPath() + ".json";
            Set<Point> points = new HashSet<>();
            try (InputStream stream = EggOpening.class.getResourceAsStream(path)) {
                if (stream == null) {
                    throw new IllegalStateException("Missing shell piece " + path);
                }
                try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                    JsonArray elements =
                            JsonParser.parseReader(reader)
                                    .getAsJsonObject()
                                    .getAsJsonArray("elements");
                    for (JsonElement element : elements) {
                        JsonArray from = element.getAsJsonObject().getAsJsonArray("from");
                        JsonArray to = element.getAsJsonObject().getAsJsonArray("to");
                        for (int i = 0; i < 8; i++) {
                            points.add(
                                    new Point(
                                            ((i & 1) == 0 ? from : to).get(0).getAsDouble()
                                                    - UNITS / 2,
                                            ((i & 2) == 0 ? from : to).get(1).getAsDouble()
                                                    + CRACK_OFFSET,
                                            ((i & 4) == 0 ? from : to).get(2).getAsDouble()
                                                    - UNITS / 2));
                        }
                    }
                }
            } catch (IOException error) {
                throw new UncheckedIOException("Cannot read shell piece " + path, error);
            }
            return of(points);
        }

        static Mesh of(Set<Point> points) {
            double left = Double.POSITIVE_INFINITY;
            double bottom = Double.POSITIVE_INFINITY;
            double front = Double.POSITIVE_INFINITY;
            double right = Double.NEGATIVE_INFINITY;
            double top = Double.NEGATIVE_INFINITY;
            double back = Double.NEGATIVE_INFINITY;
            for (Point point : points) {
                left = Math.min(left, point.x());
                bottom = Math.min(bottom, point.y());
                front = Math.min(front, point.z());
                right = Math.max(right, point.x());
                top = Math.max(top, point.y());
                back = Math.max(back, point.z());
            }
            Point center = new Point((left + right) / 2, (bottom + top) / 2, (front + back) / 2);
            return new Mesh(
                    List.copyOf(points),
                    center,
                    (top - bottom) / 2,
                    (right - left) / 2 - CRACK_OFFSET);
        }

        /** Returns how high the middle is when the mesh rests on the ground in this rotation. */
        double restHeight(Matrix4f rotation) {
            double low = Double.POSITIVE_INFINITY;
            for (int i = 0; i < points.size(); i++) {
                Point point = points.get(i);
                double y =
                        rotation.m01() * (point.x() - center.x())
                                + rotation.m11() * (point.y() - center.y())
                                + rotation.m21() * (point.z() - center.z());
                low = Math.min(low, y);
            }
            return -low;
        }

        /** Changes the rotation to a pose that has the middle at this place, and returns it. */
        Matrix4f place(Matrix4f rotation, double x, double y, double z) {
            return rotation.setTranslation(
                            (float) (x / UNITS), (float) (y / UNITS), (float) (z / UNITS))
                    .translate(
                            (float) (-center.x() / UNITS),
                            (float) (-center.y() / UNITS),
                            (float) (-center.z() / UNITS));
        }
    }
}
