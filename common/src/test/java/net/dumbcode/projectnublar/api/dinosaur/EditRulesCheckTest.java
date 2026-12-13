package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneGroup;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link EditRules#check}: the server's check of an edit wish (F1.5 Task 10). Each test refuses one
 * forged value and accepts the nearest value that the screen can make, so each fails without its
 * check. A unit test has no dinosaur of the mod, so the horse stands in as the base species, with
 * the facts of a dinosaur ({@link BaseSpecies}).
 */
class EditRulesCheckTest {
    private static final EditGates GATES = EditGates.DEFAULTS;
    private static final UUID DRIVE_ID = UUID.fromString("00000000-0000-0000-0000-00000000d001");
    private static final Genes.Gene IMMUNITY =
            new Genes.Gene("immunity", GeneGroup.BREEDING_SURVIVAL, GeneKind.NUMBER);
    private static final Genes.Gene SPEED =
            new Genes.Gene("speed", GeneGroup.CORE, GeneKind.NUMBER);
    private static final Genes.Gene STRENGTH =
            new Genes.Gene("strength", GeneGroup.CORE, GeneKind.NUMBER);
    private static final Genes.Gene DEFENSE =
            new Genes.Gene("defense", GeneGroup.CORE, GeneKind.NUMBER);
    private static final Genes.Gene JUMP = new Genes.Gene("jump", GeneGroup.CORE, GeneKind.NUMBER);
    private static final Genes.Gene HEALTH =
            new Genes.Gene("health", GeneGroup.CORE, GeneKind.NUMBER);
    private static final Genes.Gene INTELLIGENCE =
            new Genes.Gene("intelligence", GeneGroup.BEHAVIOUR, GeneKind.NUMBER);
    private static final Genes.Gene COLOUR =
            new Genes.Gene("color", GeneGroup.LOOK, GeneKind.COLOUR);
    private static final Genes.Gene GENDER =
            new Genes.Gene("gender", GeneGroup.LOOK, GeneKind.GENDER);
    private static final int TURTLE_RGB = 0x2E5A1C;
    private static final String SORNA = "sorna";
    private static final String NUBLAR = "nublar";
    private static final VariantLayer BASE = VariantLayer.ownSet("base");
    private static final VariantLayer BELLY = VariantLayer.ownSet("belly");
    private static final VariantLayer STRIPES = VariantLayer.ownSet("stripes");
    private static final VariantLayer SPOTS = VariantLayer.ownSet("spots");

    /** A one-set species: Base and Belly for both sexes, stripes for males, spots for females. */
    private static final BaseSpecies ONE_SET =
            new BaseSpecies(
                    true,
                    false,
                    false,
                    List.of(VariantLayer.OWN_SET),
                    List.of(
                            new BaseSpecies.ColourLayer(BASE, null),
                            new BaseSpecies.ColourLayer(BELLY, null),
                            new BaseSpecies.ColourLayer(STRIPES, Gender.MALE),
                            new BaseSpecies.ColourLayer(SPOTS, Gender.FEMALE)));

    /** The fixture species of D811 with two variants: sorna has stripes, nublar has spots. */
    private static final BaseSpecies TWO_SETS =
            new BaseSpecies(
                    true,
                    false,
                    false,
                    List.of(SORNA, NUBLAR),
                    List.of(
                            new BaseSpecies.ColourLayer(new VariantLayer(SORNA, "base"), null),
                            new BaseSpecies.ColourLayer(new VariantLayer(SORNA, "belly"), null),
                            new BaseSpecies.ColourLayer(
                                    new VariantLayer(SORNA, "stripes"), Gender.MALE),
                            new BaseSpecies.ColourLayer(new VariantLayer(NUBLAR, "base"), null),
                            new BaseSpecies.ColourLayer(new VariantLayer(NUBLAR, "belly"), null),
                            new BaseSpecies.ColourLayer(
                                    new VariantLayer(NUBLAR, "spots"), Gender.FEMALE)));

    /** The base species of every wish: a stand-in for a dinosaur. */
    private static EntityType<?> base;

    private Map<EntityType<?>, GeneData> loadedBefore = Map.of();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        base = EntityTypes.HORSE;
    }

    @BeforeEach
    void publishTheTestTable() {
        this.loadedBefore = GeneTable.loaded().animals();
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.TURTLE,
                        new GeneData(Map.of(IMMUNITY, 50.0), Map.of("base", List.of(TURTLE_RGB))),
                        EntityTypes.WOLF,
                        new GeneData(Map.of(SPEED, 25.0), Map.of("base", List.of(0xB2B2B2))),
                        EntityTypes.PIG,
                        new GeneData(Map.of(STRENGTH, 20.0, DEFENSE, 10.0), Map.of()),
                        EntityTypes.RABBIT,
                        new GeneData(Map.of(JUMP, 30.0), Map.of()),
                        EntityTypes.SHEEP,
                        new GeneData(Map.of(HEALTH, 20.0), Map.of()),
                        EntityTypes.PARROT,
                        new GeneData(Map.of(INTELLIGENCE, 10.0), Map.of()),
                        EntityTypes.ZOMBIE,
                        new GeneData(Map.of(), Map.of()),
                        EntityTypes.ZOMBIE_HORSE,
                        new GeneData(Map.of(), Map.of())));
    }

    @AfterEach
    void putTheLoadedAnimalsBack() {
        GeneTable.publishLoaded(this.loadedBefore);
    }

    // The mix: shares, donors and the base.

    @Test
    void sharesThatDoNotAddUpToOneHundredAreRefused() {
        assertEquals(
                EditVerdict.SHARES_NOT_ONE_HUNDRED,
                check(mix(60, donor(EntityTypes.TURTLE, 30)), 100));
        assertEquals(EditVerdict.OK, check(mix(70, donor(EntityTypes.TURTLE, 30)), 100));
    }

    @Test
    void aBaseBelowFiftyPercentIsRefused() {
        assertEquals(EditVerdict.BASE_BELOW_CLONE_THRESHOLD, check(mix(100), 49));
        assertEquals(EditVerdict.OK, check(mix(100), 50));
    }

    /**
     * A clone threshold of 0 passes with no DNA, so the check refuses a missing drive itself: an
     * empty slot, or a drive that no screen has named. The stored copy names the drive.
     */
    @Test
    void aWishWithNoDriveIsRefusedAtACloneThresholdOfZero() {
        EditGates noThreshold =
                gates(0, GATES.donorSlotThresholds(), GATES.specialSlotThresholds());
        DriveData unnamed = DriveData.EMPTY.withSample(dna(base, null, 1.0));

        assertEquals(EditVerdict.NO_DRIVE, check(mix(100), DriveData.EMPTY, ONE_SET, noThreshold));
        assertEquals(EditVerdict.NO_DRIVE, check(mix(100), unnamed, ONE_SET, noThreshold));
        assertEquals(EditVerdict.OK, check(mix(100), drive(0), ONE_SET, noThreshold));
    }

    @Test
    void aSecondDonorIsRefusedAtSeventyFourAndAcceptedAtSeventyFive() {
        DinoData twoDonors = mix(40, donor(EntityTypes.TURTLE, 30), donor(EntityTypes.WOLF, 30));

        assertEquals(EditVerdict.TOO_MANY_DONORS, check(twoDonors, 74));
        assertEquals(EditVerdict.OK, check(twoDonors, 75));
    }

    @Test
    void aFourthDonorIsRefused() {
        DinoData four =
                mix(
                        20,
                        donor(EntityTypes.TURTLE, 20),
                        donor(EntityTypes.WOLF, 20),
                        donor(EntityTypes.PIG, 20),
                        donor(EntityTypes.RABBIT, 20));
        DinoData three =
                mix(
                        40,
                        donor(EntityTypes.TURTLE, 20),
                        donor(EntityTypes.WOLF, 20),
                        donor(EntityTypes.PIG, 20));

        assertEquals(EditVerdict.TOO_MANY_DONORS, check(four, 100));
        assertEquals(EditVerdict.OK, check(three, 100));
    }

    @Test
    void aDonorAboveFiftyPercentIsRefused() {
        assertEquals(
                EditVerdict.DONOR_ABOVE_MAX_SHARE,
                check(mix(49, donor(EntityTypes.TURTLE, 51)), 50));
        assertEquals(EditVerdict.OK, check(mix(50, donor(EntityTypes.TURTLE, 50)), 50));
    }

    @Test
    void aDonorThatIsNotOnTheDriveIsRefused() {
        DriveData noSheep = drive(100);

        assertEquals(
                EditVerdict.DONOR_NOT_ON_DRIVE,
                check(mix(70, donor(EntityTypes.SHEEP, 30)), noSheep, ONE_SET));
        assertEquals(
                EditVerdict.OK, check(mix(70, donor(EntityTypes.TURTLE, 30)), noSheep, ONE_SET));
    }

    /**
     * A donor is on the drive only by an entry of its own type and variant: the zombie with the
     * variant "horse" has the joined key of the zombie horse, whose DNA puts no zombie on the
     * drive.
     */
    @Test
    void aDonorIsOnTheDriveOnlyByAnEntryOfItsOwnTypeAndVariant() {
        DriveData zombieHorse = drive(100).withSample(dna(EntityTypes.ZOMBIE_HORSE, null, 1.0));
        Share forged = new Share(new DinoData.EntityInfo(EntityTypes.ZOMBIE, "horse"), 30);

        assertEquals(EditVerdict.DONOR_NOT_ON_DRIVE, check(mix(70, forged), zombieHorse, ONE_SET));
        assertEquals(
                EditVerdict.OK,
                check(mix(70, donor(EntityTypes.ZOMBIE_HORSE, 30)), zombieHorse, ONE_SET));
    }

    /**
     * The plan's order holds over every donor, whatever the order of the mix's map: each mix has
     * one donor with the earlier fault and two with the later one.
     */
    @Test
    void twoDonorFaultsNameTheEarlierReasonOfThePlan() {
        DriveData drive =
                drive(100)
                        .withSample(dna(EntityTypes.COW, null, 1.0))
                        .withSample(dna(EntityTypes.CHICKEN, null, 1.0))
                        .withSample(dna(EntityTypes.PARROT, "red", 1.0))
                        .withSample(dna(EntityTypes.PARROT, "blue", 1.0));
        DinoData aboveTheMostAndNotOnTheDrive =
                mix(
                        9,
                        donor(EntityTypes.TURTLE, 51),
                        donor(EntityTypes.SHEEP, 20),
                        donor(EntityTypes.GOAT, 20));
        DinoData notOnTheDriveAndNoGeneData =
                mix(
                        40,
                        donor(EntityTypes.SHEEP, 20),
                        donor(EntityTypes.COW, 20),
                        donor(EntityTypes.CHICKEN, 20));
        DinoData noGeneDataAndListedTwice =
                mix(
                        40,
                        donor(EntityTypes.COW, 20),
                        new Share(new DinoData.EntityInfo(EntityTypes.PARROT, "red"), 20),
                        new Share(new DinoData.EntityInfo(EntityTypes.PARROT, "blue"), 20));

        assertEquals(
                EditVerdict.DONOR_ABOVE_MAX_SHARE,
                check(aboveTheMostAndNotOnTheDrive, drive, ONE_SET));
        assertEquals(
                EditVerdict.DONOR_NOT_ON_DRIVE, check(notOnTheDriveAndNoGeneData, drive, ONE_SET));
        assertEquals(
                EditVerdict.DONOR_WITHOUT_GENE_DATA,
                check(noGeneDataAndListedTwice, drive, ONE_SET));
    }

    @Test
    void aDonorWithNoGeneDataIsRefused() {
        DriveData withCow = drive(100).withSample(dna(EntityTypes.COW, null, 1.0));

        assertEquals(
                EditVerdict.DONOR_WITHOUT_GENE_DATA,
                check(mix(70, donor(EntityTypes.COW, 30)), withCow, ONE_SET));
        assertEquals(
                EditVerdict.OK, check(mix(70, donor(EntityTypes.TURTLE, 30)), withCow, ONE_SET));
    }

    /** Two colours of one animal are one donor animal: its gene data would count twice. */
    @Test
    void aDonorListedTwiceIsRefused() {
        DriveData parrots =
                drive(100)
                        .withSample(dna(EntityTypes.PARROT, "red", 1.0))
                        .withSample(dna(EntityTypes.PARROT, "blue", 1.0));
        DinoData twice =
                mix(
                        60,
                        new Share(new DinoData.EntityInfo(EntityTypes.PARROT, "red"), 20),
                        new Share(new DinoData.EntityInfo(EntityTypes.PARROT, "blue"), 20));
        DinoData once = mix(80, new Share(new DinoData.EntityInfo(EntityTypes.PARROT, "red"), 20));

        assertEquals(EditVerdict.DONOR_LISTED_TWICE, check(twice, parrots, ONE_SET));
        assertEquals(EditVerdict.OK, check(once, parrots, ONE_SET));
    }

    /** Replaces {@code PacketValidationTest.editInfoWithPercentageAbove100IsRejected}. */
    @Test
    void aShareAboveOneHundredIsRefused() {
        assertEquals(EditVerdict.SHARE_NOT_WHOLE, check(mix(101), 100));
        assertEquals(
                EditVerdict.SHARE_NOT_WHOLE, check(mix(0, donor(EntityTypes.TURTLE, 101)), 100));
        assertEquals(EditVerdict.OK, check(mix(100), 100));
    }

    /**
     * Replaces {@code PacketValidationTest.editInfoWithNegativePercentageIsRejected}. The base
     * share of the donor case is valid, so only the donor's share can refuse it.
     */
    @Test
    void aNegativeShareIsRefused() {
        assertEquals(
                EditVerdict.SHARE_NOT_WHOLE, check(mix(100, donor(EntityTypes.TURTLE, -1)), 100));
        assertEquals(EditVerdict.SHARE_NOT_WHOLE, check(mix(-1), 100));
        assertEquals(EditVerdict.OK, check(mix(100, donor(EntityTypes.TURTLE, 0)), 100));
    }

    /** Each case has one share that is not whole, so each share's own check refuses it. */
    @Test
    void aShareThatIsNotAWholePercentIsRefused() {
        assertEquals(
                EditVerdict.SHARE_NOT_WHOLE, check(mix(99, donor(EntityTypes.TURTLE, 0.5)), 100));
        assertEquals(
                EditVerdict.SHARE_NOT_WHOLE, check(mix(99.5, donor(EntityTypes.TURTLE, 1)), 100));
        assertEquals(EditVerdict.OK, check(mix(99, donor(EntityTypes.TURTLE, 1)), 100));
    }

    /**
     * Replaces {@code PacketValidationTest.editInfoWithNonDinosaurBaseIsRejected}: a base that is
     * not a dinosaur of the mod, or none, is refused; an incubated egg would cast it to {@code
     * Dinosaur}.
     */
    @Test
    void aBaseThatIsNotADinosaurIsRefused() {
        assertEquals(
                EditVerdict.BASE_NOT_DINOSAUR,
                check(mix(100), drive(100), BaseSpecies.NOT_A_DINOSAUR));
        DinoData noBase = new DinoData();
        noBase.setBasePercentage(100);
        assertEquals(EditVerdict.BASE_NOT_DINOSAUR, check(noBase, drive(100), ONE_SET));

        assertEquals(
                BaseSpecies.NOT_A_DINOSAUR,
                BaseSpecies.of(
                        EntityTypes.COW,
                        type -> {
                            throw new AssertionError("read the species record of a cow");
                        }));
        assertEquals(BaseSpecies.NOT_A_DINOSAUR, BaseSpecies.of(null, type -> null));
        assertFalse(BaseSpecies.isDinosaurId(Identifier.fromNamespaceAndPath("minecraft", "cow")));
        // The mod's hitbox helper entity is registered by the mod but is not a dinosaur.
        assertFalse(
                BaseSpecies.isDinosaurId(
                        Identifier.fromNamespaceAndPath("projectnublar", "dinosaur_part_entity")));
        assertEquals(EditVerdict.OK, check(mix(100), drive(100), ONE_SET));
    }

    /**
     * Replaces {@code PacketValidationTest.editInfoWithDinosaurOrNoBaseIsAccepted}: the mod's
     * entity types are not in the registry in a unit test, so the dinosaur case is checked on the
     * id.
     */
    @Test
    void theModsDinosaurIdsAreDinosaurs() {
        assertTrue(
                BaseSpecies.isDinosaurId(
                        Identifier.fromNamespaceAndPath("projectnublar", "tyrannosaurus_rex")));
        assertTrue(
                BaseSpecies.isDinosaurId(
                        Identifier.fromNamespaceAndPath("projectnublar", "gallimimus")));
    }

    @Test
    void aRolledValueInAWishIsRefused() {
        CloneVariation rolled =
                new CloneVariation(
                        Map.of(),
                        1.05,
                        Morph.NONE,
                        Optional.empty(),
                        RiskBehaviour.NONE,
                        Map.of(),
                        Map.of());

        assertEquals(EditVerdict.ROLLED_VALUE, check(mix(100).withVariation(rolled), 100));
        assertEquals(EditVerdict.OK, check(mix(100).withVariation(CloneVariation.EMPTY), 100));
    }

    @Test
    void aWishThatIsIncubatingIsRefused() {
        DinoData progress = mix(100);
        progress.setIncubationProgress(0.5);
        DinoData timeLeft = mix(100);
        timeLeft.setIncubationTimeLeft(1_200);

        assertEquals(EditVerdict.INCUBATING, check(progress, 100));
        assertEquals(EditVerdict.INCUBATING, check(timeLeft, 100));
        assertEquals(EditVerdict.OK, check(mix(100), 100));
    }

    @Test
    void notANumberIsRefused() {
        DinoData edit = mix(100);
        edit.setGeneValue(IMMUNITY, Double.NaN);

        assertEquals(EditVerdict.NOT_A_NUMBER, check(mix(Double.NaN), 100));
        assertEquals(
                EditVerdict.NOT_A_NUMBER,
                check(mix(100, donor(EntityTypes.TURTLE, Double.NaN)), 100));
        assertEquals(EditVerdict.NOT_A_NUMBER, check(edit, 100));
        assertEquals(
                EditVerdict.NOT_A_NUMBER,
                check(mix(100, donor(EntityTypes.TURTLE, Double.POSITIVE_INFINITY)), 100));
        assertEquals(EditVerdict.OK, check(withEdit(mix(100), IMMUNITY, 5), 100));
    }

    // Gene edits.

    @Test
    void aGeneEditAtSixtyPercentIsRefusedAndADonorMoveIsAccepted() {
        assertEquals(EditVerdict.EDIT_BELOW_THRESHOLD, check(withEdit(mix(100), IMMUNITY, 5), 60));
        assertEquals(EditVerdict.OK, check(mix(70, donor(EntityTypes.TURTLE, 30)), 60));
        assertEquals(EditVerdict.OK, check(withEdit(mix(100), IMMUNITY, 5), 70));
    }

    @Test
    void anEditOfAGeneThatIsNotIsolatedIsRefused() {
        assertEquals(EditVerdict.GENE_NOT_ISOLATED, check(withEdit(mix(100), HEALTH, 5), 100));
        assertEquals(EditVerdict.OK, check(withEdit(mix(100), IMMUNITY, 5), 100));
    }

    /**
     * Also replaces {@code PacketValidationTest.editInfoWithGeneOutsideSliderRangeIsRejected}: at
     * 80 % DNA the slider stops at 17 each way.
     */
    @Test
    void anEditOutsideTheSliderRangeIsRefused() {
        assertEquals(EditVerdict.EDIT_OUT_OF_RANGE, check(withEdit(mix(100), IMMUNITY, 18), 80));
        assertEquals(EditVerdict.EDIT_OUT_OF_RANGE, check(withEdit(mix(100), IMMUNITY, -18), 80));
        assertEquals(EditVerdict.EDIT_OUT_OF_RANGE, check(withEdit(mix(100), IMMUNITY, 101), 100));
        assertEquals(EditVerdict.OK, check(withEdit(mix(100), IMMUNITY, 17), 80));
        assertEquals(EditVerdict.OK, check(withEdit(mix(100), IMMUNITY, -17), 80));
    }

    @Test
    void anAttackOrDefenseEditBelowNinetyIsRefused() {
        assertEquals(
                EditVerdict.ATTACK_DEFENSE_BELOW_THRESHOLD,
                check(withEdit(mix(100), STRENGTH, 5), 89));
        assertEquals(
                EditVerdict.ATTACK_DEFENSE_BELOW_THRESHOLD,
                check(withEdit(mix(100), DEFENSE, 5), 89));
        assertEquals(EditVerdict.OK, check(withEdit(mix(100), STRENGTH, 5), 90));
        assertEquals(EditVerdict.OK, check(withEdit(mix(100), DEFENSE, 5), 90));
    }

    /**
     * The plan's order holds over every gene edit, whatever the order of the map: each wish has one
     * edit with the earlier fault and two with the later one.
     */
    @Test
    void twoGeneEditFaultsNameTheEarlierReasonOfThePlan() {
        BaseSpecies noJump =
                new BaseSpecies(true, true, false, ONE_SET.variants(), ONE_SET.colourLayers());
        DinoData jumpAndNotIsolated =
                withEdits(mix(100), Map.of(JUMP, 5.0, HEALTH, 5.0, INTELLIGENCE, 5.0));
        DinoData notIsolatedAndOutOfRange =
                withEdits(mix(100), Map.of(HEALTH, 5.0, IMMUNITY, 18.0, SPEED, 18.0));
        DinoData outOfRangeAndAttackOrDefense =
                withEdits(mix(100), Map.of(IMMUNITY, 18.0, STRENGTH, 5.0, DEFENSE, 5.0));

        assertEquals(
                EditVerdict.NO_JUMP_FOR_SPECIES, check(jumpAndNotIsolated, drive(100), noJump));
        assertEquals(EditVerdict.GENE_NOT_ISOLATED, check(notIsolatedAndOutOfRange, 80));
        assertEquals(EditVerdict.EDIT_OUT_OF_RANGE, check(outOfRangeAndAttackOrDefense, 80));
    }

    /**
     * Also replaces {@code PacketValidationTest.editInfoWithUnknownGeneIsRejected}: an unknown gene
     * would crash the Sequencer's save. Only number genes take an edit: the old gender gene would
     * pick the gender without the gender rule.
     */
    @Test
    void aGeneThatIsNotANumberGeneIsRefused() {
        DinoData unknown = mix(100);
        unknown.setGeneValue(null, 0);

        assertEquals(EditVerdict.GENE_NOT_EDITABLE, check(unknown, 100));
        assertEquals(EditVerdict.GENE_NOT_EDITABLE, check(withEdit(mix(100), GENDER, 2), 100));
        assertEquals(EditVerdict.GENE_NOT_EDITABLE, check(withEdit(mix(100), COLOUR, 0), 100));
        assertEquals(EditVerdict.OK, check(withEdit(mix(100), IMMUNITY, 0), 100));
    }

    @Test
    void aJumpEditForASpeciesWithNoDonorJumpIsRefused() {
        BaseSpecies noJump =
                new BaseSpecies(true, true, false, ONE_SET.variants(), ONE_SET.colourLayers());

        assertEquals(
                EditVerdict.NO_JUMP_FOR_SPECIES,
                check(withEdit(mix(100), JUMP, 5), drive(100), noJump));
        assertEquals(EditVerdict.OK, check(withEdit(mix(100), JUMP, 5), drive(100), ONE_SET));
        assertEquals(EditVerdict.OK, check(withEdit(mix(100), IMMUNITY, 5), drive(100), noJump));
    }

    // Edit slots.

    @Test
    void anEditBeyondTheDrivesEditSlotsIsRefused() {
        DinoData three = withEdits(mix(100), Map.of(IMMUNITY, 5.0, SPEED, 5.0, STRENGTH, 5.0));
        DriveData threeClones = drive(100).withHatch(base).withHatch(base).withFailedEgg(base);

        assertEquals(EditVerdict.TOO_MANY_EDITS, check(three, drive(100), ONE_SET));
        assertEquals(EditVerdict.OK, check(three, threeClones, ONE_SET));
    }

    @Test
    void clonesOfAnotherSpeciesOpenNoEditSlot() {
        DinoData three = withEdits(mix(100), Map.of(IMMUNITY, 5.0, SPEED, 5.0, STRENGTH, 5.0));
        DriveData pigClones =
                drive(100)
                        .withHatch(EntityTypes.PIG)
                        .withHatch(EntityTypes.PIG)
                        .withHatch(EntityTypes.PIG);

        assertEquals(EditVerdict.TOO_MANY_EDITS, check(three, pigClones, ONE_SET));
        assertEquals(EditVerdict.OK, check(three, threeClones(pigClones), ONE_SET));
    }

    /**
     * D576: a Male or Female pick at 80 % DNA or more is sure and uses an edit slot, whatever sure
     * flag the wish holds; a pick below 80 % and Random use none.
     */
    @Test
    void aSureGenderUsesAnEditSlotAndAChoiceBelowEightyOrRandomDoesNot() {
        DinoData twoEdits = withEdits(mix(100), Map.of(IMMUNITY, 5.0, SPEED, 5.0));

        assertEquals(
                EditVerdict.TOO_MANY_EDITS,
                check(twoEdits.withGenderChoice(GenderChoice.MALE, false), 80));
        assertEquals(
                EditVerdict.OK, check(twoEdits.withGenderChoice(GenderChoice.MALE, false), 79));
        assertEquals(
                EditVerdict.OK, check(twoEdits.withGenderChoice(GenderChoice.RANDOM, true), 80));
        assertEquals(
                EditVerdict.OK, check(mix(100).withGenderChoice(GenderChoice.FEMALE, true), 80));
    }

    @Test
    void theColourGeneUsesOneEditSlotForAllLayers() {
        DriveData colours = withFishColours(drive(100));
        Map<VariantLayer, LayerColour> threeLayers =
                Map.of(
                        BASE, LayerColour.of(0x112233),
                        BELLY, LayerColour.of(0x445566),
                        STRIPES, LayerColour.of(0x778899));

        assertEquals(
                EditVerdict.OK,
                check(
                        withEdit(mix(100), IMMUNITY, 5).withLayerColours(threeLayers),
                        colours,
                        ONE_SET));
        assertEquals(
                EditVerdict.TOO_MANY_EDITS,
                check(
                        withEdits(mix(100), Map.of(IMMUNITY, 5.0, SPEED, 5.0))
                                .withLayerColours(threeLayers),
                        colours,
                        ONE_SET));
    }

    /** The Phenotype gene uses no edit slot (D811): two edits and a variant pick fit two slots. */
    @Test
    void theSkinVariantUsesNoEditSlot() {
        DinoData picked =
                withEdits(mix(100), Map.of(IMMUNITY, 5.0, SPEED, 5.0))
                        .withLookChoices(
                                look(
                                        new Phenotype(
                                                Optional.of(SORNA),
                                                Optional.empty(),
                                                Optional.empty())));

        assertEquals(EditVerdict.OK, check(picked, drive(100), TWO_SETS));
    }

    // Look choices.

    @Test
    void aHornChoiceIsRefusedAtSeventyFourAndAcceptedAtSeventyFive() {
        BaseSpecies horned =
                new BaseSpecies(true, false, true, ONE_SET.variants(), ONE_SET.colourLayers());
        DinoData hornSet = mix(100).withLookChoices(hornSet("set_2"));
        DinoData hornColour = mix(100).withLookChoices(hornColour("grey"));

        assertEquals(EditVerdict.LOOK_CLOSED, check(hornSet, drive(74), horned));
        assertEquals(EditVerdict.LOOK_CLOSED, check(hornColour, drive(74), horned));
        assertEquals(EditVerdict.OK, check(hornSet, drive(75), horned));
        assertEquals(EditVerdict.OK, check(hornColour, drive(75), horned));
        assertEquals(EditVerdict.LOOK_CLOSED, check(hornSet, drive(100), ONE_SET));
    }

    @Test
    void aSecondSpecialGeneIsRefusedAtSeventyFourAndAcceptedAtSeventyFive() {
        DinoData two = mix(100).withLookChoices(specials("glow", "venom"));

        assertEquals(EditVerdict.TOO_MANY_SPECIAL_GENES, check(two, 74));
        assertEquals(EditVerdict.OK, check(two, 75));
    }

    /** A special gene also uses an edit slot (D576): the drive has three. */
    @Test
    void aThirdSpecialGeneIsRefusedAtNinetyNineAndAcceptedAtOneHundred() {
        DinoData three = mix(100).withLookChoices(specials("glow", "venom", "spikes"));

        assertEquals(
                EditVerdict.TOO_MANY_SPECIAL_GENES, check(three, threeClones(drive(99)), ONE_SET));
        assertEquals(EditVerdict.OK, check(three, threeClones(drive(100)), ONE_SET));
    }

    @Test
    void aSpecialGeneTwiceIsRefused() {
        assertEquals(
                EditVerdict.SPECIAL_GENE_TWICE,
                check(mix(100).withLookChoices(specials("glow", "glow")), 100));
        assertEquals(
                EditVerdict.OK, check(mix(100).withLookChoices(specials("glow", "venom")), 100));
    }

    @Test
    void theLookListsOpenAtTheirGates() {
        BaseSpecies horned =
                new BaseSpecies(true, false, true, ONE_SET.variants(), ONE_SET.colourLayers());

        assertFalse(EditRules.isOpen(LookChoice.PHENOTYPE, 99, ONE_SET, GATES));
        assertTrue(EditRules.isOpen(LookChoice.PHENOTYPE, 100, ONE_SET, GATES));
        assertFalse(EditRules.isOpen(LookChoice.HORN_SET, 74, horned, GATES));
        assertTrue(EditRules.isOpen(LookChoice.HORN_SET, 75, horned, GATES));
        assertTrue(EditRules.isOpen(LookChoice.HORN_COLOUR, 75, horned, GATES));
        assertFalse(EditRules.isOpen(LookChoice.HORN_COLOUR, 100, ONE_SET, GATES));
        assertFalse(EditRules.isOpen(LookChoice.SPECIAL_GENE, 49, ONE_SET, GATES));
        assertTrue(EditRules.isOpen(LookChoice.SPECIAL_GENE, 50, ONE_SET, GATES));
    }

    // The Phenotype gene (D811).

    @Test
    void aPhenotypeBelowOneHundredPercentIsRefused() {
        DinoData picked = mix(100).withLookChoices(look(variantPick(SORNA)));

        assertEquals(EditVerdict.LOOK_CLOSED, check(picked, drive(99), TWO_SETS));
        assertEquals(EditVerdict.OK, check(picked, drive(100), TWO_SETS));
    }

    @Test
    void aVariantThatTheSpeciesDoesNotHaveIsRefused() {
        assertEquals(
                EditVerdict.PHENOTYPE_UNKNOWN_VARIANT,
                check(mix(100).withLookChoices(look(variantPick("isla"))), drive(100), TWO_SETS));
        assertEquals(
                EditVerdict.PHENOTYPE_UNKNOWN_VARIANT,
                check(mix(100).withLookChoices(look(variantPick(SORNA))), drive(100), ONE_SET));
        assertEquals(
                EditVerdict.OK,
                check(mix(100).withLookChoices(look(variantPick(SORNA))), drive(100), TWO_SETS));
        assertEquals(
                EditVerdict.OK,
                check(mix(100).withLookChoices(look(variantPick(NUBLAR))), drive(100), TWO_SETS));
    }

    @Test
    void aNamedVariantIsRefused() {
        Phenotype named =
                new Phenotype(Optional.empty(), Optional.of("albino_rex"), Optional.empty());

        Phenotype namedWithVariant =
                new Phenotype(Optional.of(SORNA), Optional.of("albino_rex"), Optional.empty());

        assertEquals(
                EditVerdict.PHENOTYPE_NAMED_VARIANT,
                check(mix(100).withLookChoices(look(named)), drive(100), TWO_SETS));
        assertEquals(
                EditVerdict.PHENOTYPE_NAMED_VARIANT,
                check(mix(100).withLookChoices(look(namedWithVariant)), drive(100), TWO_SETS));
        assertEquals(
                EditVerdict.OK,
                check(mix(100).withLookChoices(look(variantPick(SORNA))), drive(100), TWO_SETS));
    }

    @Test
    void layerPicksWhileTheGenderIsRandomAreRefused() {
        Phenotype picks = layerPicks(Map.of(), List.of(new VariantLayer(SORNA, "belly")));

        assertEquals(
                EditVerdict.PHENOTYPE_GENDER_RANDOM,
                check(mix(100).withLookChoices(look(picks)), bothHatched(), TWO_SETS));
        assertEquals(EditVerdict.OK, check(male(picks), bothHatched(), TWO_SETS));
    }

    @Test
    void layerPicksBeforeEveryVariantHatchedAreRefused() {
        Phenotype picks = layerPicks(Map.of(), List.of(new VariantLayer(SORNA, "belly")));
        DriveData onlySorna = drive(100).withHatch(base, SORNA).withHatch(base, SORNA);

        assertEquals(EditVerdict.PHENOTYPE_NOT_HATCHED, check(male(picks), onlySorna, TWO_SETS));
        assertEquals(EditVerdict.OK, check(male(picks), bothHatched(), TWO_SETS));
    }

    @Test
    void aLayerOrderWithALayerTwiceBaseOrALayerOfTheOtherSexIsRefused() {
        VariantLayer belly = new VariantLayer(SORNA, "belly");
        VariantLayer stripes = new VariantLayer(SORNA, "stripes");

        assertEquals(EditVerdict.PHENOTYPE_LAYER_INVALID, checkMaleOrder(List.of(belly, belly)));
        assertEquals(
                EditVerdict.PHENOTYPE_LAYER_INVALID,
                checkMaleOrder(List.of(new VariantLayer(SORNA, "base"), belly)));
        assertEquals(
                EditVerdict.PHENOTYPE_LAYER_INVALID,
                checkMaleOrder(List.of(belly, new VariantLayer(NUBLAR, "spots"))));
        assertEquals(
                EditVerdict.PHENOTYPE_LAYER_INVALID,
                checkMaleOrder(List.of(belly, new VariantLayer(SORNA, "wings"))));
        assertEquals(EditVerdict.OK, checkMaleOrder(List.of(belly, stripes)));
        assertEquals(
                EditVerdict.OK,
                checkMaleOrder(List.of(stripes, new VariantLayer(NUBLAR, "belly"))));
    }

    /**
     * A fixed layer is Base or a detail layer: its variant must be one of the species, and a
     * pattern layer belongs in the order. Detail names are not checked until F2.2.
     */
    @Test
    void aFixedLayerOfAnUnknownVariantOrAPatternLayerIsRefused() {
        assertEquals(
                EditVerdict.PHENOTYPE_UNKNOWN_VARIANT,
                check(
                        male(layerPicks(Map.of("eyes", "isla"), List.of())),
                        bothHatched(),
                        TWO_SETS));
        assertEquals(
                EditVerdict.PHENOTYPE_LAYER_INVALID,
                check(
                        male(layerPicks(Map.of("stripes", SORNA), List.of())),
                        bothHatched(),
                        TWO_SETS));
        assertEquals(
                EditVerdict.OK,
                check(
                        male(layerPicks(Map.of("base", NUBLAR, "eyes", SORNA), List.of())),
                        bothHatched(),
                        TWO_SETS));
    }

    /** The own set is a variant only of a species that lists no variant (D811). */
    @Test
    void theOwnSetIsAFixedLayerVariantOnlyOfASpeciesThatListsNoVariant() {
        Phenotype ownEyes = layerPicks(Map.of("eyes", VariantLayer.OWN_SET), List.of());

        assertEquals(
                EditVerdict.PHENOTYPE_UNKNOWN_VARIANT,
                check(male(ownEyes), bothHatched(), TWO_SETS));
        assertEquals(EditVerdict.OK, check(male(ownEyes), drive(100).withHatch(base), ONE_SET));
    }

    /**
     * A pattern layer of either sex is a known colour layer: it belongs in the order, never among
     * the fixed layers, also for an animal of the other sex.
     */
    @Test
    void aPatternLayerOfTheOtherSexIsNeverAFixedLayer() {
        assertEquals(
                EditVerdict.PHENOTYPE_LAYER_INVALID,
                check(
                        male(layerPicks(Map.of("spots", NUBLAR), List.of())),
                        bothHatched(),
                        TWO_SETS));
        assertEquals(
                EditVerdict.OK,
                check(
                        male(layerPicks(Map.of("eyes", NUBLAR), List.of())),
                        bothHatched(),
                        TWO_SETS));
    }

    /**
     * A fixed layer of a variant that the species does not have is named first, as the Variant pick
     * is: before a Random gender and before an invalid layer in the order or among the fixed
     * layers, whatever the order of the map.
     */
    @Test
    void anUnknownFixedLayerVariantIsNamedBeforeTheOtherLayerFaults() {
        VariantLayer belly = new VariantLayer(SORNA, "belly");
        Phenotype islaEyes = layerPicks(Map.of("eyes", "isla"), List.of());
        Phenotype islaEyesAndBellyTwice = layerPicks(Map.of("eyes", "isla"), List.of(belly, belly));
        Phenotype islaEyesAndTwoPatterns =
                layerPicks(Map.of("eyes", "isla", "stripes", SORNA, "belly", NUBLAR), List.of());

        assertEquals(
                EditVerdict.PHENOTYPE_UNKNOWN_VARIANT,
                check(mix(100).withLookChoices(look(islaEyes)), bothHatched(), TWO_SETS));
        assertEquals(
                EditVerdict.PHENOTYPE_UNKNOWN_VARIANT,
                check(male(islaEyesAndBellyTwice), bothHatched(), TWO_SETS));
        assertEquals(
                EditVerdict.PHENOTYPE_UNKNOWN_VARIANT,
                check(male(islaEyesAndTwoPatterns), bothHatched(), TWO_SETS));
    }

    // Gender.

    @Test
    void aGenderPickNeedsTheEditThresholdButRandomDoesNot() {
        EditContext below = context(drive(69), ONE_SET, GATES);
        for (GenderChoice choice : List.of(GenderChoice.MALE, GenderChoice.FEMALE)) {
            DinoData wish = mix(100).withGenderChoice(choice, false);
            GenderChoice other =
                    choice == GenderChoice.MALE ? GenderChoice.FEMALE : GenderChoice.MALE;
            assertEquals(EditVerdict.OK, EditRules.check(wish, below, choice));
            assertEquals(EditVerdict.EDIT_BELOW_THRESHOLD, EditRules.check(wish, below, other));
            assertEquals(EditVerdict.OK, EditRules.check(mix(100), below, choice));
            assertEquals(EditVerdict.EDIT_BELOW_THRESHOLD, check(wish, 69));
            assertEquals(EditVerdict.OK, check(wish, 70));
        }
        assertEquals(
                EditVerdict.OK, check(mix(100).withGenderChoice(GenderChoice.RANDOM, false), 60));
    }

    @Test
    void aSureGenderBelowEightyPercentIsRefused() {
        DinoData sure = mix(100).withGenderChoice(GenderChoice.MALE, true);

        assertEquals(EditVerdict.GENDER_SURE_BELOW_THRESHOLD, check(sure, 79));
        assertEquals(
                EditVerdict.GENDER_SURE_BELOW_THRESHOLD,
                check(mix(100).withGenderChoice(GenderChoice.RANDOM, true), 79));
        assertEquals(EditVerdict.OK, check(sure, 80));
    }

    // Colours.

    @Test
    void aFreeColourWithTheColourGeneLockedIsRefused() {
        DinoData free = mix(100).withLayerColours(Map.of(BASE, LayerColour.of(0x123456)));

        assertEquals(EditVerdict.COLOUR_LOCKED, check(free, drive(100), ONE_SET));
        assertEquals(EditVerdict.OK, check(free, withFishColours(drive(100)), ONE_SET));
    }

    /**
     * The donor swatches (Task 20): with the colour gene locked, a donor's gene-data colour may go
     * on the first and the second layer: Base, then the first listed layer after it.
     */
    @Test
    void aDonorColourOnTheFirstListedLayerIsAccepted() {
        DinoData turtleMix = mix(70, donor(EntityTypes.TURTLE, 30));
        LayerColour turtle = LayerColour.of(TURTLE_RGB);

        assertEquals(EditVerdict.OK, check(turtleMix.withLayerColours(Map.of(BASE, turtle)), 100));
        assertEquals(EditVerdict.OK, check(turtleMix.withLayerColours(Map.of(BELLY, turtle)), 100));
        assertEquals(
                EditVerdict.COLOUR_LOCKED,
                check(turtleMix.withLayerColours(Map.of(STRIPES, turtle)), 100));
        assertEquals(
                EditVerdict.COLOUR_LOCKED,
                check(
                        turtleMix.withLayerColours(
                                Map.of(BASE, new LayerColour(TURTLE_RGB, 100, 0, 100))),
                        100));
        assertEquals(
                EditVerdict.COLOUR_LOCKED,
                check(mix(100).withLayerColours(Map.of(BASE, turtle)), 100));
    }

    /**
     * With layer picks, the first swatch layer is the base that the picks fix and the second is the
     * first layer of the Phenotype order.
     */
    @Test
    void theSecondSwatchLayerIsTheFirstLayerOfThePhenotypeOrder() {
        VariantLayer stripes = new VariantLayer(SORNA, "stripes");
        DinoData genome =
                male(
                        layerPicks(
                                Map.of("base", SORNA),
                                List.of(stripes, new VariantLayer(SORNA, "belly"))));

        assertEquals(
                List.of(new VariantLayer(SORNA, "base"), stripes),
                EditRules.donorSwatchLayers(genome, TWO_SETS));
        assertEquals(
                List.of(BASE, BELLY),
                EditRules.donorSwatchLayers(
                        mix(100).withGenderChoice(GenderChoice.MALE, false), ONE_SET));
    }

    /**
     * Layer picks with an empty order have Belly and every pattern layer off, so a donor swatch
     * goes on the base only. With no layer picks, the first layer after the base takes one too.
     */
    @Test
    void anEmptyLayerOrderLeavesTheBaseAsTheOnlySwatchLayer() {
        Phenotype noLayerOn =
                new Phenotype(
                        Optional.of(SORNA),
                        Optional.empty(),
                        Optional.of(new LayerPicks(Map.of(), List.of())));
        VariantLayer sornaBase = new VariantLayer(SORNA, "base");
        VariantLayer sornaBelly = new VariantLayer(SORNA, "belly");
        LayerColour turtle = LayerColour.of(TURTLE_RGB);
        DinoData turtleMix = mix(70, donor(EntityTypes.TURTLE, 30));

        assertEquals(
                List.of(sornaBase),
                EditRules.donorSwatchLayers(male(turtleMix, noLayerOn), TWO_SETS));
        assertEquals(
                EditVerdict.COLOUR_LOCKED,
                check(
                        male(turtleMix, noLayerOn).withLayerColours(Map.of(sornaBelly, turtle)),
                        bothHatched(),
                        TWO_SETS));
        assertEquals(
                EditVerdict.OK,
                check(
                        male(turtleMix, noLayerOn).withLayerColours(Map.of(sornaBase, turtle)),
                        bothHatched(),
                        TWO_SETS));
        assertEquals(
                EditVerdict.OK,
                check(
                        male(turtleMix, variantPick(SORNA))
                                .withLayerColours(Map.of(sornaBelly, turtle)),
                        bothHatched(),
                        TWO_SETS));
    }

    /** While the colour gene is locked, a colour that is not a donor swatch is named first. */
    @Test
    void aLockedColourIsNamedBeforeAColourOnAnUnknownLayer() {
        DinoData onWings =
                mix(100).withLayerColours(
                                Map.of(VariantLayer.ownSet("wings"), LayerColour.of(0xAA2222)));

        assertEquals(EditVerdict.COLOUR_LOCKED, check(onWings, drive(100), ONE_SET));
        assertEquals(
                EditVerdict.COLOUR_LAYER_UNKNOWN,
                check(onWings, withFishColours(drive(100)), ONE_SET));
    }

    @Test
    void aColourOnALayerThatTheSpeciesDoesNotHaveIsRefused() {
        DriveData colours = withFishColours(drive(100));
        LayerColour red = LayerColour.of(0xAA2222);

        assertEquals(
                EditVerdict.COLOUR_LAYER_UNKNOWN,
                check(
                        mix(100).withLayerColours(Map.of(VariantLayer.ownSet("wings"), red)),
                        colours,
                        ONE_SET));
        assertEquals(
                EditVerdict.COLOUR_LAYER_UNKNOWN,
                check(
                        mix(100).withGenderChoice(GenderChoice.MALE, false)
                                .withLayerColours(Map.of(SPOTS, red)),
                        colours,
                        ONE_SET));
        assertEquals(
                EditVerdict.OK,
                check(mix(100).withLayerColours(Map.of(SPOTS, red)), colours, ONE_SET));
    }

    /** The species has four colour layers: a fifth colour has no layer to go on. */
    @Test
    void moreLayerColoursThanTheSpeciesHasLayersAreRefused() {
        DriveData colours = withFishColours(drive(100));
        LayerColour red = LayerColour.of(0xAA2222);
        Map<VariantLayer, LayerColour> four =
                Map.of(BASE, red, BELLY, red, STRIPES, red, SPOTS, red);
        Map<VariantLayer, LayerColour> five = new HashMap<>(four);
        five.put(VariantLayer.ownSet("fins"), red);

        assertEquals(
                EditVerdict.COLOUR_LAYER_UNKNOWN,
                check(mix(100).withLayerColours(five), colours, ONE_SET));
        assertEquals(EditVerdict.OK, check(mix(100).withLayerColours(four), colours, ONE_SET));
    }

    // The screen and the server, and the stored copy.

    /**
     * One {@link EditGates} value feeds {@link EditRules#donorSlots}, {@link
     * EditRules#specialSlots} and the check, so a slot that the screen shows open is one that the
     * check accepts.
     */
    @Test
    void theScreenAndTheServerReadTheSameSlotTable() {
        EditGates gates = gates(GATES.cloneThreshold(), List.of(60, 80, 100), List.of(60, 90, 100));
        DinoData twoDonors = mix(40, donor(EntityTypes.TURTLE, 30), donor(EntityTypes.WOLF, 30));
        DinoData twoSpecials = mix(100).withLookChoices(specials("glow", "venom"));

        assertEquals(1, EditRules.donorSlots(79, gates));
        assertEquals(EditVerdict.TOO_MANY_DONORS, check(twoDonors, drive(79), ONE_SET, gates));
        assertEquals(2, EditRules.donorSlots(80, gates));
        assertEquals(EditVerdict.OK, check(twoDonors, drive(80), ONE_SET, gates));
        assertEquals(1, EditRules.specialSlots(89, gates));
        assertEquals(
                EditVerdict.TOO_MANY_SPECIAL_GENES, check(twoSpecials, drive(89), ONE_SET, gates));
        assertEquals(2, EditRules.specialSlots(90, gates));
        assertEquals(EditVerdict.OK, check(twoSpecials, drive(90), ONE_SET, gates));
    }

    /** Replaces {@code PacketValidationTest.editInfoInRangeIsAccepted}. */
    @Test
    void aFullEditThatTheScreenCanMakeIsAccepted() {
        DinoData full =
                withEdits(
                                mix(
                                        40,
                                        donor(EntityTypes.TURTLE, 20),
                                        donor(EntityTypes.WOLF, 20),
                                        donor(EntityTypes.PIG, 20)),
                                Map.of(IMMUNITY, -30.0, SPEED, 30.0))
                        .withLayerColours(Map.of(BASE, LayerColour.of(TURTLE_RGB)));

        assertEquals(EditVerdict.OK, check(full, threeClones(drive(100)), ONE_SET));
    }

    /**
     * The server never takes a derived value from the wish: the stored copy has the sure flag of
     * the drive, the drive's id as its source and no rolled value.
     */
    @Test
    void theStoredCopyTakesTheSureFlagAndTheDriveIdFromTheServer() {
        UUID forged = UUID.fromString("00000000-0000-0000-0000-0000000000ff");
        DinoData wish = mix(100).withGenderChoice(GenderChoice.MALE, false).withSourceDrive(forged);
        DinoData before = wish.copy();

        DinoData stored = EditRules.storedGenome(wish, context(drive(85), ONE_SET, GATES));

        assertTrue(stored.genderSure());
        assertEquals(GenderChoice.MALE, stored.genderChoice());
        assertEquals(Optional.of(DRIVE_ID), stored.sourceDrive());
        assertTrue(stored.variation().isEmpty());
        assertEquals(before, wish, "the wish changed");
        assertNotSame(wish, stored);
        assertFalse(
                EditRules.storedGenome(
                                mix(100).withGenderChoice(GenderChoice.MALE, false),
                                context(drive(79), ONE_SET, GATES))
                        .genderSure());
        assertFalse(
                EditRules.storedGenome(
                                mix(100).withGenderChoice(GenderChoice.RANDOM, true),
                                context(drive(100), ONE_SET, GATES))
                        .genderSure());
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        EditRules.storedGenome(
                                wish,
                                context(
                                        DriveData.EMPTY.withSample(dna(base, null, 1.0)),
                                        ONE_SET,
                                        GATES)));
    }

    // Fixtures.

    /** One donor's share of the mix. */
    private record Share(DinoData.EntityInfo donor, double percent) {}

    private static Share donor(EntityType<?> type, double percent) {
        return new Share(new DinoData.EntityInfo(type, null), percent);
    }

    /** A wish of the base species with {@code baseShare} and the donors. */
    private static DinoData mix(double baseShare, Share... donors) {
        DinoData wish = new DinoData();
        wish.setBaseDino(base);
        wish.setBasePercentage(baseShare);
        for (Share share : donors) {
            wish.addEntity(share.donor(), share.percent());
        }
        return wish;
    }

    /** The wish with one gene edit. */
    private static DinoData withEdit(DinoData wish, Genes.Gene gene, double value) {
        wish.setGeneValue(gene, value);
        return wish;
    }

    /** The wish with the gene edits, gene to value. */
    private static DinoData withEdits(DinoData wish, Map<Genes.Gene, Double> edits) {
        for (Map.Entry<Genes.Gene, Double> edit : edits.entrySet()) {
            wish.setGeneValue(edit.getKey(), edit.getValue());
        }
        return wish;
    }

    private static DNAData dna(EntityType<?> type, String variant, double fraction) {
        DNAData dna = new DNAData();
        dna.setEntityType(type);
        dna.setVariant(variant);
        dna.setDnaPercentage(fraction);
        return dna;
    }

    /**
     * A drive with an id, {@code basePercent} of the base species and all of the turtle, wolf, pig
     * and rabbit: immunity, speed, strength, defense and jump are isolated; health (the sheep) is
     * not.
     */
    private static DriveData drive(double basePercent) {
        return DriveData.EMPTY
                .withSample(dna(base, null, basePercent / 100))
                .withSample(dna(EntityTypes.TURTLE, null, 1.0))
                .withSample(dna(EntityTypes.WOLF, null, 1.0))
                .withSample(dna(EntityTypes.PIG, null, 1.0))
                .withSample(dna(EntityTypes.RABBIT, null, 1.0))
                .withId(DRIVE_ID);
    }

    /** The drive with three clones of the base species: three edit slots. */
    private static DriveData threeClones(DriveData drive) {
        return drive.withHatch(base).withHatch(base).withHatch(base);
    }

    /** A 100 % drive that has hatched both variants of {@link #TWO_SETS}. */
    private static DriveData bothHatched() {
        return drive(100).withHatch(base, SORNA).withHatch(base, NUBLAR);
    }

    private static DriveData withFishColours(DriveData drive) {
        DriveData coloured = drive;
        for (DyeColor colour : DriveData.GENE_COLOURS) {
            coloured = coloured.withFishColour(colour);
        }
        return coloured;
    }

    private static LookChoices look(Phenotype phenotype) {
        return new LookChoices(phenotype, Optional.empty(), Optional.empty(), List.of());
    }

    private static LookChoices hornSet(String set) {
        return new LookChoices(Phenotype.NONE, Optional.of(set), Optional.empty(), List.of());
    }

    private static LookChoices hornColour(String colour) {
        return new LookChoices(Phenotype.NONE, Optional.empty(), Optional.of(colour), List.of());
    }

    private static LookChoices specials(String... genes) {
        return new LookChoices(Phenotype.NONE, Optional.empty(), Optional.empty(), List.of(genes));
    }

    private static Phenotype variantPick(String variant) {
        return new Phenotype(Optional.of(variant), Optional.empty(), Optional.empty());
    }

    private static Phenotype layerPicks(Map<String, String> fixed, List<VariantLayer> order) {
        return new Phenotype(
                Optional.empty(), Optional.empty(), Optional.of(new LayerPicks(fixed, order)));
    }

    /** A 100 % wish for a male (sure) with the Phenotype {@code picks}. */
    private static DinoData male(Phenotype picks) {
        return male(mix(100), picks);
    }

    /** A copy of {@code wish} for a male (sure) with the Phenotype {@code picks}. */
    private static DinoData male(DinoData wish, Phenotype picks) {
        return wish.withGenderChoice(GenderChoice.MALE, true).withLookChoices(look(picks));
    }

    private EditVerdict checkMaleOrder(List<VariantLayer> order) {
        return check(male(layerPicks(Map.of(), order)), bothHatched(), TWO_SETS);
    }

    /** The default editing values with this clone threshold and these slot lists. */
    private static EditGates gates(
            int cloneThreshold, List<Integer> donorSlots, List<Integer> specialSlots) {
        EditGates d = EditGates.DEFAULTS;
        return new EditGates(
                cloneThreshold,
                d.editThreshold(),
                d.genderSureThreshold(),
                d.genderRandomChance(),
                donorSlots,
                d.donorMaxShare(),
                d.attackDefenseThreshold(),
                d.clonesPerEditSlot(),
                d.startingEditSlots(),
                specialSlots,
                d.variationPercent(),
                d.morphChance(),
                d.sliderRangeAtEditThreshold(),
                d.sliderRangeAtFull(),
                d.previewCensorBelow(),
                d.hornListThreshold(),
                d.randomGeneRange(),
                d.rabbitAlbinoChance());
    }

    private static EditContext context(DriveData drive, BaseSpecies species, EditGates gates) {
        return new EditContext(drive, GeneTable.current(), gates, species);
    }

    private static EditVerdict check(DinoData wish, double basePercent) {
        return check(wish, drive(basePercent), ONE_SET);
    }

    private static EditVerdict check(DinoData wish, DriveData drive, BaseSpecies species) {
        return check(wish, drive, species, GATES);
    }

    private static EditVerdict check(
            DinoData wish, DriveData drive, BaseSpecies species, EditGates gates) {
        return EditRules.check(wish, context(drive, species, gates));
    }
}
