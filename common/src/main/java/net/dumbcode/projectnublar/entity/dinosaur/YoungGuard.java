package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.function.Predicate;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.Rest;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.MoveOperation;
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
 * (A9, D1094). One object of this class per animal.
 *
 * <p>The stroll of a parent takes no jump and no step that its young cannot make ({@link
 * #mayStrollTo}). On a hunt and on its way to food or water it jumps, and steps as high as it can.
 * When that walk is over and a young stands on the other side, it goes back before it strolls again
 * ({@link #tickAlone}). With no way back it strolls, and tries the way again later ({@link
 * WayBack}). A step down holds nobody.
 *
 * <p>Which young follow an adult says {@link HerdYoung}. That bond stays when the two are far
 * apart, and it ends when the young takes another adult, so a way back ends then too.
 *
 * <p>Cost: a few compares per tick, and one look at the young of the animal per 20 ticks after a
 * jump or a high step. Server thread only.
 */
public final class YoungGuard {
    /** An adult goes back to within this distance of the young. In blocks. */
    static final double NEAR_BLOCKS = 4;

    /**
     * The walk to the young ends this near to it, in blocks along the axes. With a fence between
     * the two it goes on to the young: else the adult would stop on the wrong side.
     */
    private static final int CLOSE_ENOUGH = 2;

    /** The ticks between two looks of an adult. */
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

    /** Whether the navigation has the limits of a stroll. */
    private boolean hasLimits;

    private final WayBack wayBack = new WayBack();

    /** Makes the memory of one animal. */
    public YoungGuard() {}

    /** Returns the highest rise that an animal jumps now, in blocks; 0 when it does not jump. */
    static double jumpRise(Dinosaur animal) {
        SearchControl control = SearchControl.of(animal);
        return control == null ? 0 : control.jumpRiseBlocks();
    }

    private static boolean isNear(Dinosaur adult, Dinosaur young) {
        return adult.distanceToSqr(young) <= NEAR_BLOCKS * NEAR_BLOCKS;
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

    /**
     * Prepares a stroll of an animal: with young, its way takes no jump and no step that one of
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

    /**
     * Returns whether the animal may stroll: it need not go back to a young, or it found no way
     * there a short time ago.
     *
     * @param now the game time
     */
    public boolean mayStroll(long now) {
        return this.jumpMiddle == null || this.wayBack.isWaiting(now);
    }

    /** One server tick of an animal, before its brain ticks. */
    public void tickAlone(ServerLevel level, Dinosaur adult) {
        this.followJump(adult);
        this.wayBack.note(adult, level.getGameTime());
        if ((this.jumpMiddle != null || this.hasLimits) && isLookDue(level, adult)) {
            this.look(adult);
        }
    }

    private static boolean isLookDue(ServerLevel level, Dinosaur adult) {
        return (level.getGameTime() + adult.getId()) % LOOK_TICKS == 0;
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
        MoveOperation operation = adult.ownMoveControl().moveOperation();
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
            this.noteJump(this.jumpStart.add(way.scale(0.5)), acrossObstacle(way));
        }
        this.jumpStart = null;
    }

    /**
     * Notes a jump or a high step. While a young is left behind only one that leads on the same way
     * counts: on its way back over a bank the animal can come down again on the wrong side, and it
     * would forget its young there.
     */
    private void noteJump(Vec3 middle, Vec3 way) {
        if (this.jumpMiddle == null || way.dot(this.jumpWay) > 0) {
            this.jumpMiddle = middle;
            this.jumpWay = way;
        }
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
        if (walks
                && isHighStep(rise, adult.maxUpStep())
                && !BodyFit.canStep(rise, youngReach(adult).climbRise())) {
            Vec3 way = acrossObstacle(new Vec3(x - this.lastX, 0, z - this.lastZ)).normalize();
            this.noteJump(adult.position().add(way.scale(adult.getBbWidth() / 2)), way);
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
                && !Rest.isDown(adult)
                && adult.getTarget() == null
                && !this.wayBack.isWaiting(adult.level().getGameTime())) {
            YoungTracker goal = new YoungTracker(adult, young);
            this.wayBack.walk(adult, new WalkTarget(goal, SPEED, isBack ? CLOSE_ENOUGH : 0));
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
