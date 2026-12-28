package net.dumbcode.projectnublar.incubator.rule;

import static net.dumbcode.projectnublar.incubator.rule.ArmGeometry.AXIS_X;
import static net.dumbcode.projectnublar.incubator.rule.ArmGeometry.AXIS_Z;
import static net.dumbcode.projectnublar.incubator.rule.ArmGeometry.CARRY_Y;

/**
 * The pose of the arm as a function of one event and the game time. The claw moves on straight
 * lines at an even speed. It goes over the eggs at the carry height and turns its fingers upright
 * only on the way down to an egg.
 *
 * <p>The first turn of a chain waits for the lid, turns the folded arm to the egg, settles and
 * reaches out. Each next turn lifts the claw and goes straight across. Both go down, close the
 * claw, swing the egg to its new direction while it spins about its long axis, and let go. A return
 * lifts the claw, folds the arm, turns it back and settles.
 */
public final class ArmTimeline {
    /** The ticks in which the arm waits for the lid. */
    public static final int LID = 20;

    /** The ticks in which the folded arm turns about its upright axis. */
    public static final int YAW = 20;

    /** The ticks of the shake after that turn. */
    public static final int SETTLE = 15;

    /** The ticks of a straight move to, between or back from the eggs. */
    public static final int REACH = 20;

    /** The ticks of the way down to an egg. */
    public static final int DOWN = 10;

    /** The ticks in which the claw closes on an egg. */
    public static final int GRIP = 10;

    /** The ticks in which the claw turns an egg. */
    public static final int SPIN = 50;

    /** The ticks in which the claw opens again. */
    public static final int RELEASE = 10;

    /** The ticks of the way up from an egg. */
    public static final int LIFT = 10;

    /** The ticks of the first turn of a chain. */
    public static final int FIRST_TURN_TICKS = 155;

    /** The ticks of each next turn of a chain. */
    public static final int CHAIN_TURN_TICKS = 110;

    /** The ticks of a return to rest. */
    public static final int RETURN_TICKS = 65;

    /** The ticks of a return in which the lid stays up: until the arm is beside it again. */
    public static final int LID_HOLD_TICKS = 50;

    /** The ticks from the start of a return to the next search for an egg that is due. */
    public static final int SEARCH_AFTER_RETURN_TICKS = 75;

    /** The opening of each finger beside an egg, in degrees. A guess, above every grip angle. */
    public static final float CLAW_OPEN = 40.0F;

    /** The ticks before the way down, in the first and in each next turn of a chain. */
    private static final int FIRST_DOWN = LID + YAW + SETTLE + REACH;

    private static final int CHAIN_DOWN = LIFT + REACH;

    private static final double FULL_TURN = 360;
    private static final double QUARTER_TURN = 90;

    /** How fast an egg settles after a turn that ended early. */
    private static final double DEGREES_PER_TICK = 180.0 / SPIN;

    /** The size of the settle shake in degrees, and the full swings in its time. */
    private static final double SETTLE_DEGREES = 6;

    private static final int SETTLE_SWINGS = 4;

    private ArmTimeline() {
        throw new AssertionError("No instances");
    }

    /**
     * Sets the hand of this time and solves the arm for it. A time before the start counts as the
     * start. A time after the last tick holds the last pose.
     */
    public static void pose(ArmEvent event, long gameTime, float partialTick, ArmFrame out) {
        double ticks = elapsed(event, gameTime, partialTick);
        switch (event.kind()) {
            case REST -> out.set(HandPose.REST);
            case TURN -> turn(event, ticks, out);
            case RETURN -> goBack(event, ticks, out);
        }
        ArmSolver.solve(out);
    }

    /**
     * Returns the turn of the event's egg about its long axis in degrees. It turns with the claw,
     * and to the other side in each next turn of a chain.
     */
    public static float eggSpin(ArmEvent event, long gameTime, float partialTick) {
        if (event.kind() != ArmEvent.Kind.TURN) {
            return event.spinAtStart();
        }
        double turned = turned(event, gameTime, partialTick);
        return (float) mix(event.spinAtStart(), event.spinAtEnd(), turned);
    }

    /** Returns whether the claw of a turn has begun to move the egg. */
    public static boolean isEggTurned(ArmEvent event, long gameTime) {
        return turned(event, gameTime, 0) > 0;
    }

    /** Returns the hand that holds the egg of a turn in this tick, at a roll of 0. */
    static HandPose eggGrip(ArmEvent event, long gameTime) {
        double turned = turned(event, gameTime, 0);
        return event.turnTo() == null || turned == 0
                ? event.to()
                : ArmSolver.grip(ArmSolver.between(event.to(), event.turnTo(), turned));
    }

    /** Returns the share of its turn that the egg has behind it, from 0 to 1. */
    private static double turned(ArmEvent event, long gameTime, float partialTick) {
        return spun(elapsed(event, gameTime, partialTick) - downStart(event));
    }

    /** Returns the spin of a moved egg as it goes back to its own stored angle, the short way. */
    public static float returnSpin(ArmEvent event, float rest, long gameTime, float partialTick) {
        double distance = shortWay(event.spinAtStart() - rest);
        double travel = elapsed(event, gameTime, partialTick) * DEGREES_PER_TICK;
        return (float) (rest + Math.copySign(Math.max(0, Math.abs(distance) - travel), distance));
    }

    /** One part of a move of the arm. */
    public enum Phase {
        /** The arm waits for the lid. */
        LID,

        /** The folded arm turns to the side of the egg. */
        SWING,

        /** The arm shakes after it turned. */
        SETTLE,

        /** The claw goes to the place above the egg, from the folded arm or from the last egg. */
        REACH,

        /** The claw goes down to the egg. */
        DOWN,

        /** The claw closes on the egg. */
        GRIP,

        /** The claw turns the egg. */
        TURN,

        /** The claw opens again. */
        RELEASE,

        /** The claw goes up from the egg. */
        LIFT,

        /** The arm folds on its way back. */
        FOLD,

        /** The folded arm turns back to its place beside the lid. */
        SWING_BACK,

        /** The arm does not move. */
        OVER
    }

    /** The direction and height of one egg in a frame. Reuse one per egg on the render thread. */
    public static final class EggLean {
        private double side;
        private double tilt;
        private float baseY;

        /**
         * Sets the lean for this spot. In a turn to a new direction, and after a move, the old grip
         * gives the starting direction.
         */
        public void set(EggSpot spot, ArmEvent event, int place, long gameTime, float partialTick) {
            boolean swings = event.turnTo() != null && event.place() == place;
            boolean settles = event.movedEgg() && event.place() == place && !over(event, gameTime);
            EggSpot end = swings ? event.turnTo() : spot;
            side = Math.toRadians(ArmSolver.sideDegrees(end.dirX(), end.dirZ()));
            tilt = Math.toRadians(ArmSolver.tiltDegrees(end.dirX(), end.dirY(), end.dirZ()));
            if (swings || settles) {
                double yaw = ArmSolver.sideDifference(event.to(), end);
                double pitch = ArmSolver.tiltDifference(event.to(), end);
                double travel = elapsed(event, gameTime, partialTick) * DEGREES_PER_TICK;
                double done =
                        swings
                                ? turned(event, gameTime, partialTick)
                                : travel / Math.hypot(yaw, pitch);
                if (done < 1) {
                    double left = 1 - done;
                    side += Math.toRadians(yaw * left);
                    tilt += Math.toRadians(pitch * left);
                    // The tray height depends on tilt alone.
                    baseY =
                            ArmSolver.baseY(
                                    (float) Math.sin(tilt), (float) Math.cos(tilt), 0, end.shape());
                    return;
                }
            }
            baseY = ArmSolver.baseY(end);
        }

        /** Returns the side of the lean in the renderer's mirrored space, in radians. */
        public float sideRadians() {
            return (float) side;
        }

        /** Returns the angle from upright. */
        public float tiltRadians() {
            return (float) tilt;
        }

        /** Returns the height of the base centre in model pixels. */
        public float baseY() {
            return baseY;
        }
    }

    /** Returns whether all ticks of a turn or of a return are done. An arm at rest has none. */
    public static boolean over(ArmEvent event, long gameTime) {
        long ticks = gameTime - event.startGameTime();
        return switch (event.kind()) {
            case REST -> false;
            case TURN -> ticks >= (isFirst(event) ? FIRST_TURN_TICKS : CHAIN_TURN_TICKS);
            case RETURN -> ticks >= RETURN_TICKS;
        };
    }

    /**
     * Returns what the arm does in this tick. A time before the start counts as the start. An arm
     * at rest and a move whose ticks are all done are {@link Phase#OVER}.
     */
    public static Phase phaseAt(ArmEvent event, long gameTime) {
        if (event.kind() == ArmEvent.Kind.REST || over(event, gameTime)) {
            return Phase.OVER;
        }
        long ticks = gameTime - event.startGameTime();
        if (event.kind() == ArmEvent.Kind.RETURN) {
            return returnPhase(ticks);
        }
        long ticksFromDown = ticks - downStart(event);
        if (ticksFromDown >= 0) {
            return eggPhase(ticksFromDown);
        }
        if (isFirst(event)) {
            return firstPhase(ticks);
        }
        return ticks < LIFT ? Phase.LIFT : Phase.REACH;
    }

    private static Phase firstPhase(long ticks) {
        if (ticks < LID) {
            return Phase.LID;
        }
        if (ticks < LID + YAW) {
            return Phase.SWING;
        }
        return ticks < LID + YAW + SETTLE ? Phase.SETTLE : Phase.REACH;
    }

    private static Phase eggPhase(long ticksFromDown) {
        if (ticksFromDown < DOWN) {
            return Phase.DOWN;
        }
        if (ticksFromDown < DOWN + GRIP) {
            return Phase.GRIP;
        }
        return ticksFromDown < DOWN + GRIP + SPIN ? Phase.TURN : Phase.RELEASE;
    }

    private static Phase returnPhase(long ticks) {
        if (ticks < LIFT) {
            return Phase.LIFT;
        }
        if (ticks < LIFT + REACH) {
            return Phase.FOLD;
        }
        return ticks < LIFT + REACH + YAW ? Phase.SWING_BACK : Phase.SETTLE;
    }

    /** Returns whether the arm needs the lid up at this tick. */
    public static boolean wantsLid(ArmEvent event, long gameTime) {
        return switch (event.kind()) {
            case REST -> false;
            case TURN -> true;
            case RETURN -> gameTime - event.startGameTime() < LID_HOLD_TICKS;
        };
    }

    /**
     * Returns the shake of the arm after its turn, in degrees of yaw.
     *
     * @param i the share of the settle time, 0 to 1; the shake is over at 0.5
     */
    public static float settle(float i) {
        double size = SETTLE_DEGREES * Math.max(0.5 - i, 0);
        return (float) (size * Math.sin(2 * Math.PI * SETTLE_SWINGS * i));
    }

    private static void turn(ArmEvent event, double ticks, ArmFrame out) {
        int down = downStart(event);
        if (ticks >= down) {
            turnEgg(event, ticks - down, out);
        } else if (isFirst(event)) {
            reachOut(event, ticks, out);
        } else {
            goAcross(event, ticks, out);
        }
    }

    /** From the arm at rest to the place above the egg. The arm stands still under the lid. */
    private static void reachOut(ArmEvent event, double ticks, ArmFrame out) {
        HandPose from = event.from();
        HandPose to = event.to();
        double fromYaw = ArmSolver.yawDegrees(from.x(), from.z());
        double yaw = shortWay(ArmSolver.yawDegrees(to.x(), to.z()) - fromYaw);
        double shake = settle((float) share(ticks, LID + YAW, SETTLE));
        double reached = share(ticks, LID + YAW + SETTLE, REACH);

        out.set(from);
        turnAboutAxis(out, yaw * share(ticks, LID, YAW) + shake);
        moveToward(out, to, CARRY_Y, reached);
        out.claw = (float) mix(from.claw(), CLAW_OPEN, reached);
    }

    /** From the last egg of the chain up and over to the place above the next one. */
    private static void goAcross(ArmEvent event, double ticks, ArmFrame out) {
        HandPose from = event.from();
        double lifted = share(ticks, 0, LIFT);

        out.set(from);
        out.y = (float) liftedY(from, lifted);
        moveToward(out, event.to(), CARRY_Y, share(ticks, LIFT, REACH));
        out.roll = (float) mix(from.roll(), fullTurn(from.roll()), lifted);
        out.claw = (float) mix(from.claw(), CLAW_OPEN, lifted);
    }

    /** Down to the egg, the grip, the turn with the egg about its foot, and the release. */
    private static void turnEgg(ArmEvent event, double ticks, ArmFrame out) {
        HandPose to = event.to();
        double down = share(ticks, 0, DOWN);
        double closed = share(ticks, DOWN, GRIP) - share(ticks, DOWN + GRIP + SPIN, RELEASE);
        double turned = spun(ticks);
        double spin = (event.spinAtEnd() - event.spinAtStart()) * turned;
        double base = fullTurn(event.from().roll());

        out.set(to);
        if (event.turnTo() != null && turned > 0) {
            ArmSolver.setGripBetween(to, event.turnTo(), turned, out);
        }
        out.y = (float) mix(CARRY_Y, out.y, down);
        out.roll = (float) (base + ArmEvent.sense(event.chainStep()) * QUARTER_TURN * down + spin);
        out.claw = (float) mix(CLAW_OPEN, event.gripDegrees(), closed);
    }

    private static void goBack(ArmEvent event, double ticks, ArmFrame out) {
        HandPose from = event.from();
        double lifted = share(ticks, 0, LIFT);
        double folded = share(ticks, LIFT, REACH);
        double turnedBack = share(ticks, LIFT + REACH, YAW);
        double shake = settle((float) share(ticks, LIFT + REACH + YAW, SETTLE));
        double yaw = ArmSolver.yawDegrees(from.x(), from.z());

        // The folded arm keeps the yaw of the start until the claw is back at it.
        out.set(HandPose.REST);
        turnAboutAxis(out, yaw * (1 - turnedBack) + shake);
        moveToward(out, from, liftedY(from, lifted), 1 - folded);
        out.roll = (float) mix(from.roll(), fullTurn(from.roll()), lifted);
        out.claw = (float) mix(from.claw(), 0, folded);
    }

    private static boolean isFirst(ArmEvent event) {
        return event.chainStep() <= 1;
    }

    private static int downStart(ArmEvent event) {
        return isFirst(event) ? FIRST_DOWN : CHAIN_DOWN;
    }

    /** Returns the share of the egg's turn, for ticks from the start of the way down. */
    private static double spun(double ticksFromDown) {
        return share(ticksFromDown, DOWN + GRIP, SPIN);
    }

    /** Returns the height of a wrist on its way up. One above the carry height stays there. */
    private static double liftedY(HandPose from, double share) {
        return mix(from.y(), Math.max(from.y(), CARRY_Y), share);
    }

    /** Turns the wrist point and the direction of the hand about the upright axis of the arm. */
    private static void turnAboutAxis(ArmFrame frame, double degrees) {
        double cos = Math.cos(Math.toRadians(degrees));
        double sin = Math.sin(Math.toRadians(degrees));
        double outX = frame.x - AXIS_X;
        double outZ = frame.z - AXIS_Z;
        frame.x = (float) (AXIS_X + outX * cos - outZ * sin);
        frame.z = (float) (AXIS_Z + outX * sin + outZ * cos);

        double dirX = frame.dirX;
        frame.dirX = (float) (dirX * cos - frame.dirZ * sin);
        frame.dirZ = (float) (dirX * sin + frame.dirZ * cos);
    }

    /**
     * Moves the wrist in a straight line to the wrist of another hand, at the given height, and
     * turns the hand to that one. The yaw in which the hand points and its slope turn evenly, the
     * yaw the short way. The roll and the claw stay.
     *
     * <p>The two directions are not mixed as vectors. Between two eggs that lean opposite ways the
     * mixed direction goes through the vertical or close by it, and there the level side of the
     * claw snaps round.
     */
    private static void moveToward(ArmFrame frame, HandPose other, double otherY, double share) {
        double fromYaw = handYaw(frame.x, frame.z, frame.dirX, frame.dirZ);
        double turn = shortWay(handYaw(other.x(), other.z(), other.dirX(), other.dirZ()) - fromYaw);
        double yaw = Math.toRadians(fromYaw + turn * share);
        double fromSlope = Math.asin(Math.clamp(frame.dirY, -1.0, 1.0));
        double slope = mix(fromSlope, Math.asin(Math.clamp(other.dirY(), -1.0, 1.0)), share);
        double level = Math.cos(slope);
        frame.dirX = (float) (Math.sin(yaw) * level);
        frame.dirY = (float) Math.sin(slope);
        frame.dirZ = (float) (-Math.cos(yaw) * level);

        frame.x = (float) mix(frame.x, other.x(), share);
        frame.y = (float) mix(frame.y, otherY, share);
        frame.z = (float) mix(frame.z, other.z(), share);
    }

    /**
     * Returns the yaw in which a hand points, in degrees. One that points straight down has the yaw
     * of the arm, as in {@link ArmSolver#handAxes}.
     */
    private static double handYaw(double x, double z, double dirX, double dirZ) {
        return dirX * dirX + dirZ * dirZ < ArmSolver.UPRIGHT * ArmSolver.UPRIGHT
                ? ArmSolver.yawDegrees(x, z)
                : Math.toDegrees(Math.atan2(dirX, -dirZ));
    }

    private static double elapsed(ArmEvent event, long gameTime, float partialTick) {
        return Math.max(0.0, (gameTime - event.startGameTime()) + (double) partialTick);
    }

    private static double share(double ticks, int start, int length) {
        return Math.clamp((ticks - start) / length, 0.0, 1.0);
    }

    private static double mix(double from, double to, double share) {
        return from + (to - from) * share;
    }

    /** Returns the nearest number of whole turns in degrees. The fingers are level there. */
    private static double fullTurn(double degrees) {
        return FULL_TURN * Math.rint(degrees / FULL_TURN);
    }

    /** Returns the same turn as a value from -180 to 180. */
    static double shortWay(double degrees) {
        return degrees - fullTurn(degrees);
    }
}
