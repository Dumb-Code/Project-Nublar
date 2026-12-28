package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Locale;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroundSpeed;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.MoveOperation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Measures how the animals of a scene walk, and writes one log line for the scene: the time to the
 * goal, the walked length against the straight line, the least gap between two bodies, the heading
 * changes and the stuck episodes. It reads places only, so the numbers mean the same for every
 * version of the herd code. It judges nothing: a test that needs a limit reads the number.
 *
 * <p>{@link Walk} measures one order of one animal: its turns, its stops and how it comes to its
 * goal. {@link #noStandingTurn} is the one judge here: it fails a test in the tick in which a body
 * turns and does not walk.
 *
 * <p>Call {@link #tick} once per game tick. The gap test compares each pair of animals, so its cost
 * grows with the square of their number: 66 pairs for 12 animals, 190 for 20, 1,225 for 50 and
 * 4,950 for 100. It is test code and lies outside the timed herd code.
 */
final class MoveMetrics {
    /** An animal that moves less than this in a tick, in blocks, stands: it has no heading. */
    private static final double STILL_BLOCKS = 0.01;

    /** A walk that turns this far from its last heading counts one change: the step of steering. */
    private static final float HEADING_CHANGE_DEGREES = 30;

    /** An animal that wants to walk and gets nowhere for this many ticks is stuck. */
    private static final int STUCK_TICKS = 40;

    /** An animal gets somewhere when it is this far, in blocks, from where its count began. */
    private static final double STUCK_BLOCKS = 0.5;

    /** The path share leaves out an animal that ends nearer than this, in blocks, to its start. */
    private static final double SHORTEST_LINE = 1;

    private static final int NOT_YET = -1;

    /** Whether {@link #noStandingTurn} watches the drawn body too. W14 turns it on. */
    private static final boolean IS_BODY_YAW_WATCHED = false;

    private final String scene;
    private final List<Track> tracks;
    private int ticks;
    private int ticksToGoal = NOT_YET;
    private double leastGap = Double.POSITIVE_INFINITY;
    private boolean logged;

    private MoveMetrics(String scene, List<Track> tracks) {
        this.scene = scene;
        this.tracks = tracks;
    }

    /** Starts to measure: the animals stand at their start places now. */
    static MoveMetrics start(String scene, List<Dinosaur> animals) {
        List<Track> tracks = new ArrayList<>(animals.size());
        for (Dinosaur animal : animals) {
            tracks.add(new Track(animal));
        }
        return new MoveMetrics(scene, List.copyOf(tracks));
    }

    /** Reads the animals of this tick. */
    void tick() {
        this.ticks++;
        for (Track track : this.tracks) {
            track.tick();
        }
        for (int i = 0; i < this.tracks.size(); i++) {
            for (int j = i + 1; j < this.tracks.size(); j++) {
                double gap = gap(this.tracks.get(i).animal, this.tracks.get(j).animal);
                this.leastGap = Math.min(this.leastGap, gap);
            }
        }
    }

    /** Stops the clock of the way to the goal; only the first call counts. */
    void reachedGoal() {
        if (this.ticksToGoal == NOT_YET) {
            this.ticksToGoal = this.ticks;
        }
    }

    /**
     * Returns the walked length of all animals together, divided by their straight lines from start
     * to now; 1 is a straight walk. NaN while no animal is a block or more from its start.
     */
    double pathShare() {
        double walked = 0;
        double straight = 0;
        for (Track track : this.tracks) {
            double line = track.blocksFromStart();
            if (line >= SHORTEST_LINE) {
                walked += track.walked;
                straight += line;
            }
        }
        return straight == 0 ? Double.NaN : walked / straight;
    }

    /**
     * Returns the least gap between two bodies so far, in blocks: the distance of their middles
     * less half the width of each. Below 0 they overlap; infinite with fewer than two animals.
     */
    double leastGap() {
        return this.leastGap;
    }

    /** Returns how many times an animal turned its walk by 30 degrees or more, for all together. */
    int headingChanges() {
        int changes = 0;
        for (Track track : this.tracks) {
            changes += track.headingChanges;
        }
        return changes;
    }

    /** Returns how many times an animal that wanted to walk got nowhere, for all together. */
    int stuckEpisodes() {
        int episodes = 0;
        for (Track track : this.tracks) {
            episodes += track.stuckEpisodes;
        }
        return episodes;
    }

    /** Returns the line of the scene. */
    String line() {
        String time =
                this.ticksToGoal == NOT_YET
                        ? "goal not reached in " + this.ticks + " ticks"
                        : "goal in " + this.ticksToGoal + " ticks";
        return String.format(
                Locale.ROOT,
                "Move metrics of %s: %d animals, %s, path / straight line %.2f,"
                        + " least gap %.2f blocks, %d heading changes, %d stuck episodes",
                this.scene,
                this.tracks.size(),
                time,
                this.pathShare(),
                this.leastGap,
                this.headingChanges(),
                this.stuckEpisodes());
    }

    /** Writes the line of the scene to the log; only the first call writes. */
    void log() {
        if (!this.logged) {
            this.logged = true;
            Constants.LOG.info("{}", this.line());
        }
    }

    private static double gap(Dinosaur a, Dinosaur b) {
        double middles = horizontal(a.getX() - b.getX(), a.getZ() - b.getZ());
        return middles - (a.getBbWidth() + b.getBbWidth()) / 2;
    }

    private static double horizontal(double x, double z) {
        return Math.sqrt(x * x + z * z);
    }

    /** One animal and what it has walked. */
    private static final class Track {
        private final Dinosaur animal;
        private final double startX;
        private final double startZ;
        private double lastX;
        private double lastZ;
        private double walked;
        private float heading = Float.NaN;
        private int headingChanges;

        /** Where and since how many ticks the animal gets nowhere. */
        private double heldX;

        private double heldZ;
        private int heldTicks;
        private int stuckEpisodes;

        Track(Dinosaur animal) {
            this.animal = animal;
            this.startX = animal.getX();
            this.startZ = animal.getZ();
            this.lastX = this.startX;
            this.lastZ = this.startZ;
            this.heldX = this.startX;
            this.heldZ = this.startZ;
        }

        void tick() {
            double x = this.animal.getX() - this.lastX;
            double z = this.animal.getZ() - this.lastZ;
            this.lastX = this.animal.getX();
            this.lastZ = this.animal.getZ();
            double moved = horizontal(x, z);
            this.walked += moved;
            if (moved >= STILL_BLOCKS) {
                this.turnTo((float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG));
            }
            this.countStuck();
        }

        private void turnTo(float direction) {
            if (Float.isNaN(this.heading)) {
                this.heading = direction;
            } else if (Mth.degreesDifferenceAbs(this.heading, direction)
                    >= HEADING_CHANGE_DEGREES) {
                this.heading = direction;
                this.headingChanges++;
            }
        }

        private void countStuck() {
            double away = horizontal(this.lastX - this.heldX, this.lastZ - this.heldZ);
            if (away >= STUCK_BLOCKS || !this.wantsToWalk()) {
                this.heldX = this.lastX;
                this.heldZ = this.lastZ;
                this.heldTicks = 0;
                return;
            }
            // One episode, however long it lasts.
            if (++this.heldTicks == STUCK_TICKS) {
                this.stuckEpisodes++;
            }
        }

        /** Whether a path, a wanted place or the herd steering moves the animal now. */
        private boolean wantsToWalk() {
            return this.animal.getNavigation().isInProgress()
                    || this.animal.getMoveControl().hasWanted()
                    || this.animal.getMoveControl() instanceof HerdMoveControl control
                            && control.isSteering();
        }

        private double blocksFromStart() {
            return horizontal(this.lastX - this.startX, this.lastZ - this.startZ);
        }
    }

    /**
     * Fails the test in the tick in which the animal turns and does not walk at least as far as its
     * smallest circle asks. It watches from now to the end of the test, on land and in water.
     *
     * @param animal the animal, at its start place and with its start yaw
     */
    static void noStandingTurn(GameTestHelper helper, Dinosaur animal) {
        Watch watch = new Watch(animal);
        helper.onEachTick(() -> {
            watch.tick();
            Walk walk = watch.walk();
            int turns = walk.standingTurnTicks();
            if (IS_BODY_YAW_WATCHED) {
                turns += walk.standingBodyTurnTicks();
            }
            helper.assertTrue(turns == 0, animal + " turns and does not walk");
        });
    }

    /** Reads one animal in each tick for its {@link Walk}. */
    static final class Watch {
        private final Dinosaur animal;
        private final Walk walk;

        /** The speed at which its control drove it in the last tick, in blocks per tick. */
        private double lastDriven;

        /** Starts to watch an animal: it stands at its start place now. */
        Watch(Dinosaur animal) {
            this.animal = animal;
            this.walk = new Walk(animal.getX(), animal.getZ(), animal.getYRot(), animal.yBodyRot);
        }

        Walk walk() {
            return this.walk;
        }

        /** Reads the animal of this tick. */
        void tick() {
            this.walk.tick(
                    this.animal.getX(),
                    this.animal.getZ(),
                    this.animal.getYRot(),
                    this.animal.yBodyRot,
                    this.ownMove(),
                    this.animal.turnRadiusBlocks());
        }

        /**
         * Returns how much of the level move of this tick was the animal's own, in blocks: the part
         * along its heading, forward or backward, and no more than its control drove it. A push, a
         * slide along a wall and a fall give none of it. W10 reads the control's own number here.
         */
        private double ownMove() {
            boolean isInWater = this.animal.isInWater();
            boolean isOperated =
                    this.animal.getMoveControl() instanceof HerdMoveControl control
                            && control.moveOperation() != MoveOperation.NONE;
            double driven = this.animal.zza == 0 ? 0 : this.drivenBlocks(isInWater);
            // The body keeps a part of the speed of the last tick, so a braking one goes on faster.
            double most = Math.max(driven, this.lastDriven);
            this.lastDriven = driven;
            if (!this.animal.onGround() && !isInWater) {
                return 0;
            }
            double own = this.walk.alongHeading(this.animal);
            // Only an operation, the reverse, walks backward. Else a move backward is a push.
            return isOperated ? Math.abs(own) : Math.clamp(own, 0, most);
        }

        /** Returns the steady speed of the drive of this tick; in water no speed is known. */
        private double drivenBlocks(boolean isInWater) {
            return isInWater
                    ? Double.POSITIVE_INFINITY
                    : GroundSpeed.groundSpeed(1, this.animal.getSpeed());
        }
    }

    /**
     * What one animal does on one order after the other, from plain numbers. Angles go in and out
     * in degrees, ways in blocks, times in ticks. Call {@link #tick} once per game tick.
     */
    static final class Walk {
        /** A smaller turn in a tick is a rounding error of the yaw, in degrees. */
        private static final double LEAST_TURN = 0.001;

        /** For the rounding of a place: a turn may be so much larger than the way allows. */
        private static final double ROUNDING = 0.99;

        /** An animal stops when it moves less than this share of its walk (design, section 6). */
        private static final double STOP_SHARE = 1.0 / 20;

        /**
         * The turn changes its side when it goes so far to the other one, in degrees. A straight
         * way to a place swings by up to 0.64.
         */
        private static final double SIDE_DEGREES = 1;

        /** It passed the goal when it came nearer by this and went away by this, in blocks. */
        private static final double PASS_BLOCKS = 0.5;

        /** An animal moved toward its goal when it is nearer by this, in blocks (a guess). */
        private static final double TOWARD_BLOCKS = 0.1;

        private double x;
        private double z;
        private double yaw;
        private double bodyYaw;
        private int standingTurnTicks;
        private int standingBodyTurnTicks;

        // The order.

        private boolean hasOrder;
        private double goalX;
        private double goalZ;
        private double walkSpeed;
        private int startTicks;
        private int brakingTicks;
        private double startDistance;
        private int ticks;

        /** The ticks of the order, by their number, in which the animal stopped. */
        private final BitSet stops = new BitSet();

        private double walked;
        private double turned;

        /** The side of the turn, and how far it has gone to the other side since. */
        private int side;

        private double otherSide;
        private int sideChanges;

        /** The nearest or the farthest place since the animal began to go away or to come. */
        private boolean isComing;

        private double turningPoint;
        private int passes;

        /** The axis across the heading at the start, and how far the places reach along it. */
        private double acrossX;

        private double acrossZ;
        private double leastAcross;
        private double mostAcross;

        /** Starts at a place, with no order. */
        Walk(double x, double z, double yaw, double bodyYaw) {
            this.x = x;
            this.z = z;
            this.yaw = yaw;
            this.bodyYaw = bodyYaw;
        }

        /**
         * An order begins at the place of now, and all of its counts begin again. The ticks of a
         * standing turn go on: no order allows one.
         *
         * @param goalX the goal
         * @param goalZ the goal
         * @param walkSpeed the walk of the animal, in blocks per tick
         * @param startTicks the ticks of its worked-out start, in which it may be slow
         * @param brakingTicks the ticks of its braking right before an arrival, in which it may be
         *     slow
         */
        void order(double goalX, double goalZ, double walkSpeed, int startTicks, int brakingTicks) {
            this.hasOrder = true;
            this.goalX = goalX;
            this.goalZ = goalZ;
            this.walkSpeed = walkSpeed;
            this.startTicks = startTicks;
            this.brakingTicks = brakingTicks;
            this.startDistance = this.goalDistance();
            this.ticks = 0;
            this.stops.clear();
            this.walked = 0;
            this.turned = 0;
            this.side = 0;
            this.otherSide = 0;
            this.sideChanges = 0;
            this.isComing = false;
            this.turningPoint = this.startDistance;
            this.passes = 0;
            this.acrossX = Math.cos(Math.toRadians(this.yaw));
            this.acrossZ = Math.sin(Math.toRadians(this.yaw));
            this.leastAcross = this.across();
            this.mostAcross = this.leastAcross;
        }

        /**
         * The order is over, and its counts stay as they are. Only after an arrival the stops of
         * its very end were the braking for the goal, and go. One that it walked on from stays.
         *
         * @param hasArrived whether the animal came to the goal
         */
        void endOrder(boolean hasArrived) {
            this.hasOrder = false;
            if (hasArrived) {
                int lastMove = this.stops.previousClearBit(this.ticks);
                int beforeBraking = this.ticks - this.brakingTicks;
                this.stops.clear(Math.max(lastMove, beforeBraking) + 1, this.ticks + 1);
            }
        }

        /**
         * Returns whether the animal is so near to the goal, and nearer than at the start of the
         * order. One that never moved has not arrived, also when it stood beside the goal.
         */
        boolean isAtGoal(double reachBlocks) {
            double distance = this.goalDistance();
            return distance <= reachBlocks && distance <= this.startDistance - TOWARD_BLOCKS;
        }

        /**
         * Reads one tick.
         *
         * @param x the place now
         * @param z the place now
         * @param yaw the yaw now
         * @param bodyYaw the yaw of the drawn body now
         * @param ownMove how much of the level move of this tick was the animal's own
         * @param smallestCircle the radius of the smallest circle of the animal
         */
        void tick(
                double x,
                double z,
                double yaw,
                double bodyYaw,
                double ownMove,
                double smallestCircle) {
            double turn = Mth.wrapDegrees(yaw - this.yaw);
            if (isStandingTurn(turn, ownMove, smallestCircle)) {
                this.standingTurnTicks++;
            }
            double bodyTurn = Mth.wrapDegrees(bodyYaw - this.bodyYaw);
            if (isStandingTurn(bodyTurn, ownMove, smallestCircle)) {
                this.standingBodyTurnTicks++;
            }
            double moved = horizontal(x - this.x, z - this.z);
            this.x = x;
            this.z = z;
            this.yaw = yaw;
            this.bodyYaw = bodyYaw;
            if (this.hasOrder) {
                this.tickOrder(turn, moved, ownMove);
            }
        }

        private static boolean isStandingTurn(double turn, double ownMove, double smallestCircle) {
            double least = Math.toRadians(Math.abs(turn)) * smallestCircle * ROUNDING;
            return Math.abs(turn) > LEAST_TURN && ownMove < least;
        }

        private void tickOrder(double turn, double moved, double ownMove) {
            this.ticks++;
            this.walked += moved;
            this.turned += Math.abs(turn);
            double distance = this.goalDistance();
            if (this.ticks > this.startTicks && ownMove < this.walkSpeed * STOP_SHARE) {
                this.stops.set(this.ticks);
            }
            this.countSide(turn);
            this.countPass(distance);
            this.leastAcross = Math.min(this.leastAcross, this.across());
            this.mostAcross = Math.max(this.mostAcross, this.across());
        }

        private void countSide(double turn) {
            this.otherSide = this.side == 0 || turn * this.side < 0 ? this.otherSide + turn : 0;
            if (Math.abs(this.otherSide) >= SIDE_DEGREES) {
                if (this.side != 0) {
                    this.sideChanges++;
                }
                this.side = this.otherSide > 0 ? 1 : -1;
                this.otherSide = 0;
            }
        }

        private void countPass(double distance) {
            boolean goesOn = this.isComing == distance < this.turningPoint;
            if (goesOn) {
                this.turningPoint = distance;
            } else if (Math.abs(distance - this.turningPoint) >= PASS_BLOCKS) {
                if (this.isComing) {
                    this.passes++;
                }
                this.isComing = !this.isComing;
                this.turningPoint = distance;
            }
        }

        private double across() {
            return this.x * this.acrossX + this.z * this.acrossZ;
        }

        /**
         * Returns the part of the way from the last place to an animal that lies along its heading,
         * the middle one between the last yaw and that of now; below 0 for a move backward.
         */
        private double alongHeading(Dinosaur animal) {
            double turn = Mth.wrapDegrees(animal.getYRot() - this.yaw);
            double heading = Math.toRadians(this.yaw + turn / 2);
            double moveX = animal.getX() - this.x;
            double moveZ = animal.getZ() - this.z;
            return moveZ * Math.cos(heading) - moveX * Math.sin(heading);
        }

        /** Returns the ticks in which the yaw turned further than the own way allows. */
        int standingTurnTicks() {
            return this.standingTurnTicks;
        }

        /** Returns the ticks in which the drawn body turned further than the own way allows. */
        int standingBodyTurnTicks() {
            return this.standingBodyTurnTicks;
        }

        /**
         * Returns the ticks of the order in which the animal stopped. Before {@link #endOrder}
         * those of a braking for the goal are among them.
         */
        int stopTicks() {
            return this.stops.cardinality();
        }

        /** Returns the ticks since the order began, or that it took when it is over. */
        int ticks() {
            return this.ticks;
        }

        /** Returns the way that the animal made on the order. */
        double walkedBlocks() {
            return this.walked;
        }

        /** Returns how far the animal turned on the order, to both sides together. */
        double turnedDegrees() {
            return this.turned;
        }

        /**
         * Returns the turn beyond what the way needs; below 0 the animal turned less.
         *
         * @param neededDegrees the turn that a feasible way needs
         */
        double turnBeyond(double neededDegrees) {
            return this.turned - neededDegrees;
        }

        /** Returns how many times the turn changed its side. */
        int sideChanges() {
            return this.sideChanges;
        }

        /** Returns how many times the animal came to the goal and went away from it again. */
        int passes() {
            return this.passes;
        }

        /** Returns how far the animal is from the goal of the order now. */
        double goalDistance() {
            return horizontal(this.goalX - this.x, this.goalZ - this.z);
        }

        /**
         * Returns the largest distance between two places of the order, across the heading at its
         * start: the diameter of a turn round.
         */
        double diameter() {
            return this.mostAcross - this.leastAcross;
        }
    }

    /**
     * A way that the animal can walk.
     *
     * @param ticks the time of the soonest one, with the speeding up and the braking
     * @param turnDegrees the turn that a way needs, in degrees
     */
    record Feasible(int ticks, double turnDegrees) {
        /** The bend grows and goes back over this share of the radius each (design, "Turn"). */
        private static final double EASE_RADII = 0.4;

        /** The shares of its pace at which an animal may take a curve; W9 has the same four. */
        private static final double[] SPEED_SHARES = {1, 0.7, 0.45, 0};

        /** The steps in which the straight way before a curve is tried, in blocks. */
        private static final double STRAIGHT_STEP = 0.5;

        /** The longest straight way before a curve, in radii: enough for a goal in its circle. */
        private static final double STRAIGHT_RADII = 4;

        private static final double DEGREES_OF_RADIAN = 180 / Math.PI;

        /** A goal right behind a body needs a half turn, whatever the curve to it turns. */
        private static final double HALF_TURN = 180;

        /**
         * Returns a way of straight stretches with a bend between each two. The body takes a bend
         * on the smallest circle at the fastest pace there, and passes both its ends at that pace.
         * It stands at the start and at the end of the way.
         *
         * @param bendDegrees the turn of each bend
         * @param stretches the straight ways, in blocks, without what the bends take of them
         *     ({@link #tangent})
         */
        static Feasible alongBends(
                CurveStep.Limits limits, double speed, double bendDegrees, double... stretches) {
            int bends = stretches.length - 1;
            double bendSpeed = Math.min(speed, limits.calmRate() * limits.radius());
            double bendBlocks = (Math.toRadians(bendDegrees) + EASE_RADII) * limits.radius();
            double ticks = bends * bendBlocks / bendSpeed;
            for (int i = 0; i <= bends; i++) {
                double from = i == 0 ? 0 : bendSpeed;
                double to = i == bends ? 0 : bendSpeed;
                ticks += stretchTicks(stretches[i], from, to, limits, speed);
            }
            return new Feasible(Mth.ceil(ticks), bends * bendDegrees);
        }

        /** As {@link #alongBends}, for lines of one length from bend to bend. */
        static Feasible alongEqualBends(
                CurveStep.Limits limits,
                double speed,
                double bendDegrees,
                int lines,
                double lineBlocks) {
            double tangent = tangent(limits.radius(), bendDegrees);
            double[] stretches = new double[lines];
            for (int i = 0; i < lines; i++) {
                int bendsBeside = i == 0 || i == lines - 1 ? 1 : 2;
                stretches[i] = lineBlocks - bendsBeside * tangent;
            }
            return alongBends(limits, speed, bendDegrees, stretches);
        }

        /**
         * Returns the ticks of a straight way: the body speeds up, goes on at its pace if the way
         * is long enough for that, and brakes.
         */
        private static double stretchTicks(
                double blocks, double from, double to, CurveStep.Limits limits, double speed) {
            double up = limits.speedUp();
            double brake = limits.brake();
            // The top speed at which the way to speed up and the way to brake fill the stretch.
            double square =
                    (2 * blocks + from * from / up + to * to / brake) / (1 / up + 1 / brake);
            double top = Math.clamp(Math.sqrt(square), Math.max(from, to), speed);
            double changing =
                    (top * top - from * from) / (2 * up) + (top * top - to * to) / (2 * brake);
            double steady = Math.max(0, blocks - changing);
            return (top - from) / up + (top - to) / brake + steady / top;
        }

        /**
         * Returns how much of the straight way on each side of a bend its eased turn takes: from
         * the point where the two lines meet to the end of the turn, in blocks. The easing moves
         * the circle inward by its square / 24 radii and begins half its length earlier.
         */
        static double tangent(double radius, double bendDegrees) {
            double shift = 1 + EASE_RADII * EASE_RADII / 24;
            double half = Math.toRadians(bendDegrees) / 2;
            return radius * (shift * Math.tan(half) + EASE_RADII / 2);
        }

        /**
         * Returns the time of the soonest way to a place in open ground from a stand, some blocks
         * straight on and then one curve, and the least turn of all those ways. The two can be from
         * two ways. A place right behind needs a half turn. Null when there is no way.
         *
         * @param ahead how far ahead of the body the place lies, below 0 behind it, in blocks
         * @param beside how far to its right the place lies, in blocks
         */
        static @Nullable Feasible toPlace(
                double ahead, double beside, CurveStep.Limits limits, double speed) {
            int soonest = Integer.MAX_VALUE;
            double leastTurn = ahead < 0 && beside == 0 ? HALF_TURN : Double.POSITIVE_INFINITY;
            for (double share : SPEED_SHARES) {
                double pace = Math.max(speed * share, limits.slowestPace());
                CurveStep.Pose pose = new CurveStep.Pose(0, 0, 0, 0, 0);
                int ticks = 0;
                double most = STRAIGHT_RADII * limits.radius();
                for (double way = 0; way <= most; way += STRAIGHT_STEP) {
                    while (pose.z() < way) {
                        pose = CurveStep.next(pose, pace, 0, limits, false);
                        ticks++;
                    }
                    Feasible now = curve(pose, ticks, ahead, beside, limits, pace);
                    if (now != null) {
                        soonest = Math.min(soonest, now.ticks);
                        leastTurn = Math.min(leastTurn, now.turnDegrees);
                    }
                }
            }
            return soonest == Integer.MAX_VALUE ? null : new Feasible(soonest, leastTurn);
        }

        private static @Nullable Feasible curve(
                CurveStep.Pose from,
                int ticksBefore,
                double ahead,
                double beside,
                CurveStep.Limits limits,
                double pace) {
            CurveStep.Curve curve =
                    CurveStep.curveTo(from, -beside, ahead, Double.NaN, pace, 0, limits, false);
            if (curve == null) {
                return null;
            }
            int ticks = CurveStep.arrivalTicks(curve, limits);
            CurveStep.Pose pose = from;
            double turned = 0;
            for (int i = 0; i < ticks; i++) {
                CurveStep.Pose next = CurveStep.along(curve, pose, limits);
                turned += Math.abs(next.yaw() - pose.yaw());
                pose = next;
            }
            return new Feasible(ticksBefore + ticks, turned * DEGREES_OF_RADIAN);
        }
    }
}
