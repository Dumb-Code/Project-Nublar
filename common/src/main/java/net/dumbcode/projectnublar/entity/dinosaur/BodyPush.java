package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.api.dinosaur.MassRules;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.PassingMates;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * The push between a dinosaur and another living body that touch (F2.1): vanilla's push, shared by
 * weight. It runs on both sides, because a client moves its own player. Game-thread only.
 */
public final class BodyPush {
    /** Vanilla's push of one contact, in blocks per tick, for bodies 1 block or more apart. */
    private static final double PUSH_SPEED = 0.05F;

    /** Vanilla pushes no two bodies whose middles are nearer than this, in blocks. */
    private static final double MIN_DISTANCE = 0.01F;

    private BodyPush() {
        throw new AssertionError("No BodyPush instances");
    }

    /**
     * Pushes two bodies away from each other, as vanilla's {@code Entity.push(Entity)} does, but
     * each by its push share ({@link MassRules#pushShare}): the light body of a pair moves as in
     * vanilla, and a body ten times heavier than the other does not move. Does nothing for two
     * passengers of one vehicle, for a body with no physics and for two herd mates of which one
     * walks through the other ({@link PassingMates#walkThroughEachOther}). A body that carries a
     * passenger or is not pushable keeps its speed.
     *
     * @param animal the dinosaur
     * @param other the living body that it touches, a dinosaur or not
     */
    public static void pushApart(Dinosaur animal, LivingEntity other) {
        if (animal.isPassengerOfSameVehicle(other)
                || animal.noPhysics
                || other.noPhysics
                || PassingMates.walkThroughEachOther(animal, other)) {
            return;
        }
        double x = other.getX() - animal.getX();
        double z = other.getZ() - animal.getZ();
        double distance = Mth.absMax(x, z);
        if (distance < MIN_DISTANCE) {
            return;
        }

        // Vanilla's strength: it divides by the root of the distance, and once more above 1 block.
        double root = Math.sqrt(distance);
        double strength = PUSH_SPEED * Math.min(1.0, 1.0 / root) / root;
        double animalKg = BodyMass.currentKg(animal);
        double otherKg = massKg(other);
        push(animal, -x * strength, -z * strength, MassRules.pushShare(animalKg, otherKg));
        push(other, x * strength, z * strength, MassRules.pushShare(otherKg, animalKg));
    }

    private static double massKg(LivingEntity body) {
        return body instanceof Dinosaur dinosaur
                ? BodyMass.currentKg(dinosaur)
                : MassRules.boxKg(body.getBbWidth(), body.getBbHeight());
    }

    private static void push(LivingEntity body, double x, double z, double share) {
        // Entity.push asks for a sync even for a push of 0, so a body with no share gets no call.
        if (share > 0.0 && !body.isVehicle() && body.isPushable()) {
            body.push(x * share, 0.0, z * share);
        }
    }
}
