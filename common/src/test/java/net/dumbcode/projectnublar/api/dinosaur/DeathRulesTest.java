package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The death experience per species, age and limit. */
class DeathRulesTest {
    private static final int CAP = 500;

    @Test
    void theSevenAdults() {
        assertEquals(500, DeathRules.deathXp(1.56, 1, 45, true, CAP), "Tyrannosaurus");
        assertEquals(233, DeathRules.deathXp(0.67, 1, 29, true, CAP), "Velociraptor");
        assertEquals(350, DeathRules.deathXp(0.94, 1, 31, true, CAP), "Dilophosaurus");
        assertEquals(223, DeathRules.deathXp(1.2, 1, 31, false, CAP), "Gallimimus");
        assertEquals(409, DeathRules.deathXp(1.45, 1, 47, false, CAP), "Triceratops");
        assertEquals(500, DeathRules.deathXp(2.37, 1, 57, false, CAP), "Brachiosaurus");
        assertEquals(450, DeathRules.deathXp(1.63, 1, 46, false, CAP), "Parasaurolophus");
    }

    @Test
    void withAHighLimitTheLargeOnesGiveMore() {
        assertEquals(842, DeathRules.deathXp(1.56, 1, 45, true, 5_000), "Tyrannosaurus");
        assertEquals(811, DeathRules.deathXp(2.37, 1, 57, false, 5_000), "Brachiosaurus");
    }

    @Test
    void aNewbornGivesNone() {
        assertEquals(0, DeathRules.deathXp(1.56, 0, 45, true, CAP));
    }

    @Test
    void aHalfGrownTyrannosaurus() {
        assertEquals(230, DeathRules.deathXp(0.8528, 0.5, 45, true, CAP));
    }

    @Test
    void aLimitOfZeroGivesNone() {
        assertEquals(0, DeathRules.deathXp(1.56, 1, 45, true, 0));
    }
}
