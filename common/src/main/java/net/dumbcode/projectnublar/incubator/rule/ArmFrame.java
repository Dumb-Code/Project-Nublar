package net.dumbcode.projectnublar.incubator.rule;

/**
 * The pose of the arm in one frame: the hand and the three angles that hold it there. Mutable and
 * reused, so a frame makes no object. Each user keeps its own instance on one thread.
 */
public final class ArmFrame {
    /** The model x of the wrist. */
    public float x;

    /** The model y of the wrist. */
    public float y;

    /** The model z of the wrist. */
    public float z;

    /** The x part of the direction in which the hand points, a unit vector. */
    public float dirX;

    /** The y part of the direction in which the hand points. */
    public float dirY;

    /** The z part of the direction in which the hand points. */
    public float dirZ;

    /** The turn of the claw about its long axis in degrees; at 0 the fingers are level. */
    public float roll;

    /** The opening of each finger in degrees; at 0 it is straight, and below 0 it leans in. */
    public float claw;

    /** The turn of the arm about its upright axis in degrees: 0 at rest, 90 toward the nest. */
    public float yaw;

    /** The angle of the upper arm above the level in degrees: 90 at rest. */
    public float upper;

    /** The angle of the forearm above the level in degrees: 0 at rest. */
    public float fore;

    /** Takes over the hand. The three angles stay as they are until the next solve. */
    void set(HandPose hand) {
        x = hand.x();
        y = hand.y();
        z = hand.z();
        dirX = hand.dirX();
        dirY = hand.dirY();
        dirZ = hand.dirZ();
        roll = hand.roll();
        claw = hand.claw();
    }

    /** Returns the hand of this frame as a value that can be kept. */
    public HandPose toHandPose() {
        return new HandPose(x, y, z, dirX, dirY, dirZ, roll, claw);
    }
}
