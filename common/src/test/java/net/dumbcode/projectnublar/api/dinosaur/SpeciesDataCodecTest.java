package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.Constants;
import org.junit.jupiter.api.Test;

/**
 * {@link SpeciesData#CODEC} reads and writes a species file (engineering backlog M0.B00 "Species
 * data"): every key survives a round trip, a missing required key fails, and a {@code _basis}
 * note is not a field.
 */
class SpeciesDataCodecTest {

    /**
     * A record with every key set, the optional ones included. The numbers are test values only,
     * mostly the Tyrannosaurus row of the M0.B00 table.
     */
    static SpeciesData full() {
        return new SpeciesData(
                Constants.modLoc("tyrannosaurus_rex"),
                Optional.of("tyrannosauridae"),
                new SpeciesData.Stats(155, Optional.of(15), 16, 12, 0.5, 203, 80, 70),
                new SpeciesData.Group(1, 2, new SpeciesData.DominanceWeights(0.5, 0.3, 0.2)),
                new SpeciesData.Breeding(12, 24, 0.06, 0.75, 30),
                new SpeciesData.Growth(45, 4.0, Optional.of(3.78), Optional.of(6.0),
                        new SpeciesData.YoungSizeRatios(0.08, 0.32),
                        Optional.of(new SpeciesData.GenderSizeWeights(1.0, 1.1))),
                new SpeciesData.Behaviour(ActivityWindow.CATHEMERAL,
                        List.of(new SleepWindow(16000, 21000), new SleepWindow(7000, 9000)),
                        List.of(new SleepWindow(3000, 5000)),
                        6000, 50, SpeciesData.FleeOrStand.STANDS_OR_RETREATS, 10, 3, 4,
                        Optional.of("hyper_intelligence"), 10,
                        Optional.of(32.0), Optional.of(120.0), Optional.of(3.5)),
                new SpeciesData.Diet(Constants.modLoc("tyrannosaurus_rex"),
                        Map.of("ceratopsidae", 0.4, "hadrosauridae", 0.6)),
                new SpeciesData.Fossil("cretaceous", Optional.of(40), Optional.of(75),
                        Map.of("desert", 75, "plains", 35), Optional.of("biped"),
                        Optional.of(0.05)),
                new SpeciesData.Movement(Optional.of(2.0), Optional.of(6.0), Optional.of(4.0)),
                new SpeciesData.Look(Optional.of(Constants.modLoc("tyrannosaurus_rex_egg")),
                        List.of(new SpeciesData.Variant("plain", "desert", "rex_plain"))),
                new SpeciesData.CarriedOver(5.0, 5.0, 7, 3, 2.0, 0.6, 0.4, true, 50, 100, 100, 80,
                        10, 100, 10));
    }

    /** The species file form of {@code data}. */
    static JsonObject toJson(SpeciesData data) {
        return SpeciesData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow().getAsJsonObject();
    }

    /** {@code json} read as a species file. */
    static DataResult<SpeciesData> parse(JsonObject json) {
        return SpeciesData.CODEC.parse(JsonOps.INSTANCE, json);
    }

    @Test
    void roundTripKeepsEveryField() {
        for (SpeciesData data : List.of(SpeciesData.FALLBACK, full())) {
            assertEquals(data, parse(toJson(data)).getOrThrow());
        }
    }

    @Test
    void aMissingRequiredKeyFails() {
        JsonObject json = toJson(full());
        json.getAsJsonObject("stats").remove("max_health");
        DataResult<SpeciesData> result = parse(json);
        assertTrue(result.error().isPresent(), "a file without stats.max_health must not load");
        assertTrue(result.error().orElseThrow().message().contains("max_health"),
                "the error names the missing key: " + result.error().orElseThrow().message());
    }

    @Test
    void aBasisNoteIsNotAField() {
        JsonObject json = toJson(full());
        json.addProperty("_basis", "a note at the root");
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            if (entry.getValue().isJsonObject()) {
                JsonObject block = entry.getValue().getAsJsonObject();
                block.addProperty("_basis", "source of " + entry.getKey());
            }
        }
        assertEquals(full(), parse(json).getOrThrow());
        assertEquals(List.of(), SpeciesValidation.unknownKeys(json));
    }

    /** The diurnal window of the fallback and the cathemeral windows of {@link #full()}. */
    @Test
    void inSleepWindowFollowsTheActivityWindow() {
        assertTrue(SpeciesData.FALLBACK.inSleepWindow(16000L));
        assertTrue(SpeciesData.FALLBACK.inSleepWindow(10L * SleepWindow.DAY_TICKS + 23999L));
        assertFalse(SpeciesData.FALLBACK.inSleepWindow(1000L));
        SpeciesData cathemeral = full();
        assertTrue(cathemeral.inSleepWindow(7000L));
        assertFalse(cathemeral.inSleepWindow(9000L));
        assertTrue(cathemeral.inSleepWindow(20999L));
        assertFalse(cathemeral.inSleepWindow(21000L));
        assertFalse(cathemeral.inSleepWindow(4000L), "the shifted windows do not count");
    }
}
