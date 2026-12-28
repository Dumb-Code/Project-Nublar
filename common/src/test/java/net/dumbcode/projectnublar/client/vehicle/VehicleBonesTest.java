package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.dinosaur.CullingMemory;
import net.dumbcode.projectnublar.entity.vehicle.GroundKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehiclePaint;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.BodySprings;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;
import net.dumbcode.projectnublar.entity.vehicle.rule.GroundPose;
import net.dumbcode.projectnublar.entity.vehicle.rule.VehicleHandling;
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
    private static final int TRUCK_ALL = 0b1111_1111_1111;
    private static final int LEFT_DOOR = 1 << 10;
    private static final int RIGHT_DOOR = 1 << 11;

    /** Blue is dye 11 and yellow 4, each as its id + 1, in the digits of the two zones. */
    private static final int BLUE_NUMBER = 12 * 17 * 17;

    private static final int YELLOW_SEATS = 5 * 17 * 17 * 17;

    /** The bones that show with the cab. Its doors hang on it too, but each is a part. */
    static final Set<String> CAB =
            Set.of(
                    "cab",
                    "steering_column",
                    "steering_wheel",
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

    /** The mirror of a Jeep is cubes of the door bone, so it comes and goes with the door. */
    @Test
    void aDoorShowsOnlyWithItsOwnPart() throws IOException {
        for (String file : List.of("jeep_roll_bar", "jeep_soft_top", "jeep_open")) {
            Drawing jeep = new Drawing(VehicleKind.JEEP, file);
            assertEquals(Set.of(), doors(jeep.draw(frame(BODY | JEEP_WHEELS | JEEP_SEATS))));
            assertEquals(Set.of("door_left"), doors(jeep.draw(frame(BODY | 1 << 6))));
            assertEquals(Set.of("door_right"), doors(jeep.draw(frame(BODY | 1 << 7))));
        }

        Drawing truck = new Drawing(VehicleKind.TRUCK, "truck_fmtv");
        int withCab = BODY | TRUCK_CAB;
        assertEquals(Set.of("door_left"), doors(truck.draw(frame(withCab | LEFT_DOOR))));
        assertEquals(Set.of("door_right"), doors(truck.draw(frame(withCab | RIGHT_DOOR))));
        assertEquals(Set.of("door_left", "door_right"), doors(truck.draw(frame(TRUCK_ALL))));
    }

    private static Set<String> doors(Set<String> bones) {
        Set<String> doors = new TreeSet<>(bones);
        doors.removeIf(name -> !name.startsWith("door_"));
        return doors;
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
        wheels.watch(CarModel.STEER_LEFT, 0.0, steering, 1.0, VehicleSpec.JEEP);
        assertEquals(0.25F, wheels.lock(1.0F), 0.001F, "four ticks to full lock");
        assertEquals(0.125F, wheels.lock(0.5F), 0.001F, "half a tick");
        for (int tick = 0; tick < 5; tick++) {
            wheels.watch(CarModel.STEER_LEFT, 0.0, steering, 1.0, VehicleSpec.JEEP);
        }
        assertEquals(1.0F, wheels.lock(1.0F), 0.001F);
        assertEquals(0.593F, wheels.steer(1.0F), 0.001F, "34 degrees at rest");
        wheels.watch(CarModel.STEER_LEFT, 1.4, steering, 1.0, VehicleSpec.JEEP);
        assertEquals(0.086F, wheels.steer(1.0F), 0.001F, "4.9 degrees at 28 blocks per second");
        wheels.watch(CarModel.STEER_RIGHT, 0.0, steering, 1.0, VehicleSpec.JEEP);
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
        wheels.watch(0, 0.55, steering, 1.0, VehicleSpec.JEEP);
        assertAngles(1.0F, 1.0F, wheels);
        wheels.watch(CarModel.BURNOUT, 0.0, steering, 1.0, VehicleSpec.JEEP);
        assertAngles(1.0F, 2.818F, wheels);
        wheels.watch(CarModel.WHEELS_LOCKED, 0.55, steering, 1.0, VehicleSpec.JEEP);
        assertAngles(2.0F, 2.818F, wheels);
        wheels.watch(CarModel.HARD_BRAKE, 0.55, steering, 1.0, VehicleSpec.JEEP);
        assertAngles(2.0F, 2.818F, wheels);
        wheels.watch(CarModel.REVERSE, -0.55, steering, 1.0, VehicleSpec.JEEP);
        assertAngles(1.0F, 1.818F, wheels);
    }

    /** The driver holds the steering wheel at full lock at 28 blocks per second. */
    @Test
    void anotherPlayersCarSteersItsFrontWheelsAsItsDriverSeesThemOnEachGround() {
        assertEquals(4.914, degreesAtFullLock(GroundKind.ROAD), 0.001);
        assertEquals(1.231, degreesAtFullLock(GroundKind.ICE), 0.001);
        for (GroundKind ground : GroundKind.values()) {
            degreesAtFullLock(ground);
        }
    }

    /** Returns how far the front wheels turn for another player, who sees what the driver sees. */
    private static double degreesAtFullLock(GroundKind ground) {
        VehicleHandling jeep = VehicleHandling.JEEP_START;
        double grip = ground.on(jeep.ground()).grip();
        CarInput left = new CarInput(true, false, 1, false);
        CarState car = new CarState();
        car.standing = true;
        car.speed = 28.0;
        WheelSpin driver = new WheelSpin();
        WheelSpin other = new WheelSpin();
        for (int tick = 0; tick < 5; tick++) {
            CarModel.step(car, left, jeep, VehicleSpec.JEEP.wheelbase(), 1.0, grip, false);
            driver.follow(car, VehicleSpec.JEEP);
            other.watch(CarModel.STEER_LEFT, 1.4, jeep.steering(), grip, VehicleSpec.JEEP);
            assertEquals(driver.steer(1.0F), other.steer(1.0F), 1.0E-5F, ground + ", " + tick);
        }
        return Math.toDegrees(other.steer(1.0F));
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
        return WheelSpin.wayAlongTheNose(vehicle);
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

    // ---- The body on the ground, in the air and on its springs ----

    /**
     * Two wheels of a Jeep, front right and rear left, stand 0.1 block lower than the others and
     * then roll over a step of that height. The car stays level on the other two all the time.
     */
    @Test
    void aWheelOverAStepRisesAndTheBodyDoesNot() throws IOException {
        BodyMotion motion = new BodyMotion();
        BodyMotion.Tick tick = standing();
        Drawing jeep = new Drawing(VehicleKind.JEEP, "jeep_roll_bar");
        run(motion, tick, 5, pose -> onHeights(VehicleKind.JEEP, pose, 0.1, 0.0, 0.0, 0.1));
        jeep.draw(frame(motion, 1.0F));
        double low = jeep.place("wheel_front_right", 0, 0, 0).y;
        double other = jeep.place("wheel_front_left", 0, 0, 0).y;
        double seat = jeep.place("seats", 0, 0, 0).y;
        assertEquals(0.1, other - low, 0.001);

        tick.way = 0.2;
        run(motion, tick, 5, pose -> onHeights(VehicleKind.JEEP, pose, 0.1, 0.1, 0.1, 0.1));
        jeep.draw(frame(motion, 1.0F));
        assertEquals(low + 0.1, jeep.place("wheel_front_right", 0, 0, 0).y, 0.001);
        assertEquals(low + 0.1, jeep.place("wheel_rear_left", 0, 0, 0).y, 0.001);
        assertEquals(other, jeep.place("wheel_front_left", 0, 0, 0).y, 0.001);
        assertEquals(seat, jeep.place("seats", 0, 0, 0).y, 0.001);
    }

    @Test
    void aWheelHangsStraightDownAlsoOnASlope() throws IOException {
        BodyMotion motion = new BodyMotion();
        double front = 1.685 * Math.sin(Math.toRadians(20.0));
        run(
                motion,
                standing(),
                5,
                pose ->
                        onHeights(
                                VehicleKind.TRUCK, pose, front, -9.0, -front, front, -9.0, -front),
                VehicleKind.TRUCK);
        Drawing truck = new Drawing(VehicleKind.TRUCK, "truck_fmtv");
        truck.draw(frame(motion, 1.0F));

        // The middle axle has no ground. Its wheels hang 0.223 block below the line of the others.
        Vector3f first = truck.place("wheel_front_left", 0, 0, 0);
        Vector3f middle = truck.place("wheel_middle_left", 0, 0, 0);
        Vector3f last = truck.place("wheel_rear_left", 0, 0, 0);
        double share = 5.50 / 7.32;
        assertEquals(first.y + (last.y - first.y) * share - 0.223, middle.y, 0.01);
        assertEquals(first.z + (last.z - first.z) * share, middle.z, 0.01);
    }

    /** The nose up by 20 degrees: the front axle is 1.15 blocks higher than the rear one. */
    @Test
    void theModelTurnsWithTheGroundAboutTheMiddleOfItsAxles() throws IOException {
        BodyMotion climbs = new BodyMotion();
        run(climbs, standing(), 1, pose -> tilted(VehicleKind.JEEP, pose, 20.0, 0.0));
        Drawing jeep = new Drawing(VehicleKind.JEEP, "jeep_roll_bar");
        jeep.draw(frame(climbs, 1.0F));
        // The hub is 0.55 above the ground: 1.69 cos − 0.55 sin ahead, 1.69 sin + 0.55 cos up.
        assertPlace(1.40, 1.08, 1.09, jeep.place("wheel_front_left", 0, 0, 0));
        assertPlace(-1.77, 1.08, -0.06, jeep.place("wheel_rear_left", 0, 0, 0));

        BodyMotion banks = new BodyMotion();
        run(banks, standing(), 1, pose -> tilted(VehicleKind.JEEP, pose, 0.0, 20.0));
        jeep.draw(frame(banks, 1.0F));
        // The right side is up, so both wheels lean to the left.
        assertPlace(
                1.69, 1.08 * 0.94 + 0.55 * 0.342, 0.15, jeep.place("wheel_front_left", 0, 0, 0));
        assertPlace(
                1.69, -1.08 * 0.94 + 0.55 * 0.342, 0.89, jeep.place("wheel_front_right", 0, 0, 0));
    }

    /** Nose up and right side up together: the roll turns the model first, then the pitch. */
    @Test
    void theRollComesBeforeThePitch() throws IOException {
        BodyMotion motion = new BodyMotion();
        BodyMotion.Tick tick = flying(20.0, 20.0);
        run(motion, tick, 40, pose -> {});
        Drawing jeep = new Drawing(VehicleKind.JEEP, "jeep_open");
        jeep.draw(frame(motion, 1.0F));

        // One block to the right of the pivot of the body: up by sin 20 × cos 20, and by sin 20 ×
        // sin 20 to the rear. The other order would leave it at the same place along the car.
        Vector3f right = jeep.place("body", 1.0 / 1.4, 0, 0).sub(jeep.place("body", 0, 0, 0));
        assertPlace(-0.117, -0.940, 0.321, right);
    }

    @Test
    void aParkedCarProbesOnceInTwentyTicks() {
        BodyMotion motion = new BodyMotion();
        BodyMotion.Tick tick = standing();
        int[] probes = {0};
        run(motion, tick, 1, pose -> probes[0]++);
        assertEquals(1, probes[0], "it asks when it comes into view");
        run(motion, tick, 60, pose -> probes[0]++);
        assertEquals(4, probes[0], "three times in sixty ticks");

        tick.way = 0.5;
        run(motion, tick, 10, pose -> probes[0]++);
        assertEquals(14, probes[0], "in each tick while it moves");
    }

    @Test
    void atACliffEdgeTheBodyStaysLevel() throws IOException {
        BodyMotion motion = new BodyMotion();
        BodyMotion.Tick tick = standing();
        tick.way = 0.2;
        double none = Double.NaN;
        run(motion, tick, 5, pose -> onHeights(VehicleKind.JEEP, pose, 0.0, 0.0, 0.0, 0.0));
        run(motion, tick, 20, pose -> onHeights(VehicleKind.JEEP, pose, none, 0.0, none, 0.0));

        Drawing jeep = new Drawing(VehicleKind.JEEP, "jeep_roll_bar");
        jeep.draw(frame(motion, 1.0F));
        assertEquals(0.0, motion.pitchDegrees(), 1.0E-9);
        assertEquals(0.0, motion.rollDegrees(), 1.0E-9);
        assertPlace(1.69, 1.08, 0.55 - 0.17, jeep.place("wheel_front_left", 0, 0, 0));
        assertPlace(-1.69, 1.08, 0.55, jeep.place("wheel_rear_left", 0, 0, 0));
    }

    @Test
    void anotherPlayersCarInTheAirIsDrawnWithItsPitchAndRollAndLevelAgainAfterTheLanding()
            throws IOException {
        BodyMotion motion = new BodyMotion();
        Drawing jeep = new Drawing(VehicleKind.JEEP, "jeep_roll_bar");
        run(motion, standing(), 2, pose -> tilted(VehicleKind.JEEP, pose, 0.0, 0.0));
        BodyMotion.Tick flight = flying(15.0, -10.0);
        flight.pitchComesLate = true;
        // Three ticks until the pitch is here, and then the nose turns softly up to it.
        run(motion, flight, 20, pose -> {});
        assertEquals(15.0, motion.pitchDegrees(), 0.01);
        assertEquals(-10.0, motion.rollDegrees(), 0.01);
        jeep.draw(frame(motion, 1.0F));
        double left = jeep.place("wheel_front_left", 0, 0, 0).y;
        double right = jeep.place("wheel_front_right", 0, 0, 0).y;
        double rear = jeep.place("wheel_rear_left", 0, 0, 0).y;
        assertTrue(left > rear + 0.8, "the nose is up");
        assertTrue(left > right + 0.3, "the left side is up");

        run(motion, standing(), 12, pose -> tilted(VehicleKind.JEEP, pose, 0.0, 0.0));
        jeep.draw(frame(motion, 1.0F));
        assertPlace(1.69, 1.08, 0.55, jeep.place("wheel_front_left", 0, 0, 0));
        assertPlace(-1.69, -1.08, 0.55, jeep.place("wheel_rear_right", 0, 0, 0));
    }

    @Test
    void aCarThatLandsTiltedTurnsOntoItsWheelsByFiveDegreesPerTick() {
        BodyMotion motion = new BodyMotion();
        run(motion, flying(-30.0, 20.0), 30, pose -> {});
        assertEquals(-30.0, motion.pitchDegrees(), 0.01);
        assertEquals(20.0, motion.rollDegrees(), 0.01);

        double[] pitch = {-25.1, -20.2, -15.3, -10.4, -5.5, -0.6};
        double[] roll = {15.1, 10.2, 5.3, 0.4};
        BodyMotion.Tick tick = standing();
        tick.way = 0.5;
        tick.landing = 0.5;
        for (int i = 0; i < pitch.length; i++) {
            run(motion, tick, 1, pose -> tilted(VehicleKind.JEEP, pose, 0.0, 0.0));
            tick.landing = -1.0;
            assertEquals(pitch[i], motion.pitchDegrees(), 0.01, "tick " + i);
            assertEquals(i < roll.length ? roll[i] : 0.0, motion.rollDegrees(), 0.21, "tick " + i);
            assertLowestWheelOnGround(motion);
        }
    }

    /** No wheel goes into the ground and one stands on it. */
    private static void assertLowestWheelOnGround(BodyMotion motion) {
        double lowest = Double.POSITIVE_INFINITY;
        for (int side = -1; side <= 1; side += 2) {
            for (int end = -1; end <= 1; end += 2) {
                Vector3f foot =
                        motion.pose(1.0F)
                                .moveWithGround(1.69 * end, 1.08 * side, 0, new Vector3f());
                lowest = Math.min(lowest, foot.y);
            }
        }
        assertEquals(0.0, lowest, 0.01);
    }

    @Test
    void theEngineShakesTheBodyOfAJeepWithADriverByOneHundredthOfABlockAtIdleAndNotItsWheels()
            throws IOException {
        BodyMotion motion = new BodyMotion();
        BodyMotion.Tick tick = standing();
        tick.engineOn = true;
        run(motion, tick, 3, pose -> tilted(VehicleKind.JEEP, pose, 0.0, 0.0));

        double[] body = movementInASecond(motion, tick, "body", 1.0);
        double[] wheel = movementInASecond(motion, tick, "wheel_front_right", 0.0);
        assertEquals(0.010, body[1], 0.001, "the edge of the body goes up and down");
        assertEquals(0.0, wheel[1], 1.0E-6);
        assertTrue(body[0] > 9.0 * 2.0 - 3.0, "nine times in a second: " + body[0]);
    }

    @Test
    void withNoDriverAndWithBodyMovementOffNothingShakes() throws IOException {
        BodyMotion motion = new BodyMotion();
        BodyMotion.Tick tick = standing();
        run(motion, tick, 3, pose -> tilted(VehicleKind.JEEP, pose, 0.0, 0.0));
        assertEquals(0.0, movementInASecond(motion, tick, "body", 1.0)[1], 1.0E-6);

        tick.engineOn = true;
        tick.speed = 28.0;
        tick.way = 1.4;
        tick.setting = BodySprings.Setting.OFF;
        run(motion, tick, 3, pose -> tilted(VehicleKind.JEEP, pose, 0.0, 0.0));
        assertEquals(0.0, movementInASecond(motion, tick, "body", 1.0)[1], 1.0E-6);
    }

    /**
     * Draws one second in steps of a hundredth, and returns how often a point changes between up
     * and down and how far it moves in height.
     */
    private static double[] movementInASecond(
            BodyMotion motion, BodyMotion.Tick tick, String bone, double right) throws IOException {
        Drawing jeep = new Drawing(VehicleKind.JEEP, "jeep_open");
        double lowest = Double.POSITIVE_INFINITY;
        double highest = Double.NEGATIVE_INFINITY;
        double before = Double.NaN;
        double way = 0.0;
        int turns = 0;
        for (int i = 0; i < 100; i++) {
            if (i % 5 == 0) {
                run(motion, tick, 1, pose -> tilted(VehicleKind.JEEP, pose, 0.0, 0.0));
            }
            jeep.draw(frame(motion, i % 5 / 5.0F));
            double now = jeep.place(bone, right, 0, 0).y;
            lowest = Math.min(lowest, now);
            highest = Math.max(highest, now);
            if ((now - before) * way < 0.0) {
                turns++;
            }
            if (now != before && !Double.isNaN(before)) {
                way = now - before;
            }
            before = now;
        }
        return new double[] {turns, highest - lowest};
    }

    /** In the springs, the wheels stay where they are and all that hangs on the body moves. */
    @Test
    void pullingAwayLiftsTheNoseOfTheBodyAndALeftTurnLeansItToTheRight() throws IOException {
        BodyMotion pullsAway = new BodyMotion();
        BodyMotion.Tick tick = standing();
        run(pullsAway, tick, 1, pose -> tilted(VehicleKind.JEEP, pose, 0.0, 0.0));
        for (int i = 0; i < 6; i++) {
            tick.speed += 1.0;
            run(pullsAway, tick, 1, pose -> tilted(VehicleKind.JEEP, pose, 0.0, 0.0));
        }
        Drawing jeep = new Drawing(VehicleKind.JEEP, "jeep_open");
        jeep.draw(frame(pullsAway, 1.0F));
        double front = jeep.place("body", 0, 0, -1).y;
        double rear = jeep.place("body", 0, 0, 1).y;
        assertTrue(front > rear + 0.10, "nose " + front + ", tail " + rear);
        assertPlace(1.69, 1.08, 0.55, jeep.place("wheel_front_left", 0, 0, 0));

        BodyMotion turnsLeft = new BodyMotion();
        tick = standing();
        tick.speed = 14.0;
        run(turnsLeft, tick, 1, pose -> tilted(VehicleKind.JEEP, pose, 0.0, 0.0));
        for (int i = 0; i < 6; i++) {
            tick.heading += 0.07;
            run(turnsLeft, tick, 1, pose -> tilted(VehicleKind.JEEP, pose, 0.0, 0.0));
        }
        jeep.draw(frame(turnsLeft, 1.0F));
        double left = jeep.place("body", -1, 0, 0).y;
        double right = jeep.place("body", 1, 0, 0).y;
        assertTrue(left > right + 0.10, "left " + left + ", right " + right);
        assertPlace(1.69, 1.08, 0.55, jeep.place("wheel_front_left", 0, 0, 0));
    }

    /**
     * In a drift the body leans by 6 degrees and the tyres stay where they are. They go up into the
     * thin plates of the wings then, but never out on top, where a player would see them.
     */
    @Test
    void atSixDegreesNoTyreComesThroughAWingOfTheJeep() throws IOException {
        for (String file : List.of("jeep_open", "jeep_roll_bar", "jeep_soft_top")) {
            for (int side = -1; side <= 1; side += 2) {
                BodyMotion drifts = new BodyMotion();
                BodyMotion.Tick tick = standing();
                tick.speed = 28.0;
                tick.drifting = true;
                run(drifts, tick, 1, pose -> tilted(VehicleKind.JEEP, pose, 0.0, 0.0));
                for (int i = 0; i < 40; i++) {
                    // A pull of 20 blocks per second squared: all that the tyres hold.
                    tick.heading += side * 20.0 / 28.0 / 20.0;
                    run(drifts, tick, 1, pose -> tilted(VehicleKind.JEEP, pose, 0.0, 0.0));
                }
                assertEquals(6.0, Math.toDegrees(-side * drifts.springs().leanRadians()), 0.05);
                Drawing jeep = new Drawing(VehicleKind.JEEP, file);
                EntityRenderState frame = frame(BODY | JEEP_WHEELS | JEEP_SEATS);
                frame.addGeckolibData(VehicleRenderKeys.BODY_POSE, drifts.drawnPose(1.0F));
                jeep.draw(frame);
                assertNoTyreComesThroughAWing(jeep, file);
            }
        }
    }

    private static void assertNoTyreComesThroughAWing(Drawing jeep, String file) {
        List<Box> wings =
                Box.of(jeep, "body").stream()
                        .filter(box -> box.thickness() < 0.1 && box.up().y > 0.4F)
                        .toList();
        int touched = 0;
        for (String wheel :
                List.of(
                        "wheel_front_left",
                        "wheel_front_right",
                        "wheel_rear_left",
                        "wheel_rear_right")) {
            for (Box tyre : Box.of(jeep, wheel)) {
                for (Box wing : wings) {
                    if (tyre.meets(wing)) {
                        touched++;
                        double above = tyre.most(wing.up()) - wing.most(wing.up());
                        assertTrue(above < 0.0, file + ", " + wheel + ": " + above);
                    }
                }
            }
        }
        assertTrue(touched > 0, "the lean brings the tyres of one side into the wings");
    }

    /**
     * A drawn cube of a model.
     *
     * @param corners its corners, in the frame of {@link Drawing#place}
     * @param sides the ways along its three edges, each one block long
     */
    private record Box(List<Vector3f> corners, List<Vector3f> sides) {
        /** Returns the cubes of a bone where they were drawn. */
        static List<Box> of(Drawing drawing, String bone) {
            List<Box> boxes = new ArrayList<>();
            for (var cube : ((CuboidGeoBone) drawing.exported(bone)).cubes) {
                PoseStack turned = new PoseStack();
                cube.translateToPivotPoint(turned);
                cube.rotate(turned);
                cube.translateAwayFromPivotPoint(turned);
                Matrix4f place = new Matrix4f(drawing.pose(bone)).mul(turned.last().pose());
                List<Vector3f> corners = new ArrayList<>();
                for (var quad : cube.quads()) {
                    for (int i = 0; quad != null && i < quad.vertices().length; i++) {
                        var corner = quad.vertices()[i];
                        corners.add(
                                place.transformPosition(
                                        corner.posX(),
                                        corner.posY(),
                                        corner.posZ(),
                                        new Vector3f()));
                    }
                }
                List<Vector3f> sides =
                        List.of(
                                place.transformDirection(1, 0, 0, new Vector3f()).normalize(),
                                place.transformDirection(0, 1, 0, new Vector3f()).normalize(),
                                place.transformDirection(0, 0, 1, new Vector3f()).normalize());
                boxes.add(new Box(corners, sides));
            }
            return boxes;
        }

        /** Returns how far it reaches along a way. */
        double most(Vector3f way) {
            return corners.stream().mapToDouble(corner -> corner.dot(way)).max().orElseThrow();
        }

        private double size(Vector3f way) {
            return most(way) + most(new Vector3f(way).negate());
        }

        /**
         * Returns the way out of the top of a plate: the one of its own three that goes up most.
         */
        Vector3f up() {
            return Collections.max(sides, Comparator.comparingDouble(side -> side.y));
        }

        /** Returns its size along {@link #up}. */
        double thickness() {
            return size(up());
        }

        /** Returns whether two boxes overlap: no plane goes between them. */
        boolean meets(Box other) {
            List<Vector3f> ways = new ArrayList<>(sides);
            ways.addAll(other.sides);
            for (Vector3f side : sides) {
                for (Vector3f otherSide : other.sides) {
                    Vector3f across = new Vector3f(side).cross(otherSide);
                    if (across.length() > 1.0E-3F) {
                        ways.add(across.normalize());
                    }
                }
            }
            return ways.stream()
                    .allMatch(way -> {
                        Vector3f back = new Vector3f(way).negate();
                        return most(way) + other.most(back) > 1.0E-3
                                && other.most(way) + most(back) > 1.0E-3;
                    });
        }
    }

    @Test
    void theDriversBackrestHidesOnlyWithTheHandsOnTheWheel() throws IOException {
        Drawing truck = new Drawing(VehicleKind.TRUCK, "truck_fmtv");
        EntityRenderState frame = frame(TRUCK_ALL);
        assertTrue(truck.draw(frame).contains("backrest_driver"));
        frame.addGeckolibData(VehicleRenderKeys.WHEEL_MODE, true);
        Set<String> drawn = truck.draw(frame);
        assertFalse(drawn.contains("backrest_driver"));
        assertTrue(drawn.contains("seats"));
    }

    // ---- Helpers of the tests above ----

    /** Returns a tick of a vehicle that stands still on something. */
    static BodyMotion.Tick standing() {
        BodyMotion.Tick tick = new BodyMotion.Tick();
        tick.stands = true;
        tick.landing = -1.0;
        tick.topSpeed = 28.0;
        return tick;
    }

    /** Returns a tick of a vehicle in the air, with the nose and the right side up by an angle. */
    private static BodyMotion.Tick flying(double pitch, double roll) {
        BodyMotion.Tick tick = standing();
        tick.stands = false;
        tick.air = true;
        tick.airPitch = pitch;
        tick.airRoll = roll;
        return tick;
    }

    private static void run(
            BodyMotion motion, BodyMotion.Tick tick, int ticks, Consumer<GroundPose> terrain) {
        run(motion, tick, ticks, terrain, VehicleKind.JEEP);
    }

    private static void run(
            BodyMotion motion,
            BodyMotion.Tick tick,
            int ticks,
            Consumer<GroundPose> terrain,
            VehicleKind kind) {
        for (int i = 0; i < ticks; i++) {
            tick.count++;
            motion.step(kind, tick, terrain);
        }
    }

    /** Sets a vehicle on a plane that tilts it by the two angles and holds its place at 0. */
    static void tilted(VehicleKind kind, GroundPose pose, double pitch, double roll) {
        VehicleSpec spec = kind.spec();
        double front = spec.baseline() / 2.0 * Math.sin(Math.toRadians(pitch));
        double right = spec.track() / 2.0 * Math.sin(Math.toRadians(roll));
        double[] forward = spec.wheelForward();
        double middle = (forward[0] + forward[forward.length / 2 - 1]) / 2.0;
        solve(
                kind,
                pose,
                (along, left) ->
                        front * Math.clamp((along - middle) * 100.0, -1.0, 1.0)
                                - right * Math.signum(left));
    }

    /**
     * Sets a vehicle on one height per wheel.
     *
     * @param heights the ground under each wheel, in the order of the wheels; NaN = none
     */
    static void onHeights(VehicleKind kind, GroundPose pose, double... heights) {
        double[] forward = kind.spec().wheelForward();
        double[] left = kind.spec().wheelLeft();
        solve(
                kind,
                pose,
                (along, aside) -> {
                    int nearest = 0;
                    for (int wheel = 1; wheel < forward.length; wheel++) {
                        double way = Math.hypot(along - forward[wheel], aside - left[wheel]);
                        if (way < Math.hypot(along - forward[nearest], aside - left[nearest])) {
                            nearest = wheel;
                        }
                    }
                    return heights[nearest];
                });
    }

    private static void solve(VehicleKind kind, GroundPose pose, GroundPose.Heights ground) {
        VehicleSpec spec = kind.spec();
        GroundPose.solve(
                pose,
                ground,
                spec.wheelForward(),
                spec.wheelLeft(),
                spec.baseline(),
                spec.track(),
                BodySprings.Setting.STRONG.travel(kind == VehicleKind.TRUCK));
    }

    /** Returns a frame of a finished vehicle whose body moves. */
    private static EntityRenderState frame(BodyMotion motion, float partialTick) {
        EntityRenderState frame = frame(TRUCK_ALL);
        frame.addGeckolibData(VehicleRenderKeys.BODY_POSE, motion.drawnPose(partialTick));
        return frame;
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

    @Test
    void theCullingBoxOfACarWithLightsOnHoldsTheSoftLightAndTheRedShine() {
        Vec3 place = new Vec3(100.0, 64.0, -30.0);
        for (int yaw = 0; yaw < 360; yaw += 15) {
            // Nose up by 26.6 degrees: a climb of 1 in 2. The lamps of a Jeep are 2.38 ahead.
            double climb = Math.toRadians(26.565);
            AABB jeep = VehicleBones.cullingBox(VehicleSpec.JEEP, 1, place, yaw, climb, 1);
            AABB truck = VehicleBones.cullingBox(VehicleSpec.TRUCK, 1, place, yaw, -climb, 1);
            for (int side = -1; side <= 1; side += 2) {
                // The end of the soft light: on the road uphill, and on level ground.
                assertHolds(jeep, yaw, 38.3, 7.9 * side, 19.1);
                assertHolds(jeep, yaw, 38.3, 7.9 * side, 0.0);
                // It fades over 9 blocks of height: a wall uphill and a hollow beside the road.
                assertHolds(jeep, yaw, 38.3, 7.9 * side, 19.1 + 8.9);
                assertHolds(jeep, yaw, 2.4, 7.9 * side, -8.9);
                assertHolds(truck, yaw, 37.3, 7.9 * side, -18.6);
                // The red shine, 6 blocks behind the tail.
                assertHolds(jeep, yaw, -9.0, 2.3 * side, -4.5);
                assertHolds(truck, yaw, -16.0, 3.0 * side, 8.0);
            }
            // With a box over 204,800 cubic blocks Sodium would draw the car behind a hill too.
            // The box is long and narrow: its real volume counts, not its longer side twice.
            double volume = truck.getXsize() * truck.getYsize() * truck.getZsize();
            assertTrue(volume < 204_800.0, () -> "Sodium's limit: " + volume);
        }

        // By day a brake lamp gives the red shine only, and with no lamp the box is that of the
        // model.
        AABB brakes = VehicleBones.cullingBox(VehicleSpec.JEEP, 1, place, 0.0F, 0.0, 2);
        assertHolds(brakes, 0.0F, -9.0, 2.3, 0.0);
        assertTrue(brakes.maxZ < -30.0 + 12.0, "no light ahead: " + brakes);
        AABB dark = VehicleBones.cullingBox(VehicleSpec.JEEP, 1, place, 0.0F, 0.0, 0);
        assertEquals(VehicleBones.cullingBox(VehicleSpec.JEEP, 1, 100.0, 64.0, -30.0), dark);
        AABB backward = VehicleBones.cullingBox(VehicleSpec.JEEP, 1, place, 0.0F, 0.0, 4);
        assertEquals(dark, backward);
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
        int paint = VehiclePaint.with(0, VehiclePaint.Zone.BODY, DyeColor.BLUE);
        frame.addGeckolibData(VehicleRenderKeys.PAINT, paint);
        assertEquals(List.of(blue), jeep.passes(layer, frame));
        paint = VehiclePaint.with(paint, VehiclePaint.Zone.STRIPES, DyeColor.YELLOW);
        frame.addGeckolibData(VehicleRenderKeys.PAINT, paint);
        assertEquals(List.of(blue, yellow), jeep.passes(layer, frame));
    }

    @Test
    void aTruckHasNoStripesToDye() throws IOException {
        Drawing truck = new Drawing(VehicleKind.TRUCK, "truck_fmtv");
        EntityRenderState frame = frame(TRUCK_ALL);
        int paint = VehiclePaint.with(0, VehiclePaint.Zone.BODY, DyeColor.RED);
        paint = VehiclePaint.with(paint, VehiclePaint.Zone.STRIPES, DyeColor.LIME);
        frame.addGeckolibData(VehicleRenderKeys.PAINT, paint);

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
    void aNumberDyeAndASeatDyeAreAPassEachInTheirOwnColour() throws IOException {
        Drawing jeep = new Drawing(VehicleKind.JEEP, "jeep_open");
        EntityRenderState frame = frame(BODY | JEEP_WHEELS | JEEP_SEATS);
        frame.addGeckolibData(VehicleRenderKeys.VARIATION, 3);
        VehicleDyeLayer layer = new VehicleDyeLayer(jeep.renderer, VehicleKind.JEEP);
        String folder = "textures/entity/vehicle/";
        var blueNumber =
                new Pass(
                        RenderTypes.entityCutout(
                                Constants.modLoc(folder + "jeep_open_dye_number.png")),
                        0xFF3C44AA);
        var yellowSeats =
                new Pass(
                        RenderTypes.entityCutout(
                                Constants.modLoc(folder + "jeep_open_dye_seats.png")),
                        0xFFFED83D);

        frame.addGeckolibData(VehicleRenderKeys.PAINT, BLUE_NUMBER);
        assertEquals(List.of(blueNumber), jeep.passes(layer, frame));
        frame.addGeckolibData(VehicleRenderKeys.PAINT, YELLOW_SEATS);
        assertEquals(List.of(yellowSeats), jeep.passes(layer, frame));
        frame.addGeckolibData(VehicleRenderKeys.PAINT, BLUE_NUMBER + YELLOW_SEATS);
        // No pixel is in both masks, so the game draws the two in any order.
        List<Pass> both = jeep.passes(layer, frame);
        assertEquals(2, both.size());
        assertEquals(Set.of(blueNumber, yellowSeats), Set.copyOf(both));

        // The seats are off: their colour stays, but there is nothing to draw it on.
        frame.addGeckolibData(VehicleRenderKeys.PARTS, BODY | JEEP_WHEELS);
        assertEquals(List.of(blueNumber), jeep.passes(layer, frame));
    }

    @Test
    void aTruckTakesASeatDyeAndHasNoNumberToDye() throws IOException {
        Drawing truck = new Drawing(VehicleKind.TRUCK, "truck_fmtv");
        EntityRenderState frame = frame(TRUCK_ALL);
        frame.addGeckolibData(VehicleRenderKeys.PAINT, BLUE_NUMBER + YELLOW_SEATS);

        var yellowSeats =
                new Pass(
                        RenderTypes.entityCutout(
                                Constants.modLoc(
                                        "textures/entity/vehicle/truck_fmtv_dye_seats.png")),
                        0xFFFED83D);
        assertEquals(
                List.of(yellowSeats),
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
        for (VehicleKind kind : VehicleKind.values()) {
            files.addAll(VehicleGeoModel.textures(kind, ""));
            for (VehiclePaint.Zone zone : VehiclePaint.Zone.values()) {
                List<Identifier> masks =
                        VehicleGeoModel.textures(kind, VehicleGeoModel.maskEnding(zone));
                for (int variation = 1; variation <= masks.size(); variation++) {
                    if (VehiclePaint.has(kind, variation, zone)) {
                        files.add(masks.get(variation - 1));
                    }
                }
            }
        }

        // Four textures, and the masks: 6 for two Jeeps, 7 for the soft top, 3 for the truck.
        assertEquals(26, files.size());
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
        frame.addGeckolibData(VehicleRenderKeys.GHOST_PART, GhostPart.NONE);
        frame.addGeckolibData(VehicleRenderKeys.WHEEL_SPIN, 0.0F);
        frame.addGeckolibData(VehicleRenderKeys.REAR_WHEEL_SPIN, 0.0F);
        frame.addGeckolibData(VehicleRenderKeys.STEER, 0.0F);
        frame.addGeckolibData(VehicleRenderKeys.LOCK, 0.0F);
        frame.addGeckolibData(VehicleRenderKeys.BODY_POSE, new BodyMotion().drawnPose(1.0F));
        frame.addGeckolibData(VehicleRenderKeys.WHEEL_MODE, false);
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
        RenderPassInfo<EntityRenderState> pass(EntityRenderState frame) {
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

    static BakedGeoModel bake(String file) throws IOException {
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
