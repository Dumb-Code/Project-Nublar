package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.blockEntityAt;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.FenceGameTests;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.TestMachineInit;
import net.dumbcode.projectnublar.item.FossilItem;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachinePartBlock;
import net.dumbcode.projectnublar.power.LineRecord;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.power.api.AwayMember;
import net.dumbcode.projectnublar.power.rule.LineWait.Verdict;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Clearable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

/**
 * The labs of the tests of a power line that is not whole. A lab lies far west of its test, in a
 * region of its own ({@link GridMemoryFixtures#regionChunk}): a Basic Generator at the west end of
 * a run of conduits, and at the east end a Processor and a GameTest consumer. A compact lab stands
 * in the arena of its test: a Processor and a generator that touches it. The generator has no fuel,
 * and the Processor is empty; {@link Lab#stock} gives them work. A lab in one chunk is a compact
 * lab in the far west ({@link #oneChunk}).
 */
public final class AwayLineFixtures {
    /**
     * Chunks from one part of a lab to the next. A forced chunk keeps the two chunks beside it
     * loaded, so a part that a test lets go is not loaded, whatever other parts are.
     */
    private static final int CHUNKS_APART = GridMemoryFixtures.UNLOADED_CHUNKS_APART;

    /** What {@link Lab#stock} gives a Processor: enough for ten runs. */
    private static final int WATER_MB = 2_500;

    private static final int TUBES = 10;

    /** The first conduit and the length of the run of {@link #longLine}. */
    private static final int LONG_RUN_X = 2;

    static final int LONG_RUN = 20;
    private static final int LONG_LINE_GENERATORS = 4;
    private static final int LONG_LINE_MACHINES = 26;

    /** The parts of a lab that stays loaded. Its twin is a lab of as many away chunks. */
    private static final int HOME_PARTS = 2;

    private static final int GENERATOR_LOCAL_X = 2;

    /** Blocks from the generator to the master of a Processor that stands beside it. */
    private static final int NEAR_PROCESSOR_X = 4;

    private static final int PROCESSOR_LOCAL_X = 13;
    private static final int LOCAL_Z = 8;

    /** The Processor is two blocks wide, and its master is the east one. */
    private static final int PROCESSOR_WIDTH = 2;

    /** Above the roof of the Nether. */
    static final int NETHER_Y = 180;

    private AwayLineFixtures() {
        throw new AssertionError("No instances");
    }

    /**
     * Builds a lab that stays loaded, with the run of conduits of a lab in two away chunks, so the
     * two have the same line loss.
     *
     * @param helper the running test
     * @param region the lab's region number, unique among all tests with regions
     */
    public static Lab home(GameTestHelper helper, int region) {
        return away(helper, region, HOME_PARTS);
    }

    /**
     * Builds a lab whose parts lie in {@code chunks} away chunks, each {@value #CHUNKS_APART}
     * chunks east of the one before: the generator in the first, the Processor and the consumer in
     * the last, and only conduits in each other one. All of them are loaded at first; {@link
     * #setLoaded} lets one go.
     *
     * @param helper the running test
     * @param region the lab's region number, unique among all tests with regions
     * @param chunks the number of away chunks, at least 1
     */
    public static Lab away(GameTestHelper helper, int region, int chunks) {
        Lab lab = new Lab(helper, region, chunks, false);
        lab.build(false);
        return lab;
    }

    /**
     * Builds a lab in away chunks: the generator and the Processor in the first, and an Incubator
     * at the end of the conduits in the last. It has no consumer.
     *
     * @param helper the running test
     * @param region the lab's region number, unique among all tests with regions
     * @param chunks the number of away chunks, at least 2
     * @param incubator false for a twin that has the conduits but no Incubator
     */
    static Lab nearAndFar(GameTestHelper helper, int region, int chunks, boolean incubator) {
        Lab lab = new Lab(helper, region, chunks, true);
        lab.build(incubator);
        return lab;
    }

    /**
     * Builds a Processor with a Basic Generator at its east side in one away chunk. It has no
     * conduit and no other user. The chunk is loaded at first; {@link Lab#setForced} lets it go.
     *
     * @param helper the running test
     * @param level the level of the lab: that of the test, or the Nether, where it stands above the
     *     roof
     * @param region the lab's region number, unique among all tests with regions
     */
    static Lab oneChunk(GameTestHelper helper, ServerLevel level, int region) {
        Lab lab = new Lab(helper, level, region);
        lab.placeGenerator();
        ProcessorFixtures.place(level, lab.processor);
        return lab;
    }

    /**
     * Builds a lab as {@link #oneChunk} does, in the level of the test, but with an Incubator in
     * the place of the Processor.
     *
     * @param helper the running test
     * @param region the lab's region number, unique among all tests with regions
     */
    static Lab oneChunkWithIncubator(GameTestHelper helper, int region) {
        Lab lab = new Lab(helper, helper.getLevel(), region);
        lab.placeGenerator();
        lab.incubator = lab.processor;
        IncubatorFixtures.place(lab.level, lab.incubator);
        return lab;
    }

    /**
     * Builds a Processor with a generator at its east side, in the arena of the test. It has no
     * conduit and no other user.
     *
     * @param helper the running test
     * @param master the place of the Processor's master, relative to the arena; the machine takes
     *     the blocks to the west and to the south of it
     * @param generator the block of the generator, Basic or Creative
     */
    public static Lab compact(GameTestHelper helper, BlockPos master, Block generator) {
        return compact(helper, helper.getLevel(), helper.absolutePos(master), generator);
    }

    /** As {@link #compact}, at an absolute place in any level. Its chunk must be loaded. */
    static Lab compact(GameTestHelper helper, ServerLevel level, BlockPos master, Block generator) {
        Lab lab = new Lab(helper, level, master);
        level.setBlockAndUpdate(lab.generator, generator.defaultBlockState());
        ProcessorFixtures.place(level, lab.processor);
        return lab;
    }

    /**
     * Builds a line of thirty members in the arena: a run of twenty conduits along x, four Creative
     * Generators and 26 Test Machines at its two sides, all with a full buffer.
     *
     * @param helper the running test
     * @param z the row of the conduits, relative to the arena
     * @param consumers how many consumers stand on the run, at most {@value #LONG_RUN}
     * @return the machines; the first generator stands at {@link #longLineGenerator}
     */
    static List<TestMachineBlockEntity> longLine(GameTestHelper helper, int z, int consumers) {
        BlockPos start = new BlockPos(LONG_RUN_X, GridMemoryFixtures.FLOOR_Y, z);
        PowerNetworkGameTests.placeRun(helper, start, LONG_RUN);
        for (int i = 0; i < LONG_LINE_GENERATORS; i++) {
            helper.setBlock(start.east(i).north(), BlockInit.CREATIVE_GENERATOR.get());
        }
        for (int i = 0; i < consumers; i++) {
            PowerFlowFixtures.placeConsumer(helper, start.east(i).above());
        }
        List<TestMachineBlockEntity> machines = new ArrayList<>();
        for (int i = 0; machines.size() < LONG_LINE_MACHINES; i++) {
            machines.add(
                    PowerNetworkGameTests.placeAssembledTestMachine(helper, start.east(i).south()));
            if (i >= LONG_LINE_GENERATORS && machines.size() < LONG_LINE_MACHINES) {
                machines.add(
                        PowerNetworkGameTests.placeAssembledTestMachine(
                                helper, start.east(i).north()));
            }
        }
        return machines;
    }

    /** Gives a Processor fossils with all that ten runs need ({@link Lab#stock}). */
    static void stockProcessor(GameTestHelper helper, ProcessorBlockEntity machine, int fossils) {
        machine.setItem(
                ProcessorBlockEntity.SLOT_TANK_UPGRADE,
                new ItemStack(ItemInit.IRON_TANK_UPGRADE.get()));
        machine.setItem(
                ProcessorBlockEntity.SLOT_FILTER, new ItemStack(ItemInit.IRON_FILTER.get()));
        machine.setItem(
                ProcessorBlockEntity.SLOT_TEST_TUBE,
                new ItemStack(ItemInit.TEST_TUBE_ITEM.get(), TUBES));
        machine.setItem(
                ProcessorBlockEntity.SLOT_INPUT,
                FossilItem.pristineRexSkull().copyWithCount(fossils));
        helper.assertValueEqual(
                machine.getFluidTank().fill(0, Fluids.WATER, WATER_MB, false),
                WATER_MB,
                "mB of water that went in");
    }

    /** Returns the absolute place of the first generator of a {@link #longLine}. */
    static BlockPos longLineGenerator(GameTestHelper helper, int z) {
        return helper.absolutePos(new BlockPos(LONG_RUN_X, GridMemoryFixtures.FLOOR_Y, z).north());
    }

    /**
     * Holds every member of a line that is loaded, as if the player were away, or lets them go. The
     * line then owes the ticks between.
     *
     * @param level the level of the line
     * @param member the absolute place of one of its members
     */
    static void hold(ServerLevel level, BlockPos member, boolean held) {
        for (LineRecord.Member known : recordAt(level, member).members()) {
            BlockPos pos = BlockPos.of(known.pos());
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof AwayMember found) {
                found.setHeldForTests(held);
            }
        }
    }

    /**
     * Returns true when a member's line has a record, the last feed was in the present tick, and
     * every member that is not behind is loaded and did that tick too.
     */
    static boolean owesNothing(ServerLevel level, BlockPos member) {
        long now = level.getGameTime();
        LineRecord record = PowerNetworkManager.get(level).recordAt(member);
        if (record == null) {
            return false;
        }
        for (LineRecord.Member known : record.members()) {
            if (known.behind()) {
                continue;
            }
            BlockPos pos = BlockPos.of(known.pos());
            if (!level.isLoaded(pos)
                    || !(level.getBlockEntity(pos) instanceof AwayMember found)
                    || found.awayClock() < now) {
                return false;
            }
        }
        return record.fedTo() == now;
    }

    /** Fails unless the line of the member at the absolute place has the verdict now. */
    static void assertVerdict(GameTestHelper helper, BlockPos member, Verdict expected) {
        helper.assertValueEqual(
                PowerNetworkManager.get(helper.getLevel()).verdictAt(member),
                expected,
                "the verdict for " + member);
    }

    private static LineRecord recordAt(ServerLevel level, BlockPos member) {
        LineRecord record = PowerNetworkManager.get(level).recordAt(member);
        if (record == null) {
            throw new IllegalStateException("No record knows the member at " + member);
        }
        return record;
    }

    /** Replaces a block entity by one that a chunk load makes from its save. */
    static void saveAndLoad(ServerLevel level, BlockPos pos) {
        BlockEntity saved = level.getBlockEntity(pos);
        BlockEntity loaded =
                BlockEntity.loadStatic(
                        pos,
                        saved.getBlockState(),
                        saved.saveWithFullMetadata(level.registryAccess()),
                        level.registryAccess());
        level.setBlockEntity(Objects.requireNonNull(loaded, "the save gave no block entity"));
    }

    /**
     * Lets the away chunk {@code index} of a lab go, or forces it again, and fails unless the chunk
     * is not loaded, or ticks blocks. A chunk needs some ticks for that: call it in a wait ({@link
     * GridMemoryFixtures#chunkWait}).
     *
     * @param lab the lab
     * @param index the number of the chunk, from 0 at the generator
     * @param loaded true to load the chunk
     */
    public static void setLoaded(Lab lab, int index, boolean loaded) {
        ChunkPos chunk = lab.part(index);
        lab.level.setChunkForced(chunk.x(), chunk.z(), loaded);
        if (loaded) {
            lab.assertTicks(index);
        } else {
            lab.assertNotLoaded(index);
        }
    }

    /**
     * Keeps a part loaded without a tick, as land beyond the simulation distance, or ends that. A
     * part that is forced itself ({@link #setLoaded}) ticks all the same.
     */
    static void setKeptLoaded(Lab lab, int index, boolean kept) {
        ChunkPos chunk = lab.part(index);
        lab.level.setChunkForced(
                chunk.x(), chunk.z() + GridMemoryFixtures.NOT_TICKING_CHUNKS_APART, kept);
    }

    /** Lets a part that is kept loaded go, and fails unless it is loaded and does not tick. */
    static void stopTicking(Lab lab, int index) {
        ChunkPos chunk = lab.part(index);
        lab.level.setChunkForced(chunk.x(), chunk.z(), false);
        lab.helper.assertTrue(
                GridMemoryFixtures.isLoaded(lab.level, chunk)
                        && !lab.level.isPositionTickingWithEntitiesLoaded(chunk.pack()),
                "part " + index + " of the lab ticks or is not loaded");
    }

    /**
     * Fails unless the work, the water, the fuel and the stored energy of two labs are at most one
     * tick apart. Both labs must be loaded. The work counts a finished run by the fossil that it
     * took, so both labs must have started with the same items.
     *
     * @param leastWork the fewest ticks of work since {@link Lab#stock}; two labs with no power are
     *     equal too
     */
    public static void assertWithinOneTick(GameTestHelper helper, Lab a, Lab b, int leastWork) {
        ProcessorBlockEntity processorA = a.processor();
        ProcessorBlockEntity processorB = b.processor();
        long worked = a.ticksOfWork();
        helper.assertTrue(worked >= leastWork, "the first lab worked only " + worked + " ticks");
        assertNear(helper, work(processorA), work(processorB), 1, "ticks of work");
        helper.assertValueEqual(
                waterForNoFossils(processorB),
                waterForNoFossils(processorA),
                "mB of water when each fossil has had its run");
        assertNear(
                helper,
                processorA.storedFe(),
                processorB.storedFe(),
                NublarConfig.machineBaseDrawFePerTick(),
                "FE in the Processor");

        GeneratorBlockEntity generatorA = a.generatorEntity();
        GeneratorBlockEntity generatorB = b.generatorEntity();
        assertNear(helper, fuelTicks(generatorA), fuelTicks(generatorB), 1, "ticks of fuel");
        assertNear(
                helper,
                generatorA.storedFe(),
                generatorB.storedFe(),
                NublarConfig.basicOutputFePerTick(),
                "FE in the generator");
    }

    private static void assertNear(
            GameTestHelper helper, long a, long b, long tolerance, String what) {
        helper.assertTrue(
                Math.abs(a - b) <= tolerance,
                what + ": " + a + " in the first lab, " + b + " in the second");
    }

    /** Returns the ticks of work done, less those of the fossils that are left. */
    private static long work(ProcessorBlockEntity processor) {
        long runTime = processor.tasks().getFirst().currentRunTimeTicks();
        return ProcessorFixtures.progress(processor) - fossils(processor) * runTime;
    }

    private static long waterForNoFossils(ProcessorBlockEntity processor) {
        return processor.waterMb() - fossils(processor) * NublarConfig.processorWaterPerRunMb();
    }

    private static long fossils(ProcessorBlockEntity processor) {
        return processor.getItem(ProcessorBlockEntity.SLOT_INPUT).getCount();
    }

    private static long fuelTicks(GeneratorBlockEntity generator) {
        long perCoal = generator.getLevel().fuelValues().burnDuration(new ItemStack(Items.COAL));
        return generator.burnTicksLeft() + generator.countItem(Items.COAL) * perCoal;
    }

    /** Removes a block, or all cells of a machine, with no drops. */
    static void remove(ServerLevel level, BlockPos pos) {
        BlockEntity found = level.getBlockEntity(pos);
        List<BlockPos> cells = new ArrayList<>();
        if (found instanceof MachineBlockEntity machine) {
            machine.anyCell(cell -> {
                cells.add(cell.immutable());
                return false;
            });
        } else {
            cells.add(pos);
        }
        if (found instanceof Clearable container) {
            container.clearContent();
        }
        for (BlockPos cell : cells) {
            level.setBlockAndUpdate(cell, Blocks.AIR.defaultBlockState());
        }
    }

    /** One lab. All positions are absolute. */
    public static final class Lab {
        private final GameTestHelper helper;
        private final ServerLevel level;

        /** The chunk of the generator in a lab of away chunks; else null. */
        private final @Nullable ChunkPos first;

        private final int parts;
        private final BlockPos generator;
        private final BlockPos processor;

        /** The conduit at the east end; null in a compact lab. */
        private final @Nullable BlockPos lastConduit;

        private final @Nullable BlockPos consumer;
        private @Nullable BlockPos incubator;

        /** The cells of the Test Machines and the far generator. */
        private final List<BlockPos> added = new ArrayList<>();

        private Lab(GameTestHelper helper, ServerLevel level, BlockPos processor) {
            this.helper = helper;
            this.level = level;
            this.first = null;
            this.parts = 0;
            this.generator = processor.east();
            this.processor = processor;
            this.lastConduit = null;
            this.consumer = null;
        }

        private Lab(GameTestHelper helper, int region, int parts, boolean nearProcessor) {
            this.helper = helper;
            this.level = helper.getLevel();
            this.first = GridMemoryFixtures.regionChunk(helper, region);
            this.parts = parts;
            int y = helper.absolutePos(new BlockPos(0, GridMemoryFixtures.FLOOR_Y, 0)).getY();
            this.generator = this.first.getBlockAt(GENERATOR_LOCAL_X, y, LOCAL_Z);
            BlockPos eastEnd = part(parts - 1).getBlockAt(PROCESSOR_LOCAL_X, y, LOCAL_Z);
            this.lastConduit = eastEnd.west(PROCESSOR_WIDTH);
            this.processor =
                    nearProcessor ? this.generator.offset(NEAR_PROCESSOR_X, 0, 1) : eastEnd;
            this.consumer = nearProcessor ? null : this.lastConduit.north();
        }

        /** Makes a lab in one away chunk and loads the chunk. */
        private Lab(GameTestHelper helper, ServerLevel level, int region) {
            this.helper = helper;
            this.level = level;
            this.first = GridMemoryFixtures.regionChunk(helper, region);
            this.parts = 1;
            int y =
                    level.dimension() == Level.NETHER
                            ? NETHER_Y
                            : helper.absolutePos(new BlockPos(0, GridMemoryFixtures.FLOOR_Y, 0))
                                    .getY();
            this.processor = this.first.getBlockAt(PROCESSOR_LOCAL_X, y, LOCAL_Z);
            this.generator = this.processor.east();
            this.lastConduit = null;
            this.consumer = null;
            loadAllNow();
        }

        private void loadAllNow() {
            setForced(true);
            // The ticket of a part loads the chunks beside it later. The run needs them now.
            for (int x = this.first.x(); x <= part(this.parts - 1).x(); x++) {
                this.level.getChunk(x, this.first.z());
            }
        }

        private void placeGenerator() {
            this.level.setBlockAndUpdate(
                    this.generator, BlockInit.BASIC_GENERATOR.get().defaultBlockState());
        }

        private void build(boolean withIncubator) {
            loadAllNow();
            BlockState conduit =
                    BlockInit.POWER_CONDUIT
                            .get()
                            .defaultBlockState()
                            .setValue(PipeBlock.WEST, true)
                            .setValue(PipeBlock.EAST, true);
            for (BlockPos pos : BlockPos.betweenClosed(this.generator.east(), lastConduit())) {
                this.level.setBlockAndUpdate(pos, conduit);
            }
            placeGenerator();
            ProcessorFixtures.place(this.level, this.processor);
            if (this.consumer != null) {
                this.level.setBlockAndUpdate(
                        this.consumer, PowerTestInit.CONSUMER.get().defaultBlockState());
            }
            if (withIncubator) {
                this.incubator = lastConduit().east(PROCESSOR_WIDTH);
                IncubatorFixtures.place(this.level, this.incubator);
            }
        }

        private ChunkPos part(int index) {
            return new ChunkPos(this.first.x() + index * CHUNKS_APART, this.first.z());
        }

        /**
         * Forces every chunk of a lab of away chunks, or lets all of them go in the same tick. They
         * need some ticks to load or to leave: see {@link #assertTicks} and {@link #assertAway}.
         */
        void setForced(boolean forced) {
            for (int i = 0; i < this.parts; i++) {
                this.level.setChunkForced(part(i).x(), part(i).z(), forced);
            }
        }

        /** Returns the generator's position. */
        public BlockPos generator() {
            return this.generator;
        }

        /**
         * Returns the master cell of a lab machine.
         *
         * @param index the machine's number: 0 for the Processor, 1 for an Incubator
         * @throws IndexOutOfBoundsException if the lab has no such machine
         */
        public BlockPos machine(int index) {
            return (this.incubator == null
                            ? List.of(this.processor)
                            : List.of(this.processor, this.incubator))
                    .get(index);
        }

        /** Returns the position of the consumer, beside {@link #lastConduit}. */
        BlockPos consumer() {
            return Objects.requireNonNull(this.consumer, "the lab has no consumer");
        }

        /** Returns the conduit at the east end, which touches the machine there. */
        BlockPos lastConduit() {
            return Objects.requireNonNull(this.lastConduit, "a compact lab has no conduit");
        }

        /** Returns a conduit in the middle of a part, for a part between the first and the last. */
        BlockPos conduitIn(int index) {
            return part(index).getBlockAt(LOCAL_Z, this.generator.getY(), LOCAL_Z);
        }

        /** Returns the generator now; fails when it is gone. Its chunk must be loaded. */
        GeneratorBlockEntity generatorEntity() {
            return entityAt(this.generator, GeneratorBlockEntity.class);
        }

        /** Returns the Processor now; fails when it is gone. Its chunk must be loaded. */
        ProcessorBlockEntity processor() {
            return entityAt(this.processor, ProcessorBlockEntity.class);
        }

        /** Returns the Incubator now. Its chunk must be loaded. */
        IncubatorBlockEntity incubatorEntity() {
            return entityAt(machine(1), IncubatorBlockEntity.class);
        }

        private <T extends BlockEntity> T entityAt(BlockPos pos, Class<T> type) {
            if (type.isInstance(this.level.getBlockEntity(pos))) {
                return type.cast(this.level.getBlockEntity(pos));
            }
            throw this.helper.assertionException(
                    Component.literal("no " + type.getSimpleName() + " at " + pos));
        }

        /** Returns the runs that the Processor finished since {@link #stock}. */
        int finishedRuns() {
            return TUBES - processor().getItem(ProcessorBlockEntity.SLOT_TEST_TUBE).getCount();
        }

        /** Returns the ticks that the Processor worked since {@link #stock}. */
        long ticksOfWork() {
            long runTime = processor().tasks().getFirst().currentRunTimeTicks();
            return finishedRuns() * runTime + ProcessorFixtures.progress(processor());
        }

        /** Returns the tubes with a sample that lie in the output slots of the Processor. */
        int tubesInOutput() {
            int tubes = 0;
            for (int i = 0; i < ProcessorBlockEntity.OUTPUT_SLOT_COUNT; i++) {
                ItemStack stack = processor().getItem(ProcessorBlockEntity.OUTPUT_SLOT_START + i);
                tubes += stack.is(ItemInit.TEST_TUBE_ITEM.get()) ? stack.getCount() : 0;
            }
            return tubes;
        }

        /**
         * Gives the generator coal, and the Processor fossils with all that ten runs need: an iron
         * tank with {@value #WATER_MB} mB of water, ten tubes and a new filter.
         */
        public void stock(int coal, int fossils) {
            if (coal > 0) {
                generatorEntity().setItem(0, new ItemStack(Items.COAL, coal));
            }
            stockProcessor(this.helper, processor(), fossils);
        }

        /** Moves the clocks of the loaded members and the last feed back by {@code ticks}. */
        public void setBack(long ticks) {
            manager().setBackForTests(this.generator, ticks);
        }

        /** Replays all that the lab owes up to {@code gameTime} in one call, and holds it there. */
        public void settleTo(long gameTime) {
            manager().settleForTests(this.generator, gameTime);
        }

        /** Holds the lab as if the player were away: it owes the ticks until {@link #release}. */
        void hold() {
            AwayLineFixtures.hold(this.level, this.generator, true);
        }

        /** Lets a lab that was held go on. */
        void release() {
            AwayLineFixtures.hold(this.level, this.generator, false);
        }

        /**
         * Returns true when the line's last feed was in the present tick, and every member that is
         * not behind is loaded and did that tick too.
         */
        public boolean owesNothing() {
            return AwayLineFixtures.owesNothing(this.level, this.generator);
        }

        /** Returns the record of the lab's line; fails while it has none. */
        public LineRecord record() {
            LineRecord record = manager().recordAt(this.generator);
            if (record == null) {
                throw this.helper.assertionException(Component.literal("the lab has no record"));
            }
            return record;
        }

        private PowerNetworkManager manager() {
            return PowerNetworkManager.get(this.level);
        }

        /** Fails unless every part of the lab is loaded and ticks blocks. */
        void assertTicks() {
            for (int i = 0; i < this.parts; i++) {
                assertTicks(i);
            }
        }

        /**
         * Places a finished Test Machine south of a conduit of the last part.
         *
         * @param west blocks from the last conduit to that one
         */
        void addTestMachine(int west) {
            addTestMachine(lastConduit().west(west).south());
        }

        /**
         * Places a finished Test Machine in the first part, at a conduit that leaves the run.
         *
         * @param east blocks from the generator to the conduit of the run
         * @return the conduit between the run and the machine, which stands south of it
         */
        BlockPos addTestMachineOnBranch(int east) {
            BlockPos branch = this.generator.east(east).south();
            this.level.setBlockAndUpdate(
                    branch,
                    Block.updateFromNeighbourShapes(
                            BlockInit.POWER_CONDUIT.get().defaultBlockState(), this.level, branch));
            this.added.add(branch);
            addTestMachine(branch.south());
            return branch;
        }

        /**
         * Places a fence in the first part: a post at a conduit of the run and a second one six
         * blocks north of it, which gets its power over the wires.
         *
         * @param east blocks from the generator to that conduit
         * @return the base blocks of the two posts
         */
        List<BlockPos> addFence(int east) {
            return addFenceAt(this.generator.east(east).north());
        }

        /**
         * As {@link #addFence}, but the first post takes the place of the conduit. It cuts the run
         * in two, and stands between the cable of the generator and one that has none.
         */
        List<BlockPos> cutRunWithFence(int east) {
            return addFenceAt(this.generator.east(east));
        }

        /** As {@link #addFence}, in the last part of a lab that has no consumer there. */
        List<BlockPos> addFarFence() {
            return addFenceAt(lastConduit().north());
        }

        private List<BlockPos> addFenceAt(BlockPos atRun) {
            List<BlockPos> posts = List.of(atRun, atRun.north(6));
            FenceGameTests.placeFence(this.helper, atRun, posts.getLast());
            this.added.addAll(posts);
            return posts;
        }

        private void addTestMachine(BlockPos master) {
            var registration = TestMachineInit.MACHINE;
            this.level.setBlockAndUpdate(
                    master,
                    registration
                            .block()
                            .get()
                            .defaultBlockState()
                            .setValue(
                                    MachineBlock.PARTS, registration.definition().fullPartsMask()));
            this.level.setBlockAndUpdate(
                    master.above(),
                    registration
                            .partBlock()
                            .get()
                            .defaultBlockState()
                            .setValue(MachinePartBlock.CELL, 1));
            this.added.add(master.above());
            this.added.add(master);
        }

        /**
         * Places a Basic Generator with coal at the conduit of the east end, for a lab with no
         * consumer.
         *
         * @return its position
         */
        BlockPos addFarGenerator(int coal) {
            BlockPos pos = lastConduit().north();
            this.level.setBlockAndUpdate(pos, BlockInit.BASIC_GENERATOR.get().defaultBlockState());
            entityAt(pos, GeneratorBlockEntity.class).setItem(0, new ItemStack(Items.COAL, coal));
            this.added.add(pos);
            return pos;
        }

        /** Removes the near generator and the Processor, with what they hold. */
        void tearDownNearPart() {
            remove(this.level, this.processor);
            remove(this.level, this.generator);
        }

        /**
         * Lets the chunk of a part go inside the next tick of the level: after the lines got their
         * verdicts, and before the chunks and the block entities tick. A command block does it,
         * because the game runs scheduled block ticks at that point.
         *
         * @param index the number of the part
         * @param place the absolute place of the command block, in a chunk that ticks
         */
        void letGoInsideTheNextTick(int index, BlockPos place) {
            this.level.setBlockAndUpdate(place, Blocks.COMMAND_BLOCK.defaultBlockState());
            CommandBlockEntity commandBlock =
                    blockEntityAt(this.helper, place, CommandBlockEntity.class);
            BlockPos corner = part(index).getWorldPosition();
            commandBlock
                    .getCommandBlock()
                    .setCommand("forceload remove " + corner.getX() + " " + corner.getZ());
            commandBlock.markConditionMet();
            this.level.scheduleTick(place, Blocks.COMMAND_BLOCK, 1);
        }

        private void assertTicks(int index) {
            this.helper.assertTrue(
                    this.level.isPositionTickingWithEntitiesLoaded(part(index).pack()),
                    "part " + index + " of the lab does not tick yet");
        }

        /** Fails while the chunk of a part is loaded. */
        void assertNotLoaded(int index) {
            this.helper.assertFalse(
                    GridMemoryFixtures.isLoaded(this.level, part(index)),
                    "part " + index + " of the lab is loaded");
        }

        /** Fails while the chunk of any part is loaded. */
        void assertAway() {
            for (int i = 0; i < this.parts; i++) {
                assertNotLoaded(i);
            }
        }

        /**
         * Removes the lab, and lets the chunks of a lab of away chunks go. Every part must be
         * loaded.
         */
        void clear() {
            remove(this.level, this.processor);
            remove(this.level, this.generator);
            for (BlockPos pos : this.added) {
                remove(this.level, pos);
            }
            if (this.incubator != null) {
                remove(this.level, this.incubator);
            }
            if (this.consumer != null) {
                remove(this.level, this.consumer);
            }
            if (this.lastConduit != null) {
                for (BlockPos pos :
                        BlockPos.betweenClosed(this.generator.east(), this.lastConduit)) {
                    this.level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                }
            }
            setForced(false);
        }
    }
}
