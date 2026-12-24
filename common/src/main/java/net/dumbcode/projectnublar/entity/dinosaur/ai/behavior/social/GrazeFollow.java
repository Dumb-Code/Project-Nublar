package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * How a follower grazes: it holds a reserved spot ({@link GrazeSchedule}), the roomiest of {@link
 * HerdArea#SPOT_CANDIDATES} candidates inside the herd area that is farther than the graze spacing
 * from every reserved spot and reachable in a straight line by its box. Without a spot it walks
 * into the area, and then stands only where a herd mate can pass ({@link #roomBeside}). One per
 * follower.
 */
final class GrazeFollow implements FollowFormation.Follower {
    /**
     * The old build's graze modifier: 0.050 blocks per tick (speed is quadratic in the modifier,
     * {@link GroundSpeed}). A member walks to its graze spot at this speed only inside the herd
     * area ({@link #spotWalkSpeed}).
     */
    static final double GRAZE_SPEED = 0.6D;

    /** A grazing follower within this distance of its spot stands. */
    static final double SPOT_TOLERANCE = 1.5D;

    /**
     * So many blocks of land round a graze spot tick. An animal comes to its spot on a curve, and
     * the widest one, that of a Brachiosaurus, has a radius of 3.1 blocks.
     */
    private static final int EDGE_ROOM = 4;

    /** Spec: two failed fallback paths in graze pick a new spot. */
    private static final int FAILED_FALLBACKS_BEFORE_REPICK = 2;

    /**
     * Spec: fallback range. Only spots this close are picked; a spot farther away (after a journey)
     * is dropped, and the member walks back inside the herd area before it picks again.
     */
    private static final double FALLBACK_RANGE = 24D;

    /**
     * A member without a spot standing outside the herd area walks in until it is this far inside
     * the edge.
     */
    private static final double EDGE_MARGIN = 1.0D;

    /** The ticks between two looks whether the spot still lies in the pen. */
    private static final int PEN_LOOK_TICKS = 20;

    private final FollowFormation.Headway headway = new FollowFormation.Headway();
    private final GrazeSchedule schedule = new GrazeSchedule();

    /**
     * The random of the animal for {@link GrazeSchedule}, bound once (a method reference per tick
     * would allocate).
     */
    private @Nullable DoubleSupplier chance;

    /**
     * Feet height of the reserved spot, NaN until this instance picked one. The group keeps a spot
     * across unload and reload but this instance is new then, so a held spot with no height is
     * treated as invalid.
     */
    private double spotY = Double.NaN;

    /** The herd area of the last tick. */
    private @Nullable Area area;

    /** Fallback paths asked toward the current spot since it was picked or last reached. */
    private int fallbacksForSpot;

    /**
     * Without a spot, inside the herd area: the member stands where it is, because a herd mate can
     * pass it there ({@link #roomBeside}) or because it could not get on toward the centre. Cleared
     * when it walks out of that state ({@link #retarget}, outside the area).
     */
    private boolean standHere;

    /**
     * Where a spot is looked for.
     *
     * @param centreX the middle of the area
     * @param centreZ the middle of the area
     * @param radius its radius, in blocks
     * @param spacing the least distance between two spots, in blocks
     */
    record Area(double centreX, double centreZ, double radius, double spacing) {
        boolean holds(double x, double z) {
            return HerdArea.inside(this.centreX, this.centreZ, this.radius, x, z);
        }
    }

    @Override
    public FollowFormation.Headway headway() {
        return this.headway;
    }

    @Override
    public void enter(Dinosaur animal, DinoGroup group, long now) {
        if (this.chance == null) {
            this.chance = animal.getRandom()::nextDouble;
        }
        this.retarget(now);
        this.schedule.enter(now, animal.getRandom().nextDouble());
    }

    @Override
    public void tick(
            ServerLevel level,
            Dinosaur animal,
            DinoGroup group,
            Dinosaur leader,
            HerdMoveControl control,
            long now) {
        if (!group.hasCentre()) {
            // No herd area yet (a leader change ended a journey): stand until the leader's tick
            // recentres.
            control.stopSteering();
            return;
        }
        Area area = this.areaOf(animal, group);
        this.dropFarSpot(animal, group, now);
        this.settleSpot(level, animal, group, leader, area, now);
        HerdArea.Point spot = group.spotOf(animal.getUUID());
        if (spot == null) {
            this.standWithoutSpot(level, animal, group, control, area, now);
        } else {
            this.walkToSpot(animal, group, leader, control, area, now);
        }
    }

    /**
     * The herd area as it is now; the same object while nothing in it changes. For a member in a
     * pen that does not hold the middle of the herd area it is that pen, as far as a spot may be
     * away: it can never get to the middle, so it would press against its fence.
     */
    private Area areaOf(Dinosaur animal, DinoGroup group) {
        double width = animal.spacingWidth();
        double personalSpace = HerdSpacing.personalSpace(width, width);
        boolean isCutOff = RoomRecords.isCutOff(animal);
        double centreX = isCutOff ? animal.getX() : group.centreX();
        double centreZ = isCutOff ? animal.getZ() : group.centreZ();
        double radius = isCutOff ? FALLBACK_RANGE : group.radius(personalSpace, width);
        double spacing = HerdArea.grazeSpacing(personalSpace);
        if (this.area == null
                || this.area.centreX() != centreX
                || this.area.centreZ() != centreZ
                || this.area.radius() != radius
                || this.area.spacing() != spacing) {
            this.area = new Area(centreX, centreZ, radius, spacing);
        }
        return this.area;
    }

    /**
     * Too far for a fallback path (a straggler after a journey): the spot is dropped. The member
     * then walks back inside the herd area, and the next pick takes only spots within range.
     */
    private void dropFarSpot(Dinosaur animal, DinoGroup group, long now) {
        HerdArea.Point spot = group.spotOf(animal.getUUID());
        if (spot != null
                && FollowFormation.horizontalDistance(animal, spot.x(), spot.z())
                        > FALLBACK_RANGE) {
            group.releaseSpot(animal.getUUID());
            this.schedule.noSpot(now);
            this.retarget(now);
        }
    }

    /**
     * Keeps, picks or gives up the spot, as {@link GrazeSchedule} decides. Every branch calls
     * spotTaken or noSpot (after releasing an invalid spot), so a pick is never retried every tick
     * (the caller contract of the schedule).
     */
    private void settleSpot(
            ServerLevel level,
            Dinosaur animal,
            DinoGroup group,
            Dinosaur leader,
            Area area,
            long now) {
        HerdArea.Point spot = group.spotOf(animal.getUUID());
        boolean valid =
                spot != null
                        && !Double.isNaN(this.spotY)
                        && area.holds(spot.x(), spot.z())
                        && ((now + animal.getId()) % PEN_LOOK_TICKS != 0
                                || isInPen(animal, spot, this.spotY));
        GrazeSchedule.Action action = this.schedule.decide(now, spot != null, valid, this.chance);
        if (action == GrazeSchedule.Action.HOLD) {
            return;
        }
        HerdArea.Point near = action == GrazeSchedule.Action.PICK_NEAR ? spot : null;
        Vec3 picked = pickSpot(level, animal, group, leader, area, near);
        if (picked != null) {
            group.reserveSpot(animal.getUUID(), picked.x, picked.z);
            this.spotY = picked.y;
            this.schedule.spotTaken(now, this.chance);
            this.retarget(now);
        } else if (action == GrazeSchedule.Action.PICK_NEAR) {
            this.schedule.spotTaken(now, this.chance);
        } else {
            group.releaseSpot(animal.getUUID());
            this.schedule.noSpot(now);
            this.retarget(now);
        }
    }

    /**
     * Whether a place lies in the pen of an animal, if it is in one, or in the pen of its herd when
     * it is outside of that. A spot can be older than the pen: a gap was closed, or the ground was
     * not measured yet. It asks for no measure: the next pick of a spot does.
     *
     * @param feetY the height of the feet at the place
     */
    private static boolean isInPen(Dinosaur animal, HerdArea.Point place, double feetY) {
        RoomRecord ground = RoomRecords.peek(animal);
        if (ground == null) {
            // homeOf would ask for a measure here, once per second for each member.
            return true;
        }
        RoomRecord home = RoomRecords.homeOf(animal);
        if (home != null) {
            return home.holds(place.x(), feetY, place.z());
        }
        return !ground.isPen() || ground.holds(place.x(), feetY, place.z());
    }

    /**
     * No spot: stand still and try again later (spec), but first walk into the herd area if outside
     * it (Review Focus 1), and into the pen of the herd if outside of that. The centre is where the
     * leader stood, so a fallback path can go there, at the centre's own ground height (playtest 2
     * fix P8a: the leader's height is elsewhere while it is dragged on a lead). At the catch-up
     * speed, as the old build regrouped: a straggler after a journey has 20 or more blocks to
     * cover, 0.20 blocks per tick against 0.05 at the graze speed.
     */
    private void standWithoutSpot(
            ServerLevel level,
            Dinosaur animal,
            DinoGroup group,
            HerdMoveControl control,
            Area area,
            long now) {
        double x = area.centreX();
        double z = area.centreZ();
        double measure = -FollowFormation.horizontalDistance(animal, x, z);
        if (RoomRecords.homeOf(animal) != null
                || !HerdArea.inside(
                        x, z, area.radius() - EDGE_MARGIN, animal.getX(), animal.getZ())) {
            this.standHere = false;
            control.steerTo(x, z, TravelOrder.CATCH_UP_SPEED);
            if (this.headway.wantsPath(animal, control, measure, now)) {
                BlockPos goal = BlockPos.containing(x, group.centreY(), z);
                LeaderJourney.limitOwnPath(animal, goal);
                this.headway.ask(animal, control, goal, TravelOrder.CATCH_UP_SPEED, now);
            }
            return;
        }
        this.headway.giveUpAsk();
        if (!this.standHere) {
            // Playtest 2 fix P8a (traffic cause R2): not in a passage. A spotless member stands
            // only where a herd mate can pass it; otherwise it keeps on toward the centre at the
            // graze speed, and stands anyway once it cannot get on (blocked, or a yield that
            // outlasted the time-out): no fallback path inside the area, or every member in a tight
            // place would path to the centre.
            this.standHere =
                    roomBeside(level, animal, group)
                            || this.headway.isStuck(animal, control, measure, now);
            if (!this.standHere) {
                control.steerTo(x, z, GRAZE_SPEED);
                return;
            }
        }
        control.stopSteering();
        this.headway.rest(control, Double.NaN, now);
    }

    private void walkToSpot(
            Dinosaur animal,
            DinoGroup group,
            Dinosaur leader,
            HerdMoveControl control,
            Area area,
            long now) {
        HerdArea.Point spot = group.spotOf(animal.getUUID());
        double distance = FollowFormation.horizontalDistance(animal, spot.x(), spot.z());
        if (distance <= SPOT_TOLERANCE) {
            control.stopSteering();
            this.headway.rest(control, -distance, now);
            this.fallbacksForSpot = 0;
            return;
        }
        double speed = spotWalkSpeed(animal, area);
        control.steerTo(spot.x(), spot.z(), speed);
        if (!this.headway.wantsPath(animal, control, -distance, now)) {
            return;
        }
        if (distance <= FollowFormation.FALLBACK_MIN_DISTANCE) {
            control.stopSteering();
            this.settleHere(animal, group, leader, area, now);
            return;
        }
        if (!this.headway.isAsking() && this.fallbacksForSpot >= FAILED_FALLBACKS_BEFORE_REPICK) {
            group.releaseSpot(animal.getUUID());
            this.schedule.repickNow(now);
            this.retarget(now);
            control.stopSteering();
            return;
        }
        BlockPos goal = BlockPos.containing(spot.x(), this.spotY, spot.z());
        LeaderJourney.limitOwnPath(animal, goal);
        if (this.headway.ask(animal, control, goal, speed, now) != PathAsk.State.PENDING) {
            this.fallbacksForSpot++;
        }
    }

    /**
     * Stuck close by: this place is the spot now (stay put), but only if it keeps the graze spacing
     * from every other reserved spot (the spot rule, T2); otherwise pick again.
     */
    private void settleHere(
            Dinosaur animal, DinoGroup group, Dinosaur leader, Area area, long now) {
        HerdArea.Point here = new HerdArea.Point(animal.getX(), animal.getZ());
        if (HerdArea.roominess(here, reservedSpots(group, animal, leader)) > area.spacing()) {
            group.reserveSpot(animal.getUUID(), here.x(), here.z());
            this.spotY = animal.getY();
            // A spot like any other: before, the stay went on from the pick of the old one, and the
            // animal could leave its new spot at once.
            this.schedule.spotTaken(now, this.chance);
        } else {
            group.releaseSpot(animal.getUUID());
            this.schedule.repickNow(now);
        }
        this.retarget(now);
    }

    /**
     * Speed of the walk to the graze spot (lead decision, playtest 1 fix P4): {@link
     * TravelOrder#CATCH_UP_SPEED} (0.198 blocks per tick) while the member is outside the herd
     * area, so a straggler after a journey regroups as fast as one without a spot; {@link
     * #GRAZE_SPEED} (0.050) once inside. A fallback path keeps the speed it was granted with to its
     * end.
     */
    private static double spotWalkSpeed(Dinosaur animal, Area area) {
        return area.holds(animal.getX(), animal.getZ()) ? GRAZE_SPEED : TravelOrder.CATCH_UP_SPEED;
    }

    /** The target changed (a new spot, a dropped spot, the adopted position). */
    private void retarget(long now) {
        this.headway.restart(now);
        this.fallbacksForSpot = 0;
        this.standHere = false;
    }

    /**
     * Playtest 2 fix P8a: can a herd mate pass this member where it stands? The side room of its
     * box ({@link BodyFit#sideRoom}) on both sides of the body yaw, against the hard minimum
     * ({@link HerdSpacing#roomToPass}). The yaw is the way the member walked in, so the sides lie
     * across the passage it stands in. The <b>tight</b> minimum is the one to measure against
     * (P8b): a place with less than {@link HerdSpacing#tightThreshold} of room on its roomier side
     * is tight ground, where a passer keeps only the tight minimum, and a place with more is open
     * and passable at the personal space anyway. So at most four stand probes per side. Stand
     * results are cached, so a standing member costs nothing after the first look.
     */
    private static boolean roomBeside(ServerLevel level, Dinosaur animal, DinoGroup group) {
        double yaw = Math.toRadians(animal.getYRot());
        double width = animal.spacingWidth();
        double minimum = HerdSpacing.hardMinimum(width, width, false, true);
        // Measured only up to the minimum, and the other side only when the first falls short (fix
        // round 1).
        float roomOneSide = sideRoom(level, animal, group, yaw, minimum);
        if (HerdSpacing.roomToPass(roomOneSide, 0F, minimum)) {
            return true;
        }
        float roomOtherSide = sideRoom(level, animal, group, yaw + Math.PI, minimum);
        return HerdSpacing.roomToPass(roomOneSide, roomOtherSide, minimum);
    }

    private static float sideRoom(
            ServerLevel level, Dinosaur animal, DinoGroup group, double yaw, double enough) {
        return group.fit()
                .sideRoom(
                        level,
                        animal,
                        animal.getX(),
                        animal.getY(),
                        animal.getZ(),
                        Math.cos(yaw),
                        Math.sin(yaw),
                        enough);
    }

    /**
     * A graze spot: {@link HerdArea#SPOT_CANDIDATES} random points inside the area (or within
     * {@link GrazeSchedule#SHORT_MOVE_RANGE} of {@code near}) and within {@link #FALLBACK_RANGE} of
     * the member, the roomiest that is farther than the graze spacing from every reserved spot and
     * from the leader, and that the member's box reaches in a straight line from here (so never
     * behind a wall or outside an arena), in land that ticks ({@link #feetAt}).
     *
     * <p>In a measured pen a spot is a place of the pen ({@link RoomRecords#penOf}). The herd area
     * can be larger than the pen, so a random point outside it gives its try to a random place
     * inside. A member outside the pen of its herd takes none: it reaches only places out there.
     *
     * @return the spot with its feet height, or null with none
     */
    static @Nullable Vec3 pickSpot(
            ServerLevel level,
            Dinosaur animal,
            DinoGroup group,
            Dinosaur leader,
            Area area,
            HerdArea.@Nullable Point near) {
        if (RoomRecords.homeOf(animal) != null) {
            return null;
        }
        RoomRecord pen = RoomRecords.penOf(animal);
        List<HerdArea.Point> candidates = new ArrayList<>(HerdArea.SPOT_CANDIDATES);
        for (int attempt = 0; attempt < HerdArea.SPOT_CANDIDATES; attempt++) {
            HerdArea.Point point = randomPoint(animal, area, near, pen);
            if (area.holds(point.x(), point.z())
                    && FollowFormation.horizontalDistance(animal, point.x(), point.z())
                            <= FALLBACK_RANGE) {
                candidates.add(point);
            }
        }
        List<HerdArea.Point> reserved = reservedSpots(group, animal, leader);
        BodyFit fit = group.fit();
        double[] reachY = new double[candidates.size()];
        int best =
                HerdArea.pickSpot(
                        candidates,
                        reserved,
                        area.spacing(),
                        point -> {
                            double y = feetAt(level, animal, fit, pen, point);
                            reachY[candidates.indexOf(point)] = y;
                            return !Double.isNaN(y);
                        });
        if (best < 0) {
            return null;
        }
        HerdArea.Point point = candidates.get(best);
        return new Vec3(point.x(), reachY[best], point.z());
    }

    /**
     * Returns the feet height of an animal at a graze spot, or NaN for a place that can be none:
     * its box does not reach it in a straight line from here, or it lies outside the pen. A place
     * in land that does not tick, or near it, is none either: vanilla holds each animal still that
     * comes there, and with a leader that stands there its herd makes no journey before a player
     * comes nearer.
     *
     * @param pen the measured pen of the animal, or null
     */
    static double feetAt(
            ServerLevel level,
            Dinosaur animal,
            BodyFit fit,
            @Nullable RoomRecord pen,
            HerdArea.Point point) {
        double x = point.x();
        double z = point.z();
        if (!ticksRound(level, x, animal.getY(), z)) {
            return Double.NaN;
        }
        double y = fit.reachY(level, animal, animal.getX(), animal.getY(), animal.getZ(), x, z);
        boolean isSpot = !Double.isNaN(y) && (pen == null || pen.hasFloorAt(x, y, z));
        return isSpot ? y : Double.NaN;
    }

    /** Whether the land ticks at a place and {@value #EDGE_ROOM} blocks round it. */
    private static boolean ticksRound(ServerLevel level, double x, double y, double z) {
        for (int east = -1; east <= 1; east += 2) {
            for (int south = -1; south <= 1; south += 2) {
                BlockPos corner =
                        BlockPos.containing(x + east * EDGE_ROOM, y, z + south * EDGE_ROOM);
                if (!level.isPositionEntityTicking(corner)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static HerdArea.Point randomPoint(
            Dinosaur animal, Area area, HerdArea.@Nullable Point near, @Nullable RoomRecord pen) {
        RandomSource random = animal.getRandom();
        double angle = random.nextDouble();
        double distance = random.nextDouble();
        if (near != null) {
            double reach = GrazeSchedule.SHORT_MOVE_RANGE;
            return HerdArea.sampleRing(near.x(), near.z(), 0D, reach, angle, distance);
        }
        HerdArea.Point point =
                HerdArea.sample(area.centreX(), area.centreZ(), area.radius(), angle, distance);
        return pen == null ? point : pen.orInside(point, animal);
    }

    /**
     * The points a spot must keep the graze spacing from: the other members' spots and the leader's
     * position (spec spot rule).
     */
    private static List<HerdArea.Point> reservedSpots(
            DinoGroup group, Dinosaur animal, Dinosaur leader) {
        List<HerdArea.Point> reserved = group.reservedSpotsExcept(animal.getUUID());
        reserved.add(new HerdArea.Point(leader.getX(), leader.getZ()));
        return reserved;
    }
}
