package net.dumbcode.projectnublar.machine.rule;

import static net.dumbcode.projectnublar.machine.rule.MachineIssue.NO_EGG;
import static net.dumbcode.projectnublar.machine.rule.MachineIssue.NO_FILTER;
import static net.dumbcode.projectnublar.machine.rule.MachineIssue.NO_INPUT;
import static net.dumbcode.projectnublar.machine.rule.MachineIssue.NO_PLANT_MATTER;
import static net.dumbcode.projectnublar.machine.rule.MachineIssue.NO_POWER;
import static net.dumbcode.projectnublar.machine.rule.MachineIssue.OUTPUT_FULL;
import static net.dumbcode.projectnublar.machine.rule.MachineIssue.SPECIES_MISSING;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import net.dumbcode.projectnublar.machine.rule.MachineIssue.IssueClass;
import org.junit.jupiter.api.Test;

/** The issue mask bits, the fault order (D414) and the language keys of the issues. */
class MachineIssueTest {
    private static final String EN_US = "/assets/projectnublar/lang/en_us.json";

    /** The seven issues in bit order, 0 to 6; no {@code NO_BULB}. */
    private static final List<MachineIssue> IN_BIT_ORDER = List.of(NO_POWER, NO_INPUT,
            OUTPUT_FULL, NO_FILTER, NO_PLANT_MATTER, NO_EGG, SPECIES_MISSING);

    /** G8: power, then setup, then input, then output. */
    private static final List<MachineIssue> FAULT_ORDER = List.of(NO_POWER, SPECIES_MISSING,
            NO_FILTER, NO_INPUT, NO_PLANT_MATTER, NO_EGG, OUTPUT_FULL);

    @Test
    void bitsAreZeroToSix() {
        assertEquals(IN_BIT_ORDER, List.of(MachineIssue.values()));
        for (int bit = 0; bit < IN_BIT_ORDER.size(); bit++) {
            assertEquals(bit, IN_BIT_ORDER.get(bit).bit(), IN_BIT_ORDER.get(bit).name());
        }
    }

    @Test
    void maskOfSetsOneBitPerIssue() {
        assertEquals(0b1, MachineIssue.maskOf(NO_POWER));
        assertEquals(0b100_0101, MachineIssue.maskOf(NO_POWER, OUTPUT_FULL, SPECIES_MISSING));
        assertEquals(0b100, MachineIssue.maskOf(OUTPUT_FULL, OUTPUT_FULL));
    }

    @Test
    void topOfNoPowerAndOutputFullIsNoPower() {
        assertEquals(NO_POWER, MachineIssue.top(MachineIssue.maskOf(NO_POWER, OUTPUT_FULL)));
        assertEquals(NO_POWER, MachineIssue.top(MachineIssue.maskOf(OUTPUT_FULL, NO_POWER)));
    }

    @Test
    void topOfInputAndSpeciesIsSpecies() {
        assertEquals(SPECIES_MISSING,
                MachineIssue.top(MachineIssue.maskOf(NO_INPUT, SPECIES_MISSING)));
    }

    @Test
    void topOfZeroIsNull() {
        assertNull(MachineIssue.top(0));
    }

    /** A bit with no issue (7 and up) is ignored, by {@code top} and by {@code inOrder}. */
    @Test
    void bitsAboveSixAreIgnored() {
        assertNull(MachineIssue.top(1 << 7));
        assertEquals(NO_EGG, MachineIssue.top((1 << 7) | MachineIssue.maskOf(NO_EGG)));
        assertEquals(List.of(), MachineIssue.inOrder(-1 << 7));
    }

    @Test
    void inOrderFollowsTheFaultOrder() {
        int every = MachineIssue.maskOf(NO_POWER, NO_INPUT, OUTPUT_FULL, NO_FILTER,
                NO_PLANT_MATTER, NO_EGG, SPECIES_MISSING);
        assertEquals(FAULT_ORDER, MachineIssue.inOrder(every));
        assertEquals(List.of(NO_INPUT, OUTPUT_FULL),
                MachineIssue.inOrder(MachineIssue.maskOf(OUTPUT_FULL, NO_INPUT)));
        assertEquals(List.of(), MachineIssue.inOrder(0));

        List<IssueClass> classes = List.of(IssueClass.POWER, IssueClass.SETUP, IssueClass.SETUP,
                IssueClass.INPUT, IssueClass.INPUT, IssueClass.INPUT, IssueClass.OUTPUT);
        for (int i = 0; i < FAULT_ORDER.size(); i++) {
            MachineIssue issue = FAULT_ORDER.get(i);
            assertEquals(classes.get(i), issue.issueClass(), issue.name());
            if (i > 0) {
                assertTrue(FAULT_ORDER.get(i - 1).priority() < issue.priority(),
                        "a lower priority number wins: " + issue.name());
            }
        }
    }

    /** The rename of D531 keeps the saved and synced masks: bit 3, a setup issue, third place. */
    @Test
    void noFilterKeepsBitThreeAndItsPlaceInTheFaultOrder() {
        assertEquals(3, NO_FILTER.bit());
        assertEquals(IssueClass.SETUP, NO_FILTER.issueClass());
        assertEquals(2, NO_FILTER.priority());
        assertEquals(NO_FILTER, MachineIssue.top(0b1000));
    }

    /** A missing filter reads "No filter" in the status panel and the hover box (D531). */
    @Test
    void aMissingFilterReadsNoFilter() throws IOException {
        assertEquals("issue.projectnublar.no_filter", NO_FILTER.translationKey());
        InputStream stream = MachineIssueTest.class.getResourceAsStream(EN_US);
        assertNotNull(stream, EN_US + " is missing from the test classpath");

        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            JsonObject language = JsonParser.parseReader(reader).getAsJsonObject();
            assertTrue(language.has(NO_FILTER.translationKey()), "no line for a missing filter");
            assertEquals("No filter", language.get(NO_FILTER.translationKey()).getAsString());
            assertFalse(language.has("issue.projectnublar.wrong_filter"), "the old line is left");
        }
    }

    @Test
    void everyIssueHasATranslationKey() {
        assertEquals("issue.projectnublar.no_power", NO_POWER.translationKey());
        for (MachineIssue issue : MachineIssue.values()) {
            assertEquals("issue.projectnublar." + issue.name().toLowerCase(Locale.ROOT),
                    issue.translationKey());
        }
    }
}
