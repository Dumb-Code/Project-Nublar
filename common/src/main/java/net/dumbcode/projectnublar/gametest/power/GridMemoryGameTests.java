package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.FLOOR_Y;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.NOT_TICKING_CHUNKS_APART;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.UNLOADED_CHUNKS_APART;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.chunkWait;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.energySum;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.fillBuffer;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.isLoaded;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.load;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.regionChunk;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.networkAt;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.placeConsumer;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.placeGenerator;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.work;

import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.HeldState;
import net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.SplitRun;
import net.dumbcode.projectnublar.power.PowerNetwork;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;

/**
 * GameTests of grid memory and the catch-up burn (F1.11 Task 7). While a generator's chunk is away
 * (not loaded, or loaded but ticking no block), its network keeps its last {@code powered} flag and
 * moves nothing, so the consumers on the loaded side keep their state and their energy, and a
 * machine runs at most 5 s on its own charge. When the chunk comes back, the generator burns the
 * fuel of the time that passed and makes energy only for the present tick. A network whose
 * generator was broken, not away, goes dark. {@link PowerTestInit} registers the bodies, and {@code
 * ModGameTestProvider} writes their test instances.
 *
 * <p>The chunk tests force-load chunks far west of the test ({@link GridMemoryFixtures}) and let
 * them go, each test in a region of its own. They read an away chunk only through {@code
 * getChunkNow} and the block entity objects they kept, so no read loads it again.
 *
 * <p>The members, machine, control, batch-join, off-generator and non-ticking tests allow 1200
 * ticks overall. Chunks load and unload in real time, not in ticks, so every wait for them is a
 * {@link GridMemoryFixtures#chunkWait}. Each test starts its gameplay checks when the relevant
 * transition occurs. The limit is 140 for {@code aswitchonorarestartburnsnofuelforthetimebefore} (3
 * + 1 + 100 + 2 ticks); 80 for {@code aconsumerontwonetworksstayspoweredwhileeitherispowered} (3 +
 * 40 + 2 ticks).
 */
public final class GridMemoryGameTests {
    /** Ticks after a change by which the manager has handled it. */
    private static final int JOIN_TICKS = 2;

    /** Ticks before a test reads its first values: the network is built and feeds. */
    private static final int SETTLE_TICKS = 3;

    /** Ticks after which a generator with fuel burns. */
    private static final int LIGHT_UP_TICKS = 3;

    /** How long a generator's chunk stays away (plan, Task 7). */
    private static final int AWAY_TICKS = 200;

    /** How long the not-ticking test and the two-network test watch. */
    private static final int WATCH_TICKS = 100;

    /** How long the two-network test watches its consumer. */
    private static final int SHORT_WATCH_TICKS = 40;

    /** How old the save is that the stale-save test loads. */
    private static final int STALE_TICKS = 100;

    /** The consumers on the loaded side of a run (plan, Task 7). */
    private static final int CONSUMERS = 3;

    /** Ticks in which a consumer uses its own full buffer, and two more. */
    private static final int OWN_CHARGE_TICKS =
            TestConsumerBlockEntity.CAPACITY_FE / TestConsumerBlockEntity.DRAW_FE_PER_TICK
                    + JOIN_TICKS;

    /** How far a machine's run on its own charge may lie from the five seconds. */
    private static final int FIVE_SECONDS_TOLERANCE_TICKS = 2;

    /** Cobblestone in the machine: two runs, more than the test lasts. */
    private static final int MACHINE_COBBLESTONE = 2;

    /** The regions of the chunk tests, one each ({@link GridMemoryFixtures#regionChunk}). */
    private static final int MEMBERS_REGION = 0;

    private static final int MACHINE_REGION = 1;
    private static final int CONTROL_REGION = 2;
    private static final int JOIN_REGION = 3;
    private static final int OFF_REGION = 4;
    private static final int NOT_TICKING_REGION = 5;

    /** The local x of the off and of the burning generator in the off test's chunk. */
    private static final int OFF_LOCAL_X = 4;

    private static final int ON_LOCAL_X = 12;
    private static final int LOCAL_Z = 8;

    /** The save keys that the stale-save test changes. */
    private static final String SWITCHED_OFF_KEY = "switched_off";

    private static final String TRIPPED_KEY = "tripped";

    private GridMemoryGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * Grid memory: a generator with a burning stick (100 burn ticks) in a chunk that the test then
     * lets go, and a conduit run to 3 powered consumers in a chunk that stays loaded. While the
     * generator's chunk is not loaded (200 ticks), the network holds its last state, and the
     * consumers stay powered and keep their energy. When the chunk loads again, the stick has
     * burned out, the generator made no energy for the time away (the energy sum is the same), and
     * the consumers go unpowered once the generator's buffer is empty, then use up their own 350
     * FE.
     */
    public static void membersKeepTheirPowerStateWhileTheGeneratorChunkIsUnloaded(
            GameTestHelper helper) {
        SplitRun run = SplitRun.forceLoad(helper, MEMBERS_REGION, UNLOADED_CHUNKS_APART);
        GeneratorBlockEntity[] generator = new GeneratorBlockEntity[1];
        TestConsumerBlockEntity[][] consumers = new TestConsumerBlockEntity[1][];
        HeldState[] held = new HeldState[1];

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(() -> {
                    run.placeRun();
                    generator[0] = run.placeGenerator();
                    generator[0].setItem(0, new ItemStack(Items.STICK));
                    consumers[0] = run.placeConsumers(CONSUMERS);
                })
                .thenWaitUntil(() -> assertRunning(helper, generator[0], consumers[0]))
                .thenExecute(() -> run.setAwayForced(false))
                .thenWaitUntil(chunkWait(helper, run::assertAwayNotLoaded))
                .thenExecute(() -> {
                    held[0] = HeldState.record(generator[0], consumers[0]);
                    assertBurnsOutWhileAway(helper, held[0]);
                })
                .thenExecuteFor(
                        AWAY_TICKS,
                        () -> {
                            run.assertAwayNotLoaded();
                            assertHolds(helper, run.assertNetwork(), "while its generator is away");
                            held[0].assertKept(helper, generator[0]);
                        })
                .thenExecute(() -> run.setAwayForced(true))
                .thenWaitUntil(chunkWait(helper, () -> assertTickedNow(helper, run)))
                .thenExecute(() ->
                        held[0].assertCaughtUp(helper, run.generator(), run.level.getGameTime()))
                .thenWaitUntil(() -> assertBufferEmpty(helper, run))
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () ->
                                assertConsumersPowered(
                                        helper,
                                        consumers[0],
                                        false,
                                        "once the generator's buffer is empty"))
                .thenExecuteAfter(
                        OWN_CHARGE_TICKS,
                        () -> {
                            assertOwnChargeUsed(helper, consumers[0]);
                            helper.assertValueEqual(
                                    energySum(run.generator(), consumers[0]),
                                    held[0].energySum,
                                    "the energy sum at the end");
                            run.clear(CONSUMERS, null);
                        })
                .thenSucceed();
    }

    /**
     * A working Test Machine with a full buffer on the run of a generator whose chunk the test lets
     * go works for {@code power.unpowered_run_ticks} (100) more ticks, within 2, after the
     * generator stops ticking; then it shows "No power" and still holds charge.
     */
    public static void aMachineStopsFiveSecondsAfterItsGeneratorChunkUnloads(
            GameTestHelper helper) {
        SplitRun run = SplitRun.forceLoad(helper, MACHINE_REGION, UNLOADED_CHUNKS_APART);
        GeneratorBlockEntity[] generator = new GeneratorBlockEntity[1];
        TestMachineBlockEntity[] machine = new TestMachineBlockEntity[1];
        long[] workAtLastGeneratorTick = new long[1];
        int limit = NublarConfig.unpoweredRunTicks();
        helper.onEachTick(() -> {
            // The generator can stop ticking before getChunkNow reports an unloaded chunk.
            if (machine[0] != null && generator[0].lastTickGameTime() == run.level.getGameTime()) {
                workAtLastGeneratorTick[0] = work(machine[0]);
            }
        });

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(() -> {
                    run.placeRun();
                    generator[0] = run.placeGenerator();
                    fillBuffer(generator[0]);
                    machine[0] = run.placeMachine();
                    machine[0].setItem(
                            TestMachine.SLOT_INPUT,
                            new ItemStack(Items.COBBLESTONE, MACHINE_COBBLESTONE));
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                workAtLastGeneratorTick[0] > 0 && machine[0].isPowered(),
                                "the machine on the run does not work yet"))
                .thenExecute(() -> run.setAwayForced(false))
                .thenWaitUntil(chunkWait(helper, run::assertAwayNotLoaded))
                .thenExecuteAfter(
                        limit + 2 * FIVE_SECONDS_TOLERANCE_TICKS,
                        () -> {
                            helper.assertValueInBetween(
                                    (long) limit - FIVE_SECONDS_TOLERANCE_TICKS,
                                    work(machine[0]) - workAtLastGeneratorTick[0],
                                    (long) limit + FIVE_SECONDS_TOLERANCE_TICKS,
                                    "ticks that the machine worked after its generator's chunk"
                                            + " went away");
                            helper.assertTrue(
                                    machine[0].isDark() && !machine[0].isActive(),
                                    "the machine has not stopped with \"No power\"");
                            helper.assertTrue(
                                    machine[0].getEnergyStorage().getEnergy() > 0,
                                    "the machine holds no charge");
                            run.setAwayForced(true);
                        })
                .thenWaitUntil(chunkWait(helper, run::assertAllLoaded))
                .thenExecute(() -> run.clear(0, machine[0]))
                .thenSucceed();
    }

    /**
     * The control: the same run with 3 powered consumers, but the test breaks the generator instead
     * of letting its chunk go. The network has no generator and no open end, so it holds no last
     * state: within two ticks it is not powered and its consumers are not powered.
     */
    public static void aNetworkWithNoGeneratorAndNoOpenEndGoesDark(GameTestHelper helper) {
        SplitRun run = SplitRun.forceLoad(helper, CONTROL_REGION, UNLOADED_CHUNKS_APART);
        GeneratorBlockEntity[] generator = new GeneratorBlockEntity[1];
        TestConsumerBlockEntity[][] consumers = new TestConsumerBlockEntity[1][];

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(() -> {
                    run.placeRun();
                    generator[0] = run.placeGenerator();
                    fillBuffer(generator[0]);
                    consumers[0] = run.placeConsumers(CONSUMERS);
                })
                .thenWaitUntil(() -> assertRunning(helper, generator[0], consumers[0]))
                .thenExecute(() ->
                        run.level.setBlockAndUpdate(
                                run.generatorPos, Blocks.AIR.defaultBlockState()))
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            PowerNetwork network = run.assertNetwork();
                            helper.assertTrue(
                                    !network.isOpen()
                                            && !network.holdsGridMemory()
                                            && !network.isPowered(),
                                    "the network without its generator is " + network);
                            assertConsumersPowered(
                                    helper, consumers[0], false, "after the generator broke");
                            run.clear(CONSUMERS, null);
                        })
                .thenSucceed();
    }

    /**
     * A chunk full of members joins its network in one batch: a powered run to 3 consumers, whose
     * generator's chunk the test lets go. Then a fourth consumer is placed on the loaded side, so
     * the network is built again: it is open, has no generator, holds its last state and is still
     * powered; the old consumers stay powered, and the new one is not told. When the generator's
     * chunk loads again, the run's open end finds it within one heartbeat of its first tick, and in
     * the tick the generator joins, every conduit of its chunk is on the run's network too; no
     * later pass changes it, and all four consumers are powered.
     */
    public static void aLoadedChunkJoinsItsNetworkInOneBatch(GameTestHelper helper) {
        SplitRun run = SplitRun.forceLoad(helper, JOIN_REGION, UNLOADED_CHUNKS_APART);
        PowerNetworkManager manager = PowerNetworkManager.get(helper.getLevel());
        GeneratorBlockEntity[] generator = new GeneratorBlockEntity[1];
        TestConsumerBlockEntity[] consumers = new TestConsumerBlockEntity[CONSUMERS + 1];
        TestConsumerBlockEntity[][] first = new TestConsumerBlockEntity[1][];
        PowerNetwork[] joined = new PowerNetwork[1];
        int[] joinedVersion = new int[1];

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(() -> {
                    run.placeRun();
                    generator[0] = run.placeGenerator();
                    fillBuffer(generator[0]);
                    first[0] = run.placeConsumers(CONSUMERS);
                    System.arraycopy(first[0], 0, consumers, 0, CONSUMERS);
                })
                .thenWaitUntil(() -> assertRunning(helper, generator[0], first[0]))
                .thenExecute(() -> run.setAwayForced(false))
                .thenWaitUntil(chunkWait(helper, run::assertAwayNotLoaded))
                .thenExecute(() -> {
                    consumers[CONSUMERS] = run.placeConsumer(CONSUMERS);
                })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertBuiltAgainWhileAway(helper, run, first[0], consumers[CONSUMERS]);
                            run.setAwayForced(true);
                        })
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () -> {
                                    // A chunk can join before its generator starts ticking again.
                                    if (manager.networkOf(run.generatorPos) == null) {
                                        assertTickedNow(helper, run);
                                        helper.runAfterDelay(
                                                PowerNetworkManager.HEARTBEAT_TICKS,
                                                () ->
                                                        helper.assertTrue(
                                                                manager.networkOf(run.generatorPos)
                                                                        != null,
                                                                "the generator did not join within one heartbeat"
                                                                        + " of its first tick after reload"));
                                    }
                                }))
                .thenWaitUntil(() -> {
                    joined[0] = assertGeneratorOnANetwork(helper, manager, run);
                })
                .thenExecute(() -> {
                    assertJoined(helper, run, joined[0], consumers);
                    joinedVersion[0] = joined[0].membershipVersion();
                })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            helper.assertTrue(
                                    manager.networkOf(run.generatorPos) == joined[0]
                                            && joined[0].membershipVersion() == joinedVersion[0],
                                    "a later pass changed the joined network " + joined[0]);
                            assertConsumersPowered(
                                    helper, consumers, true, "after the generator joined");
                            run.clear(CONSUMERS + 1, null);
                        })
                .thenSucceed();
    }

    /**
     * An off generator burns nothing while its chunk is away, and a burning one burns the time that
     * passed: two Basic Generators in a lone chunk far from the test, one switched off with a lit
     * stick, one burning coal. The force loads the chunk at once, but its block entities tick only
     * once its entities have loaded, 1 or 2 ticks later, so the test waits until both generators
     * burn. Then it lets the chunk unload (their block entities are removed and saved), waits 200
     * ticks and loads it again. At the burning generator's first tick, the off one has the same
     * burn ticks left and is still off; the burning one has burned the game time since its last
     * tick before the unload, and holds the energy of one more tick only.
     */
    public static void anOffGeneratorBurnsNothingWhileItsChunkIsAway(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChunkPos lone = regionChunk(helper, OFF_REGION);
        int y = helper.absolutePos(new BlockPos(0, FLOOR_Y, 0)).getY();
        BlockPos[] positions = {
            new BlockPos(lone.getBlockX(OFF_LOCAL_X), y, lone.getBlockZ(LOCAL_Z)),
            new BlockPos(lone.getBlockX(ON_LOCAL_X), y, lone.getBlockZ(LOCAL_Z))
        };
        GeneratorBlockEntity[] before = new GeneratorBlockEntity[2];
        int[] offBurnTicks = new int[1];
        level.setChunkForced(lone.x(), lone.z(), true);

        helper.startSequence()
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () ->
                                        helper.assertTrue(
                                                isLoaded(level, lone),
                                                "the lone chunk has not loaded")))
                .thenExecute(() -> {
                    before[0] = placeFarGenerator(helper, positions[0]);
                    before[0].setItem(0, new ItemStack(Items.STICK));
                    before[1] = placeFarGenerator(helper, positions[1]);
                    before[1].setItem(0, new ItemStack(Items.COAL));
                })
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () ->
                                        helper.assertTrue(
                                                before[0].burnTicksLeft() > 0
                                                        && before[1].burnTicksLeft() > 0,
                                                "a generator is not lit yet")))
                .thenExecute(() -> {
                    before[0].setSwitchedOn(false);
                    offBurnTicks[0] = before[0].burnTicksLeft();
                    level.setChunkForced(lone.x(), lone.z(), false);
                })
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () ->
                                        helper.assertTrue(
                                                before[0].isRemoved() && before[1].isRemoved(),
                                                "the lone chunk has not unloaded yet")))
                .thenExecuteAfter(AWAY_TICKS, () -> level.setChunkForced(lone.x(), lone.z(), true))
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () ->
                                        helper.assertTrue(
                                                isLoaded(level, lone)
                                                        && farGenerator(helper, positions[1])
                                                                        .lastTickGameTime()
                                                                == level.getGameTime(),
                                                "the burning generator has not ticked since its chunk loaded")))
                .thenExecute(() -> {
                    assertLoadedFromSave(helper, before, offBurnTicks[0], positions);
                    for (BlockPos pos : positions) {
                        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    }
                    level.setChunkForced(lone.x(), lone.z(), false);
                })
                .thenSucceed();
    }

    /**
     * A generator in a chunk that is loaded but ticks no block counts as away: a run with 3 powered
     * consumers to a burning generator 2 chunks from the loaded side. When the test lets its chunk
     * go, the chunk stays loaded but its blocks do not tick: for 100 ticks the network holds its
     * last state and moves nothing, the consumers stay powered and keep their energy, and the
     * generator keeps its energy and its burn time. When the chunk ticks again, the generator burns
     * the game time since its last tick and makes the energy of the present tick only.
     */
    public static void aGeneratorWhoseChunkDoesNotTickCountsAsAway(GameTestHelper helper) {
        SplitRun run = SplitRun.forceLoad(helper, NOT_TICKING_REGION, NOT_TICKING_CHUNKS_APART);
        GeneratorBlockEntity[] generator = new GeneratorBlockEntity[1];
        TestConsumerBlockEntity[][] consumers = new TestConsumerBlockEntity[1][];
        HeldState[] held = new HeldState[1];

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(() -> {
                    run.placeRun();
                    generator[0] = run.placeGenerator();
                    generator[0].setItem(0, new ItemStack(Items.COAL));
                    consumers[0] = run.placeConsumers(CONSUMERS);
                })
                .thenWaitUntil(() -> assertRunning(helper, generator[0], consumers[0]))
                .thenExecute(() -> run.setAwayForced(false))
                .thenWaitUntil(chunkWait(helper, () -> assertLoadedButNotTicking(helper, run)))
                .thenExecute(() -> {
                    helper.assertTrue(
                            generator[0].lastTickGameTime() < run.level.getGameTime(),
                            "the generator in a chunk that ticks no block ticked");
                    held[0] = HeldState.record(generator[0], consumers[0]);
                })
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertLoadedButNotTicking(helper, run);
                            assertHolds(helper, run.assertNetwork(), "while its generator idles");
                            held[0].assertKept(helper, generator[0]);
                            held[0].assertGeneratorIdle(helper, generator[0]);
                        })
                .thenExecute(() -> run.setAwayForced(true))
                .thenWaitUntil(chunkWait(helper, () -> assertTickedNow(helper, run)))
                .thenExecute(() -> {
                    held[0].assertCaughtUp(helper, generator[0], run.level.getGameTime());
                    helper.assertFalse(
                            run.assertNetwork().holdsGridMemory(),
                            "the network still holds its last state");
                    run.clear(CONSUMERS, null);
                })
                .thenSucceed();
    }

    /**
     * A switch-on or a restart burns no fuel for the time before: a save of a switched-off
     * generator with a lit coal, 100 ticks old, loaded into the generator, which is then switched
     * on, burns one tick at the next tick; the same save marked tripped, loaded and started again,
     * burns one tick too. The save's last burn time is 100 ticks old, as a save written while the
     * generator was off or tripped can be when its chunk loads.
     */
    public static void aSwitchOnOrARestartBurnsNoFuelForTheTimeBefore(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeGenerator(helper, new BlockPos(3, FLOOR_Y, 3));
        generator.setItem(0, new ItemStack(Items.COAL));
        CompoundTag[] saved = new CompoundTag[1];
        int[] burnTicks = new int[1];

        helper.startSequence()
                .thenExecuteAfter(LIGHT_UP_TICKS, () -> generator.setSwitchedOn(false))
                .thenExecuteAfter(
                        1,
                        () -> {
                            saved[0] =
                                    generator.saveWithoutMetadata(
                                            helper.getLevel().registryAccess());
                            burnTicks[0] = generator.burnTicksLeft();
                            helper.assertTrue(burnTicks[0] > 0, "the coal is not lit");
                        })
                .thenExecuteAfter(
                        STALE_TICKS,
                        () -> {
                            load(helper, generator, saved[0]);
                            generator.setSwitchedOn(true);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertValueEqual(
                                    generator.burnTicksLeft(),
                                    burnTicks[0] - 1,
                                    "burn ticks left one tick after a switch-on from an old save");
                            CompoundTag tripped = saved[0].copy();
                            tripped.putBoolean(SWITCHED_OFF_KEY, false);
                            tripped.putBoolean(TRIPPED_KEY, true);
                            load(helper, generator, tripped);
                            generator.setTripped(false);
                        })
                .thenExecuteAfter(
                        1,
                        () ->
                                helper.assertValueEqual(
                                        generator.burnTicksLeft(),
                                        burnTicks[0] - 1,
                                        "burn ticks left one tick after a restart from an old"
                                                + " tripped save"))
                .thenSucceed();
    }

    /**
     * A consumer on two networks is powered while either is powered (Task 5 review): a consumer
     * between a conduit to a generator with a full buffer (west) and a conduit to an empty
     * generator (east). For 40 ticks it stays powered, although the east network, which is not
     * powered, also tells it its flag. Once the west generator is broken, it is not powered.
     */
    public static void aConsumerOnTwoNetworksStaysPoweredWhileEitherIsPowered(
            GameTestHelper helper) {
        BlockPos west = new BlockPos(2, FLOOR_Y, 2);
        BlockPos consumerPos = west.east(2);
        BlockPos east = west.east(4);
        fillBuffer(placeGenerator(helper, west));
        helper.setBlock(west.east(), BlockInit.POWER_CONDUIT.get());
        TestConsumerBlockEntity consumer = placeConsumer(helper, consumerPos);
        helper.setBlock(east.west(), BlockInit.POWER_CONDUIT.get());
        placeGenerator(helper, east);

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            PowerNetwork westNetwork = networkAt(helper, west);
                            PowerNetwork eastNetwork = networkAt(helper, east);
                            BlockPos absolute = helper.absolutePos(consumerPos);
                            helper.assertTrue(
                                    westNetwork != eastNetwork
                                            && westNetwork.hasEndpoint(absolute)
                                            && eastNetwork.hasEndpoint(absolute)
                                            && westNetwork.isPowered()
                                            && !eastNetwork.isPowered(),
                                    "the consumer is not between a powered network and an"
                                            + " unpowered one: "
                                            + westNetwork
                                            + ", "
                                            + eastNetwork);
                        })
                .thenExecuteFor(
                        SHORT_WATCH_TICKS,
                        () ->
                                helper.assertTrue(
                                        consumer.isPowered(),
                                        "the consumer of a powered and an unpowered network is"
                                                + " not powered"))
                .thenExecute(() -> helper.setBlock(west, Blocks.AIR))
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () ->
                                helper.assertFalse(
                                        consumer.isPowered(),
                                        "the consumer of two unpowered networks is powered"))
                .thenSucceed();
    }

    /**
     * Fails unless the generator holds energy and each consumer is full and powered: the run works.
     */
    private static void assertRunning(
            GameTestHelper helper,
            GeneratorBlockEntity generator,
            TestConsumerBlockEntity[] consumers) {
        helper.assertTrue(
                generator.getEnergyStorage().getEnergy() > 0, "the generator holds no energy");
        for (int i = 0; i < consumers.length; i++) {
            helper.assertTrue(
                    consumers[i].isPowered()
                            && consumers[i].energyFe() == TestConsumerBlockEntity.CAPACITY_FE,
                    "consumer " + i + " is not powered and full: " + consumers[i].energyFe());
        }
    }

    private static void assertConsumersPowered(
            GameTestHelper helper,
            TestConsumerBlockEntity[] consumers,
            boolean powered,
            String when) {
        for (int i = 0; i < consumers.length; i++) {
            helper.assertValueEqual(
                    consumers[i].isPowered(), powered, "consumer " + i + " powered " + when);
        }
    }

    /**
     * Fails unless each consumer is not powered and used up its own charge: it drained its buffer
     * after its networks lost power.
     */
    private static void assertOwnChargeUsed(
            GameTestHelper helper, TestConsumerBlockEntity[] consumers) {
        for (int i = 0; i < consumers.length; i++) {
            helper.assertTrue(
                    !consumers[i].isPowered() && consumers[i].energyFe() == 0,
                    "consumer " + i + " is powered or holds " + consumers[i].energyFe() + " FE");
        }
    }

    /**
     * Fails unless the run's network, built again while its generator is away, is open, has no
     * generator, holds its last state, is still powered and has the late consumer; the first
     * consumers are still powered, and the late one was not told.
     */
    private static void assertBuiltAgainWhileAway(
            GameTestHelper helper,
            SplitRun run,
            TestConsumerBlockEntity[] first,
            TestConsumerBlockEntity late) {
        PowerNetwork rebuilt = run.assertNetwork();
        helper.assertTrue(
                rebuilt.isOpen()
                        && rebuilt.sourceCount() == 0
                        && rebuilt.hasEndpoint(late.getBlockPos())
                        && rebuilt.isPowered(),
                "the network built again while its generator is away is " + rebuilt);
        assertHolds(helper, rebuilt, "after it was built again");
        assertConsumersPowered(helper, first, true, "after the network was built again");
        helper.assertFalse(
                late.isPowered(), "the consumer placed while the generator is away is powered");
    }

    /**
     * Fails unless the two generators of the off test loaded from the saved chunk: the off one
     * ({@code before[0]}, at {@code positions[0]}) has {@code offBurnTicks} burn ticks left and is
     * still off; the burning one ({@code before[1]}) burned the game time since its last tick and
     * holds the energy of one more tick only.
     */
    private static void assertLoadedFromSave(
            GameTestHelper helper,
            GeneratorBlockEntity[] before,
            int offBurnTicks,
            BlockPos[] positions) {
        GeneratorBlockEntity off = farGenerator(helper, positions[0]);
        GeneratorBlockEntity on = farGenerator(helper, positions[1]);
        helper.assertTrue(
                off != before[0] && on != before[1],
                "the generators did not load from the saved chunk");
        helper.assertValueEqual(
                off.burnTicksLeft(),
                offBurnTicks,
                "burn ticks left of the off generator after its chunk was away");
        helper.assertFalse(off.isSwitchedOn(), "the off generator loaded switched on");
        long elapsed = helper.getLevel().getGameTime() - before[1].lastTickGameTime();
        helper.assertValueEqual(
                (long) on.burnTicksLeft(),
                before[1].burnTicksLeft() - elapsed,
                "burn ticks left of the burning generator " + elapsed + " ticks later");
        helper.assertValueEqual(
                on.getEnergyStorage().getEnergy(),
                before[1].getEnergyStorage().getEnergy() + NublarConfig.basicOutputFePerTick(),
                "the burning generator's FE: one more tick's energy, none for the time away");
    }

    /** Fails unless the stick has burn time left, less than the time its chunk stays away. */
    private static void assertBurnsOutWhileAway(GameTestHelper helper, HeldState held) {
        helper.assertTrue(
                held.burnTicksLeft > 0 && held.burnTicksLeft < AWAY_TICKS,
                "the stick does not burn out while its chunk is away: " + held.burnTicksLeft);
    }

    /** Fails while the run's generator holds energy. */
    private static void assertBufferEmpty(GameTestHelper helper, SplitRun run) {
        helper.assertValueEqual(
                run.generator().getEnergyStorage().getEnergy(),
                0,
                "FE left in the generator's buffer");
    }

    /** Returns the network that the run's generator is on now; fails while it is on no network. */
    private static PowerNetwork assertGeneratorOnANetwork(
            GameTestHelper helper, PowerNetworkManager manager, SplitRun run) {
        PowerNetwork network = manager.networkOf(run.generatorPos);
        if (network == null) {
            throw helper.assertionException(
                    Component.literal("the generator has not joined a network yet"));
        }
        return network;
    }

    private static void assertHolds(GameTestHelper helper, PowerNetwork network, String when) {
        helper.assertTrue(
                network.holdsGridMemory(),
                "the network holds no last state " + when + ": " + network);
    }

    /** Fails unless the run's away chunk is loaded and its blocks do not tick. */
    private static void assertLoadedButNotTicking(GameTestHelper helper, SplitRun run) {
        helper.assertTrue(
                isLoaded(run.level, run.away) && !run.level.shouldTickBlocksAt(run.away.pack()),
                "the away chunk " + run.away + " is not a loaded chunk that ticks no block");
    }

    /** Fails unless the run's away chunk is loaded and its generator ticked in this tick. */
    private static void assertTickedNow(GameTestHelper helper, SplitRun run) {
        helper.assertTrue(
                isLoaded(run.level, run.away)
                        && run.generator().lastTickGameTime() == run.level.getGameTime(),
                "the generator has not ticked since its chunk came back");
    }

    /**
     * Fails unless {@code network} holds the whole run and its generator, no open end, and every
     * consumer as an endpoint.
     */
    private static void assertJoined(
            GameTestHelper helper,
            SplitRun run,
            PowerNetwork network,
            TestConsumerBlockEntity[] consumers) {
        boolean endpoints = true;
        for (TestConsumerBlockEntity consumer : consumers) {
            endpoints &= network.hasEndpoint(consumer.getBlockPos());
        }
        helper.assertTrue(
                network.conductorCount() == run.runLength() + 1
                        && network.sourceCount() == 1
                        && !network.isOpen()
                        && endpoints
                        && run.network() == network,
                "the generator joined "
                        + network
                        + ", not one network of the run's "
                        + run.runLength()
                        + " conduits, the generator and the consumers");
    }

    /** Places a Basic Generator at the absolute position {@code pos} and returns it. */
    private static GeneratorBlockEntity placeFarGenerator(GameTestHelper helper, BlockPos pos) {
        helper.getLevel()
                .setBlockAndUpdate(pos, BlockInit.BASIC_GENERATOR.get().defaultBlockState());
        return farGenerator(helper, pos);
    }

    /** Returns the generator at the absolute position {@code pos}; its chunk must be loaded. */
    private static GeneratorBlockEntity farGenerator(GameTestHelper helper, BlockPos pos) {
        return GridMemoryFixtures.blockEntityAt(helper, pos, GeneratorBlockEntity.class);
    }
}
