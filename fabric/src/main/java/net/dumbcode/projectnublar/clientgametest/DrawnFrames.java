package net.dumbcode.projectnublar.clientgametest;

import com.geckolib.constant.DataTickets;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.client.renderer.DinosaurRenderer;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/**
 * Keeps what the game itself drew of a species in each frame. A test that reads an animal from the
 * world for a drawing of its own moves the animal's clip on: GeckoLib counts the time of a clip
 * from one reading to the next. This render layer adds nothing to the picture and reads no animal;
 * it copies each drawing at once, because GeckoLib uses parts of a render state again in the next
 * frame. Client thread only.
 */
final class DrawnFrames extends GeoRenderLayer<Dinosaur, Void, LivingEntityRenderState> {
    private final List<Frame> frames = new ArrayList<>();
    private boolean isOn;

    private DrawnFrames(DinosaurRenderer renderer) {
        super(renderer);
    }

    /**
     * Starts to keep the frames of a species.
     *
     * @param animal an animal of the species
     */
    static DrawnFrames start(Minecraft client, Dinosaur animal) {
        DrawnFrames frames =
                DinosaurPasses.findOrAdd(client, animal, DrawnFrames.class, DrawnFrames::new);
        frames.frames.clear();
        frames.isOn = true;
        return frames;
    }

    /** Stops keeping frames. */
    void stop() {
        this.isOn = false;
        this.frames.clear();
    }

    /** Returns what the game drew since the last call, in the order of drawing. */
    List<Frame> take() {
        List<Frame> taken = List.copyOf(this.frames);
        this.frames.clear();
        return taken;
    }

    @Override
    public void submitRenderTask(
            RenderPassInfo<LivingEntityRenderState> info, SubmitNodeCollector renderTasks) {
        // A drawing of a test is not one of the game. An animal that is not seen at all draws
        // nothing.
        if (this.isOn && info.willRender() && !(renderTasks instanceof DrawnAnimal)) {
            LivingEntityRenderState state = info.renderState();
            this.frames.add(
                    new Frame(
                            FrameCount.now(),
                            state.getGeckolibData(DataTickets.ANIMATABLE_INSTANCE_ID).intValue(),
                            state.deathTime,
                            Boolean.TRUE.equals(
                                    state.getGeckolibData(DataTickets.IS_DEAD_OR_DYING)),
                            DrawnAnimal.of(Minecraft.getInstance(), state)));
        }
    }

    /**
     * One drawing of an animal by the game.
     *
     * @param number the number of the frame; a picture of a test has the number of the frame before
     * @param entityId the id of the animal in the level
     * @param deathTime the ticks since its death with the part of the frame, 0 for a living animal
     *     and for the animal that a carcass draws
     * @param isDead whether the animal has no health
     * @param drawn the drawing
     */
    record Frame(long number, int entityId, float deathTime, boolean isDead, DrawnAnimal drawn) {}
}
