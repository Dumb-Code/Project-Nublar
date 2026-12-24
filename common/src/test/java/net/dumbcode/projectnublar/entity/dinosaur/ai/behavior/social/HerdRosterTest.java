package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * The members of a herd by their index, the number that tells when a table of them is old, the
 * capacity that follows the species record, and the news of a join.
 */
class HerdRosterTest {
    private static final UUID A = new UUID(0L, 1L);
    private static final UUID B = new UUID(0L, 2L);
    private static final UUID C = new UUID(0L, 3L);
    private static final UUID D = new UUID(0L, 4L);

    private final Set<UUID> present = new HashSet<>();
    private final Map<UUID, Integer> speciesMax = new HashMap<>();
    private final GroupManager manager = new GroupManager();

    private final DinoGroup.Roster roster =
            new DinoGroup.Roster() {
                @Override
                public boolean isPresent(UUID member) {
                    return present.contains(member);
                }

                @Override
                public float dominance(UUID member) {
                    return 1 - member.getLeastSignificantBits() / 100F;
                }

                @Override
                public int groupSizeMax(UUID animal) {
                    return speciesMax.get(animal);
                }
            };

    private HerdRoster rosterOf(UUID... members) {
        HerdRoster herd = new HerdRoster(10, 1, previous -> {});
        for (UUID member : members) {
            this.present.add(member);
            herd.add(member);
        }
        return herd;
    }

    /** All animals have this maximum in their species record from now on. */
    private void setSpeciesMax(int groupSizeMax) {
        for (UUID animal : List.of(A, B, C, D)) {
            this.present.add(animal);
            this.speciesMax.put(animal, groupSizeMax);
        }
    }

    @Test
    void eachMemberKeepsAnIndexOfItsOwnThroughJoinsAndLeaves() {
        HerdRoster herd = rosterOf(A, B, C, D);
        herd.remove(B);
        assertEquals(-1, herd.indexOf(B));
        Set<Integer> indexes = Set.of(herd.indexOf(A), herd.indexOf(C), herd.indexOf(D));
        assertEquals(Set.of(0, 1, 2), indexes);
        assertEquals(Set.of(A, C, D), herd.memberIds());

        herd.add(B);
        assertEquals(3, herd.indexOf(B));
        assertEquals(4, herd.size());
    }

    @Test
    void theVersionRisesWithEachJoinAndEachLeaveAndWithNothingElse() {
        HerdRoster herd = rosterOf(A);
        int before = herd.version();
        herd.add(B);
        assertEquals(before + 1, herd.version());
        herd.add(B);
        herd.remove(C);
        assertEquals(before + 1, herd.version(), "no member came or went");
        herd.remove(B);
        assertEquals(before + 2, herd.version());
    }

    @Test
    void theVersionRisesWhenAMemberUnloadsAndWhenItLoadsAgain() {
        HerdRoster herd = rosterOf(A, B, C);
        int before = herd.version();
        herd.noteLoaded(10, this.roster);
        assertEquals(before, herd.version(), "all three are loaded since they joined");

        this.present.remove(C);
        herd.noteLoaded(10, this.roster);
        assertEquals(before, herd.version(), "one look per tick");
        herd.noteLoaded(11, this.roster);
        assertEquals(before + 1, herd.version());
        herd.noteLoaded(12, this.roster);
        assertEquals(before + 1, herd.version());

        // C gets the index of B, and its state goes with it.
        herd.remove(B);
        int afterLeave = herd.version();
        herd.noteLoaded(13, this.roster);
        assertEquals(afterLeave, herd.version());
        this.present.add(C);
        herd.noteLoaded(14, this.roster);
        assertNotEquals(afterLeave, herd.version());
    }

    @Test
    void aRaisedMaximumLetsANewcomerInAndALoweredOneKeepsTheMembers() {
        setSpeciesMax(2);
        this.manager.createLive(A, B, 1, this.roster);
        DinoGroup herd = this.manager.groupOf(A);
        assertFalse(this.manager.tryJoin(herd, C, this.roster));

        setSpeciesMax(3);
        assertTrue(this.manager.tryJoin(herd, C, this.roster));

        setSpeciesMax(2);
        assertFalse(this.manager.tryJoin(herd, D, this.roster));
        assertEquals(3, herd.size());
    }

    @Test
    void theFactorOfTheFounderCountsAlsoWhenItIsAway() {
        setSpeciesMax(2);
        // 2 x 1.5 = 3.
        this.manager.createLive(A, B, 1.5, this.roster);
        this.present.remove(A);
        DinoGroup herd = this.manager.groupOf(A);
        assertTrue(this.manager.tryJoin(herd, C, this.roster));
        assertFalse(this.manager.tryJoin(herd, D, this.roster));
    }

    @Test
    void aMergeReadsTheMaximumOfThatMoment() {
        setSpeciesMax(2);
        this.manager.createLive(A, B, 1, this.roster);
        this.manager.createLive(C, D, 1, this.roster);
        DinoGroup into = this.manager.groupOf(A);
        DinoGroup from = this.manager.groupOf(C);
        assertFalse(this.manager.tryMerge(from, into, this.roster));

        setSpeciesMax(4);
        assertTrue(this.manager.tryMerge(from, into, this.roster));
        assertEquals(4, into.size());
    }

    @Test
    void aNewGroupAJoinAndAMergeGiveOneEventEachAndARefusedJoinGivesNone() {
        List<List<Set<UUID>>> events = new ArrayList<>();
        // The listeners are one list for all levels, so this one hears its own manager only.
        GroupManager.onJoin(
                (herds, entrants, residents) -> {
                    if (herds == this.manager) {
                        events.add(List.of(Set.copyOf(entrants), Set.copyOf(residents)));
                    }
                });
        setSpeciesMax(3);
        this.manager.createLive(A, B, 1, this.roster);
        DinoGroup herd = this.manager.groupOf(A);
        assertEquals(List.of(List.of(Set.of(A, B), Set.of(A, B))), events);

        events.clear();
        assertTrue(this.manager.tryJoin(herd, C, this.roster));
        assertEquals(List.of(List.of(Set.of(C), Set.of(A, B))), events);

        events.clear();
        assertFalse(this.manager.tryJoin(herd, D, this.roster));
        this.manager.remove(B);
        this.manager.remove(C);
        assertEquals(List.of(), events);

        this.manager.createLive(C, D, 1, this.roster);
        events.clear();
        assertTrue(this.manager.tryMerge(this.manager.groupOf(C), herd, this.roster));
        assertEquals(List.of(List.of(Set.of(C, D), Set.of(A))), events);
    }
}
