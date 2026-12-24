package net.dumbcode.projectnublar.client.renderer;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Objects;
import net.dumbcode.projectnublar.client.model.GlowMasks;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.client.renderer.mask.BoneMask;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.jetbrains.annotations.Nullable;

/**
 * One draw of a mask over an animal: only the bones that show the mask, in the pose of the body. So
 * the eyes of an animal that shine cost two cubes and not a hundred.
 *
 * <p>It walks the bones itself, because GeckoLib draws all of them. It goes through a clear bone
 * with a drawing bone below it, and it stays out of the bones that the animal hides (the crest of
 * the other sex of a Brachiosaurus). A {@linkplain BoneMask#isBad() bad} mask draws the whole
 * model, so that the fault shows, and the log gets one line.
 *
 * <p>The game draws after it has collected every animal, so each draw needs an object of its own. A
 * draw that is done is used again: a herd makes no new ones in each frame. Render thread only.
 */
final class MaskedPass implements SubmitNodeCollector.CustomGeometryRenderer, Runnable {
    /** The draws that are done, linked by {@link #next}. They hold no animal. */
    private static @Nullable MaskedPass free;

    private @Nullable MaskedPass next;
    private @Nullable RenderPassInfo<?> pass;
    private GlowMasks.@Nullable Pass mask;
    private @Nullable VertexConsumer buffer;
    private int light;
    private int overlay;
    private int colour;
    private boolean isWholeModel;

    private MaskedPass() {}

    /**
     * Submits one draw of a mask over the body of an animal.
     *
     * @param pass the pass of the animal in this frame
     * @param tasks takes the draw, in the order that the caller picked
     * @param type the render type, with the texture of the mask
     * @param mask the mask
     * @param light the packed light
     * @param overlay the packed overlay, for the red of a hurt animal
     * @param colour the ARGB colour that the texture is multiplied by
     */
    static void submit(
            RenderPassInfo<?> pass,
            OrderedSubmitNodeCollector tasks,
            RenderType type,
            GlowMasks.Pass mask,
            int light,
            int overlay,
            int colour) {
        MaskedPass draw = free;
        if (draw == null) {
            draw = new MaskedPass();
        } else {
            free = draw.next;
            draw.next = null;
        }
        draw.pass = pass;
        draw.mask = mask;
        draw.light = light;
        draw.overlay = overlay;
        draw.colour = colour;
        tasks.submitCustomGeometry(pass.poseStack(), type, draw);
    }

    /** Draws the mask, in the pose that the body had when it was submitted. */
    @Override
    public void render(PoseStack.Pose pose, VertexConsumer buffer) {
        RenderPassInfo<?> animal = Objects.requireNonNull(this.pass);
        PoseStack poses = animal.poseStack();
        this.buffer = buffer;
        poses.pushPose();
        try {
            poses.last().set(pose);
            animal.renderPosed(this);
        } finally {
            poses.popPose();
            release();
        }
    }

    private void release() {
        this.pass = null;
        this.mask = null;
        this.buffer = null;
        this.next = free;
        free = this;
    }

    /** Walks the bones, while GeckoLib holds them in the pose of the animal. */
    @Override
    public void run() {
        GlowMasks.Pass drawn = Objects.requireNonNull(this.mask);
        this.isWholeModel = drawn.bones().isBad();
        if (this.isWholeModel) {
            RenderNotices.once(RenderNotices.Reason.BAD_MASK, drawn.texture().getPath());
        }
        RenderPassInfo<?> animal = Objects.requireNonNull(this.pass);
        for (GeoBone bone : animal.model().topLevelBones()) {
            walk(animal, drawn.bones(), bone);
        }
    }

    private void walk(RenderPassInfo<?> animal, BoneMask bones, GeoBone bone) {
        if (!this.isWholeModel && !bones.walks(bone.name())) {
            return;
        }
        PoseStack poses = animal.poseStack();
        poses.pushPose();
        RenderUtil.prepMatrixForBone(poses, bone);
        if (this.isWholeModel || bones.draws(bone.name())) {
            bone.render(
                    animal,
                    poses,
                    Objects.requireNonNull(this.buffer),
                    this.light,
                    this.overlay,
                    this.colour);
        }
        if (bone.frameSnapshot == null || !bone.frameSnapshot.areChildrenHidden()) {
            for (GeoBone child : bone.children()) {
                walk(animal, bones, child);
            }
        }
        poses.popPose();
    }
}
