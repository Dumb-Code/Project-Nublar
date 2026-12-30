package net.dumbcode.projectnublar.power;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import it.unimi.dsi.fastutil.longs.LongList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The saved form of what a power line remembers. */
class LineRecordTest {
    private static final LineRecord.Member GENERATOR = new LineRecord.Member(11L, true, false);
    private static final LineRecord.Member MACHINE = new LineRecord.Member(-12L, false, true);
    private static final LineRecord.RestLoad FENCE = new LineRecord.RestLoad(13L, 10, 25, true);
    private static final LineRecord.RestLoad FEEDER = new LineRecord.RestLoad(14L, 0, 9_000, false);

    private static LineRecord twoNetworks() {
        return new LineRecord(
                List.of(GENERATOR, MACHINE),
                List.of(
                        new LineRecord.Network(LongList.of(11L), List.of(FENCE)),
                        new LineRecord.Network(LongList.of(), List.of(FEEDER))),
                36_000L);
    }

    @Test
    void theCodecRoundTrips() {
        LineRecord record = twoNetworks();
        record.countSlice(200L);

        JsonElement saved = LineRecord.CODEC.encodeStart(JsonOps.INSTANCE, record).getOrThrow();
        LineRecord loaded = LineRecord.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();

        assertEquals(record.members(), loaded.members());
        assertEquals(record.networks(), loaded.networks());
        assertEquals(List.of(FENCE, FEEDER), loaded.restLoads());
        assertEquals(36_000L, loaded.fedTo());
        assertEquals(0L, loaded.settlements(), "the counts for the tests are not saved");
        assertEquals(0L, loaded.replayedTicks(), "the counts for the tests are not saved");
    }

    /** The replay reads the list in each tick, so a long fence must not make it long. */
    @Test
    void theReplayReadsThePolesOfOneLossAsOneLoad() {
        LineRecord.RestLoad user = new LineRecord.RestLoad(15L, 7, 25, false);
        LineRecord.RestLoad secondPole = new LineRecord.RestLoad(16L, 10, 25, true);
        LineRecord.RestLoad farPole = new LineRecord.RestLoad(17L, 10, 30, true);
        LineRecord.Network network =
                new LineRecord.Network(
                        LongList.of(11L), List.of(FENCE, FEEDER, user, farPole, secondPole));

        LineRecord.Network replayed = network.forReplay();

        assertEquals(network.generators(), replayed.generators());
        assertEquals(
                List.of(user, new LineRecord.RestLoad(13L, 20, 25, true), farPole),
                replayed.restLoads());
    }

    @Test
    void aListAboveTheLimitIsRefused() {
        assertLoads(LineRecord.MAX_ENTRIES, true);
        assertLoads(LineRecord.MAX_ENTRIES + 1, false);
    }

    /** Reads a record whose member list has {@code count} entries. */
    private static void assertLoads(int count, boolean loads) {
        JsonElement saved =
                LineRecord.CODEC.encodeStart(JsonOps.INSTANCE, twoNetworks()).getOrThrow();
        JsonElement member = saved.getAsJsonObject().getAsJsonArray("members").get(0);
        saved.getAsJsonObject()
                .add(
                        "members",
                        JsonOps.INSTANCE.createList(Collections.nCopies(count, member).stream()));

        assertEquals(
                loads,
                LineRecord.CODEC.parse(JsonOps.INSTANCE, saved).isSuccess(),
                "a list of " + count + " members");
    }
}
