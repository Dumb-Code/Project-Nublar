package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.DinoMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Trunk;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Curve;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Limits;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What the other animals see of an animal: its boxes, and where it goes ({@link Surroundings}). In
 * a crowd some twenty others ask for it in one tick. It is worked out again when the animal moved,
 * turned or changed its way, so each of them gets the answer of now. For the server thread only.
 */
final class Sight {
    private final Dinosaur animal;

    private @Nullable State state;
    private Seen seen = new Seen(List.of(), Onward.NOWHERE);

    Sight(Dinosaur animal) {
        this.animal = animal;
    }

    /**
     * What another animal sees.
     *
     * @param boxes the movement box, then the front and the rear box of the trunk
     * @param onward where the animal goes
     */
    record Seen(List<AABB> boxes, Onward onward) {}

    /** All on which the answer depends; a path can be cut short in place. */
    private record State(
            long time,
            AABB box,
            Vec3 feet,
            float yaw,
            Pose pose,
            double ownMove,
            Limits limits,
            @Nullable Path path,
            int next,
            int nodes,
            @Nullable Curve curve) {
        /** Whether nothing changed since then. The large parts change only as a whole. */
        boolean isSame(State then) {
            return this.time == then.time
                    && this.box == then.box
                    && this.feet == then.feet
                    && this.yaw == then.yaw
                    && this.ownMove == then.ownMove
                    && this.limits == then.limits
                    && this.path == then.path
                    && this.next == then.next
                    && this.nodes == then.nodes
                    && this.curve == then.curve
                    && this.pose.equals(then.pose);
        }
    }

    /** Returns what others see of the animal now. */
    Seen now() {
        DinoMoveControl control = this.animal.ownMoveControl();
        PathNavigation navigation = this.animal.ownNavigation();
        Path path = navigation.isDone() ? null : navigation.getPath();
        State now =
                new State(
                        this.animal.level().getGameTime(),
                        this.animal.getBoundingBox(),
                        this.animal.position(),
                        this.animal.getYRot(),
                        control.pose(),
                        control.ownMove(),
                        control.limits(),
                        path,
                        path == null ? 0 : path.getNextNodeIndex(),
                        path == null ? 0 : path.getNodeCount(),
                        this.animal.ownNavigation().keptCurve());
        if (this.state == null || !now.isSame(this.state)) {
            this.state = now;
            this.seen = new Seen(this.boxesAt(now.pose), this.onwardOf(now));
        }
        return this.seen;
    }

    private List<AABB> boxesAt(Pose pose) {
        double feet = this.animal.getY();
        return List.of(
                this.animal.getBoundingBox(),
                Trunk.boxAt(this.animal, true, pose.x(), feet, pose.z(), pose.yaw()),
                Trunk.boxAt(this.animal, false, pose.x(), feet, pose.z(), pose.yaw()));
    }

    /** A push is no walk: a dinosaur goes on only as it walks itself. */
    private Onward onwardOf(State now) {
        double pace = paceOf(now);
        if (pace > 0 && now.path != null) {
            return Onward.along(now.path, this.animal, pace);
        }
        Vec3 heading = Vec3.directionFromRotation(0, now.yaw);
        return Onward.straight(heading.x * pace, heading.z * pace);
    }

    /** One that sets off counts with the pace that it takes, or those behind it turned aside. */
    private static double paceOf(State now) {
        Curve curve = now.curve;
        boolean isSpeedingUp =
                curve != null
                        && curve.wantedSpeed() > now.ownMove
                        && CurveStep.along(curve, now.pose, now.limits).speed() > now.ownMove;
        return isSpeedingUp ? curve.wantedSpeed() : now.ownMove;
    }
}
