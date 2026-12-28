package net.dumbcode.projectnublar.gametest.vehicle;

import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.BESIDE;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.MIDDLE;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.TRUCK_PLACE;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.allDropped;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.assertDropped;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.assertGoodsCameBefore;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.assertGoodsOnce;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.loadedTruck;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.player;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.putDiscIn;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.takeDoorsOff;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.takeOff;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.withEntityDrops;

import java.util.List;
import net.dumbcode.projectnublar.entity.vehicle.TruckEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSectionEntity;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The GameTests of the hits that break a vehicle, and of what drops when it goes (F4.3). The
 * players, the loaded truck and the checks of the items are those of {@link VehicleBuildGameTests}.
 *
 * <p>Each test keeps the sections that it hits: a vehicle that breaks too early no longer has them,
 * and a hit on nothing would stop the whole test server.
 */
public final class VehicleHitGameTests {
    /** Ticks between two hits of one row. */
    private static final int SHORT_GAP = 5;

    private VehicleHitGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * The Jeep has no doors here. The second hit comes 40 ticks after the first one, the longest
     * gap that still counts.
     */
    public static void fiveHitsBreakAParkedJeepIntoItsSixPartsEachOnce(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        takeDoorsOff(jeep);
        Player player = player(helper, BESIDE);
        VehicleSectionEntity section = jeep.section(0);
        GameTestSequence sequence =
                helper.startSequence()
                        .thenExecute(() -> player.attack(section))
                        .thenExecuteAfter(40, () -> player.attack(section));
        hits(sequence, 2, () -> player.attack(section))
                .thenExecuteAfter(
                        SHORT_GAP,
                        () -> {
                            assertUnbroken(helper, jeep);
                            player.attack(section);
                            helper.assertTrue(jeep.isRemoved(), "five hits did not break it");
                            assertJeepPartsOnce(helper, 0);
                            // One more hit on what is left of it.
                            player.attack(section);
                            player.attack(jeep);
                            assertJeepPartsOnce(helper, 0);
                        })
                .thenSucceed();
    }

    /** The late hit starts a new row, in which it is the first one. */
    public static void aFifthHitThreeSecondsLateDoesNotBreakIt(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleSectionEntity section = jeep.section(0);
        Player player = player(helper, BESIDE);
        GameTestSequence sequence =
                hits(helper.startSequence(), 4, () -> player.attack(section))
                        .thenExecuteAfter(60, () -> player.attack(section));
        hits(sequence, 3, () -> player.attack(section))
                .thenExecuteAfter(
                        SHORT_GAP,
                        () -> {
                            assertUnbroken(helper, jeep);
                            player.attack(section);
                            helper.assertTrue(jeep.isRemoved(), "five hits did not break it");
                        })
                .thenSucceed();
    }

    public static void oneSwingThroughTwoSectionsCountsOnce(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleSectionEntity section = jeep.section(0);
        VehicleSectionEntity beside = jeep.section(1);
        Player player = player(helper, BESIDE);
        hits(
                        helper.startSequence(),
                        4,
                        () -> {
                            player.attack(section);
                            player.attack(beside);
                            assertUnbroken(helper, jeep);
                        })
                .thenExecuteAfter(
                        SHORT_GAP,
                        () -> {
                            player.attack(section);
                            helper.assertTrue(jeep.isRemoved(), "five swings did not break it");
                        })
                .thenSucceed();
    }

    /** Each door drops as the item of its own vehicle, and no door drops as a wheel. */
    public static void fiveHitsDropBothDoorsOnce(GameTestHelper helper) {
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(6, 1, 12), 0.0F);
        VehicleEntity truck =
                VehicleTestRig.built(helper, VehicleKind.TRUCK, new BlockPos(18, 1, 14), 0.0F);
        VehicleSectionEntity ofTheJeep = jeep.section(0);
        VehicleSectionEntity ofTheTruck = truck.section(0);
        Player player = player(helper, BESIDE);
        Runnable hit =
                () -> {
                    player.attack(ofTheJeep);
                    player.attack(ofTheTruck);
                };
        hits(helper.startSequence(), 5, hit)
                .thenExecute(() -> {
                    helper.assertTrue(jeep.isRemoved(), "the Jeep stayed");
                    helper.assertTrue(truck.isRemoved(), "the truck stayed");
                    hit.run();
                    assertDropped(helper, VehicleInit.JEEP_DOOR.get(), 2);
                    assertDropped(helper, VehicleInit.TRUCK_DOOR.get(), 2);
                    assertDropped(helper, VehicleInit.WHEEL.get(), 10);
                    // The 8 parts of the Jeep and the 12 of the truck.
                    helper.assertValueEqual(allDropped(helper), 20, "items in all");
                })
                .thenSucceed();
    }

    /** Two in the same tick, two in another one, and the fifth breaks it. */
    public static void hitsOfTwoPlayersCountTogether(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleSectionEntity section = jeep.section(0);
        Player first = player(helper, BESIDE);
        Player second = player(helper, BESIDE);
        hits(
                        helper.startSequence(),
                        2,
                        () -> {
                            first.attack(section);
                            second.attack(section);
                        })
                .thenExecuteAfter(
                        SHORT_GAP,
                        () -> {
                            assertUnbroken(helper, jeep);
                            first.attack(section);
                            helper.assertTrue(jeep.isRemoved(), "five hits did not break it");
                            assertJeepPartsOnce(helper, 2);
                        })
                .thenSucceed();
    }

    /** As a vanilla chest boat: what somebody has put in is not lost, only the parts are. */
    public static void aCreativeHitDropsTheGoodsAndTheDiscOfATruckAndNoPart(GameTestHelper helper) {
        TruckEntity truck = loadedTruck(helper, TRUCK_PLACE);
        putDiscIn(helper, truck);
        Player player = player(helper, BESIDE);
        GameType.CREATIVE.updatePlayerAbilities(player.getAbilities());
        VehicleSectionEntity section = truck.section(13);
        player.attack(section);
        helper.assertTrue(truck.isRemoved(), "the truck stayed");
        helper.assertTrue(section.isRemoved(), "a section stayed");
        assertGoodsOnce(helper);
        assertDropped(helper, Items.MUSIC_DISC_CAT, 1);
        // 81 goods and the disc, so no part of the truck.
        helper.assertValueEqual(allDropped(helper), 82, "items on the ground");
        helper.succeed();
    }

    public static void aTruckDropsItsGoodsBeforeItsParts(GameTestHelper helper) {
        TruckEntity truck = loadedTruck(helper, TRUCK_PLACE);
        putDiscIn(helper, truck);
        VehicleSectionEntity section = truck.section(13);
        Player player = player(helper, BESIDE);
        hits(helper.startSequence(), 4, () -> player.attack(section))
                .thenExecuteAfter(
                        SHORT_GAP,
                        () -> {
                            assertUnbroken(helper, truck);
                            player.attack(section);
                            helper.assertTrue(truck.isRemoved(), "five hits did not break it");
                            assertGoodsOnce(helper);
                            assertDropped(helper, VehicleInit.TRUCK_CHASSIS.get(), 1);
                            assertDropped(helper, VehicleInit.WHEEL.get(), 6);
                            assertDropped(helper, VehicleInit.TRUCK_CAB.get(), 1);
                            assertDropped(helper, VehicleInit.TRUCK_DECK.get(), 1);
                            assertDropped(helper, VehicleInit.SEATS.get(), 1);
                            assertDropped(helper, VehicleInit.TRUCK_DOOR.get(), 2);
                            assertDropped(helper, Items.MUSIC_DISC_CAT, 1);
                            // 81 goods, the disc and 12 parts.
                            helper.assertValueEqual(allDropped(helper), 94, "items in all");
                            // The kinds of all twelve parts.
                            assertGoodsCameBefore(
                                    helper,
                                    VehicleInit.TRUCK_CHASSIS.get(),
                                    VehicleInit.WHEEL.get(),
                                    VehicleInit.TRUCK_CAB.get(),
                                    VehicleInit.TRUCK_DECK.get(),
                                    VehicleInit.SEATS.get(),
                                    VehicleInit.TRUCK_DOOR.get());
                        })
                .thenSucceed();
    }

    /** As a vanilla chest boat: the game rule keeps the vehicle's own items back, not its goods. */
    public static void fiveHitsGiveTheGoodsAlwaysAndThePartsOnlyWithEntityDropsOn(
            GameTestHelper helper) {
        TruckEntity withRuleOff = loadedTruck(helper, new BlockPos(6, 1, 14));
        TruckEntity withRuleOn = loadedTruck(helper, new BlockPos(18, 1, 14));
        VehicleSectionEntity ofTheFirst = withRuleOff.section(13);
        VehicleSectionEntity ofTheSecond = withRuleOn.section(13);
        Player player = player(helper, BESIDE);
        hits(
                        helper.startSequence(),
                        4,
                        () -> {
                            player.attack(ofTheFirst);
                            player.attack(ofTheSecond);
                        })
                .thenExecuteAfter(
                        SHORT_GAP,
                        () -> {
                            withEntityDrops(helper, false, () -> player.attack(ofTheFirst));
                            helper.assertTrue(withRuleOff.isRemoved(), "the first one stayed");
                            assertGoodsOnce(helper);
                            helper.assertValueEqual(allDropped(helper), 81, "with the rule off");

                            withEntityDrops(helper, true, () -> player.attack(ofTheSecond));
                            helper.assertTrue(withRuleOn.isRemoved(), "the second one stayed");
                            assertDropped(helper, VehicleInit.TRUCK_CHASSIS.get(), 1);
                            assertDropped(helper, VehicleInit.WHEEL.get(), 6);
                            // 81 goods of each and the 12 parts of the second one.
                            helper.assertValueEqual(allDropped(helper), 174, "items in all");
                        })
                .thenSucceed();
    }

    /** {@code /kill} gives no boat back in vanilla either, whatever the rule says. */
    public static void killDropsTheGoodsAndNoPartWithEntityDropsOnAndOff(GameTestHelper helper) {
        TruckEntity withRuleOff = loadedTruck(helper, new BlockPos(6, 1, 14));
        TruckEntity withRuleOn = loadedTruck(helper, new BlockPos(18, 1, 14));
        ServerLevel level = helper.getLevel();
        withEntityDrops(helper, false, () -> withRuleOff.kill(level));
        assertGoodsOnce(helper);
        helper.assertValueEqual(allDropped(helper), 81, "items with the rule off");
        withEntityDrops(helper, true, () -> withRuleOn.kill(level));
        helper.assertValueEqual(allDropped(helper), 162, "items of both");
        helper.succeed();
    }

    /** The hits under a rider do not count later either. */
    public static void aVehicleWithARiderDoesNotBreak(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Player rider = helper.makeMockPlayer(GameType.SURVIVAL);
        jeep.setRider(1, rider);
        VehicleSectionEntity section = jeep.section(0);
        Player player = player(helper, BESIDE);
        GameTestSequence sequence =
                hits(helper.startSequence(), 5, () -> player.attack(section))
                        .thenExecute(() -> {
                            assertUnbroken(helper, jeep);
                            helper.assertValueEqual(jeep.seatOf(rider), 1, "seat of the rider");
                            rider.stopRiding();
                        });
        hits(sequence, 4, () -> player.attack(section))
                .thenExecuteAfter(
                        SHORT_GAP,
                        () -> {
                            assertUnbroken(helper, jeep);
                            player.attack(section);
                            helper.assertTrue(jeep.isRemoved(), "five hits did not break it");
                        })
                .thenSucceed();
    }

    /** A Jeep that rolls on after its driver got out: no hit and no Wrench takes it apart. */
    public static void aRollingJeepWithNobodyInItIsNotTakenApart(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Player player = player(helper, BESIDE);
        GameType.CREATIVE.updatePlayerAbilities(player.getAbilities());
        VehicleSectionEntity section = jeep.section(0);
        jeep.car().speed = 5.0;
        player.attack(section);
        takeOff(player, jeep);
        assertUnbroken(helper, jeep);

        jeep.car().speed = 0.0;
        player.attack(section);
        helper.assertTrue(jeep.isRemoved(), "the parked Jeep took no hit");
        helper.succeed();
    }

    /**
     * Somebody digs the ground away under a parked Jeep, which falls 4 blocks. No hit and no Wrench
     * takes it apart on its way down, nor while it slides off an edge. Once it lies still both do.
     */
    public static void aFallingOrSlidingJeepWithNobodyInItIsNotTakenApart(GameTestHelper helper) {
        setFloor(helper, Blocks.STONE);
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE.above(4), 0.0F);
        VehicleSectionEntity section = jeep.section(0);
        Player player = player(helper, BESIDE);
        GameType.CREATIVE.updatePlayerAbilities(player.getAbilities());
        jeep.car().slideX = 0.1;
        player.attack(section);
        takeOff(player, jeep);
        assertUnbroken(helper, jeep);
        jeep.car().slideX = 0.0;

        setFloor(helper, Blocks.AIR);
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                jeep.car().verticalSpeed < -0.1, "the Jeep does not fall yet"))
                .thenExecute(() -> {
                    helper.assertTrue(jeep.car().speed == 0.0, "the Jeep rolls");
                    player.attack(section);
                    takeOff(player, jeep);
                    assertUnbroken(helper, jeep);
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                CarModel.isAtRest(jeep.car()), "the Jeep does not lie still yet"))
                .thenExecute(() -> {
                    takeOff(player, jeep);
                    assertDropped(helper, VehicleInit.JEEP_DOOR.get(), 1);
                    player.attack(section);
                    helper.assertTrue(jeep.isRemoved(), "the parked Jeep took no hit");
                })
                .thenSucceed();
    }

    /** Lays a floor under a Jeep 4 blocks above the middle, or takes it away. */
    private static void setFloor(GameTestHelper helper, Block block) {
        BlockPos.betweenClosed(MIDDLE.offset(-2, 3, -4), MIDDLE.offset(2, 3, 4))
                .forEach(pos -> helper.setBlock(pos, block));
    }

    /** The player of these hits is in creative mode, so one that counts removes the Jeep. */
    public static void noExplosionArrowOrMobBreaksAVehicle(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Player player = player(helper, BESIDE);
        GameType.CREATIVE.updatePlayerAbilities(player.getAbilities());
        Arrow arrow =
                new Arrow(
                        level,
                        jeep.getX(),
                        jeep.getY(),
                        jeep.getZ(),
                        new ItemStack(Items.ARROW),
                        null);
        Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
        for (DamageSource source :
                List.of(
                        level.damageSources().explosion(player, player),
                        level.damageSources().arrow(arrow, player),
                        level.damageSources().mobAttack(zombie))) {
            for (int hit = 0; hit < 6; hit++) {
                helper.assertFalse(
                        jeep.hurtServer(level, source, 100.0F),
                        source.getMsgId() + " counts as a hit");
            }
        }
        assertUnbroken(helper, jeep);
        helper.succeed();
    }

    // ---- Helpers ----

    /** Adds hits to a run, each a short gap after what came before. */
    private static GameTestSequence hits(GameTestSequence sequence, int count, Runnable hit) {
        for (int i = 0; i < count; i++) {
            sequence.thenExecuteAfter(SHORT_GAP, hit);
        }
        return sequence;
    }

    private static void assertUnbroken(GameTestHelper helper, VehicleEntity vehicle) {
        helper.assertFalse(vehicle.isRemoved(), "the vehicle broke");
        helper.assertTrue(vehicle.isComplete(), "a part came off");
        helper.assertValueEqual(allDropped(helper), 0, "items on the ground");
    }

    private static void assertJeepPartsOnce(GameTestHelper helper, int doors) {
        assertDropped(helper, VehicleInit.JEEP_BODY.get(), 1);
        assertDropped(helper, VehicleInit.WHEEL.get(), 4);
        assertDropped(helper, VehicleInit.SEATS.get(), 1);
        assertDropped(helper, VehicleInit.JEEP_DOOR.get(), doors);
        helper.assertValueEqual(allDropped(helper), 6 + doors, "items in all");
    }
}
