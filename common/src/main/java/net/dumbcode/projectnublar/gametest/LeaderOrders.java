package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * The small moves of the leader in {@link HerdGameTests#smallLeaderMovesKeepGraze}. It is ordered
 * to walk 5 blocks toward the middle of the herd area until it has made four such moves.
 *
 * <p>An order is over when the game ends the walk, as with the moves that a leader makes by itself.
 * A new order while the old walk runs would be lost: the end of the old walk erases it.
 *
 * <p>At the first order most mates still walk to their spots, up to 24 blocks away at 0.05 blocks
 * per tick. One that crosses the line of the leader holds it for 60 to 80 ticks, and vanilla can
 * end a walk that has made almost no way for 100 ticks. So the leader may lose one order and be
 * slow in two others. A leader that is slow each time does not pass. In 334 measured orders the
 * leader came 3 blocks far in 51 ticks (the median), in more than {@link #QUICK_TICKS} 9 times, in
 * 154 at most, and the game ended 2 before that.
 */
final class LeaderOrders {
    private static final int MOVES = 4;

    /** The least time from one order to the next, in ticks. */
    private static final int INTERVAL_TICKS = 100;

    private static final double ORDERED_BLOCKS = 5;

    /**
     * The speed of the leader's own graze moves ({@code JourneyPolicy.GRAZE_MOVE_SPEED}): 0.088
     * blocks per tick.
     */
    private static final float SPEED = 0.8F;

    /** An order is a move when it takes the leader so far from where it got the order. */
    private static final double LEAST_BLOCKS = 3;

    private static final int MOST_LOST = 1;

    /** An order that has not taken the leader that far after so many ticks is lost. */
    private static final int LONGEST_TICKS = 200;

    /**
     * A leader that nothing holds comes {@link #LEAST_BLOCKS} far in less than this. The slowest
     * walk that the game has, 0.028 blocks per tick, takes 107 ticks.
     */
    private static final int QUICK_TICKS = 90;

    /** So many of the moves must be quick. */
    private static final int LEAST_QUICK = 2;

    /** What came of each order that is over, for the log. */
    private final List<String> ways = new ArrayList<>();

    private int moves;
    private int quick;
    private int lost;
    private @Nullable Dinosaur ordered;

    /** The walk of the order that runs; null when none does. */
    private @Nullable WalkTarget walk;

    private Vec3 from = Vec3.ZERO;
    private double farthest;
    private long orderTick;

    /** After how many ticks the order became a move; -1 before. */
    private long moveTicks;

    /** Whether the leader has got an order. */
    boolean haveBegun() {
        return this.ordered != null;
    }

    /**
     * Goes on by one tick. Call it from the tick on in which the moves are due.
     *
     * @return whether the leader has made all its moves, and the herd had time to answer the last
     */
    boolean tick(GameTestHelper helper, DinoGroup group, Dinosaur leader, long tick) {
        if (this.walk != null) {
            this.followWalk(helper, tick);
        }
        if (this.walk != null) {
            return false;
        }
        if (this.moves == MOVES) {
            return tick - this.orderTick >= 2 * INTERVAL_TICKS;
        }
        boolean isDue = !this.haveBegun() || tick - this.orderTick >= INTERVAL_TICKS;
        if (isDue && !BrainUtil.hasMemory(leader, MemoryModuleType.WALK_TARGET)) {
            this.order(group, leader, tick);
        }
        return false;
    }

    private void order(DinoGroup group, Dinosaur leader, long tick) {
        double blocks = leader.getX() > group.centreX() ? -ORDERED_BLOCKS : ORDERED_BLOCKS;
        this.walk = new WalkTarget(leader.position().add(blocks, 0, 0), SPEED, 0);
        BrainUtil.setMemory(leader, MemoryModuleType.WALK_TARGET, this.walk);
        this.ordered = leader;
        this.from = leader.position();
        this.farthest = 0;
        this.orderTick = tick;
        this.moveTicks = -1;
    }

    private void followWalk(GameTestHelper helper, long tick) {
        double blocks = this.ordered.position().subtract(this.from).horizontalDistance();
        this.farthest = Math.max(this.farthest, blocks);
        long ticks = tick - this.orderTick;
        if (this.moveTicks < 0 && this.farthest >= LEAST_BLOCKS) {
            this.moveTicks = ticks;
        }
        boolean isTooLong = this.moveTicks < 0 && ticks > LONGEST_TICKS;
        if (!isTooLong
                && BrainUtil.getMemory(this.ordered, MemoryModuleType.WALK_TARGET) == this.walk) {
            return;
        }
        this.walk = null;
        this.endOrder(helper, ticks);
    }

    private void endOrder(GameTestHelper helper, long ticks) {
        if (this.moveTicks < 0) {
            this.lost++;
            this.ways.add(
                    String.format(
                            Locale.ROOT, "lost after %d ticks at %.1f", ticks, this.farthest));
        } else {
            this.moves++;
            this.quick += this.moveTicks <= QUICK_TICKS ? 1 : 0;
            this.ways.add(
                    String.format(
                            Locale.ROOT, "%.1f, 3 in %d ticks", this.farthest, this.moveTicks));
        }
        if (this.lost > MOST_LOST) {
            helper.fail(
                    Component.literal("the leader lost too many orders to walk 5 blocks: " + this),
                    this.ordered);
        }
        if (this.moves - this.quick > MOVES - LEAST_QUICK) {
            helper.fail(
                    Component.literal("the leader is slow in its orders to walk 5 blocks: " + this),
                    this.ordered);
        }
    }

    void log() {
        Constants.LOG.info("[herd tests] smallLeaderMovesKeepGraze: the leader walked {}", this);
    }

    /** The blocks and the ticks of each order. */
    @Override
    public String toString() {
        return String.join("; ", this.ways);
    }
}
