package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.List;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleExtras;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSectionEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.VehicleWinch;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The GameTests of the winch hook that a player takes from the bumper of a Jeep, carries and puts
 * on a block (F1.15 V5a), and of the few cases in which it comes loose by itself.
 *
 * <p>A Jeep at yaw 0 looks to the south (+z). Its bumper is 2.8 blocks ahead of its place, and the
 * cable comes out there, 0.8 above the ground. A click on a block goes the way of a real one, from
 * the packet on, so it also tests the event of each loader. The length of the cable comes from the
 * config, so the tests hold with any default.
 */
public final class VehicleHookGameTests {
    private static final String TEXT = "message.projectnublar.vehicle.winch.";

    /** The Jeep and a block ahead of it: the way from its winch to that block is about 5 blocks. */
    private static final BlockPos PLACE = new BlockPos(12, 1, 6);

    private static final BlockPos AHEAD = new BlockPos(12, 1, 14);

    /** Where a player stands: beside the nose of the Jeep. */
    private static final BlockPos BESIDE = new BlockPos(16, 1, 9);

    private static final BlockPos BESIDE_TOO = new BlockPos(8, 1, 9);

    private static final BlockPos MIDDLE = new BlockPos(12, 1, 12);

    private static final double NOSE = 2.8;
    private static final double CABLE_HEIGHT = 0.8;

    /** So long the server has looked after the hook. */
    private static final int SOME_TICKS = 3;

    /** After so many ticks a car that somebody drives stands for the server. */
    private static final int STANDS_AFTER = 12;

    private static final double EXACT = 1.0E-3;

    /** Chunks west of the test to the Jeep whose block unloads; other tests use 640 to 1024. */
    private static final int FAR_CHUNKS_WEST = 1088;

    private VehicleHookGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- Take it and put it back ----

    /** A click half a block behind the bumper gets in, and so does one with an item in the hand. */
    public static void anEmptyHandOnTheBumperTakesTheHook(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, PLACE);
        ServerPlayer player = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        helper.startSequence()
                .thenExecuteAfter(
                        SOME_TICKS,
                        () -> {
                            click(helper, jeep, player, VehicleWinch.BUMPER_FROM - 0.05, 0.0);
                            assertGotIn(helper, jeep, player, "behind the bumper");
                            click(helper, jeep, player, NOSE - 1.0, 0.0);
                            assertGotIn(helper, jeep, player, "one block behind its front");
                            player.setItemInHand(
                                    InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
                            click(helper, jeep, player, NOSE, 0.0);
                            assertGotIn(helper, jeep, player, "with a stick");

                            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                            take(helper, jeep, player);
                            helper.assertValueEqual(jeep.seatOf(player), -1, "his seat");
                            helper.assertFalse(VehicleWinch.isHooked(jeep), "a hand is no block");
                            click(helper, jeep, player, NOSE, 0.0);
                            assertOnBumper(helper, jeep, "after a second click");
                            click(helper, jeep, player, VehicleWinch.BUMPER_FROM + 0.05, 0.0);
                            assertHeldBy(helper, jeep, player);
                        })
                .thenSucceed();
    }

    /** He stands beside the Jeep and aims at the side of its nose. Its front is against a wall. */
    public static void theSideOfTheNoseCountsWhenAWallIsAtTheBumper(GameTestHelper helper) {
        for (int x = 9; x <= 15; x++) {
            helper.setBlock(new BlockPos(x, 1, 10), Blocks.STONE);
        }
        BlockPos beforeTheWall = new BlockPos(12, 1, 7);
        Vec3 place = Vec3.atBottomCenterOf(beforeTheWall).add(0.0, 0.0, -0.35);
        VehicleEntity jeep =
                VehicleTestRig.builtAt(helper, VehicleKind.JEEP, helper.absoluteVec(place), 0.0F);
        ServerPlayer player = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        helper.startSequence()
                .thenExecuteAfter(
                        SOME_TICKS,
                        () -> {
                            aimAndClick(helper, jeep, player, 2.5);
                            assertHeldBy(helper, jeep, player);
                            aimAndClick(helper, jeep, player, 2.5);
                            assertOnBumper(helper, jeep, "after a second click");
                            aimAndClick(helper, jeep, player, 2.0);
                            assertGotIn(helper, jeep, player, "on the side behind the nose");
                        })
                .thenSucceed();
    }

    /** One rolls with nobody in it, and one with a driver, whose own client runs it. */
    public static void aRollingJeepGivesNoHook(GameTestHelper helper) {
        VehicleEntity empty = jeep(helper, new BlockPos(6, 1, 6));
        VehicleEntity driven = jeep(helper, new BlockPos(17, 1, 6));
        VehicleTestRig.Connected player = VehicleTestRig.connectedPlayer(helper, PLACE);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, driven);
        Component stopFirst = Component.translatable(TEXT + "stop_first");
        helper.startSequence()
                .thenExecuteAfter(
                        SOME_TICKS,
                        () -> {
                            empty.car().speed = 4.0;
                            click(helper, empty, player.player(), NOSE, 0.0);
                            assertOnBumper(helper, empty, "while it rolls");
                            helper.assertValueEqual(texts(player, stopFirst), 1, "texts");
                            driver.rollAt(4.0);
                        })
                .thenExecuteFor(2, () -> driver.honestTicks(0, 1))
                .thenExecute(() -> {
                    click(helper, driven, player.player(), NOSE, 0.0);
                    assertOnBumper(helper, driven, "while it is driven");
                    helper.assertValueEqual(texts(player, stopFirst), 2, "texts");
                    empty.car().speed = 0.0;
                })
                .thenExecuteFor(40, () -> driver.honestTicks(CarInput.HANDBRAKE, 1))
                .thenExecuteAfter(
                        STANDS_AFTER,
                        () -> {
                            take(helper, driven, player.player());
                            click(helper, driven, player.player(), NOSE, 0.0);
                            take(helper, empty, player.player());
                        })
                .thenSucceed();
    }

    public static void twoPlayersAndOneHook(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, PLACE);
        ServerPlayer first = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        VehicleTestRig.Connected second = VehicleTestRig.connectedPlayer(helper, BESIDE_TOO);
        helper.startSequence()
                .thenExecuteAfter(
                        SOME_TICKS,
                        () -> {
                            take(helper, jeep, first);
                            click(helper, jeep, second.player(), NOSE, 0.0);
                            assertHeldBy(helper, jeep, first);
                            helper.assertValueEqual(jeep.seatOf(second.player()), -1, "his seat");
                            Component heldBy =
                                    Component.translatable(
                                            TEXT + "held_by", first.getDisplayName());
                            helper.assertValueEqual(texts(second, heldBy), 1, "texts");
                            click(helper, jeep, first, NOSE, 0.0);
                            take(helper, jeep, second.player());
                        })
                .thenSucceed();
    }

    public static void aPlayerHoldsOneHookOnly(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, new BlockPos(6, 1, 6));
        VehicleEntity other = jeep(helper, new BlockPos(17, 1, 6));
        VehicleTestRig.Connected player = VehicleTestRig.connectedPlayer(helper, PLACE);
        helper.startSequence()
                .thenExecuteAfter(
                        SOME_TICKS,
                        () -> {
                            take(helper, jeep, player.player());
                            click(helper, other, player.player(), NOSE, 0.0);
                            assertOnBumper(helper, other, "of the second Jeep");
                            assertHeldBy(helper, jeep, player.player());
                            helper.assertValueEqual(
                                    texts(player, Component.translatable(TEXT + "one_hook")),
                                    1,
                                    "texts");
                            click(helper, jeep, player.player(), NOSE, 0.0);
                            take(helper, other, player.player());
                        })
                .thenSucceed();
    }

    // ---- Put it on a block ----

    /** The chest opens for the same click with no hook in the hand. */
    public static void theHookGoesOnAnyBlock(GameTestHelper helper) {
        ServerPlayer player = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        for (Block block :
                new Block[] {
                    Blocks.OAK_LOG,
                    Blocks.STONE_SLAB,
                    Blocks.OAK_LEAVES,
                    Blocks.GLASS,
                    Blocks.TORCH,
                    Blocks.CHEST
                }) {
            helper.setBlock(AHEAD, block);
            VehicleEntity jeep = jeep(helper, PLACE);
            take(helper, jeep, player);
            clickBlock(helper, player, AHEAD);
            assertHookedOn(helper, jeep, AHEAD);
            helper.assertTrue(player.containerMenu == player.inventoryMenu, block + " has opened");
            jeep.discard();
        }
        clickBlock(helper, player, AHEAD);
        helper.assertTrue(player.containerMenu != player.inventoryMenu, "the chest is shut");
        player.closeContainer();
        helper.succeed();
    }

    /** The click names a place at which there is no block any more. He keeps the hook each time. */
    public static void airAndWaterTakeNoHook(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, PLACE);
        VehicleTestRig.Connected player = VehicleTestRig.connectedPlayer(helper, BESIDE);
        take(helper, jeep, player.player());
        Component gone = Component.translatable(TEXT + "block_gone");
        for (Block block : new Block[] {Blocks.AIR, Blocks.WATER}) {
            helper.setBlock(AHEAD, block);
            int before = texts(player, gone);
            clickBlock(helper, player.player(), AHEAD);
            assertHeldBy(helper, jeep, player.player());
            helper.assertValueEqual(texts(player, gone), before + 1, "texts on " + block);
        }
        helper.setBlock(AHEAD, Blocks.OAK_LOG);
        clickBlock(helper, player.player(), AHEAD);
        assertHookedOn(helper, jeep, AHEAD);
        helper.succeed();
    }

    public static void theHookSitsAtTheClickedPoint(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, PLACE);
        ServerPlayer player = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        helper.setBlock(AHEAD, Blocks.STONE_SLAB);
        take(helper, jeep, player);
        Vec3 point = Vec3.atLowerCornerOf(helper.absolutePos(AHEAD)).add(0.2, 0.5, 0.7);
        clickBlock(helper, player, AHEAD, point);
        Vec3 hook = VehicleWinch.hook(jeep);
        helper.assertTrue(
                hook != null && hook.closerThan(point, EXACT),
                "the hook is at " + hook + ", not at " + point);
        double length = outlet(jeep).distanceTo(point);
        helper.assertTrue(
                Math.abs(VehicleWinch.cableLength(jeep) - length) < EXACT,
                "the cable is " + VehicleWinch.cableLength(jeep) + " long, not " + length);
        helper.succeed();
    }

    /** The Jeep looks to the east. The places are at the height of its winch, straight ahead. */
    public static void at24BlocksItHoldsAndAt25ItSaysTooFar(GameTestHelper helper) {
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(5, 1, 12), -90.0F);
        VehicleTestRig.Connected player = VehicleTestRig.connectedPlayer(helper, MIDDLE);
        withRange(
                24.0,
                () -> {
                    take(helper, jeep, player.player());
                    Vec3 tooFar = outlet(jeep).add(24.4, 0.0, 0.0);
                    placeAndClick(helper, player.player(), tooFar);
                    assertHeldBy(helper, jeep, player.player());
                    helper.assertValueEqual(
                            texts(player, Component.translatable(TEXT + "too_far", 25, 24)),
                            1,
                            "texts");
                    Vec3 near = outlet(jeep).add(23.99, 0.0, 0.0);
                    placeAndClick(helper, player.player(), near);
                    helper.assertValueEqual(
                            jeep.winchBlock(), BlockPos.containing(near), "the hooked block");
                });
        helper.succeed();
    }

    // ---- It stays ----

    public static void theHookStaysWhenTheDriverGetsOutAndAnotherGetsIn(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, PLACE);
        helper.setBlock(AHEAD, Blocks.STONE);
        putOn(helper, jeep, AHEAD);
        helper.startSequence()
                .thenExecuteAfter(
                        SOME_TICKS,
                        () -> {
                            assertHookedOn(helper, jeep, AHEAD);
                            VehicleTestRig.mockDriver(helper, jeep);
                        })
                .thenExecuteAfter(
                        SOME_TICKS,
                        () -> {
                            jeep.driver().stopRiding();
                            VehicleTestRig.mockDriver(helper, jeep);
                        })
                .thenExecuteAfter(
                        SOME_TICKS,
                        () -> {
                            assertHookedOn(helper, jeep, AHEAD);
                            jeep.driver().stopRiding();
                        })
                .thenExecuteAfter(
                        SOME_TICKS,
                        () -> {
                            assertHookedOn(helper, jeep, AHEAD);
                            VehicleTestRig.mockDriver(helper, jeep);
                            VehicleTestRig.hold(jeep, CarInput.GAS);
                        })
                .thenExecuteAfter(
                        SOME_TICKS,
                        () ->
                                helper.assertTrue(
                                        jeep.flag(VehicleEntity.WINCH_PULL),
                                        "it does not pull for the next driver"))
                .thenSucceed();
    }

    /** The Jeep comes to its block with the gas held, stands there, and is then set past it. */
    public static void theHookStaysBehindTheCarAndTwoBlocksFromIt(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, PLACE);
        BlockPos near = new BlockPos(12, 1, 11);
        helper.setBlock(near, Blocks.STONE);
        putOn(helper, jeep, near);
        VehicleTestRig.mockDriver(helper, jeep);
        VehicleTestRig.hold(jeep, CarInput.GAS);
        helper.startSequence()
                .thenExecuteAfter(
                        30,
                        () -> {
                            assertHookedOn(helper, jeep, near);
                            double left = VehicleWinch.hook(jeep).z - jeep.getZ() - NOSE;
                            helper.assertTrue(left < 2.0, "it is still " + left + " away");
                            VehicleTestRig.hold(jeep, 0);
                            jeep.snapTo(jeep.getX(), jeep.getY(), jeep.getZ() + 8.0, 0.0F, 0.0F);
                        })
                .thenExecuteAfter(
                        SOME_TICKS,
                        () -> {
                            assertHookedOn(helper, jeep, near);
                            double ahead = VehicleWinch.hook(jeep).z - jeep.getZ();
                            helper.assertTrue(ahead < -3.1, "its hook is " + ahead + " ahead");
                            jeep.driver().stopRiding();
                        })
                .thenExecuteAfter(SOME_TICKS, () -> assertHookedOn(helper, jeep, near))
                .thenSucceed();
    }

    // ---- It comes loose ----

    /** Another block in its place holds it as well. Whoever is far away reads nothing. */
    public static void aBrokenBlockLetsTheHookComeLoose(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, PLACE);
        helper.setBlock(AHEAD, Blocks.OAK_LOG);
        putOn(helper, jeep, AHEAD);
        VehicleTestRig.Connected near = VehicleTestRig.connectedPlayer(helper, BESIDE);
        VehicleTestRig.Connected far = VehicleTestRig.connectedPlayer(helper, BESIDE_TOO);
        far.player().setPos(far.player().position().add(0.0, 30.0, 0.0));
        Component loose = Component.translatable(TEXT + "came_loose");
        helper.startSequence()
                .thenExecuteAfter(SOME_TICKS, () -> helper.setBlock(AHEAD, Blocks.STONE))
                .thenExecuteAfter(
                        SOME_TICKS,
                        () -> {
                            assertHookedOn(helper, jeep, AHEAD);
                            helper.assertValueEqual(texts(near, loose), 0, "texts too early");
                            helper.setBlock(AHEAD, Blocks.AIR);
                        })
                .thenExecuteAfter(
                        SOME_TICKS,
                        () -> {
                            assertOnBumper(helper, jeep, "after the block has gone");
                            helper.assertValueEqual(texts(near, loose), 1, "texts");
                            helper.assertValueEqual(texts(far, loose), 0, "texts far away");
                        })
                .thenSucceed();
    }

    public static void aJeepThatIsRemovedLetsItsHookComeLoose(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, PLACE);
        helper.setBlock(AHEAD, Blocks.STONE);
        putOn(helper, jeep, AHEAD);
        VehicleTestRig.Connected near = VehicleTestRig.connectedPlayer(helper, BESIDE);
        jeep.discard();
        assertOnBumper(helper, jeep, "of a Jeep that has gone");
        helper.assertValueEqual(
                texts(near, Component.translatable(TEXT + "came_loose")), 1, "texts");
        helper.succeed();
    }

    /**
     * The chunk of the Jeep stays loaded without ticks, so the test makes its tick. With ticks the
     * game keeps every chunk loaded to which a cable of the usual length can reach.
     */
    public static void theBlocksChunkUnloads(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChunkPos test = ChunkPos.containing(helper.absolutePos(MIDDLE));
        ChunkPos home = new ChunkPos(test.x() - FAR_CHUNKS_WEST, test.z());
        ChunkPos next = new ChunkPos(home.x(), home.z() + 1);
        BlockPos place = home.getBlockAt(8, helper.absolutePos(MIDDLE).getY(), 8);
        BlockPos block = place.offset(0, 0, 10);
        ServerPlayer player = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        VehicleEntity[] jeep = new VehicleEntity[1];
        forced(level, true, home, next);
        helper.startSequence()
                .thenWaitUntil(() ->
                        VehicleTestRig.patiently(() -> {
                            helper.assertTrue(isTicking(level, home), "the Jeep's chunk");
                            helper.assertTrue(isTicking(level, next), "the block's chunk");
                        }))
                .thenExecute(() -> {
                    for (BlockPos under :
                            BlockPos.betweenClosed(
                                    place.offset(-3, -1, -4), place.offset(3, -1, 4))) {
                        level.setBlockAndUpdate(under, Blocks.STONE.defaultBlockState());
                    }
                    level.setBlockAndUpdate(block, Blocks.STONE.defaultBlockState());
                    jeep[0] =
                            VehicleTestRig.builtAt(
                                    helper, VehicleKind.JEEP, Vec3.atBottomCenterOf(place), 0.0F);
                    Vec3 stood = player.position();
                    take(helper, jeep[0], player);
                    clickAt(player, block, Vec3.atCenterOf(block));
                    // In the same tick, so that he loads no chunk there.
                    player.setPos(stood);
                    helper.assertValueEqual(jeep[0].winchBlock(), block, "the hooked block");
                    level.getChunkSource().addTicketWithRadius(TicketType.PORTAL, home, 0);
                })
                .thenExecuteAfter(
                        SOME_TICKS,
                        () -> {
                            helper.assertValueEqual(jeep[0].winchBlock(), block, "the block");
                            forced(level, false, home, next);
                        })
                .thenWaitUntil(() ->
                        VehicleTestRig.patiently(
                                () -> helper.assertFalse(level.isLoaded(block), "it is loaded")))
                .thenExecute(() -> {
                    helper.assertFalse(jeep[0].isRemoved(), "the Jeep went too: no test");
                    VehicleExtras.tick(jeep[0]);
                    assertOnBumper(helper, jeep[0], "after the block has unloaded");
                    jeep[0].discard();
                    level.getChunkSource().removeTicketWithRadius(TicketType.PORTAL, home, 0);
                })
                .thenSucceed();
    }

    private static void forced(ServerLevel level, boolean loaded, ChunkPos... chunks) {
        for (ChunkPos chunk : chunks) {
            level.setChunkForced(chunk.x(), chunk.z(), loaded);
        }
    }

    private static boolean isTicking(ServerLevel level, ChunkPos chunk) {
        return level.isPositionTickingWithEntitiesLoaded(chunk.pack());
    }

    /** Its driver goes along, and another player stays behind. Both read once what became of it. */
    public static void aPortalBringsTheHookBack(GameTestHelper helper) {
        PortalExit exit = PortalExit.inTheEnd(helper);
        exit.floor(Blocks.STONE);
        VehicleEntity jeep = jeep(helper, PLACE);
        helper.setBlock(AHEAD, Blocks.OAK_LOG);
        putOn(helper, jeep, AHEAD);
        VehicleTestRig.Connected behind = VehicleTestRig.connectedPlayer(helper, BESIDE);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        Component loose = Component.translatable(TEXT + "came_loose");
        helper.startSequence()
                .thenExecuteAfter(
                        SOME_TICKS,
                        () -> {
                            assertHookedOn(helper, jeep, AHEAD);
                            exit.send(jeep);
                        })
                .thenWaitUntil(() -> VehicleTestRig.patiently(() -> exit.arrived(jeep)))
                .thenExecute(() -> {
                    try {
                        assertOnBumper(helper, exit.arrived(jeep), "behind the portal");
                        helper.assertValueEqual(texts(driver, loose), 1, "texts of the driver");
                        helper.assertValueEqual(texts(behind, loose), 1, "texts before it");
                    } finally {
                        exit.clear();
                    }
                })
                .thenSucceed();
    }

    // ---- What ends the carrying ----

    public static void theHolderDies(GameTestHelper helper) {
        ServerPlayer player = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        carriedUntil(helper, player, _ -> player.kill(helper.getLevel()));
    }

    public static void theHolderBecomesASpectator(GameTestHelper helper) {
        ServerPlayer player = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        carriedUntil(helper, player, _ -> player.setGameMode(GameType.SPECTATOR));
    }

    public static void theHolderLeavesTheGame(GameTestHelper helper) {
        VehicleTestGuest guest =
                VehicleTestGuest.join(helper, helper.absoluteVec(Vec3.atBottomCenterOf(BESIDE)));
        carriedUntil(helper, guest, _ -> VehicleTestGuest.leave(helper, guest));
    }

    public static void theHolderGetsIntoAVehicle(GameTestHelper helper) {
        ServerPlayer player = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        carriedUntil(
                helper,
                player,
                jeep -> {
                    click(helper, jeep, player, 0.0, 1.0);
                    helper.assertValueEqual(jeep.seatOf(player), 0, "his seat");
                });
    }

    /** Lets a player carry a hook for some ticks, then does something that ends it. */
    private static void carriedUntil(
            GameTestHelper helper, ServerPlayer player, Consumer<VehicleEntity> end) {
        VehicleEntity jeep = jeep(helper, PLACE);
        helper.startSequence()
                .thenExecuteAfter(SOME_TICKS, () -> take(helper, jeep, player))
                .thenExecuteAfter(
                        SOME_TICKS,
                        () -> {
                            assertHeldBy(helper, jeep, player);
                            end.accept(jeep);
                        })
                .thenExecuteAfter(2, () -> assertOnBumper(helper, jeep, "after that"))
                .thenSucceed();
    }

    /** His eyes are straight above the winch, half a block before the end and half a block past. */
    public static void theHolderWalksPastTheEndOfTheCable(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, PLACE);
        VehicleTestRig.Connected player = VehicleTestRig.connectedPlayer(helper, BESIDE);
        double range = VehicleKind.JEEP.handling().extras().winchRange();
        Component ended = Component.translatable(TEXT + "cable_ended");
        helper.startSequence()
                .thenExecuteAfter(
                        SOME_TICKS,
                        () -> {
                            take(helper, jeep, player.player());
                            goAbove(jeep, player.player(), range - 0.5);
                        })
                .thenExecuteAfter(
                        SOME_TICKS,
                        () -> {
                            assertHeldBy(helper, jeep, player.player());
                            double length = VehicleWinch.cableLength(jeep);
                            helper.assertTrue(
                                    Math.abs(length - range + 0.5) < EXACT,
                                    "the cable is " + length + " long");
                            goAbove(jeep, player.player(), range + 0.5);
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            assertOnBumper(helper, jeep, "past the end of the cable");
                            helper.assertValueEqual(texts(player, ended), 1, "texts");
                        })
                .thenSucceed();
    }

    private static void goAbove(VehicleEntity jeep, Player player, double blocks) {
        Vec3 eye = outlet(jeep).add(0.0, blocks, 0.0);
        player.setPos(eye.x, eye.y - player.getEyeHeight(), eye.z);
    }

    // ---- Helpers ----

    private static VehicleEntity jeep(GameTestHelper helper, BlockPos at) {
        return VehicleTestRig.built(helper, VehicleKind.JEEP, at, 0.0F);
    }

    /** Clicks with the main hand on a place of a Jeep, 0.8 above its own place. */
    static void click(
            GameTestHelper helper, VehicleEntity jeep, Player player, double forward, double left) {
        float yaw = jeep.getYRot();
        Vec3 place =
                jeep.position()
                        .add(
                                VehicleSpec.offsetX(forward, left, yaw),
                                CABLE_HEIGHT,
                                VehicleSpec.offsetZ(forward, left, yaw));
        for (int index = 0; index < jeep.spec().sections().size(); index++) {
            VehicleSectionEntity section = jeep.section(index);
            if (section.getBoundingBox().inflate(EXACT).contains(place)) {
                player.interactOn(
                        section, InteractionHand.MAIN_HAND, place.subtract(section.position()));
                return;
            }
        }
        throw helper.assertionException("vehicle: no section is at " + place);
    }

    /** Turns the eyes of a player to the left side of a Jeep and clicks on what he aims at. */
    private static void aimAndClick(
            GameTestHelper helper, VehicleEntity jeep, Player player, double forward) {
        Vec3 target = jeep.position().add(1.0, 1.0, forward);
        player.setPos(target.x + 2.5, jeep.getY(), target.z);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, target);
        if (!(VehicleTestGuest.pick(player) instanceof EntityHitResult hit)) {
            throw helper.assertionException("vehicle: he aims at no vehicle");
        }
        player.interactOn(
                hit.getEntity(),
                InteractionHand.MAIN_HAND,
                hit.getLocation().subtract(hit.getEntity().position()));
    }

    /** Takes the hook from the bumper of a Jeep and checks that the player has it. */
    static void take(GameTestHelper helper, VehicleEntity jeep, Player player) {
        click(helper, jeep, player, NOSE, 0.0);
        assertHeldBy(helper, jeep, player);
    }

    /** Puts the hook of a Jeep on a block by the hand of a player who then goes away. */
    static void putOn(GameTestHelper helper, VehicleEntity jeep, BlockPos block) {
        ServerPlayer player = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        take(helper, jeep, player);
        clickBlock(helper, player, block);
        assertHookedOn(helper, jeep, block);
        player.discard();
    }

    private static void clickBlock(GameTestHelper helper, ServerPlayer player, BlockPos block) {
        clickBlock(helper, player, block, Vec3.atCenterOf(helper.absolutePos(block)));
    }

    private static void clickBlock(
            GameTestHelper helper, ServerPlayer player, BlockPos block, Vec3 point) {
        clickAt(player, helper.absolutePos(block), point);
    }

    /** Puts a stone where a place is and clicks on that place. */
    private static void placeAndClick(GameTestHelper helper, ServerPlayer player, Vec3 point) {
        BlockPos block = BlockPos.containing(point);
        helper.getLevel().setBlockAndUpdate(block, Blocks.STONE.defaultBlockState());
        clickAt(player, block, point);
    }

    /**
     * Stands a player beside a block and clicks on a place of it with his main hand, as his client
     * tells it: with the packet that every click on a block sends.
     */
    private static void clickAt(ServerPlayer player, BlockPos block, Vec3 point) {
        player.setPos(block.getX() + 0.5, block.getY(), block.getZ() - 1.5);
        BlockHitResult hit = new BlockHitResult(point, Direction.NORTH, block, false);
        player.connection.handleUseItemOn(
                new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND, hit, 0));
    }

    private static Vec3 outlet(VehicleEntity jeep) {
        return VehicleWinch.outlet(jeep);
    }

    /** Runs steps with another length of the cable. All of them happen in the present tick. */
    private static void withRange(double blocks, Runnable steps) {
        ModConfigSpec.ConfigValue<Double> range =
                SlowVehiclesEnvironment.decimal(VehicleKind.JEEP, "winch_range");
        double before = range.get();
        range.set(blocks);
        VehicleKind.JEEP.dropHandlingCache();
        try {
            steps.run();
        } finally {
            range.set(before);
            VehicleKind.JEEP.dropHandlingCache();
        }
    }

    /** Returns how often a player has read a text above his hotbar. */
    private static int texts(VehicleTestRig.Connected player, Component text) {
        List<Packet<?>> sent = player.sent();
        int count = 0;
        for (Packet<?> packet : sent) {
            if (packet instanceof ClientboundSystemChatPacket line
                    && line.overlay()
                    && line.content().equals(text)) {
                count++;
            }
        }
        return count;
    }

    private static void assertHeldBy(GameTestHelper helper, VehicleEntity jeep, Player player) {
        helper.assertValueEqual(jeep.winchHolderId(), player.getId(), "who has the hook");
    }

    private static void assertHookedOn(GameTestHelper helper, VehicleEntity jeep, BlockPos block) {
        VehicleWinchGameTests.assertHookedOn(helper, jeep, block);
    }

    private static void assertOnBumper(GameTestHelper helper, VehicleEntity jeep, String when) {
        helper.assertTrue(VehicleWinch.isOnBumper(jeep), "the hook is not on the bumper " + when);
    }

    /** Checks that a click has seated the player, and gets him out again. */
    private static void assertGotIn(
            GameTestHelper helper, VehicleEntity jeep, Player player, String where) {
        helper.assertValueEqual(jeep.seatOf(player), 0, "his seat after a click " + where);
        assertOnBumper(helper, jeep, "after a click " + where);
        player.stopRiding();
    }
}
