package net.dumbcode.projectnublar.client.vehicle;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.BiConsumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The flames that pop out of the exhaust when a boost is fired: four short ones, each a pair of
 * crossed strips that point out of the opening. They move with the body on its springs.
 *
 * <p>Client render thread only.
 */
final class BackfireLayer extends GeoRenderLayer<VehicleEntity, Void, EntityRenderState> {
    /** The ticks since the boost; no ticket = no flame in this frame. */
    static final DataTicket<Float> TICKS =
            DataTicket.create("projectnublar_vehicle_backfire", Float.class);

    /** The four frames of 16 by 16 pixels stand side by side. The flame begins at the left. */
    private static final RenderType FLAME =
            RenderTypes.eyes(Constants.modLoc("textures/entity/vehicle/backfire.png"));

    private static final int FRAMES = 4;

    /** In this tick after a boost the last flame has gone. */
    static final int END_TICKS = 7;

    /** A strip is this wide, in blocks. */
    private static final float WIDTH = 0.87F;

    /** The four pops of a backfire. */
    enum Pop {
        FIRST(0, 1.2F, 0.94F),
        SECOND(2, 1.6F, 1.3F),
        THIRD(4, 1.0F, 0.8F),
        FOURTH(5, 1.5F, 1.08F);

        private static final Pop[] ALL = values();

        private final int start;
        private final float lasts;
        private final float length;

        /**
         * Sets one pop.
         *
         * @param start the ticks from the boost to its begin
         * @param lasts how long its flame shows, in ticks
         * @param length how long its flame is at its begin, in blocks
         */
        Pop(int start, float lasts, float length) {
            this.start = start;
            this.lasts = lasts;
            this.length = length;
        }

        /**
         * Returns the pop whose flame shows, or null.
         *
         * @param ticks the ticks since the boost; below 0 = there was none
         */
        static @Nullable Pop at(float ticks) {
            for (Pop pop : ALL) {
                if (ticks >= pop.start && ticks < pop.start + pop.lasts) {
                    return pop;
                }
            }
            return null;
        }

        /** Returns whether a pop begins in a tick after the boost. */
        static boolean beginsIn(int tick) {
            for (Pop pop : ALL) {
                if (pop.start == tick) {
                    return true;
                }
            }
            return false;
        }

        /** Returns the part of the pop that is over, 0 to 1. */
        private float over(float ticks) {
            return (ticks - start) / lasts;
        }
    }

    private final VehicleBones bones;
    private final PerBoneRender<EntityRenderState> drawFlame = this::drawFlame;

    // Reused in each frame.
    private final Vector3f opening = new Vector3f();
    private final Quaternionf turn = new Quaternionf();

    /**
     * Makes the layer.
     *
     * @param renderer the renderer of the vehicle
     * @param bones its bones
     */
    BackfireLayer(
            GeoRenderer<VehicleEntity, Void, EntityRenderState> renderer, VehicleBones bones) {
        super(renderer);
        this.bones = bones;
    }

    @Override
    public void addRenderData(
            VehicleEntity vehicle,
            @Nullable Void relatedObject,
            EntityRenderState state,
            float partialTick) {
        float ticks = VehicleClientState.of(vehicle).effects.backfire(partialTick);
        if (Pop.at(ticks) != null) {
            state.addGeckolibData(TICKS, ticks);
        }
    }

    @Override
    public void addPerBoneRender(
            RenderPassInfo<EntityRenderState> pass,
            BiConsumer<GeoBone, PerBoneRender<EntityRenderState>> consumer) {
        if (pass.getGeckolibData(TICKS) != null) {
            pass.model()
                    .getBone(VehicleBones.BODY)
                    .ifPresent(body -> consumer.accept(body, drawFlame));
        }
    }

    private void drawFlame(
            RenderPassInfo<EntityRenderState> pass, GeoBone body, SubmitNodeCollector tasks) {
        float ticks = pass.getGeckolibData(TICKS);
        Pop pop = Pop.at(ticks);
        if (pop == null) {
            return;
        }
        // The bone pose stands at the pivot of the body; the exhaust counts from the origin of the
        // file.
        PoseStack poses = pass.poseStack();
        body.translateAwayFromPivotPoint(poses);
        putAtTheOpening(poses, bones, opening, turn);

        float over = pop.over(ticks);
        float length = pop.length * (1.0F - 0.55F * over);
        int frame = Math.min(FRAMES - 1, (int) (FRAMES * over));
        tasks.submitCustomGeometry(
                poses, FLAME, (pose, vertices) -> drawStrips(pose, vertices, length, frame));
    }

    /**
     * Moves the pose from the origin of the model file into the opening of the exhaust: x points
     * out of it, and the pose counts blocks of the game.
     */
    private static void putAtTheOpening(
            PoseStack poses, VehicleBones bones, Vector3f opening, Quaternionf turn) {
        VehicleSpec spec = bones.spec();
        VehicleSpec.Point place = spec.exhaust();
        VehicleSpec.Point way = spec.exhaustDirection();
        bones.inFile(place.forward(), place.left(), place.up(), opening);
        poses.translate(opening.x, opening.y, opening.z);
        float scale = 1.0F / (float) spec.scale();
        poses.scale(scale, scale, scale);
        poses.mulPose(turnTo(way, turn));
    }

    /** Returns the turn that takes +x in the space of the model to a way on the vehicle. */
    static Quaternionf turnTo(VehicleSpec.Point way, Quaternionf out) {
        return out.rotationTo(
                1.0F, 0.0F, 0.0F, (float) -way.left(), (float) way.up(), (float) -way.forward());
    }

    /** Draws an upright strip and a flat one, each from both sides. */
    private static void drawStrips(
            PoseStack.Pose pose, VertexConsumer vertices, float length, int frame) {
        float from = (float) frame / FRAMES;
        float to = (float) (frame + 1) / FRAMES;
        float half = WIDTH / 2.0F;
        for (int side = -1; side <= 1; side += 2) {
            float edge = half * side;
            vertex(pose, vertices, 0.0F, -edge, 0.0F, from, 0.5F + 0.5F * side);
            vertex(pose, vertices, length, -edge, 0.0F, to, 0.5F + 0.5F * side);
            vertex(pose, vertices, length, edge, 0.0F, to, 0.5F - 0.5F * side);
            vertex(pose, vertices, 0.0F, edge, 0.0F, from, 0.5F - 0.5F * side);

            vertex(pose, vertices, 0.0F, 0.0F, -edge, from, 0.5F + 0.5F * side);
            vertex(pose, vertices, length, 0.0F, -edge, to, 0.5F + 0.5F * side);
            vertex(pose, vertices, length, 0.0F, edge, to, 0.5F - 0.5F * side);
            vertex(pose, vertices, 0.0F, 0.0F, edge, from, 0.5F - 0.5F * side);
        }
    }

    @SuppressWarnings("checkstyle:parameternumber")
    private static void vertex(
            PoseStack.Pose pose,
            VertexConsumer vertices,
            float x,
            float y,
            float z,
            float u,
            float v) {
        vertices.addVertex(pose, x, y, z)
                .setColor(0xFFFFFFFF)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }
}
