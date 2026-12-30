package net.dumbcode.projectnublar.entity.dinosaur;

import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * The hazards in which a body stands (F2.2, rule 11): the cells of a hazard that it touches, and
 * each cell of the same kind that is joined to them, side by side or over a corner. The body may go
 * through these cells, because it has to get out. It may enter no other hazard, also none of the
 * same kind with free ground between the two.
 *
 * <p>It reads the blocks round the body only as far as a question needs them, and it loads no
 * chunk. For the questions of one test or of one path search: it does not see a block that changes
 * later.
 */
public final class HazardPatch {
    /**
     * A patch has at most so many cells; those farther away belong to no patch. On flat ground that
     * is a patch 16 blocks wide (a guess). In game an animal gets out of a larger one in more than
     * one path.
     */
    private static final int MOST_CELLS = 256;

    private final BlockGetter level;
    private final Function<BlockState, @Nullable Hazard> kindOf;
    private final LongSet cells = new LongOpenHashSet();

    /** The cells whose neighbours nobody has asked for yet. */
    private final LongArrayFIFOQueue open = new LongArrayFIFOQueue();

    private final Set<Hazard> kinds = EnumSet.noneOf(Hazard.class);
    private final BlockPos.MutableBlockPos next = new BlockPos.MutableBlockPos();

    /**
     * Makes a patch with no cell yet.
     *
     * @param level the blocks to read
     * @param kindOf gives the hazard that a block is, or null for a block that does not count
     */
    HazardPatch(BlockGetter level, Function<BlockState, @Nullable Hazard> kindOf) {
        this.level = level;
        this.kindOf = kindOf;
    }

    /** Adds a cell that the body touches. */
    void add(BlockPos cell, Hazard kind) {
        this.kinds.add(kind);
        this.addCell(cell);
    }

    private void addCell(BlockPos cell) {
        long place = cell.asLong();
        if (this.cells.add(place)) {
            this.open.enqueue(place);
        }
    }

    /** Returns whether the body touches no hazard at all. */
    public boolean isEmpty() {
        return this.kinds.isEmpty();
    }

    /** Returns the kinds of the hazards that the body touches. */
    public Set<Hazard> kinds() {
        return this.kinds;
    }

    /**
     * Returns whether a cell with a hazard in it belongs to the hazards in which the body stands.
     */
    public boolean holds(BlockPos cell) {
        long place = cell.asLong();
        while (!this.cells.contains(place)) {
            if (this.open.isEmpty() || this.cells.size() >= MOST_CELLS) {
                return false;
            }
            this.addNeighbours(BlockPos.of(this.open.dequeueLong()));
        }
        return true;
    }

    private void addNeighbours(BlockPos cell) {
        Hazard kind = this.kindAt(cell);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    this.next.setWithOffset(cell, dx, dy, dz);
                    if (kind != null && this.kindAt(this.next) == kind) {
                        this.addCell(this.next);
                    }
                }
            }
        }
    }

    private @Nullable Hazard kindAt(BlockPos cell) {
        boolean isLoaded =
                !(this.level instanceof CollisionGetter blocks)
                        || BodyFit.isColumnLoaded(blocks, cell.getX(), cell.getZ());
        return isLoaded ? this.kindOf.apply(this.level.getBlockState(cell)) : null;
    }
}
