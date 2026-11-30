package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

/**
 * {@link SleepWindow#CODEC}, the {@code sleep_windows} entry of a species file: whole day ticks
 * from 0 to 24,000, and a start before the end.
 */
class SleepWindowTest {

    private static DataResult<SleepWindow> parse(String json) {
        return SleepWindow.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json));
    }

    private static String error(String json) {
        DataResult<SleepWindow> result = parse(json);
        assertTrue(result.error().isPresent(), json + " must not load");
        return result.error().orElseThrow().message();
    }

    @Test
    void wholeDayTicksLoad() {
        assertEquals(new SleepWindow(0, 24_000), parse("{\"start\": 0, \"end\": 24000}")
                .getOrThrow());
        assertEquals(new SleepWindow(16_000, 21_000),
                parse("{\"start\": 16000.0, \"end\": 21000}").getOrThrow());
    }

    /** {@code Codec.intRange} would cut 12.5 to 12; the error names 12.5. */
    @Test
    void aFractionalEndpointFails() {
        String start = error("{\"start\": 12.5, \"end\": 13000}");
        assertTrue(start.contains("12.5"), start);
        String end = error("{\"start\": 12000, \"end\": 12999.5}");
        assertTrue(end.contains("12999.5"), end);
    }

    @Test
    void anEndpointOutsideTheDayFails() {
        String below = error("{\"start\": -1, \"end\": 13000}");
        assertTrue(below.contains("-1"), below);
        String above = error("{\"start\": 12000, \"end\": 24001}");
        assertTrue(above.contains("24001"), above);
    }

    @Test
    void aWindowMustStartBeforeItEnds() {
        String message = error("{\"start\": 13000, \"end\": 13000}");
        assertTrue(message.contains("A sleep window must start before it ends"), message);
    }
}
