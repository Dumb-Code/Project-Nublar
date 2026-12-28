package net.dumbcode.projectnublar.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.item.EggTooltip.EggKind;
import net.dumbcode.projectnublar.item.EggTooltip.Shown;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
        TestBootstrap.ensureItems();
    }

    @Test
    void shareGivesEachListAtLeastOneEntry() {
        assertEquals(new Shown(1, 1, 1), EggTooltip.share(6, 15, 10, 6));
        assertEquals(new Shown(2, 1, 1), EggTooltip.share(7, 15, 10, 6));
        assertEquals(new Shown(2, 2, 1), EggTooltip.share(8, 15, 10, 6));
        assertEquals(new Shown(0, 1, 1), EggTooltip.share(3, 0, 1, 6));
    }

    @Test
    void shareNeverPassesTheRoom() {
        for (int edits = 0; edits <= 15; edits++) {
            for (int colours = 0; colours <= 10; colours++) {
                for (int donors = 0; donors <= 6; donors++) {
                    for (int room = 6; room <= 16; room++) {
                        Shown shown = EggTooltip.share(room, edits, colours, donors);
                        int used =
                                linesUsed(shown.edits(), edits)
                                        + linesUsed(shown.colours(), colours)
                                        + linesUsed(shown.donors(), donors);
                        assertEquals(Math.min(room, edits + colours + donors), used);
                    }
                }
            }
        }
    }

    private static int linesUsed(int shown, int total) {
        assertTrue(shown >= Math.min(1, total) && shown <= total);
        return shown == total ? shown : shown + 1;
    }

    @Test
    void aListThatFitsPaysNoCountLine() {
        assertEquals(new Shown(4, 3, 2), EggTooltip.share(9, 4, 3, 2));
        assertEquals(new Shown(2, 3, 2), EggTooltip.share(9, 2, 10, 6));
        assertEquals(new Shown(0, 0, 6), EggTooltip.share(6, 0, 0, 6));
    }

    @Test
    void anEggWith15Edits10ColoursAnd6DonorsHasItsNameItsFixedLinesAndAtMost16DetailLines() {
        DinoData genome = editedEgg();
        String key = "item.projectnublar.incubated_egg";
        assertEquals(
                Component.translatable(key, EntityTypes.COW.getDescription()),
                EggTooltip.genomeName(genome, key));
        var incubated = lines(genome, EggKind.INCUBATED);
        assertEquals(16, incubated.size());
        assertEquals(
                List.of(
                        Component.translatable(GENDER + "female"),
                        Component.translatable(EGG + "hatch_chance", 76L),
                        Component.translatable(EGG + "progress", 40L),
                        Component.translatable(EGG + "time_left", "18:00")),
                incubated.subList(0, 4));

        var unincubated = lines(genome, EggKind.UNINCUBATED);
        assertEquals(16, unincubated.size());
        // The 15 genes, colour and sure gender use 17 slots. With 25% donors, failure is 40.25%.
        assertEquals(
                List.of(
                        EntityTypes.COW.getDescription(),
                        Component.translatable(GENDER + "female"),
                        Component.translatable(EGG + "incubation_failure", 40L),
                        Component.translatable(EGG + "progress", 40L),
                        Component.translatable(EGG + "time_left", "18:00")),
                unincubated.subList(0, 5));
        var shift = incubatingLines(genome, 40, 21_600, true);
        assertEquals(unincubated.subList(5, 16), shift.subList(5, shift.size()));

        var syringe = new ArrayList<Component>();
        syringe.add(Component.translatable("dna_state.projectnublar.full"));
        EggTooltip.appendGenome(genome, syringe::add, EggKind.UNINCUBATED, Double.NaN);
        assertEquals(16, syringe.size());
        assertEquals(unincubated.subList(0, 5), syringe.subList(1, 6));
    }

    @Test
    void eachCutListEndsWithItsRightCount() {
        var lines = lines(editedEgg(), EggKind.UNINCUBATED);
        assertEquals(16, lines.size());
        assertEquals(Component.translatable(EGG + "more", 12), lines.get(8));
        assertEquals(Component.translatable(EGG + "more", 7), lines.get(12));
        assertEquals(Component.translatable(EGG + "more", 4), lines.get(15));
    }

    @Test
    void theLargestEditsAndTheLargestDonorsAreTheOnesShown() {
        var lines = lines(editedEgg(), EggKind.UNINCUBATED);
        assertEquals(
                List.of(edit("tamability", -30), edit("heat_resistance", 26), edit("agility", -20)),
                lines.subList(5, 8));
        assertEquals(
                // A cow has no colour layers, so the names give the order.
                List.of(colour("a", "A"), colour("b", "B"), colour("belly", "Belly")),
                lines.subList(9, 12));
        assertEquals(
                List.of(
                        Component.translatable(
                                EGG + "donor", EntityTypes.TURTLE.getDescription(), 10L),
                        Component.translatable(
                                EGG + "donor", EntityTypes.SHEEP.getDescription(), 6L)),
                lines.subList(13, 15));
    }

    @Test
    void theColoursFollowTheListOfTheSequencer() {
        var genome = editedEgg();
        var known = new ArrayList<BaseSpecies.ColourLayer>();
        for (String id : List.of("belly", "dot", "stripe")) {
            known.add(new BaseSpecies.ColourLayer(VariantLayer.ownSet(id), null));
        }
        var species = new BaseSpecies(true, false, false, List.of(""), known);
        var layers = EggTooltip.sortedLayers(genome, species);
        assertEquals(
                List.of("stripe", "belly", "dot", "a", "b", "c", "d", "e", "f", "g"),
                layers.stream().map(VariantLayer::layer).toList());
    }

    private static Component edit(String gene, long value) {
        var name = Component.translatable("gene.projectnublar." + gene);
        return Component.translatable(EGG + "edit", name, value);
    }

    private static Component colour(String layer, String fallback) {
        var name =
                Component.translatableWithFallback(
                        "gui.projectnublar.sequencer.edit.advanced.id." + layer, fallback);
        return Component.translatable(EGG + "colour", name, "ABCDEF");
    }

    private static DinoData editedEgg() {
        var colours = new HashMap<VariantLayer, LayerColour>();
        var order = new ArrayList<VariantLayer>();
        for (String id : List.of("stripe", "belly", "dot", "a", "b", "c", "d", "e", "f", "g")) {
            var layer = VariantLayer.ownSet(id);
            order.add(layer);
            colours.put(layer, LayerColour.of(0xABCDEF));
        }
        var look = Phenotype.NONE.withLayers(new LayerPicks(Map.of(), order));
        var choices = new LookChoices(look, Optional.empty(), Optional.empty(), List.of());
        var genome = genome().withGenderChoice(GenderChoice.FEMALE, true).withLookChoices(choices);
        genome.setLayerColours(colours);
        for (String id :
                List.of(
                        "aggression",
                        "defense",
                        "eat_rate",
                        "health",
                        "health_regen",
                        "social",
                        "immunity",
                        "intelligence",
                        "nocturnal",
                        "fertility",
                        "size",
                        "speed")) {
            genome.setGeneValue(Genes.byName(id), -5);
        }
        genome.setGeneValue(Genes.byName("tamability"), -30);
        genome.setGeneValue(Genes.byName("heat_resistance"), 26);
        genome.setGeneValue(Genes.byName("agility"), -20);
        genome.setBasePercentage(75);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.FROG, null), 1);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.PIG, null), 4);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.SHEEP, null), 6);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.CHICKEN, null), 1);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.TURTLE, null), 10);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.RABBIT, null), 3);
        genome.setIncubationProgress(0.4);
        genome.setIncubationTimeLeft(21_600);
        return genome;
    }

    @Test
    void aPlainEggIsAsToday() {
        assertEquals(
                List.of(
                        EntityTypes.COW.getDescription(),
                        Component.translatable(GENDER + "random"),
                        Component.translatable(EGG + "incubation_failure", 0L)),
                lines(genome(), EggKind.UNINCUBATED));
    }

    @Test
    void theUnincubatedEggShowsTheIncubationFailureChance() {
        DinoData genome = genome();
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.FROG, null), 25);
        // A half share of the maximum gives 25% / 4 = 6.25% failure.
        assertEquals(
                List.of(
                        EntityTypes.COW.getDescription(),
                        Component.translatable(GENDER + "random"),
                        Component.translatable(EGG + "incubation_failure", 6L),
                        Component.translatable(
                                EGG + "donor", EntityTypes.FROG.getDescription(), 25L)),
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
    void aSureEggShowsOneLineInPlaceOfItsChanceBeforeAndAfterTheIncubation() {
        DinoData genome = genome();
        // 6 % failure and 76 % hatch chance on an egg with no mark, as in the tests above.
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.FROG, null), 25);
        var gender = Component.translatable(GENDER + "random");
        var sure = Component.translatable(EGG + "sure_hatch");
        var donor = Component.translatable(EGG + "donor", EntityTypes.FROG.getDescription(), 25L);
        assertEquals(
                List.of(EntityTypes.COW.getDescription(), gender, sure, donor),
                lines(genome, EggKind.UNINCUBATED, true));
        assertEquals(List.of(gender, sure, donor), lines(genome, EggKind.INCUBATED, true));
        assertEquals(
                List.of(
                        EntityTypes.COW.getDescription(),
                        Component.translatable(EGG + "progress", 40L),
                        Component.translatable(EGG + "time_left", "18:00"),
                        gender,
                        sure,
                        donor),
                incubatingLines(genome, true, 40, 21_600, true));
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
        assertEquals(List.of(turtleLine, frogLine), lines(genome, EggKind.INCUBATED).subList(2, 4));

        genome.addEntity(frog, 20);
        var tiedFrog =
                Component.translatable(EGG + "donor", EntityTypes.FROG.getDescription(), 20L);
        assertEquals(
                List.of(tiedFrog, turtleLine), lines(genome, EggKind.UNINCUBATED).subList(3, 5));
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
            int progress = kind == EggKind.UNINCUBATED ? 3 : 2;
            assertEquals(Component.translatable(EGG + "progress", 46L), lines.get(progress));
            assertEquals(
                    Component.translatable(EGG + "time_left", "01:02"), lines.get(progress + 1));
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
    void theEggInAnOpenIncubatorHasItsTimeLeftInTheItemsOwnLines() {
        ItemStack egg = new ItemStack(Items.EGG);
        var live = incubatingLines(genome(), 40, 21_600, false);
        var lines = new ArrayList<Component>();
        EggTooltip.openIncubator(stack -> stack == egg ? live : List.of());
        try {
            EggTooltip.append(egg, lines::add, EggKind.UNINCUBATED);
        } finally {
            EggTooltip.closeIncubator();
        }
        assertEquals(
                List.of(
                        EntityTypes.COW.getDescription(),
                        Component.translatable(EGG + "progress", 40L),
                        Component.translatable(EGG + "time_left", "18:00"),
                        Component.translatable(EGG + "dna_prompt")),
                lines);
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
                        Component.translatable(GENDER + "random"),
                        Component.translatable(EGG + "incubation_failure", 8L),
                        Component.translatable(EGG + "colour", base, "ABCDEF"),
                        Component.translatable(
                                EGG + "donor", EntityTypes.FROG.getDescription(), 25L)),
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
        return incubatingLines(genome, false, percent, ticksLeft, withGenome);
    }

    private static List<Component> incubatingLines(
            @Nullable DinoData genome,
            boolean sure,
            int percent,
            int ticksLeft,
            boolean withGenome) {
        var lines = new ArrayList<Component>();
        EggTooltip.appendIncubatingGenome(
                genome, EGG_NAME, sure, percent, ticksLeft, withGenome, lines::add);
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
        return lines(genome, kind, false);
    }

    private static List<Component> lines(DinoData genome, EggKind kind, boolean sure) {
        var lines = new ArrayList<Component>();
        EggTooltip.appendGenome(genome, lines::add, kind, 0.756, sure, 0);
        return List.copyOf(lines);
    }
}
