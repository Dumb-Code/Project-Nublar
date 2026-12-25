package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.DataResult;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Chimera;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.HalfLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Piebald;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Vitiligo;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import org.junit.jupiter.api.Test;

/** {@link PigmentLook}: the save form, its bounds, and the steps of a vitiligo spread. */
class PigmentLookTest {
    private static final long START = 1_000_000L;

    /** Ten days of the growth clock. */
    private static final int SPREAD = 240_000;

    private static HalfLook piebaldHalf() {
        return new HalfLook(
                0.75,
                -8_123_456_789_012L,
                Optional.of(new Piebald(PiebaldPattern.MOTTLED, 64, 0.55)),
                0);
    }

    private static Vitiligo vitiligo(double stopPoint) {
        return new Vitiligo(VitiligoPattern.FACE_FIRST, START, 9, 0.17, SPREAD, stopPoint);
    }

    private static Chimera chimera() {
        return new Chimera(
                Map.of(VariantLayer.ownSet("body"), LayerColour.of(0x6B8E23)),
                PigmentGenes.NORMAL.with(
                        PigmentGene.CELLS, PigmentCondition.ABUNDANT, PigmentCondition.ABUNDANT),
                new HalfLook(0.6, 77L, Optional.empty(), 0.9),
                ChimeraSplit.SLANTED,
                32.5,
                0x8EDBEE,
                EyeSide.RIGHT);
    }

    /** An animal with every rolled value, so each number has a key in the save. */
    private static PigmentLook full() {
        return new PigmentLook(piebaldHalf(), Optional.of(vitiligo(0.5)), Optional.of(chimera()));
    }

    private static PigmentLook withVitiligo(double stopPoint) {
        return new PigmentLook(HalfLook.NONE, Optional.of(vitiligo(stopPoint)), Optional.empty());
    }

    private static CompoundTag encode(PigmentLook look) {
        return (CompoundTag) PigmentLook.CODEC.encodeStart(NbtOps.INSTANCE, look).getOrThrow();
    }

    private static DataResult<PigmentLook> decode(CompoundTag tag) {
        return PigmentLook.CODEC.parse(NbtOps.INSTANCE, tag);
    }

    /** Returns the compound at {@code path} ("chimera.look") of {@code tag}; it must be there. */
    private static CompoundTag at(CompoundTag tag, String path) {
        CompoundTag found = tag;
        for (String key : path.split("\\.")) {
            found = found.getCompound(key).orElseThrow();
        }
        return found;
    }

    @Test
    void theCodecRoundTrips() {
        assertEquals(full(), decode(encode(full())).getOrThrow());
        for (PiebaldPattern pattern : PiebaldPattern.values()) {
            PigmentLook look =
                    new PigmentLook(
                            new HalfLook(1, 0, Optional.of(new Piebald(pattern, 255, 1)), 1),
                            Optional.empty(),
                            Optional.empty());
            assertEquals(look, decode(encode(look)).getOrThrow());
        }
        CompoundTag tag = encode(full());
        assertEquals("mottled", at(tag, "main.piebald").getStringOr("pattern", ""));
        assertEquals("face_first", at(tag, "vitiligo").getStringOr("pattern", ""));
        assertEquals(0.17, at(tag, "vitiligo").getDoubleOr("coverage", 0));

        assertTrue(encode(PigmentLook.NONE).isEmpty(), "nothing rolled writes no key");
        assertEquals(PigmentLook.NONE, decode(new CompoundTag()).getOrThrow());
    }

    @Test
    void aChimeraKeepsItsSecondHalfLookItsEyeColourAndItsEyeSide() {
        CompoundTag tag = encode(full());
        assertEquals("slanted", at(tag, "chimera").getStringOr("split", ""));
        assertEquals("right", at(tag, "chimera").getStringOr("eye", ""));

        PigmentLook decoded = decode(tag).getOrThrow();
        Chimera second = decoded.chimera().orElseThrow();
        assertEquals(new HalfLook(0.6, 77L, Optional.empty(), 0.9), second.look());
        assertEquals(piebaldHalf(), decoded.main(), "each half has a look of its own");
        assertEquals(PigmentCondition.ABUNDANT, second.genes().shown(PigmentGene.CELLS));
        assertEquals(
                Map.of(VariantLayer.ownSet("body"), LayerColour.of(0x6B8E23)), second.colours());
        assertEquals(0x8EDBEE, second.eyeColour());
        assertEquals(EyeSide.RIGHT, second.eye());
        assertEquals(ChimeraSplit.SLANTED, second.split());
        assertEquals(32.5, second.angleDegrees());
    }

    @Test
    void aSeedCountOutsideItsBoundFailsTheDecode() {
        for (int seeds : new int[] {-1, 256}) {
            for (String record : new String[] {"main.piebald", "vitiligo"}) {
                CompoundTag tag = encode(full());
                at(tag, record).putInt("seeds", seeds);
                assertTrue(decode(tag).isError(), record + " with " + seeds + " seeds");
            }
            assertThrows(
                    IllegalArgumentException.class,
                    () -> new Piebald(PiebaldPattern.SPLASHES, seeds, 0.2));
        }
        CompoundTag most = encode(full());
        at(most, "main.piebald").putInt("seeds", 255);
        assertFalse(decode(most).isError(), "255 seeds are the most");
    }

    @Test
    void everyOtherNumberOutsideItsBoundFailsTheDecode() {
        assertFails("main", "strength", 1.01);
        assertFails("main", "strength", -0.01);
        assertFails("main", "abundantGrowth", 1.01);
        assertFails("main.piebald", "coverage", 1.01);
        assertFails("main.piebald", "coverage", -0.01);
        assertFails("vitiligo", "coverage", 1.01);
        assertFails("vitiligo", "coverage", -0.01);
        assertThrows(
                IllegalArgumentException.class,
                () -> new Vitiligo(VitiligoPattern.FROSTING, START, 9, 1.01, SPREAD, 1));
        assertFails("vitiligo", "stopPoint", 1.01);
        assertFails("vitiligo", "spreadTicks", 0);
        assertFails("chimera", "angleDegrees", 360.5);
        assertFails("chimera", "eyeColour", 0x1000000);
        assertFails("chimera.look", "strength", Double.NaN);

        Map<VariantLayer, LayerColour> colours = new HashMap<>();
        for (int i = 0; i <= DinoData.MAX_LAYER_COLOURS; i++) {
            colours.put(VariantLayer.ownSet("layer" + i), LayerColour.of(i));
        }
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new Chimera(
                                colours,
                                PigmentGenes.NORMAL,
                                HalfLook.NONE,
                                ChimeraSplit.ACROSS,
                                0,
                                0,
                                EyeSide.LEFT),
                "one colour more than a genome holds");
    }

    private static void assertFails(String record, String key, double value) {
        CompoundTag tag = encode(full());
        at(tag, record).putDouble(key, value);
        assertTrue(decode(tag).isError(), record + "." + key + " = " + value);
    }

    /** The animal keeps every other value: an unknown name breaks no save. */
    @Test
    void aRecordWithAnUnknownPatternOrSplitNameReadsAsNone() {
        CompoundTag tag = encode(full());
        at(tag, "main.piebald").putString("pattern", "striped");
        PigmentLook noPiebald = decode(tag).getOrThrow();
        assertEquals(Optional.empty(), noPiebald.main().piebald());
        assertEquals(0.75, noPiebald.main().strength());
        assertEquals(full().vitiligo(), noPiebald.vitiligo());

        at(tag, "vitiligo").putString("pattern", "striped");
        PigmentLook noVitiligo = decode(tag).getOrThrow();
        assertEquals(Optional.empty(), noVitiligo.vitiligo());
        assertEquals(full().chimera(), noVitiligo.chimera());

        at(tag, "chimera").putString("split", "striped");
        assertEquals(Optional.empty(), decode(tag).getOrThrow().chimera());

        CompoundTag thirdEye = encode(full());
        at(thirdEye, "chimera").putString("eye", "middle");
        assertEquals(Optional.empty(), decode(thirdEye).getOrThrow().chimera());

        at(tag, "vitiligo").putInt("seeds", 256);
        assertTrue(decode(tag).isError(), "a bad number fails, also beside an unknown name");
    }

    @Test
    void theVitiligoStepStopsAtTheStopPoint() {
        PigmentLook half = withVitiligo(0.5);
        assertEquals(0, half.vitiligoStep(START - 1), "before the start");
        assertEquals(0, half.vitiligoStep(START));
        assertEquals(0, half.vitiligoStep(START + 14_999));
        assertEquals(1, half.vitiligoStep(START + 15_000), "a sixteenth of the ten days");
        assertEquals(7, half.vitiligoStep(START + 119_999));
        assertEquals(8, half.vitiligoStep(START + 120_000));
        assertEquals(8, half.vitiligoStep(START + SPREAD));
        assertEquals(8, half.vitiligoStep(START + 100L * SPREAD));
        assertEquals(0, PigmentLook.NONE.vitiligoStep(START), "an animal with no vitiligo");
    }

    @Test
    void anAnimalHasAtMostSixteenVitiligoSteps() {
        PigmentLook whole = withVitiligo(1);
        assertEquals(15, whole.vitiligoStep(START + SPREAD - 1));
        assertEquals(16, whole.vitiligoStep(START + SPREAD));
        assertEquals(16, whole.vitiligoStep(START + 100L * SPREAD));
        int changes = 0;
        int before = whole.vitiligoStep(START - 1_000);
        for (long now = START - 1_000; now <= START + 2L * SPREAD; now += 1_000) {
            int step = whole.vitiligoStep(now);
            assertTrue(step == before || step == before + 1, "a spread goes one step at a time");
            changes += step - before;
            before = step;
        }
        assertEquals(16, changes);
    }
}
