package net.dumbcode.projectnublar.client.sequencer.screen;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.BlockModelFeatureRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.feature.submit.SubmitNode;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Measures how large a vanilla animal draws, so that the info card ({@link CardModel}) can fit it.
 * The hitbox does not tell: a squid's arms and a parrot's tail are far outside it. The animal's own
 * renderer submits its models into a list that is thrown away, and the corners of their cubes give
 * the size, with the variant, the pose and the layers that the card draws. Render thread only.
 */
final class CardFit {
    /** Without a model an animal counts as two times as long as its hitbox is wide. */
    private static final float LENGTH_PER_HITBOX = 2;

    /** Without a model an animal's head or ears count as half a hitbox above its hitbox. */
    private static final float HEIGHT_PER_HITBOX = 1.5F;

    /** The sides of a block model: each direction, and null for the quads of no side. */
    private static final Direction[] sides = Direction.values();

    private CardFit() {
        throw new AssertionError("No instances");
    }

    /**
     * The size of an animal in blocks.
     *
     * @param length the width of its turning circle about the vertical axis through its feet
     * @param swing the width of that circle with a tail that moves, never less than the length
     * @param height its highest point above its feet
     * @param below how far its lowest point is below its feet, 0 or more: a squid's arms hang there
     */
    record Size(float length, float swing, float height, float below) {
        /** The size of an animal that stands still. */
        Size(float length, float height, float below) {
            this(length, length, height, below);
        }

        /** Returns the size that holds both animals, each with its feet on the same line. */
        Size with(Size other) {
            return new Size(
                    Math.max(this.length, other.length),
                    Math.max(this.swing, other.swing),
                    Math.max(this.height, other.height),
                    Math.max(this.below, other.below));
        }
    }

    /**
     * Returns the size of an animal as its renderer draws it. Only a {@link LivingEntityRenderer}
     * is measured: any other one gives the size of the hitbox.
     *
     * @param state the animal's render state, as the card draws it
     * @param hitboxWidth the width of the animal's hitbox
     * @param hitboxHeight the height of the animal's hitbox
     */
    static Size of(EntityRenderState state, float hitboxWidth, float hitboxHeight) {
        List<Vector3fc> points = new ArrayList<>();
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        EntityRenderer<?, ?> renderer = dispatcher.getRenderer(state);
        if (renderer instanceof LivingEntityRenderer<?, ?, ?>) {
            SubmitNodeStorage drawn = new SubmitNodeStorage();
            dispatcher.submit(state, new CameraRenderState(), 0, 0, 0, new PoseStack(), drawn);
            drawn.drainPhases(phase ->
                    phase.sortInto((submit, strictlyOrdered) -> addPoints(submit, points)));
        }
        return ofPoints(points, hitboxWidth, hitboxHeight);
    }

    /**
     * Returns the size of an animal from the points of its model.
     *
     * @param points the corners of the model in blocks from the animal's feet, y up; empty for none
     * @param hitboxWidth the width of the animal's hitbox, which gives the size with no point
     * @param hitboxHeight the height of the animal's hitbox
     */
    static Size ofPoints(List<Vector3fc> points, float hitboxWidth, float hitboxHeight) {
        if (points.isEmpty()) {
            return new Size(hitboxWidth * LENGTH_PER_HITBOX, hitboxHeight * HEIGHT_PER_HITBOX, 0);
        }
        double radius = 0;
        float top = 0;
        float bottom = 0;
        for (Vector3fc point : points) {
            radius = Math.max(radius, Math.hypot(point.x(), point.z()));
            top = Math.max(top, point.y());
            bottom = Math.min(bottom, point.y());
        }
        return new Size((float) (2 * radius), top, -bottom);
    }

    /** Adds the corners of a submitted model, or of a block such as a mooshroom's mushroom. */
    static void addPoints(SubmitNode submit, List<Vector3fc> points) {
        if (submit instanceof ModelFeatureRenderer.Submit<?> model) {
            addModel(model, points);
        } else if (submit instanceof BlockModelFeatureRenderer.Submit block) {
            Matrix4f pose = block.pose().pose();
            for (BlockStateModelPart part : block.modelParts()) {
                addQuads(part.getQuads(null), pose, points);
                for (Direction side : sides) {
                    addQuads(part.getQuads(side), pose, points);
                }
            }
        } else {
            points.addAll(Services.PLATFORM.loaderBlockCorners(submit));
        }
    }

    /** Adds the corners of a model's cubes in its pose: the game sets it just before it draws. */
    private static <S> void addModel(
            ModelFeatureRenderer.Submit<S> submit, List<Vector3fc> points) {
        submit.model().setupAnim(submit.state());
        PoseStack pose = new PoseStack();
        pose.last().set(submit.pose());
        submit.model().root().getExtentsForGui(pose, points::add);
    }

    private static void addQuads(List<BakedQuad> quads, Matrix4f pose, List<Vector3fc> points) {
        for (BakedQuad quad : quads) {
            for (int corner = 0; corner < BakedQuad.VERTEX_COUNT; corner++) {
                points.add(pose.transformPosition(quad.position(corner), new Vector3f()));
            }
        }
    }
}
