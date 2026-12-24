package net.dumbcode.projectnublar.client.renderer.detail;

/**
 * How far away an animal looks to the player. Through a spyglass a far animal looks near, so it
 * moves as smoothly as a near one. Only for drawing: the server has no field of view.
 */
public final class SeenDistance {
    /** At this field of view or a wider one, the seen distance is the real one, in degrees. */
    private static final double NORMAL_FOV_DEGREES = 70;

    private SeenDistance() {
        throw new AssertionError();
    }

    /**
     * Returns the seen distance: the real distance, made shorter by a narrow field of view. It is
     * never more than the real distance.
     *
     * @param realDistance the distance between the camera and the animal, in blocks
     * @param fovDegrees the camera's field of view, with the zoom of a spyglass
     * @return the seen distance in blocks
     */
    public static double seen(double realDistance, float fovDegrees) {
        return realDistance * Math.min(1, fovDegrees / NORMAL_FOV_DEGREES);
    }
}
