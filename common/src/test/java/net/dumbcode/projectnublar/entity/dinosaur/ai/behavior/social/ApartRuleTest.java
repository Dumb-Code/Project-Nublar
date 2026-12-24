package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;

import it.unimi.dsi.fastutil.objects.Object2LongMap;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The parts of a herd that stay apart. The members are the numbers 1 to 9, which are also the order
 * of their ids. Each test gives their places along one line and looks at the herd.
 */
class ApartRuleTest {
    private static final long START = 1_000_000;

    /** So many bodies of no member stand far away that a search reads the cells, not all bodies. */
    private static final int FAR_BODIES = 200;

    /** The places of the loaded members, on the x axis. */
    private final Map<Integer, Double> places = new TreeMap<>();

    /** What the members save: the game time since which they are apart. */
    private final Map<Integer, Long> stamps = new TreeMap<>();

    /** The members of the parts that became herds of their own at the last look. */
    private final Set<Set<Integer>> ownHerds = new HashSet<>();

    @BeforeEach
    void clear() {
        this.places.clear();
        this.stamps.clear();
        this.ownHerds.clear();
    }

    private static UUID id(int member) {
        return new UUID(0, member);
    }

    private static int member(UUID id) {
        return (int) id.getLeastSignificantBits();
    }

    private void place(int member, double x) {
        this.places.put(member, x);
    }

    /** Looks at the herd as {@link GroupManager} does, and does what the answer says. */
    private void look(int leader, long now) {
        LevelBodies bodies = new LevelBodies();
        bodies.begin(now);
        Object2LongMap<UUID> apartSince = new Object2LongOpenHashMap<>();
        this.places.forEach(
                (member, x) -> {
                    bodies.add(TrunkGapTest.gallimimus(member, x, 0, 0));
                    apartSince.put(
                            id(member), this.stamps.getOrDefault(member, ApartRule.NO_STAMP));
                });
        for (int i = 0; i < FAR_BODIES; i++) {
            bodies.add(TrunkGapTest.gallimimus(1000 + i, 5000 + 10 * i, 5000, 0));
        }
        ApartRule.Verdict verdict = ApartRule.look(bodies, apartSince, id(leader), now);
        verdict.rejoined().forEach(id -> this.stamps.remove(member(id)));
        verdict.strayed().forEach(id -> this.stamps.put(member(id), now));
        this.ownHerds.clear();
        verdict.ownHerds().forEach(
                part -> {
                    Set<Integer> members = new HashSet<>();
                    part.forEach(id -> members.add(member(id)));
                    this.ownHerds.add(members);
                });
    }

    // The parts.

    @Test
    void aChainOfThirtyBlockGapsIsOneGroupAndAGapOfThirtyThreeMakesTwo() {
        place(1, 0);
        place(2, 30);
        place(3, 60);
        place(4, 90);
        look(1, START);
        assertEquals(Map.of(), this.stamps);

        place(4, 93);
        look(1, START);
        assertEquals(Map.of(4, START), this.stamps);
    }

    /** They stand in the cells 0 and 4 of the grid. */
    @Test
    void twoMembersAtSevenPointNineAndThirtyNineAreOneGroup() {
        place(1, 7.9);
        place(2, 39);
        look(1, START);
        assertEquals(Map.of(), this.stamps);

        // 32.1 blocks from member 1.
        place(2, 40);
        look(1, START);
        assertEquals(Map.of(2, START), this.stamps);
    }

    // The main body.

    @Test
    void ofTwoGroupsWithNoStampTheOneWithoutTheLeaderGetsIt() {
        place(1, 0);
        place(2, 5);
        place(3, 10);
        place(4, 100);
        // The leader counts before the larger part and the lowest id.
        look(4, START);
        assertEquals(Map.of(1, START, 2, START, 3, START), this.stamps);
    }

    @Test
    void aLoneGroupWithAnUnstampedMemberLosesItsStamps() {
        this.stamps.put(1, START);
        this.stamps.put(2, START + 7);
        place(1, 0);
        place(2, 5);
        place(3, 10);
        look(1, START + 200);
        assertEquals(Map.of(), this.stamps);
    }

    @Test
    void aStampedGroupKeepsItsStampsWhenOneOfItBecomesTheLeader() {
        this.stamps.put(1, START);
        this.stamps.put(2, START);
        place(1, 0);
        place(2, 5);
        // Nobody else is loaded.
        look(1, START + 200);
        assertEquals(Map.of(1, START, 2, START), this.stamps);

        // Its leader stays when the others are back.
        place(3, 100);
        look(1, START + 400);
        assertEquals(Map.of(1, START, 2, START), this.stamps);
    }

    @Test
    void withTheLeaderInAStampedGroupTheLargerOfTwoUnstampedGroupsIsTheMainBody() {
        this.stamps.put(1, START);
        place(1, 0);
        place(2, 100);
        place(3, 200);
        place(4, 205);
        look(1, START + 200);
        assertEquals(Map.of(1, START, 2, START + 200), this.stamps);
    }

    @Test
    void equalUnstampedGroupsGoByTheLowestMemberId() {
        this.stamps.put(1, START);
        place(1, 0);
        place(3, 100);
        place(4, 105);
        place(5, 200);
        place(2, 205);
        look(1, START + 200);
        assertEquals(Map.of(1, START, 3, START + 200, 4, START + 200), this.stamps);
    }

    @Test
    void theMainBodyIsTheSameInEitherLoadOrder() {
        Map<Integer, Long> expected =
                Map.of(1, START, 2, START, 3, START + 400, 4, START + 400);
        for (boolean isMainBodyFirst : new boolean[] {true, false}) {
            clear();
            this.stamps.put(1, START);
            this.stamps.put(2, START);
            place(1, 0);
            place(2, 5);
            placeParts(isMainBodyFirst, !isMainBodyFirst);
            look(1, START + 200);
            assertEquals(Map.of(1, START, 2, START), this.stamps, "one part is loaded");
            placeParts(true, true);
            look(1, START + 400);
            assertEquals(expected, this.stamps, "main body first: " + isMainBodyFirst);
        }
    }

    /** The main body, 5 to 7, and a smaller part with a lower id, 3 and 4. */
    private void placeParts(boolean isMainBodyLoaded, boolean isOtherLoaded) {
        if (isMainBodyLoaded) {
            place(5, 100);
            place(6, 105);
            place(7, 110);
        }
        if (isOtherLoaded) {
            place(3, 200);
            place(4, 205);
        }
    }

    // A herd of its own.

    @Test
    void at71999TicksNothingSplitsAndAt72000TheGroupIsItsOwnHerd() {
        this.stamps.put(2, START);
        this.stamps.put(3, START);
        place(1, 0);
        place(2, 100);
        place(3, 105);
        look(1, START + 71_999);
        assertEquals(Set.of(), this.ownHerds);
        look(1, START + 72_000);
        assertEquals(Set.of(Set.of(2, 3)), this.ownHerds);
    }

    @Test
    void aGroupSplitsOnlyWhenEveryMemberOfItIsDue() {
        this.stamps.put(2, START);
        this.stamps.put(3, START + 1);
        this.stamps.put(4, START);
        place(1, 0);
        place(2, 100);
        place(3, 105);
        place(4, 200);
        look(1, START + 72_000);
        assertEquals(Set.of(Set.of(4)), this.ownHerds);
        assertEquals(START + 1, this.stamps.get(3), "a stamp of the group that waits");
        look(1, START + 72_001);
        assertEquals(Set.of(Set.of(2, 3), Set.of(4)), this.ownHerds);

        // One with no stamp beside it: the group is no part that stays apart.
        this.stamps.remove(3);
        look(1, START + 72_001);
        assertEquals(Set.of(Set.of(4)), this.ownHerds);
    }
}
