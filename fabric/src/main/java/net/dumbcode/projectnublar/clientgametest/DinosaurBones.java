package net.dumbcode.projectnublar.clientgametest;

import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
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

    @Override
    public void submitRenderTask(
            RenderPassInfo<LivingEntityRenderState> info, SubmitNodeCollector renderTasks) {
        // A drawing of a test is not one of the game.
        if (this.poses.isOn() && !(renderTasks instanceof DrawnAnimal)) {
            this.poses.add(BonePose.read(info));
        }
    }
}
