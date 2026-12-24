package net.dumbcode.projectnublar.client.vehicle;

import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;

/**
 * The see-through copy of the part that the player can put on now, at the place where it goes on
 * ({@link GhostPart}).
 *
 * <p>The main pass hides that very part, and GeckoLib works out the bones of a pass once and shares
 * them with every layer on it. So the ghost is a pass of its own: it poses the bones as the main
 * pass does, and then sets for every bone anew whether it shows.
 */
final class GhostPartLayer extends GeoRenderLayer<VehicleEntity, Void, EntityRenderState> {
    /** After the paint, so the paint behind the ghost is there already. */
    private static final int GHOST_ORDER = 3;

    /** White at 34 % opacity, boxed once: the render state holds objects only. */
    private static final Integer SEE_THROUGH = ARGB.white(0.34F);

    private final RenderPassInfo.BoneUpdater<EntityRenderState> ghostOnly;

    GhostPartLayer(
            GeoRenderer<VehicleEntity, Void, EntityRenderState> renderer, VehicleBones bones) {
        super(renderer);
        ghostOnly = bones::showGhostOnly;
    }

    @Override
    public void submitRenderTask(
            RenderPassInfo<EntityRenderState> pass, SubmitNodeCollector renderTasks) {
        int part = pass.getOrDefaultGeckolibData(VehicleRenderKeys.GHOST_PART, GhostPart.NONE);
        if (part == GhostPart.NONE || !pass.willRender()) {
            return;
        }
        VehicleDyeLayer.submitInColour(
                renderer,
                new GhostPass(pass, ghostOnly),
                renderTasks.order(GHOST_ORDER),
                RenderTypes.entityTranslucent(getTextureResource(pass.renderState())),
                SEE_THROUGH);
    }

    /** The model of the main pass, at the same place, with bones of its own. */
    private static final class GhostPass extends RenderPassInfo<EntityRenderState> {
        GhostPass(
                RenderPassInfo<EntityRenderState> main, BoneUpdater<EntityRenderState> ghostOnly) {
            super(
                    main.renderer(),
                    main.renderState(),
                    main.poseStack(),
                    main.model(),
                    main.cameraState(),
                    true);
            addBoneUpdater(renderer::adjustModelBonesForRender);
            addBoneUpdater(ghostOnly);
        }
    }
}
