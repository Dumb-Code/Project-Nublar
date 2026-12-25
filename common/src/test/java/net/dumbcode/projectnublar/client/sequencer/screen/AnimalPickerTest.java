package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.minecraft.client.InputType;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.narration.NarrationThunk;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

/**
 * The animal picker of the Edit tab (F1.5 Task 16): which animals it lists for a donor row and for
 * the base row, how an animal in the mix and a dinosaur below the clone threshold read, and the
 * candidate that a pick gives; then the coats of an animal (F1.4d A12). A unit test has no dinosaur
 * of the mod, so the horse and the donkey stand in as the sequenced dinosaurs.
 */
class AnimalPickerTest {
    private static final EditGates GATES = EditGates.DEFAULTS;
    private static final ColourSwatch GREY = new ColourSwatch(0xFF808080, 0xFF808080, 0xFF808080);
    private static final double TOLERANCE = 1e-9;
    private static final UUID DRIVE_ID = UUID.fromString("00000000-0000-0000-0000-00000000a016");
    private static final Font FONT = new EditNarrowLayoutTest.TestFont();
    private static final String ASHEN = "minecraft:ashen";
    private static final String BLACK = "minecraft:black";
    private static final String RUSTY = "minecraft:rusty";
    private static final String COATS_TEXT = AnimalPicker.COATS_KEY;

    /** A one-set dinosaur stand-in with a Base layer only. */
    private static final BaseSpecies DINOSAUR =
            new BaseSpecies(
                    true,
                    false,
                    false,
                    List.of(VariantLayer.OWN_SET),
                    List.of(new BaseSpecies.ColourLayer(VariantLayer.ownSet("base"), null)));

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
                        EntityTypes.CAT, new GeneData(Map.of(speed, 5.0), Map.of()),
                        EntityTypes.HORSE, new GeneData(Map.of(speed, 15.0), Map.of())));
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

    // The coats of an animal (F1.4d A12, D904).

    @Test
    void anAnimalWithMoreCoatsIsOneRowThatReadsTheirNumber() {
        AnimalPicker.Pool pool =
                coatPool(
                        dna(EntityTypes.WOLF, RUSTY, 1.0),
                        dna(EntityTypes.WOLF, ASHEN, 1.0),
                        dna(EntityTypes.WOLF, BLACK, 0.5),
                        dna(EntityTypes.CAT, "minecraft:tabby", 0.6),
                        dna(EntityTypes.TURTLE, 1.0));

        List<AnimalPicker.Choice> choices =
                AnimalPicker.choices(new AnimalPicker.ForNewDonor(), baseOnly(), pool);

        assertEquals(List.of("Tabby Cat", "Turtle", "Wolf"), names(choices));
        AnimalPicker.Choice wolf = find(choices, EntityTypes.WOLF);
        assertTrue(wolf.opensCoats());
        assertEquals(Component.translatable(AnimalPicker.COATS_KEY, 3), wolf.detail());
        assertEquals(swatchOf(ASHEN), wolf.colours(), "not the first coat's swatch");
        AnimalPicker.Choice cat = find(choices, EntityTypes.CAT);
        assertFalse(cat.opensCoats());
        assertEquals(Component.literal("60%"), cat.detail());
        assertEquals("minecraft:tabby", cat.animal().variant());
    }

    @Test
    void theCoatListHasTheShortNameAndTheDnaOfEachSampledCoat() {
        AnimalPicker.Target swap = new AnimalPicker.ForSwap(wolf(RUSTY));

        List<AnimalPicker.Choice> coats = new DonorChoices(wolves()).coats(swap, EntityTypes.WOLF);

        assertEquals(List.of("Ashen", "Black", "Rusty"), names(coats));
        assertEquals(Component.literal("50%"), coats.get(1).detail());
        assertEquals(swatchOf(BLACK), coats.get(1).colours());
        assertEquals(
                List.of(
                        AnimalPicker.State.PICKABLE,
                        AnimalPicker.State.PICKABLE,
                        AnimalPicker.State.CHOSEN),
                coats.stream().map(AnimalPicker.Choice::state).toList());
    }

    /** The row of an animal in the mix has the swatch of the coat that the mix holds. */
    @Test
    void theAnimalRowShowsTheCoatInTheMix() {
        DinoData candidate = withDonor(wolf(RUSTY), 20);

        AnimalPicker.Choice own =
                find(
                        AnimalPicker.choices(
                                new AnimalPicker.ForSwap(wolf(RUSTY)), candidate, wolves()),
                        EntityTypes.WOLF);
        assertEquals(swatchOf(RUSTY), own.colours());
        assertEquals(AnimalPicker.State.CHOSEN, own.state());
        assertTrue(own.opensCoats());

        AnimalPicker.Choice other =
                find(
                        AnimalPicker.choices(new AnimalPicker.ForNewDonor(), candidate, wolves()),
                        EntityTypes.WOLF);
        assertEquals(swatchOf(RUSTY), other.colours());
        assertEquals(AnimalPicker.State.IN_MIX, other.state());
        assertEquals(Component.translatable(AnimalPicker.IN_MIX_KEY), other.detail());
        assertFalse(other.opensCoats(), "one animal joins the mix once");
    }

    @Test
    void theMarkingsOfOneHorseCoatAreOneRowWithTheMostDna() {
        AnimalPicker.Pool pool =
                horsePool(
                        dna(EntityTypes.HORSE, "chestnut", 0.4),
                        dna(EntityTypes.HORSE, "chestnut.white_dots", 0.9),
                        dna(EntityTypes.HORSE, "black.white", 0.7));
        AnimalPicker.Target add = new AnimalPicker.ForNewDonor();

        AnimalPicker.Choice horse =
                find(AnimalPicker.choices(add, donkeyOnly(), pool), EntityTypes.HORSE);
        List<AnimalPicker.Choice> coats = new DonorChoices(pool).coats(add, EntityTypes.HORSE);

        assertEquals(Component.translatable(AnimalPicker.COATS_KEY, 2), horse.detail());
        assertEquals(List.of("Black", "Chestnut"), names(coats));
        assertEquals("chestnut.white_dots", coats.get(1).animal().variant());
        assertEquals(Component.literal("90%"), coats.get(1).detail());
    }

    @Test
    void aHorseOfAnotherMarkingInTheMixIsTheChosenCoatAndAClickKeepsIt() {
        DinoData.EntityInfo plain = new DinoData.EntityInfo(EntityTypes.HORSE, "chestnut");
        DinoData candidate = EditModel.withDonorShare(donkeyOnly(), plain, 20, GATES);
        AnimalPicker.Target swap = new AnimalPicker.ForSwap(plain);
        DNAData dotted = dna(EntityTypes.HORSE, "chestnut.white_dots", 0.9);

        AnimalPicker.Choice inList =
                new DonorChoices(horsePool(dotted, dna(EntityTypes.HORSE, "black", 1.0)))
                        .coats(swap, EntityTypes.HORSE)
                        .get(1);
        AnimalPicker.Choice alone =
                find(AnimalPicker.choices(swap, candidate, horsePool(dotted)), EntityTypes.HORSE);

        for (AnimalPicker.Choice chestnut : List.of(inList, alone)) {
            assertEquals(AnimalPicker.State.CHOSEN, chestnut.state());
            assertEquals(candidate, AnimalPicker.pick(swap, candidate, chestnut, GATES));
        }
    }

    /** The only coat on the drive is not the one in the mix: the row swaps the coat. */
    @Test
    void theOneSampledCoatReplacesAnotherCoatOfItsAnimalInTheMix() {
        DinoData candidate = withDonor(wolf(RUSTY), 20);
        AnimalPicker.Target swap = new AnimalPicker.ForSwap(wolf(RUSTY));
        AnimalPicker.Choice black =
                find(
                        AnimalPicker.choices(
                                swap, candidate, coatPool(dna(EntityTypes.WOLF, BLACK, 1.0))),
                        EntityTypes.WOLF);

        assertEquals(AnimalPicker.State.PICKABLE, black.state());
        assertEquals(
                Map.of(wolf(BLACK), 20.0),
                AnimalPicker.pick(swap, candidate, black, GATES).getEntityPercentages());
    }

    /**
     * The first coat joins at the first share and the list stays open with it chosen; the next
     * click swaps the coat and keeps the share.
     */
    @Test
    void aCoatJoinsAtOnceAndTheNextClickSwapsIt() {
        Page page = new Page(baseOnly(), wolves());
        page.picker.open(new AnimalPicker.ForNewDonor(), page.genome, page.donors(), 0, FONT);
        page.picker.openCoats(EntityTypes.WOLF);
        assertEquals(baseOnly(), page.genome, "the list of the coats changed the mix");

        page.click("Rusty");

        assertEquals(Map.of(wolf(RUSTY), 10.0), page.genome.getEntityPercentages());
        assertEquals("Rusty Wolf", page.added.getString());
        assertEquals(List.of("Rusty"), page.chosen());

        page.genome = EditModel.withDonorShare(page.genome, wolf(RUSTY), 30, GATES);
        page.follow();
        page.click("Black");

        assertEquals(Map.of(wolf(BLACK), 30.0), page.genome.getEntityPercentages());
        assertEquals(70.0, page.genome.getBasePercentage(), TOLERANCE);
        assertNull(page.added, "another coat of the donor reads as a new donor");
        assertEquals(List.of("Black"), page.chosen());

        page.click("Black");
        assertEquals(Map.of(wolf(BLACK), 30.0), page.genome.getEntityPercentages());
    }

    @Test
    void aCoatTakesThePlaceOfAnotherDonorWithItsShare() {
        Page page = new Page(withDonor(info(EntityTypes.TURTLE), 20), wolves());
        page.picker.open(
                new AnimalPicker.ForSwap(info(EntityTypes.TURTLE)),
                page.genome,
                page.donors(),
                0,
                FONT);
        assertFalse(page.picker.showsCoats());
        page.picker.openCoats(EntityTypes.WOLF);

        page.click("Ashen");

        assertEquals(Map.of(wolf(ASHEN), 20.0), page.genome.getEntityPercentages());
        page.picker.backToAnimals();
        assertEquals(
                Component.translatable(AnimalPicker.SWAP_KEY, EntityTypes.WOLF.getDescription()),
                page.picker.title());
        assertEquals(List.of("Wolf"), page.chosen());
    }

    @Test
    void theRowOfADonorWithMoreCoatsOpensOnThem() {
        DinoData candidate = withDonor(wolf(BLACK), 20);
        Page page = new Page(candidate, wolves());

        page.picker.open(new AnimalPicker.ForSwap(wolf(BLACK)), candidate, page.donors(), 0, FONT);

        assertTrue(page.picker.showsCoats());
        assertEquals(EntityTypes.WOLF.getDescription(), page.picker.title());
        assertEquals(List.of("Ashen", "Black", "Rusty"), page.names());
        assertEquals(List.of("Black"), page.chosen());

        AnimalPicker.Pool oneCoat = coatPool(dna(EntityTypes.WOLF, BLACK, 1.0));
        page.picker.open(
                new AnimalPicker.ForSwap(wolf(BLACK)),
                candidate,
                new DonorChoices(oneCoat),
                0,
                FONT);
        assertFalse(page.picker.showsCoats());
        assertEquals(List.of("Black Wolf"), page.names());
    }

    @Test
    void anAnimalInAnotherRowDoesNotOpen() {
        Page page = new Page(withDonor(wolf(BLACK), 20), wolves());
        page.picker.open(new AnimalPicker.ForNewDonor(), page.genome, page.donors(), 0, FONT);

        page.picker.openCoats(EntityTypes.WOLF);

        assertFalse(page.picker.showsCoats());
        assertEquals(List.of("Turtle", "Wolf"), page.names());
    }

    /** A refused first coat leaves the mix again: the next coat is a new donor again. */
    @Test
    void afterARefusedCoatTheNextClickFillsWhatThePickerWasOpenedFor() {
        Page page = new Page(baseOnly(), wolves());
        page.picker.open(new AnimalPicker.ForNewDonor(), page.genome, page.donors(), 0, FONT);
        page.picker.openCoats(EntityTypes.WOLF);
        page.click("Rusty");

        page.genome = baseOnly();
        page.follow();

        assertEquals(new AnimalPicker.ForNewDonor(), page.picker.target());
        assertTrue(page.picker.showsCoats());
        assertEquals(List.of(), page.chosen());
        page.click("Black");
        assertEquals(Map.of(wolf(BLACK), 10.0), page.genome.getEntityPercentages());
    }

    /**
     * The server sends an older genome back after two swaps: the picker fills the donor that the
     * row has in it, so the next click swaps that donor with its share and adds none.
     */
    @Test
    void afterAnOlderGenomeComesBackTheNextClickStillSwapsTheRow() {
        AnimalPicker.Pool pool =
                coatPool(
                        dna(EntityTypes.WOLF, RUSTY, 1.0),
                        dna(EntityTypes.WOLF, BLACK, 1.0),
                        dna(EntityTypes.CAT, "minecraft:tabby", 1.0),
                        dna(EntityTypes.CAT, "minecraft:white", 1.0),
                        dna(EntityTypes.TURTLE, 1.0));
        for (DinoData.EntityInfo first : List.of(wolf(BLACK), info(EntityTypes.TURTLE))) {
            Page page = new Page(withDonor(first, 30), pool);
            page.picker.open(new AnimalPicker.ForSwap(first), page.genome, page.donors(), 0, FONT);
            page.picker.openCoats(EntityTypes.WOLF);
            page.click("Rusty");
            DinoData older = page.genome;
            page.picker.backToAnimals();
            page.picker.openCoats(EntityTypes.CAT);
            page.click("Tabby");

            page.genome = older;
            page.follow();

            assertEquals(new AnimalPicker.ForSwap(wolf(RUSTY)), page.picker.target());
            page.click("White");
            assertEquals(
                    Map.of(new DinoData.EntityInfo(EntityTypes.CAT, "minecraft:white"), 30.0),
                    page.genome.getEntityPercentages());
        }
    }

    /** An animal that the row had before, and that another row has now, is not the row's donor. */
    @Test
    void theRowKeepsItsDonorWhenAnEarlierAnimalJoinsInAnotherRow() {
        AnimalPicker.Pool pool =
                coatPool(
                        dna(EntityTypes.WOLF, RUSTY, 1.0),
                        dna(EntityTypes.WOLF, BLACK, 1.0),
                        dna(EntityTypes.CAT, "minecraft:tabby", 1.0),
                        dna(EntityTypes.CAT, "minecraft:white", 1.0));
        DinoData.EntityInfo tabby = new DinoData.EntityInfo(EntityTypes.CAT, "minecraft:tabby");
        Page page = new Page(withDonor(wolf(RUSTY), 20), pool);
        page.picker.open(
                new AnimalPicker.ForSwap(wolf(RUSTY)), page.genome, page.donors(), 0, FONT);
        page.picker.backToAnimals();
        page.picker.openCoats(EntityTypes.CAT);
        page.click("Tabby");
        page.genome = withDonor(wolf(RUSTY), 20);
        page.follow();

        DinoData both = withDonor(wolf(RUSTY), 20);
        both.addEntity(tabby, 10);
        page.genome = both;
        page.follow();

        assertEquals(new AnimalPicker.ForSwap(wolf(RUSTY)), page.picker.target());
    }

    /** With the donor of a filled row gone, a pick could only add a donor: the picker closes. */
    @Test
    void thePickerOfAFilledRowClosesWhenItsDonorIsGone() {
        Page page = new Page(withDonor(wolf(BLACK), 20), wolves());
        page.picker.open(
                new AnimalPicker.ForSwap(wolf(BLACK)), page.genome, page.donors(), 0, FONT);

        page.genome = baseOnly();
        page.follow();

        assertFalse(page.picker.isOpen());
        assertNull(page.picker.target());
    }

    /** The add row counts the animals that the picker lists, not their coats. */
    @Test
    void theAddRowCountsAnimals() {
        assertEquals(2, new DonorChoices(wolves()).count());
        assertEquals(
                AnimalPicker.choices(new AnimalPicker.ForNewDonor(), baseOnly(), pool()).size(),
                new DonorChoices(pool()).count());
    }

    /** "3 coats >" gives way to "3 >" where it would cut the animal's name; the hover has all. */
    @Test
    void theNameOfAnAnimalIsNeverCutForItsNumberOfCoats() {
        Genes.Gene speed = Genes.byName("speed");
        GeneData data = new GeneData(Map.of(speed, 5.0), Map.of());
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.CHICKEN, data,
                        EntityTypes.MOOSHROOM, data,
                        EntityTypes.PARROT, data));
        AnimalPicker.Pool pool =
                coatPool(
                        dna(EntityTypes.CHICKEN, "minecraft:cold", 1.0),
                        dna(EntityTypes.CHICKEN, "minecraft:warm", 1.0),
                        dna(EntityTypes.CHICKEN, "minecraft:temperate", 1.0),
                        dna(EntityTypes.MOOSHROOM, "red", 1.0),
                        dna(EntityTypes.MOOSHROOM, "brown", 1.0),
                        dna(EntityTypes.PARROT, "red_blue", 1.0),
                        dna(EntityTypes.PARROT, "green", 1.0));
        for (boolean narrow : new boolean[] {false, true}) {
            Page page = new Page(baseOnly(), pool);
            page.font = new GameWidths();
            page.picker.place(EditLayout.forFrame(narrow).picker, ContrastLevel.STANDARD);
            page.picker.open(
                    new AnimalPicker.ForNewDonor(), page.genome, page.donors(), 0, page.font);

            List<AnimalPicker.Row> rows = page.picker.rows();
            assertEquals(
                    List.of("Chicken 3 >", "Mooshroom 2 >", "Parrot " + COATS_TEXT + " >"),
                    rows.stream()
                            .map(row ->
                                    row.shownName().getString()
                                            + " "
                                            + row.shownDetail().getString())
                            .toList());
            assertTrue(rows.get(0).cutText().getString().contains(COATS_TEXT));
            assertNull(rows.get(2).cutText());
            page.press(GLFW.GLFW_KEY_DOWN);
            assertTrue(page.narration().contains(COATS_TEXT), page.narration());
        }
    }

    /** A sync that puts the old coat back makes that coat the chosen one again. */
    @Test
    void theChosenCoatFollowsTheGenome() {
        Page page = new Page(withDonor(wolf(BLACK), 20), wolves());
        page.picker.open(
                new AnimalPicker.ForSwap(wolf(BLACK)), page.genome, page.donors(), 0, FONT);
        page.click("Rusty");

        page.genome = withDonor(wolf(BLACK), 20);
        page.follow();

        assertEquals(new AnimalPicker.ForSwap(wolf(BLACK)), page.picker.target());
        assertEquals(List.of("Black"), page.chosen());
    }

    @Test
    void aDriveThatLeavesWhileTheCoatsShowBringsTheAnimalsBack() {
        Page page = new Page(withDonor(wolf(BLACK), 20), wolves());
        page.picker.open(
                new AnimalPicker.ForSwap(wolf(BLACK)), page.genome, page.donors(), 0, FONT);

        page.pool = coatPool(dna(EntityTypes.TURTLE, 1.0));
        page.follow();
        assertFalse(page.picker.showsCoats());
        assertEquals(List.of("Turtle"), page.names());

        page.pool = poolOf(DriveData.EMPTY, AnimalPickerTest::isStandIn);
        page.follow();
        assertTrue(page.picker.isOpen());
        assertEquals(List.of(), page.names());
    }

    private static Page pickerOnWolf() {
        Page page = new Page(baseOnly(), wolves());
        page.picker.open(new AnimalPicker.ForNewDonor(), page.genome, page.donors(), 0, FONT);
        page.picker.setFocused(true);
        assertTrue(page.press(GLFW.GLFW_KEY_DOWN));
        assertTrue(page.press(GLFW.GLFW_KEY_DOWN));
        return page;
    }

    private static AnimalPicker focusedPicker() {
        AnimalPicker picker = pickerOnWolf().picker;
        picker.fitRows(text -> 100 * text.length());
        picker.updateKeyboardFocus(InputType.KEYBOARD_ARROW);
        return picker;
    }

    @Test
    void theKeyboardRowIsTheRowOfTheCursor() {
        AnimalPicker picker = focusedPicker();
        assertSame(picker.rows().get(1), picker.keyboardRow());
        assertNotNull(picker.focusTip());
        assertSame(picker.rows().get(1).cutText(), picker.focusTip().text());
    }

    @Test
    void aRowThatIsNotCutGivesNoFocusTip() {
        AnimalPicker picker = focusedPicker();
        assertNotNull(picker.focusTip());
        picker.fitRows(text -> 1);
        assertNull(picker.focusTip());
    }

    @Test
    void withTheMouseAsLastInputThereIsNoFocusTip() {
        AnimalPicker picker = focusedPicker();
        assertNotNull(picker.focusTip());
        picker.updateKeyboardFocus(InputType.MOUSE);
        assertNull(picker.focusTip());
    }

    private static boolean closesWithSpace(KeyEvent event) {
        return SequencerScreen.isCloseKey(event, key -> key.key() == GLFW.GLFW_KEY_SPACE);
    }

    @Test
    void escapeAndTheInventoryKeyAreCloseKeys() {
        assertTrue(closesWithSpace(new KeyEvent(GLFW.GLFW_KEY_ESCAPE, 0, 0)));
        assertTrue(closesWithSpace(new KeyEvent(GLFW.GLFW_KEY_SPACE, 0, 0)));
        assertFalse(closesWithSpace(new KeyEvent(GLFW.GLFW_KEY_ENTER, 0, 0)));
    }

    @Test
    void theInventoryKeyOnSpaceClosesThePickerAndEnterStillPicks() {
        Page page = pickerOnWolf();
        KeyEvent space = new KeyEvent(GLFW.GLFW_KEY_SPACE, 0, 0);
        assertTrue(page.picker.keyPressed(space, closesWithSpace(space)));
        assertFalse(page.picker.isOpen());
        assertEquals(0, page.letGoes);

        page = pickerOnWolf();
        KeyEvent up = new KeyEvent(GLFW.GLFW_KEY_UP, 0, 0);
        assertTrue(page.picker.keyPressed(up, SequencerScreen.isCloseKey(up, KeyEvent::isUp)));
        assertFalse(page.picker.isOpen());
        assertEquals(0, page.letGoes);

        page = pickerOnWolf();
        KeyEvent enter = new KeyEvent(GLFW.GLFW_KEY_ENTER, 0, 0);
        assertTrue(page.picker.keyPressed(enter, closesWithSpace(enter)));
        assertTrue(page.picker.showsCoats());
        assertTrue(page.press(GLFW.GLFW_KEY_DOWN));
        assertTrue(page.picker.keyPressed(enter, closesWithSpace(enter)));
        assertEquals(1, page.letGoes);
        assertEquals(Map.of(wolf(ASHEN), 10.0), page.genome.getEntityPercentages());
    }

    @Test
    void aPendingPickEatsTheInventoryKeyAndEscStillCloses() {
        KeyEvent space = new KeyEvent(GLFW.GLFW_KEY_SPACE, 0, 0);
        KeyEvent esc = new KeyEvent(GLFW.GLFW_KEY_ESCAPE, 0, 0);
        assertFalse(EditPage.blocksKeyDuringPick(false, space));
        assertTrue(EditPage.blocksKeyDuringPick(true, space));
        assertFalse(EditPage.blocksKeyDuringPick(true, esc));
        AnimalPicker picker = pickerOnWolf().picker;
        assertTrue(picker.keyPressed(esc, closesWithSpace(esc)));
        assertFalse(picker.isOpen());
    }

    @Test
    void theKeysOpenAnAnimalPickACoatAndGoBack() {
        Page page = new Page(baseOnly(), wolves());
        page.picker.open(new AnimalPicker.ForNewDonor(), page.genome, page.donors(), 0, FONT);
        assertFalse(page.press(GLFW.GLFW_KEY_LEFT), "Left on the animals is not the picker's");
        page.press(GLFW.GLFW_KEY_DOWN);
        page.press(GLFW.GLFW_KEY_DOWN);
        assertTrue(page.narration().contains(AnimalPicker.COATS_KEY), page.narration());

        assertTrue(page.press(GLFW.GLFW_KEY_ENTER));
        assertTrue(page.picker.showsCoats());
        assertEquals(0, page.letGoes, "a list of coats ended a pick");
        page.press(GLFW.GLFW_KEY_DOWN);
        page.press(GLFW.GLFW_KEY_DOWN);
        assertTrue(page.narration().contains("Black"), page.narration());

        assertTrue(page.press(GLFW.GLFW_KEY_ENTER));
        assertEquals(Map.of(wolf(BLACK), 10.0), page.genome.getEntityPercentages());
        assertEquals(1, page.letGoes);
        assertTrue(page.picker.showsCoats());

        assertTrue(page.press(GLFW.GLFW_KEY_LEFT));
        assertFalse(page.picker.showsCoats());
        assertEquals(List.of("Turtle", "Wolf"), page.names());
        assertTrue(page.press(GLFW.GLFW_KEY_ENTER), "the keys are not on the animal left");
        assertTrue(page.picker.showsCoats());
    }

    @Test
    void aClickOnTheBackMarkOrTheNameAfterItBringsTheAnimalsBack() {
        Page page = new Page(baseOnly(), wolves());
        page.picker.place(EditLayout.panelBox(), ContrastLevel.STANDARD);
        page.picker.open(new AnimalPicker.ForNewDonor(), page.genome, page.donors(), 0, FONT);
        int left = EditLayout.panelBox().left() + page.picker.slideOffset(0);
        int y = EditLayout.panelBox().top() + 7;
        for (int x : new int[] {6, 20}) {
            page.picker.openCoats(EntityTypes.WOLF);
            assertFalse(page.click(left + x, y + 8), "a click under the title went back");
            assertTrue(page.picker.showsCoats());

            assertTrue(page.click(left + x, y));

            assertFalse(page.picker.showsCoats());
            assertTrue(page.picker.isOpen());
        }
        assertFalse(page.click(left + 6, y), "the title of the animals takes a click");
    }

    @Test
    void theRowOfCoatsShowsTheMarkThatOpensIt() {
        AnimalPicker.Row row =
                new AnimalPicker.Row(
                        find(
                                AnimalPicker.choices(
                                        new AnimalPicker.ForNewDonor(), baseOnly(), wolves()),
                                EntityTypes.WOLF));

        row.fit(text -> text.length());

        assertTrue(row.shownDetail().getString().endsWith(" >"));
        assertNull(row.cutText());
    }

    /**
     * Below the colour gene a swatch colour needs its donor: the next coat takes the swatch colour
     * of the coat before it along, so the server's check passes the pick.
     */
    @Test
    void anotherCoatIsNotRefusedForTheAppliedSwatchOfTheCoatBefore() {
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.WOLF,
                        new GeneData(
                                Map.of(Genes.byName("speed"), 25.0),
                                Map.of(
                                        "rusty", List.of(0x6E3F30),
                                        "black", List.of(0x39363C)))));
        AnimalPicker.Pool pool = wolves();
        VariantLayer layer = VariantLayer.ownSet("base");
        DinoData stored =
                withDonor(wolf(RUSTY), 20)
                        .withLayerColours(Map.of(layer, LayerColour.of(0x6E3F30)));
        EditModel model = modelOf(stored, pool);
        assertEquals(EditVerdict.OK, model.verdict(), "the swatch was not allowed at the start");
        AnimalPicker.Target swap = new AnimalPicker.ForSwap(wolf(RUSTY));
        AnimalPicker.Choice black = new DonorChoices(pool).coats(swap, EntityTypes.WOLF).get(1);

        DinoData next =
                DonorChoices.pickWithItsColours(
                        swap, model, black, genome -> modelOf(genome, pool));

        assertEquals(Map.of(wolf(BLACK), 20.0), next.getEntityPercentages());
        assertTrue(modelOf(next, pool).isSendable(stored), "the check refuses the next coat");
    }

    @Test
    void aLongTitleIsCutBeforeTheCloseMark() {
        ToIntFunction<String> sixPixels = text -> 6 * text.length();
        Component title = Component.literal("Swap Tyrannosaurus");

        Component fitted = AnimalPicker.fitTitle(title, AnimalPicker.TITLE_ROOM, sixPixels);

        assertTrue(
                sixPixels.applyAsInt(fitted.getString()) <= AnimalPicker.TITLE_ROOM,
                "the title reaches the close mark: " + fitted.getString());
        assertTrue(fitted.getString().endsWith("\u2026"));
        Component pick = Component.literal("Pick a donor");
        assertEquals(pick, AnimalPicker.fitTitle(pick, AnimalPicker.TITLE_ROOM, sixPixels));
    }

    @Test
    void theListShowsWholeRowsOnly() {
        int rowRoom = AnimalPicker.LIST_HEIGHT - AnimalPicker.ROOM;

        assertEquals(6, rowRoom / AnimalPicker.PITCH, "the list does not show six rows");
        assertEquals(
                0, rowRoom % AnimalPicker.PITCH, "part of a row shows at the bottom of the list");
    }

    // Helpers.

    static AnimalPicker.Pool pool() {
        return poolOf(
                drive(
                        dna(EntityTypes.HORSE, 0.6),
                        dna(EntityTypes.DONKEY, 0.4),
                        dna(EntityTypes.TURTLE, 1.0),
                        dna(EntityTypes.WOLF, 1.0),
                        dna(EntityTypes.PIG, 0.5),
                        dna(EntityTypes.BAT, 0.3)),
                AnimalPickerTest::isStandIn);
    }

    /** The base at 60 % with the samples of one test. */
    private static AnimalPicker.Pool coatPool(DNAData... samples) {
        DriveData drive = drive(samples).withSample(dna(EntityTypes.HORSE, 0.6));
        return poolOf(drive, AnimalPickerTest::isStandIn);
    }

    /** A turtle and three coats of the wolf. */
    private static AnimalPicker.Pool wolves() {
        return coatPool(
                dna(EntityTypes.TURTLE, 1.0),
                dna(EntityTypes.WOLF, RUSTY, 1.0),
                dna(EntityTypes.WOLF, ASHEN, 1.0),
                dna(EntityTypes.WOLF, BLACK, 0.5));
    }

    /** The horse as a donor: only the donkey stands in as a dinosaur. */
    private static AnimalPicker.Pool horsePool(DNAData... samples) {
        return poolOf(drive(samples), type -> type == EntityTypes.DONKEY);
    }

    private static boolean isStandIn(EntityType<?> type) {
        return type == EntityTypes.HORSE || type == EntityTypes.DONKEY;
    }

    private static AnimalPicker.Pool poolOf(DriveData drive, Predicate<EntityType<?>> isDinosaur) {
        return new AnimalPicker.Pool(
                drive,
                GeneTable.current(),
                isDinosaur,
                GATES,
                donor -> donor.variant() == null ? GREY : swatchOf(donor.variant()));
    }

    private static DriveData drive(DNAData... samples) {
        DriveData drive = DriveData.EMPTY.withId(DRIVE_ID);
        for (DNAData sample : samples) {
            drive = drive.withSample(sample);
        }
        return drive;
    }

    /** A swatch that only this variant has. */
    private static ColourSwatch swatchOf(String variant) {
        int colour = ARGB.opaque(variant.hashCode());
        return new ColourSwatch(colour, colour, colour);
    }

    private static EditModel modelOf(DinoData candidate, AnimalPicker.Pool pool) {
        return EditModel.of(
                candidate,
                new EditModel.Sources(
                        pool.drive(),
                        pool.table(),
                        GATES,
                        RiskCoefficients.DEFAULTS,
                        DINOSAUR,
                        pool.colours()));
    }

    private static List<String> names(List<AnimalPicker.Choice> choices) {
        return choices.stream().map(choice -> choice.name().getString()).toList();
    }

    private static DinoData.EntityInfo wolf(String variant) {
        return new DinoData.EntityInfo(EntityTypes.WOLF, variant);
    }

    private static DinoData withDonor(DinoData.EntityInfo donor, int share) {
        return EditModel.withDonorShare(baseOnly(), donor, share, GATES);
    }

    private static DinoData donkeyOnly() {
        DinoData genome = baseOnly();
        genome.setBaseDino(EntityTypes.DONKEY);
        return genome;
    }

    /**
     * The advances of the game's font for the names of the animals. A unit test has no language
     * file, so the key of "3 coats" stands for its text.
     */
    private static final class GameWidths extends Font {
        GameWidths() {
            super(null);
        }

        @Override
        public int width(String text) {
            return text.replace(COATS_TEXT, "3 coats")
                    .chars()
                    .map(letter ->
                            switch (letter) {
                                case 'i' -> 2;
                                case 'l' -> 3;
                                case ' ', 't', 'I' -> 4;
                                case 'f', 'k', '>' -> 5;
                                default -> 6;
                            })
                    .sum();
        }

        @Override
        public int width(FormattedText text) {
            return width(text.getString());
        }
    }

    /** The page's side of an open picker: a pick changes the genome, and the picker follows it. */
    private static final class Page {
        private final AnimalPicker picker =
                new AnimalPicker(this::pick, () -> this.letGoes++, () -> {});
        private Font font = FONT;
        private AnimalPicker.Pool pool;
        private DinoData genome;
        private @Nullable Component added;
        private int letGoes;

        Page(DinoData genome, AnimalPicker.Pool pool) {
            this.genome = genome;
            this.pool = pool;
        }

        private void pick(AnimalPicker.Choice choice) {
            AnimalPicker.Target target = this.picker.target();
            assertTrue(this.picker.showsCoats(), "a pick of an animal closes the picker");
            DinoData next =
                    this.picker.take(
                            choice,
                            modelOf(this.genome, this.pool),
                            genome -> modelOf(genome, this.pool));
            this.added = DonorChoices.addedName(target, choice);
            if (next != null) {
                this.genome = next;
                follow();
            }
        }

        DonorChoices donors() {
            return new DonorChoices(this.pool);
        }

        void follow() {
            this.picker.follow(this.genome, donors(), this.font);
        }

        void click(String name) {
            for (AnimalPicker.Row row : this.picker.rows()) {
                if (row.name().getString().equals(name)) {
                    this.picker.clickRow(row);
                    return;
                }
            }
            throw new AssertionError("no row " + name + " in " + names());
        }

        /** Clicks above the list; a click on the list would ask the game for its sound. */
        boolean click(int x, int y) {
            MouseButtonInfo button = new MouseButtonInfo(GLFW.GLFW_MOUSE_BUTTON_LEFT, 0);
            return this.picker.mouseClicked(new MouseButtonEvent(x, y, button), false);
        }

        boolean press(int key) {
            return this.picker.keyPressed(new KeyEvent(key, 0, 0));
        }

        List<String> names() {
            return AnimalPickerTest.names(choices());
        }

        List<String> chosen() {
            return AnimalPickerTest.names(
                    choices().stream()
                            .filter(choice -> choice.state() == AnimalPicker.State.CHOSEN)
                            .toList());
        }

        private List<AnimalPicker.Choice> choices() {
            return this.picker.rows().stream().map(AnimalPicker.Row::choice).toList();
        }

        String narration() {
            StringBuilder spoken = new StringBuilder();
            this.picker.updateNarration(
                    new NarrationElementOutput() {
                        @Override
                        public void add(NarratedElementType type, NarrationThunk<?> contents) {
                            contents.getText(text -> spoken.append(text).append('\n'));
                        }

                        @Override
                        public NarrationElementOutput nest() {
                            return this;
                        }
                    });
            return spoken.toString();
        }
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

    private static DNAData dna(EntityType<?> type, double fraction) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setDnaPercentage(fraction);
        return sample;
    }
}
