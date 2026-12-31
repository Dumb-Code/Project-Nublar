package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine.TrunkBox;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.BackOut.Answer;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.BackOut.Trail;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Limits;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * An animal at the closed end of a lane. The lane goes along z, its end is at higher z, and before
 * z 0 the ground is open. The animal looks to its end: yaw 0.
 */
class BackOutTest {
    /** The first row of the end of the lane. */
    private static final int END_Z = 20;

    private static final int WALL_HEIGHT = 8;
    private static final int TOO_LONG = 3000;

    /** The adults, with the numbers of their files. */
    private enum Adult {
        TYRANNOSAURUS(WalkPlannerTest.Species.TYRANNOSAURUS, 1.56F, 4.09, 1.25, -0.26, 1.51, 2.6),
        TRICERATOPS(WalkPlannerTest.Species.TRICERATOPS, 1.45F, 3.46, 1.17, -0.51, 1.67, 1.51),
        BRACHIOSAURUS(WalkPlannerTest.Species.BRACHIOSAURUS, 2.37F, 3.45, 1.69, -1.09, 2.77, 1.66),
        GALLIMIMUS(WalkPlannerTest.Species.GALLIMIMUS, 0.8F, 2.2, 0.82, 0.01, 0.81, 2.59),
        VELOCIRAPTOR(WalkPlannerTest.Species.VELOCIRAPTOR, 0.67F, 1.51, 0.43, -0.15, 0.57, 2.59),
        DILOPHOSAURUS(WalkPlannerTest.Species.DILOPHOSAURUS, 0.94F, 3.24, 1.18, 0.12, 1.07, 2.6);

        private final WalkPlannerTest.Species species;
        private final float width;
        private final BodySpine spine;
        private final double backPace;

        Adult(
                WalkPlannerTest.Species species,
                float width,
                double nose,
                double front,
                double rear,
                double side,
                double backPerSecond) {
            this.species = species;
            this.width = width;
            this.spine =
                    new BodySpine(
                            nose,
                            0,
                            0,
                            0,
                            0,
                            new TrunkBox(front, side, 0.7, 2.5),
                            new TrunkBox(rear, side, 0.7, 2.5));
            this.backPace = backPerSecond / 20;
        }

        /** The width of the narrowest lane that is one block wider than the body. */
        private int lane() {
            return (int) Math.ceil(this.width) + 1;
        }
    }

    /** So far beside its way in a body may go back, in blocks and in radians. */
    private static final double BESIDE_BLOCKS = 0.02;

    private static final double WAY_ANGLE = 0.04;

    /** An adult in a world of blocks, which goes as {@link CurveStep} says. */
    private static final class Walker implements BackOut.Body {
        private Limits limits;
        private final double pace;
        private double backPace;
        private final SweptBodyTest.Animal animal;
        private final SweptBody swept;
        private Pose pose;

        /** Each pose since the start, that one too. */
        private final List<Pose> poses = new ArrayList<>();

        /** Each pose to which the way out asked for a free way. */
        private final List<Pose> tested = new ArrayList<>();

        /** So far something pushes it along z in each tick, in blocks. */
        private double pushed;

        /** An attacker behind it stops it only on its way backward. */
        private boolean isThreatened;

        /** A body stands behind it from this z on; it does not go nearer. */
        private double bodyAtZ = Double.NEGATIVE_INFINITY;

        /** A body stands right before it: no step forward is free. */
        private boolean isBodyAhead;

        private Walker(Adult adult, SweptBodyTest.World world, double x, double z, double yaw) {
            this.limits = adult.species.limits;
            this.pace = adult.species.stroll;
            this.backPace = adult.backPace;
            this.animal = new SweptBodyTest.Animal(world, x, z, adult.width, 2.5F);
            this.animal.spine = adult.spine;
            this.swept = new SweptBody(this.animal);
            this.pose = new Pose(x, z, yaw, 0, 0);
            this.poses.add(this.pose);
        }

        /** Lets the way out drive it until that ends. */
        private Answer run(BackOut backOut) {
            for (int tick = 0; tick < TOO_LONG; tick++) {
                Answer answer = backOut.tick();
                this.push();
                if (answer != Answer.GOES_ON) {
                    return answer;
                }
            }
            throw new AssertionError("it still goes at " + this.pose);
        }

        /** Something that is no step of its own: it does not get into a wall. */
        private void push() {
            Pose at = this.pose;
            Pose to = new Pose(at.x(), at.z() + this.pushed, at.yaw(), at.speed(), at.bend());
            if (this.pushed != 0 && this.swept.isFree(at, to, 0)) {
                this.pose = to;
                this.animal.z = to.z();
            }
        }

        private void moveTo(Pose next) {
            this.pose = next;
            this.animal.x = next.x();
            this.animal.z = next.z();
            this.poses.add(next);
        }

        /** Returns the first pose at which it turns. */
        private Pose curveStart() {
            double yaw = this.poses.getFirst().yaw();
            Pose last = this.poses.getFirst();
            for (Pose now : this.poses) {
                if (now.yaw() != yaw) {
                    return last;
                }
                last = now;
            }
            throw new AssertionError("it never turned");
        }

        /**
         * Returns the first pose of its way forward. It goes backward once and then forward, and it
         * stands only before its first step.
         */
        private int onlyChange() {
            int first = 0;
            for (int i = 1; i < this.poses.size(); i++) {
                double speed = this.poses.get(i).speed();
                boolean hasGone = this.poses.get(i - 1).speed() != 0;
                assertTrue(speed != 0 || !hasGone, "it stands at " + this.poses.get(i));
                assertTrue(speed >= 0 || first == 0, "it goes backward once more");
                first = first == 0 && speed > 0 ? i : first;
            }
            return first;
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
            return false;
        }

        @Override
        public boolean isFree(Pose from, Pose to, double margin) {
            this.tested.add(to);
            return !(this.isBodyAhead && to.speed() > 0) && this.swept.isFree(from, to, margin);
        }

        @Override
        public boolean isStoppedByBody() {
            return this.isBodyAhead;
        }

        @Override
        public void takeBend(double bend) {
            Pose now = this.pose;
            this.pose = new Pose(now.x(), now.z(), now.yaw(), now.speed(), bend);
        }

        @Override
        public boolean hasNoseRoom(Pose pose) {
            return this.swept.hasNoseRoom(pose);
        }

        @Override
        public boolean meetsBody(Pose from, Pose to) {
            return to.z() - this.animal.width() / 2 < this.bodyAtZ;
        }

        @Override
        public boolean leadsIntoWater(Pose from, Pose to) {
            return this.swept.leadsIntoWater(from, to);
        }

        @Override
        public void resetTested() {
            this.swept.resetTested();
        }

        @Override
        public AABB testedBox() {
            return this.swept.testedBox();
        }

        @Override
        public long boxTests() {
            return this.swept.boxTests();
        }

        @Override
        public boolean mayAimAt(double x, double z) {
            return true;
        }

        @Override
        public double fastestStroll() {
            return this.pace;
        }

        @Override
        public boolean isInALane(Pose pose) {
            return false;
        }

        @Override
        public double groundSpeed(double speedModifier) {
            return this.pace * speedModifier;
        }

        @Override
        public double calmPace() {
            return this.pace;
        }

        @Override
        public boolean isInAir() {
            return false;
        }

        @Override
        public double backPace() {
            return this.isThreatened ? 0 : this.backPace;
        }

        @Override
        public boolean isBlocked() {
            return false;
        }

        @Override
        public double interval() {
            return Math.max(this.animal.width() / 4, 0.2);
        }

        @Override
        public boolean slide(double x, double z) {
            return false;
        }

        @Override
        public void drive(double wantedSpeed, double wantedBend, boolean isSprint) {
            // As the control: with a calm step it has the limits of a calm walk.
            this.limits = isSprint ? this.limits : this.limits.calm();
            Pose next = CurveStep.next(this.pose, wantedSpeed, wantedBend, this.limits, isSprint);
            assertTrue(this.swept.isFree(this.pose, next, 0), "it goes into a block at " + next);
            this.moveTo(next);
        }

        @Override
        public void halt() {
            // A body that stands has no bend.
            this.moveTo(new Pose(this.pose.x(), this.pose.z(), this.pose.yaw(), 0, 0));
        }
    }

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** A lane from z 0 to its end, whose first column is x 0. */
    private static SweptBodyTest.World lane(int columns) {
        SweptBodyTest.World world = new SweptBodyTest.World();
        world.fill(-24, -1, -40, 24, -1, END_Z + 1, Blocks.STONE);
        world.fill(-1, 0, 0, -1, WALL_HEIGHT, END_Z, Blocks.STONE);
        world.fill(columns, 0, 0, columns, WALL_HEIGHT, END_Z, Blocks.STONE);
        world.fill(0, 0, END_Z, columns, WALL_HEIGHT, END_Z, Blocks.STONE);
        return world;
    }

    /** An adult in the middle of its lane, right before the end. */
    private static Walker atTheEnd(Adult adult, SweptBodyTest.World world) {
        double z = END_Z - adult.width / 2 - 0.1;
        return new Walker(adult, world, adult.lane() / 2.0, z, 0);
    }

    /** The way on leads to a place far away. */
    private static BackOut.WayOn to(double x, double z) {
        return from -> Math.atan2(from.x() - x, z - from.z());
    }

    private static BackOut begin(Walker walker, Trail trail) {
        BackOut backOut = new BackOut(walker);
        // Its way leads back.
        backOut.begin(trail, from -> from.yaw() + Math.PI);
        return backOut;
    }

    /** In the lane its trunk hits a wall on each curve, also one step before the start. */
    @Test
    void theExitStartsAtTheFirstPoseWhereTheTrunkIsClear() {
        for (Adult adult : Adult.values()) {
            SweptBodyTest.World world = lane(adult.lane());
            Walker walker = atTheEnd(adult, world);
            assertEquals(Answer.IS_OUT, walker.run(begin(walker, new Trail())), adult.name());

            Pose start = walker.curveStart();
            assertTrue(start.z() + adult.spine.noseReach() > 0, adult + ": the nose is out too");
            double before = start.z() + 2 * walker.interval();
            Pose earlier = new Pose(start.x(), before, 0, start.speed(), 0);
            for (int side : new int[] {-1, 1}) {
                assertTrue(
                        hitsAWall(adult, world, earlier, side),
                        adult + " could turn at z " + before + " to side " + side);
            }
        }
    }

    /**
     * The look goes in longer steps than the body, and the trunk of a Brachiosaurus is as wide as
     * its lane. Wherever it stood before, no step of its curve goes into the wall.
     */
    @Test
    void theCurveOutIsFreeInEachStepOfTheBody() {
        for (int i = 0; i < 50; i++) {
            double z = 12 - i * 0.013;
            Walker walker = new Walker(Adult.BRACHIOSAURUS, lane(3), 1.5, z, 0);
            assertEquals(Answer.IS_OUT, walker.run(begin(walker, new Trail())), "from z " + z);
        }
    }

    /**
     * The order of a hunter still lets it sprint when its way out begins. It goes out in a calm
     * walk, so its look must test the steps of one, also in the first tick.
     */
    @Test
    void inTheOrderOfASprintItLooksAtTheStepsOfItsCalmWalk() {
        for (Adult adult : Adult.values()) {
            // On the open ground before the lane.
            Walker calm = new Walker(adult, lane(adult.lane()), adult.lane() / 2.0, -14, 0);
            Walker hunter = new Walker(adult, lane(adult.lane()), adult.lane() / 2.0, -14, 0);
            Limits limits = calm.limits;
            hunter.limits =
                    new Limits(
                            limits.radius(),
                            limits.calmRate(),
                            limits.topRate(),
                            3 * limits.speedUp(),
                            4 * limits.brake(),
                            limits.slowestPace(),
                            limits.speedUp(),
                            limits.brake());
            assertEquals(Answer.IS_OUT, calm.run(begin(calm, new Trail())), adult.name());
            assertEquals(Answer.IS_OUT, hunter.run(begin(hunter, new Trail())), adult.name());
            assertEquals(calm.tested, hunter.tested, adult.name());
        }
    }

    /** Whether a body that turns round from a pose, first backward, comes into a block. */
    private static boolean hitsAWall(Adult adult, SweptBodyTest.World world, Pose from, int side) {
        Walker walker = new Walker(adult, world, from.x(), from.z(), from.yaw());
        Limits limits = adult.species.limits;
        Pose now = new Pose(from.x(), from.z(), from.yaw(), from.speed(), 0);
        boolean isBack = true;
        while (Math.abs(now.yaw()) < 3) {
            // It begins to slow down so that it changes its direction right at that turn.
            double braking = limits.brakingWay(now.speed()) * Math.abs(now.bend());
            isBack &= Math.abs(now.yaw()) + braking < BackOut.BACK_TURN;
            double speed = isBack ? -adult.backPace : adult.species.stroll;
            Pose next = CurveStep.next(now, speed, side / limits.radius(), limits, false);
            if (!walker.isFree(now, next, 0) || !walker.hasNoseRoom(next)) {
                return true;
            }
            now = next;
        }
        return false;
    }

    /** Before the lane there is a wall on one side, so only the curve to the other one is free. */
    @Test
    void bothSidesAreTried() {
        for (Adult adult : Adult.values()) {
            for (int side : new int[] {-1, 1}) {
                SweptBodyTest.World world = lane(adult.lane());
                int wallX = side > 0 ? adult.lane() : -1;
                world.fill(wallX, 0, -30, wallX, WALL_HEIGHT, 0, Blocks.STONE);
                Walker walker = atTheEnd(adult, world);
                assertEquals(Answer.IS_OUT, walker.run(begin(walker, new Trail())), adult.name());
                assertEquals(side, Math.signum(walker.pose.yaw()), adult + ": its turn");
            }
        }
    }

    /** Its way goes on beside it, not behind: it turns no farther than it has to look there. */
    @Test
    void theExitEndsWhereItsWayGoesOn() {
        for (Adult adult : Adult.values()) {
            for (double side : new double[] {-1, 1}) {
                Walker walker = new Walker(adult, lane(adult.lane()), adult.lane() / 2.0, 3, 0);
                double placeX = walker.pose.x() - side * 60;
                double placeZ = walker.pose.z() + 20;
                BackOut backOut = new BackOut(walker);
                backOut.begin(new Trail(), to(placeX, placeZ));
                assertEquals(Answer.IS_OUT, walker.run(backOut), adult.name());

                walker.onlyChange();
                Pose end = walker.pose;
                double yaw = Math.atan2(end.x() - placeX, placeZ - end.z());
                assertEquals(yaw, end.yaw(), 0.2, adult + ": it does not look there");
                assertTrue(yaw * side < Math.PI / 2, adult + " turned round");
            }
        }
    }

    /**
     * A wall before the lane leaves no room for the short turn to its way, but for the round one to
     * the other side. The animal does not back along the whole wall.
     */
    @Test
    void whereItsWayGoesOnBehindAWallItTurnsRound() {
        for (Adult adult : List.of(Adult.TYRANNOSAURUS, Adult.TRICERATOPS, Adult.DILOPHOSAURUS)) {
            SweptBodyTest.World world = lane(adult.lane());
            world.fill(-2, 0, -38, -2, WALL_HEIGHT, 0, Blocks.STONE);
            Walker walker = atTheEnd(adult, world);
            BackOut backOut = new BackOut(walker);
            backOut.begin(new Trail(), to(walker.pose.x() - 60, walker.pose.z() + 20));
            assertEquals(Answer.IS_OUT, walker.run(backOut), adult.name());
            walker.onlyChange();
            assertEquals(-Math.PI, walker.pose.yaw(), 0.02, adult.name());
        }
    }

    /** A rider or a rest holds it: there is no way to look along. */
    @Test
    void aBodyThatIsHeldComesToNoPlaceAndGivesUp() {
        Walker walker = atTheEnd(Adult.TRICERATOPS, lane(3));
        BackOut backOut = begin(walker, new Trail());
        walker.backPace = 0;
        assertFalse(backOut.comesTo(4, 0.5, pose -> true));
        assertEquals(Answer.NO_WAY, backOut.tick());
        assertEquals(1, walker.poses.size(), "it moved");
    }

    /** One turn to one side: tail first, over to forward with no stop, and on with a full bend. */
    @Test
    void theExitIsThreeQuartersOfARadianBackAndTheRestForward() {
        for (Adult adult : Adult.values()) {
            Walker walker = atTheEnd(adult, lane(adult.lane()));
            assertEquals(Answer.IS_OUT, walker.run(begin(walker, new Trail())), adult.name());

            int change = walker.onlyChange();
            Pose lastBack = walker.poses.get(change - 1);
            Pose firstForward = walker.poses.get(change);
            assertEquals(BackOut.BACK_TURN, Math.abs(lastBack.yaw()), 0.03, adult.name());
            assertEquals(Math.PI, Math.abs(walker.pose.yaw()), 0.02, adult.name());
            assertEquals(-0.01, lastBack.speed(), 1.0E-9, adult + ": it slows to the change");
            assertEquals(0.01, firstForward.speed(), 1.0E-9, adult + ": and goes on");
            double fullBend = 1 / adult.species.limits.radius();
            assertEquals(fullBend, Math.abs(firstForward.bend()), 1.0E-9, adult.name());
            assertEquals(lastBack.bend(), firstForward.bend(), 1.0E-9, adult + ": its side");
        }
    }

    /**
     * It walked in round a bend of its smallest circle, and only the ground before the lane has
     * room for its curve out.
     */
    /** It goes by the poses that it had, also when it stopped in the bend itself. */
    @Test
    void roundABendOfTheWayBack() {
        for (Adult adult : Adult.values()) {
            for (int ticks : new int[] {0, 40}) {
                assertGoesBackRoundABend(adult, ticks);
            }
        }
    }

    private static void assertGoesBackRoundABend(Adult adult, int ticksBehindIt) {
        Limits limits = adult.species.limits;
        Trail trail = new Trail();
        List<Pose> way = new ArrayList<>();
        Pose now = new Pose(0.5, -8, 0, adult.species.stroll, 0);
        while (now.z() < 6) {
            now = CurveStep.next(now, adult.species.stroll, 0, limits, false);
            way.add(now);
        }
        while (now.yaw() > -Math.PI / 2) {
            double bend = -1 / limits.radius();
            now = CurveStep.next(now, adult.species.stroll, bend, limits, false);
            way.add(now);
        }
        for (int i = 0; i < ticksBehindIt; i++) {
            now = CurveStep.next(now, adult.species.stroll, 0, limits, false);
            way.add(now);
        }
        way.forEach(trail::note);
        Walker walker = new Walker(adult, tunnel(adult, way), now.x(), now.z(), now.yaw());

        assertEquals(Answer.IS_OUT, walker.run(begin(walker, trail)), adult.name());
        // In the tunnel its nose is still behind z 0.
        walker.poses.stream()
                .filter(pose -> pose.z() > adult.spine.noseReach() + 1.5)
                .forEach(pose -> assertTrue(isNear(way, pose, adult), adult + " left it: " + pose));
        walker.onlyChange();
        assertTrue(walker.pose.z() < 0, adult + " is only at " + walker.pose);
    }

    private static boolean isNear(List<Pose> way, Pose pose, Adult adult) {
        double near = adult.species.stroll / 2 + BESIDE_BLOCKS;
        return way.stream()
                .anyMatch(place ->
                        Math.hypot(place.x() - pose.x(), place.z() - pose.z()) < near
                                && Math.abs(place.yaw() - pose.yaw()) < WAY_ANGLE);
    }

    /** Ways through solid stone behind z 0, half a block wider on each side than the body. */
    private static SweptBodyTest.World tunnel(Adult adult, List<Pose> way) {
        SweptBodyTest.World world = new SweptBodyTest.World();
        world.fill(-24, -1, -40, 30, -1, 30, Blocks.STONE);
        world.fill(-6, 0, 0, 30, 3, 30, Blocks.STONE);
        double room = adult.width / 2 + 0.5;
        for (Pose pose : way) {
            world.fill(
                    (int) Math.floor(pose.x() - room),
                    0,
                    (int) Math.floor(pose.z() - room),
                    (int) Math.floor(pose.x() + room),
                    3,
                    (int) Math.floor(pose.z() + room),
                    Blocks.AIR);
        }
        return world;
    }

    /** In its tunnel the bend has no room for these two. */
    @Test
    void aBendThatItCannotWalkBackwardEndsTheWay() {
        for (Adult adult : List.of(Adult.TYRANNOSAURUS, Adult.BRACHIOSAURUS)) {
            for (double blocks : new double[] {4, 12}) {
                Trail trail = new Trail();
                Walker walker = behindACorner(adult, blocks, trail);
                Pose start = walker.pose;
                assertEquals(Answer.NO_WAY, walker.run(begin(walker, trail)), adult.name());
                assertEquals(0, Math.abs(walker.pose.speed()), adult + " still moves");
                if (blocks < BackOut.LOOK_BLOCKS / 2) {
                    assertEquals(start.x(), walker.pose.x(), 0.2, adult + " went back");
                }
            }
        }
    }

    /**
     * Its trail has a kink, as where it went backward once on its way in. No body turns there on
     * the spot, but where the tunnel has the room it turns in before the kink.
     */
    @Test
    void itTurnsInBeforeAKinkOfItsTrail() {
        for (Adult adult : List.of(Adult.GALLIMIMUS, Adult.VELOCIRAPTOR, Adult.DILOPHOSAURUS)) {
            for (double blocks : new double[] {4, 12}) {
                Trail trail = new Trail();
                Walker walker = behindACorner(adult, blocks, trail);
                assertEquals(Answer.IS_OUT, walker.run(begin(walker, trail)), adult.name());
                walker.onlyChange();
            }
        }
    }

    /**
     * The trail of a Tyrannosaurus round the corner of a lane 6 wide, in which it went backward
     * once: x, z, yaw and bend of each place. The kink lies 4.7 blocks from its end.
     */
    private static final double[] TRAIL_WITH_A_KINK = {
        34.62, 14, 1.572, 0.011, 34.29, 13.998, 1.583, 0.044, 33.96, 13.991, 1.605, 0.077,
        33.631, 13.974, 1.637, 0.11, 33.302, 13.946, 1.681, 0.143, 32.975, 13.901, 1.735, 0.176,
        32.651, 13.836, 1.8, 0.2, 32.333, 13.751, 1.866, 0.2, 32.02, 13.645, 1.932, 0.2,
        31.716, 13.518, 1.998, 0.2, 31.42, 13.372, 2.064, 0.2, 31.135, 13.206, 2.13, 0.2,
        30.861, 13.022, 2.196, 0.2, 30.6, 12.82, 2.262, 0.2, 30.352, 12.602, 2.328, 0.2,
        30.12, 12.367, 2.394, 0.2, 29.904, 12.118, 2.46, 0.2, 29.705, 11.855, 2.526, 0.2,
        29.523, 11.58, 2.592, 0.2, 29.36, 11.293, 2.658, 0.2, 29.216, 10.996, 2.724, 0.2,
        29.092, 10.69, 2.79, 0.2, 28.989, 10.377, 2.856, 0.2, 28.906, 10.057, 2.922, 0.2,
        28.845, 9.733, 2.988, 0.2, 28.596, 9.677, 3.301, 0, 28.641, 9.397, 3.296, -0.028,
        28.687, 9.085, 3.281, -0.06, 28.727, 8.776, 3.256, -0.091, 28.759, 8.448, 3.218, -0.124,
        28.776, 8.119, 3.17, -0.157, 28.776, 7.789, 3.111, -0.19, 28.755, 7.459, 3.045, -0.2,
        28.713, 7.132, 2.979, -0.2, 28.649, 6.808, 2.919, -0.175, 28.568, 6.489, 2.866, -0.15,
        28.471, 6.173, 2.822, -0.126, 28.362, 5.862, 2.786, -0.103, 28.242, 5.554, 2.756, -0.082,
        28.131, 5.288, 2.734, -0.076, 28.019, 5.037, 2.714, -0.076
    };

    /** Only a look past the whole corner, from where it stands, finds the way round the kink. */
    @Test
    void itLooksPastTheCornerBeforeItGoes() {
        SweptBodyTest.World world = new SweptBodyTest.World();
        world.fill(0, -1, -20, 100, -1, 50, Blocks.STONE);
        world.fill(20, 0, 0, 52, WALL_HEIGHT, 20, Blocks.STONE);
        world.fill(25, 0, 2, 30, WALL_HEIGHT, 16, Blocks.AIR);
        world.fill(25, 0, 11, 52, WALL_HEIGHT, 16, Blocks.AIR);
        Trail trail = new Trail();
        for (double x = 51; x > 35; x -= 1.1) {
            trail.note(new Pose(x, 14, Math.PI / 2, 0.1, 0));
        }
        double[] at = TRAIL_WITH_A_KINK;
        for (int i = 0; i < at.length; i += 4) {
            trail.note(new Pose(at[i], at[i + 1], at[i + 2], 0.1, at[i + 3]));
        }
        Walker walker = new Walker(Adult.TYRANNOSAURUS, world, 28, 5, 2.71);

        assertEquals(Answer.IS_OUT, walker.run(begin(walker, trail)));
        walker.onlyChange();
    }

    /** Sets a body behind the right angle of a tunnel, and its trail as if it had turned there. */
    private static Walker behindACorner(Adult adult, double blocks, Trail trail) {
        List<Pose> way = new ArrayList<>();
        for (double z = -8; z < 6; z += 0.1) {
            way.add(new Pose(0.5, z, 0, 0, 0));
        }
        double yaw = -Math.PI / 2;
        for (double x = 0.5; x < 0.5 + blocks; x += 0.1) {
            way.add(new Pose(x, 6, yaw, 0, 0));
        }
        way.forEach(trail::note);
        return new Walker(adult, tunnel(adult, way), 0.5 + blocks, 6, yaw);
    }

    /**
     * It walked up to a wall at a slant, as far as its movement box goes. The front of its trunk is
     * past the middle of the blocks of that wall, and it still gets out of them backward.
     */
    @Test
    void fromAWallBeforeItsNoseItGoesBack() {
        for (Adult adult : Adult.values()) {
            for (double yaw : new double[] {-0.4, -0.25, 0, 0.25, 0.4}) {
                SweptBodyTest.World world = new SweptBodyTest.World();
                world.fill(-24, -1, -40, 24, -1, END_Z + 8, Blocks.STONE);
                world.fill(-24, 0, END_Z, 24, WALL_HEIGHT, END_Z, Blocks.STONE);
                double z = END_Z - Math.ceil(adult.width) / 2;
                Trail trail = new Trail();
                for (double back = 8; back > 0; back -= 0.1) {
                    double x = 0.5 + back * Math.sin(yaw);
                    trail.note(new Pose(x, z - back * Math.cos(yaw), yaw, 0.1, 0));
                }
                Walker walker = new Walker(adult, world, 0.5, z, yaw);

                Answer answer = walker.run(begin(walker, trail));

                assertEquals(Answer.IS_OUT, answer, adult + " with the yaw " + yaw);
            }
        }
    }

    /** It sees that no way leads out, so it does not even begin. */
    @Test
    void inAPenOfOneBodyLengthItStands() {
        for (Adult adult : Adult.values()) {
            SweptBodyTest.World world = lane(adult.lane());
            Walker walker = atTheEnd(adult, world);
            int behind = (int) Math.floor(walker.pose.z() - adult.width / 2) - 2;
            world.fill(-1, 0, behind, adult.lane(), WALL_HEIGHT, behind, Blocks.STONE);
            Pose start = walker.pose;

            assertEquals(Answer.NO_WAY, walker.run(begin(walker, new Trail())), adult.name());
            assertEquals(start, walker.pose, adult + " moved");
        }
    }

    /**
     * For another one it does not set off when a block, or a body, closes its way far behind it.
     * With nothing there it goes out as always.
     */
    @Test
    void forAnotherOneItSetsOffOnlyWhenItsWholeWayBackIsFree() {
        SweptBodyTest.World closed = lane(3);
        closed.fill(0, 0, 1, 3, 1, 1, Blocks.STONE);
        Walker beforeABlock = atTheEnd(Adult.TRICERATOPS, closed);
        Walker beforeABody = atTheEnd(Adult.TRICERATOPS, lane(3));
        beforeABody.bodyAtZ = 2;
        for (Walker walker : List.of(beforeABlock, beforeABody)) {
            Pose start = walker.pose;
            BackOut backOut = new BackOut(walker);
            backOut.beginForOther(new Trail());
            assertTrue(backOut.looksToEnd());
            assertEquals(Answer.NO_WAY, walker.run(backOut));
            assertEquals(start, walker.pose, "it set off");
        }

        Walker free = atTheEnd(Adult.TRICERATOPS, lane(3));
        BackOut backOut = new BackOut(free);
        backOut.beginForOther(new Trail());
        assertEquals(Answer.IS_OUT, free.run(backOut));
        assertTrue(free.onlyChange() > 0, "it did not go out backward");
    }

    /**
     * Its way leads on elsewhere while it goes back, and it looks anew from there. The step that it
     * made just before that counts, or it would turn a step beside the room that it found.
     */
    @Test
    void withANewWayOnItsWayBackItTurnsWhereTheRoomIs() {
        for (Adult adult : Adult.values()) {
            Walker walker = atTheEnd(adult, lane(adult.lane()));
            double start = walker.pose.z();
            BackOut backOut = begin(walker, new Trail());
            while (walker.pose.z() > start - 1) {
                assertEquals(Answer.GOES_ON, backOut.tick(), adult + " goes back");
            }
            backOut.noteNewWay();

            assertEquals(Answer.IS_OUT, walker.run(backOut), adult + " turns");
        }
    }

    /** It goes on when the other one is gone, and gives up when that never goes. */
    @Test
    void aBodyBehindItMakesItWaitAndSaySo() {
        Walker walker = atTheEnd(Adult.TRICERATOPS, lane(3));
        walker.bodyAtZ = 12;
        BackOut backOut = begin(walker, new Trail());
        while (!backOut.isWaiting()) {
            assertEquals(Answer.GOES_ON, backOut.tick());
        }
        assertEquals(0, Math.abs(walker.pose.speed()));
        assertTrue(walker.pose.z() - walker.animal.width() / 2 >= 12, "it is in the other one");
        walker.bodyAtZ = Double.NEGATIVE_INFINITY;
        assertEquals(Answer.GOES_ON, backOut.tick());
        assertFalse(backOut.isWaiting(), "it still waits");

        walker.bodyAtZ = walker.pose.z();
        for (int i = 0; i < BackOut.WAIT_TICKS; i++) {
            assertEquals(Answer.GOES_ON, backOut.tick(), "tick " + i);
        }
        assertEquals(Answer.HELD, backOut.tick());
        assertFalse(backOut.isRunning());
    }

    /** One that steps into its curve out for some ticks is no wall there. */
    @Test
    void aBodyInItsCurveOutMakesItWaitAndThenItGoesOn() {
        for (Adult adult : Adult.values()) {
            Walker walker = atTheEnd(adult, lane(adult.lane()));
            BackOut backOut = begin(walker, new Trail());
            Pose held = goForward(walker, backOut);

            walker.isBodyAhead = true;
            for (int i = 0; i < 20; i++) {
                assertEquals(Answer.GOES_ON, backOut.tick(), adult.name());
                assertTrue(backOut.isWaiting(), adult + " does not say that it waits");
                assertEquals(held.yaw(), walker.pose.yaw(), adult + " turns while it stands");
            }
            walker.isBodyAhead = false;
            assertEquals(Answer.GOES_ON, backOut.tick());
            assertEquals(held.bend(), walker.pose.bend(), 0.02, adult + " begins straight on");
            assertEquals(Answer.IS_OUT, walker.run(backOut), adult.name());
            Pose end = walker.pose;
            assertEquals(Math.PI, Math.abs(end.yaw()), 0.05, adult + " did not turn round");
        }
    }

    /** One that stays there ends the way out, and says that it was no block. */
    @Test
    void aBodyThatStaysInItsCurveOutHoldsIt() {
        Walker walker = atTheEnd(Adult.TRICERATOPS, lane(3));
        BackOut backOut = begin(walker, new Trail());
        goForward(walker, backOut);

        walker.isBodyAhead = true;
        for (int i = 0; i < BackOut.WAIT_TICKS; i++) {
            assertEquals(Answer.GOES_ON, backOut.tick(), "tick " + i);
        }
        assertEquals(Answer.HELD, backOut.tick());
        assertEquals(0, walker.pose.speed());
    }

    /** Lets it go until it is on the part forward of its curve out. */
    private static Pose goForward(Walker walker, BackOut backOut) {
        while (walker.pose.speed() <= 0) {
            assertEquals(Answer.GOES_ON, backOut.tick());
        }
        return walker.pose;
    }

    /** A lead or a current holds it: it does not get a block back in all the time. */
    @Test
    void aBodyThatGetsNoFartherGivesUp() {
        Walker walker = atTheEnd(Adult.TRICERATOPS, lane(3));
        double start = walker.pose.z();
        walker.pushed = Adult.TRICERATOPS.backPace;
        assertEquals(Answer.NO_WAY, walker.run(begin(walker, new Trail())));
        assertTrue(walker.pose.z() > start - 1, "it is at " + walker.pose);
        assertTrue(walker.poses.size() < 200, "it tried for " + walker.poses.size() + " ticks");
    }

    /** Something takes back a part of each step. Its place counts, not the way of its legs. */
    @Test
    void aPushedBodyStartsItsCurveWhereThatIsFree() {
        double[] starts = new double[2];
        for (int i = 0; i < 2; i++) {
            Walker walker = atTheEnd(Adult.TRICERATOPS, lane(3));
            walker.pushed = i * 0.03;
            walker.run(begin(walker, new Trail()));
            starts[i] = walker.curveStart().z();
        }
        assertEquals(starts[0], starts[1], 0.3);
    }

    /** The attacker comes behind it when it walks forward on its curve: that leads away from it. */
    @Test
    void whatStopsAWayBackwardDoesNotStopTheWayForward() {
        Walker walker = atTheEnd(Adult.TRICERATOPS, lane(3));
        BackOut backOut = begin(walker, new Trail());
        while (walker.pose.speed() <= 0) {
            assertEquals(Answer.GOES_ON, backOut.tick());
        }
        walker.isThreatened = true;
        assertEquals(Answer.IS_OUT, walker.run(backOut));
        assertEquals(Math.PI, Math.abs(walker.pose.yaw()), 0.02);
    }

    /** The mouth of the lane opens on deep water, level with its bank. */
    @Test
    void fromLandItGoesIntoDeepWaterOnlyWhereItCameThroughIt() {
        Adult adult = Adult.GALLIMIMUS;
        for (boolean cameThroughIt : new boolean[] {false, true}) {
            SweptBodyTest.World world = lane(adult.lane());
            world.fill(-24, -6, -40, 24, -1, 4, Blocks.WATER);
            Walker walker = atTheEnd(adult, world);
            walker.animal.waterBefore = 5;
            Trail trail = new Trail();
            for (double z = -10; cameThroughIt && z < walker.pose.z(); z += 0.1) {
                Pose place = new Pose(walker.pose.x(), z, 0, adult.species.stroll, 0);
                trail.note(place);
            }
            Answer answer = walker.run(begin(walker, trail));
            assertEquals(cameThroughIt ? Answer.IS_OUT : Answer.NO_WAY, answer);
            assertEquals(cameThroughIt, walker.pose.z() < 5, "it is at " + walker.pose);
        }
    }

    /** A block closes the way that the look had passed. */
    @Test
    void aBlockOnTheWayBackStopsItAndEndsTheWay() {
        SweptBodyTest.World world = lane(3);
        Walker walker = atTheEnd(Adult.TRICERATOPS, world);
        BackOut backOut = begin(walker, new Trail());
        while (walker.pose.z() > 14) {
            backOut.tick();
        }
        world.fill(0, 0, 12, 3, 1, 12, Blocks.STONE);
        assertEquals(Answer.NO_WAY, walker.run(backOut));
        assertEquals(0, walker.pose.yaw(), "it turned in the lane");
        assertTrue(walker.pose.z() - walker.animal.width() / 2 >= 13, "at " + walker.pose);
    }

    /** Before the mouth there is land for its way back, and not for its curve. */
    @Test
    void fromLandItBeginsNoCurveIntoDeepWater() {
        SweptBodyTest.World world = lane(Adult.GALLIMIMUS.lane());
        world.fill(-24, -6, -40, 24, -1, -3, Blocks.WATER);
        Walker walker = atTheEnd(Adult.GALLIMIMUS, world);
        walker.animal.waterBefore = -2;
        assertEquals(Answer.NO_WAY, walker.run(begin(walker, new Trail())));
        assertEquals(0, walker.pose.yaw(), "it began a curve");
    }

    @Test
    void waterThatComesOnTheWayBackStopsIt() {
        SweptBodyTest.World world = lane(3);
        Walker walker = atTheEnd(Adult.TRICERATOPS, world);
        BackOut backOut = begin(walker, new Trail());
        while (walker.pose.z() > 14) {
            backOut.tick();
        }
        world.fill(0, -6, 6, 3, -1, 12, Blocks.WATER);
        walker.animal.waterBefore = 13;
        assertEquals(Answer.NO_WAY, walker.run(backOut));
        assertTrue(walker.pose.z() >= 13, "at " + walker.pose);
    }

    /** Something shoves it 0.2 blocks to the side: it looks once more and comes out. */
    @Test
    void afterAPushItFindsItsWayFromThere() {
        Walker walker = atTheEnd(Adult.TRICERATOPS, lane(3));
        BackOut backOut = begin(walker, new Trail());
        while (walker.pose.z() > 12) {
            backOut.tick();
        }
        Pose now = walker.pose;
        walker.moveTo(new Pose(now.x() + 0.2, now.z(), now.yaw(), now.speed(), now.bend()));
        assertEquals(Answer.IS_OUT, walker.run(backOut));
        walker.onlyChange();
    }

    @Test
    void theTrailHoldsTheWayOfTheBodyOnly() {
        Trail trail = new Trail();
        for (int i = 0; i <= 400; i++) {
            trail.note(new Pose(i, 0.5, 0, 0, 0));
        }
        assertEquals(128, trail.count());
        assertEquals(400, trail.x(0));
        assertEquals(273, trail.x(127));
        trail.note(new Pose(400.9, 0.5, 0, 0, 0));
        assertEquals(400, trail.x(0), "the places are a block apart");
        trail.forget(3);
        assertEquals(397, trail.x(0));
        assertEquals(125, trail.count());
        trail.note(new Pose(405, 0.5, 0, 0, 0));
        assertEquals(1, trail.count(), "it did not walk there");
    }

    /** A jump on the way back clears the trail, and then the way out forgets what it passed. */
    @Test
    void aClearedTrailHasNothingToForget() {
        Trail trail = new Trail();
        trail.note(new Pose(0, 0.5, 0, 0, 0));
        trail.clear();
        trail.forget(3);
        assertEquals(0, trail.count());
        trail.note(new Pose(5, 0.5, 0, 0, 0));
        assertEquals(1, trail.count());
    }

    /** A slow body needs more than the whole count to come back to where its way back began. */
    @Test
    void atItsTurnToForwardASlowBodyHasItsWholeTimeAgain() {
        BackOut.Headway headway = new BackOut.Headway();
        headway.begin(new Pose(0, 0, 0, -0.02, 0));
        int ticks = 0;
        for (; ticks < 45; ticks++) {
            assertFalse(headway.isLost(new Pose(0, -0.02 * ticks, 0, -0.02, 0)));
        }
        for (; ticks < 140; ticks++) {
            Pose forward = new Pose(0, -0.9 + 0.02 * (ticks - 45), 0, 0.02, 0);
            assertFalse(headway.isLost(forward), "it is on its way out in tick " + ticks);
        }
        Pose held = new Pose(0, 1, 0, 0.02, 0);
        for (int i = 0; i < 100; i++) {
            headway.isLost(held);
        }
        assertTrue(headway.isLost(held), "something holds it");
    }
}
