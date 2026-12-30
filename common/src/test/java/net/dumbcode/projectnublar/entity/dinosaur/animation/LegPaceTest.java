package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.EasingType;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.Keyframe;
import com.geckolib.cache.animation.KeyframeStack;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.loading.math.value.Constant;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.DoubleUnaryOperator;
import java.util.stream.DoubleStream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.dinosaur.animation.MovementGait.Gait;
import net.dumbcode.projectnublar.entity.dinosaur.animation.MovementGait.LegClip;
import net.dumbcode.projectnublar.entity.dinosaur.carnivore.DilophosaurusEntity;
import net.dumbcode.projectnublar.entity.dinosaur.carnivore.TyrannosaurusRexEntity;
import net.dumbcode.projectnublar.entity.dinosaur.carnivore.VelociraptorEntity;
import net.dumbcode.projectnublar.entity.dinosaur.herbivore.BrachiosaurusEntity;
import net.dumbcode.projectnublar.entity.dinosaur.herbivore.ParasaurolophusEntity;
import net.dumbcode.projectnublar.entity.dinosaur.herbivore.TriceratopsEntity;
import net.dumbcode.projectnublar.entity.dinosaur.omnivore.GallimimusEntity;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import org.junit.jupiter.api.Test;

/**
 * The legs beside the drawn body on each frame: the gait, the clock and a real GeckoLib controller,
 * put together as {@link DinoAnimator} does. No foot slides when the clip goes as far between two
 * frames as the body does.
 */
class LegPaceTest {
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("move.walk");

    /** For how long an animal goes at one pace. */
    private static final int TICKS = 60;

    /** The legs may go this much farther or less far than the body, as a share. */
    private static final double SAME_PACE = 0.02;

    /** The speed of a hatchling as a share of the adult's (D960). */
    private static final double HATCHLING_SPEED = 0.6;

    private static final Animal MALE =
            new Animal(
                    "tyrannosaurus_rex_male",
                    "tyrannosaurus_rex",
                    TyrannosaurusRexEntity.MALE_ADULT_SCALE_OFFSET);

    /** The adults of each species, and of each sex with a model of its own. */
    private static final List<Animal> ADULTS =
            List.of(
                    new Animal(
                            "tyrannosaurus_rex",
                            "tyrannosaurus_rex",
                            TyrannosaurusRexEntity.ADULT_SCALE_OFFSET),
                    MALE,
                    new Animal(
                            "velociraptor", "velociraptor", VelociraptorEntity.ADULT_SCALE_OFFSET),
                    new Animal(
                            "dilophosaurus",
                            "dilophosaurus",
                            DilophosaurusEntity.ADULT_SCALE_OFFSET),
                    new Animal("gallimimus", "gallimimus", GallimimusEntity.ADULT_SCALE_OFFSET),
                    new Animal("triceratops", "triceratops", TriceratopsEntity.ADULT_SCALE_OFFSET),
                    new Animal(
                            "brachiosaurus",
                            "brachiosaurus",
                            BrachiosaurusEntity.ADULT_SCALE_OFFSET),
                    new Animal(
                            "parasaurolophus",
                            "parasaurolophus",
                            ParasaurolophusEntity.ADULT_SCALE_OFFSET));

    /** A Gallimimus as a client saw it start and stop, in blocks per tick: pieces of 3 ticks. */
    private static final Mover GALLIMIMUS =
            new Mover(
                    0.25,
                    LegClip.of(2.7, 1, 38),
                    new double[] {
                        0, 0.0035, 0.0114, 0.0114, 0.0419, 0.0419, 0.0419, 0.1092, 0.1092, 0.1092,
                        0.135, 0.135, 0.135
                    },
                    0.14,
                    60,
                    new double[] {
                        0.1312, 0.1182, 0.1182, 0.1182, 0.0381, 0.0381, 0.0381, 0.0062, 0.0062,
                        0.0062
                    });

    /** A Brachiosaurus as a client saw it. Its first ticks are slower than a walk begins. */
    private static final Mover BRACHIOSAURUS =
            new Mover(
                    0.17,
                    LegClip.of(3.703, 1, 81),
                    new double[] {
                        0, 0.0009, 0.0009, 0.0009, 0.0038, 0.0038, 0.0038, 0.0078, 0.0098, 0.0098,
                        0.0152, 0.0152, 0.0152, 0.0234, 0.0234, 0.0234, 0.0313, 0.0329, 0.0329,
                        0.0372, 0.0372, 0.0372, 0.0448, 0.0448, 0.0448, 0.0513, 0.0513, 0.0513,
                        0.0578, 0.0578, 0.0578
                    },
                    0.065,
                    60,
                    new double[] {
                        0.0618, 0.0618, 0.0618, 0.0526, 0.0526, 0.0526, 0.0431, 0.0431, 0.0431,
                        0.0334, 0.0334, 0.0334, 0.0237, 0.0237, 0.0237, 0.0138, 0.0138, 0.0138
                    });

    @Test
    void theLegsGoAsFarAsTheBodyOnEachFrameAtSixtyFramesPerSecond() {
        new Walk(GALLIMIMUS).play(1 / 3.0);
        new Walk(BRACHIOSAURUS).play(1 / 3.0);
    }

    /**
     * Most frames then cross the start of a tick, some of them two, and the speed of the legs
     * changes there.
     */
    @Test
    void theLegsGoAsFarAsTheBodyOnEachFrameOfASlowGame() {
        new Walk(GALLIMIMUS).play(1.23);
        new Walk(BRACHIOSAURUS).play(1.23);
    }

    /**
     * A walk goes on from the phase in which the animal stood, and its clip starts over 4 times.
     */
    @Test
    void theLegsKeepPaceForSeveralCyclesFromAnotherPhase() {
        Mover farther = BRACHIOSAURUS.walkingFor(250);
        new Walk(farther, 0.635).play(1 / 3.0);
        new Walk(farther, 0.95).play(1.23);
    }

    /** A late position packet gives one still tick in the start, here at each place of it. */
    @Test
    void aLatePacketInTheStartOfABrachiosaurusDoesNotStopItsLegs() {
        for (int stillTick = 0; stillTick < BRACHIOSAURUS.start.length; stillTick++) {
            MovementGait gait = new MovementGait();
            boolean walks = false;
            for (double step : withStillTick(BRACHIOSAURUS.start, stillTick)) {
                gait.tick(step, BRACHIOSAURUS.attribute, BRACHIOSAURUS.clip, BRACHIOSAURUS.clip);
                assertTrue(gait.moving() || !walks, "the legs stop after tick " + stillTick);
                walks = gait.moving();
            }
            assertTrue(walks, "it never walks");
        }
    }

    /** Before, the legs stood still until the stand had lasted 8 ticks. */
    @Test
    void aWalkThatBeginsAgainSoonAfterAStopMovesTheLegsSoon() {
        for (int standTicks = 1; standTicks <= 4; standTicks++) {
            MovementGait gait = new MovementGait();
            double attribute = GALLIMIMUS.attribute;
            LegClip clip = GALLIMIMUS.clip;
            for (int i = 0; i < GALLIMIMUS.paceTicks; i++) {
                gait.tick(GALLIMIMUS.pace, attribute, clip, clip);
            }
            while (gait.moving()) {
                gait.tick(0, attribute, clip, clip);
            }
            for (int i = 0; i < standTicks; i++) {
                gait.tick(0, attribute, clip, clip);
            }
            double onStillLegs = 0;
            for (double step : GALLIMIMUS.start) {
                gait.tick(step, attribute, clip, clip);
                onStillLegs += gait.moving() ? 0 : step;
            }
            assertTrue(gait.moving(), "it does not walk again");
            assertTrue(
                    onStillLegs < 0.05,
                    "after " + standTicks + " ticks it slides " + onStillLegs + " blocks");
        }
    }

    private static double[] withStillTick(double[] steps, int index) {
        double[] late = new double[steps.length + 1];
        System.arraycopy(steps, 0, late, 0, index);
        System.arraycopy(steps, index, late, index + 1, steps.length - index);
        return late;
    }

    @Test
    void aTurnMakesTheLegsStepOnlyWhileTheBodyTurns() {
        assertEquals(0.8, DinoAnimator.legRate(0.05, 0.8, true, 2), "in the turn");
        assertEquals(1.4, DinoAnimator.legRate(1.4, 0.8, true, 2), "a faster walk in the turn");
        assertEquals(0.05, DinoAnimator.legRate(0.05, 0.8, true, 0.1F), "the turn is over");
        assertEquals(0.05, DinoAnimator.legRate(0.05, 0.8, false, 2), "a bend of a walk");
    }

    /** The feet of an adult keep the ground when it backs up at a third of its walk (D753). */
    @Test
    void theLegsKeepPaceBackward() {
        for (Animal adult : ADULTS) {
            double pace = adult.walkBlocksPerTick() / 3;
            LegClip walk = adult.clips(1).walkClip();
            double legs = clipTicksBackward(pace, walk) * walk.authoredSpeed();
            assertEquals(1, legs / (TICKS * pace), SAME_PACE, adult.model);
        }
    }

    /**
     * A hatchling backs up at {@value #HATCHLING_SPEED} of that pace. Its legs would need more than
     * the limit of the leg rate, but for the female Tyrannosaurus. A Triceratops and a
     * Brachiosaurus are so slow then that they count as standing, and their legs do not step.
     */
    @Test
    void theLegsOfAHatchlingThatBacksUpStayAtTheLimit() {
        for (Animal animal : ADULTS) {
            double pace = HATCHLING_SPEED * animal.walkBlocksPerTick() / 3;
            LegClip walk = animal.clips(animal.hatchlingSize()).walkClip();
            boolean stands =
                    animal.model.startsWith("triceratops")
                            || animal.model.startsWith("brachiosaurus");
            assertEquals(stands, pace <= MovementGait.MOVING_SPEED, animal.model);
            if (stands) {
                continue;
            }
            double ticks = clipTicksBackward(pace, walk);
            assertTrue(ticks <= MovementGait.MAX_ANIMATION_SPEED * TICKS, animal.model);
            if (animal.model.equals("tyrannosaurus_rex")) {
                assertEquals(1, ticks * walk.authoredSpeed() / (TICKS * pace), SAME_PACE);
            }
        }
    }

    private static double clipTicksBackward(double pace, LegClip walk) {
        MovementGait gait = new MovementGait();
        LegClock clock = new LegClock();
        for (int tick = 0; tick < TICKS; tick++) {
            gait.backTick(pace, walk);
            clock.tick(gait.animationSpeed());
        }
        return clock.at(1);
    }

    /**
     * The legs go on in the pose in which they stand: phase p of the walk is 1 - p from its end.
     */
    @Test
    void aBackStepAndAWalkBeginInThePoseInWhichTheOtherOneEnded() {
        Walk walk = new Walk(GALLIMIMUS);
        for (int tick = 0; tick < 25; tick++) {
            walk.gait.tick(0.1, GALLIMIMUS.attribute, GALLIMIMUS.clip, GALLIMIMUS.clip);
            walk.clock.tick(walk.gait.animationSpeed());
            walk.legs.extractControllerState(walk, new FrameState(tick), null, null, walk.model);
        }
        double phase = walk.legs.clipTime() * 20 / GALLIMIMUS.clip.cycleTicks();
        assertTrue(phase > 0.6 && phase < 0.9, "it stops at " + phase);

        Stance stance = new Stance(WalkLegs.of("gallimimus"));
        stance.walks(true, 1);
        assertEquals(1 - phase, startAfterAStand(stance, walk, stance::walksBack), 1.0E-9);
        // The back step ends at the same time of its clip, which is another pose.
        assertEquals(
                1 - phase,
                startAfterAStand(stance, walk, rate -> stance.walks(true, rate)),
                1.0E-9);
    }

    /** The legs stand for some frames. Returns the phase in which the next clip begins. */
    private static double startAfterAStand(Stance stance, Walk walk, DoubleUnaryOperator next) {
        StanceController<Walk> feet =
                new StanceController<>(
                        "stance",
                        DinoAnimator.MOVEMENT_TRANSITION_TICKS,
                        _ -> PlayState.CONTINUE,
                        StanceController.LEAST_STANDS_SECONDS);
        stance.stops(walk.legs);
        stance.play(feet, WALK, true, null);
        return next.applyAsDouble(1);
    }

    /**
     * The feet of the male cover other ground than those of the female: 3.99 to 4.85 blocks in a
     * cycle of the walk and 8.03 to 8.96 in one of the run, as measured on his model.
     */
    @Test
    void theMaleTyrannosaurusHasItsOwnStrides() {
        double walk = MALE.walkBlocksPerTick();
        assertEquals(1, malePace(walk, (3.99 + 4.85) / 2, Gait.WALK), SAME_PACE);
        assertEquals(1, malePace(MALE.runBlocksPerTick(), (8.03 + 8.96) / 2, Gait.RUN), SAME_PACE);
    }

    /** Returns the way of the legs of the male as a share of the way of his body. */
    private static double malePace(double pace, double measuredStride, Gait expected) {
        ModelClips clips = MALE.clips(1);
        // The steady ground speed is 1 / (1 - 0.6 x 0.91) of the square of the attribute.
        double attribute = Math.sqrt(MALE.walkBlocksPerTick() * (1 - 0.6 * 0.91));
        MovementGait gait = new MovementGait();
        LegClock clock = new LegClock();
        for (int tick = 0; tick < TICKS; tick++) {
            gait.tick(pace, attribute, clips.walkClip(), clips.runClip());
            clock.tick(gait.animationSpeed());
        }
        double before = clock.at(1);
        for (int tick = 0; tick < TICKS; tick++) {
            gait.tick(pace, attribute, clips.walkClip(), clips.runClip());
            clock.tick(gait.animationSpeed());
        }
        assertEquals(expected, gait.gait());
        LegClip clip = expected == Gait.RUN ? clips.runClip() : clips.walkClip();
        double blocksPerClipTick = measuredStride * MALE.scale / clip.cycleTicks();
        return (clock.at(1) - before) * blocksPerClipTick / (TICKS * pace);
    }

    /**
     * A model of a species as an adult draws it.
     *
     * @param scale the render scale of an adult
     */
    private record Animal(String model, String species, float scale) {
        /** Returns the clips of an animal of a size, as a share of the adult's. */
        ModelClips clips(double size) {
            ModelClips clips =
                    ModelClips.of(
                            null,
                            Constants.modLoc(this.model),
                            Constants.modLoc(this.species),
                            (_, _) -> new int[] {0});
            clips.followScale((float) (this.scale * size));
            return clips;
        }

        double walkBlocksPerTick() {
            return data("movement").get("walk_speed").getAsDouble() / 20;
        }

        double runBlocksPerTick() {
            return data("movement").get("run_speed").getAsDouble() / 20;
        }

        double hatchlingSize() {
            JsonObject sizes = data("growth").getAsJsonObject("young_size_ratios");
            return sizes.get("hatchling").getAsDouble();
        }

        private JsonObject data(String block) {
            String path = "/data/projectnublar/species/" + this.species + ".json";
            try (Reader reader =
                    new InputStreamReader(
                            Objects.requireNonNull(
                                    LegPaceTest.class.getResourceAsStream(path), path),
                            StandardCharsets.UTF_8)) {
                return GsonHelper.parse(reader).getAsJsonObject(block);
            } catch (IOException failure) {
                throw new UncheckedIOException(path, failure);
            }
        }
    }

    /**
     * An animal that starts, walks and stops.
     *
     * @param attribute its movement speed
     * @param clip its walk clip
     * @param start its first steps, in blocks per tick
     * @param pace its walk, in blocks per tick
     * @param paceTicks how long it walks at that pace
     * @param stop its last steps, in blocks per tick
     */
    private record Mover(
            double attribute,
            LegClip clip,
            double[] start,
            double pace,
            int paceTicks,
            double[] stop) {
        Mover walkingFor(int ticks) {
            return new Mover(this.attribute, this.clip, this.start, this.pace, ticks, this.stop);
        }

        double[] steps() {
            DoubleStream walk = DoubleStream.generate(() -> this.pace).limit(this.paceTicks);
            return DoubleStream.concat(
                            DoubleStream.concat(DoubleStream.of(this.start), walk),
                            DoubleStream.of(this.stop))
                    .toArray();
        }
    }

    /** One walk of an animal, tick by tick and frame by frame. */
    private static final class Walk implements GeoAnimatable {
        /** A body slower than this has no legs to judge: the slowest clip rate moves 0.0007. */
        private static final double SAME_WAY_BLOCKS = 0.001;

        private final Mover mover;
        private final double startPhase;
        private final MovementGait gait = new MovementGait();
        private final LegClock clock = new LegClock();
        private final RestartableAnimationController<Walk> legs =
                new RestartableAnimationController<>(
                        "legs", DinoAnimator.MOVEMENT_TRANSITION_TICKS, this::handle);
        private final GeoModel<Walk> model = new WalkModel();
        private double time;

        Walk(Mover mover) {
            this(mover, 0);
        }

        Walk(Mover mover, double startPhase) {
            this.mover = mover;
            this.startPhase = startPhase;
        }

        void play(double frameTicks) {
            double[] steps = this.mover.steps();
            double place = 0;
            double lastPlace = 0;
            double lastSeconds = Double.NaN;
            double blocksOnStillLegs = 0;
            int judged = 0;
            for (int tick = 0; tick < steps.length; tick++) {
                this.gait.tick(steps[tick], this.mover.attribute, this.mover.clip, this.mover.clip);
                this.clock.tick(this.gait.animationSpeed());
                while (this.time < tick + 1) {
                    double drawn = place + steps[tick] * (this.time - tick);
                    this.legs.extractControllerState(
                            this, new FrameState(this.time), null, null, this.model);
                    double seconds =
                            this.gait.moving() ? this.legs.getCurrentAnimationTime() : Double.NaN;
                    if (Double.isNaN(lastSeconds)) {
                        blocksOnStillLegs += drawn - lastPlace;
                    } else {
                        assertTrue(this.gait.moving(), "it stands in tick " + tick);
                        assertEquals(
                                drawn - lastPlace,
                                blocksOfLegs(seconds - lastSeconds),
                                SAME_WAY_BLOCKS,
                                "the way of the legs on the frame at " + this.time);
                        judged++;
                    }
                    lastPlace = drawn;
                    lastSeconds = seconds;
                    this.time += frameTicks;
                }
                place += steps[tick];
            }
            assertTrue(judged > 0.85 * steps.length / frameTicks, "only " + judged + " frames");
            assertTrue(blocksOnStillLegs < 0.02, blocksOnStillLegs + " blocks on still legs");
        }

        /** The ground that the clip covers in a time, also over its loop. */
        private double blocksOfLegs(double seconds) {
            double ticks = seconds * 20;
            double forward = ticks < 0 ? ticks + this.mover.clip.cycleTicks() : ticks;
            return forward * this.mover.clip.authoredSpeed();
        }

        private PlayState handle(AnimationTest<Walk> test) {
            if (!this.gait.moving()) {
                return DinoAnimator.blendToRest(test);
            }
            this.legs.followLegs(this.clock, this.startPhase);
            return DinoAnimator.playGait(test, WALK, this.clock.rate(), null);
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return null;
        }
    }

    /** A frame at a time in ticks. */
    private record FrameState(double time) implements GeoRenderState {
        /** In the game GeckoLib gives each state its data. */
        @Override
        public Map<DataTicket<?>, Object> getDataMap() {
            return Map.of();
        }

        @Override
        public float getPartialTick() {
            // GeckoLib asks the game for its clock at 1, and there is no game here.
            return Math.min(Math.nextDown(1F), (float) (this.time - Math.floor(this.time)));
        }

        @Override
        public double getAnimatableAge() {
            return this.time;
        }
    }

    private static final class WalkModel extends GeoModel<Walk> {
        @Override
        public Identifier getModelResource(GeoRenderState renderState) {
            return null;
        }

        @Override
        public Identifier getTextureResource(GeoRenderState renderState) {
            return null;
        }

        @Override
        public Identifier getAnimationResource(Walk animatable) {
            return null;
        }

        @Override
        public Animation getBakedAnimation(Walk animatable, String name) {
            Keyframe[] key = {
                new Keyframe(0, 0, new Constant(0), new Constant(0.7), EasingType.LINEAR)
            };
            BoneAnimation leg =
                    new BoneAnimation(
                            "leg",
                            new KeyframeStack(key, key, key),
                            KeyframeStack.EMPTY,
                            KeyframeStack.EMPTY);
            return Animation.create(
                    name,
                    animatable.mover.clip.cycleTicks() / 20.0,
                    LoopType.LOOP,
                    new BoneAnimation[] {leg},
                    Animation.KeyframeMarkers.EMPTY);
        }
    }
}
