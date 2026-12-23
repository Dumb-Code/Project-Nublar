package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The flight of a two-block jump (F2.1, D754). It takes the body from box to box of a plan that was
 * tested before the launch, one box per tick, so vanilla's gravity and the speed of the run do not
 * count. One object is one jump.
 *
 * <p>The flight ends on the ground of the landing. It also ends when the body comes into water, or
 * is not where the plan has it: something hit it or was in its way. Then vanilla's physics finish
 * the fall.
 */
public final class JumpFlight implements BodyMove {
    /** So far from its box of the plan the body is off its way, in blocks. */
    private static final double OFF_PLAN_BLOCKS = 0.01;

    /** The height of the slice of the body that touches water first, in blocks. */
    private static final double FEET_SLICE = 0.1;

    private final List<Vec3> places;
    private int tick;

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
            animal.setDeltaMovement(0, ReverseMove.nextFallSpeed(animal, 0), 0);
            return false;
        }
        AABB box = animal.getBoundingBox();
        return !(this.isFalling()
                && animal.level().containsAnyLiquid(box.setMaxY(box.minY + FEET_SLICE)));
    }

    /** Whether the body is where the plan has it after the last step. */
    boolean isOnPlan(Vec3 place) {
        return place.closerThan(this.places.get(this.tick), OFF_PLAN_BLOCKS);
    }

    private boolean isFalling() {
        return this.places.get(this.tick).y < this.places.get(this.tick - 1).y;
    }
}
