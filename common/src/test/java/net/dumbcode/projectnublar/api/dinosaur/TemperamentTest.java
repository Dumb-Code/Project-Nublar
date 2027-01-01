package net.dumbcode.projectnublar.api.dinosaur;

import static net.dumbcode.projectnublar.api.dinosaur.Temperament.AGGRESSIVE;
import static net.dumbcode.projectnublar.api.dinosaur.Temperament.NEUTRAL;
import static net.dumbcode.projectnublar.api.dinosaur.Temperament.SCARED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The temperament of the seven shipped species, and what each temperament does. */
class TemperamentTest {
    private static final double LINE = 50;
    private static final List<String> CARNIVORES =
            List.of("tyrannosaurus_rex", "velociraptor", "dilophosaurus");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void gallimimusAndParasaurolophusAreScared() {
        for (String species : List.of("gallimimus", "parasaurolophus")) {
            assertEquals(SCARED, plantEater(species, false, 0), species);
            assertEquals(SCARED, plantEater(species, true, 0), species);
        }
        assertFalse(SCARED.fightsBack());
        assertTrue(SCARED.panicsWhenHurt());
        assertFalse(SCARED.hunts(true, true));
    }

    @Test
    void brachiosaurusAndTriceratopsAreNeutral() {
        for (String species : List.of("brachiosaurus", "triceratops")) {
            assertEquals(NEUTRAL, plantEater(species, false, 0), species);
            assertEquals(NEUTRAL, plantEater(species, true, 0), species);
        }
        assertTrue(NEUTRAL.fightsBack());
        assertFalse(NEUTRAL.panicsWhenHurt());
    }

    @Test
    void aHungryCarnivoreIsAggressiveAndAFedOneNeutral() {
        for (String species : CARNIVORES) {
            assertEquals(AGGRESSIVE, carnivore(species, true, 0), species);
            assertEquals(NEUTRAL, carnivore(species, false, 0), species);
            // Its diet lost its meat.
            assertEquals(NEUTRAL, plantEater(species, true, 0), species);
        }
        assertTrue(AGGRESSIVE.fightsBack());
        assertFalse(AGGRESSIVE.panicsWhenHurt());
        assertTrue(AGGRESSIVE.hunts(true, true));
        assertTrue(NEUTRAL.hunts(true, true));
        assertFalse(NEUTRAL.hunts(true, false));
    }

    @Test
    void aggressionAt50MakesAFedNeutralSpeciesAggressive() {
        assertEquals(AGGRESSIVE, carnivore("velociraptor", false, 50));
        assertEquals(AGGRESSIVE, plantEater("triceratops", false, 50));
        assertEquals(AGGRESSIVE, plantEater("brachiosaurus", false, 50));
        assertTrue(AGGRESSIVE.hunts(true, false));
    }

    @Test
    void aggressionAt49DoesNot() {
        assertEquals(NEUTRAL, carnivore("velociraptor", false, 49));
        assertEquals(NEUTRAL, plantEater("triceratops", false, 49));
        assertEquals(NEUTRAL, plantEater("brachiosaurus", false, 49));
    }

    @Test
    void aggressionNeverChangesAScaredSpecies() {
        assertEquals(SCARED, plantEater("gallimimus", true, 100));
        assertEquals(SCARED, plantEater("parasaurolophus", true, 100));
    }

    @Test
    void aPlantEaterNeverHuntsWhateverItsTemperament() {
        for (Temperament temperament : Temperament.values()) {
            assertFalse(temperament.hunts(false, true), temperament + ", hungry");
            assertFalse(temperament.hunts(false, false), temperament + ", fed");
        }
    }

    private static Temperament carnivore(String species, boolean hungry, double aggression) {
        return Temperament.of(standOf(species), true, hungry, aggression, LINE);
    }

    private static Temperament plantEater(String species, boolean hungry, double aggression) {
        return Temperament.of(standOf(species), false, hungry, aggression, LINE);
    }

    /** What the shipped file of a species says about a threat. */
    private static SpeciesData.FleeOrStand standOf(String species) {
        return SpeciesDataCodecTest.shipped(species).behaviour().fleeOrStand();
    }
}
