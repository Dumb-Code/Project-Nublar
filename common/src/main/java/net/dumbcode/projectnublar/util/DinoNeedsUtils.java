package net.dumbcode.projectnublar.util;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoDietData;
import net.dumbcode.projectnublar.api.dinosaur.GeneFactors;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.RunGait;
import net.dumbcode.projectnublar.entity.dinosaur.CarnivoreDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GenomeEffects;
import net.dumbcode.projectnublar.registry.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

import static net.dumbcode.projectnublar.entity.dinosaur.Dinosaur.HUNGER;
import static net.dumbcode.projectnublar.entity.dinosaur.Dinosaur.THIRST;
import static net.dumbcode.projectnublar.entity.dinosaur.Dinosaur.STAMINA;
import static net.dumbcode.projectnublar.entity.dinosaur.Dinosaur.SOCIAL;
import static net.dumbcode.projectnublar.entity.dinosaur.Dinosaur.AGGRESSION;

/**
 * Static helpers for the dinosaur need bars (hunger/thirst/stamina/social) and threat scoring.
 *
 * <p>The synced need values these helpers read and write ({@code HUNGER} and the others) are
 * defined in {@link Dinosaur}, which keeps every dinosaur synced value in one fixed order.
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
     * The species that gain no jump from a donor or an edit: Tyrannosaurus, Triceratops and
     * Brachiosaurus (D575). The same tag as {@code DonorEffects.NO_DONOR_JUMP}: that class is in
     * {@code api.gene}, which this package may not name (the package rule of ArchitectureTest).
     */
    private static final TagKey<EntityType<?>> NO_DONOR_JUMP =
            TagKey.create(Registries.ENTITY_TYPE, Constants.modLoc("no_donor_jump"));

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
        dinosaur.getEntityData().set(AGGRESSION, aggressionScore);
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
    public static boolean isTargetInsideEnclosure(LivingEntity target, Dinosaur dinosaur) {
        BlockPos targetPos = target.blockPosition();
        BlockPos mobPos = dinosaur.blockPosition();

        // Simple: check if there’s a fence in a straight line between mob and target
        Vec3 dir = target.position().subtract(dinosaur.position());
        int steps = (int) dir.length();
        for (int i = 0; i <= steps; i++) {
            Vec3 pCheckPos = dinosaur.position().add(dir.scale(i / (double) steps));
            BlockPos pos = new BlockPos((int) pCheckPos.x,(int) pCheckPos.y,(int) pCheckPos.z);
            BlockState state = dinosaur.level().getBlockState(pos);
            @Nullable BlockEntity entity = null;
            if(dinosaur.level().getBlockEntity(pos) != null){
            entity = dinosaur.level().getBlockEntity(pos);
            }
            if (state.is(BlockInit.ELECTRIC_FENCE.get())||state.is(BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST.get()) || state.is(BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get())||
                    (entity != null && entity.equals(BlockInit.ELECTRIC_FENCE_BLOCK_ENTITY.get()))) {
                return false; // target is outside
            }
        }
        return true; // no fence in the way → inside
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

    public static boolean isStaminaFull(Dinosaur dinosaur){return dinosaur.getEntityData().get(STAMINA) == DinoNeedsUtils.getMaxStamina(dinosaur);}
    public static boolean isHungerFull(Dinosaur dinosaur){return dinosaur.getEntityData().get(HUNGER) == DinoNeedsUtils.getMaxHunger(dinosaur);}
    public static boolean isThirstFull(Dinosaur dinosaur){return dinosaur.getEntityData().get(THIRST) == DinoNeedsUtils.getMaxThirst(dinosaur);}
    public static boolean isSocialFull(Dinosaur dinosaur){return dinosaur.getEntityData().get(SOCIAL) == DinoNeedsUtils.getMaxSocial(dinosaur);}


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

    public static boolean isSociallyLow(Dinosaur dinosaur){return dinosaur.getEntityData().get(SOCIAL) == 0.0F;}

    public static boolean allNeedsAtZero(Dinosaur dinosaur){
        return dinosaur.getEntityData().get(THIRST) == 0.0 && dinosaur.getEntityData().get(HUNGER) == 0.0F
                && dinosaur.getEntityData().get(SOCIAL) == 0.0 && dinosaur.getEntityData().get(STAMINA) == 0.0F;
    }
    public static boolean isDehydratedOrStarving(Dinosaur dinosaur){return dinosaur.getEntityData().get(THIRST) == 0.0F || dinosaur.getEntityData().get(HUNGER) == 0.0F;}
    public static boolean starving(Dinosaur dinosaur){return dinosaur.getEntityData().get(HUNGER) == 0.0F;}
    public static boolean dehyrdrated(Dinosaur dinosaur){return dinosaur.getEntityData().get(THIRST) == 0.0F;}
    public static boolean isExhausted(Dinosaur dinosaur){return dinosaur.getEntityData().get(STAMINA) == 0.0F;}

    // TODO(BUG): checks STAMINA instead of SOCIAL (copy-paste from isExhausted);
    public static boolean isSociallyDrained(Dinosaur dinosaur){return dinosaur.getEntityData().get(STAMINA) == 0.0F;}


    public static void setCurrentHunger(Dinosaur dinosaur, float pHunger){dinosaur.getEntityData().set(HUNGER, pHunger);}
    public static void setCurrentThirst(Dinosaur dinosaur, float pThirst){dinosaur.getEntityData().set(THIRST, pThirst);}
    public static void setCurrentSocial(Dinosaur dinosaur, float pSocial){dinosaur.getEntityData().set(SOCIAL, pSocial);}
    public static void setCurrentStamina(Dinosaur dinosaur, float pStamina){dinosaur.getEntityData().set(STAMINA, pStamina);}

    public static float getCurrentHunger(Dinosaur dinosaur){return dinosaur.getEntityData().get(HUNGER);}
    public static float getCurrentThirst(Dinosaur dinosaur){return dinosaur.getEntityData().get(THIRST);}
    public static float getCurrentSocial(Dinosaur dinosaur){return dinosaur.getEntityData().get(SOCIAL);}
    public static float getCurrentStamina(Dinosaur dinosaur){return dinosaur.getEntityData().get(STAMINA);}

    /**
     * Applies one hunger tick: the bar drops by 100 / {@code starvationTime} times the stomach
     * capacity factor ({@code Dinosaur.geneFactors()}), split over the species'
     * {@code eat_rate_per_day} ticks of a day. The animal dies when it has gone
     * {@code starvationTime} days without food or the bar is empty: its health goes to 0. A dead
     * animal gets no tick, so it dies once (the lead's decision D466).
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
        float currentHunger = dinosaur.getEntityData().get(HUNGER);
        double eatRate = dinosaur.getSpeciesData().carriedOver().eatRatePerDay();
        double stomachCapacity = 100D;

        int days = timeSinceLastMeal;
        int maxDays = starvationTime;

        if( (days >= maxDays) || (currentHunger <= 0)){
            dieOfNeed(dinosaur);
            return;
        }

        //get how much hunger can decrease per day
        double dailyFoodDecrease = (stomachCapacity / maxDays)
                * dinosaur.geneFactors().factor(GeneInit.STOMACH_CAPACITY.get());
        //get how much hunger is lost per hunger tick
        double hungerDecrease = dailyFoodDecrease / eatRate;
        //set new hunger
        float newCurrentHunger = currentHunger - (float) hungerDecrease;

        if(newCurrentHunger <= 0){
            newCurrentHunger = 0;
        }

        dinosaur.getEntityData().set(HUNGER, newCurrentHunger);
        // Wants food only below the 75 % line, not after every tick (before Task 40 every tick set it, at 97 % too).
        updateHungryFlag(dinosaur);
    }

    /**
     * Applies one thirst tick: the bar drops by 100 / {@code dehydrationTime} times the thirst
     * factor ({@code Dinosaur.geneFactors()}), split over the species'
     * {@code drink_rate_per_day} ticks of a day. The animal dies when it has gone
     * {@code dehydrationTime} days without water or the bar is empty: its health goes to 0. A
     * dead animal gets no tick, so it dies once (the lead's decision D466).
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
        float currentThirst = dinosaur.getEntityData().get(THIRST);
        double drinkRate = dinosaur.getSpeciesData().carriedOver().drinkRatePerDay();
        double stomachCapacity = 100D;
        int days = timeSinceLastDrink;
        int maxDays = dehydrationTime;

        if( (days >= maxDays) || (currentThirst <= 0)){
            dieOfNeed(dinosaur);
            return;
        }
        double dailyThirstDecrease = (stomachCapacity / maxDays)
                * dinosaur.geneFactors().factor(GeneInit.THIRST.get());
        double thirstDecrease = dailyThirstDecrease / drinkRate;
        float newCurrentThirst = currentThirst - (float) thirstDecrease;
        if(newCurrentThirst <= 0){
            newCurrentThirst = 0;
        }

        dinosaur.getEntityData().set(THIRST, newCurrentThirst);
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
     * Sets the attributes that {@code data} and the genome give, each base value only where it
     * differs. Four are the effective values of {@code GenomeEffects.effective}, the species base
     * times the gene's cached factor times {@code growthFactor}: {@code MAX_HEALTH} from
     * {@code stats.max_health} and the health gene, {@code ATTACK_DAMAGE} from
     * {@code attack_damage} and the strength gene, {@code ARMOR} from {@code defense} and the
     * defense gene, and {@code MOVEMENT_SPEED} from {@link Dinosaur#BASE_MOVEMENT_SPEED} and the
     * speed gene (the species {@code speed} key is F2.1's). These take the species value times
     * the gene's factor (F1.5 Task 7): the energy need from {@code energy} and the energy gene
     * (the stamina maximum), and the aggression, intelligence, fertility and immunity from the
     * {@code carried_over} block and their genes. The trust threshold is the {@code carried_over}
     * value divided by the tamability factor, never below a quarter of it
     * ({@code GenomeEffects.trustThreshold}). Vanilla's {@code OXYGEN_BONUS} comes from the
     * underwater capacity gene ({@code GenomeEffects.oxygenBonus}), and {@code JUMP_STRENGTH}
     * from the jump gene ({@code GenomeEffects.jumpStrengthOf}); a species in
     * {@link #NO_DONOR_JUMP} keeps the jump of no jump gene (D575). The social need and vision
     * come from the record as before. Hunger, thirst and follow range keep their values (L6).
     * Then the health and the stamina are cut to their new maximums ({@link #clampedHealth}; an
     * animal saved before a lower {@code energy} keeps no stamina above it) and the aggression
     * score follows the aggression attribute, as before.
     *
     * <p>Server only. {@code GenomeEffects.apply} calls it when the animal's stats change, not
     * every tick.
     *
     * @param dino the animal
     * @param data its species record
     * @param genes the animal's gene factors
     * @param growthFactor the growth factor of the stats, 1 for an adult
     * @throws IllegalStateException if the animal lacks one of these attributes (its entity type
     *                               was not given {@code Dinosaur.createAttributes()})
     */
    public static void applySpeciesAttributes(Dinosaur dino, SpeciesData data, GeneFactors genes,
                                              double growthFactor) {
        SpeciesData.Stats stats = data.stats();
        SpeciesData.CarriedOver carriedOver = data.carriedOver();
        setBaseValue(dino, Attributes.MAX_HEALTH,
                stats.maxHealth() * genes.factor(GeneInit.HEALTH.get()) * growthFactor);
        setBaseValue(dino, Attributes.ATTACK_DAMAGE,
                stats.attackDamage() * genes.factor(GeneInit.STRENGTH.get()) * growthFactor);
        setBaseValue(dino, Attributes.ARMOR,
                stats.defense() * genes.factor(GeneInit.DEFENSE.get()) * growthFactor);
        setBaseValue(dino, Attributes.MOVEMENT_SPEED,
                Dinosaur.BASE_MOVEMENT_SPEED * genes.factor(GeneInit.SPEED.get()) * growthFactor);
        setBaseValue(dino, holder(AttributesInit.DINO_ENERGY_NEED),
                stats.energy() * genes.factor(GeneInit.ENERGY.get()));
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
        double jumpFactor = dino.is(NO_DONOR_JUMP) ? 1 : genes.factor(GeneInit.JUMP.get());
        setBaseValue(dino, Attributes.JUMP_STRENGTH, GenomeEffects.jumpStrengthOf(jumpFactor));
        dino.setHealth((float) clampedHealth(dino.getHealth(), dino.getMaxHealth()));
        setCurrentStamina(dino, Math.min(getCurrentStamina(dino), getMaxStamina(dino)));
        setAggressionScoreFromStats(dino);
    }

    /**
     * The health an animal keeps when its maximum health becomes {@code newMax}: the same, or the
     * new maximum when the health was higher.
     */
    static double clampedHealth(double health, double newMax) {
        return Math.min(health, newMax);
    }

    private static void setBaseValue(Dinosaur dino, Holder<Attribute> attribute, double value) {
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
     * Applies one stamina tick: the bar drops by the species' {@code stamina_drain_per_second},
     * scaled for a walk or a run ({@link RunGait#staminaDrain}), and stops at 0.
     *
     * @param dinosaur the animal
     */
    public static void tickStamina(Dinosaur dinosaur){
        float currentStamina = dinosaur.getEntityData().get(STAMINA);
        // P13b (ruling Q3): a walk drains 0.75 of the species' drain, a run twice it (as before).
        double drainPerSecond = dinosaur.getSpeciesData().carriedOver().staminaDrainPerSecond();
        float staminaDecrease = (float) RunGait.staminaDrain(drainPerSecond, dinosaur.isRunning());
        float newCurrentValue;

        newCurrentValue = currentStamina - staminaDecrease;
        if (newCurrentValue <= 0) {
            dinosaur.getEntityData().set(STAMINA, 0.0F);
        } else {
            dinosaur.getEntityData().set(STAMINA, newCurrentValue);
        }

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

    public static void feed(Dinosaur dinosaur, String foodItem){
        float currentHunger = dinosaur.getEntityData().get(HUNGER);
        float maxHunger = 100;
        double hungerIncrease;

        DinoDietData diet = dinosaur.getDinoDiet();
        if(diet != null) {
            hungerIncrease = diet.foodMap().get(foodItem);
        } else hungerIncrease = 20F;

        float pCurrentHunger = currentHunger + (float) hungerIncrease;
        int eatCount;

        if(pCurrentHunger >= maxHunger) {
            if (BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.MEAL_COUNTER.get())) {
                eatCount = BrainUtil.getMemory(dinosaur, MemoryModuleTypeInit.MEAL_COUNTER.get());
                eatCount++;
            } else eatCount = 1;
            BrainUtil.setMemory(dinosaur, MemoryModuleTypeInit.MEAL_COUNTER.get(), eatCount);
        }

        BrainUtil.setMemory(dinosaur, MemoryModuleTypeInit.DAYS_SINCE_LAST_FED.get(), 0);

        DinoNeedsUtils.setCurrentHunger(dinosaur, Math.min(pCurrentHunger, maxHunger));
        // Above the 90 % line the animal stops eating, so the next behaviour this tick already sees it full.
        updateHungryFlag(dinosaur);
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
