package net.dumbcode.projectnublar.client.machine;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import java.util.function.ToIntFunction;

/**
 * The part that each bone of one baked model belongs to. It draws the bones of some parts alone and
 * hides those of the others. Render thread only.
 */
final class PartBones {
    private final BakedGeoModel model;

    /** The part of each bone, as one bit. */
    private final Reference2IntMap<GeoBone> own = new Reference2IntOpenHashMap<>();

    /** The parts of each bone and of every bone below it. */
    private final Reference2IntMap<GeoBone> branch = new Reference2IntOpenHashMap<>();

    /**
     * Sorts the bones of a model once.
     *
     * @param model the baked model
     * @param partOf gives the part index of a bone
     */
    PartBones(BakedGeoModel model, ToIntFunction<GeoBone> partOf) {
        this.model = model;
        for (GeoBone bone : model.topLevelBones()) {
            sort(bone, partOf);
        }
    }

    private int sort(GeoBone bone, ToIntFunction<GeoBone> partOf) {
        int part = 1 << partOf.applyAsInt(bone);
        int parts = part;
        for (GeoBone child : bone.children()) {
            parts |= sort(child, partOf);
        }
        own.put(bone, part);
        branch.put(bone, parts);
        return parts;
    }

    /** Returns true while a pass still draws the model that these bones are from. */
    boolean isOf(BakedGeoModel baked) {
        return model == baked;
    }

    /**
     * Draws the bones of these parts in the pose of the pass, which must be applied. A bone that
     * the pose hides stays hidden. The bones of the other parts draw nothing, but the turn of a
     * parent still moves its children.
     *
     * @param pass the render pass of the posed model
     * @param vertices where the faces go; a {@link BlockFaceLighting} keeps the light of a part
     *     that turns
     * @param parts the parts to draw, one bit per part index
     * @param colour the colour that the texture is multiplied by, in ARGB
     */
    void render(RenderPassInfo<?> pass, VertexConsumer vertices, int parts, int colour) {
        if (vertices instanceof BlockFaceLighting lighting) {
            lighting.render(pass, this, parts, colour);
            return;
        }
        for (GeoBone bone : model.topLevelBones()) {
            renderBranch(pass, bone, vertices, parts, colour);
        }
    }

    /** Returns true when the bone itself belongs to one of these parts. */
    boolean isIn(GeoBone bone, int parts) {
        return (own.getInt(bone) & parts) != 0;
    }

    /** Draws the faces that these parts have on a bone and below it. */
    void renderBranch(
            RenderPassInfo<?> pass, GeoBone bone, VertexConsumer vertices, int parts, int colour) {
        if ((branch.getInt(bone) & parts) == 0) {
            return;
        }
        PoseStack stack = pass.poseStack();
        stack.pushPose();
        RenderUtil.prepMatrixForBoneAndUpdateListeners(stack, bone, pass);
        if (isIn(bone, parts)) {
            bone.render(pass, stack, vertices, pass.packedLight(), pass.packedOverlay(), colour);
        }
        if (bone.frameSnapshot == null || !bone.frameSnapshot.areChildrenHidden()) {
            for (GeoBone child : bone.children()) {
                renderBranch(pass, child, vertices, parts, colour);
            }
        }
        stack.popPose();
    }
}
