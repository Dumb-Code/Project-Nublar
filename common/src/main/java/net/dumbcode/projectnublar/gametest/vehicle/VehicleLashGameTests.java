package net.dumbcode.projectnublar.gametest.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleLashing;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSectionEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.VehicleWinch;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.network.c2s.VehicleActionPayload;
import net.dumbcode.projectnublar.network.c2s.VehicleStatePayload;
import net.dumbcode.projectnublar.network.s2c.VehicleCorrectionPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The GameTests of a Jeep that is fixed on the flatbed of the truck (F1.15 V21): when that begins,
 * what ends it, and how the truck drives with it. They run on the long track.
 */
public final class VehicleLashGameTests {
    private static final float EAST = -90.0F;
    private static final float SOUTH = 0.0F;

    /** The height of the ground inside a test, and of the deck above the ground. */
    private static final double FLOOR = 1.0;

    private static final double DECK = 1.94;

    /** The middle of the track, across it. */
    private static final double LANE = 12.5;

    /** Where the Jeep stands on the truck: forward, up and left. */
    private static final Vec3 PLACE = new Vec3(-6.0, DECK, 0.1);

    /** A Jeep that stands on the deck is lashed after a second, and it needs a moment to stand. */
    private static final int LASHED_AFTER = 30;

    /** In so many ticks a Jeep that cannot be lashed has been asked for twice. */
    private static final int TWO_TRIES = 50;

    private static final double EXACT = 1.0E-3;

    /** While the truck drives the Jeep stays this near to its place on the deck. */
    private static final double RIDES_WITHIN = 0.05;

    private static final float TURNS_WITHIN = 1.0F;

    /** The row of blocks across the track in which the gate is. */
    private static final int GATE = 40;

    private static final BlockPos BESIDE = new BlockPos(16, 1, 5);
    private static final BlockPos BESIDE_TOO = new BlockPos(20, 1, 5);

    private static final String TIED_DOWN = "message.projectnublar.vehicle.winch.tied_down";
    private static final String LOAD_FIRST = "message.projectnublar.vehicle.load_first";

    private VehicleLashGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- What lashes a Jeep ----

    /** The wall of the dock is one block high, and the deck is 0.94 higher than that. */
    public static void aJeepDrivesOnToTheDeckFromADockOneBlockHigh(GameTestHelper helper) {
        VehicleTerrainGameTests.pave(helper);
        VehicleTerrainGameTests.fill(helper, 1, 1, 8, 23, 1, 17, Blocks.STONE);
        // Its tail is 10.04 behind its place, right at the dock.
        VehicleEntity truck =
                VehicleTerrainGameTests.vehicle(
                        helper, VehicleKind.TRUCK, 34.06, FLOOR, LANE, EAST);
        VehicleEntity jeep =
                VehicleTerrainGameTests.vehicle(
                        helper, VehicleKind.JEEP, 12.0, FLOOR + 1.0, LANE, EAST);
        VehicleTestRig.mockDriver(helper, jeep);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    driveSlowlyTo(helper, jeep, 27.5);
                    assertLashed(helper, jeep, truck);
                })
                .thenExecute(() -> {
                    VehicleTestRig.hold(jeep, 0);
                    VehicleTerrainGameTests.assertHeight(helper, jeep, FLOOR + DECK);
                    double x = VehicleTerrainGameTests.place(helper, jeep).x;
                    helper.assertTrue(x > 26.0 && x < 28.95, "it stands at " + x);
                })
                .thenSucceed();
    }

    /** Drives with 4 blocks per second at most, and stops at a place. */
    private static void driveSlowlyTo(GameTestHelper helper, VehicleEntity jeep, double x) {
        double speed = jeep.car().speed;
        int keys = speed < 4.0 ? CarInput.GAS : 0;
        if (VehicleTerrainGameTests.place(helper, jeep).x > x) {
            keys = speed > 1.0 ? CarInput.BRAKE : CarInput.HANDBRAKE;
        }
        VehicleTestRig.hold(jeep, keys);
    }

    /** The test sets the truck: no car model and no driver is in it. */
    public static void aTruckThatIsSetTenBlocksOnAndTurnedHasItsJeepOnItsDeckInTheNextTick(
            GameTestHelper helper) {
        VehicleEntity truck = truck(helper, 28.0);
        VehicleEntity jeep = jeepOn(helper, truck);
        helper.startSequence()
                .thenWaitUntil(() -> assertLashed(helper, jeep, truck))
                .thenExecute(() -> {
                    Vec3 to = truck.position().add(10.0, 0.0, 0.0);
                    truck.snapTo(to.x, to.y, to.z, SOUTH, 0.0F);
                    assertOnItsPlace(helper, jeep, truck);
                })
                .thenExecuteAfter(1, () -> assertOnItsPlace(helper, jeep, truck))
                .thenExecuteAfter(20, () -> assertOnItsPlace(helper, jeep, truck))
                .thenSucceed();
    }

    /** The hook goes back by the same click with which it came off the bumper. */
    public static void aJeepWithItsHookOutIsNotLashedUntilTheHookIsBack(GameTestHelper helper) {
        VehicleEntity truck = truck(helper, 28.0);
        VehicleEntity jeep = jeepOn(helper, truck);
        ServerPlayer player = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        VehicleHookGameTests.take(helper, jeep, player);
        helper.startSequence()
                .thenExecuteFor(TWO_TRIES, () -> assertFree(helper, jeep))
                .thenExecute(() -> {
                    VehicleHookGameTests.click(helper, jeep, player, jeep.spec().nose(), 0.0);
                    helper.assertTrue(VehicleWinch.isOnBumper(jeep), "the hook is still out");
                })
                .thenWaitUntil(() -> assertLashed(helper, jeep, truck))
                .thenSucceed();
    }

    public static void aTowedJeepIsNotLashed(GameTestHelper helper) {
        VehicleEntity truck = truck(helper, 28.0);
        VehicleEntity jeep = jeepOn(helper, truck);
        VehicleEntity second =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(10, 1, 18), EAST);
        VehicleHookGameTests.putOnVehicle(helper, second, jeep, jeep.spec().tail());
        helper.startSequence()
                .thenExecuteFor(TWO_TRIES, () -> assertFree(helper, jeep))
                .thenExecute(second::discard)
                .thenWaitUntil(() -> assertLashed(helper, jeep, truck))
                .thenSucceed();
    }

    // ---- What a lashed Jeep does not do ----

    /** Neither a second Jeep nor its own winch gets a hook. */
    public static void aLashedJeepTakesNoHook(GameTestHelper helper) {
        VehicleEntity truck = truck(helper, 28.0);
        VehicleEntity jeep = jeepOn(helper, truck);
        VehicleEntity second =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(10, 1, 18), EAST);
        VehicleTestRig.Connected player = VehicleTestRig.connectedPlayer(helper, BESIDE);
        VehicleTestRig.Connected other = VehicleTestRig.connectedPlayer(helper, BESIDE_TOO);
        helper.startSequence()
                .thenWaitUntil(() -> assertLashed(helper, jeep, truck))
                .thenExecute(() -> {
                    VehicleHookGameTests.take(helper, second, player.player());
                    VehicleHookGameTests.click(
                            helper, jeep, player.player(), jeep.spec().tail(), 0.0);
                    assertTold(helper, player, TIED_DOWN);
                    helper.assertValueEqual(jeep.towedById(), 0, "who tows it");
                    helper.assertValueEqual(second.winchEntityId(), 0, "what the hook holds");

                    VehicleHookGameTests.click(
                            helper, jeep, other.player(), jeep.spec().nose(), 0.0);
                    assertTold(helper, other, TIED_DOWN);
                    helper.assertTrue(VehicleWinch.isOnBumper(jeep), "it has given its hook");
                })
                .thenExecuteAfter(5, () -> assertLashed(helper, jeep, truck))
                .thenSucceed();
    }

    /** The moves that his client sent before it knew of the lashing. No answer goes to him. */
    public static void aLashedJeepsDriverIsNeverSetBack(GameTestHelper helper) {
        VehicleEntity truck = truck(helper, 28.0);
        VehicleEntity jeep = jeepOn(helper, truck);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        helper.startSequence()
                .thenWaitUntil(() -> assertLashed(helper, jeep, truck))
                .thenExecuteFor(
                        40,
                        () -> {
                            Vec3 to = jeep.position().add(-0.2, 0.0, 0.0);
                            driver.move(to.x, to.y, to.z, jeep.getYRot(), 0.0F, true);
                            assertOnItsPlace(helper, jeep, truck);
                        })
                .thenExecute(() -> {
                    assertNeverSetBack(helper, driver);
                    helper.assertTrue(jeep.driver() == driver.player(), "he is out of it");
                })
                .thenSucceed();
    }

    // ---- The truck drives with it ----

    /** A driver's client moves the truck: it turns by about 85 degrees and then it stops. */
    public static void aParkedJeepRidesAlongThroughATurnAndABrake(GameTestHelper helper) {
        VehicleTerrainGameTests.pave(helper);
        VehicleEntity truck =
                VehicleTerrainGameTests.vehicle(helper, VehicleKind.TRUCK, 12.5, FLOOR, 21.0, EAST);
        VehicleEntity jeep = jeepOn(helper, truck);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, truck);
        helper.startSequence()
                .thenWaitUntil(() -> assertLashed(helper, jeep, truck))
                .thenExecuteFor(
                        100,
                        () -> {
                            assertRidesAlong(helper, jeep, truck);
                            driver.rollAt(3.3);
                            driver.honestTicks(CarInput.LEFT, 1);
                            assertRidesAlong(helper, jeep, truck);
                        })
                .thenExecute(() -> {
                    float turned = Mth.degreesDifference(EAST, truck.getYRot());
                    helper.assertTrue(turned < -80.0F, "the truck turned by only " + turned);
                })
                .thenExecuteFor(
                        100,
                        () -> {
                            driver.honestTicks(CarInput.HANDBRAKE, 1);
                            assertRidesAlong(helper, jeep, truck);
                        })
                .thenExecute(() -> {
                    assertNeverSetBack(helper, driver);
                    assertLashed(helper, jeep, truck);
                })
                .thenSucceed();
    }

    /** His client has not heard of the lashing yet and still sends the old place of the Jeep. */
    public static void itsDriverRidesAlongAndIsNeverSetBack(GameTestHelper helper) {
        VehicleTerrainGameTests.pave(helper);
        VehicleEntity truck = truck(helper, 14.0);
        VehicleEntity jeep = jeepOn(helper, truck);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        VehicleTestRig.mockDriver(helper, truck);
        Vec3 start = jeep.position();
        Vec3[] seat = new Vec3[1];
        helper.startSequence()
                .thenWaitUntil(() -> assertLashed(helper, jeep, truck))
                .thenExecuteAfter(
                        1,
                        () -> {
                            seat[0] = driver.player().position().subtract(jeep.position());
                            VehicleTestRig.hold(truck, CarInput.GAS);
                        })
                .thenWaitUntil(() -> {
                    driver.move(start.x, start.y, start.z, EAST, 0.0F, true);
                    assertRidesAlong(helper, jeep, truck);
                    Vec3 place = driver.player().position().subtract(jeep.position());
                    double off = place.distanceTo(seat[0]);
                    helper.assertTrue(off < RIDES_WITHIN, "he is " + off + " off his seat");
                    assertFarther(helper, truck, 40.0);
                })
                .thenExecute(() -> {
                    VehicleTestRig.hold(truck, CarInput.HANDBRAKE);
                    helper.assertTrue(jeep.driver() == driver.player(), "he is out of it");
                    assertNeverSetBack(helper, driver);
                })
                .thenSucceed();
    }

    /**
     * One stands behind the Jeep and one on its hood: each has one mover. A cow stands at the front
     * end of the hood, 0.2 block behind the cab, and its feet are 0.12 below the top of the cab.
     * The truck drives fast and then back against it, and it neither hits nor shoves the cow.
     */
    public static void animalsOnTheDeckAndOnTheLashedJeepRideAlong(GameTestHelper helper) {
        VehicleTerrainGameTests.pave(helper);
        VehicleEntity truck =
                VehicleTerrainGameTests.vehicle(helper, VehicleKind.TRUCK, 12.5, FLOOR, 19.5, EAST);
        VehicleEntity jeep = jeepOn(helper, truck);
        Vec3 behind = new Vec3(-9.75, DECK, -0.5);
        Vec3 onTheHood = new Vec3(1.9, 1.75, 0.3);
        Mob first = onTop(helper, truck, behind);
        Mob second = onTop(helper, jeep, onTheHood);
        Vec3 atTheCab = new Vec3(3.03, 1.75, 0.0);
        Mob cow = VehicleDeckAnimalGameTests.onTop(helper, EntityTypes.COW, jeep, atTheCab);
        Runnable check =
                () -> {
                    assertRidesAlong(helper, jeep, truck);
                    VehicleDeckAnimalGameTests.assertRides(helper, truck, first, behind);
                    VehicleDeckAnimalGameTests.assertRides(helper, jeep, second, onTheHood);
                };
        Runnable checkAtTheCab =
                () -> {
                    check.run();
                    VehicleDeckAnimalGameTests.assertRides(helper, jeep, cow, atTheCab);
                };
        helper.startSequence()
                .thenWaitUntil(() -> assertLashed(helper, jeep, truck))
                .thenExecute(() -> {
                    VehicleTestRig.mockDriver(helper, truck);
                    VehicleTestRig.hold(truck, CarInput.GAS);
                })
                .thenExecuteFor(
                        20,
                        () -> {
                            checkAtTheCab.run();
                            truck.car().speed = 16.0;
                        })
                .thenExecute(() -> VehicleTestRig.hold(truck, 0))
                .thenExecuteFor(
                        25,
                        () -> {
                            checkAtTheCab.run();
                            truck.car().speed = -6.0;
                        })
                .thenExecute(() -> {
                    helper.assertValueEqual(cow.getHealth(), cow.getMaxHealth(), "its health");
                    // In a turn the solid box of the cab would come into it.
                    cow.discard();
                    truck.car().speed = 0.0;
                    VehicleTestRig.hold(truck, CarInput.GAS);
                })
                .thenExecuteFor(30, check)
                .thenExecute(() -> VehicleTestRig.hold(truck, CarInput.GAS | CarInput.LEFT))
                .thenExecuteFor(20, check)
                .thenExecute(() -> VehicleTestRig.hold(truck, CarInput.HANDBRAKE))
                .thenExecuteFor(40, check)
                .thenExecute(() -> {
                    float turned = Mth.degreesDifference(EAST, truck.getYRot());
                    helper.assertTrue(turned < -10.0F, "the truck turned by only " + turned);
                })
                .thenSucceed();
    }

    private static Mob onTop(GameTestHelper helper, VehicleEntity vehicle, Vec3 point) {
        return VehicleDeckAnimalGameTests.onTop(helper, EntityTypes.CHICKEN, vehicle, point);
    }

    /**
     * The cab is 3.81 high and passes the low gate. The load is 4.79 high and stops at it: the part
     * of the truck that is so high begins 2.37 behind the truck's place.
     */
    public static void aLoadedTruckStopsAtAGateFourBlocksHighAndPassesOneOfFive(
            GameTestHelper helper) {
        VehicleTerrainGameTests.pave(helper);
        gate(helper, 4);
        VehicleEntity truck = truck(helper, 20.0);
        VehicleEntity jeep = jeepOn(helper, truck);
        helper.startSequence()
                .thenWaitUntil(() -> assertLashed(helper, jeep, truck))
                .thenExecute(() -> {
                    VehicleTestRig.mockDriver(helper, truck);
                    VehicleTestRig.hold(truck, CarInput.GAS);
                })
                .thenExecuteAfter(
                        150,
                        () -> {
                            double x = VehicleTerrainGameTests.place(helper, truck).x;
                            helper.assertTrue(
                                    x > GATE + 2.3 && x < GATE + 2.4, "the truck stands at " + x);
                            assertRidesAlong(helper, jeep, truck);
                            gate(helper, 5);
                        })
                .thenWaitUntil(() -> assertFarther(helper, truck, GATE + 11.0))
                .thenExecute(() -> {
                    VehicleTestRig.hold(truck, CarInput.HANDBRAKE);
                    assertLashed(helper, jeep, truck);
                    assertRidesAlong(helper, jeep, truck);
                })
                .thenSucceed();
    }

    /** Lays one beam across the track, so many blocks above the road, in place of the last one. */
    private static void gate(GameTestHelper helper, int height) {
        VehicleTerrainGameTests.fill(helper, GATE, 1, 1, GATE, 7, 22, Blocks.AIR);
        VehicleTerrainGameTests.fill(
                helper, GATE, 1 + height, 1, GATE, 1 + height, 22, Blocks.STONE);
    }

    /** Before V21 the Jeep on the deck held the truck down: it stopped at the ledge. */
    public static void aLoadedTruckClimbsALedgeOfOneBlock(GameTestHelper helper) {
        VehicleTerrainGameTests.pave(helper);
        VehicleTerrainGameTests.fill(helper, 28, 1, 1, 62, 1, 22, Blocks.STONE);
        VehicleEntity truck = truck(helper, 16.0);
        VehicleEntity jeep = jeepOn(helper, truck);
        helper.startSequence()
                .thenWaitUntil(() -> assertLashed(helper, jeep, truck))
                .thenExecute(() -> {
                    VehicleTestRig.mockDriver(helper, truck);
                    VehicleTestRig.hold(truck, CarInput.GAS);
                })
                .thenWaitUntil(() -> {
                    assertRidesAlong(helper, jeep, truck);
                    assertFarther(helper, truck, 42.0);
                })
                .thenExecute(() -> {
                    VehicleTestRig.hold(truck, CarInput.HANDBRAKE);
                    VehicleTerrainGameTests.assertHeight(helper, truck, FLOOR + 1.0);
                    VehicleTerrainGameTests.assertHeight(helper, jeep, FLOOR + 1.0 + DECK);
                })
                .thenSucceed();
    }

    /** Over a ledge of one block and to a stop. */
    public static void anHonestTruckDriverWithALoadIsNeverSetBack(GameTestHelper helper) {
        VehicleTerrainGameTests.pave(helper);
        VehicleTerrainGameTests.fill(helper, 28, 1, 1, 62, 1, 22, Blocks.STONE);
        VehicleEntity truck = truck(helper, 16.0);
        VehicleEntity jeep = jeepOn(helper, truck);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, truck);
        helper.startSequence()
                .thenWaitUntil(() -> assertLashed(helper, jeep, truck))
                .thenWaitUntil(() -> {
                    driver.honestTicks(CarInput.GAS, 1);
                    assertRidesAlong(helper, jeep, truck);
                    assertFarther(helper, truck, 42.0);
                })
                .thenExecuteFor(40, () -> driver.honestTicks(CarInput.HANDBRAKE, 1))
                .thenExecute(() -> {
                    VehicleTerrainGameTests.assertHeight(helper, truck, FLOOR + 1.0);
                    assertRidesAlong(helper, jeep, truck);
                    assertNeverSetBack(helper, driver);
                })
                .thenSucceed();
    }

    /** A changed client leaves its load out: the cab is through the gate, and the Jeep follows. */
    public static void aLoadedTruckThatIsSentThroughALowGateIsSetBack(GameTestHelper helper) {
        VehicleTerrainGameTests.pave(helper);
        gate(helper, 4);
        double start = GATE + 2.3;
        VehicleEntity truck = truck(helper, start);
        VehicleEntity jeep = jeepOn(helper, truck);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, truck);
        helper.startSequence()
                .thenWaitUntil(() -> assertLashed(helper, jeep, truck))
                .thenExecuteFor(
                        20,
                        () -> {
                            Vec3 to = truck.position().add(0.3, 0.0, 0.0);
                            driver.move(to.x, to.y, to.z, truck.getYRot(), 0.0F, true);
                        })
                .thenExecute(() -> {
                    double x = VehicleTerrainGameTests.place(helper, truck).x;
                    helper.assertTrue(x < start + 0.1, "the truck came to " + x);
                    helper.assertTrue(
                            !driver.sentPayloads(VehicleCorrectionPayload.class).isEmpty(),
                            "it was never set back");
                })
                .thenSucceed();
    }

    // ---- What ends it ----

    /**
     * While he gives gas it is not lashed at all. After he has freed it he drives off over the
     * tail. A passenger and a stranger cannot free the Jeep.
     */
    public static void gasInTheJeepFreesIt(GameTestHelper helper) {
        VehicleTerrainGameTests.pave(helper);
        VehicleEntity truck = truck(helper, 40.0);
        VehicleEntity jeep = jeepOn(helper, truck);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        ServerPlayer passenger = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        ServerPlayer stranger = VehicleTestRig.connectedPlayer(helper, BESIDE_TOO).player();
        jeep.setRider(1, passenger);
        VehicleActionPayload unlash =
                new VehicleActionPayload(jeep.getId(), VehicleActionPayload.UNLASH);
        tellKeys(jeep, driver, CarModel.GAS);
        helper.startSequence()
                .thenExecuteFor(TWO_TRIES, () -> assertFree(helper, jeep))
                .thenExecute(() -> tellKeys(jeep, driver, 0))
                .thenWaitUntil(() -> assertLashed(helper, jeep, truck))
                .thenExecute(() -> {
                    unlash.handle(passenger);
                    assertLashed(helper, jeep, truck);
                    unlash.handle(stranger);
                    assertLashed(helper, jeep, truck);
                    unlash.handle(driver.player());
                    assertFree(helper, jeep);
                    assertOnItsPlace(helper, jeep, truck);
                })
                // Vanilla takes his moves after the next tick in which he drives.
                .thenIdle(2)
                .thenWaitUntil(() -> {
                    driver.honestTicks(CarInput.BRAKE, 1);
                    VehicleTerrainGameTests.assertHeight(helper, jeep, FLOOR);
                })
                .thenExecute(() -> {
                    assertNeverSetBack(helper, driver);
                    assertFree(helper, jeep);
                })
                .thenSucceed();
    }

    private static void tellKeys(VehicleEntity jeep, VehicleTestRig.Connected driver, int bits) {
        new VehicleStatePayload(jeep.getId(), bits, 0.0F, VehicleStatePayload.NO_LANDING)
                .handle(driver.player());
    }

    public static void aTruckThatIsBrokenSetsTheJeepDown(GameTestHelper helper) {
        VehicleEntity truck = truck(helper, 28.0);
        VehicleEntity jeep = jeepOn(helper, truck);
        helper.startSequence()
                .thenWaitUntil(() -> assertLashed(helper, jeep, truck))
                .thenExecute(() -> {
                    truck.kill(helper.getLevel());
                    helper.assertTrue(truck.isRemoved(), "the truck lives");
                    assertFree(helper, jeep);
                })
                .thenExecuteAfter(
                        40,
                        () -> {
                            helper.assertFalse(jeep.isRemoved(), "the Jeep went too");
                            VehicleTerrainGameTests.assertHeight(helper, jeep, FLOOR);
                        })
                .thenSucceed();
    }

    /** The Wrench takes the parts off that went on after the deck, and then it stops. */
    public static void theDeckDoesNotComeOffUnderAJeep(GameTestHelper helper) {
        VehicleEntity truck = truck(helper, 28.0);
        VehicleEntity jeep = jeepOn(helper, truck);
        VehicleTestRig.Connected player = VehicleTestRig.connectedPlayer(helper, BESIDE);
        int deck = truck.spec().deckBit();
        helper.startSequence()
                .thenWaitUntil(() -> assertLashed(helper, jeep, truck))
                .thenExecute(() -> {
                    while (truck.lastPart() != deck) {
                        truck.removeLastPart();
                    }
                    useWrench(helper, truck, player.player());
                    assertTold(helper, player, LOAD_FIRST);
                    helper.assertTrue(truck.hasPart(deck), "the deck came off");
                    assertLashed(helper, jeep, truck);

                    jeep.discard();
                    useWrench(helper, truck, player.player());
                    helper.assertFalse(truck.hasPart(deck), "the empty deck stays on");
                })
                .thenSucceed();
    }

    private static void useWrench(
            GameTestHelper helper, VehicleEntity vehicle, ServerPlayer player) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(VehicleInit.WRENCH.get()));
        player.setShiftKeyDown(true);
        VehicleHookGameTests.click(helper, vehicle, player, 0.0, 0.0);
        player.setShiftKeyDown(false);
    }

    // ---- The save file ----

    /** At last the Jeep comes alone. Its truck never comes, so it is set down. */
    public static void aSaveAndALoadKeepTheLoadWhicheverOfTheTwoLoadsFirst(GameTestHelper helper) {
        VehicleEntity[] truck = {truck(helper, 28.0)};
        VehicleEntity[] jeep = {jeepOn(helper, truck[0])};
        CompoundTag[] saved = new CompoundTag[2];
        helper.startSequence()
                .thenWaitUntil(() -> assertLashed(helper, jeep[0], truck[0]))
                .thenExecute(() -> unload(helper, truck, jeep, saved))
                .thenExecute(() -> truck[0] = loaded(helper, VehicleKind.TRUCK, saved[0]))
                .thenExecuteAfter(5, () -> jeep[0] = loaded(helper, VehicleKind.JEEP, saved[1]))
                .thenExecuteAfter(2, () -> assertLashedInPlace(helper, jeep[0], truck[0]))
                .thenExecuteAfter(40, () -> assertLashedInPlace(helper, jeep[0], truck[0]))
                .thenExecute(() -> unload(helper, truck, jeep, saved))
                .thenExecute(() -> jeep[0] = loaded(helper, VehicleKind.JEEP, saved[1]))
                .thenExecuteFor(
                        20,
                        () -> {
                            helper.assertTrue(VehicleLashing.isLashed(jeep[0]), "it is set down");
                            VehicleTerrainGameTests.assertHeight(helper, jeep[0], FLOOR + DECK);
                        })
                .thenExecute(() -> truck[0] = loaded(helper, VehicleKind.TRUCK, saved[0]))
                .thenExecuteAfter(2, () -> assertLashedInPlace(helper, jeep[0], truck[0]))
                .thenExecuteAfter(40, () -> assertLashedInPlace(helper, jeep[0], truck[0]))
                .thenExecute(() -> unload(helper, truck, jeep, saved))
                .thenExecute(() -> jeep[0] = loaded(helper, VehicleKind.JEEP, saved[1]))
                .thenExecuteAfter(
                        140,
                        () -> {
                            assertFree(helper, jeep[0]);
                            VehicleTerrainGameTests.assertHeight(helper, jeep[0], FLOOR);
                        })
                .thenSucceed();
    }

    private static void assertLashedInPlace(
            GameTestHelper helper, VehicleEntity jeep, VehicleEntity truck) {
        assertLashed(helper, jeep, truck);
        assertOnItsPlace(helper, jeep, truck);
    }

    /** Saves both and takes them out of the level; the Jeep first, so nothing sets it down. */
    private static void unload(
            GameTestHelper helper,
            VehicleEntity[] truck,
            VehicleEntity[] jeep,
            CompoundTag[] saved) {
        saved[0] = save(helper, truck[0]);
        saved[1] = save(helper, jeep[0]);
        jeep[0].discard();
        truck[0].discard();
    }

    private static CompoundTag save(GameTestHelper helper, VehicleEntity vehicle) {
        TagValueOutput output =
                TagValueOutput.createWithContext(
                        ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        vehicle.saveWithoutId(output);
        return output.buildResult();
    }

    private static VehicleEntity loaded(GameTestHelper helper, VehicleKind kind, CompoundTag tag) {
        ServerLevel level = helper.getLevel();
        VehicleEntity vehicle = kind.entityType().create(level, EntitySpawnReason.LOAD);
        vehicle.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        helper.assertTrue(level.addFreshEntity(vehicle), "it did not come into the level");
        return vehicle;
    }

    // ---- Helpers ----

    /** Returns a parked truck on the track that looks to the east. */
    private static VehicleEntity truck(GameTestHelper helper, double x) {
        return VehicleTerrainGameTests.vehicle(helper, VehicleKind.TRUCK, x, FLOOR, LANE, EAST);
    }

    /** Puts a Jeep on the deck of a truck; it looks the same way. */
    private static VehicleEntity jeepOn(GameTestHelper helper, VehicleEntity truck) {
        return VehicleTestRig.builtAt(
                helper, VehicleKind.JEEP, VehicleDeckGameTests.on(truck, PLACE), truck.getYRot());
    }

    private static void assertLashed(
            GameTestHelper helper, VehicleEntity jeep, VehicleEntity truck) {
        helper.assertValueEqual(jeep.carriedById(), truck.getId(), "what carries the Jeep");
    }

    private static void assertFree(GameTestHelper helper, VehicleEntity jeep) {
        helper.assertFalse(VehicleLashing.isLashed(jeep), "the Jeep is lashed");
    }

    /** Checks the place and the yaw of the Jeep on the truck, and of its sections. */
    private static void assertOnItsPlace(
            GameTestHelper helper, VehicleEntity jeep, VehicleEntity truck) {
        assertOnItsPlace(helper, jeep, truck, EXACT, 0.01F);
    }

    /** The same while the truck drives. */
    private static void assertRidesAlong(
            GameTestHelper helper, VehicleEntity jeep, VehicleEntity truck) {
        assertOnItsPlace(helper, jeep, truck, RIDES_WITHIN, TURNS_WITHIN);
    }

    private static void assertOnItsPlace(
            GameTestHelper helper,
            VehicleEntity jeep,
            VehicleEntity truck,
            double within,
            float degrees) {
        double off = jeep.position().distanceTo(VehicleDeckGameTests.on(truck, PLACE));
        helper.assertTrue(off <= within, "the Jeep is " + off + " off its place on the deck");
        float turned = Math.abs(Mth.degreesDifference(truck.getYRot(), jeep.getYRot()));
        helper.assertTrue(turned <= degrees, "it is turned by " + turned + " on the deck");
        VehicleSectionEntity section = jeep.section(0);
        helper.assertTrue(section != null, "the Jeep has no solid body");
        VehicleSpec.Section shape = jeep.spec().sections().getFirst();
        Vec3 middle = new Vec3(shape.forward(), shape.bottom(), shape.left());
        double bodyOff = section.position().distanceTo(VehicleDeckGameTests.on(jeep, middle));
        helper.assertTrue(bodyOff <= EXACT, "its solid body is " + bodyOff + " behind it");
    }

    /** Fails until a vehicle that drives to the east is past a place. */
    private static void assertFarther(GameTestHelper helper, VehicleEntity vehicle, double x) {
        double at = VehicleTerrainGameTests.place(helper, vehicle).x;
        helper.assertTrue(at > x, "it is only at " + at);
    }

    private static void assertTold(
            GameTestHelper helper, VehicleTestRig.Connected player, String key) {
        helper.assertValueEqual(
                VehicleHookGameTests.texts(player, Component.translatable(key)), 1, key);
    }

    private static void assertNeverSetBack(GameTestHelper helper, VehicleTestRig.Connected driver) {
        VehicleTerrainGameTests.assertNeverSetBack(helper, driver);
        helper.assertFalse(
                driver.sent().stream().anyMatch(ClientboundMoveVehiclePacket.class::isInstance),
                "vanilla set him back");
    }
}
