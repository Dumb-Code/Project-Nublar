package net.dumbcode.projectnublar.clientgametest;

import java.util.List;
import java.util.Locale;
import net.dumbcode.projectnublar.block.ElectricFencePostBlock;
import net.dumbcode.projectnublar.block.api.fence.BlockConnectableBase;
import net.dumbcode.projectnublar.block.api.fence.ConnectableBlockEntity;
import net.dumbcode.projectnublar.block.api.fence.Connection;
import net.dumbcode.projectnublar.block.entity.BlockEntityElectricFencePole;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Part;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Player power, cut and wire-spool repair of a six-block low-security fence run at dusk.
 *
 * <ul>
 * <li>{@code m0_fence_unpowered.png} shows two low-security posts framing six continuous strands
 * across the middle.</li>
 * <li>{@code m0_fence_powered.png} shows the same six strands and a block placed beside the
 * right post. The Creative Generator shows the 1.12.2 generator cube: screens and keypad
 * on the face to the camera, LED grille on the left face. The code checks prove power. The top
 * block of each powered post gives light 10, so the posts and the ground near them can look
 * lighter than in the unpowered picture. The lamp parts do not glow (F3.1).</li>
 * <li>{@code m0_fence_wire_broken.png} shows a one-cell gap through both strands of the bottom
 * row at the horizontal centre of the run. The upper two rows remain continuous.</li>
 * <li>{@code m0_fence_wire_repaired.png} shows both bottom strands filling that same gap and all
 * six strands continuous between the posts.</li>
 * <li>{@code f14b_p06_fence_night_powered.png} shows light around the tops of the powered posts
 * at midnight. {@code f14b_p06_fence_night_unpowered.png} shows the same fence without that
 * light after the generator is switched off and its buffer is emptied.</li>
 * </ul>
 *
 * <p>M0 repairs the run by linking the posts again with a fresh spool. Single-strand cutting
 * (F10) and repairing from an adjacent face (F15) belong to the F3.1 playtest.
 *
 * <p>About five seconds of game ticks, plus chunk and packet synchronisation.
 */
public final class FencePowerAndRepairClientGameTest implements FabricClientGameTest {
    private static final BlockPos SOURCE_POST = new BlockPos(0, -60, 0);
    private static final BlockPos OTHER_POST = new BlockPos(6, -60, 0);
    private static final BlockPos CUT = new BlockPos(3, -60, 0);
    private static final double CUT_STRAND_HEIGHT = 0.25D;
    private static final double STRAND_HEIGHT_TOLERANCE = 1E-6D;
    private static final int POST_HEIGHT = 3;
    private static final int LOW_POST_LIGHT = 10;
    private static final int MIDNIGHT_CLOCK_TICKS = 18_000;
    private static final int FULL_NIGHT_SKY_DARKEN = 11;
    private static final int STRANDS_PER_LAYER = 2;
    private static final int AIM_SETTLE_TICKS = 2;
    private static final int POWER_SETTLE_TICKS = 20;
    private static final double AIM_STANCE_Z = -2.5D;
    private static final int ATTACK_BUTTON = 0;
    private static final int USE_BUTTON = 1;
    private static final String LOW_SECURITY_POST =
            "projectnublar:low_security_electric_fence_post";
    private static final Region FENCE_SPAN = new Region(260, 139, 405, 181);
    private static final Part GENERATOR = new Part("generator", new Region(586, 258, 79, 62));
    private static final Part CUT_CELL = new Part("cut_cell", new Region(350, 255, 154, 60));

    /** Checks the fence through linking, powering, cutting and repair. */
    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(FencePowerAndRepairClientGameTest.class)) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder()
                .setUseConsistentSettings(true)
                .adjustSettings(ClientGameTestScreenshots::configureWorld)
                .create()) {
            stringFence(context, world);
            checkIntact(world, Power.UNPOWERED);
            capture(context, world, Frame.UNPOWERED);

            world.getServer().runCommand("setblock -1 -60 0 projectnublar:creative_generator");
            Fixture.waitForMachine(context, SOURCE_POST.west(), BlockInit.CREATIVE_GENERATOR.get());
            context.waitTicks(POWER_SETTLE_TICKS);
            checkIntact(world, Power.POWERED);
            capture(context, world, Frame.POWERED);

            cutWire(context, world);
            world.getServer().runOnServer(server -> checkBrokenRun(server.overworld()));
            capture(context, world, Frame.BROKEN);

            linkPosts(context, world);
            context.waitTicks(POWER_SETTLE_TICKS);
            checkIntact(world, Power.POWERED);
            capture(context, world, Frame.REPAIRED);
            captureNightLighting(context, world);
        }
    }

    private static void captureNightLighting(ClientGameTestContext context,
                                             TestSingleplayerContext world) {
        var server = world.getServer();
        server.runCommand("gamerule minecraft:advance_time false");
        server.runCommand("time set " + MIDNIGHT_CLOCK_TICKS);
        captureNight(context, world, Power.POWERED, "f14b_p06_fence_night_powered");
        server.runOnServer(game -> {
            var generator = GeneratorLookClientGameTest.generator(
                    game.overworld(), SOURCE_POST.west());
            generator.setSwitchedOn(false);
            generator.getEnergyStorage().setEnergy(0);
        });
        captureNight(context, world, Power.UNPOWERED, "f14b_p06_fence_night_unpowered");
    }

    private static void captureNight(ClientGameTestContext context, TestSingleplayerContext world,
                                     Power power, String screenshot) {
        BlockPos top = OTHER_POST.above(POST_HEIGHT - 1);
        int emission = power == Power.POWERED ? LOW_POST_LIGHT : 0;
        world.getServer().waitFor(server -> {
            var level = server.overworld();
            var state = level.getBlockState(top);
            return state.is(BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get())
                    && state.getValue(ElectricFencePostBlock.POWERED_PROPERTY)
                            == (power == Power.POWERED)
                    && state.getLightEmission() == emission
                    && level.getBrightness(LightLayer.BLOCK, top.north())
                            == Math.max(0, emission - 1);
        }, 120);
        context.waitFor(client -> client.level.getOverworldClockTime() == MIDNIGHT_CLOCK_TICKS
                && client.level.getSkyDarken() >= FULL_NIGHT_SKY_DARKEN
                && client.level.getBrightness(LightLayer.BLOCK, top.north())
                        == Math.max(0, emission - 1), 120);
        world.getConnection().waitForChunksRender();
        context.runOnClient(client -> {
            checkPost(client.level, top, power);
            GeneratorLookClientGameTest.requireInView(client, top);
        });
        ClientGameTestScreenshots.captureAndCompare(
                context, screenshot, new Region(260, 293, 61, 45), List.of());
    }

    private static void stringFence(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("tp @p 3.5 -60 -2.5 facing 3.5 -59 0.5");
        world.getConnection().waitForChunksDownload();
        world.getServer().runCommand("time set 13000");
        world.getServer().runCommand("setblock 0 -60 0 " + LOW_SECURITY_POST);
        world.getServer().runCommand("setblock 6 -60 0 " + LOW_SECURITY_POST);
        var post = BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get();
        for (int layer = 0; layer < POST_HEIGHT; layer++) {
            Fixture.waitForMachine(context, SOURCE_POST.above(layer), post);
            Fixture.waitForMachine(context, OTHER_POST.above(layer), post);
        }
        linkPosts(context, world);
    }

    private static void linkPosts(ClientGameTestContext context, TestSingleplayerContext world) {
        equipSpool(world);
        // Fresh poles begin with a full-cube outline. Their first tick moves it off centre.
        waitForAimUpdate(context, world);
        useSpoolOnPost(context, world, SOURCE_POST);
        useSpoolOnPost(context, world, OTHER_POST);
    }

    private static void cutWire(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("item replace entity @p weapon.mainhand with minecraft:air");
        Vec3 target = new Vec3(
                CUT.getX() + 0.5D, CUT.getY() + CUT_STRAND_HEIGHT, CUT.getZ() + 0.5D);
        Crosshair crosshair = aimAt(context, world, CUT, target);
        TestServerConnection connection = world.getConnection();
        boolean hitLowestWire = world.getServer().computeOnServer(server ->
                isAimedAtCut(BlockConnectableBase.getHitChunk(connection.getServerPlayer())));
        if (!crosshair.hits(CUT, BlockInit.ELECTRIC_FENCE.get()) || !hitLowestWire) {
            throw new IllegalStateException("A player could not target the lowest fence strand at "
                    + CUT + " aiming at " + target + ". Server hit that strand: " + hitLowestWire
                    + ". " + crosshair);
        }
        context.getInput().pressMouse(ATTACK_BUTTON);
        connection.waitForServerboundPackets();
        context.waitTicks(2);
    }

    private static boolean isAimedAtCut(@Nullable BlockConnectableBase.HitChunk hit) {
        return hit != null && hit.connection().getPosition().equals(CUT)
                && isLowestStrand(hit.connection());
    }

    private static CutState readCut(Level level) {
        BlockState state = level.getBlockState(CUT);
        if (state.isAir() && level.getBlockEntity(CUT) == null) {
            return CutState.CELL_MISSING;
        }
        if (!state.is(BlockInit.ELECTRIC_FENCE.get())
                || !(level.getBlockEntity(CUT) instanceof ConnectableBlockEntity wire)
                || wire.getConnections().size() != STRANDS_PER_LAYER) {
            return CutState.UNEXPECTED;
        }
        for (Connection connection : wire.getConnections()) {
            if (isLowestStrand(connection)) {
                if (connection.isBroken()) {
                    return CutState.LOW_STRAND_OPEN;
                }
                return wire.getConnections().stream().noneMatch(Connection::isBroken)
                        ? CutState.INTACT : CutState.UNEXPECTED;
            }
        }
        return CutState.UNEXPECTED;
    }

    private static boolean isLowestStrand(Connection connection) {
        return Math.abs(connection.getOffset() - CUT_STRAND_HEIGHT) < STRAND_HEIGHT_TOLERANCE;
    }

    private static void equipSpool(TestSingleplayerContext world) {
        TestServerConnection connection = world.getConnection();
        world.getServer().runOnServer(server -> connection.getServerPlayer().setItemInHand(
                InteractionHand.MAIN_HAND, new ItemStack(ItemInit.WIRE_SPOOL.get())));
    }

    private static void useSpoolOnPost(ClientGameTestContext context, TestSingleplayerContext world,
                                       BlockPos pos) {
        Vec3 target = world.getServer().computeOnServer(
                server -> postTarget(server.overworld(), pos));
        Crosshair crosshair = aimAt(context, world, pos, target);
        if (!crosshair.hits(pos, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get())) {
            throw new IllegalStateException("A player could not hit the fence post at " + pos
                    + " for spool use while aiming at " + target + ". " + crosshair);
        }
        context.getInput().pressMouse(USE_BUTTON);
        world.getConnection().waitForServerboundPackets();
        context.waitTicks(2);
    }

    private static Crosshair aimAt(ClientGameTestContext context, TestSingleplayerContext world,
                                   BlockPos pos, Vec3 target) {
        world.getServer().runCommand(String.format(Locale.ROOT,
                "execute anchored eyes run tp @p %.3f %d %.3f facing %.3f %.3f %.3f",
                target.x, pos.getY(), AIM_STANCE_Z, target.x, target.y, target.z));
        waitForAimUpdate(context, world);
        return context.computeOnClient(client -> readCrosshair(client, pos, target));
    }

    private static void waitForAimUpdate(ClientGameTestContext context,
                                         TestSingleplayerContext world) {
        world.getConnection().waitForClientboundPackets();
        context.waitTicks(AIM_SETTLE_TICKS);
    }

    private static Crosshair readCrosshair(Minecraft client, BlockPos targetPos, Vec3 target) {
        Vec3 eye = client.player.getEyePosition();
        HitResult hit = client.hitResult;
        BlockPos hitPos = hit instanceof BlockHitResult blockHit ? blockHit.getBlockPos() : null;
        BlockState hitBlock = hitPos == null ? null : client.level.getBlockState(hitPos);
        return new Crosshair(eye, client.player.getViewVector(1F), eye.distanceTo(target),
                client.player.blockInteractionRange(), hit == null ? null : hit.getType(),
                hit == null ? null : hit.getClass().getSimpleName(), hitPos, hitBlock,
                client.level.getBlockState(targetPos));
    }

    private static Vec3 postTarget(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get())
                || !(level.getBlockEntity(pos) instanceof BlockEntityElectricFencePole post)) {
            throw new IllegalStateException("Expected a low-security fence post at " + pos
                    + ", found " + state);
        }
        if (post.isShouldRefreshNextTick()) {
            throw new IllegalStateException(
                    "The fence post outline is still uninitialised at " + pos);
        }
        // The outline turns with the run and can sit off the block centre.
        return post.getCachedShape().bounds().getCenter().add(pos.getX(), pos.getY(), pos.getZ());
    }

    private static void checkIntact(TestSingleplayerContext world, Power power) {
        world.getServer().runOnServer(server -> checkRows(server.overworld(), 0, power));
    }

    private static void checkBrokenRun(ServerLevel level) {
        checkWireForFrame(level, Frame.BROKEN);
        checkRows(level, 1, Power.POWERED);
    }

    private static void checkRows(ServerLevel level, int firstRow, Power power) {
        for (int row = firstRow; row < POST_HEIGHT; row++) {
            checkPost(level, SOURCE_POST.above(row), power);
            checkPost(level, OTHER_POST.above(row), power);
            for (int x = SOURCE_POST.getX() + 1; x < OTHER_POST.getX(); x++) {
                checkStrands(level, new BlockPos(x, SOURCE_POST.getY() + row, 0), power);
            }
        }
    }

    private static void checkPost(Level level, BlockPos pos, Power power) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get())
                || state.getValue(ElectricFencePostBlock.POWERED_PROPERTY)
                        != (power == Power.POWERED)) {
            throw new IllegalStateException("Expected a " + power + " low-security post"
                    + " at " + pos + ", found " + state);
        }
    }

    private static void checkStrands(ServerLevel level, BlockPos pos, Power power) {
        if (!level.getBlockState(pos).is(BlockInit.ELECTRIC_FENCE.get())
                || !(level.getBlockEntity(pos) instanceof ConnectableBlockEntity wire)
                || wire.getConnections().size() != STRANDS_PER_LAYER) {
            throw new IllegalStateException("Expected two wire segments at " + pos);
        }
        for (Connection connection : wire.getConnections()) {
            if (connection.isBroken() || connection.isPowered(level) != (power == Power.POWERED)) {
                throw new IllegalStateException("Expected an unbroken " + power + " wire"
                        + " at " + pos + " on strand " + connection.getOffset());
            }
        }
    }

    private static void capture(ClientGameTestContext context, TestSingleplayerContext world,
                                Frame frame) {
        world.getServer().runCommand("item replace entity @p weapon.mainhand with minecraft:air");
        world.getServer().runCommand(
                "execute anchored eyes run tp @p 3.5 -60 -6.5 facing 3.5 -58.5 0.5");
        world.getConnection().waitForClientboundPackets();
        world.getConnection().waitForChunksRender();
        context.waitTicks(2);
        context.runOnClient(client -> {
            if (!client.player.getMainHandItem().isEmpty()) {
                throw new IllegalStateException("The player's hand must be empty for " + frame);
            }
            checkPost(client.level, SOURCE_POST.above(POST_HEIGHT - 1), frame.power);
            checkPost(client.level, OTHER_POST.above(POST_HEIGHT - 1), frame.power);
            checkWireForFrame(client.level, frame);
        });
        ClientGameTestScreenshots.captureAndCompare(context, frame.screenshot, FENCE_SPAN,
                frame.parts);
    }

    private static void checkWireForFrame(Level level, Frame frame) {
        CutState cut = readCut(level);
        boolean matches = frame == Frame.BROKEN
                ? cut == CutState.CELL_MISSING || cut == CutState.LOW_STRAND_OPEN
                : cut == CutState.INTACT;
        if (!matches) {
            String side = level.isClientSide() ? "client" : "server";
            throw new IllegalStateException(frame + " wire at " + CUT + " on the " + side
                    + " was " + cut);
        }
    }

    private enum Power {
        UNPOWERED, POWERED
    }

    private enum CutState {
        CELL_MISSING, LOW_STRAND_OPEN, INTACT, UNEXPECTED
    }

    private record Crosshair(Vec3 eye, Vec3 look, double aimDistance, double blockReach,
                             @Nullable HitResult.Type type, @Nullable String hitClass,
                             @Nullable BlockPos hitPos, @Nullable BlockState hitBlock,
                             BlockState targetBlock) {
        private boolean hits(BlockPos pos, Block block) {
            return type == HitResult.Type.BLOCK && pos.equals(hitPos)
                    && hitBlock != null && hitBlock.is(block);
        }
    }

    private enum Frame {
        UNPOWERED("m0_fence_unpowered", Power.UNPOWERED, List.of()),
        POWERED("m0_fence_powered", Power.POWERED, List.of(GENERATOR)),
        BROKEN("m0_fence_wire_broken", Power.POWERED, List.of(CUT_CELL, GENERATOR)),
        REPAIRED("m0_fence_wire_repaired", Power.POWERED, List.of(CUT_CELL, GENERATOR));

        private final String screenshot;
        private final Power power;
        private final List<Part> parts;

        Frame(String screenshot, Power power, List<Part> parts) {
            this.screenshot = screenshot;
            this.power = power;
            this.parts = parts;
        }
    }
}
