package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.BodyMove;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The flight of a jump ({@link JumpRules}, D754). It takes the body from box to box of a plan that
 * was tested before the launch, one box per tick, so vanilla's gravity and the speed of the run do
 * not count. One object is one jump.
 *
 * <p>The flight ends on the ground of the landing. It also ends when the body comes into water, on
 * its way up too, or is not where the plan has it: something hit it or was in its way. Then
 * vanilla's physics finish the fall.
 */
public final class JumpFlight implements BodyMove {
    /** So far from its box of the plan the body is off its way, in blocks. */
    private static final double OFF_PLAN_BLOCKS = 0.01;

    /** What vanilla leaves of a fall speed in each tick. */
    private static final double FALL_KEPT = 0.98;

    /** Water that is only beside the body does not touch it. In blocks. */
    private static final double TOUCH = 1.0E-5;

    private final List<Vec3> places;
    private int tick;

    /** Whether the body was in water at the launch, or after the last step. */
    private boolean isInWater;

    /**
     * Makes the flight along a plan.
     *
     * @param plan the box of the body at the launch and after each tick, at least one
     */
    public JumpFlight(List<AABB> plan) {
        if (plan.isEmpty()) {
            throw new IllegalArgumentException("a jump with no plan");
        }
        this.places = plan.stream().map(AABB::getBottomCenter).toList();
    }

    /** The step to the next box; none after the last one. The body turns the way that it flies. */
    @Override
    public @Nullable Vec3 motion(Dinosaur animal) {
        if (this.tick == 0) {
            this.isInWater = touchesWater(animal);
        }
        Vec3 step = this.nextStep();
        if (step != null) {
            Vec3 way = this.places.getLast().subtract(this.places.getFirst());
            animal.setYRot((float) Math.toDegrees(Mth.atan2(way.z, way.x)) - 90);
        }
        return step;
    }

    @Nullable
    Vec3 nextStep() {
        if (this.tick + 1 >= this.places.size()) {
            return null;
        }
        this.tick++;
        return this.places.get(this.tick).subtract(this.places.get(this.tick - 1));
    }

    @Override
    public boolean afterMove(Dinosaur animal) {
        if (!this.isOnPlan(animal.position())) {
            return false;
        }
        if (this.tick + 1 == this.places.size()) {
            // It keeps no speed that takes it off a narrow ledge. With no pull down it loses the
            // ground for a tick, and in that tick it plans no path.
            animal.setDeltaMovement(0, nextFallSpeed(animal, 0), 0);
            return false;
        }
        // A body that starts with a foot in shallow water rises out of it.
        boolean risesOutOfWater = this.isInWater && !this.isFalling();
        this.isInWater = touchesWater(animal);
        return !this.isInWater || risesOutOfWater;
    }

    /** Returns the fall speed one tick later, as vanilla's gravity has it. */
    static double nextFallSpeed(Dinosaur animal, double fallSpeed) {
        return (fallSpeed - animal.getGravity()) * FALL_KEPT;
    }

    private static boolean touchesWater(Dinosaur animal) {
        return animal.level().containsAnyLiquid(animal.getBoundingBox().deflate(TOUCH));
    }

    /** Whether the body is where the plan has it after the last step. */
    boolean isOnPlan(Vec3 place) {
        return place.closerThan(this.places.get(this.tick), OFF_PLAN_BLOCKS);
    }

    private boolean isFalling() {
        return this.places.get(this.tick).y < this.places.get(this.tick - 1).y;
    }
}
