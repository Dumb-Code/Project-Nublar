package net.dumbcode.projectnublar.util;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.dinosaur.BareDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.animation.AnimationChoice;
import net.dumbcode.projectnublar.util.ActionClips.Round;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The clip of a meal or a drink, as the server picks it. The numbers come from the animation files
 * of the nine models.
 */
class ActionClipsTest {
    /** What a caller gives for a model with no clip. */
    private static final int WITHOUT_CLIP = 60;

    /** The blend into a drink, a meal and a lie-down. */
    private static final int BLEND = 10;

    private static final int NO_LENGTH = AnimationChoice.LENGTH_UNKNOWN;

    private static final Map<String, Lengths> MODELS =
            Map.of(
                    // The second one is for an animal that goes up on two legs, so it never plays.
                    "brachiosaurus",
                    new Lengths(ticks(137, 200), ticks(251), ticks(91)),
                    "brachiosaurus_sorna",
                    new Lengths(ticks(137), ticks(415, 436), ticks(165)),
                    "dilophosaurus",
                    new Lengths(ticks(72), ticks(80), ticks(58)),
                    "gallimimus",
                    new Lengths(ticks(), ticks(100), ticks(NO_LENGTH)),
                    "parasaurolophus",
                    new Lengths(ticks(112, 75), ticks(144), ticks(60)),
                    "triceratops",
                    new Lengths(ticks(134), ticks(142), ticks(46)),
                    "tyrannosaurus_rex",
                    new Lengths(ticks(150, 78), ticks(200), ticks(80)),
                    "tyrannosaurus_rex_male",
                    new Lengths(ticks(150, 78), ticks(200), ticks(80)),
                    "velociraptor",
                    new Lengths(ticks(80), ticks(132), ticks(28)),
                    "velociraptor_sorna",
                    new Lengths(ticks(80), ticks(134), ticks(28)));

    /** The ticks of each clip that a model has, in candidate order. */
    private record Lengths(int[] eat, int[] drink, int[] sit) {}

    private static int[] ticks(int... each) {
        return each;
    }

    @BeforeAll
    static void startTheRegistries() {
        TestBootstrap.ensure();
    }

    @Test
    void eachClipOfEachModelHasTheLengthOfItsFile() {
        MODELS.forEach((model, lengths) -> {
            assertLengths(lengths.eat, model, AnimationChoice.EAT);
            assertLengths(lengths.drink, model, AnimationChoice.DRINK);
            assertLengths(lengths.sit, model, AnimationChoice.SIT);
        });
    }

    private static void assertLengths(int[] expected, String model, AnimationChoice choice) {
        var id = Constants.modLoc(model);
        int[] lengths =
                IntStream.range(0, choice.size())
                        .map(candidate -> DinoAnimationLengths.lengthTicks(id, choice, candidate))
                        .filter(length -> length != AnimationChoice.LENGTH_NOT_DEFINED)
                        .toArray();
        assertArrayEquals(expected, lengths, choice + " of " + model);
    }

    /** Whatever the pick is, the round has the length of that clip, and the clients hear of it. */
    @Test
    void aRoundLastsAsLongAsThePickedClipAndItsBlend() {
        for (String model : MODELS.keySet()) {
            BareDinosaur animal = animalOf(model);
            for (int act = 0; act < 20; act++) {
                Round meal = ActionClips.startMeal(animal, WITHOUT_CLIP);
                assertRound(animal, AnimationChoice.EAT, meal);
                Round drink = ActionClips.startDrink(animal, WITHOUT_CLIP);
                assertRound(animal, AnimationChoice.DRINK, drink);
            }
        }
    }

    private static void assertRound(Dinosaur animal, AnimationChoice choice, Round round) {
        String what = choice + " of " + animal.drawnModel() + ": " + round;
        assertEquals(round.variant(), animal.actionVariant(), what);
        int synced = animal.getEntityData().get(Dinosaur.ACTION_VARIANT);
        assertEquals(round.variant() + 1, synced, what);
        if (round.variant() < 0) {
            assertEquals("gallimimus", animal.drawnModel().getPath(), what);
            assertEquals(AnimationChoice.EAT, choice, what);
            return;
        }
        int length = DinoAnimationLengths.lengthTicks(animal.drawnModel(), choice, round.variant());
        assertEquals(length, round.clipTicks(), what);
        assertEquals(BLEND + length, round.firstTicks(), what);
    }

    /** The Gallimimus has no clip to eat, and its lie-down is a formula with no length. */
    @Test
    void aModelWithNoClipOrNoLengthGetsTheTimeOfTheCaller() {
        BareDinosaur animal = animalOf("gallimimus");
        ActionClips.startDrink(animal, WITHOUT_CLIP);
        assertEquals(0, animal.actionVariant(), "the control: it has a clip to drink");

        for (AnimationChoice choice :
                new AnimationChoice[] {AnimationChoice.EAT, AnimationChoice.SIT}) {
            animal.getEntityData().set(Dinosaur.ACTION_VARIANT, (byte) 2);
            Round round = ActionClips.start(animal, choice, WITHOUT_CLIP);

            assertEquals(new Round(-1, WITHOUT_CLIP, WITHOUT_CLIP), round, choice.name());
            assertEquals(-1, animal.actionVariant(), "it keeps the pick of the last act");
        }
    }

    /** The Tyrannosaurus has two clips to eat, and no third one. */
    @Test
    void aPickIsAlwaysACandidateOfTheModel() {
        BareDinosaur animal = animalOf("tyrannosaurus_rex");
        int[] picks = new int[AnimationChoice.EAT.size()];
        for (int pick = 0; pick < 1000; pick++) {
            picks[ActionClips.startMeal(animal, WITHOUT_CLIP).variant()]++;
        }
        assertEquals(1000, picks[0] + picks[1]);
        assertTrue(picks[0] > 300 && picks[1] > 300, picks[0] + " and " + picks[1]);

        // Its file has "drink" alone of the three names.
        for (int pick = 0; pick < 1000; pick++) {
            assertEquals(0, ActionClips.startDrink(animal, WITHOUT_CLIP).variant());
        }
    }

    private static BareDinosaur animalOf(String model) {
        BareDinosaur animal = BareDinosaur.make();
        animal.model = Constants.modLoc(model);
        return animal;
    }
}
