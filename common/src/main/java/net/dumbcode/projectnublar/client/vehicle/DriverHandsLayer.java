package net.dumbcode.projectnublar.client.vehicle;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.BiConsumer;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The arms of the local driver on the steering wheel, in his own skin. They show only while he
 * looks over the wheel, each for a hand that holds nothing: the game draws an item as always. The
 * wheel slides through the hands, so both stay in view in a curve.
 *
 * <p>Client render thread only.
 */
final class DriverHandsLayer extends GeoRenderLayer<VehicleEntity, Void, EntityRenderState> {
    /** The skin of the driver; no ticket = no arms in this frame. */
    static final DataTicket<PlayerSkin> SKIN =
            DataTicket.create("projectnublar_driver_skin", PlayerSkin.class);

    /** Whether each arm shows. */
    static final DataTicket<Boolean> LEFT_ARM =
            DataTicket.create("projectnublar_driver_left_arm", Boolean.class);

    static final DataTicket<Boolean> RIGHT_ARM =
            DataTicket.create("projectnublar_driver_right_arm", Boolean.class);

    /** An arm of the player model is this long, in blocks. */
    private static final float ARM_LENGTH = 0.75F;

    /** The shoulders stand this far behind the middle of the seat, in blocks. */
    private static final double SHOULDER_BEHIND = 0.05;

    /** The hands go along with this part of the turn of the steering wheel, up to a limit. */
    private static final double HAND_SHARE = 0.2;

    private static final double MAX_HAND_TURN = Math.toRadians(24.0);

    private final VehicleBones bones;
    private final Reach reach;
    private final Arms wide;
    private final Arms slim;
    private final PerBoneRender<EntityRenderState> drawArms = this::drawArms;

    // Reused for each arm.
    private final Vector3f shoulder = new Vector3f();
    private final Vector3f grip = new Vector3f();
    private final Quaternionf turn = new Quaternionf();

    /**
     * Makes the layer.
     *
     * @param renderer the renderer of the vehicle
     * @param bones its bones
     * @param wide a player model that nobody else uses: other players would pose its arms
     * @param slim the same with slim arms
     */
    DriverHandsLayer(
            GeoRenderer<VehicleEntity, Void, EntityRenderState> renderer,
            VehicleBones bones,
            PlayerModel wide,
            PlayerModel slim) {
        super(renderer);
        this.bones = bones;
        this.reach = bones.spec() == VehicleSpec.TRUCK ? Reach.TRUCK : Reach.JEEP;
        this.wide = new Arms(wide);
        this.slim = new Arms(slim);
    }

    /**
     * Where the arms of a driver begin and end, in blocks of the game, and how thick they are.
     *
     * @param shoulderAside a shoulder, to the side of the middle of the seat
     * @param shoulderUp a shoulder, above the cushion
     * @param gripAside a hand, to the side of the middle of the steering wheel
     * @param gripUp a hand, above it
     * @param gripBehind a hand, on the side of the wheel that looks to the driver
     * @param thickness the thickness of an arm as a share of that on a player: thinner arms leave
     *     the view free. It stays the same while the wheel turns
     */
    private record Reach(
            double shoulderAside,
            double shoulderUp,
            double gripAside,
            double gripUp,
            double gripBehind,
            float thickness) {
        private static final Reach JEEP = new Reach(0.36, 0.22, 0.169, 0.098, 0.036, 0.73F);
        private static final Reach TRUCK = new Reach(0.35, 0.33, 0.193, 0.111, 0.026, 0.70F);
    }

    /** The two arms of a player model, put to the origin. */
    private static final class Arms {
        private final ModelPart left;
        private final ModelPart right;
        private final ModelPart leftSleeve;
        private final ModelPart rightSleeve;

        private Arms(PlayerModel model) {
            left = atOrigin(model.leftArm);
            right = atOrigin(model.rightArm);
            leftSleeve = model.leftSleeve;
            rightSleeve = model.rightSleeve;
        }

        private static ModelPart atOrigin(ModelPart arm) {
            arm.setPos(0.0F, 0.0F, 0.0F);
            arm.setRotation(0.0F, 0.0F, 0.0F);
            return arm;
        }
    }

    @Override
    public void addRenderData(
            VehicleEntity vehicle,
            @Nullable Void relatedObject,
            EntityRenderState state,
            float partialTick) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isInvisible() || !VehicleView.wheelModeIn(vehicle)) {
            return;
        }
        boolean rightHanded = player.getMainArm() == HumanoidArm.RIGHT;
        boolean mainIsFree = player.getMainHandItem().isEmpty();
        boolean otherIsFree = player.getOffhandItem().isEmpty();
        state.addGeckolibData(SKIN, player.getSkin());
        state.addGeckolibData(LEFT_ARM, rightHanded ? otherIsFree : mainIsFree);
        state.addGeckolibData(RIGHT_ARM, rightHanded ? mainIsFree : otherIsFree);
        showSleeves(
                player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE),
                player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE));
    }

    /**
     * Only the local player's arms use these models, so the setting stays right until they draw.
     */
    private void showSleeves(boolean left, boolean right) {
        wide.leftSleeve.visible = left;
        wide.rightSleeve.visible = right;
        slim.leftSleeve.visible = left;
        slim.rightSleeve.visible = right;
    }

    @Override
    public void addPerBoneRender(
            RenderPassInfo<EntityRenderState> pass,
            BiConsumer<GeoBone, PerBoneRender<EntityRenderState>> consumer) {
        if (pass.getGeckolibData(SKIN) != null) {
            pass.model()
                    .getBone(VehicleBones.BODY)
                    .ifPresent(body -> consumer.accept(body, drawArms));
        }
    }

    /** Draws the arms. The pose is that of the body, so they move with it on the springs. */
    private void drawArms(
            RenderPassInfo<EntityRenderState> pass, GeoBone body, SubmitNodeCollector tasks) {
        GeoBone wheel = pass.model().getBone(VehicleBones.STEERING_WHEEL).orElse(null);
        if (wheel == null) {
            return;
        }
        // The bone pose stands at the pivot of the body; the arms count from the origin of the
        // file.
        PoseStack poses = pass.poseStack();
        body.translateAwayFromPivotPoint(poses);
        if (pass.getGeckolibData(LEFT_ARM)) {
            drawArm(pass, wheel, HumanoidArm.LEFT, tasks);
        }
        if (pass.getGeckolibData(RIGHT_ARM)) {
            drawArm(pass, wheel, HumanoidArm.RIGHT, tasks);
        }
    }

    private void drawArm(
            RenderPassInfo<EntityRenderState> pass,
            GeoBone wheel,
            HumanoidArm side,
            SubmitNodeCollector tasks) {
        PlayerSkin skin = pass.getGeckolibData(SKIN);
        boolean slimArms = skin.model() == PlayerModelType.SLIM;
        Arms arms = slimArms ? slim : wide;
        boolean left = side == HumanoidArm.LEFT;
        findArm(
                left ? 1 : -1,
                wheel,
                pass.getGeckolibData(VehicleRenderKeys.LOCK),
                pass.getGeckolibData(VehicleRenderKeys.VARIATION));

        PoseStack poses = pass.poseStack();
        poses.pushPose();
        poses.translate(shoulder.x, shoulder.y, shoulder.z);
        Vector3f way = grip.sub(shoulder);
        // The model of a player hangs its arms down along +y and stands on its head in this space.
        poses.mulPose(turn.rotationTo(0.0F, -1.0F, 0.0F, way.x, way.y, way.z));
        float thickness = reach.thickness() / (float) bones.spec().scale();
        poses.scale(-thickness, -way.length() / ARM_LENGTH, thickness);
        // The top of the arm is 2 pixels above its joint, and its middle 1 (slim: 0.5) beside it.
        float middle = slimArms ? 0.5F : 1.0F;
        poses.translate((left ? -middle : middle) / 16.0F, 2.0F / 16.0F, 0.0F);
        tasks.submitModelPart(
                left ? arms.left : arms.right,
                poses,
                RenderTypes.entityTranslucent(skin.body().texturePath()),
                pass.packedLight(),
                OverlayTexture.NO_OVERLAY,
                null);
        poses.popPose();
    }

    /**
     * Finds the shoulder and the hand of one arm, in blocks of the model file.
     *
     * @param aside 1 for the left arm, −1 for the right one
     * @param wheel the steering wheel
     * @param lock its place, −1 (full right) to +1 (full left)
     * @param variation the variation of the vehicle: the soft top has lower seats
     */
    private void findArm(int aside, GeoBone wheel, float lock, int variation) {
        VehicleSpec spec = bones.spec();
        VehicleSpec.Point seat = spec.seats().getFirst();
        bones.inFile(
                seat.forward() - SHOULDER_BEHIND,
                seat.left() + aside * reach.shoulderAside(),
                spec.seatUp(0, variation) + reach.shoulderUp(),
                shoulder);

        double angle =
                Math.clamp(
                        Math.toRadians(lock * VehicleBones.FULL_LOCK_DEGREES) * HAND_SHARE,
                        -MAX_HAND_TURN,
                        MAX_HAND_TURN);
        float scale = (float) spec.scale();
        grip.set(-aside * reach.gripAside(), reach.gripUp(), reach.gripBehind())
                .rotateZ((float) angle)
                .div(scale)
                .add(wheel.pivotX() / 16.0F, wheel.pivotY() / 16.0F, wheel.pivotZ() / 16.0F);
    }
}
