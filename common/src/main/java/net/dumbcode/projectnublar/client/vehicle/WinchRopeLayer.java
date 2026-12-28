package net.dumbcode.projectnublar.client.vehicle;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.VehicleWinch;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * The steel cable from the winch to its hook, a thin strip as vanilla draws a lead. Both ends stand
 * where this frame draws them: the winch moves with the body on its springs, a hook on another
 * vehicle moves with that one, and a hook that a player carries is in his hand.
 *
 * <p>Client render thread only.
 */
final class WinchRopeLayer extends GeoRenderLayer<VehicleEntity, Void, EntityRenderState> {
    /** The cable of this frame; no ticket = no cable. */
    private static final DataTicket<Rope> ROPE =
            DataTicket.create("projectnublar_vehicle_winch_rope", Rope.class);

    /**
     * Makes the layer.
     *
     * @param renderer the renderer of the vehicle
     */
    WinchRopeLayer(GeoRenderer<VehicleEntity, Void, EntityRenderState> renderer) {
        super(renderer);
    }

    @Override
    public void addRenderData(
            VehicleEntity vehicle,
            @Nullable Void relatedObject,
            EntityRenderState state,
            float partialTick) {
        VehicleSpec.Point winch = vehicle.spec().winchPoint();
        Vec3 hook = cableEnd(holder(vehicle), drawnHook(vehicle, partialTick), partialTick);
        if (winch == null || hook == null) {
            return;
        }
        Vec3 place = vehicle.getPosition(partialTick);
        Vec3 from = drawnPoint(vehicle, winch.forward(), winch.left(), winch.up(), partialTick);
        // Inside a log it is dark: the light of the block before the hook counts.
        Vec3 beforeHook = hook.add(from.subtract(hook).normalize());
        state.addGeckolibData(
                ROPE,
                new Rope(
                        from.subtract(place).toVector3f(),
                        hook.subtract(place).toVector3f(),
                        // At the lamps the light of the headlights jumps; on the body it does not.
                        state.lightCoords,
                        light(vehicle.level(), beforeHook)));
    }

    /** Returns the player who carries the hook, or null when this client knows none. */
    private static @Nullable Player holder(VehicleEntity vehicle) {
        int id = vehicle.winchHolderId();
        return id != 0 && vehicle.level().getEntity(id) instanceof Player player ? player : null;
    }

    /**
     * Returns where the cable ends: in the hand of who carries the hook, as the game draws a lead,
     * else at the hook; null = there is no cable.
     *
     * @param holder the player who carries the hook, or null
     * @param hook where the hook is drawn when it holds on to something, or null
     * @param partialTick the part of the tick that has passed
     */
    static @Nullable Vec3 cableEnd(
            @Nullable Player holder, @Nullable Vec3 hook, float partialTick) {
        return holder == null ? hook : holder.getRopeHoldPosition(partialTick);
    }

    /** Returns where the hook is drawn, or null when it holds on to nothing. */
    private static @Nullable Vec3 drawnHook(VehicleEntity vehicle, float partialTick) {
        VehicleEntity anchor = VehicleWinch.anchor(vehicle);
        if (anchor == null) {
            return VehicleWinch.hook(vehicle);
        }
        Vector3fc offset = vehicle.winchOffset();
        return drawnPoint(anchor, offset.x(), offset.y(), offset.z(), partialTick);
    }

    /** Returns where a point of a vehicle's body is drawn, in the world. */
    private static Vec3 drawnPoint(
            VehicleEntity vehicle, double forward, double left, double up, float partialTick) {
        BodyMotion.Pose pose = VehicleClientState.of(vehicle).body.pose(partialTick);
        Vector3f moved = pose.moveWithBody(forward, left, up, new Vector3f());
        float yaw = vehicle.getYRot(partialTick);
        return vehicle.getPosition(partialTick)
                .add(
                        VehicleSpec.offsetX(-moved.z, -moved.x, yaw),
                        moved.y,
                        VehicleSpec.offsetZ(-moved.z, -moved.x, yaw));
    }

    private static int light(Level level, Vec3 place) {
        BlockPos block = BlockPos.containing(place);
        return LightCoordsUtil.pack(
                level.getBrightness(LightLayer.BLOCK, block),
                level.getBrightness(LightLayer.SKY, block));
    }

    @Override
    public void submitRenderTask(
            RenderPassInfo<EntityRenderState> pass, SubmitNodeCollector renderTasks) {
        Rope rope = pass.getGeckolibData(ROPE);
        if (rope == null) {
            return;
        }
        PoseStack poses = pass.poseStack();
        poses.pushPose();
        // The place of the vehicle with the axes of the world: the cable does not turn with it.
        poses.last().set(pass.getPreRenderMatrixPose());
        renderTasks.submitCustomGeometry(poses, RenderTypes.leash(), rope);
        poses.popPose();
    }

    /**
     * Makes the box in which a vehicle is drawn wide enough for its cable: else the cable vanishes
     * when only the vehicle is out of the picture.
     *
     * @param vehicle the vehicle
     * @param box the box of the vehicle alone
     */
    static AABB cover(VehicleEntity vehicle, AABB box) {
        Player holder = holder(vehicle);
        if (holder != null) {
            return box.minmax(holder.getBoundingBox());
        }
        Vec3 hook = VehicleWinch.hook(vehicle);
        return hook == null ? box : box.minmax(new AABB(hook, hook));
    }

    /**
     * One cable, seen from the drawn place of its vehicle, along the axes of the world.
     *
     * @param from the winch
     * @param to the hook
     * @param lightFrom the light at the winch
     * @param lightTo the light at the hook
     */
    record Rope(Vector3fc from, Vector3fc to, int lightFrom, int lightTo)
            implements SubmitNodeCollector.CustomGeometryRenderer {
        /** Steel grey. */
        private static final int RED = 0x5A;

        private static final int GREEN = 0x5F;
        private static final int BLUE = 0x66;

        /** Every second piece is darker, so that the cable looks twisted, as a lead does. */
        private static final float DARK = 0.7F;

        /** The width of the strip, in blocks. A lead has 0.05. */
        private static final float WIDTH = 0.05F;

        private static final int PIECES = 24;
        private static final int OPAQUE = 255;

        /** A cable that is steeper than this has no side of its own, in blocks. */
        private static final float UPRIGHT = 1.0E-3F;

        /**
         * Writes one flat strip there and one upright strip back, so that the cable has a width
         * from every side.
         */
        @Override
        public void render(PoseStack.Pose pose, VertexConsumer buffer) {
            float wayX = to.x() - from.x();
            float wayZ = to.z() - from.z();
            float half = WIDTH / 2.0F / Math.max(UPRIGHT, Mth.sqrt(wayX * wayX + wayZ * wayZ));
            for (int piece = 0; piece <= PIECES; piece++) {
                pair(pose, buffer, piece, wayZ * half, wayX * half, WIDTH, 0);
            }
            for (int piece = PIECES; piece >= 0; piece--) {
                pair(pose, buffer, piece, wayZ * half, wayX * half, 0.0F, 1);
            }
        }

        /** Writes the two edges of the strip at the end of a piece. */
        private void pair(
                PoseStack.Pose pose,
                VertexConsumer buffer,
                int piece,
                float sideX,
                float sideZ,
                float lift,
                int darkPieces) {
            float way = (float) piece / PIECES;
            float x = Mth.lerp(way, from.x(), to.x());
            float y = Mth.lerp(way, from.y(), to.y()) - WIDTH / 2.0F;
            float z = Mth.lerp(way, from.z(), to.z());
            float shade = piece % 2 == darkPieces ? DARK : 1.0F;
            int light =
                    LightCoordsUtil.pack(
                            Mth.lerpInt(
                                    way,
                                    LightCoordsUtil.block(lightFrom),
                                    LightCoordsUtil.block(lightTo)),
                            Mth.lerpInt(
                                    way,
                                    LightCoordsUtil.sky(lightFrom),
                                    LightCoordsUtil.sky(lightTo)));
            corner(pose, buffer, x - sideX, y + lift, z + sideZ, shade, light);
            corner(pose, buffer, x + sideX, y + WIDTH - lift, z - sideZ, shade, light);
        }

        private static void corner(
                PoseStack.Pose pose,
                VertexConsumer buffer,
                float x,
                float y,
                float z,
                float shade,
                int light) {
            buffer.addVertex(pose, x, y, z)
                    .setColor(
                            (int) (RED * shade),
                            (int) (GREEN * shade),
                            (int) (BLUE * shade),
                            OPAQUE)
                    .setLight(light);
        }
    }
}
