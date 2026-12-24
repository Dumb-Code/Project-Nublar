package net.dumbcode.projectnublar.client.renderer.detail;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices.Reason;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** A drawing problem is one log line, not one per frame. */
class RenderNoticesTest {
    @BeforeEach
    @AfterEach
    void forgetTheNotices() {
        RenderNotices.clear();
    }

    @Test
    void oneHundredEqualNoticesLogOneLine() {
        List<String> lines =
                CapturedLog.linesOf(() -> {
                    for (int notice = 0; notice < 100; notice++) {
                        RenderNotices.once(Reason.MISSING_BONE, "velociraptor: jaw");
                    }
                });
        assertEquals(List.of("Missing bone: velociraptor: jaw"), lines);

        // Another asset and another reason are other notices.
        List<String> others =
                CapturedLog.linesOf(() -> {
                    RenderNotices.once(Reason.MISSING_BONE, "velociraptor: tail");
                    RenderNotices.once(Reason.BAD_MASK, "velociraptor: jaw");
                });
        assertEquals(
                List.of("Missing bone: velociraptor: tail", "Bad mask: velociraptor: jaw"), others);
    }

    @Test
    void aReloadLetsANoticeLogAgain() {
        List<String> lines =
                CapturedLog.linesOf(() -> {
                    RenderNotices.once(Reason.MISSING_CLIP, "velociraptor: walk");
                    RenderNotices.clear();
                    RenderNotices.once(Reason.MISSING_CLIP, "velociraptor: walk");
                    RenderNotices.once(Reason.MISSING_CLIP, "velociraptor: walk");
                });
        assertEquals(
                List.of("Missing clip: velociraptor: walk", "Missing clip: velociraptor: walk"),
                lines);
    }

    @Test
    void aBrokenSkinSetIsAnErrorAndEveryOtherNoticeAWarning() {
        List<Level> levels = new ArrayList<>();
        var appender =
                new AbstractAppender("levels", null, null, true, Property.EMPTY_ARRAY) {
                    @Override
                    public void append(LogEvent event) {
                        levels.add(event.getLevel());
                    }
                };
        var logger = (Logger) LogManager.getLogger("Project Nublar");
        appender.start();
        logger.addAppender(appender);
        try {
            for (Reason reason : Reason.values()) {
                levels.clear();
                RenderNotices.once(reason, "velociraptor");
                assertEquals(
                        List.of(reason == Reason.BROKEN_SKIN_SET ? Level.ERROR : Level.WARN),
                        levels,
                        reason.name());
            }
        } finally {
            logger.removeAppender(appender);
            appender.stop();
        }
    }
}
