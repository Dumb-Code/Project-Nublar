package net.dumbcode.projectnublar.util;

import net.dumbcode.projectnublar.api.dinosaur.DinoDietData;
import net.dumbcode.projectnublar.api.dinosaur.GeneFactors;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.UrgentNeed;
import net.dumbcode.projectnublar.entity.dinosaur.RunGait;
import net.dumbcode.projectnublar.entity.dinosaur.CarnivoreDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GenomeEffects;
import net.dumbcode.projectnublar.entity.dinosaur.NeedState;
import net.dumbcode.projectnublar.entity.dinosaur.SwimEffort;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.LoadedLine;
import net.dumbcode.projectnublar.registry.*;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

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
    /** An empty thirst bar costs one health point each this many ticks. */
    static final int THIRST_DAMAGE_TICKS = 40;
    /**
     * An empty hunger bar costs one health point each this many ticks: a whole number of
     * {@link #THIRST_DAMAGE_TICKS}, so the two needs hurt in one hit. Vanilla would drop the second
     * of two hits of 1 in one tick.
     */
    static final int HUNGER_DAMAGE_TICKS = 2 * THIRST_DAMAGE_TICKS;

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

        return (float) ((attack * 2) + (defence * 1.7) + (health * 1.4) + (speed * 0.3) );
    }

    /**
     * Returns whether a target is on the animal's side of each electric fence: no wire and no post
     * is on the straight line from the feet of the one to the feet of the other. It asks about each
     * block that the line goes through, however short the part of the line in it is. A line that
     * comes to land that is not loaded counts as fenced there: nobody knows what stands on it.
     *
     * @param target the prey
     * @param dinosaur the hunter
     */
    public static boolean isTargetInsideEnclosure(LivingEntity target, Dinosaur dinosaur) {
        return LoadedLine.isFree(
                dinosaur.level(),
                dinosaur.position(),
                target.position(),
                (level, pos) -> isElectricFence(level.getBlockState(pos)));
    }

    private static boolean isElectricFence(BlockState state) {
        return state.is(BlockInit.ELECTRIC_FENCE.get())
                || state.is(BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST.get())
                || state.is(BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get());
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
        if (hungry == wasHungry) {
            return;
        }
        if (hungry) {
            BrainUtil.setMemory(dinosaur, MemoryModuleTypeInit.IS_HUNGRY.get(), true);
        } else {
            BrainUtil.clearMemory(dinosaur, MemoryModuleTypeInit.IS_HUNGRY.get());
        }
        dinosaur.ladderGates().mark();
    }

    /**
     * Returns whether the thirst bar is below the species' {@code uncomfortable_threshold} share
     * of its maximum: the line at which an animal starts to look for water.
     */
    public static boolean isThirsty(Dinosaur dinosaur) {
        double threshold = dinosaur.getSpeciesData().carriedOver().uncomfortableThreshold();
        return getCurrentThirst(dinosaur) < getMaxThirst(dinosaur) * threshold;
    }

    /**
     * Sets the {@code IS_THIRSTY} memory, which the walk to water and the drink need, when the
     * animal {@link #isThirsty is thirsty}. Only a full bar clears it ({@link #sip}). A thirst step
     * and the first tick after a load call this: the memory is not saved.
     */
    public static void updateThirstyFlag(Dinosaur dinosaur) {
        if (isThirsty(dinosaur)) {
            BrainUtil.setMemory(dinosaur, MemoryModuleTypeInit.IS_THIRSTY.get(), true);
            dinosaur.ladderGates().mark();
        }
    }

    /**
     * Returns whether the stamina bar is below the species' {@code rage_threshold} share of its
     * maximum.
     */
    public static boolean isTired(Dinosaur dinosaur) {
        double threshold = dinosaur.getSpeciesData().carriedOver().rageThreshold();
        return isTired(getCurrentStamina(dinosaur), getMaxStamina(dinosaur), threshold);
    }

    /**
     * Returns whether a stamina bar is below the tired line. At exactly the line it is not.
     *
     * @param tiredLine the line, as a part of the maximum
     */
    public static boolean isTired(float stamina, float maxStamina, double tiredLine) {
        return stamina < maxStamina * tiredLine;
    }

    public static boolean isSociallyLow(Dinosaur dinosaur){return dinosaur.needs().getSocial() == 0.0F;}

    public static boolean isDehydratedOrStarving(Dinosaur dinosaur){return dinosaur.needs().getThirst() == 0.0F || dinosaur.needs().getHunger() == 0.0F;}
    public static boolean starving(Dinosaur dinosaur){return dinosaur.needs().getHunger() == 0.0F;}
    public static boolean dehyrdrated(Dinosaur dinosaur){return dinosaur.needs().getThirst() == 0.0F;}
    public static boolean isExhausted(Dinosaur dinosaur){return dinosaur.needs().getStamina() == 0.0F;}

    // TODO(BUG): checks STAMINA instead of SOCIAL (copy-paste from isExhausted);
    public static boolean isSociallyDrained(Dinosaur dinosaur){return dinosaur.needs().getStamina() == 0.0F;}


    // Each of the three bars with a band sets it at once. So all code of the mod changes these bars here, and not
    // through NeedState.

    /** Sets the hunger bar, and how pressing the hunger is with it ({@link Dinosaur#updateBand}). */
    public static void setCurrentHunger(Dinosaur dinosaur, float pHunger){
        dinosaur.needs().setHunger(pHunger);
        dinosaur.updateBand(UrgentNeed.HUNGER);
    }

    /** Sets the thirst bar, and how pressing the thirst is with it. */
    public static void setCurrentThirst(Dinosaur dinosaur, float pThirst){
        dinosaur.needs().setThirst(pThirst);
        dinosaur.updateBand(UrgentNeed.THIRST);
    }

    /** Sets the stamina bar, and how pressing the tiredness is with it. */
    public static void setCurrentStamina(Dinosaur dinosaur, float pStamina){
        dinosaur.needs().setStamina(pStamina);
        dinosaur.updateBand(UrgentNeed.REST);
    }

    public static void setCurrentSocial(Dinosaur dinosaur, float pSocial){dinosaur.needs().setSocial(pSocial);}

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
     * Applies one hunger step: the bar drops by {@link #needStep} with the species'
     * {@code hunger_drain_days} and {@code eat_rate_per_day} and the stomach capacity factor
     * ({@code Dinosaur.geneFactors()}), to 0 at least. No step kills: {@link #tickEmptyBars} hurts.
     */
    public static void tickHunger(Dinosaur dinosaur) {
        SpeciesData.CarriedOver needs = dinosaur.getSpeciesData().carriedOver();
        float maxHunger = getMaxHunger(dinosaur);
        double step = needStep(maxHunger, needs.hungerDrainDays(), needs.eatRatePerDay())
                * dinosaur.geneFactors().factor(GeneInit.STOMACH_CAPACITY.get());
        setCurrentHunger(dinosaur, changedBar(getCurrentHunger(dinosaur), -step, maxHunger));
        // Wants food only below the 75 % line, not after every tick (before Task 40 every tick set it, at 97 % too).
        updateHungryFlag(dinosaur);
    }

    /**
     * Applies one thirst step: the bar drops by {@link #needStep} with the species'
     * {@code thirst_drain_days} and {@code drink_rate_per_day} and the thirst factor
     * ({@code Dinosaur.geneFactors()}), to 0 at least. No step kills: {@link #tickEmptyBars} hurts.
     */
    public static void tickThirst(Dinosaur dinosaur) {
        SpeciesData.CarriedOver needs = dinosaur.getSpeciesData().carriedOver();
        float maxThirst = getMaxThirst(dinosaur);
        double step = needStep(maxThirst, needs.thirstDrainDays(), needs.drinkRatePerDay())
                * dinosaur.geneFactors().factor(GeneInit.THIRST.get());
        setCurrentThirst(dinosaur, changedBar(getCurrentThirst(dinosaur), -step, maxThirst));
        updateThirstyFlag(dinosaur);
    }

    /**
     * Returns what one hunger or thirst step takes from a bar, before the genes: a full bar lasts
     * {@code drainDays} days of {@code stepsPerDay} steps.
     *
     * @param maximum     the maximum of the bar
     * @param drainDays   the species' {@code hunger_drain_days} or {@code thirst_drain_days}
     * @param stepsPerDay the species' {@code eat_rate_per_day} or {@code drink_rate_per_day}
     */
    public static double needStep(float maximum, double drainDays, double stepsPerDay) {
        return maximum / (drainDays * stepsPerDay);
    }

    /**
     * Server, each tick: hurts an animal with an empty hunger or thirst bar
     * ({@link #emptyBarDamage}) with vanilla's damage of starvation. Its id moves the ticks, so a
     * herd is not hurt in one tick.
     */
    public static void tickEmptyBars(ServerLevel level, Dinosaur dinosaur) {
        int damage = emptyBarDamage(level.getGameTime() + dinosaur.getId(),
                starving(dinosaur), dehyrdrated(dinosaur));
        if (damage > 0) {
            dinosaur.hurtServer(level, dinosaur.damageSources().starve(), damage);
        }
    }

    /**
     * Returns the health points that empty bars cost in one tick: 1 each
     * {@link #HUNGER_DAMAGE_TICKS} for hunger and 1 each {@link #THIRST_DAMAGE_TICKS} for thirst.
     *
     * @param clock the time of the animal, in ticks
     */
    static int emptyBarDamage(long clock, boolean isHungerEmpty, boolean isThirstEmpty) {
        int damage = 0;
        if (isHungerEmpty && clock % HUNGER_DAMAGE_TICKS == 0) {
            damage++;
        }
        if (isThirstEmpty && clock % THIRST_DAMAGE_TICKS == 0) {
            damage++;
        }
        return damage;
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
     * jump gene without its rolled factor ({@code GenomeEffects.jumpStrengthOf}; no change for a
     * species in {@code projectnublar:no_donor_jump}, D575), and {@code SAFE_FALL_DISTANCE} rises by the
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
        // The height of a jump takes no rolled factor, as in JumpRules.
        double jumpFactor = GeneFactors.factorOf(genes.jumpPercent(), 1);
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
     * stamina_drain_per_second}, scaled for a walk or a sprint ({@link RunGait#staminaDrain}), and stops at 0. For a
     * swimmer it drops by the drain of its swim ({@link SwimEffort#drainPerSecond}).
     *
     * @param dinosaur the animal
     */
    public static void tickStamina(Dinosaur dinosaur){
        float currentStamina = dinosaur.needs().getStamina();
        float staminaDecrease = (float) (SwimEffort.swims(dinosaur)
                ? SwimEffort.drainPerSecond(dinosaur) : landDrainPerSecond(dinosaur));
        setCurrentStamina(dinosaur, Math.max(currentStamina - staminaDecrease, 0.0F));
    }

    /** P13b (ruling Q3): a walk drains 0.75 of the species' drain, a sprint twice it (as before). */
    private static double landDrainPerSecond(Dinosaur dinosaur) {
        double drainPerSecond = dinosaur.getSpeciesData().carriedOver().staminaDrainPerSecond();
        return RunGait.staminaDrain(drainPerSecond, dinosaur.sprints());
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
     * to its maximum at most; a bar that gets full counts one meal of the day.
     *
     * @param animal the animal
     * @param hunger the hunger points to add, 0 or more
     */
    public static void feedAmount(Dinosaur animal, float hunger) {
        if (getCurrentHunger(animal) + hunger >= getMaxHunger(animal)) {
            Integer meals = BrainUtil.getMemory(animal, MemoryModuleTypeInit.MEAL_COUNTER.get());
            BrainUtil.setMemory(animal, MemoryModuleTypeInit.MEAL_COUNTER.get(), meals == null ? 1 : meals + 1);
        }
        graze(animal, hunger);
    }

    /**
     * Adds to the hunger bar, up to its maximum. It counts no meal: {@link #feedAmount} does.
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
     *
     * @param animal the animal
     * @param points the thirst points to add, 0 or more
     */
    public static void sip(Dinosaur animal, float points) {
        setCurrentThirst(animal,
                changedBar(getCurrentThirst(animal), points, getMaxThirst(animal)));
        if (isThirstFull(animal)) {
            BrainUtil.clearMemory(animal, MemoryModuleTypeInit.IS_THIRSTY.get());
            animal.ladderGates().mark();
        }
    }
}
