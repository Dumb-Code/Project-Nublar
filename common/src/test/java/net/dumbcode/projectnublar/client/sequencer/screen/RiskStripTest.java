package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditContext;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.GenomeRisk;
import net.dumbcode.projectnublar.api.dinosaur.Risk;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneGroup;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The risk strip of the Edit tab and the risk line of the Synthesis tab (F1.5 Task 18): the bar's
 * fill, and texts that hold chances only and never name a behaviour.
 */
class RiskStripTest {
    private static final int BAR = 28;
    private static final Genes.Gene IMMUNITY =
            new Genes.Gene("immunity", GeneGroup.BREEDING_SURVIVAL, GeneKind.NUMBER);

    /** The loaded gene data before a test, so that the next test class finds them again. */
    private Map<EntityType<?>, GeneData> loadedBefore;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** Only the turtle gives Immunity. */
    @BeforeEach
    void publishTheTestTable() {
        this.loadedBefore = GeneTable.loaded().animals();
        GeneTable.publishLoaded(
                Map.of(EntityTypes.TURTLE, new GeneData(Map.of(IMMUNITY, 0.5), Map.of())));
    }

    @AfterEach
    void putTheLoadedAnimalsBack() {
        GeneTable.publishLoaded(this.loadedBefore);
    }

    @Test
    void theBarIsEmptyAtZeroPartFilledAtThirteenAndFullAtOneHundredPercent() {
        assertEquals(0, RiskStrip.fillWidth(0.0, BAR));
        assertEquals(12, RiskStrip.fillWidth(0.13, BAR), "the mock-up's bar is full at 30%");
        assertEquals(BAR, RiskStrip.fillWidth(1.0, BAR));
        assertEquals(BAR, RiskStrip.fillWidth(0.30, BAR));
    }

    /**
     * The "PN" corner piece starts at x 325 of the wide frame. The widths are those of the game's
     * font, whose last column is empty: 24 for "100%", 18 for "10%", 12 for "3%", 66 for the label.
     */
    @Test
    void theOddBehaviourPercentEndsFourPixelsBeforeTheCornerPiece() {
        ScreenRectangle strip = EditLayout.riskStrip();
        for (int width : new int[] {12, 18, 24}) {
            int percent = RiskStrip.oddPercentX(strip.width(), width);
            int inkRight = strip.left() + percent + width - 1;
            assertTrue(325 - inkRight >= 4, width + " px ends at " + inkRight);
            assertTrue(RiskStrip.oddBarX(percent) + 10 <= percent - 2, "the bar is covered");
            assertTrue(RiskStrip.oddBarX(percent) >= 113 + 66 + 1, "the label is covered");
        }
        int twoDigits = RiskStrip.oddPercentX(strip.width(), 18);
        assertEquals(187, RiskStrip.oddBarX(twoDigits), "the bar keeps its place up to 99%");
    }

    @Test
    void inTheNarrowFrameTheOddBehaviourPercentKeepsItsPlace() {
        int percent = RiskStrip.oddPercentX(EditLayout.forFrame(true).risk.width(), 24);

        assertEquals(200, percent);
        assertEquals(187, RiskStrip.oddBarX(percent));
    }

    @Test
    void theTextsHoldNumbersOnly() {
        Risk risk = new Risk(0.13, 0.03, 0.2);

        assertEquals(Component.literal("13%"), RiskStrip.percentText(risk.failureChance()));
        assertEquals(Component.literal("3%"), RiskStrip.percentText(risk.abnormalChance()));
        DinoData male = new DinoData().withGenderChoice(GenderChoice.MALE, true);
        List<Component> summary = RiskStrip.summary(risk, male, EditGates.DEFAULTS);
        List<Component> texts = new ArrayList<>(summary);
        texts.add(RiskStrip.tradeOffText(risk, RiskCoefficients.DEFAULTS));
        texts.add(RiskStrip.narration(risk));
        assertEquals(
                Component.translatable(RiskStrip.TRADE_OFF_KEY, 20, 10),
                RiskStrip.tradeOffText(risk, RiskCoefficients.DEFAULTS));
        assertEquals(
                List.of(
                        Component.translatable(
                                RiskStrip.SUMMARY_KEY,
                                13,
                                Component.translatable(RiskStrip.GENDER_KEY + "male"))),
                summary);
        for (Component text : texts) {
            assertNamesNoBehaviour(text);
        }
    }

    /**
     * The Synthesis tab says that a Male is not sure, with the words of the gene control: "Risk
     * 13%" and under it "Male, 30% random" (D906). Random and a sure Male stay on the one line.
     */
    @Test
    void theSynthesisLineSaysThatAPickIsNotSure() {
        Risk risk = new Risk(0.13, 0.03, 0.2);
        DinoData unsure = new DinoData().withGenderChoice(GenderChoice.MALE, false);

        List<Component> lines = RiskStrip.summary(risk, unsure, EditGates.DEFAULTS);

        assertEquals(
                List.of(
                        Component.translatable(RiskStrip.SUMMARY_RISK_KEY, 13),
                        Component.translatable(RiskStrip.GENDER_KEY + "male")
                                .append(", ")
                                .append(Component.translatable(GeneGrid.KEY + "unsure", 30))),
                lines);
        assertEquals(1, RiskStrip.summary(risk, new DinoData(), EditGates.DEFAULTS).size());
        for (Component line : lines) {
            assertNamesNoBehaviour(line);
        }
    }

    /**
     * The Synthesis tab shows what Begin prints: on a drive that refuses the stored edits the line
     * is the one of the clean genome, and the stored edits stay. With the drive that allows them it
     * is their own line.
     */
    @Test
    void theSynthesisLineIsOfTheCleanGenomeWhenTheDriveRefusesTheEdits() {
        DinoData stored = DefaultBase.cleanGenome(EntityTypes.HORSE);
        stored.setGeneValue(IMMUNITY, 5);
        DinoData before = stored.copy();
        DriveData weak = drive(Map.of(EntityTypes.HORSE, 0.5, EntityTypes.TURTLE, 1.0));
        DriveData full = drive(Map.of(EntityTypes.HORSE, 1.0, EntityTypes.TURTLE, 1.0));

        DinoData ofWeak = genomeOfBegin(stored, weak, null);
        DinoData ofFull = genomeOfBegin(stored, full, null);

        List<Component> cleanLine = line(DefaultBase.cleanGenome(EntityTypes.HORSE));
        assertEquals(cleanLine, line(ofWeak));
        assertSame(stored, ofFull);
        assertNotEquals(cleanLine, line(ofFull), "the line of the edit");
        assertEquals(before, stored, "the stored genome");
    }

    /** Edits belong to their drive: with another one in the slot the line is of a clean genome. */
    @Test
    void theSynthesisLineOfAnotherDriveIsOfTheCleanGenome() {
        UUID first = new UUID(0L, 1L);
        DinoData stored = DefaultBase.cleanGenome(EntityTypes.HORSE);
        stored.setGeneValue(IMMUNITY, 5);
        stored = stored.withSourceDrive(first);
        DriveData full = drive(Map.of(EntityTypes.HORSE, 1.0, EntityTypes.TURTLE, 1.0));

        assertSame(stored, genomeOfBegin(stored, full.withId(first), null));
        assertEquals(
                DefaultBase.cleanGenome(EntityTypes.HORSE),
                genomeOfBegin(stored, full.withId(new UUID(0L, 2L)), null));
        assertEquals(
                DefaultBase.cleanGenome(EntityTypes.HORSE),
                genomeOfBegin(stored, EditModel.Sources.NEW_DRIVE, null),
                "a new drive with no data");
        assertEquals(stored, genomeOfBegin(stored, DriveData.EMPTY, null), "an empty slot");
    }

    /**
     * Edits of another drive with too little DNA of their base: Begin takes the drive's own
     * dinosaur, the one that the Sequence tab selects first. The base stays when the drive can make
     * no dinosaur.
     */
    @Test
    void theSynthesisLineOfADriveWithoutTheBaseIsOfItsOwnDinosaur() {
        DinoData stored =
                DefaultBase.cleanGenome(EntityTypes.HORSE).withSourceDrive(new UUID(0L, 1L));
        UUID second = new UUID(0L, 2L);
        DriveData donkeys = drive(Map.of(EntityTypes.DONKEY, 1.0, EntityTypes.HORSE, 0.4));
        DriveData none = drive(Map.of(EntityTypes.DONKEY, 0.4, EntityTypes.HORSE, 0.4));

        assertEquals(
                DefaultBase.cleanGenome(EntityTypes.DONKEY),
                genomeOfBegin(stored, donkeys.withId(second), EntityTypes.HORSE));
        assertEquals(
                DefaultBase.cleanGenome(EntityTypes.HORSE),
                genomeOfBegin(stored, none.withId(second), EntityTypes.DONKEY));
        assertSame(stored, genomeOfBegin(stored, donkeys.withId(new UUID(0L, 1L)), null));
        // With a clone threshold of 0 Begin still asks for some DNA of the base.
        DriveData little = drive(Map.of(EntityTypes.DONKEY, 0.01)).withId(second);
        assertEquals(
                DefaultBase.cleanGenome(EntityTypes.DONKEY),
                genomeOfBegin(stored, little, null, withCloneThreshold(0)));
    }

    /**
     * A stored mix with less base than the least share (D919), such as one of an older version: the
     * Edit tab shows its donors cut to the share, Begin prints it so, and the line gives its risk.
     */
    @Test
    void theSynthesisLineIsOfAMixBelowTheFloorCutToIt() {
        DinoData stored = mixOf(EntityTypes.TURTLE, 40);
        DinoData before = stored.copy();
        DriveData full = drive(Map.of(EntityTypes.HORSE, 1.0, EntityTypes.TURTLE, 1.0));

        DinoData printed = genomeOfBegin(stored, full, null);

        assertEquals(mixOf(EntityTypes.TURTLE, 50), printed);
        assertEquals(
                List.of(
                        Component.translatable(
                                RiskStrip.SUMMARY_KEY,
                                25,
                                Component.translatable(RiskStrip.GENDER_KEY + "random"))),
                line(printed));
        assertEquals(before, stored, "the stored genome");
    }

    /**
     * Edit data with no dinosaur base: Begin takes the drive's default base first, so the line is
     * the one of its clean genome, of the picked dinosaur when the drive holds enough of it. With
     * no such dinosaur there is no line. Begin needs some DNA of it also with a threshold of 0.
     */
    @Test
    void withNoBaseTheSynthesisLineIsOfTheDrivesDefaultBase() {
        DinoData stored = DefaultBase.cleanGenome(EntityTypes.PIG);
        DinoData before = stored.copy();
        DriveData both = drive(Map.of(EntityTypes.DONKEY, 1.0, EntityTypes.HORSE, 1.0));
        DriveData fewHorse = drive(Map.of(EntityTypes.DONKEY, 1.0, EntityTypes.HORSE, 0.3));

        DinoData donkey = DefaultBase.cleanGenome(EntityTypes.DONKEY);
        DinoData horse = DefaultBase.cleanGenome(EntityTypes.HORSE);
        assertEquals(donkey, genomeOfBegin(stored, both, null), "the first by id");
        assertEquals(horse, genomeOfBegin(stored, both, EntityTypes.HORSE), "the pick");
        assertEquals(donkey, genomeOfBegin(stored, fewHorse, EntityTypes.HORSE), "a weak pick");
        assertEquals(donkey, genomeOfBegin(new DinoData(), both, null), "a genome with no base");

        assertNull(genomeOfBegin(stored, drive(Map.of(EntityTypes.HORSE, 0.3)), null));
        assertNull(genomeOfBegin(stored, drive(Map.of(EntityTypes.PIG, 1.0)), null));
        assertNull(genomeOfBegin(stored, DriveData.EMPTY, null), "an empty slot");
        EditGates free = withCloneThreshold(0);
        DriveData little = drive(Map.of(EntityTypes.HORSE, 0.01));
        DriveData none = drive(Map.of(EntityTypes.HORSE, 0.0));
        assertEquals(horse, genomeOfBegin(stored, little, null, free), "a little DNA");
        assertNull(genomeOfBegin(stored, none, null, free), "a species with no DNA");
        assertEquals(before, stored, "the stored genome");
    }

    /**
     * The line is made again only for other content: a sync after a dye on the Sequencer gives an
     * equal genome and an equal drive in new objects.
     */
    @Test
    void theSynthesisLineIsMadeAgainOnlyForOtherContent() {
        RiskStrip.SummaryLine line = new RiskStrip.SummaryLine();
        DinoData stored = halfOf(EntityTypes.TURTLE);
        DriveData full = drive(Map.of(EntityTypes.HORSE, 1.0));

        assertTrue(line.hasNewSources(stored, full, null), "the first frame");
        assertFalse(line.hasNewSources(stored, full, null), "the same objects");
        DriveData equalDrive = drive(Map.of(EntityTypes.HORSE, 1.0));
        assertFalse(line.hasNewSources(stored.copy(), equalDrive, null), "equal objects");

        DinoData other = halfOf(EntityTypes.PIG);
        assertTrue(line.hasNewSources(other, full, null), "another genome");
        DriveData weak = drive(Map.of(EntityTypes.HORSE, 0.5));
        assertTrue(line.hasNewSources(other, weak, null), "another drive");
        assertTrue(line.hasNewSources(other, weak, EntityTypes.HORSE), "another pick");
        assertFalse(line.hasNewSources(other.copy(), weak, EntityTypes.HORSE), "no change");
    }

    private static @Nullable DinoData genomeOfBegin(
            DinoData stored, DriveData drive, @Nullable EntityType<?> picked) {
        return genomeOfBegin(stored, drive, picked, EditGates.DEFAULTS);
    }

    /** The line's genome on a drive. The horse and the donkey stand in for dinosaurs. */
    private static @Nullable DinoData genomeOfBegin(
            DinoData stored, DriveData drive, @Nullable EntityType<?> picked, EditGates gates) {
        BaseSpecies dinosaur =
                new BaseSpecies(true, false, false, List.of(VariantLayer.OWN_SET), List.of());
        return RiskStrip.SummaryLine.genomeOfBegin(
                stored,
                picked,
                base -> {
                    boolean isOne = base == EntityTypes.HORSE || base == EntityTypes.DONKEY;
                    return new EditContext(
                            drive,
                            GeneTable.current(),
                            gates,
                            isOne ? dinosaur : BaseSpecies.NOT_A_DINOSAUR);
                });
    }

    private static List<Component> line(DinoData genome) {
        return RiskStrip.summary(riskWithSafeChicken(genome), genome, EditGates.DEFAULTS);
    }

    private static EditGates withCloneThreshold(int cloneThreshold) {
        EditGates d = EditGates.DEFAULTS;
        return new EditGates(
                cloneThreshold,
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
                d.rabbitAlbinoChance());
    }

    private static DriveData drive(Map<EntityType<?>, Double> fractions) {
        DriveData drive = DriveData.EMPTY;
        for (Map.Entry<EntityType<?>, Double> entry : fractions.entrySet()) {
            DNAData sample = new DNAData();
            sample.setEntityType(entry.getKey());
            sample.setDnaPercentage(entry.getValue());
            drive = drive.withSample(sample);
        }
        return drive;
    }

    /**
     * Half chicken DNA counts as a quarter (D868): the strip, its hover text and the Synthesis line
     * show the same halved risk. A unit test has no bound entity tags, so it names the animal.
     */
    @Test
    void chickenShowsTheHalvedRisk() {
        DinoData chicken = halfOf(EntityTypes.CHICKEN);
        Risk halved = riskWithSafeChicken(chicken);
        assertEquals(Component.literal("6%"), RiskStrip.percentText(halved.failureChance()));
        assertEquals(Component.literal("3%"), RiskStrip.percentText(halved.abnormalChance()));
        assertEquals(35, tradeOffArguments(halved)[0], "the trade-off strength of half chicken");
        assertEquals(
                List.of(
                        Component.translatable(
                                RiskStrip.SUMMARY_KEY,
                                6,
                                Component.translatable(RiskStrip.GENDER_KEY + "random"))),
                RiskStrip.summary(halved, chicken, EditGates.DEFAULTS));

        Risk full = riskWithSafeChicken(halfOf(EntityTypes.WOLF));
        assertEquals(Component.literal("25%"), RiskStrip.percentText(full.failureChance()));
        assertEquals(Component.literal("10%"), RiskStrip.percentText(full.abnormalChance()));
        assertEquals(
                Component.translatable(RiskStrip.TRADE_OFF_KEY, 80, 40),
                RiskStrip.tradeOffText(full, RiskCoefficients.DEFAULTS));
    }

    /**
     * The hover text gives the trade-off strength and the smaller cost of an intelligence gain in
     * Composure: with the default weight of 0.5, "20%" and "10%"; with a weight of 1, the same
     * number twice. The weight comes from the coefficients, as the gene values read it.
     */
    @Test
    void theTradeOffTextGivesTheComposureCostOfTheWeight() {
        Risk risk = new Risk(0.13, 0.03, 0.2);
        RiskCoefficients defaults = RiskCoefficients.DEFAULTS;
        RiskCoefficients fullWeight =
                new RiskCoefficients(
                        defaults.failurePerShareSquared(),
                        defaults.failurePerEdit(),
                        defaults.abnormalPerShareSquared(),
                        defaults.abnormalPerEdit(),
                        defaults.tradeOffBase(),
                        defaults.tradeOffPerShareSquared(),
                        defaults.tradeOffPerEdit(),
                        defaults.stressThreshold(),
                        defaults.lonerGroupMax(),
                        defaults.aggressionPercent(),
                        defaults.lowRiskShareFactor(),
                        1.0);

        assertEquals(
                Component.translatable(RiskStrip.TRADE_OFF_KEY, 20, 10),
                RiskStrip.tradeOffText(risk, defaults));
        assertEquals(
                Component.translatable(RiskStrip.TRADE_OFF_KEY, 20, 20),
                RiskStrip.tradeOffText(risk, fullWeight));
    }

    /** The arguments of the hover text of {@code risk} with the default coefficients. */
    private static Object[] tradeOffArguments(Risk risk) {
        Component text = RiskStrip.tradeOffText(risk, RiskCoefficients.DEFAULTS);
        return ((TranslatableContents) text.getContents()).getArgs();
    }

    /** A genome with no edit and a donor at half of the mix. */
    private static DinoData halfOf(EntityType<?> donor) {
        return mixOf(donor, 50);
    }

    /** A genome with no edit, the base at {@code baseShare} percent and a donor with the rest. */
    private static DinoData mixOf(EntityType<?> donor, int baseShare) {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityTypes.HORSE);
        genome.setBasePercentage(baseShare);
        genome.addEntity(new DinoData.EntityInfo(donor, null), 100 - baseShare);
        return genome;
    }

    private static Risk riskWithSafeChicken(DinoData genome) {
        RiskCoefficients coefficients = RiskCoefficients.DEFAULTS;
        double share =
                GenomeRisk.riskSharePercent(
                        genome,
                        type -> type == EntityTypes.CHICKEN,
                        coefficients.lowRiskShareFactor());
        return GenomeRisk.evaluate(share, genome.editCount(), coefficients);
    }

    @Test
    void aNewChanceShowsItsNumberInTheFrameOfTheChange() {
        RiskStrip strip = new RiskStrip();
        strip.show(new Risk(0, 0, 0.2), RiskCoefficients.DEFAULTS);
        strip.step(1.0 / 60);

        strip.show(new Risk(0.13, 0.03, 0.2), RiskCoefficients.DEFAULTS);

        assertEquals(Component.literal("13%"), strip.hatchText(), "the hatch risk lags");
        assertEquals(Component.literal("3%"), strip.oddText(), "the odd behaviour chance lags");
    }

    /** A text and its arguments name no risk behaviour: only numbers and the gender choice. */
    private static void assertNamesNoBehaviour(Component text) {
        String shown = text.getString().toLowerCase(Locale.ROOT);
        for (RiskBehaviour behaviour : RiskBehaviour.values()) {
            String name = behaviour.getSerializedName().replace('_', ' ');
            assertFalse(
                    behaviour != RiskBehaviour.NONE && shown.contains(name),
                    "the text names " + behaviour + ": " + shown);
        }
        if (text.getContents() instanceof TranslatableContents translatable) {
            for (Object argument : translatable.getArgs()) {
                assertTrue(
                        argument instanceof Number || argument instanceof Component,
                        "an argument is no number: " + argument);
                if (argument instanceof Component part) {
                    assertNamesNoBehaviour(part);
                }
            }
        }
    }
}
