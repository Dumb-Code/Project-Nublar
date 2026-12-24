package net.dumbcode.projectnublar.gametest.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleMover;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The GameTests of the mover (F4.3): the whole turned length of a vehicle stops at blocks, climbs a
 * ledge and stands. Each test puts a vehicle down and moves it by hand in one tick.
 *
 * <p>At yaw 0 a vehicle looks to the south (+z). The Jeep then reaches from 3.09 north to 2.80
 * south of its place and 1.40 to each side, the truck from 10.04 north to 1.63 south and 1.815 to
 * each side.
 */
public final class VehicleMoverGameTests {
    /** The Jeep stands at x 12.5 and z 12.5, its nose at z 15.3 and its tail at z 9.41. */
    private static final BlockPos JEEP_PLACE = new BlockPos(12, 1, 12);

    /** The truck stands at x 12.5 and z 14.5, its nose at z 16.13 and its tail at z 4.46. */
    private static final BlockPos TRUCK_PLACE = new BlockPos(12, 1, 14);

    /** A place where a truck has room at 45 degrees: its nose looks to the south-west. */
    private static final BlockPos SLANTED_PLACE = new BlockPos(10, 1, 13);

    private static final float SLANT = 45.0F;
    private static final double EXACT = 1.0E-4;

    /** At a slant the boxes of an outline differ from the model by less than this. */
    private static final double SLANT_ERROR = 0.25;

    private VehicleMoverGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- Walls ----

    public static void aWallAtTheNoseTheMiddleAndTheTailStopsTheTruckStraightAndAtASlant(
            GameTestHelper helper) {
        column(helper, 12, 17);
        column(helper, 15, 8);
        column(helper, 12, 3);
        VehicleEntity truck = truck(helper, TRUCK_PLACE, 0.0F);
        Vec3 start = truck.position();
        assertWay(helper, move(truck, 0.0, 0.0, 1.5), 0.0, 0.0, 0.87);
        truck.snapTo(start);
        assertWay(helper, move(truck, 1.5, 0.0, 0.0), 0.685, 0.0, 0.0);
        truck.snapTo(start);
        assertWay(helper, move(truck, 0.0, 0.0, -1.5), 0.0, 0.0, -0.46);
        truck.discard();
        clear(helper);

        assertStopsAtASlant(helper, new BlockPos(8, 1, 15), 2.0, 0.0);
        assertStopsAtASlant(helper, new BlockPos(16, 1, 12), 0.0, 1.6);
        assertStopsAtASlant(helper, new BlockPos(18, 1, 5), -1.6, 0.0);
        helper.succeed();
    }

    /** The post is a quarter of a block wide and stands before the left end of the bumper. */
    public static void aPostAtOneCornerStopsATruckAtFortyFiveDegrees(GameTestHelper helper) {
        BlockPos post = new BlockPos(9, 1, 16);
        helper.setBlock(post, Blocks.OAK_FENCE);
        VehicleEntity truck = truck(helper, SLANTED_PLACE, SLANT);
        VehicleMover.Result result = moveAlong(truck, 1.8, 0.0);
        helper.assertTrue(result.cutX || result.cutZ, "the post did not stop the truck");
        assertTouches(helper, truck, post, 0.125);
        helper.succeed();
    }

    /** The truck comes down on the rod with every part of its belly: no box leaves a hole. */
    public static void anEndRodUnderTheMiddleStopsATruckAtFortyFiveDegrees(GameTestHelper helper) {
        BlockPos rod = new BlockPos(12, 1, 12);
        helper.setBlock(rod, Blocks.END_ROD);
        VehicleEntity truck = truck(helper, SLANTED_PLACE.above(2), SLANT);
        Vec3 foot = helper.absoluteVec(Vec3.atBottomCenterOf(rod));
        for (double forward = -6.0; forward <= -4.0; forward += 0.25) {
            for (double left = -1.5; left <= 1.5; left += 0.25) {
                truck.snapTo(
                        foot.x - VehicleSpec.offsetX(forward, left, SLANT),
                        foot.y + 2.0,
                        foot.z - VehicleSpec.offsetZ(forward, left, SLANT),
                        SLANT,
                        0.0F);
                VehicleMover.Result result = move(truck, 0.0, -1.5, 0.0);
                String where = " with the rod " + forward + " ahead and " + left + " to the left";
                assertNear(helper, result.y, -1.0, "the fall" + where);
                helper.assertTrue(result.stands && result.cutY, "the truck hangs" + where);
            }
        }
        helper.succeed();
    }

    /** The beam is 2 to 3 blocks up: over the deck, which is 1.94 high, and behind the cab. */
    public static void aLowBeamOverTheMiddleStopsTheCabAndLetsTheDeckPass(GameTestHelper helper) {
        fill(helper, new BlockPos(8, 3, 9), new BlockPos(16, 3, 9), Blocks.STONE);
        VehicleEntity truck = truck(helper, TRUCK_PLACE, 0.0F);
        assertWay(helper, move(truck, 0.0, 0.0, -1.5), 0.0, 0.0, -1.5);
        VehicleMover.Result result = move(truck, 0.0, 0.0, -1.0);
        assertWay(helper, result, 0.0, 0.0, -0.2956);
        helper.assertTrue(result.cutZ, "nothing stopped the cab");
        helper.succeed();
    }

    public static void theJeepStopsWithItsTailAtAWallAndNotInIt(GameTestHelper helper) {
        fill(helper, new BlockPos(10, 1, 8), new BlockPos(14, 2, 8), Blocks.STONE);
        VehicleEntity jeep = jeep(helper);
        VehicleMover.Result result = move(jeep, 0.0, 0.0, -1.0);
        assertWay(helper, result, 0.0, 0.0, -0.41);
        helper.assertTrue(result.cutZ && !result.cutX, "the cut is on the wrong axis");
        assertWay(helper, move(jeep, 0.0, 0.0, -1.0), 0.0, 0.0, 0.0);
        assertWay(helper, move(jeep, 0.0, 0.0, 1.0), 0.0, 0.0, 1.0);
        helper.succeed();
    }

    // ---- Ledges ----

    public static void aLedgeUnderOnlyTheFrontLiftsTheWholeVehicle(GameTestHelper helper) {
        ledge(helper);
        VehicleEntity jeep = jeep(helper);
        double height = jeep.getY();
        VehicleMover.Result result = move(jeep, 0.0, 0.0, 1.2);
        assertWay(helper, result, 0.0, 1.0, 1.2);
        assertNear(helper, jeep.getY() - height, 1.0, "the height of the Jeep");
        helper.assertTrue(result.stepped && result.stands, "the Jeep does not stand on the ledge");
        helper.assertFalse(result.cutX || result.cutZ, "the ledge took a part of the way");
        helper.succeed();
    }

    /** The solid body of the open Jeep is 1.75 high, so 2 blocks of room are too few to climb. */
    public static void aCeilingOneBlockAboveTheJeepStopsItsStepUp(GameTestHelper helper) {
        ledge(helper);
        fill(helper, new BlockPos(9, 3, 9), new BlockPos(15, 3, 19), Blocks.STONE);
        assertStopsAtTheLedge(helper);
        helper.succeed();
    }

    public static void aLowCeilingOverOnlyTheRearStopsTheStepUp(GameTestHelper helper) {
        ledge(helper);
        fill(helper, new BlockPos(9, 3, 9), new BlockPos(15, 3, 9), Blocks.STONE);
        assertStopsAtTheLedge(helper);
        helper.succeed();
    }

    public static void aTwoBlockWallIsNotClimbed(GameTestHelper helper) {
        ledge(helper);
        fill(helper, new BlockPos(9, 2, 16), new BlockPos(15, 2, 19), Blocks.STONE);
        assertStopsAtTheLedge(helper);
        helper.succeed();
    }

    /**
     * From a dirt path onto stone is a step of 1/16, and the lintel begins right over it. The truck
     * is 3.81 high and the door 4, the open Jeep is 1.75 high and its door 2. A climb of a whole
     * block would push the roof against the lintel.
     */
    public static void aTruckAndAJeepDriveFromAPathThroughALowDoor(GameTestHelper helper) {
        for (VehicleKind kind : VehicleKind.values()) {
            boolean truck = kind == VehicleKind.TRUCK;
            int lintel = truck ? 5 : 3;
            fill(helper, new BlockPos(8, 0, 1), new BlockPos(16, 0, 16), Blocks.DIRT_PATH);
            fill(helper, new BlockPos(8, lintel, 17), new BlockPos(16, lintel, 18), Blocks.STONE);
            VehicleEntity vehicle = VehicleTestRig.built(helper, kind, new BlockPos(12, 1, 13), 0);
            helper.assertTrue(move(vehicle, 0.0, -0.5, 0.0).stands, "the path does not hold it");
            // The nose of the truck is at z 15.13 and that of the Jeep at z 16.3.
            assertWay(helper, move(vehicle, 0.0, 0.0, 1.4), 0.0, truck ? 0.0 : 0.0625, 1.4);
            assertWay(helper, move(vehicle, 0.0, 0.0, 1.4), 0.0, truck ? 0.0625 : 0.0, 1.4);
            vehicle.discard();
            // The lintel of the truck is above the test's own area.
            fill(helper, new BlockPos(8, lintel, 17), new BlockPos(16, lintel, 18), Blocks.AIR);
        }
        helper.succeed();
    }

    // ---- Turns and room ----

    /**
     * The wall is 0.1 block beside the Jeep: a turn to it swings the nose in, one away the tail.
     */
    public static void aTurnIntoAWallIsNotTaken(GameTestHelper helper) {
        fill(helper, new BlockPos(14, 1, 8), new BlockPos(14, 2, 17), Blocks.STONE);
        VehicleEntity jeep = jeep(helper);
        for (float yaw : new float[] {-30.0F, 30.0F}) {
            VehicleMover.Result result = turn(jeep, yaw);
            helper.assertFalse(result.turned, "the Jeep turned into the wall to " + yaw);
            helper.assertValueEqual(jeep.getYRot(), 0.0F, "the yaw after a turn into the wall");
        }
        clear(helper);
        for (float yaw : new float[] {-30.0F, 390.0F}) {
            VehicleMover.Result result = turn(jeep, yaw);
            helper.assertTrue(result.turned, "the Jeep did not turn with no wall there");
            helper.assertValueEqual(jeep.getYRot(), yaw, "the yaw, just as it was asked for");
        }
        helper.succeed();
    }

    /**
     * The wall to the east is 0.1 block away and leaves no room to turn. Of the 0.87 block to the
     * side that this turn gives, the Jeep makes 0.2, so its way ends to the west. No wall there may
     * be missed, although the whole step goes to the east.
     */
    public static void aJeepWithNoRoomToTurnShiftsByAFifthOfABlockAndIntoNoWall(
            GameTestHelper helper) {
        fill(helper, new BlockPos(14, 1, 8), new BlockPos(14, 2, 17), Blocks.STONE);
        VehicleEntity jeep = jeep(helper);
        Vec3 start = jeep.position();
        VehicleMover.Result result = rollAndTurn(jeep, -0.5, -30.0F);
        helper.assertFalse(result.turned || result.cutX, "it turned, or something stopped it");
        assertNear(helper, result.x, -0.3068, "the way to the west");

        jeep.snapTo(start);
        fill(helper, new BlockPos(10, 1, 8), new BlockPos(10, 2, 17), Blocks.STONE);
        result = rollAndTurn(jeep, -0.5, -30.0F);
        assertNear(helper, result.x, -0.1, "the way to the wall in the west");
        helper.assertTrue(result.cutX, "the wall in the west did not stop it");
        helper.succeed();
    }

    public static void aBodyFitsBesideAWallAndNotInIt(GameTestHelper helper) {
        VehicleKind jeep = VehicleKind.JEEP;
        VehicleKind truck = VehicleKind.TRUCK;
        helper.assertTrue(fits(helper, truck, 12.5, 14.5, 0.0F), "no room for a truck");
        helper.setBlock(new BlockPos(12, 1, 5), Blocks.STONE);
        helper.assertFalse(fits(helper, truck, 12.5, 14.5, 0.0F), "a block is in its tail");
        clear(helper);

        fill(helper, new BlockPos(14, 1, 8), new BlockPos(14, 2, 17), Blocks.STONE);
        helper.assertTrue(fits(helper, jeep, 12.5, 12.5, 0.0F), "0.1 block beside the wall");
        helper.assertFalse(fits(helper, jeep, 12.7, 12.5, 0.0F), "0.1 block in the wall");
        helper.assertFalse(fits(helper, jeep, 12.5, 12.5, SLANT), "a corner is in the wall");

        VehicleEntity other = VehicleTestRig.built(helper, jeep, new BlockPos(5, 1, 12), 0.0F);
        helper.assertFalse(fits(helper, jeep, 8.0, 12.5, 0.0F), "it would stand in another Jeep");
        helper.assertTrue(fits(helper, jeep, 8.5, 12.5, 0.0F), "beside another Jeep");
        Vec3 place = other.position();
        helper.assertTrue(
                VehicleMover.fits(
                        helper.getLevel(), jeep, 2, other, place.x, place.y, place.z, 0.0F),
                "a Jeep is in its own way");
        helper.succeed();
    }

    /** A chunk that is not there looks empty, and a vehicle would fall through its ground. */
    public static void aVehicleWaitsBeforeAPlaceThatIsNotLoaded(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper);
        Vec3 place = jeep.position();
        VehicleMover.Result result = move(jeep, 0.0, 0.0, 30_000.0);
        assertWay(helper, result, 0.0, 0.0, 0.0);
        helper.assertTrue(result.cutZ, "nothing stopped the Jeep");
        helper.assertValueEqual(jeep.position(), place, "the place of the Jeep");
        helper.assertFalse(
                fits(helper, VehicleKind.JEEP, 12.5, 30_000.0, 0.0F), "it has room out there");
        helper.succeed();
    }

    /**
     * Two vehicles drive at each other in turns, at a slant. The hit boxes do not turn, so there
     * they stand out of the vehicle: with them in place of the outline each of the two would count
     * as inside the other one after the first touch, and drive on into it.
     */
    public static void twoVehiclesThatMeetAtASlantStayApartAndCanDriveAway(GameTestHelper helper) {
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(12, 1, 6), 0.0F);
        VehicleEntity truck =
                VehicleTestRig.built(helper, VehicleKind.TRUCK, new BlockPos(13, 1, 13), 140.0F);
        boolean met = false;
        for (int round = 0; round < 20; round++) {
            met |= moveAlong(jeep, 0.4, 0.0).cutZ;
            met |= moveAlong(truck, 0.4, 0.0).cutZ;
            Vec3 place = jeep.position();
            helper.assertTrue(
                    VehicleMover.fits(
                            helper.getLevel(),
                            VehicleKind.JEEP,
                            1,
                            jeep,
                            place.x,
                            place.y,
                            place.z,
                            0.0F),
                    "the truck is in the Jeep after round " + round);
        }
        helper.assertTrue(met, "the two never met");
        assertWay(helper, move(jeep, 0.0, 0.0, -1.0), 0.0, 0.0, -1.0);
        helper.succeed();
    }

    // ---- Standing ----

    public static void aTruckWithOnlyItsEndsOnBlocksStands(GameTestHelper helper) {
        BlockPos underTheNose = new BlockPos(12, 2, 15);
        BlockPos underTheTail = new BlockPos(12, 2, 4);
        helper.setBlock(underTheNose, Blocks.STONE);
        helper.setBlock(underTheTail, Blocks.STONE);
        VehicleEntity truck = truck(helper, TRUCK_PLACE.above(2), 0.0F);
        VehicleMover.Result result = move(truck, 0.0, -0.5, 0.0);
        assertWay(helper, result, 0.0, 0.0, 0.0);
        helper.assertTrue(result.stands && result.cutY, "the truck fell between its two ends");
        helper.assertTrue(truck.onGround(), "the truck does not know that it stands");

        // With no step at all the mover still answers whether the truck stands.
        helper.setBlock(underTheNose, Blocks.AIR);
        helper.assertTrue(move(truck, 0.0, 0.0, 0.0).stands, "the tail alone does not hold it");
        helper.setBlock(underTheTail, Blocks.AIR);
        helper.assertFalse(move(truck, 0.0, 0.0, 0.0).stands, "the truck stands on nothing");
        helper.assertFalse(truck.onGround(), "the truck does not know that it falls");
        assertWay(helper, move(truck, 0.0, -0.5, 0.0), 0.0, -0.5, 0.0);
        helper.succeed();
    }

    public static void aJeepThatComesDownOnAPillarUnderItsMiddleStandsOnIt(GameTestHelper helper) {
        column(helper, 12, 12);
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, JEEP_PLACE.above(3), 0.0F);
        VehicleMover.Result result = move(jeep, 0.0, -0.9, 0.0);
        assertWay(helper, result, 0.0, -0.9, 0.0);
        helper.assertFalse(result.stands, "the Jeep stands 0.1 block above the pillar");
        result = move(jeep, 0.0, -0.9, 0.0);
        assertWay(helper, result, 0.0, -0.1, 0.0);
        helper.assertTrue(result.stands && result.cutY, "the Jeep fell past the pillar");
        helper.succeed();
    }

    // ---- Helpers ----

    private static VehicleEntity jeep(GameTestHelper helper) {
        return VehicleTestRig.built(helper, VehicleKind.JEEP, JEEP_PLACE, 0.0F);
    }

    private static VehicleEntity truck(GameTestHelper helper, BlockPos at, float yaw) {
        return VehicleTestRig.built(helper, VehicleKind.TRUCK, at, yaw);
    }

    private static VehicleMover.Result move(VehicleEntity vehicle, double x, double y, double z) {
        VehicleMover.Result result = new VehicleMover.Result();
        VehicleMover.move(vehicle, new Vec3(x, y, z), vehicle.getYRot(), result);
        return result;
    }

    /** Moves a vehicle by a way in its own frame. */
    private static VehicleMover.Result moveAlong(
            VehicleEntity vehicle, double forward, double left) {
        float yaw = vehicle.getYRot();
        return move(
                vehicle,
                VehicleSpec.offsetX(forward, left, yaw),
                0.0,
                VehicleSpec.offsetZ(forward, left, yaw));
    }

    /** Turns a vehicle about its rear point, which stays where it is. */
    private static VehicleMover.Result turn(VehicleEntity vehicle, float yaw) {
        return rollAndTurn(vehicle, 0.0, yaw);
    }

    /** Moves the rear point of a vehicle to the east and turns the vehicle about it. */
    private static VehicleMover.Result rollAndTurn(VehicleEntity vehicle, double east, float yaw) {
        VehicleMover.Result result = new VehicleMover.Result();
        double rear = vehicle.spec().rearPoint();
        float before = vehicle.getYRot();
        double x = VehicleSpec.offsetX(rear, 0.0, before) - VehicleSpec.offsetX(rear, 0.0, yaw);
        double z = VehicleSpec.offsetZ(rear, 0.0, before) - VehicleSpec.offsetZ(rear, 0.0, yaw);
        VehicleMover.move(vehicle, new Vec3(east + x, 0.0, z), yaw, result);
        return result;
    }

    private static boolean fits(
            GameTestHelper helper, VehicleKind kind, double x, double z, float yaw) {
        Vec3 place = helper.absoluteVec(new Vec3(x, 1.0, z));
        return VehicleMover.fits(helper.getLevel(), kind, 1, null, place.x, place.y, place.z, yaw);
    }

    private static void fill(GameTestHelper helper, BlockPos from, BlockPos to, Block block) {
        BlockPos.betweenClosed(from, to).forEach(pos -> helper.setBlock(pos, block));
    }

    /** Two blocks on top of each other: more than a vehicle climbs. */
    private static void column(GameTestHelper helper, int x, int z) {
        fill(helper, new BlockPos(x, 1, z), new BlockPos(x, 2, z), Blocks.STONE);
    }

    /** One block high, 0.7 block before the nose of the Jeep. */
    private static void ledge(GameTestHelper helper) {
        fill(helper, new BlockPos(9, 1, 16), new BlockPos(15, 1, 19), Blocks.STONE);
    }

    /** Takes every block of a test away, but for the floor and the walls of the arena. */
    private static void clear(GameTestHelper helper) {
        fill(helper, new BlockPos(1, 1, 1), new BlockPos(22, 4, 22), Blocks.AIR);
    }

    private static void assertStopsAtTheLedge(GameTestHelper helper) {
        VehicleMover.Result result = move(jeep(helper), 0.0, 0.0, 1.2);
        assertWay(helper, result, 0.0, 0.0, 0.7);
        helper.assertTrue(result.cutZ && !result.stepped, "nothing stopped the Jeep");
        helper.assertTrue(result.stands, "the Jeep does not stand");
    }

    /** Drives a slanted truck at a column, which stands less than the way before it. */
    private static void assertStopsAtASlant(
            GameTestHelper helper, BlockPos foot, double forward, double left) {
        column(helper, foot.getX(), foot.getZ());
        VehicleEntity truck = truck(helper, SLANTED_PLACE, SLANT);
        VehicleMover.Result result = moveAlong(truck, forward, left);
        helper.assertTrue(
                result.cutX || result.cutZ, "the truck drove through the column at " + foot);
        assertTouches(helper, truck, foot, 0.5);
        truck.discard();
        clear(helper);
    }

    /**
     * Checks that a slanted truck is at a square block and not in it. The outline of the truck is
     * worked out here, without the boxes of the mover.
     */
    private static void assertTouches(
            GameTestHelper helper, VehicleEntity truck, BlockPos block, double halfWidth) {
        VehicleSpec spec = truck.spec();
        Vec3 middle = helper.absoluteVec(Vec3.atBottomCenterOf(block)).subtract(truck.position());
        double yaw = Math.toRadians(truck.getYRot());
        double nearest = Double.POSITIVE_INFINITY;
        for (int column = -8; column <= 8; column++) {
            for (int row = -8; row <= 8; row++) {
                double x = middle.x + halfWidth * column / 8.0;
                double z = middle.z + halfWidth * row / 8.0;
                double forward = z * Math.cos(yaw) - x * Math.sin(yaw);
                double left = x * Math.cos(yaw) + z * Math.sin(yaw);
                double outside =
                        Math.max(
                                Math.max(forward - spec.nose(), spec.tail() - forward),
                                Math.abs(left) - spec.bodyWidth() / 2.0);
                nearest = Math.min(nearest, outside);
            }
        }
        helper.assertTrue(
                nearest > -SLANT_ERROR && nearest < SLANT_ERROR,
                "the truck stopped " + nearest + " blocks from " + block);
    }

    private static void assertWay(
            GameTestHelper helper, VehicleMover.Result result, double x, double y, double z) {
        assertNear(helper, result.x, x, "the way in x");
        assertNear(helper, result.y, y, "the way upward");
        assertNear(helper, result.z, z, "the way in z");
    }

    private static void assertNear(
            GameTestHelper helper, double actual, double expected, String name) {
        helper.assertTrue(
                Math.abs(actual - expected) < EXACT, name + " is " + actual + ", not " + expected);
    }
}
