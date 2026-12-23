package net.dumbcode.projectnublar.gametest;

import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/** What an animal did in its last reverse. */
final class ReverseWatch {
    /** Two herd mates that stand still may touch by this much, in blocks. */
    private static final double TOUCH_BLOCKS = 0.1;

    final Dinosaur animal;
    private Vec3 last;
    Vec3 start;
    Vec3 end;
    boolean isOn;
    int starts;
    int ends;
    int ticks;
    long endTime;

    /** The walk to the food or the water, as it was while the animal ate or drank. */
    private @Nullable WalkTarget mealWalk;

    double longestStep;

    ReverseWatch(Dinosaur animal) {
        this.animal = animal;
        this.last = animal.position();
        this.start = this.last;
        this.end = this.last;
    }

    void tick() {
        if (this.animal.isEating() || this.animal.isDrinking()) {
            this.mealWalk = this.walk();
        }
        boolean wasOn = this.isOn;
        this.isOn = this.animal.getEntityData().get(Dinosaur.REVERSING);
        Vec3 now = this.animal.position();
        if (this.isOn && !wasOn) {
            this.starts++;
            this.start = this.last;
            this.ticks = 0;
        }
        if (this.isOn || wasOn) {
            double step = now.subtract(this.last).horizontalDistance();
            this.longestStep = Math.max(this.longestStep, step);
            this.ticks += step > 0 ? 1 : 0;
            this.end = now;
        }
        if (wasOn && !this.isOn) {
            this.ends++;
            this.endTime = this.animal.level().getGameTime();
        }
        this.last = now;
    }

    private @Nullable WalkTarget walk() {
        return BrainUtil.getMemory(this.animal, MemoryModuleType.WALK_TARGET);
    }

    /** The walk to the food or the water ended with the meal, so the animal does not go back. */
    void assertMealWalkIsOver(GameTestHelper helper) {
        helper.assertTrue(this.mealWalk != null, "it had no walk target at its meal");
        WalkTarget walk = this.walk();
        helper.assertFalse(
                walk != null && isSameWalk(walk, this.mealWalk),
                "it still has the walk to its meal");
    }

    /**
     * The brain makes the walk to a meal anew in each tick, so the place counts and not the object.
     * A stroll to the same block is another walk: it ends on the block, and not beside it.
     */
    private static boolean isSameWalk(WalkTarget one, WalkTarget other) {
        return one.getCloseEnoughDist() == other.getCloseEnoughDist()
                && one.getTarget()
                        .currentBlockPosition()
                        .equals(other.getTarget().currentBlockPosition());
    }

    double backed() {
        return this.end.subtract(this.start).horizontalDistance();
    }

    void assertBacksIntoNobody(GameTestHelper helper, List<Dinosaur> herd) {
        if (!this.isOn) {
            return;
        }
        AABB box = this.animal.getBoundingBox().deflate(TOUCH_BLOCKS, 0, TOUCH_BLOCKS);
        for (Dinosaur other : herd) {
            helper.assertFalse(
                    other != this.animal && box.intersects(other.getBoundingBox()),
                    "it backs into a herd mate");
        }
    }
}
