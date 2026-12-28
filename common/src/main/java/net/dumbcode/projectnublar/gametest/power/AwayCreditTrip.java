package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.chunkWait;

import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.Lab;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachinePartBlock;
import net.dumbcode.projectnublar.machine.MachineRegistration;
import net.dumbcode.projectnublar.power.LineRecord;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.power.api.AwayMember;
import net.dumbcode.projectnublar.power.rule.LineWait.Verdict;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * A line in two away chunks for the tests of {@link AwayCreditGameTests}: a generator in the first,
 * and one lab machine at the end of the conduits in the last. The player leaves it for a time and
 * comes back to one end of it first. That end waits for the other one, and the test changes
 * something in it. Then the other end comes back, and the line replays the time away.
 *
 * @param <M> the machine
 */
final class AwayCreditTrip<M extends MachineBlockEntity> {
    /** Half an hour, the trip that the package is made for. */
    static final int TRIP = 36_000;

    private static final int CHUNKS_APART = GridMemoryFixtures.UNLOADED_CHUNKS_APART;
    private static final int GENERATOR_LOCAL_X = 2;

    /** The master stands at the east edge of its chunk: a hopper in the next chunk reaches it. */
    private static final int MASTER_LOCAL_X = 15;

    private static final int LOCAL_Z = 8;

    /** Every lab machine is two blocks wide, and its master is the east one. */
    private static final int MACHINE_WIDTH = 2;

    /** The Processor of the lab that nobody touches, in the arena. */
    private static final BlockPos TWIN = new BlockPos(3, GridMemoryFixtures.FLOOR_Y, 3);

    private static final int TWIN_FOSSILS = 3;

    /** The ticks in which the result of a settlement must stay as it is. */
    private static final int STABLE_TICKS = 20;

    /** The ticks after which a loaded part has its verdict. */
    private static final int WAIT_TICKS = 2;

    private final GameTestHelper helper;
    private final ServerLevel level;
    private final Class<M> type;
    private final ChunkPos first;
    private final BlockPos generator;
    private final BlockPos master;

    /** The end that the player comes back to last: 0 for the generator, 1 for the machine. */
    private final int farPart;

    private ItemStack twinTube = ItemStack.EMPTY;
    private long tripStart;

    /**
     * Builds the line with both chunks loaded.
     *
     * @param region the region of the test, unique among all tests with regions
     * @param generator the block of the generator, Basic or Creative
     * @param machineFirst true when the player comes back to the machine first
     */
    AwayCreditTrip(
            GameTestHelper helper,
            int region,
            Block generator,
            MachineRegistration<M> registration,
            Class<M> type,
            boolean machineFirst) {
        this.helper = helper;
        this.level = helper.getLevel();
        this.type = type;
        this.farPart = machineFirst ? 0 : 1;
        this.first = GridMemoryFixtures.regionChunk(helper, region);
        int y = helper.absolutePos(new BlockPos(0, GridMemoryFixtures.FLOOR_Y, 0)).getY();
        this.generator = this.first.getBlockAt(GENERATOR_LOCAL_X, y, LOCAL_Z);
        this.master = part(1).getBlockAt(MASTER_LOCAL_X, y, LOCAL_Z);
        force(part(0), true);
        force(part(1), true);
        // The ticket of a part loads the chunks beside it later. The conduits need them now.
        for (int x = this.first.x(); x <= part(1).x(); x++) {
            this.level.getChunk(x, this.first.z());
        }
        for (BlockPos pos : conduits()) {
            this.level.setBlockAndUpdate(
                    pos,
                    BlockInit.POWER_CONDUIT
                            .get()
                            .defaultBlockState()
                            .setValue(PipeBlock.WEST, true)
                            .setValue(PipeBlock.EAST, true));
        }
        this.level.setBlockAndUpdate(this.generator, generator.defaultBlockState());
        placeMachine(registration);
    }

    private void placeMachine(MachineRegistration<M> registration) {
        var definition = registration.definition();
        this.level.setBlockAndUpdate(
                this.master,
                registration
                        .block()
                        .get()
                        .defaultBlockState()
                        .setValue(MachineBlock.FACING, Direction.NORTH)
                        .setValue(MachineBlock.PARTS, definition.fullPartsMask()));
        for (int cell = 1; cell < definition.cellCount(); cell++) {
            var offset = definition.cellOffset(cell);
            this.level.setBlockAndUpdate(
                    this.master.offset(-offset.getX(), offset.getY(), offset.getZ()),
                    registration
                            .partBlock()
                            .get()
                            .defaultBlockState()
                            .setValue(MachinePartBlock.FACING, Direction.NORTH)
                            .setValue(MachinePartBlock.CELL, cell));
        }
    }

    private ChunkPos part(int index) {
        return new ChunkPos(this.first.x() + index * CHUNKS_APART, this.first.z());
    }

    private Iterable<BlockPos> conduits() {
        return BlockPos.betweenClosed(this.generator.east(), this.master.west(MACHINE_WIDTH));
    }

    private void force(ChunkPos chunk, boolean forced) {
        this.level.setChunkForced(chunk.x(), chunk.z(), forced);
    }

    /** Returns the machine now. Its chunk must be loaded. */
    M machine() {
        return GridMemoryFixtures.blockEntityAt(this.helper, this.master, this.type);
    }

    /** Returns the generator now. Its chunk must be loaded. */
    GeneratorBlockEntity generator() {
        return GridMemoryFixtures.blockEntityAt(
                this.helper, this.generator, GeneratorBlockEntity.class);
    }

    /** Returns the place beside the machine in the next chunk to the east. */
    BlockPos besideMachine() {
        return this.master.east();
    }

    /** Returns the tube that a run of {@link AwayLineFixtures#stockProcessor} makes. */
    ItemStack twinTube() {
        return this.twinTube.copy();
    }

    private PowerNetworkManager manager() {
        return PowerNetworkManager.get(this.level);
    }

    private LineRecord record() {
        LineRecord record = manager().recordAt(this.generator);
        this.helper.assertTrue(record != null, "the line has no record");
        return record;
    }

    /**
     * Shows with a lab that nobody touches that the time away gives work: three finished runs, and
     * no fossil is left. Then it waits until the line of this trip is at work.
     */
    GameTestSequence start() {
        Lab twin = AwayLineFixtures.compact(this.helper, TWIN, BlockInit.CREATIVE_GENERATOR.get());
        return this.helper
                .startSequence()
                .thenWaitUntil(() -> assertOwesNothing(twin.generator()))
                .thenExecute(() -> {
                    twin.stock(0, TWIN_FOSSILS);
                    twin.setBack(TRIP);
                })
                .thenWaitUntil(() -> assertOwesNothing(twin.generator()))
                .thenExecuteFor(STABLE_TICKS, () -> assertTwinWorked(twin))
                .thenExecute(() -> {
                    ProcessorBlockEntity processor = twin.processor();
                    this.twinTube =
                            processor
                                    .getItem(ProcessorBlockEntity.OUTPUT_SLOT_START)
                                    .copyWithCount(1);
                    twin.clear();
                })
                .thenWaitUntil(chunkWait(this.helper, () -> assertOwesNothing(this.generator)));
    }

    private void assertTwinWorked(Lab twin) {
        this.helper.assertValueEqual(
                twin.finishedRuns(), TWIN_FOSSILS, "finished runs of the lab that nobody touches");
        this.helper.assertTrue(
                twin.processor().getItem(ProcessorBlockEntity.SLOT_INPUT).isEmpty(),
                "a fossil is left in the lab that nobody touches");
    }

    private void assertOwesNothing(BlockPos member) {
        this.helper.assertTrue(
                AwayLineFixtures.owesNothing(this.level, member), "the line still owes time");
    }

    /**
     * Leaves the line alone for a time, and lets the far end go. The near end stays held, so no
     * line gave it a verdict yet. The far end stays in memory, as a chunk at the edge of the loaded
     * area does in play, and it comes back free.
     *
     * @param ticks the ticks of the time away
     * @param stock runs with both ends held, in the tick from which the clocks go back
     */
    GameTestSequence leave(GameTestSequence sequence, int ticks, Runnable stock) {
        AwayMember[] farEnd = new AwayMember[1];
        return sequence.thenExecute(
                        () -> {
                            hold();
                            stock.run();
                            manager().setBackForTests(this.generator, ticks);
                            this.tripStart = this.level.getGameTime();
                            long back = this.tripStart - ticks;
                            this.helper.assertValueEqual(
                                    machine().awayClock(), back, "machine's clock");
                            this.helper.assertValueEqual(
                                    generator().awayClock(), back, "its clock");
                            this.helper.assertValueEqual(record().fedTo(), back, "the last feed");
                            farEnd[0] = this.farPart == 0 ? generator() : machine();
                        })
                .thenWaitUntil(chunkWait(this.helper, () -> setLoaded(this.farPart, false)))
                .thenExecute(() -> farEnd[0].setHeldForTests(false));
    }

    /** Lets the near end go on: it waits for the far one, and so the line gets its verdict. */
    GameTestSequence waitForFarEnd(GameTestSequence sequence) {
        return sequence.thenExecute(() -> AwayLineFixtures.hold(this.level, this.generator, false))
                .thenExecuteAfter(
                        WAIT_TICKS,
                        () ->
                                AwayLineFixtures.assertVerdict(
                                        this.helper, this.generator, Verdict.WAIT));
    }

    /** Leaves the line alone as {@link #leave} does, and comes back to the near end. */
    GameTestSequence leaveAndWait(GameTestSequence sequence, int ticks, Runnable stock) {
        return waitForFarEnd(leave(sequence, ticks, stock));
    }

    /**
     * Brings the far end back and replays the time away in one call, up to the tick from which the
     * clocks went back. So no live tick changes what the next step sees. The line stays held.
     */
    GameTestSequence settleAtOnce(GameTestSequence sequence) {
        return loadFarEnd(sequence.thenExecute(this::hold))
                .thenWaitUntil(this::assertSettles)
                .thenExecute(() -> settleTo(this.tripStart));
    }

    /**
     * As {@link #settleAtOnce}, but in two slices, and the machine goes through its save between
     * them.
     *
     * @param ticks the ticks of the time away
     */
    GameTestSequence settleTwice(GameTestSequence sequence, int ticks) {
        return loadFarEnd(sequence.thenExecute(this::hold))
                .thenWaitUntil(this::assertSettles)
                .thenExecute(() -> {
                    settleTo(this.tripStart - ticks / 2);
                    saveAndLoadMachine();
                    settleTo(this.tripStart);
                });
    }

    private void assertSettles() {
        AwayLineFixtures.assertVerdict(this.helper, this.generator, Verdict.SETTLE);
    }

    /** Brings the far end back: from then on the line replays the time by its budget. */
    GameTestSequence loadFarEnd(GameTestSequence sequence) {
        return sequence.thenWaitUntil(chunkWait(this.helper, () -> setLoaded(this.farPart, true)));
    }

    /** Brings the far end back, and waits until the line has replayed all by its budget. */
    GameTestSequence settleInSlices(GameTestSequence sequence) {
        return loadFarEnd(sequence).thenWaitUntil(() -> assertOwesNothing(this.generator));
    }

    /** Replays what the line owes up to a game time in one slice, and holds it there. */
    private void settleTo(long gameTime) {
        manager().settleForTests(this.generator, gameTime);
    }

    /** Holds the ends that are loaded: the line gets no verdict. */
    private void hold() {
        AwayLineFixtures.hold(this.level, this.generator, true);
    }

    /** Puts the machine through its save, as a chunk that leaves the memory and comes back. */
    void saveAndLoadMachine() {
        M before = machine();
        AwayLineFixtures.saveAndLoad(this.level, this.master);
        this.helper.assertTrue(machine() != before, "it is the old machine");
    }

    /** Lets the chunk of the machine leave the memory, and loads it again. */
    GameTestSequence reloadMachine(GameTestSequence sequence) {
        BlockEntity[] before = new BlockEntity[1];
        return sequence.thenExecute(() -> before[0] = machine())
                .thenWaitUntil(chunkWait(this.helper, () -> unload(before[0])))
                .thenWaitUntil(chunkWait(this.helper, () -> setLoaded(1, true)));
    }

    /** Lets the chunk of the machine go, and fails until the machine has left the memory. */
    void unload(BlockEntity before) {
        force(part(1), false);
        this.helper.assertTrue(before.isRemoved(), "the machine is still in memory");
    }

    /**
     * Forces a chunk to the east of the machine, and lets the machine's own chunk go. Fails until
     * the chunk beside the machine's is loaded, and ticks or stands still as asked.
     *
     * @param chunksEast 3: the chunk beside the machine's is loaded and does not tick; 2: it ticks,
     *     and that of the machine is loaded and does not tick
     */
    void loadFromTheEast(int chunksEast) {
        ChunkPos own = part(1);
        for (int east = 0; east <= CHUNKS_APART; east++) {
            force(new ChunkPos(own.x() + east, own.z()), east == chunksEast);
        }
        ChunkPos beside = new ChunkPos(own.x() + 1, own.z());
        boolean besideTicks = chunksEast < CHUNKS_APART;
        this.helper.assertTrue(
                GridMemoryFixtures.isLoaded(this.level, beside)
                        && ticks(beside) == besideTicks
                        && GridMemoryFixtures.isLoaded(this.level, own) == besideTicks
                        && !ticks(own),
                "the chunks at the machine are not as asked yet");
    }

    /** Lets the chunks of {@link #loadFromTheEast} go, and forces that of the machine again. */
    void loadMachine() {
        ChunkPos own = part(1);
        for (int east = 1; east <= CHUNKS_APART; east++) {
            force(new ChunkPos(own.x() + east, own.z()), false);
        }
        setLoaded(1, true);
    }

    private boolean ticks(ChunkPos chunk) {
        return this.level.isPositionTickingWithEntitiesLoaded(chunk.pack());
    }

    private void setLoaded(int part, boolean loaded) {
        force(part(part), loaded);
        this.helper.assertTrue(
                loaded ? ticks(part(part)) : !GridMemoryFixtures.isLoaded(this.level, part(part)),
                "part " + part + (loaded ? " does not tick yet" : " is still loaded"));
    }

    /** Returns true while the line has replayed a part of the time away, and not all of it. */
    boolean isBetweenSlices() {
        return machine().settlements() > 0 && machine().awayClock() < this.level.getGameTime() - 1;
    }

    /** Removes the line and ends the test. Both ends must be loaded. */
    void clearAndSucceed(GameTestSequence sequence) {
        sequence.thenExecute(
                        () -> {
                            AwayLineFixtures.remove(this.level, this.master);
                            AwayLineFixtures.remove(this.level, this.generator);
                            for (BlockPos pos : conduits()) {
                                this.level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                            }
                            this.level.setBlockAndUpdate(
                                    besideMachine(), Blocks.AIR.defaultBlockState());
                            force(part(0), false);
                            force(part(1), false);
                        })
                .thenSucceed();
    }
}
