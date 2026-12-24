package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.constant.dataticket.DataTicket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** How the riders of a vehicle are drawn: their place, their tilt, their arms, legs and heads. */
class RiderPoseTest {
    private static final double CLOSE = 0.001;

    /** The measured wheelbase is 0.01 longer than two axles, which lifts a tilted car a little. */
    private static final double NEAR = 0.003;

    /** The age at which the arms of a player hang closest: half of the period of his breath. */
    private static final float NO_SWING = 34.9F;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        // The game gives the items their defaults during data loading.
        for (var defaults :
                BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(
                        VanillaRegistries.createLookup())) {
            defaults.apply();
        }
    }

    @Test
    void theDriverOfAJeepTurnsTheLeftArmIn() {
        HumanoidArm outer = RiderPose.outerArm(VehicleSpec.JEEP.seats().getFirst().left());
        assertEquals(HumanoidArm.LEFT, outer);

        PlayerModel vanilla = posed(null);
        PlayerModel driver = posed(outer);
        assertEquals(vanilla.leftArm.zRot + 0.4538F, driver.leftArm.zRot, CLOSE, "26 degrees in");
        assertEquals(vanilla.leftArm.xRot, driver.leftArm.xRot, CLOSE, "as far forward as before");
        assertEquals(-0.3142F, vanilla.leftLeg.yRot, CLOSE, "18 degrees out");
        assertEquals(-0.1396F, driver.leftLeg.yRot, CLOSE, "8 degrees out");

        // In the space of the model +x is his left. The hand and the foot come to the middle.
        assertTrue(end(driver.leftArm).x < end(vanilla.leftArm).x - 3.0F, "hand");
        assertTrue(end(driver.leftLeg).x < end(vanilla.leftLeg).x - 1.0F, "foot");
        assertLimb(vanilla.rightArm, driver.rightArm);
        assertLimb(vanilla.rightLeg, driver.rightLeg);
    }

    @Test
    void theFrontPassengerIsTheMirrorOfTheDriver() {
        HumanoidArm outer = RiderPose.outerArm(VehicleSpec.TRUCK.seats().get(1).left());
        assertEquals(HumanoidArm.RIGHT, outer);

        PlayerModel vanilla = posed(null);
        PlayerModel passenger = posed(outer);
        assertEquals(vanilla.rightArm.zRot - 0.4538F, passenger.rightArm.zRot, CLOSE);
        assertEquals(0.1396F, passenger.rightLeg.yRot, CLOSE);
        assertTrue(end(passenger.rightArm).x > end(vanilla.rightArm).x + 3.0F, "hand");
        assertTrue(end(passenger.rightLeg).x > end(vanilla.rightLeg).x + 1.0F, "foot");
        assertLimb(vanilla.leftArm, passenger.leftArm);
        assertLimb(vanilla.leftLeg, passenger.leftLeg);
    }

    /**
     * Each rider on a side of the vehicle has an outer side, also on a rear seat beside another.
     */
    @Test
    void theOuterSideFollowsThePlaceOfTheSeatAndNotItsNumber() {
        assertEquals(HumanoidArm.LEFT, RiderPose.outerArm(0.3));
        assertEquals(HumanoidArm.RIGHT, RiderPose.outerArm(-0.3));
    }

    /**
     * The two sit 0.94 apart, 0.47 to each side of the middle. The inner arms hang as the game has
     * them, with the swing of the breath at its least; the legs do not swing.
     */
    @Test
    void theInnerArmsAndLegsOfTheTwoRearRidersDoNotMeet() {
        PlayerModel left = rearRider(2, NO_SWING);
        PlayerModel right = rearRider(3, NO_SWING);
        assertTrue(mostRight(left.rightArm, 2) > 0.0, "the arm of the left rider");
        assertTrue(mostLeft(right.leftArm, 3) < 0.0, "the arm of the right rider");
        assertTrue(mostRight(left.rightLeg, 2) > 0.02, "the leg of the left rider");
        assertTrue(mostLeft(right.leftLeg, 3) < -0.02, "the leg of the right rider");

        // The outer arms end inside the sides of the body, 1.05 from the middle.
        assertTrue(mostLeft(left.leftArm, 2) < 1.05, "the outer arm of the left rider");
        assertTrue(mostRight(right.rightArm, 3) > -1.05, "the outer arm of the right rider");
    }

    /** At the widest swing of the breath the two sleeves touch: each goes 0.05 over the middle. */
    @Test
    void theSwingOfTheBreathTakesAnInnerArmOfTheRearRidersOnlyALittleOverTheMiddle() {
        assertEquals(-0.052, mostRight(rearRider(2, 0.0F).rightArm, 2), 0.002);
        assertEquals(0.052, mostLeft(rearRider(3, 0.0F).leftArm, 3), 0.002);
    }

    @Test
    void aRiderWhoDrawsABowKeepsTheVanillaPose() {
        ItemStack bow = new ItemStack(Items.BOW);
        ItemStack nothing = ItemStack.EMPTY;
        assertFalse(RiderPose.handsAreFree(true, bow, nothing), "draws it");
        assertTrue(RiderPose.handsAreFree(false, bow, nothing), "only holds it");
        assertTrue(RiderPose.handsAreFree(false, nothing, nothing));
    }

    @Test
    void aMapInBothHandsAndALoadedCrossbowKeepTheHandsBusy() {
        ItemStack nothing = ItemStack.EMPTY;
        ItemStack torch = new ItemStack(Items.TORCH);
        ItemStack map = new ItemStack(Items.FILLED_MAP);
        map.set(DataComponents.MAP_ID, new MapId(1));
        assertFalse(RiderPose.handsAreFree(false, map, nothing));
        assertTrue(RiderPose.handsAreFree(false, map, torch), "the game shows it in one hand");
        assertTrue(RiderPose.handsAreFree(false, nothing, map));

        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        assertTrue(RiderPose.handsAreFree(false, crossbow, nothing));
        crossbow.set(
                DataComponents.CHARGED_PROJECTILES,
                ChargedProjectiles.ofNonEmpty(List.of(new ItemStack(Items.ARROW))));
        assertFalse(RiderPose.handsAreFree(false, crossbow, nothing));
        assertFalse(RiderPose.handsAreFree(false, nothing, crossbow));
    }

    /** The nose is up by 26.6 degrees: a slope of 1 in 2 that the car climbs. */
    @Test
    void theSeatShiftFollowsASlope() {
        BodyMotion.Pose slope = onSlope(VehicleKind.JEEP, 26.565, 0.0);
        VehicleSpec.Point seat = VehicleSpec.JEEP.seats().getFirst();

        // The driver's seat, 0.43 behind the middle and 1.14 up, goes 0.46 back and 0.31 down.
        Vec3 south = RiderPose.seatShift(slope, seat.forward(), seat.left(), seat.up(), 0.0F);
        assertEquals(0.0, south.x, NEAR);
        assertEquals(-0.3127, south.y, NEAR);
        assertEquals(-0.4644, south.z, NEAR);

        // A car at yaw 90 looks to −x, so back is +x.
        Vec3 west = RiderPose.seatShift(slope, seat.forward(), seat.left(), seat.up(), 90.0F);
        assertEquals(0.4644, west.x, NEAR);
        assertEquals(-0.3127, west.y, NEAR);
        assertEquals(0.0, west.z, NEAR);
    }

    @Test
    void theSeatShiftFollowsABankToTheLeft() {
        // The right side is up by 20 degrees: the driver on the left goes down and to the left.
        BodyMotion.Pose bank = onSlope(VehicleKind.JEEP, 0.0, 20.0);
        Vec3 shift = RiderPose.seatShift(bank, -0.43, 0.57, 1.14, 0.0F);
        assertEquals(0.3555, shift.x, CLOSE, "to the left, which is +x at yaw 0");
        assertEquals(-0.2637, shift.y, CLOSE);
        assertEquals(0.0, shift.z, CLOSE);
    }

    /**
     * The game puts the rider's entity so that his eyes are in the tilted car. His picture sits on
     * the cushion and leans back, and its head must be at those eyes: there others hit him.
     */
    @Test
    void theDrawnHeadIsWhereTheEyesOfTheRiderAre() {
        BodyMotion.Pose slope = onSlope(VehicleKind.JEEP, 26.565, 0.0);
        Vec3 vehicle = new Vec3(100.0, 64.0, 200.0);
        // The eyes are 1.02 above the cushion, 2.16 above the vehicle's place on level ground.
        Vec3 eyes = vehicle.add(RiderPose.placeOf(slope, -0.43, 0.57, 2.16, 0.0F));
        assertEquals(100.57, eyes.x, NEAR);
        assertEquals(65.7396, eyes.y, NEAR);
        assertEquals(198.6494, eyes.z, NEAR);

        // His feet are 1.62 below his eyes, and he sits 0.6 above his feet.
        Vec3 feet = eyes.subtract(0.0, 1.62, 0.0);
        Vec3 cushion = RiderPose.placeOf(slope, -0.43, 0.57, 1.14, 0.0F);
        Vec3 left = RiderPose.whatIsLeft(vehicle, cushion, new Vec3(0.0, 0.6, 0.0), feet);
        assertEquals(0.0, left.x, NEAR);
        assertEquals(0.1077, left.y, NEAR);
        assertEquals(0.4562, left.z, NEAR);

        AvatarRenderState state = sitting();
        RiderPose.write(state, slope, 0.6F, null);
        PoseStack poses = turnedTo(0.0F);
        RiderPose.tilt(state, poses);
        Vector3f head = poses.last().pose().transformPosition(0.0F, 1.62F, 0.0F, new Vector3f());
        assertEquals(eyes.x, feet.x + left.x + head.x, NEAR);
        assertEquals(eyes.y, feet.y + left.y + head.y, NEAR);
        assertEquals(eyes.z, feet.z + left.z + head.z, NEAR);
    }

    @Test
    void onLevelGroundNothingIsLeftBetweenARiderAndHisPicture() {
        BodyMotion.Pose level = onSlope(VehicleKind.JEEP, 0.0, 0.0);
        Vec3 cushion = RiderPose.placeOf(level, -0.43, 0.57, 1.14, 0.0F);
        Vec3 left =
                RiderPose.whatIsLeft(
                        new Vec3(100.0, 64.0, 200.0),
                        cushion,
                        new Vec3(0.0, 0.6, 0.0),
                        new Vec3(100.57, 64.54, 199.57));
        assertEquals(0.0, left.length(), CLOSE);
    }

    /** On a slope of 1 in 2 the offset alone would move the figure by 14 pixels. */
    @Test
    void theFigureInTheInventoryStandsUprightInItsFrame() {
        AvatarRenderState state = sitting();
        RiderPose.write(state, onSlope(VehicleKind.JEEP, 26.565, 0.0), 0.6F, null);
        state.passengerOffset = new Vec3(0.0, 0.1, 0.46);
        RiderPose.leaveSlope(state);
        assertNull(state.passengerOffset);
        PoseStack poses = turnedTo(0.0F);
        RiderPose.tilt(state, poses);
        assertPoint(0.0, 1.6, 0.0, poses, 0.0F, 1.6F, 0.0F);

        // One who sits in a minecart keeps what the game has given him.
        AvatarRenderState other = sitting();
        other.passengerOffset = new Vec3(0.0, 0.1, 0.0);
        RiderPose.leaveSlope(other);
        assertEquals(new Vec3(0.0, 0.1, 0.0), other.passengerOffset);
    }

    @Test
    void aRiderTiltsWithTheCarAboutHisSeat() {
        AvatarRenderState state = sitting();
        RiderPose.write(state, onSlope(VehicleKind.JEEP, 26.565, 0.0), 0.6F, null);
        PoseStack poses = turnedTo(0.0F);
        RiderPose.tilt(state, poses);

        // At yaw 0 he looks to +z. His seat stays, his head goes back and his knees go up.
        assertPoint(0.0, 0.6, 0.0, poses, 0.0F, 0.6F, 0.0F);
        assertPoint(0.0, 0.6 + 0.8944, -0.4472, poses, 0.0F, 1.6F, 0.0F);
        assertPoint(0.0, 0.6 + 0.4472, 0.8944, poses, 0.0F, 0.6F, -1.0F);
    }

    @Test
    void aRiderLeansToTheLeftWhenTheRightSideOfTheCarIsUp() {
        AvatarRenderState state = sitting();
        RiderPose.write(state, onSlope(VehicleKind.JEEP, 0.0, 20.0), 0.6F, null);
        PoseStack poses = turnedTo(0.0F);
        RiderPose.tilt(state, poses);

        // At yaw 0 his left is +x.
        assertPoint(0.3420, 0.6 + 0.9397, 0.0, poses, 0.0F, 1.6F, 0.0F);
    }

    @Test
    void aPlayerOnFootKeepsHisPose() {
        PoseStack poses = turnedTo(0.0F);
        RiderPose.tilt(sitting(), poses);
        assertPoint(0.0, 1.6, 0.0, poses, 0.0F, 1.6F, 0.0F);
    }

    @Test
    void theHeadTurnsToTheShoulderAndNoFurther() {
        assertEquals(0.0F, RiderPose.headTurn(0.0F));
        assertEquals(104.0F, RiderPose.headTurn(104.0F));
        assertEquals(-104.0F, RiderPose.headTurn(-104.0F));
        assertEquals(105.0F, RiderPose.headTurn(106.0F));
        assertEquals(-105.0F, RiderPose.headTurn(-106.0F));
        assertEquals(105.0F, RiderPose.headTurn(150.0F));
        assertEquals(52.5F, RiderPose.headTurn(165.0F), CLOSE, "on its way round");
        assertEquals(0.0F, RiderPose.headTurn(180.0F), CLOSE);
        assertEquals(0.0F, RiderPose.headTurn(-180.0F), CLOSE);
        assertEquals(-52.5F, RiderPose.headTurn(195.0F), CLOSE);
    }

    @Test
    void theHeadNeverJumpsWhileTheViewGoesRound() {
        float before = RiderPose.headTurn(-360.0F);
        for (float view = -359.5F; view <= 360.0F; view += 0.5F) {
            float now = RiderPose.headTurn(view);
            assertEquals(before, now, 1.76F, "at a view of " + view);
            assertTrue(Math.abs(now) <= 105.0F, "at a view of " + view);
            before = now;
        }
    }

    // ---- Helpers ----

    /** Returns the pose of a car that has stood on an even slope for a while. */
    private static BodyMotion.Pose onSlope(VehicleKind kind, double pitch, double roll) {
        BodyMotion motion = new BodyMotion();
        BodyMotion.Tick tick = VehicleBonesTest.standing();
        motion.step(kind, tick, pose -> VehicleBonesTest.tilted(kind, pose, pitch, roll));
        return motion.pose(1.0F);
    }

    private static PoseStack turnedTo(float bodyYaw) {
        PoseStack poses = new PoseStack();
        poses.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        return poses;
    }

    private static void assertPoint(
            double x, double y, double z, PoseStack poses, float ofX, float ofY, float ofZ) {
        Vector3f moved = poses.last().pose().transformPosition(ofX, ofY, ofZ, new Vector3f());
        assertEquals(x, moved.x, CLOSE, "x");
        assertEquals(y, moved.y, CLOSE, "y");
        assertEquals(z, moved.z, CLOSE, "z");
    }

    /** Returns the model of the rider on a rear seat of the Jeep. */
    private static PlayerModel rearRider(int seat, float ageInTicks) {
        double left = VehicleSpec.JEEP.seats().get(seat).left();
        return posed(RiderPose.outerArm(left), ageInTicks);
    }

    /** Returns how far to the left a limb reaches, in blocks from the middle of the Jeep. */
    private static double mostLeft(ModelPart limb, int seat) {
        return Collections.max(corners(limb, seat));
    }

    private static double mostRight(ModelPart limb, int seat) {
        return Collections.min(corners(limb, seat));
    }

    /** Returns how far to the left each corner of a limb is. The sleeve over it does not count. */
    private static List<Double> corners(ModelPart limb, int seat) {
        double middle = VehicleSpec.JEEP.seats().get(seat).left();
        List<Double> corners = new ArrayList<>();
        limb.visit(
                new PoseStack(),
                (pose, path, _, cube) -> {
                    if (!path.isEmpty()) {
                        return;
                    }
                    for (ModelPart.Polygon side : cube.polygons) {
                        for (ModelPart.Vertex corner : side.vertices()) {
                            Vector3f place =
                                    pose.pose()
                                            .transformPosition(
                                                    corner.worldX(),
                                                    corner.worldY(),
                                                    corner.worldZ(),
                                                    new Vector3f());
                            // +x of the model is his left, and the game draws a player 0.9375 as
                            // large.
                            corners.add(middle + 0.9375 * place.x);
                        }
                    }
                });
        return corners;
    }

    /** Returns the model of a rider with the given arm at the door. */
    private static PlayerModel posed(@Nullable HumanoidArm outer) {
        return posed(outer, 0.0F);
    }

    private static PlayerModel posed(@Nullable HumanoidArm outer, float ageInTicks) {
        AvatarRenderState state = sitting();
        state.ageInTicks = ageInTicks;
        RiderPose.write(state, new BodyMotion().pose(1.0F), 0.6F, outer);
        PlayerModel model = new PlayerModel(playerParts(), false);
        model.setupAnim(state);
        RiderPose.poseLimbs(model, state);
        return model;
    }

    private static ModelPart playerParts() {
        return LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, false), 64, 64)
                .bakeRoot();
    }

    private static AvatarRenderState sitting() {
        AvatarRenderState state = new Rider();
        state.isPassenger = true;
        return state;
    }

    /** The game supplies this map through a mixin. Common tests have no mixins. */
    private static final class Rider extends AvatarRenderState {
        private final Map<DataTicket<?>, Object> data = new HashMap<>();

        @Override
        public Map<DataTicket<?>, Object> getDataMap() {
            return data;
        }
    }

    /** Returns the lower end of a limb, in pixels of the model. */
    private static Vector3f end(ModelPart limb) {
        PoseStack poses = new PoseStack();
        limb.translateAndRotate(poses);
        return poses.last().pose().transformPosition(0.0F, 0.75F, 0.0F, new Vector3f()).mul(16.0F);
    }

    private static void assertLimb(ModelPart expected, ModelPart actual) {
        assertEquals(expected.xRot, actual.xRot, CLOSE);
        assertEquals(expected.yRot, actual.yRot, CLOSE);
        assertEquals(expected.zRot, actual.zRot, CLOSE);
    }
}
