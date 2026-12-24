package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.api.dinosaur.GrowthCurve;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ThinCover;
import net.dumbcode.projectnublar.entity.dinosaur.TravelKeys;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WaterSpots;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Measures the ground of the herds of one level (BD-25 part B, F2.2): first in, first out, one
 * measure at a time, and at most {@code room.fill_cells_per_tick} cells per tick. In game a herd
 * that comes into a new pen knows it within a second. No measure loads land.
 *
 * <p>A measure needs a body. The first one of a record begins at the animal that asked for it, a
 * later one at an animal that stands in the old cells, the leader first. A measure whose animal is
 * gone begins again with another one, or is dropped with its record when there is none.
 */
final class RoomFills {
    private final RoomRecords records;
    private final Deque<Job> waiting = new ArrayDeque<>();

    private @Nullable Job running;
    private int cellsOfLastTick;

    /** No measure begins before this game time ({@link #rulesChanged}). */
    private long heldUntil;

    RoomFills(RoomRecords records) {
        this.records = records;
    }

    /** One measure, waiting or running. It holds no entity, which would keep its level. */
    private static final class Job {
        private final RoomRecord record;

        /** The animal that asked for the first measure of a record; null for a later one. */
        private final @Nullable UUID asker;

        private final long notBefore;

        // While it runs.

        private RoomRules.@Nullable Fill fill;

        /**
         * The stand tests of this measure alone: their answers are kept for a second, and the next
         * measure needs new ones.
         */
        private BodyFit fit = new BodyFit();

        /**
         * The columns that this measure has read: 1 for free ground, 0 for any other. A wide body
         * stands over each column many times.
         */
        private Long2ByteOpenHashMap freeColumns = new Long2ByteOpenHashMap();

        private @Nullable UUID body;
        private BlockFilter filter = BlockFilter.VANILLA;
        private double height;

        /** Whether a block changed in the part that is measured already. */
        private boolean isDirty;

        private Job(RoomRecord record, @Nullable UUID asker, long notBefore) {
            this.record = record;
            this.asker = asker;
            this.notBefore = notBefore;
        }
    }

    // The queue.

    /**
     * Queues the first measure of the ground of an animal, once for its owner and body size. A
     * measure that waits for a record is no answer: that one is of another part of the ground.
     */
    void askFirst(Dinosaur animal, Object owner, int bodyKey) {
        if (this.hasJob(owner, bodyKey, job -> job.asker != null)) {
            return;
        }
        RoomRecord record = new RoomRecord(owner, bodyKey);
        record.isQueued = true;
        this.waiting.addLast(new Job(record, animal.getUUID(), 0));
    }

    /** Queues a new measure of a record that has one, once. */
    void askAgain(RoomRecord record, long notBefore) {
        if (!record.isQueued) {
            record.isQueued = true;
            this.waiting.addLast(new Job(record, null, notBefore));
        }
    }

    /** Takes the waiting measure of a dropped record out of the queue. */
    void withdraw(RoomRecord record) {
        if (record.isQueued && this.waiting.removeIf(job -> job.record == record)) {
            record.isQueued = false;
        }
    }

    /** Drops each measure of an owner and a body size, for a test. */
    void stop(Object owner, int bodyKey) {
        List<Job> theirs = new ArrayList<>(this.waiting);
        if (this.running != null) {
            theirs.add(this.running);
        }
        theirs.removeIf(job -> !isOf(job, owner, bodyKey));
        this.waiting.removeAll(theirs);
        if (theirs.contains(this.running)) {
            this.running = null;
        }
        theirs.forEach(job -> job.record.isQueued = false);
    }

    /** Whether a measure for an owner and a body size waits or runs. */
    boolean isAsked(Object owner, int bodyKey) {
        return this.hasJob(owner, bodyKey, job -> true);
    }

    private boolean hasJob(Object owner, int bodyKey, Predicate<Job> kind) {
        Predicate<Job> isTheirs = job -> isOf(job, owner, bodyKey) && kind.test(job);
        return this.running != null && isTheirs.test(this.running)
                || this.waiting.stream().anyMatch(isTheirs);
    }

    private static boolean isOf(Job job, Object owner, int bodyKey) {
        return job.record.owner().equals(owner) && job.record.bodyKey() == bodyKey;
    }

    int cellsOfLastTick() {
        return this.cellsOfLastTick;
    }

    // One tick.

    void tick(ServerLevel level) {
        int budget = TravelKeys.roomFillCellsPerTick();
        int left = budget;
        while (left >= RoomRules.FULL_TEST_CELLS
                && (this.running != null || this.beginNext(level))) {
            left -= this.goOn(level, this.running, left);
        }
        this.cellsOfLastTick = budget - left;
    }

    /** Measures the ground of an animal at once, for a test. */
    @Nullable
    RoomRecord measureNow(ServerLevel level, Dinosaur animal, RoomRecord record) {
        Job job = new Job(record, animal.getUUID(), 0);
        if (!this.begin(level, job, animal)) {
            return null;
        }
        advance(level, job, animal, Integer.MAX_VALUE);
        this.finish(level, job);
        return record;
    }

    private boolean beginNext(ServerLevel level) {
        long now = level.getGameTime();
        if (now < this.heldUntil) {
            return false;
        }
        List<RoomRecord> without = new ArrayList<>();
        for (Iterator<Job> jobs = this.waiting.iterator();
                jobs.hasNext() && this.running == null; ) {
            Job job = jobs.next();
            if (job.notBefore > now) {
                continue;
            }
            Dinosaur body = this.bodyOf(level, job);
            if (body != null && !body.onGround() && !body.isInWater()) {
                // It jumps or falls: its place says nothing now.
                continue;
            }
            jobs.remove();
            boolean isKnown = job.asker != null && body != null && this.records.find(body) != null;
            if (body != null && !isKnown && this.begin(level, job, body)) {
                this.running = job;
            } else {
                job.record.isQueued = false;
                without.add(job.record);
            }
        }
        // Not before the end of the loop: those who hear of it can ask for a new measure.
        without.forEach(this.records::drop);
        return this.running != null;
    }

    private boolean begin(ServerLevel level, Job job, Dinosaur body) {
        int columns = RoomRules.columnsOf(body.getBbWidth());
        RoomRules.Fill fill = new RoomRules.Fill(columns, body.maxUpStep(), BodyFit.MAX_DROP);
        job.fit = new BodyFit();
        job.freeColumns = new Long2ByteOpenHashMap();
        BodyGround ground = new BodyGround(level, body, job);
        if (!fill.begin(ground, body.getX(), RoomRecord.feetOf(body), body.getZ())) {
            return false;
        }
        job.fill = fill;
        job.body = body.getUUID();
        job.filter = body.blockFilter();
        job.height = body.getBbHeight();
        job.isDirty = false;
        job.record.startedAt = level.getGameTime();
        return true;
    }

    /** Goes on with the running measure. Returns the cells that it took. */
    private int goOn(ServerLevel level, Job job, int budget) {
        Dinosaur body = GroupManager.resolve(level, job.body);
        if (body == null || !RoomRecords.reads(body, job.record)) {
            this.running = null;
            this.waiting.addLast(job);
            return 0;
        }
        int taken = advance(level, job, body, budget);
        if (job.fill.result() != null) {
            this.running = null;
            this.finish(level, job);
        }
        return taken;
    }

    private static int advance(ServerLevel level, Job job, Dinosaur body, int budget) {
        job.fit.startBatch(body);
        try {
            return job.fill.advance(new BodyGround(level, body, job), budget);
        } finally {
            job.fit.endBatch();
        }
    }

    private void finish(ServerLevel level, Job job) {
        job.record.isQueued = false;
        this.records.watch().remove(job.record);
        job.record.take(job.fill, job.filter, job.height, level.getGameTime());
        this.records.put(job.record);
        if (job.isDirty) {
            // It does not begin again at once: a door that moves all the time would hold the
            // others.
            this.records.groundChanged(job.record);
        }
    }

    /** The animal that measures: the one that asked, or one that stands in the old cells. */
    private @Nullable Dinosaur bodyOf(ServerLevel level, Job job) {
        if (job.asker != null) {
            Dinosaur asker = GroupManager.resolve(level, job.asker);
            return asker != null && RoomRecords.reads(asker, job.record) ? asker : null;
        }
        return RoomRecords.readerIn(level, job.record);
    }

    // Changes while a measure runs.

    /** Hears of a changed block. */
    void blockChanged(
            ServerLevel level, long chunk, BlockPos pos, BlockState before, BlockState after) {
        if (this.isTouched(chunk, pos)) {
            this.running.isDirty |=
                    RoomRecord.differs(level, pos, before, after, this.running.filter);
        }
    }

    /**
     * Hears that the rules changed: the running measure has some cells by the old ones. An animal
     * takes its new step only in its next growth pass, so no measure begins before each has had
     * one: it would keep the old step to its end, and nobody would measure again.
     */
    void rulesChanged(long now) {
        this.heldUntil = now + GrowthCurve.PASS_TICKS;
        if (this.running != null) {
            this.running.isDirty = true;
        }
    }

    /** Hears of a wire, a post or its power that changed. */
    void fenceChanged(long chunk, BlockPos pos) {
        if (this.isTouched(chunk, pos)) {
            this.running.isDirty = true;
        }
    }

    private boolean isTouched(long chunk, BlockPos pos) {
        Job job = this.running;
        return job != null
                && !job.isDirty
                && job.fill.chunks().contains(chunk)
                && job.fill.isTouchedBy(pos, job.height);
    }

    // The blocks for one body.

    /** Returns whether the land of a chunk is loaded and ticks. Reads no block. */
    static boolean isTicking(ServerLevel level, long chunk) {
        return level.isPositionEntityTicking(
                new BlockPos(ChunkPos.getX(chunk) << 4, 0, ChunkPos.getZ(chunk) << 4));
    }

    /**
     * The blocks of a level for the body of one animal. A cell with a full block under each column
     * and nothing in them, as most of a pen is, is seen by a few block reads. All others go through
     * the stand test of the herd ({@link BodyFit#standY}).
     *
     * <p>An open gate is a way, as it is for the path search. The stand test of the herd calls it a
     * hazard, because nobody shall graze in it.
     */
    private static final class BodyGround implements RoomRules.Ground {
        /** The search for the floor under a swimmer goes down in steps of so many blocks. */
        private static final int FLOOR_STEP = 2;

        private final ServerLevel level;
        private final Dinosaur body;
        private final BodyFit fit;
        private final Long2ByteOpenHashMap freeColumns;
        private final BlockFilter filter;
        private final Predicate<BlockState> covers;
        private final int columns;
        private final int rows;
        private final double step;
        private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        private long lastChunk = ChunkPos.INVALID_CHUNK_POS;
        private boolean lastTicks;

        private BodyGround(ServerLevel level, Dinosaur body, Job job) {
            this.level = level;
            this.body = body;
            this.fit = job.fit;
            this.freeColumns = job.freeColumns;
            this.filter = body.blockFilter();
            this.covers = ThinCover.readAsAir(body);
            this.columns = RoomRules.columnsOf(body.getBbWidth());
            this.rows = Mth.ceil(body.getBbHeight());
            this.step = body.maxUpStep();
        }

        @Override
        public boolean ticks(int x, int z) {
            long chunk = ChunkPos.pack(x >> 4, z >> 4);
            if (chunk != this.lastChunk) {
                this.lastChunk = chunk;
                this.lastTicks = isTicking(this.level, chunk);
            }
            return this.lastTicks;
        }

        /**
         * Whether the body in a column is inside the world border. The border is an edge like a
         * wall. The box tests of vanilla see it only from close by.
         */
        private boolean isInWorld(int x, int z) {
            return this.level
                    .getWorldBorder()
                    .isWithinBounds(
                            RoomRules.middleOf(x, this.columns),
                            RoomRules.middleOf(z, this.columns),
                            -this.body.getBbWidth() / 2D);
        }

        @Override
        public boolean isFree(int x, double feet, int z) {
            return this.isInWorld(x, z) && this.isPlain(x, feet, z);
        }

        @Override
        public double standAt(int x, double feet, int z, boolean swims) {
            if (!this.isInWorld(x, z) || this.isInClosedDoor(x, feet, z)) {
                return Double.NaN;
            }
            double stand = this.standFrom(x, feet, z);
            for (double rise = this.step - 1; Double.isNaN(stand) && rise > 0; rise--) {
                stand = this.standFrom(x, feet + rise, z);
            }
            if (Double.isNaN(stand) && swims) {
                // It wades out of the water: its feet are far below the surface.
                double depth = this.body.bodyBox().height();
                for (int down = FLOOR_STEP;
                        Double.isNaN(stand) && down <= depth;
                        down += FLOOR_STEP) {
                    stand = this.standFrom(x, feet - down, z);
                }
            }
            return Double.isNaN(stand) && this.isInOpenGate(x, feet, z) ? feet : stand;
        }

        private double standFrom(int x, double feet, int z) {
            return this.fit.standY(
                    this.level,
                    this.body,
                    RoomRules.middleOf(x, this.columns),
                    feet,
                    RoomRules.middleOf(z, this.columns),
                    BodyFit.Footing.WADE);
        }

        /** Whether the body surely stands here at the same height as before. */
        private boolean isPlain(int x, double feet, int z) {
            int row = RoomRules.rowOf(feet);
            if (feet - row > BodyFit.EPSILON) {
                return false;
            }
            int firstX = RoomRules.firstColumn(x, this.columns);
            int firstZ = RoomRules.firstColumn(z, this.columns);
            for (int bx = firstX; bx < firstX + this.columns; bx++) {
                for (int bz = firstZ; bz < firstZ + this.columns; bz++) {
                    if (!this.isFreeColumn(bx, row, bz)) {
                        return false;
                    }
                }
            }
            return true;
        }

        /** Whether a column has a full block under a row, and nothing in the rows of the body. */
        private boolean isFreeColumn(int x, int row, int z) {
            long place = BlockPos.asLong(x, row, z);
            byte known = this.freeColumns.getOrDefault(place, (byte) -1);
            if (known >= 0) {
                return known == 1;
            }
            boolean isFree = this.isFullGround(x, row - 1, z);
            for (int y = row; isFree && y < row + this.rows; y++) {
                isFree = this.isEmpty(x, y, z);
            }
            this.freeColumns.put(place, isFree ? (byte) 1 : 0);
            return isFree;
        }

        private boolean isFullGround(int x, int y, int z) {
            BlockState state = this.level.getBlockState(this.pos.set(x, y, z));
            return BlockReads.isFullBlock(this.level, this.pos, state, this.filter)
                    && !BlockReads.isHazard(state);
        }

        private boolean isEmpty(int x, int y, int z) {
            BlockState state = this.level.getBlockState(this.pos.set(x, y, z));
            if (state.isAir()) {
                return true;
            }
            return !BlockReads.isHazard(state)
                    && (BlockReads.shape(this.level, this.pos, state, this.filter).isEmpty()
                            || BlockReads.isBrokenCover(this.level, this.pos, state, this.covers));
        }

        /**
         * Whether a closed door stands in one of the columns. Its panel lies on the side of its
         * block, so a small body has room beside it.
         */
        private boolean isInClosedDoor(int x, double feet, int z) {
            int row = RoomRules.rowOf(feet);
            int firstX = RoomRules.firstColumn(x, this.columns);
            int firstZ = RoomRules.firstColumn(z, this.columns);
            for (int bx = firstX; bx < firstX + this.columns; bx++) {
                for (int bz = firstZ; bz < firstZ + this.columns; bz++) {
                    BlockState state = this.level.getBlockState(this.pos.set(bx, row, bz));
                    if (state.getBlock() instanceof DoorBlock && !BodyFit.isOpenDoor(state)) {
                        return true;
                    }
                }
            }
            return false;
        }

        /** Whether open gates are the only thing that keeps the body from standing here. */
        private boolean isInOpenGate(int x, double feet, int z) {
            int row = RoomRules.rowOf(feet);
            int firstX = RoomRules.firstColumn(x, this.columns);
            int firstZ = RoomRules.firstColumn(z, this.columns);
            boolean hasGate = false;
            for (int bx = firstX; bx < firstX + this.columns; bx++) {
                for (int bz = firstZ; bz < firstZ + this.columns; bz++) {
                    BlockState state = this.level.getBlockState(this.pos.set(bx, row, bz));
                    boolean isGate =
                            state.getBlock() instanceof FenceGateBlock
                                    && state.getValue(FenceGateBlock.OPEN);
                    if (!isGate && BlockReads.isHazard(state)
                            || !this.isFullGround(bx, row - 1, bz)) {
                        return false;
                    }
                    hasGate |= isGate;
                }
            }
            return hasGate
                    && this.fit.isFreeAt(
                            this.level,
                            this.body,
                            RoomRules.middleOf(x, this.columns),
                            feet,
                            RoomRules.middleOf(z, this.columns));
        }

        @Override
        public double swimAt(int x, double feet, int z) {
            int surface = this.surfaceAt(x, RoomRules.rowOf(feet), z);
            if (surface == Integer.MIN_VALUE || !this.isInWorld(x, z)) {
                return Double.NaN;
            }
            double swim =
                    this.fit.standY(
                            this.level,
                            this.body,
                            RoomRules.middleOf(x, this.columns),
                            surface,
                            RoomRules.middleOf(z, this.columns),
                            BodyFit.Footing.SWIM);
            // Where it wades, the answer is the height of the floor.
            return swim == surface ? surface : Double.NaN;
        }

        /**
         * The row over the water that a body comes to from a row: up from water at its feet, else
         * down as far as it drops. {@link Integer#MIN_VALUE} for none.
         */
        private int surfaceAt(int x, int row, int z) {
            int y = row;
            if (this.isWater(x, y, z)) {
                int highest = row + Mth.ceil(this.body.bodyBox().height());
                while (y <= highest && this.isWater(x, y, z)) {
                    y++;
                }
                return y > highest ? Integer.MIN_VALUE : y;
            }
            while (y >= row - BodyFit.MAX_DROP && this.isEmpty(x, y, z)) {
                y--;
            }
            return this.isWater(x, y, z) ? y + 1 : Integer.MIN_VALUE;
        }

        private boolean isWater(int x, int y, int z) {
            return WaterSpots.isWater(this.level.getBlockState(this.pos.set(x, y, z)));
        }

        @Override
        public boolean isFenceAt(int x, double feet, int z) {
            int row = RoomRules.rowOf(feet);
            int firstX = RoomRules.firstColumn(x, this.columns);
            int firstZ = RoomRules.firstColumn(z, this.columns);
            for (int bx = firstX; bx < firstX + this.columns; bx++) {
                for (int bz = firstZ; bz < firstZ + this.columns; bz++) {
                    for (int by = row - 1; by < row + this.rows; by++) {
                        this.pos.set(bx, by, bz);
                        // Iron bars and glass panes are one class.
                        if (BlockReads.isFenceLike(this.level, this.pos)
                                || this.level.getBlockState(this.pos).getBlock()
                                        instanceof IronBarsBlock) {
                            return true;
                        }
                    }
                }
            }
            return false;
        }
    }
}
