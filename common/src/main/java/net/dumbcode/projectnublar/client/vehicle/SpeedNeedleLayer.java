package net.dumbcode.projectnublar.client.vehicle;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.BiConsumer;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/**
 * The needle of the speedometer on the dashboard. The local driver sees it through his own eyes; it
 * shows the speed of his own car state. At rest it points down to the left, and it goes round over
 * the top to the right. The truck has two dials, and both show the same: its steering wheel hides
 * one of them or the other.
 *
 * <p>Client render thread only.
 */
final class SpeedNeedleLayer extends GeoRenderLayer<VehicleEntity, Void, EntityRenderState> {
    private static final String DIAL = "speed_dial";
    private static final int COLOUR = 0xFFC8281E;

    /** The needle points this far to the left of the top at rest, and to the right at its end. */
    private static final double END_DEGREES = 120.0;

    /** The end of the dial, as a share of the top speed: a boost still moves the needle. */
    private static final double DIAL_END = 1.25;

    /** Half of the width of the needle, in blocks of the game. */
    private static final float HALF_WIDTH = 0.01F;

    /** The needle lies this far in front of the dial, in blocks, so the two never flicker. */
    private static final float ABOVE_DIAL = 0.005F;

    /** The second dial of the truck is this far to the right of the first one, in blocks. */
    private static final float SECOND_DIAL = 0.4375F;

    private final VehicleKind kind;
    private final PerBoneRender<EntityRenderState> submit = this::submitNeedle;
    private final SubmitNodeCollector.CustomGeometryRenderer draw = this::draw;

    // Only the local driver has needles, and all of them look the same.
    private final Quaternionf turn = new Quaternionf();
    private float length;
    private int light;

    SpeedNeedleLayer(
            GeoRenderer<VehicleEntity, Void, EntityRenderState> renderer, VehicleKind kind) {
        super(renderer);
        this.kind = kind;
    }

    @Override
    public void addRenderData(
            VehicleEntity vehicle,
            @Nullable Void relatedObject,
            EntityRenderState state,
            float partialTick) {
        if (seenByDriver(vehicle)) {
            CarState car = vehicle.car();
            float speed = (float) Mth.lerp(partialTick, car.oldSpeed, car.speed);
            state.addGeckolibData(VehicleRenderKeys.SPEED, speed);
        }
    }

    private static boolean seenByDriver(VehicleEntity vehicle) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        return player != null
                && player.getVehicle() == vehicle
                && seenByDriver(
                        vehicle.seatOf(player),
                        minecraft.options.getCameraType(),
                        player == minecraft.getCameraEntity());
    }

    /**
     * Returns whether a rider sees the dashboard as its driver.
     *
     * @param seat his seat; 0 is the driver's
     * @param camera the view that he has chosen
     * @param ownEyes whether he sees through his own eyes and not through those of another creature
     */
    static boolean seenByDriver(int seat, CameraType camera, boolean ownEyes) {
        return seat == 0 && camera.isFirstPerson() && ownEyes;
    }

    /**
     * Returns where the needle points, in degrees to the right of the top of the dial.
     *
     * @param speed the speed in blocks per second; reverse counts as forward
     * @param topSpeed the top speed of the vehicle
     */
    static double needleDegrees(double speed, double topSpeed) {
        double share = Math.min(1.0, Math.abs(speed) / (topSpeed * DIAL_END));
        return Mth.lerp(share, -END_DEGREES, END_DEGREES);
    }

    /** Returns the height of the dial that the artist has painted, in blocks of the game. */
    private static double dialHeight(VehicleKind kind, int variation) {
        return switch (kind) {
            case JEEP -> kind.spec().closedRoof(variation, 0) ? 0.131 : 0.175;
            case TRUCK -> 0.1875;
        };
    }

    @Override
    public void addPerBoneRender(
            RenderPassInfo<EntityRenderState> pass,
            BiConsumer<GeoBone, PerBoneRender<EntityRenderState>> consumer) {
        if (pass.getGeckolibData(VehicleRenderKeys.SPEED) != null) {
            pass.model().getBone(DIAL).ifPresent(dial -> consumer.accept(dial, submit));
        }
    }

    /**
     * Hands the needles on. The pose stands in the middle of the dial, with z from its face to the
     * driver, x to his right and y up along the face.
     */
    private void submitNeedle(
            RenderPassInfo<EntityRenderState> pass, GeoBone dial, SubmitNodeCollector tasks) {
        double degrees =
                needleDegrees(
                        pass.getGeckolibData(VehicleRenderKeys.SPEED),
                        kind.handling().engine().topSpeed());
        int variation = pass.getGeckolibData(VehicleRenderKeys.VARIATION);
        VehicleSpec spec = kind.spec();
        length = (float) (dialHeight(kind, variation) / 2.0);
        light = pass.packedLight();

        // The pose counts blocks of the model file, and the needle has its size in the game.
        float scale = 1.0F / (float) spec.scale();
        PoseStack poses = pass.poseStack();
        poses.scale(scale, scale, scale);
        // A turn about z above 0 goes to the left for the driver.
        turn.rotationZ((float) -Math.toRadians(degrees));
        submitOnDial(poses, tasks, 0.0F);
        if (kind == VehicleKind.TRUCK) {
            submitOnDial(poses, tasks, SECOND_DIAL);
        }
    }

    private void submitOnDial(PoseStack poses, SubmitNodeCollector tasks, float right) {
        poses.pushPose();
        poses.translate(right, 0.0F, 0.0F);
        poses.mulPose(turn);
        tasks.submitCustomGeometry(poses, RenderTypes.textBackground(), draw);
        poses.popPose();
    }

    /** One strip from the middle of the dial outward, with its front to the driver. */
    private void draw(PoseStack.Pose pose, VertexConsumer buffer) {
        corner(pose, buffer, -HALF_WIDTH, 0.0F);
        corner(pose, buffer, HALF_WIDTH, 0.0F);
        corner(pose, buffer, HALF_WIDTH, length);
        corner(pose, buffer, -HALF_WIDTH, length);
    }

    private void corner(PoseStack.Pose pose, VertexConsumer buffer, float x, float y) {
        buffer.addVertex(pose, x, y, ABOVE_DIAL).setColor(COLOUR).setLight(light);
    }
}
