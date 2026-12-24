package net.dumbcode.projectnublar.clientgametest;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.constant.DataTickets;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.ToDoubleBiFunction;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The bones of one frame that the game drew, copied out of GeckoLib's own render pass. It does not
 * read the animal, because that would move its clip on.
 *
 * @param age the age of the animal or of the world that the frame shows, in ticks
 * @param model from the model's space to the space round the camera: the place, the heading and the
 *     size of the whole model
 * @param bones each bone that draws a cube, itself or through a child, by its name
 * @param clips what each controller plays in the frame, by its name
 */
record BonePose(double age, Matrix4f model, Map<String, Bone> bones, Map<String, Playing> clips) {
    /** No bone turned or moved. */
    static final Step NONE = new Step("no bone", 0);

    /** Every bone. */
    static final Predicate<String> ALL = _ -> true;

    private static final float UNITS_PER_BLOCK = 16;

    /** Copies the bones of the render pass that the game draws now. Client thread only. */
    static BonePose read(RenderPassInfo<?> info) {
        Map<String, Bone> bones = new LinkedHashMap<>();
        // GeckoLib puts the frame's pose on the shared bones only while this runs.
        info.renderPosed(() -> {
            for (GeoBone bone : info.model().topLevelBones()) {
                collect(bone, bones);
            }
        });
        return new BonePose(
                info.renderState().getAnimatableAge(),
                new Matrix4f(info.getModelRenderMatrixState()),
                bones,
                playing(info));
    }

    private static Map<String, Playing> playing(RenderPassInfo<?> info) {
        Map<String, Playing> clips = new LinkedHashMap<>();
        AnimatableManager<?> manager = info.getGeckolibData(DataTickets.ANIMATABLE_MANAGER);
        if (manager != null) {
            manager.getAnimationControllers()
                    .forEach((name, controller) -> clips.put(name, Playing.of(controller)));
        }
        return clips;
    }

    /** Returns what a controller plays in this frame. */
    Playing playing(String controller) {
        return this.clips.getOrDefault(controller, Playing.NOTHING);
    }

    /** Adds the bone and its children; returns true when one of them draws a cube. */
    private static boolean collect(GeoBone bone, Map<String, Bone> found) {
        boolean draws = bone instanceof CuboidGeoBone cuboid && cuboid.cubes.length > 0;
        for (GeoBone child : bone.children()) {
            draws |= collect(child, found);
        }
        if (draws) {
            found.put(bone.name(), Bone.of(bone));
        }
        return draws;
    }

    /** Returns the bone that turned the most against its parent since another frame. */
    Step largestTurn(BonePose before, Predicate<String> isWanted) {
        return largest(turns(before, isWanted));
    }

    /** Returns the bone that moved the most against its parent since another frame, in units. */
    Step largestMove(BonePose before, Predicate<String> isWanted) {
        return largest(moves(before, isWanted));
    }

    /** Returns how far each bone turned against its parent since another frame, in degrees. */
    Map<String, Double> turns(BonePose before, Predicate<String> isWanted) {
        return steps(before, isWanted, (old, now) -> degrees(old.turn(), now.turn()));
    }

    /** Returns how far each bone moved against its parent since another frame, in units. */
    Map<String, Double> moves(BonePose before, Predicate<String> isWanted) {
        return steps(before, isWanted, (old, now) -> old.shift().distance(now.shift()));
    }

    private Map<String, Double> steps(
            BonePose before, Predicate<String> isWanted, ToDoubleBiFunction<Bone, Bone> step) {
        Map<String, Double> steps = new LinkedHashMap<>();
        this.bones.forEach((name, now) -> {
            Bone old = before.bones.get(name);
            if (old != null && isWanted.test(name)) {
                steps.put(name, step.applyAsDouble(old, now));
            }
        });
        return steps;
    }

    private static Step largest(Map<String, Double> steps) {
        Step largest = NONE;
        for (Map.Entry<String, Double> step : steps.entrySet()) {
            if (step.getValue() > largest.amount()) {
                largest = new Step(step.getKey(), step.getValue());
            }
        }
        return largest;
    }

    /** Returns the pitch and the yaw of a bone against its parent, with its rest pose, as text. */
    String angles(String bone) {
        Bone found = this.bones.get(bone);
        if (found == null) {
            return bone + " is not in this model";
        }
        Vector3f angles = found.turn().getEulerAnglesZYX(new Vector3f());
        return "%s pitch %.2f, yaw %.2f"
                .formatted(bone, Math.toDegrees(angles.x), Math.toDegrees(angles.y));
    }

    /** Returns the angle between two turns. A bone with no size has no turn: 0. */
    static double degrees(Quaternionf from, Quaternionf to) {
        double dot =
                (double) from.x * to.x
                        + (double) from.y * to.y
                        + (double) from.z * to.z
                        + (double) from.w * to.w;
        double degrees = Math.toDegrees(2 * Math.acos(Math.min(1, Math.abs(dot))));
        return Double.isFinite(degrees) ? degrees : 0;
    }

    /**
     * What a controller plays.
     *
     * @param clip the name of the clip, empty for none
     * @param seconds the place on its timeline, which begins with the blend
     * @param isBlend whether it still blends into the clip
     */
    record Playing(String clip, double seconds, boolean isBlend) {
        static final Playing NOTHING = new Playing("", 0, false);

        private static Playing of(AnimationController<?> controller) {
            RawAnimation clip = controller.getCurrentRawAnimation();
            return clip == null
                    ? NOTHING
                    : new Playing(
                            clip.getAnimationStages().getFirst().animationName(),
                            controller.getCurrentTimelineTime(),
                            controller.isTransitioning());
        }

        @Override
        public String toString() {
            return this.clip.isEmpty()
                    ? "nothing"
                    : "%s at %.3f s%s"
                            .formatted(this.clip, this.seconds, this.isBlend ? " (blend)" : "");
        }
    }

    /**
     * One bone against its parent.
     *
     * @param turn the turn, its rest pose with it
     * @param shift how far its pivot is from the place in the rest pose, in units
     */
    record Bone(Quaternionf turn, Vector3f shift) {
        /** Reads a bone that has the pose of the frame. The bone can have a size of its own. */
        static Bone of(GeoBone bone) {
            PoseStack pose = new PoseStack();
            RenderUtil.prepMatrixForBone(pose, bone);
            Matrix4f place = pose.last().pose();
            Vector3f pivot =
                    new Vector3f(bone.pivotX(), bone.pivotY(), bone.pivotZ()).div(UNITS_PER_BLOCK);
            Vector3f shift =
                    place.transformPosition(pivot, new Vector3f()).sub(pivot).mul(UNITS_PER_BLOCK);
            return new Bone(place.getUnnormalizedRotation(new Quaternionf()), shift);
        }
    }

    /**
     * How far one bone went between two frames.
     *
     * @param bone the bone's name
     * @param amount degrees of a turn, or units (a sixteenth of a block) of a move
     */
    record Step(String bone, double amount) {}
}
