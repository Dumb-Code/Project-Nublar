package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.Rest;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.NeedBands;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.NeedBands.Band;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * Works out which rungs of the activity ladder are due for an animal, and writes their gate
 * memories. It runs in the brain tick, after the sensors and before the pick of the rung, so a
 * source that a sensor finds in a tick decides the pick of that tick.
 *
 * <p>The feed rung is due when a need has its opportunity: a thirsty animal knows water, or a
 * hungry one knows food ({@link FoodFinds}). An animal that is down gets up for that only when the
 * need is urgent and it is not worn out ({@link Dinosaur#isWornOut}). While it eats or drinks the
 * rung stays due, so no round is cut.
 *
 * <p>Whoever changes what a gate depends on calls {@link #mark}. Without a mark the gates are
 * worked out again each {@value #REFRESH_TICKS} ticks, so one that was missed costs no more than
 * that.
 *
 * <p>One object per animal, for the server's game thread. It is not saved.
 */
public final class LadderGates {
    /** The ticks from one refresh to the next with no mark. */
    private static final int REFRESH_TICKS = 5;

    /** The share of its bar below which a need is urgent. L8 takes it from the rules. */
    private static final double URGENT_BELOW = 0.25;

    private final Dinosaur animal;

    /** The next brain tick works the gates out. A new animal has none yet. */
    private boolean isMarked = true;

    /** The count of {@link RuleReloads} at the last refresh. */
    private int reloads;

    /**
     * Makes the gates of an animal. None is open before the first refresh.
     *
     * @param animal the animal, on the server
     */
    public LadderGates(Dinosaur animal) {
        this.animal = animal;
    }

    /** Notes that something changed on which a gate depends: the next brain tick works them out. */
    public void mark() {
        this.isMarked = true;
    }

    /**
     * Works the gates out again when the animal is marked, when a data pack or the config has
     * changed, when a look for a plant waits for room, and else in its own tick of each {@value
     * #REFRESH_TICKS}. Call it once in each brain tick, before the pick of the rung. It makes no
     * object, unless a search runs.
     */
    public void refresh(ServerLevel level, long now) {
        int reloadsNow = RuleReloads.count();
        boolean isDue =
                this.isMarked
                        || this.reloads != reloadsNow
                        || Math.floorMod(now + this.animal.getId(), REFRESH_TICKS) == 0;
        if (!isDue) {
            return;
        }
        this.reloads = reloadsNow;
        this.write(MemoryModuleTypeInit.FEED_DUE.get(), this.isFeedDue(level, now));
        // A look for a plant that found no room is asked again in the next tick. A find of now has
        // counted already.
        this.isMarked = this.animal.foodFinds().foundNoRoom(now);
    }

    /** It asks the memory itself and keeps no copy: a loaded brain has none of the gates. */
    private void write(MemoryModuleType<Boolean> gate, boolean isDue) {
        if (BrainUtil.hasMemory(this.animal, gate) == isDue) {
            return;
        }
        if (isDue) {
            BrainUtil.setMemory(this.animal, gate, true);
        } else {
            BrainUtil.clearMemory(this.animal, gate);
        }
    }

    // Water and food.

    private boolean isFeedDue(ServerLevel level, long now) {
        FoodFinds finds = this.animal.foodFinds();
        boolean isHungry = DinoNeedsUtils.isHungry(this.animal);
        if (!isHungry) {
            finds.forget();
        }
        if (BrainUtil.hasMemory(this.animal, MemoryModuleTypeInit.IS_EATING.get())
                || BrainUtil.hasMemory(this.animal, MemoryModuleTypeInit.IS_DRINKING.get())) {
            return true;
        }
        boolean isDown = Rest.isDown(this.animal);
        if (isDown && this.animal.isWornOut()) {
            return false;
        }
        // The need comes before its source, because a source can cost a search.
        return BrainUtil.hasMemory(this.animal, MemoryModuleTypeInit.IS_THIRSTY.get())
                        && (!isDown || isUrgent(this.thirstBand()))
                        && finds.usableWater(level) != null
                || isHungry
                        && (!isDown || isUrgent(this.hungerBand()))
                        && finds.hasFoodSource(level, now);
    }

    private Band thirstBand() {
        return NeedBands.of(
                DinoNeedsUtils.getCurrentThirst(this.animal),
                DinoNeedsUtils.getMaxThirst(this.animal),
                this.animal.getSpeciesData().carriedOver().uncomfortableThreshold(),
                URGENT_BELOW);
    }

    private Band hungerBand() {
        return NeedBands.of(
                DinoNeedsUtils.getCurrentHunger(this.animal),
                DinoNeedsUtils.getMaxHunger(this.animal),
                DinoNeedsUtils.WANTS_FOOD_BELOW,
                URGENT_BELOW);
    }

    private static boolean isUrgent(Band band) {
        return band == Band.URGENT || band == Band.HARMFUL;
    }
}
