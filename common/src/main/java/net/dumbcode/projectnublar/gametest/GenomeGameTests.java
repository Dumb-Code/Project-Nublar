package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GeneFactors;
import net.dumbcode.projectnublar.api.dinosaur.Morph;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GenomeEffects;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.item.DebugStick;
import net.dumbcode.projectnublar.registry.AttributesInit;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * GameTests of the genes (F1.5 Tasks 6 to 8): an animal gets its stats from its genome in {@link
 * GenomeEffects#apply}, once per change, each gene group reaches the value its reader uses, and the
 * hatch rolls each clone's own values. Each test spawns an animal as an egg hatch does, or hatches
 * it from an incubated egg, gives it a genome and checks it after its first ticks. Each runs in an
 * empty environment of its own ({@code ModGameTestProvider}, a species test). Run a test with
 * {@code /test run projectnublar:<name>}, where the name is the method name in lower case:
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
 *   <li>{@code twoeggsofonegenomehatchanimalswithdifferentvalues}
 *   <li>{@code ahighriskgenomehatchesariskbehaviourattheconfiguredchance}
 *   <li>{@code thedebugsticknamestheriskbehaviour}
 *   <li>{@code aneggitemcarriesnorolledvalue}
 * </ul>
 *
 * {@code areloadrebuildsonce} replaces the species records, so it runs only on the GameTest server
 * ({@link SpeciesRecordSwap}). {@code ahighriskgenomehatchesariskbehaviourattheconfiguredchance}
 * sets one risk number of the server file for its run and puts it back at the end.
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

    /**
     * For a value written from the same rule as the expected one: an attribute left at its default
     * (vanilla's jump strength 0.42 against 0.41998 at no jump gene) falls outside it.
     */
    private static final double WRITE_TOLERANCE = 1.0E-9D;

    private static final double SPEED_EDIT = 30D;
    private static final double HEALTH_EDIT = 20D;
    private static final double SIZE_EDIT = 20D;
    private static final double TEN_PERCENT = 10D;
    private static final double TWENTY_PERCENT = 20D;
    private static final double TWENTY_FIVE_PERCENT = 25D;
    private static final double FIFTY_PERCENT = 50D;
    private static final double FORTY_PERCENT = 40D;

    /** The herd size edit at the slider's low end at 100 % DNA ({@code editing.slider_range}). */
    private static final double HERD_EDIT = -30D;

    /** The highest rolled stat factor: 1 + {@code editing.variation_percent} 8 ÷ 100 (D725). */
    private static final double HIGHEST_ROLL = 1.08D;

    /** The herd of the herd size test: 3 rows of 5, as {@code HerdGameTests} stands its herds. */
    private static final int HERD_ROWS = 3;

    private static final int HERD_COLUMNS = 5;

    private static final BlockPos HERD_CORNER = new BlockPos(3, FLOOR_Y, 4);

    private static final int HERD_STEP_X = 4;

    private static final int HERD_STEP_Z = 5;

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

    /**
     * Ticks after the jump in which the animal lands: a 4-block jump rises and falls for about 20.
     */
    private static final int LAND_TICKS = 40;

    /** An adult: growth stage 4. */
    private static final int ADULT_STAGE = 4;

    /** The risky eggs of the risk behaviour test: each must hatch with a risk behaviour. */
    private static final int RISKY_EGGS = 4;

    /** The server file key of the abnormal behaviour chance per s² ({@code EditingConfig}). */
    private static final String ABNORMAL_PER_SHARE_SQUARED =
            "editing.risk.abnormal.per_share_squared";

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
     * Behaviour, today's reader: a -30 % herd size edit and the highest rolled herd size factor
     * give a Gallimimus herd room for exactly 15 ({@code group_size_max} 20 × 0.7 × 1.08 = 15.12):
     * fifteen such animals end in one herd, and a sixteenth beside it is refused. Two wrong readers
     * give room for 14 only, so the fifteen are no herd: the genome's gene value alone, which the
     * group capacity read before Task 7, and the pack size factor (a -30 % pack size edit with no
     * roll), which only a carnivore's group reads. A reader that ignores the gene gives room for
     * 20, so the sixteenth joins. The animals stand and start as in {@code
     * HerdGameTests.twentyGallimimusFormOneHerdOfTwenty}; the sixteenth runs the herd's own join
     * step ({@link JoinGroup}) once, as {@code HerdGameTests} does for a leftover herd.
     */
    public static void aHerdSizeEditChangesTheGroupCapacity(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        List<Dinosaur> animals = new ArrayList<>();
        for (int row = 0; row < HERD_ROWS; row++) {
            for (int column = 0; column < HERD_COLUMNS; column++) {
                BlockPos pos = HERD_CORNER.offset(HERD_STEP_X * column, 0, HERD_STEP_Z * row);
                animals.add(hatchHerdMember(helper, pos));
            }
        }
        double expectedFactor = (1 + HERD_EDIT / FULL_BAR) * HIGHEST_ROLL;
        Dinosaur[] extra = new Dinosaur[1];
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () ->
                                assertNear(
                                        helper,
                                        animals.get(0)
                                                .geneFactors()
                                                .factor(GeneInit.HERD_SIZE.get()),
                                        expectedFactor,
                                        "the herd size factor"))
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
     * The hatch roll (Task 8): two incubated eggs of one genome, a +30 % speed edit, hatch two
     * Velociraptors with different rolled values. Each one's movement speed is the base speed × 1.3
     * × its own rolled speed factor, so the two run at different speeds.
     */
    public static void twoEggsOfOneGenomeHatchAnimalsWithDifferentValues(GameTestHelper helper) {
        DinoData genome = raptorGenome();
        editSpeed(genome);
        List<Dinosaur> twins = hatchFromEggs(helper, genome, 2);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            CloneVariation first = twins.get(0).getDinoData().variation();
                            CloneVariation second = twins.get(1).getDinoData().variation();
                            helper.assertTrue(
                                    !first.isEmpty() && !second.isEmpty(),
                                    "an animal hatched with no rolled values");
                            helper.assertTrue(
                                    !first.equals(second),
                                    "two eggs of one genome hatched the same values");
                            checkRolledSpeed(helper, twins.get(0));
                            checkRolledSpeed(helper, twins.get(1));
                            helper.assertTrue(
                                    speedOf(twins.get(0)) != speedOf(twins.get(1)),
                                    "the two animals run at the same speed");
                        })
                .thenSucceed();
    }

    /**
     * The risk behaviour (Task 8): with the abnormal behaviour chance set to 100 % per s² in the
     * server file for this test, an egg with a donor at the most share (s = 1) always hatches one
     * of the four risk behaviours, and an egg with no donor and no edit (a chance of 0) never does.
     * The hatch reads the loaded file, not the defaults (10 %).
     */
    public static void aHighRiskGenomeHatchesARiskBehaviourAtTheConfiguredChance(
            GameTestHelper helper) {
        helper.assertTrue(NublarConfig.SERVER_SPEC.isLoaded(), "the server file is not loaded");
        ModConfigSpec.DoubleValue perShareSquared =
                NublarConfig.SERVER_SPEC.getValues().get(ABNORMAL_PER_SHARE_SQUARED);
        double before = perShareSquared.getAsDouble();
        helper.runBeforeTestEnd(() -> perShareSquared.set(before));
        perShareSquared.set(FULL_BAR);

        DinoData risky = raptorGenome();
        addDonor(risky, EntityTypes.SHEEP);
        List<Dinosaur> riskyAnimals = hatchFromEggs(helper, risky, RISKY_EGGS);
        Dinosaur plain = hatchFromEggs(helper, raptorGenome(), 1).get(0);
        for (Dinosaur animal : riskyAnimals) {
            helper.assertTrue(
                    animal.riskBehaviour() != RiskBehaviour.NONE,
                    "a genome with a risk behaviour chance of 1 hatched none");
        }
        helper.assertTrue(
                plain.riskBehaviour() == RiskBehaviour.NONE,
                "a genome with a chance of 0 hatched " + plain.riskBehaviour());
        helper.succeed();
    }

    /** The Debug Stick's info dump names the risk behaviour that an animal hatched with. */
    public static void theDebugStickNamesTheRiskBehaviour(GameTestHelper helper) {
        Dinosaur loner = hatch(helper, EntityInit.VELOCIRAPTOR.get(), genome -> {});
        CloneVariation rolled =
                new CloneVariation(
                        Map.of(),
                        1,
                        Morph.NONE,
                        Optional.of(Gender.FEMALE),
                        RiskBehaviour.LONER,
                        Map.of());
        loner.setDinoData(loner.getDinoData().withVariation(rolled));
        Dinosaur calm = hatch(helper, EntityInit.VELOCIRAPTOR.get(), genome -> {});
        helper.assertValueEqual(
                DebugStick.riskBehaviourLine(loner), "Risk behaviour: loner", "the loner's line");
        helper.assertValueEqual(
                DebugStick.riskBehaviourLine(calm), "Risk behaviour: none", "a calm animal's line");
        helper.succeed();
    }

    /**
     * An egg carries no rolled value: the incubated egg's genome has none before its hatch and
     * after it, and only the hatched animal has its values.
     */
    public static void anEggItemCarriesNoRolledValue(GameTestHelper helper) {
        DinoData genome = raptorGenome();
        editSpeed(genome);
        ItemStack eggs = eggsOf(genome, 2);
        DinoData before = eggs.get(DataComponentInit.DINO_DATA.get());
        helper.assertTrue(
                before != null && before.variation().isEmpty(), "the egg holds rolled values");

        Dinosaur hatched = useEgg(helper, eggs);

        DinoData after = eggs.get(DataComponentInit.DINO_DATA.get());
        helper.assertValueEqual(eggs.getCount(), 1, "the eggs left");
        helper.assertValueEqual(after, before, "the egg's genome after a hatch");
        helper.assertTrue(
                !hatched.getDinoData().variation().isEmpty(),
                "the hatched animal has no rolled values");
        helper.assertTrue(
                hatched.getDinoData().isGenderRolled(), "the hatched animal has no rolled gender");
        helper.succeed();
    }

    /** A Velociraptor genome at 100 %, as the Sequencer makes it. */
    private static DinoData raptorGenome() {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityInit.VELOCIRAPTOR.get());
        genome.setBasePercentage(FULL_BAR);
        return genome;
    }

    /** A stack of incubated eggs of one genome. */
    private static ItemStack eggsOf(DinoData genome, int count) {
        ItemStack eggs = new ItemStack(ItemInit.INCUBATED_EGG.get(), count);
        genome.saveTo(eggs);
        return eggs;
    }

    /** Hatches each egg of a stack of {@code count} eggs of one genome, as a player does. */
    private static List<Dinosaur> hatchFromEggs(GameTestHelper helper, DinoData genome, int count) {
        ItemStack eggs = eggsOf(genome, count);
        List<Dinosaur> hatched = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            hatched.add(useEgg(helper, eggs));
        }
        return hatched;
    }

    /**
     * Uses one egg of a stack on the floor below {@link #ANIMAL_POS}, as a player does, and returns
     * the animal that hatched ({@code IncubatedEggItem.useOn}).
     */
    private static Dinosaur useEgg(GameTestHelper helper, ItemStack eggs) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Set<Dinosaur> before = Set.copyOf(helper.getEntities(type));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, eggs);
        helper.useBlock(ANIMAL_POS.below(), player);
        List<Dinosaur> hatched = new ArrayList<>(helper.getEntities(type));
        hatched.removeAll(before);
        helper.assertValueEqual(hatched.size(), 1, "the animals that one egg hatched");
        return hatched.get(0);
    }

    /** The movement speed of a +30 % speed edit and the animal's own rolled speed factor. */
    private static void checkRolledSpeed(GameTestHelper helper, Dinosaur animal) {
        double rolled = animal.getDinoData().variation().statFactors().get(GeneInit.SPEED.get());
        assertNear(
                helper,
                speedOf(animal),
                Dinosaur.BASE_MOVEMENT_SPEED * 1.3 * rolled,
                "the rolled movement speed");
    }

    private static double speedOf(Dinosaur animal) {
        return animal.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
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

    /**
     * Spawns a Gallimimus of the herd size test as {@code HerdGameTests.hatch} spawns a herd member
     * (gender gene 1, full needs), with the -30 % herd and pack size edits and the highest rolled
     * herd size factor.
     */
    private static Dinosaur hatchHerdMember(GameTestHelper helper, BlockPos pos) {
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        Dinosaur dinosaur = helper.spawn(type, pos);
        DinoData genome = new DinoData();
        genome.setBaseDino(type);
        genome.setBasePercentage(FULL_BAR);
        genome.setGeneValue(GeneInit.GENDER.get(), 1D);
        genome.setGeneValue(GeneInit.HERD_SIZE.get(), HERD_EDIT);
        genome.setGeneValue(GeneInit.PACK_SIZE.get(), HERD_EDIT);
        CloneVariation roll =
                new CloneVariation(
                        Map.of(GeneInit.HERD_SIZE.get(), HIGHEST_ROLL),
                        1,
                        Morph.NONE,
                        Optional.empty(),
                        RiskBehaviour.NONE,
                        Map.of());
        dinosaur.setDinoData(genome.withVariation(roll));
        float energy = (float) dinosaur.getSpeciesData().stats().energy();
        dinosaur.setStartingNeeds((float) FULL_BAR, (float) FULL_BAR, energy);
        return dinosaur;
    }

    /** The base value of a mod attribute. */
    private static double modBase(Dinosaur animal, Attribute attribute) {
        return animal.getAttributeBaseValue(BuiltInRegistries.ATTRIBUTE.wrapAsHolder(attribute));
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
