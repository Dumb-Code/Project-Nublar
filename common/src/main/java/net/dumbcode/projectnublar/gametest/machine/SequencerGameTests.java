package net.dumbcode.projectnublar.gametest.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.MachinePartBlock;
import net.dumbcode.projectnublar.machine.MachineRegistration;
import net.dumbcode.projectnublar.machine.MachineTurbo;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.machine.rule.MachineProgress;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.sequencer.rule.SynthesisBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * GameTests of the Sequencer on the machine framework (F1.4 Task 3): a survival player builds it
 * from its four parts in either order of the door and the computer, the monitor waits for the
 * computer, a half-built Sequencer takes no item and no energy, its update tag carries what the
 * client reads, the creative pair places a full one, a generator at any cell fills it, and
 * synthesis and sequencing draw their energy for real. The synthesis run itself is in {@link
 * SynthesisRunGameTests}. The two old Sequencer tests of {@code MachineGameTests} moved here
 * ({@code sequencersynthstartswithgeneratoroncore}, {@code sequencercorereceivesenergy}), with
 * their checks, and the chain test places its Sequencer through {@link #placeAssembled}.
 *
 * <p>Two more tests check, on the test machine, the shared code that the Sequencer needed: the
 * menu's slot hook and shift-click range ({@link #aMenuSlotAfterTheInventoryTakesNoShiftClick}),
 * for its pop-up slots, and the base hook before the part-cell check ({@link
 * #theBaseHookBeforeTheCellCheckChangesNothing}), with which an old Sequencer removes itself.
 *
 * <p>Every test uses the herd arena template and {@code minecraft:default}. {@code GameTestInit}
 * registers the bodies, and {@code ModGameTestProvider} writes their test instances. The class
 * lives beside the framework's own tests, because every package that it names is one that this
 * package already depends on ({@code ArchitectureTest}).
 */
public final class SequencerGameTests {
    /** The master cell of the Sequencer in most tests. */
    private static final BlockPos MASTER = new BlockPos(6, MachineFrameworkGameTests.FLOOR_Y, 6);

    /** The master cell of the second Sequencer of a test. */
    private static final BlockPos SECOND_MASTER =
            new BlockPos(12, MachineFrameworkGameTests.FLOOR_Y, 6);

    /** East of the master: touches the master cell only. */
    private static final BlockPos GENERATOR_ON_MASTER = MASTER.east();

    /** The ticks after which the moved tests read the Sequencer, as before the framework. */
    private static final int SETTLE_TICKS = 40;

    /** The ticks between Begin and the moved synthesis test's check, as before the framework. */
    private static final int AFTER_TOGGLE_TICKS = 5;

    /** The ticks that a test waits after a rules change before it reads the draw. */
    private static final int START_TICKS = 3;

    /** The paid ticks over which a power test measures the buffer. */
    private static final int MEASURE_TICKS = 5;

    /** The ticks that a half-built Sequencer stands next to a generator. */
    private static final int HALF_BUILT_TICKS = 10;

    /** The ticks that the update tag test lets the two jobs run. */
    private static final int ROUND_TRIP_TICKS = 10;

    /** The tier of the diamond upgrades. */
    private static final int DIAMOND_TIER = 3;

    /** The tier of the netherite tank upgrade. */
    private static final int NETHERITE_TIER = 4;

    /** The inventory index of the player's first hotbar slot. */
    private static final int HOTBAR_FIRST = 0;

    /** The game ticks of one minute. */
    private static final int TICKS_PER_MINUTE = 20 * 60;

    /** D139: the synthesis minutes with no chip (the Sequencer's own time) and with each chip. */
    private static final int NO_CHIP_MINUTES = 10;

    private static final int IRON_CHIP_MINUTES = 7;
    private static final int GOLD_CHIP_MINUTES = 4;
    private static final int DIAMOND_CHIP_MINUTES = 2;

    /** The cells of the Sequencer before the framework along each axis: a 2×2×2 shape. */
    private static final int OLD_SEQUENCER_SIZE = 2;

    /** The synthesis draw with no chip, in FE per tick. */
    private static final int SYNTHESIS_DRAW_FE = 20;

    /** The draw of sequencing on a Hard Drive and synthesis with no chip, in FE per tick. */
    private static final int BOTH_JOBS_DRAW_FE = 40;

    /** The {@code PARTS} value of a test machine with its base and its top. */
    private static final int TEST_MACHINE_BOTH_PARTS = 3;

    private SequencerGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * A survival player builds one Sequencer in the order base, door, computer, monitor, and a
     * second one in the order base, computer, door, monitor. Each part goes on, the parts mask
     * grows by its bit, and each stack loses its item.
     */
    public static void aSurvivalPlayerBuildsItInTheVideoOrder(GameTestHelper helper) {
        build(helper, MASTER, SequencerMachine.DOOR, SequencerMachine.COMPUTER);
        build(helper, SECOND_MASTER, SequencerMachine.COMPUTER, SequencerMachine.DOOR);
        helper.succeed();
    }

    /** Places the base, then two middle parts in the given order, then the monitor. */
    private static void build(
            GameTestHelper helper, BlockPos master, int firstMiddle, int secondMiddle) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        placeBase(helper, player, master);
        int mask = 1 << SequencerMachine.BASE;
        for (int part : new int[] {firstMiddle, secondMiddle, SequencerMachine.MONITOR}) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(partItem(part)));
            MachineFrameworkGameTests.use(helper, player, master, Direction.NORTH);
            mask |= 1 << part;
            MachineFrameworkGameTests.assertParts(helper, master, mask);
            helper.assertTrue(
                    player.getMainHandItem().isEmpty(),
                    "the " + partName(part) + " stack kept its item after the part went on");
        }
        helper.assertTrue(
                machineAt(helper, master).isAssembled(),
                "the Sequencer at " + master + " is not assembled after its four parts");
    }

    /**
     * The monitor is refused before the computer: on a Sequencer with its base, and again with its
     * base and door, a use of the monitor fails, the parts mask stays and the player keeps the
     * monitor. Once the computer is on, the monitor goes on.
     */
    public static void theMonitorIsRefusedBeforeTheComputer(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        placeBase(helper, player, MASTER);
        refuseMonitor(helper, player, 1 << SequencerMachine.BASE);

        player.setItemInHand(
                InteractionHand.MAIN_HAND, new ItemStack(partItem(SequencerMachine.DOOR)));
        MachineFrameworkGameTests.use(helper, player, MASTER, Direction.NORTH);
        refuseMonitor(helper, player, (1 << SequencerMachine.BASE) | (1 << SequencerMachine.DOOR));

        player.setItemInHand(
                InteractionHand.MAIN_HAND, new ItemStack(partItem(SequencerMachine.COMPUTER)));
        MachineFrameworkGameTests.use(helper, player, MASTER, Direction.NORTH);
        player.setItemInHand(
                InteractionHand.MAIN_HAND, new ItemStack(partItem(SequencerMachine.MONITOR)));
        MachineFrameworkGameTests.use(helper, player, MASTER, Direction.NORTH);
        MachineFrameworkGameTests.assertParts(
                helper, MASTER, SequencerMachine.DEFINITION.fullPartsMask());
        helper.succeed();
    }

    private static void refuseMonitor(GameTestHelper helper, Player player, int mask) {
        player.setItemInHand(
                InteractionHand.MAIN_HAND, new ItemStack(partItem(SequencerMachine.MONITOR)));
        InteractionResult result =
                MachineFrameworkGameTests.use(helper, player, MASTER, Direction.NORTH);
        helper.assertTrue(
                result instanceof InteractionResult.Fail,
                "the monitor before the computer gave " + result + ", not a failure");
        MachineFrameworkGameTests.assertParts(helper, MASTER, mask);
        MachineFrameworkGameTests.assertStack(
                helper,
                player.getMainHandItem(),
                partItem(SequencerMachine.MONITOR),
                1,
                "the refused monitor stack");
    }

    /**
     * A Sequencer with only its base next to a Creative Generator for {@link #HALF_BUILT_TICKS}
     * ticks has no energy and no room for energy, and no slot takes an item that it takes once the
     * Sequencer is finished, from a hopper or a pipe on any face.
     */
    public static void aHalfBuiltSequencerRefusesItemsAndEnergy(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        placeBase(helper, player, MASTER);
        MachineFrameworkGameTests.placeCreativeGenerator(helper, MASTER);
        SequencerBlockEntity sequencer = machineAt(helper, MASTER);
        List<ItemStack> fits =
                List.of(
                        new ItemStack(ItemInit.HARD_DRIVE.get()),
                        SequencerMachine.rigSample(),
                        new ItemStack(Items.WATER_BUCKET));
        int[] slots = {
            SequencerMachine.SLOT_STORAGE,
            SequencerMachine.SLOT_DNA_INPUT,
            SequencerMachine.SLOT_WATER
        };
        helper.runAfterDelay(
                HALF_BUILT_TICKS,
                () -> {
                    helper.assertValueEqual(
                            sequencer.getEnergyStorage().getEnergy(),
                            0,
                            "FE in the half-built Sequencer's buffer");
                    helper.assertValueEqual(
                            sequencer.roomFe(), 0, "room for FE in a half-built buffer");
                    for (int i = 0; i < slots.length; i++) {
                        helper.assertTrue(
                                !sequencer.canPlaceItem(slots[i], fits.get(i)),
                                "a half-built Sequencer takes "
                                        + fits.get(i)
                                        + " in slot "
                                        + slots[i]);
                        helper.assertTrue(
                                !sequencer.canPlaceItemThroughFace(slots[i], fits.get(i), null),
                                "a half-built Sequencer takes " + fits.get(i) + " from outside");
                    }
                    helper.succeed();
                });
    }

    /**
     * The update tag of a working Sequencer carries every value that the client reads: the
     * framework's flags, issues, tiers and clocks, whether synthesis is on and the chosen species
     * of the Edit tab. The Sequencer has an iron chip and a gold tank, and runs both jobs for
     * {@link #ROUND_TRIP_TICKS} ticks first.
     */
    public static void theUpdateTagRoundTrips(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeAssembled(helper, MASTER);
        MachineFrameworkGameTests.placeCreativeGenerator(helper, MASTER);
        sequencer.setItem(
                SequencerMachine.SLOT_CHIP, new ItemStack(ItemInit.IRON_COMPUTER_CHIP.get()));
        sequencer.setItem(
                SequencerMachine.SLOT_TANK, new ItemStack(ItemInit.GOLD_TANK_UPGRADE.get()));
        SequencerMachine.rigSynthesis(sequencer);
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, SequencerMachine.rigOtherSample());
        beginWhenReady(helper, sequencer)
                .thenExecuteAfter(
                        ROUND_TRIP_TICKS,
                        () -> {
                            helper.assertTrue(
                                    sequencer.isSynthesizing() && sequencer.isActive(),
                                    "the Sequencer does not work; " + readings(sequencer));
                            for (int task = 0; task < sequencer.tasks().size(); task++) {
                                helper.assertTrue(
                                        sequencer.tasks().get(task).progressTicks() > 0,
                                        "task " + task + " made no progress");
                            }
                            SequencerBlockEntity fresh =
                                    new SequencerBlockEntity(
                                            sequencer.getBlockPos(), sequencer.getBlockState());
                            MachineFrameworkGameTests.assertUpdateTagRoundTrip(
                                    helper, sequencer, fresh, renderedFields(sequencer));
                        })
                .thenSucceed();
    }

    /** Returns the Sequencer's readers for the update tag round trip. */
    private static List<Function<MachineBlockEntity, Object>> renderedFields(
            SequencerBlockEntity sequencer) {
        List<Function<MachineBlockEntity, Object>> readers = new ArrayList<>();
        readers.add(MachineBlockEntity::isActive);
        readers.add(MachineBlockEntity::isPowered);
        readers.add(MachineBlockEntity::issueMask);
        readers.add(MachineBlockEntity::isDark);
        for (int i = 0; i < sequencer.definition().upgrades().size(); i++) {
            int upgradeSlot = i;
            readers.add(loaded -> loaded.tier(upgradeSlot));
        }
        for (int i = 0; i < sequencer.tasks().size(); i++) {
            int task = i;
            readers.add(loaded -> loaded.clock(task));
        }
        readers.add(loaded -> ((SequencerBlockEntity) loaded).isSynthesizing());
        readers.add(loaded -> ((SequencerBlockEntity) loaded).getDinoData());
        return readers;
    }

    /**
     * The creative pair places a full Sequencer: the assembled item with every part, a full buffer
     * and empty upgrade slots; the max-upgraded item also with the diamond chip, tier 3, and the
     * netherite tank, tier 4.
     */
    public static void theCreativeItemPlacesAFullSequencer(GameTestHelper helper) {
        SequencerBlockEntity assembled = placeAssembled(helper, MASTER);
        MachineFrameworkGameTests.assertParts(
                helper, MASTER, SequencerMachine.DEFINITION.fullPartsMask());
        helper.assertValueEqual(
                assembled.getEnergyStorage().getEnergy(),
                SequencerMachine.ENERGY_CAPACITY_FE,
                "FE after the assembled item");
        helper.assertTrue(
                assembled.getItem(SequencerMachine.SLOT_CHIP).isEmpty()
                        && assembled.getItem(SequencerMachine.SLOT_TANK).isEmpty(),
                "the assembled item filled an upgrade slot");

        SequencerBlockEntity upgraded =
                placeWith(helper, SECOND_MASTER, BlockInit.SEQUENCER.maxUpgradedItem().get());
        MachineFrameworkGameTests.assertStack(
                helper,
                upgraded.getItem(SequencerMachine.SLOT_CHIP),
                ItemInit.DIAMOND_COMPUTER_CHIP.get(),
                1,
                "the chip slot of the max-upgraded Sequencer");
        MachineFrameworkGameTests.assertStack(
                helper,
                upgraded.getItem(SequencerMachine.SLOT_TANK),
                ItemInit.NETHERITE_TANK_UPGRADE.get(),
                1,
                "the tank slot of the max-upgraded Sequencer");
        helper.assertValueEqual(
                upgraded.tier(SequencerMachine.CHIP_UPGRADE),
                DIAMOND_TIER,
                "the chip tier of the max-upgraded Sequencer");
        helper.assertValueEqual(
                upgraded.tier(SequencerMachine.TANK_UPGRADE),
                NETHERITE_TIER,
                "the tank tier of the max-upgraded Sequencer");
        helper.succeed();
    }

    /**
     * A Creative Generator against the far corner cell of an empty Sequencer (top row, second
     * column, back), the cell farthest from the master, fills the whole buffer. The loader's energy
     * lookup at that face also takes 1 FE where it reaches Nublar blocks (always on NeoForge, on
     * Fabric while {@code power.team_reborn_energy_bridge} is on).
     */
    public static void aGeneratorOnAnyCellFillsTheSequencer(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeAssembled(helper, MASTER);
        sequencer.getEnergyStorage().setEnergy(0);
        // Facing north: columns go west, rows up and the back south.
        BlockPos corner = MASTER.west().above().south();
        int accepted =
                Services.PLATFORM.insertEnergy(
                        helper.getLevel(), helper.absolutePos(corner), Direction.WEST, 1, true);
        if (MachineFrameworkGameTests.energyLookupBridged()) {
            helper.assertValueEqual(accepted, 1, "FE that the lookup at the far corner took");
        }
        helper.setBlock(corner.west(), BlockInit.CREATIVE_GENERATOR.get().defaultBlockState());
        helper.succeedWhen(() ->
                helper.assertValueEqual(
                        sequencer.getEnergyStorage().getEnergy(),
                        SequencerMachine.ENERGY_CAPACITY_FE,
                        "FE that the generator at the far corner filled"));
    }

    /**
     * Synthesis draws its energy for real: with no generator and no sequencing, a Sequencer that
     * synthesizes takes its synthesis draw (20 FE per tick with no chip) from its buffer on each
     * tick, and reports it as its draw.
     */
    public static void synthesisDrawsItsEnergyForReal(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeAssembled(helper, MASTER);
        SequencerMachine.rigSynthesis(sequencer);
        assertDraw(
                helper,
                beginWhenReady(helper, sequencer),
                sequencer,
                SYNTHESIS_DRAW_FE,
                "synthesis alone");
    }

    /**
     * D506: a Sequencer that sequences and synthesizes at once draws the sum of the two jobs: 20 FE
     * per tick for a Hard Drive plus 20 for synthesis with no chip.
     */
    public static void sequencingAndSynthesisTogetherDrawTheSum(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeAssembled(helper, MASTER);
        SequencerMachine.rigSynthesis(sequencer);
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, SequencerMachine.rigOtherSample());
        assertDraw(
                helper,
                beginWhenReady(helper, sequencer),
                sequencer,
                BOTH_JOBS_DRAW_FE,
                "sequencing and synthesis");
    }

    /**
     * Checks, once the rules have run, that the Sequencer works with {@code draw} as its draw and
     * that its buffer falls by exactly that much on each of {@link #MEASURE_TICKS} ticks.
     */
    private static void assertDraw(
            GameTestHelper helper,
            GameTestSequence begun,
            SequencerBlockEntity sequencer,
            int draw,
            String jobs) {
        int[] before = new int[1];
        begun.thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            helper.assertTrue(
                                    sequencer.isActive(),
                                    "the Sequencer does not work with " + jobs);
                            helper.assertValueEqual(
                                    sequencer.powerDraw(), draw, "the draw of " + jobs);
                            before[0] = sequencer.getEnergyStorage().getEnergy();
                        })
                .thenExecuteAfter(
                        MEASURE_TICKS,
                        () ->
                                helper.assertValueEqual(
                                        before[0] - sequencer.getEnergyStorage().getEnergy(),
                                        draw * MEASURE_TICKS,
                                        "FE taken over " + MEASURE_TICKS + " ticks of " + jobs))
                .thenSucceed();
    }

    /**
     * Waits until the Sequencer can start a synthesis, then begins one. The ingredients go in at
     * the machine's next tick, so no Begin can start in the tick of the rig.
     *
     * @param helper the test's helper
     * @param sequencer a Sequencer after {@link SequencerMachine#rigSynthesis}
     * @return the sequence, after the Begin
     */
    static GameTestSequence beginWhenReady(GameTestHelper helper, SequencerBlockEntity sequencer) {
        return helper.startSequence()
                .thenWaitUntil(() -> assertCanStart(helper, sequencer))
                .thenExecute(() ->
                        helper.assertTrue(
                                sequencer.beginSynthesis(null) && sequencer.isSynthesizing(),
                                "Begin did not start; " + readings(sequencer)));
    }

    /** Checks that the Sequencer can start a synthesis, and names its reason when it cannot. */
    static void assertCanStart(GameTestHelper helper, SequencerBlockEntity sequencer) {
        helper.assertTrue(
                sequencer.canSynth(), "the Sequencer cannot start; " + readings(sequencer));
    }

    /**
     * Generator against the master cell, all inputs filled: Begin starts synthesis (moved from
     * {@code MachineGameTests}; the Sequencer starts with an empty buffer, as a placed one did).
     */
    public static void sequencerSynthStartsWithGeneratorOnCore(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeEmptyWithGenerator(helper);
        SequencerMachine.rigSynthesis(sequencer);
        sequencer.getEnergyStorage().setEnergy(0);
        String[] before = new String[1];
        helper.runAfterDelay(
                SETTLE_TICKS,
                () -> {
                    before[0] = readings(sequencer);
                    sequencer.toggleSynth();
                });
        helper.runAfterDelay(
                SETTLE_TICKS + AFTER_TOGGLE_TICKS,
                () -> {
                    String after = readings(sequencer);
                    helper.succeedIf(() ->
                            helper.assertTrue(
                                    sequencer.isSynthesizing(),
                                    "synthesis did not start with the generator on the master; before toggle: "
                                            + before[0]
                                            + "; after: "
                                            + after));
                });
    }

    /**
     * Generator against the master cell, no inputs: the master stores more than one synthesis tick
     * of energy (moved from {@code MachineGameTests}; the Sequencer starts with an empty buffer, as
     * a placed one did).
     */
    public static void sequencerCoreReceivesEnergy(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeEmptyWithGenerator(helper);
        helper.runAfterDelay(
                SETTLE_TICKS,
                () -> {
                    long stored = sequencer.getEnergyStorage().getEnergy();
                    helper.succeedIf(() ->
                            helper.assertTrue(
                                    stored > sequencer.calculateEnergyConsumption(),
                                    "the master stored only "
                                            + stored
                                            + " FE; "
                                            + readings(sequencer)));
                });
    }

    /**
     * The shared menu's slot hook and shift-click range, on the test machine: every slot of a plain
     * test machine menu is active (the hook's default), and a shift-click out of the output slot
     * moves the stones into the player inventory, never onto a slot that a subclass adds after the
     * inventory, even one that holds the same item.
     */
    public static void aMenuSlotAfterTheInventoryTakesNoShiftClick(GameTestHelper helper) {
        TestMachineBlockEntity machine = MachineFrameworkGameTests.assemble(helper, MASTER);
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, MASTER);
        TestMachineMenu plain = new TestMachineMenu(1, player.getInventory(), machine);
        for (Slot slot : plain.slots) {
            helper.assertTrue(slot.isActive(), "slot " + slot.index + " of a plain menu is off");
        }
        SimpleContainer extra = new SimpleContainer(1);
        extra.setItem(0, new ItemStack(Items.STONE));
        MachineMenu menu =
                new MachineMenu(TestMachineInit.MENU.get(), 2, player.getInventory(), machine) {
                    {
                        addSlot(new Slot(extra, 0, 0, 0));
                    }
                };
        int stones = 5;
        machine.setItem(TestMachine.SLOT_OUTPUT, new ItemStack(Items.STONE, stones));

        menu.quickMoveStack(player, TestMachine.SLOT_OUTPUT);

        helper.assertValueEqual(
                extra.getItem(0).getCount(), 1, "stones in the slot after the" + " inventory");
        helper.assertValueEqual(
                player.getInventory().countItem(Items.STONE),
                stones,
                "stones in the player inventory");
        helper.assertTrue(
                machine.getItem(TestMachine.SLOT_OUTPUT).isEmpty(),
                "the output slot still holds " + machine.getItem(TestMachine.SLOT_OUTPUT));
        helper.succeed();
    }

    /**
     * A DNA tube never reaches the embryo slot (slot 7): no face lets a hopper or a pipe put it, a
     * plain test tube or a DNA syringe there, while the bird Embryo Syringe of a machine that can
     * start goes in; and a shift-click of a DNA tube, with the DNA input full, leaves the tube in
     * the player's hotbar and slot 7 empty.
     */
    public static void aDnaTubeNeverReachesTheEmptyTubeSlot(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeAssembled(helper, MASTER);
        SequencerMachine.rigSynthesis(sequencer);
        helper.startSequence()
                .thenWaitUntil(() -> assertCanStart(helper, sequencer))
                .thenExecute(() -> {
                    ItemStack embryo = sequencer.getItem(SequencerMachine.SLOT_EMBRYO_INPUT).copy();
                    sequencer.setItem(SequencerMachine.SLOT_EMBRYO_INPUT, ItemStack.EMPTY);
                    assertOnlyTheEmbryoGoesIn(helper, sequencer, embryo);
                    assertShiftClickLeavesTheDnaTube(helper, sequencer);
                })
                .thenSucceed();
    }

    private static void assertOnlyTheEmbryoGoesIn(
            GameTestHelper helper, SequencerBlockEntity sequencer, ItemStack embryo) {
        List<ItemStack> refused =
                List.of(
                        SequencerMachine.rigSample(),
                        dnaSyringe(),
                        new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
        for (Direction face : Direction.values()) {
            for (ItemStack stack : refused) {
                helper.assertTrue(
                        !sequencer.canPlaceItemThroughFace(
                                SequencerMachine.SLOT_EMBRYO_INPUT, stack, face),
                        stack + " goes into the embryo slot from " + face);
            }
            helper.assertTrue(
                    sequencer.canPlaceItemThroughFace(
                            SequencerMachine.SLOT_EMBRYO_INPUT, embryo, face),
                    "a bird Embryo Syringe does not go into the embryo slot from " + face);
        }
    }

    private static void assertShiftClickLeavesTheDnaTube(
            GameTestHelper helper, SequencerBlockEntity sequencer) {
        ItemStack fullInput = SequencerMachine.rigSample();
        fullInput.setCount(fullInput.getMaxStackSize());
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, fullInput);
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, MASTER);
        player.getInventory().setItem(HOTBAR_FIRST, SequencerMachine.rigSample());
        SequencerMenu menu = new SequencerMenu(1, player.getInventory(), sequencer);

        menu.quickMoveStack(player, hotbarMenuIndex(menu, player));

        helper.assertTrue(
                sequencer.getItem(SequencerMachine.SLOT_EMBRYO_INPUT).isEmpty(),
                "a shift-click put "
                        + sequencer.getItem(SequencerMachine.SLOT_EMBRYO_INPUT)
                        + " into the embryo slot");
        helper.assertValueEqual(
                player.getInventory().getItem(HOTBAR_FIRST).getCount(),
                1,
                "DNA tubes left in the hotbar after the shift-click");
    }

    /** Returns a syringe with the DNA of the rig's sample. */
    private static ItemStack dnaSyringe() {
        ItemStack syringe = new ItemStack(ItemInit.SYRINGE.get());
        syringe.applyComponents(SequencerMachine.rigSample().getComponentsPatch());
        return syringe;
    }

    /** Returns the menu index of the player's first hotbar slot. */
    private static int hotbarMenuIndex(SequencerMenu menu, Player player) {
        for (Slot slot : menu.slots) {
            if (slot.container == player.getInventory()
                    && slot.getContainerSlot() == HOTBAR_FIRST) {
                return slot.index;
            }
        }
        throw new IllegalStateException("the Sequencer menu has no hotbar slot");
    }

    /**
     * Synthesis never uses up a DNA tube: on a machine that can start, code puts a DNA tube in the
     * place of the bird Embryo Syringe, which no hopper or player can do. Begin names the missing
     * embryo and does not start, and after {@link #ROUND_TRIP_TICKS} ticks the tube is still there
     * and the output slot is empty.
     */
    public static void synthesisNeverUsesADnaTube(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeAssembled(helper, MASTER);
        SequencerMachine.rigSynthesis(sequencer);
        helper.startSequence()
                .thenWaitUntil(() -> assertCanStart(helper, sequencer))
                .thenExecute(() -> {
                    sequencer.setItem(
                            SequencerMachine.SLOT_EMBRYO_INPUT, SequencerMachine.rigSample());
                    helper.assertTrue(
                            !sequencer.beginSynthesis(null) && !sequencer.isSynthesizing(),
                            "Begin started synthesis with a DNA tube");
                })
                .thenExecuteAfter(
                        ROUND_TRIP_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    sequencer.synthesisBlock(),
                                    SynthesisBlock.EMBRYO,
                                    "the reason with a DNA tube in the embryo slot");
                            ItemStack tube = sequencer.getItem(SequencerMachine.SLOT_EMBRYO_INPUT);
                            helper.assertTrue(
                                    SequencerMachine.isSample(tube) && tube.getCount() == 1,
                                    "the DNA tube in the embryo slot became " + tube);
                            helper.assertTrue(
                                    sequencer
                                            .getItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT)
                                            .isEmpty(),
                                    "synthesis made a syringe from a DNA tube");
                        })
                .thenSucceed();
    }

    /**
     * D139: the synthesis run takes 10 minutes with no chip, 7 with the iron chip, 4 with the gold
     * chip and 2 with the diamond chip; the screen's run time value says so.
     */
    public static void theChipSetsTheSynthesisTime(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeAssembled(helper, MASTER);
        assertSynthesisMinutes(helper, sequencer, ItemStack.EMPTY, NO_CHIP_MINUTES);
        assertSynthesisMinutes(
                helper,
                sequencer,
                new ItemStack(ItemInit.IRON_COMPUTER_CHIP.get()),
                IRON_CHIP_MINUTES);
        assertSynthesisMinutes(
                helper,
                sequencer,
                new ItemStack(ItemInit.GOLD_COMPUTER_CHIP.get()),
                GOLD_CHIP_MINUTES);
        assertSynthesisMinutes(
                helper,
                sequencer,
                new ItemStack(ItemInit.DIAMOND_COMPUTER_CHIP.get()),
                DIAMOND_CHIP_MINUTES);
        helper.succeed();
    }

    /**
     * With turbo on, a run of each job takes 20 ticks, and the screen's values go up to the end of
     * it: at the last tick but one, sequencing is at 19 of 20 and synthesis too.
     */
    public static void withTurboTheScreenShowsBothRunsUpToTheirEnd(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeAssembled(helper, MASTER);
        MachineFrameworkGameTests.placeCreativeGenerator(helper, MASTER);
        SequencerMachine.rigSynthesis(sequencer);
        ContainerData data = sequencer.sequencerData();
        int lastButOne = MachineTurbo.RUN_TIME_TICKS - 1;
        helper.assertValueEqual(
                data.get(SequencerBlockEntity.DATA_MAX_SYNTH_TIME),
                MachineTurbo.RUN_TIME_TICKS,
                "synthesis ticks with turbo");

        beginWhenReady(helper, sequencer)
                // In the tick of Begin, so both runs start at the next tick.
                .thenExecute(() ->
                        sequencer.setItem(
                                SequencerMachine.SLOT_DNA_INPUT, SequencerMachine.rigOtherSample()))
                .thenWaitUntil(() ->
                        helper.assertValueEqual(
                                data.get(SequencerBlockEntity.DATA_SEQUENCING_PER_MILLE),
                                MachineProgress.perMille(lastButOne, MachineTurbo.RUN_TIME_TICKS),
                                "sequencing progress with turbo"))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            data.get(SequencerBlockEntity.DATA_SEQUENCING_SECONDS_LEFT),
                            1,
                            "seconds left with turbo");
                    helper.assertValueEqual(
                            data.get(SequencerBlockEntity.DATA_SYNTH_TIME),
                            lastButOne,
                            "synthesis progress with turbo");
                })
                .thenSucceed();
    }

    private static void assertSynthesisMinutes(
            GameTestHelper helper, SequencerBlockEntity sequencer, ItemStack chip, int minutes) {
        sequencer.setItem(SequencerMachine.SLOT_CHIP, chip);
        helper.assertValueEqual(
                sequencer.sequencerData().get(SequencerBlockEntity.DATA_MAX_SYNTH_TIME),
                minutes * TICKS_PER_MINUTE,
                "synthesis ticks with " + (chip.isEmpty() ? "no chip" : chip.getItem()));
    }

    /** Keeps synthesis on and reports the missing syringe until the player puts one back. */
    public static void synthesisThatLosesAnInputSaysNoInputUntilItIsBack(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeAssembled(helper, MASTER);
        SequencerMachine.rigSynthesis(sequencer);
        ContainerData data = sequencer.sequencerData();
        int embryoSlot = SequencerMachine.SLOT_EMBRYO_INPUT;
        int noInput = 1 << MachineIssue.NO_INPUT.bit();
        ItemStack[] embryo = {ItemStack.EMPTY};
        beginWhenReady(helper, sequencer)
                .thenIdle(START_TICKS)
                .thenExecute(() -> {
                    helper.assertTrue(
                            data.get(SequencerBlockEntity.DATA_SYNTH_TIME) > 0,
                            "synthesis never started");
                    helper.assertValueEqual(sequencer.issueMask() & noInput, 0, "before removal");
                    embryo[0] = sequencer.removeItem(embryoSlot, 1);
                })
                .thenIdle(START_TICKS)
                .thenExecute(() -> {
                    helper.assertTrue(sequencer.isSynthesizing(), "synthesis switched off");
                    helper.assertValueEqual(sequencer.issueMask() & noInput, noInput, "no embryo");
                    sequencer.setItem(embryoSlot, embryo[0]);
                })
                .thenIdle(START_TICKS)
                .thenExecute(() -> {
                    helper.assertValueEqual(sequencer.issueMask() & noInput, 0, "embryo replaced");
                    helper.assertTrue(sequencer.isActive(), "synthesis did not resume");
                })
                .thenSucceed();
    }

    /**
     * An old Sequencer, from a world saved before F1.4, removes itself with no drop. Its eight
     * cells load as eight Sequencer master blocks with the base only, and only the core cell has a
     * block entity, which loads the old save (with the old key {@code hasComputer}). A test tube
     * put in a slot after the load stands for any contents. At the first tick the core removes the
     * other seven cells, then itself: all eight cells are air, and no item drops.
     */
    public static void anOldSequencerRemovesItselfWithNoDrop(GameTestHelper helper) {
        List<BlockPos> cells = new ArrayList<>();
        for (int up = 0; up < OLD_SEQUENCER_SIZE; up++) {
            for (int west = 0; west < OLD_SEQUENCER_SIZE; west++) {
                for (int south = 0; south < OLD_SEQUENCER_SIZE; south++) {
                    cells.add(MASTER.above(up).west(west).south(south));
                }
            }
        }
        BlockState oldCell = BlockInit.SEQUENCER.block().get().defaultBlockState();
        ServerLevel level = helper.getLevel();
        for (BlockPos cell : cells) {
            helper.setBlock(cell, oldCell);
            if (!cell.equals(MASTER)) {
                level.removeBlockEntity(helper.absolutePos(cell));
            }
        }
        SequencerBlockEntity core = machineAt(helper, MASTER);
        CompoundTag oldSave = new CompoundTag();
        // The core cell's save key of the Sequencer before the framework.
        oldSave.putBoolean("hasComputer", true);
        try (ProblemReporter.ScopedCollector reporter =
                new ProblemReporter.ScopedCollector(core.problemPath(), Constants.LOG)) {
            core.loadWithComponents(
                    TagValueInput.create(reporter, level.registryAccess(), oldSave));
        }
        core.setItem(
                SequencerMachine.SLOT_EMBRYO_INPUT, new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));

        helper.runAfterDelay(
                START_TICKS,
                () -> {
                    for (BlockPos cell : cells) {
                        helper.assertBlockPresent(Blocks.AIR, cell);
                    }
                    List<ItemEntity> items =
                            helper.getEntities(
                                    EntityTypes.ITEM,
                                    MASTER,
                                    MachineFrameworkGameTests.DROP_RADIUS);
                    helper.assertTrue(items.isEmpty(), "the old Sequencer dropped " + items);
                    helper.succeed();
                });
    }

    /**
     * The base hook before the part-cell check changes nothing: a working test machine, saved and
     * loaded into its place as a chunk load makes one, runs the hook at its next tick and stays.
     * The level keeps the loaded block entity, both cells stand with both parts, and the run goes
     * on.
     */
    public static void theBaseHookBeforeTheCellCheckChangesNothing(GameTestHelper helper) {
        TestMachineBlockEntity machine = MachineFrameworkGameTests.assemble(helper, MASTER);
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        MachineFrameworkGameTests.placeCreativeGenerator(helper, MASTER);
        MachineFrameworkGameTests.fillInput(machine, 1);
        TestMachineBlockEntity[] loaded = new TestMachineBlockEntity[1];
        int[] savedProgress = new int[1];

        helper.startSequence()
                .thenExecuteAfter(
                        START_TICKS,
                        () -> {
                            loaded[0] = MachineFrameworkGameTests.savedAndLoaded(helper, machine);
                            savedProgress[0] = loaded[0].tasks().getFirst().progressTicks();
                            helper.getLevel().setBlockEntity(loaded[0]);
                        })
                .thenExecuteAfter(
                        ROUND_TRIP_TICKS,
                        () -> {
                            BlockEntity now =
                                    helper.getLevel().getBlockEntity(helper.absolutePos(MASTER));
                            helper.assertTrue(
                                    now == loaded[0] && !loaded[0].isRemoved(),
                                    "the loaded machine is gone; the master holds " + now);
                            MachineFrameworkGameTests.assertParts(
                                    helper, MASTER, TEST_MACHINE_BOTH_PARTS);
                            helper.assertTrue(
                                    helper.getBlockState(MASTER.above()).getBlock()
                                            instanceof MachinePartBlock,
                                    "the upper cell is gone");
                            helper.assertTrue(
                                    loaded[0].tasks().getFirst().progressTicks() > savedProgress[0],
                                    "the loaded machine made no progress");
                        })
                .thenSucceed();
    }

    /**
     * Places a finished Sequencer with its master at {@code master}, facing north, as a creative
     * player does with the assembled item: every part and a full buffer. The chain test of {@code
     * MachineGameTests} places its Sequencer here.
     *
     * @param helper the test's helper
     * @param master the master cell, relative to the test
     * @return the Sequencer's master block entity
     */
    public static SequencerBlockEntity placeAssembled(GameTestHelper helper, BlockPos master) {
        return placeWith(helper, master, BlockInit.SEQUENCER.assembledItem().get());
    }

    /** Places a Sequencer with a creative item, as a creative player facing south does. */
    private static SequencerBlockEntity placeWith(
            GameTestHelper helper, BlockPos master, Item item) {
        Player creative = helper.makeMockPlayer(GameType.CREATIVE);
        creative.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        MachineFrameworkGameTests.use(helper, creative, master.below(), Direction.UP);
        return machineAt(helper, master);
    }

    /** Places a finished Sequencer with an empty buffer and a Creative Generator east of it. */
    private static SequencerBlockEntity placeEmptyWithGenerator(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeAssembled(helper, MASTER);
        sequencer.getEnergyStorage().setEnergy(0);
        helper.setBlock(
                GENERATOR_ON_MASTER, BlockInit.CREATIVE_GENERATOR.get().defaultBlockState());
        return sequencer;
    }

    /**
     * Places only the base of a Sequencer, so the Sequencer is not finished.
     *
     * @param helper the test's helper
     * @param master the master cell, relative to the test
     * @return the Sequencer's master block entity
     */
    public static SequencerBlockEntity placeBaseOnly(GameTestHelper helper, BlockPos master) {
        placeBase(helper, helper.makeMockPlayer(GameType.SURVIVAL), master);
        return machineAt(helper, master);
    }

    /** Places only the base of a Sequencer, as a survival player, with its master at master. */
    static void placeBase(GameTestHelper helper, Player player, BlockPos master) {
        player.setItemInHand(
                InteractionHand.MAIN_HAND, new ItemStack(partItem(SequencerMachine.BASE)));
        MachineFrameworkGameTests.use(helper, player, master.below(), Direction.UP);
        MachineFrameworkGameTests.assertParts(helper, master, 1 << SequencerMachine.BASE);
    }

    /** The values that the synthesis tests log in their failure messages. */
    static String readings(SequencerBlockEntity sequencer) {
        ContainerData data = sequencer.sequencerData();
        return "energy="
                + sequencer.getEnergyStorage().getEnergy()
                + " consumption="
                + sequencer.calculateEnergyConsumption()
                + " synthesisBlock="
                + sequencer.synthesisBlock()
                + " waterLevel="
                + data.get(SequencerBlockEntity.DATA_WATER_LEVEL)
                + " boneMatterLevel="
                + data.get(SequencerBlockEntity.DATA_BONE_MATTER_LEVEL)
                + " sugarLevel="
                + data.get(SequencerBlockEntity.DATA_SUGAR_LEVEL)
                + " plantMatterLevel="
                + data.get(SequencerBlockEntity.DATA_PLANT_MATTER_LEVEL)
                + " embryoSlot="
                + sequencer.getItem(SequencerMachine.SLOT_EMBRYO_INPUT)
                + " isSynthesizing="
                + sequencer.isSynthesizing();
    }

    /** Returns the Sequencer master block entity at the master cell {@code master}. */
    static SequencerBlockEntity machineAt(GameTestHelper helper, BlockPos master) {
        BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(master));
        if (!(blockEntity instanceof SequencerBlockEntity sequencer)) {
            throw helper.assertionException(
                    Component.literal(
                            "no Sequencer block entity at " + master + ", found " + blockEntity));
        }
        return sequencer;
    }

    /**
     * Returns a stack of chicken Embryo Syringes, as a draw from a chicken makes them.
     *
     * @param count the syringes in the stack
     * @return a new stack
     */
    public static ItemStack birdEmbryos(int count) {
        ItemStack embryos = new ItemStack(ItemInit.SYRINGE.get(), count);
        embryos.set(DataComponentInit.EMBRYO.get(), true);
        embryos.set(DataComponentInit.EMBRYO_DONOR.get(), EntityTypes.CHICKEN);
        return embryos;
    }

    /** Returns the item of one Sequencer part. */
    static Item partItem(int part) {
        MachineRegistration<SequencerBlockEntity> sequencer = BlockInit.SEQUENCER;
        return sequencer.partItems().get(part).get();
    }

    private static String partName(int part) {
        return SequencerMachine.DEFINITION.parts().get(part).name();
    }
}
