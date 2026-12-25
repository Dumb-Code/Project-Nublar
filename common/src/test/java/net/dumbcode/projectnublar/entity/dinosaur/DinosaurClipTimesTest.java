package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The states of an animal that last as long as a clip of the model that it draws. The numbers come
 * from the animation files of the mod.
 */
class DinosaurClipTimesTest {
    /** The flinch of a Tyrannosaurus: 1.4167 seconds. */
    private static final int FLINCH_TICKS = 29;

    /** The time to get up for a model with no clip for it. */
    private static final int WITHOUT_CLIP = 69;

    @BeforeAll
    static void startTheRegistries() {
        TestBootstrap.ensure();
    }

    /** The clip of the Brachiosaurus lasts 7 seconds, and that of the Tyrannosaurus 3.38. */
    @Test
    void anAnimalGetsUpInTheTimeOfTheClipOfItsModel() {
        assertEquals(140, getUpTicksOf("brachiosaurus_sorna"));
        assertEquals(140, getUpTicksOf("brachiosaurus"));
        assertEquals(68, getUpTicksOf("tyrannosaurus_rex"));
        assertEquals(WITHOUT_CLIP, getUpTicksOf("velociraptor_sorna"));
        assertEquals(WITHOUT_CLIP, getUpTicksOf("velociraptor"));
        assertEquals(WITHOUT_CLIP, getUpTicksOf("triceratops"), "its clip has no length");
    }

    private static int getUpTicksOf(String model) {
        BareDinosaur animal = BareDinosaur.make();
        animal.model = Constants.modLoc(model);
        return ((Dinosaur) animal).getUpTicks();
    }

    /**
     * An animal comes into view of a client in the middle of a flinch, so the server ends that one
     * before the client does. The next hit shows its whole flinch.
     */
    @Test
    void aFlinchThatTheServerEndsTakesNothingFromTheNextOne() {
        BareDinosaur animal = BareDinosaur.make();
        animal.setState(Dinosaur.IS_FLINCHING_STATE, true);
        tick(animal, 15);
        assertTrue(animal.isFlinching(), "the control: half a flinch");
        animal.setState(Dinosaur.IS_FLINCHING_STATE, false);
        tick(animal, 1);

        animal.setState(Dinosaur.IS_FLINCHING_STATE, true);
        tick(animal, FLINCH_TICKS);
        assertTrue(animal.isFlinching(), "the second flinch is cut short");
        tick(animal, 1);
        assertFalse(animal.isFlinching(), "the second flinch does not end");
    }

    private static void tick(Dinosaur animal, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            animal.tickFlinchAnimation();
        }
    }
}
