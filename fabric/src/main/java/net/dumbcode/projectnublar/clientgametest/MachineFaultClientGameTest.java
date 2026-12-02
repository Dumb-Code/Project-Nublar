package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * P4. Power loss and restart of a running machine.
 * <p>
 * {@code f110_p04_loss_05}: the initial large smoke puff lingering just above the top cube.
 * {@code f110_p04_loss_25}: the same machine, with smoke from the later puffs.
 * {@code f110_p04_restart}: the resumed machine with one new puff. The test fixture uses the
 * same iron texture in the fault and running states.
 */
public final class MachineFaultClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = Fixture.createWorld(context)) {
            Fixture fixture = new Fixture(context, world);
            fixture.assemble();
            fixture.change(machine -> {
                machine.setItem(TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE));
                machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
            });
            context.waitFor(client -> Fixture.machine(client.level, Fixture.MASTER).isActive());
            fixture.change(machine -> {
                require(machine.puffs() == 0, "A working machine had already sent fault smoke");
                machine.getEnergyStorage().setEnergy(0);
            });
            world.getServer().waitFor(server ->
                    Fixture.machine(server.overworld(), Fixture.MASTER).isDark());
            long lostAt = world.getServer().computeOnServer(server ->
                    server.overworld().getGameTime());
            waitForFaultAge(fixture, lostAt, 5);
            checkLoss(fixture, 1, "f110_p04_loss_05");
            waitForFaultAge(fixture, lostAt, 25);
            checkLoss(fixture, 3, "f110_p04_loss_25");
            waitForFaultAge(fixture, lostAt, MachineBlockEntity.ACTIVE_LOOK_TICKS + 10);
            context.runOnClient(client -> {
                var machine = Fixture.machine(client.level, Fixture.MASTER);
                require(machine.isDark() && machine.getBlockState().getValue(MachineBlock.ANIMATED),
                        "The unpowered machine lost its dark animated appearance");
            });
            fixture.change(machine -> require(machine.puffs() == 3,
                    "The prolonged power fault should still have exactly three puffs"));
            restart(fixture);
        }
    }

    private static void waitForFaultAge(Fixture fixture, long lostAt, int age) {
        fixture.world.getServer().waitFor(server ->
                server.overworld().getGameTime() >= lostAt + age);
    }

    private static void checkLoss(Fixture fixture, int expectedPuffs, String screenshot) {
        fixture.change(machine -> require(machine.puffs() == expectedPuffs,
                "Expected " + expectedPuffs + " fault puffs, found " + machine.puffs()));
        fixture.context.runOnClient(client -> {
            var machine = Fixture.machine(client.level, Fixture.MASTER);
            require(machine.isDark() && !machine.isActive() && !machine.isPowered()
                            && machine.getBlockState().getValue(MachineBlock.ANIMATED),
                    "The power fault did not reach the client renderer");
        });
        fixture.capture(screenshot);
    }

    private static void restart(Fixture fixture) {
        fixture.change(machine ->
                machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE));
        fixture.context.waitFor(client -> {
            var machine = Fixture.machine(client.level, Fixture.MASTER);
            return machine.isActive() && machine.isPowered() && !machine.isDark();
        });
        fixture.change(machine -> require(machine.puffs() == 4,
                "Restart must send exactly one additional puff"));
        fixture.capture("f110_p04_restart");
        fixture.context.waitTicks(12);
        fixture.change(machine -> require(machine.puffs() == 4,
                "Restart smoke repeated while the machine was powered"));
    }
}
