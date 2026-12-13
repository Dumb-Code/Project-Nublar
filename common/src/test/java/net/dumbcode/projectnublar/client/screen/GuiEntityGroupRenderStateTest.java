package net.dumbcode.projectnublar.client.screen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * When the picture renderer may show its last texture again instead of drawing the entities (F1.4b
 * Task 16, vanilla's {@code textureIsReadyToBlit}).
 */
class GuiEntityGroupRenderStateTest {
    private static final Object STILL = new Object();

    private static GuiEntityGroupRenderState state(Object stillPicture) {
        return new GuiEntityGroupRenderState(List.of(), 0, 0, 10, 10, 1.0F, null, stillPicture);
    }

    @Test
    void aGroupWithNoStillPictureIsDrawnInEachFrame() {
        GuiEntityGroupRenderState moving =
                new GuiEntityGroupRenderState(List.of(), 0, 0, 10, 10, 1.0F);

        assertFalse(moving.showsPicture(null));
        assertFalse(moving.showsPicture(STILL));
    }

    @Test
    void theSameStillPictureShowsTheLastTexture() {
        assertTrue(state(STILL).showsPicture(STILL));
    }

    @Test
    void anotherStillPictureIsDrawnAgain() {
        assertFalse(state(STILL).showsPicture(new Object()));
        assertFalse(state(STILL).showsPicture(null));
    }
}
