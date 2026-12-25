package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Unit tests of the bonds between young animals and the adults that they follow, by id. */
class HerdYoungTest {
    /** Every animal is loaded and equally dominant. */
    private static final DinoGroup.Roster ALL_PRESENT =
            new DinoGroup.Roster() {
                @Override
                public boolean isPresent(UUID member) {
                    return true;
                }

                @Override
                public float dominance(UUID member) {
                    return 0.5F;
                }
            };

    private static final int CAPACITY = 5;

    private final GroupManager herds = new GroupManager();
    private final HerdYoung bonds = new HerdYoung();

    @Test
    void aYoungBelongsToTheHerdOfItsAdultAndToNoneWithNoAdult() {
        UUID adult = animal(1);
        UUID young = animal(10);
        assertNull(this.bonds.herdOf(young, this.herds), "a young with no adult");

        this.bonds.take(young, adult);
        assertNull(this.bonds.herdOf(young, this.herds), "its adult has no herd");

        DinoGroup herd = herdOf(adult, animal(2));
        assertSame(herd, this.bonds.herdOf(young, this.herds));
        assertNull(this.herds.groupOf(young), "a young is no member");
        assertEquals(2, herd.size());

        DinoGroup other = herdOf(animal(3), animal(4));
        assertTrue(this.herds.tryMerge(herd, other, ALL_PRESENT));
        assertSame(other, this.bonds.herdOf(young, this.herds), "after the merge of its herd");

        this.herds.remove(adult);
        assertNull(this.bonds.herdOf(young, this.herds), "its adult left the herd");
    }

    @Test
    void aYoungThatTakesAnotherAdultBelongsToTheHerdOfThatOne() {
        UUID young = animal(10);
        UUID first = animal(1);
        UUID second = animal(3);
        DinoGroup herd = herdOf(first, animal(2));
        DinoGroup other = herdOf(second, animal(4));

        this.bonds.take(young, first);
        this.bonds.take(young, first);
        assertEquals(Set.of(young), youngOf(herd));

        this.bonds.take(young, second);
        assertSame(other, this.bonds.herdOf(young, this.herds));
        assertEquals(Set.of(), youngOf(herd));
        assertEquals(Set.of(young), youngOf(other));
    }

    @Test
    void theRosterForgetsAYoungThatLostItsAdult() {
        UUID adult = animal(1);
        UUID mate = animal(2);
        DinoGroup herd = herdOf(adult, mate);
        this.bonds.take(animal(10), adult);
        this.bonds.take(animal(11), adult);
        this.bonds.take(animal(12), mate);
        assertEquals(Set.of(animal(10), animal(11), animal(12)), youngOf(herd));

        // The adult is gone. Its id must not bring them back, also not in a herd.
        this.bonds.forget(adult);

        assertEquals(Set.of(animal(12)), youngOf(herd));
        assertNull(this.bonds.adultOf(animal(10)));
        assertNull(this.bonds.herdOf(animal(11), this.herds));
    }

    @Test
    void theRosterForgetsAYoungThatIsGoneOrGrown() {
        UUID adult = animal(1);
        DinoGroup herd = herdOf(adult, animal(2));
        this.bonds.take(animal(10), adult);
        this.bonds.take(animal(11), adult);
        this.bonds.take(animal(12), adult);
        this.bonds.take(animal(13), adult);

        this.bonds.forget(animal(10));
        this.bonds.leaveAdult(animal(13));
        this.bonds.visit(adult, id -> !id.equals(animal(11)));

        assertEquals(Set.of(animal(12)), youngOf(herd));
        assertNull(this.bonds.adultOf(animal(11)));
        assertNull(this.bonds.adultOf(animal(13)));
        assertEquals(adult, this.bonds.adultOf(animal(12)));
    }

    /** The ids that a look through the herd meets; each one once. */
    private Set<UUID> youngOf(DinoGroup herd) {
        Set<UUID> met = new HashSet<>();
        for (UUID member : herd.memberIds()) {
            this.bonds.visit(
                    member,
                    id -> {
                        assertTrue(met.add(id), "met two times: " + id);
                        return true;
                    });
        }
        return met;
    }

    private DinoGroup herdOf(UUID first, UUID second) {
        this.herds.create(first, second, CAPACITY, ALL_PRESENT);
        return this.herds.groupOf(first);
    }

    private static UUID animal(long id) {
        return new UUID(0, id);
    }
}
