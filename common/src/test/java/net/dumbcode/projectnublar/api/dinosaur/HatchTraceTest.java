package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.HatchTrace.ColourSource;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.minecraft.util.InclusiveRange;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The trace observes each successful roll without making a second one. */
class HatchTraceTest {
    private static final int HATCHES = 100;
    private static final UUID FIRST = new UUID(0, 1);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void oneHundredHatchesWithTheTraceOffBuildNoTrace() {
        RecordingSink sink = new RecordingSink(false);
        emitHatches(sink);
        assertEquals(0, sink.built);
        assertTrue(sink.traces.isEmpty());
    }

    @Test
    void oneHundredHatchesWithTheTraceOnGiveOneHundredTracesThatEqualTheAnimals() {
        RecordingSink sink = new RecordingSink(true);
        List<EggHatch.Result> hatches = emitHatches(sink);
        assertEquals(HATCHES, sink.built);
        assertEquals(HATCHES, sink.traces.size());
        assertEquals(HATCHES, sink.lines.size());
        for (int i = 0; i < HATCHES; i++) {
            EggHatch.Result hatch = hatches.get(i);
            HatchTrace trace = sink.traces.get(i);
            assertEquals(new UUID(0, i + 1), trace.eggId());
            assertEquals(hatch.babyId(), trace.babyId());
            assertEquals(hatch.rolled(), trace.animal());
            String line = sink.lines.get(i);
            assertTrue(line.contains("species=" + trace.species()));
            assertTrue(line.contains("egg=" + trace.eggId()));
            assertTrue(line.contains("baby=" + hatch.babyId()));
            CloneVariation roll = hatch.rolled().variation();
            assertTrue(line.contains("sizeFactor=" + roll.sizeFactor()));
            assertTrue(line.contains("gender=" + hatch.rolled().gender()));
            assertTrue(line.contains("riskBehaviour=" + roll.riskBehaviour()));
        }
    }

    @Test
    void aLayerSetOnTheDriveIsFromDriveAndAnUnsetOneIsRolled() {
        VariantLayer base = VariantLayer.ownSet("base");
        VariantLayer back = VariantLayer.ownSet("back");
        SpeciesData species = withBaseAndBack(base, back);
        DinoData egg = genome().withLayerColours(Map.of(base, LayerColour.of(0x806040)));
        EggHatch.Result hatch = EggHatch.roll(egg, species, FIRST, EggOrigin.LAB);
        assertTrue(hatch.hatched());
        assertTrue(hatch.rolled().variation().layerColours().containsKey(back));
        HatchTrace trace =
                HatchTrace.from(species.entityType(), FIRST, egg, hatch.babyId(), hatch.rolled());
        assertEquals(
                Map.of(base, ColourSource.FROM_DRIVE, back, ColourSource.ROLLED), trace.colours());
        assertThrows(UnsupportedOperationException.class, () -> trace.colours().clear());
    }

    /** A Tyrannosaurus whose back takes its colour from its base. */
    private static SpeciesData withBaseAndBack(VariantLayer base, VariantLayer back) {
        Palette palette =
                new Palette(
                        new InclusiveRange<>(20, 40),
                        new InclusiveRange<>(20, 30),
                        new InclusiveRange<>(26, 34),
                        7);
        return SpeciesDataCodecTest.full()
                .withLook(
                        new SpeciesData.Look(
                                Optional.empty(),
                                List.of(),
                                List.of(
                                        new Palette.Layer(base, List.of(palette), Optional.empty()),
                                        new Palette.Layer(
                                                back,
                                                List.of(),
                                                Optional.of(
                                                        new Palette.Offset("base", -10, 0, -8))))));
    }

    @Test
    void theLineNamesEachValueOfThePinnedHatch() {
        VariantLayer plain = new VariantLayer("plain", "body");
        VariantLayer sorna = new VariantLayer("sorna", "body");
        DinoData egg = genome().withLayerColours(Map.of(plain, LayerColour.of(0x012ABC)));
        CloneVariation variation =
                new CloneVariation(
                        Map.of(Genes.byName("speed"), 1.03),
                        0.97,
                        Optional.of(Gender.MALE),
                        RiskBehaviour.LONER,
                        Map.of(Genes.byName("strength"), -2.5),
                        Map.of(sorna, LayerColour.of(0x503020)));
        // The drive supplies the layer, but the log must use the baby's final colour settings.
        DinoData baby =
                egg.withVariation(variation)
                        .withLayerColours(Map.of(plain, new LayerColour(0x012ABC, 80, 90, 70)));
        HatchTrace trace =
                HatchTrace.from(
                        SpeciesDataCodecTest.full().entityType(),
                        FIRST,
                        egg,
                        EggHatch.babyId(FIRST),
                        baby);
        // Neither a later edit nor a reader of the trace can change what the log reports.
        baby.setLayerColours(Map.of());
        trace.animal().setLayerColours(Map.of());
        assertEquals(
                "Hatch species=projectnublar:tyrannosaurus_rex"
                        + " egg=00000000-0000-0000-0000-000000000001"
                        + " baby=d9e44f0e-fb79-31f3-8162-373ffbc277c0"
                        + " variation={speed=1.03} randomGenePercents={strength=-2.5}"
                        + " sizeFactor=0.97 gender=MALE"
                        + " colours={plain/body=#012ABC saturation=80 opacity=90 tint=70"
                        + " FROM_DRIVE,"
                        + " sorna/body=#503020 saturation=100 opacity=100 tint=100 ROLLED}"
                        + " riskBehaviour=LONER",
                trace.line());
    }

    private static DinoData genome() {
        DinoData egg = new DinoData();
        egg.setBaseDino(EntityTypes.PIG);
        egg.setBasePercentage(100);
        return egg;
    }

    private static List<EggHatch.Result> emitHatches(RecordingSink sink) {
        SpeciesData species = SpeciesDataCodecTest.full();
        DinoData egg = genome();
        List<EggHatch.Result> hatches = new ArrayList<>(HATCHES);
        for (int i = 1; i <= HATCHES; i++) {
            UUID id = new UUID(0, i);
            EggHatch.Result hatch = EggHatch.roll(egg, species, id, EggOrigin.LAB);
            assertTrue(hatch.hatched(), () -> "Expected a successful seed " + id);
            hatches.add(hatch);
            HatchTrace.emit(sink, () -> sink.build(species, id, egg, hatch));
        }
        return hatches;
    }

    private static final class RecordingSink implements HatchTraceSink {
        private final boolean enabled;
        private final List<HatchTrace> traces = new ArrayList<>();
        private final List<String> lines = new ArrayList<>();
        private int built;

        RecordingSink(boolean enabled) {
            this.enabled = enabled;
        }

        @Override
        public boolean enabled() {
            return enabled;
        }

        HatchTrace build(SpeciesData species, UUID id, DinoData egg, EggHatch.Result hatch) {
            built++;
            return HatchTrace.from(species.entityType(), id, egg, hatch.babyId(), hatch.rolled());
        }

        @Override
        public void accept(HatchTrace trace) {
            if (!enabled) {
                fail("A disabled sink received a hatch");
            }
            traces.add(trace);
            lines.add(trace.line());
        }
    }
}
