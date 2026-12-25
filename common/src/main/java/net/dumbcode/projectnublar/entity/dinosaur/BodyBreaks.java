package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.api.dinosaur.WaterMotion;
import net.dumbcode.projectnublar.world.LevelWork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What the body of one dinosaur breaks on its way (F2.2): the leaves that a heavy animal touches at
 * a run, and the logs in the way of a charge. Its {@link BlockFilter} says what breaks. Each block
 * drops what it drops in vanilla.
 *
 * <p>Leaves do not stop the body, so they break after the move, as units of the {@link LevelWork}
 * of the level. A log is solid, so it goes before the move, and only its drops wait in that queue.
 * However many blocks break, one animal makes at most one break sound with its chips per tick, and
 * one game event per move. Server thread only.
 *
 * <p>Cost: an animal that breaks nothing now pays for one look at its cached filter. One that runs
 * reads each block of its movement box per move: at most 45 for a Tyrannosaurus and 112 for a
 * Brachiosaurus, and on a climb 54 and 160.
 */
final class BodyBreaks {
    /** The logs that one animal breaks in one tick (start value). */
    private static final int LOGS_PER_TICK = 8;

    /** A charge breaks the logs so far ahead of the move of this tick, in blocks. */
    private static final double CHARGE_REACH_BLOCKS = 1;

    /**
     * The next place of a path is so much higher than the feet when the path climbs, in blocks. A
     * floor lower than a full block, such as farmland, has its places up to an eighth higher.
     */
    private static final double CLIMB_BLOCKS = 0.5;

    /** A body so near a block only touches it, in blocks. */
    private static final double TOUCH_BLOCKS = 1.0E-7;

    private final Dinosaur animal;

    /** The move that runs now; null until it breaks a block. */
    private @Nullable Move move;

    /** The tick of the last broken log, and how many broke in it. */
    private long logTime = Long.MIN_VALUE;

    private int logsOfTick;

    /** The tick of the last break sound. */
    private long soundTime = Long.MIN_VALUE;

    /**
     * Makes the breaks of an animal. It reads nothing of the animal yet.
     *
     * @param animal the animal
     */
    BodyBreaks(Dinosaur animal) {
        this.animal = animal;
    }

    /** One move of the body, for its one game event. */
    private static final class Move {
        private boolean isHeard;
    }

    /**
     * Before the body moves: takes away the logs in the way of a charge.
     *
     * @param motion the motion of this move
     */
    void beforeMove(MoverType type, Vec3 motion) {
        this.move = null;
        if (type == MoverType.SELF
                && this.animal.level() instanceof ServerLevel level
                && this.animal.isCharging()
                && this.animal.blockFilter() instanceof BlockFilter.Trees trees
                && trees.logs() == BlockFilter.Pass.BREAK
                && level.getGameRules().get(GameRules.MOB_GRIEFING)) {
            this.breakLogs(level, trees, motion);
        }
    }

    /** After the body has moved: the leaves that it touches wait to be broken, each once. */
    void afterMove(MoverType type) {
        if (type == MoverType.SELF
                && this.animal.level() instanceof ServerLevel level
                && this.animal.blockFilter() instanceof BlockFilter.Trees trees
                && trees.leaves() == BlockFilter.Pass.BREAK) {
            this.breakLeaves(level, trees);
        }
    }

    // Leaves.

    private void breakLeaves(ServerLevel level, BlockFilter filter) {
        LevelWork work = LevelWork.of(level);
        AABB body = this.animal.getBoundingBox().expandTowards(0, this.climbReach(), 0);
        for (BlockPos pos : BlockPos.betweenClosed(body.deflate(TOUCH_BLOCKS))) {
            if (!work.isWaitingFor(pos)
                    && level.isLoaded(pos)
                    && isBreakableLeaf(level.getBlockState(pos), filter)) {
                BlockPos leaf = pos.immutable();
                Move touch = this.moveNow();
                work.addOnce(leaf, drops -> this.breakLeaf(level, leaf, filter, touch, drops));
            }
        }
    }

    /** How far above the body leaves break: by the step height while the path climbs, else 0. */
    private double climbReach() {
        Path path = this.animal.getNavigation().getPath();
        if (path == null
                || path.isDone()
                || this.animal.waterMode() == WaterMotion.Mode.SWIM
                || path.getNextNodePos().getY() - this.animal.getY() < CLIMB_BLOCKS) {
            return 0;
        }
        return this.animal.maxUpStep();
    }

    private static boolean isBreakableLeaf(BlockState state, BlockFilter filter) {
        return state.getBlock() instanceof LeavesBlock
                && filter.of(state) == BlockFilter.Pass.BREAK;
    }

    /**
     * The unit of one leaf block, in the order of vanilla's {@code Level.destroyBlock}. The leaf
     * stays when the land round it is gone meanwhile, or when the game rule {@code mob_griefing} is
     * off now, and it can be gone itself.
     */
    private void breakLeaf(
            ServerLevel level,
            BlockPos pos,
            BlockFilter filter,
            Move touch,
            LevelWork.Drops drops) {
        if (!level.getGameRules().get(GameRules.MOB_GRIEFING) || !isLandLoaded(level, pos)) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (isBreakableLeaf(state, filter)) {
            this.drop(level, pos, state, null, drops);
            this.remove(level, pos, state, touch);
        }
    }

    // Logs.

    /**
     * Only the way to the sides counts: with the fall of a standing body the box would also reach
     * the logs under its feet.
     */
    private void breakLogs(ServerLevel level, BlockFilter filter, Vec3 motion) {
        double blocks = motion.horizontalDistance();
        if (blocks < TOUCH_BLOCKS) {
            return;
        }
        double share = (blocks + CHARGE_REACH_BLOCKS) / blocks;
        Vec3 way = new Vec3(motion.x * share, 0, motion.z * share);
        AABB body = this.animal.getBoundingBox().deflate(TOUCH_BLOCKS);
        for (BlockPos pos : BlockPos.betweenClosed(body.expandTowards(way))) {
            if (level.isLoaded(pos)
                    && isBreakableLog(level.getBlockState(pos), filter)
                    && meets(body, way, pos)
                    && isLandLoaded(level, pos)) {
                if (!this.mayBreakLog(level.getGameTime())) {
                    return;
                }
                this.breakLog(level, pos.immutable());
            }
        }
    }

    private static boolean isBreakableLog(BlockState state, BlockFilter filter) {
        return !(state.getBlock() instanceof LeavesBlock)
                && filter.of(state) == BlockFilter.Pass.BREAK;
    }

    /**
     * Whether a box that goes along a way meets a block. On a slanted way the box round the whole
     * way also holds blocks beside it.
     */
    private static boolean meets(AABB body, Vec3 way, BlockPos pos) {
        Vec3 from = body.getCenter();
        AABB centres =
                new AABB(pos)
                        .inflate(body.getXsize() / 2, body.getYsize() / 2, body.getZsize() / 2);
        return centres.contains(from) || centres.clip(from, from.add(way)).isPresent();
    }

    /** Counts one more log, up to {@value #LOGS_PER_TICK} in one tick. */
    private boolean mayBreakLog(long gameTime) {
        if (gameTime != this.logTime) {
            this.logTime = gameTime;
            this.logsOfTick = 0;
        }
        if (this.logsOfTick >= LOGS_PER_TICK) {
            return false;
        }
        this.logsOfTick++;
        return true;
    }

    /** The log goes now, and its drops wait in the queue. */
    private void breakLog(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
        this.remove(level, pos, state, this.moveNow());
        LevelWork.of(level).add(drops -> this.drop(level, pos, state, blockEntity, drops));
    }

    // Both.

    /**
     * Whether the chunk of a block and the eight chunks round it are loaded now. A block that goes
     * makes its neighbours look at theirs, and what hangs on it falls with it, so at the edge of
     * the loaded land that would load the next chunk. {@code shouldTickBlocksAt} does not promise
     * this: it counts the simulation distance, which can be larger than the view distance.
     */
    private static boolean isLandLoaded(ServerLevel level, BlockPos pos) {
        int chunkX = SectionPos.blockToSectionCoord(pos.getX());
        int chunkZ = SectionPos.blockToSectionCoord(pos.getZ());
        for (int x = chunkX - 1; x <= chunkX + 1; x++) {
            for (int z = chunkZ - 1; z <= chunkZ + 1; z++) {
                if (level.getChunkSource().getChunkNow(x, z) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    private Move moveNow() {
        if (this.move == null) {
            this.move = new Move();
        }
        return this.move;
    }

    /** Gives the drops of a block as vanilla does for a block that an animal breaks. */
    private void drop(
            ServerLevel level,
            BlockPos pos,
            BlockState state,
            @Nullable BlockEntity blockEntity,
            LevelWork.Drops drops) {
        for (ItemStack stack :
                Block.getDrops(state, level, pos, blockEntity, this.animal, ItemStack.EMPTY)) {
            drops.add(pos, stack);
        }
        state.spawnAfterBreak(level, pos, ItemStack.EMPTY, true);
    }

    /** Takes a block away. The sound with the chips and the game event come only when due. */
    private void remove(ServerLevel level, BlockPos pos, BlockState state, Move cause) {
        long gameTime = level.getGameTime();
        if (gameTime != this.soundTime) {
            this.soundTime = gameTime;
            level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
        }
        BlockState rest = state.getFluidState().createLegacyBlock();
        if (level.setBlock(pos, rest, Block.UPDATE_ALL) && !cause.isHeard) {
            cause.isHeard = true;
            level.gameEvent(GameEvent.BLOCK_DESTROY, pos, GameEvent.Context.of(this.animal, state));
        }
    }
}
