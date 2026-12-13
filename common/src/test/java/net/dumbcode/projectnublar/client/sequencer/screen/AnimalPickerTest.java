package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The animal picker of the Edit tab (F1.5 Task 16): which animals it lists for a donor row and for
 * the base row, how an animal in the mix and a dinosaur below the clone threshold read, and the
 * candidate that a pick gives. A unit test has no dinosaur of the mod, so the horse and the donkey
 * stand in as the sequenced dinosaurs.
 */
class AnimalPickerTest {
    private static final EditGates GATES = EditGates.DEFAULTS;
    private static final ColourSwatch GREY = new ColourSwatch(0xFF808080, 0xFF808080, 0xFF808080);
    private static final double TOLERANCE = 1e-9;
    private static final UUID DRIVE_ID = UUID.fromString("00000000-0000-0000-0000-00000000a016");

    private Map<EntityType<?>, GeneData> loadedBefore = Map.of();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void publishTheTestTable() {
        this.loadedBefore = GeneTable.loaded().animals();
        Genes.Gene speed = Genes.byName("speed");
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.TURTLE, new GeneData(Map.of(speed, 10.0), Map.of()),
                        EntityTypes.WOLF, new GeneData(Map.of(speed, 25.0), Map.of()),
                        EntityTypes.PIG, new GeneData(Map.of(speed, -10.0), Map.of()),
                        EntityTypes.CAT, new GeneData(Map.of(speed, 5.0), Map.of())));
    }

    @AfterEach
    void putTheLoadedAnimalsBack() {
        GeneTable.publishLoaded(this.loadedBefore);
    }

    @Test
    void aDonorRowListsTheSequencedAnimalsWithGeneDataAndNoDinosaur() {
        List<AnimalPicker.Choice> choices =
                AnimalPicker.choices(new AnimalPicker.ForNewDonor(), baseOnly(), pool());

        assertEquals(
                List.of(EntityTypes.PIG, EntityTypes.TURTLE, EntityTypes.WOLF), animals(choices));
        AnimalPicker.Choice pig = choices.getFirst();
        assertEquals(AnimalPicker.State.PICKABLE, pig.state());
        assertEquals(EntityTypes.PIG.getDescription(), pig.name());
        assertEquals(Component.literal("50%"), pig.detail());
    }

    @Test
    void anAnimalInTheMixIsDimAndReadsInMix() {
        DinoData candidate =
                EditModel.withDonorShare(baseOnly(), info(EntityTypes.TURTLE), 10, GATES);

        AnimalPicker.Choice turtle =
                find(
                        AnimalPicker.choices(new AnimalPicker.ForNewDonor(), candidate, pool()),
                        EntityTypes.TURTLE);

        assertEquals(AnimalPicker.State.IN_MIX, turtle.state());
        assertEquals(Component.translatable(AnimalPicker.IN_MIX_KEY), turtle.detail());
    }

    @Test
    void theSwappedAnimalIsTheChosenRowAndTheTitleNamesIt() {
        DinoData candidate =
                EditModel.withDonorShare(baseOnly(), info(EntityTypes.TURTLE), 10, GATES);
        AnimalPicker.Target swap = new AnimalPicker.ForSwap(info(EntityTypes.TURTLE));

        List<AnimalPicker.Choice> choices = AnimalPicker.choices(swap, candidate, pool());

        assertEquals(AnimalPicker.State.CHOSEN, find(choices, EntityTypes.TURTLE).state());
        assertEquals(AnimalPicker.State.PICKABLE, find(choices, EntityTypes.WOLF).state());
        assertEquals(
                Component.translatable(AnimalPicker.SWAP_KEY, EntityTypes.TURTLE.getDescription()),
                swap.title());
        assertEquals(
                Component.translatable(AnimalPicker.PICK_DONOR_KEY),
                new AnimalPicker.ForNewDonor().title());
    }

    @Test
    void theBaseRowListsTheSequencedDinosaursAndOneBelowFiftyPercentNeedsDna() {
        List<AnimalPicker.Choice> choices =
                AnimalPicker.choices(
                        new AnimalPicker.ForBase(EntityTypes.HORSE), baseOnly(), pool());

        assertEquals(List.of(EntityTypes.DONKEY, EntityTypes.HORSE), animals(choices));
        AnimalPicker.Choice donkey = choices.get(0);
        assertEquals(AnimalPicker.State.PICKABLE, donkey.state());
        assertTrue(donkey.needsDna());
        assertEquals(
                Component.translatable(AnimalPicker.NEEDS_DNA_KEY, GATES.cloneThreshold()),
                donkey.detail());
        AnimalPicker.Choice horse = choices.get(1);
        assertEquals(AnimalPicker.State.CHOSEN, horse.state());
        assertEquals(Component.literal("60%"), horse.detail());
        assertNull(horse.animal().variant());
    }

    @Test
    void aPickForTheAddRowAddsTheAnimalAtTenPercentFromTheBase() {
        AnimalPicker.Choice wolf =
                find(
                        AnimalPicker.choices(new AnimalPicker.ForNewDonor(), baseOnly(), pool()),
                        EntityTypes.WOLF);

        DinoData next = AnimalPicker.pick(new AnimalPicker.ForNewDonor(), baseOnly(), wolf, GATES);

        assertEquals(90.0, next.getBasePercentage(), TOLERANCE);
        assertEquals(10.0, next.getEntityPercentage(info(EntityTypes.WOLF)), TOLERANCE);
    }

    @Test
    void aPickForAFilledRowSwapsTheAnimalAndKeepsItsShare() {
        DinoData candidate =
                EditModel.withDonorShare(baseOnly(), info(EntityTypes.TURTLE), 20, GATES);
        AnimalPicker.Target swap = new AnimalPicker.ForSwap(info(EntityTypes.TURTLE));
        AnimalPicker.Choice wolf =
                find(AnimalPicker.choices(swap, candidate, pool()), EntityTypes.WOLF);

        DinoData next = AnimalPicker.pick(swap, candidate, wolf, GATES);

        assertEquals(80.0, next.getBasePercentage(), TOLERANCE);
        assertEquals(20.0, next.getEntityPercentage(info(EntityTypes.WOLF)), TOLERANCE);
        assertEquals(1, next.getEntityPercentages().size());
    }

    /**
     * A base below the clone threshold is only looked at (decision 23): its pick switches no base,
     * so the page keeps the unapplied colour try; a base at the threshold switches it (F3, D840).
     */
    @Test
    void onlyABaseAtTheCloneThresholdSwitchesTheBase() {
        AnimalPicker.Target target = new AnimalPicker.ForBase(EntityTypes.HORSE);
        List<AnimalPicker.Choice> choices = AnimalPicker.choices(target, baseOnly(), pool());
        AnimalPicker.Choice donkey = find(choices, EntityTypes.DONKEY);
        assertTrue(donkey.needsDna(), "the Donkey at 40 % is not below the clone threshold");

        assertFalse(AnimalPicker.switchesBase(target, donkey));
        assertTrue(AnimalPicker.switchesBase(target, find(choices, EntityTypes.HORSE)));
    }

    /**
     * Another base dinosaur starts a clean genome: base 100 %, no donor (D840), so no donor or edit
     * of the old species is silently undone (F3). The chosen base itself changes nothing.
     */
    @Test
    void aPickForTheBaseRowStartsACleanGenomeOfTheNewBase() {
        DinoData candidate =
                EditModel.withDonorShare(baseOnly(), info(EntityTypes.TURTLE), 20, GATES);
        AnimalPicker.Target target = new AnimalPicker.ForBase(EntityTypes.HORSE);
        List<AnimalPicker.Choice> choices = AnimalPicker.choices(target, candidate, pool());

        DinoData next =
                AnimalPicker.pick(target, candidate, find(choices, EntityTypes.DONKEY), GATES);

        assertEquals(EntityTypes.DONKEY, next.getBaseDino());
        assertEquals(100.0, next.getBasePercentage(), TOLERANCE);
        assertTrue(next.getEntityPercentages().isEmpty());
        assertEquals(
                candidate,
                AnimalPicker.pick(target, candidate, find(choices, EntityTypes.HORSE), GATES));
    }

    @Test
    void aChosenDinosaurBelowFiftyPercentStillReadsNeedsDna() {
        DinoData looked = EditModel.withBase(baseOnly(), EntityTypes.DONKEY);

        AnimalPicker.Choice donkey =
                find(
                        AnimalPicker.choices(
                                new AnimalPicker.ForBase(EntityTypes.DONKEY), looked, pool()),
                        EntityTypes.DONKEY);

        assertEquals(AnimalPicker.State.CHOSEN, donkey.state());
        assertTrue(donkey.needsDna());
        assertEquals(
                Component.translatable(AnimalPicker.NEEDS_DNA_KEY, GATES.cloneThreshold()),
                donkey.detail());
    }

    @Test
    void aSwapChoosesTheExactEntryAndDimsTheOtherEntriesOfItsAnimal() {
        DinoData.EntityInfo tabby = new DinoData.EntityInfo(EntityTypes.CAT, "minecraft:tabby");
        DinoData.EntityInfo black = new DinoData.EntityInfo(EntityTypes.CAT, "minecraft:black");
        AnimalPicker.Pool cats =
                pool(
                        dna(EntityTypes.CAT, "minecraft:tabby", 0.6),
                        dna(EntityTypes.CAT, "minecraft:black", 0.7));
        DinoData candidate = EditModel.withDonorShare(baseOnly(), tabby, 10, GATES);

        List<AnimalPicker.Choice> choices =
                AnimalPicker.choices(new AnimalPicker.ForSwap(tabby), candidate, cats);

        assertEquals(AnimalPicker.State.CHOSEN, choice(choices, tabby).state());
        assertEquals(AnimalPicker.State.IN_MIX, choice(choices, black).state());
    }

    /**
     * The lead's bug of 2026-12-13: a genome with no dinosaur base (a Sequencer that no edit has
     * touched syncs a Pig base) starts from the first dinosaur of the base row's list that the
     * server takes as a base: the Donkey at 40 % sorts first but needs DNA, so the Horse at 60 %.
     */
    @Test
    void theFirstBaseIsTheFirstDinosaurByNameThatTheServerTakes() {
        assertSame(EntityTypes.HORSE, AnimalPicker.firstBase(pool()));

        AnimalPicker.Pool bothAtTheThreshold = pool(dna(EntityTypes.DONKEY, 0.6));

        assertSame(EntityTypes.DONKEY, AnimalPicker.firstBase(bothAtTheThreshold));
    }

    /**
     * With no dinosaur at the clone threshold, the first base is the first dinosaur by name, which
     * the page shows with too little DNA; the pig beside it is never the base.
     */
    @Test
    void withNoDinosaurAtTheThresholdTheFirstBaseIsTheFirstDinosaurByName() {
        AnimalPicker.Pool low =
                poolOf(
                        DriveData.EMPTY
                                .withSample(dna(EntityTypes.HORSE, 0.3))
                                .withSample(dna(EntityTypes.PIG, 1.0)));

        assertSame(EntityTypes.HORSE, AnimalPicker.firstBase(low));
    }

    /** A drive with no dinosaur DNA, only animals, gives no first base: never the pig. */
    @Test
    void aDriveWithNoDinosaurDnaHasNoFirstBase() {
        AnimalPicker.Pool animals =
                poolOf(
                        DriveData.EMPTY
                                .withSample(dna(EntityTypes.PIG, 1.0))
                                .withSample(dna(EntityTypes.TURTLE, 1.0)));

        assertNull(AnimalPicker.firstBase(animals));
        assertNull(AnimalPicker.firstBase(poolOf(DriveData.EMPTY)));
    }

    @Test
    void aLongTitleIsCutBeforeTheCloseMark() {
        ToIntFunction<String> sixPixels = text -> 6 * text.length();
        Component title = Component.literal("Swap Tyrannosaurus");

        Component fitted = AnimalPicker.fitTitle(title, sixPixels);

        assertTrue(
                sixPixels.applyAsInt(fitted.getString()) <= AnimalPicker.TITLE_ROOM,
                "the title reaches the close mark: " + fitted.getString());
        assertTrue(fitted.getString().endsWith("\u2026"));
        Component pick = Component.literal("Pick a donor");
        assertEquals(pick, AnimalPicker.fitTitle(pick, sixPixels));
    }

    @Test
    void theListShowsWholeRowsOnly() {
        int rowRoom = AnimalPicker.LIST_HEIGHT - AnimalPicker.ROOM;

        assertEquals(6, rowRoom / AnimalPicker.PITCH, "the list does not show six rows");
        assertEquals(
                0, rowRoom % AnimalPicker.PITCH, "part of a row shows at the bottom of the list");
    }

    // Helpers.

    private static AnimalPicker.Pool pool(DNAData... extra) {
        DriveData drive =
                DriveData.EMPTY
                        .withSample(dna(EntityTypes.HORSE, 0.6))
                        .withSample(dna(EntityTypes.DONKEY, 0.4))
                        .withSample(dna(EntityTypes.TURTLE, 1.0))
                        .withSample(dna(EntityTypes.WOLF, 1.0))
                        .withSample(dna(EntityTypes.PIG, 0.5))
                        .withSample(dna(EntityTypes.BAT, 0.3))
                        .withId(DRIVE_ID);
        for (DNAData sample : extra) {
            drive = drive.withSample(sample);
        }
        return poolOf(drive);
    }

    /** The pool of a drive, where the horse and the donkey stand in for the dinosaurs. */
    private static AnimalPicker.Pool poolOf(DriveData drive) {
        return new AnimalPicker.Pool(
                drive,
                GeneTable.current(),
                type -> type == EntityTypes.HORSE || type == EntityTypes.DONKEY,
                GATES,
                type -> GREY);
    }

    private static List<EntityType<?>> animals(List<AnimalPicker.Choice> choices) {
        List<EntityType<?>> animals = new ArrayList<>();
        for (AnimalPicker.Choice choice : choices) {
            animals.add(choice.animal().type());
        }
        return List.copyOf(animals);
    }

    private static AnimalPicker.Choice find(
            List<AnimalPicker.Choice> choices, EntityType<?> animal) {
        for (AnimalPicker.Choice choice : choices) {
            if (choice.animal().type() == animal) {
                return choice;
            }
        }
        throw new AssertionError("no row of " + animal);
    }

    private static DinoData baseOnly() {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityTypes.HORSE);
        genome.setBasePercentage(100);
        return genome;
    }

    private static DinoData.EntityInfo info(EntityType<?> type) {
        return new DinoData.EntityInfo(type, null);
    }

    private static DNAData dna(EntityType<?> type, String variant, double fraction) {
        DNAData sample = dna(type, fraction);
        sample.setVariant(variant);
        return sample;
    }

    private static AnimalPicker.Choice choice(
            List<AnimalPicker.Choice> choices, DinoData.EntityInfo animal) {
        for (AnimalPicker.Choice choice : choices) {
            if (choice.animal().equals(animal)) {
                return choice;
            }
        }
        throw new AssertionError("no row of " + animal);
    }

    private static DNAData dna(EntityType<?> type, double fraction) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setDnaPercentage(fraction);
        return sample;
    }
}
