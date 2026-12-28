package net.dumbcode.projectnublar.gametest.machine;

import static net.dumbcode.projectnublar.block.entity.EggPrinterMachine.SLOT_BONE_MEAL;
import static net.dumbcode.projectnublar.block.entity.EggPrinterMachine.SLOT_CHIP;
import static net.dumbcode.projectnublar.block.entity.EggPrinterMachine.SLOT_EGG_OUTPUT;
import static net.dumbcode.projectnublar.block.entity.EggPrinterMachine.SLOT_SENSOR;
import static net.dumbcode.projectnublar.block.entity.EggPrinterMachine.SLOT_SYRINGE;
import static net.dumbcode.projectnublar.block.entity.EggPrinterMachine.SLOT_SYRINGE_OUTPUT;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.MASTER;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.animated;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.bothColours;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.build;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.checkDrops;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.chips;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.client;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.compareFrames;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.energy;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.failed;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.finish;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.frame;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.genome;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.issue;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.newClock;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.open;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.pause;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.place;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.plainSyringe;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.prepare;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.printOne;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.progress;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.ray;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.ready;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.reload;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.sendReadings;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.sensor;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.settled;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.stack;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.swap;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.syringe;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.tick;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.tool;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.use;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.EggPrinterMenu;
import net.dumbcode.projectnublar.block.entity.EggPrinterSounds;
import net.dumbcode.projectnublar.block.entity.ProcessorMenu;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.dumbcode.projectnublar.printer.rule.Blend;
import net.dumbcode.projectnublar.printer.rule.EggShow;
import net.dumbcode.projectnublar.printer.rule.PrintState;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.ParticleInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

/** Assembly, printing, poses and menu behaviour on the two loaders. */
public final class EggPrinterGameTests {
    private static final BlockPos SECOND = MASTER.east(5);
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;
    private static final String INCUBATION_PROGRESS = "incubationProgress";

    private EggPrinterGameTests() {
        throw new AssertionError("No instances");
    }

    /** Checks each partial mask and the item spent for each part. */
    public static void thePartsGoOnInAnyOrderAfterTheBase(GameTestHelper helper) {
        build(helper, MASTER, List.of(0, 3, 1, 2));
        build(helper, SECOND, List.of(0, 2, 3, 1));
        helper.succeed();
    }

    /** A loose needle needs a base even on a solid floor. */
    public static void aPartWithNoBaseIsNotPlaced(GameTestHelper helper) {
        var player = makeMenuPlayer(helper, MASTER);
        Item needle = BlockInit.EGG_PRINTER.partItems().get(1).get();
        player.setItemInHand(HAND, new ItemStack(needle));
        use(helper, player, MASTER.below(), Direction.UP);
        helper.assertTrue(
                helper.getBlockState(MASTER).isAir() && helper.getBlockState(MASTER.west()).isAir(),
                "needle placed a cell");
        stack(helper, player.getMainHandItem(), needle, 1);
        build(helper, MASTER, List.of(0, 1));
        helper.succeed();
    }

    /** Compares a base with an assembled printer fed from an identical hopper. */
    public static void anUnfinishedPrinterOpensNoScreenAndTakesNothingFromAHopper(
            GameTestHelper helper) {
        var full = place(helper, SECOND);
        var player = makeMenuPlayer(helper, SECOND);
        open(helper, player, SECOND.west());
        player.closeContainer();
        build(helper, MASTER, List.of(0));
        var base = helper.getBlockEntity(MASTER, EggPrinterBlockEntity.class);
        player = makeMenuPlayer(helper, MASTER);
        use(helper, player, MASTER, Direction.NORTH);
        helper.assertTrue(player.containerMenu == player.inventoryMenu, "open base");
        var first = MachineFrameworkGameTests.placeHopper(helper, MASTER.above(), Direction.DOWN);
        var other = MachineFrameworkGameTests.placeHopper(helper, SECOND.above(), Direction.DOWN);
        first.setItem(0, new ItemStack(Items.BONE_MEAL));
        other.setItem(0, new ItemStack(Items.BONE_MEAL));
        helper.startSequence()
                .thenExecuteAfter(
                        30,
                        () -> {
                            stack(helper, first.getItem(0), Items.BONE_MEAL, 1);
                            helper.assertTrue(
                                    base.isEmpty() && base.boneMeal() == 0, "base took input");
                            helper.assertTrue(
                                    other.isEmpty() && full.boneMeal() == 1,
                                    "control hopper failed");
                        })
                .thenSucceed();
    }

    /** Both creative items build every part and fill the buffer. */
    public static void theCreativePairPlacesAFullPrinter(GameTestHelper helper) {
        var plain = place(helper, MASTER);
        var best =
                EggPrinterFixtures.creative(
                        helper, SECOND, BlockInit.EGG_PRINTER.maxUpgradedItem().get(), 0);
        for (var printer : List.of(plain, best)) {
            helper.assertTrue(printer.isAssembled(), "missing parts");
            energy(helper, printer, 1000);
        }
        helper.assertTrue(plain.isEmpty(), "plain printer has an upgrade");
        stack(helper, best.getItem(SLOT_CHIP), ItemInit.DIAMOND_COMPUTER_CHIP.get(), 1);
        stack(helper, best.getItem(SLOT_SENSOR), ItemInit.LEVELING_SENSOR.get(), 1);
        helper.succeed();
    }

    /** Breaks the second cell and counts the loose items twice. */
    public static void aSurvivalBreakDropsSlotsUpgradesGaugeAndAllFourPartsOnce(
            GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        sensor(printer);
        printer.setItem(SLOT_BONE_MEAL, new ItemStack(Items.BONE_MEAL, 20));
        tick(helper, printer);
        helper.assertValueEqual(printer.boneMeal(), 20, "stored bone meal");
        MachineFrameworkGameTests.breakAs(helper, GameType.SURVIVAL, MASTER.west());
        helper.assertTrue(
                helper.getBlockState(MASTER).isAir() && helper.getBlockState(MASTER.west()).isAir(),
                "cell left after break");
        checkDrops(helper);
        helper.startSequence().thenExecuteAfter(4, () -> checkDrops(helper)).thenSucceed();
    }

    /** The menu and a click on the part install the same upgrades. */
    public static void aChipAndASensorGoInByHandAndBySlot(GameTestHelper helper) {
        var hand = place(helper, MASTER);
        var slots = place(helper, SECOND);
        var player = makeMenuPlayer(helper, MASTER);
        var owner = makeMenuPlayer(helper, SECOND);
        var menu = open(helper, owner, SECOND);
        for (int slot : List.of(SLOT_CHIP, SLOT_SENSOR)) {
            Item item =
                    slot == SLOT_CHIP
                            ? ItemInit.GOLD_COMPUTER_CHIP.get()
                            : ItemInit.LEVELING_SENSOR.get();
            player.setItemInHand(HAND, new ItemStack(item));
            use(helper, player, MASTER.west(), Direction.NORTH);
            menu.setCarried(new ItemStack(item));
            menu.clicked(slot, 0, ContainerInput.PICKUP, owner);
            helper.assertTrue(
                    player.getMainHandItem().isEmpty() && menu.getCarried().isEmpty(),
                    "upgrade not consumed");
            stack(helper, slots.getItem(slot), item, 1);
            stack(helper, hand.getItem(slot), item, 1);
        }
        helper.succeed();
    }

    /** Saves both upgrade stacks and restores their tiers. */
    public static void theSensorAndTheChipSurviveAReload(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        sensor(printer);
        var copy = reload(helper, printer);
        stack(helper, copy.getItem(SLOT_CHIP), ItemInit.DEV_COMPUTER_CHIP.get(), 1);
        stack(helper, copy.getItem(SLOT_SENSOR), ItemInit.LEVELING_SENSOR.get(), 1);
        helper.assertValueEqual(copy.tier(0), 3, "chip tier");
        helper.assertValueEqual(copy.tier(1), 1, "sensor tier");
        helper.succeed();
    }

    /** The repeated upgrade rule also applies to another machine. */
    public static void theSameUpgradeAgainStaysInTheHandAndOpensTheProcessorScreen(
            GameTestHelper helper) {
        var processor = ProcessorFixtures.place(helper, MASTER);
        var player = makeMenuPlayer(helper, MASTER);
        Item chip = ItemInit.IRON_COMPUTER_CHIP.get();
        player.setItemInHand(HAND, new ItemStack(chip, 3));
        use(helper, player, MASTER, Direction.NORTH);
        stack(helper, player.getMainHandItem(), chip, 2);
        helper.assertTrue(player.containerMenu == player.inventoryMenu, "menu at first use");
        use(helper, player, MASTER, Direction.NORTH);
        stack(helper, player.getMainHandItem(), chip, 2);
        helper.assertValueEqual(processor.countItem(chip), 1, "installed chips");
        helper.assertTrue(player.containerMenu instanceof ProcessorMenu, "processor menu closed");
        helper.succeed();
    }

    /** Checks the task's four durations without waiting for a full run. */
    public static void thePrintTimesAreTenEightSixAndFourMinutes(GameTestHelper helper) {
        var printer = place(helper, MASTER);
        int[] times = {12_000, 9600, 7200, 4800};
        int index = 0;
        for (var chip : chips()) {
            printer.setItem(SLOT_CHIP, chip);
            helper.assertValueEqual(
                    printer.tasks().getFirst().currentRunTimeTicks(),
                    times[index++],
                    "print ticks");
        }
        helper.succeed();
    }

    /** At 25 % the printer shows 1200 diamond ticks and needs eight more dev ticks. */
    public static void aPrintAt25PercentNeeds75PercentOfTheNewTime(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        printer.setItem(SLOT_CHIP, ItemStack.EMPTY);
        var registries = helper.getLevel().registryAccess();
        var save = printer.saveWithFullMetadata(registries);
        save.putIntArray("task_progress", new int[] {3000});
        printer.loadWithComponents(
                TagValueInput.create(ProblemReporter.DISCARDING, registries, save));
        printer.queueRolls(new float[] {0.8F});
        printer.setItem(SLOT_CHIP, chips().get(3));
        helper.assertValueEqual(progress(printer), 1200, "diamond ticks");
        printer.setItem(SLOT_CHIP, new ItemStack(ItemInit.DEV_COMPUTER_CHIP.get()));
        helper.assertValueEqual(progress(printer), 3, "two and a half dev ticks");
        for (int i = 0; i < 7; i++) {
            tick(helper, printer);
        }
        helper.assertTrue(printer.getItem(SLOT_EGG_OUTPUT).isEmpty(), "early egg");
        tick(helper, printer);
        stack(helper, printer.getItem(SLOT_EGG_OUTPUT), ItemInit.UNINCUBATED_EGG.get(), 1);
        plainSyringe(helper, printer);
        energy(helper, printer, 1000 - 8 * 58);
        helper.succeed();
    }

    /** One base tick and two diamond ticks give six base ticks, even across a reload. */
    public static void aHundredPrinterChipSwapsAndASaveKeepOnlyPaidWork(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        printer.setItem(SLOT_CHIP, ItemStack.EMPTY);
        tick(helper, printer);
        helper.assertValueEqual(progress(printer), 1, "first base tick");
        var diamond = chips().get(3);
        for (int swap = 0; swap < 100; swap++) {
            printer.setItem(SLOT_CHIP, swap % 2 == 0 ? diamond : ItemStack.EMPTY);
            if (swap == 48) {
                helper.assertValueEqual(progress(printer), 0, "less than half a diamond tick");
                printer = reload(helper, printer);
                tick(helper, printer);
                tick(helper, printer);
            }
        }
        helper.assertValueEqual(progress(printer), 6, "base ticks after the swaps");
        energy(helper, printer, 1000 - 20 - 2 * 58);
        helper.assertTrue(printer.getItem(SLOT_EGG_OUTPUT).isEmpty(), "early egg");
        helper.succeed();
    }

    /** A dev run costs ten paid ticks of 58 FE each. */
    public static void theDevChipPrintsInTenTicksOnOneBuffer(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        for (int i = 1; i < 10; i++) {
            tick(helper, printer);
            helper.assertValueEqual(progress(printer), i, "paid ticks");
            helper.assertTrue(printer.getItem(SLOT_EGG_OUTPUT).isEmpty(), "early egg");
        }
        tick(helper, printer);
        stack(helper, printer.getItem(SLOT_EGG_OUTPUT), ItemInit.UNINCUBATED_EGG.get(), 1);
        energy(helper, printer, 420);
        helper.succeed();
    }

    /** A higher cost on the last paid tick leaves both inputs available for another run. */
    public static void aRaisedBoneMealCostAtTheLastTickUsesNothing(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        printer.setItem(SLOT_BONE_MEAL, new ItemStack(Items.BONE_MEAL, 16));
        var embryo = printer.getItem(SLOT_SYRINGE).copy();
        for (int i = 0; i < 9; i++) {
            tick(helper, printer);
        }
        helper.assertValueEqual(progress(printer), 9, "paid ticks before the change");
        helper.assertValueEqual(printer.boneMeal(), 16, "gauge before the change");
        helper.assertTrue(printer.getItem(SLOT_EGG_OUTPUT).isEmpty(), "early egg");

        var raised = new CommonConfigTestEnvironment("printer.bone_meal_per_egg", 20);
        int original = raised.setup(helper.getLevel());
        try {
            tick(helper, printer);
            helper.assertValueEqual(progress(printer), 0, "ended run");
            helper.assertValueEqual(
                    printer.printState(), PrintState.NEEDS_BONE_MEAL, "state at the last tick");
            tick(helper, printer);
            issue(helper, printer, MachineIssue.NO_INPUT);
            helper.assertValueEqual(printer.boneMeal(), 16, "unspent bone meal");
            helper.assertTrue(ItemStack.matches(printer.getItem(SLOT_SYRINGE), embryo), "embryo");
            helper.assertTrue(printer.getItem(SLOT_EGG_OUTPUT).isEmpty(), "egg produced");
            helper.assertTrue(printer.getItem(SLOT_SYRINGE_OUTPUT).isEmpty(), "syringe returned");

            printer.setItem(SLOT_BONE_MEAL, new ItemStack(Items.BONE_MEAL, 4));
            tick(helper, printer);
            helper.assertValueEqual(printer.boneMeal(), 20, "refill");
            helper.assertValueEqual(progress(printer), 1, "first paid tick after refill");
        } finally {
            raised.teardown(helper.getLevel(), original);
        }
        helper.succeed();
    }

    /** A higher cost in mid print pauses the run, keeps its progress and takes no more power. */
    public static void aRaisedBoneMealCostInMidPrintKeepsTheProgress(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        printer.setItem(SLOT_BONE_MEAL, new ItemStack(Items.BONE_MEAL, 16));
        for (int i = 0; i < 5; i++) {
            tick(helper, printer);
        }
        helper.assertValueEqual(progress(printer), 5, "paid ticks before the change");

        var raised = new CommonConfigTestEnvironment("printer.bone_meal_per_egg", 20);
        int original = raised.setup(helper.getLevel());
        try {
            // The first tick sees the new cost at its edge check, the second one asks the rules.
            tick(helper, printer);
            tick(helper, printer);
            int paid = progress(printer);
            helper.assertValueEqual(paid, 6, "progress at the pause");
            issue(helper, printer, MachineIssue.NO_INPUT);
            int stored = printer.getEnergyStorage().getEnergy();
            tick(helper, printer);
            helper.assertValueEqual(progress(printer), paid, "progress in the pause");
            energy(helper, printer, stored);
            printer.setItem(SLOT_BONE_MEAL, new ItemStack(Items.BONE_MEAL, 4));
            tick(helper, printer);
            helper.assertValueEqual(progress(printer), paid + 1, "the run goes on");
        } finally {
            raised.teardown(helper.getLevel(), original);
        }
        helper.succeed();
    }

    /** The lights of an idle printer follow the printer's own draw key, not the shared one. */
    public static void anIdlePrinterIsLitByItsOwnBaseDraw(GameTestHelper helper) {
        var raised = new CommonConfigTestEnvironment("power.machine_draw.printer.base", 50);
        int original = raised.setup(helper.getLevel());
        try {
            var printer = place(helper, MASTER);
            printer.getEnergyStorage().setEnergy(49);
            tick(helper, printer);
            helper.assertFalse(printer.isPowered(), "lit below one tick of its draw");
            printer.getEnergyStorage().setEnergy(50);
            tick(helper, printer);
            helper.assertTrue(printer.isPowered(), "dark with one tick of its draw");
        } finally {
            raised.teardown(helper.getLevel(), original);
        }
        helper.succeed();
    }

    /** The egg carries the genome and the returned syringe is plain. */
    public static void aPrintMakesTheEggOfTheSyringeAndGivesTheEmptySyringeBack(
            GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        var expected = genome(helper, printer.getItem(SLOT_SYRINGE));
        expected.putDouble(INCUBATION_PROGRESS, 0.0D);
        finish(helper, printer);
        var egg = printer.getItem(SLOT_EGG_OUTPUT);
        stack(helper, egg, ItemInit.UNINCUBATED_EGG.get(), 1);
        var printed = genome(helper, egg);
        helper.assertValueEqual(
                printed.getDoubleOr(INCUBATION_PROGRESS, -1.0D), 0.0D, "incubation progress");
        helper.assertValueEqual(printed, expected, "egg genome");
        helper.assertTrue(printer.getItem(SLOT_SYRINGE).isEmpty(), "unused syringe");
        plainSyringe(helper, printer);
        helper.assertValueEqual(printer.boneMeal(), 14, "bone meal after success");
        helper.succeed();
    }

    /** Bulk intake followed by four complete runs consumes one stack. */
    public static void theGaugeTakesBoneMealAtOnceAndAStackPrintsFourEggs(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 4);
        sensor(printer);
        tick(helper, printer);
        helper.assertValueEqual(printer.boneMeal(), 30, "gauge");
        stack(helper, printer.getItem(SLOT_BONE_MEAL), Items.BONE_MEAL, 34);
        helper.assertTrue(printer.syncsSent() <= 2, "intake updates");
        for (int i = 0; i < 4; i++) {
            printer.getEnergyStorage().setEnergy(1000);
            finish(helper, printer);
            stack(
                    helper,
                    printer.removeItem(SLOT_EGG_OUTPUT, 1),
                    ItemInit.UNINCUBATED_EGG.get(),
                    1);
        }
        helper.assertValueEqual(printer.boneMeal(), 0, "remaining gauge");
        helper.assertTrue(printer.getItem(SLOT_BONE_MEAL).isEmpty(), "remaining bone meal");
        helper.assertTrue(printer.getItem(SLOT_SYRINGE).isEmpty(), "remaining embryos");
        stack(helper, printer.getItem(SLOT_SYRINGE_OUTPUT), ItemInit.SYRINGE.get(), 4);
        helper.succeed();
    }

    /** Counts a failed print again after its chunk has really left memory. */
    public static void aForcedFailureGivesACrackedEggAndTheSyringeAndKeepsTheBoneMeal(
            GameTestHelper helper) {
        var level = helper.getLevel();
        var origin = helper.absolutePos(MASTER);
        // Beyond the six regions west of the tests used by GridMemoryGameTests.
        var chunk = new ChunkPos((origin.getX() >> 4) - 640, origin.getZ() >> 4);
        var pos = new BlockPos(chunk.getBlockX(8), origin.getY(), chunk.getBlockZ(8));
        var old = new EggPrinterBlockEntity[1];
        level.setChunkForced(chunk.x(), chunk.z(), true);
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                level.isPositionTickingWithEntitiesLoaded(chunk.pack()),
                                "chunk not ready"))
                .thenExecute(() -> {
                    try {
                        old[0] = place(level, pos);
                        prepare(old[0], 2);
                        old[0].queueRolls(new float[] {0});
                        finish(helper, old[0]);
                        failed(helper, old[0]);
                    } finally {
                        level.setChunkForced(chunk.x(), chunk.z(), false);
                    }
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                old[0].isRemoved()
                                        && level.getChunkSource().getChunkNow(chunk.x(), chunk.z())
                                                == null,
                                "original printer still loaded"))
                .thenExecute(() -> level.setChunkForced(chunk.x(), chunk.z(), true))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                level.isPositionTickingWithEntitiesLoaded(chunk.pack()),
                                "chunk away"))
                .thenExecute(() -> {
                    try {
                        var copy = (EggPrinterBlockEntity) level.getBlockEntity(pos);
                        helper.assertTrue(copy != null && copy != old[0], "same printer");
                        failed(helper, copy);
                    } finally {
                        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                        level.setChunkForced(chunk.x(), chunk.z(), false);
                    }
                })
                .thenSucceed();
    }

    /** A sensor protects even a zero roll. */
    public static void withASensorTheSameRollPrintsTheEgg(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        sensor(printer);
        printer.queueRolls(new float[] {0});
        finish(helper, printer);
        stack(helper, printer.getItem(SLOT_EGG_OUTPUT), ItemInit.UNINCUBATED_EGG.get(), 1);
        helper.assertValueEqual(printer.boneMeal(), 14, "gauge");
        helper.succeed();
    }

    /** An exhausted queue cannot repeat its last forced failure. */
    public static void afterTheQueuedRollsTheLevelsRandomDecidesAgain(GameTestHelper helper) {
        var printer = place(helper, MASTER);
        printer.queueRolls(new float[] {0.9F, 0});
        helper.assertFalse(printOne(helper, printer), "first roll");
        helper.assertTrue(printOne(helper, printer), "second roll");
        int broken = 0;
        for (int i = 0; i < 256; i++) {
            if (printOne(helper, printer)) {
                broken++;
            }
        }
        helper.assertTrue(broken > 0 && broken < 256, "no variation after the queue");
        helper.succeed();
    }

    /** Replays the same 200 rolls on two machines and checks every result. */
    public static void twoHundredRealPrintsBreakAsTheirRollsSay(GameTestHelper helper) {
        var plain = place(helper, MASTER);
        var safe = place(helper, SECOND);
        sensor(safe);
        Random random = new Random(7);
        float[] rolls = new float[200];
        for (int i = 0; i < rolls.length; i++) {
            rolls[i] = random.nextFloat();
        }
        plain.queueRolls(rolls);
        safe.queueRolls(rolls);
        int broken = 0;
        int eggs = 0;
        for (float roll : rolls) {
            boolean cracked = printOne(helper, plain);
            helper.assertValueEqual(cracked, roll < 0.1, "failure for roll " + roll);
            if (cracked) {
                broken++;
            } else {
                eggs++;
            }
            helper.assertFalse(printOne(helper, safe), "sensor failed");
        }
        helper.assertValueEqual(broken, 16, "failures");
        helper.assertValueEqual(eggs, 184, "eggs");
        helper.succeed();
    }

    /** The output ends motion immediately, before the next rules check sees the refill. */
    public static void atTheTickAPrintEndsTheStateIsDoneOrFailedAndTheNeedleIsOff(
            GameTestHelper helper) {
        var good = ready(helper, MASTER, 2);
        var bad = ready(helper, SECOND, 2);
        bad.queueRolls(new float[] {0});
        for (var printer : List.of(good, bad)) {
            finish(helper, printer);
            var state = printer == good ? PrintState.DONE : PrintState.FAILED;
            checkEnd(helper, printer, state);
            tick(helper, printer);
            checkEnd(helper, printer, state);
            helper.assertValueEqual(printer.boneMeal(), 30, "refilled gauge");
            issue(helper, printer, MachineIssue.OUTPUT_FULL);
        }
        helper.succeed();
    }

    private static void checkEnd(
            GameTestHelper helper, EggPrinterBlockEntity printer, PrintState state) {
        helper.assertValueEqual(printer.printState(), state, "state at end");
        helper.assertFalse(printer.needleBlend().active(), "needle on at end");
    }

    /** Removing the input loses progress before the next work tick. */
    public static void takingTheSyringeOutSetsTheProgressToZero(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        tick(helper, printer);
        helper.assertValueEqual(progress(printer), 1, "before pickup");
        helper.assertTrue(
                ItemStack.matches(printer.removeItem(SLOT_SYRINGE, 1), syringe()), "pickup");
        helper.assertValueEqual(progress(printer), 0, "after pickup");
        helper.succeed();
    }

    /** Even a swap below the normal clock correction threshold starts a fresh clock. */
    public static void anotherSyringeInTheSameTickSetsTheProgressToZero(GameTestHelper helper) {
        var early = ready(helper, MASTER, 1);
        var half = ready(helper, SECOND, 1);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(progress(early), 2, "first run"))
                .thenExecute(() -> swap(helper, early))
                .thenExecuteAfter(1, () -> newClock(helper, early))
                .thenWaitUntil(() -> helper.assertValueEqual(progress(half), 5, "half run"))
                .thenExecute(() -> {
                    swap(helper, half);
                    helper.assertValueEqual(half.platformBlend().valueAtFlip(), -5F, "half rise");
                })
                .thenExecuteAfter(1, () -> newClock(helper, half))
                .thenSucceed();
    }

    /** A waiting second embryo starts from the platform's full drop. */
    public static void aPickupWithTheNextJobReadyLetsThePlatformRiseInTenTicks(
            GameTestHelper helper) {
        var printer = ready(helper, MASTER, 2);
        // The second print ends in this test too, and a chance roll could break its egg.
        printer.queueRolls(new float[] {0.8F, 0.8F});
        finish(helper, printer);
        helper.startSequence()
                .thenExecuteAfter(
                        15,
                        () -> {
                            printer.removeItem(SLOT_EGG_OUTPUT, 1);
                            helper.assertValueEqual(progress(printer), 0, "pickup");
                            helper.assertValueEqual(
                                    printer.platformBlend().valueAtFlip(), 0.5F, "full drop");
                        })
                .thenExecuteAfter(1, () -> newClock(helper, printer))
                .thenExecuteAfter(
                        4,
                        () -> {
                            long now = helper.getLevel().getGameTime();
                            helper.assertTrue(
                                    printer.platformBlend().moving(now), "rise ended early");
                            helper.assertValueEqual(frame(printer, now).dropPx, -4.75F, "halfway");
                        })
                .thenExecuteAfter(
                        5,
                        () -> {
                            long now = helper.getLevel().getGameTime();
                            helper.assertValueEqual(printer.eggShow(), EggShow.READY, "next egg");
                            helper.assertValueEqual(frame(printer, now).dropPx, 0.5F, "end drop");
                            helper.assertValueEqual(
                                    printer.platformBlend().flipGameTime(), now, "new descent");
                        })
                .thenSucceed();
    }

    /** Adding an identical syringe preserves the paid tick. */
    public static void oneSyringeMoreOfTheSameKindKeepsTheProgress(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        tick(helper, printer);
        printer.setItem(SLOT_SYRINGE, printer.getItem(SLOT_SYRINGE).copyWithCount(2));
        helper.assertValueEqual(progress(printer), 1, "progress at count change");
        tick(helper, printer);
        helper.assertValueEqual(progress(printer), 2, "continued print");
        helper.succeed();
    }

    /** A hopper on the second cell cannot fill an upgrade or an output. */
    public static void aHopperPutsInOnlyBoneMealAndTheRightSyringe(GameTestHelper helper) {
        var printer = place(helper, MASTER);
        var hopper =
                MachineFrameworkGameTests.placeHopper(
                        helper, MASTER.west().above(), Direction.DOWN);
        var refused =
                List.of(
                        ItemInit.SYRINGE.get(),
                        ItemInit.LEVELING_SENSOR.get(),
                        ItemInit.IRON_COMPUTER_CHIP.get());
        for (int i = 0; i < refused.size(); i++) {
            hopper.setItem(i, new ItemStack(refused.get(i)));
        }
        hopper.setItem(3, syringe());
        hopper.setItem(4, new ItemStack(Items.BONE_MEAL));
        helper.startSequence()
                .thenExecuteAfter(
                        40,
                        () -> {
                            for (int i = 0; i < refused.size(); i++) {
                                stack(helper, hopper.getItem(i), refused.get(i), 1);
                                helper.assertValueEqual(
                                        printer.countItem(refused.get(i)), i == 0 ? 1 : 0, "sent");
                            }
                            helper.assertTrue(
                                    hopper.getItem(3).isEmpty() && hopper.getItem(4).isEmpty(),
                                    "not sent");
                            helper.assertTrue(
                                    ItemStack.matches(printer.getItem(SLOT_SYRINGE), syringe()),
                                    "embryo");
                            helper.assertValueEqual(printer.boneMeal(), 1, "hopper gauge");
                        })
                .thenSucceed();
    }

    /** Only a paid work tick spends the tier's key. The sensor costs nothing. */
    public static void thePrinterPaysItsKeyOnEachPrintingTick(GameTestHelper helper) {
        var printer = place(helper, MASTER);
        tick(helper, printer);
        energy(helper, printer, 1000);
        prepare(printer, 1);
        int[] costs = {20, 26, 37, 58};
        for (int pass = 0; pass < 2; pass++) {
            int index = 0;
            for (var chip : chips()) {
                printer.setItem(SLOT_CHIP, chip);
                printer.getEnergyStorage().setEnergy(1000);
                tick(helper, printer);
                energy(helper, printer, 1000 - costs[index++]);
            }
            sensor(printer);
        }
        finish(helper, printer);
        int before = printer.getEnergyStorage().getEnergy();
        tick(helper, printer);
        energy(helper, printer, before);
        helper.assertValueEqual(printer.powerDraw(), 0, "draw while waiting");
        helper.succeed();
    }

    /** A power loss holds the work and stops the needle. */
    public static void withNoPowerThePrintKeepsItsProgressAndTheNeedleStops(GameTestHelper helper) {
        var printer = pause(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        40,
                        () -> {
                            helper.assertValueEqual(progress(printer), 2, "held ticks");
                            helper.assertTrue(
                                    printer.isDark() && printer.needleBlend().active(),
                                    "lost paused print");
                            var held = frame(printer, helper.getLevel().getGameTime());
                            helper.assertValueEqual(held.dropPx, -2F, "held rise");
                            helper.assertValueEqual(held.needleXPx, 0F, "needle during rise");
                            issue(helper, printer, MachineIssue.NO_POWER);
                        })
                .thenSucceed();
    }

    /** Losing power after the rise stops the clock and keeps the live needle. */
    public static void aPausedPrintKeepsItsNeedleFlag(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        printer.setItem(SLOT_CHIP, ItemStack.EMPTY);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(progress(printer), 15, "live print"))
                .thenExecute(() -> printer.getEnergyStorage().setEnergy(0))
                .thenWaitUntil(() -> helper.assertFalse(printer.clock(0).running(), "still paid"))
                .thenExecuteAfter(
                        40,
                        () -> {
                            var copy = client(helper, printer);
                            helper.assertTrue(copy.needleBlend().active(), "needle flag cleared");
                            helper.assertValueEqual(copy.clock(0).ticksAtEdge(), 15, "paid ticks");
                            var held = frame(copy, helper.getLevel().getGameTime());
                            helper.assertTrue(held.needleXPx < 0 && held.railZPx < 0, "centred");
                            helper.assertValueEqual(held.eggCutPx, 0.015625F, "first layer");
                            var removed = printer.removeItem(SLOT_SYRINGE, 1);
                            helper.assertTrue(ItemStack.matches(removed, syringe()), "input");
                            helper.assertTrue(printer.getItem(SLOT_SYRINGE).isEmpty(), "slot");
                            helper.assertValueEqual(
                                    printer.platformBlend().valueAtFlip(), held.dropPx, "cancel");
                        })
                .thenSucceed();
    }

    /** The menu sees the framework's latest power bit even without an inventory change. */
    public static void theStateFollowsThePowerWithNoSlotChange(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        var menu = open(helper, makeMenuPlayer(helper, MASTER), MASTER);
        tick(helper, printer);
        state(helper, menu, PrintState.PRINTING);
        printer.getEnergyStorage().setEnergy(0);
        for (int i = 0; i < 20; i++) {
            tick(helper, printer);
        }
        state(helper, menu, PrintState.NO_POWER);
        printer.getEnergyStorage().setEnergy(1000);
        tick(helper, printer);
        state(helper, menu, PrintState.PRINTING);
        helper.succeed();
    }

    private static void state(GameTestHelper helper, EggPrinterMenu menu, PrintState expected) {
        var printer = (EggPrinterBlockEntity) menu.machine();
        helper.assertValueEqual(printer.printState(), expected, "server state");
        helper.assertValueEqual(menu.printState(), expected, "menu state");
    }

    /** Walks the state table through both outputs and an outage. */
    public static void eachStateOfTheTableShowsOnARealMachine(GameTestHelper helper) {
        var printer = place(helper, MASTER);
        var menu = open(helper, makeMenuPlayer(helper, MASTER), MASTER);
        tick(helper, printer);
        state(helper, menu, PrintState.IDLE);
        printer.setItem(SLOT_SYRINGE, syringe());
        tick(helper, printer);
        state(helper, menu, PrintState.NEEDS_BONE_MEAL);
        printer.removeItem(SLOT_SYRINGE, 1);
        printer.setItem(SLOT_BONE_MEAL, new ItemStack(Items.BONE_MEAL, 64));
        tick(helper, printer);
        state(helper, menu, PrintState.NEEDS_SYRINGE);
        prepare(printer, 2);
        printer.setItem(SLOT_SYRINGE_OUTPUT, new ItemStack(Items.STICK));
        tick(helper, printer);
        state(helper, menu, PrintState.OUTPUT_FULL);
        printer.removeItem(SLOT_SYRINGE_OUTPUT, 1);
        tick(helper, printer);
        state(helper, menu, PrintState.PRINTING);
        printer.getEnergyStorage().setEnergy(0);
        for (int i = 0; i < 20; i++) {
            tick(helper, printer);
        }
        state(helper, menu, PrintState.NO_POWER);
        printer.getEnergyStorage().setEnergy(1000);
        finish(helper, printer);
        state(helper, menu, PrintState.DONE);
        printer.removeItem(SLOT_EGG_OUTPUT, 1);
        printer.queueRolls(new float[] {0});
        finish(helper, printer);
        state(helper, menu, PrintState.FAILED);
        helper.succeed();
    }

    /** A machine waiting for its first job has no fault. */
    public static void anEmptyPrinterRaisesNoFault(GameTestHelper helper) {
        var printer = place(helper, MASTER);
        tick(helper, printer);
        helper.assertValueEqual(printer.issueMask(), 0, "empty");
        printer.setItem(SLOT_BONE_MEAL, new ItemStack(Items.BONE_MEAL));
        tick(helper, printer);
        helper.assertValueEqual(printer.issueMask(), 0, "only bone meal");
        helper.succeed();
    }

    /** The syringe is the main input for the missing ingredient fault. */
    public static void aSyringeWithNoBoneMealRaisesNoInput(GameTestHelper helper) {
        var printer = place(helper, MASTER);
        printer.setItem(SLOT_SYRINGE, syringe());
        tick(helper, printer);
        issue(helper, printer, MachineIssue.NO_INPUT);
        helper.assertValueEqual(printer.printState(), PrintState.NEEDS_BONE_MEAL, "missing input");
        helper.succeed();
    }

    /** A waiting embryo cannot hide a failed print. */
    public static void aBrokenEggShowsPrintFailedAlsoWithASyringeWaiting(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 2);
        printer.queueRolls(new float[] {0});
        finish(helper, printer);
        tick(helper, printer);
        issue(helper, printer, MachineIssue.OUTPUT_FULL);
        helper.assertValueEqual(printer.printState(), PrintState.FAILED, "fault priority");
        helper.assertValueEqual(printer.eggShow(), EggShow.NONE, "broken shell visible");
        helper.assertTrue(printer.eggSpecies() == null, "broken shell species");
        helper.succeed();
    }

    /** The shell bits have the look of the species from the server's own record. */
    public static void aFailedPrintThrowsTheShellOfItsSpecies(GameTestHelper helper) {
        var bits = failedPrintBits(helper, EntityInit.VELOCIRAPTOR.get());
        helper.assertValueEqual(
                String.valueOf(bits.getItem().get(DataComponents.ITEM_MODEL)),
                "projectnublar:egg/velociraptor_shell",
                "shell bits");
        helper.succeed();
    }

    /** A failed Dilophosaurus print uses its own colour on the Velociraptor shell. */
    public static void aBrokenPrintSendsBitsWithTheTintOfItsSpecies(GameTestHelper helper) {
        var bits = failedPrintBits(helper, EntityInit.DILOPHOSAURUS.get());
        helper.assertTrue(bits.getType() == ParticleInit.EGG_SHELL_BIT.get(), "bit type");
        var data = bits.getItem().get(DataComponents.CUSTOM_MODEL_DATA);
        helper.assertTrue(
                data != null && data.colors().equals(List.of(0xD8E8DC)),
                "Dilophosaurus shell tint in " + data);
        helper.succeed();
    }

    private static ItemParticleOption failedPrintBits(
            GameTestHelper helper, EntityType<?> species) {
        var player = makeMenuPlayer(helper, MASTER);
        var players = helper.getLevel().players();
        var printer = ready(helper, MASTER, 1);
        printer.setItem(SLOT_SYRINGE, EggPrinterMachine.embryoSyringe(species));
        printer.queueRolls(new float[] {0});
        players.add(player);
        try {
            finish(helper, printer);
        } finally {
            players.remove(player);
        }
        stack(helper, printer.getItem(SLOT_EGG_OUTPUT), ItemInit.CRACKED_ARTIFICIAL_EGG.get(), 1);
        List<ItemParticleOption> bits = new ArrayList<>();
        var connection = (MachineFrameworkGameTests.RecordingPacketListener) player.connection;
        for (var packet : connection.sent()) {
            // Other tests can send bits to the same player. Take only this printer's burst.
            if (packet instanceof ClientboundLevelParticlesPacket burst
                    && burst.getParticle() instanceof ItemParticleOption shell
                    && printer.getBlockPos()
                            .closerToCenterThan(
                                    new Vec3(burst.getX(), burst.getY(), burst.getZ()), 1.5)) {
                bits.add(shell);
            }
        }
        helper.assertValueEqual(bits.size(), 1, "shell bursts");
        return bits.getFirst();
    }

    /** Checks a non-default value of every printer field on a fresh client. */
    public static void theUpdateTagRoundTripKeepsEveryRenderedField(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        sensor(printer);
        bothColours(helper, printer);
        open(helper, makeMenuPlayer(helper, MASTER), MASTER);
        tick(helper, printer);
        var copy = client(helper, printer);
        helper.assertValueEqual(copy.eggShow(), EggShow.PRINTING, "egg kind");
        helper.assertTrue(copy.eggSpecies() == EntityInit.TYRANNOSAURUS_REX.get(), "egg type");
        helper.assertTrue(copy.isEmpty(), "inventory sent to client");
        helper.succeed();
    }

    /** The lit block model takes over when the printer finishes powering up. */
    public static void aPoweredIdlePrinterShowsItsLitIdleModel(GameTestHelper helper) {
        var printer = place(helper, MASTER);
        helper.startSequence()
                .thenExecuteAfter(5, () -> animated(helper, printer))
                .thenExecuteAfter(15, () -> checkLitModel(helper, printer))
                .thenSucceed();
    }

    private static void checkLitModel(GameTestHelper helper, EggPrinterBlockEntity printer) {
        var state = printer.getBlockState();
        helper.assertFalse(state.getValue(MachineBlock.ANIMATED), "idle renderer still on");
        helper.assertTrue(state.getValue(MachineBlock.POWERED), "unlit idle model");
    }

    /** A stalled print goes dark and sends one puff at the loss and two more in 20 ticks. */
    public static void aPrinterWithNoPowerIsDarkAndPuffsSmoke(GameTestHelper helper) {
        var player = makeMenuPlayer(helper, MASTER);
        var players = helper.getLevel().players();
        EggPrinterBlockEntity printer;
        players.add(player);
        try {
            printer = pause(helper);
        } finally {
            players.remove(player);
        }
        helper.assertTrue(printer.isDark(), "stalled printer still lit");
        var master = printer.getBlockPos();
        helper.assertValueEqual(puffs(player, master), 1, "puffs at power loss");

        // Take the player off the recipient list before any further assertion can fail.
        int[] counts = new int[3];
        helper.startSequence()
                .thenExecuteAfter(9, () -> counts[0] = puffs(player, master))
                .thenExecuteAfter(1, () -> counts[1] = puffs(player, master))
                .thenExecuteAfter(9, () -> counts[2] = puffs(player, master))
                .thenExecuteAfter(1, () -> players.remove(player))
                .thenExecute(() -> checkPuffs(helper, printer, player, counts))
                .thenSucceed();
        players.add(player);
    }

    private static void checkPuffs(
            GameTestHelper helper,
            EggPrinterBlockEntity printer,
            ServerPlayer player,
            int[] counts) {
        helper.assertValueEqual(counts[0], 1, "puffs at tick 9");
        helper.assertValueEqual(counts[1], 2, "puffs at tick 10");
        helper.assertValueEqual(counts[2], 2, "puffs at tick 19");
        helper.assertValueEqual(puffs(player, printer.getBlockPos()), 3, "puffs at tick 20");
        helper.assertTrue(printer.isDark(), "printer lit after last puff");
    }

    private static int puffs(ServerPlayer player, BlockPos master) {
        var connection = (MachineFrameworkGameTests.RecordingPacketListener) player.connection;
        int count = 0;
        for (var packet : connection.sent()) {
            // Other tests can send smoke to the same player. Count only this printer's puffs.
            if (packet instanceof ClientboundLevelParticlesPacket puff
                    && puff.getParticle() == ParticleTypes.LARGE_SMOKE
                    && EggPrinterFixtures.smokesBeside(puff, master)) {
                count++;
            }
        }
        return count;
    }

    /** Each loss of idle power plays one sound, including a second loss after a refill. */
    public static void thePrinterPlaysItsPowerDownOnEachPowerLoss(GameTestHelper helper) {
        var printer = place(helper, MASTER);
        tick(helper, printer);
        helper.assertTrue(printer.isPowered(), "no initial charge");
        helper.assertValueEqual(printer.powerDownSounds(), 0, "power-up");
        for (int loss = 1; loss <= 2; loss++) {
            printer.getEnergyStorage().setEnergy(0);
            tick(helper, printer);
            helper.assertFalse(printer.isPowered(), "still powered");
            helper.assertValueEqual(printer.powerDownSounds(), loss, "idle loss");
            tick(helper, printer);
            helper.assertValueEqual(printer.powerDownSounds(), loss, "steady outage");
            printer.getEnergyStorage().setEnergy(1000);
            tick(helper, printer);
            helper.assertTrue(printer.isPowered(), "refill ignored");
            helper.assertValueEqual(printer.powerDownSounds(), loss, "refill");
        }
        helper.succeed();
    }

    /** A waiting egg holds the renderer while only the power change asks for ticks. */
    public static void aPowerChangeWhileAnEggWaitsStillGetsItsTicks(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        int[] checks = new int[1];
        helper.startSequence()
                .thenExecuteAfter(80, () -> checks[0] = waitingChecks(helper, printer))
                .thenExecuteAfter(
                        20,
                        () -> {
                            helper.assertValueEqual(printer.edgeChecks(), checks[0], "idle checks");
                            printer.getEnergyStorage().setEnergy(0);
                        })
                .thenExecuteAfter(16, () -> checks[0] = shutdownChecks(helper, printer, checks[0]))
                .thenExecuteAfter(
                        40,
                        () -> {
                            helper.assertValueEqual(printer.edgeChecks(), checks[0], "late checks");
                            helper.assertValueEqual(printer.eggShow(), EggShow.READY, "lost egg");
                            animated(helper, printer);
                        })
                .thenSucceed();
    }

    private static int waitingChecks(GameTestHelper helper, EggPrinterBlockEntity printer) {
        helper.assertValueEqual(printer.eggShow(), EggShow.READY, "waiting egg");
        energy(helper, printer, 420);
        helper.assertTrue(printer.isPowered(), "buffer empty");
        animated(helper, printer);
        return printer.edgeChecks();
    }

    private static int shutdownChecks(
            GameTestHelper helper, EggPrinterBlockEntity printer, int before) {
        int delta = printer.edgeChecks() - before;
        helper.assertTrue(delta == 14 || delta == 15, "shutdown checks " + delta);
        helper.assertFalse(printer.isPowered(), "shutdown missed");
        return printer.edgeChecks();
    }

    /** A settled printer sends no updates. */
    public static void anIdlePrinterSendsNoSync(GameTestHelper helper) {
        var printer = place(helper, MASTER);
        int[] sent = new int[1];
        helper.startSequence()
                .thenExecuteAfter(20, () -> sent[0] = printer.syncsSent())
                .thenExecuteAfter(
                        100,
                        () -> helper.assertValueEqual(printer.syncsSent(), sent[0], "idle updates"))
                .thenSucceed();
    }

    /** A generator keeps the run going with no progress packets. */
    public static void aPrintingPrinterSendsNoSyncBetweenItsEdges(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        printer.setItem(SLOT_CHIP, ItemStack.EMPTY);
        MachineFrameworkGameTests.placeCreativeGenerator(helper, MASTER);
        int[] before = new int[2];
        helper.startSequence()
                .thenExecuteAfter(
                        40,
                        () -> {
                            before[0] = printer.syncsSent();
                            before[1] = progress(printer);
                        })
                .thenExecuteAfter(
                        200,
                        () -> {
                            helper.assertValueEqual(
                                    progress(printer), before[1] + 200, "printing ticks");
                            helper.assertTrue(
                                    printer.syncsSent() - before[0] <= 2, "progress syncs");
                        })
                .thenSucceed();
    }

    /** A hopper can take the egg, but a failed transfer must leave the waiting pose alone. */
    public static void aFullHopperUnderAWaitingEggSendsNoSync(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        finish(helper, printer);
        printer.removeItem(SLOT_SYRINGE_OUTPUT, 1);
        var egg = printer.getItem(SLOT_EGG_OUTPUT).copy();
        var hopper = MachineFrameworkGameTests.placeHopper(helper, MASTER.below(), Direction.EAST);
        for (int slot = 0; slot < 4; slot++) {
            hopper.setItem(slot, new ItemStack(Items.COBBLESTONE));
        }
        int[] sent = new int[1];
        int[] checks = new int[1];
        Blend[] waiting = new Blend[1];
        helper.startSequence()
                .thenWaitUntil(
                        () -> helper.assertTrue(ItemStack.matches(hopper.getItem(4), egg), "pull"))
                .thenExecute(() -> {
                    helper.assertTrue(
                            printer.getItem(SLOT_EGG_OUTPUT).isEmpty(), "egg left behind");
                    printer.setItem(SLOT_EGG_OUTPUT, hopper.removeItem(4, 1));
                    hopper.setItem(4, new ItemStack(Items.COBBLESTONE));
                })
                .thenExecuteAfter(
                        80,
                        () -> {
                            sent[0] = printer.syncsSent();
                            waiting[0] = printer.platformBlend();
                        })
                .thenExecuteAfter(
                        40,
                        () -> {
                            helper.assertValueEqual(printer.syncsSent(), sent[0], "blocked pull");
                            helper.assertValueEqual(
                                    printer.platformBlend(), waiting[0], "platform");
                            helper.assertTrue(
                                    ItemStack.matches(printer.getItem(SLOT_EGG_OUTPUT), egg),
                                    "missing egg");
                            for (int slot = 0; slot < 5; slot++) {
                                stack(helper, hopper.getItem(slot), Items.COBBLESTONE, 1);
                                // A completely full hopper stops trying to pull.
                                hopper.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
                            }
                        })
                .thenExecuteAfter(2, () -> checks[0] = printer.edgeChecks())
                .thenExecuteAfter(
                        10,
                        () ->
                                helper.assertValueEqual(
                                        printer.edgeChecks(), checks[0], "extra motion checks"))
                .thenSucceed();
    }

    /** The held egg needs the renderer but no tick after all motion ends. */
    public static void aWaitingEggHoldsThePoseWithNoTickWork(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        finish(helper, printer);
        int[] before = new int[2];
        helper.startSequence()
                .thenExecuteAfter(
                        80,
                        () -> {
                            animated(helper, printer);
                            before[0] = printer.edgeChecks();
                            before[1] = printer.syncsSent();
                        })
                .thenExecuteAfter(
                        100,
                        () -> {
                            animated(helper, printer);
                            helper.assertValueEqual(
                                    printer.edgeChecks(), before[0], "steady checks");
                            helper.assertValueEqual(printer.syncsSent(), before[1], "steady syncs");
                            printer.removeItem(SLOT_EGG_OUTPUT, 1);
                        })
                .thenExecuteAfter(
                        14,
                        () ->
                                helper.assertFalse(
                                        printer.getBlockState().getValue(MachineBlock.ANIMATED),
                                        "renderer still on"))
                .thenSucceed();
    }

    /** The screen sleeps while open and checks edges again through the closing swing. */
    public static void aScreenThatStaysOpenAsksForNoTick(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        finish(helper, printer);
        var player = makeMenuPlayer(helper, MASTER);
        int[] checks = new int[1];
        helper.startSequence()
                .thenExecuteAfter(80, () -> open(helper, player, MASTER))
                .thenExecuteAfter(15, () -> checks[0] = printer.edgeChecks())
                .thenExecuteAfter(
                        100,
                        () -> {
                            animated(helper, printer);
                            helper.assertTrue(printer.screenOpen(), "menu closed");
                            helper.assertValueEqual(printer.edgeChecks(), checks[0], "steady open");
                            player.closeContainer();
                        })
                .thenExecuteAfter(
                        10,
                        () ->
                                helper.assertTrue(
                                        printer.edgeChecks() >= checks[0] + 5,
                                        "missing closing ticks"))
                .thenExecuteAfter(5, () -> checks[0] = printer.edgeChecks())
                .thenExecuteAfter(
                        100,
                        () -> {
                            animated(helper, printer);
                            helper.assertValueEqual(
                                    printer.edgeChecks(), checks[0], "steady closed");
                        })
                .thenSucceed();
    }

    /** Only changing bone meal leaves the stopped clock alone. */
    public static void aSlotChangeWithNoSyringeRestartsNothing(GameTestHelper helper) {
        var printer = place(helper, MASTER);
        int[] sent = new int[1];
        RunClock[] before = new RunClock[1];
        helper.startSequence()
                .thenExecuteAfter(
                        20,
                        () -> {
                            sent[0] = printer.syncsSent();
                            before[0] = client(helper, printer).clock(0);
                            printer.setItem(SLOT_BONE_MEAL, new ItemStack(Items.BONE_MEAL, 10));
                        })
                .thenExecuteAfter(
                        1,
                        () -> printer.setItem(SLOT_BONE_MEAL, new ItemStack(Items.BONE_MEAL, 25)))
                .thenExecuteAfter(
                        10,
                        () -> {
                            helper.assertValueEqual(
                                    client(helper, printer).clock(0), before[0], "empty clock");
                            helper.assertValueEqual(
                                    printer.syncsSent(), sent[0], "bone meal updates");
                        })
                .thenSucceed();
    }

    /** Each change plays its own event once. The client alone plays the print loop. */
    public static void eachPrinterStatePlaysItsOwnSoundEvent(GameTestHelper helper) {
        var printer = place(helper, SECOND);
        checkScreenSounds(helper, printer);
        checkPrintSounds(helper, printer);

        var stalled = pause(helper);
        helper.assertValueEqual(stalled.powerDownSounds(), 1, "empty buffer");
        tick(helper, stalled);
        helper.assertValueEqual(soundCount(stalled), 2, "only start and power-down");
        helper.succeed();
    }

    private static void checkScreenSounds(GameTestHelper helper, EggPrinterBlockEntity printer) {
        var player = makeMenuPlayer(helper, SECOND);
        tick(helper, printer);
        helper.assertValueEqual(soundCount(printer), 0, "sounds at idle");
        open(helper, player, SECOND);
        helper.assertValueEqual(printer.lidOpenSounds(), 0, "open sound before the lid moves");
        tick(helper, printer);
        helper.assertValueEqual(printer.lidOpenSounds(), 1, "screen opens");
        player.closeContainer();
        helper.assertValueEqual(printer.lidCloseSounds(), 0, "close sound before the lid moves");
        tick(helper, printer);
        helper.assertValueEqual(printer.lidCloseSounds(), 1, "screen closes");
        helper.assertValueEqual(soundCount(printer), 2, "screen sounds");
    }

    private static void checkPrintSounds(GameTestHelper helper, EggPrinterBlockEntity printer) {
        prepare(printer, 1);
        helper.assertValueEqual(soundCount(printer), 2, "sounds before the first paid tick");
        printer.queueRolls(new float[] {0.8F, 0.8F, 0});
        tick(helper, printer);
        helper.assertValueEqual(printer.startSounds(), 1, "first paid tick");
        helper.assertTrue(printer.isActive(), "print loop inactive");
        var loop = printer.definition().sounds().loop();
        helper.assertTrue(loop != null, "missing print loop");
        helper.assertValueEqual(loop.get().location(), EggPrinterSounds.PRINT_ID, "print loop");
        tick(helper, printer);
        helper.assertValueEqual(soundCount(printer), 3, "sounds after a steady work tick");

        finish(helper, printer);
        helper.assertValueEqual(printer.finishedSounds(), 1, "first good print");
        helper.assertValueEqual(printer.lidOpenSounds(), 2, "egg starts to wait");
        tick(helper, printer);
        helper.assertValueEqual(soundCount(printer), 5, "sounds while the egg waits");
        var player = makeMenuPlayer(helper, SECOND);
        open(helper, player, SECOND);
        tick(helper, printer);
        player.closeContainer();
        tick(helper, printer);
        helper.assertValueEqual(soundCount(printer), 5, "lid stays open for the egg");

        printer.removeItem(SLOT_EGG_OUTPUT, 1);
        printer.removeItem(SLOT_SYRINGE_OUTPUT, 1);
        tick(helper, printer);
        helper.assertValueEqual(printer.lidCloseSounds(), 2, "egg taken");
        helper.assertFalse(printOne(helper, printer), "second egg broke");
        helper.assertValueEqual(printer.finishedSounds(), 2, "second good print");
        helper.assertValueEqual(printer.eggBreakSounds(), 0, "break sound on a good print");
        tick(helper, printer);
        helper.assertTrue(printOne(helper, printer), "forced failure produced an egg");
        tick(helper, printer);
        helper.assertValueEqual(printer.eggBreakSounds(), 1, "broken egg");
        helper.assertValueEqual(printer.finishedSounds(), 2, "finish sound on a failure");
        helper.assertValueEqual(printer.startSounds(), 3, "work starts");
        helper.assertValueEqual(printer.lidOpenSounds(), 3, "lid opened for a cracked egg");
        helper.assertValueEqual(printer.lidCloseSounds(), 3, "lid closes after pickup");
        helper.assertValueEqual(printer.printSounds(), 0, "server played the client loop");
        helper.assertValueEqual(printer.powerDownSounds(), 0, "power still available");
    }

    private static int soundCount(EggPrinterBlockEntity printer) {
        return printer.startSounds()
                + printer.printSounds()
                + printer.finishedSounds()
                + printer.eggBreakSounds()
                + printer.lidOpenSounds()
                + printer.lidCloseSounds()
                + printer.powerDownSounds();
    }

    /** A loaded egg holds the lid open without a new lid sound. */
    public static void aReloadedPrinterWithAWaitingEggPlaysNoLidSound(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        finish(helper, printer);
        helper.assertValueEqual(printer.lidOpenSounds(), 1, "lid opened for the egg");
        var copy = reload(helper, printer);
        tick(helper, copy);
        helper.assertTrue(copy.lidBlend().active(), "closed lid after load");
        helper.assertValueEqual(copy.lidOpenSounds(), 0, "open sound on load");
        helper.assertValueEqual(copy.lidCloseSounds(), 0, "close sound on load");
        copy.removeItem(SLOT_EGG_OUTPUT, 1);
        tick(helper, copy);
        helper.assertValueEqual(copy.lidCloseSounds(), 1, "first close after load");
        helper.succeed();
    }

    /** A powered print resumes without a second start event. */
    public static void aReloadedPrintPlaysNoStartSound(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        tick(helper, printer);
        tick(helper, printer);
        helper.assertValueEqual(progress(printer), 2, "paid ticks before load");
        helper.assertValueEqual(printer.startSounds(), 1, "start before load");
        var copy = reload(helper, printer);
        tick(helper, copy);
        helper.assertValueEqual(progress(copy), 3, "paid ticks after load");
        helper.assertTrue(copy.isActive(), "print did not resume");
        helper.assertValueEqual(copy.startSounds(), 0, "start on load");
        helper.succeed();
    }

    /** The lid opens for a viewer or a good egg. */
    public static void theLidStateFollowsTheScreenAndTheEgg(GameTestHelper helper) {
        var printer = place(helper, MASTER);
        var player = makeMenuPlayer(helper, MASTER);
        tick(helper, printer);
        helper.assertFalse(printer.lidBlend().active(), "open at idle");
        open(helper, player, MASTER);
        tick(helper, printer);
        helper.assertTrue(printer.lidBlend().active(), "closed on viewer");
        player.closeContainer();
        tick(helper, printer);
        helper.assertFalse(printer.lidBlend().active(), "open after close");
        prepare(printer, 1);
        finish(helper, printer);
        helper.assertTrue(printer.lidBlend().active(), "closed on egg");
        printer.removeItem(SLOT_EGG_OUTPUT, 1);
        tick(helper, printer);
        helper.assertFalse(printer.lidBlend().active(), "open after pickup");
        helper.succeed();
    }

    /** A shorter egg descends with the platform while the output keeps it active. */
    public static void thePlatformBlendStartsAgainWhenAPrintEnds(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        printer.setItem(
                SLOT_SYRINGE, EggPrinterMachine.embryoSyringe(EntityInit.TRICERATOPS.get()));
        finish(helper, printer);
        var end = printer.platformBlend();
        long now = helper.getLevel().getGameTime();
        helper.assertTrue(end.active() && end.moving(now), "no new descent");
        helper.assertValueEqual(end.flipGameTime(), now, "finish tick");
        helper.assertTrue(Math.abs(end.valueAtFlip() + 0.1F) < 0.00001F, "last layer");
        var copy = client(helper, printer);
        helper.assertValueEqual(frame(copy, now).eggCutPx, 9.9F, "Triceratops egg height");
        helper.assertTrue(Math.abs(frame(copy, now).dropPx + 0.1F) < 0.00001F, "start of descent");
        helper.assertTrue(Math.abs(frame(copy, now + 5).dropPx - 0.2F) < 0.00001F, "halfway");
        helper.assertValueEqual(frame(copy, now + 10).dropPx, 0.5F, "end of descent");
        helper.succeed();
    }

    /** Both outcomes hold the platform down. Only the good egg opens the lid. */
    public static void thePlatformStaysDownForAnEggAndForACrackedEgg(GameTestHelper helper) {
        var good = ready(helper, MASTER, 1);
        var bad = ready(helper, SECOND, 1);
        bad.queueRolls(new float[] {0});
        finish(helper, good);
        finish(helper, bad);
        helper.startSequence()
                .thenExecuteAfter(
                        80,
                        () -> {
                            for (var printer : List.of(good, bad)) {
                                helper.assertValueEqual(
                                        frame(printer, helper.getLevel().getGameTime()).dropPx,
                                        0.5F,
                                        "drop");
                                helper.assertValueEqual(
                                        printer.lidBlend().active(), printer == good, "lid");
                            }
                            helper.assertValueEqual(good.eggShow(), EggShow.READY, "egg");
                            helper.assertTrue(
                                    good.eggSpecies() == EntityInit.TYRANNOSAURUS_REX.get(),
                                    "species");
                        })
                .thenSucceed();
    }

    /** An empty platform returns from a full drop in ten ticks. */
    public static void aTakenEggLetsThePlatformRiseFromWhereItIs(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        finish(helper, printer);
        helper.startSequence()
                .thenExecuteAfter(
                        15,
                        () -> {
                            printer.removeItem(SLOT_EGG_OUTPUT, 1);
                            helper.assertValueEqual(
                                    printer.platformBlend().valueAtFlip(), 0.5F, "pickup drop");
                        })
                .thenExecuteAfter(
                        5,
                        () ->
                                helper.assertValueEqual(
                                        frame(printer, helper.getLevel().getGameTime()).dropPx,
                                        0.25F,
                                        "mid rise"))
                .thenExecuteAfter(
                        5,
                        () -> {
                            helper.assertValueEqual(
                                    frame(printer, helper.getLevel().getGameTime()).dropPx,
                                    0F,
                                    "up");
                            helper.assertValueEqual(printer.eggShow(), EggShow.GHOST, "ghost");
                        })
                .thenSucceed();
    }

    /** Reversing a moving lid starts from the current angle. */
    public static void aFlipInAMovingBlendKeepsItsValue(GameTestHelper helper) {
        var printer = place(helper, MASTER);
        var player = makeMenuPlayer(helper, MASTER);
        tick(helper, printer);
        open(helper, player, MASTER);
        tick(helper, printer);
        helper.startSequence()
                .thenExecuteAfter(
                        4,
                        () -> {
                            long now = helper.getLevel().getGameTime();
                            float angle = frame(printer, now).lidDegrees;
                            helper.assertTrue(angle > 0 && angle < 60, "lid at rest");
                            player.closeContainer();
                            tick(helper, printer);
                            helper.assertFalse(printer.lidBlend().active(), "not closing");
                            helper.assertValueEqual(
                                    frame(printer, now).lidDegrees, angle, "angle at flip");
                        })
                .thenSucceed();
    }

    /** A half-built machine never shows a ghost. */
    public static void anUnfinishedPrinterShowsNoGhost(GameTestHelper helper) {
        build(helper, MASTER, List.of(0));
        build(helper, SECOND, List.of(0, 3, 1));
        for (var pos : List.of(MASTER, SECOND)) {
            var printer = helper.getBlockEntity(pos, EggPrinterBlockEntity.class);
            tick(helper, printer);
            helper.assertValueEqual(printer.eggShow(), EggShow.NONE, "unfinished egg");
        }
        helper.succeed();
    }

    /** A saved outage keeps its paid progress and settles without replaying motion. */
    public static void aPausedPrintComesBackPausedAfterAReload(GameTestHelper helper) {
        var copy = reload(helper, pause(helper));
        tick(helper, copy);
        settled(helper, copy);
        helper.startSequence()
                .thenExecuteAfter(
                        200,
                        () -> {
                            issue(helper, copy, MachineIssue.NO_POWER);
                            helper.assertValueEqual(progress(copy), 2, "paused progress");
                            helper.assertTrue(
                                    copy.needleBlend().active() && !copy.clock(0).running(),
                                    "paused needle");
                            helper.assertValueEqual(
                                    frame(copy, helper.getLevel().getGameTime()).dropPx,
                                    -10F,
                                    "settled raised platform");
                            helper.assertTrue(copy.syncsSent() <= 1, "repeat updates after load");
                            settled(helper, copy);
                        })
                .thenSucceed();
    }

    /** A powered reload adds its first paid tick to the saved progress. */
    public static void aPoweredPrintGoesOnAfterAReload(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        tick(helper, printer);
        tick(helper, printer);
        var copy = reload(helper, printer);
        tick(helper, copy);
        helper.assertValueEqual(progress(copy), 3, "resumed progress");
        helper.assertTrue(copy.clock(0).running() && copy.needleBlend().active(), "no motion");
        settled(helper, copy);
        helper.succeed();
    }

    /** Two frame rates agree bit for bit before and after each change of the synced pose. */
    public static void twoClientCopiesGiveTheSameFramesAtThirtyAnd144FramesPerSecond(
            GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        printer.setItem(SLOT_CHIP, ItemStack.EMPTY);
        var player = makeMenuPlayer(helper, MASTER);
        helper.startSequence()
                .thenExecuteAfter(
                        15,
                        () -> {
                            helper.assertTrue(printer.clock(0).running(), "print not running");
                            compareFrames(helper, printer);
                            printer.getEnergyStorage().setEnergy(0);
                        })
                .thenExecuteAfter(
                        20,
                        () -> {
                            helper.assertFalse(printer.clock(0).running(), "print still running");
                            compareFrames(helper, printer);
                            open(helper, player, MASTER);
                        })
                .thenExecuteAfter(
                        5,
                        () -> {
                            helper.assertTrue(
                                    printer.lidBlend().moving(helper.getLevel().getGameTime()),
                                    "lid still");
                            player.closeContainer();
                            tick(helper, printer);
                            compareFrames(helper, printer);
                            var copy = reload(helper, printer);
                            tick(helper, copy);
                            compareFrames(helper, copy);
                        })
                .thenSucceed();
    }

    /** A ray through each window colours the glass from either cell. */
    public static void aDyeOnTheLidWindowColoursOnlyTheGlass(GameTestHelper helper) {
        surfaces(helper, 0.25, new MachineDye(null, DyeColor.RED));
    }

    /** Rays beside each window colour the frame and leave the glass clear. */
    public static void aDyeOnTheShellColoursOnlyTheBody(GameTestHelper helper) {
        surfaces(helper, 0.4375, new MachineDye(DyeColor.RED, null));
    }

    private static void surfaces(GameTestHelper helper, double x, MachineDye expected) {
        var north = place(helper, MASTER);
        var east =
                EggPrinterFixtures.creative(
                        helper, SECOND, BlockInit.EGG_PRINTER.assembledItem().get(), 90);
        helper.assertValueEqual(
                north.getBlockState().getValue(MachineBlock.FACING), Direction.NORTH, "north");
        helper.assertValueEqual(
                east.getBlockState().getValue(MachineBlock.FACING), Direction.EAST, "east");
        for (var printer : List.of(north, east)) {
            var player = makeMenuPlayer(helper, printer == north ? MASTER : SECOND);
            for (double side : List.of(x, -x)) {
                for (double height : List.of(0.75, 0.94, 1.0625)) {
                    var hit = ray(helper, printer, player, side, height);
                    tool(helper, player, hit, Items.DYE.pick(DyeColor.RED), 2, 1);
                    helper.assertValueEqual(printer.dye(), expected, "dye zone");
                    tool(helper, player, hit, Items.DYE.pick(DyeColor.RED), 2, 2);
                    tool(helper, player, hit, Items.WET_SPONGE, 1, 1);
                    helper.assertValueEqual(printer.dye(), MachineDye.NONE, "cleared");
                }
            }
        }
        helper.succeed();
    }

    /** A full save keeps both independent colours. */
    public static void bothColoursSurviveAReload(GameTestHelper helper) {
        var printer = place(helper, MASTER);
        bothColours(helper, printer);
        helper.assertValueEqual(reload(helper, printer).dye(), printer.dye(), "loaded colours");
        helper.succeed();
    }

    /** Sponging a window leaves the red shell. */
    public static void aWetSpongeClearsTheGlassAndLeavesTheBody(GameTestHelper helper) {
        clear(helper, 0.25, new MachineDye(DyeColor.RED, null));
    }

    /** Sponging the frame leaves the blue window. */
    public static void aWetSpongeClearsTheBodyAndLeavesTheGlass(GameTestHelper helper) {
        clear(helper, 0.44, new MachineDye(null, DyeColor.BLUE));
    }

    private static void clear(GameTestHelper helper, double x, MachineDye expected) {
        var printer = place(helper, MASTER);
        bothColours(helper, printer);
        var player = makeMenuPlayer(helper, MASTER);
        tool(helper, player, ray(helper, printer, player, x, 0.75), Items.WET_SPONGE, 1, 1);
        helper.assertValueEqual(printer.dye(), expected, "remaining colour");
        helper.succeed();
    }

    /** The closed outline still decides the dye zone when the lid is open. */
    public static void aDyeOnTheOpenLidStillCountsTheClosedWindow(GameTestHelper helper) {
        var printer = place(helper, MASTER);
        open(helper, makeMenuPlayer(helper, MASTER), MASTER);
        helper.startSequence()
                .thenExecuteAfter(
                        15,
                        () -> {
                            helper.assertValueEqual(
                                    frame(printer, helper.getLevel().getGameTime()).lidDegrees,
                                    60F,
                                    "open");
                            var player = makeMenuPlayer(helper, MASTER);
                            tool(
                                    helper,
                                    player,
                                    ray(helper, printer, player, 0.25, 0.75),
                                    Items.DYE.pick(DyeColor.BLUE),
                                    2,
                                    1);
                            helper.assertValueEqual(
                                    printer.dye(), new MachineDye(null, DyeColor.BLUE), "window");
                        })
                .thenSucceed();
    }

    /** Even the second dye click consumes the interaction. */
    public static void aDyeNeverOpensThePrinterScreen(GameTestHelper helper) {
        var printer = place(helper, MASTER);
        var player = makeMenuPlayer(helper, MASTER);
        open(helper, player, MASTER);
        player.closeContainer();
        player.setItemInHand(HAND, new ItemStack(Items.DYE.pick(DyeColor.RED), 2));
        use(helper, player, MASTER, Direction.NORTH);
        use(helper, player, MASTER, Direction.NORTH);
        stack(helper, player.getMainHandItem(), Items.DYE.pick(DyeColor.RED), 1);
        helper.assertTrue(
                player.containerMenu == player.inventoryMenu && !printer.screenOpen(), "menu");
        helper.succeed();
    }

    /** Vanilla closes the menu on the first player tick after a break or a move away. */
    public static void thePrinterScreenClosesWhenThePrinterIsBrokenOrFarAway(
            GameTestHelper helper) {
        place(helper, MASTER);
        place(helper, SECOND);
        var player = makeMenuPlayer(helper, MASTER);
        open(helper, player, MASTER.west());
        MachineFrameworkGameTests.breakAs(helper, GameType.SURVIVAL, MASTER);
        player.tick();
        helper.assertTrue(player.containerMenu == player.inventoryMenu, "broken printer open");
        MachineFrameworkGameTests.standAt(helper, player, SECOND, 2);
        open(helper, player, SECOND);
        player.tick();
        helper.assertTrue(player.containerMenu instanceof EggPrinterMenu, "near printer closed");
        MachineFrameworkGameTests.standAt(helper, player, SECOND, 10);
        player.tick();
        helper.assertTrue(player.containerMenu == player.inventoryMenu, "far printer open");
        helper.succeed();
    }

    /** The three readings follow intake, printing and the end of the run. */
    public static void theMenuSendsTheGaugeTheStateAndTheUse(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        var player = makeMenuPlayer(helper, MASTER);
        var menu = open(helper, player, MASTER);
        var copy =
                new EggPrinterMenu(
                        menu.containerId,
                        helper.makeMockPlayer(GameType.SURVIVAL).getInventory(),
                        printer.getBlockPos());
        tick(helper, printer);
        sendReadings(player, menu, copy);
        helper.assertValueEqual(copy.boneMeal(), 30, "gauge");
        helper.assertValueEqual(copy.boneMealPerEgg(), 16, "use");
        helper.assertValueEqual(copy.printState(), PrintState.PRINTING, "printing");
        finish(helper, printer);
        sendReadings(player, menu, copy);
        helper.assertValueEqual(copy.boneMeal(), 14, "spent");
        helper.assertValueEqual(copy.printState(), PrintState.DONE, "done");
        helper.succeed();
    }
}
