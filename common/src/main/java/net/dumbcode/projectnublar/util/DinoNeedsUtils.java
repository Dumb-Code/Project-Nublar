package net.dumbcode.projectnublar.util;

import net.dumbcode.projectnublar.api.dinosaur.DinoDietData;
import net.dumbcode.projectnublar.api.dinosaur.GeneFactors;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.RunGait;
import net.dumbcode.projectnublar.entity.dinosaur.CarnivoreDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GenomeEffects;
import net.dumbcode.projectnublar.entity.dinosaur.NeedState;
import net.dumbcode.projectnublar.entity.dinosaur.SwimEffort;
import net.dumbcode.projectnublar.registry.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Static helpers for the dinosaur need bars (hunger/thirst/stamina/social) and threat scoring.
 *
 * <p>The need values that these helpers read and write are the animal's {@link NeedState}, on the
 * server only (F2.1): no client reads them.
 */
public class DinoNeedsUtils {

    /**
     * Below this share of its hunger maximum an animal wants food: the {@code IS_HUNGRY} memory is set, so it eats
     * food in reach, walks to food and feeders, and a carnivore hunts (lead, 2026-10-27: "Start below 75 %").
     */
    public static final double WANTS_FOOD_BELOW = 0.75D;
    /**
     * Above this share of its hunger maximum an animal stops eating: {@code IS_HUNGRY} is cleared and a hunter stops
     * hunting (lead, 2026-10-27: "stop at 90 %"). Between the two lines the memory keeps its state, so an eater goes on
     * eating the food in reach and a fed animal does not want food again at once.
     */
    public static final double FULL_ABOVE = 0.90D;
    /**
     * A hunger or thirst bar with less than this share of its maximum is empty ({@link
     * #changedBar}): the steps of a whole bar are floats, and their sum is not the maximum to the
     * last digit.
     */
    private static final double EMPTY_BELOW = 0.001D;

    /** The registered holder of a mod attribute: 26.2 reads and sets attributes by {@code Holder<Attribute>}. */
    private static Holder<Attribute> holder(Supplier<Attribute> attribute) {
        return BuiltInRegistries.ATTRIBUTE.wrapAsHolder(attribute.get());
    }

    public static float getMaxHunger(Dinosaur dinosaur){return (float) dinosaur.getAttributeValue(holder(AttributesInit.DINO_HUNGER_NEED));}
    public static float getMaxThirst(Dinosaur dinosaur){return (float) dinosaur.getAttributeValue(holder(AttributesInit.DINO_THIRST_NEED));}
    public static float getMaxStamina(Dinosaur dinosaur){return (float) dinosaur.getAttributeValue(holder(AttributesInit.DINO_ENERGY_NEED));}
    public static float getMaxSocial(Dinosaur dinosaur){return (float) dinosaur.getAttributeValue(holder(AttributesInit.DINO_SOCIAL_NEED));}

    /**
     * Returns the animal's aggression score: its aggression attribute, which already holds the
     * aggression gene ({@link #applySpeciesAttributes}), so the gene counts once.
     */
    public static float getAggressionScoreFromStats(Dinosaur dinosaur){
        return (float) dinosaur.getAttributeValue(holder(AttributesInit.DINO_AGGRESSION));
    }

    public static void setAggressionScoreFromStats(Dinosaur dinosaur){
        float aggressionScore = DinoNeedsUtils.getAggressionScoreFromStats(dinosaur);
        dinosaur.needs().setAggression(aggressionScore);
    }

    public static float getThreatScore(LivingEntity entity){
        AttributeInstance attackAttribute = entity.getAttribute(Attributes.ATTACK_DAMAGE);
        AttributeInstance armorAttribute = entity.getAttribute(Attributes.ARMOR);
        double attack = 1;
        if(attackAttribute != null){
            attack = entity.getAttributeValue(Attributes.ATTACK_DAMAGE);
        }
        double defence = 1;
        if(armorAttribute != null) {
            defence = entity.getAttributeValue(Attributes.ARMOR);
        }
        double health = entity.getHealth();
        double speed = entity.getSpeed();

        int groupsize = 1;

        if(entity instanceof Dinosaur dinosaur && dinosaur.hasGroup()){
            ///TO-DO : Multiply threat by group size
        }
        return (float) ((attack * 2) + (defence * 1.7) + (health * 1.4) + (speed * 0.3) ) * groupsize;
    }

    /**
     * Returns whether a target is on the animal's side of each electric fence: no wire and no post
     * is on the straight line from the feet of the one to the feet of the other.
     *
     * @param target the prey
     * @param dinosaur the hunter
     */
    public static boolean isTargetInsideEnclosure(LivingEntity target, Dinosaur dinosaur) {
        Level level = dinosaur.level();
        return isLineFree(
                dinosaur.position(),
                target.position(),
                pos -> isElectricFence(level.getBlockState(pos)));
    }

    private static boolean isElectricFence(BlockState state) {
        return state.is(BlockInit.ELECTRIC_FENCE.get())
                || state.is(BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST.get())
                || state.is(BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get());
    }

    /**
     * Whether no block that a line goes through is a fence. It asks about each of these blocks,
     * however short the part of the line in it is.
     *
     * @param isFence the test of a block; it must not keep the position, which changes
     */
    static boolean isLineFree(Vec3 from, Vec3 to, Predicate<BlockPos> isFence) {
        return BlockGetter.traverseBlocks(from, to, isFence,
                (test, pos) -> test.test(pos) ? Boolean.FALSE : null, test -> Boolean.TRUE);
    }

    public static double getHuntTargetValue(LivingEntity huntTarget){
        double targetFoodValue = 50.0D; //Need to set up config for this

        if(huntTarget instanceof Monster){
            return 0.0;
        }
        if(huntTarget instanceof ServerPlayer){
            targetFoodValue = 200.0D;
        }
        double multiplyerFromRisk = 100.0D / (double) DinoNeedsUtils.getThreatScore(huntTarget);
        return targetFoodValue * multiplyerFromRisk;
    }

    public static boolean isStaminaFull(Dinosaur dinosaur){return dinosaur.needs().getStamina() == DinoNeedsUtils.getMaxStamina(dinosaur);}
    public static boolean isHungerFull(Dinosaur dinosaur){return dinosaur.needs().getHunger() == DinoNeedsUtils.getMaxHunger(dinosaur);}
    public static boolean isThirstFull(Dinosaur dinosaur){return dinosaur.needs().getThirst() == DinoNeedsUtils.getMaxThirst(dinosaur);}
    public static boolean isSocialFull(Dinosaur dinosaur){return dinosaur.needs().getSocial() == DinoNeedsUtils.getMaxSocial(dinosaur);}


    /**
     * Whether the animal wants food: the {@code IS_HUNGRY} memory, which follows the hunger bar ({@link #wantsFood}).
     * Eating, walks to food and feeders, and hunting all read this one flag.
     */
    public static boolean isHungry(Dinosaur dinosaur){
        return BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.IS_HUNGRY.get());
    }

    /**
     * Whether an animal wants food at this hunger: yes below {@link #WANTS_FOOD_BELOW} of the maximum, no above
     * {@link #FULL_ABOVE}, and as before ({@code wantedFood}) between the two lines.
     */
    public static boolean wantsFood(boolean wantedFood, float hunger, float maxHunger) {
        if (hunger < maxHunger * WANTS_FOOD_BELOW) {
            return true;
        }
        if (hunger > maxHunger * FULL_ABOVE) {
            return false;
        }
        return wantedFood;
    }

    /**
     * Sets or clears the {@code IS_HUNGRY} memory by the bar ({@link #wantsFood}). The hunger tick and {@link #feed}
     * call it when the bar changes, and the dinosaur's server tick calls it every tick, which also covers a bar set by a
     * command and an animal just loaded (the memory is not saved).
     */
    public static void updateHungryFlag(Dinosaur dinosaur) {
        boolean wasHungry = isHungry(dinosaur);
        boolean hungry = wantsFood(wasHungry, getCurrentHunger(dinosaur), getMaxHunger(dinosaur));
        if (hungry && !wasHungry) {
            BrainUtil.setMemory(dinosaur, MemoryModuleTypeInit.IS_HUNGRY.get(), true);
        } else if (!hungry && wasHungry) {
            BrainUtil.clearMemory(dinosaur, MemoryModuleTypeInit.IS_HUNGRY.get());
        }
    }

    /**
     * Returns whether the thirst bar is below the species' {@code uncomfortable_threshold} share
     * of its maximum.
     */
    public static boolean isThirsty(Dinosaur dinosaur) {
        double threshold = dinosaur.getSpeciesData().carriedOver().uncomfortableThreshold();
        return getCurrentThirst(dinosaur) < getMaxThirst(dinosaur) * threshold;
    }

    /**
     * Returns whether the stamina bar is below the species' {@code rage_threshold} share of its
     * maximum.
     */
    public static boolean isTired(Dinosaur dinosaur) {
        double threshold = dinosaur.getSpeciesData().carriedOver().rageThreshold();
        return getCurrentStamina(dinosaur) < getMaxStamina(dinosaur) * threshold;
    }

    public static boolean isSociallyLow(Dinosaur dinosaur){return dinosaur.needs().getSocial() == 0.0F;}

    public static boolean allNeedsAtZero(Dinosaur dinosaur){
        return dinosaur.needs().getThirst() == 0.0 && dinosaur.needs().getHunger() == 0.0F
                && dinosaur.needs().getSocial() == 0.0 && dinosaur.needs().getStamina() == 0.0F;
    }
    public static boolean isDehydratedOrStarving(Dinosaur dinosaur){return dinosaur.needs().getThirst() == 0.0F || dinosaur.needs().getHunger() == 0.0F;}
    public static boolean starving(Dinosaur dinosaur){return dinosaur.needs().getHunger() == 0.0F;}
    public static boolean dehyrdrated(Dinosaur dinosaur){return dinosaur.needs().getThirst() == 0.0F;}
    public static boolean isExhausted(Dinosaur dinosaur){return dinosaur.needs().getStamina() == 0.0F;}

    // TODO(BUG): checks STAMINA instead of SOCIAL (copy-paste from isExhausted);
    public static boolean isSociallyDrained(Dinosaur dinosaur){return dinosaur.needs().getStamina() == 0.0F;}


    public static void setCurrentHunger(Dinosaur dinosaur, float pHunger){dinosaur.needs().setHunger(pHunger);}
    public static void setCurrentThirst(Dinosaur dinosaur, float pThirst){dinosaur.needs().setThirst(pThirst);}
    public static void setCurrentSocial(Dinosaur dinosaur, float pSocial){dinosaur.needs().setSocial(pSocial);}
    public static void setCurrentStamina(Dinosaur dinosaur, float pStamina){dinosaur.needs().setStamina(pStamina);}

    public static float getCurrentHunger(Dinosaur dinosaur){return dinosaur.needs().getHunger();}
    public static float getCurrentThirst(Dinosaur dinosaur){return dinosaur.needs().getThirst();}
    public static float getCurrentSocial(Dinosaur dinosaur){return dinosaur.needs().getSocial();}
    public static float getCurrentStamina(Dinosaur dinosaur){return dinosaur.needs().getStamina();}

    /**
     * Returns a hunger or thirst bar for a new maximum: the same share of it. An equal maximum
     * keeps the exact number, so a bar does not drift from save to save.
     *
     * @param bar        the bar, 0 or more
     * @param oldMaximum the maximum that the bar belongs to; one that is not above 0 gives a full
     *                   bar
     * @param newMaximum the maximum now, 0 or more
     * @return the bar, from 0 to {@code newMaximum}
     */
    public static float keepShare(float bar, float oldMaximum, float newMaximum) {
        // A compare with NaN is false.
        if (!(oldMaximum > 0)) {
            return newMaximum;
        }
        // A double holds the product of two floats exactly.
        return (float) Math.clamp((double) bar * newMaximum / oldMaximum, 0, newMaximum);
    }

    /**
     * Returns a hunger or thirst bar after a change: at most the maximum, and exactly 0 when it is
     * less than {@link #EMPTY_BELOW} of the maximum.
     */
    static float changedBar(float bar, double change, float maximum) {
        double changed = bar + change;
        return changed < maximum * EMPTY_BELOW ? 0F : (float) Math.min(changed, maximum);
    }

    /**
     * Applies one hunger tick: the bar drops by its maximum / {@code starvationTime} times the
     * stomach capacity factor ({@code Dinosaur.geneFactors()}), split over the species'
     * {@code eat_rate_per_day} ticks of a day, to 0 at least. The animal dies when it has gone
     * {@code starvationTime} days without food: its health goes to 0. An empty bar alone does not
     * kill it. A dead animal gets no tick, so it dies once (the lead's decision D466).
     *
     * @param dinosaur          the animal
     * @param timeSinceLastMeal days since it last ate
     * @param starvationTime    the species' {@code max_days_without_food}
     */
    public static void tickHunger(Dinosaur dinosaur, int timeSinceLastMeal, int starvationTime){
        // A second die() would send a second death message (a thirst death in the same tick).
        if (dinosaur.isDeadOrDying()) {
            return;
        }
        if (timeSinceLastMeal >= starvationTime) {
            dieOfNeed(dinosaur);
            return;
        }

        float maxHunger = getMaxHunger(dinosaur);
        double eatRate = dinosaur.getSpeciesData().carriedOver().eatRatePerDay();
        //get how much hunger can decrease per day
        double dailyFoodDecrease = ((double) maxHunger / starvationTime)
                * dinosaur.geneFactors().factor(GeneInit.STOMACH_CAPACITY.get());
        //get how much hunger is lost per hunger tick
        double hungerDecrease = dailyFoodDecrease / eatRate;
        setCurrentHunger(dinosaur,
                changedBar(getCurrentHunger(dinosaur), -hungerDecrease, maxHunger));
        // Wants food only below the 75 % line, not after every tick (before Task 40 every tick set it, at 97 % too).
        updateHungryFlag(dinosaur);
    }

    /**
     * Applies one thirst tick: the bar drops by its maximum / {@code dehydrationTime} times the
     * thirst factor ({@code Dinosaur.geneFactors()}), split over the species'
     * {@code drink_rate_per_day} ticks of a day, to 0 at least. The animal dies when it has gone
     * {@code dehydrationTime} days without water: its health goes to 0. An empty bar alone does
     * not kill it. A dead animal gets no tick, so it dies once (the lead's decision D466).
     *
     * @param dinosaur           the animal
     * @param timeSinceLastDrink days since it last drank
     * @param dehydrationTime    the species' {@code max_days_without_water}
     */
    public static void tickThirst(Dinosaur dinosaur, int timeSinceLastDrink, int dehydrationTime){
        // A second die() would send a second death message (two due thirst times in one tick).
        if (dinosaur.isDeadOrDying()) {
            return;
        }
        if (timeSinceLastDrink >= dehydrationTime) {
            dieOfNeed(dinosaur);
            return;
        }

        float maxThirst = getMaxThirst(dinosaur);
        double drinkRate = dinosaur.getSpeciesData().carriedOver().drinkRatePerDay();
        double dailyThirstDecrease = ((double) maxThirst / dehydrationTime)
                * dinosaur.geneFactors().factor(GeneInit.THIRST.get());
        double thirstDecrease = dailyThirstDecrease / drinkRate;
        setCurrentThirst(dinosaur,
                changedBar(getCurrentThirst(dinosaur), -thirstDecrease, maxThirst));
        BrainUtil.setMemory(dinosaur, MemoryModuleTypeInit.IS_THIRSTY.get(), true);
    }

    /**
     * Kills the animal of hunger or thirst. Its health goes to 0 first, as for an animal killed by
     * damage (the lead, 2026-11-30): {@code die} alone leaves the health, and vanilla saves the
     * health but not the dead flag, so without the health of 0 the animal loads alive again.
     */
    private static void dieOfNeed(Dinosaur dinosaur) {
        dinosaur.setHealth(0F);
        dinosaur.die(dinosaur.damageSources().starve());
    }

    /**
     * Sets the attributes that {@code data}, the genome and the growth fraction give, each base
     * value only where it differs. Four follow the growth
     * ({@link GenomeEffects#applyGrowingStats}). These take the species value times the gene's
     * factor (F1.5 Task 7): the energy need from {@code energy} and the energy gene (the stamina
     * maximum, the same at every age, D968), and the aggression, intelligence, fertility and
     * immunity from the {@code carried_over} block and their genes. The trust threshold is the
     * {@code carried_over} value divided by the tamability factor, never below a quarter of it
     * ({@code GenomeEffects.trustThreshold}). Vanilla's {@code OXYGEN_BONUS} comes from the
     * underwater capacity gene ({@code GenomeEffects.oxygenBonus}), {@code JUMP_STRENGTH} from the
     * jump gene ({@code GenomeEffects.jumpStrengthOf}; the factor is 1 for a species in
     * {@code projectnublar:no_donor_jump}, D575), and {@code SAFE_FALL_DISTANCE} rises by the
     * height that the jump gains, as vanilla's Jump Boost raises it
     * ({@code GenomeEffects.safeFallDistanceOf}). The social need and vision come from the record
     * as before, and so do the hunger and thirst maxima ({@link #applyNeedMaxima}). The follow
     * range keeps its value (L6).
     * Then the stamina is cut to its new maximum (an animal saved before a lower {@code energy}
     * keeps no stamina above it) and the aggression score follows the aggression attribute, as
     * before. The health is not touched: the caller keeps the missing health points
     * ({@link Dinosaur#withHealthKept}).
     *
     * <p>Server only. {@code GenomeEffects} calls it when the animal's stats change, not every
     * tick.
     *
     * @param dino the animal
     * @param data its species record
     * @param genes the animal's gene factors
     * @param growthFraction the growth fraction that the stats use, 0 at birth to 1 for an adult
     * @throws IllegalStateException if the animal lacks one of these attributes (its entity type
     *                               was not given {@code Dinosaur.createAttributes()})
     */
    public static void applySpeciesAttributes(Dinosaur dino, SpeciesData data, GeneFactors genes,
                                              double growthFraction) {
        SpeciesData.CarriedOver carriedOver = data.carriedOver();
        GenomeEffects.applyGrowingStats(dino, data, genes, growthFraction);
        applyNeedMaxima(dino, data);
        setBaseValue(dino, holder(AttributesInit.DINO_ENERGY_NEED),
                data.stats().energy() * genes.factor(GeneInit.ENERGY.get()));
        setBaseValue(dino, holder(AttributesInit.DINO_SOCIAL_NEED), carriedOver.maxSocialNeed());
        // A tamability factor of 0 gives an endless threshold: saved as the attribute's highest.
        Holder<Attribute> trust = holder(AttributesInit.TRUST_SCORE);
        setBaseValue(dino, trust, trust.value().sanitizeValue(GenomeEffects.trustThreshold(
                carriedOver.tamingTrustThreshold(), genes.factor(GeneInit.TAMABILITY.get()))));
        setBaseValue(dino, holder(AttributesInit.DINO_VISION), carriedOver.visionQuality());
        setBaseValue(dino, holder(AttributesInit.DINO_AGGRESSION),
                carriedOver.aggressionLevel() * genes.factor(GeneInit.AGGRESSION.get()));
        setBaseValue(dino, holder(AttributesInit.DINO_INTELLIGENCE),
                carriedOver.intelligence() * genes.factor(GeneInit.INTELLIGENCE.get()));
        setBaseValue(dino, holder(AttributesInit.DINO_FERTILITY),
                carriedOver.fertilityChance() * genes.factor(GeneInit.FERTILITY.get()));
        setBaseValue(dino, holder(AttributesInit.DINO_IMMUNITY),
                carriedOver.immunity() * genes.factor(GeneInit.IMMUNITY.get()));
        setBaseValue(dino, Attributes.OXYGEN_BONUS,
                GenomeEffects.oxygenBonus(genes.factor(GeneInit.UNDERWATER_CAPACITY.get())));
        double jumpFactor = genes.factor(GeneInit.JUMP.get());
        setBaseValue(dino, Attributes.JUMP_STRENGTH, GenomeEffects.jumpStrengthOf(jumpFactor));
        setBaseValue(dino, Attributes.SAFE_FALL_DISTANCE,
                GenomeEffects.safeFallDistanceOf(jumpFactor));
        setCurrentStamina(dino, Math.min(getCurrentStamina(dino), getMaxStamina(dino)));
        setAggressionScoreFromStats(dino);
    }

    /**
     * Server: sets the hunger and thirst maxima to {@code stats.hunger} and {@code stats.thirst}
     * of the species, the same at every age. Each bar keeps its share of its maximum
     * ({@link #keepShare}).
     *
     * @param dino the animal
     * @param data its species record
     * @throws IllegalStateException if the animal lacks one of the two attributes
     */
    public static void applyNeedMaxima(Dinosaur dino, SpeciesData data) {
        float oldMaxHunger = getMaxHunger(dino);
        float oldMaxThirst = getMaxThirst(dino);
        setBaseValue(dino, holder(AttributesInit.DINO_HUNGER_NEED), data.stats().hunger());
        setBaseValue(dino, holder(AttributesInit.DINO_THIRST_NEED), data.stats().thirst());
        setCurrentHunger(dino, keepShare(getCurrentHunger(dino), oldMaxHunger, getMaxHunger(dino)));
        setCurrentThirst(dino, keepShare(getCurrentThirst(dino), oldMaxThirst, getMaxThirst(dino)));
    }

    /**
     * Sets the base value of an attribute where it differs, so an equal value sends nothing.
     *
     * @param dino the animal
     * @param attribute the attribute
     * @param value the new base value
     * @throws IllegalStateException if the animal lacks the attribute
     */
    public static void setBaseValue(Dinosaur dino, Holder<Attribute> attribute, double value) {
        AttributeInstance instance = dino.getAttribute(attribute);
        if (instance == null) {
            throw new IllegalStateException("Entity type " + EntityType.getKey(dino.getType())
                    + " has no attribute " + attribute.getRegisteredName());
        }
        if (instance.getBaseValue() != value) {
            instance.setBaseValue(value);
        }
    }

    /**
     * Applies one stamina tick, which counts for one second: the bar drops by the species' {@code
     * stamina_drain_per_second}, scaled for a walk or a run ({@link RunGait#staminaDrain}), and stops at 0. For a
     * swimmer it drops by the drain of its swim ({@link SwimEffort#drainPerSecond}).
     *
     * @param dinosaur the animal
     */
    public static void tickStamina(Dinosaur dinosaur){
        float currentStamina = dinosaur.needs().getStamina();
        float staminaDecrease = (float) (SwimEffort.swims(dinosaur)
                ? SwimEffort.drainPerSecond(dinosaur) : landDrainPerSecond(dinosaur));
        float newCurrentValue;

        newCurrentValue = currentStamina - staminaDecrease;
        if (newCurrentValue <= 0) {
            dinosaur.needs().setStamina(0.0F);
        } else {
            dinosaur.needs().setStamina(newCurrentValue);
        }

    }

    /** P13b (ruling Q3): a walk drains 0.75 of the species' drain, a run twice it (as before). */
    private static double landDrainPerSecond(Dinosaur dinosaur) {
        double drainPerSecond = dinosaur.getSpeciesData().carriedOver().staminaDrainPerSecond();
        return RunGait.staminaDrain(drainPerSecond, dinosaur.isRunning());
    }

    // TODO(BUG): empty stub - the social bar never drains (and its caller's tick increment was
    // also commented out in Dinosaur.tick());
    public static void tickSocial(){
    }

    /**
     * Returns whether {@code diet} holds the food with this item description id: false without a
     * diet, because a data pack reload can take a live animal's diet away.
     *
     * @param diet          the animal's diet ({@code Dinosaur.getDinoDiet}), or null
     * @param descriptionId the food item's description id, as the diet files name it
     */
    public static boolean inDiet(@Nullable DinoDietData diet, String descriptionId) {
        return diet != null && diet.foodMap().containsKey(descriptionId);
    }

    /**
     * Feeds the animal one food item: its hunger bar rises by the value of the item in its diet, by 20 without a diet
     * ({@link #feedAmount}).
     */
    public static void feed(Dinosaur dinosaur, String foodItem){
        double hungerIncrease;

        DinoDietData diet = dinosaur.getDinoDiet();
        if(diet != null) {
            hungerIncrease = diet.foodMap().get(foodItem);
        } else hungerIncrease = 20F;

        feedAmount(dinosaur, (float) hungerIncrease);
    }

    /**
     * Feeds the animal an amount of hunger: a food item ({@link #feed}) or a bite of a carcass. The hunger bar rises
     * to its maximum at most; a bar that gets full counts one meal of the day. The days without food start again at 0.
     *
     * @param animal the animal
     * @param hunger the hunger points to add, 0 or more
     */
    public static void feedAmount(Dinosaur animal, float hunger) {
        if (getCurrentHunger(animal) + hunger >= getMaxHunger(animal)) {
            Integer meals = BrainUtil.getMemory(animal, MemoryModuleTypeInit.MEAL_COUNTER.get());
            BrainUtil.setMemory(animal, MemoryModuleTypeInit.MEAL_COUNTER.get(), meals == null ? 1 : meals + 1);
        }
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.DAYS_SINCE_LAST_FED.get(), 0);
        graze(animal, hunger);
    }

    /**
     * Adds to the hunger bar, up to its maximum. It counts no meal, and the days without food go
     * on: only {@link #feedAmount} does both.
     *
     * @param animal the animal
     * @param points the hunger points to add, 0 or more
     */
    public static void graze(Dinosaur animal, float points) {
        setCurrentHunger(animal,
                changedBar(getCurrentHunger(animal), points, getMaxHunger(animal)));
        // Above the 90 % line the animal stops eating, so the next behaviour this tick already sees it full.
        updateHungryFlag(animal);
    }

    /**
     * Adds to the thirst bar, up to its maximum. A full bar clears the {@code IS_THIRSTY} memory.
     * The days without water go on: only {@link #drink} starts them again.
     *
     * @param animal the animal
     * @param points the thirst points to add, 0 or more
     */
    public static void sip(Dinosaur animal, float points) {
        setCurrentThirst(animal,
                changedBar(getCurrentThirst(animal), points, getMaxThirst(animal)));
        if (isThirstFull(animal)) {
            BrainUtil.clearMemory(animal, MemoryModuleTypeInit.IS_THIRSTY.get());
        }
    }

    /** Fills the thirst bar and starts the days-without-water count again ({@link #daysWithoutWater}). */
    public static void drink(Dinosaur dinosaur){
        DinoNeedsUtils.setCurrentThirst(dinosaur, getMaxThirst(dinosaur));
        Integer stored = BrainUtil.getMemory(dinosaur, MemoryModuleTypeInit.DAYS_SINCE_LAST_DRANK.get());
        BrainUtil.setMemory(dinosaur, MemoryModuleTypeInit.DAYS_SINCE_LAST_DRANK.get(), daysWithoutWater(stored, true));
    }

    /**
     * The days-without-water count (the {@code DAYS_SINCE_LAST_DRANK} memory) after a drink or a day rollover, from the
     * stored count ({@code null} before the first rollover). A drink starts the count again at 0, as {@link #feed} does
     * for days without food; a rollover adds one day, and {@link #tickThirst} kills the animal when the count reaches
     * {@code max_days_without_water} (3 for every species). Before Task 40 no drink set the count back (the same on
     * 1.20.1), so every animal died of thirst on its third day.
     */
    public static int daysWithoutWater(@Nullable Integer stored, boolean drinks) {
        if (drinks) {
            return 0;
        }
        return stored == null ? 1 : stored + 1;
    }

}
