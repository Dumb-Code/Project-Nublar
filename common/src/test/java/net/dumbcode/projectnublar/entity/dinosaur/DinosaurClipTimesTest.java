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

    /** The time to get up or to lie down for a model with no clip for it. */
    private static final int WITHOUT_CLIP = 69;

    @BeforeAll
    static void startTheRegistries() {
        TestBootstrap.ensure();
    }

    /**
     * The blend of 10 ticks and the clip, which lasts 7 seconds for the Brachiosaurus of Sorna,
     * 4.54 for that of Nublar and 3.38 for the Tyrannosaurus.
     */
    @Test
    void anAnimalGetsUpInTheTimeOfTheClipOfItsModel() {
        assertEquals(150, getUpTicksOf("brachiosaurus_sorna"));
        assertEquals(101, getUpTicksOf("brachiosaurus"));
        assertEquals(78, getUpTicksOf("tyrannosaurus_rex"));
        assertEquals(69, getUpTicksOf("parasaurolophus"));
        assertEquals(WITHOUT_CLIP, getUpTicksOf("velociraptor_sorna"));
        assertEquals(WITHOUT_CLIP, getUpTicksOf("velociraptor"));
        assertEquals(WITHOUT_CLIP, getUpTicksOf("triceratops"), "its clip has no length");
    }

    private static int getUpTicksOf(String model) {
        return animalOf(model).getUpTicks();
    }

    /**
     * The blend of 10 ticks and the clip. The Brachiosaurus of Sorna takes 8.25 seconds for it and
     * that of Nublar 4.54, and the clip of the Gallimimus is a formula.
     */
    @Test
    void anAnimalLiesDownInTheTimeOfTheClipOfItsModel() {
        assertEquals(101, animalOf("brachiosaurus").lieDownTicks());
        assertEquals(175, animalOf("brachiosaurus_sorna").lieDownTicks());
        assertEquals(90, animalOf("tyrannosaurus_rex").lieDownTicks());
        assertEquals(90, animalOf("tyrannosaurus_rex_male").lieDownTicks());
        assertEquals(68, animalOf("dilophosaurus").lieDownTicks());
        assertEquals(70, animalOf("parasaurolophus").lieDownTicks());
        assertEquals(56, animalOf("triceratops").lieDownTicks());
        assertEquals(38, animalOf("velociraptor").lieDownTicks());
        assertEquals(38, animalOf("velociraptor_sorna").lieDownTicks());
        assertEquals(WITHOUT_CLIP, animalOf("gallimimus").lieDownTicks(), "it has no length");
    }

    private static Dinosaur animalOf(String model) {
        BareDinosaur animal = BareDinosaur.make();
        animal.model = Constants.modLoc(model);
        return animal;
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
