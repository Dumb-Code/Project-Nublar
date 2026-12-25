package net.dumbcode.projectnublar.entity.dinosaur;

/**
 * Whether an animal turns where it stands now, and to which side. While it does, its legs step: the
 * server sets it from the turn of the body, and the client plays the steps ({@code DinoAnimator}).
 */
public enum TurnIntent {
    /** It does not turn, or it walks and its gait moves the legs. */
    NONE,
    /** To its own left. */
    LEFT,
    /** To its own right. */
    RIGHT;

    /** Returns the side of a turn. A yaw grows to the right of the animal. */
    static TurnIntent ofYawChange(float degrees) {
        if (degrees == 0F) {
            return NONE;
        }
        return degrees < 0F ? LEFT : RIGHT;
    }

    /** Returns the intent that the two synced flags hold. */
    static TurnIntent ofFlags(boolean isLeft, boolean isRight) {
        if (isLeft) {
            return LEFT;
        }
        return isRight ? RIGHT : NONE;
    }
}
