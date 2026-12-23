package net.dumbcode.projectnublar.entity.dinosaur;

import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The room that the body of a dinosaur needs to stand. A model can be higher than its hitbox (the
 * Gallimimus has a hitbox of 2.6 blocks and a head at 3.3), so a place that holds the hitbox can
 * still have a roof inside the head. Growth asks this class, and so does each rule that puts an
 * animal in a place. The hitbox itself does not change.
 */
public final class BodyRoom {
    /**
     * How far a body may touch a block, in blocks, as in vanilla's {@code Player}: a place that
     * vanilla's search finds has a side of the body exactly on a side of a block, and the rounding
     * can put it a hair inside.
     */
    private static final double TOUCH = 1.0E-7;

    private BodyRoom() {
        throw new AssertionError("No BodyRoom instances");
    }

    /**
     * Returns the box of the standing body at a size ratio: the width of the hitbox, and the larger
     * of the hitbox height and the top of the drawn model.
     *
     * @param animal the animal; its species and its size mode give the adult body
     * @param sizeRatio the size ratio, such as {@link BodyMass#sizeRatio}; 1 for an adult of the
     *     species' base height
     * @return the box
     */
    public static EntityDimensions standingBox(Dinosaur animal, double sizeRatio) {
        EntityDimensions hitbox = animal.adultBox();
        double modelTop = (double) animal.standingTop() * animal.adultScaleOffset();
        return EntityDimensions.scalable(
                (float) (hitbox.width() * sizeRatio),
                (float) (Math.max(hitbox.height(), modelTop) * sizeRatio));
    }

    /**
     * Returns whether the standing body fits at a place: no block, no solid entity and no world
     * border in its box ({@link #standingBox}). False for a size ratio that is not a number.
     *
     * @param animal the animal; its own body is not in the way
     * @param sizeRatio the size ratio of the body to test
     * @param feet the place of the feet, the middle of the bottom of the box
     * @return whether the body fits
     */
    public static boolean hasRoom(Dinosaur animal, double sizeRatio, Vec3 feet) {
        if (Double.isNaN(sizeRatio)) {
            return false;
        }
        AABB body = standingBox(animal, sizeRatio).makeBoundingBox(feet).deflate(TOUCH);
        return animal.level().noCollision(animal, body);
    }
}
