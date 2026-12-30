package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.EnumMap;
import java.util.Map;
import net.dumbcode.projectnublar.api.dinosaur.LeafRule;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.registry.TagInit;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * What a block is for the body of one animal (F2.2): it goes through the block, breaks it, or is
 * stopped by it. Each reader of block shapes for a dinosaur asks the same filter, so an animal that
 * walks through leaves also plans its way through them.
 *
 * <p>Only leaves and logs differ from vanilla. A filter does not change: {@link
 * Dinosaur#blockFilter()} gives the one of an animal as it is now.
 */
@FunctionalInterface
public interface BlockFilter {
    /** Each block is for the body what it is in vanilla. */
    BlockFilter VANILLA = state -> Pass.SOLID;

    /** Returns what a block is for the body. */
    Pass of(BlockState state);

    /** Returns whether the body goes through a block as through air; it may break the block. */
    default boolean readsAsAir(BlockState state) {
        return this.of(state) != Pass.SOLID;
    }

    /** What happens when the body meets a block. */
    enum Pass {
        /** The body goes through, and the block stays. */
        PASS,
        /** The body goes through, and the block breaks. */
        BREAK,
        /** The block has its own collision shape. */
        SOLID
    }

    /** How fast an animal goes, for what it breaks. */
    enum Pace {
        /** It stands or walks. */
        CALM,
        /** It sprints. */
        RUNNING,
        /** It charges. */
        CHARGING
    }

    /**
     * Keeps the filter of one animal. It makes the filter again when the animal begins or stops to
     * run or to charge, after a data reload, after {@link #forget}, and once per second for the
     * game rule {@code mob_griefing}. That allocates nothing. The game thread only.
     */
    final class OfAnimal {
        /** The ticks after which the game rule is read again. */
        private static final int RULE_TICKS = 20;

        /** The filters of an animal that breaks no log, by what leaves are for it. */
        private static final Map<Pass, BlockFilter> LOGS_STOP = byLeaves(Pass.SOLID);

        /** The filters of an animal that breaks logs, by what leaves are for it. */
        private static final Map<Pass, BlockFilter> LOGS_BREAK = byLeaves(Pass.BREAK);

        private final Dinosaur animal;
        private BlockFilter filter = VANILLA;

        /** The species record of the filter, or null when it must be made again. */
        private @Nullable SpeciesData source;

        private Pace pace = Pace.CALM;
        private long madeAt;

        /**
         * Makes the keeper of an animal. It reads nothing of the animal yet.
         *
         * @param animal the animal
         */
        OfAnimal(Dinosaur animal) {
            this.animal = animal;
        }

        /** Makes the filter again at the next question: the animal has grown. */
        void forget() {
            this.source = null;
        }

        /** Returns the filter of the animal as it is now. */
        BlockFilter now() {
            SpeciesData data = this.animal.getSpeciesData();
            Pace now = this.paceNow(data.movement().leaves());
            long time = this.animal.level().getGameTime();
            if (data != this.source
                    || now != this.pace
                    || Math.abs(time - this.madeAt) >= RULE_TICKS) {
                this.source = data;
                this.pace = now;
                this.madeAt = time;
                this.filter =
                        filterFor(
                                data.movement(),
                                this.animal.getGrowthFraction(),
                                now,
                                ThinCover.mayBreakBlocks(this.animal));
            }
            return this.filter;
        }

        /** Not a stop, not a push and not the way back. */
        private boolean sprintsForward() {
            return this.animal.sprints() && this.animal.ownMoveControl().ownMove() > 0;
        }

        /** The pace; a sprint counts only for a species that breaks leaves. */
        private Pace paceNow(LeafRule leaves) {
            if (this.animal.isCharging()) {
                return Pace.CHARGING;
            }
            return leaves.mode() == LeafRule.Mode.BREAK && this.sprintsForward()
                    ? Pace.RUNNING
                    : Pace.CALM;
        }

        /**
         * Returns the filter of an animal.
         *
         * @param movement the movement block of its species
         * @param growth its growth fraction, 0 to 1
         * @param pace how fast it goes
         * @param mayBreakBlocks whether the game rule lets mobs break blocks
         */
        static BlockFilter filterFor(
                SpeciesData.Movement movement, double growth, Pace pace, boolean mayBreakBlocks) {
            boolean breaksLogs =
                    movement.breaksLogsOnCharge() && pace == Pace.CHARGING && mayBreakBlocks;
            LeafRule leaves = movement.leaves();
            Pass atLeaves =
                    switch (leaves.mode()) {
                        case SOLID -> Pass.SOLID;
                        case PASS -> Pass.PASS;
                        case BREAK ->
                                growth >= leaves.breakFromGrowth()
                                                && pace != Pace.CALM
                                                && mayBreakBlocks
                                        ? Pass.BREAK
                                        : Pass.PASS;
                    };
            return (breaksLogs ? LOGS_BREAK : LOGS_STOP).get(atLeaves);
        }

        private static Map<Pass, BlockFilter> byLeaves(Pass logs) {
            Map<Pass, BlockFilter> filters = new EnumMap<>(Pass.class);
            for (Pass leaves : Pass.values()) {
                filters.put(leaves, new Trees(leaves, logs));
            }
            return filters;
        }
    }

    /**
     * The filter for leaves and logs. It asks for the class of the block first, because nearly each
     * block that a search reads is neither.
     *
     * @param leaves what leaves are; those that no animal breaks ({@link
     *     TagInit#DINOSAUR_BREAKABLE_LEAVES}) are passed where the others break
     * @param logs what the blocks of the tag {@link TagInit#CHARGE_BREAKABLE} are
     */
    record Trees(Pass leaves, Pass logs) implements BlockFilter {
        @Override
        public Pass of(BlockState state) {
            if (state.getBlock() instanceof LeavesBlock) {
                return this.leaves == Pass.BREAK && !state.is(TagInit.DINOSAUR_BREAKABLE_LEAVES)
                        ? Pass.PASS
                        : this.leaves;
            }
            return this.logs != Pass.SOLID && state.is(TagInit.CHARGE_BREAKABLE)
                    ? this.logs
                    : Pass.SOLID;
        }

        /** As {@link #of}, with no look at the tag of the leaves. */
        @Override
        public boolean readsAsAir(BlockState state) {
            return state.getBlock() instanceof LeavesBlock
                    ? this.leaves != Pass.SOLID
                    : this.logs != Pass.SOLID && state.is(TagInit.CHARGE_BREAKABLE);
        }
    }
}
