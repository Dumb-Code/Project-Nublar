package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.blockEntityAt;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.item.FossilItem;
import net.dumbcode.projectnublar.power.LineRecord;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.power.api.AwayMember;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

/**
 * The labs of the tests of a power line that is not whole. A lab lies far west of its test, in a
 * region of its own ({@link GridMemoryFixtures#regionChunk}): a Basic Generator at the west end of
 * a run of conduits, and at the east end a Processor and a GameTest consumer. A compact lab stands
 * in the arena of its test: a Processor and a generator that touches it. The generator has no fuel,
 * and the Processor is empty; {@link Lab#stock} gives them work.
 */
public final class AwayLineFixtures {
    /**
     * Chunks from one part of a lab to the next. A forced chunk keeps the two chunks beside it
     * loaded, so a part that a test lets go is not loaded, whatever other parts are.
     */
    private static final int CHUNKS_APART = GridMemoryFixtures.UNLOADED_CHUNKS_APART;

    /** The parts of a lab that stays loaded. Its twin is a lab of as many away chunks. */
    private static final int HOME_PARTS = 2;

    private static final int GENERATOR_LOCAL_X = 2;
    private static final int PROCESSOR_LOCAL_X = 13;
    private static final int LOCAL_Z = 8;

    /** The Processor is two blocks wide, and its master is the east one. */
    private static final int PROCESSOR_WIDTH = 2;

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
        Lab lab = new Lab(helper, region, chunks);
        lab.build();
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
        Lab lab = new Lab(helper, helper.absolutePos(master));
        lab.level.setBlockAndUpdate(lab.generator, generator.defaultBlockState());
        ProcessorFixtures.place(lab.level, lab.processor);
        return lab;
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
     * Fails unless the work, the water, the fuel and the stored energy of two labs are at most one
     * tick apart. Both labs must be loaded. The work counts a finished run by the fossil that it
     * took, so both labs must have started with the same items.
     */
    public static void assertWithinOneTick(GameTestHelper helper, Lab a, Lab b) {
        ProcessorBlockEntity processorA = a.processor();
        ProcessorBlockEntity processorB = b.processor();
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

    /** One lab. All positions are absolute. */
    public static final class Lab {
        private static final int WATER_MB = 2_500;
        private static final int TUBES = 10;

        private final GameTestHelper helper;
        private final ServerLevel level;

        /** The chunk of the generator in a lab of away chunks; else null. */
        private final @Nullable ChunkPos first;

        private final int parts;
        private final BlockPos generator;
        private final BlockPos processor;
        private final @Nullable BlockPos consumer;

        private Lab(GameTestHelper helper, BlockPos processor) {
            this.helper = helper;
            this.level = helper.getLevel();
            this.first = null;
            this.parts = 0;
            this.generator = processor.east();
            this.processor = processor;
            this.consumer = null;
        }

        private Lab(GameTestHelper helper, int region, int parts) {
            this.helper = helper;
            this.level = helper.getLevel();
            this.first = GridMemoryFixtures.regionChunk(helper, region);
            this.parts = parts;
            int y = helper.absolutePos(new BlockPos(0, GridMemoryFixtures.FLOOR_Y, 0)).getY();
            this.generator = this.first.getBlockAt(GENERATOR_LOCAL_X, y, LOCAL_Z);
            this.processor = part(parts - 1).getBlockAt(PROCESSOR_LOCAL_X, y, LOCAL_Z);
            this.consumer = lastConduit().north();
        }

        private void build() {
            for (int i = 0; i < this.parts; i++) {
                this.level.setChunkForced(part(i).x(), part(i).z(), true);
            }
            // The ticket of a part loads the chunks beside it later. The run needs them now.
            for (int x = this.first.x(); x <= part(this.parts - 1).x(); x++) {
                this.level.getChunk(x, this.first.z());
            }
            BlockState conduit =
                    BlockInit.POWER_CONDUIT
                            .get()
                            .defaultBlockState()
                            .setValue(PipeBlock.WEST, true)
                            .setValue(PipeBlock.EAST, true);
            for (BlockPos pos : BlockPos.betweenClosed(this.generator.east(), lastConduit())) {
                this.level.setBlockAndUpdate(pos, conduit);
            }
            this.level.setBlockAndUpdate(
                    this.generator, BlockInit.BASIC_GENERATOR.get().defaultBlockState());
            ProcessorFixtures.place(this.level, this.processor);
            this.level.setBlockAndUpdate(
                    this.consumer, PowerTestInit.CONSUMER.get().defaultBlockState());
        }

        private ChunkPos part(int index) {
            return new ChunkPos(this.first.x() + index * CHUNKS_APART, this.first.z());
        }

        /** Returns the generator's position. */
        public BlockPos generator() {
            return this.generator;
        }

        /**
         * Returns the master cell of a lab machine.
         *
         * @param index the machine's number: 0 for the Processor, the only one
         * @throws IndexOutOfBoundsException if the lab has no such machine
         */
        public BlockPos machine(int index) {
            return List.of(this.processor).get(index);
        }

        /** Returns the position of the consumer, beside {@link #lastConduit}. */
        BlockPos consumer() {
            return Objects.requireNonNull(this.consumer, "a compact lab has no consumer");
        }

        /** Returns the conduit that touches the Processor. */
        BlockPos lastConduit() {
            return this.processor.west(PROCESSOR_WIDTH);
        }

        /** Returns a conduit in the middle of a part, for a part between the first and the last. */
        BlockPos conduitIn(int index) {
            return part(index).getBlockAt(LOCAL_Z, this.generator.getY(), LOCAL_Z);
        }

        /** Returns the generator now; fails when it is gone. Its chunk must be loaded. */
        GeneratorBlockEntity generatorEntity() {
            return blockEntityAt(this.helper, this.generator, GeneratorBlockEntity.class);
        }

        /** Returns the Processor now; fails when it is gone. Its chunk must be loaded. */
        ProcessorBlockEntity processor() {
            return blockEntityAt(this.helper, this.processor, ProcessorBlockEntity.class);
        }

        /**
         * Gives the generator coal, and the Processor fossils with all that ten runs need: an iron
         * tank with {@value #WATER_MB} mB of water, ten tubes and a new filter.
         */
        public void stock(int coal, int fossils) {
            if (coal > 0) {
                generatorEntity().setItem(0, new ItemStack(Items.COAL, coal));
            }
            ProcessorBlockEntity machine = processor();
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
            this.helper.assertValueEqual(
                    machine.getFluidTank().fill(0, Fluids.WATER, WATER_MB, false),
                    WATER_MB,
                    "mB of water that went in");
        }

        /** Moves the clocks of the loaded members and the last feed back by {@code ticks}. */
        public void setBack(long ticks) {
            manager().setBackForTests(this.generator, ticks);
        }

        /**
         * Returns true when the line's last feed was in the present tick, and every member is
         * loaded and did that tick too.
         */
        public boolean owesNothing() {
            long now = this.level.getGameTime();
            LineRecord record = record();
            for (LineRecord.Member member : record.members()) {
                BlockPos pos = BlockPos.of(member.pos());
                if (!this.level.isLoaded(pos)
                        || !(this.level.getBlockEntity(pos) instanceof AwayMember found)
                        || found.awayClock() < now) {
                    return false;
                }
            }
            return record.fedTo() == now;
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

        /** Removes a lab of away chunks and lets the chunks go. Every part must be loaded. */
        void clear() {
            List<BlockPos> blocks = new ArrayList<>();
            processor()
                    .anyCell(cell -> {
                        blocks.add(cell.immutable());
                        return false;
                    });
            blocks.add(this.consumer);
            blocks.add(this.generator);
            for (BlockPos pos : BlockPos.betweenClosed(this.generator.east(), lastConduit())) {
                blocks.add(pos.immutable());
            }
            for (BlockPos pos : blocks) {
                this.level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
            for (int i = 0; i < this.parts; i++) {
                this.level.setChunkForced(part(i).x(), part(i).z(), false);
            }
        }
    }
}
