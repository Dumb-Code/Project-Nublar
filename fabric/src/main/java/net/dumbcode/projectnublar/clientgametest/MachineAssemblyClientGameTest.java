package net.dumbcode.projectnublar.clientgametest;

import com.geckolib.constant.dataticket.DataTicket;
import java.util.List;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.block.api.multiblock.MultiBlock;
import net.dumbcode.projectnublar.block.api.multiblock.MultiEntityBlock;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.TestMachineInit;
import net.dumbcode.projectnublar.gametest.machine.client.TestMachineScreen;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachinePartBlock;
import net.dumbcode.projectnublar.machine.MachineRegistration;
import net.dumbcode.projectnublar.machine.MachineShapes;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * P1. Assembly through the normal block-use packets.
 * <p>
 * {@code f110_p01_base}: only the lower cube, with “Add the Test Machine Top first” above the
 * hotbar.
 * {@code f110_p01_assembled}: a two-cube machine from the same viewpoint.
 * {@code f110_p01_upper_cell}: the Test Machine inventory screen opened from the upper cell.
 * <p>
 * Then a machine placed and used in the same server tick: its menu reaches the client before
 * the tick's block changes, and the screen still opens with the player in the world.
 * <p>
 * {@code f114_unfinished_machines} (F1.14 P10), at night: the four machines of the lab in pairs,
 * from left to right the Egg Printer, the Incubator, the Sequencer and the Fossil Processor. Each
 * machine touches the end of a cable that a Creative Generator feeds. The left one of each pair has
 * no last part and is dark, with no lit screen, lamp or glow. The right one has all parts and is
 * lit.
 */
public final class MachineAssemblyClientGameTest implements FabricClientGameTest {
    /** The machines from the largest x to the smallest, so from left to right in the picture. */
    private static final List<MachineRegistration<?>> LAB = List.of(BlockInit.EGG_PRINTER,
            BlockInit.INCUBATOR, BlockInit.SEQUENCER, BlockInit.PROCESSOR_MACHINE);
    private static final BlockPos LAB_LEFT = new BlockPos(28, -60, -30);
    private static final int LAB_STEP = 4;
    private static final int SOUTH_YAW = 0;
    private static final int POWER_TIMEOUT_TICKS = 100;
    private static final DataTicket<Identifier> TEXTURE =
            DataTicket.create("projectnublar_machine_texture", Identifier.class);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = Fixture.createWorld(context)) {
            Fixture fixture = new Fixture(context, world);
            fixture.placeBase(partStack(TestMachine.BASE));
            fixture.requireParts(1, false);
            fixture.hold(ItemStack.EMPTY);
            fixture.click(Fixture.MASTER, Direction.NORTH);
            fixture.view(4.5, -60, -3.5, 1.0);
            context.runOnClient(client -> {
                require(client.gui.screen() == null, "An unfinished machine opened a screen");
                GuiRenderState state = new GuiRenderState();
                client.gui.hud.extractRenderState(new GuiGraphicsExtractor(client, state, 0, 0),
                        client.getDeltaTracker());
                String expected = Component.translatable(MachineBlock.PART_FIRST_KEY,
                        Component.translatable(partStack(TestMachine.TOP).getItem()
                                .getDescriptionId())).getString();
                require(MachineScreenClientGameTest.GuiProbe.text(state).stream()
                                .anyMatch(text -> text.value().equals(expected)),
                        "The unfinished machine did not tell the player to add the top");
            });
            fixture.capture("f110_p01_base");

            fixture.placeTop(partStack(TestMachine.TOP));
            fixture.requireParts(3, true);
            fixture.hold(ItemStack.EMPTY);
            fixture.view(4.5, -60, -3.5, 1.0);
            fixture.capture("f110_p01_assembled");
            fixture.click(Fixture.MASTER.above(), Direction.NORTH);
            fixture.awaitOpen();
            fixture.capture("f110_p01_upper_cell");
            fixture.closeScreen();
            fixture.click(Fixture.MASTER, Direction.NORTH);
            fixture.awaitOpen();
            fixture.closeScreen();
            openPlacedInSameTick(fixture);
            unfinishedBesidePower(fixture);
        }
    }

    /** An unfinished machine on a powered line is dark, and a finished one beside it is lit. */
    private static void unfinishedBesidePower(Fixture fixture) {
        ProcessorScene scene = new ProcessorScene(fixture.context, fixture.world);
        fixture.command("tp @p 14.5 -60 -43.5 0 0");
        fixture.world.getConnection().waitForChunksDownload();
        fixture.command("fill -4 -61 -46 34 -61 -26 minecraft:smooth_stone");
        for (int i = 0; i < LAB.size(); i++) {
            MachineRegistration<?> machine = LAB.get(i);
            build(fixture, machine, unfinished(i), machine.partItems().size() - 1);
            build(fixture, machine, finished(i), machine.partItems().size());
        }
        fixture.context.waitFor(client -> {
            for (int i = 0; i < LAB.size(); i++) {
                if (!machine(client.level, finished(i)).isPowered()
                        || !machine(client.level, unfinished(i)).isPowered()) {
                    return false;
                }
            }
            return true;
        }, POWER_TIMEOUT_TICKS);
        fixture.command("time set midnight");
        fixture.command("execute anchored eyes run tp @p 14.5 -60 -43.5 facing 14.5 -59 -29");
        fixture.world.getConnection().waitForChunksRender();
        // The housing and the screens of a finished machine light up over a few ticks.
        fixture.context.waitTicks(POWER_TIMEOUT_TICKS);
        fixture.context.runOnClient(client -> {
            for (int i = 0; i < LAB.size(); i++) {
                String name = LAB.get(i).definition().name();
                require(!isLit(client, unfinished(i)), "The unfinished " + name + " is lit");
                require(isLit(client, finished(i)), "The finished " + name + " is dark");
            }
        });
        try (ProcessorScene.Restore _ = scene.hideReadouts()) {
            fixture.capture("f114_unfinished_machines");
        }
    }

    private static BlockPos unfinished(int machine) {
        return LAB_LEFT.west(2 * machine * LAB_STEP);
    }

    private static BlockPos finished(int machine) {
        return unfinished(machine).west(LAB_STEP);
    }

    /**
     * Places the first parts of a machine with their items. East of it stands a cable with a
     * Creative Generator on top.
     */
    private static void build(Fixture fixture, MachineRegistration<?> machine, BlockPos master,
            int parts) {
        fixture.world.getServer().runOnServer(server -> {
            var level = server.overworld();
            level.setBlockAndUpdate(master.east().above(),
                    BlockInit.CREATIVE_GENERATOR.get().defaultBlockState());
            level.setBlockAndUpdate(master.east(), Block.updateFromNeighbourShapes(
                    BlockInit.POWER_CONDUIT.get().defaultBlockState(), level, master.east()));
            var player = fixture.world.getConnection().getServerPlayer();
            player.setYRot(SOUTH_YAW);
            for (int part = 0; part < parts; part++) {
                ItemStack stack = new ItemStack(machine.partItems().get(part).get());
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                BlockPos clicked = part == 0 ? master.below() : master;
                Direction face = part == 0 ? Direction.UP : Direction.NORTH;
                var hit = new BlockHitResult(
                        Vec3.atCenterOf(clicked).relative(face, 0.5), face, clicked, false);
                require(player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND,
                        hit).consumesAction(), stack + " did not go on at " + master);
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            // An unfinished machine with charge was the one that showed the lit look.
            ProcessorScene.charge(machine(level, master));
        });
        Fixture.waitForMachine(fixture.context, master, machine.block().get(), (1 << parts) - 1);
    }

    private static MachineBlockEntity machine(BlockGetter level, BlockPos master) {
        require(level.getBlockEntity(master) instanceof MachineBlockEntity,
                "Missing the machine at " + master);
        return (MachineBlockEntity) level.getBlockEntity(master);
    }

    /** Returns whether the machine shows its lit look, from its renderer or its block model. */
    static boolean isLit(Minecraft client, BlockPos master) {
        MachineBlockEntity machine = machine(client.level, master);
        var state = client.getBlockEntityRenderDispatcher().tryExtractRenderState(machine,
                client.getDeltaTracker().getGameTimeDeltaPartialTick(false), null, true);
        Identifier texture = state == null ? null : state.getGeckolibData(TEXTURE);
        if (texture != null) {
            return !texture.getPath().endsWith("dark.png");
        }
        // The Sequencer and the Egg Printer are block models at rest.
        BlockState look = machine.getBlockState();
        require(!look.getValue(MachineBlock.ANIMATED), "Nothing draws the machine at " + master);
        return look.getValue(MachineBlock.POWERED);
    }

    /**
     * Takes the machine away, then places it and uses its master in one server task. The server
     * sends block changes at the end of the tick and the menu at once, so without the master's
     * block sent first the client menu finds no block entity and the client leaves the world.
     */
    private static void openPlacedInSameTick(Fixture fixture) {
        fixture.world.getServer().runOnServer(server -> {
            var level = server.overworld();
            level.setBlockAndUpdate(Fixture.MASTER.above(), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(Fixture.MASTER, Blocks.AIR.defaultBlockState());
        });
        fixture.sync();
        fixture.context.runOnClient(client -> require(
                client.level.getBlockEntity(Fixture.MASTER) == null,
                "The client still holds the removed test machine"));
        fixture.world.getServer().runOnServer(server -> {
            var level = server.overworld();
            Fixture.placeAssembled(level, Fixture.MASTER);
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(Fixture.MASTER),
                    Direction.NORTH, Fixture.MASTER, false);
            level.getBlockState(Fixture.MASTER)
                    .useWithoutItem(level, fixture.world.getConnection().getServerPlayer(), hit);
        });
        // This case deliberately sends the open before the client has the blocks.
        Fixture.waitForMachine(
                fixture.context, Fixture.MASTER, TestMachineInit.MACHINE.block().get());
        fixture.awaitOpen();
    }

    static ItemStack partStack(int index) {
        return new ItemStack(TestMachineInit.MACHINE.partItems().get(index).get());
    }

    static void require(boolean passed, String message) {
        if (!passed) {
            throw new IllegalStateException(message);
        }
    }

    /**
     * The shared flat-world setup and real interaction path for the framework playtests.
     * Each method schedules Minecraft work on its owning thread.
     */
    static final class Fixture {
        static final BlockPos MASTER = new BlockPos(4, -60, 0);
        private static final int MACHINE_SYNC_TIMEOUT_TICKS = 100;

        final ClientGameTestContext context;
        final TestSingleplayerContext world;

        Fixture(ClientGameTestContext context, TestSingleplayerContext world) {
            this.context = context;
            this.world = world;
            command("tp @p 4.5 -60 -3.5");
            world.getConnection().waitForChunksDownload();
            command("fill -2 -61 -15 19 -61 4 minecraft:smooth_stone");
            command("time set noon");
            view(4.5, -60, -3.5, 1.0);
        }

        static TestSingleplayerContext createWorld(ClientGameTestContext context) {
            return context.worldBuilder().setUseConsistentSettings(true)
                    .adjustSettings(ClientGameTestScreenshots::configureWorld).create();
        }

        void command(String command) {
            this.world.getServer().runCommand(command);
        }

        void view(double x, double y, double z, double aimHeight) {
            command("execute anchored eyes run tp @p " + x + " " + y + " " + z
                    + " facing 4.5 " + (MASTER.getY() + aimHeight) + " 0.5");
            this.world.getConnection().waitForClientboundPackets();
            this.world.getConnection().waitForChunksRender();
            this.context.waitTick();
        }

        void hold(ItemStack stack) {
            this.world.getServer().runOnServer(server -> this.world.getConnection()
                    .getServerPlayer().setItemInHand(InteractionHand.MAIN_HAND, stack));
            this.world.getConnection().waitForClientboundPackets();
            this.context.waitFor(client ->
                    ItemStack.matches(client.player.getMainHandItem(), stack));
        }

        void placeBase(ItemStack stack) {
            hold(stack);
            click(MASTER.below(), Direction.UP);
        }

        void placeTop(ItemStack stack) {
            hold(stack);
            click(MASTER, Direction.NORTH);
        }

        void click(BlockPos pos, Direction face) {
            Vec3 target = Vec3.atCenterOf(pos).add(face.getStepX() * 0.5,
                    face.getStepY() * 0.5, face.getStepZ() * 0.5);
            command("execute anchored eyes run tp @p 4.5 -60 -3.5 facing "
                    + target.x + " " + target.y + " " + target.z);
            this.world.getConnection().waitForClientboundPackets();
            this.context.waitFor(client -> client.hitResult instanceof BlockHitResult hit
                    && hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(pos)
                    && hit.getDirection() == face, 20);
            this.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
            sync();
        }

        void use(BlockPos pos, Direction face) {
            Vec3 hitLocation = Vec3.atCenterOf(pos).add(face.getStepX() * 0.5,
                    face.getStepY() * 0.5, face.getStepZ() * 0.5);
            this.context.runOnClient(client -> client.gameMode.useItemOn(client.player,
                    InteractionHand.MAIN_HAND, new BlockHitResult(hitLocation, face, pos, false)));
            sync();
        }

        void sync() {
            this.world.getConnection().waitForServerboundPackets();
            this.world.getConnection().waitForClientboundPackets();
            this.context.waitTicks(2);
        }

        void assemble() {
            assemble(MASTER);
            requireParts(3, true);
        }

        void assemble(BlockPos pos) {
            this.world.getServer().runOnServer(server ->
                    placeAssembled(server.overworld(), pos));
            sync();
            waitForMachine(this.context, pos, TestMachineInit.MACHINE.block().get());
        }

        /** Waits for the expected client master and its complete footprint. */
        static void waitForMachine(ClientGameTestContext context, BlockPos master, Block block) {
            int partsMask = block instanceof MachineBlock machine
                    ? machine.definition().fullPartsMask() : 0;
            waitForMachine(context, master, block, partsMask);
        }

        /** Waits for a footprint at a specific stage of a framework machine's assembly. */
        static void waitForMachine(ClientGameTestContext context, BlockPos master, Block block,
                                   int partsMask) {
            try {
                context.waitFor(client -> client.level != null
                        && hasClientMachine(client.level, master, block, partsMask),
                        MACHINE_SYNC_TIMEOUT_TICKS);
            } catch (AssertionError timeout) {
                throw new AssertionError("Timed out waiting for the client to receive the master"
                        + " block entity and every part of " + block + " at " + master
                        + " within " + MACHINE_SYNC_TIMEOUT_TICKS + " ticks", timeout);
            }
        }

        private static boolean hasClientMachine(BlockGetter level, BlockPos master, Block block,
                                                int partsMask) {
            BlockState state = level.getBlockState(master);
            BlockEntity entity = level.getBlockEntity(master);
            if (!state.is(block) || entity == null || !entity.getBlockState().is(block)) {
                return false;
            }
            if (block instanceof MachineBlock machine) {
                return entity instanceof MachineBlockEntity masterEntity
                        && masterEntity.definition() == machine.definition()
                        && masterEntity.partsMask() == partsMask
                        && hasFrameworkParts(level, master, state, machine);
            }
            if (block instanceof MultiEntityBlock machine) {
                var bounds = machine.getFootprint(master, state);
                BlockPos first = BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ);
                BlockPos last =
                        BlockPos.containing(bounds.maxX - 1, bounds.maxY - 1, bounds.maxZ - 1);
                return BlockPos.betweenClosedStream(first, last).allMatch(pos -> {
                    BlockState cell = level.getBlockState(pos);
                    return cell.is(block)
                            && cell.getValue(MultiBlock.FACING) == state.getValue(MultiBlock.FACING)
                            && MultiBlock.getCorePos(cell, pos).equals(master);
                });
            }
            return true;
        }

        private static boolean hasFrameworkParts(BlockGetter level, BlockPos master,
                                                 BlockState state, MachineBlock machine) {
            var definition = machine.definition();
            var shapes = new MachineShapes(definition);
            Block part = machine.registration().partBlock().get();
            Direction facing = state.getValue(MachineBlock.FACING);
            for (int cell = 1; cell < definition.cellCount(); cell++) {
                BlockState cellState = level.getBlockState(
                        master.offset(shapes.turnedCellOffset(facing, cell)));
                if (!cellState.is(part) || cellState.getValue(MachinePartBlock.CELL) != cell
                        || cellState.getValue(MachinePartBlock.FACING) != facing) {
                    return false;
                }
            }
            return true;
        }

        /** Places a finished test machine with its master at {@code pos}, on the server. */
        static void placeAssembled(Level level, BlockPos pos) {
            level.setBlockAndUpdate(pos, TestMachineInit.MACHINE.block().get()
                    .defaultBlockState().setValue(MachineBlock.PARTS, 3));
            level.setBlockAndUpdate(pos.above(), TestMachineInit.MACHINE.partBlock().get()
                    .defaultBlockState().setValue(MachinePartBlock.CELL, 1));
            machine(level, pos);
        }

        void requireParts(int mask, boolean assembled) {
            this.world.getServer().runOnServer(server ->
                    checkParts(server.overworld(), mask, assembled));
            waitForMachine(this.context, MASTER, TestMachineInit.MACHINE.block().get(), mask);
            this.context.runOnClient(client -> checkParts(client.level, mask, assembled));
        }

        private static void checkParts(BlockGetter level, int mask, boolean assembled) {
            TestMachineBlockEntity machine = machine(level, MASTER);
            require(machine.partsMask() == mask && machine.isAssembled() == assembled
                            && level.getBlockState(MASTER).getValue(MachineBlock.PARTS) == mask,
                    "Unexpected test machine parts at " + MASTER + ", expected mask " + mask);
            require(level.getBlockState(MASTER.above())
                            .is(TestMachineInit.MACHINE.partBlock().get()),
                    "The upper part cell is missing");
        }

        void change(Consumer<TestMachineBlockEntity> change) {
            this.world.getServer().runOnServer(server ->
                    change.accept(machine(server.overworld(), MASTER)));
        }

        static TestMachineBlockEntity machine(BlockGetter level, BlockPos pos) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            require(blockEntity instanceof TestMachineBlockEntity,
                    "Missing test machine at " + pos);
            return (TestMachineBlockEntity) blockEntity;
        }

        void open(BlockPos cell) {
            use(cell, Direction.NORTH);
            awaitOpen();
        }

        private void awaitOpen() {
            this.context.waitForScreen(TestMachineScreen.class);
            this.context.runOnClient(client -> require(screen(client).getMenu().machine()
                            .getBlockPos().equals(MASTER),
                    "The test machine screen did not open on the master"));
            pointAtGui(2, 2);
        }

        void closeScreen() {
            this.context.runOnClient(client -> screen(client).onClose());
            sync();
        }

        static TestMachineScreen screen(Minecraft client) {
            require(client.gui.screen() instanceof TestMachineScreen,
                    "Expected the Test Machine screen");
            return (TestMachineScreen) client.gui.screen();
        }

        void capture(String name) {
            ClientGameTestScreenshots.capture(this.context, name);
        }

        void pointAtGui(int x, int y) {
            Cursor cursor = this.context.computeOnClient(client -> {
                var window = client.getWindow();
                return new Cursor(
                        (double) x * window.getScreenWidth() / window.getGuiScaledWidth(),
                        (double) y * window.getScreenHeight() / window.getGuiScaledHeight());
            });
            this.context.getInput().setCursorPos(cursor.x(), cursor.y());
        }

        private record Cursor(double x, double y) {
        }
    }
}
