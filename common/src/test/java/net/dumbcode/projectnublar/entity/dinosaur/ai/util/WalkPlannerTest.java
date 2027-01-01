package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.DoublePredicate;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Curve;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Limits;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress.Closure;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

class WalkPlannerTest {
    private static final double TICKS_PER_SECOND = 20;
    private static final double TINY = 1.0E-9;
    static final int NO_LIMIT = Integer.MAX_VALUE;
    private static final BlockPos GOAL = new BlockPos(0, 0, -10);

    /** Longer than each walk of these tests, in ticks. */
    static final int TOO_LONG = 5000;

    /** The adults, with the numbers of the design, section 4, in blocks and seconds. */
    enum Species {
        TYRANNOSAURUS(5, 4, 2.9, 4.1, 3.8, 6.5),
        TRICERATOPS(4, 6, 1.8, 2.5, 1.6, 4.0),
        BRACHIOSAURUS(6, 9.5, 0.9, 1.2, 1.5, 2.9),
        GALLIMIMUS(2.5, 2.5, 12.9, 18.1, 3.1, 8.6),
        VELOCIRAPTOR(2, 1.4, 11.2, 15.7, 2.9, 7.5),
        DILOPHOSAURUS(2.5, 2.7, 7.1, 9.9, 3.5, 6.3);

        final double stroll;
        final double run;
        final Limits limits;

        Species(
                double radius,
                double halfTurnSeconds,
                double speedUp,
                double brake,
                double stroll,
                double run) {
            this.stroll = stroll / TICKS_PER_SECOND;
            this.run = run / TICKS_PER_SECOND;
            this.limits =
                    new Limits(
                            radius,
                            Math.PI / (halfTurnSeconds * TICKS_PER_SECOND),
                            Math.toRadians(10),
                            speedUp / (TICKS_PER_SECOND * TICKS_PER_SECOND),
                            brake / (TICKS_PER_SECOND * TICKS_PER_SECOND),
                            0.0279);
        }
    }

    /** A box that walks between posts as {@link CurveStep} says, and records each drive. */
    static final class FakeBody implements WalkPlanner.Body {
        private double halfWidth = 1;

        /** At 0 each step of a curve is a test of its own. */
        double interval;

        final List<BlockPos> posts = new ArrayList<>();
        Limits limits;
        double pace;
        Pose pose = new Pose(0.5, 0.5, 0, 0, 0);
        private final double fastestStroll;
        private double homeBlocks = Double.POSITIVE_INFINITY;
        private boolean hasOperation;
        private boolean isInAir;
        double backPace;
        private boolean isBlocked;

        /** Whether something stopped its last move. */
        private boolean isStopped;

        private int drives;
        private int halts;
        private int slides;
        int tests;

        /** The free intervals, when a test counts how often one is tested again; else null. */
        @Nullable Set<List<Double>> freeIntervals;

        int repeats;

        /** No longer interval than this is free. */
        private double longestFree = Double.POSITIVE_INFINITY;

        /** No interval that ends here is free: the trunk goes past a corner. Null for no such z. */
        @Nullable DoublePredicate closedEnds;

        /** So many first steps from a stand are not free: something is near for that long. */
        int closedFirstSteps;

        private double drivenSpeed;
        private double drivenBend;

        private FakeBody(Species species, double pace) {
            this.limits = species.limits;
            this.fastestStroll = species.stroll;
            this.pace = pace;
        }

        boolean overlaps(Pose at, double margin) {
            double reach = this.halfWidth + margin + 0.5;
            for (BlockPos post : this.posts) {
                if (Math.abs(at.x() - post.getX() - 0.5) < reach
                        && Math.abs(at.z() - post.getZ() - 0.5) < reach) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public Pose pose() {
            return this.pose;
        }

        @Override
        public Limits limits() {
            return this.limits;
        }

        @Override
        public boolean hasOperation() {
            return this.hasOperation;
        }

        /** A run-up is one long interval, and a post in the middle of it stops the body too. */
        @Override
        public boolean isFree(Pose from, Pose to, double margin) {
            this.tests++;
            double x = to.x() - from.x();
            double z = to.z() - from.z();
            double way = Math.hypot(x, z);
            if (way > this.longestFree) {
                return false;
            }
            if (this.closedEnds != null && this.closedEnds.test(to.z())) {
                return false;
            }
            boolean isFirstStep = from.speed() == 0 && way < 1.5 * this.limits.speedUp();
            if (isFirstStep && this.closedFirstSteps > 0) {
                this.closedFirstSteps--;
                return false;
            }
            int parts = 1 + (int) way;
            for (int part = 1; part <= parts; part++) {
                double share = part / (double) parts;
                if (this.overlaps(
                        new Pose(from.x() + x * share, from.z() + z * share, to.yaw(), 0, 0),
                        margin)) {
                    return false;
                }
            }
            if (this.freeIntervals != null
                    && !this.freeIntervals.add(
                            List.of(from.x(), from.z(), to.x(), to.z(), to.yaw()))) {
                this.repeats++;
            }
            return true;
        }

        @Override
        public double interval() {
            return this.interval;
        }

        @Override
        public void resetTested() {}

        @Override
        public AABB testedBox() {
            return new AABB(-1, 0, -1, 1, 2, 1);
        }

        @Override
        public long boxTests() {
            return 3L * this.tests;
        }

        @Override
        public boolean mayAimAt(double x, double z) {
            return Math.hypot(x, z) <= this.homeBlocks;
        }

        @Override
        public double groundSpeed(double speedModifier) {
            return this.pace * speedModifier;
        }

        @Override
        public double fastestStroll() {
            return this.fastestStroll;
        }

        @Override
        public boolean isInALane(Pose pose) {
            return this.isClosedBeside(pose, 1) && this.isClosedBeside(pose, -1);
        }

        private boolean isClosedBeside(Pose pose, int side) {
            double left = side * this.limits.radius();
            double x = pose.x() + left * Math.cos(pose.yaw());
            double z = pose.z() + left * Math.sin(pose.yaw());
            return !this.isFree(pose, new Pose(x, z, pose.yaw(), 0, 0), 0);
        }

        @Override
        public double backPace() {
            return this.backPace;
        }

        @Override
        public boolean isInAir() {
            return this.isInAir;
        }

        @Override
        public boolean isBlocked() {
            return this.isBlocked;
        }

        @Override
        public boolean isStopped() {
            return this.isStopped;
        }

        @Override
        public boolean hasRoomAt(double x, double z) {
            double yaw = this.pose.yaw();
            return !this.overlaps(new Pose(this.pose.x() + x, this.pose.z() + z, yaw, 0, 0), 0);
        }

        @Override
        public boolean slide(double x, double z) {
            this.slides++;
            this.push(x, z);
            return true;
        }

        @Override
        public void drive(double wantedSpeed, double wantedBend, boolean isSprint) {
            this.drives++;
            this.drivenSpeed = wantedSpeed;
            this.drivenBend = wantedBend;
            this.pose = CurveStep.next(this.pose, wantedSpeed, wantedBend, this.limits, isSprint);
        }

        @Override
        public void halt() {
            this.halts++;
            this.pose = new Pose(this.pose.x(), this.pose.z(), this.pose.yaw(), 0, 0);
        }

        /** Gives it another width, and a pace backward of more than 0 lets it go backward. */
        void setBody(double halfWidth, double backPace) {
            this.halfWidth = halfWidth;
            this.backPace = backPace;
        }

        private void push(double x, double z) {
            this.pose =
                    new Pose(
                            this.pose.x() + x,
                            this.pose.z() + z,
                            this.pose.yaw(),
                            this.pose.speed(),
                            this.pose.bend());
        }
    }

    /** Places in the middle of their cells, with one line at most. */
    static final class FakeRoute implements WalkPlanner.Route {
        final List<Closure> failed = new ArrayList<>();
        @Nullable BlockPos passPoint;
        @Nullable BlockPos atAnotherHeight;
        final List<BlockPos> bridge = new ArrayList<>();
        @Nullable BlockPos takeOff;
        double lineYaw;

        /** How far it goes straight on there, in blocks; NaN when that is not tested. */
        double blocksThrough = Double.NaN;

        boolean isLevel = true;

        /** Whether the pass point is a gap: its line can be given up. */
        boolean isGap;

        private double modifier = 1;
        private double stopDistance;
        private double besideGoal;
        private double goalSpeedZ;

        /** For a walk to an act: whether it can act, and where; the walk ends nowhere else. */
        private boolean endsAtAct;

        private boolean canAct;
        private double leastEndZ = Double.NEGATIVE_INFINITY;

        /** The other places from which it can act, and the one that is walked to; null for none. */
        private final List<BlockPos> otherEnds = new ArrayList<>();

        private @Nullable BlockPos otherEnd;

        /** The goal of the path where that is not its end; else null. */
        private @Nullable BlockPos goalAt;

        private boolean mayCreep = true;
        private boolean mayGoBack = true;

        @Override
        public boolean isAsNearAsItsEnd(Path path, Pose pose) {
            if (this.goalAt == null) {
                return false;
            }
            double x = this.goalAt.getX() + 0.5;
            double z = this.goalAt.getZ() + 0.5;
            int last = path.getNodeCount() - 1;
            return Math.hypot(pose.x() - x, pose.z() - z)
                    < Math.hypot(this.x(path, last) - x, this.z(path, last) - z);
        }

        @Override
        public boolean mayCreepTo(Path path, int index) {
            return this.mayCreep;
        }

        @Override
        public boolean mayGoBackFor(Path path, int index) {
            return this.mayGoBack;
        }

        @Override
        public double x(Path path, int index) {
            BlockPos end = this.endsAtAct(path, index) ? this.otherEnd : null;
            return (end == null ? path.getNode(index).x : end.getX()) + 0.5;
        }

        @Override
        public double z(Path path, int index) {
            BlockPos end = this.endsAtAct(path, index) ? this.otherEnd : null;
            return (end == null ? path.getNode(index).z : end.getZ()) + 0.5;
        }

        @Override
        public boolean endsAtAct(Path path, int index) {
            return this.endsAtAct && index == path.getNodeCount() - 1;
        }

        @Override
        public boolean canAct() {
            return this.canAct;
        }

        @Override
        public boolean mayEndAt(Path path, int index, Pose end) {
            return end.z() >= this.leastEndZ;
        }

        @Override
        public boolean comesInElsewhere() {
            if (this.otherEnds.isEmpty()) {
                return false;
            }
            this.otherEnd = this.otherEnds.removeFirst();
            return true;
        }

        @Override
        public double reach(Path path, int index) {
            return 0.5;
        }

        @Override
        public double besideGoal() {
            return this.besideGoal;
        }

        @Override
        public boolean isAtHeight(Path path, int index) {
            return !path.getNodePos(index).equals(this.atAnotherHeight);
        }

        @Override
        public boolean isOnFloorOf(Path path, int index, Pose end) {
            return !this.bridge.contains(path.getNodePos(index));
        }

        @Override
        public boolean isLevel(Path path, int from, int to) {
            return this.isLevel;
        }

        @Override
        public double lineYaw(Path path, int index) {
            return path.getNodePos(index).equals(this.passPoint) ? this.lineYaw : Double.NaN;
        }

        @Override
        public double wayThrough(Path path, int index, Pose end) {
            return path.getNodePos(index).equals(this.passPoint) ? this.blocksThrough : Double.NaN;
        }

        @Override
        public boolean giveUpGap() {
            boolean isGivenUp = this.isGap && this.passPoint != null;
            this.passPoint = isGivenUp ? null : this.passPoint;
            return isGivenUp;
        }

        @Override
        public int lastPlace(Path path) {
            for (int i = path.getNextNodeIndex(); this.takeOff != null; i++) {
                if (path.getNodePos(i).equals(this.takeOff)) {
                    return i;
                }
            }
            return path.getNodeCount() - 1;
        }

        @Override
        public void moveOn(Path path, boolean isThere) {
            path.advance();
        }

        @Override
        public double speedModifier() {
            return this.modifier;
        }

        @Override
        public boolean isSprint() {
            return false;
        }

        @Override
        public double stopDistance() {
            return this.stopDistance;
        }

        @Override
        public double goalSpeedX() {
            return 0;
        }

        @Override
        public double goalSpeedZ() {
            return this.goalSpeedZ;
        }

        @Override
        public void cornerFailed(Closure way) {
            this.failed.add(way);
        }
    }

    /** One animal at 0, 0 that looks to +z, with its planner. */
    static final class Scene {
        final FakeBody body;
        final FakeRoute route = new FakeRoute();
        final OrderProgress progress = new OrderProgress();
        final WalkPlanner planner;

        Scene(Species species, double pace) {
            this(species, pace, WalkPlanner.TESTS_PER_TICK, WalkPlanner.PLAYS_PER_TICK);
        }

        Scene(Species species, double pace, int testsPerTick, int playsPerTick) {
            this.body = new FakeBody(species, pace);
            this.planner =
                    new WalkPlanner(
                            this.body, this.route, this.progress, testsPerTick, playsPerTick);
            this.progress.begin("target", null, GOAL, 0);
        }

        /** Ticks until a curve is kept, and returns the ticks. */
        int tickToCurve() {
            for (int tick = 1; tick < TOO_LONG; tick++) {
                this.planner.tick();
                if (this.planner.curve() != null) {
                    return tick;
                }
            }
            throw new AssertionError("no curve");
        }

        /** Walks a path to its end and returns the ticks. */
        int walk(Path path) {
            int ticks = 0;
            while (!path.isDone()) {
                this.planner.tick();
                ticks++;
                assertTrue(ticks < TOO_LONG, () -> "stuck at " + this.body.pose);
                assertFalse(this.body.overlaps(this.body.pose, 0), () -> "in " + this.body.pose);
            }
            return ticks;
        }
    }

    /** Returns a path through places that are given as x, z, x, z and so on. */
    static Path path(int... places) {
        List<Node> nodes = new ArrayList<>();
        for (int i = 0; i < places.length; i += 2) {
            nodes.add(new Node(places[i], 0, places[i + 1]));
        }
        return new Path(nodes, nodes.getLast().asBlockPos(), true);
    }

    /** Returns a path straight on along +z, one place in each block. */
    static Path straight(int blocks) {
        int[] places = new int[2 * blocks + 2];
        for (int i = 0; i <= blocks; i++) {
            places[2 * i + 1] = i;
        }
        return path(places);
    }

    /** Returns the poses of a curve to its end. */
    static List<Pose> play(Curve curve, Limits limits) {
        List<Pose> poses = new ArrayList<>();
        Pose now = curve.from();
        while (!CurveStep.isAtEnd(curve, now)) {
            now = CurveStep.along(curve, now, limits);
            poses.add(now);
        }
        return poses;
    }

    private static double turnOf(Curve curve, Limits limits) {
        return Math.toDegrees(Math.abs(play(curve, limits).getLast().yaw() - curve.from().yaw()));
    }

    @Test
    void itDrivesOncePerTick() {
        for (Species species : Species.values()) {
            Scene scene = new Scene(species, species.stroll);
            Path path = path(0, 0, 0, 6, 6, 12, 14, 12, 20, 4);
            assertTrue(scene.planner.adopt(path, 0));
            int ticks = scene.walk(path);
            // In the tick in which it is there it has nowhere to go: it brakes by itself.
            assertEquals(ticks - 1, scene.body.drives, species.name());
            assertEquals(0, scene.body.halts, species.name());

            scene.planner.tick();
            assertEquals(ticks - 1, scene.body.drives, species.name());
        }
    }

    /** In reach is not enough, and neither is a place that the body only goes past. */
    @Test
    void aWalkToAnActEndsWhenTheAnimalStandsAndCanAct() {
        Scene scene = new Scene(Species.VELOCIRAPTOR, Species.VELOCIRAPTOR.stroll);
        scene.route.endsAtAct = true;
        scene.route.stopDistance = 2;
        Path path = path(0, 6);
        scene.planner.adopt(path, 0);
        scene.planner.tick();
        assertFalse(path.isDone(), "it cannot act");
        scene.route.canAct = true;
        scene.body.pose = new Pose(0.5, 0.5, 0, 0.05, 0);
        scene.planner.tick();
        assertFalse(path.isDone(), "it does not stand");
        scene.body.pose = new Pose(0.5, 0.5, 0, 0, 0);
        scene.planner.tick();
        assertTrue(path.isDone());
    }

    /** The place lies straight ahead behind a thin wall, and the path leads round it. */
    @Test
    void noWayEndsWhereItMayNot() {
        Scene scene = new Scene(Species.VELOCIRAPTOR, Species.VELOCIRAPTOR.stroll);
        scene.route.stopDistance = 3;
        scene.route.leastEndZ = 9;
        scene.planner.adopt(path(0, 8), 0);
        for (int tick = 0; tick < WalkPlanner.CLOSED_TICKS; tick++) {
            scene.planner.tick();
            assertNull(scene.planner.curve(), "its way ends before the wall");
        }
        scene.route.leastEndZ = 5;
        scene.tickToCurve();
    }

    /** No body takes a run-up or goes backward for its food: it comes in from another side. */
    @Test
    void whenNoCurveLeadsToAnActItComesInElsewhere() {
        Scene scene = new Scene(Species.VELOCIRAPTOR, Species.VELOCIRAPTOR.stroll);
        scene.route.endsAtAct = true;
        scene.route.otherEnds.add(new BlockPos(0, 0, 12));
        scene.body.posts.add(new BlockPos(12, 0, 0));
        scene.planner.adopt(path(12, 0), 0);
        scene.tickToCurve();
        assertEquals(new BlockPos(0, 0, 12), scene.route.otherEnd);
        assertEquals(12.5, scene.planner.curve().placeZ());
        assertTrue(scene.route.failed.isEmpty(), "no corner failed");
    }

    /** Others at the food push it to and fro, and each look lasts for some ticks. */
    @Test
    void aBodyThatIsMovedAHairInEachTickStillComesInElsewhere() {
        Species species = Species.VELOCIRAPTOR;
        Scene scene = new Scene(species, species.stroll, 5, 5);
        scene.route.endsAtAct = true;
        scene.route.otherEnds.add(new BlockPos(0, 0, 12));
        scene.body.posts.add(new BlockPos(12, 0, 0));
        scene.planner.adopt(path(12, 0), 0);
        int ticks = 0;
        while (scene.route.otherEnd == null) {
            scene.planner.tick();
            scene.body.push(ticks % 2 == 0 ? 0.005 : -0.005, 0);
            ticks++;
            assertTrue(ticks < 1000, "it looks for the same way for ever");
        }
        assertTrue(ticks > 2, "the look took only " + ticks + " ticks");
    }

    /** From here a plain curve to its place takes the slowest pace, and one with a run-up not. */
    @Test
    void aRunUpToAnEndComesBeforeACreepAndBeforeAnotherEnd() {
        Species species = Species.TYRANNOSAURUS;
        for (boolean mayCreep : new boolean[] {true, false}) {
            Scene scene = new Scene(species, species.stroll);
            scene.route.endsAtAct = true;
            scene.route.mayCreep = mayCreep;
            scene.route.passPoint = new BlockPos(4, 0, -2);
            scene.route.lineYaw = 5 * Math.PI / 8;
            scene.route.otherEnds.add(new BlockPos(0, 0, 12));
            scene.planner.adopt(path(4, -2), 0);
            scene.tickToCurve();
            double pace = scene.planner.curve().wantedSpeed();
            assertEquals(species.stroll, pace, "may creep: " + mayCreep);
            assertNull(scene.route.otherEnd, "it did not try that");
        }
    }

    @Test
    void anOperationHasTheBody() {
        Scene scene = new Scene(Species.TRICERATOPS, Species.TRICERATOPS.stroll);
        scene.planner.adopt(straight(10), 0);
        scene.planner.tick();
        scene.body.hasOperation = true;
        scene.planner.tick();
        assertEquals(1, scene.body.drives);
        assertNull(scene.planner.curve());
    }

    @Test
    void theSoonestFreeCurveIsKept() {
        // On its smallest circle an adult turns 202° to 237° to a place 10 blocks behind it.
        for (Species species : Species.values()) {
            for (double pace : new double[] {species.stroll, species.run, 1.5 * species.run}) {
                Scene scene = new Scene(species, pace);
                scene.planner.adopt(path(0, -10), 0);
                scene.tickToCurve();
                Curve kept = scene.planner.curve();
                double turn = turnOf(kept, species.limits);
                assertTrue(turn < 250 || pace > species.stroll, species + " turns " + turn);
                assertEquals(0.2, scene.planner.room());

                int ticks = CurveStep.arrivalTicks(kept, species.limits);
                for (double share : new double[] {1, 0.7, 0.45}) {
                    Curve other =
                            CurveStep.curveTo(
                                    kept.from(),
                                    0.5,
                                    -9.5,
                                    Double.NaN,
                                    share * pace,
                                    0,
                                    species.limits,
                                    false);
                    int otherTicks =
                            other == null
                                    ? TOO_LONG
                                    : CurveStep.arrivalTicks(other, species.limits);
                    assertTrue(ticks <= otherTicks + 1, species + " " + ticks + " " + otherTicks);
                }
                // So fast that its circle is far wider, it takes a slower one: that is sooner.
                boolean isWanted = kept.wantedSpeed() == pace;
                assertTrue(species != Species.TYRANNOSAURUS || isWanted == pace <= species.run);
            }
        }
    }

    @Test
    void aPostOnTheStretchBehindTheTurnRefusesThatCurve() {
        Species species = Species.TYRANNOSAURUS;
        Scene open = new Scene(species, species.run);
        open.planner.adopt(path(0, -24), 0);
        open.tickToCurve();
        Curve soonest = open.planner.curve();
        List<Pose> way = play(soonest, species.limits);
        Pose onStretch = way.get(way.size() * 3 / 4);
        assertEquals(way.getLast().yaw(), onStretch.yaw(), 0.02);

        Scene scene = new Scene(species, species.run);
        // Beside the stretch on the outer side, so that a tighter turn leads past it.
        int side = onStretch.x() > 0.5 ? 1 : -1;
        BlockPos post = BlockPos.containing(onStretch.x() + 1.4 * side, 0, onStretch.z());
        scene.body.posts.add(post);
        assertTrue(scene.body.overlaps(onStretch, 0.2));
        scene.planner.adopt(path(0, -24), 0);
        scene.tickToCurve();
        Curve kept = scene.planner.curve();
        assertNotEquals(soonest.wantedSpeed(), kept.wantedSpeed());
        for (Pose pose : play(kept, species.limits)) {
            assertFalse(scene.body.overlaps(pose, scene.planner.room()));
        }
    }

    @Test
    void aLongCurveIsFinishedOverSeveralTicks() {
        Species species = Species.BRACHIOSAURUS;
        Scene noLimit = new Scene(species, species.stroll, NO_LIMIT, NO_LIMIT);
        noLimit.planner.adopt(path(0, -10), 0);
        assertEquals(1, noLimit.tickToCurve());

        Scene scene = new Scene(species, species.stroll, 64, NO_LIMIT);
        scene.planner.adopt(path(0, -10), 0);
        int ticks = scene.tickToCurve();
        int length = CurveStep.arrivalTicks(scene.planner.curve(), species.limits);
        assertTrue(length > 200, "ticks of the curve: " + length);
        assertEquals((length + 63) / 64, ticks);
        assertEquals(noLimit.planner.curve(), scene.planner.curve());
    }

    /**
     * It faces away from its path beside a pillar, so it goes backward first. No way on leads from
     * the first curve behind that, and the next look begins at the end of the way back: the body
     * goes no step forward before it.
     */
    @Test
    void aWayBackIsWalkedToItsEndBeforeTheCurve() {
        Scene scene = besideAPillar();
        Path path = path(0, 0, 0, 1, -1, 2, -2, 2, -3, 2, -4, 2, -5, 2);
        scene.planner.adopt(path, 0);

        int changes = 0;
        double last = -1;
        for (int tick = 0; tick < 200 && !path.isDone(); tick++) {
            scene.planner.tick();
            double speed = scene.body.pose.speed();
            changes += speed * last < 0 ? 1 : 0;
            last = speed == 0 ? last : speed;
        }
        assertTrue(path.isDone(), "it is only at " + scene.body.pose);
        assertEquals(1, changes, "the changes between backward and forward");
    }

    /**
     * It stopped before a wall in a turn, so it still has its bend. A short way back swings off its
     * line there, and only a whole circle backward would lead to its end: it takes another one.
     */
    @Test
    void aBodyThatStoppedInATurnGoesBackWithNoCircle() {
        for (Species species : Species.values()) {
            for (int yaw = -60; yaw <= 60; yaw += 30) {
                for (int side = -1; side <= 1; side += 2) {
                    double turned = turnBackBeforeAWall(species, Math.toRadians(yaw), side);
                    assertTrue(
                            turned < Math.PI / 2,
                            species + " at " + yaw + " turned " + Math.toDegrees(turned));
                }
            }
        }
    }

    /** Returns how far a body turns while it goes backward, from a stand with its full bend. */
    private static double turnBackBeforeAWall(Species species, double yaw, int side) {
        Scene scene = new Scene(species, species.stroll);
        scene.body.backPace = species.stroll;
        scene.body.halfWidth = 0.7;
        for (int x = -8; x <= 8; x++) {
            scene.body.posts.add(new BlockPos(x, 0, 2));
        }
        scene.body.pose = new Pose(0.5, 0.5, yaw, 0, side / species.limits.radius());
        Path path = path(0, 0, 0, -1, 0, -2, 0, -3, 0, -4, 0, -5, 0, -6, 0, -7, 0, -8, 0, -9);
        scene.planner.adopt(path, 0);

        double turned = 0;
        int ticks = 0;
        while (!path.isDone()) {
            assertTrue(++ticks < TOO_LONG, species + " stands at " + scene.body.pose);
            double before = scene.body.pose.yaw();
            scene.planner.tick();
            boolean goesBack = scene.body.pose.speed() < 0;
            turned += goesBack ? Math.abs(scene.body.pose.yaw() - before) : 0;
        }
        return turned;
    }

    /**
     * The path ends one block beside the goal, as many do, and the body is too near for a turn to
     * there. It walks straight over the goal, and it has arrived: it turns no circle to the end.
     */
    @Test
    void aBodyThatIsNearerToTheGoalThanTheEndOfThePathIsThere() {
        for (Species species : Species.values()) {
            Scene scene = new Scene(species, species.stroll);
            scene.body.pose = new Pose(0.5, 0.5, 0, species.stroll, 0);
            scene.route.goalAt = new BlockPos(0, 0, 2);
            Path path = path(0, 0, 0, 1, 1, 2);
            scene.planner.adopt(path, 0);

            scene.walk(path);
            Pose end = scene.body.pose;
            assertTrue(Math.hypot(end.x() - 0.5, end.z() - 2.5) < 1, species + " ends at " + end);
            assertTrue(Math.abs(end.yaw()) < Math.PI / 4, species + " turned round to " + end);
        }
    }

    /** A new path or another order comes on its way back: that way ends as it was planned. */
    @Test
    void nothingBreaksAWayBackOff() {
        for (boolean isNewOrder : new boolean[] {false, true}) {
            Scene scene = besideAPillar();
            Path path = path(0, 0, 0, 1, -1, 2, -2, 2, -3, 2, -4, 2, -5, 2);
            Path next = isNewOrder ? path : path(0, 0, 0, 1, -1, 2, -2, 2, -3, 2, -4, 2, -5, 2);
            scene.planner.adopt(path, 0);
            while (scene.body.pose.speed() > -0.1) {
                scene.planner.tick();
            }
            if (isNewOrder) {
                scene.progress.begin("other target", null, new BlockPos(0, 0, 40), 1);
            }
            boolean isTaken = isNewOrder;
            int starts = 1;
            double last = -1;
            for (int tick = 0; tick < 200 && !next.isDone(); tick++) {
                boolean isBackingOut = scene.planner.isBackingOut();
                boolean goesBack = scene.body.pose.speed() < 0;
                assertTrue(isBackingOut || !goesBack, "it goes backward with no reason");
                if (!isTaken) {
                    isTaken = scene.planner.adopt(next, 0);
                    assertEquals(!isBackingOut, isTaken, "the new path");
                }
                scene.planner.tick();
                double speed = scene.body.pose.speed();
                starts += speed < 0 && last >= 0 ? 1 : 0;
                last = speed;
            }
            assertTrue(next.isDone(), "it is only at " + scene.body.pose);
            assertEquals(1, starts, "its ways back");
        }
    }

    /**
     * It goes back from a wall for the turn to the one place of its path, and a push takes its room
     * beside a post. It ends its way back and comes to its goal, one that stands or one that moves.
     */
    @Test
    void aBodyPushedOnItsWayBackStillComesToItsGoal() {
        for (double goalSpeed : new double[] {0, -0.05, 0.05}) {
            Species species = Species.GALLIMIMUS;
            Scene scene = new Scene(species, species.stroll);
            scene.body.setBody(0.7, 0.1296);
            scene.body.pose = new Pose(1.08, 0.5, 0, 0, 0);
            scene.route.stopDistance = 0.5;
            scene.route.goalSpeedZ = goalSpeed;
            for (int x = -8; x <= 8; x++) {
                scene.body.posts.add(new BlockPos(x, 0, 2));
            }
            scene.body.posts.add(new BlockPos(2, 0, -2));
            Path path = path(0, -12);
            scene.planner.adopt(path, 0);
            for (int tick = 0; scene.body.pose.speed() > -0.05; tick++) {
                assertTrue(tick < TOO_LONG, "it does not go back");
                scene.planner.tick();
            }
            scene.body.push(0.05, 0);

            int starts = 1;
            double last = -1;
            for (int tick = 0; tick < 400 && !path.isDone(); tick++) {
                scene.planner.tick();
                double speed = scene.body.pose.speed();
                starts += speed < 0 && last >= 0 ? 1 : 0;
                last = speed;
                assertFalse(scene.body.overlaps(scene.body.pose, 0), "in " + scene.body.pose);
            }
            assertTrue(path.isDone(), "it is only at " + scene.body.pose);
            assertEquals(1, starts, "its ways back");
        }
    }

    /** It is 0.7 beside its line and half a block before the wall over which it will jump. */
    @Test
    void aBodyBesideItsLineGoesBackOnceAndLinesUp() {
        Species species = Species.VELOCIRAPTOR;
        Scene scene = new Scene(species, 0.11);
        scene.body.backPace = 0.13;
        scene.body.halfWidth = 0.335;
        scene.body.pose = new Pose(1.2, 1.96, 0, 0, 0);
        for (int x = -4; x <= 4; x++) {
            scene.body.posts.add(new BlockPos(x, 0, 3));
        }
        scene.route.passPoint = new BlockPos(0, 0, 2);
        scene.route.takeOff = scene.route.passPoint;
        scene.route.lineYaw = 0;
        Path path = path(1, 1, 0, 2, 0, 4);
        scene.planner.adopt(path, 0);

        int changes = 0;
        double last = -1;
        for (int tick = 0; tick < 200 && !isAtTheTakeOff(scene.body.pose); tick++) {
            scene.planner.tick();
            double speed = scene.body.pose.speed();
            changes += speed * last < 0 ? 1 : 0;
            last = speed == 0 ? last : speed;
        }
        assertTrue(isAtTheTakeOff(scene.body.pose), "it is only at " + scene.body.pose);
        assertEquals(1, changes, "the changes between backward and forward");
        assertEquals(List.of(), scene.route.failed);
    }

    /**
     * It is 1.2 beside the middle of a gap 3 wide, too near to line up, and may not go backward. A
     * straight way leads through at a slant.
     */
    @Test
    void aBodyWithNoRoomToLineUpWithAGapGoesThroughAsItCan() {
        Scene scene = new Scene(Species.TYRANNOSAURUS, Species.TYRANNOSAURUS.stroll);
        scene.body.halfWidth = 0.78;
        scene.body.pose = new Pose(1.7, 2, 0, 0, 0);
        for (int x = -10; x <= 10; x++) {
            if (Math.abs(x) > 1) {
                scene.body.posts.add(new BlockPos(x, 0, 8));
            }
        }
        scene.route.passPoint = new BlockPos(0, 0, 5);
        scene.route.lineYaw = 0;
        scene.route.isGap = true;
        Path path = path(1, 2, 0, 3, 0, 4, 0, 5, 0, 7, 0, 9, 0, 12, 0, 15);
        scene.planner.adopt(path, 0);

        for (int tick = 0; tick < 300 && !path.isDone(); tick++) {
            scene.planner.tick();
        }

        assertTrue(path.isDone(), "it is only at " + scene.body.pose);
        assertEquals(List.of(), scene.route.failed);
    }

    private static boolean isAtTheTakeOff(Pose pose) {
        return WalkPlanner.isOnLine(pose, 0.5, 2.5, 0) && pose.z() > 1.9;
    }

    private static Scene besideAPillar() {
        Species species = Species.VELOCIRAPTOR;
        Scene scene = new Scene(species, species.stroll);
        scene.body.backPace = species.stroll;
        scene.body.halfWidth = 0.335;
        scene.body.pose = new Pose(0.71, 0.73, Math.toRadians(138), 0, 0);
        scene.body.posts.add(new BlockPos(-1, 0, 0));
        scene.body.posts.add(new BlockPos(-1, 0, 1));
        return scene;
    }

    /** The same place, while other ends of its walk are left to which it may get forward. */
    @Test
    void itGoesBackwardForAnEndOnlyWhenItMay() {
        for (boolean mayGoBack : new boolean[] {true, false}) {
            Scene scene = besideAPillar();
            scene.route.mayGoBack = mayGoBack;
            scene.planner.adopt(path(0, 0, 0, 1, -1, 2, -2, 2, -3, 2, -4, 2, -5, 2), 0);
            boolean hasGoneBack = false;
            for (int tick = 0; tick < 200; tick++) {
                scene.planner.tick();
                hasGoneBack |= scene.body.pose.speed() < 0;
            }
            assertEquals(mayGoBack, hasGoneBack);
        }
    }

    /** The goal lies on a bridge right over the body: the walk leads round to it. */
    @Test
    void aPlaceAtAnotherHeightIsNoPlaceToRunAt() {
        Species species = Species.VELOCIRAPTOR;
        Scene scene = new Scene(species, species.stroll);
        Path path = path(0, 0, 0, 1, 0, 2, 0, 3, 0, 4, 0, 5, 1, 5, 1, 4, 1, 3, 1, 2);
        for (int z = 2; z <= 5; z++) {
            scene.route.bridge.add(new BlockPos(1, 0, z));
        }
        scene.planner.adopt(path, 0);
        scene.tickToCurve();
        assertEquals(0.5, scene.planner.curve().placeX(), TINY);
        assertTrue(scene.planner.curve().placeZ() > 0.5);
    }

    /** With so few tests in a tick no long part of its way is free yet. */
    @Test
    void whileItTestsItBrakesSafely() {
        Species species = Species.BRACHIOSAURUS;
        Scene scene = new Scene(species, species.stroll, 8, NO_LIMIT);
        scene.body.pose = new Pose(0.5, 0.5, 0, species.stroll, 0.1);
        scene.planner.adopt(path(0, -20), 0);
        double speed = species.stroll;
        scene.planner.tick();
        while (scene.planner.curve() == null) {
            assertEquals(0, scene.body.drivenSpeed);
            assertEquals(0.1, scene.body.drivenBend, TINY);
            assertEquals(speed - species.limits.brake(), scene.body.pose.speed(), TINY);
            speed = scene.body.pose.speed();
            scene.planner.tick();
        }
        assertTrue(scene.body.drives > 2);

        // A step of the braking that is not free is not made.
        Scene atAWall = new Scene(species, species.stroll);
        atAWall.body.pose = new Pose(0.5, 0.5, 0, species.stroll, 0);
        atAWall.body.posts.add(new BlockPos(0, 0, 2));
        atAWall.body.push(0, 0.45);
        atAWall.planner.adopt(path(0, -20), 0);
        atAWall.planner.tick();
        assertEquals(1, atAWall.body.halts);
        assertEquals(0, atAWall.body.drives);
    }

    /**
     * A body that runs gets a new path. The test of the whole way takes some ticks, and a light
     * body would stand by then: it walks the part that is free, and the same way after it.
     */
    @Test
    void aBodyThatMovesWalksTheFreePartOfItsWayWhileTheRestIsTested() {
        for (Species species : new Species[] {Species.GALLIMIMUS, Species.TYRANNOSAURUS}) {
            Scene scene = new Scene(species, species.stroll, 40, NO_LIMIT);
            scene.body.pose = new Pose(0.5, 0.5, 0, species.stroll, 0);
            scene.planner.adopt(path(12, 14), 0);
            scene.planner.tick();
            assertNotNull(scene.planner.curve(), species.name());
            for (int i = 0; i < 40; i++) {
                scene.planner.tick();
                assertEquals(species.stroll, scene.body.pose.speed(), TINY);
            }

            // With a block on the rest of its way it comes round that, or stands before it.
            Scene closed = new Scene(species, species.stroll, 40, NO_LIMIT);
            closed.body.pose = new Pose(0.5, 0.5, 0, species.stroll, 0);
            closed.body.posts.add(new BlockPos(9, 0, 10));
            closed.planner.adopt(path(12, 14), 0);
            for (int i = 0; i < 200; i++) {
                closed.planner.tick();
                assertFalse(closed.body.overlaps(closed.body.pose, 0));
            }
        }
    }

    /** Its lane lies a block beside it: it is on the line of the lane at the entrance. */
    @Test
    void aBodyShiftsIntoALaneBesideItWithNoStop() {
        Species species = Species.VELOCIRAPTOR;
        Scene scene = new Scene(species, species.stroll);
        scene.body.halfWidth = 0.335;
        for (int z = 7; z < 16; z++) {
            scene.body.posts.add(new BlockPos(0, 0, z));
            scene.body.posts.add(new BlockPos(2, 0, z));
        }
        Path path = path(0, 0, 0, 1, 0, 2, 0, 3, 0, 4, 0, 5, 1, 6, 1, 7, 1, 8, 1, 9, 1, 10, 1, 11);
        scene.planner.adopt(path, 0);
        int start = scene.tickToCurve();
        // At most 5 ticks of the look are with the free room, for which the lane is too narrow.
        assertTrue(start <= 12, "it stood for " + start + " ticks");
        while (!path.isDone()) {
            scene.planner.tick();
            assertTrue(scene.body.drivenSpeed > 0, () -> "it stops at " + scene.body.pose);
        }
    }

    /**
     * The goal lies half a block beside its heading, and nearer than a turn on its circle needs. It
     * ends its walk beside the goal, and makes no loop of a whole circle to come onto it.
     */
    @Test
    void aWalkMayEndBesideAGoalThatNoTurnReaches() {
        Species species = Species.TYRANNOSAURUS;
        Scene scene = new Scene(species, species.stroll);
        scene.body.pose = new Pose(1, 0.5, 0, 0, 0);
        Path path = path(0, 0, 0, 1, 0, 2);
        scene.route.besideGoal = 1;
        scene.planner.adopt(path, 0);
        scene.walk(path);
        assertEquals(0, scene.body.pose.yaw(), TINY);
        assertEquals(2.5, scene.body.pose.z(), 0.3);

        // With room for a small turn it comes onto its goal.
        Scene far = new Scene(species, species.stroll);
        far.body.pose = new Pose(1, 0.5, 0, 0, 0);
        far.route.besideGoal = 1;
        Path longPath = path(0, 0, 0, 14);
        far.planner.adopt(longPath, 0);
        far.walk(longPath);
        assertEquals(0.5, far.body.pose.x(), 0.3);
    }

    /**
     * The search ends as soon as the footprint of the body holds the goal, here a block before it.
     * Beside that end the body would be 1.57 blocks from the goal.
     */
    @Test
    void aWalkEndsNoFartherBesideItsPathThanTheGoalAllows() {
        Species species = Species.TYRANNOSAURUS;
        Scene scene = new Scene(species, species.stroll);
        scene.body.setBody(0.78, 0);
        scene.route.besideGoal = 0.78;
        Path path =
                new Path(
                        List.of(new Node(0, 0, 0), new Node(3, 0, 0)), new BlockPos(4, 0, 0), true);
        scene.planner.adopt(path, 0);
        scene.walk(path);
        Pose end = scene.body.pose;
        assertTrue(Math.hypot(end.x() - 4.5, end.z() - 0.5) < 1.28, () -> "it ends at " + end);
    }

    /**
     * The look cut the curve at other places. Between two far cuts a corner of a long body reaches
     * deeper beside a wall than on its way.
     */
    @Test
    void aPartOfItsCurveIsFreeWhenEachOfItsStepsIs() {
        Scene scene = new Scene(Species.BRACHIOSAURUS, Species.BRACHIOSAURUS.stroll);
        scene.body.interval = 0.6;
        scene.planner.adopt(straight(20), 0);
        scene.tickToCurve();
        Curve curve = scene.planner.curve();
        scene.body.longestFree = 1.01 * Species.BRACHIOSAURUS.stroll;
        for (int tick = 0; tick < 100; tick++) {
            scene.planner.tick();
            assertEquals(curve, scene.planner.curve(), "the curve in tick " + tick);
        }
        assertEquals(Species.BRACHIOSAURUS.stroll, scene.body.pose.speed(), 1.0E-6);
    }

    @Test
    void aPushedBodyChecksItsCurveAgainHoweverSmallThePush() {
        Species species = Species.TRICERATOPS;
        for (double push : new double[] {0.001, 0.3}) {
            Scene scene = new Scene(species, species.stroll);
            Path path = path(0, 30);
            scene.planner.adopt(path, 0);
            for (int i = 0; i < 10 || scene.planner.curve() == null; i++) {
                scene.planner.tick();
            }
            Curve kept = scene.planner.curve();
            scene.planner.tick();
            assertEquals(kept, scene.planner.curve());

            scene.body.push(push, 0);
            Pose real = scene.body.pose;
            int before = scene.body.tests;
            scene.planner.tick();
            // Its way is free as far as it needs to brake, so it goes on while the rest is tested.
            assertTrue(scene.body.tests - before >= WalkPlanner.TESTS_PER_TICK);
            assertEquals(real, scene.planner.curve().from());
            assertTrue(scene.body.pose.speed() >= real.speed());
        }

        // The rest of the curve now meets a post: it is not walked, the look finds another one.
        Scene beside = new Scene(species, species.stroll);
        beside.body.posts.add(new BlockPos(2, 0, 8));
        beside.planner.adopt(path(0, 12, 0, 13), 0);
        for (int i = 0; i < 30 || beside.planner.curve() == null; i++) {
            beside.planner.tick();
        }
        beside.body.push(0.4, 0);
        for (int i = 0; i < 400; i++) {
            beside.planner.tick();
            assertFalse(beside.body.overlaps(beside.body.pose, 0));
        }
    }

    @Test
    void aCurveInDoubtThatIsClosedIsNoFailedCorner() {
        Species species = Species.TRICERATOPS;
        Scene scene = new Scene(species, species.stroll);
        scene.planner.adopt(path(0, 30), 0);
        for (int i = 0; i < 30 || scene.planner.curve() == null; i++) {
            scene.planner.tick();
        }
        scene.body.push(0.1, 0);
        scene.body.posts.add(BlockPos.containing(0, 0, scene.body.pose.z() + 2.5));
        scene.planner.tick();
        assertNull(scene.planner.curve());
        assertTrue(scene.route.failed.isEmpty());
    }

    @Test
    void aLookThatEndsAfterTheBodyMovedIsWorkedOutFromTheNewPose() {
        Species species = Species.BRACHIOSAURUS;
        Scene scene = new Scene(species, species.stroll, 8, NO_LIMIT);
        scene.body.pose = new Pose(0.5, 0.5, 0, species.stroll, 0);
        scene.planner.adopt(path(0, -20), 0);
        Pose before = scene.body.pose;
        while (scene.planner.curve() == null) {
            before = scene.body.pose;
            scene.planner.tick();
        }
        assertTrue(before.z() > 0.6, "it moved to " + before.z());
        assertEquals(before, scene.planner.curve().from());
        assertEquals(scene.body.drivenSpeed, scene.body.pose.speed(), TINY);

        // A block that came meanwhile, right before it: the finished curve is not used.
        Scene closed = new Scene(species, species.stroll, 8, NO_LIMIT);
        closed.body.pose = new Pose(0.5, 0.5, 0, species.stroll, 0);
        closed.planner.adopt(path(0, -20), 0);
        for (int i = 1; i < scene.body.drives; i++) {
            closed.planner.tick();
        }
        assertNull(closed.planner.curve());
        closed.body.posts.add(BlockPos.containing(0, 0, closed.body.pose.z() + 1.5));
        closed.planner.tick();
        assertNull(closed.planner.curve());
    }

    @Test
    void aNearestIndexThatSkipsAPassPointIsNotAdopted() {
        Species species = Species.VELOCIRAPTOR;
        Scene scene = new Scene(species, species.stroll);
        scene.body.pose = new Pose(0.5, 4.5, 0, 0, 0);
        scene.route.passPoint = new BlockPos(0, 0, 6);
        scene.route.lineYaw = 0;
        Path path = straight(12);
        assertTrue(scene.planner.adopt(path, 8));
        assertEquals(6, path.getNextNodeIndex());

        // With no pass point before it, the shortcut is taken.
        assertTrue(scene.planner.adopt(straight(12), 5));

        // Where the way to the pass point is not free either, the path is not used.
        scene.body.posts.add(new BlockPos(0, 0, 6));
        Path closed = straight(12);
        assertFalse(scene.planner.adopt(closed, 8));
        assertEquals(0, closed.getNextNodeIndex());
    }

    @Test
    void aShortcutIsOnlyTakenWhereTheBodyCanGoThere() {
        Species species = Species.VELOCIRAPTOR;
        Scene scene = new Scene(species, species.stroll);
        scene.body.posts.add(new BlockPos(0, 0, 3));
        assertFalse(scene.planner.adopt(straight(12), 5));
        scene.body.posts.clear();
        assertTrue(scene.planner.adopt(straight(12), 5));
    }

    @Test
    void oneThatSkipsTheApproachOfAClosureIsNotAdopted() {
        Species species = Species.VELOCIRAPTOR;
        Scene scene = new Scene(species, species.stroll);
        AABB space = new AABB(0, 0, 0, 1, 1, 1);
        scene.progress.close(
                new Closure(
                        new BlockPos(0, 0, 3),
                        -1,
                        new BlockPos(0, 0, 4),
                        new BlockPos(0, 0, 5),
                        space));
        assertFalse(scene.planner.adopt(straight(12), 0));
        assertFalse(scene.planner.adopt(straight(12), 4));
        assertFalse(scene.planner.adopt(straight(12), 5));
        assertTrue(scene.planner.adopt(straight(12), 6));

        // The first step is closed for the way that the body faces.
        scene.progress.close(
                new Closure(null, 0, new BlockPos(0, 0, 0), new BlockPos(1, 0, 0), space));
        assertFalse(scene.planner.adopt(path(0, 0, 1, 0, 2, 0), 0));
        scene.body.pose = new Pose(0.5, 0.5, -Math.PI / 2, 0, 0);
        assertTrue(scene.planner.adopt(path(0, 0, 1, 0, 2, 0), 0));
    }

    @Test
    void aLineUpIsReleasedWhenThePathChanges() {
        Species species = Species.VELOCIRAPTOR;
        Scene scene = new Scene(species, species.stroll);
        scene.route.passPoint = new BlockPos(4, 0, 10);
        scene.route.lineYaw = 0;
        Path path = path(0, 0, 4, 10, 4, 20);
        scene.planner.adopt(path, 0);
        scene.tickToCurve();
        assertTrue(scene.planner.isLiningUp());
        assertTrue(scene.planner.adopt(path(0, 0, 0, 20), 0));
        assertFalse(scene.planner.isLiningUp());
        scene.tickToCurve();
        assertFalse(scene.planner.isLiningUp());

        // The passage closes: its place is a pass point no more.
        path.setNextNodeIndex(0);
        assertTrue(scene.planner.adopt(path, 0));
        scene.tickToCurve();
        assertTrue(scene.planner.isLiningUp());
        scene.route.passPoint = null;
        scene.tickToCurve();
        assertFalse(scene.planner.isLiningUp());
    }

    @Test
    void aPassPointIsCrossedOnItsLine() {
        for (Species species : Species.values()) {
            Scene scene = new Scene(species, species.stroll);
            scene.route.passPoint = new BlockPos(9, 0, 20);
            scene.route.lineYaw = -Math.PI / 2;
            Path path = path(0, 0, 0, 10, 9, 20, 30, 20);
            scene.planner.adopt(path, 0);
            for (int ticks = 0; path.getNextNodeIndex() < 3; ticks++) {
                assertTrue(ticks < TOO_LONG, species.name());
                scene.planner.tick();
            }
            // It moved on in this tick from the pose before the step: hold one step more.
            assertEquals(scene.route.lineYaw, scene.body.pose.yaw(), 0.08, species.name());
            assertEquals(20.5, scene.body.pose.z(), 0.3, species.name());
            scene.walk(path);
        }
    }

    /**
     * It runs to a gap whose way through was free, and then something comes to stand behind it: in
     * the way through, or farther on along the straight path. The body cannot turn there, so it has
     * to begin its braking before the gap.
     */
    @Test
    void itBrakesForWhatStandsBehindAPassPoint() {
        Species species = Species.TYRANNOSAURUS;
        for (boolean isFartherOn : new boolean[] {false, true}) {
            Scene scene = new Scene(species, species.run);
            scene.route.passPoint = new BlockPos(0, 0, 20);
            scene.route.lineYaw = 0;
            scene.route.blocksThrough = isFartherOn ? 3 : 5;
            scene.planner.adopt(straight(40), 0);
            for (int tick = 0; scene.body.pose.z() < 17; tick++) {
                assertTrue(tick < TOO_LONG, () -> "stuck at " + scene.body.pose);
                scene.planner.tick();
            }
            assertEquals(species.run, scene.body.pose.speed(), TINY);

            // It reaches the first one 2.5 blocks behind the gap, and the other one 3.5 blocks.
            scene.body.posts.add(new BlockPos(0, 0, isFartherOn ? 25 : 24));
            for (int tick = 0; scene.body.pose.speed() > 0; tick++) {
                assertTrue(tick < TOO_LONG, () -> "it walks on at " + scene.body.pose);
                scene.planner.tick();
                assertFalse(scene.body.overlaps(scene.body.pose, 0), () -> "in " + scene.body.pose);
            }
            assertEquals(0, scene.body.halts, "it stopped in one tick");
        }
    }

    /** The wall is nearer than the way that the body needs to its stand, but its path turns off. */
    @Test
    void itDoesNotBrakeForAWallBehindTheTurnThatFollowsAPassPoint() {
        Species species = Species.TYRANNOSAURUS;
        Scene scene = new Scene(species, species.run);
        scene.route.passPoint = new BlockPos(0, 0, 20);
        scene.route.lineYaw = 0;
        scene.route.blocksThrough = 3;
        for (int x = -3; x <= 3; x++) {
            scene.body.posts.add(new BlockPos(x, 0, 26));
        }
        scene.planner.adopt(path(0, 0, 0, 20, 0, 24, 10, 24), 0);
        for (int tick = 0; scene.body.pose.z() < 20; tick++) {
            assertTrue(tick < TOO_LONG, () -> "stuck at " + scene.body.pose);
            scene.planner.tick();
        }
        assertEquals(species.run, scene.body.pose.speed(), TINY);
    }

    @Test
    void aPassPointIsNotReachedBesideItsLine() {
        Species species = Species.VELOCIRAPTOR;
        Scene scene = new Scene(species, species.stroll);
        scene.route.passPoint = new BlockPos(0, 0, 6);
        scene.route.lineYaw = 0;
        Path path = path(0, 0, 0, 6, 0, 12);
        scene.planner.adopt(path, 0);
        path.setNextNodeIndex(1);
        // Past it, but 0.7 blocks beside the line. A usual place would count.
        scene.body.pose = new Pose(1.2, 7, 0, 0, 0);
        scene.planner.tick();
        assertEquals(1, path.getNextNodeIndex());
        scene.route.passPoint = null;
        scene.planner.tick();
        assertEquals(2, path.getNextNodeIndex());
    }

    @Test
    void aBlockOnTheCurveDropsIt() {
        Species species = Species.TYRANNOSAURUS;
        Scene scene = new Scene(species, species.run);
        Path path = straight(40);
        scene.planner.adopt(path, 0);
        for (int i = 0; i < 60; i++) {
            scene.planner.tick();
        }
        Curve kept = scene.planner.curve();
        assertNotNull(kept);
        assertEquals(species.run, scene.body.pose.speed(), TINY);

        // It brakes in 5.2 blocks: a block before that is not seen yet, one inside it is.
        double z = scene.body.pose.z();
        double far = z + 9;
        scene.body.posts.add(BlockPos.containing(0, 0, far));
        scene.planner.tick();
        assertEquals(species.run, scene.body.pose.speed(), TINY);
        for (int i = 0; i < 200; i++) {
            double speed = scene.body.pose.speed();
            scene.planner.tick();
            // It brakes in time: it never stops dead before the block.
            assertTrue(scene.body.pose.speed() > speed - 0.02, "stopped dead from " + speed);
            assertFalse(scene.body.overlaps(scene.body.pose, 0));
        }
        assertEquals(0, scene.body.pose.speed());
        assertTrue(scene.body.pose.z() < far);
    }

    @Test
    void aChangedPaceDropsTheCurve() {
        Species species = Species.TYRANNOSAURUS;
        Scene scene = new Scene(species, species.stroll);
        scene.planner.adopt(straight(40), 0);
        scene.tickToCurve();
        scene.route.modifier = 0.5;
        scene.tickToCurve();
        assertEquals(species.stroll / 2, scene.planner.curve().wantedSpeed(), TINY);

        scene.progress.begin("another", null, GOAL.south(30), 5);
        Curve before = scene.planner.curve();
        scene.planner.tick();
        assertNotEquals(before, scene.planner.curve());

        // An animal that must stand brakes.
        for (int i = 0; i < 20; i++) {
            scene.planner.tick();
        }
        scene.route.modifier = 0;
        double speed = scene.body.pose.speed();
        scene.planner.tick();
        assertNull(scene.planner.curve());
        assertTrue(scene.body.pose.speed() < speed);
    }

    @Test
    void itAsksForTheNextBendBeforeItLeavesTheLast() {
        for (Species species : Species.values()) {
            Scene scene = new Scene(species, species.stroll);
            // A wall beside the first stretch: no way leads straight to the second bend.
            for (int z = 0; z < 20; z++) {
                scene.body.posts.add(new BlockPos(3, 0, z));
            }
            Path path = path(0, 0, 0, 25, 25, 50, 50, 50);
            scene.planner.adopt(path, 0);
            scene.tickToCurve();
            Curve first = scene.planner.curve();
            assertEquals(25.5, first.placeZ(), species.name());
            while (scene.planner.curve() != null
                    && scene.planner.curve().placeZ() == first.placeZ()) {
                scene.planner.tick();
            }
            double left = first.placeZ() - scene.body.pose.z();
            int ticks = 0;
            while (!path.isDone()) {
                assertTrue(scene.body.pose.speed() > 0, species.name());
                scene.planner.tick();
                assertTrue(++ticks < TOO_LONG, species.name());
            }
        }
    }

    /** The run-up before a bend ends with the speed that the bend allows, and no step sooner. */
    @Test
    void theArriveSpeedIsInThePlayedCurve() {
        // At its run a Gallimimus turns too wide for a bend behind a wall that ends at its place.
        Species species = Species.GALLIMIMUS;
        Scene scene = new Scene(species, species.run);
        for (int z = 0; z < 22; z++) {
            scene.body.posts.add(new BlockPos(3, 0, z));
        }
        scene.planner.adopt(path(0, 24, 8, 24), 0);
        for (int ticks = 0; scene.planner.turn() == null; ticks++) {
            assertTrue(ticks < 60, "no bend is planned");
            scene.planner.tick();
        }
        Curve runUp = scene.planner.curve();
        Curve bend = scene.planner.turn();
        assertEquals(species.run, runUp.wantedSpeed(), TINY);
        assertTrue(runUp.arriveSpeed() < 0.75 * species.run, "arrives at " + runUp.arriveSpeed());
        assertEquals(runUp.arriveSpeed(), bend.wantedSpeed(), TINY);
        Pose end = play(runUp, species.limits).getLast();
        assertEquals(runUp.arriveSpeed(), end.speed(), species.limits.brake());
        assertEquals(bend.from().x(), end.x(), TINY);
        assertEquals(bend.from().z(), end.z(), TINY);
        assertEquals(8.5, bend.placeX());
        assertEquals(24.5, bend.placeZ());
    }

    @Test
    void itStandsAtTheStopDistanceAndKeepsUpWithPrey() {
        Species species = Species.TYRANNOSAURUS;
        Scene scene = new Scene(species, species.stroll);
        scene.route.stopDistance = 3;
        Path path = path(12, -10);
        scene.planner.adopt(path, 0);
        scene.walk(path);
        Pose end = scene.body.pose;
        double x = 12.5 - end.x();
        double z = -9.5 - end.z();
        assertEquals(3, Math.hypot(x, z), 0.1);
        assertTrue(end.speed() < 0.03, "speed " + end.speed());
        // It faces its goal.
        assertEquals(0, Math.sin(Math.atan2(-x, z) - end.yaw()), 0.03);

        Scene hunt = new Scene(species, species.run);
        hunt.route.stopDistance = 3;
        hunt.route.goalSpeedZ = 0.2;
        hunt.planner.adopt(path(0, 30), 0);
        hunt.tickToCurve();
        assertEquals(0.2, hunt.planner.curve().arriveSpeed(), 1.0E-3);
        assertEquals(27.5, hunt.planner.curve().placeZ(), 1.0E-3);
    }

    @Test
    void aHatchlingAimsOnlyInsideItsHome() {
        Species species = Species.VELOCIRAPTOR;
        Scene scene = new Scene(species, species.stroll);
        scene.body.homeBlocks = 8;
        scene.planner.recordLooks(true);
        scene.planner.adopt(straight(12), 0);
        scene.tickToCurve();
        assertTrue(scene.planner.curve().placeZ() <= 8);
        assertEquals(
                LookRecord.Refusal.Reason.NOT_AT_HOME,
                scene.planner.looks().refusals().getFirst().reason());

        Scene adult = new Scene(species, species.stroll);
        adult.planner.adopt(straight(12), 0);
        adult.tickToCurve();
        assertTrue(adult.planner.curve().placeZ() > 8);
    }

    @Test
    void withNoCurveAtEitherMarginTheCornerFails() {
        Species species = Species.TRICERATOPS;
        Scene scene = new Scene(species, species.stroll);
        Path path = path(0, -2, 0, 0, 12, 0);
        scene.planner.adopt(path, 0);
        path.setNextNodeIndex(2);
        for (int z = -1; z <= 4; z++) {
            scene.body.posts.add(new BlockPos(-2, 0, z));
            scene.body.posts.add(new BlockPos(2, 0, z));
        }
        scene.body.posts.add(new BlockPos(0, 0, 4));
        scene.planner.recordLooks(true);
        int ticks = 0;
        while (scene.route.failed.isEmpty()) {
            scene.planner.tick();
            assertNull(scene.planner.curve());
            assertTrue(++ticks < TOO_LONG);
        }
        Closure way = scene.route.failed.getFirst();
        assertEquals(new BlockPos(0, 0, -2), way.from());
        assertEquals(0, way.heading());
        assertEquals(new BlockPos(0, 0, 0), way.corner());
        assertEquals(new BlockPos(12, 0, 0), way.to());
        List<LookRecord.Refusal> refusals = scene.planner.looks().refusals();
        assertEquals(0.2, refusals.getFirst().margin());
        assertEquals(0, refusals.getLast().margin());

        // In a lane with only 0.1 blocks on each side it goes on, with no room.
        Scene lane = new Scene(species, species.stroll);
        lane.body.halfWidth = 1.4;
        for (int z = 0; z <= 12; z++) {
            lane.body.posts.add(new BlockPos(-2, 0, z));
            lane.body.posts.add(new BlockPos(2, 0, z));
        }
        lane.planner.adopt(straight(12), 0);
        lane.tickToCurve();
        assertEquals(0, lane.planner.room());
        assertTrue(lane.route.failed.isEmpty());
    }

    /** While another one goes back for it, a body that walks stops, and walks on after that. */
    @Test
    void aBodyThatStopsForAnotherOneTakesNoNewWay() {
        Scene scene = new Scene(Species.TRICERATOPS, Species.TRICERATOPS.stroll);
        scene.planner.adopt(straight(40), 0);
        while (scene.body.pose.speed() < Species.TRICERATOPS.stroll) {
            scene.planner.tick();
        }
        while (scene.body.pose.speed() > 0) {
            double speed = scene.body.pose.speed();
            scene.planner.brakeAnew();
            assertTrue(scene.body.pose.speed() < speed, "it walks on");
            assertNull(scene.planner.curve());
        }
        assertEquals(0, scene.body.halts, "it stopped in one tick");
        scene.tickToCurve();
    }

    @Test
    void aBlockedBodySlidesIntoItsLaneAndDoesNotTurn() {
        Scene scene = new Scene(Species.TRICERATOPS, Species.TRICERATOPS.stroll);
        scene.planner.adopt(straight(12), 1);
        scene.body.pose = new Pose(0.504, 0.5, 0, 0, 0);
        scene.body.isBlocked = true;
        scene.body.pace = 0;
        scene.planner.tick();
        assertEquals(0.5, scene.body.pose.x(), TINY);
        assertEquals(0, scene.body.pose.yaw());

        // By a hair at a time, and not from farther than a quarter block.
        scene.body.push(0.1, 0);
        scene.planner.tick();
        assertEquals(0.58, scene.body.pose.x(), TINY);
        scene.body.push(0.3, 0);
        scene.planner.tick();
        assertEquals(0.88, scene.body.pose.x(), TINY);
    }

    /**
     * It goes straight on half a block beside its lane, and the end of a wall stops its side by a
     * hair that no test of its way sees. A wall in its way it does not go round like that.
     */
    @Test
    void aBodyThatTheEndOfAWallStopsSlidesPastItWhereverItsLaneIs() {
        for (int side = -1; side <= 1; side += 2) {
            for (double inside : new double[] {0.0002, 0.0049, 0.01}) {
                Scene scene = new Scene(Species.TRICERATOPS, Species.TRICERATOPS.stroll);
                scene.planner.adopt(straight(12), 1);
                scene.body.pace = 0;
                scene.body.posts.add(new BlockPos(2 * side, 0, 3));
                // Its half width is 1, and the near side of the post is 1.5 beside the lane.
                double x = 0.5 + side * (0.5 + inside);
                scene.body.pose = new Pose(x, 2, 0, 0, 0);
                scene.planner.tick();
                assertEquals(x, scene.body.pose.x(), "nothing stopped it");

                scene.body.isStopped = true;
                scene.planner.tick();
                boolean isPast = inside < 0.005;
                assertEquals(isPast ? 1 : 0, scene.body.slides, "from " + inside + " inside");
                assertEquals(isPast, scene.body.hasRoomAt(0, 0.5));
                assertEquals(x, scene.body.pose.x(), 0.0052);
                assertEquals(0, scene.body.pose.yaw());
                assertEquals(0, scene.body.pose.speed());

                // Once is enough.
                scene.planner.tick();
                assertEquals(isPast ? 1 : 0, scene.body.slides, "again");
            }
        }
    }

    @Test
    void aBodyThatLinesUpDoesNotSlide() {
        Species species = Species.TRICERATOPS;
        Scene scene = new Scene(species, species.stroll);
        scene.route.passPoint = new BlockPos(0, 0, 20);
        scene.route.lineYaw = 0;
        scene.planner.adopt(path(0, 0, 0, 20, 0, 30), 0);
        scene.tickToCurve();
        assertTrue(scene.planner.isLiningUp());
        scene.body.push(0.1, 0);
        scene.body.isBlocked = true;
        scene.planner.tick();
        assertEquals(0, scene.body.slides);
    }

    @Test
    void aDirectRequestIsWalkedWithNoPath() {
        Species species = Species.TRICERATOPS;
        Scene scene = new Scene(species, species.stroll);
        for (int i = 0; i < 300; i++) {
            scene.planner.direct(4.5, 0, 12.5, 1);
            scene.planner.tick();
        }
        assertEquals(4.5, scene.body.pose.x(), 0.1);
        assertEquals(12.5, scene.body.pose.z(), 0.25);
        int drives = scene.body.drives;
        scene.planner.tick();
        assertEquals(drives, scene.body.drives);

        // A place that goes on before the animal does not hold it back.
        Species runner = Species.TYRANNOSAURUS;
        Scene ahead = new Scene(runner, runner.run);
        for (int i = 0; i < 100; i++) {
            ahead.planner.direct(0.5, 0, ahead.body.pose.z() + 4, 1);
            ahead.planner.tick();
        }
        assertEquals(runner.run, ahead.body.pose.speed(), 0.01 * runner.run);
    }

    @Test
    void aCutCornerMovesThePathOn() {
        // It walks straight to the last place, more than 5 blocks beside the first bend.
        Species species = Species.VELOCIRAPTOR;
        Scene scene = new Scene(species, species.stroll);
        Path path = path(0, 0, 0, 10, 10, 10, 20, 10);
        scene.planner.adopt(path, 0);
        while (scene.body.pose.x() < 5) {
            scene.planner.tick();
        }
        assertTrue(scene.body.pose.z() < 5, "at " + scene.body.pose.z());
        assertEquals(2, path.getNextNodeIndex());
    }

    @Test
    void aPlaceFarBesideTheBodyIsNotPassed() {
        Scene scene = new Scene(Species.VELOCIRAPTOR, 0);
        Path path = path(0, 0, 0, 6, 0, 12);
        scene.planner.adopt(path, 0);
        path.setNextNodeIndex(1);
        scene.body.pose = new Pose(5.5, 7, 0, 0, 0);
        scene.planner.tick();
        assertEquals(1, path.getNextNodeIndex());
    }

    @Test
    void theCornerFailsOnlyFromWhereTheBodyStands() {
        Species species = Species.BRACHIOSAURUS;
        Scene scene = new Scene(species, species.stroll);
        scene.body.pose = new Pose(0.5, 0.5, 0, species.stroll, 0);
        for (int z = -3; z <= 5; z++) {
            scene.body.posts.add(new BlockPos(-2, 0, z));
            scene.body.posts.add(new BlockPos(2, 0, z));
        }
        scene.body.posts.add(new BlockPos(0, 0, 5));
        scene.planner.adopt(path(0, -20, 0, -40), 0);
        for (int ticks = 0; scene.route.failed.isEmpty(); ticks++) {
            assertTrue(ticks < TOO_LONG);
            scene.planner.tick();
        }
        assertEquals(0, scene.body.pose.speed());
    }

    @Test
    void aPlacePassedWhileTheLookRanIsNotWalkedBackTo() {
        // One test per tick. The place behind it is tested first and closed, and by then the body
        // rolled past the near one.
        Species species = Species.TYRANNOSAURUS;
        Scene scene = new Scene(species, species.run, 1, NO_LIMIT);
        scene.body.pose = new Pose(0.5, 0.5, 0, species.run, 0);
        for (int x = -3; x <= 3; x++) {
            scene.body.posts.add(new BlockPos(x, 0, 10));
        }
        Path path = path(0, 1, 0, 9, 0, 40);
        scene.planner.adopt(path, 0);
        for (int i = 0; i < 60; i++) {
            scene.planner.tick();
            Curve curve = scene.planner.curve();
            assertTrue(curve == null || curve.placeZ() > curve.from().z());
        }
        assertEquals(1, path.getNextNodeIndex());
    }

    @Test
    void aSteadyPushDoesNotStopIt() {
        Species species = Species.TRICERATOPS;
        for (double push : new double[] {0.0002, 0.01}) {
            Scene scene = new Scene(species, species.stroll);
            Path path = straight(40);
            scene.planner.adopt(path, 0);
            for (int ticks = 0; !path.isDone(); ticks++) {
                assertTrue(ticks < 700, () -> "still at " + scene.body.pose);
                scene.body.push(push, 0);
                scene.planner.tick();
            }
        }
    }
}
