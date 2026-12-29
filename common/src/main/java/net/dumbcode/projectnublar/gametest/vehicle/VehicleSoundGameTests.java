package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleMoveCheck;
import net.dumbcode.projectnublar.entity.vehicle.VehicleNoise;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.network.c2s.VehicleActionPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SculkSensorBlock;
import net.minecraft.world.level.block.entity.SculkSensorBlockEntity;
import net.minecraft.world.level.block.state.properties.SculkSensorPhase;
import net.minecraft.world.phys.Vec3;

/**
 * The GameTests of the sounds that the server sends (F4.3): the horn, the crashes and the thud on a
 * closed roof. They read the sound packets that the client of a player beside the vehicle gets.
 *
 * <p>The long track is 64 blocks from west to east and 24 wide. Every car looks to the east.
 */
public final class VehicleSoundGameTests {
    private static final BlockPos MIDDLE = new BlockPos(12, 1, 12);
    private static final BlockPos BESIDE = new BlockPos(12, 1, 18);
    private static final float EAST = -90.0F;

    /** The server takes the moves of a car only after a tick in which its driver rode it. */
    private static final int START_TICKS = 2;

    /** The west face of the wall across the track. */
    private static final int WALL = 35;

    private static final BlockPos BEHIND_THE_WALL = new BlockPos(38, 1, 12);

    /** The nose of a Jeep, in blocks ahead of its place. */
    private static final double JEEP_NOSE = 2.80;

    private static final double JEEP_LENGTH = 5.89;

    /** The middle of the track. */
    private static final double LANE = 12.5;

    private static final String JEEP_HORN = "vehicle.jeep_horn.play";
    private static final String TRUCK_HORN = "vehicle.truck_horn.play";
    private static final String BUMP = "vehicle.crash.slow_bump";
    private static final String CRASH = "vehicle.crash.hard_crash";

    private VehicleSoundGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- The horn ----

    public static void theHornPlaysOnceForTwoPressesInsideTenTicks(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, EAST);
        ServerPlayer driver = VehicleTestRig.connectedDriver(helper, jeep).player();
        Ear ear = new Ear(helper, BESIDE);
        List<String> once = List.of(JEEP_HORN);
        List<String> twice = List.of(JEEP_HORN, JEEP_HORN);
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> pressHorn(driver, jeep))
                .thenExecuteAfter(9, () -> pressHorn(driver, jeep))
                .thenExecuteAfter(1, () -> assertNames(helper, ear, jeep, once))
                .thenExecute(() -> pressHorn(driver, jeep))
                .thenExecuteAfter(1, () -> assertNames(helper, ear, jeep, twice))
                .thenExecute(() -> {
                    Heard horn = ear.sounds(jeep).getFirst();
                    helper.assertValueEqual(horn.volume(), 1.0F, "the volume of the horn");
                    helper.assertValueEqual(horn.source(), SoundSource.NEUTRAL, "its slider");
                })
                .thenExecute(ear::leave)
                .thenSucceed();
    }

    /** The limit of the server is the only one: the client sends as many presses as it likes. */
    public static void aChangedClientThatPressesInEachTickSoundsFourHornsInFortyTicks(
            GameTestHelper helper) {
        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, MIDDLE.east(6), EAST);
        ServerPlayer driver = VehicleTestRig.connectedDriver(helper, truck).player();
        Ear ear = new Ear(helper, BESIDE);
        helper.startSequence()
                .thenIdle(START_TICKS)
                .thenExecuteFor(
                        40,
                        () -> {
                            pressHorn(driver, truck);
                            pressHorn(driver, truck);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertNames(
                                    helper,
                                    ear,
                                    truck,
                                    List.of(TRUCK_HORN, TRUCK_HORN, TRUCK_HORN, TRUCK_HORN));
                            assertTenTicksApart(helper, ear.sounds(truck));
                            float volume = ear.sounds(truck).getFirst().volume();
                            helper.assertValueEqual(volume, 2.0F, "the horn of a truck");
                        })
                .thenExecute(ear::leave)
                .thenSucceed();
    }

    /** The horn of the press sounds in full; only the clients go on with one that is held. */
    public static void aPressAndAReleaseInOneTickStillSoundTheHornOnce(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, EAST);
        ServerPlayer driver = VehicleTestRig.connectedDriver(helper, jeep).player();
        Ear ear = new Ear(helper, BESIDE);
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            pressHorn(driver, jeep);
                            releaseHorn(driver, jeep);
                            assertHorn(helper, jeep, false);
                        })
                .thenExecuteAfter(20, () -> assertNames(helper, ear, jeep, List.of(JEEP_HORN)))
                .thenExecute(ear::leave)
                .thenSucceed();
    }

    public static void aHeldHornSendsOneSoundPacketAndNoMoreInFortyTicks(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, EAST);
        ServerPlayer driver = VehicleTestRig.connectedDriver(helper, jeep).player();
        Ear ear = new Ear(helper, BESIDE);
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> pressHorn(driver, jeep))
                .thenExecuteFor(40, () -> assertHorn(helper, jeep, true))
                .thenExecute(() -> assertNames(helper, ear, jeep, List.of(JEEP_HORN)))
                .thenExecute(ear::leave)
                .thenSucceed();
    }

    public static void tenSecondsOfHornLeaveNoBitAfterRelease(GameTestHelper helper) {
        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, MIDDLE.east(6), EAST);
        ServerPlayer driver = VehicleTestRig.connectedDriver(helper, truck).player();
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            assertHorn(helper, truck, false);
                            pressHorn(driver, truck);
                        })
                .thenExecuteFor(200, () -> assertHorn(helper, truck, true))
                .thenExecute(() -> releaseHorn(driver, truck))
                .thenExecuteFor(5, () -> assertHorn(helper, truck, false))
                .thenSucceed();
    }

    public static void theHornEndsWhenTheDriverGetsOut(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, EAST);
        ServerPlayer driver = VehicleTestRig.connectedDriver(helper, jeep).player();
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> pressHorn(driver, jeep))
                .thenExecuteAfter(
                        5,
                        () -> {
                            assertHorn(helper, jeep, true);
                            driver.stopRiding();
                        })
                .thenExecuteAfter(2, () -> assertHorn(helper, jeep, false))
                .thenSucceed();
    }

    /** The next driver sits down in the same tick, so the seat is never empty in a tick. */
    public static void theHornEndsWhenTheDriversChangeInOneTick(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, EAST);
        ServerPlayer driver = VehicleTestRig.connectedDriver(helper, jeep).player();
        ServerPlayer next = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> pressHorn(driver, jeep))
                .thenExecuteAfter(
                        5,
                        () -> {
                            assertHorn(helper, jeep, true);
                            driver.stopRiding();
                            jeep.setRider(0, next);
                            helper.assertTrue(jeep.driver() == next, "nobody took the wheel");
                        })
                .thenExecuteFor(5, () -> assertHorn(helper, jeep, false))
                .thenSucceed();
    }

    public static void aDriverWhoLeavesTheGameWithTheHornHeldLeavesNoHorn(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, EAST);
        VehicleTestGuest driver = VehicleTestGuest.join(helper, jeep.position());
        jeep.setRider(0, driver);
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> pressHorn(driver, jeep))
                .thenExecuteAfter(
                        2,
                        () -> {
                            assertHorn(helper, jeep, true);
                            VehicleTestGuest.leave(helper, driver);
                        })
                .thenExecuteAfter(2, () -> assertHorn(helper, jeep, false))
                .thenSucceed();
    }

    /** Nor can he sound it. */
    public static void aPassengersHornOffIsRefused(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, EAST);
        ServerPlayer driver = VehicleTestRig.connectedDriver(helper, jeep).player();
        ServerPlayer passenger = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        jeep.setRider(1, passenger);
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            pressHorn(passenger, jeep);
                            assertHorn(helper, jeep, false);
                            pressHorn(driver, jeep);
                            releaseHorn(passenger, jeep);
                        })
                .thenExecuteAfter(2, () -> assertHorn(helper, jeep, true))
                .thenSucceed();
    }

    /** A goat horn has the same number, 3. The sensor comes after the driver has got in. */
    public static void aSculkSensorHearsTheHorn(GameTestHelper helper) {
        BlockPos place = MIDDLE.north(5);
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, EAST);
        ServerPlayer driver = VehicleTestRig.connectedDriver(helper, jeep).player();
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> helper.setBlock(place, Blocks.SCULK_SENSOR))
                .thenExecuteAfter(
                        20,
                        () -> {
                            helper.assertValueEqual(
                                    SculkSensorBlock.getPhase(helper.getBlockState(place)),
                                    SculkSensorPhase.INACTIVE,
                                    "the sensor beside a Jeep that stands");
                            pressHorn(driver, jeep);
                        })
                .thenWaitUntil(() -> {
                    helper.assertValueEqual(
                            SculkSensorBlock.getPhase(helper.getBlockState(place)),
                            SculkSensorPhase.ACTIVE,
                            "the sensor after the horn");
                    helper.assertValueEqual(
                            helper.getBlockEntity(place, SculkSensorBlockEntity.class)
                                    .getLastVibrationFrequency(),
                            3,
                            "what the sensor heard");
                })
                .thenSucceed();
    }

    // ---- Crashes ----

    /**
     * Both Jeeps drive against the same wall. The fast one is 1.2 blocks from it before the last
     * whole tick of 1.4 blocks: so it first loses 4 blocks per second and then the other 24. The
     * slow one stands after it has lost about 5.
     */
    public static void aCrashAtTopSpeedIsLouderThanASlowBumpAndNoneIsAboveOne(
            GameTestHelper helper) {
        pave(helper);
        fill(helper, new BlockPos(WALL, 1, 1), new BlockPos(WALL, 3, 22));
        double nose = WALL - JEEP_NOSE;
        VehicleEntity fast = jeepAt(helper, nose - 16 * 1.4 - 1.2, 6.5);
        VehicleEntity slow = jeepAt(helper, nose - 1.5, 17.5);
        VehicleTestRig.Connected fastDriver = VehicleTestRig.connectedDriver(helper, fast);
        VehicleTestRig.Connected slowDriver = VehicleTestRig.connectedDriver(helper, slow);
        Ear ear = new Ear(helper, BEHIND_THE_WALL);
        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            fastDriver.rollAt(28.0);
                            slowDriver.rollAt(6.0);
                        })
                .thenExecuteFor(
                        40,
                        () -> {
                            fastDriver.honestTicks(CarInput.GAS, 1);
                            slowDriver.honestTicks(0, 1);
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            assertAtTheWall(helper, fast);
                            assertAtTheWall(helper, slow);
                            assertNames(helper, ear, fast, List.of(CRASH));
                            assertNames(helper, ear, slow, List.of(BUMP));
                            float loud = ear.sounds(fast).getFirst().volume();
                            float soft = ear.sounds(slow).getFirst().volume();
                            helper.assertTrue(loud > 0.99F && loud <= 1.0F, "a crash of " + loud);
                            helper.assertTrue(soft >= 0.3F && soft < 0.5F, "a bump of " + soft);
                        })
                .thenExecute(ear::leave)
                .thenSucceed();
    }

    /**
     * The Jeep lies at a wall with its nose 15 degrees into it. It goes along the wall in jerks:
     * three ticks at 12 blocks per second, then one at 4.
     */
    public static void aScrapeOfFortyTicksGivesAtLeastTwoCrashSoundsAndNoTwoLessThanTenTicksApart(
            GameTestHelper helper) {
        pave(helper);
        fill(helper, new BlockPos(1, 1, 8), new BlockPos(62, 3, 8));
        VehicleEntity jeep =
                VehicleTestRig.builtAt(
                        helper,
                        VehicleKind.JEEP,
                        helper.absoluteVec(new Vec3(8.0, 1.0, 12.5)),
                        EAST - 15.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        // It passes him: he is never more than 14 blocks from it.
        Ear ear = new Ear(helper, new BlockPos(30, 1, 18));
        int[] tick = new int[1];
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> driver.rollAt(12.0))
                .thenExecuteFor(20, () -> driver.honestTicks(CarInput.GAS, 1))
                .thenExecute(ear::forget)
                .thenExecuteFor(
                        40,
                        () -> {
                            tick[0]++;
                            roll(helper, driver, tick[0] % 4 == 0 ? 0.2 : 0.6);
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            List<Heard> sounds = ear.sounds(jeep);
                            helper.assertTrue(
                                    sounds.size() >= 2 && sounds.size() <= 4,
                                    "the sounds of the scrape: " + sounds);
                            for (Heard sound : sounds) {
                                helper.assertValueEqual(sound.name(), BUMP, "a loss of 8");
                            }
                            assertTenTicksApart(helper, sounds);
                        })
                .thenExecute(ear::leave)
                .thenSucceed();
    }

    /**
     * From 28 blocks per second the brake takes 28 ticks and 19.6 blocks. The Jeep comes to rest
     * 0.2 block before a wall. Its moves come four at a time, so for the server it loses 4 blocks
     * per second at once. The horn shows that the player hears.
     */
    public static void hardBrakingAloneGivesNoCrashSound(GameTestHelper helper) {
        pave(helper);
        fill(helper, new BlockPos(WALL, 1, 1), new BlockPos(WALL, 3, 22));
        VehicleEntity jeep = jeepAt(helper, WALL - JEEP_NOSE - 0.2 - 19.6, LANE);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        Ear ear = new Ear(helper, BEHIND_THE_WALL);
        int[] tick = new int[1];
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> driver.rollAt(28.0))
                .thenExecuteFor(
                        28,
                        () -> {
                            tick[0]++;
                            if (tick[0] % 4 == 0) {
                                driver.honestTicks(CarInput.BRAKE, 4);
                            }
                        })
                .thenExecuteFor(5, () -> driver.honestTicks(0, 1))
                .thenExecute(() -> assertAtTheWall(helper, jeep))
                .thenExecute(() -> pressHorn(driver.player(), jeep))
                .thenExecuteAfter(1, () -> assertNames(helper, ear, jeep, List.of(JEEP_HORN)))
                .thenExecute(ear::leave)
                .thenSucceed();
    }

    /**
     * The Jeep loses all of its 28 blocks per second at once, as after a correction or in a bad
     * landing, but nothing is ahead of it.
     */
    public static void aDeadStopInTheOpenGivesNoCrashSound(GameTestHelper helper) {
        pave(helper);
        VehicleEntity jeep = jeepAt(helper, 8.5, LANE);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        Ear ear = new Ear(helper, new BlockPos(24, 1, 18));
        helper.startSequence()
                .thenIdle(START_TICKS)
                .thenExecuteFor(8, () -> roll(helper, driver, 1.4))
                .thenExecuteFor(5, () -> roll(helper, driver, 0.0))
                .thenExecute(() -> {
                    double speed = VehicleMoveCheck.lastSpeed(jeep);
                    helper.assertTrue(speed == 0.0, "the server still measures " + speed);
                    pressHorn(driver.player(), jeep);
                })
                .thenExecuteAfter(1, () -> assertNames(helper, ear, jeep, List.of(JEEP_HORN)))
                .thenExecute(ear::leave)
                .thenSucceed();
    }

    /**
     * The driver holds the gas on, so the fast Jeep then pushes the parked one along, which is no
     * crash.
     */
    public static void aJeepThatHitsAParkedOneGivesOneCrashSound(GameTestHelper helper) {
        pave(helper);
        VehicleEntity parked = jeepAt(helper, 34.5, LANE);
        VehicleEntity jeep = jeepAt(helper, 8.0, LANE);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        Ear ear = new Ear(helper, new BlockPos(30, 1, 18));
        double start = parked.getX();
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> driver.rollAt(28.0))
                .thenExecuteFor(40, () -> driver.honestTicks(CarInput.GAS, 1))
                .thenExecuteAfter(
                        2,
                        () -> {
                            double way = parked.getX() - start;
                            helper.assertTrue(way > 1.0, "it is pushed by " + way);
                            double gap = gapBetween(jeep, parked);
                            helper.assertTrue(gap < 0.5, "they are " + gap + " blocks apart");
                            assertNames(helper, ear, jeep, List.of(CRASH));
                            assertNames(helper, ear, parked, List.of());
                        })
                .thenExecute(ear::leave)
                .thenSucceed();
    }

    /**
     * The first Jeep drives away at 10 blocks per second. The second one comes at 22 and meets it
     * where its driver sees it: on the server the two are still 2 blocks apart then.
     */
    public static void aHitOnACarThatDrivesAwayIsHeard(GameTestHelper helper) {
        pave(helper);
        VehicleEntity leader = jeepAt(helper, 24.0, LANE);
        VehicleEntity jeep = jeepAt(helper, 24.0 + 5.0 - JEEP_LENGTH - 2.0 - 11.0, LANE);
        VehicleTestRig.Connected leaderDriver = VehicleTestRig.connectedDriver(helper, leader);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        Ear ear = new Ear(helper, new BlockPos(26, 1, 18));
        helper.startSequence()
                .thenIdle(START_TICKS)
                .thenExecuteFor(
                        10,
                        () -> {
                            roll(helper, leaderDriver, 0.5);
                            roll(helper, driver, 1.1);
                        })
                .thenExecuteFor(
                        5,
                        () -> {
                            roll(helper, leaderDriver, 0.5);
                            roll(helper, driver, 0.5);
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            double gap = gapBetween(jeep, leader);
                            helper.assertTrue(
                                    gap > 1.9 && gap < 2.1, "they are " + gap + " blocks apart");
                            assertNames(helper, ear, jeep, List.of(CRASH));
                            assertNames(helper, ear, leader, List.of());
                        })
                .thenExecute(ear::leave)
                .thenSucceed();
    }

    /**
     * Two Jeeps drive at 20 blocks per second, 3 blocks apart, and both brake to a stop. The moves
     * of the second one come over a bad connection: one is a tick late, so for the server it has
     * half of its speed for a moment, and those of the braking come four at a time.
     */
    public static void aJeepThatFollowsCloselyAndBrakesGivesNoCrashSound(GameTestHelper helper) {
        pave(helper);
        VehicleEntity leader = jeepAt(helper, 16.0, LANE);
        VehicleEntity jeep = jeepAt(helper, 16.0 - JEEP_LENGTH - 3.0, LANE);
        VehicleTestRig.Connected leaderDriver = VehicleTestRig.connectedDriver(helper, leader);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        Ear ear = new Ear(helper, new BlockPos(20, 1, 18));
        int[] tick = new int[1];
        helper.startSequence()
                .thenIdle(START_TICKS)
                .thenExecuteFor(
                        10,
                        () -> {
                            tick[0]++;
                            roll(helper, leaderDriver, 1.0);
                            if (tick[0] != 5) {
                                roll(helper, driver, 1.0);
                            }
                        })
                .thenExecute(() -> tick[0] = 0)
                .thenExecuteFor(
                        20,
                        () -> {
                            tick[0]++;
                            roll(helper, leaderDriver, brakingWay(tick[0]));
                            for (int late = 3; tick[0] % 4 == 0 && late >= 0; late--) {
                                roll(helper, driver, brakingWay(tick[0] - late));
                            }
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            double gap = gapBetween(jeep, leader);
                            helper.assertTrue(
                                    gap > 3.9 && gap < 4.1, "they are " + gap + " blocks apart");
                            pressHorn(driver.player(), jeep);
                        })
                .thenExecuteAfter(1, () -> assertNames(helper, ear, jeep, List.of(JEEP_HORN)))
                .thenExecute(ear::leave)
                .thenSucceed();
    }

    /**
     * A Jeep with a closed roof drives into a wall. From then on a zombie strikes at its driver in
     * each tick, and the roof stops every blow. Its thud is a crash sound too.
     */
    public static void theThudOfABlowOnTheRoofComesTenTicksAfterACrash(GameTestHelper helper) {
        pave(helper);
        fill(helper, new BlockPos(WALL, 1, 1), new BlockPos(WALL, 3, 22));
        VehicleEntity jeep = jeepAt(helper, WALL - JEEP_NOSE - 6 * 1.4 - 1.2, LANE);
        jeep.setVariation(2);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        float health = driver.player().getHealth();
        Mob zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, BESIDE);
        Ear ear = new Ear(helper, BEHIND_THE_WALL);
        helper.startSequence()
                .thenExecuteAfter(START_TICKS, () -> driver.rollAt(28.0))
                .thenExecuteFor(
                        45,
                        () -> {
                            driver.honestTicks(CarInput.GAS, 1);
                            if (!ear.sounds(jeep).isEmpty()) {
                                zombie.doHurtTarget(helper.getLevel(), driver.player());
                            }
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            List<Heard> sounds = ear.sounds(jeep);
                            helper.assertTrue(sounds.size() >= 3, "he heard only " + sounds);
                            helper.assertValueEqual(sounds.getFirst().name(), CRASH, "the wall");
                            for (Heard thud : sounds.subList(1, sounds.size())) {
                                helper.assertValueEqual(thud.name(), BUMP, "a blow on the roof");
                            }
                            assertTenTicksApart(helper, sounds);
                            helper.assertValueEqual(
                                    driver.player().getHealth(), health, "the driver's health");
                        })
                .thenExecute(ear::leave)
                .thenSucceed();
    }

    // ---- Helpers ----

    /** The loop of the winch follows this bit. The driver holds the gas the whole time. */
    public static void theWinchBitIsOffAfterTheArrival(GameTestHelper helper) {
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(12, 1, 6), 0.0F);
        BlockPos stone = new BlockPos(12, 1, 14);
        helper.setBlock(stone, Blocks.STONE);
        VehicleHookGameTests.putOn(helper, jeep, stone);
        VehicleTestRig.mockDriver(helper, jeep);
        VehicleTestRig.hold(jeep, CarInput.GAS);
        helper.startSequence()
                .thenExecuteAfter(
                        10,
                        () ->
                                helper.assertTrue(
                                        jeep.flag(VehicleEntity.WINCH_PULL), "it does not pull"))
                .thenExecuteAfter(
                        90,
                        () ->
                                helper.assertFalse(
                                        jeep.flag(VehicleEntity.WINCH_PULL),
                                        "it pulls at its hook"))
                .thenSucceed();
    }

    /** Returns the way in one tick of a car that brakes from 20 blocks per second. */
    private static double brakingWay(int tick) {
        return (20.5 - tick) * 0.05;
    }

    /** Returns the room between the nose of a Jeep and the tail of the one ahead of it. */
    private static double gapBetween(VehicleEntity jeep, VehicleEntity ahead) {
        return ahead.getX() - jeep.getX() - JEEP_LENGTH;
    }

    /** Sends one move to the east, as the client of a driver does in each tick. */
    private static void roll(
            GameTestHelper helper, VehicleTestRig.Connected driver, double blocks) {
        Entity vehicle = driver.player().getVehicle();
        Vec3 to = vehicle.position().add(blocks, 0.0, 0.0);
        driver.move(to.x, to.y, to.z, vehicle.getYRot(), 0.0F, true);
        helper.assertTrue(
                vehicle.position().closerThan(to, 1.0E-4),
                "the server did not take a move of " + blocks + " blocks");
    }

    /**
     * One sound that a client has got.
     *
     * @param vehicleId the entity id of the vehicle that made it
     * @param name the path of the sound event
     * @param source the slider that sets its volume
     * @param volume the volume of the packet
     * @param tick the tick of the test in which it came
     */
    private record Heard(int vehicleId, String name, SoundSource source, float volume, long tick) {}

    /**
     * A player on foot and what he hears. The server sends a sound only to the players on its list,
     * and the players of the rig are not on it. NeoForge lets nobody write that list, and gives a
     * mock player no login. But a respawn, as after a trip through the End, puts a player on it on
     * both loaders, and he keeps the recording connection of the rig.
     *
     * <p>He stays on the list until {@link #leave}. A test that fails runs no step any more, so the
     * server itself takes him off when no test has listened for three ticks. A server never forgets
     * an action of its tick, so all players share one, and it holds nobody who has left.
     */
    private static final class Ear {
        private static final int LEAVE_AFTER_TICKS = 3;

        /** The players who listen now, by their server. Only the server thread uses it. */
        private static final Map<MinecraftServer, List<Ear>> LISTENING = new WeakHashMap<>();

        private final GameTestHelper helper;
        private final VehicleTestRig.Connected client;
        private final ServerPlayer player;
        private final List<Heard> heard = new ArrayList<>();
        private int read;
        private int ticksWithoutTest;

        private Ear(GameTestHelper helper, BlockPos at) {
            this.helper = helper;
            client = VehicleTestRig.connectedPlayer(helper, at);
            PlayerList online = online();
            player = online.respawn(client.player(), true, Entity.RemovalReason.DISCARDED);
            Vec3 place = helper.absoluteVec(Vec3.atBottomCenterOf(at));
            player.snapTo(place.x, place.y, place.z);
            helper.assertTrue(online.getPlayers().contains(player), "the server does not know him");
            helper.onEachTick(() -> {
                ticksWithoutTest = 0;
                listen();
            });
            LISTENING.computeIfAbsent(helper.getLevel().getServer(), Ear::watch).add(this);
        }

        /** Makes the list of a server, and lets the server look through it in each tick. */
        private static List<Ear> watch(MinecraftServer server) {
            List<Ear> ears = new ArrayList<>();
            server.addTickable(() -> List.copyOf(ears).forEach(Ear::leaveWithoutTest));
            return ears;
        }

        private void leaveWithoutTest() {
            ticksWithoutTest++;
            if (ticksWithoutTest > LEAVE_AFTER_TICKS) {
                leave();
            }
        }

        private PlayerList online() {
            return helper.getLevel().getServer().getPlayerList();
        }

        private void leave() {
            LISTENING.get(helper.getLevel().getServer()).remove(this);
            if (online().getPlayers().contains(player)) {
                online().remove(player);
            }
        }

        private void listen() {
            List<Packet<?>> sent = client.sent();
            for (; read < sent.size(); read++) {
                if (sent.get(read) instanceof ClientboundSoundEntityPacket sound) {
                    heard.add(
                            new Heard(
                                    sound.getId(),
                                    sound.getSound().value().location().getPath(),
                                    sound.getSource(),
                                    sound.getVolume(),
                                    helper.getTick()));
                }
            }
        }

        /** Returns every sound of a vehicle so far, the oldest first. */
        private List<Heard> sounds(VehicleEntity vehicle) {
            listen();
            return heard.stream().filter(sound -> sound.vehicleId() == vehicle.getId()).toList();
        }

        private void forget() {
            listen();
            heard.clear();
        }
    }

    private static void pressHorn(ServerPlayer driver, VehicleEntity vehicle) {
        new VehicleActionPayload(vehicle.getId(), VehicleActionPayload.HORN).handle(driver);
    }

    private static void releaseHorn(ServerPlayer driver, VehicleEntity vehicle) {
        new VehicleActionPayload(vehicle.getId(), VehicleActionPayload.HORN_OFF).handle(driver);
    }

    private static void assertHorn(GameTestHelper helper, VehicleEntity vehicle, boolean isOn) {
        helper.assertValueEqual(vehicle.flag(VehicleNoise.HORN), isOn, "the bit of the horn");
    }

    private static VehicleEntity jeepAt(GameTestHelper helper, double x, double z) {
        return VehicleTestRig.builtAt(
                helper, VehicleKind.JEEP, helper.absoluteVec(new Vec3(x, 1.0, z)), EAST);
    }

    private static void assertNames(
            GameTestHelper helper, Ear ear, VehicleEntity vehicle, List<String> expected) {
        List<Heard> sounds = ear.sounds(vehicle);
        helper.assertTrue(
                sounds.stream().map(Heard::name).toList().equals(expected),
                "he heard " + sounds + ", not " + expected);
    }

    private static void assertTenTicksApart(GameTestHelper helper, List<Heard> sounds) {
        for (int i = 1; i < sounds.size(); i++) {
            long gap = sounds.get(i).tick() - sounds.get(i - 1).tick();
            helper.assertTrue(gap >= 10, "two sounds are " + gap + " ticks apart: " + sounds);
        }
    }

    /** The nose is 0 to 0.25 block from the wall, so the wall counts as right ahead. */
    private static void assertAtTheWall(GameTestHelper helper, VehicleEntity jeep) {
        double nose = jeep.getX() - helper.absoluteVec(Vec3.ZERO).x + JEEP_NOSE;
        helper.assertTrue(nose > WALL - 0.25 && nose < WALL + 0.05, "the nose stands at x " + nose);
    }

    /** Lays a stone road over the whole track, so the ground changes neither speed nor grip. */
    private static void pave(GameTestHelper helper) {
        fill(helper, new BlockPos(1, 0, 1), new BlockPos(62, 0, 22));
    }

    private static void fill(GameTestHelper helper, BlockPos from, BlockPos to) {
        Block stone = Blocks.STONE;
        BlockPos.betweenClosed(from, to).forEach(pos -> helper.setBlock(pos, stone));
    }
}
