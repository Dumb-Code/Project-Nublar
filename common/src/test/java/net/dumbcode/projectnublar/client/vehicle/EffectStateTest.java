package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.vehicle.GroundKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleParticleOptions.Tread;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.BodySprings;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.network.c2s.VehicleStatePayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What a vehicle leaves behind on its way, and in which moment and at which place it is born. */
class EffectStateTest {
    private static final double CLOSE = 1.0E-3;

    /** 28 blocks per second. */
    private static final double TOP_WAY = 1.4;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    // ---- At top speed ----

    @Test
    void atTopSpeedEachSquareOfAMarkShowsWhenTheDrawnWheelHasLeftIt() {
        Drive drive = new Drive(VehicleKind.JEEP, -90.0F);
        drive.tick.flags = CarModel.HARD_BRAKE | CarModel.BRAKING;
        drive.go(TOP_WAY, 20);
        assertTrue(drive.marks.size() > 4 * 58, "4 wheels, 28 blocks: " + drive.marks.size());
        for (Mark mark : drive.marks) {
            // The car goes to +x. The wheels are 1.69 ahead of its middle and behind it.
            double end = mark.x + 0.4595 / 2.0;
            double middle = mark.tick * TOP_WAY + mark.born * TOP_WAY;
            double wheel = mark.x - middle > 0.0 ? 1.69 : -1.69;
            assertEquals(middle + wheel, end, CLOSE, "born at the wheel");
            assertEquals(1.08, Math.abs(mark.z), CLOSE);
            assertEquals(0.013, mark.y, 1.0E-6);
            assertEquals(-90.0F, mark.yaw, CLOSE);
        }
    }

    @Test
    void aMarkHasNoGapFromTickToTick() {
        Drive drive = new Drive(VehicleKind.JEEP, -90.0F);
        drive.tick.flags = CarModel.DRIFT_LEFT;
        drive.go(TOP_WAY, 20);
        List<Mark> left = drive.marks.stream().filter(mark -> mark.z < 0.0).toList();
        assertEquals(60, left.size(), 1);
        assertEquals(2 * left.size(), drive.marks.size(), "the rear wheels only");
        for (int i = 1; i < left.size(); i++) {
            assertEquals(0.4595, left.get(i).x - left.get(i - 1).x, CLOSE);
            assertEquals(i % 2 == 0 ? 0.0F : 0.5F, left.get(i).print);
        }
    }

    @Test
    void smokeAndSparksAreBornAtTheDrawnWheel() {
        for (VehicleKind kind : VehicleKind.values()) {
            Drive drive = new Drive(kind, -90.0F);
            drive.tick.flags = CarModel.DRIFT_RIGHT | CarModel.CHARGE_SMALL;
            drive.tick.speed = 28.0;
            drive.go(TOP_WAY, 30);
            assertFalse(drive.puffs.isEmpty());
            for (Puff puff : drive.puffs) {
                assertTrue(offTheRearWheels(kind, puff) <= 0.35, puff::toString);
                assertTrue(puff.y >= 0.1 && puff.y <= 0.23, puff::toString);
            }
            assertEquals(30 * 2 * 2, drive.sparks.size(), "2 sparks from the last left and right");
            for (Puff spark : drive.sparks) {
                assertEquals(0.0, offTheRearWheels(kind, spark), CLOSE);
                double axle = spark.x - (spark.tick + spark.born) * TOP_WAY;
                assertEquals(kind == VehicleKind.TRUCK ? -7.82 : -1.69, axle, CLOSE);
                assertEquals(0x66FAFF, spark.argb);
            }
        }
    }

    /** Returns the way in x or z from a birth to the nearest rear wheel as it is drawn then. */
    private static double offTheRearWheels(VehicleKind kind, Puff puff) {
        VehicleSpec spec = kind.spec();
        double nearest = Double.POSITIVE_INFINITY;
        for (int wheel = 0; wheel < spec.wheelCount(); wheel++) {
            if (!spec.steers(wheel)) {
                double wheelX = (puff.tick + puff.born) * TOP_WAY + spec.wheelForward()[wheel];
                double wheelZ = -spec.wheelLeft()[wheel];
                nearest =
                        Math.min(
                                nearest,
                                Math.max(Math.abs(puff.x - wheelX), Math.abs(puff.z - wheelZ)));
            }
        }
        return nearest;
    }

    @Test
    void theSmokeOfADriftGoesToTheOutsideOfTheTurn() {
        // The car looks to +x, so its right is +z. In a left drift the outside is the right side.
        assertTrue(meanSideSpeed(CarModel.DRIFT_LEFT) > 0.02);
        assertTrue(meanSideSpeed(CarModel.DRIFT_RIGHT) < -0.02);
    }

    private static double meanSideSpeed(int flags) {
        Drive drive = new Drive(VehicleKind.JEEP, -90.0F);
        drive.tick.flags = flags;
        drive.go(TOP_WAY, 60);
        assertTrue(drive.puffs.stream().allMatch(puff -> puff.speedX < 0.0), "to the rear");
        assertTrue(drive.puffs.stream().allMatch(puff -> puff.speedY > 0.0), "upward");
        return drive.puffs.stream().mapToDouble(puff -> puff.speedZ).average().orElseThrow();
    }

    @Test
    void linesOfWindAreBornBesideTheDrawnCarAndFlyToItsRear() {
        Drive drive = new Drive(VehicleKind.TRUCK, -90.0F);
        drive.tick.flags = CarModel.SLIPSTREAM;
        drive.go(1.0, 40);
        assertEquals(80, drive.lines.size());
        for (Puff line : drive.lines) {
            assertEquals(2.2, Math.abs(line.z), CLOSE);
            double ahead = line.x - (line.tick + line.born);
            assertTrue(ahead >= -1.0 && ahead <= 2.0, line::toString);
            assertTrue(line.y >= 0.4 && line.y <= 1.5, line::toString);
            assertTrue(line.speedX <= -0.2 && line.speedX >= -0.5, line::toString);
            assertEquals(0.0, line.speedZ, 1.0E-6);
        }

        Drive switchedOff = new Drive(VehicleKind.TRUCK, -90.0F);
        switchedOff.tick.flags = CarModel.SLIPSTREAM;
        switchedOff.tick.windLines = false;
        switchedOff.go(1.0, 10);
        assertTrue(switchedOff.lines.isEmpty());
    }

    /**
     * In a curve the rear wheels of a truck swing far out, and the car is drawn on the straight way
     * between two ticks.
     */
    @Test
    void inACurveSparksFlyFromTheSwingingRearWheels() {
        Drive drive = new Drive(VehicleKind.TRUCK, 0.0F);
        drive.tick.flags = CarModel.DRIFT_LEFT | CarModel.CHARGE_FULL;
        drive.turn = 5.0F;
        drive.go(1.0, 40);
        assertEquals(40 * 2 * 2, drive.sparks.size());
        for (Puff spark : drive.sparks) {
            Vec3 left = drive.wheelAt(spark.tick, spark.born, 1.37);
            Vec3 right = drive.wheelAt(spark.tick, spark.born, -1.37);
            Vec3 place = new Vec3(spark.x, 0.0, spark.z);
            double off = Math.min(place.distanceTo(left), place.distanceTo(right));
            assertEquals(0.0, off, 0.02, spark::toString);
        }
    }

    // ---- No streaks ----

    @Test
    void aTeleportLeavesNothingOnTheWay() {
        Drive drive = new Drive(VehicleKind.JEEP, -90.0F);
        drive.tick.flags = CarModel.DRIFT_LEFT | CarModel.GAS;
        drive.tick.engineOn = true;
        drive.go(TOP_WAY, 5);
        int marks = drive.marks.size();
        int puffs = drive.puffs.size() + drive.exhaust.size();
        drive.go(30.0, 1);
        assertEquals(marks, drive.marks.size());
        assertEquals(puffs, drive.puffs.size() + drive.exhaust.size());

        // A command can also lift it: then it does not go to the side at all.
        drive.tick.oldY = -20.0;
        drive.go(0.0, 1);
        drive.tick.oldY = 0.0;
        assertEquals(puffs, drive.puffs.size() + drive.exhaust.size());

        drive.go(TOP_WAY, 1);
        double begin = drive.marks.get(marks).x;
        assertEquals(5 * TOP_WAY + 30.0 - 1.69 + 0.4595 / 2.0, begin, CLOSE, "at the new place");
    }

    @Test
    void aCarThatStandsLeavesNothingAndABurnoutSmokes() {
        Drive drive = new Drive(VehicleKind.JEEP, -90.0F);
        drive.tick.flags = CarModel.DRIFT_LEFT | CarModel.HARD_BRAKE;
        drive.go(0.0, 20);
        assertTrue(drive.puffs.isEmpty());
        assertTrue(drive.marks.isEmpty());

        drive.tick.flags = CarModel.BURNOUT | CarModel.GAS;
        drive.tick.engineOn = true;
        drive.go(0.0, 20);
        assertEquals(20 * 2 * 3, drive.puffs.size());
        assertTrue(drive.marks.isEmpty());
    }

    @Test
    void aCarInTheAirOrInWaterLeavesNothingOnTheGround() {
        Drive flying = new Drive(VehicleKind.JEEP, -90.0F);
        flying.tick.flags = CarModel.DRIFT_LEFT | CarModel.CHARGE_FULL | CarModel.AIR;
        flying.go(TOP_WAY, 10);
        assertNoTraces(flying);

        Drive hanging = new Drive(VehicleKind.JEEP, -90.0F);
        hanging.floor.height = -2.0;
        hanging.tick.flags = CarModel.HARD_BRAKE | CarModel.DRIFT_LEFT;
        hanging.go(TOP_WAY, 10);
        assertNoTraces(hanging);

        Drive wading = new Drive(VehicleKind.JEEP, -90.0F);
        wading.tick.flags = CarModel.HARD_BRAKE | CarModel.DRIFT_LEFT;
        wading.tick.inWater = true;
        wading.go(TOP_WAY, 10);
        assertNoTraces(wading);
    }

    private static void assertNoTraces(Drive drive) {
        assertTrue(drive.puffs.isEmpty());
        assertTrue(drive.sparks.isEmpty());
        assertTrue(drive.marks.isEmpty());
    }

    @Test
    void theSettingsStopTheSmokeAndTheMarks() {
        Drive drive = new Drive(VehicleKind.JEEP, -90.0F);
        drive.tick.engineOn = true;
        drive.tick.flags = CarModel.DRIFT_LEFT;
        drive.tick.smoke = 0.0;
        drive.tick.marks = false;
        drive.go(TOP_WAY, 20);
        assertTrue(drive.puffs.isEmpty());
        assertTrue(drive.exhaust.isEmpty());
        assertTrue(drive.marks.isEmpty());
    }

    // ---- The ground ----

    @Test
    void onSandThereIsDustAndNoMark() {
        Drive drive = new Drive(VehicleKind.JEEP, -90.0F);
        drive.floor.ground = GroundKind.SAND;
        drive.tick.flags = CarModel.DRIFT_LEFT;
        drive.go(TOP_WAY, 10);
        assertTrue(drive.marks.isEmpty());
        assertEquals(80, drive.puffs.size(), 2, "2 wheels, 14 blocks, 0.35 apart");
        assertEquals(0x9B9B9B, drive.puffs.getFirst().argb & 0xFFFFFF);
    }

    @Test
    void aMarkDoesNotHangOverAnEdge() {
        Drive drive = new Drive(VehicleKind.JEEP, -90.0F);
        drive.floor.edge = 5.0;
        drive.tick.flags = CarModel.HARD_BRAKE;
        drive.go(TOP_WAY, 10);
        assertFalse(drive.marks.isEmpty());
        for (Mark mark : drive.marks) {
            // Below the edge the step hides the end of a square; above it nothing may hang out.
            assertTrue(mark.x < 4.84 || mark.x > 5.0, "x " + mark.x);
            assertEquals(mark.x < 5.0 ? 0.013 : -0.487, mark.y, 1.0E-6);
        }
    }

    // ---- The exhaust and the backfire ----

    @Test
    void anIdleEngineSmokesAndNoneSmokesWithNoDriver() {
        Drive jeep = new Drive(VehicleKind.JEEP, 0.0F);
        jeep.go(0.0, 30);
        assertTrue(jeep.exhaust.isEmpty(), "nobody drives");
        jeep.tick.engineOn = true;
        jeep.go(0.0, 9);
        assertEquals(9, jeep.exhaust.size(), "thick while it starts");
        jeep.go(0.0, 30);
        assertEquals(9 + 10, jeep.exhaust.size(), "one in 3 ticks");
        jeep.tick.engineOn = false;
        jeep.go(0.0, 30);
        assertEquals(9 + 10, jeep.exhaust.size());

        Drive truck = new Drive(VehicleKind.TRUCK, 0.0F);
        truck.tick.engineOn = true;
        truck.go(0.0, 20);
        assertEquals(10, truck.exhaust.size(), "it came into view with its engine on");
        for (Puff puff : truck.exhaust) {
            assertEquals(1.435, puff.x, CLOSE);
            assertEquals(3.575, puff.y, CLOSE);
            assertEquals(-1.41, puff.z, CLOSE);
            assertEquals(0.06, puff.speedX, CLOSE, "to the left");
            assertEquals(0.0, puff.speedY, CLOSE);
        }
    }

    @Test
    void threePuffsOfAFastCarAreBornInOneTick() {
        Drive drive = new Drive(VehicleKind.JEEP, -90.0F);
        drive.tick.engineOn = true;
        drive.tick.flags = CarModel.GAS;
        drive.tick.speed = 20.0;
        drive.go(TOP_WAY, 10);
        assertEquals(27, drive.exhaust.size(), 3);
        assertEquals(0.0, drive.exhaust.get(0).born, CLOSE);
        assertEquals(0.3333, drive.exhaust.get(1).born, CLOSE);
        assertEquals(0.6667, drive.exhaust.get(2).born, CLOSE);
    }

    @Test
    void eachBoostPopsFourTimesWithADarkPuff() {
        Drive drive = new Drive(VehicleKind.TRUCK, 0.0F);
        drive.tick.engineOn = true;
        drive.go(0.0, 12);
        drive.exhaust.clear();
        drive.tick.flags = CarModel.BOOST;
        List<Integer> pops = new ArrayList<>();
        for (int tick = 0; tick < 10; tick++) {
            int before = drive.dark();
            assertEquals(tick < 8 ? tick : -1.0F, drive.go(0.0, 1).backfire(0.0F), "tick " + tick);
            if (drive.dark() > before) {
                pops.add(tick);
            }
        }
        assertEquals(List.of(0, 2, 4, 5), pops);

        // A new boost turns the bit off for one tick.
        drive.tick.flags = 0;
        drive.go(0.0, 1);
        drive.tick.flags = CarModel.BOOST;
        assertEquals(0.5F, drive.go(0.0, 1).backfire(0.5F));
    }

    @Test
    void aCarThatComesIntoViewInABoostDoesNotPop() {
        Drive drive = new Drive(VehicleKind.JEEP, 0.0F);
        drive.tick.engineOn = true;
        drive.tick.flags = CarModel.BOOST;
        assertTrue(drive.go(0.0, 1).backfire(0.0F) < 0.0F);
        assertEquals(0, drive.dark());
    }

    @Test
    void aFlameShowsForOneOrTwoTicksAndPointsOutOfTheExhaust() {
        assertNull(BackfireLayer.Pop.at(-1.0F));
        assertEquals(BackfireLayer.Pop.FIRST, BackfireLayer.Pop.at(0.0F));
        assertEquals(BackfireLayer.Pop.FIRST, BackfireLayer.Pop.at(1.1F));
        assertNull(BackfireLayer.Pop.at(1.5F));
        assertEquals(BackfireLayer.Pop.SECOND, BackfireLayer.Pop.at(2.0F));
        assertNull(BackfireLayer.Pop.at(3.8F));
        assertEquals(BackfireLayer.Pop.THIRD, BackfireLayer.Pop.at(4.5F));
        assertEquals(BackfireLayer.Pop.FOURTH, BackfireLayer.Pop.at(5.0F));
        assertNull(BackfireLayer.Pop.at(6.5F));

        // In the space of the model the left is −x and the rear is +z.
        assertFlame(-1.0, 0.0, 0.0, SmokeRuleTest.TRUCK_WAY);
        assertFlame(0.0, 0.0, 1.0, SmokeRuleTest.JEEP_WAY);
    }

    private static void assertFlame(double x, double y, double z, VehicleSpec.Point way) {
        Vector3f tip =
                BackfireLayer.turnTo(way, new Quaternionf()).transform(new Vector3f(1, 0, 0));
        assertEquals(x, tip.x, CLOSE);
        assertEquals(y, tip.y, CLOSE);
        assertEquals(z, tip.z, CLOSE);
    }

    // ---- The landing ----

    @Test
    void aLandingThrowsARingFromEachWheelAndShakesTheRidersView() {
        Drive drive = new Drive(VehicleKind.JEEP, 0.0F);
        drive.tick.localRider = true;
        drive.tick.landing = VehicleStatePayload.GOOD_LANDING;
        drive.go(0.0, 1);
        assertEquals(4 * 12, drive.puffs.size());
        for (Puff puff : drive.puffs) {
            assertEquals(3.0 / 20.0, Math.hypot(puff.speedX, puff.speedZ), CLOSE);
            assertEquals(1.0, puff.born, "the wheel is down at the end of the tick");
        }
        assertEquals(1, drive.shakes);
        assertTrue(drive.sparks.isEmpty());

        drive.tick.landing = VehicleStatePayload.NO_LANDING;
        drive.go(0.0, 5);
        assertEquals(48, drive.puffs.size(), "once");
        assertEquals(1, drive.shakes);
    }

    @Test
    void aBadLandingAlsoThrowsSparksAndShakesNobodyOutside() {
        Drive drive = new Drive(VehicleKind.TRUCK, 0.0F);
        drive.tick.landing = VehicleStatePayload.BAD_LANDING;
        drive.go(0.0, 1);
        assertEquals(6 * 12, drive.puffs.size());
        assertEquals(45, drive.sparks.size());
        for (Puff spark : drive.sparks) {
            assertEquals(0xFFAC37, spark.argb);
            assertTrue(spark.z >= -7.82 && spark.z <= -0.5, "under the truck");
            assertEquals(0.13, spark.y, CLOSE);
        }
        assertEquals(0, drive.shakes);
    }

    /** The server tells of it before the car of another player is drawn on the ground. */
    @Test
    void theDustOfALandingWaitsForTheDrawnCar() {
        Drive drive = new Drive(VehicleKind.JEEP, 0.0F);
        drive.floor.height = -1.5;
        drive.tick.landing = VehicleStatePayload.GOOD_LANDING;
        drive.go(0.0, 1);
        drive.tick.landing = VehicleStatePayload.NO_LANDING;
        drive.go(0.0, 2);
        assertTrue(drive.puffs.isEmpty());
        drive.floor.height = 0.0;
        drive.go(0.0, 1);
        assertEquals(48, drive.puffs.size());

        drive.floor.height = -1.5;
        drive.tick.landing = VehicleStatePayload.GOOD_LANDING;
        drive.go(0.0, 1);
        drive.tick.landing = VehicleStatePayload.NO_LANDING;
        drive.go(0.0, 11);
        drive.floor.height = 0.0;
        drive.go(0.0, 5);
        assertEquals(48, drive.puffs.size(), "too late for dust");
    }

    @Test
    void eachWheelThrowsItsRingWhenItComesDown() {
        Drive drive = new Drive(VehicleKind.JEEP, -90.0F);
        drive.tick.localRider = true;
        // The car looks to +x. Its front wheels hang over a hole of 1.5 blocks.
        drive.floor.edge = 0.0;
        drive.floor.drop = 1.5;
        drive.tick.landing = VehicleStatePayload.BAD_LANDING;
        drive.go(0.0, 1);
        assertEquals(24, drive.puffs.size());
        assertTrue(drive.puffs.stream().allMatch(puff -> puff.x < 0.0), "the rear wheels");
        drive.tick.landing = VehicleStatePayload.NO_LANDING;
        drive.go(0.0, 3);
        assertEquals(24, drive.puffs.size());
        drive.floor.edge = Double.POSITIVE_INFINITY;
        drive.go(0.0, 3);
        assertEquals(48, drive.puffs.size());
        assertEquals(1, drive.shakes, "one landing");
        assertEquals(45, drive.sparks.size());
    }

    // ---- The blocks under a wheel ----

    @Test
    void theGroundUnderAWheelIsTheHeightAndTheColourOfItsBlock() {
        Columns columns = new Columns();
        columns.put(0, 63, 0, Blocks.STONE.defaultBlockState());
        EffectState.Ground ground = columns.ground();
        assertTrue(ground.find(0.5, 64.0, 0.5));
        assertEquals(64.0, ground.top);
        assertEquals(0x9B9B9B, ground.tint);
        assertTrue(ground.find(0.5, 64.5, 0.5), "the drawn wheel rolls smoothly over a step");
        assertTrue(ground.find(0.5, 63.5, 0.5));
        assertFalse(ground.find(0.5, 64.7, 0.5), "in the air");
        assertFalse(ground.find(1.5, 64.0, 0.5), "no block");
        assertFalse(ground.find(0.5, 63.2, 0.5), "beside a wall");
    }

    @Test
    void aCarpetAndAPlantTakeTheColourOfTheBlockUnderThem() {
        Columns columns = new Columns();
        columns.put(0, 63, 0, Blocks.STONE.defaultBlockState());
        columns.put(0, 64, 0, Blocks.CARPET.pick(DyeColor.RED).defaultBlockState());
        columns.put(1, 63, 0, Blocks.STONE.defaultBlockState());
        columns.put(1, 64, 0, Blocks.SHORT_GRASS.defaultBlockState());
        EffectState.Ground ground = columns.ground();
        assertTrue(ground.find(0.5, 64.0, 0.5));
        assertEquals(64.0625, ground.top, "a mark lies on the carpet");
        assertEquals(0x9B9B9B, ground.tint);
        assertTrue(ground.find(1.5, 64.0, 0.5));
        assertEquals(64.0, ground.top);
        assertEquals(0x9B9B9B, ground.tint);
    }

    @Test
    void onStairsEachHalfHasItsOwnHeight() {
        Columns columns = new Columns();
        columns.put(
                0,
                64,
                0,
                Blocks.STONE_STAIRS
                        .defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST)
                        .setValue(BlockStateProperties.HALF, Half.BOTTOM));
        EffectState.Ground ground = columns.ground();
        assertTrue(ground.find(0.25, 64.7, 0.5));
        assertEquals(64.5, ground.top, "the lower half is in the west");
        assertTrue(ground.find(0.75, 64.7, 0.5));
        assertEquals(65.0, ground.top);
    }

    /** A few blocks in empty air. */
    private static final class Columns implements BlockGetter {
        private final Map<BlockPos, BlockState> blocks = new HashMap<>();

        void put(int x, int y, int z, BlockState block) {
            blocks.put(new BlockPos(x, y, z), block);
        }

        EffectState.Ground ground() {
            EffectState.Ground ground = new EffectState.Ground();
            ground.blocks = this;
            return ground;
        }

        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return blocks.getOrDefault(pos.immutable(), Blocks.AIR.defaultBlockState());
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return Fluids.EMPTY.defaultFluidState();
        }

        @Override
        public int getHeight() {
            return 384;
        }

        @Override
        public int getMinY() {
            return -64;
        }
    }

    // ---- The files ----

    @Test
    void eachParticleHasItsPictures() throws IOException {
        Map<String, Integer> pictures =
                Map.of(
                        "vehicle_smoke", 5,
                        "vehicle_spark", 1,
                        "vehicle_wind_line", 1,
                        "vehicle_tyre_mark", 2);
        for (Map.Entry<String, Integer> particle : pictures.entrySet()) {
            JsonArray names;
            try (InputStream file = resource("particles/" + particle.getKey() + ".json")) {
                names =
                        JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8))
                                .getAsJsonObject()
                                .getAsJsonArray("textures");
            }
            assertEquals(particle.getValue(), names.size(), particle.getKey());
            for (JsonElement name : names) {
                Identifier picture = Identifier.parse(name.getAsString());
                if (picture.getNamespace().equals("projectnublar")) {
                    resource("textures/particle/" + picture.getPath() + ".png").close();
                }
            }
        }
        // The marks count on this order: 0 is the id of the Jeep's tread and 1 that of the truck's.
        assertEquals(0, Tread.JEEP.id());
        assertEquals(1, Tread.TRUCK.id());
        resource("textures/entity/vehicle/backfire.png").close();
    }

    private static InputStream resource(String path) {
        InputStream file =
                EffectStateTest.class.getResourceAsStream("/assets/projectnublar/" + path);
        assertNotNull(file, path);
        return file;
    }

    // ---- A vehicle on its way ----

    /** The birth of a puff, a spark or a line of wind, with the tick in which it was. */
    private record Puff(
            int tick,
            double born,
            double x,
            double y,
            double z,
            double speedX,
            double speedY,
            double speedZ,
            int argb,
            double size) {}

    private record Mark(
            int tick, double born, double x, double y, double z, float yaw, float print) {}

    /** Flat ground at a height, and lower from an edge on. */
    private static final class Floor extends EffectState.Ground {
        private GroundKind ground = GroundKind.ROAD;
        private double height;
        private double edge = Double.POSITIVE_INFINITY;
        private double drop = 0.5;

        @Override
        boolean find(double x, double y, double z) {
            kind = ground;
            tint = 0x9B9B9B;
            top = x > edge ? height - drop : height;
            return Math.abs(top - y) <= 0.6;
        }
    }

    /** Drives a vehicle straight on and notes what it leaves behind. */
    private static final class Drive extends VehicleEffects {
        private final EffectState state = new EffectState();
        private final EffectState.Drive tick = new EffectState.Drive();
        private final BodyMotion body = new BodyMotion();
        private final BodyMotion.Tick bodyTick = VehicleBonesTest.standing();
        private final Floor floor = new Floor();
        private final List<Puff> puffs = new ArrayList<>();
        private final List<Puff> exhaust = new ArrayList<>();
        private final List<Puff> sparks = new ArrayList<>();
        private final List<Puff> lines = new ArrayList<>();
        private final List<Mark> marks = new ArrayList<>();
        private final List<Vec3> places = new ArrayList<>();
        private final List<Float> yaws = new ArrayList<>();
        private int ticks;
        private int shakes;

        /** By how much the vehicle turns in each tick, in degrees of yaw. */
        private float turn;

        Drive(VehicleKind kind, float yaw) {
            boolean truck = kind == VehicleKind.TRUCK;
            tick.kind = kind;
            tick.yaw = yaw;
            tick.oldYaw = yaw;
            tick.topSpeed = 28.0;
            tick.opening = truck ? SmokeRuleTest.TRUCK_OPENING : SmokeRuleTest.JEEP_OPENING;
            tick.direction = truck ? SmokeRuleTest.TRUCK_WAY : SmokeRuleTest.JEEP_WAY;
            bodyTick.setting = BodySprings.Setting.OFF;
        }

        EffectState go(double way, int count) {
            for (int i = 0; i < count; i++) {
                places.add(new Vec3(tick.x, 0.0, tick.z));
                yaws.add(tick.yaw);
                tick.oldX = tick.x;
                tick.oldZ = tick.z;
                tick.oldYaw = tick.yaw;
                tick.yaw += turn;
                tick.x += VehicleSpec.offsetX(way, 0.0, tick.yaw);
                tick.z += VehicleSpec.offsetZ(way, 0.0, tick.yaw);
                bodyTick.count = ticks;
                bodyTick.way = way;
                body.step(
                        tick.kind,
                        bodyTick,
                        pose -> VehicleBonesTest.tilted(tick.kind, pose, 0.0, 0.0));
                tick.gameTime = 100 + ticks;
                state.step(tick, body, floor, this);
                ticks++;
            }
            return state;
        }

        /** Returns where a wheel of the last axle of a truck is drawn at a moment. */
        private Vec3 wheelAt(int tick, double partOfTick, double left) {
            boolean last = tick + 1 == places.size();
            Vec3 from = places.get(tick);
            Vec3 to = last ? new Vec3(this.tick.x, 0.0, this.tick.z) : places.get(tick + 1);
            float yaw = yaws.get(tick) + (float) partOfTick * turn;
            return from.lerp(to, partOfTick)
                    .add(
                            VehicleSpec.offsetX(-7.82, left, yaw),
                            0.0,
                            VehicleSpec.offsetZ(-7.82, left, yaw));
        }

        /** Returns how many dark puffs a backfire has made. */
        int dark() {
            return (int) exhaust.stream().filter(puff -> puff.size == 0.26).count();
        }

        @Override
        double smokeShare(long gameTime) {
            return 1.0;
        }

        private Puff note(Birth birth, int argb, double size) {
            return new Puff(
                    ticks,
                    birth.partOfTick,
                    birth.x,
                    birth.y,
                    birth.z,
                    birth.speedX,
                    birth.speedY,
                    birth.speedZ,
                    argb,
                    size);
        }

        @Override
        void puff(Birth birth, int argb, double size, int lifeTicks) {
            puffs.add(note(birth, argb, size));
        }

        @Override
        void exhaustPuff(
                SmokeRule.Outlet before,
                Birth birth,
                SmokeRule.Outlet now,
                double rise,
                int argb,
                double size,
                int lifeTicks,
                double birthShare) {
            exhaust.add(note(birth, argb, size));
        }

        @Override
        void spark(Birth birth, int rgb, double size, int lifeTicks) {
            sparks.add(note(birth, rgb, size));
        }

        @Override
        void windLine(Birth birth, int argb, double size, int lifeTicks) {
            lines.add(note(birth, argb, size));
        }

        @Override
        void mark(Birth birth, Tread tread, TyreMarkRule.Trail trail, long gameTime) {
            marks.add(
                    new Mark(
                            ticks,
                            birth.partOfTick,
                            birth.x,
                            birth.y,
                            birth.z,
                            trail.yaw(),
                            trail.printStart()));
        }

        @Override
        void shakeView() {
            shakes++;
        }
    }
}
