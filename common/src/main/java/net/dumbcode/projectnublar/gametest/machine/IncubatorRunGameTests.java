package net.dumbcode.projectnublar.gametest.machine;

import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_BULB;
import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_CONTAINER;
import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_PLANT_MATTER;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.DUE;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.assertRests;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.assertSpin;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.assertWait;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.reach;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.withEggs;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.BASE_RUN;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.HOT_RUN;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.MASTER;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.MID_PX;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.MID_PY;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.QUARTER;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.RIGHT_PX;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.SECOND;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.assertEgg;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.assertKind;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.assertProgress;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.assertTicksLeft;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.bulb;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.bulbs;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.click;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.container;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.containers;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.devBulb;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.drag;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.droppedEgg;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.editSave;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.eggs;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.energy;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.fillBed;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.finish;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.genome;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.genomeAlone;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.nineSpot;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.open;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.place;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.plantMatter;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.powered;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.prepare;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.progress;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.putEgg;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.ready;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.reload;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.rexEgg;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.setCount;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.setGenome;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.setProgress;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.setSpin;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.takeIn;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.tick;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.writeProgress;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertStack;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.incubator.rule.ArmEvent.Kind.RETURN;
import static net.dumbcode.projectnublar.incubator.rule.ArmEvent.Kind.TURN;

import java.util.List;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMenu;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/**
 * The incubation: the percent that an egg carries, the run times, the end of a run and what a pipe
 * may do. The end that depends on the genome is in {@code IncubatorGenomeGameTests}.
 */
public final class IncubatorRunGameTests {
    /** The id of {@link #aPipeThatOnlyTestsPlantMatterChangesNothingInTheIncubator}. */
    public static final String PIPE_TEST_ID =
            "apipethatonlytestsplantmatterchangesnothingintheincubator";

    /** The id of {@link #aPipePutsNoEggAndNoUpgradeIntoTheIncubator}. */
    public static final String PIPE_REFUSAL_ID = "apipeputsnoeggandnoupgradeintotheincubator";

    /** The id of {@link #aPipeTakesNothingOutOfTheIncubator}. */
    public static final String PIPE_EXTRACT_ID = "apipetakesnothingoutoftheincubator";

    /** The player inventory slot that the hotbar key 1 and the off-hand key swap with. */
    private static final int FIRST_HOTBAR_SLOT = 0;

    private static final int OFF_HAND_SLOT = 40;

    /** The menu slot of the first slot of the player's inventory, after the twelve slots. */
    private static final int FIRST_INVENTORY_MENU_SLOT = 12;

    private static final double QUARTER_SHARE = 0.25;

    private IncubatorRunGameTests() {
        throw new AssertionError("No instances");
    }

    // The percent in the egg.

    /** Half of a dev run: the egg on the bed holds 50 % and the ticks that are left. */
    public static void theEggOnTheBedHoldsItsWholePercent(GameTestHelper helper) {
        var incubator = devRun(helper);
        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, incubator, 0, 100))
                .thenExecute(() -> {
                    assertEgg(helper, incubator.getItem(0), 1, 0.5, "place 0");
                    assertTicksLeft(helper, incubator.getItem(0), 100);
                })
                .thenSucceed();
    }

    /** An egg that was taken at half of its run needs the other half after it is put back. */
    public static void aTakenEggGoesOnFromItsPercentWhenPutBack(GameTestHelper helper) {
        var incubator = devRun(helper);
        var player = makeMenuPlayer(helper, MASTER);
        var menu = open(helper, player, MASTER);
        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, incubator, 0, 100))
                .thenExecute(() -> {
                    menu.clicked(0, 0, ContainerInput.PICKUP, player);
                    assertEgg(helper, menu.getCarried(), 1, 0.5, "the cursor");
                    assertEmptied(helper, incubator);
                    click(player, menu, MID_PX, MID_PY);
                    assertProgress(helper, incubator, 0, 100);
                })
                .thenExecuteAfter(
                        99,
                        () -> {
                            assertProgress(helper, incubator, 0, 199);
                            assertKind(helper, incubator, 0, EggKind.INCUBATING);
                        })
                .thenExecuteAfter(1, () -> assertKind(helper, incubator, 0, EggKind.READY))
                .thenSucceed();
    }

    /** Places an Incubator with endless power, the dev bulb, plant matter and one egg. */
    private static IncubatorBlockEntity devRun(GameTestHelper helper) {
        var incubator = powered(helper, MASTER);
        devBulb(incubator);
        prepare(helper, incubator);
        return incubator;
    }

    /** Places an Incubator whose egg has 9,001 of 36,000 ticks behind it. */
    private static IncubatorBlockEntity quarterRun(GameTestHelper helper) {
        var incubator = ready(helper, MASTER);
        setProgress(helper, incubator, 0, QUARTER);
        tick(helper, incubator);
        assertProgress(helper, incubator, 0, QUARTER + 1);
        assertEgg(helper, incubator.getItem(0), 1, QUARTER_SHARE, "place 0");
        return incubator;
    }

    /** Checks that place 0 has no egg, no progress and no spot. */
    private static void assertEmptied(GameTestHelper helper, IncubatorBlockEntity incubator) {
        helper.assertTrue(incubator.getItem(0).isEmpty(), "an egg is left at place 0");
        assertKind(helper, incubator, 0, EggKind.NONE);
        assertProgress(helper, incubator, 0, 0);
        helper.assertTrue(incubator.eggSpot(0) == null, "the empty place has a spot");
    }

    /** The key of a hotbar slot over the egg. */
    public static void aHotbarSwapCarriesTheEggsPercent(GameTestHelper helper) {
        swapOut(helper, FIRST_HOTBAR_SLOT);
    }

    /** The key of the off hand over the egg. */
    public static void anOffhandSwapCarriesTheEggsPercent(GameTestHelper helper) {
        swapOut(helper, OFF_HAND_SLOT);
    }

    private static void swapOut(GameTestHelper helper, int inventorySlot) {
        var incubator = quarterRun(helper);
        var player = makeMenuPlayer(helper, MASTER);
        var menu = open(helper, player, MASTER);
        // A key whose slot holds a stack takes nothing: that stack could not go on the bed.
        player.getInventory().setItem(inventorySlot, new ItemStack(Items.COBBLESTONE));
        menu.clicked(0, inventorySlot, ContainerInput.SWAP, player);
        assertEgg(helper, incubator.getItem(0), 1, QUARTER_SHARE, "place 0");
        assertProgress(helper, incubator, 0, QUARTER + 1);
        assertStack(
                helper,
                player.getInventory().getItem(inventorySlot),
                Items.COBBLESTONE,
                1,
                "the key's slot after the refused swap");
        player.getInventory().setItem(inventorySlot, ItemStack.EMPTY);
        menu.clicked(0, inventorySlot, ContainerInput.SWAP, player);
        assertEgg(
                helper,
                player.getInventory().getItem(inventorySlot),
                1,
                QUARTER_SHARE,
                "inventory slot " + inventorySlot);
        assertEmptied(helper, incubator);
        helper.succeed();
    }

    /** A shift-click on the egg. */
    public static void aShiftClickCarriesTheEggsPercent(GameTestHelper helper) {
        var incubator = quarterRun(helper);
        var player = makeMenuPlayer(helper, MASTER);
        open(helper, player, MASTER).clicked(0, 0, ContainerInput.QUICK_MOVE, player);
        assertEmptied(helper, incubator);
        int found = 0;
        for (ItemStack stack : player.getInventory()) {
            if (stack.is(ItemInit.UNINCUBATED_EGG.get())) {
                assertEgg(helper, stack, 1, QUARTER_SHARE, "the inventory");
                found++;
            }
        }
        helper.assertValueEqual(found, 1, "eggs in the inventory");
        helper.succeed();
    }

    /** With no room for it the egg stays, and it is not taken for a new egg. */
    public static void aShiftClickIntoAFullInventoryLeavesTheEggAndItsTask(GameTestHelper helper) {
        var incubator = quarterRun(helper);
        var spot = incubator.eggSpot(0);
        var player = makeMenuPlayer(helper, MASTER);
        for (int slot = 0; slot < 36; slot++) {
            player.getInventory().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        }
        var menu = open(helper, player, MASTER);
        menu.clicked(0, 0, ContainerInput.QUICK_MOVE, player);
        assertEgg(helper, incubator.getItem(0), 1, QUARTER_SHARE, "place 0");
        assertProgress(helper, incubator, 0, QUARTER + 1);
        helper.assertValueEqual(incubator.eggSpot(0), spot, "the spot");
        // One free slot, and the same click takes the egg.
        player.getInventory().setItem(20, ItemStack.EMPTY);
        menu.clicked(0, 0, ContainerInput.QUICK_MOVE, player);
        assertEgg(helper, player.getInventory().getItem(20), 1, QUARTER_SHARE, "slot 20");
        assertEmptied(helper, incubator);
        helper.succeed();
    }

    /** Equal eggs stack on the cursor; eggs of two percents do not mix. */
    public static void aPickUpOntoAMatchingCursorStackKeepsBothPercents(GameTestHelper helper) {
        var incubator = quarterRun(helper);
        var player = makeMenuPlayer(helper, MASTER);
        var menu = open(helper, player, MASTER);
        ItemStack quarter = incubator.getItem(0).copy();
        menu.setCarried(rexEgg(helper, 0.5));
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        assertEgg(helper, menu.getCarried(), 1, 0.5, "the cursor");
        assertEgg(helper, incubator.getItem(0), 1, QUARTER_SHARE, "place 0");
        assertProgress(helper, incubator, 0, QUARTER + 1);

        menu.setCarried(quarter);
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        assertEgg(helper, menu.getCarried(), 2, QUARTER_SHARE, "the cursor");
        assertEmptied(helper, incubator);
        helper.succeed();
    }

    /** A double click with an egg on the cursor collects the equal egg and leaves the other. */
    public static void aDoubleClickCollectsNoEggWithAnotherPercent(GameTestHelper helper) {
        var incubator = quarterRun(helper);
        putEgg(helper, incubator, rexEgg(helper, 0.5), RIGHT_PX, MID_PY);
        var player = makeMenuPlayer(helper, MASTER);
        var menu = open(helper, player, MASTER);
        menu.setCarried(incubator.getItem(0).copy());
        menu.clicked(FIRST_INVENTORY_MENU_SLOT, 0, ContainerInput.PICKUP_ALL, player);
        assertEgg(helper, menu.getCarried(), 2, QUARTER_SHARE, "the cursor");
        assertEmptied(helper, incubator);
        assertEgg(helper, incubator.getItem(1), 1, 0.5, "place 1");
        assertProgress(helper, incubator, 1, BASE_RUN / 2);
        helper.succeed();
    }

    /** The key that drops an item over the egg. */
    public static void aThrownIncubatorEggCarriesItsPercent(GameTestHelper helper) {
        var incubator = quarterRun(helper);
        var player = makeMenuPlayer(helper, MASTER);
        open(helper, player, MASTER).clicked(0, 0, ContainerInput.THROW, player);
        assertEmptied(helper, incubator);
        assertEgg(helper, droppedEgg(helper, MASTER.south(2)), 1, QUARTER_SHARE, "the world");
        helper.succeed();
    }

    /** A click with a bundle on the cursor puts the egg into the bundle. */
    public static void aBundleTakesTheIncubatorsEggWithItsPercent(GameTestHelper helper) {
        var incubator = quarterRun(helper);
        var player = makeMenuPlayer(helper, MASTER);
        var menu = open(helper, player, MASTER);
        menu.setCarried(new ItemStack(Items.BUNDLE));
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        assertEmptied(helper, incubator);
        var contents = menu.getCarried().get(DataComponents.BUNDLE_CONTENTS);
        helper.assertTrue(contents != null && contents.size() == 1, "no egg in the bundle");
        assertEgg(
                helper,
                contents.itemCopyStream().findFirst().orElseThrow(),
                1,
                QUARTER_SHARE,
                "the bundle");
        helper.succeed();
    }

    /** The egg that falls out of a broken Incubator. */
    public static void aBrokenIncubatorsEggCarriesItsPercent(GameTestHelper helper) {
        quarterRun(helper);
        MachineFrameworkGameTests.breakAs(helper, GameType.SURVIVAL, MASTER.west());
        assertEgg(helper, droppedEgg(helper, MASTER), 1, QUARTER_SHARE, "the world");
        helper.succeed();
    }

    // The run time.

    /** Reads the run time of the task with each lamp. */
    public static void theIncubatorRunTimesAre30And25And20And15Minutes(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        int[] times = {36_000, 30_000, 24_000, 18_000};
        for (int tier = 0; tier < times.length; tier++) {
            bulb(incubator, bulbs().get(tier));
            helper.assertValueEqual(
                    incubator.tasks().getFirst().currentRunTimeTicks(),
                    times[tier],
                    "run time with lamp " + tier);
        }
        helper.succeed();
    }

    /** The base lamp is built in: an Incubator with an empty bulb slot incubates. */
    public static void anIncubatorWithNoBulbItemRunsAtTheBaseTime(GameTestHelper helper) {
        var incubator = ready(helper, MASTER);
        helper.assertTrue(incubator.getItem(SLOT_BULB).isEmpty(), "a bulb is in");
        tick(helper, incubator);
        assertProgress(helper, incubator, 0, 1);
        helper.assertValueEqual(incubator.clock(0).runTimeTicks(), BASE_RUN, "run time");
        helper.assertTrue(incubator.clock(0).running() && incubator.isActive(), "it does not run");
        helper.succeed();
    }

    /** The bulb of the testers gives an egg after 200 paid ticks. */
    public static void theDevBulbIncubatesIn200Ticks(GameTestHelper helper) {
        var incubator = devRun(helper);
        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, incubator, 0, 1))
                .thenExecuteAfter(
                        198,
                        () -> {
                            assertProgress(helper, incubator, 0, 199);
                            assertKind(helper, incubator, 0, EggKind.INCUBATING);
                        })
                .thenExecuteAfter(1, () -> assertKind(helper, incubator, 0, EggKind.READY))
                .thenSucceed();
    }

    /** A quarter of 36,000 ticks is a quarter of 18,000 with the hot bulb. */
    public static void aBulbThatGoesInKeepsTheEggsShare(GameTestHelper helper) {
        var incubator = ready(helper, MASTER);
        setProgress(helper, incubator, 0, QUARTER);
        bulb(incubator, bulbs().get(3));
        tick(helper, incubator);
        // The share is kept first, then the tick counts.
        assertProgress(helper, incubator, 0, 4500 + 1);
        helper.assertValueEqual(incubator.clock(0).runTimeTicks(), HOT_RUN, "run time");
        helper.succeed();
    }

    /** The other way: 4,500 of 18,000 ticks are 9,000 of 36,000. */
    public static void aBulbThatComesOutKeepsTheEggsShare(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        bulb(incubator, bulbs().get(3));
        prepare(helper, incubator);
        setProgress(helper, incubator, 0, 4500);
        incubator.removeItem(SLOT_BULB, 1);
        tick(helper, incubator);
        assertProgress(helper, incubator, 0, QUARTER + 1);
        helper.assertValueEqual(incubator.clock(0).runTimeTicks(), BASE_RUN, "run time");
        helper.succeed();
    }

    /** The egg in the hand has the time of the new bulb, also before its next whole percent. */
    public static void aBulbThatGoesInChangesTheTimeLeftInTheEgg(GameTestHelper helper) {
        var incubator = quarterRun(helper);
        assertTicksLeft(helper, incubator.getItem(0), BASE_RUN - QUARTER - 1);
        int number = incubator.eggNumber(0);
        bulb(incubator, bulbs().get(3));
        tick(helper, incubator);
        // 9,001 of 36,000 ticks are 4,501 of 18,000; the tick counts after that.
        assertProgress(helper, incubator, 0, 4501 + 1);
        helper.assertValueEqual(incubator.eggNumber(0), number, "the number of the same egg");
        ItemStack egg = incubator.removeItem(0, 1);
        assertEgg(helper, egg, 1, QUARTER_SHARE, "the hand");
        assertTicksLeft(helper, egg, HOT_RUN - 4501);
        helper.succeed();
    }

    /** The run of the egg that lay there before gives the next egg no time and no progress. */
    public static void anEggThatComesWithANewBulbHoldsItsOwnTime(GameTestHelper helper) {
        var incubator = quarterRun(helper);
        ItemStack next = incubator.removeItem(0, 1);
        incubator.setItem(0, rexEgg(helper, 0.5));
        tick(helper, incubator);
        bulb(incubator, bulbs().get(3));
        incubator.setItem(0, next.copy());
        helper.assertTrue(ItemStack.matches(incubator.getItem(0), next), "the next egg changed");
        assertProgress(helper, incubator, 0, 4500);
        helper.succeed();
    }

    /** Ten swaps in one tick give the egg no percent. */
    public static void tenBulbSwapsWithNoTickBetweenGiveNoProgress(GameTestHelper helper) {
        var incubator = quarterRun(helper);
        for (int swap = 0; swap < 10; swap++) {
            bulb(incubator, bulbs().get(swap % 2 == 0 ? 3 : 0));
        }
        assertProgress(helper, incubator, 0, QUARTER + 1);
        tick(helper, incubator);
        assertProgress(helper, incubator, 0, QUARTER + 2);
        var player = makeMenuPlayer(helper, MASTER);
        var menu = open(helper, player, MASTER);
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        assertEgg(helper, menu.getCarried(), 1, QUARTER_SHARE, "the cursor");
        click(player, menu, MID_PX, MID_PY);
        assertProgress(helper, incubator, 0, QUARTER);
        tick(helper, incubator);
        assertProgress(helper, incubator, 0, QUARTER + 1);
        helper.succeed();
    }

    /**
     * With no power no egg advances, so no order of swaps, ticks and placements may move the first
     * egg: 9,001 of 36,000 ticks are 4,500.5 of 18,000, and each rounding could give it half a
     * tick.
     */
    public static void bulbSwapsGiveAnIncubatorEggNoProgressAlsoWithAPlacementBetween(
            GameTestHelper helper) {
        var incubator = quarterRun(helper);
        incubator.getEnergyStorage().setEnergy(0);
        ItemStack second = rexEgg(helper, QUARTER_SHARE);

        // No rules check between the swaps, but the second egg comes while the hot bulb is in.
        bulb(incubator, bulbs().get(3));
        putEgg(helper, incubator, second, RIGHT_PX, MID_PY);
        incubator.removeItem(SLOT_BULB, 1);
        tick(helper, incubator);
        assertProgress(helper, incubator, 0, QUARTER + 1);
        assertProgress(helper, incubator, 1, QUARTER);

        // A rules check after each step, through all four lamps.
        int[] scaled = {9001, 7501, 6001, 4501};
        for (int swap = 1; swap <= 12; swap++) {
            incubator.removeItem(1, 1);
            bulb(incubator, bulbs().get(swap % 4));
            tick(helper, incubator);
            assertProgress(helper, incubator, 0, scaled[swap % 4]);
            putEgg(helper, incubator, second, RIGHT_PX, MID_PY);
            tick(helper, incubator);
            assertProgress(helper, incubator, 0, scaled[swap % 4]);
        }

        // The next paid tick counts from the egg's own progress.
        incubator.getEnergyStorage().setEnergy(1000);
        tick(helper, incubator);
        assertProgress(helper, incubator, 0, QUARTER + 2);
        assertProgress(helper, incubator, 1, QUARTER + 1);
        helper.succeed();
    }

    /** The dev bulb for one tick gives the egg one tick of the dev run, half a percent. */
    public static void theDevBulbInAndOutKeepsTheShare(GameTestHelper helper) {
        var incubator = ready(helper, MASTER);
        setProgress(helper, incubator, 0, QUARTER);
        devBulb(incubator);
        tick(helper, incubator);
        assertProgress(helper, incubator, 0, 50 + 1);
        incubator.removeItem(SLOT_BULB, 1);
        tick(helper, incubator);
        // 51 of 200 ticks are 9,180 of 36,000.
        assertProgress(helper, incubator, 0, 9180 + 1);
        helper.succeed();
    }

    /** A save whose progress counts against another run time than the one after the load. */
    public static void aReloadKeepsTheShare(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        bulb(incubator, bulbs().get(3));
        prepare(helper, incubator);
        editSave(
                helper,
                incubator,
                save -> {
                    writeProgress(save, 0, QUARTER);
                    var added = save.getCompoundOrEmpty("projectnublar");
                    added.putInt("run_ticks", BASE_RUN);
                    added.putIntArray("task_run_ticks", new int[] {BASE_RUN});
                    added.remove("task_share");
                });
        assertProgress(helper, incubator, 0, 4500);
        tick(helper, incubator);
        assertProgress(helper, incubator, 0, 4500 + 1);
        helper.succeed();
    }

    /** A quarter of the base run leaves 150 paid ticks with the dev bulb. */
    public static void anEggAt25PercentNeeds75PercentOfTheNewTime(GameTestHelper helper) {
        var incubator = powered(helper, MASTER);
        prepare(helper, incubator);
        setProgress(helper, incubator, 0, QUARTER);
        devBulb(incubator);
        assertProgress(helper, incubator, 0, 50);
        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, incubator, 0, 51))
                .thenExecuteAfter(
                        148,
                        () -> {
                            assertProgress(helper, incubator, 0, 199);
                            assertKind(helper, incubator, 0, EggKind.INCUBATING);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertKind(helper, incubator, 0, EggKind.READY);
                            helper.assertValueEqual(incubator.getItem(0).getCount(), 1, "egg");
                        })
                .thenSucceed();
    }

    /** A base tick and two hot ticks give five base ticks, even with a save at half a tick. */
    public static void aHundredBulbSwapsAndASaveKeepOnlyPaidWork(GameTestHelper helper) {
        var incubator = ready(helper, MASTER);
        tick(helper, incubator);
        assertProgress(helper, incubator, 0, 1);
        var lamps = bulbs();
        for (int swap = 0; swap < 100; swap++) {
            bulb(incubator, lamps.get(swap % 2 == 0 ? 3 : 0));
            if (swap == 48) {
                incubator = reload(helper, incubator);
                tick(helper, incubator);
                tick(helper, incubator);
            }
        }
        assertProgress(helper, incubator, 0, 5);
        energy(helper, incubator, 1000 - 20 - 2 * 46);
        assertKind(helper, incubator, 0, EggKind.INCUBATING);
        helper.succeed();
    }

    /** Ninety paid base ticks show as one dev tick. The egg still needs 200 paid dev ticks. */
    public static void manySwapsWithASaveAndALoadAtHalfATickGiveNoProgressAndLoseNone(
            GameTestHelper helper) {
        IncubatorBlockEntity[] machine = {powered(helper, MASTER)};
        prepare(helper, machine[0]);
        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, machine[0], 0, 90))
                .thenExecute(() -> {
                    machine[0] = swapAndReload(helper, machine[0]);
                    devBulb(machine[0]);
                })
                .thenExecuteAfter(
                        199,
                        () -> {
                            assertProgress(helper, machine[0], 0, 199);
                            assertKind(helper, machine[0], 0, EggKind.INCUBATING);
                        })
                .thenExecuteAfter(1, () -> assertKind(helper, machine[0], 0, EggKind.READY))
                .thenSucceed();
    }

    private static IncubatorBlockEntity swapAndReload(
            GameTestHelper helper, IncubatorBlockEntity incubator) {
        long paid = savedShare(helper, incubator);
        helper.assertValueEqual(paid, 2_814_749_767_170L, "share of 90 base ticks");
        for (int i = 0; i < 20; i++) {
            if (i % 2 == 0) {
                devBulb(incubator);
            } else {
                incubator.removeItem(SLOT_BULB, 1);
            }
            incubator = reload(helper, incubator);
            assertProgress(helper, incubator, 0, i % 2 == 0 ? 1 : 90);
            helper.assertValueEqual(savedShare(helper, incubator), paid, "share after swap " + i);
        }
        return incubator;
    }

    private static long savedShare(GameTestHelper helper, IncubatorBlockEntity incubator) {
        return incubator
                .saveWithFullMetadata(helper.getLevel().registryAccess())
                .getCompoundOrEmpty("projectnublar")
                .getLongArray("task_share")
                .orElseThrow()[0];
    }

    // The run and its end.

    /** Nine eggs of five species run on one draw and are ready in the same tick. */
    public static void nineIncubatorEggsRunSideBySide(GameTestHelper helper) {
        var incubator = powered(helper, MASTER);
        devBulb(incubator);
        plantMatter(incubator, 64);
        fillBed(helper, incubator);
        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, incubator, 0, 100))
                .thenExecute(() -> {
                    for (int place = 1; place < 9; place++) {
                        assertProgress(helper, incubator, place, 100);
                    }
                })
                .thenExecuteAfter(
                        100,
                        () -> {
                            for (int place = 0; place < 9; place++) {
                                assertKind(helper, incubator, place, EggKind.READY);
                                assertStack(
                                        helper,
                                        incubator.getItem(place),
                                        ItemInit.INCUBATED_EGG.get(),
                                        1,
                                        "place " + place);
                                helper.assertValueEqual(
                                        incubator.eggSpot(place), nineSpot(place), "the spot");
                            }
                        })
                .thenSucceed();
    }

    /**
     * The roll of 0 would kill both eggs, for each has an edit and so a risk. The sure egg in place
     * 0 takes it and lives, so the plain egg in place 1 gets the good roll after it.
     */
    public static void aSureEggIgnoresAFailingRiskRoll(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        takeIn(helper, incubator, 5);
        putEgg(helper, incubator, sure(editedEgg(helper)), MID_PX, MID_PY);
        putEgg(helper, incubator, editedEgg(helper), RIGHT_PX, MID_PY);
        incubator.queueRolls(new float[] {0.0F, 0.9F});
        finish(helper, incubator, 2);
        for (int place = 0; place < 2; place++) {
            assertKind(helper, incubator, place, EggKind.READY);
            helper.assertValueEqual(
                    isSure(incubator.getItem(place)), place == 0, "the mark in place " + place);
        }

        // The same roll on an egg with no mark, so that the genome is one that can fail.
        incubator.removeItem(0, 1);
        incubator.removeItem(1, 1);
        putEgg(helper, incubator, editedEgg(helper), MID_PX, MID_PY);
        incubator.queueRolls(new float[] {0.0F});
        finish(helper, incubator, 1);
        assertKind(helper, incubator, 0, EggKind.DEAD);
        helper.succeed();
    }

    /** Luck is one thing and care another: the mark does not save an egg that lies in the cold. */
    public static void aSureEggDiesAfterFiveMinutesWithNoPower(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        takeIn(helper, incubator, 5);
        putEgg(helper, incubator, sure(rexEgg()), MID_PX, MID_PY);
        incubator.getEnergyStorage().setEnergy(0);
        setCount(helper, incubator, 0, "stall", 5990);
        helper.startSequence()
                .thenExecuteAfter(5, () -> assertKind(helper, incubator, 0, EggKind.INCUBATING))
                .thenExecuteAfter(
                        15,
                        () -> {
                            assertKind(helper, incubator, 0, EggKind.DEAD);
                            assertStack(
                                    helper,
                                    incubator.getItem(0),
                                    ItemInit.CRACKED_ARTIFICIAL_EGG.get(),
                                    1,
                                    "place 0");
                        })
                .thenSucceed();
    }

    /** A Tyrannosaurus egg with one gene edit, which gives its incubation a small risk. */
    private static ItemStack editedEgg(GameTestHelper helper) {
        ItemStack egg = rexEgg();
        CompoundTag genes = new CompoundTag();
        genes.putDouble("speed", 20);
        CompoundTag genome = genome(helper, egg);
        genome.put("genes", genes);
        setGenome(egg, genome);
        return egg;
    }

    /** Marks an egg as the Eggs tab does, and returns it. */
    private static ItemStack sure(ItemStack egg) {
        egg.set(DataComponentInit.SURE_HATCH.get(), true);
        return egg;
    }

    private static boolean isSure(ItemStack egg) {
        return egg.getOrDefault(DataComponentInit.SURE_HATCH.get(), false);
    }

    /**
     * A command can put two eggs into one place. They do not incubate, no stall and no end of a run
     * replaces them, and a click takes both. One egg of them alone incubates.
     */
    public static void aStackInAnIncubatorEggSlotWaitsAndIsTakenOutWhole(GameTestHelper helper) {
        var incubator = ready(helper, MASTER);
        incubator.setItem(1, rexEgg(helper, QUARTER_SHARE).copyWithCount(2));
        tick(helper, incubator);
        assertProgress(helper, incubator, 0, 1);
        assertProgress(helper, incubator, 1, 0);
        helper.assertValueEqual(incubator.finishRunsNow(), 1, "running incubations");
        tick(helper, incubator);
        assertKind(helper, incubator, 0, EggKind.READY);
        assertEgg(helper, incubator.getItem(1), 2, QUARTER_SHARE, "place 1 after the run");

        // The egg beside the stack dies of its stall.
        incubator.setItem(0, ItemStack.EMPTY);
        putEgg(helper, incubator);
        incubator.getEnergyStorage().setEnergy(0);
        setCount(helper, incubator, 0, "stall", 5990);
        helper.startSequence()
                .thenExecuteAfter(
                        20,
                        () -> {
                            assertKind(helper, incubator, 0, EggKind.DEAD);
                            assertEgg(helper, incubator.getItem(1), 2, QUARTER_SHARE, "place 1");
                            takeStackOut(helper, incubator);
                        })
                .thenSucceed();
    }

    private static void takeStackOut(GameTestHelper helper, IncubatorBlockEntity incubator) {
        var player = makeMenuPlayer(helper, MASTER);
        var menu = open(helper, player, MASTER);
        helper.assertTrue(menu.getSlot(1).isActive(), "the player cannot reach the stack");
        drag(player, menu, 1, RIGHT_PX, MID_PY);
        helper.assertTrue(incubator.eggSpot(1) == null, "the stack moved onto the bed");
        menu.clicked(1, 0, ContainerInput.PICKUP, player);
        assertEgg(helper, menu.getCarried(), 2, QUARTER_SHARE, "the cursor");
        helper.assertTrue(incubator.getItem(1).isEmpty(), "an egg is left at place 1");

        // A right click takes one of two, and the one that stays goes on from its percent.
        incubator.setItem(1, menu.getCarried());
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(1, 1, ContainerInput.PICKUP, player);
        assertEgg(helper, menu.getCarried(), 1, QUARTER_SHARE, "the cursor");
        assertEgg(helper, incubator.getItem(1), 1, QUARTER_SHARE, "place 1");
        assertProgress(helper, incubator, 1, QUARTER);
        incubator.getEnergyStorage().setEnergy(1000);
        tick(helper, incubator);
        assertProgress(helper, incubator, 1, QUARTER + 1);
    }

    /**
     * Vanilla has two ways to empty a slot with no update, and other code can empty the stack in
     * its slot, which tells nobody. Three eggs vanish so right before the last tick of their run,
     * and the last one also right before its stall would kill it. No egg, ready or dead, comes from
     * nothing, and nothing is heard. An egg that stays gets its result in the same way.
     */
    public static void anIncubatorSlotEmptiedWithNoUpdateMakesNoEgg(GameTestHelper helper) {
        var kept = beforeTheLastTick(helper, MASTER);
        var taken = beforeTheLastTick(helper, SECOND);
        var cleared = beforeTheLastTick(helper, MASTER.south(8));
        var emptied = beforeTheLastTick(helper, SECOND.south(8));
        taken.removeItemNoUpdate(0);
        cleared.clearContent();
        emptied.getItem(0).shrink(1);
        for (var incubator : List.of(kept, taken, cleared, emptied)) {
            tick(helper, incubator);
        }
        assertKind(helper, kept, 0, EggKind.READY);
        helper.assertValueEqual(kept.eggDoneSounds(), 1, "sounds of the ready egg");
        assertPlaceIsEmpty(helper, taken);
        assertPlaceIsEmpty(helper, cleared);
        assertPlaceIsEmpty(helper, emptied);

        prepare(helper, emptied);
        emptied.getEnergyStorage().setEnergy(0);
        setCount(helper, emptied, 0, "stall", 5999);
        emptied.getItem(0).shrink(1);
        tick(helper, emptied);
        assertPlaceIsEmpty(helper, emptied);
        helper.succeed();
    }

    /**
     * An egg goes and an equal one comes in the same tick, while the claw closes on the first: the
     * second one gets no turn, and nothing of the first one's spin and wait.
     */
    public static void anEqualEggAfterARemovalWithNoUpdateGetsNoTurn(GameTestHelper helper) {
        var taken = withEggs(helper, MASTER, DUE);
        var cleared = withEggs(helper, SECOND, DUE);
        setSpin(helper, taken, 0, 180);
        setSpin(helper, cleared, 0, 180);
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, taken, TURN, 1, 90))
                .thenExecute(() -> {
                    reach(helper, cleared, TURN, 1, 90);
                    ItemStack egg = taken.getItem(0).copy();
                    taken.removeItemNoUpdate(0);
                    taken.setItem(0, egg.copy());
                    assertNewEgg(helper, taken);

                    egg = cleared.getItem(0).copy();
                    cleared.clearContent();
                    cleared.setItem(0, egg.copy());
                    assertNewEgg(helper, cleared);
                })
                .thenWaitUntil(() -> assertRests(helper, taken))
                .thenExecute(() -> {
                    assertRests(helper, cleared);
                    assertSpin(helper, taken, 0, 0);
                    assertSpin(helper, cleared, 0, 0);
                })
                .thenSucceed();
    }

    /** Checks an egg that came in this tick, and the arm that let go of the one before it. */
    private static void assertNewEgg(GameTestHelper helper, IncubatorBlockEntity incubator) {
        assertKind(helper, incubator, 0, EggKind.INCUBATING);
        reach(helper, incubator, RETURN, 1, 0);
        assertSpin(helper, incubator, 0, 0);
        assertWait(helper, incubator, 0, 0);
    }

    private static IncubatorBlockEntity beforeTheLastTick(GameTestHelper helper, BlockPos master) {
        var incubator = ready(helper, master);
        incubator.queueRolls(new float[] {1});
        tick(helper, incubator);
        helper.assertValueEqual(incubator.finishRunsNow(), 1, "running incubations");
        return incubator;
    }

    private static void assertPlaceIsEmpty(GameTestHelper helper, IncubatorBlockEntity incubator) {
        assertKind(helper, incubator, 0, EggKind.NONE);
        helper.assertTrue(
                incubator.getItem(0).isEmpty(), "an egg from nothing: " + incubator.getItem(0));
        assertProgress(helper, incubator, 0, 0);
        helper.assertValueEqual(incubator.eggDoneSounds(), 0, "ready sounds from nothing");
        helper.assertValueEqual(incubator.eggDiesSounds(), 0, "death sounds from nothing");
    }

    /** A menu number is a short, so the bar gets thousandths: 33,000 ticks are over its limit. */
    public static void anIncubatorRunLongerThan32767TicksShowsARisingBar(GameTestHelper helper) {
        var incubator = powered(helper, MASTER);
        prepare(helper, incubator);
        setProgress(helper, incubator, 0, 33_000);
        var menu = open(helper, makeMenuPlayer(helper, MASTER), MASTER);
        helper.assertValueEqual(bar(menu), 916, "the bar at 33,000 ticks");
        int[] last = {916};
        helper.onEachTick(() -> {
            int now = bar(menu);
            helper.assertTrue(now >= last[0], "the bar fell from " + last[0] + " to " + now);
            last[0] = now;
        });
        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, incubator, 0, 33_048))
                .thenExecute(
                        () -> helper.assertValueEqual(bar(menu), 918, "the bar at 33,048 ticks"))
                .thenSucceed();
    }

    private static int bar(IncubatorMenu menu) {
        return menu.data(MachineMenu.DATA_FIRST_TASK);
    }

    /** Prints an egg and incubates it, once with each container. */
    public static void aPrintedEggIncubatesWithEachContainerTier(GameTestHelper helper) {
        var printer = EggPrinterFixtures.ready(helper, new BlockPos(5, 1, 15), 3);
        EggPrinterFixtures.sensor(printer);
        int[] limits = {100, 150, 200};
        var incubators = new IncubatorBlockEntity[limits.length];
        var genomes = new CompoundTag[limits.length];
        for (int tier = 0; tier < limits.length; tier++) {
            var incubator = powered(helper, MASTER.east(6 * tier));
            devBulb(incubator);
            container(incubator, containers().get(tier));
            for (int refill = 0; refill < 4; refill++) {
                takeIn(helper, incubator, 64);
            }
            helper.assertValueEqual(incubator.plantMatter(), limits[tier], "the gauge");
            helper.assertFalse(incubator.getItem(SLOT_PLANT_MATTER).isEmpty(), "no item is left");
            helper.assertValueEqual(eggs(incubator), 0, "eggs before the run");
            for (int place = 0; place < 9; place++) {
                helper.assertTrue(incubator.getItem(place).isEmpty(), "a place is taken");
            }

            printer.getEnergyStorage().setEnergy(1000);
            EggPrinterFixtures.finish(helper, printer);
            ItemStack egg = printer.removeItem(EggPrinterMachine.SLOT_EGG_OUTPUT, 1);
            genomes[tier] = genomeAlone(helper, egg);
            putEgg(helper, incubator, egg, MID_PX, MID_PY);
            incubators[tier] = incubator;
        }
        helper.startSequence()
                .thenWaitUntil(() -> {
                    for (var incubator : incubators) {
                        assertKind(helper, incubator, 0, EggKind.READY);
                    }
                })
                .thenExecute(() -> {
                    for (int tier = 0; tier < limits.length; tier++) {
                        ItemStack egg = incubators[tier].getItem(0);
                        assertStack(helper, egg, ItemInit.INCUBATED_EGG.get(), 1, "place 0");
                        helper.assertValueEqual(
                                genomeAlone(helper, egg), genomes[tier], "the printed genome");
                    }
                })
                .thenSucceed();
    }

    // A pipe of another mod.

    /**
     * An insert that a pipe takes back again, at the master and at another cell, in the middle of a
     * run; then the same insert for good.
     *
     * @param helper the test's helper
     * @param pipe the loader's pipe
     */
    public static void aPipeThatOnlyTestsPlantMatterChangesNothingInTheIncubator(
            GameTestHelper helper, SequencerPipeGameTests.Pipe pipe) {
        var incubator = powered(helper, MASTER);
        takeIn(helper, incubator, 10);
        putEgg(helper, incubator);
        var menu = open(helper, makeMenuPlayer(helper, MASTER), MASTER);
        int[] before = new int[1];
        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, incubator, 0, 5))
                .thenExecute(() -> {
                    before[0] = progress(incubator, 0);
                    for (BlockPos cell : List.of(MASTER, MASTER.above().west())) {
                        helper.assertValueEqual(
                                pipeLeaves(helper, pipe, cell, false), 5, "tested leaves");
                    }
                    assertSupply(helper, incubator, menu, 0, 10);
                    assertProgress(helper, incubator, 0, before[0]);
                })
                .thenExecuteAfter(
                        3,
                        () -> {
                            assertSupply(helper, incubator, menu, 0, 10);
                            assertProgress(helper, incubator, 0, before[0] + 3);
                            helper.assertValueEqual(
                                    pipeLeaves(helper, pipe, MASTER, true), 5, "moved leaves");
                            assertSupply(helper, incubator, menu, 5, 10);
                        })
                .thenExecuteAfter(5, () -> assertSupply(helper, incubator, menu, 0, 15))
                .thenExecuteAfter(3, () -> assertSupply(helper, incubator, menu, 0, 15))
                .thenSucceed();
    }

    private static int pipeLeaves(
            GameTestHelper helper,
            SequencerPipeGameTests.Pipe pipe,
            BlockPos cell,
            boolean commit) {
        return pipe.move(
                helper.getLevel(),
                helper.absolutePos(cell),
                ItemStack.EMPTY,
                new ItemStack(Items.OAK_LEAVES, 5),
                commit);
    }

    /** Checks the plant matter slot, and the gauge that nothing has used yet. */
    private static void assertSupply(
            GameTestHelper helper,
            IncubatorBlockEntity incubator,
            IncubatorMenu menu,
            int inSlot,
            int gauge) {
        helper.assertValueEqual(
                incubator.getItem(SLOT_PLANT_MATTER).getCount(), inSlot, "leaves in the slot");
        helper.assertValueEqual(incubator.plantMatter(), gauge, "the gauge");
        helper.assertValueEqual(menu.intakeCount(), gauge, "the units taken in");
    }

    /**
     * A pipe puts in no egg, no bulb and no container, tested or for good. The same Incubator takes
     * each of them by a click first.
     *
     * @param helper the test's helper
     * @param pipe the loader's pipe
     */
    public static void aPipePutsNoEggAndNoUpgradeIntoTheIncubator(
            GameTestHelper helper, SequencerPipeGameTests.Pipe pipe) {
        var incubator = place(helper, MASTER);
        var player = makeMenuPlayer(helper, MASTER);
        var menu = open(helper, player, MASTER);
        menu.setCarried(rexEgg());
        click(player, menu, MID_PX, MID_PY);
        clickIn(player, menu, SLOT_BULB, ItemInit.WARM_BULB.get());
        clickIn(player, menu, SLOT_CONTAINER, ItemInit.SMALL_CONTAINER_UPGRADE.get());
        for (int slot : List.of(0, SLOT_BULB, SLOT_CONTAINER)) {
            helper.assertFalse(
                    incubator.removeItem(slot, 1).isEmpty(), "a click fills no slot " + slot);
        }
        helper.assertTrue(incubator.isEmpty(), "the Incubator is not empty");

        List<ItemStack> refused =
                List.of(
                        rexEgg(),
                        new ItemStack(ItemInit.WARM_BULB.get()),
                        new ItemStack(ItemInit.SMALL_CONTAINER_UPGRADE.get()));
        for (BlockPos cell : List.of(MASTER, MASTER.above().west())) {
            for (ItemStack stack : refused) {
                for (boolean commit : new boolean[] {false, true}) {
                    int moved =
                            pipe.move(
                                    helper.getLevel(),
                                    helper.absolutePos(cell),
                                    ItemStack.EMPTY,
                                    stack.copy(),
                                    commit);
                    helper.assertValueEqual(moved, 0, "the pipe put in " + stack);
                    helper.assertTrue(incubator.isEmpty(), "the Incubator took " + stack);
                }
            }
        }
        helper.assertValueEqual(pipeLeaves(helper, pipe, MASTER, true), 5, "moved leaves");
        helper.succeed();
    }

    /**
     * A pipe takes out no egg, no plant matter and no upgrade, tested or for good. The same pipe
     * takes the egg out of an Egg Printer, whose output is open.
     *
     * @param helper the test's helper
     * @param pipe the loader's pipe
     */
    public static void aPipeTakesNothingOutOfTheIncubator(
            GameTestHelper helper, SequencerPipeGameTests.Pipe pipe) {
        var printerPos = new BlockPos(5, 1, 15);
        var printer = EggPrinterFixtures.place(helper, printerPos);
        printer.setItem(EggPrinterMachine.SLOT_EGG_OUTPUT, rexEgg());
        helper.assertValueEqual(
                pipeOut(helper, pipe, printerPos, rexEgg(), true), 1, "eggs out of the printer");

        var incubator = ready(helper, MASTER);
        tick(helper, incubator);
        incubator.setItem(1, new ItemStack(ItemInit.INCUBATED_EGG.get()));
        bulb(incubator, bulbs().get(1));
        // The gauge holds 64 of 100, so 28 of these leaves wait in the slot.
        takeIn(helper, incubator, 64);
        // Last, because it makes room for the leaves.
        container(incubator, containers().get(1));
        var held = new ItemStack[incubator.getContainerSize()];
        for (int slot = 0; slot < held.length; slot++) {
            held[slot] = incubator.getItem(slot).copy();
        }
        for (int slot : List.of(0, 1, SLOT_PLANT_MATTER, SLOT_BULB, SLOT_CONTAINER)) {
            helper.assertFalse(held[slot].isEmpty(), "slot " + slot + " is empty");
            for (BlockPos cell : List.of(MASTER, MASTER.above().west())) {
                for (boolean commit : new boolean[] {false, true}) {
                    helper.assertValueEqual(
                            pipeOut(helper, pipe, cell, held[slot], commit),
                            0,
                            "taken out of slot " + slot);
                }
            }
        }
        for (int slot = 0; slot < held.length; slot++) {
            helper.assertTrue(
                    ItemStack.matches(incubator.getItem(slot), held[slot]),
                    "slot " + slot + " changed to " + incubator.getItem(slot));
        }
        helper.succeed();
    }

    private static int pipeOut(
            GameTestHelper helper,
            SequencerPipeGameTests.Pipe pipe,
            BlockPos cell,
            ItemStack stack,
            boolean commit) {
        return pipe.move(
                helper.getLevel(), helper.absolutePos(cell), stack.copy(), ItemStack.EMPTY, commit);
    }

    private static void clickIn(ServerPlayer player, IncubatorMenu menu, int slot, Item item) {
        menu.setCarried(new ItemStack(item));
        menu.clicked(slot, 0, ContainerInput.PICKUP, player);
    }
}
