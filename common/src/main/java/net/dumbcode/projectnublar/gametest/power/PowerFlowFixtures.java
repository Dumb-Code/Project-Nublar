package net.dumbcode.projectnublar.gametest.power;

import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.power.PowerNetwork;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.ServerLevelData;
import org.jetbrains.annotations.Nullable;

/**
 * The fixtures that the energy flow tests ({@link PowerFlowGameTests}), the overload tests ({@link
 * PowerOverloadGameTests}) and the hover tests ({@link GeneratorHoverGameTests}) share: the starter
 * lab ({@link Lab}), a watch of its machines ({@link LabWatch}), the energy sums of a lab ({@link
 * EnergySnapshot}), and small helpers.
 */
final class PowerFlowFixtures {
    /** The arena floor is template y=0; blocks stand at y=1. */
    static final int FLOOR_Y = 1;

    /**
     * Cobblestone in each machine of a running lab: two runs, more than any of these tests lasts.
     */
    private static final int RUNNING_LAB_COBBLESTONE = 2;

    private PowerFlowFixtures() {
        throw new AssertionError("No instances");
    }

    /** Places a Basic Generator and returns its block entity. */
    static GeneratorBlockEntity placeGenerator(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, BlockInit.BASIC_GENERATOR.get());
        return helper.getBlockEntity(pos, GeneratorBlockEntity.class);
    }

    /**
     * Runs one more power tick inside a GameTest step, at the game time after the present one: each
     * line gets its verdict, {@code blockEntities} runs the ticks of the block entities, and the
     * networks feed. A line waits when a member of it did not tick. The level has its own game time
     * back at the end.
     *
     * @param level the level of the test
     * @param blockEntities ticks each generator and lab machine of the lines that the test reads
     */
    static void runPowerTick(ServerLevel level, Runnable blockEntities) {
        PowerNetworkManager manager = PowerNetworkManager.get(level);
        ServerLevelData time = level.getServer().getWorldData().overworldData();
        long now = level.getGameTime();
        manager.beforeTick(level);
        try {
            time.setGameTime(now + 1);
            blockEntities.run();
            manager.tick(level);
        } finally {
            time.setGameTime(now);
        }
    }

    /** Places a GameTest consumer and returns its block entity. */
    static TestConsumerBlockEntity placeConsumer(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, PowerTestInit.CONSUMER.get());
        return helper.getBlockEntity(pos, TestConsumerBlockEntity.class);
    }

    /**
     * Places the starter lab with {@code coal} coal in the generator, a full generator buffer and
     * cobblestone in each machine, so it runs at 180 FE per tick.
     */
    static Lab placeRunningLab(GameTestHelper helper, int coal) {
        Lab lab = Lab.place(helper);
        lab.generator.setItem(0, new ItemStack(Items.COAL, coal));
        EnergyStorage buffer = lab.generator.getEnergyStorage();
        buffer.setEnergy(buffer.getCapacity());
        lab.fillMachines(RUNNING_LAB_COBBLESTONE);
        return lab;
    }

    /** Fails unless the generator's tripped flag is {@code tripped}. */
    static void assertTripped(
            GameTestHelper helper, GeneratorBlockEntity generator, boolean tripped, String when) {
        helper.assertValueEqual(generator.isTripped(), tripped, "the generator tripped " + when);
    }

    /** Returns a Test Machine's work: its finished runs times the run time, plus its progress. */
    static long work(TestMachineBlockEntity machine) {
        return (long) machine.getItem(TestMachine.SLOT_OUTPUT).getCount()
                        * TestMachineBlockEntity.BASE_RUN_TIME_TICKS
                + machine.tasks().getFirst().progressTicks();
    }

    /** Returns the network of the conductor at {@code pos}; fails when it has none. */
    static PowerNetwork networkAt(GameTestHelper helper, BlockPos pos) {
        @Nullable PowerNetwork network = PowerNetworkGameTests.networkOf(helper, pos);
        if (network == null) {
            throw helper.assertionException(
                    Component.literal("the conductor at " + pos + " is on no network"));
        }
        return network;
    }

    /**
     * The starter lab: a Basic Generator at the west end of a run of twelve conduits, four Test
     * Machines south of the run and ten consumers north of it, 180 FE per tick in all (backlog
     * F1.11, "Balance"). The machines come with a full buffer (the Assembled item); the consumers
     * come empty.
     */
    static final class Lab {
        static final BlockPos GENERATOR = new BlockPos(1, FLOOR_Y, 2);
        static final BlockPos RUN_START = GENERATOR.east();
        static final int RUN_LENGTH = 12;

        /** The x of each machine's master, south of the run. */
        private static final int[] MACHINE_XS = {3, 6, 9, 12};

        private static final int CONSUMERS = 10;

        final GeneratorBlockEntity generator;
        final TestMachineBlockEntity[] machines = new TestMachineBlockEntity[MACHINE_XS.length];
        final TestConsumerBlockEntity[] consumers = new TestConsumerBlockEntity[CONSUMERS];

        private Lab(GameTestHelper helper) {
            this.generator = placeGenerator(helper, GENERATOR);
            PowerNetworkGameTests.placeRun(helper, RUN_START, RUN_LENGTH);
            for (int i = 0; i < MACHINE_XS.length; i++) {
                BlockPos master = new BlockPos(MACHINE_XS[i], FLOOR_Y, RUN_START.getZ() + 1);
                this.machines[i] = PowerNetworkGameTests.placeAssembledTestMachine(helper, master);
            }
            for (int i = 0; i < CONSUMERS; i++) {
                this.consumers[i] = placeConsumer(helper, RUN_START.east(i).north());
            }
        }

        static Lab place(GameTestHelper helper) {
            return new Lab(helper);
        }

        /** Returns the lab's rated draw: each machine's base draw and each consumer's draw. */
        int demandFePerTick() {
            return this.machines.length * NublarConfig.machineBaseDrawFePerTick()
                    + this.consumers.length * TestConsumerBlockEntity.DRAW_FE_PER_TICK;
        }

        void fillMachines(int cobblestone) {
            for (TestMachineBlockEntity machine : this.machines) {
                machine.setItem(
                        TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE, cobblestone));
            }
        }

        /** Empties every machine buffer; the consumers come empty. */
        void emptyMachineBuffers() {
            for (TestMachineBlockEntity machine : this.machines) {
                machine.getEnergyStorage().setEnergy(0);
            }
        }

        void readWork(long[] work) {
            for (int i = 0; i < this.machines.length; i++) {
                work[i] = work(this.machines[i]);
            }
        }

        /**
         * Fails unless each machine worked at every tick since {@code sinceTick}: its work rose
         * from {@code start} by exactly the ticks that passed. A machine works at most one tick of
         * work per tick, so a tick with no work shows as a shortfall.
         */
        void assertEachMachineWorkedEveryTick(
                GameTestHelper helper, long[] start, long sinceTick, String when) {
            long ticks = helper.getTick() - sinceTick;
            for (int i = 0; i < this.machines.length; i++) {
                helper.assertValueEqual(
                        work(this.machines[i]) - start[i],
                        ticks,
                        "ticks of work of lab machine "
                                + i
                                + " since tick "
                                + sinceTick
                                + " "
                                + when);
            }
        }

        /**
         * Fails unless each machine's buffer is full: the network paid each machine's draw at this
         * tick, so no machine ran on its own charge.
         */
        void assertMachineBuffersFull(GameTestHelper helper, String when) {
            for (int i = 0; i < this.machines.length; i++) {
                helper.assertValueEqual(
                        this.machines[i].getEnergyStorage().getEnergy(),
                        TestMachine.ENERGY_CAPACITY_FE,
                        "FE in the buffer of lab machine " + i + " " + when);
            }
        }

        void assertConsumersPowered(GameTestHelper helper, boolean powered, String when) {
            for (int i = 0; i < this.consumers.length; i++) {
                helper.assertValueEqual(
                        this.consumers[i].isPowered(),
                        powered,
                        "consumer " + i + " powered " + when);
            }
        }

        PowerNetwork network(GameTestHelper helper) {
            return networkAt(helper, GENERATOR);
        }
    }

    /**
     * Notes, once per tick, the first tick at which the lab's generator holds no energy and the
     * last tick at which each lab machine worked.
     */
    static final class LabWatch {
        private final Lab lab;
        private final long[] lastWork;
        final long[] lastAdvanceAt;
        long emptyAt = -1L;

        LabWatch(Lab lab) {
            this.lab = lab;
            this.lastWork = new long[lab.machines.length];
            this.lastAdvanceAt = new long[lab.machines.length];
            lab.readWork(this.lastWork);
        }

        void note(long tick) {
            if (this.emptyAt < 0L && this.lab.generator.getEnergyStorage().getEnergy() == 0) {
                this.emptyAt = tick;
            }
            for (int i = 0; i < this.lab.machines.length; i++) {
                long work = work(this.lab.machines[i]);
                if (work != this.lastWork[i]) {
                    this.lastWork[i] = work;
                    this.lastAdvanceAt[i] = tick;
                }
            }
        }
    }

    /**
     * The energy sums of a lab, read into a {@code long[]} at two moments: the fuel burn ticks
     * left, the energy in every buffer, and the energy that the machines and the consumers used.
     */
    static final class EnergySnapshot {
        static final int SIZE = 4;
        private static final int BURN_TICKS_LEFT = 0;
        private static final int STORED_FE = 1;
        private static final int MACHINE_WORK = 2;
        private static final int DRAINED_FE = 3;

        private EnergySnapshot() {
            throw new AssertionError("No instances");
        }

        static void read(Lab lab, long[] into) {
            into[BURN_TICKS_LEFT] = lab.generator.burnTicksLeft();
            long stored = lab.generator.getEnergyStorage().getEnergy();
            long machineWork = 0L;
            for (TestMachineBlockEntity machine : lab.machines) {
                stored += machine.getEnergyStorage().getEnergy();
                machineWork += work(machine);
            }
            long drained = 0L;
            for (TestConsumerBlockEntity consumer : lab.consumers) {
                stored += consumer.energyFe();
                drained += consumer.drainedFe();
            }
            into[STORED_FE] = stored;
            into[MACHINE_WORK] = machineWork;
            into[DRAINED_FE] = drained;
        }

        /**
         * Fails unless the fuel energy of the burn ticks used equals the change of the stored
         * energy plus the energy used. Each tick of work took one base draw. The lit coal lasts
         * longer than the test, so no new item is lit between the two reads.
         */
        static void assertBalanced(GameTestHelper helper, long[] start, long[] end) {
            long fuelFe =
                    (start[BURN_TICKS_LEFT] - end[BURN_TICKS_LEFT])
                            * NublarConfig.basicOutputFePerTick();
            long usedFe =
                    (end[MACHINE_WORK] - start[MACHINE_WORK])
                                    * NublarConfig.machineBaseDrawFePerTick()
                            + (end[DRAINED_FE] - start[DRAINED_FE]);
            long storedFe = end[STORED_FE] - start[STORED_FE];
            helper.assertTrue(
                    fuelFe > 0 && usedFe > 0,
                    "nothing burned or nothing was used: fuel "
                            + fuelFe
                            + " FE, used "
                            + usedFe
                            + " FE");
            helper.assertValueEqual(
                    storedFe + usedFe,
                    fuelFe,
                    "stored change "
                            + storedFe
                            + " FE plus used "
                            + usedFe
                            + " FE against the fuel's energy");
        }
    }
}
