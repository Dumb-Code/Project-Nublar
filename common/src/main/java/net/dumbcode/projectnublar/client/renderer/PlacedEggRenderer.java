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
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * A placed egg that stands and rocks about the base of its printed item model, or lies and rolls
 * back and forth. Render thread only.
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
        state.lyingPose = egg.lyingPose(partialTick);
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
            poses.mulPose(Axis.YP.rotation(state.turnRadians));
            float scale = state.eggScale;
            if (state.lyingPose != null) {
                // It holds the rock and the scale too.
                poses.mulPose(state.lyingPose);
                scale = 1;
            } else if (state.rockDegrees != 0) {
                poses.mulPose(Axis.ZP.rotationDegrees(state.rockDegrees));
            }
            // Positive uniform scale commutes with both turns and leaves the normals alone.
            placeShell(poses.last().pose(), state.item.getModelBoundingBox(), scale);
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

    /** Centres the intact item on its base and applies its positive scale in the turned frame. */
    static void placeShell(Matrix4f pose, AABB bounds, float scale) {
        pose.scale(scale)
                .translate(
                        (float) (-(bounds.minX + bounds.maxX) / 2),
                        (float) -bounds.minY,
                        (float) (-(bounds.minZ + bounds.maxZ) / 2));
    }

    static final class State extends EntityRenderState {
        private final ItemStackRenderState item = new ItemStackRenderState();
        private float turnRadians;
        private float eggScale;
        private float rockDegrees;
        private @Nullable Matrix4f lyingPose;
    }
}
