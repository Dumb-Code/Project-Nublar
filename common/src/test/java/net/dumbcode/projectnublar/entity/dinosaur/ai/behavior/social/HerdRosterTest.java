package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** The members of a herd by their index, and the number that tells when a table of them is old. */
class HerdRosterTest {
    private static final UUID A = new UUID(0L, 1L);
    private static final UUID B = new UUID(0L, 2L);
    private static final UUID C = new UUID(0L, 3L);
    private static final UUID D = new UUID(0L, 4L);

    private final Set<UUID> present = new HashSet<>();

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
            };

    private HerdRoster rosterOf(UUID... members) {
        HerdRoster herd = new HerdRoster(UUID.randomUUID(), 10, 1, previous -> {});
        for (UUID member : members) {
            this.present.add(member);
            herd.add(member);
        }
        return herd;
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
}
