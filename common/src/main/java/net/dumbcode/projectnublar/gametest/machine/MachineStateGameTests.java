package net.dumbcode.projectnublar.gametest.machine;

import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.FLOOR_Y;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.FLUID_FILL_MB;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.LOOKUP_OFFER_FE;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assemble;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertAnimated;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertDrops;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertEnergy;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertFault;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertMachineGone;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertParts;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertProgress;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertSounds;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertStack;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.baseDraw;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.energyLookupBridged;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.fillInput;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.machineAt;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.placeBase;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.placeHopper;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.savedAndLoaded;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.topItem;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.use;

import net.blay09.mods.balm.platform.fluid.FluidTank;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineLookupCache;
import net.dumbcode.projectnublar.machine.MachinePartBlockEntity;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;

/**
 * GameTests of a framework machine's state where it changes with no use of the machine: a load of
 * its chunk, a data reload, an unfinished build (it does no work and takes nothing from outside)
 * and a power outage. They run on the two-part
 * test machine with the helpers of {@link MachineFrameworkGameTests}. Every test uses the herd
 * arena template and {@code minecraft:default}, except {@code areloadwakesanidlemachineonce},
 * which has an empty environment of its own because a reload empties every lookup cache, also
 * those of the other tests that count lookups. {@code GameTestInit} registers the bodies, and
 * {@code ModGameTestProvider} writes their test instances.
 * <p>
 * A load is a save of the master's block entity that a new block entity loads, as a chunk load
 * makes one, which then takes the master's place in the level ({@code replaceWithLoadedCopy}).
 * <p>
 * <b>Time limits</b> (the {@code max_ticks} in {@code ModGameTestProvider}): 20 for
 * {@code acellgonewhilethemasterwasunloadedbreaksthemachine}, which ends a few ticks after the
 * load, {@code amachinewithacellabovetheworldisremoved}, which ends at the master's first
 * tick, and {@code abaseonlymachinetakesnoenergy} and {@code abaseonlymachinetakesnofluid}, which
 * check in their first tick; 60 for {@code areloadwakesanidlemachineonce} (5 + 20 + 20 ticks) and
 * {@code abaseonlymachinedoesnowork} (40 ticks and the first working tick); 80 for
 * {@code abaseonlymachinetakesnoitems} (40 ticks and about 10 for the hoppers); 100 for
 * {@code aloadedmachineplaysnoedgeagain} (about 22 + 40 ticks) and
 * {@code astalledmachineshowsnopower} (about 22 + 5 ticks); 120 for
 * {@code amachinewithnopowerstaysdark} (100 + 5 ticks).
 */
public final class MachineStateGameTests {
    /** The ticks that a loaded copy is watched for a replayed edge. */
    private static final int EDGE_WATCH_TICKS = 40;
    /** The ticks that the reload test watches for lookups before and after the reload. */
    private static final int LOOKUP_WATCH_TICKS = 20;
    /** The ticks that a machine gets to make its first rules check and send its syncs. */
    private static final int SETTLE_TICKS = 5;
    /** The ticks that an unfinished machine is watched for work, or for items from hoppers. */
    private static final int UNFINISHED_WATCH_TICKS = 40;
    /** The cobblestone in each hopper that points into an unfinished machine. */
    private static final int HOPPER_COBBLESTONE = 2;
    /** The ticks without power after which a fed machine must still be dark (lead, 2026-12-01). */
    private static final int DARK_WATCH_TICKS = 100;
    /** The ticks before a test removes a cell: the master's first tick has checked its cells. */
    private static final int FIRST_TICKS = 2;
    /** The cobblestone of a working machine: more than the test can use. */
    private static final int WORKING_INPUT = 4;
    /** The cobblestone that the cell test's machine holds; it drops once. */
    private static final int HELD_COBBLESTONE = 5;
    /** How far from the top-of-world master the test looks for its dropped base, in blocks. */
    private static final double DROP_RADIUS = 2.0;
    /** The neighbour flags of a removal that tells clients only, as the orphan test uses. */
    private static final int SILENT_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private MachineStateGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * A load replays no edge (Fable review I4). A working machine (a full buffer, 4 cobblestone)
     * and a starved one (one cobblestone, an empty buffer, so {@code NO_POWER} after the grace)
     * are each loaded again. In the 40 ticks after the load, the working copy is active and has
     * played no {@code start} sound; the starved copy is dark, has played no {@code powerDown}
     * sound and has puffed no smoke. Before the fix, the copy of the working machine played
     * {@code start} at its first tick, and the starved copy played {@code powerDown} and 3 puffs
     * after its grace.
     */
    public static void aLoadedMachinePlaysNoEdgeAgain(GameTestHelper helper) {
        TestMachineBlockEntity working = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        working.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        fillInput(working, WORKING_INPUT);
        TestMachineBlockEntity starved = assemble(helper, new BlockPos(9, FLOOR_Y, 3));
        fillInput(starved, 1);
        TestMachineBlockEntity[] copies = new TestMachineBlockEntity[2];

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(working.isActive() && starved.isDark(),
                        "the machines did not reach their states: working active "
                                + working.isActive() + ", starved dark " + starved.isDark()))
                .thenExecute(() -> {
                    copies[0] = replaceWithLoadedCopy(helper, working);
                    copies[1] = replaceWithLoadedCopy(helper, starved);
                })
                .thenExecuteAfter(EDGE_WATCH_TICKS, () -> {
                    helper.assertTrue(copies[0].isActive(), "the loaded working machine stopped");
                    assertSounds(helper, copies[0], 0, 0, 0, "of the loaded working machine");
                    assertFault(helper, copies[1], true, 0, "of the loaded starved machine");
                    assertSounds(helper, copies[1], 0, 0, 0, "of the loaded starved machine");
                })
                .thenSucceed();
    }

    /**
     * A part cell removed while the master's chunk was not loaded (Codex review): the removal
     * could not reach the master, so the master's block entity, made again as a chunk load makes
     * it, finds the gap at its first tick, and the machine goes by the break rule. A machine with
     * 5 cobblestone has ticked; its upper cell becomes air with no neighbour update, as such a
     * removal leaves it, and the master still stands. The master's block entity is then loaded
     * again. Soon both cells are air, and the machine dropped its 5 cobblestone, one base and one
     * top, once.
     */
    public static void aCellGoneWhileTheMasterWasUnloadedBreaksTheMachine(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        fillInput(machine, HELD_COBBLESTONE);

        helper.startSequence()
                .thenExecuteAfter(FIRST_TICKS, () -> {
                    helper.getLevel().setBlock(helper.absolutePos(master.above()),
                            Blocks.AIR.defaultBlockState(), SILENT_FLAGS);
                    assertParts(helper, master, 3);
                    replaceWithLoadedCopy(helper, machine);
                })
                .thenWaitUntil(() -> assertMachineGone(helper, master))
                .thenExecute(() -> assertDrops(helper, master, HELD_COBBLESTONE, 1, 1))
                .thenSucceed();
    }

    /**
     * A data reload wakes an idle machine once (Codex review). A machine holds one cobblestone,
     * a full output slot and a full buffer, so it is idle with {@code OUTPUT_FULL}. 20 ticks
     * after its first rules check it has run no more lookups. A reload
     * ({@code MachineLookupCache.clearAll}, which the reload listener calls at each
     * {@code /reload}) makes the next tick check the rules again, with one more lookup; 20 ticks
     * later still only that one.
     */
    public static void aReloadWakesAnIdleMachineOnce(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        machine.setItem(TestMachine.SLOT_OUTPUT, new ItemStack(Items.STONE, 64));
        fillInput(machine, 1);
        int[] lookupsBefore = new int[1];

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    helper.assertTrue(machine.isIdle(), "the machine with a full output works");
                    lookupsBefore[0] = machine.lookupCalls();
                })
                .thenExecuteAfter(LOOKUP_WATCH_TICKS, () -> {
                    helper.assertValueEqual(machine.lookupCalls(), lookupsBefore[0],
                            "lookups of the idle machine before the reload");
                    MachineLookupCache.clearAll();
                })
                .thenExecuteAfter(LOOKUP_WATCH_TICKS, () -> helper.assertValueEqual(
                        machine.lookupCalls(), lookupsBefore[0] + 1,
                        "lookups of the idle machine after one reload"))
                .thenSucceed();
    }

    /**
     * An unfinished machine does no work (lead, 2026-12-01). A machine with only its base, one
     * cobblestone put straight into slot 0 and a full buffer makes no progress, is not active and
     * keeps its energy for 40 ticks. A top then goes on, and the machine starts to work with no
     * other change.
     */
    public static void aBaseOnlyMachineDoesNoWork(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        placeBase(helper, master);
        TestMachineBlockEntity machine = machineAt(helper, master);
        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        fillInput(machine, 1);

        helper.startSequence()
                .thenExecuteAfter(UNFINISHED_WATCH_TICKS, () -> {
                    assertProgress(helper, machine, 0);
                    helper.assertTrue(!machine.isActive(), "the base-only machine works");
                    assertEnergy(helper, machine, TestMachine.ENERGY_CAPACITY_FE,
                            "of the base-only machine");
                    Player player = helper.makeMockPlayer(GameType.SURVIVAL);
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(topItem()));
                    use(helper, player, master.above(), Direction.NORTH);
                    assertParts(helper, master, 3);
                })
                .thenWaitUntil(() -> helper.assertTrue(machine.isActive()
                                && machine.tasks().getFirst().progressTicks() > 0,
                        "the finished machine did not start"))
                .thenSucceed();
    }

    /**
     * An unfinished machine takes no item from outside (lead, 2026-12-02). A machine has only its
     * base. A hopper with 2 cobblestone points into the master's south face (the vanilla
     * container path), and one with 2 cobblestone into the upper cell's east face (the loader's
     * item lookup). 40 ticks later slot 0 is empty, each hopper keeps its 2, and the master's
     * {@code canPlaceItem}, which a Fabric item lookup with no face asks, refuses cobblestone.
     * A top then goes on: {@code canPlaceItem} takes cobblestone, and slot 0 soon holds all 4.
     */
    public static void aBaseOnlyMachineTakesNoItems(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        placeBase(helper, master);
        TestMachineBlockEntity machine = machineAt(helper, master);
        HopperBlockEntity masterHopper = placeHopper(helper, master.south(), Direction.NORTH);
        masterHopper.setItem(0, new ItemStack(Items.COBBLESTONE, HOPPER_COBBLESTONE));
        HopperBlockEntity partHopper = placeHopper(helper, master.above().east(), Direction.WEST);
        partHopper.setItem(0, new ItemStack(Items.COBBLESTONE, HOPPER_COBBLESTONE));
        ItemStack cobblestone = new ItemStack(Items.COBBLESTONE);

        helper.startSequence()
                .thenExecuteAfter(UNFINISHED_WATCH_TICKS, () -> {
                    helper.assertTrue(machine.getItem(TestMachine.SLOT_INPUT).isEmpty(),
                            "a hopper put " + machine.getItem(TestMachine.SLOT_INPUT)
                                    + " into the base-only machine");
                    helper.assertValueEqual(masterHopper.countItem(Items.COBBLESTONE),
                            HOPPER_COBBLESTONE, "cobblestone left in the hopper at the master");
                    helper.assertValueEqual(partHopper.countItem(Items.COBBLESTONE),
                            HOPPER_COBBLESTONE, "cobblestone left in the hopper at the upper cell");
                    helper.assertTrue(!machine.canPlaceItem(TestMachine.SLOT_INPUT, cobblestone),
                            "the base-only machine's canPlaceItem takes cobblestone");
                    addTop(helper, master);
                    helper.assertTrue(machine.canPlaceItem(TestMachine.SLOT_INPUT, cobblestone),
                            "the finished machine's canPlaceItem refuses cobblestone");
                })
                .thenWaitUntil(() -> assertStack(helper, machine.getItem(TestMachine.SLOT_INPUT),
                        Items.COBBLESTONE, 2 * HOPPER_COBBLESTONE,
                        "slot 0 of the finished machine"))
                .thenSucceed();
    }

    /**
     * An unfinished machine takes no energy from outside (lead, 2026-12-02). A machine has only
     * its base. 100 FE offered through the loader's energy lookup at the upper cell
     * ({@code IPlatformHelper.insertEnergy}, a cable's path) and straight to the buffer that the
     * upper cell and the master hand out (the path of a Nublar generator) are refused, and the
     * buffer holds 0 FE. A top then goes on: the upper cell's buffer takes the 100 FE, and the
     * loader lookup takes 100 FE more where it reaches Nublar blocks (NeoForge, and Fabric while
     * {@code power.team_reborn_energy_bridge} is on).
     */
    public static void aBaseOnlyMachineTakesNoEnergy(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        BlockPos upper = master.above();
        placeBase(helper, master);
        TestMachineBlockEntity machine = machineAt(helper, master);
        MachinePartBlockEntity part = helper.getBlockEntity(upper, MachinePartBlockEntity.class);

        helper.assertValueEqual(offerThroughLookup(helper, upper), 0,
                "FE that the loader lookup at the upper cell of a base-only machine accepted");
        helper.assertValueEqual(part.getEnergyStorage().fill(LOOKUP_OFFER_FE, false), 0,
                "FE that the upper cell's buffer of a base-only machine accepted");
        helper.assertValueEqual(machine.getEnergyStorage().fill(LOOKUP_OFFER_FE, false), 0,
                "FE that the master's buffer of a base-only machine accepted");
        assertEnergy(helper, machine, 0, "of the base-only machine");

        addTop(helper, master);
        helper.assertValueEqual(part.getEnergyStorage().fill(LOOKUP_OFFER_FE, false),
                LOOKUP_OFFER_FE,
                "FE that the upper cell's buffer of the finished machine accepted");
        int stored = LOOKUP_OFFER_FE;
        if (energyLookupBridged()) {
            helper.assertValueEqual(offerThroughLookup(helper, upper), LOOKUP_OFFER_FE,
                    "FE that the loader lookup at the upper cell of the finished machine accepted");
            stored += LOOKUP_OFFER_FE;
        }
        assertEnergy(helper, machine, stored, "of the finished machine");
        helper.succeed();
    }

    /**
     * An unfinished machine takes no fluid from outside (lead, 2026-12-02). A machine has only
     * its base. 500 mB of water filled through the tank that the upper cell and the master hand
     * out, which the loaders' fluid lookups fill, are refused, and the tank holds 0 mB. A top
     * then goes on: the upper cell's tank takes the 500 mB, and they are in the master's tank.
     */
    public static void aBaseOnlyMachineTakesNoFluid(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        placeBase(helper, master);
        TestMachineBlockEntity machine = machineAt(helper, master);
        FluidTank partTank =
                helper.getBlockEntity(master.above(), MachinePartBlockEntity.class).getFluidTank();
        FluidTank masterTank = machine.getFluidTank();
        helper.assertTrue(partTank != null && masterTank != null,
                "the test machine offers no tank: upper cell " + partTank + ", master "
                        + masterTank);

        helper.assertValueEqual(partTank.fill(0, Fluids.WATER, FLUID_FILL_MB, false), 0,
                "mB of water that the upper cell's tank of a base-only machine accepted");
        helper.assertValueEqual(masterTank.fill(0, Fluids.WATER, FLUID_FILL_MB, false), 0,
                "mB of water that the master's tank of a base-only machine accepted");
        helper.assertValueEqual(masterTank.getAmount(0), 0,
                "mB of water in the base-only machine's tank");

        addTop(helper, master);
        helper.assertValueEqual(partTank.fill(0, Fluids.WATER, FLUID_FILL_MB, false),
                FLUID_FILL_MB, "mB of water that the upper cell's tank of the finished machine"
                        + " accepted");
        helper.assertValueEqual(masterTank.getAmount(0), FLUID_FILL_MB,
                "mB of water in the finished machine's tank");
        helper.succeed();
    }

    /**
     * A machine without power stays dark (backlog "shows its dark model"; lead, 2026-12-01). A
     * machine with one cobblestone and an empty buffer, which never worked, has {@code NO_POWER}
     * and {@code ANIMATED} 100 ticks later, so the renderer draws its dark look, and it has
     * puffed the 3 loss puffs. The cobblestone is then taken out: {@code NO_POWER} clears with
     * no puff of the power back, since the machine does not work again, and {@code ANIMATED}
     * goes false.
     */
    public static void aMachineWithNoPowerStaysDark(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        TestMachineBlockEntity machine = assemble(helper, master);
        fillInput(machine, 1);
        int lossPuffs = MachineBlockEntity.POWER_LOSS_PUFFS;

        helper.startSequence()
                .thenExecuteAfter(DARK_WATCH_TICKS, () -> {
                    assertAnimated(helper, master, true, DARK_WATCH_TICKS + " ticks without power");
                    assertFault(helper, machine, true, lossPuffs,
                            DARK_WATCH_TICKS + " ticks without power");
                    machine.setItem(TestMachine.SLOT_INPUT, ItemStack.EMPTY);
                })
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    assertFault(helper, machine, false, lossPuffs, "after the input went out");
                    assertAnimated(helper, master, false, "after the input went out");
                })
                .thenSucceed();
    }

    /**
     * A stalled machine shows no power (Codex review: the dot and the "No power" text agree). A
     * machine with a gold chip (twice the speed, so more than twice the base draw), one
     * cobblestone and one base draw in its buffer never pays a tick, so it gets
     * {@code NO_POWER}; then it is not powered, though its buffer holds the base draw. The
     * cobblestone is then taken out: the idle machine holds the base draw, so it is powered.
     */
    public static void aStalledMachineShowsNoPower(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, new BlockPos(3, FLOOR_Y, 3));
        machine.setItem(TestMachine.SLOT_CHIP, new ItemStack(ItemInit.GOLD_COMPUTER_CHIP.get()));
        machine.getEnergyStorage().setEnergy(baseDraw(helper));
        fillInput(machine, 1);

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(machine.isDark(),
                        "the machine that cannot pay its draw is not dark"))
                .thenExecute(() -> {
                    helper.assertTrue(!machine.isPowered(),
                            "the machine with NO_POWER shows the powered dot");
                    machine.setItem(TestMachine.SLOT_INPUT, ItemStack.EMPTY);
                })
                .thenExecuteAfter(SETTLE_TICKS, () -> helper.assertTrue(machine.isPowered(),
                        "the idle machine that holds the base draw shows no power"))
                .thenSucceed();
    }

    /**
     * A master whose part cell would stand above the world (a command can place one) is removed
     * at its first tick by the break rule, as a master with a cell gone, and is not checked again
     * at each tick. The master is set at the top layer of the world, in this test's column; the
     * base it drops is taken out of the world before it can fall.
     */
    public static void aMachineWithACellAboveTheWorldIsRemoved(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos top = helper.absolutePos(new BlockPos(3, FLOOR_Y, 3)).atY(level.getMaxY());
        level.setBlock(top, TestMachineInit.MACHINE.block().get().defaultBlockState(),
                Block.UPDATE_ALL);

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(level.getBlockState(top).isAir(),
                        "the master under the top of the world still stands"))
                .thenExecute(() -> {
                    for (ItemEntity item : level.getEntities(EntityTypes.ITEM,
                            new AABB(top).inflate(DROP_RADIUS), Entity::isAlive)) {
                        item.discard();
                    }
                })
                .thenSucceed();
    }

    /**
     * Loads the machine again: a save of its block entity is loaded into a new block entity, as
     * a chunk load makes one, which takes the old one's place in the level.
     *
     * @return the new block entity
     */
    private static TestMachineBlockEntity replaceWithLoadedCopy(GameTestHelper helper,
            TestMachineBlockEntity machine) {
        TestMachineBlockEntity copy = savedAndLoaded(helper, machine);
        helper.getLevel().setBlockEntity(copy);
        return copy;
    }

    /** Puts the top on a base-only machine through a survival player's use on its upper cell. */
    private static void addTop(GameTestHelper helper, BlockPos master) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(topItem()));
        use(helper, player, master.above(), Direction.NORTH);
        assertParts(helper, master, 3);
    }

    /**
     * Offers {@code LOOKUP_OFFER_FE} through the loader's energy lookup at the east face of
     * {@code cell} and moves what the block accepts.
     *
     * @return the energy that the block accepted
     */
    private static int offerThroughLookup(GameTestHelper helper, BlockPos cell) {
        return Services.PLATFORM.insertEnergy(helper.getLevel(), helper.absolutePos(cell),
                Direction.EAST, LOOKUP_OFFER_FE, false);
    }
}
