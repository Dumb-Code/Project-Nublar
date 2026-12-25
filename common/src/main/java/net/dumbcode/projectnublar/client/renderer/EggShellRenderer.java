package net.dumbcode.projectnublar.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.entity.dinosaur.EggShellEntity;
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
import org.joml.Vector3fc;

/** Draws the pieces in the same bottom-centred frame as the intact egg. Render thread only. */
public final class EggShellRenderer extends EntityRenderer<EggShellEntity, EggShellRenderer.State> {
    private final ItemModelResolver itemModelResolver;

    /** Creates a renderer using the current item model resolver. */
    public EggShellRenderer(EntityRendererProvider.Context context) {
        super(context);
        itemModelResolver = context.getItemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(EggShellEntity shell, State state, float partialTick) {
        super.extractRenderState(shell, state, partialTick);
        state.pieces.clear();
        // Use one box for the whole egg. Centring each piece would lose its original position.
        AABB.Builder bounds = new AABB.Builder();
        Consumer<Vector3fc> include = bounds::include;
        int count = shell.pieceCount();
        for (int i = 0; i < count; i++) {
            ItemStackRenderState item = new ItemStackRenderState();
            itemModelResolver.updateForNonLiving(
                    item, shell.pieceStack(i), ItemDisplayContext.NONE, shell);
            if (item.isEmpty()) {
                continue;
            }
            item.visitExtents(include);
            state.pieces.add(new Piece(item, shell.piecePose(i, partialTick)));
        }
        state.bounds = bounds.isDefined() ? bounds.build() : null;
    }

    @Override
    public void submit(
            State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poses, collector, camera);
        AABB bounds = state.bounds;
        if (bounds == null) {
            return;
        }
        double x = -(bounds.minX + bounds.maxX) / 2;
        double z = -(bounds.minZ + bounds.maxZ) / 2;
        for (Piece piece : state.pieces) {
            poses.pushPose();
            try {
                // The piece pose scales the mesh and its travel about the same base.
                poses.mulPose(piece.pose());
                poses.translate(x, -bounds.minY, z);
                piece.item()
                        .submit(
                                poses,
                                collector,
                                state.lightCoords,
                                OverlayTexture.NO_OVERLAY,
                                state.outlineColor);
            } finally {
                poses.popPose();
            }
        }
    }

    private record Piece(ItemStackRenderState item, Matrix4f pose) {}

    static final class State extends EntityRenderState {
        private final List<Piece> pieces = new ArrayList<>();
        private @Nullable AABB bounds;
    }
}
