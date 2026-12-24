package net.dumbcode.projectnublar.clientgametest;

import com.geckolib.animation.RawAnimation;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import java.util.StringJoiner;
import net.dumbcode.projectnublar.client.renderer.DinosaurRenderer;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/**
 * Keeps the bones of each frame that the game itself draws of a species. The world must hold one
 * animal of it. This render layer adds nothing to the picture. Client thread only.
 */
final class DinosaurBones extends GeoRenderLayer<Dinosaur, Void, LivingEntityRenderState> {
    private final PoseLog poses = new PoseLog();

    private DinosaurBones(DinosaurRenderer renderer) {
        super(renderer);
    }

    /** Starts to keep the frames of the animal's species. Stop the log at the end. */
    static PoseLog start(Minecraft client, Dinosaur animal) {
        DinosaurBones bones =
                DinosaurPasses.findOrAdd(client, animal, DinosaurBones.class, DinosaurBones::new);
        bones.poses.start();
        return bones.poses;
    }

    /** Returns each controller with its clip and its place on the timeline. Client thread only. */
    static String clipTimes(Dinosaur animal) {
        StringJoiner times = new StringJoiner(", ");
        animal.getAnimatableInstanceCache()
                .getManagerForId(animal.getId())
                .getAnimationControllers()
                .forEach((name, controller) -> {
                    RawAnimation clip = controller.getCurrentRawAnimation();
                    times.add(
                            clip == null
                                    ? name + " stands"
                                    : "%s plays %s at %.4f s"
                                            .formatted(
                                                    name,
                                                    clip.getAnimationStages()
                                                            .getFirst()
                                                            .animationName(),
                                                    controller.getCurrentTimelineTime()));
                });
        return times.toString();
    }

    @Override
    public void submitRenderTask(
            RenderPassInfo<LivingEntityRenderState> info, SubmitNodeCollector renderTasks) {
        // A drawing of a test is not one of the game.
        if (this.poses.isOn() && !(renderTasks instanceof DrawnAnimal)) {
            this.poses.add(BonePose.read(info));
        }
    }
}
