package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import java.util.List;
import java.util.Random;
import net.dumbcode.projectnublar.api.dinosaur.ActivityWindow;
import net.dumbcode.projectnublar.api.dinosaur.SleepWindow;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JourneyPolicyTest {

    @Test
    void theTriesOfALeaderToGetHomeCountAnewAfterAPauseOf400Ticks() {
        assertEquals(5_000, JourneyPolicy.homecomingStart(JourneyPolicy.NO_TRY, JourneyPolicy.NO_TRY, 5_000));
        assertEquals(5_000, JourneyPolicy.homecomingStart(5_000, 5_100, 5_500));
        assertEquals(15_000, JourneyPolicy.homecomingStart(5_000, 5_100, 15_000), "a night outside");
    }

    @Test
    void grazeMovesComeEvery20To40Seconds() {
        assertEquals(1400L, JourneyPolicy.nextGrazeMove(1000L, 0D));
        long latest = JourneyPolicy.nextGrazeMove(1000L, 0.9999D);
        assertTrue(latest >= 1799L && latest <= 1800L, "was " + latest);
    }

    @Test
    void journeysComeEvery2To5Minutes() {
        assertEquals(2400L, JourneyPolicy.nextJourney(0L, 0D));
        long latest = JourneyPolicy.nextJourney(0L, 0.9999D);
        assertTrue(latest >= 5999L && latest <= 6000L, "was " + latest);
    }

    @Test
    void aStartedJourneyWaitsAFullInterval() {
        assertEquals(JourneyPolicy.nextJourney(1000L, 0.5D), JourneyPolicy.nextJourneyAfterTry(1000L, 0.5D, true));
    }

    @Test
    void aFailedJourneyTryIsRetriedSoon() {
        // Playtest 1 (R3): a try that finds no target must not cost a whole 2-5 minute interval.
        assertEquals(1000L + JourneyPolicy.JOURNEY_RETRY_TICKS, JourneyPolicy.nextJourneyAfterTry(1000L, 0.9999D, false));
        assertTrue(JourneyPolicy.JOURNEY_RETRY_TICKS > 0 && JourneyPolicy.JOURNEY_RETRY_TICKS < JourneyPolicy.JOURNEY_MIN_TICKS,
                "retry " + JourneyPolicy.JOURNEY_RETRY_TICKS + " must be sooner than the shortest interval");
    }

    @Test
    void journeyDistanceIs156To314Blocks() {
        // Lead, playtest fix P11: the P9 band (78-157) doubled.
        assertEquals(2D * 78D, JourneyPolicy.JOURNEY_MIN, 1.0E-9D);
        assertEquals(2D * 157D, JourneyPolicy.JOURNEY_MAX, 1.0E-9D);
        // A journey always leaves the herd area: 156 is more than 2R (54.9 for 20 Gallimimus at sqrt(6)).
        assertTrue(JourneyPolicy.JOURNEY_MIN > 2D * HerdArea.radius(20, 4.2D, 1.2D, HerdArea.HERD_AREA_SCALE));
    }

    @Test
    void theTargetThatALeaderPicksInOpenGroundIs156To314BlocksAway() {
        Random random = new Random(1L);
        double nearest = Double.MAX_VALUE;
        double farthest = 0D;
        for (int i = 0; i < 1000; i++) {
            HerdArea.Point target = JourneyPolicy.farTarget(10D, 64D, -5D, random::nextDouble, (x, z) -> 64D);
            assertNotNull(target);
            double blocks = Math.hypot(target.x() - 10D, target.z() + 5D);
            nearest = Math.min(nearest, blocks);
            farthest = Math.max(farthest, blocks);
        }
        assertTrue(nearest >= 156D && nearest < 160D, "the nearest is " + nearest);
        assertTrue(farthest <= 314D && farthest > 310D, "the farthest is " + farthest);
        assertNull(JourneyPolicy.farTarget(10D, 64D, -5D, random::nextDouble, (x, z) -> Double.NaN),
                "with no ground for a first leg");
    }

    @Test
    void aLegIsWithinPathReachAndLongerThanOneWalk() {
        // P11: a vanilla path reaches at most the follow range (35 blocks); a leg stays well inside it, so the
        // path can bend round obstacles. One walk (at most 249 ticks at the journey speed) ends before the leg
        // point, so legs add no stops: the leader re-issues its walk as before.
        assertTrue(JourneyPolicy.LEG_LENGTH <= 35D - 8D, "inside the path reach with room to bend");
        double attribute = net.dumbcode.projectnublar.entity.dinosaur.Dinosaur.BASE_MOVEMENT_SPEED;
        double longestWalk = 249D * GroundSpeed.groundSpeed(JourneyPolicy.JOURNEY_SPEED, attribute);
        assertTrue(JourneyPolicy.LEG_LENGTH > longestWalk, "one walk is " + longestWalk);
    }

    @Test
    void legPointLiesAlongTheHeadingAtLegLength() {
        HerdArea.Point east = JourneyPolicy.legPoint(10D, 20D, 210D, 20D, 0);
        assertEquals(10D + JourneyPolicy.LEG_LENGTH, east.x(), 1.0E-9D);
        assertEquals(20D, east.z(), 1.0E-9D);
        // A 3-4-5 heading.
        HerdArea.Point slanted = JourneyPolicy.legPoint(0D, 0D, 120D, 160D, 0);
        assertEquals(0.6D * JourneyPolicy.LEG_LENGTH, slanted.x(), 1.0E-9D);
        assertEquals(0.8D * JourneyPolicy.LEG_LENGTH, slanted.z(), 1.0E-9D);
        // A target nearer than one leg: the straight point is the target itself, exactly.
        HerdArea.Point near = JourneyPolicy.legPoint(0D, 0D, 6.3D, 8.7D, 0);
        assertEquals(6.3D, near.x(), 0D);
        assertEquals(8.7D, near.z(), 0D);
        // An offset try turns the heading, at the same distance: +20 degrees for try 1.
        double offset = Math.toRadians(JourneyPolicy.LEG_OFFSET_DEGREES);
        HerdArea.Point turned = JourneyPolicy.legPoint(0D, 0D, 100D, 0D, 1);
        assertEquals(Math.cos(offset) * JourneyPolicy.LEG_LENGTH, turned.x(), 1.0E-9D);
        assertEquals(Math.sin(offset) * JourneyPolicy.LEG_LENGTH, turned.z(), 1.0E-9D);
        // Near the target, an offset try turns at the target's distance (10), not onto the target.
        HerdArea.Point nearTurned = JourneyPolicy.legPoint(0D, 0D, 10D, 0D, 2);
        assertEquals(Math.cos(offset) * 10D, nearTurned.x(), 1.0E-9D);
        assertEquals(-Math.sin(offset) * 10D, nearTurned.z(), 1.0E-9D);
    }

    @Test
    void aPickedHeadingWithAnObstacleStraightAheadIsRescuedByAnOffset() {
        // Fix round 1: the journey pick uses the same leg choice as every leg. A tree or pond 24 blocks straight
        // ahead (z = 0) does not throw the heading away when the +20 degree point is usable.
        JourneyPolicy.Leg first = JourneyPolicy.chooseLeg(0D, 64D, 0D, JourneyPolicy.JOURNEY_MIN, 0D, Double.NaN,
                (x, z) -> Math.abs(z) < 1.0E-6D ? Double.NaN : 64D);
        assertNotNull(first, "an offset point is usable");
        assertFalse(first.last(), "a picked target is farther than one leg");
        assertTrue(first.z() > 0D);
    }

    @Test
    void legOffsetsAreSmallAndAlternateSides() {
        double step = Math.toRadians(JourneyPolicy.LEG_OFFSET_DEGREES);
        assertEquals(1 + 2 * JourneyPolicy.LEG_OFFSET_PAIRS, JourneyPolicy.LEG_TRIES);
        assertEquals(0, Double.compare(0D, JourneyPolicy.legOffset(0)), "straight ahead is +0.0, not -0.0");
        assertEquals(step, JourneyPolicy.legOffset(1), 1.0E-9D);
        assertEquals(-step, JourneyPolicy.legOffset(2), 1.0E-9D);
        assertEquals(2D * step, JourneyPolicy.legOffset(3), 1.0E-9D);
        assertEquals(-2D * step, JourneyPolicy.legOffset(4), 1.0E-9D);
        assertTrue(JourneyPolicy.LEG_OFFSET_PAIRS * JourneyPolicy.LEG_OFFSET_DEGREES <= 45D, "small: the leader still heads for the target");
    }

    @Test
    void chooseLegTakesThePointAlongTheHeadingWhenItIsUsable() {
        JourneyPolicy.Leg leg = JourneyPolicy.chooseLeg(0D, 64D, 0D, 200D, 0D, Double.NaN, (x, z) -> 70D);
        assertNotNull(leg);
        assertEquals(JourneyPolicy.LEG_LENGTH, leg.x(), 1.0E-9D);
        assertEquals(70D, leg.y(), 1.0E-9D);
        assertEquals(0D, leg.z(), 1.0E-9D);
        assertFalse(leg.last(), "the target is farther than one leg");
    }

    @Test
    void chooseLegTriesTheOffsetsWhenThePointAlongTheHeadingIsNotUsable() {
        // Water straight ahead (z = 0): the first offset (+20 degrees, z > 0) is used.
        JourneyPolicy.Leg leg = JourneyPolicy.chooseLeg(0D, 64D, 0D, 200D, 0D, Double.NaN,
                (x, z) -> Math.abs(z) < 1.0E-6D ? Double.NaN : 65D);
        assertNotNull(leg);
        double offset = JourneyPolicy.legOffset(1);
        assertEquals(Math.cos(offset) * JourneyPolicy.LEG_LENGTH, leg.x(), 1.0E-9D);
        assertEquals(Math.sin(offset) * JourneyPolicy.LEG_LENGTH, leg.z(), 1.0E-9D);
        // Only the far side of the last offset is usable.
        double last = JourneyPolicy.legOffset(JourneyPolicy.LEG_TRIES - 1);
        JourneyPolicy.Leg lastLeg = JourneyPolicy.chooseLeg(0D, 64D, 0D, 200D, 0D, Double.NaN,
                (x, z) -> z < Math.sin(last) * JourneyPolicy.LEG_LENGTH + 1.0E-6D ? 65D : Double.NaN);
        assertNotNull(lastLeg);
        assertTrue(lastLeg.z() < 0D);
    }

    @Test
    void noUsableLegGivesNoLeg() {
        // P11: the caller then ends the journey where the leader is, as an arrival.
        int[] probes = {0};
        assertNull(JourneyPolicy.chooseLeg(0D, 64D, 0D, 200D, 0D, Double.NaN, (x, z) -> {
            probes[0]++;
            return Double.NaN;
        }));
        assertEquals(JourneyPolicy.LEG_TRIES, probes[0], "every offset tried once");
    }

    @Test
    void theLastLegGoesToTheResolvedTarget() {
        // The target's chunk is loaded and usable: the last leg is the target, at its ground height.
        JourneyPolicy.Leg leg = JourneyPolicy.chooseLeg(0D, 64D, 0D, 12D, 5D, Double.NaN, (x, z) -> 66D);
        assertNotNull(leg);
        assertTrue(leg.last());
        assertEquals(12D, leg.x(), 1.0E-9D);
        assertEquals(66D, leg.y(), 1.0E-9D);
        assertEquals(5D, leg.z(), 1.0E-9D);
    }

    @Test
    void aKnownTargetIsWalkedToWithoutAProbe() {
        // A target whose height is known (a resolved last leg, or a GameTest goal) is the walk target as it is:
        // no block read, and no legs in between (the vanilla path walks toward it, as before P11).
        JourneyPolicy.StandHeight noProbe = (x, z) -> {
            throw new AssertionError("no probe for a known target");
        };
        JourneyPolicy.Leg leg = JourneyPolicy.chooseLeg(0D, 64D, 0D, 12D, 5D, 63D, noProbe);
        assertNotNull(leg);
        assertTrue(leg.last());
        assertEquals(12D, leg.x(), 1.0E-9D);
        assertEquals(63D, leg.y(), 1.0E-9D);
        assertEquals(5D, leg.z(), 1.0E-9D);
        JourneyPolicy.Leg far = JourneyPolicy.chooseLeg(0D, 64D, 0D, 50D, 0D, 64D, noProbe);
        assertNotNull(far);
        assertEquals(50D, far.x(), 1.0E-9D);
        assertEquals(64D, far.y(), 1.0E-9D);
    }

    @Test
    void anUnusableLastTargetUsesAnOffsetAsTheLastLeg() {
        // The target is in water: an offset point at the same distance is the last leg (it becomes the target).
        JourneyPolicy.Leg leg = JourneyPolicy.chooseLeg(0D, 64D, 0D, 10D, 0D, Double.NaN,
                (x, z) -> Math.abs(z) < 1.0E-6D ? Double.NaN : 64D);
        assertNotNull(leg);
        assertTrue(leg.last());
        assertEquals(10D, Math.hypot(leg.x(), leg.z()), 1.0E-9D);
    }

    @Test
    void aJourneyPointMayBeAtMost8BlocksAboveOrBelowTheLeader() {
        // Lead ruling 14 (P12c): cliff tops and roofs are not journey points.
        assertEquals(8D, JourneyPolicy.JOURNEY_MAX_HEIGHT_DIFF, 1.0E-9D);
        assertTrue(JourneyPolicy.withinJourneyHeight(72D, 64D));
        assertTrue(JourneyPolicy.withinJourneyHeight(56D, 64D));
        assertFalse(JourneyPolicy.withinJourneyHeight(72.25D, 64D));
        assertFalse(JourneyPolicy.withinJourneyHeight(55.75D, 64D));
    }

    @Test
    void aLegPointTooHighOrTooLowIsRescuedByAnOffsetLikeAnUnusablePoint() {
        // Straight ahead (z = 0) is a cliff top 9 blocks up: the +20 degree point, 8 up, is the leg.
        JourneyPolicy.Leg leg = JourneyPolicy.chooseLeg(0D, 64D, 0D, 200D, 0D, Double.NaN,
                (x, z) -> Math.abs(z) < 1.0E-6D ? 73D : 72D);
        assertNotNull(leg);
        assertEquals(72D, leg.y(), 1.0E-9D);
        assertTrue(leg.z() > 0D);
        // Every point is 9 blocks down: no leg, after one probe per try (the normal failure path).
        int[] probes = {0};
        assertNull(JourneyPolicy.chooseLeg(0D, 64D, 0D, 200D, 0D, Double.NaN, (x, z) -> {
            probes[0]++;
            return 55D;
        }));
        assertEquals(JourneyPolicy.LEG_TRIES, probes[0]);
        // The last leg resolves the target the same way: a target on a roof is not the journey's end point.
        JourneyPolicy.Leg last = JourneyPolicy.chooseLeg(0D, 64D, 0D, 10D, 0D, Double.NaN,
                (x, z) -> Math.abs(z) < 1.0E-6D ? 80D : 64D);
        assertNotNull(last);
        assertTrue(last.last());
        assertTrue(Math.abs(last.z()) > 1.0E-6D, "an offset point at the same distance");
    }

    @Test
    void arrivesWithin3BlocksOrWhenThePathEndsWithoutProgress() {
        assertTrue(JourneyPolicy.arrived(3D, false));
        assertFalse(JourneyPolicy.arrived(3.1D, false));
        assertTrue(JourneyPolicy.arrived(10D, true));
    }

    @Test
    void urgentTripsNeverWait() {
        assertSame(JourneyPolicy.Gathering.GO, JourneyPolicy.gathering(JourneyPolicy.Kind.URGENT, false, 0));
    }

    @Test
    void roamingSlowsForTheWholeWaitAndNeverStops() {
        // P13a item 6 (ruling 3a): the straggler wait is a slow walk for the whole wait, no full stop.
        assertSame(JourneyPolicy.Gathering.SLOW, JourneyPolicy.gathering(JourneyPolicy.Kind.ROAM, false, 0));
        assertSame(JourneyPolicy.Gathering.SLOW, JourneyPolicy.gathering(JourneyPolicy.Kind.ROAM, false, 40));
        assertSame(JourneyPolicy.Gathering.SLOW, JourneyPolicy.gathering(JourneyPolicy.Kind.ROAM, false, JourneyPolicy.MAX_WAIT_TICKS - 1));
        assertEquals(2, JourneyPolicy.Gathering.values().length, "GO and SLOW only");
    }

    @Test
    void theSlowWalkIsTheLeadsSpeed() {
        // Lead ruling (P13a, mid-task): 0.6, so 0.138 x 0.6^2 = about 0.050 blocks per tick.
        assertEquals(0.6F, JourneyPolicy.WAIT_SLOW_SPEED, 1.0E-6F);
    }

    @Test
    void slowedLeaderStillPlaysTheWalkAnimation() {
        // Below GroundSpeed.MIN_WALK_MODIFIER the body glides in the idle pose.
        assertTrue(JourneyPolicy.WAIT_SLOW_SPEED >= GroundSpeed.MIN_WALK_MODIFIER,
                "WAIT_SLOW_SPEED " + JourneyPolicy.WAIT_SLOW_SPEED + " is under the walk floor " + GroundSpeed.MIN_WALK_MODIFIER);
        assertTrue(JourneyPolicy.WAIT_SLOW_SPEED < JourneyPolicy.JOURNEY_SPEED, "slow must be slower than the journey");
    }

    @Test
    void gatheredHerdGoes() {
        assertSame(JourneyPolicy.Gathering.GO, JourneyPolicy.gathering(JourneyPolicy.Kind.ROAM, true, 50));
    }

    @Test
    void waitingEndsAfterTenSeconds() {
        assertSame(JourneyPolicy.Gathering.SLOW, JourneyPolicy.gathering(JourneyPolicy.Kind.ROAM, false, 199));
        assertSame(JourneyPolicy.Gathering.GO, JourneyPolicy.gathering(JourneyPolicy.Kind.ROAM, false, 200));
    }

    @Test
    void gatheredMeansThreeQuarters() {
        assertTrue(JourneyPolicy.isGathered(3, 4));
        assertFalse(JourneyPolicy.isGathered(2, 4));
        assertTrue(JourneyPolicy.isGathered(0, 0), "nobody to wait for");
    }

    /** The trail's first point: a journey's trail starts at arc 0. */
    private static final double TRAIL_TAIL = 0D;
    /** Open travel spacing of a body 1.2 wide (personal space 2.2 + 2). */
    private static final double OPEN = 4.2D;
    /** How far a follower in its slot stands behind it: 1.06 lag at journey speed + the leader 1 block past the trail head. */
    private static final double IN_SLOT_LAG = 2.06D;

    /**
     * Lays out {@code followers} behind a trail head at {@code head} in open ground and tallies them. Each
     * follower stands {@link #IN_SLOT_LAG} plus {@code extraBehind[i]} behind its slot (straight trail).
     */
    private static JourneyPolicy.Tally tallyOf(double head, int followers, double[] extraBehind) {
        // Chest 1.2 and tail 3.0: rows OPEN apart. Width 1.2: lanes OPEN apart.
        BodySpine.TrunkBox trunk = new BodySpine.TrunkBox(0D, 1D, 0D, 1D);
        BodySpine spine = new BodySpine(1.2D, 1.2D, 0D, 3D, 0.6D, trunk, trunk);
        TravelOrder.Size size = new TravelOrder.Size(spine, 1D, 1.2D, Double.NaN, Double.NaN);
        TravelOrder.Rows rows = new TravelOrder.Rows(arc -> 8D);
        rows.reserve(followers);
        for (int i = 0; i < followers; i++) {
            rows.setSize(i, size);
        }
        rows.start(head, size);
        rows.lay(0, followers, 1D);
        JourneyPolicy.Tally tally = new JourneyPolicy.Tally();
        for (int i = 0; i < followers; i++) {
            double depth = head - rows.arcOf(i);
            double offset = rows.offsetOf(i);
            double slot = Math.sqrt(depth * depth + offset * offset);
            double behind = depth + IN_SLOT_LAG + extraBehind[i];
            tally.add(Math.sqrt(behind * behind + offset * offset), slot, rows.arcOf(i), TRAIL_TAIL);
        }
        return tally;
    }

    @Test
    void followerAtItsSlotIsClose() {
        // Playtest 1 (D): the tail of a 20-animal column sits about 30 behind the leader, beyond the old 2R.
        assertTrue(JourneyPolicy.followerClose(29.4D, 29.4D));
        assertTrue(JourneyPolicy.followerClose(29.4D + JourneyPolicy.GATHER_MARGIN, 29.4D));
        assertFalse(JourneyPolicy.followerClose(29.4D + JourneyPolicy.GATHER_MARGIN + 0.1D, 29.4D));
    }

    @Test
    void followerAWholeRowBehindItsSlotIsAStraggler() {
        // A row behind (open spacing 4.2), plus the lag of a follower in its slot.
        double slot = 12.6D;
        assertFalse(JourneyPolicy.followerClose(slot + OPEN + IN_SLOT_LAG, slot));
    }

    @Test
    void aSlotIsOnTheTrailFromTheTrailsFirstPoint() {
        assertFalse(JourneyPolicy.slotOnTrail(-9.4D, TRAIL_TAIL), "journey start: the slot lies behind the trail");
        assertTrue(JourneyPolicy.slotOnTrail(TRAIL_TAIL, TRAIL_TAIL));
        assertTrue(JourneyPolicy.slotOnTrail(0.8D, TRAIL_TAIL));
        assertFalse(JourneyPolicy.slotOnTrail(Double.NaN, TRAIL_TAIL), "no slot");
        assertFalse(JourneyPolicy.slotOnTrail(5D, Double.NaN), "empty trail");
    }

    @Test
    void aHerdWithNoSlotOnTheTrailIsGathered() {
        // Journey start, nothing walked yet: every slot lies behind the trail, so nobody is counted and the
        // leader goes on (no deadlock: standing would stop the trail from growing).
        double[] extra = new double[19];
        java.util.Arrays.fill(extra, 30D);
        assertTrue(tallyOf(0D, 19, extra).gathered());
    }

    @Test
    void earlyFrontRowStragglersOfTwentyAreWaitedFor() {
        // The leader has walked 9 blocks: rows 0 (arc 4.8) and 1 (arc 0.6) are on the trail, 5 followers; the
        // other 14 slots are not. Two of the five are 20 blocks behind their slots: 3 of 5 close, under 75%.
        // Counting the 14 off-trail followers as close (fix round 1) gave 17 of 19 and no wait.
        double[] extra = new double[19];
        extra[1] = 20D;
        extra[3] = 20D;
        assertFalse(tallyOf(9D, 19, extra).gathered());
        assertTrue(tallyOf(9D, 19, new double[19]).gathered(), "all five in their slots");
        double[] farBehindOffTrail = new double[19];
        java.util.Arrays.fill(farBehindOffTrail, 5, 19, 30D);
        assertTrue(tallyOf(9D, 19, farBehindOffTrail).gathered(), "off-trail followers do not count");
    }

    @Test
    void earlyStragglerOfFiveIsWaitedFor() {
        // A herd of 5 after 6 blocks: the first row (2 followers, arc 1.8) is on the trail, the second (arc
        // -2.4) is not. One first-row follower 20 blocks behind its slot: 1 of 2 close.
        double[] extra = {0D, 20D, 0D, 0D};
        assertFalse(tallyOf(6D, 4, extra).gathered());
        assertTrue(tallyOf(6D, 4, new double[4]).gathered());
    }

    @Test
    void followersWithoutASlotOrFarAwayAreNotCounted() {
        JourneyPolicy.Tally tally = new JourneyPolicy.Tally();
        tally.add(40D, Double.NaN, Double.NaN, TRAIL_TAIL);
        tally.add(JourneyPolicy.STRAGGLER_IGNORE_DISTANCE + 1D, 4.2D, 10D, TRAIL_TAIL);
        assertTrue(tally.gathered(), "no slot, and lost beyond 48 blocks: nobody counted");
        tally.add(20D, 4.2D, 10D, TRAIL_TAIL);
        assertFalse(tally.gathered(), "one counted straggler");
    }

    @Test
    void aCorrectOpenWedgeOfTwentyIsGathered() {
        // 19 followers at the open spacing 4.2 (tight 3.2) in open ground: 7 rows, 29.4 deep, all on the trail,
        // each in its slot. The old rule (75% within 2R = 22.4) counted only 11 of 19 close.
        assertTrue(tallyOf(100D, 19, new double[19]).gathered());
    }

    @Test
    void recentreAfterFiveSecondsOutside() {
        assertFalse(JourneyPolicy.shouldRecentre(99));
        assertTrue(JourneyPolicy.shouldRecentre(100));
    }

    @Test
    void aLeaderMovedOutOfTheAreaWithoutAWalkOfItsOwnStartsADrag() {
        // Playtest 2 (R7): a leader dragged on a lead left R about every 156 ticks and the herd walked straight
        // at a jumping centre. Now the move itself starts an urgent journey, so the herd follows the trail.
        double radius = 27.4D; // 20 Gallimimus at the herd area scale (P11)
        double beyond = radius + JourneyPolicy.DRAG_EDGE_MARGIN + 0.1D;
        assertTrue(JourneyPolicy.dragStarts(beyond, radius, false, 0.2D), "dragged at a walking player's speed");
        assertTrue(JourneyPolicy.dragStarts(beyond, radius, false, JourneyPolicy.DRAG_MIN_STEP));
        assertTrue(JourneyPolicy.dragStarts(radius + 6D, radius, false, 6D), "a short teleport is one big step");
        assertFalse(JourneyPolicy.dragStarts(radius - 1D, radius, false, 0.2D), "inside the herd area");
        assertFalse(JourneyPolicy.dragStarts(beyond, radius, true, 0.2D), "its own walk: decision 16 or the recentre rule");
        assertFalse(JourneyPolicy.dragStarts(beyond, radius, false, 0D), "standing outside: the recentre rule");
        assertFalse(JourneyPolicy.dragStarts(beyond, radius, false, JourneyPolicy.DRAG_MIN_STEP * 0.5D), "jitter");
    }

    @Test
    void aGrazeMoveThatEndsJustOutsideTheAreaIsNoDrag() {
        // P8c fix round 1: the brain erases the walk target when a graze move ends, while the leader still has
        // a stride of momentum (0.088 blocks per tick); spots have no edge margin, so it can stop just outside R.
        double radius = 27.4D; // 20 Gallimimus at the herd area scale (P11)
        assertFalse(JourneyPolicy.dragStarts(radius + 0.5D, radius, false, 0.088D), "momentum after a graze move");
        assertFalse(JourneyPolicy.dragStarts(radius + JourneyPolicy.DRAG_EDGE_MARGIN, radius, false, 0.088D), "at the margin");
        assertTrue(JourneyPolicy.dragStarts(radius + JourneyPolicy.DRAG_EDGE_MARGIN + 0.01D, radius, false, 0.088D));
        assertTrue(JourneyPolicy.DRAG_EDGE_MARGIN > 0.088D + 0.05D + 0.03D, "more than a stride plus the momentum after it");
    }

    @Test
    void dragStepIsAboveTheWalkingThresholdAndBelowTheSlowestDrag() {
        // Within 6 blocks the lead moves the mob by its own navigation at followLeashSpeed (vanilla 1.0), so the
        // slowest drag is the leader's own walk on a lead: 0.138 blocks per tick at the base attribute. Farther
        // out the lead pulls by velocity, faster still.
        double attribute = net.dumbcode.projectnublar.entity.dinosaur.Dinosaur.BASE_MOVEMENT_SPEED;
        double leashWalk = GroundSpeed.groundSpeed(1D, attribute);
        assertTrue(JourneyPolicy.DRAG_MIN_STEP > HerdBodies.WALKING_SPEED, "above the herd's own walking threshold");
        assertTrue(JourneyPolicy.DRAG_MIN_STEP < leashWalk, "below the leader's walk on a lead " + leashWalk);
    }

    @Test
    void aDragEndsWhenTheLeaderHasStoodStillForTheSettleTime() {
        assertFalse(JourneyPolicy.dragSettled(JourneyPolicy.DRAG_SETTLE_TICKS - 1));
        assertTrue(JourneyPolicy.dragSettled(JourneyPolicy.DRAG_SETTLE_TICKS));
    }

    @Test
    void standingStillAllowsSmallShovesButNotATrailStep() {
        assertFalse(JourneyPolicy.leftStillSpot(0.6D, 0.6D), "0.85 blocks: a shove from a herd mate");
        assertTrue(JourneyPolicy.leftStillSpot(1.0D, 0.5D), "1.1 blocks: a new trail point");
        assertTrue(JourneyPolicy.DRAG_STILL_RADIUS <= LeaderTrail.SPACING,
                "a still leader moves less than one trail spacing");
    }

    // --- P13a: journeys pause, sleep window, start rule, need detours, logs ---

    /** The fallback species record with only its sleep data changed. */
    private static SpeciesData sleepsIn(ActivityWindow activityWindow,
                                        SleepWindow... sleepWindows) {
        SpeciesData base = SpeciesData.FALLBACK;
        SpeciesData.Behaviour old = base.behaviour();
        SpeciesData.Behaviour behaviour = new SpeciesData.Behaviour(activityWindow,
                List.of(sleepWindows), old.shiftedSleepWindows(), old.callIntervalTicks(),
                old.stressThreshold(), old.fleeOrStand(), old.personalSpaceRadius(),
                old.intelligenceRatingMin(), old.intelligenceRatingMax(), old.defaultSpecialGene(),
                old.trackingRangeChunks(), old.followRange(), old.viewConeDegrees(),
                old.attackReach(), old.senses(), old.idle());
        return new SpeciesData(base.entityType(), base.clade(), base.stats(), base.group(),
                base.breeding(), base.growth(), behaviour, base.diet(), base.fossil(),
                base.movement(), base.look(), base.carriedOver(), base.body(), base.mouth(),
                base.bodyProfile());
    }

    @Test
    void restHoursAreTheSpeciesSleepWindow() {
        // Task 32: the herd lies down in the leader's sleep window (was: the night for a day animal, the day for a
        // nocturnal one, so the three carnivores lay down all day).
        SpeciesData herbivore = sleepsIn(ActivityWindow.DIURNAL);
        assertFalse(JourneyPolicy.restHours(13000L, herbivore), "after sunset, before its window");
        assertTrue(JourneyPolicy.restHours(16000L, herbivore));
        assertFalse(JourneyPolicy.restHours(24000L + 1000L, herbivore), "the next morning");

        SpeciesData rex = sleepsIn(ActivityWindow.CATHEMERAL,
                new SleepWindow(16000, 21000), new SleepWindow(7000, 9000));
        assertFalse(JourneyPolicy.restHours(1000L, rex), "awake in the morning: the herd roams");
        assertTrue(JourneyPolicy.restHours(8000L, rex), "its midday sleep");
        assertFalse(JourneyPolicy.restHours(13000L, rex), "awake after sunset");
        assertTrue(JourneyPolicy.restHours(17000L, rex));
    }

    @Test
    void aRoamingJourneyStartsOnlyInTheDayWithThreeQuartersStamina() {
        // Ruling Q3: at least 75% of the maximum (150 of 200 for Gallimimus); F2.2: none from sunset.
        assertEquals(0.75D, JourneyPolicy.JOURNEY_MIN_STAMINA_FRACTION, 1.0E-9D);
        assertTrue(JourneyPolicy.roamMayStart(false, false, 150F, 200F));
        assertTrue(JourneyPolicy.roamMayStart(false, false, 200F, 200F));
        assertFalse(JourneyPolicy.roamMayStart(false, false, 149.9F, 200F), "a failed try, retried as usual");
        assertFalse(JourneyPolicy.roamMayStart(true, false, 200F, 200F), "not in the rest hours");
        assertFalse(JourneyPolicy.roamMayStart(false, true, 200F, 200F), "not after sunset");
    }

    // --- F2.2: night, packs, close-up, deep water ---

    @Test
    void aGrazeMoveToTheEdgeOfTheAreaTakesNobodyAlong() {
        // Three Velociraptors: the spot is inside the area, and the middle of its block is 9.618
        // blocks from the centre.
        double radius = 9.605;
        HerdArea.Point spot = new HerdArea.Point(51.6, 65.4);
        assertTrue(HerdArea.inside(56, 57, radius, spot.x(), spot.z()));
        assertFalse(JourneyPolicy.leadsOutOfArea(56, 57, radius, 51.5, 65.5, spot));
        assertTrue(JourneyPolicy.leadsOutOfArea(56, 57, radius, 51.5, 65.5, null), "a need");
        assertTrue(JourneyPolicy.leadsOutOfArea(56, 57, radius, 51.5, 66.5, spot), "elsewhere");
        assertFalse(JourneyPolicy.leadsOutOfArea(56, 57, radius, 52.5, 64.5, null), "inside");
    }

    @Test
    void aDayActiveSpeciesMayNotStartFromSunsetToMorning() {
        SpeciesData herbivore = sleepsIn(ActivityWindow.DIURNAL);
        assertFalse(JourneyPolicy.afterSunset(0L, herbivore), "morning");
        assertFalse(JourneyPolicy.afterSunset(11_999L, herbivore), "the last tick of the day");
        assertTrue(JourneyPolicy.afterSunset(12_000L, herbivore), "sunset");
        assertFalse(JourneyPolicy.restHours(12_000L, herbivore), "it does not lie down yet: that is its sleep window");
        assertTrue(JourneyPolicy.afterSunset(23_999L, herbivore), "before the morning");
        assertTrue(JourneyPolicy.afterSunset(3L * 24_000L + 15_000L, herbivore), "each night");
        assertFalse(JourneyPolicy.afterSunset(3L * 24_000L + 1_000L, herbivore), "each day");
    }

    @Test
    void aSpeciesWithAnotherWindowKeepsItsSleepWindow() {
        SpeciesData rex = sleepsIn(ActivityWindow.CATHEMERAL, new SleepWindow(16000, 21000), new SleepWindow(7000, 9000));
        assertFalse(JourneyPolicy.afterSunset(13_000L, rex));
        assertFalse(JourneyPolicy.restHours(13_000L, rex), "it may set off after sunset");
        assertTrue(JourneyPolicy.restHours(17_000L, rex), "but not in its own sleep window");
        assertFalse(JourneyPolicy.afterSunset(13_000L, sleepsIn(ActivityWindow.NOCTURNAL)));
    }

    /** Two looks of a pack, the second one as many ticks later as it takes. */
    private static JourneyPolicy.Missing checked(boolean water, boolean food) {
        JourneyPolicy.PackCheck check = new JourneyPolicy.PackCheck();
        JourneyPolicy.Missing seen = JourneyPolicy.Missing.of(true, water, food);
        JourneyPolicy.Missing first = check.look(1000L, seen);
        return first != null ? first : check.look(1040L, seen);
    }

    @Test
    void aPackWithFoodAndWaterStartsNoRoamingJourney() {
        assertFalse(checked(true, true).isAny());
        // Its water memory was empty only because it had just drunk: the second look finds the water.
        JourneyPolicy.PackCheck check = new JourneyPolicy.PackCheck();
        assertNull(check.look(1000L, JourneyPolicy.Missing.of(true, false, true)), "no answer after one look");
        JourneyPolicy.Missing second = check.look(1040L, JourneyPolicy.Missing.of(true, true, true));
        assertNotNull(second);
        assertFalse(second.isAny());
    }

    @Test
    void aPackThatLacksWaterOrFoodMayStartOne() {
        assertEquals(new JourneyPolicy.Missing(true, false), checked(false, true));
        assertEquals(new JourneyPolicy.Missing(false, true), checked(true, false));
        assertEquals(new JourneyPolicy.Missing(true, true), checked(false, false));

        JourneyPolicy.Missing water = new JourneyPolicy.Missing(true, false);
        JourneyPolicy.PackCheck check = new JourneyPolicy.PackCheck();
        assertNull(check.look(1000L, water));
        assertNull(check.look(1020L, water), "the second look counts only 40 ticks later");
        assertEquals(water, check.look(1040L, water));

        // Another thing is missing at the second look: that thing needs a second look of its own.
        assertNull(check.look(2000L, water));
        assertNull(check.look(2040L, new JourneyPolicy.Missing(false, true)));
        assertEquals(new JourneyPolicy.Missing(false, true), check.look(2080L, new JourneyPolicy.Missing(false, true)));

        // A look of long ago says nothing about this place.
        assertNull(check.look(3000L, water));
        assertNull(check.look(3500L, water));
        assertEquals(water, check.look(3540L, water));
    }

    @Test
    void aPackOnItsWayStopsOnlyWhenNothingOfItIsMissingAnyMore() {
        JourneyPolicy.Missing both = new JourneyPolicy.Missing(true, true);
        assertTrue(both.isStillMissing(true, false));
        assertTrue(both.isStillMissing(false, true));
        assertFalse(both.isStillMissing(true, true));
        assertFalse(new JourneyPolicy.Missing(true, false).isStillMissing(true, false), "it set off for water only");
    }

    @Test
    void whenTheReachIsNotLoadedNothingIsMissing() {
        assertFalse(JourneyPolicy.Missing.of(false, false, false).isAny());
        assertTrue(JourneyPolicy.Missing.of(true, false, false).isAny());
    }

    @Test
    void afterACheckOfAPackTheNextJourneyIsDueAfterANormalInterval() {
        assertEquals(3400L, JourneyPolicy.nextJourneyAfterPackCheck(1000L, 0D));
        long latest = JourneyPolicy.nextJourneyAfterPackCheck(1000L, 0.9999D);
        assertTrue(latest >= 6999L && latest <= 7000L, "was " + latest);
    }

    @Test
    void theHerdClosesUpForOneHundredToFourHundredTicks() {
        assertFalse(JourneyPolicy.closeUpIsOver(99L, 0), "at least 100 ticks");
        assertTrue(JourneyPolicy.closeUpIsOver(100L, 0));
        assertFalse(JourneyPolicy.closeUpIsOver(399L, 1), "one member is late");
        assertTrue(JourneyPolicy.closeUpIsOver(400L, 1));
    }

    @Test
    void theLeaderWalksInlandUntilTheWholeHerdHasRoom() {
        assertFalse(JourneyPolicy.isFarEnoughInland(9.9D, 5D, 6D), "2 body lengths at least");
        assertTrue(JourneyPolicy.isFarEnoughInland(10D, 5D, 6D));
        assertFalse(JourneyPolicy.isFarEnoughInland(19D, 5D, 20D), "the last slot of a large herd lies in the water");
        assertFalse(JourneyPolicy.isFarEnoughInland(21.9D, 5D, 20D), "the last slot lies at the edge when the herd grows");
        assertTrue(JourneyPolicy.isFarEnoughInland(22D, 5D, 20D));
        assertEquals(16D, JourneyPolicy.blocksToWalkInland(6D, 5D, 20D), 1.0E-9D);
    }

    @Test
    void aHeadingWithNoDryWayGivesTheNextOne() {
        JourneyPolicy.StandHeight flat = (x, z) -> 64D;
        JourneyPolicy.Leg first = JourneyPolicy.chooseLeg(0D, 64D, 0D, 200D, 0D, Double.NaN, flat, 0);
        assertNotNull(first);
        assertEquals(0, first.attempt());
        JourneyPolicy.Leg second = JourneyPolicy.chooseLeg(0D, 64D, 0D, 200D, 0D, Double.NaN, flat, 1);
        assertNotNull(second);
        assertEquals(1, second.attempt());
        assertEquals(24D * Math.sin(Math.toRadians(20D)), second.z(), 1.0E-9D);
        JourneyPolicy.Leg last = JourneyPolicy.chooseLeg(0D, 64D, 0D, 200D, 0D, Double.NaN, flat, 4);
        assertNotNull(last);
        assertEquals(-24D * Math.sin(Math.toRadians(40D)), last.z(), 1.0E-9D);
        assertNull(JourneyPolicy.chooseLeg(0D, 64D, 0D, 200D, 0D, Double.NaN, flat, 5), "five headings");
        assertNull(JourneyPolicy.chooseLeg(0D, 64D, 0D, 12D, 5D, 63D, flat, 1), "a known target has one heading");
    }

    /** With turn 3 the headings are +40, -40, 0, +20 and -20 degrees. */
    @Test
    void aHeldLeaderBeginsWithTheNextHeadingAndTriesTheOthersAfterIt() {
        JourneyPolicy.StandHeight flat = (x, z) -> 64D;
        double[] degrees = {40D, -40D, 0D, 20D, -20D};
        for (int attempt = 0; attempt < degrees.length; attempt++) {
            JourneyPolicy.Leg leg = JourneyPolicy.chooseLeg(0D, 64D, 0D, 200D, 0D, Double.NaN, flat, attempt, 3);
            assertNotNull(leg);
            assertEquals(attempt, leg.attempt());
            assertEquals(24D * Math.sin(Math.toRadians(degrees[attempt])), leg.z(), 1.0E-9D, "try " + attempt);
        }
        assertNull(JourneyPolicy.chooseLeg(0D, 64D, 0D, 200D, 0D, Double.NaN, flat, 5, 3), "five headings");
    }

    @Test
    void aTurnedLegNearTheTargetIsNoLastLegAndTheTargetKeepsItsPlace() {
        for (double knownY : new double[] {63D, Double.NaN}) {
            JourneyPolicy.Leg beside = JourneyPolicy.chooseLeg(0D, 64D, 0D, 20D, 0D, knownY, (x, z) -> 63D, 0, 1);
            assertNotNull(beside);
            assertFalse(beside.last(), "the target does not move to it");
            assertEquals(20D * Math.sin(Math.toRadians(20D)), beside.z(), 1.0E-9D);
            JourneyPolicy.Leg straight = JourneyPolicy.chooseLeg(0D, 64D, 0D, 20D, 0D, knownY, (x, z) -> 63D, 4, 1);
            assertNotNull(straight);
            assertTrue(straight.last());
            assertEquals(20D, straight.x(), 1.0E-9D);
            assertEquals(63D, straight.y(), 1.0E-9D);
        }
    }

    @Test
    void aHeldLeaderNearItsTargetGoesStraightOn() {
        assertFalse(JourneyPolicy.mayTurn(10D, 5D), "the one that holds it can stand at the target");
        assertTrue(JourneyPolicy.mayTurn(10.1D, 5D));
    }

    @Test
    void aDownLeaderPausesTheJourney() {
        assertSame(JourneyPolicy.Pause.NONE, JourneyPolicy.pause(false));
        assertSame(JourneyPolicy.Pause.REST, JourneyPolicy.pause(true));
        assertEquals(2, JourneyPolicy.Pause.values().length, "NONE and REST only (item 5 removed)");
    }

    @Test
    void theHerdSpreadsOutAtNightOrWhenTheRestPassesTwentySeconds() {
        // Ruling Q1: a daytime pause up to 400 ticks keeps every slot.
        assertEquals(400, JourneyPolicy.SHORT_REST_PAUSE_TICKS);
        assertFalse(JourneyPolicy.herdSpreads(0, false, false));
        assertFalse(JourneyPolicy.herdSpreads(JourneyPolicy.SHORT_REST_PAUSE_TICKS, false, false));
        assertTrue(JourneyPolicy.herdSpreads(JourneyPolicy.SHORT_REST_PAUSE_TICKS + 1, false, false));
        assertTrue(JourneyPolicy.herdSpreads(0, true, false), "at night at once");
    }

    @Test
    void noSpreadStartsWhileTheLeaderGetsUp() {
        // Fix round 1, item 2: a ~400-tick rest passes the short pause during the 69-tick get-up.
        assertFalse(JourneyPolicy.herdSpreads(JourneyPolicy.SHORT_REST_PAUSE_TICKS + 1, false, true));
        assertFalse(JourneyPolicy.herdSpreads(0, true, true), "not even in the rest hours");
    }

    @Test
    void aSpreadMemberLiesDownAtItsSpotAtNightOrWhenItHasStaminaToGetBack() {
        assertTrue(JourneyPolicy.sleepsAtSpot(true, false, 200F, 200F), "the herd sleeps at night, tired or not");
        assertTrue(JourneyPolicy.sleepsAtSpot(false, false, 150F, 200F));
        assertFalse(JourneyPolicy.sleepsAtSpot(false, false, 200F, 200F), "a daytime rest at full stamina would end at once");
    }

    @Test
    void aSpreadMemberDoesNotLieDownOnceTheLeaderGetsUp() {
        assertFalse(JourneyPolicy.sleepsAtSpot(true, true, 100F, 200F));
        assertFalse(JourneyPolicy.sleepsAtSpot(false, true, 100F, 200F));
        assertTrue(JourneyPolicy.sleepsAtSpot(false, false, 100F, 200F));
    }

    @Test
    void aJourneyEndDescribesItsReasonDistancesAndTime() {
        JourneyPolicy.JourneyEnd end = new JourneyPolicy.JourneyEnd(new java.util.UUID(0L, 7L), JourneyPolicy.End.NO_PROGRESS,
                JourneyPolicy.Kind.ROAM, 154.24D, 52.0D, 60.31D, 1308L);
        assertEquals("ROAM journey ended NO_PROGRESS: 154.2 blocks from the target, 52.0 from the start, walked 60.3, 1308 ticks",
                end.describe());
    }

    @Test
    void theEndReasonOfAnArrivalSaysWhyTheWalkStopped() {
        assertSame(JourneyPolicy.End.ARRIVED, JourneyPolicy.endReason(3D, JourneyPolicy.Kind.ROAM, false));
        assertSame(JourneyPolicy.End.ARRIVED, JourneyPolicy.endReason(1D, JourneyPolicy.Kind.URGENT, false));
        assertSame(JourneyPolicy.End.URGENT_WALK_END, JourneyPolicy.endReason(10D, JourneyPolicy.Kind.URGENT, false));
        assertSame(JourneyPolicy.End.NO_LEG, JourneyPolicy.endReason(10D, JourneyPolicy.Kind.ROAM, true));
        assertSame(JourneyPolicy.End.NO_PROGRESS, JourneyPolicy.endReason(10D, JourneyPolicy.Kind.ROAM, false));
    }

    @Test
    void theTallyCountsCountedAndCloseFollowers() {
        JourneyPolicy.Tally tally = new JourneyPolicy.Tally();
        tally.add(5D, 4D, 10D, 0D);
        tally.add(30D, 4D, 10D, 0D);
        tally.add(5D, 4D, Double.NaN, 0D);
        assertEquals(2, tally.counted());
        assertEquals(1, tally.close());
    }
}
