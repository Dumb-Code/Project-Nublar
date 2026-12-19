package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneGroup;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link EditRules}: what a drive allows, from the default {@code editing} values. Each test that
 * reads a gene table puts back the loaded animals that were there before.
 */
class EditRulesTest {
    private static final EditGates GATES = EditGates.DEFAULTS;
    private static final VariantLayer BASE = VariantLayer.ownSet("base");
    private static final Genes.Gene IMMUNITY =
            new Genes.Gene("immunity", GeneGroup.BREEDING_SURVIVAL, GeneKind.NUMBER);
    private static final Genes.Gene COLOUR =
            new Genes.Gene("color", GeneGroup.LOOK, GeneKind.COLOUR);
    private static final Genes.Gene GENDER =
            new Genes.Gene("gender", GeneGroup.LOOK, GeneKind.GENDER);
    private static final String FOURTEEN_COLOURS =
            "\"white\", \"orange\", \"magenta\", \"light_blue\", \"yellow\", \"lime\", \"pink\","
                    + " \"gray\", \"light_gray\", \"cyan\", \"purple\", \"blue\", \"brown\","
                    + " \"green\"";

    private Map<EntityType<?>, GeneData> loadedBefore = Map.of();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void publishTheTestTable() {
        this.loadedBefore = GeneTable.loaded().animals();
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.PIG, new GeneData(Map.of(IMMUNITY, 0.2), Map.of()),
                        EntityTypes.TURTLE, new GeneData(Map.of(IMMUNITY, 0.5), Map.of())));
    }

    @AfterEach
    void putTheLoadedAnimalsBack() {
        GeneTable.publishLoaded(this.loadedBefore);
    }

    @Test
    void donorSlotsOpenAtFiftySeventyFiveAndOneHundred() {
        assertEquals(0, EditRules.donorSlots(49, GATES));
        assertEquals(1, EditRules.donorSlots(50, GATES));
        assertEquals(1, EditRules.donorSlots(74, GATES));
        assertEquals(2, EditRules.donorSlots(75, GATES));
        assertEquals(2, EditRules.donorSlots(99, GATES));
        assertEquals(3, EditRules.donorSlots(100, GATES));
    }

    /** The special slots read their own list: the donor list here opens nothing. */
    @Test
    void aSecondSpecialSlotOpensAtSeventyFiveAndAThirdAtOneHundred() {
        EditGates gates = withDonorSlotThresholds(List.of(100, 100, 100));

        assertEquals(0, EditRules.specialSlots(49, gates));
        assertEquals(1, EditRules.specialSlots(50, gates));
        assertEquals(1, EditRules.specialSlots(74, gates));
        assertEquals(2, EditRules.specialSlots(75, gates));
        assertEquals(2, EditRules.specialSlots(99, gates));
        assertEquals(3, EditRules.specialSlots(100, gates));
        assertEquals(0, EditRules.donorSlots(99, gates));
    }

    @Test
    void aNewDriveHasTwoEditSlots() {
        assertEquals(2, EditRules.editSlots(0, GATES));
    }

    @Test
    void threeHatchedClonesGiveOneMoreEditSlotThanTwo() {
        assertEquals(2, EditRules.editSlots(2, GATES));
        assertEquals(3, EditRules.editSlots(3, GATES));
        assertEquals(4, EditRules.editSlots(6, GATES));
        assertThrows(IllegalArgumentException.class, () -> EditRules.editSlots(-1, GATES));
    }

    /**
     * D577 on the drive: three hatched clones of a species open one more edit slot for it than two
     * do; clones of another species on the drive open none for it.
     */
    @Test
    void aDriveWithThreeHatchedClonesOfASpeciesHasOneMoreEditSlotForItThanADriveWithTwo() {
        DriveData two = twoCowsAndThreePigs();
        DriveData three = two.withHatch(EntityTypes.COW);

        int slotsAtTwo = EditRules.editSlots(two.cloneCount(EntityTypes.COW), GATES);
        int slotsAtThree = EditRules.editSlots(three.cloneCount(EntityTypes.COW), GATES);

        assertEquals(slotsAtTwo + 1, slotsAtThree);
        assertEquals(
                EditRules.editSlots(0, GATES),
                EditRules.editSlots(three.cloneCount(EntityTypes.SHEEP), GATES),
                "the pig and cow clones open no slot for a sheep");
    }

    /**
     * D304: a failed egg is a clone, so a third clone that failed opens the slot as a hatch does.
     */
    @Test
    void aFailedEggAsTheThirdCloneOpensTheSameEditSlot() {
        DriveData two = twoCowsAndThreePigs();
        DriveData threeHatched = two.withHatch(EntityTypes.COW);
        DriveData twoAndAFailedEgg = two.withFailedEgg(EntityTypes.COW);

        int slotsAtTwo = EditRules.editSlots(two.cloneCount(EntityTypes.COW), GATES);
        int slotsAtThreeHatched =
                EditRules.editSlots(threeHatched.cloneCount(EntityTypes.COW), GATES);
        int slotsWithAFailedEgg =
                EditRules.editSlots(twoAndAFailedEgg.cloneCount(EntityTypes.COW), GATES);

        assertEquals(slotsAtTwo + 1, slotsWithAFailedEgg);
        assertEquals(slotsAtThreeHatched, slotsWithAFailedEgg);
    }

    /** A drive with two hatched cows and three hatched pigs. */
    private static DriveData twoCowsAndThreePigs() {
        return DriveData.EMPTY
                .withHatch(EntityTypes.COW)
                .withHatch(EntityTypes.COW)
                .withHatch(EntityTypes.PIG)
                .withHatch(EntityTypes.PIG)
                .withHatch(EntityTypes.PIG);
    }

    /**
     * The edit slots are a function of the drive value only: the copy that a second player's client
     * reads through the sync, and a copied stack's saved value, give the same slots.
     */
    @Test
    void aSecondPlayerWithTheSameDriveGetsTheSameEditSlots() {
        DriveData drive =
                DriveData.EMPTY
                        .withHatch(EntityTypes.COW)
                        .withHatch(EntityTypes.COW)
                        .withFailedEgg(EntityTypes.COW)
                        .withId(UUID.fromString("00000000-0000-0000-0000-0000000000b1"));
        RegistryFriendlyByteBuf buffer =
                RegistryFriendlyByteBuf.decorator(
                                RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY))
                        .apply(new FriendlyByteBuf(Unpooled.buffer()));
        DriveData.STREAM_CODEC.encode(buffer, drive);
        DriveData synced = DriveData.STREAM_CODEC.decode(buffer);
        DriveData copied =
                DriveData.CODEC
                        .parse(
                                NbtOps.INSTANCE,
                                DriveData.CODEC.encodeStart(NbtOps.INSTANCE, drive).getOrThrow())
                        .getOrThrow();

        int slots = EditRules.editSlots(drive.cloneCount(EntityTypes.COW), GATES);

        assertEquals(3, slots);
        assertEquals(slots, EditRules.editSlots(synced.cloneCount(EntityTypes.COW), GATES));
        assertEquals(slots, EditRules.editSlots(copied.cloneCount(EntityTypes.COW), GATES));
    }

    @Test
    void atEightyPercentANumberGeneSliderStopsAtSeventeen() {
        assertEquals(17, EditRules.sliderRangePercent(80, GATES));
    }

    @Test
    void theSliderRangeIsTenAtSeventyAndThirtyAtOneHundred() {
        assertEquals(10, EditRules.sliderRangePercent(70, GATES));
        assertEquals(30, EditRules.sliderRangePercent(100, GATES));
        assertEquals(20, EditRules.sliderRangePercent(85, GATES));
        // 73.75 % gives 12.5, which rounds half up.
        assertEquals(13, EditRules.sliderRangePercent(73.75, GATES));
    }

    @Test
    void noGeneSliderMovesBelowSeventyPercent() {
        assertEquals(0, EditRules.sliderRangePercent(69.99, GATES));
        assertEquals(0, EditRules.sliderRangePercent(0, GATES));
        assertFalse(EditRules.canEdit(69.99, GATES));
        assertTrue(EditRules.canEdit(70, GATES));
        assertFalse(EditRules.canClone(49.99, GATES));
        assertTrue(EditRules.canClone(50, GATES));
    }

    @Test
    void attackAndDefenseEditsNeedNinetyPercent() {
        assertFalse(EditRules.canEditAttackDefense(89.99, GATES));
        assertTrue(EditRules.canEditAttackDefense(90, GATES));
    }

    @Test
    void aSureChoiceGivesTheChoice() {
        assertEquals(
                Gender.MALE, EditRules.genderOutcome(GenderChoice.MALE, true, 0.0, false, GATES));
        assertEquals(
                Gender.FEMALE,
                EditRules.genderOutcome(GenderChoice.FEMALE, true, 0.0, true, GATES));
    }

    @Test
    void aChoiceBelowEightyPercentIsRandomWhenTheRollIsBelowThirtyPercent() {
        assertEquals(
                Gender.FEMALE,
                EditRules.genderOutcome(GenderChoice.MALE, false, 0.29, false, GATES));
        assertEquals(
                Gender.MALE, EditRules.genderOutcome(GenderChoice.MALE, false, 0.30, false, GATES));
        assertEquals(
                Gender.MALE, EditRules.genderOutcome(GenderChoice.FEMALE, false, 0.1, true, GATES));
        assertEquals(
                Gender.FEMALE,
                EditRules.genderOutcome(GenderChoice.FEMALE, false, 0.9, true, GATES));
    }

    @Test
    void randomGivesTheCoin() {
        for (boolean sure : new boolean[] {true, false}) {
            for (double roll : new double[] {0.0, 0.5, 0.99}) {
                assertEquals(
                        Gender.MALE,
                        EditRules.genderOutcome(GenderChoice.RANDOM, sure, roll, true, GATES));
                assertEquals(
                        Gender.FEMALE,
                        EditRules.genderOutcome(GenderChoice.RANDOM, sure, roll, false, GATES));
            }
        }
    }

    @Test
    void colourIsIsolatedOnlyWithFifteenFishColours() {
        GeneTable table = GeneTable.current();
        DriveData fourteen = drive("{\"fish_colours\": [" + FOURTEEN_COLOURS + "]}");
        DriveData fifteen = drive("{\"fish_colours\": [" + FOURTEEN_COLOURS + ", \"red\"]}");

        assertFalse(EditRules.isIsolated(DriveData.EMPTY, COLOUR, table));
        assertFalse(EditRules.isIsolated(fourteen, COLOUR, table));
        assertTrue(EditRules.isIsolated(fifteen, COLOUR, table));
    }

    @Test
    void aGeneIsIsolatedWhenEachOfItsDonorsIsFull() {
        GeneTable table = GeneTable.current();
        DriveData pig = add(DriveData.EMPTY, EntityTypes.PIG, 1.0);

        assertFalse(EditRules.isIsolated(pig, IMMUNITY, table));
        assertFalse(EditRules.isIsolated(add(pig, EntityTypes.TURTLE, 0.99), IMMUNITY, table));
        assertTrue(EditRules.isIsolated(add(pig, EntityTypes.TURTLE, 1.0), IMMUNITY, table));
    }

    @Test
    void aGeneThatNothingGivesIsNeverIsolated() {
        DriveData full = add(add(DriveData.EMPTY, EntityTypes.PIG, 1.0), EntityTypes.TURTLE, 1.0);

        assertFalse(EditRules.isIsolated(full, GENDER, GeneTable.current()));
        assertFalse(EditRules.allNeedsMet(0, 0));
    }

    @Test
    void beginKeepsAStoredGenderPickBelowTheThresholdForANewPick() {
        DinoData stored = cleanBase().withGenderChoice(GenderChoice.MALE, false);
        EditContext context = printContext(printDrive(0.6));

        assertEquals(EditVerdict.EDIT_BELOW_THRESHOLD, EditRules.check(stored, context));
        assertEquals(EditVerdict.OK, EditRules.check(stored, context, stored));
        assertSame(stored, EditRules.genomeToPrint(stored, context));
    }

    @Test
    void beginKeepsTheStoredGenomeWhenOnlyItsColoursAreLocked() {
        DinoData stored = cleanBase().withLayerColours(Map.of(BASE, LayerColour.of(0x123456)));
        EditContext context = printContext(printDrive(1.0));

        assertEquals(EditVerdict.COLOUR_LOCKED, EditRules.check(stored, context, stored));
        assertSame(stored, EditRules.genomeToPrint(stored, context));
    }

    @Test
    void aWeakerDriveGetsACleanGenomeAndLeavesTheEditsInPlace() {
        DinoData stored = cleanBase();
        stored.setGeneValue(IMMUNITY, 5);
        DinoData before = stored.copy();
        EditContext full = printContext(printDrive(1.0));
        EditContext weak = printContext(printDrive(0.5));

        assertEquals(EditVerdict.OK, EditRules.check(stored, full, stored));
        assertSame(stored, EditRules.genomeToPrint(stored, full));
        assertEquals(EditVerdict.EDIT_BELOW_THRESHOLD, EditRules.check(stored, weak, stored));
        assertEquals(cleanBase(), EditRules.genomeToPrint(stored, weak));
        assertEquals(before, stored);
    }

    @Test
    void beginKeepsTheStoredGenomeWhenEvenTheCleanBaseFails() {
        DinoData stored = cleanBase();
        stored.setGeneValue(IMMUNITY, 5);
        EditContext context = printContext(printDrive(0.49));

        assertEquals(EditVerdict.BASE_BELOW_CLONE_THRESHOLD, EditRules.check(cleanBase(), context));
        assertSame(stored, EditRules.genomeToPrint(stored, context));
    }

    @Test
    void theScreenCanChooseACleanGenomeBeforeTheDriveHasAnId() {
        DriveData drive = add(DriveData.EMPTY, EntityTypes.HORSE, 0.5);
        DinoData stored = cleanBase();
        stored.setGeneValue(IMMUNITY, 5);

        assertFalse(drive.hasId());
        assertEquals(cleanBase(), EditRules.genomeToPrint(stored, printContext(drive)));
    }

    /** The horse stands in for a dinosaur with one colour layer. */
    private static EditContext printContext(DriveData drive) {
        BaseSpecies.ColourLayer layer = new BaseSpecies.ColourLayer(BASE, null);
        BaseSpecies species =
                new BaseSpecies(true, false, false, List.of(VariantLayer.OWN_SET), List.of(layer));
        return new EditContext(drive, GeneTable.current(), GATES, species);
    }

    private static DriveData printDrive(double baseFraction) {
        DriveData drive = add(DriveData.EMPTY, EntityTypes.HORSE, baseFraction);
        drive = add(drive, EntityTypes.PIG, 1.0);
        return add(drive, EntityTypes.TURTLE, 1.0)
                .withId(UUID.fromString("00000000-0000-0000-0000-00000000d001"));
    }

    private static DinoData cleanBase() {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityTypes.HORSE);
        genome.setBasePercentage(100);
        return genome;
    }

    private static DriveData drive(String json) {
        return DriveData.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
    }

    private static DriveData add(DriveData drive, EntityType<?> type, double fraction) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setDnaPercentage(fraction);
        return drive.withSample(sample);
    }

    /** The defaults with another donor slot list. */
    private static EditGates withDonorSlotThresholds(List<Integer> donorSlotThresholds) {
        EditGates d = EditGates.DEFAULTS;
        return new EditGates(
                d.cloneThreshold(),
                d.editThreshold(),
                d.genderSureThreshold(),
                d.genderRandomChance(),
                donorSlotThresholds,
                d.donorMaxShare(),
                d.attackDefenseThreshold(),
                d.clonesPerEditSlot(),
                d.startingEditSlots(),
                d.specialSlotThresholds(),
                d.variationPercent(),
                d.morphChance(),
                d.sliderRangeAtEditThreshold(),
                d.sliderRangeAtFull(),
                d.previewCensorBelow(),
                d.hornListThreshold(),
                d.randomGeneRange(),
                d.rabbitAlbinoChance());
    }
}
