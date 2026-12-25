package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.client.TestMachineScreen;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * P9. The animated model at rest, the static model, and the two chip installation paths.
 * <p>
 * {@code f110_p09_animated_at_rest}: two iron cubes, with the moving top settled on its base.
 * {@code f110_p09_static}: the static model from the same viewpoint, with the same two cubes.
 * {@code f110_p09_slot_upgrade}: one gold computer chip in the machine's chip slot.
 * {@code f110_p09_use_upgrade}: the same chip and position after installing by block use.
 * <p>
 * F1.14 P2, P19, P30 and P32: the real machines at rest with power.
 * {@code f114_p2_egg_printer}, {@code _sequencer}, {@code _generator}: each has its painted
 * colours, with no purple, white or black patch. The panes of the printer are clear and the ghost
 * egg shows behind them. {@code f114_p2_orange_glass}: the same printer with orange panes that
 * show the ghost egg. These four pictures are the baseline of the run beside Sodium, which saves
 * each as {@code <name>_beside_plain}, the plain run at the left ({@link MachineIdlePictures}).
 * {@code f114_idle_<view>_pair}: the block model at the left and the renderer at the right, from
 * one place. {@code printer_back}: look at the two rear handles beside the port. Both have one
 * grey on each side. P19 is not solved for certain, so say in the verdict whether they are equal.
 * {@code printer_glass} and {@code _far}: no dark line at the edge of a pane or on the rail.
 * {@code sequencer_roof} and {@code _far}, seen over the west side: the blue roof has no dashed or
 * grey line at its west edge, at the door or at the back.
 */
public final class MachineIdleLookClientGameTest implements FabricClientGameTest {
    private static final WindowSize REAL_WINDOW = new WindowSize(1280, 960, 2);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = Fixture.createWorld(context)) {
            Fixture fixture = new Fixture(context, world);
            fixture.assemble();
            checkIdleTransition(fixture);
            checkUpgradePaths(fixture);
        }
        showRealMachines(context);
    }

    private static void showRealMachines(ClientGameTestContext context) {
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            EggPrinterScene scene = new EggPrinterScene(context, world);
            try (Restore _ = scene.studio(REAL_WINDOW)) {
                MachineIdlePictures machines = new MachineIdlePictures(scene);
                machines.compareWithPlainRun(machines.take("f114_p2"));
                machines.takePairs("f114_idle");
            }
        }
    }

    private static void checkIdleTransition(Fixture fixture) {
        fixture.command("projectnublar machine turbo on");
        try {
            fixture.change(machine -> {
                machine.setItem(TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE));
                machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
            });
            fixture.context.waitFor(client ->
                    client.level.getBlockEntity(Fixture.MASTER)
                                    instanceof TestMachineBlockEntity machine
                            && machine.isActive());
            fixture.world.getServer().waitFor(server ->
                    server.overworld().getBlockEntity(Fixture.MASTER)
                                    instanceof TestMachineBlockEntity machine
                            && machine.getItem(TestMachine.SLOT_OUTPUT).is(Items.STONE), 40);
            fixture.view(4.5, -60, -3.5, 1.0);
            fixture.context.waitFor(client -> {
                return client.level.getBlockEntity(Fixture.MASTER)
                                instanceof TestMachineBlockEntity machine
                        && !machine.isActive()
                        && machine.getBlockState().getValue(MachineBlock.ANIMATED)
                        && machine.progressFraction(0, client.level.getGameTime(), 0F) == 0F;
            }, 30);
            fixture.capture("f110_p09_animated_at_rest");
            fixture.context.waitFor(client ->
                    client.level.getBlockEntity(Fixture.MASTER)
                                    instanceof TestMachineBlockEntity machine
                            && !machine.getBlockState().getValue(MachineBlock.ANIMATED), 100);
            fixture.requireParts(3, true);
            fixture.view(4.5, -60, -3.5, 1.0);
            fixture.context.runOnClient(MachineIdleLookClientGameTest::checkStaticModel);
            fixture.capture("f110_p09_static");
        } finally {
            fixture.command("projectnublar machine turbo off");
        }
    }

    private static void checkStaticModel(Minecraft client) {
        var state = client.level.getBlockState(Fixture.MASTER);
        var models = client.getModelManager().getBlockStateModelSet();
        var model = models.get(state);
        require(!state.getValue(MachineBlock.ANIMATED) && model != models.missingModel(),
                "The idle state has no baked block model");
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(RandomSource.create(0), parts);
        long frontFaces = 0;
        for (BlockStateModelPart part : parts) {
            frontFaces += part.getQuads(Direction.NORTH).size();
            frontFaces += part.getQuads(null).stream()
                    .filter(quad -> quad.direction() == Direction.NORTH).count();
        }
        require(frontFaces == 2, "The idle model needs a front face for each cube");
    }

    private static void checkUpgradePaths(Fixture fixture) {
        fixture.open(Fixture.MASTER);
        fixture.hold(new ItemStack(ItemInit.GOLD_COMPUTER_CHIP.get()));
        swapChipWithSelectedHotbarSlot(fixture);
        fixture.context.waitFor(client ->
                client.level.getBlockEntity(Fixture.MASTER)
                                instanceof TestMachineBlockEntity machine
                        && machine.shownChipTier() == 2);
        checkChip(fixture, "f110_p09_slot_upgrade");

        swapChipWithSelectedHotbarSlot(fixture);
        fixture.context.waitFor(client ->
                client.level.getBlockEntity(Fixture.MASTER)
                                instanceof TestMachineBlockEntity machine
                        && machine.shownChipTier() == 0);
        fixture.closeScreen();
        fixture.context.runOnClient(client -> require(client.player.getMainHandItem()
                .is(ItemInit.GOLD_COMPUTER_CHIP.get()),
                "Slot removal did not return the gold chip"));
        fixture.click(Fixture.MASTER.above(), Direction.NORTH);
        fixture.context.waitFor(client ->
                client.level.getBlockEntity(Fixture.MASTER)
                                instanceof TestMachineBlockEntity machine
                        && machine.shownChipTier() == 2);
        fixture.context.runOnClient(client -> require(client.gui.screen() == null,
                "Right-click installation unexpectedly opened the menu"));
        fixture.hold(ItemStack.EMPTY);
        fixture.open(Fixture.MASTER);
        checkChip(fixture, "f110_p09_use_upgrade");
    }

    private static void swapChipWithSelectedHotbarSlot(Fixture fixture) {
        fixture.context.runOnClient(client -> client.gameMode.handleContainerInput(
                Fixture.screen(client).getMenu().containerId, TestMachine.SLOT_CHIP,
                client.player.getInventory().getSelectedSlot(), ContainerInput.SWAP,
                client.player));
        fixture.sync();
    }

    private static void checkChip(Fixture fixture, String screenshot) {
        fixture.change(machine -> require(machine.shownChipTier() == 2
                        && machine.getItem(TestMachine.SLOT_CHIP)
                                .is(ItemInit.GOLD_COMPUTER_CHIP.get()),
                "The installed chip or its tier differs on the server"));
        fixture.context.waitFor(client -> {
            if (!(client.gui.screen() instanceof TestMachineScreen screen)) {
                return false;
            }
            var stack = screen.getMenu().getSlot(TestMachine.SLOT_CHIP).getItem();
            return stack.is(ItemInit.GOLD_COMPUTER_CHIP.get()) && stack.getCount() == 1;
        });
        fixture.capture(screenshot);
    }
}
