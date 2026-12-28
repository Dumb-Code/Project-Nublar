package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.function.Consumer;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleLights;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.network.c2s.VehicleActionPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

/**
 * The GameTests of the lights of a vehicle (F4.3): when they go on and off, by themselves and by
 * the key. The tests that move the day time have an environment that puts it back.
 */
public final class VehicleLightGameTests {
    private static final BlockPos MIDDLE = new BlockPos(12, 1, 12);

    private static final int DAY_TICKS = 24_000;
    private static final int NOON = 6_000;
    private static final int MIDNIGHT = 18_000;

    /** The level takes the new sky one tick later, and a vehicle looks once in 20 ticks. */
    private static final int SETTLE_TICKS = 25;

    /** For so many ticks another vehicle is watched while a driver uses his lights key. */
    private static final int KEY_TEST_TICKS = 100;

    private VehicleLightGameTests() {
        throw new AssertionError("No instances");
    }

    public static void theLightsGoOnAtNightWithADriverAndOffWithNone(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        setTime(helper, MIDNIGHT);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertLights(helper, jeep, false, "at night with nobody in it");
                            VehicleTestRig.mockDriver(helper, jeep);
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            assertLights(helper, jeep, true, "at night with a driver");
                            setTime(helper, NOON);
                        })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertLights(helper, jeep, false, "at noon");
                            setTime(helper, MIDNIGHT);
                        })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertLights(helper, jeep, true, "in the next night");
                            jeep.setRider(0, null);
                        })
                .thenExecuteAfter(
                        1, () -> assertLights(helper, jeep, false, "after the driver got out"))
                .thenSucceed();
    }

    public static void theKeyHoldsTheLightsOffUntilTheDriverGetsOut(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        setTime(helper, MIDNIGHT);
        ServerPlayer driver = VehicleTestRig.connectedDriver(helper, jeep).player();
        VehicleActionPayload key =
                new VehicleActionPayload(jeep.getId(), VehicleActionPayload.LIGHTS);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertLights(helper, jeep, true, "at night");
                            key.handle(driver);
                            assertLights(helper, jeep, false, "after the key");
                        })
                .thenExecuteAfter(
                        2 * SETTLE_TICKS,
                        () -> {
                            assertLights(helper, jeep, false, "50 ticks after the key");
                            key.handle(driver);
                            assertLights(helper, jeep, true, "after the second press");
                            key.handle(driver);
                            jeep.setRider(0, null);
                        })
                .thenExecuteAfter(2, () -> jeep.setRider(0, driver))
                .thenExecuteAfter(
                        2, () -> assertLights(helper, jeep, true, "after he got in again"))
                .thenSucceed();
    }

    /** The first driver has switched the lights off. Both change places between two ticks. */
    public static void aNewDriverInTheSameTickGetsLightsThatWorkByThemselves(
            GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        setTime(helper, MIDNIGHT);
        ServerPlayer first = VehicleTestRig.connectedDriver(helper, jeep).player();
        ServerPlayer second =
                VehicleTestRig.connectedPlayer(helper, new BlockPos(4, 1, 4)).player();
        VehicleActionPayload key =
                new VehicleActionPayload(jeep.getId(), VehicleActionPayload.LIGHTS);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            key.handle(first);
                            assertLights(helper, jeep, false, "after the key");
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            assertLights(helper, jeep, false, "two ticks after the key");
                            first.stopRiding();
                            jeep.setRider(0, second);
                            helper.assertTrue(jeep.driver() == second, "he did not get in");
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            assertLights(helper, jeep, true, "with the new driver");
                            key.handle(second);
                        })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> assertLights(helper, jeep, false, "after the new driver's key"))
                .thenSucceed();
    }

    /**
     * The driver of a Jeep presses the lights key twice, 8 blocks behind another Jeep. Nothing that
     * the server tells about the other one changes: not with nobody in it, and with a driver in it
     * its lights follow the dark and his own hand only.
     */
    public static void theLightKeyOfOneVehicleChangesNoBitOfAnother(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE.north(4), 0.0F);
        VehicleEntity other = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE.south(4), 0.0F);
        setTime(helper, MIDNIGHT);
        ServerPlayer driver = VehicleTestRig.connectedDriver(helper, jeep).player();
        VehicleActionPayload key =
                new VehicleActionPayload(jeep.getId(), VehicleActionPayload.LIGHTS);
        int[] before = new int[3];
        int[] tick = {0};
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertLights(helper, jeep, true, "of the first Jeep at night");
                            assertLights(helper, other, false, "of the empty Jeep");
                            before[0] = other.flags();
                            before[1] = other.parts();
                            before[2] = other.paint();
                        })
                .thenExecuteFor(
                        KEY_TEST_TICKS,
                        () -> {
                            pressTwice(helper, jeep, key, driver, tick[0]++);
                            String when = " of the empty Jeep in tick " + tick[0];
                            helper.assertValueEqual(other.flags(), before[0], "the bits" + when);
                            helper.assertValueEqual(other.parts(), before[1], "the parts" + when);
                            helper.assertValueEqual(other.paint(), before[2], "the paint" + when);
                        })
                .thenExecute(() -> {
                    VehicleTestRig.mockDriver(helper, other);
                    tick[0] = 0;
                })
                .thenExecuteAfter(
                        2, () -> assertLights(helper, other, true, "of the Jeep with a new driver"))
                .thenExecuteFor(
                        KEY_TEST_TICKS,
                        () -> {
                            pressTwice(helper, jeep, key, driver, tick[0]++);
                            assertLights(helper, other, true, "of the other Jeep, driven at night");
                        })
                .thenExecute(() -> {
                    VehicleLights.toggle(other);
                    tick[0] = 0;
                })
                .thenExecuteFor(
                        KEY_TEST_TICKS,
                        () -> {
                            pressTwice(helper, jeep, key, driver, tick[0]++);
                            assertLights(helper, other, false, "that the other driver put out");
                        })
                .thenSucceed();
    }

    /** Presses the lights key after a tenth and after a half of the time. */
    private static void pressTwice(
            GameTestHelper helper,
            VehicleEntity jeep,
            VehicleActionPayload key,
            ServerPlayer driver,
            int tick) {
        if (tick == KEY_TEST_TICKS / 10 || tick == KEY_TEST_TICKS / 2) {
            boolean before = jeep.flag(VehicleEntity.LIGHTS);
            key.handle(driver);
            assertLights(helper, jeep, !before, "of the first Jeep after its key");
        }
    }

    public static void brakingSetsTheBrakeBit(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.mockDriver(helper, jeep);
        VehicleTestRig.hold(jeep, CarInput.GAS);
        helper.startSequence()
                .thenExecuteAfter(
                        15,
                        () -> {
                            helper.assertFalse(
                                    jeep.flag(CarModel.BRAKING), "the brake lamps are on with gas");
                            VehicleTestRig.hold(jeep, CarInput.BRAKE);
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertTrue(
                                    jeep.flag(CarModel.BRAKING), "the brake lamps are off");
                            VehicleTestRig.hold(jeep, 0);
                        })
                .thenExecuteAfter(
                        2,
                        () ->
                                helper.assertFalse(
                                        jeep.flag(CarModel.BRAKING), "the brake lamps stay on"))
                .thenSucceed();
    }

    /** The real light of the headlights is the matter of each client. */
    public static void noLightBlockEverExistsOnTheServer(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE.north(8), 0.0F);
        setTime(helper, MIDNIGHT);
        VehicleTestRig.mockDriver(helper, jeep);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertLights(helper, jeep, true, "at night");
                            VehicleTestRig.hold(jeep, CarInput.GAS);
                        })
                .thenExecuteFor(20, () -> assertNoLightBlock(helper, jeep))
                .thenSucceed();
    }

    /** So a car that goes through a portal comes out with the lights that it had. */
    public static void aSavedVehicleKeepsItsLightsAndTheHandOnTheSwitch(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        setTime(helper, NOON);
        ServerPlayer driver = VehicleTestRig.connectedDriver(helper, jeep).player();
        VehicleEntity[] loaded = new VehicleEntity[1];
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertLights(helper, jeep, false, "by day");
                            new VehicleActionPayload(jeep.getId(), VehicleActionPayload.LIGHTS)
                                    .handle(driver);
                            assertLights(helper, jeep, true, "after the key");
                            loaded[0] = savedAndLoaded(helper, jeep);
                            assertLights(helper, loaded[0], true, "after the load");
                            loaded[0].setRider(0, driver);
                        })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> assertLights(helper, loaded[0], true, "by day after the load"))
                .thenSucceed();
    }

    /** Puts a vehicle that comes from the save data of another one into its place. */
    private static VehicleEntity savedAndLoaded(GameTestHelper helper, VehicleEntity vehicle) {
        ServerLevel level = helper.getLevel();
        TagValueOutput saved =
                TagValueOutput.createWithContext(
                        ProblemReporter.DISCARDING, level.registryAccess());
        vehicle.saveWithoutId(saved);
        vehicle.setRider(0, null);
        vehicle.discard();

        VehicleEntity loaded = VehicleInit.JEEP.get().create(level, EntitySpawnReason.LOAD);
        loaded.load(
                TagValueInput.create(
                        ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
        helper.assertTrue(level.addFreshEntity(loaded), "the loaded Jeep is not in the level");
        return loaded;
    }

    // ---- Help ----

    /** Moves the day time forward to an hour of the day. */
    private static void setTime(GameTestHelper helper, int hour) {
        ServerLevel level = helper.getLevel();
        long now = level.getOverworldClockTime();
        long way = Math.floorMod(hour - now, (long) DAY_TICKS);
        level.getServer()
                .clockManager()
                .setTotalTicks(level.registryAccess().getOrThrow(WorldClocks.OVERWORLD), now + way);
    }

    private static void assertLights(
            GameTestHelper helper, VehicleEntity vehicle, boolean on, String when) {
        helper.assertValueEqual(vehicle.flag(VehicleEntity.LIGHTS), on, "the lights " + when);
    }

    private static void assertNoLightBlock(GameTestHelper helper, VehicleEntity vehicle) {
        Consumer<BlockPos> look =
                pos ->
                        helper.assertFalse(
                                helper.getLevel().getBlockState(pos).is(Blocks.LIGHT),
                                "a light block of the headlights at " + pos);
        BlockPos.betweenClosed(
                        vehicle.blockPosition().offset(-3, -2, -3),
                        vehicle.blockPosition().offset(3, 5, 24))
                .forEach(look);
    }
}
