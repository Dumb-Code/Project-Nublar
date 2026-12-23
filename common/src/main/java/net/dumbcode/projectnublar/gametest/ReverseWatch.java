package net.dumbcode.projectnublar.gametest;

import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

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
    double longestStep;

    ReverseWatch(Dinosaur animal) {
        this.animal = animal;
        this.last = animal.position();
        this.start = this.last;
        this.end = this.last;
    }

    void tick() {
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
