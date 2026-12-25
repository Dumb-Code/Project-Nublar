package net.dumbcode.projectnublar.clientgametest;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.AnimationProcessor;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.constant.DataTickets;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.client.renderer.DinosaurRenderer;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/**
 * Keeps the clips and the bone rotations of each frame that the game itself drew of a species, in
 * the order of drawing, so a test sees the real order of ticks and frames. This render layer adds
 * nothing to the picture and moves no clip on. Client thread only.
 */
final class DrawnPoses extends GeoRenderLayer<Dinosaur, Void, LivingEntityRenderState> {
    /** The names of the two controllers of a dinosaur ({@code Dinosaur.registerControllers}). */
    private static final String MOVEMENT = "movement";

    private static final String MAIN = "dino_controller";

    private final List<Frame> frames = new ArrayList<>();
    private boolean isOn;

    private DrawnPoses(DinosaurRenderer renderer) {
        super(renderer);
    }

    /**
     * Starts to keep the frames of a species. The species must have one animal in view.
     *
     * @param animal the animal
     */
    static DrawnPoses start(Minecraft client, Dinosaur animal) {
        DrawnPoses poses =
                DinosaurPasses.findOrAdd(client, animal, DrawnPoses.class, DrawnPoses::new);
        poses.frames.clear();
        poses.isOn = true;
        return poses;
    }

    /** Stops keeping frames and returns those since the start, in the order of drawing. */
    List<Frame> stop() {
        this.isOn = false;
        List<Frame> taken = List.copyOf(this.frames);
        this.frames.clear();
        return taken;
    }

    @Override
    public void submitRenderTask(
            RenderPassInfo<LivingEntityRenderState> info, SubmitNodeCollector renderTasks) {
        // A drawing of a test is not one of the game.
        if (!this.isOn || renderTasks instanceof DrawnAnimal) {
            return;
        }
        LivingEntityRenderState state = info.renderState();
        AnimatableManager<?> manager = state.getGeckolibData(DataTickets.ANIMATABLE_MANAGER);
        ControllerState[] controllers =
                state.getGeckolibData(DataTickets.ANIMATION_CONTROLLER_STATES);
        if (manager == null || controllers == null) {
            return;
        }
        AnimationController<?> main = manager.getAnimationControllers().get(MAIN);
        String gait = clip(manager.getAnimationControllers().get(MOVEMENT));
        Map<String, BoneSnapshot> bones = new HashMap<>();
        double gaitBlend = -1;
        for (ControllerState controller : controllers) {
            AnimationProcessor.createBoneSnapshots(
                    controller,
                    name ->
                            info.model()
                                    .getBone(name)
                                    .map(bone ->
                                            bones.computeIfAbsent(
                                                    name, _ -> BoneSnapshot.create(bone))));
            if (controller.animationPoint().animation().name().equals(gait)) {
                gaitBlend = controller.transitionTime();
            }
        }
        Map<String, Quaternionf> rotations = new HashMap<>();
        bones.forEach((name, bone) -> rotations.put(name, rotation(bone)));
        this.frames.add(
                new Frame(
                        state.getAnimatableAge(),
                        clip(main),
                        main == null ? null : main.getTimeline(),
                        bonesOf(main),
                        gait,
                        gaitBlend >= 0,
                        Map.copyOf(rotations)));
    }

    private static @Nullable String clip(@Nullable AnimationController<?> controller) {
        var point = controller == null ? null : controller.getCurrentAnimationPoint();
        return point == null ? null : point.animation().name();
    }

    private static Set<String> bonesOf(@Nullable AnimationController<?> controller) {
        var point = controller == null ? null : controller.getCurrentAnimationPoint();
        Set<String> names = new HashSet<>();
        if (point != null) {
            for (BoneAnimation bone : point.animation().boneAnimations()) {
                names.add(bone.boneName());
            }
        }
        return names;
    }

    /** GeckoLib turns a bone in the order Z, Y, X. */
    private static Quaternionf rotation(BoneSnapshot bone) {
        return new Quaternionf().rotationZYX(bone.getRotZ(), bone.getRotY(), bone.getRotX());
    }

    /**
     * One drawing of an animal by the game.
     *
     * @param age the animal's age in ticks, with the part of the frame
     * @param mainClip the clip of the main controller, or null with none
     * @param mainStart an object that is another one after each start of a clip of the main
     *     controller; null with no clip
     * @param mainBones the bones that the main clip moves
     * @param gaitClip the clip of the movement controller, or null with none
     * @param isGaitBlending whether the movement controller still blends into its clip
     * @param rotations the rotation of each bone that a clip moves
     */
    record Frame(
            double age,
            @Nullable String mainClip,
            @Nullable Object mainStart,
            Set<String> mainBones,
            @Nullable String gaitClip,
            boolean isGaitBlending,
            Map<String, Quaternionf> rotations) {}
}
