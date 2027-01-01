package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.List;
import java.util.OptionalInt;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.api.dinosaur.BodyProfile;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.SpeciesCoreConfig;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * What a swim takes out of a dinosaur (F2.1, D755): a hunter sprints after its prey, each swim
 * drains the stamina, and a tired swimmer needs a bank and a rest.
 *
 * <p>An animal that is tired from a swim stays out of deep water until it has rested ({@link
 * Dinosaur#isWaterTired}). The way to the bank is the work of the behaviour {@code SeekBank}. The
 * server thread only.
 */
public final class SwimEffort {
    /** The part of its stamina below which an animal does not sprint and wants a bank. */
    private static final double LOW_SHARE = 1.0 / 3;

    /** Two boxes that only touch do not overlap. In blocks. */
    private static final double TOUCH = 1.0E-7;

    private SwimEffort() {
        throw new AssertionError("No SwimEffort instances");
    }

    /**
     * Sets the swim speed for this tick, and ends a rest in deep water. On land it lets a tired
     * animal go into deep water again when it has rested. Call it once in each server tick, after
     * the water mode is known and before the behaviours.
     *
     * @param animal the animal, on the server
     */
    public static void tick(Dinosaur animal) {
        if (swims(animal)) {
            // The rest stops as it does by itself: it sees that its memory is gone.
            if (BrainUtil.hasMemory(animal, MemoryModuleTypeInit.IS_RESTING.get())) {
                BrainUtil.clearMemory(animal, MemoryModuleTypeInit.IS_RESTING.get());
                animal.ladderGates().mark();
            }
            animal.setSwimFactor(nextFactor(animal));
            return;
        }
        if (animal.swimFactor() != 1) {
            animal.setSwimFactor(1);
        }
        if (animal.isWaterTired() && hasShare(animal, NublarConfig.species().bankResumeShare())) {
            animal.setWaterTired(false);
        }
    }

    /** Returns whether an animal swims now: it floats, and does not stand under water. */
    public static boolean swims(Dinosaur animal) {
        return animal.waterMode() == Mode.SWIM;
    }

    /**
     * Returns whether an animal is out of deep water and may not swim again before it has rested.
     * What it knows to eat can lie behind the water, so its rest comes before its food.
     */
    static boolean restsBeforeItEats(Dinosaur animal) {
        return animal.isWaterTired() && !swims(animal);
    }

    // The sprint.

    private static double nextFactor(Dinosaur animal) {
        double sprintFactor = NublarConfig.species().swimSprintFactor();
        double factor = animal.swimFactor();
        double goal = sprints(animal) ? sprintFactor : 1;
        if (factor == goal) {
            return factor;
        }
        // A brake from a sprint that the config no longer allows takes no longer than another one.
        return WaterMotion.nextSwimFactor(
                factor,
                goal,
                Math.max(sprintFactor, animal.water().topSwimFactor()),
                BodyMass.accelerationTicks(animal),
                BodyMass.brakingTicks(animal));
    }

    /**
     * Whether a swimmer wants to sprint: it follows its prey, has the stamina for it and does not
     * have to go backward on its way.
     */
    private static boolean sprints(Dinosaur animal) {
        return BrainUtil.hasMemory(animal, MemoryModuleTypeInit.HUNTING.get())
                && BrainUtil.hasMemory(animal, MemoryModuleType.ATTACK_TARGET)
                && animal.getNavigation().isInProgress()
                && !goesBackward(animal)
                && hasShare(animal, LOW_SHARE);
    }

    /** Whether the last step of an animal went backward. */
    private static boolean goesBackward(Dinosaur animal) {
        return animal.ownMoveControl().ownMove() < 0;
    }

    /**
     * Returns the stamina that a swimmer loses per second. A sprint costs the same whatever its
     * factor is, and it costs that until the animal is back at its calm pace. A way backward is
     * never a sprint, so it costs what a calm swim does.
     *
     * @param animal a swimmer
     * @return the stamina points per second
     */
    public static double drainPerSecond(Dinosaur animal) {
        SpeciesCoreConfig config = NublarConfig.species();
        boolean isSprint = !goesBackward(animal) && (animal.swimFactor() > 1 || sprints(animal));
        return WaterMotion.swimDrainPerSecond(
                DinoNeedsUtils.getMaxStamina(animal),
                config.staminaRunSeconds(),
                config.calmSwimDrainShare(),
                isSprint);
    }

    private static boolean hasShare(Dinosaur animal, double share) {
        return DinoNeedsUtils.getCurrentStamina(animal)
                >= share * DinoNeedsUtils.getMaxStamina(animal);
    }

    // The bank.

    /**
     * Returns whether an animal hunts or fights, with or without a way to its target. Then it does
     * not look for a bank. A hungry hunter wants to hunt all the time, but with an empty stamina
     * bar it starts no hunt ({@link Dinosaur#isHuntingBlocked}), so without a target it is not
     * busy.
     */
    public static boolean isBusy(Dinosaur animal) {
        return BrainUtil.hasMemory(animal, MemoryModuleType.ATTACK_TARGET)
                || BrainUtil.hasMemory(animal, MemoryModuleTypeInit.HUNTING.get())
                        && !DinoNeedsUtils.isExhausted(animal);
    }

    /**
     * Returns whether an animal must get out of the water: it swims, it has less than a third of
     * its stamina, and it does not hunt, fight or climb out already.
     */
    public static boolean needsBank(Dinosaur animal) {
        return swims(animal)
                && !hasShare(animal, LOW_SHARE)
                && !isBusy(animal)
                && !animal.isClimbingOut();
    }

    /** Returns the ticks from a search that found no bank to the next one. */
    public static int bankRetryTicks() {
        return NublarConfig.species().bankRetryTicks();
    }

    /**
     * Looks along 8 bearings for the nearest places where a swimmer can stand or wade ({@link
     * WaterMotion#bankRays}). It plans no way, loads no chunk and reads at most 8 x ceil(radius /
     * 2) block columns.
     *
     * @param animal a swimmer
     * @return the places, the nearest first; at most 8
     */
    public static List<BlockPos> findBanks(Dinosaur animal) {
        BlockPos middle = animal.blockPosition();
        return WaterMotion.bankRays(
                        NublarConfig.species().bankSearchRadius(), new Shore(animal, middle))
                .stream()
                .map(bank ->
                        new BlockPos(
                                middle.getX() + bank.blocksX(),
                                bank.row(),
                                middle.getZ() + bank.blocksZ()))
                .toList();
    }

    /** The block columns round one swimmer, for one search. */
    private static final class Shore implements WaterMotion.BankColumns {
        private final Dinosaur animal;
        private final ServerLevel level;
        private final BlockPos middle;
        private final Predicate<BlockState> readAsAir;
        private final BlockFilter filter;
        private final double height;
        private final double entryDepth;
        private final double exitDepth;

        /** The top of the highest water block at the animal. */
        private final double waterTop;

        /** The highest and the lowest ground on which the animal can stand or wade. */
        private final double highestGround;

        private final double lowestGround;

        Shore(Dinosaur animal, BlockPos middle) {
            this.animal = animal;
            this.level = (ServerLevel) animal.level();
            this.middle = middle;
            this.readAsAir = ThinCover.readAsAir(animal);
            this.filter = animal.blockFilter();
            this.height = BodyMass.heightBlocks(animal);
            BodyProfile body = BodyMass.profile(animal);
            this.entryDepth = body.swimEntryDepth(this.height);
            SpeciesCoreConfig config = NublarConfig.species();
            this.exitDepth =
                    WaterMotion.exitDepth(
                            this.entryDepth,
                            config.exitGapShare(),
                            config.exitGapMinBlocks(),
                            body.waterline() * this.height);
            this.waterTop = animal.waterColumn().waterTopY();
            this.highestGround = this.waterTop + animal.maxUpStep();
            this.lowestGround = this.waterTop - 1 - this.exitDepth;
        }

        @Override
        public boolean isTicking(int blocksX, int blocksZ) {
            return this.level.isPositionEntityTicking(this.middle.offset(blocksX, 0, blocksZ));
        }

        @Override
        public OptionalInt standRow(int blocksX, int blocksZ) {
            BlockPos.MutableBlockPos cell =
                    this.middle.offset(blocksX, 0, blocksZ).mutable().setY(this.highestRow());
            boolean isFree = this.isOpen(cell);
            for (; cell.getY() > this.lowestGround; cell.move(Direction.DOWN)) {
                BlockPos below = cell.below();
                boolean isOpenBelow = this.isOpen(below);
                if (isFree && !isOpenBelow) {
                    return this.canStandOn(below)
                            ? OptionalInt.of(cell.getY())
                            : OptionalInt.empty();
                }
                isFree = isOpenBelow;
            }
            return OptionalInt.empty();
        }

        private int highestRow() {
            return Mth.floor(this.highestGround);
        }

        private boolean isOpen(BlockPos pos) {
            return Double.isNaN(BlockReads.groundTop(this.level, pos, this.filter));
        }

        /**
         * Whether the body has room on a block, on land or in water in which it wades. Dry ground
         * below the highest water block lies behind a wall, as in {@code LedgeSearch}.
         */
        private boolean canStandOn(BlockPos ground) {
            double floor = BlockReads.groundTop(this.level, ground, this.filter);
            double x = ground.getX() + 0.5;
            double z = ground.getZ() + 0.5;
            if (floor > this.highestGround
                    || BlockReads.isFenceLike(this.level, ground)
                    || !LabHatchling.mayGoTo(this.animal, x, z)) {
                return false;
            }
            Vec3 way = new Vec3(x, floor, z).subtract(this.animal.position());
            AABB body = this.animal.getBoundingBox().move(way).deflate(TOUCH);
            return switch (this.modeOn(ground)) {
                // For the hazard test water is one as well.
                case LAND ->
                        floor >= this.waterTop - 1
                                && !BlockReads.touchesHazard(this.level, body, this.filter)
                                && this.hasRoom(body);
                case WADE -> this.hasRoom(body);
                case SWIM, UNSET -> false;
            };
        }

        private boolean hasRoom(AABB body) {
            return BlockReads.isFreeFor(this.level, this.animal, body, this.readAsAir, this.filter);
        }

        /** What the mode of the swimmer becomes when it stands on a block. */
        private Mode modeOn(BlockPos ground) {
            WaterMotion.Column water =
                    WaterProbe.probe(
                            this.level,
                            ground.above(),
                            this.entryDepth,
                            this.height,
                            this.readAsAir,
                            this.filter);
            return WaterMotion.nextMode(
                    Mode.SWIM, water, this.entryDepth, this.exitDepth, true, this.height);
        }
    }
}
