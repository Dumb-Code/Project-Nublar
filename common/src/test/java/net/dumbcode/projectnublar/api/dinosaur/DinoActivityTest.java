package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

/** The published ids and names of the two status bytes ({@code activity_ids.txt}). */
class DinoActivityTest {
    private static final String FIXTURE = "/activity_ids.txt";
    private static final byte UNKNOWN_BYTE = (byte) 200;

    @Test
    void eachConstantReadsBackThroughItsByte() {
        for (DinoActivity activity : DinoActivity.values()) {
            assertEquals(activity, DinoActivity.byId(activity.id()));
            assertEquals(
                    Component.translatable(activity.translationKey()),
                    DinoActivity.textOf(activity.id()));
        }
    }

    @Test
    void everyNeedIdReadsBack() {
        for (UrgentNeed need : UrgentNeed.values()) {
            assertEquals(need, UrgentNeed.byId(need.id()));
            assertEquals(
                    Component.translatable(need.translationKey()), UrgentNeed.textOf(need.id()));
        }
    }

    @Test
    void theTableHasTenRowsWithHerdTravelAtSix() {
        assertEquals(10, DinoActivity.values().length);
        assertEquals(6, DinoActivity.HERD_TRAVEL.id());
        assertEquals(
                "debug.projectnublar.activity.herd_travel",
                DinoActivity.HERD_TRAVEL.translationKey());
        assertDoesNotThrow(() -> DinoActivity.checkTable());
    }

    @Test
    void aDoubleIdAndABlankNameFailTheTableCheck() {
        List<DinoActivity.Row> doubleId =
                List.of(row("SWIM", 1, "key.swim"), row("DIG", 1, "key.dig"));
        assertEquals(
                "The ladder of the dinosaur activities is wrong: SWIM and DIG share the id 1",
                messageOf(doubleId));

        // The second table has the other fault of a name too: two rows with one key.
        List<DinoActivity.Row> wrongNames =
                List.of(row("SWIM", 1, " "), row("DIG", 2, "key.dig"), row("ROLL", 3, "key.dig"));
        assertEquals(
                "The ladder of the dinosaur activities is wrong: SWIM has a blank translation key;"
                        + " DIG and ROLL share the key key.dig",
                messageOf(wrongNames));
    }

    @Test
    void theNeedIdsAndNamesAreUnique() {
        Set<Byte> ids = new HashSet<>();
        Set<String> keys = new HashSet<>();
        for (UrgentNeed need : UrgentNeed.values()) {
            ids.add(need.id());
            keys.add(need.translationKey());
        }
        assertEquals(4, ids.size());
        assertEquals(4, keys.size());
    }

    @Test
    void theTableEqualsTheFixtureRowByRow() throws IOException {
        List<String> rows = new ArrayList<>();
        for (DinoActivity activity : DinoActivity.values()) {
            rows.add("activity " + activity.name() + " " + activity.id());
        }
        for (UrgentNeed need : UrgentNeed.values()) {
            rows.add("need " + need.name() + " " + need.id());
        }
        assertEquals(fixtureRows(), rows);
    }

    @Test
    void byte200ReadsAsUnknown200() {
        Component unknown = Component.translatable("debug.projectnublar.unknown", 200);
        assertEquals(DinoActivity.IDLE, DinoActivity.byId(200));
        assertEquals(unknown, DinoActivity.textOf(UNKNOWN_BYTE));
        assertEquals(UrgentNeed.NONE, UrgentNeed.byId(200));
        assertEquals(unknown, UrgentNeed.textOf(UNKNOWN_BYTE));
    }

    private static DinoActivity.Row row(String name, int id, String translationKey) {
        return new DinoActivity.Row(name, id, translationKey);
    }

    /** Returns the message with which the table check refuses the rows. */
    private static String messageOf(List<DinoActivity.Row> rows) {
        return assertThrows(IllegalStateException.class, () -> DinoActivity.checkTable(rows))
                .getMessage();
    }

    private static List<String> fixtureRows() throws IOException {
        try (InputStream stream = DinoActivityTest.class.getResourceAsStream(FIXTURE)) {
            assertNotNull(stream, FIXTURE);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
        }
    }
}
