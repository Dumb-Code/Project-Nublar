package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Unit tests of the bonds between young animals and the adults that they follow, by id. */
class HerdYoungTest {
    private final HerdYoung bonds = new HerdYoung();

    @Test
    void aYoungHasTheAdultThatItTookLast() {
        UUID young = animal(10);
        UUID first = animal(1);
        UUID second = animal(2);
        assertNull(this.bonds.adultOf(young), "it took none yet");

        this.bonds.take(young, first);
        this.bonds.take(young, first);
        assertEquals(first, this.bonds.adultOf(young));
        assertEquals(Set.of(young), youngOf(first));

        this.bonds.take(young, second);
        assertEquals(second, this.bonds.adultOf(young));
        assertEquals(Set.of(), youngOf(first));
        assertEquals(Set.of(young), youngOf(second));
    }

    @Test
    void theBondsOfAnAdultEndWhenItIsGone() {
        UUID adult = animal(1);
        UUID other = animal(2);
        this.bonds.take(animal(10), adult);
        this.bonds.take(animal(11), adult);
        this.bonds.take(animal(12), other);
        assertEquals(Set.of(animal(10), animal(11)), youngOf(adult));

        this.bonds.forget(adult);

        assertEquals(Set.of(), youngOf(adult));
        assertNull(this.bonds.adultOf(animal(10)));
        assertNull(this.bonds.adultOf(animal(11)));
        assertEquals(other, this.bonds.adultOf(animal(12)));
    }

    @Test
    void theBondOfAYoungEndsWhenItIsGoneOrGrown() {
        UUID adult = animal(1);
        this.bonds.take(animal(10), adult);
        this.bonds.take(animal(11), adult);
        this.bonds.take(animal(12), adult);
        this.bonds.take(animal(13), adult);

        this.bonds.forget(animal(10));
        this.bonds.leaveAdult(animal(13));
        this.bonds.visit(adult, id -> !id.equals(animal(11)));

        assertEquals(Set.of(animal(12)), youngOf(adult));
        assertNull(this.bonds.adultOf(animal(10)));
        assertNull(this.bonds.adultOf(animal(11)));
        assertNull(this.bonds.adultOf(animal(13)));
        assertEquals(adult, this.bonds.adultOf(animal(12)));
    }

    /** The young that a look through those of an adult meets; each one once. */
    private Set<UUID> youngOf(UUID adult) {
        Set<UUID> met = new HashSet<>();
        this.bonds.visit(
                adult,
                id -> {
                    assertTrue(met.add(id), "met two times: " + id);
                    return true;
                });
        return met;
    }

    private static UUID animal(long id) {
        return new UUID(0, id);
    }
}
