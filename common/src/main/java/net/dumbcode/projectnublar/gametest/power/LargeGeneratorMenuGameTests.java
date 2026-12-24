package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.power.LargeGeneratorFixtures.place;

import io.netty.buffer.Unpooled;
import net.dumbcode.projectnublar.block.entity.GeneratorSounds;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.RecordingPacketListener;
import net.dumbcode.projectnublar.menutypes.LargeGeneratorMenu;
import net.dumbcode.projectnublar.power.rule.BreakerRule.State;
import net.dumbcode.projectnublar.registry.MenuTypeInit;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** The Large Generator's menu, its packets and the sounds heard at the middle of the machine. */
public final class LargeGeneratorMenuGameTests {
    private LargeGeneratorMenuGameTests() {
        throw new AssertionError();
    }

    /** Uses the panel one cell beside the handle, then checks reach from both ends. */
    public static void largeGeneratorOpensItsOwnMenuBesideThePump(GameTestHelper helper) {
        var machine = place(helper);
        var menu = open(machine);
        machine.assertState(State.OFF);
        helper.assertValueEqual(menu.value(LargeGeneratorMenu.STARTING), 0, "pump moved");

        var player = machine.player();
        Vec3 centre = centre(machine);
        player.setPos(centre.add(0, -1, -7.8));
        helper.assertTrue(menu.stillValid(player), "out of reach at the far end");
        player.setPos(centre.add(0, -1, 8.2));
        helper.assertFalse(menu.stillValid(player), "in reach beyond the near end");
        helper.assertFalse(menu.clickMenuButton(player, 0), "distant click accepted");
        machine.assertState(State.OFF);
        player.setPos(centre.add(0, -1, 3));
        machine.reload();
        helper.assertFalse(menu.stillValid(player), "menu retained the replaced core");
        helper.succeed();
    }

    /** Keeps the registered test name and checks all 14 values on both sides. */
    public static void largeGeneratorMenuHas26DataSlotsOnBothSides(GameTestHelper helper) {
        var machine = place(helper);
        helper.assertValueEqual(LargeGeneratorMenu.VALUE_COUNT, 14, "whole values");
        assertLayout(machine, open(machine));

        // Let vanilla send the initial data for the registered client factory as well.
        var type = MenuTypeInit.LARGE_GENERATOR_MENU.get();
        machine.player()
                .openMenu(
                        new SimpleMenuProvider(
                                (id, inventory, player) -> type.create(id, inventory),
                                Component.literal("Large Generator")));
        assertLayout(machine, currentMenu(machine));
        helper.succeed();
    }

    private static void assertLayout(LargeGeneratorFixtures machine, LargeGeneratorMenu menu) {
        var helper = machine.helper();
        var listener = (RecordingPacketListener) machine.player().connection;
        int count = 0;
        for (var packet : listener.sent()) {
            if (packet instanceof ClientboundContainerSetDataPacket data
                    && data.getContainerId() == menu.containerId) {
                helper.assertValueEqual(data.getId(), count, "data slot");
                count++;
            }
        }
        helper.assertValueEqual(count, 28, "data slots");
        helper.assertValueEqual(menu.slots.size(), 40, "fuel and player slots");
        for (int i = 0; i < 4; i++) {
            helper.assertValueEqual(menu.getSlot(i).x, i % 2 == 0 ? 8 : 26, "fuel x " + i);
            helper.assertValueEqual(menu.getSlot(i).y, i < 2 ? 21 : 39, "fuel y " + i);
        }
        helper.assertValueEqual(menu.getSlot(4).y, 100, "inventory y");
        helper.assertValueEqual(menu.getSlot(31).y, 158, "hotbar y");
    }

    /** The switch packet starts one stroke, ignores a second click and later stops the engine. */
    public static void largeGeneratorMenuButtonPumps(GameTestHelper helper) {
        var machine = place(helper);
        machine.fuel(1);
        var menu = open(machine);
        pressSwitch(machine, menu);
        machine.assertState(State.STARTING);
        helper.assertValueEqual(clientCopy(machine, menu).value(11), 1, "starting");
        helper.assertValueEqual(menu.value(LargeGeneratorMenu.SWITCHED_ON), 0, "early switch");
        pressSwitch(machine, menu);
        machine.assertState(State.STARTING);
        helper.startSequence()
                .thenExecuteAfter(63, () -> checkRunningSwitch(machine, menu))
                .thenSucceed();
    }

    private static void pressSwitch(LargeGeneratorFixtures machine, LargeGeneratorMenu menu) {
        machine.player()
                .connection
                .handleContainerButtonClick(
                        new ServerboundContainerButtonClickPacket(menu.containerId, 0));
    }

    private static void checkRunningSwitch(
            LargeGeneratorFixtures machine, LargeGeneratorMenu menu) {
        machine.assertState(State.ON);
        machine.core().setRiding(true);
        var client = clientCopy(machine, menu);
        var helper = machine.helper();
        helper.assertValueEqual(client.value(11), 0, "start complete");
        helper.assertValueEqual(client.value(10), 1, "overload");
        helper.assertValueEqual(client.fuelTicks(helper.getLevel().fuelValues()), 3199L, "burn");
        pressSwitch(machine, menu);
        machine.assertState(State.OFF);
        helper.assertValueEqual(menu.value(LargeGeneratorMenu.OVERLOADED), 0, "ride");
    }

    /** Shift-clicks into all four fuel slots and back, keeping stone in the player inventory. */
    public static void largeGeneratorMenuMovesFuelWithShiftClickAndRefusesStone(
            GameTestHelper helper) {
        var machine = place(helper);
        var menu = open(machine);
        var player = machine.player();
        var inventory = player.getInventory();
        for (int slot = 0; slot < 4; slot++) {
            inventory.setItem(9, new ItemStack(Items.COAL, 64));
            menu.clicked(4, 0, ContainerInput.QUICK_MOVE, player);
            helper.assertTrue(inventory.getItem(9).isEmpty(), "coal left in inventory");
            helper.assertValueEqual(machine.core().getItem(slot).getCount(), 64, "coal " + slot);
        }

        menu.clicked(3, 0, ContainerInput.QUICK_MOVE, player);
        helper.assertTrue(machine.core().getItem(3).isEmpty(), "fourth slot still full");
        helper.assertValueEqual(inventory.countItem(Items.COAL), 64, "coal returned");
        var stone = new ItemStack(Items.STONE);
        for (int slot = 0; slot < 4; slot++) {
            helper.assertFalse(menu.getSlot(slot).mayPlace(stone), "stone in slot " + slot);
        }
        inventory.setItem(9, stone);
        menu.clicked(4, 0, ContainerInput.QUICK_MOVE, player);
        helper.assertValueEqual(inventory.countItem(Items.STONE), 1, "stone retained");
        helper.assertValueEqual(machine.core().countItem(Items.STONE), 0, "stone in fuel");
        helper.succeed();
    }

    /** Reassembles both halves of each energy value after the packet codec. */
    public static void largeGeneratorMenuShowsValuesAbove65535(GameTestHelper helper) {
        var machine = place(helper);
        machine.fill();
        var menu = open(machine);
        helper.assertValueEqual(menu.value(LargeGeneratorMenu.STORED_ENERGY), 80_000, "server FE");
        var client = clientCopy(machine, menu);
        helper.assertValueEqual(
                client.value(LargeGeneratorMenu.STORED_ENERGY), 80_000, "client FE");
        helper.assertValueEqual(client.value(LargeGeneratorMenu.CAPACITY), 80_000, "capacity");
        helper.succeed();
    }

    /** A network trip holds an off buffer without tripping its breaker. */
    public static void largeGeneratorMenuShowsTheHold(GameTestHelper helper) {
        var machine = place(helper);
        machine.fill();
        var menu = open(machine);
        machine.core().setTripped(true);
        machine.assertState(State.OFF);
        helper.assertValueEqual(menu.value(LargeGeneratorMenu.HELD), 1, "server hold");
        helper.assertValueEqual(clientCopy(machine, menu).value(12), 1, "client hold");
        machine.core().setTripped(false);
        helper.assertValueEqual(clientCopy(machine, menu).value(12), 0, "released hold");
        helper.succeed();
    }

    /** One cold coal lasts 3200 ticks. A different sent factor scales only the queued fuel. */
    public static void largeGeneratorMenuFuelTimeUsesTheServersFactor(GameTestHelper helper) {
        var machine = place(helper);
        machine.fuel(1);
        var menu = open(machine);
        machine.assertState(State.OFF);
        var client = clientCopy(machine, menu);
        var fuels = helper.getLevel().fuelValues();
        helper.assertValueEqual(client.value(LargeGeneratorMenu.BURN_TICKS_LEFT), 0, "lit item");
        helper.assertValueEqual(client.fuelMultiplier(), 2, "sent factor");
        helper.assertValueEqual(client.fuelTicks(fuels), 3200L, "one unlit coal");

        // Simulate a server with factor 3 and 123 ticks left on the already scaled lit item.
        client.setData(18, 3);
        client.setData(4, 123);
        client.getSlot(1).setByPlayer(new ItemStack(Items.COAL, 2));
        client.getSlot(2).setByPlayer(new ItemStack(Items.COAL, 3));
        client.getSlot(3).setByPlayer(new ItemStack(Items.STICK, 4));
        helper.assertValueEqual(client.fuelTicks(fuels), 30_123L, "lit item and four stacks");
        helper.succeed();
    }

    /** Checks both burning edges and the loop through a stop, restart and trip. */
    public static void largeGeneratorPlaysItsOwnSoundEventsAtItsCentre(GameTestHelper helper) {
        var machine = place(helper);
        machine.fuel(1);
        machine.click(State.STARTING);
        helper.startSequence()
                .thenExecuteAfter(62, () -> assertNoIgnition(machine))
                .thenExecuteAfter(1, () -> assertRunningSounds(machine))
                .thenExecute(() -> machine.click(State.OFF))
                .thenExecuteAfter(1, () -> assertStoppedSounds(machine))
                .thenExecuteAfter(14, () -> machine.click(State.STARTING))
                .thenExecuteAfter(63, () -> assertRunningSounds(machine))
                .thenExecute(() -> machine.core().setTripped(true))
                .thenExecuteAfter(1, () -> machine.assertState(State.TRIPPED))
                .thenExecute(() -> assertStoppedSounds(machine))
                .thenSucceed();
    }

    private static void assertNoIgnition(LargeGeneratorFixtures machine) {
        var helper = machine.helper();
        helper.assertTrue(GeneratorSounds.lastEdgeEvent(machine.core()) == null, "early ignition");
        helper.assertFalse(GeneratorSounds.isLoopOn(machine.core()), "early loop");
    }

    private static void assertRunningSounds(LargeGeneratorFixtures machine) {
        var helper = machine.helper();
        var core = machine.core();
        machine.assertState(State.ON);
        helper.assertValueEqual(
                GeneratorSounds.lastEdgeEvent(core),
                Identifier.parse("projectnublar:block.large_generator.ignite"),
                "ignition");
        helper.assertValueEqual(
                GeneratorSounds.lastEdgePos(core), centre(machine), "ignition point");
        helper.assertTrue(GeneratorSounds.isLoopOn(core), "no loop");
        helper.assertValueEqual(
                GeneratorSounds.runEvent(core),
                Identifier.parse("projectnublar:block.large_generator.run"),
                "loop");
        helper.assertValueEqual(GeneratorSounds.loopPos(core), centre(machine), "loop point");
    }

    private static void assertStoppedSounds(LargeGeneratorFixtures machine) {
        var helper = machine.helper();
        var core = machine.core();
        helper.assertValueEqual(
                GeneratorSounds.lastEdgeEvent(core),
                Identifier.parse("projectnublar:block.large_generator.fuel_out"),
                "stop");
        helper.assertValueEqual(GeneratorSounds.lastEdgePos(core), centre(machine), "stop point");
        helper.assertFalse(GeneratorSounds.isLoopOn(core), "loop still on");
    }

    // The north-facing fixture spans two cells east, four north and two up.
    private static Vec3 centre(LargeGeneratorFixtures machine) {
        return Vec3.atCenterOf(machine.core().getBlockPos()).add(0.5, 0.5, -1.5);
    }

    static LargeGeneratorMenu open(LargeGeneratorFixtures machine) {
        var panel = machine.core().getBlockPos().east().above();
        var result = machine.useAtWorldPosition(panel, Direction.EAST);
        machine.helper().assertTrue(result.consumesAction(), "panel use refused");
        return currentMenu(machine);
    }

    private static LargeGeneratorMenu currentMenu(LargeGeneratorFixtures machine) {
        if (!(machine.player().containerMenu instanceof LargeGeneratorMenu menu)) {
            throw machine.helper().assertionException(Component.literal("Wrong generator menu"));
        }
        machine.helper()
                .assertValueEqual(
                        menu.getType(), MenuTypeInit.LARGE_GENERATOR_MENU.get(), "menu type");
        return menu;
    }

    // Replay the opening inventory, slot changes and the signed data halves.
    static LargeGeneratorMenu clientCopy(
            LargeGeneratorFixtures machine, LargeGeneratorMenu menu) {
        menu.broadcastChanges();
        var player = machine.helper().makeMockPlayer(GameType.SURVIVAL);
        var type = MenuTypeInit.LARGE_GENERATOR_MENU.get();
        var client = type.create(menu.containerId, player.getInventory());
        var listener = (RecordingPacketListener) machine.player().connection;
        var wire = new FriendlyByteBuf(Unpooled.buffer());
        try {
            for (var packet : listener.sent()) {
                if (packet instanceof ClientboundContainerSetContentPacket contents
                        && contents.containerId() == menu.containerId) {
                    client.initializeContents(
                            contents.stateId(), contents.items(), contents.carriedItem());
                } else if (packet instanceof ClientboundContainerSetSlotPacket slot
                        && slot.getContainerId() == menu.containerId) {
                    client.setItem(slot.getSlot(), slot.getStateId(), slot.getItem());
                } else if (packet instanceof ClientboundContainerSetDataPacket data
                        && data.getContainerId() == menu.containerId) {
                    ClientboundContainerSetDataPacket.STREAM_CODEC.encode(wire, data);
                    var read = ClientboundContainerSetDataPacket.STREAM_CODEC.decode(wire);
                    client.setData(read.getId(), read.getValue());
                }
            }
        } finally {
            wire.release();
        }
        return client;
    }
}
