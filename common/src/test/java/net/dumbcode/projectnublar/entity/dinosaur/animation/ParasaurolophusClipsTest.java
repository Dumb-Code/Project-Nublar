package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.state.AnimationPoint;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.Keyframe;
import com.geckolib.cache.animation.KeyframeStack;
import com.geckolib.loading.definition.animation.ActorAnimations;
import com.geckolib.loading.math.MathParser;
import com.geckolib.loading.math.value.Constant;
import it.unimi.dsi.fastutil.objects.Reference2DoubleOpenHashMap;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.animation.IdleHabits;
import net.dumbcode.projectnublar.util.DinoAnimationAvailability;
import net.minecraft.resources.Identifier;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/** The clip file of the Parasaurolophus, read as the game reads it, and its two gaits (D1238). */
class ParasaurolophusClipsTest {
    private static final Identifier MODEL = Constants.modLoc("parasaurolophus");
    private static final BakedAnimations FILE = load("parasaurolophus");

    /** The clips that formulas of the time move. */
    private static final List<String> FORMULA_CLIPS =
            List.of("misc.idle", "stood_idle", "restidle", "swim");

    /** The game drops a whole file for one formula that it cannot read. */
    @Test
    void everyClipLoads() {
        assertEquals(34, FILE.animations().size());
    }

    @Test
    void theFormulasOfTheIdlesAndTheSwimMoveTheBones() {
        for (String name : FORMULA_CLIPS) {
            Animation clip = clip(name);
            List<Keyframe> formulas =
                    keys(clip).filter(key -> !(key.startValue() instanceof Constant)).toList();
            assertFalse(formulas.isEmpty(), name + " has no formula");
        }
        for (String name : List.of("misc.idle", "stood_idle", "swim")) {
            Animation clip = clip(name);
            double[] early = valuesAt(clip, 0.3);
            double[] late = valuesAt(clip, 0.9);
            double farthest =
                    IntStream.range(0, early.length)
                            .mapToDouble(key -> Math.abs(early[key] - late[key]))
                            .max()
                            .orElseThrow();
            assertTrue(farthest > Math.toRadians(0.5), name + " moves by " + farthest);
        }
    }

    @Test
    void itGoesUpOnTwoLegsLooksAroundAndComesDown() {
        TwoLegs twoLegs = Objects.requireNonNull(TwoLegs.of(FILE));
        // 1.67 and 1.6 seconds.
        assertEquals(33.4, twoLegs.riseTicks(), 1);
        assertEquals(32, twoLegs.dropTicks(), 1);
        int act = twoLegs.actTicks();
        assertSame(TwoLegs.RISE, twoLegs.clipAt(act));
        assertSame(TwoLegs.RISE, twoLegs.clipAt(act - twoLegs.riseTicks() + 1));
        assertSame(TwoLegs.LOOK, twoLegs.clipAt(act - twoLegs.riseTicks()));
        assertSame(TwoLegs.LOOK, twoLegs.clipAt(twoLegs.dropTicks() + 1));
        assertSame(TwoLegs.DROP, twoLegs.clipAt(twoLegs.dropTicks()));
        assertSame(TwoLegs.DROP, twoLegs.clipAt(0));
    }

    /** The Brachiosaurus has a clip for high leaves too, but no walk on two legs. */
    @Test
    void anAnimalWithOneGaitHasNoTwoLegs() {
        assertNull(TwoLegs.of(load("brachiosaurus")));
        assertNull(TwoLegs.of(null));
    }

    @Test
    void anAnimalThatStopsOnTwoLegsComesDownBeforeItsMainIdle() {
        ModelClips clips = clips();
        assertTrue(clips.hasTwoGaits());
        IdleHabits calm = new IdleHabits(new InclusiveRange<>(400, 400), Map.of());
        RandomSource random = RandomSource.create(1);
        int blend = 5;

        clips.comeDown(100, blend);
        assertTrue(clips.isComingDown(100));
        RawAnimation down = clips.idle(100, blend, calm, random);
        clips.play(down);
        assertSame(TwoLegs.DROP, down);
        int drop = Objects.requireNonNull(TwoLegs.of(FILE)).dropTicks();
        assertSame(TwoLegs.DROP, clips.idle(100 + drop, blend, calm, random));
        assertTrue(clips.isComingDown(100 + drop));

        long after = 100 + blend + drop + 1;
        assertFalse(clips.isComingDown(after));
        assertEquals(
                DinoAnimationAvailability.raw(AnimationChoice.IDLE, 0),
                clips.idle(after, blend, calm, random));
    }

    /** Each gait has a ground speed of its own, so no foot slides in any of the three. */
    @Test
    void theWalkOnTwoLegsHasAStrideOfItsOwn() {
        ModelClips clips = clips();
        clips.followScale(1.63F);
        double onFour = clips.walkClip().authoredSpeed();
        double onTwo = clips.uprightClip().authoredSpeed();
        double run = clips.runClip().authoredSpeed();
        assertTrue(onFour < onTwo && onTwo < run, onFour + ", " + onTwo + ", " + run);
    }

    private static ModelClips clips() {
        return ModelClips.of(
                null,
                MODEL,
                MODEL,
                new ModelClips.Files() {
                    @Override
                    public int[] available(Identifier model, AnimationChoice choice) {
                        return allOf(choice);
                    }

                    @Override
                    public BakedAnimations loaded(Identifier model) {
                        return FILE;
                    }
                });
    }

    private static int[] allOf(AnimationChoice choice) {
        return IntStream.range(0, choice.size())
                .filter(index -> FILE.getAnimation(choice.name(index)) != null)
                .toArray();
    }

    private static double[] valuesAt(Animation clip, double seconds) {
        AnimationPoint point = AnimationPoint.createFor(clip, null, LoopType.LOOP, seconds);
        ControllerState state =
                new ControllerState(
                        point, null, -1, 0, false, null, null, new Reference2DoubleOpenHashMap<>());
        return keys(clip).mapToDouble(key -> key.startValue().get(state)).toArray();
    }

    /** Every key of the turns of every bone. */
    private static Stream<Keyframe> keys(Animation clip) {
        return Stream.of(clip.boneAnimations())
                .map(BoneAnimation::rotationKeyFrames)
                .flatMap(ParasaurolophusClipsTest::keys);
    }

    private static Stream<Keyframe> keys(KeyframeStack turns) {
        return Stream.of(turns.xKeyframes(), turns.yKeyframes(), turns.zKeyframes())
                .flatMap(Stream::of);
    }

    private static Animation clip(String name) {
        Animation clip = FILE.getAnimation(name);
        assertNotNull(clip, name);
        return clip;
    }

    private static BakedAnimations load(String species) {
        String path =
                "/assets/projectnublar/geckolib/animations/entity/" + species + ".animation.json";
        try (Reader reader =
                new InputStreamReader(
                        Objects.requireNonNull(
                                ParasaurolophusClipsTest.class.getResourceAsStream(path), path),
                        StandardCharsets.UTF_8)) {
            return ActorAnimations.GSON
                    .fromJson(reader, ActorAnimations.class)
                    .bake(Constants.modLoc(species), MathParser.create());
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }
}
