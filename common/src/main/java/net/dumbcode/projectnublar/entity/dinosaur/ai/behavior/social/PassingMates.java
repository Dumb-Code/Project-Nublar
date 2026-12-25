package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LevelBodies.Body;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * What a member of a herd does to the mates through which it walks. On a path that its herd layer
 * asked for it passes through them ({@link HerdMoveControl#ghosting}).
 *
 * <p>It does not stop in one when it can help it. Such a walk is over 2 blocks before its goal.
 * With a mate at that place it goes on to the end of its path, if there is more room there. Before,
 * the two stood in each other, with other mates round them for seconds. A mate that stands on the
 * goal or near it leaves no better place, and the walk is over 2 blocks before it as ever.
 *
 * <p>And it pushes none, and none pushes it. Before, a mate that only stood slid along in front of
 * the walker, half inside it, or into the next mate, and stood there long after the walker had
 * passed.
 *
 * <p>Not in water: a swimmer has no guard, and only the push keeps it out of its mates.
 *
 * <p>Cost: one look at the bodies near by in a tick in which a walk could end. Nothing for an
 * animal on no such path. Server thread only.
 */
public final class PassingMates {
    /** No two trunks touch whose middles are farther apart than this, in blocks. */
    private static final double LOOK_BLOCKS = 12;

    /** A walk ends up to so many blocks before the last place of its path. */
    private static final double SHORT_OF_END = 1;

    private PassingMates() {
        throw new AssertionError("no instances");
    }

    /** Whether an animal walks on a herd path on land now, and so through its mates. */
    private static boolean isPassing(Dinosaur animal) {
        return animal.getMoveControl() instanceof HerdMoveControl control
                && control.ghosting()
                && !swims(animal);
    }

    private static boolean swims(Dinosaur animal) {
        return animal.waterMode() == WaterMotion.Mode.SWIM;
    }

    /**
     * Whether an animal on its herd path stands too near to a mate where it is now, and has more
     * room at the end of its path. Then it does not stop yet.
     */
    public static boolean shouldGoOn(Dinosaur animal) {
        DinoGroup herd = isPassing(animal) ? GroupManager.groupOf(animal) : null;
        Path path = animal.getNavigation().getPath();
        if (herd == null || path == null || !(animal.level() instanceof ServerLevel level)) {
            return false;
        }
        Vec3 end = path.getEntityPosAtNode(animal, path.getNodeCount() - 1);
        Body self = LevelBodies.bodyOf(animal, herd);
        List<Body> mates = new ArrayList<>();
        LevelBodies.of(level)
                .forEachNear(
                        self.x(),
                        self.z(),
                        LOOK_BLOCKS,
                        mate -> {
                            if (mate.herd() == herd && mate.entityId() != self.entityId()) {
                                mates.add(mate);
                            }
                        });
        return hasMoreRoomAt(self, mates, end.x, end.z);
    }

    /**
     * Whether an animal stands too near to a mate and would have more room at another place. A mate
     * that walks counts only here: until the animal is at the other place, it has left it. Here it
     * can be on its curve out of the way, and at first the curve leads it nearer.
     *
     * @param mates the mates near by
     * @param endX the last place of the path
     * @param endZ the last place of the path
     */
    static boolean hasMoreRoomAt(Body self, List<Body> mates, double endX, double endZ) {
        double yaw = Math.toRadians(self.yaw());
        double dirX = -Math.sin(yaw);
        double dirZ = Math.cos(yaw);
        double here = roomAt(self, mates, self.x(), self.z(), dirX, dirZ);
        for (Body mate : mates) {
            if (mate.isWalking()) {
                double gap = HerdSpacing.trunkGap(self, mate);
                here = Math.min(here, gap - HerdSpacing.leastGap(self, mate));
            }
        }
        double way = Math.hypot(endX - self.x(), endZ - self.z());
        if (here >= 0 || way < SHORT_OF_END) {
            return false;
        }
        double wayX = (endX - self.x()) / way;
        double wayZ = (endZ - self.z()) / way;
        double nearerX = endX - SHORT_OF_END * wayX;
        double nearerZ = endZ - SHORT_OF_END * wayZ;
        return roomAt(self, mates, endX, endZ, wayX, wayZ) > here
                && roomAt(self, mates, nearerX, nearerZ, wayX, wayZ) > here;
    }

    /**
     * Returns how much room an animal has at a place over the least gap to each standing mate, in
     * blocks; below 0 it stands too near to one.
     */
    private static double roomAt(
            Body self, List<Body> mates, double x, double z, double dirX, double dirZ) {
        double least = Double.POSITIVE_INFINITY;
        for (Body mate : mates) {
            if (!mate.isWalking()) {
                double gap = MateView.gapAt(self, mate, x, z, dirX, dirZ);
                least = Math.min(least, gap - HerdSpacing.leastGap(self, mate));
            }
        }
        return least;
    }

    /** Whether two animals that touch are mates of which one walks through the other on land. */
    public static boolean walkThroughEachOther(Dinosaur animal, LivingEntity other) {
        if (!(other instanceof Dinosaur mate)
                || !isPassing(animal) && !isPassing(mate)
                || swims(animal)
                || swims(mate)) {
            return false;
        }
        DinoGroup herd = GroupManager.groupOf(animal);
        return herd != null && herd == GroupManager.groupOf(mate);
    }
}
