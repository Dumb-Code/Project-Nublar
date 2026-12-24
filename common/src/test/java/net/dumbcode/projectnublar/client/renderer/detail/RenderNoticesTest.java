package net.dumbcode.projectnublar.client.renderer.detail;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices.Reason;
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
}
