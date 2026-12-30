package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The path node test of one dinosaur for one path computation (playtest 1 fix P6; each animal since
 * F2.2). Made by {@link BodyFit#pathProbe} in {@code FenceAwareNodeEvaluator.prepare} and dropped
 * in its {@code done()}, so the cache and the box are looked up once per path, not per node.
 * Vanilla's own node check looks at the types of whole blocks and accepts gaps lower than the body
 * (a top-half trapdoor is "TRAPDOOR", malus 0, with no collision test; a carpet under a roof is
 * "OPEN"), and the body then stops there.
 */
public final class PathProbe {

    /** A body beside a door panel keeps this far from it, so that the two do not touch. */
    private static final double PANEL_GAP = 1.0E-4D;

    /** The top of a block that fills its cell. */
    private static final double FULL = 1D;

    private final BodyFit fit;
    private final ServerLevel level;
    private final Dinosaur dinosaur;

    /** The body does not move while its path is computed, so one context serves every node. */
    final CollisionContext context;

    /** The width of the box that moves, at its real size. */
    final double width;

    /**
     * The free height that the body needs at each place of the path: its head room where it stands
     * now ({@link BodyRoom#headRoom}), or that of its low pose.
     */
    final double height;

    /** What the blocks are for this animal. */
    final BlockFilter filter;

    final Predicate<BlockState> readAsAir;

    /** The tops of blocks that a search keeps ({@link #readTop}, {@link #readColumnTop}). */
    public interface Tops {
        /** Returns the top of the block in one cell, as {@link #readTop} reads it. */
        double ofBlock(int x, int y, int z);

        /**
         * Returns the highest block in the column of a body that stands in the row above, as {@link
         * #readColumnTop} reads it.
         */
        double ofColumn(int x, int y, int z);
    }

    PathProbe(
            BodyFit fit,
            ServerLevel level,
            Dinosaur dinosaur,
            Predicate<BlockState> readAsAir,
            double height) {
        this.fit = fit;
        this.level = level;
        this.dinosaur = dinosaur;
        this.context = CollisionContext.of(dinosaur);
        this.width = dinosaur.getBbWidth();
        this.height = height;
        this.filter = dinosaur.blockFilter();
        this.readAsAir = readAsAir;
    }

    /** Returns the free height that the body needs at each place of the path, in blocks. */
    public double height() {
        return this.height;
    }

    /**
     * Does the box fit where the body stands at the node (nodeX, nodeY, nodeZ), with its head room
     * over it? Asked of {@link BodyFit#fits} where the body stands at the node ({@link
     * ProbeGrid#nodeCentre}), with the feet where they rest there ({@link BodyFit#feetAt}: on a
     * slab under the node, on a carpet in it). Blocks are read through {@code region}, the path's
     * own chunk view, which never loads a chunk; an unloaded chunk reads as air there, as it does
     * for vanilla's typing, so the answer is "fits" and vanilla's type stands. Cells without a
     * collision shape settle it without the collision query ({@link BodyFit#boxCellsEmpty}). In an
     * open doorway the body also fits beside the panel ({@link #fitsBesidePanel}).
     */
    public boolean fitsAt(BlockGetter region, int nodeX, int nodeY, int nodeZ) {
        double x = ProbeGrid.nodeCentre(nodeX, this.width);
        double z = ProbeGrid.nodeCentre(nodeZ, this.width);
        double feetY = this.fit.feetAt(region, this, x, nodeY, z);
        return this.fit.boxCellsEmpty(region, this, x, feetY, z)
                || this.fits(region, nodeX, nodeY, nodeZ, feetY);
    }

    /**
     * Returns the answer of {@link #fitsAt(BlockGetter, int, int, int)}, with the blocks that the
     * search read before. Two nodes side by side share most columns of a large body.
     *
     * @param tops the tops of the blocks of the region
     */
    public boolean fitsAt(BlockGetter region, Tops tops, int nodeX, int nodeY, int nodeZ) {
        double x = ProbeGrid.nodeCentre(nodeX, this.width);
        double z = ProbeGrid.nodeCentre(nodeZ, this.width);
        boolean standsOnRow = this.standsOnRow(tops, x, nodeY, z);
        double feetY = standsOnRow ? nodeY : this.fit.feetAt(region, this, x, nodeY, z);
        boolean isEmpty =
                feetY == nodeY
                        ? this.areColumnsEmpty(tops, x, nodeY, z)
                        : this.fit.boxCellsEmpty(region, this, x, feetY, z);
        return isEmpty || this.fits(region, nodeX, nodeY, nodeZ, feetY);
    }

    /**
     * Returns whether the body has room at a node for its movement box, and each roof in its head
     * room hangs over water in which it swims. A swimmer needs room for its box only, so it may go
     * from a bank under a deck over the water.
     *
     * @param isLand whether a block column holds no water in which the animal would swim
     */
    public boolean fitsUnderDeck(
            BlockGetter region, int nodeX, int nodeY, int nodeZ, BodyRoom.ColumnTest isLand) {
        double box = this.dinosaur.getBbHeight();
        if (this.height <= box) {
            return false;
        }
        double x = ProbeGrid.nodeCentre(nodeX, this.width);
        double z = ProbeGrid.nodeCentre(nodeZ, this.width);
        double feetY = this.fit.feetAt(region, this, x, nodeY, z);
        AABB zone = BodyRoom.roofZone(x, feetY, z, this.width, box, this.height);
        return !BodyRoom.isUnderRoof(region, this.filter, this.readAsAir, zone, isLand)
                && this.fit.fits(this.level, this.dinosaur, x, feetY, z, box);
    }

    private boolean fits(BlockGetter region, int nodeX, int nodeY, int nodeZ, double feetY) {
        double x = ProbeGrid.nodeCentre(nodeX, this.width);
        double z = ProbeGrid.nodeCentre(nodeZ, this.width);
        return this.fit.fits(this.level, this.dinosaur, x, feetY, z, this.height)
                || this.fitsBesidePanel(region, new BlockPos(nodeX, nodeY, nodeZ), x, feetY, z);
    }

    /**
     * Whether the feet surely rest at the bottom of the node ({@link BodyFit#feetAt}): each column
     * has nothing in the row of the node, and a full block or nothing below it.
     */
    private boolean standsOnRow(Tops tops, double x, int nodeY, double z) {
        for (int bx = this.first(x); bx <= this.last(x); bx++) {
            for (int bz = this.first(z); bz <= this.last(z); bz++) {
                double below = tops.ofBlock(bx, nodeY - 1, bz);
                if (tops.ofBlock(bx, nodeY, bz) != 0D || (below != 0D && below != FULL)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** {@link BodyFit#boxCellsEmpty} for feet at the bottom of the node. */
    private boolean areColumnsEmpty(Tops tops, double x, int nodeY, double z) {
        for (int bx = this.first(x); bx <= this.last(x); bx++) {
            for (int bz = this.first(z); bz <= this.last(z); bz++) {
                if (tops.ofColumn(bx, nodeY - 1, bz) > nodeY + BodyFit.EPSILON) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The first block column of a body with its middle at a coordinate, on one axis. */
    private int first(double middle) {
        return Mth.floor(middle - this.width / 2D + BodyFit.EPSILON);
    }

    private int last(double middle) {
        return Mth.floor(middle + this.width / 2D - BodyFit.EPSILON);
    }

    /**
     * Returns the top of the collision shape in one cell, from the bottom of the cell: 0 for a
     * block that does not stop the body, 1 for a full block, and a number below 0, minus the top,
     * for each other shape. Of such a shape only the parts under the body carry it.
     *
     * @param region the blocks
     */
    public double readTop(BlockGetter region, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        BlockState state = region.getBlockState(pos);
        if (state.isAir()) {
            return 0D;
        }
        VoxelShape shape = BlockReads.shape(region, pos, state, this.filter, this.context);
        if (shape.isEmpty() || BlockReads.isBrokenCover(region, pos, state, this.readAsAir)) {
            return 0D;
        }
        return shape == Shapes.block() ? FULL : -shape.max(Direction.Axis.Y);
    }

    /**
     * Returns the height of the highest collision shape in a column, from a row up to the head room
     * of a body that stands on it, or -infinity for none.
     *
     * @param tops the tops of the blocks
     * @param y the row under the feet: a fence there reaches into the body
     */
    public double readColumnTop(Tops tops, int x, int y, int z) {
        double highest = Double.NEGATIVE_INFINITY;
        // The game knows the highest block of each column, so the open sky over a body, up to 13
        // rows of it, costs no block read.
        int highestBlock = this.level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        int last = Math.min(highestBlock, Mth.floor(y + 1 + this.height - BodyFit.EPSILON));
        for (int row = y; row <= last; row++) {
            double top = Math.abs(tops.ofBlock(x, row, z));
            if (top > 0D) {
                highest = Math.max(highest, row + top);
            }
        }
        return highest;
    }

    /**
     * Whether the body fits into an open doorway at a node beside the panel of the door. The panel
     * fills 3/16 of the opening on one side, so in the middle of the node a body that nearly fills
     * the opening touches it. The walk leads the body along a line beside the panel ({@code
     * DoorAim}), so the node is open when the free part of the opening is as wide as the body: then
     * the box is free right beside the panel. The other side of the opening, a second panel and the
     * lintel are blocks like any other there.
     */
    private boolean fitsBesidePanel(
            BlockGetter region, BlockPos node, double x, double feetY, double z) {
        int cells = BlockReads.cells((float) this.width);
        for (BlockPos cell : BlockPos.betweenClosed(node, node.offset(cells - 1, 0, cells - 1))) {
            BlockState door = region.getBlockState(cell);
            if (!BodyFit.isOpenDoor(door)) {
                continue;
            }
            VoxelShape shape = BlockReads.shape(region, cell, door, this.filter, this.context);
            if (shape.isEmpty()) {
                // A door of another mod can have no panel when it is open.
                continue;
            }
            AABB panel = shape.bounds().move(cell);
            // The door faces along the way through it; its panel stands at one end of this axis.
            boolean isAcrossX = door.getValue(DoorBlock.FACING).getAxis() == Direction.Axis.Z;
            Direction.Axis across = isAcrossX ? Direction.Axis.X : Direction.Axis.Z;
            double beside = this.besidePanel(panel, across, isAcrossX ? x : z);
            if (this.isInOpening(region, node, cells, cell, across, beside)
                    && this.fit.isFreeAt(
                            this.level,
                            this.dinosaur,
                            isAcrossX ? beside : x,
                            feetY,
                            isAcrossX ? z : beside,
                            this.height)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns where the middle of the body is on one axis when it stands right beside a panel, on
     * the side of the panel on which it stands now.
     */
    private double besidePanel(AABB panel, Direction.Axis across, double middle) {
        double reach = this.width / 2D + PANEL_GAP;
        return panel.getCenter().get(across) < middle
                ? Math.max(middle, panel.max(across) + reach)
                : Math.min(middle, panel.min(across) - reach);
    }

    /**
     * Whether a body beside the panel is still in the opening through which the walk leads it: in
     * the columns of the node, or in those of a second open door beside them, as in a double door.
     */
    private boolean isInOpening(
            BlockGetter region,
            BlockPos node,
            int cells,
            BlockPos door,
            Direction.Axis across,
            double middle) {
        int low = Mth.floor(middle - this.width / 2D + BodyFit.EPSILON);
        int high = Mth.floor(middle + this.width / 2D - BodyFit.EPSILON);
        int first = node.get(across);
        return (low >= first || isSecondDoor(region, door, across, low))
                && (high < first + cells || isSecondDoor(region, door, across, high));
    }

    /** Whether an open door that faces the same way stands in the line of a door. */
    private static boolean isSecondDoor(
            BlockGetter region, BlockPos door, Direction.Axis across, int place) {
        BlockState second = region.getBlockState(door.relative(across, place - door.get(across)));
        return BodyFit.isOpenDoor(second) && second.getValue(DoorBlock.FACING).getAxis() != across;
    }
}
