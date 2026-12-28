package net.dumbcode.projectnublar.gametest.vehicle;

import static net.dumbcode.projectnublar.gametest.vehicle.VehicleTerrainGameTests.fill;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleTerrainGameTests.pave;

import java.util.List;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSeats;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Riders on their seats, on the server: on a slope their eyes, from which they aim and are hit,
 * stay in the car, and only a door that is on moves for them. The slope climbs to the east by half
 * a block per block. Its even line goes through the middles of the slabs, and the floor of the
 * arena is at height 1.
 */
public final class VehicleSeatGameTests {
    private static final float EAST = -90.0F;
    private static final double LANE = 12.5;
    private static final int RAMP = 12;
    private static final int STEPS = 12;

    private VehicleSeatGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * The nose of the parked Jeep is on a slab at height 5.5, so that is its place. The slope under
     * its middle is at 4.25, and the eyes are 1.74 above that and 1.35 behind.
     */
    public static void ridersOnASlopeSitInTheJeepAndNotAboveIt(GameTestHelper helper) {
        ramp(helper);
        VehicleEntity jeep = jeepAt(helper, 18.0, 5.5);
        Player driver = VehicleTestRig.mockDriver(helper, jeep);
        Player passenger = helper.makeMockPlayer(GameType.SURVIVAL);
        passenger.setPos(jeep.position());
        jeep.setRider(1, passenger);
        helper.startSequence()
                .thenExecuteAfter(
                        5,
                        () -> {
                            for (Player rider : new Player[] {driver, passenger}) {
                                Vec3 eyes = inTest(helper, rider.getEyePosition());
                                String where = "the eyes are at " + eyes;
                                helper.assertTrue(Math.abs(eyes.x - 16.65) < 0.1, where);
                                helper.assertTrue(Math.abs(eyes.y - 5.99) < 0.1, where);
                            }
                        })
                .thenSucceed();
    }

    /** The place of the Jeep goes up by half a block at each slab, and its riders do not. */
    public static void upASlopeTheDriverRisesEvenlyWithNoHopAtASlab(GameTestHelper helper) {
        ramp(helper);
        VehicleEntity jeep = jeepAt(helper, 5.5, 1.0);
        jeep.car().speed = 8.0;
        Player driver = VehicleTestRig.mockDriver(helper, jeep);
        VehicleTestRig.hold(jeep, CarInput.GAS);
        double[] last = new double[] {Double.NaN, Double.NaN};
        int[] ticks = new int[1];
        helper.onEachTick(() -> {
            double x = inTest(helper, jeep.position()).x;
            double y = inTest(helper, driver.getEyePosition()).y;
            // All wheels are on the slope, and the nose is not over its end yet.
            if (last[0] > RAMP + 2.5 && x < RAMP + STEPS - 3.5) {
                double rise = y - last[1];
                double even = (x - last[0]) / 2.0;
                helper.assertTrue(
                        Math.abs(rise - even) < 0.03,
                        "in one tick he rose by " + rise + " and not by " + even);
                ticks[0]++;
            }
            last[0] = x;
            last[1] = y;
        });
        helper.startSequence()
                .thenWaitUntil(
                        () -> helper.assertTrue(ticks[0] >= 4, "only " + ticks[0] + " ticks"))
                .thenSucceed();
    }

    /** The right door is off: nobody hears or sees one there. The left one moves as always. */
    public static void gettingInOnASideWithNoDoorSendsNoDoorEvent(GameTestHelper helper) {
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(12, 1, 12), 0.0F);
        jeep.removeLastPart();
        VehicleTestRig.Connected observer =
                VehicleTestRig.connectedPlayer(helper, new BlockPos(18, 1, 12));
        helper.startSequence()
                .thenWaitUntil(() -> VehicleStateGameTests.assertSees(helper, observer, jeep))
                .thenExecute(() -> {
                    observer.sent().clear();
                    Player[] players = new Player[4];
                    for (int seat = 0; seat < players.length; seat++) {
                        players[seat] = helper.makeMockPlayer(GameType.SURVIVAL);
                        VehicleSeats.board(jeep, players[seat]);
                        helper.assertValueEqual(jeep.seatOf(players[seat]), seat, "seat");
                    }
                    byte left = VehicleEntity.EVENT_DOOR_LEFT;
                    VehicleStateGameTests.assertEvents(helper, observer, jeep, List.of(left, left));

                    observer.sent().clear();
                    for (Player player : players) {
                        player.stopRiding();
                    }
                    VehicleStateGameTests.assertEvents(helper, observer, jeep, List.of(left, left));
                })
                .thenSucceed();
    }

    private static void ramp(GameTestHelper helper) {
        pave(helper);
        for (int step = 0; step < STEPS; step++) {
            int x = RAMP + step;
            int whole = (step + 1) / 2;
            if (whole > 0) {
                fill(helper, x, 1, 1, x, whole, 22, Blocks.STONE);
            }
            if (step % 2 == 0) {
                fill(helper, x, whole + 1, 1, x, whole + 1, 22, Blocks.STONE_SLAB);
            }
        }
    }

    private static VehicleEntity jeepAt(GameTestHelper helper, double x, double y) {
        Vec3 place = helper.absoluteVec(new Vec3(x, y, LANE));
        return VehicleTestRig.builtAt(helper, VehicleKind.JEEP, place, EAST);
    }

    private static Vec3 inTest(GameTestHelper helper, Vec3 place) {
        return place.subtract(helper.absoluteVec(Vec3.ZERO));
    }
}
