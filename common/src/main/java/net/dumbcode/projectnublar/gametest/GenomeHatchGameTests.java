package net.dumbcode.projectnublar.gametest;

import it.unimi.dsi.fastutil.HashCommon;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.ChimeraSplit;
import net.dumbcode.projectnublar.api.dinosaur.CloneRoll;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.ColourDistance;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.api.dinosaur.EggOrigin;
import net.dumbcode.projectnublar.api.dinosaur.EyeSide;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.GrowthClock;
import net.dumbcode.projectnublar.api.dinosaur.HatchInput;
import net.dumbcode.projectnublar.api.dinosaur.HornLook;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerTint;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.Palette;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.PiebaldPattern;
import net.dumbcode.projectnublar.api.dinosaur.PigmentCondition;
import net.dumbcode.projectnublar.api.dinosaur.PigmentGene;
import net.dumbcode.projectnublar.api.dinosaur.PigmentGenes;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.dinosaur.VitiligoPattern;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.item.DebugStick;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.UUIDUtil;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * GameTests of the hatch roll (F1.5 Task 8): each animal rolls its own values once, at its hatch or
 * its birth, and the egg keeps none. Each test hatches Velociraptors from incubated eggs as a
 * player does, or spawns them as {@link GenomeGameTests} does, and checks their rolled values. Each
 * runs in an empty environment of its own ({@code ModGameTestProvider}, a species test). Run a test
 * with {@code /test run projectnublar:<name>}, where the name is the method name in lower case:
 *
 * <ul>
 *   <li>{@code twoeggsofonegenomehatchanimalswithdifferentvalues}
 *   <li>{@code ahighriskgenomehatchesariskbehaviourattheconfiguredchance}
 *   <li>{@code thedebugsticknamestheriskbehaviour}
 *   <li>{@code thedebugsticknamestheskinsetthecopiesandthelook}
 *   <li>{@code aneggitemcarriesnorolledvalue}
 *   <li>{@code abredyoungrollsitsownvalues}
 *   <li>{@code ahatchlingstartswithfullstaminaatitseditedmaximum}
 *   <li>{@code astoredpickturnssureonlybyaclickateightypercent}
 *   <li>{@code astoredpickstaysunsureateightypercentwhiletwogeneeditsfilltheslots}
 *   <li>{@code alabclonehasnotwolayersofthesameshade}
 *   <li>{@code abredyoungneverrunsthefamilydraw}
 *   <li>{@code abredyoungkeepstwocloseinheritedcolours}
 *   <li>{@code ananimalsavedbeforeloadswithitscolours}
 *   <li>{@code ahatchedtriceratopskeepsitshornsoversaveandload}
 *   <li>{@code colourseditedsurvivessaveandload}
 * </ul>
 *
 * {@code ahighriskgenomehatchesariskbehaviourattheconfiguredchance} sets one risk number of the
 * server file for its run and puts it back at the end. {@code abredyoungneverrunsthefamilydraw} and
 * {@code thedebugsticknamestheskinsetthecopiesandthelook} do the same with the Velociraptor's
 * species record, so they run only on the GameTest server ({@link SpeciesRecordSwap}).
 */
public final class GenomeHatchGameTests {
    /** The risky eggs of the risk behaviour test: each must hatch with a risk behaviour. */
    private static final int RISKY_EGGS = 4;

    /** The server file key of the abnormal behaviour chance per s² ({@code EditingConfig}). */
    private static final String ABNORMAL_PER_SHARE_SQUARED =
            "editing.risk.abnormal.per_share_squared";

    /** The mother's rolled speed factor in the breeding test: inside ±8 %, and not 1. */
    private static final double MOTHERS_SPEED_FACTOR = 1.0625D;

    /**
     * The energy edit of the stamina test: with a rolled factor of 0.92 or more the stamina maximum
     * is at least 1.104 times the species' energy, so a bar at the species' energy is below it.
     */
    private static final double ENERGY_EDIT = 20D;

    /** The two small gene edits of the full-slots test: inside the slider range at 75 % DNA. */
    private static final double SMALL_EDIT = 5D;

    /** The Tyrannosaurus DNA on the drive of the two sure-flag tests before their last sample. */
    private static final double DNA_BEFORE = 0.75D;

    /** The last sample of the two sure-flag tests: it takes the drive to 80 %, the threshold. */
    private static final double LAST_SAMPLE = 0.05D;

    /** The clones of the shade test. */
    private static final int SHADE_CLONES = 100;

    /** The eggs that the shade test tries: most of them hatch. */
    private static final int MAX_SHADE_EGGS = 1000;

    /** The baby of the clones that this class rolls with no egg. */
    private static final UUID BABY = UUID.fromString("00000000-0000-0000-0000-0000000000b1");

    /** The young of the family test. */
    private static final int FAMILY_YOUNG = 50;

    /** The second skin set of the Velociraptor in the Debug Stick's look test. */
    private static final String LOOK_SET = "debug_set";

    private static final VariantLayer BASE = VariantLayer.ownSet("base");
    private static final VariantLayer BELLY = VariantLayer.ownSet("belly");
    private static final VariantLayer BACK = VariantLayer.ownSet("back");

    /**
     * Two browns closer than the least difference of two layers ({@code colors.min_difference}).
     */
    private static final LayerColour BROWN = LayerColour.of(0x806040);

    private static final LayerColour NEAR_BROWN = LayerColour.of(0x886440);

    /**
     * The movement attribute of a Velociraptor hatchling: 0.223473 × √0.6, for 60 % of the ground
     * speed.
     */
    private static final double HATCHLING_SPEED = 0.173_101;

    private GenomeHatchGameTests() {
        throw new AssertionError("No GenomeHatchGameTests instances");
    }

    /**
     * Two incubated eggs of one genome, a +30 % speed edit, hatch two Velociraptors with different
     * rolled values. Each one's movement speed is a hatchling's, 0.173101 × √(1.3 × its own rolled
     * speed factor), so the two run at different speeds.
     */
    public static void twoEggsOfOneGenomeHatchAnimalsWithDifferentValues(GameTestHelper helper) {
        DinoData genome = raptorGenome();
        GenomeGameTests.editSpeed(genome);
        List<Dinosaur> twins = hatchFromEggs(helper, genome, 2);
        helper.startSequence()
                .thenExecuteAfter(
                        GenomeGameTests.SETTLE_TICKS,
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
     * With the abnormal behaviour chance set to 100 % per s² in the server file for this test, an
     * egg with a donor at the most share (s = 1) always hatches one of the four risk behaviours,
     * and an egg with no donor and no edit (a chance of 0) never does. The hatch reads the loaded
     * file, not the defaults (10 %).
     */
    public static void aHighRiskGenomeHatchesARiskBehaviourAtTheConfiguredChance(
            GameTestHelper helper) {
        helper.assertTrue(NublarConfig.SERVER_SPEC.isLoaded(), "the server file is not loaded");
        ModConfigSpec.DoubleValue perShareSquared =
                NublarConfig.SERVER_SPEC.getValues().get(ABNORMAL_PER_SHARE_SQUARED);
        double before = perShareSquared.getAsDouble();
        perShareSquared.set(GenomeGameTests.FULL_BAR);
        try {
            DinoData risky = raptorGenome();
            GenomeGameTests.addDonor(risky, EntityTypes.SHEEP);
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
        } finally {
            // Not runBeforeTestEnd: it runs near the time limit only, so never after a success.
            perShareSquared.set(before);
        }
        helper.succeed();
    }

    /** The Debug Stick's info dump names the risk behaviour that an animal hatched with. */
    public static void theDebugStickNamesTheRiskBehaviour(GameTestHelper helper) {
        Dinosaur loner = GenomeGameTests.hatch(helper, EntityInit.VELOCIRAPTOR.get(), genome -> {});
        loner.setDinoData(
                loner.getDinoData().withVariation(rolled(Gender.FEMALE, RiskBehaviour.LONER)));
        Dinosaur calm = GenomeGameTests.hatch(helper, EntityInit.VELOCIRAPTOR.get(), genome -> {});
        helper.assertValueEqual(
                DebugStick.riskBehaviourLine(loner), "Risk behaviour: loner", "the loner's line");
        helper.assertValueEqual(
                DebugStick.riskBehaviourLine(calm), "Risk behaviour: none", "a calm animal's line");
        helper.succeed();
    }

    /**
     * The Debug Stick's info dump names the skin set that an animal wears, its pigment copies and
     * its pigment look. The vitiligo of the animal started 500 ticks ago and takes 1600 ticks, so
     * it is at step 5 of 16. An animal with nothing rolled has the base set and normal copies.
     */
    public static void theDebugStickNamesTheSkinSetTheCopiesAndTheLook(GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        SpeciesData record = loaded.get(type);
        SpeciesData.Variant set = new SpeciesData.Variant(LOOK_SET, "badlands", LOOK_SET);
        SpeciesData twoSets = record.withLook(record.look().withVariants(List.of(set)));
        try {
            SpeciesRegistry.replace(HerdGameTests.withRecord(loaded, type, twoSets));
            Dinosaur animal = GenomeGameTests.hatch(helper, type, genome -> {});
            animal.setDinoData(
                    withPigmentLook(
                            animal.getDinoData(), GrowthClock.now(helper.getLevel()) - 500));
            helper.assertValueEqual(
                    DebugStick.lookLine(animal),
                    "Look: skinSet=debug_set pigmentCopies={dark=albino/albino,"
                            + " yellow=normal/normal, red=normal/erythristic,"
                            + " cells=piebald/piebald} shown=[albino, piebald] strength=0.75"
                            + " patches=mottled patchSeed=42"
                            + " vitiligo={pattern=face_first, step=5/16}"
                            + " chimera={split=slanted, shown=[xanthic], eye=right #00FF7F}",
                    "the line of an animal with every pigment value");

            Dinosaur plain = GenomeGameTests.hatch(helper, type, genome -> {});
            helper.assertValueEqual(
                    DebugStick.lookLine(plain),
                    "Look: skinSet=<own> pigmentCopies={dark=normal/normal,"
                            + " yellow=normal/normal, red=normal/normal, cells=normal/normal}"
                            + " shown=[] strength=0.0 patches=none patchSeed=0"
                            + " vitiligo=none chimera=none",
                    "the line of an animal with nothing rolled");
        } finally {
            SpeciesRegistry.replace(loaded);
        }
        helper.succeed();
    }

    /** A genome of the test's skin set with a value for each part of the Debug Stick's line. */
    private static DinoData withPigmentLook(DinoData genome, long vitiligoStart) {
        PigmentLook.HalfLook main =
                new PigmentLook.HalfLook(
                        0.75,
                        42,
                        Optional.of(new PigmentLook.Piebald(PiebaldPattern.MOTTLED, 9, 0.5)),
                        0);
        PigmentLook.Vitiligo vitiligo =
                new PigmentLook.Vitiligo(
                        VitiligoPattern.FACE_FIRST, vitiligoStart, 3, 0.4, 1_600, 1);
        PigmentLook.Chimera second =
                new PigmentLook.Chimera(
                        Map.of(),
                        showing(PigmentGenes.NORMAL, PigmentGene.YELLOW, PigmentCondition.XANTHIC),
                        PigmentLook.HalfLook.NONE,
                        ChimeraSplit.SLANTED,
                        30,
                        0x00FF7F,
                        EyeSide.RIGHT);
        PigmentGenes albino =
                showing(PigmentGenes.NORMAL, PigmentGene.DARK, PigmentCondition.ALBINO);
        PigmentGenes genes =
                showing(albino, PigmentGene.CELLS, PigmentCondition.PIEBALD)
                        .with(
                                PigmentGene.RED,
                                PigmentCondition.NORMAL,
                                PigmentCondition.ERYTHRISTIC);
        CloneVariation variation =
                new CloneVariation(
                        Map.of(),
                        1,
                        Optional.of(Gender.FEMALE),
                        RiskBehaviour.NONE,
                        Map.of(),
                        Map.of(),
                        Optional.empty(),
                        false,
                        false,
                        new PigmentLook(main, Optional.of(vitiligo), Optional.of(second)));
        Phenotype skin = new Phenotype(Optional.of(LOOK_SET), Optional.empty(), Optional.empty());
        return genome.withPigment(genes)
                .withVariation(variation)
                .withLookChoices(
                        new LookChoices(skin, Optional.empty(), Optional.empty(), List.of()));
    }

    private static PigmentGenes showing(
            PigmentGenes genes, PigmentGene gene, PigmentCondition condition) {
        return genes.with(gene, condition, condition);
    }

    /**
     * An egg carries no rolled value: the incubated egg's genome has none before its hatch and
     * after it, and only the hatched animal has its values.
     */
    public static void anEggItemCarriesNoRolledValue(GameTestHelper helper) {
        DinoData genome = raptorGenome();
        GenomeGameTests.editSpeed(genome);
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

    /**
     * A young that two animals breed rolls its own values, as at a hatch: it does not carry its
     * mother's. Her genome has no donor and no gene edit, so a roll of its own gives no risk
     * behaviour (a chance of 0), and her speed factor would come back only as a copy. Her sure
     * Female pick and her old gender gene do not pass on either: the young's genome has the pick
     * Random, not sure, and no gender gene, so its roll gives a gender at even odds.
     */
    public static void aBredYoungRollsItsOwnValues(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur mother =
                GenomeGameTests.hatch(
                        helper, type, genome -> genome.setGeneValue(GeneInit.GENDER.get(), 1D));
        CloneVariation mothers =
                new CloneVariation(
                        Map.of(GeneInit.SPEED.get(), MOTHERS_SPEED_FACTOR),
                        1,
                        Optional.of(Gender.FEMALE),
                        RiskBehaviour.LONER,
                        Map.of(),
                        Map.of());
        mother.setDinoData(
                mother.getDinoData()
                        .withGenderChoice(GenderChoice.FEMALE, true)
                        .withVariation(mothers));
        Dinosaur father = GenomeGameTests.hatch(helper, type, genome -> {});
        father.setDinoData(
                father.getDinoData().withVariation(rolled(Gender.MALE, RiskBehaviour.NONE)));
        // A pair forms a family before it breeds; the young takes the family id.
        mother.createDinosaurFamily(father);
        Set<Dinosaur> before = Set.copyOf(helper.getEntities(type));

        mother.spawnChildFromBreeding(helper.getLevel(), father);

        List<Dinosaur> young = new ArrayList<>(helper.getEntities(type));
        young.removeAll(before);
        helper.assertValueEqual(young.size(), 1, "the young that one breeding made");
        CloneVariation own = young.get(0).getDinoData().variation();
        helper.assertTrue(!own.isEmpty(), "the young has no rolled values of its own");
        helper.assertTrue(
                own.riskBehaviour() == RiskBehaviour.NONE,
                "the young carries its mother's risk behaviour " + own.riskBehaviour());
        helper.assertTrue(
                !Double.valueOf(MOTHERS_SPEED_FACTOR)
                        .equals(own.statFactors().get(GeneInit.SPEED.get())),
                "the young carries its mother's speed factor");
        DinoData genome = young.get(0).getDinoData();
        helper.assertTrue(
                genome.genderChoice() == GenderChoice.RANDOM && !genome.genderSure(),
                "the young carries its mother's gender pick " + genome.genderChoice());
        helper.assertTrue(
                !genome.getAdvancedGenes().containsKey(GeneInit.GENDER.get()),
                "the young carries its mother's old gender gene");
        helper.succeed();
    }

    /**
     * An egg with a +20 % energy edit hatches a Velociraptor with a full stamina bar at its own
     * maximum, which the edit and its rolled energy factor set, not at the species' energy.
     */
    public static void aHatchlingStartsWithFullStaminaAtItsEditedMaximum(GameTestHelper helper) {
        DinoData genome = raptorGenome();
        genome.setGeneValue(GeneInit.ENERGY.get(), ENERGY_EDIT);
        Dinosaur hatched = hatchFromEggs(helper, genome, 1).get(0);
        helper.startSequence()
                .thenExecuteAfter(
                        GenomeGameTests.SETTLE_TICKS,
                        () -> {
                            double maximum = DinoNeedsUtils.getMaxStamina(hatched);
                            helper.assertTrue(
                                    maximum > hatched.getSpeciesData().stats().energy(),
                                    "the energy edit left the stamina maximum at " + maximum);
                            GenomeGameTests.assertNear(
                                    helper,
                                    DinoNeedsUtils.getCurrentStamina(hatched),
                                    maximum,
                                    "the hatchling's stamina");
                        })
                .thenSucceed();
    }

    /**
     * A Male picked while the drive in the slot holds 75 % Tyrannosaurus DNA is not sure. A sample
     * that takes the drive to 80 %, the gender sure threshold, leaves it not sure with a free edit
     * slot, as the end of a sequencing run does: the drive in the slot changes in place, then the
     * slot change is marked. Only the player's click makes it sure (D906). Synthesis puts the sure
     * genome in the syringe, and the egg hatches a Male.
     */
    public static void aStoredPickTurnsSureOnlyByAClickAtEightyPercent(GameTestHelper helper) {
        SequencerBlockEntity sequencer = rigAtSeventyFivePercent(helper);
        sequencer.setDinoData(sequencer.getDinoData().withGenderChoice(GenderChoice.MALE, false));

        takeDriveToEightyPercent(helper, sequencer);

        DinoData stored = sequencer.getDinoData();
        helper.assertValueEqual(stored.genderChoice(), GenderChoice.MALE, "the stored pick");
        helper.assertTrue(!stored.genderSure(), "the Male pick turned sure with no click");
        DinoData clicked = stored.withGenderChoice(GenderChoice.MALE, true);
        BaseSpecies facts =
                BaseSpecies.of(EntityInit.TYRANNOSAURUS_REX.get(), SpeciesRegistry::get);
        helper.assertValueEqual(
                sequencer.applyEdit(clicked, facts), EditVerdict.OK, "the click at 80 %");
        helper.assertTrue(sequencer.getDinoData().genderSure(), "the clicked Male is not sure");
        GenomeGameTests.synthesizeAndHatchRex(
                helper,
                sequencer,
                animal -> helper.assertTrue(animal.isMale(), "the hatchling is not a Male"));
    }

    /**
     * Two gene edits fill the two edit slots of a new drive, and a Male is picked at 75 % DNA. A
     * sample that takes the drive to 80 % leaves the stored Male not sure, as a sure pick needs a
     * slot of its own (D576); the pick and the two edits stay.
     */
    public static void aStoredPickStaysUnsureAtEightyPercentWhileTwoGeneEditsFillTheSlots(
            GameTestHelper helper) {
        SequencerBlockEntity sequencer = rigAtSeventyFivePercent(helper);
        DinoData edited = sequencer.getDinoData().withGenderChoice(GenderChoice.MALE, false);
        edited.setGeneValue(GeneInit.SPEED.get(), SMALL_EDIT);
        edited.setGeneValue(GeneInit.IMMUNITY.get(), SMALL_EDIT);
        sequencer.setDinoData(edited);

        takeDriveToEightyPercent(helper, sequencer);

        DinoData stored = sequencer.getDinoData();
        helper.assertValueEqual(stored.genderChoice(), GenderChoice.MALE, "the stored pick");
        helper.assertTrue(!stored.genderSure(), "the Male pick is sure with no free edit slot");
        helper.assertValueEqual(stored.editCount(), 2, "the stored edits");
        helper.succeed();
    }

    // The colour rules of the hatch (F1.5b)

    /**
     * 100 clones from lab eggs of an unedited Tyrannosaurus, with the shipped palettes and the
     * loaded server file: no two colour layers of a clone look the same shade, as the renderer
     * draws them.
     */
    public static void aLabCloneHasNoTwoLayersOfTheSameShade(GameTestHelper helper) {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        SpeciesData species = SpeciesRegistry.get(rex);
        DinoData egg = DefaultBase.cleanGenome(rex);
        double least = NublarConfig.colours().gates().minDifference();
        int clones = 0;
        for (int i = 0; i < MAX_SHADE_EGGS && clones < SHADE_CLONES; i++) {
            UUID id = UUID.nameUUIDFromBytes(("shade-egg-" + i).getBytes(StandardCharsets.UTF_8));
            EggHatch.Result baby = EggHatch.roll(egg, species, id, EggOrigin.LAB);
            if (!baby.hatched()) {
                continue;
            }
            clones++;
            double smallest = smallestDifference(species, baby.rolled());
            helper.assertTrue(
                    smallest >= least,
                    "egg " + i + " hatched two layers " + smallest + " apart, not " + least);
        }
        helper.assertValueEqual(clones, SHADE_CLONES, "the clones with rolled colours");
        helper.succeed();
    }

    /**
     * A test record of the Velociraptor has a family whose chance is 1: a lab egg always gives the
     * belly a colour near the base's. 50 young that two animals breed never do. Each has the values
     * that a breeding of the same pair from its seed gives for the same record with a family chance
     * of 0.
     */
    public static void aBredYoungNeverRunsTheFamilyDraw(GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        SpeciesData always = withFamily(SpeciesRegistry.get(type), 1);
        SpeciesData never = withFamily(SpeciesRegistry.get(type), 0);
        Map<EntityType<?>, SpeciesData> records = new HashMap<>(loaded);
        records.put(type, always);
        RandomSource random = helper.getLevel().getRandom();
        try {
            SpeciesRegistry.replace(records);
            Dinosaur mother = parent(helper, type, Gender.FEMALE, Map.of());
            Dinosaur father = parent(helper, type, Gender.MALE, Map.of());
            mother.createDinosaurFamily(father);
            DinoData genome = mother.getDinoData().toBredYoung();
            int matches = 0;
            for (int i = 0; i < FAMILY_YOUNG; i++) {
                long seed = HashCommon.mix((long) i);
                if (!labRoll(genome, always, random, seed)
                        .layerColours()
                        .equals(labRoll(genome, never, random, seed).layerColours())) {
                    matches++;
                }
                random.setSeed(seed);
                CloneVariation plain =
                        CloneRoll.bredYoung(
                                        mother.getDinoData(),
                                        father.getDinoData(),
                                        never,
                                        BABY,
                                        random)
                                .variation();
                random.setSeed(seed);
                Dinosaur young = breed(helper, type, mother, father);
                helper.assertValueEqual(
                        young.getDinoData().variation(), plain, "the rolled values of young " + i);
                young.discard();
            }
            helper.assertTrue(matches > 0, "no lab egg of the test record matched its base");
            // Each breeding drops experience.
            helper.getEntities(EntityTypes.EXPERIENCE_ORB).forEach(Entity::discard);
        } finally {
            SpeciesRegistry.replace(loaded);
            random.setSeed(RandomSupport.generateUniqueSeed());
        }
        helper.succeed();
    }

    /**
     * A mother whose player gave her base and her belly nearly the same brown passes both on, bit
     * for bit: an inherited colour never changes. A lab egg of the same genome parts the two.
     */
    public static void aBredYoungKeepsTwoCloseInheritedColours(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
        Map<VariantLayer, LayerColour> close = Map.of(BASE, BROWN, BELLY, NEAR_BROWN);
        Dinosaur mother = parent(helper, type, Gender.FEMALE, close);
        Dinosaur father = parent(helper, type, Gender.MALE, Map.of());
        mother.createDinosaurFamily(father);

        Dinosaur young = breed(helper, type, mother, father);

        helper.assertValueEqual(
                young.getDinoData().layerColours(), close, "the colours that the young inherited");
        helper.assertTrue(
                !labClone(mother).layerColours().equals(close),
                "a lab egg kept two layers of one shade");
        helper.succeed();
    }

    /**
     * An animal that hatched before the rule, with three layers of nearly one brown, loads with its
     * colours: neither the load nor its first ticks check or change them.
     */
    public static void anAnimalSavedBeforeLoadsWithItsColours(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
        Map<VariantLayer, LayerColour> picked = Map.of(BASE, BROWN);
        Map<VariantLayer, LayerColour> rolledColours = Map.of(BELLY, NEAR_BROWN, BACK, BROWN);
        CloneVariation variation =
                new CloneVariation(
                        Map.of(),
                        1,
                        Optional.of(Gender.MALE),
                        RiskBehaviour.NONE,
                        Map.of(),
                        rolledColours);
        Dinosaur old = GenomeGameTests.hatch(helper, type, genome -> {});
        old.setDinoData(old.getDinoData().withLayerColours(picked).withVariation(variation));
        CompoundTag saved = DinosaurSaveGameTests.save(helper, old);
        // The level refuses a second entity with a UUID that it knows.
        saved.remove(Entity.TAG_UUID);
        old.discard();

        Dinosaur loaded =
                HerdGameTests.loadDinosaur(helper, type, saved, GenomeGameTests.ANIMAL_POS);

        helper.startSequence()
                .thenExecuteAfter(
                        GenomeGameTests.SETTLE_TICKS,
                        () -> {
                            DinoData genome = loaded.getDinoData();
                            helper.assertValueEqual(
                                    genome.layerColours(), picked, "the player's colour");
                            helper.assertValueEqual(
                                    genome.variation().layerColours(),
                                    rolledColours,
                                    "the colours of the hatch");
                        })
                .thenSucceed();
    }

    // The rolled look

    /**
     * A Triceratops with no horn pick hatches with the horns of its UUID, and its save holds them.
     * The save is loaded as an animal with another UUID, which alone would give another horn set
     * and another horn colour: it still has the horns that it hatched with.
     */
    public static void aHatchedTriceratopsKeepsItsHornsOverSaveAndLoad(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur hatched =
                EggTestSupport.hatchEgg(helper, eggsOf(DefaultBase.cleanGenome(type), 1));
        CloneVariation.RolledHorns horns = HornLook.roll(hatched.getUUID());
        helper.assertValueEqual(
                hatched.getDinoData().variation().horns(),
                Optional.of(horns),
                "the horns that the hatch saved");
        int set = HornLook.SETS.indexOf(horns.set()) + 1;
        int colour = HornLook.COLOURS.indexOf(horns.colour());
        helper.assertValueEqual(hatched.hornSet(), set, "the horn set of the hatchling");
        helper.assertValueEqual(hatched.hornColour(), colour, "the horn colour of the hatchling");

        Dinosaur loaded = reloadedAs(helper, type, hatched, idWithOtherHorns(horns));

        helper.assertValueEqual(loaded.hornSet(), set, "the horn set after the load");
        helper.assertValueEqual(loaded.hornColour(), colour, "the horn colour after the load");
        helper.succeed();
    }

    /**
     * A clone of an egg that a player coloured says so, also after a save and a load. A clone of an
     * egg with no colour of a player does not, and neither does a young of the coloured clone,
     * which inherits the colours.
     */
    public static void coloursEditedSurvivesSaveAndLoad(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
        Map<VariantLayer, LayerColour> picked = Map.of(BASE, BROWN);
        DinoData clean = DefaultBase.cleanGenome(type);
        DinoData coloured =
                clean.withLayerColours(picked).withGenderChoice(GenderChoice.FEMALE, true);
        Dinosaur edited = EggTestSupport.hatchEgg(helper, eggsOf(coloured, 1));
        DinoData editedGenome = edited.getDinoData();
        helper.assertTrue(editedGenome.coloursEdited(), "the hatch forgot the player's colour");
        edited = reloadedAs(helper, type, edited, UUID.randomUUID());
        helper.assertTrue(
                edited.getDinoData().coloursEdited(), "the load forgot the player's colour");
        edited.discard();

        Dinosaur plain = EggTestSupport.hatchEgg(helper, eggsOf(clean, 1));
        plain = reloadedAs(helper, type, plain, UUID.randomUUID());
        helper.assertTrue(!plain.getDinoData().coloursEdited(), "a clone with natural colours");
        plain.discard();

        Dinosaur mother = parent(helper, type, Gender.FEMALE, picked);
        mother.setDinoData(editedGenome);
        Dinosaur father = parent(helper, type, Gender.MALE, Map.of());
        mother.createDinosaurFamily(father);
        Dinosaur young = breed(helper, type, mother, father);
        young = reloadedAs(helper, type, young, UUID.randomUUID());
        helper.assertValueEqual(
                young.getDinoData().layerColours(), picked, "the colours of the young");
        helper.assertTrue(
                !young.getDinoData().coloursEdited(), "the young counts as coloured by a player");
        helper.succeed();
    }

    /** Saves an animal, takes it out of the level and loads its save as an animal with this id. */
    static Dinosaur reloadedAs(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, Dinosaur animal, UUID id) {
        CompoundTag saved = DinosaurSaveGameTests.save(helper, animal);
        // The level refuses a second entity with a UUID that it knows.
        saved.store(Entity.TAG_UUID, UUIDUtil.CODEC, id);
        animal.discard();
        Dinosaur loaded =
                HerdGameTests.loadDinosaur(helper, type, saved, GenomeGameTests.ANIMAL_POS);
        helper.assertValueEqual(loaded.getUUID(), id, "the id of the loaded animal");
        return loaded;
    }

    /** An id that gives a Triceratops with no saved horns another set and another colour. */
    private static UUID idWithOtherHorns(CloneVariation.RolledHorns horns) {
        for (int i = 0; ; i++) {
            UUID id = UUID.nameUUIDFromBytes(("other-horns-" + i).getBytes(StandardCharsets.UTF_8));
            CloneVariation.RolledHorns other = HornLook.roll(id);
            if (!other.set().equals(horns.set()) && !other.colour().equals(horns.colour())) {
                return id;
            }
        }
    }

    /** The smallest difference of two colour layers of an animal, as the renderer draws them. */
    private static double smallestDifference(SpeciesData species, DinoData animal) {
        List<Integer> drawn = new ArrayList<>();
        double smallest = Double.POSITIVE_INFINITY;
        for (Palette.Layer layer : species.look().palettes()) {
            if (!layer.isFor(animal.gender())) {
                continue;
            }
            // No layer of the shipped Tyrannosaurus follows another one, so none needs a source.
            int rgb = LayerTint.drawn(animal.colourOf(layer.key().layer()), layer, null);
            for (int other : drawn) {
                smallest = Math.min(smallest, ColourDistance.deltaE00(rgb, other));
            }
            drawn.add(rgb);
        }
        return smallest;
    }

    /** An adult with a rolled gender and the player's colours, as one half of a breeding pair. */
    static Dinosaur parent(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            Gender gender,
            Map<VariantLayer, LayerColour> colours) {
        Dinosaur animal = GenomeGameTests.hatch(helper, type, genome -> {});
        animal.setDinoData(
                animal.getDinoData()
                        .withLayerColours(colours)
                        .withVariation(rolled(gender, RiskBehaviour.NONE)));
        return animal;
    }

    /** Breeds a pair one time and returns the young. */
    static Dinosaur breed(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            Dinosaur mother,
            Dinosaur father) {
        Set<Dinosaur> before = Set.copyOf(helper.getEntities(type));
        mother.spawnChildFromBreeding(helper.getLevel(), father);
        List<Dinosaur> young = new ArrayList<>(helper.getEntities(type));
        young.removeAll(before);
        helper.assertValueEqual(young.size(), 1, "the young that one breeding made");
        return young.getFirst();
    }

    /** What a lab egg of a genome rolls from a seed of the level's random. */
    private static CloneVariation labRoll(
            DinoData genome, SpeciesData species, RandomSource random, long seed) {
        random.setSeed(seed);
        return CloneRoll.roll(genome, species, labEgg(), random).variation();
    }

    /** A lab clone of the genome that an animal's young takes over. */
    private static DinoData labClone(Dinosaur mother) {
        return CloneRoll.roll(
                mother.getDinoData().toBredYoung(),
                mother.getSpeciesData(),
                labEgg(),
                RandomSource.create(1));
    }

    /** The hatch of a lab egg; the id counts for the horns of a Triceratops only. */
    private static HatchInput labEgg() {
        return HatchInput.of(BABY, EggOrigin.LAB);
    }

    /**
     * A species record with two colour layers in one family of the given chance. Of the two
     * palettes of the belly only the second one is near the base, and no roll of the two layers
     * comes too close, so a plain roll takes one draw for each layer.
     */
    private static SpeciesData withFamily(SpeciesData record, double chance) {
        Palette.Layer base = layer(BASE, palette(20, 30, 40, 50, 25, 30));
        Palette.Layer belly =
                layer(BELLY, palette(200, 220, 40, 60, 70, 75), palette(45, 50, 95, 100, 25, 34));
        SpeciesData.Look look = record.look();
        return new SpeciesData(
                record.entityType(),
                record.clade(),
                record.stats(),
                record.group(),
                record.breeding(),
                record.growth(),
                record.behaviour(),
                record.diet(),
                record.fossil(),
                record.movement(),
                new SpeciesData.Look(
                        look.eggModel(),
                        look.eggTint(),
                        look.variants(),
                        List.of(base, belly),
                        SpeciesData.Look.DEFAULT_COLOUR_RANGE,
                        List.of(
                                new SpeciesData.ColourFamily(
                                        BASE.layer(),
                                        List.of(BELLY.layer()),
                                        Optional.of(chance),
                                        Optional.empty())),
                        List.of()),
                record.carriedOver(),
                record.body(),
                record.mouth(),
                record.bodyProfile());
    }

    private static Palette.Layer layer(VariantLayer key, Palette... palettes) {
        return new Palette.Layer(
                key,
                Optional.empty(),
                List.of(palettes),
                Optional.empty(),
                Optional.of(new Palette.Median(40, 45)));
    }

    private static Palette palette(
            int hueMin,
            int hueMax,
            int saturationMin,
            int saturationMax,
            int lightnessMin,
            int lightnessMax) {
        return new Palette(
                new InclusiveRange<>(hueMin, hueMax),
                new InclusiveRange<>(saturationMin, saturationMax),
                new InclusiveRange<>(lightnessMin, lightnessMax),
                Palette.DEFAULT_WEIGHT);
    }

    /** A stocked Sequencer whose new drive holds 75 % Tyrannosaurus DNA, with no sample to run. */
    private static SequencerBlockEntity rigAtSeventyFivePercent(GameTestHelper helper) {
        SequencerBlockEntity sequencer = GenomeGameTests.rigForSynthesis(helper);
        // No sample: no run adds DNA to the drive while the test adds its own.
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, ItemStack.EMPTY);
        ItemStack drive = new ItemStack(ItemInit.HARD_DRIVE.get());
        DriveData.EMPTY
                .withSample(SequencingFixtures.dna(EntityInit.TYRANNOSAURUS_REX.get(), DNA_BEFORE))
                .withId(UUID.randomUUID())
                .saveTo(drive);
        sequencer.setItem(SequencerMachine.SLOT_STORAGE, drive);
        return sequencer;
    }

    /**
     * Checks that the stored pick is not sure, then takes the drive in the slot from 75 % to 80 %,
     * as the end of a sequencing run does.
     */
    private static void takeDriveToEightyPercent(
            GameTestHelper helper, SequencerBlockEntity sequencer) {
        helper.assertTrue(!sequencer.getDinoData().genderSure(), "the Male pick is sure at 75 %");
        ItemStack inSlot = sequencer.getItem(SequencerMachine.SLOT_STORAGE);
        DriveData.fromStack(inSlot)
                .withSample(SequencingFixtures.dna(EntityInit.TYRANNOSAURUS_REX.get(), LAST_SAMPLE))
                .saveTo(inSlot);
        sequencer.setChanged();
    }

    /** A rolled value with the given gender and risk behaviour, and no other change. */
    private static CloneVariation rolled(Gender gender, RiskBehaviour riskBehaviour) {
        return new CloneVariation(
                Map.of(), 1, Optional.of(gender), riskBehaviour, Map.of(), Map.of());
    }

    /** A Velociraptor genome at 100 %, as the Sequencer makes it. */
    private static DinoData raptorGenome() {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityInit.VELOCIRAPTOR.get());
        genome.setBasePercentage(GenomeGameTests.FULL_BAR);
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
     * Uses one egg of a stack on the floor below {@link GenomeGameTests#ANIMAL_POS}, as a player
     * does, and returns the animal that hatched ({@code IncubatedEggItem.useOn}).
     */
    private static Dinosaur useEgg(GameTestHelper helper, ItemStack eggs) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Set<Dinosaur> before = Set.copyOf(helper.getEntities(type));
        EggTestSupport.hatchEgg(helper, eggs);
        List<Dinosaur> hatched = new ArrayList<>(helper.getEntities(type));
        hatched.removeAll(before);
        helper.assertValueEqual(hatched.size(), 1, "the animals that one egg hatched");
        return hatched.get(0);
    }

    /** The speed of a hatchling with a +30 % speed edit and its own rolled speed factor. */
    private static void checkRolledSpeed(GameTestHelper helper, Dinosaur animal) {
        double rolled = animal.getDinoData().variation().statFactors().get(GeneInit.SPEED.get());
        GenomeGameTests.assertNear(
                helper,
                speedOf(animal),
                HATCHLING_SPEED * Math.sqrt(1.3 * rolled),
                "the rolled movement speed");
    }

    private static double speedOf(Dinosaur animal) {
        return animal.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
    }
}
