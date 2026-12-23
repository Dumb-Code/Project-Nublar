package net.dumbcode.projectnublar.incubator.rule;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;

/**
 * Where an egg lies in the nest and from which side the claw takes it. The egg lies along the
 * pickup direction, because the claw turns it about its long axis. Immutable.
 *
 * @param x the model x of the egg's base centre
 * @param z the model z of the egg's base centre
 * @param dirX the x part of the pickup direction, a unit vector from the egg to the claw
 * @param dirY the y part of the pickup direction
 * @param dirZ the z part of the pickup direction
 * @param shape the index of the egg model in {@link EggShapes}
 */
public record EggSpot(float x, float z, float dirX, float dirY, float dirZ, int shape) {
    /** The room for the rounding of three floats in the square of the direction's length. */
    private static final float UNIT_TOLERANCE = 0.001F;

    /**
     * The saved and synced form. A shape that no egg model has and a direction that is no unit
     * vector are errors.
     */
    public static final Codec<EggSpot> CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    Codec.FLOAT.fieldOf("x").forGetter(EggSpot::x),
                                    Codec.FLOAT.fieldOf("z").forGetter(EggSpot::z),
                                    Direction.CODEC.forGetter(EggSpot::direction),
                                    Codec.intRange(0, EggShapes.COUNT - 1)
                                            .fieldOf("shape")
                                            .forGetter(EggSpot::shape))
                            .apply(instance, EggSpot::fromSave));

    /**
     * Checks the direction and the shape.
     *
     * @throws IllegalArgumentException if the direction is no unit vector
     * @throws IndexOutOfBoundsException if no egg model has the index {@code shape}
     */
    public EggSpot {
        if (!isUnit(dirX, dirY, dirZ)) {
            throw new IllegalArgumentException(
                    "no unit vector: " + dirX + ", " + dirY + ", " + dirZ);
        }
        Objects.checkIndex(shape, EggShapes.COUNT);
    }

    /** Returns false also for a direction with a NaN. */
    private static boolean isUnit(float x, float y, float z) {
        return Math.abs(x * x + y * y + z * z - 1) < UNIT_TOLERANCE;
    }

    private Direction direction() {
        return new Direction(dirX, dirY, dirZ);
    }

    private static EggSpot fromSave(float x, float z, Direction direction, int shape) {
        return new EggSpot(x, z, direction.x, direction.y, direction.z, shape);
    }

    /** The three saved parts of the direction, checked before a spot is made of them. */
    private record Direction(float x, float y, float z) {
        private static final MapCodec<Direction> UNCHECKED =
                RecordCodecBuilder.mapCodec(instance ->
                        instance.group(
                                        Codec.FLOAT.fieldOf("dir_x").forGetter(Direction::x),
                                        Codec.FLOAT.fieldOf("dir_y").forGetter(Direction::y),
                                        Codec.FLOAT.fieldOf("dir_z").forGetter(Direction::z))
                                .apply(instance, Direction::new));

        private static final MapCodec<Direction> CODEC =
                UNCHECKED.flatXmap(Direction::checked, DataResult::success);

        private DataResult<Direction> checked() {
            return isUnit(x, y, z)
                    ? DataResult.success(this)
                    : DataResult.error(() -> "Not a unit vector: " + this);
        }
    }

    /**
     * Returns a spot with its pickup direction given by two angles.
     *
     * @param x the model x of the egg's base centre; the spot is not on the arm's axis
     * @param z the model z of the egg's base centre
     * @param pitchDegrees the angle above the level; 90 stands upright
     * @param yawOffsetDegrees the angle beside the level line from the spot to the arm's axis; a
     *     positive angle turns the egg toward the back of the machine (+z), a negative one toward
     *     the front
     * @param shape the index of the egg model in {@link EggShapes}
     */
    public static EggSpot of(
            float x, float z, float pitchDegrees, float yawOffsetDegrees, int shape) {
        float[] direction = new float[3];
        writeDirection(x, z, pitchDegrees, yawOffsetDegrees, direction);
        return new EggSpot(x, z, direction[0], direction[1], direction[2], shape);
    }

    /**
     * Writes the pickup direction that {@link #of} gives, with no new object.
     *
     * @param out3 gets the x, y and z part of the unit vector
     */
    static void writeDirection(
            float x, float z, float pitchDegrees, float yawOffsetDegrees, float[] out3) {
        double toAxisX = (double) ArmGeometry.AXIS_X - x;
        double toAxisZ = (double) ArmGeometry.AXIS_Z - z;
        double distance = Math.hypot(toAxisX, toAxisZ);
        double yaw = Math.toRadians(yawOffsetDegrees);
        double levelX = (toAxisX * Math.cos(yaw) + toAxisZ * Math.sin(yaw)) / distance;
        double levelZ = (toAxisZ * Math.cos(yaw) - toAxisX * Math.sin(yaw)) / distance;

        double pitch = Math.toRadians(pitchDegrees);
        double level = Math.cos(pitch);
        out3[0] = (float) (levelX * level);
        out3[1] = (float) Math.sin(pitch);
        out3[2] = (float) (levelZ * level);
    }
}
