package net.dumbcode.projectnublar.gametest;

import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.GeneFactors;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GenomeEffects;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.registry.AttributesInit;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;

/**
 * GameTests of the genes (F1.5 Tasks 6 and 7): an animal gets its stats from its genome in {@link
 * GenomeEffects#apply}, once per change, and each gene group reaches the value its reader uses.
 * Each test spawns an animal as an egg hatch does, gives it a genome and checks it after its first
 * ticks. Each runs in an empty environment of its own ({@code ModGameTestProvider}, a species
 * test). Run a test with {@code /test run projectnublar:<name>}, where the name is the method name
 * in lower case:
 *
 * <ul>
 *   <li>{@code athirtypercentspeededitchangesthemovementspeedattribute}
 *   <li>{@code ahealtheditchangesmaximumhealth}
 *   <li>{@code asecondrebuildwithanunchangedstampwritesnothing}
 *   <li>{@code anuneditedanimalkeepstodaysstatsandsize}
 *   <li>{@code areloadrebuildsonce}
 *   <li>{@code asizeeditscalestheanimal}
 *   <li>{@code anenergyeditchangesthestaminamaximum}
 *   <li>{@code athirstdonorchangesthethirstfall}
 *   <li>{@code astomachdonorchangesthehungerfall}
 *   <li>{@code aherdsizeeditchangesthegroupcapacity}
 *   <li>{@code aheateditcutsfiredamage}
 *   <li>{@code animmunityeditshortenspoison}
 *   <li>{@code afertilityeditchangesthefertilityattribute}
 *   <li>{@code themaximumjumpeditclearsthelowpostandnotthehighpost}
 *   <li>{@code alargespeciesgainsnojump}
 * </ul>
 *
 * {@code areloadrebuildsonce} replaces the species records, so it runs only on the GameTest server
 * ({@link SpeciesRecordSwap}).
 */
public final class GenomeGameTests {
    /** First walkable layer of the herd arena ({@code HerdGameTests.FLOOR_Y}). */
    private static final int FLOOR_Y = 1;

    private static final BlockPos ANIMAL_POS = new BlockPos(12, FLOOR_Y, 12);

    /** Ticks for the first server tick and the stat rebuild to run. */
    private static final int SETTLE_TICKS = 2;

    /** Ticks after a rebuild in which no second one may run. */
    private static final int WATCH_TICKS = 3;

    private static final double TOLERANCE = 1.0E-4D;

    private static final double SPEED_EDIT = 30D;
    private static final double HEALTH_EDIT = 20D;
    private static final double SIZE_EDIT = 20D;
    private static final double TWENTY_PERCENT = 20D;
    private static final double FIFTY_PERCENT = 50D;
    private static final double FORTY_PERCENT = 40D;

    /** The jump edit at the slider's end at 100 % DNA ({@code editing.slider_range.at_full}). */
    private static final double JUMP_EDIT = 30D;

    /** A donor at the most share that one donor can have ({@code editing.donor_max_share}). */
    private static final double DONOR_SHARE = 50D;

    /** A need bar's full scale in {@code DinoNeedsUtils.tickHunger} and {@code tickThirst}. */
    private static final double FULL_BAR = 100D;

    /** One hit of burning ({@code DamageSources.onFire}); it passes through armour. */
    private static final float FIRE_HIT = 4F;

    private static final int POISON_TICKS = 100;

    /** Posts on the floor, 8 blocks either side of the animal, so it jumps beside them. */
    private static final BlockPos LOW_POST = new BlockPos(4, FLOOR_Y, 12);

    private static final BlockPos HIGH_POST = new BlockPos(20, FLOOR_Y, 12);

    /** The highest post a scan looks for; the high-security post is 8 blocks. */
    private static final int MAX_POST_ROWS = 16;

    /** Ticks after the jump in which the animal passes its peak: a 4-block jump rises for 10. */
    private static final int JUMP_TICKS = 20;

    /** An adult: growth stage 4. */
    private static final int ADULT_STAGE = 4;

    private GenomeGameTests() {
        throw new AssertionError("No GenomeGameTests instances");
    }

    /**
     * A +30 % speed edit makes a Velociraptor's movement speed 1.3 times the base speed, 0.25.
     * Speed is no trade-off cost of any other gene here, so no cost lowers it.
     */
    public static void aThirtyPercentSpeedEditChangesTheMovementSpeedAttribute(
            GameTestHelper helper) {
        Dinosaur raptor = hatch(helper, EntityInit.VELOCIRAPTOR.get(), GenomeGameTests::editSpeed);
        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> checkSpeed(helper, raptor))
                .thenSucceed();
    }

    /**
     * A +20 % health edit makes a Velociraptor's maximum health 1.2 times its species value; a new
     * animal starts at that maximum.
     */
    public static void aHealthEditChangesMaximumHealth(GameTestHelper helper) {
        Dinosaur raptor =
                hatch(
                        helper,
                        EntityInit.VELOCIRAPTOR.get(),
                        genome -> genome.setGeneValue(GeneInit.HEALTH.get(), HEALTH_EDIT));
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            double expected = raptor.getSpeciesData().stats().maxHealth() * 1.2;
                            assertNear(
                                    helper, raptor.getMaxHealth(), expected, "the maximum health");
                            assertNear(
                                    helper,
                                    raptor.getHealth(),
                                    expected,
                                    "the new animal's health");
                        })
                .thenSucceed();
    }

    /**
     * A rebuild with the stamp unchanged writes no attribute and keeps the animal's gene factors:
     * no attribute becomes dirty and the factors stay the same object.
     */
    public static void aSecondRebuildWithAnUnchangedStampWritesNothing(GameTestHelper helper) {
        Dinosaur raptor = hatch(helper, EntityInit.VELOCIRAPTOR.get(), GenomeGameTests::editSpeed);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            GeneFactors before = raptor.geneFactors();
                            Set<AttributeInstance> dirty =
                                    Set.copyOf(raptor.getAttributes().getAttributesToUpdate());
                            GenomeEffects.apply(raptor);
                            helper.assertTrue(
                                    raptor.geneFactors() == before,
                                    "a rebuild with an equal stamp made new gene factors");
                            helper.assertTrue(
                                    dirty.equals(raptor.getAttributes().getAttributesToUpdate()),
                                    "a rebuild with an equal stamp wrote an attribute");
                            checkSpeed(helper, raptor);
                        })
                .thenSucceed();
    }

    /**
     * An animal with no edit and no donor keeps today's stats and size: its species record's
     * maximum health, attack damage and armour, the base speed 0.25, and its species' adult scale.
     */
    public static void anUneditedAnimalKeepsTodaysStatsAndSize(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
        Dinosaur rex = helper.spawn(type, ANIMAL_POS);
        DinoData genome = new DinoData();
        genome.setBaseDino(type);
        genome.setBasePercentage(100D);
        rex.setDinoData(genome);
        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> checkSpeciesStats(helper, rex))
                .thenSucceed();
    }

    /**
     * A data pack reload rebuilds an animal's stats once: after the species records are replaced (a
     * new generation, as a reload makes), the animal has new gene factors on its next tick and
     * keeps them on the ticks after, and its edit still holds. The test puts the loaded records
     * back as {@code HerdGameTests.speciesChangeReachesALivingAnimal} does.
     */
    public static void aReloadRebuildsOnce(GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        helper.runBeforeTestEnd(() -> SpeciesRegistry.replace(loaded));
        Dinosaur raptor = hatch(helper, EntityInit.VELOCIRAPTOR.get(), GenomeGameTests::editSpeed);
        GeneFactors[] seen = new GeneFactors[1];
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            seen[0] = raptor.geneFactors();
                            SpeciesRegistry.replace(loaded);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(
                                    raptor.geneFactors() != seen[0],
                                    "the reload did not rebuild the stats");
                            seen[0] = raptor.geneFactors();
                            checkSpeed(helper, raptor);
                        })
                .thenExecuteAfter(
                        WATCH_TICKS,
                        () ->
                                helper.assertTrue(
                                        raptor.geneFactors() == seen[0],
                                        "one reload rebuilt the stats twice"))
                .thenSucceed();
    }

    /**
     * A +20 % size edit makes a Tyrannosaurus 1.2 times its species' adult scale. With the scale
     * attribute on, the {@code SCALE} attribute holds that size.
     */
    public static void aSizeEditScalesTheAnimal(GameTestHelper helper) {
        Dinosaur rex =
                hatch(
                        helper,
                        EntityInit.TYRANNOSAURUS_REX.get(),
                        genome -> genome.setGeneValue(GeneInit.SIZE.get(), SIZE_EDIT));
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            double expected =
                                    Dinosaur.scaleFactor(1.2, ADULT_STAGE, rex.adultScaleOffset());
                            assertNear(helper, rex.scaleFactor(), expected, "the size");
                            if (rex.getEntityData().get(Dinosaur.SCALE_MODE)) {
                                assertNear(
                                        helper,
                                        rex.getAttributeBaseValue(Attributes.SCALE),
                                        expected,
                                        "the scale attribute");
                            }
                        })
                .thenSucceed();
    }

    /**
     * Needs: a +20 % energy edit makes a Velociraptor's stamina maximum 1.2 times its species
     * {@code energy}.
     */
    public static void anEnergyEditChangesTheStaminaMaximum(GameTestHelper helper) {
        Dinosaur raptor =
                hatch(
                        helper,
                        EntityInit.VELOCIRAPTOR.get(),
                        genome -> genome.setGeneValue(GeneInit.ENERGY.get(), TWENTY_PERCENT));
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () ->
                                assertNear(
                                        helper,
                                        DinoNeedsUtils.getMaxStamina(raptor),
                                        raptor.getSpeciesData().stats().energy() * 1.2,
                                        "the stamina maximum"))
                .thenSucceed();
    }

    /**
     * Needs: a camel donor lowers the thirst factor (its gene data), and one thirst tick then
     * lowers the bar by the species' fall times that factor, so the animal drinks less often.
     */
    public static void aThirstDonorChangesTheThirstFall(GameTestHelper helper) {
        Dinosaur raptor =
                hatch(
                        helper,
                        EntityInit.VELOCIRAPTOR.get(),
                        genome -> addDonor(genome, EntityTypes.CAMEL));
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            double factor = raptor.geneFactors().factor(GeneInit.THIRST.get());
                            helper.assertTrue(
                                    factor < 1, "a camel donor gives a thirst factor of " + factor);
                            SpeciesData.CarriedOver needs = raptor.getSpeciesData().carriedOver();
                            float before = DinoNeedsUtils.getCurrentThirst(raptor);
                            DinoNeedsUtils.tickThirst(raptor, 0, needs.maxDaysWithoutWater());
                            double expected =
                                    FULL_BAR
                                            / needs.maxDaysWithoutWater()
                                            / needs.drinkRatePerDay()
                                            * factor;
                            assertNear(
                                    helper,
                                    before - DinoNeedsUtils.getCurrentThirst(raptor),
                                    expected,
                                    "the thirst fall");
                        })
                .thenSucceed();
    }

    /**
     * Needs: a camel donor lowers the stomach capacity factor (its gene data), and one hunger tick
     * then lowers the bar by the species' fall times that factor.
     */
    public static void aStomachDonorChangesTheHungerFall(GameTestHelper helper) {
        Dinosaur raptor =
                hatch(
                        helper,
                        EntityInit.VELOCIRAPTOR.get(),
                        genome -> addDonor(genome, EntityTypes.CAMEL));
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            double factor =
                                    raptor.geneFactors().factor(GeneInit.STOMACH_CAPACITY.get());
                            helper.assertTrue(
                                    factor < 1,
                                    "a camel donor gives a stomach factor of " + factor);
                            SpeciesData.CarriedOver needs = raptor.getSpeciesData().carriedOver();
                            float before = DinoNeedsUtils.getCurrentHunger(raptor);
                            DinoNeedsUtils.tickHunger(raptor, 0, needs.maxDaysWithoutFood());
                            double expected =
                                    FULL_BAR
                                            / needs.maxDaysWithoutFood()
                                            / needs.eatRatePerDay()
                                            * factor;
                            assertNear(
                                    helper,
                                    before - DinoNeedsUtils.getCurrentHunger(raptor),
                                    expected,
                                    "the hunger fall");
                        })
                .thenSucceed();
    }

    /**
     * Behaviour, today's reader: a +50 % herd size edit makes the group that a Gallimimus starts
     * hold its species {@code group_size_max} times 1.5, rounded.
     */
    public static void aHerdSizeEditChangesTheGroupCapacity(GameTestHelper helper) {
        Dinosaur gallimimus =
                hatch(
                        helper,
                        EntityInit.GALLIMIMUS.get(),
                        genome -> genome.setGeneValue(GeneInit.HERD_SIZE.get(), FIFTY_PERCENT));
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            int groupSizeMax = gallimimus.getSpeciesData().group().groupSizeMax();
                            long expected = Math.round(groupSizeMax * 1.5);
                            int capacity = JoinGroup.capacity(gallimimus);
                            helper.assertTrue(
                                    capacity == expected,
                                    "the group capacity is " + capacity + ", expected " + expected);
                        })
                .thenSucceed();
    }

    /**
     * Survival: a +50 % heat resistance edit halves the damage of burning, which passes through
     * armour, so the health falls by half the hit.
     */
    public static void aHeatEditCutsFireDamage(GameTestHelper helper) {
        Dinosaur raptor =
                hatch(
                        helper,
                        EntityInit.VELOCIRAPTOR.get(),
                        genome ->
                                genome.setGeneValue(GeneInit.HEAT_RESISTANCE.get(), FIFTY_PERCENT));
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            float before = raptor.getHealth();
                            raptor.hurtServer(
                                    helper.getLevel(), raptor.damageSources().onFire(), FIRE_HIT);
                            assertNear(
                                    helper,
                                    before - raptor.getHealth(),
                                    FIRE_HIT * 0.5,
                                    "the fire damage");
                        })
                .thenSucceed();
    }

    /**
     * Survival: a +40 % immunity edit gives a Poison effect 60 % of its time (D581), and the
     * immunity attribute 1.4 times the species value.
     */
    public static void anImmunityEditShortensPoison(GameTestHelper helper) {
        Dinosaur raptor =
                hatch(
                        helper,
                        EntityInit.VELOCIRAPTOR.get(),
                        genome -> genome.setGeneValue(GeneInit.IMMUNITY.get(), FORTY_PERCENT));
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            raptor.addEffect(
                                    new MobEffectInstance(MobEffects.POISON, POISON_TICKS));
                            MobEffectInstance poison = raptor.getEffect(MobEffects.POISON);
                            int expected = POISON_TICKS * 6 / 10;
                            helper.assertTrue(
                                    poison != null && poison.getDuration() == expected,
                                    "the Poison is "
                                            + poison
                                            + ", expected "
                                            + expected
                                            + " ticks");
                            assertNear(
                                    helper,
                                    raptor.getAttributeBaseValue(
                                            BuiltInRegistries.ATTRIBUTE.wrapAsHolder(
                                                    AttributesInit.DINO_IMMUNITY.get())),
                                    raptor.getSpeciesData().carriedOver().immunity() * 1.4,
                                    "the immunity attribute");
                        })
                .thenSucceed();
    }

    /**
     * Breeding: a +20 % fertility edit makes the fertility attribute 1.2 times the species' {@code
     * fertility_chance}.
     */
    public static void aFertilityEditChangesTheFertilityAttribute(GameTestHelper helper) {
        Dinosaur raptor =
                hatch(
                        helper,
                        EntityInit.VELOCIRAPTOR.get(),
                        genome -> genome.setGeneValue(GeneInit.FERTILITY.get(), TWENTY_PERCENT));
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () ->
                                assertNear(
                                        helper,
                                        raptor.getAttributeBaseValue(
                                                BuiltInRegistries.ATTRIBUTE.wrapAsHolder(
                                                        AttributesInit.DINO_FERTILITY.get())),
                                        raptor.getSpeciesData().carriedOver().fertilityChance()
                                                * 1.2,
                                        "the fertility attribute"))
                .thenSucceed();
    }

    /**
     * Survival: the most jump a genome can have, a frog donor at the most share and the full jump
     * edit, lifts a Velociraptor's feet above the top of a 3-block low-security post and keeps them
     * below the top of an 8-block high-security post (D575: at most 4 blocks). The animal jumps
     * beside the posts, not over them. It runs in the 11-block-high forest template ({@code
     * HerdGameTests.FOREST}), whose x 2 to 22, z 8 to 16 is open: the arena's barrier roof, 5
     * blocks up, would stop the jump of a 2-block-high animal at 2 blocks.
     */
    public static void theMaximumJumpEditClearsTheLowPostAndNotTheHighPost(GameTestHelper helper) {
        int lowTop = placePost(helper, LOW_POST, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get());
        int highTop =
                placePost(helper, HIGH_POST, BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST.get());
        Dinosaur raptor = hatch(helper, EntityInit.VELOCIRAPTOR.get(), GenomeGameTests::mostJump);
        double[] peak = {Double.NEGATIVE_INFINITY};
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            helper.assertTrue(raptor.onGround(), "the animal is not on the floor");
                            raptor.jumpFromGround();
                        })
                .thenExecuteFor(JUMP_TICKS, () -> peak[0] = Math.max(peak[0], raptor.getY()))
                .thenExecute(() ->
                        helper.assertTrue(
                                peak[0] > lowTop && peak[0] < highTop,
                                "the feet peak at y "
                                        + peak[0]
                                        + ", expected above the low post top "
                                        + lowTop
                                        + " and below the high post top "
                                        + highTop))
                .thenSucceed();
    }

    /**
     * Survival: a Tyrannosaurus ({@code projectnublar:no_donor_jump}) gains no jump from a frog
     * donor or a jump edit (D575): its jump strength is that of no jump gene.
     */
    public static void aLargeSpeciesGainsNoJump(GameTestHelper helper) {
        Dinosaur rex = hatch(helper, EntityInit.TYRANNOSAURUS_REX.get(), GenomeGameTests::mostJump);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () ->
                                assertNear(
                                        helper,
                                        rex.getAttributeBaseValue(Attributes.JUMP_STRENGTH),
                                        GenomeEffects.jumpStrengthOf(1),
                                        "the jump strength"))
                .thenSucceed();
    }

    /**
     * Spawns an adult the way {@code IncubatedEggItem} hatches one: a genome of its own species at
     * 100 % with the given edits, set after the spawn. Its first server tick fixes its size mode
     * and rebuilds its stats.
     */
    private static Dinosaur hatch(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, Consumer<DinoData> edits) {
        Dinosaur dinosaur = helper.spawn(type, ANIMAL_POS);
        DinoData genome = new DinoData();
        genome.setBaseDino(type);
        genome.setBasePercentage(100D);
        edits.accept(genome);
        dinosaur.setDinoData(genome);
        return dinosaur;
    }

    /** The +30 % speed edit. */
    private static void editSpeed(DinoData genome) {
        genome.setGeneValue(GeneInit.SPEED.get(), SPEED_EDIT);
    }

    /** Makes a donor's share {@link #DONOR_SHARE} and the base species' share the rest. */
    private static void addDonor(DinoData genome, EntityType<?> donor) {
        genome.setBasePercentage(FULL_BAR - DONOR_SHARE);
        genome.addEntity(new DinoData.EntityInfo(donor, null), DONOR_SHARE);
    }

    /** The most jump: a frog donor at the most share and the full jump edit. */
    private static void mostJump(DinoData genome) {
        addDonor(genome, EntityTypes.FROG);
        genome.setGeneValue(GeneInit.JUMP.get(), JUMP_EDIT);
    }

    /**
     * Places a fence post, which builds its own column, and returns the absolute y of the column's
     * top face.
     */
    private static int placePost(GameTestHelper helper, BlockPos base, Block post) {
        helper.setBlock(base, post);
        int rows = 0;
        while (rows < MAX_POST_ROWS && helper.getBlockState(base.above(rows)).is(post)) {
            rows++;
        }
        return helper.absolutePos(base).getY() + rows;
    }

    /** The movement speed of a +30 % speed edit: base and value 0.25 × 1.3. */
    private static void checkSpeed(GameTestHelper helper, Dinosaur animal) {
        double expected = Dinosaur.BASE_MOVEMENT_SPEED * 1.3;
        assertNear(
                helper,
                animal.getAttributeBaseValue(Attributes.MOVEMENT_SPEED),
                expected,
                "the movement speed base");
        assertNear(
                helper,
                animal.getAttributeValue(Attributes.MOVEMENT_SPEED),
                expected,
                "the movement speed");
    }

    /** The stats of the species record and the size at gene 0. */
    private static void checkSpeciesStats(GameTestHelper helper, Dinosaur animal) {
        SpeciesData.Stats stats = animal.getSpeciesData().stats();
        assertNear(helper, animal.getMaxHealth(), stats.maxHealth(), "the maximum health");
        assertNear(
                helper,
                animal.getAttributeBaseValue(Attributes.ATTACK_DAMAGE),
                stats.attackDamage(),
                "the attack damage");
        assertNear(
                helper,
                animal.getAttributeBaseValue(Attributes.ARMOR),
                stats.defense(),
                "the armour");
        assertNear(
                helper,
                animal.getAttributeBaseValue(Attributes.MOVEMENT_SPEED),
                Dinosaur.BASE_MOVEMENT_SPEED,
                "the movement speed");
        assertNear(helper, animal.scaleFactor(), animal.adultScaleOffset(), "the size");
        double scale =
                animal.getEntityData().get(Dinosaur.SCALE_MODE) ? animal.adultScaleOffset() : 1D;
        assertNear(
                helper,
                animal.getAttributeBaseValue(Attributes.SCALE),
                scale,
                "the scale attribute");
    }

    private static void assertNear(
            GameTestHelper helper, double actual, double expected, String what) {
        helper.assertTrue(
                Math.abs(actual - expected) <= TOLERANCE,
                what + " is " + actual + ", expected " + expected);
    }
}
