package net.dumbcode.projectnublar.api.dinosaur;

import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.api.dinosaur.EggOpening.BabyPose;
import net.dumbcode.projectnublar.api.dinosaur.EggOpening.Mesh;
import net.dumbcode.projectnublar.api.dinosaur.EggOpening.Point;
import net.dumbcode.projectnublar.api.dinosaur.EggOpening.Shell;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityDimensions;
import org.joml.Matrix4f;

/**
 * The opening of one lying egg by the approved page {@code lying-egg}: where each piece of its
 * shell goes, and how the hatchling comes out. Immutable. Each pose follows from these two values
 * and the elapsed ticks alone, so all players see the same.
 *
 * <p>The egg of the page never rolled. A real one can lie on any side, also on an edge. So the
 * first push of the hatchling lets it fall onto the nearest of its four sides, and then each piece
 * moves as the piece of the page that lies in the same place.
 *
 * <p>In the code below times are in seconds, and lengths are in pixels of a shell with the scale 1.
 *
 * @param way where the shell opens
 * @param rollDegrees how far the egg has rolled about its long axis, as in {@link LyingEgg#pose}
 */
public record LyingEggOpening(LyingEgg.Opening way, float rollDegrees) {
    private static final int SIDES = 4;
    private static final float SIDE_DEGREES = 90F;

    /** The egg lies flat on a side after this time. */
    private static final double FLAT_SECONDS = 0.4;

    /** The first three pieces are the cap: two quarters of it and the half beside them. */
    private static final int CAP_PIECES = 3;

    private static final int CAP_HALF = 2;

    /** The cracks stand out from the shell by this much, so a piece may reach into the ground. */
    private static final double CRACK_DEPTH = 0.021;

    /** The length of the page's shells. The hatchling of a longer one has a longer way out. */
    private static final double PAGE_LENGTH = 10;

    /** How far the hatchling of the page walks: out of the end, or over the rim. */
    private static final double END_STEPS = 8.7;

    private static final double RIM_STEPS = 11.1;

    /** The most that the hatchling is long at the start, so that no moving piece meets it. */
    private static final double END_START_LENGTH = 1.82;

    private static final double RIM_START_LENGTH = 4.7;

    /** A hatchling is this many times as long as its tail reaches back, on the mean of all six. */
    private static final double LENGTH_PER_REACH = 1.7;

    /** The part of the shell's thickness that the hatchling does not fill at the start. */
    private static final double FREE_HEIGHT = 1.8;

    /** The feet start on the inside of the shell. */
    private static final double FEET = 0.73;

    /** The feet go over a rim by this much. */
    private static final double RIM_CLEARANCE = 0.19;

    /** With the half of the cap on top, the rim has the teeth of both quarters. */
    private static final double TEETH = 0.5;

    /** The rim of a short shell is near, so its hatchling rises sooner: seconds for each pixel. */
    private static final double SOONER = 0.055;

    // The four quarters of the lower shell, clockwise from the upper left as seen from behind.
    private static final List<Quarter> QUARTERS =
            List.of(
                    new Quarter(-1, true, 1.42, 0.64, 1.56),
                    new Quarter(1, true, 2.09, 0.57, 1.57),
                    new Quarter(1, false, 2.28, 0.45, 1.02),
                    new Quarter(-1, false, 1.78, 0.61, 1.55));

    // The parts of the cap that break away over the rim.
    private static final Leaf LEFT = new Leaf(-1, 2.03, 1, 0.85);
    private static final Leaf RIGHT = new Leaf(1, 2.03, 1, 0.93);
    // The page has no half of the cap beside the hatchling or above it.
    private static final Leaf LEFT_HALF = new Leaf(-1, 2.03, 0, 0.85);
    private static final Leaf RIGHT_HALF = new Leaf(1, 2.03, 0, 0.93);
    private static final Leaf LID = new Leaf(1, 3.2, 1.5, 0.93);

    /** Requires a way. */
    public LyingEggOpening {
        Objects.requireNonNull(way, "way");
    }

    /**
     * Moves a piece of the shell from its place in the upright shell, in blocks from the bottom
     * centre of that shell before its scale. The frame is that of {@link LyingEgg#pose}: the top of
     * the lying egg points toward negative Z. The matrix belongs to the caller. Time clamps at both
     * ends.
     *
     * @param eggModel the shell's resolved model
     * @param piece the index of the piece
     * @param ticks elapsed game ticks including the partial tick
     * @param scale the shell's scale in the world
     * @throws IllegalArgumentException if the model is unknown or time is not finite
     * @throws IndexOutOfBoundsException if the piece is outside the model
     */
    public Matrix4f piecePose(Identifier eggModel, int piece, float ticks, float scale) {
        Objects.checkIndex(piece, EggOpening.pieceCount(eggModel));
        double time = EggOpening.seconds(ticks);
        double rock = EggOpening.rock(time);
        double edge = edgeDegrees() * (1 - flat(time));
        float roll = (float) (side() * SIDE_DEGREES + edge - Math.toDegrees(rock));
        Matrix4f lying = LyingEgg.pose(eggModel, 1, LyingEgg.LYING_DEGREES, roll, 0);
        Shell shell = EggOpening.shell(eggModel);
        Matrix4f pose;
        if (piece >= CAP_PIECES) {
            Quarter quarter = QUARTERS.get(Math.floorMod(firstPlace(piece) + side(), SIDES));
            pose = quarter.move(time, shell.radius()).of(shell.pieces().get(piece), lying);
        } else if (way == LyingEgg.Opening.THROUGH_END) {
            pose = wholeCap(time, shell.radius(), rock).of(shell.cap(), lying);
        } else {
            pose = capPiece(piece, time, shell.radius()).of(shell.pieces().get(piece), lying);
        }
        return pose.scaleLocal(scale);
    }

    /** Returns the roll from the nearest flat side, at most half a quarter turn. */
    private double edgeDegrees() {
        return Math.IEEEremainder(rollDegrees, SIDE_DEGREES);
    }

    /** Returns how far the egg has fallen onto that side, from 0 to 1. */
    private double flat(double time) {
        return edgeDegrees() == 0 ? 1 : EggOpening.settle(time, 0, FLAT_SECONDS);
    }

    /** Returns how many quarter turns to the right the flat side is from that of the page: 0-3. */
    private int side() {
        long turns = Math.round((rollDegrees - edgeDegrees()) / SIDE_DEGREES);
        return Math.floorMod(turns, SIDES);
    }

    /** Returns the place of a quarter in an egg that never rolled, as in {@link #QUARTERS}. */
    private static int firstPlace(int piece) {
        return switch (piece) {
            case 0, 3 -> 0;
            case 1, 5 -> 1;
            case 6 -> 2;
            case 4 -> 3;
            default -> throw new IllegalArgumentException("No quarter of the shell " + piece);
        };
    }

    /** The gap that the pushes open between the cap and the lower shell. */
    private static double gap(double time) {
        return 0.57 * EggOpening.ramp(time, 0, 0.24)
                - 0.185 * EggOpening.ramp(time, 0.29, 0.46)
                + 0.46 * pry(time);
    }

    private static double pry(double time) {
        return EggOpening.ramp(time, 0.66, 1.02);
    }

    /** The cap rolls to the right in one piece. */
    private Move wholeCap(double time, double radius, double rock) {
        double pry = pry(time);
        double turn = -Math.PI / 2 * EggOpening.settle(time, 0.98, 0.87) - rock * pry;
        double right = radius * 2.28 * EggOpening.ramp(time, 0.84, 1.79);
        double ahead = gap(time) + 1.24 * pry + 0.36 * EggOpening.ramp(time, 1.2, 1.66);
        return new Move(turn, right, ahead, 0, flat(time));
    }

    private Move capPiece(int piece, double time, double radius) {
        if (piece == CAP_HALF) {
            return switch (side()) {
                case 0 -> rim(time);
                case 1 -> LEFT_HALF.move(time, radius);
                case 2 -> LID.move(time, radius);
                default -> RIGHT_HALF.move(time, radius);
            };
        }
        return switch (Math.floorMod(firstPlace(piece) + side(), SIDES)) {
            case 0 -> LEFT.move(time, radius);
            case 1 -> RIGHT.move(time, radius);
            default -> rim(time);
        };
    }

    /** The lower side of the cap stays on the ground and slides a little ahead at the end. */
    private Move rim(double time) {
        double ahead = capAhead(time) + 0.68 * EggOpening.ramp(time, 1.91, 2.52);
        return new Move(0.13 * EggOpening.settle(time, 2.09, 0.57), 0, ahead, 0, flat(time));
    }

    private static double capAhead(double time) {
        return gap(time) + 0.44 * pry(time);
    }

    /**
     * Fits the whole hatchling inside the shell and takes it out: through the open end, or over the
     * rim. It moves along the ground toward its place and stands there at the end. With a shorter
     * way than {@link #exitBlocks} it walks as far as that and waits there, on the ground.
     *
     * @param ticks elapsed game ticks including the partial tick
     * @param eggModel the shell's resolved model
     * @param eggScale the shell's scale in the world
     * @param model the unscaled model's turning diameter and height in blocks
     * @param hatchlingScale normal render scale including growth, size edits and clone variation
     * @param exit how far ahead of the middle of the egg the hatchling stands at the end, in blocks
     * @return the pose against the hatchling that stands at that place
     * @throws IllegalArgumentException for an unknown egg model, nonfinite time or invalid scale
     */
    public BabyPose baby(
            float ticks,
            Identifier eggModel,
            float eggScale,
            EntityDimensions model,
            float hatchlingScale,
            float exit) {
        double time = EggOpening.seconds(ticks);
        EggOpening.requireScales(eggScale, hatchlingScale);
        if (ticks >= LyingEgg.OPEN_TICKS) {
            return EggOpening.STANDING;
        }
        double unit = eggScale / EggOpening.UNITS;
        double radius = EggOpening.shell(eggModel).radius();
        double length = EggModels.heightPx(eggModel);
        double tail = model.width() / 2 * hatchlingScale;
        double start = startScale(radius, tail / unit, model.height() * hatchlingScale / unit);
        double grown =
                0.49 * EggOpening.ramp(time, 1.12, 1.81) + 0.51 * EggOpening.ramp(time, 1.59, 2.78);
        double scale = EggOpening.mix(start, 1, grown);
        double ahead = tailAhead(time, length) * unit + tail * scale;
        // With its place in the lower half of the shell, there is no rim to climb over.
        boolean climbs = way == LyingEgg.Opening.OVER_RIM && exit > length / 2 * unit;
        double up = feet(time, radius, length, climbs) + edgeLift(eggModel, time);
        return new BabyPose(
                (float) scale, (float) Math.min(ahead - exit, 0), (float) (up * unit), 0);
    }

    /**
     * Returns how far ahead of the middle of the lying egg the hatchling stands when it is out and
     * its way was free, in blocks. The parameters are those of {@link #baby}.
     *
     * @throws IllegalArgumentException for an unknown egg model
     */
    public float exitBlocks(
            Identifier eggModel, float eggScale, EntityDimensions model, float hatchlingScale) {
        double end = EggOpening.seconds(LyingEgg.OPEN_TICKS);
        double tail = tailAhead(end, EggModels.heightPx(eggModel)) * eggScale / EggOpening.UNITS;
        return (float) (tail + model.width() / 2 * hatchlingScale);
    }

    /**
     * Returns how far the hatchling has walked on its way out, in blocks: 0 while the egg is
     * closed.
     *
     * @param ticks elapsed game ticks including the partial tick
     * @param eggModel the shell's resolved model
     * @param eggScale the shell's scale in the world
     * @throws IllegalArgumentException for an unknown egg model or nonfinite time
     */
    public double crawled(float ticks, Identifier eggModel, float eggScale) {
        double steps = steps(EggOpening.seconds(ticks), EggModels.heightPx(eggModel));
        return steps * eggScale / EggOpening.UNITS;
    }

    /** Returns the size at which the hatchling fits in the shell, against its normal one. */
    private double startScale(double radius, double tail, double height) {
        double most = way == LyingEgg.Opening.OVER_RIM ? RIM_START_LENGTH : END_START_LENGTH;
        double fit =
                Math.min(most / (LENGTH_PER_REACH * tail), (2 * radius - FREE_HEIGHT) / height);
        return Math.min(EggOpening.MAX_START_SCALE, fit);
    }

    /** Returns how far the tip of the tail is ahead of the middle of the egg. */
    private double tailAhead(double time, double length) {
        double inside =
                1.39
                        + 0.22 * EggOpening.pulse(time, 0.17, 0.34, 0.58)
                        + 0.91 * EggOpening.ramp(time, 0.7, 1.12)
                        + 0.64 * EggOpening.ramp(time, 1.23, 1.73);
        return inside + steps(time, length) - length / 2;
    }

    /** Returns how far the hatchling has walked. */
    private double steps(double time, double length) {
        double out = way == LyingEgg.Opening.OVER_RIM ? RIM_STEPS : END_STEPS;
        return (out + length - PAGE_LENGTH) * EggOpening.ramp(time, 1.16, 2.96);
    }

    /** Returns the height of the feet: down to the ground, or first over the rim. */
    private double feet(double time, double radius, double length, boolean climbs) {
        if (!climbs) {
            return FEET * (1 - EggOpening.ramp(time, 1.58, 1.94));
        }
        boolean hasLid = side() == 2;
        double top = radius + RIM_CLEARANCE + (hasLid ? TEETH : 0);
        double sooner = Math.max(0, PAGE_LENGTH - length) * SOONER;
        double rise = EggOpening.ramp(time, 1.19 - sooner, 1.73 - sooner);
        return FEET + (top - FEET) * rise - top * EggOpening.ramp(time, 2.25, 2.85);
    }

    /** Returns how much higher the middle of an egg on its edge is than that of one on its side. */
    private double edgeLift(Identifier eggModel, double time) {
        double edge = edgeDegrees() * (1 - flat(time));
        if (edge == 0) {
            return 0;
        }
        Matrix4f lying = LyingEgg.pose(eggModel, 1, LyingEgg.LYING_DEGREES, (float) edge, 0);
        return EggOpening.restHeight(eggModel, lying) * EggOpening.UNITS
                - EggOpening.shell(eggModel).radius();
    }

    /**
     * How far a piece is from its place in the lying shell.
     *
     * @param turn the turn about the long axis in radians: a positive one brings the right side up
     * @param right the way to the right
     * @param ahead the way toward the top end of the egg
     * @param lift the way up
     * @param drop how much of its height above the ground the piece has lost, from 0 to 1
     */
    private record Move(double turn, double right, double ahead, double lift, double drop) {
        Matrix4f of(Mesh piece, Matrix4f lying) {
            Point middle = piece.center().moved(lying);
            Matrix4f pose = new Matrix4f(lying).rotateLocalZ((float) turn);
            double above = middle.y() - piece.restHeight(pose);
            double y =
                    middle.y()
                            + lift
                            - Math.max(0, above) * drop
                            + Math.max(0, -above - CRACK_DEPTH);
            return piece.place(pose, middle.x() + right, y, middle.z() - ahead);
        }
    }

    /**
     * A quarter of the lower shell. It leans outward and then falls to its side of the hatchling.
     *
     * @param side -1 for the left and 1 for the right
     * @param isUpper whether it lies over another quarter
     * @param start when it falls
     * @param duration how long it falls
     * @param angle how far it turns in the fall, in radians
     */
    private record Quarter(int side, boolean isUpper, double start, double duration, double angle) {
        Move move(double time, double radius) {
            double strain = EggOpening.ramp(time, start - 0.38, start);
            double fall = EggOpening.settle(time, start, duration);
            double give = EggOpening.ramp(time, 1.02, 1.83);
            double lean = 0.15 * strain * (1 - fall) + angle * fall;
            double spread =
                    (isUpper ? 0.74 : 0.56) * give + 0.16 * strain + (isUpper ? 1.22 : 1.02) * fall;
            return new Move(
                    isUpper ? -side * lean : side * lean,
                    side * radius * spread,
                    (isUpper ? -0.74 : -1.05) * fall,
                    isUpper ? 0.32 * give * (1 - fall) : 0,
                    fall);
        }
    }

    /**
     * A part of the cap that breaks away over the rim and falls beside it.
     *
     * @param side -1 for the left and 1 for the right
     * @param travel how far it goes to its side, in radii of the shell
     * @param lift how far the pushes lift it, as a share of the page's lift
     * @param start when it begins to go
     */
    private record Leaf(int side, double travel, double lift, double start) {
        Move move(double time, double radius) {
            double fall = EggOpening.settle(time, 1.26, 0.59);
            double right = side * radius * travel * EggOpening.ramp(time, start, start + 0.93);
            double raised = 0.83 * pry(time) + 0.18 * EggOpening.push(time);
            return new Move(
                    -side * 1.57 * fall, right, capAhead(time), lift * raised * (1 - fall), fall);
        }
    }
}
