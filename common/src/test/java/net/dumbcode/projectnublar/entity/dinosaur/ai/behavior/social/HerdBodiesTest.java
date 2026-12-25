package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Unit tests of the part of one herd in the snapshot of the level. */
class HerdBodiesTest {
    private static final double EPSILON = 1.0E-9;

    /** All animals are loaded, and the one with the lowest id is the strongest. */
    private static final DinoGroup.Roster ROSTER =
            new DinoGroup.Roster() {
                @Override
                public boolean isPresent(UUID member) {
                    return true;
                }

                @Override
                public float dominance(UUID member) {
                    return 1F / member.getLeastSignificantBits();
                }
            };

    private static UUID id(long n) {
        return new UUID(0, n);
    }

    private static DinoGroup herdOf(long... members) {
        DinoGroup herd = new DinoGroup(20);
        for (long member : members) {
            herd.add(id(member), ROSTER);
        }
        return herd;
    }

    private static void add(LevelBodies level, DinoGroup herd, int id, double x) {
        level.add(TrunkGapTest.body(id, herd, TrunkGapTest.GALLIMIMUS, 1, x, 2 * x, 0));
    }

    private static List<UUID> idsOf(HerdBodies part) {
        List<UUID> ids = new ArrayList<>();
        for (int i = 0; i < part.count(); i++) {
            ids.add(part.id(i));
        }
        return ids;
    }

    @Test
    void aHerdsPartHoldsOnlyItsOwnMembersInRankOrder() {
        DinoGroup herd = herdOf(1, 2, 3, 4, 5);
        herd.setTravelOrder(List.of(id(4), id(2)));
        DinoGroup other = herdOf(11, 12);
        LevelBodies level = new LevelBodies();
        level.begin(1);
        // Member 5 is not loaded, and member 3 has no place in the travel order.
        add(level, herd, 2, 20);
        add(level, other, 11, 0);
        add(level, herd, 3, 30);
        add(level, herd, 4, 40);
        add(level, other, 12, 1);
        add(level, herd, 1, 10);

        HerdBodies part = level.partOf(herd);
        assertEquals(List.of(id(1), id(4), id(2), id(3)), idsOf(part));
        assertEquals(40, part.x(1), EPSILON);
        assertEquals(80, part.z(1), EPSILON);
        assertEquals(1, part.indexOf(id(4)));
        assertEquals(-1, part.indexOf(id(5)));
        assertEquals(-1, part.indexOf(id(11)));
        assertEquals(List.of(id(11), id(12)), idsOf(level.partOf(other)));
    }

    @Test
    void theHerdKeepsItsPartForTheTickAndGetsANewOneInTheNextTick() {
        DinoGroup herd = herdOf(1, 2);
        LevelBodies level = new LevelBodies();
        level.begin(1);
        add(level, herd, 1, 0);
        add(level, herd, 2, 5);
        HerdBodies part = level.partOf(herd);
        assertEquals(1, part.tick());
        assertSame(part, level.partOf(herd));
        assertSame(part, herd.bodies());

        level.begin(2);
        add(level, herd, 2, 6);
        level.partOf(herd);
        assertEquals(2, part.tick());
        assertEquals(List.of(id(2)), idsOf(part));
        assertEquals(6, part.x(0), EPSILON);
    }

    @Test
    void thePartGrowsWithTheHerd() {
        DinoGroup herd = herdOf(1);
        LevelBodies level = new LevelBodies();
        level.begin(1);
        add(level, herd, 1, 1);
        for (int i = 2; i <= 20; i++) {
            herd.add(id(i), ROSTER);
            add(level, herd, i, i);
        }
        HerdBodies part = level.partOf(herd);
        assertEquals(20, part.count());
        assertEquals(id(20), part.id(19));
    }

    @Test
    void onlyTheLeaderGetsARestingMemberUpAndNeverDuringTheSitDown() {
        // P12b fix round 1: a member that is up always answers a make-way ask.
        assertTrue(HerdBodies.answersMakeWay(false, false, false));
        assertTrue(HerdBodies.answersMakeWay(false, false, true));
        // A resting member: only the leader's ask gets it up (the leader walks a vanilla path that
        // cannot go round it).
        assertTrue(HerdBodies.answersMakeWay(false, true, true));
        assertFalse(
                HerdBodies.answersMakeWay(false, true, false),
                "a follower's ask never gets a resting member up");
        // Sitting down (the ~69-tick sit phase): nobody gets it up; the leader's wait is bounded by
        // the sit phase.
        assertFalse(HerdBodies.answersMakeWay(true, false, true));
        assertFalse(HerdBodies.answersMakeWay(true, false, false));
        assertFalse(HerdBodies.answersMakeWay(true, true, true));
    }

    @Test
    void anUnstackHasFortyTicksAndAtMostAHalfTurnMore() {
        assertFalse(CrowdRelief.isOver(40, 0, CrowdRelief.UNSTACK_MAX_TICKS));
        assertTrue(CrowdRelief.isOver(41, 0, CrowdRelief.UNSTACK_MAX_TICKS));
        assertFalse(CrowdRelief.isOver(55, 15, CrowdRelief.UNSTACK_MAX_TICKS));
        assertFalse(CrowdRelief.isOver(125, 125, CrowdRelief.UNSTACK_MAX_TICKS));
        assertTrue(
                CrowdRelief.isOver(126, 126, CrowdRelief.UNSTACK_MAX_TICKS),
                "it turns all the time");
    }

    @Test
    void aSideStepWithNoHeadingTriesTheOtherSideNext() {
        // It stands 0.5 beside the line, has to be 2.2 beside it, and has room on both sides.
        assertFalse(CrowdRelief.stepsAcross(null, 1.7F, 2.7F, 0.5, 1.7), "its own side first");
        assertTrue(CrowdRelief.stepsAcross(CrowdRelief.Side.OWN, 1.7F, 2.7F, 0.5, 1.7));
        assertFalse(CrowdRelief.stepsAcross(CrowdRelief.Side.ACROSS, 1.7F, 2.7F, 0.5, 1.7));
        // With a wall right beyond the line there is no other side.
        assertFalse(CrowdRelief.stepsAcross(CrowdRelief.Side.OWN, 1.7F, 0.5F, 0.5, 1.7));
    }

    @Test
    void aFollowerAsksAnAnimalOfAnotherHerdAsSoonAsALeaderDoes() {
        assertEquals(20, CrowdRelief.askAfterTicks(false, false));
        assertEquals(10, CrowdRelief.askAfterTicks(false, true));
        assertEquals(10, CrowdRelief.askAfterTicks(true, false));
    }
}
