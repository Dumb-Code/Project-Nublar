package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.api.dinosaur.DinoActivity;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesCapabilities;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesCapabilities.Capability;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need.SoloHuntingBehaviour;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.Rest;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.NeedBands.Band;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * Works out which rungs of the activity ladder are due for an animal, and writes their gate
 * memories. It runs in the brain tick, after the sensors and before the pick of the rung, so a
 * source that a sensor finds in a tick decides the pick of that tick.
 *
 * <p>The feed rung is due when a need has its opportunity: a thirsty animal knows water, or a
 * hungry one knows food ({@link FoodFinds}). An animal that is down gets up for that only when the
 * need is urgent and it is not worn out ({@link Dinosaur#isWornOut}). One that is tired from a swim
 * goes to no food before it has rested. While an animal eats or drinks the rung stays due, so no
 * round is cut.
 *
 * <p>The hunt rung is due for a hungry hunter that knows nothing to eat and to drink for its needs.
 * In its sleep window it is due only when its hunger is urgent, or when prey is close: then it gets
 * up for that prey ({@link #closePrey}). The rest rung is due by the rule of {@link
 * Rest#isRestTime}, but not before a hungry hunter has looked for what its last prey left. The
 * order of the rungs does the rest: who knows a source feeds, and who is tired hunts nothing and
 * rests.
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

    /** A time that is not set: no sensor has looked for animals yet. */
    private static final long NOT_SET = Long.MIN_VALUE;

    private final Dinosaur animal;

    /** The next brain tick works the gates out. A new animal has none yet. */
    private boolean isMarked = true;

    /** The count of {@link RuleReloads} at the last refresh. */
    private int reloads;

    /** The game time of the last scan of the sensor for the animals near by. */
    private long nearbyScanTime = NOT_SET;

    /** The prey for which the animal gets up in its sleep window; null for none. */
    private @Nullable LivingEntity closePrey;

    /** The wish to hunt is there for the close prey only, so it goes with that prey. */
    private boolean hasWishForClosePrey;

    /** What gates opened for, until the brain has picked its rung ({@link #nameSubject}). */
    private final Map<DinoActivity, RungChange.Subject> subjects =
            new EnumMap<>(DinoActivity.class);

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
     * Notes that the sensor has just listed the animals near by, the nearest first, and marks the
     * gates. Later the animals have moved, so a close prey is picked in this tick only.
     */
    void markNearbyScan(long now) {
        this.nearbyScanTime = now;
        this.mark();
    }

    /**
     * Works the gates out again when the animal is marked, when a data pack or the config has
     * changed, and else in its own tick of each {@value #REFRESH_TICKS}. Call it once in each brain
     * tick, before the pick of the rung. It makes no object, unless a search runs, the animal rides
     * or a gate opens for something that it names.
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
        // First, because a mark of now is for the next tick: a look for a plant can wait for room.
        this.isMarked = false;
        this.write(MemoryModuleTypeInit.FEED_DUE.get(), this.isFeedDue(level, now));
        this.write(MemoryModuleTypeInit.HUNT_DUE.get(), this.isHuntDue(level, now));
        this.write(MemoryModuleTypeInit.REST_DUE.get(), this.isRestDue());
    }

    /** It asks the memory itself and keeps no copy: a loaded brain has none of the gates. */
    private void write(MemoryModuleType<Boolean> flag, boolean isSet) {
        if (this.has(flag) == isSet) {
            return;
        }
        if (isSet) {
            BrainUtil.setMemory(this.animal, flag, true);
        } else {
            BrainUtil.clearMemory(this.animal, flag);
        }
    }

    private boolean has(MemoryModuleType<?> memory) {
        return BrainUtil.hasMemory(this.animal, memory);
    }

    /**
     * Says what the gate of a rung opens for. Who opens a gate may call it in the same moment: when
     * the brain takes that rung at its next pick, the Debug Stick names the subject ({@link
     * Dinosaur#lastChange}). After that pick the subject is forgotten, whatever rung it was.
     *
     * @param rung the rung whose gate opens
     * @param subject the entity or the block
     */
    public void nameSubject(DinoActivity rung, RungChange.Subject subject) {
        this.subjects.put(rung, subject);
    }

    /**
     * Returns what the gate of a rung has just opened for, or null when nobody said so. The gate of
     * the fight is the attack target itself.
     */
    @Nullable
    RungChange.Subject subjectOf(DinoActivity rung) {
        if (rung != DinoActivity.FIGHT) {
            return this.subjects.get(rung);
        }
        LivingEntity target = this.animal.remembered(MemoryModuleType.ATTACK_TARGET);
        return target == null ? null : RungChange.Subject.of(target);
    }

    /** The brain has picked its rung: the next pick has subjects of its own. */
    void forgetSubjects() {
        if (!this.subjects.isEmpty()) {
            this.subjects.clear();
        }
    }

    // Water and food.

    private boolean isFeedDue(ServerLevel level, long now) {
        FoodFinds finds = this.animal.foodFinds();
        boolean isHungry = DinoNeedsUtils.isHungry(this.animal);
        if (!isHungry) {
            finds.forget();
        }
        if (this.isAtItsMeal()) {
            return true;
        }
        boolean isDown = Rest.isDown(this.animal);
        if (isDown && this.animal.isWornOut()) {
            return false;
        }
        // The need comes before its source, because a source can cost a search.
        if (this.has(MemoryModuleTypeInit.IS_THIRSTY.get())
                && (!isDown || isUrgent(this.animal.thirstBand()))
                && finds.hasWaterSource(level)) {
            this.nameWater(level);
            return true;
        }
        return isHungry
                && (!isDown || isUrgent(this.animal.hungerBand()))
                && !SwimEffort.restsBeforeItEats(this.animal)
                && finds.hasFoodSource(level, now);
    }

    /** Names the water that opens the gate of the feed rung. */
    private void nameWater(ServerLevel level) {
        if (this.has(MemoryModuleTypeInit.FEED_DUE.get())) {
            return;
        }
        BlockPos water = this.animal.foodFinds().usableWater(level);
        if (water != null) {
            this.nameSubject(DinoActivity.FEED, RungChange.Subject.of(level, water));
        }
    }

    private boolean isAtItsMeal() {
        return this.has(MemoryModuleTypeInit.IS_EATING.get())
                || this.has(MemoryModuleTypeInit.IS_DRINKING.get());
    }

    private static boolean isUrgent(Band band) {
        return band == Band.URGENT || band == Band.HARMFUL;
    }

    // The hunt.

    /**
     * Returns the prey for which the animal gets up, or got up, in its sleep window, or null for
     * none. It is the only prey of that hunt, and the animal looks for no other. It stays until the
     * chase is over.
     */
    public @Nullable LivingEntity closePrey() {
        return this.closePrey;
    }

    /**
     * Returns the close prey if the animal may hunt it still, or null: it lives, it is near enough
     * now, and it is prey for a new hunt ({@link Dinosaur#isNewPrey}).
     */
    public @Nullable LivingEntity closePreyStillThere() {
        LivingEntity prey = this.closePrey;
        return prey != null && this.isClose(prey) && this.animal.isNewPrey(prey) ? prey : null;
    }

    private boolean isClose(LivingEntity prey) {
        double blocks = NublarConfig.species().sleepPreyBlocks();
        return this.animal.distanceToSqr(prey) <= blocks * blocks;
    }

    private boolean isHuntDue(ServerLevel level, long now) {
        if (!this.canHunt()) {
            this.forgetClosePrey();
            this.write(MemoryModuleTypeInit.HUNTING.get(), false);
            return false;
        }
        if (this.has(MemoryModuleType.ATTACK_TARGET)) {
            // The fight is the higher rung. What led to it stays as it is until it is over.
            return this.has(MemoryModuleTypeInit.HUNT_DUE.get());
        }
        if (!this.isReadyToHunt()) {
            this.forgetClosePrey();
            return false;
        }
        boolean isUrgent = isUrgent(this.animal.hungerBand());
        boolean isSleepTime = this.animal.inOwnSleepWindow();
        if (isSleepTime && !isUrgent) {
            return this.isCloseHuntDue(level, now);
        }
        // Each prey counts now, and the wish to hunt stays.
        this.hasWishForClosePrey = false;
        this.forgetClosePrey();
        return (isSleepTime || this.wantsToHunt(isUrgent)) && !this.knowsSource(level, now);
    }

    /** What its species and its diet say. Both can change at a reload. */
    private boolean canHunt() {
        return this.animal.eatsMeat()
                && SpeciesCapabilities.of(this.animal.getType()).contains(Capability.HUNT);
    }

    /**
     * Whether nothing of its own holds the animal back from a hunt. The sources come last ({@link
     * #knowsSource}), because they can cost a search.
     */
    private boolean isReadyToHunt() {
        return this.animal.isAdult()
                && DinoNeedsUtils.isHungry(this.animal)
                && !this.isAtItsMeal()
                && !this.animal.isWornOut()
                && !this.animal.foodFinds().waitsForFirstCarcassSearch();
    }

    /** Outside its sleep window. Urgent hunger does not wait until the animal is rested. */
    private boolean wantsToHunt(boolean isUrgent) {
        return this.has(MemoryModuleTypeInit.HUNTING.get())
                && (isUrgent || !this.has(MemoryModuleTypeInit.IS_TIRED.get()));
    }

    /** Whether the animal knows something for a need that it has, which comes before a hunt. */
    private boolean knowsSource(ServerLevel level, long now) {
        FoodFinds finds = this.animal.foodFinds();
        return this.has(MemoryModuleTypeInit.IS_THIRSTY.get()) && finds.hasWaterSource(level)
                || finds.hasFoodSource(level, now);
    }

    /** For the sleep window: whether prey is close. It gives the animal the wish to hunt too. */
    private boolean isCloseHuntDue(ServerLevel level, long now) {
        LivingEntity prey =
                this.nearbyScanTime == now ? this.pickClosePrey(level) : this.closePreyStillThere();
        if (prey == null || this.knowsSource(level, now)) {
            this.forgetClosePrey();
            return false;
        }
        this.closePrey = prey;
        if (!this.has(MemoryModuleTypeInit.HUNT_DUE.get())) {
            this.nameSubject(DinoActivity.HUNT, RungChange.Subject.of(prey));
        }
        if (!this.has(MemoryModuleTypeInit.HUNTING.get())) {
            this.write(MemoryModuleTypeInit.HUNTING.get(), true);
            this.hasWishForClosePrey = true;
        }
        return true;
    }

    /**
     * Returns the nearest visible prey of a list of this tick, or null for none near enough. It
     * reads the list up to the first animal that is too far. Food on the ground starts no hunt, so
     * it is no reason to get up either.
     */
    private @Nullable LivingEntity pickClosePrey(ServerLevel level) {
        List<LivingEntity> nearby =
                this.animal.remembered(MemoryModuleType.NEAREST_LIVING_ENTITIES);
        NearestVisibleLivingEntities visible =
                this.animal.remembered(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES);
        if (nearby == null || visible == null) {
            return null;
        }
        for (LivingEntity candidate : nearby) {
            if (!this.isClose(candidate)) {
                return null;
            }
            if (this.animal.isNewPrey(candidate) && visible.contains(candidate)) {
                return SoloHuntingBehaviour.isFoodOnTheGround(level, this.animal)
                        ? null
                        : candidate;
            }
        }
        return null;
    }

    private void forgetClosePrey() {
        this.closePrey = null;
        if (this.hasWishForClosePrey) {
            this.hasWishForClosePrey = false;
            this.write(MemoryModuleTypeInit.HUNTING.get(), false);
        }
    }

    // The rest.

    private boolean isRestDue() {
        if (this.animal.foodFinds().looksForWhatItsPreyLeft()) {
            return false;
        }
        boolean hasUrgentNeed =
                isUrgent(this.animal.hungerBand()) || isUrgent(this.animal.thirstBand());
        return Rest.isRestTime(this.animal, hasUrgentNeed);
    }
}
