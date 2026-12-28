package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.FLOOR_Y;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.Lab;
import net.dumbcode.projectnublar.power.LineRecord;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Measures the time of one member tick of a replay, for the constant {@link
 * PowerNetworkManager#REPLAY_MEMBER_TICKS_PER_LEVEL_TICK}: 10 ms divided by the largest of the four
 * times, rounded down to a hundred. The numbers are in the log; no test fails for a time. Each test
 * needs an environment of its own, in which the time away is on.
 *
 * <p>In each tick of the server the lines go back to their first state, owe some ticks, and the
 * test calls the start of the next tick itself, with a clock around it. Three other labs work
 * beside them.
 */
public final class AwayLineCostGameTests {
    private static final int JOIN_TICKS = 3;

    /** The turns that let the compiler do its work, and those that count. */
    private static final int WARM_UP_TURNS = 40;

    private static final int MEASURED_TURNS = 21;

    /** The fewest ticks that a line owes in a turn. */
    private static final int LEAST_TICKS = 100;

    private static final int ROW = 6;

    private static final ThreadMXBean THREADS = ManagementFactory.getThreadMXBean();

    private AwayLineCostGameTests() {
        throw new AssertionError("No instances");
    }

    /** The lab of the acceptance test: a Basic Generator with coal and a Processor at work. */
    public static void theCostOfALabWithTwoMembers(GameTestHelper helper) {
        Lab lab = workingLab(helper, new BlockPos(3, FLOOR_Y, 3));
        measure(helper, "a generator and a Processor", List.of(lab.generator()), List.of(lab));
    }

    /** An Incubator with nine eggs, whose arm turns one of them after the other. */
    public static void theCostOfAnIncubatorWithNineEggs(GameTestHelper helper) {
        BlockPos master = new BlockPos(3, FLOOR_Y, 3);
        var incubator = IncubatorFixtures.place(helper, master);
        IncubatorFixtures.fillBuffer(incubator);
        IncubatorFixtures.takeIn(helper, incubator, 64);
        IncubatorFixtures.fillBed(helper, incubator);
        IncubatorFixtures.setTurnWaits(
                helper, incubator, 0, 100, 200, 300, 400, 500, 600, 700, 800);
        helper.setBlock(master.east(), BlockInit.CREATIVE_GENERATOR.get());
        measure(
                helper,
                "a generator and an Incubator with nine eggs",
                List.of(helper.absolutePos(master.east())),
                List.of());
    }

    /** One line of thirty members at work and twenty remembered loads. */
    public static void theCostOfALineOfThirtyMembers(GameTestHelper helper) {
        for (TestMachineBlockEntity machine :
                AwayLineFixtures.longLine(helper, ROW, AwayLineFixtures.LONG_RUN)) {
            machine.setItem(TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE, 64));
        }
        measure(
                helper,
                "a line of thirty members",
                List.of(AwayLineFixtures.longLineGenerator(helper, ROW)),
                List.of());
    }

    /** Twenty labs of two members that come back in the same tick. */
    public static void theCostOfTwentyLinesAtOnce(GameTestHelper helper) {
        List<Lab> labs = new ArrayList<>();
        List<BlockPos> generators = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            Lab lab = workingLab(helper, new BlockPos(3 + i % 4 * 5, FLOOR_Y, 2 + i / 4 * 4));
            labs.add(lab);
            generators.add(lab.generator());
        }
        measure(helper, "twenty labs at once", generators, labs);
    }

    private static Lab workingLab(GameTestHelper helper, BlockPos master) {
        Lab lab = AwayLineFixtures.compact(helper, master, BlockInit.BASIC_GENERATOR.get());
        lab.stock(10, 10);
        return lab;
    }

    /**
     * Runs the turns of the lines of these generators and writes the result to the log. The time of
     * the thread leaves out what another program or the garbage collector took from a turn.
     *
     * @param labs the labs to remove at the end
     */
    private static void measure(
            GameTestHelper helper, String what, List<BlockPos> generators, List<Lab> labs) {
        PowerNetworkManager.get(helper.getLevel())
                .setReplayBudgetForTests(PowerNetworkManager.REPLAY_MEMBER_TICKS_PER_LEVEL_TICK);
        List<Lab> toClear = new ArrayList<>(labs);
        for (int i = 0; i < 3; i++) {
            toClear.add(workingLab(helper, new BlockPos(3 + i * 5, FLOOR_Y, 21)));
        }
        List<BlockEntity> members = new ArrayList<>();
        List<CompoundTag> atStart = new ArrayList<>();
        long[] nanosOfMemberTick = new long[MEASURED_TURNS];
        long[] threadNanosOfTurn = new long[MEASURED_TURNS];
        long[] longestTurn = new long[1];

        GameTestSequence sequence =
                helper.startSequence()
                        .thenExecuteAfter(
                                JOIN_TICKS,
                                () -> {
                                    readMembers(helper, generators, members, atStart);
                                });
        for (int turn = 0; turn < WARM_UP_TURNS + MEASURED_TURNS; turn++) {
            int measured = turn - WARM_UP_TURNS;
            sequence.thenExecuteAfter(
                    1,
                    () -> {
                        for (int i = 0; i < members.size(); i++) {
                            GridMemoryFixtures.load(helper, members.get(i), atStart.get(i));
                        }
                        long before = memberTicks(helper, generators);
                        setBack(helper, generators, members.size());
                        long threadStart = THREADS.getCurrentThreadCpuTime();
                        long start = System.nanoTime();
                        PowerNetworkManager.get(helper.getLevel()).beforeTick(helper.getLevel());
                        long nanos = System.nanoTime() - start;
                        long threadNanos = THREADS.getCurrentThreadCpuTime() - threadStart;
                        long replayed = memberTicks(helper, generators) - before;
                        helper.assertTrue(replayed > 0, "nothing was replayed");
                        if (measured >= 0) {
                            nanosOfMemberTick[measured] = nanos / replayed;
                            threadNanosOfTurn[measured] = threadNanos;
                            longestTurn[0] = Math.max(longestTurn[0], nanos);
                        }
                    });
        }
        sequence.thenExecute(
                        () -> {
                            Arrays.sort(nanosOfMemberTick);
                            Arrays.sort(threadNanosOfTurn);
                            Constants.LOG.info(
                                    "Replay cost of {}: median {} ns for a member tick, longest turn"
                                            + " {} us; thread time: median turn {} us, longest {} us",
                                    what,
                                    nanosOfMemberTick[MEASURED_TURNS / 2],
                                    longestTurn[0] / 1_000,
                                    threadNanosOfTurn[MEASURED_TURNS / 2] / 1_000,
                                    threadNanosOfTurn[MEASURED_TURNS - 1] / 1_000);
                            toClear.forEach(Lab::clear);
                        })
                .thenSucceed();
    }

    private static void readMembers(
            GameTestHelper helper,
            List<BlockPos> generators,
            List<BlockEntity> members,
            List<CompoundTag> atStart) {
        ServerLevel level = helper.getLevel();
        for (BlockPos generator : generators) {
            for (LineRecord.Member member : recordAt(helper, generator).members()) {
                BlockEntity found = level.getBlockEntity(BlockPos.of(member.pos()));
                members.add(found);
                atStart.add(found.saveWithoutMetadata(level.registryAccess()));
            }
        }
    }

    /** Sets the lines back by a whole budget of ticks. */
    private static void setBack(GameTestHelper helper, List<BlockPos> generators, int allMembers) {
        int ticks =
                Math.max(
                        LEAST_TICKS,
                        PowerNetworkManager.REPLAY_MEMBER_TICKS_PER_LEVEL_TICK / allMembers);
        for (BlockPos generator : generators) {
            PowerNetworkManager.get(helper.getLevel()).setBackForTests(generator, ticks);
        }
    }

    /** Returns the member ticks that the lines replayed since their records were made. */
    private static long memberTicks(GameTestHelper helper, List<BlockPos> generators) {
        long sum = 0;
        for (BlockPos generator : generators) {
            LineRecord record = recordAt(helper, generator);
            sum += record.replayedTicks() * record.members().size();
        }
        return sum;
    }

    private static LineRecord recordAt(GameTestHelper helper, BlockPos member) {
        LineRecord record = PowerNetworkManager.get(helper.getLevel()).recordAt(member);
        helper.assertTrue(record != null, "no record knows " + member);
        return record;
    }
}
