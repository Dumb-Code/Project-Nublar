package net.dumbcode.projectnublar.block;

import java.util.Objects;
import java.util.function.BiConsumer;
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.Vent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The Advanced Generator's fixed footprint. Model coordinates start at the bottom centre, with
 * positive X to the right, positive Y up and negative Z towards the plain front.
 *
 * <p>The shared shape and offset table is built once. Cache world positions and bounds at setup. A
 * vertical facing throws {@link IllegalArgumentException}. A cell outside 0 through 15 throws
 * {@link IndexOutOfBoundsException}. Null arguments throw {@link NullPointerException}.
 */
public final class AdvancedGeneratorCells {
    /** Number of blocks, including the core. */
    public static final int CELLS = 16;

    /** Upper cell with the pump handle. */
    public static final int PUMP_CELL = 11;

    /** Bottom cell with the left socket. */
    public static final int PORT_LEFT_CELL = 2;

    /** Bottom cell with the right socket. */
    public static final int PORT_RIGHT_CELL = 3;

    /** Centre of the left socket in model units. */
    public static final Vec3 PORT_LEFT = new Vec3(-16, 8, 8);

    /** Centre of the right socket in model units. */
    public static final Vec3 PORT_RIGHT = new Vec3(16, 8, 8);

    private static final int WIDTH = 2;
    private static final int LENGTH = 4;
    private static final int HEIGHT = 2;
    private static final int LAYER = WIDTH * LENGTH;
    private static final int FACINGS = 4;
    private static final double UNITS_PER_BLOCK = 16;
    private static final double RIGHT_CENTER = (WIDTH - 1) / 2.0;
    private static final double FORWARD_CENTER = (LENGTH - 1) / 2.0;
    private static final double HIT_MARGIN = UNITS_PER_BLOCK / 64;
    private static final AABB PUMP_BOX = new AABB(14.5, 18.5, 4.5, 16, 26.5, 9);
    private static final AABB PUMP_TARGET = PUMP_BOX.inflate(HIT_MARGIN);

    private static final SmokeVent ROOF =
            new SmokeVent(new Vec3(0, 32.1, 18.5), new Vec3(9, 0, 3.5), new Vec3(0, 1, 0));
    private static final SmokeVent LEFT = sideVent(-1);
    private static final SmokeVent RIGHT = sideVent(1);
    private static final BlockPos[] offsets = buildOffsets();
    private static final CellShape[][] shapes = buildShapes();

    private AdvancedGeneratorCells() {
        throw new AssertionError("No instances");
    }

    /**
     * One smoke outlet in model space.
     *
     * @param center centre of the outlet in model units
     * @param halfSize distance from the centre to each edge in model units
     * @param direction outward vector that the caller normalises before applying speed
     */
    public record SmokeVent(Vec3 center, Vec3 halfSize, Vec3 direction) {
        /** Checks that all three vectors are present. */
        public SmokeVent {
            Objects.requireNonNull(center);
            Objects.requireNonNull(halfSize);
            Objects.requireNonNull(direction);
        }
    }

    private static SmokeVent sideVent(int sign) {
        return new SmokeVent(
                new Vec3(sign * 14.1, 20.5, -23.5), new Vec3(0, 7, 1.5), new Vec3(sign, 0.35, 0));
    }

    /** Returns the shared area and direction of one vent. */
    public static SmokeVent vent(Vent vent) {
        return switch (vent) {
            case ROOF -> ROOF;
            case LEFT -> LEFT;
            case RIGHT -> RIGHT;
        };
    }

    /**
     * Returns the index in layer, row and then column order. The core is (0, 0, 0).
     *
     * @throws IndexOutOfBoundsException if a coordinate is outside the footprint
     */
    public static int cell(int right, int forward, int up) {
        Objects.checkIndex(right, WIDTH);
        Objects.checkIndex(forward, LENGTH);
        Objects.checkIndex(up, HEIGHT);
        return up * LAYER + forward * WIDTH + right;
    }

    private record CellShape(VoxelShape outline, VoxelShape collision) {}

    /** Returns the cell on the other side of the same two-cell row. */
    public static int mirroredCell(int cell) {
        return Objects.checkIndex(cell, CELLS) ^ 1;
    }

    /** Returns the outer face of a cable socket, or null for a cell without a socket. */
    public static @Nullable Direction socketFace(Direction facing, int cell) {
        checkFacing(facing);
        return switch (Objects.checkIndex(cell, CELLS)) {
            case PORT_LEFT_CELL -> facing.getCounterClockWise();
            case PORT_RIGHT_CELL -> facing.getClockWise();
            default -> null;
        };
    }

    private static BlockPos[] buildOffsets() {
        BlockPos[] result = new BlockPos[FACINGS * CELLS];
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            Direction side = facing.getClockWise();
            for (int forward = 0; forward < LENGTH; forward++) {
                for (int up = 0; up < HEIGHT; up++) {
                    for (int right = 0; right < WIDTH; right++) {
                        BlockPos offset =
                                BlockPos.ZERO
                                        .relative(facing, forward)
                                        .relative(side, right)
                                        .above(up);
                        result[index(facing, cell(right, forward, up))] = offset;
                    }
                }
            }
        }
        return result;
    }

    // Model pixels at rest. The small fittings share planes to keep the outline grid small.
    private static VoxelShape[] partShapes() {
        VoxelShape[] parts = new VoxelShape[AdvancedGeneratorParts.COUNT];
        parts[AdvancedGeneratorParts.CHASSIS] =
                Shapes.or(box(-14, 0, -27.25, 14, 4, 24), box(-15, 0, 24, 15, 4, 27));
        parts[AdvancedGeneratorParts.HOUSING] =
                Shapes.or(
                        box(-12.5, 4, -26, 12.5, 8, 16),
                        box(-13.5, 4, 16, 13.5, 8, 24),
                        box(-14.25, 8, -27.25, 14.25, 32.25, 25),
                        box(-11, 32.25, -24, 11, 33.125, -8),
                        box(-13.5, 10, 25, -9.5, 17, 26.25),
                        box(9.5, 10, 25, 13.5, 17, 26.25),
                        box(-16, 4, 4, -12.5, 12, 12),
                        box(12.5, 4, 4, 16, 12, 12));
        parts[AdvancedGeneratorParts.POWER_RACK] =
                Shapes.or(
                        box(-15.75, 13, -19, -14.25, 30.5, -2),
                        box(14.25, 10, -19, 15.75, 30.5, -2));
        parts[AdvancedGeneratorParts.BREAKER_UNIT] =
                Shapes.or(box(-15.75, 13, 3, -14.25, 30.5, 20), box(14.25, 13, 3, 16, 30.5, 20));
        parts[AdvancedGeneratorParts.CONTROL_CONSOLE] = box(-9.5, 10, 25, 9.5, 30.5, 27);
        return parts;
    }

    private static VoxelShape box(
            double x1, double y1, double z1, double x2, double y2, double z2) {
        return Shapes.create(
                new AABB(
                        toWorld(BlockPos.ZERO, Direction.NORTH, x1, y1, z1),
                        toWorld(BlockPos.ZERO, Direction.NORTH, x2, y2, z2)));
    }

    private static CellShape[][] buildShapes() {
        VoxelShape[] parts = partShapes();
        // Vanilla also queries states that cannot be built by hand.
        CellShape[][] result = new CellShape[AdvancedGeneratorParts.FULL_MASK + 1][offsets.length];
        for (int mask = 0; mask < result.length; mask++) {
            VoxelShape whole = Shapes.empty();
            for (int part = 0; part < parts.length; part++) {
                if ((mask & (1 << part)) != 0) {
                    whole = Shapes.or(whole, parts[part]);
                }
            }
            var turned = Shapes.rotateHorizontal(whole);
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                for (int cell = 0; cell < CELLS; cell++) {
                    int index = index(facing, cell);
                    BlockPos offset = offsets[index];
                    VoxelShape outline =
                            turned.get(facing).move(-offset.getX(), -offset.getY(), -offset.getZ());
                    VoxelShape collision = Shapes.join(outline, Shapes.block(), BooleanOp.AND);
                    result[mask][index] = new CellShape(outline, collision);
                }
            }
        }
        return result;
    }

    private static int index(Direction facing, int cell) {
        checkFacing(facing);
        return facing.get2DDataValue() * CELLS + Objects.checkIndex(cell, CELLS);
    }

    private static void checkFacing(Direction facing) {
        if (!facing.getAxis().isHorizontal()) {
            throw new IllegalArgumentException("Vertical generator facing " + facing);
        }
    }

    /** Returns the position of a cell for placement, use or setup. */
    public static BlockPos cellPos(BlockPos core, Direction facing, int cell) {
        return core.offset(offsets[index(facing, cell)]);
    }

    /** Returns the core position from any cell for use or setup. */
    public static BlockPos corePos(BlockPos pos, Direction facing, int cell) {
        return pos.subtract(offsets[index(facing, cell)]);
    }

    /** Returns the whole fitted model relative to the cell under the crosshair. */
    public static VoxelShape outline(int parts, Direction facing, int cell) {
        return shapes[parts][index(facing, cell)].outline();
    }

    /** Returns only the part of the model inside this cell. A bare upper cell is empty. */
    public static VoxelShape collision(int parts, Direction facing, int cell) {
        return shapes[parts][index(facing, cell)].collision();
    }

    /** Returns the full bounds of all sixteen blocks for setup, including the inset ends. */
    public static AABB footprint(BlockPos core, Direction facing) {
        return AABB.encapsulatingFullBlocks(core, cellPos(core, facing, CELLS - 1));
    }

    /** Converts a model point to a world position for use or setup. */
    public static Vec3 toWorld(BlockPos core, Direction facing, double x, double y, double z) {
        checkFacing(facing);
        Direction side = facing.getClockWise();
        double right = RIGHT_CENTER + x / UNITS_PER_BLOCK;
        double forward = FORWARD_CENTER - z / UNITS_PER_BLOCK;
        return new Vec3(
                core.getX() + 0.5 + side.getStepX() * right + facing.getStepX() * forward,
                core.getY() + y / UNITS_PER_BLOCK,
                core.getZ() + 0.5 + side.getStepZ() * right + facing.getStepZ() * forward);
    }

    /** Returns whether a world hit falls within the pump box grown by 1/64 block. */
    public static boolean isPumpHit(BlockPos core, Direction facing, Vec3 hit) {
        checkFacing(facing);
        Direction side = facing.getClockWise();
        double dx = hit.x - core.getX() - 0.5;
        double dz = hit.z - core.getZ() - 0.5;
        double right = dx * side.getStepX() + dz * side.getStepZ();
        double forward = dx * facing.getStepX() + dz * facing.getStepZ();
        return PUMP_TARGET.contains(
                (right - RIGHT_CENTER) * UNITS_PER_BLOCK,
                (hit.y - core.getY()) * UNITS_PER_BLOCK,
                (FORWARD_CENTER - forward) * UNITS_PER_BLOCK);
    }

    /**
     * Gives the sink each of the 40 outside positions once, with the neighbour's face that touches
     * the generator. Keep these positions after setup for reuse by the power feed.
     */
    public static void forEachOutsideNeighbour(
            BlockPos core, Direction facing, BiConsumer<BlockPos, Direction> sink) {
        Objects.requireNonNull(sink);
        checkFacing(facing);
        Direction side = facing.getClockWise();
        for (int cell = 0; cell < CELLS; cell++) {
            BlockPos pos = cellPos(core, facing, cell);
            outside(sink, pos, cell < LAYER ? Direction.DOWN : Direction.UP);
            outside(sink, pos, cell % WIDTH == 0 ? side.getOpposite() : side);
            int row = cell % LAYER / WIDTH;
            if (row == 0 || row == LENGTH - 1) {
                outside(sink, pos, row == 0 ? facing.getOpposite() : facing);
            }
        }
    }

    private static void outside(
            BiConsumer<BlockPos, Direction> sink, BlockPos pos, Direction side) {
        sink.accept(pos.relative(side), side.getOpposite());
    }
}
