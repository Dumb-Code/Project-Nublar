package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleExtras;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSectionEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.VehicleWinch;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.HookAim;
import net.dumbcode.projectnublar.entity.vehicle.rule.WinchRule;
import net.dumbcode.projectnublar.network.c2s.VehicleActionPayload;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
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

    /** On the body of a Jeep and of a truck, whose deck is higher than the bumper of a Jeep. */
    private static final double CLICK_HEIGHT = 1.2;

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

    /** He clicks the bumper of a second Jeep: that Jeep keeps its hook and takes his. */
    public static void aPlayerHoldsOneHookOnly(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, new BlockPos(6, 1, 6));
        VehicleEntity other = jeep(helper, new BlockPos(17, 1, 6));
        ServerPlayer player = VehicleTestRig.connectedPlayer(helper, PLACE).player();
        take(helper, jeep, player);
        click(helper, other, player, NOSE, 0.0);
        assertOnBumper(helper, other, "of the second Jeep");
        assertHookedAt(helper, jeep, other, other.spec().nose());
        helper.assertValueEqual(jeep.winchHolderId(), 0, "who has the hook");
        helper.succeed();
    }

    /** Only a finished Jeep gives its hook, and only to a player who does not sneak. */
    public static void theHookGoesBackOnAJeepWithAPartOffAndWithSneak(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, PLACE);
        ServerPlayer player = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        take(helper, jeep, player);
        player.setShiftKeyDown(true);
        click(helper, jeep, player, NOSE, 0.0);
        assertOnBumper(helper, jeep, "after a click with sneak");
        click(helper, jeep, player, NOSE, 0.0);
        assertOnBumper(helper, jeep, "after a second click with sneak");

        player.setShiftKeyDown(false);
        take(helper, jeep, player);
        // Not with the Wrench: a click is for the hook while he carries it.
        VehicleBuildGameTests.takeDoorsOff(jeep);
        jeep.removeLastPart();
        helper.assertFalse(jeep.isComplete(), "only its doors are off");
        click(helper, jeep, player, NOSE, 0.0);
        assertOnBumper(helper, jeep, "of a Jeep with a part off");
        click(helper, jeep, player, NOSE, 0.0);
        assertOnBumper(helper, jeep, "after a second click on that Jeep");
        helper.succeed();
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

    // ---- Put it on a vehicle ----

    /** The middle of the body parts the two ends. An empty hand takes the hook off its own end. */
    public static void aHookOnAVehicleTakesItsNearerEnd(GameTestHelper helper) {
        ServerPlayer player = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        VehicleEntity jeep = jeep(helper, new BlockPos(5, 1, 12));
        for (VehicleKind kind : VehicleKind.values()) {
            VehicleEntity other = VehicleTestRig.built(helper, kind, new BlockPos(18, 1, 14), 0.0F);
            double nose = other.spec().nose();
            double tail = other.spec().tail();
            double middle = (nose + tail) / 2.0;
            for (double clicked : new double[] {nose, middle + 0.1, middle - 0.1, tail}) {
                boolean isAtNose = clicked > middle;
                double end = isAtNose ? nose : tail;
                take(helper, jeep, player);
                click(helper, other, player, clicked, 0.0);
                assertHookedAt(helper, jeep, other, end);

                click(helper, other, player, middle, 0.0);
                helper.assertValueEqual(other.seatOf(player), 0, "his seat after the middle");
                player.stopRiding();
                assertHookedAt(helper, jeep, other, end);
                click(helper, other, player, isAtNose ? nose - 0.4 : tail + 0.4, 0.0);
                assertOnBumper(helper, jeep, "after a click on the hooked end");
                assertOnBumper(helper, other, "of the other vehicle");
            }
            other.discard();
        }
        helper.succeed();
    }

    /** The Wrench takes no part off the other Jeep then, and the part stays in the hand. */
    public static void aCarriedHookComesBeforeAWrenchAndAPart(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, new BlockPos(5, 1, 12));
        VehicleEntity other = jeep(helper, new BlockPos(18, 1, 14));
        ServerPlayer player = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        for (Item held : new Item[] {VehicleInit.WRENCH.get(), VehicleInit.WHEEL.get()}) {
            take(helper, jeep, player);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(held));
            click(helper, other, player, other.spec().tail(), 0.0);
            assertHookedAt(helper, jeep, other, other.spec().tail());
            helper.assertTrue(other.isComplete(), "a part is off after a click with " + held);
            helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "what he holds");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            click(helper, other, player, other.spec().tail(), 0.0);
            assertOnBumper(helper, jeep, "after a click on the hooked end");
        }
        helper.succeed();
    }

    /** What the screen says under the crosshair is what the click then does. */
    public static void theLineUnderTheCrosshairSaysWhatTheClickDoes(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, new BlockPos(5, 1, 8));
        VehicleEntity other = jeep(helper, new BlockPos(18, 1, 14));
        VehicleTestRig.Connected rig = VehicleTestRig.connectedPlayer(helper, BESIDE);
        ServerPlayer player = rig.player();
        helper.assertTrue(
                VehicleWinch.aimed(player, hitOn(other, other.spec().nose())) == null,
                "a line for a player with no hook");

        helper.setBlock(MIDDLE, Blocks.STONE);
        take(helper, jeep, player);
        BlockPos stone = helper.absolutePos(MIDDLE);
        HookAim aim =
                VehicleWinch.aimed(
                        player,
                        new BlockHitResult(Vec3.atCenterOf(stone), Direction.NORTH, stone, false));
        clickBlock(helper, player, MIDDLE);
        assertHookedOn(helper, jeep, MIDDLE);
        assertSaid(helper, aim, HookAim.Target.BLOCK, jeep);
        clickBlock(helper, player, MIDDLE);
        assertOnBumper(helper, jeep, "after a click on the stone");

        for (double end : new double[] {other.spec().nose(), other.spec().tail()}) {
            take(helper, jeep, player);
            aim = VehicleWinch.aimed(player, hitOn(other, end));
            click(helper, other, player, end, 0.0);
            assertHookedAt(helper, jeep, other, end);
            assertSaid(helper, aim, HookAim.Target.VEHICLE, jeep);
            click(helper, other, player, end, 0.0);
            assertOnBumper(helper, jeep, "after a click on the hooked end");
        }

        take(helper, jeep, player);
        aim = VehicleWinch.aimed(player, hitOn(jeep, NOSE));
        assertSaid(helper, aim, HookAim.Target.BUMPER, jeep);
        click(helper, jeep, player, NOSE, 0.0);
        assertOnBumper(helper, jeep, "after a click on it");

        ServerPlayer another = VehicleTestRig.connectedPlayer(helper, BESIDE_TOO).player();
        take(helper, other, another);
        take(helper, jeep, player);
        aim = VehicleWinch.aimed(player, hitOn(other, NOSE));
        assertSaid(helper, aim, HookAim.Target.VEHICLE_ON_A_CABLE, jeep);
        click(helper, other, player, NOSE, 0.0);
        assertHeldBy(helper, jeep, player);
        Component text =
                Component.translatable("message.projectnublar.vehicle.winch.on_another_cable");
        helper.assertValueEqual(texts(rig, text), 1, "texts");
        helper.succeed();
    }

    /** The ghost of a part asks the same question as the click, so none shows then. */
    public static void aClickForAHookPutsNoPartOn(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, new BlockPos(5, 1, 8));
        VehicleEntity other = jeep(helper, new BlockPos(18, 1, 14));
        VehicleBuildGameTests.takeDoorsOff(other);
        ServerPlayer player = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        ItemStack door = new ItemStack(VehicleInit.JEEP_DOOR.get());
        double tail = other.spec().tail();
        int parts = other.parts();

        take(helper, jeep, player);
        player.setItemInHand(InteractionHand.MAIN_HAND, door.copy());
        helper.assertTrue(isForHook(other, player, tail), "he carries a hook and a door");
        click(helper, other, player, tail, 0.0);
        assertHookedAt(helper, jeep, other, tail);
        helper.assertFalse(isForHook(other, player, tail), "he has a door in his main hand");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, door.copy());
        helper.assertTrue(isForHook(other, player, tail), "his empty hand is at the hooked end");
        click(helper, other, player, tail, 0.0);
        assertOnBumper(helper, jeep, "after a click on the hooked end");
        helper.assertFalse(isForHook(other, player, tail), "no hook is there any more");
        helper.assertValueEqual(other.parts(), parts, "the parts that are on");
        helper.succeed();
    }

    private static boolean isForHook(VehicleEntity vehicle, Player player, double forward) {
        return VehicleWinch.isForHook(vehicle, player, hitOn(vehicle, forward).getLocation());
    }

    /** Returns what a player aims at so far ahead on a vehicle, in its middle. */
    private static EntityHitResult hitOn(VehicleEntity vehicle, double forward) {
        float yaw = vehicle.getYRot();
        return new EntityHitResult(
                vehicle,
                vehicle.position()
                        .add(
                                VehicleSpec.offsetX(forward, 0.0, yaw),
                                CLICK_HEIGHT,
                                VehicleSpec.offsetZ(forward, 0.0, yaw)));
    }

    /** Checks what the screen said before a click, against the cable that is out after it. */
    private static void assertSaid(
            GameTestHelper helper, HookAim aim, HookAim.Target target, VehicleEntity jeep) {
        helper.assertTrue(aim != null && aim.target() == target, "it said " + aim);
        helper.assertValueEqual(
                aim.blocks(),
                WinchRule.shownBlocks(VehicleWinch.cableLength(jeep)),
                "the blocks of cable at " + target);
        helper.assertFalse(aim.isTooFar(), "it said too far at " + target);
    }

    /** Another Jeep takes it, and so does its own bumper. */
    public static void aJeepTakesNotItsOwnHook(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, new BlockPos(6, 1, 6));
        VehicleEntity other = jeep(helper, new BlockPos(17, 1, 6));
        VehicleTestRig.Connected player = VehicleTestRig.connectedPlayer(helper, PLACE);
        putOnVehicle(helper, jeep, other, other.spec().tail());
        click(helper, other, player.player(), other.spec().tail(), 0.0);

        take(helper, jeep, player.player());
        click(helper, jeep, player.player(), 0.0, 0.0);
        assertHeldBy(helper, jeep, player.player());
        helper.assertValueEqual(jeep.seatOf(player.player()), -1, "his seat");
        helper.assertValueEqual(
                texts(player, Component.translatable(TEXT + "on_another_cable")), 1, "texts");
        click(helper, jeep, player.player(), NOSE, 0.0);
        assertOnBumper(helper, jeep, "after a click on its own bumper");
        helper.succeed();
    }

    /** The hook of the second Jeep is in a hand and then on a block; at last it is back. */
    public static void aJeepWhoseOwnHookIsOutTakesNoHook(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, new BlockPos(6, 1, 6));
        VehicleEntity other = jeep(helper, new BlockPos(17, 1, 6));
        BlockPos stone = new BlockPos(17, 1, 14);
        helper.setBlock(stone, Blocks.STONE);
        VehicleTestRig.Connected player = VehicleTestRig.connectedPlayer(helper, PLACE);
        ServerPlayer second = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        Component refusal = Component.translatable(TEXT + "on_another_cable");
        take(helper, other, second);
        take(helper, jeep, player.player());
        click(helper, other, player.player(), 0.0, 0.0);
        assertHeldBy(helper, jeep, player.player());
        helper.assertValueEqual(texts(player, refusal), 1, "texts while a player has it");

        clickBlock(helper, second, stone);
        assertHookedOn(helper, other, stone);
        click(helper, other, player.player(), 0.0, 0.0);
        assertHeldBy(helper, jeep, player.player());
        helper.assertValueEqual(texts(player, refusal), 2, "texts while a block has it");

        clickBlock(helper, second, stone);
        assertOnBumper(helper, other, "after a second click on the block");
        click(helper, other, player.player(), 0.0, 0.0);
        assertHookedAt(helper, jeep, other, other.spec().nose());
        helper.succeed();
    }

    // ---- Take it off ----

    /** Two Jeeps are on one chest. Each click takes one hook off, and then the chest opens. */
    public static void anEmptyHandOnTheHookedBlockTakesItOff(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, new BlockPos(6, 1, 6));
        VehicleEntity other = jeep(helper, new BlockPos(17, 1, 6));
        helper.setBlock(AHEAD, Blocks.CHEST);
        putOn(helper, jeep, AHEAD);
        putOn(helper, other, AHEAD);
        ServerPlayer player = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        ServerPlayer second = VehicleTestRig.connectedPlayer(helper, BESIDE_TOO).player();

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        clickBlock(helper, player, AHEAD);
        helper.assertTrue(player.containerMenu != player.inventoryMenu, "a stick opens no chest");
        player.closeContainer();
        assertHookedOn(helper, jeep, AHEAD);
        assertHookedOn(helper, other, AHEAD);

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        clickBlock(helper, player, AHEAD);
        helper.assertTrue(
                VehicleWinch.isOnBumper(jeep) != VehicleWinch.isOnBumper(other),
                "one click takes one hook off");
        clickBlock(helper, second, AHEAD);
        assertOnBumper(helper, jeep, "after the click of a second player");
        assertOnBumper(helper, other, "after the click of a second player");
        helper.assertTrue(
                player.containerMenu == player.inventoryMenu
                        && second.containerMenu == second.inventoryMenu,
                "the chest has opened");
        clickBlock(helper, player, AHEAD);
        helper.assertTrue(player.containerMenu != player.inventoryMenu, "the chest is shut");
        player.closeContainer();
        helper.succeed();
    }

    /** The key of a passenger does nothing. With the hook on the bumper nobody's key does. */
    public static void theWinchKeyInTheSeatTakesItOff(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, PLACE);
        helper.setBlock(AHEAD, Blocks.OAK_LOG);
        putOn(helper, jeep, AHEAD);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        VehicleTestRig.Connected passenger = VehicleTestRig.connectedPlayer(helper, BESIDE);
        jeep.setRider(1, passenger.player());
        VehicleActionPayload key =
                new VehicleActionPayload(jeep.getId(), VehicleActionPayload.WINCH);
        helper.startSequence()
                .thenExecuteAfter(
                        SOME_TICKS,
                        () -> {
                            helper.assertValueEqual(jeep.seatOf(passenger.player()), 1, "his seat");
                            key.handle(passenger.player());
                            assertHookedOn(helper, jeep, AHEAD);
                            key.handle(driver.player());
                            assertOnBumper(helper, jeep, "after the key of the driver");
                        })
                .thenExecuteAfter(
                        SOME_TICKS,
                        () -> {
                            key.handle(driver.player());
                            assertOnBumper(helper, jeep, "after a second press");
                        })
                .thenSucceed();
    }

    // ---- It stays ----

    /** While the arm of the piston comes back, its base is a moving block with no outline. */
    public static void aPistonThatComesBackKeepsTheHook(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, PLACE);
        BlockPos power = AHEAD.east();
        helper.setBlock(
                AHEAD,
                Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.UP));
        helper.setBlock(power, Blocks.REDSTONE_BLOCK);
        boolean[] hasMoved = new boolean[1];
        helper.startSequence()
                .thenWaitUntil(
                        () -> helper.assertBlockProperty(AHEAD, PistonBaseBlock.EXTENDED, true))
                .thenExecuteAfter(
                        SOME_TICKS,
                        () -> {
                            putOn(helper, jeep, AHEAD);
                            helper.setBlock(power, Blocks.AIR);
                        })
                .thenExecuteFor(
                        10,
                        () -> {
                            hasMoved[0] |= helper.getBlockState(AHEAD).is(Blocks.MOVING_PISTON);
                            assertHookedOn(helper, jeep, AHEAD);
                        })
                .thenExecute(() -> {
                    helper.assertTrue(hasMoved[0], "the piston has not moved: no test");
                    helper.assertBlockProperty(AHEAD, PistonBaseBlock.EXTENDED, false);
                })
                .thenSucceed();
    }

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

    /**
     * Another block in its place holds it as well. Whoever is far away reads and hears nothing.
     * NeoForge lets no player of a test hear a sound, so there the test checks the texts only.
     */
    public static void aBrokenBlockLetsTheHookComeLoose(GameTestHelper helper) {
        VehicleEntity jeep = jeep(helper, PLACE);
        helper.setBlock(AHEAD, Blocks.OAK_LOG);
        putOn(helper, jeep, AHEAD);
        VehicleTestRig.Connected near = VehicleTestRig.connectedPlayer(helper, BESIDE);
        VehicleTestRig.Connected far = VehicleTestRig.connectedPlayer(helper, BESIDE_TOO);
        far.player().setPos(far.player().position().add(0.0, 30.0, 0.0));
        Component loose = Component.translatable(TEXT + "came_loose");
        Vec3 hook = VehicleWinch.hook(jeep);
        boolean isHeard = "Fabric".equals(Services.PLATFORM.getPlatformName());
        List<Vec3> heard = isHeard ? List.of(asSent(hook)) : List.of();
        helper.startSequence()
                .thenExecuteAfter(
                        SOME_TICKS,
                        () -> {
                            helper.setBlock(AHEAD, Blocks.STONE);
                            tickHeardBy(helper, jeep, isHeard, near, far);
                        })
                .thenExecuteAfter(
                        SOME_TICKS,
                        () -> {
                            assertHookedOn(helper, jeep, AHEAD);
                            helper.assertValueEqual(texts(near, loose), 0, "texts too early");
                            helper.assertValueEqual(
                                    looseSounds(near).size(), 0, "sounds too early");
                            helper.setBlock(AHEAD, Blocks.AIR);
                            tickHeardBy(helper, jeep, isHeard, near, far);
                        })
                .thenExecuteAfter(
                        SOME_TICKS,
                        () -> {
                            assertOnBumper(helper, jeep, "after the block has gone");
                            helper.assertValueEqual(texts(near, loose), 1, "texts");
                            helper.assertValueEqual(texts(far, loose), 0, "texts far away");
                            helper.assertValueEqual(
                                    looseSounds(near), heard, "the places of the sounds");
                            helper.assertValueEqual(looseSounds(far).size(), 0, "sounds far away");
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

    /** One player is near the Jeep and one near the other vehicle, and both read it. */
    public static void aHookedVehicleThatIsGoneLetsTheHookComeLoose(GameTestHelper helper) {
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(5, 1, 12), -90.0F);
        VehicleEntity other = jeep(helper, new BlockPos(30, 1, 12));
        VehicleTestRig.Connected near =
                VehicleTestRig.connectedPlayer(helper, new BlockPos(5, 1, 8));
        VehicleTestRig.Connected far =
                VehicleTestRig.connectedPlayer(helper, new BlockPos(34, 1, 12));
        withRange(
                24.0,
                () -> {
                    putOnVehicle(helper, jeep, other, other.spec().tail());
                    other.discard();
                });
        assertOnBumper(helper, jeep, "after the hooked vehicle has gone");
        Component loose = Component.translatable(TEXT + "came_loose");
        helper.assertValueEqual(texts(near, loose), 1, "texts beside the Jeep");
        helper.assertValueEqual(texts(far, loose), 1, "texts beside the other vehicle");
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

    /**
     * One Jeep goes with its hook on a log, and then one that holds the hook of a second Jeep: no
     * vehicle has both. The driver who goes reads that the hook came loose, and so does everyone
     * who is still there.
     */
    public static void aPortalBringsTheHookBack(GameTestHelper helper) {
        PortalExit exit = PortalExit.inTheEnd(helper);
        exit.floor(Blocks.STONE);
        VehicleEntity jeep = jeep(helper, new BlockPos(19, 1, 6));
        BlockPos log = new BlockPos(19, 1, 14);
        helper.setBlock(log, Blocks.OAK_LOG);
        putOn(helper, jeep, log);
        VehicleEntity towed = jeep(helper, PLACE);
        VehicleEntity second = jeep(helper, new BlockPos(5, 1, 6));
        putOnVehicle(helper, second, towed, towed.spec().tail());
        VehicleTestRig.Connected behind = VehicleTestRig.connectedPlayer(helper, BESIDE);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        VehicleTestRig.Connected towedDriver = VehicleTestRig.connectedDriver(helper, towed);
        Component loose = Component.translatable(TEXT + "came_loose");
        helper.startSequence()
                .thenExecuteAfter(
                        SOME_TICKS,
                        () -> {
                            assertHookedOn(helper, jeep, log);
                            exit.send(jeep);
                        })
                .thenWaitUntil(() -> VehicleTestRig.patiently(() -> exit.arrived(jeep)))
                .thenExecute(() -> {
                    assertOnBumper(helper, exit.arrived(jeep), "behind the portal");
                    helper.assertValueEqual(
                            second.winchEntityId(), towed.getId(), "the second hook");
                    exit.send(towed);
                })
                .thenWaitUntil(() -> VehicleTestRig.patiently(() -> exit.arrived(towed)))
                .thenExecute(() -> {
                    try {
                        assertOnBumper(helper, second, "of the second Jeep");
                        helper.assertValueEqual(texts(driver, loose), 1, "texts of the driver");
                        helper.assertValueEqual(
                                texts(towedDriver, loose), 2, "texts of the towed driver");
                        helper.assertValueEqual(texts(behind, loose), 2, "texts before it");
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
                _ ->
                        helper.assertTrue(
                                player.startRiding(helper.spawn(EntityTypes.MINECART, BESIDE)),
                                "he does not ride"));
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

    /** Clicks with the main hand on a place of a vehicle. */
    static void click(
            GameTestHelper helper, VehicleEntity jeep, Player player, double forward, double left) {
        float yaw = jeep.getYRot();
        Vec3 place =
                jeep.position()
                        .add(
                                VehicleSpec.offsetX(forward, left, yaw),
                                CLICK_HEIGHT,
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
        putOn(helper, jeep, block, Vec3.atCenterOf(helper.absolutePos(block)));
    }

    /** As {@link #putOn(GameTestHelper, VehicleEntity, BlockPos)}, at a point in the level. */
    static void putOn(GameTestHelper helper, VehicleEntity jeep, BlockPos block, Vec3 point) {
        ServerPlayer player = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        take(helper, jeep, player);
        clickBlock(helper, player, block, point);
        assertHookedOn(helper, jeep, block);
        player.discard();
    }

    /** As {@link #putOn}, on a place of a vehicle. */
    static void putOnVehicle(
            GameTestHelper helper, VehicleEntity jeep, VehicleEntity other, double forward) {
        ServerPlayer player = VehicleTestRig.connectedPlayer(helper, BESIDE).player();
        take(helper, jeep, player);
        click(helper, other, player, forward, 0.0);
        helper.assertValueEqual(jeep.winchEntityId(), other.getId(), "what holds the hook");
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

    /**
     * Makes one more tick of a vehicle, in which some players hear its sounds. The game sends a
     * sound to the player list of the server, in which the players of a test are not. NeoForge
     * makes that list read-only.
     *
     * @param isHeard whether the list can be changed; else nobody hears anything
     */
    private static void tickHeardBy(
            GameTestHelper helper,
            VehicleEntity jeep,
            boolean isHeard,
            VehicleTestRig.Connected near,
            VehicleTestRig.Connected far) {
        List<ServerPlayer> online = helper.getLevel().getServer().getPlayerList().getPlayers();
        try {
            if (isHeard) {
                online.add(near.player());
                online.add(far.player());
            }
            jeep.tick();
        } finally {
            if (isHeard) {
                online.remove(near.player());
                online.remove(far.player());
            }
        }
    }

    /** Returns from where a player has heard that a hook came loose, once for each time. */
    private static List<Vec3> looseSounds(VehicleTestRig.Connected player) {
        List<Vec3> places = new ArrayList<>();
        for (Packet<?> packet : player.sent()) {
            if (packet instanceof ClientboundSoundPacket sound
                    && sound.getSound().value() == VehicleInit.WINCH_HOOK_LOOSE.get()) {
                places.add(new Vec3(sound.getX(), sound.getY(), sound.getZ()));
            }
        }
        return places;
    }

    /** The sound packet holds eighths of a block and gives them back as a float. */
    private static Vec3 asSent(Vec3 place) {
        return new Vec3(
                (int) (place.x * 8.0) / 8.0F,
                (int) (place.y * 8.0) / 8.0F,
                (int) (place.z * 8.0) / 8.0F);
    }

    /** Returns how often a player has read a text above his hotbar. */
    static int texts(VehicleTestRig.Connected player, Component text) {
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

    /** Checks that a hook is on one end of a vehicle: in its middle, 0.8 above the ground. */
    private static void assertHookedAt(
            GameTestHelper helper, VehicleEntity jeep, VehicleEntity other, double end) {
        helper.assertValueEqual(jeep.winchEntityId(), other.getId(), "what holds the hook");
        Vec3 place = other.position().add(0.0, CABLE_HEIGHT, end);
        Vec3 hook = VehicleWinch.hook(jeep);
        helper.assertTrue(
                hook != null && hook.closerThan(place, EXACT),
                "the hook is at " + hook + ", not at " + place);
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
