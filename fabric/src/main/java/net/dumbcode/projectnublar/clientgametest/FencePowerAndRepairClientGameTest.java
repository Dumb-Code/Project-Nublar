package net.dumbcode.projectnublar.clientgametest;

import net.dumbcode.projectnublar.block.ElectricFencePostBlock;
import net.dumbcode.projectnublar.block.api.fence.BlockConnectableBase;
import net.dumbcode.projectnublar.block.api.fence.ConnectableBlockEntity;
import net.dumbcode.projectnublar.block.api.fence.Connection;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Player power, cut and wire-spool repair of a six-block low-security fence run at dusk.
 *
 * <ul>
 * <li>{@code m0_fence_unpowered.png} shows two low-security posts framing six continuous strands
 * across the middle, with both post lamps dark.</li>
 * <li>{@code m0_fence_powered.png} shows the same six strands intact, both post lamps lit and the
 * creative generator beside the post on the right.</li>
 * <li>{@code m0_fence_wire_broken.png} shows a gap with bent ends in the lowest strand at the
 * horizontal centre of the run, with the other five strands still continuous.</li>
 * <li>{@code m0_fence_wire_repaired.png} shows the lowest strand continuous across that same gap,
 * all five other strands intact and the two post lamps lit.</li>
 * </ul>
 *
 * <p>About five seconds of game ticks, plus chunk and packet synchronisation.
 */
public final class FencePowerAndRepairClientGameTest implements FabricClientGameTest {
    private static final BlockPos SOURCE_POST = new BlockPos(0, -60, 0);
    private static final BlockPos OTHER_POST = new BlockPos(6, -60, 0);
    private static final BlockPos CUT = new BlockPos(3, -60, 0);
    private static final double CUT_STRAND_HEIGHT = 0.25D;
    private static final int POST_HEIGHT = 3;
    private static final int STRANDS_PER_LAYER = 2;
    private static final int POWER_SETTLE_TICKS = 20;
    private static final int ATTACK_BUTTON = 0;
    private static final String LOW_SECURITY_POST =
            "projectnublar:low_security_electric_fence_post";

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder()
                .setUseConsistentSettings(true).create()) {
            stringFence(context, world);
            checkIntact(world, false);
            capture(context, world, "m0_fence_unpowered", false);

            world.getServer().runCommand("setblock -1 -60 0 projectnublar:creative_generator");
            context.waitTicks(POWER_SETTLE_TICKS);
            checkIntact(world, true);
            capture(context, world, "m0_fence_powered", true);

            cutWire(context, world);
            CutState cut = world.getServer().computeOnServer(server -> readCut(server.overworld()));
            if (!cut.lowStrandOpen()) {
                throw new IllegalStateException(
                        "The attack did not cut the lowest strand at " + CUT);
            }
            capture(context, world, "m0_fence_wire_broken", true);

            repairWire(context, world, cut);
            checkIntact(world, true);
            capture(context, world, "m0_fence_wire_repaired", true);
        }
    }

    private static void stringFence(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("gamemode creative @p");
        world.getServer().runCommand("tp @p 3.5 -60 -2.5 facing 3.5 -59 0.5");
        world.getConnection().waitForChunksDownload();
        world.getServer().runCommand("time set 13000");
        world.getServer().runCommand("setblock 0 -60 0 " + LOW_SECURITY_POST);
        world.getServer().runCommand("setblock 6 -60 0 " + LOW_SECURITY_POST);
        equipSpool(world);
        useSpool(context, world, SOURCE_POST, Direction.NORTH);
        useSpool(context, world, OTHER_POST, Direction.NORTH);
    }

    private static void cutWire(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("item replace entity @p weapon.mainhand with minecraft:air");
        world.getServer().runCommand(
                "execute anchored eyes run tp @p 3.5 -60 -2.5 facing 3.5 -59.75 0.5");
        TestServerConnection connection = world.getConnection();
        connection.waitForClientboundPackets();
        context.waitTicks(2);
        boolean aimed = context.computeOnClient(client ->
                client.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(CUT));
        boolean hitLowestWire = world.getServer().computeOnServer(server ->
                isAimedAtCut(BlockConnectableBase.getHitChunk(connection.getServerPlayer())));
        if (!aimed || !hitLowestWire) {
            throw new IllegalStateException("The crosshair could not target the lowest wire at "
                    + CUT + " (client hit cell=" + aimed
                    + ", server hit strand=" + hitLowestWire + ")");
        }
        context.getInput().pressMouse(ATTACK_BUTTON);
        connection.waitForServerboundPackets();
        context.waitTicks(2);
    }

    private static boolean isAimedAtCut(@Nullable BlockConnectableBase.HitChunk hit) {
        return hit != null && hit.connection().getPosition().equals(CUT)
                && hit.connection().getOffset() == CUT_STRAND_HEIGHT;
    }

    private static CutState readCut(ServerLevel level) {
        if (!(level.getBlockEntity(CUT) instanceof ConnectableBlockEntity wire)) {
            return new CutState(true, false);
        }
        boolean lowStrandOpen = true;
        boolean otherStrandPowered = false;
        for (Connection connection : wire.getConnections()) {
            if (connection.getOffset() == CUT_STRAND_HEIGHT) {
                lowStrandOpen = connection.isBroken() && !connection.isPowered(level);
            } else {
                otherStrandPowered = !connection.isBroken() && connection.isPowered(level);
            }
        }
        return new CutState(lowStrandOpen, otherStrandPowered);
    }

    private static void repairWire(ClientGameTestContext context, TestSingleplayerContext world,
                                   CutState cut) {
        world.getServer().runCommand("tp @p 3.5 -60 -2.5 facing 3.5 -60 0.5");
        equipSpool(world);
        // The top face of the grass is adjacent to the cell with the cut wire.
        useSpool(context, world, CUT.below(), Direction.UP);
        context.waitTicks(POWER_SETTLE_TICKS);
        boolean lowStrandOpen = world.getServer().computeOnServer(
                server -> readCut(server.overworld()).lowStrandOpen());
        if (lowStrandOpen || !cut.otherStrandPowered()) {
            throw new IllegalStateException("Cut and spool repair at " + CUT
                    + " failed. Other strand stayed powered after the cut: "
                    + cut.otherStrandPowered() + ". Lowest strand still open after spool use: "
                    + lowStrandOpen);
        }
    }

    private static void equipSpool(TestSingleplayerContext world) {
        TestServerConnection connection = world.getConnection();
        world.getServer().runOnServer(server -> connection.getServerPlayer().setItemInHand(
                InteractionHand.MAIN_HAND, new ItemStack(ItemInit.WIRE_SPOOL.get())));
    }

    private static void useSpool(ClientGameTestContext context, TestSingleplayerContext world,
                                 BlockPos pos, Direction face) {
        world.getConnection().waitForClientboundPackets();
        Vec3 hitPoint = Vec3.atCenterOf(pos).add(
                face.getStepX() * 0.5D, face.getStepY() * 0.5D, face.getStepZ() * 0.5D);
        BlockHitResult hit = new BlockHitResult(hitPoint, face, pos, false);
        context.runOnClient(client -> client.gameMode.useItemOn(
                client.player, InteractionHand.MAIN_HAND, hit));
        world.getConnection().waitForServerboundPackets();
        context.waitTicks(2);
    }

    private static void checkIntact(TestSingleplayerContext world, boolean powered) {
        world.getServer().runOnServer(server -> checkRun(server.overworld(), powered));
    }

    private static void checkRun(ServerLevel level, boolean powered) {
        for (int row = 0; row < POST_HEIGHT; row++) {
            checkPost(level, SOURCE_POST.above(row), powered);
            checkPost(level, OTHER_POST.above(row), powered);
            for (int x = SOURCE_POST.getX() + 1; x < OTHER_POST.getX(); x++) {
                checkStrands(level, new BlockPos(x, SOURCE_POST.getY() + row, 0), powered);
            }
        }
    }

    private static void checkPost(Level level, BlockPos pos, boolean powered) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get())
                || state.getValue(ElectricFencePostBlock.POWERED_PROPERTY) != powered) {
            throw new IllegalStateException("Expected a low-security post with powered=" + powered
                    + " at " + pos + ", found " + state);
        }
    }

    private static void checkStrands(ServerLevel level, BlockPos pos, boolean powered) {
        if (!level.getBlockState(pos).is(BlockInit.ELECTRIC_FENCE.get())
                || !(level.getBlockEntity(pos) instanceof ConnectableBlockEntity wire)
                || wire.getConnections().size() != STRANDS_PER_LAYER) {
            throw new IllegalStateException("Expected two wire segments at " + pos);
        }
        for (Connection connection : wire.getConnections()) {
            if (connection.isBroken() || connection.isPowered(level) != powered) {
                throw new IllegalStateException("Expected an unbroken wire with powered=" + powered
                        + " at " + pos + " on strand " + connection.getOffset());
            }
        }
    }

    private static void capture(ClientGameTestContext context, TestSingleplayerContext world,
                                String screenshot, boolean powered) {
        world.getServer().runCommand(
                "execute anchored eyes run tp @p 3.5 -60 -6.5 facing 3.5 -58.5 0.5");
        world.getConnection().waitForClientboundPackets();
        world.getConnection().waitForChunksRender();
        context.waitTicks(2);
        context.runOnClient(client -> {
            checkPost(client.level, SOURCE_POST.above(POST_HEIGHT - 1), powered);
            checkPost(client.level, OTHER_POST.above(POST_HEIGHT - 1), powered);
        });
        context.takeScreenshot(screenshot);
    }

    private record CutState(boolean lowStrandOpen, boolean otherStrandPowered) {
    }
}
