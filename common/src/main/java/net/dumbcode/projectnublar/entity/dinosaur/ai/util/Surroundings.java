package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.api.ParkVehicle;
import net.dumbcode.projectnublar.entity.api.VehiclePart;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WalkCount;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.Obstacle.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.Sight.Seen;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What is round an animal besides the blocks, as it is in this tick (F2.2, rule 8). {@link
 * SweptBody} asks for it at each step.
 *
 * <ul>
 *   <li><b>Another dinosaur or a player.</b> Vanilla lets bodies walk into each other and pushes
 *       them apart. That stays for a light touch and for all other animals ({@code BodyPush}), but
 *       round these two a dinosaur walks. One that moves counts where it will be when the animal
 *       comes there. So two that come head on both stop in time, and the animals of a herd walk
 *       side by side with no stop.
 *   <li><b>What the game stops the animal at:</b> a part of a vehicle, or a boat. It is ground too.
 *   <li><b>A vehicle that gives way</b> ({@link ParkVehicle#givesWayTo}) is in the way as long as
 *       the path leads round it, also for a grown Brachiosaurus, which the game does not stop
 *       there. On a path that shoves it, or on a walk with no path, the animal walks against it.
 * </ul>
 *
 * <p>Forward the prey of a hunter is in no way of his, and neither is who sits on something or any
 * other animal of the game. Backward each of them is: nothing pushes the body back there. A swimmer
 * goes round nobody: who waits before the only ledge, or lies on it, would keep it in the water.
 * The push moves him on.
 *
 * <p>Cost: one entity search in a tick for the first steps, and mostly one more for a look ahead.
 * Nothing stays for the next tick. One per animal, for the server thread only.
 */
final class Surroundings {
    /**
     * Each search looks so much farther than asked, in blocks: a walking body comes about so far in
     * those ticks, and most tests of the same tick find their space in it (a guess).
     */
    private static final double AROUND_BLOCKS = 8;

    /** A slower body stands, in blocks per tick. */
    private static final double WALKS_FROM = 0.01;

    /** An animal so little below a top stands on it, in blocks. */
    private static final double ON_TOP = 1.0E-5;

    private final Dinosaur animal;

    /** What the last search found, its space and its game time. */
    private List<Obstacle> found = List.of();

    /** The same without the animals against which it walks on; null when nobody asked yet. */
    private @Nullable List<Obstacle> foundOnTheWay;

    private @Nullable AABB searched;
    private long time;

    Surroundings(Dinosaur animal) {
        this.animal = animal;
    }

    /** Returns what is in a space now, and maybe more round it. */
    List<Obstacle> in(AABB space) {
        long now = this.animal.level().getGameTime();
        boolean isOfNow = this.searched != null && now == this.time;
        if (!isOfNow || !contains(this.searched, space)) {
            AABB asked = isOfNow ? this.searched.minmax(space) : space;
            this.searched = asked.inflate(AROUND_BLOCKS);
            this.time = now;
            this.found = this.search(this.searched);
            this.foundOnTheWay = null;
        }
        return this.found;
    }

    /**
     * Returns what is in a space now, without the animals against which this one walks on ({@link
     * Meetings#pressesPast}). In a crowd the tests of one tick ask this some thousand times.
     */
    List<Obstacle> onTheWay(AABB space) {
        List<Obstacle> all = this.in(space);
        Meetings meetings = this.animal.ownNavigation().meetings();
        if (!meetings.isPressing()) {
            return all;
        }
        if (this.foundOnTheWay == null) {
            this.foundOnTheWay = withoutPressedPast(all, meetings);
        }
        return this.foundOnTheWay;
    }

    private static List<Obstacle> withoutPressedPast(List<Obstacle> all, Meetings meetings) {
        List<Obstacle> others = new ArrayList<>(all.size());
        for (Obstacle one : all) {
            if (!meetings.pressesPast(one.entity())) {
                others.add(one);
            }
        }
        return others;
    }

    /** Lets the next test search again, also in this tick. */
    void forget() {
        this.searched = null;
    }

    private static boolean contains(AABB outer, AABB inner) {
        return outer.minmax(inner).equals(outer);
    }

    private List<Obstacle> search(AABB space) {
        WalkCount.addEntitySearch();
        List<Obstacle> all = new ArrayList<>();
        // The same for each of them, and not needed with none.
        List<AABB> ownBoxes = List.of();
        for (Entity other : this.animal.level().getEntities(this.animal, space)) {
            Kind kind = this.kindOf(other);
            if (kind != null) {
                ownBoxes = ownBoxes.isEmpty() ? seenOf(this.animal).boxes() : ownBoxes;
                Seen seen = seenOf(other);
                Onward onward = kind == Kind.SOLID ? Onward.NOWHERE : seen.onward();
                double depth = Double.NEGATIVE_INFINITY;
                for (AABB own : ownBoxes) {
                    for (AABB part : seen.boxes()) {
                        depth = Math.max(depth, Obstacle.depth(own, part));
                    }
                }
                all.add(new Obstacle(other, seen.boxes(), kind, onward, depth));
            }
        }
        return all;
    }

    /** Returns what another thing is for the animal, or null when it is in no way. */
    private @Nullable Kind kindOf(Entity other) {
        boolean isSolid = this.animal.canCollideWith(other);
        if (other instanceof VehiclePart part
                && !this.isInWay(part, other.getBoundingBox(), isSolid)) {
            return null;
        }
        if (isSolid) {
            return Kind.SOLID;
        }
        if (other instanceof VehiclePart || this.goesRound(other)) {
            return Kind.ROUND;
        }
        return other instanceof LivingEntity && other.isPushable() ? Kind.PUSHED : null;
    }

    /** The top of each vehicle stays ground, also of one that the animal would push away. */
    private boolean isInWay(VehiclePart part, AABB box, boolean isSolid) {
        ParkVehicle vehicle = part.vehicle();
        boolean goesRound = this.animal.goesRoundVehicles();
        return isSolid
                ? goesRound
                        || this.animal.getY() >= box.maxY - ON_TOP
                        || !vehicle.givesWayTo(this.animal)
                : goesRound && vehicle != null && !vehicle.takesStepOf(this.animal);
    }

    private boolean goesRound(Entity other) {
        return !this.animal.ownMoveControl().isSwimming()
                && (other instanceof Dinosaur || other instanceof Player)
                && other.isPushable()
                && !other.isPassenger()
                && other != this.animal.getTarget();
    }

    /** Returns the boxes of a body, and where it goes. */
    private static Seen seenOf(Entity body) {
        if (body instanceof Dinosaur dinosaur) {
            return dinosaur.ownNavigation().meetings().sight().now();
        }
        Vec3 speed = body instanceof Player ? body.getKnownSpeed() : Vec3.ZERO;
        return new Seen(List.of(body.getBoundingBox()), Onward.straight(speed.x, speed.z));
    }

    /**
     * Returns about how many ticks after now the animal comes to a pose: at the speed that it has
     * there, and later when it speeds up to that first, or at its mean speed while it brakes.
     */
    double ticksTo(Pose pose) {
        double x = pose.x() - this.animal.getX();
        double z = pose.z() - this.animal.getZ();
        double now = Math.abs(this.animal.ownMoveControl().ownMove());
        double then = Math.abs(pose.speed());
        double pace = Math.max(Math.max(then, (now + then) / 2), WALKS_FROM);
        double missing = Math.max(0, then - now);
        double speedUp = this.animal.ownMoveControl().limits().speedUp();
        return Mth.length(x, z) / pace + missing * missing / (2 * speedUp * pace);
    }
}
