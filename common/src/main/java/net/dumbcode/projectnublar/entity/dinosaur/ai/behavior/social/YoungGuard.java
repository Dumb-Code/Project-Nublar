package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * No young is left alone behind a fence that it cannot jump (A9, D1094).
 *
 * <ul>
 *   <li><b>In a herd</b> ({@link #look}): on an urgent journey the adults jump. A young, or a small
 *       member, that cannot jump after them is held. One adult goes back to it and stays, until it
 *       can follow or the journey has ended. The other animals go on. On a roaming journey nobody
 *       is held, because the leader takes no jump that is too high for one of them ({@link
 *       LeaderJourney#roamJumpLimit}). The leader never goes back while another adult can: it would
 *       take the whole herd along. With no other adult it does so after its journey, as a parent
 *       with no herd ({@link #tickLeader}).
 *   <li><b>A parent with no herd</b> (one object of this class per animal): its stroll takes no jump
 *       that its young cannot make ({@link #mayStrollTo}). On a hunt and on its way to food or
 *       water it jumps. When that walk is over and a young stands on the other side of the jump, it
 *       goes back before it strolls again ({@link #tickAlone}).
 * </ul>
 *
 * <p>Which young follow an adult says {@link HerdYoung}. That bond stays when the two are far apart,
 * and it ends when the young takes another adult, so a way back ends then too.
 *
 * <p>Cost: a herd whose trail has a jump makes one look per 20 ticks: for each member and each young
 * one search of the trail. An adult with no herd and a leader have one compare per tick, and the
 * look at its young only after a jump. Server thread only.
 */
public final class YoungGuard {
    /** Animals that are held within this distance of each other have one adult. In blocks. */
    static final double GROUP_BLOCKS = 16;

    /** An adult goes back to within this distance of the young. In blocks. */
    static final double NEAR_BLOCKS = 4;

    /**
     * The walk to the young ends this near to it, in blocks along the axes. With a fence between
     * the two it goes on to the young: else the adult would stop on the wrong side.
     */
    private static final int CLOSE_ENOUGH = 2;

    /** The ticks between two looks of an adult with no herd. */
    private static final int LOOK_TICKS = 20;

    private static final float SPEED = 1;

    /** Where the body was when its jump began; {@code null} while it does not jump. */
    private @Nullable Vec3 jumpStart;

    /** The middle of the last jump, until its young are on the same side again; else null. */
    private @Nullable Vec3 jumpMiddle;

    private Vec3 jumpWay = Vec3.ZERO;

    /** Whether the navigation has the limits of a stroll. */
    private boolean hasLimits;

    /** Makes the memory of one animal. */
    public YoungGuard() {}

    // In a herd.

    /**
     * An animal that cannot go where its leader jumped.
     *
     * @param id the animal
     * @param parent an adult of the herd that is its parent, or null for none
     */
    record Held(UUID id, @Nullable UUID parent, double x, double z) {}

    /** An adult that can go back to one that is held. */
    record Adult(UUID id, double x, double z) {}

    /** Returns the highest rise that an animal jumps now, in blocks; 0 when it does not jump. */
    static double jumpRise(Dinosaur animal) {
        SearchControl control = SearchControl.of(animal);
        return control == null ? 0 : control.jumpRiseBlocks();
    }

    /**
     * Finds the animals that a jump of the leader holds back, names an adult for each group of them
     * and sends it there.
     */
    static void look(ServerLevel level, Dinosaur leader, DinoGroup group) {
        LeaderTrail trail = group.trail();
        if (trail.size() == 0 || trail.highestJump(trail.tailArc(), trail.headArc()) <= 0) {
            if (group.journey().hasGuards()) {
                group.journey().setGuards(Set.of());
            }
            return;
        }
        List<Dinosaur> members = new ArrayList<>(group.size());
        for (UUID id : group.memberIds()) {
            Dinosaur member = GroupManager.resolve(level, id);
            if (member != null && member != leader) {
                members.add(member);
            }
        }
        List<Held> held = new ArrayList<>();
        List<Adult> adults = new ArrayList<>();
        for (Dinosaur member : members) {
            if (isHeld(member, trail)) {
                held.add(heldOf(member, members));
            } else if (member.isAdult()) {
                adults.add(new Adult(member.getUUID(), member.getX(), member.getZ()));
            }
        }
        HerdYoung.forEachYoung(
                group,
                young -> {
                    if (isHeld(young, trail)) {
                        held.add(heldOf(young, members));
                    }
                });
        Map<UUID, UUID> guards = nameGuards(held, adults);
        group.journey().setGuards(guards.keySet());
        guards.forEach((guard, young) -> sendTo(level, trail, guard, young));
    }

    /** Whether the leader jumped higher than an animal can, farther on along the trail. */
    private static boolean isHeld(Dinosaur animal, LeaderTrail trail) {
        return trail.highestJump(arcOf(animal, trail), trail.headArc()) > jumpRise(animal);
    }

    private static double arcOf(Dinosaur animal, LeaderTrail trail) {
        return trail.project(animal.getX(), animal.getZ(), Double.NaN, 0);
    }

    private static Held heldOf(Dinosaur animal, List<Dinosaur> members) {
        UUID parent = null;
        for (Dinosaur member : members) {
            if (member != animal && member.isAdult() && animal.isFamily(member)) {
                parent = member.getUUID();
                break;
            }
        }
        return new Held(animal.getUUID(), parent, animal.getX(), animal.getZ());
    }

    /**
     * Names one adult for each group of animals that are held, where a group is a chain of gaps of
     * at most {@value #GROUP_BLOCKS} blocks: a parent of one of them, else the adult that is
     * nearest to one of them. An adult guards one group.
     *
     * @return each named adult, with the animal to which it goes
     */
    static Map<UUID, UUID> nameGuards(List<Held> held, List<Adult> adults) {
        Map<UUID, UUID> guards = new LinkedHashMap<>();
        Set<Held> open = new HashSet<>(held);
        for (Held first : held) {
            if (!open.remove(first)) {
                continue;
            }
            List<Held> together = takeGroup(first, open);
            if (!nameParent(together, adults, guards)) {
                nameNearest(together, adults, guards);
            }
        }
        return guards;
    }

    /** Takes the animals out of the set that belong to the group of one. */
    private static List<Held> takeGroup(Held first, Set<Held> open) {
        List<Held> together = new ArrayList<>();
        Deque<Held> next = new ArrayDeque<>(List.of(first));
        while (!next.isEmpty()) {
            Held one = next.remove();
            together.add(one);
            open.removeIf(
                    other -> {
                        boolean isNear =
                                Math.hypot(other.x - one.x, other.z - one.z) <= GROUP_BLOCKS;
                        if (isNear) {
                            next.add(other);
                        }
                        return isNear;
                    });
        }
        return together;
    }

    private static boolean nameParent(
            List<Held> together, List<Adult> adults, Map<UUID, UUID> guards) {
        for (Held one : together) {
            for (Adult adult : adults) {
                if (adult.id.equals(one.parent) && !guards.containsKey(adult.id)) {
                    guards.put(adult.id, one.id);
                    return true;
                }
            }
        }
        return false;
    }

    private static void nameNearest(
            List<Held> together, List<Adult> adults, Map<UUID, UUID> guards) {
        UUID guard = null;
        UUID goal = null;
        double least = Double.POSITIVE_INFINITY;
        for (Held one : together) {
            for (Adult adult : adults) {
                double way = Math.hypot(adult.x - one.x, adult.z - one.z);
                if (way < least && !guards.containsKey(adult.id)) {
                    guard = adult.id;
                    goal = one.id;
                    least = way;
                }
            }
        }
        if (guard != null) {
            guards.put(guard, goal);
        }
    }

    /** Sends an adult to a young. Its own needs come first, and near the young it stays. */
    private static void sendTo(
            ServerLevel level, LeaderTrail trail, UUID guardId, UUID youngId) {
        Dinosaur guard = GroupManager.resolve(level, guardId);
        Dinosaur young = GroupManager.resolve(level, youngId);
        if (guard == null
                || young == null
                || !HerdSpacing.applies(guard)
                || !guard.isIdle()
                || HerdNeeds.isDown(guard)) {
            return;
        }
        boolean isBehindJump = trail.highestJump(arcOf(young, trail), arcOf(guard, trail)) > 0;
        if (!isBehindJump && isNear(guard, young)) {
            return;
        }
        WalkTarget walk = BrainUtil.getMemory(guard, MemoryModuleType.WALK_TARGET);
        if (walk == null || !(isWayTo(walk, young) || HerdNeeds.needOfWalk(guard, walk) != null)) {
            walkTo(guard, young, isBehindJump ? 0 : CLOSE_ENOUGH);
        }
    }

    private static boolean isNear(Dinosaur adult, Dinosaur young) {
        return adult.distanceToSqr(young) <= NEAR_BLOCKS * NEAR_BLOCKS;
    }

    private static void walkTo(Dinosaur adult, Dinosaur young, int closeEnough) {
        BrainUtil.setMemory(
                adult,
                MemoryModuleType.WALK_TARGET,
                new WalkTarget(new YoungTracker(young), SPEED, closeEnough));
    }

    /** The young as the goal of a walk, which ends at the {@link #blockOf} it. */
    private static final class YoungTracker extends EntityTracker {
        private final Dinosaur young;

        YoungTracker(Dinosaur young) {
            super(young, false);
            this.young = young;
        }

        @Override
        public BlockPos currentBlockPosition() {
            return blockOf(this.young);
        }
    }

    /** Returns the block where an adult finds a young: its own, or the one beside an obstacle. */
    private static BlockPos blockOf(Dinosaur young) {
        BlockPos own = young.blockPosition();
        if (young.isRemoved()) {
            // Its chunk can be gone, and a look at a block there would load it.
            return own;
        }
        Level level = young.level();
        VoxelShape shape = level.getBlockState(own).getCollisionShape(level, own);
        if (isUnderfoot(shape, own.getY(), young.getY())) {
            return own;
        }
        return besideObstacle(
                young.position(),
                own,
                shape.bounds().getCenter(),
                at ->
                        isUnderfoot(
                                level.getBlockState(at).getCollisionShape(level, at),
                                at.getY(),
                                young.getY()));
    }

    /** Whether a block at this height reaches no higher than the feet: air, or a slab under them. */
    static boolean isUnderfoot(VoxelShape shape, int blockY, double feetY) {
        return blockY + shape.max(Direction.Axis.Y) <= feetY;
    }

    /**
     * A small young can lean so far into a fence that its middle lies in the block of the fence. An
     * adult could stand only on top of the fence there. So this returns the nearest free block
     * beside it, on the side where the young stands, or the same block with none.
     *
     * @param block the block of the obstacle
     * @param middle the middle of the obstacle in its block: a closed door stands at the edge
     * @param isFree whether nothing in a block is higher than the feet of the young
     */
    static BlockPos besideObstacle(
            Vec3 place, BlockPos block, Vec3 middle, Predicate<BlockPos> isFree) {
        double x = place.x - (block.getX() + middle.x);
        double z = place.z - (block.getZ() + middle.z);
        BlockPos alongX = block.offset(x < 0 ? -1 : 1, 0, 0);
        BlockPos alongZ = block.offset(0, 0, z < 0 ? -1 : 1);
        boolean isXNearer = Math.abs(x) >= Math.abs(z);
        BlockPos corner = new BlockPos(alongX.getX(), block.getY(), alongZ.getZ());
        return Stream.of(isXNearer ? alongX : alongZ, isXNearer ? alongZ : alongX, corner)
                .filter(isFree)
                .findFirst()
                .orElse(block);
    }

    private static boolean isWayTo(WalkTarget walk, Dinosaur young) {
        return walk.getTarget() instanceof EntityTracker tracker && tracker.getEntity() == young;
    }

    // A parent with no herd.

    /**
     * Prepares a stroll of an animal with no herd: with young, its way takes no jump that one of
     * them cannot make. So it goes round a fence, or only as far as the fence.
     *
     * @param animal the animal
     * @param place where the stroll goes to, or null when there is none
     * @return true, so that the test for the place of a stroll can end with this call
     */
    public static boolean mayStrollTo(Dinosaur animal, @Nullable Vec3 place) {
        SearchControl control = SearchControl.of(animal);
        if (place == null || control == null) {
            return true;
        }
        double[] lowest = {Double.POSITIVE_INFINITY};
        HerdYoung.forEachYoungOf(animal, young -> lowest[0] = Math.min(lowest[0], jumpRise(young)));
        YoungGuard guard = animal.youngGuard();
        if (lowest[0] < jumpRise(animal)) {
            control.setJourneyLimits(BlockPos.containing(place), lowest[0], true);
            guard.hasLimits = true;
        } else {
            guard.dropLimits(control);
        }
        return true;
    }

    private void dropLimits(SearchControl control) {
        if (this.hasLimits) {
            this.hasLimits = false;
            control.clearJourneyLimits();
        }
    }

    /** Whether the animal is on no way back to its young, so that it may stroll. */
    public boolean mayStroll() {
        return this.jumpMiddle == null;
    }

    /** One server tick of an animal with no herd. */
    void tickAlone(ServerLevel level, Dinosaur adult) {
        this.followJump(adult);
        if ((this.jumpMiddle != null || this.hasLimits) && isLookDue(level, adult)) {
            this.look(adult);
        }
    }

    /**
     * One server tick of the leader of a herd. Another adult goes back to a young that the leader
     * left behind, because the leader would take the whole herd along. With no other adult the
     * leader is like a parent with no herd: after its journey it goes back itself.
     */
    void tickLeader(ServerLevel level, Dinosaur leader, DinoGroup group) {
        this.followJump(leader);
        if (this.jumpMiddle == null || !isLookDue(level, leader)) {
            return;
        }
        if (hasOtherAdult(level, leader, group)) {
            this.jumpMiddle = null;
        } else if (!group.journeyActive()) {
            this.look(leader);
        }
    }

    private static boolean isLookDue(ServerLevel level, Dinosaur adult) {
        return (level.getGameTime() + adult.getId()) % LOOK_TICKS == 0;
    }

    private static boolean hasOtherAdult(ServerLevel level, Dinosaur leader, DinoGroup group) {
        for (UUID id : group.memberIds()) {
            Dinosaur member = GroupManager.resolve(level, id);
            if (member != null && member != leader && member.isAdult()) {
                return true;
            }
        }
        return false;
    }

    /** An animal that follows a leader has no jump of its own to go back over. */
    void forgetJump() {
        this.jumpStart = null;
        this.jumpMiddle = null;
    }

    private void look(Dinosaur adult) {
        SearchControl control = SearchControl.of(adult);
        WalkTarget walk = BrainUtil.getMemory(adult, MemoryModuleType.WALK_TARGET);
        if (walk == null && control != null) {
            // The stroll is over, and its limits with it: every other walk may jump.
            this.dropLimits(control);
        }
        if (this.jumpMiddle != null) {
            this.lookForYoung(adult, walk);
        }
    }

    /** Notes the middle and the way of each jump of an animal that has young. */
    private void followJump(Dinosaur adult) {
        boolean jumps =
                adult.getMoveControl() instanceof HerdMoveControl control
                        && control.moveOperation() == MoveOperation.JUMP;
        if (jumps) {
            this.jumpStart = this.jumpStart == null ? adult.position() : this.jumpStart;
            return;
        }
        if (this.jumpStart == null) {
            return;
        }
        Vec3 way = adult.position().subtract(this.jumpStart).multiply(1, 0, 1);
        if (way.lengthSqr() > 0 && hasYoung(adult)) {
            this.jumpMiddle = this.jumpStart.add(way.scale(0.5));
            this.jumpWay = acrossObstacle(way);
        }
        this.jumpStart = null;
    }

    /**
     * Returns the way across what an animal jumped over. Fences and steps run along the axes, but a
     * jump can go at a slant: with that way a young farther along the fence would seem to stand on
     * the other side.
     */
    static Vec3 acrossObstacle(Vec3 jump) {
        return Math.abs(jump.x) >= Math.abs(jump.z)
                ? new Vec3(jump.x, 0, 0)
                : new Vec3(0, 0, jump.z);
    }

    private static boolean hasYoung(Dinosaur adult) {
        boolean[] found = new boolean[1];
        HerdYoung.forEachYoungOf(adult, young -> found[0] = true);
        return found[0];
    }

    /**
     * Goes back to the nearest young on the other side of the last jump, when nothing else is to
     * do. It ends when none is there: the adult jumped back, the young found a way round, or it
     * follows another adult now.
     */
    private void lookForYoung(Dinosaur adult, @Nullable WalkTarget walk) {
        Dinosaur[] nearest = new Dinosaur[1];
        HerdYoung.forEachYoungOf(
                adult,
                young -> {
                    if (this.isBeforeJump(Vec3.atBottomCenterOf(blockOf(young)))
                            && (nearest[0] == null
                                    || adult.distanceToSqr(young)
                                            < adult.distanceToSqr(nearest[0]))) {
                        nearest[0] = young;
                    }
                });
        Dinosaur young = nearest[0];
        boolean isBack = this.isBeforeJump(adult.position());
        if (young == null || (isBack && isNear(adult, young))) {
            this.jumpMiddle = null;
            return;
        }
        if (walk == null
                && adult.isIdle()
                && !HerdNeeds.isDown(adult)
                && adult.getTarget() == null) {
            walkTo(adult, young, isBack ? CLOSE_ENOUGH : 0);
        }
    }

    /** Whether a place is on the side from which the adult jumped. */
    private boolean isBeforeJump(Vec3 place) {
        return isBefore(place, this.jumpMiddle, this.jumpWay);
    }

    static boolean isBefore(Vec3 place, Vec3 middle, Vec3 way) {
        return place.subtract(middle).dot(way) < 0;
    }
}
