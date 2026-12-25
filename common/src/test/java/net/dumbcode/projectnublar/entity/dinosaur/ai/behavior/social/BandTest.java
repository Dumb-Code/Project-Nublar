package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.util.DebugFlags;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

/** The bands and slots of a travelling herd of adult Gallimimus, on a straight trail along x. */
class BandTest {
    private static final double EPSILON = 1.0E-9;

    /** The rule of the Gallimimus file. */
    private static final Band.Rule RULE = new Band.Rule(24, 12, 12);

    private static final double OPEN_PITCH = 4.18;
    private static final double TIGHT_PITCH = 2.8;

    /** From the lead animal of a full band to its last row: rows of 2, 3, 3 and 3. */
    private static final int ROWS_OF_A_BAND = 4;

    private static final double HEAD = 200;
    private static final float OPEN_ROOM = 5.5F;

    private final Set<UUID> loaded = new HashSet<>();
    private final Map<UUID, Vec3> places = new HashMap<>();
    private final List<UUID> followers = new ArrayList<>();
    private final Map<UUID, Double> sizeRatios = new HashMap<>();
    private final Herd herd = new Herd();
    private final DinoGroup group = new DinoGroup(100);
    private long now;

    /** The animals of the test. One with no place here does not walk along. */
    private final class Herd implements DinoGroup.Roster, TravelOrder.Members {
        private final TravelOrder.Size size =
                new TravelOrder.Size(gallimimus(), 1, 0.80, Double.NaN, Double.NaN);

        @Override
        public boolean isPresent(UUID member) {
            return loaded.contains(member);
        }

        @Override
        public float dominance(UUID member) {
            return -member.getLeastSignificantBits();
        }

        @Override
        public TravelOrder.Size sizeOf(UUID member, TravelOrder.@Nullable Size last) {
            return sizeRatios.containsKey(member) ? sized(sizeRatios.get(member)) : this.size;
        }

        @Override
        public boolean walksAlong(UUID member) {
            return places.containsKey(member);
        }

        @Override
        public double x(UUID member) {
            return places.get(member).x;
        }

        @Override
        public double z(UUID member) {
            return places.get(member).z;
        }
    }

    private static TravelOrder.Size sized(double ratio) {
        return new TravelOrder.Size(gallimimus(), ratio, 0.80 * ratio, Double.NaN, Double.NaN);
    }

    private static BodySpine gallimimus() {
        BodySpine.TrunkBox trunk = new BodySpine.TrunkBox(0, 0.81, 1.32, 2.39);
        return new BodySpine(2.20, 1.23, 0.40, 2.95, 0.40, trunk, trunk);
    }

    private UUID join(long id) {
        UUID member = new UUID(0, id);
        this.loaded.add(member);
        this.group.add(member, this.herd);
        return member;
    }

    /** A herd of so many animals on a journey: the leader and the followers in travel order. */
    private UUID travel(int animals, JourneyPolicy.Kind kind, float room) {
        UUID leader = this.join(0);
        for (int i = 1; i < animals; i++) {
            this.followers.add(this.join(i));
        }
        this.group.startJourney(kind, 400, 64, 0, this.followers, 0);
        for (int x = 0; x <= HEAD; x++) {
            this.group.trail().setRoom(this.group.trail().record(x, 64, 0), room, room);
        }
        this.layOut();
        return leader;
    }

    private void layOut() {
        this.group.refreshLayout(++this.now, RULE, this.herd);
    }

    private double arcOf(int follower) {
        return this.group.targetArcOf(this.followers.get(follower));
    }

    @Test
    void aHerdAtItsLimitIsOneBand() {
        this.travel(24, JourneyPolicy.Kind.ROAM, OPEN_ROOM);
        assertEquals(1, this.group.bandCount());
        assertEquals(HEAD - 8 * OPEN_PITCH, this.arcOf(22), EPSILON, "2 and 7 x 3 followers");
    }

    @Test
    void thirtySixWithABandSizeOfTwelveAreThreeBands() {
        UUID leader = this.travel(36, JourneyPolicy.Kind.ROAM, OPEN_ROOM);
        assertEquals(3, this.group.bandCount());
        assertEquals(0, this.group.bandOf(leader));
        for (int i = 0; i < 35; i++) {
            int band = i < 11 ? 0 : i < 23 ? 1 : 2;
            assertEquals(band, this.group.bandOf(this.followers.get(i)), "follower " + i);
        }
        assertTrue(this.group.isSameBand(leader, this.followers.get(10)));
        assertFalse(this.group.isSameBand(leader, this.followers.get(11)));
        assertTrue(this.group.inLeadersBand(this.followers.get(10)));
        assertFalse(this.group.inLeadersBand(this.followers.get(11)));
    }

    @Test
    void inOpenGroundOnARelaxedJourneyTheBandsKeepTheirGap() {
        this.travel(36, JourneyPolicy.Kind.ROAM, OPEN_ROOM);
        double lastRow = HEAD - ROWS_OF_A_BAND * OPEN_PITCH;
        assertEquals(lastRow, this.arcOf(10), EPSILON);
        assertEquals(lastRow - 12 - OPEN_PITCH, this.arcOf(11), EPSILON, "the second lead animal");
        assertEquals(0, this.group.laneOffsetOf(this.followers.get(11)), EPSILON);
        assertEquals(lastRow - 12 - 2 * OPEN_PITCH, this.arcOf(12), EPSILON);
        assertEquals(this.arcOf(22) - 12 - OPEN_PITCH, this.arcOf(23), EPSILON);
        assertEquals(OPEN_PITCH, this.group.pitchOf(this.followers.get(11)), EPSILON);
    }

    @Test
    void inTightGroundAndOnAnUrgentTripTheGapIsZeroAndThePitchIsTight() {
        this.travel(36, JourneyPolicy.Kind.ROAM, 1F);
        for (int i = 0; i < 35; i++) {
            assertEquals(HEAD - (i + 1) * TIGHT_PITCH, this.arcOf(i), EPSILON, "follower " + i);
        }
        this.group.endJourney(HEAD, 64, 0);
        this.group.startJourney(JourneyPolicy.Kind.URGENT, 400, 64, 0, this.followers, 0);
        for (int x = 0; x <= HEAD; x++) {
            this.group.trail().setRoom(this.group.trail().record(x, 64, 0), OPEN_ROOM, OPEN_ROOM);
        }
        this.layOut();
        assertEquals(HEAD - TIGHT_PITCH, this.arcOf(1), EPSILON, "two abreast");
        assertEquals(HEAD - ROWS_OF_A_BAND * TIGHT_PITCH, this.arcOf(10), EPSILON);
        assertEquals(HEAD - (ROWS_OF_A_BAND + 1) * TIGHT_PITCH, this.arcOf(11), EPSILON);
    }

    @Test
    void aHerdOfOneBandKeepsItsOpenRowsOnAnUrgentTrip() {
        this.travel(12, JourneyPolicy.Kind.URGENT, OPEN_ROOM);
        assertEquals(HEAD - ROWS_OF_A_BAND * OPEN_PITCH, this.arcOf(10), EPSILON);
    }

    /** The stick says "tight everywhere" then. */
    @Test
    void theSwitchOfTheDebugStickMakesTheRowsOfOneBandTightOnAnUrgentTripToo() {
        DebugFlags.fixedTravelSpacing = true;
        try {
            this.travel(12, JourneyPolicy.Kind.URGENT, OPEN_ROOM);
        } finally {
            DebugFlags.fixedTravelSpacing = false;
        }
        assertEquals(HEAD - ROWS_OF_A_BAND * TIGHT_PITCH, this.arcOf(10), EPSILON);
    }

    /** Makes the trail narrow from one arc to another. */
    private void narrowTrail(int fromArc, int toArc) {
        for (int arc = fromArc; arc <= toArc; arc++) {
            this.group.trail().setRoom(arc % LeaderTrail.MIN_CAPACITY, 0.6F, 0.6F);
        }
    }

    /** The step from the last row ahead to the lead animal of the second band that is at an arc. */
    private double stepWithLeadAt(double arc) {
        this.places.put(this.followers.get(11), new Vec3(arc, 64, 0));
        // At the start of a journey a band takes its form at once. Here it walks already.
        for (int i = 0; i < Band.CLOSING_TICKS; i++) {
            this.layOut();
        }
        return this.arcOf(10) - this.arcOf(11);
    }

    @Test
    void aBandClosesUpWithTheWayThatItHasLeftToANarrowPlace() {
        this.travel(36, JourneyPolicy.Kind.ROAM, OPEN_ROOM);
        double open = 12 + OPEN_PITCH;
        // The trail counts as narrow from 174 on: the piece from 174 to 175 ends in the gap. The
        // band
        // is closed 2 blocks before that, at 172. It begins 1.8 x (12 + 4.18 - 2.8) = 24.08
        // earlier.
        this.narrowTrail(175, 177);
        assertEquals(open, this.stepWithLeadAt(147), 1.0E-6, "25 blocks left: open");
        assertEquals(9.467, this.stepWithLeadAt(160), 1.0E-3, "12 of 24.08 left: half closed");
        assertEquals(TIGHT_PITCH, this.stepWithLeadAt(172), 1.0E-6, "it comes in closed up");
    }

    @Test
    void whileABandClosesItsLeadNeedsTheCatchUpPaceAtMost() {
        this.travel(36, JourneyPolicy.Kind.ROAM, OPEN_ROOM);
        this.narrowTrail(175, 177);
        for (double arc = 150; arc < 172; arc++) {
            double gained = this.stepWithLeadAt(arc) - this.stepWithLeadAt(arc + 1);
            // At 0.198 blocks per tick it gains 0.110 on the leader at 0.088: 0.556 per block.
            assertTrue(gained < 0.557, "it gains " + gained + " blocks in one, at " + arc);
        }
    }

    @Test
    void noSlotJumpsWhenABandCloses() {
        this.travel(36, JourneyPolicy.Kind.ROAM, OPEN_ROOM);
        this.places.put(this.followers.get(11), new Vec3(173, 64, 0));
        this.layOut();
        this.narrowTrail(175, 177);
        double before = this.arcOf(11);
        this.layOut();
        assertEquals(13.38 / Band.CLOSING_TICKS, this.arcOf(11) - before, 1.0E-6);
    }

    @Test
    void behindANarrowPlaceTheGapComesBackByAndBy() {
        this.travel(36, JourneyPolicy.Kind.ROAM, 1F);
        this.layOut();
        for (int x = 0; x < LeaderTrail.MIN_CAPACITY; x++) {
            this.group.trail().setRoom(x, OPEN_ROOM, OPEN_ROOM);
        }
        this.layOut();
        assertTrue(this.arcOf(10) - this.arcOf(11) < 3, "the band behind does not jump back");
        for (int i = 1; i < Band.OPENING_TICKS / 2; i++) {
            this.layOut();
        }
        assertEquals(6 + 3.49, this.arcOf(10) - this.arcOf(11), 1.0E-6, "half open");
        for (int i = 0; i < Band.OPENING_TICKS / 2; i++) {
            this.layOut();
        }
        assertEquals(12 + OPEN_PITCH, this.arcOf(10) - this.arcOf(11), 1.0E-6);
    }

    @Test
    void aBandFollowsTheLastRowOfTheBandAhead() {
        this.travel(36, JourneyPolicy.Kind.ROAM, OPEN_ROOM);
        double secondSlot = HEAD - 5 * OPEN_PITCH - 12;
        double wedge = ROWS_OF_A_BAND * OPEN_PITCH;
        // The second band fell 30 blocks behind: it keeps its wedge, and the third one stays behind
        // it.
        this.places.put(this.followers.get(11), new Vec3(secondSlot - 30, 64, 2));
        this.layOut();
        assertEquals(secondSlot, this.arcOf(11), EPSILON, "its lead animal still has to catch up");
        assertEquals(secondSlot - 30 - OPEN_PITCH, this.arcOf(12), EPSILON);
        assertEquals(
                secondSlot - 30 - wedge - OPEN_PITCH - 12, this.arcOf(23), EPSILON, "third band");
        // A lead animal that is ahead of its slot does not draw its band along.
        this.places.put(this.followers.get(11), new Vec3(secondSlot + 9, 64, 0));
        this.layOut();
        assertEquals(secondSlot - OPEN_PITCH, this.arcOf(12), EPSILON);
        // One that went away for a need does not hold it either.
        this.places.remove(this.followers.get(11));
        this.layOut();
        assertEquals(secondSlot - OPEN_PITCH, this.arcOf(12), EPSILON);
    }

    @Test
    void atTheEndOfAJourneyABandHasItsOwnSlotsAlsoBehindALateLeadAnimal() {
        this.travel(36, JourneyPolicy.Kind.ROAM, OPEN_ROOM);
        double secondSlot = HEAD - 5 * OPEN_PITCH - 12;
        this.places.put(this.followers.get(11), new Vec3(secondSlot - 30, 64, 2));
        this.layOut();
        assertEquals(secondSlot - 30 - OPEN_PITCH, this.arcOf(12), EPSILON, "on the way");
        this.group.arrive(this.now);
        this.layOut();
        assertEquals(secondSlot - OPEN_PITCH, this.arcOf(12), EPSILON, "at the end");
        assertEquals(this.arcOf(22) - 12 - OPEN_PITCH, this.arcOf(23), EPSILON, "the third band");
        this.group.endJourney(HEAD, 64, 0);
        assertEquals(secondSlot - OPEN_PITCH, this.arcOf(12), EPSILON, "for the late members");
    }

    @Test
    void theColumnIsLongerWhereTheSlotsOfALateBandLieInANarrowPlace() {
        this.travel(36, JourneyPolicy.Kind.ROAM, OPEN_ROOM);
        double open = 14 * OPEN_PITCH + 2 * 12;
        assertEquals(open, this.group.columnBlocks(), EPSILON);
        // The lead animal of the second band is far behind, where the ground is wide.
        double secondSlot = HEAD - 5 * OPEN_PITCH - 12;
        this.places.put(this.followers.get(11), new Vec3(secondSlot - 60, 64, 0));
        this.layOut();
        assertEquals(open, this.group.columnBlocks(), EPSILON, "its slots count, not its place");
        // Its last three have their row at 150.4. The narrow place counts for all three, so they go
        // one behind the other.
        this.narrowTrail(150, 150);
        this.layOut();
        double threeInFile = 3 * TIGHT_PITCH - OPEN_PITCH;
        assertEquals(open + threeInFile, this.group.columnBlocks(), EPSILON);
    }

    /**
     * The leader stops where the column fits, so the slots at the end may not reach farther back.
     */
    @Test
    void theColumnOnTheWayIsAsLongAsTheSlotsAtTheEnd() {
        this.travel(12, JourneyPolicy.Kind.ROAM, OPEN_ROOM);
        this.narrowTrail((int) HEAD - 6, (int) HEAD - 3);
        this.layOut();
        double onTheWay = this.group.columnBlocks();
        this.group.arrive(this.now);
        this.layOut();
        double atTheEnd = HEAD - this.arcOf(this.followers.size() - 1);
        assertEquals(atTheEnd, onTheWay, EPSILON);
    }

    @Test
    void aMemberThatJoinsDuringTravelIsAtTheEndOfTheOrderInThatTick() {
        this.travel(3, JourneyPolicy.Kind.ROAM, OPEN_ROOM);
        UUID newcomer = this.join(50);
        this.layOut();
        assertEquals(
                List.of(this.followers.get(0), this.followers.get(1), newcomer),
                this.group.travelOrder());
        assertEquals(HEAD - 2 * OPEN_PITCH, this.group.targetArcOf(newcomer), EPSILON);
        assertEquals(3, this.group.rank(newcomer));
    }

    /** The slots of the tick are laid already when it joins. */
    @Test
    void aMemberThatJoinsAfterTheLayoutOfTheTickHasASlotInThatTickAndNoBandOpensTwice() {
        this.travel(36, JourneyPolicy.Kind.ROAM, 1F);
        for (int x = 0; x < LeaderTrail.MIN_CAPACITY; x++) {
            this.group.trail().setRoom(x, OPEN_ROOM, OPEN_ROOM);
        }
        this.layOut();
        double lead = this.arcOf(11);
        UUID newcomer = this.join(50);
        this.group.refreshLayout(this.now, RULE, this.herd);
        assertTrue(this.group.targetArcOf(newcomer) < this.arcOf(34), "it has no slot");
        assertEquals(36, this.group.rank(newcomer));
        assertEquals(lead, this.arcOf(11), EPSILON, "the bands open once in a tick");
    }

    @Test
    void theOthersKeepTheirSlotsWhenAMemberIsGoneAfterTheJourney() {
        this.travel(6, JourneyPolicy.Kind.ROAM, OPEN_ROOM);
        this.group.arrive(this.now);
        this.layOut();
        this.group.endJourney(HEAD, 64, 0);
        double[] arcs = new double[5];
        double[] lanes = new double[5];
        for (int i = 0; i < 5; i++) {
            arcs[i] = this.arcOf(i);
            lanes[i] = this.group.laneOffsetOf(this.followers.get(i));
        }
        UUID gone = this.followers.get(1);
        this.group.remove(gone);
        assertTrue(Double.isNaN(this.group.targetArcOf(gone)));
        for (int i : new int[] {0, 2, 3, 4}) {
            UUID late = this.followers.get(i);
            assertEquals(arcs[i], this.arcOf(i), EPSILON, "follower " + i);
            assertEquals(lanes[i], this.group.laneOffsetOf(late), EPSILON, "follower " + i);
            double away = this.group.blocksFromSlot(late, arcs[i] - 30, lanes[i]);
            assertEquals(30, away, EPSILON, "it has not arrived");
        }
    }

    /** Behind a fence it has no slot on a roaming journey. On a drag it may jump the fence. */
    @Test
    void aMemberThatWasCutOffGetsASlotWhenTheJourneyBecomesADrag() {
        this.travel(4, JourneyPolicy.Kind.ROAM, OPEN_ROOM);
        UUID shutIn = this.followers.getFirst();
        this.loaded.remove(shutIn);
        this.group.compareOrder();
        this.layOut();
        assertFalse(this.group.travelOrder().contains(shutIn), "it is still in the order");

        this.loaded.add(shutIn);
        this.group.becomeDrag(HEAD, 64, 0);
        this.layOut();

        assertEquals(3, this.group.rank(shutIn), "the last of the order");
        assertFalse(Double.isNaN(this.group.targetArcOf(shutIn)), "it has no slot");
    }

    @Test
    void aMemberThatTheFirstOrderLacksGetsASlotWithTheFirstLayout() {
        this.join(0);
        for (int i = 1; i <= 4; i++) {
            this.followers.add(this.join(i));
        }
        // Two joined after the snapshot from which the leader made its list.
        this.group.startJourney(
                JourneyPolicy.Kind.ROAM, 400, 64, 0, this.followers.subList(0, 2), 0);
        for (int x = 0; x <= HEAD; x++) {
            this.group.trail().setRoom(this.group.trail().record(x, 64, 0), OPEN_ROOM, OPEN_ROOM);
        }
        this.layOut();
        for (int i = 0; i < 4; i++) {
            double row = i < 2 ? 1 : 2;
            assertEquals(HEAD - row * OPEN_PITCH, this.arcOf(i), EPSILON, "follower " + i);
        }
        assertEquals(3, this.group.rank(this.followers.get(2)));
        assertEquals(
                4, this.group.rank(this.followers.get(3)), "the one that joined later comes later");
    }

    @Test
    void twoMembersThatChangePlacesHaveTheSlotsOfEachOtherInThatTick() {
        this.travel(36, JourneyPolicy.Kind.ROAM, OPEN_ROOM);
        double front = this.arcOf(4);
        double rear = this.arcOf(14);
        this.group.changePlaces(this.followers.get(4), this.followers.get(14));
        assertEquals(rear, this.arcOf(4), EPSILON);
        assertEquals(front, this.arcOf(14), EPSILON);
        assertEquals(15, this.group.rank(this.followers.get(4)));
        assertEquals(
                1, this.group.bandOf(this.followers.get(4)), "it walks with the later band now");
        this.layOut();
        assertEquals(rear, this.arcOf(4), EPSILON, "also in the next tick");
        assertEquals(front, this.arcOf(14), EPSILON);
    }

    @Test
    void aFullLastBandGetsANewBand() {
        this.travel(36, JourneyPolicy.Kind.ROAM, OPEN_ROOM);
        UUID newcomer = this.join(50);
        this.layOut();
        assertEquals(4, this.group.bandCount());
        assertEquals(3, this.group.bandOf(newcomer));
        assertEquals(this.arcOf(34) - 12 - OPEN_PITCH, this.group.targetArcOf(newcomer), EPSILON);
        // The first band lost one: nobody of the other bands moves up.
        this.group.remove(this.followers.get(3));
        this.layOut();
        assertEquals(0, this.group.bandOf(this.followers.get(10)));
        assertEquals(1, this.group.bandOf(this.followers.get(11)));
        assertEquals(3, this.group.bandOf(newcomer));
    }

    @Test
    void aHerdThatComesOverTheLimitOnTheWayIsCutIntoBandsAndBelowItIsOneAgain() {
        UUID leader = this.travel(24, JourneyPolicy.Kind.ROAM, OPEN_ROOM);
        this.followers.add(this.join(50));
        this.layOut();
        assertEquals(3, this.group.bandCount());
        for (int i = 0; i < 24; i++) {
            int band = i < 11 ? 0 : i < 23 ? 1 : 2;
            assertEquals(band, this.group.bandOf(this.followers.get(i)), "follower " + i);
        }
        this.group.remove(this.followers.remove(3));
        this.layOut();
        assertEquals(1, this.group.bandCount());
        assertTrue(this.group.isSameBand(leader, this.followers.get(22)));
        assertEquals(HEAD - 8 * OPEN_PITCH, this.arcOf(22), EPSILON, "with no gap ahead of it");
    }

    /** The leader stops in or right behind a narrow place, also with room on one side only. */
    @Test
    void atTheEndNoTwoSlotsLieAtOnePlaceBesideANarrowOne() {
        this.travel(7, JourneyPolicy.Kind.ROAM, OPEN_ROOM);
        this.group.arrive(this.now);
        float[][] rooms = {{0, 0}, {0, OPEN_ROOM}, {1.4F, OPEN_ROOM}, {1.5F, 1.5F}};
        for (float[] room : rooms) {
            for (int first = 184; first <= HEAD; first++) {
                for (int arc = 170; arc <= HEAD; arc++) {
                    boolean isNarrow = arc >= first && arc <= first + 8;
                    this.group
                            .trail()
                            .setRoom(
                                    arc % LeaderTrail.MIN_CAPACITY,
                                    isNarrow ? room[0] : OPEN_ROOM,
                                    isNarrow ? room[1] : OPEN_ROOM);
                }
                this.layOut();
                this.assertSlotsAreApart("room " + room[0] + " from " + first);
            }
        }
    }

    /**
     * A row that loses an animal to a place with less room moves, as its other animals are smaller.
     */
    @Test
    void atTheEndNoTwoSlotsOfAnimalsOfTwoSizesLieAtOnePlace() {
        double[] ratios = {1, 1, 0.6, 0.6, 1};
        for (int i = 0; i < ratios.length; i++) {
            this.sizeRatios.put(new UUID(0, i + 1), ratios[i]);
        }
        this.travel(6, JourneyPolicy.Kind.ROAM, OPEN_ROOM);
        this.group.arrive(this.now);
        for (float wide = 1; wide <= 3; wide += 0.1F) {
            for (int first = 180; first <= HEAD; first++) {
                for (int arc = 170; arc <= HEAD; arc++) {
                    float room = arc < first ? wide : 0;
                    this.group.trail().setRoom(arc % LeaderTrail.MIN_CAPACITY, room, room);
                }
                this.layOut();
                for (int i = 1; i < this.followers.size(); i++) {
                    TravelOrder.Target one = this.slotOf(i - 1);
                    TravelOrder.Target other = this.slotOf(i);
                    double apart = Math.hypot(one.x() - other.x(), one.z() - other.z());
                    assertTrue(apart > 0.5, i + " with room " + wide + " to " + first);
                }
            }
        }
    }

    private void assertSlotsAreApart(String where) {
        for (int i = 0; i < this.followers.size(); i++) {
            for (int j = i + 1; j < this.followers.size(); j++) {
                TravelOrder.Target one = this.slotOf(i);
                TravelOrder.Target other = this.slotOf(j);
                double apart = Math.hypot(one.x() - other.x(), one.z() - other.z());
                String pair = i + " and " + j + ", " + where;
                assertTrue(apart > 2, apart + " blocks apart: " + pair);
            }
        }
    }

    private TravelOrder.Target slotOf(int follower) {
        double lane = this.group.laneOffsetOf(this.followers.get(follower));
        return TravelOrder.slot(this.group.trail(), this.arcOf(follower), lane);
    }

    @Test
    void aMemberThatUnloadsAndLoadsAgainComesBackAtTheEnd() {
        this.travel(4, JourneyPolicy.Kind.ROAM, OPEN_ROOM);
        this.group.noteLoaded(this.now, this.herd);
        this.layOut();
        UUID first = this.followers.getFirst();
        this.loaded.remove(first);
        this.group.noteLoaded(this.now + 1, this.herd);
        this.layOut();
        assertEquals(this.followers.subList(1, 3), this.group.travelOrder());
        assertTrue(Double.isNaN(this.group.targetArcOf(first)));
        this.loaded.add(first);
        this.group.noteLoaded(this.now + 1, this.herd);
        this.layOut();
        assertEquals(
                List.of(this.followers.get(1), this.followers.get(2), first),
                this.group.travelOrder());
        assertFalse(Double.isNaN(this.group.targetArcOf(first)));
    }

    @Test
    void layoutGivesEachFollowerItsOwnTarget() {
        UUID leader = this.travel(4, JourneyPolicy.Kind.ROAM, OPEN_ROOM);
        for (int i = 0; i < 3; i++) {
            assertFalse(Double.isNaN(this.arcOf(i)));
            for (int j = i + 1; j < 3; j++) {
                assertFalse(
                        this.arcOf(i) == this.arcOf(j)
                                && this.group.laneOffsetOf(this.followers.get(i))
                                        == this.group.laneOffsetOf(this.followers.get(j)),
                        "two followers share a target");
            }
        }
        assertTrue(Double.isNaN(this.group.targetArcOf(leader)), "the leader has no slot");
    }

    @Test
    void slotDistanceComesFromTheLatestLayout() {
        UUID leader = this.travel(4, JourneyPolicy.Kind.ROAM, OPEN_ROOM);
        // Open ground: the first row of 2 is 4.18 behind, 1.9 to each side; the next one 8.36
        // behind.
        double firstRow = Math.sqrt(4.18 * 4.18 + 1.9 * 1.9);
        assertEquals(firstRow, this.group.slotDistanceOf(this.followers.get(0)), EPSILON);
        assertEquals(firstRow, this.group.slotDistanceOf(this.followers.get(1)), EPSILON);
        assertEquals(8.36, this.group.slotDistanceOf(this.followers.get(2)), EPSILON);
        assertTrue(Double.isNaN(this.group.slotDistanceOf(leader)), "the leader has no slot");
        this.group.setTravelOrder(this.followers);
        assertTrue(Double.isNaN(this.group.slotDistanceOf(this.followers.get(0))), "no layout yet");
    }

    @Test
    void blocksFromSlotIsTheDistanceOfTheMemberFromItsSlotAndNaNWithNone() {
        UUID leader = this.travel(4, JourneyPolicy.Kind.ROAM, OPEN_ROOM);
        UUID first = this.followers.getFirst();
        double slotX = HEAD - 4.18;
        assertEquals(0, this.group.blocksFromSlot(first, slotX, -1.9), EPSILON);
        assertEquals(5, this.group.blocksFromSlot(first, slotX - 3, -1.9 - 4), EPSILON);
        assertTrue(Double.isNaN(this.group.blocksFromSlot(leader, HEAD, 0)));
        this.group.endJourney(HEAD, 64, 0);
        assertEquals(5, this.group.blocksFromSlot(first, slotX + 3, 2.1), EPSILON, "the last slot");
        this.group.startJourney(JourneyPolicy.Kind.ROAM, 400, 64, 0, this.followers, 0);
        assertTrue(Double.isNaN(this.group.blocksFromSlot(first, slotX, 0)), "a new journey");
    }

    @Test
    void tenEvaluationsPerTickAtMost() {
        for (int i = 0; i < DinoGroup.MAX_EVALUATIONS_PER_TICK; i++) {
            assertTrue(this.group.tryEvaluate(7L, 1));
        }
        assertFalse(this.group.tryEvaluate(7L, 1));
        for (int i = 0; i < 30; i++) {
            assertTrue(this.group.tryEvaluate(8L, 3), "10 for each of the 3 bands");
        }
        assertFalse(this.group.tryEvaluate(8L, 3));
    }

    @Test
    void theRuleSaysHowManyBandsAHerdMakes() {
        assertEquals(1, RULE.bandsOf(24));
        assertEquals(3, RULE.bandsOf(25));
        assertEquals(9, RULE.bandsOf(100));
        assertEquals(1, Band.Rule.ONE_BAND.bandsOf(1000));
    }
}
