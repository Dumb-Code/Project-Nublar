package net.dumbcode.projectnublar.gametest.vehicle;

import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.allDropped;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.dropped;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.player;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.reload;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.withEntityDrops;

import net.dumbcode.projectnublar.entity.vehicle.TruckEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleExtras;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSectionEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleWinch;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.network.c2s.VehicleActionPayload;
import net.dumbcode.projectnublar.network.c2s.VehicleStatePayload;
import net.dumbcode.projectnublar.network.s2c.VehicleCorrectionPayload;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.JukeboxPlayable;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The GameTests of the extras of a vehicle (F4.3): the winch, the car radio and the soft top key.
 *
 * <p>A Jeep at yaw 0 looks to the south (+z). Its winch is 2.8 blocks ahead of its place and 0.8
 * above the ground.
 */
public final class VehicleExtrasGameTests {
    private static final BlockPos MIDDLE = new BlockPos(12, 1, 12);
    private static final BlockPos NORTH_SIDE = new BlockPos(12, 1, 5);
    private static final BlockPos LOG = new BlockPos(12, 1, 17);
    private static final Vec3 BESIDE = new Vec3(18.5, 1.0, 12.5);
    private static final float SOUTH = 0.0F;
    private static final int SOFT_TOP = 2;
    private static final int OPEN = 3;

    /** Two keys in one tick are one: the server listens again after two ticks. */
    private static final int BETWEEN_KEYS = 3;

    /** The test song: half a second, and the pause of one second that vanilla adds. */
    private static final int SONG_TICKS = 30;

    private VehicleExtrasGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- The hook ----

    /** One log is nearer but behind, and one is nearer but far to the side. */
    public static void theWinchHooksTheNearestLogAheadAndNotOneBehind(GameTestHelper helper) {
        VehicleEntity jeep = jeepWithDriver(helper, new BlockPos(12, 1, 8));
        helper.setBlock(new BlockPos(12, 1, 3), Blocks.OAK_LOG);
        helper.setBlock(new BlockPos(16, 1, 13), Blocks.OAK_LOG);
        helper.setBlock(new BlockPos(12, 1, 21), Blocks.OAK_LOG);
        helper.setBlock(LOG, Blocks.OAK_LOG);
        press(jeep, VehicleActionPayload.WINCH);
        assertHookedOn(helper, jeep, LOG);
        helper.succeed();
    }

    /** The log is 16.2 blocks from the winch, and one block nearer 15.2. */
    public static void noAnchorBeyondSixteenBlocks(GameTestHelper helper) {
        VehicleEntity jeep = jeepWithDriver(helper, new BlockPos(12, 1, 3));
        helper.setBlock(new BlockPos(12, 1, 22), Blocks.OAK_LOG);
        helper.startSequence()
                .thenExecute(() -> {
                    press(jeep, VehicleActionPayload.WINCH);
                    helper.assertFalse(VehicleWinch.isHooked(jeep), "it holds on from too far");
                    helper.setBlock(new BlockPos(12, 1, 21), Blocks.OAK_LOG);
                })
                .thenExecuteAfter(
                        BETWEEN_KEYS,
                        () -> {
                            press(jeep, VehicleActionPayload.WINCH);
                            assertHookedOn(helper, jeep, new BlockPos(12, 1, 21));
                        })
                .thenSucceed();
    }

    /** A wall stands between the Jeep and the log. */
    public static void theHookDoesNotGoThroughAWall(GameTestHelper helper) {
        VehicleEntity jeep = jeepWithDriver(helper, NORTH_SIDE);
        helper.setBlock(LOG, Blocks.OAK_LOG);
        fill(helper, new BlockPos(8, 1, 12), new BlockPos(16, 4, 12), Blocks.STONE);
        press(jeep, VehicleActionPayload.WINCH);
        helper.assertFalse(VehicleWinch.isHooked(jeep), "it holds on through the wall");
        helper.succeed();
    }

    public static void theTruckHasNoWinch(GameTestHelper helper) {
        VehicleEntity truck =
                VehicleTestRig.built(helper, VehicleKind.TRUCK, new BlockPos(12, 1, 12), SOUTH);
        VehicleTestRig.mockDriver(helper, truck);
        helper.setBlock(LOG, Blocks.OAK_LOG);
        press(truck, VehicleActionPayload.WINCH);
        helper.assertFalse(VehicleWinch.isHooked(truck), "a truck has a winch");
        helper.succeed();
    }

    public static void onlyTheDriverCanHook(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, NORTH_SIDE, SOUTH);
        helper.setBlock(LOG, Blocks.OAK_LOG);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        VehicleTestRig.Connected passenger = VehicleTestRig.connectedPlayer(helper, MIDDLE);
        jeep.setRider(1, passenger.player());
        VehicleActionPayload key =
                new VehicleActionPayload(jeep.getId(), VehicleActionPayload.WINCH);
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertValueEqual(jeep.seatOf(passenger.player()), 1, "his seat");
                            key.handle(passenger.player());
                            helper.assertFalse(
                                    VehicleWinch.isHooked(jeep), "a passenger used the winch");
                            key.handle(driver.player());
                            assertHookedOn(helper, jeep, LOG);
                        })
                .thenSucceed();
    }

    /** The key again, a broken log, and a driver who gets out: each lets the hook go. */
    public static void theCableLetsGoWhenTheLogIsBroken(GameTestHelper helper) {
        VehicleEntity jeep = jeepWithDriver(helper, NORTH_SIDE);
        helper.setBlock(LOG, Blocks.OAK_LOG);
        helper.startSequence()
                .thenExecute(() -> press(jeep, VehicleActionPayload.WINCH))
                .thenExecuteAfter(
                        BETWEEN_KEYS,
                        () -> {
                            assertHookedOn(helper, jeep, LOG);
                            press(jeep, VehicleActionPayload.WINCH);
                            helper.assertFalse(VehicleWinch.isHooked(jeep), "the key again");
                        })
                .thenExecuteAfter(BETWEEN_KEYS, () -> press(jeep, VehicleActionPayload.WINCH))
                .thenExecuteAfter(
                        BETWEEN_KEYS,
                        () -> {
                            assertHookedOn(helper, jeep, LOG);
                            helper.setBlock(LOG, Blocks.STONE);
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertFalse(VehicleWinch.isHooked(jeep), "it holds on to stone");
                            helper.setBlock(LOG, Blocks.OAK_LOG);
                            press(jeep, VehicleActionPayload.WINCH);
                            assertHookedOn(helper, jeep, LOG);
                            jeep.driver().stopRiding();
                        })
                .thenExecuteAfter(
                        2,
                        () -> helper.assertFalse(VehicleWinch.isHooked(jeep), "nobody drives it"))
                .thenSucceed();
    }

    /** The other Jeep is moved to the side by hand and then taken away. */
    public static void aCableOnAMovingVehicleFollowsItAndLetsGoWhenItIsRemoved(
            GameTestHelper helper) {
        VehicleEntity jeep = jeepWithDriver(helper, NORTH_SIDE);
        VehicleEntity ahead =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(12, 1, 17), SOUTH);
        Vec3 tail = helper.absoluteVec(new Vec3(12.5, 1.8, 14.41));
        helper.startSequence()
                .thenExecute(() -> {
                    press(jeep, VehicleActionPayload.WINCH);
                    helper.assertValueEqual(jeep.winchEntityId(), ahead.getId(), "the anchor");
                    assertHookAt(helper, jeep, tail);
                    Vec3 place = ahead.position();
                    ahead.snapTo(place.x + 1.5, place.y, place.z + 0.5, SOUTH, 0.0F);
                    assertHookAt(helper, jeep, tail.add(1.5, 0.0, 0.5));
                })
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertTrue(VehicleWinch.isHooked(jeep), "it let go");
                            ahead.discard();
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertFalse(VehicleWinch.isHooked(jeep), "it holds on to air");
                            helper.assertValueEqual(jeep.winchEntityId(), 0, "the anchor");
                        })
                .thenSucceed();
    }

    // ---- The pull ----

    public static void theWinchPullBitIsOnOnlyWhileTheDriverHoldsGas(GameTestHelper helper) {
        VehicleEntity jeep = jeepWithDriver(helper, NORTH_SIDE);
        helper.setBlock(LOG, Blocks.OAK_LOG);
        helper.startSequence()
                .thenExecute(() -> VehicleTestRig.hold(jeep, CarInput.GAS))
                .thenExecuteAfter(
                        2,
                        () -> {
                            assertPulls(helper, jeep, false, "with no cable");
                            VehicleTestRig.hold(jeep, 0);
                            press(jeep, VehicleActionPayload.WINCH);
                        })
                .thenExecuteAfter(
                        3,
                        () -> {
                            assertPulls(helper, jeep, false, "with no gas");
                            VehicleTestRig.hold(jeep, CarInput.GAS);
                        })
                .thenExecuteAfter(
                        3,
                        () -> {
                            assertPulls(helper, jeep, true, "with gas");
                            VehicleTestRig.hold(jeep, 0);
                        })
                .thenExecuteAfter(3, () -> assertPulls(helper, jeep, false, "after the gas"))
                .thenSucceed();
    }

    /** On flat ground: 2 blocks per second, and it stands before the log with the gas held. */
    public static void theWinchPullsAJeepToALogAndStopsBeforeIt(GameTestHelper helper) {
        VehicleEntity jeep = jeepWithDriver(helper, NORTH_SIDE);
        helper.setBlock(LOG, Blocks.OAK_LOG);
        double[] at = new double[1];
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            press(jeep, VehicleActionPayload.WINCH);
                            VehicleTestRig.hold(jeep, CarInput.GAS);
                        })
                .thenExecuteAfter(20, () -> at[0] = jeep.getZ())
                .thenExecuteAfter(
                        20,
                        () -> {
                            double way = jeep.getZ() - at[0];
                            helper.assertTrue(
                                    Math.abs(way - 2.0) < 0.05, "it went " + way + " in a second");
                        })
                .thenExecuteAfter(
                        140,
                        () -> {
                            helper.assertFalse(VehicleWinch.isHooked(jeep), "it holds on");
                            helper.assertValueEqual(jeep.car().speed, 0.0, "the speed");
                            double left = helper.absoluteVec(Vec3.ZERO).z + 17.0 - nose(jeep);
                            helper.assertTrue(
                                    left > 0.3 && left < 1.6, "the log is " + left + " ahead");
                        })
                .thenSucceed();
    }

    /** The post is 4 fences high and 4 blocks behind the edge of the hole. */
    public static void theWinchPullsAJeepOutOfATwoBlockHoleToAPost(GameTestHelper helper) {
        pullsOut(helper, 4, Blocks.OAK_FENCE);
    }

    /** The trunk is 2 logs high: from the hole the Jeep only just sees its upper one. */
    public static void theWinchPullsAJeepOutOfATwoBlockHoleToALowTreeTrunk(GameTestHelper helper) {
        pullsOut(helper, 2, Blocks.OAK_LOG);
    }

    private static void pullsOut(GameTestHelper helper, int height, Block anchor) {
        bank(helper, 2);
        fill(helper, new BlockPos(12, 3, 17), new BlockPos(12, 2 + height, 17), anchor);
        VehicleEntity jeep = jeepWithDriver(helper, new BlockPos(12, 1, 3));
        double floor = jeep.getY();
        double[] rise = new double[] {floor, 0.0};
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            press(jeep, VehicleActionPayload.WINCH);
                            helper.assertTrue(
                                    VehicleWinch.isHooked(jeep), "nothing holds the hook");
                            VehicleTestRig.hold(jeep, CarInput.GAS);
                        })
                .thenExecuteFor(
                        240,
                        () -> {
                            double step = jeep.getY() - rise[0];
                            helper.assertTrue(
                                    step <= 0.05 + 1.0E-6 && step >= -0.0501,
                                    "it jumped by " + step + " at " + jeep.position());
                            rise[0] = jeep.getY();
                            rise[1] = Math.max(rise[1], step);
                        })
                .thenExecute(() -> {
                    helper.assertTrue(rise[1] > 0.049, "it never rose: " + rise[1]);
                    helper.assertTrue(jeep.onGround(), "it hangs in the air");
                    helper.assertTrue(
                            Math.abs(jeep.getY() - floor - 2.0) < 1.0E-4,
                            "it is " + (jeep.getY() - floor) + " above the floor of the hole");
                    double out = nose(jeep) - helper.absoluteVec(Vec3.ZERO).z - 12.0;
                    helper.assertTrue(out > 3.0, "its nose is " + out + " blocks out of the hole");
                })
                .thenSucceed();
    }

    /** The same cable for a player's own client: the server takes each of its moves. */
    public static void aConnectedHonestWinchLiftIsNeverSetBackAndARiseWithNoWinchIs(
            GameTestHelper helper) {
        bank(helper, 2);
        fill(helper, new BlockPos(12, 3, 17), new BlockPos(12, 6, 17), Blocks.OAK_FENCE);
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(12, 1, 3), SOUTH);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        double floor = jeep.getY();
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            press(jeep, VehicleActionPayload.WINCH);
                            helper.assertTrue(
                                    VehicleWinch.isHooked(jeep), "nothing holds the hook");
                            tellGas(driver, jeep, true);
                        })
                .thenExecuteFor(240, () -> driver.honestTicks(CarInput.GAS, 1))
                .thenExecute(() -> {
                    helper.assertValueEqual(setBacks(driver), 0, "the times it was set back");
                    helper.assertTrue(
                            Math.abs(jeep.getY() - floor - 2.0) < 1.0E-4,
                            "it is " + (jeep.getY() - floor) + " above the floor of the hole");
                    helper.assertFalse(VehicleWinch.isHooked(jeep), "it is not at its post");
                    tellGas(driver, jeep, false);
                })
                .thenIdle(60)
                // The same rise with no cable: 0.05 block per tick, up to 3 blocks.
                .thenExecuteFor(60, () -> rise(driver, jeep))
                .thenExecute(() -> {
                    helper.assertTrue(setBacks(driver) > 0, "it rises with no winch");
                    helper.assertTrue(
                            jeep.getY() - floor < 4.5, "it got " + (jeep.getY() - floor) + " up");
                })
                .thenSucceed();
    }

    /** The log goes while the Jeep hangs at the bank. Its client knows it 10 ticks later. */
    public static void anHonestDriverWhoseAnchorBreaksInTheLiftIsNotSetBack(GameTestHelper helper) {
        bank(helper, 2);
        fill(helper, new BlockPos(12, 3, 17), new BlockPos(12, 6, 17), Blocks.OAK_FENCE);
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(12, 1, 3), SOUTH);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        double floor = jeep.getY();
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            press(jeep, VehicleActionPayload.WINCH);
                            tellGas(driver, jeep, true);
                        })
                .thenWaitUntil(() -> {
                    driver.honestTicks(CarInput.GAS, 1);
                    helper.assertTrue(jeep.getY() - floor > 1.0, "it does not hang yet");
                })
                .thenExecute(() ->
                        fill(helper, new BlockPos(12, 3, 17), new BlockPos(12, 6, 17), Blocks.AIR))
                // What his client still sends: it rises on, until the news is there.
                .thenExecuteFor(10, () -> rise(driver, jeep))
                .thenExecuteFor(40, () -> driver.honestTicks(CarInput.GAS, 1))
                .thenExecute(() -> {
                    helper.assertValueEqual(setBacks(driver), 0, "the times it was set back");
                    helper.assertTrue(
                            Math.abs(jeep.getY() - floor) < 1.0E-4 && jeep.onGround(),
                            "it is " + (jeep.getY() - floor) + " above the floor");
                })
                .thenSucceed();
    }

    /** He lets the gas go at four heights, and each time the Jeep comes down into the hole. */
    public static void anHonestDriverWhoLetsTheGasGoInTheLiftIsNotSetBack(GameTestHelper helper) {
        bank(helper, 2);
        fill(helper, new BlockPos(12, 3, 17), new BlockPos(12, 6, 17), Blocks.OAK_FENCE);
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(12, 1, 3), SOUTH);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        double floor = jeep.getY();
        double[] highest = new double[1];
        // The hook needs a free line over the edge, so the Jeep first comes to the bank from afar.
        GameTestSequence sequence =
                helper.startSequence()
                        .thenExecuteAfter(
                                2,
                                () -> {
                                    press(jeep, VehicleActionPayload.WINCH);
                                    helper.assertTrue(
                                            VehicleWinch.isHooked(jeep), "nothing holds the hook");
                                    tellGas(driver, jeep, true);
                                })
                        .thenExecuteFor(60, () -> driver.honestTicks(CarInput.GAS, 1))
                        .thenExecute(() -> tellGas(driver, jeep, false))
                        .thenExecuteFor(30, () -> driver.honestTicks(0, 1));
        for (int ticks = 34; ticks <= 40; ticks += 2) {
            sequence.thenExecute(() -> tellGas(driver, jeep, true))
                    .thenExecuteFor(ticks, () -> driver.honestTicks(CarInput.GAS, 1))
                    .thenExecute(() -> {
                        highest[0] = Math.max(highest[0], jeep.getY() - floor);
                        tellGas(driver, jeep, false);
                    })
                    .thenExecuteFor(30, () -> driver.honestTicks(0, 1));
        }
        sequence.thenExecute(
                        () -> {
                            helper.assertTrue(highest[0] > 1.0, "it never hung: " + highest[0]);
                            helper.assertValueEqual(
                                    setBacks(driver), 0, "the times it was set back");
                            helper.assertTrue(
                                    Math.abs(jeep.getY() - floor) < 1.0E-4 && jeep.onGround(),
                                    "it is " + (jeep.getY() - floor) + " above the floor");
                        })
                .thenSucceed();
    }

    /** A changed client on a cable: it hangs 3 blocks up at most and goes no faster than it. */
    public static void aChangedClientOnACableNeitherFliesNorHoversAway(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, NORTH_SIDE, SOUTH);
        helper.setBlock(new BlockPos(12, 1, 20), Blocks.OAK_LOG);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        Vec3 start = jeep.position();
        double[] at = new double[1];
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            driver.honestTicks(0, 1);
                            press(jeep, VehicleActionPayload.WINCH);
                            helper.assertTrue(
                                    VehicleWinch.isHooked(jeep), "nothing holds the hook");
                            tellGas(driver, jeep, true);
                        })
                .thenIdle(3)
                .thenExecuteFor(100, () -> rise(driver, jeep))
                .thenExecute(() -> {
                    double up = jeep.getY() - start.y;
                    helper.assertTrue(up > 2.9 && up < 3.4, "it hangs " + up + " blocks up");
                    at[0] = jeep.getZ();
                })
                .thenExecuteFor(20, () -> send(driver, jeep, 0.0, 0.0, 0.5))
                .thenExecute(() -> {
                    double way = jeep.getZ() - at[0];
                    helper.assertTrue(way < 4.0, "it flew " + way + " blocks in a second");
                })
                .thenSucceed();
    }

    // ---- The radio ----

    public static void aDiscGoesInAndASecondDiscOfTheSameKindStartsTheSongAgain(
            GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, SOUTH);
        Player player = player(helper, BESIDE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MUSIC_DISC_CAT));
        click(player, jeep);
        helper.assertTrue(player.getVehicle() == null, "he got in with the disc");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the disc is still in his hand");
        helper.assertTrue(jeep.disc().is(Items.MUSIC_DISC_CAT), "the disc is not in");
        helper.assertTrue(jeep.flag(VehicleEntity.RADIO_ON), "the radio is off");
        helper.assertValueEqual(jeep.radioStart(), (byte) 1, "the starts of the radio");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MUSIC_DISC_CAT));
        click(player, jeep);
        helper.assertValueEqual(jeep.radioStart(), (byte) 2, "the starts of the radio");
        helper.assertValueEqual(jeep.disc().getCount(), 1, "discs in the radio");
        helper.assertValueEqual(
                player.getInventory().countItem(Items.MUSIC_DISC_CAT), 1, "discs that he has");

        // The first disc is in his hand again, so he puts it away.
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MUSIC_DISC_BLOCKS));
        click(player, jeep);
        helper.assertTrue(jeep.disc().is(Items.MUSIC_DISC_BLOCKS), "the other disc is not in");
        helper.assertValueEqual(
                player.getInventory().countItem(Items.MUSIC_DISC_CAT), 1, "discs that he has");
        helper.succeed();
    }

    public static void atTheEndOfTheSongTheRadioBitGoesOffAndTheDiscStays(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, SOUTH);
        Player player = player(helper, BESIDE);
        helper.startSequence()
                .thenExecute(() -> putIn(player, jeep, shortDisc()))
                .thenExecuteAfter(
                        SONG_TICKS - 5,
                        () ->
                                helper.assertTrue(
                                        jeep.flag(VehicleEntity.RADIO_ON),
                                        "the song ended too early"))
                .thenExecuteAfter(
                        10,
                        () -> {
                            helper.assertFalse(
                                    jeep.flag(VehicleEntity.RADIO_ON), "the song never ends");
                            helper.assertTrue(jeep.disc().is(Items.MUSIC_DISC_CAT), "no disc");
                        })
                .thenSucceed();
    }

    public static void aPlayerWhoStartsToTrackDuringTheSongGetsTheBitOn(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, SOUTH);
        putIn(player(helper, BESIDE), jeep, new ItemStack(Items.MUSIC_DISC_CAT));
        VehicleTestRig.Connected[] newcomer = new VehicleTestRig.Connected[1];
        helper.startSequence()
                .thenExecuteAfter(
                        10,
                        () ->
                                newcomer[0] =
                                        VehicleTestRig.connectedPlayer(
                                                helper, new BlockPos(4, 1, 4)))
                .thenWaitUntil(() -> assertSees(helper, newcomer[0], jeep))
                .thenExecute(() ->
                        helper.assertTrue(
                                hearsRadio(newcomer[0], jeep),
                                "he does not know that the radio plays"))
                .thenSucceed();
    }

    public static void aPlayerWhoStartsToTrackAfterTheEndGetsTheBitOff(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, SOUTH);
        putIn(player(helper, BESIDE), jeep, shortDisc());
        VehicleTestRig.Connected[] newcomer = new VehicleTestRig.Connected[1];
        helper.startSequence()
                .thenExecuteAfter(
                        SONG_TICKS + 5,
                        () ->
                                newcomer[0] =
                                        VehicleTestRig.connectedPlayer(
                                                helper, new BlockPos(4, 1, 4)))
                .thenWaitUntil(() -> assertSees(helper, newcomer[0], jeep))
                .thenExecute(() ->
                        helper.assertFalse(
                                hearsRadio(newcomer[0], jeep),
                                "the song starts for him after its end"))
                .thenSucceed();
    }

    public static void sneakAndAnEmptyHandTakeTheDiscOutBeforeTheGoodsOpen(GameTestHelper helper) {
        VehicleEntity truck =
                VehicleTestRig.built(helper, VehicleKind.TRUCK, new BlockPos(12, 1, 14), SOUTH);
        VehicleTestRig.Connected guest = VehicleTestRig.connectedPlayer(helper, MIDDLE);
        ServerPlayer player = guest.player();
        player.setPos(helper.absoluteVec(BESIDE));
        putIn(player, truck, new ItemStack(Items.MUSIC_DISC_CAT));
        player.setShiftKeyDown(true);
        click(player, truck);
        helper.assertTrue(player.getMainHandItem().is(Items.MUSIC_DISC_CAT), "no disc in his hand");
        helper.assertTrue(truck.disc().isEmpty(), "the disc is still in");
        helper.assertFalse(truck.flag(VehicleEntity.RADIO_ON), "the radio plays on");
        helper.assertTrue(player.containerMenu == player.inventoryMenu, "the goods opened");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        click(player, truck);
        helper.assertTrue(player.containerMenu != player.inventoryMenu, "the goods stay shut");
        player.closeContainer();
        helper.assertTrue(truck instanceof TruckEntity && truck.disc().isEmpty(), "a second disc");
        helper.succeed();
    }

    /** Five hits, and {@code /kill}; each with the game rule for entity drops off. */
    public static void aBrokenJeepDropsItsDisc(GameTestHelper helper) {
        VehicleEntity hit = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, SOUTH);
        VehicleEntity killed =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(5, 1, 5), SOUTH);
        Player player = player(helper, BESIDE);
        putIn(player, hit, new ItemStack(Items.MUSIC_DISC_CAT));
        putIn(player, killed, new ItemStack(Items.MUSIC_DISC_BLOCKS));
        VehicleSectionEntity section = hit.section(0);
        helper.startSequence()
                .thenExecuteAfter(1, () -> player.attack(section))
                .thenExecuteAfter(2, () -> player.attack(section))
                .thenExecuteAfter(2, () -> player.attack(section))
                .thenExecuteAfter(2, () -> player.attack(section))
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertValueEqual(allDropped(helper), 0, "drops too early");
                            withEntityDrops(helper, false, () -> player.attack(section));
                            helper.assertTrue(hit.isRemoved(), "five hits did not break it");
                            helper.assertValueEqual(
                                    dropped(helper, Items.MUSIC_DISC_CAT), 1, "discs");
                            withEntityDrops(helper, false, () -> killed.kill(helper.getLevel()));
                            helper.assertValueEqual(
                                    dropped(helper, Items.MUSIC_DISC_BLOCKS), 1, "discs");
                            helper.assertValueEqual(allDropped(helper), 2, "all drops");
                        })
                .thenSucceed();
    }

    public static void afterAReloadTheDiscIsInAndTheRadioIsOff(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, SOUTH);
        putIn(player(helper, BESIDE), jeep, new ItemStack(Items.MUSIC_DISC_CAT));
        helper.assertTrue(jeep.flag(VehicleEntity.RADIO_ON), "the radio is off");
        VehicleEntity loaded = reload(helper, jeep);
        helper.assertTrue(loaded.disc().is(Items.MUSIC_DISC_CAT), "the disc is gone");
        helper.assertFalse(loaded.flag(VehicleEntity.RADIO_ON), "the radio plays after a reload");
        helper.succeed();
    }

    /** As an End gateway: the vehicle stays the same one, and the log is still in its reach. */
    public static void aPortalInsideOneLevelStopsTheMusicAndLetsTheHookGo(GameTestHelper helper) {
        VehicleEntity jeep = jeepWithDriver(helper, NORTH_SIDE);
        helper.setBlock(LOG, Blocks.OAK_LOG);
        putIn(player(helper, BESIDE), jeep, new ItemStack(Items.MUSIC_DISC_CAT));
        Vec3 to = helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(17, 1, 7)));
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            press(jeep, VehicleActionPayload.WINCH);
                            assertHookedOn(helper, jeep, LOG);
                            helper.assertTrue(
                                    jeep.flag(VehicleEntity.RADIO_ON), "the radio is off");
                            jeep.setAsInsidePortal(
                                    new PortalExit.PortalTo(helper.getLevel(), to),
                                    jeep.blockPosition());
                        })
                .thenWaitUntil(() -> VehiclePortalGameTests.assertPlace(helper, jeep, to))
                .thenExecute(() -> {
                    helper.assertFalse(jeep.flag(VehicleEntity.RADIO_ON), "the music goes on");
                    helper.assertTrue(jeep.disc().is(Items.MUSIC_DISC_CAT), "the disc is gone");
                    helper.assertFalse(VehicleWinch.isHooked(jeep), "it holds on to the log");
                })
                .thenSucceed();
    }

    // ---- The soft top ----

    public static void theRoofKeyClosesAnOpenJeepAndOpensItToTheOpenFormAgain(
            GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, SOUTH);
        VehicleTestRig.mockDriver(helper, jeep);
        jeep.setVariation(OPEN);
        helper.startSequence()
                .thenExecute(() -> {
                    press(jeep, VehicleActionPayload.ROOF);
                    helper.assertValueEqual(jeep.variation(), SOFT_TOP, "the roof");
                })
                .thenExecuteAfter(
                        BETWEEN_KEYS,
                        () -> {
                            press(jeep, VehicleActionPayload.ROOF);
                            helper.assertValueEqual(jeep.variation(), OPEN, "the roof");
                            jeep.setVariation(1);
                        })
                .thenExecuteAfter(BETWEEN_KEYS, () -> press(jeep, VehicleActionPayload.ROOF))
                .thenExecuteAfter(
                        BETWEEN_KEYS,
                        () -> {
                            helper.assertValueEqual(jeep.variation(), SOFT_TOP, "the roof");
                            press(jeep, VehicleActionPayload.ROOF);
                            helper.assertValueEqual(jeep.variation(), 1, "the roll bar");
                        })
                .thenSucceed();
    }

    /** A block is 2 blocks above the ground over the rear seat. */
    public static void theRoofStaysOpenUnderALowCeiling(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, SOUTH);
        VehicleTestRig.mockDriver(helper, jeep);
        helper.setBlock(new BlockPos(12, 3, 11), Blocks.STONE);
        press(jeep, VehicleActionPayload.ROOF);
        helper.assertValueEqual(jeep.variation(), 1, "the roof");
        helper.succeed();
    }

    public static void theRoofKeyDoesNothingOnATruck(GameTestHelper helper) {
        VehicleEntity truck =
                VehicleTestRig.built(helper, VehicleKind.TRUCK, new BlockPos(12, 1, 14), SOUTH);
        VehicleTestRig.mockDriver(helper, truck);
        press(truck, VehicleActionPayload.ROOF);
        helper.assertValueEqual(truck.variation(), 1, "the form of the truck");
        helper.succeed();
    }

    public static void aClosedSoftTopStopsABite(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, SOUTH);
        Player driver = VehicleTestRig.mockDriver(helper, jeep);
        Mob rex =
                helper.spawn(
                        EntityInit.TYRANNOSAURUS_REX.get(),
                        new BlockPos(12, 1, 20),
                        EntitySpawnReason.COMMAND);
        rex.setNoAi(true);
        press(jeep, VehicleActionPayload.ROOF);
        rex.doHurtTarget(helper.getLevel(), driver);
        helper.assertValueEqual(driver.getHealth(), 20.0F, "his health under the roof");
        helper.startSequence()
                .thenExecuteAfter(
                        BETWEEN_KEYS,
                        () -> {
                            press(jeep, VehicleActionPayload.ROOF);
                            rex.doHurtTarget(helper.getLevel(), driver);
                            helper.assertTrue(driver.getHealth() < 20.0F, "the bite hurts nobody");
                        })
                .thenSucceed();
    }

    // ---- Helpers ----

    private static VehicleEntity jeepWithDriver(GameTestHelper helper, BlockPos at) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, at, SOUTH);
        VehicleTestRig.mockDriver(helper, jeep);
        return jeep;
    }

    /** Presses a key of the driver, as the server hears it. */
    private static void press(VehicleEntity vehicle, byte action) {
        VehicleExtras.action(vehicle, vehicle.driver(), action);
    }

    /** Fills the south half of the arena, so that its north half is a hole. */
    private static void bank(GameTestHelper helper, int height) {
        fill(helper, new BlockPos(8, 1, 12), new BlockPos(16, height, 22), Blocks.STONE);
    }

    private static void fill(GameTestHelper helper, BlockPos from, BlockPos to, Block block) {
        BlockPos.betweenClosed(from, to).forEach(pos -> helper.setBlock(pos, block));
    }

    private static double nose(VehicleEntity jeep) {
        return jeep.getZ() + 2.8;
    }

    private static void tellGas(
            VehicleTestRig.Connected driver, VehicleEntity vehicle, boolean gas) {
        int bits = gas ? CarModel.GAS : 0;
        new VehicleStatePayload(vehicle.getId(), bits, 0.0F, VehicleStatePayload.NO_LANDING)
                .handle(driver.player());
    }

    /** Sends a move that rises as a car on its cable does. */
    private static void rise(VehicleTestRig.Connected driver, VehicleEntity vehicle) {
        send(driver, vehicle, 0.0, 0.05, 0.0);
    }

    private static void send(
            VehicleTestRig.Connected driver, VehicleEntity vehicle, double x, double y, double z) {
        Vec3 to = vehicle.position().add(x, y, z);
        driver.move(to.x, to.y, to.z, vehicle.getYRot(), 0.0F, false);
    }

    private static int setBacks(VehicleTestRig.Connected driver) {
        return driver.sentPayloads(VehicleCorrectionPayload.class).size();
    }

    private static void click(Player player, VehicleEntity vehicle) {
        player.interactOn(vehicle, InteractionHand.MAIN_HAND, new Vec3(0.0, 1.0, 0.0));
    }

    private static void putIn(Player player, VehicleEntity vehicle, ItemStack disc) {
        player.setItemInHand(InteractionHand.MAIN_HAND, disc);
        click(player, vehicle);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    /** A disc with a song of half a second. */
    private static ItemStack shortDisc() {
        ItemStack disc = new ItemStack(Items.MUSIC_DISC_CAT);
        JukeboxSong song =
                new JukeboxSong(
                        SoundEvents.NOTE_BLOCK_BELL, Component.literal("A short song"), 0.5F, 1);
        disc.set(DataComponents.JUKEBOX_PLAYABLE, new JukeboxPlayable(Holder.direct(song)));
        return disc;
    }

    private static void assertSees(
            GameTestHelper helper, VehicleTestRig.Connected player, VehicleEntity vehicle) {
        helper.assertTrue(
                player.sent().stream()
                        .anyMatch(packet ->
                                packet instanceof ClientboundAddEntityPacket add
                                        && add.getId() == vehicle.getId()),
                "he does not see the vehicle yet");
    }

    /** Returns whether a player was told that the radio plays. No other value has this bit. */
    private static boolean hearsRadio(VehicleTestRig.Connected player, VehicleEntity vehicle) {
        return player.sent().stream()
                .anyMatch(packet ->
                        packet instanceof ClientboundSetEntityDataPacket data
                                && data.id() == vehicle.getId()
                                && data.packedItems().stream()
                                        .anyMatch(item ->
                                                item.value() instanceof Integer bits
                                                        && (bits & VehicleEntity.RADIO_ON) != 0));
    }

    private static void assertHookedOn(GameTestHelper helper, VehicleEntity jeep, BlockPos block) {
        helper.assertValueEqual(
                jeep.winchBlock(), helper.absolutePos(block), "the block that holds the hook");
    }

    private static void assertHookAt(GameTestHelper helper, VehicleEntity jeep, Vec3 place) {
        Vec3 hook = VehicleWinch.hook(jeep);
        helper.assertTrue(
                hook != null && hook.closerThan(place, 0.02),
                "the hook is at " + hook + ", not at " + place);
    }

    private static void assertPulls(
            GameTestHelper helper, VehicleEntity jeep, boolean expected, String when) {
        helper.assertTrue(
                jeep.flag(VehicleEntity.WINCH_PULL) == expected,
                "the winch " + (expected ? "does not pull " : "pulls ") + when);
    }
}
