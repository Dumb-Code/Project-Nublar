package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The path node test of one dinosaur, with a herd or alone, for one path computation (playtest 1
 * fix P6; each animal since F2.2). Made by {@link BodyFit#pathProbe} in {@code
 * FenceAwareNodeEvaluator.prepare} and dropped in its {@code done()}, so the cache and the box are
 * looked up once per path, not per node. Vanilla's own node check looks at the types of whole
 * blocks and accepts gaps lower than the body (a top-half trapdoor is "TRAPDOOR", malus 0, with no
 * collision test; a carpet under a roof is "OPEN"), and the body then stops there.
 */
public final class PathProbe {

    /** A body beside a door panel keeps this far from it, so that the two do not touch. */
    private static final double PANEL_GAP = 1.0E-4D;

    private final BodyFit fit;
    private final ServerLevel level;
    private final Dinosaur dinosaur;

    /** The body does not move while its path is computed, so one context serves every node. */
    final CollisionContext context;

    /** The width of the box that moves, at its real size. */
    final double width;

    /** The height of the box that moves, at its real size. */
    final double height;

    /** What the blocks are for this animal. */
    final BlockFilter filter;

    final Predicate<BlockState> readAsAir;

    PathProbe(BodyFit fit, ServerLevel level, Dinosaur dinosaur, Predicate<BlockState> readAsAir) {
        this.fit = fit;
        this.level = level;
        this.dinosaur = dinosaur;
        this.context = CollisionContext.of(dinosaur);
        this.width = dinosaur.getBbWidth();
        this.height = dinosaur.getBbHeight();
        this.filter = dinosaur.blockFilter();
        this.readAsAir = readAsAir;
    }

    /**
     * Does the box fit where the body stands at the node (nodeX, nodeY, nodeZ)? The guard's test
     * ({@link BodyFit#fits}: same box, same cache) at the position vanilla walks the body to
     * ({@link ProbeGrid#nodeCentre}), with the feet where they rest there ({@link BodyFit#feetAt}:
     * on a slab under the node, on a carpet in it). Blocks are read through {@code region}, the
     * path's own chunk view, which never loads a chunk; an unloaded chunk reads as air there, as it
     * does for vanilla's typing, so the answer is "fits" and vanilla's type stands. Cells without a
     * collision shape settle it without the collision query ({@link BodyFit#boxCellsEmpty}). In an
     * open doorway the body also fits beside the panel ({@link #fitsBesidePanel}).
     */
    public boolean fitsAt(BlockGetter region, int nodeX, int nodeY, int nodeZ) {
        double x = ProbeGrid.nodeCentre(nodeX, this.width);
        double z = ProbeGrid.nodeCentre(nodeZ, this.width);
        double feetY = this.fit.feetAt(region, this, x, nodeY, z);
        return this.fit.boxCellsEmpty(region, this, x, feetY, z)
                || this.fit.fits(this.level, this.dinosaur, x, feetY, z)
                || this.fitsBesidePanel(region, new BlockPos(nodeX, nodeY, nodeZ), x, feetY, z);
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
        int cells = Mth.floor(this.width + 1D);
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
                            isAcrossX ? z : beside)) {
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
