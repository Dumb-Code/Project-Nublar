package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * The members of a herd by their index, the number that tells when a table of them is old, the
 * capacity that follows the species record, the news of a join, and the way back into a herd by its
 * saved id.
 */
class HerdRosterTest {
    private static final UUID A = new UUID(0L, 1L);
    private static final UUID B = new UUID(0L, 2L);
    private static final UUID C = new UUID(0L, 3L);
    private static final UUID D = new UUID(0L, 4L);

    /** What the test that runs now does with a join. A listener of the game itself never leaves. */
    private static GroupManager.@Nullable JoinListener listener;

    static {
        GroupManager.onJoin((herds, entrants, residents) -> {
            if (listener != null) {
                listener.joined(herds, entrants, residents);
            }
        });
    }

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

    @AfterEach
    void stopListening() {
        listener = null;
    }

    private HerdRoster rosterOf(UUID... members) {
        HerdRoster herd = new HerdRoster(UUID.randomUUID(), 10, 1, previous -> {});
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
        listener =
                (herds, entrants, residents) -> {
                    if (herds == this.manager) {
                        events.add(List.of(Set.copyOf(entrants), Set.copyOf(residents)));
                    }
                };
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

    // The saved herd.

    /** An animal of an old save, which holds no number of places. */
    private void putBack(UUID id, double socialFactor, UUID member) {
        putBack(id, socialFactor, 0, member);
    }

    private void putBack(UUID id, double socialFactor, int places, UUID member) {
        this.manager.putBack(
                new GroupManager.SavedHerd(id, socialFactor, places, DinoGroup.UNSET),
                member,
                this.roster,
                1000,
                1000);
    }

    @Test
    void aSavedIdMakesTheHerdAgainWithItsLimitAndTakesInMembersOverIt() {
        setSpeciesMax(2);
        UUID id = new UUID(7L, 7L);
        // 2 x 1.5 = 3. The factor of the first one counts.
        putBack(id, 1.5, D);
        putBack(id, 1, C);
        DinoGroup herd = this.manager.groupOf(D);
        assertEquals(id, herd.id());
        assertEquals(C, herd.leader(this.roster), "the strongest");
        assertTrue(this.manager.tryJoin(herd, B, this.roster));
        assertFalse(this.manager.tryJoin(herd, A, this.roster));
        putBack(id, 1, A);
        assertEquals(Set.of(A, B, C, D), herd.memberIds());
    }

    @Test
    void aMergeKeepsTheIdAndTheFactorOfTheHerdThatTakesTheOtherAndTheOldIdLeadsToIt() {
        setSpeciesMax(3);
        this.manager.createLive(A, B, 1, this.roster);
        putBack(new UUID(7L, 7L), 2, C);
        DinoGroup into = this.manager.groupOf(A);
        UUID id = into.id();
        assertTrue(this.manager.tryMerge(this.manager.groupOf(C), into, this.roster));
        assertEquals(id, into.id());
        assertEquals(1, into.socialFactor());

        putBack(new UUID(7L, 7L), 2, D);
        assertSame(into, this.manager.groupOf(D));

        // With its last member the herd and both ids go.
        List.of(A, B, C, D).forEach(this.manager::remove);
        putBack(new UUID(7L, 7L), 2, D);
        assertNotEquals(id, this.manager.groupOf(D).id());
    }

    @Test
    void aPartThatSplitsOffHasANewIdItsStrongestAsLeaderAndTheFactorOfItsOldHerd() {
        setSpeciesMax(2);
        this.manager.createLive(A, B, 2, this.roster);
        DinoGroup herd = this.manager.groupOf(A);
        this.manager.tryJoin(herd, C, this.roster);
        this.manager.tryJoin(herd, D, this.roster);

        DinoGroup own = this.manager.splitOff(herd, List.of(D, C), this.roster);
        assertNotEquals(herd.id(), own.id());
        assertEquals(Set.of(C, D), own.memberIds());
        assertEquals(Set.of(A, B), herd.memberIds());
        assertSame(own, this.manager.groupOf(C));
        assertEquals(C, own.leader(this.roster));
        assertTrue(own.leaderChanged(), "the new leader keeps the walk of a follower");
        assertEquals(A, herd.leader(this.roster));
        assertEquals(4, own.capacity(C, this.roster));
    }

    @Test
    void aMemberThatComesBackAndAPartThatSplitsOffAreNoNewcomers() {
        List<UUID> newcomers = new ArrayList<>();
        listener =
                (herds, entrants, residents) -> {
                    if (herds == this.manager) {
                        newcomers.addAll(entrants);
                    }
                };
        setSpeciesMax(4);
        UUID id = new UUID(7L, 7L);
        for (UUID animal : List.of(A, B, C)) {
            putBack(id, 1, animal);
        }
        this.manager.splitOff(this.manager.groupOf(A), List.of(B, C), this.roster);
        assertEquals(List.of(), newcomers);
        this.manager.tryJoin(this.manager.groupOf(A), D, this.roster);
        assertEquals(List.of(D), newcomers);
    }

    @Test
    void theMembersThatAreNotBackYetHoldTheirPlacesAgainstANewcomerAndAMerge() {
        setSpeciesMax(3);
        UUID id = new UUID(7L, 7L);
        putBack(id, 1, 3, A);
        DinoGroup herd = this.manager.groupOf(A);
        assertEquals(3, herd.places());
        assertFalse(this.manager.tryJoin(herd, D, this.roster), "a newcomer");

        putBack(new UUID(8L, 8L), 1, 1, D);
        assertFalse(this.manager.tryMerge(this.manager.groupOf(D), herd, this.roster));
        this.manager.remove(D);

        putBack(id, 1, 3, B);
        putBack(id, 1, 3, C);
        assertEquals(3, herd.places());
        this.manager.remove(C);
        assertTrue(this.manager.tryJoin(herd, D, this.roster), "the place of a dead member");
    }

    @Test
    void aMemberThatDiesBeforeTheRestIsBackLeavesAPlaceForANewcomer() {
        setSpeciesMax(3);
        UUID id = new UUID(7L, 7L);
        putBack(id, 1, 3, A);
        putBack(id, 1, 3, B);
        this.manager.remove(B);
        putBack(id, 1, 3, C);
        DinoGroup herd = this.manager.groupOf(A);
        assertEquals(2, herd.places());
        assertTrue(this.manager.tryJoin(herd, D, this.roster));
    }

    @Test
    void aMergeTakesOverThePlacesThatWait() {
        setSpeciesMax(4);
        putBack(new UUID(7L, 7L), 1, 2, A);
        putBack(new UUID(8L, 8L), 1, 2, C);
        DinoGroup into = this.manager.groupOf(A);
        assertTrue(this.manager.tryMerge(this.manager.groupOf(C), into, this.roster));
        assertEquals(2, into.size());
        assertEquals(4, into.places());
        assertFalse(this.manager.tryJoin(into, B, this.roster));

        putBack(new UUID(8L, 8L), 1, 2, D);
        assertEquals(3, into.size());
        assertEquals(4, into.places());
    }
}
