package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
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
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;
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
    private static final Genes.Gene AGGRESSION =
            new Genes.Gene("aggression", GeneGroup.BEHAVIOUR, GeneKind.NUMBER);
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

    /**
     * A species with the base set alone: Base and Belly for both sexes, stripes for males, spots
     * for females, and the detail layer eyes for both sexes.
     */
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
                            new BaseSpecies.ColourLayer(SPOTS, Gender.FEMALE)),
                    BaseSpecies.LookLists.NONE,
                    eyesOf(VariantLayer.OWN_SET),
                    Map.of(),
                    List.of(),
                    LookRowsTest.setsOf(),
                    EditRulesCheckTest::rowsOf);

    /**
     * The fixture species of D811 with the base set and two more, all on one model: sorna has
     * stripes, nublar has spots, and each has the detail layer eyes.
     */
    private static final BaseSpecies TWO_SETS =
            new BaseSpecies(
                    true,
                    false,
                    false,
                    List.of(VariantLayer.OWN_SET, SORNA, NUBLAR),
                    List.of(
                            new BaseSpecies.ColourLayer(BASE, null),
                            new BaseSpecies.ColourLayer(BELLY, null),
                            new BaseSpecies.ColourLayer(new VariantLayer(SORNA, "base"), null),
                            new BaseSpecies.ColourLayer(new VariantLayer(SORNA, "belly"), null),
                            new BaseSpecies.ColourLayer(
                                    new VariantLayer(SORNA, "stripes"), Gender.MALE),
                            new BaseSpecies.ColourLayer(new VariantLayer(NUBLAR, "base"), null),
                            new BaseSpecies.ColourLayer(new VariantLayer(NUBLAR, "belly"), null),
                            new BaseSpecies.ColourLayer(
                                    new VariantLayer(NUBLAR, "spots"), Gender.FEMALE)),
                    BaseSpecies.LookLists.NONE,
                    eyesOf(VariantLayer.OWN_SET, SORNA, NUBLAR),
                    Map.of(),
                    List.of(),
                    LookRowsTest.setsOf(
                            new SpeciesData.Variant(SORNA, "forest", SORNA),
                            new SpeciesData.Variant(NUBLAR, "plains", NUBLAR)),
                    EditRulesCheckTest::rowsOf);

    /**
     * {@link #ONE_SET} with a horn set, a horn colour and three special genes to pick: test data,
     * as only the Triceratops lists horns and no species lists a special gene.
     */
    private static final BaseSpecies LISTED =
            new BaseSpecies(
                    true,
                    false,
                    false,
                    ONE_SET.variants(),
                    ONE_SET.colourLayers(),
                    new BaseSpecies.LookLists(
                            List.of("set_2"),
                            List.of("grey"),
                            HornLook.TIPS,
                            List.of("glow", "venom", "spikes")));

    // The cat of the test table: three colours of its base coat and one of its stripes.
    private static final int CAT_FIRST = 0x111111;
    private static final int CAT_SECOND = 0x222222;
    private static final int CAT_THIRD = 0x333333;
    private static final int CAT_STRIPE = 0x444444;
    private static final int CAT_STRIPE_DARKER = 0x333333;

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
                        EntityTypes.FOX,
                        new GeneData(Map.of(AGGRESSION, 20.0), Map.of()),
                        EntityTypes.ZOMBIE,
                        new GeneData(Map.of(), Map.of()),
                        EntityTypes.ZOMBIE_HORSE,
                        new GeneData(Map.of(), Map.of()),
                        EntityTypes.CAT,
                        new GeneData(
                                Map.of(),
                                Map.of(
                                        "base",
                                        List.of(CAT_FIRST, CAT_SECOND, CAT_THIRD),
                                        "stripes",
                                        List.of(CAT_STRIPE)))));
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
     * A drive put in while the screen is open has no id until the server names it, as it stores the
     * wish, so the screen's check and the server's pass it alike (F1). The server refuses an empty
     * slot itself.
     */
    @Test
    void aDriveWithNoIdPassesTheCheck() {
        DriveData unnamed =
                DriveData.EMPTY
                        .withSample(dna(base, null, 1.0))
                        .withSample(dna(EntityTypes.TURTLE, null, 1.0));
        DinoData turtleMix = mix(70, donor(EntityTypes.TURTLE, 30));

        assertTrue(unnamed.id().isEmpty());
        assertEquals(EditVerdict.OK, check(mix(100), unnamed, ONE_SET));
        assertEquals(EditVerdict.OK, check(turtleMix, unnamed, ONE_SET));
        assertEquals(
                EditVerdict.BASE_BELOW_CLONE_THRESHOLD, check(mix(100), DriveData.EMPTY, ONE_SET));
    }

    @Test
    void aSecondDonorIsRefusedAtSeventyFourAndAcceptedAtSeventyFive() {
        DinoData twoDonors = mix(50, donor(EntityTypes.TURTLE, 30), donor(EntityTypes.WOLF, 20));

        assertEquals(EditVerdict.TOO_MANY_DONORS, check(twoDonors, 74));
        assertEquals(EditVerdict.OK, check(twoDonors, 75));
    }

    @Test
    void aFourthDonorIsRefused() {
        DinoData four =
                mix(
                        60,
                        donor(EntityTypes.TURTLE, 10),
                        donor(EntityTypes.WOLF, 10),
                        donor(EntityTypes.PIG, 10),
                        donor(EntityTypes.RABBIT, 10));
        DinoData three =
                mix(
                        70,
                        donor(EntityTypes.TURTLE, 10),
                        donor(EntityTypes.WOLF, 10),
                        donor(EntityTypes.PIG, 10));

        assertEquals(EditVerdict.TOO_MANY_DONORS, check(four, 100));
        assertEquals(EditVerdict.OK, check(three, 100));
    }

    /** A lower floor for the base leaves room for a donor above its own most share. */
    @Test
    void aDonorAboveFiftyPercentIsRefused() {
        DinoData above = mix(49, donor(EntityTypes.TURTLE, 51));

        assertEquals(
                EditVerdict.DONOR_ABOVE_MAX_SHARE, check(above, drive(50), ONE_SET, baseFloor(40)));
        assertEquals(EditVerdict.OK, check(mix(50, donor(EntityTypes.TURTLE, 50)), 50));
    }

    /** The base keeps at least half of the mix (D919); a wrong sum is named first. */
    @Test
    void aBaseBelowTheFloorIsRefused() {
        DinoData forty = mix(40, donor(EntityTypes.TURTLE, 30), donor(EntityTypes.WOLF, 30));
        DinoData oneBelow = mix(49, donor(EntityTypes.TURTLE, 26), donor(EntityTypes.WOLF, 25));
        DinoData noBaseShare = mix(0, donor(EntityTypes.TURTLE, 50), donor(EntityTypes.WOLF, 50));

        assertEquals(EditVerdict.BASE_BELOW_MIN_SHARE, check(forty, 100));
        assertEquals(EditVerdict.BASE_BELOW_MIN_SHARE, check(oneBelow, 100));
        assertEquals(EditVerdict.BASE_BELOW_MIN_SHARE, check(noBaseShare, 100));
        assertEquals(
                EditVerdict.SHARES_NOT_ONE_HUNDRED,
                check(mix(40, donor(EntityTypes.TURTLE, 30)), 100));
    }

    /** The floor itself passes, and the same mix is refused when the floor is one higher. */
    @Test
    void aBaseAtTheFloorPasses() {
        DinoData twoDonors = mix(50, donor(EntityTypes.TURTLE, 30), donor(EntityTypes.WOLF, 20));
        DinoData oneDonor = mix(50, donor(EntityTypes.TURTLE, 50));
        EditGates oneHigher = baseFloor(51);

        assertEquals(EditVerdict.OK, check(twoDonors, 100));
        assertEquals(EditVerdict.OK, check(oneDonor, 100));
        assertEquals(
                EditVerdict.BASE_BELOW_MIN_SHARE, check(twoDonors, drive(100), ONE_SET, oneHigher));
        assertEquals(
                EditVerdict.BASE_BELOW_MIN_SHARE, check(oneDonor, drive(100), ONE_SET, oneHigher));
    }

    @Test
    void theFloorComesFromTheGates() {
        EditGates sixty = baseFloor(60);
        DinoData fiftyFive = mix(55, donor(EntityTypes.TURTLE, 45));
        DinoData fortyFive = mix(45, donor(EntityTypes.TURTLE, 30), donor(EntityTypes.WOLF, 25));

        assertEquals(
                EditVerdict.BASE_BELOW_MIN_SHARE, check(fiftyFive, drive(100), ONE_SET, sixty));
        assertEquals(EditVerdict.OK, check(fiftyFive, 100));
        assertEquals(
                EditVerdict.OK,
                check(mix(60, donor(EntityTypes.TURTLE, 40)), drive(100), ONE_SET, sixty));
        assertEquals(EditVerdict.OK, check(fortyFive, drive(100), ONE_SET, baseFloor(45)));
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
                        70,
                        donor(EntityTypes.SHEEP, 10),
                        donor(EntityTypes.COW, 10),
                        donor(EntityTypes.CHICKEN, 10));
        DinoData noGeneDataAndListedTwice =
                mix(
                        70,
                        donor(EntityTypes.COW, 10),
                        new Share(new DinoData.EntityInfo(EntityTypes.PARROT, "red"), 10),
                        new Share(new DinoData.EntityInfo(EntityTypes.PARROT, "blue"), 10));

        assertEquals(
                EditVerdict.DONOR_ABOVE_MAX_SHARE,
                check(aboveTheMostAndNotOnTheDrive, drive, ONE_SET, baseFloor(0)));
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
                        Optional.empty(),
                        RiskBehaviour.NONE,
                        Map.of(),
                        Map.of(),
                        Optional.empty(),
                        false,
                        false,
                        PigmentLook.NONE);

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
     * D576, D906: a sure Male or Female uses an edit slot; a pick that is not sure, at any DNA, and
     * Random use none.
     */
    @Test
    void aSureGenderUsesAnEditSlotAndAnUnsureChoiceOrRandomDoesNot() {
        DinoData twoEdits = withEdits(mix(100), Map.of(IMMUNITY, 5.0, SPEED, 5.0));

        assertEquals(
                EditVerdict.TOO_MANY_EDITS,
                check(twoEdits.withGenderChoice(GenderChoice.MALE, true), 80));
        assertEquals(
                EditVerdict.OK, check(twoEdits.withGenderChoice(GenderChoice.MALE, false), 80));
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
                new BaseSpecies(
                        true,
                        false,
                        true,
                        ONE_SET.variants(),
                        ONE_SET.colourLayers(),
                        LISTED.lookLists());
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

        assertEquals(EditVerdict.TOO_MANY_SPECIAL_GENES, check(two, drive(74), LISTED));
        assertEquals(EditVerdict.OK, check(two, drive(75), LISTED));
    }

    /** A special gene also uses an edit slot (D576): the drive has three. */
    @Test
    void aThirdSpecialGeneIsRefusedAtNinetyNineAndAcceptedAtOneHundred() {
        DinoData three = mix(100).withLookChoices(specials("glow", "venom", "spikes"));

        assertEquals(
                EditVerdict.TOO_MANY_SPECIAL_GENES, check(three, threeClones(drive(99)), LISTED));
        assertEquals(EditVerdict.OK, check(three, threeClones(drive(100)), LISTED));
    }

    @Test
    void aSpecialGeneTwiceIsRefused() {
        assertEquals(
                EditVerdict.SPECIAL_GENE_TWICE,
                check(mix(100).withLookChoices(specials("glow", "glow")), drive(100), LISTED));
        assertEquals(
                EditVerdict.OK,
                check(mix(100).withLookChoices(specials("glow", "venom")), drive(100), LISTED));
    }

    /**
     * A horn or special gene id that its list does not hold is refused, also while the lists are
     * empty, as they are for most species: a forged id would take an edit slot that no control
     * gives back (F7).
     */
    @Test
    void aLookPickThatItsListDoesNotHoldIsRefused() {
        BaseSpecies hornedNoList =
                new BaseSpecies(true, false, true, ONE_SET.variants(), ONE_SET.colourLayers());
        BaseSpecies hornedListed =
                new BaseSpecies(
                        true,
                        false,
                        true,
                        ONE_SET.variants(),
                        ONE_SET.colourLayers(),
                        LISTED.lookLists());
        DinoData hornSet = mix(100).withLookChoices(hornSet("set_2"));
        DinoData special = mix(100).withLookChoices(specials("glow"));

        assertEquals(EditVerdict.LOOK_CLOSED, check(hornSet, drive(100), hornedNoList));
        assertEquals(
                EditVerdict.LOOK_CLOSED,
                check(mix(100).withLookChoices(hornColour("grey")), drive(100), hornedNoList));
        assertEquals(EditVerdict.LOOK_CLOSED, check(special, drive(100), ONE_SET));
        assertEquals(
                EditVerdict.LOOK_CLOSED,
                check(mix(100).withLookChoices(hornSet("set_9")), drive(100), hornedListed));
        assertEquals(
                EditVerdict.LOOK_CLOSED,
                check(mix(100).withLookChoices(specials("forged")), drive(100), LISTED));
        assertEquals(EditVerdict.OK, check(hornSet, drive(100), hornedListed));
        assertEquals(EditVerdict.OK, check(special, drive(100), LISTED));
        assertEquals(List.of(), EditRules.lookEntries(LookChoice.SPECIAL_GENE, ONE_SET));
        assertEquals(
                List.of("glow", "venom", "spikes"),
                EditRules.lookEntries(LookChoice.SPECIAL_GENE, LISTED));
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

    /**
     * A new named variant pick (D800) is refused for each fault of {@code NamedVariants.allowed}:
     * an id that the species does not list, a drive below 100 %, a skin that the species lacks and
     * a gene that the drive has not isolated. The same pick passes on a drive that allows it.
     */
    @Test
    void aNewNamedVariantIsRefusedForEachFault() {
        BaseSpecies species = withNamed(TWO_SETS, alpha());
        DriveData fox = drive(100).withSample(dna(EntityTypes.FOX, null, 1.0));
        DinoData picked = namedPick(mix(100), Optional.of(SORNA), "alpha");
        NamedVariant isla = new NamedVariant("alpha", "isla", Map.of(AGGRESSION, 40.0));
        NamedVariant clever = new NamedVariant("alpha", SORNA, Map.of(INTELLIGENCE, 10.0));

        assertEquals(EditVerdict.OK, checkAgainst(picked, fox, species, mix(100)));
        assertEquals(
                EditVerdict.NAMED_VARIANT_UNKNOWN,
                checkAgainst(picked, fox, withNamed(TWO_SETS), mix(100)));
        assertEquals(
                EditVerdict.LOOK_CLOSED,
                checkAgainst(
                        picked,
                        drive(99).withSample(dna(EntityTypes.FOX, null, 1.0)),
                        species,
                        mix(100)));
        assertEquals(
                EditVerdict.PHENOTYPE_UNKNOWN_VARIANT,
                checkAgainst(
                        namedPick(mix(100), Optional.empty(), "alpha"),
                        fox,
                        withNamed(TWO_SETS, isla),
                        mix(100)));
        assertEquals(
                EditVerdict.NAMED_VARIANT_GENE_NOT_ISOLATED,
                checkAgainst(picked, fox, withNamed(TWO_SETS, clever), mix(100)));
    }

    /**
     * A pick that the Sequencer holds is never a reason to refuse: a data reload took its id away
     * and the drive has not isolated its gene, and the wish with an immunity edit passes.
     */
    @Test
    void aKeptNamedVariantIsNoReasonToRefuse() {
        DinoData stored = namedPick(mix(100), Optional.of(SORNA), "alpha");
        DinoData wish = withEdit(namedPick(mix(100), Optional.of(SORNA), "alpha"), IMMUNITY, 5);

        assertEquals(EditVerdict.OK, checkAgainst(wish, drive(100), withNamed(TWO_SETS), stored));
    }

    /**
     * An own edit of a gene that the pick sets must stay as it is stored: its bar is locked. The
     * same edits with no pick pass.
     */
    @Test
    void anOwnEditOfAGeneThatTheNamedVariantSetsIsRefused() {
        BaseSpecies species = withNamed(TWO_SETS, alpha());
        DriveData fox = drive(100).withSample(dna(EntityTypes.FOX, null, 1.0));
        DinoData stored = withEdit(namedPick(mix(100), Optional.of(SORNA), "alpha"), AGGRESSION, 5);
        DinoData changed =
                withEdit(namedPick(mix(100), Optional.of(SORNA), "alpha"), AGGRESSION, 6);

        assertEquals(EditVerdict.GENE_SET_BY_VARIANT, checkAgainst(changed, fox, species, stored));
        assertEquals(
                EditVerdict.GENE_SET_BY_VARIANT,
                checkAgainst(changed.copy(), fox, species, mix(100)),
                "a new pick with an own edit of its gene");
        assertEquals(EditVerdict.OK, checkAgainst(stored.copy(), fox, species, stored));
        assertEquals(
                EditVerdict.OK,
                checkAgainst(withEdit(mix(100), AGGRESSION, 6), fox, species, stored));
    }

    /**
     * Below 100 % DNA a wish with a Phenotype is still refused: no edit stores the biome's. At 100
     * % the same wishes pass, so the DNA is the one reason.
     */
    @Test
    void aPhenotypeBelowOneHundredPercentIsStillRefusedWithANamedVariant() {
        BaseSpecies species = withNamed(TWO_SETS, alpha());
        DriveData fox = drive(99).withSample(dna(EntityTypes.FOX, null, 1.0));
        DriveData fullFox = drive(100).withSample(dna(EntityTypes.FOX, null, 1.0));
        DinoData stored = namedPick(mix(100), Optional.of(SORNA), "alpha");
        DinoData sorna = mix(100).withLookChoices(look(variantPick(SORNA)));

        assertEquals(EditVerdict.LOOK_CLOSED, checkAgainst(stored.copy(), fox, species, stored));
        assertEquals(EditVerdict.LOOK_CLOSED, checkAgainst(sorna, fox, species, mix(100)));
        assertEquals(EditVerdict.OK, checkAgainst(stored.copy(), fullFox, species, stored));
        assertEquals(EditVerdict.OK, checkAgainst(sorna, fullFox, species, mix(100)));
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
        DriveData noBaseSet = drive(100).withHatch(base, SORNA).withHatch(base, NUBLAR);

        assertEquals(EditVerdict.PHENOTYPE_NOT_HATCHED, check(male(picks), onlySorna, TWO_SETS));
        assertEquals(EditVerdict.PHENOTYPE_NOT_HATCHED, check(male(picks), noBaseSet, TWO_SETS));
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
     * An animal has one belly, whatever its set calls it: the one of the male JW Gallimimus is
     * white. Each of the two bellies alone passes on the model of both sets.
     */
    @Test
    void anOrderWithTwoBelliesIsRefusedAlsoWhenTheirNamesDiffer() {
        BaseSpecies facts = LookRowsTest.shippedFacts("gallimimus");
        DriveData hatched = drive(100).withHatch(base).withHatch(base, "jw");
        VariantLayer white = new VariantLayer("jw", "white");
        VariantLayer green = VariantLayer.ownSet("green");
        EditVerdict refused = EditVerdict.PHENOTYPE_LAYER_INVALID;
        for (String worn : List.of(VariantLayer.OWN_SET, "jw")) {
            for (VariantLayer belly : List.of(BELLY, white)) {
                Phenotype oneBelly = orderOn(worn, green, belly);
                assertEquals(EditVerdict.OK, check(male(oneBelly), hatched, facts), worn + belly);
            }
            assertEquals(
                    refused, check(male(orderOn(worn, BELLY, green, white)), hatched, facts), worn);
            assertEquals(refused, check(male(orderOn(worn, white, BELLY)), hatched, facts), worn);
        }
    }

    /** The stripes of both raptors can be on together, each of them once (D811). */
    @Test
    void theSameNamedPatternsOfTwoVariantsPassTogether() {
        BaseSpecies facts = LookRowsTest.shippedFacts("velociraptor");
        DriveData hatched = drive(100).withHatch(base).withHatch(base, SORNA);
        VariantLayer own = VariantLayer.ownSet("stripes");
        VariantLayer sorna = new VariantLayer(SORNA, "stripes");
        for (String worn : List.of(VariantLayer.OWN_SET, SORNA)) {
            Phenotype both = orderOn(worn, BELLY, own, sorna);
            assertEquals(EditVerdict.OK, check(male(both), hatched, facts), worn);
            assertEquals(
                    EditVerdict.PHENOTYPE_LAYER_INVALID,
                    check(male(orderOn(worn, own, sorna, own)), hatched, facts),
                    worn);
        }
    }

    /** The look of an animal that wears a set, with these layers from the bottom to the top. */
    private static Phenotype orderOn(String wornSet, VariantLayer... order) {
        LayerPicks picks = new LayerPicks(Map.of(), List.of(order));
        return new Phenotype(Optional.of(wornSet), Optional.empty(), Optional.of(picks));
    }

    /**
     * A fixed layer is Base or a detail layer: its variant must be one of the species, and a
     * pattern layer belongs in the order.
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

    /** The base set is one of the sets of each species, also of one whose file lists others. */
    @Test
    void theBaseSetIsAFixedLayerVariantOfEverySpecies() {
        Phenotype baseSetEyes =
                layerPicks(
                        Map.of("eyes", VariantLayer.OWN_SET, "base", VariantLayer.OWN_SET),
                        List.of());

        assertEquals(EditVerdict.OK, check(male(baseSetEyes), bothHatched(), TWO_SETS));
        assertEquals(EditVerdict.OK, check(male(baseSetEyes), drive(100).withHatch(base), ONE_SET));
        assertEquals(
                EditVerdict.OK,
                check(
                        mix(100).withLookChoices(look(variantPick(VariantLayer.OWN_SET))),
                        drive(100),
                        TWO_SETS));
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
     * A fixed layer that is not Base and not a detail layer of its variant for the chosen sex in
     * the layer table is refused: a name that the table does not hold, a layer of the other sex
     * only (the male Brachiosaurus blue), a horn layer of a species with no horns, and a pattern.
     */
    @Test
    void anUnknownDetailLayerIsRefused() {
        DriveData hatched = drive(100).withHatch(base);
        BaseSpecies rex = table("tyrannosaurus_rex");

        assertEquals(
                EditVerdict.PHENOTYPE_LAYER_INVALID,
                check(male(ownSetPick("wings")), hatched, ONE_SET));
        assertEquals(
                EditVerdict.PHENOTYPE_LAYER_INVALID,
                check(female(ownSetPick("blue")), hatched, table("brachiosaurus")));
        assertEquals(
                EditVerdict.PHENOTYPE_LAYER_INVALID,
                check(male(ownSetPick("horn1")), hatched, rex));
        // A colour layer of the table is no detail layer either.
        assertEquals(
                EditVerdict.PHENOTYPE_LAYER_INVALID, check(male(ownSetPick("feet")), hatched, rex));
    }

    /**
     * A detail layer of the layer table for the chosen sex is a fixed layer; the same name on a
     * species whose table lacks it is refused.
     */
    @Test
    void aKnownDetailLayerPasses() {
        DriveData hatched = drive(100).withHatch(base);
        BaseSpecies rex = table("tyrannosaurus_rex");
        BaseSpecies brachiosaurus = table("brachiosaurus");
        BaseSpecies triceratops = table("triceratops");

        assertEquals(EditVerdict.OK, check(male(ownSetPick("eyes")), hatched, ONE_SET));
        assertEquals(EditVerdict.OK, check(male(ownSetPick("teeth")), hatched, rex));
        assertEquals(
                EditVerdict.PHENOTYPE_LAYER_INVALID,
                check(male(ownSetPick("teeth")), hatched, brachiosaurus));
        assertEquals(EditVerdict.OK, check(female(ownSetPick("toes")), hatched, brachiosaurus));
        assertEquals(
                EditVerdict.PHENOTYPE_LAYER_INVALID,
                check(female(ownSetPick("toes")), hatched, rex));
        assertEquals(EditVerdict.OK, check(male(ownSetPick("horn2_grey")), hatched, triceratops));
        assertEquals(
                EditVerdict.PHENOTYPE_LAYER_INVALID,
                check(male(ownSetPick("horn2_grey")), hatched, brachiosaurus));
        BaseSpecies.DetailLayer femaleHorn =
                new BaseSpecies.DetailLayer(VariantLayer.ownSet("horn1"), Gender.FEMALE);
        assertTrue(triceratops.detailLayers().contains(femaleHorn));
    }

    /**
     * An animal draws the detail layers of the set that it wears, so a colour for any other one is
     * refused: a JPTG Dilophosaurus has no white frills, and a JP male no green ones. A colour of a
     * set that lacks the layer for the sex is refused too.
     */
    @Test
    void aDetailLayerThatTheWornSetDoesNotHaveIsRefused() {
        BaseSpecies facts = LookRowsTest.shippedFacts("dilophosaurus");
        DriveData hatched = drive(100).withHatch(base).withHatch(base, "jptg");
        EditVerdict refused = EditVerdict.PHENOTYPE_LAYER_INVALID;

        assertEquals(refused, check(female(detailOf("jptg", "frillswhite", "")), hatched, facts));
        assertEquals(refused, check(male(detailOf("", "frillsgreen", "jptg")), hatched, facts));
        assertEquals(refused, check(male(detailOf("jptg", "frillsgreen", "")), hatched, facts));

        assertEquals(
                EditVerdict.OK, check(female(detailOf("", "frillswhite", "")), hatched, facts));
        assertEquals(
                EditVerdict.OK, check(female(detailOf("jptg", "frillsgreen", "")), hatched, facts));
        assertEquals(EditVerdict.OK, check(male(detailOf("", "eyes", "jptg")), hatched, facts));
    }

    /** The look of an animal that wears a set, with one detail layer in the colour of a set. */
    private static Phenotype detailOf(String wornSet, String layer, String colourOf) {
        LayerPicks picks = new LayerPicks(Map.of(layer, colourOf), List.of());
        return new Phenotype(Optional.of(wornSet), Optional.empty(), Optional.of(picks));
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
            DinoData otherPick = mix(100).withGenderChoice(other, false);
            assertEquals(EditVerdict.OK, EditRules.check(wish, below, wish));
            assertEquals(EditVerdict.EDIT_BELOW_THRESHOLD, EditRules.check(wish, below, otherPick));
            assertEquals(EditVerdict.OK, EditRules.check(mix(100), below, wish));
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

    /**
     * A sure Male turns not sure on a drive below 80 %, and it stays so when the DNA is back: only
     * the player's click makes it sure again (D906). The choice stays, and a genome that keeps its
     * flag comes back as it is.
     */
    @Test
    void aSurePickThatTheDnaLosesStaysUnsureWhenTheDnaIsBack() {
        DinoData clicked = mix(100).withGenderChoice(GenderChoice.MALE, true);

        assertSame(clicked, EditRules.withoutLostSure(clicked, drive(80), GATES));
        DinoData atSixty = EditRules.withoutLostSure(clicked, drive(60), GATES);
        assertFalse(atSixty.genderSure());
        assertEquals(GenderChoice.MALE, atSixty.genderChoice());
        assertEquals(0, atSixty.editCount());
        assertSame(atSixty, EditRules.withoutLostSure(atSixty, drive(100), GATES));
    }

    /**
     * A Male picked at 75 % DNA never turns sure by itself (D906): not at 80 % with both slots in
     * use, not when clones open a third slot for it, and not at 100 % with every slot free.
     */
    @Test
    void newDnaAndAFreeSlotNeverMakeAStoredPickSure() {
        DinoData male = mix(100).withGenderChoice(GenderChoice.MALE, false);
        DinoData full = withEdits(male.copy(), Map.of(IMMUNITY, 5.0, SPEED, 5.0));
        DriveData threeClones = drive(80).withHatch(base).withHatch(base).withFailedEgg(base);

        assertSame(full, EditRules.withoutLostSure(full, drive(80), GATES));
        assertSame(full, EditRules.withoutLostSure(full, threeClones, GATES));
        assertFalse(EditRules.storedSure(full, threeClones, GATES));
        assertSame(male, EditRules.withoutLostSure(male, drive(100), GATES));
    }

    /**
     * One rule for the stored flag ({@link EditRules#storedSure}): a sure pick that a drive with
     * three slots allowed turns not sure on a drive with two, and the pick stays (F8).
     */
    @Test
    void aSurePickOnADriveWithFewerSlotsTurnsUnsure() {
        DinoData sure =
                withEdits(mix(100), Map.of(IMMUNITY, 5.0, SPEED, 5.0))
                        .withGenderChoice(GenderChoice.MALE, true);
        DriveData threeClones = drive(80).withHatch(base).withHatch(base).withFailedEgg(base);

        assertSame(sure, EditRules.withoutLostSure(sure, threeClones, GATES));
        DinoData twoSlots = EditRules.withoutLostSure(sure, drive(80), GATES);
        assertFalse(twoSlots.genderSure());
        assertEquals(GenderChoice.MALE, twoSlots.genderChoice());
        assertFalse(EditRules.storedSure(sure, drive(80), GATES));
        assertTrue(EditRules.storedSure(sure, threeClones, GATES));
    }

    /**
     * Both slots are in use at 80 % beside a Male that is not sure: a donor and another gene value
     * pass, and the Male stays not sure (D906). An edit of a third gene needs a slot, as ever.
     */
    @Test
    void anUnsurePickWithFullSlotsRefusesNoOtherChange() {
        EditContext eighty = context(drive(80), ONE_SET, GATES);
        Map<Genes.Gene, Double> two = Map.of(IMMUNITY, 5.0, SPEED, 5.0);
        DinoData stored = withEdits(mix(100), two).withGenderChoice(GenderChoice.MALE, false);
        DinoData wish =
                withEdits(mix(90, donor(EntityTypes.WOLF, 10)), Map.of(IMMUNITY, 6.0, SPEED, 5.0))
                        .withGenderChoice(GenderChoice.MALE, false);

        assertEquals(EditVerdict.OK, EditRules.check(wish, eighty, stored));
        assertFalse(EditRules.storedGenome(wish, eighty, stored).genderSure());
        DinoData third = withEdit(wish.copy(), JUMP, 5);
        assertEquals(EditVerdict.TOO_MANY_EDITS, EditRules.check(third, eighty, stored));
    }

    /**
     * The click for a sure Male that comes when the drive does not allow it any more, with no slot
     * free or below 80 %: the Male stays not sure, and the edit beside it passes.
     */
    @Test
    void aClickThatTheDriveDoesNotAllowLeavesThePickUnsureAndRefusesNothing() {
        DinoData stored = mix(100).withGenderChoice(GenderChoice.MALE, false);
        DinoData clicked = mix(100).withGenderChoice(GenderChoice.MALE, true);
        DinoData full = withEdits(clicked.copy(), Map.of(IMMUNITY, 5.0, SPEED, 5.0));

        for (int dna : List.of(79, 80)) {
            EditContext context = context(drive(dna), ONE_SET, GATES);
            assertEquals(EditVerdict.OK, EditRules.check(full, context, stored), dna + " %");
            DinoData kept = EditRules.storedGenome(full, context, stored);
            assertFalse(kept.genderSure(), dna + " %");
            assertEquals(2, kept.editCount(), dna + " %");
        }
        EditContext eighty = context(drive(80), ONE_SET, GATES);
        assertTrue(EditRules.storedGenome(clicked, eighty, stored).genderSure());
    }

    /**
     * A later edit carries no click: the server keeps its sure Male with its slot, so a second gene
     * edit passes no more than it did for the sure Male itself.
     */
    @Test
    void aLaterEditKeepsTheStoredSurePickAndItsSlot() {
        EditContext eighty = context(drive(80), ONE_SET, GATES);
        DinoData stored = mix(100).withGenderChoice(GenderChoice.MALE, true);
        DinoData one = withEdit(mix(100), IMMUNITY, 5).withGenderChoice(GenderChoice.MALE, false);
        DinoData two = withEdit(one.copy(), SPEED, 5);

        assertEquals(EditVerdict.OK, EditRules.check(one, eighty, stored));
        assertTrue(EditRules.storedGenome(one, eighty, stored).genderSure());
        assertEquals(EditVerdict.TOO_MANY_EDITS, EditRules.check(two, eighty, stored));
        DinoData female = one.withGenderChoice(GenderChoice.FEMALE, false);
        assertFalse(
                EditRules.storedGenome(female, eighty, stored).genderSure(),
                "a Female took the click of the Male");
    }

    // Colours.

    @Test
    void aFreeColourWithTheColourGeneLockedIsRefused() {
        DinoData free = mix(100).withLayerColours(Map.of(BASE, LayerColour.of(0x123456)));

        assertEquals(EditVerdict.COLOUR_LOCKED, check(free, drive(100), ONE_SET));
        assertEquals(EditVerdict.OK, check(free, withFishColours(drive(100)), ONE_SET));
    }

    /**
     * Below the edit threshold the colour window is locked, so the server takes no colour of the
     * player's own there either, though the drive has every fish colour; a donor swatch still goes
     * on (F5).
     */
    @Test
    void aFreeColourBelowTheEditThresholdIsRefusedThoughTheColourGeneIsIsolated() {
        DinoData free = mix(100).withLayerColours(Map.of(BASE, LayerColour.of(0x123456)));
        DinoData swatch =
                mix(70, donor(EntityTypes.TURTLE, 30))
                        .withLayerColours(Map.of(BASE, LayerColour.of(TURTLE_RGB)));

        assertEquals(EditVerdict.COLOUR_LOCKED, check(free, withFishColours(drive(69)), ONE_SET));
        assertEquals(EditVerdict.OK, check(free, withFishColours(drive(70)), ONE_SET));
        assertEquals(EditVerdict.OK, check(swatch, withFishColours(drive(60)), ONE_SET));
        assertFalse(EditRules.canColourFreely(withFishColours(drive(69)), 69, GATES));
        assertTrue(EditRules.canColourFreely(withFishColours(drive(70)), 70, GATES));
    }

    /**
     * A donor at 0 % gives no swatch, and a donor's swatches are the two that the screen offers:
     * the first two colours of its base coat, not a third one or another coat's (F6).
     */
    @Test
    void onlyTheTwoSwatchesOfADonorWithAShareGoOnWithTheColourGeneLocked() {
        DriveData withCat = drive(100).withSample(dna(EntityTypes.CAT, null, 1.0));
        DinoData cat = mix(70, donor(EntityTypes.CAT, 30));
        DinoData turtleAtZero = mix(100, donor(EntityTypes.TURTLE, 0));

        assertEquals(EditVerdict.COLOUR_LOCKED, check(baseColour(turtleAtZero, TURTLE_RGB), 100));
        assertEquals(EditVerdict.OK, check(baseColour(cat, CAT_FIRST), withCat, ONE_SET));
        assertEquals(EditVerdict.OK, check(baseColour(cat, CAT_SECOND), withCat, ONE_SET));
        assertEquals(
                EditVerdict.COLOUR_LOCKED, check(baseColour(cat, CAT_THIRD), withCat, ONE_SET));
        assertEquals(
                EditVerdict.COLOUR_LOCKED, check(baseColour(cat, CAT_STRIPE), withCat, ONE_SET));
        assertEquals(
                List.of(CAT_FIRST, CAT_SECOND),
                EditRules.donorSwatchColours(GeneTable.current().of(EntityTypes.CAT), null));
    }

    // The swatch colours of a donor's variant (F1.4d A9d).

    /** The rule gives the variant's coat, and the check takes that coat's colours only. */
    @Test
    void aVariantWithACoatGivesThatCoat() {
        String striped = "minecraft:stripes";
        DriveData withCat = drive(100).withSample(dna(EntityTypes.CAT, striped, 1.0));
        DinoData cat = mix(70, new Share(new DinoData.EntityInfo(EntityTypes.CAT, striped), 30));

        assertEquals(
                List.of(CAT_STRIPE, CAT_STRIPE_DARKER),
                EditRules.donorSwatchColours(GeneTable.current().of(EntityTypes.CAT), striped));
        assertEquals(EditVerdict.OK, check(baseColour(cat, CAT_STRIPE), withCat, ONE_SET));
        assertEquals(EditVerdict.OK, check(baseColour(cat, CAT_STRIPE_DARKER), withCat, ONE_SET));
        assertEquals(
                EditVerdict.COLOUR_LOCKED, check(baseColour(cat, CAT_FIRST), withCat, ONE_SET));
    }

    /** A Black Wolf: the second swatch is its one colour, 25 % darker. */
    @Test
    void aCoatWithOneColourGivesASecondSwatchADarkerShade() {
        int black = 0x39363C;
        GeneData wolf = new GeneData(Map.of(), Map.of("black", List.of(black)));

        assertEquals(
                List.of(black, ARGB.scaleRGB(black, 0.75F)),
                EditRules.donorSwatchColours(wolf, "minecraft:black"));
    }

    @Test
    void aCoatWithTwoColoursKeepsBoth() {
        GeneData bee = new GeneData(Map.of(), Map.of("base", List.of(0xE6C15E, 0x5A3023)));

        assertEquals(List.of(0xE6C15E, 0x5A3023), EditRules.donorSwatchColours(bee, null));
    }

    @Test
    void aRegistryIdAndAHorseMarkingFindTheirCoat() {
        GeneData data = coats("base", "pale", "chestnut", "red_blue");

        assertEquals(withDarker(2), EditRules.donorSwatchColours(data, "minecraft:pale"));
        assertEquals(withDarker(3), EditRules.donorSwatchColours(data, "chestnut"));
        assertEquals(withDarker(3), EditRules.donorSwatchColours(data, "chestnut.white_dots"));
        assertEquals(withDarker(4), EditRules.donorSwatchColours(data, "red_blue"));
    }

    /** A variant that the data does not list, or lists with no colour, has the base coat. */
    @Test
    void anUnknownVariantGivesTheBaseCoat() {
        GeneData withEmptyCoat =
                new GeneData(Map.of(), Map.of("base", List.of(1), "pale", List.of()));

        assertEquals(
                withDarker(2), EditRules.donorSwatchColours(coats("pale", "base"), "other:ghost"));
        assertEquals(withDarker(1), EditRules.donorSwatchColours(withEmptyCoat, "minecraft:pale"));
    }

    /** With no variant: the base coat, else the first coat with a colour, else none. */
    @Test
    void noVariantGivesTodaysColours() {
        GeneData noBase = coats("pale", "black");
        GeneData noColour = new GeneData(Map.of(), Map.of("base", List.of()));

        assertEquals(withDarker(2), EditRules.donorSwatchColours(coats("pale", "base"), null));
        assertEquals(withDarker(1), EditRules.donorSwatchColours(noBase, null));
        assertEquals(List.of(), EditRules.donorSwatchColours(noColour, "minecraft:pale"));
        assertEquals(List.of(), EditRules.donorSwatchColours(null, "minecraft:pale"));
    }

    /**
     * With the colour gene locked, the swatch colours that only a leaving donor gave leave with it,
     * so an applied swatch never holds its donor in the mix (F4). Colours of the player's own stay
     * where the drive allows them.
     */
    @Test
    void aDonorThatLeavesTakesTheSwatchColourThatOnlyItGave() {
        Map<VariantLayer, LayerColour> turtleBase = Map.of(BASE, LayerColour.of(TURTLE_RGB));
        DinoData applied = mix(70, donor(EntityTypes.TURTLE, 30)).withLayerColours(turtleBase);
        DinoData left = mix(100).withLayerColours(turtleBase);
        EditContext locked = context(drive(100), ONE_SET, GATES);

        assertSame(applied, EditRules.withoutLockedColours(applied, locked));
        assertEquals(EditVerdict.COLOUR_LOCKED, EditRules.check(left, locked));
        DinoData cleared = EditRules.withoutLockedColours(left, locked);
        assertTrue(cleared.layerColours().isEmpty());
        assertEquals(EditVerdict.OK, EditRules.check(cleared, locked));
        EditContext free = context(withFishColours(drive(100)), ONE_SET, GATES);
        assertSame(left, EditRules.withoutLockedColours(left, free));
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
        DinoData twoDonors = mix(50, donor(EntityTypes.TURTLE, 30), donor(EntityTypes.WOLF, 20));
        DinoData twoSpecials = mix(100).withLookChoices(specials("glow", "venom"));

        assertEquals(1, EditRules.donorSlots(79, gates));
        assertEquals(EditVerdict.TOO_MANY_DONORS, check(twoDonors, drive(79), ONE_SET, gates));
        assertEquals(2, EditRules.donorSlots(80, gates));
        assertEquals(EditVerdict.OK, check(twoDonors, drive(80), ONE_SET, gates));
        assertEquals(1, EditRules.specialSlots(89, gates));
        assertEquals(
                EditVerdict.TOO_MANY_SPECIAL_GENES, check(twoSpecials, drive(89), LISTED, gates));
        assertEquals(2, EditRules.specialSlots(90, gates));
        assertEquals(EditVerdict.OK, check(twoSpecials, drive(90), LISTED, gates));
    }

    /** Replaces {@code PacketValidationTest.editInfoInRangeIsAccepted}. */
    @Test
    void aFullEditThatTheScreenCanMakeIsAccepted() {
        DinoData full =
                withEdits(
                                mix(
                                        50,
                                        donor(EntityTypes.TURTLE, 20),
                                        donor(EntityTypes.WOLF, 20),
                                        donor(EntityTypes.PIG, 10)),
                                Map.of(IMMUNITY, -30.0, SPEED, 30.0))
                        .withLayerColours(Map.of(BASE, LayerColour.of(TURTLE_RGB)));

        assertEquals(EditVerdict.OK, check(full, threeClones(drive(100)), ONE_SET));
    }

    /**
     * The server never takes a derived value from the wish: the stored copy has the drive's id as
     * its source, no rolled value, and the player's click only where the drive allows it.
     */
    @Test
    void theStoredCopyTakesTheDriveIdFromTheServerAndTheClickOnlyWhenAllowed() {
        UUID forged = UUID.fromString("00000000-0000-0000-0000-0000000000ff");
        DinoData wish = mix(100).withGenderChoice(GenderChoice.MALE, true).withSourceDrive(forged);
        DinoData before = wish.copy();
        DinoData clean = mix(100);

        DinoData stored = EditRules.storedGenome(wish, context(drive(85), ONE_SET, GATES), clean);

        assertTrue(stored.genderSure());
        assertEquals(GenderChoice.MALE, stored.genderChoice());
        assertEquals(Optional.of(DRIVE_ID), stored.sourceDrive());
        assertTrue(stored.variation().isEmpty());
        assertEquals(before, wish, "the wish changed");
        assertNotSame(wish, stored);
        assertFalse(
                EditRules.storedGenome(wish, context(drive(79), ONE_SET, GATES), clean)
                        .genderSure());
        assertFalse(
                EditRules.storedGenome(
                                mix(100).withGenderChoice(GenderChoice.RANDOM, true),
                                context(drive(100), ONE_SET, GATES),
                                clean)
                        .genderSure());
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        EditRules.storedGenome(
                                wish,
                                context(
                                        DriveData.EMPTY.withSample(dna(base, null, 1.0)),
                                        ONE_SET,
                                        GATES),
                                clean));
    }

    // Fixtures.

    /** One donor's share of the mix. */
    private record Share(DinoData.EntityInfo donor, double percent) {}

    private static Share donor(EntityType<?> type, double percent) {
        return new Share(new DinoData.EntityInfo(type, null), percent);
    }

    /** The two swatches of a coat with one colour: the colour, and the same one 25 % darker. */
    private static List<Integer> withDarker(int rgb) {
        return List.of(rgb, ARGB.scaleRGB(rgb, 0.75F));
    }

    /** Gene data with the coats in this order, each with its place, from 1, as its one colour. */
    private static GeneData coats(String... names) {
        Map<String, List<Integer>> coats = LinkedHashMap.newLinkedHashMap(names.length);
        for (String name : names) {
            coats.put(name, List.of(coats.size() + 1));
        }
        return new GeneData(Map.of(), coats);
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

    /** A copy of the wish with a plain colour on its base layer. */
    private static DinoData baseColour(DinoData wish, int rgb) {
        return wish.withLayerColours(Map.of(BASE, LayerColour.of(rgb)));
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

    /** A 100 % drive that has hatched the base set and both variants of {@link #TWO_SETS}. */
    private static DriveData bothHatched() {
        return drive(100).withHatch(base).withHatch(base, SORNA).withHatch(base, NUBLAR);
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

    /** A named variant of the Sorna skin that sets aggression, which the fox gives. */
    private static NamedVariant alpha() {
        return new NamedVariant("alpha", SORNA, Map.of(AGGRESSION, 40.0));
    }

    /** {@code species} with these named variants. */
    private static BaseSpecies withNamed(BaseSpecies species, NamedVariant... named) {
        return new BaseSpecies(
                species.dinosaur(),
                species.noDonorJump(),
                species.hornLists(),
                species.variants(),
                species.colourLayers(),
                species.lookLists(),
                species.detailLayers(),
                species.colourUnits(),
                List.of(named),
                species.sets(),
                species.rows());
    }

    /** A copy of the wish with a named variant pick, as the screen sends it. */
    private static DinoData namedPick(DinoData wish, Optional<String> skin, String id) {
        Phenotype pick =
                new Phenotype(skin, Optional.of(id), Optional.empty(), Map.of(AGGRESSION, 30.0));
        return wish.withLookChoices(look(pick));
    }

    /** The server's check of a wish against the genome that the Sequencer holds. */
    private static EditVerdict checkAgainst(
            DinoData wish, DriveData drive, BaseSpecies species, DinoData stored) {
        return EditRules.check(wish, context(drive, species, GATES), stored);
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

    /** A 100 % wish for a female (sure) with the Phenotype {@code picks}. */
    private static DinoData female(Phenotype picks) {
        return mix(100).withGenderChoice(GenderChoice.FEMALE, true).withLookChoices(look(picks));
    }

    /** Layer picks with one fixed layer of the own set and no order. */
    private static Phenotype ownSetPick(String layer) {
        return layerPicks(Map.of(layer, VariantLayer.OWN_SET), List.of());
    }

    /** The detail layer eyes of both sexes in each of {@code variants}. */
    private static List<BaseSpecies.DetailLayer> eyesOf(String... variants) {
        List<BaseSpecies.DetailLayer> eyes = new ArrayList<>();
        for (String variant : variants) {
            for (Gender sex : Gender.values()) {
                eyes.add(new BaseSpecies.DetailLayer(new VariantLayer(variant, "eyes"), sex));
            }
        }
        return eyes;
    }

    /** The rows of the fixture species: stripes for a male and spots for a female, as a set has. */
    private static List<SpeciesLayers.Layer> rowsOf(
            SkinSet set, @Nullable Identifier model, Gender sex) {
        List<String> names = new ArrayList<>(List.of("base", "belly", "eyes"));
        if (sex == Gender.MALE && !set.id().equals(NUBLAR)) {
            names.add("stripes");
        }
        if (sex == Gender.FEMALE && !set.id().equals(SORNA)) {
            names.add("spots");
        }
        return names.stream().map(LookRowsTest::row).toList();
    }

    /**
     * {@link #ONE_SET}'s colour layers with the detail layers of a species of the mod, from the
     * layer table, as both {@link BaseSpecies#of} methods fill them.
     */
    private static BaseSpecies table(String species) {
        return new BaseSpecies(
                true,
                false,
                false,
                ONE_SET.variants(),
                ONE_SET.colourLayers(),
                BaseSpecies.LookLists.NONE,
                BaseSpecies.detailLayersOf(
                        Identifier.fromNamespaceAndPath("projectnublar", species),
                        ONE_SET.variants()));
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
                d.sliderRangeAtEditThreshold(),
                d.sliderRangeAtFull(),
                d.previewCensorBelow(),
                d.hornListThreshold(),
                d.randomGeneRange(),
                d.rabbitAlbinoChance());
    }

    /** The default editing values with this least share of the base. */
    private static EditGates baseFloor(int baseMinShare) {
        EditGates d = EditGates.DEFAULTS;
        return new EditGates(
                d.cloneThreshold(),
                d.editThreshold(),
                d.genderSureThreshold(),
                d.genderRandomChance(),
                d.donorSlotThresholds(),
                d.donorMaxShare(),
                d.attackDefenseThreshold(),
                d.clonesPerEditSlot(),
                d.startingEditSlots(),
                d.specialSlotThresholds(),
                d.variationPercent(),
                d.sliderRangeAtEditThreshold(),
                d.sliderRangeAtFull(),
                d.previewCensorBelow(),
                d.hornListThreshold(),
                d.randomGeneRange(),
                d.rabbitAlbinoChance(),
                baseMinShare);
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
