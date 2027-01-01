package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.entity.dinosaur.behaviour.LoadedLine;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The leaf rule in the shape of a leaf block (F2.2): the body of a dinosaur goes through leaves,
 * and its eyes see through them, but less far. The mixin of each loader on {@code LeavesBlock} asks
 * {@link #shapeFor}, so no other block pays for the rule, and it holds beside a mod that replaces
 * {@code Entity.collide}.
 *
 * <p>The state in this class is for the GameTests only: a switch for the rule, and a count of how
 * often it looked at a dinosaur.
 */
public final class LeafShapes {
    /** The farthest target of a look, in blocks, as vanilla has it. */
    private static final double SIGHT_BLOCKS = 128;

    /** What each leaf block on the line of a look takes from the sight range, in blocks. */
    static final double LEAF_SIGHT_BLOCKS = 3;

    /** Whether a test turned the rule off. A client and its server read it on two threads. */
    private static volatile boolean isOff;

    private static volatile boolean isCounting;
    private static int dinosaurQuestions;

    private LeafShapes() {
        throw new AssertionError("No LeafShapes instances");
    }

    // The shape.

    /**
     * Returns the collision shape of a leaf block for the body that asks, or null for the shape
     * that the block has in vanilla. Only a dinosaur whose {@link BlockFilter} lets it through gets
     * a shape of its own, the empty one. For each other asker this costs two type tests.
     *
     * @param state the leaf block
     * @param context who asks
     */
    public static @Nullable VoxelShape shapeFor(BlockState state, CollisionContext context) {
        if (!(context instanceof EntityCollisionContext body)
                || !(body.getEntity() instanceof Dinosaur animal)) {
            return null;
        }
        if (isCounting) {
            dinosaurQuestions++;
        }
        return !isOff && animal.blockFilter().readsAsAir(state) ? Shapes.empty() : null;
    }

    // The hop.

    /**
     * Returns whether vanilla asks this animal for a jump only because its feet are in a block that
     * it goes through. Vanilla's move control takes the shape of that block with no question about
     * the animal, so the animal would hop at each step in low leaves. A jump toward ground that is
     * higher than the animal steps stays, and so does one in water.
     *
     * @param animal the animal, at the moment of the jump
     */
    public static boolean isNeedlessHop(Dinosaur animal) {
        BlockState atFeet = animal.level().getBlockState(animal.blockPosition());
        return !atFeet.isAir()
                && atFeet.getFluidState().isEmpty()
                && animal.blockFilter().readsAsAir(atFeet)
                && animal.getMoveControl().getWantedY() - animal.getY() <= animal.maxUpStep();
    }

    // The sight.

    /**
     * Returns whether an animal sees a height above a target. As vanilla's {@code
     * LivingEntity.hasLineOfSight}, but leaves do not stop the look, also not those round the eyes
     * of the two: they shorten it ({@link Look}). Land that is not loaded stops it ({@link
     * LoadedLine}).
     *
     * @param animal the animal that looks
     * @param target what it looks at
     * @param blocks which shape of the other blocks stops the look
     * @param fluids which fluids stop it
     * @param targetY the height in the world at which it looks
     */
    static boolean hasLineOfSight(
            Dinosaur animal,
            Entity target,
            ClipContext.Block blocks,
            ClipContext.Fluid fluids,
            double targetY) {
        if (target.level() != animal.level()) {
            return false;
        }
        Vec3 from = new Vec3(animal.getX(), animal.getEyeY(), animal.getZ());
        Vec3 to = new Vec3(target.getX(), targetY, target.getZ());
        if (to.distanceTo(from) > SIGHT_BLOCKS) {
            return false;
        }
        CollisionContext eyes = CollisionContext.of(animal);
        double range = animal.getAttributeValue(Attributes.FOLLOW_RANGE);
        return new Look(from, to, blocks, fluids, eyes, range).isFree(animal.level());
    }

    /**
     * One look, which goes through leaves. Each leaf block on its line takes {@value
     * #LEAF_SIGHT_BLOCKS} blocks from the sight range, and the look ends when the rest is shorter
     * than the line. A line with no leaves has no such limit, as in vanilla.
     *
     * <p>The walk along the line asks for the shape of each block once, so the look counts the
     * leaves in that same walk. It is used for one walk only.
     */
    static final class Look extends ClipContext {
        /** The range less the line and the leaves that the walk has met. */
        private double blocksLeft;

        private boolean isUsedUp;

        /**
         * Makes a look.
         *
         * @param from the eyes
         * @param to the place that they look at
         * @param blocks which shape of the other blocks stops the look
         * @param fluids which fluids stop it
         * @param eyes who looks, for a block whose shape depends on it
         * @param range the sight range of the animal, in blocks
         */
        Look(
                Vec3 from,
                Vec3 to,
                ClipContext.Block blocks,
                ClipContext.Fluid fluids,
                CollisionContext eyes,
                double range) {
            super(from, to, blocks, fluids, eyes);
            this.blocksLeft = range - from.distanceTo(to);
        }

        /** Returns whether the look gets to the end of its line. */
        boolean isFree(Level level) {
            return LoadedLine.isFree(level, this.getFrom(), this.getTo(), this::isStoppedAt)
                    && !this.isUsedUp;
        }

        /** Whether the line meets the shape of a block or of its fluid, as in vanilla's clip. */
        private boolean isStoppedAt(BlockGetter level, BlockPos pos) {
            BlockState state = level.getBlockState(pos);
            return this.meets(this.getBlockShape(state, level, pos), pos)
                    || this.meets(this.getFluidShape(state.getFluidState(), level, pos), pos);
        }

        private boolean meets(VoxelShape shape, BlockPos pos) {
            return shape.clip(this.getFrom(), this.getTo(), pos) != null;
        }

        /** A leaf block is empty, but the one that uses up the range is full and ends the walk. */
        @Override
        public VoxelShape getBlockShape(BlockState state, BlockGetter level, BlockPos pos) {
            if (!(state.getBlock() instanceof LeavesBlock)) {
                return super.getBlockShape(state, level, pos);
            }
            this.blocksLeft -= LEAF_SIGHT_BLOCKS;
            this.isUsedUp = this.blocksLeft < 0;
            return this.isUsedUp ? Shapes.block() : Shapes.empty();
        }
    }

    // For the GameTests.

    /**
     * Turns the rule on or off for all dinosaurs, in a GameTest that is alone in its environment.
     * It is on in play. The filter of an animal does not change: only the shape of the block does.
     *
     * @param isOn whether leaves let dinosaurs through
     */
    public static void switchRule(boolean isOn) {
        isOff = !isOn;
    }

    /**
     * Starts or ends the count of {@link #dinosaurQuestions()}, in a GameTest that is alone in its
     * environment. A start sets it to 0. It is off in play.
     */
    public static void count(boolean isOn) {
        isCounting = isOn;
        if (isOn) {
            dinosaurQuestions = 0;
        }
    }

    /** Returns how often a dinosaur asked for the shape of a leaf block since the count began. */
    public static int dinosaurQuestions() {
        return dinosaurQuestions;
    }
}
