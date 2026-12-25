package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.Companion.Candidate;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.Companion.Link;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Unit tests of the rules of two young companions: who is picked, and when the link ends. */
class CompanionTest {
    /** One day of the game, the default of {@code companion.apart_ticks}. */
    private static final int APART_TICKS = 24_000;

    private static final UUID COMPANION = new UUID(0, 7);

    /** The farthest one is the nearest in age, and nothing else speaks for it. */
    @Test
    void theLeastGrowthGapWins() {
        Candidate closestInAge = new Candidate(new UUID(0, 1), 0.02, false, false, 200);
        Candidate linkedBack = new Candidate(new UUID(0, 2), 0.03, true, true, 1);
        Candidate nearest = new Candidate(new UUID(0, 3), 0.2, false, true, 0.5);

        assertEquals(
                List.of(closestInAge, linkedBack, nearest),
                List.of(nearest, linkedBack, closestInAge).stream()
                        .sorted(Candidate.BEST_FIRST)
                        .toList());
    }

    /** Twins: first the one that has this young already, then one of its herd, then the nearest. */
    @Test
    void anEqualGapGoesByTheLinkThenTheHerdThenTheDistance() {
        Candidate linkedBack = new Candidate(new UUID(0, 1), 0.1, true, false, 100);
        Candidate ofSameHerd = new Candidate(new UUID(0, 2), 0.1, false, true, 50);
        Candidate near = new Candidate(new UUID(0, 3), 0.1, false, false, 4);
        Candidate far = new Candidate(new UUID(0, 4), 0.1, false, false, 9);

        assertEquals(
                List.of(linkedBack, ofSameHerd, near, far),
                List.of(far, near, ofSameHerd, linkedBack).stream()
                        .sorted(Candidate.BEST_FIRST)
                        .toList());
    }

    /** In the block of its place the walk is over, also 1.3 blocks from the place itself. */
    @Test
    void aYoungInTheBlockOfItsPlaceHasArrived() {
        Vec3 place = new Vec3(10.05, 64, -3.95);
        assertTrue(Companion.isAtRestPlace(new Vec3(10.95, 64, -3.05), place), "the far corner");
        assertTrue(Companion.isAtRestPlace(new Vec3(9.4, 64, -3.95), place), "near, next block");
        assertFalse(Companion.isAtRestPlace(new Vec3(9.2, 64, -3.95), place), "0.85 blocks away");
        assertFalse(Companion.isAtRestPlace(new Vec3(11.05, 64, -3.95), place), "one block east");
        assertTrue(Companion.isAtRestPlace(new Vec3(10.05, 65, -3.95), place), "on a step");
        assertFalse(Companion.isAtRestPlace(new Vec3(10.05, 67, -3.95), place), "a floor above");
    }

    @Test
    void theLinkEndsPastHalfGrown() {
        assertTrue(Companion.areYoung(0.5, 0.5), "both half grown");
        assertTrue(Companion.areYoung(0, 0.5), "a hatchling and a half-grown one");
        assertFalse(Companion.areYoung(0.501, 0.2), "it is past half grown itself");
        assertFalse(Companion.areYoung(0.2, 0.501), "its companion is past half grown");
    }

    /** The time counts from the first check apart, and a check together starts it anew. */
    @Test
    void theLinkEndsAfterTheApartTimeInGameTime() {
        Link together = Link.to(COMPANION);
        assertSame(together, together.after(true, 5_000, APART_TICKS), "nothing changed");

        Link apart = together.after(false, 10_000, APART_TICKS);
        assertEquals(new Link(COMPANION, 10_000), apart);
        assertSame(apart, apart.after(false, 10_020, APART_TICKS), "the time stays");
        assertSame(apart, apart.after(false, 33_999, APART_TICKS), "one tick before the end");
        assertNull(apart.after(false, 34_000, APART_TICKS), "one day apart");
        assertNull(apart.after(false, 500_000, APART_TICKS), "after days in unloaded land");

        assertEquals(together, apart.after(true, 33_999, APART_TICKS), "together again");
        assertNull(apart.after(true, 34_000, APART_TICKS), "near again after one day");
        assertEquals(
                new Link(COMPANION, 40_000),
                together.after(false, 40_000, APART_TICKS),
                "the second time apart starts anew");

        Link damaged = new Link(COMPANION, 9_000_000);
        assertEquals(new Link(COMPANION, 40_000), damaged.after(false, 40_000, APART_TICKS));
    }

    /**
     * Three young that walk beside each other in a ring, and a fourth one that is linked to one of
     * them. The search along the links has to end, and the fourth one goes beside nobody.
     */
    @Test
    void aRingOfThreeCompanionsEndsTheSearch() {
        Map<String, String> ring = Map.of("a", "b", "b", "c", "c", "a");

        assertTrue(
                assertTimeoutPreemptively(
                        Duration.ofSeconds(5), () -> Companion.leadsBack("a", "d", ring::get)),
                "a ring");
    }

    @Test
    void aRowOfCompanionsLeadsBackOnlyToAnAnimalInIt() {
        Map<String, String> row = Map.of("a", "b", "b", "c");

        assertTrue(Companion.leadsBack("a", "c", row::get), "the last one of the row");
        assertTrue(Companion.leadsBack("a", "a", row::get), "the first one");
        assertFalse(Companion.leadsBack("a", "d", row::get), "one that is not in the row");
    }

    /** 1 is the right side of the companion and -1 the left one. */
    @Test
    void theNearerSideWinsAndASideThatIsTakenNeedsABlockMore() {
        assertEquals(1, Companion.nearerSide(4.1, 4, 0), "right is a little nearer");
        assertEquals(-1, Companion.nearerSide(4, 4.1, 0), "left is a little nearer");
        assertEquals(-1, Companion.nearerSide(4.9, 4, -1), "it walks at the left side");
        assertEquals(1, Companion.nearerSide(5, 4, -1), "right is a whole block nearer");
    }

    /** The hard minimum and half a block, with the smaller minimum beside a body that lies. */
    @Test
    void theSideLiesHalfABlockOutsideTheHardMinimum() {
        assertEquals(2.5, CalfDistance.beside(1.25, 0.75, false), 1.0E-9);
        assertEquals(2, CalfDistance.beside(1.25, 0.75, true), 1.0E-9);
    }
}
