package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoLocator;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.loading.definition.geometry.Geometry;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.dinosaur.CullingMemory;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;
import net.dumbcode.projectnublar.entity.vehicle.rule.VehicleHandling;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * What a player sees of a vehicle, from the exported models: which bones show, where they stand and
 * how they turn. The bones note their place and draw nothing, so no test here needs a texture.
 */
class VehicleBonesTest {
    /** The body only, in the bits of the parts mask. */
    static final int BODY = 1;

    private static final int JEEP_WHEELS = 0b1_1110;
    private static final int JEEP_SEATS = 0b10_0000;
    private static final int TRUCK_CAB = 1 << 7;
    private static final int TRUCK_DECK = 1 << 8;
    private static final int TRUCK_SEATS = 1 << 9;
    private static final int TRUCK_ALL = 0b11_1111_1111;

    /** The bones that hang on the cab, with the cab. */
    static final Set<String> CAB =
            Set.of(
                    "cab",
                    "steering_column",
                    "steering_wheel",
                    "door_left",
                    "door_right",
                    "speed_dial",
                    "wiper_left",
                    "wiper_blade_left",
                    "wiper_right",
                    "wiper_blade_right");

    private static final double PIXEL = 1.0 / 16.0;
    private static final double CLOSE = 0.02;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aWheelBoneIsHiddenUntilItsPartIsPlaced() throws IOException {
        Drawing jeep = new Drawing(VehicleKind.JEEP, "jeep_roll_bar");
        Drawing truck = new Drawing(VehicleKind.TRUCK, "truck_fmtv");

        assertEquals(Set.of(), wheels(jeep.draw(frame(BODY))));
        assertEquals(Set.of("wheel_front_left"), wheels(jeep.draw(frame(BODY | 1 << 1))));
        assertEquals(Set.of("wheel_rear_left"), wheels(jeep.draw(frame(BODY | 1 << 2))));
        assertEquals(Set.of("wheel_front_right"), wheels(jeep.draw(frame(BODY | 1 << 3))));
        assertEquals(Set.of("wheel_rear_right"), wheels(jeep.draw(frame(BODY | 1 << 4))));

        assertEquals(Set.of(), wheels(truck.draw(frame(BODY))));
        assertEquals(Set.of("wheel_front_left"), wheels(truck.draw(frame(BODY | 1 << 1))));
        assertEquals(Set.of("wheel_middle_left"), wheels(truck.draw(frame(BODY | 1 << 2))));
        assertEquals(Set.of("wheel_rear_left"), wheels(truck.draw(frame(BODY | 1 << 3))));
        assertEquals(Set.of("wheel_front_right"), wheels(truck.draw(frame(BODY | 1 << 4))));
        assertEquals(Set.of("wheel_middle_right"), wheels(truck.draw(frame(BODY | 1 << 5))));
        assertEquals(Set.of("wheel_rear_right"), wheels(truck.draw(frame(BODY | 1 << 6))));
    }

    private static Set<String> wheels(Set<String> bones) {
        Set<String> wheels = new TreeSet<>(bones);
        wheels.removeIf(name -> !name.startsWith("wheel_"));
        return wheels;
    }

    @Test
    void everyWheelStandsWhereTheVehicleHasItsWheelPlace() throws IOException {
        assertWheel("jeep_roll_bar", "wheel_front_left", 1.69, 1.08, 0.55);
        assertWheel("jeep_soft_top", "wheel_rear_left", -1.69, 1.08, 0.55);
        assertWheel("jeep_open", "wheel_front_right", 1.69, -1.08, 0.55);
        assertWheel("jeep_open", "wheel_rear_right", -1.69, -1.08, 0.55);
        assertWheel("truck_fmtv", "wheel_front_left", -0.50, 1.37, 0.66);
        assertWheel("truck_fmtv", "wheel_middle_left", -6.00, 1.37, 0.66);
        assertWheel("truck_fmtv", "wheel_rear_left", -7.82, 1.37, 0.66);
        assertWheel("truck_fmtv", "wheel_front_right", -0.50, -1.37, 0.66);
        assertWheel("truck_fmtv", "wheel_middle_right", -6.00, -1.37, 0.66);
        assertWheel("truck_fmtv", "wheel_rear_right", -7.82, -1.37, 0.66);
    }

    private static void assertWheel(
            String file, String wheel, double forward, double left, double up) throws IOException {
        boolean truck = file.startsWith("truck");
        Drawing drawing = new Drawing(truck ? VehicleKind.TRUCK : VehicleKind.JEEP, file);
        drawing.draw(frame(TRUCK_ALL));

        assertPlace(forward, left, up, drawing.place(wheel, 0, 0, 0));
    }

    /** At yaw 0 the nose points to +z, and the left side is +x. */
    private static void assertPlace(double forward, double left, double up, Vector3f place) {
        assertEquals(forward, place.z, CLOSE, "forward");
        assertEquals(left, place.x, CLOSE, "left");
        assertEquals(up, place.y, CLOSE, "up");
    }

    @Test
    void theSpareWheelAlwaysShows() throws IOException {
        Set<String> chassis =
                new Drawing(VehicleKind.TRUCK, "truck_fmtv").draw(frame(BODY | TRUCK_DECK));
        assertTrue(chassis.contains("spare_wheel"));

        // The spare wheel of the Jeep is a piece of its body.
        for (String file : List.of("jeep_roll_bar", "jeep_soft_top", "jeep_open")) {
            assertTrue(new Drawing(VehicleKind.JEEP, file).draw(frame(BODY)).contains("body"));
        }
    }

    @Test
    void theSeatsShowWithTheSeatsPart() throws IOException {
        Set<String> seats = Set.of("seats", "backrest_driver");

        Drawing jeep = new Drawing(VehicleKind.JEEP, "jeep_soft_top");
        assertShown(false, seats, jeep.draw(frame(BODY | JEEP_WHEELS)));
        assertShown(true, seats, jeep.draw(frame(BODY | JEEP_WHEELS | JEEP_SEATS)));

        Drawing truck = new Drawing(VehicleKind.TRUCK, "truck_fmtv");
        assertShown(false, seats, truck.draw(frame(BODY | TRUCK_CAB)));
        assertShown(true, seats, truck.draw(frame(BODY | TRUCK_CAB | TRUCK_SEATS)));
    }

    private static void assertShown(boolean shown, Set<String> bones, Set<String> drawn) {
        for (String bone : bones) {
            assertEquals(shown, drawn.contains(bone), bone);
        }
    }

    @Test
    void theCabHidesWithItsDoorsWipersAndSteeringAndTheDeckWithItsPart() throws IOException {
        Drawing truck = new Drawing(VehicleKind.TRUCK, "truck_fmtv");

        assertEquals(Set.of("body", "spare_wheel"), truck.draw(frame(BODY)));
        assertEquals(Set.of("body", "spare_wheel", "deck"), truck.draw(frame(BODY | TRUCK_DECK)));

        Set<String> withCab = new TreeSet<>(CAB);
        withCab.add("body");
        withCab.add("spare_wheel");
        assertEquals(withCab, truck.draw(frame(BODY | TRUCK_CAB)));
    }

    @Test
    void theBodyIsDrawnLowerWithNoWheel() throws IOException {
        // The lowest corner of the body: on the ground with no wheel, then at driving height.
        for (String file : List.of("jeep_roll_bar", "jeep_soft_top", "jeep_open")) {
            assertEquals(0.0, lowestCorner(VehicleKind.JEEP, file, BODY), CLOSE, file);
            assertEquals(0.5, lowestCorner(VehicleKind.JEEP, file, BODY | 1 << 4), CLOSE, file);
        }
        int cabAndDeck = BODY | TRUCK_CAB | TRUCK_DECK;
        assertEquals(0.0, lowestCorner(VehicleKind.TRUCK, "truck_fmtv", BODY), CLOSE);
        assertEquals(0.0, lowestCorner(VehicleKind.TRUCK, "truck_fmtv", cabAndDeck), CLOSE);
        assertEquals(0.25, lowestCorner(VehicleKind.TRUCK, "truck_fmtv", BODY | 1 << 2), CLOSE);
    }

    private static double lowestCorner(VehicleKind kind, String file, int parts)
            throws IOException {
        Drawing drawing = new Drawing(kind, file);
        drawing.draw(frame(parts));

        double lowest = Double.POSITIVE_INFINITY;
        PoseStack turned = new PoseStack();
        for (var cube : ((CuboidGeoBone) drawing.exported("body")).cubes) {
            turned.pushPose();
            cube.translateToPivotPoint(turned);
            cube.rotate(turned);
            cube.translateAwayFromPivotPoint(turned);
            for (var quad : cube.quads()) {
                for (int i = 0; quad != null && i < quad.vertices().length; i++) {
                    var corner = quad.vertices()[i];
                    Vector3f inModel =
                            turned.last()
                                    .pose()
                                    .transformPosition(
                                            corner.posX(),
                                            corner.posY(),
                                            corner.posZ(),
                                            new Vector3f());
                    drawing.pose("body").transformPosition(inModel);
                    lowest = Math.min(lowest, inModel.y);
                }
            }
            turned.popPose();
        }
        return lowest;
    }

    @Test
    void oneBlockOfTravelTurnsAJeepWheelByItsRadius() throws IOException {
        WheelSpin wheels = new WheelSpin();
        CarState car = new CarState();
        car.wheelTravel = 300.0;
        car.rearWheelTravel = 280.0;
        wheels.follow(car, VehicleSpec.JEEP);
        assertEquals(0.0F, wheels.front(1.0F), "a car that the player has just taken over");
        car.wheelTravel += 1.0;
        car.rearWheelTravel += 0.5;
        wheels.follow(car, VehicleSpec.JEEP);

        // 1 block / 0.55 block
        assertEquals(1.818F, wheels.front(1.0F), 0.001F);
        assertEquals(0.909F, wheels.front(0.5F), 0.001F);
        assertEquals(0.909F, wheels.rear(1.0F), 0.001F);

        // The top of the front wheel goes forward and down, that of the rear wheel half as far.
        Drawing jeep = new Drawing(VehicleKind.JEEP, "jeep_roll_bar");
        EntityRenderState frame = frame(BODY | JEEP_WHEELS);
        frame.addGeckolibData(VehicleRenderKeys.WHEEL_SPIN, 1.818F);
        frame.addGeckolibData(VehicleRenderKeys.REAR_WHEEL_SPIN, 0.909F);
        jeep.draw(frame);
        double top = 0.55 / 1.4;
        assertPlace(1.69 + 0.533, 1.08, 0.55 - 0.135, jeep.place("wheel_front_left", 0, top, 0));
        assertPlace(1.69 + 0.533, -1.08, 0.55 - 0.135, jeep.place("wheel_front_right", 0, top, 0));
        assertPlace(-1.69 + 0.434, 1.08, 0.55 + 0.338, jeep.place("wheel_rear_left", 0, top, 0));
        assertPlace(-1.69 + 0.434, -1.08, 0.55 + 0.338, jeep.place("wheel_rear_right", 0, top, 0));
    }

    @Test
    void aHardBrakeHoldsTheWheelsOfTheDriversOwnCar() {
        WheelSpin wheels = new WheelSpin();
        CarState car = new CarState();
        wheels.follow(car, VehicleSpec.JEEP);
        car.hardBrake = true;
        car.wheelTravel = 1.1;
        car.rearWheelTravel = 1.1;
        wheels.follow(car, VehicleSpec.JEEP);
        assertEquals(0.0F, wheels.front(1.0F));
        assertEquals(0.0F, wheels.rear(1.0F));

        car.hardBrake = false;
        car.wheelTravel = 1.65;
        car.rearWheelTravel = 1.65;
        wheels.follow(car, VehicleSpec.JEEP);
        assertEquals(1.0F, wheels.front(1.0F), 0.001F, "only the way after the brake");
        assertEquals(1.0F, wheels.rear(1.0F), 0.001F);
    }

    @Test
    void onlyTheFrontWheelsSteerAndTheySteerAtRest() throws IOException {
        WheelSpin wheels = new WheelSpin();
        VehicleHandling.Steering steering = VehicleHandling.JEEP_START.steering();
        wheels.watch(CarModel.STEER_LEFT, 0.0, steering, VehicleSpec.JEEP);
        assertEquals(0.25F, wheels.lock(1.0F), 0.001F, "four ticks to full lock");
        assertEquals(0.125F, wheels.lock(0.5F), 0.001F, "half a tick");
        for (int tick = 0; tick < 5; tick++) {
            wheels.watch(CarModel.STEER_LEFT, 0.0, steering, VehicleSpec.JEEP);
        }
        assertEquals(1.0F, wheels.lock(1.0F), 0.001F);
        assertEquals(0.593F, wheels.steer(1.0F), 0.001F, "34 degrees at rest");
        wheels.watch(CarModel.STEER_LEFT, 1.4, steering, VehicleSpec.JEEP);
        assertEquals(0.086F, wheels.steer(1.0F), 0.001F, "4.9 degrees at 28 blocks per second");
        wheels.watch(CarModel.STEER_RIGHT, 0.0, steering, VehicleSpec.JEEP);
        assertEquals(0.75F, wheels.lock(1.0F), 0.001F, "back toward the right");
        assertEquals(0.0F, wheels.front(0.0F) - 1.4F / 0.55F, 0.001F, "steering rolls no wheel");

        Drawing truck = new Drawing(VehicleKind.TRUCK, "truck_fmtv");
        EntityRenderState frame = frame(TRUCK_ALL);
        frame.addGeckolibData(VehicleRenderKeys.STEER, 0.593F);
        truck.draw(frame);
        // The foremost point of a wheel, half a block ahead of its middle: 34 degrees to the left.
        assertPlace(-0.50 + 0.415, 1.37 + 0.280, 0.66, truck.place("wheel_front_left", 0, 0, -0.5));
        assertPlace(
                -0.50 + 0.415, -1.37 + 0.280, 0.66, truck.place("wheel_front_right", 0, 0, -0.5));
        assertPlace(-6.00 + 0.5, 1.37, 0.66, truck.place("wheel_middle_left", 0, 0, -0.5));
        assertPlace(-6.00 + 0.5, -1.37, 0.66, truck.place("wheel_middle_right", 0, 0, -0.5));
        assertPlace(-7.82 + 0.5, 1.37, 0.66, truck.place("wheel_rear_left", 0, 0, -0.5));
        assertPlace(-7.82 + 0.5, -1.37, 0.66, truck.place("wheel_rear_right", 0, 0, -0.5));
    }

    @Test
    void theSteeringWheelTurnsTwoHundredDegreesAtFullLock() throws IOException {
        for (String file : List.of("jeep_roll_bar", "jeep_soft_top", "jeep_open", "truck_fmtv")) {
            VehicleKind kind = file.startsWith("truck") ? VehicleKind.TRUCK : VehicleKind.JEEP;
            // A point above the hub, seen by the driver: first it goes to the left, then on around.
            assertRim(kind, file, 0.25F, 0.766, 0.643);
            assertRim(kind, file, 1.0F, -0.342, -0.940);
            assertRim(kind, file, -0.25F, -0.766, 0.643);
        }
    }

    private static void assertRim(VehicleKind kind, String file, float lock, double left, double up)
            throws IOException {
        Drawing drawing = new Drawing(kind, file);
        EntityRenderState frame = frame(TRUCK_ALL);
        frame.addGeckolibData(VehicleRenderKeys.LOCK, lock);
        drawing.draw(frame);

        Vector3f middle = drawing.place("steering_wheel", 0, 0, 0);
        Vector3f top = drawing.place("steering_wheel", 0, 1.0 / kind.spec().scale(), 0);
        assertPlace(0.0, left, up, top.sub(middle));
        assertTrue(middle.x > 0.4F, "the driver sits on the left");
        assertEquals(left > 0, top.x > 0, file);
    }

    @Test
    void anotherPlayersCarSpinsItsRearWheelsInABurnoutAndLocksThemWithTheHandbrake() {
        VehicleHandling.Steering steering = VehicleHandling.JEEP_START.steering();
        WheelSpin wheels = new WheelSpin();
        wheels.watch(0, 0.55, steering, VehicleSpec.JEEP);
        assertAngles(1.0F, 1.0F, wheels);
        wheels.watch(CarModel.BURNOUT, 0.0, steering, VehicleSpec.JEEP);
        assertAngles(1.0F, 2.818F, wheels);
        wheels.watch(CarModel.WHEELS_LOCKED, 0.55, steering, VehicleSpec.JEEP);
        assertAngles(2.0F, 2.818F, wheels);
        wheels.watch(CarModel.HARD_BRAKE, 0.55, steering, VehicleSpec.JEEP);
        assertAngles(2.0F, 2.818F, wheels);
        wheels.watch(CarModel.REVERSE, -0.55, steering, VehicleSpec.JEEP);
        assertAngles(1.0F, 1.818F, wheels);
    }

    private static void assertAngles(float front, float rear, WheelSpin wheels) {
        assertEquals(front, wheels.front(1.0F), 0.001F, "front");
        assertEquals(rear, wheels.rear(1.0F), 0.001F, "rear");
    }

    @Test
    void theWayOfAnotherPlayersCarCountsAlongItsNoseWhereverItLooks()
            throws ReflectiveOperationException {
        assertEquals(1.4, wayForward(0.0, 1.4, 0.0F), 0.001, "yaw 0 looks to +z");
        assertEquals(1.4, wayForward(-1.4, 0.0, 90.0F), 0.001, "yaw 90 looks to -x");
        assertEquals(-1.4, wayForward(1.4, 0.0, 90.0F), 0.001, "in reverse");
        assertEquals(0.0, wayForward(0.0, 1.4, 90.0F), 0.001, "to the side");
        assertEquals(1.4, wayForward(-0.7, 1.212, 30.0F), 0.001);
        assertEquals(-1.4, wayForward(0.7, -1.212, 30.0F), 0.001, "in reverse");
        assertEquals(0.0, wayForward(1.212, 0.7, 30.0F), 0.001, "to the side");
    }

    private static double wayForward(double x, double z, float yaw)
            throws ReflectiveOperationException {
        VehicleEntity vehicle = vehicleAt(new Vec3(100.0 + x, 64.0, -30.0 + z));
        vehicle.xo = 100.0;
        vehicle.zo = -30.0;
        vehicle.setYRot(yaw);
        return WheelSpin.wayForward(vehicle);
    }

    /**
     * Returns a vehicle that knows only its place. It is made with no constructor call, because the
     * mod's entity types are not registered in a unit test.
     */
    private static VehicleEntity vehicleAt(Vec3 place) throws ReflectiveOperationException {
        // By name, because javac warns on a direct use of Unsafe.
        Class<?> unsafeType = Class.forName("sun.misc.Unsafe");
        Field unsafe = unsafeType.getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        var vehicle =
                (VehicleEntity)
                        unsafeType
                                .getMethod("allocateInstance", Class.class)
                                .invoke(unsafe.get(null), VehicleEntity.class);
        Field position = Entity.class.getDeclaredField("position");
        position.setAccessible(true);
        position.set(vehicle, place);
        return vehicle;
    }

    @Test
    void theCullingBoxOfATruckHoldsItsTailAtEveryYawAndItsCabRoofAtThirtySevenDegreesOfPitch() {
        AABB box = VehicleBones.cullingBox(VehicleSpec.TRUCK, 1, 100.0, 64.0, -30.0);
        AABB jeep = VehicleBones.cullingBox(VehicleSpec.JEEP, 2, 100.0, 64.0, -30.0);
        for (int yaw = 0; yaw < 360; yaw += 5) {
            for (int side = -1; side <= 1; side += 2) {
                // The tail on level ground, and 7 blocks lower when the nose climbs 37 degrees.
                assertHolds(box, yaw, -10.04, 1.99 * side, 0.0);
                assertHolds(box, yaw, -8.0, 1.99 * side, -7.0);
                // The roof of the cab when a jump lifts the nose, and the deck when it sinks.
                assertHolds(box, yaw, 1.5, 1.8 * side, 6.6);
                assertHolds(box, yaw, -8.0, 1.6 * side, 6.0);
                assertHolds(jeep, yaw, -3.09, 1.48 * side, 0.0);
                assertHolds(jeep, yaw, -2.4, 1.48 * side, -3.5);
            }
        }
        assertTrue(CullingMemory.fits(box.getXsize(), box.getYsize()), "small enough for Sodium");
    }

    private static void assertHolds(AABB box, float yaw, double forward, double left, double up) {
        double x = 100.0 + VehicleSpec.offsetX(forward, left, yaw);
        double z = -30.0 + VehicleSpec.offsetZ(forward, left, yaw);
        assertTrue(box.contains(x, 64.0 + up, z), () -> yaw + " degrees, " + forward + ", " + up);
    }

    @Test
    void aBodyDyeAndAStripeDyeAreTwoPassesInTheirOwnColours() throws IOException {
        Drawing jeep = new Drawing(VehicleKind.JEEP, "jeep_open");
        EntityRenderState frame = frame(BODY | JEEP_WHEELS | JEEP_SEATS);
        frame.addGeckolibData(VehicleRenderKeys.VARIATION, 3);
        VehicleDyeLayer layer = new VehicleDyeLayer(jeep.renderer, VehicleKind.JEEP);
        String folder = "textures/entity/vehicle/";
        var blue =
                new Pass(
                        RenderTypes.entityCutout(
                                Constants.modLoc(folder + "jeep_open_dye_body.png")),
                        0xFF3C44AA);
        var yellow =
                new Pass(
                        RenderTypes.entityCutout(
                                Constants.modLoc(folder + "jeep_open_dye_stripes.png")),
                        0xFFFED83D);

        assertEquals(List.of(), jeep.passes(layer, frame));
        frame.addGeckolibData(VehicleRenderKeys.DYE, new MachineDye(DyeColor.BLUE, null));
        assertEquals(List.of(blue), jeep.passes(layer, frame));
        frame.addGeckolibData(
                VehicleRenderKeys.DYE, new MachineDye(DyeColor.BLUE, DyeColor.YELLOW));
        assertEquals(List.of(blue, yellow), jeep.passes(layer, frame));
    }

    @Test
    void aTruckHasNoStripesToDye() throws IOException {
        Drawing truck = new Drawing(VehicleKind.TRUCK, "truck_fmtv");
        EntityRenderState frame = frame(TRUCK_ALL);
        frame.addGeckolibData(VehicleRenderKeys.DYE, new MachineDye(DyeColor.RED, DyeColor.LIME));

        var red =
                new Pass(
                        RenderTypes.entityCutout(
                                Constants.modLoc(
                                        "textures/entity/vehicle/truck_fmtv_dye_body.png")),
                        0xFFB02E26);
        assertEquals(
                List.of(red),
                truck.passes(new VehicleDyeLayer(truck.renderer, VehicleKind.TRUCK), frame));
    }

    @Test
    void eachVariationHasItsOwnModelAndTexture() {
        VehicleGeoModel jeep = new VehicleGeoModel(VehicleKind.JEEP);
        List<String> names = List.of("jeep_roll_bar", "jeep_soft_top", "jeep_open");
        for (int variation = 1; variation <= 3; variation++) {
            EntityRenderState frame = frame(BODY);
            frame.addGeckolibData(VehicleRenderKeys.VARIATION, variation);
            String name = "entity/vehicle/" + names.get(variation - 1);
            assertEquals(Constants.modLoc(name), jeep.getModelResource(frame));
            assertEquals(
                    Constants.modLoc("textures/" + name + ".png"), jeep.getTextureResource(frame));
        }
        assertEquals(
                Constants.modLoc("entity/vehicle/truck_fmtv"),
                new VehicleGeoModel(VehicleKind.TRUCK).getModelResource(frame(BODY)));
    }

    @Test
    void everyTextureAndDyeMaskThatTheRendererNamesIsAFile() {
        List<Identifier> files = new ArrayList<>();
        for (String ending : List.of("", "_dye_body", "_dye_stripes")) {
            files.addAll(VehicleGeoModel.textures(VehicleKind.JEEP, ending));
        }
        files.addAll(VehicleGeoModel.textures(VehicleKind.TRUCK, ""));
        files.addAll(VehicleGeoModel.textures(VehicleKind.TRUCK, "_dye_body"));

        assertEquals(11, files.size());
        for (Identifier file : files) {
            String path = "/assets/projectnublar/" + file.getPath();
            assertNotNull(VehicleBonesTest.class.getResource(path), path);
        }
    }

    /**
     * Returns what the renderer reads for one frame of a vehicle that stands still.
     *
     * @param parts the parts that are on, one bit per part
     */
    static EntityRenderState frame(int parts) {
        EntityRenderState frame = new Frame();
        frame.addGeckolibData(VehicleRenderKeys.PARTS, parts);
        frame.addGeckolibData(VehicleRenderKeys.VARIATION, 1);
        frame.addGeckolibData(VehicleRenderKeys.DYE, MachineDye.NONE);
        frame.addGeckolibData(VehicleRenderKeys.GHOST_PART, GhostPart.NONE);
        frame.addGeckolibData(VehicleRenderKeys.WHEEL_SPIN, 0.0F);
        frame.addGeckolibData(VehicleRenderKeys.REAR_WHEEL_SPIN, 0.0F);
        frame.addGeckolibData(VehicleRenderKeys.STEER, 0.0F);
        frame.addGeckolibData(VehicleRenderKeys.LOCK, 0.0F);
        return frame;
    }

    /** The game supplies this map through a mixin. Common tests have no mixins. */
    private static final class Frame extends EntityRenderState {
        private final Map<DataTicket<?>, Object> data = new HashMap<>();

        @Override
        public Map<DataTicket<?>, Object> getDataMap() {
            return data;
        }
    }

    /** One pass that a layer draws. */
    record Pass(RenderType type, int colour) {}

    /** An exported model whose bones note where the passes of GeckoLib draw them. */
    static final class Drawing {
        final VehicleKind kind;
        final Renderer renderer;
        private final BakedGeoModel exported;
        private final BakedGeoModel noting;
        private final Map<String, Matrix4f> drawn = new HashMap<>();
        private int colour;

        Drawing(VehicleKind kind, String file) throws IOException {
            this.kind = kind;
            renderer = new Renderer(kind);
            exported = bake(file);
            GeoBone[] roots = exported.topLevelBones();
            GeoBone[] copies = new GeoBone[roots.length];
            for (int i = 0; i < roots.length; i++) {
                copies[i] = new NotingBone(null, roots[i]);
            }
            noting = new BakedGeoModel(copies, Map.of(), exported.properties());
        }

        /** Draws the main pass and returns the names of the bones that show. */
        Set<String> draw(EntityRenderState frame) {
            drawn.clear();
            var pass = pass(frame);
            pass.renderPosed(() -> pass.model().render(pass, null, 0, 0, -1));
            return new TreeSet<>(drawn.keySet());
        }

        /** Draws one pass of a layer and returns the names of the bones that show in it. */
        Set<String> drawLayer(
                GeoRenderLayer<VehicleEntity, Void, EntityRenderState> layer,
                EntityRenderState frame) {
            passes(layer, frame);
            return new TreeSet<>(drawn.keySet());
        }

        /** Draws a layer as the game does, after all is submitted, and returns its passes. */
        List<Pass> passes(
                GeoRenderLayer<VehicleEntity, Void, EntityRenderState> layer,
                EntityRenderState frame) {
            drawn.clear();
            SubmitNodeStorage tasks = new SubmitNodeStorage();
            layer.submitRenderTask(pass(frame), tasks);

            List<Pass> passes = new ArrayList<>();
            tasks.drainPhases(phase ->
                    phase.sortInto((submit, _) -> {
                        var draw = (CustomFeatureRenderer.Submit) submit;
                        draw.customGeometryRenderer().render(draw.pose(), null);
                        passes.add(new Pass(draw.renderType(), colour));
                    }));
            return List.copyOf(passes);
        }

        /** Makes the main pass and poses it, in the order of GeckoLib's performRenderPass. */
        private RenderPassInfo<EntityRenderState> pass(EntityRenderState frame) {
            var pass =
                    new RenderPassInfo<EntityRenderState>(
                            renderer, frame, new PoseStack(), noting, null, true) {};
            pass.addBoneUpdater(renderer::adjustModelBonesForRender);
            renderer.adjustRenderPose(pass);
            return pass;
        }

        /**
         * Returns where a point of a bone was drawn: x to the left of the vehicle's place, y up, z
         * ahead of it.
         *
         * @param x blocks of the model file from the pivot of the bone, to the right
         * @param y blocks of the model file above the pivot
         * @param z blocks of the model file behind the pivot
         */
        Vector3f place(String bone, double x, double y, double z) {
            GeoBone real = exported(bone);
            return pose(bone)
                    .transformPosition(
                            (float) (real.pivotX() * PIXEL + x),
                            (float) (real.pivotY() * PIXEL + y),
                            (float) (real.pivotZ() * PIXEL + z),
                            new Vector3f());
        }

        Matrix4f pose(String bone) {
            Matrix4f pose = drawn.get(bone);
            assertNotNull(pose, bone + " is not drawn");
            return pose;
        }

        GeoBone exported(String bone) {
            return exported.getBone(bone).orElseThrow(() -> new AssertionError(bone));
        }

        /** A bone of the exported model, which notes its place in the frame when it draws. */
        private final class NotingBone extends GeoBone {
            NotingBone(@Nullable GeoBone parent, GeoBone real) {
                super(
                        parent,
                        real.name(),
                        new GeoBone[real.children().length],
                        new GeoLocator[0],
                        real.pivotX(),
                        real.pivotY(),
                        real.pivotZ(),
                        real.baseRotX(),
                        real.baseRotY(),
                        real.baseRotZ());
                for (int i = 0; i < children.length; i++) {
                    children[i] = new NotingBone(this, real.children()[i]);
                }
            }

            /** The same test as in GeckoLib's own bone. */
            @Override
            public <R extends GeoRenderState> void render(
                    RenderPassInfo<R> pass,
                    PoseStack poses,
                    VertexConsumer buffer,
                    int packedLight,
                    int packedOverlay,
                    int renderColor) {
                if (frameSnapshot == null || !frameSnapshot.isHidden()) {
                    drawn.put(name(), new Matrix4f(poses.last().pose()));
                    colour = renderColor;
                }
            }
        }
    }

    private static BakedGeoModel bake(String file) throws IOException {
        String path = "/assets/projectnublar/geckolib/models/entity/vehicle/" + file + ".geo.json";
        try (var stream = VehicleBonesTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            return Geometry.GSON
                    .fromJson(
                            JsonParser.parseReader(
                                    new InputStreamReader(stream, StandardCharsets.UTF_8)),
                            Geometry.class)
                    .bake(Constants.modLoc("entity/vehicle/" + file));
        }
    }

    /**
     * Stands in for {@link VehicleRenderer}, for a vehicle at yaw 0. GeckoLib's entity renderer
     * does not load in a common test: it overrides a method that is final until a loader opens it.
     */
    static final class Renderer implements GeoRenderer<VehicleEntity, Void, EntityRenderState> {
        private final VehicleGeoModel files;
        private final VehicleBones bones;
        private final float scale;

        Renderer(VehicleKind kind) {
            files = new VehicleGeoModel(kind);
            bones = VehicleBones.of(kind);
            scale = (float) kind.spec().scale();
        }

        @Override
        public GeoModel<VehicleEntity> getGeoModel() {
            return files;
        }

        /** The first three steps are those of GeckoLib's entity renderer. */
        @Override
        public void adjustRenderPose(RenderPassInfo<EntityRenderState> pass) {
            pass.poseStack().scale(scale, scale, scale);
            pass.poseStack().mulPose(Axis.YP.rotationDegrees(180.0F));
            pass.poseStack().translate(0.0F, 0.01F, 0.0F);
            bones.place(pass);
        }

        @Override
        public void adjustModelBonesForRender(
                RenderPassInfo<EntityRenderState> pass, BoneSnapshots snapshots) {
            bones.pose(pass, snapshots);
        }

        /** GeckoLib's own method asks for its missing model first, which needs a mod loader. */
        @Override
        public void submitRenderTasks(
                RenderPassInfo<EntityRenderState> pass,
                OrderedSubmitNodeCollector tasks,
                @Nullable RenderType type) {
            int colour = pass.renderColor();
            tasks.submitCustomGeometry(
                    pass.poseStack(),
                    type,
                    (pose, buffer) -> {
                        pass.poseStack().pushPose();
                        pass.poseStack().last().set(pose);
                        pass.renderPosed(() -> pass.model().render(pass, buffer, 0, 0, colour));
                        pass.poseStack().popPose();
                    });
        }

        @Override
        public EntityRenderState createRenderState(VehicleEntity vehicle, @Nullable Void related) {
            return frame(BODY);
        }

        @Override
        public void fireCompileRenderLayersEvent() {}

        @Override
        public void fireCompileRenderStateEvent(
                VehicleEntity vehicle,
                @Nullable Void related,
                EntityRenderState frame,
                float partialTick) {}

        @Override
        public boolean firePreRenderEvent(
                RenderPassInfo<EntityRenderState> pass, SubmitNodeCollector tasks) {
            return true;
        }
    }
}
