package net.dumbcode.projectnublar.incubator.rule;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Where the claw of the Incubator's arm is, and how it is turned. Immutable.
 *
 * @param x the model x of the wrist
 * @param y the model y of the wrist
 * @param z the model z of the wrist
 * @param dirX the x part of the direction in which the hand points, a unit vector
 * @param dirY the y part of that direction
 * @param dirZ the z part of that direction
 * @param roll the turn of the claw about its long axis in degrees; at 0 the fingers are level
 * @param claw the opening of each finger in degrees; at 0 the fingers are straight, and below 0
 *     they lean in
 */
public record HandPose(
        float x, float y, float z, float dirX, float dirY, float dirZ, float roll, float claw) {
    /** The hand of the arm at rest beside the lid. It points to the front of the machine. */
    public static final HandPose REST = new HandPose(-1.5F, 31.5F, -12.012_5F, 0, 0, -1, 0, 0);

    private static final float UNIT_TOLERANCE = 0.001F;

    private static final Codec<HandPose> UNCHECKED =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    Codec.FLOAT.fieldOf("x").forGetter(HandPose::x),
                                    Codec.FLOAT.fieldOf("y").forGetter(HandPose::y),
                                    Codec.FLOAT.fieldOf("z").forGetter(HandPose::z),
                                    Codec.FLOAT.fieldOf("dir_x").forGetter(HandPose::dirX),
                                    Codec.FLOAT.fieldOf("dir_y").forGetter(HandPose::dirY),
                                    Codec.FLOAT.fieldOf("dir_z").forGetter(HandPose::dirZ),
                                    Codec.FLOAT.fieldOf("roll").forGetter(HandPose::roll),
                                    Codec.FLOAT.fieldOf("claw").forGetter(HandPose::claw))
                            .apply(instance, HandPose::new));

    /** The saved and synced form. A direction that is no unit vector is an error. */
    public static final Codec<HandPose> CODEC = UNCHECKED.validate(HandPose::checked);

    private static DataResult<HandPose> checked(HandPose pose) {
        float square = pose.dirX * pose.dirX + pose.dirY * pose.dirY + pose.dirZ * pose.dirZ;
        boolean finite = Float.isFinite(pose.x + pose.y + pose.z + pose.roll + pose.claw);
        return finite && Math.abs(square - 1) < UNIT_TOLERANCE
                ? DataResult.success(pose)
                : DataResult.error(() -> "Not a pose of the hand: " + pose);
    }
}
