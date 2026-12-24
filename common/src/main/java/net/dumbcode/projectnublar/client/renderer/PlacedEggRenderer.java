package net.dumbcode.projectnublar.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.dumbcode.projectnublar.entity.dinosaur.EggShellEntity;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;

/**
 * A placed egg that rocks about the base of its printed item model. Render thread only.
 *
 * <p>The block entity renderers for F1.7, F1.8 and F2.5 will use the same calls to resolve and
 * submit the egg's item model.
 */
public final class PlacedEggRenderer
        extends EntityRenderer<PlacedEggEntity, PlacedEggRenderer.State> {
    private final ItemModelResolver itemModelResolver;

    /** Creates a renderer using the current item model resolver. */
    public PlacedEggRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemModelResolver = context.getItemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(PlacedEggEntity egg, State state, float partialTick) {
        super.extractRenderState(egg, state, partialTick);
        this.itemModelResolver.updateForNonLiving(
                state.item, egg.lookStack(), ItemDisplayContext.NONE, egg);
        state.turnRadians = EggShellEntity.modelTurn(egg.getYRot());
        state.eggScale = egg.eggScale();
        state.rockDegrees = egg.rockDegrees(partialTick);
    }

    @Override
    public void submit(
            State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poses, collector, camera);
        if (state.item.isEmpty()) {
            return;
        }
        poses.pushPose();
        try {
            // The bounds already include NONE's half-block shift. Centre the base before rocking.
            AABB bounds = state.item.getModelBoundingBox();
            poses.scale(state.eggScale, state.eggScale, state.eggScale);
            poses.mulPose(Axis.YP.rotation(state.turnRadians));
            if (state.rockDegrees != 0) {
                poses.mulPose(Axis.ZP.rotationDegrees(state.rockDegrees));
            }
            poses.translate(
                    -(bounds.minX + bounds.maxX) / 2,
                    -bounds.minY,
                    -(bounds.minZ + bounds.maxZ) / 2);
            state.item.submit(
                    poses,
                    collector,
                    state.lightCoords,
                    OverlayTexture.NO_OVERLAY,
                    state.outlineColor);
        } finally {
            poses.popPose();
        }
    }

    static final class State extends EntityRenderState {
        private final ItemStackRenderState item = new ItemStackRenderState();
        private float turnRadians;
        private float eggScale;
        private float rockDegrees;
    }
}
