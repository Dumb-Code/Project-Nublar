package net.dumbcode.projectnublar.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.item.EggTooltip.EggKind;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.EntityTypes;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Egg lines from a genome, without a registered mod item or a running level. */
class EggTooltipTest {
    private static final String EGG = "tooltip.projectnublar.egg.";
    private static final String GENDER = "gui.projectnublar.sequencer.edit.gender.";
    private static final Component EGG_NAME = Component.literal("An egg");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theUnincubatedEggShowsTheIncubationFailureChance() {
        DinoData genome = genome();
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.FROG, null), 25);
        // A half share of the maximum gives 25% / 4 = 6.25% failure.
        assertEquals(
                List.of(
                        EntityTypes.COW.getDescription(),
                        Component.translatable(
                                EGG + "donor", EntityTypes.FROG.getDescription(), 25L),
                        Component.translatable(GENDER + "random"),
                        Component.translatable(EGG + "incubation_failure", 6L)),
                lines(genome, EggKind.UNINCUBATED));
    }

    @Test
    void theIncubatedEggShowsTheHatchChanceAndNoFailureChance() {
        assertEquals(
                List.of(
                        Component.translatable(GENDER + "random"),
                        Component.translatable(EGG + "hatch_chance", 76L)),
                lines(genome(), EggKind.INCUBATED));
    }

    @Test
    void eachDonorAndEachEditHasItsLine() {
        DinoData genome = genome();
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.COW, null), 75);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.FROG, null), 20);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.TURTLE, null), 5);
        genome.setGeneValue(Genes.byName("speed"), 20);
        genome.setGeneValue(Genes.byName("energy"), -10);
        var before = GeneTable.loaded().animals();
        try {
            // The frog adds 10 * 20 / 50 = 4 speed. The energy cost is 45% of 24.
            var frog = new GeneData(Map.of(Genes.byName("speed"), 10.0), Map.of());
            GeneTable.publishLoaded(Map.of(EntityTypes.FROG, frog));
            var lines = lines(genome, EggKind.UNINCUBATED);
            assertEquals(7, lines.size());
            assertTrue(
                    lines.contains(
                            Component.translatable(
                                    EGG + "donor", EntityTypes.FROG.getDescription(), 20L)));
            assertTrue(
                    lines.contains(
                            Component.translatable(
                                    EGG + "donor", EntityTypes.TURTLE.getDescription(), 5L)));
            assertTrue(
                    lines.contains(
                            Component.translatable(
                                    EGG + "edit",
                                    Component.translatable("gene.projectnublar.speed"),
                                    24L)));
            assertTrue(
                    lines.contains(
                            Component.translatable(
                                    EGG + "edit",
                                    Component.translatable("gene.projectnublar.energy"),
                                    -21L)));
            assertTrue(lines.contains(Component.translatable(EGG + "incubation_failure", 10L)));
        } finally {
            GeneTable.publishLoaded(before);
        }
    }

    @Test
    void donorsFollowDescendingShareThenEntityId() {
        DinoData genome = genome();
        var frog = new DinoData.EntityInfo(EntityTypes.FROG, null);
        var turtle = new DinoData.EntityInfo(EntityTypes.TURTLE, null);
        genome.addEntity(frog, 5);
        genome.addEntity(turtle, 20);
        var frogLine = Component.translatable(EGG + "donor", EntityTypes.FROG.getDescription(), 5L);
        var turtleLine =
                Component.translatable(EGG + "donor", EntityTypes.TURTLE.getDescription(), 20L);
        assertEquals(List.of(turtleLine, frogLine), lines(genome, EggKind.INCUBATED).subList(0, 2));

        genome.addEntity(frog, 20);
        var tiedFrog =
                Component.translatable(EGG + "donor", EntityTypes.FROG.getDescription(), 20L);
        assertEquals(
                List.of(tiedFrog, turtleLine), lines(genome, EggKind.UNINCUBATED).subList(1, 3));
    }

    @Test
    void aPickThatIsNotSureSaysMayBeRandom() {
        var picked = genome().withGenderChoice(GenderChoice.FEMALE, false);
        var female = Component.translatable(GENDER + "female");
        assertEquals(
                Component.translatable(EGG + "may_be_random", female),
                lines(picked, EggKind.INCUBATED).getFirst());
        var sure = picked.withGenderChoice(GenderChoice.FEMALE, true);
        assertEquals(female, lines(sure, EggKind.INCUBATED).getFirst());
    }

    @Test
    void anOldGenderGeneGivesItsTag() {
        DinoData genome = genome();
        genome.setGeneValue(Genes.byName("gender"), 2);
        assertEquals(
                Component.translatable(GENDER + "male"),
                lines(genome, EggKind.INCUBATED).getFirst());
        genome.setGeneValue(Genes.byName("gender"), 1);
        assertEquals(
                Component.translatable(GENDER + "female"),
                lines(genome, EggKind.INCUBATED).getFirst());
    }

    @Test
    void aGenomeWithRolledValuesShowsNoRolledTrait() {
        DinoData genome = genome();
        var speed = Genes.byName("speed");
        genome.setGeneValue(speed, 20);
        genome.setGeneValue(Genes.byName("gender"), 1);
        var rolled =
                new CloneVariation(
                        Map.of(speed, 1.05),
                        1.08,
                        Optional.of(Gender.MALE),
                        RiskBehaviour.LONER,
                        Map.of(speed, 12.0),
                        Map.of(
                                new VariantLayer("", "base"),
                                new LayerColour(0xABCDEF, 100, 100, 100)),
                        Optional.of(new CloneVariation.RolledHorns("horn3", "black")),
                        true,
                        true,
                        PigmentLook.NONE);
        for (EggKind kind : EggKind.values()) {
            assertEquals(lines(genome, kind), lines(genome.withVariation(rolled), kind));
        }
    }

    @Test
    void aPlayersColourKeepsLeadingZeroes() {
        var genome =
                genome().withLayerColours(
                                Map.of(
                                        new VariantLayer("", "base"),
                                        new LayerColour(0x00ABCD, 100, 100, 100)));
        var base =
                Component.translatableWithFallback(
                        "gui.projectnublar.sequencer.edit.advanced.id.base", "Base");
        var colour = Component.translatable(EGG + "colour", base, "00ABCD");
        assertTrue(lines(genome, EggKind.INCUBATED).contains(colour));
    }

    @Test
    void everyLineIsATranslationKey() {
        DinoData genome = genome().withGenderChoice(GenderChoice.MALE, false);
        genome.setLayerColours(
                Map.of(
                        new VariantLayer("", "body-stripes"),
                        new LayerColour(0xABCDEF, 100, 100, 100)));
        var stripes =
                Component.translatableWithFallback(
                        "gui.projectnublar.sequencer.edit.advanced.id.body-stripes",
                        "Body stripes");
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.FROG, null), 10);
        genome.setGeneValue(Genes.byName("speed"), 10);
        genome.setIncubationTimeLeft(1250);
        assertEquals(6, lines(genome, EggKind.UNINCUBATED).size());
        genome.setIncubationProgress(0.456);
        for (EggKind kind : EggKind.values()) {
            var lines = lines(genome, kind);
            assertEquals(kind == EggKind.UNINCUBATED ? 8 : 7, lines.size());
            assertTrue(lines.contains(Component.translatable(EGG + "colour", stripes, "ABCDEF")));
            assertEquals(
                    Component.translatable(EGG + "progress", 46L), lines.get(lines.size() - 2));
            assertEquals(Component.translatable(EGG + "time_left", "01:02"), lines.getLast());
            lines.forEach(EggTooltipTest::assertTranslated);
        }
    }

    @Test
    void noGenomeGivesNoLineAndTheBareName() {
        var lines = new ArrayList<Component>();
        EggTooltip.appendGenome(null, lines::add, EggKind.INCUBATED, 0.75);
        assertTrue(lines.isEmpty());
        assertEquals(
                Component.translatable("item.projectnublar.egg.bare"),
                EggTooltip.genomeName(null, "item.projectnublar.incubated_egg"));
    }

    @Test
    void aBrokenShareAddsNoRiskOrInvalidPercent() {
        for (double share : new double[] {-1, Double.NaN, Double.POSITIVE_INFINITY}) {
            DinoData genome = genome();
            genome.addEntity(new DinoData.EntityInfo(EntityTypes.FROG, null), share);
            var lines = lines(genome, EggKind.UNINCUBATED);
            assertEquals(3, lines.size());
            assertEquals(Component.translatable(EGG + "incubation_failure", 0L), lines.getLast());
            assertEquals(
                    Component.translatable(EGG + "hatch_chance", 76L),
                    lines(genome, EggKind.INCUBATED).getLast());
        }
    }

    @Test
    void theIncubatingLinesAreThePercentTheTimeLeftAndTheDnaPrompt() {
        assertEquals(
                List.of(
                        EntityTypes.COW.getDescription(),
                        Component.translatable(EGG + "progress", 40L),
                        Component.translatable(EGG + "time_left", "18:00"),
                        Component.translatable(EGG + "dna_prompt")),
                incubatingLines(genome(), 40, 21_600, false));
    }

    @Test
    void anIncubatingEggWithNoGenomeShowsItsOwnNameAndThePrompt() {
        for (boolean withGenome : new boolean[] {false, true}) {
            var lines = incubatingLines(null, 40, 21_600, withGenome);
            assertEquals(4, lines.size());
            assertEquals(EGG_NAME, lines.getFirst());
            assertEquals(Component.translatable(EGG + "dna_prompt"), lines.getLast());
        }
    }

    @Test
    void withShiftTheGenomeLinesFollowInTheirOwnOrder() {
        DinoData genome = genome();
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.FROG, null), 25);
        genome.setLayerColours(
                Map.of(new VariantLayer("", "base"), new LayerColour(0xABCDEF, 100, 100, 100)));
        // The egg's own progress is a whole percent and older than the clock's.
        genome.setIncubationProgress(0.39);
        genome.setIncubationTimeLeft(21_960);
        var base =
                Component.translatableWithFallback(
                        "gui.projectnublar.sequencer.edit.advanced.id.base", "Base");
        // The donor gives 25% / 4 = 6.25% failure, and the colour is one edit of 2%.
        assertEquals(
                List.of(
                        EntityTypes.COW.getDescription(),
                        Component.translatable(EGG + "progress", 40L),
                        Component.translatable(EGG + "time_left", "18:00"),
                        Component.translatable(
                                EGG + "donor", EntityTypes.FROG.getDescription(), 25L),
                        Component.translatable(EGG + "colour", base, "ABCDEF"),
                        Component.translatable(GENDER + "random"),
                        Component.translatable(EGG + "incubation_failure", 8L)),
                incubatingLines(genome, 40, 21_600, true));
    }

    @Test
    void theTimeLeftIsNeverUnderZero() {
        assertEquals(
                Component.translatable(EGG + "time_left", "00:00"),
                incubatingLines(genome(), 100, -500, false).get(2));
    }

    private static List<Component> incubatingLines(
            @Nullable DinoData genome, int percent, int ticksLeft, boolean withGenome) {
        var lines = new ArrayList<Component>();
        EggTooltip.appendIncubatingGenome(
                genome, EGG_NAME, percent, ticksLeft, withGenome, lines::add);
        return List.copyOf(lines);
    }

    private static void assertTranslated(Component line) {
        var text = assertInstanceOf(TranslatableContents.class, line.getContents());
        for (Object argument : text.getArgs()) {
            if (argument instanceof Component nested) {
                assertTranslated(nested);
            }
        }
    }

    private static DinoData genome() {
        return DefaultBase.cleanGenome(EntityTypes.COW);
    }

    private static List<Component> lines(DinoData genome, EggKind kind) {
        var lines = new ArrayList<Component>();
        EggTooltip.appendGenome(genome, lines::add, kind, 0.756);
        return List.copyOf(lines);
    }
}
