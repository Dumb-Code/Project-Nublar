package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** How the riders of a vehicle are drawn: their place, their tilt, their arms, legs and heads. */
class RiderPoseTest {
    private static final double CLOSE = 0.001;

    /** The measured wheelbase is 0.01 longer than two axles, which lifts a tilted car a little. */
    private static final double NEAR = 0.003;

    /**
     * Half of the period in which the arms of a player swing out and in with his breath, in ticks.
     */
    private static final float BREATH = 34.9F;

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
        PlayerModel vanilla = posed(0.57, false);
        PlayerModel driver = posed(VehicleSpec.JEEP.seats().getFirst().left(), true);
        assertEquals(0.4538F, driver.leftArm.zRot, CLOSE, "26 degrees in, without his breath");
        assertEquals(3.6F, driver.leftArm.x, CLOSE, "1.4 pixels closer");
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
        PlayerModel vanilla = posed(-0.69, false);
        PlayerModel passenger = posed(VehicleSpec.TRUCK.seats().get(1).left(), true);
        assertEquals(-0.4538F, passenger.rightArm.zRot, CLOSE);
        assertEquals(-3.6F, passenger.rightArm.x, CLOSE);
        assertEquals(0.1396F, passenger.rightLeg.yRot, CLOSE);
        assertTrue(end(passenger.rightArm).x > end(vanilla.rightArm).x + 3.0F, "hand");
        assertTrue(end(passenger.rightLeg).x > end(vanilla.rightLeg).x + 1.0F, "foot");
        assertLimb(vanilla.leftArm, passenger.leftArm);
        assertLimb(vanilla.leftLeg, passenger.leftLeg);
    }

    /** The post of the roll bar stands before the knees of the two in the rear. */
    @Test
    void theOuterLegOfARearRiderPointsAlmostStraightAhead() {
        assertEquals(-0.0349F, rearRider(2, 0.0F, false).leftLeg.yRot, CLOSE, "2 degrees out");
        assertEquals(0.0349F, rearRider(3, 0.0F, false).rightLeg.yRot, CLOSE);
    }

    /**
     * The two sit 0.94 apart, 0.47 to each side of the middle. Their inner arms, sleeves and legs
     * stay on their own side during the whole breath, with wide and with slim arms.
     */
    @Test
    void theInnerArmsAndLegsOfTheTwoRearRidersDoNotMeet() {
        for (boolean slim : new boolean[] {false, true}) {
            for (float age = 0.0F; age < 2.0F * BREATH; age += 1.0F) {
                PlayerModel left = rearRider(2, age, slim);
                PlayerModel right = rearRider(3, age, slim);
                assertTrue(mostRight(left.rightArm, 2) > 0.01, "the arm of the left rider");
                assertTrue(mostLeft(right.leftArm, 3) < -0.01, "the arm of the right rider");
                assertTrue(mostRight(left.rightLeg, 2) > 0.0, "the leg of the left rider");
                assertTrue(mostLeft(right.leftLeg, 3) < 0.0, "the leg of the right rider");

                // The outer arms end inside the sides of the body, 1.05 from the middle.
                assertTrue(mostLeft(left.leftArm, 2) < 1.05, "the outer arm of the left rider");
                assertTrue(mostRight(right.rightArm, 3) > -1.05, "that of the right rider");
            }
        }
    }

    @Test
    void onlyARiderWithANeighbourKeepsHisInnerArmStill() {
        PlayerModel vanilla = posed(0.47, false);
        assertEquals(0.1F, vanilla.rightArm.zRot, CLOSE, "the breath takes the hand out");
        // The front seats are 1.14 apart: the inner arm of the driver swings as always.
        PlayerModel driver = rearRider(0, 0.0F, false);
        assertLimb(vanilla.rightArm, driver.rightArm);
        assertEquals(-5.0F, driver.rightArm.x, CLOSE);

        PlayerModel rear = rearRider(2, 0.0F, false);
        assertEquals(0.0F, rear.rightArm.zRot, CLOSE);
        assertEquals(-4.5F, rear.rightArm.x, CLOSE);
    }

    @Test
    void aRiderWhoUsesAnItemKeepsTheLimbsOfTheGame() {
        PlayerModel vanilla = RiderModels.posedByTheGame(RiderModels.sitting(), false);
        PlayerModel busy = posed(0.47, false);
        assertLimb(vanilla.leftArm, busy.leftArm);
        assertLimb(vanilla.rightArm, busy.rightArm);
        assertLimb(vanilla.leftLeg, busy.leftLeg);
        assertEquals(5.0F, busy.leftArm.x, CLOSE);
        assertEquals(-5.0F, busy.rightArm.x, CLOSE);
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

        AvatarRenderState state = RiderModels.sitting();
        RiderPose.write(state, slope, 0.6F, 0.57, true);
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
        AvatarRenderState state = RiderModels.sitting();
        RiderPose.write(state, onSlope(VehicleKind.JEEP, 26.565, 0.0), 0.6F, 0.57, true);
        state.passengerOffset = new Vec3(0.0, 0.1, 0.46);
        RiderPose.leaveSlope(state);
        assertNull(state.passengerOffset);
        PoseStack poses = turnedTo(0.0F);
        RiderPose.tilt(state, poses);
        assertPoint(0.0, 1.6, 0.0, poses, 0.0F, 1.6F, 0.0F);

        // One who sits in a minecart keeps what the game has given him.
        AvatarRenderState other = RiderModels.sitting();
        other.passengerOffset = new Vec3(0.0, 0.1, 0.0);
        RiderPose.leaveSlope(other);
        assertEquals(new Vec3(0.0, 0.1, 0.0), other.passengerOffset);
    }

    /** The shadow of the vehicle stands for that of its riders. */
    @Test
    void onlyARiderOnASeatCastsNoShadow() {
        AvatarRenderState rider = RiderModels.sitting();
        RiderPose.write(rider, onSlope(VehicleKind.JEEP, 0.0, 0.0), 0.6F, 0.57, false);
        assertTrue(RiderPose.sitsInVehicle(rider));
        assertFalse(RiderPose.sitsInVehicle(RiderModels.sitting()), "in a minecart or on a deck");
    }

    @Test
    void aRiderTiltsWithTheCarAboutHisSeat() {
        AvatarRenderState state = RiderModels.sitting();
        RiderPose.write(state, onSlope(VehicleKind.JEEP, 26.565, 0.0), 0.6F, 0.57, true);
        PoseStack poses = turnedTo(0.0F);
        RiderPose.tilt(state, poses);

        // At yaw 0 he looks to +z. His seat stays, his head goes back and his knees go up.
        assertPoint(0.0, 0.6, 0.0, poses, 0.0F, 0.6F, 0.0F);
        assertPoint(0.0, 0.6 + 0.8944, -0.4472, poses, 0.0F, 1.6F, 0.0F);
        assertPoint(0.0, 0.6 + 0.4472, 0.8944, poses, 0.0F, 0.6F, -1.0F);
    }

    @Test
    void aRiderLeansToTheLeftWhenTheRightSideOfTheCarIsUp() {
        AvatarRenderState state = RiderModels.sitting();
        RiderPose.write(state, onSlope(VehicleKind.JEEP, 0.0, 20.0), 0.6F, 0.57, true);
        PoseStack poses = turnedTo(0.0F);
        RiderPose.tilt(state, poses);

        // At yaw 0 his left is +x.
        assertPoint(0.3420, 0.6 + 0.9397, 0.0, poses, 0.0F, 1.6F, 0.0F);
    }

    @Test
    void aPlayerOnFootKeepsHisPose() {
        PoseStack poses = turnedTo(0.0F);
        RiderPose.tilt(RiderModels.sitting(), poses);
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
    private static PlayerModel rearRider(int seat, float ageInTicks, boolean slim) {
        double left = VehicleSpec.JEEP.seats().get(seat).left();
        return RiderModels.onSeat(left, true, ageInTicks, slim);
    }

    /** Returns how far to the left a limb reaches, in blocks from the middle of the Jeep. */
    private static double mostLeft(ModelPart limb, int seat) {
        return Collections.max(corners(limb, seat));
    }

    private static double mostRight(ModelPart limb, int seat) {
        return Collections.min(corners(limb, seat));
    }

    /** Returns how far to the left each corner of a limb is, with the sleeve over it. */
    private static List<Double> corners(ModelPart limb, int seat) {
        double middle = VehicleSpec.JEEP.seats().get(seat).left();
        List<Double> corners = new ArrayList<>();
        limb.visit(
                new PoseStack(),
                (pose, _, _, cube) -> {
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

    /** Returns the model of a rider at the age of 0. */
    private static PlayerModel posed(double left, boolean handsAreFree) {
        return RiderModels.onSeat(left, handsAreFree, 0.0F, false);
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
