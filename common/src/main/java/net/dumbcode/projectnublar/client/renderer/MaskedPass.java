package net.dumbcode.projectnublar.client.renderer;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Objects;
import net.dumbcode.projectnublar.client.model.GlowMasks;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.client.renderer.mask.BoneMask;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.jetbrains.annotations.Nullable;

/**
 * One draw of an animal: its whole body, or a mask over it. A mask draws only the bones that show
 * it, in the pose of the body. So the eyes of an animal that shine cost two cubes and not a
 * hundred.
 *
 * <p>It walks the bones itself, because GeckoLib draws all of them. It goes through a clear bone
 * with a drawing bone below it, and it stays out of the bones that the animal hides (the crest of
 * the other sex of a Brachiosaurus). A {@linkplain BoneMask#isBad() bad} mask draws the whole
 * model, so that the fault shows, and the log gets one line.
 *
 * <p>The game draws after it has collected every animal, so each draw needs an object of its own.
 * The objects of a frame are used again in the next one: a herd makes no new ones in each frame.
 * Render thread only.
 */
final class MaskedPass implements SubmitNodeCollector.CustomGeometryRenderer, Runnable {
    /** The draws of the frames before, linked by {@link #next}. They hold no animal. */
    private static @Nullable MaskedPass free;

    /** The draws of this frame, linked by {@link #next}. Each can be drawn any number of times. */
    private static @Nullable MaskedPass submitted;

    static {
        FrameCount.atEnd(MaskedPass::endFrame);
    }

    private @Nullable MaskedPass next;
    private @Nullable RenderPassInfo<?> pass;

    /** The mask, or null for the whole body. */
    private GlowMasks.@Nullable Pass mask;

    /**
     * The cubes of the bones. The body and the masks over it have equal vertices, to the last bit,
     * so a mask never flickers through the body.
     */
    private @Nullable CubeMeshes meshes;

    /** The animal with its bones in place already, or null to walk them here. */
    private @Nullable PosedBody body;

    private @Nullable VertexConsumer buffer;
    private int light;
    private int overlay;
    private int colour;

    private MaskedPass() {}

    /**
     * Submits one draw of a mask over the body of an animal.
     *
     * @param pass the pass of the animal in this frame
     * @param tasks takes the draw, in the order that the caller picked
     * @param type the render type, with the texture of the mask
     * @param meshes the cubes of the bones
     * @param body the animal with its bones in place, or null: then this draw poses it
     * @param mask the mask, or null for the whole body
     * @param light the packed light
     * @param overlay the packed overlay, for the red of a hurt animal
     * @param colour the ARGB colour that the texture is multiplied by
     */
    static void submit(
            RenderPassInfo<?> pass,
            OrderedSubmitNodeCollector tasks,
            RenderType type,
            CubeMeshes meshes,
            @Nullable PosedBody body,
            GlowMasks.@Nullable Pass mask,
            int light,
            int overlay,
            int colour) {
        MaskedPass draw = free;
        if (draw == null) {
            draw = new MaskedPass();
        } else {
            free = draw.next;
        }
        draw.next = submitted;
        submitted = draw;
        draw.pass = pass;
        draw.mask = mask;
        draw.meshes = meshes;
        draw.body = body;
        draw.light = light;
        draw.overlay = overlay;
        draw.colour = colour;
        tasks.submitCustomGeometry(pass.poseStack(), type, draw);
    }

    /** Draws the mask, in the pose that the body had when it was submitted. */
    @Override
    public void render(PoseStack.Pose pose, VertexConsumer buffer) {
        RenderPassInfo<?> animal = Objects.requireNonNull(this.pass);
        if (this.body != null) {
            this.body.draw(drawnBones(), buffer, this.light, this.overlay, this.colour);
            return;
        }
        PoseStack poses = animal.poseStack();
        this.buffer = buffer;
        poses.pushPose();
        try {
            poses.last().set(pose);
            animal.renderPosed(this);
        } finally {
            poses.popPose();
            this.buffer = null;
        }
    }

    /** Frees the draws of the frame, so that no animal and no world stays in the memory. */
    private static void endFrame() {
        while (submitted != null) {
            MaskedPass draw = submitted;
            submitted = draw.next;
            draw.pass = null;
            draw.mask = null;
            draw.meshes = null;
            draw.body = null;
            draw.next = free;
            free = draw;
        }
    }

    /** Returns the bones that this draw shows, or null for the whole model. */
    private @Nullable BoneMask drawnBones() {
        GlowMasks.Pass drawn = this.mask;
        if (drawn == null) {
            return null;
        }
        if (drawn.bones().isBad()) {
            RenderNotices.once(RenderNotices.Reason.BAD_MASK, drawn.texture().getPath());
            return null;
        }
        return drawn.bones();
    }

    /** Walks the bones, while GeckoLib holds them in the pose of the animal. */
    @Override
    public void run() {
        BoneMask bones = drawnBones();
        RenderPassInfo<?> animal = Objects.requireNonNull(this.pass);
        for (GeoBone bone : animal.model().topLevelBones()) {
            walk(animal, bones, bone);
        }
    }

    private void walk(RenderPassInfo<?> animal, @Nullable BoneMask bones, GeoBone bone) {
        if (bones != null && !bones.walks(bone.name())) {
            return;
        }
        PoseStack poses = animal.poseStack();
        poses.pushPose();
        try {
            if (this.mask == null && Objects.requireNonNull(this.meshes).isWhole()) {
                // The body tells who listens for the place of a bone, as GeckoLib's own draw does.
                RenderUtil.prepMatrixForBoneAndUpdateListeners(poses, bone, animal);
            } else {
                RenderUtil.prepMatrixForBone(poses, bone);
            }
            if (bones == null || bones.draws(bone.name())) {
                draw(animal, bone);
            }
            if (bone.frameSnapshot == null || !bone.frameSnapshot.areChildrenHidden()) {
                for (GeoBone child : bone.children()) {
                    walk(animal, bones, child);
                }
            }
        } finally {
            // GeckoLib catches what a draw throws, and goes on with the same stack.
            poses.popPose();
        }
    }

    private void draw(RenderPassInfo<?> animal, GeoBone bone) {
        PoseStack poses = animal.poseStack();
        VertexConsumer buffer = Objects.requireNonNull(this.buffer);
        if (!(bone instanceof CuboidGeoBone cuboid)) {
            bone.render(animal, poses, buffer, this.light, this.overlay, this.colour);
            return;
        }
        if (bone.frameSnapshot != null && bone.frameSnapshot.isHidden()) {
            return;
        }
        CubeMesh mesh = Objects.requireNonNull(this.meshes).of(cuboid);
        mesh.write(poses.last(), buffer, this.light, this.overlay, this.colour);
    }
}
