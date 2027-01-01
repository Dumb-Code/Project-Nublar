package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach.Aim;
import net.dumbcode.projectnublar.entity.dinosaur.BareDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.TestChunks;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Limits;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Where an adult Tyrannosaurus stands to eat from the ground. It stands at 0, 0, 0 and looks to
 * higher z, and its food lies up to 3 blocks from the side of its body.
 */
class ActStandTest {
    private static final double FOOD_REACH = 3;

    /** The search for the reach ends this near to it, in blocks. */
    private static final double REACH_ERROR = 0.0625;

    /** The limits and the calm pace of an adult, as in {@link WalkPlannerTest}. */
    private static final Limits LIMITS = WalkPlannerTest.Species.TYRANNOSAURUS.limits;

    private static final double PACE = 0.19;

    private static final Pose POSE = new Pose(0, 0, 0, 0, 0);

    private BareDinosaur animal;
    private ActStand stand;

    /** Its body has no room from this x on. */
    private double roomToX = Double.POSITIVE_INFINITY;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void makeTheAnimal() {
        this.animal = BareDinosaur.make();
        this.animal.level = BareDinosaur.withoutConstructor(WalledWorld.class);
        BodySpine.TrunkBox noTrunk = new BodySpine.TrunkBox(0, 0, 0, 0);
        this.animal.spine = new BodySpine(0, 0, 0, 0, 0, noTrunk, noTrunk);
        this.animal.standAt(0, 0, 0);
        this.stand = new ActStand(this.animal, pose -> pose.x() < this.roomToX);
    }

    @Test
    void straightInItStopsInsideItsReach() {
        Aim food = foodAt(0, 5);
        assertTrue(this.stand.goesStraightIn(food, new Vec3(0, 0, 3), false));
        assertEquals(this.stop(), this.stand.stopDistance(), REACH_ERROR);
        assertEquals(5, this.stand.z(), "it walks toward the food itself");
        assertTrue(Double.isNaN(this.stand.lineYaw()));
    }

    /** At the edge of its reach it would eat, but one block farther on it stands better. */
    @Test
    void itGoesOnFromTheEdgeOfItsReachWhileItsPathDoes() {
        Aim food = foodAt(0, 5);
        Vec3 atTheEdge = new Vec3(0, 0, 5 - this.reach() + 0.1);
        assertFalse(this.stand.goesStraightIn(food, atTheEdge, false));
        assertTrue(this.stand.isNone());
        assertTrue(this.stand.goesStraightIn(food, atTheEdge, true), "its path ends there");
        assertFalse(this.stand.goesStraightIn(food, new Vec3(0, 0, 0), true), "out of its reach");
    }

    @Test
    void behindAWallItGoesNotStraightIn() {
        world().wallZ = 4;
        assertFalse(this.stand.goesStraightIn(foodAt(0, 5.5), new Vec3(0, 0, 3), true));
    }

    @Test
    void eachPoseOfTheRingFacesTheFoodFromInsideTheReach() {
        Aim food = foodAt(2, 0);
        List<Double> yaws = this.yawsOfTheRing(food);
        assertEquals(2 * ActStand.POSES, yaws.size());
        assertEquals(ActStand.POSES, yaws.stream().distinct().count());
        assertFalse(this.stand.canActFrom(new Vec3(9, 0, 0)));
    }

    /** The way to each next pose is as long as the last one or longer, in both rounds. */
    @Test
    void theShortestWayComesFirst() {
        Aim food = foodAt(2, 0);
        assertTrue(this.stand.comeInAgain(food, POSE, LIMITS, PACE));
        double last = 0;
        boolean isSecondRound = false;
        do {
            if (this.stand.mayGoBack() != isSecondRound) {
                assertFalse(isSecondRound, "it goes backward only at the end");
                isSecondRound = true;
                last = 0;
            }
            double way =
                    CurveStep.wayOntoLine(
                            POSE,
                            this.stand.x(),
                            this.stand.z(),
                            this.stand.lineYaw(),
                            PACE,
                            LIMITS);
            assertTrue(way >= last, way + " after " + last);
            last = way;
        } while (this.stand.takeNext());
        assertTrue(last > 0 && isSecondRound);
    }

    /** The food lies right before a wall: half of the ring is behind it. */
    @Test
    void noPoseLiesBehindAWall() {
        world().wallZ = 4;
        List<Double> yaws = this.yawsOfTheRing(foodAt(0, 3.5));
        long poses = yaws.stream().distinct().count();
        assertTrue(poses < ActStand.POSES && poses >= ActStand.POSES / 2, poses + " poses");
        assertEquals(2 * poses, yaws.size());
        assertTrue(yaws.stream().allMatch(yaw -> Math.cos(yaw) > -0.5), "from beyond the wall");
    }

    /** It goes round its feeder, and over food on the ground. */
    @Test
    void onlyABlockThatItComesForIsNotClimbed() {
        assertTrue(this.stand.goesStraightIn(foodAt(0, 5), new Vec3(0, 0, 3), false));
        assertNull(this.stand.solidGoal());
        world().wallZ = 5;
        assertTrue(this.stand.goesStraightIn(foodAt(0, 5.5), new Vec3(0, 0, 3), true));
        assertEquals(new BlockPos(0, 0, 5), this.stand.solidGoal());
        this.stand.clear();
        assertNull(this.stand.solidGoal());
    }

    @Test
    void noPoseLiesWhereItsBodyHasNoRoom() {
        this.roomToX = 2;
        List<Double> yaws = this.yawsOfTheRing(foodAt(2, 0));
        assertTrue(yaws.stream().allMatch(yaw -> Math.sin(yaw) < 0), "on the far side: " + yaws);
        assertTrue(yaws.stream().distinct().count() >= ActStand.POSES / 2 - 1);
    }

    /** Takes each pose of a ring, and returns the yaws. */
    private List<Double> yawsOfTheRing(Aim food) {
        List<Double> yaws = new ArrayList<>();
        assertTrue(this.stand.comeInAgain(food, POSE, LIMITS, PACE));
        do {
            double yaw = this.stand.lineYaw();
            double x = food.place().x - this.stand.x();
            double z = food.place().z - this.stand.z();
            assertEquals(this.stop(), Math.hypot(x, z), REACH_ERROR);
            assertEquals(0, x * Math.cos(yaw) + z * Math.sin(yaw), 1.0E-9, "beside its line");
            assertTrue(z * Math.cos(yaw) - x * Math.sin(yaw) > 0, "the food is behind it");
            assertEquals(0, this.stand.stopDistance());
            yaws.add(yaw);
        } while (this.stand.takeNext());
        return yaws;
    }

    private double reach() {
        return this.animal.bodyBox().width() / 2 + FOOD_REACH;
    }

    private double stop() {
        return ActStand.REACH_SHARE * this.reach();
    }

    private WalledWorld world() {
        return (WalledWorld) this.animal.level;
    }

    private static Aim foodAt(double x, double z) {
        Vec3 place = new Vec3(x, 0, z);
        return new Aim(
                place,
                (eater, feet) ->
                        eater.bodyBox().makeBoundingBox(feet).distanceToSqr(place)
                                <= FOOD_REACH * FOOD_REACH,
                ActReach.HALF_ANGLE);
    }

    /** Air on stone, and one row of a wall that crosses it. */
    private static final class WalledWorld extends ServerLevel {
        /** 0, as after no constructor, for no wall. */
        private int wallZ;

        private WalledWorld() {
            super(null, null, null, null, null, null, false, 0, null, false);
        }

        @Override
        public ServerChunkCache getChunkSource() {
            return TestChunks.ALL;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            boolean isWall = this.wallZ != 0 && pos.getZ() == this.wallZ;
            return pos.getY() < 0 || isWall
                    ? Blocks.STONE.defaultBlockState()
                    : Blocks.AIR.defaultBlockState();
        }
    }
}
