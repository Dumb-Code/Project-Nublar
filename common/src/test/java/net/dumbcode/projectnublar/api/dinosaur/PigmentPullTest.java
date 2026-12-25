package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import org.junit.jupiter.api.Test;

/** {@link PigmentPull}: how much the biomes of a drive's DNA raise the chance of a condition. */
class PigmentPullTest {
    private static final double PULL = 0.5;
    private static final double TOLERANCE = 1e-9;

    @Test
    void aFullShareGivesTheFactorOnePointFive() {
        assertOnlyTheseAreRaised(
                new PigmentPull(1, 0, 0, 0, 0),
                PigmentCondition.LEUCISTIC,
                PigmentCondition.ALBINO);
        assertOnlyTheseAreRaised(
                new PigmentPull(0, 1, 0, 0, 0),
                PigmentCondition.MELANISTIC,
                PigmentCondition.ABUNDANT);
        assertOnlyTheseAreRaised(new PigmentPull(0, 0, 1, 0, 0), PigmentCondition.ERYTHRISTIC);
        assertOnlyTheseAreRaised(
                new PigmentPull(0, 0, 0, 1, 0),
                PigmentCondition.ISABELLINE,
                PigmentCondition.HYPOMELANISTIC);
        assertOnlyTheseAreRaised(
                new PigmentPull(0, 0, 0, 0, 1),
                PigmentCondition.XANTHIC,
                PigmentCondition.AXANTHIC,
                PigmentCondition.CYAN);

        PigmentPull mixed = new PigmentPull(0.4, 0.2, 0, 0, 0);
        assertEquals(1.2, mixed.factorOf(PigmentCondition.ALBINO, PULL), TOLERANCE);
        assertEquals(1.1, mixed.factorOf(PigmentCondition.MELANISTIC, PULL), TOLERANCE);
        assertEquals(1, mixed.factorOf(PigmentCondition.ALBINO, 0), TOLERANCE, "the pull is off");
    }

    private static void assertOnlyTheseAreRaised(PigmentPull pull, PigmentCondition... raised) {
        for (PigmentCondition condition : PigmentCondition.values()) {
            double expected = List.of(raised).contains(condition) ? 1.5 : 1;
            assertEquals(expected, pull.factorOf(condition, PULL), TOLERANCE, condition.name());
        }
    }

    @Test
    void aConditionThatNoClassFavoursHasTheFactorOne() {
        PigmentPull everyShare = new PigmentPull(1, 1, 1, 1, 1);
        for (PigmentCondition condition :
                List.of(
                        PigmentCondition.NORMAL,
                        PigmentCondition.AMELANISTIC,
                        PigmentCondition.INO,
                        PigmentCondition.ANERYTHRISTIC,
                        PigmentCondition.PIEBALD)) {
            assertEquals(1, everyShare.factorOf(condition, PULL), TOLERANCE, condition.name());
        }
        for (PigmentCondition condition : PigmentCondition.values()) {
            assertEquals(1, PigmentPull.NONE.factorOf(condition, PULL), TOLERANCE);
        }
    }

    @Test
    void theCodecRoundTripsAndAShareOutsideItsBoundFailsTheDecode() {
        PigmentPull pull = new PigmentPull(0.1, 0.2, 0.3, 0.4, 0.5);
        CompoundTag tag = encode(pull);
        assertEquals(pull, PigmentPull.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow());
        assertEquals(0.4, tag.getDoubleOr("pale", 0));
        assertTrue(encode(PigmentPull.NONE).isEmpty(), "no pull writes no key");
        assertEquals(
                PigmentPull.NONE,
                PigmentPull.CODEC.parse(NbtOps.INSTANCE, new CompoundTag()).getOrThrow());

        tag.putDouble("red", 1.01);
        assertTrue(PigmentPull.CODEC.parse(NbtOps.INSTANCE, tag).isError());
        assertThrows(IllegalArgumentException.class, () -> new PigmentPull(0, 0, -0.01, 0, 0));
    }

    private static CompoundTag encode(PigmentPull pull) {
        return (CompoundTag) PigmentPull.CODEC.encodeStart(NbtOps.INSTANCE, pull).getOrThrow();
    }
}
