package net.dumbcode.projectnublar.client.renderer;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import net.dumbcode.projectnublar.client.model.GlowMasks;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * The closed eyes of a resting animal: the eyelids of its skin set, in the colour that the player
 * picked, drawn over the finished skin on the few bones that have eyelids. So an animal that goes
 * to sleep needs no other skin.
 *
 * <p>A skin set with no eyelid row has no such pass. An animal that shows a pigment condition has
 * none either: its lids need the colour of the condition, so they are in its skin.
 */
public final class DinoEyelidLayer extends GeoRenderLayer<Dinosaur, Void, LivingEntityRenderState> {
    /**
     * The eyelids of the animal in this frame ({@link GlowMasks#eyelids}); no data while it is
     * awake, for an animal that shows a pigment condition, and for a skin set with no eyelids.
     */
    static final DataTicket<GlowMasks.Pass> EYELIDS =
            DataTicket.create("projectnublar_dinosaur_eyelids", GlowMasks.Pass.class);

    /** The body has the order 0. */
    private static final int ORDER = 1;

    /** The cubes that the body draws. */
    private final CubeMeshes meshes;

    /** The renderer, which holds the body of the animal that is submitted now. */
    private final DinosaurRenderer dinosaurs;

    /**
     * Creates the layer.
     *
     * @param renderer the renderer of the species
     */
    public DinoEyelidLayer(DinosaurRenderer renderer) {
        super(renderer);
        this.meshes = renderer.meshes();
        this.dinosaurs = renderer;
    }

    @Override
    public void submitRenderTask(
            RenderPassInfo<LivingEntityRenderState> renderPassInfo,
            SubmitNodeCollector renderTasks) {
        LivingEntityRenderState state = renderPassInfo.renderState();
        GlowMasks.Pass lids = renderPassInfo.getGeckolibData(EYELIDS);
        if (lids == null || state.isInvisibleToPlayer) {
            return;
        }
        // The type, the light and the colour of the body, so the lids belong to it.
        RenderType type = this.renderer.getRenderType(state, lids.texture());
        if (type != null) {
            MaskedPass.submit(
                    renderPassInfo,
                    renderTasks.order(ORDER),
                    type,
                    this.meshes,
                    this.dinosaurs.posedBody(),
                    lids,
                    renderPassInfo.packedLight(),
                    renderPassInfo.packedOverlay(),
                    renderPassInfo.renderColor());
        }
    }
}
