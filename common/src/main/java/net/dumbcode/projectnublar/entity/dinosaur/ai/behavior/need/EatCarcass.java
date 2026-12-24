package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need;

import it.unimi.dsi.fastutil.ints.IntArraySet;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.FoodWay;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoAnimationUtils;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.phys.AABB;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * A hungry meat eater walks to the nearest carcass and eats from it (F2.1): one share of its pool
 * per second, until the animal is full or the meat is gone. An animal of any age eats. A meat eater
 * is an animal whose diet holds an item of {@code minecraft:meat}.
 *
 * <p>A meat eater looks for a carcass as soon as it is hungry, and before it hunts. After a walk
 * that did not arrive it can hunt for a while, and then it takes another carcass first.
 *
 * <p>Cost: one entity query per hungry meat eater per second, so it grows in a straight line with
 * their number. The searches spread over the ticks as the animals got hungry, and after a load by
 * the entity id ({@link #waitsForFirstSearch}).
 *
 * @param <E> the animal
 */
public class EatCarcass<E extends Dinosaur> extends ExtendedBehaviour<E> {
    private static final MemoryTest MEMORY_REQUIREMENTS =
            MemoryTest.builder(1).hasMemory(MemoryModuleTypeInit.IS_HUNGRY.get());

    /** The ticks from one search for a carcass to the next. */
    private static final int SEARCH_TICKS = 20;

    /** The ticks from the arrival to the first bite, and from one bite to the next. */
    private static final int BITE_TICKS = 20;

    /**
     * Eating reach, squared: 2 blocks from body to body (start value). With less, a Tyrannosaurus
     * cannot reach a newborn's carcass from every side.
     */
    private static final double REACH_SQR = 4.0;

    private static final float WALK_SPEED = 1F;

    /**
     * A walk that takes longer has failed (start value). A carcass 20 blocks away takes about 150
     * ticks at the base speed of the species.
     */
    private static final int WALK_LIMIT_TICKS = 400;

    /**
     * The least ticks between two walks to the same carcass (start value). Vanilla's walk ends by
     * itself after a while, also when the way is open, and each new one is a path search.
     */
    private static final int NEXT_WALK_TICKS = 20;

    /**
     * The wait after a walk that did not arrive, such as to a carcass behind a fence (start value).
     * The animal can hunt in this time.
     */
    private static final int RETRY_TICKS = 200;

    /**
     * How long the animal prefers another carcass to one that its walk did not reach (start value).
     * Each failed walk starts the time again.
     */
    private static final int AVOID_TICKS = 1_200;

    private final CarcassEntity.MeatDiet diet = new CarcassEntity.MeatDiet();

    /** The ids of the carcasses that a walk did not reach, until {@link #avoidEndTime}. */
    private final IntSet avoided = new IntArraySet();

    private long avoidEndTime;
    private long nextSearchTime;
    private @Nullable CarcassEntity carcass;
    private @Nullable WalkTarget walk;
    private long walkEndTime;
    private long nextWalkTime;
    private boolean eating;
    private long nextBiteTime;

    /** Creates the behaviour of one animal. */
    public EatCarcass() {
        // It ends by shouldKeepRunning, however long the meal takes.
        this.noTimeout();
        this.cooldownFor(animal -> this.walkFailed(animal) ? RETRY_TICKS : 0);
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E animal) {
        long now = level.getGameTime();
        // As with the walks to food and water: a tired swimmer goes to its bank first.
        if (animal.seeksBank() || now < this.nextSearchTime) {
            return false;
        }
        if (waitsForFirstSearch(animal)) {
            // It starts with no carcass, so that no rest and no hunt begins before the search.
            return this.diet.hasMeat(animal);
        }
        this.nextSearchTime = now + SEARCH_TICKS;
        this.carcass = this.diet.hasMeat(animal) ? this.findCarcass(level, animal, now) : null;
        return this.carcass != null;
    }

    /**
     * Whether the first search of an animal still waits: up to 19 ticks after it was loaded or
     * made, by its entity id. Animals that load together would else all search in one tick, and
     * again in one tick of each second. An animal that gets hungry later searches at once.
     */
    private static boolean waitsForFirstSearch(Dinosaur animal) {
        return animal.tickCount < Math.floorMod(-animal.getId(), SEARCH_TICKS);
    }

    @Override
    protected void start(E animal) {
        if (this.carcass == null) {
            return;
        }
        this.eating = false;
        this.walkEndTime = animal.level().getGameTime() + WALK_LIMIT_TICKS;
        if (!inReach(animal, this.carcass)) {
            this.startWalk(animal);
        }
    }

    /**
     * Goes on while the animal is hungry and eats meat, the carcass has some, and a walk to it can
     * still arrive. With no carcass yet it goes on until the first search.
     */
    @Override
    protected boolean shouldKeepRunning(E animal) {
        if (this.carcass == null) {
            return waitsForFirstSearch(animal);
        }
        return this.canEat(animal) && !this.walkFailed(animal);
    }

    @Override
    protected void tick(E animal) {
        if (this.carcass == null) {
            return;
        }
        long now = animal.level().getGameTime();
        if (!inReach(animal, this.carcass)) {
            if (this.eating) {
                // Something pushed the animal or the carcass away.
                this.stopEating(animal);
                this.walkEndTime = now + WALK_LIMIT_TICKS;
                this.startWalk(animal);
            } else if (now >= this.nextWalkTime
                    && !BrainUtil.hasMemory(animal, MemoryModuleType.WALK_TARGET)) {
                this.startWalk(animal);
            }
            return;
        }
        if (!this.eating) {
            this.startEating(animal, now);
        }
        if (now >= this.nextBiteTime) {
            this.nextBiteTime = now + BITE_TICKS;
            DinoNeedsUtils.feedAmount(animal, this.carcass.takeShare());
        }
    }

    @Override
    protected void stop(E animal) {
        if (this.walkFailed(animal)) {
            this.avoided.add(this.carcass.getId());
            this.avoidEndTime = animal.level().getGameTime() + AVOID_TICKS;
        }
        this.stopEating(animal);
        this.clearWalk(animal);
        BrainUtil.clearMemory(animal, MemoryModuleType.LOOK_TARGET);
        this.carcass = null;
    }

    /** A data pack reload can take the meat out of the diet in the middle of a meal. */
    private boolean canEat(E animal) {
        return this.carcass != null
                && hasMeat(this.carcass)
                && this.diet.hasMeat(animal)
                && DinoNeedsUtils.isHungry(animal);
    }

    /**
     * Whether the walk to a carcass that the animal still wants failed: another behaviour sent the
     * animal elsewhere, its last path ended and could not reach the carcass, or it took too long.
     */
    private boolean walkFailed(E animal) {
        if (this.eating || !this.canEat(animal) || inReach(animal, this.carcass)) {
            return false;
        }
        WalkTarget target = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
        boolean isFailed =
                target == null
                        ? BrainUtil.hasMemory(animal, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE)
                        : target != this.walk;
        return isFailed || animal.level().getGameTime() > this.walkEndTime;
    }

    private void startWalk(E animal) {
        this.walk = new WalkTarget(this.carcass, WALK_SPEED, 0);
        this.nextWalkTime = animal.level().getGameTime() + NEXT_WALK_TICKS;
        BrainUtil.setMemory(animal, MemoryModuleType.WALK_TARGET, this.walk);
        BrainUtil.setMemory(
                animal, MemoryModuleType.LOOK_TARGET, new EntityTracker(this.carcass, false));
    }

    /** Clears the walk target, but only the one of this walk. */
    private void clearWalk(E animal) {
        if (this.walk != null
                && BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET) == this.walk) {
            BrainUtil.clearMemory(animal, MemoryModuleType.WALK_TARGET);
        }
        this.walk = null;
    }

    private void startEating(E animal, long now) {
        this.eating = true;
        this.nextBiteTime = now + BITE_TICKS;
        // Also a walk of another behaviour: the animal can be on a stroll when it starts to eat.
        BrainUtil.clearMemory(animal, MemoryModuleType.WALK_TARGET);
        this.walk = null;
        BrainUtil.setMemory(
                animal, MemoryModuleType.LOOK_TARGET, new EntityTracker(this.carcass, false));
        // As the other meals: no hunt starts while the animal eats.
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_EATING.get(), true);
        DinoAnimationUtils.setAnimationState(animal, "eat", true);
    }

    private void stopEating(E animal) {
        if (this.eating) {
            this.eating = false;
            BrainUtil.clearMemory(animal, MemoryModuleTypeInit.IS_EATING.get());
            DinoAnimationUtils.setAnimationState(animal, "eat", false);
        }
    }

    /**
     * Returns the nearest carcass with meat that no walk failed to reach of late. With no other one
     * in range the animal tries those again, the nearest first.
     */
    private @Nullable CarcassEntity findCarcass(ServerLevel level, E animal, long now) {
        List<CarcassEntity> carcasses = carcassesInRange(level, animal);
        if (now >= this.avoidEndTime) {
            this.avoided.clear();
        }
        CarcassEntity nearest = this.nearestNotAvoided(animal, carcasses);
        if (nearest == null && !carcasses.isEmpty()) {
            this.avoided.clear();
            nearest = this.nearestNotAvoided(animal, carcasses);
        }
        return nearest;
    }

    private @Nullable CarcassEntity nearestNotAvoided(E animal, List<CarcassEntity> carcasses) {
        CarcassEntity nearest = null;
        double nearestSqr = Double.MAX_VALUE;
        for (CarcassEntity candidate : carcasses) {
            double distanceSqr = animal.distanceToSqr(candidate);
            if (distanceSqr < nearestSqr && !this.avoided.contains(candidate.getId())) {
                nearest = candidate;
                nearestSqr = distanceSqr;
            }
        }
        return nearest;
    }

    /**
     * Returns whether a carcass with meat lies in the range in which a meat eater looks for one, for
     * an animal that eats meat. It costs one entity query.
     *
     * @param level the level of the animal
     * @param animal the animal
     */
    public static boolean isMeatInRange(ServerLevel level, Dinosaur animal) {
        return new CarcassEntity.MeatDiet().hasMeat(animal)
                && !carcassesInRange(level, animal).isEmpty();
    }

    /** The carcasses with meat near the animal; an alone lab hatchling has only its home. */
    private static List<CarcassEntity> carcassesInRange(ServerLevel level, Dinosaur animal) {
        AABB range = animal.bodyBoxInWorld().inflate(Dinosaur.FOOD_ITEM_RANGE);
        return level.getEntitiesOfClass(
                CarcassEntity.class,
                range,
                carcass ->
                        hasMeat(carcass)
                                && LabHatchling.mayGoTo(animal, carcass.getX(), carcass.getZ()));
    }

    private static boolean hasMeat(CarcassEntity carcass) {
        return !carcass.isRemoved() && carcass.stagesLeft() > 0;
    }

    /** Whether the animal can bite now: the carcass is near, and nothing holds the meat back. */
    private static boolean inReach(Dinosaur animal, CarcassEntity carcass) {
        return animal.bodyBoxInWorld().distanceToSqr(carcass.getBoundingBox()) <= REACH_SQR
                && FoodWay.isFreeToBody(animal, carcass);
    }
}
