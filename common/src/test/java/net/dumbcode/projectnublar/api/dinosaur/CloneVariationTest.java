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
                Optional.of(Gender.FEMALE),
                RiskBehaviour.LONER,
                Map.of(AGGRESSION, -7.5),
                Map.of(VariantLayer.ownSet("body"), LayerColour.of(0x6B8E23)),
                Optional.of(new CloneVariation.RolledHorns("horn2", "grey")),
                true,
                true,
                new PigmentLook(
                        new PigmentLook.HalfLook(0.75, 9001, Optional.empty(), 0.5),
                        Optional.empty(),
                        Optional.empty()));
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
        assertEquals(Optional.empty(), empty.gender());
        assertEquals(RiskBehaviour.NONE, empty.riskBehaviour());
        assertTrue(empty.randomGenePercents().isEmpty());
        assertTrue(empty.layerColours().isEmpty());
        assertEquals(Optional.empty(), empty.horns());
        assertFalse(empty.yellowTips());
        assertFalse(empty.coloursEdited());
        assertEquals(PigmentLook.NONE, empty.pigmentLook());
        assertFalse(rolled().isEmpty());
        assertTrue(encode(empty).isEmpty(), "the empty value writes no key");
    }

    @Test
    void theSaveRoundTripsEveryValue() {
        CompoundTag tag = encode(rolled());
        assertEquals(rolled(), CloneVariation.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow());
        assertEquals("female", tag.getStringOr("gender", ""));
        assertEquals("loner", tag.getStringOr("riskBehaviour", ""));
        assertEquals(1, tag.getListOrEmpty("layerColours").size(), "the rolled colours");
        CompoundTag horns = tag.getCompoundOrEmpty("horns");
        assertEquals("horn2", horns.getStringOr("set", ""));
        assertEquals("grey", horns.getStringOr("colour", ""));
        assertTrue(tag.getBooleanOr("yellowTips", false));
        assertTrue(tag.getBooleanOr("coloursEdited", false));
        assertTrue(tag.contains("pigmentLook"));
        assertEquals(10, tag.size(), "the keys of " + tag);
    }

    /**
     * As an unknown gene name is dropped from {@code genes}, an unknown enum name reads as its
     * default, and so do horns with no colour.
     */
    @Test
    void anUnknownNameReadsAsTheDefault() {
        CompoundTag tag = encode(rolled());
        tag.putString("gender", "both");
        tag.putString("riskBehaviour", "sings");
        CompoundTag factors = tag.getCompoundOrEmpty("statFactors");
        factors.putDouble("wings", 2.0);
        tag.put("statFactors", factors);
        CompoundTag horns = tag.getCompoundOrEmpty("horns");
        horns.remove("colour");
        tag.put("horns", horns);
        CloneVariation decoded = CloneVariation.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
        assertEquals(Optional.empty(), decoded.gender());
        assertEquals(RiskBehaviour.NONE, decoded.riskBehaviour());
        assertEquals(rolled().statFactors(), decoded.statFactors(), "the unknown gene is dropped");
        assertEquals(Optional.empty(), decoded.horns());
        assertEquals(0.97, decoded.sizeFactor());
    }

    @Test
    void theMapsAreCopies() {
        Map<Genes.Gene, Double> factors = new HashMap<>(Map.of(SPEED, 1.02));
        CloneVariation variation =
                new CloneVariation(
                        factors, 1.0, Optional.empty(), RiskBehaviour.NONE, Map.of(), Map.of());
        factors.put(AGGRESSION, 1.08);
        assertEquals(Map.of(SPEED, 1.02), variation.statFactors());
    }
}
