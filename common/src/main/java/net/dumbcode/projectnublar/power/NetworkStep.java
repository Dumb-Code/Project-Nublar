package net.dumbcode.projectnublar.power;

import it.unimi.dsi.fastutil.longs.LongList;
import java.util.List;
import net.dumbcode.projectnublar.power.api.AwayMember;
import net.dumbcode.projectnublar.power.api.PowerSource;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

/**
 * One tick of the networks of a line: when it is, and which blocks take part. A block that takes no
 * part gives nothing, gets nothing and hears nothing, also when it is loaded. The networks run a
 * tick of the level and a replayed tick by the same rules ({@link PowerNetwork#run}).
 *
 * <p>Game-thread only. It loads no chunk.
 */
interface NetworkStep {
    /** Returns the game time of the tick. */
    long gameTime();

    /**
     * Returns true for a tick of the past: nobody sees its load, it leaves nothing for outside
     * blocks, and an open end does not stop a trip.
     */
    boolean replays();

    /** Returns the generator at {@code pos}; null when it takes no part. */
    @Nullable
    PowerSource source(long pos);

    /**
     * Returns true when a generator of {@code network} is away: its chunk is not loaded, or the
     * line runs without it.
     */
    boolean lacksSource(PowerNetwork network);

    /** Returns the block entity of the endpoint at {@code pos}; null when it takes no part. */
    @Nullable
    BlockEntity receiver(long pos);

    /**
     * Returns the remembered loads that the generators of {@code network} pay in this tick, in
     * place of its users that are no members; empty in a tick of the level.
     */
    List<LineRecord.RestLoad> restLoads(PowerNetwork network);

    /**
     * The level's own tick: every loaded block takes part, but a member that its line left behind
     * only when it did this tick. The manager uses one object for all ticks.
     */
    final class Live implements NetworkStep {
        private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        private ServerLevel level;
        private @Nullable LineRecord record;

        /**
         * Starts the tick of one line.
         *
         * @param level the level that ticks
         * @param record the record of the line, or null
         */
        void start(ServerLevel level, @Nullable LineRecord record) {
            this.level = level;
            this.record = record;
        }

        @Override
        public long gameTime() {
            return this.level.getGameTime();
        }

        @Override
        public boolean replays() {
            return false;
        }

        @Override
        public @Nullable PowerSource source(long pos) {
            return receiver(pos) instanceof PowerSource source ? source : null;
        }

        @Override
        public boolean lacksSource(PowerNetwork network) {
            LongList sources = network.sources();
            for (int i = 0; i < sources.size(); i++) {
                long pos = sources.getLong(i);
                if (source(pos) == null
                        && (PowerNetworkManager.chunkAt(this.level, pos) == null
                                || blockEntityAt(pos) instanceof PowerSource)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public @Nullable BlockEntity receiver(long pos) {
            BlockEntity found = blockEntityAt(pos);
            boolean leftBehind =
                    this.record != null
                            && this.record.isBehind(pos)
                            && found instanceof AwayMember member
                            && !member.didTick(gameTime());
            return leftBehind ? null : found;
        }

        @Override
        public List<LineRecord.RestLoad> restLoads(PowerNetwork network) {
            return List.of();
        }

        private @Nullable BlockEntity blockEntityAt(long pos) {
            LevelChunk chunk = PowerNetworkManager.chunkAt(this.level, pos);
            return chunk == null ? null : chunk.getBlockEntity(this.cursor.set(pos));
        }
    }
}
