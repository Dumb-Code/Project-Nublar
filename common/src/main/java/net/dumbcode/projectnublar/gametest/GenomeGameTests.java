package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.AnimalVariants;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EffectStamp;
import net.dumbcode.projectnublar.api.dinosaur.GeneFactors;
import net.dumbcode.projectnublar.api.dinosaur.GeneValues;
import net.dumbcode.projectnublar.api.dinosaur.GenomeRisk;
import net.dumbcode.projectnublar.api.dinosaur.GrowthCurve;
import net.dumbcode.projectnublar.api.dinosaur.HatchLedger;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.config.EditingConfig;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GenomeEffects;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.gametest.machine.SequencerGameTests;
import net.dumbcode.projectnublar.item.SyringeItem;
import net.dumbcode.projectnublar.registry.AttributesInit;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the genes (F1.5 Tasks 6 and 7): an animal gets its stats from its genome in {@link
 * GenomeEffects#apply}, once per change, and each gene group reaches the value its reader uses.
 * Each test spawns an animal as an egg hatch does, gives it a genome and checks it after its first
 * ticks. Each runs in an empty environment of its own ({@code ModGameTestProvider}, a species
 * test). {@link GenomeHatchGameTests} holds the hatch roll's tests and uses the helpers here. The
 * Sequencer rig hatches an unedited Tyrannosaurus. Run a test with {@code /test run
 * projectnublar:<name>}, where the name is the method name in lower case:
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
 *   <li>{@code thehighestjumplandswithnofalldamage}
 *   <li>{@code theaggressionintelligencetrustandoxygeneditsreachtheirattributes}
 *   <li>{@code aspeededitkeepshealthandlowersstamina}
 *   <li>{@code theeggandtheanimalreadonevalue}
 *   <li>{@code everychickenandparrotvariantcountsathalf}
 *   <li>{@code apacksizeeditchangesavelociraptorpackcapacity}
 *   <li>{@code therigstillmakesatyrannosaurus}
 * </ul>
 *
 * {@code areloadrebuildsonce} replaces the species records, so it runs only on the GameTest server
 * ({@link SpeciesRecordSwap}).
 */
public final class GenomeGameTests {
    /** The speed increase in percent shared by the genome and Sequencer edit tests. */
    public static final int SPEED_EDIT = 30;

    /** First walkable layer of the herd arena ({@code HerdGameTests.FLOOR_Y}). */
    private static final int FLOOR_Y = 1;

    static final BlockPos ANIMAL_POS = new BlockPos(12, FLOOR_Y, 12);

    /** Ticks for the first server tick and the stat rebuild to run. */
    static final int SETTLE_TICKS = 2;

    /** Ticks after a rebuild in which no second one may run: two growth passes. */
    private static final int WATCH_TICKS = 2 * GrowthCurve.PASS_TICKS;

    private static final double TOLERANCE = 1.0E-4D;

    /**
     * For a value written from the same rule as the expected one: an attribute left at its default
     * (vanilla's jump strength 0.42 against 0.41998 at no jump gene) falls outside it.
     */
    private static final double WRITE_TOLERANCE = 1.0E-9D;

    private static final double HEALTH_EDIT = 20D;
    private static final double SIZE_EDIT = 20D;
    private static final double TEN_PERCENT = 10D;
    private static final double TWENTY_PERCENT = 20D;
    private static final double TWENTY_FIVE_PERCENT = 25D;
    private static final double FIFTY_PERCENT = 50D;
    private static final double FORTY_PERCENT = 40D;

    /** The Social edit at the slider's low end at 100 % DNA ({@code editing.slider_range}). */
    private static final double SOCIAL_EDIT = -30D;

    /** The highest rolled stat factor: 1 + {@code editing.variation_percent} 8 ÷ 100 (D725). */
    private static final double HIGHEST_ROLL = 1.08D;

    /** The herd of the herd size test: 3 rows of 5, as {@code HerdGameTests} stands its herds. */
    private static final int HERD_ROWS = 3;

    private static final int HERD_COLUMNS = 5;

    /** The {@code group_size_max} of the swapped Gallimimus record of the herd size test. */
    private static final int HERD_SIZE_MAX = 20;

    private static final BlockPos HERD_CORNER = new BlockPos(3, FLOOR_Y, 4);

    private static final int HERD_STEP_X = 4;

    private static final int HERD_STEP_Z = 5;

    /** The jump edit at the slider's end at 100 % DNA ({@code editing.slider_range.at_full}). */
    private static final double JUMP_EDIT = 30D;

    /** A donor at the most share that one donor can have ({@code editing.donor_max_share}). */
    private static final double DONOR_SHARE = 50D;

    /** A whole, in percent. */
    static final double FULL_BAR = 100D;

    /** The hunger and the thirst maximum of a Velociraptor ({@code stats} of its file). */
    private static final double VELOCIRAPTOR_HUNGER = 27;

    private static final double VELOCIRAPTOR_THIRST = 23;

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

    /**
     * Ticks after the jump in which the animal lands: a 4-block jump rises and falls for about 20.
     */
    private static final int LAND_TICKS = 40;

    /** An adult: growth stage 4. */
    private static final double ADULT = 1;

    /** The animals of each small group of the Social test: one more than the group's room. */
    private static final int SMALL_GROUP = 5;

    /**
     * The small group's room: {@code group_size_max} 6 of the Velociraptor and the Triceratops ×
     * the Social factor 0.7, 4.2.
     */
    private static final int SMALL_GROUP_ROOM = 4;

    private static final int SMALL_GROUP_STEP_X = 3;

    /** The server file key of the rolled spread of each stat ({@code EditingConfig}). */
    private static final String VARIATION_PERCENT = "editing.variation_percent";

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
     * maximum health, attack damage and armour, its walk speed, and its species' adult scale.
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
     * new generation, as a reload makes), the animal has new gene factors after its next growth
     * pass and keeps them on the ticks after, and its edit still holds. The test puts the loaded
     * records back as {@code HerdGameTests.speciesChangeReachesALivingAnimal} does.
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
                        GrowthCurve.PASS_TICKS,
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
     * A +20 % size edit makes a Tyrannosaurus 1.2 times the size of its species: its model has 1.2
     * times the species' render scale, and with the scale attribute on that attribute is 1.2.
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
                            assertNear(
                                    helper,
                                    rex.scaleFactor(),
                                    1.2 * rex.adultScaleOffset(),
                                    "the size");
                            if (rex.getEntityData().get(Dinosaur.SCALE_MODE)) {
                                assertNear(
                                        helper,
                                        rex.getAttributeBaseValue(Attributes.SCALE),
                                        1.2,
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
                                    VELOCIRAPTOR_THIRST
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
                                    VELOCIRAPTOR_HUNGER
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
     * Behaviour, today's reader: a -30 % Social edit and the highest rolled Social factor give a
     * Gallimimus herd room for exactly 15 ({@code group_size_max} 20 × 0.7 × 1.08 = 15.12): fifteen
     * such animals end in one herd, and a sixteenth beside it is refused. A reader of the genome's
     * gene value alone, which the group capacity read before Task 7, gives room for 14 only, so the
     * fifteen are no herd. A reader that ignores the gene gives room for 20, so the sixteenth
     * joins. The animals stand and start as in {@code
     * HerdGameTests.twentyGallimimusFormOneHerdOfTwenty}; the sixteenth runs the herd's own join
     * step ({@link JoinGroup}) once, as {@code HerdGameTests} does for a leftover herd.
     *
     * <p>The 20 comes from a swapped species record ({@link HerdScenes#swapCapacity}); the shipped
     * file gives a herd at most 12. So with {@code /test run} in a normal world the test fails at
     * once and changes nothing.
     */
    public static void aHerdSizeEditChangesTheGroupCapacity(GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        HerdScenes.swapCapacity(helper, EntityInit.GALLIMIMUS.get(), HERD_SIZE_MAX);
        HerdGameTests.removeLeftoverDinosaurs(helper);
        List<Dinosaur> animals = new ArrayList<>();
        for (int row = 0; row < HERD_ROWS; row++) {
            for (int column = 0; column < HERD_COLUMNS; column++) {
                BlockPos pos = HERD_CORNER.offset(HERD_STEP_X * column, 0, HERD_STEP_Z * row);
                animals.add(hatchHerdMember(helper, pos));
            }
        }
        double expectedFactor = (1 + SOCIAL_EDIT / FULL_BAR) * HIGHEST_ROLL;
        Dinosaur[] extra = new Dinosaur[1];
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () ->
                                assertNear(
                                        helper,
                                        animals.get(0).geneFactors().factor(GeneInit.SOCIAL.get()),
                                        expectedFactor,
                                        "the Social factor"))
                .thenWaitUntil(() -> {
                    DinoGroup first = GroupManager.groupOf(animals.get(0));
                    helper.assertTrue(
                            HerdGameTests.herdOf(animals) != null,
                            "the "
                                    + animals.size()
                                    + " animals are not one herd (the first animal's herd"
                                    + " has "
                                    + (first == null ? 0 : first.size())
                                    + " members)");
                })
                .thenExecute(() -> {
                    extra[0] = hatchHerdMember(helper, besideTheHerd(helper, animals));
                })
                .thenExecuteAfter(SETTLE_TICKS, () -> checkTheHerdIsFull(helper, animals, extra[0]))
                .thenSucceed();
    }

    /** Where a sixteenth animal stands: on the first herd member's block, inside its join reach. */
    private static BlockPos besideTheHerd(GameTestHelper helper, List<Dinosaur> herd) {
        return helper.relativePos(herd.get(0).blockPosition());
    }

    /**
     * The herd is full at 15: the extra animal's join step leaves it out of the herd, and the herd
     * keeps its 15 members.
     */
    private static void checkTheHerdIsFull(
            GameTestHelper helper, List<Dinosaur> herd, Dinosaur extra) {
        ServerLevel level = helper.getLevel();
        new JoinGroup<Dinosaur>().tryStart(level, extra, level.getGameTime());
        DinoGroup group = GroupManager.groupOf(herd.get(0));
        helper.assertTrue(
                group == null || GroupManager.groupOf(extra) != group,
                "a sixteenth animal joined a herd whose capacity is 15 (it has "
                        + (group == null ? 0 : group.size())
                        + " members)");
        helper.assertTrue(
                HerdGameTests.herdOf(herd) != null,
                "the herd of " + herd.size() + " broke up after the sixteenth animal came");
    }

    /**
     * Behaviour, the founder's reader: Social sizes the pack of a carnivore and the herd of a
     * herbivore. Five Velociraptors, then five Triceratops, with a -30 % Social edit get a group
     * with room for 4 ({@code group_size_max} 6 × 0.7 = 4.2). A reader that ignores the gene for
     * one of the two gives it room for 6, so its fifth animal would join.
     */
    public static void aPackSizeEditChangesAVelociraptorPackCapacity(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        checkSmallGroupRoom(helper, EntityInit.VELOCIRAPTOR.get());
        checkSmallGroupRoom(helper, EntityInit.TRICERATOPS.get());
        helper.succeed();
    }

    /**
     * Checks the group of five animals of one species. Each runs the group's own join step ({@link
     * JoinGroup}) once, in a row, before any tick, so four end in one group and the fifth stays
     * out.
     */
    private static void checkSmallGroupRoom(
            GameTestHelper helper, EntityType<? extends Dinosaur> type) {
        String species = EntityType.getKey(type).getPath();
        List<Dinosaur> animals = new ArrayList<>();
        for (int i = 0; i < SMALL_GROUP; i++) {
            BlockPos pos = ANIMAL_POS.offset(SMALL_GROUP_STEP_X * (i - SMALL_GROUP / 2), 0, 0);
            animals.add(hatchGroupMember(helper, type, pos));
        }
        assertNear(
                helper,
                animals.get(0).geneFactors().factor(GeneInit.SOCIAL.get()),
                1 + SOCIAL_EDIT / FULL_BAR,
                "the Social factor of " + species);

        ServerLevel level = helper.getLevel();
        for (Dinosaur animal : animals) {
            new JoinGroup<Dinosaur>().tryStart(level, animal, level.getGameTime());
        }

        DinoGroup group = GroupManager.groupOf(animals.get(0));
        helper.assertValueEqual(
                group == null ? 0 : group.size(),
                SMALL_GROUP_ROOM,
                "the members of the group of " + species);
        helper.assertTrue(
                GroupManager.groupOf(animals.get(SMALL_GROUP - 1)) == null,
                "a fifth " + species + " joined a group whose room is " + SMALL_GROUP_ROOM);
    }

    /**
     * Spawns an animal of the small group test as {@link #hatchHerdMember} spawns a herd member,
     * with a -30 % Social edit and no roll.
     */
    private static Dinosaur hatchGroupMember(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, BlockPos pos) {
        Dinosaur dinosaur = helper.spawn(type, pos);
        DinoData genome = new DinoData();
        genome.setBaseDino(type);
        genome.setBasePercentage(FULL_BAR);
        genome.setGeneValue(GeneInit.GENDER.get(), 1D);
        genome.setGeneValue(GeneInit.SOCIAL.get(), SOCIAL_EDIT);
        dinosaur.setDinoData(genome);
        float energy = (float) dinosaur.getSpeciesData().stats().energy();
        dinosaur.setStartingNeeds(
                DinoNeedsUtils.getMaxHunger(dinosaur),
                DinoNeedsUtils.getMaxThirst(dinosaur),
                energy);
        return dinosaur;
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
     * donor or a jump edit (D575): its jump factor is 1, and the rebuild writes the jump strength
     * of no jump gene. That strength is not vanilla's default of 0.42, which an attribute that the
     * rebuild does not write keeps.
     */
    public static void aLargeSpeciesGainsNoJump(GameTestHelper helper) {
        Dinosaur rex = hatch(helper, EntityInit.TYRANNOSAURUS_REX.get(), GenomeGameTests::mostJump);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertWritten(
                                    helper,
                                    rex.geneFactors().factor(GeneInit.JUMP.get()),
                                    1,
                                    "the jump factor");
                            assertWritten(
                                    helper,
                                    rex.getAttributeBaseValue(Attributes.JUMP_STRENGTH),
                                    GenomeEffects.jumpStrengthOf(1),
                                    "the jump strength");
                        })
                .thenSucceed();
    }

    /**
     * Survival: the highest jump lifts a Velociraptor's feet more than vanilla's safe fall distance
     * of 3 blocks, and the landing does not hurt it. Its safe fall distance rises by the height
     * that the jump gains, as vanilla's Jump Boost raises it. It runs in the forest template, for
     * the jump's headroom, as {@link #theMaximumJumpEditClearsTheLowPostAndNotTheHighPost} does.
     */
    public static void theHighestJumpLandsWithNoFallDamage(GameTestHelper helper) {
        Dinosaur raptor = hatch(helper, EntityInit.VELOCIRAPTOR.get(), GenomeGameTests::mostJump);
        double[] rise = {0, Double.NEGATIVE_INFINITY};
        float[] health = {0, Float.MAX_VALUE};
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            helper.assertTrue(raptor.onGround(), "the animal is not on the floor");
                            rise[0] = raptor.getY();
                            health[0] = raptor.getHealth();
                            raptor.jumpFromGround();
                        })
                .thenExecuteFor(
                        LAND_TICKS,
                        () -> {
                            rise[1] = Math.max(rise[1], raptor.getY() - rise[0]);
                            health[1] = Math.min(health[1], raptor.getHealth());
                        })
                .thenExecute(() -> {
                    helper.assertTrue(
                            rise[1] > Entity.BASE_SAFE_FALL_DISTANCE && raptor.onGround(),
                            "the feet rose "
                                    + rise[1]
                                    + " blocks and the animal is not back on the floor");
                    assertNear(helper, health[1], health[0], "the health after the landing");
                })
                .thenSucceed();
    }

    /**
     * Behaviour and survival, each attribute from its own gene: +10 % aggression, +20 %
     * intelligence, +25 % tamability and +40 % underwater capacity make a Velociraptor's aggression
     * and intelligence 1.1 and 1.2 times their {@code carried_over} values, its trust threshold the
     * {@code carried_over} value ÷ 1.25, and vanilla's oxygen bonus 0.4. The four edits differ, so
     * a reader of the wrong gene fails.
     */
    public static void theAggressionIntelligenceTrustAndOxygenEditsReachTheirAttributes(
            GameTestHelper helper) {
        Dinosaur raptor =
                hatch(
                        helper,
                        EntityInit.VELOCIRAPTOR.get(),
                        genome -> {
                            genome.setGeneValue(GeneInit.AGGRESSION.get(), TEN_PERCENT);
                            genome.setGeneValue(GeneInit.INTELLIGENCE.get(), TWENTY_PERCENT);
                            genome.setGeneValue(GeneInit.TAMABILITY.get(), TWENTY_FIVE_PERCENT);
                            genome.setGeneValue(GeneInit.UNDERWATER_CAPACITY.get(), FORTY_PERCENT);
                        });
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            SpeciesData.CarriedOver species = raptor.getSpeciesData().carriedOver();
                            assertNear(
                                    helper,
                                    modBase(raptor, AttributesInit.DINO_AGGRESSION.get()),
                                    species.aggressionLevel() * 1.1,
                                    "the aggression attribute");
                            assertNear(
                                    helper,
                                    modBase(raptor, AttributesInit.DINO_INTELLIGENCE.get()),
                                    species.intelligence() * 1.2,
                                    "the intelligence attribute");
                            assertNear(
                                    helper,
                                    modBase(raptor, AttributesInit.TRUST_SCORE.get()),
                                    species.tamingTrustThreshold() / 1.25,
                                    "the trust threshold");
                            assertNear(
                                    helper,
                                    raptor.getAttributeBaseValue(Attributes.OXYGEN_BONUS),
                                    0.4,
                                    "the oxygen bonus");
                        })
                .thenSucceed();
    }

    /**
     * Balance: a +20 % speed edit lowers a Velociraptor's stamina maximum by 5 %, the trade-off
     * strength of one edit (25 %) of the gain, and leaves its maximum health that of an unedited
     * one (D869). The unedited one pays nothing for the intelligence of its species, not in
     * Fertility and not in Composure (D867).
     */
    public static void aSpeedEditKeepsHealthAndLowersStamina(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur fast =
                hatch(
                        helper,
                        type,
                        genome -> genome.setGeneValue(GeneInit.SPEED.get(), TWENTY_PERCENT));
        Dinosaur unedited = hatch(helper, type, genome -> {});
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            SpeciesData species = unedited.getSpeciesData();
                            double stamina = species.stats().energy();
                            assertNear(
                                    helper,
                                    fast.getMaxHealth(),
                                    unedited.getMaxHealth(),
                                    "the maximum health of the fast animal");
                            assertNear(
                                    helper,
                                    DinoNeedsUtils.getMaxStamina(fast),
                                    stamina * 0.95,
                                    "the stamina maximum of the fast animal");
                            assertNear(
                                    helper,
                                    DinoNeedsUtils.getMaxStamina(unedited),
                                    stamina,
                                    "the stamina maximum of the unedited animal");
                            assertNear(
                                    helper,
                                    modBase(unedited, AttributesInit.DINO_FERTILITY.get()),
                                    species.carriedOver().fertilityChance(),
                                    "the fertility of the unedited animal");
                            assertNear(
                                    helper,
                                    unedited.geneFactors().factor(GeneInit.STRESS_TOLERANCE.get()),
                                    1,
                                    "the composure factor of the unedited animal");
                        })
                .thenSucceed();
    }

    /**
     * Balance: the egg item, the Edit tab and the hatched animal read one value of a gene. An egg
     * has a wolf donor at the most share and a +20 % speed edit, and it hatches with a rolled
     * spread of 0. The speed is the same in the egg's tooltip values, in {@link GeneValues}, which
     * the Edit tab shows, and in the animal. The egg lists only edited genes, so the costs and the
     * wolf's tamability are compared between {@link GeneValues} and the animal.
     */
    public static void theEggAndTheAnimalReadOneValue(GameTestHelper helper) {
        DinoData genome = raptorWithDonor(EntityTypes.WOLF, null);
        genome.setGeneValue(GeneInit.SPEED.get(), TWENTY_PERCENT);
        ItemStack egg = new ItemStack(ItemInit.INCUBATED_EGG.get());
        genome.saveTo(egg);
        DinoData inEgg = DinoData.fromStack(egg);
        GeneValues values = valuesOf(inEgg);
        double speed = values.percent(GeneInit.SPEED.get());
        helper.assertTrue(speed > TWENTY_PERCENT, "the wolf gives no speed: " + values);
        Map<String, Double> shown = inEgg.eggValues().effects();
        assertNear(helper, shown.getOrDefault("speed", 0D), speed, "the speed that the egg shows");
        Dinosaur animal = hatchWithNoSpread(helper, egg);

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> checkOneValue(helper, animal, values))
                .thenSucceed();
    }

    /**
     * Hatches an egg whose animal rolls no spread: each rolled stat factor is 1. The hatch rolls
     * and saves the factors in this call, so the server file has its own value again at the end of
     * it. {@code runBeforeTestEnd} runs only near the time limit, not after an early success.
     */
    private static Dinosaur hatchWithNoSpread(GameTestHelper helper, ItemStack egg) {
        ModConfigSpec.DoubleValue spread =
                NublarConfig.SERVER_SPEC.getValues().get(VARIATION_PERCENT);
        double before = spread.getAsDouble();
        spread.set(0D);
        try {
            return EggTestSupport.hatchEgg(helper, egg);
        } finally {
            spread.set(before);
        }
    }

    /** The animal's genes have the values, and the wolf's gains cost energy and fertility. */
    private static void checkOneValue(GameTestHelper helper, Dinosaur animal, GeneValues values) {
        for (var gene :
                List.of(
                        GeneInit.SPEED,
                        GeneInit.ENERGY,
                        GeneInit.TAMABILITY,
                        GeneInit.FERTILITY,
                        GeneInit.STRESS_TOLERANCE)) {
            assertNear(
                    helper,
                    GenomeEffects.percentOf(animal.geneFactors().factor(gene.get())),
                    values.percent(gene.get()),
                    "the animal's " + gene.getId().getPath());
        }
        double fertility = values.percent(GeneInit.FERTILITY.get());
        double composure = values.percent(GeneInit.STRESS_TOLERANCE.get());
        helper.assertTrue(
                values.percent(GeneInit.ENERGY.get()) < 0 && fertility < 0,
                "the gains cost nothing: " + values);
        assertNear(helper, composure, fertility / 2, "the composure cost");
        assertNear(
                helper,
                modBase(animal, AttributesInit.DINO_FERTILITY.get()),
                animal.getSpeciesData().carriedOver().fertilityChance()
                        * (1 + fertility / FULL_BAR),
                "the fertility attribute");
    }

    /**
     * Balance: with the loaded entity tags, half chicken or half parrot DNA of any variant counts
     * as a quarter in the genome risk (s = 0.5), and half wolf DNA in full (s = 1) (D868). What the
     * chicken and the parrot give a gene stays whole.
     */
    public static void everyChickenAndParrotVariantCountsAtHalf(GameTestHelper helper) {
        for (var donor : List.of(EntityTypes.CHICKEN, EntityTypes.PARROT)) {
            List<String> variants = AnimalVariants.all(donor, helper.getLevel().registryAccess());
            helper.assertTrue(variants.size() > 1, "no variants of " + donor);
            for (String variant : variants) {
                checkRiskShare(helper, raptorWithDonor(donor, variant), DONOR_SHARE / 2);
            }

            DinoData genome = raptorWithDonor(donor, null);
            checkRiskShare(helper, genome, DONOR_SHARE / 2);
            double intelligence = genome.getGeneValue(GeneInit.INTELLIGENCE.get());
            helper.assertTrue(intelligence != 0, donor + " has no intelligence value");
            assertNear(
                    helper,
                    valuesOf(genome).percent(GeneInit.INTELLIGENCE.get()),
                    intelligence,
                    "the intelligence from " + donor);
        }
        checkRiskShare(helper, raptorWithDonor(EntityTypes.WOLF, null), DONOR_SHARE);
        helper.succeed();
    }

    /** The risk of a genome with no edit is that of a donor share of {@code expectedShare}. */
    private static void checkRiskShare(
            GameTestHelper helper, DinoData genome, double expectedShare) {
        RiskCoefficients coefficients = RiskCoefficients.DEFAULTS;
        helper.assertValueEqual(
                GenomeRisk.evaluate(genome, coefficients),
                GenomeRisk.evaluate(expectedShare, 0, coefficients),
                "the risk with the donors " + genome.getEntityPercentages());
    }

    /** A Velociraptor genome with a donor of one variant at {@link #DONOR_SHARE}. */
    private static DinoData raptorWithDonor(EntityType<?> donor, @Nullable String variant) {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityInit.VELOCIRAPTOR.get());
        genome.setBasePercentage(FULL_BAR - DONOR_SHARE);
        genome.addEntity(new DinoData.EntityInfo(donor, variant), DONOR_SHARE);
        return genome;
    }

    /**
     * A genome's values by {@link GeneValues}, with the gene data and the server file that the Edit
     * tab reads. The gene table comes from a stamp, because this package may name no gene class
     * (the note of the package {@code gametest.gene}).
     */
    private static GeneValues valuesOf(DinoData genome) {
        EffectStamp now =
                EffectStamp.of(
                        SpeciesRegistry.generation(), genome, ADULT, RuleReloads.count(), true);
        BaseSpecies base = BaseSpecies.of(genome.getBaseDino(), SpeciesRegistry::get);
        EditingConfig editing = NublarConfig.editing();
        return GeneValues.of(
                genome, now.genes(), base.noDonorJump(), editing.gates(), editing.risk());
    }

    /**
     * Spawns an adult for attribute tests with its own species at 100 % and the given edits. Its
     * first server tick fixes its size mode and rebuilds its stats.
     */
    static Dinosaur hatch(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, Consumer<DinoData> edits) {
        Dinosaur dinosaur = helper.spawn(type, ANIMAL_POS);
        DinoData genome = new DinoData();
        genome.setBaseDino(type);
        genome.setBasePercentage(100D);
        edits.accept(genome);
        dinosaur.setDinoData(genome);
        return dinosaur;
    }

    /**
     * Spawns a Gallimimus of the herd size test as {@code HerdGameTests.hatch} spawns a herd member
     * (gender gene 1, full needs), with the -30 % Social edit and the highest rolled Social factor.
     */
    private static Dinosaur hatchHerdMember(GameTestHelper helper, BlockPos pos) {
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        Dinosaur dinosaur = helper.spawn(type, pos);
        DinoData genome = new DinoData();
        genome.setBaseDino(type);
        genome.setBasePercentage(FULL_BAR);
        genome.setGeneValue(GeneInit.GENDER.get(), 1D);
        genome.setGeneValue(GeneInit.SOCIAL.get(), SOCIAL_EDIT);
        CloneVariation roll =
                new CloneVariation(
                        Map.of(GeneInit.SOCIAL.get(), HIGHEST_ROLL),
                        1,
                        Optional.empty(),
                        RiskBehaviour.NONE,
                        Map.of(),
                        Map.of());
        dinosaur.setDinoData(genome.withVariation(roll));
        float energy = (float) dinosaur.getSpeciesData().stats().energy();
        dinosaur.setStartingNeeds(
                DinoNeedsUtils.getMaxHunger(dinosaur),
                DinoNeedsUtils.getMaxThirst(dinosaur),
                energy);
        return dinosaur;
    }

    /** The base value of a mod attribute. */
    private static double modBase(Dinosaur animal, Attribute attribute) {
        return animal.getAttributeBaseValue(BuiltInRegistries.ATTRIBUTE.wrapAsHolder(attribute));
    }

    /** The tester's rig still synthesizes and hatches a Tyrannosaurus without a player edit. */
    public static void theRigStillMakesATyrannosaurus(GameTestHelper helper) {
        SequencerBlockEntity rig = rigForSynthesis(helper);
        synthesizeAndHatchRex(
                helper,
                rig,
                animal ->
                        helper.assertTrue(
                                animal.getDinoData().sourceDrive().isEmpty(),
                                "the unedited rig genome acquired a source drive"));
    }

    /**
     * Stocks a powered Sequencer with the real rig, then with the inputs and the full drive of a
     * synthesis ({@link SequencerMachine#rigSynthesis}) and the machine chain's ten-tick dev chip.
     */
    public static SequencerBlockEntity rigForSynthesis(GameTestHelper helper) {
        SequencerBlockEntity sequencer =
                SequencerGameTests.placeAssembled(helper, SequencingFixtures.MASTER);
        SequencingFixtures.placeGenerator(helper, SequencingFixtures.MASTER);
        ServerLevel level = helper.getLevel();
        var server = level.getServer();
        var source =
                server.createCommandSourceStack()
                        .withLevel(level)
                        .withPosition(Vec3.atCenterOf(sequencer.getBlockPos()))
                        .withSuppressedOutput();
        server.getCommands().performPrefixedCommand(source, "projectnublar machine rig sequencer");
        SequencerMachine.rigSynthesis(sequencer);
        sequencer.setItem(
                SequencerMachine.SLOT_CHIP, new ItemStack(ItemInit.DEV_COMPUTER_CHIP.get()));
        return sequencer;
    }

    /**
     * Checks the dinosaur-embryo syringe of a synthesis, hatches its genome and checks the animal
     * after its first ticks. {@code HatchLedger.collect} clears this drive's waiting hatches from
     * the shared ledger.
     */
    public static void synthesizeAndHatchRex(
            GameTestHelper helper, SequencerBlockEntity sequencer, Consumer<Dinosaur> check) {
        DinoData expected = sequencer.getDinoData().copy();
        int output = SequencerMachine.SLOT_SYNTHESIS_OUTPUT;
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(sequencer.canSynth(), "cannot synthesize"))
                .thenExecute(sequencer::toggleSynth)
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                SyringeItem.isDinoEmbryo(sequencer.getItem(output)),
                                "synthesis produced no dinosaur-embryo syringe"))
                .thenExecute(() -> {
                    DinoData genome = DinoData.fromStack(sequencer.removeItem(output, 1));
                    helper.assertValueEqual(genome, expected, "the synthesized genome");
                    hatchRexEgg(helper, genome);
                    HatchLedger.of(helper.getLevel()).collect(SequencingFixtures.drive(sequencer));
                })
                .thenExecuteAfter(SETTLE_TICKS, () -> check.accept(onlyRex(helper)))
                .thenSucceed();
    }

    /** Uses one incubated egg on the arena floor and returns the only live Tyrannosaurus there. */
    public static Dinosaur hatchRexEgg(GameTestHelper helper, DinoData genome) {
        helper.assertTrue(
                genome.getBaseDino() == EntityInit.TYRANNOSAURUS_REX.get(),
                "expected a Tyrannosaurus egg, got " + genome.getBaseDino());
        ItemStack egg = new ItemStack(ItemInit.INCUBATED_EGG.get());
        genome.saveTo(egg);
        EggTestSupport.hatchEgg(helper, egg);
        return onlyRex(helper);
    }

    private static Dinosaur onlyRex(GameTestHelper helper) {
        List<? extends Dinosaur> animals = helper.getEntities(EntityInit.TYRANNOSAURUS_REX.get());
        helper.assertValueEqual(animals.size(), 1, "Tyrannosaurus hatchlings in the arena");
        return animals.getFirst();
    }

    /** Saves and reloads the hatchling off-world and returns its genome. */
    public static DinoData savedGenome(GameTestHelper helper, Dinosaur animal) {
        Entity loaded =
                EntityType.loadEntityRecursive(
                        animal.getType(),
                        DinosaurSaveGameTests.save(helper, animal),
                        helper.getLevel(),
                        EntitySpawnReason.LOAD,
                        entity -> entity);
        helper.assertTrue(loaded instanceof Dinosaur, "the hatchling loaded as " + loaded);
        return ((Dinosaur) loaded).getDinoData();
    }

    /** The +30 % speed edit. */
    static void editSpeed(DinoData genome) {
        genome.setGeneValue(GeneInit.SPEED.get(), SPEED_EDIT);
    }

    /** Makes a donor's share {@link #DONOR_SHARE} and the base species' share the rest. */
    static void addDonor(DinoData genome, EntityType<?> donor) {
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

    /**
     * The movement speed of a Velociraptor with a +30 % speed edit, base and value: 0.223473 ×
     * √1.3, for 30 % more ground speed.
     */
    private static void checkSpeed(GameTestHelper helper, Dinosaur animal) {
        double expected = 0.254_798;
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

    /** The stats of the species record, a Tyrannosaurus's speed and the size at gene 0. */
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
                0.223_473,
                "the movement speed");
        assertNear(helper, animal.scaleFactor(), animal.adultScaleOffset(), "the size");
        assertNear(
                helper, animal.getAttributeBaseValue(Attributes.SCALE), 1D, "the scale attribute");
    }

    static void assertNear(GameTestHelper helper, double actual, double expected, String what) {
        assertWithin(helper, actual, expected, TOLERANCE, what);
    }

    /** Checks a value that the rebuild writes from the same rule as {@code expected}. */
    private static void assertWritten(
            GameTestHelper helper, double actual, double expected, String what) {
        assertWithin(helper, actual, expected, WRITE_TOLERANCE, what);
    }

    private static void assertWithin(
            GameTestHelper helper, double actual, double expected, double tolerance, String what) {
        helper.assertTrue(
                Math.abs(actual - expected) <= tolerance,
                what + " is " + actual + ", expected " + expected);
    }
}
