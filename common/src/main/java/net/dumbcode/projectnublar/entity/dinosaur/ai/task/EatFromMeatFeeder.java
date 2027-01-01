package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach.Aim;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.FoodFinds;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;

import java.util.Set;

/**
 * A hungry animal in reach of the feeder its sensor found eats the food of its diet there, while the lid is open
 * ({@link FoodFinds#usableFeeder}). Any hungry animal in reach eats, not only one that walked there. An animal on its
 * walk to the feeder ({@link WalkToNearestFeeder}) first ends that walk, so it eats beside the feeder and not at the
 * edge of its reach. It eats in whole rounds of its clip, one item with each bite ({@link RoundMeal}).
 */
public class EatFromMeatFeeder<E extends Dinosaur> extends RoundMeal<E> {
    private static final MemoryTest MEMORY_REQUIREMENTS =
            MemoryTest.builder(2).hasMemory(MemoryModuleTypeInit.HAS_FOUND_FEEDER.get())
                    .hasMemory(MemoryModuleTypeInit.IS_HUNGRY.get());

    private DinosaurFeederBlockEntity feeder;

    /**
     * Makes the meal.
     *
     * @param home the activity that it belongs to
     */
    public EatFromMeatFeeder(Activity home) {
        super(home);
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    /**
     * Whether the block at {@code pos} is a feeder in loaded land that is open and holds food of the animal's diet. It
     * loads no chunk.
     */
    public static boolean feeds(Level level, BlockPos pos, Dinosaur dinosaur) {
        return level.isLoaded(pos)
                && level.getBlockEntity(pos) instanceof DinosaurFeederBlockEntity feeder
                && feeder.shouldDisplayFood
                && feeder.holdsFoodFor(dinosaur);
    }

    /**
     * Whether the animal can eat from the feeder at {@code feeder} where it stands ({@link
     * ActReach#canAct}): 2 blocks for a body one block column wide, 2.5 for two columns, 3 for
     * three. It makes a new aim on every call.
     */
    public static boolean inReach(Dinosaur dinosaur, BlockPos feeder) {
        return ActReach.canAct(dinosaur, aimOf(feeder));
    }

    /** Returns the feeder as the aim of an animal that begins to eat there. */
    static Aim aimOf(BlockPos feeder) {
        return new Aim(
                Vec3.atCenterOf(feeder),
                (animal, feet) -> isNear(animal, feet, feeder, 0),
                ActReach.HALF_ANGLE);
    }

    private static boolean isNear(Dinosaur dinosaur, Vec3 feet, BlockPos feeder, double slack) {
        double reach = ActReach.foodBlocks(dinosaur) + slack;
        AABB body = dinosaur.bodyBox().makeBoundingBox(feet);
        return body.distanceToSqr(Vec3.atCenterOf(feeder)) <= reach * reach;
    }

    /**
     * Whether the animal stands where it can eat, so that a walk to the feeder has nothing left to
     * do.
     *
     * @param feeder the feeder ({@link #aimOf})
     */
    static boolean standsAt(Dinosaur dinosaur, Aim feeder) {
        return dinosaur.standsOrIsInWater() && ActReach.canAct(dinosaur, feeder);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E dinosaur) {
        BlockPos pos = dinosaur.foodFinds().usableFeeder(level, level.getGameTime());
        if (pos == null || dinosaur.isInterrupted()
                || !(level.getBlockEntity(pos) instanceof DinosaurFeederBlockEntity found)) {
            return false;
        }
        if (this.feeder != found) {
            this.feeder = found;
            this.setAim(Vec3.atCenterOf(pos), slack -> (animal, feet) -> isNear(animal, feet, pos, slack));
        }
        return this.canBegin(dinosaur)
                && (standsAt(dinosaur, this.firstAim()) || !isOnWalkTo(dinosaur, pos));
    }

    /** Whether the animal is on its walk to this feeder, which goes to a block beside it. */
    private static boolean isOnWalkTo(Dinosaur dinosaur, BlockPos feeder) {
        WalkTarget walk = BrainUtil.getMemory(dinosaur, MemoryModuleType.WALK_TARGET);
        return walk != null && walk.getTarget().currentBlockPosition().distManhattan(feeder) == 1;
    }

    @Override
    BlockPos foodPos() {
        return this.feeder.getBlockPos();
    }

    /** A shut feeder feeds nobody: the lid can shut in the middle of a meal. */
    @Override
    boolean isFoodThere(E dinosaur) {
        return feeds(dinosaur.level(), this.feeder.getBlockPos(), dinosaur) && !this.feeder.isRemoved();
    }

    /**
     * Eats one item of the first feeder slot that holds food in the animal's diet. The diet is keyed by item
     * description id; the old check looked items up by stack, which never matched, so a feeder visit fed nothing (the
     * same on 1.20.1).
     */
    @Override
    void eatPiece(E dinosaur) {
        for (int slot = 0; slot < this.feeder.getContainerSize(); slot++) {
            String food = this.feeder.getItem(slot).getItem().getDescriptionId();
            if (DinoNeedsUtils.inDiet(dinosaur.getDinoDiet(), food)) {
                DinoNeedsUtils.feed(dinosaur, food);
                this.feeder.removeItem(slot, 1);
                break;
            }
        }
        // An emptied feeder stops showing food: its lid shuts.
        if (this.feeder.isEmpty()) {
            this.feeder.setTexture(false);
        }
    }

    /**
     * Until the clip starts, a walk to the feeder that is over where the animal stands takes the place of any other, as
     * food on the ground and water have it. So the animal stands still, and no stroll moves it off before it eats.
     * While it eats, it has no walk at all.
     */
    @Override
    protected void tick(E dinosaur) {
        super.tick(dinosaur);
        if (this.hasClipBegun()) {
            BrainUtil.clearMemory(dinosaur, MemoryModuleType.WALK_TARGET);
            return;
        }
        BlockPos spot = WalkToNearestFeeder.standingSpot(this.feeder.getBlockPos(), dinosaur);
        HeldPlace.hold(dinosaur, this.owner, new BlockPosTracker(spot));
    }

    @Override
    void leaveFood(E dinosaur) {
        BrainUtil.clearMemory(dinosaur, MemoryModuleTypeInit.HAS_FOUND_FEEDER.get());
        dinosaur.endWalk(this.owner);
    }

}
