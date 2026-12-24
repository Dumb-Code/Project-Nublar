package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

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
    void everyIdReadsBack() {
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
    void theIdsAndNamesAreUnique() {
        Set<Byte> ids = new HashSet<>();
        Set<String> keys = new HashSet<>();
        for (DinoActivity activity : DinoActivity.values()) {
            ids.add(activity.id());
            keys.add(activity.translationKey());
        }
        assertEquals(10, ids.size());
        assertEquals(10, keys.size());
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
    void byte200ReadsAsUnknown() {
        Component unknown = Component.translatable("debug.projectnublar.unknown", 200);
        assertEquals(DinoActivity.IDLE, DinoActivity.byId(200));
        assertEquals(unknown, DinoActivity.textOf(UNKNOWN_BYTE));
        assertEquals(UrgentNeed.NONE, UrgentNeed.byId(200));
        assertEquals(unknown, UrgentNeed.textOf(UNKNOWN_BYTE));
    }

    private static List<String> fixtureRows() throws IOException {
        try (InputStream stream = DinoActivityTest.class.getResourceAsStream(FIXTURE)) {
            assertNotNull(stream, FIXTURE);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
        }
    }
}
