package net.dumbcode.projectnublar.client.renderer;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import net.dumbcode.projectnublar.client.model.GlowMasks;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.LevelReader;

/**
 * The light that an animal gives itself: its eyes shine in the dark, as those of a spider do, and
 * the marks of its glow mask are lit by day and by night.
 *
 * <p>Both draw at full brightness over the body with vanilla's render type for eyes, on every
 * system. GeckoLib's own glow layer takes another type on Windows. An animal with neither has no
 * glow pass.
 */
public final class DinoGlowLayer extends GeoRenderLayer<Dinosaur, Void, LivingEntityRenderState> {
    /**
     * The eyeshine of the animal in this frame ({@link GlowMasks#eyeshine}); no data when its eyes
     * do not shine now ({@link #eyesShine}).
     */
    static final DataTicket<GlowMasks.Pass> EYESHINE =
            DataTicket.create("projectnublar_dinosaur_eyeshine", GlowMasks.Pass.class);

    /** The glow marks of the animal ({@link GlowMasks#glowMarks}); no data when it has none. */
    static final DataTicket<GlowMasks.Pass> GLOW_MARKS =
            DataTicket.create("projectnublar_dinosaur_glow_marks", GlowMasks.Pass.class);

    /** The eyes shine when the light at the head is below this. */
    static final int EYESHINE_LIGHT = 7;

    /** The body has the order 0. The eyes lie on a glow mark that a mask has on the same place. */
    private static final int GLOW_MARKS_ORDER = 1;

    private static final int EYESHINE_ORDER = 2;

    /** The cubes that the body draws. */
    private final CubeMeshes meshes;

    /** The renderer, which holds the body of the animal that is submitted now. */
    private final DinosaurRenderer dinosaurs;

    /**
     * Creates the layer.
     *
     * @param renderer the renderer of the species
     */
    public DinoGlowLayer(DinosaurRenderer renderer) {
        super(renderer);
        this.meshes = renderer.meshes();
        this.dinosaurs = renderer;
    }

    /**
     * Returns whether the eyes of an animal shine now, when its species has an eyeshine: in the
     * dark, while it is awake and alive. The eyes of a display animal (the previews of the
     * Sequencer, a carcass) never shine.
     *
     * @param entityId the entity id; it is negative for a display animal
     * @param isResting whether the animal rests, with its eyes closed
     * @param isDead whether it is dead or dying
     * @param lightAtHead the light at its head, 0 to 15 ({@link #lightAtHead})
     */
    static boolean eyesShine(int entityId, boolean isResting, boolean isDead, int lightAtHead) {
        return entityId >= 0 && !isResting && !isDead && lightAtHead < EYESHINE_LIGHT;
    }

    /**
     * Returns the light at the head of an animal: the stronger of the block light and the sky light
     * of now, which night and storm lower. In a solid block it is always dark. So for a head that
     * is in one, the brightest of the blocks at the feet, the middle and the head counts: by day a
     * tall animal under a low roof has no shining eyes.
     *
     * @param level the level of the animal
     * @param column a position with the x and the z of the animal; this method changes its height
     * @param feetY the height of the block at the feet
     * @param middleY the height of the block at half the eye height
     * @param headY the height of the block at the eyes
     * @return the light, 0 to 15
     */
    static int lightAtHead(
            LevelReader level, BlockPos.MutableBlockPos column, int feetY, int middleY, int headY) {
        int head = level.getMaxLocalRawBrightness(column.setY(headY));
        if (!level.getBlockState(column).isSolidRender()) {
            return head;
        }
        int middle = level.getMaxLocalRawBrightness(column.setY(middleY));
        int feet = level.getMaxLocalRawBrightness(column.setY(feetY));
        return Math.max(head, Math.max(middle, feet));
    }

    @Override
    public void submitRenderTask(
            RenderPassInfo<LivingEntityRenderState> renderPassInfo,
            SubmitNodeCollector renderTasks) {
        if (!renderPassInfo.renderState().isInvisibleToPlayer) {
            submit(renderPassInfo, renderTasks, GLOW_MARKS, GLOW_MARKS_ORDER);
            submit(renderPassInfo, renderTasks, EYESHINE, EYESHINE_ORDER);
        }
    }

    private void submit(
            RenderPassInfo<LivingEntityRenderState> pass,
            SubmitNodeCollector tasks,
            DataTicket<GlowMasks.Pass> ticket,
            int order) {
        GlowMasks.Pass mask = pass.getGeckolibData(ticket);
        if (mask != null) {
            // The colour of the body: a black preview shows no light, and a faint animal little.
            MaskedPass.submit(
                    pass,
                    tasks.order(order),
                    RenderTypes.eyes(mask.texture()),
                    this.meshes,
                    this.dinosaurs.posedBody(),
                    mask,
                    LightCoordsUtil.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY,
                    pass.renderColor());
        }
    }
}
