package net.dumbcode.projectnublar.gametest.machine;

import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertStack;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.ironChip;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.minecraft.world.inventory.AbstractContainerMenu.SLOT_CLICKED_OUTSIDE;
import static net.minecraft.world.inventory.AbstractContainerMenu.getQuickcraftMask;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/** Checks both ends of real menu clicks, including items that fall on the ground. */
public final class MachineClickGameTests {
    private static final BlockPos MASTER = new BlockPos(5, 1, 5);
    private static final int MIDDLE_BUTTON = 2;

    private MachineClickGameTests() {
        throw new AssertionError("No instances");
    }

    /** Checks the chip slot and the inventory after a shift-click. */
    public static void aGoldChipReplacesAnIronChipInASequencerAndTheIronChipIsInTheInventory(
            GameTestHelper helper) {
        var screen = sequencer(helper);
        screen.inventory().setItem(0, new ItemStack(goldChip()));
        screen.clickChip();
        assertStack(
                helper,
                screen.machine().getItem(SequencerMachine.SLOT_CHIP),
                goldChip(),
                1,
                "installed chip");
        helper.assertValueEqual(screen.inventory().countItem(ironChip()), 1, "returned iron");
        helper.assertValueEqual(screen.inventory().countItem(goldChip()), 0, "gold left");
        helper.succeed();
    }

    /** Checks that the old chip takes the only place that the click frees. */
    public static void theSameWithAFullInventory(GameTestHelper helper) {
        var screen = sequencer(helper);
        screen.fillInventory();
        screen.inventory().setItem(0, new ItemStack(goldChip()));
        screen.clickChip();
        assertStack(
                helper,
                screen.machine().getItem(SequencerMachine.SLOT_CHIP),
                goldChip(),
                1,
                "installed chip");
        assertStack(helper, screen.inventory().getItem(0), ironChip(), 1, "first hotbar slot");
        helper.succeed();
    }

    /** Checks that two chips cannot free the place that the old chip needs. */
    public static void aGoldChipFromAStackOf2InAFullInventoryMovesNothing(GameTestHelper helper) {
        var screen = sequencer(helper);
        screen.fillInventory();
        screen.expectNoSwap(new ItemStack(goldChip(), 2));
        helper.succeed();
    }

    /** Checks that a different name on a chip of the same item cannot cause a swap. */
    public static void anEqualChipDoesNothing(GameTestHelper helper) {
        var screen = sequencer(helper);
        screen.expectNoSwap(named(ironChip(), 1));
        helper.succeed();
    }

    /** Counts placements with the framework fixture while a second gold chip stays in hand. */
    public static void oneClickSwapsOnce(GameTestHelper helper) {
        var machine = MachineFrameworkGameTests.assemble(helper, MASTER);
        machine.setItem(TestMachine.SLOT_CHIP, new ItemStack(ironChip()));
        var screen = open(helper, makeMenuPlayer(helper, MASTER), machine);
        int sounds = machine.placeSounds();
        screen.inventory().setItem(0, new ItemStack(goldChip(), 2));
        screen.clickChip();
        assertStack(helper, machine.getItem(TestMachine.SLOT_CHIP), goldChip(), 1, "chip slot");
        assertStack(helper, screen.inventory().getItem(0), goldChip(), 1, "gold left");
        helper.assertValueEqual(screen.inventory().countItem(ironChip()), 1, "returned iron");
        helper.assertValueEqual(machine.placeSounds() - sounds, 1, "chip placements");
        helper.succeed();
    }

    private static Screen sequencer(GameTestHelper helper) {
        var machine = SequencerGameTests.placeAssembled(helper, MASTER);
        machine.setItem(SequencerMachine.SLOT_CHIP, new ItemStack(ironChip()));
        return open(helper, makeMenuPlayer(helper, MASTER), machine);
    }

    private static Item goldChip() {
        return ItemInit.GOLD_COMPUTER_CHIP.get();
    }

    private static ItemStack named(Item item, int count) {
        ItemStack stack = new ItemStack(item, count);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Spare"));
        return stack;
    }

    /** Checks each survival click with an empty cursor and with items on the cursor. */
    public static void forEveryMachineScreenEveryKindOfClickOnEverySlotKeepsEveryItem(
            GameTestHelper helper) {
        var processor = ProcessorFixtures.place(helper, MASTER);
        var sequencer = SequencerGameTests.placeAssembled(helper, MASTER.east(6));
        var printer = EggPrinterFixtures.place(helper, MASTER.south(6));
        var incubator = IncubatorFixtures.place(helper, MASTER.east(6).south(6));

        processor.setItem(ProcessorBlockEntity.SLOT_WATER, new ItemStack(Items.WATER_BUCKET));
        for (int i = 0; i < ProcessorBlockEntity.OUTPUT_SLOT_COUNT; i++) {
            processor.setItem(
                    ProcessorBlockEntity.OUTPUT_SLOT_START + i, SequencerMachine.rigSample());
        }
        sequencer.setItem(
                SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT,
                new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
        sequencer.setItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT, EggPrinterFixtures.syringe());
        printer.setItem(EggPrinterMachine.SLOT_EGG_OUTPUT, IncubatorFixtures.rexEgg());
        printer.setItem(
                EggPrinterMachine.SLOT_SYRINGE_OUTPUT, new ItemStack(ItemInit.SYRINGE.get()));
        IncubatorFixtures.fillBed(helper, incubator);
        for (MachineBlockEntity machine : List.of(processor, sequencer, printer, incubator)) {
            var definition = machine.definition();
            definition.rig().accept(machine);
            for (int i = 0; i < definition.upgrades().size(); i++) {
                machine.setItem(
                        definition.upgrades().get(i).slot(),
                        new ItemStack(definition.bestUpgrades().get(i).get()));
            }
            BlockPos near = machine.getBlockPos().subtract(helper.absolutePos(BlockPos.ZERO));
            open(helper, makeMenuPlayer(helper, near), machine).checkAllClicks();
        }
        helper.succeed();
    }

    /** Checks that a creative clone adds one full copy to the cursor and leaves the source. */
    public static void aCreativeCloneAddsExactlyTheClonedStack(GameTestHelper helper) {
        var player = (ServerPlayer) helper.makeMockServerPlayer(GameType.CREATIVE);
        new MachineFrameworkGameTests.RecordingPacketListener(
                helper.getLevel().getServer(), player);
        MachineFrameworkGameTests.standAt(helper, player, MASTER, 2);
        var machine = SequencerGameTests.placeAssembled(helper, MASTER);
        ItemStack chip = named(ironChip(), 1);
        machine.setItem(SequencerMachine.SLOT_CHIP, chip.copy());
        var screen = open(helper, player, machine);
        var expected = screen.counts();
        ItemStack clone = chip.copyWithCount(64);
        count(expected, clone);
        screen.menu.clicked(
                SequencerMachine.SLOT_CHIP, MIDDLE_BUTTON, ContainerInput.CLONE, player);
        helper.assertTrue(
                ItemStack.matches(chip, machine.getItem(SequencerMachine.SLOT_CHIP)),
                "clone changed the source");
        helper.assertTrue(ItemStack.matches(clone, screen.menu.getCarried()), "wrong clone");
        helper.assertValueEqual(screen.counts(), expected, "items after clone");
        helper.succeed();
    }

    private static Screen open(
            GameTestHelper helper, ServerPlayer player, MachineBlockEntity machine) {
        MachineMenu.open(player, machine);
        helper.assertTrue(
                player.containerMenu instanceof MachineMenu menu
                        && menu.machine() == machine
                        && menu.stillValid(player),
                "machine did not open");
        return new Screen(helper, player, (MachineMenu) player.containerMenu);
    }

    private record Screen(GameTestHelper helper, ServerPlayer player, MachineMenu menu) {
        private MachineBlockEntity machine() {
            return menu.machine();
        }

        private Inventory inventory() {
            return player.getInventory();
        }

        private void fillInventory() {
            for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
                inventory().setItem(i, new ItemStack(Items.STONE, 64));
            }
        }

        private void clickChip() {
            var before = counts();
            menu.clicked(playerSlot(0), 0, ContainerInput.QUICK_MOVE, player);
            helper.assertValueEqual(counts(), before, "items after the shift-click");
        }

        private void expectNoSwap(ItemStack incoming) {
            inventory().setItem(0, incoming);
            var before = contents(inventory());
            var installed = contents(machine());
            clickChip();
            helper.assertTrue(ItemStack.listMatches(contents(inventory()), before), "items moved");
            helper.assertTrue(
                    ItemStack.listMatches(contents(machine()), installed), "chip changed");
        }

        private int playerSlot(int index) {
            return menu.findSlot(inventory(), index).orElseThrow();
        }

        private void checkAllClicks() {
            for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
                inventory().setItem(i, new ItemStack(Items.STICK, 3));
            }
            inventory().setItem(0, new ItemStack(goldChip(), 2));
            inventory().setItem(1, named(Items.STICK, 2));
            inventory().setItem(2, new ItemStack(ItemInit.GOLD_FILTER.get()));
            inventory().setItem(3, new ItemStack(ItemInit.SSD.get()));
            inventory().setItem(4, new ItemStack(ItemInit.WARM_BULB.get()));
            inventory().setItem(36, new ItemStack(Items.IRON_BOOTS));
            inventory().setItem(37, new ItemStack(Items.IRON_LEGGINGS));
            inventory().setItem(38, new ItemStack(Items.IRON_CHESTPLATE));
            inventory().setItem(39, new ItemStack(Items.IRON_HELMET));
            inventory().setItem(Inventory.SLOT_OFFHAND, new ItemStack(Items.DIAMOND));
            var installed = contents(machine());
            var items = contents(inventory());
            for (Slot slot : menu.slots) {
                helper.assertTrue(slot.hasItem(), "no test stack in slot " + slot.index);
                for (ContainerInput input : ContainerInput.values()) {
                    for (int button : buttons(input)) {
                        for (boolean held : List.of(false, true)) {
                            checkClick(slot, input, button, held);
                            restore(machine(), installed);
                            restore(inventory(), items);
                        }
                    }
                }
            }
        }

        private void checkClick(Slot slot, ContainerInput input, int button, boolean held) {
            ItemStack cursor = new ItemStack(Items.STICK, 4);
            int other = playerSlot(slot.index == playerSlot(9) ? 10 : 9);
            if (input == ContainerInput.QUICK_CRAFT) {
                cursor =
                        slot.getItem().copyWithCount(Math.min(4, slot.getItem().getMaxStackSize()));
                menu.getSlot(other).set(ItemStack.EMPTY);
                slot.set(ItemStack.EMPTY);
            } else if (input == ContainerInput.PICKUP_ALL) {
                slot.set(ItemStack.EMPTY);
            }
            menu.setCarried(held ? cursor : ItemStack.EMPTY);
            var drops = helper.getEntities(EntityTypes.ITEM);
            var before = counts();
            boolean throwItem = input == ContainerInput.THROW && !held && slot.mayPickup(player);
            ItemStack original = slot.getItem().copy();
            if (input == ContainerInput.QUICK_CRAFT) {
                drag(slot.index, other, button);
            } else {
                menu.clicked(slot.index, button, input, player);
            }
            String action =
                    machine().definition().name()
                            + " slot "
                            + slot.index
                            + " "
                            + input
                            + " button "
                            + button
                            + " held "
                            + held;
            helper.assertValueEqual(counts(), before, action);
            if (input == ContainerInput.QUICK_MOVE
                    && slot.container == inventory()
                    && (original.is(ItemInit.GOLD_FILTER.get())
                            || original.is(ItemInit.SSD.get()))) {
                helper.assertTrue(ItemStack.matches(original, slot.getItem()), action + " swapped");
            }
            var ground = helper.getEntities(EntityTypes.ITEM);
            if (throwItem) {
                helper.assertValueEqual(ground.size(), drops.size() + 1, action + " drops");
            }
            for (ItemEntity drop : ground) {
                if (!drops.contains(drop)) {
                    drop.discard();
                }
            }
        }

        private void drag(int first, int second, int button) {
            ContainerInput input = ContainerInput.QUICK_CRAFT;
            menu.clicked(SLOT_CLICKED_OUTSIDE, getQuickcraftMask(0, button), input, player);
            menu.clicked(first, getQuickcraftMask(1, button), input, player);
            menu.clicked(second, getQuickcraftMask(1, button), input, player);
            menu.clicked(SLOT_CLICKED_OUTSIDE, getQuickcraftMask(2, button), input, player);
        }

        private Map<Kind, Integer> counts() {
            // The Sequencer shows each machine slot twice. Count the containers only once.
            Map<Kind, Integer> result = new HashMap<>();
            for (Container container : List.of(machine(), inventory())) {
                for (int i = 0; i < container.getContainerSize(); i++) {
                    count(result, container.getItem(i));
                }
            }
            count(result, menu.getCarried());
            for (ItemEntity drop : helper.getEntities(EntityTypes.ITEM)) {
                count(result, drop.getItem());
            }
            return result;
        }
    }

    private static List<Integer> buttons(ContainerInput input) {
        return switch (input) {
            case PICKUP, QUICK_MOVE, THROW, QUICK_CRAFT, PICKUP_ALL -> List.of(0, 1);
            case SWAP -> List.of(0, 1, 2, 3, 4, 5, 6, 7, 8, Inventory.SLOT_OFFHAND);
            case CLONE -> List.of(MIDDLE_BUTTON);
        };
    }

    static List<ItemStack> contents(Container container) {
        return IntStream.range(0, container.getContainerSize())
                .mapToObj(i -> container.getItem(i).copy())
                .toList();
    }

    private static void restore(Container container, List<ItemStack> items) {
        for (int i = 0; i < items.size(); i++) {
            if (!ItemStack.matches(container.getItem(i), items.get(i))) {
                container.setItem(i, items.get(i).copy());
            }
        }
    }

    private record Kind(Item item, DataComponentPatch components) {}

    private static void count(Map<Kind, Integer> counts, ItemStack stack) {
        if (!stack.isEmpty()) {
            counts.merge(
                    new Kind(stack.getItem(), stack.getComponentsPatch()),
                    stack.getCount(),
                    Integer::sum);
        }
    }
}
