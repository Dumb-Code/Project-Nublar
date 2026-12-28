package net.dumbcode.projectnublar.entity.dinosaur.animation;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationProcessor;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.EasingType;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.Keyframe;
import com.geckolib.cache.animation.KeyframeStack;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoLocator;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.loading.math.value.Constant;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Drives a real GeckoLib 5 controller the way {@link DinoAnimator#movement} does: a looping walk while
 * {@link #moving} ({@link DinoAnimator#playGait}), else {@link DinoAnimator#blendToRest}. The walk is a one-second
 * clip that turns one bone, {@code leg}, from 0 to {@link #RAMP} radians, so a frame's pose is the leg's angle
 * ({@link #legAngle}). Which {@link DinoAnimator} handlers end with {@code blendToRest} or {@code stopController} is
 * checked in game, not here: {@code DinoAnimator} needs a live {@code Dinosaur}.
 */
class RestartableAnimationControllerTest {

    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("move.walk");
    /** The leg's angle at the end of the walk clip, in radians. */
    private static final double RAMP = 0.7D;
    /** The walk: one second, the leg turns linearly from 0 to {@link #RAMP} (keyframes as GeckoLib 5.5.8 bakes). */
    private static final Animation CLIP = Animation.create("move.walk", 1D, LoopType.LOOP, new BoneAnimation[] {
            new BoneAnimation("leg", new KeyframeStack(ramp(0D, RAMP), ramp(0D, 0D), ramp(0D, 0D)),
                    KeyframeStack.EMPTY, KeyframeStack.EMPTY)},
            Animation.KeyframeMarkers.EMPTY);
    private static final RawAnimation STRIDE = RawAnimation.begin().thenLoop("move.stride");
    /** The leg's angle on the first frame of {@link #STRIDE_CLIP}, in radians: away from rest, as in a real walk. */
    private static final double STRIDE_START = 0.7D;
    /** A walk that starts away from rest: one second, the leg turns linearly from {@link #STRIDE_START} to 0. */
    private static final Animation STRIDE_CLIP = Animation.create("move.stride", 1D, LoopType.LOOP,
            new BoneAnimation[] {
                    new BoneAnimation("leg", new KeyframeStack(ramp(STRIDE_START, 0D), ramp(0D, 0D), ramp(0D, 0D)),
                            KeyframeStack.EMPTY, KeyframeStack.EMPTY)},
            Animation.KeyframeMarkers.EMPTY);
    private static final RawAnimation DEAD = RawAnimation.begin().thenPlayAndHold("dead");
    /** The leg's angle on the last frame of {@link #DEAD_CLIP}, in radians. */
    private static final double DEAD_END = 0.9D;
    /** A clip of two seconds that turns the leg linearly from 0 to {@link #DEAD_END} and holds it. */
    private static final Animation DEAD_CLIP = Animation.create("dead", 2D, LoopType.HOLD_ON_LAST_FRAME,
            new BoneAnimation[] {
                    new BoneAnimation("leg", new KeyframeStack(ramp(0D, 2D, DEAD_END), ramp(0D, 0D), ramp(0D, 0D)),
                            KeyframeStack.EMPTY, KeyframeStack.EMPTY)},
            Animation.KeyframeMarkers.EMPTY);
    /** The leg rate of a long-stride walk in a graze ({@link MovementGait#MIN_ANIMATION_SPEED}): about 0.25. */
    private static final double GRAZE_RATE = 0.25D;
    /** Frames of walk that pass the first loop wrap: the blend (15 frames) plus the one-second clip (60 frames). */
    private static final int PAST_A_LOOP_WRAP = 90;
    /** Render frames per tick (60 fps). */
    private static final int FRAMES_PER_TICK = 3;
    /** Frames the blend to rest takes: the movement controller's transition ticks at speed 1. */
    private static final int BLEND_FRAMES = DinoAnimator.MOVEMENT_TRANSITION_TICKS * FRAMES_PER_TICK;

    private boolean moving;
    /** The clip {@link #moving} plays, and its gait rate (1 plays the clip as made). */
    private RawAnimation walkClip = WALK;
    private double gaitRate = 1D;
    /** Plays the ease-in at the gait rate too: the speed rule before Task 56, to show the jump it gave. */
    private boolean easeInAtGaitRate;
    /** Stops with GeckoLib's own {@code STOP}, not the blend to rest, to show the difference. */
    private boolean bareStop;
    /** A state that plays this clip in place of the walk, or null, and the age at which the state began. */
    private @Nullable RawAnimation stateClip;
    private double stateBegan;
    /** Animatable age in ticks; each frame is a third of a tick (60 fps). */
    private double age;
    private final Animatable animatable = new Animatable();
    private final RestartableAnimationController<Animatable> controller = new RestartableAnimationController<>(
            "movement", DinoAnimator.MOVEMENT_TRANSITION_TICKS, this::handle);
    private final GeoModel<Animatable> model = new GeoModel<>() {
        @Override
        public Identifier getModelResource(GeoRenderState renderState) {
            return null;
        }

        @Override
        public Identifier getTextureResource(GeoRenderState renderState) {
            return null;
        }

        @Override
        public Identifier getAnimationResource(Animatable animatable) {
            return null;
        }

        @Override
        public Animation getBakedAnimation(Animatable animatable, String name) {
            if (name.equals(DEAD_CLIP.name())) {
                return DEAD_CLIP;
            }
            return name.equals(STRIDE_CLIP.name()) ? STRIDE_CLIP : CLIP;
        }
    };
    /** Partial tick 0.5: at 1.0 GeckoLib asks the Minecraft client for its delta tracker. */
    private final GeoRenderState renderState = new GeoRenderState() {
        private final Map<DataTicket<?>, Object> data = new IdentityHashMap<>();

        /** In the game GeckoLib gives each state its data. */
        @Override
        public Map<DataTicket<?>, Object> getDataMap() {
            return this.data;
        }

        @Override
        public float getPartialTick() {
            return 0.5F;
        }

        @Override
        public double getAnimatableAge() {
            return RestartableAnimationControllerTest.this.age;
        }
    };
    private final GeoBone leg = new GeoBone(null, "leg", new GeoBone[0], new GeoLocator[0], 0, 0, 0, 0, 0, 0) {
        @Override
        public <R extends GeoRenderState> void render(RenderPassInfo<R> renderPassInfo, PoseStack poseStack,
                VertexConsumer buffer, int packedLight, int packedOverlay, int renderColor) {
        }
    };

    /** The clip's keyframes for one axis: {@code start} at the start, {@code end} after one second, linear. */
    private static Keyframe[] ramp(double start, double end) {
        return ramp(start, 1D, end);
    }

    private static Keyframe[] ramp(double start, double seconds, double end) {
        return new Keyframe[] {
                new Keyframe(0D, 0D, new Constant(start), new Constant(start), EasingType.LINEAR),
                new Keyframe(seconds, seconds, new Constant(start), new Constant(end), EasingType.LINEAR)};
    }

    /**
     * The controller's handler, as {@link DinoAnimator#movement}: while {@link #moving}, the walk by the Task 56
     * speed rule (or, with {@link #easeInAtGaitRate}, the rule before it), else the blend to rest
     * (or, with {@link #bareStop}, GeckoLib's own stop).
     */
    private PlayState handle(AnimationTest<Animatable> test) {
        if (this.stateClip != null) {
            this.controller.setStateSeconds((this.age - this.stateBegan) / 20D);
            return test.setAndContinue(this.stateClip);
        }
        this.controller.setStateSeconds(RestartableAnimationController.NOT_HELD);
        if (!this.moving) {
            return this.bareStop ? PlayState.STOP : DinoAnimator.blendToRest(test);
        }
        if (this.easeInAtGaitRate) {
            test.controller().setAnimationSpeed(this.gaitRate);
            return test.setAndContinue(this.walkClip);
        }
        return DinoAnimator.playGait(test, this.walkClip, this.gaitRate, null);
    }

    /** One render frame: what the renderer asks the controller; {@code null} when it animates no bone. */
    private @Nullable ControllerState frame() {
        this.age += 1D / FRAMES_PER_TICK;
        return this.controller.extractControllerState(this.animatable, this.renderState, null, null, this.model);
    }

    /** The leg's angle that a frame's state gives, as the renderer works it out; 0 (rest) when nothing animates. */
    private double legAngle(@Nullable ControllerState state) {
        BoneSnapshot snapshot = BoneSnapshot.create(this.leg);
        if (state != null) {
            AnimationProcessor.createBoneSnapshots(state,
                    name -> name.equals("leg") ? Optional.of(snapshot) : Optional.empty());
        }
        return snapshot.getRotX();
    }

    /** Walks {@code frames} frames; returns the leg's angle on the last one. */
    private double walk(int frames) {
        this.moving = true;
        double angle = 0D;
        for (int i = 0; i < frames; i++) {
            angle = legAngle(frame());
        }
        return angle;
    }

    /**
     * Task 53: the leg moves from the pose it had when the walk stopped to rest over the transition ticks, in a
     * straight line, with no jump at the start (the stop frame repeats the last walk frame) or at the end; then the
     * controller animates nothing, also later, when GeckoLib would fade the empty clip's end a second time.
     */
    @Test
    void aStopBlendsTheBonesFromTheirStopPoseToRestOnce() {
        double stopPose = walk(PAST_A_LOOP_WRAP + 10);
        assertTrue(Math.abs(stopPose) > 0.1D, "the leg is away from rest when the walk stops: " + stopPose);
        this.moving = false;
        for (int i = 0; i < BLEND_FRAMES; i++) {
            ControllerState state = frame();
            assertNotNull(state, "still blending on frame " + i);
            assertEquals(stopPose * (1D - i / (double) BLEND_FRAMES), legAngle(state), 1.0E-5D, "frame " + i);
        }
        // This frame either ends the blend or is its last one, at 1 of the way (the frame times add up in floating
        // point); both show rest.
        assertEquals(0D, legAngle(frame()), 1.0E-5D, "at rest when the transition ticks are over");
        for (int i = 0; i < PAST_A_LOOP_WRAP; i++) {
            assertNull(frame(), "frame " + i + " after the blend");
        }
        assertFalse(this.controller.isAnimatingBones());
    }

    /** The blend's pose at its first, middle and last tick (5 ticks of 3 frames): 1, 0.6 and 0.2 of the stop pose. */
    @Test
    void theBlendPassesThroughTheStopPoseShareOfEachTick() {
        double stopPose = walk(PAST_A_LOOP_WRAP + 10);
        this.moving = false;
        double[] perTick = new double[DinoAnimator.MOVEMENT_TRANSITION_TICKS];
        for (int i = 0; i < BLEND_FRAMES; i++) {
            double angle = legAngle(frame());
            if (i % FRAMES_PER_TICK == 0) {
                perTick[i / FRAMES_PER_TICK] = angle;
            }
        }
        assertEquals(stopPose, perTick[0], 1.0E-5D, "first tick: the stop pose");
        assertEquals(stopPose * 0.6D, perTick[2], 1.0E-5D, "middle tick");
        assertEquals(stopPose * 0.2D, perTick[4], 1.0E-5D, "last tick");
    }

    /**
     * Why {@link DinoAnimator#blendToRest} stays on GeckoLib 5.5.8. GeckoLib's own stop blends to
     * rest from the clip's end pose, not from the pose on screen, so the leg jumps on the second
     * frame. It also blends at the controller's speed, so after a grazing walk (rate 0.25) it lasts
     * 60 frames, not 15. That walk stops in its first cycle, and its end pose is the rest.
     */
    @Test
    void geckoLibsOwnStopIsNotTheBlendToRest() {
        double stopPose = walk(PAST_A_LOOP_WRAP + 10);
        assertEquals(0.28D, stopPose, 1.0E-5D, "the leg when the walk stops");
        this.moving = false;
        this.bareStop = true;
        assertEquals(0.28D, legAngle(frame()), 1.0E-5D,
                "the first frame repeats the last walk frame");
        double second = legAngle(frame());
        assertEquals(0.653_33D, second, 0.05D, "the end pose, 0.7, one blend frame of 15 on");
        assertTrue(Math.abs(second - stopPose) > 0.2D,
                "a jump from the stop pose: " + stopPose + " to " + second);
        assertTrue(endsWithin(20), "the blend at speed 1 is over");

        this.walkClip = STRIDE;
        this.gaitRate = GRAZE_RATE;
        double slowPose = walk(30);
        assertTrue(Math.abs(slowPose) > 0.6D, "the leg is away from rest: " + slowPose);
        this.moving = false;
        for (int i = 0; i < 29; i++) {
            assertNotNull(frame(), "the slow blend still plays on frame " + i);
        }
        assertEquals(0D, legAngle(frame()), 1.0E-5D, "the end pose, and no part of the stop pose");
        assertTrue(endsWithin(40), "the slow blend is over within 70 frames");
    }

    /** Plays up to {@code frames} frames; returns whether the controller stopped on one of them. */
    private boolean endsWithin(int frames) {
        for (int i = 0; i < frames; i++) {
            if (frame() == null) {
                return true;
            }
        }
        return false;
    }

    /** A stop when nothing plays has nothing to blend: it ends at once. */
    @Test
    void aStopWithNothingPlayingEndsAtOnce() {
        this.moving = false;
        assertNull(frame());
        assertFalse(this.controller.isAnimatingBones());
    }

    /**
     * GeckoLib 5 blends a new clip in from one clip's pose. During the blend to rest that is the empty clip, and the
     * legs jumped to rest when a walk started then: a turn does so soon after a stop, a walk soon after a turn. So the
     * walk blends in from what still shows of the old pose.
     */
    @Test
    void aWalkThatStartsDuringTheBlendBlendsIn() {
        walk(PAST_A_LOOP_WRAP + 10);
        this.moving = false;
        double last = 0D;
        for (int i = 0; i < BLEND_FRAMES / 2; i++) {
            last = legAngle(frame());
        }
        this.moving = true;
        ControllerState start = frame();
        assertNotNull(start);
        assertEquals(0D, start.transitionTime(), "a new blend-in");
        assertNotNull(start.prevAnimationPoint());
        assertTrue(Math.abs(last) > 0.1D, "the old pose still shows: " + last);
        assertEquals(last, legAngle(start), 1.0E-5D,
                "the first frame repeats the last one of the blend to rest");
        double played = walk(PAST_A_LOOP_WRAP);
        assertTrue(this.controller.isAnimatingBones());
        assertNotEquals(0D, played, "the walk plays");
    }

    /**
     * Task 56: a slow walk (a grazing Velociraptor, rate 0.25) that stops at the end of the gait's shortest hold
     * ({@link MovementGait#HOLD_TICKS}) blends to rest from the pose on screen. Its ease-in played
     * at speed 1 for five ticks, so it was over before the stop.
     */
    @Test
    void aSlowWalkThatStopsAfterItsHoldBlendsToRestWithoutAJump() {
        double lastWalkFrame = walkASlowStrideForTheHold();
        assertFalse(this.controller.isTransitioning(), "the ease-in is over before the hold ends");
        this.moving = false;
        assertEquals(lastWalkFrame, legAngle(frame()), 1.0E-5D, "the first blend frame repeats the last walk frame");
    }

    /**
     * The rule before Task 56 played the ease-in at the gait rate too: 5 / 0.25 = 20 ticks, so the same stop lands
     * inside it. GeckoLib's own point there is the clip's first frame, about 60 % of its pose away
     * from the pose shown (rest eased about 40 % of the way to that frame). The blend to rest
     * starts from the pose shown.
     */
    @Test
    void aStopInsideTheEaseInBlendsToRestWithoutAJump() {
        this.easeInAtGaitRate = true;
        double lastWalkFrame = walkASlowStrideForTheHold();
        assertTrue(this.controller.isTransitioning(), "the stop lands inside the ease-in");
        this.moving = false;
        double firstBlendFrame = legAngle(frame());
        assertTrue(Math.abs(lastWalkFrame) < STRIDE_START / 2D,
                "the walk is not in yet: " + lastWalkFrame);
        assertEquals(lastWalkFrame, firstBlendFrame, 1.0E-5D,
                "the first blend frame repeats the last walk frame");
    }

    /**
     * Starts {@link #STRIDE} from rest at {@link #GRAZE_RATE} and walks it {@link MovementGait#HOLD_TICKS}, the
     * earliest tick the gait can stop; returns the leg's angle on the last walk frame.
     */
    private double walkASlowStrideForTheHold() {
        this.walkClip = STRIDE;
        this.gaitRate = GRAZE_RATE;
        return walk(MovementGait.HOLD_TICKS * FRAMES_PER_TICK);
    }

    /** With no from-point, GeckoLib 5 fades from the first frame toward rest and jumps back (the start pop). */
    @Test
    void firstStartBlendsFromRest() {
        this.moving = true;
        this.gaitRate = GRAZE_RATE;
        ControllerState start = frame();
        assertNotNull(start);
        assertEquals(0D, start.transitionTime());
        assertNotNull(start.prevAnimationPoint());
        assertEquals(1D, this.controller.getAnimationSpeed(), 1.0E-9D);
        assertEquals(1D / 60D, frame().transitionTime(), 1.0E-9D);
    }

    /** After the blend nothing plays, so a restart needs the rest point as much as a first start does. */
    @Test
    void startAfterAStopBlendsFromRest() {
        walk(PAST_A_LOOP_WRAP);
        this.moving = false;
        for (int i = 0; i <= BLEND_FRAMES + 1; i++) {
            frame();
        }
        assertFalse(this.controller.isAnimatingBones());
        this.moving = true;
        ControllerState start = frame();
        assertNotNull(start);
        assertEquals(0D, start.transitionTime());
        assertNotNull(start.prevAnimationPoint());
    }

    /**
     * GeckoLib clears the from-point at a loop wrap and {@code setAndContinue} sets the same clip every frame: the rest
     * point is only for a new start, so a playing clip keeps GeckoLib's own (empty) from-point.
     */
    @Test
    void aPlayingClipKeepsItsOwnFromPoint() {
        walk(PAST_A_LOOP_WRAP);
        ControllerState playing = frame();
        assertNotNull(playing);
        assertNull(playing.prevAnimationPoint());
    }

    /** Starts {@link #STRIDE} from rest as the movement handler does, running on under its ease-in. */
    private PlayState walkUnderBlend(AnimationTest<Animatable> test) {
        ((RestartableAnimationController<?>) test.controller()).runUnderBlend(this.gaitRate);
        return DinoAnimator.playGait(test, STRIDE, this.gaitRate, null);
    }

    /** One frame of a controller of this test; {@code null} when it animates no bone. */
    private @Nullable ControllerState frameOf(RestartableAnimationController<Animatable> controller) {
        return controller.extractControllerState(this.animatable, this.renderState, null, null, this.model);
    }

    private RestartableAnimationController<Animatable> legController() {
        return new RestartableAnimationController<>("legs", DinoAnimator.MOVEMENT_TRANSITION_TICKS,
                this::walkUnderBlend);
    }

    /**
     * F2.2: the legs step from the first tick of a walk. At the rate 0.5 a leg clip moves on by a 40th of a second per
     * tick through its ease-in, and the leg is as far on its way from rest to that pose as the ease-in is: after 3 of 5
     * ticks the clip is at 0.075 seconds, where the leg stands at 0.7 x 0.925, and the leg shows 0.6 of that.
     */
    @Test
    void aLegClipRunsOnUnderItsEaseInAtTheGaitRate() {
        this.gaitRate = 0.5D;
        RestartableAnimationController<Animatable> legs = legController();
        ControllerState start = frameOf(legs);
        assertEquals(0D, legAngle(start), 1.0E-5D, "it starts from rest");
        for (int i = 1; i <= 9; i++) {
            this.age += 1D / FRAMES_PER_TICK;
            ControllerState state = frameOf(legs);
            assertEquals(i / 3D * 0.025D, legs.getCurrentAnimationTime(), 1.0E-9D, "the time of the clip, frame " + i);
            double share = i / 3D / 5D;
            double pose = STRIDE_START * (1D - i / 3D * 0.025D);
            assertEquals(pose * share, Math.abs(legAngle(state)), 1.0E-5D, "the leg on frame " + i);
        }
    }

    /**
     * The clip goes on after its ease-in from where it is: it moves by the same time on each frame, also on the frame
     * that ends the ease-in, and the leg makes no jump there.
     */
    @Test
    void aLegClipGoesOnAfterItsEaseInFromWhereItIs() {
        this.gaitRate = 0.5D;
        RestartableAnimationController<Animatable> legs = legController();
        frameOf(legs);
        double before = 0D;
        double angle = 0D;
        int easeInFrames = 0;
        for (int i = 1; i <= 100; i++) {
            this.age += 1D / FRAMES_PER_TICK;
            ControllerState state = frameOf(legs);
            double now = legs.getCurrentAnimationTime();
            assertEquals(1D / 120D, now - before, 1.0E-6D, "the clip on frame " + i);
            double next = legAngle(state);
            // A step of the ease-in is at most 0.7 / 15.
            assertTrue(Math.abs(next - angle) < 0.05D, "a jump on frame " + i + ": " + angle + " to " + next);
            easeInFrames += legs.isTransitioning() ? 1 : 0;
            before = now;
            angle = next;
        }
        assertEquals(BLEND_FRAMES, easeInFrames, 1D, "the ease-in lasts its 5 ticks, whatever the rate");
    }

    /**
     * A Gallimimus that starts to run steps its walk clip up to six times as fast. Its legs still take 5 ticks from
     * rest into the clip, so they do not jump from the stand.
     */
    @Test
    void aFastLegClipKeepsTheLengthOfItsEaseIn() {
        this.gaitRate = 6D;
        RestartableAnimationController<Animatable> legs = legController();
        frameOf(legs);
        int easeInFrames = 0;
        for (int i = 1; i <= 30; i++) {
            this.age += 1D / FRAMES_PER_TICK;
            frameOf(legs);
            easeInFrames += legs.isEasingIn() ? 1 : 0;
            // The clip lasts a second: it is at 0.1 seconds per frame, and starts again after 10 frames.
            double sinceFrame = Math.IEEEremainder(legs.getCurrentAnimationTime() - i * 0.1D, 1D);
            assertEquals(0D, sinceFrame, 1.0E-6D, "the time of the clip on frame " + i);
        }
        assertEquals(BLEND_FRAMES, easeInFrames, 1D);
    }

    /** A rate that changes under the ease-in counts from its own frame on. */
    @Test
    void aLegClipFollowsTheGaitRateUnderItsEaseIn() {
        this.gaitRate = 0.2D;
        RestartableAnimationController<Animatable> legs = legController();
        frameOf(legs);
        this.age += 1D / FRAMES_PER_TICK;
        this.gaitRate = 0.8D;
        frameOf(legs);
        assertEquals(0.2D / 60D, legs.getCurrentAnimationTime(), 1.0E-9D);
        this.age += 1D / FRAMES_PER_TICK;
        frameOf(legs);
        assertEquals(1D / 60D, legs.getCurrentAnimationTime(), 1.0E-9D, "a frame at 0.2 and one at 0.8");
    }

    /**
     * A main clip that starts while the legs still ease in blends from the pose that the player saw
     * last: the leg clip where it was, with its share of the ease-in. The leg clip has moved on
     * before the main one starts, and it runs on, and the pose that the main clip got does not move
     * with it.
     */
    @Test
    void aMainClipThatStartsUnderTheEaseInKeepsThePoseThatItGot() {
        RestartableAnimationController<Animatable> legs = legController();
        for (int i = 0; i < 7; i++) {
            this.age += 1D / FRAMES_PER_TICK;
            frameOf(legs);
        }
        RestartableAnimationController<Animatable> main = new RestartableAnimationController<>(
                "main", DinoAnimator.MAIN_TRANSITION_TICKS, test -> {
                    ((RestartableAnimationController<?>) test.controller()).setAnimation(
                            WALK, legs, RestartableAnimationController.HandOver.SHARED_BONES);
                    return PlayState.CONTINUE;
                });
        // The sixth frame: 5 frames into the clip at rate 1, and 5 of 15 into the ease-in from
        // rest.
        double handedOver = STRIDE_START * (1D - 5D / 60D) * 5D / 15D;
        assertEquals(handedOver, Math.abs(legAngle(frameOf(main))), 1.0E-5D,
                "the pose that the legs show");
        for (int i = 1; i <= 40; i++) {
            this.age += 1D / FRAMES_PER_TICK;
            frameOf(legs);
            ControllerState state = frameOf(main);
            if (main.isTransitioning()) {
                // WALK stands at 0 on its first frame.
                assertEquals(handedOver * (1D - i / 15D), Math.abs(legAngle(state)), 1.0E-5D, "main frame " + i);
            }
        }
    }

    /** The first frame of an animal of the world after {@code ticks} ticks in which no frame drew it. */
    private @Nullable ControllerState frameAfterAGap(int ticks) {
        this.age += ticks;
        this.renderState.addGeckolibData(RestartableAnimationController.BACK_IN_VIEW, true);
        ControllerState state = frame();
        this.renderState.getDataMap().clear();
        return state;
    }

    /**
     * The animal changed from one clip to another while nobody saw it. It does not blend from the old pose: the first
     * frame is the first one of the new clip, and the clip goes on from there.
     */
    @Test
    void afterAGapTheFirstFrameShowsThePoseOfThePresentClip() {
        walk(PAST_A_LOOP_WRAP + 10);
        this.walkClip = STRIDE;

        ControllerState back = frameAfterAGap(20);

        assertNotNull(back);
        assertNull(back.prevAnimationPoint(), "a pose to blend from is left");
        assertEquals(STRIDE_START, legAngle(back), 1.0E-5D);
        assertFalse(this.controller.isTransitioning());
        for (int i = 1; i < 30; i++) {
            assertEquals(STRIDE_START * (1D - i / 60D), legAngle(frame()), 1.0E-5D, "frame " + i);
        }
    }

    /** With no gap the same change of clip blends, so the leg starts at its old pose. */
    @Test
    void withNoGapTheSameChangeOfClipBlends() {
        double walked = walk(PAST_A_LOOP_WRAP + 10);
        this.walkClip = STRIDE;
        assertEquals(walked, legAngle(frame()), 1.0E-5D);
        assertTrue(this.controller.isTransitioning());
    }

    /** A clip that ran through the gap keeps its clock: 100 frames and 7 ticks are 120 frames, less 15 of the blend. */
    @Test
    void afterAGapAWalkGoesOnWhereItWouldBe() {
        walk(100);
        assertEquals(RAMP * (99 - 15 + 21 + 1 - 60) / 60D, legAngle(frameAfterAGap(7)), 1.0E-5D);
    }

    /** The blend itself ends too: a walk that had begun two frames before the gap shows its clip. */
    @Test
    void aBlendThatRanBeforeTheGapEnds() {
        this.walkClip = STRIDE;
        walk(3);
        assertTrue(this.controller.isTransitioning());
        ControllerState back = frameAfterAGap(1);
        assertNotNull(back);
        assertFalse(this.controller.isTransitioning());
        assertEquals(STRIDE_START, legAngle(back), 1.0E-5D);
    }

    /** An animal that stopped while nobody saw it stands: its legs do not ease out of the walk. */
    @Test
    void anAnimalThatStoppedInTheGapStands() {
        walk(PAST_A_LOOP_WRAP + 10);
        this.moving = false;
        assertNull(frameAfterAGap(20));
        assertNull(frame());
        assertFalse(this.controller.isAnimatingBones());
    }

    /** The animal died 60 ticks ago, and its clip lasts 40. One that died 20 ticks ago falls on from the middle. */
    @Test
    void aHeldDeathClipIsAtItsEndAfterAGap() {
        walk(PAST_A_LOOP_WRAP + 10);
        this.stateClip = DEAD;
        this.stateBegan = this.age + 40;
        assertEquals(DEAD_END, legAngle(frameAfterAGap(100)), 1.0E-5D);
        for (int i = 0; i < PAST_A_LOOP_WRAP; i++) {
            assertEquals(DEAD_END, legAngle(frame()), 1.0E-5D, "frame " + i);
        }

        RestartableAnimationControllerTest falling = new RestartableAnimationControllerTest();
        falling.walk(PAST_A_LOOP_WRAP + 10);
        falling.stateClip = DEAD;
        falling.stateBegan = falling.age + 80D + 1D / FRAMES_PER_TICK;
        assertEquals(DEAD_END / 2D, falling.legAngle(falling.frameAfterAGap(100)), 1.0E-5D);
        for (int i = 1; i <= 60; i++) {
            assertEquals(DEAD_END * (0.5D + i / 120D), falling.legAngle(falling.frame()), 1.0E-5D, "frame " + i);
        }
        assertEquals(DEAD_END, falling.legAngle(falling.frame()), 1.0E-5D);
    }

    /** The lie-down clip of a Dilophosaurus loops: 50 ticks after its start it is in the middle of its third loop. */
    @Test
    void aStateWithAClipThatLoopsIsInItsLoopAfterAGap() {
        this.stateClip = WALK;
        this.stateBegan = 1D / FRAMES_PER_TICK;
        this.moving = true;
        frame();
        assertEquals(RAMP / 2D, legAngle(frameAfterAGap(50)) - RAMP / 60D, 1.0E-5D);
    }

    /**
     * As {@code CarcassRenderer} lays its animal down: two frames ten minutes apart. After that its age stands still,
     * and its state is as young as at the first frame, because no tick reaches it. A player who looks away and back
     * makes a gap, but the animal of a carcass gets no {@link RestartableAnimationController#BACK_IN_VIEW}.
     */
    @Test
    void theCarcassAnimalKeepsTheLastFrameOfItsDeathClipAfterAGap() {
        this.stateClip = DEAD;
        this.stateBegan = 12_000D;
        this.age = -1D / FRAMES_PER_TICK;
        frame();
        this.age = 12_000D - 1D / FRAMES_PER_TICK;
        assertEquals(DEAD_END, legAngle(frame()), 1.0E-5D);

        for (int i = 0; i < 20; i++) {
            this.age = 12_000D - 1D / FRAMES_PER_TICK;
            assertEquals(DEAD_END, legAngle(frame()), 1.0E-5D, "frame " + i + " after the player looked away");
        }

        // The control: with the ticket this animal would stand up.
        this.age = 12_000D - 1D / FRAMES_PER_TICK;
        assertEquals(0D, legAngle(frameAfterAGap(0)), 1.0E-5D);
    }

    private static final class Animatable implements GeoAnimatable {
        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return null;
        }
    }
}
