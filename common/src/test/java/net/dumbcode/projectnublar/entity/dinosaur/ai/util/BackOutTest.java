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

    /** An adult in a world of blocks, which goes as {@link CurveStep} says. */
    private static final class Walker implements BackOut.Body {
        private final Limits limits;
        private final double pace;
        private double backPace;
        private final SweptBodyTest.Animal animal;
        private final SweptBody swept;
        private Pose pose;

        /** Each pose since the start, that one too. */
        private final List<Pose> poses = new ArrayList<>();

        /** A body stands behind it from this z on; it does not go nearer. */
        private double bodyAtZ = Double.NEGATIVE_INFINITY;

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
                if (answer != Answer.GOES_ON) {
                    return answer;
                }
            }
            throw new AssertionError("it still goes at " + this.pose);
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
            return this.swept.isFree(from, to, margin);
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
            return this.backPace;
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
            Pose next = CurveStep.next(this.pose, wantedSpeed, wantedBend, this.limits, isSprint);
            assertTrue(this.swept.isFree(this.pose, next, 0), "it goes into a block at " + next);
            this.moveTo(next);
        }

        @Override
        public void halt() {
            this.moveTo(
                    new Pose(this.pose.x(), this.pose.z(), this.pose.yaw(), 0, this.pose.bend()));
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

    private static BackOut begin(Walker walker, Trail trail) {
        BackOut backOut = new BackOut(walker);
        // Its way leads back.
        Pose from = walker.pose;
        double behindX = from.x() + 10 * Math.sin(from.yaw());
        double behindZ = from.z() - 10 * Math.cos(from.yaw());
        backOut.begin(trail, behindX, behindZ);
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
                Walker walker = atTheEnd(adult, lane(adult.lane()));
                double placeX = walker.pose.x() - side * 60;
                double placeZ = walker.pose.z() + 20;
                BackOut backOut = new BackOut(walker);
                backOut.begin(new Trail(), placeX, placeZ);
                assertEquals(Answer.IS_OUT, walker.run(backOut), adult.name());

                walker.onlyChange();
                Pose end = walker.pose;
                double yaw = Math.atan2(end.x() - placeX, placeZ - end.z());
                assertEquals(yaw, end.yaw(), 0.2, adult + ": it does not look there");
                assertTrue(yaw * side < Math.PI / 2, adult + " turned round");
            }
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
    @Test
    void roundABendOfTheWayBack() {
        for (Adult adult : Adult.values()) {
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
            for (int i = 0; i < 40; i++) {
                now = CurveStep.next(now, adult.species.stroll, 0, limits, false);
                way.add(now);
            }
            way.forEach(pose -> trail.note(pose, limits.radius()));
            Walker walker = new Walker(adult, tunnel(adult, way), now.x(), now.z(), now.yaw());

            assertEquals(Answer.IS_OUT, walker.run(begin(walker, trail)), adult.name());
            // In the tunnel its nose is still behind z 0.
            walker.poses.stream()
                    .filter(pose -> pose.z() > adult.spine.noseReach() + 1.5)
                    .forEach(pose -> assertTrue(isNear(way, pose), adult + " left it: " + pose));
            walker.onlyChange();
            assertTrue(walker.pose.z() < 0, adult + " is only at " + walker.pose);
        }
    }

    private static boolean isNear(List<Pose> way, Pose pose) {
        return way.stream()
                .anyMatch(place -> Math.hypot(place.x() - pose.x(), place.z() - pose.z()) < 0.3);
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

    /** No body walks round a square corner. Behind the first look it finds that on its way. */
    @Test
    void aBendThatItCannotWalkBackwardEndsTheWay() {
        for (Adult adult : Adult.values()) {
            for (double blocks : new double[] {4, 12}) {
                List<Pose> way = new ArrayList<>();
                for (double z = -8; z < 6; z += 0.1) {
                    way.add(new Pose(0.5, z, 0, 0, 0));
                }
                double yaw = -Math.PI / 2;
                for (double x = 0.5; x < 0.5 + blocks; x += 0.1) {
                    way.add(new Pose(x, 6, yaw, 0, 0));
                }
                Trail trail = new Trail();
                double radius = adult.species.limits.radius();
                way.forEach(pose -> trail.note(pose, radius));
                Walker walker = new Walker(adult, tunnel(adult, way), 0.5 + blocks, 6, yaw);

                assertEquals(Answer.NO_WAY, walker.run(begin(walker, trail)), adult.name());
                assertEquals(0, Math.abs(walker.pose.speed()), adult + " still moves");
                if (blocks < BackOut.LOOK_BLOCKS / 2) {
                    assertEquals(way.getLast().x(), walker.pose.x(), 0.2, adult + " went back");
                }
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
        assertEquals(Answer.NO_WAY, backOut.tick());
        assertFalse(backOut.isRunning());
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
            trail.note(new Pose(i, 0.5, 0, 0, 0), 4);
        }
        assertEquals(128, trail.count());
        assertEquals(400, trail.x(0));
        assertEquals(273, trail.x(127));
        trail.note(new Pose(400.9, 0.5, 0, 0, 0), 4);
        assertEquals(400, trail.x(0), "the places are a block apart");
        trail.forget(3);
        assertEquals(397, trail.x(0));
        assertEquals(125, trail.count());
        trail.note(new Pose(405, 0.5, 0, 0, 0), 4);
        assertEquals(1, trail.count(), "it did not walk there");
    }
}
