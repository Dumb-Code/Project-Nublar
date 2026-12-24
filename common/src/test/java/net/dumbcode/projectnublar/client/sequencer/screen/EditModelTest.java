package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditForm;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.GenomeRisk;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LookChoice;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.SkinNumbers;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.dumbcode.projectnublar.gui.widget.MixBar;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The model of the Edit page: one value that holds the rows, the mix, the gene values, the risk and
 * the verdict of the server's check for a candidate genome (F1.5 Task 15). A unit test has no
 * dinosaur of the mod, so the horse stands in as the base species, with the facts of a dinosaur.
 */
class EditModelTest {
    private static final EditGates GATES = EditGates.DEFAULTS;
    private static final UUID DRIVE_ID = UUID.fromString("00000000-0000-0000-0000-00000000e015");
    private static final double TOLERANCE = 1e-9;
    private static final int TURTLE_RGB = 0x4E9E40;
    private static final VariantLayer BASE_LAYER = VariantLayer.ownSet("base");
    private static final ColourSwatch TURTLE_COLOURS =
            new ColourSwatch(0xFF4E9E40, 0xFF8FA84A, 0xFFC9BC86);
    private static final ColourSwatch OTHER_COLOURS =
            new ColourSwatch(0xFF808080, 0xFF808080, 0xFF808080);
    private static final int DIM = 0xFF606060;

    /** The wolf's set of the approved mock-up, as its card file has it. */
    private static final AnimalCard.ColourSet WOLF_CARD =
            new AnimalCard.ColourSet(0xEDEDED, 0xB8B0A4, 0x7E6E5A);

    /** A one-set dinosaur stand-in with a Base layer only. */
    private static final BaseSpecies DINOSAUR =
            new BaseSpecies(
                    true,
                    false,
                    false,
                    List.of(VariantLayer.OWN_SET),
                    List.of(new BaseSpecies.ColourLayer(VariantLayer.ownSet("base"), null)));

    /** The same stand-in with the Triceratops horn lists. */
    private static final BaseSpecies HORNED =
            new BaseSpecies(
                    true,
                    false,
                    true,
                    List.of(VariantLayer.OWN_SET),
                    List.of(new BaseSpecies.ColourLayer(VariantLayer.ownSet("base"), null)));

    /**
     * A stand-in with a second skin set, which no fossil of these tests gives, and male Stripes in
     * both sets, for a mixed look's layer picks (D811).
     */
    private static final BaseSpecies STRIPED =
            new BaseSpecies(
                    true,
                    false,
                    false,
                    List.of(VariantLayer.OWN_SET, "sorna"),
                    List.of(
                            new BaseSpecies.ColourLayer(VariantLayer.ownSet("base"), null),
                            new BaseSpecies.ColourLayer(
                                    VariantLayer.ownSet("stripes"), Gender.MALE)),
                    BaseSpecies.LookLists.NONE,
                    List.of(),
                    Map.of(),
                    List.of(),
                    List.of(set(VariantLayer.OWN_SET), set("sorna")),
                    (set, model, sex) -> sex == Gender.MALE ? List.of(stripes()) : List.of());

    private static Genes.Gene immunity;
    private static Genes.Gene speed;
    private static EntityType<?> base;

    private Map<EntityType<?>, GeneData> loadedBefore = Map.of();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        base = EntityTypes.HORSE;
        immunity = Genes.byName("immunity");
        speed = Genes.byName("speed");
    }

    @BeforeEach
    void publishTheTestTable() {
        this.loadedBefore = GeneTable.loaded().animals();
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.TURTLE,
                        new GeneData(Map.of(immunity, 50.0), Map.of("base", List.of(TURTLE_RGB))),
                        EntityTypes.WOLF,
                        new GeneData(Map.of(speed, 25.0), Map.of()),
                        EntityTypes.PIG,
                        new GeneData(Map.of(speed, -10.0), Map.of())));
    }

    @AfterEach
    void putTheLoadedAnimalsBack() {
        GeneTable.publishLoaded(this.loadedBefore);
    }

    // The rows.

    @Test
    void atSixtyPercentOneDonorRowIsOpenAndTheNextIsLockedAtSeventyFive() {
        EditModel model = model(baseOnly(), drive(60));

        assertEquals(1, model.donorSlots());
        assertTrue(model.hasOpenRow(), "no open donor row at 60 %");
        assertEquals(OptionalInt.of(75), model.lockedRowOpensAt());
        assertEquals(1, model.mixRows().size());
        assertTrue(model.mixRows().getFirst().base());

        EditModel filled = model(withShare(baseOnly(), EntityTypes.TURTLE, 10), drive(60));
        assertFalse(filled.hasOpenRow(), "a second donor row is open at 60 %");
        assertEquals(OptionalInt.of(75), filled.lockedRowOpensAt());
    }

    @Test
    void atOneHundredPercentThreeDonorRowsAreOpen() {
        EditModel model = model(baseOnly(), drive(100));

        assertEquals(3, model.donorSlots());
        assertTrue(model.hasOpenRow());
        assertEquals(OptionalInt.empty(), model.lockedRowOpensAt());

        DinoData threeDonors =
                withShare(
                        withShare(
                                withShare(baseOnly(), EntityTypes.TURTLE, 10),
                                EntityTypes.WOLF,
                                10),
                        EntityTypes.PIG,
                        10);
        EditModel full = model(threeDonors, drive(100));
        assertEquals(4, full.mixRows().size());
        assertFalse(full.hasOpenRow(), "an open row beside three donors");
        assertEquals(EditVerdict.OK, full.verdict());
    }

    @Test
    void belowTheCloneThresholdNoDonorRowIsOpenAndTheFirstOpensAtFifty() {
        EditModel model = model(baseOnly(), drive(49));

        assertEquals(0, model.donorSlots());
        assertFalse(model.hasOpenRow());
        assertEquals(OptionalInt.of(50), model.lockedRowOpensAt());
    }

    // A pick and the shares.

    @Test
    void aDonorPickFillsTheRowTheMixTheEffectsAndTheRiskInOneModel() {
        EditModel before = model(baseOnly(), drive(100));
        assertEquals(0, before.geneValues().percent(immunity), TOLERANCE);
        assertEquals(0, before.risk().failureChance(), TOLERANCE);

        EditModel after = model(withShare(baseOnly(), EntityTypes.TURTLE, 10), drive(100));

        List<EditModel.MixRow> rows = after.mixRows();
        assertEquals(2, rows.size());
        assertEquals(
                new EditModel.MixRow(base, null, 90, EditModel.BASE_COLOURS, true), rows.get(0));
        assertEquals(
                new EditModel.MixRow(EntityTypes.TURTLE, null, 10, TURTLE_COLOURS, false),
                rows.get(1));
        assertEquals(
                List.of(
                        new MixBar.Part(EditModel.BASE_COLOURS, 90),
                        new MixBar.Part(TURTLE_COLOURS, 10)),
                after.mixParts());
        // Turtle immunity 50 % at a tenth of the share, at most 50 %: 50 × 10 ÷ 50.
        assertEquals(10, after.geneValues().percent(immunity), TOLERANCE);
        assertTrue(after.risk().failureChance() > 0, "the risk does not follow the pick");
        assertEquals(EditVerdict.OK, after.verdict());
    }

    @Test
    void theSharesAlwaysAddUpToOneHundred() {
        DinoData candidate = baseOnly();
        int[][] moves = {{0, 30}, {1, 45}, {2, 80}, {0, 70}, {1, -5}, {2, 200}, {0, 0}, {1, 12}};
        List<EntityType<?>> donors = List.of(EntityTypes.TURTLE, EntityTypes.WOLF, EntityTypes.PIG);
        for (int[] move : moves) {
            candidate = withShare(candidate, donors.get(move[0]), move[1]);
            int total = 0;
            for (EditModel.MixRow row : model(candidate, drive(100)).mixRows()) {
                total += row.share();
            }
            assertEquals(100, total, "after a move of " + donors.get(move[0]) + " to " + move[1]);
        }
    }

    @Test
    void aDonorStopsAtFiftyPercentAndAtWhatTheBaseCanGive() {
        DinoData turtle = withShare(baseOnly(), EntityTypes.TURTLE, 70);
        assertEquals(50, shareOf(turtle, EntityTypes.TURTLE));
        assertEquals(50, turtle.getBasePercentage(), TOLERANCE);

        DinoData wolf = withShare(turtle, EntityTypes.WOLF, 40);
        assertEquals(0, shareOf(wolf, EntityTypes.WOLF));
        assertEquals(50, wolf.getBasePercentage(), TOLERANCE);

        DinoData lower = withShare(turtle, EntityTypes.TURTLE, 20);
        assertEquals(80, lower.getBasePercentage(), TOLERANCE, "a donor's drop goes to the base");

        DinoData wolfAgain = withShare(lower, EntityTypes.WOLF, 40);
        assertEquals(30, shareOf(wolfAgain, EntityTypes.WOLF));
        assertEquals(50, wolfAgain.getBasePercentage(), TOLERANCE);
    }

    // The base keeps its least share (D919).

    @Test
    void twoDonorsAtTheirEndLeaveTheBaseAtTheFloor() {
        DinoData sixty = withShare(baseOnly(), EntityTypes.TURTLE, 40);
        assertEquals(50, mostShareOf(sixty, EntityTypes.TURTLE, GATES));

        DinoData both =
                withShare(withShare(baseOnly(), EntityTypes.TURTLE, 30), EntityTypes.WOLF, 100);
        assertEquals(20, shareOf(both, EntityTypes.WOLF));
        assertEquals(50, both.getBasePercentage(), TOLERANCE);
        assertEquals(30, mostShareOf(both, EntityTypes.TURTLE, GATES));
        assertEquals(20, mostShareOf(both, EntityTypes.WOLF, GATES));
        assertEquals(both, withShare(both, EntityTypes.TURTLE, 100), "a donor grew past its end");

        DinoData start = withShare(sixty, EntityTypes.TURTLE, 30);
        start = withShare(start, EntityTypes.WOLF, 10);
        assertEquals(50, EditModel.lowestBaseShare(start, GATES));
        DinoData pulled = EditModel.withBaseShare(start, 0, GATES);
        assertEquals(50, pulled.getBasePercentage(), TOLERANCE, "the base's own slider");
        assertEquals(50, pulled.donorSharePercent(), TOLERANCE);
        assertEquals(65, mostShareOf(sixty, EntityTypes.TURTLE, gates(80, 35)), "not the gates");
    }

    @Test
    void aNewDonorTakesOnlyWhatTheBaseCanGive() {
        DinoData.EntityInfo wolf = new DinoData.EntityInfo(EntityTypes.WOLF, null);
        DinoData fiftyFive = withShare(baseOnly(), EntityTypes.TURTLE, 45);

        DinoData first = EditModel.withDonor(baseOnly(), null, wolf, GATES);
        DinoData second = EditModel.withDonor(fiftyFive, null, wolf, GATES);

        assertEquals(10, shareOf(first, EntityTypes.WOLF));
        assertEquals(90, first.getBasePercentage(), TOLERANCE);
        assertTrue(EditModel.canAddDonor(fiftyFive, GATES));
        assertEquals(5, shareOf(second, EntityTypes.WOLF));
        assertEquals(45, shareOf(second, EntityTypes.TURTLE));
        assertEquals(50, second.getBasePercentage(), TOLERANCE);
        assertEquals(EditVerdict.OK, model(second, drive(100)).verdict());
    }

    @Test
    void noDonorCanJoinAtTheFloor() {
        DinoData.EntityInfo wolf = new DinoData.EntityInfo(EntityTypes.WOLF, null);
        DinoData atFloor = withShare(baseOnly(), EntityTypes.TURTLE, 50);
        DinoData oneAbove = withShare(baseOnly(), EntityTypes.TURTLE, 49);

        assertFalse(EditModel.canAddDonor(atFloor, GATES));
        assertSame(atFloor, EditModel.withDonor(atFloor, null, wolf, GATES));
        assertTrue(EditModel.canAddDonor(oneAbove, GATES));
        assertFalse(EditModel.canAddDonor(oneAbove, gates(50, 51)), "not the gates");
    }

    /**
     * The × of a donor row: the base gets the donor's share, and with the colour gene locked the
     * swatch colour that only this donor gave leaves too. Another donor stays as it is.
     */
    @Test
    void withoutDonorGivesItsShareToTheBase() {
        DinoData.EntityInfo turtle = new DinoData.EntityInfo(EntityTypes.TURTLE, null);
        DinoData.EntityInfo wolf = new DinoData.EntityInfo(EntityTypes.WOLF, null);
        DinoData mix = withShare(baseOnly(), EntityTypes.TURTLE, 30);
        mix = withShare(mix, EntityTypes.WOLF, 10);
        mix = mix.withLayerColours(Map.of(BASE_LAYER, LayerColour.of(TURTLE_RGB)));
        EditModel model = model(mix, drive(100));
        assertEquals(EditVerdict.OK, model.verdict());

        DinoData noTurtle = model.withoutDonor(turtle);
        DinoData noWolf = model.withoutDonor(wolf);

        assertEquals(90, noTurtle.getBasePercentage(), TOLERANCE);
        assertEquals(Map.of(wolf, 10.0), noTurtle.getEntityPercentages());
        assertTrue(noTurtle.layerColours().isEmpty(), "the swatch of a donor that left stays");
        assertTrue(model(noTurtle, drive(100)).isSendable(mix));
        assertEquals(70, noWolf.getBasePercentage(), TOLERANCE);
        assertEquals(mix.layerColours(), noWolf.layerColours(), "the turtle still gives it");
        assertEquals(mix, model.candidate(), "the model's own candidate changed");
        assertEquals(mix, model.withoutDonor(new DinoData.EntityInfo(EntityTypes.PIG, null)));
        assertEquals(
                mix.layerColours(),
                model(mix, colouredDrive(100)).withoutDonor(turtle).layerColours(),
                "a colour of the player's own leaves with a donor");
    }

    /**
     * A genome stored before the floor (the lead's picture) loads unchanged, and the page shows it
     * with each donor cut in proportion (D919). A share that the cut rounds to 0 % leaves the mix.
     */
    @Test
    void aStoredMixBelowTheFloorShowsCorrected() {
        DinoData stored = baseOnly();
        stored.setBasePercentage(0);
        stored.addEntity(new DinoData.EntityInfo(EntityTypes.BEE, null), 40);
        stored.addEntity(new DinoData.EntityInfo(EntityTypes.GLOW_SQUID, null), 10);
        stored.addEntity(new DinoData.EntityInfo(EntityTypes.TROPICAL_FISH, null), 50);
        DinoData before = stored.copy();

        DinoData shown = EditForm.of(stored, GATES);

        assertEquals(50, shown.getBasePercentage(), TOLERANCE);
        assertEquals(20, shareOf(shown, EntityTypes.BEE));
        assertEquals(5, shareOf(shown, EntityTypes.GLOW_SQUID));
        assertEquals(25, shareOf(shown, EntityTypes.TROPICAL_FISH));
        assertEquals(before, stored, "the server's genome changed");
        assertEquals(shown, EditForm.of(shown, GATES));

        DinoData small = baseOnly();
        small.setBasePercentage(0);
        small.addEntity(new DinoData.EntityInfo(EntityTypes.TURTLE, null), 50);
        small.addEntity(new DinoData.EntityInfo(EntityTypes.WOLF, null), 49);
        small.addEntity(new DinoData.EntityInfo(EntityTypes.PIG, null), 1);
        DinoData cut = EditForm.of(small, gates(50, 60));
        assertEquals(60, cut.getBasePercentage(), TOLERANCE);
        assertEquals(20, shareOf(cut, EntityTypes.TURTLE));
        assertEquals(20, shareOf(cut, EntityTypes.WOLF));
        assertEquals(2, cut.getEntityPercentages().size(), "a donor of no share stays");
    }

    /**
     * The floor cuts the stored shares in proportion first, and only a donor that is then still
     * above its own most share is cut more: the base gets that rest.
     */
    @Test
    void aStoredMixIsCutInProportionBeforeADonorsOwnMostShare() {
        DinoData stored = baseOnly();
        stored.setBasePercentage(0);
        stored.addEntity(new DinoData.EntityInfo(EntityTypes.BEE, null), 40);
        stored.addEntity(new DinoData.EntityInfo(EntityTypes.GLOW_SQUID, null), 10);
        stored.addEntity(new DinoData.EntityInfo(EntityTypes.TROPICAL_FISH, null), 50);
        DinoData shown = EditForm.of(stored, gates(40, 50));
        assertEquals(50, shown.getBasePercentage(), TOLERANCE);
        assertEquals(20, shareOf(shown, EntityTypes.BEE));
        assertEquals(5, shareOf(shown, EntityTypes.GLOW_SQUID));
        assertEquals(25, shareOf(shown, EntityTypes.TROPICAL_FISH));

        DinoData oneLarge = baseOnly();
        oneLarge.setBasePercentage(0);
        oneLarge.addEntity(new DinoData.EntityInfo(EntityTypes.TURTLE, null), 90);
        oneLarge.addEntity(new DinoData.EntityInfo(EntityTypes.WOLF, null), 10);
        DinoData capped = EditForm.of(oneLarge, gates(40, 50));
        assertEquals(40, shareOf(capped, EntityTypes.TURTLE));
        assertEquals(5, shareOf(capped, EntityTypes.WOLF));
        assertEquals(55, capped.getBasePercentage(), TOLERANCE);

        DinoData aboveTheFloor = baseOnly();
        aboveTheFloor.setBasePercentage(55);
        aboveTheFloor.addEntity(new DinoData.EntityInfo(EntityTypes.TURTLE, null), 45);
        DinoData onlyCapped = EditForm.of(aboveTheFloor, gates(40, 50));
        assertEquals(40, shareOf(onlyCapped, EntityTypes.TURTLE));
        assertEquals(60, onlyCapped.getBasePercentage(), TOLERANCE);
    }

    // The forms of a genome.

    @Test
    void aGenomeOfTheLegacyFormBecomesTheNewForm() {
        DinoData legacy = new DinoData();
        legacy.setBaseDino(base);
        legacy.addEntity(new DinoData.EntityInfo(base, null), 70);
        legacy.addEntity(new DinoData.EntityInfo(EntityTypes.TURTLE, null), 30);

        DinoData candidate = EditForm.of(legacy, GATES);

        assertEquals(70, candidate.getBasePercentage(), TOLERANCE);
        assertEquals(
                Map.of(new DinoData.EntityInfo(EntityTypes.TURTLE, null), 30.0),
                candidate.getEntityPercentages());
        assertEquals(EditVerdict.OK, model(candidate, drive(100)).verdict());
        assertEquals(2, legacy.getEntityPercentages().size(), "the server's genome changed");

        DinoData rig = new DinoData();
        rig.setBaseDino(base);
        rig.addEntity(new DinoData.EntityInfo(base, null), 100);
        DinoData rigCandidate = EditForm.of(rig, GATES);
        assertEquals(100, rigCandidate.getBasePercentage(), TOLERANCE);
        assertTrue(rigCandidate.getEntityPercentages().isEmpty());
    }

    @Test
    void aNewFormGenomeStaysAsItIs() {
        DinoData genome = withShare(baseOnly(), EntityTypes.TURTLE, 20);

        assertEquals(genome, EditForm.of(genome, GATES));
    }

    /**
     * The legacy page's gene button wrote 0 for each bar that the player clicked, the colour and
     * gender bars too, and the check refuses a value of a gene that is not a number gene. The new
     * form keeps only the edits of number genes, so the genome can be edited again (F2).
     */
    @Test
    void theNewFormKeepsOnlyTheEditsOfNumberGenes() {
        DinoData legacy = baseOnly();
        legacy.setGeneValue(Genes.byName("color"), 0);
        legacy.setGeneValue(speed, 0);
        legacy.setGeneValue(immunity, 5);
        assertEquals(EditVerdict.GENE_NOT_EDITABLE, model(legacy, drive(100)).verdict());

        DinoData candidate = EditForm.of(legacy, GATES);

        assertEquals(Map.of(immunity, 5.0), candidate.getAdvancedGenes());
        assertEquals(GenderChoice.RANDOM, candidate.genderChoice());
        assertEquals(EditVerdict.OK, model(candidate, drive(100)).verdict());
        assertEquals(3, legacy.getAdvancedGenes().size(), "the server's genome changed");
    }

    /**
     * The old gender gene becomes the gender pick of a genome with none, with the meaning that the
     * hatch reads today (decision 10): 2.0 is Male, any other value Female, a 0 that a click wrote
     * too. The pick is not sure, and a pick of the genome stays (F2).
     */
    @Test
    void theOldGenderGeneBecomesTheGenderPick() {
        Genes.Gene gender = Genes.byName("gender");
        DinoData male = baseOnly();
        male.setGeneValue(gender, 2.0);
        DinoData clicked = baseOnly();
        clicked.setGeneValue(gender, 0);
        DinoData picked = baseOnly().withGenderChoice(GenderChoice.FEMALE, false);
        picked.setGeneValue(gender, 2.0);

        DinoData maleForm = EditForm.of(male, GATES);

        assertEquals(GenderChoice.MALE, maleForm.genderChoice());
        assertFalse(maleForm.genderSure());
        assertTrue(maleForm.getAdvancedGenes().isEmpty());
        assertEquals(GenderChoice.FEMALE, EditForm.of(clicked, GATES).genderChoice());
        assertEquals(GenderChoice.FEMALE, EditForm.of(picked, GATES).genderChoice());
        assertTrue(EditForm.of(picked, GATES).getAdvancedGenes().isEmpty());
    }

    /**
     * Another base dinosaur starts a clean genome: base 100 %, no donor, edit, colour, gender pick
     * or look pick (D840). The same base changes nothing (F3).
     */
    @Test
    void anotherBaseStartsACleanGenome() {
        DinoData edited =
                withShare(baseOnly(), EntityTypes.TURTLE, 10)
                        .withGenderChoice(GenderChoice.MALE, false)
                        .withLayerColours(Map.of(BASE_LAYER, LayerColour.of(TURTLE_RGB)))
                        .withLookChoices(
                                new LookChoices(
                                        Phenotype.NONE,
                                        Optional.empty(),
                                        Optional.empty(),
                                        List.of("glow")));
        edited.setGeneValue(immunity, 5);
        DinoData clean = new DinoData();
        clean.setBaseDino(EntityTypes.DONKEY);
        clean.setBasePercentage(100);

        assertEquals(clean, EditModel.withBase(edited, EntityTypes.DONKEY));
        assertSame(edited, EditModel.withBase(edited, base));
    }

    // Sending.

    /** A drive put in while the screen is open has no id until the server names it (F1). */
    @Test
    void aCandidateOnADriveWithNoIdIsSendable() {
        DriveData unnamed =
                DriveData.EMPTY.withSample(dna(base, 1.0)).withSample(dna(EntityTypes.TURTLE, 1.0));
        DinoData server = baseOnly();

        EditModel model = model(withShare(server, EntityTypes.TURTLE, 10), unnamed);

        assertEquals(EditVerdict.OK, model.verdict());
        assertTrue(model.isSendable(server));
    }

    /**
     * With the colour gene locked, a donor let go at 0 % takes its applied swatch colour along, so
     * the release passes the check (F4).
     */
    @Test
    void aDonorLetGoAtZeroTakesItsSwatchColourAlong() {
        DinoData applied =
                withShare(baseOnly(), EntityTypes.TURTLE, 10)
                        .withLayerColours(Map.of(BASE_LAYER, LayerColour.of(TURTLE_RGB)));
        assertEquals(EditVerdict.OK, model(applied, drive(100)).verdict());
        DinoData atZero = withShare(applied, EntityTypes.TURTLE, 0);

        DinoData released = model(atZero, drive(100)).withoutEmptyDonors();

        assertTrue(released.getEntityPercentages().isEmpty());
        assertTrue(released.layerColours().isEmpty());
        assertEquals(100, released.getBasePercentage(), TOLERANCE);
        assertTrue(model(released, drive(100)).isSendable(applied));
    }

    @Test
    void aCandidateThatTheServerWouldRefuseIsNotSent() {
        DinoData server = baseOnly();
        DinoData candidate = withShare(server, EntityTypes.TURTLE, 10);

        EditModel belowClone = model(candidate, drive(40));
        assertEquals(EditVerdict.BASE_BELOW_CLONE_THRESHOLD, belowClone.verdict());
        assertFalse(belowClone.isSendable(server), "a refused candidate is sent");

        DinoData notOnDrive = withShare(server, EntityTypes.CAT, 10);
        assertEquals(EditVerdict.DONOR_NOT_ON_DRIVE, model(notOnDrive, drive(100)).verdict());
        assertFalse(model(notOnDrive, drive(100)).isSendable(server));

        assertTrue(model(candidate, drive(100)).isSendable(server));
        assertFalse(
                model(server, drive(100)).isSendable(server),
                "a candidate equal to the server's genome is sent");
    }

    @Test
    void aDonorAtSixtyNinePercentCanKeepTheStoredGenderButCannotChangeIt() {
        DriveData drive = drive(69);
        DinoData server = baseOnly().withGenderChoice(GenderChoice.MALE, false);
        var donor = new DinoData.EntityInfo(EntityTypes.TURTLE, null);
        DinoData pick = EditModel.withDonor(server, null, donor, GATES);
        EditModel kept = model(pick, drive);
        EditModel changed = model(pick.withGenderChoice(GenderChoice.FEMALE, false), drive);
        Component turtle = Component.literal("Turtle");

        assertTrue(kept.isSendable(server));
        assertFalse(changed.isSendable(server));
        assertEquals(
                Component.translatable(AnimalPicker.ADDED_KEY, turtle),
                AnimalPicker.donorAddedMessage(kept, server, turtle));
        assertNull(AnimalPicker.donorAddedMessage(changed, server, turtle));
    }

    /** The Edit tab and the egg's tooltip show one number of an edited gene, and one hatch risk. */
    @Test
    void theModelAndTheEggReadOneValue() {
        DinoData candidate = withShare(baseOnly(), EntityTypes.WOLF, 50);
        candidate.setGeneValue(speed, 20);

        EditModel model = model(candidate, drive(100));

        // The wolf's 25 % at the most share, and the edit.
        assertEquals(45, model.geneValues().percent(speed), TOLERANCE);
        // Trade-off strength 20 + 60 (s = 1) + 5 (one edit) = 85 % of the gain; health pays none.
        assertEquals(-38.25, model.geneValues().percent(Genes.byName("energy")), TOLERANCE);
        assertEquals(0, model.geneValues().percent(Genes.byName("health")), TOLERANCE);
        DinoData.EggValues egg = candidate.eggValues();
        assertEquals(model.geneValues().percent(speed), egg.effects().get("speed"), TOLERANCE);
        assertEquals(model.risk().failureChance(), egg.failureChance(), TOLERANCE);
    }

    // The Advanced view's gene bars and the edit slots.

    @Test
    void aGeneBarOpensOnlyWithTheEditThresholdAndTheGeneIsolated() {
        assertFalse(model(baseOnly(), drive(69)).isGeneOpen(immunity), "open below 70 %");
        assertTrue(model(baseOnly(), drive(70)).isGeneOpen(immunity));
        // No drive has all of the wolf and the pig, which give speed.
        assertFalse(model(baseOnly(), drive(100)).isGeneOpen(speed));
    }

    /**
     * The colour bar opens where the server takes colours of the player's own ({@link
     * EditRules#canColourFreely}): every fish colour on the drive, from the edit threshold (F5).
     */
    @Test
    void theColourBarOpensOnlyFromTheEditThreshold() {
        Genes.Gene colour = Genes.byName("color");

        assertFalse(model(baseOnly(), colouredDrive(69)).isGeneOpen(colour));
        assertTrue(model(baseOnly(), colouredDrive(70)).isGeneOpen(colour));
        assertFalse(model(baseOnly(), drive(100)).isGeneOpen(colour), "open with no fish colour");
    }

    /**
     * The Edit tab shows the sure flag that the genome is stored with ({@link
     * EditRules#storedSure}): a sure Male beside two edits at 80 % on a drive with two slots is not
     * sure any more, so the tab shows two slots used and the risk of synthesis; beside one edit the
     * Male stays sure (F8).
     */
    @Test
    void theEditTabShowsTheSureFlagAndRiskThatTheGenomeIsStoredWith() {
        DriveData drive = colouredDrive(80);
        DinoData oneEdit = baseOnly().withGenderChoice(GenderChoice.MALE, true);
        oneEdit.setGeneValue(immunity, 5);
        DinoData twoEdits =
                oneEdit.withLayerColours(Map.of(BASE_LAYER, LayerColour.of(TURTLE_RGB)));

        EditModel full = model(twoEdits, drive);

        assertFalse(full.isGenderSure());
        assertEquals(2, full.editsUsed());
        DinoData synthesized = EditRules.withoutLostSure(twoEdits, drive, GATES);
        assertFalse(synthesized.genderSure());
        assertEquals(GenomeRisk.evaluate(synthesized, RiskCoefficients.DEFAULTS), full.risk());
        assertTrue(model(oneEdit, drive).isGenderSure());
        assertEquals(2, model(oneEdit, drive).editsUsed());
    }

    /**
     * With no drive in the slot the server leaves the genome alone and synthesis prints its sure
     * Male, so the Edit tab shows it sure with its edit (F1.4d A14).
     */
    @Test
    void withNoDriveTheEditTabShowsTheSurePickThatSynthesisPrints() {
        DinoData male = baseOnly().withGenderChoice(GenderChoice.MALE, true);

        EditModel shown = model(male, DriveData.EMPTY);

        assertTrue(shown.isGenderSure());
        assertEquals(1, shown.editsUsed());
        assertEquals(GenomeRisk.evaluate(male, RiskCoefficients.DEFAULTS), shown.risk());
    }

    /**
     * A mixed look's layer picks need a Male or Female (D811). When a drive with fewer slots takes
     * the sure mark off the Male, the Male itself stays, so its layer picks stay legal and the
     * server's check passes the genome (F8, D906).
     */
    @Test
    void aSurePickThatLosesItsSlotKeepsTheGenderOfItsLayerPicks() {
        LayerPicks stripes = new LayerPicks(Map.of(), List.of(VariantLayer.ownSet("stripes")));
        Phenotype mixed = new Phenotype(Optional.empty(), Optional.empty(), Optional.of(stripes));
        LookChoices look = new LookChoices(mixed, Optional.empty(), Optional.empty(), List.of());
        DinoData genome =
                baseOnly()
                        .withGenderChoice(GenderChoice.MALE, true)
                        .withLayerColours(Map.of(BASE_LAYER, LayerColour.of(TURTLE_RGB)))
                        .withLookChoices(look);
        genome.setGeneValue(immunity, 5);
        DriveData drive = colouredDrive(100).withHatch(base).withHatch(base, "sorna");
        EditModel model = model(genome, drive, STRIPED);

        assertFalse(model.isGenderSure());
        assertEquals(EditVerdict.OK, model.verdictAgainst(genome));
    }

    @Test
    void aNewDriveHasTwoEditSlotsAndAnUneditedGenomeUsesNone() {
        EditModel model = model(baseOnly(), drive(100));

        assertEquals(2, model.editSlots());
        assertEquals(0, model.editsUsed());
        assertEquals(2, model.editSlotsFree());
    }

    // The gender bar and the 80 % crossing.

    @Test
    void theGenderBarOpensAtTheEditThreshold() {
        Genes.Gene gender = Genes.byName("gender");

        assertFalse(model(baseOnly(), drive(69)).isGeneOpen(gender), "open below 70 %");
        assertTrue(model(baseOnly(), drive(70)).isGeneOpen(gender), "closed at 70 %");
    }

    @Test
    void aSureMaleUsesAnEditSlotFromEightyPercentAndAnUnsureOneNever() {
        DinoData unsure = baseOnly().withGenderChoice(GenderChoice.MALE, false);
        EditModel notClicked = model(unsure, drive(100));
        assertFalse(notClicked.isGenderSure(), "sure with no click");
        assertEquals(0, notClicked.editsUsed());

        DinoData male = baseOnly().withGenderChoice(GenderChoice.MALE, true);
        EditModel below = model(male, drive(79));
        assertFalse(below.isGenderSure(), "sure at 79 %");
        assertEquals(0, below.editsUsed());
        assertEquals(2, below.editSlotsFree());
        assertEquals(model(baseOnly(), drive(79)).risk(), below.risk(), "an unsure pick adds risk");

        EditModel at = model(male, drive(80));
        assertTrue(at.isGenderSure(), "not sure at 80 %");
        assertEquals(1, at.editsUsed());
        assertEquals(1, at.editSlotsFree());
        assertTrue(
                at.risk().failureChance() > model(baseOnly(), drive(80)).risk().failureChance(),
                "the risk and the effects do not count the sure pick's edit");
        assertEquals(EditVerdict.OK, at.verdict());
    }

    @Test
    void theCheckReadsTheSureFlagAsTheCandidateHoldsIt() {
        DinoData claimsSure = baseOnly().withGenderChoice(GenderChoice.MALE, true);

        EditModel model = model(claimsSure, drive(79));

        assertEquals(EditVerdict.GENDER_SURE_BELOW_THRESHOLD, model.verdict());
        assertFalse(model.isGenderSure());
        assertEquals(0, model.editsUsed());
    }

    // The look bars.

    @Test
    void thePhenotypeBarOpensAtOneHundredPercent() {
        assertFalse(model(baseOnly(), drive(99)).isLookOpen(LookChoice.PHENOTYPE));
        assertTrue(model(baseOnly(), drive(100)).isLookOpen(LookChoice.PHENOTYPE));
    }

    @Test
    void theHornBarsOpenAtSeventyFivePercentForASpeciesWithHornListsOnly() {
        assertFalse(model(baseOnly(), drive(74), HORNED).isLookOpen(LookChoice.HORN_SET));
        assertTrue(model(baseOnly(), drive(75), HORNED).isLookOpen(LookChoice.HORN_SET));
        assertTrue(model(baseOnly(), drive(75), HORNED).isLookOpen(LookChoice.HORN_COLOUR));
        assertFalse(model(baseOnly(), drive(100)).isLookOpen(LookChoice.HORN_SET));
    }

    @Test
    void theSpecialGeneBarOpensWithTheFirstSpecialSlot() {
        assertFalse(model(baseOnly(), drive(49)).isLookOpen(LookChoice.SPECIAL_GENE));
        assertTrue(model(baseOnly(), drive(50)).isLookOpen(LookChoice.SPECIAL_GENE));
    }

    // The colours of a donor's variant (F1.4d A9b).

    /** The row, the mix part, the effect bar and the swatches all take the variant's coat. */
    @Test
    void aDonorOfAVariantShowsThatVariantsColours() {
        publishWolfCoats();
        EditModel black = wolfModel("minecraft:black");
        EditModel pale = wolfModel("minecraft:pale");
        // The first colour, the second one or the first 25 % darker, and the first 45 % darker.
        ColourSwatch blackColours = new ColourSwatch(0xFF39363C, 0xFF2A282D, 0xFF1F1D21);
        ColourSwatch paleColours = new ColourSwatch(0xFFD3CFCF, 0xFFB0AAA7, 0xFF747171);

        assertEquals(
                new EditModel.MixRow(EntityTypes.WOLF, "minecraft:black", 20, blackColours, false),
                black.mixRows().get(1));
        assertEquals(new MixBar.Part(blackColours, 20), black.mixParts().get(1));
        assertEquals(paleColours, pale.mixRows().get(1).colours());
        assertEquals(
                paleColours,
                EffectPanel.rowsOf(pale, type -> false).getFirst().parts().getFirst().colours());
        assertEquals(
                Map.of(EntityTypes.WOLF, List.of(0x39363C, 0x2A282D)),
                EffectPanel.swatchesOf(black));
        assertEquals(
                Map.of(EntityTypes.WOLF, List.of(0xD3CFCF, 0xB0AAA7)),
                EffectPanel.swatchesOf(pale));
    }

    /**
     * A chip names an animal with no chosen variant: its card's set, else the set of its gene data,
     * else the dim colour.
     */
    @Test
    void aChipWithNoVariantShowsTheAnimalsOwnColours() {
        publishWolfCoats();
        GeneData wolf = GeneTable.current().of(EntityTypes.WOLF);
        ColourSwatch cardColours = new ColourSwatch(0xFFEDEDED, 0xFFB8B0A4, 0xFF7E6E5A);
        EditModel.Sources sources = wolfModel("minecraft:black").sources();

        assertEquals(
                cardColours,
                sources.colours().apply(new DinoData.EntityInfo(EntityTypes.WOLF, null)));
        assertEquals(cardColours, wolfModel("minecraft:ghost").mixRows().get(1).colours());
        // With no card: the base coat's one colour, 25 % darker and 45 % darker.
        assertEquals(
                new ColourSwatch(0xFFB2B2B2, 0xFF858585, 0xFF616161),
                ColourRules.donorColours(null, wolf, null, DIM));
        GeneData colourless = new GeneData(Map.of(speed, 25.0), Map.of());
        assertEquals(
                new ColourSwatch(DIM, DIM, DIM),
                ColourRules.donorColours(null, colourless, null, DIM));
    }

    // The animal of the preview.

    /**
     * The preview has the skin set that the clone gets and the layers that the player picked. Below
     * 100 % DNA the set is the one of the fossils, here the base set; at 100 % it is the pick.
     */
    @Test
    void thePreviewKeepsThePickedLayers() {
        LayerPicks layers =
                new LayerPicks(
                        Map.of("base", "sorna"), List.of(new VariantLayer("sorna", "stripes")));
        Phenotype mixed =
                new Phenotype(Optional.of("sorna"), Optional.empty(), Optional.of(layers));
        DinoData candidate = ChoiceList.phenotype(baseOnly(), mixed);
        for (double percent : List.of(90.0, 100.0)) {
            EditModel.Sources sources = model(candidate, drive(percent), STRIPED).sources();
            Phenotype shown =
                    PreviewSubject.shownGenome(candidate, sources).lookChoices().phenotype();
            assertEquals(percent < 100 ? "" : "sorna", shown.modelVariant(), "the skin set");
            assertEquals(Optional.of(layers), shown.layers(), "the layers at " + percent);
        }
    }

    /** The animal of the card shows the other sex and keeps the rest of what its hatch rolled. */
    @Test
    void theOtherSexKeepsTheRolledLook() {
        DinoData male = baseOnly().withVariation(rolledLook("male"));
        DinoData shown = PreviewSubject.withShownGender(male, Gender.FEMALE);
        assertEquals(rolledLook("female"), shown.variation());
    }

    private static CloneVariation rolledLook(String gender) {
        String saved =
                """
                {"gender": "%s", "riskBehaviour": "loner", "yellowTips": true,
                 "horns": {"set": "horn2", "colour": "grey"}, "coloursEdited": true,
                 "pigmentLook": {"main": {"strength": 0.8}}}\
                """;
        JsonObject json = JsonParser.parseString(saved.formatted(gender)).getAsJsonObject();
        return CloneVariation.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
    }

    // Fixtures.

    private static EditModel model(DinoData candidate, DriveData drive) {
        return model(candidate, drive, DINOSAUR);
    }

    private static EditModel model(DinoData candidate, DriveData drive, BaseSpecies species) {
        return EditModel.of(
                candidate,
                new EditModel.Sources(
                        drive,
                        GeneTable.current(),
                        GATES,
                        RiskCoefficients.DEFAULTS,
                        species,
                        donor ->
                                donor.type() == EntityTypes.TURTLE
                                        ? TURTLE_COLOURS
                                        : OTHER_COLOURS));
    }

    /** Puts a wolf with a base, a black and a pale coat in the gene table. */
    private static void publishWolfCoats() {
        Map<String, List<Integer>> coats =
                Map.of(
                        "base", List.of(0xB2B2B2),
                        "black", List.of(0x39363C),
                        "pale", List.of(0xD3CFCF, 0xB0AAA7));
        GeneTable.publishLoaded(Map.of(EntityTypes.WOLF, new GeneData(Map.of(speed, 25.0), coats)));
    }

    /** A model with the colours that the page gives, and a wolf of the variant as its donor. */
    private static EditModel wolfModel(@Nullable String variant) {
        DinoData.EntityInfo wolf = new DinoData.EntityInfo(EntityTypes.WOLF, variant);
        return EditModel.of(
                EditModel.withDonorShare(baseOnly(), wolf, 20, GATES),
                new EditModel.Sources(
                        drive(100),
                        GeneTable.current(),
                        GATES,
                        RiskCoefficients.DEFAULTS,
                        DINOSAUR,
                        EditModelTest::pageColours));
    }

    private static ColourSwatch pageColours(DinoData.EntityInfo donor) {
        AnimalCard card = new AnimalCard(AnimalCard.Diet.CARNIVORE, Optional.of(WOLF_CARD));
        return ColourRules.donorColours(
                donor.variant(), GeneTable.current().of(donor.type()), card, DIM);
    }

    /** The default editing values with these two shares of the mix. */
    private static EditGates gates(int donorMaxShare, int baseMinShare) {
        return new EditGates(
                GATES.cloneThreshold(),
                GATES.editThreshold(),
                GATES.genderSureThreshold(),
                GATES.genderRandomChance(),
                GATES.donorSlotThresholds(),
                donorMaxShare,
                GATES.attackDefenseThreshold(),
                GATES.clonesPerEditSlot(),
                GATES.startingEditSlots(),
                GATES.specialSlotThresholds(),
                GATES.variationPercent(),
                GATES.sliderRangeAtEditThreshold(),
                GATES.sliderRangeAtFull(),
                GATES.previewCensorBelow(),
                GATES.hornListThreshold(),
                GATES.randomGeneRange(),
                GATES.rabbitAlbinoChance(),
                baseMinShare);
    }

    private static int mostShareOf(DinoData candidate, EntityType<?> donor, EditGates gates) {
        return EditModel.mostDonorShare(candidate, new DinoData.EntityInfo(donor, null), gates);
    }

    private static DinoData withShare(DinoData candidate, EntityType<?> donor, int share) {
        return EditModel.withDonorShare(
                candidate, new DinoData.EntityInfo(donor, null), share, GATES);
    }

    private static int shareOf(DinoData candidate, EntityType<?> donor) {
        return (int) candidate.getEntityPercentage(new DinoData.EntityInfo(donor, null));
    }

    /** A genome of the base species at 100 % with no donor: the new form. */
    private static DinoData baseOnly() {
        DinoData genome = new DinoData();
        genome.setBaseDino(base);
        genome.setBasePercentage(100);
        return genome;
    }

    private static SpeciesLayers.Layer stripes() {
        return new SpeciesLayers.Layer(
                "stripes", SpeciesLayers.Kind.PATTERN, 2, null, false, null, List.of());
    }

    private static SkinSet set(String id) {
        return new SkinSet(id, id, List.of(), Optional.empty(), new SkinNumbers(2, 1, 2, 8, 16), 1);
    }

    /** A drive with an id, {@code basePercent} of the base, and all of the turtle and wolf. */
    private static DriveData drive(double basePercent) {
        return withSamples(DriveData.EMPTY, basePercent);
    }

    /** A drive as {@link #drive} gives, with every fish colour: the colour gene is isolated. */
    private static DriveData colouredDrive(double basePercent) {
        JsonArray colours = new JsonArray();
        for (DyeColor colour : EditRules.colourNeeds()) {
            colours.add(colour.getSerializedName());
        }
        JsonObject saved = new JsonObject();
        saved.add("fish_colours", colours);
        DriveData coloured = DriveData.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
        return withSamples(coloured, basePercent);
    }

    private static DriveData withSamples(DriveData start, double basePercent) {
        return start.withSample(dna(base, basePercent / 100))
                .withSample(dna(EntityTypes.TURTLE, 1.0))
                .withSample(dna(EntityTypes.WOLF, 1.0))
                .withSample(dna(EntityTypes.PIG, 0.5))
                .withId(DRIVE_ID);
    }

    private static DNAData dna(EntityType<?> type, double fraction) {
        DNAData dna = new DNAData();
        dna.setEntityType(type);
        dna.setDnaPercentage(fraction);
        return dna;
    }
}
