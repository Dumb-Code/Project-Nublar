package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.TestBootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The gene-data coat of each form of a variant id. */
class AnimalVariantsTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void onlyAHorseIdIsCutAtItsDot() {
        assertEquals("chestnut", AnimalVariants.coatKey("chestnut.white_dots"));
        assertEquals("chestnut", AnimalVariants.coatKey("chestnut"));
        assertEquals("red_blue", AnimalVariants.coatKey("red_blue"));
        assertEquals("pale", AnimalVariants.coatKey("minecraft:pale"));
        assertEquals("spotted.dark", AnimalVariants.coatKey("example:spotted.dark"));
    }
}
