package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LevelBodies.Body;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

import java.util.List;

/**
 * Spacing between animals that have a herd, of one herd or of two: the single switch for exceptions
 * ({@link #applies}), the distances ({@link #personalSpace}, {@link #hardMinimum}, {@link #herdRadius}), the
 * trunk of a body as a capsule ({@link Trunk}, {@link #trunkGap}) with the pure tests behind the masks and the
 * guard ({@link #wouldCrowd}, {@link #stepCrowds}), who yields ({@link #yields}), how far a walker follows a
 * body ahead ({@link #freeBehind}), and the step directions out of a stack ({@link #away}, used to unstack) and
 * out of the leader's line ({@link #sideStep}).
 * <p>
 * The hard minimum is the gap between two trunks: {@link #GAP}, or {@link #RESTING_GAP} and {@link #TIGHT_GAP}.
 * A trunk is a capsule from the chest to the hip, as wide as the torso and the legs. So two Gallimimus side by
 * side stay 1.8 blocks apart from middle to middle, and one behind the other 2.63. Neck, head and tail are not
 * in the rule.
 */
public final class HerdSpacing {

    /** Gap between bodies, in blocks, that herd members keep. */
    static final double GAP = 1.0D;

    /** Gap kept to a resting body instead of {@link #GAP} (lead decision 4: resting members may be closer; tune). */
    static final double RESTING_GAP = 0.5D;

    /**
     * Gap kept instead of {@link #GAP} where either body stands in tight ground ({@link #tightGround}): the
     * hard minimum side by side is then the body width plus this, 1.3 for Gallimimus (lead decision, playtest 2
     * fix P8b). With the personal space (1.8) a standing member could not be passed in any corridor narrower than
     * 2.6 blocks (against a wall) to 4.4 (in the middle); at 1.3 those are 2.1 and 3.4. The same value as
     * {@link #RESTING_GAP} today, tuned on its own.
     */
    static final double TIGHT_GAP = 0.5D;

    /**
     * Hysteresis of the tight-ground measure: once tight, a body stays tight until its side room is this much
     * past {@link #tightThreshold} (one side-room step, so one more probe), so a member walking along a
     * corridor's uneven wall does not flip its minimum every refresh.
     */
    static final double TIGHT_HYSTERESIS = BodyFit.SIDE_ROOM_STEP;

    /**
     * How far over the least gap an animal keeps from one of another herd, in blocks. Two herds that pass each
     * other come exactly to the least gap, and there a small push already brings the two too near.
     */
    static final double OTHER_HERD_MARGIN = 0.05D;

    /** The angle between two poses that the look at a turn tests, in degrees. */
    private static final double TURN_POSE_DEGREES = 10D;

    /**
     * From this angle on a turn counts as a half turn, in degrees. It has no short side: rounding decides which way
     * the body goes, so the look at the turn tests both.
     */
    private static final double HALF_TURN_DEGREES = 179D;

    /** Two distances nearer to each other than this are the same, in blocks. */
    private static final double SAME_DISTANCE = 1.0E-9D;

    /**
     * How far a search for bodies looks beside its box, in blocks. Vanilla finds an animal by its hitbox, and the body
     * of an adult Gallimimus stands 0.2 blocks beside that on each side.
     */
    static final double BODY_BESIDE_HITBOX = 0.5D;

    private HerdSpacing() {
    }

    /**
     * Whether spacing is on for this animal. Off for animals without a group and while fighting.
     * Add later exceptions here (mating, playing, ...), so every part of the spacing obeys them.
     */
    public static boolean applies(Dinosaur dinosaur) {
        return GroupManager.groupOf(dinosaur) != null && !BrainUtil.hasMemory(dinosaur, MemoryModuleType.ATTACK_TARGET);
    }

    /** Centre-to-centre distance two bodies keep: half of each width plus the gap. */
    static double personalSpace(double width, double otherWidth) {
        return (width + otherWidth) / 2D + GAP;
    }

    /**
     * Centre-to-centre distance of two bodies side by side that no member enters by its own movement (lead
     * decision 4): half of each width plus the {@link #leastGap}. For the readers that measure beside a line and
     * have no second body: the side step out of a line and the room to pass a standing body
     * ({@code FollowFormation.roomBeside}). Two bodies are compared by their trunks ({@link #trunkGap}).
     */
    static double hardMinimum(double width, double otherWidth, boolean eitherResting, boolean eitherTight) {
        return (width + otherWidth) / 2D + leastGap(eitherResting, eitherTight);
    }

    /**
     * The least gap between two trunks: {@link #GAP} while both move or stand in the open, a smaller one when
     * either body rests ({@link #RESTING_GAP}) or stands in tight ground ({@link #TIGHT_GAP}, playtest 2 fix
     * P8b); both: the smaller of the two.
     */
    static double leastGap(boolean eitherResting, boolean eitherTight) {
        double gap = GAP;
        if (eitherResting) {
            gap = Math.min(gap, RESTING_GAP);
        }
        if (eitherTight) {
            gap = Math.min(gap, TIGHT_GAP);
        }
        return gap;
    }

    /** {@link #leastGap(boolean, boolean)} of two bodies. */
    static double leastGap(Body a, Body b) {
        return leastGap(a.resting() || b.resting(), a.tight() || b.tight());
    }

    /**
     * The gap that an animal keeps from another one by its own movement: the {@link #leastGap}, and {@link
     * #OTHER_HERD_MARGIN} more from an animal of another herd. An animal is too near only under the least gap.
     */
    static double gapToKeep(Body self, Body other) {
        return leastGap(self, other) + (self.herd() == other.herd() ? 0D : OTHER_HERD_MARGIN);
    }

    /**
     * How far the middle of an animal lies from the line of a walker when its trunk is off that line in every
     * direction. Its half width is not enough: a long animal that stepped aside and stands askew still holds the
     * walker with its chest or its hip. A body that is wider than long counts with its half width, as in
     * {@link Trunk#of}.
     *
     * @param isTight whether one of the two stands in tight ground
     */
    static double clearOfLine(Body walker, Body asked, boolean isTight) {
        double longest = longestReach(asked);
        double gap = leastGap(false, isTight) + (walker.herd() == asked.herd() ? 0D : OTHER_HERD_MARGIN);
        return walker.reach(walker.spine().halfWidth()) + longest + gap;
    }

    /**
     * How far apart the middles of two animals lie when neither of them can reach the other by a turn on its place.
     * A walker whose turn is held ({@link LevelBodies#turnBlocker}) needs so much: its chest swings farther out than
     * its half width.
     */
    static double clearOfTurn(Body walker, Body asked) {
        return longestReach(walker) + longestReach(asked);
    }

    /** How far the trunk of a body reaches from its middle at most, in blocks. */
    private static double longestReach(Body body) {
        BodySpine spine = body.spine();
        return body.reach(Math.max(spine.halfWidth(), Math.max(spine.chestReach(), spine.hipReach())));
    }

    /**
     * Returns how much room is left between the trunks of two animals where they stand now, over the gap that the
     * two must keep, in blocks: below 0 they are under the hard minimum. It reads the animals and not the
     * snapshot, which is one move old after a tick. Public for GameTests.
     */
    public static double spareGapOf(Dinosaur a, Dinosaur b) {
        Body bodyA = LevelBodies.bodyOf(a, GroupManager.groupOf(a));
        Body bodyB = LevelBodies.bodyOf(b, GroupManager.groupOf(b));
        return trunkGap(bodyA, bodyB) - leastGap(bodyA, bodyB);
    }

    /** {@link #trunkGap(Body, Body)} of two animals where they stand now. Public for GameTests. */
    public static double trunkGapOf(Dinosaur a, Dinosaur b) {
        return trunkGap(
                LevelBodies.bodyOf(a, GroupManager.groupOf(a)),
                LevelBodies.bodyOf(b, GroupManager.groupOf(b)));
    }

    /**
     * Returns the gap between the trunks of two bodies, in blocks; below 0 they overlap. Seen from above: it does
     * not count that one may stand above the other ({@link #meetInHeight}).
     */
    public static double trunkGap(Body a, Body b) {
        return Trunk.of(a).gapTo(Trunk.of(b));
    }

    /**
     * Returns how far the chest of a follower is behind the tail tip of the body ahead, along the way that the
     * follower faces, in blocks; below 0 it is past the tip.
     */
    public static double chestBehindTail(Body follower, Body ahead) {
        return chestBehindTail(follower, ahead, Trunk.of(follower), Trunk.of(ahead));
    }

    private static double chestBehindTail(Body follower, Body ahead, Trunk own, Trunk other) {
        double along = (other.x() - own.x()) * own.dirX() + (other.z() - own.z()) * own.dirZ();
        double tail = ahead.reach(ahead.spine().tailReach())
                * (other.dirX() * own.dirX() + other.dirZ() * own.dirZ());
        return along - tail - follower.reach(follower.spine().chestReach());
    }

    /**
     * Whether two bodies stand so that their trunks are at one height somewhere: not one on a cliff and one in the
     * cave under it. A body that stands wholly above or below another one is not in its way.
     */
    static boolean meetInHeight(Body a, Body b) {
        return a.y() < b.y() + b.reach(top(b)) && b.y() < a.y() + a.reach(top(a));
    }

    private static double top(Body body) {
        BodySpine spine = body.spine();
        return Math.max(spine.front().top(), spine.rear().top());
    }

    /**
     * Who goes first. In one herd the rank decides: the leader, then the travel order, then the lower id. Between
     * two herds the lighter body yields, and of two equal ones the one with the higher entity id.
     *
     * @return {@code true} if {@code walker} yields to {@code other}
     */
    static boolean yields(Body walker, Body other) {
        if (walker.herd() == other.herd()) {
            int rank = walker.herd().rank(walker.id());
            int otherRank = other.herd().rank(other.id());
            return rank != otherRank ? rank > otherRank : walker.id().compareTo(other.id()) > 0;
        }
        int byMass = Double.compare(walker.massKg(), other.massKg());
        return byMass != 0 ? byMass < 0 : walker.entityId() > other.entityId();
    }

    /**
     * The step between two animals in tight ground, as the travel slots have it ({@link TravelOrder#tightPitch}): 2.8
     * for two adult Gallimimus.
     */
    private static double tightPitch(Body follower, Body ahead) {
        double beside = personalSpace(
                2D * follower.reach(follower.spine().halfWidth()), 2D * ahead.reach(ahead.spine().halfWidth()));
        return Math.max(TravelOrder.tightSpacing(beside), trunksInLine(follower, ahead) + TravelOrder.TRUNK_MARGIN);
    }

    /** From middle to middle of two bodies in a line whose trunks touch. */
    private static double trunksInLine(Body follower, Body ahead) {
        return follower.reach(follower.spine().chestReach()) + ahead.reach(ahead.spine().hipReach());
    }

    /**
     * How far a walker goes on before it is as near to a body ahead as it may be
     * ({@link ContextSteering#MATCH_SETTLE_FREE} is left there). In open ground that place is the chest rule: the
     * chest at the tail tip ahead. With the tight pitch it is that pitch, measured from the trunk ahead, so tails
     * do not hold a closed-up file apart. The place is the walker's own slot in both cases, so the slow-down never
     * makes a row fall back.
     *
     * @param own       the walker's trunk, turned to the way that it goes
     * @param other     the trunk of {@code ahead}
     * @param laidPitch the step to the row ahead in the walker's travel slot; NaN for a walker with no slot, and for
     *                  a body of another herd
     * @return in blocks; infinite if the body ahead is behind the walker or beside its way
     */
    static double freeBehind(Body walker, Body ahead, Trunk own, Trunk other, double laidPitch) {
        double least = gapToKeep(walker, ahead);
        double free = own.freeAhead(other, least);
        if (free == Double.POSITIVE_INFINITY) {
            return free;
        }
        double chestRule = walker.reach(walker.spine().chestReach()) + ahead.reach(ahead.spine().tailReach());
        boolean tight = Double.isNaN(laidPitch)
                ? walker.tight() || ahead.tight() : laidPitch < chestRule - SAME_DISTANCE;
        double tightPitch = tightPitch(walker, ahead);
        double settle = tight ? tightPitch : Math.max(chestRule, tightPitch);
        if (laidPitch < settle) {
            settle = laidPitch;
        }
        // In a line the hard minimum is this far from middle to middle. The slot can lie less than the settle
        // distance past it, and there the walker must not be slowed.
        double inLine = trunksInLine(walker, ahead) + least;
        free += Math.max(0D, ContextSteering.MATCH_SETTLE_FREE - (settle - inLine));
        return tight
                ? free
                : Math.min(free, chestBehindTail(walker, ahead, own, other) + ContextSteering.MATCH_SETTLE_FREE);
    }

    /**
     * The graze spacing for the animal's own body: {@code HerdArea.grazeSpacing} of its
     * {@link #personalSpace}, as {@code FollowFormation.graze} computes it: 3.8 for an adult Gallimimus,
     * 0.8 blocks wide. Public for GameTests.
     */
    public static double grazeSpacingOf(Dinosaur dinosaur) {
        double width = dinosaur.spacingWidth();
        return HerdArea.grazeSpacing(personalSpace(width, width));
    }

    /** Whether the animal's move control last measured tight ground under it ({@link HerdMoveControl#tightGround}); open without one. */
    static boolean tightGroundOf(Dinosaur dinosaur) {
        return dinosaur.getMoveControl() instanceof HerdMoveControl control && control.tightGround();
    }

    /**
     * Side room below which a member's ground is tight: the open hard minimum side by side plus the box width
     * (2.6 for Gallimimus: 1.8 + 0.8). A passer needs the open minimum of room beside a standing body on
     * one side; a box width on top of it is the slack that makes the place open ground, where the personal
     * space is kept. Side room comes in half-block steps ({@code BodyFit.sideRoom}), so 3.0 is the least
     * that counts as open for Gallimimus.
     */
    static double tightThreshold(double width, double boxWidth) {
        return personalSpace(width, width) + boxWidth;
    }

    /** The side room a body needs to count as open: {@code threshold}, plus {@link #TIGHT_HYSTERESIS} while it is tight. */
    static double tightLimit(double threshold, boolean wasTight) {
        return wasTight ? threshold + TIGHT_HYSTERESIS : threshold;
    }

    /**
     * Whether the ground at a body is tight (lead decision, playtest 2 fix P8b): neither side across its
     * heading has {@link #tightLimit} ({@code threshold}, one step more while it was tight) of room for its
     * own clearance box.
     */
    static boolean tightGround(float roomOneSide, float roomOtherSide, double threshold, boolean wasTight) {
        return Math.max(roomOneSide, roomOtherSide) < tightLimit(threshold, wasTight);
    }

    /**
     * Whether a side step should cross the walker's line to the other side (the side with room, playtest 2
     * fix P8b). The member stands {@code lateral} beside the line on its own side: staying ends at most
     * {@code lateral + ownRoom} from the line, crossing at most {@code otherRoom - lateral}. It crosses only
     * when its own side falls short of the {@code needed} room (how far it must get to be clear) and crossing
     * ends clearer of the line than staying; so a member next to a wall with a little room beyond the line
     * stays, instead of walking back toward the walker (fix round 1).
     */
    static boolean crossesLine(float ownRoom, float otherRoom, double lateral, double needed) {
        return ownRoom < needed && otherRoom - lateral > ownRoom + lateral;
    }

    /**
     * How far a side step on the member's own side aims (fix P12c, cliff cause 6): the {@code needed} distance,
     * but no farther than the {@code ownRoom} measured there ({@code BodyFit.sideRoom}: it ends at a wall or at
     * a rim), plus {@code arrived} because steering stops that short of its target. Before P12c the target lay
     * past the room, and steering pressed the body into the rim until the step timed out.
     */
    static double ownSideReach(double needed, float ownRoom, double arrived) {
        return Math.min(needed, ownRoom) + arrived;
    }

    /**
     * Whether a walker held by a standing member asks it to make way ({@code HerdMoveControl.makeWay}, fix
     * round 1): never the herd leader while it goes first ({@link #leaderGoesFirst}); never a walking blocker (it is making way already); a blocker that is not trying to move
     * (arrived, resting, eating, stopped by blocks: {@link HerdMoveControl#wantsToMove} false) whatever the
     * ranks; between two members that both want to move, only the one that outranks the other. A blocker
     * that does not want to move is never itself held, so it never asks back: no ping-pong.
     */
    static boolean asksToMakeWay(boolean leaderGoesFirst, boolean blockerWalking, boolean blockerWantsToMove, boolean walkerOutranksBlocker) {
        return !leaderGoesFirst && !blockerWalking && (walkerOutranksBlocker || !blockerWantsToMove);
    }

    /**
     * Whether a leader that stands in the way of a member of its herd is not asked to step aside (spec "Who yields:
     * leader first"): on a journey, on a walk of its own, and for a member that is only steered, which goes round
     * it. A member on a path of its own, to water or to food, cannot go round. It stood behind its grazing leader
     * for 13 seconds and more.
     *
     * @param leaderWantsToMove whether the leader has a way of its own now
     * @param walkerHasPath whether the member walks a path
     */
    static boolean leaderGoesFirst(HerdState state, boolean leaderWantsToMove, boolean walkerHasPath) {
        return state != HerdState.GRAZE || leaderWantsToMove || !walkerHasPath;
    }

    /** The herd area radius for a member of this herd. Public for GameTests. */
    public static double herdRadius(DinoGroup group, Dinosaur member) {
        return group.radius(personalSpace(member.spacingWidth(), member.spacingWidth()), member.spacingWidth());
    }

    /**
     * Would a trunk that moves (vx, vz) per tick come nearer than {@code gap} to another one that moves
     * (otherVx, otherVz), within {@code ticks}? It uses the closest approach of the straight-line motions. A move
     * that never brings the two closer than they are now does not count, so a member that is already too close can
     * always step away.
     *
     * @param own the trunk of the walker, turned to the way that it would go
     */
    static boolean wouldCrowd(Trunk own, double vx, double vz, Trunk other, double otherVx, double otherVz,
                              double gap, int ticks) {
        double moveX = (vx - otherVx) * ticks;
        double moveZ = (vz - otherVz) * ticks;
        if (own.crosses(other)) {
            return own.headsInto(other, moveX, moveZ);
        }
        double closest = own.closestGapTo(other, moveX, moveZ);
        return closest < gap && closest < own.gapTo(other) - SAME_DISTANCE;
    }

    /**
     * The guard's member test: does a trunk that goes on by (stepX, stepZ) come nearer than {@code gap} to the
     * other one, and nearer than it is now? The step is the walker's own, less the way that the other one goes in
     * the same time.
     */
    static boolean stepCrowds(Trunk own, double stepX, double stepZ, Trunk other, double gap) {
        if (own.crosses(other)) {
            return own.headsInto(other, stepX, stepZ);
        }
        double ahead = own.movedBy(stepX, stepZ).gapTo(other);
        return ahead < gap && ahead < own.gapTo(other) - SAME_DISTANCE;
    }

    /**
     * Whether a trunk comes nearer than {@code gap} to the other one, and nearer than it is now, while it turns on
     * its place. A turn away from the other one stays open, also for a trunk that is too near already.
     *
     * @param turned the same trunk after the turn
     */
    static boolean turnCrowds(Trunk standing, Trunk turned, Trunk other, double gap) {
        double nearest = standing.closestGapOnTurn(turned, other);
        return nearest < gap && nearest < standing.gapTo(other) - SAME_DISTANCE;
    }

    /**
     * Can a walker pass a standing body where it stands? Only where the body's own clearance box can stand
     * {@code hardMinimum} beside it on at least one side ({@code BodyFit.sideRoom} on each side, in half-block
     * steps): a passer's centre must be that far from the standing body. A spotless member in a place with
     * less room does not stand there (playtest 2 fix P8a, traffic cause R2). The caller passes the tight
     * minimum: a place that is not open ground ({@link #tightGround}) is tight, and an open one is passable.
     */
    static boolean roomToPass(float roomOneSide, float roomOtherSide, double hardMinimum) {
        return Math.max(roomOneSide, roomOtherSide) >= hardMinimum;
    }

    /**
     * Whether a walker needs no more room beside an animal that stepped out of its way: its hip is past the other
     * trunk, or it faces more than 90 degrees off that way. One that wants to go nowhere now has not passed: between
     * two walks along one way there are ticks with no walk.
     *
     * @param dirX the unit direction of the way of the walker
     * @param dirZ the unit direction of the way of the walker
     */
    static boolean hasPassed(Body walker, Body aside, double dirX, double dirZ) {
        if (!ContextSteering.facesDirection(walker.yaw(), dirX, dirZ, 90D)) {
            return true;
        }
        double hip = -Trunk.of(walker).farthestAlong(-dirX, -dirZ);
        return hip > Trunk.of(aside).farthestAlong(dirX, dirZ);
    }

    /**
     * The trunk of a body seen from above: a capsule from the chest to the hip, as wide as the torso and the legs.
     * Its axis is a line along the heading; its round ends reach to the chest and to the hip. A body that is
     * wider than long is a circle.
     *
     * @param x      the middle of the body
     * @param z      the middle of the body
     * @param dirX   the unit direction of the heading
     * @param dirZ   the unit direction of the heading
     * @param front  how far the axis goes ahead of the middle, 0 or more
     * @param back   how far the axis goes behind the middle, 0 or more
     * @param radius half the width
     */
    record Trunk(double x, double z, double dirX, double dirZ, double front, double back, double radius) {

        /** The trunk of a body as it stands. */
        static Trunk of(Body body) {
            BodySpine spine = body.spine();
            double radius = body.reach(spine.halfWidth());
            double yaw = Math.toRadians(body.yaw());
            return new Trunk(body.x(), body.z(), -Math.sin(yaw), Math.cos(yaw),
                    Math.max(0D, body.reach(spine.chestReach()) - radius),
                    Math.max(0D, body.reach(spine.hipReach()) - radius), radius);
        }

        /** How far this trunk reaches along a unit direction, as a coordinate on that line. */
        double farthestAlong(double alongX, double alongZ) {
            double facing = this.dirX * alongX + this.dirZ * alongZ;
            double end = Math.max(this.front * facing, -this.back * facing);
            return this.x * alongX + this.z * alongZ + end + this.radius;
        }

        /** This trunk, turned on its place to a unit direction. */
        Trunk facing(double toX, double toZ) {
            return new Trunk(this.x, this.z, toX, toZ, this.front, this.back, this.radius);
        }

        Trunk movedBy(double dx, double dz) {
            return new Trunk(this.x + dx, this.z + dz, this.dirX, this.dirZ, this.front, this.back, this.radius);
        }

        private double chestX() {
            return this.x + this.dirX * this.front;
        }

        private double chestZ() {
            return this.z + this.dirZ * this.front;
        }

        private double hipX() {
            return this.x - this.dirX * this.back;
        }

        private double hipZ() {
            return this.z - this.dirZ * this.back;
        }

        /** The distance between the two axes; 0 where they cross. */
        private double axisDistance(Trunk other) {
            return between(chestX(), chestZ(), hipX(), hipZ(),
                    other.chestX(), other.chestZ(), other.hipX(), other.hipZ());
        }

        /** The gap to another trunk; below 0 the two overlap. */
        double gapTo(Trunk other) {
            return axisDistance(other) - this.radius - other.radius;
        }

        /** Whether the axes of the two trunks meet: the deepest overlap, where the gap tells no direction any more. */
        boolean crosses(Trunk other) {
            return axisDistance(other) < SAME_DISTANCE;
        }

        /** Whether a move brings the middles of two trunks closer. */
        boolean headsInto(Trunk other, double moveX, double moveZ) {
            return (other.x - this.x) * moveX + (other.z - this.z) * moveZ > SAME_DISTANCE;
        }

        /**
         * The least gap to another trunk on a straight move by (moveX, moveZ), the start included. The two do not
         * cross at the start, so an end of one of them is the first to come near: each of the four ends draws a
         * line, and the nearest of these lines counts.
         */
        double closestGapTo(Trunk other, double moveX, double moveZ) {
            double own = Math.min(
                    between(chestX(), chestZ(), chestX() + moveX, chestZ() + moveZ,
                            other.chestX(), other.chestZ(), other.hipX(), other.hipZ()),
                    between(hipX(), hipZ(), hipX() + moveX, hipZ() + moveZ,
                            other.chestX(), other.chestZ(), other.hipX(), other.hipZ()));
            double others = Math.min(
                    between(other.chestX(), other.chestZ(), other.chestX() - moveX, other.chestZ() - moveZ,
                            chestX(), chestZ(), hipX(), hipZ()),
                    between(other.hipX(), other.hipZ(), other.hipX() - moveX, other.hipZ() - moveZ,
                            chestX(), chestZ(), hipX(), hipZ()));
            return Math.min(own, others) - this.radius - other.radius;
        }

        /**
         * The least gap to another trunk while this one turns to {@code turned}, the start included. A body turns
         * the short way round. For a half turn both ways count ({@link #HALF_TURN_DEGREES}).
         */
        double closestGapOnTurn(Trunk turned, Trunk other) {
            double nearest = Math.min(gapTo(other), turned.gapTo(other));
            double reach = Math.max(this.front, this.back) + this.radius;
            double otherReach = Math.max(other.front, other.back) + other.radius;
            double farthest = reach + otherReach + GAP + OTHER_HERD_MARGIN;
            if (Mth.lengthSquared(other.x - this.x, other.z - this.z) > farthest * farthest) {
                return nearest;
            }
            double from = Math.toDegrees(Math.atan2(-this.dirX, this.dirZ));
            double turn = Mth.wrapDegrees(Math.toDegrees(Math.atan2(-turned.dirX, turned.dirZ)) - from);
            nearest = Math.min(nearest, closestGapBetweenPoses(from, turn, other));
            if (Math.abs(turn) >= HALF_TURN_DEGREES) {
                double otherWay = turn - Math.copySign(360D, turn);
                nearest = Math.min(nearest, closestGapBetweenPoses(from, otherWay, other));
            }
            return nearest;
        }

        /** The least gap to another trunk in the poses between the start and the end of a turn, in degrees. */
        private double closestGapBetweenPoses(double from, double turn, Trunk other) {
            int poses = Mth.ceil(Math.abs(turn) / TURN_POSE_DEGREES);
            double nearest = Double.POSITIVE_INFINITY;
            for (int i = 1; i < poses; i++) {
                double yaw = Math.toRadians(from + turn * i / poses);
                nearest = Math.min(nearest, facing(-Math.sin(yaw), Math.cos(yaw)).gapTo(other));
            }
            return nearest;
        }

        /**
         * How far this trunk goes along its own heading before the gap to another one is {@code gap}: 0 if it is
         * nearer than that already and would come nearer still. Infinite if the other one is behind it or beside
         * its way.
         */
        double freeAhead(Trunk other, double gap) {
            double fromX = chestX();
            double fromZ = chestZ();
            double reach = this.radius + other.radius + gap;
            double nearest = nearestOnLine(fromX, fromZ, other.hipX(), other.hipZ(), other.chestX(), other.chestZ());
            double nearX = other.hipX() + (other.chestX() - other.hipX()) * nearest - fromX;
            double nearZ = other.hipZ() + (other.chestZ() - other.hipZ()) * nearest - fromZ;
            double nearSqr = nearX * nearX + nearZ * nearZ;
            if (nearSqr < reach * reach) {
                double closing = nearSqr < SAME_DISTANCE
                        ? (other.x - this.x) * this.dirX + (other.z - this.z) * this.dirZ
                        : nearX * this.dirX + nearZ * this.dirZ;
                return closing > SAME_DISTANCE ? 0D : Double.POSITIVE_INFINITY;
            }
            double free = Math.min(
                    wayToCircle(other.chestX() - fromX, other.chestZ() - fromZ, reach),
                    wayToCircle(other.hipX() - fromX, other.hipZ() - fromZ, reach));
            return Math.min(free, wayToSide(other, fromX, fromZ, reach));
        }

        /** Along the heading from the origin to a circle round (toX, toZ); infinite if the way misses it. */
        private double wayToCircle(double toX, double toZ, double circle) {
            double along = toX * this.dirX + toZ * this.dirZ;
            double besideSqr = toX * toX + toZ * toZ - along * along;
            if (along <= 0D || besideSqr >= circle * circle) {
                return Double.POSITIVE_INFINITY;
            }
            return Math.max(0D, along - Math.sqrt(circle * circle - besideSqr));
        }

        /** Along the heading to the long side of another trunk, {@code reach} from its axis; infinite if it misses. */
        private double wayToSide(Trunk other, double fromX, double fromZ, double reach) {
            // Across the other axis: how far beside it the way starts, and how fast it gets nearer.
            double beside = (fromX - other.x) * -other.dirZ + (fromZ - other.z) * other.dirX;
            double across = this.dirX * -other.dirZ + this.dirZ * other.dirX;
            double closing = beside > 0D ? -across : across;
            if (closing < SAME_DISTANCE || Math.abs(beside) < reach) {
                return Double.POSITIVE_INFINITY;
            }
            double way = (Math.abs(beside) - reach) / closing;
            double along = (fromX + this.dirX * way - other.x) * other.dirX
                    + (fromZ + this.dirZ * way - other.z) * other.dirZ;
            return along >= -other.back && along <= other.front ? way : Double.POSITIVE_INFINITY;
        }

        /** The offset from the nearest point of this axis to the nearest point of the other one, for {@link #away}. */
        Neighbour neighbour(Trunk other, double gap) {
            double space = this.radius + other.radius + gap;
            if (crosses(other)) {
                return new Neighbour(other.x - this.x, other.z - this.z, space);
            }
            double best = Double.POSITIVE_INFINITY;
            double offsetX = 0D;
            double offsetZ = 0D;
            for (int end = 0; end < 4; end++) {
                boolean isOwnEnd = end < 2;
                Trunk ends = isOwnEnd ? this : other;
                Trunk axis = isOwnEnd ? other : this;
                double endX = end % 2 == 0 ? ends.chestX() : ends.hipX();
                double endZ = end % 2 == 0 ? ends.chestZ() : ends.hipZ();
                double on = nearestOnLine(endX, endZ, axis.hipX(), axis.hipZ(), axis.chestX(), axis.chestZ());
                double toX = axis.hipX() + (axis.chestX() - axis.hipX()) * on - endX;
                double toZ = axis.hipZ() + (axis.chestZ() - axis.hipZ()) * on - endZ;
                double lengthSqr = toX * toX + toZ * toZ;
                if (lengthSqr < best) {
                    best = lengthSqr;
                    offsetX = isOwnEnd ? toX : -toX;
                    offsetZ = isOwnEnd ? toZ : -toZ;
                }
            }
            return new Neighbour(offsetX, offsetZ, space);
        }

        /** The distance between the lines A to B and C to D; 0 where they cross. */
        private static double between(double ax, double az, double bx, double bz,
                                      double cx, double cz, double dx, double dz) {
            double fromC = side(cx, cz, dx, dz, ax, az);
            double toC = side(cx, cz, dx, dz, bx, bz);
            double fromA = side(ax, az, bx, bz, cx, cz);
            double toA = side(ax, az, bx, bz, dx, dz);
            if (fromC * toC < 0D && fromA * toA < 0D) {
                return 0D;
            }
            double nearest = Math.min(
                    Math.min(toLineSqr(ax, az, cx, cz, dx, dz), toLineSqr(bx, bz, cx, cz, dx, dz)),
                    Math.min(toLineSqr(cx, cz, ax, az, bx, bz), toLineSqr(dx, dz, ax, az, bx, bz)));
            return Math.sqrt(nearest);
        }

        /** On which side of the line from A to B a point lies: the sign of the turn. */
        private static double side(double ax, double az, double bx, double bz, double px, double pz) {
            return (bx - ax) * (pz - az) - (bz - az) * (px - ax);
        }

        private static double toLineSqr(double px, double pz, double ax, double az, double bx, double bz) {
            double on = nearestOnLine(px, pz, ax, az, bx, bz);
            double dx = ax + (bx - ax) * on - px;
            double dz = az + (bz - az) * on - pz;
            return dx * dx + dz * dz;
        }

        /** The part of the line from A to B, 0 to 1, that is nearest to a point. */
        private static double nearestOnLine(double px, double pz, double ax, double az, double bx, double bz) {
            double dx = bx - ax;
            double dz = bz - az;
            double lengthSqr = dx * dx + dz * dz;
            if (lengthSqr < SAME_DISTANCE * SAME_DISTANCE) {
                return 0D;
            }
            return Math.max(0D, Math.min(1D, ((px - ax) * dx + (pz - az) * dz) / lengthSqr));
        }
    }

    /**
     * One body near the walker: the offset from the walker to it (other minus self), from the nearest point of one
     * trunk's axis to that of the other, and the distance to keep between the two axes.
     */
    record Neighbour(double dx, double dz, double space) {
    }

    /**
     * The ways out of a crowd in the order in which an animal tries them: straight away, to one side, to the other
     * side, back, and then from the start again.
     *
     * @param away  the direction straight away from the neighbours ({@link #away})
     * @param tries how many ways it has tried
     */
    static Vec3 wayOut(Vec3 away, int tries) {
        return switch (tries % 4) {
            case 1 -> new Vec3(-away.z, 0D, away.x);
            case 2 -> new Vec3(away.z, 0D, -away.x);
            case 3 -> new Vec3(-away.x, 0D, -away.z);
            default -> away;
        };
    }

    /**
     * Unit direction straight away from crowding neighbours, closer ones counting more. If they cancel
     * out (crowded evenly on two sides), a sideways step from the first one. If the first neighbour sits
     * on the same spot, a fixed step along +x. Empty list: {@link Vec3#ZERO}.
     */
    static Vec3 away(List<Neighbour> neighbours) {
        if (neighbours.isEmpty()) {
            return Vec3.ZERO;
        }
        double x = 0D;
        double z = 0D;
        for (Neighbour neighbour : neighbours) {
            double distance = Math.sqrt(neighbour.dx() * neighbour.dx() + neighbour.dz() * neighbour.dz());
            if (distance < 1.0E-6D || distance >= neighbour.space()) {
                continue;
            }
            double closeness = (neighbour.space() - distance) / neighbour.space();
            x -= neighbour.dx() / distance * closeness;
            z -= neighbour.dz() / distance * closeness;
        }
        double length = Math.sqrt(x * x + z * z);
        if (length > 1.0E-6D) {
            return new Vec3(x / length, 0D, z / length);
        }
        Neighbour first = neighbours.get(0);
        double firstLength = Math.sqrt(first.dx() * first.dx() + first.dz() * first.dz());
        if (firstLength < 1.0E-6D) {
            // Neighbour on the same spot: a fixed step along +x.
            return new Vec3(1D, 0D, 0D);
        }
        return new Vec3(-first.dz() / firstLength, 0D, first.dx() / firstLength);
    }

    /**
     * Spec "Leader blocked": the unit direction a member standing in the leader's way steps, perpendicular to
     * the leader's heading and on the member's own side of the leader's line, never along the heading. A
     * member exactly on the line steps toward {@code (-headingZ, headingX)}.
     *
     * @param memberDx member x minus leader x
     * @param memberDz member z minus leader z
     */
    static Vec3 sideStep(double headingX, double headingZ, double memberDx, double memberDz) {
        double length = Math.sqrt(headingX * headingX + headingZ * headingZ);
        if (length < 1.0E-9D) {
            return new Vec3(1D, 0D, 0D);
        }
        double sideX = -headingZ / length;
        double sideZ = headingX / length;
        return memberDx * sideX + memberDz * sideZ < 0D ? new Vec3(-sideX, 0D, -sideZ) : new Vec3(sideX, 0D, sideZ);
    }
}
