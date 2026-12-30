package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.function.Consumer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import org.jspecify.annotations.Nullable;

/**
 * The body yaw of a dinosaur is its yaw, on both sides and in the same tick (F2.2, rule 6). The yaw
 * turns only by the animal's own walk, so a standing animal keeps the way it faces. Vanilla's
 * control turns a standing body after its head. Here only the head turns, at most {@link
 * Mob#getMaxHeadYRot} away from the body.
 *
 * <p>A client gets the yaw of an animal together with its place, and vanilla moves both over some
 * ticks. The two yaws between which a frame is drawn are those of the same two ticks as its two
 * places ({@link #follow}). A move gives a client the yaw in steps of 1.4 degrees, and some time
 * after it the server sends the exact one: an animal that stands then keeps its drawn yaw until its
 * next move.
 */
public class DinoBodyRotationControl extends BodyRotationControl {
    /** The step in which a move sends a yaw ({@link Mth#packDegrees}), in degrees. */
    public static final float YAW_STEP = 360 / 256.0F;

    /** The step in which a move sends a place, in blocks: a correction of it is no move. */
    private static final double PLACE_STEP = 1.0 / 4096;

    private static @Nullable Consumer<Dinosaur> clientTickObserver;

    private final Dinosaur dinosaur;

    /** Controls the body and head of one dinosaur on its game thread. */
    public DinoBodyRotationControl(Dinosaur dinosaur) {
        super(dinosaur);
        this.dinosaur = dinosaur;
    }

    /** Returns whether an animal is down: it sits down, lies or gets up. Both sides. */
    public static boolean isDown(Dinosaur dinosaur) {
        return dinosaur.isSitting() || dinosaur.isResting() || dinosaur.isRising();
    }

    @Override
    public void clientTick() {
        follow(this.dinosaur);
        if (clientTickObserver != null && this.dinosaur.level().isClientSide()) {
            clientTickObserver.accept(this.dinosaur);
        }
    }

    /**
     * Sets the body yaw of this tick and of the last one to the yaw of the animal, and holds the
     * head to it. The renderer calls it before each frame too: a teleport over more than 64 blocks
     * sets the yaw between two ticks, and vanilla leaves the body yaw as it was.
     *
     * <p>On a client the correction of a rounded yaw turns no standing body. It comes with the next
     * steps, along a curve as wide as the body, so a push does not turn it at once. A passenger has
     * the yaw of its seat.
     *
     * @param animal the animal, on its game thread
     */
    public static void follow(Dinosaur animal) {
        float before = animal.yRotO;
        float now = animal.getYRot();
        if (animal.level().isClientSide() && !animal.isPassenger()) {
            before = isRounded(animal.yBodyRotO, before) ? animal.yBodyRotO : before;
            now =
                    isRounded(before, now)
                            ? Mth.approachDegrees(before, now, mostCorrection(animal))
                            : now;
        }
        turnBody(animal, before, now);
    }

    private static boolean isRounded(float drawn, float yaw) {
        return Mth.degreesDifferenceAbs(drawn, yaw) <= YAW_STEP;
    }

    /** The most by which the way of this tick lets the drawn body take up its yaw, in degrees. */
    private static float mostCorrection(Dinosaur animal) {
        double way = Math.hypot(animal.getX() - animal.xo, animal.getZ() - animal.zo);
        return way <= PLACE_STEP ? 0 : (float) Math.toDegrees(way / animal.getBbWidth());
    }

    /**
     * Sets the two yaws between which a client draws the body, and holds the head to them.
     *
     * @param animal the animal, on its game thread
     * @param before the body yaw of the last tick, in degrees
     * @param now the body yaw of this tick, in degrees
     */
    public static void turnBody(Dinosaur animal, float before, float now) {
        int mostHead = animal.getMaxHeadYRot();
        animal.yBodyRotO = before;
        animal.yBodyRot = now;
        animal.yHeadRotO = Mth.rotateIfNecessary(animal.yHeadRotO, animal.yBodyRotO, mostHead);
        animal.yHeadRot = Mth.rotateIfNecessary(animal.yHeadRot, animal.yBodyRot, mostHead);
    }

    /**
     * Shows a client GameTest each tick of each animal. Set and clear the observer on the client
     * thread. Pass {@code null} when the test ends.
     */
    public static void observeClientTicks(@Nullable Consumer<Dinosaur> observer) {
        clientTickObserver = observer;
    }
}
