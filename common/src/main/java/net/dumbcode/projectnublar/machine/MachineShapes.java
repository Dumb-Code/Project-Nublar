package net.dumbcode.projectnublar.machine;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The collision and outline shapes of one machine, cell by cell, and the one table of where each
 * cell stands for each facing. Each cell's shape is the union of the placed parts' shapes, turned
 * to the machine's facing and moved to the cell, so the shape follows the placed parts. One
 * instance serves one machine: its master block and its part block share it, so the shapes and
 * the blocks that place, find and remove cells use the same turned offsets
 * ({@link #turnedCellOffset}).
 * <p>
 * Part shapes are in master-local space for a machine that faces north: counter-clockwise of the
 * facing (where the columns go) is -x and the back (where the depth goes) is +z. A shape turns
 * about the centre of the master block, as vanilla's {@link Shapes#rotateHorizontal} turns it.
 * The cell offset ({@link MachineDefinition#cellOffset}) turns with the facing before the shape
 * moves by minus that offset.
 * <p>
 * Thread-safe: worldgen, server and render threads may call {@link #cellShape} at the same time.
 * The results are kept in a {@link ConcurrentHashMap}; each is built once and then shared. The
 * turned offsets are built in the constructor and never change.
 */
public final class MachineShapes {
    /** The number of horizontal facings, the facings a machine can have. */
    private static final int FACINGS = 4;

    private final MachineDefinition definition;
    /**
     * Placed parts mask to the shapes of every facing and cell, at {@link #index}. The lists are
     * immutable.
     */
    private final Map<Integer, List<VoxelShape>> shapesByPlacedMask = new ConcurrentHashMap<>();
    /** Each cell's offset from the master, turned to each facing, at {@link #index}. */
    private final Vec3i[] turnedOffsets;

    /**
     * Makes the shapes of one machine. It builds the turned cell offsets at once; no shape is built
     * until one is asked for.
     *
     * @param definition the machine's definition
     */
    public MachineShapes(MachineDefinition definition) {
        this.definition = Objects.requireNonNull(definition, "definition");
        this.turnedOffsets = turnOffsets(definition);
    }

    /**
     * Returns a world point in the north-facing machine's coordinates. The turn undoes
     * {@link Shapes#rotateHorizontal} about the centre of the master cell, even for a click
     * on a part outside that cell.
     *
     * @param point  the world point in blocks
     * @param master the position of the master cell
     * @param facing the horizontal direction of the master
     * @throws IllegalArgumentException if the facing is vertical
     */
    public static Vec3 toLocal(Vec3 point, BlockPos master, Direction facing) {
        Objects.requireNonNull(point, "point");
        Objects.requireNonNull(master, "master");
        Objects.requireNonNull(facing, "facing");
        double x = point.x - master.getX();
        double y = point.y - master.getY();
        double z = point.z - master.getZ();
        return switch (facing) {
            case NORTH -> new Vec3(x, y, z);
            case EAST -> new Vec3(z, y, 1.0 - x);
            case SOUTH -> new Vec3(1.0 - x, y, 1.0 - z);
            case WEST -> new Vec3(1.0 - z, y, x);
            case UP, DOWN -> throw new IllegalArgumentException(
                    "machine facing " + facing + " is not horizontal");
        };
    }

    /**
     * Returns where a cell stands from the master cell, in blocks, for a machine that faces
     * {@code facing}: the definition's cell offset ({@link MachineDefinition#cellOffset}) with its
     * columns turned to the counter-clockwise side of the facing and its depth to the back, as
     * {@code MultiBlockItem} places a multiblock. The master's position plus this offset is the
     * cell's position.
     *
     * @param facing the machine's facing, a horizontal direction
     * @param cell   the cell index, from 0 (the master) to the definition's
     *               {@code cellCount() - 1}
     * @return the turned offset; {@link Vec3i#ZERO} for cell 0
     * @throws IllegalArgumentException  if {@code facing} is up or down
     * @throws IndexOutOfBoundsException if the cell is not in the footprint
     */
    public Vec3i turnedCellOffset(Direction facing, int cell) {
        checkFacingAndCell(facing, cell);
        return this.turnedOffsets[index(facing, cell, this.definition.cellCount())];
    }

    private static Vec3i[] turnOffsets(MachineDefinition definition) {
        int cellCount = definition.cellCount();
        Vec3i[] offsets = new Vec3i[FACINGS * cellCount];
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            Direction side = facing.getCounterClockWise();
            Direction back = facing.getOpposite();
            for (int cell = 0; cell < cellCount; cell++) {
                Vec3i offset = definition.cellOffset(cell);
                offsets[index(facing, cell, cellCount)] = new Vec3i(
                        side.getStepX() * offset.getX() + back.getStepX() * offset.getZ(),
                        offset.getY(),
                        side.getStepZ() * offset.getX() + back.getStepZ() * offset.getZ());
            }
        }
        return offsets;
    }

    /**
     * Returns the shape of one cell, relative to that cell's block. Bits for parts that the
     * machine does not have are ignored, because vanilla asks for the shape of every block state,
     * with any parts value. The same values always give the same object.
     *
     * @param partsMask the placed parts, one bit per part index; 0 gives an empty shape
     * @param facing    the machine's facing, a horizontal direction
     * @param cell      the cell index, from 0 (the master) to the definition's
     *                  {@code cellCount() - 1}
     * @return the union of the placed parts' shapes, turned to {@code facing}, moved by minus
     *         the cell offset
     * @throws IllegalArgumentException  if {@code facing} is up or down
     * @throws IndexOutOfBoundsException if the cell is not in the footprint
     */
    public VoxelShape cellShape(int partsMask, Direction facing, int cell) {
        checkFacingAndCell(facing, cell);
        int placedMask = partsMask & this.definition.fullPartsMask();
        // The key is at most 31 (5 part bits), so boxing it returns a cached Integer and
        // allocates nothing (JLS 5.1.7): this method runs in collision and render paths.
        List<VoxelShape> shapes = this.shapesByPlacedMask.get(placedMask);
        if (shapes == null) {
            shapes = this.shapesByPlacedMask.computeIfAbsent(placedMask, this::buildShapes);
        }
        return shapes.get(index(facing, cell, this.definition.cellCount()));
    }

    private void checkFacingAndCell(Direction facing, int cell) {
        if (facing.getAxis() == Direction.Axis.Y) {
            throw new IllegalArgumentException("machine " + this.definition.name() + ": facing "
                    + facing + " is not horizontal");
        }
        int cellCount = this.definition.cellCount();
        if (cell < 0 || cell >= cellCount) {
            throw new IndexOutOfBoundsException("machine " + this.definition.name() + ": cell "
                    + cell + " is not one of its " + cellCount + " cells");
        }
    }

    /** Returns where a facing's cell sits in the offset table and in a shape list. */
    private static int index(Direction facing, int cell, int cellCount) {
        return facing.get2DDataValue() * cellCount + cell;
    }

    private List<VoxelShape> buildShapes(int placedMask) {
        Map<Direction, VoxelShape> turned = Shapes.rotateHorizontal(union(placedMask));
        int cellCount = this.definition.cellCount();
        VoxelShape[] shapes = new VoxelShape[FACINGS * cellCount];
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            VoxelShape shape = turned.get(facing);
            for (int cell = 0; cell < cellCount; cell++) {
                shapes[index(facing, cell, cellCount)] = moveToCell(shape, facing, cell);
            }
        }
        return List.of(shapes);
    }

    private VoxelShape union(int placedMask) {
        List<MachinePart> parts = this.definition.parts();
        VoxelShape union = Shapes.empty();
        for (int part = 0; part < parts.size(); part++) {
            if ((placedMask & (1 << part)) != 0) {
                union = Shapes.or(union, parts.get(part).shape());
            }
        }
        return union;
    }

    /** Moves a shape that is turned to {@code facing} by minus the cell's turned offset. */
    private VoxelShape moveToCell(VoxelShape shape, Direction facing, int cell) {
        Vec3i offset = this.turnedOffsets[index(facing, cell, this.definition.cellCount())];
        return shape.move(-offset.getX(), -offset.getY(), -offset.getZ());
    }
}
