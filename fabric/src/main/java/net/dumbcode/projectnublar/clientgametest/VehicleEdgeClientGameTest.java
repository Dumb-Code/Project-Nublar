package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.EAST;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.END_OF_TICK;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.parked;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.part;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.vehicle.BodyMotion;
import net.dumbcode.projectnublar.client.vehicle.VehicleClientState;
import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Scene 4, part 2 (F4.3, D1189): a Jeep goes over the left and over the right edge of a ramp of two
 * blocks. {@link VehicleEdgeTruckClientGameTest} runs the same for the truck, so that no scene
 * takes too long. The lead wants no weird jank there: no shake, no hop, no wheel that sticks.
 *
 * <p>The player drives the vehicle with the gas held: up a ramp of slabs and off its side at 10
 * degrees, at a third, at two thirds and at all of its top speed; along the edge with two wheels
 * beyond it; at top speed off a ramp of stairs and one of full blocks; and at top speed straight up
 * stairs of 8 blocks, which is as steep as a ramp can be. The setting "view_shake" is off, because
 * the shake of a landing is wanted and no jank. In code:
 *
 * <ul>
 *   <li>from one frame to the next, with three frames in a tick, the drawn roll and the drawn pitch
 *       change by at most 6 degrees with the springs, and the height of the drawn middle by at most
 *       0.35 block; without the springs the roll changes by at most 2 degrees, and the pitch by
 *       what a ramp needs at that speed: at top speed 5.6 for the Jeep and 3.8 for the truck;
 *   <li>no jerk: a turn or a rise of the drawn body in one tick that goes back in the next one is
 *       at most 1.27 degrees of pitch, 1.16 degrees of roll and 0.15 block; the height of the
 *       driver's own view goes back by at most 0.15 block too;
 *   <li>from the edge to the end the lean changes its direction at most 4 times, and once the
 *       vehicle has gone down it does not go up again;
 *   <li>off the side it leans by 10 degrees or more to the low side when its middle is over the
 *       edge, and along the edge by 15 or more;
 *   <li>in each tick it goes at least 0.4 of the way that its speed gives, so nothing sticks: also
 *       not the tail of the truck, which hangs far behind its last axle; it never jumps aside, and
 *       it does not twist;
 *   <li>on the ramp no tyre is drawn deeper than 0.25 in the even slope of its steps for more than
 *       one tick in a row;
 *   <li>it is down at most 25 ticks after its last wheel is over the edge, and beside the ramp no
 *       tyre is drawn deeper than 0.2 in the ground;
 *   <li>once its last wheel is over the edge the drawn body comes down in one go: its nose or its
 *       tail moves in each tick but the first, the tail goes up by at most 0.3 block, the nose by
 *       0.05 after its lowest place, and the landing is a good one with no spark. The same for the
 *       vehicle of another player, at top speed over both edges, and for his Jeep at 25 degrees
 *       too, where the tail also drops by less than 0.6 in a tick ({@link EdgeFall});
 *   <li>20 ticks after its last wheel is down it stands level, and then the brake stops it;
 *   <li>straight up the high stairs the driver's view goes back by at most 0.15 block too, over the
 *       top as well, and the vehicle lies on the stairs before its front wheels are at the top: it
 *       is drawn at 35 degrees or more. There the log has a line of its own.
 * </ul>
 *
 * <p>In every third tick the roll is also read from the drawn corners of the body. The log has one
 * line per drive with the largest value of each limit, how far the nose and the tail move in a
 * frame, and how deep and for how many ticks a tyre is drawn in the blocks of the ramp. There is no
 * limit for the last three: a round wheel has to cut the corner of a step.
 *
 * <p>Each file is a sheet of cells with a white gap between them. In every cell the driver's seat
 * is empty, because the game never draws the tested player in a view that is not his own. That is
 * no fault. Known from the model of the Jeep, and no fault of a picture either: its far aerial is a
 * thin line that is broken.
 *
 * <ul>
 *   <li>{@code f43_edge_<vehicle>_over}: six cells. From left to right a third, two thirds and all
 *       of the top speed; the left edge above, the right edge below. Each shows the vehicle from
 *       ahead and from the low side in the tick in which its middle goes over the side of the stone
 *       ramp. It leans clearly toward the camera, to the lower ground. The wheels of the far side
 *       are on the ramp, those of the near side in the air beside it. No wheel and no part of the
 *       body is deep inside the stone, and the body is not torn from its wheels.
 *   <li>{@code f43_edge_<vehicle>_down}: the same six drives, one second after the last wheel has
 *       come down. Each vehicle stands level on the flat ground beside the ramp, and all its wheels
 *       touch it: none hangs in the air, none is sunk in.
 *   <li>{@code f43_edge_<vehicle>_other}: four cells. Above, a drive along the left and one along
 *       the right edge: two wheels are on the level top of the ramp and two are beyond its edge,
 *       and the vehicle leans toward the camera with the edge under its middle. Below, the vehicle
 *       as it goes over the side of a ramp of stairs and of one of full blocks; what is right is
 *       the same as in {@code _over}.
 *   <li>{@code f43_edge_<vehicle>_fall}: eight cells, two ticks apart for the Jeep and three for
 *       the truck, of the drive over the right edge at top speed, from the tick in which the last
 *       wheel goes over the edge. The camera goes along with the vehicle at a fixed height. The
 *       vehicle tips no further, comes down evenly and ends level on the ground: from cell to cell
 *       it does not rock back, jump up or turn its nose to another side.
 *   <li>{@code f43_edge_<vehicle>_tyre}: two cells, the left and the right edge at top speed: the
 *       tick after the middle has gone over the edge in which a tyre is drawn deepest in the
 *       ground, close to that tyre and from its own side of the vehicle. At most a small part of
 *       the tyre, no more than a quarter of its height, is hidden by the block or the ground that
 *       it stands on.
 * </ul>
 */
public final class VehicleEdgeClientGameTest implements FabricClientGameTest {
    private static final int FRAMES = 3;

    /** The limits of the plan for one frame, with the springs of the body. */
    private static final double MOST_ROLL_PER_FRAME = 6;

    private static final double MOST_PITCH_PER_FRAME = 6;

    private static final double MOST_HEIGHT_PER_FRAME = 0.35;

    /** The roll of the model itself goes by at most 4.9 degrees in a tick, so by 1.63 a frame. */
    private static final double MOST_TURN_PER_FRAME = 2;

    /**
     * The pitch of the model goes by this many degrees in a tick or, in a fast car, by a share of
     * the ramp that it climbs in the tick; else its tyres would sink into the ramp.
     */
    private static final double SLOW_PITCH = 4.9;

    private static final double JEEP_PITCH_SHARE = 0.7;
    private static final double TRUCK_PITCH_SHARE = 1.25;
    private static final double PITCH_ROOM = 0.05;

    /** The largest moves that go back in the next tick, as in the unit test of the body. */
    private static final double PITCH_JERK = 1.27;

    private static final double ROLL_JERK = 1.16;
    private static final double HEIGHT_JERK = 0.15;
    private static final double VIEW_JERK = 0.15;

    private static final int MOST_TURNS = 4;

    /** A change of the roll below this is no change of its direction, in degrees. */
    private static final double SMALL_ROLL = 1;

    /** The lean while the middle is over the edge. A model with no fault has 14 to 24.8 there. */
    private static final double LEAN_OFF = 10;

    /** On the level top half over the edge the Jeep leans by 24.85 degrees, the truck by 20.05. */
    private static final double LEAN_ALONG = 15;

    private static final double HOP = 0.3;
    private static final double LEAST_WAY_SHARE = 0.4;

    /**
     * A car with no wheel on the ground slides off the edge aside, so it goes farther than its
     * speed says: by up to 0.09 block in a tick at these speeds.
     */
    private static final double MOST_WAY_ASIDE = 0.2;

    /** 12 ticks for the longest slide off an edge, 11 for a fall of two blocks, 2 to spare. */
    private static final int MOST_HANG_TICKS = 25;

    /** The model keeps a tyre at 0.2 at most, in floats. */
    private static final double DEEP_IN_GROUND = 0.2 + 1.0E-4;

    /**
     * Before every wheel is over the edge, a tyre is deeper than this in the slope only shortly.
     */
    private static final double DEEP_IN_SLOPE = 0.25;

    private static final int DEEP_TICKS = 1;
    private static final double TWIST = 0.05;
    private static final int SETTLE_TICKS = 20;
    private static final double LEVEL = 1.5;
    private static final int STOP_TICKS = 60;

    /** The slowest drive, that of the truck at a third of its speed, needs about 110 ticks. */
    private static final int DRIVE_LIMIT_TICKS = 160;

    /** A narrow view shows a vehicle with less stretch and fills a cell. */
    private static final int FIELD_OF_VIEW = 40;

    /** The pictures of the fall: so many, and so many ticks from one to the next. */
    private static final int FALL_CELLS = 8;

    private static final int JEEP_FALL_STEP = 2;
    private static final int TRUCK_FALL_STEP = 3;

    private static final String[] SPEEDS = {"third", "two_thirds", "top"};

    private static final int GROUND = VehicleScene.GROUND_Y;
    private static final int HEIGHT = 2;
    private static final int RAMP_WEST = 16;
    private static final int RAMP_EAST = 60;
    private static final int RAMP_NORTH = -5;
    private static final int RAMP_SOUTH = 5;
    private static final double START_X = 12;

    /**
     * The start of the drives at 25 degrees, in blocks from their edge. An old fault showed only
     * from 0.23 of each 0.59 block: left is in the middle of such a part, right half a turn away.
     */
    private static final double SHARPLY_LEFT = 5.23;

    private static final double SHARPLY_RIGHT = 4.93;

    /** The high stairs: as steep as a ramp can be, and longer than the truck is high. */
    private static final int HIGH = 8;

    private static final int CLIMB_LIMIT_TICKS = 60;

    /**
     * Before its front wheels are at the top, the vehicle is drawn at least this steep; 44 is
     * right.
     */
    private static final double STAIR_PITCH = 35;

    /** The way of a vehicle over the edge. */
    enum Way {
        /** Off the side at a small angle, from near the edge. */
        OFF(10),
        /** Off the side of the level top at a larger angle, from the middle of the ramp. */
        OFF_SHARPLY(25),
        /** Straight up the ramp with its middle on the edge. */
        ALONG(0);

        /** The angle to the ramp, in degrees. */
        private final float angle;

        Way(float angle) {
            this.angle = angle;
        }
    }

    /**
     * One drive.
     *
     * @param side 1 for the right edge, −1 for the left one
     * @param speed blocks per second
     * @param word the case in a word
     */
    record Case(VehicleKind kind, Ramp ramp, int side, double speed, Way way, String word) {
        /** Returns the case without the vehicle, which is also its cell in a sheet. */
        String cell() {
            return (this.side > 0 ? "right_" : "left_") + this.word;
        }

        String name() {
            return VehicleRun.word(this.kind) + "_" + cell();
        }

        /** Returns the z of the edge. */
        double edge() {
            return this.side > 0 ? RAMP_SOUTH + 1 : RAMP_NORTH;
        }

        /** Returns how far a place is beyond the edge; below 0 it is over the ramp. */
        double beyond(double z) {
            return (z - edge()) * this.side;
        }

        /** Returns whether every wheel of the vehicle is drawn beyond the edge. */
        boolean isOver(VehicleEntity car) {
            return IntStream.range(0, car.spec().wheelCount())
                    .allMatch(wheel -> beyond(VehicleRun.contact(car, wheel, END_OF_TICK).z) > 0);
        }

        /** Returns where the vehicle starts, before the ramp. */
        Vec3 start() {
            double inside =
                    switch (this.way) {
                        case OFF -> this.kind.spec().bodyWidth() / 2 + 0.6;
                        case OFF_SHARPLY -> this.side < 0 ? SHARPLY_LEFT : SHARPLY_RIGHT;
                        case ALONG -> 0;
                    };
            return new Vec3(START_X, GROUND, edge() - this.side * inside);
        }

        float yaw() {
            return EAST + this.way.angle * this.side;
        }

        /** Returns whether it is one of the drives off the ramp of slabs. */
        boolean isPlain() {
            return this.ramp == Ramp.SLABS && this.way == Way.OFF;
        }
    }

    /** The pictures for the judges. */
    private record Sheets(
            JudgeSheet over, JudgeSheet down, JudgeSheet other, JudgeSheet fall, JudgeSheet tyre) {
        static Sheets of(VehicleKind kind) {
            String name = "f43_edge_" + VehicleRun.word(kind);
            List<String> six = new ArrayList<>();
            for (String side : new String[] {"left_", "right_"}) {
                for (String speed : SPEEDS) {
                    six.add(side + speed);
                }
            }
            return new Sheets(
                    new JudgeSheet(name + "_over", SPEEDS.length, six),
                    new JudgeSheet(name + "_down", SPEEDS.length, six),
                    new JudgeSheet(
                            name + "_other",
                            2,
                            List.of("left_along", "right_along", "right_stairs", "right_blocks")),
                    new JudgeSheet(
                            name + "_fall",
                            FALL_CELLS / 2,
                            IntStream.range(0, FALL_CELLS).mapToObj(Integer::toString).toList()),
                    new JudgeSheet(name + "_tyre", 2, List.of("left_top", "right_top")));
        }

        void save(VehicleScene scene) {
            for (JudgeSheet sheet :
                    List.of(this.over, this.down, this.other, this.fall, this.tyre)) {
                sheet.save(scene);
            }
        }
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientGameTestSelection.shouldRun(getClass())) {
            run(context, VehicleKind.JEEP);
        }
    }

    /** Runs every drive of one vehicle in a world of its own. */
    static void run(ClientGameTestContext context, VehicleKind kind) {
        try (TestSingleplayerContext world = VehicleScene.createWorld(context);
                VehicleScene scene = new VehicleScene(context, world)) {
            scene.floor(Blocks.STONE, -16, -40, 140, 40);
            Sheets sheets = Sheets.of(kind);
            try (Restore _ = scene.fieldOfView(FIELD_OF_VIEW);
                    Restore _ = scene.setting("view_shake", false)) {
                for (Ramp ramp : Ramp.values()) {
                    Ramp.clear(scene, RAMP_WEST, RAMP_EAST, RAMP_NORTH, RAMP_SOUTH, HEIGHT);
                    ramp.build(scene, RAMP_WEST, HEIGHT, RAMP_EAST, RAMP_NORTH, RAMP_SOUTH);
                    for (Case drive : cases(kind, ramp)) {
                        part(scene, drive.name(), () -> overTheEdge(scene, drive, sheets));
                    }
                    if (ramp == Ramp.SLABS) {
                        EdgeFall.drivesOfAnother(scene, kind);
                    }
                }
                part(
                        scene,
                        VehicleRun.word(kind) + ": high stairs",
                        () -> straightUpHighStairs(scene, kind));
                scene.part("the sheets", () -> sheets.save(scene));
            }
            scene.report();
        }
    }

    private static List<Case> cases(VehicleKind kind, Ramp ramp) {
        double top = VehicleRun.topSpeed(kind);
        if (ramp != Ramp.SLABS) {
            String word = ramp == Ramp.STAIRS ? "stairs" : "blocks";
            return List.of(new Case(kind, ramp, 1, top, Way.OFF, word));
        }
        List<Case> cases = new ArrayList<>();
        for (int side : new int[] {-1, 1}) {
            for (int thirds = 1; thirds <= SPEEDS.length; thirds++) {
                String word = SPEEDS[thirds - 1];
                cases.add(new Case(kind, ramp, side, top * thirds / 3, Way.OFF, word));
            }
            cases.add(new Case(kind, ramp, side, top / 2, Way.ALONG, "along"));
        }
        return cases;
    }

    private static void overTheEdge(VehicleScene scene, Case drive, Sheets sheets) {
        boolean isAlong = drive.way == Way.ALONG;
        UUID id = parked(scene, drive.kind, 1, drive.start(), drive.yaw());
        DrawnVehicle level = scene.drawn(id);
        // He got in at once, so his client kept a part of the rounded yaw of the first packet.
        float seenYaw = scene.onClient(id, VehicleEntity::getYRot);
        scene.hold(VehicleKeys.GAS);
        scene.rollAt(id, drive.speed);
        try (VehicleRun run = new VehicleRun(scene, id, drive.name())) {
            run.atMost(drive.speed);
            Crossing crossing = new Crossing(run, drive, sheets, level, seenYaw);
            run.until(
                    isAlong ? "it is far along the edge" : "all its wheels are down",
                    DRIVE_LIMIT_TICKS,
                    crossing::look);
            if (isAlong) {
                crossing.requireLeanAlong();
                crossing.report();
                return;
            }
            run.ticks(SETTLE_TICKS, crossing::look);
            run.ticks(
                    1,
                    now -> {
                        crossing.look(now);
                        crossing.requireLevel(now);
                    });
            crossing.report();
            crossing.fall.report();
            scene.release(VehicleKeys.GAS);
            scene.hold(VehicleKeys.BRAKE);
            run.until("the brake stops it", STOP_TICKS, now -> now.car().car().speed <= 0);
            scene.releaseAll();
            run.ticks(6, now -> {});
            requireServerThere(run);
        }
    }

    private static void requireServerThere(VehicleRun run) {
        Vec3 here = run.scene.onClient(run.id, VehicleEntity::position);
        Vec3 there = run.scene.onServer(run.id, VehicleEntity::position);
        run.check(
                here.closerThan(there, 0.1),
                "it stands at " + here + ", but on the server at " + there);
    }

    /** Where a camera stands and where it looks. */
    private record View(Vec3 eye, Vec3 target) {}

    /** How the model of a vehicle stands at the end of a tick, without the springs. */
    private record Pose(double pitch, double roll, double height) {
        static Pose of(VehicleEntity car) {
            double roll =
                    (double)
                            VehicleProbe.call(
                                    BodyMotion.class,
                                    VehicleClientState.of(car).body,
                                    "rollDegrees",
                                    new Class<?>[0]);
            VehicleProbe.Stance stance = VehicleProbe.stance(car, END_OF_TICK);
            return new Pose(stance.groundPitch(), roll, car.getY() + stance.height());
        }

        Pose minus(Pose other) {
            return new Pose(
                    this.pitch - other.pitch, this.roll - other.roll, this.height - other.height);
        }
    }

    /** Returns how much of a move goes back in the next one. */
    private static double back(double move, double next) {
        return move * next < 0 ? Math.min(Math.abs(move), Math.abs(next)) : 0;
    }

    /** The height of the driver's own view from tick to tick. */
    private static final class Eyes {
        private final VehicleRun run;
        private double height = Double.NaN;
        private double move;

        /** The most that went back in the next tick, in blocks. */
        private double jerk;

        Eyes(VehicleRun run) {
            this.run = run;
        }

        void look(VehicleRun.Moment now) {
            double before = this.height;
            this.height = VehicleRun.view(now.client(), END_OF_TICK).place().y;
            if (Double.isNaN(before)) {
                return;
            }
            double oldMove = this.move;
            this.move = this.height - before;
            double wentBack = back(oldMove, this.move);
            this.run.check(
                    wentBack <= VIEW_JERK,
                    now.tick(),
                    "the driver's view jerks: it moves up by "
                            + oldMove
                            + " and then by "
                            + this.move);
            this.jerk = Math.max(this.jerk, wentBack);
        }
    }

    /**
     * Straight up a stair ramp of 45 degrees at top speed, until the last wheels are over its top.
     * The ramp can throw the vehicle up there; the landing is no part of this drive.
     */
    private static void straightUpHighStairs(VehicleScene scene, VehicleKind kind) {
        Ramp.clear(scene, RAMP_WEST, RAMP_EAST, RAMP_NORTH, RAMP_SOUTH, HEIGHT);
        Ramp.STAIRS.build(scene, RAMP_WEST, HIGH, RAMP_EAST, RAMP_NORTH, RAMP_SOUTH);
        double top = VehicleRun.topSpeed(kind);
        UUID id = parked(scene, kind, 1, new Vec3(START_X, GROUND, 0.5), EAST);
        scene.hold(VehicleKeys.GAS);
        scene.rollAt(id, top);
        String name = VehicleRun.word(kind) + " straight up stairs of " + HIGH + " blocks";
        try (VehicleRun run = new VehicleRun(scene, id, name)) {
            run.atMost(top);
            Eyes eyes = new Eyes(run);
            double[] steepest = {0};
            int ticks =
                    run.until(
                            "its last wheels are at the top",
                            CLIMB_LIMIT_TICKS,
                            now -> {
                                eyes.look(now);
                                VehicleEntity car = now.car();
                                double[] wheels = car.spec().wheelForward();
                                if (car.getX() + wheels[0] <= RAMP_WEST + HIGH) {
                                    double pitch =
                                            VehicleProbe.stance(car, END_OF_TICK).groundPitch();
                                    steepest[0] = Math.max(steepest[0], pitch);
                                }
                                double last = car.getX() + wheels[wheels.length - 1];
                                return last > RAMP_WEST + HIGH;
                            });
            run.check(
                    steepest[0] > STAIR_PITCH,
                    "with its front wheels on the stairs it is drawn at only "
                            + steepest[0]
                            + " degrees");
            Constants.LOG.info(
                    "Playtest edge {}: {} ticks, view back {}, steepest {}",
                    name,
                    ticks,
                    eyes.jerk,
                    steepest[0]);
        } finally {
            Ramp.clear(scene, RAMP_WEST, RAMP_EAST, RAMP_NORTH, RAMP_SOUTH, HIGH);
        }
    }

    /** Looks at three frames of each tick of a drive and keeps the largest value of each. */
    private static final class Crossing {
        private final VehicleRun run;
        private final Case drive;
        private final Sheets sheets;

        /** The same vehicle as it was drawn on level ground, and its yaw. */
        private final DrawnVehicle level;

        private final float yaw;

        // The last frame, and the last tick with its move.
        private boolean hasFrame;
        private double roll;
        private double pitch;
        private double height;
        private double nose;
        private double tail;
        private @Nullable Vec3 place;
        private @Nullable Pose pose;
        private Pose move = new Pose(0, 0, 0);
        private final Eyes eyes;
        private final EdgeFall fall;

        // The turns of the roll: its last end and the way that it takes now.
        private double end;
        private int direction;
        private int turns;

        // The way over the edge.
        private boolean isWheelOver;
        private boolean isMiddleOver;
        private int hangTicks;

        /** The ticks since every wheel is over the edge; below 0 before that. */
        private int fallTicks = -1;

        private double lowest = Double.POSITIVE_INFINITY;

        /** How far it leans to the low side now, in degrees. */
        private double lean;

        // The largest values, for the log.
        private double mostRoll;
        private double mostPitch;
        private double mostHeight;
        private double mostNose;
        private double mostTail;
        private double pitchJerk;
        private double rollJerk;
        private double heightJerk;
        private double leastWay = Double.POSITIVE_INFINITY;
        private double mostWay = Double.NEGATIVE_INFINITY;
        private double deepest;
        private String deepestAt = "no wheel";
        private double deepestShown = Double.NEGATIVE_INFINITY;
        private int ticksInGround;
        private double deepestInSlope;

        /** The ticks in a row up to now, and the most of them, with a tyre deep in the blocks. */
        private int deepInBlocks;

        private int mostDeepInBlocks;

        /** The same for the slope. */
        private int deepInSlope;

        private int mostDeepInSlope;

        Crossing(VehicleRun run, Case drive, Sheets sheets, DrawnVehicle level, float yaw) {
            this.run = run;
            this.eyes = new Eyes(run);
            this.fall = new EdgeFall(run, drive, true);
            this.drive = drive;
            this.sheets = sheets;
            this.level = level;
            this.yaw = yaw;
        }

        /** Looks at the frames of a tick and returns whether the vehicle is through. */
        boolean look(VehicleRun.Moment now) {
            VehicleEntity car = now.car();
            boolean isOver = findWheels(car);
            for (int frame = 1; frame <= FRAMES; frame++) {
                lookAtFrame(now, frame);
            }
            requireNoJerk(now);
            if (now.tick() % 3 == 0) {
                requireDrawnAsItStands(now);
            }
            lookAtWay(now);
            lookAtTyres(now, isOver);
            this.fall.look(now, isOver);
            if (this.drive.way == Way.ALONG) {
                return car.getX() + car.spec().tail() > RAMP_WEST + 8;
            }
            return goesDown(now, isOver);
        }

        /** Returns whether every wheel is over the edge. */
        private boolean findWheels(VehicleEntity car) {
            for (int wheel = 0; wheel < car.spec().wheelCount(); wheel++) {
                Vec3 contact = VehicleRun.contact(car, wheel, END_OF_TICK);
                this.isWheelOver |= this.drive.beyond(contact.z) > 0 && contact.x > RAMP_WEST;
            }
            return this.drive.isOver(car);
        }

        /** Follows the vehicle off the side and returns whether it stands beside the ramp. */
        private boolean goesDown(VehicleRun.Moment now, boolean isOver) {
            VehicleEntity car = now.car();
            if (this.drive.beyond(car.getZ()) > 0) {
                if (!this.isMiddleOver) {
                    this.isMiddleOver = true;
                    requireLean(now.tick(), LEAN_OFF, "its middle is over the edge");
                    fromTheLowSide(
                            now, this.drive.isPlain() ? this.sheets.over : this.sheets.other);
                }
                this.lowest = Math.min(this.lowest, car.getY());
                this.run.check(
                        car.getY() <= this.lowest + HOP,
                        now.tick(),
                        "it hops up again to " + (car.getY() - GROUND) + " above the ground");
            }
            photographFall(now, isOver);
            boolean isDown = isOver && car.car().airTicks == 0 && car.getY() < GROUND + 0.05;
            if (isOver && !isDown) {
                this.hangTicks++;
                this.run.check(
                        this.hangTicks <= MOST_HANG_TICKS,
                        now.tick(),
                        "every wheel is over the edge for "
                                + this.hangTicks
                                + " ticks, and it is still "
                                + (car.getY() - GROUND)
                                + " above the ground");
            }
            return isDown;
        }

        private void lookAtFrame(VehicleRun.Moment now, int frame) {
            float partialTick = (float) frame / FRAMES;
            VehicleEntity car = now.car();
            VehicleSpec spec = car.spec();
            VehicleProbe.Stance stance = VehicleProbe.stance(car, partialTick);
            double newRoll = stance.bodyRoll();
            double newPitch = stance.bodyPitch();
            double newHeight = VehicleRun.drawn(car, new VehicleSpec.Point(0, 0, 0), partialTick).y;
            double newNose =
                    VehicleRun.drawn(car, new VehicleSpec.Point(spec.nose(), 0, 1), partialTick).y;
            double newTail =
                    VehicleRun.drawn(car, new VehicleSpec.Point(spec.tail(), 0, 1), partialTick).y;
            if (this.hasFrame) {
                double turned = Math.abs(newRoll - this.roll);
                double nodded = Math.abs(newPitch - this.pitch);
                double climbed = Math.abs(newHeight - this.height);
                String when = "in frame " + frame;
                this.run.check(
                        turned <= MOST_ROLL_PER_FRAME,
                        now.tick(),
                        when + " the roll jumps by " + turned + " degrees to " + newRoll);
                this.run.check(
                        nodded <= MOST_PITCH_PER_FRAME,
                        now.tick(),
                        when + " the pitch jumps by " + nodded + " degrees to " + newPitch);
                this.run.check(
                        climbed <= MOST_HEIGHT_PER_FRAME,
                        now.tick(),
                        when + " the body jumps by " + climbed + " blocks");
                this.mostRoll = Math.max(this.mostRoll, turned);
                this.mostPitch = Math.max(this.mostPitch, nodded);
                this.mostHeight = Math.max(this.mostHeight, climbed);
                this.mostNose = Math.max(this.mostNose, Math.abs(newNose - this.nose));
                this.mostTail = Math.max(this.mostTail, Math.abs(newTail - this.tail));
            }
            this.hasFrame = true;
            this.roll = newRoll;
            this.pitch = newPitch;
            this.height = newHeight;
            this.nose = newNose;
            this.tail = newTail;
            countTurns(newRoll);
        }

        /** Looks from tick to tick: the game draws every frame on the straight way between two. */
        private void requireNoJerk(VehicleRun.Moment now) {
            Pose before = this.pose;
            this.pose = Pose.of(now.car());
            this.eyes.look(now);
            // Above 0 the roll goes to the left.
            this.lean = -this.drive.side * this.pose.roll;
            if (before == null) {
                return;
            }
            Pose last = this.move;
            this.move = this.pose.minus(before);
            double turned = Math.abs(this.move.roll) / FRAMES;
            this.run.check(
                    turned <= MOST_TURN_PER_FRAME,
                    now.tick(),
                    "the model rolls by " + turned + " degrees in a frame, to " + this.pose);
            double nodded = Math.abs(this.move.pitch) / FRAMES;
            double most = mostPitchPerFrame(now.car());
            this.run.check(
                    nodded <= most,
                    now.tick(),
                    "the model pitches by "
                            + nodded
                            + " degrees in a frame, and not by "
                            + most
                            + " at most, to "
                            + this.pose);

            double pitch = back(last.pitch, this.move.pitch);
            double rolled = back(last.roll, this.move.roll);
            double rose = back(last.height, this.move.height);
            this.run.check(
                    pitch <= PITCH_JERK && rolled <= ROLL_JERK && rose <= HEIGHT_JERK,
                    now.tick(),
                    "it jerks: the drawn body moves by " + last + " and then by " + this.move);
            this.pitchJerk = Math.max(this.pitchJerk, pitch);
            this.rollJerk = Math.max(this.rollJerk, rolled);
            this.heightJerk = Math.max(this.heightJerk, rose);
        }

        /** Returns how far the model may pitch in a frame after the way of this tick. */
        private double mostPitchPerFrame(VehicleEntity car) {
            require(this.place != null, "The way of the tick is not known");
            double way = car.position().subtract(this.place).horizontalDistance();
            double share =
                    this.drive.kind == VehicleKind.JEEP ? JEEP_PITCH_SHARE : TRUCK_PITCH_SHARE;
            double climb = share * Math.toDegrees(way / car.spec().wheelbase());
            return Math.max(SLOW_PITCH, climb) / FRAMES + PITCH_ROOM;
        }

        /** The other checks read the tilt that the renderer gets. Here is what it draws of it. */
        private void requireDrawnAsItStands(VehicleRun.Moment now) {
            VehicleProbe.Stance stance = VehicleProbe.stance(now.car(), END_OF_TICK);
            // The body rolls first and is pitched then, so a pitch makes the seen roll smaller.
            double wanted =
                    Math.toDegrees(
                            Math.asin(
                                    Math.sin(Math.toRadians(stance.bodyRoll()))
                                            * Math.cos(Math.toRadians(stance.bodyPitch()))));
            double drawn =
                    DrawnVehicle.of(now.client(), now.car(), END_OF_TICK).tilt(this.level).roll();
            this.run.check(
                    Math.abs(drawn - wanted) < 1,
                    now.tick(),
                    "the corners of the body have a roll of " + drawn + ", not of " + wanted);
        }

        /** Counts how often the roll goes back, by more than a small way, after the edge. */
        private void countTurns(double newRoll) {
            if (!this.isWheelOver) {
                this.end = newRoll;
                return;
            }
            double way = newRoll - this.end;
            int newDirection = (int) Math.signum(way);
            if (newDirection == this.direction) {
                this.end = newRoll;
            } else if (Math.abs(way) > SMALL_ROLL) {
                this.turns += this.direction == 0 ? 0 : 1;
                this.direction = newDirection;
                this.end = newRoll;
            }
        }

        private void lookAtWay(VehicleRun.Moment now) {
            Vec3 newPlace = now.car().position();
            if (this.place != null) {
                double way = newPlace.subtract(this.place).horizontalDistance();
                double usual = this.drive.speed / 20;
                this.run.check(
                        way >= LEAST_WAY_SHARE * usual,
                        now.tick(),
                        "with the gas held it goes only " + way + " in a tick, at " + newPlace);
                this.run.check(
                        way <= usual + MOST_WAY_ASIDE,
                        now.tick(),
                        "it jumps by " + way + " in a tick, to " + newPlace);
                this.leastWay = Math.min(this.leastWay, way / usual);
                this.mostWay = Math.max(this.mostWay, way - usual);
            }
            this.place = newPlace;
            float twist = Mth.degreesDifference(this.yaw, now.car().getYRot());
            this.run.check(
                    Math.abs(twist) < TWIST, now.tick(), "it twists by " + twist + " degrees");
        }

        /** Finds the tyre that is drawn deepest in the ground, and shows it when it is a record. */
        private void lookAtTyres(VehicleRun.Moment now, boolean isOver) {
            VehicleEntity car = now.car();
            int worst = 0;
            double depth = Double.NEGATIVE_INFINITY;
            double inSlope = Double.NEGATIVE_INFINITY;
            for (int wheel = 0; wheel < car.spec().wheelCount(); wheel++) {
                Vec3 low = VehicleRun.contact(car, wheel, END_OF_TICK);
                inSlope = Math.max(inSlope, slopeUnder(car, wheel) - low.y);
                double inGround = Ramp.groundUnder(car.level(), low.x, low.y, low.z) - low.y;
                if (inGround > depth) {
                    depth = inGround;
                    worst = wheel;
                }
            }
            this.ticksInGround += depth > 0.1 ? 1 : 0;
            if (depth > this.deepest) {
                this.deepest = depth;
                this.deepestAt =
                        "wheel " + worst + " in tick " + now.tick() + ", at " + car.position();
            }
            if (!isOver && car.car().airTicks == 0) {
                countDeepTicks(now.tick(), depth, inSlope);
            }
            this.run.check(
                    !isOver || depth <= DEEP_IN_GROUND,
                    now.tick(),
                    "beside the ramp wheel " + worst + " is drawn " + depth + " in the ground");

            boolean isShown = this.drive.isPlain() && this.drive.word.equals("top");
            boolean isBeyond = this.drive.beyond(car.getZ()) > 0;
            if (isShown && isBeyond && depth > this.deepestShown + 0.02) {
                this.deepestShown = depth;
                double ahead = car.spec().wheelForward()[worst];
                double side = Math.signum(car.spec().wheelLeft()[worst]);
                // The last picture in this cell stays.
                this.run.pictureFrom(
                        now.client(),
                        this.sheets.tyre.cell(this.drive.cell()),
                        VehicleRun.beside(car, ahead + 1.5, 5 * side, 1),
                        VehicleRun.contact(car, worst, END_OF_TICK).add(0, 0.5, 0));
            }
        }

        /** Returns the height of the even ground on which the game drives a wheel. */
        private static double slopeUnder(VehicleEntity car, int wheel) {
            return (double)
                    VehicleProbe.call(
                            BodyMotion.class,
                            VehicleClientState.of(car).body,
                            "groundOfWheel",
                            new Class<?>[] {int.class},
                            wheel);
        }

        /** The blocks have corners that a tyre cuts, so only the slope between them has a limit. */
        private void countDeepTicks(int tick, double inBlocks, double inSlope) {
            this.deepInBlocks = inBlocks > DEEP_IN_SLOPE ? this.deepInBlocks + 1 : 0;
            this.mostDeepInBlocks = Math.max(this.mostDeepInBlocks, this.deepInBlocks);
            this.deepInSlope = inSlope > DEEP_IN_SLOPE ? this.deepInSlope + 1 : 0;
            this.mostDeepInSlope = Math.max(this.mostDeepInSlope, this.deepInSlope);
            this.deepestInSlope = Math.max(this.deepestInSlope, inSlope);
            int most = DEEP_TICKS;
            this.run.check(
                    this.deepInSlope <= most,
                    tick,
                    "on the ramp a tyre is drawn "
                            + inSlope
                            + " in the slope, for "
                            + this.deepInSlope
                            + " ticks in a row");
        }

        /** One picture in two ticks, from the edge on, through the fall and the landing. */
        private void photographFall(VehicleRun.Moment now, boolean isOver) {
            this.fallTicks += this.fallTicks >= 0 || isOver ? 1 : 0;
            int step = this.drive.kind == VehicleKind.JEEP ? JEEP_FALL_STEP : TRUCK_FALL_STEP;
            int cell = this.fallTicks / step;
            boolean isShown =
                    this.drive.isPlain() && this.drive.word.equals("top") && this.drive.side > 0;
            if (!isShown
                    || this.fallTicks < 0
                    || this.fallTicks % step != 0
                    || cell >= FALL_CELLS) {
                return;
            }
            View view = lowSide(now.car());
            this.run.pictureFrom(
                    now.client(),
                    this.sheets.fall.cell(Integer.toString(cell)),
                    new Vec3(view.eye.x, GROUND + 2.5, view.eye.z),
                    new Vec3(view.target.x, GROUND + 1.6, view.target.z));
        }

        private void fromTheLowSide(VehicleRun.Moment now, JudgeSheet sheet) {
            View view = lowSide(now.car());
            this.run.pictureFrom(
                    now.client(), sheet.cell(this.drive.cell()), view.eye, view.target);
        }

        /** Returns the view from ahead and from the side of the lower ground. */
        private View lowSide(VehicleEntity car) {
            VehicleSpec spec = car.spec();
            double middle = (spec.nose() + spec.tail()) / 2;
            double away = this.drive.kind == VehicleKind.JEEP ? 9 : 15;
            return new View(
                    VehicleRun.beside(car, spec.nose() + 0.8 * away, -this.drive.side * away, 2.5),
                    VehicleRun.beside(car, middle, 0, 0.8));
        }

        private void requireLean(int tick, double least, String when) {
            this.run.check(
                    this.lean >= least,
                    tick,
                    when + ", and it leans to the low side by only " + this.lean + " degrees");
        }

        /** Two wheels are beyond the edge since the foot of the ramp. GameTest thread. */
        void requireLeanAlong() {
            this.run.ticks(
                    1,
                    now -> {
                        look(now);
                        requireLean(now.tick(), LEAN_ALONG, "it drives along the edge");
                        fromTheLowSide(now, this.sheets.other);
                    });
        }

        /** The vehicle is down since a second. */
        void requireLevel(VehicleRun.Moment now) {
            VehicleProbe.Stance stance = VehicleProbe.stance(now.car(), END_OF_TICK);
            this.run.check(
                    Math.abs(stance.bodyRoll()) < LEVEL && Math.abs(stance.groundPitch()) < LEVEL,
                    now.tick(),
                    "after a second on the ground it is drawn with a roll of "
                            + stance.bodyRoll()
                            + " and a pitch of "
                            + stance.groundPitch());
            for (int wheel = 0; wheel < now.car().spec().wheelCount(); wheel++) {
                double up = VehicleRun.contact(now.car(), wheel, END_OF_TICK).y - GROUND;
                this.run.check(
                        Math.abs(up) < 0.1,
                        now.tick(),
                        "after a second wheel " + wheel + " is " + up + " above the ground");
            }
            if (this.drive.isPlain()) {
                fromTheLowSide(now, this.sheets.down);
            }
        }

        void report() {
            this.run.check(
                    this.turns <= MOST_TURNS, "after the edge it rocks " + this.turns + " times");
            Constants.LOG.info(
                    "Playtest edge {}: per frame roll {}, pitch {}, middle {}, nose {}, tail {};"
                            + " jerks pitch {}, roll {}, height {}, view {}; {} turns; way {} of its"
                            + " speed at least, {} more at most; down after {} ticks; tyres {} deep"
                            + " ({}), {} ticks deeper than 0.1; on the ramp deeper than 0.25 for {}"
                            + " ticks in a row in the blocks and {} in the slope, there {} at most",
                    this.drive.name(),
                    this.mostRoll,
                    this.mostPitch,
                    this.mostHeight,
                    this.mostNose,
                    this.mostTail,
                    this.pitchJerk,
                    this.rollJerk,
                    this.heightJerk,
                    this.eyes.jerk,
                    this.turns,
                    this.leastWay,
                    this.mostWay,
                    this.hangTicks,
                    this.deepest,
                    this.deepestAt,
                    this.ticksInGround,
                    this.mostDeepInBlocks,
                    this.mostDeepInSlope,
                    this.deepestInSlope);
        }
    }
}
