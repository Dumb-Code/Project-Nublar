package net.dumbcode.projectnublar.entity.dinosaur;

import it.unimi.dsi.fastutil.ints.IntArraySet;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.api.dinosaur.DinoActivity;
import net.dumbcode.projectnublar.api.dinosaur.DinoDietData;
import net.dumbcode.projectnublar.api.dinosaur.PlantFood;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WaterSpots;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need.EatCarcass;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.Drink;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.Eat;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.EatFromMeatFeeder;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.GrazeScan;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.Rest;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * What an animal knows that it can drink or eat now. This is the one place that says which water,
 * feeder, item, carcass and plant is usable: the gate of the feed rung ({@link LadderGates}), the
 * walks and the meals all ask it.
 *
 * <p>Water, feeders and items come from the sensors. For a carcass and for a plant the animal
 * searches here, as soon as somebody asks and the time for a search has come. A search runs once
 * per period, whoever asks, also for an animal that is down. It writes no walk and no look.
 *
 * <p>Cost: one entity query per {@value #CARCASS_TICKS} ticks for a hungry meat eater, and one look
 * ({@link GrazeScan#look}) per {@value #PLANT_TICKS} ticks for a hungry plant eater. An ask between
 * two searches makes no object but the place above a plant that is a block of the ground.
 *
 * <p>One object per animal, for the server's game thread. It is not saved.
 */
public final class FoodFinds {
    /** The ticks from one search for a carcass to the next. */
    public static final int CARCASS_TICKS = 20;

    /** The ticks from one look for a plant to the next. */
    public static final int PLANT_TICKS = 40;

    /**
     * The wait after a walk that did not arrive, such as to a carcass behind a fence (start value).
     * The animal can hunt in this time.
     */
    private static final int CARCASS_RETRY_TICKS = 200;

    /**
     * How long the animal prefers another carcass to one that its walk did not reach (start value).
     * Each failed walk starts the time again.
     */
    private static final int CARCASS_AVOID_TICKS = 1_200;

    /** A time that is not set: nobody has asked for this search yet. */
    private static final long NOT_SET = Long.MIN_VALUE;

    private final Dinosaur animal;

    /** The game time from which a search for a carcass is due. */
    private long nextCarcassTime = NOT_SET;

    private boolean hasSearchedCarcass;
    private @Nullable CarcassEntity carcass;

    /** The last prey, from its death until the animal has looked for what it left. */
    private @Nullable LivingEntity deadPrey;

    /** The ids of the carcasses that a walk did not reach, until {@link #avoidEndTime}. */
    private final IntSet avoided = new IntArraySet();

    private long avoidEndTime;

    /** The game time from which a look for a plant is due. */
    private long nextPlantTime = NOT_SET;

    private @Nullable PlantFind plant;

    /** The animal goes to its carcass or its plant now, or eats its carcass. */
    private boolean isOnItsWay;

    /**
     * The looks since the last bite of a first choice that gave the animal nothing. A walk to a
     * plant with no way counts as up to three ({@link GrazeScan#looksInAWalk}).
     */
    private int emptyScans;

    /**
     * A plant that an animal found.
     *
     * @param pos its place
     * @param food the food that it is for the animal
     */
    public record PlantFind(BlockPos pos, PlantFood food) {}

    /**
     * Makes the finds of an animal, with none yet.
     *
     * @param animal the animal, on the server
     */
    public FoodFinds(Dinosaur animal) {
        this.animal = animal;
    }

    // What is usable.

    /**
     * Returns the water that the animal can go to or drink from: the spot that it remembers, or
     * else the water in which a thirsty one wades or swims. Null for none.
     */
    public @Nullable BlockPos usableWater(ServerLevel level) {
        BlockPos spot = this.animal.remembered(MemoryModuleTypeInit.HAS_FOUND_WATER.get());
        if (spot != null && this.isUsableWater(level, spot, level.getGameTime())) {
            return spot;
        }
        return DinoNeedsUtils.isThirsty(this.animal) ? Drink.waterAround(this.animal) : null;
    }

    /** Returns whether a spot is water in loaded land that the animal did not fail to get to. */
    public boolean isUsableWater(ServerLevel level, BlockPos spot, long now) {
        return WaterSpots.isWater(level, spot)
                && !this.animal.failedGoals().isFailedWater(spot, now);
    }

    /** Returns the feeder that the animal remembers, or null when it is not usable. */
    public @Nullable BlockPos usableFeeder(ServerLevel level, long now) {
        BlockPos feeder = this.animal.remembered(MemoryModuleTypeInit.HAS_FOUND_FEEDER.get());
        return feeder != null && this.isUsableFeeder(level, feeder, now) ? feeder : null;
    }

    /**
     * Returns whether a feeder is open, holds food of the animal's diet and is not one that the
     * animal could not get to. Plants in a feeder are no food for a meat eater. It loads no chunk.
     */
    public boolean isUsableFeeder(ServerLevel level, BlockPos feeder, long now) {
        return !this.animal.failedGoals().isFailedFeeder(feeder, now)
                && EatFromMeatFeeder.feeds(level, feeder, this.animal);
    }

    /** Returns the food on the ground that the animal remembers, or null when it is not usable. */
    public @Nullable ItemEntity usableItem(long now) {
        ItemEntity item = this.animal.remembered(MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM);
        return item != null && this.isUsableItem(item, now) ? item : null;
    }

    /**
     * Returns whether an item lies there still and the animal wants it: it is food of its diet that
     * it did not fail to get to, and for a lone lab hatchling it lies inside its home.
     */
    public boolean isUsableItem(ItemEntity item, long now) {
        return item.isAlive()
                && this.animal.isFood(item.getItem())
                && !this.animal.failedGoals().isFailedItem(item, now)
                && LabHatchling.mayGoTo(this.animal, item.getX(), item.getZ());
    }

    /**
     * Returns whether a carcass has meat for the animal: no walk failed to reach it of late, and
     * for a lone lab hatchling it lies inside its home.
     */
    public boolean isUsableCarcass(CarcassEntity carcass) {
        return hasMeat(carcass)
                && !this.avoided.contains(carcass.getId())
                && LabHatchling.mayGoTo(this.animal, carcass.getX(), carcass.getZ());
    }

    /**
     * Returns whether a plant still stands, in loaded land, and the animal did not fail to get to
     * it. Another animal can eat it first. A block of the ground that a fence or another block
     * shuts from above is no food, as in a look ({@link GrazeScan#look}).
     */
    public boolean isUsablePlant(ServerLevel level, PlantFind find, long now) {
        BlockPos pos = find.pos();
        if (!level.isLoaded(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        return state.is(find.food().blocks())
                && !this.isShut(level, pos, state)
                && !this.animal.failedGoals().isFailedPlant(pos, now)
                && LabHatchling.mayGoTo(this.animal, pos.getX() + 0.5, pos.getZ() + 0.5);
    }

    private boolean isShut(ServerLevel level, BlockPos pos, BlockState state) {
        if (!ActReach.isEatenFromAbove(this.animal, pos, state)) {
            return false;
        }
        BlockPos above = pos.above();
        return ActReach.isShutBy(
                level, above, level.getBlockState(above), this.animal.blockFilter());
    }

    /**
     * Returns whether the animal knows water to which it can get. One that rides walks nowhere, so
     * only water in its reach counts.
     */
    boolean hasWaterSource(ServerLevel level) {
        BlockPos water = this.usableWater(level);
        return water != null && (!this.animal.isPassenger() || Drink.inReach(this.animal, water));
    }

    /**
     * Returns whether the animal knows something that it can eat and to which it can get, in the
     * order in which it prefers it. It can run a search ({@link #carcass}, {@link #plant}).
     */
    public boolean hasFoodSource(ServerLevel level, long now) {
        if (this.animal.isPassenger()) {
            return this.hasFoodInReach(level, now);
        }
        return this.usableItem(now) != null
                || this.usableFeeder(level, now) != null
                || this.carcass(level, now) != null
                || this.plant(level, now) != null;
    }

    /** What an animal that rides can eat from its seat. A meal of plants begins with a walk. */
    private boolean hasFoodInReach(ServerLevel level, long now) {
        ItemEntity item = this.usableItem(now);
        if (item != null && Eat.inReach(this.animal, item)) {
            return true;
        }
        BlockPos feeder = this.usableFeeder(level, now);
        if (feeder != null && EatFromMeatFeeder.inReach(this.animal, feeder)) {
            return true;
        }
        CarcassEntity found = this.carcass(level, now);
        return found != null && EatCarcass.inReach(this.animal, found);
    }

    // The search for a carcass.

    /**
     * Returns the carcass that the animal found last, or null for none that is usable and for an
     * animal that eats no meat. It searches first when a search is due ({@link #maySearch}).
     */
    public @Nullable CarcassEntity carcass(ServerLevel level, long now) {
        if (!this.animal.eatsMeat()) {
            return null;
        }
        if (this.nextCarcassTime == NOT_SET) {
            this.nextCarcassTime = now + this.ticksToFirstCarcassSearch();
        }
        if (now >= this.nextCarcassTime && this.maySearch()) {
            this.nextCarcassTime = nextTime(this.nextCarcassTime, CARCASS_TICKS, now);
            this.hasSearchedCarcass = true;
            CarcassEntity found = this.findCarcass(level, now);
            if (!this.hasUsableCarcass() || !this.keepsOlderFind(found != null)) {
                this.setCarcass(found);
            }
        }
        return this.hasUsableCarcass() ? this.carcass : null;
    }

    private boolean hasUsableCarcass() {
        return this.carcass != null && this.isUsableCarcass(this.carcass);
    }

    /**
     * Returns the ticks that the first search of an animal still waits: it comes up to 19 ticks
     * after the animal was loaded or made, by its entity id. Animals that load together would else
     * all search in one tick, and again in one tick of each second. An animal that gets hungry
     * later searches at once.
     */
    private int ticksToFirstCarcassSearch() {
        int phase = Math.floorMod(-this.animal.getId(), CARCASS_TICKS);
        return Math.max(0, phase - this.animal.tickCount);
    }

    /**
     * Returns whether a hungry meat eater that is up has not searched for a carcass yet, since it
     * was loaded or made. No rest and no hunt begins before that search.
     */
    public boolean waitsForFirstCarcassSearch() {
        return !this.hasSearchedCarcass && this.mayEatMeatNow();
    }

    /**
     * Whether the animal would eat meat that it finds before it does anything else. One that has to
     * rest from a swim would not ({@link SwimEffort#restsBeforeItEats}), and nobody searches for
     * it, so its rest must not wait for a search.
     */
    private boolean mayEatMeatNow() {
        return !Rest.isDown(this.animal)
                && !SwimEffort.restsBeforeItEats(this.animal)
                && DinoNeedsUtils.isHungry(this.animal)
                && this.animal.eatsMeat();
    }

    // What a prey leaves.

    /**
     * Notes that the prey of a hunt has died, whoever killed it. Until the animal has looked for
     * what the prey left, it does not lie down ({@link #looksForWhatItsPreyLeft}).
     */
    void preyDied(LivingEntity prey) {
        this.deadPrey = prey;
        this.animal.ladderGates().mark();
    }

    /**
     * Notes that the sensor has just looked for items. A prey drops its meat when it dies, and a
     * dinosaur leaves its carcass when its body goes. So in the first of these looks after that
     * there is all that the prey left: the animal searches for a carcass in this tick too, and then
     * it waits no more.
     */
    void itemsScanned(ServerLevel level, long now) {
        if (this.deadPrey != null && isBodyGone(level, this.deadPrey)) {
            this.deadPrey = null;
            this.nextCarcassTime = now;
        }
    }

    /** Where no entity ticks, a dead body stays for good. */
    private static boolean isBodyGone(ServerLevel level, LivingEntity dead) {
        return dead.isRemoved() || !level.isPositionEntityTicking(dead.blockPosition());
    }

    /**
     * Returns whether a hungry meat eater that is up has still to look for what its last prey left.
     * It waits for the body to go, 20 ticks or the death clip of a dinosaur, and then for the next
     * look for items, up to {@value #CARCASS_TICKS} ticks.
     */
    public boolean looksForWhatItsPreyLeft() {
        return this.deadPrey != null && this.mayEatMeatNow();
    }

    /**
     * Notes that a walk to a carcass did not arrive. For a while the animal looks for none, and
     * then it takes another one first.
     */
    public void carcassFailed(CarcassEntity carcass, long now) {
        this.avoided.add(carcass.getId());
        this.avoidEndTime = now + CARCASS_AVOID_TICKS;
        this.nextCarcassTime = now + CARCASS_RETRY_TICKS;
        this.setCarcass(null);
    }

    /**
     * Returns the nearest carcass with meat that no walk failed to reach of late. With no other one
     * in range the animal tries those again, the nearest first.
     */
    private @Nullable CarcassEntity findCarcass(ServerLevel level, long now) {
        List<CarcassEntity> carcasses = this.carcassesInRange(level);
        if (now >= this.avoidEndTime) {
            this.avoided.clear();
        }
        CarcassEntity nearest = this.nearestNotAvoided(carcasses);
        if (nearest == null && !carcasses.isEmpty()) {
            this.avoided.clear();
            nearest = this.nearestNotAvoided(carcasses);
        }
        return nearest;
    }

    private @Nullable CarcassEntity nearestNotAvoided(List<CarcassEntity> carcasses) {
        CarcassEntity nearest = null;
        double nearestSqr = Double.MAX_VALUE;
        for (CarcassEntity candidate : carcasses) {
            double distanceSqr = this.animal.distanceToSqr(candidate);
            if (distanceSqr < nearestSqr && !this.avoided.contains(candidate.getId())) {
                nearest = candidate;
                nearestSqr = distanceSqr;
            }
        }
        return nearest;
    }

    /** The carcasses with meat near the animal; a lone lab hatchling has only its home. */
    private List<CarcassEntity> carcassesInRange(ServerLevel level) {
        AABB range = this.animal.bodyBoxInWorld().inflate(Dinosaur.FOOD_ITEM_RANGE);
        return level.getEntitiesOfClass(
                CarcassEntity.class,
                range,
                carcass ->
                        hasMeat(carcass)
                                && LabHatchling.mayGoTo(
                                        this.animal, carcass.getX(), carcass.getZ()));
    }

    private static boolean hasMeat(CarcassEntity carcass) {
        return !carcass.isRemoved() && carcass.stagesLeft() > 0;
    }

    private void setCarcass(@Nullable CarcassEntity found) {
        if (this.carcass != found) {
            this.carcass = found;
            this.animal.ladderGates().mark();
        }
    }

    // The look for a plant.

    /**
     * Returns whether the animal takes a plant where it grows: its diet names one, it has no usable
     * item and no usable feeder, which come first, and it is on no hunt.
     */
    public boolean mayGraze(ServerLevel level, long now) {
        DinoDietData diet = this.animal.getDinoDiet();
        return diet != null
                && !diet.foodBlocks().isEmpty()
                && !BrainUtil.hasMemory(this.animal, MemoryModuleTypeInit.HUNTING.get())
                && this.usableItem(now) == null
                && this.usableFeeder(level, now) == null;
    }

    /**
     * Returns the plant that the animal found last, or null for none that is usable and for an
     * animal that grazes not now ({@link #mayGraze}). It looks first when a look is due. All
     * animals of a level share the reads of one tick, so a look can wait for room. It stays due,
     * and the gates of the animal ask for it again in the next tick.
     */
    public @Nullable PlantFind plant(ServerLevel level, long now) {
        if (!this.mayGraze(level, now)) {
            return null;
        }
        if (this.nextPlantTime == NOT_SET) {
            // A tick of its own for each animal of a herd.
            this.nextPlantTime = now + Math.floorMod(-(now + this.animal.getId()), PLANT_TICKS);
        }
        if (now >= this.nextPlantTime && this.maySearch()) {
            this.lookForPlant(level, now);
        }
        return this.hasUsablePlant(level, now) ? this.plant : null;
    }

    private void lookForPlant(ServerLevel level, long now) {
        GrazeScan.Look look = GrazeScan.look(level, this.animal, this.emptyScans);
        if (!look.hasRun()) {
            this.animal.ladderGates().mark();
            return;
        }
        this.nextPlantTime = nextTime(this.nextPlantTime, PLANT_TICKS, now);
        boolean hasFound = look.find() != null;
        boolean hasUsablePlant = this.hasUsablePlant(level, now);
        if (!hasFound && !hasUsablePlant) {
            this.emptyScans++;
        }
        if (!hasUsablePlant || !this.keepsOlderFind(hasFound)) {
            this.setPlant(look.find());
        }
    }

    private boolean hasUsablePlant(ServerLevel level, long now) {
        return this.plant != null && this.isUsablePlant(level, this.plant, now);
    }

    /**
     * Notes that a walk to a plant found no way there. It counts as some looks for nothing, which
     * can change what the animal eats, so the next look decides anew.
     *
     * @param pos the plant
     * @param walkTicks how long the animal tried
     * @param now the game time
     */
    public void plantFailed(BlockPos pos, long walkTicks, long now) {
        this.animal.failedGoals().addPlant(pos, now);
        this.emptyScans += GrazeScan.looksInAWalk(walkTicks);
        this.setPlant(null);
    }

    /**
     * Notes a bite of a plant. Only one of its first choice sets the looks for nothing back,
     * because the animal can see leaves behind a fence all the time.
     */
    public void plantEaten(PlantFood food) {
        if (food.afterEmptyScans() == 0) {
            this.emptyScans = 0;
        }
    }

    private void setPlant(@Nullable PlantFind found) {
        if (!Objects.equals(this.plant, found)) {
            this.plant = found;
            this.animal.ladderGates().mark();
        }
    }

    // Both searches.

    /**
     * Returns whether a search that is due may run. One of an animal in a fight would be for
     * nothing, because the fight is the higher rung. It stays due until the fight is over.
     */
    private boolean maySearch() {
        return !BrainUtil.hasMemory(this.animal, MemoryModuleType.ATTACK_TARGET);
    }

    /**
     * Notes whether the animal goes to its carcass or its plant, or eats its carcass. Until that
     * ends no search puts another one in the place of a find that is still usable. Else the animal
     * would stop on its way to a good one when somebody eats the other.
     */
    public void setOnItsWay(boolean isOnItsWay) {
        this.isOnItsWay = isOnItsWay;
    }

    /**
     * Returns whether an older find that is still usable stays after a search. On its way there the
     * animal looks at no other one. Else a new find is as good or better, and a search for nothing
     * leaves the older one: an animal that goes to food can come out of the range of the search,
     * and a look reads only some columns. One that does something else has lost sight of it.
     *
     * @param hasFoundOther whether the search found something
     */
    private boolean keepsOlderFind(boolean hasFoundOther) {
        return this.isOnItsWay || (!hasFoundOther && this.animal.activity() == DinoActivity.FEED);
    }

    /** One period after the time that was due, so a search that comes late shifts no other. */
    private static long nextTime(long due, int period, long now) {
        return Math.max(due + period, now + 1);
    }

    /** Forgets the carcass and the plant of an animal that is no longer hungry. */
    void forget() {
        this.carcass = null;
        this.plant = null;
    }

    /** Returns the game time from which the next search for a carcass is due, for the tests. */
    public long nextCarcassTime() {
        return this.nextCarcassTime;
    }

    /** Returns the game time from which the next look for a plant is due, for the tests. */
    public long nextPlantTime() {
        return this.nextPlantTime;
    }
}
