package net.dumbcode.projectnublar.entity.dinosaur;

import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.api.dinosaur.GrowthCurve;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WaterSpots;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Measures the ground of the animals of one level (BD-25 part B, F2.2): first in, first out, one
 * measure at a time, and at most {@code room.fill_cells_per_tick} cells per tick. In game an animal
 * that comes into a new pen knows it within a second. No measure loads land.
 *
 * <p>A measure begins at the animal of its record. It is dropped with the record when the animal is
 * gone or has grown to another size, and a later one also when the animal has left the old cells.
 */
final class RoomFills {
    private final RoomRecords records;
    private final Deque<Job> waiting = new ArrayDeque<>();

    private @Nullable Job running;

    /** What the measures may still count in this tick. */
    private int left;

    private int cellsOfLastTick;

    /** No measure begins before this game time ({@link #rulesChanged}). */
    private long heldUntil;

    RoomFills(RoomRecords records) {
        this.records = records;
    }

    /** One measure, waiting or running. It holds no entity, which would keep its level. */
    private static final class Job {
        private final RoomRecord record;

        /** Whether this is the first measure of the record, which has no cells yet. */
        private final boolean isFirst;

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

        private BlockFilter filter = BlockFilter.VANILLA;
        private double height;

        /** Whether a block changed in the part that is measured already. */
        private boolean isDirty;

        private Job(RoomRecord record, boolean isFirst, long notBefore) {
            this.record = record;
            this.isFirst = isFirst;
            this.notBefore = notBefore;
        }
    }

    // The queue.

    /**
     * Queues the first measure of the ground of an animal, once for its body size. A later measure
     * of its old record is no answer: that one is of another part of the ground.
     */
    void askFirst(UUID animal, int bodyKey) {
        if (!this.hasJob(animal, bodyKey, job -> job.isFirst)) {
            RoomRecord record = new RoomRecord(animal, bodyKey);
            record.isQueued = true;
            this.waiting.addLast(new Job(record, true, 0));
        }
    }

    /** Queues a new measure of a record that has one, once. */
    void askAgain(RoomRecord record, long notBefore) {
        if (!record.isQueued) {
            record.isQueued = true;
            this.waiting.addLast(new Job(record, false, notBefore));
        }
    }

    /** Takes the waiting measure of a dropped record out of the queue. */
    void withdraw(RoomRecord record) {
        if (record.isQueued && this.waiting.removeIf(job -> job.record == record)) {
            record.isQueued = false;
        }
    }

    /** Drops each measure of an animal and a body size, for a test. */
    void stop(UUID animal, int bodyKey) {
        List<Job> theirs = new ArrayList<>(this.waiting);
        if (this.running != null) {
            theirs.add(this.running);
        }
        theirs.removeIf(job -> !isOf(job, animal, bodyKey));
        this.waiting.removeAll(theirs);
        if (theirs.contains(this.running)) {
            this.running = null;
        }
        theirs.forEach(job -> job.record.isQueued = false);
    }

    /** Returns how many measures for an animal and a body size wait or run. */
    int asked(UUID animal, int bodyKey) {
        int count = this.running != null && isOf(this.running, animal, bodyKey) ? 1 : 0;
        for (Job job : this.waiting) {
            count += isOf(job, animal, bodyKey) ? 1 : 0;
        }
        return count;
    }

    private boolean hasJob(UUID animal, int bodyKey, Predicate<Job> kind) {
        Predicate<Job> isTheirs = job -> isOf(job, animal, bodyKey) && kind.test(job);
        return this.running != null && isTheirs.test(this.running)
                || this.waiting.stream().anyMatch(isTheirs);
    }

    private static boolean isOf(Job job, UUID animal, int bodyKey) {
        return job.record.owner().equals(animal) && job.record.bodyKey() == bodyKey;
    }

    int cellsOfLastTick() {
        return this.cellsOfLastTick;
    }

    // One tick.

    void tick(ServerLevel level) {
        int budget = TravelKeys.roomFillCellsPerTick();
        // A budget below the cost of a begin still lets one begin per tick.
        int beginCells = Math.min(budget, RoomRules.START_CELLS);
        this.left = budget;
        while (this.left >= RoomRules.FULL_TEST_CELLS
                && (this.running != null || this.beginNext(level, beginCells))) {
            this.left -= this.goOn(level, this.running, this.left);
        }
        this.cellsOfLastTick = budget - this.left;
    }

    /** Measures the ground of an animal at once, for a test. */
    @Nullable
    RoomRecord measureNow(ServerLevel level, Dinosaur animal, RoomRecord record) {
        Job job = new Job(record, true, 0);
        if (!this.begin(level, job, animal)) {
            return null;
        }
        advance(level, job, animal, Integer.MAX_VALUE);
        this.finish(level, job);
        return record;
    }

    /**
     * Begins the next measure that finds a place to begin at. The others are dropped, and each of
     * them counts too: many animals can stand where none has a place.
     *
     * @param beginCells what must be left of this tick for one begin
     */
    private boolean beginNext(ServerLevel level, int beginCells) {
        long now = level.getGameTime();
        if (now < this.heldUntil) {
            return false;
        }
        List<RoomRecord> without = new ArrayList<>();
        for (Iterator<Job> jobs = this.waiting.iterator();
                jobs.hasNext() && this.running == null && this.left >= beginCells; ) {
            Job job = jobs.next();
            if (job.notBefore > now) {
                continue;
            }
            Dinosaur body = bodyOf(level, job);
            if (body != null && !canMeasure(body)) {
                // It jumps or falls: its place says nothing now.
                continue;
            }
            jobs.remove();
            boolean isKnown = job.isFirst && body != null && this.records.find(body) != null;
            boolean canBegin = body != null && !isKnown;
            this.left -= canBegin ? RoomRules.START_CELLS : 0;
            if (canBegin && this.begin(level, job, body)) {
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
        job.filter = body.blockFilter();
        job.height = body.getBbHeight();
        job.isDirty = false;
        job.record.startedAt = level.getGameTime();
        return true;
    }

    /** Goes on with the running measure. Returns the cells that it took. */
    private int goOn(ServerLevel level, Job job, int budget) {
        Dinosaur body = RoomRecords.bodyOf(level, job.record);
        if (body == null) {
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

    /** Whether an animal stands on the ground or in water, and not in the air. */
    private static boolean canMeasure(Dinosaur animal) {
        return animal.onGround() || animal.isInWater();
    }

    /** The animal that measures; null when it is gone, or has left the cells of a later measure. */
    private static @Nullable Dinosaur bodyOf(ServerLevel level, Job job) {
        Dinosaur body = RoomRecords.bodyOf(level, job.record);
        return body == null || job.isFirst || job.record.holds(body) ? body : null;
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
     * Whether open gates are the only thing that keeps a body from standing at a place. An open
     * gate is a way, as it is for the path search. The stand test calls it a hazard, because nobody
     * shall graze in it. On land that is not loaded there is none.
     */
    static boolean isInOpenGate(
            ServerLevel level, Dinosaur body, BodyFit fit, double x, double feet, double z) {
        BlockFilter filter = body.blockFilter();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        AABB box = BodyFit.boxAt(body, x, z, feet, feet + 1);
        int row = RoomRules.rowOf(feet);
        boolean hasGate = false;
        for (int bx = Mth.floor(box.minX); bx <= Mth.floor(box.maxX); bx++) {
            for (int bz = Mth.floor(box.minZ); bz <= Mth.floor(box.maxZ); bz++) {
                if (!BodyFit.isColumnLoaded(level, bx, bz)) {
                    return false;
                }
                BlockState state = level.getBlockState(pos.set(bx, row, bz));
                boolean isGate =
                        state.getBlock() instanceof FenceGateBlock
                                && state.getValue(FenceGateBlock.OPEN);
                if (!isGate && BlockReads.isHazard(state)
                        || !isFullGround(level, pos.set(bx, row - 1, bz), filter)) {
                    return false;
                }
                hasGate |= isGate;
            }
        }
        return hasGate && fit.isFreeAt(level, body, x, feet, z, body.getBbHeight());
    }

    private static boolean isFullGround(ServerLevel level, BlockPos pos, BlockFilter filter) {
        BlockState state = level.getBlockState(pos);
        return BlockReads.isFullBlock(level, pos, state, filter) && !BlockReads.isHazard(state);
    }

    /**
     * The blocks of a level for the body of one animal. A cell with a full block under each column
     * and nothing in them, as most of a pen is, is seen by a few block reads. All others go through
     * the stand test ({@link BodyFit#standY}).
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
            return Double.isNaN(stand) && this.isInGate(x, feet, z) ? feet : stand;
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
            boolean isFree = isFullGround(this.level, this.pos.set(x, row - 1, z), this.filter);
            for (int y = row; isFree && y < row + this.rows; y++) {
                isFree = this.isEmpty(x, y, z);
            }
            this.freeColumns.put(place, isFree ? (byte) 1 : 0);
            return isFree;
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

        private boolean isInGate(int x, double feet, int z) {
            return isInOpenGate(
                    this.level,
                    this.body,
                    this.fit,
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
    }
}
