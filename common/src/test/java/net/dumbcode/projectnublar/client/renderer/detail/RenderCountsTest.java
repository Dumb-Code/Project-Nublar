package net.dumbcode.projectnublar.client.renderer.detail;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.type;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The counts of the switch {@code debug.render_counts}. The two animals are as those of two
 * carcasses: they have one entity id, -1, so that number cannot tell them apart.
 */
class RenderCountsTest {
    private static final Object FIRST = new Object();
    private static final Object SECOND = new Object();

    @BeforeEach
    @AfterEach
    void dropTheCapture() {
        RenderCounts.count(0, FIRST, false);
    }

    /**
     * A whole capture runs and logs, and the class that makes it can reach no setting: it names no
     * class of the game, of GeckoLib or of the mod.
     */
    @Test
    void aCaptureChangesNoRenderSetting() {
        assertEquals(1, CapturedLog.linesOf(() -> drawFrames(100, 700, true)).size());

        classes()
                .should()
                .onlyDependOnClassesThat(
                        resideInAnyPackage("java.lang..", "it.unimi.dsi.fastutil..", "org.slf4j..")
                                .or(type(RenderCounts.class)))
                .check(new ClassFileImporter().importClasses(RenderCounts.class));
    }

    @Test
    void aCaptureLogsFirstAndRepeatedSubmissionsEverySixHundredFrames() {
        // Frames 100 to 699 are one capture; frame 700 logs it, and frame 1,300 the next one.
        assertEquals(List.of(), CapturedLog.linesOf(() -> drawFrames(100, 699, true)));
        String line =
                "Animals drawn in 600 frames: 1200 first submissions,"
                        + " 600 repeated submissions";
        assertEquals(List.of(line), CapturedLog.linesOf(() -> drawFrames(700, 1299, true)));
        assertEquals(List.of(line), CapturedLog.linesOf(() -> drawFrames(1300, 1300, true)));
    }

    @Test
    void nothingIsCountedWhileTheSwitchIsOff() {
        assertEquals(List.of(), CapturedLog.linesOf(() -> drawFrames(0, 1300, false)));

        // Switching off drops the capture: the next one starts at its own first frame.
        drawFrames(1301, 1500, true);
        drawFrames(1501, 1501, false);
        assertEquals(List.of(), CapturedLog.linesOf(() -> drawFrames(1502, 2101, true)));
        assertEquals(1, CapturedLog.linesOf(() -> drawFrames(2102, 2102, true)).size());
    }

    /** Draws two animals in each frame, and the first of them twice. */
    private static void drawFrames(long first, long last, boolean on) {
        for (long frame = first; frame <= last; frame++) {
            RenderCounts.count(frame, FIRST, on);
            RenderCounts.count(frame, SECOND, on);
            RenderCounts.count(frame, FIRST, on);
        }
    }
}
