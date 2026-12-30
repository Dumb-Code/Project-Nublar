package net.dumbcode.projectnublar.gametest.power;

import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.TestMachineInit;
import net.dumbcode.projectnublar.power.PowerNetwork;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The fixtures of the grid memory tests ({@link GridMemoryGameTests}, {@link
 * GridMemoryEdgeGameTests}): a conduit run from a chunk that the test keeps loaded (its home) to a
 * generator in a chunk that the test loads and lets go (the away chunk). Both lie far west of the
 * test, each test in a region of its own, so no ticket of another test's structure or region keeps
 * the away chunk loaded.
 *
 * <p>A forced chunk has ticket level 31, and each ring of chunks around it adds 1: level 32 still
 * ticks blocks, level 33 is a loaded chunk whose blocks do not tick, and from level 34 on the chunk
 * is not loaded. Its holder and its block entities stay in memory up to the game's highest level,
 * so a chunk 3 chunks from the home chunk goes away as a chunk at the edge of the loaded area does
 * in play, and comes back with the same block entities.
 */
final class GridMemoryFixtures {
    /** The arena floor is template y=0; blocks stand at y=1. */
    static final int FLOOR_Y = 1;

    /** Chunks from the home chunk to an away chunk that is not loaded once it is let go. */
    static final int UNLOADED_CHUNKS_APART = 3;

    /** Chunks from the home chunk to an away chunk that stays loaded but ticks no block. */
    static final int NOT_TICKING_CHUNKS_APART = 2;

    /** Blocks west of the test to its first region: far from every test structure of the run. */
    private static final int FAR_WEST_BLOCKS = 2048;

    /**
     * Blocks between two regions: more than the width of a batch's grid of structures, so the
     * regions of two tests of one batch never share a loaded chunk.
     */
    private static final int REGION_BLOCKS = 1024;

    /** The local x and z of the run's start and of the generator in their chunks. */
    private static final int CHUNK_MIDDLE = 8;

    /**
     * Block flags that send the change to clients and update no neighbour, so no neighbour read
     * loads a chunk.
     */
    private static final int NO_NEIGHBOUR_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private GridMemoryFixtures() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the chunk of region {@code region}: far west of the test, on the test's chunk row.
     *
     * @param helper the running test
     * @param region the test's region number, unique among the grid memory tests
     */
    static ChunkPos regionChunk(GameTestHelper helper, int region) {
        BlockPos origin = helper.absolutePos(new BlockPos(0, FLOOR_Y, 0));
        return new ChunkPos(
                SectionPos.blockToSectionCoord(
                        origin.getX() - FAR_WEST_BLOCKS - region * REGION_BLOCKS),
                SectionPos.blockToSectionCoord(origin.getZ()));
    }

    /**
     * Returns {@code check} for a wait on chunks to load, tick, unload or come back: when it fails,
     * the server gives its chunk and disk threads the real time of one tick before the next try.
     *
     * <p>A GameTest server starts each tick as soon as the last one ends, so a test that is alone
     * in its batch can use up 1200 ticks in 0.2 seconds. Chunks and their entities load and save on
     * other threads, which need real time, and a chunk ticks no block entity until its entities
     * have loaded. With this wait, a tick limit gives those threads the time that it gives them on
     * a running server. The check comes first, at the same point of the tick as without the wait,
     * so the test sees a change in the tick after the chunk work made it.
     */
    static Runnable chunkWait(GameTestHelper helper, Runnable check) {
        return () -> {
            try {
                check.run();
            } catch (GameTestAssertException notYet) {
                ServerLevel level = helper.getLevel();
                long tickEnd = Util.getNanos() + level.tickRateManager().nanosecondsPerTick();
                level.getServer().managedBlock(() -> Util.getNanos() >= tickEnd);
                throw notYet;
            }
        };
    }

    /** Returns true when the chunk is loaded now ({@code getChunkNow}); it loads nothing. */
    static boolean isLoaded(ServerLevel level, ChunkPos chunk) {
        return level.getChunkSource().getChunkNow(chunk.x(), chunk.z()) != null;
    }

    /**
     * Returns the energy of a generator and of each consumer, buffered or drained: the sum that
     * stands while the generator is away.
     */
    private static long energySum(
            GeneratorBlockEntity generator, TestConsumerBlockEntity[] consumers) {
        long sum = generator.getEnergyStorage().getEnergy();
        for (TestConsumerBlockEntity consumer : consumers) {
            sum += consumer.energyFe() + consumer.drainedFe();
        }
        return sum;
    }

    /** Fills the generator's buffer. */
    static void fillBuffer(GeneratorBlockEntity generator) {
        EnergyStorage buffer = generator.getEnergyStorage();
        buffer.setEnergy(buffer.getCapacity());
    }

    /** Loads {@code tag} into the placed block entity, as a chunk load reads its save. */
    static void load(GameTestHelper helper, BlockEntity blockEntity, CompoundTag tag) {
        try (ProblemReporter.ScopedCollector reporter =
                new ProblemReporter.ScopedCollector(blockEntity.problemPath(), Constants.LOG)) {
            blockEntity.loadWithComponents(
                    TagValueInput.create(reporter, helper.getLevel().registryAccess(), tag));
        }
    }

    /**
     * Returns the block entity at the absolute position {@code pos}; fails when it is not a {@code
     * type}. The chunk must be loaded: a read of a chunk that is not loaded loads it. ({@code
     * GameTestHelper.relativePos} turns a test that has no rotation by 180 degrees, so the far
     * positions stay absolute.)
     */
    static <T extends BlockEntity> T blockEntityAt(
            GameTestHelper helper, BlockPos pos, Class<T> type) {
        BlockEntity blockEntity = helper.getLevel().getBlockEntity(pos);
        if (!type.isInstance(blockEntity)) {
            throw helper.assertionException(
                    Component.literal(
                            "no "
                                    + type.getSimpleName()
                                    + " at "
                                    + pos.toShortString()
                                    + ": "
                                    + blockEntity));
        }
        return type.cast(blockEntity);
    }

    /**
     * A conduit run along the middle row of its chunks, from the middle of the home chunk east to a
     * generator in the middle of the away chunk, with consumers north of the run's first conduits,
     * Test Machines south of them, and a second generator west of its first conduit (the home
     * generator). Positions are absolute.
     */
    static final class SplitRun {
        final GameTestHelper helper;
        final ServerLevel level;
        final ChunkPos home;
        final ChunkPos away;
        final BlockPos runStart;
        final BlockPos generatorPos;

        private SplitRun(GameTestHelper helper, int region, int chunksApart) {
            this.helper = helper;
            this.level = helper.getLevel();
            this.home = regionChunk(helper, region);
            this.away = new ChunkPos(this.home.x() + chunksApart, this.home.z());
            int y = helper.absolutePos(new BlockPos(0, FLOOR_Y, 0)).getY();
            int z = this.home.getBlockZ(CHUNK_MIDDLE);
            this.runStart = new BlockPos(this.home.getBlockX(CHUNK_MIDDLE), y, z);
            this.generatorPos = new BlockPos(this.away.getBlockX(CHUNK_MIDDLE), y, z);
        }

        /**
         * Makes the run of region {@code region} with its away chunk {@code chunksApart} chunks
         * east of its home chunk, and force-loads both chunks.
         */
        static SplitRun forceLoad(GameTestHelper helper, int region, int chunksApart) {
            SplitRun run = new SplitRun(helper, region, chunksApart);
            run.level.setChunkForced(run.home.x(), run.home.z(), true);
            run.setAwayForced(true);
            return run;
        }

        /** Returns the number of conduits from the run's start to the generator. */
        int runLength() {
            return this.generatorPos.getX() - this.runStart.getX();
        }

        /** Force-loads the away chunk again, or lets it go. */
        void setAwayForced(boolean forced) {
            this.level.setChunkForced(this.away.x(), this.away.z(), forced);
        }

        /** Fails unless every chunk from the home chunk to the away chunk is loaded. */
        void assertAllLoaded() {
            for (int x = this.home.x(); x <= this.away.x(); x++) {
                ChunkPos chunk = new ChunkPos(x, this.home.z());
                this.helper.assertTrue(
                        isLoaded(this.level, chunk), "the chunk " + chunk + " has not loaded yet");
            }
        }

        /** Fails unless every chunk of the run is loaded and ticks block entities. */
        void assertReadyForPlacement() {
            assertAllLoaded();
            for (int x = this.home.x(); x <= this.away.x(); x++) {
                ChunkPos chunk = new ChunkPos(x, this.home.z());
                this.helper.assertTrue(
                        this.level.isPositionTickingWithEntitiesLoaded(chunk.pack()),
                        "the chunk " + chunk + " is not ready to tick block entities");
            }
        }

        /** Fails while the away chunk is loaded. */
        void assertAwayNotLoaded() {
            this.helper.assertTrue(
                    !isLoaded(this.level, this.away),
                    "the away chunk " + this.away + " is still loaded");
        }

        /**
         * Places the conduits from the run's start up to the generator, linked west to east. It
         * places the conduits from {@code from} on, and updates no neighbour of the last one, so a
         * run built while the away chunk is not loaded reads nothing there.
         *
         * @param from the first conduit to place, from 0 at the run's start
         * @param to the conduit after the last one to place, at most {@link #runLength()}
         */
        void placeConduits(int from, int to) {
            BlockState conduit = BlockInit.POWER_CONDUIT.get().defaultBlockState();
            for (int i = from; i < to; i++) {
                BlockState state =
                        conduit.setValue(PipeBlock.WEST, i > 0).setValue(PipeBlock.EAST, true);
                int flags = i == to - 1 ? NO_NEIGHBOUR_FLAGS : Block.UPDATE_ALL;
                this.level.setBlock(this.runStart.east(i), state, flags);
            }
        }

        /** Places the whole run of conduits; every chunk of the run must be loaded. */
        void placeRun() {
            placeConduits(0, runLength());
        }

        /** Places a Basic Generator at the run's end and returns its block entity. */
        GeneratorBlockEntity placeGenerator() {
            this.level.setBlockAndUpdate(
                    this.generatorPos, BlockInit.BASIC_GENERATOR.get().defaultBlockState());
            return generator();
        }

        /** Places a Basic Generator west of the run's start and returns its block entity. */
        GeneratorBlockEntity placeHomeGenerator() {
            this.level.setBlockAndUpdate(
                    homeGeneratorPos(), BlockInit.BASIC_GENERATOR.get().defaultBlockState());
            return blockEntityAt(this.helper, homeGeneratorPos(), GeneratorBlockEntity.class);
        }

        /** Returns the generator's block entity now; fails when none stands there. */
        GeneratorBlockEntity generator() {
            return blockEntityAt(this.helper, this.generatorPos, GeneratorBlockEntity.class);
        }

        /** Places a consumer north of the run's conduit {@code index} and returns it. */
        TestConsumerBlockEntity placeConsumer(int index) {
            BlockPos pos = consumerPos(index);
            this.level.setBlockAndUpdate(pos, PowerTestInit.CONSUMER.get().defaultBlockState());
            return blockEntityAt(this.helper, pos, TestConsumerBlockEntity.class);
        }

        /** Places a consumer north of each of the run's first {@code count} conduits. */
        TestConsumerBlockEntity[] placeConsumers(int count) {
            TestConsumerBlockEntity[] consumers = new TestConsumerBlockEntity[count];
            for (int i = 0; i < count; i++) {
                consumers[i] = placeConsumer(i);
            }
            return consumers;
        }

        /** Places a Test Machine south of the run's first conduit ({@link #placeMachine(int)}). */
        TestMachineBlockEntity placeMachine() {
            return placeMachine(0);
        }

        /**
         * Places a finished Test Machine with a full buffer south of the run's conduit {@code
         * index}, on a stone floor, as a creative player who uses the Assembled item on the floor's
         * top face, and returns its master's block entity.
         */
        TestMachineBlockEntity placeMachine(int index) {
            BlockPos master = machinePos(index);
            this.level.setBlockAndUpdate(master.below(), Blocks.STONE.defaultBlockState());
            this.level.setBlockAndUpdate(master, Blocks.AIR.defaultBlockState());
            this.level.setBlockAndUpdate(master.above(), Blocks.AIR.defaultBlockState());
            Player creative = this.helper.makeMockPlayer(GameType.CREATIVE);
            creative.setItemInHand(
                    InteractionHand.MAIN_HAND,
                    new ItemStack(TestMachineInit.MACHINE.assembledItem().get()));
            BlockPos floor = master.below();
            BlockHitResult hit =
                    new BlockHitResult(
                            Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false);
            creative.getMainHandItem()
                    .useOn(new UseOnContext(creative, InteractionHand.MAIN_HAND, hit));
            return blockEntityAt(this.helper, master, TestMachineBlockEntity.class);
        }

        /** Returns the network of the run's first conduit; null when it is on none. */
        @Nullable
        PowerNetwork network() {
            return PowerNetworkManager.get(this.level).networkOf(this.runStart);
        }

        /** Returns the network of the run's first conduit; fails when it is on none. */
        PowerNetwork assertNetwork() {
            PowerNetwork network = network();
            if (network == null) {
                throw this.helper.assertionException(
                        Component.literal("the run's first conduit is on no network"));
            }
            return network;
        }

        /**
         * Removes every block of the run, the generators, the consumers and the machine, and lets
         * both chunks go. Both chunks must be loaded.
         *
         * @param consumers how many consumers the test placed
         * @param machine the machine the test placed south of the first conduit, or null
         */
        void clear(int consumers, @Nullable TestMachineBlockEntity machine) {
            BlockState air = Blocks.AIR.defaultBlockState();
            for (int i = 0; i < consumers; i++) {
                this.level.setBlockAndUpdate(consumerPos(i), air);
            }
            if (machine != null) {
                clearMachine(0, machine);
            }
            for (int i = 0; i < runLength(); i++) {
                this.level.setBlockAndUpdate(this.runStart.east(i), air);
            }
            this.level.setBlockAndUpdate(this.generatorPos, air);
            this.level.setBlockAndUpdate(homeGeneratorPos(), air);
            this.level.setChunkForced(this.home.x(), this.home.z(), false);
            setAwayForced(false);
        }

        /**
         * Empties the machine south of the run's conduit {@code index} and removes it and its
         * floor; its chunk must be loaded.
         */
        void clearMachine(int index, TestMachineBlockEntity machine) {
            BlockState air = Blocks.AIR.defaultBlockState();
            machine.setItem(TestMachine.SLOT_INPUT, ItemStack.EMPTY);
            machine.setItem(TestMachine.SLOT_OUTPUT, ItemStack.EMPTY);
            BlockPos master = machinePos(index);
            this.level.setBlockAndUpdate(master.above(), air);
            this.level.setBlockAndUpdate(master, air);
            this.level.setBlockAndUpdate(master.below(), air);
        }

        private BlockPos consumerPos(int index) {
            return this.runStart.east(index).north();
        }

        private BlockPos machinePos(int index) {
            return this.runStart.east(index).south();
        }

        private BlockPos homeGeneratorPos() {
            return this.runStart.west();
        }
    }

    /**
     * The state of a run when its generator went away: the generator's burn ticks left, energy and
     * last tick, each consumer's energy, and the energy sum ({@link #energySum}). The checks read
     * the consumers and a generator object only, never the away chunk.
     */
    static final class HeldState {
        private final TestConsumerBlockEntity[] consumers;
        private final int[] consumerFe;
        final int burnTicksLeft;
        private final int generatorFe;
        private final long lastTickGameTime;
        private final long energySum;

        private HeldState(GeneratorBlockEntity generator, TestConsumerBlockEntity[] consumers) {
            this.consumers = consumers;
            this.consumerFe = new int[consumers.length];
            for (int i = 0; i < consumers.length; i++) {
                this.consumerFe[i] = consumers[i].energyFe();
            }
            this.burnTicksLeft = generator.burnTicksLeft();
            this.generatorFe = generator.getEnergyStorage().getEnergy();
            this.lastTickGameTime = generator.lastTickGameTime();
            this.energySum = energySum(generator, consumers);
        }

        /** Records the state of {@code generator} and {@code consumers} now. */
        static HeldState record(
                GeneratorBlockEntity generator, TestConsumerBlockEntity[] consumers) {
            return new HeldState(generator, consumers);
        }

        /**
         * Fails unless each consumer is powered and holds the energy it held, and the energy sum
         * with {@code generator} is the same: nothing moved and nothing was made.
         */
        void assertKept(GameTestHelper helper, GeneratorBlockEntity generator) {
            for (int i = 0; i < this.consumers.length; i++) {
                helper.assertTrue(
                        this.consumers[i].isPowered(), "consumer " + i + " lost its power state");
                helper.assertValueEqual(
                        this.consumers[i].energyFe(), this.consumerFe[i], "FE in consumer " + i);
            }
            helper.assertValueEqual(
                    energySum(generator, this.consumers),
                    this.energySum,
                    "the energy sum while the generator is away");
        }

        /** Fails unless the generator object still has its burn ticks left and its energy. */
        void assertGeneratorIdle(GameTestHelper helper, GeneratorBlockEntity generator) {
            helper.assertTrue(
                    generator.burnTicksLeft() == this.burnTicksLeft
                            && generator.getEnergyStorage().getEnergy() == this.generatorFe,
                    "the generator that is away burned or gave energy");
        }

        /**
         * Fails unless the generator that came back did all the ticks after its last one, the tick
         * of {@code gameTime} live and the others in a replay: each burned what was lit, made its
         * energy, and paid the draw of each consumer. A replayed tick pays the draw in full, and
         * the live one only for the room of the consumer. Its slot held no more fuel, and the
         * conduits must lose nothing.
         */
        void assertCaughtUp(GameTestHelper helper, GeneratorBlockEntity generator, long gameTime) {
            long elapsed = gameTime - this.lastTickGameTime;
            helper.assertValueEqual(
                    (long) generator.burnTicksLeft(),
                    Math.max(0L, this.burnTicksLeft - elapsed),
                    "burn ticks left " + elapsed + " ticks after the generator's last tick");
            helper.assertTrue(
                    generator.getItem(0).isEmpty(),
                    "fuel in the slot after the replay: " + generator.getItem(0));

            int draw = TestConsumerBlockEntity.DRAW_FE_PER_TICK;
            int liveDraw = 0;
            for (int fe : this.consumerFe) {
                liveDraw += Math.min(draw, TestConsumerBlockEntity.CAPACITY_FE - fe);
            }
            int capacity = generator.getEnergyStorage().getCapacity();
            int energy = this.generatorFe;
            for (long tick = 1; tick <= elapsed; tick++) {
                if (tick <= this.burnTicksLeft) {
                    energy = Math.min(capacity, energy + NublarConfig.basicOutputFePerTick());
                }
                int paid = tick < elapsed ? draw * this.consumers.length : liveDraw;
                energy -= Math.min(energy, paid);
            }
            helper.assertValueEqual(
                    generator.storedFe(),
                    energy,
                    "FE in the generator " + elapsed + " ticks after its last tick");
        }
    }
}
