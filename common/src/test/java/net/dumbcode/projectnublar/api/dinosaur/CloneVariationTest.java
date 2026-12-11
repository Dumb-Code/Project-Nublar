package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.GeneGroup;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link CloneVariation}: the values that a hatch rolls, their save form and the value before a
 * hatch.
 */
class CloneVariationTest {
    private static final Genes.Gene SPEED =
            new Genes.Gene("speed", GeneGroup.CORE, GeneKind.NUMBER);
    private static final Genes.Gene AGGRESSION =
            new Genes.Gene("aggression", GeneGroup.BEHAVIOUR, GeneKind.NUMBER);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    private static CloneVariation rolled() {
        return new CloneVariation(
                Map.of(SPEED, 1.05, AGGRESSION, 0.96),
                0.97,
                Morph.ALBINO,
                Optional.of(Gender.FEMALE),
                RiskBehaviour.LONER,
                Map.of(AGGRESSION, -7.5),
                Map.of(VariantLayer.ownSet("body"), LayerColour.of(0x6B8E23)));
    }

    private static CompoundTag encode(CloneVariation variation) {
        return (CompoundTag)
                CloneVariation.CODEC.encodeStart(NbtOps.INSTANCE, variation).getOrThrow();
    }

    @Test
    void beforeTheHatchNothingIsRolled() {
        CloneVariation empty = CloneVariation.EMPTY;
        assertTrue(empty.isEmpty());
        assertTrue(empty.statFactors().isEmpty());
        assertEquals(1.0, empty.sizeFactor());
        assertEquals(Morph.NONE, empty.morph());
        assertEquals(Optional.empty(), empty.gender());
        assertEquals(RiskBehaviour.NONE, empty.riskBehaviour());
        assertTrue(empty.randomGenePercents().isEmpty());
        assertTrue(empty.layerColours().isEmpty());
        assertFalse(rolled().isEmpty());
        assertTrue(encode(empty).isEmpty(), "the empty value writes no key");
    }

    @Test
    void theSaveRoundTripsEveryValue() {
        CompoundTag tag = encode(rolled());
        assertEquals(rolled(), CloneVariation.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow());
        assertEquals("albino", tag.getStringOr("morph", ""));
        assertEquals("female", tag.getStringOr("gender", ""));
        assertEquals("loner", tag.getStringOr("riskBehaviour", ""));
        assertEquals(1, tag.getListOrEmpty("layerColours").size(), "the rolled colours");
    }

    /**
     * As an unknown gene name is dropped from {@code genes}, an unknown enum name reads as its
     * default.
     */
    @Test
    void anUnknownNameReadsAsTheDefault() {
        CompoundTag tag = encode(rolled());
        tag.putString("morph", "striped");
        tag.putString("gender", "both");
        tag.putString("riskBehaviour", "sings");
        CompoundTag factors = tag.getCompoundOrEmpty("statFactors");
        factors.putDouble("wings", 2.0);
        tag.put("statFactors", factors);
        CloneVariation decoded = CloneVariation.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
        assertEquals(Morph.NONE, decoded.morph());
        assertEquals(Optional.empty(), decoded.gender());
        assertEquals(RiskBehaviour.NONE, decoded.riskBehaviour());
        assertEquals(rolled().statFactors(), decoded.statFactors(), "the unknown gene is dropped");
        assertEquals(0.97, decoded.sizeFactor());
    }

    @Test
    void theMapsAreCopies() {
        Map<Genes.Gene, Double> factors = new HashMap<>(Map.of(SPEED, 1.02));
        CloneVariation variation =
                new CloneVariation(
                        factors,
                        1.0,
                        Morph.NONE,
                        Optional.empty(),
                        RiskBehaviour.NONE,
                        Map.of(),
                        Map.of());
        factors.put(AGGRESSION, 1.08);
        assertEquals(Map.of(SPEED, 1.02), variation.statFactors());
    }
}
