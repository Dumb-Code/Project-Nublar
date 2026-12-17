package net.dumbcode.projectnublar.gametest;

import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.item.SyringeItem;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

/**
 * The Egg Printer and the dinosaur-embryo syringe: one syringe makes one egg with the genome of the
 * syringe, and the printer takes no other syringe.
 */
public final class EggPrinterSyringeGameTests {
    private static final BlockPos PRINTER = new BlockPos(4, 1, 6);
    private static final BlockPos SECOND_ROW = new BlockPos(4, 1, 12);

    /** The step between two printers of one row: 2 blocks of a printer and a gap. */
    private static final int PRINTER_STEP = 6;

    private static final int INPUT = EggPrinterBlockEntity.SLOT_EMBRYO_INPUT;
    private static final int BONE_MEAL = EggPrinterBlockEntity.SLOT_BONEMEAL_INPUT;
    private static final int EGG = EggPrinterBlockEntity.SLOT_EGG_OUTPUT;
    private static final int SYRINGES = EggPrinterBlockEntity.SLOT_SYRINGE_OUTPUT;

    /** The bone meal in the slot: more than two prints use and the tank holds. */
    private static final int BONE_MEAL_COUNT = 64;

    /** The bone meal of a full tank. */
    private static final int FULL_TANK = 30;

    /** The ticks in which a printer with the dev chip fills its tank (30) and prints (10). */
    private static final int PRINT_TICKS = 60;

    /** The ticks in which a hopper would have moved an item: it tries on every tick. */
    private static final int REFUSE_TICKS = 20;

    /** The ticks in which a hopper moves two items: one item each 8 ticks. */
    private static final int MOVE_TICKS = 20;

    private static final int HOTBAR_FIRST = 0;

    private EggPrinterSyringeGameTests() {
        throw new AssertionError("No instances");
    }

    /** The egg has the edited genome of the syringe, and its incubation starts at 0. */
    public static void aSynthesisSyringeBecomesAnEggWithTheSameGenome(GameTestHelper helper) {
        DinoData genome =
                DefaultBase.cleanGenome(EntityInit.TYRANNOSAURUS_REX.get())
                        .withGenderChoice(GenderChoice.FEMALE, false);
        genome.setBasePercentage(75);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.COW, null), 25);
        genome.setGeneValue(GeneInit.SPEED.get(), 20);
        genome.setIncubationProgress(0.5);
        DinoData expected = genome.copy();
        expected.setIncubationProgress(0);
        EggPrinterBlockEntity printer = placeWithDevChip(helper);
        printer.setItem(INPUT, SyringeItem.dinoEmbryo(genome));

        helper.startSequence()
                .thenWaitUntil(() -> assertEggMade(helper, printer))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            printer.getItem(EGG).get(DataComponentInit.DINO_DATA.get()),
                            expected,
                            "genome of the egg");
                    assertEmptySyringes(helper, printer, 1);
                    helper.assertTrue(printer.getItem(INPUT).isEmpty(), "the syringe was not used");
                    helper.assertValueEqual(
                            printer.countItem(ItemInit.ARTIFICIAL_EGG.get()), 0, "artificial eggs");
                })
                .thenSucceed();
    }

    /** A click and a shift-click leave each other syringe with the player. */
    public static void theSyringeSlotRefusesABirdEmbryoAnEmptySyringeAndADnaSyringeByHand(
            GameTestHelper helper) {
        EggPrinterBlockEntity printer = place(helper, PRINTER);
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, PRINTER);
        var inventory = player.getInventory();
        AbstractContainerMenu menu = openMenu(helper, printer, player);
        int hotbar = menu.findSlot(inventory, HOTBAR_FIRST).orElseThrow();
        for (ItemStack refused : otherSyringes()) {
            menu.setCarried(refused.copy());
            menu.clicked(INPUT, 0, ContainerInput.PICKUP, player);
            assertSame(helper, menu.getCarried(), refused, "the cursor after a click");
            menu.setCarried(ItemStack.EMPTY);

            inventory.setItem(HOTBAR_FIRST, refused.copy());
            menu.clicked(hotbar, 0, ContainerInput.QUICK_MOVE, player);
            assertSame(helper, inventory.getItem(HOTBAR_FIRST), refused, "the hotbar");
            helper.assertTrue(printer.isEmpty(), "the printer took " + refused);
        }

        ItemStack taken = rexSyringe();
        menu.setCarried(taken.copy());
        menu.clicked(INPUT, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(menu.getCarried().isEmpty(), "the dinosaur embryo is on the cursor");
        assertSame(helper, printer.getItem(INPUT), taken, "the printer after a click");

        printer.setItem(INPUT, ItemStack.EMPTY);
        inventory.setItem(HOTBAR_FIRST, taken.copy());
        menu.clicked(hotbar, 0, ContainerInput.QUICK_MOVE, player);
        helper.assertTrue(
                inventory.getItem(HOTBAR_FIRST).isEmpty(), "the dinosaur embryo is in the hotbar");
        assertSame(helper, printer.getItem(INPUT), taken, "the printer after a shift-click");
        helper.succeed();
    }

    /**
     * The other syringes stay in the hopper, also for the bone meal slot and the two output slots.
     * A dinosaur-embryo syringe and a bone meal go in.
     */
    public static void aHopperPutsInOnlyADinoEmbryoSyringe(GameTestHelper helper) {
        EggPrinterBlockEntity printer = place(helper, PRINTER);
        HopperBlockEntity hopper =
                SequencingFixtures.placeHopper(helper, PRINTER.above(), Direction.DOWN);
        List<ItemStack> refused = otherSyringes();
        for (int slot = 0; slot < refused.size(); slot++) {
            hopper.setItem(slot, refused.get(slot).copy());
        }
        ItemStack taken = rexSyringe();
        for (int slot : new int[] {BONE_MEAL, EGG, SYRINGES}) {
            helper.assertFalse(
                    printer.canPlaceItem(slot, taken), "slot " + slot + " takes the syringe");
        }

        helper.startSequence()
                .thenExecuteAfter(
                        REFUSE_TICKS,
                        () -> {
                            assertInHopper(helper, hopper, refused);
                            helper.assertTrue(printer.isEmpty(), "the printer took a syringe");
                            assertBoneMealInTank(helper, printer, 0);
                            // The hopper is full: these two take the place of the broken genomes.
                            hopper.setItem(3, taken.copy());
                            hopper.setItem(4, new ItemStack(Items.BONE_MEAL));
                        })
                .thenExecuteAfter(
                        MOVE_TICKS,
                        () -> {
                            assertSame(helper, printer.getItem(INPUT), taken, "the printer");
                            helper.assertTrue(
                                    hopper.getItem(3).isEmpty(), "the syringe is in the hopper");
                            helper.assertTrue(
                                    hopper.getItem(4).isEmpty(), "the bone meal is in the hopper");
                            assertBoneMealInTank(helper, printer, 1);
                            assertInHopper(helper, hopper, refused.subList(0, 3));
                        })
                .thenSucceed();
    }

    /** Each print uses one syringe of the stack and gives one empty syringe back. */
    public static void aStackOfSyringesLosesOnePerEgg(GameTestHelper helper) {
        EggPrinterBlockEntity printer = placeWithDevChip(helper);
        printer.setItem(INPUT, rexSyringe().copyWithCount(3));

        helper.startSequence()
                .thenWaitUntil(() -> assertEggMade(helper, printer))
                .thenExecute(() -> {
                    assertSyringesLeft(helper, printer, 2);
                    assertEmptySyringes(helper, printer, 1);
                    printer.setItem(EGG, ItemStack.EMPTY);
                })
                .thenWaitUntil(() -> assertEggMade(helper, printer))
                .thenExecute(() -> {
                    assertSyringesLeft(helper, printer, 1);
                    assertEmptySyringes(helper, printer, 2);
                })
                .thenSucceed();
    }

    /**
     * A full stack of empty syringes, a stick and a DNA syringe in the syringe slot each stop a
     * print in its middle, and a print that did not start yet. It keeps its syringe and its
     * progress, and it ends when there is room.
     */
    public static void withNoRoomForTheEmptySyringeThePrintWaits(GameTestHelper helper) {
        ItemStack full = new ItemStack(ItemInit.SYRINGE.get());
        full.setCount(full.getMaxStackSize());
        List<ItemStack> blockers = List.of(full, new ItemStack(Items.STICK), dnaSyringe());
        // With no chip a print takes 10 minutes, so it cannot end by itself here.
        List<EggPrinterBlockEntity> blockedAtStart = placeRow(helper, PRINTER);
        List<EggPrinterBlockEntity> blockedMidway = placeRow(helper, SECOND_ROW);
        int[] progress = new int[blockers.size()];
        for (int i = 0; i < blockers.size(); i++) {
            blockedAtStart.get(i).setItem(INPUT, rexSyringe());
            blockedAtStart.get(i).setItem(SYRINGES, blockers.get(i).copy());
            blockedMidway.get(i).setItem(INPUT, rexSyringe());
        }

        helper.startSequence()
                .thenWaitUntil(() -> {
                    for (EggPrinterBlockEntity printer : blockedMidway) {
                        helper.assertTrue(progress(helper, printer) > 0, "no print yet");
                    }
                })
                .thenExecute(() -> {
                    for (int i = 0; i < blockers.size(); i++) {
                        blockedMidway.get(i).setItem(SYRINGES, blockers.get(i).copy());
                        progress[i] = progress(helper, blockedMidway.get(i));
                    }
                })
                .thenExecuteAfter(
                        REFUSE_TICKS,
                        () -> {
                            for (int i = 0; i < blockers.size(); i++) {
                                ItemStack blocker = blockers.get(i);
                                assertWaits(
                                        helper, blockedAtStart.get(i), rexSyringe(), blocker, 0);
                                assertWaits(
                                        helper,
                                        blockedMidway.get(i),
                                        rexSyringe(),
                                        blocker,
                                        progress[i]);
                            }
                            makeRoom(blockedAtStart);
                            makeRoom(blockedMidway);
                        })
                // Two ticks: each printer sees its room and prints.
                .thenExecuteAfter(
                        2,
                        () -> {
                            finishPrints(helper, blockedAtStart);
                            finishPrints(helper, blockedMidway);
                        })
                .thenWaitUntil(() -> {
                    blockedAtStart.forEach(printer -> assertEggMade(helper, printer));
                    blockedMidway.forEach(printer -> assertEggMade(helper, printer));
                })
                .thenExecute(() -> {
                    assertRoomUsed(helper, blockedAtStart, full.getCount());
                    assertRoomUsed(helper, blockedMidway, full.getCount());
                })
                .thenSucceed();
    }

    /** Places three printers that can print, from west to east. */
    private static List<EggPrinterBlockEntity> placeRow(GameTestHelper helper, BlockPos first) {
        return List.of(
                placeReady(helper, first),
                placeReady(helper, first.east(PRINTER_STEP)),
                placeReady(helper, first.east(2 * PRINTER_STEP)));
    }

    /** Takes one syringe off the full stack of the first printer, and the item of the others. */
    private static void makeRoom(List<EggPrinterBlockEntity> row) {
        row.get(0).getItem(SYRINGES).shrink(1);
        row.get(1).setItem(SYRINGES, ItemStack.EMPTY);
        row.get(2).setItem(SYRINGES, ItemStack.EMPTY);
    }

    private static void finishPrints(GameTestHelper helper, List<EggPrinterBlockEntity> row) {
        for (EggPrinterBlockEntity printer : row) {
            helper.assertValueEqual(printer.finishRunsNow(), 1, "prints that go on");
        }
    }

    private static void assertRoomUsed(
            GameTestHelper helper, List<EggPrinterBlockEntity> row, int fullCount) {
        assertEmptySyringes(helper, row.get(0), fullCount);
        assertEmptySyringes(helper, row.get(1), 1);
        assertEmptySyringes(helper, row.get(2), 1);
    }

    /**
     * Each printer prints from a whole dinosaur embryo, and then never from a bird embryo, a genome
     * with no base or a genome whose base is no dinosaur.
     */
    public static void aBirdSyringeThatIsInTheSlotNeverPrints(GameTestHelper helper) {
        List<ItemStack> refused = List.of(birdSyringe(), noBaseSyringe(), noDinosaurSyringe());
        List<EggPrinterBlockEntity> printers = placeRow(helper, PRINTER);
        for (EggPrinterBlockEntity printer : printers) {
            printer.setChip(new ItemStack(ItemInit.DEV_COMPUTER_CHIP.get()));
            printer.setItem(INPUT, rexSyringe());
        }

        helper.startSequence()
                .thenWaitUntil(() -> printers.forEach(printer -> assertEggMade(helper, printer)))
                .thenExecute(() -> {
                    for (int i = 0; i < refused.size(); i++) {
                        EggPrinterBlockEntity printer = printers.get(i);
                        printer.setItem(EGG, ItemStack.EMPTY);
                        printer.setItem(SYRINGES, ItemStack.EMPTY);
                        printer.setItem(INPUT, refused.get(i).copy());
                    }
                })
                .thenExecuteAfter(
                        PRINT_TICKS,
                        () -> {
                            for (int i = 0; i < refused.size(); i++) {
                                EggPrinterBlockEntity printer = printers.get(i);
                                assertBoneMealInTank(helper, printer, FULL_TANK);
                                assertWaits(helper, printer, refused.get(i), ItemStack.EMPTY, 0);
                            }
                        })
                .thenSucceed();
    }

    private static EggPrinterBlockEntity place(GameTestHelper helper, BlockPos core) {
        return MachineGameTests.placeMachine(
                helper, BlockInit.EGG_PRINTER.get(), core, EggPrinterBlockEntity.class);
    }

    /** Places a printer with power, bone meal and a sensor, so that no egg cracks. */
    private static EggPrinterBlockEntity placeReady(GameTestHelper helper, BlockPos core) {
        EggPrinterBlockEntity printer = place(helper, core);
        printer.getEnergyStorage().setEnergy(printer.getEnergyStorage().getCapacity());
        printer.setSensor(new ItemStack(ItemInit.LEVELING_SENSOR.get()));
        printer.setItem(BONE_MEAL, new ItemStack(Items.BONE_MEAL, BONE_MEAL_COUNT));
        return printer;
    }

    /** Places a ready printer that prints in 10 ticks. */
    private static EggPrinterBlockEntity placeWithDevChip(GameTestHelper helper) {
        EggPrinterBlockEntity printer = placeReady(helper, PRINTER);
        printer.setChip(new ItemStack(ItemInit.DEV_COMPUTER_CHIP.get()));
        return printer;
    }

    private static ItemStack rexSyringe() {
        return SyringeItem.dinoEmbryo(DefaultBase.cleanGenome(EntityInit.TYRANNOSAURUS_REX.get()));
    }

    private static ItemStack birdSyringe() {
        ItemStack bird = new ItemStack(ItemInit.SYRINGE.get());
        bird.set(DataComponentInit.EMBRYO.get(), true);
        bird.set(DataComponentInit.EMBRYO_DONOR.get(), EntityTypes.CHICKEN);
        return bird;
    }

    private static ItemStack dnaSyringe() {
        return SequencingFixtures.sample(
                ItemInit.SYRINGE.get(), SequencingFixtures.dna(EntityTypes.COW, 0.4));
    }

    /** Returns a syringe with a genome that has no base. */
    private static ItemStack noBaseSyringe() {
        ItemStack syringe = new ItemStack(ItemInit.SYRINGE.get());
        // DinoData.saveTo would store a missing base as the pig, as a save does.
        syringe.set(DataComponentInit.DINO_DATA.get(), new DinoData());
        return syringe;
    }

    /** Returns a syringe with a genome whose base is an entity of the mod, but no dinosaur. */
    private static ItemStack noDinosaurSyringe() {
        return SyringeItem.dinoEmbryo(DefaultBase.cleanGenome(EntityInit.PLACED_EGG.get()));
    }

    /** Returns the five syringes that the printer refuses, one for each slot of a hopper. */
    private static List<ItemStack> otherSyringes() {
        return List.of(
                birdSyringe(),
                new ItemStack(ItemInit.SYRINGE.get()),
                dnaSyringe(),
                noBaseSyringe(),
                noDinosaurSyringe());
    }

    private static AbstractContainerMenu openMenu(
            GameTestHelper helper, EggPrinterBlockEntity printer, ServerPlayer player) {
        AbstractContainerMenu menu = printer.createMenu(0, player.getInventory(), player);
        if (menu == null) {
            throw helper.assertionException(Component.literal("the Egg Printer opened no menu"));
        }
        return menu;
    }

    /** Returns a number of the printer's save, or -1 when the save has no such key. */
    private static int saved(GameTestHelper helper, EggPrinterBlockEntity printer, String key) {
        return printer.saveWithoutMetadata(helper.getLevel().registryAccess()).getIntOr(key, -1);
    }

    private static int progress(GameTestHelper helper, EggPrinterBlockEntity printer) {
        return saved(helper, printer, "progress");
    }

    private static void assertBoneMealInTank(
            GameTestHelper helper, EggPrinterBlockEntity printer, int count) {
        helper.assertValueEqual(
                saved(helper, printer, "bonemealAmount"), count, "bone meal in the tank");
    }

    private static void assertEggMade(GameTestHelper helper, EggPrinterBlockEntity printer) {
        ItemStack egg = printer.getItem(EGG);
        helper.assertTrue(
                egg.is(ItemInit.UNINCUBATED_EGG.get()) && egg.getCount() == 1,
                "the egg slot holds " + egg);
    }

    private static void assertSyringesLeft(
            GameTestHelper helper, EggPrinterBlockEntity printer, int count) {
        assertSame(
                helper,
                printer.getItem(INPUT),
                rexSyringe().copyWithCount(count),
                "the input slot");
    }

    private static void assertEmptySyringes(
            GameTestHelper helper, EggPrinterBlockEntity printer, int count) {
        SequencingFixtures.assertPlainStack(
                helper,
                printer.getItem(SYRINGES),
                ItemInit.SYRINGE.get(),
                count,
                "the syringe slot");
    }

    /** Checks that nothing prints: no egg, the same progress, and the same two syringe slots. */
    private static void assertWaits(
            GameTestHelper helper,
            EggPrinterBlockEntity printer,
            ItemStack input,
            ItemStack blocker,
            int progress) {
        String with = " with " + input + " in and " + blocker + " out";
        helper.assertTrue(printer.getItem(EGG).isEmpty(), "an egg" + with);
        helper.assertValueEqual(progress(helper, printer), progress, "progress" + with);
        helper.assertValueEqual(printer.finishRunsNow(), 0, "prints" + with);
        assertSame(helper, printer.getItem(INPUT), input, "the input slot");
        assertSame(helper, printer.getItem(SYRINGES), blocker, "the empty-syringe slot");
    }

    private static void assertInHopper(
            GameTestHelper helper, HopperBlockEntity hopper, List<ItemStack> stacks) {
        for (int slot = 0; slot < stacks.size(); slot++) {
            assertSame(helper, hopper.getItem(slot), stacks.get(slot), "hopper slot " + slot);
        }
    }

    private static void assertSame(
            GameTestHelper helper, ItemStack stack, ItemStack expected, String where) {
        helper.assertTrue(
                ItemStack.matches(stack, expected),
                where + " holds " + stack + ", not " + expected);
    }
}
