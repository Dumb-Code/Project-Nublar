package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.partStack;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.client.TestMachineScreen;
import net.dumbcode.projectnublar.machine.MachineTurbo;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * P11. The kit, placement, rig, turbo and one completed job. The kit gives the parts of the lab's
 * machines, and a base from it places its machine. It has no part of the test machine (F1.14 P13),
 * so the scene brings those two parts itself.
 * <p>
 * {@code f110_p11_first_stone}: the Test Machine screen with one stone in the output slot and
 * remaining cobblestone in the input slot.
 */
public final class MachineTesterToolsClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = Fixture.createWorld(context)) {
            Fixture fixture = new Fixture(context, world);
            fixture.command("execute as @p at @s run projectnublar machine kit");
            requireNoTestParts(fixture);
            placeKitBase(fixture);
            fixture.placeBase(partStack(TestMachine.BASE));
            fixture.requireParts(1, false);
            fixture.placeTop(partStack(TestMachine.TOP));
            fixture.requireParts(3, true);
            fixture.hold(ItemStack.EMPTY);
            fixture.open(Fixture.MASTER);
            fixture.command("projectnublar machine turbo on");
            try {
                rigAndFinish(fixture);
            } finally {
                fixture.command("projectnublar machine turbo off");
            }
        }
    }

    private static void requireNoTestParts(Fixture fixture) {
        fixture.world.getServer().runOnServer(server -> {
            var inventory = fixture.world.getConnection().getServerPlayer().getInventory();
            for (int part : new int[] {TestMachine.BASE, TestMachine.TOP}) {
                Item item = partStack(part).getItem();
                require(inventory.countItem(item) == 0, "The kit gave a part for tests: " + item);
            }
        });
    }

    /** Places the kit's Sequencer Base on the floor, then takes the machine away again. */
    private static void placeKitBase(Fixture fixture) {
        selectKitPart(fixture, BlockInit.SEQUENCER.partItems().getFirst().get());
        fixture.click(Fixture.MASTER.below(), Direction.UP);
        Fixture.waitForMachine(
                fixture.context, Fixture.MASTER, BlockInit.SEQUENCER.block().get(), 1);
        fixture.world.getServer().runOnServer(server ->
                server.overworld().destroyBlock(Fixture.MASTER, false));
        fixture.context.waitFor(client -> BlockPos.betweenClosedStream(
                Fixture.MASTER, Fixture.MASTER.offset(-1, 1, 1))
                .allMatch(pos -> client.level.getBlockState(pos).isAir()));
    }

    /**
     * Selects the kit's one {@code part} in the hotbar. The kit gives the parts of every framework
     * machine in registration order, so a part can land past the hotbar; such a part is swapped
     * into the selected hotbar slot, as a player's number-key swap in the inventory screen does.
     */
    private static void selectKitPart(Fixture fixture, Item part) {
        int slot = fixture.world.getServer().computeOnServer(server -> {
            var inventory = fixture.world.getConnection().getServerPlayer().getInventory();
            require(inventory.countItem(part) == 1, "The kit did not give exactly one " + part);
            for (int index = 0; index < Inventory.INVENTORY_SIZE; index++) {
                ItemStack stack = inventory.getItem(index);
                if (!stack.is(part)) {
                    continue;
                }
                if (Inventory.isHotbarSlot(index)) {
                    return index;
                }
                int hotbar = inventory.getSelectedSlot();
                inventory.setItem(index, inventory.getItem(hotbar));
                inventory.setItem(hotbar, stack);
                return hotbar;
            }
            throw new IllegalStateException("The kit part was not in the inventory: " + part);
        });
        fixture.context.runOnClient(client -> client.player.getInventory().setSelectedSlot(slot));
        fixture.context.waitFor(client -> client.player.getMainHandItem().is(part));
    }

    private static void rigAndFinish(Fixture fixture) {
        long beforeRig = fixture.world.getServer().computeOnServer(server -> {
            require(MachineTurbo.isOn(), "The turbo command did not enable turbo");
            var machine = Fixture.machine(server.overworld(), Fixture.MASTER);
            require(machine.getItem(TestMachine.SLOT_INPUT).isEmpty()
                            && machine.getItem(TestMachine.SLOT_OUTPUT).isEmpty(),
                    "The machine already had work before running rig");
            return server.overworld().getGameTime();
        });
        fixture.command("execute at @p run projectnublar machine rig " + TestMachine.NAME);
        fixture.change(machine -> {
            ItemStack input = machine.getItem(TestMachine.SLOT_INPUT);
            require(input.is(Items.COBBLESTONE) && input.getCount() == TestMachine.RIG_COBBLESTONE
                            && machine.getEnergyStorage().getEnergy() > 0,
                    "Rig did not fill the input and supply power");
        });
        fixture.world.getServer().waitFor(server ->
                server.overworld().getBlockEntity(Fixture.MASTER)
                                instanceof TestMachineBlockEntity machine
                        && machine.getItem(TestMachine.SLOT_OUTPUT).is(Items.STONE), 40);
        fixture.world.getServer().runOnServer(server -> {
            var machine = Fixture.machine(server.overworld(), Fixture.MASTER);
            require(server.overworld().getGameTime() - beforeRig <= 40
                            && machine.getItem(TestMachine.SLOT_OUTPUT).getCount() == 1
                            && machine.getItem(TestMachine.SLOT_INPUT).getCount()
                                    == TestMachine.RIG_COBBLESTONE - 1,
                    "Turbo did not make the first stone within 40 ticks");
            machine.getEnergyStorage().setEnergy(0);
        });
        fixture.context.waitFor(client -> {
            if (!(client.gui.screen() instanceof TestMachineScreen screen)) {
                return false;
            }
            ItemStack output = screen.getMenu().getSlot(TestMachine.SLOT_OUTPUT)
                    .getItem();
            return output.is(Items.STONE) && output.getCount() == 1;
        });
        fixture.capture("f110_p11_first_stone");
    }
}
