package net.dumbcode.projectnublar.client.vehicle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Matrix4fc;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

/**
 * The soft red halo around each rear lamp of one vehicle, stronger while the driver brakes. Each is
 * a round spot that faces the camera, a little in front of its lamp. It is full from behind and
 * fades to nothing at the side of the vehicle.
 *
 * <p>Client render thread only. One object per vehicle; the numbers hold for one frame.
 */
final class TailHalo {
    /** Vanilla's soft round spot, white with a clear edge. */
    private static final Identifier SPOT =
            Identifier.withDefaultNamespace("textures/particle/flash.png");

    private static final int COLOUR = 0xFF2010;

    private static final double ALPHA = 0.28;
    private static final double BRAKING_ALPHA = 0.50;

    /** Half of the side of the spot, in blocks: for two large lamps, and for four smaller ones. */
    private static final float HALF_SIZE = 0.42F;

    private static final float SMALL_HALF_SIZE = 0.36F;

    /** The spot stands this far from the lamp toward the camera, so the body does not cut it. */
    private static final double IN_FRONT = 0.35;

    /** The cosine of the angle to straight behind the car at which the halo is gone. */
    private static final double SIDE = 0.1;

    /** The halo lies over the paint of the car. The passes of the model use the orders 0 to 7. */
    private static final int OVER_THE_CAR = 8;

    private final SubmitNodeCollector.CustomGeometryRenderer draw = this::draw;
    private final Vector3f lamp = new Vector3f();
    private final Vector3f rear = new Vector3f();
    private final Vector3f middle = new Vector3f();
    private final Vector3f corner = new Vector3f();
    private final Vector3f right = new Vector3f();
    private final Vector3f up = new Vector3f();

    /** Per lamp: its place, from the drawn place of the vehicle, with the axes of the world. */
    private double[] places = {};

    private int lamps;
    private float halfSize;
    private double alpha;

    /** The direction straight out of the rear of the body, with the axes of the world. */
    private double rearX;

    private double rearY;
    private double rearZ;

    /** The camera, from the drawn place of the vehicle. */
    private double cameraX;

    private double cameraY;
    private double cameraZ;

    /**
     * Notes for a frame where the lamps are.
     *
     * @param spec the measures of the vehicle
     * @param pose how the vehicle is drawn in this frame
     * @param yaw the yaw at which it is drawn
     * @param red the rear lamps: 0 = off, 1 = lights on, 2 = the driver brakes
     */
    void extract(VehicleSpec spec, BodyMotion.Pose pose, float yaw, double red) {
        List<VehicleSpec.Point> points = spec.tailLamps();
        lamps = points.size();
        halfSize = lamps > 2 ? SMALL_HALF_SIZE : HALF_SIZE;
        alpha = GroundLight.byLamp(red, ALPHA, BRAKING_ALPHA);
        if (places.length != 3 * lamps) {
            places = new double[3 * lamps];
        }
        for (int i = 0; i < lamps; i++) {
            VehicleSpec.Point point = points.get(i);
            pose.moveWithBody(point.forward(), point.left(), point.up(), lamp);
            // The pose counts x to the right and z to the rear.
            places[3 * i] = VehicleSpec.offsetX(-lamp.z, -lamp.x, yaw);
            places[3 * i + 1] = lamp.y;
            places[3 * i + 2] = VehicleSpec.offsetZ(-lamp.z, -lamp.x, yaw);
        }
        pose.moveWithBody(0.0, 0.0, 0.0, lamp);
        pose.moveWithBody(-1.0, 0.0, 0.0, rear).sub(lamp);
        rearX = VehicleSpec.offsetX(-rear.z, -rear.x, yaw);
        rearY = rear.y;
        rearZ = VehicleSpec.offsetZ(-rear.z, -rear.x, yaw);
    }

    /**
     * Hands the halos on to the game.
     *
     * @param poses the pose: the drawn place of the vehicle, with the axes of the world
     * @param tasks takes what is drawn
     * @param x the camera, from the drawn place of the vehicle
     * @param y the camera
     * @param z the camera
     * @param turn the turn of the camera
     */
    void submit(
            PoseStack poses,
            SubmitNodeCollector tasks,
            double x,
            double y,
            double z,
            Quaternionfc turn) {
        look(x, y, z, turn);
        tasks.order(OVER_THE_CAR).submitCustomGeometry(poses, RenderTypes.eyes(SPOT), draw);
    }

    /** Notes from where the frame looks at the lamps. */
    void look(double x, double y, double z, Quaternionfc turn) {
        cameraX = x;
        cameraY = y;
        cameraZ = z;
        turn.transform(right.set(1.0F, 0.0F, 0.0F));
        turn.transform(up.set(0.0F, 1.0F, 0.0F));
    }

    /** Writes the halos that this camera sees. */
    void draw(PoseStack.Pose pose, VertexConsumer buffer) {
        for (int i = 0; i < lamps; i++) {
            double wayX = cameraX - places[3 * i];
            double wayY = cameraY - places[3 * i + 1];
            double wayZ = cameraZ - places[3 * i + 2];
            double way = Math.sqrt(wayX * wayX + wayY * wayY + wayZ * wayZ);
            double strength = alpha * facing((wayX * rearX + wayY * rearY + wayZ * rearZ) / way);
            // A camera nearer than the spot would stand behind it.
            if (strength > 0.0 && way > IN_FRONT) {
                double share = IN_FRONT / way;
                middle.set(
                        places[3 * i] + wayX * share,
                        places[3 * i + 1] + wayY * share,
                        places[3 * i + 2] + wayZ * share);
                drawSpot(pose.pose(), buffer, ARGB.color((float) strength, COLOUR));
            }
        }
    }

    /**
     * Returns how much of the halo a player sees.
     *
     * @param cosine of the angle between straight behind the car and the way to his eyes
     */
    static double facing(double cosine) {
        return Math.clamp((cosine - SIDE) / (1.0 - SIDE), 0.0, 1.0);
    }

    /** The corners go round to the left, as the camera sees them: such a face is drawn. */
    private void drawSpot(Matrix4fc pose, VertexConsumer buffer, int colour) {
        drawCorner(pose, buffer, 1.0F, -1.0F, colour);
        drawCorner(pose, buffer, 1.0F, 1.0F, colour);
        drawCorner(pose, buffer, -1.0F, 1.0F, colour);
        drawCorner(pose, buffer, -1.0F, -1.0F, colour);
    }

    private void drawCorner(
            Matrix4fc pose, VertexConsumer buffer, float across, float over, int colour) {
        middle.fma(across * halfSize, right, corner).fma(over * halfSize, up);
        pose.transformPosition(corner);
        buffer.addVertex(
                corner.x,
                corner.y,
                corner.z,
                colour,
                (across + 1.0F) / 2.0F,
                (1.0F - over) / 2.0F,
                OverlayTexture.NO_OVERLAY,
                LightCoordsUtil.FULL_BRIGHT,
                0.0F,
                1.0F,
                0.0F);
    }
}
