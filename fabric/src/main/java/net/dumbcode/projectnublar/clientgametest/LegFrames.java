package net.dumbcode.projectnublar.clientgametest;

import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.client.renderer.DinosaurRenderer;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.jetbrains.annotations.Nullable;

/**
 * Where the game drew an animal in each frame, and how far its walk clip was in that frame. Both
 * must come from one frame: the clip moves on by the time of the frames, which are not evenly
 * spaced in the ticks. This render layer adds nothing to the picture. Client thread only.
 */
final class LegFrames extends GeoRenderLayer<Dinosaur, Void, LivingEntityRenderState> {
    private static final String WALK = "move.walk";

    private final List<Frame> frames = new ArrayList<>();
    private @Nullable UUID id;
    private int tick;

    private LegFrames(DinosaurRenderer renderer) {
        super(renderer);
    }

    /** Starts to keep the frames of one animal. */
    static LegFrames start(Minecraft client, Dinosaur animal) {
        LegFrames legs = DinosaurPasses.findOrAdd(client, animal, LegFrames.class, LegFrames::new);
        legs.frames.clear();
        legs.id = animal.getUUID();
        legs.tick = 0;
        return legs;
    }

    /** Counts a tick: the frames after it belong to it. */
    void tick() {
        this.tick++;
    }

    /** Stops, and returns the frames in the order of drawing. */
    List<Frame> stop() {
        this.id = null;
        return List.copyOf(this.frames);
    }

    @Override
    public void submitRenderTask(
            RenderPassInfo<LivingEntityRenderState> info, SubmitNodeCollector renderTasks) {
        // A drawing of a test is not one of the game.
        if (this.id != null
                && !(renderTasks instanceof DrawnAnimal)
                && Minecraft.getInstance().level.getEntity(this.id) instanceof Dinosaur animal) {
            LivingEntityRenderState state = info.renderState();
            this.frames.add(new Frame(this.tick, state.x, state.z, walkSeconds(animal)));
        }
    }

    /**
     * Only the movement controller moves the legs through the walk clip. The stance controller
     * holds one pose of it while the animal stands.
     */
    private static double walkSeconds(Dinosaur animal) {
        AnimationController<Dinosaur> movement =
                animal.getAnimatableInstanceCache()
                        .<Dinosaur>getManagerForId(animal.getId())
                        .getAnimationControllers()
                        .get("movement");
        RawAnimation raw = movement == null ? null : movement.getCurrentRawAnimation();
        boolean walks =
                raw != null
                        && movement.getPlayState() == PlayState.CONTINUE
                        && raw.getAnimationStages().getFirst().animationName().equals(WALK);
        return walks ? movement.getCurrentAnimationTime() : Double.NaN;
    }

    /**
     * One drawing of the animal by the game.
     *
     * @param tick the number of the tick before it
     * @param x where it is drawn
     * @param z where it is drawn
     * @param walkSeconds the place in the walk clip, or NaN when the clip does not play
     */
    record Frame(int tick, double x, double z, double walkSeconds) {}
}
