package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The edits of a Sequencer belong to the drive that they were made on, as files belong to a disk:
 * another drive in the slot starts from a clean dinosaur, whatever its DNA, and the first drive has
 * its edits again when it is back ({@link EditRules#genomeToPrint}, {@link EditRules#check}). Both
 * drives of these tests allow every edit, so only the drive's id can take one away. The horse
 * stands in for a dinosaur with a second skin set, of the forest.
 */
class EditsOfADriveTest {
    private static final UUID FIRST = new UUID(0L, 1L);
    private static final UUID SECOND = new UUID(0L, 2L);
    private static final VariantLayer BODY = VariantLayer.ownSet("base");
    private static final LayerColour RED = LayerColour.of(0xAA2211);

    private static EntityType<?> base;
    private static Genes.Gene speed;
    private static Genes.Gene aggression;

    private Map<EntityType<?>, GeneData> loadedBefore = Map.of();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        base = EntityTypes.HORSE;
        speed = Genes.byName("speed");
        aggression = Genes.byName("aggression");
    }

    /** The fox gives both genes, so a drive with all of it has them isolated. */
    @BeforeEach
    void publishTheTestTable() {
        this.loadedBefore = GeneTable.loaded().animals();
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.FOX,
                        new GeneData(Map.of(speed, 20.0, aggression, 20.0), Map.of())));
    }

    @AfterEach
    void putTheLoadedAnimalsBack() {
        GeneTable.publishLoaded(this.loadedBefore);
    }

    /** No look, named variant, gene edit, gender pick or colour comes along; the biome decides. */
    @Test
    void aSecondDriveOfTheSameSpeciesAtFullDnaGetsACleanGenome() {
        DriveData second = drive(BiomeGroup.FOREST).withId(SECOND);
        DinoData edited = editedOn(FIRST);
        assertEquals(EditVerdict.OK, EditRules.check(edited, context(second)), "the edits");

        DinoData printed = EditRules.genomeToPrint(edited, context(second));

        assertEquals(ofSet("sorna"), printed);
        assertEquals(
                clean(),
                EditRules.genomeToPrint(edited, context(drive(BiomeGroup.PLAINS).withId(SECOND)))
                        .withLookChoices(LookChoices.NONE),
                "a drive of another biome");
        assertEquals(Phenotype.NONE, NamedVariants.pickedLook(edited, context(second)));
    }

    /** Neither a Begin nor a look at the other drive changes the stored edits. */
    @Test
    void theFirstDrivePutBackHasItsEditsAgain() {
        DinoData edited = editedOn(FIRST);
        DinoData before = edited.copy();
        EditContext first = context(drive(BiomeGroup.FOREST).withId(FIRST));
        EditContext second = context(drive(BiomeGroup.FOREST).withId(SECOND));

        SequencerEditState.runStart(edited, base, hidden(), second, RegistryAccess.EMPTY);

        assertEquals(before, edited, "the stored edits");
        assertSame(edited, EditRules.genomeToPrint(edited, first));
        var start =
                SequencerEditState.runStart(edited, base, hidden(), first, RegistryAccess.EMPTY);
        assertEquals(edited.withPigmentPull(new PigmentPull(0, 1, 0, 0, 0)), start.genome());
        assertEquals(hidden(), start.hidden());
    }

    /** Edits of an old save name no drive: they count on any drive that allows them. */
    @Test
    void editsWithNoSourceDriveCountOnEachDriveThatAllowsThem() {
        DinoData old = edits();
        DriveData weak = DriveData.EMPTY.withSample(dna(base, 0.9, BiomeGroup.FOREST));

        assertEquals(Optional.empty(), old.sourceDrive());
        for (UUID id : List.of(FIRST, SECOND)) {
            EditContext full = context(drive(BiomeGroup.FOREST).withId(id));
            assertSame(old, EditRules.genomeToPrint(old, full));
        }
        assertSame(old, EditRules.genomeToPrint(old, context(drive(BiomeGroup.FOREST))), "no id");
        assertEquals(
                ofSet("sorna"),
                EditRules.genomeToPrint(old, context(weak.withId(FIRST))),
                "a drive that refuses them");
    }

    /** The server names a drive before it stores an edit, so a drive with no id has none. */
    @Test
    void aDriveWithNoIdHasNoneOfTheEditsOfANamedDrive() {
        DriveData unnamed = drive(BiomeGroup.FOREST);

        assertFalse(unnamed.hasId());
        assertEquals(ofSet("sorna"), EditRules.genomeToPrint(editedOn(FIRST), context(unnamed)));
    }

    /**
     * A freshly crafted drive has the data that an empty slot has. In the slot it is another drive
     * than the one of the edits, so it takes no sure pick from them; edits that name no drive count
     * on it as on any other.
     */
    @Test
    void aNewDriveWithNoDataIsAnotherDrive() {
        DinoData edited = editedOn(FIRST);

        assertTrue(EditRules.isOfAnotherDrive(edited, DriveData.EMPTY));
        assertEquals(clean(), EditRules.ownEdits(edited, DriveData.EMPTY, base));
        assertFalse(EditRules.isOfAnotherDrive(edits(), DriveData.EMPTY), "edits of no drive");
    }

    /** With no drive in the slot the Edit tab keeps the last genome in view. */
    @Test
    void anEmptySlotLeavesTheEditsInView() {
        DinoData edited = editedOn(FIRST);

        assertEquals(
                edited.getAdvancedGenes(),
                EditRules.genomeToPrint(edited, context(DriveData.EMPTY)).getAdvancedGenes());
        assertEquals(edited, EditRules.ownEdits(edited, DriveData.EMPTY));
    }

    /** The run of a Begin with the other drive hides no colour of the first one's edits. */
    @Test
    void aBeginWithAnotherDriveHidesNothingAndNamesThatDrive() {
        EditContext second = context(drive(BiomeGroup.FOREST).withId(SECOND));

        var start =
                SequencerEditState.runStart(
                        editedOn(FIRST), base, hidden(), second, RegistryAccess.EMPTY);

        assertEquals(
                ofSet("sorna")
                        .withSourceDrive(SECOND)
                        .withPigmentPull(new PigmentPull(0, 1, 0, 0, 0)),
                start.genome());
        assertSame(HiddenColours.NONE, start.hidden());
    }

    /**
     * A drive with no DNA of the base prints its own dinosaur. The egg names that drive, so its
     * hatch counts there, and nothing of the first drive's edits changes.
     */
    @Test
    void aBeginWithADriveWithoutTheBasePrintsItsOwnDinosaur() {
        EntityType<?> donkey = EntityTypes.DONKEY;
        DinoData edited = editedOn(FIRST);
        DinoData before = edited.copy();
        DriveData own =
                DriveData.EMPTY.withSample(dna(donkey, 1.0, BiomeGroup.PLAINS)).withId(SECOND);

        var start =
                SequencerEditState.runStart(
                        edited, donkey, hidden(), context(own), RegistryAccess.EMPTY);

        assertEquals(
                DefaultBase.cleanGenome(donkey).withSourceDrive(SECOND),
                start.genome().withLookChoices(LookChoices.NONE));
        assertSame(HiddenColours.NONE, start.hidden());
        assertEquals(before, edited, "the stored edits");
    }

    /**
     * The first edit on the other drive is stored alone. The sure Male of the first drive makes no
     * pick sure there, its named variant is a new pick with the values of the species file, and its
     * colour becomes no hidden colour.
     */
    @Test
    void theFirstEditOnAnotherDriveTakesNothingOfTheOldEdits() {
        EditContext second = context(drive(BiomeGroup.FOREST).withId(SECOND));
        DinoData edited = editedOn(FIRST);
        DinoData male = clean().withGenderChoice(GenderChoice.MALE, false);

        assertEquals(EditVerdict.OK, EditRules.check(male, second, edited));
        DinoData stored = EditRules.storedGenome(male, second, edited);

        assertEquals(male.withSourceDrive(SECOND), stored);
        assertTrue(
                EditRules.storedGenome(male, context(drive(null).withId(FIRST)), edited)
                        .genderSure(),
                "the first drive forgot its click");
        assertSame(HiddenColours.NONE, hidden().afterEdit(edited, stored));
        assertSame(HiddenColours.NONE, HiddenColours.NONE.afterEdit(edited, stored));

        // An older species file gave alpha a gene that the second drive has not isolated.
        Map<Genes.Gene, Double> oldGenes = Map.of(Genes.byName("social"), 12.0);
        DinoData oldPick = withLook(edits(), pick(oldGenes)).withSourceDrive(FIRST);
        DinoData wish = withLook(clean(), pick(Map.of(aggression, 1.0)));
        assertEquals(
                pick(Map.of(aggression, 20.0)),
                EditRules.storedGenome(wish, second, oldPick).lookChoices().phenotype(),
                "a new pick took the genes of the first drive's pick");
        assertSame(
                wish,
                NamedVariants.withoutLostPick(wish, oldPick, second),
                "the pick of the first drive was tested");
    }

    /** Below the edit threshold only a stored gender stays: the first drive's Male is not one. */
    @Test
    void aGenderPickOfAnotherDriveOpensNoneBelowTheEditThreshold() {
        DriveData sixty = DriveData.EMPTY.withSample(dna(base, 0.6, null));
        DinoData male = clean().withGenderChoice(GenderChoice.MALE, false);
        DinoData stored = male.withSourceDrive(FIRST);

        assertEquals(EditVerdict.OK, EditRules.check(male, context(sixty.withId(FIRST)), stored));
        assertEquals(
                EditVerdict.EDIT_BELOW_THRESHOLD,
                EditRules.check(male, context(sixty.withId(SECOND)), stored));
    }

    /** Edits of every kind that the full drive allows, as the server stores them for a drive. */
    private static DinoData editedOn(UUID drive) {
        DinoData edited = edits().withSourceDrive(drive);
        EditContext own = context(drive(BiomeGroup.FOREST).withId(drive));
        assertSame(edited, EditRules.genomeToPrint(edited, own), "the drive refuses its edits");
        return edited;
    }

    private static DinoData edits() {
        DinoData genome =
                withLook(clean(), pick(Map.of(aggression, 20.0)))
                        .withGenderChoice(GenderChoice.MALE, true)
                        .withLayerColours(Map.of(BODY, RED));
        genome.setGeneValue(speed, 5);
        return genome;
    }

    private static HiddenColours hidden() {
        return new HiddenColours(Map.of(BODY, 0x445566));
    }

    /** A pick of the named variant alpha of the base set, with these genes. */
    private static Phenotype pick(Map<Genes.Gene, Double> genes) {
        return new Phenotype(
                Optional.of(VariantLayer.OWN_SET), Optional.of("alpha"), Optional.empty(), genes);
    }

    private static DinoData clean() {
        return DefaultBase.cleanGenome(base);
    }

    /** A clean genome of a skin set, as Begin prints it for a biome. */
    private static DinoData ofSet(String set) {
        return withLook(
                clean(), new Phenotype(Optional.of(set), Optional.empty(), Optional.empty()));
    }

    private static DinoData withLook(DinoData genome, Phenotype look) {
        return genome.withLookChoices(
                new LookChoices(look, Optional.empty(), Optional.empty(), List.of()));
    }

    private static EditContext context(DriveData drive) {
        BaseSpecies species =
                new BaseSpecies(
                        true,
                        false,
                        false,
                        List.of(VariantLayer.OWN_SET, "sorna"),
                        List.of(
                                new BaseSpecies.ColourLayer(BODY, null),
                                new BaseSpecies.ColourLayer(
                                        new VariantLayer("sorna", "base"), null)),
                        BaseSpecies.LookLists.NONE,
                        List.of(),
                        Map.of(),
                        List.of(
                                new NamedVariant(
                                        "alpha", VariantLayer.OWN_SET, Map.of(aggression, 20.0))),
                        LookRowsTest.setsOf(new SpeciesData.Variant("sorna", "forest", "sorna")),
                        null);
        return new EditContext(drive, GeneTable.current(), EditGates.DEFAULTS, species);
    }

    /**
     * A drive with no id that allows every edit of these tests: all of the base from one biome
     * group, both genes and the colour gene, and enough clones for the edit slots.
     */
    private static DriveData drive(@Nullable BiomeGroup group) {
        DNAData fish = dna(EntityTypes.TROPICAL_FISH, 1.0, null);
        fish.setAllVariants(DriveData.GENE_COLOURS.stream().map(DyeColor::getName).toList());
        DriveData drive =
                DriveData.EMPTY
                        .withSample(dna(base, 1.0, group))
                        .withSample(dna(EntityTypes.FOX, 1.0, null))
                        .withSample(fish);
        for (int i = 0; i < 3 * EditGates.DEFAULTS.clonesPerEditSlot(); i++) {
            drive = drive.withHatch(base);
        }
        return drive;
    }

    private static DNAData dna(EntityType<?> type, double fraction, @Nullable BiomeGroup group) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setDnaPercentage(fraction);
        sample.setBiomeGroup(group);
        return sample;
    }
}
