package net.dumbcode.projectnublar.entity.dinosaur.animation;

import com.geckolib.animation.state.AnimationPoint;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.Keyframe;
import com.geckolib.cache.animation.KeyframeStack;
import it.unimi.dsi.fastutil.objects.Reference2DoubleOpenHashMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * Where the feet of a species are in its walk clip. A phase is a place in the clip, 0 at its start
 * and 1 at its end. The numbers are measured from the model and clip files, and {@code
 * StandingFeetTest} checks them against the files.
 *
 * @param startPhase the phase in which a walk begins when the legs are in their default pose: the
 *     one in which the feet go little over the ground when the legs in the air are lifted
 * @param startLift how much of its {@link Lift} such a leg gets in that start: less than on the way
 *     to the default pose where the walk itself lifts it too
 * @param bodyBones the bones that carry the legs
 * @param hips the uppermost bone of each leg, and the bone of the body that carries it and moves in
 *     the walk; empty when none moves
 * @param steps the step of each leg, in the order in which the feet land in the walk
 */
record WalkLegs(
        double startPhase,
        double startLift,
        Set<String> bodyBones,
        Map<String, String> hips,
        Map<Leg, Step> steps) {
    /** One leg. The two legs of a biped are hind legs. */
    enum Leg {
        LEFT,
        RIGHT,
        FRONT_LEFT,
        FRONT_RIGHT;

        /** Returns the leg of a bone by its name, or {@code null} when it is part of none. */
        static @Nullable Leg ofBone(String bone) {
            boolean isLeft = bone.contains("Left");
            if (!isLeft && !bone.contains("Right")) {
                return null;
            }
            if (startsWithAny(bone, FRONT_BONES)
                    || bone.startsWith("foot") && bone.contains("Front")) {
                return isLeft ? FRONT_LEFT : FRONT_RIGHT;
            }
            if (startsWithAny(bone, HIND_BONES)) {
                return isLeft ? LEFT : RIGHT;
            }
            return null;
        }

        /** Returns whether a bone of a leg is its foot or a toe. */
        static boolean isFoot(String bone) {
            return bone.startsWith("foot") || bone.startsWith("toe") || bone.startsWith("hand");
        }

        /** Returns the name of the same bone on the other side. */
        static String otherSide(String bone) {
            return bone.contains("Left")
                    ? bone.replace("Left", "Right")
                    : bone.replace("Right", "Left");
        }

        private static boolean startsWithAny(String bone, Set<String> starts) {
            for (String start : starts) {
                if (bone.startsWith(start)) {
                    return true;
                }
            }
            return false;
        }
    }

    /** The farthest turn of a leg bone and of a body bone in {@link #canStandIn}, in degrees. */
    private static final double MOST_LEG_TURN = 24;

    private static final double MOST_BODY_TURN = 12;

    private static final Set<String> FRONT_BONES = Set.of("delt", "bicep", "forearm", "hand");
    private static final Set<String> HIND_BONES =
            Set.of("thigh", "leg", "calf", "ankle", "foot", "toe");

    /**
     * One step of a foot.
     *
     * @param lands the phase in which the foot is down, in front
     * @param onGround the part of the clip in which it stays there and goes back under the body,
     *     until it lifts or its toes turn into the ground
     * @param lift the pose that takes the foot of a standing animal off the ground
     */
    record Step(double lands, double onGround, Lift lift) {
        /**
         * Returns the phase of the leg when the animal stands still in a phase of the walk. A foot
         * on the ground stays where it is. A foot in the air is put down below the place where it
         * is: there the leg stands as it does some time before, while the foot is on the ground.
         */
        double standingPhase(double phase) {
            if (isOnGround(phase)) {
                return phase;
            }
            double inTheAir = fraction(phase - this.lands) - this.onGround;
            double wayToTheFront = inTheAir / (1 - this.onGround);
            return fraction(this.lands + this.onGround * (1 - wayToTheFront));
        }

        /** Returns whether the walk has the foot on the ground in a phase. */
        boolean isOnGround(double phase) {
            return fraction(phase - this.lands) <= this.onGround;
        }

        /** Returns the part of the clip in which the foot is in the air. */
        double inTheAir() {
            return 1 - this.onGround;
        }
    }

    /**
     * A leg that is bent a little, so that its foot is some pixels straight above its default
     * place: no more than it needs to go there without a drag. The swing of the walk has the foot
     * hardly off the ground there. Another clip of the species has that bend.
     *
     * @param clip the name of that clip
     * @param phase the point of it, 0 at its start and 1 at its end
     * @param share how much of the bend is taken; more than 1 where the clip bends the leg too
     *     little
     * @param isMirrored whether it is the bend of the leg on the other side, mirrored
     */
    record Lift(String clip, double phase, double share, boolean isMirrored) {}

    /**
     * By the id of the species, and by that of a model whose walk is not the one of its species.
     * The Velociraptor calls its left thigh {@code thighLeft} and its right one {@code
     * legUpperRight}, so a mirrored bend leaves its thigh as it is and lifts the foot with the
     * other bones of the leg.
     */
    private static final Map<String, WalkLegs> SPECIES =
            Map.of(
                    "velociraptor",
                            biped(
                                    0.813,
                                    1,
                                    Set.of("root", "root_main"),
                                    Map.of("thighLeft", "root_main", "legUpperRight", "root_main"),
                                    mirroredStep(0.932, 0.646, "pounce", 0.538, 0.45),
                                    mirroredStep(0.417, 0.714, "drink", 0.25, 0.55)),
                    "gallimimus",
                            biped(
                                    0.938,
                                    1,
                                    Set.of("root"),
                                    Map.of("legUpperLeft", "root", "legUpperRight", "root"),
                                    mirroredStep(0, 0.568, "drink", 0.16, 0.85),
                                    step(0.526, 0.516, "drink", 0.16, 0.85)),
                    "dilophosaurus",
                            biped(
                                    0.188,
                                    1,
                                    Set.of("bone"),
                                    Map.of("thighLeft", "bone", "thighRight", "bone"),
                                    mirroredStep(0.193, 0.526, "eat1", 0.845, 1.4),
                                    step(0.693, 0.526, "eat1", 0.845, 1.4)),
                    "tyrannosaurus_rex",
                            biped(
                                    0.333,
                                    1,
                                    Set.of("root", "root_low"),
                                    Map.of(),
                                    mirroredStep(0.968, 0.532, "getup", 0.642, 0.28),
                                    step(0.473, 0.532, "getup", 0.642, 0.28)),
                    "triceratops",
                            new WalkLegs(
                                    0.083,
                                    0.6,
                                    Set.of("Root"),
                                    Map.of(),
                                    Map.of(
                                            Leg.LEFT, step(0.422, 0.578, "move.walk", 0.233, 0.8),
                                            Leg.RIGHT,
                                                    mirroredStep(
                                                            0.859, 0.531, "move.walk", 0.233, 0.8),
                                            Leg.FRONT_LEFT,
                                                    mirroredStep(0.667, 0.583, "ram", 0.737, 0.28),
                                            Leg.FRONT_RIGHT,
                                                    step(0.167, 0.651, "ram", 0.737, 0.38))),
                    "brachiosaurus",
                            new WalkLegs(
                                    0.146,
                                    0.5,
                                    Set.of("root", "hips"),
                                    Map.of("thighLeft", "root", "thighRight", "root"),
                                    Map.of(
                                            Leg.LEFT, step(0.17, 0.74, "swim", 0.594, 0.65),
                                            Leg.RIGHT,
                                                    mirroredStep(0.67, 0.74, "swim", 0.594, 0.65),
                                            Leg.FRONT_LEFT,
                                                    step(0.979, 0.531, "attack1", 0.562, 0.9),
                                            Leg.FRONT_RIGHT,
                                                    step(0.479, 0.531, "eat_tall", 0.688, 0.3))),
                    "brachiosaurus_sorna",
                            new WalkLegs(
                                    0.083,
                                    0.75,
                                    Set.of("Root", "hips"),
                                    Map.of("deltLeft", "hips", "deltRight", "hips"),
                                    Map.of(
                                            Leg.LEFT,
                                                    mirroredStep(0.276, 0.724, "rest2", 0.08, 0.55),
                                            Leg.RIGHT, step(0.766, 0.719, "rest2", 0.11, 0.4),
                                            Leg.FRONT_LEFT, step(0.14, 0.65, "rest2", 0.17, 0.3),
                                            Leg.FRONT_RIGHT,
                                                    step(0.51, 0.661, "sniffground", 0.97, 0.65))),
                    // Its walk on four legs. It has no stance on two: it comes down when it stops.
                    "parasaurolophus",
                            new WalkLegs(
                                    0.1,
                                    0.6,
                                    Set.of("root", "hips"),
                                    Map.of("thighLeft", "root", "thighRight", "root"),
                                    Map.of(
                                            Leg.LEFT,
                                                    mirroredStep(
                                                            0.24, 0.56, "move.walk", 0.542, 0.4),
                                            Leg.RIGHT,
                                                    mirroredStep(
                                                            0.74, 0.56, "move.walk", 0.042, 0.4),
                                            Leg.FRONT_LEFT,
                                                    step(0.46, 0.6, "drop_to_quadruped", 0.042, 0.15),
                                            Leg.FRONT_RIGHT,
                                                    step(
                                                            0.96,
                                                            0.6,
                                                            "drop_to_quadruped",
                                                            0.042,
                                                            0.15))));

    /** Keeps the legs in the order in which their feet land in the walk. */
    WalkLegs {
        List<Map.Entry<Leg, Step>> inOrder = new ArrayList<>(steps.entrySet());
        inOrder.sort(Comparator.comparingDouble(leg -> leg.getValue().lands()));
        Map<Leg, Step> sorted = new LinkedHashMap<>();
        inOrder.forEach(leg -> sorted.put(leg.getKey(), leg.getValue()));
        steps = Collections.unmodifiableMap(sorted);
    }

    /** Returns the legs of a species by its registry id, or {@code null} for one not measured. */
    static @Nullable WalkLegs of(String speciesId) {
        return SPECIES.get(speciesId);
    }

    /**
     * Returns the legs of a model, or those of its species when the model has none of its own.
     *
     * @param model the id of the model that the animal draws
     * @param speciesId the registry id of its species
     * @return the legs, or {@code null} for a species that is not measured
     */
    static @Nullable WalkLegs of(String model, String speciesId) {
        WalkLegs ofModel = SPECIES.get(model);
        return ofModel == null ? SPECIES.get(speciesId) : ofModel;
    }

    private static WalkLegs biped(
            double startPhase,
            double startLift,
            Set<String> bodyBones,
            Map<String, String> hips,
            Step left,
            Step right) {
        return new WalkLegs(
                startPhase, startLift, bodyBones, hips, Map.of(Leg.LEFT, left, Leg.RIGHT, right));
    }

    private static Step step(
            double lands, double onGround, String liftClip, double liftPhase, double liftShare) {
        return new Step(lands, onGround, new Lift(liftClip, liftPhase, liftShare, false));
    }

    /** Returns a step whose lift is the bend of the leg on the other side. */
    private static Step mirroredStep(
            double lands, double onGround, String liftClip, double liftPhase, double liftShare) {
        return new Step(lands, onGround, new Lift(liftClip, liftPhase, liftShare, true));
    }

    /**
     * Returns the phase of a bone when the animal stands still in a phase of the walk, or NaN for a
     * bone that carries no foot.
     */
    double standingPhase(String bone, double phase) {
        if (this.bodyBones.contains(bone)) {
            return phase;
        }
        Leg leg = Leg.ofBone(bone);
        Step step = leg == null ? null : this.steps.get(leg);
        return step == null ? Double.NaN : step.standingPhase(phase);
    }

    /**
     * Returns whether a stance goes with a clip, to which it is added. A clip that turns a leg or
     * the body farther pushes a foot of a stride into the ground: a Brachiosaurus bends its front
     * legs by 74 degrees when it sniffs there, and a foot was 0.57 blocks deep.
     *
     * @param clip a point of the clip
     */
    boolean canStandIn(AnimationPoint clip) {
        // The keys are numbers, or formulas of the time, which count as at time 0.
        ControllerState state =
                new ControllerState(
                        clip, null, -1, 0, false, null, null, new Reference2DoubleOpenHashMap<>());
        for (BoneAnimation bone : clip.animation().boneAnimations()) {
            // The arms of a biped, the neck and the tail move no foot.
            if (Double.isNaN(standingPhase(bone.boneName(), 0))) {
                continue;
            }
            boolean isBody = this.bodyBones.contains(bone.boneName());
            double most = isBody ? MOST_BODY_TURN : MOST_LEG_TURN;
            if (mostTurn(bone.rotationKeyFrames(), state) > most) {
                return false;
            }
        }
        return true;
    }

    /** Returns the farthest that a bone is from rest on one axis, in degrees. */
    private static double mostTurn(KeyframeStack turns, ControllerState state) {
        double most = mostTurn(turns.xKeyframes(), state);
        most = Math.max(most, mostTurn(turns.yKeyframes(), state));
        return Math.toDegrees(Math.max(most, mostTurn(turns.zKeyframes(), state)));
    }

    private static double mostTurn(Keyframe[] keys, ControllerState state) {
        double most = 0;
        for (Keyframe key : keys) {
            most = Math.max(most, Math.abs(key.startValue().get(state)));
            most = Math.max(most, Math.abs(key.endValue().get(state)));
        }
        return most;
    }

    private static double fraction(double value) {
        return value - Math.floor(value);
    }
}
