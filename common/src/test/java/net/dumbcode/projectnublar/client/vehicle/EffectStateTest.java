package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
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
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.vehicle.SmokeRuleTest.TestPuff;
import net.dumbcode.projectnublar.client.vehicle.TestDrive.Mark;
import net.dumbcode.projectnublar.client.vehicle.TestDrive.Puff;
import net.dumbcode.projectnublar.entity.vehicle.GroundKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleParticleOptions.Tread;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.BodySprings;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.network.c2s.VehicleStatePayload;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleLimit;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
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
        TestDrive drive = new TestDrive(VehicleKind.JEEP, -90.0F);
        drive.tick.flags = CarModel.HARD_BRAKE | CarModel.BRAKING;
        drive.go(TOP_WAY, 20);
        assertTrue(drive.marks.size() > 4 * 58, "4 wheels, 28 blocks: " + drive.marks.size());
        for (Mark mark : drive.marks) {
            // The car goes to +x. The wheels are 1.69 ahead of its middle and behind it.
            double end = mark.x() + 0.4595 / 2.0;
            double middle = mark.tick() * TOP_WAY + mark.born() * TOP_WAY;
            double wheel = mark.x() - middle > 0.0 ? 1.69 : -1.69;
            assertEquals(middle + wheel, end, CLOSE, "born at the wheel");
            assertEquals(1.08, Math.abs(mark.z()), CLOSE);
            assertEquals(0.013, mark.y(), 1.0E-6);
            assertEquals(-90.0F, mark.yaw(), CLOSE);
        }
    }

    @Test
    void aMarkHasNoGapFromTickToTick() {
        TestDrive drive = new TestDrive(VehicleKind.JEEP, -90.0F);
        drive.tick.flags = CarModel.DRIFT_LEFT;
        drive.go(TOP_WAY, 20);
        List<Mark> left = drive.marks.stream().filter(mark -> mark.z() < 0.0).toList();
        assertEquals(60, left.size(), 1);
        assertEquals(2 * left.size(), drive.marks.size(), "the rear wheels only");
        for (int i = 1; i < left.size(); i++) {
            assertEquals(0.4595, left.get(i).x() - left.get(i - 1).x(), CLOSE);
            assertEquals(i % 2 == 0 ? 0.0F : 0.5F, left.get(i).print());
        }
    }

    @Test
    void smokeAndSparksAreBornAtTheDrawnWheel() {
        for (VehicleKind kind : VehicleKind.values()) {
            TestDrive drive = new TestDrive(kind, -90.0F);
            drive.tick.flags = CarModel.DRIFT_RIGHT | CarModel.CHARGE_SMALL;
            drive.tick.speed = 28.0;
            drive.go(TOP_WAY, 30);
            assertFalse(drive.puffs.isEmpty());
            for (Puff puff : drive.puffs) {
                assertTrue(offTheRearWheels(kind, puff) <= 0.35, puff::toString);
                assertTrue(puff.y() >= 0.1 && puff.y() <= 0.23, puff::toString);
            }
            assertEquals(30 * 2 * 2, drive.sparks.size(), "2 sparks from the last left and right");
            for (Puff spark : drive.sparks) {
                assertEquals(0.0, offTheRearWheels(kind, spark), CLOSE);
                double axle = spark.x() - (spark.tick() + spark.born()) * TOP_WAY;
                assertEquals(kind == VehicleKind.TRUCK ? -7.82 : -1.69, axle, CLOSE);
                assertEquals(0x66FAFF, spark.argb());
            }
        }
    }

    /** The rear left wheel of the Jeep stands on a step of 0.3 blocks. */
    @Test
    void smokeIsBornAtTheHeightOfItsOwnWheel() {
        TestDrive drive = new TestDrive(VehicleKind.JEEP, -90.0F);
        drive.terrain =
                pose -> VehicleBonesTest.onHeights(VehicleKind.JEEP, pose, 0.0, 0.3, 0.0, 0.0);
        drive.tick.flags = CarModel.DRIFT_LEFT;
        // The drawn car comes up to the step within some ticks.
        drive.go(TOP_WAY, 20);
        drive.puffs.clear();
        drive.go(TOP_WAY, 20);
        assertEquals(160, drive.puffs.size(), 2);
        // It is born 0.1 to 0.23 above the lowest point of the wheel.
        assertEquals(0.465, meanHeight(drive, puff -> puff.z() < 0.0), 0.02);
        assertEquals(0.165, meanHeight(drive, puff -> puff.z() > 0.0), 0.02);
    }

    private static double meanHeight(TestDrive drive, Predicate<Puff> side) {
        return drive.puffs.stream()
                .filter(side)
                .mapToDouble(puff -> puff.y())
                .average()
                .orElseThrow();
    }

    /** Returns the way in x or z from a birth to the nearest rear wheel as it is drawn then. */
    private static double offTheRearWheels(VehicleKind kind, Puff puff) {
        VehicleSpec spec = kind.spec();
        double nearest = Double.POSITIVE_INFINITY;
        for (int wheel = 0; wheel < spec.wheelCount(); wheel++) {
            if (!spec.steers(wheel)) {
                double wheelX = (puff.tick() + puff.born()) * TOP_WAY + spec.wheelForward()[wheel];
                double wheelZ = -spec.wheelLeft()[wheel];
                nearest =
                        Math.min(
                                nearest,
                                Math.max(Math.abs(puff.x() - wheelX), Math.abs(puff.z() - wheelZ)));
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
        TestDrive drive = new TestDrive(VehicleKind.JEEP, -90.0F);
        drive.tick.flags = flags;
        drive.go(TOP_WAY, 60);
        assertTrue(drive.puffs.stream().allMatch(puff -> puff.speedX() < 0.0), "to the rear");
        assertTrue(drive.puffs.stream().allMatch(puff -> puff.speedY() > 0.0), "upward");
        return drive.puffs.stream().mapToDouble(puff -> puff.speedZ()).average().orElseThrow();
    }

    @Test
    void linesOfWindAreBornBesideTheDrawnCarAndFlyToItsRear() {
        TestDrive drive = new TestDrive(VehicleKind.TRUCK, -90.0F);
        drive.tick.flags = CarModel.SLIPSTREAM;
        drive.go(1.0, 40);
        assertEquals(80, drive.lines.size());
        for (Puff line : drive.lines) {
            assertEquals(2.2, Math.abs(line.z()), CLOSE);
            double ahead = line.x() - (line.tick() + line.born());
            assertTrue(ahead >= -1.0 && ahead <= 2.0, line::toString);
            assertTrue(line.y() >= 0.4 && line.y() <= 1.5, line::toString);
            assertTrue(line.speedX() <= -0.2 && line.speedX() >= -0.5, line::toString);
            assertEquals(0.0, line.speedZ(), 1.0E-6);
        }

        TestDrive switchedOff = new TestDrive(VehicleKind.TRUCK, -90.0F);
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
        TestDrive drive = new TestDrive(VehicleKind.TRUCK, 0.0F);
        drive.tick.flags = CarModel.DRIFT_LEFT | CarModel.CHARGE_FULL;
        drive.turn = 5.0F;
        drive.go(1.0, 40);
        assertEquals(40 * 2 * 2, drive.sparks.size());
        for (Puff spark : drive.sparks) {
            Vec3 left = drive.wheelAt(spark.tick(), spark.born(), 1.37);
            Vec3 right = drive.wheelAt(spark.tick(), spark.born(), -1.37);
            Vec3 place = new Vec3(spark.x(), 0.0, spark.z());
            double off = Math.min(place.distanceTo(left), place.distanceTo(right));
            assertEquals(0.0, off, 0.02, spark::toString);
        }
    }

    // ---- No streaks ----

    @Test
    void aTeleportLeavesNothingOnTheWay() {
        TestDrive drive = new TestDrive(VehicleKind.JEEP, -90.0F);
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
        double begin = drive.marks.get(marks).x();
        assertEquals(5 * TOP_WAY + 30.0 - 1.69 + 0.4595 / 2.0, begin, CLOSE, "at the new place");
    }

    /** The driver's car has no way in the tick in which it is set to another place. */
    @Test
    void aBurnoutThatIsSetToAnotherPlaceLeavesNoMarkOnTheWay() {
        for (double away : new double[] {8.0, 500.0}) {
            TestDrive drive = new TestDrive(VehicleKind.JEEP, -90.0F);
            drive.tick.flags = CarModel.BURNOUT | CarModel.GAS | CarModel.BRAKING;
            drive.tick.engineOn = true;
            drive.go(0.3, 5);
            int marks = drive.marks.size();
            assertEquals(2 * 3, marks, "it creeps for 1.5 blocks");
            drive.tick.x += away;
            drive.go(0.0, 3);
            assertEquals(marks, drive.marks.size(), "blocks " + away);

            drive.go(0.5, 1);
            assertEquals(marks + 2, drive.marks.size());
            assertEquals(1.5 + away - 1.69 + 0.4595 / 2.0, drive.marks.getLast().x(), CLOSE);
        }
    }

    @Test
    void aCarThatStandsLeavesNothingAndABurnoutSmokes() {
        TestDrive drive = new TestDrive(VehicleKind.JEEP, -90.0F);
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
        TestDrive flying = new TestDrive(VehicleKind.JEEP, -90.0F);
        flying.tick.flags = CarModel.DRIFT_LEFT | CarModel.CHARGE_FULL | CarModel.AIR;
        flying.go(TOP_WAY, 10);
        assertNoTraces(flying);

        TestDrive hanging = new TestDrive(VehicleKind.JEEP, -90.0F);
        hanging.floor.height = -2.0;
        hanging.tick.flags = CarModel.HARD_BRAKE | CarModel.DRIFT_LEFT;
        hanging.go(TOP_WAY, 10);
        assertNoTraces(hanging);

        TestDrive wading = new TestDrive(VehicleKind.JEEP, -90.0F);
        wading.tick.flags = CarModel.HARD_BRAKE | CarModel.DRIFT_LEFT;
        wading.floor.waterBelowX = Double.POSITIVE_INFINITY;
        wading.go(TOP_WAY, 10);
        wading.tick.landing = VehicleStatePayload.BAD_LANDING;
        wading.go(0.0, 1);
        assertNoTraces(wading);
        assertTrue(wading.rings.isEmpty());
    }

    /** The front of a truck is up to 10 blocks away from its last wheels. */
    @Test
    void onlyTheWheelsInWaterLeaveNothing() {
        TestDrive truck = new TestDrive(VehicleKind.TRUCK, -90.0F);
        truck.tick.flags = CarModel.HARD_BRAKE | CarModel.DRIFT_LEFT;
        // The truck looks to +x. Its front wheels are at −0.5 and its rear wheels at −6 and −7.82.
        truck.floor.waterBelowX = -3.1;
        truck.go(0.5, 5);
        assertTrue(truck.puffs.isEmpty());
        assertEquals(2 * 4, truck.marks.size(), "2.5 blocks of the front wheels");
        assertTrue(truck.marks.stream().allMatch(mark -> mark.x() > -0.5));

        // The marks of the next wheels begin where the water ends.
        truck.go(0.5, 10);
        double first = truck.marks.stream().mapToDouble(Mark::x).min().orElseThrow();
        assertTrue(first > -3.1 && first < -2.5, "x " + first);
        assertFalse(truck.puffs.isEmpty());
    }

    private static void assertNoTraces(TestDrive drive) {
        assertTrue(drive.puffs.isEmpty());
        assertTrue(drive.sparks.isEmpty());
        assertTrue(drive.marks.isEmpty());
    }

    /** Its tyres, its exhaust, the dark puffs of a boost, grass and the dust of a landing. */
    @Test
    void theSettingsStopTheSmokeAndTheMarks() {
        TestDrive drive = new TestDrive(VehicleKind.JEEP, -90.0F);
        drive.tick.engineOn = true;
        drive.go(0.0, 1);
        drive.exhaust.clear();
        drive.floor.ground = GroundKind.GRASS;
        drive.tick.flags = CarModel.DRIFT_LEFT | CarModel.BOOST | CarModel.GAS;
        drive.tick.speed = 28.0;
        drive.tick.landing = VehicleStatePayload.GOOD_LANDING;
        drive.tick.smoke = 0.0;
        drive.tick.marks = false;
        double before = drive.wanted;
        assertTrue(drive.go(TOP_WAY, 7).backfire(0.0F) >= 0.0F, "the flames stay");
        assertTrue(drive.puffs.isEmpty());
        assertTrue(drive.rings.isEmpty());
        assertTrue(drive.exhaust.isEmpty());
        assertTrue(drive.marks.isEmpty());
        assertEquals(before, drive.wanted, "it takes no part of the limit");

        // Half of the smoke is half of each ring too.
        drive.tick.smoke = 0.5;
        drive.go(0.0, 1);
        assertEquals(4 * 6, drive.rings.size());
        assertEquals(before + 4 * 6, drive.wanted, 0.5);
    }

    // ---- The limit that all vehicles share ----

    @Test
    void aVehicleWantsAllOfItsSmokeAndMakesItsShare() {
        TestDrive drive = new TestDrive(VehicleKind.JEEP, -90.0F);
        drive.share = 0.25;
        drive.tick.engineOn = true;
        drive.tick.speed = 20.0;
        drive.tick.flags = CarModel.DRIFT_LEFT | CarModel.GAS;
        drive.go(1.05, 100);
        // 2 wheels with 3 puffs and an exhaust with 2 in each tick.
        assertEquals(800.0, drive.wanted, 0.1);
        assertEquals(150, drive.puffs.size(), 2);
        assertEquals(50, drive.exhaust.size(), 1);
    }

    @Test
    void twoWheelsThrowUpGrassAndShareThatToo() {
        TestDrive drive = new TestDrive(VehicleKind.JEEP, -90.0F);
        drive.floor.ground = GroundKind.GRASS;
        drive.tick.speed = 28.0;
        drive.go(TOP_WAY, 500);
        // The chance of each wheel is 28 / 45 in each tick.
        assertEquals(622, drive.puffs.size(), 80);
        assertEquals(622.2, drive.wanted, 0.1);
        for (Puff puff : drive.puffs) {
            assertEquals(0xCC9B9B9B, puff.argb());
            assertTrue(puff.size() >= 0.22 && puff.size() <= 0.45, puff::toString);
            assertTrue(puff.life() >= 7 && puff.life() <= 12, puff::toString);
        }

        TestDrive crowded = new TestDrive(VehicleKind.JEEP, -90.0F);
        crowded.floor.ground = GroundKind.GRASS;
        crowded.tick.speed = 28.0;
        crowded.share = 0.25;
        crowded.go(TOP_WAY, 500);
        assertEquals(156, crowded.puffs.size(), 50);
    }

    /** The game's own particle engine, with a look at how many puffs it counts under the limit. */
    private static final class CountingEngine extends ParticleEngine {
        private int alive;

        CountingEngine() {
            super(null, null);
        }

        @Override
        protected void updateCount(ParticleLimit limit, int change) {
            super.updateCount(limit, change);
            assertSame(SmokeParticle.LIMIT, limit);
            alive += change;
        }
    }

    /**
     * They count and share with the code of the game, and its engine lets each puff live and die.
     * It refuses a puff at 300. That happens to a few only, most of them while all ten cars begin.
     */
    @Test
    void tenDriftingCarsStayBelowTheLimitTogether() {
        VehicleEffectsTest.Game game = new VehicleEffectsTest.Game();
        List<TestDrive> cars = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            TestDrive drive = new TestDrive(VehicleKind.JEEP, -90.0F);
            drive.tick.flags = CarModel.DRIFT_LEFT;
            drive.turn = 20.0F;
            drive.effects = game;
            cars.add(drive);
        }
        CountingEngine engine = new CountingEngine();
        int before = 0;
        int refused = 0;
        for (int tick = 0; tick < 130; tick++) {
            int old = game.puffs.size();
            before = tick == 30 ? old : before;
            cars.forEach(car -> car.go(TOP_WAY, 1));
            for (TestPuff puff : game.puffs.subList(old, game.puffs.size())) {
                int alive = engine.alive;
                engine.add(puff);
                refused += engine.alive == alive ? 1 : 0;
                assertTrue(engine.alive <= 300, "tick " + tick + ": " + engine.alive);
            }
            engine.tick();
            assertTrue(tick < 30 || engine.alive >= 200, "tick " + tick + ": " + engine.alive);
        }
        assertTrue(refused <= 70, "the engine refused " + refused);
        // 270 puffs that live for 25 ticks are 10.8 in a tick. The cars want 80.
        assertEquals(1080, game.puffs.size() - before, 60);
    }

    // ---- The ground ----

    @Test
    void onSandThereIsDustAndAMark() {
        TestDrive drive = new TestDrive(VehicleKind.JEEP, -90.0F);
        drive.floor.ground = GroundKind.SAND;
        drive.tick.flags = CarModel.DRIFT_LEFT;
        drive.go(TOP_WAY, 10);
        assertFalse(drive.marks.isEmpty());
        assertEquals(80, drive.puffs.size(), 2, "2 wheels, 14 blocks, 0.35 apart");
        assertEquals(0x9B9B9B, drive.puffs.getFirst().argb() & 0xFFFFFF);
    }

    @Test
    void aMarkDoesNotHangOverAnEdge() {
        // A square of the Jeep is 0.467 wide, and one of the truck 0.5625.
        assertNoSquareHangsOver(VehicleKind.JEEP, 4.767);
        assertNoSquareHangsOver(VehicleKind.TRUCK, 4.719);
    }

    private static void assertNoSquareHangsOver(VehicleKind kind, double last) {
        double nearest = 0.0;
        for (int start = 0; start < 30; start++) {
            TestDrive drive = new TestDrive(kind, -90.0F);
            drive.floor.edge = 5.0;
            drive.tick.x = 0.02 * start;
            drive.tick.flags = CarModel.HARD_BRAKE;
            drive.go(1.0, 14);
            for (Mark mark : drive.marks) {
                // Below the edge the step hides the end of a square; above it nothing may hang out.
                assertTrue(mark.x() < last || mark.x() > 5.0, "x " + mark.x());
                assertEquals(mark.x() < 5.0 ? 0.013 : -0.487, mark.y(), 1.0E-6);
                nearest = mark.x() < 5.0 ? Math.max(nearest, mark.x()) : nearest;
            }
        }
        assertEquals(last, nearest, 0.03, "a square goes up to the edge");
    }

    // ---- The exhaust and the backfire ----

    @Test
    void anIdleEngineSmokesAndNoneSmokesWithNoDriver() {
        TestDrive jeep = new TestDrive(VehicleKind.JEEP, 0.0F);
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

        TestDrive truck = new TestDrive(VehicleKind.TRUCK, 0.0F);
        truck.tick.engineOn = true;
        truck.go(0.0, 20);
        assertEquals(10, truck.exhaust.size(), "it came into view with its engine on");
        for (Puff puff : truck.exhaust) {
            assertEquals(1.435, puff.x(), CLOSE);
            assertEquals(3.575, puff.y(), CLOSE);
            assertEquals(-1.41, puff.z(), CLOSE);
            assertEquals(0.06, puff.speedX(), CLOSE, "to the left");
            assertEquals(0.0, puff.speedY(), CLOSE);
        }
    }

    /**
     * The truck goes 1 block in a tick and turns by 6 degrees. The numbers are the places 0.06 to
     * the left of its black opening at the begin and at the end of its second tick.
     */
    @Test
    void thePuffsOfAMovingTruckComeOutOfTheBlackOpening() {
        TestDrive truck = new TestDrive(VehicleKind.TRUCK, 0.0F);
        truck.turn = 6.0F;
        work(truck, 1.0, 2);
        List<TestPuff> puffs = truck.bornInTheLastTick();
        assertEquals(2, puffs.size());
        for (int i = 0; i < puffs.size(); i++) {
            TestPuff puff = puffs.get(i);
            Vec3 before = new Vec3(1.4700, 3.575, -0.2578);
            Vec3 now = new Vec3(1.3844, 3.575, 0.8918);
            assertComesOut(before, now, 0.12, 0.5F * i, puff);
            assertEquals(0x2E2C2A, puff.draw(1.0F).rgb());
            assertEquals(0.8, puff.draw(0.5F * i).opacity(), 0.005);

            // Then it leaves the opening to the left with 2.4 blocks per second.
            double kept = i == 0 ? 0.82 : 0.9055;
            puff.tick();
            Vec3 way = now.subtract(before).scale(kept).add(0.1174, 0.0, 0.0249);
            assertEquals(now.x + way.x, puff.draw(1.0F).x(), CLOSE);
            assertEquals(now.z + way.z, puff.draw(1.0F).z(), CLOSE);
            assertTrue(puff.draw(1.0F).y() > 3.575 && puff.draw(1.0F).y() < 3.59, "it rises");
        }
    }

    /** The Jeep goes 1.4 blocks in a tick and turns by 5 degrees to the left. */
    @Test
    void thePuffsOfAMovingJeepComeOutOfTheEndOfItsFrame() {
        TestDrive jeep = new TestDrive(VehicleKind.JEEP, -90.0F);
        jeep.turn = -5.0F;
        work(jeep, TOP_WAY, 2);
        List<TestPuff> puffs = jeep.bornInTheLastTick();
        assertEquals(2, puffs.size());
        for (int i = 0; i < puffs.size(); i++) {
            TestPuff puff = puffs.get(i);
            Vec3 before = new Vec3(-1.6272, 0.59, -0.4700);
            Vec3 now = new Vec3(-0.2672, 0.59, -0.4484);
            assertComesOut(before, now, 0.15, 0.5F * i, puff);
            assertEquals(0xD2D2D0, puff.draw(1.0F).rgb());
            assertEquals(0.8, puff.draw(0.5F * i).opacity(), 0.005);
        }
    }

    private static void work(TestDrive drive, double way, int ticks) {
        drive.tick.engineOn = true;
        drive.tick.flags = CarModel.GAS;
        drive.tick.speed = 20.0;
        drive.go(way, ticks);
    }

    /** From its birth to the end of that tick a puff is drawn in the opening. */
    private static void assertComesOut(
            Vec3 before, Vec3 now, double width, float born, TestPuff puff) {
        assertEquals(born == 0.0F ? 1 : 0, puff.count(Math.max(0.0F, born - 0.01F)));
        assertPlace(before.lerp(now, born), puff.draw(born));
        assertPlace(before.lerp(now, 0.75), puff.draw(0.75F));
        assertPlace(now, puff.draw(1.0F));
        assertEquals(width, puff.draw(born).width(), CLOSE);
    }

    private static void assertPlace(Vec3 place, SmokeRuleTest.Quad drawn) {
        assertEquals(place.x, drawn.x(), CLOSE);
        assertEquals(place.y, drawn.y(), CLOSE);
        assertEquals(place.z, drawn.z(), CLOSE);
    }

    /** The springs swing and the ground tilts, and the opening moves with both. */
    @Test
    void aPuffBeginsWhereTheOpeningWasAtTheEndOfTheTickBefore() {
        for (VehicleKind kind : VehicleKind.values()) {
            TestDrive drive = new TestDrive(kind, -90.0F);
            drive.bodyTick.setting = BodySprings.Setting.STRONG;
            drive.bodyTick.engineOn = true;
            drive.turn = 4.0F;
            double[] pitch = {0.0};
            drive.terrain = pose -> VehicleBonesTest.tilted(kind, pose, pitch[0], 0.5 * pitch[0]);
            work(drive, 1.0, 1);
            double highest = 0.0;
            for (int tick = 0; tick < 6; tick++) {
                SmokeRuleTest.Quad last = drive.bornInTheLastTick().getFirst().draw(1.0F);
                pitch[0] += 3.0;
                drive.go(1.0, 1);
                TestPuff puff = drive.bornInTheLastTick().getFirst();
                assertPlace(new Vec3(last.x(), last.y(), last.z()), puff.draw(0.0F));
                highest = Math.max(highest, Math.abs(puff.draw(1.0F).y() - last.y()));
            }
            assertTrue(highest > 0.05, "the opening moves up and down: " + highest);
        }
    }

    @Test
    void thePuffsOfAnExhaustRiseAndLiveAsLongAsOnThePage() {
        // At work; 1.1 to 1.9 blocks per second are 0.055 to 0.095 in a tick.
        VehicleKind truck = VehicleKind.TRUCK;
        VehicleKind jeep = VehicleKind.JEEP;
        assertLife(truck, true, new Smoke(0x2E2C2A, 0.8, 0.12, 0.572, 0.91, 0.055, 0.095));
        assertLife(truck, false, new Smoke(0x5C5A57, 0.72, 0.12, 0.44, 0.7, 0.055, 0.095));
        assertLife(jeep, true, new Smoke(0xD2D2D0, 0.8, 0.15, 0.416, 0.65, 0.0125, 0.0325));
        assertLife(jeep, false, new Smoke(0xF0F0EE, 0.72, 0.15, 0.32, 0.5, 0.0125, 0.0325));
    }

    /** What the puffs of an exhaust look like. The rise is in blocks per tick. */
    private record Smoke(
            int rgb,
            double opacity,
            double opening,
            double smallest,
            double largest,
            double slowest,
            double fastest) {}

    private static void assertLife(VehicleKind kind, boolean works, Smoke smoke) {
        TestDrive drive = new TestDrive(kind, 0.0F);
        drive.tick.engineOn = true;
        drive.tick.flags = works ? CarModel.GAS : 0;
        drive.go(0.0, 300);
        List<TestPuff> puffs = drive.game.puffs;
        assertTrue(puffs.size() >= 100, "puffs: " + puffs.size());
        IntSummaryStatistics lives =
                puffs.stream().mapToInt(TestPuff::getLifetime).summaryStatistics();
        assertTrue(lives.getMin() >= 16 && lives.getMin() <= 18, lives::toString);
        assertTrue(lives.getMax() >= 24 && lives.getMax() <= 26, lives::toString);
        for (TestPuff puff : puffs) {
            assertEquals(smoke.rgb, puff.draw(0.0F).rgb());
            assertEquals(smoke.opacity, puff.draw(0.0F).opacity(), 0.005);
            assertEquals(smoke.opening, puff.draw(0.0F).width(), CLOSE);
            for (int tick = 0; tick < 10; tick++) {
                puff.tick();
            }
            double width = puff.draw(1.0F).width();
            assertTrue(
                    width > smoke.smallest - CLOSE && width < smoke.largest + CLOSE,
                    "width " + width);
            double rise = puff.draw(1.0F).y() - puff.draw(0.0F).y();
            assertTrue(
                    rise > smoke.slowest - CLOSE && rise < smoke.fastest + CLOSE, "rise " + rise);
        }
    }

    @Test
    void threePuffsOfAFastCarAreBornInOneTick() {
        TestDrive drive = new TestDrive(VehicleKind.JEEP, -90.0F);
        drive.tick.engineOn = true;
        drive.tick.flags = CarModel.GAS;
        drive.tick.speed = 20.0;
        drive.go(TOP_WAY, 10);
        assertEquals(27, drive.exhaust.size(), 3);
        assertEquals(0.0, drive.exhaust.get(0).born(), CLOSE);
        assertEquals(0.3333, drive.exhaust.get(1).born(), CLOSE);
        assertEquals(0.6667, drive.exhaust.get(2).born(), CLOSE);
    }

    @Test
    void eachBoostPopsFourTimesWithADarkPuff() {
        TestDrive drive = new TestDrive(VehicleKind.TRUCK, 0.0F);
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
        TestDrive drive = new TestDrive(VehicleKind.JEEP, 0.0F);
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
        TestDrive drive = new TestDrive(VehicleKind.JEEP, 0.0F);
        drive.tick.localRider = true;
        drive.tick.landing = VehicleStatePayload.GOOD_LANDING;
        drive.go(0.0, 1);
        assertEquals(4 * 12, drive.rings.size());
        for (Puff puff : drive.rings) {
            assertEquals(3.0 / 20.0, Math.hypot(puff.speedX(), puff.speedZ()), CLOSE);
            assertEquals(1.0, puff.born(), "the wheel is down at the end of the tick");
        }
        assertEquals(1, drive.shakes);
        assertTrue(drive.sparks.isEmpty());

        drive.tick.landing = VehicleStatePayload.NO_LANDING;
        drive.go(0.0, 5);
        assertEquals(48, drive.rings.size(), "once");
        assertEquals(1, drive.shakes);
    }

    @Test
    void aBadLandingAlsoThrowsSparksAndShakesNobodyOutside() {
        TestDrive drive = new TestDrive(VehicleKind.TRUCK, 0.0F);
        drive.tick.landing = VehicleStatePayload.BAD_LANDING;
        drive.go(0.0, 1);
        assertEquals(6 * 12, drive.rings.size());
        assertEquals(45, drive.sparks.size());
        for (Puff spark : drive.sparks) {
            assertEquals(0xFFAC37, spark.argb());
            assertTrue(spark.z() >= -7.82 && spark.z() <= -0.5, "under the truck");
            assertEquals(0.13, spark.y(), CLOSE);
        }
        assertEquals(0, drive.shakes);
    }

    /** The server tells of it before the car of another player is drawn on the ground. */
    @Test
    void theDustOfALandingWaitsForTheDrawnCar() {
        TestDrive drive = new TestDrive(VehicleKind.JEEP, 0.0F);
        drive.floor.height = -1.5;
        drive.tick.landing = VehicleStatePayload.GOOD_LANDING;
        drive.go(0.0, 1);
        drive.tick.landing = VehicleStatePayload.NO_LANDING;
        drive.go(0.0, 2);
        assertTrue(drive.rings.isEmpty());
        drive.floor.height = 0.0;
        drive.go(0.0, 1);
        assertEquals(48, drive.rings.size());

        drive.floor.height = -1.5;
        drive.tick.landing = VehicleStatePayload.GOOD_LANDING;
        drive.go(0.0, 1);
        drive.tick.landing = VehicleStatePayload.NO_LANDING;
        drive.go(0.0, 11);
        drive.floor.height = 0.0;
        drive.go(0.0, 5);
        assertEquals(48, drive.rings.size(), "too late for dust");
    }

    @Test
    void eachWheelThrowsItsRingWhenItComesDown() {
        TestDrive drive = new TestDrive(VehicleKind.JEEP, -90.0F);
        drive.tick.localRider = true;
        // The car looks to +x. Its front wheels hang over a hole of 1.5 blocks.
        drive.floor.edge = 0.0;
        drive.floor.drop = 1.5;
        drive.tick.landing = VehicleStatePayload.BAD_LANDING;
        drive.go(0.0, 1);
        assertEquals(24, drive.rings.size());
        assertTrue(drive.rings.stream().allMatch(puff -> puff.x() < 0.0), "the rear wheels");
        drive.tick.landing = VehicleStatePayload.NO_LANDING;
        drive.go(0.0, 3);
        assertEquals(24, drive.rings.size());
        drive.floor.edge = Double.POSITIVE_INFINITY;
        drive.go(0.0, 3);
        assertEquals(48, drive.rings.size());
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
    void theGroundIsWetWhenWaterStandsOnIt() {
        Columns columns = new Columns();
        columns.put(0, 63, 0, Blocks.STONE.defaultBlockState());
        columns.put(0, 64, 0, Blocks.WATER.defaultBlockState());
        columns.put(1, 63, 0, Blocks.WATER.defaultBlockState());
        columns.put(1, 64, 0, slab(SlabType.BOTTOM));
        columns.put(2, 63, 0, Blocks.WATER.defaultBlockState());
        columns.put(2, 64, 0, slab(SlabType.TOP));
        EffectState.Ground ground = columns.ground();
        assertTrue(ground.find(0.5, 64.0, 0.5));
        assertTrue(ground.wet, "the bed of a river");
        assertEquals(64.0, ground.top);
        assertEquals(0x9B9B9B, ground.tint);
        assertTrue(ground.find(1.5, 64.5, 0.5));
        assertTrue(ground.wet, "the water of a low slab is higher than the slab");
        assertTrue(ground.find(2.5, 65.0, 0.5));
        assertFalse(ground.wet, "a bridge of slabs with water in them");
    }

    private static BlockState slab(SlabType type) {
        return Blocks.STONE_SLAB
                .defaultBlockState()
                .setValue(BlockStateProperties.SLAB_TYPE, type)
                .setValue(BlockStateProperties.WATERLOGGED, true);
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
    static final class Columns implements BlockGetter {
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
                        "vehicle_tyre_mark", 4);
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
        // The two white prints for sand and mud follow in the same order.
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
}
