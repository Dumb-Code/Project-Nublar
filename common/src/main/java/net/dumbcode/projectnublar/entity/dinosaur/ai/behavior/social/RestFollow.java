package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * How a follower rests on a journey (P13a ruling Q1). The leader rests on a roaming journey in its
 * sleep window, or longer than {@link JourneyPolicy#SHORT_REST_PAUSE_TICKS}, so the herd leaves its
 * slots and spreads out round the leader to rest, as when grazing.
 *
 * <p>Once per pause the member picks a rest spot the way it picks a graze spot ({@link
 * GrazeFollow#pickSpot}: inside the herd radius round the leader); with none, where it stands. It
 * walks there at {@link GrazeFollow#GRAZE_SPEED}, with a path when it is stuck; stuck within {@link
 * FollowFormation#FALLBACK_MIN_DISTANCE}, that place is its spot. It lies down there, tired or not
 * ({@link JourneyPolicy#sleepsAtSpot}: always in the sleep window, outside it below its maximum
 * stamina; never once the leader gets up). A member that slept through the start of a spread picks
 * again for the next one. One per follower.
 */
final class RestFollow implements FollowFormation.Follower {
    private final FollowFormation.Headway headway = new FollowFormation.Headway();

    /**
     * {@link DinoGroup#spreads} when this member picked its rest spot; -1 for a spot to be picked.
     */
    private int seenSpread = -1;

    /** The feet height of the rest spot. */
    private double restY = Double.NaN;

    @Override
    public FollowFormation.Headway headway() {
        return this.headway;
    }

    @Override
    public void enter(Dinosaur animal, DinoGroup group, long now) {
        this.seenSpread = -1;
    }

    @Override
    public void tick(
            ServerLevel level,
            Dinosaur animal,
            DinoGroup group,
            Dinosaur leader,
            HerdMoveControl control,
            long now) {
        if (this.seenSpread != group.spreads()) {
            this.seenSpread = group.spreads();
            this.headway.restart(now);
            this.takeSpot(level, animal, group, leader);
        }
        HerdArea.Point spot = group.spotOf(animal.getUUID());
        if (spot == null) {
            control.stopSteering();
            return;
        }

        double distance = FollowFormation.horizontalDistance(animal, spot.x(), spot.z());
        if (distance > GrazeFollow.SPOT_TOLERANCE) {
            control.steerTo(spot.x(), spot.z(), GrazeFollow.GRAZE_SPEED);
            if (!this.headway.wantsPath(animal, control, -distance, now)) {
                return;
            }
            if (distance > FollowFormation.FALLBACK_MIN_DISTANCE) {
                BlockPos goal = BlockPos.containing(spot.x(), this.restY, spot.z());
                LeaderJourney.limitOwnPath(animal, goal);
                this.headway.ask(animal, control, goal, GrazeFollow.GRAZE_SPEED, now);
                return;
            }
            // Stuck close by: this place is the rest spot now.
            group.reserveSpot(animal.getUUID(), animal.getX(), animal.getZ());
            this.restY = animal.getY();
        }
        control.stopSteering();
        this.headway.rest(control, -distance, now);
        lieDownWhenAllowed(level, animal, group);
    }

    private void takeSpot(ServerLevel level, Dinosaur animal, DinoGroup group, Dinosaur leader) {
        double width = animal.spacingWidth();
        double personalSpace = HerdSpacing.personalSpace(width, width);
        GrazeFollow.Area area =
                new GrazeFollow.Area(
                        leader.getX(),
                        leader.getZ(),
                        group.radius(personalSpace, width),
                        HerdArea.grazeSpacing(personalSpace));
        Vec3 picked = GrazeFollow.pickSpot(level, animal, group, leader, area, null);
        if (picked == null) {
            picked = animal.position();
        }
        group.reserveSpot(animal.getUUID(), picked.x, picked.z);
        this.restY = picked.y;
    }

    private static void lieDownWhenAllowed(ServerLevel level, Dinosaur animal, DinoGroup group) {
        boolean restHours =
                JourneyPolicy.restHours(level.getOverworldClockTime(), animal.getSpeciesData());
        if (JourneyPolicy.sleepsAtSpot(
                restHours,
                group.leaderRising(),
                DinoNeedsUtils.getCurrentStamina(animal),
                DinoNeedsUtils.getMaxStamina(animal))) {
            HerdNeeds.lieDown(animal, group);
        }
    }
}
