package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.FLOOR_Y;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.assertTripped;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.networkAt;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.placeConsumer;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.placeGenerator;

import java.util.HashSet;
import java.util.Set;
import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.block.ElectricFencePostBlock;
import net.dumbcode.projectnublar.block.entity.BlockEntityElectricFencePole;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.AllowedTick;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.Lab;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * GameTests of other mods' cables (F1.11 Task 9). The GameTest cable ({@link TestCableBlock})
 * stands in for an energy cable of another mod: it moves energy only through each loader's energy
 * lookup, so these tests prove that interface with no other mod (D472). A cable takes a generator's
 * output, up to the rated output per tick, but only what the generator's network leaves: the
 * network's running draws come first (plan decision 7). A cable fills a machine, and that machine
 * runs on past its 5 s on its own charge; a conduit and a fence post accept nothing from a cable, a
 * machine gives nothing to it, and a tripped generator gives it nothing.
 *
 * <p>Every test uses the herd arena template and {@code minecraft:default}, with the default
 * config, where Fabric's {@code power.team_reborn_energy_bridge} is on; with it off, each test
 * fails at once and says so. {@link PowerTestInit} registers the bodies, and {@code
 * ModGameTestProvider} writes their test instances.
 *
 * <p>The game ticks the level, then the GameTests, in each server tick. In a level tick the block
 * entities tick in the order in which the test placed them, and the power network manager feeds the
 * networks at the end. Each test places a cable after the generator that it touches, so the cable
 * takes at its tick after the generator burned, before the network's feed: the order in which a
 * cable could take a running machine's draw if the generator let it.
 *
 * <p><b>Time limits</b> (the {@code max_ticks} in {@code ModGameTestProvider}): 260 for {@code
 * anoutsidecablepowersamachine} (one 200-tick job from about tick 2, then the buffer fills); 120
 * for {@code runningmachinesgettheirdrawbeforeanoutsidecable} (3 + 100 ticks), 260 for surplus
 * recovery (101 ticks to go dark and 111 ticks to prove that work continues), 40 for the others (3
 * + 20 ticks).
 */
public final class PowerInteropGameTests {
    /** Ticks before a test reads its first values: the network is built and has fed. */
    private static final int SETTLE_TICKS = 3;

    /** Ticks over which a test watches a cable that must move nothing or the full output. */
    private static final int WATCH_TICKS = 20;

    /** Ticks over which the order test watches the starter lab and the cable. */
    private static final int LONG_WATCH_TICKS = 100;

    /** Cobblestone in each lab machine: two runs, more than the order test lasts. */
    private static final int LAB_COBBLESTONE = 2;

    /** The name that the Fabric platform helper gives. */
    private static final String FABRIC = "Fabric";

    /** Where the generator of the small layouts stands. */
    private static final BlockPos GENERATOR = new BlockPos(2, FLOOR_Y, 2);

    /** Where the cable of the small layouts stands: east of the generator. */
    private static final BlockPos CABLE = GENERATOR.east();

    /** The master of a Test Machine east of the cable; it does not touch the generator. */
    private static final BlockPos MACHINE_MASTER = CABLE.east();

    private PowerInteropGameTests() {
        throw new AssertionError("No instances");
    }

    /** A real outside transfer wakes a dark machine without losing its saved surplus. */
    public static void anOutsideCableWakesAMachineAboveItsCapacity(GameTestHelper helper) {
        assertLookupBridged(helper);
        var machine = PowerNetworkGameTests.placeAssembledTestMachine(helper, MACHINE_MASTER);
        var buffer = machine.getEnergyStorage();
        helper.assertValueEqual(buffer.getCapacity(), 6000, "normal capacity");
        buffer.setEnergy(9000);
        helper.setBlock(CABLE, BlockInit.POWER_CONDUIT.get());
        var pos = machine.getBlockPos();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(machine.isDark(), "still lit"))
                .thenExecute(() -> {
                    helper.assertValueEqual(buffer.getEnergy(), 9000, "saved surplus");
                    helper.assertValueEqual(machine.roomFe(), 0, "room for the Nublar line");
                    helper.assertValueEqual(machine.fill(1), 0, "network filled above capacity");
                    helper.assertValueEqual(push(helper, pos, true), 1, "simulated push");
                    helper.assertValueEqual(buffer.getEnergy(), 9000, "simulation changed FE");
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(machine.isDark(), "simulation woke the machine");
                            helper.assertValueEqual(push(helper, pos, false), 1, "first push");
                            helper.assertValueEqual(push(helper, pos, false), 0, "second push");
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(machine.isPowered(), "no light after a real fill");
                            helper.assertValueEqual(buffer.getEnergy(), 9001, "received FE");
                            machine.setItem(
                                    TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE));
                        })
                .thenExecuteAfter(1, () -> helper.assertTrue(machine.isActive(), "no work"))
                .thenExecuteFor(
                        110, () -> helper.assertValueEqual(push(helper, pos, false), 1, "cable FE"))
                .thenExecute(() -> {
                    helper.assertValueEqual(PowerFlowFixtures.work(machine), 111L, "paid ticks");
                    helper.assertValueEqual(buffer.getEnergy(), 9001 + 110 - 111 * 20, "FE left");
                })
                .thenSucceed();
    }

    private static int push(GameTestHelper helper, BlockPos pos, boolean simulate) {
        return Services.PLATFORM.insertEnergy(helper.getLevel(), pos, Direction.EAST, 20, simulate);
    }

    /** Each receiver has the full offer to itself. A socket cannot starve a wrong face. */
    public static void theGeneratorPushesOnlyAtItsSockets(GameTestHelper helper) {
        assertLookupBridged(helper);
        var placed = AdvancedGeneratorFixtures.charged(helper);
        BlockPos core = AdvancedGeneratorFixtures.CORE;
        Set<BlockPos> outside = new HashSet<>();
        AdvancedGeneratorCells.forEachOutsideNeighbour(
                core, Direction.NORTH, (pos, face) -> outside.add(pos));
        helper.assertValueEqual(outside.size(), 40, "outside places");
        BlockPos left = core.north().west();
        BlockPos right = core.north().east(2);
        helper.assertTrue(outside.remove(left) && outside.remove(right), "missing sockets");
        checkPush(placed, left, 400);
        checkPush(placed, right, 400);
        for (BlockPos pos : outside) {
            checkPush(placed, pos, 0);
        }
        helper.succeed();
    }

    private static void checkPush(AdvancedGeneratorFixtures placed, BlockPos pos, int expected) {
        var helper = placed.helper();
        var core = placed.core();
        placeCable(helper, pos).receiveOnly();
        AllowedTick.allow(core, helper.getLevel());
        core.buffer().setEnergy(400);
        core.leaveForOutside(400);
        core.tick(helper.getLevel(), core.getBlockPos(), core.getBlockState(), core);
        assertPush(helper, pos, expected);
        placed.assertStored(400 - expected);
        helper.destroyBlock(pos);
    }

    /** With the same released charge and cable, only a complete generator can push. */
    public static void anUnfinishedGeneratorPushesNothing(GameTestHelper helper) {
        assertLookupBridged(helper);
        BlockPos pos = AdvancedGeneratorFixtures.CORE.north().west();
        var working = AdvancedGeneratorFixtures.charged(helper);
        checkPush(working, pos, 400);
        helper.getLevel().removeBlock(working.core().getBlockPos(), false);
        checkPush(AdvancedGeneratorFixtures.unfinished(helper), pos, 0);
        helper.succeed();
    }

    /** The same socket and receiver work after the console goes on, with no cable update. */
    public static void aGeneratorThatTickedUnfinishedPushesAfterItsLastPart(GameTestHelper helper) {
        assertLookupBridged(helper);
        var placed = AdvancedGeneratorFixtures.unfinished(helper);
        BlockPos pos = AdvancedGeneratorFixtures.CORE.north().east(2);
        placeCable(helper, pos).receiveOnly();
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertPush(helper, pos, 0);
                            placed.assertStored(400);
                            placed.finishAssembly();
                        })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertPush(helper, pos, 400);
                            placed.assertStored(0);
                        })
                .thenSucceed();
    }

    /** A Basic Generator still serves pulls and pushes on each of its six faces. */
    public static void aBasicGeneratorStillGivesOnAllSides(GameTestHelper helper) {
        assertLookupBridged(helper);
        var basic = placeGenerator(helper, GENERATOR);
        var level = helper.getLevel();
        for (Direction side : Direction.values()) {
            BlockPos pos = GENERATOR.relative(side);
            placeCable(helper, pos).receiveOnly();
            AllowedTick.allow(basic, level);
            basic.buffer().setEnergy(200);
            basic.leaveForOutside(200);
            int drawn =
                    Services.PLATFORM.extractEnergy(level, basic.getBlockPos(), side, 100, false);
            helper.assertValueEqual(drawn, 100, "pull on " + side);
            helper.assertValueEqual(basic.buffer().getEnergy(), 100, "after pull on " + side);
            basic.tick(level, basic.getBlockPos(), basic.getBlockState(), basic);
            assertPush(helper, pos, 100);
            helper.assertValueEqual(basic.buffer().getEnergy(), 0, "after push on " + side);
            helper.destroyBlock(pos);
        }
        helper.succeed();
    }

    /** A cable placed after the first scan receives a push before the next periodic scan. */
    public static void advancedGeneratorBasePushesToANewCableOnTheNextTick(GameTestHelper helper) {
        assertLookupBridged(helper);
        EnergyStorage basic = placeGenerator(helper, GENERATOR).buffer();
        basic.setEnergy(5000);
        BlockPos creativePos = GENERATOR.east(4);
        helper.setBlock(creativePos, BlockInit.CREATIVE_GENERATOR.get());
        EnergyStorage creative =
                helper.getBlockEntity(creativePos, GeneratorBlockEntity.class).buffer();
        BlockPos creativeCable = creativePos.east();

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            helper.assertValueEqual(basic.getEnergy(), 5000, "Basic before push");
                            helper.assertValueEqual(
                                    creative.getEnergy(), 99_999, "Creative before push");
                            placeCable(helper, CABLE).receiveOnly();
                            placeCable(helper, creativeCable).receiveOnly();
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertPush(helper, CABLE, 200);
                            assertPush(helper, creativeCable, 256);
                            helper.assertValueEqual(basic.getEnergy(), 4800, "Basic after push");
                            helper.assertValueEqual(
                                    creative.getEnergy(), 99_743, "Creative after push");
                        })
                .thenSucceed();
    }

    private static void assertPush(GameTestHelper helper, BlockPos pos, int expectedFe) {
        TestCableBlockEntity cable = helper.getBlockEntity(pos, TestCableBlockEntity.class);
        helper.assertValueEqual(cable.takenFe(), 0L, "FE pulled by the cable at " + pos);
        helper.assertValueEqual(cable.heldFe(), expectedFe, "FE pushed to the cable at " + pos);
    }

    /**
     * A cable carries a generator's energy into a machine (spec F1.11, "Outside cables"): a Basic
     * Generator with coal, a cable east of it at the height of a Test Machine's upper cell, and the
     * machine, whose master stands below that cell and touches neither the generator nor its
     * network. The machine starts with an empty buffer and one cobblestone. It never shows "No
     * power", finishes its 200-tick job, which is longer than its 5 s on its own charge, and its
     * buffer then fills up: each fill from the cable counts as energy coming in (plan decision 20).
     */
    public static void anOutsideCablePowersAMachine(GameTestHelper helper) {
        assertLookupBridged(helper);
        BlockPos generatorPos = GENERATOR.above();
        GeneratorBlockEntity generator = placeGenerator(helper, generatorPos);
        generator.setItem(0, new ItemStack(Items.COAL));
        TestCableBlockEntity cable = placeCable(helper, generatorPos.east());
        TestMachineBlockEntity machine =
                PowerNetworkGameTests.placeAssembledTestMachine(helper, MACHINE_MASTER);
        machine.getEnergyStorage().setEnergy(0);
        machine.setItem(TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE));
        helper.onEachTick(() ->
                helper.assertFalse(
                        machine.isDark(),
                        "the machine that the cable feeds shows \"No power\" at tick "
                                + helper.getTick()));

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            helper.assertFalse(
                                    networkAt(helper, generatorPos)
                                            .hasEndpoint(helper.absolutePos(MACHINE_MASTER)),
                                    "the machine is on the generator's network");
                            helper.assertTrue(
                                    cable.givenFe() > 0, "the cable gave the machine nothing");
                        })
                .thenWaitUntil(() -> {
                    helper.assertValueEqual(
                            machine.getItem(TestMachine.SLOT_OUTPUT).getCount(),
                            1,
                            "finished runs of the machine that the cable feeds");
                    helper.assertValueEqual(
                            machine.getEnergyStorage().getEnergy(),
                            TestMachine.ENERGY_CAPACITY_FE,
                            "FE in the buffer of the machine that the cable feeds");
                })
                .thenSucceed();
    }

    /**
     * A cable can take a generator's full output (backlog F1.11, "No export cap"): a full Basic
     * Generator with no fuel and nothing on its network gives the cable east of it exactly its
     * rated output, 200 FE, at every tick.
     */
    public static void anOutsideCableTakesTheFullOutput(GameTestHelper helper) {
        assertLookupBridged(helper);
        GeneratorBlockEntity generator = placeGenerator(helper, GENERATOR);
        EnergyStorage buffer = generator.buffer();
        buffer.setEnergy(buffer.getCapacity());
        TestCableBlockEntity cable = placeCable(helper, CABLE);
        long[] start = new long[3];

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            start[0] = cable.takenFe();
                            start[1] = buffer.getEnergy();
                            start[2] = helper.getTick();
                        })
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            long expected =
                                    (helper.getTick() - start[2])
                                            * NublarConfig.basicOutputFePerTick();
                            helper.assertValueEqual(
                                    cable.takenFe() - start[0],
                                    expected,
                                    "FE that the cable took since tick " + start[2]);
                            helper.assertValueEqual(
                                    start[1] - buffer.getEnergy(),
                                    expected,
                                    "FE that the generator gave since tick " + start[2]);
                        })
                .thenSucceed();
    }

    /**
     * A conduit and a fence post accept no outside cable (spec F1.11, "Outside cables"): a loader's
     * energy lookup finds no storage on any face of a conduit or of any block of a Low Security
     * post column, and a cable that holds energy from a full generator gives none to the conduit
     * south of it or to the post east of it. Neither touches the generator.
     */
    public static void anOutsideCableCannotFillAConduitOrAPost(GameTestHelper helper) {
        assertLookupBridged(helper);
        GeneratorBlockEntity generator = placeGenerator(helper, GENERATOR);
        EnergyStorage buffer = generator.buffer();
        buffer.setEnergy(buffer.getCapacity());
        TestCableBlockEntity cable = placeCable(helper, CABLE);
        BlockPos conduit = CABLE.south();
        helper.setBlock(conduit, BlockInit.POWER_CONDUIT.get());
        BlockPos post = CABLE.east();
        helper.setBlock(post, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get());

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            helper.assertTrue(
                                    cable.heldFe() > 0, "the cable holds no energy to give");
                            assertClosed(helper, conduit, "the conduit");
                            int rows = 0;
                            for (BlockPos block = post;
                                    helper.getBlockState(block).getBlock()
                                            instanceof ElectricFencePostBlock;
                                    block = block.above()) {
                                assertClosed(helper, block, "post block " + block);
                                rows++;
                            }
                            helper.assertTrue(rows > 0, "no post stands at " + post);
                        })
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            helper.assertValueEqual(cable.givenFe(), 0L, "FE that the cable gave");
                            helper.assertValueEqual(
                                    helper.getBlockEntity(post, BlockEntityElectricFencePole.class)
                                            .getEnergyStorage()
                                            .getEnergy(),
                                    0,
                                    "FE in the post's pole");
                        })
                .thenSucceed();
    }

    /**
     * A cable cannot drain a machine (backlog F1.11: machines accept a cable's energy, they do not
     * give it): a loader's energy lookup takes nothing from any face of either cell of a full, idle
     * Test Machine, and the two cables west of its cells take nothing from it.
     */
    public static void anOutsideCableCannotDrainAMachine(GameTestHelper helper) {
        assertLookupBridged(helper);
        TestMachineBlockEntity machine =
                PowerNetworkGameTests.placeAssembledTestMachine(helper, MACHINE_MASTER);
        TestCableBlockEntity lower = placeCable(helper, MACHINE_MASTER.west());
        TestCableBlockEntity upper = placeCable(helper, MACHINE_MASTER.west().above());

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            for (BlockPos cell :
                                    new BlockPos[] {MACHINE_MASTER, MACHINE_MASTER.above()}) {
                                for (Direction side : Direction.values()) {
                                    helper.assertValueEqual(
                                            Services.PLATFORM.extractEnergy(
                                                    helper.getLevel(),
                                                    helper.absolutePos(cell),
                                                    side,
                                                    TestMachine.ENERGY_CAPACITY_FE,
                                                    false),
                                            0,
                                            "FE that a lookup took from machine cell "
                                                    + cell
                                                    + " on its "
                                                    + side
                                                    + " face");
                                }
                            }
                        })
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    lower.takenFe() + upper.takenFe(),
                                    0L,
                                    "FE that the cables took from the machine");
                            helper.assertValueEqual(
                                    machine.getEnergyStorage().getEnergy(),
                                    TestMachine.ENERGY_CAPACITY_FE,
                                    "FE in the machine's buffer");
                        })
                .thenSucceed();
    }

    /**
     * A tripped generator gives nothing to a cable (plan, Task 9): a Basic Generator with coal and
     * a full buffer, a GameTest consumer east of it whose rated draw is 1 FE per tick above the
     * generator's output, so the network trips, and a cable west of it. The cable never takes
     * anything, a loader's lookup takes nothing from the generator, and its buffer stays as it is.
     */
    public static void aTrippedGeneratorGivesNothingToACable(GameTestHelper helper) {
        assertLookupBridged(helper);
        GeneratorBlockEntity generator = placeGenerator(helper, GENERATOR);
        generator.setItem(0, new ItemStack(Items.COAL));
        EnergyStorage buffer = generator.buffer();
        buffer.setEnergy(buffer.getCapacity());
        placeConsumer(helper, GENERATOR.east())
                .setRatedDrawFePerTick(NublarConfig.basicOutputFePerTick() + 1);
        TestCableBlockEntity cable = placeCable(helper, GENERATOR.west());

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () ->
                                helper.assertValueEqual(
                                        Services.PLATFORM.extractEnergy(
                                                helper.getLevel(),
                                                helper.absolutePos(GENERATOR),
                                                Direction.WEST,
                                                NublarConfig.basicOutputFePerTick(),
                                                true),
                                        0,
                                        "FE that a lookup could take from the tripped generator"))
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertTripped(helper, generator, true, "by its consumer's draw");
                            helper.assertValueEqual(cable.takenFe(), 0L, "FE that the cable took");
                            helper.assertValueEqual(
                                    buffer.getEnergy(),
                                    buffer.getCapacity(),
                                    "FE in the tripped generator");
                        })
                .thenSucceed();
    }

    /**
     * The network's running draws come before a cable (plan decision 7; the Task 5 review): the
     * starter lab (180 FE per tick) on a Basic Generator with coal and an empty buffer, so the
     * generator has only the 200 FE that it makes each tick, every consumer buffer full, and a
     * hungry cable south of the generator. Over 100 ticks every lab machine works at every tick and
     * its buffer is full after each feed, every consumer stays powered and full, and the cable
     * takes exactly what the lab leaves: the output less the lab's draw, 20 FE per tick.
     */
    public static void runningMachinesGetTheirDrawBeforeAnOutsideCable(GameTestHelper helper) {
        assertLookupBridged(helper);
        Lab lab = Lab.place(helper);
        lab.generator.setItem(0, new ItemStack(Items.COAL));
        lab.fillMachines(LAB_COBBLESTONE);
        for (TestConsumerBlockEntity consumer : lab.consumers) {
            consumer.fill(TestConsumerBlockEntity.CAPACITY_FE);
        }
        TestCableBlockEntity cable = placeCable(helper, Lab.GENERATOR.south());
        long[] work = new long[lab.machines.length];
        long[] start = new long[2];

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            lab.readWork(work);
                            start[0] = cable.takenFe();
                            start[1] = helper.getTick();
                        })
                .thenExecuteFor(
                        LONG_WATCH_TICKS,
                        () -> {
                            String when = "with a cable at the generator";
                            assertTripped(helper, lab.generator, false, when);
                            lab.assertEachMachineWorkedEveryTick(helper, work, start[1], when);
                            lab.assertMachineBuffersFull(helper, when);
                            lab.assertConsumersPowered(helper, true, when);
                            for (int i = 0; i < lab.consumers.length; i++) {
                                helper.assertValueEqual(
                                        lab.consumers[i].energyFe(),
                                        TestConsumerBlockEntity.CAPACITY_FE,
                                        "FE in consumer " + i + " " + when);
                            }
                            helper.assertValueEqual(
                                    cable.takenFe() - start[0],
                                    (helper.getTick() - start[1])
                                            * (NublarConfig.basicOutputFePerTick()
                                                    - lab.demandFePerTick()),
                                    "FE that the cable took since tick " + start[1]);
                        })
                .thenSucceed();
    }

    /** Places a GameTest cable and returns its block entity. */
    private static TestCableBlockEntity placeCable(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, PowerTestInit.CABLE.get());
        return helper.getBlockEntity(pos, TestCableBlockEntity.class);
    }

    /**
     * Fails unless a loader's energy lookup finds no storage on any face of the block at {@code
     * pos}: an insert and an extract of one tick's output both move 0 FE.
     */
    private static void assertClosed(GameTestHelper helper, BlockPos pos, String what) {
        BlockPos absolute = helper.absolutePos(pos);
        int amount = NublarConfig.basicOutputFePerTick();
        for (Direction side : Direction.values()) {
            helper.assertValueEqual(
                    Services.PLATFORM.insertEnergy(helper.getLevel(), absolute, side, amount, true),
                    0,
                    "FE that a lookup could put into " + what + " on its " + side + " face");
            helper.assertValueEqual(
                    Services.PLATFORM.extractEnergy(
                            helper.getLevel(), absolute, side, amount, true),
                    0,
                    "FE that a lookup could take from " + what + " on its " + side + " face");
        }
    }

    /**
     * Fails unless the loader's energy lookup reaches Nublar blocks: always on NeoForge, and on
     * Fabric while {@code power.team_reborn_energy_bridge} is on, its default.
     */
    private static void assertLookupBridged(GameTestHelper helper) {
        helper.assertTrue(
                !FABRIC.equals(Services.PLATFORM.getPlatformName())
                        || NublarConfig.teamRebornEnergyBridge(),
                "the cable tests need power.team_reborn_energy_bridge on, its default");
    }
}
