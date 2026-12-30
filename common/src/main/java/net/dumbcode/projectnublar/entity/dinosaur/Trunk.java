package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine.TrunkBox;
import net.minecraft.world.phys.AABB;

/**
 * Where the trunk of an animal is in the world: the two square boxes of its species' {@link
 * BodySpine}, at its size. A square stays in line with the blocks when the body turns, only its
 * middle moves.
 */
public final class Trunk {
    private Trunk() {
        throw new AssertionError("No Trunk instances");
    }

    /**
     * Returns one box of the trunk of an animal that stands at a place.
     *
     * @param isFront true for the front box, false for the rear one
     * @param feet the height of its feet
     * @param yaw the way that it faces, in radians: 0 looks to higher z
     */
    public static AABB boxAt(
            Dinosaur animal, boolean isFront, double x, double feet, double z, double yaw) {
        BodySpine spine = animal.bodySpine();
        TrunkBox box = isFront ? spine.front() : spine.rear();
        return boxAt(box, sizeRatio(animal), x, feet, z, yaw);
    }

    /**
     * Returns a box of a trunk at a place.
     *
     * @param box the box of an adult of the species
     * @param sizeRatio the size of the animal against that adult
     * @param feet the height of the feet
     * @param yaw the way that the body faces, in radians: 0 looks to higher z
     */
    public static AABB boxAt(
            TrunkBox box, double sizeRatio, double x, double feet, double z, double yaw) {
        double ahead = box.ahead() * sizeRatio;
        double middleX = x - Math.sin(yaw) * ahead;
        double middleZ = z + Math.cos(yaw) * ahead;
        double half = box.side() * sizeRatio / 2;
        return new AABB(
                middleX - half,
                feet + box.bottom() * sizeRatio,
                middleZ - half,
                middleX + half,
                feet + box.top() * sizeRatio,
                middleZ + half);
    }

    /** Returns how long the trunk of an animal is, from its chest to its hip, in blocks. */
    public static double length(Dinosaur animal) {
        BodySpine spine = animal.bodySpine();
        return (spine.chestReach() + spine.hipReach()) * sizeRatio(animal);
    }

    /** Returns how far the trunk of an animal reaches from the middle of its feet, in blocks. */
    public static double reach(Dinosaur animal) {
        return reach(animal.bodySpine(), sizeRatio(animal));
    }

    /** Returns how far a trunk reaches from the middle of the feet along an axis, in blocks. */
    public static double reach(BodySpine spine, double sizeRatio) {
        return Math.max(reach(spine.front()), reach(spine.rear())) * sizeRatio;
    }

    private static double reach(TrunkBox box) {
        return Math.abs(box.ahead()) + box.side() / 2;
    }

    /** Returns how far the tip of the nose lies ahead of the middle of an animal, in blocks. */
    public static double noseReach(Dinosaur animal) {
        return animal.bodySpine().noseReach() * sizeRatio(animal);
    }

    /** Returns the height of the nose of an animal over its feet, in blocks. */
    public static double noseHeight(Dinosaur animal) {
        TrunkBox front = animal.bodySpine().front();
        return (front.bottom() + front.top()) / 2 * sizeRatio(animal);
    }

    /** An animal with no size yet has the boxes of an adult. */
    private static double sizeRatio(Dinosaur animal) {
        double ratio = BodyMass.sizeRatio(animal);
        return Double.isNaN(ratio) ? 1 : ratio;
    }
}
