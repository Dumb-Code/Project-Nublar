package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.FoodWay;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BodyFit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;

import java.util.Set;

/**
 * A hungry animal in reach of the feeder its sensor found eats the food of its diet there. Any hungry animal in reach
 * eats, not only one that walked there. An animal on its walk to the feeder ({@link WalkToNearestFeeder}) first ends
 * that walk, so it eats beside the feeder and not at the edge of its reach. It eats in whole rounds of its clip, one
 * item with each bite ({@link RoundMeal}).
 */
public class EatFromMeatFeeder<E extends Dinosaur> extends RoundMeal<E> {
    private static final MemoryTest MEMORY_REQUIREMENTS =
            MemoryTest.builder(2).hasMemory(MemoryModuleTypeInit.HAS_FOUND_FEEDER.get())
                    .hasMemory(MemoryModuleTypeInit.IS_HUNGRY.get());

    /**
     * Eating reach of a body that covers one block column: 2 blocks from the feeder block's centre to the side of the
     * animal's body, so the width of the species does not count against it.
     */
    private static final double REACH_BLOCKS = 2.0D;
    /**
     * What each further block column of the body adds to the reach, in blocks: the walk of a wide body ends farther
     * away. The path search calls the spot beside the feeder reached half the columns of the body before it
     * ({@code FenceAwareNavigation.reachRange}), and a path ends up to half a block before its last place. So the side
     * of a body two columns wide can stay 2.5 blocks from the feeder's centre.
     */
    private static final double REACH_PER_COLUMN = 0.5D;
    /** An animal this near is beside the feeder, and its walk there ends: 1.41 blocks, squared, from the same point. */
    private static final double BESIDE_SQR = 2.0D;

    private DinosaurFeederBlockEntity feeder;

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    /**
     * Whether the animal's body is in eating reach of the feeder at {@code feeder}: 2 blocks for a body one block
     * column wide, 2.5 for two columns, 3 for three, with nothing between them that holds the food back
     * ({@link FoodWay}).
     */
    public static boolean inReach(Dinosaur dinosaur, BlockPos feeder) {
        return inReach(dinosaur, feeder, 0);
    }

    private static boolean inReach(Dinosaur dinosaur, BlockPos feeder, double slack) {
        double reach = reachBlocks(dinosaur) + slack;
        return reaches(dinosaur, feeder, reach * reach);
    }

    /** The eating reach of an animal, from the side of its body to the centre of the block that it eats from. */
    static double reachBlocks(Dinosaur dinosaur) {
        return REACH_BLOCKS + REACH_PER_COLUMN * (BodyFit.cells(dinosaur.bodyBox().width()) - 1);
    }

    /** Whether the animal stands beside the feeder, so that a walk to it has nothing left to do. */
    static boolean isBeside(Dinosaur dinosaur, BlockPos feeder) {
        return reaches(dinosaur, feeder, BESIDE_SQR);
    }

    private static boolean reaches(Dinosaur dinosaur, BlockPos feeder, double reachSqr) {
        return dinosaur.bodyBoxInWorld().distanceToSqr(Vec3.atCenterOf(feeder)) <= reachSqr
                && FoodWay.isFreeToBlock(dinosaur, feeder);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E dinosaur) {
        BlockPos pos = BrainUtil.getMemory(dinosaur, MemoryModuleTypeInit.HAS_FOUND_FEEDER.get());
        if (dinosaur.isInterrupted() || !(level.getBlockEntity(pos) instanceof DinosaurFeederBlockEntity found)) {
            return false;
        }
        this.feeder = found;
        return this.isFoodInReach(dinosaur, 0) && (isBeside(dinosaur, pos) || !isOnWalkTo(dinosaur, pos));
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

    @Override
    boolean isFoodInReach(E dinosaur, double slack) {
        BlockPos pos = this.feeder.getBlockPos();
        return dinosaur.level().getBlockEntity(pos) == this.feeder && this.feeder.holdsFoodFor(dinosaur)
                && inReach(dinosaur, pos, slack);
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
        // An emptied feeder stops showing food; otherwise SetHunting keeps waiting for it and the carnivore keeps
        // walking back to an empty feeder.
        if (this.feeder.isEmpty()) {
            this.feeder.setTexture(false);
        }
    }

    /**
     * Until the clip starts, a walk to the feeder that is over where the animal stands takes the place of any other, as
     * food on the ground and water have it. So the animal stands still, and neither its herd nor a stroll moves it off
     * before it eats. While it eats, it has no walk at all.
     */
    @Override
    protected void tick(E dinosaur) {
        super.tick(dinosaur);
        if (dinosaur.isEating()) {
            BrainUtil.clearMemory(dinosaur, MemoryModuleType.WALK_TARGET);
            return;
        }
        BlockPos spot = WalkToNearestFeeder.standingSpot(this.feeder.getBlockPos(), dinosaur);
        BrainUtil.setMemory(dinosaur, MemoryModuleType.WALK_TARGET,
                new WalkTarget(spot, 1F, spot.distManhattan(dinosaur.blockPosition())));
    }

    @Override
    protected void stop(E dinosaur) {
        super.stop(dinosaur);
        BrainUtil.clearMemory(dinosaur, MemoryModuleType.WALK_TARGET);
    }

    @Override
    void leaveFood(E dinosaur) {
        BrainUtil.clearMemory(dinosaur, MemoryModuleTypeInit.HAS_FOUND_FEEDER.get());
        NeedLook.end(dinosaur, this.feeder.getBlockPos());
    }

}
