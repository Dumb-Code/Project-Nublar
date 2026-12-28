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
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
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
 * No young is left alone behind a fence that it cannot jump, or below a bank that it cannot climb
 * (A9, D1094).
 *
 * <ul>
 *   <li><b>In a herd</b> ({@link #look}): on an urgent journey the adults jump, and large ones step
 *       up a high bank. A young, or a small member, that cannot get up after them is held. One
 *       adult goes back to it and stays, until it can follow or the journey has ended. The other
 *       animals go on. On a roaming journey nobody is held, because the leader takes no jump and no
 *       step that is too high for one of them ({@link LeaderJourney#roamJumpLimit}). A step down
 *       holds nobody. The leader never goes back while another adult can: it would take the whole
 *       herd along. With no other adult it does so after its journey, as a parent with no herd
 *       ({@link #tickLeader}).
 *   <li><b>A parent with no herd</b> (one object of this class per animal): its stroll takes no
 *       jump and no step that its young cannot make ({@link #mayStrollTo}). On a hunt and on its
 *       way to food or water it jumps, and steps as high as it can. When that walk is over and a
 *       young stands on the other side, it goes back before it strolls again ({@link #tickAlone}).
 * </ul>
 *
 * <p>Which young follow an adult says {@link HerdYoung}. That bond stays when the two are far
 * apart, and it ends when the young takes another adult, so a way back ends then too.
 *
 * <p>Cost: a herd whose trail has a jump or a high step makes one look per 20 ticks: for each
 * member and each young one search of the trail. An adult with no herd and a leader have a few
 * compares per tick, and the look at its young only after a jump or a high step. Server thread
 * only.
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

    /**
     * The middle of the last jump, or the edge of the last high step, until its young are on the
     * same side again; else null.
     */
    private @Nullable Vec3 jumpMiddle;

    private Vec3 jumpWay = Vec3.ZERO;

    /** Where the body was in the tick before; the height is NaN when nobody looked then. */
    private double lastX;

    private double lastY = Double.NaN;
    private double lastZ;

    /** How high the body stepped up since the tick before, if not each animal can do so; else 0. */
    private double stepRise;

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

    /** Returns how high this adult stepped up in this tick, in blocks; 0 for none or a low step. */
    double stepRise() {
        return this.stepRise;
    }

    /**
     * Finds the animals that a jump or a high step of the leader holds back, names an adult for
     * each group of them and sends it there.
     */
    static void look(ServerLevel level, Dinosaur leader, DinoGroup group) {
        LeaderTrail trail = group.trail();
        if (trail.size() == 0 || !hasObstacle(trail, trail.tailArc(), trail.headArc())) {
            if (group.journey().hasGuards()) {
                group.journey().setGuards(Map.of());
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
        group.journey().setGuards(guards);
        guards.forEach((guard, young) -> sendTo(level, trail, guard, young));
    }

    /** Whether an adult that goes back to a young is not with it yet. */
    static boolean isOnItsWay(ServerLevel level, DinoGroup group) {
        for (Map.Entry<UUID, UUID> pair : group.journey().guards().entrySet()) {
            Dinosaur guard = GroupManager.resolve(level, pair.getKey());
            Dinosaur young = GroupManager.resolve(level, pair.getValue());
            if (guard != null && young != null && !isWith(group.trail(), guard, young)) {
                return true;
            }
        }
        return false;
    }

    /** Whether an adult is near a young, with no obstacle of the trail between them. */
    private static boolean isWith(LeaderTrail trail, Dinosaur guard, Dinosaur young) {
        return isNear(guard, young)
                && !hasObstacle(trail, arcOf(young, trail), arcOf(guard, trail));
    }

    /** Whether the leader jumped or stepped up between two places of its trail. */
    private static boolean hasObstacle(LeaderTrail trail, double fromArc, double toArc) {
        return trail.highestJump(fromArc, toArc) > 0 || trail.highestStep(fromArc, toArc) > 0;
    }

    /** Whether the leader jumped or stepped higher than an animal can, farther along the trail. */
    private static boolean isHeld(Dinosaur animal, LeaderTrail trail) {
        return isHeld(HerdReach.of(animal), arcOf(animal, trail), trail);
    }

    static boolean isHeld(HerdReach reach, double arc, LeaderTrail trail) {
        return trail.highestJump(arc, trail.headArc()) > reach.jumpRise()
                || !BodyFit.canStep(trail.highestStep(arc, trail.headArc()), reach.climbRise());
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
            open.removeIf(other -> {
                boolean isNear = Math.hypot(other.x - one.x, other.z - one.z) <= GROUP_BLOCKS;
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
    private static void sendTo(ServerLevel level, LeaderTrail trail, UUID guardId, UUID youngId) {
        Dinosaur guard = GroupManager.resolve(level, guardId);
        Dinosaur young = GroupManager.resolve(level, youngId);
        if (guard == null
                || young == null
                || !HerdSpacing.applies(guard)
                || !guard.isIdle()
                || HerdNeeds.isDown(guard)) {
            return;
        }
        boolean isBehindJump = hasObstacle(trail, arcOf(young, trail), arcOf(guard, trail));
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
                new WalkTarget(new YoungTracker(adult, young), SPEED, closeEnough));
    }

    /** The young as the goal of a walk, which ends at the {@link #blockOf} it or beside that. */
    private static final class YoungTracker extends EntityTracker {
        private final Dinosaur adult;
        private final Dinosaur young;

        YoungTracker(Dinosaur adult, Dinosaur young) {
            super(young, false);
            this.adult = adult;
            this.young = young;
        }

        @Override
        public BlockPos currentBlockPosition() {
            BlockPos block = blockOf(this.young);
            int columns = BodyFit.cells(this.adult.getBbWidth());
            return columns == 1 || this.young.isRemoved()
                    ? block
                    : roomBeside(
                            block,
                            columns,
                            at -> isUnderfoot(this.young, at, this.adult.blockFilter()));
        }
    }

    /**
     * Returns the goal of a wide adult that goes to a young. A path counts the first column of a
     * body, the one in the north-west, and the others need room behind it. A young often stands at
     * the foot of the step that held it back. With the step in the east or the south an adult has
     * no room in the block of the young, and it stopped on top of the step.
     *
     * @param block the block of the young
     * @param columns how many block columns the adult covers on one axis
     * @param isFree whether nothing in a block is higher than the feet of the young
     * @return the nearest first column with room for the adult over that block, or the same block
     *     with none
     */
    static BlockPos roomBeside(BlockPos block, int columns, Predicate<BlockPos> isFree) {
        int last = columns - 1;
        for (int away = 0; away <= 2 * last; away++) {
            for (int west = Math.max(0, away - last); west <= Math.min(away, last); west++) {
                BlockPos first = block.offset(-west, 0, west - away);
                if (BlockPos.betweenClosedStream(first, first.offset(last, 0, last))
                        .allMatch(isFree)) {
                    return first;
                }
            }
        }
        return block;
    }

    /** Returns the block where an adult finds a young: its own, or the one beside an obstacle. */
    private static BlockPos blockOf(Dinosaur young) {
        BlockPos own = young.blockPosition();
        if (young.isRemoved()) {
            // Its chunk can be gone, and a look at a block there would load it.
            return own;
        }
        Level level = young.level();
        BlockFilter filter = young.blockFilter();
        VoxelShape shape = BlockReads.shape(level, own, level.getBlockState(own), filter);
        if (isUnderfoot(shape, own.getY(), young.getY())) {
            return own;
        }
        return besideObstacle(
                young.position(),
                own,
                shape.bounds().getCenter(),
                at -> isUnderfoot(young, at, filter));
    }

    /**
     * Whether nothing in a block near a young is higher than its feet. A block in land that is not
     * loaded is not free: a look at it would load the land, several times per tick.
     *
     * @param filter what blocks are for the animal that stands there
     */
    private static boolean isUnderfoot(Dinosaur young, BlockPos at, BlockFilter filter) {
        Level level = young.level();
        if (!level.isLoaded(at)) {
            return false;
        }
        VoxelShape shape = BlockReads.shape(level, at, level.getBlockState(at), filter);
        return isUnderfoot(shape, at.getY(), young.getY());
    }

    /**
     * Whether a block at this height reaches no higher than the feet: air, or a slab under them.
     */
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
     * Prepares a stroll of an animal with no herd: with young, its way takes no jump and no step
     * that one of them cannot make. So it goes round a fence, or only as far as the fence.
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
        HerdReach reach = youngReach(animal);
        YoungGuard guard = animal.youngGuard();
        if (reach.jumpRise() < jumpRise(animal) || reach.climbRise() < animal.maxUpStep()) {
            control.setJourneyLimits(
                    BlockPos.containing(place), reach.jumpRise(), reach.climbRise(), true);
            guard.hasLimits = true;
        } else {
            guard.dropLimits(control);
        }
        return true;
    }

    /** How high all the young of an adult get up; {@link HerdReach#ANY} for one with none. */
    private static HerdReach youngReach(Dinosaur adult) {
        HerdReach[] lowest = {HerdReach.ANY};
        HerdYoung.forEachYoungOf(adult, young -> lowest[0] = lowest[0].and(HerdReach.of(young)));
        return lowest[0];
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

    /** One server tick of an animal with no herd, before its brain ticks. */
    public void tickAlone(ServerLevel level, Dinosaur adult) {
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
        this.lastY = Double.NaN;
        this.stepRise = 0;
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
        MoveOperation operation =
                adult.getMoveControl() instanceof HerdMoveControl control
                        ? control.moveOperation()
                        : MoveOperation.NONE;
        this.followStep(adult, operation == MoveOperation.NONE);
        if (operation == MoveOperation.JUMP) {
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
     * Notes a high step, and its edge when a young of the animal cannot take it. The game lifts a
     * body by the whole step in one move, and then the edge lies half a body ahead of it.
     */
    private void followStep(Dinosaur adult, boolean walks) {
        double x = adult.getX();
        double y = adult.getY();
        double z = adult.getZ();
        double rise = y - this.lastY;
        this.stepRise = walks && isHighStep(rise, adult.maxUpStep()) ? rise : 0;
        if (this.stepRise > 0 && !BodyFit.canStep(rise, youngReach(adult).climbRise())) {
            Vec3 way = acrossObstacle(new Vec3(x - this.lastX, 0, z - this.lastZ)).normalize();
            this.jumpMiddle = adult.position().add(way.scale(adult.getBbWidth() / 2));
            this.jumpWay = way;
        }
        this.lastX = x;
        this.lastY = y;
        this.lastZ = z;
    }

    /**
     * Whether a rise in one tick is a step that not each animal can take. A higher one than the
     * step of the body is no step: something moved it.
     *
     * @param rise in blocks; NaN when the place before is not known
     */
    static boolean isHighStep(double rise, double step) {
        return rise > 0
                && !BodyFit.canStep(rise, BodyFit.STEP_HEIGHT)
                && BodyFit.canStep(rise, step);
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
