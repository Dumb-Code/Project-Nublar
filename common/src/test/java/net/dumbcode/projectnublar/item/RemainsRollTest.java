package net.dumbcode.projectnublar.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import it.unimi.dsi.fastutil.objects.Object2IntMaps;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.fossil.Band;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.FossilSet;
import net.dumbcode.projectnublar.api.fossil.FossilTable;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The bones that a carcass leaves, with the shipped Tyrannosaurus set. */
class RemainsRollTest {
    private static final Identifier TYRANNOSAURUS = Constants.modLoc("tyrannosaurus_rex");
    private static final double LIMIT = 0.75;
    private static final int ROLLS = 400;

    /** The nine pieces of the shipped set with their maxima: 13 bones. */
    private static final Map<FossilPiece, Integer> MOST =
            Map.of(
                    FossilPiece.TYRANNOSAURUS_SKULL, 1,
                    FossilPiece.NECK, 1,
                    FossilPiece.BIPEDAL_ARM, 2,
                    FossilPiece.RIBCAGE, 1,
                    FossilPiece.TAIL, 1,
                    FossilPiece.BIPEDAL_LEG, 2,
                    FossilPiece.TYRANNOSAURUS_FOOT, 2,
                    FossilPiece.TYRANNOSAURUS_HAND, 2,
                    FossilPiece.TYRANNOSAURUS_PELVIS, 1);

    private FossilTable oldTable;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void publishTheShippedSet() throws IOException {
        oldTable = FossilTable.current();
        var entry =
                new FossilTable.Entry(
                        TYRANNOSAURUS,
                        "cretaceous",
                        new Band(0, 1),
                        1,
                        Object2IntMaps.emptyMap(),
                        shippedSet(),
                        0);
        FossilTable.publish(new FossilTable(List.of(entry), Map.of(), 1));
    }

    @AfterEach
    void restoreTheTable() {
        FossilTable.publish(oldTable);
    }

    private static FossilSet shippedSet() throws IOException {
        String path = "/data/projectnublar/fossil_sets/tyrannosaurus_rex.json";
        try (var stream = RemainsRollTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            var json =
                    JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            return FossilSet.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        }
    }

    private static List<FossilPiece> roll(double growthFraction, double minGrowth) {
        return RemainsRoll.rollBones(
                TYRANNOSAURUS, growthFraction, minGrowth, RandomSource.create(0));
    }

    @Test
    void aGrownAnimalGivesAtMostThirteenBonesAndAboutTwelve() {
        var random = RandomSource.create(0);
        int total = 0;
        for (int i = 0; i < ROLLS; i++) {
            int bones = RemainsRoll.rollBones(TYRANNOSAURUS, 1, LIMIT, random).size();
            assertTrue(bones <= 13, "Bones: " + bones);
            total += bones;
        }
        assertEquals(11.7, (double) total / ROLLS, 0.4);
    }

    @Test
    void everyBoneIsAPieceOfTheSetAndNoPieceIsOverItsQuantity() {
        var random = RandomSource.create(0);
        var seen = EnumSet.noneOf(FossilPiece.class);
        for (int i = 0; i < ROLLS; i++) {
            var counts = new EnumMap<FossilPiece, Integer>(FossilPiece.class);
            for (FossilPiece piece : RemainsRoll.rollBones(TYRANNOSAURUS, 1, LIMIT, random)) {
                counts.merge(piece, 1, Integer::sum);
            }
            counts.forEach((piece, count) ->
                    assertTrue(count <= MOST.getOrDefault(piece, 0), piece + ": " + count));
            seen.addAll(counts.keySet());
        }
        assertEquals(MOST.keySet(), seen);
    }

    @Test
    void anAnimalAtTheLimitGivesNone() {
        assertEquals(List.of(), roll(0.75, LIMIT));
        assertFalse(roll(0.76, LIMIT).isEmpty());
    }

    @Test
    void aLimitOfZeroLetsANewbornLeaveBones() {
        assertFalse(roll(0, 0).isEmpty());
        assertEquals(List.of(), roll(0, LIMIT));
    }

    @Test
    void aSpeciesWithNoSetGivesNone() {
        assertEquals(
                List.of(),
                RemainsRoll.roll(
                        Constants.modLoc("no_such_species"), 1, LIMIT, RandomSource.create(0)));
    }
}
