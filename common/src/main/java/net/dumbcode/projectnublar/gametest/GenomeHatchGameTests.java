package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.Morph;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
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
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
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
 *   <li>{@code aneggitemcarriesnorolledvalue}
 *   <li>{@code abredyoungrollsitsownvalues}
 *   <li>{@code ahatchlingstartswithfullstaminaatitseditedmaximum}
 *   <li>{@code astoredpickturnssureonlybyaclickateightypercent}
 *   <li>{@code astoredpickstaysunsureateightypercentwhiletwogeneeditsfilltheslots}
 * </ul>
 *
 * {@code ahighriskgenomehatchesariskbehaviourattheconfiguredchance} sets one risk number of the
 * server file for its run and puts it back at the end.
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

    private GenomeHatchGameTests() {
        throw new AssertionError("No GenomeHatchGameTests instances");
    }

    /**
     * Two incubated eggs of one genome, a +30 % speed edit, hatch two Velociraptors with different
     * rolled values. Each one's movement speed is the base speed × 1.3 × its own rolled speed
     * factor, so the two run at different speeds.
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
                        Morph.NONE,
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
     * genome in the tube, and the egg hatches a Male.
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
                Map.of(), 1, Morph.NONE, Optional.of(gender), riskBehaviour, Map.of(), Map.of());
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

    /** The movement speed of a +30 % speed edit and the animal's own rolled speed factor. */
    private static void checkRolledSpeed(GameTestHelper helper, Dinosaur animal) {
        double rolled = animal.getDinoData().variation().statFactors().get(GeneInit.SPEED.get());
        GenomeGameTests.assertNear(
                helper,
                speedOf(animal),
                Dinosaur.BASE_MOVEMENT_SPEED * 1.3 * rolled,
                "the rolled movement speed");
    }

    private static double speedOf(Dinosaur animal) {
        return animal.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
    }
}
