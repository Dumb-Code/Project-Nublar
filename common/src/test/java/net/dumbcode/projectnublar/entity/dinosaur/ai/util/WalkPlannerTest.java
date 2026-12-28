package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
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
        final List<BlockPos> posts = new ArrayList<>();
        Limits limits;
        double pace;
        Pose pose = new Pose(0.5, 0.5, 0, 0, 0);
        private double homeBlocks = Double.POSITIVE_INFINITY;
        private boolean hasOperation;
        private boolean isBlocked;
        private int drives;
        private int halts;
        private int slides;
        int tests;
        private double drivenSpeed;
        private double drivenBend;

        private FakeBody(Species species, double pace) {
            this.limits = species.limits;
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

        @Override
        public boolean isFree(Pose from, Pose to, double margin) {
            this.tests++;
            return !this.overlaps(to, margin);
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
        public boolean isBlocked() {
            return this.isBlocked;
        }

        @Override
        public void slide(double x, double z) {
            this.slides++;
            this.push(x, z);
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
        private @Nullable BlockPos atAnotherHeight;
        double lineYaw;
        private double modifier = 1;
        private double stopDistance;
        private double goalSpeedZ;

        @Override
        public double x(Path path, int index) {
            return path.getNode(index).x + 0.5;
        }

        @Override
        public double z(Path path, int index) {
            return path.getNode(index).z + 0.5;
        }

        @Override
        public double reach(Path path, int index) {
            return 0.5;
        }

        @Override
        public boolean isAtHeight(Path path, int index) {
            return !path.getNodePos(index).equals(this.atAnotherHeight);
        }

        @Override
        public double lineYaw(Path path, int index) {
            return path.getNodePos(index).equals(this.passPoint) ? this.lineYaw : Double.NaN;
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
        private final OrderProgress progress = new OrderProgress();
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
    private static Path straight(int blocks) {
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

    @Test
    void whileItTestsItBrakesSafely() {
        Species species = Species.BRACHIOSAURUS;
        Scene scene = new Scene(species, species.stroll);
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
        Scene scene = new Scene(species, species.stroll);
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
        Scene closed = new Scene(species, species.stroll);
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

    @Test
    void theArriveSpeedIsInThePlayedCurve() {
        // At its run a Gallimimus cannot get from the first place to the second: 8 blocks aside.
        Species species = Species.GALLIMIMUS;
        Scene scene = new Scene(species, species.run);
        scene.body.posts.add(new BlockPos(3, 0, 8));
        scene.planner.adopt(path(0, 24, 8, 24), 0);
        scene.tickToCurve();
        Curve kept = scene.planner.curve();
        assertEquals(0.5, kept.placeX());
        assertEquals(species.run, kept.wantedSpeed(), TINY);
        assertTrue(kept.arriveSpeed() < 0.75 * species.run, "arrives at " + kept.arriveSpeed());
        Pose end = play(kept, species.limits).getLast();
        assertEquals(kept.arriveSpeed(), end.speed(), species.limits.brake());
        assertNotNull(onFrom(end, kept.arriveSpeed(), species));
        assertNull(onFrom(end, species.run, species));
    }

    private static Curve onFrom(Pose end, double speed, Species species) {
        Pose from = new Pose(0.5, 24.5, 0, speed, 0);
        assertEquals(from.yaw(), end.yaw(), 0.03);
        return CurveStep.curveTo(from, 8.5, 24.5, Double.NaN, speed, speed, species.limits, false);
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
                CurveLook.Refusal.Reason.NOT_AT_HOME,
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
        List<CurveLook.Refusal> refusals = scene.planner.looks().refusals();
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

    @Test
    void aLastPlaceAtAnotherHeightFailsItsCorner() {
        for (Species species : Species.values()) {
            Scene scene = new Scene(species, species.stroll);
            scene.route.atAnotherHeight = new BlockPos(0, 0, 12);
            scene.planner.adopt(straight(12), 0);
            for (int ticks = 0; scene.route.failed.isEmpty(); ticks++) {
                assertTrue(ticks < 300, () -> species + " at " + scene.body.pose);
                scene.planner.tick();
            }
            assertEquals(new BlockPos(0, 0, 12), scene.route.failed.getFirst().to());
        }
    }
}
