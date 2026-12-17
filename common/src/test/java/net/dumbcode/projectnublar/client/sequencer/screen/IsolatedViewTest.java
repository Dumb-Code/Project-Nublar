package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneGroup;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The Isolated view: what each gene needs, what the drive has of it, and how its rows fit. */
class IsolatedViewTest {
    private static final double TOLERANCE = 1e-9;
    private static final int GREY = 0xFFB2B2B2;
    private static final Genes.Gene STRENGTH =
            new Genes.Gene("strength", GeneGroup.CORE, GeneKind.NUMBER);
    private static final Genes.Gene IMMUNITY =
            new Genes.Gene("immunity", GeneGroup.BREEDING_SURVIVAL, GeneKind.NUMBER);
    private static final Genes.Gene JUMP =
            new Genes.Gene("jump", GeneGroup.BREEDING_SURVIVAL, GeneKind.NUMBER);
    private static final Genes.Gene COLOUR =
            new Genes.Gene("color", GeneGroup.LOOK, GeneKind.COLOUR);
    private static final Genes.Gene GENDER =
            new Genes.Gene("gender", GeneGroup.LOOK, GeneKind.GENDER);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    private static DriveData add(
            DriveData drive, EntityType<?> type, @Nullable String variant, double fraction) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setVariant(variant);
        sample.setDnaPercentage(fraction);
        return drive.withSample(sample);
    }

    private static List<GeneProgress.Donor> donors(EntityType<?>... species) {
        List<GeneProgress.Donor> donors = new ArrayList<>();
        for (EntityType<?> type : species) {
            donors.add(new GeneProgress.Donor(type, GREY));
        }
        return donors;
    }

    /** Three genes that animals give, the colour gene and the gene that no animal gives. */
    private static Map<Genes.Gene, List<GeneProgress.Donor>> genes() {
        Map<Genes.Gene, List<GeneProgress.Donor>> genes = new LinkedHashMap<>();
        genes.put(
                STRENGTH,
                donors(
                        EntityTypes.DONKEY,
                        EntityTypes.HOGLIN,
                        EntityTypes.PANDA,
                        EntityTypes.POLAR_BEAR));
        genes.put(IMMUNITY, donors(EntityTypes.PIG, EntityTypes.TURTLE));
        genes.put(JUMP, donors(EntityTypes.HORSE));
        genes.put(COLOUR, List.of());
        genes.put(GENDER, List.of());
        return genes;
    }

    private static List<GeneProgress> read(DriveData drive) {
        return GeneProgress.of(drive, drive, genes());
    }

    private static GeneProgress gene(List<GeneProgress> genes, Genes.Gene gene) {
        return genes.stream().filter(row -> row.gene().equals(gene)).findFirst().orElseThrow();
    }

    private static List<Boolean> squares(GeneProgress gene) {
        return gene.needs().stream().map(GeneProgress.Need::isFull).toList();
    }

    @Test
    void aGeneHasOneSquareForEachAnimalAndACount() {
        DriveData drive = add(DriveData.EMPTY, EntityTypes.HOGLIN, null, 1.0);
        drive = add(drive, EntityTypes.POLAR_BEAR, null, 1.0);
        drive = add(drive, EntityTypes.PANDA, null, 0.999);

        GeneProgress strength = gene(read(drive), STRENGTH);

        assertEquals(List.of(false, true, false, true), squares(strength));
        assertEquals("2/4", strength.countText());
        assertFalse(strength.isIsolated());
    }

    @Test
    void aGeneIsIsolatedWhenEveryAnimalIsFull() {
        DriveData drive = add(DriveData.EMPTY, EntityTypes.PIG, null, 1.0);
        assertFalse(gene(read(drive), IMMUNITY).isIsolated());

        GeneProgress immunity = gene(read(add(drive, EntityTypes.TURTLE, null, 1.0)), IMMUNITY);

        assertTrue(immunity.isIsolated());
        assertEquals("2/2", immunity.countText());
        assertNull(immunity.next());
    }

    /** Two parrots at 100 % are one full animal: they do not fill the square of the turtle. */
    @Test
    void theVariantsOfAnAnimalFillOneSquareAtMost() {
        Map<Genes.Gene, List<GeneProgress.Donor>> genes =
                Map.of(IMMUNITY, donors(EntityTypes.PARROT, EntityTypes.TURTLE));
        DriveData drive = add(DriveData.EMPTY, EntityTypes.PARROT, "blue", 1.0);
        drive = add(drive, EntityTypes.PARROT, "green", 1.0);

        GeneProgress immunity = GeneProgress.of(drive, drive, genes).getFirst();

        assertEquals(List.of(true, false), squares(immunity));
        assertEquals(DriveData.FULL_HUNDREDTHS, immunity.needs().getFirst().hundredths());
        assertFalse(immunity.isIsolated());

        drive = add(DriveData.EMPTY, EntityTypes.PARROT, "blue", 0.6);
        drive = add(drive, EntityTypes.PARROT, "green", 0.3);
        immunity = GeneProgress.of(drive, drive, genes).getFirst();
        assertEquals(9_000, immunity.needs().getFirst().hundredths());
    }

    @Test
    void theNextStepIsTheAnimalNearestToFull() {
        DriveData drive = add(DriveData.EMPTY, EntityTypes.DONKEY, null, 0.2);
        drive = add(drive, EntityTypes.HOGLIN, null, 1.0);
        drive = add(drive, EntityTypes.PANDA, null, 0.94);

        GeneProgress.Need next = gene(read(drive), STRENGTH).next();

        assertNotNull(next);
        assertEquals("Panda", next.name().getString());
        GeneProgress.Need first = gene(read(DriveData.EMPTY), STRENGTH).next();
        assertNotNull(first);
        assertEquals("Donkey", first.name().getString(), "the first of equal animals");
    }

    /** The shipped data has 19 genes that an animal gives: "4 of 19 isolated". */
    @Test
    void theChipCountsTheGenesThatAnAnimalGives() {
        DriveData drive = add(DriveData.EMPTY, EntityTypes.PIG, null, 1.0);
        drive = add(drive, EntityTypes.TURTLE, null, 1.0);
        drive = add(drive, EntityTypes.HORSE, null, 1.0);

        GeneProgress.Count count = GeneProgress.count(read(drive));

        assertEquals(2, count.isolated());
        assertEquals(3, count.total(), "not colour and not gender");
    }

    /**
     * Every number gene of the registry counts once an animal gives it, the five new ones and
     * agility too; the colour gene and gender do not count.
     */
    @Test
    void theChipCountsTheNumberGenesOfTheRegistry() {
        Map<Genes.Gene, List<GeneProgress.Donor>> genes = new LinkedHashMap<>();
        for (Genes.Gene gene : GeneInit.getList()) {
            genes.put(gene, gene.kind() == GeneKind.NUMBER ? donors(EntityTypes.PIG) : List.of());
        }
        DriveData drive = add(DriveData.EMPTY, EntityTypes.PIG, null, 1.0);

        GeneProgress.Count count = GeneProgress.count(GeneProgress.of(drive, drive, genes));

        assertEquals(25, genes.size(), "20 genes, the four of Task 2 and agility");
        assertEquals(new GeneProgress.Count(23, 23), count, "not colour and not gender");
    }

    @Test
    void theChipOfTheViewCountsWhenNoRunAndNoFaultShows() {
        assertEquals(
                SequenceTabRules.Chip.ISOLATED,
                SequenceTabRules.isolatedViewChip(SequenceTabRules.Chip.DONE));
        assertEquals(
                SequenceTabRules.Chip.ISOLATED,
                SequenceTabRules.isolatedViewChip(SequenceTabRules.Chip.INSERT_SAMPLE));
        for (SequenceTabRules.Chip kept :
                List.of(
                        SequenceTabRules.Chip.INSERT_DRIVE,
                        SequenceTabRules.Chip.COLLECT_LEFTOVER,
                        SequenceTabRules.Chip.SEQUENCING,
                        SequenceTabRules.Chip.FAULT)) {
            assertEquals(kept, SequenceTabRules.isolatedViewChip(kept));
        }
    }

    @Test
    void theColourGeneHasASquareForEachFishColour() {
        DriveData drive =
                DriveData.CODEC
                        .parse(
                                JsonOps.INSTANCE,
                                JsonParser.parseString(
                                        "{\"fish_colours\": [\"red\", \"white\", \"blue\"]}"))
                        .getOrThrow();

        GeneProgress colour = gene(read(drive), COLOUR);

        assertEquals(15, colour.needs().size());
        assertEquals("3/15", colour.countText());
        assertTrue(colour.needs().getFirst().isFull(), "white is the first colour");
        assertFalse(colour.isIsolated());
    }

    @Test
    void aGeneWithNoDonorIsLockedWithNoSquares() {
        GeneProgress gender = gene(read(DriveData.EMPTY), GENDER);

        assertEquals(List.of(), gender.needs());
        assertEquals("", gender.countText());
        assertFalse(gender.isIsolated());
        assertNull(gender.next());
    }

    @Test
    void aRunFillsTheAnimalOfItsSample() {
        DriveData drive = add(DriveData.EMPTY, EntityTypes.TURTLE, null, 0.7);
        DriveData after = add(drive, EntityTypes.TURTLE, null, 0.2);

        List<GeneProgress.Need> needs =
                gene(GeneProgress.of(drive, after, genes()), IMMUNITY).needs();

        assertFalse(needs.getFirst().growsInRun(), "the sample is not of a pig");
        assertTrue(needs.getLast().growsInRun());
        assertEquals(70, needs.getLast().percentAt(0), TOLERANCE);
        assertEquals(80, needs.getLast().percentAt(0.5), TOLERANCE);
        assertEquals(90, needs.getLast().percentAt(1), TOLERANCE);
    }

    @Test
    void aRunThatFillsTheLastAnimalIsolatesTheGene() {
        DriveData before = add(DriveData.EMPTY, EntityTypes.PIG, null, 1.0);
        DriveData after = add(before, EntityTypes.TURTLE, null, 1.0);

        assertEquals(
                List.of(IMMUNITY),
                GeneProgress.newlyIsolated(read(before), read(after)).stream()
                        .map(GeneProgress::gene)
                        .toList());
        assertEquals(List.of(), GeneProgress.newlyIsolated(read(after), read(after)));
    }

    /** The end of a run shows 100 % only when the drive has it: the run can still wait for room. */
    @Test
    void aRunShowsOneHundredPercentOnlyWhenTheDriveHasIt() {
        PercentBar bar = new PercentBar(70, false);
        bar.set(100, false);
        bar.step(1, true);
        assertEquals("99%", bar.text().getString());
        assertFalse(bar.isFull());

        bar.set(100, true);
        bar.step(1, false);
        assertEquals("100%", bar.text().getString());
        assertTrue(bar.isFull());
    }

    @Test
    void theSwatchIsTheFirstBaseColour() {
        GeneData turtle = new GeneData(Map.of(), Map.of("base", List.of(0xBFB37F, 0x28340A)));
        GeneData parrot = new GeneData(Map.of(), Map.of("blue", List.of(0x112DEC, 0xE8C100)));
        GeneData cow = new GeneData(Map.of(), Map.of("base", List.of()));

        assertEquals(0xFFBFB37F, IsolatedView.swatch(turtle));
        assertEquals(0xFF112DEC, IsolatedView.swatch(parrot), "its coats have no base colour");
        assertEquals(SequencerWidgetLooks.HIGHLIGHT, IsolatedView.swatch(cow));
        assertEquals(SequencerWidgetLooks.HIGHLIGHT, IsolatedView.swatch(null));
    }

    /** A bat is nearly black, as the card: its bar gets the brightness of the mock-up's cow. */
    @Test
    void aDarkAnimalHasAColourThatShowsOnTheCard() {
        GeneData bat = new GeneData(Map.of(), Map.of("base", List.of(0x1C1912)));

        int swatch = IsolatedView.swatch(bat);

        assertEquals(0xFF, ARGB.alpha(swatch));
        assertEquals(0x5E, ARGB.red(swatch), 1);
        assertEquals(0x5E * 0x19 / 0x1C, ARGB.green(swatch), 2, "the hue stays");
        assertEquals(0x5E * 0x12 / 0x1C, ARGB.blue(swatch), 2, "the hue stays");
    }

    /** The wide frame draws five squares in a line, and six when three lines need them. */
    @Test
    void theSquaresOfEveryGeneStayBetweenTheNameAndTheCount() {
        for (int squares = 1; squares <= GeneRow.Places.WIDE.maxSquares; squares++) {
            int countWidth = squares < 10 ? 17 : 29;
            int lastX = GeneRow.SquareGrid.lastX(squares, countWidth, GeneRow.Places.WIDE);
            int columns = GeneRow.SquareGrid.columns(squares, GeneRow.Places.WIDE);

            int lines = Math.ceilDiv(squares, columns);
            int right = lastX + (columns - 1) * GeneRow.squarePitch(lines) + 4;
            assertTrue(right < 139 - countWidth, squares + " squares end at " + right);
            assertTrue(lines <= 3, squares + " squares in " + lines + " lines");
            assertTrue(columns <= (squares <= 15 ? 5 : 6), squares + " in " + columns);
            assertTrue(lastX >= 76, squares + " squares start at " + lastX);
            if (squares <= 5) {
                assertEquals(82, lastX, "the mock-up's place");
                assertEquals(squares, columns, "one line");
            }
        }
        assertEquals(5, GeneRow.SquareGrid.columns(10, GeneRow.Places.WIDE), "two lines of 5");
        assertEquals(5, GeneRow.SquareGrid.columns(15, GeneRow.Places.WIDE), "three lines of 5");
        assertEquals(6, GeneRow.SquareGrid.columns(16, GeneRow.Places.WIDE), "Speed");
        assertEquals(76, GeneRow.SquareGrid.lastX(16, 30, GeneRow.Places.WIDE), "Speed");
        assertEquals(0, GeneRow.SquareGrid.columns(19, GeneRow.Places.WIDE), "only the count");
        assertEquals(0, GeneRow.SquareGrid.columns(0, GeneRow.Places.WIDE));
    }

    @Test
    void theNarrowFrameKeepsItsTwoLinesOfSquares() {
        assertEquals(6, GeneRow.SquareGrid.columns(6, GeneRow.Places.NARROW), "one line");
        assertEquals(8, GeneRow.SquareGrid.columns(15, GeneRow.Places.NARROW));
        assertEquals(10, GeneRow.SquareGrid.columns(20, GeneRow.Places.NARROW));
        assertEquals(0, GeneRow.SquareGrid.columns(21, GeneRow.Places.NARROW));
    }

    /** A row is 15 px high and a square 4 px: three lines have 1 px between them. */
    @Test
    void everyLineOfSquaresStaysInsideTheRow() {
        for (int lines = 1; lines <= 3; lines++) {
            assertTrue(GeneRow.squareY(0, lines) >= 1, lines + " lines start too high");
            assertTrue(GeneRow.squareY(lines - 1, lines) + 4 <= 15, lines + " lines end too low");
            for (int line = 1; line < lines; line++) {
                int gap = GeneRow.squareY(line, lines) - GeneRow.squareY(line - 1, lines) - 4;
                assertTrue(gap >= 1, "two lines touch in a grid of " + lines);
            }
        }
    }

    /**
     * The lead's note on 0.0.33: the squares of the rows do not line up. The gene with the most
     * squares sets the edge of them all, also after new DNA and a change of the frame.
     */
    @Test
    void theSquaresOfEveryRowStartAtTheSameX() {
        Genes.Gene longest =
                new Genes.Gene("underwater_capacity", GeneGroup.BREEDING_SURVIVAL, GeneKind.NUMBER);
        Map<Genes.Gene, List<GeneProgress.Donor>> genes = genes();
        genes.put(longest, donors(EntityTypes.PIG));
        // As many animals as Speed, the gene with the most squares.
        genes.put(JUMP, Collections.nCopies(16, new GeneProgress.Donor(EntityTypes.PIG, GREY)));
        ToIntFunction<String> sixPixels = text -> 6 * text.length();
        GeneList list = new GeneList(() -> {});

        list.show(GeneProgress.of(DriveData.EMPTY, DriveData.EMPTY, genes), sixPixels);
        assertEquals(5, rowOf(list, COLOUR).grid().columns(), "15 squares beside the 16");
        assertEquals(6, rowOf(list, JUMP).grid().columns());
        assertSquaresStartAt(139 - 30 - 4 - 29, list);
        GeneRow cut = list.rows().getLast();
        assertEquals(longest, cut.progress().gene());
        assertNotNull(cut.cutText(), "the cut name gives its whole text on hover");

        DriveData drive = add(DriveData.EMPTY, EntityTypes.PIG, null, 1.0);
        list.show(GeneProgress.of(drive, drive, genes), sixPixels);
        assertSquaresStartAt(139 - 30 - 4 - 29, list);

        list.place(0, 0, true, ContrastLevel.STANDARD, sixPixels);
        assertSquaresStartAt(162, list);
        assertNull(cut.cutText(), "the narrow frame has room for the whole name");

        genes.remove(COLOUR);
        genes.put(JUMP, donors(EntityTypes.HORSE));
        list.place(0, 0, false, ContrastLevel.STANDARD, sixPixels);
        list.show(GeneProgress.of(drive, drive, genes), sixPixels);
        assertSquaresStartAt(82, list);
    }

    private static GeneRow rowOf(GeneList list, Genes.Gene gene) {
        return list.rows().stream()
                .filter(row -> row.progress().gene().equals(gene))
                .findFirst()
                .orElseThrow();
    }

    private static void assertSquaresStartAt(int x, GeneList list) {
        for (GeneRow row : list.rows()) {
            if (row.grid().columns() > 0) {
                assertEquals(x, row.grid().x(), row.name().getString());
            }
        }
    }

    @Test
    void theRowsAreSortedByNameAndTheFirstIsSelected() {
        GeneList list = new GeneList(() -> {});
        list.show(read(DriveData.EMPTY), String::length);

        assertEquals(
                List.of("Color", "Gender", "Immunity", "Jump", "Strength"),
                list.rows().stream().map(row -> row.name().getString()).toList());
        assertSelected("Color", "0/15", list);

        list.select(list.rows().get(2));
        list.show(read(add(DriveData.EMPTY, EntityTypes.PIG, null, 1.0)), String::length);
        assertSelected("Immunity", "1/2", list);
    }

    private static void assertSelected(String name, String count, GeneList list) {
        GeneRow selected = list.selected();
        assertNotNull(selected);
        assertEquals(name, selected.name().getString());
        assertEquals(count, selected.progress().countText());
    }

    /** The four animals of Strength scroll in the card; another gene starts at its first one. */
    @Test
    void theAnimalsOfACardScrollAndStartAgainForAnotherGene() {
        List<GeneProgress> read = read(DriveData.EMPTY);
        DonorList animals = new DonorList();

        animals.show(gene(read, IMMUNITY), String::length);
        assertFalse(animals.mouseScrolled(0, 0, 0, -2), "the two animals of the mock-up fit");
        animals.show(gene(read, STRENGTH), String::length);
        assertTrue(animals.mouseScrolled(0, 0, 0, -1));
        assertEquals(15, animals.scrollTarget(), TOLERANCE);

        DriveData drive = add(DriveData.EMPTY, EntityTypes.HOGLIN, null, 0.3);
        animals.show(gene(read(drive), STRENGTH), String::length);
        assertEquals(15, animals.scrollTarget(), TOLERANCE, "new DNA keeps the place");
        animals.show(gene(read, COLOUR), String::length);
        assertEquals(0, animals.scrollTarget(), TOLERANCE);
    }

    /** The view reads each gene's animals and their colours from one gene table. */
    @Test
    void theAnimalsOfAGeneAreThoseOfTheGeneTable() {
        GeneTable before = GeneTable.loaded();
        try {
            GeneTable.publishLoaded(
                    Map.of(
                            EntityTypes.TURTLE,
                            new GeneData(Map.of(IMMUNITY, 1.2), Map.of("base", List.of(0xBFB37F))),
                            EntityTypes.PIG,
                            new GeneData(Map.of(IMMUNITY, 1.25, JUMP, 2.0), Map.of())));

            Map<Genes.Gene, List<GeneProgress.Donor>> donors =
                    IsolatedView.donors(GeneTable.loaded(), List.of(IMMUNITY, JUMP, GENDER));

            GeneProgress.Donor pig =
                    new GeneProgress.Donor(EntityTypes.PIG, SequencerWidgetLooks.HIGHLIGHT);
            GeneProgress.Donor turtle = new GeneProgress.Donor(EntityTypes.TURTLE, 0xFFBFB37F);
            assertEquals(
                    Map.of(IMMUNITY, List.of(pig, turtle), JUMP, List.of(pig), GENDER, List.of()),
                    donors);
        } finally {
            GeneTable.publishLoaded(before.animals());
        }
    }

    /** A reload takes three of the four animals away while the card shows the last ones. */
    @Test
    void aReloadWithFewerAnimalsShowsTheOnesThatStay() {
        GeneList genes = new GeneList(() -> {});
        genes.show(read(DriveData.EMPTY), String::length);
        genes.select(genes.rows().getLast());
        assertSelected("Strength", "0/4", genes);
        DonorList animals = new DonorList();
        animals.show(gene(read(DriveData.EMPTY), STRENGTH), String::length);
        assertTrue(animals.mouseScrolled(0, 0, 0, -9));

        Map<Genes.Gene, List<GeneProgress.Donor>> reloaded = genes();
        reloaded.put(STRENGTH, donors(EntityTypes.PANDA));
        List<GeneProgress> read = GeneProgress.of(DriveData.EMPTY, DriveData.EMPTY, reloaded);
        genes.show(read, String::length);
        animals.show(gene(read, STRENGTH), String::length);

        assertSelected("Strength", "0/1", genes);
        assertEquals(
                List.of("Panda"),
                animals.rows().stream().map(row -> row.name().getString()).toList());
        assertEquals(0, animals.scrollTarget(), TOLERANCE);
    }

    /** The names are the same after the reload, so the card keeps its rows and its place. */
    @Test
    void aReloadWithAnotherColourShowsItOnTheOpenCard() {
        DonorList animals = new DonorList();
        animals.show(gene(read(DriveData.EMPTY), STRENGTH), String::length);
        assertTrue(animals.mouseScrolled(0, 0, 0, -1));
        DonorRow panda = animals.rows().get(2);
        assertEquals(GREY, panda.colour());

        Map<Genes.Gene, List<GeneProgress.Donor>> reloaded = genes();
        List<GeneProgress.Donor> donors = new ArrayList<>(reloaded.get(STRENGTH));
        donors.set(2, new GeneProgress.Donor(EntityTypes.PANDA, 0xFFE4E4E4));
        reloaded.put(STRENGTH, donors);
        animals.show(
                gene(GeneProgress.of(DriveData.EMPTY, DriveData.EMPTY, reloaded), STRENGTH),
                String::length);

        assertSame(panda, animals.rows().get(2));
        assertEquals(0xFFE4E4E4, panda.colour());
        assertEquals(15, animals.scrollTarget(), TOLERANCE);
    }
}
