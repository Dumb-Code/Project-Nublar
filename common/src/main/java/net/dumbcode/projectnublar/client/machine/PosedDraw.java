package net.dumbcode.projectnublar.client.machine;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.jetbrains.annotations.Nullable;

/** One deferred draw of the posed model. Only a completed draw may be reused. */
final class PosedDraw implements SubmitNodeCollector.CustomGeometryRenderer, Runnable {
    private final Pool pool;
    private @Nullable PosedDraw next;
    private @Nullable RenderPassInfo<BlockEntityRenderState> pass;
    private PoseStack.@Nullable Pose masterPose;
    private @Nullable VertexConsumer vertices;
    private int colour;
    private int parts;

    private PosedDraw(Pool pool) {
        this.pool = pool;
    }

    /** One machine's lighting and pose, shared by its layers on the render thread. */
    static final class Pool {
        final BlockFaceLighting lighting;
        private BoneSnapshot[] pose = new BoneSnapshot[0];
        private @Nullable PartBones partBones;
        private @Nullable PosedDraw available;

        Pool(BlockFaceLighting lighting) {
            this.lighting = lighting;
        }

        /** Takes the present bones and their parts once when the baked model changes. */
        void bind(List<BoneSnapshot> snapshots, PartBones bones) {
            pose = snapshots.toArray(BoneSnapshot[]::new);
            partBones = bones;
        }

        void submit(
                RenderPassInfo<BlockEntityRenderState> pass,
                OrderedSubmitNodeCollector tasks,
                RenderType type,
                int colour) {
            submit(pass, tasks, type, colour, null);
        }

        void submit(
                RenderPassInfo<BlockEntityRenderState> pass,
                OrderedSubmitNodeCollector tasks,
                RenderType type,
                int colour,
                PoseStack.@Nullable Pose masterPose) {
            PosedDraw draw = borrow(pass, colour);
            draw.masterPose = masterPose;
            tasks.submitCustomGeometry(pass.poseStack(), type, draw);
        }

        /** Draws only the bones of these parts, or all for {@link DyePasses#WHOLE_MODEL}. */
        void submitParts(
                RenderPassInfo<BlockEntityRenderState> pass,
                OrderedSubmitNodeCollector tasks,
                RenderType type,
                int colour,
                int parts) {
            PosedDraw draw = borrow(pass, colour);
            draw.parts = parts;
            tasks.submitCustomGeometry(pass.poseStack(), type, draw);
        }

        private PosedDraw borrow(RenderPassInfo<BlockEntityRenderState> pass, int colour) {
            PosedDraw draw = available;
            if (draw == null) {
                draw = new PosedDraw(this);
            } else {
                available = draw.next;
                draw.next = null;
            }
            draw.pass = pass;
            draw.colour = colour;
            draw.parts = DyePasses.WHOLE_MODEL;
            draw.masterPose = null;
            return draw;
        }
    }

    @Override
    public void render(PoseStack.Pose pose, VertexConsumer buffer) {
        RenderPassInfo<BlockEntityRenderState> frame = Objects.requireNonNull(pass);
        PoseStack stack = frame.poseStack();
        stack.pushPose();
        try {
            stack.last().set(pose);
            vertices =
                    masterPose == null
                            ? pool.lighting.wrap(buffer, frame.getPreRenderMatrixState())
                            : MiningCracks.decal(buffer, masterPose);
            frame.renderPosed(this);
        } finally {
            stack.popPose();
            pass = null;
            masterPose = null;
            vertices = null;
            next = pool.available;
            pool.available = this;
        }
    }

    @Override
    public void run() {
        RenderPassInfo<BlockEntityRenderState> frame = Objects.requireNonNull(pass);
        // renderPosed runs the bone updater once, even when the model has several layers.
        // Attach this pose only during the draw because the baked bones are shared by all cores.
        BoneSnapshot[] pose = pool.pose;
        for (BoneSnapshot bone : pose) {
            bone.apply();
        }
        try {
            VertexConsumer target = Objects.requireNonNull(vertices);
            if (parts == DyePasses.WHOLE_MODEL) {
                renderModel(frame, target, colour);
            } else {
                Objects.requireNonNull(pool.partBones, "no bones bound")
                        .render(frame, target, parts, colour);
            }
        } finally {
            for (BoneSnapshot bone : pose) {
                bone.cleanup();
            }
        }
    }

    /** Draws a lit model or the same pose through the unmodified crack decal. */
    static void renderModel(RenderPassInfo<?> frame, VertexConsumer vertices, int colour) {
        if (vertices instanceof BlockFaceLighting lighting) {
            lighting.render(frame, colour);
        } else {
            frame.model()
                    .render(frame, vertices, frame.packedLight(), frame.packedOverlay(), colour);
        }
    }
}
