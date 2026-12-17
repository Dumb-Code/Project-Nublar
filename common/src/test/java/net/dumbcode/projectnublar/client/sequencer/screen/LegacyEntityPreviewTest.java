package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import org.junit.jupiter.api.Test;

/**
 * The UUID of the Sequencer screen's preview animals ({@link LegacyEntityPreview}). The horns of a
 * Triceratops with no pick come from it, and the screen makes a new animal each time the shown row
 * or base changes, so it must be one per species (F1.5b).
 */
class LegacyEntityPreviewTest {
    @Test
    void twoPreviewAnimalsOfOneSpeciesHaveOneUuid() {
        UUID first = LegacyEntityPreview.previewUuid(Constants.modLoc("triceratops"));
        UUID second = LegacyEntityPreview.previewUuid(Constants.modLoc("triceratops"));

        assertEquals(first, second);
        assertNotEquals(
                first, LegacyEntityPreview.previewUuid(Constants.modLoc("tyrannosaurus_rex")));
    }
}
